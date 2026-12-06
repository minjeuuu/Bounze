package com.example.orng.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import com.example.orng.data.AlbumFolderCoverRegistry
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.orng.data.TrackEntity
import com.example.ui.theme.AlbumArtPastelExtractor
import com.example.ui.theme.BorderStyle
import com.example.ui.theme.LocalOrngTokens
import kotlinx.serialization.json.Json
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.draw.alpha
import com.example.orng.audio.AudioTelemetry
import com.example.orng.visualizer.VisualizerCanvas
import com.example.orng.visualizer.VisualizerConfig

// =========================================================================
// 1. ARCHITECTURAL & EDITORIAL PAPER BACKDROPS + APP-WIDE VISUALIZER HOOK
// =========================================================================

data class OrngVisualizerBackdropState(
    val appWideEnabled: Boolean = false,
    val opacity: Float = 0.30f,
    val bgDimOpacity: Float = 0.28f,
    val fpsCap: Int = 60,
    val reducedMotion: Boolean = false,
    val config: VisualizerConfig = VisualizerConfig(),
    val telemetry: AudioTelemetry = AudioTelemetry(),
    val isPlaying: Boolean = false,
    val bpm: Int = 92,
    val trackTitle: String = ""
)

val LocalOrngVisualizerBackdropState = compositionLocalOf { OrngVisualizerBackdropState() }

@Composable
fun OrngBackdrop(
    modifier: Modifier = Modifier,
    showAmbientDecor: Boolean = true,
    allowVisualizer: Boolean = true,
    beatPulse: Float = 0f,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalOrngTokens.current
    val visBg = LocalOrngVisualizerBackdropState.current
    val style = if (!tokens.gridPaperEnabled && tokens.paperBackdropStyle == "GRAPH_GRID") {
        "FLAT_BOLD"
    } else {
        tokens.paperBackdropStyle
    }
    val clampedBeat = beatPulse.coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                if (tokens.isIosGlass) {
                    Brush.verticalGradient(
                        listOf(
                            tokens.palette.bg,
                            tokens.palette.accent.copy(alpha = (if (tokens.palette.isDark) 0.16f else 0.12f) + clampedBeat * 0.05f),
                            tokens.palette.bg
                        )
                    )
                } else {
                    Brush.verticalGradient(listOf(tokens.palette.bg, tokens.palette.bg))
                }
            )
    ) {
        // Poweramp-style App-Wide Live Visualizer Backdrop
        if (allowVisualizer && visBg.appWideEnabled && visBg.opacity > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(visBg.opacity.coerceIn(0.08f, 0.88f))
            ) {
                VisualizerCanvas(
                    config = visBg.config,
                    telemetry = visBg.telemetry,
                    isPlaying = visBg.isPlaying,
                    reducedMotion = visBg.reducedMotion,
                    bpm = visBg.bpm,
                    trackTitle = visBg.trackTitle,
                    fpsCap = visBg.fpsCap,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (visBg.bgDimOpacity > 0.02f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(tokens.palette.bg.copy(alpha = (visBg.bgDimOpacity * 0.65f).coerceIn(0f, 0.55f)))
                )
            }
        }
        if (style != "FLAT_BOLD" && !tokens.isIosGlass) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val baseInk = tokens.palette.ink
                val isDark = tokens.palette.isDark
                val pulseBoost = clampedBeat * 0.05f
                when (style) {
                    "GRAPH_GRID" -> {
                        val step = 24.dp.toPx()
                        val lineColor = baseInk.copy(alpha = (if (isDark) 0.11f else 0.09f) + pulseBoost * 0.4f)
                        val majorColor = baseInk.copy(alpha = (if (isDark) 0.20f else 0.16f) + pulseBoost * 0.7f)
                        val accentTile = tokens.palette.accent.copy(alpha = (if (isDark) 0.12f else 0.10f) + pulseBoost)
                        val accentTile2 = tokens.palette.cardHighlight.copy(alpha = (if (isDark) 0.11f else 0.14f) + pulseBoost)
                        var x = 0f
                        var col = 0
                        while (x <= size.width) {
                            drawLine(
                                color = if (col % 4 == 0) majorColor else lineColor,
                                start = Offset(x, 0f),
                                end = Offset(x, size.height),
                                strokeWidth = if (col % 4 == 0) 1.6f else 1f
                            )
                            x += step
                            col++
                        }
                        var y = 0f
                        var row = 0
                        while (y <= size.height) {
                            drawLine(
                                color = if (row % 4 == 0) majorColor else lineColor,
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = if (row % 4 == 0) 1.6f else 1f
                            )
                            y += step
                            row++
                        }
                        val block = step * 2f
                        var bx = 0f
                        var bIdx = 0
                        while (bx < size.width) {
                            if (bIdx % 3 == 0) {
                                drawRect(accentTile, Offset(bx, 0f), Size(step, step))
                                drawRect(accentTile2, Offset(bx + step, step), Size(step, step))
                            }
                            if (bIdx % 4 == 1) {
                                drawRect(accentTile2, Offset(bx, size.height - block), Size(step, step))
                                drawRect(accentTile, Offset(bx + step, size.height - step), Size(step, step))
                            }
                            bx += block
                            bIdx++
                        }
                    }

                    "SQUARES_CHECKER" -> {
                        val step = 42.dp.toPx()
                        val tileSoft = if (isDark) {
                            Color.White.copy(alpha = 0.045f)
                        } else {
                            tokens.palette.ink.copy(alpha = 0.038f)
                        }
                        val tileAccent = tokens.palette.cardHighlight.copy(alpha = (if (isDark) 0.06f else 0.10f) + pulseBoost)
                        val gridHairline = baseInk.copy(alpha = if (isDark) 0.08f else 0.065f)
                        val crossColor = baseInk.copy(alpha = if (isDark) 0.22f else 0.18f)
                        var row = 0
                        var y = 0f
                        while (y < size.height) {
                            var col = 0
                            var x = 0f
                            while (x < size.width) {
                                if ((row + col) % 2 == 0) {
                                    val isAccentSquare = (row % 5 == 0 && col % 3 == 1)
                                    drawRect(
                                        color = if (isAccentSquare) tileAccent else tileSoft,
                                        topLeft = Offset(x, y),
                                        size = Size(step, step)
                                    )
                                }
                                x += step
                                col++
                            }
                            y += step
                            row++
                        }
                        var gx = 0f
                        while (gx <= size.width) {
                            drawLine(gridHairline, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                            gx += step
                        }
                        var gy = 0f
                        while (gy <= size.height) {
                            drawLine(gridHairline, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                            gy += step
                        }
                        val arm = 4.dp.toPx()
                        var cy = step
                        var rIdx = 1
                        while (cy < size.height) {
                            if (rIdx % 3 == 0) {
                                var cx = step
                                var cIdx = 1
                                while (cx < size.width) {
                                    if (cIdx % 3 == 0) {
                                        drawLine(crossColor, Offset(cx - arm, cy), Offset(cx + arm, cy), strokeWidth = 1.4f)
                                        drawLine(crossColor, Offset(cx, cy - arm), Offset(cx, cy + arm), strokeWidth = 1.4f)
                                    }
                                    cx += step
                                    cIdx++
                                }
                            }
                            cy += step
                            rIdx++
                        }
                    }

                    "BRUTAL_TILES" -> {
                        val step = 44.dp.toPx()
                        val gap = 7.dp.toPx()
                        val strokeC = baseInk.copy(alpha = if (isDark) 0.11f else 0.085f)
                        val popC = tokens.palette.cardHighlight.copy(alpha = (if (isDark) 0.08f else 0.12f) + pulseBoost)
                        val r = 6.dp.toPx()
                        var row = 0
                        var y = gap
                        while (y < size.height) {
                            var col = 0
                            var x = gap
                            while (x < size.width) {
                                val tile = step - gap
                                if ((row + col * 2) % 9 == 0) {
                                    drawRoundRect(popC, Offset(x, y), Size(tile, tile), CornerRadius(r, r))
                                }
                                drawRoundRect(strokeC, Offset(x, y), Size(tile, tile), CornerRadius(r, r), style = Stroke(width = 1.15f))
                                x += step
                                col++
                            }
                            y += step
                            row++
                        }
                    }

                    "DOT_MATRIX" -> {
                        val step = 22.dp.toPx()
                        val dotColor = baseInk.copy(alpha = (if (isDark) 0.18f else 0.14f) + pulseBoost)
                        var x = step * 0.5f
                        while (x < size.width) {
                            var y = step * 0.5f
                            while (y < size.height) {
                                drawRect(dotColor, Offset(x - 1.5f, y - 1.5f), Size(3.2f, 3.2f))
                                y += step
                            }
                            x += step
                        }
                    }

                    "NOTEBOOK_RULED" -> {
                        val step = 28.dp.toPx()
                        val ruleColor = Color(0xFF4F82D6).copy(alpha = if (isDark) 0.18f else 0.16f)
                        val marginColor = Color(0xFFE85668).copy(alpha = if (isDark) 0.24f else 0.22f)
                        var y = step
                        while (y < size.height) {
                            drawLine(ruleColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.2f)
                            y += step
                        }
                        val marginX = 34.dp.toPx()
                        drawLine(marginColor, Offset(marginX, 0f), Offset(marginX, size.height), strokeWidth = 1.8f)
                    }

                    "VINTAGE_NEWSPRINT" -> {
                        val step = 26.dp.toPx()
                        val dotColor = baseInk.copy(alpha = if (isDark) 0.10f else 0.07f)
                        val ruleColor = baseInk.copy(alpha = if (isDark) 0.14f else 0.09f)
                        drawLine(ruleColor, Offset(10.dp.toPx(), 0f), Offset(10.dp.toPx(), size.height), strokeWidth = 1.5f)
                        drawLine(ruleColor, Offset(size.width - 10.dp.toPx(), 0f), Offset(size.width - 10.dp.toPx(), size.height), strokeWidth = 1.5f)
                        var y = step * 0.5f
                        var rowIdx = 0
                        while (y < size.height) {
                            var x = if (rowIdx % 2 == 0) step * 0.5f else step
                            while (x < size.width) {
                                drawCircle(dotColor, radius = 1.3f, center = Offset(x, y))
                                x += step
                            }
                            y += step
                            rowIdx++
                        }
                    }

                    "TECH_WIREFRAME" -> {
                        val step = 44.dp.toPx()
                        val wireColor = baseInk.copy(alpha = (if (isDark) 0.16f else 0.12f) + pulseBoost * 0.6f)
                        var x = 0f
                        while (x <= size.width) {
                            drawLine(wireColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.5f)
                            x += step
                        }
                        var y = 0f
                        while (y <= size.height) {
                            drawLine(wireColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.5f)
                            y += step
                        }
                    }

                    "CROSSHATCH_BLUEPRINT" -> {
                        val step = 30.dp.toPx()
                        val diagCol = baseInk.copy(alpha = if (isDark) 0.09f else 0.07f)
                        var start = -size.height
                        while (start < size.width + size.height) {
                            drawLine(diagCol, Offset(start, 0f), Offset(start + size.height, size.height), strokeWidth = 1.1f)
                            drawLine(diagCol, Offset(start, size.height), Offset(start + size.height, 0f), strokeWidth = 1.1f)
                            start += step
                        }
                    }

                    "ISOMETRIC_GRID" -> {
                        val step = 36.dp.toPx()
                        val isoCol = baseInk.copy(alpha = if (isDark) 0.12f else 0.09f)
                        val dy = step * 0.577f
                        var x = -size.height
                        while (x < size.width + size.height) {
                            drawLine(isoCol, Offset(x, 0f), Offset(x + size.height * 1.732f, size.height), strokeWidth = 1.1f)
                            drawLine(isoCol, Offset(x, size.height), Offset(x + size.height * 1.732f, 0f), strokeWidth = 1.1f)
                            x += step
                        }
                        var gx = 0f
                        while (gx <= size.width) {
                            drawLine(isoCol.copy(alpha = isoCol.alpha * 0.8f), Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                            gx += dy * 1.5f
                        }
                    }

                    "CRT_SCANLINES" -> {
                        val step = 6.dp.toPx()
                        val scanCol = baseInk.copy(alpha = if (isDark) 0.14f else 0.055f)
                        var y = 0f
                        while (y < size.height) {
                            drawLine(scanCol, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.8f)
                            y += step
                        }
                    }

                    "SWISS_COLUMNS" -> {
                        val cols = 6
                        val colW = size.width / cols
                        val bandCol = tokens.palette.accent.copy(alpha = if (isDark) 0.055f else 0.045f)
                        val ruleCol = baseInk.copy(alpha = if (isDark) 0.14f else 0.10f)
                        for (c in 0 until cols) {
                            if (c % 2 == 0) {
                                drawRect(bandCol, Offset(c * colW, 0f), Size(colW, size.height))
                            }
                            drawLine(ruleCol, Offset(c * colW, 0f), Offset(c * colW, size.height), strokeWidth = 1.2f)
                        }
                    }
                }
            }
        }
        if (showAmbientDecor && tokens.stickersEnabled && !tokens.isIosGlass) {
            NeoBrutalAmbientCanvas(
                enabled = true,
                reducedMotion = visBg.reducedMotion,
                alpha = if (tokens.palette.isDark) 0.72f else 0.85f,
                beatPulse = clampedBeat
            )
        }
        content()
    }
}

