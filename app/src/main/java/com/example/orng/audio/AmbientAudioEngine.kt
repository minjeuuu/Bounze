package com.example.orng.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

data class AmbientLevels(
    val rain: Float = 0f,
    val cafe: Float = 0f,
    val vinyl: Float = 0f,
    val ocean: Float = 0f,
    val fireplace: Float = 0f,
    val brownNoise: Float = 0f
) {
    val isAnyActive: Boolean
        get() = rain > 0.01f || cafe > 0.01f || vinyl > 0.01f || ocean > 0.01f || fireplace > 0.01f || brownNoise > 0.01f
}

class AmbientAudioEngine {
    private val scope = CoroutineScope((SupervisorJob() + Dispatchers.Default) + kotlinx.coroutines.CoroutineExceptionHandler { _, _ -> })
    private var playJob: Job? = null
    @Volatile
    private var targetLevels = AmbientLevels()
    @Volatile
    private var stopRequested = false

    fun updateLevels(next: AmbientLevels) {
        targetLevels = next
        if (next.isAnyActive) {
            stopRequested = false
            if (playJob?.isActive != true) {
                start()
            }
        } else {
            stopRequested = true
        }
    }

    private fun start() {
        playJob?.cancel()
        playJob = scope.launch {
            val sampleRate = 22050
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch

            track.play()
            val buf = ShortArray(1024)
            var lpRain = 0f
            var lpRainWarm = 0f
            var lpBrown = 0f
            var lpOcean = 0f
            var lpFire = 0f
            var lpCafe = 0f
            var phaseOcean = 0.0
            var phaseOceanSub = 0.0
            var phaseCafeA = 0.0
            var phaseCafeB = 0.0
            val rng = Random(42)

            // Smoothed per-channel gains so slider drags and scene switches never pop or click.
            var gRain = 0f
            var gCafe = 0f
            var gVinyl = 0f
            var gOcean = 0f
            var gFire = 0f
            var gBrown = 0f
            var masterFade = 0f
            val gainAlpha = 0.0022f
            val fadeAlpha = 0.0018f

            try {
                while (isActive) {
                    val lv = if (stopRequested) AmbientLevels() else targetLevels
                    val targetMaster = if (lv.isAnyActive) 1f else 0f
                    var silentSamples = 0

                    for (i in buf.indices) {
                        gRain += (lv.rain - gRain) * gainAlpha
                        gCafe += (lv.cafe - gCafe) * gainAlpha
                        gVinyl += (lv.vinyl - gVinyl) * gainAlpha
                        gOcean += (lv.ocean - gOcean) * gainAlpha
                        gFire += (lv.fireplace - gFire) * gainAlpha
                        gBrown += (lv.brownNoise - gBrown) * gainAlpha
                        masterFade += (targetMaster - masterFade) * fadeAlpha

                        val white = rng.nextFloat() * 2f - 1f
                        lpBrown = (lpBrown * 0.988f + 0.024f * white).coerceIn(-1f, 1f)
                        lpRain = lpRain * 0.68f + white * 0.32f
                        lpRainWarm = lpRainWarm * 0.86f + lpRain * 0.14f
                        val rainDrop = if (rng.nextFloat() > 0.9986f) (rng.nextFloat() * 0.32f - 0.16f) else 0f

                        phaseOcean += 2.0 * PI * 0.12 / sampleRate
                        phaseOceanSub += 2.0 * PI * 0.047 / sampleRate
                        val swell = (0.35f + 0.42f * (0.5f + 0.5f * sin(phaseOcean).toFloat()) + 0.23f * (0.5f + 0.5f * sin(phaseOceanSub).toFloat()))
                        lpOcean = lpOcean * 0.89f + (white * 0.11f + lpBrown * 0.08f) * swell

                        phaseCafeA += 2.0 * PI * 185.0 / sampleRate
                        phaseCafeB += 2.0 * PI * 312.0 / sampleRate
                        val cafeMod = 0.5f + 0.5f * sin(phaseCafeA * 0.015).toFloat()
                        val rawCafe = lpBrown * 0.58f + (sin(phaseCafeA).toFloat() * 0.018f + sin(phaseCafeB).toFloat() * 0.011f) * cafeMod
                        lpCafe = lpCafe * 0.82f + rawCafe * 0.18f

                        val crackle = if (rng.nextFloat() > 0.9978f) (rng.nextFloat() * 0.55f - 0.275f) else 0f
                        val fireSpark = if (rng.nextFloat() > 0.9955f) (rng.nextFloat() * 0.48f - 0.24f) else 0f
                        lpFire = lpFire * 0.88f + (lpBrown * 0.52f + fireSpark) * 0.12f

                        val rawMix = (lpRainWarm + rainDrop) * gRain * 0.52f +
                            lpCafe * gCafe * 0.50f +
                            (crackle * 0.65f + lpBrown * 0.16f) * gVinyl * 0.52f +
                            lpOcean * gOcean * 0.68f +
                            (lpFire + fireSpark * 0.45f) * gFire * 0.56f +
                            lpBrown * gBrown * 0.50f

                        val smoothOut = tanh((rawMix * masterFade * 1.15f).toDouble()).toFloat() * 0.86f
                        if (abs(smoothOut) < 0.0004f && targetMaster < 0.01f && masterFade < 0.006f) {
                            silentSamples++
                        }
                        buf[i] = (smoothOut.coerceIn(-0.92f, 0.92f) * 32767f).toInt().toShort()
                    }
                    track.write(buf, 0, buf.size)
                    if (targetMaster < 0.01f && silentSamples >= buf.size) {
                        break
                    }
                }
            } finally {
                runCatching {
                    track.pause()
                    track.flush()
                    track.stop()
                    track.release()
                }
            }
        }
    }

    fun stop() {
        stopRequested = true
        targetLevels = AmbientLevels()
    }
}
