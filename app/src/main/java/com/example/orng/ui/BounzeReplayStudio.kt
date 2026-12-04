package com.example.orng.ui

import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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

        val eventTotalMs = sortedHistory.sumOf { it.durationMs.coerceAtLeast(0L) }
        val playCountTotalMs = tracks.filter { it.playCount > 0 }.sumOf { it.playCount.toLong() * it.durationMs.coerceAtLeast(0L) }
        val totalMs = maxOf(eventTotalMs, playCountTotalMs)
        val totalMinutes = totalMs / 60_000L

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

private data class TcgCardSpec(
    val number: String,
    val rarity: String,
    val stars: String,
    val element: String,
    val frameColor: Color,
    val accentColor: Color,
    val hpText: String,
    val mood: BounzyMood
)

/**
 * Full-Screen Pokémon / Trading-Card Booster Pack Opening "BOUNZE! Replay" Experience:
 * 1. Interactive Foil Booster Pack Rip (swipe across tear strip or tap to rip open + confetti burst!)
 * 2. 8 Holographic 3D-Flipping Collector Cards powered by 100% real listening records
 * 3. Direct Instagram Story Sharing (4 selectable 1080×1920 PNG layouts + Animated 24fps MP4 Story Clip!)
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
    val density = LocalDensity.current.density

    val data = remember(tracks, history) { BounzeReplayAnalyzer.buildReplay(tracks, history) }

    // Stage: PACK_SEALED -> PACK_RIPPING -> CARDS_OPEN
    var packState by remember { mutableStateOf("PACK_SEALED") }
    var tearProgress by remember { mutableFloatStateOf(0f) }
    var burstAlpha by remember { mutableFloatStateOf(0f) }
    var cardIndex by remember { mutableIntStateOf(0) }
    var isCardRevealed by remember { mutableStateOf(false) }
    var selectedShareLayout by remember { mutableStateOf(ReplayShareLayout.HOLO_CARD) }
    var isExporting by remember { mutableStateOf(false) }

    val cardSpecs = remember(data) {
        listOf(
            TcgCardSpec("#001/008", "SECRET HOLO", "★★★★★", "ELECTRIC", Color(0xFFFFD84D), Color(0xFFCCFF00), "HP ${data.totalMinutes.coerceAtLeast(1)}m", BounzyMood.EXCITED_JUMP),
            TcgCardSpec("#002/008", "ULTRA RARE", "★★★★★", "ANTHEM EX", Color(0xFFFF9DE2), Color(0xFFFFD84D), "ATK ${data.topTracks.firstOrNull()?.second ?: 0}×", BounzyMood.DANCING_GROOVE),
            TcgCardSpec("#003/008", "SUPER RARE", "★★★★☆", "TRACK DECK", Color(0xFF7CD4FF), Color(0xFFCCFF00), "DECK ${data.topTracks.size}", BounzyMood.DJ_SCRATCH),
            TcgCardSpec("#004/008", "SUPER RARE", "★★★★☆", "CROWN STAGE", Color(0xFFC7B8FF), Color(0xFFFF9DE2), "CROWN ${data.uniqueArtists}", BounzyMood.SHADES_COOL),
            TcgCardSpec("#005/008", "HOLO RARE", "★★★★☆", "SONIC DNA", Color(0xFF4BE3B0), Color(0xFFFFD84D), "${if (data.avgBpm > 0) "${data.avgBpm} BPM" else "HI-FI"}", BounzyMood.LISTENING_VIBE),
            TcgCardSpec("#006/008", "ULTRA RARE", "★★★★★", "PERSONA EX", Color(0xFFFF9F68), Color(0xFFCCFF00), "HI-RES ${data.losslessPercent}%", BounzyMood.CELEBRATE),
            TcgCardSpec("#007/008", "RARE FOIL", "★★★☆☆", "RADAR VAULT", Color(0xFFCCFF00), Color(0xFF7CD4FF), "VAULT ${tracks.size}", BounzyMood.WINK_GUIDE),
            TcgCardSpec("#008/008", "MASTER EDITION", "★★★★★", "IG STORY", Color(0xFFFFD84D), Color(0xFFFF9DE2), "SHARE PRO", BounzyMood.EXCITED_JUMP)
        )
    }

    val totalCards = cardSpecs.size
    val inf = rememberInfiniteTransition(label = "tcg_holo_inf")
    val holoSweep by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2800, easing = LinearEasing)),
        label = "holo_sweep"
    )
    val floatBob by inf.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(1900, easing = FastOutSlowInEasing)),
        label = "pack_bob"
    )

    // Auto-flip reveal shortly after switching to a new card (user can also tap card to flip anytime)
    LaunchedEffect(packState, cardIndex) {
        if (packState == "CARDS_OPEN") {
            isCardRevealed = false
            delay(260L)
            isCardRevealed = true
            runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
        }
    }

    fun triggerPackRip() {
        if (packState != "PACK_SEALED") return
        packState = "PACK_RIPPING"
        runCatching { view.performHapticFeedback(HapticFeedbackConstants.CONFIRM) }
        scope.launch {
            tearProgress = 1f
            burstAlpha = 1f
            delay(540L)
            packState = "CARDS_OPEN"
            cardIndex = 0
            delay(360L)
            burstAlpha = 0f
        }
    }

    fun shareCurrentCardToIg(layout: ReplayShareLayout, animatedVideo: Boolean, preferIg: Boolean) {
        if (isExporting) return
        isExporting = true
        runCatching { view.performHapticFeedback(HapticFeedbackConstants.CONFIRM) }
        scope.launch {
            val res = if (animatedVideo) {
                BounzeReplayStoryExporter.shareAnimatedClipToInstagramStory(context, data, preferInstagram = preferIg)
            } else {
                BounzeReplayStoryExporter.shareImageToInstagramStory(context, data, layout, cardIndex = cardIndex, preferInstagram = preferIg)
            }
            isExporting = false
            val msg = res.getOrElse { "Share error: ${it.localizedMessage ?: "try again"}" }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val activeSpec = cardSpecs[cardIndex.coerceIn(0, totalCards - 1)]

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0E101C), Color(0xFF1A1432), Color(0xFF101522))
                    )
                )
        ) {
            // Neo-Brutal architectural starburst & confetti ambient backdrop
            Canvas(modifier = Modifier.fillMaxSize()) {
                val grid = 34.dp.toPx()
                var x = 0f
                while (x < size.width) {
                    drawLine(Color.White.copy(alpha = 0.05f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.dp.toPx())
                    x += grid
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(Color.White.copy(alpha = 0.05f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                    y += grid
                }
                rotate(holoSweep * 360f, pivot = Offset(size.width * 0.5f, size.height * 0.45f)) {
                    for (ray in 0 until 12) {
                        val a = ray * (PI / 6.0)
                        val ex = size.width * 0.5f + cos(a).toFloat() * size.maxDimension * 0.7f
                        val ey = size.height * 0.45f + sin(a).toFloat() * size.maxDimension * 0.7f
                        drawLine(
                            color = activeSpec.frameColor.copy(alpha = if (packState == "PACK_RIPPING") 0.30f else 0.07f),
                            start = Offset(size.width * 0.5f, size.height * 0.45f),
                            end = Offset(ex, ey),
                            strokeWidth = if (packState == "PACK_RIPPING") 14.dp.toPx() else 6.dp.toPx()
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = statusTop + 10.dp, bottom = navBottom + 12.dp, start = 14.dp, end = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // TOP BAR: Card Slots + IG Story Quick Share + Close
                Row(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFCCFF00))
                            .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (packState == "CARDS_OPEN") "PACK OPEN · ${activeSpec.number}" else "REPLAY ${data.yearLabel} PACK",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp
                            ),
                            color = Color(0xFF111111),
                            maxLines = 1
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    if (packState == "CARDS_OPEN") {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFFF9DE2))
                                .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                .clickable(enabled = !isExporting) {
                                    shareCurrentCardToIg(selectedShareLayout, animatedVideo = false, preferIg = true)
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "IG Story", tint = Color(0xFF111111), modifier = Modifier.size(14.dp))
                                Text(
                                    text = if (isExporting) "EXPORT…" else "IG STORY",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.sp),
                                    color = Color(0xFF111111)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFFF595E))
                            .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }

                // 8-Card Deck Progress Strip (when pack is opened)
                if (packState == "CARDS_OPEN") {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        for (i in 0 until totalCards) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        when {
                                            i < cardIndex -> Color(0xFFCCFF00)
                                            i == cardIndex -> activeSpec.frameColor
                                            else -> Color.White.copy(alpha = 0.20f)
                                        }
                                    )
                                    .border(1.2.dp, Color(0xFF111111), RoundedCornerShape(4.dp))
                                    .clickable {
                                        cardIndex = i
                                        runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                                    }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // MAIN STAGE: BOOSTER PACK OPENING vs 3D HOLOGRAPHIC TRADING CARD
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = 520.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (packState != "CARDS_OPEN") {
                        BoosterPackOpeningStage(
                            data = data,
                            holoSweep = holoSweep,
                            floatBob = floatBob,
                            tearProgress = tearProgress,
                            isRipping = packState == "PACK_RIPPING",
                            onDragTear = { delta ->
                                tearProgress = (tearProgress + delta).coerceIn(0f, 1f)
                                if (tearProgress >= 0.62f) {
                                    triggerPackRip()
                                }
                            },
                            onTapOpen = { triggerPackRip() }
                        )
                    } else {
                        AnimatedContent(
                            targetState = cardIndex,
                            transitionSpec = {
                                val dir = if (targetState >= initialState) 1 else -1
                                (slideInHorizontally(tween(300)) { it * dir / 2 } + fadeIn(tween(240)) + scaleIn(initialScale = 0.92f)) togetherWith
                                    (slideOutHorizontally(tween(240)) { -it * dir / 2 } + fadeOut(tween(180)))
                            },
                            label = "tcg_card_switch"
                        ) { idx ->
                            val spec = cardSpecs[idx.coerceIn(0, totalCards - 1)]
                            val flipAngle by animateFloatAsState(
                                targetValue = if (isCardRevealed) 0f else 180f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessLow
                                ),
                                label = "card_flip_angle"
                            )
                            val showingFront = flipAngle < 90f

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        rotationY = flipAngle
                                        cameraDistance = 14f * density
                                    }
                                    .clickable {
                                        isCardRevealed = !isCardRevealed
                                        runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (!showingFront) {
                                    // Back of Holographic TCG Card (mirrored back so it reads right-side up)
                                    Box(modifier = Modifier.graphicsLayer { rotationY = 180f }) {
                                        BounzeTcgCardBack(
                                            spec = spec,
                                            holoSweep = holoSweep,
                                            yearLabel = data.yearLabel
                                        )
                                    }
                                } else {
                                    BounzeTcgCardFront(
                                        spec = spec,
                                        holoSweep = holoSweep,
                                        cardIndex = idx,
                                        data = data,
                                        totalLibraryTracks = tracks.size,
                                        selectedShareLayout = selectedShareLayout,
                                        isExporting = isExporting,
                                        onSelectShareLayout = { selectedShareLayout = it },
                                        onPlayTrack = onPlayTrack,
                                        onShareIgImage = { shareCurrentCardToIg(selectedShareLayout, animatedVideo = false, preferIg = true) },
                                        onShareIgAnimated = { shareCurrentCardToIg(selectedShareLayout, animatedVideo = true, preferIg = true) },
                                        onShareGeneric = { shareCurrentCardToIg(selectedShareLayout, animatedVideo = false, preferIg = false) }
                                    )
                                }
                            }
                        }
                    }
                }

                // BOTTOM DECK NAVIGATION (when cards are open)
                if (packState == "CARDS_OPEN") {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BrutalMechanicalButton(
                            onClick = {
                                if (cardIndex > 0) {
                                    cardIndex--
                                    runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                                } else {
                                    packState = "PACK_SEALED"
                                    tearProgress = 0f
                                }
                            },
                            containerColor = Color(0xFF232638),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(
                                    if (cardIndex == 0) Icons.Rounded.Refresh else Icons.Rounded.ChevronLeft,
                                    contentDescription = "Prev",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (cardIndex == 0) "PACK" else "PREV",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = Color.White
                                )
                            }
                        }

                        BrutalMechanicalButton(
                            onClick = {
                                isCardRevealed = !isCardRevealed
                                runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                            },
                            containerColor = Color(0xFF7CD4FF),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 10.dp)
                        ) {
                            Text(
                                text = if (isCardRevealed) "FLIP CARD" else "REVEAL CARD",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = Color(0xFF111111)
                            )
                        }

                        BrutalMechanicalButton(
                            onClick = {
                                if (cardIndex < totalCards - 1) {
                                    cardIndex++
                                    runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                                } else {
                                    shareCurrentCardToIg(selectedShareLayout, animatedVideo = false, preferIg = true)
                                }
                            },
                            containerColor = Color(0xFFCCFF00),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (cardIndex < totalCards - 1) "NEXT CARD" else "IG STORY",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = Color(0xFF111111)
                                )
                                Icon(
                                    if (cardIndex < totalCards - 1) Icons.Rounded.ChevronRight else Icons.Rounded.Share,
                                    contentDescription = "Next",
                                    tint = Color(0xFF111111),
                                    modifier = Modifier.size(18.dp)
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
private fun BoosterPackOpeningStage(
    data: BounzeReplayData,
    holoSweep: Float,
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
        targetValue = if (isRipping) 1.07f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "pack_scale"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "BOUNZE! COLLECTOR BOOSTER PACK",
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.6.sp
            ),
            color = Color(0xFFCCFF00),
            textAlign = TextAlign.Center
        )

        // Foil Booster Pack Silhouette
        Box(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .fillMaxWidth(0.84f)
                .height(430.dp)
                .offset(y = floatBob.dp)
                .graphicsLayer {
                    scaleX = packScale
                    scaleY = packScale
                }
                .clickable(onClick = onTapOpen)
        ) {
            // Hard brutal drop shadow
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset(x = 8.dp, y = 8.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF000000))
            )

            // Main Foil Pack Body
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFFFFD84D),
                                Color(0xFFCCFF00),
                                Color(0xFF7CD4FF),
                                Color(0xFFFF9DE2),
                                Color(0xFFFFD84D)
                            ),
                            start = Offset(-200f + holoSweep * 900f, 0f),
                            end = Offset(400f + holoSweep * 900f, 1100f)
                        )
                    )
                    .border(3.5.dp, Color(0xFF111111), RoundedCornerShape(22.dp))
            ) {
                // Interactive Rip-Open Top Foil Strip
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .offset(y = lidOffsetY.dp)
                        .background(Color(0xFF14151F))
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures { _, dragAmount ->
                                if (dragAmount > 0f) {
                                    onDragTear(dragAmount / 240f)
                                }
                            }
                        }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Crimp ridges
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cols = 22
                        val step = size.width / cols
                        for (i in 0 until cols) {
                            drawLine(
                                color = Color.White.copy(alpha = 0.14f),
                                start = Offset(i * step, 0f),
                                end = Offset(i * step, 14.dp.toPx()),
                                strokeWidth = 2.dp.toPx()
                            )
                        }
                        // Dashed tear line
                        drawLine(
                            color = Color(0xFFCCFF00),
                            start = Offset(0f, size.height - 2.dp.toPx()),
                            end = Offset(size.width * tearProgress.coerceAtLeast(0.15f), size.height - 2.dp.toPx()),
                            strokeWidth = 3.dp.toPx()
                        )
                    }
                    Text(
                        text = if (isRipping) "⚡ RIPPING FOIL… ⚡" else "✂ SLIDE OR TAP TO RIP PACK ➔",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp
                        ),
                        color = Color(0xFFCCFF00),
                        maxLines = 1
                    )
                }

                // Pack Front Artwork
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OrngPillBadge(text = "SET ${data.yearLabel}", bgColor = Color(0xFF111111), contentColor = Color(0xFFCCFF00), useMono = true)
                        OrngPillBadge(text = "8 HOLO CARDS", bgColor = Color(0xFFFF595E), contentColor = Color.White, useMono = true)
                    }

                    // Emblem Circle with Bounzy Mascot
                    Box(
                        modifier = Modifier
                            .size(168.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF14151F))
                            .border(4.dp, Color(0xFF111111), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        BounzeMascotCanvas(
                            mood = if (isRipping) BounzyMood.EXCITED_JUMP else BounzyMood.SHADES_COOL,
                            accentColor = Color(0xFFFFD84D),
                            secondaryColor = Color(0xFFCCFF00),
                            modifier = Modifier.size(132.dp)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "BOUNZE! REPLAY",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = Color(0xFF111111),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "${data.totalMinutes} REAL MIN · ${data.totalPlays} PLAYS",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = Color(0xFF111111)
                        )
                    }
                }

                // Bottom Foil Crimp
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .background(Color(0xFF14151F)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "GUARANTEED 1 SECRET HOLO · 100% REAL STATS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 8.5.sp
                        ),
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }
        }

        BrutalMechanicalButton(
            onClick = onTapOpen,
            containerColor = Color(0xFFCCFF00),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                Text(
                    text = "OPEN MY ${data.yearLabel} PACK",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = Color(0xFF111111)
                )
            }
        }
    }
}

@Composable
private fun BounzeTcgCardBack(
    spec: TcgCardSpec,
    holoSweep: Float,
    yearLabel: String
) {
    val tokens = LocalOrngTokens.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.95f)
            .clip(RoundedCornerShape(26.dp))
            .background(Color(0xFF141522))
            .border(5.dp, spec.frameColor, RoundedCornerShape(26.dp))
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF1A1D33), Color(0xFF2B1C48), Color(0xFF141522)),
                        start = Offset(holoSweep * 400f, 0f),
                        end = Offset(400f + holoSweep * 400f, 900f)
                    )
                )
                .border(2.5.dp, Color(0xFFCCFF00), RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                BounzeMascotCanvas(
                    mood = BounzyMood.CELEBRATE,
                    accentColor = spec.frameColor,
                    secondaryColor = Color(0xFFCCFF00),
                    modifier = Modifier.size(110.dp)
                )
                Text(
                    text = "BOUNZE! TCG $yearLabel",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = Color(0xFFCCFF00)
                )
                OrngPillBadge(
                    text = "TAP TO REVEAL ${spec.number}",
                    bgColor = spec.frameColor,
                    contentColor = Color(0xFF111111),
                    useMono = true
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BounzeTcgCardFront(
    spec: TcgCardSpec,
    holoSweep: Float,
    cardIndex: Int,
    data: BounzeReplayData,
    totalLibraryTracks: Int,
    selectedShareLayout: ReplayShareLayout,
    isExporting: Boolean,
    onSelectShareLayout: (ReplayShareLayout) -> Unit,
    onPlayTrack: (TrackEntity) -> Unit,
    onShareIgImage: () -> Unit,
    onShareIgAnimated: () -> Unit,
    onShareGeneric: () -> Unit
) {
    val tokens = LocalOrngTokens.current

    // Outer Holographic Foil Border Frame (Pokémon TCG Collector Aesthetic)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.97f)
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        spec.frameColor,
                        Color(0xFFFFFDF5),
                        spec.accentColor,
                        spec.frameColor
                    ),
                    start = Offset(-180f + holoSweep * 800f, 0f),
                    end = Offset(320f + holoSweep * 800f, 900f)
                )
            )
            .border(4.dp, Color(0xFF111111), RoundedCornerShape(26.dp))
            .padding(11.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFFFFFDF6))
                .border(2.5.dp, Color(0xFF111111), RoundedCornerShape(18.dp))
                .padding(14.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Card Header: Rarity + Element + HP
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OrngPillBadge(text = spec.element, bgColor = Color(0xFF111111), contentColor = Color(0xFFCCFF00), useMono = true)
                    Text(
                        text = spec.stars,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 11.sp),
                        color = Color(0xFFD97706)
                    )
                }
                Text(
                    text = spec.hpText,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = Color(0xFFD90429)
                )
            }

            // Card Content By Index (0..7)
            when (cardIndex) {
                0 -> TcgCardMinutesContent(data = data, spec = spec)
                1 -> TcgCardAnthemContent(data = data, spec = spec, onPlayTrack = onPlayTrack)
                2 -> TcgCardTopTracksContent(data = data, onPlayTrack = onPlayTrack)
                3 -> TcgCardTopArtistsContent(data = data)
                4 -> TcgCardAudioDnaContent(data = data)
                5 -> TcgCardPersonaClockContent(data = data, spec = spec)
                6 -> TcgCardRadarVaultContent(data = data, totalLibraryTracks = totalLibraryTracks)
                else -> TcgCardShareStudioContent(
                    data = data,
                    selectedLayout = selectedShareLayout,
                    isExporting = isExporting,
                    onSelectLayout = onSelectShareLayout,
                    onShareIgImage = onShareIgImage,
                    onShareIgAnimated = onShareIgAnimated,
                    onShareGeneric = onShareGeneric
                )
            }

            Spacer(modifier = Modifier.weight(1f, fill = false))

            // Collector Footer Strip with Real Scannable Code-128B Barcode
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFF3F0E6))
                    .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${spec.rarity} · ${spec.number}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                        color = Color(0xFF111111),
                        maxLines = 1
                    )
                    Text(
                        text = "BOUNZE! ${data.yearLabel} EDITION",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 8.5.sp),
                        color = Color(0xFF4A4F66),
                        maxLines = 1
                    )
                }
                RealCode128Barcode(
                    payload = "BNZ-${data.yearLabel}-C0${cardIndex + 1}",
                    modifier = Modifier
                        .width(126.dp)
                        .height(30.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .border(1.dp, Color(0xFF111111), RoundedCornerShape(4.dp)),
                    barColor = Color(0xFF111111),
                    backgroundColor = Color.White,
                    maxChars = 16
                )
            }
        }
    }
}

@Composable
private fun TcgCardMinutesContent(data: BounzeReplayData, spec: TcgCardSpec) {
    val tokens = LocalOrngTokens.current
    val animMin = remember { Animatable(0f) }
    LaunchedEffect(data.totalMinutes) {
        animMin.animateTo(data.totalMinutes.toFloat(), tween(950, easing = FastOutSlowInEasing))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF141522))
            .border(2.5.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BounzeMascotCanvas(mood = spec.mood, accentColor = spec.frameColor, secondaryColor = Color(0xFFCCFF00), modifier = Modifier.size(94.dp))
            Text(
                text = "${animMin.value.roundToInt()}",
                style = MaterialTheme.typography.displayLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black, fontSize = 62.sp),
                color = Color(0xFFCCFF00)
            )
            Text(
                text = "REAL MINUTES LISTENED IN ${data.yearLabel}",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                color = Color.White,
                textAlign = TextAlign.Center
            )
        }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TcgMiniStatBox("PLAYS", "${data.totalPlays}", Color(0xFFFFD84D), Modifier.weight(1f))
        TcgMiniStatBox("ARTISTS", "${data.uniqueArtists}", Color(0xFFFF9DE2), Modifier.weight(1f))
        TcgMiniStatBox("TRACKS", "${data.uniqueTracks}", Color(0xFF7CD4FF), Modifier.weight(1f))
    }

    Text(
        text = "ABILITY // ${data.personaTitle}: ${data.personaTagline}",
        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
        color = Color(0xFF232635)
    )
}

@Composable
private fun TcgCardAnthemContent(data: BounzeReplayData, spec: TcgCardSpec, onPlayTrack: (TrackEntity) -> Unit) {
    val tokens = LocalOrngTokens.current
    val top = data.topTracks.firstOrNull()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF141522))
            .border(2.5.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        if (top == null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BounzeMascotCanvas(mood = spec.mood, accentColor = spec.frameColor, secondaryColor = Color(0xFFCCFF00), modifier = Modifier.size(104.dp))
                Text("NO #1 ANTHEM YET", style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color.White)
                Text("Play songs in BOUNZE! to mint your #1 Ultra Rare Anthem card.", style = MaterialTheme.typography.bodySmall, color = Color(0xFFCBD5E1), textAlign = TextAlign.Center)
            }
        } else {
            val (track, count) = top
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(164.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF232638))
                        .border(3.dp, Color(0xFFCCFF00), RoundedCornerShape(16.dp))
                ) {
                    if (track.artUri != null) {
                        AsyncImage(model = track.artUri, contentDescription = track.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    } else {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            BounzeMascotCanvas(mood = BounzyMood.DANCING_GROOVE, modifier = Modifier.size(110.dp))
                        }
                    }
                }
                Text(
                    text = track.title.uppercase(Locale.US),
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${track.artist} · $count PLAYS",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                    color = Color(0xFFFF9DE2),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                BrutalMechanicalButton(
                    onClick = { onPlayTrack(track) },
                    containerColor = Color(0xFFCCFF00),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                        Text("SPIN ANTHEM", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                    }
                }
            }
        }
    }
}

@Composable
private fun TcgCardTopTracksContent(data: BounzeReplayData, onPlayTrack: (TrackEntity) -> Unit) {
    val tokens = LocalOrngTokens.current
    Text(
        text = "TOP 5 COLLECTOR DECK",
        style = MaterialTheme.typography.titleLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
        color = Color(0xFF111111)
    )
    if (data.topTracks.isEmpty()) {
        Text("Play tracks to populate your Top 5 Deck.", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF4A4F66))
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            data.topTracks.forEachIndexed { idx, (tr, cnt) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (idx == 0) Color(0xFFCCFF00) else Color(0xFFF6F4EC))
                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                        .clickable { onPlayTrack(tr) }
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Text(
                        text = "0${idx + 1}",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = Color(0xFF111111)
                    )
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF14151F))
                            .border(1.5.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                    ) {
                        if (tr.artUri != null) {
                            AsyncImage(model = tr.artUri, contentDescription = tr.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(tr.artist, style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = Color(0xFF3F4354), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OrngPillBadge(text = "${cnt}×", bgColor = Color(0xFF111111), contentColor = Color(0xFFCCFF00), useMono = true)
                }
            }
        }
    }
}

@Composable
private fun TcgCardTopArtistsContent(data: BounzeReplayData) {
    val tokens = LocalOrngTokens.current
    Text(
        text = "HEADLINER ARTISTS",
        style = MaterialTheme.typography.titleLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
        color = Color(0xFF111111)
    )
    val maxCnt = (data.topArtists.firstOrNull()?.second ?: 1).coerceAtLeast(1)
    val barColors = listOf(Color(0xFFCCFF00), Color(0xFFFF9DE2), Color(0xFF7CD4FF), Color(0xFFFFD84D), Color(0xFFC7B8FF))
    if (data.topArtists.isEmpty()) {
        Text("Listen to more artists to reveal your Hall of Fame.", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF4A4F66))
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            data.topArtists.forEachIndexed { idx, (artist, cnt) ->
                val frac = (cnt.toFloat() / maxCnt.toFloat()).coerceIn(0.14f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("0${idx + 1}. $artist", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text("$cnt plays", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(Color(0xFFE5E2D8))
                            .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(7.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(frac)
                                .background(barColors[idx % barColors.size])
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TcgCardAudioDnaContent(data: BounzeReplayData) {
    val tokens = LocalOrngTokens.current
    Text(
        text = "SONIC DNA & FIDELITY",
        style = MaterialTheme.typography.titleLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
        color = Color(0xFF111111)
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TcgMiniStatBox("AVG BPM", if (data.avgBpm > 0) "${data.avgBpm}" else "—", Color(0xFFCCFF00), Modifier.weight(1f))
        TcgMiniStatBox("HI-RES %", "${data.losslessPercent}%", Color(0xFF7CD4FF), Modifier.weight(1f))
    }
    Text(
        text = "TOP GENRE TYPES",
        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
        color = Color(0xFF4A4F66)
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val genres = data.topGenres.ifEmpty { listOf("Hi-Fi Audio" to 1) }
        val colors = listOf(Color(0xFFFFD84D), Color(0xFFFF9DE2), Color(0xFF7CD4FF), Color(0xFF4BE3B0), Color(0xFFC7B8FF))
        genres.forEachIndexed { i, (g, cnt) ->
            OrngPillBadge(text = "${g.uppercase(Locale.US)} · ${cnt}×", bgColor = colors[i % colors.size], contentColor = Color(0xFF111111), useMono = true)
        }
    }
}

@Composable
private fun TcgCardPersonaClockContent(data: BounzeReplayData, spec: TcgCardSpec) {
    val tokens = LocalOrngTokens.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF141522))
            .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BounzeMascotCanvas(mood = spec.mood, accentColor = spec.frameColor, secondaryColor = Color(0xFFCCFF00), modifier = Modifier.size(62.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("LISTENER PERSONA", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = Color(0xFFCCFF00))
                    Text(data.personaTitle, style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color.White)
                }
            }
            Text(data.personaTagline, style = MaterialTheme.typography.bodySmall, color = Color(0xFFE2E8F0))
        }
    }

    // Real 24-hour listening distribution chart
    Text(
        text = "24-HOUR CLOCK · PEAK ${data.peakHourLabel.uppercase(Locale.US)}",
        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
        color = Color(0xFF111111)
    )
    val maxHr = (data.hourlyDistribution.maxOrNull() ?: 1).coerceAtLeast(1)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(74.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF141522))
            .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        for (hr in 0 until 24) {
            val v = data.hourlyDistribution.getOrElse(hr) { 0 }
            val frac = (v.toFloat() / maxHr.toFloat()).coerceIn(0.08f, 1f)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(frac)
                    .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                    .background(if (frac >= 0.7f) Color(0xFFCCFF00) else Color(0xFF7CD4FF))
            )
        }
    }
}

@Composable
private fun TcgCardRadarVaultContent(data: BounzeReplayData, totalLibraryTracks: Int) {
    val tokens = LocalOrngTokens.current
    Text(
        text = "SONG RADAR & VAULT",
        style = MaterialTheme.typography.titleLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
        color = Color(0xFF111111)
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TcgMiniStatBox("RADAR IDs", "${data.detectedSongsCount}", Color(0xFFCCFF00), Modifier.weight(1f))
        TcgMiniStatBox("VAULT SIZE", "$totalLibraryTracks", Color(0xFFFF9DE2), Modifier.weight(1f))
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF141522))
            .border(2.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BounzeMascotCanvas(mood = BounzyMood.LISTENING_VIBE, accentColor = Color(0xFF7CD4FF), secondaryColor = Color(0xFFCCFF00), modifier = Modifier.size(76.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("REAL ACOUSTIC ARCHIVE", style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFFCCFF00))
                Text(
                    "Every single minute, spin, and detected track on these collector cards is measured directly from your real listening history.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFE2E8F0)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TcgCardShareStudioContent(
    data: BounzeReplayData,
    selectedLayout: ReplayShareLayout,
    isExporting: Boolean,
    onSelectLayout: (ReplayShareLayout) -> Unit,
    onShareIgImage: () -> Unit,
    onShareIgAnimated: () -> Unit,
    onShareGeneric: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Text(
        text = "IG STORY EXPORT STUDIO",
        style = MaterialTheme.typography.titleLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
        color = Color(0xFF111111)
    )
    Text(
        text = "Choose a 1080×1920 layout or export an animated 4-card story clip directly to Instagram Stories!",
        style = MaterialTheme.typography.bodySmall,
        color = Color(0xFF3F4354)
    )

    // 4 Selectable Story Layout Chips
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ReplayShareLayout.entries.forEach { layout ->
            val selected = layout == selectedLayout
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) Color(0xFFCCFF00) else Color(0xFFF0EDE3))
                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                    .clickable { onSelectLayout(layout) }
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Text(
                    text = layout.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                    color = Color(0xFF111111)
                )
            }
        }
    }

    // Live Mini Preview + Real QR Code
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF141522))
            .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            OrngPillBadge(text = selectedLayout.tag, bgColor = Color(0xFFFFD84D), contentColor = Color(0xFF111111), useMono = true)
            Text(data.personaTitle, style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${data.totalMinutes} MIN · ${data.totalPlays} PLAYS", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = Color(0xFFCCFF00))
            Text("Scan QR for real Replay stats!", style = MaterialTheme.typography.labelSmall, color = Color(0xFFCBD5E1))
        }
        RealQrCodeMatrix(
            payload = "BOUNZE! Replay ${data.yearLabel} | ${data.personaTitle} | ${data.totalMinutes}m",
            modifier = Modifier.size(68.dp),
            darkColor = Color(0xFF111111),
            lightColor = Color.White
        )
    }

    // Export Action Buttons
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BrutalMechanicalButton(
            onClick = onShareIgImage,
            containerColor = Color(0xFFFF9DE2),
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 11.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isExporting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color(0xFF111111))
                } else {
                    Icon(Icons.Rounded.Share, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                }
                Text(
                    text = "SHARE ${selectedLayout.label} TO IG STORY",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                    color = Color(0xFF111111)
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BrutalMechanicalButton(
                onClick = onShareIgAnimated,
                containerColor = Color(0xFFCCFF00),
                modifier = Modifier.weight(1.3f),
                contentPadding = PaddingValues(vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(Icons.Rounded.Movie, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                    Text(
                        text = "ANIMATED CLIP",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = Color(0xFF111111)
                    )
                }
            }
            BrutalMechanicalButton(
                onClick = onShareGeneric,
                containerColor = Color(0xFF7CD4FF),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 10.dp)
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

@Composable
private fun TcgMiniStatBox(label: String, value: String, bg: Color, modifier: Modifier = Modifier) {
    val tokens = LocalOrngTokens.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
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
