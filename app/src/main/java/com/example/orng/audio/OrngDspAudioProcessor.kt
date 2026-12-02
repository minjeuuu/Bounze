package com.example.orng.audio

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

data class DspConfig(
    val eqEnabled: Boolean = true,
    val preampDb: Float = 0f,
    val bandsDb: List<Float> = List(10) { 0f },
    val bassBoost: Float = 0f,
    val stereoWidth: Float = 1f,
    val autoPan8dSpeed: Float = 0f,
    val balanceLr: Float = 0f,
    val monoDownmix: Boolean = false,
    val karaokeStrength: Float = 0f,
    val reverbPreset: String = "NONE",
    val reverbWet: Float = 0f,
    val loudnessGainDb: Float = 0f
)

private class DspBiquad {
    private var b0 = 1f
    private var b1 = 0f
    private var b2 = 0f
    private var a1 = 0f
    private var a2 = 0f
    private var z1 = 0f
    private var z2 = 0f

    fun setPeaking(sr: Float, freqHz: Float, q: Float, gainDb: Float) {
        if (abs(gainDb) < 0.05f) {
            b0 = 1f; b1 = 0f; b2 = 0f; a1 = 0f; a2 = 0f
            return
        }
        val f = freqHz.coerceIn(20f, sr * 0.45f)
        val a = 10.0.pow(gainDb / 40.0).toFloat()
        val w0 = (2.0 * PI * f / sr).toFloat()
        val cosW = cos(w0)
        val alpha = sin(w0) / (2f * q.coerceAtLeast(0.2f))
        val a0 = 1f + alpha / a
        b0 = (1f + alpha * a) / a0
        b1 = (-2f * cosW) / a0
        b2 = (1f - alpha * a) / a0
        a1 = (-2f * cosW) / a0
        a2 = (1f - alpha / a) / a0
    }

    fun setLowShelf(sr: Float, freqHz: Float, gainDb: Float) {
        if (abs(gainDb) < 0.05f) {
            b0 = 1f; b1 = 0f; b2 = 0f; a1 = 0f; a2 = 0f
            return
        }
        val f = freqHz.coerceIn(30f, sr * 0.40f)
        val a = 10.0.pow(gainDb / 40.0).toFloat()
        val w0 = (2.0 * PI * f / sr).toFloat()
        val cosW = cos(w0)
        val sinW = sin(w0)
        val alpha = sinW * 0.70710678f
        val twoSqrtAAlpha = 2f * sqrt(a) * alpha
        val a0 = (a + 1f) + (a - 1f) * cosW + twoSqrtAAlpha
        b0 = (a * ((a + 1f) - (a - 1f) * cosW + twoSqrtAAlpha)) / a0
        b1 = (2f * a * ((a - 1f) - (a + 1f) * cosW)) / a0
        b2 = (a * ((a + 1f) - (a - 1f) * cosW - twoSqrtAAlpha)) / a0
        a1 = (-2f * ((a - 1f) + (a + 1f) * cosW)) / a0
        a2 = ((a + 1f) + (a - 1f) * cosW - twoSqrtAAlpha) / a0
    }

    fun process(x: Float): Float {
        val y = b0 * x + z1
        z1 = b1 * x - a1 * y + z2
        z2 = b2 * x - a2 * y
        return y
    }

    fun reset() {
        z1 = 0f
        z2 = 0f
    }
}

private class DampedCombFilter(size: Int) {
    private val buffer = FloatArray(size.coerceAtLeast(32))
    private var idx = 0
    private var filterStore = 0f

    fun process(input: Float, feedback: Float, damp: Float): Float {
        val output = buffer[idx]
        filterStore = output * (1f - damp) + filterStore * damp
        buffer[idx] = input + filterStore * feedback
        idx++
        if (idx >= buffer.size) idx = 0
        return output
    }

    fun reset() {
        buffer.fill(0f)
        idx = 0
        filterStore = 0f
    }
}

private class ReverbAllPassFilter(size: Int) {
    private val buffer = FloatArray(size.coerceAtLeast(16))
    private var idx = 0

    fun process(input: Float): Float {
        val bufOut = buffer[idx]
        val output = -input + bufOut
        buffer[idx] = input + bufOut * 0.5f
        idx++
        if (idx >= buffer.size) idx = 0
        return output
    }

    fun reset() {
        buffer.fill(0f)
        idx = 0
    }
}

@UnstableApi
class OrngDspAudioProcessor : BaseAudioProcessor() {

    companion object {
        val EQ_FREQUENCIES_HZ = floatArrayOf(
            31f, 62f, 125f, 250f, 500f,
            1000f, 2000f, 4000f, 8000f, 16000f
        )
        private const val FFT_SIZE = 256
    }

