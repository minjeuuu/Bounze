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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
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

        // 1. Yearly Replay: Ready starting December 1 through January 15!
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
            val qNum = ((month / 3) + 1)
            candidates.add(ReadyReplayTrigger(ReplayPeriod.QUARTERLY, "quarterly_${year}_Q$qNum", year))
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
 *  - Stage 1: Interactive Holographic Foil Booster Pack tear-open intro
 *  - Stage 2: 8 Full-Bleed Kinetic Editorial Story Slides (ZERO bottom nav buttons — pure tap left/right!)
 *  - Clean minimal top story progress bar + pause/close icons only
 *  - Dedicated Finale Share Studio for 4 selectable 1080×1920 IG Story PNG layouts + Animated MP4 Clip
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

    val selectedPeriod = initialPeriod
    val selectedYear = initialYear
    val periodSpec = remember(selectedPeriod) { buildReplayPeriodThemeSpec(selectedPeriod) }
    val data = remember(tracks, history, selectedPeriod, selectedYear) {
        BounzeReplayAnalyzer.buildReplay(tracks, history, selectedPeriod, selectedYear)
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

    val slideThemes = periodSpec.slideThemes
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

    fun saveReplayToGallery(layout: ReplayShareLayout, animatedVideo: Boolean) {
        if (isExporting) return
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
        val posterBg = if (packState != "STORY_OPEN") periodSpec.packBackdrop else activeTheme.bgTop

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(posterBg)
        ) {
            // 100% Pure Neo-Brutalism Print-Zine Backdrop (Halftone Dot Matrix + Bold Ink Geometric Rings & Zine Stripes — ZERO Glass!)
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

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = statusTop + 10.dp, bottom = navBottom + 14.dp, start = 16.dp, end = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 1. CHUNKY NEO-BRUTAL TOP STORY PROGRESS SEGMENTS (Solid Ink & Cream — ZERO Glass!)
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

                // 2. SOLID NEO-BRUTAL STAMP HEADER + MECHANICAL KEYCAP CONTROLS
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp),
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

                // Automatic Date-Driven Replay Edition — NO manual Weekly/Monthly/Quarterly/Yearly buttons!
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
                            periodSpec = periodSpec,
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

                // Pure Full-Screen Editorial Story Experience: NO bottom button bar clutter!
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
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OrngPillBadge(
                text = "${periodSpec.editionName} · ${data.yearLabel}",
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

        // Solid Neo-Brutalist Collector Booster Pack (Distinct Theme Per Period — ZERO Glass!)
        Box(
            modifier = Modifier
                .widthIn(max = 306.dp)
                .fillMaxWidth(0.84f)
                .height(392.dp)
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
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF111111))
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFFFFFBF0))
                    .border(3.2.dp, Color(0xFF111111), RoundedCornerShape(24.dp))
            ) {
                // Rip-open top strip
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .offset(y = lidOffsetY.dp)
                        .background(Color(0xFF111111))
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
                            color = periodSpec.headerPillInk,
                            start = Offset(0f, size.height - 3.dp.toPx()),
                            end = Offset(size.width * tearProgress.coerceAtLeast(0.18f), size.height - 3.dp.toPx()),
                            strokeWidth = 4.dp.toPx()
                        )
                    }
                    Text(
                        text = if (isRipping) "UNPACKING ${data.periodLabel}…" else "SLIDE OR TAP TO UNPACK →",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        ),
                        color = periodSpec.headerPillInk,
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
                        OrngPillBadge(text = data.yearLabel, bgColor = periodSpec.packBadgeA, contentColor = Color(0xFF111111), useMono = true)
                        OrngPillBadge(text = data.periodSubtitle, bgColor = periodSpec.packBadgeB, contentColor = Color(0xFF111111), useMono = true)
                    }

                    Box(
                        modifier = Modifier
                            .size(156.dp)
                            .clip(RoundedCornerShape(32.dp))
                            .background(periodSpec.packHeroBg)
                            .border(3.2.dp, Color(0xFF111111), RoundedCornerShape(32.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        BounzeMascotCanvas(
                            mood = if (isRipping) periodSpec.packMascotRip else periodSpec.packMascotIdle,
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
                    text = "SWIPE OR TAP PACK TO UNSEAL ${data.periodLabel}",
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
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OrngPillBadge(text = theme.kicker, bgColor = Color(0xFF111111), contentColor = Color(0xFFCCFF00), useMono = true)
            Text(
                text = "You didn't just listen.\nYou lived inside the sound.",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black,
                    lineHeight = 34.sp
                ),
                color = Color(0xFF111111)
            )
        }

        // Giant Neo-Brutal Poster Counter Box (Solid Cream Paper + Hard 6dp Ink Shadow — ZERO Glass!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 2.dp)
                .padding(end = 6.dp, bottom = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 6.dp, y = 6.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF111111))
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFFFFFBF0))
                    .border(3.dp, Color(0xFF111111), RoundedCornerShape(22.dp))
                    .padding(vertical = 22.dp, horizontal = 16.dp),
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
                            fontSize = 82.sp,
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
                    text = "≈ ${String.format(Locale.US, "%.1f", data.totalMinutes / 60f)} HOURS OF PURE AUDIO",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                    color = Color(0xFF111111)
                )
            }
        }

        // Pure Neo-Brutal Solid Stat Row
        Row(
            modifier = Modifier.fillMaxWidth(),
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
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OrngPillBadge(text = theme.kicker, bgColor = Color(0xFF111111), contentColor = Color(0xFFFFD84D), useMono = true)
            Text(
                text = "One song owned your replay button.",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black
                ),
                color = Color(0xFF111111)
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
                        mood = BounzyMood.DANCING_GROOVE,
                        accentColor = Color(0xFFCCFF00),
                        secondaryColor = Color(0xFFFF4D9E),
                        modifier = Modifier.size(120.dp)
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
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                // Hero Album Cover with Crisp Neo-Brutal Spinning Vinyl & Hard Ink Shadow!
                Box(contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(236.dp)) {
                        rotate(slowSpin) {
                            drawCircle(color = Color(0xFF111111), radius = size.minDimension * 0.48f)
                            drawCircle(color = Color(0xFFCCFF00), radius = size.minDimension * 0.48f, style = Stroke(width = 3.5.dp.toPx()))
                            for (g in 1..3) {
                                drawCircle(color = Color(0xFFFFFBF0).copy(alpha = 0.25f), radius = size.minDimension * (0.30f + g * 0.05f), style = Stroke(width = 1.6.dp.toPx()))
                            }
                        }
                    }
                    Box(modifier = Modifier.padding(end = 6.dp, bottom = 6.dp)) {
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
                                    scaleX = 0.98f + (pulseBeat - 0.94f) * 0.25f
                                    scaleY = 0.98f + (pulseBeat - 0.94f) * 0.25f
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
                        }
                    }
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                data.topTracks.forEachIndexed { idx, (tr, cnt) ->
                    val isFirst = idx == 0
                    Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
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
                                .background(if (isFirst) Color(0xFFCCFF00) else Color(0xFFFFFBF0))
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OrngPillBadge(text = theme.kicker, bgColor = Color(0xFF111111), contentColor = Color(0xFFFF9DE2), useMono = true)
            Text(
                text = "Artists Who Defined Your Year",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black
                ),
                color = Color(0xFF111111)
            )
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
                                BounzeMascotCanvas(mood = BounzyMood.SHADES_COOL, modifier = Modifier.size(58.dp))
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        OrngPillBadge(text = "#1 TOP ARTIST", bgColor = Color(0xFF111111), contentColor = Color(0xFFCCFF00), useMono = true)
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

        // Pure Neo-Brutal Bauhaus Concentric Geometric Sonic Rings (ZERO Blurry Glass Orbs!)
        Box(
            modifier = Modifier
                .size(220.dp)
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val r = size.minDimension * 0.45f
                val dx = cos(wavePhase) * 8.dp.toPx()
                val dy = sin(wavePhase) * 8.dp.toPx()
                val ink = Color(0xFF111111)
                val sw = 3.dp.toPx()

                // Hard ink drop circle behind outer ring
                drawCircle(color = ink, radius = r, center = Offset(cx + 5.dp.toPx(), cy + 5.dp.toPx()))
                drawCircle(color = Color(0xFF7CD4FF), radius = r, center = Offset(cx, cy))
                drawCircle(color = ink, radius = r, center = Offset(cx, cy), style = Stroke(sw))

                drawCircle(color = Color(0xFFFF9DE2), radius = r * 0.80f, center = Offset(cx + dx * 0.6f, cy + dy * 0.6f))
                drawCircle(color = ink, radius = r * 0.80f, center = Offset(cx + dx * 0.6f, cy + dy * 0.6f), style = Stroke(sw))

                drawCircle(color = Color(0xFFCCFF00), radius = r * 0.60f * pulseBeat, center = Offset(cx - dx * 0.4f, cy - dy * 0.4f))
                drawCircle(color = ink, radius = r * 0.60f * pulseBeat, center = Offset(cx - dx * 0.4f, cy - dy * 0.4f), style = Stroke(sw))

                drawCircle(color = ink, radius = r * 0.42f, center = Offset(cx, cy))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (data.avgBpm > 0) "${data.avgBpm}" else "HI-FI",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = Color(0xFFCCFF00)
                )
                Text(
                    text = if (data.avgBpm > 0) "AVG BPM" else "PURE AUDIO",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                    color = Color(0xFFFFFBF0)
                )
            }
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
                    lineHeight = 38.sp
                ),
                color = Color(0xFF111111)
            )
        }

        // Solid Neo-Brutal Mascot Persona Spotlight Card (Hard Ink Shadow — ZERO Glass!)
        Box(modifier = Modifier.fillMaxWidth().padding(end = 5.dp, bottom = 5.dp)) {
            Box(modifier = Modifier.matchParentSize().offset(x = 5.dp, y = 5.dp).clip(RoundedCornerShape(20.dp)).background(Color(0xFF111111)))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFFFFFBF0))
                    .border(3.dp, Color(0xFF111111), RoundedCornerShape(20.dp))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                BounzeMascotCanvas(
                    mood = BounzyMood.CELEBRATE,
                    accentColor = Color(0xFFCCFF00),
                    secondaryColor = Color(0xFFFF4D9E),
                    modifier = Modifier.size(84.dp)
                )
                Text(
                    text = data.personaTagline,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, lineHeight = 20.sp),
                    color = Color(0xFF111111),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 24-Hour Listening Mechanical Equalizer Console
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
                        .height(108.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF111111))
                        .border(2.8.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    for (hr in 0 until 24) {
                        val v = data.hourlyDistribution.getOrElse(hr) { 0 }
                        val frac = (v.toFloat() / maxHr.toFloat()).coerceIn(0.10f, 1f)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(frac)
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(if (frac >= 0.72f) Color(0xFFCCFF00) else Color(0xFFFFD84D))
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
                text = "Live Song Detection & Vault",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black
                ),
                color = Color(0xFF111111)
            )
        }

        // Bold Ink Concentric Song-Detector Radar Visual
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
                        color = Color(0xFF111111).copy(alpha = (1f - p) * 0.72f),
                        radius = size.minDimension * 0.16f + p * size.minDimension * 0.34f,
                        center = c,
                        style = Stroke(width = 3.dp.toPx())
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFFD84D))
                    .border(3.dp, Color(0xFF111111), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(36.dp))
            }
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
                        text = "Tap the Song Detector radar in Now Playing, Radio, or TV to identify any song playing around you — every discovery logs right into your Replay!",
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

    // Live exact-render preview of the chosen 1080×1920 Neo-Brutalist export poster!
    var previewBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(data, selectedLayout) {
        val rendered = withContext(Dispatchers.Default) {
            runCatching {
                BounzeReplayStoryExporter.renderStoryBitmap(
                    data = data,
                    layout = selectedLayout,
                    cardIndex = 0,
                    width = 360,
                    height = 640,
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
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            OrngPillBadge(text = theme.kicker, bgColor = Color(0xFF111111), contentColor = Color(0xFFCCFF00), useMono = true)
            Text(
                text = "Save & Flex Your ${data.yearLabel} Sound",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black
                ),
                color = Color(0xFF111111)
            )
            Text(
                text = "Save high-res 1080×1920 posters or 30fps animated MP4 straight to Gallery, or share to Instagram Stories.",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = Color(0xFF1F2433)
            )
        }

        // 4 Solid Neo-Brutal Layout Selector Keycaps
        FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            ReplayShareLayout.entries.forEach { layout ->
                val selected = layout == selectedLayout
                Box(modifier = Modifier.padding(end = 2.dp, bottom = 2.dp)) {
                    Box(modifier = Modifier.matchParentSize().offset(x = 2.5.dp, y = 2.5.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF111111)))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) Color(0xFFCCFF00) else Color(0xFFFFFBF0))
                            .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                            .bouncyClick { onSelectLayout(layout) }
                            .padding(horizontal = 11.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = layout.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = Color(0xFF111111),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // Live 9:16 Rendered Poster Preview + Scannable Metadata Card (adapts cleanly to every screen size)
        Box(modifier = Modifier.fillMaxWidth().padding(end = 6.dp, bottom = 6.dp)) {
            Box(modifier = Modifier.matchParentSize().offset(x = 6.dp, y = 6.dp).clip(RoundedCornerShape(20.dp)).background(Color(0xFF111111)))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFFFFFBF0))
                    .border(3.dp, Color(0xFF111111), RoundedCornerShape(20.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(104.dp)
                        .aspectRatio(9f / 16f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF111111))
                        .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(12.dp)),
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
                        BounzeMascotCanvas(mood = BounzyMood.CELEBRATE, modifier = Modifier.size(44.dp))
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    OrngPillBadge(text = "${selectedLayout.tag} · 1080×1920", bgColor = Color(0xFF111111), contentColor = Color(0xFFCCFF00), useMono = true)
                    Text(
                        text = data.personaTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                        color = Color(0xFF111111),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${data.totalMinutes} MIN · ${data.totalPlays} PLAYS · ${data.uniqueArtists} ARTISTS",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                        color = Color(0xFF334155),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    RealCode128Barcode(
                        payload = "BNZ-REPLAY-${data.yearLabel}",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(6.dp)),
                        barColor = Color(0xFF111111),
                        backgroundColor = Color.White,
                        maxChars = 16
                    )
                }
            }
        }

        // Direct 1-Tap Save to Gallery Row (PNG + 30fps MP4) + Social Story Share Row
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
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
                            text = if (isExporting) "ENCODING…" else "SAVE MP4",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = Color(0xFF111111),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            BrutalMechanicalButton(
                onClick = onShareIgImage,
                containerColor = Color(0xFFFF9DE2),
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 12.dp, horizontal = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    if (isExporting) {
                        BounzeMascotCanvas(mood = BounzyMood.RUNNING, modifier = Modifier.size(20.dp))
                    } else {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(17.dp))
                    }
                    Text(
                        text = if (isExporting) "EXPORTING STORY…" else "SHARE ${selectedLayout.label} TO IG STORY",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = Color(0xFF111111),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                BrutalMechanicalButton(
                    onClick = onShareIgAnimated,
                    containerColor = Color(0xFFC7B8FF),
                    modifier = Modifier.weight(1.2f),
                    contentPadding = PaddingValues(vertical = 11.dp, horizontal = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.Movie, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                        Text(
                            text = "SHARE MP4",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = Color(0xFF111111),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                BrutalMechanicalButton(
                    onClick = onShareGeneric,
                    containerColor = Color(0xFF7CD4FF),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 11.dp, horizontal = 8.dp)
                ) {
                    Text(
                        text = "SHARE SHEET",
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
