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
import androidx.compose.material.icons.rounded.Casino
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
import androidx.compose.ui.graphics.StrokeJoin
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
import kotlin.math.max
import kotlin.math.min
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
    val view = LocalView.current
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
                    color = tokens.palette.ink,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFFFD84D))
                            .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                            .bouncyClick {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                if (items.isNotEmpty()) {
                                    onSelect((0 until items.size).random())
                                    onDismiss()
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(Icons.Rounded.Casino, contentDescription = "Random", tint = Color(0xFF111111), modifier = Modifier.size(13.dp))
                            Text(
                                "MIX",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                                color = Color(0xFF111111)
                            )
                        }
                    }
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
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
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
    val view = LocalView.current
    val boards = remember {
        listOf(
            "Acid Smiley", "Disco Starburst", "Cat DJ", "Alien Antenna",
            "Frog Synth", "Ghost Rave", "Robot EQ", "Vinyl Monster",
            "Lava Lamp", "UFO Beam", "Cactus Fiesta", "Pop-Up Toast",
            "Lava Volcano", "Octo Drummer", "80s Shades", "Arcade Chomp",
            "Skate Ollie", "Boba Bounce", "Pizza Groove", "Storm Cloud",
            "Rocket Blast", "Rubber Duckie", "Slot 777", "Gumball Globe",
            "Cassette Bot", "Vinyl Sun", "Cyber Eye", "Boombox Face",
            "Lightning Totem", "Pixel Heart"
        )
    }
    var showGridPicker by remember { mutableStateOf(false) }
    val safeIdx = selectedBoardIdx.coerceIn(0, boards.lastIndex)
    val latestTelemetry by rememberUpdatedState(telemetry)

    // 60 FPS Adaptive Audio-Reactive Envelope Engine (auto-gains quiet tracks & punches hard on drops)
    var sBass by remember { mutableFloatStateOf(0f) }
    var sMid by remember { mutableFloatStateOf(0f) }
    var sTreble by remember { mutableFloatStateOf(0f) }
    var sBeat by remember { mutableFloatStateOf(0f) }
    var sLeft by remember { mutableFloatStateOf(0f) }
    var sRight by remember { mutableFloatStateOf(0f) }
    var sRms by remember { mutableFloatStateOf(0f) }
    var tapBounce by remember { mutableFloatStateOf(0f) }
    var spinDeg by remember { mutableFloatStateOf(0f) }
    var phase by remember { mutableFloatStateOf(0f) }
    var beatCount by remember { mutableIntStateOf(0) }
    val history = remember { mutableStateListOf<Float>().apply { repeat(32) { add(0f) } } }

    LaunchedEffect(isPlaying, bpm) {
        var peakRef = 0.35f
        var prevBeatHigh = false
        while (true) {
            if (isPlaying) {
                val t = latestTelemetry
                val rawLoud = maxOf(t.bassEnergy, t.midEnergy, t.trebleEnergy, t.rms)
                peakRef = max(0.22f, max(rawLoud, peakRef * 0.992f))
                val gain = (1f / peakRef).coerceIn(1f, 3.2f)

                val targetBass = (t.bassEnergy * gain).coerceIn(0f, 1f)
                val targetMid = (t.midEnergy * gain).coerceIn(0f, 1f)
                val targetTreble = (t.trebleEnergy * gain).coerceIn(0f, 1f)
                val targetBeat = max(t.beatPulse, if (targetBass > 0.72f) targetBass else 0f).coerceIn(0f, 1f)
                val targetLeft = (t.leftVu * gain).coerceIn(0f, 1f)
                val targetRight = (t.rightVu * gain).coerceIn(0f, 1f)
                val targetRms = (((targetBass + targetMid + targetTreble) / 3f)).coerceIn(0f, 1f)

                // Fast attack (0.48), crisp elastic release (0.18)
                sBass = if (targetBass > sBass) sBass + (targetBass - sBass) * 0.52f else sBass * 0.84f
                sMid = if (targetMid > sMid) sMid + (targetMid - sMid) * 0.48f else sMid * 0.85f
                sTreble = if (targetTreble > sTreble) sTreble + (targetTreble - sTreble) * 0.55f else sTreble * 0.82f
                sBeat = if (targetBeat > sBeat) sBeat + (targetBeat - sBeat) * 0.65f else sBeat * 0.80f
                sLeft = if (targetLeft > sLeft) sLeft + (targetLeft - sLeft) * 0.48f else sLeft * 0.84f
                sRight = if (targetRight > sRight) sRight + (targetRight - sRight) * 0.48f else sRight * 0.84f
                sRms = if (targetRms > sRms) sRms + (targetRms - sRms) * 0.45f else sRms * 0.86f

                val nowBeatHigh = sBeat > 0.62f
                if (nowBeatHigh && !prevBeatHigh) beatCount++
                prevBeatHigh = nowBeatHigh

                val bps = bpm.coerceIn(60, 200) / 60f
                spinDeg = (spinDeg + 0.9f + sRms * 4.4f + sBeat * 3.4f) % 360f
                phase += 0.016f * bps * (0.55f + sRms * 1.9f) * (2f * PI.toFloat())

                history.removeAt(0)
                history.add((sRms * 0.65f + sBass * 0.35f).coerceIn(0f, 1f))
            } else {
                sBass *= 0.85f
                sMid *= 0.85f
                sTreble *= 0.85f
                sBeat *= 0.82f
                sLeft *= 0.85f
                sRight *= 0.85f
                sRms *= 0.85f
                if (history.lastOrNull()?.let { it > 0.01f } == true) {
                    history.removeAt(0)
                    history.add(0f)
                }
            }
            if (tapBounce > 0.01f) tapBounce *= 0.84f else tapBounce = 0f
            delay(16L)
        }
    }

    val bass = (sBass + tapBounce * 0.6f).coerceIn(0f, 1f)
    val mid = (sMid + tapBounce * 0.5f).coerceIn(0f, 1f)
    val treble = (sTreble + tapBounce * 0.7f).coerceIn(0f, 1f)
    val beat = (sBeat + tapBounce * 0.8f).coerceIn(0f, 1f)
    val beatScale = 1f + bass * 0.22f + beat * 0.14f
    val stereoPan = (sRight - sLeft).coerceIn(-1f, 1f)
    val isDarkBoard = safeIdx % 2 == 1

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
            Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(Color(0xFF111111)))

            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(if (!isDarkBoard) Color(0xFFFFF8E8) else Color(0xFF12131B))
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            tapBounce = 1f
                        }
                ) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    val r = size.minDimension * 0.255f * beatScale
                    val ink = Color(0xFF111111)
                    val white = Color(0xFFFFFDF7)
                    val lineCol = if (!isDarkBoard) ink else white
                    val swissRed = Color(0xFFFF4757)
                    val acidLime = Color(0xFFCCFF00)
                    val cobalt = Color(0xFF335CFF)
                    val ochre = Color(0xFFFFD84D)
                    val cyan = Color(0xFF66D9FF)
                    val pink = Color(0xFFFF85D0)
                    val lilac = Color(0xFFC7B8FF)
                    val mint = Color(0xFF6BFFB3)
                    val orange = Color(0xFFFF9248)

                    // Subtle audio-reactive Neo-Brutalist corner registration ticks on every board
                    val tickLen = 14f + treble * 10f
                    val tickCol = lineCol.copy(alpha = 0.25f + beat * 0.35f)
                    drawLine(tickCol, Offset(14f, 14f), Offset(14f + tickLen, 14f), 3f)
                    drawLine(tickCol, Offset(14f, 14f), Offset(14f, 14f + tickLen), 3f)
                    drawLine(tickCol, Offset(size.width - 14f, size.height - 14f), Offset(size.width - 14f - tickLen, size.height - 14f), 3f)
                    drawLine(tickCol, Offset(size.width - 14f, size.height - 14f), Offset(size.width - 14f, size.height - 14f - tickLen), 3f)

                    when (safeIdx) {
                        // 01. ACID SMILEY — Singing mouth + beat-winking eye + orbiting pop stickers
                        0 -> {
                            val bounceY = -bass * 18f
                            val orbitR = r * (1.36f + treble * 0.16f)
                            val orbitColors = listOf(pink, cyan, ochre, swissRed, lilac, mint)
                            for (i in 0 until 6) {
                                val ang = (spinDeg + i * 60f) * (PI / 180f).toFloat()
                                val ox = cx + cos(ang) * orbitR
                                val oy = cy + bounceY * 0.4f + sin(ang) * orbitR
                                val sz = r * (0.22f + (if (i % 2 == 0) treble else bass) * 0.16f)
                                rotate(spinDeg * (if (i % 2 == 0) 1.6f else -1.6f), Offset(ox, oy)) {
                                    if (i % 2 == 0) {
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
                                    } else {
                                        drawCircle(orbitColors[i], sz * 0.7f, Offset(ox, oy))
                                        drawCircle(ink, sz * 0.7f, Offset(ox, oy), style = Stroke(3.2f))
                                    }
                                }
                            }
                            val fc = Offset(cx + stereoPan * 14f, cy + bounceY)
                            drawCircle(ink, r * 0.96f, fc + Offset(8f, 8f))
                            drawCircle(acidLime, r * 0.96f, fc)
                            drawCircle(ink, r * 0.96f, fc, style = Stroke(6f))
                            drawOval(ink, Offset(fc.x - r * 0.38f, fc.y - r * 0.36f), Size(r * 0.20f, r * (0.30f + mid * 0.10f)))
                            if (beat > 0.45f) {
                                val wink = Path().apply {
                                    moveTo(fc.x + r * 0.15f, fc.y - r * 0.24f)
                                    lineTo(fc.x + r * 0.42f, fc.y - r * 0.16f)
                                    lineTo(fc.x + r * 0.15f, fc.y - r * 0.08f)
                                }
                                drawPath(wink, ink, style = Stroke(6.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                            } else {
                                drawOval(ink, Offset(fc.x + r * 0.18f, fc.y - r * 0.36f), Size(r * 0.20f, r * (0.30f + mid * 0.10f)))
                            }
                            drawRoundRect(pink, Offset(fc.x - r * 0.64f, fc.y + r * 0.02f), Size(r * 0.25f, r * 0.14f), CornerRadius(7f, 7f))
                            drawRoundRect(pink, Offset(fc.x + r * 0.39f, fc.y + r * 0.02f), Size(r * 0.25f, r * 0.14f), CornerRadius(7f, 7f))
                            // Mouth opens wide into singing smile as mid/vocals increase
                            val mouthH = r * (0.14f + mid * 0.44f)
                            drawArc(
                                color = if (mid > 0.28f) ink else Color.Transparent,
                                startAngle = 0f,
                                sweepAngle = 180f,
                                useCenter = true,
                                topLeft = Offset(fc.x - r * 0.44f, fc.y + r * 0.04f),
                                size = Size(r * 0.88f, mouthH)
                            )
                            if (mid > 0.35f) {
                                drawArc(
                                    color = pink,
                                    startAngle = 15f,
                                    sweepAngle = 150f,
                                    useCenter = true,
                                    topLeft = Offset(fc.x - r * 0.22f, fc.y + r * 0.04f + mouthH * 0.45f),
                                    size = Size(r * 0.44f, mouthH * 0.50f)
                                )
                            }
                            drawArc(
                                color = ink,
                                startAngle = 10f,
                                sweepAngle = 160f,
                                useCenter = false,
                                topLeft = Offset(fc.x - r * 0.46f, fc.y + r * 0.02f),
                                size = Size(r * 0.92f, mouthH.coerceAtLeast(r * 0.32f)),
                                style = Stroke(width = 6.5f, cap = StrokeCap.Round)
                            )
                        }

                        // 02. DISCO STARBURST — Cool shutter-shades star jumping on drops
                        1 -> {
                            rotate(spinDeg * 0.65f, Offset(cx, cy)) {
                                val spikes = 14
                                val outer = r * (1.35f + bass * 0.30f)
                                val inner = r * (0.94f + mid * 0.10f)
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
                                drawPath(burst, white, style = Stroke(4.5f))
                            }
                            val faceC = Offset(cx, cy - beat * 12f)
                            drawCircle(ochre, r * 0.80f, faceC)
                            drawCircle(ink, r * 0.80f, faceC, style = Stroke(5.5f))
                            // Shutter shades bounce down on treble
                            val shadeDrop = treble * 10f
                            val leftShade = RectFCompat(faceC.x - r * 0.62f, faceC.y - r * 0.26f + shadeDrop, r * 0.56f, r * 0.34f)
                            val rightShade = RectFCompat(faceC.x + r * 0.06f, faceC.y - r * 0.26f + shadeDrop, r * 0.56f, r * 0.34f)
                            listOf(leftShade, rightShade).forEach { sh ->
                                drawRoundRect(ink, Offset(sh.l, sh.t), Size(sh.w, sh.h), CornerRadius(8f, 8f))
                                for (slat in 1..3) {
                                    val sy = sh.t + sh.h * (slat / 4f)
                                    drawLine(cyan, Offset(sh.l + 4f, sy), Offset(sh.l + sh.w - 4f, sy), strokeWidth = 3.2f)
                                }
                            }
                            drawLine(ink, Offset(leftShade.l + leftShade.w, leftShade.t + 10f), Offset(rightShade.l, rightShade.t + 10f), 5f)
                            drawArc(ink, 15f, 150f, false, Offset(faceC.x - r * 0.34f, faceC.y + r * 0.06f), Size(r * 0.68f, r * (0.34f + mid * 0.26f)), style = Stroke(6.5f, cap = StrokeCap.Round))
                        }

                        // 03. CAT DJ — Ears twitch to L/R VU, vinyl eyes spin, whiskers vibrate!
                        2 -> {
                            val hc = Offset(cx + stereoPan * 16f, cy - bass * 12f)
                            val earTiltL = sLeft * 18f
                            val earTiltR = sRight * 18f
                            val leftEar = Path().apply {
                                moveTo(hc.x - r * 0.78f, hc.y - r * 0.20f)
                                lineTo(hc.x - r * 0.92f - earTiltL * 0.5f, hc.y - r * 1.18f - earTiltL)
                                lineTo(hc.x - r * 0.16f, hc.y - r * 0.72f)
                                close()
                            }
                            val rightEar = Path().apply {
                                moveTo(hc.x + r * 0.78f, hc.y - r * 0.20f)
                                lineTo(hc.x + r * 0.92f + earTiltR * 0.5f, hc.y - r * 1.18f - earTiltR)
                                lineTo(hc.x + r * 0.16f, hc.y - r * 0.72f)
                                close()
                            }
                            drawPath(leftEar, lilac); drawPath(leftEar, ink, style = Stroke(5.5f, join = StrokeJoin.Round))
                            drawPath(rightEar, lilac); drawPath(rightEar, ink, style = Stroke(5.5f, join = StrokeJoin.Round))
                            // Head + hard shadow
                            drawOval(ink, Offset(hc.x - r * 0.98f + 7f, hc.y - r * 0.78f + 7f), Size(r * 1.96f, r * 1.58f))
                            drawOval(lilac, Offset(hc.x - r * 0.98f, hc.y - r * 0.78f), Size(r * 1.96f, r * 1.58f))
                            drawOval(ink, Offset(hc.x - r * 0.98f, hc.y - r * 0.78f), Size(r * 1.96f, r * 1.58f), style = Stroke(5.5f))
                            // Spinning vinyl-record eyes!
                            listOf(hc.x - r * 0.40f, hc.x + r * 0.40f).forEachIndexed { idx, ex ->
                                val ec = Offset(ex, hc.y - r * 0.10f)
                                rotate(if (idx == 0) spinDeg else -spinDeg, ec) {
                                    drawCircle(ink, r * 0.28f, ec)
                                    drawCircle(acidLime, r * 0.14f, ec)
                                    drawLine(white, Offset(ec.x - r * 0.22f, ec.y), Offset(ec.x + r * 0.22f, ec.y), 2.5f)
                                    drawCircle(ink, r * 0.05f, ec)
                                }
                            }
                            // Pink triangle nose + animated "w" cat mouth
                            val nose = Path().apply {
                                moveTo(hc.x - r * 0.12f, hc.y + r * 0.16f)
                                lineTo(hc.x + r * 0.12f, hc.y + r * 0.16f)
                                lineTo(hc.x, hc.y + r * 0.30f)
                                close()
                            }
                            drawPath(nose, pink); drawPath(nose, ink, style = Stroke(3.5f))
                            val mouthDrop = r * (0.14f + mid * 0.26f)
                            drawArc(ink, 0f, 180f, false, Offset(hc.x - r * 0.28f, hc.y + r * 0.22f), Size(r * 0.28f, mouthDrop), style = Stroke(5f, cap = StrokeCap.Round))
                            drawArc(ink, 0f, 180f, false, Offset(hc.x, hc.y + r * 0.22f), Size(r * 0.28f, mouthDrop), style = Stroke(5f, cap = StrokeCap.Round))
                            // Vibrating whiskers
                            val wVib = sin(phase * 3f) * treble * 14f
                            for (w in -1..1) {
                                val wy = hc.y + r * 0.20f + w * 14f
                                drawLine(ink, Offset(hc.x - r * 0.72f, wy), Offset(hc.x - r * 1.28f, wy + wVib), 4f, StrokeCap.Round)
                                drawLine(ink, Offset(hc.x + r * 0.72f, wy), Offset(hc.x + r * 1.28f, wy - wVib), 4f, StrokeCap.Round)
                            }
                        }

                        // 04. ALIEN ANTENNA — 3 stereo-tracking eyes + zapping antennae on treble!
                        3 -> {
                            val hc = Offset(cx, cy + sin(phase) * 10f - bass * 10f)
                            val antL = Offset(hc.x - r * 0.65f + sin(phase * 2f) * 14f, hc.y - r * 1.25f - treble * 18f)
                            val antR = Offset(hc.x + r * 0.65f - sin(phase * 2f) * 14f, hc.y - r * 1.25f - treble * 18f)
                            drawLine(acidLime, Offset(hc.x - r * 0.38f, hc.y - r * 0.68f), antL, 7f, StrokeCap.Round)
                            drawLine(acidLime, Offset(hc.x + r * 0.38f, hc.y - r * 0.68f), antR, 7f, StrokeCap.Round)
                            drawCircle(pink, 12f + treble * 10f, antL)
                            drawCircle(cyan, 12f + treble * 10f, antR)
                            // Electric arc between antennae when treble hits
                            if (treble > 0.32f) {
                                val midArc = Offset((antL.x + antR.x) * 0.5f, (antL.y + antR.y) * 0.5f - treble * 26f)
                                val zap = Path().apply {
                                    moveTo(antL.x, antL.y)
                                    lineTo((antL.x + midArc.x) * 0.5f, midArc.y + 12f)
                                    lineTo(midArc.x, midArc.y)
                                    lineTo((antR.x + midArc.x) * 0.5f, midArc.y + 12f)
                                    lineTo(antR.x, antR.y)
                                }
                                drawPath(zap, ochre, style = Stroke(4.5f, cap = StrokeCap.Round))
                            }
                            drawOval(acidLime, Offset(hc.x - r * 0.96f, hc.y - r * 0.72f), Size(r * 1.92f, r * 1.48f))
                            drawOval(white, Offset(hc.x - r * 0.96f, hc.y - r * 0.72f), Size(r * 1.92f, r * 1.48f), style = Stroke(5f))
                            // 3 eyes tracking stereo balance
                            listOf(
                                Offset(hc.x - r * 0.45f, hc.y - r * 0.08f),
                                Offset(hc.x, hc.y - r * 0.28f),
                                Offset(hc.x + r * 0.45f, hc.y - r * 0.08f)
                            ).forEach { ec ->
                                drawCircle(white, r * 0.22f, ec)
                                drawCircle(ink, r * 0.22f, ec, style = Stroke(4f))
                                drawCircle(ink, r * (0.09f + bass * 0.04f), ec + Offset(stereoPan * r * 0.08f, 0f))
                            }
                            // Chatter mouth
                            drawRoundRect(
                                color = ink,
                                topLeft = Offset(hc.x - r * 0.38f, hc.y + r * 0.28f),
                                size = Size(r * 0.76f, r * (0.14f + mid * 0.24f)),
                                cornerRadius = CornerRadius(14f, 14f)
                            )
                        }

                        // 05. FROG SYNTH — Huge throat sac inflates with bass + popping eyes!
                        4 -> {
                            val fc = Offset(cx, cy + 10f - beat * 14f)
                            // Water ripples
                            for (ring in 1..3) {
                                val rw = r * (1.1f + ring * 0.35f + bass * 0.25f)
                                drawOval(cyan.copy(alpha = (0.65f - ring * 0.16f).coerceAtLeast(0.1f)), Offset(cx - rw, cy + r * 0.58f), Size(rw * 2f, r * 0.32f), style = Stroke(4f))
                            }
                            // Bulging eyes on top
                            listOf(fc.x - r * 0.54f, fc.x + r * 0.54f).forEach { ex ->
                                val ec = Offset(ex, fc.y - r * 0.58f - beat * 8f)
                                drawCircle(mint, r * 0.34f, ec)
                                drawCircle(ink, r * 0.34f, ec, style = Stroke(5f))
                                drawCircle(white, r * 0.22f, ec)
                                drawCircle(ink, r * 0.11f, ec + Offset(stereoPan * 8f, 0f))
                            }
                            // Chubby body
                            drawOval(mint, Offset(fc.x - r * 1.02f, fc.y - r * 0.56f), Size(r * 2.04f, r * 1.24f))
                            drawOval(ink, Offset(fc.x - r * 1.02f, fc.y - r * 0.56f), Size(r * 2.04f, r * 1.24f), style = Stroke(5.5f))
                            // Bass-inflating vocal sac!
                            val sacR = r * (0.36f + bass * 0.44f)
                            drawCircle(ochre, sacR, Offset(fc.x, fc.y + r * 0.38f))
                            drawCircle(ink, sacR, Offset(fc.x, fc.y + r * 0.38f), style = Stroke(4.5f))
                            drawArc(ink, 10f, 160f, false, Offset(fc.x - r * 0.52f, fc.y - r * 0.16f), Size(r * 1.04f, r * 0.36f), style = Stroke(5.5f, cap = StrokeCap.Round))
                        }

                        // 06. GHOST RAVE — Headphones-wearing ghost whose tail ripples to audio!
                        5 -> {
                            val gc = Offset(cx + sin(phase * 1.2f) * 20f, cy - 10f - bass * 14f)
                            // Headphone band
                            drawArc(acidLime, 180f, 180f, false, Offset(gc.x - r * 0.96f, gc.y - r * 1.06f), Size(r * 1.92f, r * 1.52f), style = Stroke(14f, cap = StrokeCap.Round))
                            // Ghost body with wavy bottom hem
                            val body = Path().apply {
                                moveTo(gc.x - r * 0.80f, gc.y + r * 0.72f)
                                lineTo(gc.x - r * 0.80f, gc.y - r * 0.10f)
                                quadraticTo(gc.x - r * 0.80f, gc.y - r * 0.96f, gc.x, gc.y - r * 0.96f)
                                quadraticTo(gc.x + r * 0.80f, gc.y - r * 0.96f, gc.x + r * 0.80f, gc.y - r * 0.10f)
                                lineTo(gc.x + r * 0.80f, gc.y + r * 0.72f)
                                val waves = 4
                                val step = (r * 1.60f) / waves
                                for (w in 0 until waves) {
                                    val xRight = gc.x + r * 0.80f - w * step
                                    val xMid = xRight - step * 0.5f
                                    val xLeft = xRight - step
                                    val dip = r * 0.24f * sin(phase * 3f + w * 1.4f) * (0.3f + mid * 0.9f)
                                    quadraticTo(xMid, gc.y + r * 0.98f + dip, xLeft, gc.y + r * 0.72f)
                                }
                                close()
                            }
                            drawPath(body, white)
                            drawPath(body, cyan, style = Stroke(5f))
                            // Pumping headphone cups
                            val cupW = r * (0.28f + bass * 0.12f)
                            drawRoundRect(pink, Offset(gc.x - r * 0.98f, gc.y - r * 0.34f), Size(cupW, r * 0.54f), CornerRadius(12f, 12f))
                            drawRoundRect(pink, Offset(gc.x + r * 0.98f - cupW, gc.y - r * 0.34f), Size(cupW, r * 0.54f), CornerRadius(12f, 12f))
                            // Cute rave eyes + singing O mouth
                            drawCircle(ink, r * 0.12f, Offset(gc.x - r * 0.28f, gc.y - r * 0.24f))
                            drawCircle(ink, r * 0.12f, Offset(gc.x + r * 0.28f, gc.y - r * 0.24f))
                            drawCircle(pink, r * 0.10f, Offset(gc.x - r * 0.44f, gc.y - r * 0.04f))
                            drawCircle(pink, r * 0.10f, Offset(gc.x + r * 0.44f, gc.y - r * 0.04f))
                            drawOval(ink, Offset(gc.x - r * 0.16f, gc.y + r * 0.02f), Size(r * 0.32f, r * (0.18f + mid * 0.32f)))
                        }

                        // 07. ROBOT EQ — Retro robot with live 6-band chest EQ & singing jaw
                        6 -> {
                            val rc = Offset(cx, cy + 8f - beat * 10f)
                            // Antenna
                            val tip = Offset(rc.x, rc.y - r * 1.32f)
                            drawLine(ink, Offset(rc.x, rc.y - r * 0.85f), tip, 7f, StrokeCap.Round)
                            drawCircle(if (treble > 0.4f) swissRed else acidLime, 12f + treble * 10f, tip)
                            drawCircle(ink, 12f + treble * 10f, tip, style = Stroke(4f))
                            // Head
                            val hw = r * 1.56f; val hh = r * 0.96f
                            drawRoundRect(ink, Offset(rc.x - hw * 0.5f + 6f, rc.y - r * 0.92f + 6f), Size(hw, hh), CornerRadius(18f, 18f))
                            drawRoundRect(cyan, Offset(rc.x - hw * 0.5f, rc.y - r * 0.92f), Size(hw, hh), CornerRadius(18f, 18f))
                            drawRoundRect(ink, Offset(rc.x - hw * 0.5f, rc.y - r * 0.92f), Size(hw, hh), CornerRadius(18f, 18f), style = Stroke(5.5f))
                            // Visor eyes
                            drawRoundRect(ink, Offset(rc.x - hw * 0.38f, rc.y - r * 0.72f), Size(hw * 0.76f, r * 0.34f), CornerRadius(10f, 10f))
                            drawCircle(acidLime, r * (0.11f + bass * 0.05f), Offset(rc.x - hw * 0.18f + stereoPan * 10f, rc.y - r * 0.55f))
                            drawCircle(acidLime, r * (0.11f + bass * 0.05f), Offset(rc.x + hw * 0.18f + stereoPan * 10f, rc.y - r * 0.55f))
                            // Singing LED teeth
                            val mouthH = r * (0.16f + mid * 0.18f)
                            drawRoundRect(ochre, Offset(rc.x - hw * 0.30f, rc.y - r * 0.24f), Size(hw * 0.60f, mouthH), CornerRadius(6f, 6f))
                            drawRoundRect(ink, Offset(rc.x - hw * 0.30f, rc.y - r * 0.24f), Size(hw * 0.60f, mouthH), CornerRadius(6f, 6f), style = Stroke(3.5f))
                            // Chest EQ Rack
                            val cw = r * 1.72f; val ch = r * 0.78f
                            val cTop = rc.y + r * 0.12f
                            drawRoundRect(ink, Offset(rc.x - cw * 0.5f, cTop), Size(cw, ch), CornerRadius(14f, 14f))
                            val bands = 6
                            val bw = (cw - 28f) / bands
                            for (b in 0 until bands) {
                                val hFrac = history.getOrElse((b * 5).coerceIn(0, history.lastIndex)) { sRms }.coerceIn(0.15f, 1f)
                                val bh = (ch - 20f) * hFrac
                                val col = listOf(acidLime, cyan, pink, ochre, lilac, mint)[b]
                                drawRoundRect(col, Offset(rc.x - cw * 0.5f + 14f + b * bw + 3f, cTop + ch - 10f - bh), Size(bw - 6f, bh), CornerRadius(4f, 4f))
                            }
                        }

                        // 08. VINYL MONSTER — Chomping LP creature with jagged teeth & googly eyes
                        7 -> {
                            val chomp = bass * 24f + beat * 12f
                            val vc = Offset(cx, cy)
                            rotate(spinDeg * 0.5f, vc) {
                                drawCircle(Color(0xFF222430), r * 1.18f, vc)
                                drawCircle(white, r * 1.18f, vc, style = Stroke(5f))
                                for (g in 1..4) {
                                    drawCircle(white.copy(alpha = 0.20f), r * (0.60f + g * 0.12f), vc, style = Stroke(2f))
                                }
                            }
                            // Googly eyes
                            listOf(vc.x - r * 0.40f, vc.x + r * 0.40f).forEachIndexed { idx, ex ->
                                val ec = Offset(ex, vc.y - r * 0.44f)
                                drawCircle(white, r * 0.28f, ec)
                                drawCircle(ink, r * 0.28f, ec, style = Stroke(4.5f))
                                val pAng = (spinDeg * (if (idx == 0) 2f else -2f)) * (PI / 180f).toFloat()
                                drawCircle(ink, r * 0.11f, ec + Offset(cos(pAng) * r * 0.08f, sin(pAng) * r * 0.08f))
                            }
                            // Chomping jagged mouth
                            val mTop = vc.y + r * 0.06f - chomp * 0.3f
                            val mBot = vc.y + r * 0.48f + chomp
                            drawRoundRect(swissRed, Offset(vc.x - r * 0.68f, mTop), Size(r * 1.36f, mBot - mTop), CornerRadius(14f, 14f))
                            drawRoundRect(white, Offset(vc.x - r * 0.68f, mTop), Size(r * 1.36f, mBot - mTop), CornerRadius(14f, 14f), style = Stroke(4f))
                            for (t in 0..4) {
                                val tx = vc.x - r * 0.54f + t * (r * 0.27f)
                                val tooth = Path().apply {
                                    moveTo(tx - 10f, mTop)
                                    lineTo(tx, mTop + 20f)
                                    lineTo(tx + 10f, mTop)
                                    close()
                                }
                                drawPath(tooth, white)
                            }
                        }

                        // 09. LAVA LAMP — Bouncy colorful neo-brutal blobs rising & merging inside glass
                        8 -> {
                            val lw = r * 1.32f; val lh = r * 2.20f
                            val tl = Offset(cx - lw * 0.5f, cy - lh * 0.5f)
                            drawRoundRect(ink, tl + Offset(8f, 8f), Size(lw, lh), CornerRadius(lw * 0.45f, lw * 0.45f))
                            drawRoundRect(Color(0xFF191B26), tl, Size(lw, lh), CornerRadius(lw * 0.45f, lw * 0.45f))
                            val blobColors = listOf(acidLime, pink, cyan, ochre, lilac)
                            for (b in 0 until 5) {
                                val yOsc = sin(phase * (0.7f + b * 0.22f) + b * 1.4f)
                                val bx = cx + cos(phase * 0.8f + b * 1.9f) * (lw * 0.18f)
                                val by = cy + yOsc * (lh * 0.30f) - bass * 14f
                                val br = r * (0.24f + (if (b % 2 == 0) bass else mid) * 0.22f)
                                drawCircle(blobColors[b], br, Offset(bx, by))
                                drawCircle(ink, br, Offset(bx, by), style = Stroke(3.8f))
                            }
                            drawRoundRect(ink, tl, Size(lw, lh), CornerRadius(lw * 0.45f, lw * 0.45f), style = Stroke(6f))
                            // Top & bottom metal caps
                            drawRoundRect(ochre, Offset(cx - lw * 0.36f, tl.y - 12f), Size(lw * 0.72f, 24f), CornerRadius(8f, 8f))
                            drawRoundRect(ink, Offset(cx - lw * 0.36f, tl.y - 12f), Size(lw * 0.72f, 24f), CornerRadius(8f, 8f), style = Stroke(4.5f))
                            drawRoundRect(ochre, Offset(cx - lw * 0.42f, tl.y + lh - 14f), Size(lw * 0.84f, 28f), CornerRadius(10f, 10f))
                            drawRoundRect(ink, Offset(cx - lw * 0.42f, tl.y + lh - 14f), Size(lw * 0.84f, 28f), CornerRadius(10f, 10f), style = Stroke(4.5f))
                        }

                        // 10. UFO BEAM — Flying saucer tilting & beaming up a spinning neon cube
                        9 -> {
                            val ufoC = Offset(cx + stereoPan * 28f, cy - r * 0.62f + sin(phase * 1.5f) * 10f)
                            val beamSpread = r * (0.75f + bass * 0.55f)
                            val beam = Path().apply {
                                moveTo(ufoC.x - r * 0.35f, ufoC.y + r * 0.14f)
                                lineTo(ufoC.x + r * 0.35f, ufoC.y + r * 0.14f)
                                lineTo(ufoC.x + beamSpread, size.height - 10f)
                                lineTo(ufoC.x - beamSpread, size.height - 10f)
                                close()
                            }
                            drawPath(beam, acidLime.copy(alpha = 0.25f + beat * 0.35f))
                            // Levitating spinning cube inside tractor beam
                            val cubeY = cy + r * 0.45f - bass * 28f
                            rotate(spinDeg * 1.4f, Offset(ufoC.x, cubeY)) {
                                val cs = r * (0.34f + mid * 0.12f)
                                drawRoundRect(pink, Offset(ufoC.x - cs * 0.5f, cubeY - cs * 0.5f), Size(cs, cs), CornerRadius(6f, 6f))
                                drawRoundRect(white, Offset(ufoC.x - cs * 0.5f, cubeY - cs * 0.5f), Size(cs, cs), CornerRadius(6f, 6f), style = Stroke(4f))
                            }
                            // Saucer dome & rim
                            rotate(stereoPan * 14f, ufoC) {
                                drawArc(cyan, 180f, 180f, true, Offset(ufoC.x - r * 0.52f, ufoC.y - r * 0.56f), Size(r * 1.04f, r * 0.82f))
                                drawArc(white, 180f, 180f, false, Offset(ufoC.x - r * 0.52f, ufoC.y - r * 0.56f), Size(r * 1.04f, r * 0.82f), style = Stroke(4f))
                                drawOval(lilac, Offset(ufoC.x - r * 1.05f, ufoC.y - r * 0.24f), Size(r * 2.10f, r * 0.50f))
                                drawOval(white, Offset(ufoC.x - r * 1.05f, ufoC.y - r * 0.24f), Size(r * 2.10f, r * 0.50f), style = Stroke(4.5f))
                                for (l in -2..2) {
                                    val lx = ufoC.x + l * (r * 0.36f)
                                    val lit = ((beatCount + l + 2) % 3 == 0)
                                    drawCircle(if (lit) acidLime else ochre, 7f + treble * 4f, Offset(lx, ufoC.y))
                                }
                            }
                        }

                        // 11. CACTUS FIESTA — Dancing cactus whose arms wave to L/R VU & flower pops!
                        10 -> {
                            val baseC = Offset(cx, cy + r * 0.10f)
                            val sway = sin(phase * 1.6f) * (8f + mid * 14f)
                            // Left & right dancing arms
                            val armLY = baseC.y - r * (0.35f + sLeft * 0.45f)
                            val armRY = baseC.y - r * (0.35f + sRight * 0.45f)
                            drawLine(mint, Offset(baseC.x - r * 0.24f, baseC.y), Offset(baseC.x - r * 0.85f, baseC.y), 26f, StrokeCap.Round)
                            drawLine(mint, Offset(baseC.x - r * 0.85f, baseC.y), Offset(baseC.x - r * 0.85f, armLY), 26f, StrokeCap.Round)
                            drawLine(mint, Offset(baseC.x + r * 0.24f, baseC.y - 10f), Offset(baseC.x + r * 0.85f, baseC.y - 10f), 26f, StrokeCap.Round)
                            drawLine(mint, Offset(baseC.x + r * 0.85f, baseC.y - 10f), Offset(baseC.x + r * 0.85f, armRY), 26f, StrokeCap.Round)
                            // Main trunk
                            drawRoundRect(mint, Offset(baseC.x - r * 0.34f + sway * 0.3f, baseC.y - r * 0.96f), Size(r * 0.68f, r * 1.44f), CornerRadius(r * 0.34f, r * 0.34f))
                            drawRoundRect(ink, Offset(baseC.x - r * 0.34f + sway * 0.3f, baseC.y - r * 0.96f), Size(r * 0.68f, r * 1.44f), CornerRadius(r * 0.34f, r * 0.34f), style = Stroke(5.5f))
                            // Blooming beat flower on head
                            val flC = Offset(baseC.x + sway * 0.4f, baseC.y - r * 1.04f)
                            val flR = r * (0.18f + beat * 0.16f)
                            for (p in 0..4) {
                                val a = (p * 72f + spinDeg * 0.4f) * (PI / 180f).toFloat()
                                drawCircle(pink, flR, flC + Offset(cos(a) * flR, sin(a) * flR))
                            }
                            drawCircle(ochre, flR * 0.7f, flC)
                            // Cute face
                            drawCircle(ink, 6.5f, Offset(baseC.x - r * 0.14f + sway * 0.3f, baseC.y - r * 0.44f))
                            drawCircle(ink, 6.5f, Offset(baseC.x + r * 0.14f + sway * 0.3f, baseC.y - r * 0.44f))
                            drawArc(ink, 10f, 160f, false, Offset(baseC.x - r * 0.16f + sway * 0.3f, baseC.y - r * 0.34f), Size(r * 0.32f, r * (0.16f + mid * 0.14f)), style = Stroke(4.5f, cap = StrokeCap.Round))
                            // Terracotta pot
                            val pot = Path().apply {
                                moveTo(baseC.x - r * 0.62f, baseC.y + r * 0.42f)
                                lineTo(baseC.x + r * 0.62f, baseC.y + r * 0.42f)
                                lineTo(baseC.x + r * 0.46f, baseC.y + r * 1.06f)
                                lineTo(baseC.x - r * 0.46f, baseC.y + r * 1.06f)
                                close()
                            }
                            drawPath(pot, orange); drawPath(pot, ink, style = Stroke(5.5f))
                        }

                        // 12. POP-UP TOAST — Chrome toaster launching happy toast slices on bass!
                        11 -> {
                            val popH = bass * 52f + beat * 34f
                            val toastY = cy - r * 0.38f - popH
                            // Flying smiling toast slice
                            val tw = r * 1.10f; val th = r * 0.96f
                            drawRoundRect(ochre, Offset(cx - tw * 0.5f, toastY), Size(tw, th), CornerRadius(22f, 22f))
                            drawRoundRect(orange, Offset(cx - tw * 0.5f, toastY), Size(tw, th), CornerRadius(22f, 22f), style = Stroke(8f))
                            // Melting butter square
                            drawRoundRect(acidLime, Offset(cx - 18f, toastY + th * 0.22f), Size(36f, 28f), CornerRadius(5f, 5f))
                            drawCircle(ink, 6f, Offset(cx - 26f, toastY + th * 0.55f))
                            drawCircle(ink, 6f, Offset(cx + 26f, toastY + th * 0.55f))
                            drawArc(ink, 15f, 150f, false, Offset(cx - 18f, toastY + th * 0.54f), Size(36f, 22f), style = Stroke(4.5f, cap = StrokeCap.Round))
                            // Toaster body
                            val bodyW = r * 1.85f; val bodyH = r * 1.10f
                            val bodyTop = cy + r * 0.04f
                            drawRoundRect(cyan, Offset(cx - bodyW * 0.5f, bodyTop), Size(bodyW, bodyH), CornerRadius(22f, 22f))
                            drawRoundRect(white, Offset(cx - bodyW * 0.5f, bodyTop), Size(bodyW, bodyH), CornerRadius(22f, 22f), style = Stroke(5f))
                            // Lever knob drops when toast pops
                            drawRoundRect(pink, Offset(cx + bodyW * 0.5f, bodyTop + 18f + (1f - bass) * 40f), Size(22f, 16f), CornerRadius(6f, 6f))
                            drawCircle(if (beat > 0.5f) acidLime else swissRed, 10f, Offset(cx - bodyW * 0.28f, bodyTop + bodyH * 0.5f))
                        }

                        // 13. LAVA VOLCANO — Geometric volcano erupting neon confetti on bass & treble!
                        12 -> {
                            val rumbleX = if (isPlaying) sin(phase * 10f) * bass * 10f else 0f
                            val peakY = cy - r * 0.16f
                            // Erupting confetti particles
                            val cols = listOf(acidLime, pink, ochre, cyan, swissRed)
                            for (p in 0 until 10) {
                                val spread = (p - 4.5f) * 24f
                                val lift = ((phase * 35f + p * 29f) % 140f) * (0.35f + bass * 0.95f)
                                val px = cx + spread * (lift / 95f)
                                val py = peakY - lift
                                val ps = 10f + treble * 10f
                                rotate(spinDeg + p * 35f, Offset(px, py)) {
                                    drawRect(cols[p % cols.size], Offset(px - ps * 0.5f, py - ps * 0.5f), Size(ps, ps))
                                    drawRect(ink, Offset(px - ps * 0.5f, py - ps * 0.5f), Size(ps, ps), style = Stroke(2.5f))
                                }
                            }
                            // Volcano cone
                            val cone = Path().apply {
                                moveTo(cx - r * 0.36f + rumbleX, peakY)
                                lineTo(cx + r * 0.36f + rumbleX, peakY)
                                lineTo(cx + r * 1.38f + rumbleX, size.height - 16f)
                                lineTo(cx - r * 1.38f + rumbleX, size.height - 16f)
                                close()
                            }
                            drawPath(cone, Color(0xFF2B2838))
                            drawPath(cone, ink, style = Stroke(5.5f))
                            // Dripping neon lava cap
                            val lava = Path().apply {
                                moveTo(cx - r * 0.38f + rumbleX, peakY)
                                lineTo(cx + r * 0.38f + rumbleX, peakY)
                                lineTo(cx + r * 0.62f + rumbleX, peakY + r * (0.42f + bass * 0.25f))
                                lineTo(cx + r * 0.16f + rumbleX, peakY + r * 0.28f)
                                lineTo(cx - r * 0.06f + rumbleX, peakY + r * (0.58f + mid * 0.25f))
                                lineTo(cx - r * 0.56f + rumbleX, peakY + r * 0.36f)
                                close()
                            }
                            drawPath(lava, swissRed); drawPath(lava, ink, style = Stroke(4.5f))
                        }

                        // 14. OCTO DRUMMER — Squishy octopus whipping 6 wavy tentacles to audio bands!
                        13 -> {
                            val oc = Offset(cx, cy - r * 0.18f - bass * 12f)
                            for (t in 0 until 6) {
                                val side = (t - 2.5f)
                                val energy = history.getOrElse((t * 5).coerceIn(0, history.lastIndex)) { sRms }
                                val startX = oc.x + side * r * 0.24f
                                val startY = oc.y + r * 0.35f
                                val endX = oc.x + side * r * 0.56f + sin(phase * 2.2f + t) * 26f
                                val endY = oc.y + r * (1.05f - energy * 0.45f)
                                val ctrlX = (startX + endX) * 0.5f + cos(phase * 2f + t) * 24f
                                val ctrlY = (startY + endY) * 0.5f
                                val tent = Path().apply {
                                    moveTo(startX, startY)
                                    quadraticTo(ctrlX, ctrlY, endX, endY)
                                }
                                drawPath(tent, pink, style = Stroke(width = 18f, cap = StrokeCap.Round))
                                drawCircle(acidLime, 7f + treble * 5f, Offset(endX, endY))
                            }
                            drawCircle(pink, r * 0.76f, oc)
                            drawCircle(white, r * 0.76f, oc, style = Stroke(5f))
                            drawCircle(white, r * 0.20f, Offset(oc.x - r * 0.28f, oc.y - r * 0.04f))
                            drawCircle(white, r * 0.20f, Offset(oc.x + r * 0.28f, oc.y - r * 0.04f))
                            drawCircle(ink, r * 0.10f, Offset(oc.x - r * 0.28f + stereoPan * 6f, oc.y - r * 0.04f))
                            drawCircle(ink, r * 0.10f, Offset(oc.x + r * 0.28f + stereoPan * 6f, oc.y - r * 0.04f))
                            drawOval(ink, Offset(oc.x - r * 0.16f, oc.y + r * 0.22f), Size(r * 0.32f, r * (0.14f + mid * 0.20f)))
                        }

                        // 15. 80s SHADES — Oversized sunglasses with live dual-lens spectrum bars!
                        14 -> {
                            val sc = Offset(cx, cy - beat * 10f)
                            val lw = r * 1.18f; val lh = r * 0.88f
                            val lLeft = sc.x - lw - 12f
                            val rLeft = sc.x + 12f
                            val top = sc.y - lh * 0.5f
                            // Bridge + side arms
                            drawLine(ink, Offset(sc.x - 16f, top + 20f), Offset(sc.x + 16f, top + 20f), 14f)
                            listOf(lLeft to sLeft, rLeft to sRight).forEachIndexed { lensIdx, (lx, vu) ->
                                drawRoundRect(ink, Offset(lx + 7f, top + 7f), Size(lw, lh), CornerRadius(18f, 18f))
                                drawRoundRect(Color(0xFF14151E), Offset(lx, top), Size(lw, lh), CornerRadius(18f, 18f))
                                // Live mini EQ inside each lens!
                                val bars = 6
                                val bw = (lw - 24f) / bars
                                for (b in 0 until bars) {
                                    val hFrac = (0.18f + vu * 0.65f + (if (b % 2 == 0) bass else treble) * 0.25f).coerceIn(0.15f, 0.94f)
                                    val bh = (lh - 24f) * hFrac
                                    val col = if (lensIdx == 0) acidLime else pink
                                    drawRoundRect(col, Offset(lx + 12f + b * bw + 2f, top + lh - 12f - bh), Size(bw - 4f, bh), CornerRadius(3f, 3f))
                                }
                                // White reflection glint
                                drawLine(white.copy(alpha = 0.55f), Offset(lx + 16f, top + 14f), Offset(lx + 38f, top + 14f), 6f, StrokeCap.Round)
                                drawRoundRect(ink, Offset(lx, top), Size(lw, lh), CornerRadius(18f, 18f), style = Stroke(7f))
                            }
                        }

                        // 16. ARCADE CHOMP — Neon chomper eating glowing audio pellets!
                        15 -> {
                            val mouthAngle = 14f + mid * 52f + beat * 24f
                            val pacC = Offset(cx - r * 0.42f, cy)
                            // Moving glowing pellets
                            val pelletShift = (phase * 48f) % 44f
                            for (p in 0..4) {
                                val px = pacC.x + r * 0.65f + p * 44f - pelletShift
                                if (px > pacC.x + r * 0.25f && px < size.width - 20f) {
                                    drawCircle(acidLime, 8f + treble * 6f, Offset(px, cy))
                                    drawCircle(white, 8f + treble * 6f, Offset(px, cy), style = Stroke(2.5f))
                                }
                            }
                            drawArc(
                                color = ochre,
                                startAngle = mouthAngle * 0.5f,
                                sweepAngle = 360f - mouthAngle,
                                useCenter = true,
                                topLeft = Offset(pacC.x - r * 0.88f, pacC.y - r * 0.88f),
                                size = Size(r * 1.76f, r * 1.76f)
                            )
                            drawArc(
                                color = white,
                                startAngle = mouthAngle * 0.5f,
                                sweepAngle = 360f - mouthAngle,
                                useCenter = true,
                                topLeft = Offset(pacC.x - r * 0.88f, pacC.y - r * 0.88f),
                                size = Size(r * 1.76f, r * 1.76f),
                                style = Stroke(4.5f)
                            )
                            drawCircle(ink, r * 0.12f, Offset(pacC.x - r * 0.12f, pacC.y - r * 0.42f))
                        }

                        // 17. SKATE OLLIE — Skateboard popping beat-synced ollies with spinning wheels!
                        16 -> {
                            val ollieY = cy + r * 0.35f - bass * 58f - beat * 32f
                            val ollieTilt = -bass * 24f + stereoPan * 14f
                            // Ground rail
                            drawLine(ink, Offset(24f, cy + r * 0.78f), Offset(size.width - 24f, cy + r * 0.78f), 7f, StrokeCap.Round)
                            // Shadow shrinks as board jumps higher
                            val shW = r * (1.5f - bass * 0.5f)
                            drawOval(ink.copy(alpha = 0.28f), Offset(cx - shW, cy + r * 0.68f), Size(shW * 2f, 18f))
                            rotate(ollieTilt, Offset(cx, ollieY)) {
                                val dw = r * 2.25f; val dh = r * 0.34f
                                drawRoundRect(pink, Offset(cx - dw * 0.5f, ollieY - dh * 0.5f), Size(dw, dh), CornerRadius(24f, 24f))
                                drawRoundRect(ink, Offset(cx - dw * 0.5f, ollieY - dh * 0.5f), Size(dw, dh), CornerRadius(24f, 24f), style = Stroke(5.5f))
                                // Lightning stripe
                                drawLine(acidLime, Offset(cx - dw * 0.35f, ollieY), Offset(cx + dw * 0.35f, ollieY), 8f, StrokeCap.Round)
                                // Spinning wheels
                                listOf(cx - dw * 0.30f, cx + dw * 0.30f).forEach { wx ->
                                    val wc = Offset(wx, ollieY + dh * 0.85f)
                                    rotate(spinDeg * 2f, wc) {
                                        drawCircle(cyan, 18f, wc)
                                        drawCircle(ink, 18f, wc, style = Stroke(4.5f))
                                        drawLine(ink, Offset(wc.x - 12f, wc.y), Offset(wc.x + 12f, wc.y), 3.5f)
                                    }
                                }
                            }
                            if (treble > 0.38f) {
                                for (sp in 0..3) {
                                    val sx = cx - r * 0.9f - sp * 14f
                                    val sy = cy + r * 0.55f - sp * 12f
                                    drawCircle(ochre, 6f, Offset(sx, sy))
                                }
                            }
                        }

                        // 18. BOBA BOUNCE — Pastel boba cup with bouncing tapioca pearls!
                        17 -> {
                            val cw = r * 1.45f; val ch = r * 1.75f
                            val top = cy - ch * 0.42f
                            // Giant striped straw
                            drawLine(acidLime, Offset(cx + 12f, top - r * 0.62f), Offset(cx - 12f, top + ch * 0.72f), 20f, StrokeCap.Round)
                            drawLine(ink, Offset(cx + 12f, top - r * 0.62f), Offset(cx - 12f, top + ch * 0.72f), 4f)
                            // Cup trapezoid
                            val cup = Path().apply {
                                moveTo(cx - cw * 0.54f, top)
                                lineTo(cx + cw * 0.54f, top)
                                lineTo(cx + cw * 0.40f, top + ch)
                                lineTo(cx - cw * 0.40f, top + ch)
                                close()
                            }
                            drawPath(cup, Color(0xFFFFE5B8))
                            // Sloshing milk tea wave
                            val liquidTop = top + ch * 0.28f
                            val tilt = stereoPan * 18f
                            val tea = Path().apply {
                                moveTo(cx - cw * 0.50f, liquidTop + tilt)
                                lineTo(cx + cw * 0.50f, liquidTop - tilt)
                                lineTo(cx + cw * 0.40f, top + ch)
                                lineTo(cx - cw * 0.40f, top + ch)
                                close()
                            }
                            drawPath(tea, lilac)
                            // Bouncing boba pearls!
                            for (b in 0 until 8) {
                                val bx = cx - cw * 0.28f + (b % 4) * (cw * 0.19f)
                                val bounce = abs(sin(phase * 2.2f + b * 0.9f)) * (bass * 54f + beat * 28f)
                                val by = top + ch - 22f - (b / 4) * 24f - bounce
                                drawCircle(ink, 11f, Offset(bx, by))
                                drawCircle(white, 3f, Offset(bx - 3f, by - 3f))
                            }
                            drawPath(cup, white, style = Stroke(5.5f, join = StrokeJoin.Round))
                            // Lid rim
                            drawRoundRect(pink, Offset(cx - cw * 0.60f, top - 12f), Size(cw * 1.20f, 22f), CornerRadius(10f, 10f))
                        }

                        // 19. PIZZA GROOVE — Cool pizza slice with speaker pepperonis & bouncing cheese!
                        18 -> {
                            val pc = Offset(cx, cy - bass * 14f)
                            rotate(sin(phase * 1.4f) * (6f + mid * 10f), pc) {
                                val slice = Path().apply {
                                    moveTo(pc.x - r * 1.05f, pc.y - r * 0.72f)
                                    lineTo(pc.x + r * 1.05f, pc.y - r * 0.72f)
                                    lineTo(pc.x, pc.y + r * 1.25f)
                                    close()
                                }
                                drawPath(slice, ochre)
                                drawPath(slice, ink, style = Stroke(6f, join = StrokeJoin.Round))
                                // Crust bar
                                drawRoundRect(orange, Offset(pc.x - r * 1.12f, pc.y - r * 0.96f), Size(r * 2.24f, r * 0.34f), CornerRadius(16f, 16f))
                                drawRoundRect(ink, Offset(pc.x - r * 1.12f, pc.y - r * 0.96f), Size(r * 2.24f, r * 0.34f), CornerRadius(16f, 16f), style = Stroke(5.5f))
                                // Speaker pepperonis pumping on bass
                                listOf(
                                    Offset(pc.x - r * 0.34f, pc.y - r * 0.24f),
                                    Offset(pc.x + r * 0.36f, pc.y - r * 0.14f),
                                    Offset(pc.x - r * 0.04f, pc.y + r * 0.42f)
                                ).forEach { pep ->
                                    val pr = r * (0.20f + bass * 0.08f)
                                    drawCircle(swissRed, pr, pep)
                                    drawCircle(ink, pr, pep, style = Stroke(4f))
                                    drawCircle(ochre, pr * 0.32f, pep)
                                }
                            }
                        }

                        // 20. STORM CLOUD — Puffy cloud zapping acid lightning & neon rain on beat!
                        19 -> {
                            val cc = Offset(cx + stereoPan * 18f, cy - r * 0.38f + sin(phase) * 8f)
                            // Neon rain drops synced to treble
                            for (drop in 0..5) {
                                val dx = cc.x - r * 0.85f + drop * (r * 0.34f)
                                val dy = cc.y + r * 0.45f + ((phase * 60f + drop * 27f) % (r * 1.05f))
                                drawLine(cyan, Offset(dx, dy), Offset(dx - 8f, dy + 16f + treble * 12f), 5f, StrokeCap.Round)
                            }
                            // Giant lightning bolt flashing on beat/bass
                            val boltAlpha = (0.35f + beat * 0.65f).coerceIn(0.35f, 1f)
                            val bolt = Path().apply {
                                moveTo(cc.x + 8f, cc.y + r * 0.22f)
                                lineTo(cc.x - r * 0.32f, cc.y + r * 0.92f)
                                lineTo(cc.x + r * 0.05f, cc.y + r * 0.92f)
                                lineTo(cc.x - r * 0.20f, cc.y + r * 1.56f)
                                lineTo(cc.x + r * 0.36f, cc.y + r * 0.72f)
                                lineTo(cc.x - r * 0.02f, cc.y + r * 0.72f)
                                close()
                            }
                            drawPath(bolt, acidLime.copy(alpha = boltAlpha))
                            drawPath(bolt, white, style = Stroke(4f))
                            // Cloud puffs
                            drawCircle(lilac, r * 0.56f, cc + Offset(-r * 0.54f, r * 0.08f))
                            drawCircle(lilac, r * 0.68f, cc + Offset(0f, -r * 0.10f))
                            drawCircle(lilac, r * 0.52f, cc + Offset(r * 0.56f, r * 0.10f))
                            drawCircle(white, r * 0.68f, cc + Offset(0f, -r * 0.10f), style = Stroke(4f))
                            // Grumpy cool eyebrows + eyes
                            drawLine(ink, Offset(cc.x - 36f, cc.y - 14f), Offset(cc.x - 10f, cc.y - 4f), 6f, StrokeCap.Round)
                            drawLine(ink, Offset(cc.x + 36f, cc.y - 14f), Offset(cc.x + 10f, cc.y - 4f), 6f, StrokeCap.Round)
                            drawCircle(ink, 7f, Offset(cc.x - 22f, cc.y + 4f))
                            drawCircle(ink, 7f, Offset(cc.x + 22f, cc.y + 4f))
                        }

                        // 21. ROCKET BLAST — Retro rocket roaring with bass-driven flame plume!
                        20 -> {
                            val shakeX = if (isPlaying) sin(phase * 14f) * bass * 7f else 0f
                            val rc = Offset(cx + shakeX, cy - r * 0.14f - beat * 16f)
                            // Exhaust flame plume stretches with bass & mid
                            val flameLen = r * (0.65f + bass * 0.95f + mid * 0.35f)
                            val outerFlame = Path().apply {
                                moveTo(rc.x - r * 0.34f, rc.y + r * 0.58f)
                                lineTo(rc.x, rc.y + r * 0.58f + flameLen)
                                lineTo(rc.x + r * 0.34f, rc.y + r * 0.58f)
                                close()
                            }
                            drawPath(outerFlame, orange)
                            val innerFlame = Path().apply {
                                moveTo(rc.x - r * 0.18f, rc.y + r * 0.58f)
                                lineTo(rc.x, rc.y + r * 0.58f + flameLen * 0.65f)
                                lineTo(rc.x + r * 0.18f, rc.y + r * 0.58f)
                                close()
                            }
                            drawPath(innerFlame, acidLime)
                            // Fins
                            val finL = Path().apply {
                                moveTo(rc.x - r * 0.44f, rc.y + r * 0.12f)
                                lineTo(rc.x - r * 0.88f, rc.y + r * 0.72f)
                                lineTo(rc.x - r * 0.40f, rc.y + r * 0.58f)
                                close()
                            }
                            val finR = Path().apply {
                                moveTo(rc.x + r * 0.44f, rc.y + r * 0.12f)
                                lineTo(rc.x + r * 0.88f, rc.y + r * 0.72f)
                                lineTo(rc.x + r * 0.40f, rc.y + r * 0.58f)
                                close()
                            }
                            drawPath(finL, swissRed); drawPath(finL, ink, style = Stroke(5f))
                            drawPath(finR, swissRed); drawPath(finR, ink, style = Stroke(5f))
                            // Rocket hull
                            val hull = Path().apply {
                                moveTo(rc.x, rc.y - r * 1.12f)
                                quadraticTo(rc.x + r * 0.58f, rc.y - r * 0.35f, rc.x + r * 0.44f, rc.y + r * 0.60f)
                                lineTo(rc.x - r * 0.44f, rc.y + r * 0.60f)
                                quadraticTo(rc.x - r * 0.58f, rc.y - r * 0.35f, rc.x, rc.y - r * 1.12f)
                                close()
                            }
                            drawPath(hull, white); drawPath(hull, ink, style = Stroke(5.5f))
                            // Porthole window
                            drawCircle(cyan, r * 0.26f, Offset(rc.x, rc.y - r * 0.16f))
                            drawCircle(ink, r * 0.26f, Offset(rc.x, rc.y - r * 0.16f), style = Stroke(5f))
                        }

                        // 22. RUBBER DUCKIE — Riding a live audio ocean wave & flapping wings!
                        21 -> {
                            val dc = Offset(cx, cy - r * 0.08f + sin(phase * 1.6f) * 14f - bass * 12f)
                            rotate(sin(phase * 1.6f) * 8f, dc) {
                                // Duck body
                                drawOval(ochre, Offset(dc.x - r * 0.82f, dc.y - r * 0.10f), Size(r * 1.64f, r * 0.96f))
                                drawOval(white, Offset(dc.x - r * 0.82f, dc.y - r * 0.10f), Size(r * 1.64f, r * 0.96f), style = Stroke(4.5f))
                                // Head
                                drawCircle(ochre, r * 0.52f, Offset(dc.x - r * 0.32f, dc.y - r * 0.48f))
                                drawCircle(white, r * 0.52f, Offset(dc.x - r * 0.32f, dc.y - r * 0.48f), style = Stroke(4.5f))
                                // Quacking beak opens with treble/mid
                                val beakOpen = mid * 14f
                                drawOval(orange, Offset(dc.x - r * 1.04f, dc.y - r * 0.52f - beakOpen * 0.5f), Size(r * 0.42f, r * 0.24f + beakOpen))
                                // Eye + flapping wing
                                drawCircle(ink, 8f, Offset(dc.x - r * 0.44f, dc.y - r * 0.56f))
                                drawOval(acidLime, Offset(dc.x - r * 0.16f, dc.y + r * 0.10f - mid * 18f), Size(r * 0.68f, r * 0.40f))
                            }
                            // Reactive wave across bottom
                            val wave = Path().apply {
                                moveTo(0f, size.height)
                                for (i in 0..16) {
                                    val wx = (i / 16f) * size.width
                                    val wh = history.getOrElse((i * 2).coerceIn(0, history.lastIndex)) { 0.2f }
                                    val wy = cy + r * 0.62f + sin(phase * 2f + i * 0.6f) * (12f + wh * 24f)
                                    lineTo(wx, wy)
                                }
                                lineTo(size.width, size.height)
                                close()
                            }
                            drawPath(wave, cyan.copy(alpha = 0.88f))
                            drawPath(wave, white, style = Stroke(4f))
                        }

                        // 23. SLOT 777 — Brutalist jackpot reels spinning & flashing on beat!
                        22 -> {
                            val sw = r * 2.15f; val sh = r * 1.50f
                            val tl = Offset(cx - sw * 0.5f, cy - sh * 0.5f)
                            drawRoundRect(ink, tl + Offset(8f, 8f), Size(sw, sh), CornerRadius(18f, 18f))
                            drawRoundRect(swissRed, tl, Size(sw, sh), CornerRadius(18f, 18f))
                            drawRoundRect(ink, tl, Size(sw, sh), CornerRadius(18f, 18f), style = Stroke(5.5f))
                            // 3 Reels
                            val reelW = (sw - 40f) / 3f
                            val symColors = listOf(acidLime, pink, cyan, ochre)
                            for (reel in 0..2) {
                                val rx = tl.x + 14f + reel * (reelW + 6f)
                                val ry = tl.y + 24f
                                val rh = sh - 48f
                                drawRoundRect(white, Offset(rx, ry), Size(reelW, rh), CornerRadius(10f, 10f))
                                drawRoundRect(ink, Offset(rx, ry), Size(reelW, rh), CornerRadius(10f, 10f), style = Stroke(4f))
                                val symIdx = ((beatCount + reel) % symColors.size)
                                val spinShift = sin(phase * (3f + reel) + reel) * (if (isPlaying) 14f else 0f)
                                val sc = Offset(rx + reelW * 0.5f, ry + rh * 0.5f + spinShift)
                                when (symIdx) {
                                    0 -> drawCircle(pink, reelW * 0.28f, sc)
                                    1 -> drawRect(acidLime, Offset(sc.x - reelW * 0.24f, sc.y - reelW * 0.24f), Size(reelW * 0.48f, reelW * 0.48f))
                                    2 -> {
                                        val d = Path().apply {
                                            moveTo(sc.x, sc.y - reelW * 0.30f)
                                            lineTo(sc.x + reelW * 0.28f, sc.y)
                                            lineTo(sc.x, sc.y + reelW * 0.30f)
                                            lineTo(sc.x - reelW * 0.28f, sc.y)
                                            close()
                                        }
                                        drawPath(d, cyan)
                                    }
                                    else -> drawCircle(ochre, reelW * 0.28f, sc)
                                }
                            }
                            // Pull lever bounces down on beat!
                            val leverDrop = beat * 52f
                            drawLine(ink, Offset(tl.x + sw, cy + 16f), Offset(tl.x + sw + 28f, cy - 36f + leverDrop), 8f, StrokeCap.Round)
                            drawCircle(acidLime, 14f, Offset(tl.x + sw + 28f, cy - 36f + leverDrop))
                            drawCircle(ink, 14f, Offset(tl.x + sw + 28f, cy - 36f + leverDrop), style = Stroke(4f))
                        }

                        // 24. GUMBALL GLOBE — 10 neon gumballs rattling & popping inside glass dome!
                        23 -> {
                            val gc = Offset(cx, cy - r * 0.22f)
                            val globeR = r * 0.96f
                            // Base pedestal
                            val base = Path().apply {
                                moveTo(cx - r * 0.52f, gc.y + globeR * 0.78f)
                                lineTo(cx + r * 0.52f, gc.y + globeR * 0.78f)
                                lineTo(cx + r * 0.74f, cy + r * 1.25f)
                                lineTo(cx - r * 0.74f, cy + r * 1.25f)
                                close()
                            }
                            drawPath(base, swissRed); drawPath(base, white, style = Stroke(4.5f))
                            // Glass globe
                            drawCircle(Color(0xFF1F2233), globeR, gc)
                            val ballColors = listOf(acidLime, pink, cyan, ochre, lilac, mint, orange, swissRed, white, pink)
                            for (b in 0 until 10) {
                                val ang = (b * 36f + spinDeg * (if (b % 2 == 0) 0.8f else -0.6f)) * (PI / 180f).toFloat()
                                val dist = globeR * (0.28f + (b % 3) * 0.19f)
                                val popY = -abs(sin(phase * 2.5f + b)) * (bass * 24f + beat * 16f)
                                val bc = Offset(gc.x + cos(ang) * dist, gc.y + sin(ang) * dist * 0.75f + popY * 0.6f)
                                drawCircle(ballColors[b], r * 0.18f, bc)
                                drawCircle(ink, r * 0.18f, bc, style = Stroke(3f))
                            }
                            drawCircle(white, globeR, gc, style = Stroke(5.5f))
                            drawArc(white.copy(alpha = 0.6f), 205f, 55f, false, Offset(gc.x - globeR * 0.82f, gc.y - globeR * 0.82f), Size(globeR * 1.64f, globeR * 1.64f), style = Stroke(7f, cap = StrokeCap.Round))
                        }

                        // 25. CASSETTE BOT — Tape buddy with spinning reel eyes & singing mouth
                        24 -> {
                            val bw = r * 2.15f; val bh = r * 1.48f
                            val tl = Offset(cx - bw * 0.5f, cy - bh * 0.5f - bass * 10f)
                            drawRoundRect(ink, tl + Offset(8f, 8f), Size(bw, bh), CornerRadius(20f, 20f))
                            drawRoundRect(cyan, tl, Size(bw, bh), CornerRadius(20f, 20f))
                            drawRoundRect(ink, tl, Size(bw, bh), CornerRadius(20f, 20f), style = Stroke(6f))
                            drawRoundRect(white, Offset(cx - bw * 0.40f, tl.y + bh * 0.16f), Size(bw * 0.80f, bh * 0.46f), CornerRadius(10f, 10f))
                            drawRoundRect(ink, Offset(cx - bw * 0.40f, tl.y + bh * 0.16f), Size(bw * 0.80f, bh * 0.46f), CornerRadius(10f, 10f), style = Stroke(4.5f))
                            listOf(cx - bw * 0.20f, cx + bw * 0.20f).forEach { ex ->
                                val eyeC = Offset(ex, tl.y + bh * 0.39f)
                                rotate(spinDeg * 1.4f, eyeC) {
                                    drawCircle(ink, r * 0.21f, eyeC)
                                    drawCircle(acidLime, r * 0.12f, eyeC)
                                    drawLine(ink, Offset(ex - r * 0.15f, eyeC.y), Offset(ex + r * 0.15f, eyeC.y), strokeWidth = 3.5f)
                                }
                            }
                            drawArc(ink, 12f, 156f, false, Offset(cx - r * 0.42f, tl.y + bh * 0.64f), Size(r * 0.84f, r * (0.28f + mid * 0.28f)), style = Stroke(6.5f, cap = StrokeCap.Round))
                        }

                        // 26. VINYL SUN — Spinning LP with 16 audio-reactive rays & shades!
                        25 -> {
                            val rays = 16
                            rotate(spinDeg * 0.45f, Offset(cx, cy)) {
                                for (i in 0 until rays) {
                                    val a = (i * (360f / rays)) * (PI / 180f).toFloat()
                                    val e = history.getOrElse((i * 2).coerceIn(0, history.lastIndex)) { bass }
                                    val inner = r * 1.04f
                                    val outer = r * (1.28f + e * 0.46f + beat * 0.14f)
                                    drawLine(if (i % 2 == 0) acidLime else ochre, Offset(cx + cos(a) * inner, cy + sin(a) * inner), Offset(cx + cos(a) * outer, cy + sin(a) * outer), strokeWidth = 8.5f, cap = StrokeCap.Round)
                                }
                            }
                            drawCircle(Color(0xFF1F212B), r * 0.96f, Offset(cx, cy))
                            drawCircle(white, r * 0.96f, Offset(cx, cy), style = Stroke(4.5f))
                            drawCircle(white.copy(alpha = 0.22f), r * 0.72f, Offset(cx, cy), style = Stroke(2.5f))
                            drawCircle(pink, r * 0.46f, Offset(cx, cy))
                            drawCircle(ink, r * 0.12f, Offset(cx, cy))
                        }

                        // 27. CYBER EYE — Pop-art eye with fluttering lashes & stereo-tracking iris!
                        26 -> {
                            val eyeH = r * (0.95f + beat * 0.22f)
                            val eyePath = Path().apply {
                                moveTo(cx - r * 1.48f, cy)
                                quadraticTo(cx, cy - eyeH, cx + r * 1.48f, cy)
                                quadraticTo(cx, cy + eyeH, cx - r * 1.48f, cy)
                                close()
                            }
                            for (lash in -2..2) {
                                val lx = cx + lash * r * 0.36f
                                drawLine(ink, Offset(lx, cy - eyeH * 0.48f), Offset(lx + lash * 12f, cy - eyeH * 0.78f - treble * 18f), 6f, StrokeCap.Round)
                            }
                            drawPath(eyePath, white)
                            drawPath(eyePath, ink, style = Stroke(6.5f))
                            val pupilC = Offset(cx + stereoPan * r * 0.42f, cy)
                            drawCircle(cobalt, r * (0.52f + mid * 0.08f), pupilC)
                            drawCircle(ink, r * (0.52f + mid * 0.08f), pupilC, style = Stroke(5f))
                            drawCircle(ink, r * (0.24f + bass * 0.12f), pupilC)
                            drawCircle(acidLime, r * 0.10f, pupilC + Offset(-r * 0.14f, -r * 0.14f))
                        }

                        // 28. BOOMBOX FACE — Dual pounding woofer eyes + 7-bar vocal EQ grin!
                        27 -> {
                            val bw = r * 2.28f; val bh = r * 1.48f
                            val tl = Offset(cx - bw * 0.5f, cy - bh * 0.5f - beat * 8f)
                            drawRoundRect(lilac, tl, Size(bw, bh), CornerRadius(18f, 18f))
                            drawRoundRect(white, tl, Size(bw, bh), CornerRadius(18f, 18f), style = Stroke(5f))
                            listOf(cx - bw * 0.28f to sLeft, cx + bw * 0.28f to sRight).forEach { (wx, vu) ->
                                val wR = r * (0.36f + bass * 0.12f + vu * 0.06f)
                                drawCircle(ink, wR, Offset(wx, tl.y + bh * 0.42f))
                                drawCircle(acidLime, wR * 0.58f, Offset(wx, tl.y + bh * 0.42f), style = Stroke(5f))
                                drawCircle(pink, wR * 0.26f, Offset(wx, tl.y + bh * 0.42f))
                            }
                            for (b in -3..3) {
                                val mh = r * (0.12f + (if (b % 2 == 0) mid else treble) * 0.30f)
                                drawRoundRect(acidLime, Offset(cx + b * 14f - 5f, tl.y + bh * 0.78f - mh * 0.5f), Size(10f, mh), CornerRadius(3f, 3f))
                            }
                        }

                        // 29. LIGHTNING TOTEM — Triple bolts crackling with live plasma arcs!
                        28 -> {
                            val bolts = listOf(-r * 0.92f to cyan, 0f to acidLime, r * 0.92f to pink)
                            bolts.forEachIndexed { i, (dx, col) ->
                                val sc = (if (i == 1) 1.15f else 0.86f) * (1f + (if (i == 1) bass else treble) * 0.16f)
                                val bx = cx + dx
                                val by = cy - (if (i == 1) beat * 16f else treble * 10f)
                                val bolt = Path().apply {
                                    moveTo(bx + r * 0.18f * sc, by - r * 1.0f * sc)
                                    lineTo(bx - r * 0.45f * sc, by + r * 0.06f * sc)
                                    lineTo(bx + r * 0.06f * sc, by + r * 0.06f * sc)
                                    lineTo(bx - r * 0.18f * sc, by + r * 1.0f * sc)
                                    lineTo(bx + r * 0.45f * sc, by - r * 0.06f * sc)
                                    lineTo(bx - r * 0.06f * sc, by - r * 0.06f * sc)
                                    close()
                                }
                                drawPath(bolt, col)
                                drawPath(bolt, ink, style = Stroke(5f))
                            }
                            if (treble > 0.30f) {
                                drawLine(ochre, Offset(cx - r * 0.85f, cy), Offset(cx + r * 0.85f, cy + sin(phase * 8f) * 20f), 4f)
                            }
                        }

                        // 30. PIXEL HEART — 8-bit heart with double-thump lub-dub & bursting mini hearts!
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
                            val cell = (r * 0.29f) * (0.90f + beat * 0.24f + bass * 0.12f)
                            val startX = cx - (8 * cell) * 0.5f
                            val startY = cy - (7 * cell) * 0.5f
                            // Orbiting pixel sparkles on treble
                            for (p in 0..5) {
                                val a = (p * 60f + spinDeg) * (PI / 180f).toFloat()
                                val rad = r * (1.28f + beat * 0.25f)
                                val px = cx + cos(a) * rad; val py = cy + sin(a) * rad
                                drawRect(if (p % 2 == 0) acidLime else ochre, Offset(px - 7f, py - 7f), Size(14f, 14f))
                            }
                            grid.forEachIndexed { rowIdx, rowStr ->
                                rowStr.forEachIndexed { colIdx, ch ->
                                    if (ch == '1') {
                                        val px = startX + colIdx * cell
                                        val py = startY + rowIdx * cell
                                        val col = when {
                                            rowIdx == 1 && colIdx == 2 -> white
                                            rowIdx <= 1 -> pink
                                            else -> swissRed
                                        }
                                        drawRect(col, Offset(px, py), Size(cell - 2f, cell - 2f))
                                        drawRect(white, Offset(px, py), Size(cell - 2f, cell - 2f), style = Stroke(2f))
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    // Live 3-band Bass/Mid/Treble reactivity LEDs
                    Box(Modifier.size(7.dp).clip(CircleShape).background(if (bass > 0.35f) Color(0xFFCCFF00) else Color(0xFF44485A)))
                    Box(Modifier.size(7.dp).clip(CircleShape).background(if (mid > 0.35f) Color(0xFF7CD4FF) else Color(0xFF44485A)))
                    Box(Modifier.size(7.dp).clip(CircleShape).background(if (treble > 0.35f) Color(0xFFFF9DE2) else Color(0xFF44485A)))
                    Text(
                        text = "${if (isPlaying) "$bpm BPM" else "PAUSED"} · $trackTitle",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = tokens.palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "TAP TO BOUNCE",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                    color = tokens.palette.accent
                )
            }
        }
    }
}

private data class RectFCompat(val l: Float, val t: Float, val w: Float, val h: Float)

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
    val latestTelemetry by rememberUpdatedState(telemetry)

    var sBass by remember { mutableFloatStateOf(0f) }
    var sMid by remember { mutableFloatStateOf(0f) }
    var sTreble by remember { mutableFloatStateOf(0f) }
    var sBeat by remember { mutableFloatStateOf(0f) }
    val energyHistory = remember { mutableStateListOf<Float>().apply { repeat(48) { add(0f) } } }
    val bassHistory = remember { mutableStateListOf<Float>().apply { repeat(48) { add(0f) } } }
    val trebleHistory = remember { mutableStateListOf<Float>().apply { repeat(48) { add(0f) } } }
    var audioAngle by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying) {
        var peakRef = 0.35f
        while (true) {
            if (isPlaying) {
                val t = latestTelemetry
                val rawLoud = maxOf(t.bassEnergy, t.midEnergy, t.trebleEnergy, t.rms)
                peakRef = max(0.22f, max(rawLoud, peakRef * 0.992f))
                val gain = (1f / peakRef).coerceIn(1f, 3.0f)

                val tb = (t.bassEnergy * gain).coerceIn(0f, 1f)
                val tm = (t.midEnergy * gain).coerceIn(0f, 1f)
                val tt = (t.trebleEnergy * gain).coerceIn(0f, 1f)
                sBass = if (tb > sBass) sBass + (tb - sBass) * 0.55f else sBass * 0.84f
                sMid = if (tm > sMid) sMid + (tm - sMid) * 0.50f else sMid * 0.85f
                sTreble = if (tt > sTreble) sTreble + (tt - sTreble) * 0.58f else sTreble * 0.82f
                sBeat = max(t.beatPulse, sBeat * 0.82f).coerceIn(0f, 1f)

                val sampleLoud = ((sBass + sMid + sTreble) / 3f).coerceIn(0f, 1f)
                val signedWave = ((t.leftVu - t.rightVu) * 0.7f + (sBass - sTreble) * 0.85f).coerceIn(-1f, 1f)
                energyHistory.removeAt(0); energyHistory.add(sampleLoud)
                bassHistory.removeAt(0); bassHistory.add(sBass)
                trebleHistory.removeAt(0); trebleHistory.add(signedWave)
                audioAngle = (audioAngle + 1.2f + sampleLoud * 8f + sBeat * 5f) % 360f
            } else {
                sBass *= 0.85f; sMid *= 0.85f; sTreble *= 0.85f; sBeat *= 0.85f
            }
            delay(16L)
        }
    }

    val bass = sBass
    val mid = sMid
    val treble = sTreble
    val beat = sBeat
    val loudness = ((bass + mid + treble) / 3f).coerceIn(0f, 1f)

    fun bandAt(index: Int, total: Int): Float {
        if (!isPlaying) return 0.05f
        val frac = index.toFloat() / (total - 1).coerceAtLeast(1)
        val histVal = energyHistory.getOrElse((frac * (energyHistory.size - 1)).toInt()) { loudness }
        val liveBand = when {
            frac < 0.33f -> bass * 0.72f + histVal * 0.28f
            frac < 0.66f -> mid * 0.72f + histVal * 0.28f
            else -> treble * 0.72f + histVal * 0.28f
        }
        return (liveBand + beat * 0.16f).coerceIn(0.05f, 1f)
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
                                val rad = (min(dx, dy) * 0.16f) * (0.6f + b * 2.0f)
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
    var manualDialFrac by remember { mutableFloatStateOf(0.54f) }
    val bass = if (isPlaying) telemetry.bassEnergy.coerceIn(0f, 1f) else 0f
    val dialPos = if (isPlaying) {
        (manualDialFrac + (telemetry.rightVu - telemetry.leftVu) * 0.08f).coerceIn(0.08f, 0.92f)
    } else manualDialFrac
    val mhzText = String.format(Locale.US, "FM %.1f MHZ", 88.0f + dialPos * 20.0f)

    OrngCard(containerColor = Color(0xFFFF9F68), modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                OrngPillBadge(text = "$mhzText · STEREO", bgColor = Color(0xFF111111), contentColor = Color(0xFFCCFF00), useMono = true)
                OrngPillBadge(text = if (isPlaying) "ON AIR" else "STANDBY", bgColor = if (isPlaying) Color(0xFFCCFF00) else Color.White, contentColor = Color(0xFF111111), useMono = true)
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF141418))
                    .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            manualDialFrac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0.08f, 0.92f)
                        }
                    }
            ) {
                for (i in 1..22) {
                    val x = (i / 23f) * size.width
                    val h = if (i % 4 == 0) size.height * 0.45f else size.height * 0.25f
                    drawLine(Color(0xFFFFFBF0), Offset(x, size.height - h - 8f), Offset(x, size.height - 8f), strokeWidth = 3f)
                }
                val nx = dialPos * size.width
                drawLine(Color(0x55FF4D4D), Offset(nx, 8f), Offset(nx, size.height - 8f), strokeWidth = 14f)
                drawLine(Color(0xFFFF4D4D), Offset(nx, 8f), Offset(nx, size.height - 8f), strokeWidth = 5f, cap = StrokeCap.Round)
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
                    val r = size.minDimension * (0.32f + bass * 0.12f)
                    drawCircle(Color(0xFF2B2B34), r, center)
                    drawCircle(Color(0xFFCCFF00), r, center, style = Stroke(5.5f))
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
    val latestTelemetry by rememberUpdatedState(telemetry)
    LaunchedEffect(isPlaying, bpm) {
        while (isPlaying) {
            angle = (angle + (bpm / 28f) + latestTelemetry.rms * 2.5f) % 360f
            delay(16L)
        }
    }
    val wobble = if (isPlaying) latestTelemetry.bassEnergy * 8f else 0f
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
                val tapePath = Path().apply {
                    moveTo(leftC.x, leftC.y + r)
                    quadraticTo(size.width * 0.5f, leftC.y + r + wobble, rightC.x, rightC.y + r)
                }
                drawPath(tapePath, Color(0xFF111111), style = Stroke(6f, cap = StrokeCap.Round))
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
    var megaBassOn by remember { mutableStateOf(true) }
    val rawBass = if (isPlaying) telemetry.bassEnergy.coerceIn(0f, 1f) else 0f
    val bass = if (megaBassOn) (rawBass * 1.35f).coerceIn(0f, 1f) else rawBass
    val treble = if (isPlaying) telemetry.trebleEnergy.coerceIn(0f, 1f) else 0f

    OrngCard(containerColor = Color(0xFFFF85C8), modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                OrngPillBadge(text = "GHETTOBLASTER 1986", bgColor = Color(0xFF111111), contentColor = Color(0xFFCCFF00), useMono = true)
                OrngPillBadge(
                    text = if (megaBassOn) "MEGA BASS ON" else "BASS ${(bass * 100).toInt()}%",
                    bgColor = if (megaBassOn) Color(0xFFCCFF00) else Color(0xFFFFD84D),
                    contentColor = Color(0xFF111111),
                    useMono = true,
                    modifier = Modifier.clickable { megaBassOn = !megaBassOn }
                )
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
                            val r = size.minDimension * (0.34f + bass * 0.14f)
                            drawCircle(Color(0xFF282833), r, center)
                            drawCircle(if (idx == 0) Color(0xFFCCFF00) else Color(0xFF7CD4FF), r, center, style = Stroke(6f))
                            drawCircle(Color(0xFF111111), r * 0.45f, center)
                            // Tweeter cone in top corner
                            val twC = Offset(if (idx == 0) size.width * 0.22f else size.width * 0.78f, size.height * 0.20f)
                            drawCircle(Color(0xFFFFD84D), 8f + treble * 6f, twC)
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
    val padNames = remember {
        listOf(
            "KICK", "808", "SNARE", "CLAP",
            "HAT-C", "HAT-O", "TOM-L", "TOM-H",
            "CRASH", "RIDE", "RIM", "COWBL",
            "VOX-1", "CHORD", "STAB", "FX"
        )
    }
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
                            val lit = idx == tappedPad || (isPlaying && (idx == step || (telemetry.bassEnergy > 0.45f && idx == (step + 4) % 16)))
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
                                    text = padNames[idx],
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 9.sp),
                                    color = if (lit) Color(0xFF111111) else Color(0xFFCBD5E1),
                                    maxLines = 1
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
    var phosphorIdx by remember { mutableIntStateOf(0) }
    val phosphorColors = listOf(Color(0xFF4BE3B0) to "GREEN", Color(0xFFFFB84D) to "AMBER", Color(0xFF7CD4FF) to "CYAN")
    val (phosphor, phosphorName) = phosphorColors[phosphorIdx % phosphorColors.size]

    val waveBufL = remember { mutableStateListOf<Float>().apply { repeat(44) { add(0f) } } }
    val waveBufR = remember { mutableStateListOf<Float>().apply { repeat(44) { add(0f) } } }
    LaunchedEffect(isPlaying, telemetry.bassEnergy, telemetry.trebleEnergy, telemetry.leftVu, telemetry.rightVu) {
        if (isPlaying) {
            val sL = ((telemetry.leftVu - 0.3f) * 0.9f + (telemetry.bassEnergy - telemetry.trebleEnergy) * 0.7f).coerceIn(-1f, 1f)
            val sR = ((telemetry.rightVu - 0.3f) * 0.9f - (telemetry.bassEnergy - telemetry.midEnergy) * 0.7f).coerceIn(-1f, 1f)
            waveBufL.removeAt(0); waveBufL.add(sL)
            waveBufR.removeAt(0); waveBufR.add(sR)
        }
    }
    OrngCard(containerColor = Color(0xFFD9D6CC), modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                OrngPillBadge(
                    text = "CRT-90 · $phosphorName",
                    bgColor = Color(0xFF111111),
                    contentColor = phosphor,
                    useMono = true,
                    modifier = Modifier.clickable { phosphorIdx = (phosphorIdx + 1) % phosphorColors.size }
                )
                OrngPillBadge(text = "${track.codec.uppercase(Locale.US)} · ${track.bpm} BPM", bgColor = phosphor, contentColor = Color(0xFF111111), useMono = true)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF0A1412))
                    .border(4.dp, Color(0xFF111111), RoundedCornerShape(22.dp))
                    .clickable { phosphorIdx = (phosphorIdx + 1) % phosphorColors.size }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    for (y in 0 until size.height.toInt() step 10) {
                        drawLine(phosphor.copy(alpha = 0.14f), Offset(0f, y.toFloat()), Offset(size.width, y.toFloat()), strokeWidth = 2f)
                    }
                    val cy = size.height / 2f
                    val pL = Path(); val pR = Path()
                    for (i in waveBufL.indices) {
                        val x = (i.toFloat() / (waveBufL.size - 1)) * size.width
                        val yL = cy + (if (isPlaying) waveBufL[i] * size.height * 0.38f else 0f)
                        val yR = cy + (if (isPlaying) waveBufR[i] * size.height * 0.28f else 0f)
                        if (i == 0) { pL.moveTo(x, yL); pR.moveTo(x, yR) } else { pL.lineTo(x, yL); pR.lineTo(x, yR) }
                    }
                    drawPath(pR, phosphor.copy(alpha = 0.42f), style = Stroke(width = 4f, cap = StrokeCap.Round))
                    drawPath(pL, phosphor, style = Stroke(width = 6.5f, cap = StrokeCap.Round))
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
    val tilt = if (isPlaying && !isFlipped) (telemetry.leftVu - telemetry.rightVu) * 7f else 0f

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
    val sway = if (isPlaying && !isFlipped) (telemetry.bassEnergy - 0.3f) * 5f else -2f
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
                    .size((118 + pulse * 18).dp)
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
