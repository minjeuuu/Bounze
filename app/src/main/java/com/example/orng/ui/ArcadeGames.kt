package com.example.orng.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.data.LyricsEntity
import com.example.orng.data.TrackEntity
import com.example.orng.lyrics.LrcParser
import com.example.ui.theme.AlbumArtPastelExtractor
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import kotlin.math.abs

// 1. RHYTHM TAP
@Composable
fun RhythmTapGame(
    track: TrackEntity?,
    positionMs: Long,
    isPlaying: Boolean,
    latencyMs: Int,
    onLatencyChange: (Int) -> Unit,
    onTogglePlay: () -> Unit,
    onSeekStart: () -> Unit,
    onFinish: (score: Int, accuracy: Float, grade: String, coins: Int) -> Unit,
    onExit: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val onsets = remember(track?.id) {
        val raw = runCatching { Json.decodeFromString<List<Long>>(track?.beatOnsetsJson ?: "[]") }.getOrDefault(emptyList())
        if (raw.isNotEmpty()) raw else List(28) { (it + 1) * 650L }
    }

    data class BeatNote(val id: Int, val targetMs: Long, val lane: Int, var judged: Boolean = false)

    fun buildNotes(): MutableList<BeatNote> =
        onsets.take(28).mapIndexed { idx, ms -> BeatNote(idx, ms, (idx * 3 + (track?.bpm ?: 92)) % 4) }.toMutableList()

    val notes = remember(track?.id) { buildNotes() }
    var score by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var bestCombo by remember { mutableIntStateOf(0) }
    var hits by remember { mutableIntStateOf(0) }
    var totalJudged by remember { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf("Tap lanes when notes cross the glow line!") }
    var running by remember { mutableStateOf(false) }
    var paused by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    var simMs by remember { mutableStateOf(0L) }
    val laneFlashes = remember { mutableStateListOf(0f, 0f, 0f, 0f) }

    fun resetChart() {
        notes.clear()
        notes.addAll(buildNotes())
        score = 0
        combo = 0
        bestCombo = 0
        hits = 0
        totalJudged = 0
        feedback = "Tap lanes when notes cross the glow line!"
        simMs = 0L
        paused = false
        finished = false
        for (i in 0..3) laneFlashes[i] = 0f
    }

    LaunchedEffect(running, paused, finished) {
        while (running && !paused && !finished) {
            delay(16L)
            for (i in 0..3) {
                if (laneFlashes[i] > 0f) laneFlashes[i] = (laneFlashes[i] - 0.08f).coerceAtLeast(0f)
            }
            simMs = if (isPlaying) positionMs + latencyMs else simMs + 16L
            notes.forEach { n ->
                if (!n.judged && simMs > n.targetMs + 280L) {
                    n.judged = true
                    totalJudged++
                    combo = 0
                    feedback = "MISS"
                }
            }
            if (notes.all { it.judged } || simMs > (onsets.take(28).lastOrNull() ?: 12_000L) + 900L) {
                finished = true
                val acc = if (totalJudged > 0) hits.toFloat() / totalJudged else 1f
                val grade = when {
                    acc >= 0.9f -> "S"
                    acc >= 0.75f -> "A"
                    acc >= 0.5f -> "B"
                    else -> "C"
                }
                val coins = (score / 150).coerceIn(3, 25)
                onFinish(score, acc, grade, coins)
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GenerativeAlbumCover(track = track, size = 34.dp, cornerRadius = 8.dp)
                Text(
                    text = "RHYTHM TAP · ${track?.title ?: "Demo"}",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.pixelDisplayFont, fontWeight = FontWeight.Bold),
                    color = tokens.palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (running && !finished) {
                    OutlinedButton(onClick = { paused = !paused }) { Text(if (paused) "Resume" else "Pause") }
                }
                OutlinedButton(onClick = onExit) { Text("Exit") }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(tokens.palette.surface2)
                    .border(1.2.dp, tokens.palette.borderColor, RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text("PTS $score", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.arcadeFont, fontSize = 8.sp), color = tokens.palette.ink)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(tokens.palette.cardHighlight)
                    .border(1.2.dp, tokens.palette.borderColor, RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text("COMBO ${combo}x", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.arcadeFont, fontSize = 8.sp), color = tokens.palette.ink)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(tokens.palette.accent2.copy(alpha = 0.5f))
                    .border(1.2.dp, tokens.palette.borderColor, RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(feedback, style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.retroLcdFont, fontSize = 14.sp), color = tokens.palette.ink, maxLines = 1)
            }
        }

        if (!running) {
            Text("Latency Calibration: ${latencyMs}ms", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.retroLcdFont, fontSize = 15.sp), color = tokens.palette.ink)
            Slider(value = latencyMs.toFloat(), onValueChange = { onLatencyChange(it.toInt()) }, valueRange = -150f..150f)
            Button(onClick = {
                resetChart()
                onSeekStart()
                if (!isPlaying) onTogglePlay()
                running = true
            }, modifier = Modifier.fillMaxWidth()) {
                Text("START CHART ▶", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.arcadeFont, fontSize = 10.sp))
            }
        } else if (finished) {
            val accPct = if (totalJudged > 0) ((hits.toFloat() / totalJudged) * 100).toInt() else 100
            OrngCard(containerColor = tokens.palette.cardHighlight) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("STAGE CLEAR!", style = MaterialTheme.typography.titleLarge.copy(fontFamily = tokens.arcadeFont, fontSize = 14.sp), color = Color(0xFF111111))
                    Text("FINAL SCORE: $score · HITS: $hits/${notes.size} · ACC: $accPct% · MAX COMBO: ${bestCombo}x", style = MaterialTheme.typography.bodyMedium.copy(fontFamily = tokens.retroLcdFont, fontSize = 17.sp), color = Color(0xFF111111))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            resetChart()
                            onSeekStart()
                            if (!isPlaying) onTogglePlay()
                            running = true
                        }) { Text("Play Again") }
                        OutlinedButton(onClick = onExit) { Text("Save Score & Exit") }
                    }
                }
            }
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(tokens.palette.surface2)
                    .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
            ) {
                val laneW = size.width / 4f
                val hitY = size.height * 0.82f
                for (l in 0..3) {
                    val flash = laneFlashes[l]
                    if (flash > 0f) {
                        drawRect(
                            color = tokens.palette.accent2.copy(alpha = flash * 0.42f),
                            topLeft = Offset(l * laneW, 0f),
                            size = Size(laneW, size.height)
                        )
                    }
                    if (l > 0) {
                        drawLine(tokens.palette.borderColor.copy(alpha = 0.55f), Offset(l * laneW, 0f), Offset(l * laneW, size.height), 2f)
                    }
                }
                drawLine(tokens.palette.accent2.copy(alpha = 0.45f), Offset(0f, hitY), Offset(size.width, hitY), 14f)
                drawLine(tokens.palette.accent, Offset(0f, hitY), Offset(size.width, hitY), 5f)

                notes.forEach { n ->
                    if (!n.judged) {
                        val dt = n.targetMs - simMs
                        if (dt in -260L..1600L) {
                            val y = hitY - (dt / 1600f) * (hitY - 12f)
                            val x = n.lane * laneW + laneW * 0.14f
                            val noteColor = if (n.lane % 2 == 0) tokens.palette.accent else tokens.palette.accent2
                            drawRoundRect(
                                color = noteColor.copy(alpha = 0.3f),
                                topLeft = Offset(x - 4f, y - 16f),
                                size = Size(laneW * 0.72f + 8f, 32f),
                                cornerRadius = CornerRadius(16f, 16f)
                            )
                            drawRoundRect(
                                color = noteColor,
                                topLeft = Offset(x, y - 12f),
                                size = Size(laneW * 0.72f, 24f),
                                cornerRadius = CornerRadius(12f, 12f)
                            )
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("D", "F", "J", "K").forEachIndexed { lane, keyLabel ->
                    Button(
                        onClick = {
                            if (paused) return@Button
                            laneFlashes[lane] = 1f
                            val hit = notes.firstOrNull { !n -> !n.judged && n.lane == lane && abs(n.targetMs - simMs) <= 260L }
                            if (hit != null) {
                                hit.judged = true
                                totalJudged++
                                hits++
                                val diff = abs(hit.targetMs - simMs)
                                if (diff <= 110L) {
                                    combo++
                                    if (combo > bestCombo) bestCombo = combo
                                    score += 150 + combo * 10
                                    feedback = "PERFECT!"
                                } else {
                                    combo++
                                    if (combo > bestCombo) bestCombo = combo
                                    score += 80 + combo * 5
                                    feedback = "GOOD!"
                                }
                            } else {
                                combo = 0
                                feedback = "MISS"
                            }
                        },
                        modifier = Modifier.weight(1f).height(56.dp)
                    ) {
                        Text(keyLabel, style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.arcadeFont, fontSize = 12.sp))
                    }
                }
            }
        }
    }
}

