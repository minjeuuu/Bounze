package com.example.orng.ui

import android.content.Context
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class BounzyMood {
    HAPPY_BOUNCE,
    LOADING_SPIN,
    LISTENING_VIBE,
    WINK_GUIDE,
    CELEBRATE
}

/**
 * Hand-crafted geometric Neo-Brutal cartoon mascot ("BOUNZY"):
 * Drawn with crisp editorial vector ink lines, offset drop shadows, expressive eyes,
 * studio headphones, bouncy legs, and geometric print-zine accents (zero AI-slop gradients!).
 */
@Composable
fun BounzeMascotCanvas(
    mood: BounzyMood = BounzyMood.HAPPY_BOUNCE,
    accentColor: Color = Color(0xFFCCFF00),
    secondaryColor: Color = Color(0xFFFF9DE2),
    modifier: Modifier = Modifier.size(72.dp)
) {
    val inf = rememberInfiniteTransition(label = "bounzy_anim")
    val bouncePhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (mood) {
                    BounzyMood.LOADING_SPIN -> 760
                    BounzyMood.CELEBRATE -> 640
                    else -> 1150
                },
                easing = LinearEasing
            )
        ),
        label = "bounzy_bounce"
    )
    val spinDeg by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing)
        ),
        label = "bounzy_spin"
    )
    val blinkVal by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bounzy_blink"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val unit = minOf(w, h)
        val strokeW = (unit * 0.052f).coerceIn(2.2f, 6.5f)
        val ink = Color(0xFF111111)
        val hopY = sin(bouncePhase) * (unit * if (mood == BounzyMood.CELEBRATE) 0.08f else 0.055f)
        val squashX = 1f + cos(bouncePhase * 2f) * 0.035f
        val tiltDeg = when (mood) {
            BounzyMood.CELEBRATE -> sin(bouncePhase) * 9f
            BounzyMood.LISTENING_VIBE -> sin(bouncePhase) * 6f
            BounzyMood.LOADING_SPIN -> sin(bouncePhase) * 7f
            else -> sin(bouncePhase) * 3.5f
        }

        val cx = w * 0.5f
        val cy = h * 0.54f + hopY

        // Ground shadow ellipse scales inversely with jump height
        val shadowScale = (1f - (hopY / (unit * 0.14f))).coerceIn(0.62f, 1.15f)
        drawOval(
            color = ink.copy(alpha = 0.24f),
            topLeft = Offset(cx - unit * 0.28f * shadowScale, h * 0.87f),
            size = Size(unit * 0.56f * shadowScale, unit * 0.085f)
        )

        rotate(degrees = tiltDeg, pivot = Offset(cx, cy)) {
            val bodyW = unit * 0.56f * squashX
            val bodyH = unit * 0.50f
            val bodyLeft = cx - bodyW * 0.5f
            val bodyTop = cy - bodyH * 0.5f
            val bodyCorner = CornerRadius(unit * 0.14f, unit * 0.14f)

            // Studio headphone headband arch
            val bandPath = Path().apply {
                moveTo(bodyLeft - unit * 0.04f, cy - unit * 0.04f)
                cubicTo(
                    bodyLeft - unit * 0.06f, bodyTop - unit * 0.22f,
                    bodyLeft + bodyW + unit * 0.06f, bodyTop - unit * 0.22f,
                    bodyLeft + bodyW + unit * 0.04f, cy - unit * 0.04f
                )
            }
            drawPath(
                path = bandPath,
                color = ink,
                style = Stroke(width = strokeW * 1.45f, cap = StrokeCap.Round)
            )
            drawPath(
                path = bandPath,
                color = secondaryColor,
                style = Stroke(width = strokeW * 0.72f, cap = StrokeCap.Round)
            )

            // Left & right chunky headphone earcups
            val cupW = unit * 0.12f
            val cupH = unit * 0.23f
            val cupCorner = CornerRadius(unit * 0.05f, unit * 0.05f)
            listOf(bodyLeft - cupW * 0.78f, bodyLeft + bodyW - cupW * 0.22f).forEach { cupX ->
                drawRoundRect(
                    color = secondaryColor,
                    topLeft = Offset(cupX, cy - cupH * 0.45f),
                    size = Size(cupW, cupH),
                    cornerRadius = cupCorner
                )
                drawRoundRect(
                    color = ink,
                    topLeft = Offset(cupX, cy - cupH * 0.45f),
                    size = Size(cupW, cupH),
                    cornerRadius = cupCorner,
                    style = Stroke(width = strokeW)
                )
            }

            // Springy little cartoon legs
            val legSwing = sin(bouncePhase) * unit * 0.055f
            val legTopY = bodyTop + bodyH - strokeW * 0.3f
            val legBottomY = bodyTop + bodyH + unit * 0.13f
            drawLine(ink, Offset(cx - bodyW * 0.22f, legTopY), Offset(cx - bodyW * 0.24f - legSwing, legBottomY), strokeW * 1.1f, StrokeCap.Round)
            drawLine(ink, Offset(cx + bodyW * 0.22f, legTopY), Offset(cx + bodyW * 0.24f + legSwing, legBottomY), strokeW * 1.1f, StrokeCap.Round)

            // Hard Neo-Brutal offset body shadow
            val shOff = unit * 0.045f
            drawRoundRect(
                color = ink,
                topLeft = Offset(bodyLeft + shOff, bodyTop + shOff),
                size = Size(bodyW, bodyH),
                cornerRadius = bodyCorner
            )

            // Main vibrant body
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(bodyLeft, bodyTop),
                size = Size(bodyW, bodyH),
                cornerRadius = bodyCorner
            )
            // Crisp print-zine top specular bar
            drawRoundRect(
                color = Color.White.copy(alpha = 0.42f),
                topLeft = Offset(bodyLeft + unit * 0.06f, bodyTop + unit * 0.045f),
                size = Size(bodyW - unit * 0.12f, unit * 0.055f),
                cornerRadius = CornerRadius(unit * 0.03f, unit * 0.03f)
            )
            // Thick Neo-Brutal ink outline
            drawRoundRect(
                color = ink,
                topLeft = Offset(bodyLeft, bodyTop),
                size = Size(bodyW, bodyH),
                cornerRadius = bodyCorner,
                style = Stroke(width = strokeW)
            )

            // Expressive cartoon face
            val eyeY = cy - bodyH * 0.07f
            val eyeSep = bodyW * 0.21f
            val eyeR = unit * 0.052f
            val isBlinking = blinkVal > 0.92f

            // Left eye
            if (isBlinking) {
                drawLine(ink, Offset(cx - eyeSep - eyeR, eyeY), Offset(cx - eyeSep + eyeR, eyeY), strokeW, StrokeCap.Round)
            } else {
                drawCircle(color = ink, radius = eyeR, center = Offset(cx - eyeSep, eyeY))
                drawCircle(color = Color.White, radius = eyeR * 0.36f, center = Offset(cx - eyeSep - eyeR * 0.25f, eyeY - eyeR * 0.25f))
            }

            // Right eye (winks in WINK_GUIDE / CELEBRATE)
            if (mood == BounzyMood.WINK_GUIDE || mood == BounzyMood.CELEBRATE || isBlinking) {
                val winkPath = Path().apply {
                    moveTo(cx + eyeSep - eyeR, eyeY + eyeR * 0.15f)
                    quadraticTo(cx + eyeSep, eyeY - eyeR * 0.9f, cx + eyeSep + eyeR, eyeY + eyeR * 0.15f)
                }
                drawPath(winkPath, color = ink, style = Stroke(width = strokeW * 0.95f, cap = StrokeCap.Round))
            } else {
                drawCircle(color = ink, radius = eyeR, center = Offset(cx + eyeSep, eyeY))
                drawCircle(color = Color.White, radius = eyeR * 0.36f, center = Offset(cx + eyeSep - eyeR * 0.25f, eyeY - eyeR * 0.25f))
            }

            // Rosy halftone cheek blushes
            drawCircle(color = secondaryColor.copy(alpha = 0.72f), radius = unit * 0.036f, center = Offset(cx - eyeSep * 1.48f, eyeY + unit * 0.07f))
            drawCircle(color = secondaryColor.copy(alpha = 0.72f), radius = unit * 0.036f, center = Offset(cx + eyeSep * 1.48f, eyeY + unit * 0.07f))

            // Cute smile / singing mouth
            val mouthY = cy + bodyH * 0.14f
            if (mood == BounzyMood.LOADING_SPIN || mood == BounzyMood.LISTENING_VIBE) {
                drawCircle(color = ink, radius = unit * 0.048f, center = Offset(cx, mouthY))
                drawCircle(color = secondaryColor, radius = unit * 0.024f, center = Offset(cx, mouthY + unit * 0.015f))
            } else {
                val smilePath = Path().apply {
                    moveTo(cx - unit * 0.085f, mouthY - unit * 0.015f)
                    quadraticTo(cx, mouthY + unit * 0.09f, cx + unit * 0.085f, mouthY - unit * 0.015f)
                }
                drawPath(smilePath, color = ink, style = Stroke(width = strokeW * 0.92f, cap = StrokeCap.Round))
            }
        }

        // Orbiting tiny vinyl / sparkle accent during LOADING_SPIN or CELEBRATE
        if (mood == BounzyMood.LOADING_SPIN || mood == BounzyMood.CELEBRATE) {
            val rad = Math.toRadians(spinDeg.toDouble())
            val noteX = cx + (cos(rad) * unit * 0.42f).toFloat()
            val noteY = cy + (sin(rad) * unit * 0.36f).toFloat() - unit * 0.06f
            drawCircle(color = Color(0xFF7CD4FF), radius = unit * 0.065f, center = Offset(noteX, noteY))
            drawCircle(color = ink, radius = unit * 0.065f, center = Offset(noteX, noteY), style = Stroke(width = strokeW * 0.65f))
            drawCircle(color = ink, radius = unit * 0.02f, center = Offset(noteX, noteY))
        }
    }
}

