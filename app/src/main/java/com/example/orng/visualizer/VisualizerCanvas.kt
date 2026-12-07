package com.example.orng.visualizer

import androidx.compose.foundation.Canvas
import com.example.orng.ui.NeoBrutalReactiveArtOverlay
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.orng.audio.AudioTelemetry
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private val BrutalInk = Color(0xFF111111)
private val BrutalCream = Color(0xFFFFFDF7)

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
    val smoothedBins = remember { mutableStateListOf<Float>().apply { repeat(36) { add(0.10f) } } }
    val peakCaps = remember { mutableStateListOf<Float>().apply { repeat(36) { add(0.14f) } } }
    var shockwave by remember { mutableFloatStateOf(0f) }

    val latestTelemetry by rememberUpdatedState(telemetry)
    val latestPlaying by rememberUpdatedState(isPlaying)
    val latestConfig by rememberUpdatedState(config)

    LaunchedEffect(reducedMotion, fpsCap) {
        val frameDelayMs = (1000L / fpsCap.coerceIn(15, 120)).coerceAtLeast(8L)
        val fpsScale = frameDelayMs / 16f
        while (true) {
            val t = latestTelemetry
            val playing = latestPlaying
            val cfg = latestConfig
            val step = (if (reducedMotion) 0.008f else (0.020f + cfg.speed * 0.048f)) * fpsScale
            phase += if (playing) step else step * 0.22f
            if (phase > 10000f) phase = 0f

            val rawBins = t.fftBins.ifEmpty { List(32) { 0.10f } }
            val beat = if (playing) t.beatPulse.coerceIn(0f, 1f) else 0f
            shockwave = if (beat > 0.56f) {
                0.12f
            } else if (shockwave > 0f) {
                (shockwave + 0.048f * fpsScale).let { if (it >= 1f) 0f else it }
            } else {
                0f
            }

            for (i in 0 until smoothedBins.size) {
                val raw = if (playing) rawBins[i % rawBins.size].coerceIn(0.05f, 1f) else 0.08f
                val target = (raw * (0.72f + cfg.reactivityGain * 0.55f)).coerceIn(0.06f, 1f)
                val cur = smoothedBins[i]
                val alpha = if (target > cur) 0.62f else 0.20f
                val next = cur + (target - cur) * alpha
                smoothedBins[i] = next
                val curPeak = peakCaps[i]
                peakCaps[i] = if (next >= curPeak) next else (curPeak - 0.012f * fpsScale).coerceAtLeast(next)
            }

            delay(frameDelayMs)
        }
    }

    val isDarkStage = tokens.palette.isDark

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
            (0.65f + config.reactivityGain * 0.90f)
        val bins = smoothedBins.toList()
        val peaks = peakCaps.toList()

        val motionOffset = computeMotionOffset(config.motionId, phase, energy, minDim, touchPoint, Offset(cx, cy))
        val rotationDeg = computeMotionRotation(config.motionId, phase, energy)
        val zoomScale = computeMotionScale(config.motionId, phase, energy)

        val center = Offset(cx + motionOffset.x, cy + motionOffset.y)
        val itemCount = (10 + (config.density * 24).toInt()).coerceIn(8, 34)

        // 1. Neo-Brutalism Print-Zine Graphic Backdrop (Drafting Grid + Corner Halftone + Registration Crosshairs)
        drawNeoBrutalBackdrop(
            colors = paletteColors,
            w = w,
            h = h,
            phase = phase,
            energy = energy,
            shockwave = shockwave,
            glowStrength = config.glowSoftness,
            isDarkStage = isDarkStage
        )

        // 2. Active Neo-Brutalist Geometry Renderer (All 26 Styles!)
        rotate(degrees = rotationDeg, pivot = center) {
            when (config.geometryId) {
                "floating_bars" -> drawBrutalBars(bins, peaks, paletteColors, w, h, energy, itemCount, config)
                "brutal_blocks" -> drawBrutalBlockStack(bins, peaks, paletteColors, w, h, energy, itemCount, phase)
                "boombox_woofer" -> drawBoomboxWoofer(bins, paletteColors, center, minDim * zoomScale, phase, energy, shockwave)
                "zine_halftone" -> drawZineHalftoneBurst(bins, paletteColors, center, minDim * zoomScale, phase, energy, itemCount)
                "comic_shockwave" -> drawComicShockwaves(bins, paletteColors, center, minDim * zoomScale, phase, energy, shockwave)
                "liquid_sine" -> drawBrutalWaveRibbons(bins, paletteColors, w, h, phase, energy, config)
                "art_halo" -> drawSunburstSpikeHalo(bins, paletteColors, center, minDim * zoomScale, phase, energy, itemCount)
                "particle_constellation" -> drawStickerConstellation(bins, paletteColors, center, minDim * zoomScale, phase, energy, itemCount, touchPoint)
                "kaleidoscope" -> drawBrutalKaleidoscope(bins, paletteColors, center, minDim * zoomScale, phase, energy, config.symmetry)
                "ribbon_mesh" -> drawPrintRibbonMesh(bins, paletteColors, w, h, phase, energy)
                "floral_rings" -> drawPopFlowerRings(bins, paletteColors, center, minDim * zoomScale, phase, energy, itemCount)
                "oscilloscope" -> drawCrtInkOscilloscope(telemetry.waveform, paletteColors, w, h, energy, config.glowSoftness)
                "floating_bubbles" -> drawComicPopBubbles(bins, paletteColors, w, h, phase, energy, itemCount)
                "isometric_cubes" -> drawBrutal3DCubes(bins, paletteColors, center, minDim * zoomScale, phase, energy, itemCount)
                "starfield_warp" -> drawSpeedlineHyperwarp(bins, paletteColors, center, minDim, phase, energy, itemCount)
                "soundwave_topo" -> drawZineTopoRidges(bins, paletteColors, w, h, phase, energy)
                "origami_polygons" -> drawCutoutPolygons(bins, paletteColors, center, minDim * zoomScale, phase, energy)
                "reactive_grid" -> drawLedStampGrid(bins, paletteColors, w, h, phase, energy)
                "aura_blobs" -> drawNeoBrutalBlobs(bins, paletteColors, center, minDim * zoomScale, phase, energy)
                "cassette_reels" -> drawBrutalCassetteDeck(bins, paletteColors, center, minDim * zoomScale, phase, energy)
                "spinning_vinyl" -> drawBrutalVinylPress(bins, paletteColors, center, minDim * zoomScale, phase, energy)
                "cd_spinner" -> drawHoloCdSpinner(bins, paletteColors, center, minDim * zoomScale, phase, energy)
                "dot_matrix" -> drawArcadeDotMatrix(bins, peaks, paletteColors, w, h, energy, itemCount)
                "typo_pulse" -> drawPosterFramePulse(bins, paletteColors, center, minDim * zoomScale, energy, trackTitle.length)
                "lava_lamp" -> drawPopLavaBlobs(bins, paletteColors, w, h, phase, energy)
                "lantern_rain" -> drawStickerLanternRain(bins, paletteColors, w, h, phase, energy, itemCount)
                else -> drawBrutalBars(bins, peaks, paletteColors, w, h, energy, itemCount, config)
            }
        }
    }
}

