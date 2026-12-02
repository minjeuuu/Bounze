package com.example.orng.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalOrngTokens
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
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
    PIXEL_HEART,
    SKATEBOARD,
    EYEBALL_POP,
    DISKETTE_35,
    MEGAPHONE,
    BOMB_SPARK,
    GHOST_BEATS,
    DIAMOND_CUT,
    UFO_SAUCER
}

enum class BrutalDividerStyle {
    ZIGZAG,
    CHECKER,
    HAZARD,
    DASHED_CUT,
    SAW_WAVE,
    DOT_PERFORATION,
    SCALLOP_WAVE,
    RAILROAD_TRACK,
    BRUTAL_BLOCKS
}

enum class RisoPatternKind {
    HALFTONE_DOTS,
    DIAGONAL_HATCH,
    SWISS_CROSS_GRID,
    OFFSET_BRICKS
}

private fun brutalInkFor(surface: Color): Color =
    if (surface.luminance() < 0.36f) Color(0xFFF8F9FC) else Color(0xFF111111)

// =========================================================================
// 1. SWISS / RISOGRAPH AMBIENT PRINT REGISTRATION CANVAS
// =========================================================================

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
    val isDark = tokens.palette.isDark
    val tickColor = tokens.palette.ink.copy(alpha = (if (isDark) 0.18f else 0.15f) * alpha)
    val accentA = tokens.palette.cardHighlight.copy(alpha = (if (isDark) 0.22f else 0.28f) * alpha)
    val accentB = tokens.palette.accent.copy(alpha = (if (isDark) 0.18f else 0.22f) * alpha)
    val accentC = tokens.palette.accent2.copy(alpha = (if (isDark) 0.18f else 0.24f) * alpha)
    val accentD = Color(0xFFFF9DE2).copy(alpha = (if (isDark) 0.16f else 0.20f) * alpha)

    val inf = rememberInfiniteTransition(label = "nb_ambient_motion")
    val slowSpin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(26_000, easing = LinearEasing), RepeatMode.Restart),
        label = "nb_ambient_spin"
    )
    val drift by inf.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(tween(3_800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "nb_ambient_drift"
    )
    val sway by inf.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(2_900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "nb_ambient_sway"
    )
    val smoothBeat by animateFloatAsState(
        targetValue = beatPulse.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "nb_ambient_beat"
    )

    val rot = if (reducedMotion) 0f else slowSpin
    val dy = if (reducedMotion) 0f else drift
    val dx = if (reducedMotion) 0f else sway
    val pulseScale = 1f + smoothBeat * 0.22f

    Canvas(modifier = modifier.fillMaxSize().clipToBounds()) {
        val margin = 14.dp.toPx()
        val arm = 10.dp.toPx()
        val sw = 1.6.dp.toPx()

        // 1. Swiss Print-Shop Corner Crop Marks (4 corners)
        drawLine(tickColor, Offset(margin, margin), Offset(margin + arm, margin), sw)
        drawLine(tickColor, Offset(margin, margin), Offset(margin, margin + arm), sw)

        drawLine(tickColor, Offset(size.width - margin, margin), Offset(size.width - margin - arm, margin), sw)
        drawLine(tickColor, Offset(size.width - margin, margin), Offset(size.width - margin, margin + arm), sw)

        drawLine(tickColor, Offset(margin, size.height - margin), Offset(margin + arm, size.height - margin), sw)
        drawLine(tickColor, Offset(margin, size.height - margin), Offset(margin, size.height - margin - arm), sw)

        drawLine(tickColor, Offset(size.width - margin, size.height - margin), Offset(size.width - margin - arm, size.height - margin), sw)
        drawLine(tickColor, Offset(size.width - margin, size.height - margin), Offset(size.width - margin, size.height - margin - arm), sw)

        // 2. Top-Left 3x4 Risograph Micro Dot Matrix
        val dotBaseX = size.width * 0.06f
        val dotBaseY = size.height * 0.12f
        val dotGap = 6.5.dp.toPx()
        for (r in 0..2) {
            for (c in 0..3) {
                val rBoost = if ((r + c) % 2 == 0) 1f + smoothBeat * 0.35f else 1f
                drawCircle(
                    color = if (r == 0 && c == 0) accentB else tickColor,
                    radius = 1.5.dp.toPx() * rBoost,
                    center = Offset(dotBaseX + c * dotGap, dotBaseY + r * dotGap)
                )
            }
        }

        // 3. Top-Right Kinetic 8-Point Comic Starburst
        val starCenter = Offset(size.width * 0.88f + dx * 0.5f, size.height * 0.15f + dy)
        val starR = 15.dp.toPx() * pulseScale
        rotate(rot, starCenter) {
            drawBrutalStar(starCenter, starR, starR * 0.42f, 8, accentA, tickColor, 1.5.dp.toPx())
        }

        // 4. Mid-Left Swiss Registration Target (Crosshair + Concentric Ring)
        val regCenter = Offset(size.width * 0.08f, size.height * 0.43f - dy)
        val regR = 9.dp.toPx() * pulseScale
        rotate(-rot * 0.65f, regCenter) {
            drawCircle(accentB, radius = regR, center = regCenter, style = Stroke(2.dp.toPx()))
            drawLine(tickColor, Offset(regCenter.x - regR * 1.45f, regCenter.y), Offset(regCenter.x + regR * 1.45f, regCenter.y), 1.8.dp.toPx())
            drawLine(tickColor, Offset(regCenter.x, regCenter.y - regR * 1.45f), Offset(regCenter.x, regCenter.y + regR * 1.45f), 1.8.dp.toPx())
            drawCircle(accentA, radius = 2.6.dp.toPx(), center = regCenter)
        }

        // 5. Mid-Right Bauhaus Quarter-Arc & Offset Square
        val bauhausCenter = Offset(size.width * 0.91f - dx * 0.4f, size.height * 0.48f + dy * 0.6f)
        val bSize = 18.dp.toPx() * pulseScale
        drawArc(
            color = accentD,
            startAngle = 90f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(bauhausCenter.x - bSize * 0.5f, bauhausCenter.y - bSize * 0.5f),
            size = Size(bSize, bSize)
        )
        drawRect(
            color = tickColor,
            topLeft = Offset(bauhausCenter.x - bSize * 0.5f, bauhausCenter.y - bSize * 0.5f),
            size = Size(bSize, bSize),
            style = Stroke(1.4.dp.toPx())
        )

        // 6. Lower-Left Concentric Vinyl Ring Stamp
        val ringCenter = Offset(size.width * 0.11f + dx * 0.4f, size.height * 0.78f + dy * 0.8f)
        drawCircle(accentC, radius = 12.dp.toPx() * pulseScale, center = ringCenter, style = Stroke(2.4.dp.toPx()))
        drawCircle(tickColor, radius = 6.5.dp.toPx() * pulseScale, center = ringCenter, style = Stroke(1.3.dp.toPx()))
        drawCircle(accentB, radius = 2.4.dp.toPx(), center = ringCenter)

        // 7. Lower-Right Stepped Neo-Brutal Triangle
        val triCenter = Offset(size.width * 0.89f, size.height * 0.75f - dy * 0.7f)
        val triR = 11.dp.toPx() * pulseScale
        rotate(rot * 0.45f, triCenter) {
            val tri = Path().apply {
                moveTo(triCenter.x, triCenter.y - triR)
                lineTo(triCenter.x + triR * 0.92f, triCenter.y + triR * 0.76f)
                lineTo(triCenter.x - triR * 0.92f, triCenter.y + triR * 0.76f)
                close()
            }
            drawPath(tri, accentB)
            drawPath(tri, tickColor, style = Stroke(1.6.dp.toPx(), join = StrokeJoin.Round))
        }

        // 8. Center-Bottom Editorial Ruler Ticks (5 tiny graphic marks)
        val rulerY = size.height - margin - 2.dp.toPx()
        val rulerCenter = size.width * 0.5f
        val rulerStep = 14.dp.toPx()
        for (i in -2..2) {
            val x = rulerCenter + i * rulerStep
            val h = if (i == 0) 7.dp.toPx() else 4.dp.toPx()
            drawLine(tickColor, Offset(x, rulerY), Offset(x, rulerY - h), 1.5.dp.toPx())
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

// =========================================================================
// 2. 24 HANDCRAFTED NEO-BRUTALIST ZINE VECTOR STICKERS
// =========================================================================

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
        val shadow = sw * 0.6f

        when (kind) {
            BrutalStickerKind.STARBURST, BrutalStickerKind.COMIC_SPARK -> {
                val points = if (kind == BrutalStickerKind.STARBURST) 8 else 4
                val outer = w * 0.43f
                val inner = w * (if (kind == BrutalStickerKind.STARBURST) 0.22f else 0.16f)
                drawBrutalStar(Offset(cx + shadow, cy + shadow), outer, inner, points, ink, ink, sw * 0.5f)
                drawBrutalStar(Offset(cx, cy), outer, inner, points, primaryColor, ink, sw)
                drawCircle(secondaryColor, w * 0.09f, Offset(cx, cy))
            }

            BrutalStickerKind.LIGHTNING -> {
                val bolt = Path().apply {
                    moveTo(w * 0.58f, h * 0.09f)
                    lineTo(w * 0.20f, h * 0.54f)
                    lineTo(w * 0.48f, h * 0.54f)
                    lineTo(w * 0.37f, h * 0.91f)
                    lineTo(w * 0.80f, h * 0.42f)
                    lineTo(w * 0.52f, h * 0.42f)
                    close()
                }
                val shBolt = Path().apply {
                    addPath(bolt, Offset(shadow, shadow))
                }
                drawPath(shBolt, ink)
                drawPath(bolt, primaryColor)
                drawPath(bolt, ink, style = stroke)
            }

            BrutalStickerKind.SMILEY_BOMB -> {
                val r = w * 0.40f
                drawCircle(ink, r, Offset(cx + shadow, cy + shadow))
                drawCircle(primaryColor, r, Offset(cx, cy))
                drawCircle(ink, r, Offset(cx, cy), style = stroke)
                drawOval(ink, Offset(cx - r * 0.38f, cy - r * 0.32f), Size(r * 0.20f, r * 0.32f))
                drawOval(ink, Offset(cx + r * 0.18f, cy - r * 0.32f), Size(r * 0.20f, r * 0.32f))
                drawCircle(secondaryColor, r * 0.13f, Offset(cx - r * 0.50f, cy + r * 0.08f))
                drawCircle(secondaryColor, r * 0.13f, Offset(cx + r * 0.50f, cy + r * 0.08f))
                drawArc(
                    ink, 18f, 144f, false,
                    Offset(cx - r * 0.44f, cy - r * 0.10f),
                    Size(r * 0.88f, r * 0.68f),
                    style = stroke
                )
            }

            BrutalStickerKind.VINYL_MINI -> {
                val r = w * 0.42f
                drawCircle(ink, r, Offset(cx + shadow * 0.6f, cy + shadow * 0.6f))
                drawCircle(Color(0xFF1D1E26), r, Offset(cx, cy))
                drawCircle(ink, r, Offset(cx, cy), style = stroke)
                drawCircle(Color.White.copy(alpha = 0.28f), r * 0.74f, Offset(cx, cy), style = Stroke(sw * 0.5f))
                drawCircle(Color.White.copy(alpha = 0.16f), r * 0.56f, Offset(cx, cy), style = Stroke(sw * 0.4f))
                drawCircle(primaryColor, r * 0.38f, Offset(cx, cy))
                drawCircle(ink, r * 0.38f, Offset(cx, cy), style = Stroke(sw * 0.55f))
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
                drawCircle(Color.White, w * 0.035f, Offset(w * 0.34f, h * 0.58f))
                drawCircle(ink, w * 0.085f, Offset(w * 0.66f, h * 0.58f))
                drawCircle(Color.White, w * 0.035f, Offset(w * 0.66f, h * 0.58f))
            }

            BrutalStickerKind.HAPPY_CLOUD -> {
                drawCircle(ink, w * 0.22f, Offset(w * 0.34f + shadow, h * 0.54f + shadow))
                drawCircle(ink, w * 0.24f, Offset(w * 0.52f + shadow, h * 0.44f + shadow))
                drawCircle(ink, w * 0.20f, Offset(w * 0.70f + shadow, h * 0.56f + shadow))
                drawCircle(primaryColor, w * 0.22f, Offset(w * 0.34f, h * 0.54f))
                drawCircle(primaryColor, w * 0.24f, Offset(w * 0.52f, h * 0.44f))
                drawCircle(primaryColor, w * 0.20f, Offset(w * 0.70f, h * 0.56f))
                drawRoundRect(primaryColor, Offset(w * 0.20f, h * 0.52f), Size(w * 0.60f, h * 0.24f), CornerRadius(w * 0.12f, w * 0.12f))
                drawCircle(ink, w * 0.052f, Offset(w * 0.41f, h * 0.54f))
                drawCircle(ink, w * 0.052f, Offset(w * 0.59f, h * 0.54f))
                drawCircle(secondaryColor, w * 0.055f, Offset(w * 0.32f, h * 0.60f))
                drawCircle(secondaryColor, w * 0.055f, Offset(w * 0.68f, h * 0.60f))
                drawArc(ink, 15f, 150f, false, Offset(w * 0.42f, h * 0.56f), Size(w * 0.16f, h * 0.12f), style = stroke)
            }

            BrutalStickerKind.BOOMBOX -> {
                drawLine(ink, Offset(w * 0.28f, h * 0.30f), Offset(w * 0.28f, h * 0.17f), sw)
                drawLine(ink, Offset(w * 0.28f, h * 0.17f), Offset(w * 0.72f, h * 0.17f), sw)
                drawLine(ink, Offset(w * 0.72f, h * 0.17f), Offset(w * 0.72f, h * 0.30f), sw)
                drawRoundRect(ink, Offset(w * 0.10f + shadow, h * 0.30f + shadow), Size(w * 0.80f, h * 0.54f), CornerRadius(w * 0.10f, w * 0.10f))
                drawRoundRect(primaryColor, Offset(w * 0.10f, h * 0.30f), Size(w * 0.80f, h * 0.54f), CornerRadius(w * 0.10f, w * 0.10f))
                drawRoundRect(ink, Offset(w * 0.10f, h * 0.30f), Size(w * 0.80f, h * 0.54f), CornerRadius(w * 0.10f, w * 0.10f), style = stroke)
                drawCircle(ink, w * 0.135f, Offset(w * 0.29f, h * 0.58f))
                drawCircle(secondaryColor, w * 0.06f, Offset(w * 0.29f, h * 0.58f))
                drawCircle(ink, w * 0.135f, Offset(w * 0.71f, h * 0.58f))
                drawCircle(secondaryColor, w * 0.06f, Offset(w * 0.71f, h * 0.58f))
                drawRoundRect(Color.White, Offset(w * 0.44f, h * 0.43f), Size(w * 0.12f, h * 0.26f), CornerRadius(3f, 3f))
                drawRoundRect(ink, Offset(w * 0.44f, h * 0.43f), Size(w * 0.12f, h * 0.26f), CornerRadius(3f, 3f), style = Stroke(sw * 0.65f))
            }

            BrutalStickerKind.RETRO_TV -> {
                drawLine(ink, Offset(w * 0.42f, h * 0.26f), Offset(w * 0.26f, h * 0.11f), sw)
                drawLine(ink, Offset(w * 0.58f, h * 0.26f), Offset(w * 0.74f, h * 0.11f), sw)
                drawCircle(secondaryColor, w * 0.05f, Offset(w * 0.26f, h * 0.11f))
                drawCircle(secondaryColor, w * 0.05f, Offset(w * 0.74f, h * 0.11f))
                drawRoundRect(ink, Offset(w * 0.12f + shadow, h * 0.26f + shadow), Size(w * 0.76f, h * 0.60f), CornerRadius(w * 0.12f, w * 0.12f))
                drawRoundRect(primaryColor, Offset(w * 0.12f, h * 0.26f), Size(w * 0.76f, h * 0.60f), CornerRadius(w * 0.12f, w * 0.12f))
                drawRoundRect(ink, Offset(w * 0.12f, h * 0.26f), Size(w * 0.76f, h * 0.60f), CornerRadius(w * 0.12f, w * 0.12f), style = stroke)
                drawRoundRect(secondaryColor, Offset(w * 0.20f, h * 0.36f), Size(w * 0.44f, h * 0.40f), CornerRadius(w * 0.08f, w * 0.08f))
                drawRoundRect(ink, Offset(w * 0.20f, h * 0.36f), Size(w * 0.44f, h * 0.40f), CornerRadius(w * 0.08f, w * 0.08f), style = Stroke(sw * 0.6f))
                drawCircle(ink, w * 0.055f, Offset(w * 0.76f, h * 0.47f))
                drawCircle(ink, w * 0.055f, Offset(w * 0.76f, h * 0.64f))
            }

            BrutalStickerKind.SYNTH_KEYS -> {
                drawRoundRect(ink, Offset(w * 0.10f + shadow, h * 0.24f + shadow), Size(w * 0.80f, h * 0.52f), CornerRadius(w * 0.08f, w * 0.08f))
                drawRoundRect(Color.White, Offset(w * 0.10f, h * 0.24f), Size(w * 0.80f, h * 0.52f), CornerRadius(w * 0.08f, w * 0.08f))
                drawRoundRect(ink, Offset(w * 0.10f, h * 0.24f), Size(w * 0.80f, h * 0.52f), CornerRadius(w * 0.08f, w * 0.08f), style = stroke)
                for (i in 1..3) {
                    val x = w * (0.10f + i * 0.20f)
                    drawLine(ink, Offset(x, h * 0.24f), Offset(x, h * 0.76f), sw * 0.75f)
                    drawRect(ink, Offset(x - w * 0.055f, h * 0.24f), Size(w * 0.11f, h * 0.31f))
                }
            }

            BrutalStickerKind.TAPE_STRIP -> {
                drawRect(ink, Offset(w * 0.10f + shadow, h * 0.32f + shadow), Size(w * 0.80f, h * 0.36f))
                drawRect(primaryColor.copy(alpha = 0.94f), Offset(w * 0.10f, h * 0.32f), Size(w * 0.80f, h * 0.36f))
                drawRect(ink, Offset(w * 0.10f, h * 0.32f), Size(w * 0.80f, h * 0.36f), style = stroke)
            }

            BrutalStickerKind.DANCING_NOTE -> {
                drawCircle(ink, w * 0.15f, Offset(w * 0.34f + shadow, h * 0.74f + shadow))
                drawCircle(primaryColor, w * 0.15f, Offset(w * 0.34f, h * 0.74f))
                drawCircle(ink, w * 0.15f, Offset(w * 0.34f, h * 0.74f), style = stroke)
                drawLine(ink, Offset(w * 0.48f, h * 0.72f), Offset(w * 0.48f, h * 0.20f), sw * 1.15f)
                drawLine(ink, Offset(w * 0.48f, h * 0.20f), Offset(w * 0.78f, h * 0.30f), sw * 1.35f, StrokeCap.Round)
            }

            BrutalStickerKind.HEADPHONES -> {
                drawArc(ink, 180f, 180f, false, Offset(w * 0.18f, h * 0.16f), Size(w * 0.64f, h * 0.64f), style = Stroke(sw * 1.25f, cap = StrokeCap.Round))
                drawRoundRect(ink, Offset(w * 0.12f + shadow, h * 0.48f + shadow), Size(w * 0.20f, h * 0.34f), CornerRadius(w * 0.08f, w * 0.08f))
                drawRoundRect(primaryColor, Offset(w * 0.12f, h * 0.48f), Size(w * 0.20f, h * 0.34f), CornerRadius(w * 0.08f, w * 0.08f))
                drawRoundRect(ink, Offset(w * 0.12f, h * 0.48f), Size(w * 0.20f, h * 0.34f), CornerRadius(w * 0.08f, w * 0.08f), style = stroke)
                drawRoundRect(ink, Offset(w * 0.68f + shadow, h * 0.48f + shadow), Size(w * 0.20f, h * 0.34f), CornerRadius(w * 0.08f, w * 0.08f))
                drawRoundRect(primaryColor, Offset(w * 0.68f, h * 0.48f), Size(w * 0.20f, h * 0.34f), CornerRadius(w * 0.08f, w * 0.08f))
                drawRoundRect(ink, Offset(w * 0.68f, h * 0.48f), Size(w * 0.20f, h * 0.34f), CornerRadius(w * 0.08f, w * 0.08f), style = stroke)
            }

            BrutalStickerKind.SPEAKER_STACK -> {
                drawRoundRect(ink, Offset(w * 0.22f + shadow, h * 0.10f + shadow), Size(w * 0.56f, h * 0.80f), CornerRadius(w * 0.08f, w * 0.08f))
                drawRoundRect(primaryColor, Offset(w * 0.22f, h * 0.10f), Size(w * 0.56f, h * 0.80f), CornerRadius(w * 0.08f, w * 0.08f))
                drawRoundRect(ink, Offset(w * 0.22f, h * 0.10f), Size(w * 0.56f, h * 0.80f), CornerRadius(w * 0.08f, w * 0.08f), style = stroke)
                drawCircle(ink, w * 0.10f, Offset(cx, h * 0.32f))
                drawCircle(Color.White, w * 0.035f, Offset(cx, h * 0.32f))
                drawCircle(ink, w * 0.17f, Offset(cx, h * 0.66f))
                drawCircle(secondaryColor, w * 0.075f, Offset(cx, h * 0.66f))
            }

            BrutalStickerKind.CROWN -> {
                val crown = Path().apply {
                    moveTo(w * 0.14f, h * 0.78f)
                    lineTo(w * 0.14f, h * 0.32f)
                    lineTo(w * 0.34f, h * 0.52f)
                    lineTo(w * 0.50f, h * 0.20f)
                    lineTo(w * 0.66f, h * 0.52f)
                    lineTo(w * 0.86f, h * 0.32f)
                    lineTo(w * 0.86f, h * 0.78f)
                    close()
                }
                val shCrown = Path().apply { addPath(crown, Offset(shadow, shadow)) }
                drawPath(shCrown, ink)
                drawPath(crown, primaryColor)
                drawPath(crown, ink, style = stroke)
                drawCircle(secondaryColor, w * 0.055f, Offset(w * 0.50f, h * 0.62f))
            }

            BrutalStickerKind.PIXEL_HEART -> {
                val cell = w * 0.105f
                val grid = listOf("01100110", "11111111", "11111111", "01111110", "00111100", "00011000")
                val sx = cx - (8 * cell) * 0.5f
                val sy = cy - (6 * cell) * 0.5f
                grid.forEachIndexed { r, row ->
                    row.forEachIndexed { col, ch ->
                        if (ch == '1') {
                            drawRect(ink, Offset(sx + col * cell + shadow * 0.6f, sy + r * cell + shadow * 0.6f), Size(cell, cell))
                        }
                    }
                }
                grid.forEachIndexed { r, row ->
                    row.forEachIndexed { col, ch ->
                        if (ch == '1') {
                            val colFill = if (r == 1 && col == 2) Color.White else primaryColor
                            drawRect(colFill, Offset(sx + col * cell, sy + r * cell), Size(cell - 0.5f, cell - 0.5f))
                        }
                    }
                }
            }

            BrutalStickerKind.SKATEBOARD -> {
                drawRoundRect(ink, Offset(w * 0.10f + shadow, h * 0.36f + shadow), Size(w * 0.80f, h * 0.24f), CornerRadius(w * 0.12f, w * 0.12f))
                drawRoundRect(primaryColor, Offset(w * 0.10f, h * 0.36f), Size(w * 0.80f, h * 0.24f), CornerRadius(w * 0.12f, w * 0.12f))
                drawRoundRect(ink, Offset(w * 0.10f, h * 0.36f), Size(w * 0.80f, h * 0.24f), CornerRadius(w * 0.12f, w * 0.12f), style = stroke)
                drawCircle(secondaryColor, w * 0.10f, Offset(w * 0.28f, h * 0.70f))
                drawCircle(ink, w * 0.10f, Offset(w * 0.28f, h * 0.70f), style = stroke)
                drawCircle(secondaryColor, w * 0.10f, Offset(w * 0.72f, h * 0.70f))
                drawCircle(ink, w * 0.10f, Offset(w * 0.72f, h * 0.70f), style = stroke)
            }

            BrutalStickerKind.EYEBALL_POP -> {
                val eye = Path().apply {
                    moveTo(w * 0.08f, cy)
                    quadraticTo(cx, h * 0.14f, w * 0.92f, cy)
                    quadraticTo(cx, h * 0.86f, w * 0.08f, cy)
                    close()
                }
                drawPath(eye, Color.White)
                drawPath(eye, ink, style = stroke)
                drawCircle(primaryColor, w * 0.20f, Offset(cx, cy))
                drawCircle(ink, w * 0.20f, Offset(cx, cy), style = Stroke(sw * 0.8f))
                drawCircle(ink, w * 0.09f, Offset(cx, cy))
                drawCircle(Color.White, w * 0.04f, Offset(cx - w * 0.06f, cy - w * 0.06f))
            }

            BrutalStickerKind.DISKETTE_35 -> {
                val r = CornerRadius(w * 0.08f, w * 0.08f)
                drawRoundRect(ink, Offset(w * 0.14f + shadow, h * 0.14f + shadow), Size(w * 0.72f, h * 0.72f), r)
                drawRoundRect(primaryColor, Offset(w * 0.14f, h * 0.14f), Size(w * 0.72f, h * 0.72f), r)
                drawRoundRect(ink, Offset(w * 0.14f, h * 0.14f), Size(w * 0.72f, h * 0.72f), r, style = stroke)
                drawRect(Color(0xFFE5E7EB), Offset(w * 0.30f, h * 0.14f), Size(w * 0.38f, h * 0.26f))
                drawRect(ink, Offset(w * 0.30f, h * 0.14f), Size(w * 0.38f, h * 0.26f), style = Stroke(sw * 0.7f))
                drawRect(secondaryColor, Offset(w * 0.24f, h * 0.52f), Size(w * 0.52f, h * 0.30f))
                drawRect(ink, Offset(w * 0.24f, h * 0.52f), Size(w * 0.52f, h * 0.30f), style = Stroke(sw * 0.7f))
            }

            BrutalStickerKind.MEGAPHONE -> {
                val horn = Path().apply {
                    moveTo(w * 0.18f, h * 0.44f)
                    lineTo(w * 0.76f, h * 0.18f)
                    lineTo(w * 0.76f, h * 0.74f)
                    lineTo(w * 0.18f, h * 0.56f)
                    close()
                }
                drawPath(horn, primaryColor)
                drawPath(horn, ink, style = stroke)
                drawLine(ink, Offset(w * 0.28f, h * 0.58f), Offset(w * 0.22f, h * 0.84f), sw * 1.4f, StrokeCap.Round)
                drawLine(secondaryColor, Offset(w * 0.84f, h * 0.34f), Offset(w * 0.94f, h * 0.26f), sw, StrokeCap.Round)
                drawLine(secondaryColor, Offset(w * 0.85f, h * 0.48f), Offset(w * 0.96f, h * 0.48f), sw, StrokeCap.Round)
                drawLine(secondaryColor, Offset(w * 0.84f, h * 0.62f), Offset(w * 0.94f, h * 0.70f), sw, StrokeCap.Round)
            }

            BrutalStickerKind.BOMB_SPARK -> {
                drawCircle(ink, w * 0.30f, Offset(cx - w * 0.04f, cy + h * 0.10f))
                drawCircle(Color.White.copy(alpha = 0.4f), w * 0.06f, Offset(cx - w * 0.14f, cy))
                drawLine(ink, Offset(cx + w * 0.10f, cy - h * 0.14f), Offset(w * 0.74f, h * 0.22f), sw)
                drawBrutalStar(Offset(w * 0.78f, h * 0.20f), w * 0.16f, w * 0.07f, 6, primaryColor, ink, sw * 0.6f)
            }

            BrutalStickerKind.GHOST_BEATS -> {
                val body = Path().apply {
                    moveTo(w * 0.20f, h * 0.82f)
                    lineTo(w * 0.20f, h * 0.44f)
                    quadraticTo(w * 0.20f, h * 0.14f, cx, h * 0.14f)
                    quadraticTo(w * 0.80f, h * 0.14f, w * 0.80f, h * 0.44f)
                    lineTo(w * 0.80f, h * 0.82f)
                    lineTo(w * 0.65f, h * 0.72f)
                    lineTo(cx, h * 0.84f)
                    lineTo(w * 0.35f, h * 0.72f)
                    close()
                }
                drawPath(body, Color.White)
                drawPath(body, ink, style = stroke)
                drawCircle(ink, w * 0.055f, Offset(w * 0.40f, h * 0.46f))
                drawCircle(ink, w * 0.055f, Offset(w * 0.60f, h * 0.46f))
                drawCircle(secondaryColor, w * 0.055f, Offset(cx, h * 0.58f))
            }

            BrutalStickerKind.DIAMOND_CUT -> {
                val gem = Path().apply {
                    moveTo(w * 0.26f, h * 0.20f)
                    lineTo(w * 0.74f, h * 0.20f)
                    lineTo(w * 0.90f, h * 0.42f)
                    lineTo(cx, h * 0.86f)
                    lineTo(w * 0.10f, h * 0.42f)
                    close()
                }
                drawPath(gem, primaryColor)
                drawPath(gem, ink, style = stroke)
                drawLine(ink, Offset(w * 0.10f, h * 0.42f), Offset(w * 0.90f, h * 0.42f), sw * 0.75f)
                drawLine(ink, Offset(w * 0.34f, h * 0.42f), Offset(cx, h * 0.86f), sw * 0.7f)
                drawLine(ink, Offset(w * 0.66f, h * 0.42f), Offset(cx, h * 0.86f), sw * 0.7f)
            }

            BrutalStickerKind.UFO_SAUCER -> {
                drawArc(secondaryColor, 180f, 180f, true, Offset(w * 0.26f, h * 0.20f), Size(w * 0.48f, h * 0.40f))
                drawArc(ink, 180f, 180f, false, Offset(w * 0.26f, h * 0.20f), Size(w * 0.48f, h * 0.40f), style = stroke)
                drawOval(primaryColor, Offset(w * 0.10f, h * 0.40f), Size(w * 0.80f, h * 0.26f))
                drawOval(ink, Offset(w * 0.10f, h * 0.40f), Size(w * 0.80f, h * 0.26f), style = stroke)
                drawCircle(ink, w * 0.045f, Offset(w * 0.30f, h * 0.53f))
                drawCircle(ink, w * 0.045f, Offset(cx, h * 0.53f))
                drawCircle(ink, w * 0.045f, Offset(w * 0.70f, h * 0.53f))
            }
        }
    }
}

// =========================================================================
// 3. SQUASH-AND-STRETCH BOUNCING BOOMBOX
// =========================================================================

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
        animationSpec = infiniteRepeatable(tween(380, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "boombox_hop"
    )
    val clampedBeat = beatPulse.coerceIn(0f, 1f)
    val squashX by animateFloatAsState(
        targetValue = if (isPlaying) 1f + clampedBeat * 0.09f - bounce * 0.03f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "boombox_sx"
    )
    val stretchY by animateFloatAsState(
        targetValue = if (isPlaying) 1f - clampedBeat * 0.06f + bounce * 0.07f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "boombox_sy"
    )
    val hopY = if (isPlaying) (-3.5f * bounce - clampedBeat * 3f) else 0f

    Box(
        modifier = modifier.size(size).padding(3.dp),
        contentAlignment = Alignment.Center
    ) {
        NeoBrutalCartoonSticker(
            kind = BrutalStickerKind.BOOMBOX,
            size = (size - 6.dp).coerceAtLeast(20.dp),
            primaryColor = bodyColor,
            secondaryColor = speakerColor,
            modifier = Modifier.graphicsLayer {
                scaleX = squashX
                scaleY = stretchY
                translationY = hopY
            }
        )
    }
}

// =========================================================================
// 4. COMIC SPEECH BUBBLE, GEOMETRIC WAVE & 24-PARTICLE CONFETTI BURST
// =========================================================================

@Composable
fun NeoBrutalComicSpeechBubble(
    text: String,
    bgColor: Color = Color(0xFFFFFBF0),
    textColor: Color = Color(0xFF111111),
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val shape = RoundedCornerShape(10.dp)
    val safeInk = if (textColor == Color(0xFF111111) && bgColor.luminance() < 0.32f) Color.White else textColor
    val outline = Color(0xFF111111)

    Column(modifier = modifier) {
        Box(modifier = Modifier.padding(end = 3.dp, bottom = 3.dp)) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 3.dp, y = 3.dp)
                    .clip(shape)
                    .background(outline)
            )
            Box(
                modifier = Modifier
                    .clip(shape)
                    .background(bgColor)
                    .border(2.dp, outline, shape)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = safeInk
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
            drawPath(tail, outline, style = Stroke(2.dp.toPx(), join = StrokeJoin.Round))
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
        animationSpec = infiniteRepeatable(tween(1350, easing = LinearEasing), RepeatMode.Restart),
        label = "geo_wave_phase"
    )
    val cols = listOf(Color(0xFFCCFF00), Color(0xFFFF9DE2), Color(0xFF7CD4FF), Color(0xFFFFD84D))
    val ink = tokens.palette.borderColor

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        cols.forEachIndexed { idx, col ->
            val bob = sin(phase + idx * 1.15f) * 4.2f
            val spin = sin(phase * 0.5f + idx) * 18f
            Canvas(
                modifier = Modifier
                    .size(12.dp)
                    .graphicsLayer {
                        translationY = bob
                        rotationZ = spin
                    }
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
            progress.animateTo(1f, tween(840, easing = FastOutSlowInEasing))
        }
    }
    if (triggerKey <= 0 || progress.value >= 0.99f) return

    val t = progress.value
    val palette = listOf(
        Color(0xFFCCFF00), Color(0xFFFF9DE2), Color(0xFF7CD4FF),
        Color(0xFFFFD84D), Color(0xFFC7B8FF), Color(0xFFFF6B57)
    )
    val ink = Color(0xFF111111)

    Canvas(modifier = modifier.fillMaxSize().clipToBounds()) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.44f
        val alpha = (1f - t * t).coerceIn(0f, 1f)
        val count = 24
        for (i in 0 until count) {
            val angle = (i * (360f / count) + (i % 3) * 7f) * (PI.toFloat() / 180f)
            val velocity = 34.dp.toPx() + (i % 5) * 20.dp.toPx()
            val drag = 1f - 0.35f * t
            val dist = velocity * t * drag
            val px = cx + cos(angle) * dist
            val py = cy + sin(angle) * dist + (t * t * 38.dp.toPx())
            val col = palette[i % palette.size].copy(alpha = alpha)
            val outline = ink.copy(alpha = alpha)
            val sz = (6.dp.toPx() + (i % 3) * 2.dp.toPx()) * (1f - t * 0.25f)
            rotate(t * (220f + (i % 4) * 60f) * (if (i % 2 == 0) 1f else -1f), Offset(px, py)) {
                when (i % 4) {
                    0 -> {
                        drawRect(col, Offset(px - sz * 0.5f, py - sz * 0.5f), Size(sz, sz))
                        drawRect(outline, Offset(px - sz * 0.5f, py - sz * 0.5f), Size(sz, sz), style = Stroke(1.4.dp.toPx()))
                    }
                    1 -> {
                        drawCircle(col, sz * 0.5f, Offset(px, py))
                        drawCircle(outline, sz * 0.5f, Offset(px, py), style = Stroke(1.4.dp.toPx()))
                    }
                    2 -> {
                        drawBrutalStar(Offset(px, py), sz * 0.72f, sz * 0.32f, 4, col, outline, 1.3.dp.toPx())
                    }
                    else -> {
                        // Neo-brutalist confetti ribbon bar
                        drawRect(col, Offset(px - sz * 0.8f, py - sz * 0.25f), Size(sz * 1.6f, sz * 0.5f))
                        drawRect(outline, Offset(px - sz * 0.8f, py - sz * 0.25f), Size(sz * 1.6f, sz * 0.5f), style = Stroke(1.2.dp.toPx()))
                    }
                }
            }
        }
    }
}

