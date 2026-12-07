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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.Download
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
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
    val period: ReplayPeriod = ReplayPeriod.YEARLY,
    val periodLabel: String = "YEARLY",
    val periodSubtitle: String = "THIS YEAR",
    val themeAccentHex: String = "#CCFF00",
    val themePaletteName: String = "GOLD GALA EDITION",
    val themePackHex: String = "#FFD23F",
    val themeSecondaryHex: String = "#FF4D6D"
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
        val monthNames = arrayOf("JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC")
        val monthLabel = monthNames[cal.get(Calendar.MONTH).coerceIn(0, 11)]
        val weekNum = cal.get(Calendar.WEEK_OF_YEAR)
        val year = when (period) {
            ReplayPeriod.WEEKLY -> "WEEK $weekNum"
            ReplayPeriod.MONTHLY -> "$monthLabel $selectedYear"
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

        // Distinct Neo-Brutalist Identity per Replay Period (Weekly / Monthly / Quarterly / Yearly)
        val (paletteName, packHex, secondaryHex, accentHex) = when (period) {
            ReplayPeriod.WEEKLY -> listOf("ACID ZINE DROP", "#CCFF00", "#FF4D9E", "#CCFF00")
            ReplayPeriod.MONTHLY -> listOf("TANGERINE PRESS", "#FF8A3D", "#FF9DE2", "#FFD166")
            ReplayPeriod.QUARTERLY -> listOf("COBALT ARCHIVE", "#5C9BFF", "#7CFFB2", "#7CFFB2")
            ReplayPeriod.YEARLY -> listOf("ROYAL GOLD GALA", "#FFD23F", "#FF4D6D", "#FFD23F")
            ReplayPeriod.ALL_TIME -> listOf("ULTIMATE VAULT", "#C7B8FF", "#CCFF00", "#CCFF00")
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
            period = period,
            periodLabel = period.label,
            periodSubtitle = period.badge,
            themeAccentHex = accentHex,
            themePaletteName = paletteName,
            themePackHex = packHex,
            themeSecondaryHex = secondaryHex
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
 * Automatic End-of-Period Replay Popup Scheduler:
 * Detects when a Weekly, Monthly, Quarterly, or Yearly (December / Year-End) Replay is ready
 * and pops it up automatically ONCE per period when the user opens BOUNZE! with real listening history.
 */
object BounzeReplayAutoPopupScheduler {
    private const val PREFS_NAME = "bounze_replay_auto_popup_v1"

    data class ReadyReplayTrigger(
        val period: ReplayPeriod,
        val periodKey: String,
        val year: Int
    )

    fun checkReadyReplay(
        context: android.content.Context,
        history: List<ListeningEventEntity>
    ): ReadyReplayTrigger? {
        if (history.size < 3) return null
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) // 0=Jan .. 11=Dec
        val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
        val maxDayOfMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val weekOfYear = cal.get(Calendar.WEEK_OF_YEAR)

        val candidates = mutableListOf<ReadyReplayTrigger>()

        // 1. Yearly Replay: Ready starting December 1 through January 15
        if (month == Calendar.DECEMBER) {
            candidates.add(ReadyReplayTrigger(ReplayPeriod.YEARLY, "yearly_$year", year))
        } else if (month == Calendar.JANUARY && dayOfMonth <= 15) {
            candidates.add(ReadyReplayTrigger(ReplayPeriod.YEARLY, "yearly_${year - 1}", year - 1))
        }

        // 2. Quarterly Replay: Ready at the end of each quarter (Mar/Jun/Sep/Dec last 3 days or first 4 days of next month)
        val quarterEndMonths = setOf(Calendar.MARCH, Calendar.JUNE, Calendar.SEPTEMBER, Calendar.DECEMBER)
        val quarterStartMonths = setOf(Calendar.APRIL, Calendar.JULY, Calendar.OCTOBER, Calendar.JANUARY)
        if ((month in quarterEndMonths && dayOfMonth >= maxDayOfMonth - 2) ||
            (month in quarterStartMonths && dayOfMonth <= 4)
        ) {
            val resolvedMonth = if (month in quarterStartMonths && dayOfMonth <= 4) ((month + 11) % 12) else month
            val resolvedYear = if (month == Calendar.JANUARY && dayOfMonth <= 4) year - 1 else year
            val qNum = (resolvedMonth / 3) + 1
            candidates.add(ReadyReplayTrigger(ReplayPeriod.QUARTERLY, "quarterly_${resolvedYear}_Q$qNum", resolvedYear))
        }

        // 3. Monthly Replay: Ready at the end of every month (last 2 days or first 3 days of new month)
        if (dayOfMonth >= maxDayOfMonth - 1 || dayOfMonth <= 3) {
            candidates.add(ReadyReplayTrigger(ReplayPeriod.MONTHLY, "monthly_${year}_$month", year))
        }

        // 4. Weekly Replay: Ready at the end of every week (Sunday or Monday)
        if (dayOfWeek == Calendar.SUNDAY || dayOfWeek == Calendar.MONDAY) {
            candidates.add(ReadyReplayTrigger(ReplayPeriod.WEEKLY, "weekly_${year}_W$weekOfYear", year))
        }

        val prefs = context.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
        return candidates.firstOrNull { cand -> !prefs.getBoolean(cand.periodKey, false) }
    }

    fun resolveScheduledReplayForToday(): ReadyReplayTrigger {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH)
        val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
        val maxDayOfMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val weekOfYear = cal.get(Calendar.WEEK_OF_YEAR)

        // 1. Yearly Replay window: Dec 1–31 (current year) or Jan 1–15 (previous year)
        if (month == Calendar.DECEMBER) {
            return ReadyReplayTrigger(ReplayPeriod.YEARLY, "yearly_$year", year)
        }
        if (month == Calendar.JANUARY && dayOfMonth <= 15) {
            return ReadyReplayTrigger(ReplayPeriod.YEARLY, "yearly_${year - 1}", year - 1)
        }

        // 2. Quarterly Replay window: Last 3 days of Mar/Jun/Sep or first 4 days of Apr/Jul/Oct
        val quarterEndMonths = setOf(Calendar.MARCH, Calendar.JUNE, Calendar.SEPTEMBER)
        val quarterStartMonths = setOf(Calendar.APRIL, Calendar.JULY, Calendar.OCTOBER)
        if ((month in quarterEndMonths && dayOfMonth >= maxDayOfMonth - 2) ||
            (month in quarterStartMonths && dayOfMonth <= 4)
        ) {
            val qNum = if (month in quarterStartMonths) ((month - 1) / 3) + 1 else (month / 3) + 1
            return ReadyReplayTrigger(ReplayPeriod.QUARTERLY, "quarterly_${year}_Q$qNum", year)
        }

        // 3. Monthly Replay window: Last 2 days or first 3 days of any month
        if (dayOfMonth >= maxDayOfMonth - 1 || dayOfMonth <= 3) {
            return ReadyReplayTrigger(ReplayPeriod.MONTHLY, "monthly_${year}_$month", year)
        }

        // 4. Weekly Replay default for all standard dates
        return ReadyReplayTrigger(ReplayPeriod.WEEKLY, "weekly_${year}_W$weekOfYear", year)
    }

    fun markShown(context: android.content.Context, periodKey: String) {
        context.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
            .edit()
            .putBoolean(periodKey, true)
            .apply()
    }
}

private data class ReplayPeriodThemeSpec(
    val editionName: String,
    val packBackdrop: Color,
    val headerPillInk: Color,
    val packHeroBg: Color,
    val packBadgeA: Color,
    val packBadgeB: Color,
    val packMascotIdle: BounzyMood,
    val packMascotRip: BounzyMood,
    val packHeadline: String,
    val slideThemes: List<WrappedSlideTheme>
)

