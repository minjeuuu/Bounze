package com.example.orng.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlipCameraAndroid
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.audio.AudioTelemetry
import com.example.orng.data.TrackEntity
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
private fun InStageBrutalGridPicker(
    visible: Boolean,
    title: String,
    items: List<String>,
    selectedIdx: Int,
    accentColor: Color,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.palette.surface)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = tokens.palette.ink
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFFF6B6B))
                        .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                        .bouncyClick { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close Grid", tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 4.dp)
            ) {
                itemsIndexed(items) { idx, name ->
                    val active = idx == selectedIdx
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) accentColor else tokens.palette.surface2)
                            .border(if (active) 2.2.dp else 1.4.dp, tokens.palette.ink, RoundedCornerShape(8.dp))
                            .bouncyClick {
                                onSelect(idx)
                                onDismiss()
                            }
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${String.format(Locale.US, "%02d", idx + 1)}\n$name",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                lineHeight = 11.sp,
                                fontWeight = FontWeight.Black
                            ),
                            color = if (active) Color(0xFF111111) else tokens.palette.ink,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NeoBrutalArtStudioStage(
    selectedBoardIdx: Int,
    onSelectBoard: (Int) -> Unit,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    bpm: Int,
    trackTitle: String,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val boards = remember {
        listOf(
            "Acid Smiley", "Winking Burst", "Swiss Pillars", "Bauhaus Arc",
            "De Stijl Grid", "Constructivist", "Kinetic Rings", "Op-Art Check",
            "Radial Disc", "Modular Matrix", "Brutal Wedge", "Spiral Torsion",
            "Target Study", "Split Monolith", "Dual Spools", "Phase Split",
            "Stepped Arch", "Chrono Dial", "Mirrored Fold", "Zigzag Relief",
            "Optical Tunnel", "Triad Stack", "Horizon Bands", "Quadrat Study",
            "Cassette Bot", "Vinyl Sun", "Cyber Eye", "Boombox Face",
            "Lightning Totem", "Pixel Heart"
        )
    }
    var showGridPicker by remember { mutableStateOf(false) }
    val safeIdx = selectedBoardIdx.coerceIn(0, boards.lastIndex)
    val latestTelemetry by rememberUpdatedState(telemetry)

    val bass = if (isPlaying) telemetry.bassEnergy.coerceIn(0f, 1f) else 0f
    val mid = if (isPlaying) telemetry.midEnergy.coerceIn(0f, 1f) else 0f
    val treble = if (isPlaying) telemetry.trebleEnergy.coerceIn(0f, 1f) else 0f
    val beat = if (isPlaying) telemetry.beatPulse.coerceIn(0f, 1f) else 0f

    var spinDeg by remember { mutableFloatStateOf(0f) }
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying, bpm) {
        while (isPlaying) {
            val t = latestTelemetry
            val curLoud = ((t.bassEnergy + t.midEnergy + t.trebleEnergy) / 3f).coerceIn(0.05f, 1f)
            val bps = bpm.coerceIn(60, 200) / 60f
            spinDeg = (spinDeg + 1.1f + curLoud * 3.8f + t.beatPulse * 2.0f) % 360f
            phase += 0.016f * bps * (0.4f + curLoud * 1.6f) * (2f * PI.toFloat())
            delay(16L)
        }
    }

    val beatScale = if (isPlaying) (1f + bass * 0.16f + beat * 0.10f) else 1f
    val balanceShift = if (isPlaying) ((telemetry.leftVu - telemetry.rightVu) * 24f) else 0f

    Box(modifier = modifier.padding(end = 5.dp, bottom = 5.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 5.dp, y = 5.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(tokens.palette.ink)
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(18.dp))
                .background(tokens.palette.surface)
                .border(2.6.dp, tokens.palette.ink, RoundedCornerShape(18.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFFFD84D))
                    .border(1.5.dp, Color(0xFF111111))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${String.format(Locale.US, "%02d", safeIdx + 1)}/${boards.size} · ${boards[safeIdx].uppercase(Locale.US)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                    color = Color(0xFF111111),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White)
                            .border(1.5.dp, Color(0xFF111111), RoundedCornerShape(6.dp))
                            .bouncyClick { onSelectBoard((safeIdx - 1 + boards.size) % boards.size) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous board", tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF111111))
                            .bouncyClick { showGridPicker = !showGridPicker }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.GridView, null, tint = Color(0xFFCCFF00), modifier = Modifier.size(11.dp))
                        Text(
                            "ALL ${boards.size}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                            color = Color(0xFFCCFF00)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White)
                            .border(1.5.dp, Color(0xFF111111), RoundedCornerShape(6.dp))
                            .bouncyClick { onSelectBoard((safeIdx + 1) % boards.size) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Next board", tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                    }
                }
            }

            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(if (safeIdx % 2 == 0) Color(0xFFF7F4EC) else Color(0xFF121318))
                        .clickable { onSelectBoard((safeIdx + 1) % boards.size) }
                ) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    val r = size.minDimension * 0.28f * beatScale
                    val ink = Color(0xFF111111)
                    val lineCol = if (safeIdx % 2 == 0) ink else Color(0xFFF7F4EC)
                    val stroke = Stroke(width = 4.5f, cap = StrokeCap.Butt)
                    val swissRed = Color(0xFFE63946)
                    val acidLime = Color(0xFFCCFF00)
                    val cobalt = Color(0xFF2B59C3)
                    val ochre = Color(0xFFFFD84D)
                    val cyan = Color(0xFF7CD4FF)
                    val pink = Color(0xFFFF9DE2)
                    val lilac = Color(0xFFC7B8FF)

                    when (safeIdx) {
                        0 -> {
                            val orbitR = r * 1.48f
                            val orbitColors = listOf(pink, cyan, ochre, swissRed, lilac, acidLime)
                            for (i in 0 until 6) {
                                val ang = (spinDeg + i * 60f) * (PI / 180f).toFloat()
                                val ox = cx + cos(ang) * orbitR
                                val oy = cy + sin(ang) * orbitR
                                val sz = r * (0.24f + (if (i % 2 == 0) treble else bass) * 0.14f)
                                rotate(spinDeg * (if (i % 2 == 0) 1.5f else -1.5f), Offset(ox, oy)) {
                                    when (i % 3) {
                                        0 -> {
                                            val star = Path().apply {
                                                moveTo(ox, oy - sz)
                                                lineTo(ox + sz * 0.32f, oy - sz * 0.32f)
                                                lineTo(ox + sz, oy)
                                                lineTo(ox + sz * 0.32f, oy + sz * 0.32f)
                                                lineTo(ox, oy + sz)
                                                lineTo(ox - sz * 0.32f, oy + sz * 0.32f)
                                                lineTo(ox - sz, oy)
                                                lineTo(ox - sz * 0.32f, oy - sz * 0.32f)
                                                close()
                                            }
                                            drawPath(star, orbitColors[i])
                                            drawPath(star, ink, style = Stroke(3.2f))
                                        }
                                        1 -> {
                                            drawRect(orbitColors[i], Offset(ox - sz * 0.7f, oy - sz * 0.7f), Size(sz * 1.4f, sz * 1.4f))
                                            drawRect(ink, Offset(ox - sz * 0.7f, oy - sz * 0.7f), Size(sz * 1.4f, sz * 1.4f), style = Stroke(3.2f))
                                        }
                                        else -> {
                                            drawCircle(orbitColors[i], sz * 0.72f, Offset(ox, oy))
                                            drawCircle(ink, sz * 0.72f, Offset(ox, oy), style = Stroke(3.2f))
                                        }
                                    }
                                }
                            }
                            drawCircle(ink, r * 0.96f, Offset(cx + 8f, cy + 8f))
                            drawCircle(acidLime, r * 0.96f, Offset(cx, cy))
                            drawCircle(ink, r * 0.96f, Offset(cx, cy), style = Stroke(6f))
                            drawOval(ink, Offset(cx - r * 0.38f, cy - r * 0.34f), Size(r * 0.18f, r * 0.30f))
                            if (beat > 0.55f) {
                                val wink = Path().apply {
                                    moveTo(cx + r * 0.16f, cy - r * 0.22f)
                                    lineTo(cx + r * 0.42f, cy - r * 0.16f)
                                    lineTo(cx + r * 0.16f, cy - r * 0.08f)
                                }
                                drawPath(wink, ink, style = Stroke(6f, cap = StrokeCap.Round))
                            } else {
                                drawOval(ink, Offset(cx + r * 0.20f, cy - r * 0.34f), Size(r * 0.18f, r * 0.30f))
                            }
                            drawRoundRect(pink, Offset(cx - r * 0.62f, cy + r * 0.02f), Size(r * 0.24f, r * 0.13f), CornerRadius(6f, 6f))
                            drawRoundRect(pink, Offset(cx + r * 0.38f, cy + r * 0.02f), Size(r * 0.24f, r * 0.13f), CornerRadius(6f, 6f))
                            drawArc(
                                color = ink,
                                startAngle = 20f,
                                sweepAngle = 140f,
                                useCenter = false,
                                topLeft = Offset(cx - r * 0.48f, cy - r * 0.18f),
                                size = Size(r * 0.96f, r * 0.72f),
                                style = Stroke(width = 7f, cap = StrokeCap.Round)
                            )
                        }
                        1 -> {
                            rotate(spinDeg * 0.65f, Offset(cx, cy)) {
                                val spikes = 12
                                val outer = r * 1.42f
                                val inner = r * 1.04f
                                val burst = Path()
                                for (i in 0 until spikes * 2) {
                                    val rad = if (i % 2 == 0) outer else inner
                                    val a = (i * PI / spikes).toFloat()
                                    val px = cx + cos(a) * rad
                                    val py = cy + sin(a) * rad
                                    if (i == 0) burst.moveTo(px, py) else burst.lineTo(px, py)
                                }
                                burst.close()
                                drawPath(burst, pink)
                                drawPath(burst, Color.White, style = Stroke(4f))
                            }
                            drawCircle(ochre, r * 0.78f, Offset(cx, cy))
                            drawCircle(ink, r * 0.78f, Offset(cx, cy), style = Stroke(5.5f))
                            drawCircle(ink, r * 0.11f, Offset(cx - r * 0.24f, cy - r * 0.14f))
                            drawLine(ink, Offset(cx + r * 0.12f, cy - r * 0.14f), Offset(cx + r * 0.36f, cy - r * 0.14f), strokeWidth = 6f, cap = StrokeCap.Round)
                            drawArc(ink, 18f, 144f, false, Offset(cx - r * 0.34f, cy - r * 0.08f), Size(r * 0.68f, r * 0.52f), style = Stroke(6f, cap = StrokeCap.Round))
                        }
                        2 -> {
                            val cols = 10
                            val pad = size.width * 0.08f
                            val bw = (size.width - pad * 2f) / cols
                            for (i in 0 until cols) {
                                val band = when (i % 3) { 0 -> bass; 1 -> mid; else -> treble }
                                val h = size.height * (0.18f + band * 0.58f)
                                val col = when (i % 4) { 0 -> ink; 1 -> swissRed; 2 -> ochre; else -> cobalt }
                                drawRect(col, Offset(pad + i * bw + 4f, size.height - h), Size(bw - 8f, h))
                                drawRect(ink, Offset(pad + i * bw + 4f, size.height - h), Size(bw - 8f, h), style = Stroke(3f))
                            }
                            drawLine(ink, Offset(pad, cy), Offset(size.width - pad, cy), strokeWidth = 3f)
                        }
                        3 -> {
                            drawArc(acidLime, 180f, 90f, true, Offset(cx - r * 1.4f, cy - r * 1.4f), Size(r * 2.8f, r * 2.8f))
                            drawArc(swissRed, 0f, 90f, true, Offset(cx - r * 1.4f, cy - r * 1.4f), Size(r * 2.8f, r * 2.8f))
                            drawCircle(cobalt, r * 0.65f, Offset(cx + balanceShift, cy))
                            drawLine(lineCol, Offset(0f, cy), Offset(size.width, cy), strokeWidth = 3.5f)
                            drawLine(lineCol, Offset(cx, 0f), Offset(cx, size.height), strokeWidth = 3.5f)
                        }
                        4 -> {
                            val vx = size.width * (0.34f + bass * 0.08f)
                            val hy = size.height * (0.42f + mid * 0.08f)
                            drawRect(swissRed, Offset.Zero, Size(vx, hy))
                            drawRect(ochre, Offset(vx, hy), Size(size.width - vx, size.height - hy))
                            drawRect(cobalt, Offset(0f, hy), Size(vx * 0.5f, size.height - hy))
                            drawLine(ink, Offset(vx, 0f), Offset(vx, size.height), strokeWidth = 8f)
                            drawLine(ink, Offset(0f, hy), Offset(size.width, hy), strokeWidth = 8f)
                            drawLine(ink, Offset(vx * 0.5f, hy), Offset(vx * 0.5f, size.height), strokeWidth = 6f)
                        }
                        5 -> {
                            drawCircle(acidLime, r * 1.05f, Offset(cx - r * 0.25f, cy))
                            val wedge = Path().apply {
                                moveTo(cx - r * 1.4f, cy + r * 0.9f)
                                lineTo(cx + r * 1.35f, cy - r * 0.85f)
                                lineTo(cx + r * 1.15f, cy + r * 0.15f)
                                close()
                            }
                            drawPath(wedge, swissRed)
                            drawPath(wedge, lineCol, style = stroke)
                        }
                        6 -> {
                            for (i in 6 downTo 1) {
                                val rr = r * (i / 4.2f)
                                val shift = (6 - i) * balanceShift * 0.28f
                                drawCircle(if (i % 2 == 0) ink else ochre, rr, Offset(cx + shift, cy), style = Stroke(width = 6f + bass * 4f))
                            }
                            drawCircle(swissRed, r * 0.25f, Offset(cx, cy))
                        }
                        7 -> {
                            val cols = 6; val rows = 4
                            val cw = size.width / cols; val ch = size.height / rows
                            for (c in 0 until cols) for (rr in 0 until rows) {
                                val on = (c + rr) % 2 == 0
                                val p = if (isPlaying) (0.72f + (if (on) bass else treble) * 0.28f) else 0.84f
                                drawRect(
                                    color = if (on) acidLime else Color(0xFF232530),
                                    topLeft = Offset(c * cw + cw * (1f - p) * 0.5f, rr * ch + ch * (1f - p) * 0.5f),
                                    size = Size(cw * p, ch * p)
                                )
                            }
                        }
                        8 -> {
                            val cols = listOf(ink, ochre, cobalt, swissRed, acidLime, ink)
                            for (i in 6 downTo 1) {
                                val rr = r * (i / 4f) * (1f + treble * 0.14f)
                                drawCircle(cols[i % cols.size], rr, Offset(cx, cy))
                                drawCircle(ink, rr, Offset(cx, cy), style = Stroke(3.5f))
                            }
                        }
                        9 -> {
                            val n = 5
                            val cell = minOf(size.width, size.height) * 0.15f
                            val startX = cx - (n * cell) * 0.5f
                            val startY = cy - (n * cell) * 0.5f
                            for (gx in 0 until n) for (gy in 0 until n) {
                                val active = ((gx + gy) % 2 == 0)
                                val pad = if (active) cell * (0.12f - bass * 0.06f) else cell * 0.24f
                                drawRect(
                                    color = if (active) acidLime else cyan,
                                    topLeft = Offset(startX + gx * cell + pad, startY + gy * cell + pad),
                                    size = Size(cell - pad * 2f, cell - pad * 2f)
                                )
                            }
                        }
                        10 -> {
                            for (i in 0..4) {
                                val sc = 1.4f - i * 0.24f
                                val yOff = if (isPlaying) -bass * 16f * (i / 4f) else 0f
                                val p = Path().apply {
                                    moveTo(cx, cy - r * sc + yOff)
                                    lineTo(cx - r * sc, cy + r * 0.9f + yOff)
                                    lineTo(cx + r * sc, cy + r * 0.9f + yOff)
                                    close()
                                }
                                drawPath(p, if (i % 2 == 0) cobalt else ochre)
                                drawPath(p, ink, style = Stroke(4f))
                            }
                        }
                        11 -> {
                            rotate(spinDeg, Offset(cx, cy)) {
                                val spiral = Path()
                                for (i in 0..72) {
                                    val t = i * 0.32f; val rad = i * (r / 42f)
                                    val px = cx + cos(t) * rad; val py = cy + sin(t) * rad
                                    if (i == 0) spiral.moveTo(px, py) else spiral.lineTo(px, py)
                                }
                                drawPath(spiral, acidLime, style = Stroke(width = 7f + bass * 7f, cap = StrokeCap.Butt))
                            }
                        }
                        12 -> {
                            listOf(swissRed to 1.3f, ochre to 0.92f, cobalt to 0.56f, ink to 0.24f).forEach { (col, mult) ->
                                drawCircle(col, r * mult, Offset(cx, cy))
                                drawCircle(ink, r * mult, Offset(cx, cy), style = Stroke(4f))
                            }
                        }
                        13 -> {
                            val w = r * 0.85f
                            val h = r * 1.9f
                            drawRect(acidLime, Offset(cx - w - 8f + balanceShift, cy - h * 0.5f), Size(w, h))
                            drawRect(cyan, Offset(cx + 8f - balanceShift, cy - h * 0.5f), Size(w, h))
                            drawLine(Color.White, Offset(cx, cy - h * 0.55f), Offset(cx, cy + h * 0.55f), strokeWidth = 4f)
                        }
                        14 -> {
                            val w = r * 2.3f; val h = r * 1.45f
                            drawRect(ochre, Offset(cx - w * 0.5f, cy - h * 0.5f), Size(w, h))
                            drawRect(ink, Offset(cx - w * 0.5f, cy - h * 0.5f), Size(w, h), style = stroke)
                            drawRect(ink, Offset(cx - w * 0.34f, cy - h * 0.22f), Size(w * 0.68f, h * 0.44f))
                            listOf(cx - w * 0.17f, cx + w * 0.17f).forEach { sx ->
                                rotate(spinDeg, Offset(sx, cy)) {
                                    drawCircle(acidLime, r * 0.20f, Offset(sx, cy))
                                    drawLine(ink, Offset(sx - r * 0.16f, cy), Offset(sx + r * 0.16f, cy), strokeWidth = 4f)
                                }
                            }
                        }
                        15 -> {
                            rotate(spinDeg, Offset(cx, cy)) {
                                drawCircle(acidLime, r * 1.15f, Offset(cx, cy))
                                drawArc(Color(0xFF1F2230), -90f, 180f, true, Offset(cx - r * 1.15f, cy - r * 1.15f), Size(r * 2.3f, r * 2.3f))
                                drawCircle(Color.White, r * 1.15f, Offset(cx, cy), style = stroke)
                                drawLine(Color.White, Offset(cx, cy - r * 1.15f), Offset(cx, cy + r * 1.15f), strokeWidth = 3f)
                            }
                        }
                        16 -> {
                            for (i in 0..3) {
                                val aw = r * (2.2f - i * 0.42f)
                                val ah = r * (1.8f - i * 0.30f)
                                drawRoundRect(
                                    color = if (i % 2 == 0) ink else ochre,
                                    topLeft = Offset(cx - aw * 0.5f, cy + r * 0.9f - ah),
                                    size = Size(aw, ah),
                                    cornerRadius = CornerRadius(aw * 0.5f, aw * 0.5f)
                                )
                            }
                        }
                        17 -> {
                            drawCircle(Color(0xFF1B1D26), r * 1.15f, Offset(cx, cy))
                            drawCircle(Color.White, r * 1.15f, Offset(cx, cy), style = Stroke(4f))
                            for (t in 0 until 12) {
                                val a = (t * 30f) * (PI / 180f).toFloat()
                                drawLine(
                                    Color.White,
                                    Offset(cx + cos(a) * r * 0.92f, cy + sin(a) * r * 0.92f),
                                    Offset(cx + cos(a) * r * 1.08f, cy + sin(a) * r * 1.08f),
                                    strokeWidth = if (t % 3 == 0) 5f else 2.5f
                                )
                            }
                            val mAng = spinDeg * (PI / 180f).toFloat()
                            drawLine(acidLime, Offset(cx, cy), Offset(cx + cos(mAng) * r * 0.82f, cy + sin(mAng) * r * 0.82f), strokeWidth = 6f, cap = StrokeCap.Butt)
                            drawCircle(swissRed, 8f, Offset(cx, cy))
                        }
                        18 -> {
                            val open = 0.55f + bass * 0.45f
                            val leftPlane = Path().apply {
                                moveTo(cx, cy - r * 0.9f)
                                lineTo(cx - r * 1.4f * open, cy - r * 0.4f)
                                lineTo(cx - r * 1.1f * open, cy + r * 0.8f)
                                lineTo(cx, cy + r * 0.4f)
                                close()
                            }
                            val rightPlane = Path().apply {
                                moveTo(cx, cy - r * 0.9f)
                                lineTo(cx + r * 1.4f * open, cy - r * 0.4f)
                                lineTo(cx + r * 1.1f * open, cy + r * 0.8f)
                                lineTo(cx, cy + r * 0.4f)
                                close()
                            }
                            drawPath(leftPlane, cobalt)
                            drawPath(rightPlane, ochre)
                            drawPath(leftPlane, ink, style = stroke)
                            drawPath(rightPlane, ink, style = stroke)
                        }
                        19 -> {
                            for (row in -2..2) {
                                val y = cy + row * (r * 0.36f)
                                val p = Path().apply {
                                    moveTo(cx - r * 1.3f, y + 18f)
                                    lineTo(cx - r * 0.65f, y - 18f)
                                    lineTo(cx, y + 18f)
                                    lineTo(cx + r * 0.65f, y - 18f)
                                    lineTo(cx + r * 1.3f, y + 18f)
                                }
                                drawPath(p, if (row % 2 == 0) acidLime else cyan, style = Stroke(width = 10f + bass * 4f))
                            }
                        }
                        20 -> {
                            val layers = 7
                            val cols = listOf(ink, ochre, cobalt, swissRed, acidLime)
                            for (i in layers downTo 1) {
                                val sc = (i / layers.toFloat()) * (1.55f + bass * 0.3f)
                                val side = r * sc
                                rotate(i * 10f + spinDeg * 0.35f, Offset(cx, cy)) {
                                    drawRect(cols[i % cols.size], Offset(cx - side, cy - side), Size(side * 2f, side * 2f))
                                    drawRect(ink, Offset(cx - side, cy - side), Size(side * 2f, side * 2f), style = Stroke(3.5f))
                                }
                            }
                        }
                        21 -> {
                            drawCircle(swissRed, r * 0.52f, Offset(cx - r * 0.85f, cy))
                            drawRect(ochre, Offset(cx - r * 0.48f, cy - r * 0.48f), Size(r * 0.96f, r * 0.96f))
                            val tri = Path().apply {
                                moveTo(cx + r * 0.85f, cy - r * 0.52f)
                                lineTo(cx + r * 0.35f, cy + r * 0.52f)
                                lineTo(cx + r * 1.35f, cy + r * 0.52f)
                                close()
                            }
                            drawPath(tri, acidLime)
                        }
                        22 -> {
                            for (s in 0..7) {
                                val y = size.height * (0.14f + s * 0.095f)
                                val h = (4f + s * 3.5f + bass * 5f)
                                drawRect(if (s % 2 == 0) ink else swissRed, Offset(size.width * 0.12f, y), Size(size.width * 0.76f, h))
                            }
                        }
                        23 -> {
                            val hw = size.width * 0.5f; val hh = size.height * 0.5f
                            drawRect(acidLime, Offset(0f, 0f), Size(hw, hh))
                            drawRect(cobalt, Offset(hw, 0f), Size(hw, hh))
                            drawRect(swissRed, Offset(0f, hh), Size(hw, hh))
                            drawRect(ochre, Offset(hw, hh), Size(hw, hh))
                            drawCircle(ink, r * 0.42f * beatScale, Offset(hw * 0.5f, hh * 0.5f))
                            drawRect(Color.White, Offset(hw * 1.25f, hh * 0.28f), Size(r * 0.68f, r * 0.68f * beatScale))
                            drawCircle(Color.White, r * 0.38f * (1f + mid * 0.25f), Offset(hw * 0.5f, hh * 1.5f))
                            drawCircle(ink, r * 0.38f, Offset(hw * 1.5f, hh * 1.5f), style = Stroke(7f))
                        }
                        // 25. Cassette Bot (Cartoon tape character with spinning reel eyes)
                        24 -> {
                            val bw = r * 2.1f; val bh = r * 1.45f
                            val tl = Offset(cx - bw * 0.5f, cy - bh * 0.5f)
                            drawRoundRect(ink, tl + Offset(8f, 8f), Size(bw, bh), CornerRadius(20f, 20f))
                            drawRoundRect(cyan, tl, Size(bw, bh), CornerRadius(20f, 20f))
                            drawRoundRect(ink, tl, Size(bw, bh), CornerRadius(20f, 20f), style = Stroke(6f))
                            drawRoundRect(Color.White, Offset(cx - bw * 0.40f, cy - bh * 0.34f), Size(bw * 0.80f, bh * 0.46f), CornerRadius(10f, 10f))
                            drawRoundRect(ink, Offset(cx - bw * 0.40f, cy - bh * 0.34f), Size(bw * 0.80f, bh * 0.46f), CornerRadius(10f, 10f), style = Stroke(4.5f))
                            listOf(cx - bw * 0.20f, cx + bw * 0.20f).forEach { ex ->
                                val eyeC = Offset(ex, cy - bh * 0.11f)
                                rotate(spinDeg, eyeC) {
                                    drawCircle(ink, r * 0.20f, eyeC)
                                    drawCircle(acidLime, r * 0.11f, eyeC)
                                    drawLine(ink, Offset(ex - r * 0.14f, eyeC.y), Offset(ex + r * 0.14f, eyeC.y), strokeWidth = 3.5f)
                                }
                            }
                            drawArc(ink, 15f, 150f, false, Offset(cx - r * 0.42f, cy + bh * 0.14f), Size(r * 0.84f, r * 0.38f), style = Stroke(6f, cap = StrokeCap.Round))
                        }
                        // 26. Vinyl Sun (Spinning LP with radiating brutalist rays)
                        25 -> {
                            rotate(spinDeg * 0.5f, Offset(cx, cy)) {
                                for (i in 0 until 12) {
                                    val a = (i * 30f) * (PI / 180f).toFloat()
                                    val inner = r * 1.05f
                                    val outer = r * (1.38f + (if (i % 2 == 0) bass else treble) * 0.25f)
                                    drawLine(if (i % 2 == 0) acidLime else ochre, Offset(cx + cos(a) * inner, cy + sin(a) * inner), Offset(cx + cos(a) * outer, cy + sin(a) * outer), strokeWidth = 8f, cap = StrokeCap.Round)
                                }
                            }
                            drawCircle(Color(0xFF1F212B), r * 0.96f, Offset(cx, cy))
                            drawCircle(Color.White, r * 0.96f, Offset(cx, cy), style = Stroke(4.5f))
                            drawCircle(Color.White.copy(alpha = 0.22f), r * 0.70f, Offset(cx, cy), style = Stroke(2.5f))
                            drawCircle(pink, r * 0.42f, Offset(cx, cy))
                            drawCircle(ink, r * 0.12f, Offset(cx, cy))
                        }
                        // 27. Cyber Eye (Wide-open geometric eye tracking stereo balance)
                        26 -> {
                            val eyePath = Path().apply {
                                moveTo(cx - r * 1.45f, cy)
                                quadraticTo(cx, cy - r * 1.1f, cx + r * 1.45f, cy)
                                quadraticTo(cx, cy + r * 1.1f, cx - r * 1.45f, cy)
                                close()
                            }
                            drawPath(eyePath, Color.White)
                            drawPath(eyePath, ink, style = Stroke(6.5f))
                            val pupilC = Offset(cx + balanceShift * 1.4f, cy)
                            drawCircle(cobalt, r * 0.54f, pupilC)
                            drawCircle(ink, r * 0.54f, pupilC, style = Stroke(5f))
                            drawCircle(ink, r * (0.24f + bass * 0.10f), pupilC)
                            drawCircle(acidLime, r * 0.09f, pupilC + Offset(-r * 0.14f, -r * 0.14f))
                        }
                        // 28. Boombox Face (Cartoon woofer eyes + EQ mouth)
                        27 -> {
                            val bw = r * 2.25f; val bh = r * 1.45f
                            val tl = Offset(cx - bw * 0.5f, cy - bh * 0.5f)
                            drawRoundRect(lilac, tl, Size(bw, bh), CornerRadius(18f, 18f))
                            drawRoundRect(Color.White, tl, Size(bw, bh), CornerRadius(18f, 18f), style = Stroke(5f))
                            listOf(cx - bw * 0.28f, cx + bw * 0.28f).forEach { wx ->
                                val wR = r * (0.38f + bass * 0.09f)
                                drawCircle(ink, wR, Offset(wx, cy - bh * 0.06f))
                                drawCircle(acidLime, wR * 0.56f, Offset(wx, cy - bh * 0.06f), style = Stroke(5f))
                                drawCircle(pink, wR * 0.24f, Offset(wx, cy - bh * 0.06f))
                            }
                            for (b in -2..2) {
                                val mh = r * (0.14f + (if (b % 2 == 0) mid else treble) * 0.22f)
                                drawRect(acidLime, Offset(cx + b * 14f - 5f, cy + bh * 0.24f - mh * 0.5f), Size(10f, mh))
                            }
                        }
                        // 29. Lightning Totem (Triple stacked Neo-Brutalist bolts)
                        28 -> {
                            listOf(-r * 0.9f to cyan, 0f to acidLime, r * 0.9f to pink).forEachIndexed { i, (dx, col) ->
                                val sc = if (i == 1) 1.15f else 0.85f
                                val bx = cx + dx
                                val bolt = Path().apply {
                                    moveTo(bx + r * 0.18f * sc, cy - r * 1.0f * sc)
                                    lineTo(bx - r * 0.45f * sc, cy + r * 0.06f * sc)
                                    lineTo(bx + r * 0.06f * sc, cy + r * 0.06f * sc)
                                    lineTo(bx - r * 0.18f * sc, cy + r * 1.0f * sc)
                                    lineTo(bx + r * 0.45f * sc, cy - r * 0.06f * sc)
                                    lineTo(bx - r * 0.06f * sc, cy - r * 0.06f * sc)
                                    close()
                                }
                                drawPath(bolt, col)
                                drawPath(bolt, ink, style = Stroke(5f))
                            }
                        }
                        // 30. Pixel Heart (8-bit stepped heart pulsing with beat)
                        else -> {
                            val grid = listOf(
                                "01100110",
                                "11111111",
                                "11111111",
                                "11111111",
                                "01111110",
                                "00111100",
                                "00011000"
                            )
                            val cell = (r * 0.30f) * (0.92f + beat * 0.18f)
                            val startX = cx - (8 * cell) * 0.5f
                            val startY = cy - (7 * cell) * 0.5f
                            grid.forEachIndexed { rowIdx, rowStr ->
                                rowStr.forEachIndexed { colIdx, ch ->
                                    if (ch == '1') {
                                        val px = startX + colIdx * cell
                                        val py = startY + rowIdx * cell
                                        val col = if (rowIdx <= 1) pink else swissRed
                                        drawRect(col, Offset(px, py), Size(cell - 2f, cell - 2f))
                                        drawRect(Color.White, Offset(px, py), Size(cell - 2f, cell - 2f), style = Stroke(2f))
                                    }
                                }
                            }
                        }
                    }
                }

                InStageBrutalGridPicker(
                    visible = showGridPicker,
                    title = "NEO-BRUTAL ART (${boards.size})",
                    items = boards,
                    selectedIdx = safeIdx,
                    accentColor = Color(0xFFFFD84D),
                    onSelect = onSelectBoard,
                    onDismiss = { showGridPicker = false }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.palette.surface)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${if (isPlaying) "$bpm BPM" else "PAUSED"} · $trackTitle",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                    color = tokens.palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "TAP TO NEXT",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                    color = tokens.palette.accent
                )
            }
        }
    }
}

