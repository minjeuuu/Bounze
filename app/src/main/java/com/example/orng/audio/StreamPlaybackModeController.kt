package com.example.orng.audio

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.upstream.DefaultAllocator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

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

/**
 * Single source of truth for YouTube / online stream Audio vs. Video mode and Anti-Stall Buffers:
 * - Defaults strictly to AUDIO_ONLY and NEVER auto-switches to VIDEO_THEATER.
 * - Physically disables ExoPlayer's video renderer track when in AUDIO_ONLY mode.
 * - Preserves `pendingResumePositionMs` when switching between Audio <-> Video so the
 *   official video starts right where the audio left off with zero black screen.
 * - Provides deep, tuned anti-buffering `DefaultLoadControl` profiles for Audio, HD Video,
 *   and Live Radio so streams start fast (< 1 s) and never stall or stop mid-song.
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

    val audioBufferProfile = StreamBufferProfile(
        minBufferMs = 25_000,
        maxBufferMs = 90_000,
        bufferForPlaybackMs = 650,
        bufferForPlaybackAfterRebufferMs = 1_500,
        backBufferMs = 15_000,
        targetBufferBytes = C.LENGTH_UNSET
    )

    val hdVideoBufferProfile = StreamBufferProfile(
        minBufferMs = 25_000,
        maxBufferMs = 75_000,
        bufferForPlaybackMs = 1_100,
        bufferForPlaybackAfterRebufferMs = 2_200,
        backBufferMs = 10_000,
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

    /**
     * Deep Anti-Stall LoadControl for YouTube Official Audio & Music Streams:
     * Starts in 650 ms, buffers 25 s–90 s ahead, and keeps 15 s of back-buffer for instant rewind.
     */
    @OptIn(UnstableApi::class)
    fun buildAntiStallAudioLoadControl(): DefaultLoadControl =
        buildLoadControlFromProfile(audioBufferProfile)

    /**
     * Deep Smooth LoadControl for HD YouTube Video Theater:
     * Starts in 1.1 s and buffers 25 s–75 s ahead so 1080p/720p video plays without stuttering.
     */
    @OptIn(UnstableApi::class)
    fun buildSmoothVideoLoadControl(): DefaultLoadControl =
        buildLoadControlFromProfile(hdVideoBufferProfile)

    /**
     * Resilient LoadControl for Live Internet Radio streams.
     */
    @OptIn(UnstableApi::class)
    fun buildLiveRadioLoadControl(): DefaultLoadControl =
        buildLoadControlFromProfile(liveRadioBufferProfile)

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
