package com.example.orng.data

import java.util.Locale

object TrackSanitizer {

    private val garbageIdPatterns = listOf(
        Regex("^au_[a-z]{2}_[A-Za-z0-9_-]{6,}$", RegexOption.IGNORE_CASE),
        Regex("^(?:aud|ptt|vid|rec|tmp|cache)[_-]?\\d{6,}.*$", RegexOption.IGNORE_CASE),
        Regex("^[a-f0-9]{16,}$", RegexOption.IGNORE_CASE),
        Regex("^(?:whatsapp|telegram|viber|messenger)[ _-]?(?:audio|ptt|voice).*$", RegexOption.IGNORE_CASE),
        Regex("^call[_ -]?rec.*$", RegexOption.IGNORE_CASE),
        Regex("^voice[_ -]?\\d+.*$", RegexOption.IGNORE_CASE)
    )

    private val hiddenFolderKeywords = setOf(
        "whatsapp voice notes",
        "whatsapp audio",
        "call recordings",
        "record",
        "recordings",
        "ringtones",
        "notifications",
        "alarms",
        "cache",
        "temp"
    )

    fun isGarbageTrack(track: TrackEntity): Boolean {
        val cleanTitle = track.title
            .substringBeforeLast('.')
            .trim()
        val folder = track.folderLabel.trim().lowercase(Locale.US)

        if (cleanTitle.isBlank()) return true
        if (garbageIdPatterns.any { it.matches(cleanTitle) }) return true

        val isUnknownArtist = track.artist.isBlank() ||
            track.artist.equals("Unknown Artist", ignoreCase = true) ||
            track.artist.equals("<unknown>", ignoreCase = true)

        if (isUnknownArtist && hiddenFolderKeywords.any { folder.contains(it) }) {
            return true
        }

        // Catch random mixed-case alphanumeric IDs with underscores and no spaces (e.g. au_uu_SzH34yR2)
        val hasUnderscoreNoSpaces = cleanTitle.contains('_') && !cleanTitle.contains(' ')
        val hasMixedCaseAndDigits = cleanTitle.any { it.isUpperCase() } &&
            cleanTitle.any { it.isLowerCase() } &&
            cleanTitle.any { it.isDigit() }
        if (isUnknownArtist && hasUnderscoreNoSpaces && hasMixedCaseAndDigits && cleanTitle.length in 10..24) {
            return true
        }

        return false
    }

    fun filterCleanTracks(tracks: List<TrackEntity>): List<TrackEntity> =
        tracks.filterNot(::isGarbageTrack)
}
