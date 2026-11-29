package com.example.orng.companion

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.audio.AudioTelemetry
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class DuolingoCartoonScene(
    val id: String,
    val title: String,
    val line: String,
    val topBg: Color,
    val bottomBg: Color,
    val stagePropColor: Color
) {
    CANDY_DINER(
        id = "candy_diner",
        title = "Candy Jam",
        line = "Bounce to every beat!",
        topBg = Color(0xFFFFD6EC),
        bottomBg = Color(0xFFFFF4C7),
        stagePropColor = Color(0xFFFF5992)
    ),
    CLOUD_PARADE(
        id = "cloud_parade",
        title = "Cloud Parade",
        line = "Dreamy Hi-Res skies!",
        topBg = Color(0xFFD6F3FF),
        bottomBg = Color(0xFFE7DEFF),
        stagePropColor = Color(0xFF8367FF)
    ),
    ARCADE_DJ(
        id = "arcade_dj",
        title = "Arcade DJ",
        line = "Pixel beats + combo glow!",
        topBg = Color(0xFFD6F76D),
        bottomBg = Color(0xFF9BF6FF),
        stagePropColor = Color(0xFF1F162C)
    ),
    COZY_STUDY(
        id = "cozy_study",
        title = "Study Café",
        line = "Sip tea & focus strong!",
        topBg = Color(0xFFFFE5CC),
        bottomBg = Color(0xFFD5F5E3),
        stagePropColor = Color(0xFF4CAF50)
    )
}