private fun DrawScope.drawNeoBrutalBackdrop(
    colors: List<Color>,
    w: Float,
    h: Float,
    phase: Float,
    energy: Float,
    shockwave: Float,
    glowStrength: Float,
    isDarkStage: Boolean
) {
    val gridInk = if (isDarkStage) Color.White.copy(alpha = 0.08f) else BrutalInk.copy(alpha = 0.08f)
    val gridStep = 28.dp.toPx().coerceAtLeast(24f)
    var x = 0f
    while (x <= w) {
        drawLine(gridInk, Offset(x, 0f), Offset(x, h), strokeWidth = 1.2f)
        x += gridStep
    }
    var y = 0f
    while (y <= h) {
        drawLine(gridInk, Offset(0f, y), Offset(w, y), strokeWidth = 1.2f)
        y += gridStep
    }

    // Hard graphic corner halftone dot clusters (top-left & bottom-right)
    val dotColA = colors[0].copy(alpha = (0.16f + glowStrength * 0.16f).coerceIn(0.10f, 0.35f))
    val dotColB = colors[1 % colors.size].copy(alpha = (0.15f + glowStrength * 0.16f).coerceIn(0.10f, 0.35f))
    val step = 18.dp.toPx()
    for (r in 0 until 5) {
        for (c in 0 until (5 - r)) {
            val dotR = (2.6f + (4 - r) * 0.9f) * (1f + energy * 0.18f)
            drawCircle(dotColA, radius = dotR, center = Offset(18f + c * step, 18f + r * step))
            drawCircle(dotColB, radius = dotR, center = Offset(w - 18f - c * step, h - 18f - r * step))
        }
    }

    // Subtle graphic sunburst wedges pulsing behind geometry
    if (glowStrength > 0.12f) {
        val cx = w * 0.5f
        val cy = h * 0.5f
        val maxR = min(w, h) * (0.48f + energy * 0.14f)
        val wedgeAlpha = (0.06f + glowStrength * 0.08f).coerceAtMost(0.16f)
        for (i in 0 until 12) {
            val a1 = phase * 0.18f + (i * 2f * PI.toFloat() / 12f)
            val a2 = a1 + (PI.toFloat() / 18f)
            val p = Path().apply {
                moveTo(cx, cy)
                lineTo(cx + cos(a1) * maxR, cy + sin(a1) * maxR)
                lineTo(cx + cos(a2) * maxR, cy + sin(a2) * maxR)
                close()
            }
            drawPath(p, colors[i % colors.size].copy(alpha = wedgeAlpha))
        }
    }

    // Beat-triggered hard comic shockwave ring
    if (shockwave > 0f) {
        val r = min(w, h) * (0.16f + shockwave * 0.44f)
        val a = (1f - shockwave).coerceIn(0f, 0.72f)
        drawCircle(
            color = colors[0].copy(alpha = a),
            radius = r,
            center = Offset(w * 0.5f, h * 0.5f),
            style = Stroke(width = 4.5f)
        )
    }

    // Graphic print registration marks in all 4 corners
    val markCol = if (isDarkStage) Color.White.copy(alpha = 0.25f) else BrutalInk.copy(alpha = 0.26f)
    val m = 16f
    val len = 14f
    listOf(
        Offset(m, m) to Offset(1f, 1f),
        Offset(w - m, m) to Offset(-1f, 1f),
        Offset(m, h - m) to Offset(1f, -1f),
        Offset(w - m, h - m) to Offset(-1f, -1f)
    ).forEach { (pt, dir) ->
        drawLine(markCol, pt, Offset(pt.x + dir.x * len, pt.y), strokeWidth = 2.4f)
        drawLine(markCol, pt, Offset(pt.x, pt.y + dir.y * len), strokeWidth = 2.4f)
    }
}

private fun computeReactivityEnergy(
    mode: String,
    t: AudioTelemetry,
    phase: Float,
    bpm: Int
): Float = when (mode) {
    "bass" -> t.bassEnergy * 1.45f
    "mid_vocal" -> t.midEnergy * 1.45f
    "treble" -> t.trebleEnergy * 1.65f
    "bpm_snap" -> ((sin(phase * (bpm / 60f) * 2f) + 1f) * 0.25f) + t.beatPulse * 0.65f
    "chill_ambient" -> 0.28f + t.overallEnergy * 0.42f
    "onset" -> t.beatPulse * 1.25f
    "dynamics" -> (t.leftVu + t.rightVu) * 0.72f
    else -> (t.bassEnergy * 0.42f + t.midEnergy * 0.34f + t.trebleEnergy * 0.24f) * 1.35f
}.coerceIn(0.10f, 1.55f)

