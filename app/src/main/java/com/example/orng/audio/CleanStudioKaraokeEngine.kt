package com.example.orng.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Clean 3-Band Linkwitz-Riley Studio Karaoke Instrumental Engine:
 *  - Band 1 (< 195 Hz): 100% preserved mono kick drum & bass (zero volume drop / thinning)
 *  - Band 2 (195 Hz - 4.6 kHz): Smooth correlation-gated Mid vocal suppression with
 *    zero zipper static, zero comb-filter robotic warbling, and stereo instrument retention
 *  - Band 3 (> 4.6 kHz): Crisp cymbal/hi-hat air preservation + gentle center sibilance dip
 *  - Output: Auto RMS loudness matching + transparent tanh soft-knee limiter.
 */
class CleanStudioKaraokeEngine(sampleRateHz: Float = 44100f) {

    private class Biquad {
        var b0 = 1f; var b1 = 0f; var b2 = 0f; var a1 = 0f; var a2 = 0f
        private var z1 = 0f; private var z2 = 0f

        fun reset() { z1 = 0f; z2 = 0f }

        fun setLowPass(sr: Float, freq: Float) {
            val w0 = (2.0 * PI * freq / sr).toFloat()
            val c = cos(w0); val s = sin(w0); val alpha = s / 1.41421356f
            val a0 = 1f + alpha
            b0 = ((1f - c) * 0.5f) / a0
            b1 = (1f - c) / a0
            b2 = ((1f - c) * 0.5f) / a0
            a1 = (-2f * c) / a0
            a2 = (1f - alpha) / a0
        }

        fun setHighPass(sr: Float, freq: Float) {
            val w0 = (2.0 * PI * freq / sr).toFloat()
            val c = cos(w0); val s = sin(w0); val alpha = s / 1.41421356f
            val a0 = 1f + alpha
            b0 = ((1f + c) * 0.5f) / a0
            b1 = -(1f + c) / a0
            b2 = ((1f + c) * 0.5f) / a0
            a1 = (-2f * c) / a0
            a2 = (1f - alpha) / a0
        }

        fun setHighShelf(sr: Float, freq: Float, gainDb: Float) {
            val a = 10.0.pow(gainDb / 40.0).toFloat()
            val w0 = (2.0 * PI * freq / sr).toFloat()
            val c = cos(w0); val s = sin(w0)
            val beta = sqrt(a) * s * 1.41421356f
            val a0 = (a + 1f) - (a - 1f) * c + beta
            b0 = (a * ((a + 1f) + (a - 1f) * c + beta)) / a0
            b1 = (-2f * a * ((a - 1f) + (a + 1f) * c)) / a0
            b2 = (a * ((a + 1f) + (a - 1f) * c - beta)) / a0
            a1 = (2f * ((a - 1f) - (a + 1f) * c)) / a0
            a2 = ((a + 1f) - (a - 1f) * c - beta) / a0
        }

        fun process(x: Float): Float {
            val y = b0 * x + z1
            z1 = b1 * x - a1 * y + z2
            z2 = b2 * x - a2 * y
            if (abs(z1) < 1e-20f) z1 = 0f
            if (abs(z2) < 1e-20f) z2 = 0f
            return y
        }
    }

    private var sr = sampleRateHz.coerceIn(22050f, 192000f)
    private val lpLowL1 = Biquad(); private val lpLowL2 = Biquad()
    private val lpLowR1 = Biquad(); private val lpLowR2 = Biquad()
    private val hpHighL1 = Biquad(); private val hpHighL2 = Biquad()
    private val hpHighR1 = Biquad(); private val hpHighR2 = Biquad()
    private val airShelfL = Biquad(); private val airShelfR = Biquad()

    private var envMid = 1e-5f
    private var envSide = 1e-5f
    private var envInRms = 0.08f
    private var envOutRms = 0.08f
    private var smoothMakeup = 1.0f
    private var smoothVocalCut = 0.92f

    init { configure(sr) }

    fun configure(sampleRateHz: Float) {
        sr = sampleRateHz.coerceIn(22050f, 192000f)
        lpLowL1.setLowPass(sr, 195f); lpLowL2.setLowPass(sr, 195f)
        lpLowR1.setLowPass(sr, 195f); lpLowR2.setLowPass(sr, 195f)
        hpHighL1.setHighPass(sr, 4600f); hpHighL2.setHighPass(sr, 4600f)
        hpHighR1.setHighPass(sr, 4600f); hpHighR2.setHighPass(sr, 4600f)
        airShelfL.setHighShelf(sr, 7500f, 2.2f)
        airShelfR.setHighShelf(sr, 7500f, 2.2f)
    }

