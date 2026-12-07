package com.example.orng.ui

import android.view.HapticFeedbackConstants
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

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
        beatPulse = beatPulse,
        modifier = modifier.size(size)
    )
}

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
        val beamPath = Path().apply {
            moveTo(w * 0.34f, h * 0.21f)
            lineTo(w * 0.87f, h * 0.11f)
            lineTo(w * 0.87f, h * 0.28f)
            lineTo(w * 0.34f, h * 0.38f)
            close()
        }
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

    val dropY = remember { Animatable(-240f) }
    val squashX = remember { Animatable(1f) }
    val squashY = remember { Animatable(1f) }
    val impactRing = remember { Animatable(0f) }
    val stickerPop = remember { Animatable(0f) }
    val tapSpin = remember { Animatable(0f) }
    val tapHop = remember { Animatable(0f) }
    val progress = remember { Animatable(0f) }
    var tapCount by remember { mutableIntStateOf(0) }
    var phaseLabelIdx by remember { mutableIntStateOf(0) }
    var finishedOnce by remember { mutableStateOf(false) }

    val letters = remember { listOf("B", "O", "U", "N", "Z", "E", "!") }
    val letterTilesColors = remember {
        listOf(
            Color(0xFFFFFBF0),
            Color(0xFFFF4D9E),
            Color(0xFF7CD4FF),
            Color(0xFFFFD84D),
            Color(0xFFC7B8FF),
            Color(0xFFFFFBF0),
            Color(0xFF111111)
        )
    }
    val letterScales = remember { List(letters.size) { Animatable(0f) } }
    val letterDrops = remember { List(letters.size) { Animatable(-48f) } }
    val letterTapJumps = remember { List(letters.size) { Animatable(0f) } }
    val statusTags = remember {
        listOf("SIDE A · 24-BIT", "SPINNING DECK", "LIVE LYRICS READY", "DROP THE BEAT")
    }

    val inf = rememberInfiniteTransition(label = "splash_kinetic_inf")
    val marqueeShift by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Restart),
        label = "splash_marquee"
    )
    val eqPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(680, easing = LinearEasing), RepeatMode.Restart),
        label = "splash_eq"
    )
    val vinylSpin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "splash_vinyl"
    )
    val bobWave by inf.animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(tween(960, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "splash_bob"
    )

    fun finishSplash() {
        if (!finishedOnce) {
            finishedOnce = true
            onFinished()
        }
    }

    fun triggerMascotPop() {
        tapCount++
        runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
        scope.launch {
            launch {
                tapHop.snapTo(0f)
                tapHop.animateTo(-48f, spring(dampingRatio = 0.40f, stiffness = 620f))
                tapHop.animateTo(0f, spring(dampingRatio = 0.48f, stiffness = 360f))
            }
            launch {
                tapSpin.snapTo(0f)
                tapSpin.animateTo(
                    if (tapCount % 2 == 0) -360f else 360f,
                    spring(dampingRatio = 0.56f, stiffness = 260f)
                )
            }
        }
    }

    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect
        finishedOnce = false
        launch {
            for (i in 1 until statusTags.size) {
                delay(420L)
                phaseLabelIdx = i
            }
        }
        launch {
            progress.animateTo(0.42f, tween(420, easing = FastOutSlowInEasing))
            progress.animateTo(0.84f, tween(520, easing = FastOutSlowInEasing))
            progress.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        }

        // Phase 1: Energetic drop + comic squash & stretch landing
        dropY.animateTo(0f, tween(290, easing = FastOutSlowInEasing))
        launch {
            squashX.animateTo(1.28f, tween(75))
            squashX.animateTo(0.86f, tween(100))
            squashX.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMedium))
        }
        launch {
            squashY.animateTo(0.72f, tween(75))
            squashY.animateTo(1.18f, tween(100))
            squashY.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMedium))
        }
        launch {
            impactRing.snapTo(0.05f)
            impactRing.animateTo(1f, tween(560, easing = FastOutSlowInEasing))
        }
        launch {
            stickerPop.animateTo(1f, spring(dampingRatio = 0.48f, stiffness = 320f))
        }

        // Phase 2: Staggered bouncy mechanical keycap tiles
        letterScales.forEachIndexed { idx, anim ->
            launch {
                delay(idx * 48L)
                launch { anim.animateTo(1f, spring(dampingRatio = 0.44f, stiffness = 460f)) }
                launch { letterDrops[idx].animateTo(0f, spring(dampingRatio = 0.46f, stiffness = 420f)) }
            }
        }

        delay(1480L)
        finishSplash()
    }

    val screenW = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
    val isTablet = screenW >= 720
    val tileSize = when {
        isTablet -> 54.dp
        screenW < 385 -> 38.dp
        else -> 44.dp
    }

    AnimatedVisibility(
        visible = visible,
        exit = slideOutVertically(tween(260, easing = FastOutSlowInEasing)) { -it / 6 } +
            scaleOut(targetScale = 1.06f, animationSpec = tween(240)) +
            fadeOut(tween(220))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFCCFF00))
                .clipToBounds()
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val ink = Color(0xFF111111)
                val step = 28.dp.toPx()
                var y = step * 0.5f
                var row = 0
                while (y < size.height) {
                    var x = if (row % 2 == 0) step * 0.5f else step
                    while (x < size.width) {
                        drawCircle(ink.copy(alpha = 0.09f), 2.1.dp.toPx(), Offset(x, y))
                        x += step
                    }
                    y += step
                    row++
                }

                val cx = size.width * 0.5f
                val cy = size.height * 0.41f
                if (impactRing.value > 0.01f) {
                    val r1 = (72.dp.toPx() + 190.dp.toPx() * impactRing.value)
                    val a1 = (1f - impactRing.value).coerceIn(0f, 1f)
                    drawCircle(ink.copy(alpha = a1 * 0.55f), r1, Offset(cx, cy), style = Stroke(4.dp.toPx()))
                    val r2 = (44.dp.toPx() + 130.dp.toPx() * impactRing.value)
                    drawCircle(Color(0xFFFF4D9E).copy(alpha = a1 * 0.65f), r2, Offset(cx, cy), style = Stroke(3.dp.toPx()))
                }

                val rays = 16
                val rayIn = 78.dp.toPx() * stickerPop.value
                val rayOut = 158.dp.toPx() * stickerPop.value
                for (i in 0 until rays) {
                    val ang = (i * (360f / rays) + vinylSpin * 0.25f) * (PI / 180.0)
                    val p1 = Offset(cx + (cos(ang) * rayIn).toFloat(), cy + (sin(ang) * rayIn).toFloat())
                    val p2 = Offset(cx + (cos(ang) * rayOut).toFloat(), cy + (sin(ang) * rayOut).toFloat())
                    drawLine(
                        color = if (i % 2 == 0) ink.copy(alpha = 0.20f) else Color(0xFFFFFBF0).copy(alpha = 0.72f),
                        start = p1,
                        end = p2,
                        strokeWidth = if (i % 2 == 0) 2.6.dp.toPx() else 4.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                val sPop = stickerPop.value.coerceAtLeast(0.01f)
                drawSplashStar(Offset(size.width * 0.14f, size.height * 0.20f + bobWave), 28.dp.toPx() * sPop, vinylSpin * 0.6f, Color(0xFFFF4D9E), ink)
                drawSplashVinyl(Offset(size.width * 0.85f, size.height * 0.22f - bobWave), 30.dp.toPx() * sPop, vinylSpin, Color(0xFF7CD4FF), ink)
                drawSplashBolt(Offset(size.width * 0.13f, size.height * 0.73f - bobWave), 25.dp.toPx() * sPop, -14f + bobWave * 0.8f, Color(0xFFFFD84D), ink)
                drawSplashStar(Offset(size.width * 0.86f, size.height * 0.72f + bobWave), 26.dp.toPx() * sPop, -vinylSpin * 0.5f, Color(0xFFC7B8FF), ink)
            }

            SplashTapeRibbon(
                text = "LOSSLESS STUDIO  /  KARAOKE DSP  /  LIVE LYRICS  /  PARTY JAM  /  36 WIDGETS  /  ",
                bgColor = Color(0xFF111111),
                textColor = Color(0xFFCCFF00),
                rotationDeg = -3.8f,
                shift = marqueeShift,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 56.dp)
            )

            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isTablet) 198.dp else 166.dp)
                        .graphicsLayer {
                            translationY = dropY.value + tapHop.value + bobWave * 0.55f
                            scaleX = squashX.value
                            scaleY = squashY.value
                            rotationZ = tapSpin.value
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { triggerMascotPop() }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isTablet) 172.dp else 144.dp)
                            .offset(x = 6.dp, y = 6.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF111111))
                    )
                    Box(
                        modifier = Modifier
                            .size(if (isTablet) 172.dp else 144.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFFFBF0))
                            .border(3.4.dp, Color(0xFF111111), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        BounzeMascotCanvas(
                            mood = if (tapCount % 2 == 1) BounzyMood.EXCITED_JUMP else BounzyMood.UPBEAT_PARTY_JUMP,
                            accentColor = Color(0xFFCCFF00),
                            secondaryColor = Color(0xFFFF4D9E),
                            stableBodyColor = true,
                            beatPulse = ((sin(eqPhase) + 1f) * 0.5f),
                            modifier = Modifier.size(if (isTablet) 144.dp else 120.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(if (isTablet) 8.dp else 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    letters.forEachIndexed { idx, ch ->
                        val tilt = if (idx % 2 == 0) -3.5f else 3.5f
                        val tileBg = letterTilesColors[idx % letterTilesColors.size]
                        val tileInk = if (tileBg == Color(0xFF111111)) Color(0xFFCCFF00) else Color(0xFF111111)
                        Box(
                            modifier = Modifier
                                .graphicsLayer {
                                    scaleX = letterScales[idx].value
                                    scaleY = letterScales[idx].value
                                    translationY = letterDrops[idx].value + letterTapJumps[idx].value
                                    rotationZ = tilt
                                }
                                .padding(end = 3.dp, bottom = 3.dp)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    scope.launch {
                                        letterTapJumps[idx].snapTo(0f)
                                        letterTapJumps[idx].animateTo(-20f, spring(dampingRatio = 0.42f, stiffness = 620f))
                                        letterTapJumps[idx].animateTo(0f, spring(dampingRatio = 0.52f, stiffness = 380f))
                                    }
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(tileSize)
                                    .offset(x = 3.5.dp, y = 3.5.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF111111))
                            )
                            Box(
                                modifier = Modifier
                                    .size(tileSize)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(tileBg)
                                    .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = ch,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = if (isTablet) 28.sp else 23.sp
                                    ),
                                    color = tileInk
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Box(modifier = Modifier.rotate(-1.5f).padding(end = 3.dp, bottom = 3.dp)) {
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
                            .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = statusTags[phaseLabelIdx],
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.4.sp
                            ),
                            color = Color(0xFF111111)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.height(40.dp)
                ) {
                    val eqColors = listOf(Color(0xFFFF4D9E), Color(0xFF7CD4FF), Color(0xFFFFD84D), Color(0xFFFFFBF0))
                    for (i in 0 until 12) {
                        val hFrac = ((sin(eqPhase + i * 0.62f) + 1f) * 0.5f).coerceIn(0.22f, 1f)
                        Box(
                            modifier = Modifier
                                .width(11.dp)
                                .height((10f + 28f * hFrac).dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(eqColors[i % eqColors.size])
                                .border(2.dp, Color(0xFF111111), RoundedCornerShape(4.dp))
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.74f)
                        .height(18.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .offset(x = 3.5.dp, y = 3.5.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF111111))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFFFFBF0))
                            .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                            .padding(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.value.coerceIn(0.06f, 1f))
                                .fillMaxSize()
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFFFF4D9E))
                        )
                    }
                }
            }

            SplashTapeRibbon(
                text = "PLAY LOUD  /  SING ALONG  /  SYNC TOGETHER  /  SPIN VINYL  /  COLLECT ALBUMS  /  ",
                bgColor = Color(0xFFFF4D9E),
                textColor = Color(0xFFFFFBF0),
                rotationDeg = 3.2f,
                shift = 1f - marqueeShift,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 52.dp)
            )
        }
    }
}