@Composable
fun NeoBrutalCanvasVisualizerStage(
    selectedStyleIdx: Int,
    onSelectStyle: (Int) -> Unit,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    bpm: Int,
    trackTitle: String,
    onOpenTuner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val styles = remember {
        listOf(
            "Swiss EQ", "Acid Scope", "Halftone", "Barcode",
            "Iso Towers", "Radial", "CRT Lines", "Orbit",
            "Riso Dots", "Shockwave", "Glitch Grid", "Dual Ribbon",
            "Mirror EQ", "Circular EQ", "DNA Helix", "Matrix Rain",
            "Lissajous", "Horizon Grid", "LED VU Stack", "Poly Morph",
            "Mountain Wave", "Laser Fan", "EKG Pulse", "Checker Warp"
        )
    }
    var showGridPicker by remember { mutableStateOf(false) }
    val safeIdx = selectedStyleIdx.coerceIn(0, styles.lastIndex)
    val bass = if (isPlaying) telemetry.bassEnergy.coerceIn(0f, 1f) else 0f
    val mid = if (isPlaying) telemetry.midEnergy.coerceIn(0f, 1f) else 0f
    val treble = if (isPlaying) telemetry.trebleEnergy.coerceIn(0f, 1f) else 0f
    val beat = if (isPlaying) telemetry.beatPulse.coerceIn(0f, 1f) else 0f
    val loudness = ((bass + mid + treble) / 3f).coerceIn(0f, 1f)

    val energyHistory = remember { mutableStateListOf<Float>().apply { repeat(48) { add(0f) } } }
    val bassHistory = remember { mutableStateListOf<Float>().apply { repeat(48) { add(0f) } } }
    val trebleHistory = remember { mutableStateListOf<Float>().apply { repeat(48) { add(0f) } } }
    var audioAngle by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, telemetry.bassEnergy, telemetry.midEnergy, telemetry.trebleEnergy, telemetry.beatPulse) {
        if (isPlaying) {
            val sampleLoud = ((telemetry.bassEnergy + telemetry.midEnergy + telemetry.trebleEnergy) / 3f).coerceIn(0f, 1f)
            val signedWave = ((telemetry.leftVu - telemetry.rightVu) * 0.6f + (telemetry.bassEnergy - telemetry.trebleEnergy) * 0.8f).coerceIn(-1f, 1f)
            energyHistory.removeAt(0)
            energyHistory.add(sampleLoud)
            bassHistory.removeAt(0)
            bassHistory.add(telemetry.bassEnergy.coerceIn(0f, 1f))
            trebleHistory.removeAt(0)
            trebleHistory.add(signedWave)
            audioAngle = (audioAngle + sampleLoud * 9f + telemetry.beatPulse * 6f) % 360f
        }
    }

    fun bandAt(index: Int, total: Int): Float {
        if (!isPlaying) return 0.04f
        val frac = index.toFloat() / (total - 1).coerceAtLeast(1)
        val histVal = energyHistory.getOrElse((frac * (energyHistory.size - 1)).toInt()) { loudness }
        val liveBand = when {
            frac < 0.33f -> bass * 0.72f + histVal * 0.28f
            frac < 0.66f -> mid * 0.72f + histVal * 0.28f
            else -> treble * 0.72f + histVal * 0.28f
        }
        return (liveBand + beat * 0.16f).coerceIn(0.04f, 1f)
    }

    Box(modifier = modifier.padding(end = 5.dp, bottom = 5.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 5.dp, y = 5.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(tokens.palette.ink)
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF101016))
                .border(2.6.dp, tokens.palette.ink, RoundedCornerShape(18.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFCCFF00))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "FX ${String.format(Locale.US, "%02d", safeIdx + 1)}/24 · ${styles[safeIdx].uppercase(Locale.US)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                    color = Color(0xFF111111),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White)
                            .border(1.4.dp, Color(0xFF111111), RoundedCornerShape(6.dp))
                            .bouncyClick { onSelectStyle((safeIdx - 1 + styles.size) % styles.size) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous FX", tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF111111))
                            .bouncyClick { showGridPicker = !showGridPicker }
                            .padding(horizontal = 7.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Rounded.GridView, null, tint = Color(0xFFCCFF00), modifier = Modifier.size(11.dp))
                        Text("FX", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp), color = Color(0xFFCCFF00))
                    }
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White)
                            .border(1.4.dp, Color(0xFF111111), RoundedCornerShape(6.dp))
                            .bouncyClick { onSelectStyle((safeIdx + 1) % styles.size) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Next FX", tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFFF9DE2))
                            .border(1.4.dp, Color(0xFF111111), RoundedCornerShape(6.dp))
                            .bouncyClick { onOpenTuner() }
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                    ) {
                        Text("TUNE", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp), color = Color(0xFF111111))
                    }
                }
            }

            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { onSelectStyle((safeIdx + 1) % styles.size) }
                ) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val palette = listOf(Color(0xFFCCFF00), Color(0xFFFF9DE2), Color(0xFF7CD4FF), Color(0xFFFFD84D), Color(0xFFC7B8FF))

                    when (safeIdx) {
                        0 -> {
                            val cols = 16; val cw = size.width / cols
                            for (i in 0 until cols) {
                                val h = (size.height * 0.88f * bandAt(i, cols)).coerceIn(8f, size.height * 0.92f)
                                drawRect(palette[i % palette.size], Offset(i * cw + 3f, size.height - h), Size(cw - 6f, h))
                                drawRect(Color(0xFF111111), Offset(i * cw + 3f, size.height - h), Size(cw - 6f, h), style = Stroke(3f))
                            }
                        }
                        1 -> {
                            val path = Path()
                            for (i in trebleHistory.indices) {
                                val x = (i.toFloat() / (trebleHistory.size - 1)) * size.width
                                val y = cy + trebleHistory[i] * (size.height * 0.42f)
                                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }
                            drawPath(path, Color(0xFFCCFF00), style = Stroke(width = 7f, cap = StrokeCap.Round))
                        }
                        2 -> {
                            val cols = 9; val rows = 6
                            val dx = size.width / (cols + 1); val dy = size.height / (rows + 1)
                            for (c in 1..cols) for (r in 1..rows) {
                                val b = bandAt(c - 1, cols)
                                val rad = (minOf(dx, dy) * 0.16f) * (0.6f + b * 2.0f)
                                drawCircle(palette[(c + r) % palette.size], rad, Offset(c * dx, r * dy))
                            }
                        }
                        3 -> {
                            val bars = 26; val step = size.width / bars
                            for (i in 0 until bars) {
                                val b = bandAt(i, bars)
                                val w = step * (0.18f + b * 0.72f)
                                drawRect(if (i % 3 == 0) Color(0xFFCCFF00) else Color.White, Offset(i * step, size.height * (0.5f - b * 0.4f)), Size(w, size.height * (0.12f + b * 0.72f)))
                            }
                        }
                        4 -> {
                            val count = 10; val step = size.width / (count + 1)
                            for (i in 0 until count) {
                                val h = size.height * (0.08f + bandAt(i, count) * 0.80f)
                                drawRect(palette[i % palette.size], Offset((i + 0.5f) * step, size.height - h - 12f), Size(step * 0.72f, h))
                            }
                        }
                        5 -> {
                            val spokes = 24
                            for (i in 0 until spokes) {
                                val ang = (i * 2f * PI / spokes).toFloat() + audioAngle * (PI / 180f).toFloat()
                                val len = size.minDimension * (0.12f + bandAt(i, spokes) * 0.36f)
                                drawLine(palette[i % palette.size], Offset(cx, cy), Offset(cx + cos(ang) * len, cy + sin(ang) * len), strokeWidth = 7f, cap = StrokeCap.Round)
                            }
                        }
                        6 -> {
                            val lines = 16; val dy = size.height / lines
                            for (i in 0 until lines) {
                                val y = i * dy + dy / 2f
                                val w = size.width * (0.12f + bandAt(i, lines) * 0.84f)
                                drawLine(if (i % 2 == 0) Color(0xFF4BE3B0) else Color(0xFFCCFF00), Offset(cx - w / 2f, y), Offset(cx + w / 2f, y), strokeWidth = 6f)
                            }
                        }
                        7 -> {
                            for (ring in 1..4) {
                                val rr = size.minDimension * 0.10f * ring
                                drawCircle(Color.White.copy(alpha = 0.25f), rr, Offset(cx, cy), style = Stroke(3f))
                                val ang = (audioAngle * (0.6f + ring * 0.25f)) * (PI / 180f).toFloat()
                                drawCircle(palette[ring % palette.size], 10f + bass * 16f, Offset(cx + cos(ang) * rr, cy + sin(ang) * rr))
                            }
                        }
                        8 -> {
                            for (i in 0 until 20) {
                                val ang = i * 0.65f + audioAngle * 0.02f
                                val rad = (size.minDimension * 0.38f) * ((i + 1) / 20f) * (0.7f + loudness * 0.35f)
                                drawCircle(palette[i % palette.size], 6f + bandAt(i, 20) * 14f, Offset(cx + cos(ang) * rad, cy + sin(ang) * rad))
                            }
                        }
                        9 -> {
                            for (i in 1..5) {
                                val hist = bassHistory.getOrElse(bassHistory.size - i * 4) { bass }
                                val rr = size.minDimension * 0.085f * i * (0.85f + hist * 0.45f)
                                drawCircle(palette[i % palette.size], rr, Offset(cx, cy), style = Stroke(width = 5f + hist * 6f))
                            }
                        }
                        10 -> {
                            val cols = 6; val rows = 4; val cw = size.width / cols; val ch = size.height / rows
                            for (c in 0 until cols) for (r in 0 until rows) {
                                val shift = (telemetry.leftVu - telemetry.rightVu) * 26f * (if (r % 2 == 0) 1f else -1f)
                                if ((c + r) % 2 == 0) drawRect(palette[(c * 2 + r) % palette.size], Offset(c * cw + shift, r * ch + 4f), Size(cw - 8f, ch - 8f))
                            }
                        }
                        11 -> {
                            val p1 = Path(); val p2 = Path()
                            for (i in energyHistory.indices) {
                                val x = (i.toFloat() / (energyHistory.size - 1)) * size.width
                                val y1 = cy - energyHistory[i] * size.height * 0.38f
                                val y2 = cy + bassHistory[i] * size.height * 0.38f
                                if (i == 0) { p1.moveTo(x, y1); p2.moveTo(x, y2) } else { p1.lineTo(x, y1); p2.lineTo(x, y2) }
                            }
                            drawPath(p1, Color(0xFFFF9DE2), style = Stroke(width = 9f, cap = StrokeCap.Round))
                            drawPath(p2, Color(0xFF7CD4FF), style = Stroke(width = 9f, cap = StrokeCap.Round))
                        }
                        12 -> {
                            val cols = 18; val cw = size.width / cols
                            for (i in 0 until cols) {
                                val halfH = size.height * 0.45f * bandAt(i, cols)
                                drawRoundRect(palette[i % palette.size], Offset(i * cw + 3f, cy - halfH), Size(cw - 6f, halfH * 2f), CornerRadius(6f, 6f))
                            }
                        }
                        13 -> {
                            val bars = 36
                            val innerR = size.minDimension * 0.22f
                            drawCircle(Color(0xFF1F1F29), innerR, Offset(cx, cy))
                            drawCircle(Color(0xFFCCFF00), innerR, Offset(cx, cy), style = Stroke(4f))
                            for (i in 0 until bars) {
                                val ang = (i * 2f * PI / bars).toFloat()
                                val ext = 6f + bandAt(i, bars) * (size.minDimension * 0.26f)
                                val p1 = Offset(cx + cos(ang) * innerR, cy + sin(ang) * innerR)
                                val p2 = Offset(cx + cos(ang) * (innerR + ext), cy + sin(ang) * (innerR + ext))
                                drawLine(palette[i % palette.size], p1, p2, strokeWidth = 6f, cap = StrokeCap.Round)
                            }
                        }
                        14 -> {
                            val nodes = 18
                            for (i in 0 until nodes) {
                                val x = ((i + 1).toFloat() / (nodes + 1)) * size.width
                                val e = bandAt(i, nodes)
                                val amp = size.height * (0.06f + e * 0.36f)
                                val y1 = cy - amp; val y2 = cy + amp
                                drawLine(Color.White.copy(alpha = 0.35f), Offset(x, y1), Offset(x, y2), strokeWidth = 3f)
                                drawCircle(Color(0xFFCCFF00), 7f + bass * 7f, Offset(x, y1))
                                drawCircle(Color(0xFFFF9DE2), 7f + treble * 7f, Offset(x, y2))
                            }
                        }
                        15 -> {
                            val cols = 14; val cw = size.width / cols
                            for (c in 0 until cols) {
                                val dropY = (bandAt(c, cols) * size.height)
                                for (seg in 0..5) {
                                    val y = dropY - seg * 16f
                                    if (y in 0f..size.height) {
                                        drawRect(Color(0xFF4BE3B0).copy(alpha = (1f - seg * 0.16f).coerceIn(0.15f, 1f)), Offset(c * cw + 5f, y), Size(cw - 10f, 11f))
                                    }
                                }
                            }
                        }
                        16 -> {
                            val path = Path()
                            val rx = size.width * 0.36f * (0.4f + bass * 0.7f)
                            val ry = size.height * 0.36f * (0.4f + treble * 0.7f)
                            val rotRad = audioAngle * (PI / 180f).toFloat()
                            for (i in 0..90) {
                                val t = (i / 90f) * (2f * PI.toFloat())
                                val px = cx + sin(3f * t + rotRad) * rx
                                val py = cy + sin(2f * t) * ry
                                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                            }
                            drawPath(path, Color(0xFF7CD4FF), style = Stroke(width = 6f, cap = StrokeCap.Round))
                        }
                        17 -> {
                            val horizon = size.height * 0.44f
                            drawLine(Color(0xFFFF9DE2), Offset(0f, horizon), Offset(size.width, horizon), strokeWidth = 4f)
                            for (i in -6..6) {
                                drawLine(Color(0xFFFF9DE2).copy(alpha = 0.65f), Offset(cx + i * 24f, horizon), Offset(cx + i * 110f, size.height), strokeWidth = 3f)
                            }
                            val scroll = (audioAngle * 0.8f) % 28f
                            for (j in 0..6) {
                                val y = horizon + ((j * 28f + scroll) % (size.height - horizon))
                                drawLine(Color(0xFF7CD4FF).copy(alpha = 0.7f), Offset(0f, y), Offset(size.width, y), strokeWidth = 2.5f)
                            }
                        }
                        18 -> {
                            val cols = 10; val segs = 10
                            val cw = size.width / cols; val sh = (size.height - 24f) / segs
                            for (c in 0 until cols) {
                                val litCount = (bandAt(c, cols) * segs).toInt().coerceIn(if (isPlaying) 1 else 0, segs)
                                for (s in 0 until segs) {
                                    val y = size.height - 12f - (s + 1) * sh
                                    val col = when { s >= 8 -> Color(0xFFFF4D8D); s >= 5 -> Color(0xFFFFD84D); else -> Color(0xFFCCFF00) }
                                    drawRoundRect(if (s < litCount) col else Color(0xFF24242E), Offset(c * cw + 4f, y + 3f), Size(cw - 8f, sh - 6f), CornerRadius(4f, 4f))
                                }
                            }
                        }
                        19 -> {
                            for (layer in 1..5) {
                                val sides = 3 + (layer % 4)
                                val rad = size.minDimension * 0.08f * layer * (0.8f + bandAt(layer, 6) * 0.5f)
                                rotate(audioAngle * (if (layer % 2 == 0) 1f else -1f), Offset(cx, cy)) {
                                    val p = Path()
                                    for (k in 0 until sides) {
                                        val a = (k * 2f * PI / sides).toFloat()
                                        val px = cx + cos(a) * rad; val py = cy + sin(a) * rad
                                        if (k == 0) p.moveTo(px, py) else p.lineTo(px, py)
                                    }
                                    p.close()
                                    drawPath(p, palette[layer % palette.size], style = Stroke(width = 5f))
                                }
                            }
                        }
                        20 -> {
                            for (layer in 0..2) {
                                val p = Path()
                                val baseY = size.height * (0.48f + layer * 0.17f)
                                p.moveTo(0f, size.height)
                                for (i in 0..24) {
                                    val x = (i / 24f) * size.width
                                    val h = bandAt(i, 25) * size.height * (0.34f - layer * 0.06f)
                                    p.lineTo(x, baseY - h)
                                }
                                p.lineTo(size.width, size.height); p.close()
                                drawPath(p, palette[layer].copy(alpha = 0.78f))
                            }
                        }
                        21 -> {
                            val origin = Offset(cx, size.height)
                            for (i in -5..5) {
                                val sweep = (telemetry.leftVu - telemetry.rightVu) * 0.35f
                                val ang = (-PI / 2.0).toFloat() + i * 0.14f + sweep
                                val len = size.maxDimension * (0.45f + bandAt(i + 5, 11) * 0.55f)
                                drawLine(palette[abs(i) % palette.size].copy(alpha = 0.85f), origin, Offset(origin.x + cos(ang) * len, origin.y + sin(ang) * len), strokeWidth = 5f + treble * 6f)
                            }
                        }
                        22 -> {
                            val path = Path()
                            for (i in energyHistory.indices) {
                                val x = (i.toFloat() / (energyHistory.size - 1)) * size.width
                                val spike = (energyHistory[i] - 0.25f) * size.height * 0.75f
                                val y = cy - (if (isPlaying) spike else 0f)
                                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }
                            drawPath(path, Color(0xFFFF4D8D), style = Stroke(width = 6f, cap = StrokeCap.Round))
                        }
                        else -> {
                            val cols = 8; val rows = 5
                            val cw = size.width / cols; val ch = size.height / rows
                            for (c in 0 until cols) for (r in 0 until rows) {
                                if ((c + r) % 2 == 0) {
                                    val b = bandAt(c, cols)
                                    val dx = (telemetry.leftVu - telemetry.rightVu) * 18f
                                    val dy = -b * 14f
                                    drawRoundRect(palette[(c + r) % palette.size], Offset(c * cw + dx + 3f, r * ch + dy + 3f), Size(cw - 6f, ch - 6f), CornerRadius(6f, 6f))
                                }
                            }
                        }
                    }
                }

                InStageBrutalGridPicker(
                    visible = showGridPicker,
                    title = "SELECT VISUALIZER FX (24)",
                    items = styles,
                    selectedIdx = safeIdx,
                    accentColor = Color(0xFFCCFF00),
                    onSelect = onSelectStyle,
                    onDismiss = { showGridPicker = false }
                )
            }
        }
    }
}

