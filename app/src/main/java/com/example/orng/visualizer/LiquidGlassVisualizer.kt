package com.example.orng.visualizer

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.orng.audio.AudioTelemetry
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Neo-Brutalist Ambient Backdrop Visualizer Modifier:
 * Renders crisp graphic halftone corner grids, bold ink-outlined floating beat shapes,
 * and vibrant Neo-Brutal wave ribbons behind screens without hurting foreground readability.
 */
fun Modifier.liquidGlassVisualizer(
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    enabled: Boolean = true,
    intensity: Float = 0.72f,
    reducedMotion: Boolean = false
): Modifier = composed {
    if (!enabled) return@composed this
    val tokens = LocalOrngTokens.current
    var phase by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, reducedMotion) {
        while (true) {
            val delta = when {
                reducedMotion -> 0.005f
                isPlaying -> 0.024f + telemetry.overallEnergy * 0.024f
                else -> 0.008f
            }
            phase += delta
            if (phase > 10000f) phase = 0f
            delay(20L)
        }
    }

    val c1 = tokens.palette.accent
    val c2 = tokens.palette.accent2
    val c3 = if (tokens.palette.isDark) Color(0xFFFF4D9E) else Color(0xFFFFD84D)
    val ink = tokens.palette.ink

    drawWithContent {
        val w = size.width
        val h = size.height
        val minDim = min(w, h)
        val bass = (0.18f + telemetry.bassEnergy * 1.15f).coerceIn(0.15f, 1.4f)
        val mid = (0.15f + telemetry.midEnergy * 1.1f).coerceIn(0.12f, 1.3f)
        val treb = (0.12f + telemetry.trebleEnergy * 1.2f).coerceIn(0.1f, 1.3f)
        val alphaScale = intensity.coerceIn(0.1f, 1f)

        // 1. Neo-Brutal Graphic Halftone Dot Stamp Cluster (top-left & bottom-right)
        val step = 22f
        for (r in 0 until 4) {
            for (c in 0 until (4 - r)) {
                val dotR = (3.0f + (3 - r) * 0.8f) * (0.9f + bass * 0.16f)
                drawCircle(c1.copy(alpha = 0.22f * alphaScale), dotR, Offset(18f + c * step, 18f + r * step))
                drawCircle(c2.copy(alpha = 0.22f * alphaScale), dotR, Offset(w - 18f - c * step, h - 18f - r * step))
            }
        }

        // 2. Outlined Neo-Brutal Beat Geometric Stickers floating gently in background
        val p1 = Offset(
            w * 0.22f + cos(phase * 0.65f) * minDim * 0.09f,
            h * 0.24f + sin(phase * 0.52f) * minDim * 0.08f
        )
        val r1 = minDim * (0.11f + bass * 0.05f)
        drawCircle(ink.copy(alpha = 0.16f * alphaScale), r1, Offset(p1.x + 5f, p1.y + 5f))
        drawCircle(c1.copy(alpha = 0.20f * alphaScale), r1, p1)
        drawCircle(ink.copy(alpha = 0.24f * alphaScale), r1, p1, style = Stroke(3f))

        val p2 = Offset(
            w * 0.78f - sin(phase * 0.48f) * minDim * 0.10f,
            h * 0.36f + cos(phase * 0.61f) * minDim * 0.09f
        )
        val sq = minDim * (0.17f + mid * 0.06f)
        val tl2 = Offset(p2.x - sq * 0.5f, p2.y - sq * 0.5f)
        drawRoundRect(ink.copy(alpha = 0.15f * alphaScale), tl2 + Offset(5f, 5f), Size(sq, sq), CornerRadius(12f, 12f))
        drawRoundRect(c3.copy(alpha = 0.18f * alphaScale), tl2, Size(sq, sq), CornerRadius(12f, 12f))
        drawRoundRect(ink.copy(alpha = 0.22f * alphaScale), tl2, Size(sq, sq), CornerRadius(12f, 12f), style = Stroke(3f))

        // 3. Crisp Ink-Bordered Neo-Brutal Wave Ribbons driven by FFT bins
        val bins = telemetry.fftBins.ifEmpty { List(24) { 0.18f } }
        for (waveIdx in 0 until 2) {
            val baseY = h * (0.34f + waveIdx * 0.30f)
            val path = Path()
            val steps = 18
            var prevX = 0f
            var prevY = baseY + sin(phase + waveIdx) * (12f + bass * 24f)
            path.moveTo(prevX, prevY)
            for (s in 1..steps) {
                val t = s / steps.toFloat()
                val x = t * w
                val bin = bins[(s + waveIdx * 5) % bins.size]
                val amp = 10f + (bin * 40f * bass) + (treb * 10f)
                val y = baseY + sin(t * 2f * PI.toFloat() * (1.2f + waveIdx * 0.4f) + phase + waveIdx) * amp
                val midX = (prevX + x) * 0.5f
                path.cubicTo(midX, prevY, midX, y, x, y)
                prevX = x
                prevY = y
            }
            val ribbonColor = if (waveIdx == 0) c1 else c2
            drawPath(
                path = path,
                color = ink.copy(alpha = 0.20f * alphaScale),
                style = Stroke(width = 11f, cap = StrokeCap.Round)
            )
            drawPath(
                path = path,
                color = ribbonColor.copy(alpha = 0.26f * alphaScale),
                style = Stroke(width = 6f, cap = StrokeCap.Round)
            )
        }

        drawContent()
    }
}
