package com.example.orng.ui

import android.content.Intent
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.audio.BounzeSongDetector
import com.example.orng.data.ListeningEventEntity
import com.example.orng.data.TrackEntity
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class BounzeReplayData(
    val yearLabel: String,
    val totalMinutes: Long,
    val totalPlays: Int,
    val uniqueArtists: Int,
    val uniqueTracks: Int,
    val topTracks: List<Pair<TrackEntity, Int>>,
    val topArtists: List<Pair<String, Int>>,
    val topGenres: List<Pair<String, Int>>,
    val avgBpm: Int,
    val losslessPercent: Int,
    val peakHourLabel: String,
    val personaTitle: String,
    val personaTagline: String,
    val detectedSongsCount: Int,
    val hourlyDistribution: List<Int>
)

object BounzeReplayAnalyzer {
    fun buildReplay(
        tracks: List<TrackEntity>,
        history: List<ListeningEventEntity>
    ): BounzeReplayData {
        val cal = Calendar.getInstance()
        val currentYear = cal.get(Calendar.YEAR)
        val year = currentYear.toString()
        val trackById = tracks.associateBy { it.id }

        // Group real 10-second ListeningEventEntity chunks into actual distinct listening sessions
        // (never counting 18 chunks of one 3-minute song as 18 separate plays!)
        val yearHistory = history.filter { ev ->
            cal.timeInMillis = ev.timestamp
            cal.get(Calendar.YEAR) == currentYear
        }.ifEmpty { history }

        val sessionsByTrack = mutableMapOf<String, Int>()
        val durationMsByTrack = mutableMapOf<String, Long>()
        val sortedHistory = yearHistory.sortedBy { it.timestamp }
        var lastTrackId: String? = null
        var lastTs = 0L
        sortedHistory.forEach { ev ->
            durationMsByTrack[ev.trackId] = (durationMsByTrack[ev.trackId] ?: 0L) + ev.durationMs.coerceAtLeast(0L)
            val isNewSpin = ev.trackId != lastTrackId || (ev.timestamp - lastTs) > 90_000L
            if (isNewSpin) {
                sessionsByTrack[ev.trackId] = (sessionsByTrack[ev.trackId] ?: 0) + 1
            }
            lastTrackId = ev.trackId
            lastTs = ev.timestamp
        }

        // Exact listening time: sum real ListeningEventEntity milliseconds OR real played track durations (ZERO fake floor!)
        val eventTotalMs = sortedHistory.sumOf { it.durationMs.coerceAtLeast(0L) }
        val playCountTotalMs = tracks.filter { it.playCount > 0 }.sumOf { it.playCount.toLong() * it.durationMs.coerceAtLeast(0L) }
        val totalMs = maxOf(eventTotalMs, playCountTotalMs)
        val totalMinutes = totalMs / 60_000L

        // Merge real session spins + Room playCount ONLY for tracks that were actually played (> 0)
        val playCountsByTrack = mutableMapOf<String, Int>()
        sessionsByTrack.forEach { (id, spins) ->
            if (spins > 0) playCountsByTrack[id] = spins
        }
        tracks.forEach { t ->
            if (t.playCount > 0) {
                val cur = playCountsByTrack[t.id] ?: 0
                playCountsByTrack[t.id] = maxOf(cur, t.playCount)
            }
        }

        val totalPlays = playCountsByTrack.values.sum()

        val topTracks = playCountsByTrack.entries
            .filter { it.value > 0 }
            .mapNotNull { (id, cnt) -> trackById[id]?.let { it to cnt } }
            .sortedWith(compareByDescending<Pair<TrackEntity, Int>> { it.second }.thenByDescending { durationMsByTrack[it.first.id] ?: 0L })
            .take(5)

        val artistCounts = mutableMapOf<String, Int>()
        playCountsByTrack.forEach { (id, cnt) ->
            if (cnt <= 0) return@forEach
            val artist = trackById[id]?.artist?.takeIf { it.isNotBlank() && !it.equals("Unknown Artist", true) } ?: return@forEach
            artistCounts[artist] = (artistCounts[artist] ?: 0) + cnt
        }
        val topArtists = artistCounts.entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }
            .take(5)