/**
 * Playful Neo-Brutalist Mascot Loading & Buffering View — replaces plain CircularProgressIndicator
 * across streaming, search, artist catalog, lyrics, and buffering states!
 */
@Composable
fun BounzeMascotLoader(
    label: String = "BOUNZING AUDIO…",
    subLabel: String? = null,
    mascotSize: Dp = 68.dp,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val inf = rememberInfiniteTransition(label = "loader_eq")
    val barPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(820, easing = LinearEasing)),
        label = "eq_phase"
    )

    if (compact) {
        Row(
            modifier = modifier
                .clip(RoundedCornerShape(14.dp))
                .background(tokens.palette.surface)
                .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BounzeMascotCanvas(
                mood = BounzyMood.LOADING_SPIN,
                accentColor = tokens.palette.accent,
                modifier = Modifier.size(34.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black
                ),
                color = tokens.palette.ink
            )
        }
    } else {
        Column(
            modifier = modifier
                .clip(RoundedCornerShape(20.dp))
                .background(tokens.palette.surface)
                .border(2.5.dp, tokens.palette.borderColor, RoundedCornerShape(20.dp))
                .padding(horizontal = 22.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BounzeMascotCanvas(
                mood = BounzyMood.LOADING_SPIN,
                accentColor = tokens.palette.accent,
                secondaryColor = Color(0xFFFF9DE2),
                modifier = Modifier.size(mascotSize)
            )
            // Crisp 5-bar Neo-Brutal geometric audio pulse indicator
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.height(16.dp)
            ) {
                val colors = listOf(
                    Color(0xFFCCFF00), Color(0xFF7CD4FF), Color(0xFFFF9DE2), Color(0xFFFFD84D), Color(0xFF5CF28B)
                )
                for (i in 0 until 5) {
                    val hFrac = (0.30f + 0.70f * ((sin(barPhase + i * 0.9f) + 1f) * 0.5f))
                    Box(
                        modifier = Modifier
                            .width(7.dp)
                            .height((16f * hFrac).dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(colors[i])
                            .border(1.3.dp, Color(0xFF111111), RoundedCornerShape(3.dp))
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp
                ),
                color = tokens.palette.ink,
                textAlign = TextAlign.Center
            )
            if (!subLabel.isNullOrBlank()) {
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.palette.inkMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Cute bouncy Mascot Corner Peek when navigating between app tabs/destinations.
 */
@Composable
fun BounzeMascotNavPeek(
    destinationLabel: String,
    triggerNonce: Long,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(triggerNonce) {
        if (triggerNonce > 0L) {
            visible = true
            delay(1_150L)
            visible = false
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            initialOffsetY = { it / 2 },
            animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium)
        ) + fadeIn(tween(150)) + scaleIn(initialScale = 0.82f),
        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(tween(220)) + scaleOut(targetScale = 0.85f),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(tokens.palette.accent)
                .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BounzeMascotCanvas(
                mood = BounzyMood.HAPPY_BOUNCE,
                accentColor = Color(0xFFFFD84D),
                secondaryColor = Color(0xFFFF9DE2),
                modifier = Modifier.size(30.dp)
            )
            Text(
                text = destinationLabel.uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp
                ),
                color = Color(0xFF111111)
            )
        }
    }
}

// =========================================================================
// POWERAMP-STYLE FIRST-TIME INTERACTIVE COACH MARKS WITH CURVED ARROWS
// =========================================================================

enum class CoachArrowDirection {
    UP_LEFT,
    UP_RIGHT,
    DOWN_LEFT,
    DOWN_RIGHT,
    DOWN_CENTER,
    UP_CENTER
}

data class BounzeCoachStep(
    val title: String,
    val description: String,
    val arrowDirection: CoachArrowDirection = CoachArrowDirection.DOWN_CENTER,
    val badge: String = "TIP"
)

object BounzeCoachMarkStore {
    private const val PREF_NAME = "bounze_coach_marks_v1"

    fun hasSeen(context: Context, screenId: String): Boolean =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getBoolean("seen_$screenId", false)

    fun markSeen(context: Context, screenId: String) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean("seen_$screenId", true)
            .apply()
    }

    fun resetAll(context: Context) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }

    val librarySteps = listOf(
        BounzeCoachStep(
            title = "Swipe & Fast-Jump Index",
            description = "Drag along the Neo-Brutal A–Z rail on the right edge to jump straight to any song with instant haptic feedback.",
            arrowDirection = CoachArrowDirection.UP_RIGHT,
            badge = "LIBRARY"
        ),
        BounzeCoachStep(
            title = "Albums, CDs & Folder Art",
            description = "Switch shelves up top! Folder cover.jpg artwork powers Album & CD views while every track keeps its own embedded art.",
            arrowDirection = CoachArrowDirection.UP_LEFT,
            badge = "SHELVES"
        ),
        BounzeCoachStep(
            title = "Tap Mini Player to Open Stage",
            description = "Tap or swipe up the Now Playing bar below for Spinning Vinyl, DJ Decks, Live Voice-Synced Lyrics, and Studio FX!",
            arrowDirection = CoachArrowDirection.DOWN_CENTER,
            badge = "STAGE"
        )
    )

    val dspSteps = listOf(
        BounzeCoachStep(
            title = "True Rotary Bass & Treble Knobs",
            description = "Spin your finger circularly around any knob (or drag up/down) for razor-accurate studio tone shaping. Double-tap to reset!",
            arrowDirection = CoachArrowDirection.UP_LEFT,
            badge = "DSP STUDIO"
        ),
        BounzeCoachStep(
            title = "Studio Karaoke & 10-Band EQ",
            description = "Phase-coherent vocal removal keeps kick, bass & stereo instruments punchy while removing centered vocals cleanly.",
            arrowDirection = CoachArrowDirection.DOWN_CENTER,
            badge = "KARAOKE"
        )
    )

    val searchSteps = listOf(
        BounzeCoachStep(
            title = "Universal Instant Search",
            description = "Search local songs, Official Audio, Official Music Videos, Complete Artist Discographies, and Lyrics from one unified bar!",
            arrowDirection = CoachArrowDirection.UP_CENTER,
            badge = "SEARCH"
        ),
        BounzeCoachStep(
            title = "1-Tap Audio, Video & Lyrics",
            description = "Every result keeps Play, Official MV, and Synced Lyrics aligned cleanly on the right across every filter tab.",
            arrowDirection = CoachArrowDirection.DOWN_RIGHT,
            badge = "ACTIONS"
        )
    )

    val exploreSteps = listOf(
        BounzeCoachStep(
            title = "BOUNZE! Replay, Radio & Live TV",
            description = "Launch your animated Spotify-style BOUNZE! Replay story, 32+ global Live TV networks, 160+ HD Radio stations, and Song Detector!",
            arrowDirection = CoachArrowDirection.UP_LEFT,
            badge = "STUDIO HUB"
        ),
        BounzeCoachStep(
            title = "Quick Dark Mode & Search",
            description = "Use the top-right Sun/Moon, Search, and Settings buttons anytime — tuned for crystal-clear contrast in both Light & Dark themes.",
            arrowDirection = CoachArrowDirection.UP_RIGHT,
            badge = "CONTROLS"
        )
    )

    val playerSteps = listOf(
        BounzeCoachStep(
            title = "Interactive Stage Styles",
            description = "Tap the Stage badge to swap between Spinning Vinyl (pauses right where it stops!), Dual DJ Deck, Risograph Art & Audio Visualizers.",
            arrowDirection = CoachArrowDirection.UP_CENTER,
            badge = "STAGE"
        ),
        BounzeCoachStep(
            title = "Real Audio-Structure Seekbar",
            description = "The waveform mirrors the song's actual drops, verses & bridges. Tap Lyrics for voice-locked syllable sync & auto-generated captions!",
            arrowDirection = CoachArrowDirection.DOWN_CENTER,
            badge = "PLAYBACK"
        )
    )
}