// =========================================================================
// 5. 9 STRICTLY-CLIPPED NEO-BRUTALIST ARCHITECTURAL DIVIDERS
// =========================================================================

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

                BrutalDividerStyle.DOT_PERFORATION -> {
                    val r = (size.height * 0.28f).coerceAtLeast(1.8.dp.toPx())
                    val step = r * 4.2f
                    val cy = size.height * 0.5f
                    var x = r * 2f
                    var idx = 0
                    while (x < size.width) {
                        drawCircle(if (idx % 3 == 0) accentColor else ink, r, Offset(x, cy))
                        if (idx % 3 == 0) drawCircle(ink, r, Offset(x, cy), style = Stroke(1.2.dp.toPx()))
                        x += step
                        idx++
                    }
                }

                BrutalDividerStyle.SCALLOP_WAVE -> {
                    val segW = 14.dp.toPx()
                    var x = 0f
                    while (x < size.width) {
                        drawArc(
                            color = ink,
                            startAngle = 180f,
                            sweepAngle = 180f,
                            useCenter = false,
                            topLeft = Offset(x, 1.dp.toPx()),
                            size = Size(segW, size.height * 1.4f),
                            style = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
                        )
                        x += segW
                    }
                }

                BrutalDividerStyle.RAILROAD_TRACK -> {
                    val topY = size.height * 0.22f
                    val botY = size.height * 0.78f
                    drawLine(ink, Offset(0f, topY), Offset(size.width, topY), 1.8.dp.toPx())
                    drawLine(ink, Offset(0f, botY), Offset(size.width, botY), 1.8.dp.toPx())
                    val tieStep = 10.dp.toPx()
                    var x = 4.dp.toPx()
                    while (x < size.width) {
                        drawLine(ink, Offset(x, topY), Offset(x, botY), 1.8.dp.toPx())
                        x += tieStep
                    }
                }

                BrutalDividerStyle.BRUTAL_BLOCKS -> {
                    val colors = listOf(accentColor, Color(0xFFFF9DE2), Color(0xFF7CD4FF), Color(0xFFFFD84D))
                    val blockW = 24.dp.toPx()
                    var x = 0f
                    var idx = 0
                    while (x < size.width) {
                        drawRect(colors[idx % colors.size], Offset(x, 0f), Size(blockW, size.height))
                        drawRect(ink, Offset(x, 0f), Size(blockW, size.height), style = Stroke(1.6.dp.toPx()))
                        x += blockW
                        idx++
                    }
                }
            }
        }
    }
}

