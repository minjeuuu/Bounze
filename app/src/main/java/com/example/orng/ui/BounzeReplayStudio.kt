package com.example.orng.ui

import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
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
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class ReplayPeriod(val id: String, val label: String, val badge: String) {
    WEEKLY("weekly", "WEEKLY", "LAST 7 DAYS"),
    MONTHLY("monthly", "MONTHLY", "LAST 30 DAYS"),
    QUARTERLY("quarterly", "QUARTERLY", "LAST 90 DAYS"),
    YEARLY("yearly", "YEARLY", "THIS YEAR"),
    ALL_TIME("all_time", "ALL TIME", "FULL ARCHIVE")
}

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
    val hourlyDistribution: List<Int>,
    val periodLabel: String = "YEARLY",
    val periodSubtitle: String = "THIS YEAR",
    val themeAccentHex: String = "#CCFF00"
)

object BounzeReplayAnalyzer {
    fun availableYears(history: List<ListeningEventEntity>): List<Int> {
        val cal = Calendar.getInstance()
        val nowYear = cal.get(Calendar.YEAR)
        val years = history.mapNotNull { ev ->
            if (ev.timestamp <= 0L) null else {
                cal.timeInMillis = ev.timestamp
                cal.get(Calendar.YEAR)
            }
        }.toMutableSet()
        years.add(nowYear)
        return years.sortedDescending()
    }