@Composable
fun RetroRadioBrutalStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    bpm: Int,
    modifier: Modifier = Modifier
) {
    val bass = if (isPlaying) telemetry.bassEnergy.coerceIn(0f, 1f) else 0f
    val dialPos = if (isPlaying) (0.5f + (telemetry.rightVu - telemetry.leftVu) * 0.35f).coerceIn(0.1f, 0.9f) else 0.45f
    OrngCard(containerColor = Color(0xFFFF9F68), modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                OrngPillBadge(text = "FM 104.7 MHZ · STEREO", bgColor = Color(0xFF111111), contentColor = Color(0xFFCCFF00), useMono = true)
                OrngPillBadge(text = if (isPlaying) "ON AIR" else "STANDBY", bgColor = if (isPlaying) Color(0xFFCCFF00) else Color.White, contentColor = Color(0xFF111111), useMono = true)
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF141418))
                    .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
            ) {
                for (i in 1..22) {
                    val x = (i / 23f) * size.width
                    val h = if (i % 4 == 0) size.height * 0.45f else size.height * 0.25f
                    drawLine(Color(0xFFFFFBF0), Offset(x, size.height - h - 8f), Offset(x, size.height - 8f), strokeWidth = 3f)
                }
                val nx = dialPos * size.width
                drawLine(Color(0xFFFF4D4D), Offset(nx, 8f), Offset(nx, size.height - 8f), strokeWidth = 6f)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF1C1C22))
                    .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = size.minDimension * (0.32f + bass * 0.09f)
                    drawCircle(Color(0xFF2B2B34), r, center)
                    drawCircle(Color(0xFFCCFF00), r, center, style = Stroke(5f))
                    drawCircle(Color(0xFF111111), r * 0.42f, center)
                }
                GenerativeAlbumCover(track = track, size = 76.dp, cornerRadius = 38.dp)
            }
        }
    }
}

