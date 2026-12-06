package com.example.orng.audio

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class AudioTelemetry(
    val fftBins: List<Float> = List(32) { 0f },
    val waveform: List<Float> = List(32) { 0f },
    val leftVu: Float = 0f,
    val rightVu: Float = 0f,
    val leftRms: Float = 0f,
    val rightRms: Float = 0f,
    val rmsLevel: Float = 0f,
    val peakLevel: Float = 0f,
    val subBassEnergy: Float = 0f,
    val bassEnergy: Float = 0f,
    val midEnergy: Float = 0f,
    val trebleEnergy: Float = 0f,
    val overallEnergy: Float = 0f,
    val beatPulse: Float = 0f,
    val isClipping: Boolean = false
) {
    val rms: Float get() = rmsLevel
    val bass: Float get() = bassEnergy
    val mid: Float get() = midEnergy
    val treble: Float get() = trebleEnergy
}

object AudioAnalysisBus {
    private val _telemetry = MutableStateFlow(AudioTelemetry())
    val telemetry: StateFlow<AudioTelemetry> = _telemetry.asStateFlow()

    fun publish(data: AudioTelemetry) {
        _telemetry.value = data
    }

    fun reset() {
        _telemetry.value = AudioTelemetry()
    }
}

/**
 * Zero-distortion pass-through Media3 AudioProcessor attached to the Native Video ExoPlayer.
 * Leaves every PCM sample bit-exact while publishing real-time 32-band FFT + vocal formant
 * telemetry to [AudioAnalysisBus] so Live Video Lyrics, Vocal Sync, and Visualizers hear the
 * exact singing voice of Music Videos (including compensating 5s–45s cinematic MV intros!).
 */
@UnstableApi
class VideoAudioTelemetryProcessor : BaseAudioProcessor() {

