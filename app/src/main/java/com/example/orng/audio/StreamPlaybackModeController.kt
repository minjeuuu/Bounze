package com.example.orng.audio

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class StreamPlaybackMode {
    AUDIO_ONLY,
    VIDEO_THEATER
}

/**
 * Single source of truth for YouTube / online stream Audio vs. Video mode:
 * - Defaults strictly to AUDIO_ONLY and NEVER auto-switches to VIDEO_THEATER.
 * - Physically disables ExoPlayer's video renderer track when in AUDIO_ONLY mode.
 * - Preserves `pendingResumePositionMs` when switching between Audio <-> Video so the
 *   official video starts right where the audio left off with zero black screen.
 * - Provides tuned anti-buffering `DefaultLoadControl` profiles for both Audio and HD Video.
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

    /** Call when the user taps "Audio Only", closes the video overlay, or starts a YouTube Music audio track. */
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
     * Tuned anti-stall LoadControl for YouTube Audio & Live Radio:
     * Buffers 15s–60s ahead so CDN dips never cause sudden mid-song stops.
     */
    @OptIn(UnstableApi::class)
    fun buildAntiStallAudioLoadControl(): DefaultLoadControl =
        DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 15_000,
                /* maxBufferMs = */ 60_000,
                /* bufferForPlaybackMs = */ 800,
                /* bufferForPlaybackAfterRebufferMs = */ 1_800
            )
            .setBackBuffer(10_000, true)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

    /**
     * Tuned anti-buffering LoadControl for HD YouTube Video Theater:
     * Fast 1.2s startup with deep 20s–50s read-ahead buffer so HD video plays smoothly.
     */
    @OptIn(UnstableApi::class)
    fun buildSmoothVideoLoadControl(): DefaultLoadControl =
        DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 20_000,
                /* maxBufferMs = */ 50_000,
                /* bufferForPlaybackMs = */ 1_200,
                /* bufferForPlaybackAfterRebufferMs = */ 2_500
            )
            .setBackBuffer(8_000, true)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()
}