        val playedTracks = playCountsByTrack.keys.mapNotNull { trackById[it] }
        val genreCounts = mutableMapOf<String, Int>()
        playedTracks.forEach { t ->
            val g = t.genre.takeIf { it.isNotBlank() && !it.equals("Lo-Fi Pastel", true) } ?: return@forEach
            genreCounts[g] = (genreCounts[g] ?: 0) + (playCountsByTrack[t.id] ?: 0)
        }
        val topGenres = genreCounts.entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }
            .take(5)

        val bpmSource = playedTracks.ifEmpty { tracks }
        val validBpms = bpmSource.mapNotNull { it.bpm.takeIf { b -> b in 55..210 && b != 92 } }
        val avgBpm = if (validBpms.isNotEmpty()) validBpms.average().roundToInt() else 0

        val formatSource = playedTracks.ifEmpty { tracks }
        val losslessCount = formatSource.count {
            it.isHiRes || it.codec.contains("FLAC", true) || it.codec.contains("WAV", true) || it.codec.contains("ALAC", true)
        }
        val losslessPct = if (formatSource.isNotEmpty()) ((losslessCount * 100f) / formatSource.size).roundToInt() else 0

        val hours = IntArray(24)
        sortedHistory.forEach { h ->
            cal.timeInMillis = h.timestamp
            hours[cal.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)]++
        }
        val hasHourlyData = hours.any { it > 0 }
        val peakHour = if (hasHourlyData) hours.indices.maxByOrNull { hours[it] } ?: -1 else -1
        val peakHourLabel = when {
            !hasHourlyData -> "No sessions logged yet"
            peakHour == 0 -> "12 AM · Midnight"
            peakHour < 12 -> "$peakHour AM · Morning"
            peakHour == 12 -> "12 PM · Midday"
            peakHour < 18 -> "${peakHour - 12} PM · Afternoon"
            else -> "${peakHour - 12} PM · Night"
        }

        val (personaTitle, personaTagline) = when {
            totalPlays == 0 -> "READY TO SPIN" to "Play your favorite songs to unlock your 100% real listening personality and stats!"
            losslessPct >= 45 -> "THE AUDIOPHILE ARCHITECT" to "You crave studio-grade depth, wide soundstages, and zero-compromise fidelity."
            avgBpm >= 126 -> "THE HIGH-VOLTAGE BOUNZER" to "Fast tempos, heavy drops, and unstoppable momentum define your real soundtrack."
            hasHourlyData && (peakHour >= 21 || peakHour <= 3) -> "THE MIDNIGHT VINYL DREAMER" to "Your real peak listening happens after dark with warm headphones and glowing lyrics."
            artistCounts.size >= 15 -> "THE SONIC EXPLORER" to "You hop effortlessly across artists, albums, and genres without ever repeating a vibe."
            else -> "THE LOYAL ANTHEM KEEPER" to "When a song hits your soul, you put it on heavy rotation and know every single syllable."
        }

        return BounzeReplayData(
            yearLabel = year,
            totalMinutes = totalMinutes,
            totalPlays = totalPlays,
            uniqueArtists = artistCounts.size,
            uniqueTracks = playCountsByTrack.count { it.value > 0 },
            topTracks = topTracks,
            topArtists = topArtists,
            topGenres = topGenres,
            avgBpm = avgBpm,
            losslessPercent = losslessPct,
            peakHourLabel = peakHourLabel,
            personaTitle = personaTitle,
            personaTagline = personaTagline,
            detectedSongsCount = BounzeSongDetector.recentDetections.size,
            hourlyDistribution = hours.toList()
        )
    }
}

/**
 * Full-Screen Spotify-Wrapped-Style Interactive "BOUNZE! Replay" Experience:
 * 8 animated Neo-Brutalist story slides with progress bars, tap/pause navigation,
 * kinetic print-zine geometry, Song Detector & Audio DNA highlights, and Shareable Poster!
 */
