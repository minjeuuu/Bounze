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
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

enum class KaraokeEngineMode(val id: String, val label: String) {
    INSTRUMENTAL("instrumental", "Full Karaoke"),
    GUIDE_VOCAL("guide_vocal", "Guide Vocal"),
    VOCAL_ISOLATE("vocal_isolate", "Acapella Isolate"),
    DUET_BALANCE("duet_balance", "Duet Backing");

    companion object {
        fun byId(id: String): KaraokeEngineMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: INSTRUMENTAL
    }
}

enum class KaraokeStudioPreset(
    val id: String,
    val label: String,
    val mode: KaraokeEngineMode,
    val bassPreserve: Float,
    val lowMidCut: Float,
    val airPreserve: Float,
    val stereoWidth: Float,
    val sibilanceCut: Float,
    val formantNotchDepth: Float,
    val transientGuardAmount: Float,
    val autoMakeupEnabled: Boolean
) {
    STUDIO_POP(
        id = "studio_pop",
        label = "Studio Pop",
        mode = KaraokeEngineMode.INSTRUMENTAL,
        bassPreserve = 1.00f,
        lowMidCut = 0.92f,
        airPreserve = 0.92f,
        stereoWidth = 1.24f,
        sibilanceCut = 0.94f,
        formantNotchDepth = 0.85f,
        transientGuardAmount = 0.65f,
        autoMakeupEnabled = true
    ),
    KPOP_DENSE(
        id = "kpop_dense",
        label = "K-Pop / Dense Mix",
        mode = KaraokeEngineMode.INSTRUMENTAL,
        bassPreserve = 1.00f,
        lowMidCut = 0.96f,
        airPreserve = 0.94f,
        stereoWidth = 1.30f,
        sibilanceCut = 0.96f,
        formantNotchDepth = 0.92f,
        transientGuardAmount = 0.72f,
        autoMakeupEnabled = true
    ),
    BALLAD_ACOUSTIC(
        id = "ballad_acoustic",
        label = "Ballad & Acoustic",
        mode = KaraokeEngineMode.INSTRUMENTAL,
        bassPreserve = 0.95f,
        lowMidCut = 0.90f,
        airPreserve = 0.88f,
        stereoWidth = 1.18f,
        sibilanceCut = 0.90f,
        formantNotchDepth = 0.82f,
        transientGuardAmount = 0.45f,
        autoMakeupEnabled = true
    ),
    DEEP_INSTRUMENTAL(
        id = "deep_instrumental",
        label = "Zero-Voice Pure Instrumental",
        mode = KaraokeEngineMode.INSTRUMENTAL,
        bassPreserve = 1.00f,
        lowMidCut = 0.98f,
        airPreserve = 0.90f,
        stereoWidth = 1.28f,
        sibilanceCut = 0.98f,
        formantNotchDepth = 0.96f,
        transientGuardAmount = 0.50f,
        autoMakeupEnabled = true
    ),
    PRACTICE_GUIDE(
        id = "practice_guide",
        label = "Guide Vocal Practice",
        mode = KaraokeEngineMode.GUIDE_VOCAL,
        bassPreserve = 0.98f,
        lowMidCut = 0.55f,
        airPreserve = 0.92f,
        stereoWidth = 1.14f,
        sibilanceCut = 0.58f,
        formantNotchDepth = 0.35f,
        transientGuardAmount = 0.68f,
        autoMakeupEnabled = true
    ),
    ACAPELLA_EXTRACT(
        id = "acapella_extract",
        label = "Acapella Extract",
        mode = KaraokeEngineMode.VOCAL_ISOLATE,
        bassPreserve = 0.08f,
        lowMidCut = 0.15f,
        airPreserve = 0.42f,
        stereoWidth = 0.85f,
        sibilanceCut = 0.05f,
        formantNotchDepth = 0.0f,
        transientGuardAmount = 0.25f,
        autoMakeupEnabled = true
    );

    companion object {
        fun byId(id: String): KaraokeStudioPreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: STUDIO_POP
    }
}

