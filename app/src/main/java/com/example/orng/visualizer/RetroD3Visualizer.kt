package com.example.orng.visualizer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.audio.AudioTelemetry
import com.example.orng.ui.bouncyClick
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val d3VisualizerModes = listOf(
    "BARS" to "SPECTRUM",
    "WAVE" to "CRT WAVE",
    "RADIAL" to "SUNBURST",
    "RADAR" to "RADAR",
    "MIRROR" to "MIRROR",
    "MATRIX" to "MATRIX",
    "WOOFER" to "WOOFER",
    "BOLT" to "ZINE BOLT"
)

/**
 * Pure 60fps Native Compose Retro D3-style Visualizer (Zero WebView):
 * - Reacts directly to live AudioTelemetry with dual-stage attack/decay smoothing and gravity peak-hold caps.
 * - Includes 6 Neo-Brutalist Canvas modes, beat-reactive shockwave rings, and tap-to-cycle interaction.
 */
@Composable
fun RetroD3VisualizerStage(
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    trackTitle: String,
    bpm: Int,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    var visMode by remember { mutableStateOf("BARS") }
    val binCount = 20
    val smoothedBins = remember { mutableStateListOf<Float>().apply { repeat(binCount) { add(0.06f) } } }
    val peakHolds = remember { mutableStateListOf<Float>().apply { repeat(binCount) { add(0.08f) } } }
    var energyPhase by remember { mutableFloatStateOf(0f) }
    var shockwaveRadius by remember { mutableFloatStateOf(0f) }

    val latestTelemetry by rememberUpdatedState(telemetry)
    val latestIsPlaying by rememberUpdatedState(isPlaying)

    LaunchedEffect(Unit) {
        while (true) {
            val playing = latestIsPlaying
            val t = latestTelemetry
            val bass = if (playing) t.bassEnergy.coerceIn(0f, 1f) else 0f
            val mid = if (playing) t.midEnergy.coerceIn(0f, 1f) else 0f
            val treble = if (playing) t.trebleEnergy.coerceIn(0f, 1f) else 0f
            val overall = if (playing) t.overallEnergy.coerceIn(0f, 1f) else 0f
            val beat = if (playing) t.beatPulse.coerceIn(0f, 1f) else 0f
            val left = if (playing) t.leftVu.coerceIn(0f, 1f) else 0f
            val right = if (playing) t.rightVu.coerceIn(0f, 1f) else 0f

            if (playing) {
                energyPhase += 0.032f + overall * 0.24f + beat * 0.16f
                shockwaveRadius = if (beat > 0.58f) {
                    0.18f
                } else {
                    (shockwaveRadius + 0.045f).let { if (it > 1.0f) 0f else it }
                }
            } else {
                shockwaveRadius = 0f
            }

            for (i in 0 until binCount) {
                val norm = i / (binCount - 1f)
                val band = when {
                    norm < 0.30f -> bass * (1.14f - norm * 0.35f)
                    norm < 0.68f -> mid * (0.95f + 0.16f * sin(energyPhase + i * 0.48f))
                    else -> treble * (0.94f + 0.20f * cos(energyPhase * 1.25f + i * 0.65f))
                }
                val stereoBias = if (i < binCount / 2) left else right
                val target = if (playing) {
                    (0.06f + band * 0.68f + stereoBias * 0.22f + beat * 0.18f * (1f - abs(norm - 0.5f)))
                        .coerceIn(0.06f, 1f)
                } else {
                    0.06f
                }

                val cur = smoothedBins[i]
                val alpha = if (target > cur) 0.58f else 0.18f
                val nextVal = cur + (target - cur) * alpha
                smoothedBins[i] = nextVal

                // Gravity peak-hold cap: snaps up immediately, falls gently
                val curPeak = peakHolds[i]
                peakHolds[i] = if (nextVal >= curPeak) {
                    nextVal
                } else {
                    (curPeak - 0.011f).coerceAtLeast(nextVal)
                }
            }
            delay(16L)
        }
    }

    val shape = RoundedCornerShape(tokens.cardRadius)
    val palette = listOf(
        Color(0xFFCCFF00),
        Color(0xFF7CD4FF),
        Color(0xFFFF9DE2),
        Color(0xFFC7B8FF),
        Color(0xFFFFD84D),
        Color(0xFF8CFF9B)
    )
    val ink = tokens.palette.ink
    val gridColor = if (tokens.palette.isDark) Color.White.copy(alpha = 0.09f) else Color(0xFF111111).copy(alpha = 0.08f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(end = 5.dp, bottom = 5.dp)
            .testTag("retro_d3_visualizer_stage")
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 5.dp, y = 5.dp)
                .clip(shape)
                .background(tokens.palette.ink)
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(tokens.palette.surface)
                .border(tokens.borderWidth, tokens.palette.borderColor, shape)
        ) {
            // Top Telemetry Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.palette.cardHighlight)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isPlaying) Color(0xFFFF3B5C) else Color(0xFF111111))
                    )
                    Text(
                        text = "RETRO D3 · ${trackTitle.ifBlank { "NATIVE AUDIO" }.uppercase(Locale.US)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.6.sp
                        ),
                        color = Color(0xFF111111),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "$bpm BPM · L${(telemetry.leftVu * 100).toInt()} R${(telemetry.rightVu * 100).toInt()}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.5.sp
                    ),
                    color = Color(0xFF111111),
                    maxLines = 1,
                    softWrap = false
                )
            }

            // 60fps Interactive Canvas (Tap canvas to cycle modes)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(tokens.palette.surface)
                    .clickable {
                        val curIdx = d3VisualizerModes.indexOfFirst { it.first == visMode }.coerceAtLeast(0)
                        visMode = d3VisualizerModes[(curIdx + 1) % d3VisualizerModes.size].first
                    }
            ) {
                val gridStep = 20.dp.toPx()
                var gx = 0f
                while (gx < size.width) {
                    drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1.1f)
                    gx += gridStep
                }
                var gy = 0f
                while (gy < size.height) {
                    drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1.1f)
                    gy += gridStep
                }

                val bins = smoothedBins.toList()
                val peaks = peakHolds.toList()
                val pad = 18.dp.toPx()

                when (visMode) {
                    "BARS" -> {
                        val availW = size.width - pad * 2f
                        val step = availW / bins.size
                        val bw = step * 0.72f
                        val maxH = size.height - pad * 2f - 10f
                        val baseY = size.height - pad
                        drawLine(ink, Offset(pad, baseY + 3f), Offset(size.width - pad, baseY + 3f), strokeWidth = 4f)
                        bins.forEachIndexed { i, d ->
                            val x = pad + i * step + (step - bw) / 2f
                            val h = (d * maxH).coerceAtLeast(7f)
                            val y = baseY - h
                            drawRoundRect(ink, Offset(x + 3.5f, y + 3.5f), Size(bw, h), CornerRadius(4f, 4f))
                            drawRoundRect(palette[i % palette.size], Offset(x, y), Size(bw, h), CornerRadius(4f, 4f))
                            drawRoundRect(ink, Offset(x, y), Size(bw, h), CornerRadius(4f, 4f), style = Stroke(2.2f))

                            // Floating gravity peak-hold cap
                            val peakY = (baseY - (peaks[i] * maxH) - 6.dp.toPx()).coerceAtLeast(pad * 0.6f)
                            drawRoundRect(
                                color = ink,
                                topLeft = Offset(x, peakY),
                                size = Size(bw, 3.5.dp.toPx()),
                                cornerRadius = CornerRadius(2f, 2f)
                            )
                        }
                    }

                    "WAVE" -> {
                        val availW = size.width - pad * 2f
                        val cy = size.height * 0.5f
                        drawLine(ink.copy(alpha = 0.25f), Offset(pad, cy), Offset(size.width - pad, cy), strokeWidth = 2f)
                        val shadowPath = Path()
                        val mainPath = Path()
                        val pts = bins.mapIndexed { i, d ->
                            val x = pad + (i / (bins.size - 1f)) * availW
                            val dir = if (i % 2 == 0) -1f else 1f
                            val y = cy + dir * (d * size.height * 0.37f)
                            Offset(x, y)
                        }
                        pts.forEachIndexed { i, p ->
                            if (i == 0) {
                                shadowPath.moveTo(p.x + 4f, p.y + 4f)
                                mainPath.moveTo(p.x, p.y)
                            } else {
                                shadowPath.lineTo(p.x + 4f, p.y + 4f)
                                mainPath.lineTo(p.x, p.y)
                            }
                        }
                        drawPath(shadowPath, ink, style = Stroke(width = 7f, cap = StrokeCap.Round))
                        drawPath(mainPath, palette[0], style = Stroke(width = 5.2f, cap = StrokeCap.Round))
                        pts.forEachIndexed { i, p ->
                            drawRect(palette[i % palette.size], Offset(p.x - 5.5f, p.y - 5.5f), Size(11f, 11f))
                            drawRect(ink, Offset(p.x - 5.5f, p.y - 5.5f), Size(11f, 11f), style = Stroke(2.2f))
                        }
                    }

                    "RADIAL" -> {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val baseR = size.minDimension * 0.18f
                        val maxExt = size.minDimension * 0.27f

                        if (shockwaveRadius > 0f) {
                            val waveR = baseR + shockwaveRadius * (size.minDimension * 0.34f)
                            drawCircle(
                                color = palette[1].copy(alpha = (1f - shockwaveRadius).coerceIn(0f, 0.7f)),
                                radius = waveR,
                                center = Offset(cx, cy),
                                style = Stroke(width = 3.5f)
                            )
                        }

                        bins.forEachIndexed { i, d ->
                            val ang = (i / bins.size.toFloat()) * (2f * PI.toFloat()) + energyPhase * 0.15f
                            val r2 = baseR + d * maxExt
                            val p1 = Offset(cx + cos(ang) * baseR, cy + sin(ang) * baseR)
                            val p2 = Offset(cx + cos(ang) * r2, cy + sin(ang) * r2)
                            drawLine(ink, p1, p2, strokeWidth = 10f, cap = StrokeCap.Round)
                            drawLine(palette[i % palette.size], p1, p2, strokeWidth = 6f, cap = StrokeCap.Round)
                        }
                        val coreR = baseR * (0.90f + (if (isPlaying) telemetry.beatPulse * 0.18f else 0f))
                        drawCircle(ink, coreR, Offset(cx + 4f, cy + 4f))
                        drawCircle(palette[0], coreR, Offset(cx, cy))
                        drawCircle(ink, coreR, Offset(cx, cy), style = Stroke(3.2f))
                    }

                    "RADAR" -> {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val maxR = size.minDimension * 0.40f
                        for (ring in 1..4) {
                            drawCircle(ink.copy(alpha = 0.24f), maxR * (ring / 4f), Offset(cx, cy), style = Stroke(1.8f))
                        }
                        // Sweeping radar beam
                        val sweepAng = energyPhase * 0.85f
                        drawLine(
                            color = Color(0xFFFF3B5C),
                            start = Offset(cx, cy),
                            end = Offset(cx + cos(sweepAng) * maxR, cy + sin(sweepAng) * maxR),
                            strokeWidth = 3f,
                            cap = StrokeCap.Round
                        )
                        val poly = Path()
                        bins.forEachIndexed { i, d ->
                            val ang = (i / bins.size.toFloat()) * (2f * PI.toFloat()) - (PI / 2.0).toFloat()
                            val rr = maxR * (0.20f + d * 0.80f)
                            val px = cx + cos(ang) * rr
                            val py = cy + sin(ang) * rr
                            if (i == 0) poly.moveTo(px, py) else poly.lineTo(px, py)
                        }
                        poly.close()
                        drawPath(poly, palette[2].copy(alpha = 0.45f))
                        drawPath(poly, ink, style = Stroke(width = 3.8f))
                    }

                    "MIRROR" -> {
                        val availW = size.width - pad * 2f
                        val step = availW / bins.size
                        val bw = step * 0.72f
                        val cy = size.height * 0.5f
                        val halfMax = (size.height * 0.42f) - 6f
                        drawLine(ink, Offset(pad, cy), Offset(size.width - pad, cy), strokeWidth = 3.5f)
                        bins.forEachIndexed { i, d ->
                            val x = pad + i * step + (step - bw) / 2f
                            val hh = (d * halfMax).coerceAtLeast(5f)
                            val col = palette[i % palette.size]
                            // Upper reflection with hard drop shadow
                            drawRoundRect(ink, Offset(x + 2.5f, cy - hh + 2.5f), Size(bw, hh), CornerRadius(3f, 3f))
                            drawRoundRect(col, Offset(x, cy - hh), Size(bw, hh), CornerRadius(3f, 3f))
                            drawRoundRect(ink, Offset(x, cy - hh), Size(bw, hh), CornerRadius(3f, 3f), style = Stroke(2.2f))
                            // Lower reflection
                            drawRoundRect(col.copy(alpha = 0.72f), Offset(x, cy + 3f), Size(bw, hh * 0.82f), CornerRadius(3f, 3f))
                            drawRoundRect(ink, Offset(x, cy + 3f), Size(bw, hh * 0.82f), CornerRadius(3f, 3f), style = Stroke(2f))
                        }
                    }

                    "WOOFER" -> {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val bass = bins.take(5).average().toFloat()
                        val outerR = size.minDimension * (0.34f + bass * 0.08f)
                        if (shockwaveRadius > 0f) {
                            drawCircle(
                                color = Color(0xFFFF3B5C).copy(alpha = (1f - shockwaveRadius).coerceIn(0f, 0.8f)),
                                radius = outerR + shockwaveRadius * (size.minDimension * 0.24f),
                                center = Offset(cx, cy),
                                style = Stroke(width = 4f)
                            )
                        }
                        drawCircle(ink, outerR, Offset(cx + 6f, cy + 6f))
                        drawCircle(palette[0], outerR, Offset(cx, cy))
                        drawCircle(ink, outerR, Offset(cx, cy), style = Stroke(4.2f))
                        drawCircle(Color(0xFF1A1D2B), outerR * 0.74f, Offset(cx, cy))
                        drawCircle(ink, outerR * 0.74f, Offset(cx, cy), style = Stroke(3.2f))
                        for (ring in 1..3) {
                            drawCircle(palette[ring % palette.size], outerR * (0.64f - ring * 0.13f), Offset(cx, cy), style = Stroke(2.6f))
                        }
                        val capR = outerR * (0.28f + bass * 0.09f)
                        drawCircle(ink, capR, Offset(cx + 3f, cy + 3f))
                        drawCircle(palette[2], capR, Offset(cx, cy))
                        drawCircle(ink, capR, Offset(cx, cy), style = Stroke(3.2f))
                        drawCircle(Color.White, capR * 0.24f, Offset(cx - capR * 0.28f, cy - capR * 0.28f))
                    }

                    "BOLT" -> {
                        val availW = size.width - pad * 2f
                        val cy = size.height * 0.5f
                        val shadowPath = Path()
                        val mainPath = Path()
                        val pts = bins.mapIndexed { i, d ->
                            val x = pad + (i / (bins.size - 1f)) * availW
                            val sign = if (i % 2 == 0) -1f else 1f
                            val y = cy + sign * (12f + d * size.height * 0.36f)
                            Offset(x, y)
                        }
                        pts.forEachIndexed { i, p ->
                            if (i == 0) {
                                shadowPath.moveTo(p.x + 5f, p.y + 5f)
                                mainPath.moveTo(p.x, p.y)
                            } else {
                                shadowPath.lineTo(p.x + 5f, p.y + 5f)
                                mainPath.lineTo(p.x, p.y)
                            }
                        }
                        drawPath(shadowPath, ink, style = Stroke(width = 11f, cap = StrokeCap.Round))
                        drawPath(mainPath, ink, style = Stroke(width = 11f, cap = StrokeCap.Round))
                        drawPath(mainPath, Color(0xFFCCFF00), style = Stroke(width = 6f, cap = StrokeCap.Round))
                        pts.forEachIndexed { i, p ->
                            val r = 5.5f + bins[i] * 6f
                            drawCircle(ink, r, Offset(p.x + 2.5f, p.y + 2.5f))
                            drawCircle(palette[i % palette.size], r, p)
                            drawCircle(ink, r, p, style = Stroke(2.2f))
                        }
                    }

                    else -> {
                        // MATRIX LED BLOCK GRID
                        val cols = bins.size
                        val rows = 10
                        val availW = size.width - pad * 2f
                        val availH = size.height - pad * 2f
                        val cellW = availW / cols
                        val cellH = availH / rows
                        val gap = 2.5.dp.toPx()

                        for (c in 0 until cols) {
                            val litRows = (bins[c] * rows).toInt().coerceIn(1, rows)
                            val peakRow = (peaks[c] * rows).toInt().coerceIn(0, rows - 1)
                            for (r in 0 until rows) {
                                val x = pad + c * cellW + gap / 2f
                                val y = size.height - pad - (r + 1) * cellH + gap / 2f
                                val w = (cellW - gap).coerceAtLeast(2f)
                                val h = (cellH - gap).coerceAtLeast(2f)
                                val isLit = r < litRows
                                val isPeak = r == peakRow && isPlaying
                                val cellColor = when {
                                    isPeak -> Color(0xFFFF3B5C)
                                    isLit && r >= rows - 2 -> Color(0xFFFF9DE2)
                                    isLit && r >= rows - 4 -> Color(0xFFFFD84D)
                                    isLit -> Color(0xFFCCFF00)
                                    else -> ink.copy(alpha = 0.08f)
                                }
                                drawRoundRect(cellColor, Offset(x, y), Size(w, h), CornerRadius(3f, 3f))
                                if (isLit || isPeak) {
                                    drawRoundRect(ink, Offset(x, y), Size(w, h), CornerRadius(3f, 3f), style = Stroke(1.4f))
                                }
                            }
                        }
                    }
                }
            }

            // Compact 2-Row Neo-Brutal Mode Selector (4x2 Grid, Hard Drop Shadow, Zero Horizontal Scroll)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.palette.surface)
                    .border(2.dp, tokens.palette.borderColor)
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                d3VisualizerModes.chunked(4).forEach { rowModes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        rowModes.forEach { (id, lbl) ->
                            val sel = visMode == id
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = if (sel) 2.dp else 0.dp, bottom = if (sel) 2.dp else 0.dp)
                            ) {
                                if (sel) {
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .offset(x = 2.dp, y = 2.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(tokens.palette.ink)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (sel) Color(0xFFCCFF00) else tokens.palette.surface2)
                                        .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp))
                                        .bouncyClick { visMode = id }
                                        .padding(vertical = 6.dp)
                                        .testTag("retro_d3_mode_${id.lowercase(Locale.US)}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = lbl,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 8.5.sp
                                        ),
                                        color = if (sel) Color(0xFF111111) else tokens.palette.ink,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
