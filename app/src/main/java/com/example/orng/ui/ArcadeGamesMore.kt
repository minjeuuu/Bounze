package com.example.orng.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.random.Random

// 9. SIMON BEATS (4-Pad Memory Sequence)
@Composable
fun SimonBeatsGame(
    bpm: Int,
    onFinish: (score: Int, accuracy: Float, grade: String, coins: Int) -> Unit,
    onExit: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val scope = rememberCoroutineScope()
    val padColors = remember {
        listOf(Color(0xFFCCFF00), Color(0xFFFF4D9E), Color(0xFF00E5FF), Color(0xFFFFD84D))
    }
    val padLabels = remember { listOf("KICK", "SNARE", "SYNTH", "BELL") }

    val sequence = remember { mutableStateListOf<Int>() }
    var userIndex by remember { mutableIntStateOf(0) }
    var litPad by remember { mutableIntStateOf(-1) }
    var showingSeq by remember { mutableStateOf(false) }
    var score by remember { mutableIntStateOf(0) }
    var round by remember { mutableIntStateOf(0) }
    var gameOver by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Tap START to watch the beat pattern!") }

    fun playRound() {
        scope.launch {
            showingSeq = true
            userIndex = 0
            sequence.add(Random.nextInt(4))
            round = sequence.size
            status = "Watch round $round..."
            val stepMs = (60_000L / bpm.coerceIn(70, 160)).coerceIn(320L, 620L)
            delay(350L)
            for (pad in sequence) {
                litPad = pad
                delay((stepMs * 0.65f).toLong())
                litPad = -1
                delay((stepMs * 0.35f).toLong())
            }
            showingSeq = false
            status = "Your turn! Repeat ${sequence.size} beats"
        }
    }

    fun resetGame() {
        sequence.clear()
        userIndex = 0
        litPad = -1
        score = 0
        round = 0
        gameOver = false
        playRound()
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("SIMON BEATS", style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.pixelDisplayFont, fontWeight = FontWeight.Black), color = tokens.palette.ink)
            OutlinedButton(onClick = onExit) { Text("Exit") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OrngPillBadge(text = "ROUND $round", useMono = true, bgColor = Color(0xFFFFD84D), contentColor = Color(0xFF111111))
            OrngPillBadge(text = "PTS $score", useMono = true, bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF111111))
        }
        Text(status, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink)

        if (round == 0 && !gameOver) {
            Button(onClick = ::resetGame, modifier = Modifier.fillMaxWidth()) {
                Text("START SEQUENCE ▶", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.arcadeFont, fontSize = 10.sp))
            }
        } else if (gameOver) {
            OrngCard(containerColor = Color(0xFFFFD84D)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("PATTERN BROKEN!", style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.arcadeFont, fontSize = 12.sp), color = Color(0xFF111111))
                    Text("Reached Round $round · Score: $score", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF111111))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = ::resetGame) { Text("Play Again") }
                        OutlinedButton(onClick = onExit) { Text("Exit") }
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (r in 0..1) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (c in 0..1) {
                            val idx = r * 2 + c
                            val isLit = litPad == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(110.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (isLit) padColors[idx] else padColors[idx].copy(alpha = 0.28f))
                                    .border(if (isLit) 3.dp else 2.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                                    .clickable(enabled = !showingSeq && !gameOver) {
                                        scope.launch {
                                            litPad = idx
                                            delay(150L)
                                            litPad = -1
                                        }
                                        if (sequence.getOrNull(userIndex) == idx) {
                                            userIndex++
                                            score += 40
                                            if (userIndex >= sequence.size) {
                                                score += round * 50
                                                playRound()
                                            }
                                        } else {
                                            gameOver = true
                                            val grade = when {
                                                round >= 8 -> "S"
                                                round >= 5 -> "A"
                                                round >= 3 -> "B"
                                                else -> "C"
                                            }
                                            onFinish(score, (round / 10f).coerceIn(0.3f, 1f), grade, 0)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = padLabels[idx],
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.arcadeFont, fontSize = 11.sp),
                                    color = Color(0xFF111111)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// 10. BEAT 2048 (4x4 Tile Merger)
@Composable
fun Beat2048Game(
    onFinish: (score: Int, accuracy: Float, grade: String, coins: Int) -> Unit,
    onExit: () -> Unit
) {
    val tokens = LocalOrngTokens.current

    fun spawnTile(grid: List<List<Int>>): List<List<Int>> {
        val empty = mutableListOf<Pair<Int, Int>>()
        for (r in 0..3) for (c in 0..3) if (grid[r][c] == 0) empty.add(r to c)
        if (empty.isEmpty()) return grid
        val (rr, cc) = empty.random()
        val m = grid.map { it.toMutableList() }
        m[rr][cc] = if (Random.nextFloat() < 0.85f) 2 else 4
        return m.map { it.toList() }
    }

    fun initialGrid(): List<List<Int>> = spawnTile(spawnTile(List(4) { List(4) { 0 } }))

    var grid by remember { mutableStateOf(initialGrid()) }
    var score by remember { mutableIntStateOf(0) }
    var gameOver by remember { mutableStateOf(false) }

    fun slideLine(line: List<Int>): Pair<List<Int>, Int> {
        val nonZero = line.filter { it != 0 }.toMutableList()
        val out = mutableListOf<Int>()
        var gained = 0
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

    fun hasMoves(g: List<List<Int>>): Boolean {
        for (r in 0..3) for (c in 0..3) {
            if (g[r][c] == 0) return true
            if (r < 3 && g[r][c] == g[r + 1][c]) return true
            if (c < 3 && g[r][c] == g[r][c + 1]) return true
        }
        return false
    }

    fun move(dir: String) {
        if (gameOver) return
        val next = MutableList(4) { MutableList(4) { 0 } }
        var gained = 0
        when (dir) {
            "LEFT" -> for (r in 0..3) {
                val (row, g) = slideLine(grid[r]); next[r] = row.toMutableList(); gained += g
            }
            "RIGHT" -> for (r in 0..3) {
                val (row, g) = slideLine(grid[r].reversed()); next[r] = row.reversed().toMutableList(); gained += g
            }
            "UP" -> for (c in 0..3) {
                val col = (0..3).map { grid[it][c] }
                val (res, g) = slideLine(col); gained += g
                for (r in 0..3) next[r][c] = res[r]
            }
            "DOWN" -> for (c in 0..3) {
                val col = (3 downTo 0).map { grid[it][c] }
                val (res, g) = slideLine(col); gained += g
                for (r in 0..3) next[3 - r][c] = res[r]
            }
        }
        val nextImmutable = next.map { it.toList() }
        if (nextImmutable != grid) {
            score += gained
            val spawned = spawnTile(nextImmutable)
            grid = spawned
            if (!hasMoves(spawned)) {
                gameOver = true
                val maxTile = spawned.flatten().maxOrNull() ?: 2
                val grade = if (maxTile >= 1024) "S" else if (maxTile >= 256) "A" else "B"
                onFinish(score, 1f, grade, 0)
            }
        }
    }

    fun tileColor(v: Int): Color = when (v) {
        0 -> Color(0xFF242636)
        2 -> Color(0xFFFFFBF0)
        4 -> Color(0xFFFFF0A5)
        8 -> Color(0xFFFFC078)
        16 -> Color(0xFFFF9DE2)
        32 -> Color(0xFF7CD4FF)
        64 -> Color(0xFFC7B8FF)
        128 -> Color(0xFFCCFF00)
        256 -> Color(0xFF4BE3B0)
        else -> Color(0xFFFF4D8D)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("BEAT 2048", style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.pixelDisplayFont, fontWeight = FontWeight.Black), color = tokens.palette.ink)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { grid = initialGrid(); score = 0; gameOver = false }) { Text("Reset") }
                OutlinedButton(onClick = onExit) { Text("Exit") }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OrngPillBadge(text = "PTS $score", useMono = true, bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF111111))
            OrngPillBadge(text = "MAX ${grid.flatten().maxOrNull() ?: 2}", useMono = true, bgColor = Color(0xFFFFD84D), contentColor = Color(0xFF111111))
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF15161F))
                .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (r in 0..3) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (c in 0..3) {
                        val v = grid[r][c]
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(tileColor(v))
                                .border(if (v > 0) 2.dp else 1.dp, Color(0xFF111111), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (v > 0) {
                                Text(
                                    text = v.toString(),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = if (v >= 1000) 15.sp else 20.sp
                                    ),
                                    color = Color(0xFF111111)
                                )
                            }
                        }
                    }
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(onClick = { move("LEFT") }, contentPadding = PaddingValues(0.dp), modifier = Modifier.weight(1f).height(48.dp)) { Text("◀") }
            Button(onClick = { move("UP") }, contentPadding = PaddingValues(0.dp), modifier = Modifier.weight(1f).height(48.dp)) { Text("▲") }
            Button(onClick = { move("DOWN") }, contentPadding = PaddingValues(0.dp), modifier = Modifier.weight(1f).height(48.dp)) { Text("▼") }
            Button(onClick = { move("RIGHT") }, contentPadding = PaddingValues(0.dp), modifier = Modifier.weight(1f).height(48.dp)) { Text("▶") }
        }
    }
}