// =========================================================================
// 6. STAMPS, TAPE LABELS, BARCODES, HALFTONES, BEAT RINGS & EQ RIBBONS
// =========================================================================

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
        val bars = 28
        val step = size.width / bars
        val seed = abs(seedText.hashCode())
        for (i in 0 until bars) {
            val weight = when ((seed + i * 11) % 4) {
                0 -> 0.74f
                1 -> 0.44f
                2 -> 0.26f
                else -> 0.58f
            }
            val barH = if (i == 0 || i == bars - 1 || i == bars / 2) size.height else size.height * 0.86f
            drawRect(barColor, Offset(i * step, 0f), Size(step * weight, barH))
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
                val radius = ((1f - dist) * min(dx, dy) * 0.36f).coerceAtLeast(1.2f)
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
    val tokens = LocalOrngTokens.current
    val animated by animateFloatAsState(
        targetValue = if (isPlaying) beatPulse.coerceIn(0f, 1f) else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "beat_ring_anim"
    )
    val inf = rememberInfiniteTransition(label = "beat_ring_spin")
    val spin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9_000, easing = LinearEasing), RepeatMode.Restart),
        label = "beat_ring_deg"
    )
    val ink = tokens.palette.borderColor

    Canvas(modifier = modifier) {
        val baseR = size.minDimension * 0.40f
        val expand = baseR * (1f + animated * 0.16f)
        drawCircle(ringColor.copy(alpha = 0.25f + animated * 0.60f), expand, center, style = Stroke(3.2.dp.toPx()))
        drawCircle(ink, baseR, center, style = Stroke(2.dp.toPx()))
        rotate(if (isPlaying) spin else 0f, center) {
            for (t in 0 until 12) {
                val a = (t * 30f) * (PI / 180f).toFloat()
                val r1 = baseR * 0.88f
                val r2 = baseR * (if (t % 3 == 0) 1.06f else 0.98f)
                drawLine(
                    color = if (t % 3 == 0) ringColor else ink.copy(alpha = 0.6f),
                    start = Offset(center.x + cos(a) * r1, center.y + sin(a) * r1),
                    end = Offset(center.x + cos(a) * r2, center.y + sin(a) * r2),
                    strokeWidth = if (t % 3 == 0) 2.4.dp.toPx() else 1.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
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
        animationSpec = infiniteRepeatable(tween(880, easing = LinearEasing), RepeatMode.Restart),
        label = "eq_ribbon_phase"
    )
    val palette = listOf(Color(0xFFCCFF00), Color(0xFF7CD4FF), Color(0xFFFF9DE2), Color(0xFFFFD84D))

    Canvas(modifier = modifier.clipToBounds()) {
        val gap = 3.dp.toPx()
        val bw = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
        for (i in 0 until barCount) {
            val level = if (isPlaying) {
                (0.22f + 0.66f * abs(sin(phase + i * 0.62f)) * (0.72f + beatPulse.coerceIn(0f, 1f) * 0.38f)).coerceIn(0.16f, 0.94f)
            } else {
                0.18f
            }
            val bh = size.height * level
            val x = i * (bw + gap)
            drawRoundRect(
                color = palette[i % palette.size],
                topLeft = Offset(x, size.height - bh),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
            // Crisp floating peak-hold cap
            if (isPlaying) {
                val capY = (size.height - bh - 3.dp.toPx()).coerceAtLeast(0f)
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(x, capY),
                    size = Size(bw, 2.dp.toPx()),
                    cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                )
            }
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
    val pillBg = if (active) activeColor else tokens.palette.surface2
    val pillInk = if (active) brutalInkFor(activeColor) else tokens.palette.ink
    val pillBorder = if (tokens.palette.isDark && !active) tokens.palette.borderColor else Color(0xFF111111)

    Row(
        modifier = modifier
            .clip(shape)
            .background(pillBg)
            .border(1.8.dp, pillBorder, shape)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (active) pillInk else tokens.palette.inkMuted)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 9.sp
            ),
            color = pillInk,
            maxLines = 1
        )
    }
}

// =========================================================================
// 7. NEW HANDCRAFTED NEO-BRUTALIST ARCHITECTURAL & MOTION PRIMITIVES
// =========================================================================

/**
 * Tactile Mechanical Squash-and-Stretch Badge:
 * Physically sinks into its hard black shadow when pressed and rebounds with bouncy spring physics.
 */
@Composable
fun NeoBrutalSquashBadge(
    label: String,
    bgColor: Color = Color(0xFFCCFF00),
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val offsetDp by animateDpAsState(
        targetValue = if (pressed) 3.dp else 0.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh),
        label = "squash_offset"
    )
    val scaleX by animateFloatAsState(
        targetValue = if (pressed) 1.04f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "squash_sx"
    )
    val scaleY by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "squash_sy"
    )
    val shape = RoundedCornerShape(10.dp)
    val ink = brutalInkFor(bgColor)

    Box(
        modifier = modifier
            .padding(end = 3.dp, bottom = 3.dp)
            .graphicsLayer {
                this.scaleX = scaleX
                this.scaleY = scaleY
            }
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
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
                .offset(x = offsetDp, y = offsetDp)
                .clip(shape)
                .background(bgColor)
                .border(2.dp, Color(0xFF111111), shape)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.6.sp
                ),
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Authentic Gig-Ticket / Zine Stub Card with side semicircular notches,
 * perforated tear-off divider, and hard Neo-Brutalist drop shadow.
 */
