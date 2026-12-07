package com.example.orng.ui

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Immutable
data class WrappedSuspenseCue(
    val kicker: String,
    val teaserLineA: String,
    val teaserLineB: String,
    val bgColor: Color,
    val accentColor: Color,
    val mascotMood: BounzyMood
)

object WrappedSuspenseDirector {

    fun cueForSlide(slideIndex: Int, data: BounzeReplayData): WrappedSuspenseCue? {
        return when (slideIndex) {
            0 -> WrappedSuspenseCue(
                kicker = "ROLLING THE TAPE",
                teaserLineA = "WE COUNTED EVERY",
                teaserLineB = "SECOND YOU SPUN...",
                bgColor = Color(0xFFCCFF00),
                accentColor = Color(0xFFFF4D9E),
                mascotMood = BounzyMood.REPLAY_HYPE_REVEAL
            )
            1 -> WrappedSuspenseCue(
                kicker = "ONE SONG TOOK OVER",
                teaserLineA = "GUESS WHICH TRACK",
                teaserLineB = "OWNED YOUR REPLAY?",
                bgColor = Color(0xFFFF4D9E),
                accentColor = Color(0xFFFFD84D),
                mascotMood = BounzyMood.EUROVISION_STAGE_DIVA
            )
            2 -> WrappedSuspenseCue(
                kicker = "HEAVY ROTATION",
                teaserLineA = "ZERO SKIPS.",
                teaserLineB = "HERE IS YOUR TOP 5.",
                bgColor = Color(0xFF7CD4FF),
                accentColor = Color(0xFFCCFF00),
                mascotMood = BounzyMood.KPOP_LIGHTSTICK_WAVE
            )
            3 -> WrappedSuspenseCue(
                kicker = "FRONT ROW FAN",
                teaserLineA = "ONE ARTIST STAYED",
                teaserLineB = "ON TOP ALL SEASON...",
                bgColor = Color(0xFFFFD84D),
                accentColor = Color(0xFFC7B8FF),
                mascotMood = BounzyMood.CHAMPION_TROPHY_HOIST
            )
            5 -> WrappedSuspenseCue(
                kicker = "THE VERDICT IS IN",
                teaserLineA = "YOUR LISTENING",
                teaserLineB = "ARCHETYPE IS...",
                bgColor = Color(0xFFC7B8FF),
                accentColor = Color(0xFFCCFF00),
                mascotMood = BounzyMood.REPLAY_CROWN_FLEX
            )
            else -> null
        }
    }
}

/**
 * Wraps each Replay reveal slide with a punchy, zero-overlap Neo-Brutalist suspense
 * build-up animation before slamming into the real stats/tracks reveal.
 */
@Composable
fun WrappedSuspenseRevealGate(
    slideIndex: Int,
    data: BounzeReplayData,
    content: @Composable () -> Unit
) {
    val cue = remember(slideIndex, data.yearLabel) { WrappedSuspenseDirector.cueForSlide(slideIndex, data) }
    var revealed by remember(slideIndex) { mutableStateOf(cue == null) }
    var beatStep by remember(slideIndex) { mutableIntStateOf(0) }
    val slamScale = remember(slideIndex) { Animatable(0.86f) }

    LaunchedEffect(slideIndex) {
        if (cue == null) {
            revealed = true
            slamScale.snapTo(1f)
            return@LaunchedEffect
        }
        revealed = false
        beatStep = 0
        delay(560L)
        beatStep = 1
        delay(680L)
        revealed = true
        slamScale.snapTo(0.84f)
        slamScale.animateTo(1f, spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMedium))
    }

    AnimatedContent(
        targetState = revealed,
        transitionSpec = {
            (scaleIn(initialScale = 0.88f, animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f)) +
                fadeIn(tween(220))) togetherWith
                (scaleOut(targetScale = 1.08f, animationSpec = tween(180)) + fadeOut(tween(160)))
        },
        label = "wrapped_suspense_gate",
        modifier = Modifier.fillMaxSize()
    ) { isOpen ->
        if (!isOpen && cue != null) {
            WrappedSuspenseTeaserCard(cue = cue, step = beatStep)
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = slamScale.value
                        scaleY = slamScale.value
                    }
            ) {
                content()
            }
        }
    }
}

@Composable
private fun WrappedSuspenseTeaserCard(
    cue: WrappedSuspenseCue,
    step: Int
) {
    val tokens = LocalOrngTokens.current
    val inf = rememberInfiniteTransition(label = "teaser_inf")
    val spin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "teaser_spin"
    )
    val pulse by inf.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(340, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "teaser_pulse"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 8.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(cue.bgColor)
            .border(3.dp, Color(0xFF111111), RoundedCornerShape(24.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width * 0.5f, size.height * 0.44f)
            rotate(degrees = spin, pivot = c) {
                val p = Path()
                val outer = size.minDimension * 0.40f
                val inner = outer * 0.52f
                for (i in 0 until 20) {
                    val r = if (i % 2 == 0) outer else inner
                    val a = i * PI / 10.0
                    val x = c.x + (cos(a) * r).toFloat()
                    val y = c.y + (sin(a) * r).toFloat()
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close()
                drawPath(p, cue.accentColor.copy(alpha = 0.45f))
                drawPath(p, Color(0xFF111111), style = Stroke(2.6.dp.toPx(), join = StrokeJoin.Round))
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .rotate(-2f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF111111))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = cue.kicker,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.6.sp
                    ),
                    color = cue.bgColor
                )
            }

            BounzeMascotCanvas(
                mood = cue.mascotMood,
                accentColor = Color(0xFFFFFBF0),
                secondaryColor = cue.accentColor,
                stableBodyColor = true,
                beatPulse = 0.85f,
                modifier = Modifier
                    .size(116.dp)
                    .graphicsLayer {
                        scaleX = pulse
                        scaleY = pulse
                    }
            )

            Box(modifier = Modifier.padding(end = 5.dp, bottom = 5.dp)) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 5.dp, y = 5.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF111111))
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFFFFBF0))
                        .border(2.8.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (step == 0) cue.teaserLineA else "${cue.teaserLineA}\n${cue.teaserLineB}",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black,
                            lineHeight = 30.sp
                        ),
                        color = Color(0xFF111111),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
