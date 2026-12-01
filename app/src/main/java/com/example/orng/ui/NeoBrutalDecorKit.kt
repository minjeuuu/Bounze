package com.example.orng.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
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
 * Global, touch-transparent Neo-Brutalist geometric & cartoon ambient layer.
 * Supports optional live audio `beatPulse` so shapes subtly thump with playback.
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
    val ink = if (tokens.palette.isDark) Color(0xFF0A0A0E) else Color(0xFF111111)
    val outline = if (tokens.palette.isDark) Color(0xFFCCFF00).copy(alpha = 0.42f) else Color(0xFF111111)

    val inf = rememberInfiniteTransition(label = "neo_brutal_ambient")
    val slowSpin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(26_000, easing = LinearEasing)),
        label = "ambient_spin"
    )
    val bobY by inf.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(3_200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "ambient_bob"
    )
    val tiltDeg by inf.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(tween(4_000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "ambient_tilt"
    )

    val spin = if (reducedMotion) 14f else slowSpin
    val bob = if (reducedMotion) 0f else bobY
    val tilt = if (reducedMotion) -4f else tiltDeg
    val pulseScale = 1f + (if (reducedMotion) 0f else beatPulse.coerceIn(0f, 1f) * 0.14f)

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val shapeAlpha = if (tokens.palette.isDark) alpha * 0.34f else alpha * 0.55f

        // 1. Top-Right 12-Point Acid Lime Starburst
        val starCenter = Offset(w * 0.90f, h * 0.13f + bob)
        scale(pulseScale, pivot = starCenter) {
            rotate(spin * 0.5f, pivot = starCenter) {
                drawBrutalStarburst(
                    center = starCenter,
                    outerR = 42.dp.toPx(),
                    innerR = 23.dp.toPx(),
                    points = 12,
                    fill = Color(0xFFCCFF00).copy(alpha = shapeAlpha),
                    outline = outline.copy(alpha = shapeAlpha),
                    shadow = ink.copy(alpha = shapeAlpha * 0.85f)
                )
            }
        }

        // 2. Upper-Left Halftone Dot Cluster
        drawHalftoneCluster(
            topLeft = Offset(w * 0.04f, h * 0.18f),
            rows = 4,
            cols = 5,
            spacing = 10.dp.toPx(),
            dotRadius = 2.6.dp.toPx(),
            color = outline.copy(alpha = shapeAlpha * 0.55f)
        )

        // 3. Mid-Left Floating Pink Triangle with Offset Shadow
        val triOrigin = Offset(w * 0.08f, h * 0.44f - bob * 0.8f)
        scale(pulseScale, pivot = triOrigin) {
            rotate(-14f + tilt, pivot = triOrigin) {
                drawBrutalTriangle(
                    center = triOrigin,
                    radius = 24.dp.toPx(),
                    fill = Color(0xFFFF9DE2).copy(alpha = shapeAlpha),
                    outline = outline.copy(alpha = shapeAlpha),
                    shadow = ink.copy(alpha = shapeAlpha * 0.8f)
                )
            }
        }

        // 4. Mid-Right Zig-Zag Lightning Ribbon
        drawBrutalZigZag(
            start = Offset(w * 0.80f, h * 0.48f + bob * 0.6f),
            stepX = 11.dp.toPx(),
            ampY = 8.dp.toPx(),
            segments = 6,
            fill = Color(0xFF7CD4FF).copy(alpha = shapeAlpha),
            outline = outline.copy(alpha = shapeAlpha)
        )

        // 5. Lower-Left Cartoon Smiley Cloud Doodle
        val cloudCenter = Offset(w * 0.12f, h * 0.76f + bob * 0.7f)
        rotate(tilt * 0.6f, pivot = cloudCenter) {
            drawCartoonCloudDoodle(
                center = cloudCenter,
                scale = 0.82f,
                fill = Color(0xFFFFD84D).copy(alpha = shapeAlpha),
                outline = outline.copy(alpha = shapeAlpha),
                shadow = ink.copy(alpha = shapeAlpha * 0.8f)
            )
        }

        // 6. Lower-Right Checkerboard Stamp Block
        val checkerOrigin = Offset(w * 0.83f, h * 0.78f - bob * 0.5f)
        rotate(10f, pivot = checkerOrigin) {
            drawBrutalCheckerBlock(
                topLeft = checkerOrigin,
                cellSize = 9.dp.toPx(),
                rows = 3,
                cols = 4,
                light = Color(0xFFFFFBF0).copy(alpha = shapeAlpha),
                dark = outline.copy(alpha = shapeAlpha),
                border = outline.copy(alpha = shapeAlpha)
            )
        }

        // 7. Bottom-Center Floating 4-Point Comic Spark
        val sparkCenter = Offset(w * 0.52f, h * 0.89f + bob * 0.4f)
        rotate(-spin * 0.35f, pivot = sparkCenter) {
            drawComicSpark(
                center = sparkCenter,
                radius = 16.dp.toPx(),
                fill = Color(0xFFC7B8FF).copy(alpha = shapeAlpha),
                outline = outline.copy(alpha = shapeAlpha)
            )
        }
    }
}