/**
 * Poweramp-style First-Time Interactive Coach Mark Overlay with hand-drawn curved arrows
 * and Bounzy mascot guide. Automatically shows once per screen and can be replayed from Settings.
 */
@Composable
fun BounzeCoachMarkOverlay(
    screenId: String,
    steps: List<BounzeCoachStep>,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (!enabled || steps.isEmpty()) return
    val context = LocalContext.current
    val view = LocalView.current
    val tokens = LocalOrngTokens.current

    var visible by remember(screenId) { mutableStateOf(!BounzeCoachMarkStore.hasSeen(context, screenId)) }
    var stepIndex by remember(screenId) { mutableIntStateOf(0) }

    if (!visible) return
    val step = steps[stepIndex.coerceIn(0, steps.lastIndex)]
    val isLast = stepIndex >= steps.lastIndex

    val cardAlignment = when (step.arrowDirection) {
        CoachArrowDirection.UP_LEFT, CoachArrowDirection.UP_RIGHT, CoachArrowDirection.UP_CENTER -> Alignment.TopCenter
        CoachArrowDirection.DOWN_LEFT, CoachArrowDirection.DOWN_RIGHT, CoachArrowDirection.DOWN_CENTER -> Alignment.BottomCenter
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xB8090B12))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                if (isLast) {
                    BounzeCoachMarkStore.markSeen(context, screenId)
                    visible = false
                } else {
                    stepIndex++
                }
            }
            .padding(horizontal = 20.dp, vertical = 96.dp),
        contentAlignment = cardAlignment
    ) {
        Column(
            modifier = Modifier.widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Curved hand-drawn ink arrow pointing UP when tip is anchored near top
            if (step.arrowDirection == CoachArrowDirection.UP_LEFT ||
                step.arrowDirection == CoachArrowDirection.UP_RIGHT ||
                step.arrowDirection == CoachArrowDirection.UP_CENTER
            ) {
                HandDrawnCoachArrow(direction = step.arrowDirection)
            }

            // Neo-Brutal callout card with Bounzy mascot guide
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 5.dp, y = 5.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFFCCFF00))
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF151824))
                        .border(2.6.dp, Color(0xFFCCFF00), RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BounzeMascotCanvas(
                            mood = BounzyMood.WINK_GUIDE,
                            accentColor = Color(0xFFCCFF00),
                            secondaryColor = Color(0xFFFF9DE2),
                            modifier = Modifier.size(48.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFFFF9DE2))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "${step.badge} · ${stepIndex + 1}/${steps.size}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 9.5.sp
                                        ),
                                        color = Color(0xFF111111)
                                    )
                                }
                            }
                            Text(
                                text = step.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color.White
                            )
                        }
                    }

                    Text(
                        text = step.description,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                        color = Color(0xFFE2E8F0)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SKIP GUIDE",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color(0xFF94A3B8),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    BounzeCoachMarkStore.markSeen(context, screenId)
                                    visible = false
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                            steps.indices.forEach { idx ->
                                Box(
                                    modifier = Modifier
                                        .size(if (idx == stepIndex) 9.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(if (idx == stepIndex) Color(0xFFCCFF00) else Color(0xFF475569))
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFCCFF00))
                                .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                .bouncyClick {
                                    if (isLast) {
                                        BounzeCoachMarkStore.markSeen(context, screenId)
                                        visible = false
                                    } else {
                                        stepIndex++
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = if (isLast) "GOT IT!" else "NEXT ▸",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color(0xFF111111)
                            )
                        }
                    }
                }
            }

            // Curved hand-drawn ink arrow pointing DOWN when tip is anchored near bottom
            if (step.arrowDirection == CoachArrowDirection.DOWN_LEFT ||
                step.arrowDirection == CoachArrowDirection.DOWN_RIGHT ||
                step.arrowDirection == CoachArrowDirection.DOWN_CENTER
            ) {
                HandDrawnCoachArrow(direction = step.arrowDirection)
            }
        }
    }
}