    private val configRef = AtomicReference(DspConfig())
    private var appliedConfig = DspConfig()
    private var sampleRate = 44100f

    // 10-band stereo EQ + bass boost shelf
    private val eqLeft = Array(10) { DspBiquad() }
    private val eqRight = Array(10) { DspBiquad() }
    private val bassShelfL = DspBiquad()
    private val bassShelfR = DspBiquad()

    // Damped Schroeder stereo reverb (4 parallel combs + 2 all-pass diffusers per channel)
    private var combL = arrayOf(
        DampedCombFilter(1116), DampedCombFilter(1188),
        DampedCombFilter(1277), DampedCombFilter(1356)
    )
    private var combR = arrayOf(
        DampedCombFilter(1139), DampedCombFilter(1211),
        DampedCombFilter(1300), DampedCombFilter(1379)
    )
    private var apL = arrayOf(ReverbAllPassFilter(556), ReverbAllPassFilter(441))
    private var apR = arrayOf(ReverbAllPassFilter(579), ReverbAllPassFilter(464))

    // 8D Auto-Pan LFO state
    private var panPhase = 0.0

    // Real-time FFT & VU telemetry state
    private val fftRing = FloatArray(FFT_SIZE)
    private val fftReal = FloatArray(FFT_SIZE)
    private val fftImag = FloatArray(FFT_SIZE)
    private val hannWindow = FloatArray(FFT_SIZE) { i ->
        (0.5 * (1.0 - cos(2.0 * PI * i / (FFT_SIZE - 1)))).toFloat()
    }
    private var fftWriteIdx = 0
    private var samplesSinceTelemetry = 0
    private var vuEnvL = 0f
    private var vuEnvR = 0f
    private var bassEnvAvg = 0.08f
    private var beatDecay = 0f

    fun updateConfig(config: DspConfig) {
        configRef.set(config)
    }