@Suppress("unused")
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFourPointStarOutline(
    center: Offset,
    radius: Float,
    color: Color
) {
    val path = Path()
    for (i in 0 until 8) {
        val r = if (i % 2 == 0) radius else radius * 0.36f
        val a = i * (PI.toFloat() / 4f)
        val pt = Offset(center.x + cos(a) * r, center.y + sin(a) * r)
        if (i == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
    }
    path.close()
    drawPath(path, color, style = Stroke(width = 2.4f))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFourPointStar(
    center: Offset,
    radius: Float,
    color: Color
) {
    val path = Path()
    for (i in 0 until 8) {
        val r = if (i % 2 == 0) radius else radius * 0.36f
        val a = i * (PI.toFloat() / 4f)
        val pt = Offset(center.x + cos(a) * r, center.y + sin(a) * r)
        if (i == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
    }
    path.close()
    drawPath(path, color)
}

@Suppress("unused")
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFourLeafClover(
    center: Offset,
    leafR: Float,
    color: Color
) {
    listOf(
        Offset(-leafR * 0.6f, -leafR * 0.6f),
        Offset(leafR * 0.6f, -leafR * 0.6f),
        Offset(-leafR * 0.6f, leafR * 0.6f),
        Offset(leafR * 0.6f, leafR * 0.6f)
    ).forEach { d ->
        drawCircle(color, radius = leafR * 0.7f, center = center + d)
    }
}

// =========================================================================
// 2. CORE NEO-BRUTALIST CARDS, HEADERS & BADGES
// =========================================================================

@Composable
fun OrngCard(
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    onClick: (() -> Unit)? = null,
    windowTitle: String? = null,
    headerAccentColor: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalOrngTokens.current
    val shape = RoundedCornerShape(if (tokens.isIosGlass) 24.dp else tokens.cardRadius)
    val baseBg = containerColor ?: tokens.palette.surface
    val bg = if (tokens.isIosGlass) {
        baseBg.copy(alpha = if (tokens.palette.isDark) 0.54f else 0.80f)
    } else if (baseBg.alpha < 0.99f) {
        baseBg.compositeOver(tokens.palette.surface)
    } else {
        baseBg
    }
    val shadowDp = if (tokens.isIosGlass) 0.dp else tokens.shadowOffset
    val borderStroke = if (tokens.isIosGlass) 1.dp else tokens.borderWidth
    val effectiveBorderColor = if (tokens.isIosGlass) {
        if (tokens.palette.isDark) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.72f)
    } else {
        tokens.palette.borderColor
    }
    val showRetroDots = (tokens.isRetroWindow && windowTitle != null) || (headerAccentColor != null && windowTitle != null)

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val view = LocalView.current
    val pressProgress by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessHigh),
        label = "card_mechanical_press"
    )
    LaunchedEffect(pressed) {
        if (pressed && onClick != null) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    Box(modifier = modifier.padding(end = shadowDp, bottom = shadowDp)) {
        if (shadowDp > 0.dp) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = shadowDp, y = shadowDp)
                    .background(tokens.palette.ink.copy(alpha = 0.96f), shape)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    val shiftPx = shadowDp.toPx() * pressProgress
                    translationX = shiftPx
                    translationY = shiftPx
                }
                .clip(shape)
                .background(bg, shape)
                .then(if (borderStroke > 0.dp) Modifier.border(borderStroke, effectiveBorderColor, shape) else Modifier)
                .then(
                    if (onClick != null) {
                        Modifier.clickable(
                            interactionSource = interactionSource,
                            indication = androidx.compose.material3.ripple(),
                            onClick = onClick
                        )
                    } else Modifier
                )
        ) {
            if (showRetroDots) {
                val barBg = headerAccentColor ?: tokens.palette.cardHighlight
                val barInk = AlbumArtPastelExtractor.ensureReadableInk(tokens.palette.ink, barBg)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(barBg)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        repeat(3) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(12.dp)
                                    .background(barInk)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = windowTitle.orEmpty().uppercase(Locale.US),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.5.sp
                            ),
                            color = barInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(10.dp)
                                .height(2.dp)
                                .background(barInk)
                        )
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .border(1.6.dp, barInk)
                        )
                        Canvas(modifier = Modifier.size(10.dp)) {
                            drawLine(barInk, Offset(1f, 1f), Offset(size.width - 1f, size.height - 1f), strokeWidth = 1.8.dp.toPx())
                            drawLine(barInk, Offset(size.width - 1f, 1f), Offset(1f, size.height - 1f), strokeWidth = 1.8.dp.toPx())
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(tokens.palette.borderColor)
                )
            }
            Box(modifier = Modifier.fillMaxWidth(), content = content)
        }
    }
}

@Composable
fun MarqueeTickerRibbon(
    text: String,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val ribbonBg = tokens.palette.cardHighlight
    val ribbonInk = AlbumArtPastelExtractor.ensureReadableInk(tokens.palette.ink, ribbonBg)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(ribbonBg)
            .border(tokens.borderWidth, tokens.palette.ink)
            .padding(vertical = 6.dp, horizontal = 10.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = tokens.displayFont,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                fontSize = 11.sp
            ),
            color = ribbonInk,
            maxLines = 1,
            modifier = Modifier.basicMarquee()
        )
    }
}

