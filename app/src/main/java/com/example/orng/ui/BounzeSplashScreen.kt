package com.example.orng.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Official Animated Bounzy Mascot wrapper for legacy call sites across Empty States, Queue & Settings.
 * Always renders the authentic official BounzeMascotCanvas.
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
    val heroScale = remember { Animatable(0.76f) }
    val heroDropY = remember { Animatable(-72f) }
    val heroAlpha = remember { Animatable(0f) }
    val landingImpact = remember { Animatable(0f) }
    val tapSpin = remember { Animatable(0f) }
    val tapHop = remember { Animatable(0f) }
    val tapBurst = remember { Animatable(0f) }
    var tapCount by remember { mutableIntStateOf(0) }
    var finishedOnce by remember { mutableStateOf(false) }

    val letters = remember { listOf("B", "O", "U", "N", "Z", "E", "!") }
    val letterScales = remember { List(letters.size) { Animatable(0f) } }
    val letterTapJumps = remember { List(letters.size) { Animatable(0f) } }

    fun finishSplash() {
        if (!finishedOnce) {
            finishedOnce = true
            onFinished()
        }
    }

    fun triggerPlayfulBounce() {
        tapCount++
        runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
        scope.launch {
            launch {
                tapHop.snapTo(0f)
                tapHop.animateTo(-44f, spring(dampingRatio = 0.44f, stiffness = 560f))
                tapHop.animateTo(0f, spring(dampingRatio = 0.56f, stiffness = 360f))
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
                tapBurst.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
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
            anim.animateTo(-18f, spring(dampingRatio = 0.46f, stiffness = 620f))
            anim.animateTo(0f, spring(dampingRatio = 0.58f, stiffness = 380f))
        }
    }

    val inf = rememberInfiniteTransition(label = "bounze_splash_motion")
    val vinylSpin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_vinyl_spin"
    )
    val breathPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1280, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "splash_breath"
    )

    val mascotLiftPx = -10f * breathPhase
    val squashX = 1f + (1f - breathPhase) * 0.045f
    val squashY = 1f - (1f - breathPhase) * 0.035f
    val groundShadowScale = 0.84f + (1f - breathPhase) * 0.16f

    val screenW = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
    val isCompactPhone = screenW < 385
    val isTabletSplash = screenW >= 720
    val stageBoxSize = when {
        isTabletSplash -> 340.dp
        isCompactPhone -> 244.dp
        else -> 288.dp
    }
    val letterW = when {
        isTabletSplash -> 52.dp
        isCompactPhone -> 36.dp
        else -> 42.dp
    }
    val letterH = when {
        isTabletSplash -> 64.dp
        isCompactPhone -> 44.dp
        else -> 52.dp
    }

    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect
        finishedOnce = false

        launch {
            heroAlpha.animateTo(1f, tween(240, easing = FastOutSlowInEasing))
        }
        launch {
            heroDropY.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.56f, stiffness = 340f)
            )
        }
        launch {
            heroScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.58f, stiffness = 320f)
            )
        }
        launch {
            delay(140L)
            landingImpact.snapTo(0.01f)
            landingImpact.animateTo(1f, tween(680, easing = FastOutSlowInEasing))
            landingImpact.snapTo(0f)
        }
        launch {
            delay(110L)
            letterScales.forEachIndexed { idx, anim ->
                launch {
                    delay(idx * 38L)
                    anim.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(dampingRatio = 0.52f, stiffness = 420f)
                    )
                }
            }
        }

        progress.animateTo(0.45f, tween(460, easing = FastOutSlowInEasing))
        progress.animateTo(0.86f, tween(520, easing = FastOutSlowInEasing))
        progress.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
        delay(240L)
        finishSplash()
    }

    AnimatedVisibility(
        visible = visible,
        exit = slideOutVertically(tween(280, easing = FastOutSlowInEasing)) { -it / 5 } +
            scaleOut(targetScale = 1.04f, animationSpec = tween(260)) +
            fadeOut(tween(240))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFCCFF00))
                .clipToBounds(),
            contentAlignment = Alignment.Center
        ) {
            // Architectural Neo-Brutalist poster backdrop: clean registration frame + calm turntable ring
            NeoBrutalReactiveArtOverlay(
                beatPulse = breathPhase,
                phaseRad = vinylSpin * 0.01745f,
                modifier = Modifier.fillMaxSize()
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.44f
                val baseR = size.minDimension * 0.36f

                val inset = 14.dp.toPx()
                drawRoundRect(
                    color = Color(0xFF111111).copy(alpha = 0.14f),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                    style = Stroke(width = 1.6.dp.toPx())
                )

                val breathR = baseR * (1.02f + breathPhase * 0.08f)
                drawCircle(
                    color = Color(0xFF111111).copy(alpha = 0.09f),
                    radius = breathR,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.dp.toPx())
                )
                drawCircle(
                    color = Color(0xFFFFFBF0).copy(alpha = 0.36f),
                    radius = baseR * 0.90f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.5.dp.toPx())
                )

                if (landingImpact.value > 0.01f) {
                    val p = landingImpact.value
                    drawCircle(
                        color = Color(0xFF111111).copy(alpha = (1f - p) * 0.35f),
                        radius = baseR * (0.78f + p * 0.72f),
                        center = Offset(cx, cy),
                        style = Stroke(width = (5f * (1f - p)).coerceAtLeast(1f).dp.toPx())
                    )
                }

                if (tapBurst.value > 0.01f) {
                    val p = tapBurst.value
                    drawCircle(
                        color = Color(0xFFFF4D9E).copy(alpha = (1f - p) * 0.65f),
                        radius = baseR * (0.65f + p * 0.65f),
                        center = Offset(cx, cy),
                        style = Stroke(width = (4.5f * (1f - p)).coerceAtLeast(1f).dp.toPx())
                    )
                }
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 580.dp)
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF111111))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "BOUNZE STUDIO",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp,
                                letterSpacing = 1.2.sp
                            ),
                            color = Color(0xFFCCFF00)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFFFFBF0))
                            .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "HI-RES DSP · 24-BIT",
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

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (isCompactPhone) 16.dp else 22.dp),
                    modifier = Modifier.graphicsLayer {
                        alpha = heroAlpha.value
                        translationY = heroDropY.value
                        scaleX = heroScale.value
                        scaleY = heroScale.value
                    }
                ) {
                    Box(
                        modifier = Modifier.size(stageBoxSize),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val c = Offset(size.width * 0.5f, size.height * 0.48f)
                            val vinylR = size.minDimension * 0.43f

                            drawCircle(
                                color = Color(0xFF111111),
                                radius = vinylR,
                                center = Offset(c.x + 8.dp.toPx(), c.y + 8.dp.toPx())
                            )
                            drawCircle(color = Color(0xFF0E1015), radius = vinylR, center = c)
                            drawCircle(color = Color(0xFF111111), radius = vinylR, center = c, style = Stroke(3.2.dp.toPx()))

                            rotate(degrees = vinylSpin, pivot = c) {
                                for (g in 1..7) {
                                    val gr = vinylR * (0.46f + g * 0.068f)
                                    drawCircle(
                                        color = Color.White.copy(alpha = if (g % 2 == 0) 0.13f else 0.06f),
                                        radius = gr,
                                        center = c,
                                        style = Stroke(1.1.dp.toPx())
                                    )
                                }
                                drawArc(
                                    color = Color(0xFF7CD4FF).copy(alpha = 0.52f),
                                    startAngle = -36f,
                                    sweepAngle = 52f,
                                    useCenter = false,
                                    topLeft = Offset(c.x - vinylR * 0.78f, c.y - vinylR * 0.78f),
                                    size = Size(vinylR * 1.56f, vinylR * 1.56f),
                                    style = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = Color(0xFFFF4D9E).copy(alpha = 0.52f),
                                    startAngle = 144f,
                                    sweepAngle = 52f,
                                    useCenter = false,
                                    topLeft = Offset(c.x - vinylR * 0.78f, c.y - vinylR * 0.78f),
                                    size = Size(vinylR * 1.56f, vinylR * 1.56f),
                                    style = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }

                            drawCircle(color = Color(0xFFFFD84D), radius = vinylR * 0.34f, center = c)
                            drawCircle(color = Color(0xFF111111), radius = vinylR * 0.34f, center = c, style = Stroke(2.4.dp.toPx()))

                            val pivot = Offset(size.width * 0.85f, size.height * 0.17f)
                            val armAngleDeg = 14f + (progress.value.coerceIn(0f, 1f) * 19f)
                            rotate(degrees = armAngleDeg, pivot = pivot) {
                                val armLen = vinylR * 0.90f
                                val tip = Offset(pivot.x - armLen * 0.18f, pivot.y + armLen)
                                drawLine(
                                    color = Color(0xFF111111),
                                    start = pivot + Offset(2.dp.toPx(), 2.dp.toPx()),
                                    end = tip + Offset(2.dp.toPx(), 2.dp.toPx()),
                                    strokeWidth = 6.5.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    color = Color(0xFFF1F5F9),
                                    start = pivot,
                                    end = tip,
                                    strokeWidth = 4.2.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                                drawRoundRect(
                                    color = Color(0xFFFF4D9E),
                                    topLeft = Offset(tip.x - 7.5.dp.toPx(), tip.y - 4.dp.toPx()),
                                    size = Size(15.dp.toPx(), 19.dp.toPx()),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                                drawRoundRect(
                                    color = Color(0xFF111111),
                                    topLeft = Offset(tip.x - 7.5.dp.toPx(), tip.y - 4.dp.toPx()),
                                    size = Size(15.dp.toPx(), 19.dp.toPx()),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                                    style = Stroke(2.dp.toPx())
                                )
                            }
                            drawCircle(Color(0xFF111111), radius = 13.dp.toPx(), center = pivot + Offset(2.dp.toPx(), 2.dp.toPx()))
                            drawCircle(Color(0xFFFFFBF0), radius = 13.dp.toPx(), center = pivot)
                            drawCircle(Color(0xFF111111), radius = 13.dp.toPx(), center = pivot, style = Stroke(2.4.dp.toPx()))
                            drawCircle(Color(0xFFCCFF00), radius = 4.5.dp.toPx(), center = pivot)
                        }

                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 14.dp)
                                .width(124.dp)
                                .height(13.dp)
                                .graphicsLayer {
                                    scaleX = groundShadowScale
                                    scaleY = groundShadowScale
                                }
                                .clip(CircleShape)
                                .background(Color(0xFF111111).copy(alpha = 0.28f))
                        )

                        Box(
                            modifier = Modifier
                                .graphicsLayer {
                                    translationY = mascotLiftPx + tapHop.value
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
                                progress.value < 0.48f -> BounzyMood.WAVE_GREETING
                                else -> BounzyMood.HAPPY_BOUNCE
                            }
                            BounzeMascotCanvas(
                                mood = splashMood,
                                accentColor = Color(0xFFFFFBF0),
                                secondaryColor = Color(0xFFFF4D9E),
                                forceLightRim = false,
                                stableBodyColor = true,
                                modifier = Modifier.size(
                                    when {
                                        isTabletSplash -> 244.dp
                                        isCompactPhone -> 186.dp
                                        else -> 212.dp
                                    }
                                )
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(if (isCompactPhone) 4.dp else 6.dp),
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
                            val staticTilt = if (idx % 2 == 0) -1.5f else 1.5f
                            Box(
                                modifier = Modifier
                                    .graphicsLayer {
                                        val s = letterScales[idx].value
                                        scaleX = s
                                        scaleY = s
                                        translationY = letterTapJumps[idx].value
                                        rotationZ = staticTilt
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
                                        .offset(x = 3.dp, y = 3.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF111111))
                                )
                                Box(
                                    modifier = Modifier
                                        .size(width = letterW, height = letterH)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(tileColors[idx])
                                        .border(
                                            width = 2.4.dp,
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
                                            fontSize = if (isCompactPhone) 21.sp else 25.sp
                                        ),
                                        color = textColors[idx]
                                    )
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFF111111))
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "HI-RES STUDIO PLAYER",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp,
                                letterSpacing = 1.4.sp
                            ),
                            color = Color(0xFFFFFBF0),
                            maxLines = 1
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { finishSplash() }
                        ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (progress.value < 0.85f) "READYING STUDIO ENGINE" else "READY TO PLAY",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp,
                                letterSpacing = 0.8.sp
                            ),
                            color = Color(0xFF111111),
                            maxLines = 1
                        )
                        Text(
                            text = "${(progress.value * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp
                            ),
                            color = Color(0xFF111111)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFF111111))
                            .padding(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.value.coerceIn(0.04f, 1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFFCCFF00))
                        )
                    }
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