@Composable
fun NeoBrutalPerforatedTicketCard(
    headerText: String,
    stubCode: String,
    headerColor: Color = Color(0xFFFFD84D),
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val shape = RoundedCornerShape(16.dp)
    val headerInk = brutalInkFor(headerColor)

    Box(modifier = modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 4.dp, y = 4.dp)
                .clip(shape)
                .background(tokens.palette.ink)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(tokens.palette.surface)
                .border(2.4.dp, tokens.palette.borderColor, shape)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerColor)
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = headerText,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp
                    ),
                    color = headerInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = stubCode,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = headerInk
                )
            }

            // Perforated tear-off seam with left & right semicircular cutouts
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cy = size.height * 0.5f
                    val notchR = size.height * 0.45f
                    val dashW = 7.dp.toPx()
                    val gapW = 5.dp.toPx()
                    var x = notchR + 4.dp.toPx()
                    while (x < size.width - notchR - 4.dp.toPx()) {
                        drawLine(
                            color = tokens.palette.borderColor,
                            start = Offset(x, cy),
                            end = Offset(min(x + dashW, size.width - notchR), cy),
                            strokeWidth = 2.dp.toPx()
                        )
                        x += dashW + gapW
                    }
                    drawCircle(tokens.palette.bg, notchR, Offset(0f, cy))
                    drawCircle(tokens.palette.borderColor, notchR, Offset(0f, cy), style = Stroke(2.dp.toPx()))
                    drawCircle(tokens.palette.bg, notchR, Offset(size.width, cy))
                    drawCircle(tokens.palette.borderColor, notchR, Offset(size.width, cy), style = Stroke(2.dp.toPx()))
                }
            }

            Box(modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 14.dp)) {
                content()
            }
        }
    }
}