@Composable
fun WorlyCurvedHeaderCard(
    headline: String,
    subtitle: String,
    badgeText: String,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    mascotContent: @Composable () -> Unit = {}
) {
    val tokens = LocalOrngTokens.current
    val waveColor = if (tokens.showCurvedHeader) tokens.palette.accent else tokens.palette.accent.copy(alpha = 0.88f)
    val onWave = tokens.palette.onAccent
    val inf = rememberInfiniteTransition(label = "worly_wave_anim")
    val armWave by inf.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "worly_arm"
    )

    OrngCard(containerColor = tokens.palette.surface, onClick = onClick, modifier = modifier) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val path = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(size.width, 0f)
                        lineTo(size.width, size.height * 0.62f)
                        quadraticTo(
                            size.width * 0.55f,
                            size.height * 1.15f,
                            0f,
                            size.height * 0.82f
                        )
                        close()
                    }
                    drawPath(path, waveColor)

                    val mx = size.width * 0.78f
                    val my = size.height * 0.64f
                    drawArc(
                        color = tokens.palette.ink,
                        startAngle = 120f + armWave,
                        sweepAngle = 75f,
                        useCenter = false,
                        topLeft = Offset(mx - 42.dp.toPx(), my - 10.dp.toPx()),
                        size = Size(24.dp.toPx(), 24.dp.toPx()),
                        style = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = tokens.palette.ink,
                        startAngle = -15f - armWave,
                        sweepAngle = 75f,
                        useCenter = false,
                        topLeft = Offset(mx + 18.dp.toPx(), my - 10.dp.toPx()),
                        size = Size(24.dp.toPx(), 24.dp.toPx()),
                        style = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawOval(Color.White, Offset(mx - 16.dp.toPx(), my - 16.dp.toPx()), Size(15.dp.toPx(), 20.dp.toPx()))
                    drawOval(Color.White, Offset(mx + 1.dp.toPx(), my - 16.dp.toPx()), Size(15.dp.toPx(), 20.dp.toPx()))
                    drawCircle(Color(0xFF181523), 3.6.dp.toPx(), Offset(mx - 8.5.dp.toPx(), my - 6.dp.toPx()))
                    drawCircle(Color(0xFF181523), 3.6.dp.toPx(), Offset(mx + 8.5.dp.toPx(), my - 6.dp.toPx()))
                    drawArc(
                        color = Color.White,
                        startAngle = 15f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(mx - 9.dp.toPx(), my + 5.dp.toPx()),
                        size = Size(18.dp.toPx(), 10.dp.toPx()),
                        style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 16.dp, end = 108.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = headline,
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Bold),
                        color = onWave,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = onWave.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    mascotContent()
                    Column {
                        Text(
                            text = "Tap buddy to pet · Tap card for Wardrobe",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.palette.inkMuted
                        )
                    }
                }
                OrngPillBadge(text = badgeText, useMono = true, bgColor = tokens.palette.cardHighlight)
            }
        }
    }
}

@Composable
fun OrngPillBadge(
    text: String,
    modifier: Modifier = Modifier,
    bgColor: Color? = null,
    contentColor: Color? = null,
    useMono: Boolean = false
) {
    val tokens = LocalOrngTokens.current
    val bg = bgColor ?: tokens.palette.accent2.copy(alpha = 0.72f)
    val fg = AlbumArtPastelExtractor.ensureReadableInk(contentColor ?: tokens.palette.ink, bg)
    val borderW = if (tokens.palette.borderStyle == BorderStyle.CRISP_INK) 1.8.dp else 1.2.dp
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(borderW, tokens.palette.borderColor, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontFamily = if (useMono) tokens.monoFont else MaterialTheme.typography.labelSmall.fontFamily
            ),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// =========================================================================
// 3. COVER ART & MULTI-ART COLLAGE RENDERERS
// =========================================================================

@Composable
fun GenerativeAlbumCover(
    track: TrackEntity?,
    size: Dp = 64.dp,
    cornerRadius: Dp = 14.dp,
    modifier: Modifier = Modifier,
    showHiResBadge: Boolean = false
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val shape = RoundedCornerShape(cornerRadius)
    val seed = AlbumArtPastelExtractor.hexToColor(track?.artSeedColorHex ?: "#D7C5F9", tokens.palette.accent2)
    val accent = AlbumArtPastelExtractor.hexToColor(track?.artAccentColorHex ?: "#8C72CB", tokens.palette.accent)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Brush.linearGradient(listOf(seed, accent.copy(alpha = 0.72f))))
            .border(1.6.dp, tokens.palette.borderColor, shape),
        contentAlignment = Alignment.Center
    ) {
        if (!track?.artUri.isNullOrBlank()) {
            val imageRequest = remember(track?.artUri) {
                ImageRequest.Builder(context)
                    .data(track?.artUri)
                    .allowHardware(false)
                    .crossfade(160)
                    .build()
            }
            AsyncImage(
                model = imageRequest,
                contentDescription = "${track?.album ?: "Album"} cover art",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = this.size.width * 0.5f
                val cy = this.size.height * 0.5f
                val minDim = this.size.minDimension
                drawCircle(Color(0xFF14151E).copy(alpha = 0.22f), radius = minDim * 0.42f, center = Offset(cx, cy))
                drawCircle(Color.White.copy(alpha = 0.24f), radius = minDim * 0.34f, center = Offset(cx, cy))
                drawCircle(accent.copy(alpha = 0.42f), radius = minDim * 0.23f, center = Offset(cx, cy), style = Stroke(2.5f))
                drawCircle(Color.White.copy(alpha = 0.88f), radius = minDim * 0.085f, center = Offset(cx, cy))
                if (minDim > 80f) {
                    val tick = 5.dp.toPx()
                    val m = 5.dp.toPx()
                    drawLine(Color(0x55111111), Offset(m, m), Offset(m + tick, m), 1.5f)
                    drawLine(Color(0x55111111), Offset(m, m), Offset(m, m + tick), 1.5f)
                }
            }
            if (size >= 56.dp) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.88f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(5.dp)
                        .size(14.dp)
                )
            }
        }

        if (showHiResBadge && track != null && (track.bitDepth >= 24 || track.sampleRateHz >= 88_200) && size >= 64.dp) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xFFFFD84D))
                    .border(1.4.dp, Color(0xFF111111), RoundedCornerShape(5.dp))
                    .padding(horizontal = 4.dp, vertical = 1.5.dp)
            ) {
                Text(
                    text = "HR",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black
                    ),
                    color = Color(0xFF111111),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
fun AlbumMultiCoverArtwork(
    albumTracks: List<TrackEntity>,
    size: Dp = 64.dp,
    cornerRadius: Dp = 12.dp,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current

    // 1. Prefer an explicit folder cover file (cover.jpg / folder.jpg / front.jpg) as the Album / CD cover,
    //    while keeping every individual track's own embedded artUri untouched in Songs & Now Playing!
    val folderCoverUri by produceState<String?>(initialValue = null, key1 = albumTracks.firstOrNull()?.album, key2 = albumTracks.firstOrNull()?.folderLabel) {
        value = AlbumFolderCoverRegistry.resolveForAlbum(context, albumTracks)
    }

    if (!folderCoverUri.isNullOrBlank()) {
        val leadWithFolderCover = remember(albumTracks, folderCoverUri) {
            (albumTracks.firstOrNull() ?: TrackEntity(
                id = "folder_cover",
                uriString = "",
                title = "",
                artist = "",
                album = "",
                genre = "",
                durationMs = 0L,
                codec = "",
                sampleRateHz = 44100,
                bitDepth = 16,
                bitrateKbps = 320
            )).copy(artUri = folderCoverUri)
        }
        GenerativeAlbumCover(track = leadWithFolderCover, size = size, cornerRadius = cornerRadius, modifier = modifier)
        return
    }

    // 2. Deduplicate covers by URI + file byte size so tracks with identical embedded album covers
    //    never turn into a redundant 2x2 grid of 4 identical thumbnails!
    val distinctCovers = remember(albumTracks) {
        val withArt = albumTracks.filter { !it.artUri.isNullOrBlank() }
        val unique = mutableListOf<TrackEntity>()
        val seenKeys = mutableSetOf<String>()
        for (t in withArt) {
            val uriStr = t.artUri ?: continue
            val key = if (uriStr.startsWith("file://")) {
                val f = java.io.File(android.net.Uri.parse(uriStr).path.orEmpty())
                if (f.exists()) "len_${f.length()}" else uriStr
            } else uriStr
            if (seenKeys.add(key)) {
                unique.add(t)
                if (unique.size >= 4) break
            }
        }
        if (unique.size > 1) unique else emptyList()
    }

    if (distinctCovers.size <= 1) {
        val lead = albumTracks.firstOrNull { !it.artUri.isNullOrBlank() } ?: albumTracks.firstOrNull()
        GenerativeAlbumCover(track = lead, size = size, cornerRadius = cornerRadius, modifier = modifier)
        return
    }

    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(tokens.palette.surface2)
            .border(2.dp, tokens.palette.ink, shape)
    ) {
        val half = size / 2
        Column(modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    GenerativeAlbumCover(track = distinctCovers.getOrNull(0), size = half, cornerRadius = 0.dp, modifier = Modifier.fillMaxSize())
                }
                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    GenerativeAlbumCover(track = distinctCovers.getOrNull(1), size = half, cornerRadius = 0.dp, modifier = Modifier.fillMaxSize())
                }
            }
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    GenerativeAlbumCover(track = distinctCovers.getOrNull(2) ?: distinctCovers.getOrNull(1), size = half, cornerRadius = 0.dp, modifier = Modifier.fillMaxSize())
                }
                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    GenerativeAlbumCover(track = distinctCovers.getOrNull(3) ?: distinctCovers.getOrNull(0), size = half, cornerRadius = 0.dp, modifier = Modifier.fillMaxSize())
                }
            }
        }
        if (size >= 76.dp) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xFFCCFF00))
                    .border(1.4.dp, Color(0xFF111111), RoundedCornerShape(5.dp))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "${distinctCovers.size} ART",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Black),
                    color = Color(0xFF111111)
                )
            }
        }
    }
}

/**
 * Cached Poweramp-style Artist Portrait Resolver + Avatar:
 * 1. Fetches real HD artist portrait from Deezer API (cached in memory + filesDir/artist_portraits/).
 * 2. If offline or unavailable, seamlessly falls back to the artist's best Album/Folder cover from the user's library!
 */
