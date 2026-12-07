package com.example.orng.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

class KaraokeStudioMasteringEngine(sampleRateHz: Int = 44100) {

    enum class VocalMode {
        OFF,
        FULL_INSTRUMENTAL,
        GUIDE_VOCAL,
        DUET,
        ACAPELLA
    }

    data class MasteringProfile(
        val name: String = "Studio Pop",
        val subBassHz: Float = 152f,
        val transitionEndHz: Float = 265f,
        val vocalHighHz: Float = 6000f,
        val sibilanceHighHz: Float = 9600f,
        val centerCutoffThresh: Float = 0.24f,
        val sideWidthGain: Float = 1.36f,
        val bassPunchGain: Float = 1.09f,
        val airShelfGain: Float = 1.22f,
        val reverbTighten: Float = 0.16f,
        val maxMakeupGain: Float = 2.15f
    )

    companion object {
        private const val FFT_SIZE = 2048
        private const val HALF_FFT = FFT_SIZE / 2
        private const val SPEC_BINS = HALF_FFT + 1
        private const val HOP_SIZE = FFT_SIZE / 4
        private const val COLA_NORM = 0.5f
        private const val EPS = 1e-10f

        fun resolveProfile(presetName: String): MasteringProfile {
            val k = presetName.trim().lowercase()
            return when {
                "ballad" in k -> MasteringProfile("Ballad", 140f, 245f, 5800f, 9200f, 0.22f, 1.38f, 1.07f, 1.20f, 0.19f, 2.12f)
                "acoustic" in k || "jazz" in k -> MasteringProfile("Acoustic", 138f, 240f, 5500f, 9000f, 0.26f, 1.30f, 1.06f, 1.18f, 0.14f, 2.02f)
                "rock" in k || "metal" in k -> MasteringProfile("Rock", 162f, 280f, 6300f, 9800f, 0.25f, 1.40f, 1.12f, 1.24f, 0.15f, 2.14f)
                "k-pop" in k || "kpop" in k || "j-pop" in k || "jpop" in k -> MasteringProfile("K-Pop", 164f, 275f, 6400f, 9800f, 0.21f, 1.40f, 1.11f, 1.25f, 0.20f, 2.20f)
                "hip" in k || "rap" in k || "rnb" in k || "r&b" in k -> MasteringProfile("Hip-Hop", 176f, 290f, 6000f, 9400f, 0.22f, 1.36f, 1.14f, 1.22f, 0.18f, 2.18f)
                "edm" in k || "dance" in k || "club" in k -> MasteringProfile("EDM", 180f, 295f, 6500f, 9900f, 0.21f, 1.42f, 1.14f, 1.26f, 0.19f, 2.22f)
                else -> MasteringProfile()
            }
        }
    }

    private var sampleRate: Float = sampleRateHz.coerceIn(22050, 192000).toFloat()

    @Volatile var mode: VocalMode = VocalMode.OFF
    @Volatile var strength: Float = 0.0f
    @Volatile var profile: MasteringProfile = MasteringProfile()

    private val window = FloatArray(FFT_SIZE)
    private val bitRev = IntArray(FFT_SIZE)
    private val twiddleCos = FloatArray(HALF_FFT)
    private val twiddleSin = FloatArray(HALF_FFT)

    private val inRingL = FloatArray(FFT_SIZE)
    private val inRingR = FloatArray(FFT_SIZE)
    private val outAccumL = FloatArray(FFT_SIZE * 2)
    private val outAccumR = FloatArray(FFT_SIZE * 2)
    private val outReadyL = FloatArray(FFT_SIZE * 2)
    private val outReadyR = FloatArray(FFT_SIZE * 2)

    private val reL = FloatArray(FFT_SIZE)
    private val imL = FloatArray(FFT_SIZE)
    private val reR = FloatArray(FFT_SIZE)
    private val imR = FloatArray(FFT_SIZE)

