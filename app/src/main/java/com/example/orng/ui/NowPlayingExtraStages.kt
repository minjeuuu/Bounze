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
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Palette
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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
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
import androidx.compose.ui.graphics.drawscope.clipRect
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
import com.example.orng.data.AudioImporter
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

private data class BrutalPrintPalette(
    val name: String,
    val paperLight: Color,
    val paperDark: Color,
    val ink: Color,
    val paperWhite: Color,
    val spotA: Color,
    val spotB: Color,
    val spotC: Color,
    val spotD: Color,
    val spotE: Color
)

private val brutalPrintPalettes = listOf(
    BrutalPrintPalette(
        name = "SWISS",
        paperLight = Color(0xFFF6F1E3),
        paperDark = Color(0xFF111216),
        ink = Color(0xFF111111),
        paperWhite = Color(0xFFFAF8F0),
        spotA = Color(0xFFFF3B30), // Swiss Signal Red
        spotB = Color(0xFFCCFF00), // Acid Lime
        spotC = Color(0xFF1D4ED8), // International Cobalt
        spotD = Color(0xFFFFD60A), // Industrial Ochre
        spotE = Color(0xFF00C2FF)  // Cyan Process
    ),
    BrutalPrintPalette(
        name = "RISO",
        paperLight = Color(0xFFF9F4EA),
        paperDark = Color(0xFF12141E),
        ink = Color(0xFF141418),
        paperWhite = Color(0xFFFFFDF7),
        spotA = Color(0xFFFF4D8D), // Fluorescent Pink
        spotB = Color(0xFF00B8D9), // Riso Aqua
        spotC = Color(0xFFFFD84D), // Riso Sunflower
        spotD = Color(0xFF6D28D9), // Risograph Violet
        spotE = Color(0xFFCCFF00)  // Riso Acid
    ),
    BrutalPrintPalette(
        name = "BAUHAUS",
        paperLight = Color(0xFFF2EAD9),
        paperDark = Color(0xFF161513),
        ink = Color(0xFF141312),
        paperWhite = Color(0xFFF7F2E6),
        spotA = Color(0xFFD93829), // Bauhaus Vermilion
        spotB = Color(0xFFEAB308), // Bauhaus Yellow
        spotC = Color(0xFF1E40AF), // Bauhaus Ultramarine
        spotD = Color(0xFFEA580C), // Industrial Rust
        spotE = Color(0xFF94A3B8)  // Concrete Slate
    ),
    BrutalPrintPalette(
        name = "SIGNAL",
        paperLight = Color(0xFFEBECE6),
        paperDark = Color(0xFF0D0E11),
        ink = Color(0xFF0E0F12),
        paperWhite = Color(0xFFF4F5F0),
        spotA = Color(0xFFCCFF00), // Hi-Vis Lime
        spotB = Color(0xFFFF5E1A), // TE Field Orange
        spotC = Color(0xFF00E5FF), // Oscilloscope Cyan
        spotD = Color(0xFFFF85D0), // Signal Magenta
        spotE = Color(0xFFA78BFA)  // Patch Lilac
    )
)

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
                            .border(if (active) 2.2.dp else 1.4.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp))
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

private fun DrawScope.drawHardShadowRect(
    topLeft: Offset,
    size: Size,
    fill: Color,
    outline: Color,
    strokeWidth: Float = 4.5f,
    shadowOffset: Float = 7f,
    shadowColor: Color = Color(0xFF111111)
) {
    drawRect(shadowColor, topLeft + Offset(shadowOffset, shadowOffset), size)
    drawRect(fill, topLeft, size)
    drawRect(outline, topLeft, size, style = Stroke(strokeWidth))
}