object LibraryArtistPortraitCache {
    private val memory = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val misses = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private val client by lazy {
        okhttp3.OkHttpClient.Builder()
            .connectTimeout(4, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(4, java.util.concurrent.TimeUnit.SECONDS)
            .build()
    }

    suspend fun resolvePortraitUrl(context: android.content.Context, artistName: String): String? =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val clean = artistName
                .split("feat.", "ft.", "·", "•", ",", "&", ";")
                .firstOrNull()
                ?.trim()
                .orEmpty()
            if (clean.length < 2 || clean.equals("Unknown Artist", ignoreCase = true) || clean.equals("Various Artists", ignoreCase = true)) {
                return@withContext null
            }
            val key = clean.lowercase(java.util.Locale.US)
            memory[key]?.let { return@withContext it }

            val cacheDir = java.io.File(context.filesDir, "artist_portraits").apply { mkdirs() }
            val diskFile = java.io.File(cacheDir, "art_${kotlin.math.abs(key.hashCode())}.url")
            if (diskFile.exists()) {
                val saved = runCatching { diskFile.readText().trim() }.getOrDefault("")
                if (saved.startsWith("http")) {
                    memory[key] = saved
                    return@withContext saved
                }
            }
            val lastMiss = misses[key]
            if (lastMiss != null && System.currentTimeMillis() - lastMiss < 10 * 60_000L) return@withContext null

            val found = runCatching {
                val q = java.net.URLEncoder.encode(clean, "UTF-8")
                val req = okhttp3.Request.Builder()
                    .url("https://api.deezer.com/search/artist?q=$q&limit=5")
                    .header("Accept", "application/json")
                    .get()
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@runCatching null
                    val arr = org.json.JSONObject(resp.body?.string().orEmpty()).optJSONArray("data") ?: return@runCatching null
                    val targetNorm = key.replace(Regex("[^a-z0-9]"), "")
                    var bestFallback: String? = null
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val n = obj.optString("name").lowercase(java.util.Locale.US).replace(Regex("[^a-z0-9]"), "")
                        val pic = obj.optString("picture_xl").ifBlank { obj.optString("picture_big") }
                        if (pic.startsWith("http") && !pic.contains("artist//")) {
                            if (n == targetNorm) return@runCatching pic
                            if (bestFallback == null && (n.contains(targetNorm) || targetNorm.contains(n))) {
                                bestFallback = pic
                            }
                        }
                    }
                    bestFallback
                }
            }.getOrNull()

            if (!found.isNullOrBlank()) {
                memory[key] = found
                runCatching { diskFile.writeText(found) }
                found
            } else {
                misses[key] = System.currentTimeMillis()
                null
            }
        }
}

/**
 * Artist artwork selector for Library Artist Views:
 * Always uses real album / folder cover art directly from the artist's own tracks in the user's library
 * (zero inaccurate online portrait guessing, instant 0ms loading, crisp Neo-Brutal framing).
 */
@Composable
fun LibraryArtistPortraitAvatar(
    artistName: String,
    artistTracks: List<TrackEntity>,
    size: Dp = 54.dp,
    cornerRadius: Dp = size / 2,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val shape = RoundedCornerShape(cornerRadius)
    val bestArtTrack = remember(artistName, artistTracks) {
        artistTracks
            .sortedWith(
                compareByDescending<TrackEntity> { !it.artUri.isNullOrBlank() }
                    .thenByDescending { it.playCount }
                    .thenByDescending { it.year }
            )
            .firstOrNull()
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(tokens.palette.surface2)
            .border(2.2.dp, tokens.palette.borderColor, shape),
        contentAlignment = Alignment.Center
    ) {
        if (bestArtTrack != null && !bestArtTrack.artUri.isNullOrBlank()) {
            coil.compose.AsyncImage(
                model = bestArtTrack.artUri,
                contentDescription = artistName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (artistTracks.isNotEmpty()) {
            AlbumMultiCoverArtwork(
                albumTracks = artistTracks,
                size = size,
                cornerRadius = cornerRadius,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            BounzeMascotCanvas(
                mood = BounzyMood.LISTENING_VIBE,
                accentColor = tokens.palette.accent,
                secondaryColor = tokens.palette.accent2,
                modifier = Modifier.size(size * 0.72f)
            )
        }
    }
}

// =========================================================================
// 4. PRECISION SEEKBARS & ROTARY AUDIO KNOBS
// =========================================================================

@Composable
fun WaveformScrubber(
    peaksJson: String,
    progress: Float,
    abStartFrac: Float?,
    abEndFrac: Float?,
    onSeekFraction: (Float) -> Unit,
    onScrubbingChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val peaks = remember(peaksJson) {
        runCatching { Json.decodeFromString<List<Float>>(peaksJson) }
            .getOrDefault(List(72) { 0.42f })
            .ifEmpty { List(72) { 0.42f } }
    }
    var isScrubbing by remember { mutableStateOf(false) }
    var lastHapticBucket by remember { mutableIntStateOf(-1) }

    fun fireScrubHaptic(frac: Float) {
        val bucket = (frac * 24f).roundToInt()
        if (bucket != lastHapticBucket) {
            lastHapticBucket = bucket
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("waveform_scrubber")
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val f = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onScrubbingChanged(true)
                    onSeekFraction(f)
                    onScrubbingChanged(false)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        isScrubbing = true
                        lastHapticBucket = -1
                        onScrubbingChanged(true)
                    },
                    onDragEnd = {
                        isScrubbing = false
                        onScrubbingChanged(false)
                    },
                    onDragCancel = {
                        isScrubbing = false
                        onScrubbingChanged(false)
                    },
                    onHorizontalDrag = { change, _ ->
                        val f = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        fireScrubHaptic(f)
                        onSeekFraction(f)
                    }
                )
            }
    ) {
        val w = size.width
        val h = size.height
        val count = peaks.size
        val step = w / count
        val barW = (step * 0.64f).coerceAtLeast(2.5f)

        if (abStartFrac != null && abEndFrac != null && abEndFrac > abStartFrac) {
            drawRoundRect(
                color = tokens.palette.accent2.copy(alpha = 0.28f),
                topLeft = Offset(abStartFrac * w, 2f),
                size = Size((abEndFrac - abStartFrac) * w, h - 4f),
                cornerRadius = CornerRadius(10f, 10f)
            )
            drawLine(tokens.palette.success, Offset(abStartFrac * w, 4f), Offset(abStartFrac * w, h - 4f), strokeWidth = 2.6f)
            drawLine(tokens.palette.warning, Offset(abEndFrac * w, 4f), Offset(abEndFrac * w, h - 4f), strokeWidth = 2.6f)
        }

        peaks.forEachIndexed { idx, amp ->
            val frac = idx.toFloat() / count
            val barH = (h * amp.coerceIn(0.14f, 1f) * 0.90f)
            val x = idx * step + (step - barW) * 0.5f
            val y = (h - barH) * 0.5f
            val active = frac <= progress
            val nearPlayhead = abs(frac - progress) < 0.03f
            drawRoundRect(
                color = when {
                    nearPlayhead -> tokens.palette.cardHighlight
                    active -> tokens.palette.accent
                    else -> tokens.palette.inkMuted.copy(alpha = 0.26f)
                },
                topLeft = Offset(x, y),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f)
            )
        }

        val px = (progress.coerceIn(0f, 1f) * w)
        if (isScrubbing) {
            drawCircle(
                color = tokens.palette.accent.copy(alpha = 0.28f),
                radius = 15f,
                center = Offset(px, h * 0.5f)
            )
        }
        drawLine(
            color = tokens.palette.ink,
            start = Offset(px, 2f),
            end = Offset(px, h - 2f),
            strokeWidth = if (isScrubbing) 4.5f else 3f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = tokens.palette.accent,
            radius = if (isScrubbing) 8.5f else 5.5f,
            center = Offset(px, h * 0.5f)
        )
        drawCircle(
            color = tokens.palette.ink,
            radius = if (isScrubbing) 8.5f else 5.5f,
            center = Offset(px, h * 0.5f),
            style = Stroke(width = 1.8f)
        )

        abStartFrac?.let {
            drawCircle(tokens.palette.success, radius = 5.5f, center = Offset(it * w, 6f))
        }
        abEndFrac?.let {
            drawCircle(tokens.palette.warning, radius = 5.5f, center = Offset(it * w, 6f))
        }
    }
}

@Composable
fun CartoonProgressSeekbar(
    progress: Float,
    buddyId: String,
    isPlaying: Boolean,
    beatPulse: Float,
    abStartFrac: Float?,
    abEndFrac: Float?,
    onSeekFraction: (Float) -> Unit,
    onScrubbingChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    var isScrubbing by remember { mutableStateOf(false) }
    val clamped = progress.coerceIn(0f, 1f)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("waveform_scrubber")
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onScrubbingChanged(true)
                    onSeekFraction((offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                    onScrubbingChanged(false)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        isScrubbing = true
                        onScrubbingChanged(true)
                    },
                    onDragEnd = {
                        isScrubbing = false
                        onScrubbingChanged(false)
                    },
                    onDragCancel = {
                        isScrubbing = false
                        onScrubbingChanged(false)
                    },
                    onHorizontalDrag = { change, _ ->
                        onSeekFraction((change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                    }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val trackW = maxWidth
        val runnerOffset = (trackW - 28.dp) * clamped
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .offset(x = 2.dp, y = 2.dp)
                .background(tokens.palette.ink, CircleShape)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(CircleShape)
                .background(tokens.palette.surface)
                .border(1.8.dp, tokens.palette.ink, CircleShape)
        ) {
            if (abStartFrac != null && abEndFrac != null && abEndFrac > abStartFrac) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(abEndFrac)
                        .height(14.dp)
                        .background(tokens.palette.accent2.copy(alpha = 0.4f))
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .height(14.dp)
                    .background(
                        Brush.horizontalGradient(listOf(tokens.palette.accent, tokens.palette.cardHighlight))
                    )
            )
        }
        com.example.orng.companion.ProgressRunnerBuddy(
            buddyId = buddyId,
            isPlaying = isPlaying,
            isScrubbing = isScrubbing,
            beatPulse = beatPulse,
            modifier = Modifier.offset(x = runnerOffset, y = (-8).dp)
        )
    }
}

