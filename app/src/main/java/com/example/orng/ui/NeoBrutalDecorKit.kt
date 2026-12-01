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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalOrngTokens
import kotlin.math.PI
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
    DANCING_NOTE
}

enum class BrutalDividerStyle {
    ZIGZAG,
    CHECKER,
    HAZARD
}

/**
 * Playful Neo-Brutalist ambient canvas:
 * Crisp corner registration marks + slowly orbiting/pulsing geometric shapes
 * (4-point starburst, bold cross, hollow ring, architectural triangle) that react to beatPulse.
 */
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
    val accentA = tokens.palette.cardHighlight.copy(alpha = (if (tokens.palette.isDark) 0.18f else 0.24f) * alpha)
    val accentB = tokens.palette.accent.copy(alpha = (if (tokens.palette.isDark) 0.16f else 0.18f) * alpha)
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

    Canvas(modifier = modifier.fillMaxSize()) {
        val margin = 14.dp.toPx()
        val arm = 9.dp.toPx()
        val sw = 1.5.dp.toPx()

        // 4 corner registration ticks
        drawLine(tickColor, Offset(margin, margin), Offset(margin + arm, margin), sw)
        drawLine(tickColor, Offset(margin, margin), Offset(margin, margin + arm), sw)

        drawLine(tickColor, Offset(size.width - margin, margin), Offset(size.width - margin - arm, margin), sw)
        drawLine(tickColor, Offset(size.width - margin, margin), Offset(size.width - margin, margin + arm), sw)

        drawLine(tickColor, Offset(margin, size.height - margin), Offset(margin + arm, size.height - margin), sw)
        drawLine(tickColor, Offset(margin, size.height - margin), Offset(margin, size.height - margin - arm), sw)

        drawLine(tickColor, Offset(size.width - margin, size.height - margin), Offset(size.width - margin - arm, size.height - margin), sw)
        drawLine(tickColor, Offset(size.width - margin, size.height - margin), Offset(size.width - margin, size.height - margin - arm), sw)

        // Top-right orbiting 4-point starburst
        val starCenter = Offset(size.width * 0.88f, size.height * 0.16f + dy)
        val starR = 13.dp.toPx() * pulseScale
        rotate(rot, starCenter) {
            val star = Path().apply {
                for (i in 0 until 8) {
                    val r = if (i % 2 == 0) starR else starR * 0.34f
                    val a = i * (PI.toFloat() / 4f)
                    val pt = Offset(starCenter.x + cos(a) * r, starCenter.y + sin(a) * r)
                    if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                }
                close()
            }
            drawPath(star, accentA)
            drawPath(star, tickColor, style = Stroke(1.6.dp.toPx()))
        }

        // Left-mid bold Neo-Brutal cross
        val crossCenter = Offset(size.width * 0.08f, size.height * 0.44f - dy)
        val crossArm = 8.dp.toPx() * pulseScale
        rotate(-rot * 0.7f, crossCenter) {
            drawLine(accentB, Offset(crossCenter.x - crossArm, crossCenter.y), Offset(crossCenter.x + crossArm, crossCenter.y), 3.dp.toPx(), StrokeCap.Butt)
            drawLine(accentB, Offset(crossCenter.x, crossCenter.y - crossArm), Offset(crossCenter.x, crossCenter.y + crossArm), 3.dp.toPx(), StrokeCap.Butt)
        }

        // Bottom-left hollow geometric ring
        val ringCenter = Offset(size.width * 0.12f, size.height * 0.78f + dy * 0.8f)
        drawCircle(accentC, radius = 11.dp.toPx() * pulseScale, center = ringCenter, style = Stroke(2.4.dp.toPx()))

        // Bottom-right rotated triangle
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
    }
}

