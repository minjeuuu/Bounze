package com.example.orng.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Bespoke geometric, weird-neobrutalist, Poweramp, and iOS-inspired vector icon set.
 * Zero emojis, zero generic stock Material icons for core navigation & player chrome.
 */
object RetroMuseIcons {

    // 1. Poweramp-faithful 2x2 quirky tile grid for Library nav tab
    val NavLibraryGrid: ImageVector by lazy {
        ImageVector.Builder("NavLibraryGrid", 24.dp, 24.dp, 24f, 24f).apply {
            // Top-left chunky rounded tile
            path(fill = SolidColor(Color.Black)) {
                moveTo(3f, 3f); lineTo(10.5f, 3f); lineTo(10.5f, 10.5f); lineTo(3f, 10.5f); close()
            }
            // Top-right tilted diamond-cut tile (weird neobrutal accent)
            path(fill = SolidColor(Color.Black)) {
                moveTo(13.5f, 3f); lineTo(21f, 3f); lineTo(21f, 10.5f); lineTo(13.5f, 10.5f); close()
            }
            // Bottom-left circle tile
            path(fill = SolidColor(Color.Black)) {
                moveTo(6.75f, 13.5f)
                curveTo(8.82f, 13.5f, 10.5f, 15.18f, 10.5f, 17.25f)
                curveTo(10.5f, 19.32f, 8.82f, 21f, 6.75f, 21f)
                curveTo(4.68f, 21f, 3f, 19.32f, 3f, 17.25f)
                curveTo(3f, 15.18f, 4.68f, 13.5f, 6.75f, 13.5f)
                close()
            }
            // Bottom-right notched tile
            path(fill = SolidColor(Color.Black)) {
                moveTo(13.5f, 13.5f); lineTo(21f, 13.5f); lineTo(21f, 21f); lineTo(13.5f, 21f); close()
            }
        }.build()
    }