@Composable
fun BounzeReplayStoryOverlay(
    tracks: List<TrackEntity>,
    history: List<ListeningEventEntity>,
    onPlayTrack: (TrackEntity) -> Unit = {},
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    val context = LocalContext.current
    val view = LocalView.current
    val tokens = LocalOrngTokens.current

    val replay = remember(tracks, history) { BounzeReplayAnalyzer.buildReplay(tracks, history) }
    val totalSlides = 8
    var slideIndex by remember { mutableIntStateOf(0) }
    var isPaused by remember { mutableStateOf(false) }
    val slideProgress = remember { Animatable(0f) }

    val slidePalettes = remember {
        listOf(
            Color(0xFF0E1018) to Color(0xFFCCFF00), // 0: Intro
            Color(0xFF171029) to Color(0xFFFF9DE2), // 1: Minutes
            Color(0xFF0B1C24) to Color(0xFF7CD4FF), // 2: Top Song
            Color(0xFF211408) to Color(0xFFFFD84D), // 3: Top Artists
            Color(0xFF0B2118) to Color(0xFF5CF28B), // 4: Audio DNA
            Color(0xFF1B1126) to Color(0xFFC7B8FF), // 5: Listening Clock & Persona
            Color(0xFF240F17) to Color(0xFFFF6B6B), // 6: Detector & Discovery
            Color(0xFF0D0F16) to Color(0xFFCCFF00)  // 7: Final Shareable Poster
        )
    }
    val (bgColor, accentColor) = slidePalettes[slideIndex.coerceIn(0, slidePalettes.lastIndex)]

    LaunchedEffect(slideIndex, isPaused) {
        if (isPaused) return@LaunchedEffect
        slideProgress.snapTo(0f)
        slideProgress.animateTo(1f, animationSpec = tween(durationMillis = 6_800, easing = LinearEasing))
        if (!isPaused) {
            if (slideIndex < totalSlides - 1) {
                slideIndex++
            }
        }
    }

    val inf = rememberInfiniteTransition(label = "replay_bg")
    val geoPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(14_000, easing = LinearEasing)),
        label = "geo_phase"
    )

    // True edge-to-edge full-screen Dialog above ALL app headers, bottom docks, and mini-players!
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
    val topPad = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val botPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .pointerInput(slideIndex) {
                detectTapGestures { offset ->
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    if (offset.x < size.width * 0.32f) {
                        if (slideIndex > 0) slideIndex--
                    } else if (offset.x > size.width * 0.68f) {
                        if (slideIndex < totalSlides - 1) slideIndex++ else onDismiss()
                    } else {
                        isPaused = !isPaused
                    }
                }
            }
    ) {
        // Editorial Neo-Brutalist geometric print-zine kinetic background (crisp shapes, zero AI mush)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Subtle architectural grid lines
            val gridStep = 42.dp.toPx()
            val gridPaint = accentColor.copy(alpha = 0.08f)
            var gx = 0f
            while (gx < w) {
                drawLine(gridPaint, Offset(gx, 0f), Offset(gx, h), 1.dp.toPx())
                gx += gridStep
            }
            var gy = 0f
            while (gy < h) {
                drawLine(gridPaint, Offset(0f, gy), Offset(w, gy), 1.dp.toPx())
                gy += gridStep
            }
            // Rotating geometric starburst badge in corner
            val cx = w * 0.86f
            val cy = h * 0.16f
            rotate(geoPhase, Offset(cx, cy)) {
                val star = Path()
                val spikes = 12
                val outerR = 64.dp.toPx()
                val innerR = 42.dp.toPx()
                for (i in 0 until spikes * 2) {
                    val r = if (i % 2 == 0) outerR else innerR
                    val ang = (i * PI / spikes).toFloat()
                    val x = cx + cos(ang) * r
                    val y = cy + sin(ang) * r
                    if (i == 0) star.moveTo(x, y) else star.lineTo(x, y)
                }
                star.close()
                drawPath(star, color = accentColor.copy(alpha = 0.14f))
                drawPath(star, color = accentColor.copy(alpha = 0.35f), style = Stroke(2.dp.toPx()))
            }
            // Bottom-left concentric vinyl rings
            val vx = w * 0.12f
            val vy = h * 0.88f
            for (ring in 1..4) {
                drawCircle(
                    color = accentColor.copy(alpha = 0.12f),
                    radius = (ring * 34).dp.toPx(),
                    center = Offset(vx, vy),
                    style = Stroke(1.8.dp.toPx())
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = topPad + 12.dp, bottom = botPad + 16.dp, start = 18.dp, end = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Story progress bars
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                for (i in 0 until totalSlides) {
                    val frac = when {
                        i < slideIndex -> 1f
                        i == slideIndex -> slideProgress.value
                        else -> 0f
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.White.copy(alpha = 0.22f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(frac.coerceIn(0f, 1f))
                                .background(accentColor)
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Top bar: BOUNZE! REPLAY tag + Pause + Close
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(accentColor)
                            .border(2.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "BOUNZE! REPLAY ${replay.yearLabel}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = Color(0xFF111111)
                        )
                    }
                    Text(
                        text = "${slideIndex + 1}/$totalSlides",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .border(1.8.dp, accentColor, CircleShape)
                            .clickable { isPaused = !isPaused },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = "Pause Story",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFF6B6B))
                            .border(2.dp, Color(0xFF111111), CircleShape)
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close Replay", tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Main Animated Slide Body
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = slideIndex,
                    transitionSpec = {
                        (slideInHorizontally(spring(dampingRatio = 0.65f)) { it / 3 } + fadeIn(tween(240)) + scaleIn(initialScale = 0.94f))
                            .togetherWith(slideOutHorizontally { -it / 4 } + fadeOut(tween(180)))
                    },
                    label = "replay_slide"
                ) { idx ->
                    when (idx) {
                        0 -> ReplaySlideIntro(replay, accentColor)
                        1 -> ReplaySlideMinutes(replay, accentColor)
                        2 -> ReplaySlideTopTracks(replay, accentColor, onPlayTrack)
                        3 -> ReplaySlideTopArtists(replay, accentColor)
                        4 -> ReplaySlideAudioDna(replay, accentColor)
                        5 -> ReplaySlidePersonaClock(replay, accentColor)
                        6 -> ReplaySlideDiscovery(replay, accentColor)
                        else -> ReplaySlidePoster(replay, accentColor) {
                            val shareText = buildString {
                                appendLine("⚡ MY BOUNZE! REPLAY ${replay.yearLabel} ⚡")
                                appendLine("⏱ ${replay.totalMinutes} mins · ${replay.totalPlays} spins")
                                replay.topTracks.firstOrNull()?.let { (t, c) ->
                                    appendLine("🎵 #1 Anthem: ${t.title} — ${t.artist} ($c plays)")
                                }
                                replay.topArtists.firstOrNull()?.let { (a, c) ->
                                    appendLine("⭐ #1 Artist: $a ($c spins)")
                                }
                                appendLine("🎧 Persona: ${replay.personaTitle}")
                                appendLine("🔊 Avg Tempo: ${replay.avgBpm} BPM · ${replay.losslessPercent}% Hi-Res")
                            }
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            runCatching { context.startActivity(Intent.createChooser(sendIntent, "Share BOUNZE! Replay")) }
                        }
                    }
                }
            }

            Text(
                text = "TAP LEFT / RIGHT TO NAVIGATE · TAP CENTER TO PAUSE",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.5.sp),
                color = Color.White.copy(alpha = 0.55f)
            )
        }
    }
    }
}

