package com.example.orng.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Iconic Neo-Brutalist Winking Mascot used across Splash, Walkthrough, Settings & Empty States.
 * Designed with bold poster-print ink weights, speaker-grille earcups, hard offset drop shadow,
 * and expressive beat-reactive bounce.
 */
@Composable
fun NeoBrutalWinkingMascot(
    size: Dp = 128.dp,
    isWinking: Boolean = true,
    beatPulse: Float = 0.4f,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeW = (w * 0.044f).coerceAtLeast(3f)
        val pulse = beatPulse.coerceIn(0f, 1f)
        val earBump = pulse * (w * 0.03f)

        // Outer Beat Soundwave Arcs (Left & Right)
        if (pulse > 0.25f) {
            val waveAlpha = ((pulse - 0.2f) * 0.9f).coerceIn(0f, 0.85f)
            drawArc(
                color = Color(0xFF111111).copy(alpha = waveAlpha),
                startAngle = 148f,
                sweepAngle = 64f,
                useCenter = false,
                topLeft = Offset(-w * 0.03f - earBump, h * 0.34f),
                size = Size(w * 0.16f, h * 0.32f),
                style = Stroke(width = strokeW * 0.72f, cap = StrokeCap.Round)
            )
            drawArc(
                color = Color(0xFF111111).copy(alpha = waveAlpha),
                startAngle = -32f,
                sweepAngle = 64f,
                useCenter = false,
                topLeft = Offset(w * 0.87f + earBump, h * 0.34f),
                size = Size(w * 0.16f, h * 0.32f),
                style = Stroke(width = strokeW * 0.72f, cap = StrokeCap.Round)
            )
        }

        // Chunky Twin-Layer Headphone Arch (Acid Lime Fill + Heavy Ink Outline)
        drawArc(
            color = Color(0xFF111111),
            startAngle = 186f,
            sweepAngle = 168f,
            useCenter = false,
            topLeft = Offset(w * 0.11f, h * 0.06f),
            size = Size(w * 0.78f, h * 0.64f),
            style = Stroke(width = strokeW * 2.15f, cap = StrokeCap.Round)
        )
        drawArc(
            color = Color(0xFFCCFF00),
            startAngle = 192f,
            sweepAngle = 156f,
            useCenter = false,
            topLeft = Offset(w * 0.11f, h * 0.06f),
            size = Size(w * 0.78f, h * 0.64f),
            style = Stroke(width = strokeW * 0.85f, cap = StrokeCap.Round)
        )

        // Left Earcup (Hot Pink + Speaker Grille Lines)
        val leftEarX = w * 0.04f - earBump
        val earW = w * 0.145f + earBump
        val earH = h * 0.30f
        val earY = h * 0.35f
        val earCorner = CornerRadius(w * 0.055f, w * 0.055f)
        drawRoundRect(Color(0xFFFF4D9E), Offset(leftEarX, earY), Size(earW, earH), earCorner)
        drawRoundRect(Color(0xFF111111), Offset(leftEarX, earY), Size(earW, earH), earCorner, style = Stroke(strokeW))
        for (g in 0..2) {
            val gy = earY + earH * (0.28f + g * 0.22f)
            drawLine(
                Color(0xFF111111),
                Offset(leftEarX + earW * 0.26f, gy),
                Offset(leftEarX + earW * 0.72f, gy),
                strokeWidth = strokeW * 0.52f,
                cap = StrokeCap.Round
            )
        }

        // Right Earcup (Electric Cyan + Speaker Grille Lines)
        val rightEarX = w * 0.815f
        drawRoundRect(Color(0xFF7CD4FF), Offset(rightEarX, earY), Size(earW, earH), earCorner)
        drawRoundRect(Color(0xFF111111), Offset(rightEarX, earY), Size(earW, earH), earCorner, style = Stroke(strokeW))
        for (g in 0..2) {
            val gy = earY + earH * (0.28f + g * 0.22f)
            drawLine(
                Color(0xFF111111),
                Offset(rightEarX + earW * 0.26f, gy),
                Offset(rightEarX + earW * 0.72f, gy),
                strokeWidth = strokeW * 0.52f,
                cap = StrokeCap.Round
            )
        }

        // Hard Offset Drop Shadow for Main Chassis
        val bodyCorner = CornerRadius(w * 0.17f, w * 0.17f)
        drawRoundRect(
            color = Color(0xFF111111),
            topLeft = Offset(w * 0.20f, h * 0.255f),
            size = Size(w * 0.67f, h * 0.63f),
            cornerRadius = bodyCorner
        )

        // Main Cream Chassis Plate
        drawRoundRect(
            color = Color(0xFFFFFBF0),
            topLeft = Offset(w * 0.145f, h * 0.20f),
            size = Size(w * 0.67f, h * 0.63f),
            cornerRadius = bodyCorner
        )

        // Graphic Top Highlight Slash (Poster-Print Gloss)
        drawLine(
            color = Color.White,
            start = Offset(w * 0.23f, h * 0.265f),
            end = Offset(w * 0.42f, h * 0.265f),
            strokeWidth = strokeW * 0.85f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Color(0xFFFFD84D),
            radius = w * 0.024f,
            center = Offset(w * 0.71f, h * 0.275f)
        )
        drawCircle(
            color = Color(0xFF111111),
            radius = w * 0.024f,
            center = Offset(w * 0.71f, h * 0.275f),
            style = Stroke(strokeW * 0.55f)
        )

        // Heavy Ink Chassis Outline
        drawRoundRect(
            color = Color(0xFF111111),
            topLeft = Offset(w * 0.145f, h * 0.20f),
            size = Size(w * 0.67f, h * 0.63f),
            cornerRadius = bodyCorner,
            style = Stroke(width = strokeW * 1.18f)
        )

        // Left Open Eye + Crisp Double Highlight
        drawCircle(Color(0xFF111111), radius = w * 0.062f, center = Offset(w * 0.355f, h * 0.465f))
        drawCircle(Color.White, radius = w * 0.022f, center = Offset(w * 0.375f, h * 0.442f))
        drawCircle(Color(0xFFCCFF00), radius = w * 0.011f, center = Offset(w * 0.338f, h * 0.488f))

        // Right Eye: Sharp Graphic Wink (>) or Matching Open Eye
        if (isWinking) {
            val winkPath = Path().apply {
                moveTo(w * 0.555f, h * 0.415f)
                lineTo(w * 0.665f, h * 0.465f)
                lineTo(w * 0.555f, h * 0.515f)
            }
            drawPath(
                path = winkPath,
                color = Color(0xFF111111),
                style = Stroke(width = strokeW * 1.15f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        } else {
            drawCircle(Color(0xFF111111), radius = w * 0.062f, center = Offset(w * 0.605f, h * 0.465f))
            drawCircle(Color.White, radius = w * 0.022f, center = Offset(w * 0.625f, h * 0.442f))
            drawCircle(Color(0xFFCCFF00), radius = w * 0.011f, center = Offset(w * 0.588f, h * 0.488f))
        }

        // Graphic Pill Blush Cheeks (Neo-Brutal Style)
        drawRoundRect(
            color = Color(0xFFFF9DE2),
            topLeft = Offset(w * 0.23f, h * 0.545f),
            size = Size(w * 0.105f, h * 0.052f),
            cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
        )
        drawRoundRect(
            color = Color(0xFFFF9DE2),
            topLeft = Offset(w * 0.625f, h * 0.545f),
            size = Size(w * 0.105f, h * 0.052f),
            cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
        )

        // Expressive Open-Mouth Neo-Brutal Grin
        val smileFill = Path().apply {
            moveTo(w * 0.37f, h * 0.605f)
            lineTo(w * 0.59f, h * 0.605f)
            quadraticTo(w * 0.48f, h * 0.76f, w * 0.37f, h * 0.605f)
            close()
        }
        drawPath(smileFill, color = Color(0xFF111111))
        val tongue = Path().apply {
            moveTo(w * 0.43f, h * 0.665f)
            quadraticTo(w * 0.48f, h * 0.725f, w * 0.53f, h * 0.665f)
            quadraticTo(w * 0.48f, h * 0.64f, w * 0.43f, h * 0.665f)
            close()
        }
        drawPath(tongue, color = Color(0xFFFF4D9E))
    }
}

/**
 * Hand-crafted Neo-Brutalist beamed eighth-note vector with hard shadow and bold ink stroke.
 */
@Composable
fun NeoBrutalVectorMusicNote(
    size: Dp = 24.dp,
    fillColor: Color = Color(0xFFFFD84D),
    inkColor: Color = Color(0xFF111111),
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = (w * 0.11f).coerceAtLeast(2.2f)
        val shadowShift = (w * 0.06f).coerceAtLeast(1.5f)

        val beamPath = Path().apply {
            moveTo(w * 0.34f, h * 0.21f)
            lineTo(w * 0.87f, h * 0.11f)
            lineTo(w * 0.87f, h * 0.28f)
            lineTo(w * 0.34f, h * 0.38f)
            close()
        }

        drawOval(inkColor, Offset(w * 0.10f + shadowShift, h * 0.67f + shadowShift), Size(w * 0.33f, h * 0.24f))
        drawOval(inkColor, Offset(w * 0.55f + shadowShift, h * 0.58f + shadowShift), Size(w * 0.33f, h * 0.24f))

        drawLine(inkColor, Offset(w * 0.39f, h * 0.76f), Offset(w * 0.39f, h * 0.24f), strokeWidth = stroke * 1.15f, cap = StrokeCap.Round)
        drawLine(inkColor, Offset(w * 0.84f, h * 0.67f), Offset(w * 0.84f, h * 0.14f), strokeWidth = stroke * 1.15f, cap = StrokeCap.Round)

        drawPath(beamPath, color = fillColor)
        drawPath(beamPath, color = inkColor, style = Stroke(width = stroke * 0.85f, join = StrokeJoin.Round))

        drawOval(fillColor, Offset(w * 0.09f, h * 0.66f), Size(w * 0.33f, h * 0.24f))
        drawOval(inkColor, Offset(w * 0.09f, h * 0.66f), Size(w * 0.33f, h * 0.24f), style = Stroke(width = stroke * 0.85f))

        drawOval(fillColor, Offset(w * 0.54f, h * 0.57f), Size(w * 0.33f, h * 0.24f))
        drawOval(inkColor, Offset(w * 0.54f, h * 0.57f), Size(w * 0.33f, h * 0.24f), style = Stroke(width = stroke * 0.85f))
    }
}

