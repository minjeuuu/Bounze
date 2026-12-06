package com.example.orng.online

import java.util.Collections
import java.util.LinkedHashMap

/**
 * Tracks videoIds explicitly chosen by the user (official or unofficial — covers,
 * fan uploads, live performances, lyric videos, remixes) in an LRU-bounded thread-safe
 * registry so official-MV / Topic routers and queue transitions NEVER overwrite an
 * intentional video pick or lose its video-origin metadata.
 */
data class LockedVideoOrigin(
    val videoId: String,
    val title: String = "",
    val artist: String = "",
    val thumbnailUrl: String = "",
    val isUnofficialUpload: Boolean = true
)

object ExactVideoSelectionLock {
    private const val MAX_ENTRIES = 256

    private val lockedOrigins: MutableMap<String, LockedVideoOrigin> = Collections.synchronizedMap(
        object : LinkedHashMap<String, LockedVideoOrigin>(MAX_ENTRIES + 1, 0.75f, true) {
            override fun removeEldestEntry(
                eldest: MutableMap.MutableEntry<String, LockedVideoOrigin>?
            ): Boolean = size > MAX_ENTRIES
        }
    )

    fun lock(
        videoId: String?,
        title: String = "",
        artist: String = "",
        thumbnailUrl: String = "",
        isUnofficialUpload: Boolean = true
    ) {
        val clean = videoId?.trim().orEmpty()
        if (clean.length == 11) {
            val prev = lockedOrigins[clean]
            lockedOrigins[clean] = LockedVideoOrigin(
                videoId = clean,
                title = title.ifBlank { prev?.title.orEmpty() },
                artist = artist.ifBlank { prev?.artist.orEmpty() },
                thumbnailUrl = thumbnailUrl.ifBlank { prev?.thumbnailUrl.orEmpty() },
                isUnofficialUpload = isUnofficialUpload
            )
        }
    }

    fun unlock(videoId: String?) {
        val clean = videoId?.trim().orEmpty()
        if (clean.length == 11) lockedOrigins.remove(clean)
    }

    fun isLocked(videoId: String?): Boolean {
        val clean = videoId?.trim().orEmpty()
        return clean.length == 11 && lockedOrigins.containsKey(clean)
    }

    /**
     * Returns true ONLY when the user explicitly chose an unofficial/custom YouTube upload
     * (cover, fancam, lyric video, vlog, remix, non-official video) so BOTH Audio & Video modes
     * stay locked onto that exact videoId. Official MVs return false so Audio↔Video switching
     * smartly pairs Official Audio <-> Official Music Video!
     */
    fun isUnofficialLocked(videoId: String?): Boolean {
        val clean = videoId?.trim().orEmpty()
        if (clean.length != 11) return false
        return lockedOrigins[clean]?.isUnofficialUpload == true
    }

    fun getOrigin(videoId: String?): LockedVideoOrigin? {
        val clean = videoId?.trim().orEmpty()
        return if (clean.length == 11) lockedOrigins[clean] else null
    }
}