@Composable
fun DuolingoCartoonStage(
    buddyId: String,
    isPlaying: Boolean,
    bpm: Int,
    telemetry: AudioTelemetry,
    moodState: CompanionMoodState,
    reducedMotion: Boolean,
    sceneIndex: Int,
    onCycleScene: () -> Unit,
    onTapStage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val scene = DuolingoCartoonScene.entries[sceneIndex.mod(DuolingoCartoonScene.entries.size)]
    val buddy = remember(buddyId) { CompanionCatalog.buddyById(buddyId) }

    var tapPopCount by remember { mutableIntStateOf(0) }
    var activeCheerBubble by remember { mutableStateOf<String?>(null) }

    val inf = rememberInfiniteTransition(label = "duolingo_stage_inf")
    val rawPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isPlaying) (48000 / bpm.coerceIn(60, 180)).coerceIn(360, 1200) else 2200,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "cartoon_cycle"
    )
    val phase = if (reducedMotion) 0f else rawPhase
    val popScale by animateFloatAsState(
        targetValue = if (tapPopCount > 0) 1.04f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "stage_pop"
    )

    LaunchedEffect(tapPopCount) {
        if (tapPopCount > 0) {
            delay(2200L)
            activeCheerBubble = null
        }
    }

    val cheerLines = remember(scene, moodState) {
        listOf(
            scene.line,
            "${buddy.name}: ${moodState.badgeText}",
            "Tap buddy for confetti!",
            "Crisp offline groove!"
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(tokens.cardRadius))
            .background(Brush.verticalGradient(listOf(scene.topBg, scene.bottomBg)))
            .border(tokens.borderWidth, tokens.palette.ink, RoundedCornerShape(tokens.cardRadius))
            .testTag("duolingo_cartoon_stage")
            .clickable {
                tapPopCount++
                activeCheerBubble = cheerLines[tapPopCount % cheerLines.size]
                onTapStage()
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val outline = Color(0xFF1A1526)
            val pulse = if (isPlaying && !reducedMotion) (telemetry.beatPulse * 0.65f + 0.35f) else 0.12f

            // Retro sun / arcade arches in background
            drawCircle(
                color = Color.White.copy(alpha = 0.55f),
                radius = w * 0.24f + pulse * 10f,
                center = Offset(w * 0.5f, h * 0.44f)
            )
            drawCircle(
                color = scene.stagePropColor.copy(alpha = 0.16f),
                radius = w * 0.34f + pulse * 14f,
                center = Offset(w * 0.5f, h * 0.44f)
            )

            // Scene floor stage + bouncing equalizer blocks
            val floorY = h * 0.77f
            drawRect(
                color = tokens.palette.surface.copy(alpha = 0.92f),
                topLeft = Offset(0f, floorY),
                size = Size(w, h - floorY)
            )
            drawLine(outline, Offset(0f, floorY), Offset(w, floorY), strokeWidth = 5f)

            val eqCount = 12
            val barSlot = w / eqCount
            val paletteBars = listOf(
                Color(0xFFFF5992),
                Color(0xFFC5F846),
                Color(0xFF7AE8FF),
                Color(0xFFFFD166),
                Color(0xFF9E7BFF)
            )
            for (i in 0 until eqCount) {
                val energy = if (isPlaying) {
                    (0.28f + 0.65f * abs(sin(phase + i * 0.65f)) * (0.5f + telemetry.bassEnergy)).coerceIn(0.2f, 1f)
                } else 0.22f
                val bh = (h * 0.13f) * energy
                val bx = i * barSlot + barSlot * 0.18f
                val bw = barSlot * 0.64f
                val col = paletteBars[i % paletteBars.size]
                drawRoundRect(
                    color = col,
                    topLeft = Offset(bx, floorY - bh),
                    size = Size(bw, bh),
                    cornerRadius = CornerRadius(8f, 8f)
                )
                drawRoundRect(
                    color = outline,
                    topLeft = Offset(bx, floorY - bh),
                    size = Size(bw, bh),
                    cornerRadius = CornerRadius(8f, 8f),
                    style = Stroke(2.4f)
                )
            }

            // Floating comic sparkles & music bubbles
            for (i in 0 until 6) {
                val fx = w * (0.12f + i * 0.155f)
                val fy = h * 0.18f + sin(phase + i * 1.1f) * 12f
                val col = paletteBars[(i + sceneIndex) % paletteBars.size]
                drawCircle(col, radius = 9f + pulse * 4f, center = Offset(fx, fy))
                drawCircle(outline, radius = 9f + pulse * 4f, center = Offset(fx, fy), style = Stroke(2.2f))
            }

            // Left DJ Turntable / Arcade Prop
            val propCx = w * 0.22f
            val propCy = floorY - 26.dp.toPx()
            drawRoundRect(
                color = Color(0xFFFFFBF4),
                topLeft = Offset(propCx - 34.dp.toPx(), propCy - 18.dp.toPx()),
                size = Size(68.dp.toPx(), 38.dp.toPx()),
                cornerRadius = CornerRadius(12f, 12f)
            )
            drawRoundRect(
                color = outline,
                topLeft = Offset(propCx - 34.dp.toPx(), propCy - 18.dp.toPx()),
                size = Size(68.dp.toPx(), 38.dp.toPx()),
                cornerRadius = CornerRadius(12f, 12f),
                style = Stroke(3.2f)
            )
            rotate(degrees = if (isPlaying) phase * 57f else 0f, pivot = Offset(propCx - 8.dp.toPx(), propCy)) {
                drawCircle(Color(0xFF231D2D), radius = 14.dp.toPx(), center = Offset(propCx - 8.dp.toPx(), propCy))
                drawCircle(scene.stagePropColor, radius = 5.dp.toPx(), center = Offset(propCx - 8.dp.toPx(), propCy))
            }

            // Primary Duolingo-style Bouncing Hero Cartoon Character
            val heroX = w * 0.52f
            val hop = if (isPlaying && !reducedMotion) -abs(sin(phase)) * (16f + telemetry.beatPulse * 14f) else sin(phase) * 3f
            val heroY = floorY - 54.dp.toPx() + hop
            val tilt = if (isPlaying && !reducedMotion) sin(phase) * 7f else 0f
            val isBlinking = sin(phase * 0.5f) > 0.94f

            // Ground shadow under hero
            val shadowScale = (1f - abs(hop) / 70f).coerceIn(0.62f, 1f)
            drawOval(
                color = outline.copy(alpha = 0.28f),
                topLeft = Offset(heroX - 38.dp.toPx() * shadowScale, floorY - 6.dp.toPx()),
                size = Size(76.dp.toPx() * shadowScale, 12.dp.toPx())
            )

            rotate(degrees = tilt, pivot = Offset(heroX, heroY)) {
                drawDuolingoCartoonCharacter(
                    primaryColor = buddy.primaryColor,
                    cheekColor = buddy.cheekColor,
                    shoeColor = scene.stagePropColor,
                    outline = outline,
                    cx = heroX,
                    cy = heroY,
                    radius = 44.dp.toPx() * popScale,
                    phase = phase,
                    isPlaying = isPlaying,
                    isSinging = moodState == CompanionMoodState.SINGING || isPlaying,
                    isBlinking = isBlinking
                )
            }

            // Side Mini Mascot Pal cheering on the right
            val palX = w * 0.82f
            val palHop = if (isPlaying && !reducedMotion) -abs(cos(phase)) * 12f else 0f
            val palY = floorY - 32.dp.toPx() + palHop
            drawDuolingoCartoonCharacter(
                primaryColor = Color(0xFFC5F846),
                cheekColor = Color(0xFFFF80AB),
                shoeColor = Color(0xFF7B61FF),
                outline = outline,
                cx = palX,
                cy = palY,
                radius = 24.dp.toPx(),
                phase = phase + 1.4f,
                isPlaying = isPlaying,
                isSinging = false,
                isBlinking = false
            )
        }

        // Top Stage Pills (Scene Switcher + Mood Badge)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.92f))
                    .border(2.dp, Color(0xFF1A1526), RoundedCornerShape(50))
                    .clickable { onCycleScene() }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${scene.title} · Switch",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color(0xFF1A1526)
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFFC5F846))
                    .border(2.dp, Color(0xFF1A1526), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (isPlaying) "$bpm BPM · GROOVING" else "TAP TO PLAY",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.ExtraBold),
                    color = Color(0xFF1A1526)
                )
            }
        }

        // Bouncy Speech Bubble on Tap or Active Groove
        val bubble = activeCheerBubble ?: if (isPlaying) scene.line else null
        AnimatedVisibility(
            visible = bubble != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White)
                    .border(2.dp, Color(0xFF1A1526), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    text = bubble.orEmpty(),
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Bold),
                    color = Color(0xFF1A1526),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun DrawScope.drawDuolingoCartoonCharacter(
    primaryColor: Color,
    cheekColor: Color,
    shoeColor: Color,
    outline: Color,
    cx: Float,
    cy: Float,
    radius: Float,
    phase: Float,
    isPlaying: Boolean,
    isSinging: Boolean,
    isBlinking: Boolean
) {
    val armWave = if (isPlaying) sin(phase * 1.5f) * radius * 0.45f else radius * 0.1f
    val limbW = (radius * 0.15f).coerceAtLeast(3.5f)

    // Legs + Sneakers
    drawLine(outline, Offset(cx - radius * 0.30f, cy + radius * 0.65f), Offset(cx - radius * 0.34f, cy + radius * 1.15f), strokeWidth = limbW, cap = StrokeCap.Round)
    drawLine(outline, Offset(cx + radius * 0.30f, cy + radius * 0.65f), Offset(cx + radius * 0.34f, cy + radius * 1.15f), strokeWidth = limbW, cap = StrokeCap.Round)
    drawRoundRect(shoeColor, Offset(cx - radius * 0.56f, cy + radius * 1.04f), Size(radius * 0.38f, radius * 0.22f), CornerRadius(10f, 10f))
    drawRoundRect(outline, Offset(cx - radius * 0.56f, cy + radius * 1.04f), Size(radius * 0.38f, radius * 0.22f), CornerRadius(10f, 10f), style = Stroke(3f))
    drawRoundRect(shoeColor, Offset(cx + radius * 0.18f, cy + radius * 1.04f), Size(radius * 0.38f, radius * 0.22f), CornerRadius(10f, 10f))
    drawRoundRect(outline, Offset(cx + radius * 0.18f, cy + radius * 1.04f), Size(radius * 0.38f, radius * 0.22f), CornerRadius(10f, 10f), style = Stroke(3f))

    // Waving Noodle Arms
    drawLine(outline, Offset(cx - radius * 0.78f, cy + radius * 0.1f), Offset(cx - radius * 1.25f, cy - armWave), strokeWidth = limbW, cap = StrokeCap.Round)
    drawCircle(primaryColor, radius * 0.16f, Offset(cx - radius * 1.25f, cy - armWave))
    drawCircle(outline, radius * 0.16f, Offset(cx - radius * 1.25f, cy - armWave), style = Stroke(2.8f))

    drawLine(outline, Offset(cx + radius * 0.78f, cy + radius * 0.1f), Offset(cx + radius * 1.25f, cy + armWave * 0.8f - radius * 0.2f), strokeWidth = limbW, cap = StrokeCap.Round)
    drawCircle(primaryColor, radius * 0.16f, Offset(cx + radius * 1.25f, cy + armWave * 0.8f - radius * 0.2f))
    drawCircle(outline, radius * 0.16f, Offset(cx + radius * 1.25f, cy + armWave * 0.8f - radius * 0.2f), style = Stroke(2.8f))

    // Rounded Owl/Mascot Ears + Body
    val earL = Path().apply {
        moveTo(cx - radius * 0.72f, cy - radius * 0.35f)
        lineTo(cx - radius * 0.55f, cy - radius * 1.02f)
        lineTo(cx - radius * 0.14f, cy - radius * 0.74f)
        close()
    }
    val earR = Path().apply {
        moveTo(cx + radius * 0.72f, cy - radius * 0.35f)
        lineTo(cx + radius * 0.55f, cy - radius * 1.02f)
        lineTo(cx + radius * 0.14f, cy - radius * 0.74f)
        close()
    }
    drawPath(earL, primaryColor)
    drawPath(earL, outline, style = Stroke(3.6f))
    drawPath(earR, primaryColor)
    drawPath(earR, outline, style = Stroke(3.6f))

    drawOval(primaryColor, Offset(cx - radius * 0.92f, cy - radius * 0.82f), Size(radius * 1.84f, radius * 1.64f))
    drawOval(outline, Offset(cx - radius * 0.92f, cy - radius * 0.82f), Size(radius * 1.84f, radius * 1.64f), style = Stroke(4f))

    // Belly highlight
    drawOval(Color.White.copy(alpha = 0.72f), Offset(cx - radius * 0.52f, cy + radius * 0.14f), Size(radius * 1.04f, radius * 0.54f))

    // Big Expressive Duolingo Eyes
    if (!isBlinking) {
        drawOval(Color.White, Offset(cx - radius * 0.50f, cy - radius * 0.42f), Size(radius * 0.40f, radius * 0.46f))
        drawOval(outline, Offset(cx - radius * 0.50f, cy - radius * 0.42f), Size(radius * 0.40f, radius * 0.46f), style = Stroke(2.8f))
        drawOval(Color.White, Offset(cx + radius * 0.10f, cy - radius * 0.42f), Size(radius * 0.40f, radius * 0.46f))
        drawOval(outline, Offset(cx + radius * 0.10f, cy - radius * 0.42f), Size(radius * 0.40f, radius * 0.46f), style = Stroke(2.8f))

        drawCircle(outline, radius * 0.12f, Offset(cx - radius * 0.28f, cy - radius * 0.16f))
        drawCircle(outline, radius * 0.12f, Offset(cx + radius * 0.28f, cy - radius * 0.16f))
        drawCircle(Color.White, radius * 0.045f, Offset(cx - radius * 0.32f, cy - radius * 0.21f))
        drawCircle(Color.White, radius * 0.045f, Offset(cx + radius * 0.24f, cy - radius * 0.21f))
    } else {
        drawLine(outline, Offset(cx - radius * 0.48f, cy - radius * 0.18f), Offset(cx - radius * 0.12f, cy - radius * 0.18f), strokeWidth = 3.5f, cap = StrokeCap.Round)
        drawLine(outline, Offset(cx + radius * 0.12f, cy - radius * 0.18f), Offset(cx + radius * 0.48f, cy - radius * 0.18f), strokeWidth = 3.5f, cap = StrokeCap.Round)
    }

    // Rosy cheeks
    drawOval(cheekColor.copy(alpha = 0.78f), Offset(cx - radius * 0.68f, cy - radius * 0.04f), Size(radius * 0.26f, radius * 0.15f))
    drawOval(cheekColor.copy(alpha = 0.78f), Offset(cx + radius * 0.42f, cy - radius * 0.04f), Size(radius * 0.26f, radius * 0.15f))

    // Expressive Singing / Smiling Beak-Mouth
    if (isSinging) {
        drawOval(Color(0xFFFFB74D), Offset(cx - radius * 0.18f, cy - radius * 0.08f), Size(radius * 0.36f, radius * 0.30f))
        drawOval(outline, Offset(cx - radius * 0.18f, cy - radius * 0.08f), Size(radius * 0.36f, radius * 0.30f), style = Stroke(2.6f))
        drawOval(Color(0xFFFF6E7F), Offset(cx - radius * 0.10f, cy + radius * 0.06f), Size(radius * 0.20f, radius * 0.12f))
    } else {
        drawArc(
            color = outline,
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(cx - radius * 0.20f, cy - radius * 0.02f),
            size = Size(radius * 0.40f, radius * 0.22f),
            style = Stroke(3.2f, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun DuolingoPromptMascot(
    headline: String,
    message: String,
    badgeText: String,
    buddyId: String = "rubber_cloud",
    onTapMascot: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val buddy = remember(buddyId) { CompanionCatalog.buddyById(buddyId) }
    val inf = rememberInfiniteTransition(label = "prompt_mascot")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1900, easing = LinearEasing), RepeatMode.Restart),
        label = "mascot_wave"
    )
    val shape = RoundedCornerShape(tokens.cardRadius)

    Box(modifier = modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 4.dp, y = 4.dp)
                .background(tokens.palette.ink, shape)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Brush.horizontalGradient(listOf(tokens.palette.cardHighlight, tokens.palette.accent2)))
                .border(tokens.borderWidth, tokens.palette.ink, shape)
                .clickable { onTapMascot() }
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Canvas(modifier = Modifier.size(72.dp)) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.46f + sin(phase) * 3f
                drawDuolingoCartoonCharacter(
                    primaryColor = buddy.primaryColor,
                    cheekColor = buddy.cheekColor,
                    shoeColor = tokens.palette.accent,
                    outline = Color(0xFF1A1526),
                    cx = cx,
                    cy = cy,
                    radius = size.minDimension * 0.32f,
                    phase = phase,
                    isPlaying = true,
                    isSinging = false,
                    isBlinking = sin(phase * 0.5f) > 0.92f
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White)
                        .border(1.6.dp, Color(0xFF1A1526), RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.ExtraBold),
                        color = Color(0xFF1A1526)
                    )
                }
                Text(
                    text = headline,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.ExtraBold),
                    color = Color(0xFF1A1526),
                    maxLines = 2
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF282038),
                    maxLines = 3
                )
            }
        }
    }
}