private fun buildReplayPeriodThemeSpec(period: ReplayPeriod): ReplayPeriodThemeSpec = when (period) {
    ReplayPeriod.WEEKLY -> ReplayPeriodThemeSpec(
        editionName = "ACID ZINE WEEKLY",
        packBackdrop = Color(0xFFCCFF00),
        headerPillInk = Color(0xFFCCFF00),
        packHeroBg = Color(0xFFCCFF00),
        packBadgeA = Color(0xFF7CD4FF),
        packBadgeB = Color(0xFFFF9DE2),
        packMascotIdle = BounzyMood.SHADES_COOL,
        packMascotRip = BounzyMood.UPBEAT_PARTY_JUMP,
        packHeadline = "THIS WEEK'S SONIC DROP.",
        slideThemes = listOf(
            WrappedSlideTheme("minutes", "01 // WEEKLY PULSE", Color(0xFFCCFF00), Color(0xFFCCFF00), Color(0xFFCCFF00), Color(0xFF111111), Color(0xFFFF4D9E), Color(0xFFCCFF00)),
            WrappedSlideTheme("anthem", "02 // ANTHEM OF THE WEEK", Color(0xFF7CD4FF), Color(0xFF7CD4FF), Color(0xFF7CD4FF), Color(0xFFCCFF00), Color(0xFFFF4D9E), Color(0xFF111111)),
            WrappedSlideTheme("top_tracks", "03 // HOT 5 THIS WEEK", Color(0xFFFFD84D), Color(0xFFFFD84D), Color(0xFFFFD84D), Color(0xFF111111), Color(0xFF7CD4FF), Color(0xFFFFD84D)),
            WrappedSlideTheme("top_artists", "04 // WEEKLY HEADLINERS", Color(0xFFFF9DE2), Color(0xFFFF9DE2), Color(0xFFFF9DE2), Color(0xFFCCFF00), Color(0xFFFFD84D), Color(0xFF111111)),
            WrappedSlideTheme("aura", "05 // 7-DAY SOUND AURA", Color(0xFFFFFBF0), Color(0xFFFFFBF0), Color(0xFFFFFBF0), Color(0xFFCCFF00), Color(0xFF7CD4FF), Color(0xFF111111)),
            WrappedSlideTheme("persona", "06 // WEEKLY RHYTHM", Color(0xFF9EFFC3), Color(0xFF9EFFC3), Color(0xFF9EFFC3), Color(0xFF111111), Color(0xFFFF9DE2), Color(0xFF9EFFC3)),
            WrappedSlideTheme("radar", "07 // WEEKLY DISCOVERIES", Color(0xFFFF9F68), Color(0xFFFF9F68), Color(0xFFFF9F68), Color(0xFFCCFF00), Color(0xFFFFD84D), Color(0xFF111111)),
            WrappedSlideTheme("share", "08 // SAVE WEEKLY ZINE", Color(0xFFCCFF00), Color(0xFFCCFF00), Color(0xFFCCFF00), Color(0xFFFF9DE2), Color(0xFF7CD4FF), Color(0xFF111111))
        )
    )
    ReplayPeriod.MONTHLY -> ReplayPeriodThemeSpec(
        editionName = "TANGERINE PRESS MONTHLY",
        packBackdrop = Color(0xFFFF8A3D),
        headerPillInk = Color(0xFFFFD166),
        packHeroBg = Color(0xFFFFD166),
        packBadgeA = Color(0xFFFF9DE2),
        packBadgeB = Color(0xFFCCFF00),
        packMascotIdle = BounzyMood.DJ_SCRATCH,
        packMascotRip = BounzyMood.DISCO_FEVER,
        packHeadline = "YOUR MONTHLY ISSUE IS OUT.",
        slideThemes = listOf(
            WrappedSlideTheme("minutes", "01 // MONTHLY ROTATION", Color(0xFFFF8A3D), Color(0xFFFF8A3D), Color(0xFFFF8A3D), Color(0xFFFFD166), Color(0xFFFFFBF0), Color(0xFF111111)),
            WrappedSlideTheme("anthem", "02 // COVER STORY ANTHEM", Color(0xFFFF9DE2), Color(0xFFFF9DE2), Color(0xFFFF9DE2), Color(0xFFFFD166), Color(0xFF111111), Color(0xFF111111)),
            WrappedSlideTheme("top_tracks", "03 // MONTHLY CHARTS", Color(0xFFFFD166), Color(0xFFFFD166), Color(0xFFFFD166), Color(0xFFFF8A3D), Color(0xFFFF9DE2), Color(0xFF111111)),
            WrappedSlideTheme("top_artists", "04 // ISSUE HEADLINERS", Color(0xFFFFB5A7), Color(0xFFFFB5A7), Color(0xFFFFB5A7), Color(0xFF111111), Color(0xFFFFD166), Color(0xFFFFB5A7)),
            WrappedSlideTheme("aura", "05 // 30-DAY COLOR PRINT", Color(0xFFFFF6E5), Color(0xFFFFF6E5), Color(0xFFFFF6E5), Color(0xFFFF8A3D), Color(0xFFFF9DE2), Color(0xFF111111)),
            WrappedSlideTheme("persona", "06 // MONTHLY CLOCK", Color(0xFFFFC49B), Color(0xFFFFC49B), Color(0xFFFFC49B), Color(0xFF111111), Color(0xFFFF8A3D), Color(0xFFFFC49B)),
            WrappedSlideTheme("radar", "07 // MONTHLY VAULT", Color(0xFFFFE66D), Color(0xFFFFE66D), Color(0xFFFFE66D), Color(0xFFFF8A3D), Color(0xFFFF9DE2), Color(0xFF111111)),
            WrappedSlideTheme("share", "08 // PRINT MONTHLY COVER", Color(0xFFFF8A3D), Color(0xFFFF8A3D), Color(0xFFFF8A3D), Color(0xFFFFF6E5), Color(0xFFFFD166), Color(0xFF111111))
        )
    )
    ReplayPeriod.QUARTERLY -> ReplayPeriodThemeSpec(
        editionName = "COBALT ARCHIVE SEASON",
        packBackdrop = Color(0xFF5C9BFF),
        headerPillInk = Color(0xFF7CFFB2),
        packHeroBg = Color(0xFF7CFFB2),
        packBadgeA = Color(0xFFC7B8FF),
        packBadgeB = Color(0xFFFFD84D),
        packMascotIdle = BounzyMood.STAR_GAZER,
        packMascotRip = BounzyMood.CONDUCTOR_MAESTRO,
        packHeadline = "SEASONAL ARCHIVE UNSEALED.",
        slideThemes = listOf(
            WrappedSlideTheme("minutes", "01 // SEASONAL VOLUME", Color(0xFF5C9BFF), Color(0xFF5C9BFF), Color(0xFF5C9BFF), Color(0xFF7CFFB2), Color(0xFFC7B8FF), Color(0xFF111111)),
            WrappedSlideTheme("anthem", "02 // SEASON DEFINING TRACK", Color(0xFF7CFFB2), Color(0xFF7CFFB2), Color(0xFF7CFFB2), Color(0xFF5C9BFF), Color(0xFF111111), Color(0xFF111111)),
            WrappedSlideTheme("top_tracks", "03 // QUARTERLY TOP 5", Color(0xFFC7B8FF), Color(0xFFC7B8FF), Color(0xFFC7B8FF), Color(0xFF7CFFB2), Color(0xFF5C9BFF), Color(0xFF111111)),
            WrappedSlideTheme("top_artists", "04 // SEASON ICONS", Color(0xFF8BE9FD), Color(0xFF8BE9FD), Color(0xFF8BE9FD), Color(0xFFC7B8FF), Color(0xFF7CFFB2), Color(0xFF111111)),
            WrappedSlideTheme("aura", "05 // 90-DAY SONIC MAP", Color(0xFFF0F7FF), Color(0xFFF0F7FF), Color(0xFFF0F7FF), Color(0xFF5C9BFF), Color(0xFF7CFFB2), Color(0xFF111111)),
            WrappedSlideTheme("persona", "06 // SEASONAL TEMPO", Color(0xFFA0C4FF), Color(0xFFA0C4FF), Color(0xFFA0C4FF), Color(0xFF7CFFB2), Color(0xFFC7B8FF), Color(0xFF111111)),
            WrappedSlideTheme("radar", "07 // SEASONAL CRATES", Color(0xFFB9FBC0), Color(0xFFB9FBC0), Color(0xFFB9FBC0), Color(0xFF5C9BFF), Color(0xFFC7B8FF), Color(0xFF111111)),
            WrappedSlideTheme("share", "08 // EXPORT ARCHIVE CARD", Color(0xFF5C9BFF), Color(0xFF5C9BFF), Color(0xFF5C9BFF), Color(0xFF7CFFB2), Color(0xFFFFD84D), Color(0xFF111111))
        )
    )
    ReplayPeriod.YEARLY, ReplayPeriod.ALL_TIME -> ReplayPeriodThemeSpec(
        editionName = "ROYAL GOLD GALA",
        packBackdrop = Color(0xFFFFD23F),
        headerPillInk = Color(0xFFFFD23F),
        packHeroBg = Color(0xFFFF4D6D),
        packBadgeA = Color(0xFFFFD23F),
        packBadgeB = Color(0xFF9EFFC3),
        packMascotIdle = BounzyMood.CROWN_CHAMPION,
        packMascotRip = BounzyMood.CELEBRATE,
        packHeadline = "HALL OF FAME YEAR-END.",
        slideThemes = listOf(
            WrappedSlideTheme("minutes", "01 // YEAR IN NUMBERS", Color(0xFFFFD23F), Color(0xFFFFD23F), Color(0xFFFFD23F), Color(0xFFFF4D6D), Color(0xFF111111), Color(0xFF111111)),
            WrappedSlideTheme("anthem", "02 // SONG OF THE YEAR", Color(0xFFFF4D6D), Color(0xFFFF4D6D), Color(0xFFFF4D6D), Color(0xFFFFD23F), Color(0xFFFFFBF0), Color(0xFF111111)),
            WrappedSlideTheme("top_tracks", "03 // TOP 5 HALL OF FAME", Color(0xFFFFF4CC), Color(0xFFFFF4CC), Color(0xFFFFF4CC), Color(0xFFFFD23F), Color(0xFFFF4D6D), Color(0xFF111111)),
            WrappedSlideTheme("top_artists", "04 // ARTISTS OF THE YEAR", Color(0xFF9EFFC3), Color(0xFF9EFFC3), Color(0xFF9EFFC3), Color(0xFFFFD23F), Color(0xFFFF4D6D), Color(0xFF111111)),
            WrappedSlideTheme("aura", "05 // YEARLY AUDIO CROWN", Color(0xFFFFFBF0), Color(0xFFFFFBF0), Color(0xFFFFFBF0), Color(0xFFFFD23F), Color(0xFFFF4D6D), Color(0xFF111111)),
            WrappedSlideTheme("persona", "06 // YOUR ANNUAL RHYTHM", Color(0xFFFFB703), Color(0xFFFFB703), Color(0xFFFFB703), Color(0xFF111111), Color(0xFFFF4D6D), Color(0xFFFFB703)),
            WrappedSlideTheme("radar", "07 // YEARLY VAULT STATS", Color(0xFFC7B8FF), Color(0xFFC7B8FF), Color(0xFFC7B8FF), Color(0xFFFFD23F), Color(0xFFFF4D6D), Color(0xFF111111)),
            WrappedSlideTheme("share", "08 // SAVE GALA POSTER", Color(0xFFFFD23F), Color(0xFFFFD23F), Color(0xFFFFD23F), Color(0xFFFF4D6D), Color(0xFFCCFF00), Color(0xFF111111))
        )
    )
}

/**
 * Full-Screen Spotify-Wrapped-Grade Editorial "BOUNZE! Replay" Experience:
 * Stage 1: Interactive Holographic Foil Booster Pack tear-open intro
 * Stage 2: 8 Full-Bleed Kinetic Editorial Story Slides (zero bottom nav buttons | pure tap left/right!)
 * Clean minimal top story progress bar + pause/close icons only
 * Dedicated Finale Share Studio for 4 selectable 1080×1920 IG Story PNG layouts + Animated MP4 Clip
 */
