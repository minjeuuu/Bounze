package com.example.orng.visualizer

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.OrngThemePalette

data class VisualizerGeometry(val id: String, val name: String, val unlockCost: Int = 0)
data class VisualizerMotion(val id: String, val name: String)
data class VisualizerPalette(val id: String, val name: String, val colors: List<Color>)
data class VisualizerReactivity(val id: String, val name: String)

data class VisualizerConfig(
    val geometryId: String = "floating_bars",
    val motionId: String = "gravity_bounce",
    val paletteId: String = "acid_brutal",
    val reactivityId: String = "full_spectrum",
    val density: Float = 0.72f,
    val glowSoftness: Float = 0.60f,
    val speed: Float = 0.65f,
    val symmetry: Float = 0.50f,
    val blur: Float = 0.25f,
    val colorHarmony: Float = 0.70f,
    val trailLength: Float = 0.45f,
    val reactivityGain: Float = 0.78f
) {
    fun toShareCode(): String {
        val d = (density * 100).toInt()
        val g = (glowSoftness * 100).toInt()
        val s = (speed * 100).toInt()
        val sy = (symmetry * 100).toInt()
        val r = (reactivityGain * 100).toInt()
        return "ORNG-V1|$geometryId|$motionId|$paletteId|$reactivityId|$d|$g|$s|$sy|$r"
    }

    companion object {
        fun fromShareCode(code: String): VisualizerConfig? {
            val parts = code.trim().split("|")
            if (parts.size < 10 || parts[0] != "ORNG-V1") return null
            if (VisualizerRegistry.geometries.none { it.id == parts[1] }) return null
            if (VisualizerRegistry.motions.none { it.id == parts[2] }) return null
            if (VisualizerRegistry.palettes.none { it.id == parts[3] }) return null
            if (VisualizerRegistry.reactivities.none { it.id == parts[4] }) return null
            return VisualizerConfig(
                geometryId = parts[1],
                motionId = parts[2],
                paletteId = parts[3],
                reactivityId = parts[4],
                density = (parts[5].toFloatOrNull() ?: 70f) / 100f,
                glowSoftness = (parts[6].toFloatOrNull() ?: 60f) / 100f,
                speed = (parts[7].toFloatOrNull() ?: 65f) / 100f,
                symmetry = (parts[8].toFloatOrNull() ?: 50f) / 100f,
                reactivityGain = (parts[9].toFloatOrNull() ?: 75f) / 100f
            )
        }
    }
}

object VisualizerRegistry {

    val geometries: List<VisualizerGeometry> = listOf(
        VisualizerGeometry("floating_bars", "Brutal EQ Bars"),
        VisualizerGeometry("brutal_blocks", "Brutal Block Stack"),
        VisualizerGeometry("boombox_woofer", "Boombox Sub-Woofer"),
        VisualizerGeometry("zine_halftone", "Zine Halftone Burst"),
        VisualizerGeometry("comic_shockwave", "Comic Shockwave Rings"),
        VisualizerGeometry("liquid_sine", "Neo-Brutal Wave Ribbons"),
        VisualizerGeometry("art_halo", "Sunburst Spike Halo"),
        VisualizerGeometry("particle_constellation", "Sticker Constellation"),
        VisualizerGeometry("kaleidoscope", "Brutal Kaleidoscope"),
        VisualizerGeometry("ribbon_mesh", "Print Ribbon Mesh"),
        VisualizerGeometry("floral_rings", "Pop Flower Rings"),
        VisualizerGeometry("oscilloscope", "CRT Ink Oscilloscope"),
        VisualizerGeometry("floating_bubbles", "Comic Pop Bubbles"),
        VisualizerGeometry("isometric_cubes", "3D Brutal Cubes"),
        VisualizerGeometry("starfield_warp", "Speedline Hyperwarp"),
        VisualizerGeometry("soundwave_topo", "Zine Topo Ridges"),
        VisualizerGeometry("origami_polygons", "Cutout Polygons"),
        VisualizerGeometry("reactive_grid", "LED Stamp Grid"),
        VisualizerGeometry("aura_blobs", "Neo-Brutal Blobs"),
        VisualizerGeometry("cassette_reels", "Cassette Tape Deck"),
        VisualizerGeometry("spinning_vinyl", "Spinning Vinyl Press"),
        VisualizerGeometry("cd_spinner", "Holo CD Spinner"),
        VisualizerGeometry("dot_matrix", "Arcade Dot Matrix"),
        VisualizerGeometry("typo_pulse", "Poster Frame Pulse"),
        VisualizerGeometry("lava_lamp", "Pop Lava Blobs"),
        VisualizerGeometry("lantern_rain", "Sticker Lantern Rain")
    )

    val motions: List<VisualizerMotion> = listOf(
        VisualizerMotion("gravity_bounce", "Gravity Bounce"),
        VisualizerMotion("zero_g", "Zero-G Float"),
        VisualizerMotion("orbital_spin", "Orbital Spin"),
        VisualizerMotion("mirror_sym", "Mirror Symmetry"),
        VisualizerMotion("fluid_ripple", "Fluid Ripple"),
        VisualizerMotion("spring_elastic", "Spring Elasticity"),
        VisualizerMotion("spiral_vortex", "Spiral Vortex"),
        VisualizerMotion("pendulum_sway", "Pendulum Sway"),
        VisualizerMotion("breath_pulse", "Breath Pulse"),
        VisualizerMotion("magnetic_touch", "Magnetic Touch"),
        VisualizerMotion("drift", "Drift"),
        VisualizerMotion("wobble", "Wobble"),
        VisualizerMotion("shatter_reform", "Shatter & Reform"),
        VisualizerMotion("wave_prop", "Wave Propagation"),
        VisualizerMotion("gentle_zoom", "Gentle Zoom")
    )