private fun DrawScope.drawPrintRegistrationFrame(
    lineCol: Color,
    accentCol: Color,
    beat: Float,
    treble: Float
) {
    val m = 14f
    val arm = 12f + treble * 7f
    val sw = 2.6f
    val c = lineCol.copy(alpha = 0.42f + beat * 0.35f)
    // 4 Corner Press Crop Marks
    drawLine(c, Offset(m, m), Offset(m + arm, m), sw)
    drawLine(c, Offset(m, m), Offset(m, m + arm), sw)
    drawLine(c, Offset(size.width - m, m), Offset(size.width - m - arm, m), sw)
    drawLine(c, Offset(size.width - m, m), Offset(size.width - m, m + arm), sw)
    drawLine(c, Offset(m, size.height - m), Offset(m + arm, size.height - m), sw)
    drawLine(c, Offset(m, size.height - m), Offset(m, size.height - m - arm), sw)
    drawLine(c, Offset(size.width - m, size.height - m), Offset(size.width - m - arm, size.height - m), sw)
    drawLine(c, Offset(size.width - m, size.height - m), Offset(size.width - m, size.height - m - arm), sw)
    // Top-right & bottom-left micro print registration targets
    val r = 4.5f
    val tr = Offset(size.width - 28f, 22f)
    drawCircle(accentCol, r, tr)
    drawCircle(lineCol, r, tr, style = Stroke(1.6f))
    drawLine(lineCol, Offset(tr.x - 8f, tr.y), Offset(tr.x + 8f, tr.y), 1.4f)
    drawLine(lineCol, Offset(tr.x, tr.y - 8f), Offset(tr.x, tr.y + 8f), 1.4f)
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
            "Swiss Grid 01", "Riso Misprint", "Bauhaus Monolith", "Op-Art Moire",
            "Zine Collage", "Brutalist Arch", "Memphis 1984", "Kinetic Checker",
            "Swiss Crosses", "Constructivist", "Halftone Pulse", "Hazard Telemetry",
            "Isometric Stairs", "TE-Field Synth", "Punk Cutout", "Kinetic Louvers",
            "CMYK Target", "Modular Patch", "Ziggurat Eclipse", "Barcode Totem",
            "Radial Shutter", "Split-Flap Grid", "Wireframe Prism", "De Stijl Grid",
            "Vinyl Pressing", "Tape Loop Reel", "Prism Split", "Sawtooth Strips",
            "Brutalist Tower", "Print Proof 2x2",
            "Comic Halftone Pop", "Brutalist Blueprint", "Neo-Memphis Totem",
            "Risograph Sunburst", "Kinetic Tape Grid", "Brutal Glitch Checker"
        )
    }
    var showGridPicker by remember { mutableStateOf(false) }
    var paletteIdx by remember { mutableIntStateOf(0) }
    val safeIdx = selectedBoardIdx.coerceIn(0, boards.lastIndex)
    val pal = brutalPrintPalettes[paletteIdx % brutalPrintPalettes.size]
    val latestTelemetry by rememberUpdatedState(telemetry)

    // 60 FPS Adaptive Audio-Reactive Envelope Engine (auto-gains quiet tracks & punches hard on drops)
    var sBass by remember { mutableFloatStateOf(0f) }
    var sMid by remember { mutableFloatStateOf(0f) }
    var sTreble by remember { mutableFloatStateOf(0f) }
    var sBeat by remember { mutableFloatStateOf(0f) }
    var sLeft by remember { mutableFloatStateOf(0f) }
    var sRight by remember { mutableFloatStateOf(0f) }
    var sRms by remember { mutableFloatStateOf(0f) }
    var tapImpulse by remember { mutableFloatStateOf(0f) }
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
                val targetRms = ((targetBass + targetMid + targetTreble) / 3f).coerceIn(0f, 1f)

                sBass = if (targetBass > sBass) sBass + (targetBass - sBass) * 0.52f else sBass * 0.84f
                sMid = if (targetMid > sMid) sMid + (targetMid - sMid) * 0.48f else sMid * 0.85f
                sTreble = if (targetTreble > sTreble) sTreble + (targetTreble - sTreble) * 0.55f else sTreble * 0.82f
                sBeat = if (targetBeat > sBeat) sBeat + (targetBeat - sBeat) * 0.65f else sBeat * 0.80f
                sLeft = if (targetLeft > sLeft) sLeft + (targetLeft - sLeft) * 0.48f else sLeft * 0.84f
                sRight = if (targetRight > sRight) sRight + (targetRight - sRight) * 0.48f else sRight * 0.84f
                sRms = if (targetRms > sRms) sRms + (targetRms - sRms) * 0.45f else sRms * 0.86f

                val nowBeatHigh = sBeat > 0.60f
                if (nowBeatHigh && !prevBeatHigh) beatCount++
                prevBeatHigh = nowBeatHigh

                val bps = bpm.coerceIn(60, 200) / 60f
                spinDeg = (spinDeg + 0.8f + sRms * 3.8f + sBeat * 3.0f) % 360f
                phase += 0.016f * bps * (0.50f + sRms * 1.65f) * (2f * PI.toFloat())

                if (history.isNotEmpty()) history.removeAt(0)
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
            if (tapImpulse > 0.01f) tapImpulse *= 0.84f else tapImpulse = 0f
            withFrameNanos { }
        }
    }

    val bass = (sBass + tapImpulse * 0.65f).coerceIn(0f, 1f)
    val mid = (sMid + tapImpulse * 0.50f).coerceIn(0f, 1f)
    val treble = (sTreble + tapImpulse * 0.70f).coerceIn(0f, 1f)
    val beat = (sBeat + tapImpulse * 0.85f).coerceIn(0f, 1f)
    val stereoPan = (sRight - sLeft).coerceIn(-1f, 1f)
    val isDarkBoard = safeIdx in setOf(3, 5, 11, 15, 17, 21, 22, 26, 28)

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
                .border(2.6.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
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
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(pal.spotA)
                            .border(1.4.dp, Color(0xFF111111), RoundedCornerShape(6.dp))
                            .bouncyClick {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                paletteIdx = (paletteIdx + 1) % brutalPrintPalettes.size
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Rounded.Palette, contentDescription = "Swap ink palette", tint = Color(0xFF111111), modifier = Modifier.size(11.dp))
                        Text(
                            pal.name,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.5.sp),
                            color = Color(0xFF111111)
                        )
                    }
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
                            .padding(horizontal = 7.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Rounded.GridView, null, tint = Color(0xFFCCFF00), modifier = Modifier.size(11.dp))
                        Text(
                            "${boards.size}",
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
                        .clipToBounds()
                        .background(if (!isDarkBoard) pal.paperLight else pal.paperDark)
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            tapImpulse = 1f
                            beatCount++
                        }
                ) {
                    val w = size.width
                    val h = size.height
                    val cx = w * 0.5f
                    val cy = h * 0.5f
                    val minD = size.minDimension
                    val minDim = minD
                    val bins = latestTelemetry.fftBins.ifEmpty { List(32) { 0.18f } }
                    val ink = pal.ink
                    val paper = pal.paperWhite
                    val lineCol = if (!isDarkBoard) ink else paper
                    val spotA = pal.spotA
                    val spotB = pal.spotB
                    val spotC = pal.spotC
                    val spotD = pal.spotD
                    val spotE = pal.spotE

                    clipRect(0f, 0f, w, h) {
                        // Subtle architectural Swiss grid hairline backdrop on light print boards
                        if (!isDarkBoard) {
                            val gridStep = (minD * 0.125f).coerceAtLeast(24f)
                            val gridCol = ink.copy(alpha = 0.06f)
                            var gx = gridStep
                            while (gx < w) {
                                drawLine(gridCol, Offset(gx, 0f), Offset(gx, h), 1.4f)
                                gx += gridStep
                            }
                            var gy = gridStep
                            while (gy < h) {
                                drawLine(gridCol, Offset(0f, gy), Offset(w, gy), 1.4f)
                                gy += gridStep
                            }
                        }

                        when (safeIdx) {
                            // 01. SWISS GRID 01 — Josef Müller-Brockmann diagonal rhythmic monolith bars
                            0 -> {
                                val cols = 8
                                rotate(-28f, Offset(cx, cy)) {
                                    val totalW = w * 1.35f
                                    val barW = totalW / cols
                                    val startX = cx - totalW * 0.5f
                                    for (i in 0 until cols) {
                                        val energy = history.getOrElse((i * 4).coerceIn(0, history.lastIndex)) { bass }
                                        val barH = h * (0.28f + energy * 0.72f + (if (i % 2 == 0) beat * 0.18f else 0f))
                                        val yPos = cy - barH * 0.5f + sin(phase + i * 0.6f) * 18f
                                        val col = when (i % 4) {
                                            0 -> spotA
                                            1 -> ink
                                            2 -> spotB
                                            else -> spotC
                                        }
                                        drawHardShadowRect(
                                            topLeft = Offset(startX + i * barW + 6f, yPos),
                                            size = Size(barW - 12f, barH),
                                            fill = col,
                                            outline = ink,
                                            strokeWidth = 4.2f,
                                            shadowOffset = 6f
                                        )
                                    }
                                }
                                // Crisp horizontal Swiss editorial rule bar
                                val ruleY = h * 0.80f
                                drawRect(ink, Offset(22f, ruleY), Size(w - 44f, 6f))
                                drawCircle(spotA, 14f + beat * 8f, Offset(w - 44f, ruleY - 20f))
                                drawCircle(ink, 14f + beat * 8f, Offset(w - 44f, ruleY - 20f), style = Stroke(4f))
                            }

                            // 02. RISO MISPRINT — Authentic offset Cyan/Magenta/Lime risograph ink plates
                            1 -> {
                                val misreg = 6f + bass * 26f + beat * 14f
                                val baseR = minD * (0.28f + mid * 0.06f)
                                val c1 = Offset(cx - misreg * 0.7f, cy - misreg * 0.45f)
                                val c2 = Offset(cx + misreg * 0.75f, cy + misreg * 0.40f)
                                val c3 = Offset(cx + stereoPan * 22f, cy - misreg * 0.2f)

                                // Plate 1: Cyan offset disc + diagonal hatch
                                drawCircle(spotE.copy(alpha = 0.72f), baseR, c1)
                                // Plate 2: Magenta/Red offset square rotated
                                rotate(14f + spinDeg * 0.12f, c2) {
                                    drawRect(
                                        spotA.copy(alpha = 0.72f),
                                        Offset(c2.x - baseR * 0.86f, c2.y - baseR * 0.86f),
                                        Size(baseR * 1.72f, baseR * 1.72f)
                                    )
                                }
                                // Plate 3: Acid-Lime intersecting bold Swiss cross
                                val armL = baseR * 1.25f
                                val armT = baseR * 0.36f
                                drawRect(spotB.copy(alpha = 0.80f), Offset(c3.x - armL, c3.y - armT * 0.5f), Size(armL * 2f, armT))
                                drawRect(spotB.copy(alpha = 0.80f), Offset(c3.x - armT * 0.5f, c3.y - armL), Size(armT, armL * 2f))

                                // Keyline black ink overprint registration pass
                                drawCircle(ink, baseR, Offset(cx, cy), style = Stroke(5.5f))
                                drawLine(ink, Offset(cx - armL, cy), Offset(cx + armL, cy), 4f)
                                drawLine(ink, Offset(cx, cy - armL), Offset(cx, cy + armL), 4f)
                                // Halftone corner ink swatch blocks
                                listOf(spotE, spotA, spotB, ink).forEachIndexed { idx, col ->
                                    val sx = 24f + idx * 24f
                                    drawRect(col, Offset(sx, h - 38f), Size(18f, 18f))
                                    drawRect(ink, Offset(sx, h - 38f), Size(18f, 18f), style = Stroke(2.5f))
                                }
                            }

                            // 03. BAUHAUS MONOLITH — Asymmetric Kandinsky/Bayer primary geometry & pendulum
                            2 -> {
                                // Large off-center Ultramarine triangle
                                val triShift = bass * 18f
                                val tri = Path().apply {
                                    moveTo(w * 0.16f, h * 0.80f)
                                    lineTo(w * 0.56f, h * 0.18f - triShift)
                                    lineTo(w * 0.78f, h * 0.80f)
                                    close()
                                }
                                drawPath(tri, spotC)
                                drawPath(tri, ink, style = Stroke(5.5f, join = StrokeJoin.Miter))

                                // Vermilion hemisphere resting on heavy horizontal beam
                                val semiR = minD * (0.20f + mid * 0.06f)
                                drawArc(
                                    color = spotA,
                                    startAngle = 180f,
                                    sweepAngle = 180f,
                                    useCenter = true,
                                    topLeft = Offset(w * 0.14f, h * 0.36f - semiR),
                                    size = Size(semiR * 2f, semiR * 2f)
                                )
                                drawArc(
                                    color = ink,
                                    startAngle = 180f,
                                    sweepAngle = 180f,
                                    useCenter = true,
                                    topLeft = Offset(w * 0.14f, h * 0.36f - semiR),
                                    size = Size(semiR * 2f, semiR * 2f),
                                    style = Stroke(5f)
                                )

                                // Heavy black structural diagonal beam & swinging yellow pendulum
                                drawLine(ink, Offset(w * 0.08f, h * 0.80f), Offset(w * 0.92f, h * 0.80f), 10f)
                                val pivot = Offset(w * 0.76f, h * 0.22f)
                                val swingAng = sin(phase * 1.1f) * (0.35f + mid * 0.35f) + stereoPan * 0.25f
                                val bob = Offset(pivot.x + sin(swingAng) * (minD * 0.36f), pivot.y + cos(swingAng) * (minD * 0.36f))
                                drawLine(ink, pivot, bob, 5.5f)
                                drawCircle(ink, 10f, pivot)
                                drawCircle(ink, minD * 0.11f, bob + Offset(5f, 5f))
                                drawCircle(spotD, minD * 0.11f * (1f + beat * 0.15f), bob)
                                drawCircle(ink, minD * 0.11f * (1f + beat * 0.15f), bob, style = Stroke(5f))
                            }

                            // 04. OP-ART MOIRE — Bridget Riley warping high-contrast wave bands + offset window
                            3 -> {
                                val bands = 16
                                val bandH = h / bands
                                for (i in 0 until bands) {
                                    val yBase = i * bandH
                                    val energy = history.getOrElse((i * 2).coerceIn(0, history.lastIndex)) { mid }
                                    val amp = 8f + energy * 24f + bass * 14f
                                    val p = Path().apply {
                                        moveTo(0f, yBase)
                                        for (s in 0..20) {
                                            val x = (s / 20f) * w
                                            val wy = yBase + sin(phase * 1.4f + s * 0.42f + i * 0.35f) * amp
                                            lineTo(x, wy)
                                        }
                                        lineTo(w, yBase + bandH * 0.56f)
                                        for (s in 20 downTo 0) {
                                            val x = (s / 20f) * w
                                            val wy = yBase + bandH * 0.56f + sin(phase * 1.4f + s * 0.42f + i * 0.35f) * amp
                                            lineTo(x, wy)
                                        }
                                        close()
                                    }
                                    drawPath(p, if (i % 2 == 0) paper else spotB.copy(alpha = 0.85f))
                                }
                                // Floating inverted brutalist optical cutout window tracking stereo pan
                                val winW = minD * (0.44f + beat * 0.08f)
                                val winH = minD * 0.44f
                                val wx = cx - winW * 0.5f + stereoPan * 28f
                                val wy = cy - winH * 0.5f
                                drawHardShadowRect(
                                    topLeft = Offset(wx, wy),
                                    size = Size(winW, winH),
                                    fill = spotA,
                                    outline = paper,
                                    strokeWidth = 5f,
                                    shadowOffset = 9f,
                                    shadowColor = Color.Black
                                )
                                for (k in 0..5) {
                                    val lx = wx + (k + 0.5f) * (winW / 6f)
                                    drawLine(ink, Offset(lx, wy), Offset(lx, wy + winH), 5f + treble * 4f)
                                }
                            }

                            // 05. ZINE COLLAGE — Asymmetric brutalist paper cut strips, checker tape & stamp seal
                            4 -> {
                                // Giant skewed cobalt card
                                rotate(-7f + stereoPan * 4f, Offset(cx, cy)) {
                                    drawHardShadowRect(
                                        topLeft = Offset(w * 0.14f, h * 0.18f),
                                        size = Size(w * 0.66f, h * 0.58f),
                                        fill = spotC,
                                        outline = ink,
                                        strokeWidth = 5.5f,
                                        shadowOffset = 10f
                                    )
                                }
                                // Offset acid-lime horizontal zine strip
                                val stripY = cy - h * 0.08f - bass * 18f
                                rotate(4f, Offset(cx, stripY)) {
                                    drawHardShadowRect(
                                        topLeft = Offset(w * 0.06f, stripY),
                                        size = Size(w * 0.88f, h * 0.22f),
                                        fill = spotB,
                                        outline = ink,
                                        strokeWidth = 5f,
                                        shadowOffset = 7f
                                    )
                                    // Checkerboard strip on left side of lime tape
                                    val cell = (h * 0.11f).coerceAtLeast(10f)
                                    for (c in 0..3) {
                                        drawRect(if (c % 2 == 0) ink else paper, Offset(w * 0.06f + c * cell, stripY), Size(cell, cell))
                                        drawRect(if (c % 2 == 0) paper else ink, Offset(w * 0.06f + c * cell, stripY + cell), Size(cell, cell))
                                    }
                                }
                                // Rotating 12-point Swiss red wax/print stamp seal
                                val sealC = Offset(w * 0.76f, h * 0.28f)
                                val sealR = minD * (0.14f + beat * 0.04f)
                                rotate(spinDeg * 0.5f, sealC) {
                                    val seal = Path()
                                    for (i in 0 until 24) {
                                        val rad = if (i % 2 == 0) sealR else sealR * 0.80f
                                        val a = (i * PI / 12.0).toFloat()
                                        val px = sealC.x + cos(a) * rad
                                        val py = sealC.y + sin(a) * rad
                                        if (i == 0) seal.moveTo(px, py) else seal.lineTo(px, py)
                                    }
                                    seal.close()
                                    drawPath(seal, spotA)
                                    drawPath(seal, ink, style = Stroke(4f))
                                }
                            }

                            // 06. BRUTALIST ARCH — Deep concrete monolithic tunnels receding on sub-bass
                            5 -> {
                                val layers = 6
                                for (i in 0 until layers) {
                                    val frac = i.toFloat() / (layers - 1)
                                    val e = history.getOrElse((i * 5).coerceIn(0, history.lastIndex)) { bass }
                                    val scale = (0.94f - frac * 0.64f) * (1f + e * 0.10f)
                                    val aw = w * 0.84f * scale
                                    val ah = h * 0.86f * scale
                                    val left = cx - aw * 0.5f + stereoPan * (i * 4.5f)
                                    val top = h - ah - 10f
                                    val fillCol = when {
                                        i == layers - 1 -> spotB
                                        i % 2 == 0 -> Color(0xFF232530)
                                        else -> paper
                                    }
                                    val arch = Path().apply {
                                        moveTo(left, h - 10f)
                                        lineTo(left, top + aw * 0.5f)
                                        quadraticTo(left, top, left + aw * 0.5f, top)
                                        quadraticTo(left + aw, top, left + aw, top + aw * 0.5f)
                                        lineTo(left + aw, h - 10f)
                                        close()
                                    }
                                    drawPath(arch, fillCol)
                                    drawPath(arch, if (i % 2 == 0) paper else ink, style = Stroke(4.5f))
                                }
                                // Horizon concrete plinth bar
                                drawRect(spotA, Offset(16f, h - 22f), Size(w - 32f, 12f))
                                drawRect(ink, Offset(16f, h - 22f), Size(w - 32f, 12f), style = Stroke(3.5f))
                            }

                            // 07. MEMPHIS 1984 — Ettore Sottsass Milan graphic poster (zigzags, stripes, stepped block)
                            6 -> {
                                // Diagonal black & white striped slab
                                val slabTl = Offset(w * 0.12f, h * 0.20f)
                                val slabSz = Size(w * 0.44f, h * 0.52f)
                                drawHardShadowRect(slabTl, slabSz, paper, ink, 5f, 8f)
                                clipRect(slabTl.x, slabTl.y, slabTl.x + slabSz.width, slabTl.y + slabSz.height) {
                                    var sx = slabTl.x - slabSz.height
                                    while (sx < slabTl.x + slabSz.width + slabSz.height) {
                                        drawLine(ink, Offset(sx, slabTl.y + slabSz.height), Offset(sx + slabSz.height, slabTl.y), 9f)
                                        sx += 24f
                                    }
                                }
                                // Stepped Memphis staircase block in coral/red
                                val stepBaseX = w * 0.44f + stereoPan * 16f
                                val stepBaseY = h * 0.78f - bass * 16f
                                val stair = Path().apply {
                                    moveTo(stepBaseX, stepBaseY)
                                    lineTo(stepBaseX, stepBaseY - 36f)
                                    lineTo(stepBaseX + 34f, stepBaseY - 36f)
                                    lineTo(stepBaseX + 34f, stepBaseY - 72f)
                                    lineTo(stepBaseX + 68f, stepBaseY - 72f)
                                    lineTo(stepBaseX + 68f, stepBaseY - 108f)
                                    lineTo(stepBaseX + 114f, stepBaseY - 108f)
                                    lineTo(stepBaseX + 114f, stepBaseY)
                                    close()
                                }
                                drawPath(stair, spotA)
                                drawPath(stair, ink, style = Stroke(5f, join = StrokeJoin.Miter))

                                // Kinetic Memphis lightning squiggle
                                val squig = Path().apply {
                                    val sx = w * 0.52f
                                    val sy = h * 0.22f
                                    moveTo(sx, sy)
                                    for (k in 1..6) {
                                        val px = sx + k * 20f
                                        val py = sy + (if (k % 2 == 0) -14f else 14f) * (0.8f + treble * 0.9f)
                                        lineTo(px, py)
                                    }
                                }
                                drawPath(squig, spotB, style = Stroke(12f, cap = StrokeCap.Square, join = StrokeJoin.Miter))
                                drawPath(squig, ink, style = Stroke(4.5f, cap = StrokeCap.Square, join = StrokeJoin.Miter))
                                // Floating cyan disc
                                drawCircle(ink, 24f + beat * 8f, Offset(w * 0.78f + 5f, h * 0.48f + 5f))
                                drawCircle(spotE, 24f + beat * 8f, Offset(w * 0.78f, h * 0.48f))
                                drawCircle(ink, 24f + beat * 8f, Offset(w * 0.78f, h * 0.48f), style = Stroke(4.5f))
                            }

                            // 08. KINETIC CHECKER — Perspective checker field + floating brutalist monolith
                            7 -> {
                                val rows = 6; val cols = 8
                                val cellW = w / cols; val cellH = h / rows
                                val flipParity = beatCount % 2
                                for (r in 0 until rows) {
                                    for (c in 0 until cols) {
                                        val isDarkCell = (r + c + flipParity) % 2 == 0
                                        val col = if (isDarkCell) ink else paper
                                        drawRect(col, Offset(c * cellW, r * cellH), Size(cellW + 1f, cellH + 1f))
                                    }
                                }
                                // Floating skewed acid-lime card with inner brutalist triangle
                                val cardW = w * (0.58f + bass * 0.08f)
                                val cardH = h * (0.48f + mid * 0.06f)
                                rotate(-4f + stereoPan * 6f, Offset(cx, cy)) {
                                    drawHardShadowRect(
                                        topLeft = Offset(cx - cardW * 0.5f, cy - cardH * 0.5f),
                                        size = Size(cardW, cardH),
                                        fill = spotB,
                                        outline = ink,
                                        strokeWidth = 6f,
                                        shadowOffset = 10f
                                    )
                                    val inset = min(cardW, cardH) * 0.28f
                                    drawCircle(spotA, inset * (0.85f + beat * 0.25f), Offset(cx - cardW * 0.16f, cy))
                                    drawCircle(ink, inset * (0.85f + beat * 0.25f), Offset(cx - cardW * 0.16f, cy), style = Stroke(5f))
                                    drawRect(spotC, Offset(cx + cardW * 0.04f, cy - inset), Size(inset * 1.4f, inset * 2f))
                                    drawRect(ink, Offset(cx + cardW * 0.04f, cy - inset), Size(inset * 1.4f, inset * 2f), style = Stroke(5f))
                                }
                            }

                            // 09. SWISS CROSSES — 4x3 modular Swiss cross matrix rotating & scaling per bin
                            8 -> {
                                val cols = 4; val rows = 3
                                val dx = (w - 48f) / cols
                                val dy = (h - 48f) / rows
                                val colors = listOf(spotA, ink, spotC, spotB)
                                for (r in 0 until rows) {
                                    for (c in 0 until cols) {
                                        val idx = r * cols + c
                                        val e = history.getOrElse((idx * 2).coerceIn(0, history.lastIndex)) { mid }
                                        val cellC = Offset(24f + c * dx + dx * 0.5f, 24f + r * dy + dy * 0.5f)
                                        val arm = min(dx, dy) * (0.28f + e * 0.17f)
                                        val thick = arm * 0.42f
                                        val rotAngle = if ((r + c) % 2 == 0) (spinDeg * 0.35f + e * 45f) else -(spinDeg * 0.25f)
                                        rotate(rotAngle, cellC) {
                                            val col = colors[(idx + beatCount) % colors.size]
                                            drawRect(col, Offset(cellC.x - arm, cellC.y - thick * 0.5f), Size(arm * 2f, thick))
                                            drawRect(col, Offset(cellC.x - thick * 0.5f, cellC.y - arm), Size(thick, arm * 2f))
                                            drawRect(ink, Offset(cellC.x - arm, cellC.y - thick * 0.5f), Size(arm * 2f, thick), style = Stroke(3f))
                                            drawRect(ink, Offset(cellC.x - thick * 0.5f, cellC.y - arm), Size(thick, arm * 2f), style = Stroke(3f))
                                        }
                                    }
                                }
                            }

                            // 10. CONSTRUCTIVIST — El Lissitzky "Beat the Whites with the Red Wedge" kinetic poster
                            9 -> {
                                // Massive offset black circle on right
                                val circC = Offset(w * 0.66f, h * 0.50f)
                                val circR = minD * (0.33f + bass * 0.05f)
                                drawCircle(ink, circR, circC)
                                drawCircle(paper, circR * 0.68f, circC, style = Stroke(5f))
                                drawCircle(spotD, circR * 0.30f, circC)

                                // Sharp diagonal crimson wedge thrusting into the circle on beat!
                                val thrust = bass * 34f + beat * 24f
                                val wedge = Path().apply {
                                    moveTo(w * 0.06f, h * 0.22f)
                                    lineTo(w * 0.60f + thrust, h * 0.50f)
                                    lineTo(w * 0.16f, h * 0.78f)
                                    close()
                                }
                                drawPath(wedge, spotA)
                                drawPath(wedge, ink, style = Stroke(5.5f, join = StrokeJoin.Miter))

                                // Architectural constructivist black diagonal girders
                                drawLine(ink, Offset(w * 0.10f, h * 0.88f), Offset(w * 0.88f, h * 0.12f), 8f)
                                drawRect(ink, Offset(w * 0.12f, h * 0.82f), Size(w * 0.36f, 14f))
                                drawRect(spotA, Offset(w * 0.12f + mid * 24f, h * 0.14f), Size(54f, 14f))
                            }

                            // 11. HALFTONE PULSE — Screen-print halftone matrix modulated by concentric audio wave
                            10 -> {
                                val cols = 12; val rows = 9
                                val dx = w / (cols + 1)
                                val dy = h / (rows + 1)
                                for (r in 1..rows) {
                                    for (c in 1..cols) {
                                        val px = c * dx
                                        val py = r * dy
                                        val dist = kotlin.math.hypot(px - cx, py - cy) / (minD * 0.65f)
                                        val wave = (sin(dist * 7f - phase * 2.4f) + 1f) * 0.5f
                                        val maxRad = (min(dx, dy) * 0.48f).coerceAtLeast(1f)
                                        val minRad = minOf(2f, maxRad)
                                        val rad = (min(dx, dy) * (0.12f + wave * (0.28f + bass * 0.24f))).coerceIn(minRad, maxRad)
                                        val col = when {
                                            dist < 0.38f -> spotA
                                            dist < 0.72f -> ink
                                            else -> spotC
                                        }
                                        drawCircle(col, rad, Offset(px, py))
                                    }
                                }
                                // Crisp screen-print border box
                                drawRect(ink, Offset(18f, 18f), Size(w - 36f, h - 36f), style = Stroke(5f))
                            }

                            // 12. HAZARD TELEMETRY — Industrial caution stripes + live brutalist oscilloscope slit
                            11 -> {
                                // Top & bottom diagonal hazard bands
                                val bandH = 32f
                                listOf(12f, h - bandH - 12f).forEach { y ->
                                    clipRect(12f, y, w - 12f, y + bandH) {
                                        drawRect(spotD, Offset(12f, y), Size(w - 24f, bandH))
                                        var x = -bandH
                                        while (x < w + bandH) {
                                            val stripe = Path().apply {
                                                moveTo(x, y + bandH)
                                                lineTo(x + 18f, y + bandH)
                                                lineTo(x + 18f + bandH, y)
                                                lineTo(x + bandH, y)
                                                close()
                                            }
                                            drawPath(stripe, ink)
                                            x += 36f
                                        }
                                    }
                                    drawRect(paper, Offset(12f, y), Size(w - 24f, bandH), style = Stroke(3f))
                                }
                                // Central stark waveform slit
                                val slitTop = h * 0.28f
                                val slitH = h * 0.44f
                                drawRect(Color(0xFF07080C), Offset(18f, slitTop), Size(w - 36f, slitH))
                                drawRect(spotB, Offset(18f, slitTop), Size(w - 36f, slitH), style = Stroke(4.5f))
                                val scope = Path()
                                for (i in history.indices) {
                                    val x = 26f + (i.toFloat() / (history.size - 1)) * (w - 52f)
                                    val sign = if (i % 2 == 0) 1f else -1f
                                    val y = cy + sign * history[i] * (slitH * 0.42f)
                                    if (i == 0) scope.moveTo(x, y) else scope.lineTo(x, y)
                                }
                                drawLine(paper.copy(alpha = 0.25f), Offset(22f, cy), Offset(w - 22f, cy), 2f)
                                drawPath(scope, spotB, style = Stroke(6.5f, cap = StrokeCap.Square, join = StrokeJoin.Miter))
                            }

                            // 13. ISOMETRIC STAIRS — Brutalist extruded 3D geometric blocks climbing diagonally
                            12 -> {
                                val steps = 5
                                val baseW = minD * 0.16f
                                val dx = baseW * 0.866f
                                val dy = baseW * 0.5f
                                for (i in 0 until steps) {
                                    val e = history.getOrElse((i * 6).coerceIn(0, history.lastIndex)) { bass }
                                    val bx = cx + (i - 2) * dx * 1.15f
                                    val by = cy + (2 - i) * dy * 1.15f - e * 38f
                                    val bh = baseW * (0.9f + e * 1.2f)
                                    val topFace = Path().apply {
                                        moveTo(bx, by - dy)
                                        lineTo(bx + dx, by)
                                        lineTo(bx, by + dy)
                                        lineTo(bx - dx, by)
                                        close()
                                    }
                                    val leftFace = Path().apply {
                                        moveTo(bx - dx, by)
                                        lineTo(bx, by + dy)
                                        lineTo(bx, by + dy + bh)
                                        lineTo(bx - dx, by + bh)
                                        close()
                                    }
                                    val rightFace = Path().apply {
                                        moveTo(bx + dx, by)
                                        lineTo(bx, by + dy)
                                        lineTo(bx, by + dy + bh)
                                        lineTo(bx + dx, by + bh)
                                        close()
                                    }
                                    drawPath(topFace, if (i % 2 == 0) spotB else spotD)
                                    drawPath(leftFace, spotC)
                                    drawPath(rightFace, spotA)
                                    val st = Stroke(4f, join = StrokeJoin.Round)
                                    drawPath(topFace, ink, style = st)
                                    drawPath(leftFace, ink, style = st)
                                    drawPath(rightFace, ink, style = st)
                                }
                            }

                            // 14. TE-FIELD SYNTH — Teenage Engineering OP-1 inspired minimalist industrial deck
                            13 -> {
                                val deckW = w * 0.88f; val deckH = h * 0.70f
                                val tl = Offset(cx - deckW * 0.5f, cy - deckH * 0.5f)
                                drawHardShadowRect(tl, Size(deckW, deckH), Color(0xFFE5E4DF), ink, 5f, 8f)
                                // Dark OLED synth window
                                val scr = RectFCompat(tl.x + 16f, tl.y + 16f, deckW * 0.52f, deckH * 0.44f)
                                drawRoundRect(Color(0xFF0E1015), Offset(scr.l, scr.t), Size(scr.w, scr.h), CornerRadius(10f, 10f))
                                drawRoundRect(ink, Offset(scr.l, scr.t), Size(scr.w, scr.h), CornerRadius(10f, 10f), style = Stroke(3.5f))
                                // Live stepped oscilloscope inside OLED
                                val p = Path()
                                for (i in 0 until 16) {
                                    val sx = scr.l + 10f + (i / 15f) * (scr.w - 20f)
                                    val sy = scr.t + scr.h * 0.5f - (history.getOrElse(i * 2) { 0f } - 0.35f) * scr.h * 0.72f
                                    if (i == 0) p.moveTo(sx, sy) else p.lineTo(sx, sy)
                                }
                                drawPath(p, Color(0xFF00E5FF), style = Stroke(4f, cap = StrokeCap.Round))

                                // 4 Iconic TE-style color-coded rotary encoders (Blue, Green, White, Orange)
                                val encColors = listOf(Color(0xFF3B82F6), Color(0xFF22C55E), Color(0xFFFDFCF8), Color(0xFFFF5E1A))
                                val encVals = listOf(bass, mid, treble, beat)
                                val encR = (deckW * 0.068f).coerceAtLeast(16f)
                                for (k in 0..3) {
                                    val ex = scr.l + scr.w + 22f + (k % 2) * (encR * 2.65f) + encR
                                    val ey = scr.t + (k / 2) * (encR * 2.55f) + encR
                                    drawCircle(ink, encR, Offset(ex + 3f, ey + 3f))
                                    drawCircle(encColors[k], encR, Offset(ex, ey))
                                    drawCircle(ink, encR, Offset(ex, ey), style = Stroke(3.2f))
                                    val ang = (-135f + encVals[k] * 270f) * (PI / 180f).toFloat()
                                    drawLine(ink, Offset(ex, ey), Offset(ex + cos(ang) * encR * 0.72f, ey + sin(ang) * encR * 0.72f), 4f, StrokeCap.Round)
                                }

                                // Tactile miniature piano key strip along bottom
                                val keyTop = tl.y + deckH * 0.68f
                                val keyH = deckH * 0.24f
                                val keys = 10
                                val kw = (deckW - 32f) / keys
                                for (k in 0 until keys) {
                                    val kx = tl.x + 16f + k * kw
                                    val pressed = (beatCount + k) % 4 == 0 && isPlaying
                                    drawRoundRect(if (pressed) spotB else paper, Offset(kx + 2f, keyTop), Size(kw - 4f, keyH), CornerRadius(5f, 5f))
                                    drawRoundRect(ink, Offset(kx + 2f, keyTop), Size(kw - 4f, keyH), CornerRadius(5f, 5f), style = Stroke(3f))
                                }
                            }

                            // 15. PUNK CUTOUT — High-contrast ransom-note print geometry & bold X stamps
                            14 -> {
                                val slabs = listOf(
                                    Triple(Offset(w * 0.08f, h * 0.14f), Size(w * 0.56f, h * 0.26f), spotA),
                                    Triple(Offset(w * 0.34f, h * 0.34f), Size(w * 0.58f, h * 0.30f), ink),
                                    Triple(Offset(w * 0.12f, h * 0.58f), Size(w * 0.64f, h * 0.26f), spotB)
                                )
                                val angles = listOf(-4f - bass * 5f, 3f + stereoPan * 5f, -2.5f + mid * 4f)
                                slabs.forEachIndexed { idx, (tl, sz, col) ->
                                    rotate(angles[idx], Offset(tl.x + sz.width * 0.5f, tl.y + sz.height * 0.5f)) {
                                        drawHardShadowRect(tl, sz, col, ink, 5f, 8f)
                                        if (idx == 1) {
                                            // Bold white X inside middle black cutout
                                            val x1 = tl.x + 28f; val x2 = tl.x + sz.width - 28f
                                            val y1 = tl.y + 18f; val y2 = tl.y + sz.height - 18f
                                            drawLine(paper, Offset(x1, y1), Offset(x2, y2), 7f + beat * 5f)
                                            drawLine(paper, Offset(x2, y1), Offset(x1, y2), 7f + beat * 5f)
                                        }
                                    }
                                }
                            }

                            // 16. KINETIC LOUVERS — Architectural dark blinds parting over vivid poster geometry
                            15 -> {
                                // Underlying vivid geometric poster
                                drawCircle(spotA, minD * (0.34f + bass * 0.08f), Offset(cx, cy))
                                drawRect(spotB, Offset(cx - minD * 0.36f, cy - 22f), Size(minD * 0.72f, 44f))
                                // Horizontal architectural slats opening dynamically to audio energy
                                val slats = 11
                                val slotH = h / slats
                                for (i in 0 until slats) {
                                    val e = history.getOrElse((i * 3).coerceIn(0, history.lastIndex)) { mid }
                                    val openFrac = (0.28f + e * 0.55f + beat * 0.15f).coerceIn(0.18f, 0.88f)
                                    val blindH = slotH * (1f - openFrac)
                                    drawRect(pal.paperDark, Offset(0f, i * slotH), Size(w, blindH))
                                    drawLine(paper.copy(alpha = 0.45f), Offset(0f, i * slotH + blindH), Offset(w, i * slotH + blindH), 2.5f)
                                }
                            }

                            // 17. CMYK TARGET — Press-check calibration bullseye + 4 corner ink gauges
                            16 -> {
                                val rings = 5
                                for (i in rings downTo 1) {
                                    val rad = minD * 0.085f * i * (0.94f + (if (i % 2 == 0) bass else treble) * 0.14f)
                                    val col = when (i) {
                                        5 -> paper
                                        4 -> ink
                                        3 -> spotE
                                        2 -> spotA
                                        else -> spotB
                                    }
                                    drawCircle(col, rad, Offset(cx, cy))
                                    drawCircle(ink, rad, Offset(cx, cy), style = Stroke(4f))
                                }
                                // Razor calibration crosshairs extending edge-to-edge
                                drawLine(ink, Offset(14f, cy), Offset(w - 14f, cy), 3.5f)
                                drawLine(ink, Offset(cx, 14f), Offset(cx, h - 14f), 3.5f)
                                // 4 live corner ink calibration bars (Bass, Mid, Treble, Beat)
                                val metrics = listOf(spotE to bass, spotA to mid, spotD to treble, spotB to beat)
                                metrics.forEachIndexed { idx, (col, v) ->
                                    val barW = 14f
                                    val barH = 26f + v * 58f
                                    val bx = if (idx % 2 == 0) 24f else w - 38f
                                    val by = if (idx < 2) 24f else h - 24f - barH
                                    drawRect(col, Offset(bx, by), Size(barW, barH))
                                    drawRect(ink, Offset(bx, by), Size(barW, barH), style = Stroke(2.5f))
                                }
                            }

                            // 18. MODULAR PATCH — Brutalist Eurorack synth panel with live-sagging patch cables!
                            17 -> {
                                val panelPad = 20f
                                drawRect(Color(0xFF1A1C24), Offset(panelPad, panelPad), Size(w - panelPad * 2, h - panelPad * 2))
                                drawRect(paper, Offset(panelPad, panelPad), Size(w - panelPad * 2, h - panelPad * 2), style = Stroke(4f))
                                // 6 Modular jack sockets
                                val jacks = listOf(
                                    Offset(w * 0.24f, h * 0.30f), Offset(w * 0.50f, h * 0.30f), Offset(w * 0.76f, h * 0.30f),
                                    Offset(w * 0.24f, h * 0.70f), Offset(w * 0.50f, h * 0.70f), Offset(w * 0.76f, h * 0.70f)
                                )
                                jacks.forEach { j ->
                                    drawCircle(paper, 16f, j)
                                    drawCircle(ink, 8f, j)
                                    drawCircle(ink, 16f, j, style = Stroke(3f))
                                }
                                // 3 Vivid sagging patch cables swinging with stereoPan & bass
                                val cables = listOf(
                                    Triple(jacks[0], jacks[4], spotB),
                                    Triple(jacks[2], jacks[3], spotA),
                                    Triple(jacks[1], jacks[5], spotE)
                                )
                                cables.forEachIndexed { idx, (a, b, col) ->
                                    val sag = 42f + (if (idx == 0) bass else if (idx == 1) mid else treble) * 58f
                                    val swayX = stereoPan * 36f + sin(phase * 1.8f + idx) * 18f
                                    val ctrl = Offset((a.x + b.x) * 0.5f + swayX, max(a.y, b.y) + sag)
                                    val cable = Path().apply {
                                        moveTo(a.x, a.y)
                                        quadraticTo(ctrl.x, ctrl.y, b.x, b.y)
                                    }
                                    drawPath(cable, Color.Black, style = Stroke(13f, cap = StrokeCap.Round))
                                    drawPath(cable, col, style = Stroke(8f, cap = StrokeCap.Round))
                                    drawCircle(col, 9f, a)
                                    drawCircle(col, 9f, b)
                                }
                            }

                            // 19. ZIGGURAT ECLIPSE — Brutalist stepped pyramid silhouette + rising eclipse disc
                            18 -> {
                                // Rising eclipse sun disc behind stepped ziggurat
                                val sunC = Offset(cx + stereoPan * 20f, h * 0.36f - bass * 26f)
                                val sunR = minD * (0.23f + beat * 0.05f)
                                drawCircle(spotA, sunR, sunC)
                                drawCircle(ink, sunR, sunC, style = Stroke(5f))
                                // Inner eclipse shadow disc
                                drawCircle(pal.paperLight, sunR * 0.62f, sunC + Offset(sunR * 0.22f, -sunR * 0.14f))
                                drawCircle(ink, sunR * 0.62f, sunC + Offset(sunR * 0.22f, -sunR * 0.14f), style = Stroke(4f))

                                // 5-tier stepped brutalist ziggurat
                                val tiers = 5
                                val tierH = (h * 0.44f) / tiers
                                for (t in 0 until tiers) {
                                    val tw = w * (0.86f - t * 0.15f)
                                    val ty = h - 16f - (t + 1) * tierH
                                    val col = if (t % 2 == 0) ink else spotC
                                    drawRect(col, Offset(cx - tw * 0.5f, ty), Size(tw, tierH + 2f))
                                    drawRect(ink, Offset(cx - tw * 0.5f, ty), Size(tw, tierH + 2f), style = Stroke(4f))
                                }
                            }

                            // 20. BARCODE TOTEM — Editorial oversized barcode monolith + sweeping red laser
                            19 -> {
                                val padX = 28f; val padY = 34f
                                val boxW = w - padX * 2f; val boxH = h - padY * 2f
                                drawHardShadowRect(Offset(padX, padY), Size(boxW, boxH), paper, ink, 5f, 8f)
                                val bars = 24
                                val step = (boxW - 24f) / bars
                                for (i in 0 until bars) {
                                    val e = history.getOrElse((i * 1.3f).toInt().coerceIn(0, history.lastIndex)) { mid }
                                    val bw = step * (0.24f + e * 0.64f)
                                    val bh = if (i == 0 || i == bars - 1 || i == bars / 2) boxH - 22f else boxH - 40f
                                    drawRect(if (i % 7 == 0) spotA else ink, Offset(padX + 12f + i * step, padY + 12f), Size(bw, bh))
                                }
                                // Sweeping live red optical scanner laser
                                val scanY = padY + 14f + ((sin(phase * 1.3f) + 1f) * 0.5f) * (boxH - 28f)
                                drawLine(spotA.copy(alpha = 0.35f), Offset(padX - 6f, scanY), Offset(padX + boxW + 6f, scanY), 14f)
                                drawLine(spotA, Offset(padX - 6f, scanY), Offset(padX + boxW + 6f, scanY), 4.5f)
                            }

                            // 21. RADIAL SHUTTER — Mechanical brutalist camera aperture iris clamping on beat!
                            20 -> {
                                val blades = 8
                                val outerR = minD * 0.42f
                                val irisOpen = minD * (0.12f + bass * 0.14f + beat * 0.08f)
                                drawCircle(ink, outerR + 6f, Offset(cx + 6f, cy + 6f))
                                drawCircle(ink, outerR, Offset(cx, cy))
                                rotate(spinDeg * 0.25f, Offset(cx, cy)) {
                                    for (i in 0 until blades) {
                                        val a1 = (i * (360f / blades)) * (PI / 180f).toFloat()
                                        val a2 = ((i + 1) * (360f / blades)) * (PI / 180f).toFloat()
                                        val p1 = Offset(cx + cos(a1) * outerR, cy + sin(a1) * outerR)
                                        val p2 = Offset(cx + cos(a2) * outerR, cy + sin(a2) * outerR)
                                        val pIn = Offset(cx + cos(a1 + 0.55f) * irisOpen, cy + sin(a1 + 0.55f) * irisOpen)
                                        val blade = Path().apply {
                                            moveTo(p1.x, p1.y)
                                            lineTo(p2.x, p2.y)
                                            lineTo(pIn.x, pIn.y)
                                            close()
                                        }
                                        val col = when (i % 3) {
                                            0 -> spotB
                                            1 -> paper
                                            else -> spotE
                                        }
                                        drawPath(blade, col)
                                        drawPath(blade, ink, style = Stroke(4.5f, join = StrokeJoin.Miter))
                                    }
                                }
                                drawCircle(spotA, irisOpen * 0.72f, Offset(cx, cy))
                                drawCircle(ink, irisOpen * 0.72f, Offset(cx, cy), style = Stroke(4.5f))
                            }

                            // 22. SPLIT-FLAP GRID — Mechanical station departure tiles flipping geometric glyphs on beat
                            21 -> {
                                val cols = 4; val rows = 3
                                val gap = 10f
                                val pad = 20f
                                val tw = (w - pad * 2f - gap * (cols - 1)) / cols
                                val th = (h - pad * 2f - gap * (rows - 1)) / rows
                                val glyphs = listOf(spotB, spotA, spotE, spotD)
                                for (r in 0 until rows) {
                                    for (c in 0 until cols) {
                                        val idx = r * cols + c
                                        val x = pad + c * (tw + gap)
                                        val y = pad + r * (th + gap)
                                        val tileC = Offset(x + tw * 0.5f, y + th * 0.5f)
                                        drawRoundRect(Color(0xFF1E202B), Offset(x, y), Size(tw, th), CornerRadius(8f, 8f))
                                        drawRoundRect(paper.copy(alpha = 0.65f), Offset(x, y), Size(tw, th), CornerRadius(8f, 8f), style = Stroke(2.5f))
                                        val mode = (idx + beatCount) % 4
                                        val col = glyphs[(idx + beatCount) % glyphs.size]
                                        val s = min(tw, th) * 0.30f
                                        when (mode) {
                                            0 -> drawCircle(col, s, tileC)
                                            1 -> drawLine(col, Offset(tileC.x - s, tileC.y + s), Offset(tileC.x + s, tileC.y - s), 9f, StrokeCap.Square)
                                            2 -> drawRect(col, Offset(tileC.x - s * 0.8f, tileC.y - s * 0.8f), Size(s * 1.6f, s * 1.6f))
                                            else -> {
                                                val tri = Path().apply {
                                                    moveTo(tileC.x, tileC.y - s)
                                                    lineTo(tileC.x + s, tileC.y + s)
                                                    lineTo(tileC.x - s, tileC.y + s)
                                                    close()
                                                }
                                                drawPath(tri, col)
                                            }
                                        }
                                        // Authentic split-flap horizontal hinge seam across every tile
                                        drawLine(Color.Black, Offset(x, tileC.y), Offset(x + tw, tileC.y), 3.2f)
                                    }
                                }
                            }

                            // 23. WIREFRAME PRISM — Stark vector 3D octahedron & perspective horizon
                            22 -> {
                                // Perspective floor grid
                                val horizonY = h * 0.68f
                                drawLine(spotE, Offset(14f, horizonY), Offset(w - 14f, horizonY), 3f)
                                for (i in -4..4) {
                                    drawLine(spotE.copy(alpha = 0.45f), Offset(cx + i * 28f, horizonY), Offset(cx + i * 110f, h - 10f), 2.2f)
                                }
                                // Rotating 3D octahedron projected cleanly into 2D vector lines
                                val rad = minD * (0.28f + bass * 0.08f)
                                val ry = spinDeg * (PI / 180f).toFloat()
                                val rx = 0.42f + mid * 0.35f
                                val rawVerts = listOf(
                                    Triple(0f, -1.25f, 0f),
                                    Triple(1f, 0f, 0f),
                                    Triple(0f, 0f, 1f),
                                    Triple(-1f, 0f, 0f),
                                    Triple(0f, 0f, -1f),
                                    Triple(0f, 1.25f, 0f)
                                )
                                val proj = rawVerts.map { (vx, vy, vz) ->
                                    val x1 = vx * cos(ry) - vz * sin(ry)
                                    val z1 = vx * sin(ry) + vz * cos(ry)
                                    val y2 = vy * cos(rx) - z1 * sin(rx)
                                    Offset(cx + x1 * rad, cy * 0.88f + y2 * rad)
                                }
                                val edges = listOf(
                                    0 to 1, 0 to 2, 0 to 3, 0 to 4,
                                    5 to 1, 5 to 2, 5 to 3, 5 to 4,
                                    1 to 2, 2 to 3, 3 to 4, 4 to 1
                                )
                                edges.forEachIndexed { idx, (a, b) ->
                                    drawLine(if (idx < 8) spotB else spotA, proj[a], proj[b], 4.5f, StrokeCap.Round)
                                }
                                proj.forEach { pt -> drawCircle(paper, 6f + treble * 3f, pt) }
                            }

                            // 24. DE STIJL GRID — Piet Mondrian live neoplastic composition shifting to Bass/Mid/Treble!
                            23 -> {
                                val pad = 16f
                                val innerW = w - pad * 2f
                                val innerH = h - pad * 2f
                                val x1 = pad + innerW * (0.26f + bass * 0.14f)
                                val x2 = pad + innerW * (0.72f - treble * 0.12f)
                                val y1 = pad + innerH * (0.34f + mid * 0.12f)
                                val y2 = pad + innerH * (0.72f - beat * 0.08f)

                                // Fill Mondrian primary planes
                                drawRect(paper, Offset(pad, pad), Size(innerW, innerH))
                                drawRect(spotA, Offset(pad, pad), Size(x1 - pad, y1 - pad))
                                drawRect(spotC, Offset(x2, y1), Size(pad + innerW - x2, y2 - y1))
                                drawRect(spotD, Offset(x1, y2), Size(x2 - x1, pad + innerH - y2))
                                drawRect(spotB, Offset(x2, pad), Size(pad + innerW - x2, y1 - pad))

                                // Heavy jet-black neoplastic dividing beams
                                val beam = 9f
                                drawLine(ink, Offset(x1, pad), Offset(x1, pad + innerH), beam)
                                drawLine(ink, Offset(x2, pad), Offset(x2, pad + innerH), beam)
                                drawLine(ink, Offset(pad, y1), Offset(pad + innerW, y1), beam)
                                drawLine(ink, Offset(pad, y2), Offset(pad + innerW, y2), beam)
                                drawRect(ink, Offset(pad, pad), Size(innerW, innerH), style = Stroke(beam))
                            }

                            // 25. VINYL PRESSING — Clean Museum-Grade Glossy 180g Black Vinyl + Half-Pulled Sleeve
                            24 -> {
                                val sleeveS = minD * 0.68f
                                val sleeveLeft = cx - sleeveS * 0.74f
                                val sleeveTop = cy - sleeveS * 0.5f
                                val discC = Offset(sleeveLeft + sleeveS * (0.90f + bass * 0.08f), cy)
                                val discR = sleeveS * 0.48f
                                // Deep glossy jet-black 180g vinyl body
                                drawCircle(Color(0xFF090A0D), discR, discC)
                                rotate(spinDeg * 0.85f, discC) {
                                    for (g in 1..12) {
                                        val gf = 0.46f + g * 0.042f
                                        drawCircle(
                                            Color.White.copy(alpha = if (g % 4 == 0) 0.14f else 0.06f),
                                            discR * gf,
                                            discC,
                                            style = Stroke(if (g % 4 == 0) 1.7f else 0.9f)
                                        )
                                    }
                                    drawCircle(Color(0xFF14151C), discR * 0.43f, discC)
                                    drawCircle(spotA, discR * 0.35f, discC)
                                    drawCircle(Color(0xFF111111), discR * 0.35f, discC, style = Stroke(2.2f))
                                    drawLine(Color(0xFF111111), discC, Offset(discC.x + discR * 0.30f, discC.y), 2.5f)
                                }
                                // Stationary 2-lobe diagonal studio lacquer sheen (authentic vinyl gloss!)
                                drawCircle(
                                    brush = Brush.sweepGradient(
                                        0.0f to Color.Transparent,
                                        0.10f to Color.White.copy(alpha = 0.24f),
                                        0.24f to Color.Transparent,
                                        0.52f to Color.Transparent,
                                        0.62f to Color.White.copy(alpha = 0.20f),
                                        0.76f to Color.Transparent,
                                        1.0f to Color.Transparent,
                                        center = discC
                                    ),
                                    radius = discR * 0.96f,
                                    center = discC
                                )
                                drawCircle(Color(0xFF111111), discR, discC, style = Stroke(2.6f))
                                drawCircle(paper, discR * 0.09f, discC)
                                drawCircle(Color(0xFF111111), discR * 0.045f, discC)
                                // Stark architectural sleeve on left
                                drawHardShadowRect(Offset(sleeveLeft, sleeveTop), Size(sleeveS, sleeveS), paper, ink, 5.5f, 8f)
                                drawRect(spotB, Offset(sleeveLeft + 14f, sleeveTop + 14f), Size(sleeveS - 28f, sleeveS * 0.34f))
                                drawRect(ink, Offset(sleeveLeft + 14f, sleeveTop + 14f), Size(sleeveS - 28f, sleeveS * 0.34f), style = Stroke(3.5f))
                                drawCircle(spotC, sleeveS * 0.16f * (1f + beat * 0.10f), Offset(sleeveLeft + sleeveS * 0.30f, sleeveTop + sleeveS * 0.72f))
                                drawCircle(ink, sleeveS * 0.16f * (1f + beat * 0.10f), Offset(sleeveLeft + sleeveS * 0.30f, sleeveTop + sleeveS * 0.72f), style = Stroke(4f))
                            }

                            // 26. TAPE LOOP REEL — Minimalist brutalist studio schematic with live tape strand
                            25 -> {
                                val hubR = minD * 0.25f
                                val leftH = Offset(w * 0.30f, h * 0.44f)
                                val rightH = Offset(w * 0.70f, h * 0.44f)
                                val guideL = Offset(w * 0.24f, h * 0.76f)
                                val guideR = Offset(w * 0.76f, h * 0.76f)
                                val headC = Offset(cx, h * 0.72f - bass * 10f)

                                // Continuous taut magnetic tape loop path
                                val tape = Path().apply {
                                    moveTo(leftH.x - hubR * 0.92f, leftH.y + hubR * 0.2f)
                                    lineTo(guideL.x, guideL.y)
                                    quadraticTo(cx, headC.y + 18f + sin(phase * 4f) * mid * 10f, guideR.x, guideR.y)
                                    lineTo(rightH.x + hubR * 0.92f, rightH.y + hubR * 0.2f)
                                }
                                drawPath(tape, spotA, style = Stroke(6f, cap = StrokeCap.Round))
                                drawCircle(ink, 11f, guideL)
                                drawCircle(ink, 11f, guideR)
                                drawHardShadowRect(Offset(cx - 24f, headC.y - 12f), Size(48f, 24f), spotB, ink, 4f, 4f)

                                listOf(leftH, rightH).forEach { hub ->
                                    rotate(spinDeg, hub) {
                                        drawCircle(ink, hubR + 5f, hub + Offset(5f, 5f))
                                        drawCircle(paper, hubR, hub)
                                        drawCircle(ink, hubR, hub, style = Stroke(5.5f))
                                        for (s in 0..2) {
                                            val a = (s * 120f) * (PI / 180f).toFloat()
                                            drawLine(ink, hub, Offset(hub.x + cos(a) * hubR * 0.86f, hub.y + sin(a) * hubR * 0.86f), 11f, StrokeCap.Butt)
                                        }
                                        drawCircle(spotC, hubR * 0.28f, hub)
                                        drawCircle(ink, hubR * 0.28f, hub, style = Stroke(4f))
                                    }
                                }
                            }

                            // 27. PRISM SPLIT — Stark dark print poster splitting beam into 5 brutalist ink bands
                            26 -> {
                                // Incoming white beam on left
                                val beamInY = cy + 28f
                                drawLine(paper, Offset(0f, beamInY), Offset(cx - minD * 0.14f, cy - 4f), 8f + bass * 6f)
                                // 5 Exiting brutalist spectrum bands on right
                                val bandCols = listOf(spotA, spotD, spotB, spotE, spotC)
                                val spread = 18f + mid * 24f + beat * 12f
                                bandCols.forEachIndexed { idx, col ->
                                    val yEnd = cy - spread * 2f + idx * spread
                                    val band = Path().apply {
                                        moveTo(cx + minD * 0.10f, cy - 12f + idx * 7f)
                                        lineTo(w, yEnd - 10f)
                                        lineTo(w, yEnd + 10f)
                                        lineTo(cx + minD * 0.10f, cy - 5f + idx * 7f)
                                        close()
                                    }
                                    drawPath(band, col)
                                }
                                // Heavy geometric triangle prism in center
                                val pR = minD * (0.28f + beat * 0.04f)
                                val prism = Path().apply {
                                    moveTo(cx, cy - pR)
                                    lineTo(cx + pR * 0.92f, cy + pR * 0.74f)
                                    lineTo(cx - pR * 0.92f, cy + pR * 0.74f)
                                    close()
                                }
                                drawPath(prism, Color(0xFF1A1C26))
                                drawPath(prism, paper, style = Stroke(6f, join = StrokeJoin.Miter))
                            }

                            // 28. SAWTOOTH STRIPS — 5 stacked graphic wave ribbons shifting in phase
                            27 -> {
                                val strips = 5
                                val stripH = (h - 32f) / strips
                                val cols = listOf(spotA, spotB, spotC, spotD, spotE)
                                for (s in 0 until strips) {
                                    val yTop = 16f + s * stripH
                                    val yMid = yTop + stripH * 0.5f
                                    val e = history.getOrElse((s * 6).coerceIn(0, history.lastIndex)) { mid }
                                    val amp = stripH * (0.22f + e * 0.24f)
                                    val toothW = 36f
                                    val shift = ((phase * 30f * (if (s % 2 == 0) 1f else -1f)) % toothW)
                                    val wave = Path().apply {
                                        moveTo(16f, yMid)
                                        var x = 16f - toothW + shift
                                        var toggle = true
                                        while (x < w - 16f + toothW) {
                                            val maxNx = (w - 16f).coerceAtLeast(16f)
                                            val nx = (x + toothW * 0.5f).coerceIn(minOf(16f, maxNx), maxNx)
                                            lineTo(nx, if (toggle) yMid - amp else yMid + amp)
                                            x += toothW * 0.5f
                                            toggle = !toggle
                                        }
                                    }
                                    drawPath(wave, cols[s], style = Stroke(12f, cap = StrokeCap.Square, join = StrokeJoin.Miter))
                                    drawPath(wave, ink, style = Stroke(4f, cap = StrokeCap.Square, join = StrokeJoin.Miter))
                                }
                            }

                            // 29. BRUTALIST TOWER — Architectural concrete facade whose window slots act as live VU
                            28 -> {
                                val tw = w * 0.62f; val th = h * 0.84f
                                val tl = Offset(cx - tw * 0.5f, h - th - 10f)
                                drawHardShadowRect(tl, Size(tw, th), Color(0xFF232530), paper, 4.5f, 9f, Color.Black)
                                val cols = 5; val floors = 8
                                val gap = 8f
                                val ww = (tw - 28f - gap * (cols - 1)) / cols
                                val wh = (th - 36f - gap * (floors - 1)) / floors
                                for (c in 0 until cols) {
                                    val colEnergy = history.getOrElse((c * 6).coerceIn(0, history.lastIndex)) { bass }
                                    val litFloors = (colEnergy * floors + beat * 1.5f).toInt().coerceIn(if (isPlaying) 1 else 0, floors)
                                    for (f in 0 until floors) {
                                        val wy = tl.y + th - 18f - (f + 1) * wh - f * gap
                                        val wx = tl.x + 14f + c * (ww + gap)
                                        val lit = f < litFloors
                                        val wCol = when {
                                            !lit -> Color(0xFF101218)
                                            f >= floors - 2 -> spotA
                                            f >= floors - 4 -> spotD
                                            else -> spotB
                                        }
                                        drawRect(wCol, Offset(wx, wy), Size(ww, wh))
                                        drawRect(ink, Offset(wx, wy), Size(ww, wh), style = Stroke(2.2f))
                                    }
                                }
                                // Rooftop antenna beacon
                                drawLine(paper, Offset(cx, tl.y), Offset(cx, 12f), 4f)
                                drawCircle(if (beat > 0.45f) spotA else spotB, 7f + treble * 4f, Offset(cx, 12f))
                            }

                            // 30. PRINT PROOF 2x2 — Risograph contact sheet of 4 simultaneous graphic mini-posters
                            29 -> {
                                val pad = 16f; val gap = 10f
                                val qw = (w - pad * 2f - gap) * 0.5f
                                val qh = (h - pad * 2f - gap) * 0.5f
                                val activeQuad = beatCount % 4

                                // Quadrant 0: Concentric Arch
                                val q0 = Offset(pad, pad)
                                drawHardShadowRect(q0, Size(qw, qh), if (activeQuad == 0) spotB else paper, ink, 4f, 5f)
                                val aR = min(qw, qh) * (0.34f + bass * 0.08f)
                                drawArc(spotA, 180f, 180f, true, Offset(q0.x + qw * 0.5f - aR, q0.y + qh * 0.72f - aR), Size(aR * 2f, aR * 2f))
                                drawArc(ink, 180f, 180f, true, Offset(q0.x + qw * 0.5f - aR, q0.y + qh * 0.72f - aR), Size(aR * 2f, aR * 2f), style = Stroke(3.5f))

                                // Quadrant 1: Rotating Swiss Cross
                                val q1 = Offset(pad + qw + gap, pad)
                                drawHardShadowRect(q1, Size(qw, qh), if (activeQuad == 1) spotE else spotD, ink, 4f, 5f)
                                val c1 = Offset(q1.x + qw * 0.5f, q1.y + qh * 0.5f)
                                val cr = min(qw, qh) * 0.32f
                                rotate(spinDeg * 0.5f, c1) {
                                    drawRect(ink, Offset(c1.x - cr, c1.y - cr * 0.34f), Size(cr * 2f, cr * 0.68f))
                                    drawRect(ink, Offset(c1.x - cr * 0.34f, c1.y - cr), Size(cr * 0.68f, cr * 2f))
                                }

                                // Quadrant 2: Diagonal Striped Block
                                val q2 = Offset(pad, pad + qh + gap)
                                drawHardShadowRect(q2, Size(qw, qh), if (activeQuad == 2) spotA else spotC, ink, 4f, 5f)
                                for (k in 0..3) {
                                    val barW = (qw - 24f) * (0.3f + history.getOrElse(k * 7) { mid } * 0.7f)
                                    drawRect(paper, Offset(q2.x + 12f, q2.y + 14f + k * ((qh - 28f) / 4f)), Size(barW, 10f))
                                }

                                // Quadrant 3: Offset Target Circle
                                val q3 = Offset(pad + qw + gap, pad + qh + gap)
                                drawHardShadowRect(q3, Size(qw, qh), if (activeQuad == 3) spotD else paper, ink, 4f, 5f)
                                val c3 = Offset(q3.x + qw * 0.5f, q3.y + qh * 0.5f)
                                val r3 = min(qw, qh) * (0.28f + treble * 0.10f)
                                drawCircle(spotA, r3, c3 + Offset(stereoPan * 8f, 0f))
                                drawCircle(ink, r3, c3, style = Stroke(4f))
                                drawCircle(ink, r3 * 0.32f, c3)
                            }
                            // 31. COMIC HALFTONE POP — Hand-crafted Ben-Day comic halftone & action starburst
                            30 -> {
                                drawRect(paper)
                                val dotStep = 18f
                                var gy = 14f
                                while (gy < h - 10f) {
                                    var gx = 14f
                                    while (gx < w - 10f) {
                                        val dist = kotlin.math.hypot(gx - cx, gy - cy) / (minDim * 0.62f)
                                        val r = ((1.05f - dist).coerceIn(0.15f, 1f) * (4.2f + bass * 3.5f))
                                        drawCircle(spotA.copy(alpha = 0.38f), r, Offset(gx, gy))
                                        gx += dotStep
                                    }
                                    gy += dotStep
                                }
                                val spikes = 16
                                val starPath = Path()
                                for (k in 0 until spikes * 2) {
                                    val ang = k * PI / spikes + phase * 0.35
                                    val rad = if (k % 2 == 0) minDim * (0.38f + beat * 0.12f) else minDim * (0.20f + mid * 0.06f)
                                    val px = cx + cos(ang).toFloat() * rad
                                    val py = cy + sin(ang).toFloat() * rad
                                    if (k == 0) starPath.moveTo(px, py) else starPath.lineTo(px, py)
                                }
                                starPath.close()
                                drawPath(starPath, spotB)
                                drawPath(starPath, ink, style = Stroke(5f))
                                drawHardShadowRect(Offset(cx - minDim * 0.24f, cy - 26f), Size(minDim * 0.48f, 52f), spotD, ink, 4.5f, 6f)
                            }
                            // 32. BRUTALIST BLUEPRINT — Architectural technical schematic with concentric callouts
                            31 -> {
                                drawRect(Color(0xFF0E2954))
                                val step = 22f
                                var x = 0f
                                while (x < w) {
                                    drawLine(Color(0x337CD4FF), Offset(x, 0f), Offset(x, h), strokeWidth = 1.2f)
                                    x += step
                                }
                                var y = 0f
                                while (y < h) {
                                    drawLine(Color(0x337CD4FF), Offset(0f, y), Offset(w, y), strokeWidth = 1.2f)
                                    y += step
                                }
                                for (ring in 1..4) {
                                    val rad = minDim * (0.11f * ring + bass * 0.03f * ring)
                                    drawCircle(Color(0xFF7CD4FF), rad, Offset(cx, cy), style = Stroke(if (ring == 3) 3.5f else 1.8f))
                                }
                                drawLine(Color(0xFFCCFF00), Offset(20f, cy), Offset(w - 20f, cy), strokeWidth = 2.5f)
                                drawLine(Color(0xFFCCFF00), Offset(cx, 20f), Offset(cx, h - 20f), strokeWidth = 2.5f)
                                for (b in 0 until 12) {
                                    val amp = bins.getOrElse(b * 2) { 0.2f }
                                    val bw = (w - 64f) / 12f
                                    val bh = (18f + amp * h * 0.28f)
                                    drawRect(Color(0xFFCCFF00), Offset(32f + b * bw + 3f, h - 28f - bh), Size(bw - 6f, bh))
                                }
                            }
                            // 33. NEO-MEMPHIS TOTEM — Bold stacked 1980s Italian geometric totem with zigzag ribbons
                            32 -> {
                                drawRect(paper)
                                val zigPath = Path()
                                for (i in 0..14) {
                                    val zx = 24f + i * ((w - 48f) / 14f)
                                    val zy = h * 0.22f + (if (i % 2 == 0) -14f else 14f) + sin(phase * 2f + i) * 6f
                                    if (i == 0) zigPath.moveTo(zx, zy) else zigPath.lineTo(zx, zy)
                                }
                                drawPath(zigPath, spotA, style = Stroke(5.5f))
                                drawHardShadowRect(Offset(cx - 54f, cy - 86f), Size(108f, 68f), spotB, ink, 4.5f, 7f)
                                drawCircle(spotD, 46f + bass * 16f, Offset(cx + stereoPan * 18f, cy + 20f))
                                drawCircle(ink, 46f + bass * 16f, Offset(cx + stereoPan * 18f, cy + 20f), style = Stroke(4.5f))
                                drawHardShadowRect(Offset(cx - 76f, cy + 68f), Size(152f, 34f), spotE, ink, 4.5f, 6f)
                            }
                            // 34. RISOGRAPH SUNBURST — Offset two-ink print misregistration rays
                            33 -> {
                                drawRect(paper)
                                val rayCount = 18
                                for (r in 0 until rayCount) {
                                    val a0 = (r * 2f * PI.toFloat() / rayCount) + spinDeg * 0.012f
                                    val a1 = a0 + (PI.toFloat() / rayCount) * 0.72f
                                    val p = Path().apply {
                                        moveTo(cx, cy)
                                        lineTo(cx + cos(a0) * minDim * 0.65f, cy + sin(a0) * minDim * 0.65f)
                                        lineTo(cx + cos(a1) * minDim * 0.65f, cy + sin(a1) * minDim * 0.65f)
                                        close()
                                    }
                                    drawPath(p, if (r % 2 == 0) spotB.copy(alpha = 0.85f) else spotA.copy(alpha = 0.75f))
                                }
                                drawCircle(paper, minDim * (0.18f + beat * 0.07f), Offset(cx, cy))
                                drawCircle(ink, minDim * (0.18f + beat * 0.07f), Offset(cx, cy), style = Stroke(5f))
                                drawCircle(spotD, minDim * 0.08f, Offset(cx + 5f, cy + 5f))
                            }
                            // 35. KINETIC TAPE GRID — Brutalist studio patch matrix with pulsing LED cells
                            34 -> {
                                drawRect(Color(0xFF14151E))
                                val cols = 6
                                val rows = 4
                                val pad = 22f
                                val cw = (w - pad * 2f - (cols - 1) * 8f) / cols
                                val ch = (h - pad * 2f - (rows - 1) * 8f) / rows
                                for (row in 0 until rows) {
                                    for (col in 0 until cols) {
                                        val idx = row * cols + col
                                        val energy = bins.getOrElse(idx % bins.size) { 0.2f }
                                        val lit = energy > 0.28f || ((idx + (phase * 4f).toInt()) % 7 == 0)
                                        val fill = when {
                                            !lit -> Color(0xFF232638)
                                            idx % 3 == 0 -> spotB
                                            idx % 3 == 1 -> spotA
                                            else -> spotD
                                        }
                                        val ox = pad + col * (cw + 8f)
                                        val oy = pad + row * (ch + 8f)
                                        drawRect(fill, Offset(ox, oy), Size(cw, ch))
                                        drawRect(Color(0xFF111111), Offset(ox, oy), Size(cw, ch), style = Stroke(3f))
                                    }
                                }
                            }
                            // 36. BRUTAL GLITCH CHECKER — Skewed kinetic checkerboard with hard offset slices
                            else -> {
                                drawRect(paper)
                                val cols = 8
                                val rows = 6
                                val cw = w / cols
                                val ch = h / rows
                                for (r in 0 until rows) {
                                    val shift = if (r % 2 == 0) (bass * 18f) else (-mid * 18f)
                                    for (c in -1..cols) {
                                        if ((r + c) % 2 == 0) {
                                            val fill = when {
                                                r == 2 && beat > 0.45f -> spotB
                                                r == 3 && treble > 0.40f -> spotA
                                                else -> ink
                                            }
                                            drawRect(fill, Offset(c * cw + shift, r * ch), Size(cw, ch))
                                        }
                                    }
                                }
                                drawHardShadowRect(Offset(cx - 64f, cy - 34f), Size(128f, 68f), spotD, ink, 5f, 7f)
                            }
                        }

                        drawPrintRegistrationFrame(lineCol, spotB, beat, treble)
                    }
                }

                InStageBrutalGridPicker(
                    visible = showGridPicker,
                    title = "NEO-BRUTAL PRINTS (${boards.size})",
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
                    Box(Modifier.size(7.dp).clip(CircleShape).background(if (bass > 0.35f) pal.spotB else Color(0xFF44485A)))
                    Box(Modifier.size(7.dp).clip(CircleShape).background(if (mid > 0.35f) pal.spotE else Color(0xFF44485A)))
                    Box(Modifier.size(7.dp).clip(CircleShape).background(if (treble > 0.35f) pal.spotA else Color(0xFF44485A)))
                    Text(
                        text = "${if (isPlaying) "$bpm BPM" else "PAUSED"} · $trackTitle",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = tokens.palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "ED. ${String.format(Locale.US, "%02d", safeIdx + 1)} // ${pal.name}",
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
                if (energyHistory.isNotEmpty()) energyHistory.removeAt(0); energyHistory.add(sampleLoud)
                if (bassHistory.isNotEmpty()) bassHistory.removeAt(0); bassHistory.add(sBass)
                if (trebleHistory.isNotEmpty()) trebleHistory.removeAt(0); trebleHistory.add(signedWave)
                audioAngle = (audioAngle + 1.2f + sampleLoud * 8f + sBeat * 5f) % 360f
            } else {
                sBass *= 0.85f; sMid *= 0.85f; sTreble *= 0.85f; sBeat *= 0.85f
            }
            withFrameNanos { }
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
                .border(2.6.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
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
                            val maxH = (size.height * 0.92f).coerceAtLeast(1f)
                            val minH = minOf(8f, maxH)
                            for (i in 0 until cols) {
                                val h = (size.height * 0.88f * bandAt(i, cols)).coerceIn(minH, maxH)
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
    var isFmBand by remember { mutableStateOf(true) }
    val bass = if (isPlaying) telemetry.bassEnergy.coerceIn(0f, 1f) else 0f
    val dialPos = if (isPlaying) {
        (manualDialFrac + (telemetry.rightVu - telemetry.leftVu) * 0.08f).coerceIn(0.08f, 0.92f)
    } else manualDialFrac
    val bandText = if (isFmBand) {
        String.format(Locale.US, "FM %.1f MHZ", 88.0f + dialPos * 20.0f)
    } else {
        String.format(Locale.US, "AM %d KHZ", (540 + dialPos * 1060).toInt())
    }

    OrngCard(containerColor = Color(0xFFFF9F68), modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                OrngPillBadge(
                    text = "$bandText · STEREO",
                    bgColor = Color(0xFF111111),
                    contentColor = Color(0xFFCCFF00),
                    useMono = true,
                    modifier = Modifier.clickable { isFmBand = !isFmBand }
                )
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
                // Warm vintage backlit amber glow bar
                drawRect(Color(0x22FFD84D), Offset(0f, 0f), Size(size.width, size.height))
                for (i in 1..26) {
                    val x = (i / 27f) * size.width
                    val h = if (i % 4 == 0) size.height * 0.48f else size.height * 0.24f
                    drawLine(if (i % 4 == 0) Color(0xFFFFD84D) else Color(0x99FFFBF0), Offset(x, size.height - h - 8f), Offset(x, size.height - 8f), strokeWidth = if (i % 4 == 0) 3.2f else 2f)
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
                    // Perforated industrial speaker grille dots
                    val step = 18f
                    var gx = 16f
                    while (gx < size.width - 12f) {
                        var gy = 16f
                        while (gy < size.height - 12f) {
                            drawCircle(Color(0x33FFFFFF), 2.5f, Offset(gx, gy))
                            gy += step
                        }
                        gx += step
                    }
                    val r = size.minDimension * (0.32f + bass * 0.12f)
                    drawCircle(Color(0xFF2B2B34), r, center)
                    drawCircle(Color(0xFFCCFF00), r, center, style = Stroke(5.5f))
                    drawCircle(Color(0xFF111111), r * 0.42f, center)
                }
                GenerativeAlbumCover(track = track, size = 108.dp, cornerRadius = 54.dp)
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
    var highSpeedIps by remember { mutableStateOf(true) }
    var angle by remember { mutableFloatStateOf(0f) }
    val latestTelemetry by rememberUpdatedState(telemetry)
    val tapePath = remember { Path() }
    LaunchedEffect(isPlaying, bpm, highSpeedIps) {
        var lastNs = 0L
        while (isPlaying) {
            withFrameNanos { nowNs ->
                val dt = if (lastNs == 0L) 0.016f else ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNs = nowNs
                val speedMult = if (highSpeedIps) 1.35f else 0.72f
                val degPerSec = ((bpm * 2.15f) + latestTelemetry.rms * 150f) * speedMult
                angle = (angle + degPerSec * dt) % 360f
            }
        }
    }
    val wobble = if (isPlaying) latestTelemetry.bassEnergy * 9f else 0f
    OrngCard(containerColor = Color(0xFFE7E5DC), modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                OrngPillBadge(
                    text = if (highSpeedIps) "REEL-TO-REEL · 15 IPS" else "REEL-TO-REEL · 7.5 IPS",
                    bgColor = Color(0xFF111111),
                    contentColor = Color(0xFF7CD4FF),
                    useMono = true,
                    modifier = Modifier.clickable { highSpeedIps = !highSpeedIps }
                )
                OrngPillBadge(text = "${track.bpm} BPM", bgColor = Color(0xFFFFD84D), contentColor = Color(0xFF111111), useMono = true)
            }
            Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
                val r = size.minDimension * 0.36f
                val leftC = Offset(size.width * 0.28f, size.height * 0.46f)
                val rightC = Offset(size.width * 0.72f, size.height * 0.46f)
                // Corner brushed-steel faceplate bolts
                listOf(Offset(10f, 10f), Offset(size.width - 10f, 10f), Offset(10f, size.height - 10f), Offset(size.width - 10f, size.height - 10f)).forEach { b ->
                    drawCircle(Color(0xFF6B7280), 5f, b)
                    drawCircle(Color(0xFF111111), 5f, b, style = Stroke(1.5f))
                }
                listOf(leftC, rightC).forEach { c ->
                    rotate(angle, c) {
                        drawCircle(Color(0xFF18181D), r, c)
                        drawCircle(Color(0xFF7CD4FF), r * 0.85f, c, style = Stroke(6f))
                        for (s in 0..2) {
                            val a = (s * 120f) * (PI / 180f).toFloat()
                            drawLine(Color(0xFFFFFBF0), c, Offset(c.x + cos(a) * r * 0.75f, c.y + sin(a) * r * 0.75f), strokeWidth = 10f, cap = StrokeCap.Round)
                        }
                        drawCircle(Color(0xFFFFD84D), r * 0.22f, c)
                        drawCircle(Color(0xFF111111), r * 0.08f, c)
                    }
                }
                tapePath.reset()
                tapePath.moveTo(leftC.x, leftC.y + r)
                tapePath.quadraticTo(size.width * 0.5f, leftC.y + r + wobble, rightC.x, rightC.y + r)
                drawPath(tapePath, Color(0xFF111111), style = Stroke(6f, cap = StrokeCap.Round))
                // Magnetic playback head block
                drawRoundRect(Color(0xFF282A36), Offset(size.width * 0.5f - 18f, leftC.y + r - 8f), Size(36f, 18f), CornerRadius(4f, 4f))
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
                            drawCircle(Color(0xFF3E4154), r * 0.70f, center, style = Stroke(3f))
                            drawCircle(Color(0xFF111111), r * 0.42f, center)
                            val twC = Offset(if (idx == 0) size.width * 0.22f else size.width * 0.78f, size.height * 0.20f)
                            drawCircle(Color(0xFFFFD84D), 8f + treble * 6f, twC)
                            drawCircle(Color(0xFF111111), 3f, twC)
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
    var bankB by remember { mutableStateOf(false) }
    val padNamesA = remember {
        listOf(
            "KICK", "808", "SNARE", "CLAP",
            "HAT-C", "HAT-O", "TOM-L", "TOM-H",
            "CRASH", "RIDE", "RIM", "COWBL",
            "VOX-1", "CHORD", "STAB", "FX"
        )
    }
    val padNamesB = remember {
        listOf(
            "SUB", "PUNCH", "SNAP", "SHKR",
            "PERC1", "PERC2", "CONGA", "BONG",
            "BELL", "ZAP", "RISER", "DROP",
            "CHOP1", "CHOP2", "SYNTH", "TAPE"
        )
    }
    val padNames = if (bankB) padNamesB else padNamesA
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
                OrngPillBadge(
                    text = if (bankB) "MPC-16 · BANK B" else "MPC-16 · BANK A",
                    bgColor = Color(0xFFCCFF00),
                    contentColor = Color(0xFF111111),
                    useMono = true,
                    modifier = Modifier.clickable { bankB = !bankB }
                )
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
            // Live 16-step sequencer LED chase bar
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                for (s in 0 until 16) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(if (isPlaying && s == step) Color(0xFFCCFF00) else Color(0xFF343748))
                    )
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
    var lissajousMode by remember { mutableStateOf(false) }
    val phosphorColors = listOf(Color(0xFF4BE3B0) to "GREEN", Color(0xFFFFB84D) to "AMBER", Color(0xFF7CD4FF) to "CYAN", Color(0xFFF1F5F9) to "WHITE")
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
                OrngPillBadge(
                    text = if (lissajousMode) "X-Y VECTOR" else "DUAL TRACE",
                    bgColor = phosphor,
                    contentColor = Color(0xFF111111),
                    useMono = true,
                    modifier = Modifier.clickable { lissajousMode = !lissajousMode }
                )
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
                    // Oscilloscope graticule center crosshair
                    drawLine(phosphor.copy(alpha = 0.22f), Offset(0f, size.height * 0.5f), Offset(size.width, size.height * 0.5f), 1.5f)
                    drawLine(phosphor.copy(alpha = 0.22f), Offset(size.width * 0.5f, 0f), Offset(size.width * 0.5f, size.height), 1.5f)

                    if (lissajousMode) {
                        val path = Path()
                        for (i in waveBufL.indices) {
                            val px = size.width * 0.5f + (if (isPlaying) waveBufL[i] * size.width * 0.36f else 0f)
                            val py = size.height * 0.5f + (if (isPlaying) waveBufR[i] * size.height * 0.36f else 0f)
                            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                        }
                        drawPath(path, phosphor, style = Stroke(width = 5.5f, cap = StrokeCap.Round))
                    } else {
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
                    val photocardBarcode = remember(track.id, track.title, track.artist) {
                        val ytId = Regex("yt_([A-Za-z0-9_-]{11})").find(track.id)?.groupValues?.getOrNull(1)
                        if (!ytId.isNullOrBlank()) "YT-$ytId"
                        else "${track.artist.take(9)}-${track.title.take(11)}"
                    }
                    val photocardQr = remember(track.id, track.title, track.artist) {
                        val ytId = Regex("yt_([A-Za-z0-9_-]{11})").find(track.id)?.groupValues?.getOrNull(1)
                        if (!ytId.isNullOrBlank()) "https://music.youtube.com/watch?v=$ytId"
                        else "BOUNZE! ${track.title} - ${track.artist}"
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RealCode128Barcode(
                            payload = photocardBarcode,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.White)
                                .padding(horizontal = 4.dp, vertical = 3.dp),
                            barColor = Color(0xFF111111),
                            backgroundColor = Color.White,
                            maxChars = 20,
                            showCaption = true,
                            captionColor = Color(0xFF111111)
                        )
                        RealQrCodeMatrix(
                            payload = photocardQr,
                            modifier = Modifier.size(46.dp),
                            darkColor = Color(0xFF111111),
                            lightColor = Color.White,
                            borderWidth = 1.4.dp,
                            borderColor = Color(0xFF111111),
                            cornerRadius = 5.dp
                        )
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
    val unpacked = remember(track.id, track.linerNotes, track.composer, track.producer) {
        AudioImporter.parseStructuredCredits(track)
    }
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
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(track.title, style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("BY ${track.artist}", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold), color = Color(0xFF33333A), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (unpacked.composer.isNotBlank()) {
                            Text("COMP: ${unpacked.composer}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = Color(0xFF4A4656), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (unpacked.producer.isNotBlank()) {
                            Text("PROD: ${unpacked.producer}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = Color(0xFF4A4656), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(
                            text = unpacked.userNotes.ifBlank { "${track.codec} · ${track.bitDepth}-BIT · ${track.bpm} BPM" },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF4A4656),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text("BOUNZE! ARCHIVE #${abs(track.id.hashCode()) % 9999}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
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
    var scopeView by remember { mutableStateOf(false) }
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
                    .clickable { scopeView = !scopeView }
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
                    if (scopeView) {
                        for (i in 0 until cols) {
                            val band = when { i < 4 -> telemetry.bassEnergy; i < 8 -> telemetry.midEnergy; else -> telemetry.trebleEnergy }
                            val row = if (isPlaying) ((1f - band.coerceIn(0f, 1f)) * 7).toInt().coerceIn(0, 7) else 4
                            drawRect(Color(0xFF0F380F), Offset(i * cw + 3f, row * (size.height / 8f) + 2f), Size(cw - 6f, (size.height / 8f) - 4f))
                        }
                    } else {
                        for (i in 0 until cols) {
                            val band = when { i < 4 -> telemetry.bassEnergy; i < 8 -> telemetry.midEnergy; else -> telemetry.trebleEnergy }
                            val blocks = if (isPlaying) ((band * 8).toInt().coerceIn(1, 8)) else 1
                            for (b in 0 until blocks) {
                                drawRect(Color(0xFF0F380F), Offset(i * cw + 3f, size.height - (b + 1) * (size.height / 8f) + 2f), Size(cw - 6f, (size.height / 8f) - 4f))
                            }
                        }
                    }
                }
                Text(
                    text = "${track.codec} · ${track.bpm} BPM · ${if (scopeView) "SCOPE" else "8-BIT EQ"}",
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
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFB31B54))
                                .border(2.dp, Color(0xFF111111), CircleShape)
                                .clickable { scopeView = !scopeView },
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
    var sideB by remember { mutableStateOf(false) }
    var angle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying, bpm, sideB) {
        var lastNs = 0L
        while (isPlaying) {
            withFrameNanos { nowNs ->
                val dt = if (lastNs == 0L) 0.016f else ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNs = nowNs
                val degPerSec = if (sideB) -265f else 265f
                angle = (angle + degPerSec * dt + 360f) % 360f
            }
        }
    }
    OrngCard(containerColor = Color(0xFFD8F3FF), modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                OrngPillBadge(text = "CLEAR WALKMAN", bgColor = Color(0xFF111111), contentColor = Color(0xFF7CD4FF), useMono = true)
                OrngPillBadge(
                    text = if (sideB) "AUTO-REV · B" else "MEGA BASS · A",
                    bgColor = Color(0xFFFF9DE2),
                    contentColor = Color(0xFF111111),
                    useMono = true,
                    modifier = Modifier.clickable { sideB = !sideB }
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x99FFFFFF))
                    .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Visible clear-shell green PCB & brass gear traces behind cassette hubs
                    drawLine(Color(0x5516A34A), Offset(18f, 22f), Offset(size.width * 0.45f, 22f), 4f)
                    drawLine(Color(0x5516A34A), Offset(size.width * 0.55f, size.height - 20f), Offset(size.width - 18f, size.height - 20f), 4f)
                    val gearC = Offset(size.width * 0.5f, size.height * 0.72f)
                    rotate(-angle * 1.4f, gearC) {
                        drawCircle(Color(0xAAEA580C), 16f, gearC)
                        drawCircle(Color(0xFF111111), 6f, gearC)
                    }

                    val leftHub = Offset(size.width * 0.30f, size.height * 0.48f)
                    val rightHub = Offset(size.width * 0.70f, size.height * 0.48f)
                    val hubR = size.minDimension * 0.24f
                    drawRoundRect(Color(0x22111111), Offset(size.width * 0.14f, size.height * 0.20f), Size(size.width * 0.72f, size.height * 0.56f), CornerRadius(14f, 14f))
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
                text = "SIDE ${if (sideB) "B" else "A"} · ${track.title.uppercase(Locale.US)}",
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
        var lastNs = 0L
        while (isPlaying) {
            withFrameNanos { nowNs ->
                val dt = if (lastNs == 0L) 0.016f else ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNs = nowNs
                spin = (spin + 132f * dt) % 360f
            }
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
    val tokens = LocalOrngTokens.current
    var angleA by remember { mutableFloatStateOf(0f) }
    var angleB by remember { mutableFloatStateOf(0f) }
    var scratchOffsetA by remember { mutableFloatStateOf(0f) }
    var scratchOffsetB by remember { mutableFloatStateOf(0f) }
    var faderPos by remember { mutableFloatStateOf(0.5f) }
    var activePadIdx by remember { mutableIntStateOf(-1) }
    val safeBpm = bpm.coerceIn(72, 185)

    LaunchedEffect(isPlaying, safeBpm) {
        var lastNs = 0L
        while (isPlaying) {
            withFrameNanos { nowNs ->
                val dt = if (lastNs == 0L) 0.016f else ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNs = nowNs
                val degPerSec = safeBpm * 1.75f
                angleA = (angleA + degPerSec * dt) % 360f
                angleB = (angleB + degPerSec * 0.98f * dt) % 360f
            }
        }
    }

    OrngCard(containerColor = Color(0xFF13151D), modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OrngPillBadge(text = "DUAL DJ CONSOLE · SYNC", bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF111111), useMono = true)
                OrngPillBadge(text = "$safeBpm BPM · XF ${(faderPos * 100).toInt()}%", bgColor = Color(0xFF7CD4FF), contentColor = Color(0xFF111111), useMono = true)
            }

            // Dual Touch-Scratchable Jog Platters + Center Dual-Channel Stereo VU Meter
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    Triple("DECK A", Color(0xFFCCFF00), angleA + scratchOffsetA),
                    Triple("DECK B", Color(0xFFFF9DE2), angleB + scratchOffsetB)
                ).forEachIndexed { idx, (deckLabel, col, platterAngle) ->
                    val deckGlow = if (idx == 0) (1.25f - faderPos).coerceIn(0.32f, 1f) else (faderPos + 0.25f).coerceIn(0.32f, 1f)
                    if (idx == 1) {
                        // Center 2-channel live LED VU column between decks
                        Column(
                            modifier = Modifier.width(24.dp).fillMaxHeight(0.84f),
                            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val vuLevel = ((telemetry.leftVu + telemetry.rightVu) * 0.5f + telemetry.beatPulse * 0.45f).coerceIn(0.08f, 1f)
                            for (seg in 7 downTo 0) {
                                val lit = (seg / 7f) <= vuLevel
                                val segCol = when {
                                    seg >= 6 -> Color(0xFFFF6B6B)
                                    seg >= 4 -> Color(0xFFFFD84D)
                                    else -> Color(0xFFCCFF00)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Box(
                                        modifier = Modifier.size(width = 8.dp, height = 5.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(if (lit) segCol else Color(0xFF282C3C))
                                    )
                                    Box(
                                        modifier = Modifier.size(width = 8.dp, height = 5.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(if (lit) segCol else Color(0xFF282C3C))
                                    )
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .pointerInput(idx) {
                                detectHorizontalDragGestures { change, dragAmount ->
                                    change.consume()
                                    if (idx == 0) scratchOffsetA = (scratchOffsetA + dragAmount * 0.85f) % 360f
                                    else scratchOffsetB = (scratchOffsetB + dragAmount * 0.85f) % 360f
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val r = size.minDimension * 0.48f
                            rotate(platterAngle, center) {
                                drawCircle(Color(0xFF222533), r, center)
                                // Strobe dots along platter rim
                                for (d in 0 until 20) {
                                    val rad = (d * 18.0 * PI / 180.0).toFloat()
                                    drawCircle(
                                        color = col.copy(alpha = deckGlow * 0.85f),
                                        radius = 2.2f,
                                        center = Offset(center.x + cos(rad) * (r * 0.93f), center.y + sin(rad) * (r * 0.93f))
                                    )
                                }
                                drawCircle(Color(0xFF101219), r * 0.86f, center)
                                drawCircle(col.copy(alpha = deckGlow), r * 0.86f, center, style = Stroke(3.6f))
                                drawCircle(Color.White.copy(alpha = 0.14f), r * 0.68f, center, style = Stroke(1.3f))
                                drawCircle(Color.White.copy(alpha = 0.10f), r * 0.54f, center, style = Stroke(1.3f))
                                drawLine(col, center, Offset(center.x, center.y - r * 0.82f), strokeWidth = 4.2f, cap = StrokeCap.Round)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .graphicsLayer { rotationZ = platterAngle }
                                .clip(CircleShape)
                                .border(2.dp, col, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            GenerativeAlbumCover(track = track, size = 48.dp, cornerRadius = 24.dp)
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xCC111111))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = deckLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.5.sp),
                                color = col
                            )
                        }
                    }
                }
            }

            // 4 Interactive Performance Hot-Cue / FX Pads
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "CUE 1" to Color(0xFFCCFF00),
                    "LOOP 4" to Color(0xFF7CD4FF),
                    "FILTER" to Color(0xFFFF9DE2),
                    "DROP" to Color(0xFFFFD84D)
                ).forEachIndexed { idx, (padLabel, padCol) ->
                    val isHit = activePadIdx == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isHit) padCol else Color(0xFF212432))
                            .border(1.8.dp, if (isHit) Color(0xFF111111) else padCol.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                            .bouncyClick { activePadIdx = if (isHit) -1 else idx }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = padLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                            color = if (isHit) Color(0xFF111111) else padCol
                        )
                    }
                }
            }

            // Precision Pro Crossfader Rail
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF202330))
                    .border(1.8.dp, Color(0xFF475569), RoundedCornerShape(8.dp))
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            faderPos = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0.08f, 0.92f)
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val x = faderPos * size.width
                    drawLine(Color(0xFF474B63), Offset(16f, size.height * 0.5f), Offset(size.width - 16f, size.height * 0.5f), 4f)
                    drawLine(Color(0xFF94A3B8), Offset(size.width * 0.5f, 5f), Offset(size.width * 0.5f, size.height - 5f), 2f)
                    drawRoundRect(
                        color = Color(0xFFCCFF00),
                        topLeft = Offset(x - 18f, 3f),
                        size = Size(36f, size.height - 6f),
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
    val jukeboxScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f + pulse * 0.10f else 0.97f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 420f),
        label = "jukebox_beat_scale"
    )
    val jukeboxSpin = rememberPersistentSpinAngle(isSpinning = isPlaying, reducedMotion = false, degreesPerSecond = 135f)
    OrngCard(containerColor = Color(0xFF191229), modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .bouncyClick {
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
            OrngPillBadge(text = "JUKEBOX 45 RPM · TAP THEME", bgColor = curColors[0], contentColor = Color.White, useMono = true)
            Box(
                modifier = Modifier
                    .size(164.dp)
                    .graphicsLayer {
                        scaleX = jukeboxScale
                        scaleY = jukeboxScale
                        rotationZ = jukeboxSpin
                    }
                    .clip(CircleShape)
                    .background(Color(0xFF101014))
                    .border(3.5.dp, curColors[2], CircleShape),
                contentAlignment = Alignment.Center
            ) {
                GenerativeAlbumCover(track = track, size = 148.dp, cornerRadius = 74.dp)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(track.title.uppercase(Locale.US), style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = curColors[1], maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(track.artist, style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = curColors[2], maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/**
 * Hand-crafted Authentic Bauhaus / Swiss Constructivist Neo-Brutal Stage ("BAUHAUS_GRID").
 * Pure bold ink geometry, asymmetric primary color blocks, live 16-bar audio kinetic sculpture,
 * and persistent-angle geometric disc — zero generic AI gradients!
 */
@Composable
fun BauhausKineticGridStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    var paletteIdx by remember { mutableIntStateOf(0) }
    val palettes = remember {
        listOf(
            Triple(Color(0xFFCCFF00), Color(0xFF2563EB), Color(0xFFFF4D38)), // Acid / Cobalt / Vermilion
            Triple(Color(0xFFFFD84D), Color(0xFF111111), Color(0xFFFF5C93)), // Ochre / Ink / Magenta
            Triple(Color(0xFF7CD4FF), Color(0xFFFF7A3D), Color(0xFFA8F5D4))  // Cyan / Tangelo / Mint
        )
    }
    val (cPrimary, cSecondary, cTertiary) = palettes[paletteIdx % palettes.size]
    val paper = Color(0xFFF6F2E7)
    val ink = Color(0xFF111111)
    val spinAngle = rememberPersistentSpinAngle(isSpinning = isPlaying, reducedMotion = false, degreesPerSecond = 26f)

    Box(modifier = modifier.fillMaxSize().padding(end = 5.dp, bottom = 5.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 5.dp, y = 5.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(ink)
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(14.dp))
                .background(paper)
                .border(2.8.dp, ink, RoundedCornerShape(14.dp))
                .clickable {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    paletteIdx = (paletteIdx + 1) % palettes.size
                }
        ) {
            // Top Header Rule: Catalog Number + Constructivist Circle/Square Mark
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cPrimary)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "BAUHAUS // NO.${(abs(track.id.hashCode()) % 900 + 100)}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.1.sp
                    ),
                    color = ink
                )
                Text(
                    text = "${track.bpm.coerceIn(60, 200)} BPM · ${track.codec.uppercase(Locale.US)}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.sp
                    ),
                    color = ink
                )
            }
            Box(modifier = Modifier.fillMaxWidth().height(2.4.dp).background(ink))

            // Asymmetric 2-Column Main Constructivist Body
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // Left Quadrant: Crisp Framed Artwork + Bold Track Index
                Column(
                    modifier = Modifier
                        .weight(1.25f)
                        .fillMaxHeight()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .border(2.6.dp, ink, RoundedCornerShape(8.dp))
                    ) {
                        GenerativeAlbumCover(track = track, size = 180.dp, cornerRadius = 8.dp, modifier = Modifier.fillMaxSize())
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = track.title.uppercase(Locale.US),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.5.sp
                        ),
                        color = Color(0xFF3E3B34),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(modifier = Modifier.width(2.4.dp).fillMaxHeight().background(ink))

                // Right Quadrant: Geometric Spinning Emblem + Live Kinetic Spectrum Blocks
                Column(modifier = Modifier.weight(0.75f).fillMaxHeight()) {
                    // Upper right color block with spinning Bauhaus target circle
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(cSecondary),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(72.dp).graphicsLayer { rotationZ = spinAngle }) {
                            val r = size.minDimension * 0.44f
                            val c = Offset(size.width * 0.5f, size.height * 0.5f)
                            drawCircle(color = paper, radius = r, center = c)
                            drawArc(
                                color = cTertiary,
                                startAngle = 0f,
                                sweepAngle = 180f,
                                useCenter = true,
                                topLeft = Offset(c.x - r, c.y - r),
                                size = Size(r * 2f, r * 2f)
                            )
                            drawCircle(color = ink, radius = r, center = c, style = Stroke(2.4.dp.toPx()))
                            drawLine(ink, Offset(c.x - r, c.y), Offset(c.x + r, c.y), 2.dp.toPx())
                            drawCircle(color = cPrimary, radius = r * 0.28f, center = c)
                            drawCircle(color = ink, radius = r * 0.28f, center = c, style = Stroke(2.dp.toPx()))
                        }
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(2.4.dp).background(ink))
                    // Lower right live kinetic FFT column blocks
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(paper)
                            .padding(8.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val bins = telemetry.fftBins
                            val bars = 8
                            val gap = 3.dp.toPx()
                            val barW = ((size.width - gap * (bars - 1)) / bars).coerceAtLeast(3f)
                            for (i in 0 until bars) {
                                val energy = if (isPlaying && bins.isNotEmpty()) {
                                    bins[(i * bins.size / bars).coerceIn(0, bins.lastIndex)].coerceIn(0.08f, 1f)
                                } else {
                                    0.18f + (i % 3) * 0.14f
                                }
                                val h = (size.height * energy).coerceAtLeast(6.dp.toPx())
                                val col = when (i % 3) {
                                    0 -> cTertiary
                                    1 -> ink
                                    else -> cPrimary
                                }
                                drawRect(
                                    color = col,
                                    topLeft = Offset(i * (barW + gap), size.height - h),
                                    size = Size(barW, h)
                                )
                                drawRect(
                                    color = ink,
                                    topLeft = Offset(i * (barW + gap), size.height - h),
                                    size = Size(barW, h),
                                    style = Stroke(1.3.dp.toPx())
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Hand-crafted Authentic Risograph 2-Ink Print Zine Stage ("RISO_PRINT").
 * Features real printer registration crop marks, off-register halftone dot matrix,
 * hard-shadow zine cover mount, and rotating Risograph sunburst stamp!
 */
@Composable
fun RisographHalftoneDeckStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    var inkPairIdx by remember { mutableIntStateOf(0) }
    val inkPairs = remember {
        listOf(
            Pair(Color(0xFF0078BF), Color(0xFFFF48B0)), // Riso Medium Blue + Fluorescent Pink
            Pair(Color(0xFF00A95C), Color(0xFFFF6C2F)), // Riso Kelly Green + Fluorescent Orange
            Pair(Color(0xFF3D5588), Color(0xFFFFE800))  // Riso Indigo + Bright Yellow
        )
    }
    val (risoInkA, risoInkB) = inkPairs[inkPairIdx % inkPairs.size]
    val creamStock = Color(0xFFFBF7EC)
    val darkInk = Color(0xFF141414)
    val starAngle = rememberPersistentSpinAngle(isSpinning = isPlaying, reducedMotion = false, degreesPerSecond = 20f)

    Box(modifier = modifier.fillMaxSize().padding(end = 5.dp, bottom = 5.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 5.dp, y = 5.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(darkInk)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(14.dp))
                .background(creamStock)
                .border(2.8.dp, darkInk, RoundedCornerShape(14.dp))
                .clickable {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    inkPairIdx = (inkPairIdx + 1) % inkPairs.size
                }
        ) {
            // Risograph halftone dot matrix + 4 corner registration crosshairs
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 11.dp.toPx()
                val bass = if (isPlaying) telemetry.bassEnergy.coerceIn(0f, 1f) else 0.15f
                var y = step
                var row = 0
                while (y < size.height - step) {
                    var x = step + if (row % 2 == 0) 0f else step * 0.5f
                    while (x < size.width - step) {
                        val edgeFactor = (y / size.height).coerceIn(0f, 1f)
                        val r = (1.1f + edgeFactor * 1.4f + bass * 0.6f).dp.toPx()
                        drawCircle(color = risoInkA.copy(alpha = 0.14f), radius = r, center = Offset(x, y))
                        drawCircle(color = risoInkB.copy(alpha = 0.12f), radius = r * 0.85f, center = Offset(x + 2.dp.toPx(), y + 1.5.dp.toPx()))
                        x += step
                    }
                    y += step
                    row++
                }
                // Corner print registration targets
                val m = 12.dp.toPx()
                val cr = 4.dp.toPx()
                val regPaint = Stroke(1.3.dp.toPx())
                listOf(
                    Offset(m, m), Offset(size.width - m, m),
                    Offset(m, size.height - m), Offset(size.width - m, size.height - m)
                ).forEach { pt ->
                    drawCircle(darkInk, radius = cr, center = pt, style = regPaint)
                    drawLine(darkInk, Offset(pt.x - cr * 1.6f, pt.y), Offset(pt.x + cr * 1.6f, pt.y), 1.2.dp.toPx())
                    drawLine(darkInk, Offset(pt.x, pt.y - cr * 1.6f), Offset(pt.x, pt.y + cr * 1.6f), 1.2.dp.toPx())
                }
            }

            Column(
                modifier = Modifier.fillMaxSize().padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(risoInkA)
                            .border(1.8.dp, darkInk, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            "RISO PRESS · 2-INK",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 8.5.sp
                            ),
                            color = Color.White
                        )
                    }
                    // Rotating Risograph 8-point starburst stamp
                    Canvas(modifier = Modifier.size(28.dp).graphicsLayer { rotationZ = starAngle }) {
                        val c = Offset(size.width * 0.5f, size.height * 0.5f)
                        val rOut = size.minDimension * 0.48f
                        val rIn = rOut * 0.48f
                        val p = Path()
                        for (i in 0 until 16) {
                            val a = Math.toRadians(i * 22.5)
                            val rad = if (i % 2 == 0) rOut else rIn
                            val px = c.x + (cos(a) * rad).toFloat()
                            val py = c.y + (sin(a) * rad).toFloat()
                            if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
                        }
                        p.close()
                        drawPath(p, color = risoInkB)
                        drawPath(p, color = darkInk, style = Stroke(1.5.dp.toPx()))
                    }
                }

                // Off-register dual-shadow mounted album cover
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(modifier = Modifier.aspectRatio(1f).padding(end = 6.dp, bottom = 6.dp)) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = 6.dp, y = 6.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(risoInkB.copy(alpha = 0.85f))
                                .border(2.dp, darkInk, RoundedCornerShape(10.dp))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(10.dp))
                                .border(2.6.dp, darkInk, RoundedCornerShape(10.dp))
                        ) {
                            GenerativeAlbumCover(track = track, size = 190.dp, cornerRadius = 10.dp, modifier = Modifier.fillMaxSize())
                        }
                    }
                }

                // Bottom Risograph Stamp Strip
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(creamStock)
                        .border(2.dp, darkInk, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = track.title.uppercase(Locale.US),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = darkInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${track.artist} · TAP TO SWAP INK",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp
                        ),
                        color = risoInkA,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