    fun buildReplay(
        tracks: List<TrackEntity>,
        history: List<ListeningEventEntity>,
        period: ReplayPeriod = ReplayPeriod.YEARLY,
        selectedYear: Int = Calendar.getInstance().get(Calendar.YEAR)
    ): BounzeReplayData {
        val cal = Calendar.getInstance()
        val nowMs = System.currentTimeMillis()
        val year = when (period) {
            ReplayPeriod.WEEKLY -> "WEEKLY"
            ReplayPeriod.MONTHLY -> "MONTHLY"
            ReplayPeriod.QUARTERLY -> "Q${(cal.get(Calendar.MONTH) / 3) + 1} $selectedYear"
            ReplayPeriod.YEARLY -> selectedYear.toString()
            ReplayPeriod.ALL_TIME -> "ALL-TIME"
        }
        val trackById = tracks.associateBy { it.id }

        val periodHistory = when (period) {
            ReplayPeriod.WEEKLY -> history.filter { it.timestamp >= nowMs - 7L * 86_400_000L }
            ReplayPeriod.MONTHLY -> history.filter { it.timestamp >= nowMs - 30L * 86_400_000L }
            ReplayPeriod.QUARTERLY -> history.filter { it.timestamp >= nowMs - 90L * 86_400_000L }
            ReplayPeriod.YEARLY -> history.filter { ev ->
                cal.timeInMillis = ev.timestamp
                cal.get(Calendar.YEAR) == selectedYear
            }
            ReplayPeriod.ALL_TIME -> history
        }
        val useTrackFallbackCounts = period == ReplayPeriod.ALL_TIME ||
            (period == ReplayPeriod.YEARLY && selectedYear == Calendar.getInstance().get(Calendar.YEAR))

        val sessionsByTrack = mutableMapOf<String, Int>()
        val durationMsByTrack = mutableMapOf<String, Long>()
        val sortedHistory = periodHistory.sortedBy { it.timestamp }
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

        val eventTotalMs = sortedHistory.sumOf { it.durationMs.coerceAtLeast(0L) }
        val playCountTotalMs = if (useTrackFallbackCounts) {
            tracks.filter { it.playCount > 0 }.sumOf { it.playCount.toLong() * it.durationMs.coerceAtLeast(0L) }
        } else 0L
        val totalMs = maxOf(eventTotalMs, playCountTotalMs)
        val totalMinutes = totalMs / 60_000L

        val playCountsByTrack = mutableMapOf<String, Int>()
        sessionsByTrack.forEach { (id, spins) ->
            if (spins > 0) playCountsByTrack[id] = spins
        }
        if (useTrackFallbackCounts) {
            tracks.forEach { t ->
                if (t.playCount > 0) {
                    val cur = playCountsByTrack[t.id] ?: 0
                    playCountsByTrack[t.id] = maxOf(cur, t.playCount)
                }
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
            totalPlays == 0 -> "READY TO SPIN" to "Play your favorite tracks to unlock your 100% real listening personality and yearly sound aura!"
            losslessPct >= 45 -> "THE AUDIOPHILE ARCHITECT" to "You crave studio-grade depth, crystal soundstages, and zero-compromise Hi-Res fidelity."
            avgBpm >= 126 -> "THE HIGH-VOLTAGE BOUNZER" to "Fast tempos, heavy drops, and unstoppable kinetic momentum power your soundtrack."
            hasHourlyData && (peakHour >= 21 || peakHour <= 3) -> "THE MIDNIGHT VINYL DREAMER" to "Your real peak listening comes alive after dark with warm headphones and glowing lyrics."
            artistCounts.size >= 15 -> "THE SONIC EXPLORER" to "You glide effortlessly across artists, albums, and genres without ever repeating a vibe."
            else -> "THE LOYAL ANTHEM KEEPER" to "When a song hits your soul, you keep it on heavy rotation and sing every single syllable."
        }

        // Match Neo-Brutal Replay accent color dynamically to the user's #1 track vibe/palette!
        val topHex = when ((topTracks.firstOrNull()?.first?.title?.hashCode()?.let { kotlin.math.abs(it) } ?: 0) % 5) {
            0 -> "#CCFF00"
            1 -> "#FF9DE2"
            2 -> "#7CD4FF"
            3 -> "#FFD84D"
            else -> "#4BE3B0"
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
            hourlyDistribution = hours.toList(),
            periodLabel = period.label,
            periodSubtitle = period.badge,
            themeAccentHex = topHex
        )
    }
}

private data class WrappedSlideTheme(
    val id: String,
    val kicker: String,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val accent: Color,
    val accentAlt: Color,
    val inkOnAccent: Color = Color(0xFF0E1018)
)

/**
 * Full-Screen Spotify-Wrapped-Grade Editorial "BOUNZE! Replay" Experience:
 *  - Stage 1: Interactive Holographic Foil Booster Pack tear-open intro
 *  - Stage 2: 8 Full-Bleed Kinetic Editorial Story Slides with vibrant dynamic color themes,
 *             massive kinetic typography, real album art, live animated audio aura, Song Detector
 *             radar showcase, smooth story progress bars, and tap left/right navigation
 *  - Clean minimal top bar (NO automatic share pill cluttering every slide!)
 *  - Dedicated Finale Share Studio for 4 selectable 1080×1920 IG Story PNG layouts + Animated MP4 Clip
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
    val scope = rememberCoroutineScope()

    val availableYears = remember(history) { BounzeReplayAnalyzer.availableYears(history) }
    var selectedPeriod by remember { mutableStateOf(ReplayPeriod.YEARLY) }
    var selectedYear by remember(availableYears) { mutableIntStateOf(availableYears.firstOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)) }
    val data = remember(tracks, history, selectedPeriod, selectedYear) {
        BounzeReplayAnalyzer.buildReplay(tracks, history, selectedPeriod, selectedYear)
    }
    val trackMatchedAccent = remember(data.themeAccentHex, tokens.palette.accent) {
        runCatching { Color(android.graphics.Color.parseColor(data.themeAccentHex)) }.getOrDefault(tokens.palette.accent)
    }
    val artistCoverLookup = remember(tracks) {
        tracks.groupBy { it.artist.trim().lowercase(Locale.US) }
            .mapValues { (_, list) -> list.firstOrNull { !it.artUri.isNullOrBlank() } ?: list.firstOrNull() }
    }

    // PACK_SEALED -> PACK_RIPPING -> STORY_OPEN
    var packState by remember { mutableStateOf("PACK_SEALED") }
    var tearProgress by remember { mutableFloatStateOf(0f) }
    var slideIndex by remember { mutableIntStateOf(0) }
    var isPaused by remember { mutableStateOf(false) }
    var slideProgress by remember { mutableFloatStateOf(0f) }
    var selectedShareLayout by remember { mutableStateOf(ReplayShareLayout.HOLO_CARD) }
    var isExporting by remember { mutableStateOf(false) }

    val slideThemes = remember(trackMatchedAccent) {
        listOf(
            WrappedSlideTheme("minutes", "YOUR SOUND IN NUMBERS", Color(0xFF0B0E17), Color(0xFF141B2D), Color(0xFF090B12), trackMatchedAccent, Color(0xFF7CD4FF)),
            WrappedSlideTheme("anthem", "YOUR #1 ANTHEM", Color(0xFF280B1C), Color(0xFF5A1134), Color(0xFF150814), Color(0xFFFFD84D), Color(0xFFFF75B5)),
            WrappedSlideTheme("top_tracks", "YOUR TOP 5 TRACKS", Color(0xFF0B1F19), Color(0xFF123B2F), Color(0xFF091311), trackMatchedAccent, Color(0xFF4BE3B0)),
            WrappedSlideTheme("top_artists", "YOUR HEADLINERS", Color(0xFF1D0E36), Color(0xFF3E1C6E), Color(0xFF120822), Color(0xFFFF9DE2), Color(0xFFFFD84D)),
            WrappedSlideTheme("aura", "YOUR AUDIO AURA", Color(0xFF0A1A2F), Color(0xFF143A5E), Color(0xFF09111E), Color(0xFF4BE3B0), Color(0xFF7CD4FF)),
            WrappedSlideTheme("persona", "YOUR LISTENING RHYTHM", Color(0xFF2B1609), Color(0xFF5D290D), Color(0xFF160B06), Color(0xFFFFD84D), Color(0xFFFF9F68)),
            WrappedSlideTheme("radar", "SONG RADAR & VAULT", Color(0xFF081D26), Color(0xFF0E3947), Color(0xFF071117), Color(0xFF7CD4FF), trackMatchedAccent),
            WrappedSlideTheme("share", "SAVE & SHARE REPLAY", Color(0xFF121024), Color(0xFF28194A), Color(0xFF0C0B16), Color(0xFFFF9DE2), trackMatchedAccent)
        )
    }
    val totalSlides = slideThemes.size
    val activeTheme = slideThemes[slideIndex.coerceIn(0, totalSlides - 1)]

    val inf = rememberInfiniteTransition(label = "wrapped_ambient_inf")
    val wavePhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)),
        label = "wrapped_wave"
    )
    val slowSpin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing)),
        label = "wrapped_spin"
    )
    val pulseBeat by inf.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "wrapped_pulse"
    )
    val floatBob by inf.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pack_float"
    )

    // Smooth Spotify-Story style auto-advance timer (pauses on Share finale or when user pauses)
    LaunchedEffect(packState, slideIndex, isPaused) {
        if (packState != "STORY_OPEN") return@LaunchedEffect
        slideProgress = 0f
        if (slideIndex == totalSlides - 1) {
            slideProgress = 1f
            return@LaunchedEffect
        }
        val durationMs = 7_500L
        val tickMs = 40L
        var elapsed = 0L
        while (elapsed < durationMs) {
            delay(tickMs)
            if (!isPaused) {
                elapsed += tickMs
                slideProgress = (elapsed.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
            }
        }
        if (slideIndex < totalSlides - 1) {
            slideIndex++
            runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
        }
    }

    fun triggerPackRip() {
        if (packState != "PACK_SEALED") return
        packState = "PACK_RIPPING"
        runCatching { view.performHapticFeedback(HapticFeedbackConstants.CONFIRM) }
        scope.launch {
            tearProgress = 1f
            delay(500L)
            packState = "STORY_OPEN"
            slideIndex = 0
        }
    }

    fun goPrevSlide() {
        if (slideIndex > 0) {
            slideIndex--
            runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
        } else {
            packState = "PACK_SEALED"
            tearProgress = 0f
        }
    }

    fun goNextSlide() {
        if (slideIndex < totalSlides - 1) {
            slideIndex++
            runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
        }
    }

    fun shareReplayToIg(layout: ReplayShareLayout, animatedVideo: Boolean, preferIg: Boolean) {
        if (isExporting) return
        isExporting = true
        runCatching { view.performHapticFeedback(HapticFeedbackConstants.CONFIRM) }
        scope.launch {
            val res = if (animatedVideo) {
                BounzeReplayStoryExporter.shareAnimatedClipToInstagramStory(context, data, preferInstagram = preferIg)
            } else {
                BounzeReplayStoryExporter.shareImageToInstagramStory(context, data, layout, cardIndex = slideIndex, preferInstagram = preferIg)
            }
            isExporting = false
            val msg = res.getOrElse { "Share error: ${it.localizedMessage ?: "try again"}" }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    BounzeFullBleedDialog(
        onDismissRequest = onDismiss,
        lightStatusBarIcons = false
    ) {
        val statusTop = rememberSafeEdgeTopPadding()
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        if (packState != "STORY_OPEN") {
                            listOf(Color(0xFF0C0F1D), Color(0xFF1D1338), Color(0xFF090B12))
                        } else {
                            listOf(activeTheme.bgTop, activeTheme.bgMid, activeTheme.bgBottom)
                        }
                    )
                )
        ) {
            // Dynamic Spotify-Wrapped kinetic geometric backdrop (bold sweeping ribbons, aura orbs & starbursts)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val accent = if (packState != "STORY_OPEN") Color(0xFFCCFF00) else activeTheme.accent
                val accentAlt = if (packState != "STORY_OPEN") Color(0xFFFF9DE2) else activeTheme.accentAlt

                // Floating ambient color orbs
                val orb1X = size.width * (0.22f + 0.14f * cos(wavePhase))
                val orb1Y = size.height * (0.20f + 0.08f * sin(wavePhase))
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(accent.copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(orb1X, orb1Y),
                        radius = size.width * 0.62f
                    ),
                    radius = size.width * 0.62f,
                    center = Offset(orb1X, orb1Y)
                )
                val orb2X = size.width * (0.78f + 0.12f * sin(wavePhase * 0.8f))
                val orb2Y = size.height * (0.76f + 0.09f * cos(wavePhase * 0.8f))
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(accentAlt.copy(alpha = 0.26f), Color.Transparent),
                        center = Offset(orb2X, orb2Y),
                        radius = size.width * 0.58f
                    ),
                    radius = size.width * 0.58f,
                    center = Offset(orb2X, orb2Y)
                )

                // Bold kinetic sweeping rings / editorial lines
                rotate(slowSpin * 0.45f, pivot = Offset(size.width * 0.85f, size.height * 0.16f)) {
                    for (r in 1..3) {
                        drawCircle(
                            color = accent.copy(alpha = 0.11f),
                            radius = size.width * (0.18f * r),
                            center = Offset(size.width * 0.85f, size.height * 0.16f),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
                // Kinetic soundwave stripes across bottom-left corner
                for (i in 0..4) {
                    val yBase = size.height * (0.82f + i * 0.032f)
                    val xOff = sin(wavePhase + i * 0.6f) * 24.dp.toPx()
                    drawLine(
                        color = accentAlt.copy(alpha = 0.10f),
                        start = Offset(-40f + xOff, yBase),
                        end = Offset(size.width * 0.68f + xOff, yBase - 36.dp.toPx()),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = statusTop + 10.dp, bottom = navBottom + 14.dp, start = 16.dp, end = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 1. SLEEK SPOTIFY-STYLE TOP STORY PROGRESS BARS (only when story is open)
                if (packState == "STORY_OPEN") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        for (i in 0 until totalSlides) {
                            val barFill = when {
                                i < slideIndex -> 1f
                                i == slideIndex -> slideProgress
                                else -> 0f
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.24f))
                                    .clickable {
                                        slideIndex = i
                                        runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                                    }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(barFill.coerceIn(0f, 1f))
                                        .clip(CircleShape)
                                        .background(activeTheme.accent)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // 2. ULTRA-CLEAN MINIMAL HEADER (NO automatic "IG STORY" pill blocking every screen!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(activeTheme.accent)
                        )
                        Text(
                            text = if (packState == "STORY_OPEN") {
                                "BOUNZE! REPLAY ${data.yearLabel} · ${slideIndex + 1}/$totalSlides"
                            } else {
                                "BOUNZE! REPLAY ${data.yearLabel}"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.2.sp
                            ),
                            color = Color.White.copy(alpha = 0.90f),
                            maxLines = 1
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (packState == "STORY_OPEN" && slideIndex < totalSlides - 1) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.14f))
                                    .clickable { isPaused = !isPaused },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                    contentDescription = if (isPaused) "Resume Story" else "Pause Story",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f))
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Close Replay",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // PERIOD SELECTOR STRIP (Weekly / Monthly / Quarterly / Yearly / All-Time + Year Picker!)
                if (packState != "STORY_OPEN") {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ReplayPeriod.entries.forEach { p ->
                            val sel = p == selectedPeriod
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (sel) trackMatchedAccent else Color.White.copy(alpha = 0.12f))
                                    .border(1.8.dp, if (sel) Color(0xFF111111) else Color.White.copy(alpha = 0.24f), RoundedCornerShape(10.dp))
                                    .bouncyClick {
                                        selectedPeriod = p
                                        if (p == ReplayPeriod.YEARLY && availableYears.size > 1) {
                                            val curIdx = availableYears.indexOf(selectedYear)
                                            selectedYear = availableYears[(curIdx + 1) % availableYears.size]
                                        }
                                    }
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (p == ReplayPeriod.YEARLY) "$selectedYear" else p.label.take(5),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 9.sp
                                    ),
                                    color = if (sel) Color(0xFF111111) else Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = 540.dp)
                        .then(
                            if (packState == "STORY_OPEN" && slideIndex < totalSlides - 1) {
                                Modifier.pointerInput(slideIndex) {
                                    detectTapGestures(
                                        onTap = { offset ->
                                            if (offset.x < size.width * 0.30f) goPrevSlide()
                                            else goNextSlide()
                                        }
                                    )
                                }
                            } else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (packState != "STORY_OPEN") {
                        WrappedBoosterPackIntro(
                            data = data,
                            wavePhase = wavePhase,
                            floatBob = floatBob,
                            tearProgress = tearProgress,
                            isRipping = packState == "PACK_RIPPING",
                            onDragTear = { delta ->
                                tearProgress = (tearProgress + delta).coerceIn(0f, 1f)
                                if (tearProgress >= 0.60f) triggerPackRip()
                            },
                            onTapOpen = { triggerPackRip() }
                        )
                    } else {
                        AnimatedContent(
                            targetState = slideIndex,
                            transitionSpec = {
                                val dir = if (targetState >= initialState) 1 else -1
                                (slideInHorizontally(tween(340, easing = FastOutSlowInEasing)) { (it * 0.35f * dir).roundToInt() } +
                                    fadeIn(tween(260)) +
                                    scaleIn(initialScale = 0.96f, animationSpec = tween(320))) togetherWith
                                    (slideOutHorizontally(tween(240)) { (-it * 0.25f * dir).roundToInt() } + fadeOut(tween(180)))
                            },
                            label = "wrapped_slide_transition"
                        ) { idx ->
                            val theme = slideThemes[idx.coerceIn(0, totalSlides - 1)]
                            when (idx) {
                                0 -> WrappedMinutesSlide(data = data, theme = theme, pulseBeat = pulseBeat)
                                1 -> WrappedTopAnthemSlide(data = data, theme = theme, slowSpin = slowSpin, pulseBeat = pulseBeat, onPlayTrack = onPlayTrack)
                                2 -> WrappedTopTracksSlide(data = data, theme = theme, onPlayTrack = onPlayTrack)
                                3 -> WrappedTopArtistsSlide(data = data, theme = theme, artistCoverLookup = artistCoverLookup)
                                4 -> WrappedAudioAuraSlide(data = data, theme = theme, wavePhase = wavePhase, pulseBeat = pulseBeat)
                                5 -> WrappedPersonaRhythmSlide(data = data, theme = theme)
                                6 -> WrappedSongRadarSlide(data = data, totalLibraryTracks = tracks.size, theme = theme, wavePhase = wavePhase)
                                else -> WrappedShareFinaleSlide(
                                    data = data,
                                    theme = theme,
                                    selectedLayout = selectedShareLayout,
                                    isExporting = isExporting,
                                    onSelectLayout = { selectedShareLayout = it },
                                    onShareIgImage = { shareReplayToIg(selectedShareLayout, animatedVideo = false, preferIg = true) },
                                    onShareIgAnimated = { shareReplayToIg(selectedShareLayout, animatedVideo = true, preferIg = true) },
                                    onShareGeneric = { shareReplayToIg(selectedShareLayout, animatedVideo = false, preferIg = false) }
                                )
                            }
                        }
                    }
                }

                // 4. SLEEK BOTTOM NAVIGATION ROW (when story is open)
                if (packState == "STORY_OPEN") {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 540.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .height(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.12f))
                                .border(1.5.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
                                .bouncyClick { goPrevSlide() }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(
                                    if (slideIndex == 0) Icons.Rounded.Refresh else Icons.Rounded.ChevronLeft,
                                    contentDescription = "Previous",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (slideIndex == 0) "PACK" else "BACK",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        if (slideIndex < totalSlides - 1) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(activeTheme.accent)
                                    .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
                                    .bouncyClick { goNextSlide() }
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (slideIndex == totalSlides - 2) "SHARE STUDIO" else "NEXT CHAPTER",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = activeTheme.inkOnAccent,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    Icons.Rounded.ChevronRight,
                                    contentDescription = "Next",
                                    tint = activeTheme.inkOnAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFFCCFF00))
                                    .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
                                    .bouncyClick {
                                        slideIndex = 0
                                    }
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "REPLAY FROM START",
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
            }
        }
    }
}

@Composable
private fun WrappedBoosterPackIntro(
    data: BounzeReplayData,
    wavePhase: Float,
    floatBob: Float,
    tearProgress: Float,
    isRipping: Boolean,
    onDragTear: (Float) -> Unit,
    onTapOpen: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val lidOffsetY by animateFloatAsState(
        targetValue = if (isRipping) -160f else 0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
        label = "pack_lid_rip"
    )
    val packScale by animateFloatAsState(
        targetValue = if (isRipping) 1.08f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "pack_scale"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "${data.yearLabel} SOUND WRAPPED",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.4.sp
                ),
                color = Color(0xFFCCFF00)
            )
            Text(
                text = "Your Real Listening Story.",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black
                ),
                color = Color.White,
                textAlign = TextAlign.Center
            )
        }

        // Sleek Holographic Foil Pack
        Box(
            modifier = Modifier
                .widthIn(max = 300.dp)
                .fillMaxWidth(0.82f)
                .height(390.dp)
                .offset(y = floatBob.dp)
                .graphicsLayer {
                    scaleX = packScale
                    scaleY = packScale
                }
                .clickable(onClick = onTapOpen)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset(x = 8.dp, y = 8.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color.Black.copy(alpha = 0.65f))
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFFCCFF00),
                                Color(0xFF7CD4FF),
                                Color(0xFFFF9DE2),
                                Color(0xFFFFD84D)
                            ),
                            start = Offset(-160f + cos(wavePhase) * 280f, 0f),
                            end = Offset(520f + sin(wavePhase) * 280f, 1000f)
                        )
                    )
                    .border(3.dp, Color(0xFF111111), RoundedCornerShape(26.dp))
            ) {
                // Rip-open top strip
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .offset(y = lidOffsetY.dp)
                        .background(Color(0xFF11131E))
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures { _, dragAmount ->
                                if (dragAmount > 0f) onDragTear(dragAmount / 220f)
                            }
                        }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawLine(
                            color = Color(0xFFCCFF00),
                            start = Offset(0f, size.height - 2.dp.toPx()),
                            end = Offset(size.width * tearProgress.coerceAtLeast(0.18f), size.height - 2.dp.toPx()),
                            strokeWidth = 3.dp.toPx()
                        )
                    }
                    Text(
                        text = if (isRipping) "UNPACKING YOUR YEAR…" else "SLIDE OR TAP TO UNPACK →",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        ),
                        color = Color(0xFFCCFF00),
                        maxLines = 1
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        OrngPillBadge(text = "EDITION ${data.yearLabel}", bgColor = Color(0xFF111111), contentColor = Color(0xFFCCFF00), useMono = true)
                        OrngPillBadge(text = "8 CHAPTERS", bgColor = Color(0xFF111111), contentColor = Color(0xFFFF9DE2), useMono = true)
                    }

                    Box(
                        modifier = Modifier
                            .size(154.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF11131E))
                            .border(3.5.dp, Color(0xFF111111), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        BounzeMascotCanvas(
                            mood = if (isRipping) BounzyMood.EXCITED_JUMP else BounzyMood.SHADES_COOL,
                            accentColor = Color(0xFFCCFF00),
                            secondaryColor = Color(0xFFFF9DE2),
                            modifier = Modifier.size(122.dp)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "BOUNZE! REPLAY",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = Color(0xFF111111)
                        )
                        Text(
                            text = "${data.totalMinutes} MIN · ${data.totalPlays} REAL SPINS",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = Color(0xFF111111)
                        )
                    }
                }
            }
        }

        BrutalMechanicalButton(
            onClick = onTapOpen,
            containerColor = Color(0xFFCCFF00),
            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                Text(
                    text = "START MY ${data.yearLabel} REPLAY",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp
                    ),
                    color = Color(0xFF111111)
                )
            }
        }
    }
}

@Composable
private fun WrappedMinutesSlide(
    data: BounzeReplayData,
    theme: WrappedSlideTheme,
    pulseBeat: Float
) {
    val tokens = LocalOrngTokens.current
    val animMin = remember { Animatable(0f) }
    LaunchedEffect(data.totalMinutes) {
        animMin.animateTo(data.totalMinutes.toFloat(), tween(1050, easing = FastOutSlowInEasing))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.Start
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = theme.kicker,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.2.sp
                ),
                color = theme.accent
            )
            Text(
                text = "You didn't just listen.\nYou lived inside the sound.",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black,
                    lineHeight = 34.sp
                ),
                color = Color.White
            )
        }

        // Giant Spotify-Wrapped Kinetic Counter
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = pulseBeat
                        scaleY = pulseBeat
                    }
            ) {
                Text(
                    text = "${animMin.value.roundToInt()}",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 86.sp,
                        letterSpacing = (-2).sp
                    ),
                    color = theme.accent,
                    maxLines = 1
                )
            }
            Text(
                text = "REAL MINUTES LISTENED IN ${data.yearLabel}",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.6.sp
                ),
                color = Color.White.copy(alpha = 0.92f),
                textAlign = TextAlign.Center
            )
            Text(
                text = "≈ ${String.format(Locale.US, "%.1f", data.totalMinutes / 60f)} hours of pure audio",
                style = MaterialTheme.typography.bodyMedium,
                color = theme.accentAlt
            )
        }

        // Clean Glass-Brutal Stat Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            WrappedStatPill("TOTAL PLAYS", "${data.totalPlays}", theme.accent, Modifier.weight(1f))
            WrappedStatPill("ARTISTS", "${data.uniqueArtists}", theme.accentAlt, Modifier.weight(1f))
            WrappedStatPill("TRACKS", "${data.uniqueTracks}", Color(0xFFFFD84D), Modifier.weight(1f))
        }
    }
}

@Composable
private fun WrappedTopAnthemSlide(
    data: BounzeReplayData,
    theme: WrappedSlideTheme,
    slowSpin: Float,
    pulseBeat: Float,
    onPlayTrack: (TrackEntity) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val top = data.topTracks.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = theme.kicker,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.2.sp
                ),
                color = theme.accent
            )
            Text(
                text = "One song owned your replay button.",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black
                ),
                color = Color.White
            )
        }

        if (top == null) {
            Column(
                modifier = Modifier.padding(vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                BounzeMascotCanvas(
                    mood = BounzyMood.DANCING_GROOVE,
                    accentColor = theme.accent,
                    secondaryColor = theme.accentAlt,
                    modifier = Modifier.size(128.dp)
                )
                Text(
                    text = "NO #1 ANTHEM YET",
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                    color = Color.White
                )
                Text(
                    text = "Spin your favorite tracks in BOUNZE! and your real #1 song will take center stage here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center
                )
            }
        } else {
            val (track, count) = top
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(vertical = 12.dp)
            ) {
                // Hero Album Cover with Rotating Vinyl Glow Ring
                Box(contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(236.dp)) {
                        rotate(slowSpin) {
                            drawCircle(
                                brush = Brush.sweepGradient(
                                    listOf(theme.accent, theme.accentAlt, Color.Transparent, theme.accent)
                                ),
                                radius = size.minDimension * 0.48f,
                                style = Stroke(width = 4.dp.toPx())
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(204.dp)
                            .graphicsLayer {
                                scaleX = 0.98f + (pulseBeat - 0.94f) * 0.25f
                                scaleY = 0.98f + (pulseBeat - 0.94f) * 0.25f
                            }
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color(0xFF1A1226))
                            .border(3.dp, theme.accent, RoundedCornerShape(24.dp))
                    ) {
                        if (!track.artUri.isNullOrBlank()) {
                            AsyncImage(
                                model = track.artUri,
                                contentDescription = track.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            GenerativeAlbumCover(track = track, size = 204.dp, cornerRadius = 24.dp)
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = theme.accentAlt,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OrngPillBadge(
                        text = "$count REAL PLAYS",
                        bgColor = theme.accent,
                        contentColor = Color(0xFF111111),
                        useMono = true
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White)
                            .bouncyClick { onPlayTrack(track) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                        Text(
                            text = "PLAY NOW",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = Color(0xFF111111)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun WrappedTopTracksSlide(
    data: BounzeReplayData,
    theme: WrappedSlideTheme,
    onPlayTrack: (TrackEntity) -> Unit
) {
    val tokens = LocalOrngTokens.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = theme.kicker,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.2.sp
                ),
                color = theme.accent
            )
            Text(
                text = "Your Heavy Rotation",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black
                ),
                color = Color.White
            )
        }

        if (data.topTracks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Play tracks to build your real Top 5 Countdown!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                data.topTracks.forEachIndexed { idx, (tr, cnt) ->
                    val isFirst = idx == 0
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (isFirst) theme.accent else Color.White.copy(alpha = 0.10f))
                            .border(
                                width = if (isFirst) 2.2.dp else 1.dp,
                                color = if (isFirst) Color(0xFF111111) else Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(18.dp)
                            )
                            .bouncyClick { onPlayTrack(tr) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "0${idx + 1}",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = if (isFirst) Color(0xFF111111) else theme.accent
                        )
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF141820))
                        ) {
                            if (!tr.artUri.isNullOrBlank()) {
                                AsyncImage(
                                    model = tr.artUri,
                                    contentDescription = tr.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                GenerativeAlbumCover(track = tr, size = 50.dp, cornerRadius = 12.dp)
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = tr.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                color = if (isFirst) Color(0xFF111111) else Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = tr.artist,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isFirst) Color(0xFF282B36) else Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "${cnt}×",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = if (isFirst) Color(0xFF111111) else theme.accentAlt
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WrappedTopArtistsSlide(
    data: BounzeReplayData,
    theme: WrappedSlideTheme,
    artistCoverLookup: Map<String, TrackEntity?>
) {
    val tokens = LocalOrngTokens.current
    val maxCnt = (data.topArtists.firstOrNull()?.second ?: 1).coerceAtLeast(1)
    val barColors = listOf(Color(0xFFFF9DE2), Color(0xFFFFD84D), Color(0xFFCCFF00), Color(0xFF7CD4FF), Color(0xFF4BE3B0))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = theme.kicker,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.2.sp
                ),
                color = theme.accent
            )
            Text(
                text = "Artists Who Defined Your Year",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black
                ),
                color = Color.White
            )
        }

        val leadArtist = data.topArtists.firstOrNull()
        if (leadArtist != null) {
            val leadTrack = artistCoverLookup[leadArtist.first.trim().lowercase(Locale.US)]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.White.copy(alpha = 0.11f))
                    .border(2.dp, theme.accent, RoundedCornerShape(22.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1A112E))
                        .border(2.5.dp, theme.accent, CircleShape)
                ) {
                    if (!leadTrack?.artUri.isNullOrBlank()) {
                        AsyncImage(
                            model = leadTrack?.artUri,
                            contentDescription = leadArtist.first,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            BounzeMascotCanvas(mood = BounzyMood.SHADES_COOL, modifier = Modifier.size(56.dp))
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    OrngPillBadge(text = "#1 TOP ARTIST", bgColor = theme.accent, contentColor = Color(0xFF111111), useMono = true)
                    Text(
                        text = leadArtist.first,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${leadArtist.second} plays across your library",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont),
                        color = theme.accentAlt
                    )
                }
            }
        }

        if (data.topArtists.isEmpty()) {
            Text(
                text = "Listen to artists in your library to reveal your real Hall of Fame.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.78f)
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                data.topArtists.forEachIndexed { idx, (artist, cnt) ->
                    val frac = (cnt.toFloat() / maxCnt.toFloat()).coerceIn(0.16f, 1f)
                    val barCol = barColors[idx % barColors.size]
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "0${idx + 1}  $artist",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "$cnt plays",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = barCol
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(frac)
                                    .clip(CircleShape)
                                    .background(barCol)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WrappedAudioAuraSlide(
    data: BounzeReplayData,
    theme: WrappedSlideTheme,
    wavePhase: Float,
    pulseBeat: Float
) {
    val tokens = LocalOrngTokens.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = theme.kicker,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.2.sp
                ),
                color = theme.accent
            )
            Text(
                text = "Your Sonic DNA & Tempo",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black
                ),
                color = Color.White
            )
        }

        // Spotify-Style Glowing Multi-Layer Audio Aura Canvas
        Box(
            modifier = Modifier
                .size(216.dp)
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val r = size.minDimension * 0.45f
                val dx = cos(wavePhase) * 16.dp.toPx()
                val dy = sin(wavePhase) * 16.dp.toPx()
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFF4BE3B0).copy(alpha = 0.72f), Color.Transparent), center = Offset(cx + dx, cy + dy), radius = r),
                    radius = r,
                    center = Offset(cx + dx, cy + dy)
                )
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFF7CD4FF).copy(alpha = 0.70f), Color.Transparent), center = Offset(cx - dx, cy + dy * 0.6f), radius = r * 0.92f),
                    radius = r * 0.92f,
                    center = Offset(cx - dx, cy + dy * 0.6f)
                )
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFFFF9DE2).copy(alpha = 0.60f), Color.Transparent), center = Offset(cx, cy - dy), radius = r * 0.85f),
                    radius = r * 0.85f,
                    center = Offset(cx, cy - dy)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.35f),
                    radius = r * 0.68f * pulseBeat,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (data.avgBpm > 0) "${data.avgBpm}" else "HI-FI",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = Color.White
                )
                Text(
                    text = if (data.avgBpm > 0) "AVG BPM" else "PURE AUDIO",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                    color = Color(0xFFCCFF00)
                )
            }
        }

        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                WrappedStatPill("HI-RES LOSSLESS", "${data.losslessPercent}%", theme.accent, Modifier.weight(1f))
                WrappedStatPill("UNIQUE ARTISTS", "${data.uniqueArtists}", theme.accentAlt, Modifier.weight(1f))
            }

            Text(
                text = "TOP GENRE SIGNATURES",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, letterSpacing = 1.4.sp),
                color = Color.White.copy(alpha = 0.74f)
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val genres = data.topGenres.ifEmpty { listOf("Hi-Fi Audio" to 1) }
                val colors = listOf(Color(0xFFCCFF00), Color(0xFF7CD4FF), Color(0xFFFF9DE2), Color(0xFFFFD84D), Color(0xFF4BE3B0))
                genres.forEachIndexed { i, (g, cnt) ->
                    OrngPillBadge(
                        text = "${g.uppercase(Locale.US)} · ${cnt}×",
                        bgColor = colors[i % colors.size],
                        contentColor = Color(0xFF111111),
                        useMono = true
                    )
                }
            }
        }
    }
}

@Composable
private fun WrappedPersonaRhythmSlide(
    data: BounzeReplayData,
    theme: WrappedSlideTheme
) {
    val tokens = LocalOrngTokens.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = theme.kicker,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.2.sp
                ),
                color = theme.accent
            )
            Text(
                text = data.personaTitle,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black,
                    lineHeight = 38.sp
                ),
                color = Color.White
            )
        }

        // Mascot Persona Spotlight Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White.copy(alpha = 0.10f))
                .border(2.dp, theme.accent, RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BounzeMascotCanvas(
                mood = BounzyMood.CELEBRATE,
                accentColor = theme.accent,
                secondaryColor = theme.accentAlt,
                modifier = Modifier.size(82.dp)
            )
            Text(
                text = data.personaTagline,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, lineHeight = 20.sp),
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
        }

        // 24-Hour Listening Equalizer Skyline
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "24-HOUR SOUND CLOCK",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp),
                    color = Color.White.copy(alpha = 0.78f)
                )
                OrngPillBadge(
                    text = data.peakHourLabel.uppercase(Locale.US),
                    bgColor = theme.accent,
                    contentColor = Color(0xFF111111),
                    useMono = true
                )
            }
            val maxHr = (data.hourlyDistribution.maxOrNull() ?: 1).coerceAtLeast(1)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.Black.copy(alpha = 0.36f))
                    .border(1.5.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 10.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                for (hr in 0 until 24) {
                    val v = data.hourlyDistribution.getOrElse(hr) { 0 }
                    val frac = (v.toFloat() / maxHr.toFloat()).coerceIn(0.08f, 1f)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(frac)
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(if (frac >= 0.72f) theme.accent else theme.accentAlt.copy(alpha = 0.75f))
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("12AM", "6AM", "12PM", "6PM", "11PM").forEach { hrLbl ->
                    Text(hrLbl, style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.sp), color = Color.White.copy(alpha = 0.56f))
                }
            }
        }
    }
}

@Composable
private fun WrappedSongRadarSlide(
    data: BounzeReplayData,
    totalLibraryTracks: Int,
    theme: WrappedSlideTheme,
    wavePhase: Float
) {
    val tokens = LocalOrngTokens.current
    val recentDetections = remember { BounzeSongDetector.recentDetections.take(4) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = theme.kicker,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.2.sp
                ),
                color = theme.accent
            )
            Text(
                text = "Live Song Detection & Vault",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black
                ),
                color = Color.White
            )
        }

        // Animated Concentric Song-Detector Radar Visual
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(168.dp)) {
                val c = Offset(size.width * 0.5f, size.height * 0.5f)
                for (ring in 1..3) {
                    val p = ((wavePhase / (2f * PI.toFloat())) + ring * 0.33f) % 1f
                    drawCircle(
                        color = theme.accent.copy(alpha = (1f - p) * 0.55f),
                        radius = size.minDimension * 0.16f + p * size.minDimension * 0.34f,
                        center = c,
                        style = Stroke(width = 2.4.dp.toPx())
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(theme.accentAlt)
                    .border(2.6.dp, Color(0xFF111111), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(34.dp))
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            WrappedStatPill("SONGS DETECTED", "${data.detectedSongsCount}", theme.accentAlt, Modifier.weight(1f))
            WrappedStatPill("LIBRARY VAULT", "$totalLibraryTracks", theme.accent, Modifier.weight(1f))
        }

        if (recentDetections.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "RECENT RADAR MATCHES",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                    color = Color.White.copy(alpha = 0.72f)
                )
                recentDetections.forEach { det ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.10f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(det.title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(det.artist, style = MaterialTheme.typography.labelSmall, color = theme.accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OrngPillBadge(text = "ID'D", bgColor = theme.accentAlt, contentColor = Color(0xFF111111), useMono = true)
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.09f))
                    .padding(14.dp)
            ) {
                Text(
                    text = "Tap the Song Detector radar in Now Playing, Radio, or TV to identify any song playing around you — every discovery logs right into your Replay!",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.86f)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WrappedShareFinaleSlide(
    data: BounzeReplayData,
    theme: WrappedSlideTheme,
    selectedLayout: ReplayShareLayout,
    isExporting: Boolean,
    onSelectLayout: (ReplayShareLayout) -> Unit,
    onShareIgImage: () -> Unit,
    onShareIgAnimated: () -> Unit,
    onShareGeneric: () -> Unit
) {
    val tokens = LocalOrngTokens.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = theme.kicker,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.2.sp
                ),
                color = theme.accentAlt
            )
            Text(
                text = "Flex Your ${data.yearLabel} Sound",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black
                ),
                color = Color.White
            )
            Text(
                text = "Pick a 1080×1920 editorial layout or export a smooth animated story clip straight to Instagram Stories.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.78f)
            )
        }

        // 4 Selectable Story Layout Chips
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ReplayShareLayout.entries.forEach { layout ->
                val selected = layout == selectedLayout
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) Color(0xFFCCFF00) else Color.White.copy(alpha = 0.12f))
                        .border(2.dp, if (selected) Color(0xFF111111) else Color.White.copy(alpha = 0.24f), RoundedCornerShape(12.dp))
                        .bouncyClick { onSelectLayout(layout) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = layout.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = if (selected) Color(0xFF111111) else Color.White
                    )
                }
            }
        }

        // Editorial Poster Preview Card + Real QR Code + Code-128B Barcode
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF101321))
                .border(2.4.dp, theme.accent, RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OrngPillBadge(text = selectedLayout.tag, bgColor = Color(0xFFFFD84D), contentColor = Color(0xFF111111), useMono = true)
                    Text(
                        text = data.personaTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${data.totalMinutes} MIN · ${data.totalPlays} PLAYS · ${data.uniqueArtists} ARTISTS",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                        color = Color(0xFFCCFF00)
                    )
                }
                RealQrCodeMatrix(
                    payload = "BOUNZE! Replay ${data.yearLabel} | ${data.personaTitle} | ${data.totalMinutes}m",
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    darkColor = Color(0xFF111111),
                    lightColor = Color.White
                )
            }

            RealCode128Barcode(
                payload = "BNZ-REPLAY-${data.yearLabel}",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(RoundedCornerShape(6.dp)),
                barColor = Color(0xFF111111),
                backgroundColor = Color.White,
                maxChars = 18
            )
        }

        // Export Buttons
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            BrutalMechanicalButton(
                onClick = onShareIgImage,
                containerColor = Color(0xFFFF9DE2),
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 13.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isExporting) {
                        BounzeMascotCanvas(mood = BounzyMood.RUNNING, modifier = Modifier.size(22.dp))
                    } else {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = if (isExporting) "EXPORTING STORY…" else "SHARE ${selectedLayout.label} TO IG STORY",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = Color(0xFF111111),
                        maxLines = 1
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BrutalMechanicalButton(
                    onClick = onShareIgAnimated,
                    containerColor = Color(0xFFCCFF00),
                    modifier = Modifier.weight(1.3f),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Movie, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(17.dp))
                        Text(
                            text = "ANIMATED MP4",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = Color(0xFF111111)
                        )
                    }
                }
                BrutalMechanicalButton(
                    onClick = onShareGeneric,
                    containerColor = Color(0xFF7CD4FF),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Text(
                        text = "SHARE SHEET",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = Color(0xFF111111)
                    )
                }
            }
        }
    }
}

@Composable
private fun WrappedStatPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.10f))
            .border(1.5.dp, accent.copy(alpha = 0.72f), RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = tokens.displayFont,
                fontWeight = FontWeight.Black
            ),
            color = accent,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 9.sp
            ),
            color = Color.White.copy(alpha = 0.82f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
