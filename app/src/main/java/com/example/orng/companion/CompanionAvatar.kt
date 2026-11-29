package com.example.orng.companion

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun CompanionAvatar(
    buddyId: String,
    equippedAccessories: Set<String>,
    isPlaying: Boolean,
    isKaraokeOrLyrics: Boolean,
    bpm: Int,
    beatPulse: Float,
    reducedMotion: Boolean,
    idleChatterEnabled: Boolean,
    size: Dp = 76.dp,
    moodState: CompanionMoodState? = null,
    onPet: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val buddy = remember(buddyId) { CompanionCatalog.buddyById(buddyId) }

    var phase by remember { mutableFloatStateOf(0f) }
    var petTrigger by remember { mutableStateOf(false) }
    var bubbleText by remember { mutableStateOf<String?>(null) }

    val resolvedMood = moodState ?: when {
        !isPlaying -> CompanionMoodState.SLEEPING
        isKaraokeOrLyrics -> CompanionMoodState.SINGING
        bpm >= 112 || beatPulse > 0.56f -> CompanionMoodState.VIBE_BOUNCE
        else -> CompanionMoodState.GROOVE_SWAY
    }

    val petScale by animateFloatAsState(
        targetValue = when {
            petTrigger -> 1.18f
            resolvedMood == CompanionMoodState.CHEERING -> 1.12f
            resolvedMood == CompanionMoodState.SCRUBBING -> 1.06f
            else -> 1.0f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "pet_bounce"
    )

    LaunchedEffect(isPlaying, bpm, reducedMotion, resolvedMood) {
        while (true) {
            val speed = when {
                resolvedMood == CompanionMoodState.SCRUBBING -> 0.24f
                resolvedMood == CompanionMoodState.CHEERING -> 0.16f
                isPlaying -> (bpm / 60f) * 0.085f
                else -> 0.03f
            }
            phase += if (reducedMotion) 0.01f else speed
            if (phase > 1000f) phase = 0f
            delay(24L)
        }
    }

    LaunchedEffect(petTrigger) {
        if (petTrigger) {
            delay(320L)
            petTrigger = false
        }
    }

    LaunchedEffect(bubbleText) {
        if (bubbleText != null) {
            delay(2800L)
            bubbleText = null
        }
    }

    val isBallad = bpm in 1..82
    val bobY = when {
        reducedMotion -> 0f
        resolvedMood == CompanionMoodState.CHEERING -> -abs(sin(phase * 2.4f)) * 9f
        resolvedMood == CompanionMoodState.SCRUBBING -> sin(phase * 3.8f) * 2.5f
        resolvedMood == CompanionMoodState.STUDYING -> sin(phase * 0.9f) * 1.8f
        !isPlaying -> sin(phase * 0.7f) * 1.5f
        isBallad -> sin(phase * 1.1f) * 2.5f
        else -> -abs(sin(phase * 1.8f)) * (4f + beatPulse * 5f)
    }
    val swayDeg = when {
        reducedMotion -> 0f
        resolvedMood == CompanionMoodState.SCRUBBING -> 12f
        resolvedMood == CompanionMoodState.CHEERING -> sin(phase * 2.2f) * 9f
        !isPlaying -> 0f
        isBallad -> sin(phase * 1.1f) * 6f
        else -> sin(phase * 0.9f) * 3.5f
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        AnimatedVisibility(
            visible = bubbleText != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .padding(bottom = 4.dp)
                    .background(tokens.palette.surface, RoundedCornerShape(12.dp))
                    .border(1.2.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = bubbleText.orEmpty(),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium),
                    color = tokens.palette.ink
                )
            }
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size)
                .offset { IntOffset(0, bobY.roundToInt()) }
                .testTag("companion_avatar_$buddyId")
                .semantics { contentDescription = "${buddy.name} companion, tap to pet" }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    petTrigger = true
                    onPet()
                    bubbleText = if (idleChatterEnabled) {
                        CompanionCatalog.chatterLines.random()
                    } else {
                        "HEY!"
                    }
                }
        ) {
            Canvas(modifier = Modifier.size(size * petScale)) {
                val w = this.size.width
                val h = this.size.height
                val cx = w * 0.5f
                val cy = h * 0.54f
                val r = w * 0.30f
                val outline = tokens.palette.ink

                if (equippedAccessories.contains("cozy_rug")) {
                    drawOval(
                        color = tokens.palette.accent2.copy(alpha = 0.75f),
                        topLeft = Offset(w * 0.12f, h * 0.78f),
                        size = Size(w * 0.76f, h * 0.16f)
                    )
                }

                val isBlinking = ((phase * 0.9f) % 6.5f) > 6.1f
                rotate(degrees = swayDeg, pivot = Offset(cx, cy)) {
                    drawBuddyBody(buddyId, buddy.primaryColor, buddy.cheekColor, outline, cx, cy, r, w, h, isPlaying, isBlinking, phase)

                    // Headphones or Hat
                    if (equippedAccessories.contains("headphones_pastel")) {
                        drawArc(
                            color = tokens.palette.accent,
                            startAngle = 190f,
                            sweepAngle = 160f,
                            useCenter = false,
                            topLeft = Offset(cx - r * 1.08f, cy - r * 1.15f),
                            size = Size(r * 2.16f, r * 1.7f),
                            style = Stroke(width = w * 0.055f, cap = StrokeCap.Round)
                        )
                        drawRoundRect(
                            color = tokens.palette.accent,
                            topLeft = Offset(cx - r * 1.16f, cy - r * 0.25f),
                            size = Size(w * 0.11f, h * 0.22f),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                        drawRoundRect(
                            color = tokens.palette.accent,
                            topLeft = Offset(cx + r * 0.85f, cy - r * 0.25f),
                            size = Size(w * 0.11f, h * 0.22f),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                    }
                    if (equippedAccessories.contains("beret")) {
                        drawOval(
                            color = tokens.palette.accent2,
                            topLeft = Offset(cx - r * 0.72f, cy - r * 1.18f),
                            size = Size(r * 1.44f, r * 0.52f)
                        )
                        drawOval(
                            color = outline,
                            topLeft = Offset(cx - r * 0.72f, cy - r * 1.18f),
                            size = Size(r * 1.44f, r * 0.52f),
                            style = Stroke(2.2f)
                        )
                    }
                    if (equippedAccessories.contains("tiny_sprout")) {
                        drawLine(
                            color = Color(0xFF5FA36A),
                            start = Offset(cx, cy - r * 0.88f),
                            end = Offset(cx, cy - r * 1.24f),
                            strokeWidth = 4f
                        )
                        drawOval(
                            color = Color(0xFF7BC47F),
                            topLeft = Offset(cx, cy - r * 1.32f),
                            size = Size(r * 0.45f, r * 0.25f)
                        )
                    }
                    if (equippedAccessories.contains("sunglasses")) {
                        drawRoundRect(
                            color = Color(0xFF23202A),
                            topLeft = Offset(cx - r * 0.55f, cy - r * 0.12f),
                            size = Size(r * 0.46f, r * 0.28f),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                        drawRoundRect(
                            color = Color(0xFF23202A),
                            topLeft = Offset(cx + r * 0.09f, cy - r * 0.12f),
                            size = Size(r * 0.46f, r * 0.28f),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                        drawLine(Color(0xFF23202A), Offset(cx - r * 0.1f, cy), Offset(cx + r * 0.1f, cy), strokeWidth = 3f)
                    }
                    if (equippedAccessories.contains("scarf")) {
                        drawRoundRect(
                            color = tokens.palette.accent2,
                            topLeft = Offset(cx - r * 0.65f, cy + r * 0.55f),
                            size = Size(r * 1.3f, r * 0.28f),
                            cornerRadius = CornerRadius(8f, 8f)
                        )
                    }
                    if (equippedAccessories.contains("bow")) {
                        val bowY = cy + r * 0.66f
                        drawCircle(tokens.palette.accent, radius = r * 0.16f, center = Offset(cx - r * 0.18f, bowY))
                        drawCircle(tokens.palette.accent, radius = r * 0.16f, center = Offset(cx + r * 0.18f, bowY))
                    }

                    // Study focus glasses
                    if (resolvedMood == CompanionMoodState.STUDYING && !equippedAccessories.contains("sunglasses")) {
                        drawCircle(outline, radius = r * 0.24f, center = Offset(cx - r * 0.30f, cy - r * 0.05f), style = Stroke(2.4f))
                        drawCircle(outline, radius = r * 0.24f, center = Offset(cx + r * 0.30f, cy - r * 0.05f), style = Stroke(2.4f))
                        drawLine(outline, Offset(cx - r * 0.06f, cy - r * 0.05f), Offset(cx + r * 0.06f, cy - r * 0.05f), strokeWidth = 2.4f)
                    }

                    // Microphone in Karaoke/Lyrics or Singing mode
                    if ((isKaraokeOrLyrics || resolvedMood == CompanionMoodState.SINGING) && isPlaying) {
                        drawLine(outline, Offset(cx + r * 0.58f, cy + r * 0.65f), Offset(cx + r * 0.78f, cy + r * 0.18f), strokeWidth = 4f)
                        drawCircle(tokens.palette.accent, radius = r * 0.15f, center = Offset(cx + r * 0.8f, cy + r * 0.12f))
                    }
                }

                // Floating zZz when sleeping, confetti sparkles when cheering, notes when playing
                if (!isPlaying || resolvedMood == CompanionMoodState.SLEEPING) {
                    val zFloat = sin(phase) * 3f
                    drawCircle(tokens.palette.inkMuted.copy(alpha = 0.55f), radius = 3.5f, center = Offset(cx + r * 0.9f, cy - r * 0.8f + zFloat))
                    drawCircle(tokens.palette.inkMuted.copy(alpha = 0.40f), radius = 2.5f, center = Offset(cx + r * 1.1f, cy - r * 1.05f + zFloat))
                } else if (!reducedMotion) {
                    val noteY = ((phase * 10f) % (r * 0.9f))
                    val noteAlpha = (1f - noteY / (r * 0.9f)).coerceIn(0.15f, 0.85f)
                    drawCircle(tokens.palette.accent.copy(alpha = noteAlpha), radius = 3.6f, center = Offset(cx + r * 0.96f, cy - r * 0.45f - noteY))
                    drawCircle(tokens.palette.accent2.copy(alpha = noteAlpha), radius = 2.8f, center = Offset(cx - r * 0.96f, cy - r * 0.30f - noteY * 0.7f))
                }

                // Heart & Cheer Sparkles
                if (petTrigger || resolvedMood == CompanionMoodState.CHEERING) {
                    drawCircle(Color(0xFFF07898), radius = 5.5f, center = Offset(cx - r * 0.95f, cy - r * 0.9f))
                    drawCircle(tokens.palette.accent, radius = 4.5f, center = Offset(cx + r * 0.95f, cy - r * 0.95f))
                    drawCircle(tokens.palette.accent2, radius = 3.5f, center = Offset(cx, cy - r * 1.18f))
                }
            }
        }
    }
}

@Composable
fun ProgressRunnerBuddy(
    buddyId: String,
    isPlaying: Boolean,
    isScrubbing: Boolean,
    beatPulse: Float,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val buddy = remember(buddyId) { CompanionCatalog.buddyById(buddyId) }
    var stepPhase by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, isScrubbing) {
        while (true) {
            stepPhase += when {
                isScrubbing -> 0.32f
                isPlaying -> 0.14f
                else -> 0.03f
            }
            if (stepPhase > 1000f) stepPhase = 0f
            delay(20L)
        }
    }

    val hopY = if (isPlaying || isScrubbing) -abs(sin(stepPhase)) * (4f + beatPulse * 4f) else 0f
    Canvas(
        modifier = modifier
            .size(30.dp)
            .offset { IntOffset(0, hopY.roundToInt()) }
    ) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.50f
        val r = size.width * 0.34f
        val outline = tokens.palette.ink
        val armWave = if (isPlaying || isScrubbing) sin(stepPhase * 1.4f) * r * 0.45f else 0f
        // Trailing music sparkle + waving noodle arm
        if (isPlaying || isScrubbing) {
            drawCircle(tokens.palette.cardHighlight, radius = 3.2f, center = Offset(cx - r * 1.3f, cy + 2f))
        }
        drawLine(outline, Offset(cx - r * 0.85f, cy), Offset(cx - r * 1.25f, cy - armWave), strokeWidth = 3f, cap = StrokeCap.Round)
        drawLine(outline, Offset(cx + r * 0.85f, cy), Offset(cx + r * 1.25f, cy + armWave), strokeWidth = 3f, cap = StrokeCap.Round)
        // Little bouncy feet
        drawOval(tokens.palette.accent, Offset(cx - r * 0.58f, cy + r * 0.85f), Size(r * 0.45f, r * 0.25f))
        drawOval(tokens.palette.accent, Offset(cx + r * 0.15f, cy + r * 0.85f), Size(r * 0.45f, r * 0.25f))

        drawCircle(buddy.primaryColor, radius = r, center = Offset(cx, cy))
        drawCircle(outline, radius = r, center = Offset(cx, cy), style = Stroke(2.6f))
        drawCircle(buddy.cheekColor.copy(alpha = 0.85f), radius = r * 0.22f, center = Offset(cx - r * 0.44f, cy + r * 0.16f))
        drawCircle(buddy.cheekColor.copy(alpha = 0.85f), radius = r * 0.22f, center = Offset(cx + r * 0.44f, cy + r * 0.16f))
        if (isPlaying || isScrubbing) {
            drawOval(Color.White, Offset(cx - r * 0.48f, cy - r * 0.30f), Size(r * 0.34f, r * 0.38f))
            drawOval(Color.White, Offset(cx + r * 0.14f, cy - r * 0.30f), Size(r * 0.34f, r * 0.38f))
            drawCircle(outline, radius = r * 0.11f, center = Offset(cx - r * 0.28f, cy - r * 0.10f))
            drawCircle(outline, radius = r * 0.11f, center = Offset(cx + r * 0.28f, cy - r * 0.10f))
        } else {
            drawLine(outline, Offset(cx - r * 0.42f, cy - r * 0.08f), Offset(cx - r * 0.14f, cy - r * 0.08f), strokeWidth = 2.4f, cap = StrokeCap.Round)
            drawLine(outline, Offset(cx + r * 0.14f, cy - r * 0.08f), Offset(cx + r * 0.42f, cy - r * 0.08f), strokeWidth = 2.4f, cap = StrokeCap.Round)
        }
    }
}

