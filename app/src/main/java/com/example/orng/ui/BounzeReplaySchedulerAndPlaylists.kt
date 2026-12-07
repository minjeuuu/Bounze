package com.example.orng.ui

import java.util.Calendar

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
        title = "MONTHLY BOUNZE DROP",
        subtitle = "YOUR MONTH IN PURE DECIBELS",
        accentHex = 0xFFCCFF00,
        secondaryHex = 0xFFFF5C93,
        marqueeBanner = "MONTHLY REPLAY • ZERO SKIPS • PURE HEAT • ",
        mascotComment = "You really put that one track on life support all month!"
    ),
    MIDYEAR_REWIND(
        id = "midyear_rewind",
        title = "MID-YEAR REWIND",
        subtitle = "HALFWAY SOUNDTRACK CHECKPOINT",
        accentHex = 0xFF7CD4FF,
        secondaryHex = 0xFFFFD447,
        marqueeBanner = "MID-YEAR WRAPPED • HALFWAY HITS • LOUD & PROUD • ",
        mascotComment = "Six months deep and your taste is undefeated."
    ),
    YEARLY_WRAPPED(
        id = "yearly_wrapped",
        title = "BOUNZE YEARLY WRAPPED",
        subtitle = "THE FULL ANNUAL TAPE",
        accentHex = 0xFFFF6B35,
        secondaryHex = 0xFFCCFF00,
        marqueeBanner = "ANNUAL WRAPPED • TOP TRACKS • CERTIFIED CLASSIC • ",
        mascotComment = "Main character soundtrack certified. Roll the credits!"
    )
}

object BounzeReplayScheduleEngine {

    /**
     * Automatically triggers a Replay popup on scheduled milestone dates
     * (1st–3rd of each month, June 28–July 3 Mid-Year, Dec 1–Dec 31 Yearly)
     * instead of relying on a static fixed Yearly button in Analytics.
     */
    fun getScheduledPopupEdition(nowMillis: Long = System.currentTimeMillis()): ScheduledReplayEdition? {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val month = cal.get(Calendar.MONTH) + 1 // 1..12
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return when {
            month == 12 -> ScheduledReplayEdition.YEARLY_WRAPPED
            (month == 6 && day >= 28) || (month == 7 && day <= 3) -> ScheduledReplayEdition.MIDYEAR_REWIND
            day in 1..3 -> ScheduledReplayEdition.MONTHLY_DROP
            else -> null
        }
    }

    /**
     * Generates personalized Neo-Brutalist mascot commentary based on user listening stats.
     */
    fun buildDynamicMascotComment(topMinutes: Long, topArtist: String, uniqueTracks: Int): String = when {
        topMinutes >= 30_000L -> "$topArtist owes you royalties at this point ($topMinutes mins!)."
        topMinutes >= 10_000L -> "Certified audiophile energy — $uniqueTracks tracks spun loud!"
        topMinutes >= 2_500L -> "Clean rotation. $topArtist practically lives in your headphones."
        else -> "Fresh ears, bold picks — keep bouncing the speakers!"
    }
}
