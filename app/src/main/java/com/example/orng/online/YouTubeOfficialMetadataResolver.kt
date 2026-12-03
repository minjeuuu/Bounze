package com.example.orng.online

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class OfficialTrackMetadata(
    val title: String,
    val artist: String,
    val album: String,
    val artworkUrl: String,
    val releaseYear: String = "",
    val genre: String = "",
    val isOfficialMatch: Boolean = false,
    val sourceName: String = "YouTube"
)

data class RoutedStreamCandidate(
    val item: YtMusicItem,
    val isOfficialAudioVersion: Boolean,
    val isOfficialVideoVersion: Boolean,
    val qualityScore: Int
)

/**
 * 3-Tier Official Studio Metadata Resolver:
 * 1. Aggressively strips YouTube video clutter (`(Official Music Video)`, `[4K]`, `Eurovision 2019 / Country`,
 *    `feat.`, `VEVO`, `- Topic`, `| ...`) into clean studio search queries.
 * 2. Races/chains iTunes Search API (1000x1000 square cover) -> Deezer API (`cover_xl`) ->
 *    Fallback cleaned query without parentheticals/featured artists so tracks ALWAYS get
 *    official square album art and clean metadata instead of raw 16:9 YouTube thumbnails.
 */
object YouTubeOfficialMetadataResolver {