/**
 * Reusable die-cut Neo-Brutalist cartoon sticker (12 procedural designs).
 */
@Composable
fun NeoBrutalCartoonSticker(
    kind: BrutalStickerKind,
    size: Dp = 56.dp,
    primaryColor: Color = Color(0xFFCCFF00),
    secondaryColor: Color = Color(0xFFFF9DE2),
    rotationDeg: Float = -6f,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .size(size)
            .rotate(rotationDeg)
    ) {
        val cx = this.size.width * 0.5f
        val cy = this.size.height * 0.5f
        val r = this.size.minDimension * 0.42f
        val ink = Color(0xFF111111)
        val sh = 3.dp.toPx()

        when (kind) {
            BrutalStickerKind.STARBURST -> {
                drawBrutalStarburst(
                    center = Offset(cx, cy),
                    outerR = r,
                    innerR = r * 0.58f,
                    points = 10,
                    fill = primaryColor,
                    outline = ink,
                    shadow = ink
                )
            }

            BrutalStickerKind.CASSETTE -> {
                val w = this.size.width * 0.84f
                val h = this.size.height * 0.56f
                val left = cx - w * 0.5f
                val top = cy - h * 0.5f
                drawRoundRect(ink, Offset(left + sh, top + sh), Size(w, h), CornerRadius(6.dp.toPx()))
                drawRoundRect(primaryColor, Offset(left, top), Size(w, h), CornerRadius(6.dp.toPx()))
                drawRoundRect(ink, Offset(left, top), Size(w, h), CornerRadius(6.dp.toPx()), style = Stroke(2.2.dp.toPx()))
                drawRoundRect(Color(0xFFFFFBF0), Offset(left + w * 0.1f, top + h * 0.16f), Size(w * 0.8f, h * 0.42f), CornerRadius(3.dp.toPx()))
                drawRoundRect(ink, Offset(left + w * 0.1f, top + h * 0.16f), Size(w * 0.8f, h * 0.42f), CornerRadius(3.dp.toPx()), style = Stroke(1.6.dp.toPx()))
                val reelY = top + h * 0.37f
                drawCircle(ink, radius = h * 0.13f, center = Offset(left + w * 0.32f, reelY))
                drawCircle(Color(0xFFFFFBF0), radius = h * 0.05f, center = Offset(left + w * 0.32f, reelY))
                drawCircle(ink, radius = h * 0.13f, center = Offset(left + w * 0.68f, reelY))
                drawCircle(Color(0xFFFFFBF0), radius = h * 0.05f, center = Offset(left + w * 0.68f, reelY))
            }

            BrutalStickerKind.LIGHTNING -> {
                val bolt = Path().apply {
                    moveTo(cx + r * 0.12f, cy - r * 0.95f)
                    lineTo(cx - r * 0.62f, cy + r * 0.08f)
                    lineTo(cx - r * 0.06f, cy + r * 0.08f)
                    lineTo(cx - r * 0.22f, cy + r * 0.95f)
                    lineTo(cx + r * 0.62f, cy - r * 0.10f)
                    lineTo(cx + r * 0.06f, cy - r * 0.10f)
                    close()
                }
                translate(sh, sh) { drawPath(bolt, ink) }
                drawPath(bolt, primaryColor)
                drawPath(bolt, ink, style = Stroke(2.2.dp.toPx(), join = StrokeJoin.Round))
            }

            BrutalStickerKind.HAPPY_CLOUD -> {
                drawCartoonCloudDoodle(
                    center = Offset(cx, cy),
                    scale = (this.size.minDimension / 56.dp.toPx()).coerceIn(0.4f, 2f),
                    fill = primaryColor,
                    outline = ink,
                    shadow = ink
                )
            }

            BrutalStickerKind.VINYL_MINI -> {
                drawCircle(ink, radius = r, center = Offset(cx + sh, cy + sh))
                drawCircle(Color(0xFF181920), radius = r, center = Offset(cx, cy))
                drawCircle(Color.White.copy(alpha = 0.2f), radius = r * 0.72f, center = Offset(cx, cy), style = Stroke(1.5.dp.toPx()))
                drawCircle(primaryColor, radius = r * 0.42f, center = Offset(cx, cy))
                drawCircle(ink, radius = r * 0.42f, center = Offset(cx, cy), style = Stroke(1.8.dp.toPx()))
                drawCircle(Color(0xFFFFFBF0), radius = r * 0.13f, center = Offset(cx, cy))
                drawCircle(ink, radius = r, center = Offset(cx, cy), style = Stroke(2.2.dp.toPx()))
            }

            BrutalStickerKind.BOOMBOX -> {
                val w = this.size.width * 0.86f
                val h = this.size.height * 0.56f
                val left = cx - w * 0.5f
                val top = cy - h * 0.42f
                drawRoundRect(
                    color = ink,
                    topLeft = Offset(cx - w * 0.24f, top - h * 0.24f),
                    size = Size(w * 0.48f, h * 0.28f),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                    style = Stroke(2.6.dp.toPx())
                )
                drawRoundRect(ink, Offset(left + sh, top + sh), Size(w, h), CornerRadius(6.dp.toPx()))
                drawRoundRect(primaryColor, Offset(left, top), Size(w, h), CornerRadius(6.dp.toPx()))
                drawRoundRect(ink, Offset(left, top), Size(w, h), CornerRadius(6.dp.toPx()), style = Stroke(2.2.dp.toPx()))
                val spR = h * 0.30f
                val spY = top + h * 0.54f
                drawCircle(secondaryColor, spR, Offset(left + w * 0.24f, spY))
                drawCircle(ink, spR, Offset(left + w * 0.24f, spY), style = Stroke(2.dp.toPx()))
                drawCircle(ink, spR * 0.35f, Offset(left + w * 0.24f, spY))
                drawCircle(secondaryColor, spR, Offset(left + w * 0.76f, spY))
                drawCircle(ink, spR, Offset(left + w * 0.76f, spY), style = Stroke(2.dp.toPx()))
                drawCircle(ink, spR * 0.35f, Offset(left + w * 0.76f, spY))
            }

            BrutalStickerKind.COMIC_SPARK -> {
                drawComicSpark(Offset(cx, cy), r, primaryColor, ink)
            }

            BrutalStickerKind.TAPE_STRIP -> {
                val w = this.size.width * 0.88f
                val h = this.size.height * 0.34f
                val left = cx - w * 0.5f
                val top = cy - h * 0.5f
                drawRect(primaryColor.copy(alpha = 0.88f), Offset(left, top), Size(w, h))
                drawRect(ink, Offset(left, top), Size(w, h), style = Stroke(1.8.dp.toPx()))
            }

            BrutalStickerKind.SMILEY_BOMB -> {
                drawCircle(ink, r, Offset(cx + sh, cy + sh))
                drawCircle(primaryColor, r, Offset(cx, cy))
                drawCircle(ink, r, Offset(cx, cy), style = Stroke(2.4.dp.toPx()))
                // X-eyes or cute eyes
                drawCircle(ink, r * 0.14f, Offset(cx - r * 0.32f, cy - r * 0.18f))
                drawCircle(ink, r * 0.14f, Offset(cx + r * 0.32f, cy - r * 0.18f))
                val smile = Path().apply {
                    moveTo(cx - r * 0.42f, cy + r * 0.12f)
                    quadraticTo(cx, cy + r * 0.62f, cx + r * 0.42f, cy + r * 0.12f)
                }
                drawPath(smile, ink, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round))
            }

            BrutalStickerKind.RETRO_TV -> {
                val w = this.size.width * 0.78f
                val h = this.size.height * 0.58f
                val left = cx - w * 0.5f
                val top = cy - h * 0.38f
                // Antennas
                drawLine(ink, Offset(cx - w * 0.12f, top), Offset(cx - w * 0.32f, top - h * 0.32f), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(ink, Offset(cx + w * 0.12f, top), Offset(cx + w * 0.32f, top - h * 0.32f), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
                drawRoundRect(ink, Offset(left + sh, top + sh), Size(w, h), CornerRadius(7.dp.toPx()))
                drawRoundRect(primaryColor, Offset(left, top), Size(w, h), CornerRadius(7.dp.toPx()))
                drawRoundRect(ink, Offset(left, top), Size(w, h), CornerRadius(7.dp.toPx()), style = Stroke(2.2.dp.toPx()))
                // Screen
                drawRoundRect(secondaryColor, Offset(left + w * 0.1f, top + h * 0.16f), Size(w * 0.58f, h * 0.68f), CornerRadius(4.dp.toPx()))
                drawRoundRect(ink, Offset(left + w * 0.1f, top + h * 0.16f), Size(w * 0.58f, h * 0.68f), CornerRadius(4.dp.toPx()), style = Stroke(1.8.dp.toPx()))
                // Dials
                drawCircle(ink, h * 0.09f, Offset(left + w * 0.82f, top + h * 0.34f))
                drawCircle(ink, h * 0.09f, Offset(left + w * 0.82f, top + h * 0.62f))
            }

            BrutalStickerKind.SYNTH_KEYS -> {
                val w = this.size.width * 0.86f
                val h = this.size.height * 0.52f
                val left = cx - w * 0.5f
                val top = cy - h * 0.5f
                drawRoundRect(ink, Offset(left + sh, top + sh), Size(w, h), CornerRadius(5.dp.toPx()))
                drawRoundRect(Color(0xFFFFFBF0), Offset(left, top), Size(w, h), CornerRadius(5.dp.toPx()))
                val keyW = w / 5f
                for (i in 1..4) {
                    drawLine(ink, Offset(left + i * keyW, top), Offset(left + i * keyW, top + h), strokeWidth = 1.6.dp.toPx())
                }
                for (i in listOf(0, 1, 3)) {
                    drawRect(ink, Offset(left + i * keyW + keyW * 0.65f, top), Size(keyW * 0.65f, h * 0.58f))
                }
                drawRoundRect(ink, Offset(left, top), Size(w, h), CornerRadius(5.dp.toPx()), style = Stroke(2.2.dp.toPx()))
            }

            BrutalStickerKind.DANCING_NOTE -> {
                val stemX = cx + r * 0.25f
                drawOval(ink, Offset(cx - r * 0.52f + sh, cy + r * 0.18f + sh), Size(r * 0.85f, r * 0.62f))
                drawLine(ink, Offset(stemX, cy + r * 0.42f), Offset(stemX, cy - r * 0.82f), strokeWidth = 2.8.dp.toPx(), cap = StrokeCap.Round)
                val flag = Path().apply {
                    moveTo(stemX, cy - r * 0.82f)
                    quadraticTo(stemX + r * 0.68f, cy - r * 0.56f, stemX + r * 0.42f, cy - r * 0.12f)
                }
                drawPath(flag, ink, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                drawOval(primaryColor, Offset(cx - r * 0.52f, cy + r * 0.18f), Size(r * 0.85f, r * 0.62f))
                drawOval(ink, Offset(cx - r * 0.52f, cy + r * 0.18f), Size(r * 0.85f, r * 0.62f), style = Stroke(2.2.dp.toPx()))
            }
        }
    }
}

/**
 * Animated beat-reactive cartoon Boombox whose speaker cones physically thump.
 */
@Composable
fun NeoBrutalBouncingBoombox(
    isPlaying: Boolean,
    beatPulse: Float = 0.4f,
    size: Dp = 74.dp,
    bodyColor: Color = Color(0xFF7CD4FF),
    speakerColor: Color = Color(0xFFCCFF00),
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "bouncing_boombox")
    val idleBounce by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(460, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "boombox_pump"
    )
    val pump = if (isPlaying) (beatPulse.coerceIn(0.15f, 1f) * 0.6f + idleBounce * 0.4f) else 0f

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = 1f + pump * 0.06f
                scaleY = 1f - pump * 0.04f
            }
    ) {
        val w = this.size.width * 0.84f
        val h = this.size.height * 0.54f
        val left = (this.size.width - w) * 0.5f
        val top = (this.size.height - h) * 0.58f
        val ink = Color(0xFF111111)
        val sh = 3.5.dp.toPx()

        // Handle
        drawRoundRect(
            color = ink,
            topLeft = Offset(this.size.width * 0.5f - w * 0.24f, top - h * 0.28f),
            size = Size(w * 0.48f, h * 0.30f),
            cornerRadius = CornerRadius(5.dp.toPx()),
            style = Stroke(3.dp.toPx())
        )
        // Shadow + Chassis
        drawRoundRect(ink, Offset(left + sh, top + sh), Size(w, h), CornerRadius(8.dp.toPx()))
        drawRoundRect(bodyColor, Offset(left, top), Size(w, h), CornerRadius(8.dp.toPx()))
        drawRoundRect(ink, Offset(left, top), Size(w, h), CornerRadius(8.dp.toPx()), style = Stroke(2.4.dp.toPx()))

        // Center cassette deck
        drawRoundRect(Color(0xFFFFFBF0), Offset(left + w * 0.39f, top + h * 0.24f), Size(w * 0.22f, h * 0.46f), CornerRadius(3.dp.toPx()))
        drawRoundRect(ink, Offset(left + w * 0.39f, top + h * 0.24f), Size(w * 0.22f, h * 0.46f), CornerRadius(3.dp.toPx()), style = Stroke(1.6.dp.toPx()))

        // Thumping Speaker Cones
        val spR = h * (0.28f + pump * 0.05f)
        val spY = top + h * 0.52f
        listOf(left + w * 0.21f, left + w * 0.79f).forEach { sx ->
            drawCircle(speakerColor, spR, Offset(sx, spY))
            drawCircle(ink, spR, Offset(sx, spY), style = Stroke(2.2.dp.toPx()))
            drawCircle(ink, spR * 0.36f, Offset(sx, spY))
        }
    }
}

