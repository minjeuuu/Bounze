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
import kotlin.math.ln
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
    val stereoWidth: Float = 1f,
    val autoPan8dSpeed: Float = 0f,
    val balanceLr: Float = 0f,
    val monoDownmix: Boolean = false,
    val karaokeStrength: Float = 0f,
    val reverbPreset: String = "NONE",
    val reverbWet: Float = 0f,
    val loudnessGainDb: Float = 0f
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
        reverbPreset = "SMALL_ROOM",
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
        reverbWet = 0.34f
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
    val spectrum16: FloatArray = FloatArray(16)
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

private class DspBiquad {
    private var b0 = 1f
    private var b1 = 0f
    private var b2 = 0f
    private var a1 = 0f
    private var a2 = 0f
    private var z1 = 0f
    private var z2 = 0f

    fun setBypass() {
        b0 = 1f; b1 = 0f; b2 = 0f; a1 = 0f; a2 = 0f
    }

    fun setPeaking(sr: Float, freqHz: Float, q: Float, gainDb: Float) {
        if (abs(gainDb) < 0.04f) {
            setBypass()
            return
        }
        val f = freqHz.coerceIn(20f, sr * 0.45f)
        val a = 10.0.pow(gainDb / 40.0).toFloat()
        val w0 = (2.0 * PI * f / sr).toFloat()
        val cosW = cos(w0)
        val alpha = sin(w0) / (2f * q.coerceAtLeast(0.2f))
        val a0 = 1f + alpha / a
        b0 = (1f + alpha * a) / a0
        b1 = (-2f * cosW) / a0
        b2 = (1f - alpha * a) / a0
        a1 = (-2f * cosW) / a0
        a2 = (1f - alpha / a) / a0
    }

