package com.example.orng.online

import com.example.orng.data.TrackEntity
import kotlinx.coroutines.Dispatchers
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
    val year: Int
)

/**
 * Official Audio Priority Engine for BOUNZE!:
 * - Multi-host Audius Open Audio discovery with automatic failover and HTTP/2 pooling.
 * - Priority ranking scores official studio tracks higher than slowed/reverb re-uploads,
 *   covers, reactions, nightcore, and karaoke rips.
 * - Unified metadata enrichment (1000x1000 cover art) and 0ms TTL caching.
 */
object OfficialAudioPriorityService {

    private const val APP_NAME = "BOUNZE"
    private const val CACHE_TTL_MS = 15 * 60 * 1000L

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
            .connectionPool(ConnectionPool(5, 5, TimeUnit.MINUTES))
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

    /**
     * Searches Audius Open Audio Protocol across resilient discovery hosts and ranks results
     * by official-audio studio priority.
     */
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
                searchCache[cacheKey] = System.currentTimeMillis() to ranked
                return@withContext ranked
            }
        }
        emptyList()
    }

    /**
     * Fetches trending official tracks from Audius, optionally filtered by genre (e.g. "Electronic", "Pop", "Lo-Fi").
     */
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
                trendingCache[cacheKey] = System.currentTimeMillis() to ranked
                return@withContext ranked
            }
        }
        emptyList()
    }

    /**
     * Cross-resolves the cleanest playable native audio source for any title + artist:
     * checks official Audius stream matches first, then falls back to YouTubeMusicService.
     */
    suspend fun resolveBestOfficialAudio(
        title: String,
        artist: String
    ): TrackEntity? = withContext(Dispatchers.IO) {
        val (cTitle, cArtist) = YouTubeMusicService.cleanTrackMetadata(title, artist)
        val audiusHits = searchOfficialAudio("$cArtist $cTitle".trim())
        val exactAudius = audiusHits.firstOrNull { hit ->
            hit.title.contains(cTitle, ignoreCase = true) &&
                (cArtist.isBlank() || hit.artist.contains(cArtist, ignoreCase = true))
        }
        if (exactAudius != null) {
            return@withContext exactAudius.toTrackEntity()
        }

        val ytMatch = YouTubeMusicService.findVideoIdForTrack(cTitle, cArtist) ?: return@withContext null
        val resolved = YouTubeMusicService.resolveStreams(ytMatch.videoId) ?: return@withContext null
        val audioUrl = resolved.audioStreamUrl ?: resolved.videoStreamUrl ?: return@withContext null
        TrackEntity(
            id = "yt_${ytMatch.videoId}",
            uriString = audioUrl,
            title = resolved.title.ifBlank { ytMatch.title },
            artist = resolved.artist.ifBlank { ytMatch.artist },
            album = ytMatch.album.ifBlank { "Official Audio" },
            genre = "Official Audio",
            durationMs = (resolved.durationSec.takeIf { it > 0L } ?: ytMatch.durationSec).coerceAtLeast(180L) * 1000L,
            codec = "NATIVE OPUS/AAC",
            sampleRateHz = 48000,
            bitDepth = 24,
            bitrateKbps = 256,
            artUri = resolved.thumbnailUrl.ifBlank { ytMatch.thumbnailUrl },
            folderLabel = "Official Stream"
        )
    }

    /**
     * Enriches any playing track with canonical Title, Artist, Album, Genre, Year, and 1000x1000 Cover Art
     * using the iTunes Search API with in-memory TTL caching.
     */
    suspend fun enrichMetadata(rawTitle: String, rawArtist: String): EnrichedTrackMetadata? = withContext(Dispatchers.IO) {
        val (cleanTitle, cleanArtist) = YouTubeMusicService.cleanTrackMetadata(rawTitle, rawArtist)
        val cacheKey = "${cleanArtist.lowercase(Locale.US)}|${cleanTitle.lowercase(Locale.US)}"
        metadataCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }

        val term = URLEncoder.encode("$cleanArtist $cleanTitle".trim(), "UTF-8")
        val url = "https://itunes.apple.com/search?term=$term&media=music&entity=song&limit=4"
        val body = httpGet(url) ?: return@withContext null

        val enriched = runCatching {
            val results = JSONObject(body).optJSONArray("results") ?: return@runCatching null
            if (results.length() == 0) return@runCatching null
            val best = pickBestItunesCandidate(results, cleanTitle, cleanArtist) ?: return@runCatching null

            val art100 = best.optString("artworkUrl100")
            val artHiRes = if (art100.isNotBlank()) {
                art100.replace("100x100bb", "1000x1000bb").replace("100x100", "1000x1000")
            } else ""
            val releaseDate = best.optString("releaseDate")
            val year = releaseDate.take(4).toIntOrNull() ?: 2026

            EnrichedTrackMetadata(
                title = best.optString("trackName").ifBlank { cleanTitle },
                artist = best.optString("artistName").ifBlank { cleanArtist },
                album = best.optString("collectionName").ifBlank { "Single" },
                artworkUrl = artHiRes,
                genre = best.optString("primaryGenreName").ifBlank { "Music" },
                year = year
            )
        }.getOrNull()

        if (enriched != null) {
            metadataCache[cacheKey] = System.currentTimeMillis() to enriched
        }
        enriched
    }

    /**
     * Strips noisy suffixes like "(Official Audio)", "[Lyrics]", "(Visualizer)" so metadata & lyrics match cleanly.
     */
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
        val tLow = cleanTitle.lowercase(Locale.US)
        val aLow = cleanArtist.lowercase(Locale.US)
        var bestObj: JSONObject? = null
        var bestScore = Int.MIN_VALUE

        for (i in 0 until results.length()) {
            val obj = results.optJSONObject(i) ?: continue
            val name = obj.optString("trackName").lowercase(Locale.US)
            val art = obj.optString("artistName").lowercase(Locale.US)
            var s = 0
            if (name == tLow) s += 80 else if (name.contains(tLow)) s += 40
            if (aLow.isNotBlank() && (art == aLow || art.contains(aLow))) s += 50
            if (penaltyKeywords.any { name.contains(it) && !tLow.contains(it) }) s -= 60
            if (s > bestScore) {
                bestScore = s
                bestObj = obj
            }
        }
        return bestObj ?: results.optJSONObject(0)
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
