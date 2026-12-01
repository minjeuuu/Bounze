package com.example.orng.audio

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.util.Locale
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
    val trebleBoost: Float = 0f,
    val stereoWidth: Float = 0.5f,
    val autoPan8dSpeed: Float = 0f,
    val balanceLr: Float = 0f,
    val monoDownmix: Boolean = false,
    val karaokeStrength: Float = 0f,
    val karaokeMode: String = "Full", // Full, Guide, Acapella
    val reverbPreset: String = "Off",
    val reverbWet: Float = 0f,
    val loudnessGainDb: Float = 0f
)

private class DspBiquad {
    var b0 = 1f
    var b1 = 0f
    var b2 = 0f
    var a1 = 0f
    var a2 = 0f
    private var z1 = 0f
    private var z2 = 0f

    fun setLowPass(sr: Float, freqHz: Float, q: Float = 0.70710678f) {
        val f = freqHz.coerceIn(20f, sr * 0.45f)
        val w0 = (2.0 * PI * f / sr).toFloat()
        val cosW = cos(w0)
        val alpha = sin(w0) / (2f * q)
        val a0 = 1f + alpha
        b0 = ((1f - cosW) * 0.5f) / a0
        b1 = (1f - cosW) / a0
        b2 = ((1f - cosW) * 0.5f) / a0
        a1 = (-2f * cosW) / a0
        a2 = (1f - alpha) / a0
    }

    fun setHighPass(sr: Float, freqHz: Float, q: Float = 0.70710678f) {
        val f = freqHz.coerceIn(20f, sr * 0.45f)
        val w0 = (2.0 * PI * f / sr).toFloat()
        val cosW = cos(w0)
        val alpha = sin(w0) / (2f * q)
        val a0 = 1f + alpha
        b0 = ((1f + cosW) * 0.5f) / a0
        b1 = (-(1f + cosW)) / a0
        b2 = ((1f + cosW) * 0.5f) / a0
        a1 = (-2f * cosW) / a0
        a2 = (1f - alpha) / a0
    }

    fun setAllPass(sr: Float, freqHz: Float, q: Float = 0.70710678f) {
        val f = freqHz.coerceIn(40f, sr * 0.42f)
        val w0 = (2.0 * PI * f / sr).toFloat()
        val cosW = cos(w0)
        val alpha = sin(w0) / (2f * q)
        val a0 = 1f + alpha
        b0 = (1f - alpha) / a0
        b1 = (-2f * cosW) / a0
        b2 = (1f + alpha) / a0
        a1 = (-2f * cosW) / a0
        a2 = (1f - alpha) / a0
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

    // 5-Band 4th-Order Linkwitz-Riley (24 dB/oct) Crossover for Studio-Grade Karaoke:
    // Band 1: Sub-Bass & Kick (< 160 Hz) — preserved 100%
    // Band 2: Low-Mid Warmth (160 Hz - 420 Hz) — gentle vocal chest attenuation
    // Band 3: Vocal Fundamental & Formants (420 Hz - 2400 Hz) — precision adaptive cancellation
    // Band 4: Vocal Presence & Sibilance (2400 Hz - 5200 Hz) — adaptive de-essing & clarity
    // Band 5: High Air & Cymbals (> 5200 Hz) — preserved for crisp stereo shimmer
    private val lrSub1 = DspBiquad()
    private val lrSub2 = DspBiquad()
    private val lrWarm1 = DspBiquad()
    private val lrWarm2 = DspBiquad()
    private val lrBody1 = DspBiquad()
    private val lrBody2 = DspBiquad()
    private val lrAir1 = DspBiquad()
    private val lrAir2 = DspBiquad()

    // Anti-hollowness stereo body reconstruction all-pass diffusers
    private val sideAllPassL1 = DspBiquad()
    private val sideAllPassL2 = DspBiquad()
    private val sideAllPassR1 = DspBiquad()
    private val sideAllPassR2 = DspBiquad()

    // Adaptive Wiener-style vocal dominance & transient preservation envelopes
    private var smoothedKaraoke = 0f
    private var envL2 = 1e-6f
    private var envR2 = 1e-6f
    private var envLR = 0f
    private var envBodySq = 1e-6f
    private var envPresSq = 1e-6f
    private var envSideSq = 1e-6f
    private var fastTransientEnv = 0f
    private var slowTransientEnv = 0f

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
        return inputAudioFormat
    }