/**
 * Classic Swiss Print-Shop CMYK Registration Mark with Beat-Reactive Rotation.
 */
@Composable
fun NeoBrutalRegistrationMark(
    size: Dp = 28.dp,
    beatPulse: Float = 0f,
    isSpinning: Boolean = false,
    accentColor: Color = Color(0xFFCCFF00),
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val inf = rememberInfiniteTransition(label = "reg_mark_spin")
    val deg by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(7_000, easing = LinearEasing), RepeatMode.Restart),
        label = "reg_deg"
    )
    val ink = tokens.palette.borderColor
    val scale = 1f + beatPulse.coerceIn(0f, 1f) * 0.16f

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer { scaleX = scale; scaleY = scale }
    ) {
        val r = this.size.minDimension * 0.30f
        val sw = 1.8.dp.toPx()
        rotate(if (isSpinning) deg else 0f, center) {
            drawCircle(accentColor, r, center)
            drawCircle(ink, r, center, style = Stroke(sw))
            drawLine(ink, Offset(0f, center.y), Offset(this.size.width, center.y), sw)
            drawLine(ink, Offset(center.x, 0f), Offset(center.x, this.size.height), sw)
            drawCircle(ink, r * 0.35f, center)
        }
    }
}

/**
 * Rotating Scalloped Neo-Brutalist Seal Badge (for "HI-RES", "NEW", "LIVE", "24-BIT").
 */