/**
 * Hand-drawn Neo-Brutalist comic speech bubble with pointer tail and hard shadow.
 */
@Composable
fun NeoBrutalComicSpeechBubble(
    text: String,
    bgColor: Color = Color(0xFFFFFBF0),
    textColor: Color = Color(0xFF111111),
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val shape = RoundedCornerShape(14.dp)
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
                    .border(2.2.dp, Color(0xFF111111), shape)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = textColor
                )
            }
        }
        Canvas(
            modifier = Modifier
                .padding(start = 18.dp)
                .size(width = 16.dp, height = 10.dp)
        ) {
            val p = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width * 0.25f, size.height)
                close()
            }
            drawPath(p, bgColor)
            drawPath(p, Color(0xFF111111), style = Stroke(2.dp.toPx(), join = StrokeJoin.Round))
        }
    }
}

/**
 * Row of 5 bobbing Neo-Brutalist geometric shapes for playful section accents.
 */
@Composable
fun NeoBrutalGeometricWaveRow(
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "geom_wave")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
        label = "geom_phase"
    )
    val items = listOf(
        BrutalStickerKind.STARBURST to Color(0xFFCCFF00),
        BrutalStickerKind.LIGHTNING to Color(0xFFFFD84D),
        BrutalStickerKind.SMILEY_BOMB to Color(0xFFFF9DE2),
        BrutalStickerKind.VINYL_MINI to Color(0xFF7CD4FF),
        BrutalStickerKind.COMIC_SPARK to Color(0xFFC7B8FF)
    )
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { idx, (kind, col) ->
            val yOff = (sin(phase + idx * 0.9f) * 3.5f).dp
            NeoBrutalCartoonSticker(
                kind = kind,
                size = 24.dp,
                primaryColor = col,
                rotationDeg = if (idx % 2 == 0) -6f else 6f,
                modifier = Modifier.offset(y = yOff)
            )
        }
    }
}

