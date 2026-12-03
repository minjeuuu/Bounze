package com.example.orng.audio

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.upstream.DefaultAllocator
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class StreamPlaybackMode {
    AUDIO_ONLY,
    VIDEO_THEATER
}

data class StreamBufferProfile(
    val minBufferMs: Int,
    val maxBufferMs: Int,
    val bufferForPlaybackMs: Int,
    val bufferForPlaybackAfterRebufferMs: Int,
    val backBufferMs: Int,
    val targetBufferBytes: Int
)

enum class StreamRecoveryAction {
    RETRY_FORCE_HLS_MIME,
    RETRY_ROTATE_HEADERS,
    SEEK_TO_LIVE_EDGE,
    RETRY_BACKOFF,
    SKIP_TO_FALLBACK
}

data class StreamErrorDiagnosis(
    val errorCode: Int,
    val shortLabel: String,
    val userMessage: String,
    val recommendedAction: StreamRecoveryAction,
    val isRecoverable: Boolean
)

/**
 * Single source of truth for YouTube / HLS / IPTV Audio vs. Video mode, Anti-Stall Buffers,
 * and automatic Media3 error recovery (`ERROR_CODE_IO_BAD_HTTP_STATUS`,
 * `ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED`, `ERROR_CODE_BEHIND_LIVE_WINDOW`, etc.).
 */
object StreamPlaybackModeController {

    private val _mode = MutableStateFlow(StreamPlaybackMode.AUDIO_ONLY)
    val mode: StateFlow<StreamPlaybackMode> = _mode.asStateFlow()

    @Volatile
    var pendingResumePositionMs: Long = 0L
        private set

    val isVideoTheaterActive: Boolean
        get() = _mode.value == StreamPlaybackMode.VIDEO_THEATER

    /** Call ONLY when the user explicitly taps the "Watch Video" / "Video" button. */
    fun openVideoTheater(player: Player? = null, resumePositionMs: Long = 0L) {
        pendingResumePositionMs = resumePositionMs.coerceAtLeast(0L)
        _mode.value = StreamPlaybackMode.VIDEO_THEATER
        player?.let { applyToPlayer(it) }
    }

    /** Call when the user taps "Audio Only", closes the video overlay, or starts an audio track. */
    fun lockAudioOnly(player: Player? = null, resumePositionMs: Long = 0L) {
        pendingResumePositionMs = resumePositionMs.coerceAtLeast(0L)
        _mode.value = StreamPlaybackMode.AUDIO_ONLY
        player?.let { applyToPlayer(it) }
    }

    fun consumePendingResumePositionMs(): Long {
        val pos = pendingResumePositionMs
        pendingResumePositionMs = 0L
        return pos
    }

