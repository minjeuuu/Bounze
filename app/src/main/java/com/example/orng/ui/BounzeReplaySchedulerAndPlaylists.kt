package com.example.orng.ui

import java.util.Calendar
import kotlin.random.Random

enum class ScheduledReplayEdition(
    val id: String,
    val title: String,
    val subtitle: String,
    val accentHex: Long,
    val secondaryHex: Long,
    val marqueeBanner: String,
    val mascotComment: String
) {
    MONTHLY_DROP(
        id = "monthly_drop",
        title = "MONTHLY RECAP",
        subtitle = "YOUR LAST 30 DAYS IN ROTATION",
        accentHex = 0xFFCCFF00,
        secondaryHex = 0xFFFF5C93,
        marqueeBanner = "MONTHLY RECAP  /  TOP ROTATION  /  ON REPEAT  /  ",
        mascotComment = "One track carried your whole month."
    ),
    SPRING_EDITION(
        id = "spring_edition",
        title = "SPRING MIXTAPE",
        subtitle = "FRESH PICKS & DAYTIME PLAYS",
        accentHex = 0xFF7CD4FF,
        secondaryHex = 0xFFFFD84D,
        marqueeBanner = "SPRING EDITION  /  DAYTIME PLAYS  /  NEW FAVORITES  /  ",
        mascotComment = "Bright hooks and crisp transitions all season."
    ),
    MIDYEAR_REWIND(
        id = "midyear_rewind",
        title = "MID-YEAR REWIND",
        subtitle = "HALFWAY THROUGH THE SOUNDTRACK",
        accentHex = 0xFFFF8A3D,
        secondaryHex = 0xFFCCFF00,
        marqueeBanner = "MID-YEAR REWIND  /  TOP ARTISTS  /  MOST PLAYED  /  ",
        mascotComment = "Half the year gone and your top track barely budged."
    ),
    AUTUMN_TAPE(
        id = "autumn_tape",
        title = "AUTUMN TAPE",
        subtitle = "LATE-NIGHT ALBUMS & DEEP CUTS",
        accentHex = 0xFFC7B8FF,
        secondaryHex = 0xFFFF9F68,
        marqueeBanner = "AUTUMN TAPE  /  AFTER HOURS  /  DEEP CUTS  /  ",
        mascotComment = "Long late-night listening runs on this tape."
    ),
    YEARLY_GALA(
        id = "yearly_gala",
        title = "YEAR IN REVIEW",
        subtitle = "EVERY TRACK THAT DEFINED YOUR YEAR",
        accentHex = 0xFFFFD23F,
        secondaryHex = 0xFFFF4D6D,
        marqueeBanner = "YEAR IN REVIEW  /  TOP 25  /  AUDIO DNA  /  ",
        mascotComment = "Twelve months of favorites packed into one set."
    )
}

object BounzeReplayAutoPopupScheduler {

    data class ScheduledReplayWindow(
        val edition: ScheduledReplayEdition,
        val period: ReplayPeriod,
        val year: Int,
        val windowKey: String
    )

    fun resolveScheduledReplayForToday(cal: Calendar = Calendar.getInstance()): ScheduledReplayWindow {
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return when {
            month == 12 -> ScheduledReplayWindow(
                edition = ScheduledReplayEdition.YEARLY_GALA,
                period = ReplayPeriod.YEARLY,
                year = year,
                windowKey = "YEARLY_$year"
            )
            month == 6 && day in 1..15 -> ScheduledReplayWindow(
                edition = ScheduledReplayEdition.MIDYEAR_REWIND,
                period = ReplayPeriod.QUARTERLY,
                year = year,
                windowKey = "MIDYEAR_$year"
            )
            month == 9 && day in 1..12 -> ScheduledReplayWindow(
                edition = ScheduledReplayEdition.AUTUMN_TAPE,
                period = ReplayPeriod.QUARTERLY,
                year = year,
                windowKey = "AUTUMN_$year"
            )
            month == 4 && day in 1..12 -> ScheduledReplayWindow(
                edition = ScheduledReplayEdition.SPRING_EDITION,
                period = ReplayPeriod.QUARTERLY,
                year = year,
                windowKey = "SPRING_$year"
            )
            else -> ScheduledReplayWindow(
                edition = ScheduledReplayEdition.MONTHLY_DROP,
                period = ReplayPeriod.MONTHLY,
                year = year,
                windowKey = "MONTHLY_${year}_$month"
            )
        }
    }

    fun shouldAutoPopupOnLaunch(
        lastDismissedWindowKey: String?,
        cal: Calendar = Calendar.getInstance(),
        roll: Float = Random.nextFloat()
    ): ScheduledReplayWindow? {
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val inActiveWindow = (month == 12) ||
            (day in 1..5) ||
            (month in listOf(4, 6, 9) && day in 1..12)

        if (!inActiveWindow) return null
        val window = resolveScheduledReplayForToday(cal)
        if (lastDismissedWindowKey == window.windowKey) return null
        if (roll > 0.50f) return null
        return window
    }

    fun generateSavableReplayPlaylists(
        edition: ScheduledReplayEdition,
        year: Int,
        topTrackIds: List<String>,
        lateNightTrackIds: List<String>,
        mostRepeatedTrackIds: List<String>
    ): Map<String, List<String>> {
        val playlists = linkedMapOf<String, List<String>>()
        if (topTrackIds.isNotEmpty()) {
            playlists["${edition.title} $year - Top 25"] = topTrackIds.distinct().take(25)
        }
        if (lateNightTrackIds.isNotEmpty()) {
            playlists["After Hours $year"] = lateNightTrackIds.distinct().take(20)
        }
        if (mostRepeatedTrackIds.isNotEmpty()) {
            playlists["On Repeat $year"] = mostRepeatedTrackIds.distinct().take(15)
        }
        return playlists
    }
}