    val palettes: List<VisualizerPalette> = listOf(
        VisualizerPalette("acid_brutal", "Acid Brutal Lime", listOf(Color(0xFFCCFF00), Color(0xFFFF4D9E), Color(0xFF7CD4FF), Color(0xFFFFD84D))),
        VisualizerPalette("zine_cyber", "Zine Pop Cyber", listOf(Color(0xFFFF3B5C), Color(0xFFCCFF00), Color(0xFF00E5FF), Color(0xFFFFB800))),
        VisualizerPalette("tokyo_print", "Tokyo Risograph", listOf(Color(0xFFFF5C8A), Color(0xFF4CE8B8), Color(0xFFFFE64D), Color(0xFF9C7BFF))),
        VisualizerPalette("arcade_voltage", "Arcade Voltage", listOf(Color(0xFF00FF87), Color(0xFFFF00A8), Color(0xFF00D4FF), Color(0xFFFFF000))),
        VisualizerPalette("brutal_cherry", "Brutal Cherry", listOf(Color(0xFFFF2E63), Color(0xFFFFD84D), Color(0xFF08D9D6), Color(0xFFFF9DE2))),
        VisualizerPalette("obsidian_lime", "Obsidian Lime", listOf(Color(0xFFCCFF00), Color(0xFFFFFFFF), Color(0xFF8CFF9B), Color(0xFFFF6B35))),
        VisualizerPalette("lavender_dream", "Lavender Dream", listOf(Color(0xFF8C72CB), Color(0xFFD0B8F6), Color(0xFFF3B8DF), Color(0xFFB5CAF7))),
        VisualizerPalette("matcha_garden", "Matcha Garden", listOf(Color(0xFF6D9E72), Color(0xFFBBD9B9), Color(0xFFE7F0E3), Color(0xFF8CC5A9))),
        VisualizerPalette("sakura_mist", "Sakura Mist", listOf(Color(0xFFD47696), Color(0xFFF4BACD), Color(0xFFFFD9E6), Color(0xFFC295D8))),
        VisualizerPalette("cotton_candy", "Cotton Candy Sky", listOf(Color(0xFF6DA6E6), Color(0xFFF1A9CD), Color(0xFFBBE1FA), Color(0xFFDDC8F7))),
        VisualizerPalette("buttercream", "Buttercream Sun", listOf(Color(0xFFC59B43), Color(0xFFEDD699), Color(0xFFFFEBC2), Color(0xFFE8A472))),
        VisualizerPalette("blueberry_ice", "Blueberry Ice", listOf(Color(0xFF5F83D4), Color(0xFFB5CAF7), Color(0xFF8BE0E6), Color(0xFF9C93E8))),
        VisualizerPalette("mint_soda", "Mint Soda", listOf(Color(0xFF4CA893), Color(0xFFA7DFD2), Color(0xFFCCF5EC), Color(0xFF7BC4E8))),
        VisualizerPalette("periwinkle_haze", "Periwinkle Haze", listOf(Color(0xFF727BD8), Color(0xFFC0C5F8), Color(0xFFE0C8FA), Color(0xFF8DAEF2))),
        VisualizerPalette("rose_quartz", "Rose Quartz", listOf(Color(0xFFC47989), Color(0xFFE8BBC5), Color(0xFFF6D6DC), Color(0xFFD8A0BE))),
        VisualizerPalette("pastel_peach", "Pastel Peach", listOf(Color(0xFFE4845C), Color(0xFFF7C0A8), Color(0xFFFFDEC9), Color(0xFFEAA5B5))),
        VisualizerPalette("warm_tangerine", "Warm Tangerine", listOf(Color(0xFFE87338), Color(0xFFFBB38E), Color(0xFFFFD8A8), Color(0xFFF098B5))),
        VisualizerPalette("lilac_dusk", "Lilac Dusk", listOf(Color(0xFF9B6EC6), Color(0xFFD6B9F0), Color(0xFF8E9EEB), Color(0xFFF0B4D8))),
        VisualizerPalette("mono_gallery", "Monochrome Ink", listOf(Color(0xFF1F1F1F), Color(0xFF5E5E5E), Color(0xFF9A9A9A), Color(0xFFD4D4D4))),
        VisualizerPalette("album_art", "Album Art Reactive", listOf(Color(0xFFCCFF00), Color(0xFFFF4D9E), Color(0xFF7CD4FF), Color(0xFFFFD84D)))
    )

    val reactivities: List<VisualizerReactivity> = listOf(
        VisualizerReactivity("bass", "Bass"),
        VisualizerReactivity("mid_vocal", "Mid / Vocal"),
        VisualizerReactivity("treble", "Treble Sparkle"),
        VisualizerReactivity("full_spectrum", "Full Spectrum"),
        VisualizerReactivity("bpm_snap", "BPM Beat-Snap"),
        VisualizerReactivity("chill_ambient", "Chill Ambient"),
        VisualizerReactivity("onset", "Onset-Triggered"),
        VisualizerReactivity("dynamics", "Dynamics-Driven")
    )

    val totalCombinations: Int
        get() = geometries.size * motions.size * palettes.size * reactivities.size

    fun resolvePaletteColors(paletteId: String, activeTheme: OrngThemePalette): List<Color> {
        if (paletteId == "album_art") {
            return listOf(
                activeTheme.accent,
                activeTheme.accent2,
                activeTheme.accent.copy(alpha = 0.75f),
                activeTheme.ink.copy(alpha = 0.55f)
            )
        }
        return palettes.firstOrNull { it.id == paletteId }?.colors ?: palettes.first().colors
    }
}
