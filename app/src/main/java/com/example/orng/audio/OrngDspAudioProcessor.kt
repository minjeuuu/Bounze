package com.example.orng.audio

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.util.Locale
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

data class DspConfig(
    val eqEnabled: Boolean = true,
    val preampDb: Float = 0f,
    val bandsDb: List<Float> = List(10) { 0f },
    val bassBoost: Float = 0f,
    val trebleBoost: Float = 0f,
    val stereoWidth: Float = 1f,
    val autoPan8dSpeed: Float = 0f,
    val balanceLr: Float = 0f,
    val monoDownmix: Boolean = false,
    val karaokeStrength: Float = 0f,
    val reverbPreset: String = "NONE",
    val reverbWet: Float = 0f,
    val echoWet: Float = 0f,
    val echoDelayMs: Int = 240,
    val echoFeedback: Float = 0.34f,
    val loudnessGainDb: Float = 0f,
    val limiterEnabled: Boolean = true,
    val eqSmoothRamp: Boolean = true,
    val bassToneFreqHz: Int = 85,
    val trebleToneFreqHz: Int = 4200,
    val replayGainDb: Float = 0f,
    val dvcHeadroomDb: Float = 0f
)

enum class DspStudioPreset(
    val id: String,
    val label: String,
    val preampDb: Float,
    val bandsDb: List<Float>,
    val bassBoost: Float,
    val stereoWidth: Float,
    val reverbPreset: String,
    val reverbWet: Float
) {
    FLAT_REFERENCE(
        id = "flat",
        label = "Flat Reference",
        preampDb = 0f,
        bandsDb = listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
        bassBoost = 0f,
        stereoWidth = 1.0f,
        reverbPreset = "NONE",
        reverbWet = 0f
    ),
    BASS_HEAD(
        id = "bass_head",
        label = "Sub-Bass Punch",
        preampDb = -1.5f,
        bandsDb = listOf(5.5f, 4.5f, 2.5f, 0.5f, -0.5f, 0f, 0.5f, 1.5f, 2.0f, 1.5f),
        bassBoost = 0.55f,
        stereoWidth = 1.12f,
        reverbPreset = "NONE",
        reverbWet = 0f
    ),
    VOCAL_CLARITY(
        id = "vocal_clarity",
        label = "Vocal Presence",
        preampDb = -0.5f,
        bandsDb = listOf(-2.0f, -1.0f, 0f, 1.0f, 2.5f, 3.5f, 4.0f, 2.5f, 1.0f, 0.5f),
        bassBoost = 0.08f,
        stereoWidth = 1.06f,
        reverbPreset = "STUDIO_BOOTH",
        reverbWet = 0.12f
    ),
    KPOP_SPARKLE(
        id = "kpop_sparkle",
        label = "K-Pop Master",
        preampDb = -1.2f,
        bandsDb = listOf(4.0f, 3.0f, 1.2f, -0.5f, 0.5f, 1.5f, 2.8f, 3.5f, 4.2f, 3.8f),
        bassBoost = 0.35f,
        stereoWidth = 1.24f,
        reverbPreset = "PLATE_STUDIO",
        reverbWet = 0.14f
    ),
    AUDIOPHILE_V(
        id = "audiophile_v",
        label = "Hi-Fi V-Curve",
        preampDb = -1.5f,
        bandsDb = listOf(4.5f, 3.2f, 1.0f, -1.2f, -1.8f, -1.0f, 1.2f, 3.0f, 4.2f, 4.5f),
        bassBoost = 0.25f,
        stereoWidth = 1.18f,
        reverbPreset = "NONE",
        reverbWet = 0f
    ),
    NIGHT_LOUNGE(
        id = "night_lounge",
        label = "Midnight Lounge",
        preampDb = 0f,
        bandsDb = listOf(3.0f, 2.5f, 1.5f, 0.5f, 0f, -0.5f, -1.0f, -1.5f, -2.0f, -2.5f),
        bassBoost = 0.30f,
        stereoWidth = 1.15f,
        reverbPreset = "LARGE_HALL",
        reverbWet = 0.24f
    ),
    CONCERT_ARENA(
        id = "concert_arena",
        label = "Live Arena",
        preampDb = -1.5f,
        bandsDb = listOf(3.5f, 2.5f, 1.0f, 0f, 0.8f, 1.5f, 2.2f, 2.8f, 3.2f, 2.5f),
        bassBoost = 0.32f,
        stereoWidth = 1.32f,
        reverbPreset = "CATHEDRAL",
        reverbWet = 0.32f
    ),
    VINYL_WARMTH(
        id = "vinyl_warmth",
        label = "Analog Vinyl Warmth",
        preampDb = -0.6f,
        bandsDb = listOf(2.4f, 3.0f, 2.2f, 1.0f, 0.2f, -0.4f, -0.8f, -1.2f, -2.0f, -3.2f),
        bassBoost = 0.28f,
        stereoWidth = 1.08f,
        reverbPreset = "TAPE_SPRING",
        reverbWet = 0.14f
    ),
    STUDIO_MASTER(
        id = "studio_master",
        label = "Mastering Reference",
        preampDb = -0.8f,
        bandsDb = listOf(1.6f, 1.0f, 0.4f, -0.3f, 0f, 0.4f, 0.9f, 1.3f, 1.8f, 2.0f),
        bassBoost = 0.12f,
        stereoWidth = 1.10f,
        reverbPreset = "NONE",
        reverbWet = 0f
    ),
    ACOUSTIC_STAGE(
        id = "acoustic_stage",
        label = "Unplugged Acoustic",
        preampDb = -0.5f,
        bandsDb = listOf(1.0f, 1.8f, 1.5f, 0.8f, 1.2f, 1.8f, 2.2f, 2.6f, 2.4f, 1.8f),
        bassBoost = 0.10f,
        stereoWidth = 1.20f,
        reverbPreset = "SMALL_ROOM",
        reverbWet = 0.18f
    ),
    DEEP_CLUB(
        id = "deep_club",
        label = "Club Sound System",
        preampDb = -2.0f,
        bandsDb = listOf(6.2f, 5.0f, 2.8f, -0.8f, -1.2f, 0.5f, 1.8f, 2.6f, 3.4f, 2.8f),
        bassBoost = 0.65f,
        stereoWidth = 1.26f,
        reverbPreset = "CONCERT_STAGE",
        reverbWet = 0.16f
    );

    fun toDspConfig(existing: DspConfig = DspConfig()): DspConfig = existing.copy(
        eqEnabled = true,
        preampDb = preampDb,
        bandsDb = bandsDb,
        bassBoost = bassBoost,
        stereoWidth = stereoWidth,
        reverbPreset = reverbPreset,
        reverbWet = reverbWet
    )

    companion object {
        fun byId(id: String): DspStudioPreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: FLAT_REFERENCE
    }
}

data class DspTelemetrySnapshot(
    val sampleRateHz: Int = 44100,
    val leftPeakVu: Float = 0f,
    val rightPeakVu: Float = 0f,
    val leftRmsDbfs: Float = -60f,
    val rightRmsDbfs: Float = -60f,
    val stereoCorrelation: Float = 1f,
    val limiterReductionDb: Float = 0f,
    val isClipping: Boolean = false,
    val bassEnergy: Float = 0f,
    val midEnergy: Float = 0f,
    val trebleEnergy: Float = 0f,
    val beatPulse: Float = 0f,
    val spectrum16: FloatArray = FloatArray(16),
    val peakHoldL: Float = 0f,
    val peakHoldR: Float = 0f,
    val crestFactorDb: Float = 0f
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DspTelemetrySnapshot) return false
        return sampleRateHz == other.sampleRateHz &&
            leftPeakVu == other.leftPeakVu &&
            rightPeakVu == other.rightPeakVu &&
            stereoCorrelation == other.stereoCorrelation &&
            isClipping == other.isClipping &&
            spectrum16.contentEquals(other.spectrum16)
    }

    override fun hashCode(): Int {
        var result = sampleRateHz
        result = 31 * result + leftPeakVu.hashCode()
        result = 31 * result + rightPeakVu.hashCode()
        result = 31 * result + stereoCorrelation.hashCode()
        result = 31 * result + isClipping.hashCode()
        result = 31 * result + spectrum16.contentHashCode()
        return result
    }
}