    private val rawMidGain = FloatArray(SPEC_BINS) { 1.0f }
    private val freqMidGain = FloatArray(SPEC_BINS) { 1.0f }
    private val smoothMidGain = FloatArray(SPEC_BINS) { 1.0f }
    private val smoothSideGain = FloatArray(SPEC_BINS) { 1.0f }

    private var inWritePos = 0
    private var hopCounter = 0
    private var readyReadPos = 0
    private var readyWritePos = 0
    private var readyCount = 0

    private var envInFast = 0.018f
    private var envInSlow = 0.018f
    private var envOutFast = 0.018f
    private var envOutSlow = 0.018f
    private var smoothMakeup = 1.0f
    private var smoothWet = 0.0f
    private var dcPrevInL = 0f; private var dcPrevOutL = 0f
    private var dcPrevInR = 0f; private var dcPrevOutR = 0f

    init {
        for (n in 0 until FFT_SIZE) {
            val hann = 0.5f * (1.0f - cos((2.0 * PI * n) / FFT_SIZE).toFloat())
            window[n] = sqrt(max(0f, hann))
        }
        val bits = Integer.numberOfTrailingZeros(FFT_SIZE)
        for (i in 0 until FFT_SIZE) {
            var x = i
            var rev = 0
            for (b in 0 until bits) {
                rev = (rev shl 1) or (x and 1)
                x = x ushr 1
            }
            bitRev[i] = rev
        }
        for (k in 0 until HALF_FFT) {
            val angle = -2.0 * PI * k / FFT_SIZE
            twiddleCos[k] = cos(angle).toFloat()
            twiddleSin[k] = sin(angle).toFloat()
        }
        reset()
    }

    fun configure(sampleRateHz: Int, presetName: String = profile.name) {
        sampleRate = sampleRateHz.coerceIn(22050, 192000).toFloat()
        profile = resolveProfile(presetName)
    }

    fun reset() {
        inRingL.fill(0f); inRingR.fill(0f)
        outAccumL.fill(0f); outAccumR.fill(0f)
        outReadyL.fill(0f); outReadyR.fill(0f)
        rawMidGain.fill(1.0f); freqMidGain.fill(1.0f)
        smoothMidGain.fill(1.0f); smoothSideGain.fill(1.0f)
        inWritePos = 0; hopCounter = 0
        readyReadPos = 0; readyWritePos = 0; readyCount = 0
        envInFast = 0.018f; envInSlow = 0.018f
        envOutFast = 0.018f; envOutSlow = 0.018f
        smoothMakeup = 1.0f; smoothWet = 0f
        dcPrevInL = 0f; dcPrevOutL = 0f
        dcPrevInR = 0f; dcPrevOutR = 0f
    }

