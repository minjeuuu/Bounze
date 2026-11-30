package com.example.orng.audio

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

data class DspConfig(
    val eqEnabled: Boolean = true,
    val eqBypassAB: Boolean = false,
    val preampDb: Float = 0f,
    val bandsDb: List<Float> = List(10) { 0f },
    val bassBoost: Float = 0f,
    val stereoWidth: Float = 0.5f,
    val autoPan8dSpeed: Float = 0f,
    val balanceLr: Float = 0f,
    val monoDownmix: Boolean = false,
    val karaokeStrength: Float = 0f,
    val reverbPreset: String = "Off",
    val reverbWet: Float = 0f,
    val loudnessGainDb: Float = 0f
)

@OptIn(UnstableApi::class)
class OrngDspAudioProcessor : BaseAudioProcessor() {

    @Volatile
    private var config = DspConfig()

    private var sampleRate = 44100f
    private var channelCount = 2

    // 10-band biquad state per channel (L, R)
    private val b0 = FloatArray(10) { 1f }
    private val b1 = FloatArray(10)
    private val b2 = FloatArray(10)
    private val a1 = FloatArray(10)
    private val a2 = FloatArray(10)
    private val z1L = FloatArray(10)
    private val z2L = FloatArray(10)
    private val z1R = FloatArray(10)
    private val z2R = FloatArray(10)

    // Stage 1 Karaoke: 135 Hz Low-Pass on Mid (preserves center kick & sub-bass only)
    private var lpB0 = 0f; private var lpB1 = 0f; private var lpB2 = 0f
    private var lpA1 = 0f; private var lpA2 = 0f
    private var lpZ1 = 0f; private var lpZ2 = 0f

    // Stage 2 Karaoke: 9500 Hz High-Pass on Mid (preserves ultra-high cymbal sparkle, cuts vocal sibilance)
    private var hpB0 = 0f; private var hpB1 = 0f; private var hpB2 = 0f
    private var hpA1 = 0f; private var hpA2 = 0f
    private var hpZ1 = 0f; private var hpZ2 = 0f

    // Stage 3 Karaoke: 1800 Hz Peaking Notch on Side channel (suppresses stereo vocal reverb bleed)
    private var sideNotchB0 = 1f; private var sideNotchB1 = 0f; private var sideNotchB2 = 0f
    private var sideNotchA1 = 0f; private var sideNotchA2 = 0f
    private var sideNotchZ1 = 0f; private var sideNotchZ2 = 0f

    // Envelope trackers for adaptive center-vocal suppression
    private var envMid = 0f
    private var envSide = 0f

    // Schroeder comb delay buffers
    private val combDelays = intArrayOf(1557, 1617, 1491, 1422)
    private val combBufL = Array(4) { FloatArray(2400) }
    private val combBufR = Array(4) { FloatArray(2400) }
    private val combIdx = IntArray(4)

    private var lfoPhase = 0.0
    private val fftSize = 128
    private val fftWindow = FloatArray(fftSize)
    private val smoothBins = FloatArray(32)
    private var smoothPeakL = 0f
    private var smoothPeakR = 0f
    private var smoothRmsL = 0f
    private var smoothRmsR = 0f
    private var fftWriteIdx = 0
    private var prevBassEnergy = 0f
    private var beatPulse = 0f
    private var sampleCounter = 0
    private var publishIntervalFrames = 735