/**
 * 64-Bit Double-Precision Biquad with Per-Sample Coefficient Smoothing.
 * Eliminates low-frequency fixed/float32 quantization noise and guarantees
 * completely click-free real-time EQ/shelf parameter sweeps.
 */
private class SmoothBiquad64 {
    private var b0 = 1.0; private var b1 = 0.0; private var b2 = 0.0
    private var a1 = 0.0; private var a2 = 0.0

    private var tb0 = 1.0; private var tb1 = 0.0; private var tb2 = 0.0
    private var ta1 = 0.0; private var ta2 = 0.0

    private var z1 = 0.0
    private var z2 = 0.0
    private var isBypassTarget = true

    fun setBypass(immediate: Boolean = false) {
        tb0 = 1.0; tb1 = 0.0; tb2 = 0.0; ta1 = 0.0; ta2 = 0.0
        isBypassTarget = true
        if (immediate) snapTargets()
    }

    fun setPeaking(sr: Double, freqHz: Double, q: Double, gainDb: Double, immediate: Boolean = false) {
        if (abs(gainDb) < 0.03) {
            setBypass(immediate)
            return
        }
        val safeSr = sr.coerceAtLeast(8000.0)
        val f = freqHz.coerceIn(20.0, safeSr * 0.45)
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * f / safeSr
        val cosW = cos(w0)
        val alpha = sin(w0) / (2.0 * q.coerceAtLeast(0.2))
        val a0 = 1.0 + alpha / a
        tb0 = (1.0 + alpha * a) / a0
        tb1 = (-2.0 * cosW) / a0
        tb2 = (1.0 - alpha * a) / a0
        ta1 = (-2.0 * cosW) / a0
        ta2 = (1.0 - alpha / a) / a0
        isBypassTarget = false
        if (immediate) snapTargets()
    }

    fun setLowShelf(sr: Double, freqHz: Double, gainDb: Double, immediate: Boolean = false) {
        if (abs(gainDb) < 0.03) {
            setBypass(immediate)
            return
        }
        val safeSr = sr.coerceAtLeast(8000.0)
        val f = freqHz.coerceIn(25.0, safeSr * 0.40)
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * f / safeSr
        val cosW = cos(w0)
        val sinW = sin(w0)
        val alpha = sinW * 0.7071067811865476
        val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
        val a0 = (a + 1.0) + (a - 1.0) * cosW + twoSqrtAAlpha
        tb0 = (a * ((a + 1.0) - (a - 1.0) * cosW + twoSqrtAAlpha)) / a0
        tb1 = (2.0 * a * ((a - 1.0) - (a + 1.0) * cosW)) / a0
        tb2 = (a * ((a + 1.0) - (a - 1.0) * cosW - twoSqrtAAlpha)) / a0
        ta1 = (-2.0 * ((a - 1.0) + (a + 1.0) * cosW)) / a0
        ta2 = ((a + 1.0) + (a - 1.0) * cosW - twoSqrtAAlpha) / a0
        isBypassTarget = false
        if (immediate) snapTargets()
    }

    fun setHighShelf(sr: Double, freqHz: Double, gainDb: Double, immediate: Boolean = false) {
        if (abs(gainDb) < 0.03) {
            setBypass(immediate)
            return
        }
        val safeSr = sr.coerceAtLeast(8000.0)
        val f = freqHz.coerceIn(1000.0, safeSr * 0.44)
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * f / safeSr
        val cosW = cos(w0)
        val sinW = sin(w0)
        val alpha = sinW * 0.7071067811865476
        val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
        val a0 = (a + 1.0) - (a - 1.0) * cosW + twoSqrtAAlpha
        tb0 = (a * ((a + 1.0) + (a - 1.0) * cosW + twoSqrtAAlpha)) / a0
        tb1 = (-2.0 * a * ((a - 1.0) + (a + 1.0) * cosW)) / a0
        tb2 = (a * ((a + 1.0) + (a - 1.0) * cosW - twoSqrtAAlpha)) / a0
        ta1 = (2.0 * ((a - 1.0) - (a + 1.0) * cosW)) / a0
        ta2 = ((a + 1.0) - (a - 1.0) * cosW - twoSqrtAAlpha) / a0
        isBypassTarget = false
        if (immediate) snapTargets()
    }

    fun setLowPass(sr: Double, freqHz: Double, q: Double = 0.7071067811865476, immediate: Boolean = false) {
        val safeSr = sr.coerceAtLeast(8000.0)
        val f = freqHz.coerceIn(20.0, safeSr * 0.45)
        val w0 = 2.0 * PI * f / safeSr
        val cosW = cos(w0)
        val alpha = sin(w0) / (2.0 * q.coerceAtLeast(0.2))
        val a0 = 1.0 + alpha
        tb0 = ((1.0 - cosW) * 0.5) / a0
        tb1 = (1.0 - cosW) / a0
        tb2 = ((1.0 - cosW) * 0.5) / a0
        ta1 = (-2.0 * cosW) / a0
        ta2 = (1.0 - alpha) / a0
        isBypassTarget = false
        if (immediate) snapTargets()
    }

    fun setHighPass(sr: Double, freqHz: Double, q: Double = 0.7071067811865476, immediate: Boolean = false) {
        val safeSr = sr.coerceAtLeast(8000.0)
        val f = freqHz.coerceIn(20.0, safeSr * 0.45)
        val w0 = 2.0 * PI * f / safeSr
        val cosW = cos(w0)
        val alpha = sin(w0) / (2.0 * q.coerceAtLeast(0.2))
        val a0 = 1.0 + alpha
        tb0 = ((1.0 + cosW) * 0.5) / a0
        tb1 = (-(1.0 + cosW)) / a0
        tb2 = ((1.0 + cosW) * 0.5) / a0
        ta1 = (-2.0 * cosW) / a0
        ta2 = (1.0 - alpha) / a0
        isBypassTarget = false
        if (immediate) snapTargets()
    }

    private fun snapTargets() {
        b0 = tb0; b1 = tb1; b2 = tb2; a1 = ta1; a2 = ta2
    }

    fun process(x: Double): Double {
        // Fast skip when fully settled in bypass
        if (isBypassTarget && abs(b0 - 1.0) < 1e-6 && abs(b1) < 1e-6 && abs(a1) < 1e-6) {
            return x
        }
        val c = 0.012
        b0 += (tb0 - b0) * c
        b1 += (tb1 - b1) * c
        b2 += (tb2 - b2) * c
        a1 += (ta1 - a1) * c
        a2 += (ta2 - a2) * c

        val y = b0 * x + z1
        z1 = b1 * x - a1 * y + z2
        z2 = b2 * x - a2 * y
        return y
    }

    fun reset() {
        z1 = 0.0
        z2 = 0.0
        snapTargets()
    }
}

private class DspDcBlocker64 {
    private var prevIn = 0.0
    private var prevOut = 0.0
    private var r = 0.9968

    fun configure(sr: Double) {
        r = (1.0 - (2.0 * PI * 12.0 / sr.coerceAtLeast(8000.0))).coerceIn(0.985, 0.9994)
    }

    fun process(x: Double): Double {
        val y = x - prevIn + r * prevOut
        prevIn = x
        prevOut = y
        return y
    }

    fun reset() {
        prevIn = 0.0
        prevOut = 0.0
    }
}

/**
 * Fractional-sample linear-interpolating delay line used for binaural ITD spatialization,
 * multi-tap early reflections, and modulated FDN reverb tanks.
 */
private class FractionalDelayLine(maxSamples: Int) {
    private val buffer = FloatArray(maxSamples.coerceAtLeast(64))
    private var writeIdx = 0

    fun write(sample: Float) {
        buffer[writeIdx] = sample
        writeIdx++
        if (writeIdx >= buffer.size) writeIdx = 0
    }

    fun readTap(delaySamples: Int): Float {
        val clamped = delaySamples.coerceIn(1, buffer.size - 1)
        var readIdx = writeIdx - clamped
        if (readIdx < 0) readIdx += buffer.size
        return buffer[readIdx]
    }