@Composable
private fun ReplaySlideIntro(replay: BounzeReplayData, accent: Color) {
    val tokens = LocalOrngTokens.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        BounzeMascotCanvas(
            mood = BounzyMood.CELEBRATE,
            accentColor = accent,
            secondaryColor = Color(0xFFFF9DE2),
            modifier = Modifier.size(124.dp)
        )
        Text(
            text = "YOUR ${replay.yearLabel}\nSOUNDTRACK",
            style = MaterialTheme.typography.displaySmall.copy(
                fontFamily = tokens.displayFont,
                fontWeight = FontWeight.Black,
                lineHeight = 40.sp
            ),
            color = accent,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Every beat, every vocal sync, every late-night spin — remixed into your BOUNZE! Replay.",
            style = MaterialTheme.typography.bodyLarge,
            color = Color(0xFFE2E8F0),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ReplaySlideMinutes(replay: BounzeReplayData, accent: Color) {
    val tokens = LocalOrngTokens.current
    val counter = remember(replay.totalMinutes) { Animatable(0f) }
    LaunchedEffect(replay.totalMinutes) {
        counter.animateTo(replay.totalMinutes.toFloat(), tween(1200, easing = FastOutSlowInEasing))
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "TOTAL LISTENING TIME",
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
            color = Color.White.copy(alpha = 0.78f)
        )
        Box {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(6.dp, 6.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF111111))
            )
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(accent)
                    .border(3.dp, Color(0xFF111111), RoundedCornerShape(24.dp))
                    .padding(horizontal = 32.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = String.format(Locale.US, "%,d", counter.value.roundToInt()),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 54.sp
                    ),
                    color = Color(0xFF111111)
                )
                Text(
                    text = "MINUTES BOUNZED",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                    color = Color(0xFF111111)
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ReplayMiniStatPill("${replay.totalPlays}", "TOTAL SPINS", accent)
            ReplayMiniStatPill("${replay.uniqueArtists}", "ARTISTS", Color(0xFF7CD4FF))
            ReplayMiniStatPill("${replay.uniqueTracks}", "TRACKS", Color(0xFFFFD84D))
        }
    }
}

