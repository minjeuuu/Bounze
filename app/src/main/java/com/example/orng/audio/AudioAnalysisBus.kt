package com.example.orng.audio

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AudioTelemetry(
    val fftBins: List<Float> = List(32) { 0f },
    val waveform: List<Float> = List(32) { 0f },
    val leftVu: Float = 0f,
    val rightVu: Float = 0f,
    val leftRms: Float = 0f,
    val rightRms: Float = 0f,
    val rmsLevel: Float = 0f,
    val peakLevel: Float = 0f,
    val subBassEnergy: Float = 0f,
    val bassEnergy: Float = 0f,
    val midEnergy: Float = 0f,
    val trebleEnergy: Float = 0f,
    val overallEnergy: Float = 0f,
    val beatPulse: Float = 0f,
    val isClipping: Boolean = false
) {
    val rms: Float get() = rmsLevel
    val bass: Float get() = bassEnergy
    val mid: Float get() = midEnergy
    val treble: Float get() = trebleEnergy
}

object AudioAnalysisBus {
    private val _telemetry = MutableStateFlow(AudioTelemetry())
    val telemetry: StateFlow<AudioTelemetry> = _telemetry.asStateFlow()

    fun publish(data: AudioTelemetry) {
        _telemetry.value = data
    }

    fun reset() {
        _telemetry.value = AudioTelemetry()
    }
}