    fun applyToPlayer(player: Player) {
        val disableVideo = _mode.value == StreamPlaybackMode.AUDIO_ONLY
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, disableVideo)
            .build()
    }

    /**
     * Detects whether a URL should be treated as HLS (`.m3u8` / `.m3u` / manifest) or DASH (`.mpd`).
     * Explicitly setting `MimeTypes.APPLICATION_M3U8` prevents `ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED`
     * when IPTV/FAST servers return `text/plain` or `application/octet-stream`.
     */
    fun inferStreamMimeType(url: String, forceHls: Boolean = false): String? {
        if (forceHls) return MimeTypes.APPLICATION_M3U8
        val low = url.trim().lowercase(Locale.US)
        return when {
            low.contains(".m3u8") ||
                low.contains(".m3u") ||
                low.contains("/hls/") ||
                low.contains("format=m3u8") ||
                low.contains("manifest.googlevideo.com") ||
                low.contains("playlist.m3u") ||
                low.contains("master.m3u") ||
                low.contains("index.m3u") -> MimeTypes.APPLICATION_M3U8
            low.contains(".mpd") || low.contains("/dash/") -> MimeTypes.APPLICATION_MPD
            low.contains(".ism/manifest") -> MimeTypes.APPLICATION_SS
            else -> null
        }
    }

    /**
     * Builds a resilient `MediaItem` with explicit HLS/DASH MIME hints so ExoPlayer never fails
     * with `ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED` on misconfigured IPTV/HLS CDNs.
     */
    fun buildResilientMediaItem(
        streamUrl: String,
        mediaId: String = streamUrl,
        forceHls: Boolean = false
    ): MediaItem {
        val builder = MediaItem.Builder()
            .setMediaId(mediaId)
            .setUri(Uri.parse(streamUrl.trim()))
        inferStreamMimeType(streamUrl, forceHls = forceHls)?.let { mime ->
            builder.setMimeType(mime)
        }
        return builder.build()
    }

    /**
     * Rotates browser/player User-Agents when an IPTV or HLS CDN returns HTTP 403 / 401 / 406.
     */
    val fallbackUserAgents: List<String> = listOf(
        "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Mobile Safari/537.36",
        "VLC/3.0.20 LibVLC/3.0.20",
        "ExoPlayerLib/2.19.1 (Linux; Android 15) ExoPlayerLib/2.19.1",
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36"
    )

    fun userAgentForRetry(attemptIndex: Int): String =
        fallbackUserAgents[attemptIndex.coerceAtLeast(0) % fallbackUserAgents.size]

    /**
     * Classifies any Media3 `PlaybackException` into a structured recovery plan.
     */
    fun diagnosePlaybackError(error: PlaybackException, currentUrl: String): StreamErrorDiagnosis {
        val isHlsCandidate = inferStreamMimeType(currentUrl) == MimeTypes.APPLICATION_M3U8 ||
            currentUrl.contains("live", ignoreCase = true) ||
            currentUrl.contains("stream", ignoreCase = true)

        return when (error.errorCode) {
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
            PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED,
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED -> StreamErrorDiagnosis(
                errorCode = error.errorCode,
                shortLabel = "CONTAINER / M3U8",
                userMessage = "Stream format header mismatch — switching to forced HLS (.m3u8) parser.",
                recommendedAction = StreamRecoveryAction.RETRY_FORCE_HLS_MIME,
                isRecoverable = true
            )

            PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS -> StreamErrorDiagnosis(
                errorCode = error.errorCode,
                shortLabel = "HTTP STATUS",
                userMessage = "CDN rejected request — rotating stream headers & refreshing URL.",
                recommendedAction = StreamRecoveryAction.RETRY_ROTATE_HEADERS,
                isRecoverable = true
            )

            PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW -> StreamErrorDiagnosis(
                errorCode = error.errorCode,
                shortLabel = "LIVE WINDOW",
                userMessage = "Live stream fell behind buffer — snapping back to live edge.",
                recommendedAction = StreamRecoveryAction.SEEK_TO_LIVE_EDGE,
                isRecoverable = true
            )

            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
            PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE,
            PlaybackException.ERROR_CODE_IO_UNSPECIFIED -> StreamErrorDiagnosis(
                errorCode = error.errorCode,
                shortLabel = "NETWORK RETRY",
                userMessage = "Connection hiccup — reconnecting stream buffer...",
                recommendedAction = if (isHlsCandidate) {
                    StreamRecoveryAction.RETRY_FORCE_HLS_MIME
                } else {
                    StreamRecoveryAction.RETRY_BACKOFF
                },
                isRecoverable = true
            )

            else -> StreamErrorDiagnosis(
                errorCode = error.errorCode,
                shortLabel = "STREAM ERROR",
                userMessage = error.localizedMessage ?: "Playback interrupted — tap Retry or Next.",
                recommendedAction = StreamRecoveryAction.RETRY_BACKOFF,
                isRecoverable = true
            )
        }
    }

    val audioBufferProfile = StreamBufferProfile(
        minBufferMs = 30_000,
        maxBufferMs = 90_000,
        bufferForPlaybackMs = 650,
        bufferForPlaybackAfterRebufferMs = 1_500,
        backBufferMs = 15_000,
        targetBufferBytes = C.LENGTH_UNSET
    )

    val hdVideoBufferProfile = StreamBufferProfile(
        minBufferMs = 28_000,
        maxBufferMs = 80_000,
        bufferForPlaybackMs = 1_100,
        bufferForPlaybackAfterRebufferMs = 2_200,
        backBufferMs = 10_000,
        targetBufferBytes = C.LENGTH_UNSET
    )

    val hlsLiveBufferProfile = StreamBufferProfile(
        minBufferMs = 15_000,
        maxBufferMs = 50_000,
        bufferForPlaybackMs = 1_000,
        bufferForPlaybackAfterRebufferMs = 2_000,
        backBufferMs = 8_000,
        targetBufferBytes = C.LENGTH_UNSET
    )

    val liveRadioBufferProfile = StreamBufferProfile(
        minBufferMs = 12_000,
        maxBufferMs = 45_000,
        bufferForPlaybackMs = 800,
        bufferForPlaybackAfterRebufferMs = 1_800,
        backBufferMs = 6_000,
        targetBufferBytes = C.LENGTH_UNSET
    )

    @OptIn(UnstableApi::class)
    fun buildAntiStallAudioLoadControl(): DefaultLoadControl =
        buildLoadControlFromProfile(audioBufferProfile)

    @OptIn(UnstableApi::class)
    fun buildSmoothVideoLoadControl(): DefaultLoadControl =
        buildLoadControlFromProfile(hdVideoBufferProfile)

    @OptIn(UnstableApi::class)
    fun buildHlsLiveLoadControl(): DefaultLoadControl =
        buildLoadControlFromProfile(hlsLiveBufferProfile)

    @OptIn(UnstableApi::class)
    fun buildLiveRadioLoadControl(): DefaultLoadControl =
        buildLoadControlFromProfile(liveRadioBufferProfile)

    /**
     * Resilient LoadErrorHandlingPolicy that retries HTTP 403/429/5xx and transient HLS segment
     * errors with capped exponential backoff instead of immediately killing playback.
     */
    @OptIn(UnstableApi::class)
    fun buildResilientLoadErrorPolicy(maxRetries: Int = 6): LoadErrorHandlingPolicy {
        return object : DefaultLoadErrorHandlingPolicy(maxRetries) {
            override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorHandlingPolicy.LoadErrorInfo): Long {
                val base = super.getRetryDelayMsFor(loadErrorInfo)
                if (base == C.TIME_UNSET) {
                    return (loadErrorInfo.errorCount * 750L).coerceAtMost(4_500L)
                }
                return base.coerceAtMost(4_500L)
            }
        }
    }

    @OptIn(UnstableApi::class)
    private fun buildLoadControlFromProfile(profile: StreamBufferProfile): DefaultLoadControl {
        return DefaultLoadControl.Builder()
            .setAllocator(DefaultAllocator(true, C.DEFAULT_BUFFER_SEGMENT_SIZE))
            .setBufferDurationsMs(
                profile.minBufferMs,
                profile.maxBufferMs,
                profile.bufferForPlaybackMs,
                profile.bufferForPlaybackAfterRebufferMs
            )
            .setTargetBufferBytes(profile.targetBufferBytes)
            .setBackBuffer(profile.backBufferMs, true)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()
    }
}
q
