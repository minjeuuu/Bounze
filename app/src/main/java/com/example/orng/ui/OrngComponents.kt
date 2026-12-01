package com.example.orng.ui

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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OndemandVideo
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
import kotlin.math.sin

@Composable
fun OrngBackdrop(
    modifier: Modifier = Modifier,
    showAmbientDecor: Boolean = true,
    beatPulse: Float = 0f,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalOrngTokens.current
    val style = if (!tokens.gridPaperEnabled && tokens.paperBackdropStyle == "GRAPH_GRID") {
        "FLAT_BOLD"
    } else {
        tokens.paperBackdropStyle
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                if (tokens.isIosGlass) {
                    Brush.verticalGradient(
                        listOf(
                            tokens.palette.bg,
                            tokens.palette.accent.copy(alpha = if (tokens.palette.isDark) 0.16f else 0.12f),
                            tokens.palette.bg
                        )
                    )
                } else {
                    Brush.verticalGradient(listOf(tokens.palette.bg, tokens.palette.bg))
                }
            )
    ) {
        if (style != "FLAT_BOLD" && !tokens.isIosGlass) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val baseInk = tokens.palette.ink
                val isDark = tokens.palette.isDark
                when (style) {
                    "GRAPH_GRID" -> {
                        val step = 24.dp.toPx()
                        val lineColor = baseInk.copy(alpha = if (isDark) 0.11f else 0.09f)
                        val majorColor = baseInk.copy(alpha = if (isDark) 0.20f else 0.16f)
                        val accentTile = tokens.palette.accent.copy(alpha = if (isDark) 0.12f else 0.10f)
                        val accentTile2 = tokens.palette.cardHighlight.copy(alpha = if (isDark) 0.11f else 0.14f)
                        var x = 0f
                        var col = 0
                        while (x <= size.width) {
                            drawLine(if (col % 4 == 0) majorColor else lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = if (col % 4 == 0) 1.6f else 1f)
                            x += step
                            col++
                        }
                        var y = 0f
                        var row = 0
                        while (y <= size.height) {
                            drawLine(if (row % 4 == 0) majorColor else lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = if (row % 4 == 0) 1.6f else 1f)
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
                        val tileAccent = tokens.palette.cardHighlight.copy(alpha = if (isDark) 0.06f else 0.10f)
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
                        val popC = tokens.palette.cardHighlight.copy(alpha = if (isDark) 0.08f else 0.12f)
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
                        val dotColor = baseInk.copy(alpha = if (isDark) 0.18f else 0.14f)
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
                        val wireColor = baseInk.copy(alpha = if (isDark) 0.16f else 0.12f)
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
                }
            }
        }
        // Global Neo-Brutalist geometric & cartoon ambient shapes across every screen & modal
        if (showAmbientDecor && !tokens.isIosGlass) {
            NeoBrutalAmbientCanvas(
                enabled = true,
                reducedMotion = false,
                alpha = if (tokens.palette.isDark) 0.72f else 0.85f,
                beatPulse = beatPulse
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

@Composable
fun OrngCard(
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    onClick: (() -> Unit)? = null,
    windowTitle: String? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalOrngTokens.current
    val shape = RoundedCornerShape(if (tokens.isIosGlass) 24.dp else tokens.cardRadius)
    val baseBg = containerColor ?: tokens.palette.surface
    val bg = if (tokens.isIosGlass) {
        baseBg.copy(alpha = if (tokens.palette.isDark) 0.52f else 0.78f)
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
    val showRetroDots = tokens.isRetroWindow && windowTitle != null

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
            view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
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
                val barInk = AlbumArtPastelExtractor.ensureReadableInk(tokens.palette.ink, tokens.palette.cardHighlight)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.palette.cardHighlight)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(3) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(12.dp)
                                    .background(barInk)
                            )
                        }
                        Spacer(Modifier.width(5.dp))
                        NeoBrutalCartoonSticker(
                            kind = BrutalStickerKind.COMIC_SPARK,
                            size = 13.dp,
                            primaryColor = Color(0xFFFF9DE2),
                            rotationDeg = 0f
                        )
                        Spacer(Modifier.width(4.dp))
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
    val armWave = 0f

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

/**
 * Forces software bitmap decoding (`allowHardware(false)`) on Coil requests so
 * `captureLayer.toImageBitmap()` in Creative Export Lab (Riso, Sticker Bomb, Poster, Polaroid)
 * never exports blank white PNGs.
 */
@Composable
fun GenerativeAlbumCover(
    track: TrackEntity?,
    size: Dp = 64.dp,
    cornerRadius: Dp = 14.dp,
    modifier: Modifier = Modifier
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
            .background(Brush.linearGradient(listOf(seed, accent.copy(alpha = 0.65f))))
            .border(1.2.dp, tokens.palette.borderColor, shape),
        contentAlignment = Alignment.Center
    ) {
        if (!track?.artUri.isNullOrBlank()) {
            val imageRequest = remember(track?.artUri) {
                ImageRequest.Builder(context)
                    .data(track?.artUri)
                    .allowHardware(false)
                    .crossfade(false)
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
                drawCircle(Color.White.copy(alpha = 0.25f), radius = this.size.minDimension * 0.36f, center = Offset(cx, cy))
                drawCircle(accent.copy(alpha = 0.35f), radius = this.size.minDimension * 0.22f, center = Offset(cx, cy), style = Stroke(2.5f))
                drawCircle(Color.White.copy(alpha = 0.85f), radius = this.size.minDimension * 0.08f, center = Offset(cx, cy))
            }
            if (size >= 56.dp) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .size(14.dp)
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
    val distinctCovers = remember(albumTracks) {
        val withArt = albumTracks.filter { !it.artUri.isNullOrBlank() }.distinctBy { it.artUri }
        if (withArt.size > 1) withArt.take(4) else emptyList()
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
    val peaks = remember(peaksJson) {
        runCatching { Json.decodeFromString<List<Float>>(peaksJson) }
            .getOrDefault(List(72) { 0.42f })
            .ifEmpty { List(72) { 0.42f } }
    }
    var isScrubbing by remember { mutableStateOf(false) }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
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
        drawLine(
            color = tokens.palette.ink,
            start = Offset(px, 2f),
            end = Offset(px, h - 2f),
            strokeWidth = if (isScrubbing) 4.5f else 3f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = tokens.palette.accent,
            radius = if (isScrubbing) 8f else 5.5f,
            center = Offset(px, h * 0.5f)
        )

        abStartFrac?.let {
            drawCircle(tokens.palette.success, radius = 6f, center = Offset(it * w, 6f))
        }
        abEndFrac?.let {
            drawCircle(tokens.palette.warning, radius = 6f, center = Offset(it * w, 6f))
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
    when (styleId) {
        com.example.orng.data.SeekbarStyle.CARTOON_RUNNER.id -> CartoonProgressSeekbar(
            progress = progress,
            buddyId = buddyId,
            isPlaying = isPlaying,
            beatPulse = beatPulse,
            abStartFrac = abStartFrac,
            abEndFrac = abEndFrac,
            onSeekFraction = onSeekFraction,
            onScrubbingChanged = onScrubbingChanged,
            modifier = modifier
        )
        com.example.orng.data.SeekbarStyle.APPLE_CAPSULE.id -> AppleMusicGlassSeekbar(
            progress = progress,
            codecBadge = codecBadge,
            onSeekFraction = onSeekFraction,
            onScrubbingChanged = onScrubbingChanged,
            modifier = modifier
        )
        else -> WaveformScrubber(
            peaksJson = peaksJson,
            progress = progress,
            abStartFrac = abStartFrac,
            abEndFrac = abEndFrac,
            onSeekFraction = onSeekFraction,
            onScrubbingChanged = onScrubbingChanged,
            modifier = modifier
        )
    }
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
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val activeCol = accentColor ?: tokens.palette.accent
    val clamped = value.coerceIn(0f, 1f)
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
                        onValueChange((clamped - dragAmount / 240f).coerceIn(0f, 1f))
                    }
                }
                .pointerInput(clamped) {
                    detectTapGestures { offset ->
                        val frac = if (offset.x > size.width * 0.5f) (clamped + 0.1f) else (clamped - 0.1f)
                        onValueChange(frac.coerceIn(0f, 1f))
                    }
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
    trailingBuddy: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    if (track == null) return
    val shape = RoundedCornerShape(tokens.cardRadius)
    val shadowDp = if (tokens.shadowOffset > 0.dp) 3.5.dp else 2.dp
    var dragAccumY by remember { mutableFloatStateOf(0f) }

    val isOnlineStream = remember(track.id, track.uriString) {
        track.id.startsWith("yt_") ||
            track.id.startsWith("audius_") ||
            track.id.startsWith("stream_") ||
            track.uriString.startsWith("http://") ||
            track.uriString.startsWith("https://")
    }

    val livePulse = rememberInfiniteTransition(label = "miniStreamPulse")
    val liveDotAlpha by livePulse.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(720, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "miniDotAlpha"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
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
                            if (dragAccumY < -42f) onExpand()
                            dragAccumY = 0f
                        }
                    )
                }
                .clickable(onClick = onExpand),
            color = tokens.palette.surface,
            shape = shape
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        GenerativeAlbumCover(track = track, size = 44.dp, cornerRadius = 11.dp)
                        if (isPlaying) {
                            NeoBrutalCartoonSticker(
                                kind = BrutalStickerKind.COMIC_SPARK,
                                size = 16.dp,
                                primaryColor = Color(0xFFCCFF00),
                                rotationDeg = 12f,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 4.dp, y = (-4).dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (isOnlineStream) {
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
                            text = if (isOnlineStream) {
                                "${if (isPlaying) "LIVE" else "PAUSED"} · ${track.artist}"
                            } else {
                                "${track.artist} · ${track.album}"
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
                                contentDescription = "Watch Native Video HD",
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
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .background(tokens.palette.surface2)
                ) {
                    val clamped = progress.coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(clamped)
                            .height(5.dp)
                            .background(
                                Brush.horizontalGradient(listOf(tokens.palette.accent, tokens.palette.cardHighlight))
                            )
                    )
                    Box(
                        modifier = Modifier
                            .offset(x = (maxWidth - 7.dp) * clamped, y = (-1).dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(tokens.palette.ink)
                    )
                }
            }
        }
    }
}

/**
 * Compact 4-bar animated Neo-Brutalist equalizer indicator for MiniPlayer and track rows.
 */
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

fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", min, sec)
}

fun Modifier.bouncyClick(onClick: () -> Unit): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val view = LocalView.current
    LaunchedEffect(pressed) {
        if (pressed) {
            view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1.0f,
        animationSpec = spring(
            dampingRatio = 0.48f,
            stiffness = Spring.StiffnessHigh
        ),
        label = "bounze_press_scale"
    )
    val shiftPx by animateFloatAsState(
        targetValue = if (pressed) 5.5f else 0f,
        animationSpec = spring(
            dampingRatio = 0.52f,
            stiffness = Spring.StiffnessHigh
        ),
        label = "bounze_press_shift"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            translationX = shiftPx
            translationY = shiftPx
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
    val progress = remember { androidx.compose.animation.core.Animatable(1f) }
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

@Composable
fun NeoBrutalSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    activeTrackColor: Color? = null
) {
    val tokens = LocalOrngTokens.current
    val trackBg = if (checked) (activeTrackColor ?: tokens.palette.accent) else tokens.palette.surface2
    val thumbOffset by animateFloatAsState(
        targetValue = if (checked) 24f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "nb_switch_thumb"
    )
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .bouncyClick { onCheckedChange(!checked) },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(56.dp)
                .height(30.dp)
                .padding(end = 2.dp, bottom = 2.dp)
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 2.dp, y = 2.dp)
                    .background(tokens.palette.ink, RoundedCornerShape(50))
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
                Box(
                    modifier = Modifier
                        .offset(x = thumbOffset.dp)
                        .size(21.dp)
                        .clip(CircleShape)
                        .background(if (checked) tokens.palette.surface else tokens.palette.cardHighlight)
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
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val frac = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val barFill = fillColor ?: tokens.palette.accent

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .pointerInput(valueRange) {
                detectTapGestures { pos ->
                    val f = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onValueChange(valueRange.start + f * span)
                }
            }
            .pointerInput(valueRange) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val f = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onValueChange(valueRange.start + f * span)
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val totalW = maxWidth
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .offset(x = 2.dp, y = 2.dp)
                .background(tokens.palette.ink, RoundedCornerShape(50))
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
        val thumbW = 18.dp
        val thumbX = (totalW - thumbW) * frac
        Box(
            modifier = Modifier
                .offset(x = thumbX)
                .width(thumbW)
                .height(24.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(tokens.palette.cardHighlight)
                .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(6.dp))
        )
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
        if (pressed) view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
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
        if (pressed) view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
    }
    val bg = if (selected) (selectedColor ?: tokens.palette.accent) else if (tokens.isIosGlass) tokens.palette.surface.copy(alpha = 0.65f) else tokens.palette.surface
    val fg = AlbumArtPastelExtractor.ensureReadableInk(
        if (selected) tokens.palette.onAccent else tokens.palette.ink,
        bg
    )
    val shape = RoundedCornerShape(if (tokens.isIosGlass) 999.dp else 14.dp)
    val shadow = if (selected && !tokens.isIosGlass) 3.dp else if (!tokens.isIosGlass) 2.dp else 0.dp
    val shift by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessHigh),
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
                    .background(tokens.palette.ink, shape)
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
                .border(if (tokens.isIosGlass) 1.dp else if (selected) 2.2.dp else 1.8.dp, pillBorderColor, shape)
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
                        fontWeight = if (selected) FontWeight.Black else FontWeight.Bold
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

@Composable
fun NeoBrutalTickerBar(
    items: List<String>,
    modifier: Modifier = Modifier,
    bgColor: Color? = null
) {
    val tokens = LocalOrngTokens.current
    val bg = bgColor ?: tokens.palette.cardHighlight
    val fg = AlbumArtPastelExtractor.ensureReadableInk(tokens.palette.ink, bg)
    val joined = items.joinToString("   ✦   ")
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
                text = joined.uppercase(Locale.US),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp
                ),
                color = fg,
                maxLines = 1,
                modifier = Modifier.basicMarquee()
            )
        }
    }
}