private fun computeMotionOffset(
    motionId: String,
    phase: Float,
    energy: Float,
    minDim: Float,
    touch: Offset?,
    center: Offset
): Offset {
    val mag = minDim * 0.042f * energy
    return when (motionId) {
        "gravity_bounce" -> Offset(0f, -abs(sin(phase * 2.2f)) * mag * 1.4f)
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

// 1. BRUTAL EQ BARS — Thick ink outlines, hard offset drop shadows, comic gloss stripes & gravity peak caps
private fun DrawScope.drawBrutalBars(
    bins: List<Float>,
    peaks: List<Float>,
    colors: List<Color>,
    w: Float,
    h: Float,
    energy: Float,
    count: Int,
    config: VisualizerConfig
) {
    val padX = w * 0.07f
    val availW = w - padX * 2f
    val step = availW / count
    val barW = (step * 0.70f).coerceAtLeast(7f)
    val mirror = config.symmetry > 0.35f
    val baseY = h * 0.84f
    val maxH = h * 0.66f

    // Ground ink baseline
    if (!mirror) {
        drawLine(BrutalInk, Offset(padX - 6f, baseY + 5f), Offset(w - padX + 6f, baseY + 5f), strokeWidth = 5f, cap = StrokeCap.Round)
    } else {
        drawLine(BrutalInk, Offset(padX - 6f, h * 0.5f), Offset(w - padX + 6f, h * 0.5f), strokeWidth = 4f)
    }

    val maxBarH = (h * 0.76f).coerceAtLeast(1f)
    val minBarH = minOf(14f, maxBarH)
    val maxPeakH = (h * 0.78f).coerceAtLeast(1f)
    val minPeakH = minOf(14f, maxPeakH)
    for (i in 0 until count) {
        val bin = bins[i % bins.size]
        val peak = peaks[i % peaks.size]
        val barH = (maxH * (0.12f + bin * 0.88f * (0.65f + energy * 0.42f))).coerceIn(minBarH, maxBarH)
        val x = padX + i * step + (step - barW) * 0.5f
        val y = if (mirror) (h - barH) * 0.5f else baseY - barH
        val c = colors[i % colors.size]
        val rad = CornerRadius(6f, 6f)

        // Hard Neo-Brutal offset drop shadow
        drawRoundRect(BrutalInk, Offset(x + 4.5f, y + 4.5f), Size(barW, barH), rad)
        // Vibrant flat color body
        drawRoundRect(c, Offset(x, y), Size(barW, barH), rad)
        // Comic specular gloss pill on left edge
        if (barW >= 10f && barH >= 20f) {
            drawRoundRect(
                color = BrutalCream.copy(alpha = 0.72f),
                topLeft = Offset(x + 3.5f, y + 4f),
                size = Size((barW * 0.24f).coerceAtLeast(2.5f), (barH * 0.28f).coerceAtLeast(6f)),
                cornerRadius = CornerRadius(3f, 3f)
            )
        }
        // Bold Neo-Brutal ink outline
        drawRoundRect(BrutalInk, Offset(x, y), Size(barW, barH), rad, style = Stroke(width = 2.8f))

        // Floating gravity peak-hold cap
        val peakH = (maxH * (0.12f + peak * 0.88f * (0.65f + energy * 0.42f))).coerceIn(minPeakH, maxPeakH)
        val peakY = if (mirror) ((h - peakH) * 0.5f - 9f).coerceAtLeast(10f) else (baseY - peakH - 9f).coerceAtLeast(10f)
        drawRoundRect(BrutalInk, Offset(x + 2.5f, peakY + 2.5f), Size(barW, 6f), CornerRadius(3f, 3f))
        drawRoundRect(BrutalCream, Offset(x, peakY), Size(barW, 6f), CornerRadius(3f, 3f))
        drawRoundRect(BrutalInk, Offset(x, peakY), Size(barW, 6f), CornerRadius(3f, 3f), style = Stroke(2f))
    }
}

// 2. NEW: BRUTAL BLOCK STACK — Stacked Neo-Brutal Lego bricks with thick borders & peak red caps
private fun DrawScope.drawBrutalBlockStack(
    bins: List<Float>,
    peaks: List<Float>,
    colors: List<Color>,
    w: Float,
    h: Float,
    energy: Float,
    count: Int,
    phase: Float
) {
    val cols = (count / 2).coerceIn(8, 16)
    val rows = 10
    val padX = w * 0.08f
    val padY = h * 0.12f
    val colW = (w - padX * 2f) / cols
    val rowH = (h - padY * 2f) / rows
    val gap = 6f

    for (c in 0 until cols) {
        val amp = (bins[c % bins.size] * (0.75f + energy * 0.48f)).coerceIn(0.08f, 1f)
        val lit = (amp * rows).toInt().coerceIn(1, rows)
        val peakRow = ((peaks[c % peaks.size] * (0.75f + energy * 0.48f)).coerceIn(0.08f, 1f) * rows).toInt().coerceIn(0, rows - 1)
        val bw = (colW - gap).coerceAtLeast(8f)
        val bh = (rowH - gap).coerceAtLeast(6f)
        val x = padX + c * colW + gap * 0.5f

        for (r in 0 until lit) {
            val y = h - padY - (r + 1) * rowH + gap * 0.5f
            val col = colors[(c + r / 2) % colors.size]
            val cr = CornerRadius(5f, 5f)
            drawRoundRect(BrutalInk, Offset(x + 3.5f, y + 3.5f), Size(bw, bh), cr)
            drawRoundRect(col, Offset(x, y), Size(bw, bh), cr)
            drawRoundRect(BrutalInk, Offset(x, y), Size(bw, bh), cr, style = Stroke(2.4f))
        }
        // Hot-pink / red floating peak block
        val py = h - padY - (peakRow + 1) * rowH + gap * 0.5f
        val pColor = if (sin(phase * 4f + c) > 0f) Color(0xFFFF3B5C) else BrutalCream
        drawRoundRect(BrutalInk, Offset(x + 3f, py + 3f), Size(bw, bh * 0.65f), CornerRadius(4f, 4f))
        drawRoundRect(pColor, Offset(x, py), Size(bw, bh * 0.65f), CornerRadius(4f, 4f))
        drawRoundRect(BrutalInk, Offset(x, py), Size(bw, bh * 0.65f), CornerRadius(4f, 4f), style = Stroke(2.2f))
    }
}

// 3. NEW: BOOMBOX SUB-WOOFER — Twin heavy-ink speakers pumping on every bass hit with comic sound lines
private fun DrawScope.drawBoomboxWoofer(
    bins: List<Float>,
    colors: List<Color>,
    center: Offset,
    minDim: Float,
    phase: Float,
    energy: Float,
    shockwave: Float
) {
    val bass = bins.take(4).average().toFloat()
    val pump = 1f + bass * 0.16f * energy
    val outerR = minDim * 0.34f * pump

    // Outer graphic shockwaves
    for (ring in 1..3) {
        val rr = outerR + ring * 18f + shockwave * 34f
        drawCircle(
            color = colors[ring % colors.size].copy(alpha = (0.75f - ring * 0.18f).coerceAtLeast(0.2f)),
            radius = rr,
            center = center,
            style = Stroke(width = 3.5f)
        )
    }

    // Speaker cabinet octagon/circle with heavy hard drop shadow
    drawCircle(BrutalInk, outerR, Offset(center.x + 8f, center.y + 8f))
    drawCircle(colors[0], outerR, center)
    drawCircle(BrutalInk, outerR, center, style = Stroke(width = 5f))

    // 8 mounting bolts around rim
    for (b in 0 until 8) {
        val ang = (b * 2f * PI.toFloat() / 8f) + PI.toFloat() / 8f
        val bp = Offset(center.x + cos(ang) * outerR * 0.87f, center.y + sin(ang) * outerR * 0.87f)
        drawCircle(BrutalCream, 5.5f, bp)
        drawCircle(BrutalInk, 5.5f, bp, style = Stroke(2.2f))
    }

    // Ribbed woofer cone rings
    val coneR = outerR * 0.72f
    drawCircle(Color(0xFF1F2230), coneR, center)
    drawCircle(BrutalInk, coneR, center, style = Stroke(4f))
    for (rib in 1..3) {
        drawCircle(colors[rib % colors.size], coneR * (0.85f - rib * 0.15f), center, style = Stroke(3f))
    }

    // Center dust cap pumping harder + comic glint
    val capR = coneR * (0.36f + bass * 0.10f)
    drawCircle(BrutalInk, capR, Offset(center.x + 4f, center.y + 4f))
    drawCircle(colors[1 % colors.size], capR, center)
    drawCircle(BrutalInk, capR, center, style = Stroke(4f))
    drawCircle(BrutalCream, capR * 0.24f, Offset(center.x - capR * 0.30f, center.y - capR * 0.30f))

    // Radial FFT tick spikes around speaker
    for (i in 0 until 24) {
        val ang = (i / 24f) * 2f * PI.toFloat() + phase * 0.3f
        val ext = 10f + bins[i % bins.size] * minDim * 0.14f * energy
        val p1 = Offset(center.x + cos(ang) * (outerR + 8f), center.y + sin(ang) * (outerR + 8f))
        val p2 = Offset(center.x + cos(ang) * (outerR + 8f + ext), center.y + sin(ang) * (outerR + 8f + ext))
        drawLine(BrutalInk, p1, p2, strokeWidth = 8.5f, cap = StrokeCap.Round)
        drawLine(colors[i % colors.size], p1, p2, strokeWidth = 4.5f, cap = StrokeCap.Round)
    }
}

// 4. NEW: ZINE HALFTONE BURST — Pop-art concentric halftone dots with thick ink outlines
private fun DrawScope.drawZineHalftoneBurst(
    bins: List<Float>,
    colors: List<Color>,
    center: Offset,
    minDim: Float,
    phase: Float,
    energy: Float,
    count: Int
) {
    val rings = 5
    val perRing = (count / 2).coerceIn(10, 18)
    for (ring in rings downTo 1) {
        val ringR = minDim * (0.09f * ring) * (0.94f + energy * 0.16f)
        val rot = phase * (if (ring % 2 == 0) 0.35f else -0.25f)
        for (i in 0 until perRing) {
            val ang = (i.toFloat() / perRing) * 2f * PI.toFloat() + rot
            val bin = bins[(i + ring * 3) % bins.size]
            val dotR = (5f + bin * 14f * energy + (rings - ring) * 1.4f).coerceIn(5f, 24f)
            val pos = Offset(center.x + cos(ang) * ringR, center.y + sin(ang) * ringR)
            drawCircle(BrutalInk, dotR, Offset(pos.x + 3f, pos.y + 3f))
            drawCircle(colors[(ring + i) % colors.size], dotR, pos)
            drawCircle(BrutalInk, dotR, pos, style = Stroke(2.2f))
        }
    }
    val coreR = minDim * (0.07f + energy * 0.03f)
    drawCircle(BrutalInk, coreR, Offset(center.x + 4f, center.y + 4f))
    drawCircle(BrutalCream, coreR, center)
    drawCircle(BrutalInk, coreR, center, style = Stroke(3.5f))
}

// 5. NEW: COMIC SHOCKWAVE RINGS — Jagged comic starburst polygons pulsing out from center
private fun DrawScope.drawComicShockwaves(
    bins: List<Float>,
    colors: List<Color>,
    center: Offset,
    minDim: Float,
    phase: Float,
    energy: Float,
    shockwave: Float
) {
    val spikes = 16
    for (layer in 3 downTo 0) {
        val path = Path()
        val shadowPath = Path()
        val baseR = minDim * (0.14f + layer * 0.085f + shockwave * 0.05f)
        val rot = phase * (if (layer % 2 == 0) 0.32f else -0.24f)
        for (i in 0 until spikes * 2) {
            val ang = (i.toFloat() / (spikes * 2)) * 2f * PI.toFloat() + rot
            val isTip = i % 2 == 0
            val bin = bins[(i + layer * 4) % bins.size]
            val r = if (isTip) baseR + (18f + bin * 48f * energy) else baseR * 0.72f
            val px = center.x + cos(ang) * r
            val py = center.y + sin(ang) * r
            if (i == 0) {
                path.moveTo(px, py)
                shadowPath.moveTo(px + 5f, py + 5f)
            } else {
                path.lineTo(px, py)
                shadowPath.lineTo(px + 5f, py + 5f)
            }
        }
        path.close()
        shadowPath.close()
        drawPath(shadowPath, BrutalInk)
        drawPath(path, colors[layer % colors.size])
        drawPath(path, BrutalInk, style = Stroke(width = 3.5f, join = StrokeJoin.Miter))
    }
}

// 6. NEO-BRUTAL WAVE RIBBONS — Chunky ink-bordered cartoon ribbons with hard drop shadows
private fun DrawScope.drawBrutalWaveRibbons(
    bins: List<Float>,
    colors: List<Color>,
    w: Float,
    h: Float,
    phase: Float,
    energy: Float,
    config: VisualizerConfig
) {
    val waves = (3 + (config.density * 2).toInt()).coerceIn(3, 5)
    for (layer in 0 until waves) {
        val path = Path()
        val shadowPath = Path()
        val cy = h * (0.28f + layer * 0.14f)
        val steps = 26
        var prevX = 0f
        var prevY = cy + sin(phase + layer) * (18f + bins[layer % bins.size] * 55f * energy)
        path.moveTo(prevX, prevY)
        shadowPath.moveTo(prevX + 5f, prevY + 6f)
        for (s in 1..steps) {
            val t = s / steps.toFloat()
            val x = t * w
            val bin = bins[(s + layer * 3) % bins.size]
            val amp = 18f + bin * 82f * energy
            val y = cy + sin(t * 2f * PI.toFloat() * (1.3f + layer * 0.35f) + phase + layer * 0.8f) * amp
            val midX = (prevX + x) * 0.5f
            path.cubicTo(midX, prevY, midX, y, x, y)
            shadowPath.cubicTo(midX + 5f, prevY + 6f, midX + 5f, y + 6f, x + 5f, y + 6f)
            prevX = x
            prevY = y
        }
        val col = colors[layer % colors.size]
        // Hard ink shadow
        drawPath(shadowPath, BrutalInk, style = Stroke(width = 18f, cap = StrokeCap.Round))
        // Thick ink outer outline
        drawPath(path, BrutalInk, style = Stroke(width = 16f, cap = StrokeCap.Round))
        // Solid vibrant ribbon fill
        drawPath(path, col, style = Stroke(width = 10f, cap = StrokeCap.Round))
        // Crisp comic white highlight thread
        drawPath(path, BrutalCream.copy(alpha = 0.7f), style = Stroke(width = 2.4f, cap = StrokeCap.Round))
    }
}

// 7. SUNBURST SPIKE HALO — Bold outlined circular burst with heavy ink center ring
private fun DrawScope.drawSunburstSpikeHalo(
    bins: List<Float>,
    colors: List<Color>,
    center: Offset,
    minDim: Float,
    phase: Float,
    energy: Float,
    count: Int
) {
    val baseR = minDim * 0.22f
    for (i in 0 until count) {
        val angle = (i.toFloat() / count) * 2f * PI.toFloat() + phase * 0.35f
        val bin = bins[i % bins.size]
        val len = 18f + bin * minDim * 0.24f * energy
        val start = Offset(center.x + cos(angle) * baseR, center.y + sin(angle) * baseR)
        val end = Offset(center.x + cos(angle) * (baseR + len), center.y + sin(angle) * (baseR + len))
        drawLine(BrutalInk, start + Offset(3.5f, 3.5f), end + Offset(3.5f, 3.5f), strokeWidth = 10f, cap = StrokeCap.Round)
        drawLine(BrutalInk, start, end, strokeWidth = 10f, cap = StrokeCap.Round)
        drawLine(colors[i % colors.size], start, end, strokeWidth = 5.5f, cap = StrokeCap.Round)
    }
    val ringR = baseR + energy * 10f
    drawCircle(BrutalInk, radius = ringR, center = Offset(center.x + 5f, center.y + 5f))
    drawCircle(colors[0], radius = ringR, center = center)
    drawCircle(BrutalInk, radius = ringR, center = center, style = Stroke(width = 4.5f))
    drawCircle(BrutalCream, radius = ringR * 0.54f, center = center)
    drawCircle(BrutalInk, radius = ringR * 0.54f, center = center, style = Stroke(width = 3.2f))
}

// 8. STICKER CONSTELLATION — Connected Neo-Brutal geometric nodes with hard shadows
private fun DrawScope.drawStickerConstellation(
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
        val r = minDim * (0.11f + (i / count.toFloat()) * 0.34f + bins[i % bins.size] * 0.08f * energy)
        var p = Offset(center.x + cos(angle) * r, center.y + sin(angle) * r)
        if (touch != null) p = p + (touch - p) * 0.16f
        p
    }
    for (i in pts.indices) {
        val next = pts[(i + 1) % pts.size]
        drawLine(BrutalInk, pts[i], next, strokeWidth = 3.2f)
    }
    for (i in pts.indices) {
        val rad = 7f + bins[i % bins.size] * 12f
        val p = pts[i]
        val c = colors[i % colors.size]
        if (i % 2 == 0) {
            drawCircle(BrutalInk, rad, Offset(p.x + 3.5f, p.y + 3.5f))
            drawCircle(c, rad, p)
            drawCircle(BrutalInk, rad, p, style = Stroke(2.6f))
        } else {
            val s = rad * 1.65f
            drawRoundRect(BrutalInk, Offset(p.x - s * 0.5f + 3.5f, p.y - s * 0.5f + 3.5f), Size(s, s), CornerRadius(4f, 4f))
            drawRoundRect(c, Offset(p.x - s * 0.5f, p.y - s * 0.5f), Size(s, s), CornerRadius(4f, 4f))
            drawRoundRect(BrutalInk, Offset(p.x - s * 0.5f, p.y - s * 0.5f), Size(s, s), CornerRadius(4f, 4f), style = Stroke(2.6f))
        }
    }
}

// 9. BRUTAL KALEIDOSCOPE — Symmetric outlined pop petals + center ink stamp
private fun DrawScope.drawBrutalKaleidoscope(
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
        val angle = (p.toFloat() / petals) * 2f * PI.toFloat() + phase * 0.22f
        val r = minDim * (0.18f + bins[p % bins.size] * 0.22f * energy)
        val pos = Offset(center.x + cos(angle) * r, center.y + sin(angle) * r)
        val rad = 14f + bins[p % bins.size] * 22f
        drawLine(BrutalInk, center, pos, strokeWidth = 4f)
        drawCircle(BrutalInk, rad, Offset(pos.x + 4f, pos.y + 4f))
        drawCircle(colors[p % colors.size], rad, pos)
        drawCircle(BrutalInk, rad, pos, style = Stroke(3.2f))
    }
    drawCircle(BrutalInk, 22f, Offset(center.x + 4f, center.y + 4f))
    drawCircle(BrutalCream, 22f, center)
    drawCircle(BrutalInk, 22f, center, style = Stroke(3.5f))
}

