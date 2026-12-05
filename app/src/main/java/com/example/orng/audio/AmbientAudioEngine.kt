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
import kotlin.math.sin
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
    private var levels = AmbientLevels()

    fun updateLevels(next: AmbientLevels) {
        levels = next
        if (next.isAnyActive && playJob?.isActive != true) {
            start()
        } else if (!next.isAnyActive) {
            stop()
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
            var lpBrown = 0f
            var lpOcean = 0f
            var phaseOcean = 0.0
            var phaseCafe = 0.0
            val rng = Random(42)

            try {
                while (isActive && levels.isAnyActive) {
                    val lv = levels
                    for (i in buf.indices) {
                        val white = rng.nextFloat() * 2f - 1f
                        lpBrown = (lpBrown + 0.025f * white).coerceIn(-1f, 1f)
                        lpRain = lpRain * 0.72f + white * 0.28f

                        phaseOcean += 2.0 * PI * 0.14 / sampleRate
                        val swell = (0.5f + 0.5f * sin(phaseOcean).toFloat())
                        lpOcean = lpOcean * 0.88f + white * 0.12f * swell

                        phaseCafe += 2.0 * PI * 210.0 / sampleRate
                        val cafeMurmur = lpBrown * 0.6f + sin(phaseCafe).toFloat() * 0.03f * (0.5f + rng.nextFloat())

                        val crackle = if (rng.nextFloat() > 0.997f) (rng.nextFloat() * 0.8f - 0.4f) else 0f
                        val firePop = if (rng.nextFloat() > 0.994f) (rng.nextFloat() * 0.7f - 0.35f) else lpBrown * 0.4f

                        val mix = lpRain * lv.rain * 0.45f +
                            cafeMurmur * lv.cafe * 0.45f +
                            (crackle + lpBrown * 0.12f) * lv.vinyl * 0.55f +
                            lpOcean * lv.ocean * 0.65f +
                            firePop * lv.fireplace * 0.5f +
                            lpBrown * lv.brownNoise * 0.45f

                        buf[i] = (mix.coerceIn(-0.9f, 0.9f) * 32767f).toInt().toShort()
                    }
                    track.write(buf, 0, buf.size)
                }
            } finally {
                runCatching {
                    track.stop()
                    track.release()
                }
            }
        }
    }

    fun stop() {
        playJob?.cancel()
        playJob = null
    }
}
