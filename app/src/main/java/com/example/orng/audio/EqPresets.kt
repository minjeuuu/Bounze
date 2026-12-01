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
        // Reference & Mastering
        EqPresetSpec("Flat", 0f, listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)),
        EqPresetSpec("Studio Monitor", 0f, listOf(0.5f, 0.5f, 0f, 0f, 0f, 0f, 0.5f, 0.5f, 1f, 1f)),
        EqPresetSpec("Harman Target", -0.5f, listOf(3.5f, 2.5f, 0.5f, -0.5f, 0f, 0.5f, 2f, 2.5f, 1.5f, 0.5f)),
        EqPresetSpec("Audiophile Air", -0.5f, listOf(1.5f, 1f, 0.5f, 0f, 0f, 0.5f, 1.5f, 2.5f, 3.5f, 4.5f)),
        EqPresetSpec("Warm Analog", 0f, listOf(2.5f, 3f, 2f, 1.5f, 0.5f, 0f, -0.5f, -1f, -1.5f, -2f)),
        EqPresetSpec("Crystal Clear", -0.5f, listOf(-1f, -0.5f, 0f, 0.5f, 1.5f, 2.5f, 3.5f, 4.5f, 4f, 3.5f)),
        EqPresetSpec("V-Shape Fun", -1.5f, listOf(5.5f, 4.5f, 2f, -1f, -2.5f, -1.5f, 1.5f, 3.5f, 4.5f, 5f)),
        EqPresetSpec("U-Shape Hi-Fi", -1f, listOf(4f, 3f, 1f, 0f, -0.5f, -0.5f, 0.5f, 2f, 3.5f, 4.5f)),
        EqPresetSpec("Loudness Contour", -1f, listOf(4.5f, 3.5f, 1.5f, 0f, -1f, -0.5f, 0.5f, 2f, 3.5f, 4f)),

        // Bass & Treble
        EqPresetSpec("Bass Boost", -1.5f, listOf(6f, 5.5f, 4f, 2f, 0f, 0f, 0f, 0.5f, 1f, 1f)),
        EqPresetSpec("Sub-Bass Earthquake", -2.5f, listOf(8.5f, 7f, 4f, 1f, -1f, -0.5f, 0.5f, 1f, 1.5f, 1.5f)),
        EqPresetSpec("Punchy Mid-Bass", -1f, listOf(2f, 5.5f, 5f, 2.5f, 0f, 0f, 1f, 1.5f, 1f, 0.5f)),
        EqPresetSpec("Treble Boost", -0.5f, listOf(0f, 0f, 0f, 0f, 1f, 2f, 3.5f, 5f, 5.5f, 6f)),
        EqPresetSpec("Vocal Boost", 0f, listOf(-2f, -1f, 0f, 2f, 4f, 5f, 4f, 2f, 0f, -1f)),
        EqPresetSpec("Vocal Intimate", 0f, listOf(-1f, 0f, 1f, 2.5f, 3.5f, 4f, 3f, 1.5f, 1f, 0.5f)),
        EqPresetSpec("Bass Reducer", 0f, listOf(-6f, -5f, -3.5f, -1.5f, 0f, 0.5f, 1f, 1f, 0.5f, 0f)),
        EqPresetSpec("Treble Reducer", 0f, listOf(0.5f, 0.5f, 0f, 0f, 0f, -1f, -2.5f, -4f, -5.5f, -6.5f)),

        // Genres
        EqPresetSpec("Pop", -0.5f, listOf(-1f, 1.5f, 3.5f, 4f, 2f, 0f, -1f, 1.5f, 2.5f, 3f)),
        EqPresetSpec("K-Pop Sparkle", -1f, listOf(3.5f, 3f, 1.5f, 0.5f, 1f, 2f, 3.5f, 4.5f, 4f, 4.5f)),
        EqPresetSpec("City Pop 80s", -0.5f, listOf(2f, 3.5f, 2.5f, 1f, 0.5f, 1.5f, 2.5f, 3.5f, 3f, 2f)),
        EqPresetSpec("Hip-Hop & Trap", -2f, listOf(7f, 6f, 3.5f, 1f, -1f, 0.5f, 1.5f, 2.5f, 3.5f, 3f)),
        EqPresetSpec("R&B Velvet", -1f, listOf(5f, 4.5f, 2.5f, 1f, 0f, 1f, 2f, 2.5f, 2f, 1.5f)),
        EqPresetSpec("Rock", -0.5f, listOf(4f, 3f, 2f, 0.5f, -1f, -0.5f, 2f, 3.5f, 4f, 4f)),
        EqPresetSpec("Metal & Punk", -1.5f, listOf(5f, 4f, 1.5f, -1.5f, -3f, -1f, 2.5f, 4.5f, 5f, 4.5f)),
        EqPresetSpec("Indie & Alt", 0f, listOf(1.5f, 2f, 1.5f, 0.5f, 0f, 1.5f, 2.5f, 2f, 1.5f, 1f)),
        EqPresetSpec("Electronic & EDM", -1.5f, listOf(5.5f, 5f, 2.5f, 0f, -1.5f, 1f, 2.5f, 3.5f, 4.5f, 5f)),
        EqPresetSpec("House & Techno", -1.5f, listOf(6f, 5.5f, 3f, 0.5f, -1f, 0.5f, 2f, 3f, 4f, 3.5f)),
        EqPresetSpec("Phonk & Drift", -2f, listOf(7.5f, 6.5f, 3f, -1f, -2f, 1.5f, 3.5f, 4f, 3f, 2f)),
        EqPresetSpec("Synthwave", -1f, listOf(4.5f, 4f, 2f, 0.5f, -0.5f, 1f, 2.5f, 4f, 4.5f, 4f)),
        EqPresetSpec("Drum & Bass", -2f, listOf(7f, 5.5f, 2f, -0.5f, -1f, 0.5f, 2f, 4f, 5f, 4.5f)),
        EqPresetSpec("Acoustic", 0f, listOf(2f, 2.5f, 2f, 1f, 0f, 1f, 2.5f, 3f, 2f, 1.5f)),
        EqPresetSpec("Jazz", 0f, listOf(2.5f, 2f, 1f, 2f, -1.5f, -1.5f, 0f, 1.5f, 2.5f, 3f)),
        EqPresetSpec("Classical", 0f, listOf(3f, 2.5f, 1.5f, 0f, -1f, -1f, 0f, 2f, 3f, 3.5f)),
        EqPresetSpec("Orchestral Score", -0.5f, listOf(4f, 3f, 1.5f, 0.5f, 0f, 0.5f, 1.5f, 2.5f, 3.5f, 4f)),
        EqPresetSpec("Lo-Fi", 0f, listOf(3f, 4f, 2.5f, 1f, 0f, -1f, -3f, -4.5f, -6f, -7f)),
        EqPresetSpec("Reggae & Dub", -1.5f, listOf(6.5f, 5.5f, 3f, 0.5f, -1f, 0f, 1.5f, 2.5f, 1.5f, 1f)),
        EqPresetSpec("Latin & Salsa", -0.5f, listOf(3f, 3.5f, 2f, 0.5f, 0f, 1f, 2.5f, 3.5f, 3f, 2.5f)),

        // Devices, Spaces & Retro
        EqPresetSpec("IEM Balanced", -0.5f, listOf(2.5f, 2f, 0.5f, -0.5f, 0f, 1f, 1.5f, 2f, 1.5f, 1f)),
        EqPresetSpec("Open-Back Headphones", -0.5f, listOf(4f, 3f, 1.5f, 0f, 0f, 0.5f, 1f, 1.5f, 1f, 0.5f)),
        EqPresetSpec("Car Audio", -1f, listOf(4.5f, 3.5f, 1f, -1.5f, -1f, 0.5f, 2f, 3f, 3.5f, 3f)),
        EqPresetSpec("Small Speakers", 1f, listOf(-4f, -2f, 2f, 4f, 3f, 2f, 2.5f, 3f, 2f, 0f)),
        EqPresetSpec("Late Night", 1f, listOf(-2f, -1f, 1f, 2.5f, 3f, 2.5f, 1.5f, 0f, -1.5f, -2.5f)),
        EqPresetSpec("Podcast & Speech", 1f, listOf(-4f, -3f, -1f, 2f, 4f, 4.5f, 3f, 1f, -1f, -2f)),
        EqPresetSpec("Cinema & Live", -1f, listOf(5f, 4f, 2f, 0f, -0.5f, 1f, 2.5f, 3.5f, 4f, 4.5f)),
        EqPresetSpec("Vintage Cassette", 0f, listOf(-2f, 2f, 3.5f, 2f, 1f, 0f, -1.5f, -3.5f, -5.5f, -7.5f))
    )

    val vibePresets: List<VibePresetSpec> = listOf(
        VibePresetSpec("Normal", 1.0f, true, "Off", 0f, "Flat"),
        VibePresetSpec("Slowed + Reverb", 0.82f, false, "Dreamy Cloud", 0.45f, "Late Night"),
        VibePresetSpec("Nightcore", 1.24f, false, "Off", 0f, "K-Pop Sparkle"),
        VibePresetSpec("Sped Up", 1.16f, false, "Off", 0f, "Pop"),
        VibePresetSpec("Lo-Fi Radio", 0.94f, true, "Small Room", 0.22f, "Lo-Fi"),
        VibePresetSpec("Acoustic Warmth", 1.0f, true, "Concert Hall", 0.25f, "Acoustic"),
        VibePresetSpec("Cathedral Choir", 0.92f, true, "Cathedral", 0.52f, "Orchestral Score"),
        VibePresetSpec("Midnight Drive", 0.96f, true, "Small Room", 0.18f, "Synthwave"),
        VibePresetSpec("Club Sub-Bass", 1.04f, true, "Off", 0f, "Sub-Bass Earthquake"),
        VibePresetSpec("Vintage Tape", 0.97f, false, "Small Room", 0.15f, "Vintage Cassette")
    )
}
