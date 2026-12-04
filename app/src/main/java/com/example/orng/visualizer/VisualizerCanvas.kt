package com.example.orng.visualizer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import com.example.orng.audio.AudioTelemetry
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun VisualizerCanvas(
    config: VisualizerConfig,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    reducedMotion: Boolean,
    bpm: Int,
    trackTitle: String,
    modifier: Modifier = Modifier,
    fpsCap: Int = 60
) {
    val tokens = LocalOrngTokens.current
    val paletteColors = remember(config.paletteId, tokens.palette) {
        VisualizerRegistry.resolvePaletteColors(config.paletteId, tokens.palette)
    }

    var phase by remember { mutableFloatStateOf(0f) }
    var touchPoint by remember { mutableStateOf<Offset?>(null) }

    LaunchedEffect(isPlaying, config.speed, reducedMotion, fpsCap) {
        val frameDelayMs = (1000L / fpsCap.coerceIn(15, 120)).coerceAtLeast(8L)
        val fpsScale = frameDelayMs / 16f
        while (true) {
            val step = (if (reducedMotion) 0.008f else (0.018f + config.speed * 0.045f)) * fpsScale
            phase += if (isPlaying) step else step * 0.25f
            if (phase > 10000f) phase = 0f
            delay(frameDelayMs)
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset -> touchPoint = offset },
                    onDragEnd = { touchPoint = null },
                    onDragCancel = { touchPoint = null },
                    onDrag = { change, _ -> touchPoint = change.position }
                )
            }
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val minDim = min(w, h)

        val energy = computeReactivityEnergy(config.reactivityId, telemetry, phase, bpm) *
            (0.6f + config.reactivityGain * 0.9f)
        val bins = telemetry.fftBins.ifEmpty { List(32) { 0.1f } }

        val motionOffset = computeMotionOffset(config.motionId, phase, energy, minDim, touchPoint, Offset(cx, cy))
        val rotationDeg = computeMotionRotation(config.motionId, phase, energy)
        val zoomScale = computeMotionScale(config.motionId, phase, energy)

        val center = Offset(cx + motionOffset.x, cy + motionOffset.y)
        val itemCount = (10 + (config.density * 26).toInt()).coerceIn(8, 36)

        // Smooth Liquid Glass Aurora Backdrop
        val glowStrength = (0.28f + config.glowSoftness * 0.55f).coerceIn(0.15f, 0.9f)
        val orb1Center = Offset(
            cx + cos(phase * 0.45f) * minDim * 0.18f,
            cy + sin(phase * 0.35f) * minDim * 0.14f
        )
        val orb2Center = Offset(
            cx - cos(phase * 0.38f) * minDim * 0.20f,
            cy - sin(phase * 0.42f) * minDim * 0.16f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    paletteColors[0].copy(alpha = 0.26f * glowStrength),
                    paletteColors[1 % paletteColors.size].copy(alpha = 0.10f * glowStrength),
                    Color.Transparent
                ),
                center = orb1Center,
                radius = minDim * (0.58f + energy * 0.24f)
            ),
            radius = minDim * 0.85f,
            center = orb1Center
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    paletteColors[2 % paletteColors.size].copy(alpha = 0.22f * glowStrength),
                    paletteColors[0].copy(alpha = 0.06f * glowStrength),
                    Color.Transparent
                ),
                center = orb2Center,
                radius = minDim * (0.52f + energy * 0.18f)
            ),
            radius = minDim * 0.78f,
            center = orb2Center
        )

        rotate(degrees = rotationDeg, pivot = center) {
            when (config.geometryId) {
                "floating_bars" -> drawFloatingBars(bins, paletteColors, w, h, energy, itemCount, config)
                "liquid_sine" -> drawLiquidSine(bins, paletteColors, w, h, phase, energy, config)
                "art_halo" -> drawArtHalo(bins, paletteColors, center, minDim * zoomScale, phase, energy, itemCount)
                "particle_constellation" -> drawConstellation(bins, paletteColors, center, minDim * zoomScale, phase, energy, itemCount, touchPoint)
                "kaleidoscope" -> drawKaleidoscope(bins, paletteColors, center, minDim * zoomScale, phase, energy, config.symmetry)
                "ribbon_mesh" -> drawRibbonMesh(bins, paletteColors, w, h, phase, energy)
                "floral_rings" -> drawFloralRings(bins, paletteColors, center, minDim * zoomScale, phase, energy, itemCount)
                "oscilloscope" -> drawOscilloscope(telemetry.waveform, paletteColors, w, h, energy, config.glowSoftness)
                "floating_bubbles" -> drawFloatingBubbles(bins, paletteColors, w, h, phase, energy, itemCount)
                "isometric_cubes" -> drawIsometricCubes(bins, paletteColors, center, minDim * zoomScale, phase, energy, itemCount)
                "starfield_warp" -> drawStarfieldWarp(bins, paletteColors, center, minDim, phase, energy, itemCount)
                "soundwave_topo" -> drawSoundwaveTopo(bins, paletteColors, w, h, phase, energy)
                "origami_polygons" -> drawOrigamiPolygons(bins, paletteColors, center, minDim * zoomScale, phase, energy)
                "reactive_grid" -> drawReactiveGrid(bins, paletteColors, w, h, phase, energy)
                "aura_blobs" -> drawAuraBlobs(bins, paletteColors, center, minDim * zoomScale, phase, energy)
                "cassette_reels" -> drawCassetteVisualizer(bins, paletteColors, center, minDim * zoomScale, phase, energy)
                "spinning_vinyl" -> drawVinylVisualizer(bins, paletteColors, center, minDim * zoomScale, phase, energy)
                "cd_spinner" -> drawCdVisualizer(bins, paletteColors, center, minDim * zoomScale, phase, energy)
                "dot_matrix" -> drawDotMatrix(bins, paletteColors, w, h, energy, itemCount)
                "typo_pulse" -> drawTypoBeatPulse(bins, paletteColors, center, minDim * zoomScale, energy, trackTitle.length)
                "lava_lamp" -> drawLavaLamp(bins, paletteColors, w, h, phase, energy)
                "lantern_rain" -> drawLanternRain(bins, paletteColors, w, h, phase, energy, itemCount)
                else -> drawFloatingBars(bins, paletteColors, w, h, energy, itemCount, config)
            }
        }
    }
}

