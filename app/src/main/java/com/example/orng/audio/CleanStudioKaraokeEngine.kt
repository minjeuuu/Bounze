package com.example.orng.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

class CleanStudioKaraokeEngine(sampleRateHz: Float = 44100f) {

    private var sampleRate = sampleRateHz.coerceAtLeast(8000f)
    private val fftSize = 2048
    private val hopSize = 512
    private val window = FloatArray(fftSize) { i ->
        (0.5f * (1f - cos(2.0 * PI * i / fftSize))).toFloat()
    }
    private val synthesisScale = 1.0f / (fftSize * 1.5f)

    private val inRingL = FloatArray(fftSize)
    private val inRingR = FloatArray(fftSize)
    private val outAccumL = FloatArray(fftSize)
    private val outAccumR = FloatArray(fftSize)
    private val outQueueL = FloatArray(fftSize * 4)
    private val outQueueR = FloatArray(fftSize * 4)
    private var inPos = 0
    private var qRead = 0
    private var qWrite = 0
    private var qCount = 0

    private val midRe = FloatArray(fftSize)
    private val midIm = FloatArray(fftSize)
    private val sideRe = FloatArray(fftSize)
    private val sideIm = FloatArray(fftSize)
    private val prevMask = FloatArray(fftSize / 2 + 1) { 1f }
    private val prevPhaseCoh = FloatArray(fftSize / 2 + 1) { 0f }

    private val bitRev = IntArray(fftSize)
    private val cosTable = FloatArray(fftSize / 2)
    private val sinTable = FloatArray(fftSize / 2)

    private var dryRms = 0.045f
    private var wetRms = 0.045f
    private var limiterGain = 1.0f
    private var dcPrevInL = 0f
    private var dcPrevOutL = 0f
    private var dcPrevInR = 0f
    private var dcPrevOutR = 0f
    private var lowShelfStateL = 0f
    private var lowShelfStateR = 0f
    private val outPair = FloatArray(2)

    init {
        val bits = (ln(fftSize.toDouble()) / ln(2.0)).toInt()
        for (i in 0 until fftSize) {
            var x = i
            var r = 0
            for (b in 0 until bits) {
                r = (r shl 1) or (x and 1)
                x = x ushr 1
            }
            bitRev[i] = r
        }
        for (i in 0 until fftSize / 2) {
            val angle = -2.0 * PI * i / fftSize
            cosTable[i] = cos(angle).toFloat()
            sinTable[i] = sin(angle).toFloat()
        }
    }

    fun configure(sampleRateHz: Float) {
        if (abs(sampleRate - sampleRateHz) > 1f) {
            sampleRate = sampleRateHz.coerceAtLeast(8000f)
            reset()
        }
    }

    fun reset() {
        inPos = 0
        qRead = 0
        qWrite = 0
        qCount = 0
        inRingL.fill(0f)
        inRingR.fill(0f)
        outAccumL.fill(0f)
        outAccumR.fill(0f)
        outQueueL.fill(0f)
        outQueueR.fill(0f)
        prevMask.fill(1f)
        prevPhaseCoh.fill(0f)
        dryRms = 0.045f
        wetRms = 0.045f
        limiterGain = 1.0f
        dcPrevInL = 0f
        dcPrevOutL = 0f
        dcPrevInR = 0f
        dcPrevOutR = 0f
        lowShelfStateL = 0f
        lowShelfStateR = 0f
    }

    fun processStereoSample(
        left: Float,
        right: Float,
        strength: Float,
        bassKeep: Float = 1.18f,
        vocalIsolateMode: Boolean = false
    ): FloatArray {
        val dcL = left - dcPrevInL + 0.995f * dcPrevOutL
        dcPrevInL = left
        dcPrevOutL = dcL
        val dcR = right - dcPrevInR + 0.995f * dcPrevOutR
        dcPrevInR = right
        dcPrevOutR = dcR

        val dryEnergy = 0.5f * (dcL * dcL + dcR * dcR)
        dryRms = dryRms * 0.9993f + dryEnergy * 0.0007f

        inRingL[inPos] = dcL
        inRingR[inPos] = dcR
        inPos++

        if (inPos >= fftSize) {
            processHop(strength.coerceIn(0f, 1f), bassKeep, vocalIsolateMode)
            System.arraycopy(inRingL, hopSize, inRingL, 0, fftSize - hopSize)
            System.arraycopy(inRingR, hopSize, inRingR, 0, fftSize - hopSize)
            inPos = fftSize - hopSize
        }

        val rawL: Float
        val rawR: Float
        if (qCount > 0) {
            rawL = outQueueL[qRead]
            rawR = outQueueR[qRead]
            qRead = (qRead + 1) % outQueueL.size
            qCount--
        } else {
            val blend = 1f - strength * 0.45f
            rawL = dcL * blend
            rawR = dcR * blend
        }

        val lowAlpha = (1f - exp(-2.0 * PI * 140.0 / sampleRate)).toFloat()
        lowShelfStateL += lowAlpha * (rawL - lowShelfStateL)
        lowShelfStateR += lowAlpha * (rawR - lowShelfStateR)
        val warmL = if (vocalIsolateMode) rawL else rawL + lowShelfStateL * 0.14f * strength
        val warmR = if (vocalIsolateMode) rawR else rawR + lowShelfStateR * 0.14f * strength

        val wetEnergy = 0.5f * (warmL * warmL + warmR * warmR)
        wetRms = wetRms * 0.9993f + wetEnergy * 0.0007f
        val makeup = sqrt((dryRms + 1e-6f) / (wetRms + 1e-6f)).coerceIn(0.96f, 2.05f)

        var outL = warmL * makeup
        var outR = warmR * makeup

        val peak = max(abs(outL), abs(outR))
        val targetLim = if (peak > 0.91f) 0.91f / peak else 1.0f
        limiterGain = if (targetLim < limiterGain) {
            limiterGain * 0.78f + targetLim * 0.22f
        } else {
            limiterGain * 0.9986f + targetLim * 0.0014f
        }

        outL = softLimit(outL * limiterGain)
        outR = softLimit(outR * limiterGain)
        outPair[0] = outL
        outPair[1] = outR
        return outPair
    }