@Composable
fun AppleMusicGlassSeekbar(
    progress: Float,
    codecBadge: String,
    onSeekFraction: (Float) -> Unit,
    onScrubbingChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    var isScrubbing by remember { mutableStateOf(false) }
    val clamped = progress.coerceIn(0f, 1f)
    val barHeight by animateFloatAsState(
        targetValue = if (isScrubbing) 12f else 7f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "apple_capsule_h"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .testTag("waveform_scrubber")
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        onScrubbingChanged(true)
                        onSeekFraction((offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                        onScrubbingChanged(false)
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            isScrubbing = true
                            onScrubbingChanged(true)
                        },
                        onDragEnd = {
                            isScrubbing = false
                            onScrubbingChanged(false)
                        },
                        onDragCancel = {
                            isScrubbing = false
                            onScrubbingChanged(false)
                        },
                        onHorizontalDrag = { change, _ ->
                            onSeekFraction((change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                        }
                    )
                },
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barHeight.dp)
                    .clip(CircleShape)
                    .background(tokens.palette.ink.copy(alpha = 0.18f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(clamped)
                        .height(barHeight.dp)
                        .clip(CircleShape)
                        .background(if (tokens.palette.isDark) Color.White.copy(alpha = 0.92f) else tokens.palette.accent)
                )
            }
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(tokens.palette.surface.copy(alpha = 0.62f))
                .border(1.dp, tokens.palette.borderColor, RoundedCornerShape(50))
                .padding(horizontal = 10.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = RetroMuseIcons.LosslessWave,
                contentDescription = null,
                tint = tokens.palette.ink,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = "Lossless · $codecBadge",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 10.sp),
                color = tokens.palette.ink
            )
        }
    }
}

@Composable
fun PowerampSeekbarSwitcher(
    styleId: String,
    peaksJson: String,
    progress: Float,
    abStartFrac: Float?,
    abEndFrac: Float?,
    buddyId: String,
    isPlaying: Boolean,
    beatPulse: Float,
    codecBadge: String,
    onSeekFraction: (Float) -> Unit,
    onScrubbingChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BounzeSeekbarRouter(
        styleId = styleId,
        peaksJson = peaksJson,
        progress = progress,
        abStartFrac = abStartFrac,
        abEndFrac = abEndFrac,
        buddyId = buddyId,
        isPlaying = isPlaying,
        beatPulse = beatPulse,
        codecBadge = codecBadge,
        onSeekFraction = onSeekFraction,
        onScrubbingChanged = onScrubbingChanged,
        modifier = modifier
    )
}

@Composable
fun PowerampOverlappingWaveformSeekbar(
    styleId: String,
    peaksJson: String,
    progress: Float,
    positionText: String,
    durationText: String,
    isPlaying: Boolean,
    buddyId: String,
    beatPulse: Float,
    codecBadge: String,
    abStartFrac: Float?,
    abEndFrac: Float?,
    onSeekFraction: (Float) -> Unit,
    onScrubbingChanged: (Boolean) -> Unit = {},
    onTogglePlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(78.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            PowerampSeekbarSwitcher(
                styleId = styleId,
                peaksJson = peaksJson,
                progress = progress,
                abStartFrac = abStartFrac,
                abEndFrac = abEndFrac,
                buddyId = buddyId,
                isPlaying = isPlaying,
                beatPulse = beatPulse,
                codecBadge = codecBadge,
                onSeekFraction = onSeekFraction,
                onScrubbingChanged = onScrubbingChanged,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(tokens.palette.surface.copy(alpha = 0.94f))
                        .border(1.5.dp, tokens.palette.ink, RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = positionText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp
                        ),
                        color = tokens.palette.ink
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(tokens.palette.surface.copy(alpha = 0.94f))
                        .border(1.5.dp, tokens.palette.ink, RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = durationText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp
                        ),
                        color = tokens.palette.ink
                    )
                }
            }
        }

        val orbShadow = if (tokens.shadowOffset > 0.dp) 3.dp else 0.dp
        Box(
            modifier = Modifier
                .size(72.dp)
                .padding(end = orbShadow, bottom = orbShadow),
            contentAlignment = Alignment.Center
        ) {
            if (orbShadow > 0.dp) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = orbShadow, y = orbShadow)
                        .background(tokens.palette.ink, CircleShape)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(tokens.palette.accent)
                    .then(if (tokens.borderWidth > 0.dp) Modifier.border(tokens.borderWidth, tokens.palette.borderColor, CircleShape) else Modifier)
                    .testTag("np_play_pause_button")
                    .bouncyClick { onTogglePlay() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) RetroMuseIcons.PauseSolid else RetroMuseIcons.PlaySolid,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = tokens.palette.onAccent,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
}