@Composable
private fun HandDrawnCoachArrow(direction: CoachArrowDirection) {
    Canvas(modifier = Modifier.size(width = 160.dp, height = 56.dp)) {
        val w = size.width
        val h = size.height
        val color = Color(0xFFCCFF00)
        val stroke = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path()
        val tip: Offset
        val wing1: Offset
        val wing2: Offset

        when (direction) {
            CoachArrowDirection.UP_LEFT -> {
                path.moveTo(w * 0.56f, h * 0.92f)
                path.quadraticTo(w * 0.28f, h * 0.65f, w * 0.22f, h * 0.14f)
                tip = Offset(w * 0.22f, h * 0.14f)
                wing1 = Offset(w * 0.12f, h * 0.34f)
                wing2 = Offset(w * 0.33f, h * 0.28f)
            }
            CoachArrowDirection.UP_RIGHT -> {
                path.moveTo(w * 0.44f, h * 0.92f)
                path.quadraticTo(w * 0.72f, h * 0.65f, w * 0.78f, h * 0.14f)
                tip = Offset(w * 0.78f, h * 0.14f)
                wing1 = Offset(w * 0.67f, h * 0.28f)
                wing2 = Offset(w * 0.88f, h * 0.34f)
            }
            CoachArrowDirection.UP_CENTER -> {
                path.moveTo(w * 0.54f, h * 0.92f)
                path.quadraticTo(w * 0.44f, h * 0.52f, w * 0.50f, h * 0.12f)
                tip = Offset(w * 0.50f, h * 0.12f)
                wing1 = Offset(w * 0.40f, h * 0.32f)
                wing2 = Offset(w * 0.60f, h * 0.32f)
            }
            CoachArrowDirection.DOWN_LEFT -> {
                path.moveTo(w * 0.56f, h * 0.08f)
                path.quadraticTo(w * 0.28f, h * 0.35f, w * 0.22f, h * 0.86f)
                tip = Offset(w * 0.22f, h * 0.86f)
                wing1 = Offset(w * 0.12f, h * 0.66f)
                wing2 = Offset(w * 0.33f, h * 0.72f)
            }
            CoachArrowDirection.DOWN_RIGHT -> {
                path.moveTo(w * 0.44f, h * 0.08f)
                path.quadraticTo(w * 0.72f, h * 0.35f, w * 0.78f, h * 0.86f)
                tip = Offset(w * 0.78f, h * 0.86f)
                wing1 = Offset(w * 0.67f, h * 0.72f)
                wing2 = Offset(w * 0.88f, h * 0.66f)
            }
            CoachArrowDirection.DOWN_CENTER -> {
                path.moveTo(w * 0.46f, h * 0.08f)
                path.quadraticTo(w * 0.56f, h * 0.48f, w * 0.50f, h * 0.88f)
                tip = Offset(w * 0.50f, h * 0.88f)
                wing1 = Offset(w * 0.40f, h * 0.68f)
                wing2 = Offset(w * 0.60f, h * 0.68f)
            }
        }
        drawPath(path, color = color, style = stroke)
        drawLine(color, tip, wing1, strokeWidth = stroke.width, cap = StrokeCap.Round)
        drawLine(color, tip, wing2, strokeWidth = stroke.width, cap = StrokeCap.Round)
    }
}