// 2. GUESS THE TRACK
@Composable
fun GuessTheTrackGame(
    tracks: List<TrackEntity>,
    onPlaySnippet: (TrackEntity) -> Unit,
    onPauseAudio: () -> Unit,
    onFinish: (score: Int, accuracy: Float, grade: String, coins: Int) -> Unit,
    onExit: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    var round by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var snippetSec by remember { mutableIntStateOf(5) }
    var timeLeft by remember { mutableIntStateOf(snippetSec) }
    var currentTarget by remember { mutableStateOf<TrackEntity?>(null) }
    var options by remember { mutableStateOf<List<TrackEntity>>(emptyList()) }
    var statusText by remember { mutableStateOf("Pick snippet length & press Play Snippet!") }

    fun nextRound() {
        val target = tracks.randomOrNull() ?: return
        val others = tracks.filter { it.id != target.id }.shuffled().take(3)
        currentTarget = target
        options = (others + target).shuffled()
        timeLeft = snippetSec
        statusText = "Listening... guess within ${snippetSec}s!"
        onPlaySnippet(target)
    }

    LaunchedEffect(currentTarget?.id, round) {
        if (currentTarget != null) {
            while (timeLeft > 0) {
                delay(1000L)
                timeLeft--
            }
            onPauseAudio()
            statusText = "Snippet ended — make your guess!"
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "GUESS THE TRACK",
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.pixelDisplayFont, fontWeight = FontWeight.Bold),
                color = tokens.palette.ink
            )
            OutlinedButton(onClick = { onPauseAudio(); onExit() }) { Text("Exit") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(3, 5, 10).forEach { sec ->
                FilterChip(selected = snippetSec == sec, onClick = { snippetSec = sec }, label = { Text("${sec}s snippet") })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OrngPillBadge(text = "ROUND $round/5", useMono = true)
            OrngPillBadge(text = "PTS $score", useMono = true, bgColor = tokens.palette.cardHighlight)
            OrngPillBadge(text = "${timeLeft}s", useMono = true)
        }
        Text(
            text = statusText,
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = tokens.retroLcdFont, fontSize = 18.sp),
            color = tokens.palette.accent
        )

        if (tracks.isEmpty()) {
            OrngCard {
                Text(
                    "Import local tracks in Library first to play Guess the Track!",
                    modifier = Modifier.padding(14.dp),
                    color = tokens.palette.inkMuted
                )
            }
        } else if (currentTarget == null) {
            Button(onClick = { round = 1; score = 0; correctCount = 0; nextRound() }, modifier = Modifier.fillMaxWidth()) {
                Text("PLAY SNIPPET ▶", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.arcadeFont, fontSize = 10.sp))
            }
        } else {
            options.forEach { opt ->
                OutlinedButton(
                    onClick = {
                        onPauseAudio()
                        val isCorrect = opt.id == currentTarget?.id
                        if (isCorrect) {
                            correctCount++
                            score += 120 + timeLeft * 15
                            statusText = "Correct! It was ${opt.title}"
                        } else {
                            statusText = "Oops! It was ${currentTarget?.title}"
                        }
                        if (round >= 5) {
                            val acc = correctCount / 5f
                            val grade = if (acc >= 0.8f) "S" else if (acc >= 0.6f) "A" else "B"
                            onFinish(score, acc, grade, (correctCount * 4).coerceAtLeast(3))
                            currentTarget = null
                        } else {
                            round++
                            nextRound()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("${opt.title} — ${opt.artist}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

// 3. LYRIC FILL-IN-THE-BLANK
@Composable
fun LyricFillBlankGame(
    tracks: List<TrackEntity>,
    lyrics: List<LyricsEntity>,
    onFinish: (score: Int, accuracy: Float, grade: String, coins: Int) -> Unit,
    onExit: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val questions = remember(lyrics, tracks) {
        lyrics.flatMap { le ->
            val parsed = LrcParser.parse(le.lrcText)
            val tName = tracks.firstOrNull { it.id == le.trackId }?.title ?: "Track"
            parsed.lines.mapNotNull { line ->
                val words = line.text.split(" ").filter { it.length >= 4 && it.all(Char::isLetter) }
                val answer = words.maxByOrNull { it.length } ?: return@mapNotNull null
                val blanked = line.text.replaceFirst(answer, "_____")
                Triple(tName, blanked, answer)
            }
        }.shuffled().take(5)
    }

    var qIdx by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var correct by remember { mutableIntStateOf(0) }
    var typed by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "LYRIC FILL-IN-THE-BLANK",
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.pixelDisplayFont, fontWeight = FontWeight.Bold),
                color = tokens.palette.ink
            )
            OutlinedButton(onClick = onExit) { Text("Exit") }
        }
        if (questions.isEmpty()) {
            OrngCard {
                Text(
                    "Add synced lyrics to at least one track to play Lyric Fill-in-the-Blank!",
                    modifier = Modifier.padding(16.dp),
                    color = tokens.palette.inkMuted
                )
            }
            return@Column
        }
        if (qIdx >= questions.size) {
            OrngCard(containerColor = tokens.palette.cardHighlight) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("All Done! Score: $score", style = MaterialTheme.typography.titleLarge, color = Color(0xFF111111))
                    Text("Correct: $correct / ${questions.size}", color = Color(0xFF111111))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { qIdx = 0; score = 0; correct = 0; typed = "" }) { Text("Play Again") }
                        OutlinedButton(onClick = onExit) { Text("Back to Arcade") }
                    }
                }
            }
        } else {
            val (songTitle, promptLine, answer) = questions[qIdx]
            val choices = remember(qIdx) {
                val distractors = listOf("pastel", "midnight", "melody", "lavender", "rhythm", "lantern", "static")
                    .filter { !it.equals(answer, true) }
                    .shuffled()
                    .take(3)
                (distractors + answer).shuffled()
            }
            OrngPillBadge(text = "Question ${qIdx + 1}/${questions.size} · $songTitle")
            OrngCard {
                Text(promptLine, modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.titleMedium, color = tokens.palette.ink)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = typed,
                    onValueChange = { typed = it },
                    placeholder = { Text("Type missing word...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = {
                    val ok = typed.trim().equals(answer, ignoreCase = true)
                    if (ok) { correct++; score += 150 }
                    typed = ""
                    qIdx++
                    if (qIdx >= questions.size) {
                        onFinish(score, correct.toFloat() / questions.size, if (correct >= 4) "S" else "A", (correct * 4).coerceAtLeast(3))
                    }
                }) { Text("Submit") }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                choices.forEach { ch ->
                    OutlinedButton(
                        onClick = {
                            if (ch.equals(answer, true)) { correct++; score += 100 }
                            typed = ""
                            qIdx++
                            if (qIdx >= questions.size) {
                                onFinish(score, correct.toFloat() / questions.size, if (correct >= 4) "S" else "A", (correct * 4).coerceAtLeast(3))
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text(ch, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }
        }
    }
}

// 4. COMPANION BEAT CATCHER
@Composable
fun BeatCatcherGame(
    bpm: Int,
    onFinish: (score: Int, accuracy: Float, grade: String, coins: Int) -> Unit,
    onExit: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    data class FallingDrop(val id: Int, val xFrac: Float, var yFrac: Float, val isGlitch: Boolean, val isShield: Boolean)

    val drops = remember { mutableStateListOf<FallingDrop>() }
    var playerX by remember { mutableFloatStateOf(0.5f) }
    var score by remember { mutableIntStateOf(0) }
    var lives by remember { mutableIntStateOf(3) }
    var shieldActive by remember { mutableStateOf(false) }
    var tick by remember { mutableIntStateOf(0) }
    var ended by remember { mutableStateOf(false) }
    var catchFlash by remember { mutableFloatStateOf(0f) }

    fun restartCatcher() {
        drops.clear()
        playerX = 0.5f
        score = 0
        lives = 3
        shieldActive = false
        tick = 0
        catchFlash = 0f
        ended = false
    }

    LaunchedEffect(ended, bpm) {
        var nextId = 1
        val spawnEvery = ((60_000f / bpm.coerceIn(60, 160)) / 32f).toInt().coerceIn(10, 28)
        while (!ended) {
            delay(32L)
            tick++
            if (catchFlash > 0f) catchFlash = (catchFlash - 0.12f).coerceAtLeast(0f)
            if (tick % spawnEvery == 0) {
                val r = (tick * 37) % 10
                drops.add(
                    FallingDrop(
                        id = nextId++,
                        xFrac = (((tick * 73) % 86) + 7) / 100f,
                        yFrac = 0f,
                        isGlitch = r in 7..8,
                        isShield = r == 9
                    )
                )
            }
            val iterator = drops.listIterator()
            while (iterator.hasNext()) {
                val d = iterator.next()
                d.yFrac += 0.022f
                if (d.yFrac >= 0.80f && d.yFrac <= 0.94f && abs(d.xFrac - playerX) < 0.13f) {
                    if (d.isGlitch) {
                        if (shieldActive) shieldActive = false else lives--
                    } else if (d.isShield) {
                        shieldActive = true
                        score += 60
                        catchFlash = 1f
                    } else {
                        score += 50
                        catchFlash = 1f
                    }
                    iterator.remove()
                } else if (d.yFrac > 1.02f) {
                    iterator.remove()
                }
            }
            if (lives <= 0 || tick >= 620) {
                ended = true
                onFinish(score, (lives / 3f).coerceIn(0.3f, 1f), if (score >= 700) "S" else "A", (score / 60).coerceIn(3, 20))
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "BEAT CATCHER",
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.pixelDisplayFont, fontWeight = FontWeight.Bold),
                color = tokens.palette.ink
            )
            OutlinedButton(onClick = onExit) { Text("Exit") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OrngPillBadge(text = "PTS $score", useMono = true, bgColor = tokens.palette.cardHighlight)
            OrngPillBadge(text = "HP $lives", useMono = true)
            if (shieldActive) OrngPillBadge(text = "SHIELD ON", useMono = true, bgColor = tokens.palette.success.copy(alpha = 0.25f))
        }
        if (ended) {
            OrngCard(containerColor = tokens.palette.cardHighlight) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("RUN COMPLETE!", style = MaterialTheme.typography.titleLarge.copy(fontFamily = tokens.arcadeFont, fontSize = 13.sp), color = Color(0xFF111111))
                    Text("SCORE: $score", style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.retroLcdFont, fontSize = 20.sp), color = Color(0xFF111111))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = ::restartCatcher) { Text("Play Again") }
                        OutlinedButton(onClick = onExit) { Text("Save Score & Exit") }
                    }
                }
            }
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(tokens.palette.surface2)
                    .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
                    .pointerInput(Unit) {
                        detectDragGestures { change, _ ->
                            playerX = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0.08f, 0.92f)
                        }
                    }
            ) {
                drops.forEach { d ->
                    val cx = d.xFrac * size.width
                    val cy = d.yFrac * size.height
                    val c = when {
                        d.isGlitch -> tokens.palette.danger
                        d.isShield -> tokens.palette.success
                        else -> tokens.palette.accent
                    }
                    drawCircle(c.copy(alpha = 0.24f), radius = 22f, center = Offset(cx, cy))
                    drawCircle(c, radius = 14f, center = Offset(cx, cy))
                    drawCircle(Color.White.copy(alpha = 0.7f), radius = 4.5f, center = Offset(cx - 3f, cy - 3f))
                }
                val px = playerX * size.width
                val py = size.height * 0.88f
                if (catchFlash > 0f) {
                    drawCircle(tokens.palette.accent2.copy(alpha = catchFlash * 0.55f), radius = 56f, center = Offset(px, py))
                }
                drawRoundRect(
                    color = if (shieldActive) tokens.palette.success else tokens.palette.ink,
                    topLeft = Offset(px - 38f, py - 16f),
                    size = Size(76f, 32f),
                    cornerRadius = CornerRadius(16f, 16f)
                )
                drawCircle(tokens.palette.surface, radius = 4f, center = Offset(px - 14f, py))
                drawCircle(tokens.palette.surface, radius = 4f, center = Offset(px + 14f, py))
            }
            Text("Drag left/right to catch pastel beats & dodge red glitches!", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
        }
    }
}