@Composable
fun NeoBrutalRotarySealBadge(
    topLine: String,
    bottomLine: String = "",
    badgeColor: Color = Color(0xFFCCFF00),
    size: Dp = 56.dp,
    spinEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val inf = rememberInfiniteTransition(label = "rotary_seal")
    val deg by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(14_000, easing = LinearEasing), RepeatMode.Restart),
        label = "rotary_seal_deg"
    )
    val textInk = brutalInkFor(badgeColor)

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val outerR = this.size.minDimension * 0.48f
            val innerR = this.size.minDimension * 0.39f
            rotate(if (spinEnabled) deg else 0f, center) {
                drawBrutalStar(center + Offset(2.dp.toPx(), 2.dp.toPx()), outerR, innerR, 12, Color(0xFF111111), Color(0xFF111111), 1.5.dp.toPx())
                drawBrutalStar(center, outerR, innerR, 12, badgeColor, Color(0xFF111111), 2.dp.toPx())
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = topLine,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 9.sp,
                    lineHeight = 10.sp
                ),
                color = textInk,
                maxLines = 1
            )
            if (bottomLine.isNotBlank()) {
                Text(
                    text = bottomLine,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 8.sp,
                        lineHeight = 9.sp
                    ),
                    color = textInk,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Animated Kinetic Geometric Ribbon Bar (alternating Neo-Brutalist color blocks).
 */
@Composable
fun NeoBrutalKineticRibbonBar(
    isPlaying: Boolean = true,
    height: Dp = 10.dp,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val inf = rememberInfiniteTransition(label = "kinetic_ribbon")
    val shift by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1_800, easing = LinearEasing), RepeatMode.Restart),
        label = "ribbon_shift"
    )
    val colors = listOf(Color(0xFFCCFF00), Color(0xFFFF9DE2), Color(0xFF7CD4FF), Color(0xFFFFD84D), Color(0xFFC7B8FF))
    val ink = tokens.palette.borderColor

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(4.dp))
            .border(1.6.dp, ink, RoundedCornerShape(4.dp))
            .clipToBounds()
    ) {
        val segW = 28.dp.toPx()
        val offsetPx = if (isPlaying) shift * segW * colors.size else 0f
        var x = -(offsetPx % (segW * colors.size))
        var idx = 0
        while (x < size.width + segW) {
            val p = Path().apply {
                moveTo(x, size.height)
                lineTo(x + segW, size.height)
                lineTo(x + segW + size.height * 0.8f, 0f)
                lineTo(x + size.height * 0.8f, 0f)
                close()
            }
            drawPath(p, colors[idx % colors.size])
            drawPath(p, ink, style = Stroke(1.4.dp.toPx()))
            x += segW
            idx++
        }
    }
}