    override fun onFlush() {
        z1L.fill(0f)
        z2L.fill(0f)
        z1R.fill(0f)
        z2R.fill(0f)
        lrSub1.reset(); lrSub2.reset()
        lrWarm1.reset(); lrWarm2.reset()
        lrBody1.reset(); lrBody2.reset()
        lrAir1.reset(); lrAir2.reset()
        sideAllPassL1.reset(); sideAllPassL2.reset()
        sideAllPassR1.reset(); sideAllPassR2.reset()
        envL2 = 1e-6f
        envR2 = 1e-6f
        envLR = 0f
        envBodySq = 1e-6f
        envPresSq = 1e-6f
        envSideSq = 1e-6f
        fastTransientEnv = 0f
        slowTransientEnv = 0f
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
        smoothedKaraoke = 0f
        onFlush()
    }

    private fun recalculateKaraokeCrossovers() {
        val sr = sampleRate
        lrSub1.setLowPass(sr, 160f)
        lrSub2.setLowPass(sr, 160f)

        lrWarm1.setLowPass(sr, 420f)
        lrWarm2.setLowPass(sr, 420f)

        lrBody1.setHighPass(sr, 2400f)
        lrBody2.setHighPass(sr, 2400f)

        lrAir1.setHighPass(sr, 5200f)
        lrAir2.setHighPass(sr, 5200f)

        sideAllPassL1.setAllPass(sr, 480f, 0.7071f)
        sideAllPassL2.setAllPass(sr, 1520f, 0.7071f)
        sideAllPassR1.setAllPass(sr, 820f, 0.7071f)
        sideAllPassR2.setAllPass(sr, 2480f, 0.7071f)
    }