@Composable
private fun ReplaySlideTopTracks(
    replay: BounzeReplayData,
    accent: Color,
    onPlayTrack: (TrackEntity) -> Unit
) {
    val tokens = LocalOrngTokens.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "YOUR TOP ANTHEMS",
            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
            color = accent
        )
        if (replay.topTracks.isEmpty()) {
            Text("Spin a few songs to unlock your Top 5 leaderboard!", color = Color(0xFFCBD5E1))
        } else {
            replay.topTracks.forEachIndexed { idx, (track, plays) ->
                val isFirst = idx == 0
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isFirst) accent else Color(0xFF171B2A))
                        .border(2.2.dp, if (isFirst) Color(0xFF111111) else accent.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                        .bouncyClick { onPlayTrack(track) }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "#${idx + 1}",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = if (isFirst) Color(0xFF111111) else accent
                    )
                    if (!track.artUri.isNullOrBlank()) {
                        AsyncImage(
                            model = track.artUri,
                            contentDescription = track.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(if (isFirst) 52.dp else 40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                            color = if (isFirst) Color(0xFF111111) else Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isFirst) Color(0xFF1E293B) else Color(0xFF94A3B8),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "$plays×",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = if (isFirst) Color(0xFF111111) else accent
                    )
                }
            }
        }
    }
}

@Composable
private fun ReplaySlideTopArtists(replay: BounzeReplayData, accent: Color) {
    val tokens = LocalOrngTokens.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "ARTISTS ON REPEAT",
            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
            color = accent
        )
        val maxPlays = (replay.topArtists.firstOrNull()?.second ?: 1).coerceAtLeast(1)
        replay.topArtists.forEachIndexed { idx, (artist, plays) ->
            val ratio = (plays.toFloat() / maxPlays.toFloat()).coerceIn(0.18f, 1f)
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = "${idx + 1}. $artist",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "$plays spins",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold),
                        color = accent
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(1.5.dp, Color(0xFF111111), RoundedCornerShape(7.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(ratio)
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (idx == 0) accent else Color(0xFF7CD4FF))
                    )
                }
            }
        }
    }
}