    private fun processHop(strength: Float, bassKeep: Float, vocalIsolateMode: Boolean) {
        for (i in 0 until fftSize) {
            val w = window[i]
            val l = inRingL[i] * w
            val r = inRingR[i] * w
            midRe[i] = 0.5f * (l + r)
            midIm[i] = 0f
            sideRe[i] = 0.5f * (l - r)
            sideIm[i] = 0f
        }

        fft(midRe, midIm, inverse = false)
        fft(sideRe, sideIm, inverse = false)

        val nyquist = fftSize / 2
        val binHz = sampleRate / fftSize.toFloat()

        for (k in 0..nyquist) {
            val freq = k * binHz
            val mMag2 = midRe[k] * midRe[k] + midIm[k] * midIm[k]
            val sMag2 = sideRe[k] * sideRe[k] + sideIm[k] * sideIm[k]
            val total2 = mMag2 + sMag2 + 1e-12f
            val centerRatio = (mMag2 / total2).coerceIn(0f, 1f)

            val coh = prevPhaseCoh[k] * 0.52f + centerRatio * 0.48f
            prevPhaseCoh[k] = coh

            val vocalBand = when {
                freq < 140f -> 0f
                freq < 220f -> smoothStep(140f, 220f, freq)
                freq <= 6100f -> 1f
                freq <= 8200f -> 1f - smoothStep(6100f, 8200f, freq)
                else -> 0f
            }

            val formantBoost = if (freq in 320f..3600f) 1.0f else 0.86f
            val rawMask = if (vocalIsolateMode) {
                val p = smoothStep(0.46f, 0.82f, coh) * vocalBand
                0.04f + p * 0.96f
            } else {
                val p = smoothStep(0.38f, 0.78f, coh) * vocalBand * formantBoost
                val floor = 0.015f + (1f - strength) * 0.18f
                max(floor, 1f - (p * strength * 0.99f))
            }

            val smoothMask = prevMask[k] * 0.46f + rawMask * 0.54f
            prevMask[k] = smoothMask

            val lowGain = if (!vocalIsolateMode && freq < 190f) bassKeep else 1.0f
            val airGain = if (!vocalIsolateMode && freq > 7600f) 1.0f + 0.14f * strength else 1.0f
            val sideLift = if (vocalIsolateMode) 0.06f else 1.0f + (0.30f * vocalBand * strength)
            val midGain = smoothMask * lowGain * airGain

            midRe[k] *= midGain
            midIm[k] *= midGain
            sideRe[k] *= sideLift
            sideIm[k] *= sideLift

            if (k in 1 until nyquist) {
                val mirror = fftSize - k
                midRe[mirror] *= midGain
                midIm[mirror] *= midGain
                sideRe[mirror] *= sideLift
                sideIm[mirror] *= sideLift
            }
        }

        fft(midRe, midIm, inverse = true)
        fft(sideRe, sideIm, inverse = true)

        for (i in 0 until fftSize) {
            val w = window[i] * synthesisScale
            val m = midRe[i] * w
            val s = sideRe[i] * w
            outAccumL[i] += (m + s)
            outAccumR[i] += (m - s)
        }

        for (i in 0 until hopSize) {
            if (qCount < outQueueL.size) {
                outQueueL[qWrite] = outAccumL[i]
                outQueueR[qWrite] = outAccumR[i]
                qWrite = (qWrite + 1) % outQueueL.size
                qCount++
            }
        }

        System.arraycopy(outAccumL, hopSize, outAccumL, 0, fftSize - hopSize)
        System.arraycopy(outAccumR, hopSize, outAccumR, 0, fftSize - hopSize)
        for (i in fftSize - hopSize until fftSize) {
            outAccumL[i] = 0f
            outAccumR[i] = 0f
        }
    }

    private fun fft(re: FloatArray, im: FloatArray, inverse: Boolean) {
        val n = fftSize
        for (i in 0 until n) {
            val j = bitRev[i]
            if (j > i) {
                val tr = re[i]; re[i] = re[j]; re[j] = tr
                val ti = im[i]; im[i] = im[j]; im[j] = ti
            }
        }
        var len = 2
        while (len <= n) {
            val half = len ushr 1
            val step = n / len
            var i = 0
            while (i < n) {
                var idx = 0
                for (j in 0 until half) {
                    val wr = cosTable[idx]
                    val wi = if (inverse) -sinTable[idx] else sinTable[idx]
                    val uR = re[i + j]
                    val uI = im[i + j]
                    val vR = re[i + j + half] * wr - im[i + j + half] * wi
                    val vI = re[i + j + half] * wi + im[i + j + half] * wr
                    re[i + j] = uR + vR
                    im[i + j] = uI + vI
                    re[i + j + half] = uR - vR
                    im[i + j + half] = uI - vI
                    idx += step
                }
                i += len
            }
            len = len shl 1
        }
    }

    private fun smoothStep(e0: Float, e1: Float, x: Float): Float {
        val t = ((x - e0) / (e1 - e0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private fun softLimit(x: Float): Float {
        if (abs(x) <= 0.93f) return x
        val sign = if (x >= 0f) 1f else -1f
        val excess = abs(x) - 0.93f
        return sign * (0.93f + 0.07f * (1f - exp(-excess * 15f)))
    }
}