/**
 * 3D Isometric Extruded Geometric Cube that bobs cleanly to audio `beatPulse`.
 */
@Composable
fun NeoBrutalIsometricCube(
    size: Dp = 36.dp,
    topColor: Color = Color(0xFFCCFF00),
    leftColor: Color = Color(0xFF7CD4FF),
    rightColor: Color = Color(0xFFFF9DE2),
    beatPulse: Float = 0f,
    modifier: Modifier = Modifier
) {
    val hop by animateFloatAsState(
        targetValue = -beatPulse.coerceIn(0f, 1f) * 6f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "iso_cube_hop"
    )
    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer { translationY = hop }
    ) {
        val cx = this.size.width * 0.5f
        val cy = this.size.height * 0.5f
        val r = this.size.minDimension * 0.42f
        val dx = r * 0.866f
        val dy = r * 0.5f
        val ink = Color(0xFF111111)
        val stroke = Stroke(2.dp.toPx(), join = StrokeJoin.Round)

        val topFace = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + dx, cy - dy)
            lineTo(cx, cy)
            lineTo(cx - dx, cy - dy)
            close()
        }
        val leftFace = Path().apply {
            moveTo(cx - dx, cy - dy)
            lineTo(cx, cy)
            lineTo(cx, cy + r)
            lineTo(cx - dx, cy + dy)
            close()
        }
        val rightFace = Path().apply {
            moveTo(cx + dx, cy - dy)
            lineTo(cx, cy)
            lineTo(cx, cy + r)
            lineTo(cx + dx, cy + dy)
            close()
        }
        drawPath(topFace, topColor)
        drawPath(leftFace, leftColor)
        drawPath(rightFace, rightColor)
        drawPath(topFace, ink, style = stroke)
        drawPath(leftFace, ink, style = stroke)
        drawPath(rightFace, ink, style = stroke)
    }
}

/**
 * Bauhaus Corner Bracket & Quarter-Circle Graphic Overlay for Hero Artworks.
 */