    fun readInterpolated(delaySamples: Float): Float {
        val clamped = delaySamples.coerceIn(1f, (buffer.size - 2).toFloat())
        val intPart = clamped.toInt()
        val frac = clamped - intPart
        var idx0 = writeIdx - intPart
        if (idx0 < 0) idx0 += buffer.size
        var idx1 = idx0 - 1
        if (idx1 < 0) idx1 += buffer.size
        return buffer[idx0] * (1f - frac) + buffer[idx1] * frac
    }

    fun reset() {
        buffer.fill(0f)
        writeIdx = 0
    }
}

/**
 * Lush, metallic-free 4x4 Orthogonal Hadamard Feedback Delay Network (FDN) Stereo Reverb
 * with 6-tap Early Reflections, per-channel high-frequency air-absorption damping, and
 * subtle delay-length LFO modulation so sustained tails sound rich and natural.
 */
private class HadamardFdnReverb {
    private var earlyL = FractionalDelayLine(4096)
    private var earlyR = FractionalDelayLine(4096)

    private var lines = Array(4) { FractionalDelayLine(4096) }
    private var baseDelays = intArrayOf(1307, 1621, 1973, 2411)
    private val dampState = FloatArray(4)
    private val tapOut = FloatArray(4)
    private val fb = FloatArray(4)

    private var modPhase = 0.0
    private var sampleRate = 44100f

    fun configure(sr: Float) {
        sampleRate = sr.coerceAtLeast(8000f)
        val scale = (sampleRate / 44100f).coerceIn(0.5f, 4.5f)
        earlyL = FractionalDelayLine((0.12f * sampleRate).toInt().coerceAtLeast(512))
        earlyR = FractionalDelayLine((0.12f * sampleRate).toInt().coerceAtLeast(512))

        // Mutually prime base delay lengths for dense, resonance-free decay
        val primes = intArrayOf(1307, 1621, 1973, 2411)
        baseDelays = IntArray(4) { i -> (primes[i] * scale).toInt().coerceAtLeast(128) }
        lines = Array(4) { i -> FractionalDelayLine(baseDelays[i] + 128) }
        reset()
    }

    fun processStereo(
        inL: Float,
        inR: Float,
        profile: ReverbRoomProfile,
        outPair: FloatArray
    ) {
        earlyL.write(inL)
        earlyR.write(inR)

        val msToSamp = sampleRate * 0.001f
        val preL = (profile.preDelayMs * msToSamp).toInt().coerceAtLeast(8)
        val preR = ((profile.preDelayMs + 4.2f) * msToSamp).toInt().coerceAtLeast(10)

        // 3-tap asymmetric early reflections per ear for natural room size perception
        val erL = (
            earlyL.readTap((11.3f * msToSamp).toInt()) * 0.50f +
                earlyL.readTap((22.7f * msToSamp).toInt()) * 0.34f +
                earlyR.readTap((34.1f * msToSamp).toInt()) * 0.22f
            ) * profile.earlyGain
        val erR = (
            earlyR.readTap((13.9f * msToSamp).toInt()) * 0.50f +
                earlyR.readTap((26.3f * msToSamp).toInt()) * 0.34f +
                earlyL.readTap((38.9f * msToSamp).toInt()) * 0.22f
            ) * profile.earlyGain

        val tankL = earlyL.readTap(preL)
        val tankR = earlyR.readTap(preR)

        modPhase += 2.0 * PI * profile.modRateHz / sampleRate.toDouble()
        if (modPhase > 2.0 * PI) modPhase -= 2.0 * PI
        val lfoA = sin(modPhase).toFloat() * profile.modDepthSamples
        val lfoB = cos(modPhase).toFloat() * profile.modDepthSamples

        val damp = profile.damp.coerceIn(0.05f, 0.85f)
        val oneMinusDamp = 1f - damp

        // Read modulated delay taps + apply air-absorption 1-pole low-pass damping
        tapOut[0] = lines[0].readInterpolated(baseDelays[0] + lfoA)
        tapOut[1] = lines[1].readInterpolated(baseDelays[1] + lfoB)
        tapOut[2] = lines[2].readInterpolated(baseDelays[2] - lfoA)
        tapOut[3] = lines[3].readInterpolated(baseDelays[3] - lfoB)

        for (i in 0 until 4) {
            dampState[i] = tapOut[i] * oneMinusDamp + dampState[i] * damp
        }

        // Unitary 4x4 Hadamard Mixing Matrix (0.5 * H4): maximizes echo density with zero energy gain
        val d0 = dampState[0]; val d1 = dampState[1]; val d2 = dampState[2]; val d3 = dampState[3]
        val gain = profile.feedback.coerceIn(0.25f, 0.94f) * 0.5f
        fb[0] = (d0 + d1 + d2 + d3) * gain
        fb[1] = (d0 - d1 + d2 - d3) * gain
        fb[2] = (d0 + d1 - d2 - d3) * gain
        fb[3] = (d0 - d1 - d2 + d3) * gain

        // Inject stereo signal asymmetrically into the 4 FDN channels
        lines[0].write(fb[0] + tankL * 0.45f)
        lines[1].write(fb[1] + tankR * 0.45f)
        lines[2].write(fb[2] + (tankL + tankR) * 0.32f)
        lines[3].write(fb[3] + (tankL - tankR) * 0.32f)

        val wetL = ((d0 + d2 - d1 * 0.35f) * profile.tailGain) + erL
        val wetR = ((d1 + d3 - d0 * 0.35f) * profile.tailGain) + erR

        outPair[0] = wetL
        outPair[1] = wetR
    }

    fun reset() {
        earlyL.reset()
        earlyR.reset()
        lines.forEach { it.reset() }
        dampState.fill(0f)
        modPhase = 0.0
    }
}

private data class ReverbRoomProfile(
    val feedback: Float,
    val damp: Float,
    val preDelayMs: Float,
    val earlyGain: Float,
    val tailGain: Float,
    val modRateHz: Double = 0.45,
    val modDepthSamples: Float = 5.5f
)

/**
 * True 4 ms Look-Ahead Brickwall Mastering Limiter with Smooth Program-Dependent Release.
 * Prevents harsh clipping & distortion when boosting bass, preamp, or multiple EQ bands.
 */
private class LookAheadMasteringLimiter {
    private var delayLen = 192
    private var ringL = DoubleArray(256)
    private var ringR = DoubleArray(256)
    private var writeIdx = 0
    private var envelope = 0.0
    private var releaseCoeff = 0.9992

    var lastGainReductionDb: Float = 0f
        private set

    fun configure(sr: Float) {
        delayLen = ((0.004f * sr).toInt()).coerceIn(32, 768)
        ringL = DoubleArray(delayLen)
        ringR = DoubleArray(delayLen)
        writeIdx = 0
        // ~65 ms smooth release
        releaseCoeff = kotlin.math.exp(-1.0 / (0.065 * sr.coerceAtLeast(8000f)))
        envelope = 0.0
        lastGainReductionDb = 0f
    }

    fun processSample(inL: Double, inR: Double, outPair: DoubleArray): Boolean {
        val ceiling = 0.965
        val threshold = 0.88

        // Read 4ms delayed sample to apply gain cleanly before peak arrives
        val delayedL = ringL[writeIdx]
        val delayedR = ringR[writeIdx]
        ringL[writeIdx] = inL
        ringR[writeIdx] = inR
        writeIdx++
        if (writeIdx >= delayLen) writeIdx = 0

        val peak = max(abs(inL), abs(inR))
        envelope = if (peak > envelope) {
            // Fast 1ms look-ahead attack
            envelope + (peak - envelope) * 0.35
        } else {
            envelope * releaseCoeff + peak * (1.0 - releaseCoeff)
        }

        val gain = if (envelope > threshold) {
            val target = ceiling / envelope.coerceAtLeast(1e-6)
            target.coerceIn(0.12, 1.0)
        } else {
            1.0
        }

        if (gain < 0.999) {
            val gr = (-20.0 * log10(gain.coerceAtLeast(1e-4))).toFloat()
            lastGainReductionDb = max(gr, lastGainReductionDb * 0.96f)
        } else {
            lastGainReductionDb *= 0.96f
        }

        val outL = softSafetyClip(delayedL * gain)
        val outR = softSafetyClip(delayedR * gain)
        outPair[0] = outL
        outPair[1] = outR
        return peak > 0.98
    }

