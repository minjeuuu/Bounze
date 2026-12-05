package com.example.orng.online

import java.util.concurrent.ConcurrentHashMap

/**
 * Tracks videoIds explicitly chosen by the user (official or unofficial)
 * so official-MV / Topic routers never overwrite an intentional video pick.
 */
object ExactVideoSelectionLock {
    private val lockedIds = ConcurrentHashMap.newKeySet<String>()

    fun lock(videoId: String?) {
        val clean = videoId?.trim().orEmpty()
        if (clean.length == 11) {
            if (lockedIds.size > 240) lockedIds.clear()
            lockedIds.add(clean)
        }
    }

    fun isLocked(videoId: String?): Boolean {
        val clean = videoId?.trim().orEmpty()
        return clean.length == 11 && lockedIds.contains(clean)
    }
}