    fun processStereoShortInPlace(pcm: ShortArray, sampleCount: Int) {
        if (mode == VocalMode.OFF) {
            smoothWet = 0f
            return
        }
        val targetWet = strength.coerceIn(0f, 1f)
        if (targetWet <= 0.001f && smoothWet <= 0.001f) return
        if (sampleCount < 2) return

        val fastAlpha = (1.0 - exp(-1.0 / (sampleRate * 0.038))).toFloat().coerceIn(0.0002f, 0.04f)
        val slowAlpha = (1.0 - exp(-1.0 / (sampleRate * 0.240))).toFloat().coerceIn(0.00005f, 0.01f)

        var i = 0
        while (i + 1 < sampleCount) {
            val xL = pcm[i] / 32768f
            val xR = pcm[i + 1] / 32768f

            inRingL[inWritePos] = xL
            inRingR[inWritePos] = xR
            inWritePos = (inWritePos + 1) and (FFT_SIZE - 1)
            hopCounter++

            if (hopCounter >= HOP_SIZE) {
                hopCounter = 0
                processStftFrame()
            }

            val stftL: Float
            val stftR: Float
            if (readyCount > 0) {
                stftL = outReadyL[readyReadPos]
                stftR = outReadyR[readyReadPos]
                readyReadPos = (readyReadPos + 1) % outReadyL.size
                readyCount--
            } else {
                stftL = xL
                stftR = xR
            }

            val dcL = stftL - dcPrevInL + 0.9968f * dcPrevOutL
            dcPrevInL = stftL; dcPrevOutL = dcL
            val dcR = stftR - dcPrevInR + 0.9968f * dcPrevOutR
            dcPrevInR = stftR; dcPrevOutR = dcR

            val inP = 0.5f * (xL * xL + xR * xR)
            val outP = 0.5f * (dcL * dcL + dcR * dcR)
            envInFast += fastAlpha * (inP - envInFast)
            envInSlow += slowAlpha * (inP - envInSlow)
            envOutFast += fastAlpha * (outP - envOutFast)
            envOutSlow += slowAlpha * (outP - envOutSlow)

            val refIn = 0.35f * envInFast + 0.65f * envInSlow
            val refOut = 0.35f * envOutFast + 0.65f * envOutSlow
            val maxGain = if (mode == VocalMode.ACAPELLA) 1.65f else profile.maxMakeupGain
            val desiredGain = sqrt((refIn + 1.0e-5f) / (refOut + 1.0e-5f)).coerceIn(1.04f, maxGain)
            smoothMakeup += 0.0014f * (desiredGain - smoothMakeup)

            smoothWet += 0.004f * (targetWet - smoothWet)
            val dry = 1f - smoothWet

            val outL = softLimit(dry * xL + smoothWet * (dcL * smoothMakeup))
            val outR = softLimit(dry * xR + smoothWet * (dcR * smoothMakeup))

            pcm[i] = (outL * 32767f).toInt().coerceIn(-32768, 32767).toShort()
            pcm[i + 1] = (outR * 32767f).toInt().coerceIn(-32768, 32767).toShort()
            i += 2
        }
    }

    private fun softLimit(x: Float): Float {
        val ax = abs(x)
        if (ax <= 0.88f) return x
        val sign = if (x >= 0f) 1f else -1f
        return sign * (0.88f + 0.115f * tanh((ax - 0.88f) / 0.115f))
    }