private fun DrawScope.drawBuddyBody(
    buddyId: String,
    bodyColor: Color,
    cheekColor: Color,
    outline: Color,
    cx: Float,
    cy: Float,
    r: Float,
    w: Float,
    h: Float,
    isPlaying: Boolean,
    isBlinking: Boolean,
    phase: Float
) {
    when (buddyId) {
        "rubber_cloud" -> {
            // Rubber-hose legs & little boots (Reference Image 1)
            val legStroke = Stroke(width = (r * 0.14f).coerceAtLeast(3f), cap = StrokeCap.Round)
            drawLine(outline, Offset(cx - r * 0.28f, cy + r * 0.62f), Offset(cx - r * 0.34f, cy + r * 1.15f), strokeWidth = legStroke.width, cap = StrokeCap.Round)
            drawLine(outline, Offset(cx + r * 0.24f, cy + r * 0.62f), Offset(cx + r * 0.30f, cy + r * 1.15f), strokeWidth = legStroke.width, cap = StrokeCap.Round)
            drawOval(outline, Offset(cx - r * 0.56f, cy + r * 1.05f), Size(r * 0.34f, r * 0.22f))
            drawOval(outline, Offset(cx + r * 0.22f, cy + r * 1.05f), Size(r * 0.34f, r * 0.22f))

            // Fluffy cloud puffs
            val puffs = listOf(
                Offset(cx - r * 0.56f, cy + r * 0.16f) to r * 0.52f,
                Offset(cx + r * 0.56f, cy + r * 0.16f) to r * 0.52f,
                Offset(cx - r * 0.34f, cy - r * 0.36f) to r * 0.54f,
                Offset(cx + r * 0.34f, cy - r * 0.36f) to r * 0.54f,
                Offset(cx, cy - r * 0.52f) to r * 0.58f,
                Offset(cx, cy + r * 0.22f) to r * 0.62f
            )
            puffs.forEach { (pt, pr) -> drawCircle(outline, radius = pr + 3f, center = pt) }
            puffs.forEach { (pt, pr) -> drawCircle(bodyColor, radius = pr, center = pt) }

            // Big expressive rubber-hose eyes (blinking + bounce) + happy mouth
            if (!isBlinking) {
                drawOval(Color.White, Offset(cx - r * 0.36f, cy - r * 0.32f), Size(r * 0.32f, r * 0.44f))
                drawOval(outline, Offset(cx - r * 0.36f, cy - r * 0.32f), Size(r * 0.32f, r * 0.44f), style = Stroke(2.6f))
                drawOval(Color.White, Offset(cx + r * 0.04f, cy - r * 0.32f), Size(r * 0.32f, r * 0.44f))
                drawOval(outline, Offset(cx + r * 0.04f, cy - r * 0.32f), Size(r * 0.32f, r * 0.44f), style = Stroke(2.6f))
                drawCircle(outline, radius = r * 0.09f, center = Offset(cx - r * 0.18f, cy - r * 0.08f))
                drawCircle(outline, radius = r * 0.09f, center = Offset(cx + r * 0.18f, cy - r * 0.08f))
            } else {
                drawLine(outline, Offset(cx - r * 0.34f, cy - r * 0.10f), Offset(cx - r * 0.06f, cy - r * 0.10f), strokeWidth = 3f, cap = StrokeCap.Round)
                drawLine(outline, Offset(cx + r * 0.06f, cy - r * 0.10f), Offset(cx + r * 0.34f, cy - r * 0.10f), strokeWidth = 3f, cap = StrokeCap.Round)
            }
            drawArc(
                color = outline,
                startAngle = 10f,
                sweepAngle = 160f,
                useCenter = false,
                topLeft = Offset(cx - r * 0.24f, cy + r * 0.12f),
                size = Size(r * 0.48f, r * 0.28f),
                style = Stroke(2.8f, cap = StrokeCap.Round)
            )
            return
        }
        "worly_blob" -> {
            // Worly curved arms & boots (Reference Image 2)
            val limbW = (r * 0.13f).coerceAtLeast(3f)
            drawArc(
                color = outline,
                startAngle = 110f,
                sweepAngle = 80f,
                useCenter = false,
                topLeft = Offset(cx - r * 1.45f, cy - r * 0.2f),
                size = Size(r * 0.9f, r * 0.9f),
                style = Stroke(limbW, cap = StrokeCap.Round)
            )
            drawArc(
                color = outline,
                startAngle = -10f,
                sweepAngle = 80f,
                useCenter = false,
                topLeft = Offset(cx + r * 0.55f, cy - r * 0.2f),
                size = Size(r * 0.9f, r * 0.9f),
                style = Stroke(limbW, cap = StrokeCap.Round)
            )
            drawLine(outline, Offset(cx - r * 0.26f, cy + r * 0.65f), Offset(cx - r * 0.26f, cy + r * 1.15f), strokeWidth = limbW, cap = StrokeCap.Round)
            drawLine(outline, Offset(cx + r * 0.26f, cy + r * 0.65f), Offset(cx + r * 0.26f, cy + r * 1.15f), strokeWidth = limbW, cap = StrokeCap.Round)
            drawOval(outline, Offset(cx - r * 0.48f, cy + r * 1.05f), Size(r * 0.3f, r * 0.18f))
            drawOval(outline, Offset(cx + r * 0.18f, cy + r * 1.05f), Size(r * 0.3f, r * 0.18f))

            drawCircle(bodyColor, radius = r * 0.88f, center = Offset(cx, cy))
            drawCircle(outline, radius = r * 0.88f, center = Offset(cx, cy), style = Stroke(3f))

            // Big twin white oval eyes
            drawOval(Color.White, Offset(cx - r * 0.40f, cy - r * 0.42f), Size(r * 0.38f, r * 0.48f))
            drawOval(Color.White, Offset(cx + r * 0.02f, cy - r * 0.42f), Size(r * 0.38f, r * 0.48f))
            drawCircle(Color(0xFF181523), radius = r * 0.11f, center = Offset(cx - r * 0.21f, cy - r * 0.16f))
            drawCircle(Color(0xFF181523), radius = r * 0.11f, center = Offset(cx + r * 0.21f, cy - r * 0.16f))
            drawArc(
                color = Color.White,
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(cx - r * 0.24f, cy + r * 0.12f),
                size = Size(r * 0.48f, r * 0.26f),
                style = Stroke(3.2f, cap = StrokeCap.Round)
            )
            return
        }
        "cloud_bunny" -> {
            // Long bunny ears
            drawOval(bodyColor, Offset(cx - r * 0.55f, cy - r * 1.48f), Size(r * 0.38f, r * 0.82f))
            drawOval(outline, Offset(cx - r * 0.55f, cy - r * 1.48f), Size(r * 0.38f, r * 0.82f), style = Stroke(3f))
            drawOval(bodyColor, Offset(cx + r * 0.17f, cy - r * 1.48f), Size(r * 0.38f, r * 0.82f))
            drawOval(outline, Offset(cx + r * 0.17f, cy - r * 1.48f), Size(r * 0.38f, r * 0.82f), style = Stroke(3f))
            drawOval(bodyColor, Offset(cx - r * 0.95f, cy - r * 0.78f), Size(r * 1.9f, r * 1.6f))
            drawOval(outline, Offset(cx - r * 0.95f, cy - r * 0.78f), Size(r * 1.9f, r * 1.6f), style = Stroke(3.2f))
        }
        "pastel_ghost" -> {
            val path = Path().apply {
                moveTo(cx - r * 0.85f, cy + r * 0.75f)
                lineTo(cx - r * 0.85f, cy - r * 0.15f)
                cubicTo(cx - r * 0.85f, cy - r * 1.0f, cx + r * 0.85f, cy - r * 1.0f, cx + r * 0.85f, cy - r * 0.15f)
                lineTo(cx + r * 0.85f, cy + r * 0.75f)
                lineTo(cx + r * 0.42f, cy + r * 0.55f)
                lineTo(cx, cy + r * 0.78f)
                lineTo(cx - r * 0.42f, cy + r * 0.55f)
                close()
            }
            drawPath(path, bodyColor)
            drawPath(path, outline, style = Stroke(3.2f))
        }
        "star_spirit" -> {
            // Spiky starburst buddy with rubber-hose legs & expressive oval eyes (Reference Image 1)
            val legW = (r * 0.13f).coerceAtLeast(3f)
            drawLine(outline, Offset(cx - r * 0.32f, cy + r * 0.55f), Offset(cx - r * 0.55f, cy + r * 1.12f), strokeWidth = legW, cap = StrokeCap.Round)
            drawLine(outline, Offset(cx + r * 0.32f, cy + r * 0.55f), Offset(cx + r * 0.52f, cy + r * 1.12f), strokeWidth = legW, cap = StrokeCap.Round)
            drawOval(outline, Offset(cx - r * 0.78f, cy + r * 1.02f), Size(r * 0.38f, r * 0.22f))
            drawOval(outline, Offset(cx + r * 0.38f, cy + r * 1.02f), Size(r * 0.38f, r * 0.22f))

            val path = Path()
            for (i in 0 until 18) {
                val rad = if (i % 2 == 0) r * 1.15f else r * 0.68f
                val ang = -PI.toFloat() / 2f + i * (PI.toFloat() / 9f)
                val px = cx + cos(ang) * rad
                val py = cy + sin(ang) * rad
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
            drawPath(path, bodyColor)
            drawPath(path, outline, style = Stroke(3.2f))

            // Big oval eyes
            drawOval(Color.White, Offset(cx - r * 0.36f, cy - r * 0.34f), Size(r * 0.32f, r * 0.44f))
            drawOval(outline, Offset(cx - r * 0.36f, cy - r * 0.34f), Size(r * 0.32f, r * 0.44f), style = Stroke(2.6f))
            drawOval(Color.White, Offset(cx + r * 0.04f, cy - r * 0.34f), Size(r * 0.32f, r * 0.44f))
            drawOval(outline, Offset(cx + r * 0.04f, cy - r * 0.34f), Size(r * 0.32f, r * 0.44f), style = Stroke(2.6f))
            drawCircle(outline, radius = r * 0.09f, center = Offset(cx - r * 0.18f, cy - r * 0.10f))
            drawCircle(outline, radius = r * 0.09f, center = Offset(cx + r * 0.18f, cy - r * 0.10f))
            drawCircle(outline, radius = r * 0.10f, center = Offset(cx + r * 0.14f, cy + r * 0.24f), style = Stroke(2.6f))
            return
        }
        "vinyl_bear" -> {
            drawCircle(bodyColor, radius = r * 0.34f, center = Offset(cx - r * 0.65f, cy - r * 0.72f))
            drawCircle(outline, radius = r * 0.34f, center = Offset(cx - r * 0.65f, cy - r * 0.72f), style = Stroke(3f))
            drawCircle(bodyColor, radius = r * 0.34f, center = Offset(cx + r * 0.65f, cy - r * 0.72f))
            drawCircle(outline, radius = r * 0.34f, center = Offset(cx + r * 0.65f, cy - r * 0.72f), style = Stroke(3f))
            drawCircle(bodyColor, radius = r * 0.88f, center = Offset(cx, cy))
            drawCircle(outline, radius = r * 0.88f, center = Offset(cx, cy), style = Stroke(3.2f))
        }
        else -> {
            // Mochi cat / Mini shiba pointed ears + round mochi body
            val leftEar = Path().apply {
                moveTo(cx - r * 0.75f, cy - r * 0.4f)
                lineTo(cx - r * 0.58f, cy - r * 1.12f)
                lineTo(cx - r * 0.16f, cy - r * 0.78f)
                close()
            }
            val rightEar = Path().apply {
                moveTo(cx + r * 0.75f, cy - r * 0.4f)
                lineTo(cx + r * 0.58f, cy - r * 1.12f)
                lineTo(cx + r * 0.16f, cy - r * 0.78f)
                close()
            }
            drawPath(leftEar, bodyColor)
            drawPath(leftEar, outline, style = Stroke(3f))
            drawPath(rightEar, bodyColor)
            drawPath(rightEar, outline, style = Stroke(3f))
            drawOval(bodyColor, Offset(cx - r * 0.94f, cy - r * 0.78f), Size(r * 1.88f, r * 1.56f))
            drawOval(outline, Offset(cx - r * 0.94f, cy - r * 0.78f), Size(r * 1.88f, r * 1.56f), style = Stroke(3.2f))
        }
    }

    // Cheeks
    drawOval(cheekColor.copy(alpha = 0.75f), Offset(cx - r * 0.62f, cy + r * 0.08f), Size(r * 0.28f, r * 0.16f))
    drawOval(cheekColor.copy(alpha = 0.75f), Offset(cx + r * 0.34f, cy + r * 0.08f), Size(r * 0.28f, r * 0.16f))

    // Eyes (sleepy closed arcs if paused or blinking, bright dots if playing)
    if (isPlaying && !isBlinking) {
        drawCircle(outline, radius = r * 0.09f, center = Offset(cx - r * 0.32f, cy - r * 0.06f))
        drawCircle(outline, radius = r * 0.09f, center = Offset(cx + r * 0.32f, cy - r * 0.06f))
    } else {
        drawArc(
            color = outline,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(cx - r * 0.44f, cy - r * 0.12f),
            size = Size(r * 0.24f, r * 0.14f),
            style = Stroke(3f, cap = StrokeCap.Round)
        )
        drawArc(
            color = outline,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(cx + r * 0.20f, cy - r * 0.12f),
            size = Size(r * 0.24f, r * 0.14f),
            style = Stroke(3f, cap = StrokeCap.Round)
        )
    }

    // Cute tiny mouth ("w" cat/bunny smile)
    drawArc(
        color = outline,
        startAngle = 0f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(cx - r * 0.14f, cy + r * 0.04f),
        size = Size(r * 0.14f, r * 0.12f),
        style = Stroke(2.6f, cap = StrokeCap.Round)
    )
    drawArc(
        color = outline,
        startAngle = 0f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(cx, cy + r * 0.04f),
        size = Size(r * 0.14f, r * 0.12f),
        style = Stroke(2.6f, cap = StrokeCap.Round)
    )
}