@Composable
private fun ReplaySlideAudioDna(replay: BounzeReplayData, accent: Color) {
    val tokens = LocalOrngTokens.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "YOUR SONIC DNA",
            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
            color = accent
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ReplayMiniStatPill("${replay.avgBpm} BPM", "AVG TEMPO", accent, Modifier.weight(1f))
            ReplayMiniStatPill("${replay.losslessPercent}%", "HI-RES / 24-BIT", Color(0xFFFFD84D), Modifier.weight(1f))
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF141824))
                .border(2.2.dp, accent, RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "TOP GENRE PALETTE",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                color = accent
            )
            replay.topGenres.forEachIndexed { i, (genre, _) ->
                val chipCol = listOf(Color(0xFFCCFF00), Color(0xFF7CD4FF), Color(0xFFFF9DE2), Color(0xFFFFD84D), Color(0xFF5CF28B))[i % 5]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(chipCol)
                        .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("#${i + 1} $genre", fontWeight = FontWeight.Black, color = Color(0xFF111111))
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun ReplaySlidePersonaClock(replay: BounzeReplayData, accent: Color) {
    val tokens = LocalOrngTokens.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(40.dp))
        Text(
            text = "LISTENING PERSONA",
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
            color = Color.White.copy(alpha = 0.72f)
        )
        Text(
            text = replay.personaTitle,
            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
            color = accent,
            textAlign = TextAlign.Center
        )
        Text(
            text = replay.personaTagline,
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFE2E8F0),
            textAlign = TextAlign.Center
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF171A29))
                .border(2.dp, accent, RoundedCornerShape(14.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Text(
                text = "PEAK LISTENING HOUR · ${replay.peakHourLabel.uppercase(Locale.US)}",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                color = accent
            )
        }
    }
}

@Composable
private fun ReplaySlideDiscovery(replay: BounzeReplayData, accent: Color) {
    val tokens = LocalOrngTokens.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        BounzeMascotCanvas(
            mood = BounzyMood.LISTENING_VIBE,
            accentColor = accent,
            secondaryColor = Color(0xFF7CD4FF),
            modifier = Modifier.size(96.dp)
        )
        Text(
            text = "STUDIO & DISCOVERY",
            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
            color = accent
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ReplayMiniStatPill("${replay.detectedSongsCount}", "SONGS DETECTED", accent, Modifier.weight(1f))
            ReplayMiniStatPill("${replay.uniqueTracks}", "LIBRARY VAULT", Color(0xFFCCFF00), Modifier.weight(1f))
        }
        Text(
            text = "With real-time vocal syllable sync, phase-coherent studio karaoke, and 32+ global live channels, BOUNZE! kept every moment alive.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFE2E8F0),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ReplaySlidePoster(
    replay: BounzeReplayData,
    accent: Color,
    onShare: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(6.dp, 6.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(accent)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF141724))
                    .border(2.8.dp, accent, RoundedCornerShape(22.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "BOUNZE! REPLAY ${replay.yearLabel}",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                        color = accent
                    )
                    BounzeMascotCanvas(mood = BounzyMood.CELEBRATE, accentColor = accent, modifier = Modifier.size(38.dp))
                }
                Text(
                    text = replay.personaTitle,
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                    color = Color(0xFFFF9DE2)
                )
                replay.topTracks.firstOrNull()?.let { (t, c) ->
                    Text(
                        text = "#1 SONG: ${t.title} — ${t.artist} ($c×)",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                replay.topArtists.firstOrNull()?.let { (a, c) ->
                    Text(
                        text = "#1 ARTIST: $a ($c spins)",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF7CD4FF),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReplayMiniStatPill("${replay.totalMinutes}m", "MINUTES", accent, Modifier.weight(1f))
                    ReplayMiniStatPill("${replay.avgBpm}", "AVG BPM", Color(0xFFFFD84D), Modifier.weight(1f))
                    ReplayMiniStatPill("${replay.losslessPercent}%", "HI-RES", Color(0xFF5CF28B), Modifier.weight(1f))
                }
            }
        }

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(accent)
                .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
                .bouncyClick(onShare)
                .padding(horizontal = 22.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.Share, contentDescription = "Share Replay", tint = Color(0xFF111111), modifier = Modifier.size(20.dp))
            Text(
                text = "SHARE REPLAY CARD",
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                color = Color(0xFF111111)
            )
        }
    }
}

@Composable
private fun ReplayMiniStatPill(
    value: String,
    label: String,
    bgColor: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(2.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
            color = Color(0xFF111111),
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
            color = Color(0xFF111111),
            maxLines = 1
        )
    }
}