    private fun processStftFrame() {
        val start = inWritePos
        for (n in 0 until FFT_SIZE) {
            val idx = (start + n) and (FFT_SIZE - 1)
            val w = window[n]
            reL[n] = inRingL[idx] * w; imL[n] = 0f
            reR[n] = inRingR[idx] * w; imR[n] = 0f
        }

        fft(reL, imL, inverse = false)
        fft(reR, imR, inverse = false)

        val p = profile
        val activeMode = mode
        val hzPerBin = sampleRate / FFT_SIZE.toFloat()

        for (k in 0 until SPEC_BINS) {
            val freq = k * hzPerBin
            val lR = reL[k]; val lI = imL[k]
            val rR = reR[k]; val rI = imR[k]

            val powL = lR * lR + lI * lI
            val powR = rR * rR + rI * rI
            val magL = sqrt(powL)
            val magR = sqrt(powR)

            val mR = 0.5f * (lR + rR); val mI = 0.5f * (lI + rI)
            val sR = 0.5f * (lR - rR); val sI = 0.5f * (lI - rI)
            val powM = mR * mR + mI * mI
            val powS = sR * sR + sI * sI

            val cross = lR * rR + lI * rI
            val phaseCoherence = (cross / (magL * magR + EPS)).coerceIn(0f, 1f)
            val ampSymmetry = ((2f * magL * magR) / (powL + powR + EPS)).coerceIn(0f, 1f)
            val centerDominance = (powM / (powM + powS + EPS)).coerceIn(0f, 1f)

            val rawSim = (phaseCoherence * ampSymmetry).coerceIn(0f, 1f)
            val vocalMask = ((rawSim - p.centerCutoffThresh) / (1f - p.centerCutoffThresh))
                .coerceIn(0f, 1f)
                .pow(0.82f)
            val combinedVoice = max(vocalMask, (centerDominance * phaseCoherence).pow(1.1f)).coerceIn(0f, 1f)

            rawMidGain[k] = when {
                freq <= p.subBassHz -> if (activeMode == VocalMode.ACAPELLA) 0.01f else p.bassPunchGain
                freq <= p.transitionEndHz -> {
                    val t = ((freq - p.subBassHz) / (p.transitionEndHz - p.subBassHz)).coerceIn(0f, 1f)
                    val ramp = 0.5f - 0.5f * cos(t * PI).toFloat()
                    when (activeMode) {
                        VocalMode.ACAPELLA -> ramp * combinedVoice
                        VocalMode.GUIDE_VOCAL -> 1f - ramp * combinedVoice * 0.72f
                        VocalMode.DUET -> 1f - ramp * combinedVoice * 0.48f
                        VocalMode.FULL_INSTRUMENTAL -> (1f - ramp * combinedVoice * 0.96f).coerceIn(0.02f, 1.08f)
                        VocalMode.OFF -> 1.0f
                    }
                }
                freq <= p.vocalHighHz -> {
                    when (activeMode) {
                        VocalMode.ACAPELLA -> combinedVoice.pow(1.25f)
                        VocalMode.GUIDE_VOCAL -> (1f - combinedVoice * 0.78f).coerceIn(0.18f, 1.0f)
                        VocalMode.DUET -> (1f - combinedVoice * 0.52f).coerceIn(0.45f, 1.0f)
                        VocalMode.FULL_INSTRUMENTAL -> {
                            val keep = (1f - combinedVoice).pow(1.65f)
                            if (combinedVoice > 0.76f) 0.0f else keep.coerceIn(0.0f, 0.85f)
                        }
                        VocalMode.OFF -> 1.0f
                    }
                }
                freq <= p.sibilanceHighHz -> {
                    val t = ((freq - p.vocalHighHz) / (p.sibilanceHighHz - p.vocalHighHz)).coerceIn(0f, 1f)
                    when (activeMode) {
                        VocalMode.ACAPELLA -> (1f - t) * combinedVoice * 0.80f
                        VocalMode.GUIDE_VOCAL -> (1f - (1f - 0.55f * t) * combinedVoice * 0.65f).coerceIn(0.22f, 1.0f)
                        VocalMode.DUET -> (1f - (1f - 0.55f * t) * combinedVoice * 0.42f).coerceIn(0.48f, 1.0f)
                        VocalMode.FULL_INSTRUMENTAL -> (1f - (1f - 0.45f * t) * combinedVoice * 0.94f).coerceIn(0.04f, 1.0f)
                        VocalMode.OFF -> 1.0f
                    }
                }
                else -> if (activeMode == VocalMode.ACAPELLA) 0.02f else 0.84f
            }
        }

        for (k in 0 until SPEC_BINS) {
            val gM2 = rawMidGain[(k - 2).coerceAtLeast(0)]
            val gM1 = rawMidGain[(k - 1).coerceAtLeast(0)]
            val g0 = rawMidGain[k]
            val gP1 = rawMidGain[(k + 1).coerceAtMost(SPEC_BINS - 1)]
            val gP2 = rawMidGain[(k + 2).coerceAtMost(SPEC_BINS - 1)]
            freqMidGain[k] = 0.09f * gM2 + 0.21f * gM1 + 0.40f * g0 + 0.21f * gP1 + 0.09f * gP2
        }

        for (k in 0 until SPEC_BINS) {
            val targetMid = freqMidGain[k]
            val prevMid = smoothMidGain[k]
            val coeff = if (targetMid < prevMid) 0.28f else 0.78f
            smoothMidGain[k] = coeff * prevMid + (1f - coeff) * targetMid

            val freq = k * hzPerBin
            val targetSide = when {
                activeMode == VocalMode.ACAPELLA -> 0.03f
                freq <= p.subBassHz -> 1.0f
                freq >= p.vocalHighHz -> p.sideWidthGain * p.airShelfGain
                else -> {
                    val vocalPeak = (1f - targetMid).coerceIn(0f, 1f)
                    p.sideWidthGain * (1f - vocalPeak * p.reverbTighten * 0.45f)
                }
            }
            smoothSideGain[k] = 0.55f * smoothSideGain[k] + 0.45f * targetSide
        }

        for (k in 0 until SPEC_BINS) {
            val lR = reL[k]; val lI = imL[k]
            val rR = reR[k]; val rI = imR[k]
            val mR = 0.5f * (lR + rR); val mI = 0.5f * (lI + rI)
            val sR = 0.5f * (lR - rR); val sI = 0.5f * (lI - rI)

            val gMid = smoothMidGain[k]
            val gSide = smoothSideGain[k]

            val outLR = mR * gMid + sR * gSide
            val outLI = mI * gMid + sI * gSide
            val outRR = mR * gMid - sR * gSide
            val outRI = mI * gMid - sI * gSide

            reL[k] = outLR; imL[k] = outLI
            reR[k] = outRR; imR[k] = outRI
            if (k in 1 until HALF_FFT) {
                val mk = FFT_SIZE - k
                reL[mk] = outLR; imL[mk] = -outLI
                reR[mk] = outRR; imR[mk] = -outRI
            }
        }

        fft(reL, imL, inverse = true)
        fft(reR, imR, inverse = true)

        for (n in 0 until FFT_SIZE) {
            val w = window[n] * COLA_NORM
            outAccumL[n] += reL[n] * w
            outAccumR[n] += reR[n] * w
        }

        val readyCap = outReadyL.size
        for (n in 0 until HOP_SIZE) {
            outReadyL[readyWritePos] = outAccumL[n]
            outReadyR[readyWritePos] = outAccumR[n]
            readyWritePos = (readyWritePos + 1) % readyCap
            if (readyCount < readyCap) readyCount++ else readyReadPos = (readyReadPos + 1) % readyCap
        }

        System.arraycopy(outAccumL, HOP_SIZE, outAccumL, 0, FFT_SIZE - HOP_SIZE)
        System.arraycopy(outAccumR, HOP_SIZE, outAccumR, 0, FFT_SIZE - HOP_SIZE)
        for (n in (FFT_SIZE - HOP_SIZE) until FFT_SIZE) {
            outAccumL[n] = 0f; outAccumR[n] = 0f
        }
    }