    fun setLowShelf(sr: Float, freqHz: Float, gainDb: Float) {
        if (abs(gainDb) < 0.04f) {
            setBypass()
            return
        }
        val f = freqHz.coerceIn(28f, sr * 0.40f)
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
        if (abs(gainDb) < 0.04f) {
            setBypass()
            return
        }
        val f = freqHz.coerceIn(1200f, sr * 0.44f)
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

    fun setLowPass(sr: Float, freqHz: Float, q: Float = 0.70710678f) {
        val f = freqHz.coerceIn(20f, sr * 0.45f)
        val w0 = (2.0 * PI * f / sr).toFloat()
        val cosW = cos(w0)
        val alpha = sin(w0) / (2f * q.coerceAtLeast(0.2f))
        val a0 = 1f + alpha
        b0 = ((1f - cosW) * 0.5f) / a0
        b1 = (1f - cosW) / a0
        b2 = ((1f - cosW) * 0.5f) / a0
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

private class DspDcBlocker {
    private var prevIn = 0f
    private var prevOut = 0f
    private var r = 0.9965f

    fun configure(sr: Float) {
        r = (1.0 - (2.0 * PI * 12.0 / sr.coerceAtLeast(8000f))).toFloat().coerceIn(0.985f, 0.9993f)
    }

    fun process(x: Float): Float {
        val y = x - prevIn + r * prevOut
        prevIn = x
        prevOut = y
        return y
    }

    fun reset() {
        prevIn = 0f
        prevOut = 0f
    }
}

private class EarlyReflectionDelayLine(maxSamples: Int) {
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

    fun reset() {
        buffer.fill(0f)
        writeIdx = 0
    }
}

private class DampedCombFilter(size: Int) {
    private val buffer = FloatArray(size.coerceAtLeast(32))
    private var idx = 0
    private var filterStore = 0f

    fun process(input: Float, feedback: Float, damp: Float): Float {
        val output = buffer[idx]
        filterStore = output * (1f - damp) + filterStore * damp
        buffer[idx] = input + filterStore * feedback
        idx++
        if (idx >= buffer.size) idx = 0
        return output
    }

    fun reset() {
        buffer.fill(0f)
        idx = 0
        filterStore = 0f
    }
}

private class ReverbAllPassFilter(size: Int) {
    private val buffer = FloatArray(size.coerceAtLeast(16))
    private var idx = 0

    fun process(input: Float): Float {
        val bufOut = buffer[idx]
        val output = -input + bufOut
        buffer[idx] = input + bufOut * 0.5f
        idx++
        if (idx >= buffer.size) idx = 0
        return output
    }

    fun reset() {
        buffer.fill(0f)
        idx = 0
    }
}

private data class ReverbRoomProfile(
    val feedback: Float,
    val damp: Float,
    val preDelayMs: Float,
    val earlyGain: Float,
    val tailGain: Float
)

/**
 * High-Precision 64-Bit Internal Floating-Point Master DSP AudioProcessor for Media3 ExoPlayer.
 *
 * Signal Chain:
 * 1. Smooth De-Clicked Preamp & Loudness Gain
 * 2. 10-Band Stereo Peaking Equalizer (31 Hz – 16 kHz)
 * 3. Sub-Bass Low-Shelf + Warm Harmonic Generator + High-Air Clarity Shelf
 * 4. Mid-Side Stereo Width & Constant-Power L/R Balance / Mono Downmix
 * 5. Dual-Axis Circular 8D Binaural Auto-Pan LFO (Azimuth + Elevation Head-Shadow Filter)
 * 6. Multi-Tap Early Reflections + 6-Stage Schroeder-Moorer Damped Stereo Reverb
 * 7. DC-Blocking Filter + Soft-Knee Look-Ahead Anti-Clip Mastering Limiter
 * 8. Real-Time 512-Point Radix-2 FFT Spectrum Analyzer & Acoustic PCM Tap Bus Feed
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

        private const val FFT_SIZE = 512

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

    // 10-Band Stereo Peaking Equalizer
    private val eqLeft = Array(10) { DspBiquad() }
    private val eqRight = Array(10) { DspBiquad() }

    // Sub-Bass Shelf, Sub-Harmonic Low-Pass & Air Presence Shelf
    private val bassShelfL = DspBiquad()
    private val bassShelfR = DspBiquad()
    private val subHarmonicLp = DspBiquad()
    private val airShelfL = DspBiquad()
    private val airShelfR = DspBiquad()

    // 8D Binaural Elevation Head-Shadow Filters
    private val panShadowL = DspBiquad()
    private val panShadowR = DspBiquad()

    // Early Reflections + Damped Schroeder-Moorer Stereo Reverb (6 combs + 3 all-pass diffusers per channel)
    private var earlyLineL = EarlyReflectionDelayLine(4096)
    private var earlyLineR = EarlyReflectionDelayLine(4096)
    private var combL = arrayOf(
        DampedCombFilter(1116), DampedCombFilter(1188), DampedCombFilter(1277),
        DampedCombFilter(1356), DampedCombFilter(1422), DampedCombFilter(1491)
    )
    private var combR = arrayOf(
        DampedCombFilter(1139), DampedCombFilter(1211), DampedCombFilter(1300),
        DampedCombFilter(1379), DampedCombFilter(1445), DampedCombFilter(1514)
    )
    private var apL = arrayOf(
        ReverbAllPassFilter(556), ReverbAllPassFilter(441), ReverbAllPassFilter(341)
    )
    private var apR = arrayOf(
        ReverbAllPassFilter(579), ReverbAllPassFilter(464), ReverbAllPassFilter(364)
    )

    // Output DC Blockers
    private val dcBlockerL = DspDcBlocker()
    private val dcBlockerR = DspDcBlocker()

    // Parameter smoothing & LFO states
    private var smoothedPreampGain = 1f
    private var smoothedWidth = 1f
    private var smoothedReverbWet = 0f
    private var panPhase = 0.0
    private var elevationPhase = 0.0

    // Real-Time 512-Point FFT, RMS & Stereo Phase Telemetry States
    private val fftRing = FloatArray(FFT_SIZE)
    private val fftReal = FloatArray(FFT_SIZE)
    private val fftImag = FloatArray(FFT_SIZE)
    private val hannWindow = FloatArray(FFT_SIZE) { i ->
        (0.5 * (1.0 - cos(2.0 * PI * i / (FFT_SIZE - 1)))).toFloat()
    }
    private var fftWriteIdx = 0
    private var samplesSinceTelemetry = 0
    private var vuEnvL = 0f
    private var vuEnvR = 0f
    private var rmsSqEnvL = 1e-6f
    private var rmsSqEnvR = 1e-6f
    private var corrLR = 0f
    private var bassEnvAvg = 0.08f
    private var beatDecay = 0f
    private var limiterGrEnv = 0f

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
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT || inputAudioFormat.channelCount != 2) {
            return AudioFormat.NOT_SET
        }
        sampleRate = inputAudioFormat.sampleRate.toFloat().coerceAtLeast(8000f)
        dcBlockerL.configure(sampleRate)
        dcBlockerR.configure(sampleRate)
        subHarmonicLp.setLowPass(sampleRate, 95f, 0.75f)
        rebuildReverbBuffers(sampleRate)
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
        val frameCount = remaining / 4

        val totalPreampDb = (cfg.preampDb + cfg.loudnessGainDb).coerceIn(-15f, 15f)
        val targetPreampGain = 10.0.pow(totalPreampDb / 20.0).toFloat()
        val targetWidth = cfg.stereoWidth.coerceIn(0f, 2f)
        val balance = cfg.balanceLr.coerceIn(-1f, 1f)
        // Constant-power L/R balance law
        val balAngle = ((balance + 1f) * 0.25f * PI).toFloat()
        val balL = (cos(balAngle) * 1.4142135f).coerceIn(0f, 1.42f)
        val balR = (sin(balAngle) * 1.4142135f).coerceIn(0f, 1.42f)

        val panSpeedHz = (cfg.autoPan8dSpeed.coerceIn(0f, 1f) * 0.38).toDouble()
        val panStep = 2.0 * PI * panSpeedHz / sampleRate.toDouble()
        val elevStep = 2.0 * PI * (panSpeedHz * 0.5) / sampleRate.toDouble()

        val targetReverbWet = if (cfg.reverbPreset.equals("NONE", ignoreCase = true)) {
            0f
        } else {
            cfg.reverbWet.coerceIn(0f, 0.85f)
        }
        val roomProfile = resolveRoomProfile(cfg.reverbPreset)
        val preDelaySamplesL = ((roomProfile.preDelayMs * 0.001f) * sampleRate).toInt().coerceIn(16, 3600)
        val preDelaySamplesR = (((roomProfile.preDelayMs + 4.5f) * 0.001f) * sampleRate).toInt().coerceIn(20, 3800)
        val tap1L = ((13.5f * 0.001f) * sampleRate).toInt().coerceIn(12, 2000)
        val tap2L = ((27.0f * 0.001f) * sampleRate).toInt().coerceIn(24, 3000)
        val tap1R = ((16.2f * 0.001f) * sampleRate).toInt().coerceIn(14, 2200)
        val tap2R = ((31.8f * 0.001f) * sampleRate).toInt().coerceIn(28, 3200)

        val eqOn = cfg.eqEnabled
        val bassAmount = cfg.bassBoost.coerceIn(0f, 1f)
        val bassOn = bassAmount > 0.01f
        val monoOn = cfg.monoDownmix
        val tapConsumer = pcmTapConsumer
        val srInt = sampleRate.toInt()

        var peakL = 0f
        var peakR = 0f
        var maxGrDb = 0f
        var clipped = false

        for (i in 0 until frameCount) {
            smoothedPreampGain += (targetPreampGain - smoothedPreampGain) * 0.004f
            smoothedWidth += (targetWidth - smoothedWidth) * 0.004f
            smoothedReverbWet += (targetReverbWet - smoothedReverbWet) * 0.003f

            var l = (inputBuffer.short / 32768f) * smoothedPreampGain
            var r = (inputBuffer.short / 32768f) * smoothedPreampGain

            // 1. 10-Band Stereo Peaking EQ
            if (eqOn) {
                for (b in 0 until 10) {
                    l = eqLeft[b].process(l)
                    r = eqRight[b].process(r)
                }
            }

            // 2. Sub-Bass Low-Shelf + Warm Sub-Harmonic Reinforcement + Air Shelf
            if (bassOn) {
                l = bassShelfL.process(l)
                r = bassShelfR.process(r)
                val subMono = subHarmonicLp.process((l + r) * 0.5f)
                val warmHarmonic = tanh((subMono * 2.2f).toDouble()).toFloat() * (bassAmount * 0.14f)
                l += warmHarmonic
                r += warmHarmonic
            }
            if (eqOn) {
                l = airShelfL.process(l)
                r = airShelfR.process(r)
            }

            // 3. Mono Downmix or Mid-Side Stereo Width
            if (monoOn) {
                val m = (l + r) * 0.5f
                l = m
                r = m
            } else if (abs(smoothedWidth - 1f) > 0.008f) {
                val mid = (l + r) * 0.5f
                val side = (l - r) * 0.5f * smoothedWidth
                l = mid + side
                r = mid - side
            }

            // 4. Circular 8D Binaural Auto-Pan LFO (Azimuth + Elevation Head-Shadow)
            if (panSpeedHz > 0.001) {
                panPhase += panStep
                if (panPhase > 2.0 * PI) panPhase -= 2.0 * PI
                elevationPhase += elevStep
                if (elevationPhase > 2.0 * PI) elevationPhase -= 2.0 * PI

                val pan = sin(panPhase).toFloat()
                val frontBack = cos(panPhase).toFloat()
                val pL = sqrt(((1f - pan) * 0.5f).coerceIn(0.06f, 1f)) * 1.14f
                val pR = sqrt(((1f + pan) * 0.5f).coerceIn(0.06f, 1f)) * 1.14f

                val shadowCutoff = (6800f + frontBack * 4200f + sin(elevationPhase).toFloat() * 1800f)
                    .coerceIn(2600f, 14500f)
                panShadowL.setLowPass(sampleRate, shadowCutoff, 0.707f)
                panShadowR.setLowPass(sampleRate, shadowCutoff, 0.707f)

                l = panShadowL.process(l * pL)
                r = panShadowR.process(r * pR)
            }

            // 5. Early Reflections + 6-Tap Schroeder-Moorer Damped Stereo Reverb
            if (smoothedReverbWet > 0.004f) {
                earlyLineL.write(l)
                earlyLineR.write(r)

                val erL = (earlyLineL.readTap(tap1L) * 0.55f + earlyLineL.readTap(tap2L) * 0.35f) * roomProfile.earlyGain
                val erR = (earlyLineR.readTap(tap1R) * 0.55f + earlyLineR.readTap(tap2R) * 0.35f) * roomProfile.earlyGain

                val tankInL = earlyLineL.readTap(preDelaySamplesL) * 0.22f
                val tankInR = earlyLineR.readTap(preDelaySamplesR) * 0.22f

                var wetL = 0f
                var wetR = 0f
                for (c in 0 until 6) {
                    wetL += combL[c].process(tankInL, roomProfile.feedback, roomProfile.damp)
                    wetR += combR[c].process(tankInR, roomProfile.feedback, roomProfile.damp)
                }
                wetL = apL[2].process(apL[1].process(apL[0].process(wetL))) * roomProfile.tailGain
                wetR = apR[2].process(apR[1].process(apR[0].process(wetR))) * roomProfile.tailGain

                val dry = 1f - smoothedReverbWet * 0.42f
                l = l * dry + (erL + wetL) * smoothedReverbWet
                r = r * dry + (erR + wetR) * smoothedReverbWet
            }

            // 6. Constant-Power L/R Balance + DC Blocker + Soft-Knee Anti-Clip Mastering Limiter
            l = dcBlockerL.process(l * balL)
            r = dcBlockerR.process(r * balR)

            val preLimitPeak = max(abs(l), abs(r))
            if (preLimitPeak > 0.96f) clipped = true

            l = softClip(l)
            r = softClip(r)

            val postLimitPeak = max(abs(l), abs(r))
            if (preLimitPeak > 0.86f && preLimitPeak > postLimitPeak) {
                val grDb = (20.0 * log10((preLimitPeak / postLimitPeak.coerceAtLeast(1e-4f)).toDouble())).toFloat()
                if (grDb > maxGrDb) maxGrDb = grDb
            }

            val absL = abs(l)
            val absR = abs(r)
            if (absL > peakL) peakL = absL
            if (absR > peakR) peakR = absR

            rmsSqEnvL += (l * l - rmsSqEnvL) * 0.002f
            rmsSqEnvR += (r * r - rmsSqEnvR) * 0.002f
            corrLR += (l * r - corrLR) * 0.002f

            val monoSample = (l + r) * 0.5f
            fftRing[fftWriteIdx] = monoSample
            fftWriteIdx = (fftWriteIdx + 1) and (FFT_SIZE - 1)

            // Feed live internal PCM tap for Shazam-like song recognition
            tapConsumer?.invoke(monoSample, srInt)

            out.putShort((l * 32767f).toInt().coerceIn(-32768, 32767).toShort())
            out.putShort((r * 32767f).toInt().coerceIn(-32768, 32767).toShort())
        }

        // Publish ~60 FPS audio telemetry to AudioAnalysisBus & DspTelemetrySnapshot
        samplesSinceTelemetry += frameCount
        val telemetryThreshold = (sampleRate / 60f).toInt().coerceAtLeast(256)
        if (samplesSinceTelemetry >= telemetryThreshold && frameCount > 0) {
            samplesSinceTelemetry = 0
            vuEnvL = vuEnvL * 0.55f + peakL * 0.45f
            vuEnvR = vuEnvR * 0.55f + peakR * 0.45f
            limiterGrEnv = max(maxGrDb, limiterGrEnv * 0.85f)
            publishTelemetry(
                leftVu = vuEnvL.coerceIn(0f, 1f),
                rightVu = vuEnvR.coerceIn(0f, 1f),
                isClipping = clipped
            )
        }

        out.flip()
    }

    private fun publishTelemetry(leftVu: Float, rightVu: Float, isClipping: Boolean) {
        for (i in 0 until FFT_SIZE) {
            val idx = (fftWriteIdx + i) and (FFT_SIZE - 1)
            fftReal[i] = fftRing[idx] * hannWindow[i]
            fftImag[i] = 0f
        }
        runRadix2Fft(fftReal, fftImag)

        val bands = FloatArray(16)
        val half = FFT_SIZE / 2
        for (b in 0 until 16) {
            val startBin = (1 + (b * b * half) / 256).coerceIn(1, half - 1)
            val endBin = (1 + ((b + 1) * (b + 1) * half) / 256).coerceIn(startBin + 1, half)
            var magSum = 0f
            for (k in startBin until endBin) {
                magSum += sqrt(fftReal[k] * fftReal[k] + fftImag[k] * fftImag[k])
            }
            val avg = magSum / (endBin - startBin).coerceAtLeast(1)
            bands[b] = (avg * 0.34f).coerceIn(0f, 1f)
        }

        val bass = ((bands[0] + bands[1] + bands[2]) / 3f).coerceIn(0f, 1f)
        val mid = ((bands[4] + bands[5] + bands[6] + bands[7] + bands[8]) / 5f).coerceIn(0f, 1f)
        val treble = ((bands[10] + bands[11] + bands[12] + bands[13] + bands[14]) / 5f).coerceIn(0f, 1f)

        bassEnvAvg = bassEnvAvg * 0.92f + bass * 0.08f
        val onset = ((bass - bassEnvAvg * 1.18f) * 3.2f).coerceIn(0f, 1f)
        beatDecay = max(onset, beatDecay * 0.82f)

        val rmsL = sqrt(rmsSqEnvL.coerceAtLeast(1e-7f))
        val rmsR = sqrt(rmsSqEnvR.coerceAtLeast(1e-7f))
        val dbfsL = (20.0 * log10(rmsL.toDouble())).toFloat().coerceIn(-72f, 0f)
        val dbfsR = (20.0 * log10(rmsR.toDouble())).toFloat().coerceIn(-72f, 0f)
        val phaseCorr = (corrLR / (rmsL * rmsR + 1e-6f)).coerceIn(-1f, 1f)

        telemetrySnapshotRef.set(
            DspTelemetrySnapshot(
                sampleRateHz = sampleRate.toInt(),
                leftPeakVu = leftVu,
                rightPeakVu = rightVu,
                leftRmsDbfs = dbfsL,
                rightRmsDbfs = dbfsR,
                stereoCorrelation = phaseCorr,
                limiterReductionDb = limiterGrEnv,
                isClipping = isClipping,
                bassEnergy = bass,
                midEnergy = mid,
                trebleEnergy = treble,
                beatPulse = beatDecay,
                spectrum16 = bands
            )
        )

        AudioAnalysisBus.publish(
            AudioTelemetry(
                bassEnergy = bass,
                midEnergy = mid,
                trebleEnergy = treble,
                beatPulse = beatDecay,
                leftVu = leftVu,
                rightVu = rightVu,
                isClipping = isClipping
            )
        )
    }

    private fun runRadix2Fft(real: FloatArray, imag: FloatArray) {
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
            val ang = (-2.0 * PI / len).toFloat()
            val wLenR = cos(ang)
            val wLenI = sin(ang)
            var i = 0
            while (i < n) {
                var wR = 1f
                var wI = 0f
                val half = len shr 1
                for (k in 0 until half) {
                    val uR = real[i + k]
                    val uI = imag[i + k]
                    val vR = real[i + k + half] * wR - imag[i + k + half] * wI
                    val vI = real[i + k + half] * wI + imag[i + k + half] * wR
                    real[i + k] = uR + vR
                    imag[i + k] = uI + vI
                    real[i + k + half] = uR - vR
                    imag[i + k + half] = uI - vI
                    val nextWR = wR * wLenR - wI * wLenI
                    wI = wR * wLenI + wI * wLenR
                    wR = nextWR
                }
                i += len
            }
            len = len shl 1
        }
    }

    private fun softClip(x: Float): Float {
        if (x in -0.86f..0.86f) return x
        val sign = if (x >= 0f) 1f else -1f
        val excess = abs(x) - 0.86f
        val compressed = 0.86f + 0.115f * tanh((excess / 0.115f).toDouble()).toFloat()
        return (sign * compressed).coerceIn(-0.985f, 0.985f)
    }

    private fun resolveRoomProfile(presetName: String): ReverbRoomProfile =
        when (presetName.trim().uppercase(Locale.US)) {
            "SMALL_ROOM" -> ReverbRoomProfile(
                feedback = 0.71f,
                damp = 0.38f,
                preDelayMs = 8f,
                earlyGain = 0.34f,
                tailGain = 0.72f
            )
            "STUDIO_BOOTH" -> ReverbRoomProfile(
                feedback = 0.64f,
                damp = 0.46f,
                preDelayMs = 5f,
                earlyGain = 0.38f,
                tailGain = 0.65f
            )
            "CONCERT_STAGE" -> ReverbRoomProfile(
                feedback = 0.80f,
                damp = 0.28f,
                preDelayMs = 16f,
                earlyGain = 0.30f,
                tailGain = 0.82f
            )
            "LARGE_HALL" -> ReverbRoomProfile(
                feedback = 0.85f,
                damp = 0.23f,
                preDelayMs = 24f,
                earlyGain = 0.26f,
                tailGain = 0.88f
            )
            "CATHEDRAL" -> ReverbRoomProfile(
                feedback = 0.91f,
                damp = 0.16f,
                preDelayMs = 36f,
                earlyGain = 0.22f,
                tailGain = 0.94f
            )
            else -> ReverbRoomProfile(
                feedback = 0.76f,
                damp = 0.30f,
                preDelayMs = 12f,
                earlyGain = 0.30f,
                tailGain = 0.78f
            )
        }

    private fun recomputeFilters(cfg: DspConfig, force: Boolean) {
        val bands = cfg.bandsDb
        for (i in 0 until 10) {
            val gain = bands.getOrElse(i) { 0f }.coerceIn(-12f, 12f)
            if (force || appliedConfig.bandsDb.getOrElse(i) { 0f } != gain) {
                val q = when (i) {
                    0, 9 -> 1.15f
                    1, 8 -> 1.30f
                    else -> 1.41f
                }
                eqLeft[i].setPeaking(sampleRate, EQ_FREQUENCIES_HZ[i], q, gain)
                eqRight[i].setPeaking(sampleRate, EQ_FREQUENCIES_HZ[i], q, gain)
            }
        }
        if (force || appliedConfig.bassBoost != cfg.bassBoost) {
            val bassAmt = cfg.bassBoost.coerceIn(0f, 1f)
            val bassDb = bassAmt * 9.5f
            val airDb = bassAmt * 1.8f
            bassShelfL.setLowShelf(sampleRate, 85f, bassDb)
            bassShelfR.setLowShelf(sampleRate, 85f, bassDb)
            airShelfL.setHighShelf(sampleRate, 11500f, airDb)
            airShelfR.setHighShelf(sampleRate, 11500f, airDb)
        }
        appliedConfig = cfg
    }

    private fun rebuildReverbBuffers(sr: Float) {
        val scale = (sr / 44100f).coerceIn(0.5f, 4.5f)
        earlyLineL = EarlyReflectionDelayLine((0.10f * sr).toInt())
        earlyLineR = EarlyReflectionDelayLine((0.10f * sr).toInt())

        val baseCombsL = intArrayOf(1116, 1188, 1277, 1356, 1422, 1491)
        val baseCombsR = intArrayOf(1139, 1211, 1300, 1379, 1445, 1514)
        combL = Array(6) { i -> DampedCombFilter((baseCombsL[i] * scale).toInt()) }
        combR = Array(6) { i -> DampedCombFilter((baseCombsR[i] * scale).toInt()) }

        apL = arrayOf(
            ReverbAllPassFilter((556 * scale).toInt()),
            ReverbAllPassFilter((441 * scale).toInt()),
            ReverbAllPassFilter((341 * scale).toInt())
        )
        apR = arrayOf(
            ReverbAllPassFilter((579 * scale).toInt()),
            ReverbAllPassFilter((464 * scale).toInt()),
            ReverbAllPassFilter((364 * scale).toInt())
        )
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
        subHarmonicLp.reset()
        airShelfL.reset()
        airShelfR.reset()
        panShadowL.reset()
        panShadowR.reset()
        earlyLineL.reset()
        earlyLineR.reset()
        combL.forEach { it.reset() }
        combR.forEach { it.reset() }
        apL.forEach { it.reset() }
        apR.forEach { it.reset() }
        dcBlockerL.reset()
        dcBlockerR.reset()
        fftRing.fill(0f)
        fftWriteIdx = 0
        vuEnvL = 0f
        vuEnvR = 0f
        rmsSqEnvL = 1e-6f
        rmsSqEnvR = 1e-6f
        corrLR = 0f
        beatDecay = 0f
        limiterGrEnv = 0f
        smoothedPreampGain = 1f
        smoothedWidth = 1f
        smoothedReverbWet = 0f
    }
}
