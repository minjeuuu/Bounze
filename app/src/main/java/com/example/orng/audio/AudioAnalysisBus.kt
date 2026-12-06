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
    val isClipping: Boolean = false,
    // Center-panned human vocal isolation (340-3200Hz Mid minus Side stereo instrument suppression)
    val centerVocalEnergy: Float = -1f,
    val stereoVocalDominance: Float = 0.5f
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
class VideoAudioTelemetryProcessor(
    private val feedPcmTap: Boolean = false
) : BaseAudioProcessor() {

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
    // Real-time stereo center-channel vocal isolation filter (340-3200 Hz Mid minus Side)
    private var vB0 = 0.0f; private var vB2 = 0.0f; private var vA1 = 0.0f; private var vA2 = 0.0f
    private var mX1 = 0f; private var mX2 = 0f; private var mY1 = 0f; private var mY2 = 0f
    private var sX1 = 0f; private var sX2 = 0f; private var sY1 = 0f; private var sY2 = 0f
    private var midVocalSqAcc = 0.0
    private var sideVocalSqAcc = 0.0
    private var vocalAccCount = 0

    private fun configureVocalBiquad(sr: Int) {
        val safeSr = sr.coerceIn(8000, 192000).toDouble()
        val f0 = 1150.0.coerceAtMost(safeSr * 0.35)
        val w0 = 2.0 * PI * f0 / safeSr
        val alpha = sin(w0) / (2.0 * 0.72)
        val a0 = 1.0 + alpha
        vB0 = (alpha / a0).toFloat()
        vB2 = (-alpha / a0).toFloat()
        vA1 = ((-2.0 * cos(w0)) / a0).toFloat()
        vA2 = ((1.0 - alpha) / a0).toFloat()
        mX1 = 0f; mX2 = 0f; mY1 = 0f; mY2 = 0f
        sX1 = 0f; sX2 = 0f; sY1 = 0f; sY2 = 0f
        midVocalSqAcc = 0.0; sideVocalSqAcc = 0.0; vocalAccCount = 0
    }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        sampleRateHz = inputAudioFormat.sampleRate.coerceAtLeast(8000)
        channelCount = inputAudioFormat.channelCount.coerceAtLeast(1)
        ringIdx = 0
        samplesSincePublish = 0
        configureVocalBiquad(sampleRateHz)
        return inputAudioFormat
    }

    override fun onFlush() {
        ringMono.fill(0f)
        smoothBins.fill(0f)
        ringIdx = 0
        samplesSincePublish = 0
        prevBass = 0f
        smoothedBeat = 0f
        mX1 = 0f; mX2 = 0f; mY1 = 0f; mY2 = 0f
        sX1 = 0f; sX2 = 0f; sY1 = 0f; sY2 = 0f
        midVocalSqAcc = 0.0; sideVocalSqAcc = 0.0; vocalAccCount = 0
    }

    override fun onReset() {
        onFlush()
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
            if (feedPcmTap) {
                AudioPcmTapBus.pushMono(mono, sampleRateHz)
            }
            val side = (l - r) * 0.5f
            val ym = vB0 * mono + vB2 * mX2 - vA1 * mY1 - vA2 * mY2
            mX2 = mX1; mX1 = mono; mY2 = mY1; mY1 = ym
            val ys = vB0 * side + vB2 * sX2 - vA1 * sY1 - vA2 * sY2
            sX2 = sX1; sX1 = side; sY2 = sY1; sY1 = ys
            midVocalSqAcc += ym * ym
            sideVocalSqAcc += ys * ys
            vocalAccCount++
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
        // Use the exact same 32-band vocal-formant-aligned Hz edges as OrngDspAudioProcessor
        // so VocalFormantAnalyzer reads F1 (250-900 Hz), F2 (900-3200 Hz), and Sibilance (3.2-7.5 kHz) accurately
        val hzPerBin = (sampleRateHz / fftSize.toFloat()).coerceAtLeast(1f)
        val bandEdgesHz = floatArrayOf(
            30f, 60f, 105f, 170f, 250f,
            330f, 430f, 540f, 660f, 780f, 900f,
            1100f, 1340f, 1620f, 1950f, 2320f, 2740f, 3200f,
            3750f, 4350f, 5000f, 5700f, 6500f, 7500f,
            8600f, 9800f, 11200f, 12600f, 14100f, 15600f, 17000f, 18500f, 20000f
        )
        val normScale = 1f / (fftSize * 0.25f)
        val binsOut = ArrayList<Float>(32)
        for (b in 0 until 32) {
            val loBin = (bandEdgesHz[b] / hzPerBin).toInt().coerceIn(1, (half - 2).coerceAtLeast(1))
            val hiBin = (bandEdgesHz[b + 1] / hzPerBin).toInt().coerceIn(loBin + 1, half)
            var sum = 0f
            var peakMag = 0f
            for (k in loBin until hiBin) {
                val mag = sqrt(real[k] * real[k] + imag[k] * imag[k]) * normScale
                sum += mag
                if (mag > peakMag) peakMag = mag
            }
            val avg = sum / (hiBin - loBin).coerceAtLeast(1)
            val blended = avg * 0.65f + peakMag * 0.35f
            val freqTilt = when {
                b < 4 -> 0.85f
                b < 10 -> 1.15f
                b < 17 -> 1.45f
                b < 24 -> 1.75f
                else -> 2.0f
            }
            val shaped = sqrt((blended * freqTilt).coerceIn(0f, 1f)).coerceIn(0f, 1f)
            val sm = if (shaped > smoothBins[b]) {
                smoothBins[b] * 0.24f + shaped * 0.76f
            } else {
                smoothBins[b] * 0.56f + shaped * 0.44f
            }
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

        val midVocalRms = if (vocalAccCount > 0) sqrt(midVocalSqAcc / vocalAccCount).toFloat() else 0f
        val sideVocalRms = if (vocalAccCount > 0) sqrt(sideVocalSqAcc / vocalAccCount).toFloat() else 0f
        midVocalSqAcc = 0.0; sideVocalSqAcc = 0.0; vocalAccCount = 0
        val centerIso = ((midVocalRms - sideVocalRms * 0.62f).coerceAtLeast(midVocalRms * 0.14f) * 3.8f).coerceIn(0f, 1f)
        val stereoDom = if (midVocalRms + sideVocalRms > 1e-4f) {
            (midVocalRms / (midVocalRms + sideVocalRms)).coerceIn(0f, 1f)
        } else 0.5f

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
                isClipping = peak >= 0.99f,
                centerVocalEnergy = centerIso,
                stereoVocalDominance = stereoDom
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
