package com.example.orng.ui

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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalOrngTokens
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class BrutalStickerKind {
    STARBURST,
    CASSETTE,
    LIGHTNING,
    HAPPY_CLOUD,
    VINYL_MINI,
    BOOMBOX,
    COMIC_SPARK,
    TAPE_STRIP,
    SMILEY_BOMB,
    RETRO_TV,
    SYNTH_KEYS,
    DANCING_NOTE,
    HEADPHONES,
    SPEAKER_STACK,
    CROWN,
    PIXEL_HEART
}

enum class BrutalDividerStyle {
    ZIGZAG,
    CHECKER,
    HAZARD,
    DASHED_CUT,
    SAW_WAVE
}

@Composable
fun NeoBrutalAmbientCanvas(
    enabled: Boolean = true,
    reducedMotion: Boolean = false,
    alpha: Float = 0.85f,
    beatPulse: Float = 0f,
    modifier: Modifier = Modifier
) {
    if (!enabled) return
    val tokens = LocalOrngTokens.current
    val tickColor = tokens.palette.ink.copy(alpha = (if (tokens.palette.isDark) 0.16f else 0.14f) * alpha)
    val accentA = tokens.palette.cardHighlight.copy(alpha = (if (tokens.palette.isDark) 0.18f else 0.25f) * alpha)
    val accentB = tokens.palette.accent.copy(alpha = (if (tokens.palette.isDark) 0.16f else 0.19f) * alpha)
    val accentC = tokens.palette.accent2.copy(alpha = (if (tokens.palette.isDark) 0.16f else 0.22f) * alpha)

    val inf = rememberInfiniteTransition(label = "nb_ambient_motion")
    val slowSpin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(24_000, easing = LinearEasing), RepeatMode.Restart),
        label = "nb_ambient_spin"
    )
    val drift by inf.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(3600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "nb_ambient_drift"
    )
    val rot = if (reducedMotion) 0f else slowSpin
    val dy = if (reducedMotion) 0f else drift
    val pulseScale = 1f + beatPulse.coerceIn(0f, 1f) * 0.18f

    Canvas(modifier = modifier.fillMaxSize().clipToBounds()) {
        val margin = 14.dp.toPx()
        val arm = 9.dp.toPx()
        val sw = 1.5.dp.toPx()

        // Architectural corner registration marks
        drawLine(tickColor, Offset(margin, margin), Offset(margin + arm, margin), sw)
        drawLine(tickColor, Offset(margin, margin), Offset(margin, margin + arm), sw)

        drawLine(tickColor, Offset(size.width - margin, margin), Offset(size.width - margin - arm, margin), sw)
        drawLine(tickColor, Offset(size.width - margin, margin), Offset(size.width - margin, margin + arm), sw)

        drawLine(tickColor, Offset(margin, size.height - margin), Offset(margin + arm, size.height - margin), sw)
        drawLine(tickColor, Offset(margin, size.height - margin), Offset(margin, size.height - margin - arm), sw)

        drawLine(tickColor, Offset(size.width - margin, size.height - margin), Offset(size.width - margin - arm, size.height - margin), sw)
        drawLine(tickColor, Offset(size.width - margin, size.height - margin), Offset(size.width - margin, size.height - margin - arm), sw)

        val starCenter = Offset(size.width * 0.88f, size.height * 0.15f + dy)
        val starR = 14.dp.toPx() * pulseScale
        rotate(rot, starCenter) {
            drawBrutalStar(starCenter, starR, starR * 0.34f, 4, accentA, tickColor, 1.6.dp.toPx())
        }

        val crossCenter = Offset(size.width * 0.08f, size.height * 0.44f - dy)
        val crossArm = 8.dp.toPx() * pulseScale
        rotate(-rot * 0.7f, crossCenter) {
            drawLine(accentB, Offset(crossCenter.x - crossArm, crossCenter.y), Offset(crossCenter.x + crossArm, crossCenter.y), 3.dp.toPx(), StrokeCap.Butt)
            drawLine(accentB, Offset(crossCenter.x, crossCenter.y - crossArm), Offset(crossCenter.x, crossCenter.y + crossArm), 3.dp.toPx(), StrokeCap.Butt)
        }

        val ringCenter = Offset(size.width * 0.11f, size.height * 0.78f + dy * 0.8f)
        drawCircle(accentC, radius = 11.dp.toPx() * pulseScale, center = ringCenter, style = Stroke(2.4.dp.toPx()))
        drawCircle(tickColor, radius = 2.5.dp.toPx(), center = ringCenter)

        val triCenter = Offset(size.width * 0.90f, size.height * 0.74f - dy * 0.7f)
        val triR = 10.dp.toPx() * pulseScale
        rotate(rot * 0.5f, triCenter) {
            val tri = Path().apply {
                moveTo(triCenter.x, triCenter.y - triR)
                lineTo(triCenter.x + triR * 0.92f, triCenter.y + triR * 0.75f)
                lineTo(triCenter.x - triR * 0.92f, triCenter.y + triR * 0.75f)
                close()
            }
            drawPath(tri, accentB)
            drawPath(tri, tickColor, style = Stroke(1.5.dp.toPx()))
        }

        val dotBaseX = size.width * 0.07f
        val dotBaseY = size.height * 0.14f
        val dotGap = 6.dp.toPx()
        for (r in 0..2) {
            for (c in 0..2) {
                drawCircle(tickColor, radius = 1.4.dp.toPx(), center = Offset(dotBaseX + c * dotGap, dotBaseY + r * dotGap))
            }
        }
    }
}

