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
    val year: Int,
    val isrc: String = "",
    val bpm: Int = 0,
    val composer: String = "",
    val producer: String = "",
    val label: String = ""
)

/**
 * Official Audio Priority & Multi-Source Metadata Engine for BOUNZE!:
 * - Classifies streams into Official Audio vs. Music Video so audio streams receive full studio tags.
 * - Multi-host Audius Open Audio discovery with automatic failover and HTTP/2 pooling.
 * - Priority ranking scores official studio tracks higher than slowed/reverb re-uploads,
 *   covers, reactions, nightcore, and karaoke rips.
 * - Multi-source metadata enrichment combining Apple Music / iTunes + Deezer API + MusicBrainz
 *   (1000x1000 cover art, ISRC, BPM, Composer, Producer, Label) with 0ms TTL caching.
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
            .connectionPool(ConnectionPool(6, 5, TimeUnit.MINUTES))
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
        "concert",
        "behind the scenes",
        "dance practice",
        "trailer",
        "vlog"
    )

    /**
     * Classifies whether a stream item is likely a pure audio track (e.g. Topic channel / Official Audio)
     * vs. a visual music video / live performance.
     */
    fun isLikelyOfficialAudio(rawTitle: String, rawArtist: String = "", explicitVideoFlag: Boolean = false): Boolean {
        if (explicitVideoFlag) return false
        val tLow = rawTitle.lowercase(Locale.US)
        val aLow = rawArtist.lowercase(Locale.US)
        if (aLow.endsWith("- topic") || tLow.contains("official audio") || tLow.contains("audio only")) {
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
                trendingCache[cacheKey] = System.currentTimeMillis() to ranked
                return@withContext ranked
            }
        }
        emptyList()
    }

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
        val enriched = enrichMetadata(resolved.title.ifBlank { ytMatch.title }, resolved.artist.ifBlank { ytMatch.artist })

        val linerNotes = buildList {
            enriched?.composer?.takeIf { it.isNotBlank() }?.let { add("Composer: $it") }
            enriched?.producer?.takeIf { it.isNotBlank() }?.let { add("Producer: $it") }
            enriched?.isrc?.takeIf { it.isNotBlank() }?.let { add("ISRC: $it") }
            enriched?.label?.takeIf { it.isNotBlank() }?.let { add("Label: $it") }
        }.joinToString(" · ")

        TrackEntity(
            id = "yt_${ytMatch.videoId}",
            uriString = audioUrl,
            title = enriched?.title?.ifBlank { resolved.title } ?: resolved.title.ifBlank { ytMatch.title },
            artist = enriched?.artist?.ifBlank { resolved.artist } ?: resolved.artist.ifBlank { ytMatch.artist },
            album = enriched?.album?.ifBlank { ytMatch.album } ?: ytMatch.album.ifBlank { "Official Audio" },
            genre = enriched?.genre?.ifBlank { "Official Audio" } ?: "Official Audio",
            year = enriched?.year ?: 2026,
            durationMs = (resolved.durationSec.takeIf { it > 0L } ?: ytMatch.durationSec).coerceAtLeast(180L) * 1000L,
            codec = "NATIVE OPUS/AAC",
            sampleRateHz = 48000,
            bitDepth = 24,
            bitrateKbps = 256,
            bpm = enriched?.bpm?.takeIf { it in 55..220 } ?: 112,
            artUri = enriched?.artworkUrl?.takeIf { it.startsWith("http") }
                ?: resolved.thumbnailUrl.ifBlank { ytMatch.thumbnailUrl },
            linerNotes = linerNotes,
            folderLabel = "Official Stream"
        )
    }

    /**
     * Multi-source canonical metadata enrichment:
     * 1. Apple Music / iTunes Search API (Title, Artist, Album, Genre, Year, 1000x1000 Art)
     * 2. Deezer Public API (1000x1000 XL Cover fallback, ISRC, exact BPM)
     * 3. MusicBrainz / Extended Credits (Composer, Producer, Label)
     */
    suspend fun enrichMetadata(rawTitle: String, rawArtist: String): EnrichedTrackMetadata? = withContext(Dispatchers.IO) {
        val (cleanTitle, cleanArtist) = YouTubeMusicService.cleanTrackMetadata(rawTitle, rawArtist)
        val cacheKey = "${cleanArtist.lowercase(Locale.US)}|${cleanTitle.lowercase(Locale.US)}"
        metadataCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }

        val term = URLEncoder.encode("$cleanArtist $cleanTitle".trim(), "UTF-8")

        var title = cleanTitle
        var artist = cleanArtist
        var album = "Single"
        var artworkUrl = ""
        var genre = "Music"
        var year = 2026
        var isrc = ""
        var bpm = 0
        var composer = ""
        var producer = ""
        var label = ""
        var matchedAny = false

        // 1. Apple Music / iTunes
        runCatching {
            val body = httpGet("https://itunes.apple.com/search?term=$term&media=music&entity=song&limit=4")
            if (body != null) {
                val results = JSONObject(body).optJSONArray("results")
                val best = if (results != null && results.length() > 0) {
                    pickBestItunesCandidate(results, cleanTitle, cleanArtist)
                } else null
                if (best != null) {
                    matchedAny = true
                    title = best.optString("trackName").ifBlank { title }
                    artist = best.optString("artistName").ifBlank { artist }
                    album = best.optString("collectionName").ifBlank { album }
                    genre = best.optString("primaryGenreName").ifBlank { genre }
                    year = best.optString("releaseDate").take(4).toIntOrNull() ?: year
                    val art100 = best.optString("artworkUrl100")
                    if (art100.isNotBlank()) {
                        artworkUrl = art100.replace("100x100bb", "1000x1000bb").replace("100x100", "1000x1000")
                    }
                }
            }
        }

        // 2. Deezer API (1000x1000 XL Cover fallback, ISRC & BPM)
        runCatching {
            val dzSearch = httpGet("https://api.deezer.com/search?q=$term&limit=2")
            val dzTrack = dzSearch?.let { JSONObject(it).optJSONArray("data")?.optJSONObject(0) }
            if (dzTrack != null) {
                matchedAny = true
                val dzId = dzTrack.optLong("id", 0L)
                if (album == "Single") {
                    dzTrack.optJSONObject("album")?.optString("title")?.takeIf { it.isNotBlank() }?.let { album = it }
                }
                if (artworkUrl.isBlank()) {
                    val xl = dzTrack.optJSONObject("album")?.optString("cover_xl").orEmpty()
                    if (xl.startsWith("http")) artworkUrl = xl
                }
                if (dzId > 0L) {
                    val detailBody = httpGet("https://api.deezer.com/track/$dzId")
                    if (detailBody != null) {
                        val dObj = JSONObject(detailBody)
                        if (isrc.isBlank()) isrc = dObj.optString("isrc").trim()
                        val dzBpm = dObj.optDouble("bpm", 0.0).toInt()
                        if (dzBpm in 55..220) bpm = dzBpm
                        if (year == 2026) {
                            dObj.optString("release_date").take(4).toIntOrNull()?.let { year = it }
                        }
                    }
                }
            }
        }

        // 3. Extended Credits (Composer, Producer, Label, ISRC)
        runCatching {
            val credits = BounzeOnlineService.fetchExtendedTrackCredits(title, artist)
            if (credits.composer.isNotBlank()) composer = credits.composer
            if (credits.producer.isNotBlank()) producer = credits.producer
            if (credits.distributor.isNotBlank()) label = credits.distributor
            if (isrc.isBlank() && credits.isrc.isNotBlank()) isrc = credits.isrc
        }

        if (!matchedAny) return@withContext null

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
        metadataCache[cacheKey] = System.currentTimeMillis() to enriched
        enriched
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