    private fun fft(re: FloatArray, im: FloatArray, inverse: Boolean) {
        for (i in 0 until FFT_SIZE) {
            val j = bitRev[i]
            if (j > i) {
                val tr = re[i]; re[i] = re[j]; re[j] = tr
                val ti = im[i]; im[i] = im[j]; im[j] = ti
            }
        }
        var len = 2
        while (len <= FFT_SIZE) {
            val half = len ushr 1
            val step = FFT_SIZE / len
            var i = 0
            while (i < FFT_SIZE) {
                var tw = 0
                for (j in 0 until half) {
                    val wr = twiddleCos[tw]
                    val wi = if (inverse) -twiddleSin[tw] else twiddleSin[tw]
                    val idx1 = i + j
                    val idx2 = idx1 + half
                    val vr = re[idx2] * wr - im[idx2] * wi
                    val vi = re[idx2] * wi + im[idx2] * wr
                    re[idx2] = re[idx1] - vr; im[idx2] = im[idx1] - vi
                    re[idx1] += vr; im[idx1] += vi
                    tw += step
                }
                i += len
            }
            len = len shl 1
        }
        if (inverse) {
            val invN = 1.0f / FFT_SIZE.toFloat()
            for (i in 0 until FFT_SIZE) {
                re[i] *= invN; im[i] *= invN
            }
        }
    }
}