@Composable
fun PowerampRotaryKnob(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    accentColor: Color? = null,
    modifier: Modifier = Modifier,
    defaultValue: Float = 0.5f
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val activeCol = accentColor ?: tokens.palette.accent
    val clamped = value.coerceIn(0f, 1f)
    var lastDetent by remember { mutableIntStateOf((clamped * 10f).roundToInt()) }

    fun updateWithDetent(nextVal: Float) {
        val safe = nextVal.coerceIn(0f, 1f)
        val detent = (safe * 10f).roundToInt()
        if (detent != lastDetent) {
            lastDetent = detent
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
        onValueChange(safe)
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(102.dp)
                .pointerInput(clamped) {
                    detectVerticalDragGestures { _, dragAmount ->
                        updateWithDetent(clamped - dragAmount / 240f)
                    }
                }
                .pointerInput(clamped) {
                    detectTapGestures(
                        onDoubleTap = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            updateWithDetent(defaultValue)
                        },
                        onTap = { offset ->
                            val frac = if (offset.x > size.width * 0.5f) (clamped + 0.1f) else (clamped - 0.1f)
                            updateWithDetent(frac)
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val outerR = size.minDimension * 0.44f
                val knobR = size.minDimension * 0.34f

                for (i in 0..16) {
                    val f = i / 16f
                    val angDeg = 135f + f * 270f
                    val rad = angDeg * (PI.toFloat() / 180f)
                    val p1 = Offset(cx + cos(rad) * (outerR - 4f), cy + sin(rad) * (outerR - 4f))
                    val p2 = Offset(cx + cos(rad) * (outerR + 5f), cy + sin(rad) * (outerR + 5f))
                    drawLine(
                        color = if (f <= clamped) activeCol else tokens.palette.inkMuted.copy(alpha = 0.32f),
                        start = p1,
                        end = p2,
                        strokeWidth = if (f <= clamped) 4.2f else 2.5f,
                        cap = StrokeCap.Round
                    )
                }

                drawCircle(tokens.palette.ink, radius = knobR, center = Offset(cx + 3.dp.toPx(), cy + 3.dp.toPx()))
                drawCircle(tokens.palette.surface, radius = knobR, center = Offset(cx, cy))
                drawCircle(tokens.palette.ink, radius = knobR, center = Offset(cx, cy), style = Stroke(2.5.dp.toPx()))

                // Subtle inner center cap
                drawCircle(tokens.palette.surface2, radius = knobR * 0.36f, center = Offset(cx, cy))
                drawCircle(tokens.palette.ink.copy(alpha = 0.35f), radius = knobR * 0.36f, center = Offset(cx, cy), style = Stroke(1.4.dp.toPx()))

                drawArc(
                    color = activeCol,
                    startAngle = 135f,
                    sweepAngle = clamped * 270f,
                    useCenter = false,
                    topLeft = Offset(cx - knobR * 0.78f, cy - knobR * 0.78f),
                    size = Size(knobR * 1.56f, knobR * 1.56f),
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )

                val needleAng = (135f + clamped * 270f) * (PI.toFloat() / 180f)
                val tip = Offset(cx + cos(needleAng) * (knobR * 0.66f), cy + sin(needleAng) * (knobR * 0.66f))
                drawLine(tokens.palette.ink, Offset(cx, cy), tip, strokeWidth = 3.2.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(activeCol, radius = 5.dp.toPx(), center = tip)
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.ExtraBold),
            color = tokens.palette.ink
        )
        OrngPillBadge(
            text = "${(clamped * 100).toInt()}%",
            useMono = true,
            bgColor = tokens.palette.cardHighlight
        )
    }
}

// =========================================================================
// 5. FLOATING MINI PLAYER BAR & LIVE AUDIO EQ
// =========================================================================

/**
 * App-wide hook so any track menu (Library, Now Playing, Search) can invoke BOUNZE! Drop
 * (share local audio track + synced .lrc, or 1-file .bounzepack bundle).
 */
val LocalShareTrackWithLrc = staticCompositionLocalOf<((TrackEntity, Boolean) -> Unit)?> { null }

/** App-wide hook to launch the ultra-fast BOUNZE! IT swipe-up launcher / Wi-Fi catcher modal. */
val LocalOpenBounzeDrop = staticCompositionLocalOf<((TrackEntity?) -> Unit)?> { null }

@Composable
fun MiniPlayerBar(
    track: TrackEntity?,
    isPlaying: Boolean,
    progress: Float,
    onTogglePlay: () -> Unit,
    onSkipNext: () -> Unit,
    onExpand: () -> Unit,
    onOpenQueue: (() -> Unit)? = null,
    onOpenVideo: (() -> Unit)? = null,
    onSkipPrev: (() -> Unit)? = null,
    onOpenParty: (() -> Unit)? = null,
    isPartyActive: Boolean = false,
    onOpenLyrics: (() -> Unit)? = null,
    trailingBuddy: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    if (track == null) return
    val shape = RoundedCornerShape(tokens.cardRadius)
    val shadowDp = if (tokens.shadowOffset > 0.dp) 3.5.dp else 2.dp
    var dragAccumY by remember { mutableFloatStateOf(0f) }
    var dragAccumX by remember { mutableFloatStateOf(0f) }

    val isLiveRadio = remember(track.id) {
        track.id.startsWith("stream_")
    }

    val livePulse = rememberInfiniteTransition(label = "miniStreamPulse")
    val liveDotAlpha by livePulse.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(720, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "miniDotAlpha"
    )

    // Measure ACTUAL available width (not full screenWidthDp!) so 3-zone tablet bar NEVER clips on 600-740dp!
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val availWidth = maxWidth
        val useTabletBar = availWidth >= 660.dp
        val showPartyLabel = availWidth >= 820.dp

    Box(
        modifier = Modifier
            .widthIn(max = 1120.dp)
            .fillMaxWidth()
            .padding(horizontal = if (useTabletBar) 16.dp else 12.dp, vertical = if (useTabletBar) 8.dp else 4.dp)
            .padding(end = shadowDp, bottom = shadowDp)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowDp, y = shadowDp)
                .background(tokens.palette.ink, shape)
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("mini_player_bar")
                .border(tokens.borderWidth, tokens.palette.ink, shape)
                .clip(shape)
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { dragAccumY = 0f },
                        onVerticalDrag = { _, dragAmount -> dragAccumY += dragAmount },
                        onDragEnd = {
                            if (dragAccumY < -42f) {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                onExpand()
                            }
                            dragAccumY = 0f
                        }
                    )
                }
                .pointerInput(onSkipPrev) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccumX = 0f },
                        onHorizontalDrag = { _, dragAmount -> dragAccumX += dragAmount },
                        onDragEnd = {
                            when {
                                dragAccumX < -72f -> {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    onSkipNext()
                                }
                                dragAccumX > 72f && onSkipPrev != null -> {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    onSkipPrev()
                                }
                            }
                            dragAccumX = 0f
                        }
                    )
                }
                .clickable(onClick = onExpand),
            color = tokens.palette.surface,
            shape = shape
        ) {
            if (useTabletBar) {
                // SPOTIFY / APPLE MUSIC 3-ZONE TABLET DOCKED PLAYER BAR
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // ZONE 1: Artwork + Track Meta
                        Row(
                            modifier = Modifier.weight(1.1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            GenerativeAlbumCover(track = track, size = 48.dp, cornerRadius = 12.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (isLiveRadio) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .alpha(if (isPlaying) liveDotAlpha else 0.6f)
                                                .clip(CircleShape)
                                                .background(if (isPlaying) Color(0xFFFF3B5C) else Color(0xFF7CD4FF))
                                        )
                                    }
                                    if (isPlaying) {
                                        NeoBrutalMiniEqBars(
                                            isPlaying = true,
                                            barColor = tokens.palette.accent,
                                            modifier = Modifier.size(width = 16.dp, height = 13.dp)
                                        )
                                    }
                                    Text(
                                        text = track.title,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = tokens.displayFont,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = tokens.palette.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                }
                                Text(
                                    text = if (isLiveRadio) {
                                        "${if (isPlaying) "LIVE RADIO" else "PAUSED"} / ${track.artist}"
                                    } else if (track.album.isNotBlank() && !track.album.equals(track.title, ignoreCase = true)) {
                                        "${track.artist} / ${track.album}"
                                    } else {
                                        track.artist
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                    color = tokens.palette.inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // ZONE 2: Centered Transport Controls + Progress Bar
                        Column(
                            modifier = Modifier.weight(1.0f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (onSkipPrev != null) {
                                    IconButton(
                                        onClick = onSkipPrev,
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = RetroMuseIcons.SkipPrevTwin,
                                            contentDescription = "Previous track",
                                            tint = tokens.palette.ink,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = onTogglePlay,
                                    modifier = Modifier
                                        .testTag("mini_play_pause_button")
                                        .size(42.dp)
                                        .background(tokens.palette.accent, CircleShape)
                                        .border(2.2.dp, tokens.palette.borderColor, CircleShape)
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) RetroMuseIcons.PauseSolid else RetroMuseIcons.PlaySolid,
                                        contentDescription = if (isPlaying) "Pause" else "Play",
                                        tint = tokens.palette.onAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = onSkipNext,
                                    modifier = Modifier
                                        .testTag("mini_next_button")
                                        .size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = RetroMuseIcons.SkipNextTwin,
                                        contentDescription = "Next track",
                                        tint = tokens.palette.ink,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(tokens.palette.surface2)
                                    .border(1.2.dp, tokens.palette.ink.copy(alpha = 0.25f), RoundedCornerShape(3.dp))
                            ) {
                                val clamped = progress.coerceIn(0f, 1f)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(clamped)
                                        .height(6.dp)
                                        .background(
                                            Brush.horizontalGradient(listOf(tokens.palette.accent, tokens.palette.cardHighlight))
                                        )
                                )
                            }
                        }

                        // ZONE 3: Studio Actions (Party Jam, Lyrics, Video, Queue)
                        Row(
                            modifier = Modifier.weight(0.95f),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (onOpenParty != null) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isPartyActive) Color(0xFFCCFF00) else tokens.palette.surface2)
                                        .border(1.8.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                                        .clickable(onClick = onOpenParty)
                                        .padding(horizontal = 9.dp, vertical = 6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (isPartyActive) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .alpha(liveDotAlpha)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFFFF3B5C))
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.Groups,
                                            contentDescription = "BOUNZE! Party",
                                            tint = if (isPartyActive) Color(0xFF111111) else tokens.palette.ink,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        if (showPartyLabel) {
                                            Text(
                                                text = if (isPartyActive) "LIVE" else "PARTY",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 10.sp
                                                ),
                                                color = if (isPartyActive) Color(0xFF111111) else tokens.palette.ink
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.width(6.dp))
                            }
                            if (onOpenLyrics != null) {
                                IconButton(onClick = onOpenLyrics, modifier = Modifier.size(38.dp)) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lyrics,
                                        contentDescription = "Lyrics",
                                        tint = tokens.palette.ink,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            if (onOpenVideo != null) {
                                IconButton(
                                    onClick = onOpenVideo,
                                    modifier = Modifier.testTag("mini_video_button").size(38.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.OndemandVideo,
                                        contentDescription = "Watch Video",
                                        tint = Color(0xFF111111),
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFF7CD4FF))
                                            .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                            .padding(5.dp)
                                    )
                                }
                            }
                            if (onOpenQueue != null) {
                                IconButton(
                                    onClick = onOpenQueue,
                                    modifier = Modifier.testTag("mini_queue_button").size(38.dp)
                                ) {
                                    Icon(
                                        imageVector = RetroMuseIcons.QueueStack,
                                        contentDescription = "Open Queue",
                                        tint = tokens.palette.ink,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GenerativeAlbumCover(track = track, size = 44.dp, cornerRadius = 11.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (isLiveRadio) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .alpha(if (isPlaying) liveDotAlpha else 0.6f)
                                        .clip(CircleShape)
                                        .background(if (isPlaying) Color(0xFFFF3B5C) else Color(0xFF7CD4FF))
                                )
                            }
                            if (isPlaying) {
                                NeoBrutalMiniEqBars(
                                    isPlaying = true,
                                    barColor = tokens.palette.accent,
                                    modifier = Modifier.size(width = 16.dp, height = 13.dp)
                                )
                            }
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = tokens.displayFont,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = tokens.palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                        Text(
                            text = if (isLiveRadio) {
                                "${if (isPlaying) "LIVE RADIO" else "PAUSED"} · ${track.artist}"
                            } else if (track.album.isNotBlank() && !track.album.equals(track.title, ignoreCase = true)) {
                                "${track.artist} · ${track.album}"
                            } else {
                                track.artist
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                            color = tokens.palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (onOpenVideo != null) {
                        IconButton(
                            onClick = onOpenVideo,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("mini_video_button")
                                .size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OndemandVideo,
                                contentDescription = "Watch Video",
                                tint = Color(0xFF111111),
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF7CD4FF))
                                    .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                    .padding(5.dp)
                            )
                        }
                    } else if (onOpenQueue != null) {
                        IconButton(
                            onClick = onOpenQueue,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("mini_queue_button")
                        ) {
                            Icon(
                                imageVector = RetroMuseIcons.QueueStack,
                                contentDescription = "Open Queue",
                                tint = tokens.palette.ink,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onTogglePlay,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("mini_play_pause_button")
                            .background(tokens.palette.accent, CircleShape)
                            .border(tokens.borderWidth.coerceAtMost(2.dp), tokens.palette.borderColor, CircleShape)
                            .size(40.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) RetroMuseIcons.PauseSolid else RetroMuseIcons.PlaySolid,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = tokens.palette.onAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onSkipNext,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("mini_next_button")
                    ) {
                        Icon(
                            imageVector = RetroMuseIcons.SkipNextTwin,
                            contentDescription = "Next track",
                            tint = tokens.palette.ink,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (trailingBuddy != null) {
                        trailingBuddy()
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(tokens.palette.surface2)
                ) {
                    val clamped = progress.coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(clamped)
                            .height(4.dp)
                            .background(
                                Brush.horizontalGradient(listOf(tokens.palette.accent, tokens.palette.cardHighlight))
                            )
                    )
                }
            }
            }
        }
    }
    }
}

@Composable
fun NeoBrutalMiniEqBars(
    isPlaying: Boolean,
    barColor: Color = Color(0xFFCCFF00),
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "mini_eq_bars")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(760, easing = LinearEasing)),
        label = "mini_eq_phase"
    )
    Canvas(modifier = modifier) {
        val count = 4
        val gap = 1.6.dp.toPx()
        val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(1.8f)
        for (i in 0 until count) {
            val frac = if (isPlaying) {
                (0.26f + 0.72f * abs(sin(phase + i * 1.15f))).coerceIn(0.22f, 1f)
            } else {
                0.28f
            }
            val bh = size.height * frac
            drawRoundRect(
                color = barColor,
                topLeft = Offset(i * (barW + gap), size.height - bh),
                size = Size(barW, bh),
                cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
            )
        }
    }
}

// =========================================================================
// 6. TIME, SIZE & HAPTIC INTERACTION HELPERS
// =========================================================================

fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val min = (totalSec % 3600L) / 60L
    val sec = totalSec % 60L
    return if (hrs > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hrs, min, sec)
    } else {
        String.format(Locale.US, "%d:%02d", min, sec)
    }
}

fun formatDurationVerbose(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val min = (totalSec % 3600L) / 60L
    val sec = totalSec % 60L
    return when {
        hrs > 0L -> "${hrs}h ${min}m"
        min > 0L -> "${min}m ${sec}s"
        else -> "${sec}s"
    }
}

fun formatEstimatedFileSizeMb(bitrateKbps: Int, durationMs: Long): String {
    val mb = (bitrateKbps.coerceAtLeast(64) * (durationMs / 1000.0)) / 8192.0
    return String.format(Locale.US, "%.1f MB", mb)
}