/**
 * Explosive geometric confetti burst (stars, triangles, pills) for likes, dice drops, and wins.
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
            progress.animateTo(1f, tween(850, easing = FastOutSlowInEasing))
        }
    }
    if (triggerKey <= 0 || progress.value >= 0.99f) return

    val t = progress.value
    val palette = listOf(
        Color(0xFFCCFF00),
        Color(0xFFFF9DE2),
        Color(0xFF7CD4FF),
        Color(0xFFFFD84D),
        Color(0xFFC7B8FF)
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.45f
        val alpha = (1f - t).coerceIn(0f, 1f)
        for (i in 0 until 14) {
            val angle = (i * (360f / 14f)) * (PI.toFloat() / 180f)
            val dist = (28.dp.toPx() + (i % 3) * 26.dp.toPx()) * t
            val px = cx + cos(angle) * dist
            val py = cy + sin(angle) * dist + (32.dp.toPx() * t * t)
            val col = palette[i % palette.size].copy(alpha = alpha)
            val ink = Color(0xFF111111).copy(alpha = alpha)
            when (i % 3) {
                0 -> drawComicSpark(Offset(px, py), 8.dp.toPx(), col, ink)
                1 -> drawBrutalTriangle(Offset(px, py), 7.dp.toPx(), col, ink, ink.copy(alpha = alpha * 0.4f))
                else -> {
                    drawCircle(col, 5.dp.toPx(), Offset(px, py))
                    drawCircle(ink, 5.dp.toPx(), Offset(px, py), style = Stroke(1.6.dp.toPx()))
                }
            }
        }
    }
}

/**
 * Crisp Neo-Brutalist divider strip (Zig-Zag, Checker, or Hazard Stripes).
 */