private fun DrawScope.drawBrutalStar(
    center: Offset,
    outerR: Float,
    innerR: Float,
    points: Int,
    fill: Color,
    stroke: Color,
    strokeWidth: Float
) {
    val p = Path().apply {
        for (i in 0 until points * 2) {
            val r = if (i % 2 == 0) outerR else innerR
            val a = (i * PI / points).toFloat()
            val px = center.x + cos(a) * r
            val py = center.y + sin(a) * r
            if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
    }
    drawPath(p, fill)
    drawPath(p, stroke, style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

@Composable
fun NeoBrutalCartoonSticker(
    kind: BrutalStickerKind,
    size: Dp = 28.dp,
    primaryColor: Color = Color(0xFFCCFF00),
    secondaryColor: Color = Color(0xFFFF9DE2),
    rotationDeg: Float = 0f,
    modifier: Modifier = Modifier
) {
    val ink = Color(0xFF111111)
    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer { rotationZ = rotationDeg }
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val sw = (w * 0.075f).coerceIn(1.8f, 3.8f)
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val shadow = sw * 0.55f

        when (kind) {
            BrutalStickerKind.STARBURST, BrutalStickerKind.COMIC_SPARK -> {
                val points = if (kind == BrutalStickerKind.STARBURST) 8 else 4
                val outer = w * 0.43f
                val inner = w * (if (kind == BrutalStickerKind.STARBURST) 0.22f else 0.16f)
                drawBrutalStar(Offset(cx + shadow, cy + shadow), outer, inner, points, ink, ink, sw * 0.5f)
                drawBrutalStar(Offset(cx, cy), outer, inner, points, primaryColor, ink, sw)
            }

            BrutalStickerKind.LIGHTNING -> {
                val bolt = Path().apply {
                    moveTo(w * 0.58f, h * 0.10f)
                    lineTo(w * 0.22f, h * 0.54f)
                    lineTo(w * 0.48f, h * 0.54f)
                    lineTo(w * 0.38f, h * 0.90f)
                    lineTo(w * 0.78f, h * 0.42f)
                    lineTo(w * 0.52f, h * 0.42f)
                    close()
                }
                drawPath(bolt, primaryColor)
                drawPath(bolt, ink, style = stroke)
            }

            BrutalStickerKind.SMILEY_BOMB -> {
                val r = w * 0.40f
                drawCircle(ink, r, Offset(cx + shadow, cy + shadow))
                drawCircle(primaryColor, r, Offset(cx, cy))
                drawCircle(ink, r, Offset(cx, cy), style = stroke)
                drawCircle(ink, r * 0.13f, Offset(cx - r * 0.30f, cy - r * 0.18f))
                drawCircle(ink, r * 0.13f, Offset(cx + r * 0.30f, cy - r * 0.18f))
                drawArc(
                    ink, 20f, 140f, false,
                    Offset(cx - r * 0.45f, cy - r * 0.12f),
                    Size(r * 0.90f, r * 0.68f),
                    style = stroke
                )
            }

            BrutalStickerKind.VINYL_MINI -> {
                val r = w * 0.42f
                drawCircle(ink, r, Offset(cx, cy))
                drawCircle(Color.White.copy(alpha = 0.24f), r * 0.74f, Offset(cx, cy), style = Stroke(sw * 0.5f))
                drawCircle(Color.White.copy(alpha = 0.14f), r * 0.56f, Offset(cx, cy), style = Stroke(sw * 0.4f))
                drawCircle(primaryColor, r * 0.38f, Offset(cx, cy))
                drawCircle(ink, r * 0.38f, Offset(cx, cy), style = Stroke(sw * 0.5f))
                drawCircle(Color.White, r * 0.11f, Offset(cx, cy))
            }

            BrutalStickerKind.CASSETTE -> {
                val rect = CornerRadius(w * 0.12f, w * 0.12f)
                drawRoundRect(ink, Offset(w * 0.10f + shadow, h * 0.22f + shadow), Size(w * 0.80f, h * 0.56f), rect)
                drawRoundRect(primaryColor, Offset(w * 0.10f, h * 0.22f), Size(w * 0.80f, h * 0.56f), rect)
                drawRoundRect(ink, Offset(w * 0.10f, h * 0.22f), Size(w * 0.80f, h * 0.56f), rect, style = stroke)
                drawRect(secondaryColor, Offset(w * 0.20f, h * 0.31f), Size(w * 0.60f, h * 0.22f))
                drawRect(ink, Offset(w * 0.20f, h * 0.31f), Size(w * 0.60f, h * 0.22f), style = Stroke(sw * 0.6f))
                drawCircle(ink, w * 0.085f, Offset(w * 0.34f, h * 0.58f))
                drawCircle(Color.White, w * 0.03f, Offset(w * 0.34f, h * 0.58f))
                drawCircle(ink, w * 0.085f, Offset(w * 0.66f, h * 0.58f))
                drawCircle(Color.White, w * 0.03f, Offset(w * 0.66f, h * 0.58f))
            }

            BrutalStickerKind.HAPPY_CLOUD -> {
                drawCircle(primaryColor, w * 0.22f, Offset(w * 0.34f, h * 0.54f))
                drawCircle(primaryColor, w * 0.24f, Offset(w * 0.52f, h * 0.44f))
                drawCircle(primaryColor, w * 0.20f, Offset(w * 0.70f, h * 0.56f))
                drawRoundRect(primaryColor, Offset(w * 0.20f, h * 0.52f), Size(w * 0.60f, h * 0.24f), CornerRadius(w * 0.12f, w * 0.12f))
                drawCircle(ink, w * 0.05f, Offset(w * 0.42f, h * 0.55f))
                drawCircle(ink, w * 0.05f, Offset(w * 0.58f, h * 0.55f))
                drawArc(ink, 15f, 150f, false, Offset(w * 0.42f, h * 0.56f), Size(w * 0.16f, h * 0.12f), style = stroke)
            }

            BrutalStickerKind.BOOMBOX -> {
                drawLine(ink, Offset(w * 0.28f, h * 0.30f), Offset(w * 0.28f, h * 0.18f), sw)
                drawLine(ink, Offset(w * 0.28f, h * 0.18f), Offset(w * 0.72f, h * 0.18f), sw)
                drawLine(ink, Offset(w * 0.72f, h * 0.18f), Offset(w * 0.72f, h * 0.30f), sw)
                drawRoundRect(ink, Offset(w * 0.10f + shadow, h * 0.30f + shadow), Size(w * 0.80f, h * 0.54f), CornerRadius(w * 0.10f, w * 0.10f))
                drawRoundRect(primaryColor, Offset(w * 0.10f, h * 0.30f), Size(w * 0.80f, h * 0.54f), CornerRadius(w * 0.10f, w * 0.10f))
                drawRoundRect(ink, Offset(w * 0.10f, h * 0.30f), Size(w * 0.80f, h * 0.54f), CornerRadius(w * 0.10f, w * 0.10f), style = stroke)
                drawCircle(ink, w * 0.13f, Offset(w * 0.30f, h * 0.58f))
                drawCircle(secondaryColor, w * 0.055f, Offset(w * 0.30f, h * 0.58f))
                drawCircle(ink, w * 0.13f, Offset(w * 0.70f, h * 0.58f))
                drawCircle(secondaryColor, w * 0.055f, Offset(w * 0.70f, h * 0.58f))
                drawRect(ink, Offset(w * 0.45f, h * 0.44f), Size(w * 0.10f, h * 0.24f))
            }

            BrutalStickerKind.RETRO_TV -> {
                drawLine(ink, Offset(w * 0.42f, h * 0.26f), Offset(w * 0.28f, h * 0.12f), sw)
                drawLine(ink, Offset(w * 0.58f, h * 0.26f), Offset(w * 0.72f, h * 0.12f), sw)
                drawRoundRect(ink, Offset(w * 0.12f + shadow, h * 0.26f + shadow), Size(w * 0.76f, h * 0.60f), CornerRadius(w * 0.12f, w * 0.12f))
                drawRoundRect(primaryColor, Offset(w * 0.12f, h * 0.26f), Size(w * 0.76f, h * 0.60f), CornerRadius(w * 0.12f, w * 0.12f))
                drawRoundRect(ink, Offset(w * 0.12f, h * 0.26f), Size(w * 0.76f, h * 0.60f), CornerRadius(w * 0.12f, w * 0.12f), style = stroke)
                drawRoundRect(secondaryColor, Offset(w * 0.20f, h * 0.36f), Size(w * 0.44f, h * 0.40f), CornerRadius(w * 0.08f, w * 0.08f))
                drawCircle(ink, w * 0.055f, Offset(w * 0.76f, h * 0.48f))
                drawCircle(ink, w * 0.055f, Offset(w * 0.76f, h * 0.64f))
            }

            BrutalStickerKind.SYNTH_KEYS -> {
                drawRoundRect(ink, Offset(w * 0.10f + shadow, h * 0.24f + shadow), Size(w * 0.80f, h * 0.52f), CornerRadius(w * 0.08f, w * 0.08f))
                drawRoundRect(Color.White, Offset(w * 0.10f, h * 0.24f), Size(w * 0.80f, h * 0.52f), CornerRadius(w * 0.08f, w * 0.08f))
                drawRoundRect(ink, Offset(w * 0.10f, h * 0.24f), Size(w * 0.80f, h * 0.52f), CornerRadius(w * 0.08f, w * 0.08f), style = stroke)
                for (i in 1..3) {
                    val x = w * (0.10f + i * 0.20f)
                    drawLine(ink, Offset(x, h * 0.24f), Offset(x, h * 0.76f), sw * 0.8f)
                    drawRect(ink, Offset(x - w * 0.05f, h * 0.24f), Size(w * 0.10f, h * 0.30f))
                }
            }

            BrutalStickerKind.TAPE_STRIP -> {
                drawRect(primaryColor.copy(alpha = 0.90f), Offset(w * 0.10f, h * 0.32f), Size(w * 0.80f, h * 0.36f))
                drawRect(ink, Offset(w * 0.10f, h * 0.32f), Size(w * 0.80f, h * 0.36f), style = stroke)
            }

            BrutalStickerKind.DANCING_NOTE -> {
                drawCircle(primaryColor, w * 0.15f, Offset(w * 0.34f, h * 0.74f))
                drawCircle(ink, w * 0.15f, Offset(w * 0.34f, h * 0.74f), style = stroke)
                drawLine(ink, Offset(w * 0.48f, h * 0.72f), Offset(w * 0.48f, h * 0.22f), sw * 1.1f)
                drawLine(ink, Offset(w * 0.48f, h * 0.22f), Offset(w * 0.76f, h * 0.32f), sw * 1.3f, StrokeCap.Round)
            }

            BrutalStickerKind.HEADPHONES -> {
                drawArc(ink, 180f, 180f, false, Offset(w * 0.18f, h * 0.18f), Size(w * 0.64f, h * 0.62f), style = Stroke(sw * 1.2f, cap = StrokeCap.Round))
                drawRoundRect(primaryColor, Offset(w * 0.12f, h * 0.48f), Size(w * 0.20f, h * 0.34f), CornerRadius(w * 0.08f, w * 0.08f))
                drawRoundRect(ink, Offset(w * 0.12f, h * 0.48f), Size(w * 0.20f, h * 0.34f), CornerRadius(w * 0.08f, w * 0.08f), style = stroke)
                drawRoundRect(primaryColor, Offset(w * 0.68f, h * 0.48f), Size(w * 0.20f, h * 0.34f), CornerRadius(w * 0.08f, w * 0.08f))
                drawRoundRect(ink, Offset(w * 0.68f, h * 0.48f), Size(w * 0.20f, h * 0.34f), CornerRadius(w * 0.08f, w * 0.08f), style = stroke)
            }

            BrutalStickerKind.SPEAKER_STACK -> {
                drawRoundRect(primaryColor, Offset(w * 0.22f, h * 0.10f), Size(w * 0.56f, h * 0.80f), CornerRadius(w * 0.08f, w * 0.08f))
                drawRoundRect(ink, Offset(w * 0.22f, h * 0.10f), Size(w * 0.56f, h * 0.80f), CornerRadius(w * 0.08f, w * 0.08f), style = stroke)
                drawCircle(ink, w * 0.10f, Offset(cx, h * 0.32f))
                drawCircle(ink, w * 0.17f, Offset(cx, h * 0.66f))
                drawCircle(secondaryColor, w * 0.07f, Offset(cx, h * 0.66f))
            }

            BrutalStickerKind.CROWN -> {
                val crown = Path().apply {
                    moveTo(w * 0.14f, h * 0.76f)
                    lineTo(w * 0.14f, h * 0.32f)
                    lineTo(w * 0.34f, h * 0.52f)
                    lineTo(w * 0.50f, h * 0.22f)
                    lineTo(w * 0.66f, h * 0.52f)
                    lineTo(w * 0.86f, h * 0.32f)
                    lineTo(w * 0.86f, h * 0.76f)
                    close()
                }
                drawPath(crown, primaryColor)
                drawPath(crown, ink, style = stroke)
            }

            BrutalStickerKind.PIXEL_HEART -> {
                val cell = w * 0.11f
                val grid = listOf("01100110", "11111111", "11111111", "01111110", "00111100", "00011000")
                val sx = cx - (8 * cell) * 0.5f
                val sy = cy - (6 * cell) * 0.5f
                grid.forEachIndexed { r, row ->
                    row.forEachIndexed { col, ch ->
                        if (ch == '1') {
                            drawRect(primaryColor, Offset(sx + col * cell, sy + r * cell), Size(cell, cell))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NeoBrutalBouncingBoombox(
    isPlaying: Boolean,
    beatPulse: Float = 0.4f,
    size: Dp = 40.dp,
    bodyColor: Color = Color(0xFF7CD4FF),
    speakerColor: Color = Color(0xFFCCFF00),
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "boombox_bounce")
    val bounce by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "boombox_hop"
    )
    val scale by animateFloatAsState(
        targetValue = if (isPlaying) 1f + (beatPulse.coerceIn(0f, 1f) * 0.05f) + (bounce * 0.03f) else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "boombox_scale"
    )
    val hopY = if (isPlaying) -2f * bounce else 0f

    Box(
        modifier = modifier.size(size).padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        NeoBrutalCartoonSticker(
            kind = BrutalStickerKind.BOOMBOX,
            size = (size - 8.dp).coerceAtLeast(20.dp),
            primaryColor = bodyColor,
            secondaryColor = speakerColor,
            modifier = Modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationY = hopY
            }
        )
    }
}

@Composable
fun NeoBrutalComicSpeechBubble(
    text: String,
    bgColor: Color = Color(0xFFFFFBF0),
    textColor: Color = Color(0xFF111111),
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val shape = RoundedCornerShape(10.dp)
    Column(modifier = modifier) {
        Box(modifier = Modifier.padding(end = 3.dp, bottom = 3.dp)) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 3.dp, y = 3.dp)
                    .clip(shape)
                    .background(Color(0xFF111111))
            )
            Box(
                modifier = Modifier
                    .clip(shape)
                    .background(bgColor)
                    .border(2.dp, Color(0xFF111111), shape)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = textColor
                )
            }
        }
        Canvas(
            modifier = Modifier
                .padding(start = 12.dp)
                .offset(y = (-4).dp)
                .size(width = 12.dp, height = 8.dp)
        ) {
            val tail = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width * 0.25f, size.height)
                close()
            }
            drawPath(tail, bgColor)
            drawPath(tail, Color(0xFF111111), style = Stroke(2.dp.toPx(), join = StrokeJoin.Round))
        }
    }
}