    private val cache = ConcurrentHashMap<String, OfficialTrackMetadata>()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .callTimeout(7, TimeUnit.SECONDS)
            .connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
            .build()
    }

    private val noiseBracketRegex = Regex(
        """(?i)[\(\[\{]\s*(?:official\s*(?:music\s*)?(?:video|audio|lyric(?:s)?\s*video|visualizer|mv|m/v|performance(?:\s*video)?|live(?:\s*performance)?|stage|hd|4k|8k|hd\s*remaster)|lyric(?:s)?|audio\s*only|music\s*video|m/v|mv|hq|hd|4k|visualizer|color\s*coded(?:\s*lyrics)?|eng\s*sub|full\s*ver\.?|topic|eurovision[^)\]\}]*|junior\s*eurovision[^)\]\}]*|national\s*final[^)\]\}]*|live\s+at[^)\]\}]*)\s*[\)\]\}]"""
    )
    private val trailingNoiseRegex = Regex(
        """(?i)\s*(?:\||//|—|–|-)\s*(?:official\s*(?:music\s*)?(?:video|audio|mv|m/v|lyric(?:s)?|performance)|lyric(?:s)?|hd|4k|eurovision.*|junior\s*eurovision.*).*$"""
    )
    private val featRegex = Regex("""(?i)\s*[\(\[]?\s*(?:feat\.?|ft\.?|featuring|with|x)\s+[^)\]]+[\)\]]?""")
    private val yearSlashRegex = Regex("""(?i)\b(?:19|20)\d{2}\s*/\s*[a-z\s]+""")

    fun cleanYouTubeTitleAndArtist(rawTitle: String, rawChannel: String): Pair<String, String> {
        val cleanedChannel = rawChannel
            .trim()
            .removeSuffix(" - Topic")
            .removeSuffix("VEVO")
            .removeSuffix("Official")
            .removeSuffix("Music")
            .replace(Regex("""(?i)\s*-\s*official.*$"""), "")
            .trim()

        var title = rawTitle
            .replace(noiseBracketRegex, " ")
            .replace(trailingNoiseRegex, "")
            .replace(yearSlashRegex, " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

        // Split "Artist - Song Title" format if present in the YouTube title
        val dashSplit = Regex("""\s+[-–—]\s+""").split(title, limit = 2)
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
        val cacheKey = videoId.ifBlank { "${rawTitle.lowercase(Locale.US)}|${rawChannel.lowercase(Locale.US)}" }
        cache[cacheKey]?.let { return@withContext it }

        val (cleanTitle, cleanArtist) = cleanYouTubeTitleAndArtist(rawTitle, rawChannel)
        val primaryQuery = "$cleanArtist $cleanTitle".trim()
        val simplifiedTitle = stripFeaturedForRetry(cleanTitle)
        val simplifiedArtist = stripFeaturedForRetry(cleanArtist)
        val secondaryQuery = "$simplifiedArtist $simplifiedTitle".trim()

        val resolved = fetchFromItunes(primaryQuery, cleanTitle, cleanArtist)
            ?: fetchFromDeezer(primaryQuery, cleanTitle, cleanArtist)
            ?: (if (secondaryQuery != primaryQuery && secondaryQuery.length >= 3) {
                fetchFromItunes(secondaryQuery, simplifiedTitle, simplifiedArtist)
                    ?: fetchFromDeezer(secondaryQuery, simplifiedTitle, simplifiedArtist)
            } else null)
            ?: (if (simplifiedTitle.length >= 3) {
                fetchFromItunes(simplifiedTitle, simplifiedTitle, simplifiedArtist)
            } else null)
            ?: OfficialTrackMetadata(
                title = cleanTitle,
                artist = cleanArtist,
                album = "YouTube Music",
                artworkUrl = upgradeYouTubeThumbnailToSquareHint(fallbackThumbnailUrl),
                isOfficialMatch = false,
                sourceName = "YouTube"
            )

        cache[cacheKey] = resolved
        resolved
    }

    private fun upgradeYouTubeThumbnailToSquareHint(url: String): String {
        if (url.isBlank()) return ""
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
        val url = "https://itunes.apple.com/search?term=$encoded&media=music&entity=song&limit=6"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "BOUNZE/2.9 (Android)")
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
                val score = matchScore(tName, aName, expectedTitle, expectedArtist)
                if (score > bestScore) {
                    bestScore = score
                    bestObj = obj
                }
            }

            if (bestScore < 4) return@runCatching null
            val chosen = bestObj ?: return@runCatching null
            val art100 = chosen.optString("artworkUrl100")
            val artHighRes = art100
                .replace("100x100bb", "1000x1000bb")
                .replace("100x100-", "1000x1000-")
            if (artHighRes.isBlank()) return@runCatching null

            OfficialTrackMetadata(
                title = chosen.optString("trackName").ifBlank { expectedTitle },
                artist = chosen.optString("artistName").ifBlank { expectedArtist },
                album = chosen.optString("collectionName").ifBlank { "Single" },
                artworkUrl = artHighRes,
                releaseYear = chosen.optString("releaseDate").take(4),
                genre = chosen.optString("primaryGenreName"),
                isOfficialMatch = true,
                sourceName = "iTunes"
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
        val url = "https://api.deezer.com/search?q=$encoded&limit=6"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "BOUNZE/2.9 (Android)")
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
                val score = matchScore(tName, aName, expectedTitle, expectedArtist)
                if (score > bestScore) {
                    bestScore = score
                    bestObj = obj
                }
            }

            if (bestScore < 4) return@runCatching null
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
                sourceName = "Deezer"
            )
        }
    }.getOrNull()

    private fun matchScore(
        candidateTitle: String,
        candidateArtist: String,
        expectedTitle: String,
        expectedArtist: String
    ): Int {
        val ct = candidateTitle.lowercase(Locale.US).trim()
        val ca = candidateArtist.lowercase(Locale.US).trim()
        val et = expectedTitle.lowercase(Locale.US).trim()
        val ea = expectedArtist.lowercase(Locale.US).trim()
        var score = 0
        if (ct == et) score += 12
        else if (ct.contains(et) || et.contains(ct)) score += 7
        if (ea.isNotBlank() && ea != "youtube music") {
            if (ca == ea) score += 10
            else if (ca.contains(ea) || ea.contains(ca)) score += 5
        }
        return score
    }
}

/**
 * Dual-Version Official Stream Router:
 * - In AUDIO mode: Automatically prefers the clean **Official Audio / Topic / Studio** version
 *   (no music-video intro skits, no crowd noise, highest stereo bitrate).
 * - In VIDEO mode: Automatically prefers the **Official Music Video / Official M/V / Performance Video**
 *   for that exact track so switching from Audio -> Video always plays the real official video!
 */
object YouTubeStreamVersionRouter {

    private val audioVersionCache = ConcurrentHashMap<String, YtMusicItem>()
    private val videoVersionCache = ConcurrentHashMap<String, YtMusicItem>()