private fun computeReactivityEnergy(
    mode: String,
    t: AudioTelemetry,
    phase: Float,
    bpm: Int
): Float = when (mode) {
    "bass" -> t.bassEnergy * 1.4f
    "mid_vocal" -> t.midEnergy * 1.4f
    "treble" -> t.trebleEnergy * 1.6f
    "bpm_snap" -> ((sin(phase * (bpm / 60f) * 2f) + 1f) * 0.25f) + t.beatPulse * 0.6f
    "chill_ambient" -> 0.25f + t.overallEnergy * 0.4f
    "onset" -> t.beatPulse
    "dynamics" -> (t.leftVu + t.rightVu) * 0.7f
    else -> (t.bassEnergy * 0.4f + t.midEnergy * 0.35f + t.trebleEnergy * 0.25f) * 1.3f
}.coerceIn(0.08f, 1.5f)

private fun computeMotionOffset(
    motionId: String,
    phase: Float,
    energy: Float,
    minDim: Float,
    touch: Offset?,
    center: Offset
): Offset {
    val mag = minDim * 0.04f * energy
    return when (motionId) {
        "gravity_bounce" -> Offset(0f, -kotlin.math.abs(sin(phase * 2.2f)) * mag * 1.4f)
        "zero_g" -> Offset(sin(phase * 0.7f) * mag, cos(phase * 0.5f) * mag)
        "pendulum_sway" -> Offset(sin(phase * 1.1f) * mag * 1.6f, 0f)
        "magnetic_touch" -> touch?.let { (it - center) * 0.18f } ?: Offset.Zero
        "drift" -> Offset(cos(phase * 0.4f) * mag, sin(phase * 0.6f) * mag)
        "wobble" -> Offset(sin(phase * 3.1f) * mag * 0.6f, cos(phase * 2.7f) * mag * 0.6f)
        else -> Offset.Zero
    }
}

