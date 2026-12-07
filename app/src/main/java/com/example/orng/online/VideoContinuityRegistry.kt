package com.example.orng.online

import java.util.concurrent.ConcurrentHashMap

object VideoContinuityRegistry {
    private val positionsMs = ConcurrentHashMap<String, Long>()
    private val playStates = ConcurrentHashMap<String, Boolean>()
    private val lastSavedAt = ConcurrentHashMap<String, Long>()

    fun save(streamKey: String, posMs: Long, wasPlaying: Boolean) {
        if (streamKey.isBlank() || posMs < 0L) return
        positionsMs[streamKey] = posMs
        playStates[streamKey] = wasPlaying
        lastSavedAt[streamKey] = System.currentTimeMillis()
    }

    fun getPosition(streamKey: String): Long {
        val ts = lastSavedAt[streamKey] ?: return 0L
        if (System.currentTimeMillis() - ts > 6 * 60 * 60 * 1000L) {
            clear(streamKey)
            return 0L
        }
        return positionsMs[streamKey] ?: 0L
    }

    fun wasPlaying(streamKey: String): Boolean = playStates[streamKey] ?: true

    fun clear(streamKey: String) {
        positionsMs.remove(streamKey)
        playStates.remove(streamKey)
        lastSavedAt.remove(streamKey)
    }
}