@Composable
fun NeoBrutalGeometricWaveRow(
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val inf = rememberInfiniteTransition(label = "geo_wave")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "geo_wave_phase"
    )
    val cols = listOf(Color(0xFFCCFF00), Color(0xFFFF9DE2), Color(0xFF7CD4FF), Color(0xFFFFD84D))
    val ink = tokens.palette.ink

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        cols.forEachIndexed { idx, col ->
            val bob = sin(phase + idx * 1.1f) * 3.5f
            Canvas(
                modifier = Modifier
                    .size(11.dp)
                    .graphicsLayer { translationY = bob }
            ) {
                val sw = 1.6.dp.toPx()
                when (idx % 4) {
                    0 -> {
                        drawCircle(col)
                        drawCircle(ink, style = Stroke(sw))
                    }
                    1 -> {
                        drawRect(col)
                        drawRect(ink, style = Stroke(sw))
                    }
                    2 -> {
                        val tri = Path().apply {
                            moveTo(size.width * 0.5f, 0f)
                            lineTo(size.width, size.height)
                            lineTo(0f, size.height)
                            close()
                        }
                        drawPath(tri, col)
                        drawPath(tri, ink, style = Stroke(sw))
                    }
                    else -> {
                        val dia = Path().apply {
                            moveTo(size.width * 0.5f, 0f)
                            lineTo(size.width, size.height * 0.5f)
                            lineTo(size.width * 0.5f, size.height)
                            lineTo(0f, size.height * 0.5f)
                            close()
                        }
                        drawPath(dia, col)
                        drawPath(dia, ink, style = Stroke(sw))
                    }
                }
            }
        }
    }
}

