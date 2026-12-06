package com.example.orng.lyrics

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import com.example.orng.online.YouTubeMusicService
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.max

enum class LyricsProvider(val id: String, val label: String, val badge: String) {
    AUTO("auto", "Auto Best", "AUTO"),
    APPLE_MUSIC("apple_music", "Apple Music", "APPLE"),
    MUSIXMATCH("musixmatch", "Musixmatch", "MXM"),
    SPOTIFY("spotify", "Spotify Synced", "SPOTIFY"),
    BETTER_LYRICS("better_lyrics", "Better Lyrics", "BETTER"),
    LRCLIB("lrclib", "LRCLIB", "LRCLIB"),
    NETEASE("netease", "NetEase", "163"),
    QQ_MUSIC("qq_music", "QQ Music", "QQ"),
    KUGOU("kugou", "KuGou", "KUGOU"),
    LYRIST("lyrist", "Lyrist (Genius)", "GENIUS"),
    LYRICS_OVH("lyrics_ovh", "lyrics.ovh", "OVH"),
    YOUTUBE_AI_CAPTIONS("youtube_ai_captions", "Auto-Generated AI Sync", "AI-SYNC");

    companion object {
        fun byId(id: String): LyricsProvider = entries.firstOrNull { it.id == id } ?: AUTO
        val userVisibleProviders: List<LyricsProvider> = entries.filter { it != YOUTUBE_AI_CAPTIONS }
        val selectableProviders: List<LyricsProvider> = entries.filter { it != AUTO && it != YOUTUBE_AI_CAPTIONS }
    }
}

data class OnlineLyricsResult(
    val provider: LyricsProvider,
    val lrcText: String,
    val translationText: String = "",
    val isSynced: Boolean,
    val isWordSynced: Boolean = false,
    val matchedTitle: String = "",
    val matchedArtist: String = "",
    val confidenceScore: Int = 100
)

data class LyricsFetchStatus(
    val isLoading: Boolean = false,
    val activeProvider: LyricsProvider? = null,
    val lastProviderUsed: LyricsProvider? = null,
    val message: String = ""
)

data class ParsedRadioSong(
    val artist: String,
    val title: String
)

data class LiveRadioSyncedLyricsState(
    val streamUrl: String = "",
    val songTitle: String = "",
    val songArtist: String = "",
    val lrcText: String = "",
    val translationText: String = "",
    val pronunciationText: String = "",
    val anchorSongMs: Long = 0L,
    val anchorWallMs: Long = 0L,
    val isAudioLocked: Boolean = false,
    val isClockActive: Boolean = false,
    val updatedAtMs: Long = 0L
)

data class LiveRadioIcyEvent(
    val streamUrl: String,
    val rawTitle: String,
    val artist: String,
    val title: String,
    val receivedWallMs: Long,
    val bufferLeadMs: Long,
    val isSongTransition: Boolean
)

/**
 * Shared real-time bridge so synced lyrics fetched in Live Web Radio (in-stream ExoPlayer ICY,
 * HTTP fallback, manual search, or Song Detector timecode) appear immediately and stay synced
 * across Player Tab, Explore Radio Card, Widgets, and Galaxy Fit3.
 */
object LiveRadioLyricsBus {
    private val _state = MutableStateFlow(LiveRadioSyncedLyricsState())
    val state: StateFlow<LiveRadioSyncedLyricsState> = _state.asStateFlow()

    private val _icyEvent = MutableStateFlow<LiveRadioIcyEvent?>(null)
    val icyEvent: StateFlow<LiveRadioIcyEvent?> = _icyEvent.asStateFlow()

    private var lastIcyStreamUrl: String = ""
    private var lastIcyRawTitle: String = ""

    fun publishIcyEvent(
        streamUrl: String,
        rawTitle: String,
        artist: String,
        title: String,
        receivedWallMs: Long = System.currentTimeMillis(),
        bufferLeadMs: Long = 0L
    ) {
        val cleanRaw = rawTitle.trim()
        if (cleanRaw.isBlank()) return
        val isTransition = lastIcyStreamUrl == streamUrl &&
            lastIcyRawTitle.isNotBlank() &&
            !lastIcyRawTitle.equals(cleanRaw, ignoreCase = true)
        lastIcyStreamUrl = streamUrl
        lastIcyRawTitle = cleanRaw
        _icyEvent.value = LiveRadioIcyEvent(
            streamUrl = streamUrl,
            rawTitle = cleanRaw,
            artist = artist.trim(),
            title = title.trim(),
            receivedWallMs = receivedWallMs,
            bufferLeadMs = bufferLeadMs.coerceIn(0L, 6_000L),
            isSongTransition = isTransition
        )
    }

    fun publish(
        streamUrl: String,
        songTitle: String,
        songArtist: String,
        lrcText: String,
        translationText: String = "",
        pronunciationText: String = "",
        initialAnchorSongMs: Long = 0L,
        initialAnchorWallMs: Long = System.currentTimeMillis(),
        isAudioLocked: Boolean = false,
        startClockImmediately: Boolean = true
    ) {
        if (lrcText.isBlank()) return
        val prev = _state.value
        val sameSong = prev.streamUrl == streamUrl &&
            prev.songTitle.equals(songTitle, ignoreCase = true) &&
            prev.lrcText == lrcText
        _state.value = LiveRadioSyncedLyricsState(
            streamUrl = streamUrl,
            songTitle = songTitle,
            songArtist = songArtist,
            lrcText = lrcText,
            translationText = translationText.ifBlank { if (sameSong) prev.translationText else "" },
            pronunciationText = pronunciationText.ifBlank { if (sameSong) prev.pronunciationText else "" },
            anchorSongMs = if (sameSong && prev.isClockActive) prev.anchorSongMs else initialAnchorSongMs.coerceAtLeast(0L),
            anchorWallMs = if (sameSong && prev.isClockActive) prev.anchorWallMs else initialAnchorWallMs,
            isAudioLocked = if (sameSong) (prev.isAudioLocked || isAudioLocked) else isAudioLocked,
            isClockActive = if (sameSong) (prev.isClockActive || startClockImmediately) else startClockImmediately,
            updatedAtMs = System.currentTimeMillis()
        )
    }

    fun updateClock(streamUrl: String, anchorSongMs: Long, anchorWallMs: Long, isAudioLocked: Boolean) {
        val cur = _state.value
        if (cur.streamUrl.isNotBlank() && streamUrl.isNotBlank() && cur.streamUrl != streamUrl) return
        if (cur.lrcText.isBlank()) return
        _state.value = cur.copy(
            anchorSongMs = anchorSongMs.coerceAtLeast(0L),
            anchorWallMs = anchorWallMs,
            isAudioLocked = isAudioLocked,
            isClockActive = true
        )
    }

    fun currentSongClockMs(nowWallMs: Long = System.currentTimeMillis()): Long {
        val cur = _state.value
        if (!cur.isClockActive || cur.lrcText.isBlank() || cur.anchorWallMs <= 0L) return -1L
        return (cur.anchorSongMs + (nowWallMs - cur.anchorWallMs).coerceAtLeast(0L)).coerceAtLeast(0L)
    }

    fun clearSongLyrics(streamUrl: String) {
        val cur = _state.value
        if (cur.streamUrl == streamUrl || streamUrl.isBlank()) {
            _state.value = LiveRadioSyncedLyricsState(streamUrl = streamUrl)
        }
    }

