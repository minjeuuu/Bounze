package com.example.orng.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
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
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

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
// 1. RHYTHM TAP — FULL-SONG MULTI-PATTERN CHART (Singles, Doubles, Stairs & Hold Notes)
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
    val view = LocalView.current
    val laneColors = remember {
        listOf(Color(0xFFCCFF00), Color(0xFFFF4D9E), Color(0xFF00E5FF), Color(0xFFFFD84D))
    }

    data class BeatNote(
        val id: Int,
        val targetMs: Long,
        val lane: Int,
        val holdDurationMs: Long = 0L,
        var judged: Boolean = false,
        var holding: Boolean = false
    )

    data class HitRing(val lane: Int, var life: Float, val color: Color)

    val fullChart = remember(track?.id, track?.durationMs, track?.bpm) {
        val durMs = (track?.durationMs ?: 90_000L).coerceIn(30_000L, 420_000L)
        val bpm = (track?.bpm ?: 116).coerceIn(72, 180)
        val beatMs = (60_000L / bpm).coerceIn(320L, 820L)
        val rawOnsets = runCatching {
            Json.decodeFromString<List<Long>>(track?.beatOnsetsJson ?: "[]")
        }.getOrDefault(emptyList())

        val timeline = if (rawOnsets.size >= 40) {
            rawOnsets.filter { it in 1200L..(durMs - 1200L) }
        } else {
            buildList {
                var t = 1400L
                while (t < durMs - 1400L) {
                    add(t)
                    t += beatMs
                }
            }
        }

        val rng = Random((track?.id?.hashCode() ?: 42))
        val generated = mutableListOf<BeatNote>()
        var idCounter = 0
        var prevLane = rng.nextInt(4)
        var i = 0
        while (i < timeline.size) {
            val ms = timeline[i]
            val phraseBeat = i % 16
            when {
                phraseBeat == 4 || phraseBeat == 12 -> {
                    val l1 = rng.nextInt(4)
                    val l2 = (l1 + 1 + rng.nextInt(3)) % 4
                    generated.add(BeatNote(idCounter++, ms, l1))
                    generated.add(BeatNote(idCounter++, ms, l2))
                    prevLane = l2
                    i++
                }
                phraseBeat == 8 && i + 2 < timeline.size -> {
                    val holdLen = (timeline[i + 2] - ms).coerceIn(450L, 1400L)
                    val lane = (prevLane + 1 + rng.nextInt(3)) % 4
                    generated.add(BeatNote(idCounter++, ms, lane, holdDurationMs = holdLen))
                    prevLane = lane
                    i += 2
                }
                phraseBeat == 0 && i + 3 < timeline.size -> {
                    val ascending = rng.nextBoolean()
                    for (step in 0..3) {
                        val lane = if (ascending) step else (3 - step)
                        generated.add(BeatNote(idCounter++, timeline[i + step], lane))
                        prevLane = lane
                    }
                    i += 4
                }
                else -> {
                    val lane = (prevLane + 1 + rng.nextInt(3)) % 4
                    generated.add(BeatNote(idCounter++, ms, lane))
                    prevLane = lane
                    i++
                }
            }
        }
        generated
    }

    val notes = remember(track?.id) { fullChart.map { it.copy() }.toMutableList() }
    val hitRings = remember { mutableListOf<HitRing>() }
    var score by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var bestCombo by remember { mutableIntStateOf(0) }
    var hits by remember { mutableIntStateOf(0) }
    var totalJudged by remember { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf("READY") }
    var running by remember { mutableStateOf(false) }
    var paused by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    var simMs by remember { mutableLongStateOf(0L) }
    var frameTick by remember { mutableLongStateOf(0L) }
    val laneFlashes = remember { FloatArray(4) }
    val laneHeld = remember { BooleanArray(4) }

    val chartEndMs = remember(fullChart) {
        (fullChart.maxOfOrNull { it.targetMs + it.holdDurationMs } ?: 30_000L) + 1200L
    }

    fun resetChart() {
        notes.clear()
        notes.addAll(fullChart.map { it.copy() })
        hitRings.clear()
        score = 0
        combo = 0
        bestCombo = 0
        hits = 0
        totalJudged = 0
        feedback = "READY"
        simMs = 0L
        paused = false
        finished = false
        laneFlashes.fill(0f)
        laneHeld.fill(false)
    }

    LaunchedEffect(running, paused, finished) {
        var lastNanos = 0L
        while (running && !paused && !finished) {
            withFrameNanos { now ->
                val dtSec = if (lastNanos == 0L) 0.016f else ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = now
                for (l in 0..3) {
                    if (laneFlashes[l] > 0f && !laneHeld[l]) {
                        laneFlashes[l] = (laneFlashes[l] - dtSec * 5f).coerceAtLeast(0f)
                    }
                }
                val rIt = hitRings.listIterator()
                while (rIt.hasNext()) {
                    val r = rIt.next()
                    r.life -= dtSec * 3.2f
                    if (r.life <= 0f) rIt.remove()
                }

                simMs = if (isPlaying) positionMs + latencyMs else simMs + (dtSec * 1000f).toLong()

                notes.forEach { n ->
                    if (n.holding && !n.judged) {
                        val endMs = n.targetMs + n.holdDurationMs
                        if (laneHeld[n.lane]) {
                            score += (dtSec * 160f).toInt()
                            if (simMs >= endMs - 80L) {
                                n.judged = true
                                n.holding = false
                                totalJudged++
                                hits++
                                combo++
                                if (combo > bestCombo) bestCombo = combo
                                score += 200
                                feedback = "HOLD PERFECT!"
                                hitRings.add(HitRing(n.lane, 1f, laneColors[n.lane % 4]))
                            }
                        } else if (simMs < endMs - 240L) {
                            n.judged = true
                            n.holding = false
                            totalJudged++
                            combo = 0
                            feedback = "HOLD DROPPED"
                        } else {
                            n.judged = true
                            n.holding = false
                            totalJudged++
                            hits++
                            combo++
                            if (combo > bestCombo) bestCombo = combo
                            score += 120
                            feedback = "HOLD GOOD!"
                        }
                    } else if (!n.judged && simMs > n.targetMs + 280L) {
                        n.judged = true
                        totalJudged++
                        combo = 0
                        feedback = "MISS"
                    }
                }

                if (notes.all { it.judged } || simMs > chartEndMs) {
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
                frameTick++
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
                Column {
                    Text(
                        text = track?.title ?: "Demo Beat",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                        color = tokens.palette.ink,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${notes.size} notes · Singles, Doubles & Holds",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                        color = tokens.palette.inkMuted,
                        maxLines = 1
                    )
                }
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(20.dp))
                    Text("START FULL SONG", style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, softWrap = false)
                }
            }
        } else if (finished) {
            val accPct = if (totalJudged > 0) ((hits.toFloat() / totalJudged) * 100).toInt() else 100
            OrngCard(containerColor = Color(0xFFCCFF00)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("SONG CLEAR!", style = MaterialTheme.typography.titleLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, softWrap = false)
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
                        .height(320.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF12131C))
                        .border(2.8.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                ) {
                    val tick = frameTick
                    if (tick < 0L) return@Canvas
                    val laneW = size.width / 4f
                    val hitY = size.height * 0.84f
                    val noteH = 20.dp.toPx()
                    val noteCorner = 8.dp.toPx()
                    val strokeW = 2.2.dp.toPx()
                    val lookAheadMs = 1600f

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
                            drawLine(Color(0x33FFFFFF), Offset(l * laneW, 0f), Offset(l * laneW, size.height), 1.5.dp.toPx())
                        }
                    }
                    drawLine(Color(0x55CCFF00), Offset(0f, hitY), Offset(size.width, hitY), 10.dp.toPx())
                    drawLine(Color(0xFFCCFF00), Offset(0f, hitY), Offset(size.width, hitY), 3.dp.toPx())

                    hitRings.forEach { ring ->
                        val cx = (ring.lane + 0.5f) * laneW
                        val radius = (16.dp.toPx() + (1f - ring.life) * 28.dp.toPx())
                        drawCircle(
                            color = ring.color.copy(alpha = ring.life.coerceIn(0f, 1f)),
                            radius = radius,
                            center = Offset(cx, hitY),
                            style = Stroke(3.dp.toPx())
                        )
                    }

                    notes.forEach { n ->
                        if (!n.judged) {
                            val dtStart = n.targetMs - simMs
                            val dtEnd = (n.targetMs + n.holdDurationMs) - simMs
                            if (dtEnd >= -260L && dtStart <= lookAheadMs.toLong()) {
                                val headY = (hitY - (dtStart / lookAheadMs) * (hitY - noteH)).coerceAtMost(hitY)
                                val x = n.lane * laneW + laneW * 0.09f
                                val noteColor = laneColors[n.lane % 4]

                                if (n.holdDurationMs > 0L) {
                                    val tailY = (hitY - (dtEnd / lookAheadMs) * (hitY - noteH)).coerceAtLeast(0f)
                                    val tailTop = minOf(tailY, headY)
                                    val tailH = abs(headY - tailTop).coerceAtLeast(4f)
                                    drawRoundRect(
                                        color = noteColor.copy(alpha = if (n.holding) 0.88f else 0.45f),
                                        topLeft = Offset(n.lane * laneW + laneW * 0.28f, tailTop),
                                        size = Size(laneW * 0.44f, tailH),
                                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                    )
                                }

                                drawRoundRect(
                                    color = noteColor,
                                    topLeft = Offset(x, headY - noteH / 2f),
                                    size = Size(laneW * 0.82f, noteH),
                                    cornerRadius = CornerRadius(noteCorner, noteCorner)
                                )
                                drawRoundRect(
                                    color = Color(0xFF111111),
                                    topLeft = Offset(x, headY - noteH / 2f),
                                    size = Size(laneW * 0.82f, noteH),
                                    cornerRadius = CornerRadius(noteCorner, noteCorner),
                                    style = Stroke(strokeW)
                                )
                            }
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("1", "2", "3", "4").forEachIndexed { lane, keyLabel ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(66.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(laneColors[lane])
                            .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
                            .pointerInput(lane, paused) {
                                detectTapGestures(
                                    onPress = {
                                        if (paused) return@detectTapGestures
                                        laneHeld[lane] = true
                                        laneFlashes[lane] = 1f
                                        val hit = notes.firstOrNull { note ->
                                            !note.judged && !note.holding && note.lane == lane && abs(note.targetMs - simMs) <= 260L
                                        }
                                        if (hit != null) {
                                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                            hitRings.add(HitRing(lane, 1f, laneColors[lane]))
                                            if (hit.holdDurationMs > 0L) {
                                                hit.holding = true
                                                feedback = "HOLD..."
                                            } else {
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
                                            }
                                        } else {
                                            combo = 0
                                            feedback = "MISS"
                                        }
                                        tryAwaitRelease()
                                        laneHeld[lane] = false
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = keyLabel,
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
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

// =========================================================================
// 2. GUESS THE TRACK (100% Spoiler-Free Mystery Wave Deck + Streak)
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
    val view = LocalView.current
    var round by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var snippetSec by remember { mutableIntStateOf(5) }
    var timeLeft by remember { mutableIntStateOf(snippetSec) }
    var currentTarget by remember { mutableStateOf<TrackEntity?>(null) }
    var options by remember { mutableStateOf<List<TrackEntity>>(emptyList()) }
    var statusText by remember { mutableStateOf("Pick clip length & tap Play Snippet!") }

    val waveAnim = rememberInfiniteTransition(label = "guess_wave")
    val wavePhase by waveAnim.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
        label = "guess_phase"
    )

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
            statusText = "Snippet ended — lock in your guess!"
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
            if (streak > 1) GameStatPill("${streak}x", Color(0xFFCCFF00))
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF14151D))
                .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            val bars = 24
            val gap = 4.dp.toPx()
            val bw = ((size.width - gap * (bars - 1)) / bars).coerceAtLeast(3f)
            val active = currentTarget != null && timeLeft > 0
            for (i in 0 until bars) {
                val amp = if (active) (0.24f + 0.72f * abs(sin(wavePhase + i * 0.55f))).coerceIn(0.18f, 1f) else 0.16f
                val bh = size.height * amp
                val col = when (i % 3) {
                    0 -> Color(0xFFCCFF00)
                    1 -> Color(0xFFFF9DE2)
                    else -> Color(0xFF7CD4FF)
                }
                drawRoundRect(
                    color = col,
                    topLeft = Offset(i * (bw + gap), (size.height - bh) / 2f),
                    size = Size(bw, bh),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
            }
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
                onClick = { round = 1; score = 0; streak = 0; correctCount = 0; nextRound() },
                containerColor = Color(0xFFCCFF00),
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(20.dp))
                    Text("PLAY SNIPPET", style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, softWrap = false)
                }
            }
        } else {
            options.forEach { opt ->
                BrutalMechanicalButton(
                    onClick = {
                        onPauseAudio()
                        val isCorrect = opt.id == currentTarget?.id
                        if (isCorrect) {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            correctCount++
                            streak++
                            score += 120 + timeLeft * 15 + streak * 20
                            statusText = "Correct! It was ${opt.title}"
                        } else {
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            streak = 0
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
// 3. LYRIC FILL-IN-THE-BLANK (Crash-Proof, Context Lines, Cover Art, Streak & Hint)
// =========================================================================

private data class LyricBlankQuestion(
    val track: TrackEntity?,
    val songTitle: String,
    val artist: String,
    val prevLine: String,
    val blankedLine: String,
    val nextLine: String,
    val answer: String,
    val choices: List<String>
)

@Composable
fun LyricFillBlankGame(
    tracks: List<TrackEntity>,
    lyrics: List<LyricsEntity>,
    onFinish: (score: Int, accuracy: Float, grade: String, coins: Int) -> Unit,
    onExit: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    var sessionSeed by remember { mutableIntStateOf(0) }

    val questions = remember(lyrics, tracks, sessionSeed) {
        runCatching {
            val wordBank = lyrics.flatMap { le ->
                LrcParser.parse(le.lrcText).lines.flatMap { line ->
                    line.text.split(Regex("\\s+"))
                        .map { it.trim(',', '.', '!', '?', '"', '\'', '(', ')') }
                        .filter { it.length in 4..12 && it.all(Char::isLetter) }
                }
            }.distinctBy { it.lowercase(Locale.US) }

            val fallbackBank = listOf("midnight", "melody", "rhythm", "velvet", "forever", "shadow", "electric", "memory", "horizon", "gravity")

            lyrics.flatMap { le ->
                val parsed = LrcParser.parse(le.lrcText)
                val trk = tracks.firstOrNull { it.id == le.trackId }
                val tName = trk?.title?.ifBlank { "Track" } ?: "Track"
                val artistName = trk?.artist?.ifBlank { "Artist" } ?: "Artist"
                parsed.lines.mapIndexedNotNull { idx, line ->
                    val cleanWords = line.text.split(Regex("\\s+"))
                        .map { it.trim(',', '.', '!', '?', '"', '\'', '(', ')') }
                        .filter { it.length in 4..12 && it.all(Char::isLetter) }
                    val answer = cleanWords.maxByOrNull { it.length }?.takeIf { it.isNotBlank() } ?: return@mapIndexedNotNull null
                    val blanked = line.text.replaceFirst(answer, "________")
                    val pool = (wordBank + fallbackBank)
                        .filter { !it.equals(answer, ignoreCase = true) }
                        .distinctBy { it.lowercase(Locale.US) }
                        .shuffled()
                        .take(3)
                    LyricBlankQuestion(
                        track = trk,
                        songTitle = tName,
                        artist = artistName,
                        prevLine = parsed.lines.getOrNull(idx - 1)?.text.orEmpty(),
                        blankedLine = blanked,
                        nextLine = parsed.lines.getOrNull(idx + 1)?.text.orEmpty(),
                        answer = answer,
                        choices = (pool + answer).shuffled()
                    )
                }
            }.shuffled().take(8)
        }.getOrDefault(emptyList())
    }

    var qIdx by remember(sessionSeed) { mutableIntStateOf(0) }
    var score by remember(sessionSeed) { mutableIntStateOf(0) }
    var correct by remember(sessionSeed) { mutableIntStateOf(0) }
    var streak by remember(sessionSeed) { mutableIntStateOf(0) }
    var bestStreak by remember(sessionSeed) { mutableIntStateOf(0) }
    var typed by remember(sessionSeed) { mutableStateOf("") }
    var hintRevealed by remember(sessionSeed, qIdx) { mutableStateOf(false) }
    var feedbackBanner by remember(sessionSeed, qIdx) { mutableStateOf<Pair<Boolean, String>?>(null) }

    fun submitAnswer(guess: String, isTypedBonus: Boolean) {
        val current = questions.getOrNull(qIdx) ?: return
        if (feedbackBanner != null) return
        val ok = guess.trim().equals(current.answer, ignoreCase = true)
        if (ok) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            correct++
            streak++
            if (streak > bestStreak) bestStreak = streak
            val basePts = if (isTypedBonus) 160 else 110
            val hintPenalty = if (hintRevealed) 25 else 0
            val pts = (basePts + streak * 20 - hintPenalty).coerceAtLeast(60)
            score += pts
            feedbackBanner = true to "CORRECT! +$pts PTS"
        } else {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            streak = 0
            feedbackBanner = false to "IT WAS: ${current.answer.uppercase(Locale.US)}"
        }
        scope.launch {
            delay(850L)
            typed = ""
            feedbackBanner = null
            qIdx++
            if (qIdx >= questions.size) {
                val acc = correct.toFloat() / questions.size.coerceAtLeast(1)
                val grade = when {
                    acc >= 0.9f -> "S"
                    acc >= 0.7f -> "A"
                    acc >= 0.5f -> "B"
                    else -> "C"
                }
                onFinish(score, acc, grade, 0)
            }
        }
    }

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

        val q = questions.getOrNull(qIdx)
        if (q == null) {
            val accPct = ((correct.toFloat() / questions.size.coerceAtLeast(1)) * 100).toInt()
            OrngCard(containerColor = Color(0xFFCCFF00)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "LYRIC MASTER! SCORE $score",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                        color = Color(0xFF111111)
                    )
                    Text(
                        text = "CORRECT: $correct / ${questions.size} ($accPct%) · BEST STREAK: ${bestStreak}x",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = Color(0xFF111111)
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BrutalMechanicalButton(
                            onClick = { sessionSeed++ },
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GameStatPill("Q ${qIdx + 1}/${questions.size}", Color(0xFFFFD84D))
                    GameStatPill("PTS $score", Color(0xFFCCFF00))
                    if (streak > 0) GameStatPill("${streak}x", Color(0xFFFF9DE2))
                }
                BrutalMechanicalButton(
                    onClick = { hintRevealed = true },
                    containerColor = Color(0xFF7CD4FF),
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Lightbulb, contentDescription = "Hint", tint = Color(0xFF111111), modifier = Modifier.size(14.dp))
                        Text("HINT", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                    }
                }
            }

            OrngCard(containerColor = Color(0xFF14151E)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GenerativeAlbumCover(track = q.track, size = 42.dp, cornerRadius = 8.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(q.songTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(q.artist, style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = Color(0xFFCCFF00), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    Box(modifier = Modifier.fillMaxWidth().height(1.4.dp).background(Color.White.copy(alpha = 0.14f)))

                    if (q.prevLine.isNotBlank()) {
                        Text(
                            text = q.prevLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.45f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = q.blankedLine,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black,
                            lineHeight = 28.sp
                        ),
                        color = Color(0xFFCCFF00)
                    )
                    if (q.nextLine.isNotBlank()) {
                        Text(
                            text = q.nextLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.45f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    val firstLetter = q.answer.firstOrNull()?.uppercaseChar() ?: '?'
                    if (hintRevealed) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF7CD4FF))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "STARTS WITH '$firstLetter' · ${q.answer.length} LETTERS",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = Color(0xFF111111)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = feedbackBanner != null, enter = fadeIn(), exit = fadeOut()) {
                feedbackBanner?.let { (isOk, msg) ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isOk) Color(0xFFCCFF00) else Color(0xFFFF6B6B))
                            .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                            .padding(vertical = 10.dp, horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = Color(0xFF111111)
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = typed,
                    onValueChange = { typed = it },
                    placeholder = { Text("Type missing word (+50 bonus)...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                BrutalMechanicalButton(
                    onClick = { submitAnswer(typed, isTypedBonus = true) },
                    containerColor = Color(0xFFCCFF00),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    Text("GO", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, softWrap = false)
                }
            }

            q.choices.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { ch ->
                        BrutalMechanicalButton(
                            onClick = { submitAnswer(ch, isTypedBonus = false) },
                            containerColor = tokens.palette.surface,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 12.dp, horizontal = 8.dp)
                        ) {
                            Text(
                                text = ch.uppercase(Locale.US),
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
// 4. BEAT CATCHER (60/120 FPS Vsync + Particles + Combo Multiplier + Haptics)
// =========================================================================

@Composable
fun BeatCatcherGame(
    bpm: Int,
    onFinish: (score: Int, accuracy: Float, grade: String, coins: Int) -> Unit,
    onExit: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    data class FallingDrop(val id: Int, val xFrac: Float, var yFrac: Float, val isGlitch: Boolean, val isShield: Boolean)
    data class CatchSpark(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, val color: Color)

    val drops = remember { mutableListOf<FallingDrop>() }
    val sparks = remember { mutableListOf<CatchSpark>() }
    var playerX by remember { mutableFloatStateOf(0.5f) }
    var score by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var lives by remember { mutableIntStateOf(3) }
    var shieldActive by remember { mutableStateOf(false) }
    var ended by remember { mutableStateOf(false) }
    var catchFlash by remember { mutableFloatStateOf(0f) }
    var frameTick by remember { mutableLongStateOf(0L) }

    fun restartCatcher() {
        drops.clear()
        sparks.clear()
        playerX = 0.5f
        score = 0
        combo = 0
        lives = 3
        shieldActive = false
        catchFlash = 0f
        ended = false
        frameTick++
    }

    LaunchedEffect(ended, bpm) {
        var nextId = 1
        var elapsedSec = 0f
        var spawnAccum = 0f
        val spawnIntervalSec = (60f / bpm.coerceIn(72, 160)).coerceIn(0.36f, 0.78f)
        var lastNanos = 0L

        while (!ended) {
            withFrameNanos { now ->
                val dt = if (lastNanos == 0L) 0.016f else ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = now
                elapsedSec += dt
                spawnAccum += dt

                if (catchFlash > 0f) catchFlash = (catchFlash - dt * 3.5f).coerceAtLeast(0f)

                val sIt = sparks.listIterator()
                while (sIt.hasNext()) {
                    val sp = sIt.next()
                    sp.x += sp.vx * dt
                    sp.y += sp.vy * dt
                    sp.vy += 1.4f * dt
                    sp.life -= dt * 2.6f
                    if (sp.life <= 0f) sIt.remove()
                }

                if (spawnAccum >= spawnIntervalSec) {
                    spawnAccum -= spawnIntervalSec
                    val r = (nextId * 37) % 10
                    drops.add(
                        FallingDrop(
                            id = nextId++,
                            xFrac = (((nextId * 73) % 78) + 11) / 100f,
                            yFrac = -0.05f,
                            isGlitch = r in 7..8,
                            isShield = r == 9
                        )
                    )
                }

                val it = drops.listIterator()
                while (it.hasNext()) {
                    val d = it.next()
                    d.yFrac += dt * 0.60f
                    if (d.yFrac in 0.77f..0.94f && abs(d.xFrac - playerX) < 0.18f) {
                        if (d.isGlitch) {
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            combo = 0
                            if (shieldActive) shieldActive = false else lives--
                        } else {
                            view.performHapticFeedback(if (d.isShield) HapticFeedbackConstants.KEYBOARD_TAP else HapticFeedbackConstants.CLOCK_TICK)
                            if (d.isShield) shieldActive = true
                            combo++
                            score += (if (d.isShield) 75 else 50) + combo * 5
                            catchFlash = 1f
                            val col = if (d.isShield) Color(0xFF00E5FF) else Color(0xFFCCFF00)
                            repeat(6) {
                                sparks.add(
                                    CatchSpark(
                                        x = d.xFrac,
                                        y = 0.86f,
                                        vx = (Random.nextFloat() - 0.5f) * 0.7f,
                                        vy = -Random.nextFloat() * 0.6f,
                                        life = 1f,
                                        color = col
                                    )
                                )
                            }
                        }
                        it.remove()
                    } else if (d.yFrac > 1.05f) {
                        it.remove()
                    }
                }

                if (lives <= 0 || elapsedSec >= 24f) {
                    ended = true
                    onFinish(score, (lives / 3f).coerceIn(0.3f, 1f), if (score >= 700) "S" else "A", 0)
                }
                frameTick++
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GameStatPill("PTS $score", Color(0xFFCCFF00))
            GameStatPill("HP $lives", Color(0xFFFF4D9E))
            if (combo > 1) GameStatPill("${combo}x", Color(0xFFFFD84D))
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
                        .height(370.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF12131C))
                        .border(2.8.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                        .pointerInput(Unit) {
                            detectTapGestures { pos ->
                                playerX = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0.14f, 0.86f)
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                playerX = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0.14f, 0.86f)
                            }
                        }
                ) {
                    val tick = frameTick
                    if (tick < 0L) return@Canvas

                    val gridStep = size.width / 5f
                    for (i in 1..4) {
                        drawLine(Color(0x16FFFFFF), Offset(i * gridStep, 0f), Offset(i * gridStep, size.height), 1.dp.toPx())
                    }

                    val dropR = 16.dp.toPx()
                    val strokeW = 2.6.dp.toPx()
                    val shadowOff = 3.5.dp.toPx()
                    drops.forEach { d ->
                        val cx = d.xFrac * size.width
                        val cy = d.yFrac * size.height
                        val c = when {
                            d.isGlitch -> Color(0xFFFF4D4D)
                            d.isShield -> Color(0xFF00E5FF)
                            else -> Color(0xFFCCFF00)
                        }
                        drawCircle(Color(0xFF000000), radius = dropR, center = Offset(cx + shadowOff, cy + shadowOff))
                        drawCircle(c, radius = dropR, center = Offset(cx, cy))
                        drawCircle(Color(0xFF111111), radius = dropR, center = Offset(cx, cy), style = Stroke(strokeW))
                        drawCircle(Color.White.copy(alpha = 0.7f), radius = dropR * 0.28f, center = Offset(cx - dropR * 0.28f, cy - dropR * 0.28f))
                    }

                    sparks.forEach { sp ->
                        val sz = (6.dp.toPx() * sp.life).coerceAtLeast(2f)
                        drawRoundRect(
                            color = sp.color.copy(alpha = sp.life.coerceIn(0f, 1f)),
                            topLeft = Offset(sp.x * size.width - sz / 2f, sp.y * size.height - sz / 2f),
                            size = Size(sz, sz),
                            cornerRadius = CornerRadius(2f, 2f)
                        )
                    }

                    val px = playerX * size.width
                    val py = size.height * 0.88f
                    val podW = 96.dp.toPx()
                    val podH = 30.dp.toPx()
                    val podCorner = 13.dp.toPx()

                    if (catchFlash > 0f) {
                        drawCircle(Color(0xFFFF9DE2).copy(alpha = catchFlash * 0.45f), radius = 52.dp.toPx(), center = Offset(px, py))
                    }
                    drawRoundRect(
                        color = Color(0xFF000000),
                        topLeft = Offset(px - podW / 2f + shadowOff, py - podH / 2f + shadowOff),
                        size = Size(podW, podH),
                        cornerRadius = CornerRadius(podCorner, podCorner)
                    )
                    drawRoundRect(
                        color = if (shieldActive) Color(0xFF00E5FF) else Color(0xFFFFD84D),
                        topLeft = Offset(px - podW / 2f, py - podH / 2f),
                        size = Size(podW, podH),
                        cornerRadius = CornerRadius(podCorner, podCorner)
                    )
                    drawRoundRect(
                        color = Color(0xFF111111),
                        topLeft = Offset(px - podW / 2f, py - podH / 2f),
                        size = Size(podW, podH),
                        cornerRadius = CornerRadius(podCorner, podCorner),
                        style = Stroke(2.8.dp.toPx())
                    )
                }
            }
            Text(
                text = "DRAG OR TAP TO CATCH LIME BEATS & DODGE RED GLITCHES",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                color = tokens.palette.inkMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// =========================================================================
// 5. COVER MATCH (Matches by UNIQUE COVER ART — Full-Bleed Large Covers + Bounce)
// =========================================================================

@Composable
fun AlbumMemoryMatchGame(
    tracks: List<TrackEntity>,
    onFinish: (score: Int, accuracy: Float, grade: String, coins: Int) -> Unit,
    onExit: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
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

    data class CoverCard(
        val uid: Int,
        val matchKey: String,
        val colorHex: String,
        val sampleTrack: TrackEntity? = null,
        var revealed: Boolean = false,
        var matched: Boolean = false
    )

    fun buildDeck(): List<CoverCard> {
        val uniqueCoverTracks = tracks
            .filter { !it.artUri.isNullOrBlank() }
            .distinctBy { it.artUri }
            .shuffled()
        val fallbackTracks = tracks.distinctBy { it.id }.shuffled()
        val pool = (uniqueCoverTracks + fallbackTracks).distinctBy { it.artUri?.takeIf { u -> u.isNotBlank() } ?: it.id }

        val base = List(pairCount) { idx ->
            val t = if (pool.isNotEmpty()) pool[idx % pool.size] else null
            val key = t?.artUri?.takeIf { it.isNotBlank() } ?: t?.id ?: "card_$idx"
            val hex = t?.artSeedColorHex ?: "#D7C5F9"
            Triple(key, hex, t)
        }
        return (base + base).shuffled().mapIndexed { uid, (key, hex, trk) ->
            CoverCard(uid = uid, matchKey = key, colorHex = hex, sampleTrack = trk)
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
            if (list[a].matchKey == list[b].matchKey) {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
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
                    val popScale by animateFloatAsState(
                        targetValue = if (card.matched) 0.96f else if (isUp) 1.03f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "cover_match_scale_$globalIdx"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .graphicsLayer { scaleX = popScale; scaleY = popScale }
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isUp) cardColor else Color(0xFF181924))
                            .border(
                                width = if (card.matched) 2.8.dp else 2.dp,
                                color = if (card.matched) Color(0xFFCCFF00) else Color(0xFF111111),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .bouncyClick {
                                if (!isUp && secondIdx == null) {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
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
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isUp && card.sampleTrack != null) {
                            GenerativeAlbumCover(
                                track = card.sampleTrack,
                                size = 120.dp,
                                cornerRadius = 10.dp,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = "?",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color(0xFFCCFF00),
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
