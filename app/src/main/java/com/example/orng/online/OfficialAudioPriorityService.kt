package com.example.orng.online

import com.example.orng.data.TrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class OfficialAudioTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val artworkUrl: String,
    val streamUrl: String,
    val durationMs: Long,
    val genre: String = "",
    val source: String = "AUDIUS",
    val playCount: Long = 0L,
    val priorityScore: Int = 0
)

data class EnrichedTrackMetadata(
    val title: String,
    val artist: String,
    val album: String,
    val artworkUrl: String,
    val genre: String,
    val year: Int,
    val isrc: String = "",
    val bpm: Int = 0,
    val composer: String = "",
    val producer: String = "",
    val label: String = ""
)

/**
 * Official Audio Priority & Parallel Multi-Source Metadata Engine for BOUNZE!:
 * Strictly separates Official Audio (Audius / YouTube Music "- Topic" / Official Audio)
 *   from Video Mode (Official MV -> Performance Video -> Artist-Official Visualizer).
 * Multi-host Audius Open Audio discovery with automatic failover and HTTP/2 pooling.
 * Priority ranking scores official studio tracks higher than slowed/reverb re-uploads,
 *   covers, reactions, nightcore, and karaoke rips.
 * Parallel 3-source metadata enrichment combining Apple Music / iTunes + Deezer API +
 *   Extended Credits (1000x1000 cover art, ISRC, BPM, Composer, Producer, Label) with TTL caching.
 */
object OfficialAudioPriorityService {

    private const val APP_NAME = "BOUNZE"
    private const val CACHE_TTL_MS = 15 * 60 * 1000L
    private const val MAX_CACHE_ENTRIES = 300

