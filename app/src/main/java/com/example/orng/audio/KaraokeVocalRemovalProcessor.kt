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
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

enum class KaraokeEngineMode(val id: String, val label: String) {
    INSTRUMENTAL("instrumental", "Full Karaoke"),
    GUIDE_VOCAL("guide_vocal", "Guide Vocal"),
    VOCAL_ISOLATE("vocal_isolate", "Acapella Isolate");

    companion object {
        fun byId(id: String): KaraokeEngineMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: INSTRUMENTAL
    }
}

data class KaraokeDspConfig(
    /** 0.0f = Bypass (Off), 1.0f = Maximum vocal removal / isolation */
    val strength: Float = 0f,
    val mode: KaraokeEngineMode = KaraokeEngineMode.INSTRUMENTAL,
    /** Preserves center-panned kick drum & sub-bass below 185 Hz (0f..1f) */
    val bassPreserve: Float = 0.98f,
    /** Preserves high-frequency cymbals/air above 8.5 kHz (0f..1f) */
    val airPreserve: Float = 0.88f,
    /** Stereo width compensation after mid cancellation (0.8f..1.45f) */
    val stereoWidth: Float = 1.24f,
    /** Extra de-essing / sibilance attenuation in 3.6-8.5 kHz center (0f..1f) */
    val sibilanceCut: Float = 0.84f
)

private class KaraokeBiquad {
    private var b0 = 1f
    private var b1 = 0f
    private var b2 = 0f
    private var a1 = 0f
    private var a2 = 0f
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
        val f = freqHz.coerceIn(40f, sr * 0.44f)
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

