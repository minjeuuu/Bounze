package com.example.orng.audio

data class EqPresetSpec(
    val name: String,
    val preampDb: Float,
    val bandsDb: List<Float>
)

data class VibePresetSpec(
    val name: String,
    val speed: Float,
    val pitchPreserve: Boolean,
    val reverbPreset: String,
    val reverbWet: Float,
    val eqPresetName: String
)

object EqPresets {
    val bandLabels = listOf("32", "64", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")
    val bandFrequenciesHz = listOf(32f, 64f, 125f, 250f, 500f, 1000f, 2000f, 4000f, 8000f, 16000f)

    val builtIn: List<EqPresetSpec> = listOf(
        EqPresetSpec("Flat", 0f, listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)),
        EqPresetSpec("Vocal Boost", 0f, listOf(-2f, -1f, 0f, 2f, 4f, 5f, 4f, 2f, 0f, -1f)),
        EqPresetSpec("Bass Boost", -1f, listOf(6f, 5.5f, 4f, 2f, 0f, 0f, 0f, 0.5f, 1f, 1f)),
        EqPresetSpec("Treble Boost", 0f, listOf(0f, 0f, 0f, 0f, 1f, 2f, 3.5f, 5f, 5.5f, 6f)),
        EqPresetSpec("Acoustic", 0f, listOf(2f, 2.5f, 2f, 1f, 0f, 1f, 2.5f, 3f, 2f, 1.5f)),
        EqPresetSpec("Lo-Fi", 0f, listOf(3f, 4f, 2.5f, 1f, 0f, -1f, -3f, -4.5f, -6f, -7f)),
        EqPresetSpec("Classical", 0f, listOf(3f, 2.5f, 1.5f, 0f, -1f, -1f, 0f, 2f, 3f, 3.5f)),
        EqPresetSpec("Pop", 0f, listOf(-1f, 1.5f, 3.5f, 4f, 2f, 0f, -1f, 1.5f, 2.5f, 3f)),
        EqPresetSpec("Rock", -0.5f, listOf(4f, 3f, 2f, 0.5f, -1f, -0.5f, 2f, 3.5f, 4f, 4f)),
        EqPresetSpec("Jazz", 0f, listOf(2.5f, 2f, 1f, 2f, -1.5f, -1.5f, 0f, 1.5f, 2.5f, 3f)),
        EqPresetSpec("Electronic", -1f, listOf(5f, 4.5f, 2f, 0f, -1.5f, 1f, 2.5f, 3.5f, 4.5f, 5f)),
        EqPresetSpec("Late Night", 1f, listOf(-2f, -1f, 1f, 2.5f, 3f, 2.5f, 1.5f, 0f, -1.5f, -2.5f)),
        EqPresetSpec("Studio Monitor", 0f, listOf(0.5f, 0.5f, 0f, 0f, 0f, 0f, 0.5f, 0.5f, 1f, 1f)),
        EqPresetSpec("Podcast", 1f, listOf(-4f, -3f, -1f, 2f, 4f, 4.5f, 3f, 1f, -1f, -2f)),
        EqPresetSpec("Small Speakers", 1f, listOf(-4f, -2f, 2f, 4f, 3f, 2f, 2.5f, 3f, 2f, 0f))
    )

    val vibePresets: List<VibePresetSpec> = listOf(
        VibePresetSpec("Normal", 1.0f, true, "Off", 0f, "Flat"),
        VibePresetSpec("Slowed + Reverb", 0.82f, false, "Dreamy Cloud", 0.45f, "Late Night"),
        VibePresetSpec("Nightcore", 1.24f, false, "Off", 0f, "Pop"),
        VibePresetSpec("Lo-Fi Radio", 0.94f, true, "Small Room", 0.22f, "Lo-Fi"),
        VibePresetSpec("Acoustic Warmth", 1.0f, true, "Concert Hall", 0.25f, "Acoustic")
    )
}