    private val audiusHosts = listOf(
        "https://api.audius.co/v1",
        "https://discoveryprovider.audius.co/v1",
        "https://discoveryprovider2.audius.co/v1",
        "https://discoveryprovider3.audius.co/v1"
    )

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .connectionPool(ConnectionPool(10, 5, TimeUnit.MINUTES))
            .build()
    }

    private val searchCache = ConcurrentHashMap<String, Pair<Long, List<OfficialAudioTrack>>>()
    private val trendingCache = ConcurrentHashMap<String, Pair<Long, List<OfficialAudioTrack>>>()
    private val metadataCache = ConcurrentHashMap<String, Pair<Long, EnrichedTrackMetadata>>()

    private val penaltyKeywords = listOf(
        "slowed",
        "sped up",
        "nightcore",
        "8d audio",
        "karaoke",
        "instrumental cover",
        "piano cover",
        "guitar cover",
        "reaction",
        "parody",
        "ringtone",
        "bass boosted",
        "live fancam"
    )

    private val boostKeywords = listOf(
        "official audio",
        "official",
        "remastered",
        "album version",
        "original mix",
        "studio"
    )

    private val videoIndicatorKeywords = listOf(
        "official music video",
        "official video",
        "music video",
        "m/v",
        " mv",
        "live performance",
        "performance video",
        "concert",
        "behind the scenes",
        "dance practice",
        "visualizer",
        "visualiser",
        "trailer",
        "vlog"
    )

    fun clearCaches() {
        searchCache.clear()
        trendingCache.clear()
        metadataCache.clear()
    }

    /**
     * Classifies whether a stream item is likely a pure audio track (Topic channel / Official Audio)
     * vs. a visual music video / live performance.
     */
    fun isLikelyOfficialAudio(rawTitle: String, rawArtist: String = "", explicitVideoFlag: Boolean = false): Boolean {
        if (explicitVideoFlag) return false
        val tLow = rawTitle.lowercase(Locale.US)
        val aLow = rawArtist.lowercase(Locale.US)
        if (aLow.endsWith("- topic") || aLow.contains(" - topic") || tLow.contains("official audio") || tLow.contains("audio only")) {
            return true
        }
        return videoIndicatorKeywords.none { kw -> tLow.contains(kw) }
    }

    suspend fun searchOfficialAudio(query: String): List<OfficialAudioTrack> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext emptyList()

        val cacheKey = clean.lowercase(Locale.US)
        searchCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }

        val encoded = URLEncoder.encode(clean, "UTF-8")
        for (base in audiusHosts) {
            val url = "$base/tracks/search?query=$encoded&app_name=$APP_NAME"
            val body = httpGet(url) ?: continue
            val parsed = parseAudiusTrackArray(body, base, queryContext = clean)
            if (parsed.isNotEmpty()) {
                val ranked = parsed.sortedByDescending { it.priorityScore }
                trimCacheIfNeeded(searchCache)
                searchCache[cacheKey] = System.currentTimeMillis() to ranked
                return@withContext ranked
            }
        }
        emptyList()
    }

    suspend fun fetchTrendingOfficialAudio(
        genre: String = "",
        timeRange: String = "week"
    ): List<OfficialAudioTrack> = withContext(Dispatchers.IO) {
        val cleanGenre = genre.trim()
        val cacheKey = "${cleanGenre.lowercase(Locale.US)}|$timeRange"
        trendingCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }

        val genreParam = if (cleanGenre.isNotBlank()) "&genre=${URLEncoder.encode(cleanGenre, "UTF-8")}" else ""
        for (base in audiusHosts) {
            val url = "$base/tracks/trending?time=$timeRange$genreParam&app_name=$APP_NAME"
            val body = httpGet(url) ?: continue
            val parsed = parseAudiusTrackArray(body, base, queryContext = cleanGenre)
            if (parsed.isNotEmpty()) {
                val ranked = parsed.sortedByDescending { it.priorityScore }
                trimCacheIfNeeded(trendingCache)
                trendingCache[cacheKey] = System.currentTimeMillis() to ranked
                return@withContext ranked
            }
        }
        emptyList()
    }

    /**
     * AUDIO MODE: Resolves the clean Official Audio track (Audius studio master or
     * YouTube Music "- Topic" / Official Audio routed via [YouTubeStreamVersionRouter]).
     */
    suspend fun resolveBestOfficialAudio(
        title: String,
        artist: String
    ): TrackEntity? = withContext(Dispatchers.IO) {
        val (cTitle, cArtist) = YouTubeMusicService.cleanTrackMetadata(title, artist)
        val audiusHits = searchOfficialAudio("$cArtist $cTitle".trim())
        val exactAudius = audiusHits.firstOrNull { hit ->
            val normHitTitle = YouTubeOfficialMetadataResolver.normalizeText(hit.title)
            val normTargetTitle = YouTubeOfficialMetadataResolver.normalizeText(cTitle)
            val normHitArtist = YouTubeOfficialMetadataResolver.normalizeText(hit.artist)
            val normTargetArtist = YouTubeOfficialMetadataResolver.normalizeText(cArtist)
            val extraPen = YouTubeOfficialMetadataResolver.extraTitleWordPenalty(normTargetTitle, normHitTitle, normTargetArtist)
            val titleExact = normHitTitle == normTargetTitle ||
                (YouTubeOfficialMetadataResolver.tokenOverlap(normTargetTitle, normHitTitle) >= 0.99f && extraPen <= 30)
            titleExact &&
                TrackVersionGuard.isVersionCompatible(title, hit.title) &&
                (normTargetArtist.isBlank() || normHitArtist.contains(normTargetArtist))
        }
        if (exactAudius != null) {
            return@withContext exactAudius.toTrackEntity()
        }

        // Search Official Audio / Topic tracks FIRST (never video-first!)
        val versionQuery = TrackVersionGuard.buildVersionAwareQuery(title, artist)
        val audioSearchHits = YouTubeMusicService.searchMusic(versionQuery, videosOnly = false)
            .ifEmpty { YouTubeMusicService.searchMusic("$cArtist $cTitle".trim(), videosOnly = false) }
        val seedItem = TrackVersionGuard.pickBestVersionMatch(title, artist, audioSearchHits)
            ?: audioSearchHits.firstOrNull()
            ?: YouTubeMusicService.findVideoIdForTrack(cTitle, cArtist)
            ?: return@withContext null

        // Strictly route to Official Audio / "- Topic" version (never an MV with intro skits)
        val officialAudioItem = YouTubeStreamVersionRouter.resolveBestOfficialAudioItem(
            sourceItem = seedItem,
            officialMeta = OfficialTrackMetadata(
                title = cTitle,
                artist = cArtist,
                album = seedItem.album,
                artworkUrl = seedItem.thumbnailUrl
            )
        )

        val (resolved, enriched) = coroutineScope {
            val streamDef = async { YouTubeMusicService.resolveStreams(officialAudioItem.videoId) }
            val metaDef = async { enrichMetadata(cTitle.ifBlank { officialAudioItem.title }, cArtist.ifBlank { officialAudioItem.artist }) }
            streamDef.await() to metaDef.await()
        }

        val resolvedStreams = resolved ?: return@withContext null
        val audioUrl = resolvedStreams.audioStreamUrl ?: resolvedStreams.videoStreamUrl ?: return@withContext null

        val linerNotes = buildList {
            enriched?.composer?.takeIf { it.isNotBlank() }?.let { add("Composer: $it") }
            enriched?.producer?.takeIf { it.isNotBlank() }?.let { add("Producer: $it") }
            enriched?.isrc?.takeIf { it.isNotBlank() }?.let { add("ISRC: $it") }
            enriched?.label?.takeIf { it.isNotBlank() }?.let { add("Label: $it") }
        }.joinToString(" · ")

        TrackEntity(
            id = "yt_${officialAudioItem.videoId}",
            uriString = audioUrl,
            title = enriched?.title?.ifBlank { resolvedStreams.title } ?: resolvedStreams.title.ifBlank { officialAudioItem.title },
            artist = enriched?.artist?.ifBlank { resolvedStreams.artist } ?: resolvedStreams.artist.ifBlank { officialAudioItem.artist },
            album = enriched?.album?.ifBlank { officialAudioItem.album } ?: officialAudioItem.album.ifBlank { "Official Audio" },
            genre = enriched?.genre?.ifBlank { "Official Audio" } ?: "Official Audio",
            year = enriched?.year?.takeIf { it in 1900..2030 } ?: 0,
            durationMs = (resolvedStreams.durationSec.takeIf { it > 0L } ?: officialAudioItem.durationSec).coerceAtLeast(1L) * 1000L,
            codec = "NATIVE OPUS/AAC",
            sampleRateHz = 48000,
            bitDepth = 24,
            bitrateKbps = 256,
            bpm = enriched?.bpm?.takeIf { it in 55..220 } ?: 0,
            artUri = enriched?.artworkUrl?.takeIf { it.startsWith("http") }
                ?: resolvedStreams.thumbnailUrl.ifBlank { officialAudioItem.thumbnailUrl },
            linerNotes = linerNotes,
            folderLabel = "Official Stream"
        )
    }

    /**
     * VIDEO MODE: Resolves the real video counterpart for any playing audio track
     * (Official MV -> Performance Video -> Artist-Official Visualizer).
     */
    suspend fun resolveBestOfficialVideoForTrack(
        title: String,
        artist: String,
        fallbackVideoId: String,
        durationSec: Long = 0L,
        thumbnailUrl: String = ""
    ): RoutedStreamCandidate = withContext(Dispatchers.IO) {
        val (cTitle, cArtist) = YouTubeMusicService.cleanTrackMetadata(title, artist)
        val source = YtMusicItem(
            videoId = fallbackVideoId,
            title = cTitle.ifBlank { title },
            artist = cArtist.ifBlank { artist },
            album = "",
            durationSec = durationSec,
            thumbnailUrl = thumbnailUrl,
            isVideo = false
        )
        YouTubeStreamVersionRouter.resolveDetailedVideoCandidate(
            sourceItem = source,
            officialMeta = OfficialTrackMetadata(
                title = cTitle.ifBlank { title },
                artist = cArtist.ifBlank { artist },
                album = "",
                artworkUrl = thumbnailUrl
            )
        )
    }

    /**
     * Parallel 3-source canonical metadata enrichment:
     * 1. Apple Music / iTunes Search API (Title, Artist, Album, Genre, Year, 1000x1000 Art)
     * 2. Deezer Public API (1000x1000 XL Cover fallback, ISRC, exact BPM)
     * 3. Extended Credits (Composer, Producer, Label)
     */
    suspend fun enrichMetadata(rawTitle: String, rawArtist: String): EnrichedTrackMetadata? = withContext(Dispatchers.IO) {
        val (cleanTitle, cleanArtist) = YouTubeMusicService.cleanTrackMetadata(rawTitle, rawArtist)
        val cacheKey = "${YouTubeOfficialMetadataResolver.normalizeText(cleanArtist)}|${YouTubeOfficialMetadataResolver.normalizeText(cleanTitle)}"
        metadataCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }

        val term = URLEncoder.encode("$cleanArtist $cleanTitle".trim(), "UTF-8")

        coroutineScope {
            val itunesDef = async {
                runCatching {
                    val body = httpGet("https://itunes.apple.com/search?term=$term&media=music&entity=song&limit=6")
                    val results = body?.let { JSONObject(it).optJSONArray("results") }
                    if (results != null && results.length() > 0) {
                        pickBestItunesCandidate(results, cleanTitle, cleanArtist)
                    } else null
                }.getOrNull()
            }

            val deezerDef = async {
                runCatching {
                    val dzSearch = httpGet("https://api.deezer.com/search?q=$term&limit=4")
                    val data = dzSearch?.let { JSONObject(it).optJSONArray("data") }
                    val bestDz = if (data != null && data.length() > 0) {
                        pickBestDeezerCandidate(data, cleanTitle, cleanArtist)
                    } else null
                    val dzId = bestDz?.optLong("id", 0L) ?: 0L
                    val detailObj = if (dzId > 0L) {
                        httpGet("https://api.deezer.com/track/$dzId")?.let { JSONObject(it) }
                    } else null
                    bestDz to detailObj
                }.getOrNull()
            }

            val creditsDef = async {
                runCatching {
                    BounzeOnlineService.fetchExtendedTrackCredits(cleanTitle, cleanArtist)
                }.getOrNull()
            }

            val itunesBest = itunesDef.await()
            val dzPair = deezerDef.await()
            val credits = creditsDef.await()

            var title = cleanTitle
            var artist = cleanArtist
            var album = "Single"
            var artworkUrl = ""
            var genre = "Music"
            var year = 0
            var isrc = ""
            var bpm = 0
            var composer = ""
            var producer = ""
            var label = ""
            var matchedAny = false

            val dzTrack = dzPair?.first
            val dzDetail = dzPair?.second

            // 1. Prioritize Spotify/Deezer original canonical capitalization for Title, Artist & Album
            // (never blindly replace with Apple Music's altered Title-Case / "- Single" suffixes.)
            if (dzTrack != null) {
                matchedAny = true
                dzTrack.optString("title").trim().takeIf { it.isNotBlank() }?.let { title = it }
                dzTrack.optJSONObject("artist")?.optString("name")?.trim()?.takeIf { it.isNotBlank() }?.let { artist = it }
                dzTrack.optJSONObject("album")?.optString("title")?.trim()?.takeIf { it.isNotBlank() }?.let { album = it }
                val xl = dzTrack.optJSONObject("album")?.optString("cover_xl").orEmpty()
                if (xl.startsWith("http")) artworkUrl = xl
                if (dzDetail != null) {
                    if (isrc.isBlank()) isrc = dzDetail.optString("isrc").trim()
                    val dzBpm = dzDetail.optDouble("bpm", 0.0).toInt()
                    if (dzBpm in 55..220) bpm = dzBpm
                    dzDetail.optString("release_date").take(4).toIntOrNull()?.let { year = it }
                }
            }

            // 2. Harvest Apple Music's 3000x3000 Ultra-HD studio square artwork, genre & release year
            //    (Only fall back to Apple title/artist if Deezer didn't return a match.)
            if (itunesBest != null) {
                matchedAny = true
                if (dzTrack == null) {
                    itunesBest.optString("trackName")
                        .replace(Regex("""\s*-\s*(Single|EP)$""", RegexOption.IGNORE_CASE), "")
                        .trim()
                        .takeIf { it.isNotBlank() }
                        ?.let { title = it }
                    itunesBest.optString("artistName").trim().takeIf { it.isNotBlank() }?.let { artist = it }
                }
                if (album == "Single") {
                    itunesBest.optString("collectionName")
                        .replace(Regex("""\s*-\s*(Single|EP)$""", RegexOption.IGNORE_CASE), "")
                        .trim()
                        .takeIf { it.isNotBlank() }
                        ?.let { album = it }
                }
                genre = itunesBest.optString("primaryGenreName").ifBlank { genre }
                if (year == 0) {
                    year = itunesBest.optString("releaseDate").take(4).toIntOrNull() ?: 0
                }
                val art100 = itunesBest.optString("artworkUrl100")
                if (art100.isNotBlank()) {
                    artworkUrl = art100.replace("100x100bb", "3000x3000bb").replace("100x100", "3000x3000")
                }
            }

            if (credits != null) {
                if (credits.composer.isNotBlank()) composer = credits.composer
                if (credits.producer.isNotBlank()) producer = credits.producer
                if (credits.distributor.isNotBlank()) label = credits.distributor
                if (isrc.isBlank() && credits.isrc.isNotBlank()) isrc = credits.isrc
            }

            if (!matchedAny) return@coroutineScope null

            val enriched = EnrichedTrackMetadata(
                title = title,
                artist = artist,
                album = album,
                artworkUrl = artworkUrl,
                genre = genre,
                year = year,
                isrc = isrc,
                bpm = bpm,
                composer = composer,
                producer = producer,
                label = label
            )
            trimCacheIfNeeded(metadataCache)
            metadataCache[cacheKey] = System.currentTimeMillis() to enriched
            enriched
        }
    }

    fun cleanTrackTitle(raw: String): String {
        val (cleaned, _) = YouTubeMusicService.cleanTrackMetadata(raw, "")
        return cleaned
            .replace(Regex("\\s{2,}"), " ")
            .trim()
            .ifBlank { raw.trim() }
    }

    fun OfficialAudioTrack.toTrackEntity(): TrackEntity = TrackEntity(
        id = id,
        uriString = streamUrl,
        title = title,
        artist = artist,
        album = album.ifBlank { "Official Audio" },
        genre = genre.ifBlank { "Music" },
        durationMs = durationMs.coerceAtLeast(1000L),
        codec = "AUDIUS HQ",
        sampleRateHz = 48000,
        bitDepth = 24,
        bitrateKbps = 320,
        artUri = artworkUrl.takeIf { it.isNotBlank() },
        folderLabel = "Official Stream"
    )

    fun OfficialAudioTrack.toYtMusicItem(): YtMusicItem = YtMusicItem(
        videoId = id,
        title = title,
        artist = artist,
        album = album.ifBlank { "Official Audio" },
        durationSec = (durationMs / 1000L).coerceAtLeast(1L),
        thumbnailUrl = artworkUrl,
        viewsText = if (playCount > 0L) "$playCount plays" else source,
        isVideo = false
    )

    private fun parseAudiusTrackArray(
        body: String,
        activeBaseUrl: String,
        queryContext: String
    ): List<OfficialAudioTrack> = runCatching {
        val data = JSONObject(body).optJSONArray("data") ?: return@runCatching emptyList()
        val qLower = queryContext.lowercase(Locale.US)
        buildList {
            for (i in 0 until data.length().coerceAtMost(24)) {
                val item = data.optJSONObject(i) ?: continue
                val trackId = item.optString("id").trim()
                if (trackId.isBlank()) continue
                if (!item.optBoolean("is_streamable", true)) continue

                val rawTitle = item.optString("title").trim()
                if (rawTitle.isBlank()) continue
                val userObj = item.optJSONObject("user")
                val artist = userObj?.optString("name")?.trim().orEmpty().ifBlank { "Independent Artist" }
                val isVerifiedArtist = userObj?.optBoolean("is_verified", false) == true
                val artworkObj = item.optJSONObject("artwork")
                val artUrl = artworkObj?.optString("1000x1000")
                    ?.ifBlank { artworkObj.optString("480x480") }
                    ?.ifBlank { artworkObj.optString("150x150") }
                    .orEmpty()
                val durationSec = item.optLong("duration", 180L).coerceAtLeast(1L)
                val playCount = item.optLong("play_count", 0L)
                val genre = item.optString("genre").trim()

                val directStream = "$activeBaseUrl/tracks/$trackId/stream?app_name=$APP_NAME"
                val score = computeOfficialPriorityScore(
                    rawTitle = rawTitle,
                    artist = artist,
                    queryLower = qLower,
                    isVerifiedArtist = isVerifiedArtist,
                    durationSec = durationSec,
                    playCount = playCount
                )

                add(
                    OfficialAudioTrack(
                        id = "audius_$trackId",
                        title = cleanTrackTitle(rawTitle),
                        artist = artist,
                        album = item.optString("mood").ifBlank { "Audius Official" },
                        artworkUrl = artUrl,
                        streamUrl = directStream,
                        durationMs = durationSec * 1000L,
                        genre = genre,
                        playCount = playCount,
                        priorityScore = score
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun computeOfficialPriorityScore(
        rawTitle: String,
        artist: String,
        queryLower: String,
        isVerifiedArtist: Boolean,
        durationSec: Long,
        playCount: Long
    ): Int {
        val titleLower = rawTitle.lowercase(Locale.US)
        val artistLower = artist.lowercase(Locale.US)
        var score = 100

        if (isVerifiedArtist) score += 60
        if (durationSec in 90L..480L) score += 25 else if (durationSec < 45L) score -= 50
        if (playCount >= 50_000L) score += 35 else if (playCount >= 5_000L) score += 18

        boostKeywords.forEach { kw ->
            if (titleLower.contains(kw)) score += 20
        }
        penaltyKeywords.forEach { bad ->
            if (titleLower.contains(bad) && !queryLower.contains(bad)) {
                score -= 75
            }
        }
        if (queryLower.isNotBlank()) {
            if (titleLower.contains(queryLower)) score += 45
            if (artistLower.contains(queryLower)) score += 30
        }
        return score
    }

    private fun pickBestItunesCandidate(
        results: JSONArray,
        cleanTitle: String,
        cleanArtist: String
    ): JSONObject? {
        val tNorm = YouTubeOfficialMetadataResolver.normalizeText(cleanTitle)
        val aNorm = YouTubeOfficialMetadataResolver.normalizeText(cleanArtist)
        var bestObj: JSONObject? = null
        var bestScore = Int.MIN_VALUE

        for (i in 0 until results.length()) {
            val obj = results.optJSONObject(i) ?: continue
            val rawName = obj.optString("trackName")
            val name = YouTubeOfficialMetadataResolver.normalizeText(rawName)
            val art = YouTubeOfficialMetadataResolver.normalizeText(obj.optString("artistName"))
            var s = 0
            if (name == tNorm) s += 80 else if (name.contains(tNorm) || tNorm.contains(name)) s += 45
            if (aNorm.isNotBlank() && (art == aNorm || art.contains(aNorm) || aNorm.contains(art))) s += 55
            val rawLow = rawName.lowercase(Locale.US)
            if (penaltyKeywords.any { rawLow.contains(it) && !tNorm.contains(it) }) s -= 65
            if (s > bestScore) {
                bestScore = s
                bestObj = obj
            }
        }
        return if (bestScore >= 40) bestObj else null
    }

    private fun pickBestDeezerCandidate(
        data: JSONArray,
        cleanTitle: String,
        cleanArtist: String
    ): JSONObject? {
        val tNorm = YouTubeOfficialMetadataResolver.normalizeText(cleanTitle)
        val aNorm = YouTubeOfficialMetadataResolver.normalizeText(cleanArtist)
        var bestObj: JSONObject? = null
        var bestScore = Int.MIN_VALUE

        for (i in 0 until data.length()) {
            val obj = data.optJSONObject(i) ?: continue
            val rawName = obj.optString("title")
            val name = YouTubeOfficialMetadataResolver.normalizeText(rawName)
            val art = YouTubeOfficialMetadataResolver.normalizeText(obj.optJSONObject("artist")?.optString("name").orEmpty())
            var s = 0
            if (name == tNorm) s += 80 else if (name.contains(tNorm) || tNorm.contains(name)) s += 45
            if (aNorm.isNotBlank() && (art == aNorm || art.contains(aNorm) || aNorm.contains(art))) s += 55
            val rawLow = rawName.lowercase(Locale.US)
            if (penaltyKeywords.any { rawLow.contains(it) && !tNorm.contains(it) }) s -= 65
            if (s > bestScore) {
                bestScore = s
                bestObj = obj
            }
        }
        return if (bestScore >= 40) bestObj else null
    }

    private fun <V> trimCacheIfNeeded(map: ConcurrentHashMap<String, V>) {
        if (map.size >= MAX_CACHE_ENTRIES) {
            map.keys.take(60).forEach { map.remove(it) }
        }
    }

    private fun httpGet(url: String): String? = runCatching {
        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", YouTubeMusicService.DEFAULT_PLAYBACK_UA)
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            if (resp.isSuccessful) resp.body?.string() else null
        }
    }.getOrNull()
}