fun Modifier.bouncyClick(onClick: () -> Unit): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val view = LocalView.current
    LaunchedEffect(pressed) {
        if (pressed) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }
    // Single GPU-only rubbery BOUNZE! spring (half the animation allocations, 2x bouncier feel!)
    val pressProgress by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.34f,
            stiffness = 560f
        ),
        label = "bounze_press_spring"
    )
    this
        .graphicsLayer {
            val p = pressProgress
            scaleX = 1f - p * 0.055f
            scaleY = 1f - p * 0.085f
            translationX = p * 3.5f
            translationY = p * 5.0f
        }
        .clickable(
            interactionSource = interactionSource,
            indication = androidx.compose.material3.ripple(),
            onClick = onClick
        )
}

@Composable
fun CuteSparkleOverlay(
    burstKey: Int,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val progress = remember { Animatable(1f) }
    LaunchedEffect(burstKey) {
        if (burstKey > 0) {
            progress.snapTo(0f)
            progress.animateTo(1f, animationSpec = tween(900))
        }
    }
    if (burstKey <= 0 || progress.value >= 0.99f) return

    val t = progress.value
    Canvas(modifier = modifier.fillMaxSize()) {
        val sparks = listOf(
            Triple(0.24f, 0.42f, tokens.palette.accent),
            Triple(0.76f, 0.38f, tokens.palette.accent2),
            Triple(0.50f, 0.26f, tokens.palette.cardHighlight),
            Triple(0.36f, 0.56f, Color(0xFFF48FB1)),
            Triple(0.66f, 0.54f, tokens.palette.accent),
            Triple(0.18f, 0.62f, tokens.palette.accent2)
        )
        sparks.forEachIndexed { idx, (xf, yf, col) ->
            val dx = (idx - 2.5f) * 18.dp.toPx() * t
            val dy = -72.dp.toPx() * t - (idx % 3) * 14.dp.toPx() * t
            val cx = size.width * xf + dx
            val cy = size.height * yf + dy
            val rad = (7.dp.toPx() + (idx % 3) * 3.dp.toPx()) * (1f - t * 0.45f)
            val alpha = (1f - t).coerceIn(0f, 1f)
            drawFourPointStar(Offset(cx, cy), rad, col.copy(alpha = alpha))
            drawCircle(Color.White.copy(alpha = alpha * 0.7f), radius = rad * 0.25f, center = Offset(cx, cy))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CuteMoodAndStudyStrip(
    activeMood: String,
    pomodoroText: String,
    pomodoroRunning: Boolean,
    onCycleMood: () -> Unit,
    onOpenTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val moodLabel = when (activeMood) {
        "Focus" -> "MOOD: FOCUS"
        "Dreamy" -> "MOOD: DREAMY"
        "Hype" -> "MOOD: HYPE"
        else -> "MOOD: COZY"
    }
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        OrngPillBadge(
            text = moodLabel,
            bgColor = tokens.palette.cardHighlight.copy(alpha = 0.85f),
            useMono = true,
            modifier = Modifier.bouncyClick { onCycleMood() }
        )
        OrngPillBadge(
            text = if (pomodoroRunning) "STUDY · $pomodoroText" else "TIMER · $pomodoroText",
            bgColor = if (pomodoroRunning) tokens.palette.accent2.copy(alpha = 0.65f) else tokens.palette.surface,
            useMono = true,
            modifier = Modifier.bouncyClick { onOpenTimer() }
        )
    }
}

// =========================================================================
// 7. TACTILE NEO-BRUTALIST FORM CONTROLS (SWITCH, SLIDER, BUTTONS, PILLS)
// =========================================================================

@Composable
fun NeoBrutalSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    activeTrackColor: Color? = null
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val trackBg by animateColorAsState(
        targetValue = if (checked) (activeTrackColor ?: tokens.palette.accent) else tokens.palette.surface2,
        animationSpec = tween(150),
        label = "nb_switch_track"
    )
    val thumbOffset by animateFloatAsState(
        targetValue = if (checked) 24f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "nb_switch_thumb"
    )
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .bouncyClick {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(56.dp)
                .height(30.dp)
                .padding(end = 2.dp, bottom = 2.dp)
        ) {
            val switchShadow = if (tokens.palette.isDark) Color(0x99000000) else tokens.palette.ink
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 2.dp, y = 2.dp)
                    .background(switchShadow, RoundedCornerShape(50))
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(50))
                    .background(trackBg)
                    .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(50))
                    .padding(horizontal = 3.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                val thumbBg = when {
                    checked -> tokens.palette.onAccent
                    tokens.palette.isDark -> Color(0xFFE2E8F0)
                    else -> tokens.palette.cardHighlight
                }
                Box(
                    modifier = Modifier
                        .offset(x = thumbOffset.dp)
                        .size(21.dp)
                        .clip(CircleShape)
                        .background(thumbBg)
                        .border(2.dp, tokens.palette.borderColor, CircleShape)
                )
            }
        }
    }
}

@Composable
fun NeoBrutalSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    modifier: Modifier = Modifier,
    fillColor: Color? = null
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val frac = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val barFill = fillColor ?: tokens.palette.accent
    var lastDetent by remember { mutableIntStateOf((frac * 20f).roundToInt()) }

    fun emitValue(f: Float) {
        val clamped = f.coerceIn(0f, 1f)
        val detent = (clamped * 20f).roundToInt()
        if (detent != lastDetent) {
            lastDetent = detent
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
        onValueChange(valueRange.start + clamped * span)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .pointerInput(valueRange) {
                detectTapGestures { pos ->
                    emitValue(pos.x / size.width.coerceAtLeast(1))
                }
            }
            .pointerInput(valueRange) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    emitValue(change.position.x / size.width.coerceAtLeast(1))
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val totalW = maxWidth
        val sliderShadow = if (tokens.palette.isDark) Color(0x99000000) else tokens.palette.ink
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .offset(x = 2.dp, y = 2.dp)
                .background(sliderShadow, RoundedCornerShape(50))
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(50))
                .background(tokens.palette.surface)
                .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(50))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(frac)
                    .height(14.dp)
                    .background(barFill)
            )
        }
        val thumbW = 19.dp
        val thumbX = (totalW - thumbW) * frac
        val thumbFill = if (tokens.palette.isDark) Color(0xFFF8FAFC) else tokens.palette.cardHighlight
        val thumbNotch = com.example.ui.theme.AlbumArtPastelExtractor.ensureReadableInk(Color(0xFF111111), thumbFill)
        Box(
            modifier = Modifier
                .offset(x = thumbX + 1.5.dp, y = 1.5.dp)
                .width(thumbW)
                .height(24.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(sliderShadow)
        )
        Box(
            modifier = Modifier
                .offset(x = thumbX)
                .width(thumbW)
                .height(24.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(thumbFill)
                .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(10.dp)
                    .background(thumbNotch)
            )
        }
    }
}

@Composable
fun NeoBrutalCircleButton(
    onClick: () -> Unit,
    bgColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalOrngTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val view = LocalView.current
    LaunchedEffect(pressed) {
        if (pressed) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }
    val shift by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessHigh),
        label = "circle_btn_press"
    )
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size + 3.dp),
        contentAlignment = Alignment.TopStart
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .offset(x = 3.dp, y = 3.dp)
                .background(tokens.palette.ink, CircleShape)
        )
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    val d = 3.dp.toPx() * shift
                    translationX = d
                    translationY = d
                }
                .clip(CircleShape)
                .background(bgColor, CircleShape)
                .border(2.dp, tokens.palette.borderColor, CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(),
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

@Composable
fun NeoBrutalOptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedColor: Color? = null,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null
) {
    val tokens = LocalOrngTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val view = LocalView.current
    LaunchedEffect(pressed) {
        if (pressed) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }
    val bg = if (selected) (selectedColor ?: tokens.palette.accent) else if (tokens.isIosGlass) tokens.palette.surface.copy(alpha = 0.65f) else tokens.palette.surface
    val fg = AlbumArtPastelExtractor.ensureReadableInk(
        if (selected) tokens.palette.onAccent else tokens.palette.ink,
        bg
    )
    // Keep constant layout dimensions between selected & unselected states so FlowRow pills
    // (like Search scope filters) NEVER shift or push "Lyrics" onto a new line when tapped!
    val shape = RoundedCornerShape(if (tokens.isIosGlass) 999.dp else 14.dp)
    val shadow = if (!tokens.isIosGlass) 2.5.dp else 0.dp
    val shadowColor = if (tokens.palette.isDark) Color(0x99000000) else tokens.palette.ink
    val shift by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
        label = "pill_keycap_press"
    )
    val pillBorderColor = if (tokens.isIosGlass) Color.White.copy(alpha = if (selected) 0.45f else 0.22f) else tokens.palette.borderColor
    Box(
        modifier = modifier.padding(end = shadow, bottom = shadow),
        propagateMinConstraints = true
    ) {
        if (shadow > 0.dp) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = shadow, y = shadow)
                    .background(shadowColor, shape)
            )
        }
        Box(
            modifier = Modifier
                .graphicsLayer {
                    val d = shadow.toPx() * shift
                    translationX = d
                    translationY = d
                }
                .clip(shape)
                .background(bg, shape)
                .border(if (tokens.isIosGlass) 1.dp else 2.dp, pillBorderColor, shape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(),
                    onClick = onClick
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Black
                    ),
                    color = fg,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                if (trailingIcon != null) {
                    Icon(
                        imageVector = trailingIcon,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun NeoBrutal3DCard(
    modifier: Modifier = Modifier,
    faceColor: Color? = null,
    extrudeColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalOrngTokens.current
    val face = faceColor ?: tokens.palette.surface
    val wall = extrudeColor ?: tokens.palette.cardHighlight
    val shape = RoundedCornerShape(tokens.cardRadius)
    Box(
        modifier = modifier
            .padding(end = 6.dp, bottom = 6.dp)
            .then(if (onClick != null) Modifier.bouncyClick(onClick) else Modifier)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 6.dp, y = 6.dp)
                .clip(shape)
                .background(wall, shape)
                .border(2.2.dp, tokens.palette.borderColor, shape)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(face, shape)
                .border(2.2.dp, tokens.palette.borderColor, shape),
            content = content
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NeoBrutalTickerBar(
    items: List<String>,
    modifier: Modifier = Modifier,
    bgColor: Color? = null
) {
    val tokens = LocalOrngTokens.current
    val bg = bgColor ?: tokens.palette.cardHighlight
    val fg = AlbumArtPastelExtractor.ensureReadableInk(tokens.palette.ink, bg)
    val baseChunk = items.joinToString("   *   ").uppercase(Locale.US)
    val seamlessLoop = "$baseChunk   *   $baseChunk   *   "
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(end = 3.dp, bottom = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 3.dp, y = 3.dp)
                .clip(shape)
                .background(tokens.palette.ink)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(bg)
                .border(2.dp, tokens.palette.borderColor, shape)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = seamlessLoop,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp
                ),
                color = fg,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .basicMarquee(
                        iterations = Int.MAX_VALUE,
                        initialDelayMillis = 0,
                        repeatDelayMillis = 0,
                        spacing = MarqueeSpacing(0.dp),
                        velocity = 44.dp
                    )
            )
        }
    }
}

