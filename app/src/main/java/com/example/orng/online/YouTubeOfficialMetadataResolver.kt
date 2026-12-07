package com.example.orng.online

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.abs

enum class OfficialVideoTier(val badge: String) {
    OFFICIAL_MV("OFFICIAL MV"),
    PERFORMANCE("PERFORMANCE"),
    OFFICIAL_VISUALIZER("OFFICIAL VISUALIZER"),
    FALLBACK_ORIGINAL("VIDEO")
}

enum class OfficialAudioTier(val badge: String) {
    TOPIC_ART_TRACK("OFFICIAL AUDIO"),
    OFFICIAL_AUDIO("OFFICIAL AUDIO"),
    STUDIO_AUDIO("STUDIO AUDIO"),
    FALLBACK_ORIGINAL("AUDIO")
}

data class OfficialTrackMetadata(
    val title: String,
    val artist: String,
    val album: String,
    val artworkUrl: String,
    val releaseYear: String = "",
    val genre: String = "",
    val isOfficialMatch: Boolean = false,
    val sourceName: String = "YouTube",
    val confidenceScore: Int = 0
)

data class RoutedStreamCandidate(
    val item: YtMusicItem,
    val isOfficialAudioVersion: Boolean,
    val isOfficialVideoVersion: Boolean,
    val qualityScore: Int,
    val tierBadge: String = ""
)

data class DualRoutedStreamPair(
    val audioCandidate: RoutedStreamCandidate,
    val videoCandidate: RoutedStreamCandidate
)

/**
 * 3-Tier Official Studio Metadata Resolver:
 * 1. Strips YouTube video clutter (`(Official Music Video)`, `[4K]`, `Eurovision 2019 / Country`,
 *    `feat.`, `VEVO`, `- Topic`, `| ...`) into clean studio search queries.
 * 2. Queries iTunes Search API (1000x1000 square cover) and Deezer API (`cover_xl`) in parallel
 *    with diacritic-normalized token scoring and TTL caching so tracks consistently receive
 *    official square album art and clean studio metadata instead of 16:9 YouTube thumbnails.
 */
object YouTubeOfficialMetadataResolver {

    private const val CACHE_TTL_MS = 30 * 60 * 1000L
    private const val MAX_CACHE_ENTRIES = 400