    private fun softSafetyClip(x: Double): Double {
        if (x in -0.94..0.94) return x
        val sign = if (x >= 0.0) 1.0 else -1.0
        val excess = abs(x) - 0.94
        return (sign * (0.94 + 0.052 * tanh(excess / 0.052))).coerceIn(-0.995, 0.995)
    }

    fun reset() {
        ringL.fill(0.0)
        ringR.fill(0.0)
        writeIdx = 0
        envelope = 0.0
        lastGainReductionDb = 0f
    }
}

/**
 * High-Precision 64-Bit Internal Floating-Point Master DSP AudioProcessor for Media3 ExoPlayer.
 *
 * Signal Chain:
 * 1. Smooth De-Clicked Preamp & Loudness Gain
 * 2. 10-Band Click-Free 64-Bit Stereo Peaking Equalizer (31 Hz – 16 kHz)
 * 3. Sub-Bass Low-Shelf + Warm Psychoacoustic Sub-Harmonic Generator + Air Clarity Shelf
 * 4. Bass-Safe Mid-Side Stereo Imager (Mono-Maker below 120 Hz) + Constant-Power L/R Balance
 * 5. Dual-Axis Circular 8D Binaural Auto-Pan (ITD Fractional Delay + ILD + Elevation Head-Shadow)
 * 6. 4×4 Orthogonal Hadamard FDN Stereo Reverb + 6-Tap Early Reflections (7 Studio Rooms)
 * 7. 64-Bit DC Blocker + 4 ms Look-Ahead Brickwall Mastering Limiter + TPDF 16-Bit Dither
 * 8. Real-Time 1024-Point Precomputed-Table Radix-2 FFT Spectrum Analyzer & PCM Tap Bus Feed
 */
@UnstableApi
class OrngDspAudioProcessor : BaseAudioProcessor() {

    companion object {
        val EQ_FREQUENCIES_HZ = floatArrayOf(
            31f, 62f, 125f, 250f, 500f,
            1000f, 2000f, 4000f, 8000f, 16000f
        )

        val EQ_BAND_LABELS = listOf(
            "31Hz", "62Hz", "125Hz", "250Hz", "500Hz",
            "1kHz", "2kHz", "4kHz", "8kHz", "16kHz"
        )

        private const val FFT_SIZE = 1024
        private const val FFT_BITS = 10

        /**
         * Optional consumer hook for live internal PCM audio recognition (e.g., BounzeSongDetector).
         */
        @Volatile
        var pcmTapConsumer: ((monoSample: Float, sampleRateHz: Int) -> Unit)? = null
    }

    private val configRef = AtomicReference(DspConfig())
    private val telemetrySnapshotRef = AtomicReference(DspTelemetrySnapshot())
    private var appliedConfig = DspConfig()
    private var sampleRate = 44100f

    // 10-Band Click-Free 64-Bit Stereo Peaking Equalizer
    private val eqLeft = Array(10) { SmoothBiquad64() }
    private val eqRight = Array(10) { SmoothBiquad64() }

    // Sub-Bass Shelf, Sub-Harmonic Exciter & Air Presence Shelf
    private val bassShelfL = SmoothBiquad64()
    private val bassShelfR = SmoothBiquad64()
    private val trebleShelfL = SmoothBiquad64()
    private val trebleShelfR = SmoothBiquad64()
    private val subHarmonicLp = SmoothBiquad64()
    private val subHarmonicHp = SmoothBiquad64()
    private val airShelfL = SmoothBiquad64()
    private val airShelfR = SmoothBiquad64()

    // Bass-Safe Stereo Imager 120 Hz Crossover (keeps sub-bass tight & centered while widening highs)
    private val monoMakerLpL = SmoothBiquad64()
    private val monoMakerLpR = SmoothBiquad64()

    // 8D Binaural Elevation Head-Shadow + Fractional ITD Delay Lines
    private val panShadowL = SmoothBiquad64()
    private val panShadowR = SmoothBiquad64()
    private var itdDelayL = FractionalDelayLine(128)
    private var itdDelayR = FractionalDelayLine(128)

    // 4x4 Hadamard FDN Stereo Reverb + reusable output array
    private val reverbFdn = HadamardFdnReverb()
    private val reverbPair = FloatArray(2)

    // Output DC Blockers + 4 ms Look-Ahead Brickwall Mastering Limiter
    private val dcBlockerL = DspDcBlocker64()
    private val dcBlockerR = DspDcBlocker64()
    private val limiter = LookAheadMasteringLimiter()
    private val limiterPair = DoubleArray(2)

    // Parameter smoothing, LFO & fast xorshift PRNG for TPDF 16-bit dither
    private var smoothedPreampGain = 1.0
    private var smoothedWidth = 1.0
    private var smoothedReverbWet = 0f
    private var panPhase = 0.0
    private var elevationPhase = 0.0
    private var ditherSeed = 0x243F6A88

    // Real-Time 1024-Point Precomputed-Table Radix-2 FFT & Audio Telemetry States
    private val fftBitRev = IntArray(FFT_SIZE).also { tbl ->
        for (i in 0 until FFT_SIZE) {
            var rev = 0
            var x = i
            for (b in 0 until FFT_BITS) {
                rev = (rev shl 1) or (x and 1)
                x = x ushr 1
            }
            tbl[i] = rev
        }
    }
    private val fftCos = FloatArray(FFT_SIZE / 2) { i -> cos(-2.0 * PI * i / FFT_SIZE).toFloat() }
    private val fftSin = FloatArray(FFT_SIZE / 2) { i -> sin(-2.0 * PI * i / FFT_SIZE).toFloat() }
    private val hannWindow = FloatArray(FFT_SIZE) { i ->
        (0.5 * (1.0 - cos(2.0 * PI * i / (FFT_SIZE - 1)))).toFloat()
    }
    private val fftRing = FloatArray(FFT_SIZE)
    private val fftReal = FloatArray(FFT_SIZE)
    private val fftImag = FloatArray(FFT_SIZE)
    private val smoothBands = FloatArray(16)
    private val smoothBins32 = FloatArray(32)

    private var fftWriteIdx = 0
    private var samplesSinceTelemetry = 0
    private var vuEnvL = 0f
    private var vuEnvR = 0f
    private var peakHoldEnvL = 0f
    private var peakHoldEnvR = 0f
    private var rmsSqEnvL = 1e-6f
    private var rmsSqEnvR = 1e-6f
    private var corrLR = 0f
    private var bassEnvAvg = 0.08f
    private var beatDecay = 0f

    // Real-Time Center-Panned Human Vocal Isolation (340-3200Hz Mid minus Side stereo instrument suppression)
    private var vocB0 = 0f; private var vocB2 = 0f; private var vocA1 = 0f; private var vocA2 = 0f
    private var vocMidX1 = 0f; private var vocMidX2 = 0f; private var vocMidY1 = 0f; private var vocMidY2 = 0f
    private var vocSideX1 = 0f; private var vocSideX2 = 0f; private var vocSideY1 = 0f; private var vocSideY2 = 0f
    private var inputChannelCount = 2
    private var vocMidSqAcc = 0.0
    private var vocSideSqAcc = 0.0
    private var vocSampleAcc = 0

    private fun configureCenterVocalFilter(sr: Double) {
        val safeSr = sr.coerceIn(8000.0, 192000.0)
        val f0 = 1150.0.coerceAtMost(safeSr * 0.35)
        val w0 = 2.0 * PI * f0 / safeSr
        val alpha = sin(w0) / (2.0 * 0.72)
        val a0 = 1.0 + alpha
        vocB0 = (alpha / a0).toFloat()
        vocB2 = (-alpha / a0).toFloat()
        vocA1 = ((-2.0 * cos(w0)) / a0).toFloat()
        vocA2 = ((1.0 - alpha) / a0).toFloat()
        vocMidX1 = 0f; vocMidX2 = 0f; vocMidY1 = 0f; vocMidY2 = 0f
        vocSideX1 = 0f; vocSideX2 = 0f; vocSideY1 = 0f; vocSideY2 = 0f
        vocMidSqAcc = 0.0; vocSideSqAcc = 0.0; vocSampleAcc = 0
    }