@Composable
fun BounzeSplashScreen(
    visible: Boolean,
    onFinished: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    val heroScale = remember { Animatable(0.42f) }
    val heroRotation = remember { Animatable(-14f) }
    val tapSpin = remember { Animatable(0f) }
    val tapHop = remember { Animatable(0f) }
    val tapBurst = remember { Animatable(0f) }
    val finaleConfetti = remember { Animatable(0f) }
    var tapCount by remember { mutableIntStateOf(0) }
    var statusLabel by remember { mutableStateOf("BOOTING NATIVE AUDIO ENGINE...") }
    var isWinking by remember { mutableStateOf(false) }

    fun triggerPlayfulBounce() {
        tapCount++
        runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
        scope.launch {
            launch {
                tapHop.snapTo(0f)
                tapHop.animateTo(-42f, spring(dampingRatio = 0.42f, stiffness = 560f))
                tapHop.animateTo(0f, spring(dampingRatio = 0.46f, stiffness = 360f))
            }
            launch {
                tapSpin.snapTo(0f)
                tapSpin.animateTo(
                    targetValue = if (tapCount % 2 == 0) -360f else 360f,
                    animationSpec = spring(dampingRatio = 0.62f, stiffness = 240f)
                )
            }
            launch {
                tapBurst.snapTo(0.01f)
                tapBurst.animateTo(1f, tween(540, easing = FastOutSlowInEasing))
                tapBurst.snapTo(0f)
            }
        }
    }

    val letters = remember { listOf("B", "O", "U", "N", "Z", "E", "!") }
    val letterScales = remember { List(letters.size) { Animatable(0f) } }

    val inf = rememberInfiniteTransition(label = "bounze_splash_motion")

    val beatPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "beat_phase"
    )

    val gridScroll by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "grid_scroll"
    )

    val stickerTilt by inf.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sticker_tilt"
    )

    val vinylSpin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_vinyl_spin"
    )

    val sunburstSpin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 22000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_sunburst_spin"
    )

    val shockwavePhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1040, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_shockwave"
    )

    val tapeScroll by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_tape_scroll"
    )

    val arc = abs(sin(beatPhase * PI)).toFloat()
    val mascotHopDp = -30f * arc
    val squashX = 1f + (1f - arc) * 0.17f - arc * 0.06f
    val squashY = 1f - (1f - arc) * 0.16f + arc * 0.11f
    val groundShadowScale = 0.52f + (1f - arc) * 0.48f
    val liveBeatPulse = (1f - arc).coerceIn(0.18f, 1f)
    val screenW = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
    val isCompactPhone = screenW < 385
    val isTabletSplash = screenW >= 720
    val stageBoxSize = when {
        isTabletSplash -> 346.dp
        isCompactPhone -> 244.dp
        else -> 288.dp
    }
    val letterW = when {
        isTabletSplash -> 52.dp
        isCompactPhone -> 34.dp
        else -> 40.dp
    }
    val letterH = when {
        isTabletSplash -> 64.dp
        isCompactPhone -> 44.dp
        else -> 50.dp
    }

    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect

        launch {
            heroScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        launch {
            heroRotation.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }

        launch {
            delay(500L)
            isWinking = true
            delay(740L)
            isWinking = false
            delay(480L)
            isWinking = true
        }

        launch {
            delay(140L)
            letterScales.forEachIndexed { idx, anim ->
                launch {
                    delay(idx * 55L)
                    anim.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                }
            }
        }

        progress.animateTo(0.24f, tween(540, easing = FastOutSlowInEasing))
        statusLabel = "WAKING UP BOUNZY..."
        progress.animateTo(0.54f, tween(640, easing = FastOutSlowInEasing))
        statusLabel = "SPINNING UP HI-RES DECKS..."
        progress.animateTo(0.84f, tween(640, easing = FastOutSlowInEasing))
        statusLabel = "TUNING 10-BAND STUDIO DSP..."
        progress.animateTo(1f, tween(440, easing = FastOutSlowInEasing))
        statusLabel = "DROP THE BEAT — LET'S BOUNZE!"
        launch {
            finaleConfetti.snapTo(0.01f)
            finaleConfetti.animateTo(1f, tween(540, easing = FastOutSlowInEasing))
        }
        delay(560L)
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        exit = slideOutVertically(tween(380, easing = FastOutSlowInEasing)) { -it } +
            scaleOut(targetScale = 1.08f, animationSpec = tween(320)) +
            fadeOut(tween(260))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFCCFF00))
                .clipToBounds(),
            contentAlignment = Alignment.Center
        ) {
            // LAYER 1: Kinetic Neo-Brutalist Music Poster Backdrop
            // (Rotating radial Bauhaus sunburst wedges + drifting halftone dots + expanding bass shockwaves + vinyl registration marks)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.44f
                val maxR = kotlin.math.hypot(size.width.toDouble(), size.height.toDouble()).toFloat()

                // 1a. Rotating soft-contrast radial sunburst beams radiating from Bounzy's center stage!
                rotate(degrees = sunburstSpin, pivot = Offset(cx, cy)) {
                    val rays = 14
                    val stepDeg = 360f / rays
                    for (i in 0 until rays) {
                        val a1 = Math.toRadians((i * stepDeg).toDouble())
                        val a2 = Math.toRadians((i * stepDeg + stepDeg * 0.44f).toDouble())
                        val wedge = Path().apply {
                            moveTo(cx, cy)
                            lineTo(cx + (cos(a1) * maxR).toFloat(), cy + (sin(a1) * maxR).toFloat())
                            lineTo(cx + (cos(a2) * maxR).toFloat(), cy + (sin(a2) * maxR).toFloat())
                            close()
                        }
                        drawPath(
                            path = wedge,
                            color = if (i % 2 == 0) Color(0x28FFFBF0) else Color(0x14111111)
                        )
                    }
                }

                // 1b. Drifting diagonal Neo-Brutalist halftone dot matrix
                val step = 28.dp.toPx()
                val shift = gridScroll * step
                var y = -step + shift
                while (y < size.height + step) {
                    var x = -step + shift
                    while (x < size.width + step) {
                        drawCircle(
                            color = Color(0x1A111111),
                            radius = 1.8.dp.toPx(),
                            center = Offset(x, y)
                        )
                        x += step
                    }
                    y += step
                }

                // 1c. Dual Expanding Beat Shockwave Rings radiating outward on every beat!
                for (ring in 0..1) {
                    val p = (shockwavePhase + ring * 0.5f) % 1f
                    val rad = 74.dp.toPx() + p * (size.minDimension * 0.58f)
                    val alpha = ((1f - p) * 0.45f).coerceIn(0f, 0.5f)
                    drawCircle(
                        color = if (ring == 0) Color(0xFF111111).copy(alpha = alpha) else Color(0xFFFF4D9E).copy(alpha = alpha * 1.15f),
                        radius = rad,
                        center = Offset(cx, cy),
                        style = Stroke(width = (3.4f - p * 2.2f).coerceAtLeast(1f).dp.toPx())
                    )
                }

                // 1d. Orbiting pop-art spark shapes (diamonds, starbursts, vinyl dots) bobbing in rhythm
                val orbitAccents = listOf(
                    Triple(0.11f, 0.22f, Color(0xFFFF4D9E)),
                    Triple(0.89f, 0.21f, Color(0xFF7CD4FF)),
                    Triple(0.09f, 0.52f, Color(0xFFFFD84D)),
                    Triple(0.91f, 0.50f, Color(0xFFC7B8FF)),
                    Triple(0.13f, 0.74f, Color(0xFFFFFBF0)),
                    Triple(0.87f, 0.73f, Color(0xFFFF4D9E))
                )
                orbitAccents.forEachIndexed { idx, (fx, fy, col) ->
                    val bob = sin(beatPhase * 2 * PI + idx * 1.15).toFloat() * 10.dp.toPx()
                    val ox = size.width * fx
                    val oy = size.height * fy + bob
                    val r = (8.5f + (idx % 2) * 2.5f).dp.toPx()
                    if (idx % 3 == 0) {
                        drawCircle(Color(0xFF111111), radius = r, center = Offset(ox + 2.5.dp.toPx(), oy + 2.5.dp.toPx()))
                        drawCircle(col, radius = r, center = Offset(ox, oy))
                        drawCircle(Color(0xFF111111), radius = r, center = Offset(ox, oy), style = Stroke(2.2.dp.toPx()))
                    } else {
                        val star = Path().apply {
                            val pts = 8
                            for (k in 0 until pts) {
                                val ang = (k * PI / 4.0) + sunburstSpin * 0.02
                                val rr = if (k % 2 == 0) r * 1.45f else r * 0.56f
                                val px = ox + (cos(ang) * rr).toFloat()
                                val py = oy + (sin(ang) * rr).toFloat()
                                if (k == 0) moveTo(px, py) else lineTo(px, py)
                            }
                            close()
                        }
                        drawPath(star, col)
                        drawPath(star, Color(0xFF111111), style = Stroke(2.dp.toPx(), join = StrokeJoin.Round))
                    }
                }

                // 1e. Playful Tap-Spark Explosion & 100% Celebratory Confetti Pop!
                val burstT = maxOf(tapBurst.value, finaleConfetti.value)
                if (burstT > 0.01f) {
                    val confettiPalette = listOf(
                        Color(0xFFFF4D9E),
                        Color(0xFF7CD4FF),
                        Color(0xFFFFD84D),
                        Color(0xFFC7B8FF),
                        Color(0xFFFFFBF0),
                        Color(0xFF111111)
                    )
                    val count = if (finaleConfetti.value > 0.01f) 24 else 14
                    for (i in 0 until count) {
                        val ang = (i.toDouble() / count) * 2.0 * PI + (tapCount * 0.45)
                        val spd = (118f + (i % 4) * 44f).dp.toPx()
                        val grav = 110.dp.toPx() * burstT * burstT
                        val px = cx + (cos(ang) * spd * burstT).toFloat()
                        val py = cy + (sin(ang) * spd * burstT).toFloat() + grav
                        val sz = (7.5f + (i % 3) * 3f).dp.toPx() * (1f - burstT * 0.32f)
                        val alpha = (1f - (burstT - 0.58f).coerceAtLeast(0f) * 2.3f).coerceIn(0f, 1f)
                        val cCol = confettiPalette[i % confettiPalette.size]
                        if (i % 2 == 0) {
                            val dPath = Path().apply {
                                moveTo(px, py - sz)
                                lineTo(px + sz * 0.85f, py)
                                lineTo(px, py + sz)
                                lineTo(px - sz * 0.85f, py)
                                close()
                            }
                            drawPath(dPath, cCol.copy(alpha = alpha))
                            drawPath(dPath, Color(0xFF111111).copy(alpha = alpha), style = Stroke(1.8.dp.toPx()))
                        } else {
                            drawCircle(cCol.copy(alpha = alpha), radius = sz * 0.72f, center = Offset(px, py))
                            drawCircle(Color(0xFF111111).copy(alpha = alpha), radius = sz * 0.72f, center = Offset(px, py), style = Stroke(1.8.dp.toPx()))
                        }
                    }
                }
            }

            // LAYER 2: Twin Kinetic Angled Street-Poster Marquee Tapes (Top & Bottom Accent Ribbons)
            val marqueeString = "★ BOUNZE! HI-RES AUDIO  ★  10-BAND STUDIO DSP  ★  VOCAL SYNC  ★  KARAOKE STUDIO  ★  BOUNZE! HI-RES AUDIO  ★  10-BAND STUDIO DSP  "
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 52.dp)
                    .fillMaxWidth()
                    .graphicsLayer { rotationZ = -1.6f; scaleX = 1.06f }
                    .background(Color(0xFF111111))
                    .border(2.dp, Color(0xFFFFFBF0))
                    .padding(vertical = 5.dp)
                    .clipToBounds()
            ) {
                Text(
                    text = marqueeString,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.5.sp,
                        letterSpacing = 1.2.sp
                    ),
                    color = Color(0xFFCCFF00),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.offset(x = (-(tapeScroll * 280f)).dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Brand & Hi-Res Audio Spec Stamp Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.padding(end = 3.dp, bottom = 3.dp)) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = 3.dp, y = 3.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF111111))
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF111111))
                                .border(2.dp, Color(0xFFFFFBF0), RoundedCornerShape(10.dp))
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "★ BOUNZE!",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.sp,
                                    letterSpacing = 1.sp
                                ),
                                color = Color(0xFFCCFF00)
                            )
                        }
                    }

                    Box(modifier = Modifier.padding(end = 3.dp, bottom = 3.dp)) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = 3.dp, y = 3.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF111111))
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFFFFBF0))
                                .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                .padding(horizontal = 11.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "HI-FI 24-BIT · DSP",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.sp,
                                    letterSpacing = 0.6.sp
                                ),
                                color = Color(0xFF111111)
                            )
                        }
                    }
                }

                // ICONIC KINETIC CENTER STAGE: Spinning Vinyl Disc + 9-Bar Spectrum Arch + Free-Bouncing Hero Bounzy + Pop-Art Stickers
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (isCompactPhone) 16.dp else 20.dp),
                    modifier = Modifier
                        .padding(top = 24.dp)
                        .graphicsLayer {
                            scaleX = heroScale.value
                            scaleY = heroScale.value
                            rotationZ = heroRotation.value
                        }
                ) {
                    Box(
                        modifier = Modifier.size(stageBoxSize),
                        contentAlignment = Alignment.Center
                    ) {
                        // Spinning Vinyl Record + 9-Bar Stereo Spectrum Arch right behind Bounzy!
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val c = Offset(size.width * 0.5f, size.height * 0.46f)
                            val vinylR = size.minDimension * 0.42f

                            // Hard Neo-Brutal vinyl drop shadow
                            drawCircle(
                                color = Color(0xFF111111),
                                radius = vinylR,
                                center = Offset(c.x + 7.dp.toPx(), c.y + 7.dp.toPx())
                            )
                            // Glossy obsidian vinyl body
                            drawCircle(color = Color(0xFF161822), radius = vinylR, center = c)
                            drawCircle(color = Color(0xFF111111), radius = vinylR, center = c, style = Stroke(3.2.dp.toPx()))

                            // Spinning groove reflections + neon vinyl sheen arcs
                            rotate(degrees = vinylSpin, pivot = c) {
                                for (g in 1..4) {
                                    val gr = vinylR * (0.48f + g * 0.11f)
                                    drawCircle(
                                        color = Color.White.copy(alpha = 0.14f),
                                        radius = gr,
                                        center = c,
                                        style = Stroke(1.4.dp.toPx())
                                    )
                                }
                                drawArc(
                                    color = Color(0xFF7CD4FF).copy(alpha = 0.48f),
                                    startAngle = -36f,
                                    sweepAngle = 52f,
                                    useCenter = false,
                                    topLeft = Offset(c.x - vinylR * 0.80f, c.y - vinylR * 0.80f),
                                    size = Size(vinylR * 1.60f, vinylR * 1.60f),
                                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = Color(0xFFFF4D9E).copy(alpha = 0.48f),
                                    startAngle = 144f,
                                    sweepAngle = 52f,
                                    useCenter = false,
                                    topLeft = Offset(c.x - vinylR * 0.80f, c.y - vinylR * 0.80f),
                                    size = Size(vinylR * 1.60f, vinylR * 1.60f),
                                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            // Center bright gold/pink vinyl label
                            drawCircle(color = Color(0xFFFFD84D), radius = vinylR * 0.34f, center = c)
                            drawCircle(color = Color(0xFF111111), radius = vinylR * 0.34f, center = c, style = Stroke(2.4.dp.toPx()))

                            // 9-Bar Vibrant Stereo Spectrum Pillars framing the lower stage behind Bounzy
                            val eqBars = 9
                            val barGap = 6.dp.toPx()
                            val totalW = size.width * 0.88f
                            val barW = (totalW - barGap * (eqBars - 1)) / eqBars
                            val startX = (size.width - totalW) / 2f
                            val baseY = size.height * 0.92f
                            val barCols = listOf(
                                Color(0xFFFF4D9E),
                                Color(0xFF7CD4FF),
                                Color(0xFFFFD84D),
                                Color(0xFFC7B8FF),
                                Color(0xFFFFFBF0),
                                Color(0xFFC7B8FF),
                                Color(0xFFFFD84D),
                                Color(0xFF7CD4FF),
                                Color(0xFFFF4D9E)
                            )
                            for (b in 0 until eqBars) {
                                val distFromCenter = abs(b - 4)
                                val archBias = 1.05f - distFromCenter * 0.11f
                                val wave = abs(sin(beatPhase * 2 * PI + b * 0.78)).toFloat()
                                val barH = (20.dp.toPx() + wave * 54.dp.toPx()) * archBias
                                val bx = startX + b * (barW + barGap)
                                val corner = CornerRadius(barW * 0.35f, barW * 0.35f)
                                drawRoundRect(
                                    color = Color(0xFF111111),
                                    topLeft = Offset(bx + 2.5.dp.toPx(), baseY - barH + 2.5.dp.toPx()),
                                    size = Size(barW, barH),
                                    cornerRadius = corner
                                )
                                drawRoundRect(
                                    color = barCols[b % barCols.size],
                                    topLeft = Offset(bx, baseY - barH),
                                    size = Size(barW, barH),
                                    cornerRadius = corner
                                )
                                drawRoundRect(
                                    color = Color(0xFF111111),
                                    topLeft = Offset(bx, baseY - barH),
                                    size = Size(barW, barH),
                                    cornerRadius = corner,
                                    style = Stroke(2.dp.toPx())
                                )
                                // Crisp peak-hold floating LED cap above each bar!
                                val capY = baseY - barH - 8.dp.toPx()
                                drawRoundRect(
                                    color = Color(0xFF111111),
                                    topLeft = Offset(bx, capY),
                                    size = Size(barW, 4.5.dp.toPx()),
                                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                )
                            }
                        }

                        // Dynamic Elastic Ground Shadow beneath Bounzy
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 12.dp)
                                .width(136.dp)
                                .height(16.dp)
                                .graphicsLayer {
                                    scaleX = groundShadowScale
                                    scaleY = groundShadowScale
                                }
                                .clip(CircleShape)
                                .background(Color(0xFF111111).copy(alpha = 0.30f))
                        )

                        // GIANT FREE-BOUNCING INTERACTIVE HERO BOUNZY (Tap Bounzy for a Spin + Confetti Pop!)
                        Box(
                            modifier = Modifier
                                .offset(y = (mascotHopDp * 1.15f + tapHop.value).dp)
                                .graphicsLayer {
                                    scaleX = squashX
                                    scaleY = squashY
                                    rotationZ = tapSpin.value
                                }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { triggerPlayfulBounce() }
                                )
                        ) {
                            val splashMood = when {
                                tapBurst.value > 0.05f -> BounzyMood.CELEBRATE
                                progress.value < 0.28f -> BounzyMood.WAVE_GREETING
                                progress.value < 0.56f -> BounzyMood.DANCING_GROOVE
                                progress.value < 0.84f -> BounzyMood.UPBEAT_PARTY_JUMP
                                else -> BounzyMood.FIREWORKS_FINALE
                            }
                            BounzeMascotCanvas(
                                mood = splashMood,
                                accentColor = Color(0xFFFFFBF0),
                                secondaryColor = Color(0xFFFF4D9E),
                                forceLightRim = false,
                                stableBodyColor = true,
                                modifier = Modifier.size(
                                    when {
                                        isTabletSplash -> 262.dp
                                        isCompactPhone -> 198.dp
                                        else -> 226.dp
                                    }
                                )
                            )
                        }

                        // Vibrant Comic Speech Callout ("HEY!" -> "VIBE!" -> "BOUNZE!" or playful tap easter eggs!)
                        val popCallout = when {
                            tapCount >= 4 -> "PARTY!!"
                            tapCount == 3 -> "WOAH!!"
                            tapCount == 2 -> "SPIN!!"
                            tapCount == 1 -> "BOING!"
                            progress.value < 0.34f -> "HEY!"
                            progress.value < 0.72f -> "VIBE!"
                            else -> "BOUNZE!"
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 4.dp, y = 4.dp)
                                .graphicsLayer {
                                    rotationZ = 9f + stickerTilt * 0.5f
                                    scaleX = 0.96f + liveBeatPulse * 0.14f
                                    scaleY = 0.96f + liveBeatPulse * 0.14f
                                }
                                .padding(end = 3.dp, bottom = 3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .offset(x = 3.dp, y = 3.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF111111))
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFFFFD84D))
                                    .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = popCallout,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 12.5.sp,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = Color(0xFF111111)
                                )
                            }
                        }

                        // Top-Left Electric Cyan Starburst Stamp
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .offset(x = (-4).dp, y = 14.dp + (cos(beatPhase * 2 * PI) * 5.5f).toFloat().dp)
                                .graphicsLayer { rotationZ = -14f + stickerTilt * 0.6f }
                        ) {
                            NeoBrutalCartoonSticker(
                                kind = BrutalStickerKind.STARBURST,
                                size = 44.dp,
                                primaryColor = Color(0xFF7CD4FF),
                                rotationDeg = -10f
                            )
                        }

                        // Playful Bottom-Right Floating Cyan Music Note Medallion (Juggling pair!)
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .offset(x = 6.dp, y = (-16).dp + (cos(beatPhase * 2 * PI + 1.2) * 8f).toFloat().dp)
                                .graphicsLayer { rotationZ = 12f + stickerTilt * 0.5f }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .offset(x = 3.dp, y = 3.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF111111))
                            )
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF7CD4FF))
                                    .border(2.4.dp, Color(0xFF111111), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                NeoBrutalVectorMusicNote(
                                    size = 20.dp,
                                    fillColor = Color(0xFFFFD84D),
                                    inkColor = Color(0xFF111111)
                                )
                            }
                        }

                        // Playful Bottom-Left Bouncing Vector Music Note Medallion
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .offset(x = (-4).dp, y = (-8).dp + (sin(beatPhase * 2 * PI) * 7f).toFloat().dp)
                                .graphicsLayer { rotationZ = -10f - stickerTilt * 0.45f }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .offset(x = 3.dp, y = 3.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF111111))
                            )
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFF4D9E))
                                    .border(2.6.dp, Color(0xFF111111), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                NeoBrutalVectorMusicNote(
                                    size = 24.dp,
                                    fillColor = Color(0xFFCCFF00),
                                    inkColor = Color(0xFF111111)
                                )
                            }
                        }
                    }

                    // Staggered Multi-Color Pop-Art Kinetic Wordmark: B O U N Z E !
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(if (isCompactPhone) 4.dp else 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val tileColors = listOf(
                            Color(0xFF111111),
                            Color(0xFFFF4D9E),
                            Color(0xFF111111),
                            Color(0xFF7CD4FF),
                            Color(0xFF111111),
                            Color(0xFFFFD84D),
                            Color(0xFFFFFBF0)
                        )
                        val textColors = listOf(
                            Color(0xFFCCFF00),
                            Color(0xFF111111),
                            Color(0xFFCCFF00),
                            Color(0xFF111111),
                            Color(0xFFCCFF00),
                            Color(0xFF111111),
                            Color(0xFFFF4D9E)
                        )
                        letters.forEachIndexed { idx, ch ->
                            val waveY = (sin((beatPhase * 2 * PI) + idx * 0.72) * 5.5f).toFloat()
                            val tilt = if (idx % 2 == 0) -2.5f else 2.5f
                            Box(
                                modifier = Modifier
                                    .offset(y = waveY.dp)
                                    .graphicsLayer {
                                        val s = letterScales[idx].value
                                        scaleX = s
                                        scaleY = s
                                        rotationZ = tilt + sin((beatPhase * 2 * PI) + idx).toFloat() * 2.5f
                                    }
                                    .padding(end = 2.dp, bottom = 3.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = letterW, height = letterH)
                                        .offset(x = 3.5.dp, y = 3.5.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF111111))
                                )
                                Box(
                                    modifier = Modifier
                                        .size(width = letterW, height = letterH)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(tileColors[idx])
                                        .border(
                                            width = 2.5.dp,
                                            color = if (tileColors[idx] == Color(0xFF111111)) Color(0xFFFFFBF0) else Color(0xFF111111),
                                            shape = RoundedCornerShape(10.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = ch,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = tokens.displayFont,
                                            fontWeight = FontWeight.Black,
                                            fontSize = if (isCompactPhone) 22.sp else 25.sp
                                        ),
                                        color = textColors[idx]
                                    )
                                }
                            }
                        }
                    }

                    // Crisp Tagline Stamp Pill
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFF111111))
                            .padding(horizontal = 14.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "FEEL EVERY BEAT · HEAR EVERY WORD",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.5.sp,
                                letterSpacing = 1.1.sp
                            ),
                            color = Color(0xFFFFFBF0),
                            maxLines = 1
                        )
                    }
                }

                // Bottom Tactile Analog VU-Meter Boot Console
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp
                            ),
                            color = Color(0xFF111111),
                            maxLines = 1
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF111111))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${(progress.value * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.sp
                                ),
                                color = Color(0xFFCCFF00)
                            )
                        }
                    }

                    Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = 4.dp, y = 4.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF111111))
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(26.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF111111))
                                .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            val segments = 16
                            val litCount = (progress.value * segments).toInt().coerceIn(0, segments)
                            for (s in 0 until segments) {
                                val lit = s < litCount
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(
                                            when {
                                                !lit -> Color(0xFF282B36)
                                                s >= segments - 3 -> Color(0xFFFF4D9E)
                                                s >= segments - 6 -> Color(0xFFFFD84D)
                                                s >= segments - 10 -> Color(0xFF7CD4FF)
                                                else -> Color(0xFFCCFF00)
                                            }
                                        )
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }
            }
        }
    }
}

/**
 * Creator Signature Card for Settings and Studio Hub.
 */
@Composable
fun BounzeCreatorSignatureCard(modifier: Modifier = Modifier) {
    val tokens = LocalOrngTokens.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(end = 4.dp, bottom = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 4.dp, y = 4.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF111111))
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFFFFD84D))
                .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NeoBrutalWinkingMascot(size = 48.dp, isWinking = true, beatPulse = 0.28f)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "MADE BY MATTHEW CORPUZ",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.6.sp
                    ),
                    color = Color(0xFF111111)
                )
                Text(
                    text = "BOUNZE! STUDIO",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color(0xFF282433)
                )
            }
            NeoBrutalCartoonSticker(
                kind = BrutalStickerKind.STARBURST,
                size = 34.dp,
                primaryColor = Color(0xFFCCFF00),
                rotationDeg = 10f
            )
        }
    }
}
