package com.example.orng.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

private data class MoreSpark(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    val color: Color,
    val sizeDp: Float = 5.5f
)

@Composable
private fun ArcadeHudPill(
    text: String,
    bgColor: Color,
    textColor: Color = Color(0xFF111111)
) {
    val tokens = LocalOrngTokens.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 10.sp
            ),
            color = textColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MoreBannerPop(
    text: String?,
    accentColor: Color = Color(0xFFCCFF00),
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    AnimatedVisibility(
        visible = text != null,
        enter = scaleIn(spring(dampingRatio = 0.45f)) + fadeIn(),
        exit = scaleOut() + fadeOut(),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(accentColor)
                .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 7.dp)
        ) {
            Text(
                text = text.orEmpty(),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black
                ),
                color = Color(0xFF111111),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun ArcadeGameOverCard(
    title: String,
    subtitle: String,
    accentColor: Color,
    onPlayAgain: () -> Unit,
    onExit: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 4.dp, y = 4.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF111111))
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(accentColor)
                .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black
                ),
                color = Color(0xFF111111),
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black
                ),
                color = Color(0xFF111111),
                textAlign = TextAlign.Center
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BrutalMechanicalButton(
                    onClick = onPlayAgain,
                    containerColor = Color(0xFF111111),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Text(
                        "PLAY AGAIN",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = Color(0xFFCCFF00),
                        maxLines = 1,
                        softWrap = false
                    )
                }
                BrutalMechanicalButton(
                    onClick = onExit,
                    containerColor = Color.White,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Text(
                        "ARCADE",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = Color(0xFF111111),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

// =========================================================================
// 9. SIMON BEATS (Chunky 2x2 Synth Pads + Shockwaves + Progress Dots + Fever Mode)
// =========================================================================

@Composable
fun SimonBeatsGame(
    bpm: Int,
    onFinish: (score: Int, accuracy: Float, grade: String, coins: Int) -> Unit,
    onExit: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val padSpecs = remember {
        listOf(
            Triple("KICK", Color(0xFFCCFF00), Color(0xFF2B3314)),
            Triple("SNARE", Color(0xFFFF4D9E), Color(0xFF3A1829)),
            Triple("SYNTH", Color(0xFF00E5FF), Color(0xFF132E36)),
            Triple("CHORD", Color(0xFFFFD84D), Color(0xFF383015))
        )
    }

    val sequence = remember { mutableStateListOf<Int>() }
    var inputStep by remember { mutableIntStateOf(0) }
    var litPad by remember { mutableIntStateOf(-1) }
    var showingSequence by remember { mutableStateOf(false) }
    var round by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var gameOver by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Watch the neon pads, then repeat the beat!") }
    val padWaves = remember { List(4) { Animatable(1f) } }

    val baseBeatMs = (60_000L / bpm.coerceIn(72, 160)).coerceIn(300L, 580L)

    fun pulsePadWave(idx: Int) {
        scope.launch {
            padWaves[idx].snapTo(0f)
            padWaves[idx].animateTo(1f, tween(340, easing = FastOutSlowInEasing))
        }
    }

    var roundJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    fun startNextRound() {
        roundJob?.cancel()
        sequence.add(Random.nextInt(4))
        round = sequence.size
        inputStep = 0
        showingSequence = true
        val speedBoost = (1f - (round - 1) * 0.045f).coerceAtLeast(0.55f)
        val stepBeatMs = (baseBeatMs * speedBoost).toLong().coerceAtLeast(180L)
        statusText = if (round >= 6) "FEVER ROUND $round — WATCH FAST!" else "WATCH ROUND $round..."
        roundJob = scope.launch {
            delay(360L)
            for (pad in sequence) {
                litPad = pad
                pulsePadWave(pad)
                delay((stepBeatMs * 0.62f).toLong())
                litPad = -1
                delay((stepBeatMs * 0.28f).toLong())
            }
            showingSequence = false
            statusText = "YOUR TURN! TAP ${sequence.size} PADS"
        }
    }

    fun resetGame() {
        roundJob?.cancel()
        sequence.clear()
        inputStep = 0
        litPad = -1
        round = 0
        score = 0
        gameOver = false
        startNextRound()
    }

    LaunchedEffect(Unit) {
        if (sequence.isEmpty()) startNextRound()
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ArcadeHudPill("PTS $score", Color(0xFFCCFF00))
                ArcadeHudPill("ROUND $round", Color(0xFF7CD4FF))
                if (round >= 6) ArcadeHudPill("FEVER", Color(0xFFFF4D9E), Color.White)
            }
            BrutalMechanicalButton(
                onClick = ::resetGame,
                containerColor = tokens.palette.surface2,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text("RESET", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.ink, maxLines = 1, softWrap = false)
            }
        }

        // Beat step progress ribbon
        if (sequence.isNotEmpty() && !gameOver) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF14151E))
                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val displayDots = sequence.size.coerceAtMost(14)
                for (i in 0 until displayDots) {
                    val done = !showingSequence && i < inputStep
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (done) Color(0xFFCCFF00) else Color(0xFF313548))
                    )
                }
            }
        }

        Text(
            text = statusText,
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
            color = tokens.palette.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (gameOver) {
            ArcadeGameOverCard(
                title = "BEAT DROPPED!",
                subtitle = "SCORE $score · REACHED ROUND $round",
                accentColor = Color(0xFFFF9DE2),
                onPlayAgain = ::resetGame,
                onExit = onExit
            )
        } else {
            Column(
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                for (r in 0 until 2) {
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        for (c in 0 until 2) {
                            val idx = r * 2 + c
                            val (label, brightCol, dimCol) = padSpecs[idx]
                            val isLit = litPad == idx
                            val bg by animateColorAsState(
                                targetValue = if (isLit) brightCol else dimCol,
                                animationSpec = tween(90),
                                label = "simon_pad_bg_$idx"
                            )
                            val scale by animateFloatAsState(
                                targetValue = if (isLit) 0.93f else 1f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                label = "simon_pad_scale_$idx"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .graphicsLayer { scaleX = scale; scaleY = scale }
                                    .padding(end = 5.dp, bottom = 5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .offset(x = 5.dp, y = 5.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Color(0xFF111111))
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(bg)
                                        .border(3.2.dp, if (isLit) Color.White else Color(0xFF111111), RoundedCornerShape(18.dp))
                                        .bouncyClick {
                                            if (showingSequence || gameOver) return@bouncyClick
                                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                            pulsePadWave(idx)
                                            scope.launch {
                                                litPad = idx
                                                delay(140L)
                                                if (litPad == idx) litPad = -1
                                            }
                                            if (sequence.getOrNull(inputStep) == idx) {
                                                score += 25 + round * 12
                                                inputStep++
                                                if (inputStep >= sequence.size) {
                                                    showingSequence = true
                                                    score += 75
                                                    statusText = "PERFECT! LEVEL UP!"
                                                    roundJob?.cancel()
                                                    roundJob = scope.launch {
                                                        delay(400L)
                                                        startNextRound()
                                                    }
                                                }
                                            } else {
                                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                                gameOver = true
                                                val grade = when {
                                                    round >= 9 -> "S"
                                                    round >= 6 -> "A"
                                                    round >= 4 -> "B"
                                                    else -> "C"
                                                }
                                                onFinish(score, (round / 10f).coerceIn(0.3f, 1f), grade, 0)
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    val waveVal = padWaves[idx].value
                                    if (waveVal < 0.98f) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            drawCircle(
                                                color = Color.White.copy(alpha = (1f - waveVal) * 0.65f),
                                                radius = size.minDimension * (0.2f + waveVal * 0.45f),
                                                style = Stroke(width = 4.dp.toPx())
                                            )
                                        }
                                    }
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = tokens.displayFont,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = if (isLit) Color(0xFF111111) else brightCol,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 10. BEAT 2048 (Pure Swipe 4x4 + 1-Tap Undo + Merge Pop Animation + Milestones)
// =========================================================================

@Composable
fun Beat2048Game(
    onFinish: (score: Int, accuracy: Float, grade: String, coins: Int) -> Unit,
    onExit: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current

    fun spawnTile(grid: List<List<Int>>): Pair<List<List<Int>>, Pair<Int, Int>?> {
        val empty = buildList {
            for (r in 0 until 4) for (c in 0 until 4) if (grid[r][c] == 0) add(r to c)
        }
        if (empty.isEmpty()) return grid to null
        val (rr, cc) = empty.random()
        val m = grid.map { it.toMutableList() }
        m[rr][cc] = if (Random.nextFloat() < 0.9f) 2 else 4
        return m.map { it.toList() } to (rr to cc)
    }

    fun newBoard(): List<List<Int>> {
        val b = List(4) { List(4) { 0 } }
        val (b1, _) = spawnTile(b)
        val (b2, _) = spawnTile(b1)
        return b2
    }

    fun slideLine(line: List<Int>): Pair<List<Int>, Int> {
        val nonZero = line.filter { it != 0 }.toMutableList()
        var gained = 0
        val out = mutableListOf<Int>()
        var i = 0
        while (i < nonZero.size) {
            if (i + 1 < nonZero.size && nonZero[i] == nonZero[i + 1]) {
                val merged = nonZero[i] * 2
                out.add(merged)
                gained += merged
                i += 2
            } else {
                out.add(nonZero[i])
                i++
            }
        }
        while (out.size < 4) out.add(0)
        return out to gained
    }

    fun canMove(grid: List<List<Int>>): Boolean {
        for (r in 0 until 4) for (c in 0 until 4) {
            if (grid[r][c] == 0) return true
            if (r < 3 && grid[r][c] == grid[r + 1][c]) return true
            if (c < 3 && grid[r][c] == grid[r][c + 1]) return true
        }
        return false
    }

    var board by remember { mutableStateOf(newBoard()) }
    var previousBoard by remember { mutableStateOf<List<List<Int>>?>(null) }
    var previousScore by remember { mutableIntStateOf(0) }
    var lastSpawnedCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var score by remember { mutableIntStateOf(0) }
    var milestoneBanner by remember { mutableStateOf<String?>(null) }
    var gameOver by remember { mutableStateOf(false) }

    LaunchedEffect(milestoneBanner) {
        if (milestoneBanner != null) {
            delay(950L)
            milestoneBanner = null
        }
    }

    fun applySwipe(dir: String) {
        if (gameOver) return
        var gainedTotal = 0
        val next = List(4) { MutableList(4) { 0 } }
        when (dir) {
            "LEFT" -> for (r in 0 until 4) {
                val (slid, g) = slideLine(board[r])
                gainedTotal += g
                for (c in 0 until 4) next[r][c] = slid[c]
            }
            "RIGHT" -> for (r in 0 until 4) {
                val (slid, g) = slideLine(board[r].reversed())
                gainedTotal += g
                val rev = slid.reversed()
                for (c in 0 until 4) next[r][c] = rev[c]
            }
            "UP" -> for (c in 0 until 4) {
                val col = List(4) { r -> board[r][c] }
                val (slid, g) = slideLine(col)
                gainedTotal += g
                for (r in 0 until 4) next[r][c] = slid[r]
            }
            "DOWN" -> for (c in 0 until 4) {
                val col = List(4) { r -> board[r][c] }.reversed()
                val (slid, g) = slideLine(col)
                gainedTotal += g
                val rev = slid.reversed()
                for (r in 0 until 4) next[r][c] = rev[r]
            }
        }
        val nextImmutable = next.map { it.toList() }
        if (nextImmutable != board) {
            previousBoard = board
            previousScore = score
            view.performHapticFeedback(if (gainedTotal > 0) HapticFeedbackConstants.KEYBOARD_TAP else HapticFeedbackConstants.CLOCK_TICK)
            val prevMax = board.flatten().maxOrNull() ?: 2
            score += gainedTotal
            val (spawned, newCell) = spawnTile(nextImmutable)
            board = spawned
            lastSpawnedCell = newCell
            val newMax = spawned.flatten().maxOrNull() ?: 2
            if (newMax > prevMax && newMax >= 64) {
                milestoneBanner = "UNLOCKED $newMax!"
            }
            if (!canMove(spawned)) {
                gameOver = true
                val grade = when {
                    newMax >= 1024 -> "S"
                    newMax >= 512 -> "A"
                    newMax >= 256 -> "B"
                    else -> "C"
                }
                onFinish(score, (newMax / 1024f).coerceIn(0.3f, 1f), grade, 0)
            }
        }
    }

    fun undoLastMove() {
        val prev = previousBoard ?: return
        board = prev
        score = previousScore
        previousBoard = null
        gameOver = false
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    fun resetGame() {
        board = newBoard()
        previousBoard = null
        lastSpawnedCell = null
        score = 0
        milestoneBanner = null
        gameOver = false
    }

    fun tileBg(v: Int): Color = when (v) {
        0 -> Color(0xFF232638)
        2 -> Color(0xFFFFFBF0)
        4 -> Color(0xFFFFD84D)
        8 -> Color(0xFFFF9F68)
        16 -> Color(0xFFFF785A)
        32 -> Color(0xFFFF4D9E)
        64 -> Color(0xFFC7B8FF)
        128 -> Color(0xFF7CD4FF)
        256 -> Color(0xFF4BE3B0)
        512 -> Color(0xFFCCFF00)
        else -> Color(0xFF00E5FF)
    }

    val maxTile = board.flatten().maxOrNull() ?: 2

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ArcadeHudPill("PTS $score", Color(0xFFFFD84D))
                ArcadeHudPill("MAX $maxTile", Color(0xFFCCFF00))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (previousBoard != null && !gameOver) {
                    BrutalMechanicalButton(
                        onClick = ::undoLastMove,
                        containerColor = Color(0xFF7CD4FF),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("UNDO", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, softWrap = false)
                    }
                }
                BrutalMechanicalButton(
                    onClick = ::resetGame,
                    containerColor = tokens.palette.surface2,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("RESET", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.ink, maxLines = 1, softWrap = false)
                }
            }
        }

        if (gameOver) {
            ArcadeGameOverCard(
                title = "GRID LOCKED!",
                subtitle = "SCORE $score · HIGHEST TILE $maxTile",
                accentColor = Color(0xFFFFD84D),
                onPlayAgain = ::resetGame,
                onExit = onExit
            )
        } else {
            Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 4.dp, y = 4.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF111111))
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF161824))
                        .border(2.8.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                        .pointerInput(Unit) {
                            var dragX = 0f
                            var dragY = 0f
                            var handled = false
                            detectDragGestures(
                                onDragStart = { dragX = 0f; dragY = 0f; handled = false },
                                onDrag = { change, amount ->
                                    change.consume()
                                    dragX += amount.x
                                    dragY += amount.y
                                    if (!handled && (abs(dragX) > 32f || abs(dragY) > 32f)) {
                                        handled = true
                                        if (abs(dragX) > abs(dragY)) {
                                            applySwipe(if (dragX > 0) "RIGHT" else "LEFT")
                                        } else {
                                            applySwipe(if (dragY > 0) "DOWN" else "UP")
                                        }
                                    }
                                }
                            )
                        }
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (r in 0 until 4) {
                        Row(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (c in 0 until 4) {
                                val v = board[r][c]
                                val isFresh = lastSpawnedCell == (r to c)
                                val popScale by animateFloatAsState(
                                    targetValue = if (isFresh) 1.04f else 1f,
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                    label = "tile_2048_pop_${r}_$c"
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .graphicsLayer { scaleX = popScale; scaleY = popScale }
                                        .padding(end = if (v > 0) 2.dp else 0.dp, bottom = if (v > 0) 2.dp else 0.dp)
                                ) {
                                    if (v > 0) {
                                        Box(
                                            modifier = Modifier
                                                .matchParentSize()
                                                .offset(x = 2.dp, y = 2.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color(0xFF0A0B10))
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(tileBg(v))
                                            .border(if (v > 0) 2.4.dp else 1.2.dp, if (v > 0) Color(0xFF111111) else Color(0xFF333852), RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (v > 0) {
                                            Text(
                                                text = v.toString(),
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontFamily = tokens.displayFont,
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = when {
                                                        v >= 1024 -> 18.sp
                                                        v >= 128 -> 22.sp
                                                        else -> 26.sp
                                                    }
                                                ),
                                                color = Color(0xFF111111),
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                MoreBannerPop(
                    text = milestoneBanner,
                    accentColor = Color(0xFFCCFF00),
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            Text(
                text = "SWIPE ANYWHERE ON THE BOARD TO MERGE TILES",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                color = tokens.palette.inkMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// =========================================================================
// 11. SYNTH SNAKE (ZERO CONTROLLERS · 60/120 FPS SMOOTH GLIDE + WALL-WRAP + SHIELD & FEVER ORBS)
// =========================================================================

@Composable
fun SynthSnakeGame(
    onFinish: (score: Int, accuracy: Float, grade: String, coins: Int) -> Unit,
    onExit: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val gridSize = 14

    var prevSnake by remember { mutableStateOf(listOf(7 to 7, 7 to 6, 7 to 5)) }
    var snake by remember { mutableStateOf(listOf(7 to 7, 7 to 6, 7 to 5)) }
    var currentDir by remember { mutableStateOf(0 to 1) }
    val turnQueue = remember { mutableStateListOf<Pair<Int, Int>>() }

    var food by remember { mutableStateOf(4 to 10) }
    var shieldOrb by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var bonusOrb by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var bonusTicksLeft by remember { mutableIntStateOf(0) }
    var hasShield by remember { mutableStateOf(false) }
    var wallWrapMode by remember { mutableStateOf(true) }
    var score by remember { mutableIntStateOf(0) }
    var streakBanner by remember { mutableStateOf<String?>(null) }
    var paused by remember { mutableStateOf(false) }
    var gameOver by remember { mutableStateOf(false) }

    // 60/120 FPS smooth visual interpolation between ticks (0f..1f)
    var moveProgress by remember { mutableFloatStateOf(1f) }
    val sparks = remember { mutableListOf<MoreSpark>() }
    var sparkFrameTick by remember { mutableLongStateOf(0L) }

    val inf = rememberInfiniteTransition(label = "snake_food_pulse")
    val foodPulse by inf.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.20f,
        animationSpec = infiniteRepeatable(tween(460, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "food_pulse"
    )

    LaunchedEffect(streakBanner) {
        if (streakBanner != null) {
            delay(950L)
            streakBanner = null
        }
    }

    fun queueTurn(desired: Pair<Int, Int>) {
        if (paused || gameOver) return
        val referenceDir = turnQueue.lastOrNull() ?: currentDir
        if (desired == referenceDir) return
        if (desired.first == -referenceDir.first && desired.second == -referenceDir.second) return
        if (turnQueue.size < 2) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            turnQueue.add(desired)
        }
    }

    fun spawnFreeCell(occupied: Set<Pair<Int, Int>>): Pair<Int, Int> {
        val free = buildList {
            for (r in 0 until gridSize) for (c in 0 until gridSize) {
                if ((r to c) !in occupied) add(r to c)
            }
        }
        return free.randomOrNull() ?: (0 to 0)
    }

    fun spawnEatBurst(cell: Pair<Int, Int>, col: Color) {
        val cx = (cell.second + 0.5f) / gridSize
        val cy = (cell.first + 0.5f) / gridSize
        repeat(10) {
            sparks.add(
                MoreSpark(
                    x = cx,
                    y = cy,
                    vx = (Random.nextFloat() - 0.5f) * 0.9f,
                    vy = (Random.nextFloat() - 0.5f) * 0.9f,
                    life = 1f,
                    color = col,
                    sizeDp = Random.nextFloat() * 3f + 4f
                )
            )
        }
        sparkFrameTick++
    }

    fun resetGame() {
        val start = listOf(7 to 7, 7 to 6, 7 to 5)
        prevSnake = start
        snake = start
        currentDir = 0 to 1
        turnQueue.clear()
        food = spawnFreeCell(start.toSet())
        shieldOrb = null
        bonusOrb = null
        bonusTicksLeft = 0
        hasShield = false
        score = 0
        streakBanner = null
        moveProgress = 1f
        sparks.clear()
        paused = false
        gameOver = false
    }

    // Unified 60/120 FPS Frame Loop: drives smooth visual glide interpolation + discrete snake logic ticks + particles
    LaunchedEffect(paused, gameOver, wallWrapMode) {
        var lastNanos = 0L
        var tickAccumMs = 0f

        while (!paused && !gameOver) {
            withFrameNanos { now ->
                val dtSec = if (lastNanos == 0L) 0.016f else ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = now

                // Update eat burst particles
                if (sparks.isNotEmpty()) {
                    val it = sparks.listIterator()
                    while (it.hasNext()) {
                        val sp = it.next()
                        sp.x += sp.vx * dtSec
                        sp.y += sp.vy * dtSec
                        sp.life -= dtSec * 2.5f
                        if (sp.life <= 0f) it.remove()
                    }
                    sparkFrameTick++
                }

                val tickDurationMs = (205f - (score / 60) * 6f).coerceAtLeast(112f)
                tickAccumMs += dtSec * 1000f

                if (tickAccumMs >= tickDurationMs) {
                    tickAccumMs -= tickDurationMs

                    if (turnQueue.isNotEmpty()) {
                        currentDir = turnQueue.removeAt(0)
                    }

                    val head = snake.first()
                    var nextR = head.first + currentDir.first
                    var nextC = head.second + currentDir.second

                    val hitHardWall = if (wallWrapMode) {
                        nextR = (nextR + gridSize) % gridSize
                        nextC = (nextC + gridSize) % gridSize
                        false
                    } else {
                        nextR !in 0 until gridSize || nextC !in 0 until gridSize
                    }

                    val next = nextR to nextC
                    val hitSelf = !hitHardWall && (next in snake.dropLast(1))

                    if (hitHardWall || hitSelf) {
                        if (hasShield) {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            hasShield = false
                            if (hitHardWall) {
                                // Bounce cleanly away from the wall and trim tail safely
                                val safeR = head.first.coerceIn(0, gridSize - 1)
                                val safeC = head.second.coerceIn(0, gridSize - 1)
                                val revDir = (-currentDir.first) to (-currentDir.second)
                                currentDir = revDir
                                turnQueue.clear()
                                val rescued = listOf(safeR to safeC)
                                prevSnake = rescued
                                snake = rescued
                            } else {
                                prevSnake = snake.take(3)
                                snake = snake.take(3)
                            }
                            streakBanner = "SHIELD SAVED!"
                        } else {
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            gameOver = true
                            val grade = when {
                                score >= 360 -> "S"
                                score >= 200 -> "A"
                                score >= 100 -> "B"
                                else -> "C"
                            }
                            onFinish(score, (snake.size / 25f).coerceIn(0.35f, 1f), grade, 0)
                        }
                    } else {
                        prevSnake = snake
                        val ateFood = next == food
                        val ateShield = shieldOrb != null && next == shieldOrb
                        val ateBonus = bonusOrb != null && next == bonusOrb

                        val updated = if (ateFood || ateBonus) listOf(next) + snake else listOf(next) + snake.dropLast(1)
                        snake = updated

                        if (bonusOrb != null) {
                            bonusTicksLeft--
                            if (bonusTicksLeft <= 0) bonusOrb = null
                        }

                        if (ateShield) {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            hasShield = true
                            shieldOrb = null
                            score += 30
                            spawnEatBurst(next, Color(0xFFFFD84D))
                            streakBanner = "SHIELD ACTIVE!"
                        }

                        if (ateBonus) {
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            bonusOrb = null
                            bonusTicksLeft = 0
                            score += 60
                            spawnEatBurst(next, Color(0xFF00E5FF))
                            streakBanner = "FEVER ORB +60!"
                        }

                        if (ateFood) {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            score += 20
                            spawnEatBurst(next, Color(0xFFFF4D9E))
                            val occupied = updated.toMutableSet().apply {
                                shieldOrb?.let { add(it) }
                                bonusOrb?.let { add(it) }
                            }
                            food = spawnFreeCell(occupied)
                            val foodsEaten = (updated.size - 3).coerceAtLeast(1)
                            if (!hasShield && shieldOrb == null && foodsEaten % 4 == 0) {
                                shieldOrb = spawnFreeCell(occupied + food)
                            } else if (bonusOrb == null && foodsEaten % 3 == 0) {
                                bonusOrb = spawnFreeCell(occupied + food)
                                bonusTicksLeft = 24
                            }
                        }
                    }
                }

                moveProgress = (tickAccumMs / tickDurationMs).coerceIn(0f, 1f)
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                ArcadeHudPill("PTS $score", Color(0xFFCCFF00))
                ArcadeHudPill("LEN ${snake.size}", Color(0xFF7CD4FF))
                if (hasShield) ArcadeHudPill("SHIELD", Color(0xFFFFD84D))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (wallWrapMode) Color(0xFF8CFF9B) else Color(0xFFFF9DE2))
                        .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                        .clickable { wallWrapMode = !wallWrapMode }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (wallWrapMode) "WRAP" else "WALLS",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                        color = Color(0xFF111111)
                    )
                }
                BrutalMechanicalButton(
                    onClick = { paused = !paused },
                    containerColor = Color(0xFFFFD84D),
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text(if (paused) "GO" else "II", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, softWrap = false)
                }
                BrutalMechanicalButton(
                    onClick = ::resetGame,
                    containerColor = tokens.palette.surface2,
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text("RESET", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.ink, maxLines = 1, softWrap = false)
                }
            }
        }

        if (gameOver) {
            ArcadeGameOverCard(
                title = "SIGNAL CRASHED!",
                subtitle = "SCORE $score · LENGTH ${snake.size}",
                accentColor = Color(0xFF7AE7DF),
                onPlayAgain = ::resetGame,
                onExit = onExit
            )
        } else {
            // Full-Width Pure-Touch 14x14 Smooth-Gliding Arena (Zero Controllers!)
            Box(
                modifier = Modifier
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
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF0E1018))
                        .border(
                            width = 3.dp,
                            color = if (wallWrapMode) Color(0xFF8CFF9B) else Color(0xFFFF4D9E),
                            shape = RoundedCornerShape(16.dp)
                        )
                        // Smart Tap-to-Steer relative to snake's head!
                        .pointerInput(Unit) {
                            detectTapGestures { tap ->
                                val cell = size.width / gridSize.toFloat()
                                val head = snake.firstOrNull() ?: return@detectTapGestures
                                val headX = (head.second + 0.5f) * cell
                                val headY = (head.first + 0.5f) * cell
                                val movingHoriz = currentDir.second != 0
                                val desired = if (movingHoriz) {
                                    if (tap.y < headY) (-1 to 0) else (1 to 0)
                                } else {
                                    if (tap.x < headX) (0 to -1) else (0 to 1)
                                }
                                queueTurn(desired)
                            }
                        }
                        // Ultra-responsive continuous L-curve swipe steering
                        .pointerInput(Unit) {
                            var dragX = 0f
                            var dragY = 0f
                            detectDragGestures(
                                onDragStart = { dragX = 0f; dragY = 0f },
                                onDrag = { change, amount ->
                                    change.consume()
                                    dragX += amount.x
                                    dragY += amount.y
                                    if (abs(dragX) > 16f || abs(dragY) > 16f) {
                                        val desired = if (abs(dragX) > abs(dragY)) {
                                            if (dragX > 0) (0 to 1) else (0 to -1)
                                        } else {
                                            if (dragY > 0) (1 to 0) else (-1 to 0)
                                        }
                                        queueTurn(desired)
                                        dragX = 0f
                                        dragY = 0f
                                    }
                                }
                            )
                        }
                ) {
                    val st = sparkFrameTick
                    if (st < 0L) return@Canvas

                    val cell = size.width / gridSize
                    val pad = 1.6.dp.toPx()
                    val corner = 6.dp.toPx()
                    val strokeW = 1.8.dp.toPx()

                    for (i in 1 until gridSize) {
                        drawLine(Color(0x18FFFFFF), Offset(i * cell, 0f), Offset(i * cell, size.height), 1.dp.toPx())
                        drawLine(Color(0x18FFFFFF), Offset(0f, i * cell), Offset(size.width, i * cell), 1.dp.toPx())
                    }

                    // Food Beat Orb
                    val foodCenter = Offset((food.second + 0.5f) * cell, (food.first + 0.5f) * cell)
                    drawCircle(Color(0x44FF4D9E), radius = cell * 0.60f * foodPulse, center = foodCenter)
                    drawCircle(Color(0xFFFF4D9E), radius = cell * 0.38f, center = foodCenter)
                    drawCircle(Color(0xFF111111), radius = cell * 0.38f, center = foodCenter, style = Stroke(strokeW))

                    // Golden Shield Orb
                    shieldOrb?.let { (sr, sc) ->
                        val sCenter = Offset((sc + 0.5f) * cell, (sr + 0.5f) * cell)
                        drawCircle(Color(0x55FFD84D), radius = cell * 0.64f * foodPulse, center = sCenter)
                        drawCircle(Color(0xFFFFD84D), radius = cell * 0.39f, center = sCenter)
                        drawCircle(Color(0xFF111111), radius = cell * 0.39f, center = sCenter, style = Stroke(strokeW))
                    }

                    // Timed Cyan Fever Bonus Orb
                    bonusOrb?.let { (br, bc) ->
                        val bCenter = Offset((bc + 0.5f) * cell, (br + 0.5f) * cell)
                        drawCircle(Color(0x5500E5FF), radius = cell * 0.68f * foodPulse, center = bCenter)
                        drawCircle(Color(0xFF00E5FF), radius = cell * 0.40f, center = bCenter)
                        drawCircle(Color.White, radius = cell * 0.16f, center = bCenter)
                        drawCircle(Color(0xFF111111), radius = cell * 0.40f, center = bCenter, style = Stroke(strokeW))
                    }

                    // Smoothly interpolated snake segments (handles wrap-around edges cleanly!)
                    val interp = moveProgress
                    snake.forEachIndexed { idx, curr ->
                        val prev = prevSnake.getOrNull(idx) ?: curr
                        val dr = curr.first - prev.first
                        val dc = curr.second - prev.second
                        val isWrapJump = abs(dr) > 1 || abs(dc) > 1
                        val drawR = if (isWrapJump) curr.first.toFloat() else prev.first + dr * interp
                        val drawC = if (isWrapJump) curr.second.toFloat() else prev.second + dc * interp

                        val col = when {
                            idx == 0 && hasShield -> Color(0xFFFFD84D)
                            idx == 0 -> Color(0xFFCCFF00)
                            idx % 2 == 0 -> Color(0xFF7CD4FF)
                            else -> Color(0xFFC7B8FF)
                        }
                        val tl = Offset(drawC * cell + pad, drawR * cell + pad)
                        val sz = Size(cell - pad * 2f, cell - pad * 2f)
                        drawRoundRect(col, tl, sz, CornerRadius(corner, corner))
                        drawRoundRect(Color(0xFF111111), tl, sz, CornerRadius(corner, corner), style = Stroke(strokeW))

                        if (idx == 0) {
                            val eyeR = (cell * 0.115f).coerceAtLeast(2.dp.toPx())
                            val cx = (drawC + 0.5f) * cell
                            val cy = (drawR + 0.5f) * cell
                            val (e1, e2) = when (currentDir) {
                                0 to 1 -> Offset(cx + cell * 0.16f, cy - cell * 0.16f) to Offset(cx + cell * 0.16f, cy + cell * 0.16f)
                                0 to -1 -> Offset(cx - cell * 0.16f, cy - cell * 0.16f) to Offset(cx - cell * 0.16f, cy + cell * 0.16f)
                                -1 to 0 -> Offset(cx - cell * 0.16f, cy - cell * 0.16f) to Offset(cx + cell * 0.16f, cy - cell * 0.16f)
                                else -> Offset(cx - cell * 0.16f, cy + cell * 0.16f) to Offset(cx + cell * 0.16f, cy + cell * 0.16f)
                            }
                            drawCircle(Color(0xFF111111), eyeR, e1)
                            drawCircle(Color(0xFF111111), eyeR, e2)
                        }
                    }

                    // Eat burst sparks
                    sparks.forEach { sp ->
                        val sz = (sp.sizeDp.dp.toPx() * sp.life).coerceAtLeast(2f)
                        drawRoundRect(
                            color = sp.color.copy(alpha = sp.life.coerceIn(0f, 1f)),
                            topLeft = Offset(sp.x * size.width - sz / 2f, sp.y * size.height - sz / 2f),
                            size = Size(sz, sz),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    }
                }

                MoreBannerPop(
                    text = streakBanner,
                    accentColor = Color(0xFFCCFF00),
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp)
                )
            }

            Text(
                text = if (wallWrapMode) "SWIPE OR TAP TO STEER · EDGES WRAP SAFELY · GRAB GOLD SHIELDS"
                else "SWIPE OR TAP TO STEER · CLASSIC WALLS MODE ACTIVE",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                color = tokens.palette.inkMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// =========================================================================
// 12. TEMPO TAPPER (Shockwave Ring + Visual Metronome Guide + BPM Sparkline)
// =========================================================================

@Composable
fun TempoTapperGame(
    targetBpm: Int,
    onFinish: (score: Int, accuracy: Float, grade: String, coins: Int) -> Unit,
    onExit: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val safeTarget = targetBpm.coerceIn(70, 175)
    val tapTimes = remember { mutableStateListOf<Long>() }
    val bpmSamples = remember { mutableStateListOf<Int>() }
    var measuredBpm by remember { mutableIntStateOf(0) }
    var lastTapVerdict by remember { mutableStateOf("MATCH $safeTarget BPM") }
    var showMetronomeGuide by remember { mutableStateOf(true) }
    var pulseKey by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }
    var finalScore by remember { mutableIntStateOf(0) }
    var finalGrade by remember { mutableStateOf("A") }
    val shockwave = remember { Animatable(1f) }

    val beatPeriodMs = (60_000f / safeTarget).roundToInt().coerceIn(320, 900)
    val guideInf = rememberInfiniteTransition(label = "tempo_guide_pulse")
    val guideBeat by guideInf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(beatPeriodMs, easing = LinearEasing), RepeatMode.Restart),
        label = "guide_ring"
    )

    val padScale by animateFloatAsState(
        targetValue = if (pulseKey % 2 == 0) 1f else 0.93f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "tempo_pad_scale"
    )

    fun resetGame() {
        tapTimes.clear()
        bpmSamples.clear()
        measuredBpm = 0
        lastTapVerdict = "MATCH $safeTarget BPM"
        finished = false
        finalScore = 0
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                ArcadeHudPill("TARGET $safeTarget", Color(0xFFFFD84D))
                ArcadeHudPill("TAPS ${tapTimes.size}/10", Color(0xFFCCFF00))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (showMetronomeGuide) Color(0xFF7CD4FF) else tokens.palette.surface2)
                        .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                        .clickable(enabled = tapTimes.isEmpty() && !finished) { showMetronomeGuide = !showMetronomeGuide }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (showMetronomeGuide) "GUIDE ON" else "BLIND",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                        color = Color(0xFF111111)
                    )
                }
                BrutalMechanicalButton(
                    onClick = ::resetGame,
                    containerColor = tokens.palette.surface2,
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text("RESET", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.ink, maxLines = 1, softWrap = false)
                }
            }
        }

        if (finished) {
            ArcadeGameOverCard(
                title = "GRADE $finalGrade · $measuredBpm BPM",
                subtitle = "TARGET $safeTarget BPM · SCORE $finalScore",
                accentColor = Color(0xFFCCFF00),
                onPlayAgain = ::resetGame,
                onExit = onExit
            )
        } else {
            // Live BPM Sparkline History Graph
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF14151C))
                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                val midY = size.height / 2f
                drawLine(Color(0x55CCFF00), Offset(0f, midY), Offset(size.width, midY), 1.8.dp.toPx())
                if (bpmSamples.size >= 2) {
                    val path = Path()
                    val stepX = size.width / 9f
                    bpmSamples.forEachIndexed { i, b ->
                        val x = i * stepX
                        val normErr = ((safeTarget - b) / 40f).coerceIn(-1f, 1f)
                        val y = midY + normErr * (size.height * 0.44f)
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        drawCircle(if (abs(b - safeTarget) <= 4) Color(0xFFCCFF00) else Color(0xFFFF9DE2), 3.5.dp.toPx(), Offset(x, y))
                    }
                    drawPath(path, Color(0xFF7CD4FF), style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
                }
            }

            Box(
                modifier = Modifier.size(252.dp),
                contentAlignment = Alignment.Center
            ) {
                if (showMetronomeGuide) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val r = size.minDimension * (0.41f + guideBeat * 0.08f)
                        drawCircle(
                            color = Color(0xFF7CD4FF).copy(alpha = (1f - guideBeat) * 0.7f),
                            radius = r,
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }
                }

                if (shockwave.value < 0.98f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val r = size.minDimension * (0.38f + shockwave.value * 0.12f)
                        drawCircle(
                            color = Color(0xFFFF4D9E).copy(alpha = (1f - shockwave.value) * 0.85f),
                            radius = r,
                            style = Stroke(width = 4.dp.toPx())
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(214.dp)
                        .graphicsLayer { scaleX = padScale; scaleY = padScale }
                        .padding(end = 6.dp, bottom = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(x = 6.dp, y = 6.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF111111))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(Color(0xFFCCFF00))
                            .border(3.5.dp, Color(0xFF111111), CircleShape)
                            .bouncyClick {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                pulseKey++
                                scope.launch {
                                    shockwave.snapTo(0f)
                                    shockwave.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
                                }
                                val now = System.currentTimeMillis()
                                tapTimes.add(now)
                                if (tapTimes.size >= 2) {
                                    val lastDiff = (tapTimes.last() - tapTimes[tapTimes.lastIndex - 1]).coerceAtLeast(150L)
                                    val instBpm = (60_000.0 / lastDiff).roundToInt().coerceIn(40, 240)
                                    bpmSamples.add(instBpm)
                                    val diffs = tapTimes.zipWithNext { a, b -> (b - a).coerceAtLeast(150L) }
                                    measuredBpm = (60_000.0 / diffs.average()).roundToInt().coerceIn(40, 240)
                                    val delta = instBpm - safeTarget
                                    lastTapVerdict = when {
                                        abs(delta) <= 3 -> "PERFECT LOCK!"
                                        delta > 3 -> "SLIGHTLY FAST (+$delta)"
                                        else -> "SLIGHTLY SLOW ($delta)"
                                    }
                                }
                                if (tapTimes.size >= 10) {
                                    val err = abs(measuredBpm - safeTarget)
                                    val acc = (1f - (err / safeTarget.toFloat())).coerceIn(0f, 1f)
                                    finalScore = (acc * 1000).roundToInt() + (if (!showMetronomeGuide) 150 else 0)
                                    finalGrade = when {
                                        err <= 3 -> "S"
                                        err <= 8 -> "A"
                                        err <= 16 -> "B"
                                        else -> "C"
                                    }
                                    finished = true
                                    onFinish(finalScore, acc, finalGrade, 0)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (measuredBpm > 0) "$measuredBpm" else "TAP",
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color(0xFF111111),
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = lastTapVerdict,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.sp
                                ),
                                color = Color(0xFF111111),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
            Text(
                text = "TAP 10 TIMES IN RHYTHM · TURN GUIDE OFF FOR +150 BLIND BONUS",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                color = tokens.palette.inkMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}
