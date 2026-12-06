package com.example.orng.ui

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.data.ListeningEventEntity
import com.example.orng.data.TrackEntity
import com.example.ui.theme.LocalOrngTokens
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ListeningAnalyticsDashboard(
    tracks: List<TrackEntity>,
    listeningEvents: List<ListeningEventEntity>,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    var rangeMode by remember { mutableStateOf("YEARLY") } // YEARLY, MONTHLY
    var inspectedBarIdx by remember(rangeMode) { mutableIntStateOf(-1) }
    var selectedHeatmapIdx by remember { mutableIntStateOf(27) }

    val totalMinutes = remember(listeningEvents, tracks) {
        val fromEvents = listeningEvents.sumOf { it.durationMs.coerceAtLeast(0L) } / 60_000L
        val fromPlays = tracks.filter { it.playCount > 0 }.sumOf { it.playCount.toLong() * it.durationMs.coerceAtLeast(0L) } / 60_000L
        maxOf(fromEvents, fromPlays)
    }
    val totalHours = totalMinutes / 60L
    val remMinutes = totalMinutes % 60L
    val totalPlays = remember(listeningEvents, tracks) {
        // Count real distinct listening sessions (not 10s chunks!)
        var sessions = 0
        var prevId: String? = null
        var prevTs = 0L
        listeningEvents.sortedBy { it.timestamp }.forEach { ev ->
            if (ev.trackId != prevId || ev.timestamp - prevTs > 90_000L) sessions++
            prevId = ev.trackId
            prevTs = ev.timestamp
        }
        maxOf(sessions, tracks.sumOf { it.playCount })
    }
    val uniqueDays = remember(listeningEvents) {
        listeningEvents.map { it.dayKey }.distinct().size
    }
    val hiResCount = remember(tracks) { tracks.count { it.isHiRes } }
    val hiResPercent = remember(tracks, hiResCount) {
        if (tracks.isEmpty()) 0 else (hiResCount * 100) / tracks.size
    }
    val avgBpm = remember(tracks) {
        val valid = tracks.map { it.bpm }.filter { it in 40..220 }
        if (valid.isEmpty()) 112 else valid.average().roundToInt()
    }

    val currentStreak = remember(listeningEvents) {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val activeSet = listeningEvents.map { it.dayKey }.toSet()
        if (activeSet.isEmpty()) 0
        else {
            val cal = Calendar.getInstance()
            if (!activeSet.contains(sdf.format(cal.time))) {
                cal.add(Calendar.DAY_OF_YEAR, -1)
            }
            var streak = 0
            while (activeSet.contains(sdf.format(cal.time))) {
                streak++
                cal.add(Calendar.DAY_OF_YEAR, -1)
            }
            streak
        }
    }

    val yearlySeries = remember(listeningEvents, tracks) {
        val monthNames = listOf("JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC")
        val cal = Calendar.getInstance()
        val currentYear = cal.get(Calendar.YEAR)
        val bucketsMs = LongArray(12)
        listeningEvents.forEach { ev ->
            cal.timeInMillis = ev.timestamp
            if (cal.get(Calendar.YEAR) == currentYear) {
                val m = cal.get(Calendar.MONTH).coerceIn(0, 11)
                bucketsMs[m] += ev.durationMs.coerceAtLeast(0L)
            }
        }
        val buckets = IntArray(12) { idx -> (bucketsMs[idx] / 60_000L).toInt() }
        tracks.filter { it.lastPlayedAt > 0L && it.playCount > 0 }.forEach { tr ->
            cal.timeInMillis = tr.lastPlayedAt
            if (cal.get(Calendar.YEAR) == currentYear) {
                val m = cal.get(Calendar.MONTH).coerceIn(0, 11)
                if (buckets[m] == 0) {
                    buckets[m] += ((tr.playCount * tr.durationMs.coerceAtLeast(0L)) / 60_000L).toInt()
                }
            }
        }
        monthNames.mapIndexed { idx, label -> label to buckets[idx] }
    }

    val monthlySeries = remember(listeningEvents) {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayFmt = SimpleDateFormat("dd", Locale.US)
        val byDay = listeningEvents.groupBy { it.dayKey }
            .mapValues { (_, list) ->
                (list.sumOf { it.durationMs } / 60_000L).toInt().coerceAtLeast(if (list.isNotEmpty()) 1 else 0)
            }
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -29)
        List(30) {
            val d = cal.time
            val key = sdf.format(d)
            val label = dayFmt.format(d)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            Triple(label, byDay[key] ?: 0, key)
        }
    }

    val activeChartData = remember(rangeMode, yearlySeries, monthlySeries) {
        if (rangeMode == "YEARLY") yearlySeries
        else monthlySeries.map { it.first to it.second }
    }

    val topTracks = remember(tracks) {
        tracks.filter { it.playCount > 0 }.sortedWith(compareByDescending<TrackEntity> { it.playCount }.thenByDescending { it.rating }).take(6)
    }
    val topArtists = remember(tracks) {
        tracks.filter { it.playCount > 0 }
            .groupBy { it.artist.ifBlank { "Unknown Artist" } }
            .map { (artist, list) -> Triple(artist, list.sumOf { it.playCount }, list.size) }
            .sortedByDescending { it.second }
            .take(5)
    }
    val topGenres = remember(tracks) {
        tracks.filter { it.playCount > 0 }
            .groupBy { it.genre.ifBlank { "Music" } }
            .mapValues { (_, list) -> list.sumOf { it.playCount } }
            .entries.sortedByDescending { it.value }
            .take(6)
    }
    val codecCounts = remember(tracks) {
        tracks.groupBy { it.codec.ifBlank { "AUDIO" }.uppercase(Locale.US) }
            .mapValues { it.value.size }
            .entries.sortedByDescending { it.value }
    }

    val soundDna = remember(hiResPercent, avgBpm, currentStreak, topGenres) {
        when {
            hiResPercent >= 50 -> Triple("HI-RES ARCHIVIST", "$hiResPercent% of your vault is lossless Hi-Res audio.", Color(0xFFCCFF00))
            avgBpm >= 124 -> Triple("HIGH-BPM SPRINTER", "High-energy rotation averaging $avgBpm BPM.", Color(0xFFFF9DE2))
            currentStreak >= 3 -> Triple("DAILY VINYL RITUAL", "$currentStreak consecutive days of active listening.", Color(0xFFFFD84D))
            else -> Triple("CURATED SOUND EXPLORER", "Balanced rotation across ${topGenres.size.coerceAtLeast(1)} genres · $avgBpm BPM avg.", Color(0xFF7CD4FF))
        }
    }

    var showReplayStory by remember { mutableStateOf(false) }
    val scheduledReplayToday = remember { BounzeReplayAutoPopupScheduler.resolveScheduledReplayForToday() }
    val replayCardBg = when (scheduledReplayToday.period) {
        ReplayPeriod.WEEKLY -> Color(0xFFCCFF00)
        ReplayPeriod.MONTHLY -> Color(0xFFFF8A3D)
        ReplayPeriod.QUARTERLY -> Color(0xFF5C9BFF)
        ReplayPeriod.YEARLY, ReplayPeriod.ALL_TIME -> Color(0xFFFFD23F)
    }

    val analyticsIsTablet = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 640
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 1040.dp)
            .brutalElasticOverscroll()
            .testTag("listening_analytics_dashboard"),
        contentPadding = PaddingValues(
            start = if (analyticsIsTablet) 24.dp else 14.dp,
            end = if (analyticsIsTablet) 24.dp else 14.dp,
            top = 10.dp,
            bottom = 156.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 0. Auto-Scheduled Date-Driven BOUNZE! Replay Launcher Card
        item {
            Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 4.dp, y = 4.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF111111))
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(replayCardBg)
                        .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(18.dp))
                        .bouncyClick { showReplayStory = true }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BounzeMascotCanvas(
                        mood = when (scheduledReplayToday.period) {
                            ReplayPeriod.WEEKLY -> BounzyMood.UPBEAT_PARTY_JUMP
                            ReplayPeriod.MONTHLY -> BounzyMood.DJ_SCRATCH
                            ReplayPeriod.QUARTERLY -> BounzyMood.STAR_GAZER
                            ReplayPeriod.YEARLY, ReplayPeriod.ALL_TIME -> BounzyMood.CROWN_CHAMPION
                        },
                        accentColor = Color(0xFFFFFBF0),
                        secondaryColor = Color(0xFFFF9DE2),
                        modifier = Modifier.size(54.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "YOUR ${scheduledReplayToday.period.label} REPLAY",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = Color(0xFF111111)
                        )
                        Text(
                            text = "8 animated story slides · Top Songs, Artists, Audio DNA & Poster",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF1E293B)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF111111))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "PLAY",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color(0xFFCCFF00)
                            )
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = Color(0xFFCCFF00),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // 1. Hero Sound DNA & Range Switcher
        item {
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
                        .background(Color(0xFF14151D))
                        .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            OrngPillBadge(
                                text = "SOUND DNA",
                                bgColor = soundDna.third,
                                contentColor = Color(0xFF111111),
                                useMono = true
                            )
                            Text(
                                text = soundDna.first,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.6.sp
                                ),
                                color = Color.White
                            )
                            Text(
                                text = soundDna.second,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFCBD5E1)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(soundDna.third),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.AutoGraph, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(22.dp))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("YEARLY" to "12-MONTH TREND", "MONTHLY" to "30-DAY PULSE").forEach { (key, title) ->
                            val selected = rangeMode == key
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) Color(0xFFCCFF00) else Color(0xFF232533))
                                    .border(2.dp, if (selected) Color(0xFF111111) else Color(0xFF3E4255), RoundedCornerShape(10.dp))
                                    .bouncyClick { rangeMode = key }
                                    .padding(vertical = 10.dp, horizontal = 8.dp)
                                    .testTag("analytics_range_${key.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = if (selected) Color(0xFF111111) else Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Native Interactive Neo-Brutalist Bar + Trendline Chart (Zero WebView)
        item {
            val chartColors = remember {
                listOf(Color(0xFFCCFF00), Color(0xFFFFD84D), Color(0xFF6EF2A3), Color(0xFFFF9DE2), Color(0xFF7CD4FF), Color(0xFFFF785A))
            }
            val selectedEntry = activeChartData.getOrNull(inspectedBarIdx)
            val maxVal = (activeChartData.maxOfOrNull { it.second } ?: 10).coerceAtLeast(10)

            Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 4.dp, y = 4.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(tokens.palette.ink)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(tokens.palette.surface)
                        .border(2.6.dp, tokens.palette.ink, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OrngPillBadge(
                            text = if (rangeMode == "YEARLY") "YEARLY MINUTES" else "30-DAY PULSE",
                            bgColor = Color(0xFFCCFF00),
                            contentColor = Color(0xFF111111),
                            useMono = true
                        )
                        OrngPillBadge(
                            text = if (selectedEntry != null) "${selectedEntry.first} · ${selectedEntry.second} MIN" else "TAP BAR TO INSPECT",
                            bgColor = Color(0xFF111111),
                            contentColor = Color(0xFFCCFF00),
                            useMono = true
                        )
                    }

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(196.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (tokens.palette.isDark) Color(0xFF111219) else Color(0xFFFFFDF7))
                            .border(2.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
                            .pointerInput(activeChartData) {
                                detectTapGestures { pos ->
                                    if (activeChartData.isNotEmpty()) {
                                        val idx = ((pos.x / size.width.coerceAtLeast(1)) * activeChartData.size)
                                            .toInt()
                                            .coerceIn(0, activeChartData.lastIndex)
                                        inspectedBarIdx = idx
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    }
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 14.dp)
                    ) {
                        val ink = tokens.palette.ink
                        val count = activeChartData.size.coerceAtLeast(1)
                        val step = size.width / count
                        val barW = (step * 0.66f).coerceAtLeast(4.dp.toPx())
                        val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)

                        // Horizontal dashed gridlines
                        for (g in 0..3) {
                            val gy = size.height * (g / 3f)
                            drawLine(
                                color = ink.copy(alpha = 0.16f),
                                start = Offset(0f, gy),
                                end = Offset(size.width, gy),
                                strokeWidth = 1.2.dp.toPx(),
                                pathEffect = dash
                            )
                        }

                        val trendPath = Path()
                        activeChartData.forEachIndexed { idx, (_, value) ->
                            val frac = (value.toFloat() / maxVal).coerceIn(0f, 1f)
                            val h = (size.height * frac).coerceAtLeast(4.dp.toPx())
                            val x = idx * step + (step - barW) * 0.5f
                            val y = size.height - h
                            val isSelected = idx == inspectedBarIdx
                            val fillCol = if (isSelected) Color(0xFF111111) else chartColors[idx % chartColors.size]

                            // Hard offset shadow
                            drawRoundRect(
                                color = ink,
                                topLeft = Offset(x + 2.dp.toPx(), y + 2.dp.toPx()),
                                size = Size(barW, h),
                                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                            )
                            // Main bar
                            drawRoundRect(
                                color = fillCol,
                                topLeft = Offset(x, y),
                                size = Size(barW, h),
                                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                            )
                            drawRoundRect(
                                color = if (isSelected) Color(0xFFCCFF00) else ink,
                                topLeft = Offset(x, y),
                                size = Size(barW, h),
                                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                                style = Stroke(width = if (isSelected) 2.2.dp.toPx() else 1.5.dp.toPx())
                            )

                            val cx = x + barW * 0.5f
                            if (idx == 0) trendPath.moveTo(cx, y) else trendPath.lineTo(cx, y)
                        }

                        drawPath(
                            path = trendPath,
                            color = ink,
                            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // Clean X-Axis Labels
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val labelsToShow = if (rangeMode == "YEARLY") {
                            listOf("JAN", "MAR", "MAY", "JUL", "SEP", "NOV")
                        } else {
                            listOf(
                                monthlySeries.firstOrNull()?.first ?: "01",
                                monthlySeries.getOrNull(7)?.first ?: "08",
                                monthlySeries.getOrNull(14)?.first ?: "15",
                                monthlySeries.getOrNull(21)?.first ?: "22",
                                monthlySeries.lastOrNull()?.first ?: "30"
                            )
                        }
                        labelsToShow.forEach { lbl ->
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.sp
                                ),
                                color = tokens.palette.inkMuted
                            )
                        }
                    }
                }
            }
        }

        // 3. 2x2 Bento Stat Tiles
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AnalyticsSquareTile(
                        label = "TIME LISTENED",
                        value = if (totalHours > 0L) "${totalHours}h ${remMinutes}m" else "${totalMinutes}m",
                        sub = "$totalMinutes total min",
                        bg = Color(0xFFCCFF00),
                        icon = Icons.Rounded.Headphones,
                        modifier = Modifier.weight(1f)
                    )
                    AnalyticsSquareTile(
                        label = "TOTAL PLAYS",
                        value = "$totalPlays",
                        sub = "Avg $avgBpm BPM",
                        bg = Color(0xFFFF9DE2),
                        icon = Icons.Rounded.MusicNote,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AnalyticsSquareTile(
                        label = "STREAK",
                        value = "${currentStreak}D",
                        sub = "$uniqueDays active days",
                        bg = Color(0xFF7CD4FF),
                        icon = Icons.Rounded.CalendarMonth,
                        modifier = Modifier.weight(1f)
                    )
                    AnalyticsSquareTile(
                        label = "HI-RES VAULT",
                        value = "$hiResPercent%",
                        sub = "$hiResCount lossless",
                        bg = Color(0xFFFFD84D),
                        icon = Icons.Rounded.HighQuality,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. Interactive 28-Day Square Matrix
        item {
            val last28 = monthlySeries.takeLast(28)
            val maxMin = last28.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
            val selDay = last28.getOrNull(selectedHeatmapIdx.coerceIn(0, (last28.size - 1).coerceAtLeast(0)))

            OrngCard {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = tokens.palette.accent, modifier = Modifier.size(18.dp))
                            Text(
                                text = "28-DAY MATRIX",
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                color = tokens.palette.ink
                            )
                        }
                        if (selDay != null) {
                            OrngPillBadge(
                                text = "${selDay.third.takeLast(5)} · ${selDay.second} MIN",
                                bgColor = Color(0xFF111111),
                                contentColor = Color(0xFFCCFF00),
                                useMono = true
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        last28.chunked(7).forEachIndexed { rowIdx, week ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                week.forEachIndexed { colIdx, (_, mins, _) ->
                                    val globalIdx = rowIdx * 7 + colIdx
                                    val ratio = (mins.toFloat() / maxMin).coerceIn(0f, 1f)
                                    val fill = when {
                                        mins <= 0 -> tokens.palette.surface2
                                        ratio > 0.70f -> Color(0xFFCCFF00)
                                        ratio > 0.35f -> Color(0xFFFFD84D)
                                        else -> Color(0xFF7CD4FF)
                                    }
                                    val isSelected = globalIdx == selectedHeatmapIdx
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(26.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(fill)
                                            .border(
                                                width = if (isSelected) 2.4.dp else 1.5.dp,
                                                color = if (isSelected) Color(0xFFFF4D9E) else tokens.palette.ink,
                                                shape = RoundedCornerShape(5.dp)
                                            )
                                            .clickable {
                                                selectedHeatmapIdx = globalIdx
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Top Rotation Tracks
        item {
            OrngCard {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "TOP ROTATION",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                        color = tokens.palette.ink
                    )
                    if (topTracks.isEmpty()) {
                        Text(
                            text = "Play tracks from your Library or Online Stream to build your top rotation.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.palette.inkMuted
                        )
                    } else {
                        val maxPlays = topTracks.maxOf { it.playCount }.coerceAtLeast(1)
                        topTracks.forEachIndexed { idx, tr ->
                            val frac = (tr.playCount.toFloat() / maxPlays).coerceIn(0.08f, 1f)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(tokens.palette.surface2)
                                    .border(1.8.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (idx == 0) Color(0xFFCCFF00) else Color(0xFFFFD84D))
                                        .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(6.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "#${idx + 1}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                        color = Color(0xFF111111)
                                    )
                                }
                                GenerativeAlbumCover(track = tr, size = 36.dp, cornerRadius = 8.dp)
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        tr.title,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                        color = tokens.palette.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(tokens.palette.surface)
                                            .border(1.dp, tokens.palette.ink, RoundedCornerShape(3.dp))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(frac)
                                                .fillMaxHeight()
                                                .background(if (idx == 0) Color(0xFFCCFF00) else Color(0xFF7CD4FF))
                                        )
                                    }
                                }
                                OrngPillBadge(text = "${tr.playCount}x", useMono = true, bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF111111))
                            }
                        }
                    }
                }
            }
        }

        // 6. Top Artists
        if (topArtists.isNotEmpty()) {
            item {
                OrngCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "TOP ARTISTS",
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                            color = tokens.palette.ink
                        )
                        val maxScore = topArtists.maxOf { it.second }.coerceAtLeast(1)
                        topArtists.forEachIndexed { idx, (artist, score, count) ->
                            val frac = (score.toFloat() / maxScore).coerceIn(0.12f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        text = "${idx + 1}. $artist",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                        color = tokens.palette.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "$count tracks",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                        color = tokens.palette.inkMuted
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(tokens.palette.surface2)
                                        .border(1.5.dp, tokens.palette.ink, RoundedCornerShape(4.dp))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(frac)
                                            .fillMaxHeight()
                                            .background(if (idx == 0) Color(0xFFCCFF00) else Color(0xFFC7B8FF))
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 7. Genre & Codec Breakdown
        if (topGenres.isNotEmpty() || codecCounts.isNotEmpty()) {
            item {
                OrngCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "GENRES & FORMATS",
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                            color = tokens.palette.ink
                        )
                        val maxGenre = topGenres.maxOfOrNull { it.value }?.coerceAtLeast(1) ?: 1
                        val barColors = listOf(Color(0xFFCCFF00), Color(0xFFFF9DE2), Color(0xFF7CD4FF), Color(0xFFFFD84D), Color(0xFFFF785A), Color(0xFFC7B8FF))
                        topGenres.forEachIndexed { idx, (genre, score) ->
                            val frac = (score.toFloat() / maxGenre).coerceIn(0.12f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(genre.uppercase(Locale.US), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink)
                                    Text("$score", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = tokens.palette.inkMuted)
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(12.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(tokens.palette.surface2)
                                        .border(1.6.dp, tokens.palette.ink, RoundedCornerShape(4.dp))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(frac)
                                            .fillMaxHeight()
                                            .background(barColors[idx % barColors.size])
                                    )
                                }
                            }
                        }

                        if (codecCounts.isNotEmpty()) {
                            Box(modifier = Modifier.fillMaxWidth().height(1.5.dp).background(tokens.palette.ink.copy(alpha = 0.14f)))
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                codecCounts.forEach { (codec, cnt) ->
                                    OrngPillBadge(
                                        text = "$codec ×$cnt",
                                        bgColor = Color(0xFF111111),
                                        contentColor = Color(0xFFCCFF00),
                                        useMono = true
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showReplayStory) {
        BounzeReplayStoryOverlay(
            tracks = tracks,
            history = listeningEvents,
            initialPeriod = scheduledReplayToday.period,
            initialYear = scheduledReplayToday.year,
            onDismiss = { showReplayStory = false }
        )
    }
    }
}

@Composable
private fun AnalyticsSquareTile(
    label: String,
    value: String,
    sub: String,
    bg: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    Box(modifier = modifier.padding(end = 4.dp, bottom = 4.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 4.dp, y = 4.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF111111))
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(bg)
                .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                    color = Color(0xFF111111),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(icon, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
            }
            Text(
                value,
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                color = Color(0xFF111111),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                sub,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.sp),
                color = Color(0xFF282433),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
