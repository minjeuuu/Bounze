package com.example.orng.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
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
// 9. SIMON BEATS (Chunky 2x2 Neo-Brutalist Synth Pads + Haptics)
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

    val beatMs = (60_000L / bpm.coerceIn(72, 160)).coerceIn(320L, 620L)

    fun startNextRound() {
        sequence.add(Random.nextInt(4))
        round = sequence.size
        inputStep = 0
        showingSequence = true
        statusText = "WATCH ROUND $round..."
        scope.launch {
            delay(360L)
            for (pad in sequence) {
                litPad = pad
                delay((beatMs * 0.62f).toLong())
                litPad = -1
                delay((beatMs * 0.30f).toLong())
            }
            showingSequence = false
            statusText = "YOUR TURN! TAP ${sequence.size} PADS"
        }
    }

    fun resetGame() {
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

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ArcadeHudPill("PTS $score", Color(0xFFCCFF00))
                ArcadeHudPill("ROUND $round", Color(0xFF7CD4FF))
                ArcadeHudPill("$bpm BPM", Color(0xFFFFD84D))
            }
            BrutalMechanicalButton(
                onClick = ::resetGame,
                containerColor = tokens.palette.surface2,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text("RESET", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.ink, maxLines = 1, softWrap = false)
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
                                animationSpec = tween(100),
                                label = "simon_pad_bg_$idx"
                            )
                            val scale by animateFloatAsState(
                                targetValue = if (isLit) 0.94f else 1f,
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
                                            scope.launch {
                                                litPad = idx
                                                delay(150L)
                                                if (litPad == idx) litPad = -1
                                            }
                                            if (sequence.getOrNull(inputStep) == idx) {
                                                score += 25 + round * 10
                                                inputStep++
                                                if (inputStep >= sequence.size) {
                                                    score += 60
                                                    statusText = "PERFECT! LEVEL UP!"
                                                    scope.launch {
                                                        delay(420L)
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
// 10. BEAT 2048 (Pure Swipe 4x4 Neo-Brutalist Grid + Haptic Merge)
// =========================================================================

@Composable
fun Beat2048Game(
    onFinish: (score: Int, accuracy: Float, grade: String, coins: Int) -> Unit,
    onExit: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current

    fun spawnTile(grid: List<List<Int>>): List<List<Int>> {
        val empty = buildList {
            for (r in 0 until 4) for (c in 0 until 4) if (grid[r][c] == 0) add(r to c)
        }
        if (empty.isEmpty()) return grid
        val (rr, cc) = empty.random()
        val m = grid.map { it.toMutableList() }
        m[rr][cc] = if (Random.nextFloat() < 0.9f) 2 else 4
        return m.map { it.toList() }
    }

    fun newBoard(): List<List<Int>> {
        val b = List(4) { List(4) { 0 } }
        return spawnTile(spawnTile(b))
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
    var score by remember { mutableIntStateOf(0) }
    var gameOver by remember { mutableStateOf(false) }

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
            view.performHapticFeedback(if (gainedTotal > 0) HapticFeedbackConstants.KEYBOARD_TAP else HapticFeedbackConstants.CLOCK_TICK)
            score += gainedTotal
            val spawned = spawnTile(nextImmutable)
            board = spawned
            if (!canMove(spawned)) {
                gameOver = true
                val maxTile = spawned.flatten().maxOrNull() ?: 2
                val grade = when {
                    maxTile >= 1024 -> "S"
                    maxTile >= 512 -> "A"
                    maxTile >= 256 -> "B"
                    else -> "C"
                }
                onFinish(score, (maxTile / 1024f).coerceIn(0.3f, 1f), grade, 0)
            }
        }
    }

    fun resetGame() {
        board = newBoard()
        score = 0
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
            BrutalMechanicalButton(
                onClick = ::resetGame,
                containerColor = tokens.palette.surface2,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text("RESET", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.ink, maxLines = 1, softWrap = false)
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
                                    if (!handled && (abs(dragX) > 40f || abs(dragY) > 40f)) {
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
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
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
// 11. SYNTH SNAKE (DPI-Scaled Neo-Brutalist 14x14 Arena + Snake Head Eyes)
// =========================================================================

@Composable
fun SynthSnakeGame(
    onFinish: (score: Int, accuracy: Float, grade: String, coins: Int) -> Unit,
    onExit: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val gridSize = 14
    var snake by remember { mutableStateOf(listOf(7 to 7, 7 to 6, 7 to 5)) }
    var dir by remember { mutableStateOf(0 to 1) } // dr, dc
    var food by remember { mutableStateOf(4 to 10) }
    var score by remember { mutableIntStateOf(0) }
    var paused by remember { mutableStateOf(false) }
    var gameOver by remember { mutableStateOf(false) }

    val inf = rememberInfiniteTransition(label = "snake_food_pulse")
    val foodPulse by inf.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(tween(480, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "food_pulse"
    )

    fun spawnFood(body: List<Pair<Int, Int>>): Pair<Int, Int> {
        val occupied = body.toSet()
        val free = buildList {
            for (r in 0 until gridSize) for (c in 0 until gridSize) {
                if ((r to c) !in occupied) add(r to c)
            }
        }
        return free.randomOrNull() ?: (0 to 0)
    }

    fun resetGame() {
        val start = listOf(7 to 7, 7 to 6, 7 to 5)
        snake = start
        dir = 0 to 1
        food = spawnFood(start)
        score = 0
        paused = false
        gameOver = false
    }

    LaunchedEffect(paused, gameOver, score) {
        while (!paused && !gameOver) {
            val tickMs = (155L - (score / 40) * 6L).coerceAtLeast(85L)
            delay(tickMs)
            val head = snake.first()
            val next = (head.first + dir.first) to (head.second + dir.second)
            val hitWall = next.first !in 0 until gridSize || next.second !in 0 until gridSize
            val hitSelf = next in snake.dropLast(1)
            if (hitWall || hitSelf) {
                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                gameOver = true
                val grade = when {
                    score >= 300 -> "S"
                    score >= 180 -> "A"
                    score >= 80 -> "B"
                    else -> "C"
                }
                onFinish(score, (snake.size / 25f).coerceIn(0.3f, 1f), grade, 0)
            } else {
                val ate = next == food
                val updated = if (ate) listOf(next) + snake else listOf(next) + snake.dropLast(1)
                snake = updated
                if (ate) {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    score += 20
                    food = spawnFood(updated)
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ArcadeHudPill("PTS $score", Color(0xFFCCFF00))
                ArcadeHudPill("LEN ${snake.size}", Color(0xFF7CD4FF))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BrutalMechanicalButton(
                    onClick = { paused = !paused },
                    containerColor = Color(0xFFFFD84D),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(if (paused) "RESUME" else "PAUSE", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, softWrap = false)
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
                title = "SIGNAL CRASHED!",
                subtitle = "SCORE $score · LENGTH ${snake.size}",
                accentColor = Color(0xFF7AE7DF),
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
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF0E1018))
                        .border(2.8.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                        .pointerInput(Unit) {
                            var dragX = 0f
                            var dragY = 0f
                            var turned = false
                            detectDragGestures(
                                onDragStart = { dragX = 0f; dragY = 0f; turned = false },
                                onDrag = { change, amount ->
                                    change.consume()
                                    dragX += amount.x
                                    dragY += amount.y
                                    if (!turned && (abs(dragX) > 24f || abs(dragY) > 24f)) {
                                        turned = true
                                        val desired = if (abs(dragX) > abs(dragY)) {
                                            if (dragX > 0) (0 to 1) else (0 to -1)
                                        } else {
                                            if (dragY > 0) (1 to 0) else (-1 to 0)
                                        }
                                        if (desired.first != -dir.first || desired.second != -dir.second) {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            dir = desired
                                        }
                                    }
                                }
                            )
                        }
                ) {
                    val cell = size.width / gridSize
                    val pad = 1.6.dp.toPx()
                    val corner = 5.dp.toPx()
                    val strokeW = 1.8.dp.toPx()

                    for (i in 1 until gridSize) {
                        drawLine(Color(0x18FFFFFF), Offset(i * cell, 0f), Offset(i * cell, size.height), 1.dp.toPx())
                        drawLine(Color(0x18FFFFFF), Offset(0f, i * cell), Offset(size.width, i * cell), 1.dp.toPx())
                    }

                    val foodCenter = Offset((food.second + 0.5f) * cell, (food.first + 0.5f) * cell)
                    drawCircle(Color(0x44FF4D9E), radius = cell * 0.58f * foodPulse, center = foodCenter)
                    drawCircle(Color(0xFFFF4D9E), radius = cell * 0.38f, center = foodCenter)
                    drawCircle(Color(0xFF111111), radius = cell * 0.38f, center = foodCenter, style = Stroke(strokeW))

                    snake.forEachIndexed { idx, (r, c) ->
                        val col = when {
                            idx == 0 -> Color(0xFFCCFF00)
                            idx % 2 == 0 -> Color(0xFF7CD4FF)
                            else -> Color(0xFFC7B8FF)
                        }
                        val tl = Offset(c * cell + pad, r * cell + pad)
                        val sz = Size(cell - pad * 2f, cell - pad * 2f)
                        drawRoundRect(col, tl, sz, CornerRadius(corner, corner))
                        drawRoundRect(Color(0xFF111111), tl, sz, CornerRadius(corner, corner), style = Stroke(strokeW))

                        if (idx == 0) {
                            val eyeR = (cell * 0.11f).coerceAtLeast(2.dp.toPx())
                            val cx = (c + 0.5f) * cell
                            val cy = (r + 0.5f) * cell
                            val (e1, e2) = when (dir) {
                                0 to 1 -> Offset(cx + cell * 0.16f, cy - cell * 0.16f) to Offset(cx + cell * 0.16f, cy + cell * 0.16f)
                                0 to -1 -> Offset(cx - cell * 0.16f, cy - cell * 0.16f) to Offset(cx - cell * 0.16f, cy + cell * 0.16f)
                                -1 to 0 -> Offset(cx - cell * 0.16f, cy - cell * 0.16f) to Offset(cx + cell * 0.16f, cy - cell * 0.16f)
                                else -> Offset(cx - cell * 0.16f, cy + cell * 0.16f) to Offset(cx + cell * 0.16f, cy + cell * 0.16f)
                            }
                            drawCircle(Color(0xFF111111), eyeR, e1)
                            drawCircle(Color(0xFF111111), eyeR, e2)
                        }
                    }
                }
            }
            Text(
                text = "SWIPE ANYWHERE ON THE ARENA TO STEER",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                color = tokens.palette.inkMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// =========================================================================
// 12. TEMPO TAPPER (Shockwave Ring + Live BPM Accuracy Meter + Haptics)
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
    var measuredBpm by remember { mutableIntStateOf(0) }
    var pulseKey by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }
    var finalScore by remember { mutableIntStateOf(0) }
    var finalGrade by remember { mutableStateOf("A") }
    val shockwave = remember { Animatable(1f) }

    val padScale by animateFloatAsState(
        targetValue = if (pulseKey % 2 == 0) 1f else 0.93f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "tempo_pad_scale"
    )

    fun resetGame() {
        tapTimes.clear()
        measuredBpm = 0
        finished = false
        finalScore = 0
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ArcadeHudPill("TARGET $safeTarget BPM", Color(0xFFFFD84D))
                ArcadeHudPill("TAPS ${tapTimes.size}/8", Color(0xFFCCFF00))
            }
            BrutalMechanicalButton(
                onClick = ::resetGame,
                containerColor = tokens.palette.surface2,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text("RESET", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.ink, maxLines = 1, softWrap = false)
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
            val accuracyFrac = if (measuredBpm == 0) 0f else (1f - (abs(measuredBpm - safeTarget) / safeTarget.toFloat())).coerceIn(0.05f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF14151C))
                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                    .padding(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(accuracyFrac)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (accuracyFrac > 0.9f) Color(0xFFCCFF00) else Color(0xFFFF9DE2))
                )
            }

            Box(
                modifier = Modifier.size(244.dp),
                contentAlignment = Alignment.Center
            ) {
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
                                    shockwave.animateTo(1f, tween(360, easing = FastOutSlowInEasing))
                                }
                                val now = System.currentTimeMillis()
                                tapTimes.add(now)
                                if (tapTimes.size >= 2) {
                                    val diffs = tapTimes.zipWithNext { a, b -> (b - a).coerceAtLeast(150L) }
                                    val avgMs = diffs.average()
                                    measuredBpm = (60_000.0 / avgMs).roundToInt().coerceIn(40, 240)
                                }
                                if (tapTimes.size >= 8) {
                                    val err = abs(measuredBpm - safeTarget)
                                    val acc = (1f - (err / safeTarget.toFloat())).coerceIn(0f, 1f)
                                    finalScore = (acc * 1000).roundToInt()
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
                                text = if (measuredBpm > 0) "LIVE BPM" else "MATCH $safeTarget BPM",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black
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
                text = "TAP 8 TIMES IN RHYTHM TO LOCK YOUR BPM SCORE",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                color = tokens.palette.inkMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}