// 11. SYNTH SNAKE (14x14 Retro Grid)
@Composable
fun SynthSnakeGame(
    onFinish: (score: Int, accuracy: Float, grade: String, coins: Int) -> Unit,
    onExit: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val gridN = 14
    var snake by remember { mutableStateOf(listOf(7 to 7, 7 to 6, 7 to 5)) }
    var dir by remember { mutableStateOf(0 to 1) }
    var food by remember { mutableStateOf(3 to 10) }
    var score by remember { mutableIntStateOf(0) }
    var gameOver by remember { mutableStateOf(false) }

    fun resetSnake() {
        snake = listOf(7 to 7, 7 to 6, 7 to 5)
        dir = 0 to 1
        food = Random.nextInt(gridN) to Random.nextInt(gridN)
        score = 0
        gameOver = false
    }

    LaunchedEffect(gameOver) {
        while (!gameOver) {
            delay(175L)
            val head = snake.first()
            val next = (head.first + dir.first) to (head.second + dir.second)
            if (next.first !in 0 until gridN || next.second !in 0 until gridN || next in snake) {
                gameOver = true
                val grade = if (score >= 400) "S" else if (score >= 200) "A" else "B"
                onFinish(score, 1f, grade, 0)
            } else {
                val ate = next == food
                val newSnake = listOf(next) + if (ate) snake else snake.dropLast(1)
                snake = newSnake
                if (ate) {
                    score += 50
                    var cand = Random.nextInt(gridN) to Random.nextInt(gridN)
                    while (cand in newSnake) cand = Random.nextInt(gridN) to Random.nextInt(gridN)
                    food = cand
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("SYNTH SNAKE", style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.pixelDisplayFont, fontWeight = FontWeight.Black), color = tokens.palette.ink)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = ::resetSnake) { Text("Reset") }
                OutlinedButton(onClick = onExit) { Text("Exit") }
            }
        }
        OrngPillBadge(text = "PTS $score · LEN ${snake.size}", useMono = true, bgColor = Color(0xFF4BE3B0), contentColor = Color(0xFF111111))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF12141C))
                .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
        ) {
            val cw = size.width / gridN
            val ch = size.height / gridN
            drawCircle(Color(0xFFFF4D9E), radius = cw * 0.4f, center = Offset((food.second + 0.5f) * cw, (food.first + 0.5f) * ch))
            snake.forEachIndexed { idx, (r, c) ->
                drawRoundRect(
                    color = if (idx == 0) Color(0xFFCCFF00) else Color(0xFF4BE3B0),
                    topLeft = Offset(c * cw + 2f, r * ch + 2f),
                    size = Size(cw - 4f, ch - 4f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(onClick = { if (dir != 0 to 1) dir = 0 to -1 }, contentPadding = PaddingValues(0.dp), modifier = Modifier.weight(1f).height(48.dp)) { Text("◀") }
            Button(onClick = { if (dir != 1 to 0) dir = -1 to 0 }, contentPadding = PaddingValues(0.dp), modifier = Modifier.weight(1f).height(48.dp)) { Text("▲") }
            Button(onClick = { if (dir != -1 to 0) dir = 1 to 0 }, contentPadding = PaddingValues(0.dp), modifier = Modifier.weight(1f).height(48.dp)) { Text("▼") }
            Button(onClick = { if (dir != 0 to -1) dir = 0 to 1 }, contentPadding = PaddingValues(0.dp), modifier = Modifier.weight(1f).height(48.dp)) { Text("▶") }
        }
    }
}

// 12. TEMPO TAPPER (BPM Precision Reflex)
@Composable
fun TempoTapperGame(
    targetBpm: Int,
    onFinish: (score: Int, accuracy: Float, grade: String, coins: Int) -> Unit,
    onExit: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val safeTarget = targetBpm.coerceIn(65, 180)
    val taps = remember { mutableStateListOf<Long>() }
    var lastTapMs by remember { mutableLongStateOf(0L) }
    var measuredBpm by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("TEMPO TAPPER", style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.pixelDisplayFont, fontWeight = FontWeight.Black), color = tokens.palette.ink)
            OutlinedButton(onClick = onExit) { Text("Exit") }
        }
        OrngPillBadge(text = "TARGET: $safeTarget BPM · TAPS ${taps.size}/10", useMono = true, bgColor = Color(0xFFFFD84D), contentColor = Color(0xFF111111))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(if (finished) Color(0xFFCCFF00) else Color(0xFFC7B8FF))
                .border(2.8.dp, Color(0xFF111111), RoundedCornerShape(18.dp))
                .clickable(enabled = !finished) {
                    val now = System.currentTimeMillis()
                    if (lastTapMs > 0L) {
                        val dt = (now - lastTapMs).coerceIn(150L, 2000L)
                        taps.add(dt)
                        val avgMs = taps.average()
                        measuredBpm = (60_000.0 / avgMs).toInt()
                    }
                    lastTapMs = now
                    if (taps.size >= 10) {
                        finished = true
                        val diff = abs(measuredBpm - safeTarget)
                        val acc = (1f - diff / safeTarget.toFloat()).coerceIn(0f, 1f)
                        val score = (acc * 1000).toInt()
                        val grade = when {
                            diff <= 3 -> "S"
                            diff <= 8 -> "A"
                            diff <= 15 -> "B"
                            else -> "C"
                        }
                        onFinish(score, acc, grade, 0)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (measuredBpm > 0) "$measuredBpm BPM" else "TAP TO THE BEAT!",
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                    color = Color(0xFF111111)
                )
                Text(
                    text = if (finished) "Target was $safeTarget BPM!" else "Tap 10 times at $safeTarget BPM",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF222222),
                    textAlign = TextAlign.Center
                )
            }
        }
        if (finished) {
            Button(onClick = { taps.clear(); lastTapMs = 0L; measuredBpm = 0; finished = false }) {
                Text("Try Again")
            }
        }
    }
}