    private val cache = ConcurrentHashMap<String, Pair<Long, OfficialTrackMetadata>>()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .callTimeout(7, TimeUnit.SECONDS)
            .connectionPool(ConnectionPool(10, 5, TimeUnit.MINUTES))
            .build()
    }

    private val noiseBracketRegex = Regex(
        """(?i)[\(\[\{]\s*(?:official\s*(?:music\s*)?(?:video|audio|lyric(?:s)?\s*video|visuali[sz]er|mv|m/v|performance(?:\s*video)?|live(?:\s*performance)?|stage|hd|4k|8k|hd\s*remaster|video\s*clip)|lyric(?:s)?|audio\s*only|music\s*video|m/v|mv|hq|hd|4k|visuali[sz]er|color\s*coded(?:\s*lyrics)?|eng\s*sub|full\s*ver\.?|topic|eurovision[^)\]\}]*|junior\s*eurovision[^)\]\}]*|national\s*final[^)\]\}]*|live\s+at[^)\]\}]*|live\s+from[^)\]\}]*)\s*[\)\]\}]"""
    )
    private val trailingNoiseRegex = Regex(
        """(?i)\s*(?:\||//| - |–|-)\s*(?:official\s*(?:music\s*)?(?:video|audio|mv|m/v|lyric(?:s)?|performance|visuali[sz]er)|lyric(?:s)?|hd|4k|eurovision.*|junior\s*eurovision.*|colors\s*show.*|the\s*first\s*take.*).*$"""
    )
    private val featRegex = Regex("""(?i)\s*[\(\[]?\s*(?:feat\.?|ft\.?|featuring|with|x)\s+[^)\]]+[\)\]]?""")
    private val yearSlashRegex = Regex("""(?i)\b(?:19|20)\d{2}\s*/\s*[a-z\s]+""")

    fun clearCache() {
        cache.clear()
    }

    private val coverOrUnofficialKeepChannelRx = Regex(
        """(?i)\b(?:cover|covered\s+by|acoustic|unplugged|remix|slowed|sped\s*up|nightcore|mashup|tribute|acapella|fancam|live\s+at|live\s+from|live\s+session|piano\s+ver|guitar\s+ver|lyric\s+video)\b"""
    )

    fun cleanYouTubeTitleAndArtist(rawTitle: String, rawChannel: String): Pair<String, String> {
        val cleanedChannel = rawChannel
            .trim()
            .replace(Regex("""(?i)\s*-\s*topic$"""), "")
            .replace(Regex("""(?i)vevo$"""), "")
            .replace(Regex("""(?i)\s+official$"""), "")
            .replace(Regex("""(?i)\s*-\s*official.*$"""), "")
            .trim()

        // For covers, live sessions, remixes, and unofficial uploads, keep the user's title intact and preserve the creator's channel
        if (coverOrUnofficialKeepChannelRx.containsMatchIn(rawTitle)) {
            val cleanKeep = rawTitle.replace(Regex("""\s+"""), " ").trim()
            return cleanKeep.ifBlank { rawTitle.trim() } to cleanedChannel.ifBlank { "YouTube" }
        }

        val title = rawTitle
            .replace(noiseBracketRegex, " ")
            .replace(trailingNoiseRegex, "")
            .replace(yearSlashRegex, " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

        val dashSplit = Regex("""\s+[-– - ]\s+""").split(title, limit = 2)
        return if (dashSplit.size == 2 && dashSplit[0].length in 2..48 && dashSplit[1].length >= 2) {
            val parsedArtist = dashSplit[0].trim()
            val parsedTitle = dashSplit[1].trim()
            parsedTitle to parsedArtist
        } else {
            title.ifBlank { rawTitle.trim() } to cleanedChannel.ifBlank { "YouTube Music" }
        }
    }

    private fun stripFeaturedForRetry(text: String): String = text
        .replace(featRegex, " ")
        .replace(Regex("""[\(\[\{].*?[\)\]\}]"""), " ")
        .replace(Regex("""[^\p{L}\p{N}\s'-]"""), " ")
        .replace(Regex("""\s+"""), " ")
        .trim()

    suspend fun resolve(
        videoId: String,
        rawTitle: String,
        rawChannel: String,
        fallbackThumbnailUrl: String
    ): OfficialTrackMetadata = withContext(Dispatchers.IO) {
        val cacheKey = videoId.ifBlank { "${normalizeText(rawTitle)}|${normalizeText(rawChannel)}" }
        val now = System.currentTimeMillis()
        cache[cacheKey]?.let { (ts, cached) ->
            if (now - ts < CACHE_TTL_MS) return@withContext cached
        }

        val (cleanTitle, cleanArtist) = cleanYouTubeTitleAndArtist(rawTitle, rawChannel)
        val primaryQuery = listOf(cleanArtist, cleanTitle)
            .filter { it.isNotBlank() && !it.equals("YouTube Music", ignoreCase = true) }
            .joinToString(" ")
            .trim()
        val simplifiedTitle = stripFeaturedForRetry(cleanTitle)
        val simplifiedArtist = stripFeaturedForRetry(cleanArtist)
        val secondaryQuery = listOf(simplifiedArtist, simplifiedTitle)
            .filter { it.isNotBlank() && !it.equals("YouTube Music", ignoreCase = true) }
            .joinToString(" ")
            .trim()

        // Never hijack covers, remixes, slowed/sped-up, acoustic, or unofficial uploads with official studio metadata
        if (coverOrUnofficialKeepChannelRx.containsMatchIn(rawTitle)) {
            return@withContext OfficialTrackMetadata(
                title = rawTitle.trim(),
                artist = rawChannel.trim().ifBlank { "YouTube" },
                album = "YouTube Video",
                artworkUrl = fallbackThumbnailUrl,
                isOfficialMatch = false,
                sourceName = "YouTube",
                confidenceScore = 0
            )
        }

        // Race iTunes & Deezer in parallel on the primary query first
        val primaryBest = searchParallelProviders(primaryQuery, cleanTitle, cleanArtist, fallbackThumbnailUrl)

        val resolved = primaryBest
            ?: (if (secondaryQuery != primaryQuery && secondaryQuery.length >= 3) {
                searchParallelProviders(secondaryQuery, simplifiedTitle, simplifiedArtist, fallbackThumbnailUrl)
            } else null)
            ?: (if (simplifiedArtist.isBlank() && simplifiedTitle.length >= 3 && simplifiedTitle != secondaryQuery) {
                fetchFromItunes(simplifiedTitle, simplifiedTitle, simplifiedArtist)
                    ?: fetchFromDeezer(simplifiedTitle, simplifiedTitle, simplifiedArtist)
            } else null)
            ?: OfficialTrackMetadata(
                title = cleanTitle.ifBlank { rawTitle.trim() },
                artist = cleanArtist.ifBlank { "YouTube Music" },
                album = "YouTube Music",
                artworkUrl = upgradeYouTubeThumbnailToSquareHint(fallbackThumbnailUrl),
                isOfficialMatch = false,
                sourceName = "YouTube",
                confidenceScore = 0
            )

        if (cache.size >= MAX_CACHE_ENTRIES) {
            cache.keys.take(80).forEach { cache.remove(it) }
        }
        cache[cacheKey] = now to resolved
        resolved
    }

    /**
     * Multi-Source Metadata Consensus Engine:
     * Prioritizes **Spotify / Deezer / MusicBrainz** canonical title & artist capitalization
     *   (avoiding Apple Music's forced Title-Case & "- Single" / "- EP" suffixes).
     * Combines with **Apple Music 3000×3000 Ultra-HD Square Artwork**, genre & release year
     */
    private suspend fun searchParallelProviders(
        query: String,
        expectedTitle: String,
        expectedArtist: String,
        fallbackThumbnailUrl: String = ""
    ): OfficialTrackMetadata? = coroutineScope {
        if (query.isBlank()) return@coroutineScope null
        val itunesDef = async { fetchFromItunes(query, expectedTitle, expectedArtist) }
        val deezerDef = async { fetchFromDeezer(query, expectedTitle, expectedArtist) }
        val mbDef = async { fetchFromMusicBrainz(query, expectedTitle, expectedArtist) }
        val itunesRes = itunesDef.await()
        val deezerRes = deezerDef.await()
        val mbRes = mbDef.await()

        val titleSource = when {
            deezerRes != null && deezerRes.confidenceScore >= 12 -> deezerRes
            mbRes != null && mbRes.confidenceScore >= 14 -> mbRes
            deezerRes != null -> deezerRes
            mbRes != null -> mbRes
            else -> itunesRes
        } ?: return@coroutineScope null

        // Never overwrite a track's own square YouTube Music cover with Eurovision/compilation artwork
        val itunesIsComp = itunesRes != null && isCompilationAlbumName(itunesRes.album, expectedTitle)
        val deezerIsComp = deezerRes != null && isCompilationAlbumName(deezerRes.album, expectedTitle)
        val cleanFallbackSquare = if (fallbackThumbnailUrl.contains("googleusercontent.com") || fallbackThumbnailUrl.contains("ggpht.com")) {
            YouTubeCatalogService.upgradeArtworkUrl(fallbackThumbnailUrl, 1200)
        } else ""
        val bestArtwork = when {
            itunesRes != null && !itunesIsComp && itunesRes.artworkUrl.startsWith("http") -> itunesRes.artworkUrl
            deezerRes != null && !deezerIsComp && deezerRes.artworkUrl.startsWith("http") -> deezerRes.artworkUrl
            cleanFallbackSquare.startsWith("http") -> cleanFallbackSquare
            itunesRes != null && itunesRes.artworkUrl.startsWith("http") -> itunesRes.artworkUrl
            deezerRes != null && deezerRes.artworkUrl.startsWith("http") -> deezerRes.artworkUrl
            else -> titleSource.artworkUrl
        }

        val cleanAlbum = (
            deezerRes?.album?.takeIf { it.isNotBlank() && it != "Single" && !deezerIsComp }
                ?: itunesRes?.album?.takeIf { !itunesIsComp }?.replace(Regex("""\s*-\s*(Single|EP)$""", RegexOption.IGNORE_CASE), "")?.trim()
                ?: deezerRes?.album?.takeIf { it.isNotBlank() && it != "Single" }
                ?: itunesRes?.album?.replace(Regex("""\s*-\s*(Single|EP)$""", RegexOption.IGNORE_CASE), "")?.trim()
                ?: titleSource.album
            ).ifBlank { "Single" }

        OfficialTrackMetadata(
            title = titleSource.title.replace(Regex("""\s*-\s*(Single|EP)$""", RegexOption.IGNORE_CASE), "").trim().ifBlank { expectedTitle },
            artist = titleSource.artist.ifBlank { expectedArtist },
            album = cleanAlbum,
            artworkUrl = bestArtwork,
            releaseYear = itunesRes?.releaseYear?.ifBlank { mbRes?.releaseYear.orEmpty() }.orEmpty(),
            genre = itunesRes?.genre.orEmpty(),
            isOfficialMatch = true,
            sourceName = if (itunesRes != null && deezerRes != null) "Spotify/Deezer + Apple HD Art" else titleSource.sourceName,
            confidenceScore = maxOf(titleSource.confidenceScore, itunesRes?.confidenceScore ?: 0)
        )
    }

    private fun fetchFromMusicBrainz(
        query: String,
        expectedTitle: String,
        expectedArtist: String
    ): OfficialTrackMetadata? = runCatching {
        val qParts = buildList {
            if (expectedTitle.isNotBlank()) add("recording:\"${expectedTitle.replace("\"", "")}\"")
            if (expectedArtist.isNotBlank() && !expectedArtist.equals("YouTube Music", ignoreCase = true)) {
                add("artist:\"${expectedArtist.replace("\"", "")}\"")
            }
        }
        val mbQuery = if (qParts.isNotEmpty()) qParts.joinToString(" AND ") else query
        val url = "https://musicbrainz.org/ws/2/recording/?query=${URLEncoder.encode(mbQuery, "UTF-8")}&fmt=json&limit=5"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "BOUNZE/3.2 (https://github.com/minjeuuu/Bounze)")
            .header("Accept", "application/json")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching null
            val recs = JSONObject(resp.body?.string().orEmpty()).optJSONArray("recordings") ?: return@runCatching null
            var bestObj: JSONObject? = null
            var bestScore = -1
            for (i in 0 until recs.length()) {
                val obj = recs.optJSONObject(i) ?: continue
                val tName = obj.optString("title")
                val aName = obj.optJSONArray("artist-credit")?.optJSONObject(0)?.optString("name").orEmpty()
                val sc = matchScore(tName, aName, expectedTitle, expectedArtist)
                if (sc > bestScore) {
                    bestScore = sc
                    bestObj = obj
                }
            }
            if (bestScore < 24 || bestObj == null) return@runCatching null
            val chosen = bestObj
            val release = chosen.optJSONArray("releases")?.optJSONObject(0)
            OfficialTrackMetadata(
                title = chosen.optString("title").ifBlank { expectedTitle },
                artist = chosen.optJSONArray("artist-credit")?.optJSONObject(0)?.optString("name").orEmpty().ifBlank { expectedArtist },
                album = release?.optString("title").orEmpty().ifBlank { "Single" },
                artworkUrl = "",
                releaseYear = release?.optString("date").orEmpty().take(4),
                isOfficialMatch = true,
                sourceName = "MusicBrainz",
                confidenceScore = bestScore
            )
        }
    }.getOrNull()

    private fun upgradeYouTubeThumbnailToSquareHint(url: String): String {
        if (url.isBlank()) return ""
        if (url.contains("googleusercontent.com") || url.contains("ggpht.com")) {
            return YouTubeCatalogService.upgradeArtworkUrl(url, 1200)
        }
        val vidMatch = Regex("""(?:i\.ytimg\.com|img\.youtube\.com)/vi/([A-Za-z0-9_-]{11})/""").find(url)
        if (vidMatch != null) {
            val vid = vidMatch.groupValues[1]
            // Probe maxresdefault -> sddefault -> hqdefault so unofficial uploads always get the crispest real thumbnail
            val candidates = listOf(
                "https://i.ytimg.com/vi/$vid/maxresdefault.jpg",
                "https://i.ytimg.com/vi/$vid/sddefault.jpg",
                "https://i.ytimg.com/vi/$vid/hqdefault.jpg"
            )
            for (cand in candidates) {
                val ok = runCatching {
                    val req = Request.Builder().url(cand).head().build()
                    client.newCall(req).execute().use { resp -> resp.isSuccessful && (resp.body?.contentLength() ?: 1L) != 1097L }
                }.getOrDefault(false)
                if (ok) return cand
            }
            return "https://i.ytimg.com/vi/$vid/hqdefault.jpg"
        }
        return url
            .replace("default.jpg", "hqdefault.jpg")
            .replace("mqdefault.jpg", "hqdefault.jpg")
    }

    private fun fetchFromItunes(
        query: String,
        expectedTitle: String,
        expectedArtist: String
    ): OfficialTrackMetadata? = runCatching {
        if (query.isBlank()) return@runCatching null
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://itunes.apple.com/search?term=$encoded&media=music&entity=song&limit=8"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "BOUNZE/3.0 (Android)")
            .get()
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching null
            val body = resp.body?.string().orEmpty()
            if (body.isBlank()) return@runCatching null
            val results = JSONObject(body).optJSONArray("results") ?: return@runCatching null
            if (results.length() == 0) return@runCatching null

            var bestObj: JSONObject? = null
            var bestScore = -1

            for (i in 0 until results.length()) {
                val obj = results.optJSONObject(i) ?: continue
                val tName = obj.optString("trackName")
                val aName = obj.optString("artistName")
                val albName = obj.optString("collectionName")
                val albArtist = obj.optString("collectionArtistName")
                var score = matchScore(tName, aName, expectedTitle, expectedArtist)
                if (isCompilationAlbumName(albName, expectedTitle) || albArtist.equals("Various Artists", ignoreCase = true)) {
                    score -= 75
                } else if (albName.isNotBlank() && normalizeText(albName).contains(normalizeText(expectedTitle))) {
                    score += 22
                }
                if (score > bestScore) {
                    bestScore = score
                    bestObj = obj
                }
            }

            if (bestScore < 22) return@runCatching null
            val chosen = bestObj ?: return@runCatching null
            val art100 = chosen.optString("artworkUrl100")
            val artHighRes = art100
                .replace("100x100bb", "3000x3000bb")
                .replace("100x100-", "3000x3000-")
            if (artHighRes.isBlank()) return@runCatching null

            OfficialTrackMetadata(
                title = chosen.optString("trackName").ifBlank { expectedTitle },
                artist = chosen.optString("artistName").ifBlank { expectedArtist },
                album = chosen.optString("collectionName").ifBlank { "Single" },
                artworkUrl = artHighRes,
                releaseYear = chosen.optString("releaseDate").take(4),
                genre = chosen.optString("primaryGenreName"),
                isOfficialMatch = true,
                sourceName = "iTunes",
                confidenceScore = bestScore
            )
        }
    }.getOrNull()

    private fun fetchFromDeezer(
        query: String,
        expectedTitle: String,
        expectedArtist: String
    ): OfficialTrackMetadata? = runCatching {
        if (query.isBlank()) return@runCatching null
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://api.deezer.com/search?q=$encoded&limit=8"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "BOUNZE/3.0 (Android)")
            .get()
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching null
            val body = resp.body?.string().orEmpty()
            if (body.isBlank()) return@runCatching null
            val data = JSONObject(body).optJSONArray("data") ?: return@runCatching null
            if (data.length() == 0) return@runCatching null

            var bestObj: JSONObject? = null
            var bestScore = -1
            for (i in 0 until data.length()) {
                val obj = data.optJSONObject(i) ?: continue
                val tName = obj.optString("title")
                val aName = obj.optJSONObject("artist")?.optString("name").orEmpty()
                val albName = obj.optJSONObject("album")?.optString("title").orEmpty()
                var score = matchScore(tName, aName, expectedTitle, expectedArtist)
                if (isCompilationAlbumName(albName, expectedTitle)) {
                    score -= 75
                } else if (albName.isNotBlank() && normalizeText(albName).contains(normalizeText(expectedTitle))) {
                    score += 22
                }
                if (score > bestScore) {
                    bestScore = score
                    bestObj = obj
                }
            }

            if (bestScore < 22) return@runCatching null
            val chosen = bestObj ?: return@runCatching null
            val albumObj = chosen.optJSONObject("album")
            val artistObj = chosen.optJSONObject("artist")
            val cover = albumObj?.optString("cover_xl")?.takeIf { it.isNotBlank() }
                ?: albumObj?.optString("cover_big").orEmpty()
            if (cover.isBlank()) return@runCatching null

            OfficialTrackMetadata(
                title = chosen.optString("title").ifBlank { expectedTitle },
                artist = artistObj?.optString("name").orEmpty().ifBlank { expectedArtist },
                album = albumObj?.optString("title").orEmpty().ifBlank { "Single" },
                artworkUrl = cover,
                isOfficialMatch = true,
                sourceName = "Deezer",
                confidenceScore = bestScore
            )
        }
    }.getOrNull()

    internal fun normalizeText(input: String): String {
        val decomposed = Normalizer.normalize(input, Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("""\p{InCombiningDiacriticalMarks}+"""), "")
            .lowercase(Locale.US)
            .replace(Regex("""[^\p{L}\p{N}\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    internal fun tokenOverlap(expectedNorm: String, candidateNorm: String): Float {
        val rawTokens = expectedNorm.split(" ").filter { it.isNotBlank() }
        val tokens = rawTokens.filter { it.length >= 2 }.ifEmpty { rawTokens }
        if (tokens.isEmpty()) return 0f
        val candWords = candidateNorm.split(" ").filter { it.isNotBlank() }.toSet()
        // Whole-word match prevents "star" from falsely matching "start", "starlight", or "superstar"
        val hits = tokens.count { tok -> tok in candWords }
        return hits.toFloat() / tokens.size.toFloat()
    }

    private val compilationAlbumKeywords = listOf(
        "eurovision", "song contest", "now that's what i call", "greatest hits",
        "best of", "compilation", "various artists", "top 40", "top hits",
        "summer hits", "party hits", "party mix", "100% hits", "essential hits",
        "mega hits", "chart hits", "pop hits", "melodifestivalen", "umk ", "sanremo "
    )

    internal fun isCompilationAlbumName(albumName: String, expectedTitle: String): Boolean {
        if (albumName.isBlank()) return false
        val lowAlb = albumName.lowercase(Locale.US)
        val lowExp = expectedTitle.lowercase(Locale.US)
        return compilationAlbumKeywords.any { kw ->
            lowAlb.contains(kw) && !lowExp.contains(kw)
        }
    }

    /**
     * Counts extra unmatched title words in [candidateNorm] beyond [expectedNorm] (ignoring artist name words
     * and common version noise) so "Wish upon a star" never beats exact match "Star"
     */
    internal fun extraTitleWordPenalty(expectedNorm: String, candidateNorm: String, expectedArtistNorm: String): Int {
        val expSet = expectedNorm.split(" ").filter { it.isNotBlank() }.toSet()
        val artSet = expectedArtistNorm.split(" ").filter { it.isNotBlank() }.toSet()
        val benignTags = setOf(
            "official", "audio", "video", "music", "mv", "hd", "4k", "hq", "topic",
            "feat", "ft", "ver", "version", "original", "remastered", "single", "edit", "explicit"
        )
        val candWords = candidateNorm.split(" ").filter { it.isNotBlank() }
        val extraCount = candWords.count { w ->
            w !in expSet && w !in artSet && w !in benignTags && !w.all { it.isDigit() }
        }
        val perWordWeight = if (expSet.size <= 2) 72 else 36
        val extraPenalty = extraCount * perWordWeight
        return if (expSet.size <= 2 && extraCount >= 2) (extraPenalty + 95).coerceAtMost(280) else extraPenalty.coerceAtMost(210)
    }

    private fun matchScore(
        candidateTitle: String,
        candidateArtist: String,
        expectedTitle: String,
        expectedArtist: String
    ): Int {
        val ct = normalizeText(candidateTitle)
        val ca = normalizeText(candidateArtist)
        val et = normalizeText(expectedTitle)
        val ea = normalizeText(expectedArtist)
        var score = 0

        if (ct == et && et.isNotBlank()) score += 36
        else if (et.isNotBlank() && (ct.contains(et) || et.contains(ct))) score += 10
        else score += (tokenOverlap(et, ct) * 8f).toInt()

        // Strictly penalize extra title words so "Wish upon a star" never overrides "Star"
        if (et.isNotBlank() && ct != et) {
            score -= extraTitleWordPenalty(et, ct, ea)
        }

        if (ea.isNotBlank() && ea != "youtube music") {
            if (ca == ea) score += 22
            else if (ca.contains(ea) || ea.contains(ca)) score += 13
            else {
                val artOv = tokenOverlap(ea, ca)
                if (artOv >= 0.5f) score += (artOv * 10f).toInt()
                else score -= 42
            }
        }

        val rawLow = candidateTitle.lowercase(Locale.US)
        if (rawLow.contains("karaoke") || rawLow.contains("tribute") || rawLow.contains("lullaby") || rawLow.contains("instrumental cover")) {
            score -= 14
        }
        return score
    }
}

/**
 * Dual-Version Official Stream Router (Strict Audio vs. Video Separation):
 *
 * **AUDIO MODE (`resolveBestOfficialAudioItem`)**:
 *   Strictly targets clean studio masters (**YouTube Music "- Topic" Art Tracks -> Official Audio**).
 *   Rejects music videos, live performances, MV skits, covers, reactions, and slowed/reverb edits.
 *
 * **VIDEO MODE (`resolveBestOfficialVideoItem`)**:
 * Runs a strict 3-tier waterfall so switching from Audio -> Video never shows static album covers:
 *     Tier 1: **Official Music Video** (`Official Music Video`, `Official M/V`, `Official Video`)
 *     Tier 2: **Official Performance Video** (`Performance Video`, `Live Performance`, `The First Take`, `COLORS`, `Stage`)
 *     Tier 3: **Official Visualizer** (STRICTLY from the official artist / VEVO / label channel only)
 */
object YouTubeStreamVersionRouter {

    private val audioVersionCache = ConcurrentHashMap<String, RoutedStreamCandidate>()
    private val videoVersionCache = ConcurrentHashMap<String, RoutedStreamCandidate>()

    private val commonRejectKeywords = listOf(
        "lyric video",
        "lyrics video",
        "color coded",
        "han/rom/eng",
        "kan/rom/eng",
        "slowed",
        "reverb",
        "nightcore",
        "sped up",
        "8d audio",
        "karaoke",
        "instrumental",
        "type beat",
        "reaction",
        "reacts to",
        "cover by",
        "piano cover",
        "guitar cover",
        "drum cover",
        "dance cover",
        "tutorial",
        "teaser",
        "trailer",
        "behind the scenes",
        "making of",
        "interview",
        "unboxing",
        "full album",
        "1 hour",
        "loop"
    )

    private val audioRejectKeywords = commonRejectKeywords + listOf(
        "official music video",
        "official video",
        "music video",
        "official m/v",
        "official mv",
        " m/v",
        "(m/v)",
        "[m/v]",
        " mv",
        "(mv)",
        "[mv]",
        "live performance",
        "performance video",
        "live at",
        "live from",
        "concert",
        "fancam",
        "推しカメラ",
        "チッケム",
        "직캠",
        "solo cam",
        "focus cam",
        "member cam",
        "facecam",
        "performance",
        "stage",
        "theme song video",
        "stage mix",
        "choreography",
        "dance practice",
        "visualizer",
        "visualiser"
    )

    private val videoRejectKeywords = commonRejectKeywords + listOf(
        "official audio",
        "audio only",
        "(audio)",
        "[audio]",
        "auto-generated by youtube",
        "provided to youtube by"
    )

    private val mvKeywords = listOf(
        "official music video",
        "official video",
        "official m/v",
        "official mv",
        "music video",
        " m/v",
        "(m/v)",
        "[m/v]",
        " mv",
        "(mv)",
        "[mv]"
    )

    private val performanceKeywords = listOf(
        "official performance",
        "performance video",
        "live performance",
        "official live",
        "live session",
        "studio live",
        "live from",
        "live at",
        "stage mix",
        "special clip",
        "choreography video",
        "dance practice",
        "tiny desk",
        "vevo live",
        "the first take",
        "it's live",
        "colors show",
        "open mic"
    )

    private val visualizerKeywords = listOf(
        "official visualizer",
        "official visualiser",
        "visualizer",
        "visualiser",
        "official canvas"
    )

    private val trustedOfficialLabelChannels = listOf(
        "vevo",
        "hybe labels",
        "smtown",
        "jyp entertainment",
        "yg entertainment",
        "starship",
        "cube entertainment",
        "1thek",
        "stone music entertainment",
        "warner records",
        "atlantic records",
        "republic records",
        "columbia records",
        "interscope",
        "universal music",
        "sony music",
        "rca records",
        "capitol records",
        "avex",
        "toho animation",
        "king records",
        "eurovision song contest",
        "junior eurovision song contest",
        "colors",
        "the first take",
        "npr music",
        "genius",
        "bbc radio 1"
    )

    fun clearCache() {
        audioVersionCache.clear()
        videoVersionCache.clear()
    }

    suspend fun resolveDualStreamPair(
        sourceItem: YtMusicItem,
        officialMeta: OfficialTrackMetadata? = null
    ): DualRoutedStreamPair = coroutineScope {
        val audioDef = async { resolveDetailedAudioCandidate(sourceItem, officialMeta) }
        val videoDef = async { resolveDetailedVideoCandidate(sourceItem, officialMeta) }
        DualRoutedStreamPair(audioDef.await(), videoDef.await())
    }

    suspend fun resolveBestOfficialAudioItem(
        sourceItem: YtMusicItem,
        officialMeta: OfficialTrackMetadata? = null
    ): YtMusicItem = resolveDetailedAudioCandidate(sourceItem, officialMeta).item

    suspend fun resolveBestOfficialVideoItem(
        sourceItem: YtMusicItem,
        officialMeta: OfficialTrackMetadata? = null
    ): YtMusicItem = resolveDetailedVideoCandidate(sourceItem, officialMeta).item

    private fun isExplicitUserChosenNonOfficial(title: String): Boolean {
        val low = title.lowercase(Locale.US)
        return listOf(
            "cover", "live", "fancam",
        "推しカメラ",
        "チッケム",
        "직캠",
        "solo cam",
        "focus cam",
        "member cam",
        "facecam",
        "performance",
        "stage",
        "theme song video", "remix", "slowed", "sped up", "reverb",
            "nightcore", "acoustic", "karaoke", "instrumental", "mashup",
            "lyric video", "lyrics", "stage", "concert", "unplugged", "first take",
            "tiny desk", "colors", "piano", "guitar", "eurovision"
        ).any { low.contains(it) }
    }

    private fun isGenericAlbumName(album: String): Boolean {
        val low = album.trim().lowercase(Locale.US)
        return low.isBlank() || low in setOf(
            "youtube music", "official audio", "single", "music video",
            "youtube stream", "youtube video", "offline downloads", "video"
        )
    }

    suspend fun resolveDetailedAudioCandidate(
        sourceItem: YtMusicItem,
        officialMeta: OfficialTrackMetadata? = null
    ): RoutedStreamCandidate = withContext(Dispatchers.IO) {
        // 1. Respect explicitly locked UNOFFICIAL user uploads (covers, fancams, fan remixes, etc.) directly
        // Official Music Videos are NOT locked here so Video -> Audio switching always upgrades to Official Audio
        if (ExactVideoSelectionLock.isUnofficialLocked(sourceItem.videoId)) {
            return@withContext RoutedStreamCandidate(
                item = sourceItem,
                isOfficialAudioVersion = false,
                isOfficialVideoVersion = sourceItem.isVideo,
                qualityScore = 95,
                tierBadge = "SELECTED AUDIO"
            )
        }
        // 2. Respect authentic "- Topic" Art Tracks directly | NEVER short-circuit unverified album videoIds
        //    because YouTube Music albums frequently link a song row directly to its Official Music Video ID!
        //    Non-Topic album tracks MUST run through YouTube Music SONGS lookup to guarantee pure studio audio.
        if (sourceItem.videoId.length == 11 &&
            !sourceItem.isVideo &&
            !looksLikeVideoTitle(sourceItem.title) &&
            !OfficialVideoFilter.isLikelyUnofficialUpload(sourceItem) &&
            isTopicChannel(sourceItem.artist)
        ) {
            return@withContext RoutedStreamCandidate(
                item = sourceItem.copy(isVideo = false),
                isOfficialAudioVersion = true,
                isOfficialVideoVersion = false,
                qualityScore = 98,
                tierBadge = OfficialAudioTier.TOPIC_ART_TRACK.badge
            )
        }
        // 3. Respect user-clicked non-official uploads (covers, live stages, remixes, slowed, acoustic, etc.)
        // in BOTH Audio and Video modes so user's exact chosen upload is never swapped to studio Topic audio
        if (sourceItem.videoId.length == 11 &&
            (isExplicitUserChosenNonOfficial(sourceItem.title) || OfficialVideoFilter.isLikelyUnofficialUpload(sourceItem))
        ) {
            return@withContext RoutedStreamCandidate(
                item = sourceItem.copy(isVideo = false),
                isOfficialAudioVersion = false,
                isOfficialVideoVersion = false,
                qualityScore = 88,
                tierBadge = "SELECTED AUDIO"
            )
        }
        val rawRequestedTitle = sourceItem.title.ifBlank { officialMeta?.title.orEmpty() }
        val rawRequestedArtist = sourceItem.artist
            .replace(Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""VEVO$""", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { officialMeta?.artist.orEmpty() }
        val requestedAlbum = sourceItem.album.takeUnless { isGenericAlbumName(it) }.orEmpty()
        // Combine title + album context so Live / Acoustic / Deluxe album context is never lost
        val versionSpecSource = listOf(rawRequestedTitle, requestedAlbum).filter { it.isNotBlank() }.joinToString(" ")
        val (cleanedTitle, cleanedArtist) = YouTubeOfficialMetadataResolver.cleanYouTubeTitleAndArtist(
            officialMeta?.title?.takeIf {
                it.isNotBlank() && requestedAlbum.isBlank() && TrackVersionGuard.isVersionCompatible(versionSpecSource, it)
            } ?: rawRequestedTitle,
            rawRequestedArtist.ifBlank { officialMeta?.artist.orEmpty() }
        )
        val reqVariantsKey = TrackVersionGuard.extractVariants(versionSpecSource).sorted().joinToString(",")
        val albKey = YouTubeOfficialMetadataResolver.normalizeText(requestedAlbum)
        val cacheKey = "${YouTubeOfficialMetadataResolver.normalizeText(cleanedArtist)}|${YouTubeOfficialMetadataResolver.normalizeText(cleanedTitle)}|$albKey|$reqVariantsKey"
        audioVersionCache[cacheKey]?.let { return@withContext it }

        val sourceScore = scoreAudioCandidate(
            item = sourceItem,
            expectedTitle = cleanedTitle,
            expectedArtist = cleanedArtist,
            targetDurationSec = sourceItem.durationSec,
            rawRequestedTitle = versionSpecSource,
            expectedAlbum = requestedAlbum
        )
        if (isTopicChannel(sourceItem.artist) && !looksLikeVideoTitle(sourceItem.title) && sourceScore >= 55) {
            return@withContext RoutedStreamCandidate(
                item = sourceItem.copy(isVideo = false),
                isOfficialAudioVersion = true,
                isOfficialVideoVersion = false,
                qualityScore = sourceScore,
                tierBadge = OfficialAudioTier.TOPIC_ART_TRACK.badge
            ).also { audioVersionCache[cacheKey] = it }
        }

        val versionAwareQuery = TrackVersionGuard.buildVersionAwareQuery(rawRequestedTitle, cleanedArtist.ifBlank { rawRequestedArtist })
        val baseQuery = versionAwareQuery.ifBlank {
            listOf(cleanedArtist, cleanedTitle)
                .filter { it.isNotBlank() && !it.equals("YouTube Music", ignoreCase = true) }
                .joinToString(" ")
        }
        val albumAwareQuery = if (requestedAlbum.isNotBlank() &&
            !baseQuery.lowercase(Locale.US).contains(requestedAlbum.lowercase(Locale.US))
        ) {
            "$baseQuery $requestedAlbum"
        } else {
            baseQuery
        }

        // strict AUDIO MODE ROUTING:
        // 1. Query YouTube Music's dedicated SONGS catalog (pure official "- Topic" Art Tracks / Album Tracks) FIRST
        // 2. Also query with album context when a specific album was requested, plus explicit "official audio".
        val (officialCatalogSongs, albumCatalogSongs, explicitAudioHits) = coroutineScope {
            val a = async {
                runCatching {
                    YouTubeCatalogService.searchOfficialSongs(baseQuery, maxItems = 18)
                }.getOrDefault(emptyList()).map { s ->
                    s.copy(isVideo = false, album = s.album.ifBlank { "Official Audio" })
                }
            }
            val b = async {
                if (albumAwareQuery != baseQuery) {
                    runCatching {
                        YouTubeCatalogService.searchOfficialSongs(albumAwareQuery, maxItems = 14)
                    }.getOrDefault(emptyList()).map { s ->
                        s.copy(isVideo = false, album = s.album.ifBlank { requestedAlbum.ifBlank { "Official Audio" } })
                    }
                } else emptyList()
            }
            val c = async { safeSearch("$albumAwareQuery official audio", videosOnly = false) }
            Triple(a.await(), b.await(), c.await())
        }

        val sourceLooksLikeMv = sourceItem.isVideo || looksLikeVideoTitle(sourceItem.title)
        val pool = (albumCatalogSongs + officialCatalogSongs + explicitAudioHits)
            .distinctBy { it.videoId }
            .filter { it.videoId.isNotBlank() }

        var bestItem: YtMusicItem? = null
        var bestScore = Int.MIN_VALUE

        for (cand in pool) {
            // When switching FROM a Music Video to Audio mode, never pick the exact same MV videoId
            if (sourceLooksLikeMv && cand.videoId == sourceItem.videoId) continue
            // Never swap to an unrequested language or edition variant (e.g. Live -> Studio, Polish -> English)
            val candVersionText = listOf(cand.title, cand.album.takeUnless { isGenericAlbumName(it) }.orEmpty())
                .filter { it.isNotBlank() }
                .joinToString(" ")
            if (!TrackVersionGuard.isVersionCompatible(versionSpecSource, candVersionText)) continue
            val s = scoreAudioCandidate(
                item = cand,
                expectedTitle = cleanedTitle,
                expectedArtist = cleanedArtist,
                targetDurationSec = sourceItem.durationSec,
                rawRequestedTitle = versionSpecSource,
                expectedAlbum = requestedAlbum
            )
            if (s > bestScore) {
                bestScore = s
                bestItem = cand
            }
        }

        val chosen = if (bestItem != null && (
                (sourceLooksLikeMv && bestScore >= 36) ||
                    (sourceItem.videoId.length != 11 && bestScore >= 24) ||
                    (bestScore >= 52 && bestScore > sourceScore)
                )
        ) {
            val tier = when {
                isTopicChannel(bestItem.artist) -> OfficialAudioTier.TOPIC_ART_TRACK
                bestItem.album.equals("Official Audio", ignoreCase = true) ||
                    bestItem.title.lowercase(Locale.US).contains("official audio") -> OfficialAudioTier.OFFICIAL_AUDIO
                else -> OfficialAudioTier.STUDIO_AUDIO
            }
            RoutedStreamCandidate(
                item = bestItem.copy(isVideo = false),
                isOfficialAudioVersion = true,
                isOfficialVideoVersion = false,
                qualityScore = bestScore,
                tierBadge = tier.badge
            )
        } else {
            RoutedStreamCandidate(
                item = sourceItem.copy(isVideo = false),
                isOfficialAudioVersion = sourceScore >= 45 && !sourceLooksLikeMv,
                isOfficialVideoVersion = false,
                qualityScore = sourceScore.coerceAtLeast(0),
                tierBadge = if (sourceScore >= 45 && !sourceLooksLikeMv) OfficialAudioTier.OFFICIAL_AUDIO.badge else OfficialAudioTier.FALLBACK_ORIGINAL.badge
            )
        }

        audioVersionCache[cacheKey] = chosen
        chosen
    }

    suspend fun resolveDetailedVideoCandidate(
        sourceItem: YtMusicItem,
        officialMeta: OfficialTrackMetadata? = null
    ): RoutedStreamCandidate = withContext(Dispatchers.IO) {
        // 1. Respect explicitly locked UNOFFICIAL user uploads directly without EVER swapping
        if (ExactVideoSelectionLock.isUnofficialLocked(sourceItem.videoId)) {
            return@withContext RoutedStreamCandidate(
                item = sourceItem.copy(isVideo = true),
                isOfficialAudioVersion = false,
                isOfficialVideoVersion = true,
                qualityScore = 96,
                tierBadge = "SELECTED VIDEO"
            )
        }
        // Respect user-clicked non-official videos (covers, fancams, live stages, lyric videos, remixes, etc.) directly
        if (sourceItem.videoId.length == 11 && sourceItem.isVideo && isExplicitUserChosenNonOfficial(sourceItem.title)) {
            return@withContext RoutedStreamCandidate(
                item = sourceItem.copy(isVideo = true),
                isOfficialAudioVersion = false,
                isOfficialVideoVersion = true,
                qualityScore = 82,
                tierBadge = "SELECTED VIDEO"
            )
        }
        val rawRequestedTitle = sourceItem.title.ifBlank { officialMeta?.title.orEmpty() }
        val (cleanedTitle, cleanedArtist) = YouTubeOfficialMetadataResolver.cleanYouTubeTitleAndArtist(
            officialMeta?.title?.takeIf { it.isNotBlank() && TrackVersionGuard.isVersionCompatible(rawRequestedTitle, it) }
                ?: sourceItem.title,
            officialMeta?.artist?.takeIf { it.isNotBlank() } ?: sourceItem.artist
        )
        // Strip album-edition suffixes like "(Remastered 2023)" / "(Deluxe)" when looking up the Official MV
        // so switching Audio -> Video always finds the true Official Music Video instead of failing back to Topic audio
        val mvCleanTitle = cleanedTitle
            .replace(Regex("""\s*[\(\[]\s*(?:\d{4}\s+)?(?:remaster(?:ed)?|deluxe|bonus\s+track|album\s+ver(?:sion)?|explicit|clean|standard|mono|stereo)[^\)\]]*[\)\]]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*-\s*(?:\d{4}\s+)?remaster(?:ed)?$""", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { cleanedTitle }
        val reqVariantsKey = TrackVersionGuard.extractVariants(mvCleanTitle).sorted().joinToString(",")
        val cacheKey = "${YouTubeOfficialMetadataResolver.normalizeText(cleanedArtist)}|${YouTubeOfficialMetadataResolver.normalizeText(mvCleanTitle)}|$reqVariantsKey|${sourceItem.videoId}|${sourceItem.isVideo}"
        videoVersionCache[cacheKey]?.let { return@withContext it }

        // only keep sourceItem directly if it was ALREADY an actual Official Video stream (never short-circuit an Audio Art Track!)
        if (sourceItem.isVideo && !isTopicChannel(sourceItem.artist)) {
            val sourceMvScore = scoreVideoCandidateForTier(
                item = sourceItem,
                expectedTitle = mvCleanTitle,
                expectedArtist = cleanedArtist,
                targetDurationSec = sourceItem.durationSec,
                tier = OfficialVideoTier.OFFICIAL_MV,
                requireStrictArtistOfficial = false
            )
            if (sourceMvScore >= 62) {
                return@withContext RoutedStreamCandidate(
                    item = sourceItem.copy(isVideo = true),
                    isOfficialAudioVersion = false,
                    isOfficialVideoVersion = true,
                    qualityScore = sourceMvScore,
                    tierBadge = OfficialVideoTier.OFFICIAL_MV.badge
                ).also { videoVersionCache[cacheKey] = it }
            }
        }

        val versionAwareQuery = TrackVersionGuard.buildVersionAwareQuery(mvCleanTitle, cleanedArtist.ifBlank { sourceItem.artist })
        val baseQuery = versionAwareQuery.ifBlank {
            listOf(cleanedArtist, mvCleanTitle)
                .filter { it.isNotBlank() && !it.equals("YouTube Music", ignoreCase = true) }
                .joinToString(" ")
        }

        // strict VIDEO MODE ROUTING:
        // Whenever switching from Audio mode (!sourceItem.isVideo) or a "- Topic" Art Track,
        // always exclude sourceItem.videoId so Video mode never settles for the static album cover track
        val excludeAudioVid = if (!sourceItem.isVideo || isTopicChannel(sourceItem.artist)) sourceItem.videoId else ""

        // TIER 1: Official Music Video (parallel YouTube Music Official Videos + MV searches for maximum accuracy)
        val combinedMvHits = coroutineScope {
            val ytCatalogVids = async {
                runCatching { YouTubeCatalogService.searchOfficialVideos(baseQuery, maxItems = 18) }
                    .getOrDefault(emptyList())
            }
            val mvPrimary = async { safeSearch("$baseQuery official music video", videosOnly = true) }
            val mvAlt = async { safeSearch("$baseQuery official mv", videosOnly = true) }
            val mvBroad = async { safeSearch("$baseQuery official video", videosOnly = true) }
            (ytCatalogVids.await() + mvPrimary.await() + mvAlt.await() + mvBroad.await())
                .distinctBy { it.videoId }
        }
        pickBestVideoForTier(
            candidates = combinedMvHits,
            expectedTitle = mvCleanTitle,
            expectedArtist = cleanedArtist,
            targetDurationSec = sourceItem.durationSec,
            excludeVideoId = excludeAudioVid,
            tier = OfficialVideoTier.OFFICIAL_MV,
            requireStrictArtistOfficial = false
        )?.let { winner ->
            cacheVideo(cacheKey, winner)
            return@withContext winner
        }

        // TIER 2: Official Performance Video (Live Performance / Stage / First Take / COLORS)
        val perfHits = safeSearch("$baseQuery official live performance video", videosOnly = true)
        pickBestVideoForTier(
            candidates = perfHits,
            expectedTitle = mvCleanTitle,
            expectedArtist = cleanedArtist,
            targetDurationSec = sourceItem.durationSec,
            excludeVideoId = excludeAudioVid,
            tier = OfficialVideoTier.PERFORMANCE,
            requireStrictArtistOfficial = false
        )?.let { winner ->
            cacheVideo(cacheKey, winner)
            return@withContext winner
        }

        // TIER 3: Official Visualizer (STRICTLY from the official artist / VEVO / label channel)
        val visHits = safeSearch("$baseQuery official visualizer", videosOnly = true)
        pickBestVideoForTier(
            candidates = visHits,
            expectedTitle = mvCleanTitle,
            expectedArtist = cleanedArtist,
            targetDurationSec = sourceItem.durationSec,
            excludeVideoId = excludeAudioVid,
            tier = OfficialVideoTier.OFFICIAL_VISUALIZER,
            requireStrictArtistOfficial = true
        )?.let { winner ->
            cacheVideo(cacheKey, winner)
            return@withContext winner
        }

        // Fallback if genuinely no MV, performance, or artist-official visualizer exists anywhere
        RoutedStreamCandidate(
            item = sourceItem.copy(isVideo = true),
            isOfficialAudioVersion = false,
            isOfficialVideoVersion = false,
            qualityScore = 0,
            tierBadge = OfficialVideoTier.FALLBACK_ORIGINAL.badge
        ).also { cacheVideo(cacheKey, it) }
    }

    private fun cacheVideo(key: String, value: RoutedStreamCandidate) {
        if (videoVersionCache.size >= 300) {
            videoVersionCache.keys.take(60).forEach { videoVersionCache.remove(it) }
        }
        videoVersionCache[key] = value
    }

    private suspend fun safeSearch(query: String, videosOnly: Boolean): List<YtMusicItem> {
        if (query.isBlank()) return emptyList()
        return runCatching {
            YouTubeMusicService.searchMusic(query, videosOnly = videosOnly)
        }.getOrDefault(emptyList())
    }

    private fun pickBestVideoForTier(
        candidates: List<YtMusicItem>,
        expectedTitle: String,
        expectedArtist: String,
        targetDurationSec: Long,
        excludeVideoId: String,
        tier: OfficialVideoTier,
        requireStrictArtistOfficial: Boolean
    ): RoutedStreamCandidate? {
        var bestItem: YtMusicItem? = null
        var bestScore = Int.MIN_VALUE

        for (cand in candidates.take(15)) {
            if (cand.videoId.isBlank() || cand.videoId == excludeVideoId) continue
            val s = scoreVideoCandidateForTier(
                item = cand,
                expectedTitle = expectedTitle,
                expectedArtist = expectedArtist,
                targetDurationSec = targetDurationSec,
                tier = tier,
                requireStrictArtistOfficial = requireStrictArtistOfficial
            )
            if (s > bestScore) {
                bestScore = s
                bestItem = cand
            }
        }

        val minThreshold = if (requireStrictArtistOfficial) 52 else 44
        val chosen = bestItem ?: return null
        if (bestScore < minThreshold) return null

        return RoutedStreamCandidate(
            item = chosen.copy(isVideo = true),
            isOfficialAudioVersion = false,
            isOfficialVideoVersion = true,
            qualityScore = bestScore,
            tierBadge = tier.badge
        )
    }

    private fun scoreAudioCandidate(
        item: YtMusicItem,
        expectedTitle: String,
        expectedArtist: String,
        targetDurationSec: Long,
        rawRequestedTitle: String = expectedTitle,
        expectedAlbum: String = ""
    ): Int {
        val rawTitleLow = item.title.lowercase(Locale.US)
        val rawArtistLow = item.artist.lowercase(Locale.US)
        if (audioRejectKeywords.any { rawTitleLow.contains(it) }) return -160
        // HARD-BAN Music Videos in Audio mode so Audio mode never plays MV intros/SFX
        if (mvKeywords.any { rawTitleLow.contains(it) }) return -240
        if (item.isVideo && !isTopicChannel(item.artist) && !rawTitleLow.contains("official audio") && !rawTitleLow.contains("(audio)")) {
            return -220
        }
        val candVersionText = listOf(item.title, item.album.takeUnless { isGenericAlbumName(it) }.orEmpty())
            .filter { it.isNotBlank() }
            .joinToString(" ")
        if (!TrackVersionGuard.isVersionCompatible(rawRequestedTitle, candVersionText)) return -200

        val normTitle = YouTubeOfficialMetadataResolver.normalizeText(item.title)
        val normExpectedTitle = YouTubeOfficialMetadataResolver.normalizeText(expectedTitle)
        val titleRatio = YouTubeOfficialMetadataResolver.tokenOverlap(normExpectedTitle, normTitle)
        if (titleRatio < 0.55f) return -120

        val normArtist = YouTubeOfficialMetadataResolver.normalizeText(
            item.artist.replace(" - Topic", "", ignoreCase = true).replace("VEVO", "", ignoreCase = true)
        )
        val normExpectedArtist = YouTubeOfficialMetadataResolver.normalizeText(expectedArtist)
        val isArtistMatch = normExpectedArtist.isNotBlank() &&
            (normArtist.contains(normExpectedArtist) ||
                normExpectedArtist.contains(normArtist) ||
                YouTubeOfficialMetadataResolver.tokenOverlap(normExpectedArtist, normArtist) >= 0.5f)
        val titleHasArtist = normExpectedArtist.isNotBlank() &&
            (normTitle.contains(normExpectedArtist) ||
                YouTubeOfficialMetadataResolver.tokenOverlap(normExpectedArtist, normTitle) >= 0.5f)
        val isTrustedLabel = trustedOfficialLabelChannels.any { rawArtistLow.contains(it) }

        // strict ARTIST GUARD: never play another artist's track
        if (normExpectedArtist.length >= 2 && !isArtistMatch && !titleHasArtist && !isTrustedLabel) {
            return -220
        }

        var score = (titleRatio * 42f).toInt()
        // Exact title match massive boost + strict extra-word penalty so "Star" never plays "Wish upon a star"
        val cleanCandTitle = YouTubeOfficialMetadataResolver.normalizeText(
            YouTubeOfficialMetadataResolver.cleanYouTubeTitleAndArtist(item.title, item.artist).first
        )
        if (cleanCandTitle == normExpectedTitle && normExpectedTitle.isNotBlank()) {
            score += 96
        } else if (normExpectedTitle.isNotBlank()) {
            score -= YouTubeOfficialMetadataResolver.extraTitleWordPenalty(normExpectedTitle, cleanCandTitle, normExpectedArtist)
        }
        if (isTopicChannel(item.artist)) score += 66
        else if (item.album.equals("Official Audio", ignoreCase = true) && !item.isVideo) score += 58
        else if (rawTitleLow.contains("official audio") || rawTitleLow.contains("(audio)") || rawTitleLow.contains("[audio]")) score += 50
        else if (!item.isVideo) score += 36

        if (visualizerKeywords.any { rawTitleLow.contains(it) }) score -= 60
        if (rawArtistLow.contains("vevo") && !rawTitleLow.contains("audio")) score -= 60

        if (isArtistMatch) score += 40
        else if (isTrustedLabel) score += 16
        else if (titleHasArtist) score += 12

        // Strong album fidelity bonus so clicking a track from Album A prefers Album A over Album B
        val normExpectedAlbum = YouTubeOfficialMetadataResolver.normalizeText(expectedAlbum)
        if (normExpectedAlbum.length >= 2) {
            val normCandAlbum = YouTubeOfficialMetadataResolver.normalizeText(item.album)
            when {
                normCandAlbum == normExpectedAlbum -> score += 65
                normCandAlbum.isNotBlank() && (normCandAlbum.contains(normExpectedAlbum) || normExpectedAlbum.contains(normCandAlbum)) -> score += 45
                normTitle.contains(normExpectedAlbum) -> score += 28
            }
        }

        if (targetDurationSec > 30L && item.durationSec > 0L) {
            val diff = abs(item.durationSec - targetDurationSec)
            when {
                diff <= 10L -> score += 22
                diff <= 30L -> score += 10
                diff > 120L -> score -= 42
            }
        }
        // Version & edition fidelity adjustment (e.g. preserves Live/Polish/Eurovision/Acoustic vs Studio/English Version)
        val versionAdj = TrackVersionGuard.scoreCandidate(rawRequestedTitle, expectedArtist, item)
        score += (versionAdj / 5).coerceIn(-75, 60)
        return score
    }

    private fun scoreVideoCandidateForTier(
        item: YtMusicItem,
        expectedTitle: String,
        expectedArtist: String,
        targetDurationSec: Long,
        tier: OfficialVideoTier,
        requireStrictArtistOfficial: Boolean
    ): Int {
        val rawTitleLow = item.title.lowercase(Locale.US)
        val rawArtistLow = item.artist.lowercase(Locale.US)

        // Never allow "- Topic" album-cover Art Tracks, fan lyric/tekst uploads, or audio-only uploads in Video mode
        if (isTopicChannel(item.artist)) return -120
        if (videoRejectKeywords.any { rawTitleLow.contains(it) }) return -100
        val filterScore = OfficialVideoFilter.scoreOfficialVideo(item, expectedArtist, expectedTitle)
        if (filterScore <= -200) return -160
        if (!TrackVersionGuard.isVersionCompatible(expectedTitle, item.title, allowLiveForVideo = true)) return -140

        val normTitle = YouTubeOfficialMetadataResolver.normalizeText(item.title)
        val normExpectedTitle = YouTubeOfficialMetadataResolver.normalizeText(expectedTitle)
        val titleRatio = YouTubeOfficialMetadataResolver.tokenOverlap(normExpectedTitle, normTitle)
        if (titleRatio < 0.55f) return -80

        val normArtist = YouTubeOfficialMetadataResolver.normalizeText(
            item.artist.replace("VEVO", "", ignoreCase = true)
        )
        val normExpectedArtist = YouTubeOfficialMetadataResolver.normalizeText(expectedArtist)
        val isArtistChannelMatch = normExpectedArtist.isNotBlank() &&
            (normArtist.contains(normExpectedArtist) ||
                normExpectedArtist.contains(normArtist) ||
                YouTubeOfficialMetadataResolver.tokenOverlap(normExpectedArtist, normArtist) >= 0.5f)
        val isTrustedLabel = trustedOfficialLabelChannels.any { rawArtistLow.contains(it) }
        val isOfficialChannel = isArtistChannelMatch || isTrustedLabel

        // Strict requirement for Tier 3 (Official Visualizer): MUST be from official artist / VEVO / label
        if (requireStrictArtistOfficial && !isOfficialChannel) return -100

        val tierKeywords = when (tier) {
            OfficialVideoTier.OFFICIAL_MV -> mvKeywords
            OfficialVideoTier.PERFORMANCE -> performanceKeywords
            OfficialVideoTier.OFFICIAL_VISUALIZER -> visualizerKeywords
            OfficialVideoTier.FALLBACK_ORIGINAL -> emptyList()
        }
        val hasTierKeyword = tierKeywords.any { rawTitleLow.contains(it) }
        val isAudioUpload = rawTitleLow.contains("official audio") || rawTitleLow.contains("(audio)") || rawTitleLow.contains("[audio]")
        if (isAudioUpload) return -110

        // Allow genuine Official Music Videos on VEVO / Official Artist Channels even when the artist
        // omits the literal "(Official Video)" tag (e.g. "Billie Eilish - BIRDS OF A FEATHER")
        if (!hasTierKeyword) {
            val isUnlabeledOfficialMv = tier == OfficialVideoTier.OFFICIAL_MV &&
                isOfficialChannel &&
                !visualizerKeywords.any { rawTitleLow.contains(it) } &&
                !performanceKeywords.any { rawTitleLow.contains(it) }
            if (!isUnlabeledOfficialMv) return -90
        }

        // Prevent visualizers from winning Tier 1 (Official MV)
        if (tier == OfficialVideoTier.OFFICIAL_MV && visualizerKeywords.any { rawTitleLow.contains(it) }) {
            return -90
        }

        var score = (titleRatio * 40f).toInt()
        val cleanCandVidTitle = YouTubeOfficialMetadataResolver.normalizeText(
            YouTubeOfficialMetadataResolver.cleanYouTubeTitleAndArtist(item.title, item.artist).first
        )
        if (cleanCandVidTitle == normExpectedTitle && normExpectedTitle.isNotBlank()) {
            score += 60
        } else if (normExpectedTitle.isNotBlank()) {
            score -= YouTubeOfficialMetadataResolver.extraTitleWordPenalty(normExpectedTitle, cleanCandVidTitle, normExpectedArtist)
        }
        if (isArtistChannelMatch) score += 44
        else if (isTrustedLabel) score += 32
        else if (normExpectedArtist.isNotBlank() && YouTubeOfficialMetadataResolver.tokenOverlap(normExpectedArtist, normTitle) >= 0.5f) score += 16
        else score -= 28

        if (rawTitleLow.contains("official")) score += 20
        if (tier == OfficialVideoTier.OFFICIAL_MV &&
            (rawTitleLow.contains("official music video") || rawTitleLow.contains("official m/v"))
        ) {
            score += 18
        }

        if (targetDurationSec > 30L && item.durationSec > 0L) {
            val diff = abs(item.durationSec - targetDurationSec)
            when {
                diff <= 20L -> score += 16
                diff <= 75L -> score += 8
                diff > 240L -> score -= 35
            }
        }
        return score
    }

    private fun isTopicChannel(channel: String): Boolean {
        val low = channel.lowercase(Locale.US).trim()
        return low.endsWith("- topic") || low.contains(" - topic")
    }

    private fun looksLikeVideoTitle(title: String): Boolean {
        val low = title.lowercase(Locale.US)
        return mvKeywords.any { low.contains(it) } ||
            performanceKeywords.any { low.contains(it) } ||
            visualizerKeywords.any { low.contains(it) }
    }
}