    suspend fun resolveBestOfficialAudioItem(
        sourceItem: YtMusicItem,
        officialMeta: OfficialTrackMetadata? = null
    ): YtMusicItem = withContext(Dispatchers.IO) {
        val title = officialMeta?.title?.takeIf { it.isNotBlank() } ?: sourceItem.title
        val artist = officialMeta?.artist?.takeIf { it.isNotBlank() } ?: sourceItem.artist
        val cacheKey = "${artist.lowercase(Locale.US)}|${title.lowercase(Locale.US)}"
        audioVersionCache[cacheKey]?.let { return@withContext it }

        // If source is already a clean Topic / Official Audio item, keep it immediately
        if (scoreAudioCandidate(sourceItem, title, artist) >= 16) {
            audioVersionCache[cacheKey] = sourceItem
            return@withContext sourceItem
        }

        val candidates = runCatching {
            YouTubeMusicService.searchMusic("$artist $title official audio", videosOnly = false)
        }.getOrDefault(emptyList())

        val best = candidates
            .filter { it.videoId.isNotBlank() }
            .maxByOrNull { scoreAudioCandidate(it, title, artist) }

        val chosen = if (best != null && scoreAudioCandidate(best, title, artist) > scoreAudioCandidate(sourceItem, title, artist)) {
            best
        } else {
            sourceItem
        }
        audioVersionCache[cacheKey] = chosen
        chosen
    }

    suspend fun resolveBestOfficialVideoItem(
        sourceItem: YtMusicItem,
        officialMeta: OfficialTrackMetadata? = null
    ): YtMusicItem = withContext(Dispatchers.IO) {
        val title = officialMeta?.title?.takeIf { it.isNotBlank() } ?: sourceItem.title
        val artist = officialMeta?.artist?.takeIf { it.isNotBlank() } ?: sourceItem.artist
        val cacheKey = "${artist.lowercase(Locale.US)}|${title.lowercase(Locale.US)}"
        videoVersionCache[cacheKey]?.let { return@withContext it }

        if (scoreVideoCandidate(sourceItem, title, artist) >= 16) {
            videoVersionCache[cacheKey] = sourceItem
            return@withContext sourceItem
        }

        val candidates = runCatching {
            YouTubeMusicService.searchMusic("$artist $title official music video", videosOnly = true)
        }.getOrDefault(emptyList())

        val best = candidates
            .filter { it.videoId.isNotBlank() }
            .maxByOrNull { scoreVideoCandidate(it, title, artist) }

        val chosen = if (best != null && scoreVideoCandidate(best, title, artist) >= 6) {
            best.copy(isVideo = true)
        } else {
            sourceItem.copy(isVideo = true)
        }
        videoVersionCache[cacheKey] = chosen
        chosen
    }

    private fun scoreAudioCandidate(item: YtMusicItem, expectedTitle: String, expectedArtist: String): Int {
        val t = item.title.lowercase(Locale.US)
        val a = item.artist.lowercase(Locale.US)
        val et = expectedTitle.lowercase(Locale.US)
        val ea = expectedArtist.lowercase(Locale.US)
        var score = 0
        if (t.contains(et) || et.contains(t)) score += 6
        if (ea.isNotBlank() && (a.contains(ea) || t.contains(ea))) score += 5
        if (a.endsWith("- topic") || !item.isVideo) score += 10
        if (t.contains("official audio") || t.contains("audio")) score += 8
        if (t.contains("official music video") || t.contains("m/v") || t.contains(" mv")) score -= 6
        if (t.contains("live") || t.contains("concert") || t.contains("reaction") || t.contains("cover")) score -= 10
        if (t.contains("slowed") || t.contains("sped up") || t.contains("nightcore") || t.contains("8d")) score -= 12
        return score
    }

    private fun scoreVideoCandidate(item: YtMusicItem, expectedTitle: String, expectedArtist: String): Int {
        val t = item.title.lowercase(Locale.US)
        val a = item.artist.lowercase(Locale.US)
        val et = expectedTitle.lowercase(Locale.US)
        val ea = expectedArtist.lowercase(Locale.US)
        var score = 0
        if (t.contains(et) || et.contains(t)) score += 6
        if (ea.isNotBlank() && (a.contains(ea) || t.contains(ea))) score += 5
        if (t.contains("official music video") || t.contains("official m/v") || t.contains("official mv")) score += 14
        else if (t.contains("official video") || t.contains("music video")) score += 11
        else if (t.contains("performance video") || t.contains("live performance") || t.contains("stage")) score += 9
        else if (t.contains("visualizer")) score += 5
        if (a.endsWith("- topic")) score -= 12
        if (t.contains("official audio") || t.contains("audio only")) score -= 10
        if (t.contains("reaction") || t.contains("tutorial") || t.contains("karaoke")) score -= 14
        return score
    }
}