private fun computeMotionRotation(motionId: String, phase: Float, energy: Float): Float = when (motionId) {
    "orbital_spin" -> (phase * 18f) % 360f
    "spiral_vortex" -> (phase * 28f + energy * 16f) % 360f
    "pendulum_sway" -> sin(phase * 1.1f) * 10f
    "wobble" -> sin(phase * 2.4f) * 6f
    else -> 0f
}

private fun computeMotionScale(motionId: String, phase: Float, energy: Float): Float = when (motionId) {
    "breath_pulse" -> 0.92f + sin(phase * 1.4f) * 0.08f + energy * 0.08f
    "spring_elastic" -> 0.88f + energy * 0.22f
    "gentle_zoom" -> 0.95f + sin(phase * 0.5f) * 0.08f
    else -> 1.0f
}

private fun DrawScope.drawFloatingBars(
    bins: List<Float>,
    colors: List<Color>,
    w: Float,
    h: Float,
    energy: Float,
    count: Int,
    config: VisualizerConfig
) {
    val gap = w / (count + 1f)
    val barW = (gap * 0.52f).coerceAtLeast(5f)
    val mirror = config.symmetry > 0.35f
    for (i in 0 until count) {
        val bin = bins[i % bins.size]
        val barH = (h * (0.12f + bin * 0.52f * (0.6f + energy * 0.5f))).coerceIn(10f, h * 0.80f)
        val x = gap * (i + 1) - barW * 0.5f
        val y = if (mirror) (h - barH) * 0.5f else h * 0.84f - barH
        val c = colors[i % colors.size]
        // Soft liquid glass halo + frosted gradient body
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    c.copy(alpha = 0.75f),
                    c.copy(alpha = 0.30f),
                    c.copy(alpha = 0.10f)
                ),
                startY = y,
                endY = y + barH
            ),
            topLeft = Offset(x, y),
            size = Size(barW, barH),
            cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f)
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.42f),
            topLeft = Offset(x + barW * 0.18f, y + 2f),
            size = Size((barW * 0.64f).coerceAtLeast(2f), (barH * 0.22f).coerceAtLeast(3f)),
            cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f)
        )
    }
}