@Composable
fun ReelToReelBrutalStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    bpm: Int,
    modifier: Modifier = Modifier
) {
    var angle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying, bpm) {
        while (isPlaying) {
            angle = (angle + (bpm / 30f)) % 360f
            delay(16L)
        }
    }
    OrngCard(containerColor = Color(0xFFE7E5DC), modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                OrngPillBadge(text = "REEL-TO-REEL · 15 IPS", bgColor = Color(0xFF111111), contentColor = Color(0xFF7CD4FF), useMono = true)
                OrngPillBadge(text = "${track.bpm} BPM", bgColor = Color(0xFFFFD84D), contentColor = Color(0xFF111111), useMono = true)
            }
            Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
                val r = size.minDimension * 0.36f
                val leftC = Offset(size.width * 0.28f, size.height * 0.48f)
                val rightC = Offset(size.width * 0.72f, size.height * 0.48f)
                listOf(leftC, rightC).forEach { c ->
                    rotate(angle, c) {
                        drawCircle(Color(0xFF18181D), r, c)
                        drawCircle(Color(0xFF7CD4FF), r * 0.85f, c, style = Stroke(6f))
                        for (s in 0..2) {
                            val a = (s * 120f) * (PI / 180f).toFloat()
                            drawLine(Color(0xFFFFFBF0), c, Offset(c.x + cos(a) * r * 0.75f, c.y + sin(a) * r * 0.75f), strokeWidth = 10f, cap = StrokeCap.Round)
                        }
                        drawCircle(Color(0xFFFFD84D), r * 0.22f, c)
                    }
                }
                drawLine(Color(0xFF111111), Offset(leftC.x, leftC.y + r), Offset(rightC.x, rightC.y + r), strokeWidth = 6f)
            }
            AnalogVuNeedleMeter(
                leftLevel = if (isPlaying) telemetry.leftVu else 0f,
                rightLevel = if (isPlaying) telemetry.rightVu else 0f,
                isClipping = isPlaying && telemetry.isClipping,
                isPlaying = isPlaying
            )
        }
    }
}