    private fun recalculateBiquads() {
        val sr = sampleRate
        val cfg = config
        for (i in 0 until 10) {
            val freq = EqPresets.bandFrequenciesHz[i].coerceAtMost(sr * 0.45f)
            val extraBass = if (i <= 1) cfg.bassBoost * 6f else 0f
            val extraTreble = if (i >= 8) cfg.trebleBoost * 6f else 0f
            val gainDb = if (cfg.eqEnabled && !cfg.eqBypassAB) {
                (cfg.bandsDb.getOrElse(i) { 0f } + extraBass + extraTreble).coerceIn(-12f, 12f)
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
        val targetKaraoke = if (bypassAll || channelCount != 2) 0f else cfg.karaokeStrength.coerceIn(0f, 1f)
        val modeUpper = cfg.karaokeMode.trim().uppercase(Locale.US)
        val smoothStep = 0.0025f
        val envAlpha = 0.008f

        val reverbKey = cfg.reverbPreset.trim().uppercase(Locale.US)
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

            smoothedKaraoke += (targetKaraoke - smoothedKaraoke) * smoothStep
            val k = smoothedKaraoke.coerceIn(0f, 1f)

            if (!bypassAll) {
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

                val rawMid = (l + r) * 0.5f
                val rawSide = (l - r) * 0.5f

                if (k > 0.004f && channelCount == 2) {
                    // 5-band 24dB/oct Linkwitz-Riley split of Mid channel
                    val midSub = lrSub2.process(lrSub1.process(rawMid))
                    val midBelow420 = lrWarm2.process(lrWarm1.process(rawMid))
                    val midWarm = midBelow420 - midSub
                    val midAbove2k4 = lrBody2.process(lrBody1.process(rawMid))
                    val midAir = lrAir2.process(lrAir1.process(midAbove2k4))
                    val midPresence = midAbove2k4 - midAir
                    val midVocalBody = rawMid - midBelow420 - midAbove2k4

                    // Stereo correlation & dual-band Wiener vocal dominance
                    envL2 += (l * l - envL2) * envAlpha
                    envR2 += (r * r - envR2) * envAlpha
                    envLR += (l * r - envLR) * envAlpha
                    val corr = (envLR / (sqrt(envL2 * envR2) + 1e-6f)).coerceIn(0f, 1f)

                    envBodySq += (midVocalBody * midVocalBody - envBodySq) * envAlpha
                    envPresSq += (midPresence * midPresence - envPresSq) * envAlpha
                    envSideSq += (rawSide * rawSide - envSideSq) * envAlpha

                    val bodyDominance = (envBodySq / (envBodySq + envSideSq * 1.15f + 1e-7f)).coerceIn(0.25f, 1f)
                    val presDominance = (envPresSq / (envPresSq + envSideSq * 1.15f + 1e-7f)).coerceIn(0.25f, 1f)

                    // Percussive transient detector (preserves snare/clap snap in center channel)
                    val absMid = abs(rawMid)
                    fastTransientEnv += (absMid - fastTransientEnv) * 0.12f
                    slowTransientEnv += (absMid - slowTransientEnv) * 0.004f
                    val transientBoost = ((fastTransientEnv - slowTransientEnv * 1.55f) * 2.2f).coerceIn(0f, 0.35f)

                    val bodyWeight = ((0.52f + 0.28f * corr + 0.20f * bodyDominance) - transientBoost).coerceIn(0.40f, 1f)
                    val presWeight = ((0.50f + 0.28f * corr + 0.22f * presDominance) - transientBoost * 0.6f).coerceIn(0.40f, 1f)

                    val processedMid: Float
                    val sideScale: Float
                    val diffuseMix: Float

                    when (modeUpper) {
                        "ACAPELLA" -> {
                            val subKeep = (1f - k * 0.85f).coerceIn(0.12f, 1f)
                            val warmKeep = (1f - k * 0.30f).coerceIn(0.60f, 1f)
                            val bodyBoost = 1f + k * 0.38f * bodyWeight
                            val presBoost = 1f + k * 0.26f * presWeight
                            val airKeep = (1f - k * 0.50f).coerceIn(0.40f, 1f)
                            processedMid = midSub * subKeep + midWarm * warmKeep + midVocalBody * bodyBoost + midPresence * presBoost + midAir * airKeep
                            sideScale = (1f - k * 0.94f).coerceIn(0.04f, 1f)
                            diffuseMix = 0f
                        }

                        "GUIDE" -> {
                            val warmKeep = (1f - k * 0.32f * bodyWeight).coerceIn(0.58f, 1f)
                            val bodyKeep = (1f - k * 0.62f * bodyWeight).coerceIn(0.30f, 1f)
                            val presKeep = (1f - k * 0.50f * presWeight).coerceIn(0.38f, 1f)
                            val subBoost = 1f + k * 0.14f
                            processedMid = midSub * subBoost + midWarm * warmKeep + midVocalBody * bodyKeep + midPresence * presKeep + midAir * 0.95f
                            sideScale = widthGain * (1f + k * 0.18f)
                            diffuseMix = k * 0.16f
                        }

                        else -> {
                            // Full studio instrumental: surgical vocal removal + warm low-end + crisp cymbals
                            val warmKeep = (1f - k * 0.56f * bodyWeight).coerceIn(0.36f, 1f)
                            val bodyKeep = (1f - k * 0.96f * bodyWeight).coerceIn(0.03f, 1f)
                            val presKeep = (1f - k * 0.88f * presWeight).coerceIn(0.08f, 1f)
                            val subBoost = 1f + k * 0.20f
                            val airKeep = 1f - k * 0.06f
                            processedMid = midSub * subBoost + midWarm * warmKeep + midVocalBody * bodyKeep + midPresence * presKeep + midAir * airKeep
                            sideScale = widthGain * (1f + k * 0.26f)
                            diffuseMix = k * 0.28f
                        }
                    }

                    val sideRaw = rawSide * sideScale
                    if (diffuseMix > 0.01f) {
                        val diffL = sideAllPassL2.process(sideAllPassL1.process(sideRaw))
                        val diffR = sideAllPassR2.process(sideAllPassR1.process(-sideRaw))
                        val sideL = sideRaw * (1f - diffuseMix) + diffL * diffuseMix
                        val sideR = (-sideRaw) * (1f - diffuseMix) + diffR * diffuseMix
                        l = processedMid + sideL
                        r = processedMid + sideR
                    } else {
                        l = processedMid + sideRaw
                        r = processedMid - sideRaw
                    }
                } else {
                    val side = rawSide * widthGain
                    l = rawMid + side
                    r = rawMid - side
                }

                if (cfg.monoDownmix) {
                    val m = (l + r) * 0.5f
                    l = m; r = m
                }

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