    fun reset() {
        listOf(lpLowL1, lpLowL2, lpLowR1, lpLowR2, hpHighL1, hpHighL2, hpHighR1, hpHighR2, airShelfL, airShelfR)
            .forEach { it.reset() }
        envMid = 1e-5f; envSide = 1e-5f
        envInRms = 0.08f; envOutRms = 0.08f
        smoothMakeup = 1.0f; smoothVocalCut = 0.92f
    }

    /**
     * Processes interleaved 16-bit PCM stereo buffer in-place.
     * @param strength 0f = dry original, 1f = full clean instrumental vocal removal
     */
    fun processInterleavedShort(pcm: ShortArray, sampleCount: Int, strength: Float = 1.0f) {
        val wet = strength.coerceIn(0f, 1f)
        if (wet <= 0.001f) return
        val dry = 1f - wet
        val envAlpha = (1f - kotlin.math.exp((-1.0 / (sr * 0.018)).toDouble()).toFloat()).coerceIn(0.0005f, 0.05f)
        val rmsAlpha = (1f - kotlin.math.exp((-1.0 / (sr * 0.140)).toDouble()).toFloat()).coerceIn(0.0001f, 0.02f)

        var idx = 0
        while (idx + 1 < sampleCount) {
            val inL = pcm[idx] / 32768f
            val inR = pcm[idx + 1] / 32768f

            // Split into 3 clean phase-coherent bands
            val lowL = lpLowL2.process(lpLowL1.process(inL))
            val lowR = lpLowR2.process(lpLowR1.process(inR))
            val highL = hpHighL2.process(hpHighL1.process(inL))
            val highR = hpHighR2.process(hpHighR1.process(inR))
            val midBandL = inL - lowL - highL
            val midBandR = inR - lowR - highR

            // Mid/Side decomposition strictly inside the vocal core band
            val vMid = (midBandL + midBandR) * 0.5f
            val vSide = (midBandL - midBandR) * 0.5f

            // Adaptive smooth vocal dominance detector (eliminates robotic pumping & static)
            envMid += envAlpha * (vMid * vMid - envMid)
            envSide += envAlpha * (vSide * vSide - envSide)
            val centerRatio = (envMid / (envMid + envSide + 1e-6f)).coerceIn(0f, 1f)
            val targetCut = (0.86f + 0.135f * centerRatio).coerceIn(0.86f, 0.995f)
            smoothVocalCut += 0.004f * (targetCut - smoothVocalCut)

            val cleanedMid = vMid * (1f - smoothVocalCut)
            // Keep rich stereo guitars/synths/reverb wide & full
            val instMidL = cleanedMid + vSide * 1.18f
            val instMidR = cleanedMid - vSide * 1.18f

            // Air band (> 4.6 kHz): tame center vocal sibilance while preserving crisp stereo hi-hats
            val hMid = (highL + highR) * 0.5f
            val hSide = (highL - highR) * 0.5f
            val instHighL = airShelfL.process(hMid * 0.28f + hSide * 1.15f)
            val instHighR = airShelfR.process(hMid * 0.28f - hSide * 1.15f)

            // Recombine with 100% preserved low-end kick & bass (+1.06x warmth)
            val rawOutL = lowL * 1.06f + instMidL + instHighL
            val rawOutR = lowR * 1.06f + instMidR + instHighR

            // Automatic RMS loudness compensation so instrumental never sounds quiet
            val inP = (inL * inL + inR * inR) * 0.5f
            val outP = (rawOutL * rawOutL + rawOutR * rawOutR) * 0.5f
            envInRms += rmsAlpha * (inP - envInRms)
            envOutRms += rmsAlpha * (outP - envOutRms)
            val desiredGain = sqrt((envInRms + 1e-5f) / (envOutRms + 1e-5f)).coerceIn(1.0f, 1.85f)
            smoothMakeup += 0.0015f * (desiredGain - smoothMakeup)

            val compL = rawOutL * smoothMakeup
            val compR = rawOutR * smoothMakeup

            // Wet/Dry mix + soft-knee tanh ceiling limiter (zero digital clipping)
            val mixL = tanh((dry * inL + wet * compL) * 1.02f) * 0.98f
            val mixR = tanh((dry * inR + wet * compR) * 1.02f) * 0.98f

            pcm[idx] = (mixL * 32767f).toInt().coerceIn(-32768, 32767).toShort()
            pcm[idx + 1] = (mixR * 32767f).toInt().coerceIn(-32768, 32767).toShort()
            idx += 2
        }
    }
}