@Composable
fun BoomboxBrutalStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val bass = if (isPlaying) telemetry.bassEnergy.coerceIn(0f, 1f) else 0f
    OrngCard(containerColor = Color(0xFFFF85C8), modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                OrngPillBadge(text = "GHETTOBLASTER 1986", bgColor = Color(0xFF111111), contentColor = Color(0xFFCCFF00), useMono = true)
                OrngPillBadge(text = "BASS ${(bass * 100).toInt()}%", bgColor = Color(0xFFFFD84D), contentColor = Color(0xFF111111), useMono = true)
            }
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(2) { idx ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF15151B))
                            .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val r = size.minDimension * (0.34f + bass * 0.11f)
                            drawCircle(Color(0xFF282833), r, center)
                            drawCircle(if (idx == 0) Color(0xFFCCFF00) else Color(0xFF7CD4FF), r, center, style = Stroke(6f))
                            drawCircle(Color(0xFF111111), r * 0.45f, center)
                        }
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF111111))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GenerativeAlbumCover(track = track, size = 38.dp, cornerRadius = 6.dp)
                Text(track.title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black), color = Color(0xFFCCFF00), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun DrumMachineBrutalStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    bpm: Int,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    var step by remember { mutableIntStateOf(0) }
    var tappedPad by remember { mutableIntStateOf(-1) }
    LaunchedEffect(isPlaying, bpm) {
        while (isPlaying) {
            step = (step + 1) % 16
            delay((60_000L / (bpm.coerceIn(60, 200) * 4)).coerceIn(70L, 400L))
        }
    }
    LaunchedEffect(tappedPad) {
        if (tappedPad >= 0) {
            delay(180L)
            tappedPad = -1
        }
    }
    val padColors = listOf(Color(0xFFCCFF00), Color(0xFFFF9DE2), Color(0xFF7CD4FF), Color(0xFFFFD84D))
    OrngCard(containerColor = Color(0xFF1C1C24), modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                OrngPillBadge(text = "MPC-16 SAMPLER", bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF111111), useMono = true)
                OrngPillBadge(text = if (isPlaying) "STEP ${step + 1}/16 · $bpm BPM" else "TAP PADS", bgColor = Color(0xFFC7B8FF), contentColor = Color(0xFF111111), useMono = true)
            }
            Column(modifier = Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (r in 0 until 4) {
                    Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (c in 0 until 4) {
                            val idx = r * 4 + c
                            val lit = idx == tappedPad || (isPlaying && (idx == step || (telemetry.bassEnergy > 0.55f && idx == (step + 4) % 16)))
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (lit) padColors[r] else Color(0xFF2C2C38))
                                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                    .clickable {
                                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                        tappedPad = idx
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "P${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                    color = if (lit) Color(0xFF111111) else Color(0xFF9EA2B3)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CrtMonitorBrutalStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    bpm: Int,
    modifier: Modifier = Modifier
) {
    val waveBuf = remember { mutableStateListOf<Float>().apply { repeat(44) { add(0f) } } }
    LaunchedEffect(isPlaying, telemetry.bassEnergy, telemetry.trebleEnergy, telemetry.leftVu, telemetry.rightVu) {
        if (isPlaying) {
            val sample = ((telemetry.leftVu - telemetry.rightVu) * 0.6f + (telemetry.bassEnergy - telemetry.trebleEnergy) * 0.7f).coerceIn(-1f, 1f)
            waveBuf.removeAt(0)
            waveBuf.add(sample)
        }
    }
    OrngCard(containerColor = Color(0xFFD9D6CC), modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                OrngPillBadge(text = "CRT-90 PHOSPHOR", bgColor = Color(0xFF111111), contentColor = Color(0xFF4BE3B0), useMono = true)
                OrngPillBadge(text = "${track.codec.uppercase(Locale.US)} · ${track.bpm} BPM", bgColor = Color(0xFF4BE3B0), contentColor = Color(0xFF111111), useMono = true)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF0A1F18))
                    .border(4.dp, Color(0xFF111111), RoundedCornerShape(22.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    for (y in 0 until size.height.toInt() step 10) {
                        drawLine(Color(0x224BE3B0), Offset(0f, y.toFloat()), Offset(size.width, y.toFloat()), strokeWidth = 2f)
                    }
                    val cy = size.height / 2f
                    val p1 = Path()
                    for (i in waveBuf.indices) {
                        val x = (i.toFloat() / (waveBuf.size - 1)) * size.width
                        val y = cy + (if (isPlaying) waveBuf[i] * size.height * 0.38f else 0f)
                        if (i == 0) p1.moveTo(x, y) else p1.lineTo(x, y)
                    }
                    drawPath(p1, Color(0xFF4BE3B0), style = Stroke(width = 6f, cap = StrokeCap.Round))
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HolographicPhotocardStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val density = LocalDensity.current.density
    var isFlipped by remember(track.id) { mutableStateOf(false) }
    val flipRotY by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "holo_flip_y"
    )
    var shimmer by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            shimmer = (shimmer + 0.03f) % 1f
            delay(24L)
        }
    }
    val tilt = if (isPlaying && !isFlipped) (telemetry.leftVu - telemetry.rightVu) * 6f else 0f

    Box(modifier = modifier.padding(10.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .fillMaxHeight(0.95f)
                .aspectRatio(0.72f)
                .graphicsLayer {
                    rotationY = flipRotY
                    rotationZ = tilt
                    cameraDistance = 14f * density
                }
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFFFF9DE2), Color(0xFF7CD4FF), Color(0xFFCCFF00), Color(0xFFC7B8FF))
                    )
                )
                .border(3.dp, Color(0xFF111111), RoundedCornerShape(20.dp))
                .clickable {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    isFlipped = !isFlipped
                }
                .padding(10.dp)
        ) {
            if (flipRotY <= 90f) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF14141A))
                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        OrngPillBadge(text = "PHOTOCARD #${abs(track.id.hashCode()) % 999}", bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF111111), useMono = true)
                        Icon(Icons.Rounded.FlipCameraAndroid, null, tint = Color(0xFFCCFF00), modifier = Modifier.size(15.dp))
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .border(2.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    ) {
                        GenerativeAlbumCover(track = track, size = 220.dp, cornerRadius = 12.dp, modifier = Modifier.fillMaxSize())
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val xOff = (shimmer * 2f - 0.5f) * size.width
                            drawRect(
                                Brush.linearGradient(
                                    listOf(Color.Transparent, Color.White.copy(alpha = 0.34f), Color(0x44CCFF00), Color.Transparent),
                                    start = Offset(xOff, 0f),
                                    end = Offset(xOff + size.width * 0.5f, size.height)
                                )
                            )
                        }
                    }
                    Text(
                        text = track.title.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .basicMarquee(iterations = Int.MAX_VALUE, spacing = MarqueeSpacing(22.dp))
                    )
                    Text(
                        text = "TAP TO FLIP · ${track.artist}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                        color = Color(0xFFCCFF00),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationY = 180f }
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF111118))
                        .border(2.dp, Color(0xFFCCFF00), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        OrngPillBadge(text = "PHOTOCARD", bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF111111), useMono = true)
                        OrngPillBadge(text = "${track.year}", bgColor = Color(0xFF7CD4FF), contentColor = Color(0xFF111111), useMono = true)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(track.title.uppercase(Locale.US), style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("ARTIST // ${track.artist}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = Color(0xFFFF9DE2), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("ALBUM // ${track.album}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = Color(0xFFC7B8FF), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("SPEC // ${track.codec} · ${track.bitDepth}-BIT · ${track.bitrateKbps} KBPS", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = Color(0xFFCCFF00))
                        Text("TEMPO // ${track.bpm} BPM · ${track.genre.uppercase(Locale.US)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = Color(0xFFFFD84D))
                    }
                    Canvas(modifier = Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(6.dp)).background(Color.White).padding(horizontal = 8.dp, vertical = 4.dp)) {
                        val bars = 28
                        val step = size.width / bars
                        val seed = abs(track.id.hashCode())
                        for (i in 0 until bars) {
                            val w = if ((seed + i * 7) % 3 == 0) step * 0.72f else step * 0.35f
                            drawRect(Color(0xFF111111), Offset(i * step, 0f), Size(w, size.height))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PolaroidInstantFilmStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val density = LocalDensity.current.density
    var isFlipped by remember(track.id) { mutableStateOf(false) }
    val flipRotY by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "polaroid_flip_y"
    )
    val sway = if (isPlaying && !isFlipped) (telemetry.bassEnergy - 0.3f) * 4f else -2f
    Box(modifier = modifier.padding(12.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .fillMaxHeight(0.94f)
                .aspectRatio(0.82f)
                .graphicsLayer {
                    rotationY = flipRotY
                    rotationZ = sway
                    cameraDistance = 14f * density
                }
                .clickable {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    isFlipped = !isFlipped
                }
                .padding(end = 6.dp, bottom = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 6.dp, y = 6.dp)
                    .background(Color(0xFF111111), RoundedCornerShape(8.dp))
            )
            if (flipRotY <= 90f) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFFFFDF7))
                        .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                        .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(4.dp))
                            .border(2.dp, Color(0xFF111111), RoundedCornerShape(4.dp))
                    ) {
                        GenerativeAlbumCover(track = track, size = 240.dp, cornerRadius = 4.dp, modifier = Modifier.fillMaxSize())
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                            color = Color(0xFF141218),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .basicMarquee(iterations = Int.MAX_VALUE, spacing = MarqueeSpacing(22.dp))
                        )
                        Text(
                            text = "${track.artist}  //  TAP TO FLIP",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                            color = Color(0xFF5A5666),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationY = 180f }
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFF3EFE2))
                        .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    OrngPillBadge(text = "POLAROID // ${track.year}", bgColor = Color(0xFF111111), contentColor = Color(0xFFCCFF00), useMono = true)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(track.title, style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                        Text("BY ${track.artist}", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold), color = Color(0xFF33333A))
                        Text(
                            text = track.linerNotes.ifBlank { "${track.codec} · ${track.bpm} BPM." },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF4A4656),
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text("BOUNZE! ARCHIVE", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-8).dp)
                    .width(74.dp)
                    .height(20.dp)
                    .rotate(-4f)
                    .background(Color(0xDDCCFF00))
                    .border(1.5.dp, Color(0xFF111111))
            )
        }
    }
}

