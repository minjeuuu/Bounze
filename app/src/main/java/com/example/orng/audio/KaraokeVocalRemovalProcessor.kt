package com.example.orng.audio

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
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
    /** Preserves center-panned kick drum & sub-bass below 180 Hz (0f..1f) */
    val bassPreserve: Float = 0.92f,
    /** Preserves high-frequency cymbals/air above 4.2 kHz (0f..1f) */
    val airPreserve: Float = 0.72f,
    /** Stereo width compensation after mid cancellation (0.8f..1.45f) */
    val stereoWidth: Float = 1.18f,
    /** Extra de-essing / sibilance attenuation in 5-8 kHz center (0f..1f) */
    val sibilanceCut: Float = 0.55f
)

/**
 * Studio-grade 3-band adaptive Mid-Side Karaoke & Vocal Removal AudioProcessor for Media3 ExoPlayer.
 * Supports 16-bit PCM stereo audio with zero allocations in the audio render loop.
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

    // Sample-rate dependent filter coefficients
    private var sampleRate = 44100f
    private var lowB0 = 0f; private var lowB1 = 0f; private var lowB2 = 0f
    private var lowA1 = 0f; private var lowA2 = 0f
    private var highB0 = 0f; private var highB1 = 0f; private var highB2 = 0f
    private var highA1 = 0f; private var highA2 = 0f

    // 2nd-order biquad states for Left & Right (Low-pass @ 180Hz and High-pass @ 4200Hz)
    private var lpL1 = 0f; private var lpL2 = 0f; private var lpLY1 = 0f; private var lpLY2 = 0f
    private var lpR1 = 0f; private var lpR2 = 0f; private var lpRY1 = 0f; private var lpRY2 = 0f
    private var hpL1 = 0f; private var hpL2 = 0f; private var hpLY1 = 0f; private var hpLY2 = 0f
    private var hpR1 = 0f; private var hpR2 = 0f; private var hpRY1 = 0f; private var hpRY2 = 0f

    // Adaptive center-correlation envelope followers
    private var envMidEnergy = 1e-6f
    private var envSideEnergy = 1e-6f
    private var envCross = 0f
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

        // Fast bypass when completely off
        if (targetStrength <= 0.005f && smoothedStrength <= 0.005f) {
            val out = replaceOutputBuffer(remaining)
            out.put(inputBuffer)
            out.flip()
            lastVocalSuppressionGain = 1f
            return
        }

        val out = replaceOutputBuffer(remaining)
        val frameCount = remaining / 4 // 2 channels * 2 bytes (16-bit PCM)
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

            // Click-free strength smoothing
            smoothedStrength += (targetStrength - smoothedStrength) * smoothCoeff
            val s = smoothedStrength

            // 1. 3-Band Split: Low (<180Hz), High (>4.2kHz), Vocal Mid (remainder)
            val lowL = processLowPassL(inL)
            val lowR = processLowPassR(inR)
            val highL = processHighPassL(inL)
            val highR = processHighPassR(inR)
            val midBandL = inL - lowL - highL
            val midBandR = inR - lowR - highR

            // 2. Mid-Side decomposition on the Vocal Mid band
            val midVocal = (midBandL + midBandR) * 0.5f
            val sideVocal = (midBandL - midBandR) * 0.5f

            // 3. Adaptive Center-Correlation Tracking
            envMidEnergy += (midVocal * midVocal - envMidEnergy) * envCoeff
            envSideEnergy += (sideVocal * sideVocal - envSideEnergy) * envCoeff
            envCross += (midBandL * midBandR - envCross) * envCoeff

            val totalEnergy = envMidEnergy + envSideEnergy + 1e-7f
            val centerRatio = (envMidEnergy / totalEnergy).coerceIn(0f, 1f)
            val correlation = (envCross / (sqrt(envMidEnergy * envMidEnergy + 1e-9f) + 1e-6f)).coerceIn(-1f, 1f)
            corrAccum += correlation

            // 4. Mode-Specific Vocal Band Processing
            val processedMidL: Float
            val processedMidR: Float

            when (mode) {
                KaraokeEngineMode.INSTRUMENTAL -> {
                    // Stronger suppression when signal is strongly center-correlated (lead vocal)
                    val adaptiveFactor = (0.65f + 0.35f * centerRatio).coerceIn(0.65f, 1f)
                    val midGain = (1f - s * 0.96f * adaptiveFactor).coerceIn(0.02f, 1f)
                    val sideBoost = 1f + s * (width - 1f) * 1.35f
                    val mOut = midVocal * midGain
                    val sOut = sideVocal * sideBoost
                    processedMidL = mOut + sOut
                    processedMidR = mOut - sOut
                    midGainAccum += midGain
                }

                KaraokeEngineMode.GUIDE_VOCAL -> {
                    // Leaves ~35% guide vocal intact for sing-along practice
                    val midGain = (1f - s * 0.62f).coerceIn(0.32f, 1f)
                    val sideBoost = 1f + s * 0.22f
                    val mOut = midVocal * midGain
                    val sOut = sideVocal * sideBoost
                    processedMidL = mOut + sOut
                    processedMidR = mOut - sOut
                    midGainAccum += midGain
                }

                KaraokeEngineMode.VOCAL_ISOLATE -> {
                    // Acapella mode: isolate center vocals and suppress side instruments
                    val sideGain = (1f - s * 0.92f).coerceIn(0.05f, 1f)
                    val midBoost = 1f + s * 0.32f
                    val mOut = midVocal * midBoost
                    val sOut = sideVocal * sideGain
                    processedMidL = mOut + sOut
                    processedMidR = mOut - sOut
                    midGainAccum += sideGain
                }
            }

            // 5. High-Band Air & Sibilance Control (tames center "S/T" vocal hiss while keeping cymbals)
            val highMid = (highL + highR) * 0.5f
            val highSide = (highL - highR) * 0.5f
            val processedHighL: Float
            val processedHighR: Float
            if (mode == KaraokeEngineMode.VOCAL_ISOLATE) {
                val hSideOut = highSide * (1f - s * 0.85f)
                processedHighL = highMid + hSideOut
                processedHighR = highMid - hSideOut
            } else {
                val hMidGain = 1f - s * sibCut * (1f - airKeep * 0.45f)
                val hMidOut = highMid * hMidGain.coerceIn(0.15f, 1f)
                val hSideOut = highSide * (1f + s * 0.15f)
                processedHighL = hMidOut + hSideOut
                processedHighR = hMidOut - hSideOut
            }

            // 6. Low-Band Sub-Bass Preservation (keeps kick & bass guitar punchy!)
            val lowGain = if (mode == KaraokeEngineMode.VOCAL_ISOLATE) {
                (1f - s * 0.82f).coerceIn(0.15f, 1f)
            } else {
                // Keep full bass in instrumental & guide modes
                (1f - s * (1f - bassKeep) * 0.4f).coerceIn(0.6f, 1.08f)
            }
            val processedLowL = lowL * lowGain
            val processedLowR = lowR * lowGain

            // 7. Recombine 3 bands + subtle makeup gain + soft-clip limiter
            val makeup = if (mode == KaraokeEngineMode.INSTRUMENTAL) 1f + s * 0.16f else 1f + s * 0.08f
            val sumL = (processedLowL + processedMidL + processedHighL) * makeup
            val sumR = (processedLowR + processedMidR + processedHighR) * makeup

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
        return tanh(x.toDouble()).toFloat()
    }

    private fun computeCrossoverCoefficients(sr: Float) {
        // 2nd-order Butterworth Low-Pass at 180 Hz
        val fcLow = 180f.coerceAtMost(sr * 0.25f)
        val wLow = 2.0 * PI * fcLow / sr
        val cosLow = cos(wLow)
        val alphaLow = sin(wLow) / sqrt(2.0)
        val a0Low = 1.0 + alphaLow
        lowB0 = (((1.0 - cosLow) * 0.5) / a0Low).toFloat()
        lowB1 = ((1.0 - cosLow) / a0Low).toFloat()
        lowB2 = lowB0
        lowA1 = ((-2.0 * cosLow) / a0Low).toFloat()
        lowA2 = ((1.0 - alphaLow) / a0Low).toFloat()

        // 2nd-order Butterworth High-Pass at 4200 Hz
        val fcHigh = 4200f.coerceAtMost(sr * 0.42f)
        val wHigh = 2.0 * PI * fcHigh / sr
        val cosHigh = cos(wHigh)
        val alphaHigh = sin(wHigh) / sqrt(2.0)
        val a0High = 1.0 + alphaHigh
        highB0 = (((1.0 + cosHigh) * 0.5) / a0High).toFloat()
        highB1 = (-(1.0 + cosHigh) / a0High).toFloat()
        highB2 = highB0
        highA1 = ((-2.0 * cosHigh) / a0High).toFloat()
        highA2 = ((1.0 - alphaHigh) / a0High).toFloat()
    }

    private fun processLowPassL(x: Float): Float {
        val y = lowB0 * x + lowB1 * lpL1 + lowB2 * lpL2 - lowA1 * lpLY1 - lowA2 * lpLY2
        lpL2 = lpL1; lpL1 = x
        lpLY2 = lpLY1; lpLY1 = y
        return y
    }

    private fun processLowPassR(x: Float): Float {
        val y = lowB0 * x + lowB1 * lpR1 + lowB2 * lpR2 - lowA1 * lpRY1 - lowA2 * lpRY2
        lpR2 = lpR1; lpR1 = x
        lpRY2 = lpRY1; lpRY1 = y
        return y
    }

    private fun processHighPassL(x: Float): Float {
        val y = highB0 * x + highB1 * hpL1 + highB2 * hpL2 - highA1 * hpLY1 - highA2 * hpLY2
        hpL2 = hpL1; hpL1 = x
        hpLY2 = hpLY1; hpLY1 = y
        return y
    }

    private fun processHighPassR(x: Float): Float {
        val y = highB0 * x + highB1 * hpR1 + highB2 * hpR2 - highA1 * hpRY1 - highA2 * hpRY2
        hpR2 = hpR1; hpR1 = x
        hpRY2 = hpRY1; hpRY1 = y
        return y
    }

    private fun resetFilterStates() {
        lpL1 = 0f; lpL2 = 0f; lpLY1 = 0f; lpLY2 = 0f
        lpR1 = 0f; lpR2 = 0f; lpRY1 = 0f; lpRY2 = 0f
        hpL1 = 0f; hpL2 = 0f; hpLY1 = 0f; hpLY2 = 0f
        hpR1 = 0f; hpR2 = 0f; hpRY1 = 0f; hpRY2 = 0f
        envMidEnergy = 1e-6f
        envSideEnergy = 1e-6f
        envCross = 0f
    }
}
