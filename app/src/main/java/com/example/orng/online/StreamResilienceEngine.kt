package com.example.orng.online

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.upstream.DefaultAllocator
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import java.util.concurrent.ConcurrentHashMap

data class StreamHealthRecord(
    val streamId: String,
    val consecutiveFailures: Int,
    val lastHealthyMs: Long,
    val preferredBitrateBps: Int
)

object StreamResilienceEngine {

    private val healthMap = ConcurrentHashMap<String, StreamHealthRecord>()

    @OptIn(UnstableApi::class)
    fun buildFastStartLoadControl(isLiveBroadcast: Boolean = false): DefaultLoadControl {
        return if (isLiveBroadcast) {
            DefaultLoadControl.Builder()
                .setAllocator(DefaultAllocator(true, C.DEFAULT_BUFFER_SEGMENT_SIZE))
                .setBufferDurationsMs(
                    8_000,
                    28_000,
                    650,
                    1_250
                )
                .setPrioritizeTimeOverSizeThresholds(true)
                .setBackBuffer(6_000, true)
                .build()
        } else {
            DefaultLoadControl.Builder()
                .setAllocator(DefaultAllocator(true, C.DEFAULT_BUFFER_SEGMENT_SIZE))
                .setBufferDurationsMs(
                    18_000,
                    65_000,
                    600,
                    1_150
                )
                .setPrioritizeTimeOverSizeThresholds(true)
                .setBackBuffer(15_000, true)
                .build()
        }
    }

    @OptIn(UnstableApi::class)
    fun buildAdaptiveErrorPolicy(): LoadErrorHandlingPolicy {
        return object : DefaultLoadErrorHandlingPolicy(6) {
            override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorHandlingPolicy.LoadErrorInfo): Long {
                val base = super.getRetryDelayMsFor(loadErrorInfo)
                if (base == C.TIME_UNSET) {
                    return if (loadErrorInfo.errorCount <= 5) {
                        (350L * loadErrorInfo.errorCount).coerceAtMost(2_200L)
                    } else {
                        C.TIME_UNSET
                    }
                }
                return base.coerceAtMost(2_200L)
            }
        }
    }

    fun recordHealthy(streamId: String, bitrateBps: Int = 256_000) {
        if (streamId.isBlank()) return
        healthMap[streamId] = StreamHealthRecord(
            streamId = streamId,
            consecutiveFailures = 0,
            lastHealthyMs = System.currentTimeMillis(),
            preferredBitrateBps = bitrateBps
        )
    }

    fun recordFailure(streamId: String): Int {
        if (streamId.isBlank()) return 1
        val prev = healthMap[streamId]
        val nextCount = (prev?.consecutiveFailures ?: 0) + 1
        healthMap[streamId] = StreamHealthRecord(
            streamId = streamId,
            consecutiveFailures = nextCount,
            lastHealthyMs = prev?.lastHealthyMs ?: 0L,
            preferredBitrateBps = prev?.preferredBitrateBps ?: 128_000
        )
        return nextCount
    }

    fun recoverInPlace(player: Player, error: PlaybackException): Boolean {
        return when (error.errorCode) {
            PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW -> {
                player.seekToDefaultPosition()
                player.prepare()
                player.playWhenReady = true
                true
            }
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
            PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE,
            PlaybackException.ERROR_CODE_IO_UNSPECIFIED -> {
                val resumePos = player.currentPosition.coerceAtLeast(0L)
                player.seekTo(resumePos)
                player.prepare()
                player.playWhenReady = true
                true
            }
            else -> false
        }
    }
}
