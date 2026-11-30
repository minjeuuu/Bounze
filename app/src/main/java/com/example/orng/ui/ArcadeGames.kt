package com.example.orng.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.drawscope.Stroke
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

@Composable
private fun GameStatPill(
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

// =========================================================================
// 1. RHYTHM TAP (4-Lane Neon Neo-Brutalist Beat Chart)
// =========================================================================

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
    val laneColors = remember {
        listOf(Color(0xFFCCFF00), Color(0xFFFF4D9E), Color(0xFF00E5FF), Color(0xFFFFD84D))
    }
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
    var feedback by remember { mutableStateOf("READY") }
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
        feedback = "READY"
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
                onFinish(score, acc, grade, 0)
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
                    text = track?.title ?: "Demo Beat",
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                    color = tokens.palette.ink,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (running && !finished) {
                BrutalMechanicalButton(
                    onClick = { paused = !paused },
                    containerColor = Color(0xFFFFD84D),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(if (paused) "RESUME" else "PAUSE", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, softWrap = false)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GameStatPill("PTS $score", Color(0xFFCCFF00))
            GameStatPill("COMBO ${combo}x", Color(0xFFFFD84D))
            GameStatPill(feedback, Color(0xFFFF9DE2))
        }

        if (!running) {
            OrngCard(containerColor = tokens.palette.surface2) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "LATENCY CALIBRATION: ${latencyMs}ms",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = tokens.palette.ink,
                        maxLines = 1,
                        softWrap = false
                    )
                    Slider(value = latencyMs.toFloat(), onValueChange = { onLatencyChange(it.toInt()) }, valueRange = -150f..150f)
                }
            }
            BrutalMechanicalButton(
                onClick = {
                    resetChart()
                    onSeekStart()
                    if (!isPlaying) onTogglePlay()
                    running = true
                },
                containerColor = Color(0xFFCCFF00),
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 14.dp)
            ) {
                Text("START CHART ▶", style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, softWrap = false)
            }
        } else if (finished) {
            val accPct = if (totalJudged > 0) ((hits.toFloat() / totalJudged) * 100).toInt() else 100
            OrngCard(containerColor = Color(0xFFCCFF00)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("STAGE CLEAR!", style = MaterialTheme.typography.titleLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, softWrap = false)
                    Text("SCORE $score · HITS $hits/${notes.size} · ACC $accPct% · MAX ${bestCombo}x", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BrutalMechanicalButton(
                            onClick = {
                                resetChart()
                                onSeekStart()
                                if (!isPlaying) onTogglePlay()
                                running = true
                            },
                            containerColor = Color(0xFF111111),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 12.dp)
                        ) {
                            Text("PLAY AGAIN", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFFCCFF00), maxLines = 1, softWrap = false)
                        }
                        BrutalMechanicalButton(
                            onClick = onExit,
                            containerColor = Color.White,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 12.dp)
                        ) {
                            Text("ARCADE", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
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
                        .height(280.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF12131C))
                        .border(2.8.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                ) {
                    val laneW = size.width / 4f
                    val hitY = size.height * 0.84f
                    for (l in 0..3) {
                        val flash = laneFlashes[l]
                        if (flash > 0f) {
                            drawRect(
                                color = laneColors[l].copy(alpha = flash * 0.35f),
                                topLeft = Offset(l * laneW, 0f),
                                size = Size(laneW, size.height)
                            )
                        }
                        if (l > 0) {
                            drawLine(Color(0x33FFFFFF), Offset(l * laneW, 0f), Offset(l * laneW, size.height), 2f)
                        }
                    }
                    drawLine(Color(0x55CCFF00), Offset(0f, hitY), Offset(size.width, hitY), 16f)
                    drawLine(Color(0xFFCCFF00), Offset(0f, hitY), Offset(size.width, hitY), 5f)

                    notes.forEach { n ->
                        if (!n.judged) {
                            val dt = n.targetMs - simMs
                            if (dt in -260L..1600L) {
                                val y = hitY - (dt / 1600f) * (hitY - 14f)
                                val x = n.lane * laneW + laneW * 0.12f
                                val noteColor = laneColors[n.lane % 4]
                                drawRoundRect(
                                    color = noteColor,
                                    topLeft = Offset(x, y - 13f),
                                    size = Size(laneW * 0.76f, 26f),
                                    cornerRadius = CornerRadius(10f, 10f)
                                )
                                drawRoundRect(
                                    color = Color(0xFF111111),
                                    topLeft = Offset(x, y - 13f),
                                    size = Size(laneW * 0.76f, 26f),
                                    cornerRadius = CornerRadius(10f, 10f),
                                    style = Stroke(2.5f)
                                )
                            }
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("1", "2", "3", "4").forEachIndexed { lane, keyLabel ->
                    BrutalMechanicalButton(
                        onClick = {
                            if (paused) return@BrutalMechanicalButton
                            laneFlashes[lane] = 1f
                            val hit = notes.firstOrNull { note -> !note.judged && note.lane == lane && abs(note.targetMs - simMs) <= 260L }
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
                        containerColor = laneColors[lane],
                        modifier = Modifier.weight(1f).height(62.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(keyLabel, style = MaterialTheme.typography.titleLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

// =========================================================================
// 2. GUESS THE TRACK
// =========================================================================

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
    var statusText by remember { mutableStateOf("Pick snippet length & tap Play Snippet!") }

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
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(3, 5, 10).forEach { sec ->
                NeoBrutalOptionPill(
                    label = "${sec}S CLIP",
                    selected = snippetSec == sec,
                    selectedColor = Color(0xFFCCFF00),
                    onClick = { snippetSec = sec }
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GameStatPill("ROUND $round/5", Color(0xFF7CD4FF))
            GameStatPill("PTS $score", Color(0xFFFFD84D))
            GameStatPill("${timeLeft}S", Color(0xFFFF9DE2))
        }
        Text(
            text = statusText,
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
            color = tokens.palette.ink
        )

        if (tracks.isEmpty()) {
            OrngCard(containerColor = tokens.palette.surface2) {
                Text(
                    "Import local tracks in Library first to play Guess the Track!",
                    modifier = Modifier.padding(14.dp),
                    color = tokens.palette.inkMuted
                )
            }
        } else if (currentTarget == null) {
            BrutalMechanicalButton(
                onClick = { round = 1; score = 0; correctCount = 0; nextRound() },
                containerColor = Color(0xFFCCFF00),
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 14.dp)
            ) {
                Text("PLAY SNIPPET ▶", style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, softWrap = false)
            }
        } else {
            options.forEach { opt ->
                BrutalMechanicalButton(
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
                            onFinish(score, acc, grade, 0)
                            currentTarget = null
                        } else {
                            round++
                            nextRound()
                        }
                    },
                    containerColor = tokens.palette.surface,
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterStart,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = "${opt.title} — ${opt.artist}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                        color = tokens.palette.ink,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// =========================================================================
// 3. LYRIC FILL-IN-THE-BLANK (2x2 Choice Grid — Zero Cut Words!)
// =========================================================================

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
        if (questions.isEmpty()) {
            OrngCard(containerColor = tokens.palette.surface2) {
                Text(
                    "Load synced lyrics on at least one track to play Lyric Blank!",
                    modifier = Modifier.padding(16.dp),
                    color = tokens.palette.inkMuted
                )
            }
            return@Column
        }
        if (qIdx >= questions.size) {
            OrngCard(containerColor = Color(0xFFCCFF00)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ALL DONE! SCORE $score", style = MaterialTheme.typography.titleLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, softWrap = false)
                    Text("CORRECT: $correct / ${questions.size}", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BrutalMechanicalButton(
                            onClick = { qIdx = 0; score = 0; correct = 0; typed = "" },
                            containerColor = Color(0xFF111111),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 12.dp)
                        ) {
                            Text("PLAY AGAIN", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFFCCFF00), maxLines = 1, softWrap = false)
                        }
                        BrutalMechanicalButton(
                            onClick = onExit,
                            containerColor = Color.White,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 12.dp)
                        ) {
                            Text("ARCADE", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, softWrap = false)
                        }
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
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GameStatPill("Q ${qIdx + 1}/${questions.size}", Color(0xFFFFD84D))
                GameStatPill(songTitle.take(18), Color(0xFF7CD4FF))
            }
            OrngCard(containerColor = Color(0xFFFFFBF0)) {
                Text(
                    text = promptLine,
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                    color = Color(0xFF111111)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = typed,
                    onValueChange = { typed = it },
                    placeholder = { Text("Type missing word...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                BrutalMechanicalButton(
                    onClick = {
                        val ok = typed.trim().equals(answer, ignoreCase = true)
                        if (ok) { correct++; score += 150 }
                        typed = ""
                        qIdx++
                        if (qIdx >= questions.size) {
                            onFinish(score, correct.toFloat() / questions.size, if (correct >= 4) "S" else "A", 0)
                        }
                    },
                    containerColor = Color(0xFFCCFF00),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    Text("GO", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, softWrap = false)
                }
            }
            // 2x2 Choice Grid so words never wrap/cut
            choices.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { ch ->
                        BrutalMechanicalButton(
                            onClick = {
                                if (ch.equals(answer, true)) { correct++; score += 100 }
                                typed = ""
                                qIdx++
                                if (qIdx >= questions.size) {
                                    onFinish(score, correct.toFloat() / questions.size, if (correct >= 4) "S" else "A", 0)
                                }
                            },
                            containerColor = tokens.palette.surface,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 12.dp, horizontal = 8.dp)
                        ) {
                            Text(
                                text = ch.uppercase(),
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = tokens.palette.ink,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 4. BEAT CATCHER (Pure Drag Neon Arena)
// =========================================================================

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
                onFinish(score, (lives / 3f).coerceIn(0.3f, 1f), if (score >= 700) "S" else "A", 0)
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GameStatPill("PTS $score", Color(0xFFCCFF00))
            GameStatPill("HP $lives", Color(0xFFFF4D9E))
            if (shieldActive) GameStatPill("SHIELD", Color(0xFF00E5FF))
        }
        if (ended) {
            OrngCard(containerColor = Color(0xFF8CFF9B)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("RUN COMPLETE!", style = MaterialTheme.typography.titleLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, softWrap = false)
                    Text("FINAL SCORE: $score", style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BrutalMechanicalButton(
                            onClick = ::restartCatcher,
                            containerColor = Color(0xFF111111),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 12.dp)
                        ) {
                            Text("PLAY AGAIN", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFFCCFF00), maxLines = 1, softWrap = false)
                        }
                        BrutalMechanicalButton(
                            onClick = onExit,
                            containerColor = Color.White,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 12.dp)
                        ) {
                            Text("ARCADE", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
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
                        .height(300.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF12131C))
                        .border(2.8.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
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
                            d.isGlitch -> Color(0xFFFF4D4D)
                            d.isShield -> Color(0xFF00E5FF)
                            else -> Color(0xFFCCFF00)
                        }
                        drawCircle(c.copy(alpha = 0.25f), radius = 24f, center = Offset(cx, cy))
                        drawCircle(c, radius = 15f, center = Offset(cx, cy))
                        drawCircle(Color(0xFF111111), radius = 15f, center = Offset(cx, cy), style = Stroke(2.5f))
                    }
                    val px = playerX * size.width
                    val py = size.height * 0.88f
                    if (catchFlash > 0f) {
                        drawCircle(Color(0xFFFF9DE2).copy(alpha = catchFlash * 0.5f), radius = 58f, center = Offset(px, py))
                    }
                    drawRoundRect(
                        color = if (shieldActive) Color(0xFF00E5FF) else Color(0xFFFFD84D),
                        topLeft = Offset(px - 42f, py - 16f),
                        size = Size(84f, 32f),
                        cornerRadius = CornerRadius(14f, 14f)
                    )
                    drawRoundRect(
                        color = Color(0xFF111111),
                        topLeft = Offset(px - 42f, py - 16f),
                        size = Size(84f, 32f),
                        cornerRadius = CornerRadius(14f, 14f),
                        style = Stroke(3f)
                    )
                    drawCircle(Color(0xFF111111), radius = 4f, center = Offset(px - 15f, py))
                    drawCircle(Color(0xFF111111), radius = 4f, center = Offset(px + 15f, py))
                }
            }
            Text(
                text = "DRAG LEFT / RIGHT TO CATCH BEATS & DODGE RED GLITCHES",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                color = tokens.palette.inkMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// =========================================================================
// 5. ALBUM COVER MEMORY MATCH
// =========================================================================

@Composable
fun AlbumMemoryMatchGame(
    tracks: List<TrackEntity>,
    onFinish: (score: Int, accuracy: Float, grade: String, coins: Int) -> Unit,
    onExit: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    var gridPreset by remember { mutableStateOf("3x4") }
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
            delay(560L)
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
                onFinish(score, 1f, if (moves <= pairCount * 2) "S" else "A", 0)
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("3x4", "4x4", "5x6").forEach { sizeKey ->
                    NeoBrutalOptionPill(
                        label = sizeKey,
                        selected = gridPreset == sizeKey,
                        selectedColor = Color(0xFFFFD84D),
                        onClick = { gridPreset = sizeKey; firstIdx = null; secondIdx = null; moves = 0; solved = false }
                    )
                }
            }
            GameStatPill("MOVES $moves", Color(0xFFCCFF00))
        }

        if (solved) {
            OrngCard(containerColor = Color(0xFFCCFF00)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("CLEARED IN $moves MOVES!", style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, softWrap = false)
                    BrutalMechanicalButton(
                        onClick = { cards = buildDeck(); firstIdx = null; secondIdx = null; moves = 0; solved = false },
                        containerColor = Color(0xFF111111),
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 11.dp)
                    ) {
                        Text("PLAY AGAIN", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFFCCFF00), maxLines = 1, softWrap = false)
                    }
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
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isUp) cardColor else Color(0xFF181924))
                            .border(
                                width = if (card.matched) 2.6.dp else 2.dp,
                                color = if (card.matched) Color(0xFFCCFF00) else Color(0xFF111111),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .bouncyClick {
                                if (!isUp && secondIdx == null) {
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
                            }
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isUp && card.sampleTrack != null) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                GenerativeAlbumCover(track = card.sampleTrack, size = 36.dp, cornerRadius = 6.dp)
                                Text(
                                    text = card.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Black),
                                    color = Color(0xFF111111),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Text(
                                text = if (isUp) card.label else "?",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                color = if (isUp) Color(0xFF111111) else Color(0xFFCCFF00),
                                textAlign = TextAlign.Center,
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
