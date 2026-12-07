package com.example.orng.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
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
import kotlin.math.max
import kotlin.math.roundToInt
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

@Composable
private fun CoreGameCalloutPop(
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
                style = MaterialTheme.typography.titleSmall.copy(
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

// 1. rhythm tap pro | true multi-touch integrated highway (zero detached buttons)
//    Supports Simultaneous Chords, Hold Trails, Difficulty, Scroll Speed & Fever 4x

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

    var difficulty by remember { mutableStateOf("NORMAL") } // CHILL, NORMAL, HYPER
    var scrollSpeed by remember { mutableFloatStateOf(1.25f) } // 1.0f, 1.25f, 1.5f, 1.75f

    data class BeatNote(
        val id: Int,
        val targetMs: Long,
        val lane: Int,
        val holdDurationMs: Long = 0L,
        var judged: Boolean = false,
        var holding: Boolean = false
    )

    data class HitRing(val lane: Int, var life: Float, val color: Color)
    data class RhythmSpark(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, val color: Color)

    val fullChart = remember(track?.id, track?.durationMs, track?.bpm, difficulty) {
        val durMs = (track?.durationMs ?: 90_000L).coerceIn(30_000L, 420_000L)
        val bpm = (track?.bpm ?: 116).coerceIn(72, 180)
        val beatMs = (60_000L / bpm).coerceIn(300L, 820L)
        val rawOnsets = runCatching {
            Json.decodeFromString<List<Long>>(track?.beatOnsetsJson ?: "[]")
        }.getOrDefault(emptyList())

        val baseTimeline = if (rawOnsets.size >= 40) {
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

        val timeline = when (difficulty) {
            "CHILL" -> baseTimeline.filterIndexed { idx, _ -> idx % 2 == 0 }
            "HYPER" -> buildList {
                baseTimeline.forEachIndexed { idx, ms ->
                    add(ms)
                    val next = baseTimeline.getOrNull(idx + 1)
                    if (next != null && next - ms >= 420L && idx % 3 == 0) {
                        add(ms + (next - ms) / 2L)
                    }
                }
            }
            else -> baseTimeline
        }

        val rng = Random((track?.id?.hashCode() ?: 42) + difficulty.hashCode())
        val generated = mutableListOf<BeatNote>()
        var idCounter = 0
        var prevLane = rng.nextInt(4)
        var i = 0
        while (i < timeline.size) {
            val ms = timeline[i]
            val phraseBeat = i % 16
            when {
                difficulty != "CHILL" && (phraseBeat == 4 || phraseBeat == 12) -> {
                    val l1 = rng.nextInt(4)
                    val l2 = (l1 + 1 + rng.nextInt(3)) % 4
                    generated.add(BeatNote(idCounter++, ms, l1))
                    generated.add(BeatNote(idCounter++, ms, l2))
                    prevLane = l2
                    i++
                }
                phraseBeat == 8 && i + 2 < timeline.size -> {
                    val holdLen = (timeline[i + 2] - ms).coerceIn(420L, 1350L)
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

    val notes = remember(track?.id, difficulty) { fullChart.map { it.copy() }.toMutableList() }
    val hitRings = remember { mutableListOf<HitRing>() }
    val sparks = remember { mutableListOf<RhythmSpark>() }
    val activePointers = remember { mutableMapOf<Long, Int>() }

    var score by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var bestCombo by remember { mutableIntStateOf(0) }
    var perfectCount by remember { mutableIntStateOf(0) }
    var greatCount by remember { mutableIntStateOf(0) }
    var missCount by remember { mutableIntStateOf(0) }
    var totalJudged by remember { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf("READY") }
    var feedbackColor by remember { mutableStateOf(Color(0xFFCCFF00)) }
    var running by remember { mutableStateOf(false) }
    var paused by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    var simMs by remember { mutableLongStateOf(0L) }
    var frameTick by remember { mutableLongStateOf(0L) }
    val laneFlashes = remember { FloatArray(4) }
    val laneHeld = remember { BooleanArray(4) }

    val feverMult = when {
        combo >= 40 -> 4
        combo >= 25 -> 3
        combo >= 12 -> 2
        else -> 1
    }

    val chartEndMs = remember(fullChart) {
        (fullChart.maxOfOrNull { it.targetMs + it.holdDurationMs } ?: 30_000L) + 1200L
    }

    fun spawnLaneSparks(lane: Int, col: Color, count: Int = 7) {
        val cx = (lane + 0.5f) / 4f
        repeat(count) {
            sparks.add(
                RhythmSpark(
                    x = cx,
                    y = 0.84f,
                    vx = (Random.nextFloat() - 0.5f) * 0.75f,
                    vy = -Random.nextFloat() * 0.65f - 0.1f,
                    life = 1f,
                    color = col
                )
            )
        }
    }

    fun triggerLaneTap(lane: Int) {
        if (paused || !running || finished) return
        laneFlashes[lane] = 1f
        val hit = notes.firstOrNull { note ->
            !note.judged && !note.holding && note.lane == lane && abs(note.targetMs - simMs) <= 265L
        }
        if (hit != null) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            hitRings.add(HitRing(lane, 1f, laneColors[lane]))
            spawnLaneSparks(lane, laneColors[lane])
            if (hit.holdDurationMs > 0L) {
                hit.holding = true
                feedback = "HOLD!"
                feedbackColor = laneColors[lane]
            } else {
                hit.judged = true
                totalJudged++
                val diff = abs(hit.targetMs - simMs)
                if (diff <= 105L) {
                    perfectCount++
                    combo++
                    if (combo > bestCombo) bestCombo = combo
                    score += (160 + combo * 10) * feverMult
                    feedback = if (feverMult > 1) "PERFECT ${feverMult}x!" else "PERFECT!"
                    feedbackColor = Color(0xFFCCFF00)
                } else {
                    greatCount++
                    combo++
                    if (combo > bestCombo) bestCombo = combo
                    score += (95 + combo * 5) * feverMult
                    feedback = "GREAT!"
                    feedbackColor = Color(0xFF7CD4FF)
                }
            }
        } else {
            combo = 0
            feedback = "EARLY / MISS"
            feedbackColor = Color(0xFFFF6B6B)
        }
    }

    fun resetChart() {
        notes.clear()
        notes.addAll(fullChart.map { it.copy() })
        hitRings.clear()
        sparks.clear()
        activePointers.clear()
        score = 0
        combo = 0
        bestCombo = 0
        perfectCount = 0
        greatCount = 0
        missCount = 0
        totalJudged = 0
        feedback = "READY"
        feedbackColor = Color(0xFFCCFF00)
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
                    r.life -= dtSec * 3.0f
                    if (r.life <= 0f) rIt.remove()
                }
                val sIt = sparks.listIterator()
                while (sIt.hasNext()) {
                    val sp = sIt.next()
                    sp.x += sp.vx * dtSec
                    sp.y += sp.vy * dtSec
                    sp.vy += 1.5f * dtSec
                    sp.life -= dtSec * 2.5f
                    if (sp.life <= 0f) sIt.remove()
                }

                simMs = if (isPlaying) positionMs + latencyMs else simMs + (dtSec * 1000f).toLong()

                notes.forEach { n ->
                    if (n.holding && !n.judged) {
                        val endMs = n.targetMs + n.holdDurationMs
                        if (laneHeld[n.lane]) {
                            score += (dtSec * 180f * feverMult).toInt()
                            if (simMs >= endMs - 85L) {
                                n.judged = true
                                n.holding = false
                                totalJudged++
                                perfectCount++
                                combo++
                                if (combo > bestCombo) bestCombo = combo
                                score += 220 * feverMult
                                feedback = "HOLD PERFECT!"
                                feedbackColor = Color(0xFFCCFF00)
                                hitRings.add(HitRing(n.lane, 1f, laneColors[n.lane % 4]))
                                spawnLaneSparks(n.lane, laneColors[n.lane % 4], 9)
                            }
                        } else if (simMs < endMs - 250L) {
                            n.judged = true
                            n.holding = false
                            totalJudged++
                            missCount++
                            combo = 0
                            feedback = "HOLD DROPPED"
                            feedbackColor = Color(0xFFFF6B6B)
                        } else {
                            n.judged = true
                            n.holding = false
                            totalJudged++
                            greatCount++
                            combo++
                            if (combo > bestCombo) bestCombo = combo
                            score += 130 * feverMult
                            feedback = "HOLD GREAT!"
                            feedbackColor = Color(0xFF7CD4FF)
                        }
                    } else if (!n.judged && simMs > n.targetMs + 280L) {
                        n.judged = true
                        totalJudged++
                        missCount++
                        combo = 0
                        feedback = "MISS"
                        feedbackColor = Color(0xFFFF6B6B)
                    }
                }

                if (notes.all { it.judged } || simMs > chartEndMs) {
                    finished = true
                    val hits = perfectCount + greatCount
                    val acc = if (totalJudged > 0) hits.toFloat() / totalJudged else 1f
                    val grade = when {
                        acc >= 0.96f && missCount == 0 -> "S+"
                        acc >= 0.90f -> "S"
                        acc >= 0.78f -> "A"
                        acc >= 0.58f -> "B"
                        else -> "C"
                    }
                    onFinish(score, acc, grade, 0)
                }
                frameTick++
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        text = track?.title ?: "Studio Beat Track",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                        color = tokens.palette.ink,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${notes.size} notes · $difficulty · ${scrollSpeed}x",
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

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            GameStatPill("PTS $score", Color(0xFFCCFF00))
            GameStatPill("COMBO ${combo}x", Color(0xFFFFD84D))
            if (feverMult > 1) GameStatPill("FEVER ${feverMult}x", Color(0xFFFF4D9E), Color.White)
            GameStatPill(feedback, feedbackColor)
        }

        if (!running) {
            OrngCard(containerColor = tokens.palette.surface) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "DIFFICULTY",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = tokens.palette.inkMuted
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("CHILL" to Color(0xFF8CFF9B), "NORMAL" to Color(0xFFCCFF00), "HYPER" to Color(0xFFFF4D9E)).forEach { (diff, col) ->
                            NeoBrutalOptionPill(
                                label = diff,
                                selected = difficulty == diff,
                                selectedColor = col,
                                onClick = { difficulty = diff },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Text(
                        text = "NOTE SCROLL SPEED",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = tokens.palette.inkMuted
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1.0f, 1.25f, 1.5f, 1.75f).forEach { spd ->
                            NeoBrutalOptionPill(
                                label = "${spd}x",
                                selected = abs(scrollSpeed - spd) < 0.01f,
                                selectedColor = Color(0xFF7CD4FF),
                                onClick = { scrollSpeed = spd },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Text(
                        text = "AUDIO LATENCY SYNC: ${latencyMs}ms",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = tokens.palette.ink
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
                contentPadding = PaddingValues(vertical = 15.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(20.dp))
                    Text("START FULL SONG", style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, softWrap = false)
                }
            }
        } else if (finished) {
            val hits = perfectCount + greatCount
            val accPct = if (totalJudged > 0) ((hits.toFloat() / totalJudged) * 100).toInt() else 100
            OrngCard(containerColor = Color(0xFFCCFF00)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("SONG CLEAR!", style = MaterialTheme.typography.headlineSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, softWrap = false)
                    Text(
                        text = "SCORE $score · ACC $accPct% · MAX COMBO ${bestCombo}x",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = Color(0xFF111111)
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GameStatPill("PERF $perfectCount", Color.White)
                        GameStatPill("GREAT $greatCount", Color(0xFF7CD4FF))
                        GameStatPill("MISS $missCount", Color(0xFFFF9DE2))
                    }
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
            // Full-Height Integrated 4-Lane Multi-Touch Highway (tap directly on lanes | chords supported!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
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
                        .height(430.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF10111A))
                        .border(
                            width = if (feverMult >= 3) 3.4.dp else 2.8.dp,
                            color = if (feverMult >= 3) Color(0xFFCCFF00) else Color(0xFF111111),
                            shape = RoundedCornerShape(16.dp)
                        )
                        // True Multi-Touch Lane Detector (supports simultaneous 2-thumb chords & hold+tap!)
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val laneWidth = (size.width / 4f).coerceAtLeast(1f)
                                    event.changes.forEach { change ->
                                        val pid = change.id.value
                                        if (change.pressed && !change.previousPressed) {
                                            val lane = (change.position.x / laneWidth).toInt().coerceIn(0, 3)
                                            activePointers[pid] = lane
                                            laneHeld[lane] = true
                                            triggerLaneTap(lane)
                                            change.consume()
                                        } else if (!change.pressed && change.previousPressed) {
                                            val releasedLane = activePointers.remove(pid)
                                            if (releasedLane != null) {
                                                laneHeld[releasedLane] = activePointers.values.any { it == releasedLane }
                                            }
                                            change.consume()
                                        }
                                    }
                                }
                            }
                        }
                ) {
                    val tick = frameTick
                    if (tick < 0L) return@Canvas
                    val laneW = size.width / 4f
                    val hitY = size.height * 0.84f
                    val noteH = 22.dp.toPx()
                    val noteCorner = 8.dp.toPx()
                    val strokeW = 2.2.dp.toPx()
                    val lookAheadMs = (1650f / scrollSpeed).coerceIn(850f, 1800f)

                    // Lane columns, receptor pads & press glow
                    for (l in 0..3) {
                        val flash = laneFlashes[l]
                        val held = laneHeld[l]
                        if (flash > 0f || held) {
                            drawRect(
                                color = laneColors[l].copy(alpha = max(flash * 0.34f, if (held) 0.24f else 0f)),
                                topLeft = Offset(l * laneW, 0f),
                                size = Size(laneW, size.height)
                            )
                        }
                        if (l > 0) {
                            drawLine(Color(0x28FFFFFF), Offset(l * laneW, 0f), Offset(l * laneW, size.height), 1.4.dp.toPx())
                        }

                        // Integrated Neon Receptor Pad directly on the highway
                        val rx = l * laneW + laneW * 0.08f
                        val rw = laneW * 0.84f
                        val rh = 32.dp.toPx()
                        val ry = hitY - rh / 2f
                        drawRoundRect(
                            color = if (held) laneColors[l] else laneColors[l].copy(alpha = 0.22f),
                            topLeft = Offset(rx, ry),
                            size = Size(rw, rh),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                        )
                        drawRoundRect(
                            color = laneColors[l],
                            topLeft = Offset(rx, ry),
                            size = Size(rw, rh),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                            style = Stroke(2.4.dp.toPx())
                        )
                    }

                    // Glowing Judgement Line
                    drawLine(Color(0x44CCFF00), Offset(0f, hitY), Offset(size.width, hitY), 9.dp.toPx())
                    drawLine(Color(0xFFCCFF00), Offset(0f, hitY), Offset(size.width, hitY), 2.8.dp.toPx())

                    // Expanding Hit Shockwaves
                    hitRings.forEach { ring ->
                        val cx = (ring.lane + 0.5f) * laneW
                        val radius = (18.dp.toPx() + (1f - ring.life) * 32.dp.toPx())
                        drawCircle(
                            color = ring.color.copy(alpha = ring.life.coerceIn(0f, 1f)),
                            radius = radius,
                            center = Offset(cx, hitY),
                            style = Stroke(3.dp.toPx())
                        )
                    }

                    // Falling Notes & Hold Trails
                    notes.forEach { n ->
                        if (!n.judged) {
                            val dtStart = n.targetMs - simMs
                            val dtEnd = (n.targetMs + n.holdDurationMs) - simMs
                            if (dtEnd >= -260L && dtStart <= lookAheadMs.toLong()) {
                                val headY = if (n.holding) {
                                    hitY
                                } else {
                                    (hitY - (dtStart / lookAheadMs) * (hitY - noteH)).coerceAtMost(size.height + noteH)
                                }
                                val x = n.lane * laneW + laneW * 0.09f
                                val noteColor = laneColors[n.lane % 4]

                                if (n.holdDurationMs > 0L) {
                                    val tailY = (hitY - (dtEnd / lookAheadMs) * (hitY - noteH)).coerceAtLeast(0f)
                                    val tailTop = minOf(tailY, headY)
                                    val tailH = abs(headY - tailTop).coerceAtLeast(4f)
                                    drawRoundRect(
                                        color = noteColor.copy(alpha = if (n.holding) 0.90f else 0.48f),
                                        topLeft = Offset(n.lane * laneW + laneW * 0.26f, tailTop),
                                        size = Size(laneW * 0.48f, tailH),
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
                                    color = Color.White.copy(alpha = 0.45f),
                                    topLeft = Offset(x + 4.dp.toPx(), headY - noteH / 2f + 2.dp.toPx()),
                                    size = Size((laneW * 0.82f - 8.dp.toPx()).coerceAtLeast(4f), 4.dp.toPx()),
                                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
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

                    // Hit Sparks
                    sparks.forEach { sp ->
                        val sz = (6.dp.toPx() * sp.life).coerceAtLeast(2f)
                        drawRoundRect(
                            color = sp.color.copy(alpha = sp.life.coerceIn(0f, 1f)),
                            topLeft = Offset(sp.x * size.width - sz / 2f, sp.y * size.height - sz / 2f),
                            size = Size(sz, sz),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    }
                }
            }
            Text(
                text = "TAP DIRECTLY ON THE 4 LANES · MULTI-TOUCH CHORDS & HOLDS SUPPORTED",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                color = tokens.palette.inkMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// 2. GUESS THE TRACK PRO (100% Spoiler-Free Mystery Vinyl + 50/50 Lifeline + Replay)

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
    val scope = rememberCoroutineScope()

    var totalRounds by remember { mutableIntStateOf(5) }
    var snippetSec by remember { mutableIntStateOf(5) }
    var round by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var bestStreak by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var timeLeft by remember { mutableIntStateOf(snippetSec) }
    var currentTarget by remember { mutableStateOf<TrackEntity?>(null) }
    var options by remember { mutableStateOf<List<TrackEntity>>(emptyList()) }
    var eliminatedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var fiftyFiftyUsed by remember { mutableStateOf(false) }
    var revealedOptionId by remember { mutableStateOf<String?>(null) }
    var finished by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Pick clip length & tap Play Mystery Vinyl!") }

    val waveAnim = rememberInfiniteTransition(label = "guess_wave")
    val wavePhase by waveAnim.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
        label = "guess_phase"
    )
    val vinylSpin by waveAnim.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "mystery_vinyl_spin"
    )

    var usedTrackIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var replayCountThisRound by remember { mutableIntStateOf(0) }

    fun nextRound() {
        val unseen = tracks.filter { it.id !in usedTrackIds }
        val pool = unseen.ifEmpty {
            usedTrackIds = emptySet()
            tracks
        }
        val target = pool.randomOrNull() ?: return
        usedTrackIds = usedTrackIds + target.id
        replayCountThisRound = 0
        val others = tracks.filter { it.id != target.id }.shuffled().take(3)
        currentTarget = target
        options = (others + target).shuffled()
        eliminatedIds = emptySet()
        revealedOptionId = null
        timeLeft = snippetSec
        statusText = "Spinning mystery clip | guess within ${snippetSec}s!"
        onPlaySnippet(target)
    }

    fun startFreshMatch() {
        round = 1
        score = 0
        streak = 0
        bestStreak = 0
        correctCount = 0
        fiftyFiftyUsed = false
        usedTrackIds = emptySet()
        replayCountThisRound = 0
        finished = false
        nextRound()
    }

    LaunchedEffect(currentTarget?.id, round, timeLeft) {
        if (currentTarget != null && revealedOptionId == null && timeLeft > 0) {
            delay(1000L)
            timeLeft = (timeLeft - 1).coerceAtLeast(0)
            if (timeLeft == 0) {
                onPauseAudio()
                statusText = "Clip finished | lock in your guess or tap Replay!"
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (currentTarget == null && !finished) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(3, 5, 10).forEach { sec ->
                    NeoBrutalOptionPill(
                        label = "${sec}S CLIP",
                        selected = snippetSec == sec,
                        selectedColor = Color(0xFFCCFF00),
                        onClick = { snippetSec = sec },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(5, 8, 10).forEach { rCount ->
                    NeoBrutalOptionPill(
                        label = "$rCount ROUNDS",
                        selected = totalRounds == rCount,
                        selectedColor = Color(0xFF7CD4FF),
                        onClick = { totalRounds = rCount },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                GameStatPill("R $round/$totalRounds", Color(0xFF7CD4FF))
                GameStatPill("PTS $score", Color(0xFFFFD84D))
                if (currentTarget != null) GameStatPill("${timeLeft}S", Color(0xFFFF9DE2))
                if (streak > 1) GameStatPill("${streak}x", Color(0xFFCCFF00))
            }
            if (currentTarget != null && revealedOptionId == null) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    if (!fiftyFiftyUsed && options.size >= 4) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFFFD84D))
                                .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                .clickable {
                                    val targetId = currentTarget?.id ?: return@clickable
                                    val toElim = options.filter { it.id != targetId }.shuffled().take(2).map { it.id }.toSet()
                                    eliminatedIds = toElim
                                    fiftyFiftyUsed = true
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("50/50", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp), color = Color(0xFF111111))
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (replayCountThisRound < 2) Color(0xFFCCFF00) else tokens.palette.surface2)
                            .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                            .clickable(enabled = replayCountThisRound < 2) {
                                currentTarget?.let { t ->
                                    replayCountThisRound++
                                    onPlaySnippet(t)
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(Icons.Rounded.Replay, contentDescription = "Replay", tint = Color(0xFF111111), modifier = Modifier.size(13.dp))
                            Text(
                                "REPLAY (${(2 - replayCountThisRound).coerceAtLeast(0)})",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                                color = Color(0xFF111111)
                            )
                        }
                    }
                }
            }
        }

        // Spoiler-Free Mystery Vinyl + 28-Bar Reactive Waveform Deck
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF14151D))
                .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val isSpinning = currentTarget != null && timeLeft > 0 && revealedOptionId == null
            Canvas(modifier = Modifier.size(64.dp)) {
                val r = size.minDimension * 0.48f
                rotate(if (isSpinning) vinylSpin else 0f) {
                    drawCircle(Color(0xFF0A0B10), r, center)
                    drawCircle(Color(0x33FFFFFF), r * 0.80f, center, style = Stroke(1.4.dp.toPx()))
                    drawCircle(Color(0x33FFFFFF), r * 0.62f, center, style = Stroke(1.4.dp.toPx()))
                    drawCircle(Color(0xFFFF4D9E), r * 0.36f, center)
                    drawCircle(Color(0xFFCCFF00), r * 0.14f, Offset(center.x + r * 0.2f, center.y))
                    drawCircle(Color(0xFF111111), r * 0.12f, center)
                }
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(58.dp)
            ) {
                val bars = 26
                val gap = 3.dp.toPx()
                val bw = ((size.width - gap * (bars - 1)) / bars).coerceAtLeast(2.5f)
                for (i in 0 until bars) {
                    val amp = if (isSpinning) (0.22f + 0.74f * abs(sin(wavePhase + i * 0.52f))).coerceIn(0.18f, 1f) else 0.14f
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
                        cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
                    )
                }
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
        } else if (finished) {
            val accPct = ((correctCount.toFloat() / totalRounds.coerceAtLeast(1)) * 100).roundToInt()
            OrngCard(containerColor = Color(0xFFCCFF00)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("QUIZ COMPLETE!", style = MaterialTheme.typography.headlineSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                    Text(
                        text = "SCORE $score · $correctCount/$totalRounds ($accPct%) · BEST STREAK ${bestStreak}x",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = Color(0xFF111111)
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BrutalMechanicalButton(
                            onClick = ::startFreshMatch,
                            containerColor = Color(0xFF111111),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 12.dp)
                        ) {
                            Text("PLAY AGAIN", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFFCCFF00))
                        }
                        BrutalMechanicalButton(
                            onClick = onExit,
                            containerColor = Color.White,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 12.dp)
                        ) {
                            Text("ARCADE", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                        }
                    }
                }
            }
        } else if (currentTarget == null) {
            BrutalMechanicalButton(
                onClick = ::startFreshMatch,
                containerColor = Color(0xFFCCFF00),
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 15.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(20.dp))
                    Text("PLAY MYSTERY VINYL", style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, softWrap = false)
                }
            }
        } else {
            options.forEach { opt ->
                val isEliminated = opt.id in eliminatedIds
                val isTarget = opt.id == currentTarget?.id
                val isPicked = opt.id == revealedOptionId
                val bgColor = when {
                    revealedOptionId != null && isTarget -> Color(0xFFCCFF00)
                    revealedOptionId != null && isPicked && !isTarget -> Color(0xFFFF6B6B)
                    isEliminated -> tokens.palette.surface2.copy(alpha = 0.35f)
                    else -> tokens.palette.surface
                }
                BrutalMechanicalButton(
                    onClick = {
                        if (isEliminated || revealedOptionId != null) return@BrutalMechanicalButton
                        onPauseAudio()
                        revealedOptionId = opt.id
                        if (isTarget) {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            correctCount++
                            streak++
                            if (streak > bestStreak) bestStreak = streak
                            val pts = 120 + timeLeft * 18 + streak * 25
                            score += pts
                            statusText = "NAILED IT! +$pts PTS | ${opt.title}"
                        } else {
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            streak = 0
                            statusText = "IT WAS: ${currentTarget?.title}"
                        }
                        scope.launch {
                            delay(950L)
                            if (round >= totalRounds) {
                                val acc = correctCount.toFloat() / totalRounds.coerceAtLeast(1)
                                val grade = when {
                                    acc >= 0.9f -> "S"
                                    acc >= 0.7f -> "A"
                                    acc >= 0.5f -> "B"
                                    else -> "C"
                                }
                                finished = true
                                currentTarget = null
                                onFinish(score, acc, grade, 0)
                            } else {
                                round++
                                nextRound()
                            }
                        }
                    },
                    containerColor = bgColor,
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterStart,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = if (isEliminated) " -  ELIMINATED  - " else "${opt.title} | ${opt.artist}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                        color = if (revealedOptionId != null && (isTarget || isPicked)) Color(0xFF111111)
                        else if (isEliminated) tokens.palette.inkMuted
                        else tokens.palette.ink,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// 3. LYRIC FILL-IN-THE-BLANK PRO (Timed Speed Bonus + 50/50 + Studio Demo Pack Fallback)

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

private val demoLyricPack: List<LyricBlankQuestion> = listOf(
    LyricBlankQuestion(
        track = null, songTitle = "Midnight Drive", artist = "BOUNZE! Studio Pack",
        prevLine = "City lights blur past the windshield glass",
        blankedLine = "Turn up the ________ till the morning comes",
        nextLine = "We never slow down on this neon road",
        answer = "stereo", choices = listOf("stereo", "shadow", "horizon", "velvet").shuffled()
    ),
    LyricBlankQuestion(
        track = null, songTitle = "Electric Heartbeat", artist = "BOUNZE! Studio Pack",
        prevLine = "Every bassline shaking under our feet",
        blankedLine = "Dancing in the ________ under silver rain",
        nextLine = "Hold onto the rhythm till it fades away",
        answer = "spotlight", choices = listOf("spotlight", "gravity", "memory", "midnight").shuffled()
    ),
    LyricBlankQuestion(
        track = null, songTitle = "Cassette Dreams", artist = "BOUNZE! Studio Pack",
        prevLine = "Rewind the tape back to ninety-nine",
        blankedLine = "Every single ________ brings you back to me",
        nextLine = "Analog static in a quiet room",
        answer = "melody", choices = listOf("melody", "whisper", "echoes", "frequency").shuffled()
    ),
    LyricBlankQuestion(
        track = null, songTitle = "Neon Horizon", artist = "BOUNZE! Studio Pack",
        prevLine = "Skyline glowing purple at 2 AM",
        blankedLine = "Chasing every ________ across the rooftops",
        nextLine = "Nothing else matters when the chorus drops",
        answer = "starlight", choices = listOf("starlight", "diamond", "highway", "mirage").shuffled()
    ),
    LyricBlankQuestion(
        track = null, songTitle = "Vinyl Static", artist = "BOUNZE! Studio Pack",
        prevLine = "Needle drops softly on side B",
        blankedLine = "Lost inside the ________ of your favorite song",
        nextLine = "Spinning round and round until the sunrise",
        answer = "harmony", choices = listOf("harmony", "silence", "voltage", "phantom").shuffled()
    )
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
    var useDemoPack by remember { mutableStateOf(false) }

    val libraryQuestions = remember(lyrics.size, tracks.size, sessionSeed) {
        runCatching {
            if (lyrics.isEmpty()) return@runCatching emptyList()
            val rng = java.util.Random(System.nanoTime() xor (sessionSeed.toLong() * 31_337L))
            val trackById = tracks.associateBy { it.id }
            val splitWs = Regex("\\s+")
            val fallbackBank = listOf(
                "midnight", "melody", "rhythm", "velvet", "forever",
                "shadow", "electric", "memory", "horizon", "gravity",
                "whisper", "starlight", "heartbeat", "dreaming", "silence"
            )

            // Sample up to 16 lyric files once -> O(1) instant startup (< 3ms instead of parsing the full library twice!)
            val sampledLyrics = lyrics.asSequence()
                .filter { it.lrcText.length >= 24 }
                .toMutableList()
                .apply { shuffle(rng) }
                .take(16)

            val wordPool = LinkedHashSet<String>(128)
            val candidateRows = ArrayList<Triple<LyricsEntity, com.example.orng.lyrics.ParsedLyrics, Int>>(64)
            for (le in sampledLyrics) {
                val parsed = LrcParser.parse(le.lrcText)
                if (parsed.lines.isEmpty()) continue
                val lineIndices = parsed.lines.indices.toMutableList().apply { shuffle(rng) }.take(8)
                for (idx in lineIndices) {
                    val txt = parsed.lines[idx].text
                    if (txt.length < 10) continue
                    val words = txt.split(splitWs)
                        .map { it.trim(',', '.', '!', '?', '"', '\'', '(', ')', ';', ':') }
                        .filter { it.length in 4..12 && it.all(Char::isLetter) }
                    if (words.isNotEmpty()) {
                        for (w in words) {
                            if (wordPool.size < 160) wordPool.add(w)
                        }
                        candidateRows.add(Triple(le, parsed, idx))
                    }
                }
            }
            if (candidateRows.isEmpty()) return@runCatching emptyList()
            candidateRows.shuffle(rng)

            val distinctPool = (wordPool + fallbackBank)
                .distinctBy { it.lowercase(Locale.US) }
            val out = ArrayList<LyricBlankQuestion>(8)
            val usedAnswers = HashSet<String>(12)

            for ((le, parsed, idx) in candidateRows) {
                if (out.size >= 8) break
                val line = parsed.lines[idx]
                val cleanWords = line.text.split(splitWs)
                    .map { it.trim(',', '.', '!', '?', '"', '\'', '(', ')', ';', ':') }
                    .filter { it.length in 4..12 && it.all(Char::isLetter) }
                val answer = cleanWords.maxByOrNull { it.length }?.takeIf { it.isNotBlank() } ?: continue
                val ansLow = answer.lowercase(Locale.US)
                if (!usedAnswers.add(ansLow)) continue

                val blanked = Regex("\\b${Regex.escape(answer)}\\b", RegexOption.IGNORE_CASE)
                    .replaceFirst(line.text, "________")
                val distractors = ArrayList<String>(3)
                var attempts = 0
                while (distractors.size < 3 && attempts < 40 && distinctPool.isNotEmpty()) {
                    attempts++
                    val pick = distinctPool[rng.nextInt(distinctPool.size)]
                    if (!pick.equals(answer, ignoreCase = true) && distractors.none { it.equals(pick, ignoreCase = true) }) {
                        distractors.add(pick)
                    }
                }
                if (distractors.size < 3) continue
                val trk = trackById[le.trackId]
                val choices = (distractors + answer).toMutableList().apply { shuffle(rng) }
                out.add(
                    LyricBlankQuestion(
                        track = trk,
                        songTitle = trk?.title?.ifBlank { "Track" } ?: "Track",
                        artist = trk?.artist?.ifBlank { "Artist" } ?: "Artist",
                        prevLine = parsed.lines.getOrNull(idx - 1)?.text.orEmpty(),
                        blankedLine = blanked,
                        nextLine = parsed.lines.getOrNull(idx + 1)?.text.orEmpty(),
                        answer = answer,
                        choices = choices
                    )
                )
            }
            out
        }.getOrDefault(emptyList())
    }

    val questions = remember(libraryQuestions, useDemoPack, sessionSeed) {
        if (libraryQuestions.isNotEmpty() && !useDemoPack) libraryQuestions
        else if (useDemoPack) demoLyricPack.shuffled()
        else emptyList()
    }

    var qIdx by remember(sessionSeed, useDemoPack) { mutableIntStateOf(0) }
    var score by remember(sessionSeed, useDemoPack) { mutableIntStateOf(0) }
    var correct by remember(sessionSeed, useDemoPack) { mutableIntStateOf(0) }
    var streak by remember(sessionSeed, useDemoPack) { mutableIntStateOf(0) }
    var bestStreak by remember(sessionSeed, useDemoPack) { mutableIntStateOf(0) }
    var typed by remember(sessionSeed, useDemoPack) { mutableStateOf("") }
    var hintRevealed by remember(sessionSeed, qIdx) { mutableStateOf(false) }
    var eliminatedChoices by remember(sessionSeed, qIdx) { mutableStateOf<Set<String>>(emptySet()) }
    var feedbackBanner by remember(sessionSeed, qIdx) { mutableStateOf<Pair<Boolean, String>?>(null) }
    var speedBonusFrac by remember(sessionSeed, qIdx) { mutableFloatStateOf(1f) }

    LaunchedEffect(qIdx, feedbackBanner, questions.size) {
        if (qIdx < questions.size && feedbackBanner == null) {
            speedBonusFrac = 1f
            while (speedBonusFrac > 0f && feedbackBanner == null) {
                delay(100L)
                speedBonusFrac = (speedBonusFrac - 0.0085f).coerceAtLeast(0f)
            }
        }
    }

    fun submitAnswer(guess: String, isTypedBonus: Boolean) {
        val current = questions.getOrNull(qIdx) ?: return
        if (feedbackBanner != null) return
        val ok = guess.trim().equals(current.answer, ignoreCase = true)
        if (ok) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            correct++
            streak++
            if (streak > bestStreak) bestStreak = streak
            val basePts = if (isTypedBonus) 170 else 110
            val speedPts = (speedBonusFrac * 60f).roundToInt()
            val hintPenalty = if (hintRevealed) 25 else 0
            val pts = (basePts + speedPts + streak * 20 - hintPenalty).coerceAtLeast(60)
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
            OrngCard(containerColor = tokens.palette.surface) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "NO SYNCED LIBRARY LYRICS LOADED YET",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                        color = tokens.palette.ink
                    )
                    Text(
                        "Open lyrics on any song to quiz yourself on your own library, or jump right in with our Studio Demo Pack!",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.palette.inkMuted
                    )
                    BrutalMechanicalButton(
                        onClick = { useDemoPack = true },
                        containerColor = Color(0xFFCCFF00),
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Text("PLAY STUDIO DEMO PACK", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                    }
                }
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
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    GameStatPill("Q ${qIdx + 1}/${questions.size}", Color(0xFFFFD84D))
                    GameStatPill("PTS $score", Color(0xFFCCFF00))
                    if (streak > 0) GameStatPill("${streak}x", Color(0xFFFF9DE2))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    if (eliminatedChoices.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFFFD84D))
                                .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                .clickable {
                                    eliminatedChoices = q.choices
                                        .filter { !it.equals(q.answer, ignoreCase = true) }
                                        .shuffled()
                                        .take(2)
                                        .toSet()
                                }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Text("50/50", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp), color = Color(0xFF111111))
                        }
                    }
                    BrutalMechanicalButton(
                        onClick = { hintRevealed = true },
                        containerColor = Color(0xFF7CD4FF),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(Icons.Rounded.Lightbulb, contentDescription = "Hint", tint = Color(0xFF111111), modifier = Modifier.size(13.dp))
                            Text("HINT", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp), color = Color(0xFF111111))
                        }
                    }
                }
            }

            // Live Speed Bonus Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF14151E))
                    .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(6.dp))
                    .padding(1.5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(speedBonusFrac.coerceIn(0.02f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (speedBonusFrac > 0.4f) Color(0xFFCCFF00) else Color(0xFFFF9DE2))
                )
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
                        Text(q.prevLine, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.48f), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                        Text(q.nextLine, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.48f), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                    placeholder = { Text("Type missing word (+60 bonus)...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                BrutalMechanicalButton(
                    onClick = { if (typed.trim().isNotEmpty()) submitAnswer(typed, isTypedBonus = true) },
                    containerColor = if (typed.trim().isNotEmpty()) Color(0xFFCCFF00) else tokens.palette.surface2,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    Text("GO", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, softWrap = false)
                }
            }

            q.choices.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { ch ->
                        val isElim = ch in eliminatedChoices
                        BrutalMechanicalButton(
                            onClick = { if (!isElim) submitAnswer(ch, isTypedBonus = false) },
                            containerColor = if (isElim) tokens.palette.surface2.copy(alpha = 0.35f) else tokens.palette.surface,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 12.dp, horizontal = 8.dp)
                        ) {
                            Text(
                                text = if (isElim) " - " else ch.uppercase(Locale.US),
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = if (isElim) tokens.palette.inkMuted else tokens.palette.ink,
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

// 4. BEAT CATCHER PRO (Zero Controllers · Magnet + Shield + Star + 45s Rush / Endless)

@Composable
fun BeatCatcherGame(
    bpm: Int,
    onFinish: (score: Int, accuracy: Float, grade: String, coins: Int) -> Unit,
    onExit: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current

    data class FallingDrop(
        val id: Int,
        var xFrac: Float,
        var yFrac: Float,
        val kind: String // "BEAT", "STAR", "SHIELD", "MAGNET", "GLITCH"
    )
    data class CatchSpark(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, val color: Color)

    val drops = remember { mutableListOf<FallingDrop>() }
    val sparks = remember { mutableListOf<CatchSpark>() }
    var playerX by remember { mutableFloatStateOf(0.5f) }
    var prevPlayerX by remember { mutableFloatStateOf(0.5f) }
    var podTilt by remember { mutableFloatStateOf(0f) }

    var score by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var bestCombo by remember { mutableIntStateOf(0) }
    var lives by remember { mutableIntStateOf(3) }
    var endlessMode by remember { mutableStateOf(false) }
    var timeLeftSec by remember { mutableIntStateOf(45) }
    var shieldActive by remember { mutableStateOf(false) }
    var magnetSecLeft by remember { mutableFloatStateOf(0f) }
    var bannerText by remember { mutableStateOf<String?>(null) }
    var ended by remember { mutableStateOf(false) }
    var catchFlash by remember { mutableFloatStateOf(0f) }
    var frameTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(bannerText) {
        if (bannerText != null) {
            delay(900L)
            bannerText = null
        }
    }

    fun restartCatcher() {
        drops.clear()
        sparks.clear()
        playerX = 0.5f
        prevPlayerX = 0.5f
        podTilt = 0f
        score = 0
        combo = 0
        bestCombo = 0
        lives = 3
        timeLeftSec = 45
        shieldActive = false
        magnetSecLeft = 0f
        bannerText = null
        catchFlash = 0f
        ended = false
        frameTick++
    }

    LaunchedEffect(ended, bpm, endlessMode) {
        var nextId = 1
        var elapsedSec = 0f
        var spawnAccum = 0f
        val baseSpawnSec = (60f / bpm.coerceIn(72, 160)).coerceIn(0.34f, 0.72f)
        var lastNanos = 0L

        while (!ended) {
            withFrameNanos { now ->
                val dt = if (lastNanos == 0L) 0.016f else ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = now
                elapsedSec += dt
                spawnAccum += dt

                if (!endlessMode) {
                    timeLeftSec = (45 - elapsedSec.toInt()).coerceAtLeast(0)
                }

                // Smooth velocity-based catcher pod tilt
                val velX = (playerX - prevPlayerX) / dt
                prevPlayerX = playerX
                podTilt = podTilt * 0.82f + (velX * 5.5f).coerceIn(-12f, 12f) * 0.18f

                if (catchFlash > 0f) catchFlash = (catchFlash - dt * 3.5f).coerceAtLeast(0f)
                if (magnetSecLeft > 0f) magnetSecLeft = (magnetSecLeft - dt).coerceAtLeast(0f)

                val sIt = sparks.listIterator()
                while (sIt.hasNext()) {
                    val sp = sIt.next()
                    sp.x += sp.vx * dt
                    sp.y += sp.vy * dt
                    sp.vy += 1.4f * dt
                    sp.life -= dt * 2.5f
                    if (sp.life <= 0f) sIt.remove()
                }

                val speedRamp = (1f + elapsedSec * 0.009f).coerceAtMost(1.55f)
                val spawnIntervalSec = (baseSpawnSec / speedRamp).coerceAtLeast(0.24f)

                if (spawnAccum >= spawnIntervalSec) {
                    spawnAccum -= spawnIntervalSec
                    val roll = Random.nextInt(100)
                    val kind = when {
                        roll < 56 -> "BEAT"
                        roll < 74 -> "GLITCH"
                        roll < 86 -> "STAR"
                        roll < 93 -> "SHIELD"
                        else -> "MAGNET"
                    }
                    drops.add(
                        FallingDrop(
                            id = nextId++,
                            xFrac = Random.nextFloat() * 0.78f + 0.11f,
                            yFrac = -0.05f,
                            kind = kind
                        )
                    )
                }

                val it = drops.listIterator()
                while (it.hasNext()) {
                    val d = it.next()
                    d.yFrac += dt * 0.56f * speedRamp

                    // Magnet pulls non-glitch orbs smoothly toward catcher pod
                    if (magnetSecLeft > 0f && d.kind != "GLITCH" && d.yFrac > 0.30f) {
                        d.xFrac += (playerX - d.xFrac) * dt * 4.5f
                    }

                    if (d.yFrac in 0.77f..0.94f && abs(d.xFrac - playerX) < 0.185f) {
                        when (d.kind) {
                            "GLITCH" -> {
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                combo = 0
                                if (shieldActive) {
                                    shieldActive = false
                                    bannerText = "SHIELD BLOCKED!"
                                } else {
                                    lives--
                                }
                            }
                            "MAGNET" -> {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                magnetSecLeft = 6.5f
                                combo++
                                score += 80 + combo * 6
                                bannerText = "MAGNET ACTIVE!"
                                catchFlash = 1f
                                repeat(7) {
                                    sparks.add(CatchSpark(d.xFrac, 0.86f, (Random.nextFloat() - 0.5f) * 0.75f, -Random.nextFloat() * 0.6f, 1f, Color(0xFFC7B8FF)))
                                }
                            }
                            "SHIELD" -> {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                shieldActive = true
                                combo++
                                score += 75 + combo * 5
                                bannerText = "SHIELD ON!"
                                catchFlash = 1f
                                repeat(6) {
                                    sparks.add(CatchSpark(d.xFrac, 0.86f, (Random.nextFloat() - 0.5f) * 0.75f, -Random.nextFloat() * 0.6f, 1f, Color(0xFF00E5FF)))
                                }
                            }
                            "STAR" -> {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                combo++
                                score += 120 + combo * 10
                                bannerText = "STAR +120!"
                                catchFlash = 1f
                                repeat(8) {
                                    sparks.add(CatchSpark(d.xFrac, 0.86f, (Random.nextFloat() - 0.5f) * 0.85f, -Random.nextFloat() * 0.7f, 1f, Color(0xFFFFD84D)))
                                }
                            }
                            else -> {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                combo++
                                score += 50 + combo * 6
                                catchFlash = 1f
                                repeat(5) {
                                    sparks.add(CatchSpark(d.xFrac, 0.86f, (Random.nextFloat() - 0.5f) * 0.7f, -Random.nextFloat() * 0.55f, 1f, Color(0xFFCCFF00)))
                                }
                            }
                        }
                        if (combo > bestCombo) bestCombo = combo
                        it.remove()
                    } else if (d.yFrac > 1.05f) {
                        it.remove()
                    }
                }

                if (lives <= 0 || (!endlessMode && elapsedSec >= 45f)) {
                    ended = true
                    val grade = when {
                        score >= 1600 -> "S"
                        score >= 950 -> "A"
                        score >= 450 -> "B"
                        else -> "C"
                    }
                    onFinish(score, (lives / 3f).coerceIn(0.35f, 1f), grade, 0)
                }
                frameTick++
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                GameStatPill("PTS $score", Color(0xFFCCFF00))
                GameStatPill("HP $lives", Color(0xFFFF4D9E), Color.White)
                if (!endlessMode) GameStatPill("${timeLeftSec}S", Color(0xFF7CD4FF))
                if (combo > 1) GameStatPill("${combo}x", Color(0xFFFFD84D))
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (endlessMode) Color(0xFFC7B8FF) else Color(0xFF8CFF9B))
                    .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                    .clickable {
                        endlessMode = !endlessMode
                        restartCatcher()
                    }
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (endlessMode) "ENDLESS" else "45S RUSH",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                    color = Color(0xFF111111)
                )
            }
        }

        if (ended) {
            OrngCard(containerColor = Color(0xFF8CFF9B)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("RUN COMPLETE!", style = MaterialTheme.typography.headlineSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, softWrap = false)
                    Text("SCORE $score · BEST COMBO ${bestCombo}x", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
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
                        .height(415.dp)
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
                        val c = when (d.kind) {
                            "GLITCH" -> Color(0xFFFF4D4D)
                            "SHIELD" -> Color(0xFF00E5FF)
                            "MAGNET" -> Color(0xFFC7B8FF)
                            "STAR" -> Color(0xFFFFD84D)
                            else -> Color(0xFFCCFF00)
                        }
                        drawCircle(Color(0xFF000000), radius = dropR, center = Offset(cx + shadowOff, cy + shadowOff))
                        drawCircle(c, radius = dropR, center = Offset(cx, cy))
                        drawCircle(Color(0xFF111111), radius = dropR, center = Offset(cx, cy), style = Stroke(strokeW))
                        drawCircle(Color.White.copy(alpha = 0.72f), radius = dropR * 0.28f, center = Offset(cx - dropR * 0.28f, cy - dropR * 0.28f))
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
                    val podW = 98.dp.toPx()
                    val podH = 30.dp.toPx()
                    val podCorner = 13.dp.toPx()

                    if (magnetSecLeft > 0f) {
                        drawCircle(Color(0x33C7B8FF), radius = 64.dp.toPx(), center = Offset(px, py))
                    }
                    if (catchFlash > 0f) {
                        drawCircle(Color(0xFFFF9DE2).copy(alpha = catchFlash * 0.45f), radius = 52.dp.toPx(), center = Offset(px, py))
                    }
                    rotate(podTilt, pivot = Offset(px, py)) {
                        drawRoundRect(Color(0xFF000000), Offset(px - podW / 2f + shadowOff, py - podH / 2f + shadowOff), Size(podW, podH), CornerRadius(podCorner, podCorner))
                        drawRoundRect(
                            color = when {
                                shieldActive -> Color(0xFF00E5FF)
                                magnetSecLeft > 0f -> Color(0xFFC7B8FF)
                                else -> Color(0xFFFFD84D)
                            },
                            topLeft = Offset(px - podW / 2f, py - podH / 2f),
                            size = Size(podW, podH),
                            cornerRadius = CornerRadius(podCorner, podCorner)
                        )
                        drawRoundRect(Color(0xFF111111), Offset(px - podW / 2f, py - podH / 2f), Size(podW, podH), CornerRadius(podCorner, podCorner), style = Stroke(2.8.dp.toPx()))
                    }
                }

                CoreGameCalloutPop(
                    text = bannerText,
                    accentColor = Color(0xFFCCFF00),
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp)
                )
            }
            Text(
                text = "DRAG OR TAP TO CATCH BEATS, STARS & MAGNETS · DODGE RED GLITCHES",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                color = tokens.palette.inkMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// 5. COVER MATCH PRO (3D Flip Animation + 1.2s Peek + Streak Multiplier + Timer)

@Composable
fun AlbumMemoryMatchGame(
    tracks: List<TrackEntity>,
    onFinish: (score: Int, accuracy: Float, grade: String, coins: Int) -> Unit,
    onExit: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val density = LocalDensity.current.density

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

        val paletteHexes = listOf("#D7C5F9", "#C4E2C1", "#FAD4E1", "#B9D8F4", "#FAD1B5", "#F5E4B8", "#CCFF00", "#FF9DE2", "#7CD4FF", "#FFD84D", "#A8F5D4", "#C7B8FF")
        val base = List(pairCount) { idx ->
            val t = if (idx < pool.size) pool[idx] else null
            val key = if (t != null) (t.artUri?.takeIf { it.isNotBlank() } ?: t.id) else "synth_pair_$idx"
            val hex = t?.artSeedColorHex ?: paletteHexes[idx % paletteHexes.size]
            Triple(key, hex, t)
        }
        return (base + base).shuffled().mapIndexed { uid, (key, hex, trk) ->
            CoverCard(uid = uid, matchKey = key, colorHex = hex, sampleTrack = trk)
        }
    }

    var resetNonce by remember { mutableIntStateOf(0) }
    var cards by remember(gridPreset, tracks.size, resetNonce) { mutableStateOf(buildDeck()) }
    var isPeeking by remember(gridPreset, resetNonce) { mutableStateOf(true) }
    var firstIdx by remember { mutableStateOf<Int?>(null) }
    var secondIdx by remember { mutableStateOf<Int?>(null) }
    var moves by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var solved by remember { mutableStateOf(false) }

    // Initial 1.2s memorize peek on every new board
    LaunchedEffect(gridPreset, resetNonce) {
        isPeeking = true
        elapsedSec = 0
        delay(1200L)
        isPeeking = false
    }

    // Live timer while playing
    LaunchedEffect(isPeeking, solved, resetNonce) {
        if (!isPeeking && !solved) {
            while (!solved) {
                delay(1000L)
                elapsedSec++
            }
        }
    }

    LaunchedEffect(secondIdx) {
        val a = firstIdx
        val b = secondIdx
        if (a != null && b != null) {
            delay(540L)
            val list = cards.toMutableList()
            if (list[a].matchKey == list[b].matchKey) {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                streak++
                list[a] = list[a].copy(matched = true)
                list[b] = list[b].copy(matched = true)
            } else {
                streak = 0
                list[a] = list[a].copy(revealed = false)
                list[b] = list[b].copy(revealed = false)
            }
            cards = list
            firstIdx = null
            secondIdx = null
            if (list.all { it.matched } && !solved) {
                solved = true
                val score = (pairCount * 180 - moves * 10 - elapsedSec * 2 + streak * 30).coerceAtLeast(120)
                val grade = when {
                    moves <= pairCount + 3 -> "S"
                    moves <= pairCount * 2 -> "A"
                    else -> "B"
                }
                onFinish(score, (pairCount.toFloat() / moves.coerceAtLeast(pairCount)).coerceIn(0.35f, 1f), grade, 0)
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("3x4", "4x4", "5x6").forEach { sizeKey ->
                    NeoBrutalOptionPill(
                        label = sizeKey,
                        selected = gridPreset == sizeKey,
                        selectedColor = Color(0xFFFFD84D),
                        onClick = {
                            gridPreset = sizeKey
                            firstIdx = null
                            secondIdx = null
                            moves = 0
                            streak = 0
                            solved = false
                            resetNonce++
                        }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                if (isPeeking) {
                    GameStatPill("MEMORIZE!", Color(0xFFFF9DE2))
                } else {
                    GameStatPill("M $moves", Color(0xFFCCFF00))
                    GameStatPill("${elapsedSec}S", Color(0xFF7CD4FF))
                }
                if (streak > 1) GameStatPill("${streak}x", Color(0xFFFFD84D))
            }
        }

        if (solved) {
            OrngCard(containerColor = Color(0xFFCCFF00)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "CLEARED IN $moves MOVES · ${elapsedSec}S!",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                        color = Color(0xFF111111),
                        maxLines = 1,
                        softWrap = false
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BrutalMechanicalButton(
                            onClick = {
                                firstIdx = null
                                secondIdx = null
                                moves = 0
                                streak = 0
                                solved = false
                                resetNonce++
                            },
                            containerColor = Color(0xFF111111),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 11.dp)
                        ) {
                            Text("PLAY AGAIN", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFFCCFF00), maxLines = 1, softWrap = false)
                        }
                        BrutalMechanicalButton(
                            onClick = onExit,
                            containerColor = Color.White,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 11.dp)
                        ) {
                            Text("ARCADE", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        val rows = cards.chunked(cols)
        rows.forEachIndexed { rIdx, rowItems ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                rowItems.forEachIndexed { cIdx, card ->
                    val globalIdx = rIdx * cols + cIdx
                    val isFaceUp = isPeeking || card.revealed || card.matched
                    val flipAngle by animateFloatAsState(
                        targetValue = if (isFaceUp) 180f else 0f,
                        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
                        label = "cover_3d_flip_$globalIdx"
                    )
                    val popScale by animateFloatAsState(
                        targetValue = if (card.matched) 0.95f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "cover_match_scale_$globalIdx"
                    )
                    val cardColor = AlbumArtPastelExtractor.hexToColor(card.colorHex, tokens.palette.accent2)
                    val showFrontContent = flipAngle >= 90f

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .graphicsLayer {
                                rotationY = flipAngle
                                cameraDistance = 12f * density
                                scaleX = popScale
                                scaleY = popScale
                            }
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (showFrontContent) cardColor else Color(0xFF181924))
                            .border(
                                width = if (card.matched) 2.8.dp else 2.dp,
                                color = if (card.matched) Color(0xFFCCFF00) else Color(0xFF111111),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .bouncyClick {
                                if (!isPeeking && !card.revealed && !card.matched && secondIdx == null) {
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
                        if (showFrontContent) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { rotationY = 180f },
                                contentAlignment = Alignment.Center
                            ) {
                                if (card.sampleTrack != null) {
                                    GenerativeAlbumCover(
                                        track = card.sampleTrack,
                                        size = 120.dp,
                                        cornerRadius = 10.dp,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF111111))
                                    )
                                }
                            }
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
