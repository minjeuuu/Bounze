package com.example.orng.visualizer

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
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
                isPlaying -> 0.024f + telemetry.overallEnergy * 0.022f
                else -> 0.008f
            }
            phase += delta
            if (phase > 10000f) phase = 0f
            delay(20L)
        }
    }

    val c1 = tokens.palette.accent
    val c2 = tokens.palette.accent2
    val c3 = if (tokens.palette.isDark) Color(0xFFFF76B8) else tokens.palette.surface2

    drawWithContent {
        val w = size.width
        val h = size.height
        val minDim = min(w, h)
        val bass = (0.18f + telemetry.bassEnergy * 1.15f).coerceIn(0.15f, 1.4f)
        val mid = (0.15f + telemetry.midEnergy * 1.1f).coerceIn(0.12f, 1.3f)
        val treb = (0.12f + telemetry.trebleEnergy * 1.2f).coerceIn(0.1f, 1.3f)
        val alphaScale = intensity.coerceIn(0.1f, 1f)

        // 1. Floating liquid aurora metaballs reacting to bass & mids
        val p1 = Offset(
            w * 0.28f + cos(phase * 0.65f) * minDim * 0.14f,
            h * 0.24f + sin(phase * 0.52f) * minDim * 0.10f
        )
        val r1 = minDim * (0.48f + bass * 0.18f)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(c1.copy(alpha = 0.26f * alphaScale), c1.copy(alpha = 0.07f * alphaScale), Color.Transparent),
                center = p1,
                radius = r1
            ),
            radius = r1,
            center = p1
        )

        val p2 = Offset(
            w * 0.74f - sin(phase * 0.48f) * minDim * 0.15f,
            h * 0.36f + cos(phase * 0.61f) * minDim * 0.12f
        )
        val r2 = minDim * (0.44f + mid * 0.16f)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(c2.copy(alpha = 0.24f * alphaScale), c3.copy(alpha = 0.08f * alphaScale), Color.Transparent),
                center = p2,
                radius = r2
            ),
            radius = r2,
            center = p2
        )

        // 2. Smooth frosted wave ribbons driven by FFT bins
        val bins = telemetry.fftBins.ifEmpty { List(24) { 0.18f } }
        for (waveIdx in 0 until 2) {
            val baseY = h * (0.30f + waveIdx * 0.28f)
            val path = Path()
            val steps = 18
            var prevX = 0f
            var prevY = baseY + sin(phase + waveIdx) * (14f + bass * 26f)
            path.moveTo(prevX, prevY)
            for (s in 1..steps) {
                val t = s / steps.toFloat()
                val x = t * w
                val bin = bins[(s + waveIdx * 5) % bins.size]
                val amp = 12f + (bin * 44f * bass) + (treb * 10f)
                val y = baseY + sin(t * 2f * PI.toFloat() * (1.2f + waveIdx * 0.4f) + phase + waveIdx) * amp
                val midX = (prevX + x) * 0.5f
                path.cubicTo(midX, prevY, midX, y, x, y)
                prevX = x
                prevY = y
            }
            val ribbonColor = if (waveIdx == 0) c1 else c2
            drawPath(
                path = path,
                color = ribbonColor.copy(alpha = 0.14f * alphaScale),
                style = Stroke(width = 18f, cap = StrokeCap.Round)
            )
            drawPath(
                path = path,
                color = Color.White.copy(alpha = 0.16f * alphaScale),
                style = Stroke(width = 2.5f, cap = StrokeCap.Round)
            )
        }

        drawContent()
    }
}