@Composable
fun BounzeReplayStoryOverlay(
    tracks: List<TrackEntity>,
    history: List<ListeningEventEntity>,
    initialPeriod: ReplayPeriod = BounzeReplayAutoPopupScheduler.resolveScheduledReplayForToday().period,
    initialYear: Int = BounzeReplayAutoPopupScheduler.resolveScheduledReplayForToday().year,
    onPlayTrack: (TrackEntity) -> Unit = {},
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    val context = LocalContext.current
    val view = LocalView.current
    val tokens = LocalOrngTokens.current
    val scope = rememberCoroutineScope()
    val replaySound = remember(context) { ReplaySoundtrackEngine(context.applicationContext) }
    var replayMuted by remember { mutableStateOf(false) }

    androidx.compose.runtime.DisposableEffect(replaySound) {
        onDispose { replaySound.release() }
    }


    var selectedPeriod by remember { mutableStateOf(initialPeriod) }
    val availableYears = remember(history) {
        BounzeReplayAnalyzer.availableYears(history).ifEmpty { listOf(initialYear) }
    }
    var selectedYear by remember { mutableIntStateOf(initialYear) }
    val periodSpec = remember(selectedPeriod) { buildReplayPeriodThemeSpec(selectedPeriod) }
    val rawReplayData = remember(tracks, history, selectedPeriod, selectedYear) {
        BounzeReplayAnalyzer.buildReplay(tracks, history, selectedPeriod, selectedYear)
    }
    val topTrackSeedHex = rawReplayData.topTracks.firstOrNull()?.first?.artSeedColorHex?.takeIf { it.startsWith("#") }
    val topTrackAccentHex = rawReplayData.topTracks.firstOrNull()?.first?.artAccentColorHex?.takeIf { it.startsWith("#") }
    val data = remember(rawReplayData, topTrackSeedHex, topTrackAccentHex) {
        rawReplayData.copy(
            themePackHex = topTrackSeedHex ?: rawReplayData.themePackHex,
            themeSecondaryHex = topTrackAccentHex ?: rawReplayData.themeSecondaryHex
        )
    }
    val artistCoverLookup = remember(tracks) {
        tracks.groupBy { it.artist.trim().lowercase(Locale.US) }
            .mapValues { (_, list) -> list.firstOrNull { !it.artUri.isNullOrBlank() } ?: list.firstOrNull() }
    }

    // Pack_sealed -> pack_ripping -> story_open
    var packState by remember { mutableStateOf("PACK_SEALED") }
    var tearProgress by remember { mutableFloatStateOf(0f) }
    val ripAnim = remember { Animatable(0f) }
    val burstAnim = remember { Animatable(0f) }
    var slideIndex by remember { mutableIntStateOf(0) }
    var isPaused by remember { mutableStateOf(false) }
    var slideProgress by remember { mutableFloatStateOf(0f) }
    var selectedShareLayout by remember { mutableStateOf(ReplayShareLayout.VINYL_MAGAZINE) }
    var isExporting by remember { mutableStateOf(false) }

    val slideThemes = periodSpec.slideThemes
    val totalSlides = slideThemes.size
    val activeTheme = slideThemes[slideIndex.coerceIn(0, totalSlides - 1)]
    val kineticPack = remember(slideIndex, data) { WrappedKineticDirector.buildThemePackForSlide(slideIndex, data) }

    LaunchedEffect(packState, slideIndex, data.topTracks) {
        if (packState != "STORY_OPEN") return@LaunchedEffect
        val slideTracks = data.topTracks.map { it.first }
        val chosen = when {
            slideTracks.isEmpty() -> null
            slideIndex in 0..1 -> slideTracks.firstOrNull()
            slideIndex == 2 -> slideTracks.getOrNull(1) ?: slideTracks.firstOrNull()
            slideIndex in 3..4 -> slideTracks.getOrNull(2) ?: slideTracks.firstOrNull()
            else -> slideTracks.firstOrNull()
        }
        replaySound.playSlideTrack(chosen, slideIndex)
        if (slideIndex == totalSlides - 1) {
            replaySound.playSfx(ReplaySfxKind.CHIME_FINALE)
        } else {
            replaySound.playSfx(ReplaySfxKind.SLIDE_POP)
        }
    }

    LaunchedEffect(isPaused) {
        replaySound.setPaused(isPaused)
    }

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
        replaySound.playSfx(ReplaySfxKind.FOIL_TEAR)
        runCatching { view.performHapticFeedback(HapticFeedbackConstants.CONFIRM) }
        scope.launch {
            val startRip = tearProgress.coerceIn(0f, 0.95f)
            ripAnim.snapTo(startRip)
            burstAnim.snapTo(0f)
            // Real tactile left-to-right foil seam tearing with micro haptic ticks
            val tearDuration = ((1f - startRip) * 420f).toInt().coerceIn(140, 420)
            launch {
                val ticks = 4
                for (t in 1..ticks) {
                    delay((tearDuration / (ticks + 1)).toLong().coerceAtLeast(35L))
                    runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                }
            }
            ripAnim.animateTo(1f, tween(durationMillis = tearDuration, easing = FastOutSlowInEasing))
            tearProgress = 1f
            runCatching { view.performHapticFeedback(HapticFeedbackConstants.CONFIRM) }
            // Torn foil top strip flings away + golden light rays + confetti burst + inner card rises
            burstAnim.animateTo(1f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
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
            scope.launch {
                ripAnim.snapTo(0f)
                burstAnim.snapTo(0f)
            }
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

    fun saveReplayToGallery(layout: ReplayShareLayout, animatedVideo: Boolean) {
        if (isExporting) return
        replaySound.playSfx(ReplaySfxKind.SHUTTER_SAVE)
        isExporting = true
        runCatching { view.performHapticFeedback(HapticFeedbackConstants.CONFIRM) }
        scope.launch {
            val res = if (animatedVideo) {
                BounzeReplayStoryExporter.saveAnimatedClipToGalleryOnly(context, data)
            } else {
                BounzeReplayStoryExporter.saveImageToGalleryOnly(context, data, layout, cardIndex = slideIndex)
            }
            isExporting = false
            val msg = res.getOrElse { "Save error: ${it.localizedMessage ?: "try again"}" }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    BounzeFullBleedDialog(
        onDismissRequest = onDismiss,
        lightStatusBarIcons = true
    ) {
        val statusTop = rememberSafeEdgeTopPadding()
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val replayScreenW = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
        val replayIsTablet = replayScreenW >= 700
        val replayMaxW = if (replayIsTablet) 960.dp else 540.dp
        val trackMatchedBg = topTrackSeedHex?.let {
            runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull()
        }
        val posterBg = if (packState != "STORY_OPEN") {
            trackMatchedBg ?: periodSpec.packBackdrop
        } else {
            activeTheme.bgTop
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(posterBg)
        ) {
            // 100% Pure Neo-Brutalism Print-Zine Backdrop (Halftone Dot Matrix + Bold Ink Geometric Rings & Zine Stripes | zero Glass!)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val ink = Color(0xFF111111)

                // Crisp editorial halftone dot grid
                val dotStep = 24.dp.toPx()
                var dy = dotStep * 0.5f
                while (dy < size.height) {
                    var dx = dotStep * 0.5f
                    while (dx < size.width) {
                        drawCircle(
                            color = ink.copy(alpha = 0.12f),
                            radius = 1.8.dp.toPx(),
                            center = Offset(dx, dy)
                        )
                        dx += dotStep
                    }
                    dy += dotStep
                }

                // Crisp geometric Bauhaus ink rings top-right
                rotate(slowSpin * 0.35f, pivot = Offset(size.width * 0.92f, size.height * 0.14f)) {
                    for (r in 1..3) {
                        drawCircle(
                            color = ink.copy(alpha = 0.18f),
                            radius = size.width * (0.14f * r),
                            center = Offset(size.width * 0.92f, size.height * 0.14f),
                            style = Stroke(width = 2.4.dp.toPx())
                        )
                    }
                }

                // Bold diagonal Neo-Brutal zine stripes bottom-left
                for (i in 0..3) {
                    val yBase = size.height * (0.86f + i * 0.036f)
                    val xOff = sin(wavePhase + i * 0.5f) * 14.dp.toPx()
                    drawLine(
                        color = ink.copy(alpha = 0.22f),
                        start = Offset(-36f + xOff, yBase),
                        end = Offset(size.width * 0.56f + xOff, yBase - 34.dp.toPx()),
                        strokeWidth = 3.5.dp.toPx(),
                        cap = StrokeCap.Square
                    )
                }
            }

            if (packState == "STORY_OPEN") {
                WrappedKineticBackdropLayer(
                    pack = kineticPack,
                    slideIndex = slideIndex,
                    wavePhase = wavePhase
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = statusTop + 10.dp, bottom = navBottom + 14.dp, start = 16.dp, end = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 1. CHUNKY NEO-BRUTAL TOP STORY PROGRESS SEGMENTS (Solid Ink & Cream | zero Glass!)
                if (packState == "STORY_OPEN") {
                    Row(
                        modifier = Modifier
                            .widthIn(max = replayMaxW)
                            .fillMaxWidth(),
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
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFFFFFBF0))
                                    .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(4.dp))
                                    .clickable {
                                        slideIndex = i
                                        runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                                    }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(barFill.coerceIn(0f, 1f))
                                        .background(Color(0xFF111111))
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // 2. solid neo-brutal stamp header + mechanical keycap controls
                Row(
                    modifier = Modifier
                        .widthIn(max = replayMaxW)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color(0xFF111111))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (packState == "STORY_OPEN") {
                                "BOUNZE! REPLAY ${data.yearLabel} · ${slideIndex + 1}/$totalSlides"
                            } else {
                                "BOUNZE! REPLAY ${data.yearLabel}"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            ),
                            color = periodSpec.headerPillInk,
                            maxLines = 1
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (packState == "STORY_OPEN" && slideIndex < totalSlides - 1) {
                            // 1-tap Save current Replay Card PNG directly to Gallery
                            Box(modifier = Modifier.padding(end = 2.dp, bottom = 2.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .offset(x = 2.5.dp, y = 2.5.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF111111))
                                )
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFFCCFF00))
                                        .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                        .clickable(enabled = !isExporting) {
                                            val quickLayout = when (slideIndex) {
                                                2 -> ReplayShareLayout.RECEIPT_STRIP
                                                3 -> ReplayShareLayout.BENTO_GRID
                                                4, 5 -> ReplayShareLayout.AUDIO_DNA
                                                else -> ReplayShareLayout.HOLO_CARD
                                            }
                                            saveReplayToGallery(quickLayout, animatedVideo = false)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = "Save Card to Gallery",
                                        tint = Color(0xFF111111),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Box(modifier = Modifier.padding(end = 2.dp, bottom = 2.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .offset(x = 2.5.dp, y = 2.5.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF111111))
                                )
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFFFFFBF0))
                                        .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                        .clickable { isPaused = !isPaused },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                        contentDescription = if (isPaused) "Resume Story" else "Pause Story",
                                        tint = Color(0xFF111111),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                        Box(modifier = Modifier.padding(end = 2.dp, bottom = 2.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .offset(x = 2.5.dp, y = 2.5.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF111111))
                            )
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFFFFBF0))
                                    .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                    .clickable(onClick = onDismiss),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Close Replay",
                                    tint = Color(0xFF111111),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }

                if (false) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .widthIn(max = replayMaxW)
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        ReplayPeriod.WEEKLY to "WEEKLY",
                        ReplayPeriod.MONTHLY to "MONTHLY",
                        ReplayPeriod.QUARTERLY to "QUARTERLY",
                        ReplayPeriod.YEARLY to "YEARLY",
                        ReplayPeriod.ALL_TIME to "ALL-TIME"
                    ).forEach { (per, lbl) ->
                        val active = selectedPeriod == per
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) Color(0xFF111111) else Color(0xFFFFFBF0))
                                .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                .clickable {
                                    selectedPeriod = per
                                    slideIndex = 0
                                    slideProgress = 0f
                                }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.sp
                                ),
                                color = if (active) Color(0xFFCCFF00) else Color(0xFF111111)
                            )
                        }
                    }
                    if (selectedPeriod == ReplayPeriod.YEARLY && availableYears.size > 1) {
                        availableYears.forEach { yr ->
                            val yrActive = selectedYear == yr
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (yrActive) Color(0xFFFF9DE2) else Color(0xFFFFFBF0))
                                    .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                    .clickable {
                                        selectedYear = yr
                                        slideIndex = 0
                                        slideProgress = 0f
                                    }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "$yr",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 9.sp
                                    ),
                                    color = Color(0xFF111111)
                                )
                            }
                        }
                    }
                }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = replayMaxW)
                        .fillMaxWidth()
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
                        val effectiveTear = if (packState == "PACK_RIPPING") ripAnim.value else tearProgress
                        WrappedBoosterPackIntro(
                            data = data,
                            periodSpec = periodSpec,
                            wavePhase = wavePhase,
                            floatBob = floatBob,
                            tearProgress = effectiveTear,
                            burstProgress = if (packState == "PACK_RIPPING") burstAnim.value else 0f,
                            isRipping = packState == "PACK_RIPPING",
                            onDragTear = { delta ->
                                if (packState == "PACK_SEALED") {
                                    val next = (tearProgress + delta).coerceIn(0f, 1f)
                                    if (kotlin.math.floor((next * 8f).toDouble()) > kotlin.math.floor((tearProgress * 8f).toDouble())) {
                                        runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                                    }
                                    tearProgress = next
                                    if (tearProgress >= 0.62f) triggerPackRip()
                                }
                            },
                            onTapOpen = { triggerPackRip() }
                        )
                    } else {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WrappedKineticHeadlineBanner(
                                pack = kineticPack,
                                slideIndex = slideIndex
                            )
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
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
                                    onSavePng = { saveReplayToGallery(selectedShareLayout, animatedVideo = false) },
                                    onSaveMp4 = { saveReplayToGallery(selectedShareLayout, animatedVideo = true) },
                                    onShareIgImage = { shareReplayToIg(selectedShareLayout, animatedVideo = false, preferIg = true) },
                                    onShareIgAnimated = { shareReplayToIg(selectedShareLayout, animatedVideo = true, preferIg = true) },
                                    onShareGeneric = { shareReplayToIg(selectedShareLayout, animatedVideo = false, preferIg = false) }
                                )
                            }
                        }
                            }
                        }
                    }
                }

                // Pure Full-Screen Editorial Story Experience: NO bottom button bar clutter
                // Tap left 30% for previous slide, tap right 70% for next slide, or tap top progress segments.
            }
        }
    }
}

