@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.example.orng.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun BounzeUltimateSplashStage(
    onFinished: (() -> Unit)? = null,
    durationMs: Long = 2050L,
    darkTheme: Boolean = true,
    accentLime: Color = Color(0xFFCCFF00),
    accentPink: Color = Color(0xFFFF4F9A),
    accentCyan: Color = Color(0xFF5CE1FF),
    accentGold: Color = Color(0xFFFFD447),
    displayFont: FontFamily = FontFamily.SansSerif,
    monoFont: FontFamily = FontFamily.Monospace
) {
    val bgColor = if (darkTheme) Color(0xFF0A0B10) else Color(0xFFF6EFE2)
    val inkColor = if (darkTheme) Color(0xFFFAF7F0) else Color(0xFF0A0A0E)
    val hardBlack = Color(0xFF08080C)

    val mascotDropY = remember { Animatable(-300f) }
    val mascotScaleX = remember { Animatable(0.72f) }
    val mascotScaleY = remember { Animatable(1.34f) }
    val shockwave = remember { Animatable(0f) }
    val burstSpread = remember { Animatable(0f) }
    val bootGauge = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }
    val letterSlams = remember { List(7) { Animatable(0f) } }
    var isWinking by remember { mutableStateOf(false) }

    val statusLines = remember {
        listOf(
            "BOOTING 2048-PT MASTERING DSP...",
            "SYNCING VOCAL-LOCK ENGINE...",
            "ARMING 36 LIVE GLANCE WIDGETS...",
            "READY TO BOUNZE!"
        )
    }
    var statusIndex by remember { mutableIntStateOf(0) }

    val inf = rememberInfiniteTransition(label = "splashInfinite")
    val orbitAngle by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splashOrbit"
    )
    val rayAngle by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(22000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splashSunburst"
    )
    val eqPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(960, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splashEq"
    )
    val mascotBob by inf.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(480, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "splashBob"
    )

    LaunchedEffect(Unit) {
        launch {
            mascotDropY.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.40f, stiffness = 360f)
            )
        }
        launch {
            delay(130L)
            mascotScaleX.animateTo(1.26f, tween(80))
            mascotScaleY.animateTo(0.74f, tween(80))
            launch { shockwave.animateTo(1f, tween(740, easing = FastOutSlowInEasing)) }
            launch { burstSpread.animateTo(1f, tween(780, easing = FastOutSlowInEasing)) }
            launch { mascotScaleX.animateTo(1f, spring(dampingRatio = 0.44f, stiffness = 480f)) }
            launch { mascotScaleY.animateTo(1f, spring(dampingRatio = 0.44f, stiffness = 480f)) }
        }
        launch {
            delay(240L)
            letterSlams.forEachIndexed { idx, anim ->
                launch {
                    delay(idx * 52L)
                    anim.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(dampingRatio = 0.44f, stiffness = 560f)
                    )
                }
            }
        }
        launch {
            delay(620L)
            isWinking = true
            delay(300L)
            isWinking = false
            delay(280L)
            isWinking = true
        }
        launch {
            val stepDelay = (durationMs / 4L).coerceAtLeast(320L)
            for (s in statusLines.indices) {
                statusIndex = s
                delay(stepDelay)
            }
        }
        launch {
            bootGauge.animateTo(
                targetValue = 1f,
                animationSpec = tween((durationMs - 240L).toInt().coerceAtLeast(900), easing = FastOutSlowInEasing)
            )
        }
        if (onFinished != null) {
            delay((durationMs - 170L).coerceAtLeast(1150L))
            exitAlpha.animateTo(0f, tween(170))
            onFinished()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = exitAlpha.value }
            .background(bgColor)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val center = Offset(w * 0.5f, h * 0.39f)

            rotate(rayAngle, pivot = center) {
                val rayCount = 12
                val rayR = maxOf(w, h) * 1.1f
                for (r in 0 until rayCount) {
                    val a1 = (r * 2.0 * PI / rayCount)
                    val a2 = a1 + (PI / (rayCount * 2.2))
                    val path = Path().apply {
                        moveTo(center.x, center.y)
                        lineTo(center.x + (cos(a1) * rayR).toFloat(), center.y + (sin(a1) * rayR).toFloat())
                        lineTo(center.x + (cos(a2) * rayR).toFloat(), center.y + (sin(a2) * rayR).toFloat())
                        close()
                    }
                    drawPath(path, accentLime.copy(alpha = if (darkTheme) 0.035f else 0.06f))
                }
            }

            val gridStep = 42.dp.toPx()
            val gridColor = inkColor.copy(alpha = if (darkTheme) 0.055f else 0.075f)
            var gx = 0f
            while (gx < w) {
                drawLine(gridColor, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1.1f)
                gx += gridStep
            }
            var gy = 0f
            while (gy < h) {
                drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 1.1f)
                gy += gridStep
            }

            val dotStep = 14.dp.toPx()
            for (r in 0..5) {
                for (c in 0..5) {
                    val alpha = (0.32f - (r + c) * 0.028f).coerceAtLeast(0.04f)
                    drawCircle(accentLime.copy(alpha = alpha), 2.5.dp.toPx(), Offset(20.dp.toPx() + c * dotStep, 92.dp.toPx() + r * dotStep))
                    drawCircle(accentPink.copy(alpha = alpha), 2.5.dp.toPx(), Offset(w - 20.dp.toPx() - c * dotStep, h - 110.dp.toPx() - r * dotStep))
                }
            }

            val wave = shockwave.value
            if (wave in 0.01f..0.99f) {
                val maxR = minOf(w, h) * 0.50f
                drawCircle(accentLime.copy(alpha = (1f - wave) * 0.72f), 46.dp.toPx() + wave * maxR, center, style = Stroke(4.5.dp.toPx()))
                drawCircle(accentPink.copy(alpha = (1f - wave) * 0.55f), 20.dp.toPx() + wave * maxR * 0.75f, center, style = Stroke(3.2.dp.toPx()))
                drawCircle(accentCyan.copy(alpha = (1f - wave) * 0.45f), 10.dp.toPx() + wave * maxR * 0.52f, center, style = Stroke(2.5.dp.toPx()))
            }

            val b = burstSpread.value
            if (b in 0.02f..0.98f) {
                val confettiColors = listOf(accentLime, accentPink, accentCyan, accentGold)
                for (p in 0 until 10) {
                    val ang = p * (2.0 * PI / 10.0) + 0.3
                    val dist = 54.dp.toPx() + b * 145.dp.toPx()
                    val pos = Offset(center.x + (cos(ang) * dist).toFloat(), center.y + (sin(ang) * dist).toFloat())
                    val sz = (9.dp.toPx() * (1f - b * 0.65f)).coerceAtLeast(2f)
                    drawCircle(confettiColors[p % confettiColors.size].copy(alpha = 1f - b), sz, pos)
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 18.dp)
                .fillMaxWidth()
                .rotate(-2.2f)
                .background(accentLime)
                .border(2.5.dp, hardBlack)
                .padding(vertical = 6.dp)
        ) {
            Text(
                text = "BOUNZE! STUDIO DECK  ★  2048-PT KARAOKE MASTERING  ★  EXACT VOCAL-LOCKED LYRICS  ★  36 LIVE WIDGETS  ★  ",
                color = hardBlack,
                fontFamily = monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 11.sp,
                letterSpacing = 1.2.sp,
                maxLines = 1,
                modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, velocity = 68.dp)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(216.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f

                    rotate(orbitAngle, pivot = Offset(cx, cy)) {
                        drawCircle(hardBlack, 86.dp.toPx(), Offset(cx + 5.dp.toPx(), cy + 5.dp.toPx()))
                        drawCircle(Color(0xFF151822), 86.dp.toPx(), Offset(cx, cy))
                        drawCircle(hardBlack, 86.dp.toPx(), Offset(cx, cy), style = Stroke(3.2.dp.toPx()))
                        drawCircle(accentLime.copy(alpha = 0.28f), 74.dp.toPx(), Offset(cx, cy), style = Stroke(1.8.dp.toPx()))
                        drawCircle(accentCyan.copy(alpha = 0.25f), 62.dp.toPx(), Offset(cx, cy), style = Stroke(1.6.dp.toPx()))
                        drawCircle(accentPink.copy(alpha = 0.25f), 50.dp.toPx(), Offset(cx, cy), style = Stroke(1.5.dp.toPx()))
                    }

                    val r1 = Math.toRadians(orbitAngle.toDouble())
                    drawStarburstBadge(
                        Offset(cx + cos(r1).toFloat() * 94.dp.toPx(), cy + sin(r1).toFloat() * 78.dp.toPx()),
                        15.dp.toPx(),
                        accentGold,
                        hardBlack
                    )

                    val r2 = Math.toRadians((orbitAngle + 135f).toDouble())
                    val st2 = Offset(cx + cos(r2).toFloat() * 92.dp.toPx(), cy + sin(r2).toFloat() * 80.dp.toPx())
                    drawRoundRect(hardBlack, Offset(st2.x - 10.dp.toPx() + 3.dp.toPx(), st2.y - 10.dp.toPx() + 3.dp.toPx()), Size(20.dp.toPx(), 20.dp.toPx()), CornerRadius(5.dp.toPx(), 5.dp.toPx()))
                    drawRoundRect(accentPink, Offset(st2.x - 10.dp.toPx(), st2.y - 10.dp.toPx()), Size(20.dp.toPx(), 20.dp.toPx()), CornerRadius(5.dp.toPx(), 5.dp.toPx()))
                    drawRoundRect(hardBlack, Offset(st2.x - 10.dp.toPx(), st2.y - 10.dp.toPx()), Size(20.dp.toPx(), 20.dp.toPx()), CornerRadius(5.dp.toPx(), 5.dp.toPx()), style = Stroke(2.2.dp.toPx()))

                    val r3 = Math.toRadians((orbitAngle + 255f).toDouble())
                    val st3 = Offset(cx + cos(r3).toFloat() * 90.dp.toPx(), cy + sin(r3).toFloat() * 76.dp.toPx())
                    drawCircle(hardBlack, 10.dp.toPx(), st3 + Offset(3.dp.toPx(), 3.dp.toPx()))
                    drawCircle(accentCyan, 10.dp.toPx(), st3)
                    drawCircle(hardBlack, 10.dp.toPx(), st3, style = Stroke(2.2.dp.toPx()))
                }

                Canvas(
                    modifier = Modifier
                        .size(138.dp)
                        .graphicsLayer {
                            translationY = mascotDropY.value + mascotBob
                            scaleX = mascotScaleX.value
                            scaleY = mascotScaleY.value
                        }
                ) {
                    val w = size.width
                    val h = size.height
                    val cupPulse = abs(sin(eqPhase)) * 2.5.dp.toPx()

                    drawArc(
                        color = hardBlack,
                        startAngle = 185f,
                        sweepAngle = 170f,
                        useCenter = false,
                        topLeft = Offset(w * 0.11f, h * 0.04f),
                        size = Size(w * 0.78f, h * 0.72f),
                        style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round)
                    )

                    drawRoundRect(accentPink, Offset(w * 0.02f - cupPulse * 0.3f, h * 0.33f), Size(w * 0.15f + cupPulse * 0.3f, h * 0.28f), CornerRadius(10.dp.toPx(), 10.dp.toPx()))
                    drawRoundRect(hardBlack, Offset(w * 0.02f - cupPulse * 0.3f, h * 0.33f), Size(w * 0.15f + cupPulse * 0.3f, h * 0.28f), CornerRadius(10.dp.toPx(), 10.dp.toPx()), style = Stroke(3.dp.toPx()))

                    drawRoundRect(accentCyan, Offset(w * 0.83f, h * 0.33f), Size(w * 0.15f + cupPulse * 0.3f, h * 0.28f), CornerRadius(10.dp.toPx(), 10.dp.toPx()))
                    drawRoundRect(hardBlack, Offset(w * 0.83f, h * 0.33f), Size(w * 0.15f + cupPulse * 0.3f, h * 0.28f), CornerRadius(10.dp.toPx(), 10.dp.toPx()), style = Stroke(3.dp.toPx()))

                    drawRoundRect(hardBlack, Offset(w * 0.16f + 5.dp.toPx(), h * 0.16f + 6.dp.toPx()), Size(w * 0.68f, h * 0.68f), CornerRadius(34.dp.toPx(), 34.dp.toPx()))
                    drawRoundRect(accentLime, Offset(w * 0.16f, h * 0.16f), Size(w * 0.68f, h * 0.68f), CornerRadius(34.dp.toPx(), 34.dp.toPx()))
                    drawRoundRect(hardBlack, Offset(w * 0.16f, h * 0.16f), Size(w * 0.68f, h * 0.68f), CornerRadius(34.dp.toPx(), 34.dp.toPx()), style = Stroke(4.dp.toPx()))

                    drawOval(hardBlack, Offset(w * 0.30f, h * 0.36f), Size(w * 0.13f, h * 0.17f))
                    drawCircle(Color.White, 3.2.dp.toPx(), Offset(w * 0.35f, h * 0.41f))

                    if (isWinking) {
                        val winkPath = Path().apply {
                            moveTo(w * 0.56f, h * 0.39f)
                            lineTo(w * 0.68f, h * 0.45f)
                            lineTo(w * 0.56f, h * 0.51f)
                        }
                        drawPath(winkPath, hardBlack, style = Stroke(4.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    } else {
                        drawOval(hardBlack, Offset(w * 0.57f, h * 0.36f), Size(w * 0.13f, h * 0.17f))
                        drawCircle(Color.White, 3.2.dp.toPx(), Offset(w * 0.62f, h * 0.41f))
                    }

                    drawOval(accentPink.copy(alpha = 0.85f), Offset(w * 0.24f, h * 0.54f), Size(w * 0.11f, h * 0.06f))
                    drawOval(accentPink.copy(alpha = 0.85f), Offset(w * 0.65f, h * 0.54f), Size(w * 0.11f, h * 0.06f))

                    val smile = Path().apply {
                        moveTo(w * 0.37f, h * 0.60f)
                        quadraticTo(w * 0.50f, h * 0.77f, w * 0.63f, h * 0.60f)
                        close()
                    }
                    drawPath(smile, hardBlack)
                    drawOval(accentPink, Offset(w * 0.44f, h * 0.65f), Size(w * 0.12f, h * 0.065f))
                }
            }

            Spacer(Modifier.height(14.dp))

            val titleChars = "BOUNZE!"
            val charColors = listOf(accentLime, inkColor, inkColor, accentCyan, inkColor, accentPink, accentGold)
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                titleChars.forEachIndexed { idx, ch ->
                    val p = letterSlams[idx].value
                    Box(
                        modifier = Modifier.graphicsLayer {
                            alpha = p.coerceIn(0f, 1f)
                            translationY = (1f - p) * 36f
                            scaleX = 0.64f + p * 0.36f
                            scaleY = 0.64f + p * 0.36f
                            rotationZ = if (idx % 2 == 0) -4f * (1f - p) else 4f * (1f - p)
                        }
                    ) {
                        Text(
                            text = ch.toString(),
                            color = hardBlack,
                            fontFamily = displayFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 50.sp,
                            modifier = Modifier.offset(x = 4.dp, y = 4.dp)
                        )
                        Text(
                            text = ch.toString(),
                            color = charColors[idx],
                            fontFamily = displayFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 50.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Box(modifier = Modifier.rotate(-1.8f)) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 3.dp, y = 3.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(hardBlack)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(accentPink)
                        .border(2.2.dp, hardBlack, RoundedCornerShape(8.dp))
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "NEO-BRUTALIST HI-FI & KARAOKE DECK",
                        color = hardBlack,
                        fontFamily = monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.5.sp,
                        letterSpacing = 1.0.sp
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.5.dp),
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.height(40.dp)
            ) {
                val barPalette = listOf(accentLime, accentCyan, accentPink, accentGold)
                for (b in 0 until 15) {
                    val wave = abs(sin(eqPhase + b * 0.54f))
                    val barH = (10f + wave * 28f).dp
                    val col = barPalette[b % barPalette.size]
                    Box(
                        modifier = Modifier
                            .width(9.dp)
                            .height(barH)
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(col)
                            .border(1.8.dp, hardBlack, RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            val filledSegments = (bootGauge.value * 16f).toInt().coerceIn(1, 16)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(0.88f)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(x = 3.dp, y = 3.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(hardBlack)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (darkTheme) Color(0xFF161925) else Color.White)
                            .border(2.4.dp, hardBlack, RoundedCornerShape(10.dp))
                            .padding(5.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        for (seg in 0 until 16) {
                            val active = seg < filledSegments
                            val segCol = when {
                                !active -> inkColor.copy(alpha = 0.12f)
                                seg >= 12 -> accentPink
                                seg >= 7 -> accentCyan
                                else -> accentLime
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(14.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(segCol)
                                    .border(1.2.dp, hardBlack, RoundedCornerShape(3.dp))
                            )
                        }
                    }
                }
                Spacer(Modifier.height(9.dp))
                Text(
                    text = statusLines[statusIndex.coerceIn(0, statusLines.lastIndex)],
                    color = inkColor.copy(alpha = 0.88f),
                    fontFamily = monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.5.sp,
                    letterSpacing = 1.1.sp
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 18.dp)
                .fillMaxWidth()
                .rotate(1.8f)
                .background(accentCyan)
                .border(2.5.dp, hardBlack)
                .padding(vertical = 5.dp)
        ) {
            Text(
                text = "24-BIT LOSSLESS FLAC  •  3D BOOKSHELVES  •  DYNAMIC WRAPPED REPLAYS  •  ZERO-LAG WIDGETS  •  BOUNZE!  •  ",
                color = hardBlack,
                fontFamily = monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 10.sp,
                letterSpacing = 1.0.sp,
                maxLines = 1,
                modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, velocity = 58.dp)
            )
        }
    }
}

private fun DrawScope.drawStarburstBadge(
    center: Offset,
    outerR: Float,
    fill: Color,
    stroke: Color
) {
    val points = 8
    val innerR = outerR * 0.48f
    val path = Path()
    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) outerR else innerR
        val angle = (i * PI / points) - PI / 2.0
        val x = center.x + (cos(angle) * r).toFloat()
        val y = center.y + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, fill)
    drawPath(path, stroke, style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round))
}
