package com.example.orng.visualizer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.audio.AudioTelemetry
import com.example.orng.ui.bouncyClick
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Native 60fps Retro D3-style Visualizer reacting directly to live AudioTelemetry.
 * Zero WebView/CDN dependency — works 100% offline with crisp Neo-Brutalist borders & hard shadows.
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
    var visMode by remember { mutableStateOf("BARS") } // BARS, WAVE, RADIAL, RADAR
    val smoothedBins = remember { mutableStateListOf<Float>().apply { repeat(16) { add(0.08f) } } }
    var energyPhase by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, telemetry) {
        while (true) {
            val bass = if (isPlaying) telemetry.bassEnergy.coerceIn(0f, 1f) else 0f
            val mid = if (isPlaying) telemetry.midEnergy.coerceIn(0f, 1f) else 0f
            val treble = if (isPlaying) telemetry.trebleEnergy.coerceIn(0f, 1f) else 0f
            val overall = if (isPlaying) telemetry.overallEnergy.coerceIn(0f, 1f) else 0f
            val beat = if (isPlaying) telemetry.beatPulse.coerceIn(0f, 1f) else 0f
            val left = if (isPlaying) telemetry.leftVu.coerceIn(0f, 1f) else 0f
            val right = if (isPlaying) telemetry.rightVu.coerceIn(0f, 1f) else 0f

            if (isPlaying) {
                energyPhase += 0.04f + overall * 0.22f + beat * 0.14f
            }

            for (i in 0 until 16) {
                val norm = i / 15f
                val band = when {
                    norm < 0.30f -> bass * (1.1f - norm * 0.4f)
                    norm < 0.68f -> mid * (0.95f + 0.15f * sin(energyPhase + i * 0.5f))
                    else -> treble * (0.95f + 0.2f * cos(energyPhase * 1.3f + i * 0.7f))
                }
                val stereoBias = if (i < 8) left else right
                val target = if (isPlaying) {
                    (0.06f + band * 0.68f + stereoBias * 0.22f + beat * 0.18f * (1f - abs(norm - 0.5f))).coerceIn(0.06f, 1f)
                } else {
                    0.06f
                }
                val cur = smoothedBins[i]
                // Fast attack, smooth decay so it tracks real kicks/snares tightly
                val alpha = if (target > cur) 0.55f else 0.18f
                smoothedBins[i] = cur + (target - cur) * alpha
            }
            delay(16L)
        }
    }

    val shape = RoundedCornerShape(tokens.cardRadius)
    val palette = listOf(
        tokens.palette.accent,
        tokens.palette.cardHighlight,
        Color(0xFFFF9DE2),
        tokens.palette.accent2,
        Color(0xFFFFD84D),
        Color(0xFF7CD4FF)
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.palette.cardHighlight)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "RETRO D3 VISUALIZER · $bpm BPM",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.7.sp
                    ),
                    color = Color(0xFF111111)
                )
                Text(
                    text = if (isPlaying) "LIVE AUDIO" else "STANDBY",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp
                    ),
                    color = Color(0xFF111111)
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(tokens.palette.surface)
            ) {
                // Graph paper background
                val gridStep = 22.dp.toPx()
                var gx = 0f
                while (gx < size.width) {
                    drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1.2f)
                    gx += gridStep
                }
                var gy = 0f
                while (gy < size.height) {
                    drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1.2f)
                    gy += gridStep
                }

                val bins = smoothedBins.toList()
                val pad = 20.dp.toPx()

                when (visMode) {
                    "BARS" -> {
                        val availW = size.width - pad * 2f
                        val step = availW / bins.size
                        val bw = step * 0.74f
                        val maxH = size.height - pad * 2f - 8f
                        val baseY = size.height - pad
                        drawLine(ink, Offset(pad, baseY + 3f), Offset(size.width - pad, baseY + 3f), strokeWidth = 4f)
                        bins.forEachIndexed { i, d ->
                            val x = pad + i * step + (step - bw) / 2f
                            val h = (d * maxH).coerceAtLeast(8f)
                            val y = baseY - h
                            drawRoundRect(ink, Offset(x + 4f, y + 4f), Size(bw, h), CornerRadius(5f, 5f))
                            drawRoundRect(palette[i % palette.size], Offset(x, y), Size(bw, h), CornerRadius(5f, 5f))
                            drawRoundRect(ink, Offset(x, y), Size(bw, h), CornerRadius(5f, 5f), style = Stroke(2.4f))
                        }
                    }

                    "WAVE" -> {
                        val availW = size.width - pad * 2f
                        val cy = size.height * 0.5f
                        val shadowPath = Path()
                        val mainPath = Path()
                        val pts = bins.mapIndexed { i, d ->
                            val x = pad + (i / (bins.size - 1f)) * availW
                            val dir = if (i % 2 == 0) -1f else 1f
                            val y = cy + dir * (d * size.height * 0.36f)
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
                        drawPath(mainPath, palette[0], style = Stroke(width = 5.5f, cap = StrokeCap.Round))
                        pts.forEachIndexed { i, p ->
                            drawRect(palette[i % palette.size], Offset(p.x - 6f, p.y - 6f), Size(12f, 12f))
                            drawRect(ink, Offset(p.x - 6f, p.y - 6f), Size(12f, 12f), style = Stroke(2.2f))
                        }
                    }

                    "RADIAL" -> {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val baseR = size.minDimension * 0.19f
                        val maxExt = size.minDimension * 0.26f
                        bins.forEachIndexed { i, d ->
                            val ang = (i / bins.size.toFloat()) * (2f * PI.toFloat()) + energyPhase * 0.15f
                            val r2 = baseR + d * maxExt
                            val p1 = Offset(cx + cos(ang) * baseR, cy + sin(ang) * baseR)
                            val p2 = Offset(cx + cos(ang) * r2, cy + sin(ang) * r2)
                            drawLine(ink, p1, p2, strokeWidth = 11f, cap = StrokeCap.Round)
                            drawLine(palette[i % palette.size], p1, p2, strokeWidth = 6.5f, cap = StrokeCap.Round)
                        }
                        val coreR = baseR * (0.90f + (if (isPlaying) telemetry.beatPulse * 0.18f else 0f))
                        drawCircle(ink, coreR, Offset(cx + 4f, cy + 4f))
                        drawCircle(palette[1], coreR, Offset(cx, cy))
                        drawCircle(ink, coreR, Offset(cx, cy), style = Stroke(3.2f))
                    }

                    else -> {
                        // RADAR POLYGON
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val maxR = size.minDimension * 0.40f
                        for (ring in 1..3) {
                            drawCircle(ink.copy(alpha = 0.25f), maxR * (ring / 3f), Offset(cx, cy), style = Stroke(2f))
                        }
                        val poly = Path()
                        bins.forEachIndexed { i, d ->
                            val ang = (i / bins.size.toFloat()) * (2f * PI.toFloat()) - (PI / 2.0).toFloat()
                            val rr = maxR * (0.22f + d * 0.78f)
                            val px = cx + cos(ang) * rr
                            val py = cy + sin(ang) * rr
                            if (i == 0) poly.moveTo(px, py) else poly.lineTo(px, py)
                        }
                        poly.close()
                        drawPath(poly, palette[2].copy(alpha = 0.45f))
                        drawPath(poly, ink, style = Stroke(width = 4f))
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.palette.surface)
                    .border(1.5.dp, tokens.palette.borderColor)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("BARS" to "SPECTRUM", "WAVE" to "CRT WAVE", "RADIAL" to "SUNBURST", "RADAR" to "RADAR").forEach { (id, lbl) ->
                    val sel = visMode == id
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .background(if (sel) tokens.palette.accent else tokens.palette.surface2)
                            .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(50))
                            .bouncyClick { visMode = id }
                            .padding(vertical = 7.dp)
                            .testTag("retro_d3_mode_${id.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = lbl,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.5.sp
                            ),
                            color = if (sel) tokens.palette.onAccent else tokens.palette.ink
                        )
                    }
                }
            }
        }
    }
}