@Composable
fun NeoBrutalDividerStrip(
    style: BrutalDividerStyle = BrutalDividerStyle.ZIGZAG,
    accentColor: Color = Color(0xFFCCFF00),
    height: Dp = 12.dp,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val ink = tokens.palette.borderColor

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        when (style) {
            BrutalDividerStyle.ZIGZAG -> {
                val step = 12.dp.toPx()
                val p = Path().apply {
                    moveTo(0f, size.height * 0.8f)
                    var x = 0f
                    var up = true
                    while (x < size.width) {
                        x += step
                        lineTo(x, if (up) size.height * 0.2f else size.height * 0.8f)
                        up = !up
                    }
                }
                drawPath(p, accentColor, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(p, ink, style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            BrutalDividerStyle.CHECKER -> {
                val cell = (size.height / 2f).coerceAtLeast(4f)
                val cols = (size.width / cell).toInt() + 1
                for (r in 0..1) {
                    for (c in 0 until cols) {
                        val isDark = (r + c) % 2 == 0
                        drawRect(
                            color = if (isDark) ink else accentColor,
                            topLeft = Offset(c * cell, r * cell),
                            size = Size(cell, cell)
                        )
                    }
                }
            }

            BrutalDividerStyle.HAZARD -> {
                drawRect(accentColor)
                val stripeW = 14.dp.toPx()
                var x = -size.height
                while (x < size.width + size.height) {
                    val p = Path().apply {
                        moveTo(x, size.height)
                        lineTo(x + stripeW * 0.55f, size.height)
                        lineTo(x + stripeW * 0.55f + size.height, 0f)
                        lineTo(x + size.height, 0f)
                        close()
                    }
                    drawPath(p, ink)
                    x += stripeW * 1.4f
                }
                drawRect(ink, style = Stroke(1.8.dp.toPx()))
            }
        }
    }
}

/**
 * Tilted comic/zine corner stamp badge (e.g. "HI-FI!", "RAW!", "24-BIT!").
 */
@Composable
fun NeoBrutalCornerStamp(
    text: String,
    bgColor: Color = Color(0xFFFFD84D),
    textColor: Color = Color(0xFF111111),
    rotationDeg: Float = -6f,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .rotate(rotationDeg)
            .padding(end = 3.dp, bottom = 3.dp)
    ) {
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
                .padding(horizontal = 8.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 9.5.sp,
                    letterSpacing = 0.8.sp
                ),
                color = textColor,
                maxLines = 1
            )
        }
    }
}

