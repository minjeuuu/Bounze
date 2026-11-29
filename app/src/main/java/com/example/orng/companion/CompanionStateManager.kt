package com.example.orng.companion

import com.example.orng.audio.AudioTelemetry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class CompanionMoodState(val label: String, val badgeText: String) {
    SLEEPING("Sleepy", "zZz Idle"),
    GROOVE_SWAY("Chill Groove", "Cozy Sway"),
    VIBE_BOUNCE("Hyped Bounce", "Beat Bounce"),
    SCRUBBING("Scrubbing", "Fast Seek"),
    SINGING("Singing", "Vocal Glow"),
    STUDYING("Focusing", "Study Mode"),
    CHEERING("Cheering", "Combo Hype!")
}

data class CompanionUiSnapshot(
    val moodState: CompanionMoodState = CompanionMoodState.SLEEPING,
    val energyScale: Float = 1f,
    val reactionCaption: String = "Tap buddy for good vibes",
    val isCheerBurst: Boolean = false,
    val sparkleIntensity: Float = 0.25f
)

class CompanionStateManager {
    private val _snapshot = MutableStateFlow(CompanionUiSnapshot())
    val snapshot: StateFlow<CompanionUiSnapshot> = _snapshot.asStateFlow()

    private var cheerUntilMs: Long = 0L
    private var lastIsPlaying: Boolean = false
    private var lastEnergy: Float = 0f
    private var lastBeatPulse: Float = 0f
    private var isScrubbing: Boolean = false
    private var isStudying: Boolean = false
    private var isLyricsMode: Boolean = false
    private var moodBadge: String = "Cozy"
    private var bpm: Int = 104

    fun onContextChanged(
        isPlaying: Boolean,
        telemetry: AudioTelemetry,
        bpm: Int,
        moodBadge: String,
        isLyricsMode: Boolean,
        isStudying: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ) {
        this.lastIsPlaying = isPlaying
        this.lastEnergy = telemetry.overallEnergy
        this.lastBeatPulse = telemetry.beatPulse
        this.bpm = bpm
        this.moodBadge = moodBadge
        this.isLyricsMode = isLyricsMode
        this.isStudying = isStudying
        recompute(nowMs)
    }

    fun onScrubbingChanged(scrubbing: Boolean, nowMs: Long = System.currentTimeMillis()) {
        this.isScrubbing = scrubbing
        recompute(nowMs)
    }

    fun onCheer(caption: String = "Yay! High Score!", durationMs: Long = 3200L, nowMs: Long = System.currentTimeMillis()) {
        cheerUntilMs = nowMs + durationMs
        _snapshot.value = CompanionUiSnapshot(
            moodState = CompanionMoodState.CHEERING,
            energyScale = 1.24f,
            reactionCaption = caption,
            isCheerBurst = true,
            sparkleIntensity = 1f
        )
    }

    fun onPet(nowMs: Long = System.currentTimeMillis()) {
        onCheer(caption = CompanionCatalog.chatterLines.random(), durationMs = 2400L, nowMs = nowMs)
    }

    fun onTrackSkipped(trackTitle: String, nowMs: Long = System.currentTimeMillis()) {
        cheerUntilMs = nowMs + 1600L
        _snapshot.value = CompanionUiSnapshot(
            moodState = CompanionMoodState.VIBE_BOUNCE,
            energyScale = 1.15f,
            reactionCaption = "Next up: ${trackTitle.take(22)}",
            isCheerBurst = true,
            sparkleIntensity = 0.85f
        )
    }

    private fun recompute(nowMs: Long) {
        if (nowMs < cheerUntilMs && !isScrubbing) {
            return
        }
        val state = when {
            isScrubbing -> CompanionMoodState.SCRUBBING
            isStudying && lastIsPlaying -> CompanionMoodState.STUDYING
            !lastIsPlaying -> if (isStudying) CompanionMoodState.STUDYING else CompanionMoodState.SLEEPING
            isLyricsMode -> CompanionMoodState.SINGING
            bpm >= 112 || lastBeatPulse > 0.56f || lastEnergy > 0.52f || moodBadge.equals("Hype", true) || moodBadge.equals("Energetic", true) ->
                CompanionMoodState.VIBE_BOUNCE
            else -> CompanionMoodState.GROOVE_SWAY
        }
        val caption = when (state) {
            CompanionMoodState.SLEEPING -> "Waiting for a beat..."
            CompanionMoodState.SCRUBBING -> "Hold on! Fast-forwarding!"
            CompanionMoodState.STUDYING -> "Lo-fi study focus on!"
            CompanionMoodState.SINGING -> "Singing along with lyrics!"
            CompanionMoodState.VIBE_BOUNCE -> "Vibing at $bpm BPM!"
            CompanionMoodState.GROOVE_SWAY -> "Cruising in $moodBadge mood"
            CompanionMoodState.CHEERING -> "Feeling sparkly!"
        }
        val scale = when (state) {
            CompanionMoodState.SLEEPING -> 0.96f
            CompanionMoodState.SCRUBBING -> 1.08f
            CompanionMoodState.VIBE_BOUNCE -> 1.04f + (lastBeatPulse * 0.14f)
            CompanionMoodState.CHEERING -> 1.2f
            else -> 1.0f + (lastBeatPulse * 0.06f)
        }
        _snapshot.value = CompanionUiSnapshot(
            moodState = state,
            energyScale = scale.coerceIn(0.9f, 1.3f),
            reactionCaption = caption,
            isCheerBurst = state == CompanionMoodState.CHEERING,
            sparkleIntensity = if (lastIsPlaying) (0.35f + lastEnergy * 0.65f).coerceIn(0.3f, 1f) else 0.12f
        )
    }
}
