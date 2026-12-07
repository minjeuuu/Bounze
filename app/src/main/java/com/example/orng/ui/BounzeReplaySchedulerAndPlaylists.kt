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
        mascotComment = "Bright hooks and clean transitions all season."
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
    YEARLY_WRAPPED(
        id = "yearly_wrapped",
        title = "YEAR IN REVIEW",
        subtitle = "EVERY TRACK THAT DEFINED YOUR YEAR",
        accentHex = 0xFFFFD23F,
        secondaryHex = 0xFFFF4D6D,
        marqueeBanner = "YEAR IN REVIEW  /  TOP 25  /  AUDIO DNA  /  ",
        mascotComment = "Twelve months of favorites packed into one set."
    )
}

object BounzeReplayScheduleEngine {

    fun getScheduledPopupEdition(nowMillis: Long = System.currentTimeMillis()): ScheduledReplayEdition? {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return when {
            month == 12 -> ScheduledReplayEdition.YEARLY_WRAPPED
            (month == 6 && day >= 25) || (month == 7 && day <= 5) -> ScheduledReplayEdition.MIDYEAR_REWIND
            month == 4 && day in 1..10 -> ScheduledReplayEdition.SPRING_EDITION
            month == 9 && day in 1..10 -> ScheduledReplayEdition.AUTUMN_TAPE
            day in 1..4 -> ScheduledReplayEdition.MONTHLY_DROP
            else -> null
        }
    }

    fun shouldTriggerOrganicLaunchPopup(
        lastDismissedKey: String?,
        nowMillis: Long = System.currentTimeMillis(),
        roll: Float = Random.nextFloat()
    ): ScheduledReplayEdition? {
        val edition = getScheduledPopupEdition(nowMillis) ?: return null
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val key = "${edition.id}_${cal.get(Calendar.YEAR)}_${cal.get(Calendar.MONTH) + 1}"
        if (lastDismissedKey == key) return null
        if (roll > 0.55f) return null
        return edition
    }

    fun buildDynamicMascotComment(topMinutes: Long, topArtist: String, uniqueTracks: Int): String = when {
        topMinutes >= 30_000L -> "$topArtist practically lives in your speakers ($topMinutes mins)."
        topMinutes >= 10_000L -> "$uniqueTracks unique tracks spun loud all season."
        topMinutes >= 2_500L -> "Clean rotation with $topArtist leading the chart."
        else -> "Fresh ears, bold picks, nonstop rotation."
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