// 5. ALBUM COVER MEMORY MATCH
@Composable
fun AlbumMemoryMatchGame(
    tracks: List<TrackEntity>,
    onFinish: (score: Int, accuracy: Float, grade: String, coins: Int) -> Unit,
    onExit: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    var gridPreset by remember { mutableStateOf("3x4") } // 3x4, 4x4, 5x6
    val pairCount = when (gridPreset) {
        "4x4" -> 8
        "5x6" -> 15
        else -> 6
    }
    val cols = when (gridPreset) {
        "5x6" -> 5
        "4x4" -> 4
        else -> 3
    }

    data class MemoryCard(
        val uid: Int,
        val label: String,
        val colorHex: String,
        val sampleTrack: TrackEntity? = null,
        var revealed: Boolean = false,
        var matched: Boolean = false
    )

    fun buildDeck(): List<MemoryCard> {
        val base = List(pairCount) { idx ->
            val t = if (tracks.isNotEmpty()) tracks[idx % tracks.size] else null
            val label = t?.album?.take(8) ?: "Vol.${idx + 1}"
            val hex = t?.artSeedColorHex ?: "#D7C5F9"
            Triple(label, hex, t)
        }
        return (base + base).shuffled().mapIndexed { uid, (lbl, hex, trk) ->
            MemoryCard(uid = uid, label = lbl, colorHex = hex, sampleTrack = trk)
        }
    }

    var cards by remember(gridPreset, tracks.size) { mutableStateOf(buildDeck()) }
    var firstIdx by remember { mutableStateOf<Int?>(null) }
    var secondIdx by remember { mutableStateOf<Int?>(null) }
    var moves by remember { mutableIntStateOf(0) }
    var solved by remember { mutableStateOf(false) }

    LaunchedEffect(secondIdx) {
        val a = firstIdx
        val b = secondIdx
        if (a != null && b != null) {
            delay(600L)
            val list = cards.toMutableList()
            if (list[a].label == list[b].label) {
                list[a] = list[a].copy(matched = true)
                list[b] = list[b].copy(matched = true)
            } else {
                list[a] = list[a].copy(revealed = false)
                list[b] = list[b].copy(revealed = false)
            }
            cards = list
            firstIdx = null
            secondIdx = null
            if (list.all { it.matched } && !solved) {
                solved = true
                val score = (pairCount * 150 - moves * 12).coerceAtLeast(100)
                onFinish(score, 1f, if (moves <= pairCount * 2) "S" else "A", (pairCount + 2))
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "ALBUM MEMORY MATCH",
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.pixelDisplayFont, fontWeight = FontWeight.Bold),
                color = tokens.palette.ink
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { cards = buildDeck(); firstIdx = null; secondIdx = null; moves = 0; solved = false }) { Text("Reset") }
                OutlinedButton(onClick = onExit) { Text("Exit") }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf("3x4", "4x4", "5x6").forEach { sizeKey ->
                FilterChip(
                    selected = gridPreset == sizeKey,
                    onClick = { gridPreset = sizeKey; firstIdx = null; secondIdx = null; moves = 0; solved = false },
                    label = { Text(sizeKey) }
                )
            }
            Spacer(Modifier.weight(1f))
            OrngPillBadge(text = "MOVES $moves", useMono = true, bgColor = tokens.palette.cardHighlight)
        }

        if (solved) {
            OrngCard(containerColor = tokens.palette.cardHighlight) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("BOARD CLEARED IN $moves MOVES!", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = Color(0xFF111111))
                    Button(onClick = { cards = buildDeck(); firstIdx = null; secondIdx = null; moves = 0; solved = false }) { Text("Play Again") }
                }
            }
        }

        val rows = cards.chunked(cols)
        rows.forEachIndexed { rIdx, rowItems ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                rowItems.forEachIndexed { cIdx, card ->
                    val globalIdx = rIdx * cols + cIdx
                    val isUp = card.revealed || card.matched
                    val cardColor = AlbumArtPastelExtractor.hexToColor(card.colorHex, tokens.palette.accent2)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isUp) cardColor else tokens.palette.surface2)
                            .border(1.5.dp, if (card.matched) tokens.palette.success else tokens.palette.borderColor, RoundedCornerShape(10.dp))
                            .clickable(enabled = !isUp && secondIdx == null) {
                                val next = cards.toMutableList()
                                next[globalIdx] = next[globalIdx].copy(revealed = true)
                                cards = next
                                if (firstIdx == null) {
                                    firstIdx = globalIdx
                                } else {
                                    moves++
                                    secondIdx = globalIdx
                                }
                            }
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isUp && card.sampleTrack != null) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                GenerativeAlbumCover(track = card.sampleTrack, size = 34.dp, cornerRadius = 6.dp)
                                Text(
                                    text = card.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                    color = Color(0xFF231E2E),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Text(
                                text = if (isUp) card.label else "?",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = if (isUp) Color(0xFF231E2E) else tokens.palette.ink,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                        }
                    }
                }
            }
        }
    }
}
