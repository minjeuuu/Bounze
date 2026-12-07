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
        FULL_INSTRUMENTAL,
        GUIDE_VOCAL,
        DUET,
        ACAPELLA
    }

    data class MasteringProfile(
        val name: String = "Studio Pop",
        val subBassProtectHz: Float = 168f,
        val warmthEndHz: Float = 295f,
        val vocalCoreHighHz: Float = 5200f,
        val sibilanceHighHz: Float = 9200f,
        val vocalFloor: Float = 0.004f,
        val symmetryExponent: Float = 1.45f,
        val sideWidthBoost: Float = 1.24f,
        val bassPunchGain: Float = 1.07f,
        val airSparkleGain: Float = 1.18f,
        val transientProtect: Float = 0.54f,
        val hallWarmthMix: Float = 0.038f,
        val maxMakeupGain: Float = 1.88f
    )

    companion object {
        private const val FFT_SIZE = 2048
        private const val HALF_FFT = FFT_SIZE / 2
        private const val SPEC_BINS = HALF_FFT + 1
        private const val HOP_SIZE = FFT_SIZE / 4
        private const val COLA_NORM = 0.5f
        private const val EPS = 1e-10f
        private const val HALL_DELAY_L = 593
        private const val HALL_DELAY_R = 821

        fun resolveProfile(presetName: String): MasteringProfile {
            val k = presetName.trim().lowercase()
            return when {
                "ballad" in k -> MasteringProfile(
                    name = "Ballad",
                    subBassProtectHz = 152f,
                    warmthEndHz = 275f,
                    vocalCoreHighHz = 5000f,
                    vocalFloor = 0.003f,
                    symmetryExponent = 1.35f,
                    sideWidthBoost = 1.24f,
                    bassPunchGain = 1.06f,
                    airSparkleGain = 1.16f,
                    transientProtect = 0.44f,
                    hallWarmthMix = 0.055f,
                    maxMakeupGain = 1.84f
                )
                "acoustic" in k || "jazz" in k -> MasteringProfile(
                    name = "Acoustic / Jazz",
                    subBassProtectHz = 148f,
                    warmthEndHz = 270f,
                    vocalCoreHighHz = 4800f,
                    vocalFloor = 0.005f,
                    symmetryExponent = 1.48f,
                    sideWidthBoost = 1.20f,
                    bassPunchGain = 1.05f,
                    airSparkleGain = 1.14f,
                    transientProtect = 0.56f,
                    hallWarmthMix = 0.048f,
                    maxMakeupGain = 1.78f
                )
                "rock" in k || "metal" in k -> MasteringProfile(
                    name = "Rock & Metal",
                    subBassProtectHz = 178f,
                    warmthEndHz = 325f,
                    vocalCoreHighHz = 5300f,
                    vocalFloor = 0.004f,
                    symmetryExponent = 1.42f,
                    sideWidthBoost = 1.26f,
                    bassPunchGain = 1.10f,
                    airSparkleGain = 1.19f,
                    transientProtect = 0.66f,
                    hallWarmthMix = 0.028f,
                    maxMakeupGain = 1.85f
                )
                "k-pop" in k || "kpop" in k || "j-pop" in k || "jpop" in k -> MasteringProfile(
                    name = "K-Pop / J-Pop",
                    subBassProtectHz = 180f,
                    warmthEndHz = 315f,
                    vocalCoreHighHz = 5400f,
                    vocalFloor = 0.003f,
                    symmetryExponent = 1.38f,
                    sideWidthBoost = 1.25f,
                    bassPunchGain = 1.09f,
                    airSparkleGain = 1.20f,
                    transientProtect = 0.58f,
                    hallWarmthMix = 0.032f,
                    maxMakeupGain = 1.90f
                )
                "hip" in k || "rap" in k || "rnb" in k || "r&b" in k -> MasteringProfile(
                    name = "Hip-Hop & R&B",
                    subBassProtectHz = 190f,
                    warmthEndHz = 320f,
                    vocalCoreHighHz = 5100f,
                    vocalFloor = 0.003f,
                    symmetryExponent = 1.40f,
                    sideWidthBoost = 1.22f,
                    bassPunchGain = 1.12f,
                    airSparkleGain = 1.18f,
                    transientProtect = 0.62f,
                    hallWarmthMix = 0.025f,
                    maxMakeupGain = 1.88f
                )
                "edm" in k || "dance" in k || "club" in k -> MasteringProfile(
                    name = "EDM / Club",
                    subBassProtectHz = 192f,
                    warmthEndHz = 330f,
                    vocalCoreHighHz = 5500f,
                    vocalFloor = 0.003f,
                    symmetryExponent = 1.38f,
                    sideWidthBoost = 1.28f,
                    bassPunchGain = 1.12f,
                    airSparkleGain = 1.22f,
                    transientProtect = 0.60f,
                    hallWarmthMix = 0.025f,
                    maxMakeupGain = 1.90f
                )
                else -> MasteringProfile()
            }
        }
    }

    private var sampleRate: Float = sampleRateHz.coerceIn(22050, 192000).toFloat()

    @Volatile var mode: VocalMode = VocalMode.FULL_INSTRUMENTAL
    @Volatile var strength: Float = 1.0f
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

    private val hallBufL = FloatArray(HALL_DELAY_L)
    private val hallBufR = FloatArray(HALL_DELAY_R)
    private var hallPosL = 0
    private var hallPosR = 0

    private val reL = FloatArray(FFT_SIZE)
    private val imL = FloatArray(FFT_SIZE)
    private val reR = FloatArray(FFT_SIZE)
    private val imR = FloatArray(FFT_SIZE)

    private val rawMidGain = FloatArray(SPEC_BINS) { 1.0f }
    private val freqSmoothGain = FloatArray(SPEC_BINS) { 1.0f }
    private val timeSmoothGain = FloatArray(SPEC_BINS) { 1.0f }
    private val prevBinMag = FloatArray(SPEC_BINS)

    private var inWritePos = 0
    private var hopCounter = 0
    private var readyReadPos = 0
    private var readyWritePos = 0
    private var readyCount = 0

    private var envInFast = 0.015f
    private var envInSlow = 0.015f
    private var envOutFast = 0.015f
    private var envOutSlow = 0.015f
    private var smoothMakeup = 1.0f
    private var smoothWet = 0.0f
    private var dcPrevInL = 0f; private var dcPrevOutL = 0f
    private var dcPrevInR = 0f; private var dcPrevOutR = 0f

    init {
        initTables()
        reset()
    }

    private fun initTables() {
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
    }

    fun configure(sampleRateHz: Int, presetName: String = profile.name) {
        sampleRate = sampleRateHz.coerceIn(22050, 192000).toFloat()
        profile = resolveProfile(presetName)
    }

    fun reset() {
        inRingL.fill(0f); inRingR.fill(0f)
        outAccumL.fill(0f); outAccumR.fill(0f)
        outReadyL.fill(0f); outReadyR.fill(0f)
        hallBufL.fill(0f); hallBufR.fill(0f)
        rawMidGain.fill(1.0f); freqSmoothGain.fill(1.0f); timeSmoothGain.fill(1.0f)
        prevBinMag.fill(0f)
        inWritePos = 0; hopCounter = 0
        readyReadPos = 0; readyWritePos = 0; readyCount = 0
        hallPosL = 0; hallPosR = 0
        envInFast = 0.015f; envInSlow = 0.015f
        envOutFast = 0.015f; envOutSlow = 0.015f
        smoothMakeup = 1.0f; smoothWet = 0f
        dcPrevInL = 0f; dcPrevOutL = 0f
        dcPrevInR = 0f; dcPrevOutR = 0f
    }

    fun processStereoShortInPlace(pcm: ShortArray, sampleCount: Int) {
        val targetWet = strength.coerceIn(0f, 1f)
        if (targetWet <= 0.001f && smoothWet <= 0.001f) return
        if (sampleCount < 2) return

        val fastAlpha = (1.0 - exp(-1.0 / (sampleRate * 0.040))).toFloat().coerceIn(0.0002f, 0.04f)
        val slowAlpha = (1.0 - exp(-1.0 / (sampleRate * 0.250))).toFloat().coerceIn(0.00005f, 0.01f)
        val hallMix = if (mode == VocalMode.ACAPELLA) 0f else profile.hallWarmthMix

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

            val tapL = hallBufL[hallPosL]
            val tapR = hallBufR[hallPosR]
            hallBufL[hallPosL] = dcL * 0.62f + tapR * 0.18f
            hallBufR[hallPosR] = dcR * 0.62f + tapL * 0.18f
            hallPosL = (hallPosL + 1) % HALL_DELAY_L
            hallPosR = (hallPosR + 1) % HALL_DELAY_R

            val warmL = dcL + tapR * hallMix
            val warmR = dcR + tapL * hallMix

            val inP = 0.5f * (xL * xL + xR * xR)
            val outP = 0.5f * (warmL * warmL + warmR * warmR)
            envInFast += fastAlpha * (inP - envInFast)
            envInSlow += slowAlpha * (inP - envInSlow)
            envOutFast += fastAlpha * (outP - envOutFast)
            envOutSlow += slowAlpha * (outP - envOutSlow)

            val refIn = 0.35f * envInFast + 0.65f * envInSlow
            val refOut = 0.35f * envOutFast + 0.65f * envOutSlow
            val maxGain = if (mode == VocalMode.ACAPELLA) 1.55f else profile.maxMakeupGain
            val desiredGain = sqrt((refIn + 1.2e-5f) / (refOut + 1.2e-5f)).coerceIn(1.0f, maxGain)
            smoothMakeup += 0.0011f * (desiredGain - smoothMakeup)

            smoothWet += 0.003f * (targetWet - smoothWet)
            val dry = 1f - smoothWet

            val outL = softPeakLimit(dry * xL + smoothWet * (warmL * smoothMakeup))
            val outR = softPeakLimit(dry * xR + smoothWet * (warmR * smoothMakeup))

            pcm[i] = (outL * 32767f).toInt().coerceIn(-32768, 32767).toShort()
            pcm[i + 1] = (outR * 32767f).toInt().coerceIn(-32768, 32767).toShort()
            i += 2
        }
    }

    fun processStereoFloatInPlace(pcm: FloatArray, sampleCount: Int) {
        val targetWet = strength.coerceIn(0f, 1f)
        if (targetWet <= 0.001f && smoothWet <= 0.001f) return
        if (sampleCount < 2) return

        val fastAlpha = (1.0 - exp(-1.0 / (sampleRate * 0.040))).toFloat().coerceIn(0.0002f, 0.04f)
        val slowAlpha = (1.0 - exp(-1.0 / (sampleRate * 0.250))).toFloat().coerceIn(0.00005f, 0.01f)
        val hallMix = if (mode == VocalMode.ACAPELLA) 0f else profile.hallWarmthMix

        var i = 0
        while (i + 1 < sampleCount) {
            val xL = pcm[i]
            val xR = pcm[i + 1]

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

            val tapL = hallBufL[hallPosL]
            val tapR = hallBufR[hallPosR]
            hallBufL[hallPosL] = dcL * 0.62f + tapR * 0.18f
            hallBufR[hallPosR] = dcR * 0.62f + tapL * 0.18f
            hallPosL = (hallPosL + 1) % HALL_DELAY_L
            hallPosR = (hallPosR + 1) % HALL_DELAY_R

            val warmL = dcL + tapR * hallMix
            val warmR = dcR + tapL * hallMix

            val inP = 0.5f * (xL * xL + xR * xR)
            val outP = 0.5f * (warmL * warmL + warmR * warmR)
            envInFast += fastAlpha * (inP - envInFast)
            envInSlow += slowAlpha * (inP - envInSlow)
            envOutFast += fastAlpha * (outP - envOutFast)
            envOutSlow += slowAlpha * (outP - envOutSlow)

            val refIn = 0.35f * envInFast + 0.65f * envInSlow
            val refOut = 0.35f * envOutFast + 0.65f * envOutSlow
            val maxGain = if (mode == VocalMode.ACAPELLA) 1.55f else profile.maxMakeupGain
            val desiredGain = sqrt((refIn + 1.2e-5f) / (refOut + 1.2e-5f)).coerceIn(1.0f, maxGain)
            smoothMakeup += 0.0011f * (desiredGain - smoothMakeup)

            smoothWet += 0.003f * (targetWet - smoothWet)
            val dry = 1f - smoothWet

            pcm[i] = softPeakLimit(dry * xL + smoothWet * (warmL * smoothMakeup))
            pcm[i + 1] = softPeakLimit(dry * xR + smoothWet * (warmR * smoothMakeup))
            i += 2
        }
    }

    private fun softPeakLimit(x: Float): Float {
        val ax = abs(x)
        if (ax <= 0.87f) return x
        val sign = if (x >= 0f) 1f else -1f
        return sign * (0.87f + 0.125f * tanh((ax - 0.87f) / 0.125f))
    }

    private fun processStftFrame() {
        val start = inWritePos
        for (n in 0 until FFT_SIZE) {
            val idx = (start + n) and (FFT_SIZE - 1)
            val w = window[n]
            reL[n] = inRingL[idx] * w
            imL[n] = 0f
            reR[n] = inRingR[idx] * w
            imR[n] = 0f
        }

        fft(reL, imL, inverse = false)
        fft(reR, imR, inverse = false)

        val p = profile
        val activeMode = mode
        val hzPerBin = sampleRate / FFT_SIZE.toFloat()

        var fluxSum = 0f
        var energySum = 0f
        val fluxLo = (260f / hzPerBin).toInt().coerceIn(2, HALF_FFT - 2)
        val fluxHi = (6000f / hzPerBin).toInt().coerceIn(fluxLo + 1, HALF_FFT)
        for (k in fluxLo..fluxHi) {
            val mag = sqrt(reL[k] * reL[k] + imL[k] * imL[k] + reR[k] * reR[k] + imR[k] * imR[k])
            val d = mag - prevBinMag[k]
            if (d > 0f) fluxSum += d
            energySum += mag
            prevBinMag[k] = prevBinMag[k] * 0.62f + mag * 0.38f
        }
        val transientPulse = ((fluxSum / (energySum + 1e-4f)) * 2.25f).coerceIn(0f, 1f)
        val drumGuard = transientPulse * p.transientProtect

        val floor = when (activeMode) {
            VocalMode.FULL_INSTRUMENTAL -> p.vocalFloor
            VocalMode.GUIDE_VOCAL -> 0.22f
            VocalMode.DUET -> 0.48f
            VocalMode.ACAPELLA -> 0.015f
        }

        for (k in 0 until SPEC_BINS) {
            val freq = k * hzPerBin
            val lR = reL[k]; val lI = imL[k]
            val rR = reR[k]; val rI = imR[k]

            val powL = lR * lR + lI * lI
            val powR = rR * rR + rI * rI
            val magL = sqrt(powL)
            val magR = sqrt(powR)

            val cross = lR * rR + lI * rI
            val phaseCoherence = (cross / (magL * magR + EPS)).coerceIn(0f, 1f)
            val ampSymmetry = ((2f * magL * magR) / (powL + powR + EPS)).coerceIn(0f, 1f)
            val centerVoiceProb = (phaseCoherence * ampSymmetry).coerceIn(0f, 1f)
            val shapedProb = centerVoiceProb.pow(p.symmetryExponent).coerceIn(0f, 1f)

            rawMidGain[k] = when {
                freq <= p.subBassProtectHz -> {
                    if (activeMode == VocalMode.ACAPELLA) 0.02f else p.bassPunchGain
                }
                freq <= p.warmthEndHz -> {
                    val t = ((freq - p.subBassProtectHz) / (p.warmthEndHz - p.subBassProtectHz)).coerceIn(0f, 1f)
                    val ramp = 0.5f - 0.5f * cos(t * PI).toFloat()
                    if (activeMode == VocalMode.ACAPELLA) {
                        0.02f + ramp * shapedProb * 0.96f
                    } else {
                        val cut = ramp * shapedProb * 0.72f * (1f - drumGuard * 0.60f)
                        (1f - cut).coerceIn(0.24f, 1.06f)
                    }
                }
                freq <= p.vocalCoreHighHz -> {
                    if (activeMode == VocalMode.ACAPELLA) {
                        (floor + shapedProb * (1f - floor)).coerceIn(0.015f, 1.0f)
                    } else {
                        val baseKeep = 1f - shapedProb * (1f - floor)
                        (baseKeep + drumGuard * 0.16f * (1f - baseKeep)).coerceIn(floor, 1.0f)
                    }
                }
                freq <= p.sibilanceHighHz -> {
                    val t = ((freq - p.vocalCoreHighHz) / (p.sibilanceHighHz - p.vocalCoreHighHz)).coerceIn(0f, 1f)
                    if (activeMode == VocalMode.ACAPELLA) {
                        (1f - t) * shapedProb * 0.85f
                    } else {
                        val sibCut = (1f - 0.55f * t) * shapedProb * 0.78f
                        (1f - sibCut).coerceIn(0.18f, 1.0f)
                    }
                }
                else -> {
                    if (activeMode == VocalMode.ACAPELLA) 0.04f else 0.86f
                }
            }
        }

        for (k in 0 until SPEC_BINS) {
            val gM2 = rawMidGain[(k - 2).coerceAtLeast(0)]
            val gM1 = rawMidGain[(k - 1).coerceAtLeast(0)]
            val g0 = rawMidGain[k]
            val gP1 = rawMidGain[(k + 1).coerceAtMost(SPEC_BINS - 1)]
            val gP2 = rawMidGain[(k + 2).coerceAtMost(SPEC_BINS - 1)]
            freqSmoothGain[k] = 0.10f * gM2 + 0.20f * gM1 + 0.40f * g0 + 0.20f * gP1 + 0.10f * gP2
        }

        for (k in 0 until SPEC_BINS) {
            val target = freqSmoothGain[k]
            val prev = timeSmoothGain[k]
            val coeff = if (target < prev) 0.35f else 0.84f
            timeSmoothGain[k] = coeff * prev + (1f - coeff) * target
        }

        for (k in 0 until SPEC_BINS) {
            val freq = k * hzPerBin
            val lR = reL[k]; val lI = imL[k]
            val rR = reR[k]; val rI = imR[k]

            val mR = 0.5f * (lR + rR); val mI = 0.5f * (lI + rI)
            val sR = 0.5f * (lR - rR); val sI = 0.5f * (lI - rI)

            val gMid = timeSmoothGain[k]
            val gSide = when {
                activeMode == VocalMode.ACAPELLA -> 0.05f
                freq <= p.subBassProtectHz -> 1.0f
                freq >= p.vocalCoreHighHz -> p.sideWidthBoost * p.airSparkleGain
                else -> p.sideWidthBoost
            }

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
            if (readyCount < readyCap) {
                readyCount++
            } else {
                readyReadPos = (readyReadPos + 1) % readyCap
            }
        }

        System.arraycopy(outAccumL, HOP_SIZE, outAccumL, 0, FFT_SIZE - HOP_SIZE)
        System.arraycopy(outAccumR, HOP_SIZE, outAccumR, 0, FFT_SIZE - HOP_SIZE)
        for (n in (FFT_SIZE - HOP_SIZE) until FFT_SIZE) {
            outAccumL[n] = 0f
            outAccumR[n] = 0f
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
                    re[idx2] = re[idx1] - vr
                    im[idx2] = im[idx1] - vi
                    re[idx1] += vr
                    im[idx1] += vi
                    tw += step
                }
                i += len
            }
            len = len shl 1
        }
        if (inverse) {
            val invN = 1.0f / FFT_SIZE.toFloat()
            for (i in 0 until FFT_SIZE) {
                re[i] *= invN
                im[i] *= invN
            }
        }
    }
}