    @Volatile
    var publishTelemetryEnabled: Boolean = true

    private var echoBufL = FloatArray(48_000)
    private var echoBufR = FloatArray(48_000)
    private var echoIdx = 0
    private var echoLpL = 0f
    private var echoLpR = 0f
    private var smoothedEchoWet = 0f

    fun updateConfig(config: DspConfig) {
        configRef.set(config)
    }

    fun applyStudioPreset(preset: DspStudioPreset) {
        val next = preset.toDspConfig(configRef.get())
        configRef.set(next)
    }

    fun getConfig(): DspConfig = configRef.get()

    fun getTelemetrySnapshot(): DspTelemetrySnapshot = telemetrySnapshotRef.get()

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT || inputAudioFormat.channelCount !in 1..2) {
            return AudioFormat.NOT_SET
        }
        inputChannelCount = inputAudioFormat.channelCount
        sampleRate = inputAudioFormat.sampleRate.toFloat().coerceAtLeast(8000f)
        val srD = sampleRate.toDouble()
        dcBlockerL.configure(srD)
        dcBlockerR.configure(srD)
        subHarmonicLp.setLowPass(srD, 92.0, 0.75, immediate = true)
        subHarmonicHp.setHighPass(srD, 34.0, 0.707, immediate = true)
        monoMakerLpL.setLowPass(srD, 120.0, 0.7071, immediate = true)
        monoMakerLpR.setLowPass(srD, 120.0, 0.7071, immediate = true)

        val maxItdSamples = ((0.0012f * sampleRate).toInt()).coerceIn(32, 256)
        itdDelayL = FractionalDelayLine(maxItdSamples)
        itdDelayR = FractionalDelayLine(maxItdSamples)

        reverbFdn.configure(sampleRate)
        limiter.configure(sampleRate)
        val echoCap = (sampleRate * 1.1f).toInt().coerceIn(8_000, 96_000)
        if (echoBufL.size != echoCap) {
            echoBufL = FloatArray(echoCap)
            echoBufR = FloatArray(echoCap)
        }
        echoBufL.fill(0f)
        echoBufR.fill(0f)
        echoIdx = 0
        echoLpL = 0f
        echoLpR = 0f
        configureCenterVocalFilter(srD)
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
        val chCount = inputChannelCount.coerceIn(1, 2)
        val frameBytes = chCount * 2
        val frameCount = remaining / frameBytes
        val srD = sampleRate.toDouble()
        val telemetryThreshold = (sampleRate / 60f).toInt().coerceAtLeast(256)

        val totalPreampDb = (cfg.preampDb + cfg.loudnessGainDb + cfg.replayGainDb + cfg.dvcHeadroomDb).coerceIn(-18.0f, 15.0f)
        val targetPreampGain = 10.0.pow(totalPreampDb / 20.0)
        val targetWidth = cfg.stereoWidth.coerceIn(0f, 2f).toDouble()
        val balance = cfg.balanceLr.coerceIn(-1f, 1f).toDouble()
        val balAngle = (balance + 1.0) * 0.25 * PI
        val balL = (cos(balAngle) * 1.41421356237).coerceIn(0.0, 1.42)
        val balR = (sin(balAngle) * 1.41421356237).coerceIn(0.0, 1.42)

        val panSpeedHz = (cfg.autoPan8dSpeed.coerceIn(0f, 1f) * 0.38).toDouble()
        val panStep = 2.0 * PI * panSpeedHz / srD
        val elevStep = 2.0 * PI * (panSpeedHz * 0.5) / srD
        val maxItdSamples = (0.00052f * sampleRate).coerceAtLeast(2f)

        val targetReverbWet = if (cfg.reverbPreset.equals("NONE", ignoreCase = true) || cfg.reverbPreset.equals("OFF", ignoreCase = true)) {
            0f
        } else {
            cfg.reverbWet.coerceIn(0f, 0.85f)
        }
        val roomProfile = resolveRoomProfile(cfg.reverbPreset)

        val eqOn = cfg.eqEnabled
        val bassAmount = cfg.bassBoost.coerceIn(0f, 1f).toDouble()
        val bassOn = bassAmount > 0.01
        val trebleAmount = cfg.trebleBoost.coerceIn(0f, 1f).toDouble()
        val trebleOn = trebleAmount > 0.01
        val monoOn = cfg.monoDownmix
        val tapConsumer = pcmTapConsumer
        val srInt = sampleRate.toInt()

        var peakL = 0f
        var peakR = 0f
        var clipped = false

        for (i in 0 until frameCount) {
            smoothedPreampGain += (targetPreampGain - smoothedPreampGain) * 0.004
            smoothedWidth += (targetWidth - smoothedWidth) * 0.004
            smoothedReverbWet += (targetReverbWet - smoothedReverbWet) * 0.003f

            val rawL = inputBuffer.short / 32768.0
            val rawR = if (chCount == 2) inputBuffer.short / 32768.0 else rawL

            // Tap PRE-DSP raw audio for Vocal Sync & Song Detector so EQ, Bass Boost, 8D Auto-Pan,
            // Reverb, or Mono Downmix never corrupt center-vocal formant isolation
            val preMono = ((rawL + rawR) * 0.5).toFloat()
            val preSide = if (chCount == 2) ((rawL - rawR) * 0.5).toFloat() else 0f
            val ym = vocB0 * preMono + vocB2 * vocMidX2 - vocA1 * vocMidY1 - vocA2 * vocMidY2
            vocMidX2 = vocMidX1; vocMidX1 = preMono; vocMidY2 = vocMidY1; vocMidY1 = ym
            val ys = vocB0 * preSide + vocB2 * vocSideX2 - vocA1 * vocSideY1 - vocA2 * vocSideY2
            vocSideX2 = vocSideX1; vocSideX1 = preSide; vocSideY2 = vocSideY1; vocSideY1 = ys
            vocMidSqAcc += ym * ym
            vocSideSqAcc += ys * ys
            vocSampleAcc++
            fftRing[fftWriteIdx] = preMono
            fftWriteIdx = (fftWriteIdx + 1) and (FFT_SIZE - 1)
            tapConsumer?.invoke(preMono, srInt)

            var l = rawL * smoothedPreampGain
            var r = rawR * smoothedPreampGain

            // 1. 10-Band Click-Free 64-Bit Peaking Equalizer
            if (eqOn) {
                for (b in 0 until 10) {
                    l = eqLeft[b].process(l)
                    r = eqRight[b].process(r)
                }
            }

            // 2. Sub-Bass Shelf + Warm Psychoacoustic Sub-Harmonic Reinforcement + Air Shelf
            if (bassOn) {
                l = bassShelfL.process(l)
                r = bassShelfR.process(r)
                val subBand = subHarmonicHp.process(subHarmonicLp.process((l + r) * 0.5))
                val warmHarmonic = tanh(subBand * 2.1) * (bassAmount * 0.13)
                l += warmHarmonic
                r += warmHarmonic
            }
            if (trebleOn) {
                l = trebleShelfL.process(l)
                r = trebleShelfR.process(r)
            }
            if (eqOn) {
                l = airShelfL.process(l)
                r = airShelfR.process(r)
            }

            // 3. Mono Downmix or Bass-Safe Mid-Side Stereo Imager (Mono-Maker below 120 Hz)
            if (monoOn) {
                val m = (l + r) * 0.5
                l = m
                r = m
            } else if (abs(smoothedWidth - 1.0) > 0.008) {
                val lowL = monoMakerLpL.process(l)
                val lowR = monoMakerLpR.process(r)
                val lowMono = (lowL + lowR) * 0.5

                val highL = l - lowL
                val highR = r - lowR
                val hiMid = (highL + highR) * 0.5
                val hiSide = (highL - highR) * 0.5 * smoothedWidth

                // Sub-bass stays locked in phase while upper frequencies expand cleanly
                l = lowMono + hiMid + hiSide
                r = lowMono + hiMid - hiSide
            }

            // 4. Dual-Axis 8D Binaural Spatializer (ITD + ILD + Head-Shadow)
            if (panSpeedHz > 0.001) {
                panPhase += panStep
                if (panPhase > 2.0 * PI) panPhase -= 2.0 * PI
                elevationPhase += elevStep
                if (elevationPhase > 2.0 * PI) elevationPhase -= 2.0 * PI

                val pan = sin(panPhase)
                val frontBack = cos(panPhase)
                val ildL = sqrt(((1.0 - pan) * 0.5).coerceIn(0.08, 1.0)) * 1.12
                val ildR = sqrt(((1.0 + pan) * 0.5).coerceIn(0.08, 1.0)) * 1.12

                itdDelayL.write((l * ildL).toFloat())
                itdDelayR.write((r * ildR).toFloat())

                val delayL = (1.5f + ((pan + 1.0) * 0.5).toFloat() * maxItdSamples)
                val delayR = (1.5f + ((1.0 - pan) * 0.5).toFloat() * maxItdSamples)

                val shadowCutoff = (7200.0 + frontBack * 4200.0 + sin(elevationPhase) * 1600.0)
                    .coerceIn(2800.0, 14800.0)
                if ((i and 15) == 0) {
                    panShadowL.setLowPass(srD, shadowCutoff, 0.707)
                    panShadowR.setLowPass(srD, shadowCutoff, 0.707)
                }

                l = panShadowL.process(itdDelayL.readInterpolated(delayL).toDouble())
                r = panShadowR.process(itdDelayR.readInterpolated(delayR).toDouble())
            }

            // 4b. Stereo Echo / Slapback Delay (damped ping-pong tail for karaoke & vocal ambience)
            smoothedEchoWet += (cfg.echoWet.coerceIn(0f, 0.75f) - smoothedEchoWet) * 0.002f
            if (smoothedEchoWet > 0.003f) {
                val eLen = echoBufL.size
                val delaySamplesL = ((cfg.echoDelayMs.coerceIn(80, 650) / 1000f) * sampleRate).toInt().coerceIn(64, eLen - 4)
                val delaySamplesR = ((delaySamplesL * 1.08f).toInt()).coerceIn(64, eLen - 4)
                val readL = (echoIdx - delaySamplesL + eLen) % eLen
                val readR = (echoIdx - delaySamplesR + eLen) % eLen
                val tapL = echoBufL[readL]
                val tapR = echoBufR[readR]
                echoLpL += (tapL - echoLpL) * 0.32f
                echoLpR += (tapR - echoLpR) * 0.32f
                val fb = cfg.echoFeedback.coerceIn(0.05f, 0.68f)
                echoBufL[echoIdx] = (l.toFloat() + echoLpR * fb).coerceIn(-1.5f, 1.5f)
                echoBufR[echoIdx] = (r.toFloat() + echoLpL * fb).coerceIn(-1.5f, 1.5f)
                echoIdx = (echoIdx + 1) % eLen
                val ew = smoothedEchoWet.toDouble()
                l += echoLpL.toDouble() * ew
                r += echoLpR.toDouble() * ew
            } else if (echoIdx != 0) {
                echoBufL[echoIdx] = 0f
                echoBufR[echoIdx] = 0f
                echoIdx = (echoIdx + 1) % echoBufL.size
            }

            // 5. 4x4 Hadamard FDN Stereo Reverb + Early Reflections
            if (smoothedReverbWet > 0.003f) {
                reverbFdn.processStereo(l.toFloat(), r.toFloat(), roomProfile, reverbPair)
                val dry = (1f - smoothedReverbWet * 0.40f).toDouble()
                val wet = smoothedReverbWet.toDouble()
                l = l * dry + reverbPair[0].toDouble() * wet
                r = r * dry + reverbPair[1].toDouble() * wet
            }

            // 6. Constant-Power L/R Balance + 64-Bit DC Blocker + 4 ms Look-Ahead Mastering Limiter
            l = dcBlockerL.process(l * balL)
            r = dcBlockerR.process(r * balR)

            val finalL: Float
            val finalR: Float
            if (cfg.limiterEnabled) {
                if (limiter.processSample(l, r, limiterPair)) {
                    clipped = true
                }
                finalL = limiterPair[0].toFloat()
                finalR = limiterPair[1].toFloat()
            } else {
                if (abs(l) > 0.999 || abs(r) > 0.999) clipped = true
                finalL = l.coerceIn(-1.0, 1.0).toFloat()
                finalR = r.coerceIn(-1.0, 1.0).toFloat()
            }

            val absL = abs(finalL)
            val absR = abs(finalR)
            if (absL > peakL) peakL = absL
            if (absR > peakR) peakR = absR

            rmsSqEnvL += (finalL * finalL - rmsSqEnvL) * 0.002f
            rmsSqEnvR += (finalR * finalR - rmsSqEnvR) * 0.002f
            corrLR += (finalL * finalR - corrLR) * 0.002f

            // 7. 1-LSB TPDF Triangular Dithering for pristine 16-bit PCM quantization
            val ditherL = nextTpdfDither()
            out.putShort((finalL * 32767f + ditherL).toInt().coerceIn(-32768, 32767).toShort())
            if (chCount == 2) {
                val ditherR = nextTpdfDither()
                out.putShort((finalR * 32767f + ditherR).toInt().coerceIn(-32768, 32767).toShort())
            }

            // Publish ~60 FPS telemetry inside sample loop so large ExoPlayer buffers never skip vocal onsets
            samplesSinceTelemetry++
            if (publishTelemetryEnabled && samplesSinceTelemetry >= telemetryThreshold) {
                samplesSinceTelemetry = 0
                vuEnvL = if (peakL > vuEnvL) vuEnvL * 0.35f + peakL * 0.65f else vuEnvL * 0.72f + peakL * 0.28f
                vuEnvR = if (peakR > vuEnvR) vuEnvR * 0.35f + peakR * 0.65f else vuEnvR * 0.72f + peakR * 0.28f
                peakHoldEnvL = max(peakL, peakHoldEnvL * 0.965f)
                peakHoldEnvR = max(peakR, peakHoldEnvR * 0.965f)
                runCatching {
                    publishTelemetry(
                        leftVu = vuEnvL.coerceIn(0f, 1f),
                        rightVu = vuEnvR.coerceIn(0f, 1f),
                        isClipping = clipped
                    )
                }
                peakL = 0f
                peakR = 0f
                clipped = false
            }
        }

        out.flip()
    }

    /**
     * Fast zero-allocation 1-LSB Triangular PDF dither generator (two uniform xorshift draws).
     */
    private fun nextTpdfDither(): Float {
        var x = ditherSeed
        x = x xor (x shl 13)
        x = x xor (x ushr 17)
        x = x xor (x shl 5)
        val u1 = ((x and 0xFFFF) / 65535f) - 0.5f
        x = x xor (x shl 13)
        x = x xor (x ushr 17)
        x = x xor (x shl 5)
        ditherSeed = x
        val u2 = ((x and 0xFFFF) / 65535f) - 0.5f
        return (u1 + u2) * 0.5f
    }

    private fun publishTelemetry(leftVu: Float, rightVu: Float, isClipping: Boolean) {
        for (i in 0 until FFT_SIZE) {
            val idx = (fftWriteIdx + i) and (FFT_SIZE - 1)
            fftReal[i] = fftRing[idx] * hannWindow[i]
            fftImag[i] = 0f
        }
        runFastRadix2Fft(fftReal, fftImag)

        val bands = FloatArray(16)
        val half = FFT_SIZE / 2
        // Normalize 1024-pt Hann FFT magnitude by 1/(N/4) so bins span [0..1] cleanly
        // instead of saturating to 1.0f and collapsing vocal tonality & onset flux
        val normScale = 1f / (FFT_SIZE * 0.25f)
        for (b in 0 until 16) {
            val startBin = (1 + (b * b * half) / 256).coerceIn(1, (half - 2).coerceAtLeast(1))
            val endBin = (1 + ((b + 1) * (b + 1) * half) / 256).coerceIn(startBin + 1, half)
            var magSum = 0f
            for (k in startBin until endBin) {
                magSum += sqrt(fftReal[k] * fftReal[k] + fftImag[k] * fftImag[k]) * normScale
            }
            val avg = magSum / (endBin - startBin).coerceAtLeast(1)
            val rawLevel = sqrt((avg * (1.25f + b * 0.06f)).coerceIn(0f, 1f)).coerceIn(0f, 1f)
            // Fast attack, smooth visual decay per spectrum band
            smoothBands[b] = if (rawLevel > smoothBands[b]) {
                smoothBands[b] * 0.35f + rawLevel * 0.65f
            } else {
                smoothBands[b] * 0.78f + rawLevel * 0.22f
            }
            bands[b] = smoothBands[b]
        }

        val bass = ((bands[0] + bands[1] + bands[2]) / 3f).coerceIn(0f, 1f)
        val mid = ((bands[4] + bands[5] + bands[6] + bands[7] + bands[8]) / 5f).coerceIn(0f, 1f)
        val treble = ((bands[10] + bands[11] + bands[12] + bands[13] + bands[14]) / 5f).coerceIn(0f, 1f)

        bassEnvAvg = bassEnvAvg * 0.91f + bass * 0.09f
        val onset = ((bass - bassEnvAvg * 1.15f) * 3.4f).coerceIn(0f, 1f)
        beatDecay = max(onset, beatDecay * 0.80f)

        val rmsL = sqrt(rmsSqEnvL.coerceAtLeast(1e-7f))
        val rmsR = sqrt(rmsSqEnvR.coerceAtLeast(1e-7f))
        val dbfsL = (20.0 * log10(rmsL.toDouble())).toFloat().coerceIn(-72f, 0f)
        val dbfsR = (20.0 * log10(rmsR.toDouble())).toFloat().coerceIn(-72f, 0f)
        val avgPeak = max(peakHoldEnvL, peakHoldEnvR).coerceAtLeast(1e-4f)
        val avgRms = ((rmsL + rmsR) * 0.5f).coerceAtLeast(1e-5f)
        val crestDb = (20.0 * log10((avgPeak / avgRms).toDouble())).toFloat().coerceIn(0f, 24f)
        val phaseCorr = (corrLR / (rmsL * rmsR + 1e-6f)).coerceIn(-1f, 1f)

        telemetrySnapshotRef.set(
            DspTelemetrySnapshot(
                sampleRateHz = sampleRate.toInt(),
                leftPeakVu = leftVu,
                rightPeakVu = rightVu,
                leftRmsDbfs = dbfsL,
                rightRmsDbfs = dbfsR,
                stereoCorrelation = phaseCorr,
                limiterReductionDb = limiter.lastGainReductionDb,
                isClipping = isClipping,
                bassEnergy = bass,
                midEnergy = mid,
                trebleEnergy = treble,
                beatPulse = beatDecay,
                spectrum16 = bands,
                peakHoldL = peakHoldEnvL,
                peakHoldR = peakHoldEnvR,
                crestFactorDb = crestDb
            )
        )

        // 32-band vocal-formant-aligned log FFT spectrum (fast onset response for VocalSyncLyricsEngine & visualizers)
        // Bins 0..3: Sub/Bass (30..250 Hz), 4..9: Vocal F1 (250..900 Hz), 10..16: Vocal F2 (900..3200 Hz),
        // 17..23: Sibilance/F3 (3.2..7.5 kHz), 24..31: Brilliance/Air (7.5..18 kHz)
        val hzPerBin = (sampleRate / FFT_SIZE.toFloat()).coerceAtLeast(1f)
        val bandEdgesHz = floatArrayOf(
            30f, 60f, 105f, 170f, 250f,
            330f, 430f, 540f, 660f, 780f, 900f,
            1100f, 1340f, 1620f, 1950f, 2320f, 2740f, 3200f,
            3750f, 4350f, 5000f, 5700f, 6500f, 7500f,
            8600f, 9800f, 11200f, 12600f, 14100f, 15600f, 17000f, 18500f, 20000f
        )
        val fft32List = ArrayList<Float>(32)
        for (b in 0 until 32) {
            val loBin = (bandEdgesHz[b] / hzPerBin).toInt().coerceIn(1, (half - 2).coerceAtLeast(1))
            val hiBin = (bandEdgesHz[b + 1] / hzPerBin).toInt().coerceIn(loBin + 1, half)
            var sumMag = 0f
            var peakMag = 0f
            for (k in loBin until hiBin) {
                val m = sqrt(fftReal[k] * fftReal[k] + fftImag[k] * fftImag[k]) * normScale
                sumMag += m
                if (m > peakMag) peakMag = m
            }
            val avgMag = sumMag / (hiBin - loBin).coerceAtLeast(1)
            val blended = avgMag * 0.65f + peakMag * 0.35f
            val freqTilt = when {
                b < 4 -> 0.85f
                b < 10 -> 1.15f
                b < 17 -> 1.45f
                b < 24 -> 1.75f
                else -> 2.0f
            }
            val rawBin = sqrt((blended * freqTilt).coerceIn(0f, 1f)).coerceIn(0f, 1f)
            // Nimble attack/release preserves sharp vocal syllable onsets while avoiding flicker
            smoothBins32[b] = if (rawBin > smoothBins32[b]) {
                smoothBins32[b] * 0.22f + rawBin * 0.78f
            } else {
                smoothBins32[b] * 0.58f + rawBin * 0.42f
            }
            fft32List.add(smoothBins32[b])
        }

        // 32 evenly-spaced time-domain waveform samples from the newest half of fftRing
        val waveform32 = ArrayList<Float>(32)
        val waveStep = FFT_SIZE / 32
        for (i in 0 until 32) {
            val idx = (fftWriteIdx + i * waveStep) and (FFT_SIZE - 1)
            waveform32.add(fftRing[idx].coerceIn(-1f, 1f))
        }

        val subBass = ((smoothBins32[0] + smoothBins32[1]) * 0.5f).coerceIn(0f, 1f)
        val overall = (bass * 0.34f + mid * 0.42f + treble * 0.24f).coerceIn(0f, 1f)

        val midVocalRms = if (vocSampleAcc > 0) sqrt(vocMidSqAcc / vocSampleAcc).toFloat() else 0f
        val sideVocalRms = if (vocSampleAcc > 0) sqrt(vocSideSqAcc / vocSampleAcc).toFloat() else 0f
        vocMidSqAcc = 0.0; vocSideSqAcc = 0.0; vocSampleAcc = 0
        val centerIso = if (inputChannelCount == 1) {
            -1f // Signal mono track so VocalFormantAnalyzer uses formant + tonality instead of Mid-Side
        } else {
            ((midVocalRms - sideVocalRms * 0.64f).coerceAtLeast(midVocalRms * 0.12f) * 3.8f).coerceIn(0f, 1f)
        }
        val stereoDom = if (inputChannelCount == 1) {
            0.5f
        } else if (midVocalRms + sideVocalRms > 1e-4f) {
            (midVocalRms / (midVocalRms + sideVocalRms)).coerceIn(0f, 1f)
        } else 0.5f

        AudioAnalysisBus.publish(
            AudioTelemetry(
                fftBins = fft32List,
                waveform = waveform32,
                leftVu = leftVu,
                rightVu = rightVu,
                leftRms = rmsL.coerceIn(0f, 1f),
                rightRms = rmsR.coerceIn(0f, 1f),
                rmsLevel = avgRms.coerceIn(0f, 1f),
                peakLevel = avgPeak.coerceIn(0f, 1f),
                subBassEnergy = subBass,
                bassEnergy = bass,
                midEnergy = mid,
                trebleEnergy = treble,
                overallEnergy = overall,
                beatPulse = beatDecay,
                isClipping = isClipping,
                centerVocalEnergy = centerIso,
                stereoVocalDominance = stereoDom
            )
        )
    }

    /**
     * Zero-allocation 1024-point Radix-2 FFT using precomputed bit-reversal & twiddle tables.
     */
    private fun runFastRadix2Fft(real: FloatArray, imag: FloatArray) {
        for (i in 0 until FFT_SIZE) {
            val j = fftBitRev[i]
            if (i < j) {
                val tr = real[i]; real[i] = real[j]; real[j] = tr
                val ti = imag[i]; imag[i] = imag[j]; imag[j] = ti
            }
        }
        var halfLen = 1
        var step = FFT_SIZE / 2
        while (halfLen < FFT_SIZE) {
            val fullLen = halfLen shl 1
            var i = 0
            while (i < FFT_SIZE) {
                var tw = 0
                for (k in 0 until halfLen) {
                    val wr = fftCos[tw]
                    val wi = fftSin[tw]
                    val u = i + k
                    val v = u + halfLen
                    val vr = real[v]
                    val vi = imag[v]
                    val tr = vr * wr - vi * wi
                    val ti = vr * wi + vi * wr
                    real[v] = real[u] - tr
                    imag[v] = imag[u] - ti
                    real[u] += tr
                    imag[u] += ti
                    tw += step
                }
                i += fullLen
            }
            halfLen = fullLen
            step = step ushr 1
        }
    }

    private fun resolveRoomProfile(presetName: String): ReverbRoomProfile =
        when (presetName.trim().uppercase(Locale.US).replace(' ', '_').replace('-', '_')) {
            "SMALL_ROOM", "ROOM" -> ReverbRoomProfile(
                feedback = 0.68f,
                damp = 0.42f,
                preDelayMs = 8f,
                earlyGain = 0.36f,
                tailGain = 0.62f,
                modRateHz = 0.35,
                modDepthSamples = 3.5f
            )
            "STUDIO_BOOTH", "BOOTH" -> ReverbRoomProfile(
                feedback = 0.60f,
                damp = 0.50f,
                preDelayMs = 5f,
                earlyGain = 0.40f,
                tailGain = 0.55f,
                modRateHz = 0.25,
                modDepthSamples = 2.5f
            )
            "PLATE_STUDIO", "PLATE" -> ReverbRoomProfile(
                feedback = 0.78f,
                damp = 0.22f,
                preDelayMs = 12f,
                earlyGain = 0.28f,
                tailGain = 0.76f,
                modRateHz = 0.60,
                modDepthSamples = 6.0f
            )
            "TAPE_SPRING", "SPRING" -> ReverbRoomProfile(
                feedback = 0.74f,
                damp = 0.36f,
                preDelayMs = 15f,
                earlyGain = 0.32f,
                tailGain = 0.70f,
                modRateHz = 0.85,
                modDepthSamples = 7.5f
            )
            "CONCERT_STAGE", "STAGE" -> ReverbRoomProfile(
                feedback = 0.82f,
                damp = 0.28f,
                preDelayMs = 18f,
                earlyGain = 0.30f,
                tailGain = 0.78f,
                modRateHz = 0.45,
                modDepthSamples = 5.5f
            )
            "LARGE_HALL", "HALL", "CONCERT_HALL" -> ReverbRoomProfile(
                feedback = 0.86f,
                damp = 0.24f,
                preDelayMs = 25f,
                earlyGain = 0.26f,
                tailGain = 0.84f,
                modRateHz = 0.40,
                modDepthSamples = 6.5f
            )
            "DREAMY_CLOUD", "DREAMY", "CLOUD" -> ReverbRoomProfile(
                feedback = 0.90f,
                damp = 0.34f,
                preDelayMs = 32f,
                earlyGain = 0.20f,
                tailGain = 0.92f,
                modRateHz = 0.72,
                modDepthSamples = 9.5f
            )
            "CATHEDRAL", "ARENA" -> ReverbRoomProfile(
                feedback = 0.91f,
                damp = 0.18f,
                preDelayMs = 36f,
                earlyGain = 0.22f,
                tailGain = 0.90f,
                modRateHz = 0.32,
                modDepthSamples = 8.0f
            )
            else -> ReverbRoomProfile(
                feedback = 0.76f,
                damp = 0.32f,
                preDelayMs = 14f,
                earlyGain = 0.30f,
                tailGain = 0.72f,
                modRateHz = 0.45,
                modDepthSamples = 5.0f
            )
        }

    private fun recomputeFilters(cfg: DspConfig, force: Boolean) {
        val srD = sampleRate.toDouble()
        val immediateUpdate = force || !cfg.eqSmoothRamp
        val bands = cfg.bandsDb
        for (i in 0 until 10) {
            val gain = bands.getOrElse(i) { 0f }.coerceIn(-12f, 12f)
            if (force || appliedConfig.bandsDb.getOrElse(i) { 0f } != gain) {
                val q = when (i) {
                    0, 9 -> 1.15
                    1, 8 -> 1.30
                    else -> 1.414
                }
                eqLeft[i].setPeaking(srD, EQ_FREQUENCIES_HZ[i].toDouble(), q, gain.toDouble(), immediate = immediateUpdate)
                eqRight[i].setPeaking(srD, EQ_FREQUENCIES_HZ[i].toDouble(), q, gain.toDouble(), immediate = immediateUpdate)
            }
        }
        if (force || appliedConfig.bassBoost != cfg.bassBoost || appliedConfig.bassToneFreqHz != cfg.bassToneFreqHz) {
            val bassAmt = cfg.bassBoost.coerceIn(0f, 1f).toDouble()
            val bassDb = bassAmt * 9.5
            val airDb = bassAmt * 1.8
            val bassHz = cfg.bassToneFreqHz.coerceIn(40, 260).toDouble()
            bassShelfL.setLowShelf(srD, bassHz, bassDb, immediate = immediateUpdate)
            bassShelfR.setLowShelf(srD, bassHz, bassDb, immediate = immediateUpdate)
            airShelfL.setHighShelf(srD, 11500.0, airDb, immediate = immediateUpdate)
            airShelfR.setHighShelf(srD, 11500.0, airDb, immediate = immediateUpdate)
        }
        if (force || appliedConfig.trebleBoost != cfg.trebleBoost || appliedConfig.trebleToneFreqHz != cfg.trebleToneFreqHz) {
            val trebAmt = cfg.trebleBoost.coerceIn(0f, 1f).toDouble()
            val trebDb = trebAmt * 10.5
            val trebHz = cfg.trebleToneFreqHz.coerceIn(2000, 12000).toDouble()
            trebleShelfL.setHighShelf(srD, trebHz, trebDb, immediate = immediateUpdate)
            trebleShelfR.setHighShelf(srD, trebHz, trebDb, immediate = immediateUpdate)
        }
        appliedConfig = cfg
    }

    override fun onFlush() {
        resetDspState()
    }

    override fun onReset() {
        resetDspState()
        panPhase = 0.0
        elevationPhase = 0.0
    }

    private fun resetDspState() {
        eqLeft.forEach { it.reset() }
        eqRight.forEach { it.reset() }
        bassShelfL.reset()
        bassShelfR.reset()
        trebleShelfL.reset()
        trebleShelfR.reset()
        subHarmonicLp.reset()
        subHarmonicHp.reset()
        airShelfL.reset()
        airShelfR.reset()
        monoMakerLpL.reset()
        monoMakerLpR.reset()
        panShadowL.reset()
        panShadowR.reset()
        itdDelayL.reset()
        itdDelayR.reset()
        reverbFdn.reset()
        dcBlockerL.reset()
        dcBlockerR.reset()
        limiter.reset()
        fftRing.fill(0f)
        smoothBands.fill(0f)
        smoothBins32.fill(0f)
        fftWriteIdx = 0
        samplesSinceTelemetry = 0
        vocMidX1 = 0f; vocMidX2 = 0f; vocMidY1 = 0f; vocMidY2 = 0f
        vocSideX1 = 0f; vocSideX2 = 0f; vocSideY1 = 0f; vocSideY2 = 0f
        vocMidSqAcc = 0.0; vocSideSqAcc = 0.0; vocSampleAcc = 0
        vuEnvL = 0f
        vuEnvR = 0f
        peakHoldEnvL = 0f
        peakHoldEnvR = 0f
        rmsSqEnvL = 1e-6f
        rmsSqEnvR = 1e-6f
        corrLR = 0f
        beatDecay = 0f
        smoothedPreampGain = 1.0
        smoothedWidth = 1.0
        smoothedReverbWet = 0f
    }
}