// =========================================================================
// INTERNAL PROCEDURAL DRAWING HELPERS
// =========================================================================

private fun DrawScope.drawBrutalStarburst(
    center: Offset,
    outerR: Float,
    innerR: Float,
    points: Int,
    fill: Color,
    outline: Color,
    shadow: Color
) {
    val p = Path()
    val step = (PI / points).toFloat()
    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) outerR else innerR
        val ang = i * step - (PI.toFloat() / 2f)
        val x = center.x + cos(ang) * r
        val y = center.y + sin(ang) * r
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    translate(4.dp.toPx(), 4.dp.toPx()) { drawPath(p, shadow) }
    drawPath(p, fill)
    drawPath(p, outline, style = Stroke(2.2.dp.toPx(), join = StrokeJoin.Round))
}

private fun DrawScope.drawBrutalTriangle(
    center: Offset,
    radius: Float,
    fill: Color,
    outline: Color,
    shadow: Color
) {
    val p = Path()
    for (i in 0 until 3) {
        val ang = (i * 120f - 90f) * (PI.toFloat() / 180f)
        val x = center.x + cos(ang) * radius
        val y = center.y + sin(ang) * radius
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    translate(4.dp.toPx(), 4.dp.toPx()) { drawPath(p, shadow) }
    drawPath(p, fill)
    drawPath(p, outline, style = Stroke(2.2.dp.toPx(), join = StrokeJoin.Round))
}

private fun DrawScope.drawHalftoneCluster(
    topLeft: Offset,
    rows: Int,
    cols: Int,
    spacing: Float,
    dotRadius: Float,
    color: Color
) {
    for (r in 0 until rows) {
        for (c in 0 until cols) {
            val scale = 1f - ((r + c).toFloat() / (rows + cols + 1)) * 0.45f
            drawCircle(
                color = color,
                radius = dotRadius * scale,
                center = Offset(topLeft.x + c * spacing, topLeft.y + r * spacing)
            )
        }
    }
}

private fun DrawScope.drawBrutalZigZag(
    start: Offset,
    stepX: Float,
    ampY: Float,
    segments: Int,
    fill: Color,
    outline: Color
) {
    val p = Path().apply {
        moveTo(start.x, start.y)
        for (i in 1..segments) {
            val x = start.x + i * stepX
            val y = start.y + if (i % 2 == 0) ampY else -ampY
            lineTo(x, y)
        }
    }
    drawPath(p, fill, style = Stroke(6.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(p, outline, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawCartoonCloudDoodle(
    center: Offset,
    scale: Float,
    fill: Color,
    outline: Color,
    shadow: Color
) {
    val u = 18.dp.toPx() * scale
    val sh = 3.5.dp.toPx() * scale
    val circles = listOf(
        Pair(Offset(center.x - u * 0.72f, center.y + u * 0.14f), u * 0.62f),
        Pair(Offset(center.x + u * 0.72f, center.y + u * 0.14f), u * 0.62f),
        Pair(Offset(center.x - u * 0.25f, center.y - u * 0.28f), u * 0.74f),
        Pair(Offset(center.x + u * 0.30f, center.y - u * 0.22f), u * 0.68f)
    )
    circles.forEach { (pt, rad) ->
        drawCircle(shadow, rad, Offset(pt.x + sh, pt.y + sh))
    }
    circles.forEach { (pt, rad) ->
        drawCircle(outline, rad + 2.2.dp.toPx() * scale, pt)
    }
    circles.forEach { (pt, rad) ->
        drawCircle(fill, rad, pt)
    }
    drawCircle(outline, u * 0.12f, Offset(center.x - u * 0.32f, center.y + u * 0.04f))
    drawCircle(outline, u * 0.12f, Offset(center.x + u * 0.32f, center.y + u * 0.04f))
    val smile = Path().apply {
        moveTo(center.x - u * 0.22f, center.y + u * 0.26f)
        quadraticTo(center.x, center.y + u * 0.48f, center.x + u * 0.22f, center.y + u * 0.26f)
    }
    drawPath(smile, outline, style = Stroke(2.dp.toPx() * scale, cap = StrokeCap.Round))
}

private fun DrawScope.drawBrutalCheckerBlock(
    topLeft: Offset,
    cellSize: Float,
    rows: Int,
    cols: Int,
    light: Color,
    dark: Color,
    border: Color
) {
    for (r in 0 until rows) {
        for (c in 0 until cols) {
            val isDark = (r + c) % 2 == 0
            drawRect(
                color = if (isDark) dark else light,
                topLeft = Offset(topLeft.x + c * cellSize, topLeft.y + r * cellSize),
                size = Size(cellSize, cellSize)
            )
        }
    }
    drawRect(
        color = border,
        topLeft = topLeft,
        size = Size(cols * cellSize, rows * cellSize),
        style = Stroke(2.dp.toPx())
    )
}

private fun DrawScope.drawComicSpark(
    center: Offset,
    radius: Float,
    fill: Color,
    outline: Color
) {
    val p = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x, center.y, center.x + radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + radius)
        quadraticTo(center.x, center.y, center.x - radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - radius)
        close()
    }
    drawPath(p, fill)
    drawPath(p, outline, style = Stroke(2.dp.toPx(), join = StrokeJoin.Round))
}