private fun DrawScope.drawLiquidSine(
    bins: List<Float>,
    colors: List<Color>,
    w: Float,
    h: Float,
    phase: Float,
    energy: Float,
    config: VisualizerConfig
) {
    val waves = 3 + (config.density * 3).toInt()
    for (layer in 0 until waves) {
        val path = Path()
        val cy = h * (0.34f + layer * 0.11f)
        val steps = 28
        var prevX = 0f
        var prevY = cy + sin(phase + layer) * (20f + bins[layer % bins.size] * 60f * energy)
        path.moveTo(prevX, prevY)
        for (s in 1..steps) {
            val t = s / steps.toFloat()
            val x = t * w
            val bin = bins[(s + layer * 3) % bins.size]
            val amp = 20f + bin * 88f * energy
            val y = cy + sin(t * 2f * PI.toFloat() * (1.35f + layer * 0.42f) + phase + layer * 0.8f) * amp
            val midX = (prevX + x) * 0.5f
            path.cubicTo(midX, prevY, midX, y, x, y)
            prevX = x
            prevY = y
        }
        val col = colors[layer % colors.size]
        drawPath(
            path = path,
            color = col.copy(alpha = 0.22f),
            style = Stroke(width = 14f + config.glowSoftness * 10f, cap = StrokeCap.Round)
        )
        drawPath(
            path = path,
            brush = Brush.horizontalGradient(
                listOf(col.copy(alpha = 0.65f), colors[(layer + 1) % colors.size].copy(alpha = 0.82f), col.copy(alpha = 0.65f))
            ),
            style = Stroke(width = 5f + config.glowSoftness * 3.5f, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawArtHalo(
    bins: List<Float>,
    colors: List<Color>,
    center: Offset,
    minDim: Float,
    phase: Float,
    energy: Float,
    count: Int
) {
    val baseR = minDim * 0.25f
    drawCircle(
        brush = Brush.sweepGradient(colors + colors.first(), center),
        radius = baseR + energy * 14f,
        center = center,
        style = Stroke(width = 8f),
        alpha = 0.45f
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.22f),
        radius = baseR * 0.86f + energy * 8f,
        center = center,
        style = Stroke(width = 2.5f)
    )
    for (i in 0 until count) {
        val angle = (i.toFloat() / count) * 2f * PI.toFloat() + phase * 0.35f
        val bin = bins[i % bins.size]
        val len = 14f + bin * minDim * 0.20f * energy
        val start = Offset(center.x + cos(angle) * baseR, center.y + sin(angle) * baseR)
        val end = Offset(center.x + cos(angle) * (baseR + len), center.y + sin(angle) * (baseR + len))
        drawLine(colors[i % colors.size].copy(alpha = 0.72f), start, end, strokeWidth = 5.5f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawConstellation(
    bins: List<Float>,
    colors: List<Color>,
    center: Offset,
    minDim: Float,
    phase: Float,
    energy: Float,
    count: Int,
    touch: Offset?
) {
    val pts = List(count) { i ->
        val angle = i * 2.39996f + phase * 0.25f
        val r = minDim * (0.12f + (i / count.toFloat()) * 0.32f + bins[i % bins.size] * 0.08f * energy)
        var p = Offset(center.x + cos(angle) * r, center.y + sin(angle) * r)
        if (touch != null) p = p + (touch - p) * 0.14f
        p
    }
    for (i in pts.indices) {
        val next = pts[(i + 1) % pts.size]
        drawLine(colors[i % colors.size].copy(alpha = 0.35f), pts[i], next, strokeWidth = 2f)
        drawCircle(colors[i % colors.size], radius = 4f + bins[i % bins.size] * 10f, center = pts[i])
    }
}

private fun DrawScope.drawKaleidoscope(
    bins: List<Float>,
    colors: List<Color>,
    center: Offset,
    minDim: Float,
    phase: Float,
    energy: Float,
    symmetry: Float
) {
    val petals = (6 + (symmetry * 6).toInt() * 2).coerceIn(6, 18)
    for (p in 0 until petals) {
        val angle = (p.toFloat() / petals) * 2f * PI.toFloat() + phase * 0.2f
        val r = minDim * (0.18f + bins[p % bins.size] * 0.22f * energy)
        val pos = Offset(center.x + cos(angle) * r, center.y + sin(angle) * r)
        drawCircle(
            color = colors[p % colors.size].copy(alpha = 0.65f),
            radius = 12f + bins[p % bins.size] * 22f,
            center = pos
        )
    }
}

private fun DrawScope.drawRibbonMesh(
    bins: List<Float>,
    colors: List<Color>,
    w: Float,
    h: Float,
    phase: Float,
    energy: Float
) {
    for (row in 0 until 6) {
        val path = Path()
        val yBase = h * (0.22f + row * 0.11f)
        path.moveTo(0f, yBase)
        for (xStep in 0..24) {
            val t = xStep / 24f
            val y = yBase + sin(t * 7f + phase + row * 0.6f) * (15f + bins[(xStep + row) % bins.size] * 60f * energy)
            path.lineTo(t * w, y)
        }
        drawPath(path, colors[row % colors.size].copy(alpha = 0.6f), style = Stroke(4f))
    }
}

private fun DrawScope.drawFloralRings(
    bins: List<Float>,
    colors: List<Color>,
    center: Offset,
    minDim: Float,
    phase: Float,
    energy: Float,
    count: Int
) {
    val petals = (count / 2).coerceIn(6, 16)
    for (ring in 1..3) {
        val baseR = minDim * 0.12f * ring + energy * 14f
        for (i in 0 until petals) {
            val ang = (i.toFloat() / petals) * 2f * PI.toFloat() + phase * 0.15f * ring
            val p = Offset(center.x + cos(ang) * baseR, center.y + sin(ang) * baseR)
            drawCircle(
                color = colors[(i + ring) % colors.size].copy(alpha = 0.55f),
                radius = 10f + bins[(i + ring) % bins.size] * 18f,
                center = p
            )
        }
    }
}

private fun DrawScope.drawOscilloscope(
    waveform: List<Float>,
    colors: List<Color>,
    w: Float,
    h: Float,
    energy: Float,
    glow: Float
) {
    val pts = waveform.ifEmpty { List(32) { 0f } }
    val path = Path()
    var prevX = 0f
    var prevY = h * 0.5f + pts.first() * h * 0.34f * (0.7f + energy * 0.5f)
    path.moveTo(prevX, prevY)
    for (idx in 1 until pts.size) {
        val x = (idx / (pts.size - 1).toFloat()) * w
        val y = h * 0.5f + pts[idx] * h * 0.34f * (0.7f + energy * 0.5f)
        val midX = (prevX + x) * 0.5f
        path.cubicTo(midX, prevY, midX, y, x, y)
        prevX = x
        prevY = y
    }
    drawPath(path, colors[1 % colors.size].copy(alpha = 0.25f + glow * 0.22f), style = Stroke(16f, cap = StrokeCap.Round))
    drawPath(path, colors[0].copy(alpha = 0.85f), style = Stroke(5.5f, cap = StrokeCap.Round))
}

private fun DrawScope.drawFloatingBubbles(
    bins: List<Float>,
    colors: List<Color>,
    w: Float,
    h: Float,
    phase: Float,
    energy: Float,
    count: Int
) {
    for (i in 0 until count) {
        val x = ((i * 73f + phase * 18f) % w)
        val y = h - (((i * 97f + phase * (25f + (i % 4) * 9f)) % h))
        val r = 12f + bins[i % bins.size] * 30f * energy
        val c = colors[i % colors.size]
        val pos = Offset(x, y)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(c.copy(alpha = 0.12f), c.copy(alpha = 0.45f), Color.Transparent),
                center = pos,
                radius = r
            ),
            radius = r,
            center = pos
        )
        drawCircle(Color.White.copy(alpha = 0.45f), radius = r * 0.24f, center = Offset(x - r * 0.3f, y - r * 0.3f))
    }
}

private fun DrawScope.drawIsometricCubes(
    bins: List<Float>,
    colors: List<Color>,
    center: Offset,
    minDim: Float,
    phase: Float,
    energy: Float,
    count: Int
) {
    val cols = 4
    val rows = (count / cols).coerceIn(2, 5)
    val cell = minDim * 0.14f
    for (r in 0 until rows) {
        for (c in 0 until cols) {
            val idx = r * cols + c
            val x = center.x + (c - cols / 2f + 0.5f) * cell
            val y = center.y + (r - rows / 2f + 0.5f) * cell * 0.8f
            val lift = bins[idx % bins.size] * 28f * energy + sin(phase + idx) * 6f
            drawRoundRect(
                color = colors[idx % colors.size].copy(alpha = 0.82f),
                topLeft = Offset(x - cell * 0.35f, y - cell * 0.35f - lift),
                size = Size(cell * 0.7f, cell * 0.7f),
                cornerRadius = CornerRadius(8f, 8f)
            )
        }
    }
}

private fun DrawScope.drawStarfieldWarp(
    bins: List<Float>,
    colors: List<Color>,
    center: Offset,
    minDim: Float,
    phase: Float,
    energy: Float,
    count: Int
) {
    for (i in 0 until count) {
        val angle = i * 1.73f
        val progress = ((phase * 0.35f + i / count.toFloat()) % 1f)
        val r = progress * minDim * 0.55f
        val p1 = Offset(center.x + cos(angle) * r, center.y + sin(angle) * r)
        val p2 = Offset(center.x + cos(angle) * (r + 14f + energy * 18f), center.y + sin(angle) * (r + 14f + energy * 18f))
        drawLine(colors[i % colors.size].copy(alpha = progress), p1, p2, strokeWidth = 3.5f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawSoundwaveTopo(
    bins: List<Float>,
    colors: List<Color>,
    w: Float,
    h: Float,
    phase: Float,
    energy: Float
) {
    for (band in 0 until 7) {
        val path = Path()
        val yOff = h * (0.2f + band * 0.1f)
        path.moveTo(0f, yOff)
        for (i in 0..28) {
            val t = i / 28f
            val peak = bins[(i + band * 2) % bins.size] * 48f * energy
            path.lineTo(t * w, yOff - peak + sin(t * 8f + phase + band) * 8f)
        }
        drawPath(path, colors[band % colors.size], style = Stroke(3f))
    }
}

private fun DrawScope.drawOrigamiPolygons(
    bins: List<Float>,
    colors: List<Color>,
    center: Offset,
    minDim: Float,
    phase: Float,
    energy: Float
) {
    for (poly in 0 until 4) {
        val sides = 5 + poly
        val path = Path()
        val rBase = minDim * (0.14f + poly * 0.08f)
        for (s in 0 until sides) {
            val ang = (s.toFloat() / sides) * 2f * PI.toFloat() + phase * 0.3f * (if (poly % 2 == 0) 1 else -1)
            val r = rBase + bins[(s + poly) % bins.size] * 26f * energy
            val pt = Offset(center.x + cos(ang) * r, center.y + sin(ang) * r)
            if (s == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
        }
        path.close()
        drawPath(path, colors[poly % colors.size].copy(alpha = 0.7f), style = Stroke(4f))
    }
}

private fun DrawScope.drawReactiveGrid(
    bins: List<Float>,
    colors: List<Color>,
    w: Float,
    h: Float,
    phase: Float,
    energy: Float
) {
    val cols = 6
    val rows = 6
    val cw = w / (cols + 1)
    val ch = h / (rows + 1)
    for (r in 1..rows) {
        for (c in 1..cols) {
            val idx = (r * cols + c) % bins.size
            val rad = 5f + bins[idx] * 14f * energy
            drawCircle(
                color = colors[idx % colors.size],
                radius = rad,
                center = Offset(c * cw, r * ch + sin(phase + c) * 4f)
            )
        }
    }
}

private fun DrawScope.drawAuraBlobs(
    bins: List<Float>,
    colors: List<Color>,
    center: Offset,
    minDim: Float,
    phase: Float,
    energy: Float
) {
    for (i in 0 until 4) {
        val ang = phase * 0.52f + i * 1.57f
        val off = Offset(cos(ang) * minDim * 0.16f, sin(ang * 0.8f) * minDim * 0.16f)
        val blobPos = center + off
        val blobR = minDim * (0.28f + bins[i * 4 % bins.size] * 0.16f * energy)
        val c = colors[i % colors.size]
        drawCircle(
            brush = Brush.radialGradient(
                listOf(c.copy(alpha = 0.48f), c.copy(alpha = 0.16f), Color.Transparent),
                center = blobPos,
                radius = blobR
            ),
            radius = blobR,
            center = blobPos
        )
    }
}

private fun DrawScope.drawCassetteVisualizer(
    bins: List<Float>,
    colors: List<Color>,
    center: Offset,
    minDim: Float,
    phase: Float,
    energy: Float
) {
    val boxW = minDim * 0.72f
    val boxH = minDim * 0.44f
    drawRoundRect(
        color = colors[0].copy(alpha = 0.22f),
        topLeft = Offset(center.x - boxW * 0.5f, center.y - boxH * 0.5f),
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(24f, 24f)
    )
    drawRoundRect(
        color = colors[0],
        topLeft = Offset(center.x - boxW * 0.5f, center.y - boxH * 0.5f),
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(24f, 24f),
        style = Stroke(4f)
    )
    listOf(-boxW * 0.24f, boxW * 0.24f).forEachIndexed { idx, dx ->
        val reelCenter = Offset(center.x + dx, center.y)
        val r = minDim * (0.09f + energy * 0.015f)
        drawCircle(colors[1], radius = r, center = reelCenter, style = Stroke(5f))
        for (spoke in 0 until 3) {
            val a = phase * 2.5f + spoke * (2f * PI.toFloat() / 3f) + idx
            drawLine(
                colors[0],
                reelCenter,
                Offset(reelCenter.x + cos(a) * r, reelCenter.y + sin(a) * r),
                strokeWidth = 3f
            )
        }
    }
}

private fun DrawScope.drawVinylVisualizer(
    bins: List<Float>,
    colors: List<Color>,
    center: Offset,
    minDim: Float,
    phase: Float,
    energy: Float
) {
    val outer = minDim * (0.36f + energy * 0.03f)
    drawCircle(colors[0].copy(alpha = 0.85f), radius = outer, center = center)
    for (g in 1..4) {
        drawCircle(Color.White.copy(alpha = 0.16f), radius = outer * (0.45f + g * 0.12f), center = center, style = Stroke(2f))
    }
    drawCircle(colors[1], radius = outer * 0.34f, center = center)
    val a = phase * 3f
    drawCircle(Color.White.copy(alpha = 0.5f), radius = 6f, center = Offset(center.x + cos(a) * outer * 0.2f, center.y + sin(a) * outer * 0.2f))
    drawCircle(Color.White, radius = 8f, center = center)
}

private fun DrawScope.drawCdVisualizer(
    bins: List<Float>,
    colors: List<Color>,
    center: Offset,
    minDim: Float,
    phase: Float,
    energy: Float
) {
    val outer = minDim * (0.36f + energy * 0.03f)
    drawCircle(
        brush = Brush.sweepGradient(colors + colors.first(), center),
        radius = outer,
        center = center
    )
    drawCircle(Color.White.copy(alpha = 0.8f), radius = outer * 0.24f, center = center)
    drawCircle(colors[0], radius = outer * 0.1f, center = center)
    val shimmerA = phase * 2f
    drawLine(
        Color.White.copy(alpha = 0.5f),
        center,
        Offset(center.x + cos(shimmerA) * outer, center.y + sin(shimmerA) * outer),
        strokeWidth = 10f
    )
}

private fun DrawScope.drawDotMatrix(
    bins: List<Float>,
    colors: List<Color>,
    w: Float,
    h: Float,
    energy: Float,
    count: Int
) {
    val cols = 12
    val rows = 8
    val cw = w / (cols + 1)
    val ch = h / (rows + 1)
    for (c in 1..cols) {
        val activeRows = ((bins[c % bins.size] * (0.6f + energy * 0.6f)) * rows).toInt().coerceIn(1, rows)
        for (r in 0 until activeRows) {
            val y = h - (r + 1) * ch
            drawCircle(
                color = colors[(c + r) % colors.size],
                radius = min(cw, ch) * 0.28f,
                center = Offset(c * cw, y)
            )
        }
    }
}

private fun DrawScope.drawTypoBeatPulse(
    bins: List<Float>,
    colors: List<Color>,
    center: Offset,
    minDim: Float,
    energy: Float,
    seedLen: Int
) {
    val rings = (3 + (seedLen % 3)).coerceAtMost(5)
    for (i in 0 until rings) {
        val r = minDim * (0.10f + i * 0.065f) * (1f + energy * 0.18f)
        drawRoundRect(
            color = colors[i % colors.size].copy(alpha = 0.7f),
            topLeft = Offset(center.x - r * 1.4f, center.y - r * 0.6f),
            size = Size(r * 2.8f, r * 1.2f),
            cornerRadius = CornerRadius(24f, 24f),
            style = Stroke(5f)
        )
    }
}

private fun DrawScope.drawLavaLamp(
    bins: List<Float>,
    colors: List<Color>,
    w: Float,
    h: Float,
    phase: Float,
    energy: Float
) {
    for (i in 0 until 5) {
        val x = w * (0.2f + i * 0.15f) + sin(phase * 0.5f + i) * 24f
        val y = h * 0.5f + cos(phase * 0.4f + i * 1.3f) * h * 0.25f
        val r = 34f + bins[i * 3 % bins.size] * 42f * energy
        drawCircle(colors[i % colors.size].copy(alpha = 0.62f), radius = r, center = Offset(x, y))
    }
}

private fun DrawScope.drawLanternRain(
    bins: List<Float>,
    colors: List<Color>,
    w: Float,
    h: Float,
    phase: Float,
    energy: Float,
    count: Int
) {
    val n = (count / 2).coerceIn(6, 14)
    for (i in 0 until n) {
        val x = w * ((i + 0.5f) / n) + sin(phase + i) * 14f
        val y = ((h - (phase * 28f + i * 75f) % h) + h) % h
        val sz = 18f + bins[i % bins.size] * 16f * energy
        drawRoundRect(
            color = colors[i % colors.size].copy(alpha = 0.78f),
            topLeft = Offset(x - sz * 0.45f, y - sz * 0.6f),
            size = Size(sz * 0.9f, sz * 1.2f),
            cornerRadius = CornerRadius(8f, 8f)
        )
    }
}