    fun setLowShelf(sr: Float, freqHz: Float, gainDb: Float) {
        val f = freqHz.coerceIn(30f, sr * 0.42f)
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

    fun setHighShelf(sr: Float, freqHz: Float, gainDb: Float) {
        val f = freqHz.coerceIn(1000f, sr * 0.42f)
        val a = 10.0.pow(gainDb / 40.0).toFloat()
        val w0 = (2.0 * PI * f / sr).toFloat()
        val cosW = cos(w0)
        val sinW = sin(w0)
        val alpha = sinW * 0.70710678f
        val twoSqrtAAlpha = 2f * sqrt(a) * alpha
        val a0 = (a + 1f) - (a - 1f) * cosW + twoSqrtAAlpha
        b0 = (a * ((a + 1f) + (a - 1f) * cosW + twoSqrtAAlpha)) / a0
        b1 = (-2f * a * ((a - 1f) + (a + 1f) * cosW)) / a0
        b2 = (a * ((a + 1f) + (a - 1f) * cosW - twoSqrtAAlpha)) / a0
        a1 = (2f * ((a - 1f) - (a + 1f) * cosW)) / a0
        a2 = ((a + 1f) - (a - 1f) * cosW - twoSqrtAAlpha) / a0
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

/**
 * Studio-grade Phase-Coherent 4th-Order Linkwitz-Riley (24 dB/oct) 4-Band Adaptive Mid-Side
 * Karaoke & Vocal Removal AudioProcessor for Media3 ExoPlayer:
 * - Band 1 (< 185 Hz): Sub-Bass & Kick Drum — preserved 100% and phase-aligned via APF
 * - Band 2 (185 Hz - 3600 Hz): Lead Vocal Core — surgical adaptive center cancellation + Wiener gating
 * - Band 3 (3600 Hz - 8500 Hz): Vocal Presence & Sibilance — adaptive de-essing
 * - Band 4 (> 8500 Hz): High Air & Cymbals — preserved for crisp stereo shimmer
 * - Percussive Transient Guard protects snare/clap snap in the center channel
 * - Dual Side-Channel Warmth & Air Restoration keeps instrumental backing rich, wide, and full
 */
@UnstableApi
class KaraokeVocalRemovalProcessor : BaseAudioProcessor() {

    private val configRef = AtomicReference(KaraokeDspConfig())

    @Volatile
    var lastCenterCorrelation: Float = 0f
        private set

    @Volatile
    var lastVocalSuppressionGain: Float = 1f
        private set

    private var sampleRate = 44100f

    // Crossover 1: 185 Hz (Sub vs Above-Sub)
    private val lr1Lp1 = KaraokeBiquad()
    private val lr1Lp2 = KaraokeBiquad()
    private val lr1Hp1 = KaraokeBiquad()
    private val lr1Hp2 = KaraokeBiquad()

    // Crossover 2: 3600 Hz (Vocal Core vs Upper)
    private val lr2Lp1 = KaraokeBiquad()
    private val lr2Lp2 = KaraokeBiquad()
    private val lr2Hp1 = KaraokeBiquad()
    private val lr2Hp2 = KaraokeBiquad()

    // Crossover 3: 8500 Hz (Sibilance vs Air)
    private val lr3Lp1 = KaraokeBiquad()
    private val lr3Lp2 = KaraokeBiquad()
    private val lr3Hp1 = KaraokeBiquad()
    private val lr3Hp2 = KaraokeBiquad()

    // All-pass phase alignment filters so all 4 bands sum flat to 0 dB with zero comb-filtering
    private val subAlignAt3k6 = KaraokeBiquad()
    private val subAlignAt8k5 = KaraokeBiquad()
    private val vocalAlignAt8k5 = KaraokeBiquad()

    // Side-channel warmth + air shelves so instrumental backing never sounds thin or muffled
    private val sideWarmthShelf = KaraokeBiquad()
    private val sideAirShelf = KaraokeBiquad()

    // Adaptive stereo correlation, Wiener dominance & percussive transient envelopes
    private var envL2 = 1e-6f
    private var envR2 = 1e-6f
    private var envLR = 0f
    private var envMidVocalSq = 1e-6f
    private var envSideSq = 1e-6f
    private var fastTransEnv = 0f
    private var slowTransEnv = 0f
    private var smoothedStrength = 0f

    fun setStrength(strength: Float) {
        val clamped = strength.coerceIn(0f, 1f)
        val cur = configRef.get()
        if (cur.strength != clamped) {
            configRef.set(cur.copy(strength = clamped))
        }
    }

    fun setMode(mode: KaraokeEngineMode) {
        val cur = configRef.get()
        if (cur.mode != mode) {
            configRef.set(cur.copy(mode = mode))
        }
    }

    fun updateConfig(transform: (KaraokeDspConfig) -> KaraokeDspConfig) {
        while (true) {
            val cur = configRef.get()
            val next = transform(cur)
            if (configRef.compareAndSet(cur, next)) return
        }
    }

    fun getConfig(): KaraokeDspConfig = configRef.get()

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT || inputAudioFormat.channelCount != 2) {
            return AudioFormat.NOT_SET
        }
        sampleRate = inputAudioFormat.sampleRate.toFloat().coerceAtLeast(8000f)
        computeCrossoverCoefficients(sampleRate)
        resetFilterStates()
        return inputAudioFormat
    }

    override fun isActive(): Boolean {
        return super.isActive() && (configRef.get().strength > 0.005f || smoothedStrength > 0.005f)
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val cfg = configRef.get()
        val targetStrength = cfg.strength.coerceIn(0f, 1f)

        if (targetStrength <= 0.005f && smoothedStrength <= 0.005f) {
            val out = replaceOutputBuffer(remaining)
            out.put(inputBuffer)
            out.flip()
            lastVocalSuppressionGain = 1f
            return
        }

        val out = replaceOutputBuffer(remaining)
        val frameCount = remaining / 4
        val smoothCoeff = 0.0025f
        val envCoeff = 0.007f
        val bassKeep = cfg.bassPreserve.coerceIn(0f, 1f)
        val airKeep = cfg.airPreserve.coerceIn(0f, 1f)
        val width = cfg.stereoWidth.coerceIn(0.8f, 1.45f)
        val sibCut = cfg.sibilanceCut.coerceIn(0f, 1f)
        val mode = cfg.mode

        var corrAccum = 0f
        var midGainAccum = 0f

        for (i in 0 until frameCount) {
            val inL = inputBuffer.short / 32768f
            val inR = inputBuffer.short / 32768f

            smoothedStrength += (targetStrength - smoothedStrength) * smoothCoeff
            val s = smoothedStrength

            val rawMid = (inL + inR) * 0.5f
            val rawSide = (inL - inR) * 0.5f

            // Phase-Coherent 4-Band Linkwitz-Riley (24 dB/oct) Mid Split
            val subRaw = lr1Lp2.process(lr1Lp1.process(rawMid))
            val midSubBass = subAlignAt8k5.process(subAlignAt3k6.process(subRaw))

            val aboveSub = lr1Hp2.process(lr1Hp1.process(rawMid))
            val vocalRaw = lr2Lp2.process(lr2Lp1.process(aboveSub))
            val midVocalCore = vocalAlignAt8k5.process(vocalRaw)

            val aboveVocal = lr2Hp2.process(lr2Hp1.process(aboveSub))
            val midSibilance = lr3Lp2.process(lr3Lp1.process(aboveVocal))
            val midAir = lr3Hp2.process(lr3Hp1.process(aboveVocal))

            // True L/R correlation & Wiener-style vocal dominance
            envL2 += (inL * inL - envL2) * envCoeff
            envR2 += (inR * inR - envR2) * envCoeff
            envLR += (inL * inR - envLR) * envCoeff
            val corr = (envLR / (sqrt(envL2 * envR2) + 1e-6f)).coerceIn(0f, 1f)
            corrAccum += corr

            envMidVocalSq += (midVocalCore * midVocalCore - envMidVocalSq) * envCoeff
            envSideSq += (rawSide * rawSide - envSideSq) * envCoeff
            val centerRatio = (envMidVocalSq / (envMidVocalSq + envSideSq * 1.15f + 1e-7f)).coerceIn(0.28f, 1f)

            // Percussive transient guard (preserves snare/clap snap in center channel)
            val absVocal = abs(midVocalCore)
            fastTransEnv += (absVocal - fastTransEnv) * 0.14f
            slowTransEnv += (absVocal - slowTransEnv) * 0.004f
            val transGuard = ((fastTransEnv - slowTransEnv * 1.8f) * 1.7f).coerceIn(0f, 0.26f)

            val adaptiveWeight = ((0.66f + 0.22f * corr + 0.12f * centerRatio) - transGuard).coerceIn(0.45f, 1f)

            // Dual Side-channel warmth + air restoration
            val enhancedSide = sideAirShelf.process(sideWarmthShelf.process(rawSide))
            val blendedSide = rawSide * (1f - s * 0.58f) + enhancedSide * (s * 0.58f)

            val processedMid: Float
            val sideScale: Float
            val makeup: Float

            when (mode) {
                KaraokeEngineMode.INSTRUMENTAL -> {
                    val midGain = (1f - s * 0.97f * adaptiveWeight).coerceIn(0.02f, 1f)
                    val sibGain = (1f - s * sibCut * adaptiveWeight).coerceIn(0.09f, 1f)
                    val subGain = (1f + s * (bassKeep - 0.78f)).coerceIn(0.92f, 1.22f)
                    val airGain = (1f - s * (1f - airKeep) * 0.42f).coerceIn(0.72f, 1f)
                    processedMid = midSubBass * subGain +
                        midVocalCore * midGain +
                        midSibilance * sibGain +
                        midAir * airGain
                    sideScale = 1f + s * (width - 1f) * 1.28f
                    makeup = 1f + s * 0.13f
                    midGainAccum += midGain
                }

                KaraokeEngineMode.GUIDE_VOCAL -> {
                    val midGain = (1f - s * 0.62f * adaptiveWeight).coerceIn(0.28f, 1f)
                    val sibGain = (1f - s * sibCut * 0.48f).coerceIn(0.45f, 1f)
                    processedMid = midSubBass * (1f + s * 0.12f) +
                        midVocalCore * midGain +
                        midSibilance * sibGain +
                        midAir * (1f - s * 0.08f)
                    sideScale = 1f + s * 0.18f
                    makeup = 1f + s * 0.06f
                    midGainAccum += midGain
                }

                KaraokeEngineMode.VOCAL_ISOLATE -> {
                    val sideGain = (1f - s * 0.94f).coerceIn(0.03f, 1f)
                    val vocalBoost = 1f + s * 0.36f * adaptiveWeight
                    processedMid = midSubBass * (1f - s * 0.86f) +
                        midVocalCore * vocalBoost +
                        midSibilance * (1f + s * 0.12f) +
                        midAir * (1f - s * 0.52f)
                    sideScale = sideGain
                    makeup = 1f + s * 0.06f
                    midGainAccum += sideGain
                }
            }

            val sideOut = blendedSide * sideScale
            val outL = softLimit((processedMid + sideOut) * makeup)
            val outR = softLimit((processedMid - sideOut) * makeup)

            out.putShort((outL * 32767f).toInt().coerceIn(-32768, 32767).toShort())
            out.putShort((outR * 32767f).toInt().coerceIn(-32768, 32767).toShort())
        }

        if (frameCount > 0) {
            lastCenterCorrelation = (corrAccum / frameCount).coerceIn(-1f, 1f)
            lastVocalSuppressionGain = (midGainAccum / frameCount).coerceIn(0f, 1f)
        }

        out.flip()
    }

    override fun onFlush() {
        resetFilterStates()
    }

    override fun onReset() {
        resetFilterStates()
        smoothedStrength = 0f
    }

    private fun softLimit(x: Float): Float {
        if (x in -0.90f..0.90f) return x
        return tanh(x.toDouble()).toFloat() * 0.96f
    }

    private fun computeCrossoverCoefficients(sr: Float) {
        val q = 0.70710678f
        val f1 = 185f
        val f2 = 3600f
        val f3 = 8500f

        lr1Lp1.setLowPass(sr, f1, q); lr1Lp2.setLowPass(sr, f1, q)
        lr1Hp1.setHighPass(sr, f1, q); lr1Hp2.setHighPass(sr, f1, q)

        lr2Lp1.setLowPass(sr, f2, q); lr2Lp2.setLowPass(sr, f2, q)
        lr2Hp1.setHighPass(sr, f2, q); lr2Hp2.setHighPass(sr, f2, q)

        lr3Lp1.setLowPass(sr, f3, q); lr3Lp2.setLowPass(sr, f3, q)
        lr3Hp1.setHighPass(sr, f3, q); lr3Hp2.setHighPass(sr, f3, q)

        subAlignAt3k6.setAllPass(sr, f2, q)
        subAlignAt8k5.setAllPass(sr, f3, q)
        vocalAlignAt8k5.setAllPass(sr, f3, q)

        sideWarmthShelf.setLowShelf(sr, 340f, 3.0f)
        sideAirShelf.setHighShelf(sr, 7500f, 1.8f)
    }

    private fun resetFilterStates() {
        lr1Lp1.reset(); lr1Lp2.reset(); lr1Hp1.reset(); lr1Hp2.reset()
        lr2Lp1.reset(); lr2Lp2.reset(); lr2Hp1.reset(); lr2Hp2.reset()
        lr3Lp1.reset(); lr3Lp2.reset(); lr3Hp1.reset(); lr3Hp2.reset()
        subAlignAt3k6.reset(); subAlignAt8k5.reset(); vocalAlignAt8k5.reset()
        sideWarmthShelf.reset(); sideAirShelf.reset()
        envL2 = 1e-6f
        envR2 = 1e-6f
        envLR = 0f
        envMidVocalSq = 1e-6f
        envSideSq = 1e-6f
        fastTransEnv = 0f
        slowTransEnv = 0f
    }
}