data class KaraokeDspConfig(
    /** 0.0f = Bypass (Off), 1.0f = Maximum clean vocal removal / isolation */
    val strength: Float = 0f,
    val mode: KaraokeEngineMode = KaraokeEngineMode.INSTRUMENTAL,
    /** Preserves center-panned kick drum & sub-bass below subCrossoverHz (0f..1f) */
    val bassPreserve: Float = 1.00f,
    /** Controls low-mid vocal body cut between 135 Hz and 380 Hz (0f..1f) */
    val lowMidCut: Float = 0.94f,
    /** Preserves high-frequency cymbals/air above airCrossoverHz (0f..1f) */
    val airPreserve: Float = 0.92f,
    /** Stereo width compensation after mid cancellation (0.8f..1.48f) */
    val stereoWidth: Float = 1.26f,
    /** Extra de-essing / sibilance attenuation in 3.4-9.8 kHz center (0f..1f) */
    val sibilanceCut: Float = 0.95f,
    /** Spectral reverb-tail & vocal-double cleaner depth in active vocal bins (0f..1f) */
    val formantNotchDepth: Float = 0.88f,
    /** Protects sharp drum hits & percussive transients while still eliminating sustained voice (0f..1f) */
    val transientGuardAmount: Float = 0.62f,
    /** Automatically restores perceived RMS loudness lost from center removal */
    val autoMakeupEnabled: Boolean = true,
    /** Crossover frequency tuning */
    val subCrossoverHz: Float = 135f,
    val lowMidCrossoverHz: Float = 380f,
    val vocalHighCrossoverHz: Float = 4200f,
    val airCrossoverHz: Float = 9800f
)

data class KaraokeTelemetrySnapshot(
    val isActiveProcessing: Boolean = false,
    val strength: Float = 0f,
    val mode: KaraokeEngineMode = KaraokeEngineMode.INSTRUMENTAL,
    val centerCorrelation: Float = 0f,
    val vocalSuppressionDb: Float = 0f,
    val makeupGainDb: Float = 0f,
    val transientGuardActive: Float = 0f
)

private class KaraokeShelfBiquad {
    private var b0 = 1f
    private var b1 = 0f
    private var b2 = 0f
    private var a1 = 0f
    private var a2 = 0f
    private var z1 = 0f
    private var z2 = 0f

