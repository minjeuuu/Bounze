package com.example.orng.audio

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.PI
import kotlin.math.cos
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
    /** Preserves center-panned kick drum & sub-bass below 190 Hz (0f..1f) */
    val bassPreserve: Float = 0.94f,
    /** Preserves high-frequency cymbals/air above 8.5 kHz (0f..1f) */
    val airPreserve: Float = 0.80f,
    /** Stereo width compensation after mid cancellation (0.8f..1.45f) */
    val stereoWidth: Float = 1.24f,
    /** Extra de-essing / sibilance attenuation in 4.2-8.5 kHz center (0f..1f) */
    val sibilanceCut: Float = 0.78f
)

private class KaraokeBiquad {
    var b0 = 1f; var b1 = 0f; var b2 = 0f
    var a1 = 0f; var a2 = 0f
    private var z1 = 0f; private var z2 = 0f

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
        z1 = 0f; z2 = 0f
    }
}

/**
 * Studio-grade 4-band Linkwitz-Riley (24 dB/oct) adaptive Mid-Side Karaoke & Vocal Removal
 * AudioProcessor for Media3 ExoPlayer with true L/R correlation gating and phase diffusion.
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

    // 4th-order Linkwitz-Riley Mid Crossover
    private val lrLow1 = KaraokeBiquad()
    private val lrLow2 = KaraokeBiquad()
    private val lrMidHigh1 = KaraokeBiquad()
    private val lrMidHigh2 = KaraokeBiquad()
    private val lrAir1 = KaraokeBiquad()
    private val lrAir2 = KaraokeBiquad()

    // Anti-hollowness phase diffusers for stereo side reconstruction
    private val diffL = KaraokeBiquad()
    private val diffR = KaraokeBiquad()

    // Adaptive correlation envelope followers
    private var envL2 = 1e-6f
    private var envR2 = 1e-6f
    private var envLR = 0f
    private var envMidVocalSq = 1e-6f
    private var envSideSq = 1e-6f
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
        val envCoeff = 0.012f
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

            // 4-band Linkwitz-Riley (24 dB/oct) Mid split
            val midSubBass = lrLow2.process(lrLow1.process(rawMid))
            val midAbove4k = lrMidHigh2.process(lrMidHigh1.process(rawMid))
            val midAir = lrAir2.process(lrAir1.process(midAbove4k))
            val midSibilance = midAbove4k - midAir
            val midVocalCore = rawMid - midSubBass - midAbove4k

            // True L/R correlation & center dominance
            envL2 += (inL * inL - envL2) * envCoeff
            envR2 += (inR * inR - envR2) * envCoeff
            envLR += (inL * inR - envLR) * envCoeff
            val corr = (envLR / (sqrt(envL2 * envR2) + 1e-6f)).coerceIn(0f, 1f)
            corrAccum += corr

            envMidVocalSq += (midVocalCore * midVocalCore - envMidVocalSq) * envCoeff
            envSideSq += (rawSide * rawSide - envSideSq) * envCoeff
            val centerRatio = (envMidVocalSq / (envMidVocalSq + envSideSq + 1e-7f)).coerceIn(0.35f, 1f)
            val adaptiveWeight = (0.55f + 0.25f * corr + 0.20f * centerRatio).coerceIn(0.55f, 1f)

            val processedMid: Float
            val sideScale: Float
            val diffuseMix: Float

            when (mode) {
                KaraokeEngineMode.INSTRUMENTAL -> {
                    val midGain = (1f - s * 0.975f * adaptiveWeight).coerceIn(0.015f, 1f)
                    val sibGain = (1f - s * sibCut * adaptiveWeight).coerceIn(0.12f, 1f)
                    val subGain = (1f + s * (bassKeep - 0.78f)).coerceIn(0.85f, 1.18f)
                    val airGain = (1f - s * (1f - airKeep) * 0.5f).coerceIn(0.65f, 1f)
                    processedMid = midSubBass * subGain + midVocalCore * midGain + midSibilance * sibGain + midAir * airGain
                    sideScale = 1f + s * (width - 1f) * 1.35f
                    diffuseMix = s * 0.34f
                    midGainAccum += midGain
                }

                KaraokeEngineMode.GUIDE_VOCAL -> {
                    val midGain = (1f - s * 0.64f * adaptiveWeight).coerceIn(0.28f, 1f)
                    val sibGain = (1f - s * sibCut * 0.52f).coerceIn(0.45f, 1f)
                    processedMid = midSubBass * (1f + s * 0.12f) + midVocalCore * midGain + midSibilance * sibGain + midAir * (1f - s * 0.08f)
                    sideScale = 1f + s * 0.20f
                    diffuseMix = s * 0.18f
                    midGainAccum += midGain
                }

                KaraokeEngineMode.VOCAL_ISOLATE -> {
                    val sideGain = (1f - s * 0.92f).coerceIn(0.05f, 1f)
                    val vocalBoost = 1f + s * 0.34f * adaptiveWeight
                    processedMid = midSubBass * (1f - s * 0.78f) + midVocalCore * vocalBoost + midSibilance * (1f + s * 0.12f) + midAir * (1f - s * 0.45f)
                    sideScale = sideGain
                    diffuseMix = 0f
                    midGainAccum += sideGain
                }
            }

            val sideRaw = rawSide * sideScale
            val makeup = if (mode == KaraokeEngineMode.INSTRUMENTAL) 1f + s * 0.14f else 1f + s * 0.08f
            val sumL: Float
            val sumR: Float
            if (diffuseMix > 0.01f) {
                val dL = diffL.process(sideRaw)
                val dR = diffR.process(-sideRaw)
                sumL = (processedMid + sideRaw * (1f - diffuseMix) + dL * diffuseMix) * makeup
                sumR = (processedMid + (-sideRaw) * (1f - diffuseMix) + dR * diffuseMix) * makeup
            } else {
                sumL = (processedMid + sideRaw) * makeup
                sumR = (processedMid - sideRaw) * makeup
            }

            val outL = softLimit(sumL)
            val outR = softLimit(sumR)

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
        if (x in -0.88f..0.88f) return x
        return tanh(x.toDouble()).toFloat() * 0.96f
    }

    private fun computeCrossoverCoefficients(sr: Float) {
        lrLow1.setLowPass(sr, 190f)
        lrLow2.setLowPass(sr, 190f)
        lrMidHigh1.setHighPass(sr, 4200f)
        lrMidHigh2.setHighPass(sr, 4200f)
        lrAir1.setHighPass(sr, 8500f)
        lrAir2.setHighPass(sr, 8500f)
        diffL.setAllPass(sr, 680f, 0.7071f)
        diffR.setAllPass(sr, 1340f, 0.7071f)
    }

    private fun resetFilterStates() {
        lrLow1.reset(); lrLow2.reset()
        lrMidHigh1.reset(); lrMidHigh2.reset()
        lrAir1.reset(); lrAir2.reset()
        diffL.reset(); diffR.reset()
        envL2 = 1e-6f
        envR2 = 1e-6f
        envLR = 0f
        envMidVocalSq = 1e-6f
        envSideSq = 1e-6f
    }
}