@Composable
fun NeoBrutalConfettiBurst(
    triggerKey: Int,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(1f) }
    LaunchedEffect(triggerKey) {
        if (triggerKey > 0) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(720, easing = FastOutSlowInEasing))
        }
    }
    if (triggerKey <= 0 || progress.value >= 0.99f) return

    val t = progress.value
    val palette = listOf(Color(0xFFCCFF00), Color(0xFFFF9DE2), Color(0xFF7CD4FF), Color(0xFFFFD84D), Color(0xFFC7B8FF))
    val ink = Color(0xFF111111)

    Canvas(modifier = modifier.fillMaxSize().clipToBounds()) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.45f
        val alpha = (1f - t).coerceIn(0f, 1f)
        for (i in 0 until 14) {
            val angle = (i * (360f / 14f)) * (PI.toFloat() / 180f)
            val dist = (28.dp.toPx() + (i % 4) * 22.dp.toPx()) * t
            val px = cx + cos(angle) * dist
            val py = cy + sin(angle) * dist + (t * t * 24.dp.toPx())
            val col = palette[i % palette.size].copy(alpha = alpha)
            val outline = ink.copy(alpha = alpha)
            val sz = 7.dp.toPx()
            rotate(t * 240f * (if (i % 2 == 0) 1f else -1f), Offset(px, py)) {
                when (i % 3) {
                    0 -> {
                        drawRect(col, Offset(px - sz * 0.5f, py - sz * 0.5f), Size(sz, sz))
                        drawRect(outline, Offset(px - sz * 0.5f, py - sz * 0.5f), Size(sz, sz), style = Stroke(1.4.dp.toPx()))
                    }
                    1 -> {
                        drawCircle(col, sz * 0.5f, Offset(px, py))
                        drawCircle(outline, sz * 0.5f, Offset(px, py), style = Stroke(1.4.dp.toPx()))
                    }
                    else -> {
                        val tri = Path().apply {
                            moveTo(px, py - sz * 0.6f)
                            lineTo(px + sz * 0.6f, py + sz * 0.5f)
                            lineTo(px - sz * 0.6f, py + sz * 0.5f)
                            close()
                        }
                        drawPath(tri, col)
                        drawPath(tri, outline, style = Stroke(1.4.dp.toPx()))
                    }
                }
            }
        }
    }
}