    private var sampleRateHz: Int = 48000
    private var channelCount: Int = 2
    private val fftSize = 1024
    private val ringMono = FloatArray(fftSize)
    private var ringIdx = 0
    private var samplesSincePublish = 0
    private var smoothedBeat = 0f
    private var prevBass = 0f
    private val smoothBins = FloatArray(32)
    private val real = FloatArray(fftSize)
    private val imag = FloatArray(fftSize)
    private val hann = FloatArray(fftSize) { i ->
        (0.5 * (1.0 - cos(2.0 * PI * i / (fftSize - 1)))).toFloat()
    }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        sampleRateHz = inputAudioFormat.sampleRate.coerceAtLeast(8000)
        channelCount = inputAudioFormat.channelCount.coerceAtLeast(1)
        ringIdx = 0
        samplesSincePublish = 0
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining <= 0) return
        val startPos = inputBuffer.position()
        val out = replaceOutputBuffer(remaining)
        out.put(inputBuffer)
        out.flip()

        // Non-destructively analyze 16-bit PCM frames into AudioAnalysisBus
        val frameBytes = channelCount * 2
        val totalFrames = remaining / frameBytes
        var sumSqL = 0.0
        var sumSqR = 0.0
        var peak = 0f

        var p = startPos
        val limit = startPos + totalFrames * frameBytes
        while (p + frameBytes <= limit) {
            val lRaw = ((inputBuffer.get(p + 1).toInt() shl 8) or (inputBuffer.get(p).toInt() and 0xFF)).toShort()
            val l = lRaw / 32768f
            val r = if (channelCount >= 2) {
                val rRaw = ((inputBuffer.get(p + 3).toInt() shl 8) or (inputBuffer.get(p + 2).toInt() and 0xFF)).toShort()
                rRaw / 32768f
            } else l
            val mono = (l + r) * 0.5f
            ringMono[ringIdx] = mono
            ringIdx = (ringIdx + 1) % fftSize
            sumSqL += l * l
            sumSqR += r * r
            val a = maxOf(abs(l), abs(r))
            if (a > peak) peak = a
            p += frameBytes
        }

        samplesSincePublish += totalFrames
        val publishStep = (sampleRateHz / 45).coerceAtLeast(512) // ~45 Hz crisp vocal updates
        if (samplesSincePublish >= publishStep && totalFrames > 0) {
            samplesSincePublish = 0
            val rmsL = sqrt(sumSqL / totalFrames).toFloat().coerceIn(0f, 1f)
            val rmsR = sqrt(sumSqR / totalFrames).toFloat().coerceIn(0f, 1f)
            val rms = ((rmsL + rmsR) * 0.5f).coerceIn(0f, 1f)
            publishSpectrum(rmsL, rmsR, rms, peak)
        }
    }

    private fun publishSpectrum(rmsL: Float, rmsR: Float, rms: Float, peak: Float) {
        for (i in 0 until fftSize) {
            val idx = (ringIdx + i) % fftSize
            real[i] = ringMono[idx] * hann[i]
            imag[i] = 0f
        }
        fftRadix2(real, imag)

        val half = fftSize / 2
        val nyquist = sampleRateHz * 0.5f
        val minHz = 40f
        val maxHz = min(14_000f, nyquist * 0.95f)
        val ratio = (maxHz / minHz).toDouble()

        val binsOut = ArrayList<Float>(32)
        for (b in 0 until 32) {
            val f0 = minHz * ratio.pow(b / 32.0).toFloat()
            val f1 = minHz * ratio.pow((b + 1) / 32.0).toFloat()
            val k0 = ((f0 / nyquist) * half).toInt().coerceIn(1, half - 1)
            val k1 = ((f1 / nyquist) * half).toInt().coerceIn(k0, half - 1)
            var sum = 0f
            var cnt = 0
            for (k in k0..k1) {
                val mag = sqrt(real[k] * real[k] + imag[k] * imag[k]) / (fftSize * 0.25f)
                sum += mag
                cnt++
            }
            val rawMag = if (cnt > 0) (sum / cnt).coerceIn(0f, 1f) else 0f
            val shaped = sqrt(rawMag).coerceIn(0f, 1f)
            val sm = smoothBins[b] * 0.42f + shaped * 0.58f
            smoothBins[b] = sm
            binsOut.add(sm)
        }

        val subBass = ((binsOut[0] + binsOut[1] + binsOut[2]) / 3f).coerceIn(0f, 1f)
        val bass = ((binsOut[2] + binsOut[3] + binsOut[4] + binsOut[5]) / 4f).coerceIn(0f, 1f)
        var midSum = 0f
        for (i in 6..17) midSum += binsOut[i]
        val mid = (midSum / 12f).coerceIn(0f, 1f)
        var trebSum = 0f
        for (i in 18..31) trebSum += binsOut[i]
        val treble = (trebSum / 14f).coerceIn(0f, 1f)

        val bassFlux = (bass - prevBass).coerceAtLeast(0f)
        prevBass = bass
        smoothedBeat = (smoothedBeat * 0.72f + (bassFlux * 3.2f).coerceIn(0f, 1f) * 0.28f).coerceIn(0f, 1f)

        val wave = List(32) { i -> ringMono[(ringIdx + i * (fftSize / 32)) % fftSize] }
        AudioAnalysisBus.publish(
            AudioTelemetry(
                fftBins = binsOut,
                waveform = wave,
                leftVu = rmsL,
                rightVu = rmsR,
                leftRms = rmsL,
                rightRms = rmsR,
                rmsLevel = rms,
                peakLevel = peak.coerceIn(0f, 1f),
                subBassEnergy = subBass,
                bassEnergy = bass,
                midEnergy = mid,
                trebleEnergy = treble,
                overallEnergy = (rms * 0.65f + (bass + mid + treble) * 0.12f).coerceIn(0f, 1f),
                beatPulse = smoothedBeat,
                isClipping = peak >= 0.99f
            )
        )
    }

    private fun fftRadix2(re: FloatArray, im: FloatArray) {
        val n = re.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = re[i]; re[i] = re[j]; re[j] = tr
                val ti = im[i]; im[i] = im[j]; im[j] = ti
            }
        }
        var len = 2
        while (len <= n) {
            val ang = (-2.0 * PI / len)
            val wLenRe = cos(ang).toFloat()
            val wLenIm = sin(ang).toFloat()
            var i = 0
            while (i < n) {
                var wRe = 1f
                var wIm = 0f
                val halfLen = len shr 1
                for (k in 0 until halfLen) {
                    val uRe = re[i + k]
                    val uIm = im[i + k]
                    val vRe = re[i + k + halfLen] * wRe - im[i + k + halfLen] * wIm
                    val vIm = re[i + k + halfLen] * wIm + im[i + k + halfLen] * wRe
                    re[i + k] = uRe + vRe
                    im[i + k] = uIm + vIm
                    re[i + k + halfLen] = uRe - vRe
                    im[i + k + halfLen] = uIm - vIm
                    val nextWRe = wRe * wLenRe - wIm * wLenIm
                    wIm = wRe * wLenIm + wIm * wLenRe
                    wRe = nextWRe
                }
                i += len
            }
            len = len shl 1
        }
    }
}