    fun updateConfig(next: DspConfig) {
        config = next
        recalculateBiquads()
        recalculateSideVocalNotch()
    }

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioFormat.NOT_SET
        }
        sampleRate = inputAudioFormat.sampleRate.toFloat().coerceAtLeast(8000f)
        channelCount = inputAudioFormat.channelCount.coerceIn(1, 2)
        publishIntervalFrames = (sampleRate / 60f).toInt().coerceIn(256, 2048)
        recalculateBiquads()
        recalculateKaraokeCrossovers()
        recalculateSideVocalNotch()
        return inputAudioFormat
    }

    override fun onFlush() {
        z1L.fill(0f)
        z2L.fill(0f)
        z1R.fill(0f)
        z2R.fill(0f)
        lpZ1 = 0f; lpZ2 = 0f
        hpZ1 = 0f; hpZ2 = 0f
        sideNotchZ1 = 0f; sideNotchZ2 = 0f
        envMid = 0f; envSide = 0f
        combBufL.forEach { it.fill(0f) }
        combBufR.forEach { it.fill(0f) }
        combIdx.fill(0)
        smoothBins.fill(0f)
        smoothPeakL = 0f
        smoothPeakR = 0f
        smoothRmsL = 0f
        smoothRmsR = 0f
        fftWriteIdx = 0
    }

    override fun onReset() {
        onFlush()
    }

    private fun recalculateKaraokeCrossovers() {
        val sr = sampleRate
        val q = 0.7071f

        // 135 Hz 2nd-order Butterworth Low-Pass for tight kick/sub-bass preservation
        val lpFreq = 135f.coerceAtMost(sr * 0.45f)
        val w0Lp = (2.0 * PI * lpFreq / sr).toFloat()
        val cosLp = cos(w0Lp)
        val alphaLp = sin(w0Lp) / (2f * q)
        val a0Lp = 1f + alphaLp
        lpB0 = ((1f - cosLp) * 0.5f) / a0Lp
        lpB1 = (1f - cosLp) / a0Lp
        lpB2 = ((1f - cosLp) * 0.5f) / a0Lp
        lpA1 = (-2f * cosLp) / a0Lp
        lpA2 = (1f - alphaLp) / a0Lp

        // 9500 Hz 2nd-order Butterworth High-Pass for ultra-high air only (eliminates 4-8 kHz vocal sibilance)
        val hpFreq = 9500f.coerceAtMost(sr * 0.45f)
        val w0Hp = (2.0 * PI * hpFreq / sr).toFloat()
        val cosHp = cos(w0Hp)
        val alphaHp = sin(w0Hp) / (2f * q)
        val a0Hp = 1f + alphaHp
        hpB0 = ((1f + cosHp) * 0.5f) / a0Hp
        hpB1 = (-(1f + cosHp)) / a0Hp
        hpB2 = ((1f + cosHp) * 0.5f) / a0Hp
        hpA1 = (-2f * cosHp) / a0Hp
        hpA2 = (1f - alphaHp) / a0Hp
    }

    private fun recalculateSideVocalNotch() {
        val k = config.karaokeStrength.coerceIn(0f, 1f)
        if (k < 0.05f) {
            sideNotchB0 = 1f; sideNotchB1 = 0f; sideNotchB2 = 0f
            sideNotchA1 = 0f; sideNotchA2 = 0f
            return
        }
        // Dip stereo vocal reverb presence (-7.5 dB at 100% karaoke) around 1.8 kHz
        val gainDb = -7.5f * k
        val a = 10.0.pow(gainDb / 40.0).toFloat()
        val freq = 1800f.coerceAtMost(sampleRate * 0.45f)
        val w0 = (2.0 * PI * freq / sampleRate).toFloat()
        val cosW0 = cos(w0)
        val sinW0 = sin(w0)
        val q = 0.85f
        val alpha = sinW0 / (2f * q)
        val normA0 = 1f + alpha / a
        sideNotchB0 = (1f + alpha * a) / normA0
        sideNotchB1 = (-2f * cosW0) / normA0
        sideNotchB2 = (1f - alpha * a) / normA0
        sideNotchA1 = (-2f * cosW0) / normA0
        sideNotchA2 = (1f - alpha / a) / normA0
    }

    private fun recalculateBiquads() {
        val sr = sampleRate
        val cfg = config
        for (i in 0 until 10) {
            val freq = EqPresets.bandFrequenciesHz[i].coerceAtMost(sr * 0.45f)
            val extraBass = if (i <= 1) cfg.bassBoost * 6f else 0f
            val gainDb = if (cfg.eqEnabled && !cfg.eqBypassAB) {
                (cfg.bandsDb.getOrElse(i) { 0f } + extraBass).coerceIn(-12f, 12f)
            } else {
                0f
            }
            if (abs(gainDb) < 0.05f) {
                b0[i] = 1f; b1[i] = 0f; b2[i] = 0f; a1[i] = 0f; a2[i] = 0f
                continue
            }
            val a = 10.0.pow(gainDb / 40.0).toFloat()
            val w0 = (2.0 * PI * freq / sr).toFloat()
            val cosW0 = cos(w0)
            val sinW0 = sin(w0)
            val q = 1.41f
            val alpha = sinW0 / (2f * q)

            val normA0 = 1f + alpha / a
            b0[i] = (1f + alpha * a) / normA0
            b1[i] = (-2f * cosW0) / normA0
            b2[i] = (1f - alpha * a) / normA0
            a1[i] = (-2f * cosW0) / normA0
            a2[i] = (1f - alpha / a) / normA0
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val outBuffer = replaceOutputBuffer(remaining)
        val cfg = config
        val bypassAll = cfg.eqBypassAB
        val preampGain = if (bypassAll) 1f else 10.0.pow((cfg.preampDb + cfg.loudnessGainDb) / 20.0).toFloat()
        val widthGain = 0.5f + cfg.stereoWidth.coerceIn(0f, 1.5f)
        val karaoke = cfg.karaokeStrength.coerceIn(0f, 1f)

        val reverbKey = cfg.reverbPreset.trim().uppercase()
        val reverbFeedback = when (reverbKey) {
            "SMALL ROOM", "SMALL_ROOM" -> 0.54f
            "CONCERT HALL", "LARGE_HALL", "HALL" -> 0.74f
            "CATHEDRAL" -> 0.84f
            "DREAMY CLOUD", "DREAMY_CLOUD" -> 0.80f
            else -> 0f
        }
        val reverbWet = if (reverbFeedback <= 0f || bypassAll) 0f else cfg.reverbWet.coerceIn(0f, 0.85f)

        var peakL = 0f
        var peakR = 0f
        var sumSqL = 0.0
        var sumSqR = 0.0
        var windowFrames = 0
        var clipped = false

        val bytesPerFrame = 2 * channelCount
        while (inputBuffer.remaining() >= bytesPerFrame) {
            val rawL = inputBuffer.short / 32768f
            val rawR = if (channelCount == 2) inputBuffer.short / 32768f else rawL

            var l = rawL * preampGain
            var r = rawR * preampGain

            if (!bypassAll) {
                // 10-band biquad EQ
                for (band in 0 until 10) {
                    if (b0[band] != 1f || b1[band] != 0f) {
                        val outL = b0[band] * l + z1L[band]
                        z1L[band] = b1[band] * l - a1[band] * outL + z2L[band]
                        z2L[band] = b2[band] * l - a2[band] * outL
                        l = outL

                        val outR = b0[band] * r + z1R[band]
                        z1R[band] = b1[band] * r - a1[band] * outR + z2R[band]
                        z2R[band] = b2[band] * r - a2[band] * outR
                        r = outR
                    }
                }

                // 3-Stage Studio Karaoke Vocal Cancellation & Stereo Widener
                val rawMid = (l + r) * 0.5f
                val rawSide = (l - r) * 0.5f

                var processedMid = rawMid
                var processedSide = rawSide

                if (karaoke > 0.01f && channelCount == 2) {
                    // Stage 1: Tight 135 Hz center sub-bass anchor
                    val midLow = lpB0 * rawMid + lpZ1
                    lpZ1 = lpB1 * rawMid - lpA1 * midLow + lpZ2
                    lpZ2 = lpB2 * rawMid - lpA2 * midLow

                    // Stage 2: 9.5 kHz ultra-high air
                    val midHigh = hpB0 * rawMid + hpZ1
                    hpZ1 = hpB1 * rawMid - hpA1 * midHigh + hpZ2
                    hpZ2 = hpB2 * rawMid - hpA2 * midHigh

                    // Adaptive center-dominance gate: cuts harder when center vocal dominates stereo side
                    val midVocal = rawMid - midLow - midHigh
                    envMid = envMid * 0.992f + abs(midVocal) * 0.008f
                    envSide = envSide * 0.992f + abs(rawSide) * 0.008f
                    val centerDominance = (envMid / (envMid + envSide + 1e-5f)).coerceIn(0f, 1f)
                    val adaptiveCut = (karaoke * (0.85f + centerDominance * 0.30f)).coerceIn(0f, 1f)

                    val vocalKeep = (1f - adaptiveCut).coerceIn(0f, 1f)
                    val airKeep = (1f - karaoke * 0.90f).coerceIn(0f, 1f)
                    val subBoost = 1f + karaoke * 0.18f
                    processedMid = midLow * subBoost + midVocal * vocalKeep + midHigh * airKeep

                    // Stage 3: Side-channel 1.8 kHz vocal reverb notch
                    val notchedSide = sideNotchB0 * rawSide + sideNotchZ1
                    sideNotchZ1 = sideNotchB1 * rawSide - sideNotchA1 * notchedSide + sideNotchZ2
                    sideNotchZ2 = sideNotchB2 * rawSide - sideNotchA2 * notchedSide
                    processedSide = notchedSide
                }

                // Compensate instrumental stereo side loudness when karaoke is active
                val karaokeSideBoost = 1f + karaoke * 0.42f
                val side = processedSide * widthGain * karaokeSideBoost
                l = processedMid + side
                r = processedMid - side

                if (cfg.monoDownmix) {
                    val m = (l + r) * 0.5f
                    l = m; r = m
                }

                // Balance + 8D Auto-Panner
                var pan = cfg.balanceLr.coerceIn(-1f, 1f)
                if (cfg.autoPan8dSpeed > 0.01f) {
                    lfoPhase += (2.0 * PI * (cfg.autoPan8dSpeed * 0.45)) / sampleRate
                    if (lfoPhase > 2.0 * PI) lfoPhase -= 2.0 * PI
                    pan = (pan + sin(lfoPhase).toFloat() * 0.72f).coerceIn(-1f, 1f)
                }
                if (abs(pan) > 0.01f) {
                    l *= (1f - max(0f, pan) * 0.75f)
                    r *= (1f - max(0f, -pan) * 0.75f)
                }

                // Schroeder parallel comb reverb
                if (reverbWet > 0.01f && reverbFeedback > 0f) {
                    var revL = 0f
                    var revR = 0f
                    for (c in 0 until 4) {
                        val delay = combDelays[c]
                        val idx = combIdx[c]
                        val bufL = combBufL[c]
                        val bufR = combBufR[c]
                        val dL = bufL[idx]
                        val dR = bufR[idx]
                        bufL[idx] = l + dL * reverbFeedback
                        bufR[idx] = r + dR * reverbFeedback
                        combIdx[c] = (idx + 1) % delay
                        revL += dL
                        revR += dR
                    }
                    revL *= 0.25f
                    revR *= 0.25f
                    l = l * (1f - reverbWet * 0.4f) + revL * reverbWet
                    r = r * (1f - reverbWet * 0.4f) + revR * reverbWet
                }
            }

            // Soft-knee limiter / clipping protection
            if (abs(l) > 0.94f || abs(r) > 0.94f) {
                clipped = true
                l = tanh(l.toDouble()).toFloat() * 0.96f
                r = tanh(r.toDouble()).toFloat() * 0.96f
            }

            peakL = max(peakL, abs(l))
            peakR = max(peakR, abs(r))
            sumSqL += (l * l).toDouble()
            sumSqR += (r * r).toDouble()
            windowFrames++

            fftWindow[fftWriteIdx] = (l + r) * 0.5f
            fftWriteIdx = (fftWriteIdx + 1) % fftSize
            sampleCounter++
            if (sampleCounter >= publishIntervalFrames) {
                val count = max(1, windowFrames)
                val rmsL = sqrt(sumSqL / count).toFloat().coerceIn(0f, 1f)
                val rmsR = sqrt(sumSqR / count).toFloat().coerceIn(0f, 1f)
                sampleCounter = 0
                publishAnalysis(peakL, peakR, rmsL, rmsR, clipped)
                peakL = 0f; peakR = 0f; sumSqL = 0.0; sumSqR = 0.0; windowFrames = 0; clipped = false
            }

            outBuffer.putShort((l * 32767f).toInt().coerceIn(-32768, 32767).toShort())
            if (channelCount == 2) {
                outBuffer.putShort((r * 32767f).toInt().coerceIn(-32768, 32767).toShort())
            }
        }
        outBuffer.flip()
    }

    private fun publishAnalysis(peakL: Float, peakR: Float, rmsL: Float, rmsR: Float, clipped: Boolean) {
        val real = FloatArray(fftSize)
        val imag = FloatArray(fftSize)
        val waveformOut = MutableList(32) { idx ->
            fftWindow[(fftWriteIdx + idx * 4) % fftSize].coerceIn(-1f, 1f)
        }
        for (i in 0 until fftSize) {
            val hann = 0.5f * (1f - cos(2.0 * PI * i / (fftSize - 1)).toFloat())
            real[i] = fftWindow[(fftWriteIdx + i) % fftSize] * hann
        }
        fftRadix2(real, imag)

        val bins = MutableList(32) { b ->
            val start = 1 + b * 2
            val end = min(fftSize / 2 - 1, start + 2)
            var mag = 0f
            for (k in start until end) {
                mag += sqrt(real[k] * real[k] + imag[k] * imag[k])
            }
            val raw = ((mag / max(1, end - start)) * 0.30f).coerceIn(0f, 1f)
            val smoothed = if (raw > smoothBins[b]) {
                smoothBins[b] * 0.35f + raw * 0.65f
            } else {
                smoothBins[b] * 0.78f + raw * 0.22f
            }
            smoothBins[b] = smoothed
            smoothed
        }

        smoothPeakL = if (peakL > smoothPeakL) peakL else smoothPeakL * 0.80f + peakL * 0.20f
        smoothPeakR = if (peakR > smoothPeakR) peakR else smoothPeakR * 0.80f + peakR * 0.20f
        smoothRmsL = smoothRmsL * 0.45f + rmsL * 0.55f
        smoothRmsR = smoothRmsR * 0.45f + rmsR * 0.55f

        val subBass = bins.take(3).average().toFloat().coerceIn(0f, 1f)
        val bass = bins.take(6).average().toFloat().coerceIn(0f, 1f)
        val mid = bins.subList(6, 18).average().toFloat().coerceIn(0f, 1f)
        val treble = bins.drop(18).average().toFloat().coerceIn(0f, 1f)
        val peakLevel = max(smoothPeakL, smoothPeakR).coerceIn(0f, 1f)
        val rmsLevel = ((smoothRmsL + smoothRmsR) * 0.5f).coerceIn(0f, 1f)
        val overall = (rmsLevel * 0.65f + peakLevel * 0.35f).coerceIn(0f, 1f)

        val flux = bass - prevBassEnergy
        prevBassEnergy = prevBassEnergy * 0.72f + bass * 0.28f
        beatPulse = if (flux > 0.075f && bass > 0.12f) {
            1f
        } else {
            max(rmsLevel * 0.38f, beatPulse * 0.84f).coerceIn(0f, 1f)
        }

        AudioAnalysisBus.publish(
            AudioTelemetry(
                fftBins = bins,
                waveform = waveformOut,
                leftVu = smoothPeakL.coerceIn(0f, 1f),
                rightVu = smoothPeakR.coerceIn(0f, 1f),
                leftRms = smoothRmsL.coerceIn(0f, 1f),
                rightRms = smoothRmsR.coerceIn(0f, 1f),
                rmsLevel = rmsLevel,
                peakLevel = peakLevel,
                subBassEnergy = subBass,
                bassEnergy = bass,
                midEnergy = mid,
                trebleEnergy = treble,
                overallEnergy = overall,
                beatPulse = beatPulse,
                isClipping = clipped
            )
        )
    }

    private fun fftRadix2(real: FloatArray, imag: FloatArray) {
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
            val ang = -2.0 * PI / len
            val wLenR = cos(ang).toFloat()
            val wLenI = sin(ang).toFloat()
            var i = 0
            while (i < n) {
                var wR = 1f
                var wI = 0f
                for (k in 0 until len / 2) {
                    val uR = real[i + k]
                    val uI = imag[i + k]
                    val vR = real[i + k + len / 2] * wR - imag[i + k + len / 2] * wI
                    val vI = real[i + k + len / 2] * wI + imag[i + k + len / 2] * wR
                    real[i + k] = uR + vR
                    imag[i + k] = uI + vI
                    real[i + k + len / 2] = uR - vR
                    imag[i + k + len / 2] = uI - vI
                    val nextWR = wR * wLenR - wI * wLenI
                    wI = wR * wLenI + wI * wLenR
                    wR = nextWR
                }
                i += len
            }
            len = len shl 1
        }
    }
}