/**
 * Razor-clean Neo-Brutalist divider strip:
 * Uses both Modifier.clipToBounds() and Canvas clipRect() so diagonal HAZARD stripes,
 * ZIGZAG peaks, and CHECKER tiles never bleed a single pixel outside the actual line.
 */
@Composable
fun NeoBrutalDividerStrip(
    style: BrutalDividerStyle = BrutalDividerStyle.ZIGZAG,
    accentColor: Color = Color(0xFFCCFF00),
    height: Dp = 8.dp,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val ink = tokens.palette.borderColor

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height.coerceAtLeast(6.dp))
            .clipToBounds()
    ) {
        clipRect(0f, 0f, size.width, size.height) {
            when (style) {
                BrutalDividerStyle.ZIGZAG -> {
                    val toothW = 12.dp.toPx()
                    val p = Path().apply {
                        moveTo(0f, size.height - 1.dp.toPx())
                        var x = 0f
                        var up = true
                        while (x < size.width + toothW) {
                            x += toothW * 0.5f
                            lineTo(x, if (up) 1.dp.toPx() else size.height - 1.dp.toPx())
                            up = !up
                        }
                    }
                    drawPath(p, ink, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }

                BrutalDividerStyle.CHECKER -> {
                    val cell = size.height * 0.5f
                    var x = 0f
                    var colIdx = 0
                    while (x < size.width) {
                        drawRect(if (colIdx % 2 == 0) ink else accentColor, Offset(x, 0f), Size(cell, cell))
                        drawRect(if (colIdx % 2 == 0) accentColor else ink, Offset(x, cell), Size(cell, cell))
                        x += cell
                        colIdx++
                    }
                }

                BrutalDividerStyle.HAZARD -> {
                    drawRect(accentColor, Offset.Zero, size)
                    val stripeW = 10.dp.toPx()
                    var x = -size.height
                    while (x < size.width + size.height) {
                        val p = Path().apply {
                            moveTo(x, size.height)
                            lineTo(x + stripeW, size.height)
                            lineTo(x + stripeW + size.height, 0f)
                            lineTo(x + size.height, 0f)
                            close()
                        }
                        drawPath(p, ink)
                        x += stripeW * 2f
                    }
                    drawRect(ink, Offset.Zero, size, style = Stroke(1.6.dp.toPx()))
                }

                BrutalDividerStyle.DASHED_CUT -> {
                    val dashW = 10.dp.toPx()
                    val gapW = 6.dp.toPx()
                    val cy = size.height * 0.5f
                    var x = 0f
                    while (x < size.width) {
                        drawLine(ink, Offset(x, cy), Offset((x + dashW).coerceAtMost(size.width), cy), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Butt)
                        x += dashW + gapW
                    }
                }

                BrutalDividerStyle.SAW_WAVE -> {
                    val toothW = 14.dp.toPx()
                    val p = Path().apply {
                        moveTo(0f, size.height - 1.dp.toPx())
                        var x = 0f
                        while (x < size.width + toothW) {
                            lineTo(x + toothW, 1.dp.toPx())
                            lineTo(x + toothW, size.height - 1.dp.toPx())
                            x += toothW
                        }
                    }
                    drawPath(p, ink, style = Stroke(width = 1.8.dp.toPx(), join = StrokeJoin.Miter))
                }
            }
        }
    }
}