@Composable
private fun WrappedBoosterPackIntro(
    data: BounzeReplayData,
    periodSpec: ReplayPeriodThemeSpec,
    wavePhase: Float,
    floatBob: Float,
    tearProgress: Float,
    burstProgress: Float = 0f,
    isRipping: Boolean,
    onDragTear: (Float) -> Unit,
    onTapOpen: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val tear = tearProgress.coerceIn(0f, 1f)
    val burst = burstProgress.coerceIn(0f, 1f)
    val topTrack = data.topTracks.firstOrNull()?.first

    // Pokémon TCG Pocket (PTCGP) 3D Booster Tilt + Dynamic Foil Shimmer + Horizontal Laser Slice
    val idleTiltY = sin(wavePhase * 0.85f) * 5.5f
    val dragTiltY = if (tear > 0.01f) (-10f + tear * 22f) else idleTiltY
    val dragTiltX = if (tear > 0.01f) (5f - tear * 9f) else cos(wavePhase * 0.7f) * 2.5f
    val tearShakeDp = if (tear in 0.04f..0.98f) sin(tear * 46f) * 2.6f else 0f

    // Lower foil pouch smoothly drops & opens downward once sliced through
    val pouchDropDp = burst * 78f
    val pouchAlpha = (1f - (burst - 0.30f).coerceAtLeast(0f) * 1.55f).coerceIn(0f, 1f)

    // PTCGP 3-Card Collector Stack peeking through the laser-cut seam, then fanning & soaring upward
    val innerCardRiseDp = if (tear > 0.08f) {
        val peek = ((tear - 0.08f) / 0.92f).coerceIn(0f, 1f) * 34f
        peek + burst * 108f
    } else 0f
    val innerCardScale = 0.90f + tear * 0.07f + burst * 0.11f
    val fanSpreadDeg = (tear * 3.5f + burst * 13.5f).coerceIn(0f, 16f)
    val fanShiftDp = (tear * 6f + burst * 28f)

    // Crimped Top Foil Cap physically curls open along the slice, then flips & rockets off right
    val lidRotateZ = -(tear * 18f) - (burst * 56f)
    val lidRotateX = (tear * 16f) + (burst * 58f)
    val lidOffsetY = -(tear * 16f) - (burst * 196f)
    val lidOffsetX = (tear * 10f) + (burst * 84f)
    val lidAlpha = (1f - (burst * 1.25f)).coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OrngPillBadge(
                text = "★ ${periodSpec.editionName} · ${data.yearLabel}",
                bgColor = Color(0xFF111111),
                contentColor = periodSpec.headerPillInk,
                useMono = true
            )
            Text(
                text = periodSpec.packHeadline,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black
                ),
                color = Color(0xFF111111),
                textAlign = TextAlign.Center
            )
        }

        // UNCLIPPED POKÉMON TCG POCKET (PTCGP) BOOSTER PACK STAGE | Swipe ANYWHERE horizontally to slice open
        Box(
            modifier = Modifier
                .widthIn(max = 336.dp)
                .fillMaxWidth(0.90f)
                .height(452.dp)
                .offset(x = tearShakeDp.dp, y = (if (isRipping) 0f else floatBob).dp)
                .pointerInput(isRipping) {
                    detectHorizontalDragGestures { _, dragAmount ->
                        if (!isRipping && dragAmount > 0f) onDragTear(dragAmount / 250f)
                    }
                }
                .clickable(enabled = !isRipping, onClick = onTapOpen),
            contentAlignment = Alignment.Center
        ) {
            // LAYER 0: PTCGP Radiant God-Ray Light Spill + Slicing Energy Sparks + Confetti Burst
            if (tear > 0.04f || burst > 0f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val seamY = 82.dp.toPx()
                    val ripTipX = size.width * (0.06f + tear * 0.88f)
                    val rayEnergy = (tear * 0.52f + burst * 1.0f).coerceIn(0f, 1f)

                    // Radiant upward prism rays erupting straight from the cut foil seam
                    val rayCount = 13
                    val rayColors = listOf(Color(0xFFFFFFFF), Color(0xFFCCFF00), Color(0xFFFFD84D), Color(0xFF7CD4FF), Color(0xFFFF9DE2))
                    for (r in 0 until rayCount) {
                        val frac = (r.toFloat() / (rayCount - 1)) - 0.5f
                        val angleRad = (-PI * 0.5) + frac * PI * 0.92
                        val len = (64.dp.toPx() + burst * 204.dp.toPx()) * (0.72f + (r % 3) * 0.16f) * rayEnergy
                        val spread = 0.055 + burst * 0.05
                        val originX = if (burst > 0.02f) size.width * 0.5f else ripTipX
                        val p = Path().apply {
                            moveTo(originX, seamY)
                            lineTo(originX + (cos(angleRad - spread) * len).toFloat(), seamY + (sin(angleRad - spread) * len).toFloat())
                            lineTo(originX + (cos(angleRad + spread) * len).toFloat(), seamY + (sin(angleRad + spread) * len).toFloat())
                            close()
                        }
                        drawPath(p, color = rayColors[r % rayColors.size].copy(alpha = (0.88f * (1f - burst * 0.50f)).coerceIn(0f, 0.92f)))
                    }

                    // PTCGP Electric Laser-Cut Glow Trail + Flying Sparks right at your finger slice point
                    if (tear in 0.03f..0.99f && burst < 0.25f) {
                        drawLine(
                            color = Color.White,
                            start = Offset(size.width * 0.06f, seamY),
                            end = Offset(ripTipX, seamY),
                            strokeWidth = 7.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color(0xFFCCFF00),
                            start = Offset(size.width * 0.06f, seamY),
                            end = Offset(ripTipX, seamY),
                            strokeWidth = 3.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawCircle(Color.White, radius = 9.dp.toPx(), center = Offset(ripTipX, seamY))
                        drawCircle(Color(0xFF111111), radius = 9.dp.toPx(), center = Offset(ripTipX, seamY), style = Stroke(2.2.dp.toPx()))
                        for (sp in 0..7) {
                            val spAng = -PI * (0.10 + sp * 0.12) + sin(tear * 28f + sp) * 0.25f
                            val dist = (12.dp.toPx() + ((tear * 110f + sp * 19f) % 34f).dp.toPx())
                            val sx = ripTipX + (cos(spAng) * dist).toFloat()
                            val sy = seamY + (sin(spAng) * dist).toFloat()
                            drawCircle(Color(0xFF111111), radius = 4.4.dp.toPx(), center = Offset(sx, sy))
                            drawCircle(if (sp % 2 == 0) Color(0xFFFFD84D) else Color(0xFF7CD4FF), radius = 2.9.dp.toPx(), center = Offset(sx, sy))
                        }
                    }

                    // 22 Neo-Brutalist Holo Stars, Diamonds & Foil Confetti erupting on full PTCGP rip
                    if (burst > 0.01f) {
                        val confettiCols = listOf(Color(0xFFCCFF00), Color(0xFFFF4D9E), Color(0xFF7CD4FF), Color(0xFFFFD84D), Color(0xFFC7B8FF), Color(0xFFFFFBF0))
                        for (i in 0 until 22) {
                            val seedAngle = -PI * (0.06 + (i / 21.0) * 0.88)
                            val speed = (124f + (i % 5) * 38f).dp.toPx()
                            val gravity = 152.dp.toPx() * burst * burst
                            val cx = size.width * 0.5f + (cos(seedAngle) * speed * burst).toFloat()
                            val cy = seamY + (sin(seedAngle) * speed * burst).toFloat() + gravity
                            val sz = (6.8f + (i % 3) * 2.6f).dp.toPx() * (1f - burst * 0.30f)
                            val col = confettiCols[i % confettiCols.size]
                            val alpha = (1f - (burst - 0.55f).coerceAtLeast(0f) * 2.2f).coerceIn(0f, 1f)
                            if (i % 2 == 0) {
                                val diamond = Path().apply {
                                    moveTo(cx, cy - sz)
                                    lineTo(cx + sz * 0.85f, cy)
                                    lineTo(cx, cy + sz)
                                    lineTo(cx - sz * 0.85f, cy)
                                    close()
                                }
                                drawPath(diamond, col.copy(alpha = alpha))
                                drawPath(diamond, Color(0xFF111111).copy(alpha = alpha), style = Stroke(1.8.dp.toPx()))
                            } else {
                                drawRoundRect(
                                    color = col.copy(alpha = alpha),
                                    topLeft = Offset(cx - sz, cy - sz * 0.5f),
                                    size = Size(sz * 2f, sz),
                                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                )
                                drawRoundRect(
                                    color = Color(0xFF111111).copy(alpha = alpha),
                                    topLeft = Offset(cx - sz, cy - sz * 0.5f),
                                    size = Size(sz * 2f, sz),
                                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                                    style = Stroke(1.6.dp.toPx())
                                )
                            }
                        }
                    }
                }
            }

            // Layer 1: ptcgp 3-card fanned collector stack shooting out of the sliced booster pack
            if (tear > 0.08f || burst > 0f) {
                // Back-left foil card fanning out
                Box(
                    modifier = Modifier
                        .width(236.dp)
                        .height(322.dp)
                        .offset(x = (-fanShiftDp).dp, y = (-innerCardRiseDp + 22f).dp)
                        .graphicsLayer {
                            rotationZ = -fanSpreadDeg
                            scaleX = innerCardScale * 0.94f
                            scaleY = innerCardScale * 0.94f
                        }
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF7CD4FF))
                        .border(3.dp, Color(0xFF111111), RoundedCornerShape(20.dp))
                )
                // Back-right foil card fanning out
                Box(
                    modifier = Modifier
                        .width(236.dp)
                        .height(322.dp)
                        .offset(x = fanShiftDp.dp, y = (-innerCardRiseDp + 22f).dp)
                        .graphicsLayer {
                            rotationZ = fanSpreadDeg
                            scaleX = innerCardScale * 0.94f
                            scaleY = innerCardScale * 0.94f
                        }
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFFFF9DE2))
                        .border(3.dp, Color(0xFF111111), RoundedCornerShape(20.dp))
                )
                // Center Secret-Rare Holo Replay Card
                Box(
                    modifier = Modifier
                        .width(254.dp)
                        .height(338.dp)
                        .offset(y = (-innerCardRiseDp + 12f).dp)
                        .graphicsLayer {
                            scaleX = innerCardScale
                            scaleY = innerCardScale
                        }
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFFFFD84D), Color(0xFFCCFF00), Color(0xFF7CD4FF), Color(0xFFFF9DE2))
                            )
                        )
                        .border(3.4.dp, Color(0xFF111111), RoundedCornerShape(20.dp))
                        .padding(14.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OrngPillBadge(text = "★★★ ${data.yearLabel} HOLO", bgColor = Color(0xFF111111), contentColor = Color(0xFFCCFF00), useMono = true)
                            OrngPillBadge(text = "${data.totalMinutes}M", bgColor = Color(0xFFFFFBF0), contentColor = Color(0xFF111111), useMono = true)
                        }
                        if (topTrack != null && !topTrack.artUri.isNullOrBlank()) {
                            AsyncImage(
                                model = topTrack.artUri,
                                contentDescription = topTrack.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(116.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(2.8.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
                            )
                        }
                        Text(
                            text = data.personaTitle.uppercase(Locale.US),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = Color(0xFF111111),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${data.totalPlays} REAL PLAYS · ${data.uniqueArtists} ARTISTS",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = Color(0xFF111111)
                        )
                    }
                }
            }

            // LAYER 2: 3D METALLIC CRIMPED BOOSTER PACK BODY (PTCGP Foil Sheen + Bottom Heat-Seal Crimp!)
            Box(
                modifier = Modifier
                    .width(296.dp)
                    .height(352.dp)
                    .align(Alignment.BottomCenter)
                    .offset(y = (-8f + pouchDropDp).dp)
                    .graphicsLayer {
                        alpha = pouchAlpha
                        rotationY = dragTiltY
                        rotationX = dragTiltX
                        cameraDistance = 14f * density
                    }
            ) {
                // Hard offset ink drop shadow for lower pouch
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = 8.dp, y = 8.dp)
                        .clip(RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp, topStart = 4.dp, topEnd = 4.dp))
                        .background(Color(0xFF111111))
                )

                // Pouch metallic Neo-Brutal foil face
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp, topStart = 4.dp, topEnd = 4.dp))
                        .background(Color(0xFFFFFBF0))
                        .border(3.2.dp, Color(0xFF111111), RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp, topStart = 4.dp, topEnd = 4.dp))
                ) {
                    // Live Moving Prismatic PTCGP Foil Diagonal Sheen + Bottom Vertical Heat-Seal Crimps
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val sheenPos = ((sin(wavePhase) * 0.35f) + 0.5f + tear * 0.45f) * size.width
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0x38CCFF00),
                                    Color(0x52FFFFFF),
                                    Color(0x327CD4FF),
                                    Color.Transparent
                                ),
                                start = Offset(sheenPos - size.width * 0.45f, 0f),
                                end = Offset(sheenPos + size.width * 0.35f, size.height)
                            )
                        )
                        // Authentic metallic bottom booster heat-seal crimp bar
                        val crimpH = 26.dp.toPx()
                        val crimpTop = size.height - crimpH
                        drawRect(Color(0xFF111111), Offset(0f, crimpTop), Size(size.width, crimpH))
                        val ribCount = 26
                        val ribStep = size.width / ribCount
                        for (r in 0 until ribCount) {
                            val rx = r * ribStep + ribStep * 0.5f
                            drawLine(
                                color = if (r % 2 == 0) Color.White.copy(alpha = 0.24f) else periodSpec.headerPillInk.copy(alpha = 0.22f),
                                start = Offset(rx, crimpTop + 4.dp.toPx()),
                                end = Offset(rx, size.height - 4.dp.toPx()),
                                strokeWidth = 2.2.dp.toPx()
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 36.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            OrngPillBadge(text = data.yearLabel, bgColor = periodSpec.packBadgeA, contentColor = Color(0xFF111111), useMono = true)
                            OrngPillBadge(text = "8 CARDS · HOLO", bgColor = periodSpec.packBadgeB, contentColor = Color(0xFF111111), useMono = true)
                        }

                        Box(
                            modifier = Modifier
                                .size(156.dp)
                                .clip(RoundedCornerShape(30.dp))
                                .background(periodSpec.packHeroBg)
                                .border(3.2.dp, Color(0xFF111111), RoundedCornerShape(30.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            BounzeMascotCanvas(
                                mood = if (isRipping || tear > 0.15f) periodSpec.packMascotRip else periodSpec.packMascotIdle,
                                accentColor = periodSpec.packBackdrop,
                                secondaryColor = periodSpec.packBadgeB,
                                modifier = Modifier.size(126.dp)
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "BOUNZE! ${data.periodLabel}",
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

                // Real jagged torn metallic foil teeth revealed dynamically behind your slicing finger
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .align(Alignment.TopCenter)
                        .offset(y = (-6).dp)
                ) {
                    val teeth = 20
                    val tw = size.width / teeth
                    val toothH = 8.dp.toPx()
                    val tornPath = Path().apply {
                        moveTo(0f, size.height)
                        for (i in 0 until teeth) {
                            val x0 = i * tw
                            val xMid = x0 + tw * 0.5f
                            val x1 = x0 + tw
                            val revealed = (xMid / size.width) <= tear.coerceAtLeast(0.01f)
                            val peakY = if (revealed) (size.height - toothH) else (size.height - 1.5.dp.toPx())
                            lineTo(xMid, peakY)
                            lineTo(x1, size.height)
                        }
                        close()
                    }
                    drawPath(tornPath, Color(0xFFFFFBF0))
                    drawPath(tornPath, Color(0xFF111111), style = Stroke(width = 2.4.dp.toPx(), join = StrokeJoin.Miter))
                }
            }

            // LAYER 3: PTCGP CRIMPED TOP FOIL CAP (Metallic Heat-Seal Ribs + Dotted Slice Line + 3D Peel & Flip-Off!)
            Box(
                modifier = Modifier
                    .width(296.dp)
                    .height(74.dp)
                    .align(Alignment.TopCenter)
                    .offset(x = lidOffsetX.dp, y = (16f + lidOffsetY).dp)
                    .graphicsLayer {
                        rotationZ = lidRotateZ
                        rotationX = lidRotateX
                        rotationY = dragTiltY
                        cameraDistance = 14f * density
                        transformOrigin = TransformOrigin(0.95f, 1.0f)
                        alpha = lidAlpha
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val teeth = 20
                    val tw = size.width / teeth
                    val toothH = 7.dp.toPx()

                    fun buildCrimpedCapPath(dx: Float, dy: Float): Path = Path().apply {
                        moveTo(dx, dy)
                        lineTo(size.width + dx, dy)
                        lineTo(size.width + dx, size.height - toothH + dy)
                        for (i in (teeth - 1) downTo 0) {
                            val xMid = i * tw + tw * 0.5f
                            val x0 = i * tw
                            lineTo(xMid + dx, size.height + dy)
                            lineTo(x0 + dx, size.height - toothH + dy)
                        }
                        close()
                    }

                    // Hard ink shadow
                    drawPath(buildCrimpedCapPath(7.dp.toPx(), 6.dp.toPx()), Color(0xFF111111).copy(alpha = 0.88f))
                    // Jet-black metallic foil cap
                    drawPath(buildCrimpedCapPath(0f, 0f), Color(0xFF111111))

                    // Authentic Pokémon TCG vertical heat-seal crimp ribs across upper half
                    val crimpH = 22.dp.toPx()
                    val ribCount = 26
                    val ribStep = size.width / ribCount
                    for (r in 0 until ribCount) {
                        val rx = r * ribStep + ribStep * 0.5f
                        drawLine(
                            color = if (r % 2 == 0) Color.White.copy(alpha = 0.25f) else periodSpec.headerPillInk.copy(alpha = 0.22f),
                            start = Offset(rx, 4.dp.toPx()),
                            end = Offset(rx, crimpH),
                            strokeWidth = 2.2.dp.toPx()
                        )
                    }
                    // Diagonal metallic foil sheen glint
                    val glintX = ((sin(wavePhase) * 0.35f) + 0.5f) * size.width
                    drawLine(
                        color = Color.White.copy(alpha = 0.24f),
                        start = Offset(glintX, 4.dp.toPx()),
                        end = Offset(glintX - 24.dp.toPx(), size.height - 10.dp.toPx()),
                        strokeWidth = 10.dp.toPx()
                    )

                    // PTCGP Dotted Cut Guide Line along the tear seam + Live Laser Slice Progress
                    val seamY = size.height - 9.dp.toPx()
                    val dashStep = 14.dp.toPx()
                    var dx = 12.dp.toPx()
                    while (dx < size.width - 12.dp.toPx()) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.36f),
                            start = Offset(dx, seamY),
                            end = Offset((dx + 6.dp.toPx()).coerceAtMost(size.width - 12.dp.toPx()), seamY),
                            strokeWidth = 2.4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        dx += dashStep
                    }
                    val ripW = (size.width * tear.coerceAtLeast(0.12f)).coerceAtMost(size.width - 8.dp.toPx())
                    drawLine(
                        color = periodSpec.headerPillInk,
                        start = Offset(8.dp.toPx(), seamY),
                        end = Offset(ripW, seamY),
                        strokeWidth = 4.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    // Sliding metallic pull-notch handle
                    drawCircle(Color.White, radius = 6.5.dp.toPx(), center = Offset(ripW.coerceAtLeast(16.dp.toPx()), seamY))
                    drawCircle(Color(0xFF111111), radius = 6.5.dp.toPx(), center = Offset(ripW.coerceAtLeast(16.dp.toPx()), seamY), style = Stroke(2.dp.toPx()))
                }

                Text(
                    text = when {
                        isRipping -> "✦ UNSEALING CARDS…"
                        tear > 0.10f -> "SLICE ACROSS → ${(tear * 100).toInt()}%"
                        else -> "✂ SWIPE ACROSS TO SLICE →"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    ),
                    color = periodSpec.headerPillInk,
                    maxLines = 1,
                    modifier = Modifier.padding(top = 12.dp, start = 10.dp)
                )
            }
        }

        Box(modifier = Modifier.padding(end = 3.dp, bottom = 3.dp)) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 3.dp, y = 3.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF111111))
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFFFFBF0))
                    .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
                    .clickable(onClick = onTapOpen)
                    .padding(horizontal = 16.dp, vertical = 9.dp)
            ) {
                BounzeMascotCanvas(
                    mood = periodSpec.packMascotRip,
                    accentColor = periodSpec.packBackdrop,
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = "SWIPE PACK LIKE TCG OR TAP TO RIP ${data.periodLabel}",
                    style = MaterialTheme.typography.labelSmall.copy(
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
private fun ReplayComicBubble(
    text: String,
    bgColor: Color = Color(0xFFFFD84D),
    textColor: Color = Color(0xFF111111),
    rotationDeg: Float = -4f,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    Box(
        modifier = modifier
            .graphicsLayer { rotationZ = rotationDeg }
            .padding(end = 3.dp, bottom = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 3.dp, y = 3.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(Color(0xFF111111))
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(11.dp))
                .background(bgColor)
                .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(11.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.5.sp,
                    letterSpacing = 0.6.sp
                ),
                color = textColor,
                maxLines = 1,
                softWrap = false
            )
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
    val cardPop = remember { Animatable(0.84f) }
    val statsRise = remember { Animatable(32f) }
    LaunchedEffect(data.totalMinutes) {
        launch { animMin.animateTo(data.totalMinutes.toFloat(), tween(1050, easing = FastOutSlowInEasing)) }
        launch { cardPop.animateTo(1f, spring(dampingRatio = 0.52f, stiffness = 320f)) }
        launch {
            delay(160L)
            statsRise.animateTo(0f, spring(dampingRatio = 0.58f, stiffness = 280f))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.Start
    ) {
        // Playful Header + Dancing Cartoon Bounzy Companion
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                OrngPillBadge(text = theme.kicker, bgColor = Color(0xFF111111), contentColor = Color(0xFFCCFF00), useMono = true)
                Text(
                    text = "You lived inside\nthe music.",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        lineHeight = 32.sp
                    ),
                    color = Color(0xFF111111)
                )
            }
            Box(contentAlignment = Alignment.TopCenter) {
                BounzeMascotCanvas(
                    mood = BounzyMood.UPBEAT_PARTY_JUMP,
                    accentColor = Color(0xFFFFFBF0),
                    secondaryColor = Color(0xFFFF4D9E),
                    stableBodyColor = true,
                    modifier = Modifier.padding(top = 18.dp).size(96.dp)
                )
                ReplayComicBubble(
                    text = if (data.totalMinutes >= 120) "NON-STOP!!" else "PURE VIBE!",
                    bgColor = Color(0xFFFFD84D),
                    rotationDeg = 6f
                )
            }
        }

        // Giant Animated Neo-Brutal Poster Counter Box with Corner Pop-Art Starburst
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = cardPop.value
                    scaleY = cardPop.value
                }
                .padding(vertical = 8.dp, horizontal = 2.dp)
                .padding(end = 6.dp, bottom = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 6.dp, y = 6.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF111111))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFFFFFBF0))
                    .border(3.2.dp, Color(0xFF111111), RoundedCornerShape(24.dp))
            ) {
                Box(modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)) {
                    NeoBrutalCartoonSticker(
                        kind = BrutalStickerKind.STARBURST,
                        size = 38.dp,
                        primaryColor = Color(0xFFFF4D9E),
                        rotationDeg = 12f
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 22.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier.graphicsLayer {
                            scaleX = pulseBeat
                            scaleY = pulseBeat
                        }
                    ) {
                        Text(
                            text = "${animMin.value.roundToInt()}",
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 84.sp,
                                letterSpacing = (-2).sp
                            ),
                            color = Color(0xFF111111),
                            maxLines = 1
                        )
                    }
                    OrngPillBadge(
                        text = "REAL MINUTES LISTENED IN ${data.yearLabel}",
                        bgColor = Color(0xFF111111),
                        contentColor = Color(0xFFCCFF00),
                        useMono = true
                    )
                    Text(
                        text = "≈ ${String.format(Locale.US, "%.1f", data.totalMinutes / 60f)} HOURS OF PURE HI-FI SOUND",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = Color(0xFF111111)
                    )
                }
            }
        }

        // Elastic Rising Neo-Brutal Stat Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = statsRise.value.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            WrappedStatPill("TOTAL PLAYS", "${data.totalPlays}", Color(0xFFFFFBF0), Modifier.weight(1f))
            WrappedStatPill("ARTISTS", "${data.uniqueArtists}", Color(0xFFFF9DE2), Modifier.weight(1f))
            WrappedStatPill("TRACKS", "${data.uniqueTracks}", Color(0xFF7CD4FF), Modifier.weight(1f))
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
    val vinylEnter = remember { Animatable(0f) }
    LaunchedEffect(top?.first?.id) {
        vinylEnter.animateTo(1f, spring(dampingRatio = 0.56f, stiffness = 260f))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OrngPillBadge(text = theme.kicker, bgColor = Color(0xFF111111), contentColor = Color(0xFFFFD84D), useMono = true)
                Text(
                    text = "One song owned\nyour replay button.",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        lineHeight = 29.sp
                    ),
                    color = Color(0xFF111111)
                )
            }
            ReplayComicBubble(
                text = "ON REPEAT!!",
                bgColor = Color(0xFFFF4D9E),
                textColor = Color(0xFFFFFBF0),
                rotationDeg = 7f
            )
        }

        if (top == null) {
            Box(modifier = Modifier.fillMaxWidth().padding(end = 5.dp, bottom = 5.dp)) {
                Box(modifier = Modifier.matchParentSize().offset(x = 5.dp, y = 5.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xFF111111)))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFFFFFBF0))
                        .border(3.dp, Color(0xFF111111), RoundedCornerShape(22.dp))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BounzeMascotCanvas(
                        mood = BounzyMood.SINGING_KARAOKE,
                        accentColor = Color(0xFFCCFF00),
                        secondaryColor = Color(0xFFFF4D9E),
                        stableBodyColor = true,
                        modifier = Modifier.size(128.dp)
                    )
                    Text(
                        text = "NO #1 ANTHEM YET",
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                        color = Color(0xFF111111)
                    )
                    Text(
                        text = "Spin your favorite tracks in BOUNZE! and your real #1 song will take center stage here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF282B36),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            val (track, count) = top
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(vertical = 6.dp)
            ) {
                // Hero Album Sleeve + Peeking Pure Black 180g Vinyl + Singing Cartoon Bounzy perched on corner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(236.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Peeking Pure Glossy Black LP on right (zero ugly outer rim!)
                    Box(
                        modifier = Modifier
                            .offset(x = (54f * vinylEnter.value).dp)
                            .size(196.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val r = size.minDimension * 0.495f
                            val c = Offset(size.width * 0.5f, size.height * 0.5f)
                            drawCircle(Color(0xFF07080B), r, c)
                            rotate(slowSpin, c) {
                                for (g in 1..11) {
                                    val frac = 0.42f + g * 0.048f
                                    drawCircle(
                                        color = Color.White.copy(alpha = if (g % 3 == 0) 0.12f else 0.05f),
                                        radius = r * frac,
                                        center = c,
                                        style = Stroke(width = if (g % 3 == 0) 1.4.dp.toPx() else 0.85.dp.toPx())
                                    )
                                }
                                drawCircle(Color(0xFFFF4D9E), r * 0.34f, c)
                            }
                            drawCircle(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.20f),
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.14f),
                                        Color.Transparent
                                    ),
                                    start = Offset(c.x - r, c.y - r),
                                    end = Offset(c.x + r, c.y + r)
                                ),
                                radius = r * 0.98f,
                                center = c
                            )
                            drawCircle(Color(0xFFFFFBF0), r * 0.09f, c)
                            drawCircle(Color(0xFF111111), r * 0.045f, c)
                        }
                    }
                    // #1 Album Art Sleeve overlapping cleanly on left
                    Box(modifier = Modifier.offset(x = (-34).dp).padding(end = 6.dp, bottom = 6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(196.dp)
                                .offset(x = 6.dp, y = 6.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0xFF111111))
                        )
                        Box(
                            modifier = Modifier
                                .size(196.dp)
                                .graphicsLayer {
                                    scaleX = 0.97f + (pulseBeat - 0.94f) * 0.25f
                                    scaleY = 0.97f + (pulseBeat - 0.94f) * 0.25f
                                }
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0xFFFFFBF0))
                                .border(3.2.dp, Color(0xFF111111), RoundedCornerShape(20.dp))
                        ) {
                            if (!track.artUri.isNullOrBlank()) {
                                AsyncImage(
                                    model = track.artUri,
                                    contentDescription = track.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                GenerativeAlbumCover(track = track, size = 196.dp, cornerRadius = 20.dp)
                            }
                            Box(modifier = Modifier.align(Alignment.TopStart).padding(8.dp)) {
                                OrngPillBadge(text = "#1", bgColor = Color(0xFF111111), contentColor = Color(0xFFCCFF00), useMono = true)
                            }
                        }
                    }
                    // Animated Singing Cartoon Bounzy rocking out beside your #1 Vinyl
                    BounzeMascotCanvas(
                        mood = BounzyMood.SINGING_KARAOKE,
                        accentColor = Color(0xFFCCFF00),
                        secondaryColor = Color(0xFFFF4D9E),
                        stableBodyColor = true,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = (-6).dp, y = 4.dp)
                            .size(90.dp)
                    )
                }

                Box(modifier = Modifier.fillMaxWidth().padding(end = 5.dp, bottom = 5.dp)) {
                    Box(modifier = Modifier.matchParentSize().offset(x = 5.dp, y = 5.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFF111111)))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFFFFFBF0))
                            .border(2.8.dp, Color(0xFF111111), RoundedCornerShape(18.dp))
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = Color(0xFF111111),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = Color(0xFF334155),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OrngPillBadge(
                                text = "$count REAL PLAYS",
                                bgColor = Color(0xFF111111),
                                contentColor = Color(0xFFCCFF00),
                                useMono = true
                            )
                            BrutalMechanicalButton(
                                onClick = { onPlayTrack(track) },
                                containerColor = Color(0xFFCCFF00),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "PLAY NOW",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                        color = Color(0xFF111111)
                                    )
                                }
                            }
                        }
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
    val rowAnims = remember(data.topTracks.size) { List(data.topTracks.size.coerceAtLeast(1)) { Animatable(0f) } }
    LaunchedEffect(data.topTracks) {
        rowAnims.forEachIndexed { idx, a ->
            launch {
                delay(idx * 75L)
                a.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 320f))
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // DJ Bounzy Hosting the Heavy Rotation Countdown
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OrngPillBadge(text = theme.kicker, bgColor = Color(0xFF111111), contentColor = Color(0xFF7CD4FF), useMono = true)
                Text(
                    text = "Your Heavy Rotation",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = Color(0xFF111111)
                )
            }
            Box(contentAlignment = Alignment.TopCenter) {
                BounzeMascotCanvas(
                    mood = BounzyMood.DJ_SCRATCH,
                    accentColor = Color(0xFFCCFF00),
                    secondaryColor = Color(0xFFFF4D9E),
                    stableBodyColor = true,
                    modifier = Modifier.padding(top = 14.dp).size(78.dp)
                )
                ReplayComicBubble(text = "TOP 5 CRATE!", bgColor = Color(0xFF7CD4FF), rotationDeg = -5f)
            }
        }

        if (data.topTracks.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().padding(end = 5.dp, bottom = 5.dp)) {
                Box(modifier = Modifier.matchParentSize().offset(x = 5.dp, y = 5.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFF111111)))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFFFFFBF0))
                        .border(2.8.dp, Color(0xFF111111), RoundedCornerShape(18.dp))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Play tracks to build your real Top 5 Countdown!",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF111111),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            val rankAccents = listOf(Color(0xFFCCFF00), Color(0xFFFFFBF0), Color(0xFFFFFBF0), Color(0xFFFFFBF0), Color(0xFFFFFBF0))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                data.topTracks.forEachIndexed { idx, (tr, cnt) ->
                    val isFirst = idx == 0
                    val p = rowAnims.getOrNull(idx)?.value ?: 1f
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                alpha = p
                                translationX = (1f - p) * 64f
                            }
                            .padding(end = 4.dp, bottom = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = 4.dp, y = 4.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF111111))
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(rankAccents[idx % rankAccents.size])
                                .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                                .bouncyClick { onPlayTrack(tr) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(Color(0xFF111111)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "0${idx + 1}",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = if (isFirst) Color(0xFFCCFF00) else Color(0xFFFFFBF0)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF141820))
                                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                            ) {
                                if (!tr.artUri.isNullOrBlank()) {
                                    AsyncImage(
                                        model = tr.artUri,
                                        contentDescription = tr.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    GenerativeAlbumCover(track = tr, size = 48.dp, cornerRadius = 10.dp)
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = tr.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                    color = Color(0xFF111111),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = tr.artist,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color(0xFF334155),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OrngPillBadge(
                                text = "${cnt}×",
                                bgColor = if (isFirst) Color(0xFF111111) else Color(0xFFFFD84D),
                                contentColor = if (isFirst) Color(0xFFCCFF00) else Color(0xFF111111),
                                useMono = true
                            )
                        }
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
    val barGrow = remember(data.topArtists) { Animatable(0f) }
    LaunchedEffect(data.topArtists) {
        barGrow.animateTo(1f, tween(850, easing = FastOutSlowInEasing))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OrngPillBadge(text = theme.kicker, bgColor = Color(0xFF111111), contentColor = Color(0xFFFF9DE2), useMono = true)
                Text(
                    text = "Headliners Who\nDefined Your Sound",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        lineHeight = 29.sp
                    ),
                    color = Color(0xFF111111)
                )
            }
            Box(contentAlignment = Alignment.TopCenter) {
                BounzeMascotCanvas(
                    mood = BounzyMood.CROWN_CHAMPION,
                    accentColor = Color(0xFFFFD84D),
                    secondaryColor = Color(0xFFFF4D9E),
                    stableBodyColor = true,
                    modifier = Modifier.padding(top = 14.dp).size(80.dp)
                )
                ReplayComicBubble(text = "SUPERFAN!!", bgColor = Color(0xFFCCFF00), rotationDeg = 5f)
            }
        }

        val leadArtist = data.topArtists.firstOrNull()
        if (leadArtist != null) {
            val leadTrack = artistCoverLookup[leadArtist.first.trim().lowercase(Locale.US)]
            Box(modifier = Modifier.fillMaxWidth().padding(end = 5.dp, bottom = 5.dp)) {
                Box(modifier = Modifier.matchParentSize().offset(x = 5.dp, y = 5.dp).clip(RoundedCornerShape(20.dp)).background(Color(0xFF111111)))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFFFFFBF0))
                        .border(3.dp, Color(0xFF111111), RoundedCornerShape(20.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFFCCFF00))
                            .border(2.8.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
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
                                BounzeMascotCanvas(mood = BounzyMood.SHADES_COOL, stableBodyColor = true, modifier = Modifier.size(58.dp))
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        OrngPillBadge(text = "★ #1 TOP ARTIST", bgColor = Color(0xFF111111), contentColor = Color(0xFFCCFF00), useMono = true)
                        Text(
                            text = leadArtist.first,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = Color(0xFF111111),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${leadArtist.second} REAL PLAYS",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = Color(0xFF334155)
                        )
                    }
                }
            }
        }

        if (data.topArtists.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFFFFFBF0))
                    .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(18.dp))
                    .padding(18.dp)
            ) {
                Text(
                    text = "Listen to artists in your library to reveal your real Hall of Fame.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFF111111)
                )
            }
        } else {
            Box(modifier = Modifier.fillMaxWidth().padding(end = 5.dp, bottom = 5.dp)) {
                Box(modifier = Modifier.matchParentSize().offset(x = 5.dp, y = 5.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFF111111)))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFFFFFBF0))
                        .border(2.8.dp, Color(0xFF111111), RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    data.topArtists.forEachIndexed { idx, (artist, cnt) ->
                        val frac = ((cnt.toFloat() / maxCnt.toFloat()).coerceIn(0.16f, 1f) * barGrow.value).coerceIn(0.05f, 1f)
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
                                    color = Color(0xFF111111),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "$cnt PLAYS",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = Color(0xFF111111)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(14.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFE5DFCE))
                                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(6.dp))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(frac)
                                        .background(barCol)
                                )
                            }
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
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OrngPillBadge(text = theme.kicker, bgColor = Color(0xFF111111), contentColor = Color(0xFFCCFF00), useMono = true)
            Text(
                text = "Your Sonic DNA & Tempo",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black
                ),
                color = Color(0xFF111111)
            )
        }

        // Kinetic Cartoon Disco Bounzy Stage + Spinning Sunburst & Orbiting BPM Badge
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(238.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(228.dp)) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val r = size.minDimension * 0.44f
                val ink = Color(0xFF111111)

                // Spinning 12-ray sunburst burst behind dancing Bounzy
                rotate(wavePhase * 18f, pivot = Offset(cx, cy)) {
                    val starPath = Path()
                    val pts = 24
                    for (i in 0 until pts) {
                        val ang = (i * PI / 12.0)
                        val rr = if (i % 2 == 0) r * 1.04f * pulseBeat else r * 0.78f
                        val px = cx + (cos(ang) * rr).toFloat()
                        val py = cy + (sin(ang) * rr).toFloat()
                        if (i == 0) starPath.moveTo(px, py) else starPath.lineTo(px, py)
                    }
                    starPath.close()
                    drawPath(starPath, Color(0xFFCCFF00))
                    drawPath(starPath, ink, style = Stroke(3.dp.toPx(), join = StrokeJoin.Round))
                }
                drawCircle(Color(0xFF111111), radius = r * 0.64f, center = Offset(cx + 4.dp.toPx(), cy + 4.dp.toPx()))
                drawCircle(Color(0xFFFF9DE2), radius = r * 0.64f, center = Offset(cx, cy))
                drawCircle(ink, radius = r * 0.64f, center = Offset(cx, cy), style = Stroke(3.dp.toPx()))
            }

            BounzeMascotCanvas(
                mood = if (data.avgBpm >= 122) BounzyMood.DISCO_FEVER else BounzyMood.SYNTH_KEYTAR,
                accentColor = Color(0xFFFFFBF0),
                secondaryColor = Color(0xFF7CD4FF),
                stableBodyColor = true,
                modifier = Modifier.size(134.dp)
            )

            // Floating BPM & Fidelity comic badges hugging the stage
            ReplayComicBubble(
                text = if (data.avgBpm > 0) "${data.avgBpm} AVG BPM!" else "HI-FI FLOW!",
                bgColor = Color(0xFF111111),
                textColor = Color(0xFFCCFF00),
                rotationDeg = -7f,
                modifier = Modifier.align(Alignment.TopStart).padding(start = 12.dp, top = 8.dp)
            )
            ReplayComicBubble(
                text = "${data.losslessPercent}% HI-RES!",
                bgColor = Color(0xFFFFD84D),
                textColor = Color(0xFF111111),
                rotationDeg = 7f,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = 6.dp)
            )
        }

        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                WrappedStatPill("HI-RES LOSSLESS", "${data.losslessPercent}%", Color(0xFFCCFF00), Modifier.weight(1f))
                WrappedStatPill("UNIQUE ARTISTS", "${data.uniqueArtists}", Color(0xFFFFD84D), Modifier.weight(1f))
            }

            Text(
                text = "TOP GENRE SIGNATURES",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, letterSpacing = 1.4.sp),
                color = Color(0xFF111111)
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val genres = data.topGenres.ifEmpty { listOf("Hi-Fi Audio" to 1) }
                val colors = listOf(Color(0xFFCCFF00), Color(0xFF7CD4FF), Color(0xFFFF9DE2), Color(0xFFFFD84D), Color(0xFF9EFFC3))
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
    val clockGrow = remember(data.hourlyDistribution) { Animatable(0f) }
    LaunchedEffect(data.hourlyDistribution) {
        clockGrow.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
    }
    val personaMood = remember(data.personaTitle) {
        when {
            data.personaTitle.contains("AUDIOPHILE", true) -> BounzyMood.CONDUCTOR_MAESTRO
            data.personaTitle.contains("HIGH-VOLTAGE", true) -> BounzyMood.RAVE_BASS_DROP
            data.personaTitle.contains("MIDNIGHT", true) -> BounzyMood.STAR_GAZER
            data.personaTitle.contains("EXPLORER", true) -> BounzyMood.SKATEBOARD_CRUISE
            else -> BounzyMood.HEART_EYES_LOVE
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OrngPillBadge(text = theme.kicker, bgColor = Color(0xFF111111), contentColor = Color(0xFFFFD84D), useMono = true)
            Text(
                text = data.personaTitle,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black,
                    lineHeight = 36.sp
                ),
                color = Color(0xFF111111)
            )
        }

        // Expressive Persona Cartoon Bounzy Spotlight Card with Comic Speech Bubble
        Box(modifier = Modifier.fillMaxWidth().padding(end = 5.dp, bottom = 5.dp)) {
            Box(modifier = Modifier.matchParentSize().offset(x = 5.dp, y = 5.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xFF111111)))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFFFFFBF0))
                    .border(3.dp, Color(0xFF111111), RoundedCornerShape(22.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(contentAlignment = Alignment.TopCenter) {
                    BounzeMascotCanvas(
                        mood = personaMood,
                        accentColor = Color(0xFFCCFF00),
                        secondaryColor = Color(0xFFFF4D9E),
                        stableBodyColor = true,
                        modifier = Modifier.padding(top = 14.dp).size(94.dp)
                    )
                    ReplayComicBubble(text = "SO YOU!!", bgColor = Color(0xFFFF9DE2), rotationDeg = -6f)
                }
                Text(
                    text = data.personaTagline,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, lineHeight = 20.sp),
                    color = Color(0xFF111111),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Animated 24-Hour Listening Mechanical Equalizer Console
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "24-HOUR SOUND CLOCK",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp),
                    color = Color(0xFF111111)
                )
                OrngPillBadge(
                    text = data.peakHourLabel.uppercase(Locale.US),
                    bgColor = Color(0xFF111111),
                    contentColor = Color(0xFFCCFF00),
                    useMono = true
                )
            }
            val maxHr = (data.hourlyDistribution.maxOrNull() ?: 1).coerceAtLeast(1)
            Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
                Box(modifier = Modifier.matchParentSize().offset(x = 4.dp, y = 4.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFF111111)))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(114.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF111111))
                        .border(2.8.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    for (hr in 0 until 24) {
                        val v = data.hourlyDistribution.getOrElse(hr) { 0 }
                        val frac = ((v.toFloat() / maxHr.toFloat()).coerceIn(0.10f, 1f) * clockGrow.value).coerceIn(0.06f, 1f)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(frac)
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(
                                    when {
                                        frac >= 0.72f -> Color(0xFFCCFF00)
                                        frac >= 0.45f -> Color(0xFFFF4D9E)
                                        else -> Color(0xFF7CD4FF)
                                    }
                                )
                        )
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("12AM", "6AM", "12PM", "6PM", "11PM").forEach { hrLbl ->
                    Text(hrLbl, style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp), color = Color(0xFF111111))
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
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OrngPillBadge(text = theme.kicker, bgColor = Color(0xFF111111), contentColor = Color(0xFF9EFFC3), useMono = true)
            Text(
                text = "Live Song Radar & Vault",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black
                ),
                color = Color(0xFF111111)
            )
        }

        // Live Sweeping Sonar Radar with Detective Bounzy right in the center
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(198.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(194.dp)) {
                val c = Offset(size.width * 0.5f, size.height * 0.5f)
                val maxR = size.minDimension * 0.48f
                drawCircle(Color(0xFF111111), radius = maxR, center = Offset(c.x + 4.dp.toPx(), c.y + 4.dp.toPx()))
                drawCircle(Color(0xFF141824), radius = maxR, center = c)
                drawCircle(Color(0xFF111111), radius = maxR, center = c, style = Stroke(3.dp.toPx()))
                // Sweeping neon lime sonar beam
                rotate((wavePhase * 180f / PI.toFloat()), pivot = c) {
                    drawArc(
                        color = Color(0xFFCCFF00).copy(alpha = 0.28f),
                        startAngle = -52f,
                        sweepAngle = 52f,
                        useCenter = true,
                        topLeft = Offset(c.x - maxR * 0.94f, c.y - maxR * 0.94f),
                        size = Size(maxR * 1.88f, maxR * 1.88f)
                    )
                    drawLine(
                        color = Color(0xFFCCFF00),
                        start = c,
                        end = Offset(c.x + maxR * 0.94f, c.y),
                        strokeWidth = 2.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                for (ring in 1..3) {
                    val p = ((wavePhase / (2f * PI.toFloat())) + ring * 0.33f) % 1f
                    drawCircle(
                        color = Color(0xFFCCFF00).copy(alpha = (1f - p) * 0.65f),
                        radius = maxR * 0.28f + p * maxR * 0.68f,
                        center = c,
                        style = Stroke(width = 2.2.dp.toPx())
                    )
                }
            }
            BounzeMascotCanvas(
                mood = BounzyMood.SEARCH_DETECTIVE,
                accentColor = Color(0xFFCCFF00),
                secondaryColor = Color(0xFF7CD4FF),
                forceLightRim = true,
                stableBodyColor = true,
                modifier = Modifier.size(102.dp)
            )
            ReplayComicBubble(
                text = "ID'D IT!",
                bgColor = Color(0xFFCCFF00),
                rotationDeg = 8f,
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 18.dp, top = 6.dp)
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            WrappedStatPill("SONGS DETECTED", "${data.detectedSongsCount}", Color(0xFFFFD84D), Modifier.weight(1f))
            WrappedStatPill("LIBRARY VAULT", "$totalLibraryTracks", Color(0xFFFFFBF0), Modifier.weight(1f))
        }

        if (recentDetections.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "RECENT RADAR MATCHES",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                    color = Color(0xFF111111)
                )
                recentDetections.forEach { det ->
                    Box(modifier = Modifier.fillMaxWidth().padding(end = 3.dp, bottom = 3.dp)) {
                        Box(modifier = Modifier.matchParentSize().offset(x = 3.dp, y = 3.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF111111)))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFFFFBF0))
                                .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(det.title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(det.artist, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color(0xFF334155), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OrngPillBadge(text = "ID'D", bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF111111), useMono = true)
                        }
                    }
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
                Box(modifier = Modifier.matchParentSize().offset(x = 4.dp, y = 4.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFF111111)))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFFFFBF0))
                        .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                        .padding(14.dp)
                ) {
                    Text(
                        text = "Tap Song Detector in Now Playing, Radio, or TV to identify any track playing around you! Every match logs straight into your Replay.",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFF111111)
                    )
                }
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
    onSavePng: () -> Unit,
    onSaveMp4: () -> Unit,
    onShareIgImage: () -> Unit,
    onShareIgAnimated: () -> Unit,
    onShareGeneric: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val allLayouts = ReplayShareLayout.entries
    val curLayoutIdx = allLayouts.indexOf(selectedLayout).coerceAtLeast(0)

    // Live exact-render 9:16 preview of the brand-new Cartoon Neo-Brutalist 1080×1920 Poster
    var previewBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(data, selectedLayout) {
        val rendered = withContext(Dispatchers.Default) {
            runCatching {
                BounzeReplayStoryExporter.renderStoryBitmap(
                    data = data,
                    layout = selectedLayout,
                    cardIndex = curLayoutIdx,
                    width = 432,
                    height = 768,
                    context = context
                )
            }.getOrNull()
        }
        val old = previewBitmap
        previewBitmap = rendered
        if (old != null && old !== rendered) {
            runCatching { if (!old.isRecycled) old.recycle() }
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            val bmp = previewBitmap
            previewBitmap = null
            if (bmp != null && !bmp.isRecycled) runCatching { bmp.recycle() }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            OrngPillBadge(text = theme.kicker, bgColor = Color(0xFF111111), contentColor = Color(0xFFCCFF00), useMono = true)
            Text(
                text = "Save & Flex Your ${data.yearLabel} Poster",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black
                ),
                color = Color(0xFF111111)
            )
        }

        // 5 Collector Poster Edition Keycaps
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            allLayouts.forEach { layout ->
                val selected = layout == selectedLayout
                Box(modifier = Modifier.padding(end = 2.dp, bottom = 2.dp)) {
                    Box(modifier = Modifier.matchParentSize().offset(x = 2.5.dp, y = 2.5.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF111111)))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) Color(0xFF111111) else Color(0xFFFFFBF0))
                            .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                            .bouncyClick { onSelectLayout(layout) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = layout.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                            color = if (selected) Color(0xFFCCFF00) else Color(0xFF111111),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // HUGE CENTER-STAGE 9:16 LIVE POSTER SHOWCASE + Left/Right Cycle Arrows + Peeking Bounzy Mascot
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Prev Poster Arrow
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(Color(0xFFFFFBF0))
                        .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(11.dp))
                        .bouncyClick {
                            val prev = (curLayoutIdx - 1 + allLayouts.size) % allLayouts.size
                            onSelectLayout(allLayouts[prev])
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous Poster", tint = Color(0xFF111111))
                }

                // Giant Tilted 9:16 Rendered Collector Poster with Hard Neo-Brutal Shadow + Peeking Cartoon Bounzy
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .graphicsLayer { rotationZ = -1.2f }
                            .padding(end = 6.dp, bottom = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(196.dp)
                                .aspectRatio(9f / 16f)
                                .offset(x = 6.dp, y = 6.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xFF111111))
                        )
                        Box(
                            modifier = Modifier
                                .width(196.dp)
                                .aspectRatio(9f / 16f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xFF111111))
                                .border(3.dp, Color(0xFF111111), RoundedCornerShape(18.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            val bmp = previewBitmap
                            if (bmp != null && !bmp.isRecycled) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "${selectedLayout.label} Preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                BounzeMascotCanvas(mood = BounzyMood.PAINTING_STUDIO, stableBodyColor = true, modifier = Modifier.size(64.dp))
                            }
                        }
                    }

                    // Peeking Bounzy Mascot & Comic Stamp on the Poster Corner
                    BounzeMascotCanvas(
                        mood = if (isExporting) BounzyMood.RUNNING else BounzyMood.CELEBRATE,
                        accentColor = Color(0xFFCCFF00),
                        secondaryColor = Color(0xFFFF4D9E),
                        stableBodyColor = true,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 22.dp, y = 8.dp)
                            .size(68.dp)
                    )
                    ReplayComicBubble(
                        text = if (isExporting) "SAVING!!" else "FLEX IT!!",
                        bgColor = Color(0xFFFFD84D),
                        rotationDeg = 8f,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 20.dp, y = (-6).dp)
                    )
                }

                // Next Poster Arrow
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(Color(0xFFFFFBF0))
                        .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(11.dp))
                        .bouncyClick {
                            val next = (curLayoutIdx + 1) % allLayouts.size
                            onSelectLayout(allLayouts[next])
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Next Poster", tint = Color(0xFF111111))
                }
            }
        }

        // Clean 2-Row Save & Share Studio Actions
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                BrutalMechanicalButton(
                    onClick = onSavePng,
                    containerColor = Color(0xFFCCFF00),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 12.dp, horizontal = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                        Text(
                            text = if (isExporting) "SAVING…" else "SAVE PNG",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = Color(0xFF111111),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                BrutalMechanicalButton(
                    onClick = onSaveMp4,
                    containerColor = Color(0xFFFFD84D),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 12.dp, horizontal = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.Movie, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                        Text(
                            text = if (isExporting) "ENCODING…" else "SAVE MP4 REEL",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = Color(0xFF111111),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BrutalMechanicalButton(
                    onClick = onShareIgImage,
                    containerColor = Color(0xFFFF9DE2),
                    modifier = Modifier.weight(1.25f),
                    contentPadding = PaddingValues(vertical = 11.dp, horizontal = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(15.dp))
                        Text(
                            text = "IG STORY",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = Color(0xFF111111),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                BrutalMechanicalButton(
                    onClick = onShareIgAnimated,
                    containerColor = Color(0xFFC7B8FF),
                    modifier = Modifier.weight(1.15f),
                    contentPadding = PaddingValues(vertical = 11.dp, horizontal = 8.dp)
                ) {
                    Text(
                        text = "SHARE MP4",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = Color(0xFF111111),
                        maxLines = 1,
                        softWrap = false
                    )
                }
                BrutalMechanicalButton(
                    onClick = onShareGeneric,
                    containerColor = Color(0xFF7CD4FF),
                    modifier = Modifier.weight(0.95f),
                    contentPadding = PaddingValues(vertical = 11.dp, horizontal = 8.dp)
                ) {
                    Text(
                        text = "MORE",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = Color(0xFF111111),
                        maxLines = 1,
                        softWrap = false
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
    Box(modifier = modifier.padding(end = 4.dp, bottom = 4.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 4.dp, y = 4.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF111111))
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(accent)
                .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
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
                color = Color(0xFF111111),
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 8.5.sp
                ),
                color = Color(0xFF111111),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
