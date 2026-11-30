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
 * Crisp Neo-Brutalist Winking Mascot composable used across Splash, Settings & Empty States.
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
        val strokeW = (w * 0.042f).coerceAtLeast(3f)
        val earBump = beatPulse.coerceIn(0f, 1f) * (w * 0.028f)

        // Headphone Arch
        drawArc(
            color = Color(0xFF111111),
            startAngle = 185f,
            sweepAngle = 170f,
            useCenter = false,
            topLeft = Offset(w * 0.12f, h * 0.08f),
            size = Size(w * 0.76f, h * 0.62f),
            style = Stroke(width = strokeW * 1.45f, cap = StrokeCap.Round)
        )

        // Left Earcup (Hot Pink, pulsing on beat)
        drawRoundRect(
            color = Color(0xFFFF4D9E),
            topLeft = Offset(w * 0.04f - earBump, h * 0.36f),
            size = Size(w * 0.14f + earBump, h * 0.28f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
        )
        drawRoundRect(
            color = Color(0xFF111111),
            topLeft = Offset(w * 0.04f - earBump, h * 0.36f),
            size = Size(w * 0.14f + earBump, h * 0.28f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
            style = Stroke(width = strokeW)
        )

        // Right Earcup (Sky Cyan, pulsing on beat)
        drawRoundRect(
            color = Color(0xFF7CD4FF),
            topLeft = Offset(w * 0.82f, h * 0.36f),
            size = Size(w * 0.14f + earBump, h * 0.28f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
        )
        drawRoundRect(
            color = Color(0xFF111111),
            topLeft = Offset(w * 0.82f, h * 0.36f),
            size = Size(w * 0.14f + earBump, h * 0.28f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
            style = Stroke(width = strokeW)
        )

        // Hard Offset Shadow for Face Plate
        drawRoundRect(
            color = Color(0xFF111111),
            topLeft = Offset(w * 0.19f, h * 0.25f),
            size = Size(w * 0.68f, h * 0.62f),
            cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
        )

        // Main Cream Face Plate
        drawRoundRect(
            color = Color(0xFFFFFBF0),
            topLeft = Offset(w * 0.14f, h * 0.20f),
            size = Size(w * 0.68f, h * 0.62f),
            cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
        )
        drawRoundRect(
            color = Color(0xFF111111),
            topLeft = Offset(w * 0.14f, h * 0.20f),
            size = Size(w * 0.68f, h * 0.62f),
            cornerRadius = CornerRadius(w * 0.18f, w * 0.18f),
            style = Stroke(width = strokeW * 1.15f)
        )

        // Left Open Eye + Specular Highlight
        drawCircle(
            color = Color(0xFF111111),
            radius = w * 0.056f,
            center = Offset(w * 0.35f, h * 0.46f)
        )
        drawCircle(
            color = Color.White,
            radius = w * 0.02f,
            center = Offset(w * 0.368f, h * 0.44f)
        )

        // Right Eye: Winking Chevron (>) or Open Eye
        if (isWinking) {
            val winkPath = Path().apply {
                moveTo(w * 0.56f, h * 0.41f)
                lineTo(w * 0.66f, h * 0.46f)
                lineTo(w * 0.56f, h * 0.51f)
            }
            drawPath(
                path = winkPath,
                color = Color(0xFF111111),
                style = Stroke(width = strokeW * 1.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        } else {
            drawCircle(
                color = Color(0xFF111111),
                radius = w * 0.056f,
                center = Offset(w * 0.61f, h * 0.46f)
            )
            drawCircle(
                color = Color.White,
                radius = w * 0.02f,
                center = Offset(w * 0.628f, h * 0.44f)
            )
        }

        // Cheek Blush
        drawCircle(
            color = Color(0xFFFF9DE2),
            radius = w * 0.04f,
            center = Offset(w * 0.27f, h * 0.56f)
        )
        drawCircle(
            color = Color(0xFFFF9DE2),
            radius = w * 0.036f,
            center = Offset(w * 0.69f, h * 0.56f)
        )

        // Bold Grin
        val smile = Path().apply {
            moveTo(w * 0.36f, h * 0.61f)
            quadraticTo(w * 0.48f, h * 0.73f, w * 0.60f, h * 0.61f)
        }
        drawPath(
            path = smile,
            color = Color(0xFF111111),
            style = Stroke(width = strokeW * 1.1f, cap = StrokeCap.Round)
        )
    }
}

/**
 * Custom Canvas-drawn Neo-Brutalist beamed eighth-note (zero plain text "♪" glyph).
 */
@Composable
private fun NeoBrutalVectorMusicNote(
    size: Dp = 20.dp,
    tint: Color = Color(0xFF111111),
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = (w * 0.13f).coerceAtLeast(2.2f)

        // Left & right noteheads (tilted ovals)
        drawOval(
            color = tint,
            topLeft = Offset(w * 0.08f, h * 0.68f),
            size = Size(w * 0.34f, h * 0.25f)
        )
        drawOval(
            color = tint,
            topLeft = Offset(w * 0.54f, h * 0.60f),
            size = Size(w * 0.34f, h * 0.25f)
        )

        // Stems
        drawLine(
            color = tint,
            start = Offset(w * 0.38f, h * 0.78f),
            end = Offset(w * 0.38f, h * 0.22f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.84f, h * 0.70f),
            end = Offset(w * 0.84f, h * 0.14f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )

        // Bold angled top beam
        val beam = Path().apply {
            moveTo(w * 0.35f, h * 0.22f)
            lineTo(w * 0.87f, h * 0.13f)
            lineTo(w * 0.87f, h * 0.27f)
            lineTo(w * 0.35f, h * 0.36f)
            close()
        }
        drawPath(beam, color = tint)
    }
}

@Composable
fun BounzeSplashScreen(
    visible: Boolean,
    onFinished: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val progress = remember { Animatable(0f) }
    val heroScale = remember { Animatable(0.46f) }
    val heroRotation = remember { Animatable(-12f) }
    var statusLabel by remember { mutableStateOf("BOOTING AUDIO ENGINE...") }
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
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_expand"
    )

    val starSpin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "star_spin"
    )

    val stickerTilt by inf.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 740, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sticker_tilt"
    )

    val arc = abs(sin(beatPhase * PI)).toFloat()
    val mascotHopDp = -26f * arc
    val squashX = 1f + (1f - arc) * 0.16f - arc * 0.06f
    val squashY = 1f - (1f - arc) * 0.15f + arc * 0.10f
    val groundShadowScale = 0.58f + (1f - arc) * 0.42f
    val liveBeatPulse = (1f - arc).coerceIn(0.15f, 1f)

    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect

        // Mascot entrance pop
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

        // Playful wink choreography
        launch {
            delay(500L)
            isWinking = true
            delay(680L)
            isWinking = false
            delay(480L)
            isWinking = true
        }

        // Staggered spring pop for each letter in BOUNZE!
        launch {
            delay(150L)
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

        // Extended smooth boot progression (~2.7s total)
        progress.animateTo(0.26f, tween(560, easing = FastOutSlowInEasing))
        statusLabel = "MOUNTING MUSIC LIBRARY..."
        progress.animateTo(0.58f, tween(640, easing = FastOutSlowInEasing))
        statusLabel = "CALIBRATING VISUALIZERS..."
        progress.animateTo(0.88f, tween(620, easing = FastOutSlowInEasing))
        statusLabel = "READY TO BOUNZE!"
        progress.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        delay(480L)
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        exit = slideOutVertically(tween(380, easing = FastOutSlowInEasing)) { -it } + fadeOut(tween(280))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFCCFF00))
        ) {
            // Animated Diagonal Dot-Grid + Expanding Beat Rings
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 26.dp.toPx()
                val shift = gridScroll * step
                var y = -step + shift
                while (y < size.height + step) {
                    var x = -step + shift
                    while (x < size.width + step) {
                        drawCircle(
                            color = Color(0x28111111),
                            radius = 2.2.dp.toPx(),
                            center = Offset(x, y)
                        )
                        x += step
                    }
                    y += step
                }

                val center = Offset(size.width * 0.5f, size.height * 0.44f)
                val maxR = size.minDimension * 0.56f
                for (i in 0..1) {
                    val phase = (ringExpand + i * 0.5f) % 1f
                    val radius = size.minDimension * 0.18f + phase * maxR
                    val alpha = (1f - phase) * 0.42f
                    drawCircle(
                        color = Color(0xFF111111).copy(alpha = alpha),
                        radius = radius,
                        center = center,
                        style = Stroke(width = 3.dp.toPx())
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Spec Badges (no "LOSSLESS")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF111111))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "HI-RES // 24-BIT",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp
                            ),
                            color = Color(0xFFCCFF00)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFFF9DE2))
                            .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "64-BIT DSP",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp
                            ),
                            color = Color(0xFF111111)
                        )
                    }
                }

                // Center Hero Mascot Arena + Staggered Kinetic Wordmark
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(22.dp),
                    modifier = Modifier.graphicsLayer {
                        scaleX = heroScale.value
                        scaleY = heroScale.value
                        rotationZ = heroRotation.value
                    }
                ) {
                    Box(
                        modifier = Modifier.size(226.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        // Subtle spinning Neo-Brutalist starburst behind the frame
                        Canvas(
                            modifier = Modifier
                                .size(222.dp)
                                .graphicsLayer { rotationZ = starSpin }
                        ) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val outerR = size.minDimension * 0.49f
                            val innerR = size.minDimension * 0.40f
                            val path = Path()
                            val pts = 14
                            for (i in 0 until pts * 2) {
                                val ang = (i * PI / pts).toFloat()
                                val r = if (i % 2 == 0) outerR else innerR
                                val px = cx + cos(ang) * r
                                val py = cy + sin(ang) * r
                                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                            }
                            path.close()
                            drawPath(path, Color(0xFFFFD84D))
                            drawPath(path, Color(0xFF111111), style = Stroke(2.4.dp.toPx()))
                        }

                        // Hard Offset Shadow for Hero Card
                        Box(
                            modifier = Modifier
                                .size(186.dp)
                                .offset(x = 9.dp, y = 9.dp)
                                .clip(RoundedCornerShape(36.dp))
                                .background(Color(0xFF111111))
                        )

                        // Cream Hero Mascot Stage
                        Box(
                            modifier = Modifier
                                .size(186.dp)
                                .clip(RoundedCornerShape(36.dp))
                                .background(Color(0xFFFFFBF0))
                                .border(3.8.dp, Color(0xFF111111), RoundedCornerShape(36.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 22.dp)
                                    .width(82.dp)
                                    .height(14.dp)
                                    .graphicsLayer {
                                        scaleX = groundShadowScale
                                        scaleY = groundShadowScale
                                    }
                                    .clip(CircleShape)
                                    .background(Color(0xFF111111).copy(alpha = 0.22f))
                            )

                            Box(
                                modifier = Modifier
                                    .offset(y = mascotHopDp.dp)
                                    .graphicsLayer {
                                        scaleX = squashX
                                        scaleY = squashY
                                    }
                            ) {
                                NeoBrutalWinkingMascot(
                                    size = 132.dp,
                                    isWinking = isWinking,
                                    beatPulse = liveBeatPulse
                                )
                            }
                        }

                        // Floating Top-Right Tilted Stamp
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = (-2).dp, y = 4.dp)
                                .graphicsLayer { rotationZ = stickerTilt }
                                .clip(RoundedCornerShape(9.dp))
                                .background(Color(0xFFFFD84D))
                                .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "HI-FI",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.5.sp
                                ),
                                color = Color(0xFF111111)
                            )
                        }

                        // Floating Bottom-Left Vector Music Note Badge (zero plain text glyph)
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .offset(x = 2.dp, y = (-8).dp + (sin(beatPhase * 2 * PI) * 5f).toFloat().dp)
                                .graphicsLayer { rotationZ = -stickerTilt }
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF7CD4FF))
                                .border(2.6.dp, Color(0xFF111111), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            NeoBrutalVectorMusicNote(size = 20.dp, tint = Color(0xFF111111))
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
                            Color(0xFFFF4D9E)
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
                                        .border(2.4.dp, if (isBang) Color(0xFF111111) else Color(0xFFFFFBF0), RoundedCornerShape(10.dp)),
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

                    // Live Dancing Mini EQ Bars
                    Canvas(
                        modifier = Modifier
                            .width(156.dp)
                            .height(26.dp)
                    ) {
                        val barCount = 9
                        val gap = 6.dp.toPx()
                        val barW = (size.width - gap * (barCount - 1)) / barCount
                        for (i in 0 until barCount) {
                            val hFrac = (0.25f + 0.75f * abs(sin(beatPhase * 2 * PI + i * 0.72))).toFloat()
                            val h = size.height * hFrac
                            val x = i * (barW + gap)
                            drawRoundRect(
                                color = Color(0xFF111111),
                                topLeft = Offset(x, size.height - h),
                                size = Size(barW, h),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                        }
                    }
                }

                // Bottom Mechanical Segmented Boot Bar (clean, no creator credit in splash)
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
                                .height(22.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFFFFBF0))
                                .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                .padding(horizontal = 4.dp, vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            val segments = 12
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
                                                lit && s >= segments - 2 -> Color(0xFFFF4D9E)
                                                lit -> Color(0xFF111111)
                                                else -> Color(0xFFE5DFCE)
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
            NeoBrutalWinkingMascot(size = 46.dp, isWinking = true, beatPulse = 0.2f)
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
                    text = "BOUNZE!",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color(0xFF282433)
                )
            }
        }
    }
}
