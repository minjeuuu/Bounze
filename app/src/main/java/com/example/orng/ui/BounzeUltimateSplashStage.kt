@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.example.orng.ui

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
import androidx.compose.foundation.shape.CircleShape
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

/**
 * Multi-Act Kinetic Neo-Brutalist Splash Screen for BOUNZE!
 *
 * Replaces static/boring boot screens with tactile studio choreography:
 *  - Animated blueprint coordinate grid, corner halftone dot clouds & poster crop marks
 *  - Tilted top & bottom neon Neo-Brutalist ticker marquees
 *  - Spinning LP vinyl groove halo behind an elastic squash-and-stretch Bounzy mascot
 *    with animated wink, glowing headphones, and dual shockwave impact rings
 *  - Orbiting hard-shadow geometric sticker badges (starburst, pink block, cyan vinyl ring)
 *  - Staggered chunky 3D-extruded "B O U N Z E !" slam lettering
 *  - Live 13-bar dancing beat-reactive EQ visualizer
 *  - 12-segment tactile hardware boot meter with cycling DSP telemetry
 */
@Composable
fun BounzeUltimateSplashStage(
    onFinished: (() -> Unit)? = null,
    durationMs: Long = 1950L,
    darkTheme: Boolean = true,
    accentLime: Color = Color(0xFFCCFF00),
    accentPink: Color = Color(0xFFFF4F9A),
    accentCyan: Color = Color(0xFF5CE1FF),
    accentGold: Color = Color(0xFFFFD447),
    displayFont: FontFamily = FontFamily.SansSerif,
    monoFont: FontFamily = FontFamily.Monospace
) {
    val bgColor = if (darkTheme) Color(0xFF0A0B10) else Color(0xFFF6F0E4)
    val inkColor = if (darkTheme) Color(0xFFFAF7F0) else Color(0xFF0B0B10)
    val hardBlack = Color(0xFF08080C)

    // Choreographed entrance animatables
    val mascotDropY = remember { Animatable(-280f) }
    val mascotScaleX = remember { Animatable(0.74f) }
    val mascotScaleY = remember { Animatable(1.32f) }
    val shockwave = remember { Animatable(0f) }
    val bootGauge = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }
    val letterSlams = remember { List(7) { Animatable(0f) } }
    var isWinking by remember { mutableStateOf(false) }

    val statusLines = remember {
        listOf(
            "BOOTING 32-BIT MASTERING DSP...",
            "LOCKING VOCAL-SYNC ENGINE...",
            "SPINNING NEO-BRUTAL DECK...",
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
    val eqPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splashEq"
    )
    val mascotBob by inf.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(540, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "splashBob"
    )

    LaunchedEffect(Unit) {
        // Act 1: Elastic drop + squash impact + shockwave rings
        launch {
            mascotDropY.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.42f,
                    stiffness = 380f
                )
            )
        }
        launch {
            delay(135L)
            // Impact squash
            mascotScaleX.animateTo(1.24f, tween(85))
            mascotScaleY.animateTo(0.76f, tween(85))
            launch { shockwave.animateTo(1f, tween(680, easing = FastOutSlowInEasing)) }
            // Spring rebound to crisp 1:1
            launch { mascotScaleX.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 480f)) }
            launch { mascotScaleY.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 480f)) }
        }

        // Act 2: Staggered chunky "B O U N Z E !" slam
        launch {
            delay(260L)
            letterSlams.forEachIndexed { idx, anim ->
                launch {
                    delay(idx * 55L)
                    anim.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = 0.46f,
                            stiffness = 560f
                        )
                    )
                }
            }
        }

        // Act 3: Expressive wink & telemetry cycling
        launch {
            delay(680L)
            isWinking = true
            delay(360L)
            isWinking = false
            delay(360L)
            isWinking = true
        }
        launch {
            val stepDelay = (durationMs / 4L).coerceAtLeast(320L)
            for (s in statusLines.indices) {
                statusIndex = s
                delay(stepDelay)
            }
        }

        // Act 4: Boot gauge sweep + crisp exit
        launch {
            bootGauge.animateTo(
                targetValue = 1f,
                animationSpec = tween((durationMs - 240L).toInt().coerceAtLeast(900), easing = FastOutSlowInEasing)
            )
        }

        if (onFinished != null) {
            delay((durationMs - 180L).coerceAtLeast(1100L))
            exitAlpha.animateTo(0f, tween(180))
            onFinished()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = exitAlpha.value }
            .background(bgColor)
    ) {
        // Layer 1: Blueprint grid + halftone corner matrices + crop registration marks
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val gridStep = 44.dp.toPx()
            val gridColor = inkColor.copy(alpha = if (darkTheme) 0.06f else 0.08f)

            var gx = 0f
            while (gx < w) {
                drawLine(gridColor, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1.2f)
                gx += gridStep
            }
            var gy = 0f
            while (gy < h) {
                drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 1.2f)
                gy += gridStep
            }

            // Corner halftone dot clouds
            val dotStep = 14.dp.toPx()
            for (r in 0..5) {
                for (c in 0..5) {
                    val alpha = (0.30f - (r + c) * 0.028f).coerceAtLeast(0.04f)
                    drawCircle(
                        color = accentLime.copy(alpha = alpha),
                        radius = 2.6.dp.toPx(),
                        center = Offset(20.dp.toPx() + c * dotStep, 90.dp.toPx() + r * dotStep)
                    )
                    drawCircle(
                        color = accentPink.copy(alpha = alpha),
                        radius = 2.6.dp.toPx(),
                        center = Offset(w - 20.dp.toPx() - c * dotStep, h - 110.dp.toPx() - r * dotStep)
                    )
                }
            }

            // Expanding dual shockwave impact rings behind mascot
            val wave = shockwave.value
            if (wave in 0.01f..0.99f) {
                val center = Offset(w * 0.5f, h * 0.39f)
                val maxR = minOf(w, h) * 0.48f
                drawCircle(
                    color = accentLime.copy(alpha = (1f - wave) * 0.65f),
                    radius = 48.dp.toPx() + wave * maxR,
                    center = center,
                    style = Stroke(width = 4.dp.toPx())
                )
                drawCircle(
                    color = accentPink.copy(alpha = (1f - wave) * 0.50f),
                    radius = 22.dp.toPx() + wave * maxR * 0.72f,
                    center = center,
                    style = Stroke(width = 3.dp.toPx())
                )
            }
        }

        // Layer 2: Top tilted Neo-Brutalist neon marquee ribbon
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
                text = "BOUNZE! STUDIO DECK  ★  32-BIT KARAOKE DSP  ★  VOCAL-LOCKED LYRICS  ★  36 LIVE WIDGETS  ★  GLOBAL PARTY  ★  ",
                color = hardBlack,
                fontFamily = monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 11.sp,
                letterSpacing = 1.2.sp,
                maxLines = 1,
                modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, velocity = 65.dp)
            )
        }

        // Layer 3: Center Hero Stage (Spinning Vinyl Halo + Elastic Mascot + 3D Slam Title + Live EQ)
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Mascot + Orbiting Stickers + Vinyl Halo
            Box(
                modifier = Modifier.size(210.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f

                    // Spinning vinyl disc halo behind mascot
                    rotate(orbitAngle, pivot = Offset(cx, cy)) {
                        drawCircle(hardBlack, radius = 84.dp.toPx(), center = Offset(cx + 5.dp.toPx(), cy + 5.dp.toPx()))
                        drawCircle(Color(0xFF171923), radius = 84.dp.toPx(), center = Offset(cx, cy))
                        drawCircle(hardBlack, radius = 84.dp.toPx(), center = Offset(cx, cy), style = Stroke(3.dp.toPx()))
                        drawCircle(accentLime.copy(alpha = 0.25f), radius = 72.dp.toPx(), center = Offset(cx, cy), style = Stroke(1.6.dp.toPx()))
                        drawCircle(accentCyan.copy(alpha = 0.22f), radius = 60.dp.toPx(), center = Offset(cx, cy), style = Stroke(1.4.dp.toPx()))
                        drawCircle(accentPink.copy(alpha = 0.22f), radius = 48.dp.toPx(), center = Offset(cx, cy), style = Stroke(1.4.dp.toPx()))
                    }

                    // Orbiting Neo-Brutalist stickers
                    val rad = Math.toRadians(orbitAngle.toDouble())
                    val st1 = Offset(cx + cos(rad).toFloat() * 92.dp.toPx(), cy + sin(rad).toFloat() * 76.dp.toPx())
                    drawStarburstBadge(st1, 14.dp.toPx(), accentGold, hardBlack)

                    val rad2 = Math.toRadians((orbitAngle + 140f).toDouble())
                    val st2 = Offset(cx + cos(rad2).toFloat() * 90.dp.toPx(), cy + sin(rad2).toFloat() * 78.dp.toPx())
                    drawRoundRect(
                        color = hardBlack,
                        topLeft = Offset(st2.x - 10.dp.toPx() + 3.dp.toPx(), st2.y - 10.dp.toPx() + 3.dp.toPx()),
                        size = Size(20.dp.toPx(), 20.dp.toPx()),
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                    )
                    drawRoundRect(
                        color = accentPink,
                        topLeft = Offset(st2.x - 10.dp.toPx(), st2.y - 10.dp.toPx()),
                        size = Size(20.dp.toPx(), 20.dp.toPx()),
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                    )
                    drawRoundRect(
                        color = hardBlack,
                        topLeft = Offset(st2.x - 10.dp.toPx(), st2.y - 10.dp.toPx()),
                        size = Size(20.dp.toPx(), 20.dp.toPx()),
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                        style = Stroke(2.2.dp.toPx())
                    )

                    val rad3 = Math.toRadians((orbitAngle + 255f).toDouble())
                    val st3 = Offset(cx + cos(rad3).toFloat() * 88.dp.toPx(), cy + sin(rad3).toFloat() * 74.dp.toPx())
                    drawCircle(hardBlack, radius = 10.dp.toPx(), center = st3 + Offset(3.dp.toPx(), 3.dp.toPx()))
                    drawCircle(accentCyan, radius = 10.dp.toPx(), center = st3)
                    drawCircle(hardBlack, radius = 10.dp.toPx(), center = st3, style = Stroke(2.2.dp.toPx()))
                }

                // Bounzy Elastic Mascot Character
                Canvas(
                    modifier = Modifier
                        .size(134.dp)
                        .graphicsLayer {
                            translationY = mascotDropY.value + mascotBob
                            scaleX = mascotScaleX.value
                            scaleY = mascotScaleY.value
                        }
                ) {
                    val w = size.width
                    val h = size.height

                    // Headphone arc
                    drawArc(
                        color = hardBlack,
                        startAngle = 185f,
                        sweepAngle = 170f,
                        useCenter = false,
                        topLeft = Offset(w * 0.11f, h * 0.04f),
                        size = Size(w * 0.78f, h * 0.72f),
                        style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Left & Right neon ear cups
                    drawRoundRect(
                        color = accentPink,
                        topLeft = Offset(w * 0.03f, h * 0.34f),
                        size = Size(w * 0.14f, h * 0.27f),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                    )
                    drawRoundRect(
                        color = hardBlack,
                        topLeft = Offset(w * 0.03f, h * 0.34f),
                        size = Size(w * 0.14f, h * 0.27f),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                        style = Stroke(3.dp.toPx())
                    )
                    drawRoundRect(
                        color = accentCyan,
                        topLeft = Offset(w * 0.83f, h * 0.34f),
                        size = Size(w * 0.14f, h * 0.27f),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                    )
                    drawRoundRect(
                        color = hardBlack,
                        topLeft = Offset(w * 0.83f, h * 0.34f),
                        size = Size(w * 0.14f, h * 0.27f),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                        style = Stroke(3.dp.toPx())
                    )

                    // Hard offset shadow of Bounzy body
                    drawRoundRect(
                        color = hardBlack,
                        topLeft = Offset(w * 0.16f + 5.dp.toPx(), h * 0.16f + 6.dp.toPx()),
                        size = Size(w * 0.68f, h * 0.68f),
                        cornerRadius = CornerRadius(34.dp.toPx(), 34.dp.toPx())
                    )
                    // Vibrant Acid-Lime Bounzy body
                    drawRoundRect(
                        color = accentLime,
                        topLeft = Offset(w * 0.16f, h * 0.16f),
                        size = Size(w * 0.68f, h * 0.68f),
                        cornerRadius = CornerRadius(34.dp.toPx(), 34.dp.toPx())
                    )
                    drawRoundRect(
                        color = hardBlack,
                        topLeft = Offset(w * 0.16f, h * 0.16f),
                        size = Size(w * 0.68f, h * 0.68f),
                        cornerRadius = CornerRadius(34.dp.toPx(), 34.dp.toPx()),
                        style = Stroke(4.dp.toPx())
                    )

                    // Left glossy eye
                    drawOval(
                        color = hardBlack,
                        topLeft = Offset(w * 0.30f, h * 0.36f),
                        size = Size(w * 0.13f, h * 0.17f)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 3.2.dp.toPx(),
                        center = Offset(w * 0.35f, h * 0.41f)
                    )

                    // Right eye (animated playful wink!)
                    if (isWinking) {
                        val winkPath = Path().apply {
                            moveTo(w * 0.56f, h * 0.39f)
                            lineTo(w * 0.68f, h * 0.45f)
                            lineTo(w * 0.56f, h * 0.51f)
                        }
                        drawPath(
                            path = winkPath,
                            color = hardBlack,
                            style = Stroke(width = 4.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    } else {
                        drawOval(
                            color = hardBlack,
                            topLeft = Offset(w * 0.57f, h * 0.36f),
                            size = Size(w * 0.13f, h * 0.17f)
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 3.2.dp.toPx(),
                            center = Offset(w * 0.62f, h * 0.41f)
                        )
                    }

                    // Rosy Neo-Brutalist cheeks
                    drawOval(accentPink.copy(alpha = 0.85f), Offset(w * 0.24f, h * 0.54f), Size(w * 0.11f, h * 0.06f))
                    drawOval(accentPink.copy(alpha = 0.85f), Offset(w * 0.65f, h * 0.54f), Size(w * 0.11f, h * 0.06f))

                    // Big cheerful smile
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

            // Staggered chunky 3D-extruded "BOUNZE!" slam typography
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
                            translationY = (1f - p) * 34f
                            scaleX = 0.65f + p * 0.35f
                            scaleY = 0.65f + p * 0.35f
                            rotationZ = if (idx % 2 == 0) -3.5f * (1f - p) else 3.5f * (1f - p)
                        }
                    ) {
                        // Hard 3D ink extrusion shadow
                        Text(
                            text = ch.toString(),
                            color = hardBlack,
                            fontFamily = displayFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 48.sp,
                            modifier = Modifier.offset(x = 4.dp, y = 4.dp)
                        )
                        Text(
                            text = ch.toString(),
                            color = charColors[idx],
                            fontFamily = displayFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 48.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Tilted Neo-Brutalist Studio Stamp Tag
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
                        text = "NEO-BRUTALIST AUDIO & KARAOKE DECK",
                        color = hardBlack,
                        fontFamily = monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.5.sp,
                        letterSpacing = 1.0.sp
                    )
                }
            }

            Spacer(Modifier.height(26.dp))

            // Live 13-bar dancing EQ spectrum visualizer
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.height(38.dp)
            ) {
                val barPalette = listOf(accentLime, accentCyan, accentPink, accentGold)
                for (b in 0 until 13) {
                    val wave = abs(sin(eqPhase + b * 0.58f))
                    val barH = (10f + wave * 26f).dp
                    val col = barPalette[b % barPalette.size]
                    Box(
                        modifier = Modifier
                            .width(10.dp)
                            .height(barH)
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(col)
                            .border(1.8.dp, hardBlack, RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            // 12-Segment Tactile Hardware Boot Gauge
            val filledSegments = (bootGauge.value * 12f).toInt().coerceIn(1, 12)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(0.86f)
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
                            .padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (seg in 0 until 12) {
                            val active = seg < filledSegments
                            val segCol = when {
                                !active -> inkColor.copy(alpha = 0.12f)
                                seg >= 9 -> accentPink
                                seg >= 5 -> accentCyan
                                else -> accentLime
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(14.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(segCol)
                                    .border(1.3.dp, hardBlack, RoundedCornerShape(3.dp))
                            )
                        }
                    }
                }
                Spacer(Modifier.height(9.dp))
                Text(
                    text = statusLines[statusIndex.coerceIn(0, statusLines.lastIndex)],
                    color = inkColor.copy(alpha = 0.85f),
                    fontFamily = monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.5.sp,
                    letterSpacing = 1.1.sp
                )
            }
        }

        // Layer 4: Bottom counter-tilted Neo-Brutalist ticker banner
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
                text = "LOSSLESS FLAC  •  OFFICIAL STUDIO AUDIO  •  3D BOOKSHELVES  •  DYNAMIC WRAPPED REPLAYS  •  CREATED BY MATTHEW CORPUZ  •  ",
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