// =========================================================================
// 8. SHARED ZERO-CROP EDGE-TO-EDGE MODAL KIT & EDITORIAL STUDIO COMPONENTS
// =========================================================================

/**
 * Universal zero-crop edge-to-edge full-screen modal sheet for Library Options, Seekbar Studio,
 * Custom Theme Studio, Delete Track, Account Sign-In, and Country Picker modals.
 * Extends [headerColor] seamlessly behind the status bar & camera cutout.
 */
@Composable
fun BounzeEdgeToEdgeModalSheet(
    title: String,
    subtitle: String,
    headerColor: Color,
    onDismiss: () -> Unit,
    trailingAction: (@Composable () -> Unit)? = null,
    scrollable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val isLightHeader = headerColor.luminance() > 0.35f

    BounzeFullBleedDialog(
        onDismissRequest = onDismiss,
        lightStatusBarIcons = isLightHeader
    ) {
        OrngBackdrop(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
            ) {
                BrutalModalTopHeader(
                    title = title,
                    subtitle = subtitle,
                    headerBg = headerColor,
                    onClose = onDismiss,
                    trailingAction = trailingAction
                )
                val bodyMod = if (scrollable) {
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .padding(bottom = navBottomInset + 20.dp)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .padding(bottom = navBottomInset + 12.dp)
                }
                Column(
                    modifier = bodyMod,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content
                )
            }
        }
    }
}

/**
 * Edge-to-edge Neo-Brutalist confirmation modal for destructive or high-impact actions
 * (Delete Track, Clear Playlist, Reset Studio, etc.) with zero top crop.
 */
@Composable
fun BounzeBrutalConfirmModal(
    title: String,
    subtitle: String,
    message: String,
    confirmLabel: String = "CONFIRM",
    cancelLabel: String = "CANCEL",
    isDestructive: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val headerBg = if (isDestructive) Color(0xFFFF6B57) else Color(0xFFFFD84D)

    BounzeEdgeToEdgeModalSheet(
        title = title,
        subtitle = subtitle,
        headerColor = headerBg,
        onDismiss = onDismiss,
        scrollable = false
    ) {
        Spacer(Modifier.weight(0.35f))
        NeoBrutal3DCard(
            faceColor = tokens.palette.surface,
            extrudeColor = headerBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(headerBg)
                        .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isDestructive) Icons.Rounded.DeleteForever else Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = Color(0xFF111111),
                        modifier = Modifier.size(30.dp)
                    )
                }
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                    color = tokens.palette.ink,
                    textAlign = TextAlign.Center
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BrutalMechanicalButton(
                        onClick = onDismiss,
                        containerColor = tokens.palette.surface2,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 13.dp)
                    ) {
                        Text(
                            text = cancelLabel,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = tokens.palette.ink,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    BrutalMechanicalButton(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            onConfirm()
                            onDismiss()
                        },
                        containerColor = if (isDestructive) Color(0xFFFF4D6D) else Color(0xFFCCFF00),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 13.dp)
                    ) {
                        Text(
                            text = confirmLabel,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = if (isDestructive) Color.White else Color(0xFF111111),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
        Spacer(Modifier.weight(0.65f))
    }
}

@Composable
fun BounzeSectionBanner(
    title: String,
    badge: String? = null,
    badgeColor: Color = Color(0xFFCCFF00),
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(20.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(badgeColor)
                    .border(1.2.dp, tokens.palette.ink, RoundedCornerShape(3.dp))
            )
            Text(
                text = title.uppercase(Locale.US),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.6.sp
                ),
                color = tokens.palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!badge.isNullOrBlank()) {
                OrngPillBadge(text = badge, bgColor = badgeColor, contentColor = Color(0xFF111111), useMono = true)
            }
        }
        if (!actionLabel.isNullOrBlank() && onActionClick != null) {
            NeoBrutalOptionPill(
                label = actionLabel,
                selected = false,
                onClick = onActionClick
            )
        }
    }
}

@Composable
fun BounzeMetricBadgeTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    subtext: String? = null,
    onClick: (() -> Unit)? = null
) {
    val tokens = LocalOrngTokens.current
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .padding(end = 3.5.dp, bottom = 3.5.dp)
            .then(if (onClick != null) Modifier.bouncyClick(onClick) else Modifier)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 3.5.dp, y = 3.5.dp)
                .clip(shape)
                .background(tokens.palette.ink)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(accent)
                .border(2.2.dp, tokens.palette.ink, shape)
                .padding(horizontal = 11.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label.uppercase(Locale.US),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 8.5.sp
                ),
                color = Color(0xFF111111),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black
                ),
                color = Color(0xFF111111),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtext.isNullOrBlank()) {
                Text(
                    text = subtext,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 8.5.sp),
                    color = Color(0xFF282433),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BounzeAudioFormatBadgeRow(
    track: TrackEntity,
    modifier: Modifier = Modifier
) {
    val isLossless = track.codec.uppercase(Locale.US) in setOf("FLAC", "WAV", "ALAC", "AIFF", "DSF")
    val isHiRes = track.bitDepth >= 24 || track.sampleRateHz >= 88_200
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (isHiRes) {
            OrngPillBadge(text = "HI-RES ${track.bitDepth}-BIT", bgColor = Color(0xFFFFD84D), contentColor = Color(0xFF111111), useMono = true)
        }
        OrngPillBadge(
            text = if (isLossless) "LOSSLESS ${track.codec}" else track.codec,
            bgColor = Color(0xFFCCFF00),
            contentColor = Color(0xFF111111),
            useMono = true
        )
        OrngPillBadge(
            text = "${String.format(Locale.US, "%.1f", track.sampleRateHz / 1000f)} KHZ",
            bgColor = Color(0xFF7CD4FF),
            contentColor = Color(0xFF111111),
            useMono = true
        )
        if (track.bitrateKbps > 0) {
            OrngPillBadge(
                text = "${track.bitrateKbps} KBPS",
                bgColor = Color(0xFFC7B8FF),
                contentColor = Color(0xFF111111),
                useMono = true
            )
        }
    }
}

@Composable
fun BounzeSegmentedControl(
    options: List<Pair<String, String>>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    activeBg: Color = Color(0xFFCCFF00)
) {
    val tokens = LocalOrngTokens.current
    val shape = RoundedCornerShape(14.dp)
    Box(modifier = modifier.fillMaxWidth().padding(end = 3.dp, bottom = 3.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 3.dp, y = 3.dp)
                .clip(shape)
                .background(tokens.palette.ink)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(tokens.palette.surface)
                .border(2.2.dp, tokens.palette.ink, shape)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { (id, label) ->
                val isSel = id == selectedId
                val pillBg by animateColorAsState(
                    targetValue = if (isSel) activeBg else Color.Transparent,
                    animationSpec = tween(140),
                    label = "seg_bg_$id"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(pillBg)
                        .then(if (isSel) Modifier.border(1.8.dp, Color(0xFF111111), RoundedCornerShape(10.dp)) else Modifier)
                        .bouncyClick { onSelect(id) }
                        .padding(vertical = 8.dp, horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp
                        ),
                        color = if (isSel) Color(0xFF111111) else tokens.palette.inkMuted,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun BounzeEmptyStateCard(
    title: String,
    subtitle: String,
    ctaLabel: String? = null,
    onCtaClick: (() -> Unit)? = null,
    accentColor: Color = Color(0xFFFFD84D),
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    OrngCard(containerColor = tokens.palette.surface, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NeoBrutalWinkingMascot(size = 64.dp, isWinking = true, beatPulse = 0.25f)
            Text(
                text = title.uppercase(Locale.US),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black
                ),
                color = tokens.palette.ink,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.palette.inkMuted,
                textAlign = TextAlign.Center
            )
            if (!ctaLabel.isNullOrBlank() && onCtaClick != null) {
                BrutalMechanicalButton(
                    onClick = onCtaClick,
                    containerColor = accentColor,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 11.dp)
                ) {
                    Text(
                        text = ctaLabel.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = Color(0xFF111111)
                    )
                }
            }
        }
    }
}

@Composable
fun BounzeLoadingPulseBanner(
    label: String,
    accentColor: Color = Color(0xFFCCFF00),
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val inf = rememberInfiniteTransition(label = "bounze_loading_pulse")
    val slideFrac by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(950, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "loading_slide"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF14151E))
            .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label.uppercase(Locale.US),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black
            ),
            color = accentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Color(0xFF282B3A))
        ) {
            val pillW = maxWidth * 0.36f
            Box(
                modifier = Modifier
                    .offset(x = (maxWidth - pillW) * slideFrac)
                    .width(pillW)
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(accentColor)
            )
        }
    }
}