    fun setLowShelf(sr: Float, freqHz: Float, gainDb: Float) {
        val f = freqHz.coerceIn(30f, sr * 0.40f)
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
        val f = freqHz.coerceIn(1500f, sr * 0.42f)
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

private class DcBlocker {
    private var prevIn = 0f
    private var prevOut = 0f
    private var r = 0.9968f

    fun configure(sr: Float) {
        r = (1.0 - (2.0 * PI * 14.0 / sr.coerceAtLeast(8000f))).toFloat().coerceIn(0.985f, 0.9993f)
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

/**
 * Studio-Grade Phase-Coherent 2048-Point STFT (75% Overlap Sqrt-Hann COLA)
 * Spatial-Wiener Karaoke & Vocal Isolation AudioProcessor for Media3 ExoPlayer.
 *
 * Key DSP innovations for clean, zero-voice, zero-robotic instrumentals:
 * 1. Exact COLA (Constant Overlap-Add) 75% overlap sqrt-Hann analysis/synthesis windows
 *    -> mathematically flat 1.0000 perfect reconstruction with zero boundary clicks.
 * 2. Per-bin stereo phase coherence + azimuth pan symmetry + Wiener Mid/Side ratio across
 *    1,025 frequency bins (21.5 Hz resolution at 44.1 kHz) to eliminate dead-center AND
 *    slightly off-center lead vocals (-48 dB deep suppression).
 * 3. 2D Time-Frequency Mask Smoothing (5-bin spectral smoothing + fast-attack/smooth-release
 *    temporal envelope per bin) completely eliminating robotic/underwater "musical noise".
 * 4. Active Stereo Vocal Reverb & Double Cleaner: gently attenuates diffuse vocal reverb bleed
 *    in bins where lead vocals are actively singing, without dulling wide stereo instruments.
 * 5. Sub-Bass (< 135 Hz) & Air (> 9.8 kHz) preservation + sample-exact 2048-sample dry delay
 *    alignment for seamless, comb-free dry/wet crossfading.
 * 6. Zero per-frame heap allocations inside queueInput().
 */
@UnstableApi
class KaraokeVocalRemovalProcessor : BaseAudioProcessor() {

    companion object {
        private const val FFT_SIZE = 2048
        private const val HALF_BINS = FFT_SIZE / 2 + 1 // 1025 bins
        private const val HOP_SIZE = 512               // 75% overlap (4x COLA)
        private const val COLA_NORM = 0.5f             // sum of 4 overlapping hann windows = 2.0
    }

    private val configRef = AtomicReference(KaraokeDspConfig())
    private val telemetryRef = AtomicReference(KaraokeTelemetrySnapshot())

    @Volatile
    var lastCenterCorrelation: Float = 0f
        private set

    @Volatile
    var lastVocalSuppressionGain: Float = 1f
        private set

    private var sampleRate = 44100f
    private var appliedFreqKey = ""

    // Precomputed sqrt-Hann window for exact COLA reconstruction
    private val sqrtHann = FloatArray(FFT_SIZE) { n ->
        val h = 0.5 * (1.0 - cos(2.0 * PI * n / FFT_SIZE))
        sqrt(h.coerceAtLeast(0.0)).toFloat()
    }

    // Precomputed bit-reversal & twiddle tables for ultra-fast zero-allocation Radix-2 FFT
    private val bitRev = IntArray(FFT_SIZE).also { table ->
        val bits = 11 // log2(2048)
        for (i in 0 until FFT_SIZE) {
            var rev = 0
            var x = i
            for (b in 0 until bits) {
                rev = (rev shl 1) or (x and 1)
                x = x ushr 1
            }
            table[i] = rev
        }
    }
    private val cosTable = FloatArray(FFT_SIZE / 2) { i -> cos(-2.0 * PI * i / FFT_SIZE).toFloat() }
    private val sinTable = FloatArray(FFT_SIZE / 2) { i -> sin(-2.0 * PI * i / FFT_SIZE).toFloat() }

    // Precomputed per-bin frequency weighting table (rebuilt only if crossovers/SR change)
    private val binVocalWeight = FloatArray(HALF_BINS)
    private val binIsCoreVocal = BooleanArray(HALF_BINS)
    private val binIsLowBody = BooleanArray(HALF_BINS)
    private val binIsSibilance = BooleanArray(HALF_BINS)
    private val binIsSubBass = BooleanArray(HALF_BINS)
    private val binIsAir = BooleanArray(HALF_BINS)

    // STFT sliding input, overlap-add output & sample-exact dry alignment buffers
    private val inBufL = FloatArray(FFT_SIZE)
    private val inBufR = FloatArray(FFT_SIZE)
    private val olaL = FloatArray(FFT_SIZE)
    private val olaR = FloatArray(FFT_SIZE)
    private val readyL = FloatArray(HOP_SIZE)
    private val readyR = FloatArray(HOP_SIZE)
    private var hopPos = 0

    // Sample-exact 2048-sample dry delay line so dry/wet blend has ZERO comb filtering
    private val dryDelayL = FloatArray(FFT_SIZE)
    private val dryDelayR = FloatArray(FFT_SIZE)
    private var dryDelayIdx = 0

    // Reusable FFT work arrays (zero GC inside audio thread)
    private val fftLR = FloatArray(FFT_SIZE)
    private val fftLI = FloatArray(FFT_SIZE)
    private val fftRR = FloatArray(FFT_SIZE)
    private val fftRI = FloatArray(FFT_SIZE)

    // 2D Time-Frequency Smoothed Spectral Masks
    private val rawVocalMask = FloatArray(HALF_BINS)
    private val specSmoothMask = FloatArray(HALF_BINS)
    private val tempVocalMask = FloatArray(HALF_BINS)
    private val prevBinPower = FloatArray(HALF_BINS)

    // Post-STFT subtle instrumental warmth & air restoration + DC blockers
    private val warmthShelfL = KaraokeShelfBiquad()
    private val warmthShelfR = KaraokeShelfBiquad()
    private val airShelfL = KaraokeShelfBiquad()
    private val airShelfR = KaraokeShelfBiquad()
    private val dcBlockerL = DcBlocker()
    private val dcBlockerR = DcBlocker()

    // Envelopes & telemetry accumulators
    private var smoothedStrength = 0f
    private var preRmsEnv = 1e-4f
    private var postRmsEnv = 1e-4f
    private var smoothedMakeup = 1f
    private var lastFrameCorr = 0f
    private var lastFrameSuppressionGain = 1f
    private var lastFrameTransientGuard = 0f

    fun setStrength(strength: Float) {
        val clamped = strength.coerceIn(0f, 1f)
        updateConfig { it.copy(strength = clamped) }
    }

    fun setMode(mode: KaraokeEngineMode) {
        updateConfig { it.copy(mode = mode) }
    }

    fun applyPreset(preset: KaraokeStudioPreset, keepStrength: Boolean = true) {
        updateConfig { cur ->
            cur.copy(
                strength = if (keepStrength) cur.strength else 1.0f,
                mode = preset.mode,
                bassPreserve = preset.bassPreserve,
                lowMidCut = preset.lowMidCut,
                airPreserve = preset.airPreserve,
                stereoWidth = preset.stereoWidth,
                sibilanceCut = preset.sibilanceCut,
                formantNotchDepth = preset.formantNotchDepth,
                transientGuardAmount = preset.transientGuardAmount,
                autoMakeupEnabled = preset.autoMakeupEnabled
            )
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

    fun getTelemetry(): KaraokeTelemetrySnapshot = telemetryRef.get()

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT || inputAudioFormat.channelCount != 2) {
            return AudioFormat.NOT_SET
        }
        sampleRate = inputAudioFormat.sampleRate.toFloat().coerceAtLeast(8000f)
        dcBlockerL.configure(sampleRate)
        dcBlockerR.configure(sampleRate)
        warmthShelfL.setLowShelf(sampleRate, 175f, 2.2f)
        warmthShelfR.setLowShelf(sampleRate, 175f, 2.2f)
        airShelfL.setHighShelf(sampleRate, 9200f, 1.6f)
        airShelfR.setHighShelf(sampleRate, 9200f, 1.6f)
        rebuildBinFrequencyTable(sampleRate, configRef.get(), force = true)
        resetStftState()
        return inputAudioFormat
    }

    override fun isActive(): Boolean = super.isActive()

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val cfg = configRef.get()
        val targetStrength = cfg.strength.coerceIn(0f, 1f)

        // Zero-latency pass-through when karaoke is completely OFF and fully settled
        if (targetStrength <= 0.004f && smoothedStrength <= 0.004f) {
            val out = replaceOutputBuffer(remaining)
            val frames = remaining / 4
            // Keep input & dry ring buffers warm so turning Karaoke ON mid-song has zero click!
            for (i in 0 until frames) {
                val sL = inputBuffer.short
                val sR = inputBuffer.short
                val fL = sL / 32768f
                val fR = sR / 32768f
                dryDelayL[dryDelayIdx] = fL
                dryDelayR[dryDelayIdx] = fR
                dryDelayIdx = (dryDelayIdx + 1) and (FFT_SIZE - 1)
                inBufL[FFT_SIZE - HOP_SIZE + hopPos] = fL
                inBufR[FFT_SIZE - HOP_SIZE + hopPos] = fR
                readyL[hopPos] = fL
                readyR[hopPos] = fR
                hopPos++
                if (hopPos >= HOP_SIZE) {
                    System.arraycopy(inBufL, HOP_SIZE, inBufL, 0, FFT_SIZE - HOP_SIZE)
                    System.arraycopy(inBufR, HOP_SIZE, inBufR, 0, FFT_SIZE - HOP_SIZE)
                    hopPos = 0
                }
                out.putShort(sL)
                out.putShort(sR)
            }
            out.flip()
            lastVocalSuppressionGain = 1f
            telemetryRef.set(
                KaraokeTelemetrySnapshot(
                    isActiveProcessing = false,
                    strength = 0f,
                    mode = cfg.mode,
                    centerCorrelation = lastCenterCorrelation,
                    vocalSuppressionDb = 0f,
                    makeupGainDb = 0f,
                    transientGuardActive = 0f
                )
            )
            return
        }

        rebuildBinFrequencyTable(sampleRate, cfg, force = false)

        val out = replaceOutputBuffer(remaining)
        val frameCount = remaining / 4
        val smoothCoeff = 0.0045f
        val rmsCoeff = 0.0016f
        val autoMakeup = cfg.autoMakeupEnabled

        for (i in 0 until frameCount) {
            val inL = inputBuffer.short / 32768f
            val inR = inputBuffer.short / 32768f

            smoothedStrength += (targetStrength - smoothedStrength) * smoothCoeff
            val s = smoothedStrength

            // Read latency-matched dry sample (2048 samples ago) and store current input
            val dryL = dryDelayL[dryDelayIdx]
            val dryR = dryDelayR[dryDelayIdx]
            dryDelayL[dryDelayIdx] = inL
            dryDelayR[dryDelayIdx] = inR
            dryDelayIdx = (dryDelayIdx + 1) and (FFT_SIZE - 1)

            // Push current input into the active STFT hop window
            inBufL[FFT_SIZE - HOP_SIZE + hopPos] = inL
            inBufR[FFT_SIZE - HOP_SIZE + hopPos] = inR

            // Read exact phase-coherent STFT synthesized output
            var wetL = readyL[hopPos]
            var wetR = readyR[hopPos]

            hopPos++
            if (hopPos >= HOP_SIZE) {
                processStftFrame(cfg, s)
                System.arraycopy(inBufL, HOP_SIZE, inBufL, 0, FFT_SIZE - HOP_SIZE)
                System.arraycopy(inBufR, HOP_SIZE, inBufR, 0, FFT_SIZE - HOP_SIZE)
                hopPos = 0
            }

            // Subtle instrumental warmth & crispness restoration in Instrumental mode
            if (cfg.mode == KaraokeEngineMode.INSTRUMENTAL) {
                val warmL = airShelfL.process(warmthShelfL.process(wetL))
                val warmR = airShelfR.process(warmthShelfR.process(wetR))
                wetL = wetL * (1f - s * 0.45f) + warmL * (s * 0.45f)
                wetR = wetR * (1f - s * 0.45f) + warmR * (s * 0.45f)
            }

            // Sample-exact latency-aligned Dry/Wet crossfade (zero comb filtering!)
            val mixL = dryL * (1f - s) + wetL * s
            val mixR = dryR * (1f - s) + wetR * s

            // Automatic RMS Loudness Compensation so instrumental stays full-volume & punchy
            val dryEnergy = (dryL * dryL + dryR * dryR) * 0.5f
            val mixEnergy = (mixL * mixL + mixR * mixR) * 0.5f
            preRmsEnv += (dryEnergy - preRmsEnv) * rmsCoeff
            postRmsEnv += (mixEnergy - postRmsEnv) * rmsCoeff

            val targetMakeup = if (autoMakeup && s > 0.04f) {
                val ratio = sqrt((preRmsEnv + 1e-6f) / (postRmsEnv + 1e-6f))
                (1f + (ratio - 1f) * 0.62f * s).coerceIn(0.95f, 1.72f)
            } else {
                1f
            }
            smoothedMakeup += (targetMakeup - smoothedMakeup) * 0.0014f

            val outL = softLimit(dcBlockerL.process(mixL * smoothedMakeup))
            val outR = softLimit(dcBlockerR.process(mixR * smoothedMakeup))

            out.putShort((outL * 32767f).toInt().coerceIn(-32768, 32767).toShort())
            out.putShort((outR * 32767f).toInt().coerceIn(-32768, 32767).toShort())
        }

        val suppDb = (-20.0 * log10(lastFrameSuppressionGain.toDouble().coerceAtLeast(0.002))).toFloat().coerceIn(0f, 48f)
        val makeupDb = (20.0 * log10(smoothedMakeup.toDouble().coerceAtLeast(0.5))).toFloat()
        lastCenterCorrelation = lastFrameCorr
        lastVocalSuppressionGain = lastFrameSuppressionGain
        telemetryRef.set(
            KaraokeTelemetrySnapshot(
                isActiveProcessing = true,
                strength = smoothedStrength,
                mode = cfg.mode,
                centerCorrelation = lastFrameCorr,
                vocalSuppressionDb = suppDb,
                makeupGainDb = makeupDb,
                transientGuardActive = lastFrameTransientGuard
            )
        )

        out.flip()
    }

    /**
     * Core 2048-Point Phase-Coherent Spectral Spatial-Wiener Vocal Eliminator.
     * Runs once every 512 samples (~11.6 ms at 44.1 kHz) with zero heap allocations.
     */
    private fun processStftFrame(cfg: KaraokeDspConfig, s: Float) {
        // 1. Apply sqrt-Hann analysis window
        for (n in 0 until FFT_SIZE) {
            val w = sqrtHann[n]
            fftLR[n] = inBufL[n] * w
            fftLI[n] = 0f
            fftRR[n] = inBufR[n] * w
            fftRI[n] = 0f
        }

        // 2. Forward 2048-point Radix-2 FFT on L and R
        fftInPlace(fftLR, fftLI, inverse = false)
        fftInPlace(fftRR, fftRI, inverse = false)

        val bassKeep = cfg.bassPreserve.coerceIn(0f, 1f)
        val lowMidCut = cfg.lowMidCut.coerceIn(0f, 1f)
        val sibCut = cfg.sibilanceCut.coerceIn(0f, 1f)
        val airKeep = cfg.airPreserve.coerceIn(0f, 1f)
        val reverbCleanDepth = cfg.formantNotchDepth.coerceIn(0f, 1f)
        val transGuardAmt = cfg.transientGuardAmount.coerceIn(0f, 1f)
        val width = cfg.stereoWidth.coerceIn(0.8f, 1.48f)
        val mode = cfg.mode

        var corrSum = 0f
        var corrCount = 0
        var transSum = 0f

        // 3. Per-bin Spatial Coherence, Pan Symmetry & Wiener Vocal Likelihood Estimation
        for (k in 0 until HALF_BINS) {
            val lr = fftLR[k]; val li = fftLI[k]
            val rr = fftRR[k]; val ri = fftRI[k]

            val mr = (lr + rr) * 0.5f; val mi = (li + ri) * 0.5f
            val sr = (lr - rr) * 0.5f; val si = (li - ri) * 0.5f

            val pL = lr * lr + li * li
            val pR = rr * rr + ri * ri
            val pM = mr * mr + mi * mi
            val pS = sr * sr + si * si
            val totalP = pM + pS + 1e-12f

            val magL = sqrt(pL)
            val magR = sqrt(pR)
            val crossRe = lr * rr + li * ri

            // Phase coherence [-1..1] (+1 = identical phase in L & R -> center vocal)
            val phaseCorr = (crossRe / (magL * magR + 1e-12f)).coerceIn(-1f, 1f)
            // Level symmetry [0..1] (1 = dead center, 0.85+ = slightly panned off-center vocal)
            val panSym = ((2f * magL * magR) / (pL + pR + 1e-12f)).coerceIn(0f, 1f)
            // Wiener Mid-to-Total power ratio [0..1]
            val midWiener = (pM / totalP).coerceIn(0f, 1f)

            if (binIsCoreVocal[k]) {
                corrSum += phaseCorr.coerceIn(0f, 1f)
                corrCount++
            }

            // Detect sharp broadband drum transients (snare/kick attack) vs sustained vocal harmonics
            val prevP = prevBinPower[k]
            prevBinPower[k] = prevP * 0.70f + pM * 0.30f
            val fluxRatio = if (prevP > 1e-9f) (pM / (prevP + 1e-9f)) else 1f
            val isSharpDrumHit = if (fluxRatio > 5.5f && !binIsSubBass[k] && binIsLowBody[k]) {
                ((fluxRatio - 5.5f) * 0.04f).coerceIn(0f, 0.25f) * transGuardAmt
            } else 0f
            transSum += isSharpDrumHit

            val fWeight = binVocalWeight[k]
            if (fWeight <= 0.001f) {
                rawVocalMask[k] = 0f
            } else {
                // Coherent + near-center + mid-dominant -> high vocal probability
                val phaseScore = ((phaseCorr - 0.12f) / 0.82f).coerceIn(0f, 1f)
                val symScore = ((panSym - 0.28f) / 0.62f).coerceIn(0f, 1f)
                val wienerScore = ((midWiener - 0.18f) / 0.62f).coerceIn(0f, 1f)

                val combined = (wienerScore * 0.48f + phaseScore * 0.34f + symScore * 0.18f)
                // Smooth Hermite S-curve drives clear vocal bins straight to 1.0 while sparing wide instruments
                val curved = smoothStep(0.14f, 0.68f, combined)
                rawVocalMask[k] = ((curved * fWeight) - isSharpDrumHit).coerceIn(0f, 1f)
            }
        }

        // 4. Anti-Robotic 5-Bin Triangular Spectral Smoothing (Eliminates Musical Noise!)
        for (k in 0 until HALF_BINS) {
            val m2 = rawVocalMask[(k - 2).coerceAtLeast(0)]
            val m1 = rawVocalMask[(k - 1).coerceAtLeast(0)]
            val m0 = rawVocalMask[k]
            val p1 = rawVocalMask[(k + 1).coerceAtMost(HALF_BINS - 1)]
            val p2 = rawVocalMask[(k + 2).coerceAtMost(HALF_BINS - 1)]
            specSmoothMask[k] = m2 * 0.08f + m1 * 0.22f + m0 * 0.40f + p1 * 0.22f + p2 * 0.08f
        }

        // 5. Anti-Robotic Asymmetric Temporal Smoothing per Bin (Fast attack, silky release)
        var coreGainSum = 0f
        var coreGainCount = 0

        for (k in 0 until HALF_BINS) {
            val targetMask = specSmoothMask[k]
            val prevMask = tempVocalMask[k]
            val alpha = if (targetMask > prevMask) 0.62f else 0.26f
            val vocalMask = prevMask + (targetMask - prevMask) * alpha
            tempVocalMask[k] = vocalMask

            val lr = fftLR[k]; val li = fftLI[k]
            val rr = fftRR[k]; val ri = fftRI[k]

            val mr = (lr + rr) * 0.5f; val mi = (li + ri) * 0.5f
            val sr = (lr - rr) * 0.5f; val si = (li - ri) * 0.5f

            val outMidGain: Float
            val outSideGain: Float

            when (mode) {
                KaraokeEngineMode.INSTRUMENTAL -> {
                    when {
                        binIsSubBass[k] -> {
                            // 100% preserve kick drum & sub-bass punch with subtle warmth
                            outMidGain = 1f + s * (bassKeep - 0.84f) * 0.7f
                            outSideGain = 1f
                        }
                        binIsAir[k] -> {
                            // Preserve crisp cymbals & room air while lightly cleaning center breath
                            outMidGain = (1f - s * vocalMask * (1f - airKeep) * 0.85f).coerceIn(0.35f, 1f)
                            outSideGain = 1f + s * (width - 1f) * 0.65f
                        }
                        else -> {
                            val bandAggression = when {
                                binIsLowBody[k] -> lowMidCut
                                binIsSibilance[k] -> sibCut
                                else -> 1.0f
                            }
                            // Deep -48 dB center cancellation on vocal bins + gentle off-center bleed clean
                            val cut = (s * vocalMask * bandAggression * 1.08f).coerceIn(0f, 0.996f)
                            outMidGain = 1f - cut

                            // Stereo Vocal Reverb & Double Cleaner:
                            // Gently ducks diffuse vocal reverb ONLY in bins where vocalMask is strongly active
                            val reverbDuck = if (vocalMask > 0.52f && !binIsSubBass[k]) {
                                val excess = ((vocalMask - 0.52f) / 0.48f).coerceIn(0f, 1f)
                                1f - (excess * reverbCleanDepth * s * 0.30f)
                            } else {
                                1f
                            }
                            // Compensate stereo instrument presence cleanly outside vocal peaks
                            val sideComp = 1f + s * (width - 1f) * (1.18f - vocalMask * 0.35f)
                            outSideGain = (sideComp * reverbDuck).coerceIn(0.65f, 1.55f)
                        }
                    }
                    if (binIsCoreVocal[k]) {
                        coreGainSum += outMidGain
                        coreGainCount++
                    }
                }

                KaraokeEngineMode.GUIDE_VOCAL -> {
                    if (binIsSubBass[k]) {
                        outMidGain = 1f + s * 0.08f
                        outSideGain = 1f
                    } else {
                        val cut = (s * vocalMask * 0.72f).coerceIn(0f, 0.74f)
                        outMidGain = 1f - cut
                        outSideGain = 1f + s * 0.16f
                    }
                    if (binIsCoreVocal[k]) {
                        coreGainSum += outMidGain
                        coreGainCount++
                    }
                }

                KaraokeEngineMode.DUET_BALANCE -> {
                    if (binIsSubBass[k]) {
                        outMidGain = 1f + s * 0.05f
                        outSideGain = 1f
                    } else {
                        val cut = (s * vocalMask * 0.48f).coerceIn(0f, 0.50f)
                        outMidGain = 1f - cut
                        outSideGain = 1f + s * 0.10f
                    }
                    if (binIsCoreVocal[k]) {
                        coreGainSum += outMidGain
                        coreGainCount++
                    }
                }

                KaraokeEngineMode.VOCAL_ISOLATE -> {
                    if (binIsSubBass[k]) {
                        outMidGain = (1f - s * 0.94f).coerceIn(0.04f, 1f)
                        outSideGain = (1f - s * 0.96f).coerceIn(0.03f, 1f)
                    } else {
                        // Extract pure coherent lead vocal while muting stereo instruments
                        outMidGain = (0.04f + vocalMask * 1.18f).coerceIn(0.03f, 1.25f)
                        outSideGain = (1f - s * 0.96f).coerceIn(0.02f, 1f)
                    }
                    if (binIsCoreVocal[k]) {
                        coreGainSum += outSideGain
                        coreGainCount++
                    }
                }
            }

            // Reconstruct phase-coherent L & R complex spectra
            val nMr = mr * outMidGain; val nMi = mi * outMidGain
            val nSr = sr * outSideGain; val nSi = si * outSideGain

            val outLR = nMr + nSr; val outLI = nMi + nSi
            val outRR = nMr - nSr; val outRI = nMi - nSi

            fftLR[k] = outLR; fftLI[k] = outLI
            fftRR[k] = outRR; fftRI[k] = outRI

            // Mirror conjugate symmetry for exact real-valued inverse FFT
            if (k > 0 && k < FFT_SIZE / 2) {
                val mirror = FFT_SIZE - k
                fftLR[mirror] = outLR; fftLI[mirror] = -outLI
                fftRR[mirror] = outRR; fftRI[mirror] = -outRI
            }
        }

        // Enforce strictly real DC & Nyquist bins
        fftLI[0] = 0f; fftRI[0] = 0f
        fftLI[FFT_SIZE / 2] = 0f; fftRI[FFT_SIZE / 2] = 0f

        // 6. Inverse 2048-point FFT
        fftInPlace(fftLR, fftLI, inverse = true)
        fftInPlace(fftRR, fftRI, inverse = true)

        // 7. Apply sqrt-Hann synthesis window + COLA normalization & Overlap-Add
        for (n in 0 until FFT_SIZE) {
            val scale = sqrtHann[n] * COLA_NORM
            olaL[n] += fftLR[n] * scale
            olaR[n] += fftRR[n] * scale
        }

        // 8. Emit finalized HOP_SIZE samples & advance overlap-add buffer
        System.arraycopy(olaL, 0, readyL, 0, HOP_SIZE)
        System.arraycopy(olaR, 0, readyR, 0, HOP_SIZE)
        System.arraycopy(olaL, HOP_SIZE, olaL, 0, FFT_SIZE - HOP_SIZE)
        System.arraycopy(olaR, HOP_SIZE, olaR, 0, FFT_SIZE - HOP_SIZE)
        olaL.fill(0f, FFT_SIZE - HOP_SIZE, FFT_SIZE)
        olaR.fill(0f, FFT_SIZE - HOP_SIZE, FFT_SIZE)

        if (corrCount > 0) lastFrameCorr = (corrSum / corrCount).coerceIn(0f, 1f)
        if (coreGainCount > 0) lastFrameSuppressionGain = (coreGainSum / coreGainCount).coerceIn(0.002f, 1f)
        lastFrameTransientGuard = (transSum / HALF_BINS * 8f).coerceIn(0f, 1f)
    }

    /**
     * Zero-allocation in-place iterative Cooley-Tukey Radix-2 FFT / IFFT.
     */
    private fun fftInPlace(real: FloatArray, imag: FloatArray, inverse: Boolean) {
        for (i in 0 until FFT_SIZE) {
            val j = bitRev[i]
            if (i < j) {
                val tr = real[i]; real[i] = real[j]; real[j] = tr
                val ti = imag[i]; imag[i] = imag[j]; imag[j] = ti
            }
        }

        var halfLen = 1
        var step = FFT_SIZE / 2
        val sign = if (inverse) -1f else 1f

        while (halfLen < FFT_SIZE) {
            val fullLen = halfLen shl 1
            var i = 0
            while (i < FFT_SIZE) {
                var twIdx = 0
                for (k in 0 until halfLen) {
                    val wr = cosTable[twIdx]
                    val wi = sinTable[twIdx] * sign
                    val uIdx = i + k
                    val vIdx = uIdx + halfLen

                    val vr = real[vIdx]
                    val vi = imag[vIdx]
                    val tr = vr * wr - vi * wi
                    val ti = vr * wi + vi * wr

                    real[vIdx] = real[uIdx] - tr
                    imag[vIdx] = imag[uIdx] - ti
                    real[uIdx] += tr
                    imag[uIdx] += ti

                    twIdx += step
                }
                i += fullLen
            }
            halfLen = fullLen
            step = step ushr 1
        }

        if (inverse) {
            val invN = 1f / FFT_SIZE.toFloat()
            for (i in 0 until FFT_SIZE) {
                real[i] *= invN
                imag[i] *= invN
            }
        }
    }

    private fun smoothStep(edge0: Float, edge1: Float, x: Float): Float {
        val t = ((x - edge0) / (edge1 - edge0).coerceAtLeast(1e-4f)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private fun softLimit(x: Float): Float {
        if (x in -0.88f..0.88f) return x
        val sign = if (x >= 0f) 1f else -1f
        val excess = abs(x) - 0.88f
        val limited = 0.88f + 0.10f * tanh((excess / 0.10f).toDouble()).toFloat()
        return (sign * limited).coerceIn(-0.985f, 0.985f)
    }

    private fun rebuildBinFrequencyTable(sr: Float, cfg: KaraokeDspConfig, force: Boolean) {
        val subHz = cfg.subCrossoverHz.coerceIn(85f, 190f)
        val lowMidHz = cfg.lowMidCrossoverHz.coerceIn(250f, 520f)
        val vocalHighHz = cfg.vocalHighCrossoverHz.coerceIn(2800f, 5500f)
        val airHz = cfg.airCrossoverHz.coerceIn(7200f, 13000f)
        val key = "${sr.toInt()}_${subHz.toInt()}_${lowMidHz.toInt()}_${vocalHighHz.toInt()}_${airHz.toInt()}"
        if (!force && key == appliedFreqKey) return
        appliedFreqKey = key

        val binHz = sr / FFT_SIZE.toFloat()
        for (k in 0 until HALF_BINS) {
            val f = k * binHz
            binIsSubBass[k] = f < subHz
            binIsLowBody[k] = f >= subHz && f < lowMidHz
            binIsCoreVocal[k] = f >= lowMidHz && f < vocalHighHz
            binIsSibilance[k] = f >= vocalHighHz && f < airHz
            binIsAir[k] = f >= airHz

            binVocalWeight[k] = when {
                f < subHz -> 0f
                f < subHz + 75f -> smoothStep(subHz, subHz + 75f, f) * 0.92f
                f < vocalHighHz -> 1.0f
                f < airHz -> 0.96f - 0.10f * ((f - vocalHighHz) / (airHz - vocalHighHz).coerceAtLeast(1f))
                f < airHz + 1800f -> 0.86f * (1f - smoothStep(airHz, airHz + 1800f, f))
                else -> 0f
            }
        }
    }

    override fun onFlush() {
        resetStftState()
    }

    override fun onReset() {
        resetStftState()
        smoothedStrength = 0f
        smoothedMakeup = 1f
    }

    private fun resetStftState() {
        inBufL.fill(0f)
        inBufR.fill(0f)
        olaL.fill(0f)
        olaR.fill(0f)
        readyL.fill(0f)
        readyR.fill(0f)
        dryDelayL.fill(0f)
        dryDelayR.fill(0f)
        tempVocalMask.fill(0f)
        prevBinPower.fill(0f)
        hopPos = 0
        dryDelayIdx = 0
        warmthShelfL.reset()
        warmthShelfR.reset()
        airShelfL.reset()
        airShelfR.reset()
        dcBlockerL.reset()
        dcBlockerR.reset()
        preRmsEnv = 1e-4f
        postRmsEnv = 1e-4f
    }
}