@Composable
fun NeoBrutalCornerStamp(
    text: String,
    bgColor: Color = Color(0xFFFFD84D),
    textColor: Color = Color(0xFF111111),
    rotationDeg: Float = -4f,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val shape = RoundedCornerShape(7.dp)
    Box(
        modifier = modifier
            .graphicsLayer { rotationZ = rotationDeg }
            .padding(end = 2.5.dp, bottom = 2.5.dp)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 2.5.dp, y = 2.5.dp)
                .clip(shape)
                .background(Color(0xFF111111))
        )
        Box(
            modifier = Modifier
                .clip(shape)
                .background(bgColor)
                .border(1.8.dp, Color(0xFF111111), shape)
                .padding(horizontal = 7.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 9.sp,
                    letterSpacing = 0.6.sp
                ),
                color = textColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun NeoBrutalTapeLabel(
    text: String,
    tapeColor: Color = Color(0xFFCCFF00),
    textColor: Color = Color(0xFF111111),
    rotationDeg: Float = -2.5f,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    Box(
        modifier = modifier
            .graphicsLayer { rotationZ = rotationDeg }
            .background(tapeColor.copy(alpha = 0.94f))
            .border(1.6.dp, Color(0xFF111111))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.9.sp
            ),
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
fun NeoBrutalBarcodeTag(
    seedText: String,
    barColor: Color = Color(0xFF111111),
    bgColor: Color = Color(0xFFFFFBF0),
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .border(1.6.dp, barColor, RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .clipToBounds()
    ) {
        val bars = 26
        val step = size.width / bars
        val seed = abs(seedText.hashCode())
        for (i in 0 until bars) {
            val weight = when ((seed + i * 11) % 4) {
                0 -> 0.72f
                1 -> 0.44f
                2 -> 0.28f
                else -> 0.56f
            }
            drawRect(barColor, Offset(i * step, 0f), Size(step * weight, size.height))
        }
    }
}

@Composable
fun NeoBrutalHalftoneCorner(
    dotColor: Color = Color(0xFF111111).copy(alpha = 0.18f),
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.clipToBounds()) {
        val cols = 6
        val rows = 6
        val dx = size.width / cols
        val dy = size.height / rows
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val dist = (r + c).toFloat() / (rows + cols - 2).coerceAtLeast(1)
                val radius = ((1f - dist) * minOf(dx, dy) * 0.36f).coerceAtLeast(1.2f)
                drawCircle(dotColor, radius, Offset(c * dx + dx * 0.5f, r * dy + dy * 0.5f))
            }
        }
    }
}