@Composable
fun HandheldDotMatrixStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    bpm: Int,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    OrngCard(containerColor = Color(0xFFD9D8CE), modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("DOT MATRIX WITH STEREO SOUND", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp), color = Color(0xFF33333A))
                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(if (isPlaying) Color(0xFFFF3B30) else Color(0xFF555555)).border(1.dp, Color.Black, CircleShape))
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF9BBC0F))
                    .border(4.dp, Color(0xFF282A30), RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF0F380F), modifier = Modifier.size(16.dp))
                    Text(
                        text = track.title.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = Color(0xFF0F380F),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    val cols = 12; val cw = size.width / cols
                    for (i in 0 until cols) {
                        val band = when { i < 4 -> telemetry.bassEnergy; i < 8 -> telemetry.midEnergy; else -> telemetry.trebleEnergy }
                        val blocks = if (isPlaying) ((band * 8).toInt().coerceIn(1, 8)) else 1
                        for (b in 0 until blocks) {
                            drawRect(Color(0xFF0F380F), Offset(i * cw + 3f, size.height - (b + 1) * (size.height / 8f) + 2f), Size(cw - 6f, (size.height / 8f) - 4f))
                        }
                    }
                }
                Text(
                    text = "${track.codec} · ${track.bpm} BPM · 8-BIT",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold, fontSize = 9.sp),
                    color = Color(0xFF0F380F)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.width(40.dp).height(14.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFF18181D)))
                    Box(Modifier.width(14.dp).height(40.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFF18181D)))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf("B", "A").forEach { btn ->
                        Box(
                            modifier = Modifier.size(34.dp).clip(CircleShape).background(Color(0xFFB31B54)).border(2.dp, Color(0xFF111111), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(btn, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AnalogVuConsoleStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    OrngCard(containerColor = Color(0xFF1E1F26), modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                OrngPillBadge(text = "STUDIO MASTER CONSOLE", bgColor = Color(0xFFFFD84D), contentColor = Color(0xFF111111), useMono = true)
                OrngPillBadge(text = "${track.bitDepth}-BIT", bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF111111), useMono = true)
            }
            AnalogVuNeedleMeter(
                leftLevel = if (isPlaying) telemetry.leftVu else 0f,
                rightLevel = if (isPlaying) telemetry.rightVu else 0f,
                isClipping = isPlaying && telemetry.isClipping,
                isPlaying = isPlaying
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF121217))
                    .border(2.dp, Color(0xFF3A3D4D), RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GenerativeAlbumCover(track = track, size = 48.dp, cornerRadius = 8.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${track.artist} · ${track.bitrateKbps} kbps", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = Color(0xFFCCFF00), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun ClearShellWalkmanStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    bpm: Int,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    var angle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying, bpm) {
        while (isPlaying) {
            angle = (angle + 4.5f) % 360f
            delay(16L)
        }
    }
    OrngCard(containerColor = Color(0xFFD8F3FF), modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                OrngPillBadge(text = "WALKMAN", bgColor = Color(0xFF111111), contentColor = Color(0xFF7CD4FF), useMono = true)
                OrngPillBadge(text = "MEGA BASS", bgColor = Color(0xFFFF9DE2), contentColor = Color(0xFF111111), useMono = true)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x88FFFFFF))
                    .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val leftHub = Offset(size.width * 0.30f, size.height * 0.50f)
                    val rightHub = Offset(size.width * 0.70f, size.height * 0.50f)
                    val hubR = size.minDimension * 0.24f
                    drawRoundRect(Color(0x22111111), Offset(size.width * 0.14f, size.height * 0.22f), Size(size.width * 0.72f, size.height * 0.56f), CornerRadius(14f, 14f))
                    listOf(leftHub, rightHub).forEach { hub ->
                        rotate(angle, hub) {
                            drawCircle(Color(0xFF1E1E24), hubR * 1.25f, hub)
                            drawCircle(Color(0xFFFFD84D), hubR, hub, style = Stroke(5f))
                            for (i in 0..5) {
                                val a = (i * 60f) * (PI / 180f).toFloat()
                                drawLine(Color.White, hub, Offset(hub.x + cos(a) * hubR * 0.8f, hub.y + sin(a) * hubR * 0.8f), strokeWidth = 4f)
                            }
                            drawCircle(Color(0xFF111111), hubR * 0.35f, hub)
                        }
                    }
                }
            }
            Text(
                text = "SIDE A · ${track.title.uppercase(Locale.US)}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                color = Color(0xFF111111),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SwissBrutalPosterStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    var spin by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            spin = (spin + 2.2f) % 360f
            delay(16L)
        }
    }
    OrngCard(containerColor = Color(0xFFFFFBF0), modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "${track.year} // EDITION",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = Color(0xFFFF4D4D)
                    )
                    Text(
                        text = track.title.uppercase(Locale.US),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black,
                            lineHeight = 25.sp
                        ),
                        color = Color(0xFF111111),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .graphicsLayer { rotationZ = spin }
                        .clip(CircleShape)
                        .background(Color(0xFF111111))
                        .border(2.dp, Color(0xFFCCFF00), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Album, null, tint = Color(0xFFCCFF00), modifier = Modifier.size(26.dp))
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFCCFF00))
                    .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = track.artist.uppercase(Locale.US),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.6.sp
                    ),
                    color = Color(0xFF111111),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .basicMarquee(
                            iterations = Int.MAX_VALUE,
                            initialDelayMillis = 800,
                            repeatDelayMillis = 1200,
                            spacing = MarqueeSpacing(28.dp),
                            velocity = 34.dp
                        )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(118.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                ) {
                    GenerativeAlbumCover(
                        track = track,
                        size = 118.dp,
                        cornerRadius = 10.dp,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = track.album.ifBlank { "SINGLE" }.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = Color(0xFF111111),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${track.codec.uppercase(Locale.US)} · ${track.bpm} BPM",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = Color(0xFF111111),
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = "${track.bitDepth}-BIT · ${track.bitrateKbps} KBPS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color(0xFF44444E),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
fun DualDjDeckStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    bpm: Int,
    modifier: Modifier = Modifier
) {
    var angle by remember { mutableFloatStateOf(0f) }
    var faderPos by remember { mutableFloatStateOf(0.5f) }
    LaunchedEffect(isPlaying, bpm) {
        while (isPlaying) {
            angle = (angle + (bpm / 28f)) % 360f
            delay(16L)
        }
    }
    OrngCard(containerColor = Color(0xFF15161D), modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                OrngPillBadge(text = "DUAL DJ DECK · SYNC", bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF111111), useMono = true)
                OrngPillBadge(text = "$bpm BPM", bgColor = Color(0xFF7CD4FF), contentColor = Color(0xFF111111), useMono = true)
            }
            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(Color(0xFFCCFF00), Color(0xFFFF9DE2)).forEachIndexed { idx, col ->
                    Box(modifier = Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            rotate(if (idx == 0) angle else -angle * 0.8f, center) {
                                drawCircle(Color(0xFF222430), size.minDimension * 0.46f, center)
                                drawCircle(col, size.minDimension * 0.46f, center, style = Stroke(5f))
                                drawCircle(Color(0xFF111111), size.minDimension * 0.32f, center)
                                drawLine(col, center, Offset(center.x, center.y - size.minDimension * 0.42f), strokeWidth = 5f, cap = StrokeCap.Round)
                            }
                        }
                        GenerativeAlbumCover(track = track, size = 48.dp, cornerRadius = 24.dp)
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF232532))
                    .border(1.8.dp, Color(0xFF3D4054), RoundedCornerShape(8.dp))
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            faderPos = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0.08f, 0.92f)
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val x = faderPos * size.width
                    drawRoundRect(
                        color = Color(0xFFCCFF00),
                        topLeft = Offset(x - 18f, 4f),
                        size = Size(36f, size.height - 8f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    drawLine(Color(0xFF111111), Offset(x, 6f), Offset(x, size.height - 6f), strokeWidth = 3f)
                }
            }
        }
    }
}

