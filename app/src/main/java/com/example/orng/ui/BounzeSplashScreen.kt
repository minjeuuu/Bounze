package com.example.orng.ui

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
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
    val progress = remember { Animatable(0f) }
    val heroScale = remember { Animatable(0.42f) }
    val heroRotation = remember { Animatable(-14f) }
    var statusLabel by remember { mutableStateOf("BOOTING NATIVE AUDIO ENGINE...") }
    var isWinking by remember { mutableStateOf(false) }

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
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "grid_scroll"
    )

    val ringExpand by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1150, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_expand"
    )

    val starSpin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "star_spin"
    )

    val stickerTilt by inf.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sticker_tilt"
    )

    val arc = abs(sin(beatPhase * PI)).toFloat()
    val mascotHopDp = -28f * arc
    val squashX = 1f + (1f - arc) * 0.16f - arc * 0.06f
    val squashY = 1f - (1f - arc) * 0.15f + arc * 0.10f
    val groundShadowScale = 0.56f + (1f - arc) * 0.44f
    val liveBeatPulse = (1f - arc).coerceIn(0.18f, 1f)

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
            delay(540L)
            isWinking = true
            delay(760L)
            isWinking = false
            delay(520L)
            isWinking = true
        }

        launch {
            delay(160L)
            letterScales.forEachIndexed { idx, anim ->
                launch {
                    delay(idx * 60L)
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

        progress.animateTo(0.24f, tween(580, easing = FastOutSlowInEasing))
        statusLabel = "WAKING UP BOUNZY..."
        progress.animateTo(0.54f, tween(680, easing = FastOutSlowInEasing))
        statusLabel = "SPINNING UP HI-RES DECKS..."
        progress.animateTo(0.84f, tween(680, easing = FastOutSlowInEasing))
        statusLabel = "TUNING 10-BAND STUDIO DSP..."
        progress.animateTo(1f, tween(460, easing = FastOutSlowInEasing))
        statusLabel = "LET'S BOUNZE!"
        delay(540L)
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        exit = slideOutVertically(tween(380, easing = FastOutSlowInEasing)) { -it } + fadeOut(tween(280))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFCCFF00)),
            contentAlignment = Alignment.Center
        ) {
            // Super-Fun Kinetic Acid-Lime (#CCFF00) Neo-Brutalist Playground Backdrop (ZERO spinning vinyl circle!)
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Scrolling comic halftone print-zine dots
                val step = 28.dp.toPx()
                val shift = gridScroll * step
                var y = -step + shift
                while (y < size.height + step) {
                    var x = -step + shift
                    while (x < size.width + step) {
                        drawCircle(
                            color = Color(0x22111111),
                            radius = 1.9.dp.toPx(),
                            center = Offset(x, y)
                        )
                        x += step
                    }
                    y += step
                }

                // Playful rhythmic floating Neo-Brutalist confetti shapes & comic sparkles bobbing to the beat!
                val confettiSpecs = listOf(
                    Triple(0.11f, 0.19f, Color(0xFFFF4D9E)),
                    Triple(0.88f, 0.17f, Color(0xFF7CD4FF)),
                    Triple(0.14f, 0.45f, Color(0xFFFFD84D)),
                    Triple(0.89f, 0.43f, Color(0xFFC7B8FF)),
                    Triple(0.10f, 0.72f, Color(0xFF7CD4FF)),
                    Triple(0.88f, 0.70f, Color(0xFFFF4D9E)),
                    Triple(0.24f, 0.14f, Color(0xFFFFFBF0)),
                    Triple(0.76f, 0.76f, Color(0xFFFFD84D))
                )
                confettiSpecs.forEachIndexed { idx, (fx, fy, col) ->
                    val bob = sin(beatPhase * 2 * PI + idx * 1.15).toFloat() * 10.dp.toPx()
                    val cx = size.width * fx
                    val cy = size.height * fy + bob
                    val r = (if (idx % 2 == 0) 9.dp else 7.dp).toPx()
                    when (idx % 3) {
                        0 -> {
                            // Bouncing Neo-Brutal circle dot with hard ink ring
                            drawCircle(Color(0xFF111111), radius = r, center = Offset(cx + 2.dp.toPx(), cy + 2.dp.toPx()))
                            drawCircle(col, radius = r, center = Offset(cx, cy))
                            drawCircle(Color(0xFF111111), radius = r, center = Offset(cx, cy), style = Stroke(2.dp.toPx()))
                        }
                        1 -> {
                            // Playful tilted Neo-Brutal diamond sparkle
                            val dPath = Path().apply {
                                moveTo(cx, cy - r * 1.25f)
                                lineTo(cx + r * 1.05f, cy)
                                lineTo(cx, cy + r * 1.25f)
                                lineTo(cx - r * 1.05f, cy)
                                close()
                            }
                            drawPath(dPath, col)
                            drawPath(dPath, Color(0xFF111111), style = Stroke(2.dp.toPx()))
                        }
                        else -> {
                            // Playful squiggle pill
                            drawRoundRect(
                                color = Color(0xFF111111),
                                topLeft = Offset(cx - r + 2.dp.toPx(), cy - r * 0.45f + 2.dp.toPx()),
                                size = Size(r * 2f, r * 0.9f),
                                cornerRadius = CornerRadius(r, r)
                            )
                            drawRoundRect(
                                color = col,
                                topLeft = Offset(cx - r, cy - r * 0.45f),
                                size = Size(r * 2f, r * 0.9f),
                                cornerRadius = CornerRadius(r, r)
                            )
                            drawRoundRect(
                                color = Color(0xFF111111),
                                topLeft = Offset(cx - r, cy - r * 0.45f),
                                size = Size(r * 2f, r * 0.9f),
                                cornerRadius = CornerRadius(r, r),
                                style = Stroke(2.dp.toPx())
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Playful Top Studio Spec Strip + Live Pop Pills
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(Color(0xFF111111))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "BOUNZE! STUDIO // 24-BIT",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.sp,
                                    letterSpacing = 0.6.sp
                                ),
                                color = Color(0xFFCCFF00)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(Color(0xFFFF9DE2))
                                .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "64-BIT DSP",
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
                    // Playful multi-color Neo-Brutal accent rail (clean, zero hazard clutter!)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(4.dp))
                    ) {
                        Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFF111111)))
                        Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFFFF4D9E)))
                        Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFF7CD4FF)))
                        Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFFFFD84D)))
                        Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFFFFFBF0)))
                    }
                }

                // SUPER-FUN FRAMELESS CENTER HERO STAGE: Giant Free-Bouncing Bounzy + Dancing Candy EQ Stage!
                // (ZERO boring square box frame, ZERO spinning vinyl circle!)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.graphicsLayer {
                        scaleX = heroScale.value
                        scaleY = heroScale.value
                        rotationZ = heroRotation.value
                    }
                ) {
                    Box(
                        modifier = Modifier.size(264.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        // Playful Live Dancing Candy-Color Neo-Brutal Soundwave Bars & Comic Action Burst behind Free-Bouncing Bounzy!
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cx = size.width / 2f
                            val cy = size.height * 0.54f
                            // Crisp comic beat-burst lines radiating softly when Bounzy hops!
                            val burstScale = 0.78f + liveBeatPulse * 0.24f
                            val rayCols = listOf(Color(0xFF111111), Color(0xFFFF4D9E), Color(0xFF7CD4FF), Color(0xFFFFFBF0))
                            for (r in 0 until 12) {
                                val ang = (r * 30.0 * PI / 180.0).toFloat()
                                val r0 = size.minDimension * 0.34f * burstScale
                                val r1 = size.minDimension * (if (r % 2 == 0) 0.48f else 0.42f) * burstScale
                                drawLine(
                                    color = rayCols[r % rayCols.size],
                                    start = Offset(cx + cos(ang) * r0, cy + sin(ang) * r0),
                                    end = Offset(cx + cos(ang) * r1, cy + sin(ang) * r1),
                                    strokeWidth = (if (r % 2 == 0) 3.4.dp else 2.4.dp).toPx(),
                                    cap = StrokeCap.Round
                                )
                            }

                            // Bouncing Candy-Color EQ Pillars rising right behind Bounzy's feet (frameless stage!)
                            val eqBars = 7
                            val barGap = 8.dp.toPx()
                            val totalW = size.width * 0.78f
                            val barW = (totalW - barGap * (eqBars - 1)) / eqBars
                            val startX = (size.width - totalW) / 2f
                            val baseY = size.height * 0.88f
                            val barCols = listOf(
                                Color(0xFFFF4D9E),
                                Color(0xFF7CD4FF),
                                Color(0xFFFFD84D),
                                Color(0xFFFFFBF0),
                                Color(0xFFC7B8FF),
                                Color(0xFF7CD4FF),
                                Color(0xFFFF4D9E)
                            )
                            for (b in 0 until eqBars) {
                                val wave = abs(sin(beatPhase * 2 * PI + b * 0.85)).toFloat()
                                val barH = (26.dp.toPx() + wave * 54.dp.toPx())
                                val bx = startX + b * (barW + barGap)
                                drawRoundRect(
                                    color = Color(0xFF111111),
                                    topLeft = Offset(bx + 3.dp.toPx(), baseY - barH + 3.dp.toPx()),
                                    size = Size(barW, barH),
                                    cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                                )
                                drawRoundRect(
                                    color = barCols[b % barCols.size],
                                    topLeft = Offset(bx, baseY - barH),
                                    size = Size(barW, barH),
                                    cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                                )
                                drawRoundRect(
                                    color = Color(0xFF111111),
                                    topLeft = Offset(bx, baseY - barH),
                                    size = Size(barW, barH),
                                    cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                                    style = Stroke(2.2.dp.toPx())
                                )
                            }
                        }

                        // Dynamic Elastic Ground Shadow directly beneath Free-Bouncing Bounzy!
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 14.dp)
                                .width(126.dp)
                                .height(16.dp)
                                .graphicsLayer {
                                    scaleX = groundShadowScale
                                    scaleY = groundShadowScale
                                }
                                .clip(CircleShape)
                                .background(Color(0xFF111111).copy(alpha = 0.28f))
                        )

                        // GIANT FRAMELESS Full-Body Bounzy Bouncing Freely & Cycling Through 4 Joyful Moods!
                        Box(
                            modifier = Modifier
                                .offset(y = (mascotHopDp * 1.15f).dp)
                                .graphicsLayer {
                                    scaleX = squashX
                                    scaleY = squashY
                                }
                        ) {
                            val splashMood = when {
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
                                modifier = Modifier.size(214.dp)
                            )
                        }

                        // Playful Top-Right Comic Speech Pop ("HEY!" -> "VIBE!" -> "GO!!")
                        val popCallout = when {
                            progress.value < 0.34f -> "HEY!"
                            progress.value < 0.70f -> "VIBE!"
                            else -> "GO!!"
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 2.dp, y = 4.dp)
                                .graphicsLayer {
                                    rotationZ = 9f + stickerTilt * 0.5f
                                    scaleX = 0.96f + liveBeatPulse * 0.14f
                                    scaleY = 0.96f + liveBeatPulse * 0.14f
                                }
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFFFD84D))
                                .border(2.8.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                .padding(horizontal = 11.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = popCallout,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 12.sp,
                                    letterSpacing = 0.8.sp
                                ),
                                color = Color(0xFF111111)
                            )
                        }

                        // Playful Bottom-Left Bouncing Vector Music Note Medallion
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .offset(x = (-2).dp, y = (-8).dp + (sin(beatPhase * 2 * PI) * 7.5f).toFloat().dp)
                                .graphicsLayer { rotationZ = -11f - stickerTilt * 0.45f }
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

                    // Staggered Kinetic Wordmark: B O U N Z E !
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val tileColors = listOf(
                            Color(0xFF111111),
                            Color(0xFF111111),
                            Color(0xFF111111),
                            Color(0xFF111111),
                            Color(0xFF111111),
                            Color(0xFF111111),
                            Color(0xFFFFFBF0)
                        )
                        letters.forEachIndexed { idx, ch ->
                            val waveY = (sin((beatPhase * 2 * PI) + idx * 0.65) * 4.5f).toFloat()
                            val isBang = idx == letters.lastIndex
                            Box(
                                modifier = Modifier
                                    .offset(y = waveY.dp)
                                    .graphicsLayer {
                                        val s = letterScales[idx].value
                                        scaleX = s
                                        scaleY = s
                                    }
                                    .padding(end = 2.dp, bottom = 3.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 38.dp, height = 46.dp)
                                        .offset(x = 3.dp, y = 3.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF111111))
                                )
                                Box(
                                    modifier = Modifier
                                        .size(width = 38.dp, height = 46.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(tileColors[idx])
                                        .border(
                                            width = 2.4.dp,
                                            color = if (isBang) Color(0xFF111111) else Color(0xFFFFFBF0),
                                            shape = RoundedCornerShape(10.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = ch,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = tokens.displayFont,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 24.sp
                                        ),
                                        color = if (isBang) Color(0xFF111111) else Color(0xFFCCFF00)
                                    )
                                }
                            }
                        }
                    }

                    // Live Dancing 15-Bar Neo-Brutal Ink Spectrum VU Meter
                    Canvas(
                        modifier = Modifier
                            .width(220.dp)
                            .height(32.dp)
                    ) {
                        val barCount = 15
                        val gap = 4.dp.toPx()
                        val barW = (size.width - gap * (barCount - 1)) / barCount
                        for (i in 0 until barCount) {
                            val hFrac = (0.22f + 0.74f * abs(sin(beatPhase * 2 * PI + i * 0.58))).toFloat()
                            val h = size.height * hFrac
                            val x = i * (barW + gap)
                            drawRoundRect(
                                color = if (i % 3 == 0) Color(0xFF111111) else Color(0xFF1E202B),
                                topLeft = Offset(x, size.height - h),
                                size = Size(barW, h),
                                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                            )
                            val capY = (size.height - h - 4.dp.toPx()).coerceAtLeast(0f)
                            drawRoundRect(
                                color = if (i % 2 == 0) Color(0xFFFF4D9E) else Color(0xFF7CD4FF),
                                topLeft = Offset(x, capY),
                                size = Size(barW, 2.5.dp.toPx()),
                                cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                            )
                        }
                    }
                }

                // Bottom Mechanical Segmented Boot Bar
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                fontWeight = FontWeight.Black
                            ),
                            color = Color(0xFF111111)
                        )
                        Text(
                            text = "${(progress.value * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = Color(0xFF111111)
                        )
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
                                .height(24.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF111111))
                                .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                .padding(horizontal = 4.dp, vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            val segments = 14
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
                                                lit && s >= segments - 2 -> Color(0xFFFFFBF0)
                                                lit -> Color(0xFFCCFF00)
                                                else -> Color(0xFF282B36)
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
