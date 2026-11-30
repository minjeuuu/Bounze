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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun BounzeSplashScreen(
    visible: Boolean,
    onFinished: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val progress = remember { Animatable(0f) }
    val heroScale = remember { Animatable(0.55f) }
    val heroRotation = remember { Animatable(-10f) }
    var statusLabel by remember { mutableStateOf("BOOTING 64-BIT DSP...") }

    val letters = remember { listOf("B", "O", "U", "N", "Z", "E", "!") }
    val letterScales = remember { List(letters.size) { Animatable(0f) } }

    val inf = rememberInfiniteTransition(label = "bounze_splash_motion")

    // Continuous 0..1 beat cycle for squash-and-stretch bounce, shadows, and EQ bars
    val beatPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 560, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "beat_phase"
    )

    // Scrolling diagonal Neo-Brutalist dot-grid offset
    val gridScroll by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "grid_scroll"
    )

    // Expanding concentric sound-wave ring
    val ringExpand by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1120, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_expand"
    )

    // Playful sticker wobble
    val stickerTilt by inf.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 780, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sticker_tilt"
    )

    // Physics-derived bounce arc: 0 at ground impact, 1 at peak height
    val arc = abs(sin(beatPhase * PI)).toFloat()
    val mascotHopDp = -22f * arc
    // Squash on landing (arc near 0), stretch on takeoff/peak (arc near 1)
    val squashX = 1f + (1f - arc) * 0.14f - arc * 0.06f
    val squashY = 1f - (1f - arc) * 0.13f + arc * 0.08f
    val groundShadowScale = 0.62f + (1f - arc) * 0.38f
    val liveBeatPulse = (1f - arc).coerceIn(0.15f, 1f)

    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect

        // Entrance pop for mascot stage
        launch {
            heroScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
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

        // Staggered spring pop for each letter in BOUNZE!
        launch {
            delay(110L)
            letterScales.forEachIndexed { idx, anim ->
                launch {
                    delay(idx * 45L)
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

        // Smooth multi-stage boot progression
        progress.animateTo(0.32f, tween(340, easing = FastOutSlowInEasing))
        statusLabel = "MOUNTING HI-RES LIBRARY..."
        progress.animateTo(0.66f, tween(360, easing = FastOutSlowInEasing))
        statusLabel = "CALIBRATING VISUALIZERS..."
        progress.animateTo(0.92f, tween(300, easing = FastOutSlowInEasing))
        statusLabel = "READY TO BOUNZE!"
        progress.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
        delay(240L)
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        exit = slideOutVertically(tween(340, easing = FastOutSlowInEasing)) { -it } + fadeOut(tween(260))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFCCFF00))
        ) {
            // 1. Animated Diagonal Dot-Grid + Expanding Beat Rings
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

                // Concentric sound-wave rings radiating from mascot center
                val center = Offset(size.width * 0.5f, size.height * 0.44f)
                val maxR = size.minDimension * 0.54f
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
                // Top Spec Badges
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
                    // Mascot Stage Card with Orbiting Sparks & Squash-and-Stretch Physics
                    Box(
                        modifier = Modifier.size(216.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        // Hard Neo-Brutalist Offset Shadow
                        Box(
                            modifier = Modifier
                                .size(182.dp)
                                .offset(x = 9.dp, y = 9.dp)
                                .clip(RoundedCornerShape(36.dp))
                                .background(Color(0xFF111111))
                        )

                        // Main Cream Mascot Stage
                        Box(
                            modifier = Modifier
                                .size(182.dp)
                                .clip(RoundedCornerShape(36.dp))
                                .background(Color(0xFFFFFBF0))
                                .border(3.8.dp, Color(0xFF111111), RoundedCornerShape(36.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            // Synchronized Ground Shadow under Mascot
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 22.dp)
                                    .width(78.dp)
                                    .height(14.dp)
                                    .graphicsLayer {
                                        scaleX = groundShadowScale
                                        scaleY = groundShadowScale
                                    }
                                    .clip(CircleShape)
                                    .background(Color(0xFF111111).copy(alpha = 0.22f))
                            )

                            // Bouncing Mascot with Squash & Stretch
                            Box(
                                modifier = Modifier
                                    .offset(y = mascotHopDp.dp)
                                    .graphicsLayer {
                                        scaleX = squashX
                                        scaleY = squashY
                                    }
                            ) {
                                BounzeMascot(
                                    size = 128.dp,
                                    isPlaying = true,
                                    beatPulse = liveBeatPulse
                                )
                            }
                        }

                        // Floating Top-Right Tilted Badge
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
                                text = "LOSSLESS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.5.sp
                                ),
                                color = Color(0xFF111111)
                            )
                        }

                        // Floating Bottom-Left Music Note Spark
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .offset(x = 2.dp, y = (-8).dp + (sin(beatPhase * 2 * PI) * 5f).toFloat().dp)
                                .graphicsLayer { rotationZ = -stickerTilt }
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF7CD4FF))
                                .border(2.4.dp, Color(0xFF111111), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "♪",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                color = Color(0xFF111111)
                            )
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
                            val waveY = (sin((beatPhase * 2 * PI) + idx * 0.65) * 4f).toFloat()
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

                    // 12-Segment Chunky Neo-Brutalist Meter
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