    fun getConfig(): DspConfig = configRef.get()

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT || inputAudioFormat.channelCount != 2) {
            return AudioFormat.NOT_SET
        }
        sampleRate = inputAudioFormat.sampleRate.toFloat().coerceAtLeast(8000f)
        rebuildReverbBuffers(sampleRate)
        recomputeFilters(configRef.get(), force = true)
        resetDspState()
        return inputAudioFormat
    }

    override fun isActive(): Boolean = super.isActive()

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val cfg = configRef.get()
        if (cfg != appliedConfig) {
            recomputeFilters(cfg, force = false)
        }

        val out = replaceOutputBuffer(remaining)
        val frameCount = remaining / 4

        val totalPreampDb = (cfg.preampDb + cfg.loudnessGainDb).coerceIn(-15f, 15f)
        val preampGain = 10.0.pow(totalPreampDb / 20.0).toFloat()
        val width = cfg.stereoWidth.coerceIn(0f, 2f)
        val balance = cfg.balanceLr.coerceIn(-1f, 1f)
        val balL = if (balance > 0f) 1f - balance else 1f
        val balR = if (balance < 0f) 1f + balance else 1f
        val panSpeedHz = (cfg.autoPan8dSpeed.coerceIn(0f, 1f) * 0.42).toDouble()
        val panStep = 2.0 * PI * panSpeedHz / sampleRate.toDouble()

        val reverbWet = if (cfg.reverbPreset.equals("NONE", ignoreCase = true)) 0f else cfg.reverbWet.coerceIn(0f, 0.85f)
        val (reverbFeedback, reverbDamp) = when (cfg.reverbPreset.uppercase()) {
            "SMALL_ROOM" -> 0.72f to 0.36f
            "STUDIO_BOOTH" -> 0.66f to 0.44f
            "LARGE_HALL" -> 0.84f to 0.24f
            "CATHEDRAL" -> 0.90f to 0.18f
            else -> 0.76f to 0.30f
        }

        val eqOn = cfg.eqEnabled
        val bassOn = cfg.bassBoost > 0.01f
        val monoOn = cfg.monoDownmix

        var peakL = 0f
        var peakR = 0f
        var sumSq = 0f
        var clipped = false

        for (i in 0 until frameCount) {
            var l = (inputBuffer.short / 32768f) * preampGain
            var r = (inputBuffer.short / 32768f) * preampGain

            // 1. 10-Band Peaking EQ
            if (eqOn) {
                for (b in 0 until 10) {
                    l = eqLeft[b].process(l)
                    r = eqRight[b].process(r)
                }
            }

            // 2. Sub-Bass Shelf Boost
            if (bassOn) {
                l = bassShelfL.process(l)
                r = bassShelfR.process(r)
            }

            // 3. Mono Downmix or Mid-Side Stereo Width
            if (monoOn) {
                val m = (l + r) * 0.5f
                l = m
                r = m
            } else if (abs(width - 1f) > 0.01f) {
                val mid = (l + r) * 0.5f
                val side = (l - r) * 0.5f * width
                l = mid + side
                r = mid - side
            }

            // 4. 8D Auto-Pan LFO
            if (panSpeedHz > 0.001) {
                panPhase += panStep
                if (panPhase > 2.0 * PI) panPhase -= 2.0 * PI
                val pan = sin(panPhase).toFloat() // -1..1
                val pL = sqrt(((1f - pan) * 0.5f).coerceIn(0.05f, 1f)) * 1.12f
                val pR = sqrt(((1f + pan) * 0.5f).coerceIn(0.05f, 1f)) * 1.12f
                l *= pL
                r *= pR
            }

            // 5. Damped Schroeder Studio Reverb
            if (reverbWet > 0.005f) {
                val revInL = l * 0.25f
                val revInR = r * 0.25f
                var wetL = 0f
                var wetR = 0f
                for (c in 0 until 4) {
                    wetL += combL[c].process(revInL, reverbFeedback, reverbDamp)
                    wetR += combR[c].process(revInR, reverbFeedback, reverbDamp)
                }
                wetL = apL[1].process(apL[0].process(wetL))
                wetR = apR[1].process(apR[0].process(wetR))
                val dry = 1f - reverbWet * 0.45f
                l = l * dry + wetL * reverbWet
                r = r * dry + wetR * reverbWet
            }

            // 6. L/R Balance + Soft-Knee Anti-Clip Limiter
            l *= balL
            r *= balR

            if (abs(l) > 0.96f || abs(r) > 0.96f) clipped = true
            l = softClip(l)
            r = softClip(r)

            val absL = abs(l)
            val absR = abs(r)
            if (absL > peakL) peakL = absL
            if (absR > peakR) peakR = absR

            val monoSample = (l + r) * 0.5f
            sumSq += monoSample * monoSample
            fftRing[fftWriteIdx] = monoSample
            fftWriteIdx = (fftWriteIdx + 1) and (FFT_SIZE - 1)

            out.putShort((l * 32767f).toInt().coerceIn(-32768, 32767).toShort())
            out.putShort((r * 32767f).toInt().coerceIn(-32768, 32767).toShort())
        }

        // Publish ~60 FPS audio telemetry to AudioAnalysisBus
        samplesSinceTelemetry += frameCount
        val telemetryThreshold = (sampleRate / 60f).toInt().coerceAtLeast(256)
        if (samplesSinceTelemetry >= telemetryThreshold && frameCount > 0) {
            samplesSinceTelemetry = 0
            val rms = sqrt(sumSq / frameCount).coerceIn(0f, 1f)
            vuEnvL = vuEnvL * 0.55f + peakL * 0.45f
            vuEnvR = vuEnvR * 0.55f + peakR * 0.45f
            publishTelemetry(rms, vuEnvL.coerceIn(0f, 1f), vuEnvR.coerceIn(0f, 1f), clipped)
        }

        out.flip()
    }

    private fun publishTelemetry(rms: Float, leftVu: Float, rightVu: Float, isClipping: Boolean) {
        // Copy ring buffer with Hann window
        for (i in 0 until FFT_SIZE) {
            val idx = (fftWriteIdx + i) and (FFT_SIZE - 1)
            fftReal[i] = fftRing[idx] * hannWindow[i]
            fftImag[i] = 0f
        }
        runRadix2Fft(fftReal, fftImag)

        // Aggregate 16 logarithmic spectrum bands
        val bands = FloatArray(16)
        val half = FFT_SIZE / 2
        for (b in 0 until 16) {
            val startBin = (1 + (b * b * half) / 256).coerceIn(1, half - 1)
            val endBin = (1 + ((b + 1) * (b + 1) * half) / 256).coerceIn(startBin + 1, half)
            var magSum = 0f
            for (k in startBin until endBin) {
                magSum += sqrt(fftReal[k] * fftReal[k] + fftImag[k] * fftImag[k])
            }
            val avg = magSum / (endBin - startBin).coerceAtLeast(1)
            bands[b] = (avg * 0.42f).coerceIn(0f, 1f)
        }

        val bass = ((bands[0] + bands[1] + bands[2]) / 3f).coerceIn(0f, 1f)
        val mid = ((bands[4] + bands[5] + bands[6] + bands[7] + bands[8]) / 5f).coerceIn(0f, 1f)
        val treble = ((bands[10] + bands[11] + bands[12] + bands[13] + bands[14]) / 5f).coerceIn(0f, 1f)

        bassEnvAvg = bassEnvAvg * 0.92f + bass * 0.08f
        val onset = ((bass - bassEnvAvg * 1.18f) * 3.2f).coerceIn(0f, 1f)
        beatDecay = max(onset, beatDecay * 0.82f)

        AudioAnalysisBus.publish(
            AudioTelemetry(
                rms = rms,
                bassEnergy = bass,
                midEnergy = mid,
                trebleEnergy = treble,
                beatPulse = beatDecay,
                leftVu = leftVu,
                rightVu = rightVu,
                isClipping = isClipping,
                bands = bands.toList()
            )
        )
    }

    private fun runRadix2Fft(real: FloatArray, imag: FloatArray) {
        val n = real.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = real[i]; real[i] = real[j]; real[j] = tr
                val ti = imag[i]; imag[i] = imag[j]; imag[j] = ti
            }
        }
        var len = 2
        while (len <= n) {
            val ang = (-2.0 * PI / len).toFloat()
            val wLenR = cos(ang)
            val wLenI = sin(ang)
            var i = 0
            while (i < n) {
                var wR = 1f
                var wI = 0f
                val half = len shr 1
                for (k in 0 until half) {
                    val uR = real[i + k]
                    val uI = imag[i + k]
                    val vR = real[i + k + half] * wR - imag[i + k + half] * wI
                    val vI = real[i + k + half] * wI + imag[i + k + half] * wR
                    real[i + k] = uR + vR
                    imag[i + k] = uI + vI
                    real[i + k + half] = uR - vR
                    imag[i + k + half] = uI - vI
                    val nextWR = wR * wLenR - wI * wLenI
                    wI = wR * wLenI + wI * wLenR
                    wR = nextWR
                }
                i += len
            }
            len = len shl 1
        }
    }

    private fun softClip(x: Float): Float {
        if (x in -0.88f..0.88f) return x
        return tanh(x.toDouble()).toFloat() * 0.97f
    }

    private fun recomputeFilters(cfg: DspConfig, force: Boolean) {
        val bands = cfg.bandsDb
        for (i in 0 until 10) {
            val gain = bands.getOrElse(i) { 0f }.coerceIn(-12f, 12f)
            if (force || appliedConfig.bandsDb.getOrElse(i) { 0f } != gain) {
                eqLeft[i].setPeaking(sampleRate, EQ_FREQUENCIES_HZ[i], 1.41f, gain)
                eqRight[i].setPeaking(sampleRate, EQ_FREQUENCIES_HZ[i], 1.41f, gain)
            }
        }
        if (force || appliedConfig.bassBoost != cfg.bassBoost) {
            val bassDb = (cfg.bassBoost.coerceIn(0f, 1f) * 9.5f)
            bassShelfL.setLowShelf(sampleRate, 85f, bassDb)
            bassShelfR.setLowShelf(sampleRate, 85f, bassDb)
        }
        appliedConfig = cfg
    }

    private fun rebuildReverbBuffers(sr: Float) {
        val scale = (sr / 44100f).coerceIn(0.5f, 4.5f)
        val baseCombsL = intArrayOf(1116, 1188, 1277, 1356)
        val baseCombsR = intArrayOf(1139, 1211, 1300, 1379)
        combL = Array(4) { i -> DampedCombFilter((baseCombsL[i] * scale).toInt()) }
        combR = Array(4) { i -> DampedCombFilter((baseCombsR[i] * scale).toInt()) }
        apL = arrayOf(ReverbAllPassFilter((556 * scale).toInt()), ReverbAllPassFilter((441 * scale).toInt()))
        apR = arrayOf(ReverbAllPassFilter((579 * scale).toInt()), ReverbAllPassFilter((464 * scale).toInt()))
    }

    override fun onFlush() {
        resetDspState()
    }

    override fun onReset() {
        resetDspState()
        panPhase = 0.0
    }

    private fun resetDspState() {
        eqLeft.forEach { it.reset() }
        eqRight.forEach { it.reset() }
        bassShelfL.reset()
        bassShelfR.reset()
        combL.forEach { it.reset() }
        combR.forEach { it.reset() }
        apL.forEach { it.reset() }
        apR.forEach { it.reset() }
        fftRing.fill(0f)
        fftWriteIdx = 0
        vuEnvL = 0f
        vuEnvR = 0f
        beatDecay = 0f
    }
}