/**
 * Full 12-variant Neo-Brutalist Vector Cartoon & Geometric Sticker Set.
 * Crisp ink borders (#111111) and bold flat fills — zero AI clipart.
 */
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

        when (kind) {
            BrutalStickerKind.STARBURST, BrutalStickerKind.COMIC_SPARK -> {
                val points = if (kind == BrutalStickerKind.STARBURST) 8 else 4
                val outer = w * 0.46f
                val inner = w * (if (kind == BrutalStickerKind.STARBURST) 0.24f else 0.18f)
                val p = Path().apply {
                    for (i in 0 until points * 2) {
                        val r = if (i % 2 == 0) outer else inner
                        val a = (i * PI / points).toFloat()
                        val px = cx + cos(a) * r
                        val py = cy + sin(a) * r
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                drawPath(p, primaryColor)
                drawPath(p, ink, style = stroke)
            }

            BrutalStickerKind.LIGHTNING -> {
                val bolt = Path().apply {
                    moveTo(w * 0.58f, h * 0.08f)
                    lineTo(w * 0.20f, h * 0.54f)
                    lineTo(w * 0.48f, h * 0.54f)
                    lineTo(w * 0.38f, h * 0.92f)
                    lineTo(w * 0.80f, h * 0.42f)
                    lineTo(w * 0.52f, h * 0.42f)
                    close()
                }
                drawPath(bolt, primaryColor)
                drawPath(bolt, ink, style = stroke)
            }

            BrutalStickerKind.SMILEY_BOMB -> {
                val r = w * 0.43f
                drawCircle(ink, r, Offset(cx + sw * 0.6f, cy + sw * 0.6f))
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
                val r = w * 0.45f
                drawCircle(ink, r, Offset(cx, cy))
                drawCircle(Color.White.copy(alpha = 0.22f), r * 0.72f, Offset(cx, cy), style = Stroke(sw * 0.5f))
                drawCircle(primaryColor, r * 0.38f, Offset(cx, cy))
                drawCircle(Color.White, r * 0.11f, Offset(cx, cy))
            }

            BrutalStickerKind.CASSETTE -> {
                val rect = CornerRadius(w * 0.12f, w * 0.12f)
                drawRoundRect(primaryColor, Offset(w * 0.08f, h * 0.20f), Size(w * 0.84f, h * 0.60f), rect)
                drawRoundRect(ink, Offset(w * 0.08f, h * 0.20f), Size(w * 0.84f, h * 0.60f), rect, style = stroke)
                drawRect(secondaryColor, Offset(w * 0.18f, h * 0.30f), Size(w * 0.64f, h * 0.24f))
                drawCircle(ink, w * 0.09f, Offset(w * 0.34f, h * 0.56f))
                drawCircle(ink, w * 0.09f, Offset(w * 0.66f, h * 0.56f))
            }

            BrutalStickerKind.HAPPY_CLOUD -> {
                drawCircle(primaryColor, w * 0.24f, Offset(w * 0.34f, h * 0.54f))
                drawCircle(primaryColor, w * 0.26f, Offset(w * 0.52f, h * 0.44f))
                drawCircle(primaryColor, w * 0.22f, Offset(w * 0.70f, h * 0.56f))
                drawRoundRect(primaryColor, Offset(w * 0.20f, h * 0.52f), Size(w * 0.62f, h * 0.26f), CornerRadius(w * 0.12f, w * 0.12f))
                drawCircle(ink, w * 0.05f, Offset(w * 0.42f, h * 0.55f))
                drawCircle(ink, w * 0.05f, Offset(w * 0.58f, h * 0.55f))
                drawArc(ink, 15f, 150f, false, Offset(w * 0.42f, h * 0.56f), Size(w * 0.16f, h * 0.12f), style = stroke)
            }

            BrutalStickerKind.BOOMBOX -> {
                drawLine(ink, Offset(w * 0.28f, h * 0.28f), Offset(w * 0.28f, h * 0.16f), sw)
                drawLine(ink, Offset(w * 0.28f, h * 0.16f), Offset(w * 0.72f, h * 0.16f), sw)
                drawLine(ink, Offset(w * 0.72f, h * 0.16f), Offset(w * 0.72f, h * 0.28f), sw)
                drawRoundRect(primaryColor, Offset(w * 0.08f, h * 0.28f), Size(w * 0.84f, h * 0.56f), CornerRadius(w * 0.10f, w * 0.10f))
                drawRoundRect(ink, Offset(w * 0.08f, h * 0.28f), Size(w * 0.84f, h * 0.56f), CornerRadius(w * 0.10f, w * 0.10f), style = stroke)
                drawCircle(ink, w * 0.14f, Offset(w * 0.28f, h * 0.58f))
                drawCircle(secondaryColor, w * 0.06f, Offset(w * 0.28f, h * 0.58f))
                drawCircle(ink, w * 0.14f, Offset(w * 0.72f, h * 0.58f))
                drawCircle(secondaryColor, w * 0.06f, Offset(w * 0.72f, h * 0.58f))
            }

            BrutalStickerKind.RETRO_TV -> {
                drawLine(ink, Offset(w * 0.42f, h * 0.26f), Offset(w * 0.28f, h * 0.10f), sw)
                drawLine(ink, Offset(w * 0.58f, h * 0.26f), Offset(w * 0.72f, h * 0.10f), sw)
                drawRoundRect(primaryColor, Offset(w * 0.10f, h * 0.26f), Size(w * 0.80f, h * 0.62f), CornerRadius(w * 0.12f, w * 0.12f))
                drawRoundRect(ink, Offset(w * 0.10f, h * 0.26f), Size(w * 0.80f, h * 0.62f), CornerRadius(w * 0.12f, w * 0.12f), style = stroke)
                drawRoundRect(secondaryColor, Offset(w * 0.18f, h * 0.36f), Size(w * 0.48f, h * 0.42f), CornerRadius(w * 0.08f, w * 0.08f))
                drawCircle(ink, w * 0.06f, Offset(w * 0.78f, h * 0.48f))
                drawCircle(ink, w * 0.06f, Offset(w * 0.78f, h * 0.66f))
            }

            BrutalStickerKind.SYNTH_KEYS -> {
                drawRoundRect(Color.White, Offset(w * 0.08f, h * 0.24f), Size(w * 0.84f, h * 0.52f), CornerRadius(w * 0.08f, w * 0.08f))
                drawRoundRect(ink, Offset(w * 0.08f, h * 0.24f), Size(w * 0.84f, h * 0.52f), CornerRadius(w * 0.08f, w * 0.08f), style = stroke)
                for (i in 1..3) {
                    val x = w * (0.08f + i * 0.21f)
                    drawLine(ink, Offset(x, h * 0.24f), Offset(x, h * 0.76f), sw * 0.8f)
                    drawRect(ink, Offset(x - w * 0.055f, h * 0.24f), Size(w * 0.11f, h * 0.30f))
                }
            }

            BrutalStickerKind.TAPE_STRIP -> {
                drawRect(primaryColor.copy(alpha = 0.90f), Offset(w * 0.08f, h * 0.32f), Size(w * 0.84f, h * 0.36f))
                drawRect(ink, Offset(w * 0.08f, h * 0.32f), Size(w * 0.84f, h * 0.36f), style = stroke)
            }

            BrutalStickerKind.DANCING_NOTE -> {
                drawCircle(primaryColor, w * 0.16f, Offset(w * 0.34f, h * 0.74f))
                drawCircle(ink, w * 0.16f, Offset(w * 0.34f, h * 0.74f), style = stroke)
                drawLine(ink, Offset(w * 0.48f, h * 0.72f), Offset(w * 0.48f, h * 0.20f), sw * 1.1f)
                drawLine(ink, Offset(w * 0.48f, h * 0.20f), Offset(w * 0.78f, h * 0.30f), sw * 1.3f, StrokeCap.Round)
            }
        }
    }
}