@Composable
fun NeoBrutalBeatPulseRing(
    beatPulse: Float,
    isPlaying: Boolean,
    ringColor: Color = Color(0xFFCCFF00),
    modifier: Modifier = Modifier
) {
    val animated by animateFloatAsState(
        targetValue = if (isPlaying) beatPulse.coerceIn(0f, 1f) else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "beat_ring_anim"
    )
    Canvas(modifier = modifier) {
        val baseR = size.minDimension * 0.42f
        val expand = baseR * (1f + animated * 0.14f)
        drawCircle(ringColor.copy(alpha = 0.25f + animated * 0.55f), expand, center, style = Stroke(3.dp.toPx()))
        drawCircle(Color(0xFF111111), baseR, center, style = Stroke(2.dp.toPx()))
    }
}

@Composable
fun NeoBrutalEqualizerRibbon(
    isPlaying: Boolean,
    beatPulse: Float = 0.4f,
    barCount: Int = 12,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "eq_ribbon")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(950, easing = LinearEasing), RepeatMode.Restart),
        label = "eq_ribbon_phase"
    )
    val palette = listOf(Color(0xFFCCFF00), Color(0xFF7CD4FF), Color(0xFFFF9DE2), Color(0xFFFFD84D))

    Canvas(modifier = modifier.clipToBounds()) {
        val gap = 3.dp.toPx()
        val bw = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
        for (i in 0 until barCount) {
            val level = if (isPlaying) {
                (0.24f + 0.66f * abs(sin(phase + i * 0.6f)) * (0.75f + beatPulse.coerceIn(0f, 1f) * 0.35f)).coerceIn(0.16f, 0.96f)
            } else {
                0.20f
            }
            val bh = size.height * level
            val x = i * (bw + gap)
            drawRoundRect(
                color = palette[i % palette.size],
                topLeft = Offset(x, size.height - bh),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
        }
    }
}

@Composable
fun NeoBrutalStatusPill(
    label: String,
    active: Boolean,
    activeColor: Color = Color(0xFFCCFF00),
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val shape = RoundedCornerShape(99.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(if (active) activeColor else tokens.palette.surface2)
            .border(1.8.dp, Color(0xFF111111), shape)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (active) Color(0xFF111111) else tokens.palette.inkMuted)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 9.sp
            ),
            color = if (active) Color(0xFF111111) else tokens.palette.ink,
            maxLines = 1
        )
    }
}