// 10. PRINT RIBBON MESH — Stacked jagged risograph zine waves with heavy ink borders
private fun DrawScope.drawPrintRibbonMesh(
    bins: List<Float>,
    colors: List<Color>,
    w: Float,
    h: Float,
    phase: Float,
    energy: Float
) {
    for (row in 0 until 6) {
        val path = Path()
        val yBase = h * (0.20f + row * 0.12f)
        path.moveTo(0f, yBase)
        for (xStep in 0..24) {
            val t = xStep / 24f
            val y = yBase + sin(t * 7f + phase + row * 0.6f) * (16f + bins[(xStep + row) % bins.size] * 56f * energy)
            path.lineTo(t * w, y)
        }
        drawPath(path, BrutalInk, style = Stroke(11f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(path, colors[row % colors.size], style = Stroke(6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

// 11. POP FLOWER RINGS — Concentric outlined Neo-Brutal pop blossoms
private fun DrawScope.drawPopFlowerRings(
    bins: List<Float>,
    colors: List<Color>,
    center: Offset,
    minDim: Float,
    phase: Float,
    energy: Float,
    count: Int
) {
    val petals = (count / 2).coerceIn(6, 14)
    for (ring in 3 downTo 1) {
        val baseR = minDim * 0.115f * ring + energy * 14f
        drawCircle(BrutalInk.copy(alpha = 0.28f), baseR, center, style = Stroke(2.2f))
        for (i in 0 until petals) {
            val ang = (i.toFloat() / petals) * 2f * PI.toFloat() + phase * 0.18f * ring
            val p = Offset(center.x + cos(ang) * baseR, center.y + sin(ang) * baseR)
            val rad = 11f + bins[(i + ring) % bins.size] * 17f
            drawCircle(BrutalInk, rad, Offset(p.x + 3.5f, p.y + 3.5f))
            drawCircle(colors[(i + ring) % colors.size], rad, p)
            drawCircle(BrutalInk, rad, p, style = Stroke(2.6f))
        }
    }
}

// 12. CRT INK OSCILLOSCOPE — Heavy outlined electric waveform + horizontal calibration ticks + node stamps
private fun DrawScope.drawCrtInkOscilloscope(
    waveform: List<Float>,
    colors: List<Color>,
    w: Float,
    h: Float,
    energy: Float,
    glow: Float
) {
    val pts = waveform.ifEmpty { List(32) { 0f } }
    drawLine(BrutalInk.copy(alpha = 0.35f), Offset(0f, h * 0.5f), Offset(w, h * 0.5f), strokeWidth = 2.5f)
    val path = Path()
    val shadowPath = Path()
    var prevX = 0f
    var prevY = h * 0.5f + pts.first() * h * 0.36f * (0.72f + energy * 0.55f)
    path.moveTo(prevX, prevY)
    shadowPath.moveTo(prevX + 4f, prevY + 6f)
    for (idx in 1 until pts.size) {
        val x = (idx / (pts.size - 1).toFloat()) * w
        val y = h * 0.5f + pts[idx] * h * 0.36f * (0.72f + energy * 0.55f)
        val midX = (prevX + x) * 0.5f
        path.cubicTo(midX, prevY, midX, y, x, y)
        shadowPath.cubicTo(midX + 4f, prevY + 6f, midX + 4f, y + 6f, x + 4f, y + 6f)
        prevX = x
        prevY = y
    }
    drawPath(shadowPath, BrutalInk, style = Stroke(14f + glow * 4f, cap = StrokeCap.Round))
    drawPath(path, BrutalInk, style = Stroke(13f, cap = StrokeCap.Round))
    drawPath(path, colors[0], style = Stroke(7.5f, cap = StrokeCap.Round))
    drawPath(path, BrutalCream, style = Stroke(2f, cap = StrokeCap.Round))
}

// 13. COMIC POP BUBBLES — Outlined rising comic circles with hard shadow & bright white crescent highlight
private fun DrawScope.drawComicPopBubbles(
    bins: List<Float>,
    colors: List<Color>,
    w: Float,
    h: Float,
    phase: Float,
    energy: Float,
    count: Int
) {
    for (i in 0 until count) {
        val x = ((i * 79f + phase * 20f) % w)
        val y = h - (((i * 97f + phase * (28f + (i % 4) * 10f)) % h))
        val r = 13f + bins[i % bins.size] * 26f * energy
        val c = colors[i % colors.size]
        val pos = Offset(x, y)
        drawCircle(BrutalInk, r, Offset(x + 4f, y + 4f))
        drawCircle(c, r, pos)
        drawCircle(BrutalInk, r, pos, style = Stroke(3f))
        drawCircle(BrutalCream, r * 0.25f, Offset(x - r * 0.30f, y - r * 0.30f))
    }
}

// 14. 3D BRUTAL CUBES — True 3-face extruded Neo-Brutal isometric cubes jumping with FFT bins
private fun DrawScope.drawBrutal3DCubes(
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
    val cell = minDim * 0.145f
    val depth = cell * 0.22f
    for (r in 0 until rows) {
        for (c in 0 until cols) {
            val idx = r * cols + c
            val x = center.x + (c - cols / 2f + 0.5f) * cell
            val y = center.y + (r - rows / 2f + 0.5f) * cell * 0.85f
            val lift = bins[idx % bins.size] * 32f * energy + sin(phase + idx) * 6f
            val sz = cell * 0.68f
            val tl = Offset(x - sz * 0.5f, y - sz * 0.5f - lift)
            val col = colors[idx % colors.size]

            // Hard extruded right & bottom faces
            drawRoundRect(BrutalInk, Offset(tl.x + depth, tl.y + depth), Size(sz, sz), CornerRadius(6f, 6f))
            drawRoundRect(col, tl, Size(sz, sz), CornerRadius(6f, 6f))
            drawRoundRect(BrutalInk, tl, Size(sz, sz), CornerRadius(6f, 6f), style = Stroke(3f))
            // Crisp comic corner tick
            drawRect(BrutalCream, Offset(tl.x + 5f, tl.y + 5f), Size(sz * 0.24f, 4f))
        }
    }
}

// 15. SPEEDLINE HYPERWARP — Manga action speedlines bursting from center with thick ink borders
private fun DrawScope.drawSpeedlineHyperwarp(
    bins: List<Float>,
    colors: List<Color>,
    center: Offset,
    minDim: Float,
    phase: Float,
    energy: Float,
    count: Int
) {
    for (i in 0 until count) {
        val angle = i * 1.73f + phase * 0.08f
        val progress = ((phase * 0.38f + i / count.toFloat()) % 1f)
        val r = progress * minDim * 0.54f
        val ext = 18f + bins[i % bins.size] * 32f * energy
        val p1 = Offset(center.x + cos(angle) * r, center.y + sin(angle) * r)
        val p2 = Offset(center.x + cos(angle) * (r + ext), center.y + sin(angle) * (r + ext))
        drawLine(BrutalInk, p1, p2, strokeWidth = 8.5f, cap = StrokeCap.Round)
        drawLine(colors[i % colors.size], p1, p2, strokeWidth = 4.5f, cap = StrokeCap.Round)
    }
}

// 16. ZINE TOPO RIDGES — Joy-Division-meets-Neo-Brutalism filled mountain bands with bold ink ridges
private fun DrawScope.drawZineTopoRidges(
    bins: List<Float>,
    colors: List<Color>,
    w: Float,
    h: Float,
    phase: Float,
    energy: Float
) {
    for (band in 0 until 7) {
        val linePath = Path()
        val fillPath = Path()
        val yOff = h * (0.20f + band * 0.105f)
        linePath.moveTo(0f, yOff)
        fillPath.moveTo(0f, yOff + 22f)
        fillPath.lineTo(0f, yOff)
        for (i in 0..28) {
            val t = i / 28f
            val peak = bins[(i + band * 2) % bins.size] * 54f * energy
            val py = yOff - peak + sin(t * 8f + phase + band) * 8f
            linePath.lineTo(t * w, py)
            fillPath.lineTo(t * w, py)
        }
        fillPath.lineTo(w, yOff + 22f)
        fillPath.close()
        drawPath(fillPath, colors[band % colors.size].copy(alpha = 0.85f))
        drawPath(linePath, BrutalInk, style = Stroke(width = 3.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

// 17. CUTOUT POLYGONS — Paper-cutout rotating polygons with thick black outlines & offset drop shadows
private fun DrawScope.drawCutoutPolygons(
    bins: List<Float>,
    colors: List<Color>,
    center: Offset,
    minDim: Float,
    phase: Float,
    energy: Float
) {
    for (poly in 3 downTo 0) {
        val sides = 5 + poly
        val path = Path()
        val shadow = Path()
        val rBase = minDim * (0.14f + poly * 0.082f)
        for (s in 0 until sides) {
            val ang = (s.toFloat() / sides) * 2f * PI.toFloat() + phase * 0.32f * (if (poly % 2 == 0) 1 else -1)
            val r = rBase + bins[(s + poly) % bins.size] * 28f * energy
            val pt = Offset(center.x + cos(ang) * r, center.y + sin(ang) * r)
            if (s == 0) {
                path.moveTo(pt.x, pt.y)
                shadow.moveTo(pt.x + 5f, pt.y + 5f)
            } else {
                path.lineTo(pt.x, pt.y)
                shadow.lineTo(pt.x + 5f, pt.y + 5f)
            }
        }
        path.close()
        shadow.close()
        drawPath(shadow, BrutalInk)
        drawPath(path, colors[poly % colors.size])
        drawPath(path, BrutalInk, style = Stroke(4f, join = StrokeJoin.Miter))
    }
}

// 18. LED STAMP GRID — Bold outlined squares & circles pulsing across a 6x6 zine matrix
private fun DrawScope.drawLedStampGrid(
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
            val rad = 7f + bins[idx] * 15f * energy
            val pt = Offset(c * cw, r * ch + sin(phase + c) * 4f)
            val col = colors[idx % colors.size]
            if ((r + c) % 2 == 0) {
                drawCircle(BrutalInk, rad, Offset(pt.x + 3.5f, pt.y + 3.5f))
                drawCircle(col, rad, pt)
                drawCircle(BrutalInk, rad, pt, style = Stroke(2.6f))
            } else {
                val sz = rad * 1.7f
                drawRoundRect(BrutalInk, Offset(pt.x - sz * 0.5f + 3.5f, pt.y - sz * 0.5f + 3.5f), Size(sz, sz), CornerRadius(5f, 5f))
                drawRoundRect(col, Offset(pt.x - sz * 0.5f, pt.y - sz * 0.5f), Size(sz, sz), CornerRadius(5f, 5f))
                drawRoundRect(BrutalInk, Offset(pt.x - sz * 0.5f, pt.y - sz * 0.5f), Size(sz, sz), CornerRadius(5f, 5f), style = Stroke(2.6f))
            }
        }
    }
}

// 19. NEO-BRUTAL BLOBS — Pop-art outlined overlapping orbs with crisp comic highlights (no muddy blur!)
private fun DrawScope.drawNeoBrutalBlobs(
    bins: List<Float>,
    colors: List<Color>,
    center: Offset,
    minDim: Float,
    phase: Float,
    energy: Float
) {
    for (i in 0 until 4) {
        val ang = phase * 0.55f + i * 1.57f
        val off = Offset(cos(ang) * minDim * 0.16f, sin(ang * 0.85f) * minDim * 0.16f)
        val blobPos = center + off
        val blobR = minDim * (0.16f + bins[i * 4 % bins.size] * 0.13f * energy)
        val c = colors[i % colors.size]
        drawCircle(BrutalInk, blobR, Offset(blobPos.x + 6f, blobPos.y + 6f))
        drawCircle(c, blobR, blobPos)
        drawCircle(BrutalInk, blobR, blobPos, style = Stroke(4f))
        drawCircle(BrutalCream, blobR * 0.22f, Offset(blobPos.x - blobR * 0.30f, blobPos.y - blobR * 0.30f))
    }
}

// 20. CASSETTE TAPE DECK — Crisp Neo-Brutal Walkman tape shell with spinning dual reels & window
private fun DrawScope.drawBrutalCassetteDeck(
    bins: List<Float>,
    colors: List<Color>,
    center: Offset,
    minDim: Float,
    phase: Float,
    energy: Float
) {
    val boxW = minDim * 0.78f
    val boxH = minDim * 0.48f
    val tl = Offset(center.x - boxW * 0.5f, center.y - boxH * 0.5f)

    // Hard offset shadow + outer cassette body
    drawRoundRect(BrutalInk, tl + Offset(7f, 7f), Size(boxW, boxH), CornerRadius(18f, 18f))
    drawRoundRect(colors[0], tl, Size(boxW, boxH), CornerRadius(18f, 18f))
    drawRoundRect(BrutalInk, tl, Size(boxW, boxH), CornerRadius(18f, 18f), style = Stroke(4.5f))

    // Top label stripe
    drawRoundRect(BrutalCream, Offset(tl.x + 14f, tl.y + 12f), Size(boxW - 28f, boxH * 0.24f), CornerRadius(8f, 8f))
    drawRoundRect(BrutalInk, Offset(tl.x + 14f, tl.y + 12f), Size(boxW - 28f, boxH * 0.24f), CornerRadius(8f, 8f), style = Stroke(2.8f))

    // Center dark tape window
    val winW = boxW * 0.64f
    val winH = boxH * 0.34f
    val winTl = Offset(center.x - winW * 0.5f, center.y - winH * 0.32f)
    drawRoundRect(Color(0xFF1A1D2B), winTl, Size(winW, winH), CornerRadius(10f, 10f))
    drawRoundRect(BrutalInk, winTl, Size(winW, winH), CornerRadius(10f, 10f), style = Stroke(3f))

    // Dual spinning toothed tape reels
    listOf(-boxW * 0.20f, boxW * 0.20f).forEachIndexed { idx, dx ->
        val reelCenter = Offset(center.x + dx, center.y + boxH * 0.04f)
        val r = minDim * (0.075f + energy * 0.012f)
        drawCircle(colors[1 % colors.size], r, reelCenter)
        drawCircle(BrutalInk, r, reelCenter, style = Stroke(3.5f))
        drawCircle(BrutalCream, r * 0.45f, reelCenter)
        drawCircle(BrutalInk, r * 0.45f, reelCenter, style = Stroke(2.5f))
        for (spoke in 0 until 3) {
            val a = phase * 3.0f + spoke * (2f * PI.toFloat() / 3f) + idx
            drawLine(
                BrutalInk,
                reelCenter,
                Offset(reelCenter.x + cos(a) * r * 0.92f, reelCenter.y + sin(a) * r * 0.92f),
                strokeWidth = 3.5f
            )
        }
    }
}

// 21. SPINNING VINYL PRESS — Heavy Neo-Brutal vinyl record with hard shadow, tonearm & beat label
private fun DrawScope.drawBrutalVinylPress(
    bins: List<Float>,
    colors: List<Color>,
    center: Offset,
    minDim: Float,
    phase: Float,
    energy: Float
) {
    val outer = minDim * (0.37f + energy * 0.025f)
    drawCircle(BrutalInk, outer, Offset(center.x + 8f, center.y + 8f))
    drawCircle(Color(0xFF191B24), outer, center)
    drawCircle(BrutalInk, outer, center, style = Stroke(5f))
    for (g in 1..4) {
        drawCircle(colors[g % colors.size].copy(alpha = 0.45f), outer * (0.46f + g * 0.11f), center, style = Stroke(2.4f))
    }
    // Center sticker label
    drawCircle(colors[0], outer * 0.36f, center)
    drawCircle(BrutalInk, outer * 0.36f, center, style = Stroke(4f))
    val a = phase * 3.2f
    drawCircle(colors[1 % colors.size], 9f, Offset(center.x + cos(a) * outer * 0.21f, center.y + sin(a) * outer * 0.21f))
    drawCircle(BrutalInk, 9f, Offset(center.x + cos(a) * outer * 0.21f, center.y + sin(a) * outer * 0.21f), style = Stroke(2.5f))
    drawCircle(BrutalCream, 9f, center)
    drawCircle(BrutalInk, 9f, center, style = Stroke(3f))
}

// 22. HOLO CD SPINNER — Neo-Brutal outlined iridescent disc with bold rotating wedge glint
private fun DrawScope.drawHoloCdSpinner(
    bins: List<Float>,
    colors: List<Color>,
    center: Offset,
    minDim: Float,
    phase: Float,
    energy: Float
) {
    val outer = minDim * (0.37f + energy * 0.025f)
    drawCircle(BrutalInk, outer, Offset(center.x + 7f, center.y + 7f))
    drawCircle(Brush.sweepGradient(colors + colors.first(), center), outer, center)
    drawCircle(BrutalInk, outer, center, style = Stroke(5f))

    val shimmerA = phase * 2.4f
    val glint = Path().apply {
        moveTo(center.x, center.y)
        lineTo(center.x + cos(shimmerA) * outer, center.y + sin(shimmerA) * outer)
        lineTo(center.x + cos(shimmerA + 0.32f) * outer, center.y + sin(shimmerA + 0.32f) * outer)
        close()
    }
    drawPath(glint, BrutalCream.copy(alpha = 0.55f))
    drawCircle(BrutalCream, outer * 0.26f, center)
    drawCircle(BrutalInk, outer * 0.26f, center, style = Stroke(3.5f))
    drawCircle(BrutalInk, outer * 0.11f, center)
}

// 23. ARCADE DOT MATRIX — Outlined arcade LED dots + red peak caps
private fun DrawScope.drawArcadeDotMatrix(
    bins: List<Float>,
    peaks: List<Float>,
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
    val rad = min(cw, ch) * 0.34f
    for (c in 1..cols) {
        val activeRows = ((bins[c % bins.size] * (0.65f + energy * 0.55f)) * rows).toInt().coerceIn(1, rows)
        val peakRow = ((peaks[c % peaks.size] * (0.65f + energy * 0.55f)) * rows).toInt().coerceIn(0, rows - 1)
        for (r in 0 until rows) {
            val y = h - (r + 1) * ch
            val pt = Offset(c * cw, y)
            if (r < activeRows) {
                drawCircle(BrutalInk, rad, Offset(pt.x + 2.5f, pt.y + 2.5f))
                drawCircle(colors[(c + r) % colors.size], rad, pt)
                drawCircle(BrutalInk, rad, pt, style = Stroke(2.2f))
            } else if (r == peakRow) {
                drawCircle(Color(0xFFFF3B5C), rad * 0.9f, pt)
                drawCircle(BrutalInk, rad * 0.9f, pt, style = Stroke(2.2f))
            } else {
                drawCircle(BrutalInk.copy(alpha = 0.12f), rad * 0.65f, pt)
            }
        }
    }
}

// 24. POSTER FRAME PULSE — Stacked Neo-Brutal comic zine poster frames pumping out
private fun DrawScope.drawPosterFramePulse(
    bins: List<Float>,
    colors: List<Color>,
    center: Offset,
    minDim: Float,
    energy: Float,
    seedLen: Int
) {
    val rings = (4 + (seedLen % 2)).coerceAtMost(5)
    for (i in rings - 1 downTo 0) {
        val r = minDim * (0.10f + i * 0.068f) * (1f + energy * 0.16f)
        val tl = Offset(center.x - r * 1.38f, center.y - r * 0.66f)
        val sz = Size(r * 2.76f, r * 1.32f)
        val cr = CornerRadius(14f, 14f)
        drawRoundRect(BrutalInk, tl + Offset(5f, 5f), sz, cr)
        drawRoundRect(colors[i % colors.size], tl, sz, cr)
        drawRoundRect(BrutalInk, tl, sz, cr, style = Stroke(4f))
    }
}

// 25. POP LAVA BLOBS — High-contrast Neo-Brutal floating lava droplets with bold outlines
private fun DrawScope.drawPopLavaBlobs(
    bins: List<Float>,
    colors: List<Color>,
    w: Float,
    h: Float,
    phase: Float,
    energy: Float
) {
    for (i in 0 until 6) {
        val x = w * (0.16f + i * 0.135f) + sin(phase * 0.6f + i) * 26f
        val y = h * 0.5f + cos(phase * 0.45f + i * 1.3f) * h * 0.25f
        val r = 28f + bins[i * 3 % bins.size] * 38f * energy
        drawCircle(BrutalInk, r, Offset(x + 6f, y + 6f))
        drawCircle(colors[i % colors.size], r, Offset(x, y))
        drawCircle(BrutalInk, r, Offset(x, y), style = Stroke(4f))
        drawCircle(BrutalCream, r * 0.22f, Offset(x - r * 0.30f, y - r * 0.30f))
    }
}

// 26. STICKER LANTERN RAIN — Floating Neo-Brutal framed ticket cards drifting upward
private fun DrawScope.drawStickerLanternRain(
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
        val y = ((h - (phase * 30f + i * 75f) % h) + h) % h
        val sz = 20f + bins[i % bins.size] * 18f * energy
        val tl = Offset(x - sz * 0.48f, y - sz * 0.62f)
        val dim = Size(sz * 0.96f, sz * 1.24f)
        val cr = CornerRadius(7f, 7f)
        drawRoundRect(BrutalInk, tl + Offset(4f, 4f), dim, cr)
        drawRoundRect(colors[i % colors.size], tl, dim, cr)
        drawRoundRect(BrutalInk, tl, dim, cr, style = Stroke(3f))
        drawLine(BrutalInk, Offset(tl.x + 5f, tl.y + dim.height * 0.32f), Offset(tl.x + dim.width - 5f, tl.y + dim.height * 0.32f), strokeWidth = 2f)
    }
}