@Composable
fun NeoBrutalBauhausCornerFrame(
    accentColor: Color = Color(0xFFCCFF00),
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalOrngTokens.current
    Box(modifier = modifier) {
        content()
        Canvas(modifier = Modifier.matchParentSize()) {
            val len = 14.dp.toPx()
            val sw = 2.6.dp.toPx()
            val ink = tokens.palette.borderColor
            // Top-Left & Bottom-Right bold graphic brackets
            drawLine(accentColor, Offset(4f, 4f), Offset(4f + len, 4f), sw, StrokeCap.Square)
            drawLine(accentColor, Offset(4f, 4f), Offset(4f, 4f + len), sw, StrokeCap.Square)
            drawLine(accentColor, Offset(size.width - 4f, size.height - 4f), Offset(size.width - 4f - len, size.height - 4f), sw, StrokeCap.Square)
            drawLine(accentColor, Offset(size.width - 4f, size.height - 4f), Offset(size.width - 4f, size.height - 4f - len), sw, StrokeCap.Square)
            // Small architectural registration dot in top-right
            drawCircle(accentColor, 3.5.dp.toPx(), Offset(size.width - 10.dp.toPx(), 10.dp.toPx()))
            drawCircle(ink, 3.5.dp.toPx(), Offset(size.width - 10.dp.toPx(), 10.dp.toPx()), style = Stroke(1.4.dp.toPx()))
        }
    }
}

/**
 * Tactile 16-Segment Stereo Audio Peak-Hold LED Strip (Green -> Lime -> Gold -> Clip Red).
 */
@Composable
fun NeoBrutalAudioPeakStrip(
    level: Float,
    peakHold: Float = level,
    isClipping: Boolean = false,
    segments: Int = 16,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val smoothLevel by animateFloatAsState(
        targetValue = level.coerceIn(0f, 1f),
        animationSpec = tween(70, easing = LinearEasing),
        label = "peak_strip_lvl"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF101218))
            .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(6.dp))
            .padding(horizontal = 4.dp, vertical = 3.dp)
    ) {
        val gap = 2.5.dp.toPx()
        val segW = ((size.width - gap * (segments - 1)) / segments).coerceAtLeast(2f)
        val litCount = (smoothLevel * segments).toInt().coerceIn(0, segments)
        val peakIdx = (peakHold.coerceIn(0f, 1f) * (segments - 1)).toInt().coerceIn(0, segments - 1)

        for (i in 0 until segments) {
            val lit = i < litCount
            val isPeak = i == peakIdx && peakHold > 0.05f
            val baseCol = when {
                i >= segments - 2 -> Color(0xFFFF4D6D)
                i >= segments - 5 -> Color(0xFFFFD84D)
                else -> Color(0xFFCCFF00)
            }
            val fill = when {
                isClipping && i == segments - 1 -> Color(0xFFFF2E55)
                lit -> baseCol
                isPeak -> Color.White
                else -> Color(0xFF252836)
            }
            drawRoundRect(
                color = fill,
                topLeft = Offset(i * (segW + gap), 0f),
                size = Size(segW, size.height),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
        }
    }
}

/**
 * Curated Playful 3-Sticker Cluster with Independent Gentle Bobbing (for Empty States & Banners).
 */
@Composable
fun NeoBrutalStickerCluster(
    leftKind: BrutalStickerKind = BrutalStickerKind.CASSETTE,
    centerKind: BrutalStickerKind = BrutalStickerKind.SMILEY_BOMB,
    rightKind: BrutalStickerKind = BrutalStickerKind.LIGHTNING,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "sticker_cluster")
    val bobA by inf.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(1_500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bob_a"
    )
    val bobB by inf.animateFloat(
        initialValue = 3f,
        targetValue = -3f,
        animationSpec = infiniteRepeatable(tween(1_850, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bob_b"
    )

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NeoBrutalCartoonSticker(
            kind = leftKind,
            size = 34.dp,
            primaryColor = Color(0xFF7CD4FF),
            secondaryColor = Color(0xFFFFD84D),
            rotationDeg = -10f,
            modifier = Modifier.graphicsLayer { translationY = bobA }
        )
        NeoBrutalCartoonSticker(
            kind = centerKind,
            size = 44.dp,
            primaryColor = Color(0xFFCCFF00),
            secondaryColor = Color(0xFFFF9DE2),
            rotationDeg = 4f,
            modifier = Modifier.graphicsLayer { translationY = bobB }
        )
        NeoBrutalCartoonSticker(
            kind = rightKind,
            size = 34.dp,
            primaryColor = Color(0xFFFF9DE2),
            secondaryColor = Color(0xFFCCFF00),
            rotationDeg = 12f,
            modifier = Modifier.graphicsLayer { translationY = bobA * 0.8f }
        )
    }
}

/**
 * Risograph Print-Texture Container with Hard Offset Shadow & Selectable Print Grain.
 */
@Composable
fun NeoBrutalRisoPatternBox(
    pattern: RisoPatternKind = RisoPatternKind.HALFTONE_DOTS,
    containerColor: Color = Color(0xFFFFF8E8),
    patternTint: Color = Color(0xFF111111).copy(alpha = 0.08f),
    cornerRadius: Dp = 16.dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalOrngTokens.current
    val shape = RoundedCornerShape(cornerRadius)
    val borderCol = if (containerColor.luminance() < 0.35f) tokens.palette.borderColor else Color(0xFF111111)

    Box(modifier = modifier.padding(end = 4.dp, bottom = 4.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 4.dp, y = 4.dp)
                .clip(shape)
                .background(tokens.palette.ink)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(containerColor)
                .border(2.2.dp, borderCol, shape)
        ) {
            Canvas(modifier = Modifier.matchParentSize().clipToBounds()) {
                when (pattern) {
                    RisoPatternKind.HALFTONE_DOTS -> {
                        val step = 12.dp.toPx()
                        var y = step * 0.5f
                        var row = 0
                        while (y < size.height) {
                            var x = if (row % 2 == 0) step * 0.5f else step
                            while (x < size.width) {
                                drawCircle(patternTint, 1.5.dp.toPx(), Offset(x, y))
                                x += step
                            }
                            y += step
                            row++
                        }
                    }

                    RisoPatternKind.DIAGONAL_HATCH -> {
                        val step = 14.dp.toPx()
                        var x = -size.height
                        while (x < size.width + size.height) {
                            drawLine(patternTint, Offset(x, size.height), Offset(x + size.height, 0f), 1.4.dp.toPx())
                            x += step
                        }
                    }

                    RisoPatternKind.SWISS_CROSS_GRID -> {
                        val step = 20.dp.toPx()
                        val arm = 3.dp.toPx()
                        var y = step * 0.5f
                        while (y < size.height) {
                            var x = step * 0.5f
                            while (x < size.width) {
                                drawLine(patternTint, Offset(x - arm, y), Offset(x + arm, y), 1.3.dp.toPx())
                                drawLine(patternTint, Offset(x, y - arm), Offset(x, y + arm), 1.3.dp.toPx())
                                x += step
                            }
                            y += step
                        }
                    }

                    RisoPatternKind.OFFSET_BRICKS -> {
                        val bw = 28.dp.toPx()
                        val bh = 14.dp.toPx()
                        var y = 0f
                        var row = 0
                        while (y < size.height) {
                            drawLine(patternTint, Offset(0f, y), Offset(size.width, y), 1.2.dp.toPx())
                            var x = if (row % 2 == 0) 0f else bw * 0.5f
                            while (x < size.width) {
                                drawLine(patternTint, Offset(x, y), Offset(x, y + bh), 1.2.dp.toPx())
                                x += bw
                            }
                            y += bh
                            row++
                        }
                    }
                }
            }
            content()
        }
    }
}