    // 2. Poweramp 3-fader Equalizer icon with thick geometric knobs
    val NavEqualizerBars: ImageVector by lazy {
        ImageVector.Builder("NavEqualizerBars", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.4f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(5.5f, 3.5f); lineTo(5.5f, 20.5f)
                moveTo(12f, 3.5f); lineTo(12f, 20.5f)
                moveTo(18.5f, 3.5f); lineTo(18.5f, 20.5f)
            }
            path(fill = SolidColor(Color.Black)) {
                // Left fader cap (high)
                moveTo(2.5f, 7f); lineTo(8.5f, 7f); lineTo(8.5f, 10.5f); lineTo(2.5f, 10.5f); close()
                // Mid fader cap (low)
                moveTo(9f, 14f); lineTo(15f, 14f); lineTo(15f, 17.5f); lineTo(9f, 17.5f); close()
                // Right fader cap (mid-high)
                moveTo(15.5f, 9f); lineTo(21.5f, 9f); lineTo(21.5f, 12.5f); lineTo(15.5f, 12.5f); close()
            }
        }.build()
    }

    // 3. Chunky geometric magnifier for Search nav tab
    val NavSearchLens: ImageVector by lazy {
        ImageVector.Builder("NavSearchLens", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.5f, 3.5f)
                curveTo(14.37f, 3.5f, 17.5f, 6.63f, 17.5f, 10.5f)
                curveTo(17.5f, 14.37f, 14.37f, 17.5f, 10.5f, 17.5f)
                curveTo(6.63f, 17.5f, 3.5f, 14.37f, 3.5f, 10.5f)
                curveTo(3.5f, 6.63f, 6.63f, 3.5f, 10.5f, 3.5f)
                close()
                moveTo(15.8f, 15.8f); lineTo(20.8f, 20.8f)
            }
        }.build()
    }

    // 4. Staggered neobrutalist 3-bar Menu icon
    val NavMenuBars: ImageVector by lazy {
        ImageVector.Builder("NavMenuBars", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(3.5f, 6f); lineTo(20.5f, 6f)
                moveTo(3.5f, 12f); lineTo(17f, 12f)
                moveTo(3.5f, 18f); lineTo(20.5f, 18f)
            }
        }.build()
    }

    // Apple Music style speech-bubble quote lyrics glyph
    val LyricsQuote: ImageVector by lazy {
        ImageVector.Builder("LyricsQuote", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 5.5f)
                lineTo(20f, 5.5f)
                lineTo(20f, 16.5f)
                lineTo(10f, 16.5f)
                lineTo(5.5f, 20.5f)
                lineTo(5.5f, 16.5f)
                lineTo(4f, 16.5f)
                close()
                moveTo(8f, 9.5f); lineTo(16f, 9.5f)
                moveTo(8f, 13f); lineTo(13.5f, 13f)
            }
        }.build()
    }

    // Lossless dual-sine wave emblem (Apple Music style)
    val LosslessWave: ImageVector by lazy {
        ImageVector.Builder("LosslessWave", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(3f, 12f); lineTo(3f, 12.1f)
                moveTo(6.5f, 8.5f); lineTo(6.5f, 15.5f)
                moveTo(10f, 5f); lineTo(10f, 19f)
                moveTo(14f, 5f); lineTo(14f, 19f)
                moveTo(17.5f, 8.5f); lineTo(17.5f, 15.5f)
                moveTo(21f, 12f); lineTo(21f, 12.1f)
            }
        }.build()
    }

    // Weird 4-point starburst spark
    val SparkStar: ImageVector by lazy {
        ImageVector.Builder("SparkStar", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black), pathFillType = PathFillType.NonZero) {
                moveTo(12f, 2f)
                lineTo(14.8f, 9.2f)
                lineTo(22f, 12f)
                lineTo(14.8f, 14.8f)
                lineTo(12f, 22f)
                lineTo(9.2f, 14.8f)
                lineTo(2f, 12f)
                lineTo(9.2f, 9.2f)
                close()
            }
        }.build()
    }

    // Retro clapperboard for Cartoon Theater
    val CartoonClapper: ImageVector by lazy {
        ImageVector.Builder("CartoonClapper", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.5f, 9.5f); lineTo(20.5f, 9.5f); lineTo(20.5f, 19.5f); lineTo(3.5f, 19.5f); close()
                moveTo(3.5f, 9.5f); lineTo(19.5f, 4.5f); lineTo(18.5f, 9.5f)
                moveTo(8f, 8.1f); lineTo(10.2f, 11.5f)
                moveTo(13.5f, 6.4f); lineTo(15.5f, 11.5f)
            }
        }.build()
    }

    // Retro Gamepad D-Pad icon
    val GamepadDpad: ImageVector by lazy {
        ImageVector.Builder("GamepadDpad", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 8.5f); lineTo(21f, 8.5f); lineTo(21f, 17.5f); lineTo(3f, 17.5f); close()
            }
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2.1f, strokeLineCap = StrokeCap.Round) {
                moveTo(6.5f, 13f); lineTo(10.5f, 13f)
                moveTo(8.5f, 11f); lineTo(8.5f, 15f)
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(15.5f, 12.2f); lineTo(17.5f, 12.2f); lineTo(17.5f, 14.2f); lineTo(15.5f, 14.2f); close()
                moveTo(17.8f, 10.6f); lineTo(19.6f, 10.6f); lineTo(19.6f, 12.4f); lineTo(17.8f, 12.4f); close()
            }
        }.build()
    }

    // AirPlay / Output triangle + rings (Apple Music style)
    val AudioOutputCast: ImageVector by lazy {
        ImageVector.Builder("AudioOutputCast", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(6f, 16f)
                curveTo(3.5f, 13.5f, 3.5f, 9f, 6.5f, 6.5f)
                curveTo(9.5f, 4f, 14.5f, 4f, 17.5f, 6.5f)
                curveTo(20.5f, 9f, 20.5f, 13.5f, 18f, 16f)
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 14f); lineTo(16.5f, 20f); lineTo(7.5f, 20f); close()
            }
        }.build()
    }

    // Vinyl disc icon
    val VinylDisc: ImageVector by lazy {
        ImageVector.Builder("VinylDisc", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.3f
            ) {
                moveTo(12f, 3f)
                curveTo(16.97f, 3f, 21f, 7.03f, 21f, 12f)
                curveTo(21f, 16.97f, 16.97f, 21f, 12f, 21f)
                curveTo(7.03f, 21f, 3f, 16.97f, 3f, 12f)
                curveTo(3f, 7.03f, 7.03f, 3f, 12f, 3f)
                close()
                moveTo(12f, 9f)
                curveTo(13.66f, 9f, 15f, 10.34f, 15f, 12f)
                curveTo(15f, 13.66f, 13.66f, 15f, 12f, 15f)
                curveTo(10.34f, 15f, 9f, 13.66f, 9f, 12f)
                curveTo(9f, 10.34f, 10.34f, 9f, 12f, 9f)
                close()
            }
        }.build()
    }

    // Bold Play Triangle (clean iOS / Poweramp silhouette)
    val PlaySolid: ImageVector by lazy {
        ImageVector.Builder("PlaySolid", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6.5f, 4.2f)
                lineTo(20f, 12f)
                lineTo(6.5f, 19.8f)
                close()
            }
        }.build()
    }

    // Bold Pause twin pills
    val PauseSolid: ImageVector by lazy {
        ImageVector.Builder("PauseSolid", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6f, 4.5f); lineTo(10.2f, 4.5f); lineTo(10.2f, 19.5f); lineTo(6f, 19.5f); close()
                moveTo(13.8f, 4.5f); lineTo(18f, 4.5f); lineTo(18f, 19.5f); lineTo(13.8f, 19.5f); close()
            }
        }.build()
    }

    // Bold Double-Triangle Skip Next (Apple Music + Neobrutal Cream card style)
    val SkipNextTwin: ImageVector by lazy {
        ImageVector.Builder("SkipNextTwin", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(3.5f, 5.5f); lineTo(12.2f, 12f); lineTo(3.5f, 18.5f); close()
                moveTo(12.2f, 5.5f); lineTo(20.8f, 12f); lineTo(12.2f, 18.5f); close()
            }
        }.build()
    }

    // Bold Double-Triangle Skip Prev
    val SkipPrevTwin: ImageVector by lazy {
        ImageVector.Builder("SkipPrevTwin", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(20.5f, 5.5f); lineTo(11.8f, 12f); lineTo(20.5f, 18.5f); close()
                moveTo(11.8f, 5.5f); lineTo(3.2f, 12f); lineTo(11.8f, 18.5f); close()
            }
        }.build()
    }

    // Queue list with play badge
    val QueueStack: ImageVector by lazy {
        ImageVector.Builder("QueueStack", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.4f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(4f, 6.5f); lineTo(20f, 6.5f)
                moveTo(4f, 12f); lineTo(20f, 12f)
                moveTo(4f, 17.5f); lineTo(14f, 17.5f)
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(17f, 14.5f); lineTo(21.5f, 17.5f); lineTo(17f, 20.5f); close()
            }
        }.build()
    }
}