    fun clear() {
        lastIcyStreamUrl = ""
        lastIcyRawTitle = ""
        _icyEvent.value = null
        _state.value = LiveRadioSyncedLyricsState()
    }

    fun clearIfDifferentStream(newStreamUrl: String) {
        if (_state.value.streamUrl != newStreamUrl) {
            lastIcyStreamUrl = newStreamUrl
            lastIcyRawTitle = ""
            _icyEvent.value = null
            _state.value = LiveRadioSyncedLyricsState(streamUrl = newStreamUrl)
        }
    }
}

object OnlineLyricsRepository {

    private const val CACHE_TTL_MS = 30 * 60 * 1000L
    private const val USER_AGENT = "BounzeAudioStudio/2.7 (Android; NativeLyrics)"

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val cache = ConcurrentHashMap<String, Pair<Long, OnlineLyricsResult>>()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(9, TimeUnit.SECONDS)
            .callTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .connectionPool(ConnectionPool(6, 5, TimeUnit.MINUTES))
            .build()
    }

    private val lyricsPlusHosts = listOf(
        "https://lyricsplus.binimum.org",
        "https://lyricsplus.atomix.one",
        "https://lyricsplus-seven.vercel.app",
        "https://lyricsplus.prjktla.workers.dev"
    )

    // Patterns that identify radio station names, jingles, or non-song broadcasts
    private val radioStationNoisePatterns = listOf(
        "somafm", "groove salad", "drone zone", "deep space one", "fip ", "fip·",
        "nts radio", "kexp", "npr ", "bbc ", "radio france", "france musique",
        "france info", "esc radio", "nightride fm", "big b radio", "asia dream",
        "tsf jazz", "live broadcast", "live radio", "on air", "now airing",
        "commercial-free", "listener-supported", "station id", "advertisement",
        "promo", "jingle", "program stream", "webradio", "web radio", "fm ", " am "
    )

    private val fmFrequencyRegex = Regex("""\b\d{2,3}\.\d\s*(?:fm|mhz|khz)\b""", RegexOption.IGNORE_CASE)
    private val timestampPrefixRegex = Regex("""^(\[\d{1,3}:\d{2}(?:\.\d{1,3})?])+""")
    private val inlineWordTagRegex = Regex("""<\d{1,3}:\d{2}(?:\.\d{1,3})?>""")

    // Credit / watermark lines that should never pollute synced or plain lyrics
    private val creditLineRegex = Regex(
        """^(?:lyrics\s*by|written\s*by|composed\s*by|produced\s*by|arranged\s*by|mixed\s*by|mastered\s*by|""" +
            """lyricist\s*:|composer\s*:|producer\s*:|arranger\s*:|writer\s*:|vocalist\s*:|""" +
            """paroles\s*(?:de|par)\s*:?|letra\s*(?:de|por)\s*:?|testo\s*(?:di)\s*:?|""" +
            """provided\s+to\s+youtube\s+by|auto-generated\s+by\s+youtube|licensed\s+to\s+youtube|""" +
            """all\s+rights\s+reserved|lyrics\s+powered\s+by|musixmatch|""" +
            """作词\s*[:：]|作曲\s*[:：]|编曲\s*[:：]|制作人\s*[:：]|词\s*[:：]|曲\s*[:：]|监制\s*[:：]|混音\s*[:：]|录音\s*[:：]|""" +
            """作詞\s*[:：]|編曲\s*[:：]|""" +
            """작사\s*[:：]?|작곡\s*[:：]?|편곡\s*[:：]?).*$""",
        RegexOption.IGNORE_CASE
    )

    fun clearCache() {
        cache.clear()
    }

    /**
     * Returns true if the given title/artist/album looks like a Radio Station name,
     * FM frequency, commercial break, or broadcast jingle rather than an actual song.
     */
    fun isRadioOrNonSongMetadata(
        title: String,
        artist: String = "",
        album: String = ""
    ): Boolean {
        val t = title.trim()
        val a = artist.trim()
        val alb = album.trim()
        if (t.isBlank()) return true

        val combinedLow = "${t.lowercase(Locale.US)} ${a.lowercase(Locale.US)} ${alb.lowercase(Locale.US)}"
        if (t.startsWith("http://", ignoreCase = true) || t.startsWith("https://", ignoreCase = true)) return true
        if (fmFrequencyRegex.containsMatchIn(combinedLow)) return true
        if (alb.equals("Live Radio", ignoreCase = true) && !t.contains(" - ") && !t.contains(" — ") && !t.contains(" – ")) {
            return true
        }
        if (a.equals("Live Radio", ignoreCase = true) || a.equals("Live Broadcast", ignoreCase = true)) {
            if (!t.contains(" - ") && !t.contains(" — ") && !t.contains(" – ")) return true
        }
        return radioStationNoisePatterns.any { kw -> combinedLow.contains(kw) }
    }

    /**
     * Extracts the exact (Artist, Song Title) from live Radio ICY metadata.
     * Returns null if the radio stream is currently playing a station ID, jingle,
     * or only broadcasting the station name without an actual song.
     */
    fun extractExactRadioSong(
        icyRawTitle: String,
        icyArtist: String = "",
        stationName: String = ""
    ): ParsedRadioSong? {
        val cleanStation = stationName.trim()
        var rawTitle = icyRawTitle.trim()
        var rawArtist = icyArtist.trim()

        if (rawTitle.isBlank()) return null
        if (cleanStation.isNotBlank() && rawTitle.equals(cleanStation, ignoreCase = true)) return null
        if (isRadioOrNonSongMetadata(rawTitle, rawArtist)) return null

        // If ICY StreamTitle contains "Artist - Song Title", split it cleanly
        val separators = listOf(" - ", " — ", " – ", " | ")
        for (sep in separators) {
            val idx = rawTitle.indexOf(sep)
            if (idx > 0) {
                val left = rawTitle.substring(0, idx).trim()
                val right = rawTitle.substring(idx + sep.length).trim()
                if (left.isNotBlank() && right.isNotBlank()) {
                    if (rawArtist.isBlank() ||
                        rawArtist.equals(cleanStation, ignoreCase = true) ||
                        rawArtist.equals("Live Broadcast", ignoreCase = true) ||
                        rawArtist.equals("Live Radio", ignoreCase = true)
                    ) {
                        rawArtist = left
                        rawTitle = right
                    } else if (left.equals(rawArtist, ignoreCase = true)) {
                        rawTitle = right
                    }
                    break
                }
            }
        }

        val finalTitle = cleanQuery(rawTitle)
        val finalArtist = cleanArtistQuery(rawArtist)

        if (finalTitle.length < 2 || finalArtist.length < 2) return null
        if (cleanStation.isNotBlank() && (
                finalTitle.equals(cleanStation, ignoreCase = true) ||
                    finalArtist.equals(cleanStation, ignoreCase = true)
                )
        ) {
            return null
        }
        if (isRadioOrNonSongMetadata(finalTitle, finalArtist)) return null

        return ParsedRadioSong(artist = finalArtist, title = finalTitle)
    }

    /**
     * Dedicated Radio Lyrics entry point:
     * Strictly verifies the exact live song playing on the radio stream BEFORE querying
     * any lyrics provider—never falls back to searching the radio station's name.
     */
    suspend fun fetchLyricsForRadioStream(
        icyRawTitle: String,
        icyArtist: String = "",
        stationName: String = "",
        preferredProvider: LyricsProvider = LyricsProvider.AUTO,
        onTryingProvider: (LyricsProvider) -> Unit = {}
    ): OnlineLyricsResult? {
        val exactSong = extractExactRadioSong(icyRawTitle, icyArtist, stationName) ?: return null
        return fetchLyrics(
            title = exactSong.title,
            artist = exactSong.artist,
            album = "",
            durationMs = 0L,
            preferredProvider = preferredProvider,
            onTryingProvider = onTryingProvider
        )
    }

    /**
     * Strips "Lyrics by...", "Composed by...", "作词：", "作曲：", and provider watermark lines
     * while preserving exact [mm:ss.xx] timestamps and sung lyric lines.
     */
    fun sanitizeLyricsText(rawText: String): String {
        if (rawText.isBlank()) return ""
        val cleanedLines = rawText.lines().mapNotNull { rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) return@mapNotNull ""
            val tsMatch = timestampPrefixRegex.find(trimmed)
            val tsPrefix = tsMatch?.value.orEmpty()
            val bodyWithWordTags = trimmed.removePrefix(tsPrefix).trim()
            val plainBody = inlineWordTagRegex.replace(bodyWithWordTags, "").trim()

            if (plainBody.isBlank()) {
                return@mapNotNull if (tsPrefix.isNotEmpty()) tsPrefix else ""
            }
            if (creditLineRegex.matches(plainBody)) {
                return@mapNotNull null
            }
            if (plainBody.startsWith("http://", ignoreCase = true) ||
                plainBody.startsWith("https://", ignoreCase = true) ||
                plainBody.startsWith("www.", ignoreCase = true)
            ) {
                return@mapNotNull null
            }
            "$tsPrefix$bodyWithWordTags"
        }

        // Trim leading and trailing blank lines
        var start = 0
        var end = cleanedLines.size - 1
        while (start <= end && cleanedLines[start].isBlank()) start++
        while (end >= start && cleanedLines[end].isBlank()) end--
        if (start > end) return ""
        return cleanedLines.subList(start, end + 1).joinToString("\n")
    }

    suspend fun fetchLyrics(
        title: String,
        artist: String,
        album: String = "",
        durationMs: Long = 0L,
        preferredProvider: LyricsProvider = LyricsProvider.AUTO,
        onTryingProvider: (LyricsProvider) -> Unit = {}
    ): OnlineLyricsResult? = withContext(Dispatchers.IO) {
        if (isRadioOrNonSongMetadata(title, artist, album)) {
            return@withContext null
        }

        val cleanTitle = cleanQuery(title)
        val cleanArtist = cleanArtistQuery(artist)
        if (cleanTitle.isBlank()) return@withContext null

        val cacheKey = "${preferredProvider.id}|${cleanTitle.lowercase(Locale.US)}|${cleanArtist.lowercase(Locale.US)}|${durationMs / 5000L}"
        cache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) {
                return@withContext cached
            }
        }

        var bestSynced: OnlineLyricsResult? = null
        var bestPlain: OnlineLyricsResult? = null

        fun evaluateCandidate(rawResult: OnlineLyricsResult?): OnlineLyricsResult? {
            if (rawResult == null) return null
            val cleanLrc = sanitizeLyricsText(rawResult.lrcText)
            val cleanTrans = sanitizeLyricsText(rawResult.translationText)
            if (cleanLrc.isBlank()) return null
            val parsedCheck = LrcParser.parse(cleanLrc)
            if (parsedCheck.lines.isEmpty()) return null
            val estDurMs = if (parsedCheck.isSynced) {
                (parsedCheck.lines.lastOrNull()?.timestampMs ?: 0L) + 4_000L
            } else 0L
            val matchScore = scoreCandidateMatch(
                expectedTitle = cleanTitle,
                expectedArtist = cleanArtist,
                candidateTitle = rawResult.matchedTitle.ifBlank { cleanTitle },
                candidateArtist = rawResult.matchedArtist.ifBlank { cleanArtist },
                expectedDurationMs = durationMs,
                candidateDurationMs = estDurMs,
                isSynced = parsedCheck.isSynced,
                isWordSynced = parsedCheck.isEnhanced
            )
            if (matchScore < 35 && preferredProvider == LyricsProvider.AUTO) return null
            return rawResult.copy(
                lrcText = cleanLrc,
                translationText = cleanTrans,
                isSynced = parsedCheck.isSynced,
                isWordSynced = parsedCheck.isEnhanced,
                confidenceScore = matchScore
            )
        }

        fun absorbCandidate(sanitized: OnlineLyricsResult?) {
            if (sanitized == null) return
            if (sanitized.isSynced) {
                if (bestSynced == null || sanitized.confidenceScore > bestSynced!!.confidenceScore) {
                    bestSynced = sanitized
                }
            } else {
                if (bestPlain == null || sanitized.confidenceScore > bestPlain!!.confidenceScore) {
                    bestPlain = sanitized
                }
            }
        }

        if (preferredProvider == LyricsProvider.AUTO) {
            // FAST PARALLEL TIER 1: Combined LyricsPlus (Apple/Musixmatch/Spotify in 1 call) + LRCLIB + BetterLyrics
            onTryingProvider(LyricsProvider.APPLE_MUSIC)
            val tier1Results: List<OnlineLyricsResult> = withTimeoutOrNull(4_800L) {
                coroutineScope {
                    listOf(
                        async {
                            runCatching {
                                fetchViaLyricsPlus(
                                    cleanTitle, cleanArtist, album, durationMs,
                                    "apple,lyricsplus,musixmatch-word,musixmatch,spotify",
                                    LyricsProvider.APPLE_MUSIC
                                )
                            }.getOrNull()
                        },
                        async {
                            runCatching { fetchLrclib(cleanTitle, cleanArtist, album, durationMs) }.getOrNull()
                        },
                        async {
                            runCatching { fetchBetterLyrics(cleanTitle, cleanArtist) }.getOrNull()
                        }
                    ).mapNotNull { runCatching { it.await() }.getOrNull() }
                }
            }.orEmpty()
            tier1Results.forEach { absorbCandidate(evaluateCandidate(it)) }

            if (bestSynced != null && bestSynced!!.confidenceScore >= 380) {
                cache[cacheKey] = System.currentTimeMillis() to bestSynced!!
                return@withContext bestSynced
            }

            // FAST PARALLEL TIER 2: Asian & Global Catalogs (NetEase + QQ Music + KuGou)
            onTryingProvider(LyricsProvider.NETEASE)
            val tier2Results: List<OnlineLyricsResult> = withTimeoutOrNull(4_500L) {
                coroutineScope {
                    listOf(
                        async { runCatching { fetchNetEase(cleanTitle, cleanArtist, durationMs) }.getOrNull() },
                        async { runCatching { fetchQqMusic(cleanTitle, cleanArtist, durationMs) }.getOrNull() },
                        async { runCatching { fetchKuGou(cleanTitle, cleanArtist, durationMs) }.getOrNull() }
                    ).mapNotNull { runCatching { it.await() }.getOrNull() }
                }
            }.orEmpty()
            tier2Results.forEach { absorbCandidate(evaluateCandidate(it)) }

            if (bestSynced != null) {
                cache[cacheKey] = System.currentTimeMillis() to bestSynced!!
                return@withContext bestSynced
            }

            // TIER 3 FALLBACK: Lyrist + lyrics.ovh + YouTube Captions in parallel
            onTryingProvider(LyricsProvider.YOUTUBE_AI_CAPTIONS)
            val tier3Results: List<OnlineLyricsResult> = withTimeoutOrNull(5_500L) {
                coroutineScope {
                    listOf(
                        async { runCatching { fetchLyristGenius(cleanTitle, cleanArtist) }.getOrNull() },
                        async { runCatching { fetchLyricsOvh(cleanTitle, cleanArtist) }.getOrNull() },
                        async { runCatching { fetchYouTubeTimedCaptions(cleanTitle, cleanArtist, durationMs) }.getOrNull() }
                    ).mapNotNull { runCatching { it.await() }.getOrNull() }
                }
            }.orEmpty()
            tier3Results.forEach { absorbCandidate(evaluateCandidate(it)) }
        } else {
            onTryingProvider(preferredProvider)
            val rawResult = runCatching {
                when (preferredProvider) {
                    LyricsProvider.APPLE_MUSIC -> fetchViaLyricsPlus(cleanTitle, cleanArtist, album, durationMs, "apple,lyricsplus", LyricsProvider.APPLE_MUSIC)
                    LyricsProvider.MUSIXMATCH -> fetchViaLyricsPlus(cleanTitle, cleanArtist, album, durationMs, "musixmatch,musixmatch-word", LyricsProvider.MUSIXMATCH)
                    LyricsProvider.SPOTIFY -> fetchViaLyricsPlus(cleanTitle, cleanArtist, album, durationMs, "spotify", LyricsProvider.SPOTIFY)
                    LyricsProvider.BETTER_LYRICS -> fetchBetterLyrics(cleanTitle, cleanArtist)
                    LyricsProvider.LRCLIB -> fetchLrclib(cleanTitle, cleanArtist, album, durationMs)
                    LyricsProvider.NETEASE -> fetchNetEase(cleanTitle, cleanArtist, durationMs)
                    LyricsProvider.QQ_MUSIC -> fetchQqMusic(cleanTitle, cleanArtist, durationMs)
                    LyricsProvider.KUGOU -> fetchKuGou(cleanTitle, cleanArtist, durationMs)
                    LyricsProvider.LYRIST -> fetchLyristGenius(cleanTitle, cleanArtist)
                    LyricsProvider.LYRICS_OVH -> fetchLyricsOvh(cleanTitle, cleanArtist)
                    LyricsProvider.YOUTUBE_AI_CAPTIONS -> fetchYouTubeTimedCaptions(cleanTitle, cleanArtist, durationMs)
                    LyricsProvider.AUTO -> null
                }
            }.getOrNull()
            absorbCandidate(evaluateCandidate(rawResult))
        }

        val winner = bestSynced ?: bestPlain?.let { plainRes ->
            // Auto-upgrade plain unsynced lyrics into line-timed LRC with isWordSynced = false
            // so VocalSyncLyricsEngine runs full acoustic vocal tracking instead of freezing on fake word tags
            val autoSynced = synthesizeEnhancedLrcFromPlain(plainRes.lrcText, durationMs)
            if (autoSynced.isNotBlank()) {
                plainRes.copy(
                    lrcText = autoSynced,
                    isSynced = true,
                    isWordSynced = false
                )
            } else {
                plainRes
            }
        }
        if (winner != null) {
            cache[cacheKey] = System.currentTimeMillis() to winner
        }
        winner
    }

    private fun scoreCandidateMatch(
        expectedTitle: String,
        expectedArtist: String,
        candidateTitle: String,
        candidateArtist: String,
        expectedDurationMs: Long,
        candidateDurationMs: Long,
        isSynced: Boolean,
        isWordSynced: Boolean
    ): Int {
        val titleSim = computeTextSimilarity(expectedTitle, candidateTitle)
        if (titleSim < 0.34f) return -100

        var score = (titleSim * 220f).toInt()

        if (expectedArtist.isNotBlank() && candidateArtist.isNotBlank()) {
            val artistSim = computeTextSimilarity(expectedArtist, candidateArtist)
            score += if (artistSim >= 0.45f) {
                (artistSim * 180f).toInt()
            } else {
                -90
            }
        }

        if (expectedDurationMs > 0L && candidateDurationMs > 0L) {
            val diffSec = abs(expectedDurationMs - candidateDurationMs) / 1000L
            score += when {
                diffSec <= 3L -> 95
                diffSec <= 8L -> 55
                diffSec <= 16L -> 15
                diffSec > 45L -> -140
                else -> -45
            }
        }

        if (isSynced) score += 260
        if (isWordSynced) score += 90
        return score
    }

    private fun computeTextSimilarity(a: String, b: String): Float {
        fun norm(s: String): String = s.lowercase(Locale.US)
            .replace(Regex("""\([^)]*\)|\[[^]]*]"""), " ")
            .replace(Regex("""[^\p{L}\p{N}\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

        val na = norm(a)
        val nb = norm(b)
        if (na.isEmpty() || nb.isEmpty()) return 0f
        if (na == nb) return 1f
        if (na.contains(nb) || nb.contains(na)) {
            val ratio = minOf(na.length, nb.length).toFloat() / maxOf(na.length, nb.length).toFloat()
            return (0.72f + 0.28f * ratio).coerceIn(0f, 1f)
        }

        val tokensA = na.split(' ').filter { it.isNotEmpty() }.toSet()
        val tokensB = nb.split(' ').filter { it.isNotEmpty() }.toSet()
        if (tokensA.isEmpty() || tokensB.isEmpty()) return 0f
        val intersection = tokensA.intersect(tokensB).size.toFloat()
        val union = tokensA.union(tokensB).size.toFloat()
        val jaccard = intersection / max(1f, union)

        val dist = levenshteinDistance(na.take(64), nb.take(64))
        val maxLen = max(na.take(64).length, nb.take(64).length).coerceAtLeast(1)
        val editSim = 1f - (dist.toFloat() / maxLen.toFloat())

        return max(jaccard, editSim * 0.92f).coerceIn(0f, 1f)
    }

    private fun levenshteinDistance(s: String, t: String): Int {
        if (s == t) return 0
        if (s.isEmpty()) return t.length
        if (t.isEmpty()) return s.length
        var prev = IntArray(t.length + 1) { it }
        var curr = IntArray(t.length + 1)
        for (i in s.indices) {
            curr[0] = i + 1
            for (j in t.indices) {
                val cost = if (s[i] == t[j]) 0 else 1
                curr[j + 1] = minOf(curr[j] + 1, prev[j + 1] + 1, prev[j] + cost)
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[t.length]
    }

    private fun fetchViaLyricsPlus(
        title: String,
        artist: String,
        album: String,
        durationMs: Long,
        sourceParam: String,
        provider: LyricsProvider
    ): OnlineLyricsResult? {
        val durSec = (durationMs / 1000L).coerceAtLeast(0L)
        for (host in lyricsPlusHosts) {
            val url = buildString {
                append(host)
                append("/v2/lyrics/get?title=").append(enc(title))
                if (artist.isNotBlank()) append("&artist=").append(enc(artist))
                if (album.isNotBlank()) append("&album=").append(enc(album))
                if (durSec > 0) append("&duration=").append(durSec)
                append("&source=").append(sourceParam)
            }
            val body = httpGet(url) ?: continue
            val parsed = parseLyricsPlusJson(body, provider, title, artist)
            if (parsed != null) return parsed
        }
        return null
    }

    private fun parseLyricsPlusJson(
        body: String,
        provider: LyricsProvider,
        title: String,
        artist: String
    ): OnlineLyricsResult? {
        val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull() ?: return null
        val lyricsArr = root["lyrics"] as? JsonArray ?: return null
        if (lyricsArr.isEmpty()) return null

        val metaObj = root["metadata"]?.jsonObject
        val matchedTitle = metaObj?.get("title")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: title
        val matchedArtist = metaObj?.get("artist")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: artist

        var wordSynced = false
        val lrcBuilder = StringBuilder()
        val transBuilder = StringBuilder()

        lyricsArr.forEach { el ->
            val obj = el as? JsonObject ?: return@forEach
            val timeMs = obj["time"]?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: 0L
            val text = obj["text"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val syllabus = obj["syllabus"] as? JsonArray
            val ts = LrcParser.formatTimestamp(timeMs)

            if (syllabus != null && syllabus.isNotEmpty()) {
                wordSynced = true
                lrcBuilder.append("[$ts]")
                syllabus.forEach { sEl ->
                    val sObj = sEl as? JsonObject ?: return@forEach
                    val wt = sObj["time"]?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: timeMs
                    val wText = sObj["text"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    if (wText.isNotEmpty()) {
                        lrcBuilder.append("<${LrcParser.formatTimestamp(wt)}>$wText")
                    }
                }
                lrcBuilder.append('\n')
            } else if (text.isNotBlank()) {
                lrcBuilder.append("[$ts]$text\n")
            }

            val trans = obj["translation"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (trans.isNotBlank()) {
                transBuilder.append("[$ts]$trans\n")
            }
        }

        val lrc = lrcBuilder.toString().trim()
        if (lrc.isBlank()) return null
        return OnlineLyricsResult(
            provider = provider,
            lrcText = lrc,
            translationText = transBuilder.toString().trim(),
            isSynced = true,
            isWordSynced = wordSynced,
            matchedTitle = matchedTitle,
            matchedArtist = matchedArtist
        )
    }

    private fun fetchBetterLyrics(title: String, artist: String): OnlineLyricsResult? {
        val url = "https://api.betterlyrics.org/getLyrics?a=${enc(artist)}&s=${enc(title)}"
        val body = httpGet(url) ?: return null
        val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()

        val ttmlRaw = root?.get("ttml")?.jsonPrimitive?.contentOrNull
            ?: root?.get("lyrics")?.jsonPrimitive?.contentOrNull
            ?: if (body.trimStart().startsWith("<")) body else null

        if (!ttmlRaw.isNullOrBlank()) {
            val converted = if (ttmlRaw.contains("<p ") || ttmlRaw.contains("<tt")) {
                parseTtmlToLrc(ttmlRaw)
            } else {
                ttmlRaw
            }
            if (converted.isNotBlank()) {
                val parsed = LrcParser.parse(converted)
                if (parsed.lines.isNotEmpty()) {
                    return OnlineLyricsResult(
                        provider = LyricsProvider.BETTER_LYRICS,
                        lrcText = converted,
                        isSynced = parsed.isSynced,
                        isWordSynced = parsed.isEnhanced,
                        matchedTitle = title,
                        matchedArtist = artist
                    )
                }
            }
        }

        val alt = httpGet(
            "${lyricsPlusHosts.first()}/v2/lyrics/get?title=${enc(title)}&artist=${enc(artist)}&source=lyricsplus,musixmatch"
        )
        return alt?.let { parseLyricsPlusJson(it, LyricsProvider.BETTER_LYRICS, title, artist) }
    }

    private fun fetchLrclib(
        title: String,
        artist: String,
        album: String,
        durationMs: Long
    ): OnlineLyricsResult? {
        val durSec = (durationMs / 1000L).coerceAtLeast(0L)
        if (artist.isNotBlank()) {
            val directUrl = buildString {
                append("https://lrclib.net/api/get?track_name=").append(enc(title))
                append("&artist_name=").append(enc(artist))
                if (album.isNotBlank()) append("&album_name=").append(enc(album))
                if (durSec > 0) append("&duration=").append(durSec)
            }
            httpGet(directUrl)?.let { body ->
                parseLrclibItem(runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull())?.let {
                    return it
                }
            }
        }

        val searchQueries = buildList {
            if (artist.isNotBlank()) add("$artist $title")
            add(title)
        }.distinct()

        for (q in searchQueries) {
            val searchUrl = "https://lrclib.net/api/search?q=${enc(q)}"
            val body = httpGet(searchUrl) ?: continue
            val arr = runCatching { json.parseToJsonElement(body).jsonArray }.getOrNull() ?: continue
            val scored = arr.mapNotNull { el ->
                val obj = el as? JsonObject ?: return@mapNotNull null
                val item = parseLrclibItem(obj) ?: return@mapNotNull null
                val itemDurMs = ((obj["duration"]?.jsonPrimitive?.doubleOrNull ?: 0.0) * 1000.0).toLong()
                val sc = scoreCandidateMatch(
                    expectedTitle = title,
                    expectedArtist = artist,
                    candidateTitle = item.matchedTitle,
                    candidateArtist = item.matchedArtist,
                    expectedDurationMs = durationMs,
                    candidateDurationMs = itemDurMs,
                    isSynced = item.isSynced,
                    isWordSynced = false
                )
                if (sc < 40) null else (item.copy(confidenceScore = sc) to sc)
            }
            val best = scored.maxByOrNull { it.second }?.first
            if (best != null) return best
        }
        return null
    }

    private fun parseLrclibItem(obj: JsonObject?): OnlineLyricsResult? {
        if (obj == null) return null
        val instrumental = obj["instrumental"]?.jsonPrimitive?.contentOrNull?.toBooleanStrictOrNull() ?: false
        if (instrumental) return null
        val synced = obj["syncedLyrics"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val plain = obj["plainLyrics"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val text = synced.ifBlank { plain }
        if (text.isBlank()) return null
        return OnlineLyricsResult(
            provider = LyricsProvider.LRCLIB,
            lrcText = text,
            isSynced = synced.isNotBlank(),
            matchedTitle = obj["trackName"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            matchedArtist = obj["artistName"]?.jsonPrimitive?.contentOrNull.orEmpty()
        )
    }

    private fun fetchNetEase(title: String, artist: String, durationMs: Long): OnlineLyricsResult? {
        val query = if (artist.isNotBlank()) "$title $artist" else title
        val searchUrl = "https://music.163.com/api/search/get/web?s=${enc(query)}&type=1&limit=8&offset=0"
        val searchBody = httpGet(searchUrl, mapOf("Referer" to "https://music.163.com/")) ?: return null
        val root = runCatching { json.parseToJsonElement(searchBody).jsonObject }.getOrNull() ?: return null
        val songs = root["result"]?.jsonObject?.get("songs") as? JsonArray ?: return null

        // Rank candidates by title, artist, and duration before downloading lyrics
        val rankedSongs = songs.mapNotNull { el ->
            val sObj = el as? JsonObject ?: return@mapNotNull null
            val sId = sObj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val sTitle = sObj["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val sArtist = (sObj["artists"] as? JsonArray)
                ?.firstOrNull()?.jsonObject?.get("name")?.jsonPrimitive?.contentOrNull.orEmpty()
            val sDurMs = sObj["duration"]?.jsonPrimitive?.doubleOrNull?.toLong() ?: 0L
            val sc = scoreCandidateMatch(
                expectedTitle = title,
                expectedArtist = artist,
                candidateTitle = sTitle,
                candidateArtist = sArtist,
                expectedDurationMs = durationMs,
                candidateDurationMs = sDurMs,
                isSynced = true,
                isWordSynced = false
            )
            if (sc < 40) null else Triple(sId, sTitle to sArtist, sc)
        }.sortedByDescending { it.third }

        for ((songId, metaPair, sc) in rankedSongs.take(3)) {
            val lyricUrl = "https://music.163.com/api/song/lyric?id=$songId&lv=1&kv=1&tv=-1"
            val lyricBody = httpGet(lyricUrl, mapOf("Referer" to "https://music.163.com/")) ?: continue
            val lRoot = runCatching { json.parseToJsonElement(lyricBody).jsonObject }.getOrNull() ?: continue
            val lrc = lRoot["lrc"]?.jsonObject?.get("lyric")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val tlyric = lRoot["tlyric"]?.jsonObject?.get("lyric")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (lrc.isBlank()) continue

            val parsed = LrcParser.parse(lrc, tlyric)
            if (parsed.lines.isEmpty()) continue
            return OnlineLyricsResult(
                provider = LyricsProvider.NETEASE,
                lrcText = lrc,
                translationText = tlyric,
                isSynced = parsed.isSynced,
                matchedTitle = metaPair.first.ifBlank { title },
                matchedArtist = metaPair.second.ifBlank { artist },
                confidenceScore = sc
            )
        }
        return null
    }

    private fun fetchQqMusic(title: String, artist: String, durationMs: Long): OnlineLyricsResult? {
        val query = if (artist.isNotBlank()) "$title $artist" else title
        val searchUrl = "https://c.y.qq.com/soso/fcgi-bin/client_search_cp?p=1&n=6&w=${enc(query)}&format=json"
        val searchBody = httpGet(searchUrl, mapOf("Referer" to "https://y.qq.com/")) ?: return null
        val root = runCatching { json.parseToJsonElement(searchBody).jsonObject }.getOrNull() ?: return null
        val list = root["data"]?.jsonObject?.get("song")?.jsonObject?.get("list") as? JsonArray ?: return null

        val ranked = list.mapNotNull { el ->
            val song = el as? JsonObject ?: return@mapNotNull null
            val mid = song["songmid"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val sTitle = song["songname"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val sArtist = (song["singer"] as? JsonArray)
                ?.firstOrNull()?.jsonObject?.get("name")?.jsonPrimitive?.contentOrNull.orEmpty()
            val sDurMs = (song["interval"]?.jsonPrimitive?.intOrNull ?: 0) * 1000L
            val sc = scoreCandidateMatch(
                expectedTitle = title,
                expectedArtist = artist,
                candidateTitle = sTitle,
                candidateArtist = sArtist,
                expectedDurationMs = durationMs,
                candidateDurationMs = sDurMs,
                isSynced = true,
                isWordSynced = false
            )
            if (sc < 40) null else Triple(mid, sTitle to sArtist, sc)
        }.sortedByDescending { it.third }

        for ((songMid, metaPair, sc) in ranked.take(2)) {
            val lyricUrl = "https://c.y.qq.com/lyric/fcgi-bin/fcg_query_lyric_new.fcg?songmid=$songMid&format=json&nobase64=1"
            val lyricBody = httpGet(lyricUrl, mapOf("Referer" to "https://y.qq.com/")) ?: continue
            val lRoot = runCatching { json.parseToJsonElement(lyricBody).jsonObject }.getOrNull() ?: continue
            val lrc = unescapeXml(lRoot["lyric"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty())
            val trans = unescapeXml(lRoot["trans"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty())
            if (lrc.isBlank()) continue

            val parsed = LrcParser.parse(lrc, trans)
            if (parsed.lines.isEmpty()) continue
            return OnlineLyricsResult(
                provider = LyricsProvider.QQ_MUSIC,
                lrcText = lrc,
                translationText = trans,
                isSynced = parsed.isSynced,
                matchedTitle = metaPair.first.ifBlank { title },
                matchedArtist = metaPair.second.ifBlank { artist },
                confidenceScore = sc
            )
        }
        return null
    }

    private fun fetchKuGou(title: String, artist: String, durationMs: Long): OnlineLyricsResult? {
        val keyword = if (artist.isNotBlank()) "$artist-$title" else title
        val durParam = if (durationMs > 0L) "&duration=$durationMs" else ""
        val searchUrl = "https://krcs.kugou.com/search?ver=1&man=yes&client=mobi&keyword=${enc(keyword)}$durParam"
        val searchBody = httpGet(searchUrl) ?: return null
        val root = runCatching { json.parseToJsonElement(searchBody).jsonObject }.getOrNull() ?: return null
        val candidates = root["candidates"] as? JsonArray ?: return null

        val ranked = candidates.mapNotNull { el ->
            val cand = el as? JsonObject ?: return@mapNotNull null
            val id = cand["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val key = cand["accesskey"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val cSong = cand["song"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val cSinger = cand["singer"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val cDur = cand["duration"]?.jsonPrimitive?.doubleOrNull?.toLong() ?: 0L
            val sc = scoreCandidateMatch(
                expectedTitle = title,
                expectedArtist = artist,
                candidateTitle = cSong,
                candidateArtist = cSinger,
                expectedDurationMs = durationMs,
                candidateDurationMs = cDur,
                isSynced = true,
                isWordSynced = false
            )
            if (sc < 40) null else Triple(id to key, cSong to cSinger, sc)
        }.sortedByDescending { it.third }

        val best = ranked.firstOrNull() ?: return null
        val (id, accessKey) = best.first
        val dlUrl = "https://krcs.kugou.com/download?ver=1&client=pc&id=$id&accesskey=$accessKey&fmt=lrc&charset=utf8"
        val dlBody = httpGet(dlUrl) ?: return null
        val dlObj = runCatching { json.parseToJsonElement(dlBody).jsonObject }.getOrNull() ?: return null
        val encodedContent = dlObj["content"]?.jsonPrimitive?.contentOrNull ?: return null
        val decoded = runCatching {
            String(Base64.decode(encodedContent, Base64.DEFAULT), Charsets.UTF_8)
        }.getOrNull()?.trim().orEmpty()
        if (decoded.isBlank()) return null

        val parsed = LrcParser.parse(decoded)
        return OnlineLyricsResult(
            provider = LyricsProvider.KUGOU,
            lrcText = decoded,
            isSynced = parsed.isSynced,
            matchedTitle = best.second.first.ifBlank { title },
            matchedArtist = best.second.second.ifBlank { artist },
            confidenceScore = best.third
        )
    }

    private fun fetchLyristGenius(title: String, artist: String): OnlineLyricsResult? {
        val url = if (artist.isNotBlank()) {
            "https://lyrist.vercel.app/api/${encPath(title)}/${encPath(artist)}"
        } else {
            "https://lyrist.vercel.app/api/${encPath(title)}"
        }
        val body = httpGet(url) ?: return null
        val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull() ?: return null
        val plain = root["lyrics"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (plain.isBlank()) return null
        val mTitle = root["title"]?.jsonPrimitive?.contentOrNull ?: title
        val mArtist = root["artist"]?.jsonPrimitive?.contentOrNull ?: artist
        val sc = scoreCandidateMatch(title, artist, mTitle, mArtist, 0L, 0L, isSynced = false, isWordSynced = false)
        if (sc < 35) return null
        return OnlineLyricsResult(
            provider = LyricsProvider.LYRIST,
            lrcText = plain,
            isSynced = false,
            matchedTitle = mTitle,
            matchedArtist = mArtist,
            confidenceScore = sc
        )
    }

    private fun fetchLyricsOvh(title: String, artist: String): OnlineLyricsResult? {
        if (artist.isBlank()) return null
        val url = "https://api.lyrics.ovh/v1/${encPath(artist)}/${encPath(title)}"
        val body = httpGet(url) ?: return null
        val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull() ?: return null
        val plain = root["lyrics"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (plain.isBlank()) return null
        return OnlineLyricsResult(
            provider = LyricsProvider.LYRICS_OVH,
            lrcText = plain,
            isSynced = false,
            matchedTitle = title,
            matchedArtist = artist,
            confidenceScore = 180
        )
    }

    /**
     * Auto-Generates Word-Level Enhanced Synced Lyrics from YouTube's InnerTube Timed Captions
     * (`fmt=json3` with millisecond-accurate per-word `tOffsetMs`) whenever traditional lyric
     * databases (Apple/Musixmatch/Spotify/LRCLIB/NetEase/QQ/KuGou) have no synced lyrics
     * Prefers creator/official lyric captions first, then auto-generated ASR captions.
     */
    private suspend fun fetchYouTubeTimedCaptions(
        title: String,
        artist: String,
        durationMs: Long
    ): OnlineLyricsResult? = withContext(Dispatchers.IO) {
        val query = listOf(artist, title).filter { it.isNotBlank() }.joinToString(" ").trim()
        if (query.isBlank()) return@withContext null

        val ytCandidates = runCatching {
            val primary = YouTubeMusicService.searchMusic("$query official audio", videosOnly = false)
            if (primary.isNotEmpty()) primary else YouTubeMusicService.searchMusic(query, videosOnly = false)
        }.getOrDefault(emptyList()).take(4)

        for (candidate in ytCandidates) {
            if (candidate.videoId.length != 11) continue
            val lrc = runCatching { fetchJson3CaptionsForVideoId(candidate.videoId) }.getOrNull()
            if (!lrc.isNullOrBlank()) {
                val parsed = LrcParser.parse(lrc)
                if (parsed.lines.size >= 4) {
                    return@withContext OnlineLyricsResult(
                        provider = LyricsProvider.YOUTUBE_AI_CAPTIONS,
                        lrcText = lrc,
                        isSynced = true,
                        isWordSynced = parsed.isEnhanced,
                        matchedTitle = candidate.title.ifBlank { title },
                        matchedArtist = candidate.artist.ifBlank { artist },
                        confidenceScore = if (parsed.isEnhanced) 460 else 390
                    )
                }
            }
        }
        null
    }

    private fun fetchJson3CaptionsForVideoId(videoId: String): String? {
        val payload = JSONObject().apply {
            put("videoId", videoId)
            put("context", JSONObject().apply {
                put("client", JSONObject().apply {
                    put("clientName", "ANDROID")
                    put("clientVersion", "19.44.38")
                    put("androidSdkVersion", 34)
                    put("hl", "en")
                    put("gl", "US")
                })
            })
        }
        val req = Request.Builder()
            .url("https://www.youtube.com/youtubei/v1/player?prettyPrint=false")
            .header("User-Agent", "com.google.android.youtube/19.44.38 (Linux; U; Android 14) gzip")
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        val playerBody = client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            resp.body?.string() ?: return null
        }
        val root = runCatching { JSONObject(playerBody) }.getOrNull() ?: return null
        val tracks = root.optJSONObject("captions")
            ?.optJSONObject("playerCaptionsTracklistRenderer")
            ?.optJSONArray("captionTracks") ?: return null
        if (tracks.length() == 0) return null

        // Score caption tracks: prefer manual/official lyrics over auto-generated ASR, prefer English/original
        var bestUrl: String? = null
        var bestTrackScore = Int.MIN_VALUE
        for (i in 0 until tracks.length()) {
            val tr = tracks.optJSONObject(i) ?: continue
            val baseUrl = tr.optString("baseUrl").trim()
            if (baseUrl.isBlank()) continue
            val kind = tr.optString("kind").lowercase(Locale.US)
            val lang = tr.optString("languageCode").lowercase(Locale.US)
            val isAsr = kind == "asr"
            var sc = if (isAsr) 40 else 120
            if (lang.startsWith("en")) sc += 25
            if (sc > bestTrackScore) {
                bestTrackScore = sc
                bestUrl = baseUrl
            }
        }
        val chosenUrl = bestUrl ?: return null
        val json3Url = if (chosenUrl.contains("fmt=")) {
            chosenUrl.replace(Regex("fmt=[^&]+"), "fmt=json3")
        } else {
            "$chosenUrl&fmt=json3"
        }
        val capBody = httpGet(json3Url) ?: return null
        val capRoot = runCatching { JSONObject(capBody) }.getOrNull() ?: return null
        val events = capRoot.optJSONArray("events") ?: return null

        val noisePattern = Regex("^\\s*[\\[\\(](music|applause|laughter|cheering|instrumental|♪+|♫+|silence)[\\]\\)]\\s*$", RegexOption.IGNORE_CASE)
        val sb = StringBuilder()
        var lastLineStartMs = -1L
        var validLines = 0

        for (i in 0 until events.length()) {
            val ev = events.optJSONObject(i) ?: continue
            val startMs = ev.optLong("tStartMs", -1L)
            if (startMs < 0L) continue
            val segs = ev.optJSONArray("segs") ?: continue
            if (segs.length() == 0) continue

            val words = mutableListOf<Pair<Long, String>>()
            val plainLine = StringBuilder()
            for (j in 0 until segs.length()) {
                val seg = segs.optJSONObject(j) ?: continue
                val rawUtf8 = seg.optString("utf8")
                    .replace("\n", " ")
                    .replace("♪", "")
                    .replace("♫", "")
                val cleaned = rawUtf8.replace(Regex("\\s+"), " ").trim()
                if (cleaned.isBlank()) continue
                val offMs = seg.optLong("tOffsetMs", 0L).coerceAtLeast(0L)
                val absMs = (startMs + offMs).coerceAtLeast(0L)
                plainLine.append(if (plainLine.isEmpty()) cleaned else " $cleaned")
                words.add(absMs to cleaned)
            }

            val lineText = unescapeXml(plainLine.toString()).trim()
            if (lineText.length < 2 || noisePattern.matches(lineText)) continue

            val safeLineMs = if (startMs <= lastLineStartMs) lastLineStartMs + 60L else startMs
            lastLineStartMs = safeLineMs
            val lineTs = LrcParser.formatTimestamp(safeLineMs)

            if (words.size >= 2) {
                sb.append("[$lineTs]")
                words.forEachIndexed { idx, (wMs, wTxt) ->
                    val safeWMs = wMs.coerceAtLeast(safeLineMs)
                    val prefix = if (idx == 0) "" else " "
                    sb.append("<${LrcParser.formatTimestamp(safeWMs)}>$prefix${unescapeXml(wTxt)}")
                }
                sb.append('\n')
            } else {
                sb.append("[$lineTs]$lineText\n")
            }
            validLines++
        }
        return if (validLines >= 4) sb.toString().trim() else null
    }

    /**
     * Synthesizes high-precision syllable-weighted Enhanced LRC (`[mm:ss.xx]<mm:ss.xx>word`)
     * from plain unsynced lyrics so VocalSyncLyricsEngine & AutoLrcOffsetCalibrator can lock
     * onto the live voice even when only plain text lyrics exist.
     */
    fun synthesizeEnhancedLrcFromPlain(plainLyrics: String, durationMs: Long): String {
        val rawLines = plainLyrics.lines()
        val entries = mutableListOf<Pair<String, Boolean>>() // (lineText, precededByStanzaBreak)
        var pendingBreak = false
        for (raw in rawLines) {
            val clean = raw.trim()
            if (clean.isBlank()) {
                if (entries.isNotEmpty()) pendingBreak = true
                continue
            }
            if (clean.startsWith("[") && clean.endsWith("]") && clean.length < 36) {
                if (entries.isNotEmpty()) pendingBreak = true
                continue
            }
            entries.add(clean to pendingBreak)
            pendingBreak = false
        }
        if (entries.size < 2) return ""

        val totalMs = if (durationMs > 20_000L) durationMs else (entries.size * 3_400L + 18_000L)
        val introMs = (totalMs * 0.065f).toLong().coerceIn(3_500L, 18_000L)
        val outroMs = (totalMs * 0.055f).toLong().coerceIn(3_000L, 14_000L)
        val usableMs = (totalMs - introMs - outroMs).coerceAtLeast(entries.size * 1_600L)

        // Weight each line by syllable count + stanza breath pauses for natural vocal cadence
        val weights = entries.map { (text, hasBreak) ->
            val syls = VocalSyncLyricsEngine.countLineSyllables(text).coerceAtLeast(2)
            val breakBonus = if (hasBreak) 4.2f else 0f
            syls.toFloat() + 1.6f + breakBonus
        }
        val totalWeight = weights.sum().coerceAtLeast(1f)

        val sb = StringBuilder()
        var cursorMs = introMs.toDouble()
        entries.forEachIndexed { idx, (text, hasBreak) ->
            if (hasBreak) {
                cursorMs += (4.2 / totalWeight) * usableMs
            }
            val lineStartMs = cursorMs.toLong().coerceAtLeast(0L)
            val lineSyls = VocalSyncLyricsEngine.countLineSyllables(text).coerceAtLeast(2)
            val lineSpanMs = (((lineSyls + 1.6) / totalWeight) * usableMs).toLong().coerceIn(1_100L, 9_000L)
            val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }

            sb.append("[${LrcParser.formatTimestamp(lineStartMs)}]")
            if (words.size >= 2) {
                val wordSyls = words.map { VocalSyncLyricsEngine.splitWordIntoSyllables(it).size.coerceAtLeast(1) }
                val sumWSyls = wordSyls.sum().coerceAtLeast(1)
                var wCursor = lineStartMs.toDouble()
                val vocalSpan = (lineSpanMs * 0.88).coerceAtLeast(600.0)
                words.forEachIndexed { wIdx, word ->
                    val ts = LrcParser.formatTimestamp(wCursor.toLong())
                    val prefix = if (wIdx == 0) "" else " "
                    sb.append("<$ts>$prefix$word")
                    wCursor += (wordSyls[wIdx].toDouble() / sumWSyls.toDouble()) * vocalSpan
                }
            } else {
                sb.append(text)
            }
            sb.append('\n')
            cursorMs += lineSpanMs
        }
        return sb.toString().trim()
    }

    private fun parseTtmlToLrc(ttml: String): String {
        val pRegex = Regex("<p[^>]*begin=\"([^\"]+)\"[^>]*>(.*?)</p>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val spanRegex = Regex("<span[^>]*begin=\"([^\"]+)\"[^>]*>(.*?)</span>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val tagStrip = Regex("<[^>]+>")
        val sb = StringBuilder()

        pRegex.findAll(ttml).forEach { match ->
            val lineMs = parseTtmlTimeMs(match.groupValues[1])
            val inner = match.groupValues[2]
            val spans = spanRegex.findAll(inner).toList()
            val ts = LrcParser.formatTimestamp(lineMs)
            if (spans.isNotEmpty()) {
                sb.append("[$ts]")
                spans.forEach { sp ->
                    val wMs = parseTtmlTimeMs(sp.groupValues[1])
                    val wTxt = unescapeXml(tagStrip.replace(sp.groupValues[2], ""))
                    if (wTxt.isNotEmpty()) {
                        sb.append("<${LrcParser.formatTimestamp(wMs)}>$wTxt")
                    }
                }
                sb.append('\n')
            } else {
                val plain = unescapeXml(tagStrip.replace(inner, "")).trim()
                if (plain.isNotBlank()) {
                    sb.append("[$ts]$plain\n")
                }
            }
        }
        return sb.toString().trim()
    }

    private fun parseTtmlTimeMs(raw: String): Long {
        val s = raw.trim().removeSuffix("s")
        if (!s.contains(":")) {
            return ((s.toDoubleOrNull() ?: 0.0) * 1000.0).toLong()
        }
        val parts = s.split(":")
        return when (parts.size) {
            2 -> {
                val min = parts[0].toLongOrNull() ?: 0L
                val sec = parts[1].toDoubleOrNull() ?: 0.0
                min * 60_000L + (sec * 1000.0).toLong()
            }
            3 -> {
                val hr = parts[0].toLongOrNull() ?: 0L
                val min = parts[1].toLongOrNull() ?: 0L
                val sec = parts[2].toDoubleOrNull() ?: 0.0
                hr * 3_600_000L + min * 60_000L + (sec * 1000.0).toLong()
            }
            else -> 0L
        }
    }

    private fun unescapeXml(s: String): String = s
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")

    private fun httpGet(url: String, extraHeaders: Map<String, String> = emptyMap()): String? {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json, text/plain, */*")
        extraHeaders.forEach { (k, v) -> builder.header(k, v) }
        client.newCall(builder.build()).execute().use { resp ->
            if (!resp.isSuccessful) return null
            return resp.body?.string()
        }
    }

    private fun cleanQuery(raw: String): String = raw
        .replace(Regex("\\([^)]*(official|audio|video|lyric|remaster|feat\\.|ft\\.|jesc|eurovision|live|ver\\.|version)[^)]*\\)", RegexOption.IGNORE_CASE), "")
        .replace(Regex("\\[[^]]*(official|audio|video|lyric|flac|hi-res|jesc|live|hd|4k)[^]]*]", RegexOption.IGNORE_CASE), "")
        .replace(Regex("\\.(mp3|flac|wav|m4a|ogg|opus|aac|alac|wma)$", RegexOption.IGNORE_CASE), "")
        .replace(Regex("\\s{2,}"), " ")
        .trim()

    private fun cleanArtistQuery(raw: String): String = raw
        .replace(Regex("\\s*-\\s*Topic$", RegexOption.IGNORE_CASE), "")
        .split(",", "·", "•", "&", "feat.", "ft.", "featuring")
        .firstOrNull()
        ?.trim()
        .orEmpty()
        .takeIf {
            !it.equals("Unknown Artist", ignoreCase = true) &&
                !it.equals("YouTube Music", ignoreCase = true) &&
                !it.equals("Live Radio", ignoreCase = true) &&
                !it.equals("Live Broadcast", ignoreCase = true)
        }
        .orEmpty()

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun encPath(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")
}