@Composable
fun NeonJukeboxStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val pulse = if (isPlaying) telemetry.bassEnergy.coerceIn(0f, 1f) else 0f
    var neonScheme by remember { mutableIntStateOf(0) }
    val schemes = remember {
        listOf(
            listOf(Color(0xFFFF4D8D), Color(0xFFFFD84D), Color(0xFF00E5FF)),
            listOf(Color(0xFFCCFF00), Color(0xFF00E5FF), Color(0xFFC7B8FF)),
            listOf(Color(0xFFFF785A), Color(0xFFFF9DE2), Color(0xFFFFD84D))
        )
    }
    val curColors = schemes[neonScheme % schemes.size]
    OrngCard(containerColor = Color(0xFF191229), modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clickable {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    neonScheme = (neonScheme + 1) % schemes.size
                }
                .padding(14.dp)
                .clip(RoundedCornerShape(topStart = 90.dp, topEnd = 90.dp, bottomStart = 16.dp, bottomEnd = 16.dp))
                .border(4.dp, Brush.horizontalGradient(curColors), RoundedCornerShape(topStart = 90.dp, topEnd = 90.dp, bottomStart = 16.dp, bottomEnd = 16.dp))
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            OrngPillBadge(text = "JUKEBOX", bgColor = curColors[0], contentColor = Color.White, useMono = true)
            Box(
                modifier = Modifier
                    .size((118 + pulse * 14).dp)
                    .clip(CircleShape)
                    .border(3.dp, curColors[2], CircleShape),
                contentAlignment = Alignment.Center
            ) {
                GenerativeAlbumCover(track = track, size = 116.dp, cornerRadius = 58.dp)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(track.title.uppercase(Locale.US), style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = curColors[1], maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(track.artist, style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = curColors[2], maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
