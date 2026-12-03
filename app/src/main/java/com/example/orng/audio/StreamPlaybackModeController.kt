package com.example.orng.audio

import androidx.media3.common.C
import androidx.media3.common.Player
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class StreamPlaybackMode {
    AUDIO_ONLY,
    VIDEO_THEATER
}

/**
 * Single source of truth for YouTube / online stream Audio vs. Video mode.
 * - Defaults strictly to AUDIO_ONLY.
 * - NEVER auto-switches to VIDEO_THEATER on track change, buffer, or videoSizeChanged.
 * - Physically disables ExoPlayer's video renderer track when in AUDIO_ONLY mode.
 */
object StreamPlaybackModeController {

    private val _mode = MutableStateFlow(StreamPlaybackMode.AUDIO_ONLY)
    val mode: StateFlow<StreamPlaybackMode> = _mode.asStateFlow()

    val isVideoTheaterActive: Boolean
        get() = _mode.value == StreamPlaybackMode.VIDEO_THEATER

    /** Call ONLY when the user explicitly taps the "Watch Video" / "Video" button. */
    fun openVideoTheater(player: Player? = null) {
        _mode.value = StreamPlaybackMode.VIDEO_THEATER
        player?.let { applyToPlayer(it) }
    }

    /** Call when the user taps "Audio Only", closes the video overlay, or starts a YouTube Music audio track. */
    fun lockAudioOnly(player: Player? = null) {
        _mode.value = StreamPlaybackMode.AUDIO_ONLY
        player?.let { applyToPlayer(it) }
    }

    /**
     * Enforces Media3 TrackSelectionParameters so ExoPlayer does not decode video frames
     * or fire video-size callbacks while in AUDIO_ONLY mode.
     */
    fun applyToPlayer(player: Player) {
        val disableVideo = _mode.value == StreamPlaybackMode.AUDIO_ONLY
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, disableVideo)
            .build()
    }
}