/**
 * Bouncy Neo-Brutalist cartoon Boombox with beat-reactive speakers.
 */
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
        targetValue = if (isPlaying) 1f + (beatPulse.coerceIn(0f, 1f) * 0.10f) + (bounce * 0.04f) else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "boombox_scale"
    )
    val hopY = if (isPlaying) -3f * bounce else 0f

    NeoBrutalCartoonSticker(
        kind = BrutalStickerKind.BOOMBOX,
        size = size,
        primaryColor = bodyColor,
        secondaryColor = speakerColor,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
            translationY = hopY
        }
    )
}

/**
 * Playful Neo-Brutalist comic speech bubble with hard offset shadow & pointer tail.
 */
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

/**
 * Staggered bouncing Neo-Brutalist geometric shape wave (circle, square, triangle, diamond).
 */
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

/**
 * Crisp Neo-Brutalist geometric confetti burst for celebratory actions.
 */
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

    Canvas(modifier = modifier.fillMaxSize()) {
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
 * Playful Neo-Brutalist vector divider supporting ZIGZAG, CHECKER, and HAZARD styles.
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
    ) {
        when (style) {
            BrutalDividerStyle.ZIGZAG -> {
                val toothW = 12.dp.toPx()
                val p = Path().apply {
                    moveTo(0f, size.height)
                    var x = 0f
                    var up = true
                    while (x < size.width + toothW) {
                        x += toothW * 0.5f
                        lineTo(x, if (up) 0f else size.height)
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
        }
    }
}

/**
 * Tilted Neo-Brutalist corner stamp with hard offset ink shadow.
 */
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