@Composable
private fun SplashTapeRibbon(
    text: String,
    bgColor: Color,
    textColor: Color,
    rotationDeg: Float,
    shift: Float,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val repeated = remember(text) { text.repeat(5) }
    Box(
        modifier = modifier
            .fillMaxWidth(1.26f)
            .rotate(rotationDeg)
            .background(bgColor)
            .border(2.4.dp, Color(0xFF111111))
            .padding(vertical = 7.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = repeated,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.6.sp
            ),
            color = textColor,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.graphicsLayer { translationX = -(shift * 340f) }
        )
    }
}

private fun DrawScope.drawSplashStar(center: Offset, radius: Float, angleDeg: Float, fill: Color, ink: Color) {
    rotate(degrees = angleDeg, pivot = center) {
        val p = Path()
        for (i in 0 until 16) {
            val r = if (i % 2 == 0) radius else radius * 0.46f
            val a = i * PI / 8.0
            val x = center.x + (cos(a) * r).toFloat()
            val y = center.y + (sin(a) * r).toFloat()
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close()
        drawPath(p, fill)
        drawPath(p, ink, style = Stroke(2.6.dp.toPx(), join = StrokeJoin.Round))
    }
}

private fun DrawScope.drawSplashVinyl(center: Offset, radius: Float, angleDeg: Float, fill: Color, ink: Color) {
    rotate(degrees = angleDeg, pivot = center) {
        drawCircle(ink, radius, center + Offset(3.5.dp.toPx(), 3.5.dp.toPx()))
        drawCircle(ink, radius, center)
        drawCircle(fill, radius * 0.44f, center)
        drawCircle(ink, radius * 0.14f, center)
        drawArc(
            Color(0xFFFFFBF0).copy(alpha = 0.55f),
            20f,
            55f,
            false,
            Offset(center.x - radius * 0.74f, center.y - radius * 0.74f),
            Size(radius * 1.48f, radius * 1.48f),
            style = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawSplashBolt(center: Offset, radius: Float, angleDeg: Float, fill: Color, ink: Color) {
    rotate(degrees = angleDeg, pivot = center) {
        val p = Path().apply {
            moveTo(center.x + radius * 0.14f, center.y - radius)
            lineTo(center.x - radius * 0.50f, center.y + radius * 0.08f)
            lineTo(center.x + radius * 0.04f, center.y + radius * 0.08f)
            lineTo(center.x - radius * 0.18f, center.y + radius)
            lineTo(center.x + radius * 0.50f, center.y - radius * 0.10f)
            lineTo(center.x - radius * 0.04f, center.y - radius * 0.10f)
            close()
        }
        drawPath(p, fill)
        drawPath(p, ink, style = Stroke(2.6.dp.toPx(), join = StrokeJoin.Round))
    }
}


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
