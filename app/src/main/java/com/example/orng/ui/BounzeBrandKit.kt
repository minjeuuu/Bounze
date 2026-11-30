package com.example.orng.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay

/**
 * Official BOUNZE! Neo-Brutalist Mascot ("Bounzy")
 * A chunky acid-lime & hot-pink cassette/speaker buddy with thick black outlines & bouncy headphones.
 */
@Composable
fun BounzeMascot(
    size: Dp = 96.dp,
    isPlaying: Boolean = true,
    beatPulse: Float = 0f,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "bounze_mascot_idle")
    val idleHop by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mascot_hop"
    )
    val hopOffset = if (isPlaying) -(idleHop * 7f + beatPulse * 10f) else 0f
    val squashX = if (isPlaying) 1f + beatPulse * 0.08f else 1f
    val squashY = if (isPlaying) 1f - beatPulse * 0.05f + idleHop * 0.04f else 1f

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                translationY = hopOffset
                scaleX = squashX
                scaleY = squashY
            }
    ) {
        val w = this.size.width
        val h = this.size.height
        val ink = Color(0xFF111111)
        val stroke = Stroke(width = w * 0.055f, cap = StrokeCap.Round)

        // Headphone Band Arc
        drawArc(
            color = ink,
            startAngle = 190f,
            sweepAngle = 160f,
            useCenter = false,
            topLeft = Offset(w * 0.10f, h * 0.04f),
            size = Size(w * 0.80f, h * 0.56f),
            style = Stroke(width = w * 0.075f, cap = StrokeCap.Round)
        )
        // Left & Right Hot-Pink Earcups
        drawRoundRect(Color(0xFFFF4D9E), Offset(w * 0.02f, h * 0.28f), Size(w * 0.16f, h * 0.34f), CornerRadius(12f, 12f))
        drawRoundRect(ink, Offset(w * 0.02f, h * 0.28f), Size(w * 0.16f, h * 0.34f), CornerRadius(12f, 12f), style = stroke)
        drawRoundRect(Color(0xFFFF4D9E), Offset(w * 0.82f, h * 0.28f), Size(w * 0.16f, h * 0.34f), CornerRadius(12f, 12f))
        drawRoundRect(ink, Offset(w * 0.82f, h * 0.28f), Size(w * 0.16f, h * 0.34f), CornerRadius(12f, 12f), style = stroke)

        // Hard Offset Shadow behind body
        drawRoundRect(ink, Offset(w * 0.19f, h * 0.24f), Size(w * 0.68f, h * 0.64f), CornerRadius(w * 0.16f, w * 0.16f))

        // Chunky Acid-Lime Body
        drawRoundRect(Color(0xFFCCFF00), Offset(w * 0.14f, h * 0.19f), Size(w * 0.68f, h * 0.64f), CornerRadius(w * 0.16f, w * 0.16f))
        drawRoundRect(ink, Offset(w * 0.14f, h * 0.19f), Size(w * 0.68f, h * 0.64f), CornerRadius(w * 0.16f, w * 0.16f), style = stroke)

        // Expressive Eyes
        drawOval(ink, Offset(w * 0.29f, h * 0.34f), Size(w * 0.11f, h * 0.17f))
        drawOval(ink, Offset(w * 0.56f, h * 0.34f), Size(w * 0.11f, h * 0.17f))
        drawCircle(Color.White, w * 0.025f, Offset(w * 0.33f, h * 0.39f))
        drawCircle(Color.White, w * 0.025f, Offset(w * 0.60f, h * 0.39f))

        // Cheek Blushes
        drawOval(Color(0xFFFF4D9E), Offset(w * 0.21f, h * 0.51f), Size(w * 0.10f, h * 0.06f))
        drawOval(Color(0xFFFF4D9E), Offset(w * 0.65f, h * 0.51f), Size(w * 0.10f, h * 0.06f))

        // Grinning Smile
        drawArc(
            color = ink,
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(w * 0.34f, h * 0.48f),
            size = Size(w * 0.28f, h * 0.20f),
            style = stroke
        )
    }
}

/**
 * Aesthetic Neo-Brutalist App Startup Splash Animation for BOUNZE!
 */
@Composable
fun BounzeStartupSplashOverlay(
    visible: Boolean,
    onFinished: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val logoScale = remember { Animatable(0.45f) }
    val titleOffset = remember { Animatable(40f) }

    LaunchedEffect(visible) {
        if (visible) {
            logoScale.animateTo(1.06f, spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow))
            titleOffset.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium))
            delay(850L)
            onFinished()
        }
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(tween(260)) + scaleOut(tween(260), targetScale = 1.08f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFCCFF00)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                BounzeMascot(
                    size = 128.dp,
                    isPlaying = true,
                    beatPulse = 0.4f,
                    modifier = Modifier.graphicsLayer {
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                    }
                )

                Box(
                    modifier = Modifier
                        .graphicsLayer { translationY = titleOffset.value }
                        .padding(end = 6.dp, bottom = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(x = 6.dp, y = 6.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF111111))
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFFFFFDF7))
                            .border(3.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                            .padding(horizontal = 24.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "BOUNZE!",
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 2.sp
                            ),
                            color = Color(0xFF111111)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OrngPillBadge(text = "HI-RES AUDIO", bgColor = Color(0xFF111111), contentColor = Color(0xFFCCFF00), useMono = true)
                    OrngPillBadge(text = "NEO-BRUTAL", bgColor = Color(0xFFFF4D9E), contentColor = Color(0xFF111111), useMono = true)
                }
            }
        }
    }
}
