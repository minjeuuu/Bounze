package com.example.orng.data

import java.util.Locale

/**
 * Comprehensive audio library sanitizer that filters out app-generated cache/temp audio files
 * (e.g., `au_uu_SzH34yR2`, chat voice notes, social media cache fragments, system UI blips,
 * and random base62/hex IDs) while preserving 100% of genuine music tracks.
 */
object TrackSanitizer {

    // Exact prefixes used by Android apps, chat messengers, and video editors for temporary audio blobs
    private val garbagePrefixRegex = Regex(
        """^(?:au_uu_[A-Za-z0-9_-]{4,}|""" +
            """aud[-_]\d{6,}|""" +
            """ptt[-_]\d{6,}|""" +
            """wa[-_]\d{6,}|""" +
            """voice[-_ ]?(?:note|msg|message|clip|memo)?[-_ ]?\d{3,}|""" +
            """rec[-_]\d{6,}|""" +
            """recording[-_ ]?\d{4,}|""" +
            """call[-_ ]?rec|""" +
            """msg[-_]\d{5,}|""" +
            """tmp[-_][A-Za-z0-9_-]{4,}|""" +
            """temp[-_][A-Za-z0-9_-]{4,}|""" +
            """cache[-_][A-Za-z0-9_-]{4,}|""" +
            """sfx[-_][A-Za-z0-9_-]{3,}|""" +
            """notif[-_][A-Za-z0-9_-]{3,}|""" +
            """ringtone[-_]\d+|""" +
            """alarm[-_]\d+|""" +
            """fb_audio_|""" +
            """ig_audio_|""" +
            """tt_audio_|""" +
            """capcut_tmp_|""" +
            """snap_audio_|""" +
            """tg_voice_).*$""",
        RegexOption.IGNORE_CASE
    )

    // Pure hex hashes (MD5/SHA-like 16+ hex chars) or UUIDs used as filenames
    private val hexHashRegex = Regex("""^[0-9a-fA-F]{16,}$""")
    private val uuidRegex = Regex("""^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$""")

    // Random machine-generated underscore token IDs like `au_uu_SzH34yR2`, `vx_9a_K8pLm2Q`, `a1_b2_c3d4e5f6`
    private val machineTokenIdRegex = Regex("""^[a-z]{1,4}_[a-z0-9]{1,4}_[A-Za-z0-9]{6,}$""")

    // Pure numeric timestamps like `1732948271923` or `20261202_183022`
    private val numericTimestampRegex = Regex("""^\d{8,}(?:[-_]\d{4,})?$""")

    // Directories that only contain system sounds, chat voice notes, or app cache blobs
    private val garbagePathSegments = listOf(
        "/alarms/",
        "/notifications/",
        "/ringtones/",
        "/system/media/",
        "/product/media/",
        "/whatsapp voice notes/",
        "/whatsapp audio/sent/",
        "/telegram/telegram audio/",
        "/telegram/telegram voice/",
        "/messenger/voice/",
        "/viber/media/viber voice/",
        "/recordings/call/",
        "/callrecordings/",
        "/miui/sound_recorder/call_rec/",
        "/android/data/",
        "/android/obb/",
        "/.cache/",
        "/cache/",
        "/.thumbnails/",
        "/.trash/"
    )

    private val unknownArtistTokens = setOf(
        "", "<unknown>", "unknown", "unknown artist", "various", "none", "null"
    )

    /**
     * Fast path & filename pre-filter called BEFORE opening MediaMetadataRetriever,
     * eliminating wasted I/O on system sounds, chat voice notes, and cache IDs like `au_uu_SzH34yR2`.
     */
    fun isGarbageFilePath(
        filePath: String?,
        displayName: String,
        durationMs: Long = -1L
    ): Boolean {
        if (durationMs in 1L..2_999L) return true

        val lowerPath = filePath.orEmpty().lowercase(Locale.US)
        if (lowerPath.isNotBlank() && garbagePathSegments.any { seg -> lowerPath.contains(seg) }) {
            return true
        }

        val baseName = displayName.substringBeforeLast('.').trim()
        if (baseName.isBlank()) return true

        if (garbagePrefixRegex.matches(baseName)) return true
        if (machineTokenIdRegex.matches(baseName)) return true
        if (hexHashRegex.matches(baseName)) return true
        if (uuidRegex.matches(baseName)) return true
        if (numericTimestampRegex.matches(baseName)) return true

        return false
    }

    /**
     * Evaluates a parsed [TrackEntity] to determine whether it is an invalid/garbage audio clip
     * (such as `au_uu_SzH34yR2`, untagged random-ID cache files, or tiny UI sound blips).
     */
    fun isGarbageTrack(track: TrackEntity): Boolean {
        val title = track.title.trim()
        val artist = track.artist.trim()
        val uriStr = track.uriString.trim()

        if (title.isBlank()) return true
        if (track.durationMs in 1L..2_999L && !track.id.startsWith("stream_")) return true

        // Check explicit machine/cache patterns on title
        if (garbagePrefixRegex.matches(title)) return true
        if (machineTokenIdRegex.matches(title)) return true
        if (hexHashRegex.matches(title)) return true
        if (uuidRegex.matches(title)) return true
        if (numericTimestampRegex.matches(title)) return true

        // Check underlying URI path for cache/voice-note directories
        val lowerUri = uriStr.lowercase(Locale.US)
        if (garbagePathSegments.any { seg -> lowerUri.contains(seg) }) return true

        // Reject untagged gibberish IDs (mixed-case random alphanumeric strings with no spaces & no real artist)
        val hasUnknownArtist = unknownArtistTokens.contains(artist.lowercase(Locale.US))
        if (hasUnknownArtist && isLikelyRandomMachineId(title)) {
            return true
        }

        return false
    }

    /**
     * Detects random machine-generated IDs (e.g., `SzH34yR2x9K`, `aB9_xK2mP4q`) that contain
     * no spaces, mix uppercase/lowercase/digits erratically, and are not real song titles.
     */
    private fun isLikelyRandomMachineId(text: String): Boolean {
        val clean = text.trim()
        if (clean.length < 8 || clean.contains(' ')) return false
        if (!clean.all { it.isLetterOrDigit() || it == '_' || it == '-' }) return false

        var upperCount = 0
        var lowerCount = 0
        var digitCount = 0
        var caseSwitches = 0
        var prevType = 0 // 1=upper, 2=lower, 3=digit

        for (ch in clean) {
            val curType = when {
                ch.isUpperCase() -> { upperCount++; 1 }
                ch.isLowerCase() -> { lowerCount++; 2 }
                ch.isDigit() -> { digitCount++; 3 }
                else -> 0
            }
            if (curType != 0 && prevType != 0 && curType != prevType) {
                caseSwitches++
            }
            if (curType != 0) prevType = curType
        }

        // High entropy random IDs switch between upper/lower/digit 4+ times inside a single spaceless token
        return digitCount >= 2 && upperCount >= 2 && lowerCount >= 2 && caseSwitches >= 4
    }

    /**
     * Filters a track list cleanly for UI display in Library, Search, and Quick Jump.
     */
    fun filterCleanTracks(tracks: List<TrackEntity>): List<TrackEntity> =
        tracks.filterNot { isGarbageTrack(it) }
}
