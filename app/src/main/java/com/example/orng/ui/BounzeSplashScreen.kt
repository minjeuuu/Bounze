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
 * Official Animated Bounzy Mascot wrapper for legacy call sites across Empty States, Queue & Settings.
 * Always renders the authentic official BounzeMascotCanvas (never the old boxy placeholder).
 */
@Composable
fun NeoBrutalWinkingMascot(
    size: Dp = 128.dp,
    isWinking: Boolean = true,
    beatPulse: Float = 0.4f,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    BounzeMascotCanvas(
        mood = if (isWinking) BounzyMood.WINK_GUIDE else BounzyMood.HAPPY_BOUNCE,
        accentColor = Color(0xFFCCFF00),
        secondaryColor = Color(0xFFFF4D9E),
        forceLightRim = tokens.palette.isDark,
        stableBodyColor = true,
        modifier = modifier.size(size)
    )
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
    val heroScale = remember { Animatable(0.32f) }
    val heroDropY = remember { Animatable(-210f) }
    val heroRotation = remember { Animatable(-18f) }
    val landingImpact = remember { Animatable(0f) }
    val tapSpin = remember { Animatable(0f) }
    val tapHop = remember { Animatable(0f) }
    val tapBurst = remember { Animatable(0f) }
    val finaleConfetti = remember { Animatable(0f) }
    var tapCount by remember { mutableIntStateOf(0) }
    var statusLabel by remember { mutableStateOf("BOOTING HI-RES AUDIO ENGINE...") }

    val letters = remember { listOf("B", "O", "U", "N", "Z", "E", "!") }
    val letterScales = remember { List(letters.size) { Animatable(0f) } }
    val letterTapJumps = remember { List(letters.size) { Animatable(0f) } }

    fun triggerPlayfulBounce() {
        tapCount++
        runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
        scope.launch {
            launch {
                tapHop.snapTo(0f)
                tapHop.animateTo(-54f, spring(dampingRatio = 0.36f, stiffness = 580f))
                tapHop.animateTo(0f, spring(dampingRatio = 0.44f, stiffness = 340f))
            }
            launch {
                tapSpin.snapTo(0f)
                tapSpin.animateTo(
                    targetValue = if (tapCount % 2 == 0) -360f else 360f,
                    animationSpec = spring(dampingRatio = 0.56f, stiffness = 230f)
                )
            }
            launch {
                tapBurst.snapTo(0.01f)
                tapBurst.animateTo(1f, tween(580, easing = FastOutSlowInEasing))
                tapBurst.snapTo(0f)
            }
        }
    }

    fun triggerLetterPop(idx: Int) {
        if (idx !in letterTapJumps.indices) return
        runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
        scope.launch {
            val anim = letterTapJumps[idx]
            anim.snapTo(0f)
            anim.animateTo(-24f, spring(dampingRatio = 0.38f, stiffness = 680f))
            anim.animateTo(0f, spring(dampingRatio = 0.48f, stiffness = 360f))
        }
    }

    val inf = rememberInfiniteTransition(label = "bounze_splash_motion")

    val beatPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 480, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "beat_phase"
    )

    val gridScroll by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "grid_scroll"
    )

    val stickerTilt by inf.animateFloat(
        initialValue = -9f,
        targetValue = 9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 640, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sticker_tilt"
    )

    val vinylSpin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_vinyl_spin"
    )

    val sunburstSpin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_sunburst_spin"
    )

    val shockwavePhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 960, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_shockwave"
    )

    val tapeScroll by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_tape_scroll"
    )

    val arc = abs(sin(beatPhase * PI)).toFloat()
    val mascotHopDp = -34f * arc
    val squashX = 1f + (1f - arc) * 0.19f - arc * 0.07f
    val squashY = 1f - (1f - arc) * 0.17f + arc * 0.12f
    val groundShadowScale = 0.48f + (1f - arc) * 0.52f
    val liveBeatPulse = (1f - arc).coerceIn(0.18f, 1f)
    val screenW = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
    val isCompactPhone = screenW < 385
    val isTabletSplash = screenW >= 720
    val stageBoxSize = when {
        isTabletSplash -> 364.dp
        isCompactPhone -> 252.dp
        else -> 304.dp
    }
    val letterW = when {
        isTabletSplash -> 54.dp
        isCompactPhone -> 35.dp
        else -> 42.dp
    }
    val letterH = when {
        isTabletSplash -> 66.dp
        isCompactPhone -> 45.dp
        else -> 52.dp
    }

    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect

        // Trampoline Drop-In Entrance with Elastic Bounce + Landing Impact Ripple!
        launch {
            heroDropY.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.42f,
                    stiffness = 280f
                )
            )
        }
        launch {
            heroScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.46f,
                    stiffness = 260f
                )
            )
        }
        launch {
            heroRotation.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.50f,
                    stiffness = 240f
                )
            )
        }
        launch {
            delay(180L)
            landingImpact.snapTo(0.01f)
            landingImpact.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
            landingImpact.snapTo(0f)
        }

        // Domino spring-pop of B-O-U-N-Z-E-! letters
        launch {
            delay(130L)
            letterScales.forEachIndexed { idx, anim ->
                launch {
                    delay(idx * 50L)
                    anim.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = 0.42f,
                            stiffness = 380f
                        )
                    )
                }
            }
        }

        // 5-Act Kinetic Boot Show
        progress.animateTo(0.22f, tween(480, easing = FastOutSlowInEasing))
        statusLabel = "BOUNZY DROPPING THE NEEDLE..."
        progress.animateTo(0.48f, tween(560, easing = FastOutSlowInEasing))
        statusLabel = "SPINNING 180G HI-RES VINYL..."
        progress.animateTo(0.76f, tween(580, easing = FastOutSlowInEasing))
        statusLabel = "CHARGING 10-BAND STUDIO DSP..."
        progress.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        statusLabel = "DROP THE BEAT! LET'S BOUNZE!"
        launch {
            finaleConfetti.snapTo(0.01f)
            finaleConfetti.animateTo(1f, tween(600, easing = FastOutSlowInEasing))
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
            // LAYER 1: Kinetic Neo-Brutalist Street-Poster Backdrop
            // (Rotating radial sunburst wedges + scrolling halftone dots + expanding beat shockwaves + confetti explosion!)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.44f
                val maxR = kotlin.math.hypot(size.width.toDouble(), size.height.toDouble()).toFloat()

                // 1a. Rotating high-energy radial sunburst wedges
                rotate(degrees = sunburstSpin, pivot = Offset(cx, cy)) {
                    val rays = 16
                    val stepDeg = 360f / rays
                    for (i in 0 until rays) {
                        val a1 = Math.toRadians((i * stepDeg).toDouble())
                        val a2 = Math.toRadians((i * stepDeg + stepDeg * 0.46f).toDouble())
                        val wedge = Path().apply {
                            moveTo(cx, cy)
                            lineTo(cx + (cos(a1) * maxR).toFloat(), cy + (sin(a1) * maxR).toFloat())
                            lineTo(cx + (cos(a2) * maxR).toFloat(), cy + (sin(a2) * maxR).toFloat())
                            close()
                        }
                        drawPath(
                            path = wedge,
                            color = when (i % 3) {
                                0 -> Color(0x30FFFBF0)
                                1 -> Color(0x16111111)
                                else -> Color(0x16FF4D9E)
                            }
                        )
                    }
                }

                // 1b. Drifting diagonal Neo-Brutalist halftone dot matrix
                val step = 26.dp.toPx()
                val shift = gridScroll * step
                var y = -step + shift
                while (y < size.height + step) {
                    var x = -step + shift
                    while (x < size.width + step) {
                        drawCircle(
                            color = Color(0x1B111111),
                            radius = 1.9.dp.toPx(),
                            center = Offset(x, y)
                        )
                        x += step
                    }
                    y += step
                }

                // 1c. Dual Expanding Beat Shockwave Rings + Landing Trampoline Ripple
                for (ring in 0..1) {
                    val p = (shockwavePhase + ring * 0.5f) % 1f
                    val rad = 76.dp.toPx() + p * (size.minDimension * 0.60f)
                    val alpha = ((1f - p) * 0.48f).coerceIn(0f, 0.52f)
                    drawCircle(
                        color = if (ring == 0) Color(0xFF111111).copy(alpha = alpha) else Color(0xFFFF4D9E).copy(alpha = alpha * 1.15f),
                        radius = rad,
                        center = Offset(cx, cy),
                        style = Stroke(width = (3.8f - p * 2.4f).coerceAtLeast(1.2f).dp.toPx())
                    )
                }
                if (landingImpact.value > 0.01f) {
                    val lp = landingImpact.value
                    drawCircle(
                        color = Color(0xFF111111).copy(alpha = (1f - lp) * 0.72f),
                        radius = 40.dp.toPx() + lp * size.minDimension * 0.55f,
                        center = Offset(cx, cy),
                        style = Stroke(width = (6f * (1f - lp)).coerceAtLeast(1.5f).dp.toPx())
                    )
                }

                // 1d. Orbiting pop-art sparks (vinyl dots, lightning diamonds, starbursts) bobbing to the beat
                val orbitAccents = listOf(
                    Triple(0.10f, 0.21f, Color(0xFFFF4D9E)),
                    Triple(0.90f, 0.20f, Color(0xFF7CD4FF)),
                    Triple(0.08f, 0.50f, Color(0xFFFFD84D)),
                    Triple(0.92f, 0.49f, Color(0xFFC7B8FF)),
                    Triple(0.12f, 0.72f, Color(0xFFFFFBF0)),
                    Triple(0.88f, 0.71f, Color(0xFFFF4D9E))
                )
                orbitAccents.forEachIndexed { idx, (fx, fy, col) ->
                    val bob = sin(beatPhase * 2 * PI + idx * 1.15).toFloat() * 11.dp.toPx()
                    val ox = size.width * fx
                    val oy = size.height * fy + bob
                    val r = (9.5f + (idx % 2) * 2.5f).dp.toPx()
                    if (idx % 3 == 0) {
                        drawCircle(Color(0xFF111111), radius = r, center = Offset(ox + 2.5.dp.toPx(), oy + 2.5.dp.toPx()))
                        drawCircle(col, radius = r, center = Offset(ox, oy))
                        drawCircle(Color(0xFF111111), radius = r, center = Offset(ox, oy), style = Stroke(2.2.dp.toPx()))
                    } else {
                        val star = Path().apply {
                            val pts = 8
                            for (k in 0 until pts) {
                                val ang = (k * PI / 4.0) + sunburstSpin * 0.025
                                val rr = if (k % 2 == 0) r * 1.52f else r * 0.56f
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

                // 1e. Playful Tap-Spark Explosion & 100% Supernova Confetti Pop (Stars + Mini Vinyls + Ribbons!)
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
                    val count = if (finaleConfetti.value > 0.01f) 30 else 18
                    for (i in 0 until count) {
                        val ang = (i.toDouble() / count) * 2.0 * PI + (tapCount * 0.52)
                        val spd = (128f + (i % 5) * 42f).dp.toPx()
                        val grav = 118.dp.toPx() * burstT * burstT
                        val px = cx + (cos(ang) * spd * burstT).toFloat()
                        val py = cy + (sin(ang) * spd * burstT).toFloat() + grav
                        val sz = (8.2f + (i % 3) * 3.2f).dp.toPx() * (1f - burstT * 0.28f)
                        val alpha = (1f - (burstT - 0.56f).coerceAtLeast(0f) * 2.2f).coerceIn(0f, 1f)
                        val cCol = confettiPalette[i % confettiPalette.size]
                        when (i % 3) {
                            0 -> {
                                val dPath = Path().apply {
                                    moveTo(px, py - sz)
                                    lineTo(px + sz * 0.85f, py)
                                    lineTo(px, py + sz)
                                    lineTo(px - sz * 0.85f, py)
                                    close()
                                }
                                drawPath(dPath, cCol.copy(alpha = alpha))
                                drawPath(dPath, Color(0xFF111111).copy(alpha = alpha), style = Stroke(1.9.dp.toPx()))
                            }
                            1 -> {
                                // Mini flying vinyl record confetti!
                                drawCircle(Color(0xFF111111).copy(alpha = alpha), radius = sz * 0.85f, center = Offset(px, py))
                                drawCircle(cCol.copy(alpha = alpha), radius = sz * 0.36f, center = Offset(px, py))
                            }
                            else -> {
                                drawRoundRect(
                                    color = cCol.copy(alpha = alpha),
                                    topLeft = Offset(px - sz, py - sz * 0.45f),
                                    size = Size(sz * 2f, sz * 0.9f),
                                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                )
                                drawRoundRect(
                                    color = Color(0xFF111111).copy(alpha = alpha),
                                    topLeft = Offset(px - sz, py - sz * 0.45f),
                                    size = Size(sz * 2f, sz * 0.9f),
                                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                                    style = Stroke(1.6.dp.toPx())
                                )
                            }
                        }
                    }
                }
            }

            // LAYER 2A: Top Kinetic Angled Street-Poster Marquee Tape (Scrolling LEFT)
            val topTapeText = "★ BOUNZE! HI-RES AUDIO  ★  10-BAND STUDIO DSP  ★  VOCAL SYNC  ★  KARAOKE STUDIO  ★  BOUNZE! HI-RES AUDIO  ★  10-BAND STUDIO DSP  ★  VOCAL SYNC  "
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 50.dp)
                    .fillMaxWidth()
                    .graphicsLayer { rotationZ = -1.8f; scaleX = 1.08f }
                    .background(Color(0xFF111111))
                    .border(2.2.dp, Color(0xFFFFFBF0))
                    .padding(vertical = 5.dp)
                    .clipToBounds()
            ) {
                Text(
                    text = topTapeText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.5.sp,
                        letterSpacing = 1.2.sp
                    ),
                    color = Color(0xFFCCFF00),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.offset(x = (-(tapeScroll * 320f)).dp)
                )
            }

            // LAYER 2B: Bottom Counter-Scrolling Hot-Pink Poster Tape (Scrolling RIGHT above VU Console!)
            val botTapeText = "★ TAP BOUNZY TO FLIP!  ★  TAP LETTERS TO BOUNCE!  ★  36 WIDGETS  ★  28 STAGES  ★  TAP BOUNZY TO FLIP!  ★  TAP LETTERS TO BOUNCE!  "
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 86.dp)
                    .fillMaxWidth()
                    .graphicsLayer { rotationZ = 1.5f; scaleX = 1.08f }
                    .background(Color(0xFFFF4D9E))
                    .border(2.2.dp, Color(0xFF111111))
                    .padding(vertical = 4.dp)
                    .clipToBounds()
            ) {
                Text(
                    text = botTapeText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.sp,
                        letterSpacing = 1.1.sp
                    ),
                    color = Color(0xFF111111),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.offset(x = (-320f + tapeScroll * 320f).dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 580.dp)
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

                // ICONIC KINETIC CENTER STAGE: Spinning 180g Turntable + Pivoting Tonearm + 9-Bar Spectrum + Interactive Bounzy Show!
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (isCompactPhone) 14.dp else 18.dp),
                    modifier = Modifier
                        .padding(top = 18.dp, bottom = 20.dp)
                        .graphicsLayer {
                            translationY = heroDropY.value
                            scaleX = heroScale.value
                            scaleY = heroScale.value
                            rotationZ = heroRotation.value
                        }
                ) {
                    Box(
                        modifier = Modifier.size(stageBoxSize),
                        contentAlignment = Alignment.Center
                    ) {
                        // Spinning 180g Black Vinyl Turntable + Pivoting Tonearm + 9-Bar Stereo Spectrum Arch!
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val c = Offset(size.width * 0.5f, size.height * 0.46f)
                            val vinylR = size.minDimension * 0.42f

                            // Hard Neo-Brutal vinyl drop shadow
                            drawCircle(
                                color = Color(0xFF111111),
                                radius = vinylR,
                                center = Offset(c.x + 7.dp.toPx(), c.y + 7.dp.toPx())
                            )
                            // Authentic 180g jet-black vinyl body
                            drawCircle(color = Color(0xFF0A0B0F), radius = vinylR, center = c)
                            drawCircle(color = Color(0xFF111111), radius = vinylR, center = c, style = Stroke(3.4.dp.toPx()))

                            // Fine concentric grooves spinning + stationary studio lacquer gloss sheen
                            rotate(degrees = vinylSpin, pivot = c) {
                                for (g in 1..8) {
                                    val gr = vinylR * (0.44f + g * 0.062f)
                                    drawCircle(
                                        color = Color.White.copy(alpha = if (g % 2 == 0) 0.14f else 0.07f),
                                        radius = gr,
                                        center = c,
                                        style = Stroke(1.2.dp.toPx())
                                    )
                                }
                                drawArc(
                                    color = Color(0xFF7CD4FF).copy(alpha = 0.54f),
                                    startAngle = -34f,
                                    sweepAngle = 54f,
                                    useCenter = false,
                                    topLeft = Offset(c.x - vinylR * 0.80f, c.y - vinylR * 0.80f),
                                    size = Size(vinylR * 1.60f, vinylR * 1.60f),
                                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = Color(0xFFFF4D9E).copy(alpha = 0.54f),
                                    startAngle = 146f,
                                    sweepAngle = 54f,
                                    useCenter = false,
                                    topLeft = Offset(c.x - vinylR * 0.80f, c.y - vinylR * 0.80f),
                                    size = Size(vinylR * 1.60f, vinylR * 1.60f),
                                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            // Center bright gold vinyl label
                            drawCircle(color = Color(0xFFFFD84D), radius = vinylR * 0.34f, center = c)
                            drawCircle(color = Color(0xFF111111), radius = vinylR * 0.34f, center = c, style = Stroke(2.4.dp.toPx()))

                            // Live Pivoting Brushed Aluminum Turntable Tonearm swinging smoothly onto the record!
                            val pivot = Offset(size.width * 0.86f, size.height * 0.16f)
                            val armAngleDeg = 16f + (progress.value.coerceIn(0f, 1f) * 18f)
                            rotate(degrees = armAngleDeg, pivot = pivot) {
                                val armLen = vinylR * 0.92f
                                drawLine(
                                    color = Color(0xFF111111),
                                    start = pivot + Offset(2.dp.toPx(), 2.dp.toPx()),
                                    end = Offset(pivot.x - armLen * 0.18f + 2.dp.toPx(), pivot.y + armLen + 2.dp.toPx()),
                                    strokeWidth = 7.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    color = Color(0xFFE5ECF6),
                                    start = pivot,
                                    end = Offset(pivot.x - armLen * 0.18f, pivot.y + armLen),
                                    strokeWidth = 4.6.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                                // Stylus headshell
                                val tip = Offset(pivot.x - armLen * 0.18f, pivot.y + armLen)
                                drawRoundRect(
                                    color = Color(0xFFFF4D9E),
                                    topLeft = Offset(tip.x - 8.dp.toPx(), tip.y - 4.dp.toPx()),
                                    size = Size(16.dp.toPx(), 20.dp.toPx()),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                                drawRoundRect(
                                    color = Color(0xFF111111),
                                    topLeft = Offset(tip.x - 8.dp.toPx(), tip.y - 4.dp.toPx()),
                                    size = Size(16.dp.toPx(), 20.dp.toPx()),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                                    style = Stroke(2.dp.toPx())
                                )
                            }
                            drawCircle(Color(0xFF111111), radius = 14.dp.toPx(), center = pivot + Offset(2.dp.toPx(), 2.dp.toPx()))
                            drawCircle(Color(0xFFFFFBF0), radius = 14.dp.toPx(), center = pivot)
                            drawCircle(Color(0xFF111111), radius = 14.dp.toPx(), center = pivot, style = Stroke(2.6.dp.toPx()))
                            drawCircle(Color(0xFFCCFF00), radius = 5.dp.toPx(), center = pivot)

                            // 9-Bar Vibrant Stereo Spectrum Pillars framing the lower stage behind Bounzy
                            val eqBars = 9
                            val barGap = 6.dp.toPx()
                            val totalW = size.width * 0.90f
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
                                val archBias = 1.06f - distFromCenter * 0.11f
                                val wave = abs(sin(beatPhase * 2 * PI + b * 0.78)).toFloat()
                                val barH = (22.dp.toPx() + wave * 56.dp.toPx()) * archBias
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
                                .width(142.dp)
                                .height(16.dp)
                                .graphicsLayer {
                                    scaleX = groundShadowScale
                                    scaleY = groundShadowScale
                                }
                                .clip(CircleShape)
                                .background(Color(0xFF111111).copy(alpha = 0.32f))
                        )

                        // GIANT FREE-BOUNCING INTERACTIVE HERO BOUNZY (5-Act Comedy Music Show + Tap-to-360-Flip!)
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
                                tapBurst.value > 0.05f -> if (tapCount % 2 == 0) BounzyMood.BREAKDANCE_SPIN else BounzyMood.CELEBRATE
                                progress.value < 0.20f -> BounzyMood.WAVE_GREETING
                                progress.value < 0.44f -> BounzyMood.DJ_SCRATCH
                                progress.value < 0.68f -> BounzyMood.DRUMMER_BEAT
                                progress.value < 0.88f -> BounzyMood.UPBEAT_PARTY_JUMP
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
                                        isTabletSplash -> 270.dp
                                        isCompactPhone -> 204.dp
                                        else -> 234.dp
                                    }
                                )
                            )
                        }

                        // Vibrant Comic Speech Callout ("HEY THERE!" -> "SPIN IT!" -> "DROP IT!" -> "BOUNZE!" + Tap Easter Eggs!)
                        val popCallout = when {
                            tapCount >= 5 -> "PARTY GOD!!"
                            tapCount == 4 -> "MEGA DROP!!"
                            tapCount == 3 -> "SO FUNKY!!"
                            tapCount == 2 -> "360 FLIP!!"
                            tapCount == 1 -> "BOING!!"
                            progress.value < 0.22f -> "HEY!!"
                            progress.value < 0.46f -> "SPIN IT!"
                            progress.value < 0.72f -> "DROP IT!"
                            else -> "BOUNZE!!"
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 4.dp, y = 4.dp)
                                .graphicsLayer {
                                    rotationZ = 9f + stickerTilt * 0.55f
                                    scaleX = 0.96f + liveBeatPulse * 0.16f
                                    scaleY = 0.96f + liveBeatPulse * 0.16f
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
                                    .background(if (tapCount > 0) Color(0xFFFF9DE2) else Color(0xFFFFD84D))
                                    .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = popCallout,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 13.sp,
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
                                .offset(x = (-4).dp, y = 14.dp + (cos(beatPhase * 2 * PI) * 6.5f).toFloat().dp)
                                .graphicsLayer { rotationZ = -14f + stickerTilt * 0.65f }
                        ) {
                            NeoBrutalCartoonSticker(
                                kind = BrutalStickerKind.STARBURST,
                                size = 46.dp,
                                primaryColor = Color(0xFF7CD4FF),
                                rotationDeg = -10f
                            )
                        }

                        // Playful Bottom-Right Floating Cyan Music Note Medallion
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .offset(x = 6.dp, y = (-16).dp + (cos(beatPhase * 2 * PI + 1.2) * 8.5f).toFloat().dp)
                                .graphicsLayer { rotationZ = 12f + stickerTilt * 0.55f }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .offset(x = 3.dp, y = 3.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF111111))
                            )
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF7CD4FF))
                                    .border(2.4.dp, Color(0xFF111111), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                NeoBrutalVectorMusicNote(
                                    size = 21.dp,
                                    fillColor = Color(0xFFFFD84D),
                                    inkColor = Color(0xFF111111)
                                )
                            }
                        }

                        // Playful Bottom-Left Bouncing Vector Music Note Medallion
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .offset(x = (-4).dp, y = (-8).dp + (sin(beatPhase * 2 * PI) * 7.5f).toFloat().dp)
                                .graphicsLayer { rotationZ = -10f - stickerTilt * 0.50f }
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

                    // Staggered Interactive Pop-Art Kinetic Wordmark: Tap ANY tile in B O U N Z E ! to pop it!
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
                            val waveY = (sin((beatPhase * 2 * PI) + idx * 0.72) * 6f).toFloat()
                            val tilt = if (idx % 2 == 0) -2.8f else 2.8f
                            Box(
                                modifier = Modifier
                                    .offset(y = (waveY + letterTapJumps[idx].value).dp)
                                    .graphicsLayer {
                                        val s = letterScales[idx].value
                                        scaleX = s
                                        scaleY = s
                                        rotationZ = tilt + sin((beatPhase * 2 * PI) + idx).toFloat() * 2.8f
                                    }
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { triggerLetterPop(idx) }
                                    )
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
                                            fontSize = if (isCompactPhone) 22.sp else 26.sp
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
            BounzeMascotCanvas(
                mood = BounzyMood.WINK_GUIDE,
                accentColor = Color(0xFFCCFF00),
                secondaryColor = Color(0xFFFF4D9E),
                forceLightRim = false,
                stableBodyColor = true,
                modifier = Modifier.size(54.dp)
            )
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
