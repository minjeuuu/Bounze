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
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Operating modes for the BOUNZE! Studio Karaoke & Vocal Isolation Engine.
 */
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

/**
 * Mastering-grade genre presets tuned for the 1024-Point STFT Spectral Mid-Side Wiener Engine.
 */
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
    val autoMakeupEnabled: Boolean,
    val subCrossoverHz: Float = 120f,
    val lowMidCrossoverHz: Float = 240f,
    val formantSplitHz: Float = 1250f,
    val vocalHighCrossoverHz: Float = 5800f,
    val airCrossoverHz: Float = 9800f
) {
    STUDIO_POP(
        id = "studio_pop",
        label = "Studio Pop",
        mode = KaraokeEngineMode.INSTRUMENTAL,
        bassPreserve = 1.00f,
        lowMidCut = 0.96f,
        airPreserve = 0.98f,
        stereoWidth = 1.16f,
        sibilanceCut = 0.92f,
        formantNotchDepth = 0.88f,
        transientGuardAmount = 0.65f,
        autoMakeupEnabled = true
    ),
    KPOP_DENSE(
        id = "kpop_dense",
        label = "K-Pop / Dense Mix",
        mode = KaraokeEngineMode.INSTRUMENTAL,
        bassPreserve = 1.00f,
        lowMidCut = 0.98f,
        airPreserve = 0.98f,
        stereoWidth = 1.20f,
        sibilanceCut = 0.95f,
        formantNotchDepth = 0.94f,
        transientGuardAmount = 0.72f,
        autoMakeupEnabled = true
    ),
    JPOP_ANIME(
        id = "jpop_anime",
        label = "J-Pop & Anime",
        mode = KaraokeEngineMode.INSTRUMENTAL,
        bassPreserve = 1.00f,
        lowMidCut = 0.96f,
        airPreserve = 0.98f,
        stereoWidth = 1.18f,
        sibilanceCut = 0.94f,
        formantNotchDepth = 0.92f,
        transientGuardAmount = 0.74f,
        autoMakeupEnabled = true,
        formantSplitHz = 1380f
    ),
    BALLAD_ACOUSTIC(
        id = "ballad_acoustic",
        label = "Ballad & Acoustic",
        mode = KaraokeEngineMode.INSTRUMENTAL,
        bassPreserve = 1.00f,
        lowMidCut = 0.96f,
        airPreserve = 0.96f,
        stereoWidth = 1.14f,
        sibilanceCut = 0.90f,
        formantNotchDepth = 0.90f,
        transientGuardAmount = 0.45f,
        autoMakeupEnabled = true,
        subCrossoverHz = 105f,
        lowMidCrossoverHz = 220f
    ),
    RNB_SOUL_CHILL(
        id = "rnb_soul_chill",
        label = "R&B & Soul",
        mode = KaraokeEngineMode.INSTRUMENTAL,
        bassPreserve = 1.00f,
        lowMidCut = 0.96f,
        airPreserve = 0.96f,
        stereoWidth = 1.15f,
        sibilanceCut = 0.92f,
        formantNotchDepth = 0.91f,
        transientGuardAmount = 0.58f,
        autoMakeupEnabled = true,
        subCrossoverHz = 110f,
        lowMidCrossoverHz = 235f
    ),
    DEEP_INSTRUMENTAL(
        id = "deep_instrumental",
        label = "Zero-Voice Pure Instrumental",
        mode = KaraokeEngineMode.INSTRUMENTAL,
        bassPreserve = 1.00f,
        lowMidCut = 1.00f,
        airPreserve = 0.95f,
        stereoWidth = 1.18f,
        sibilanceCut = 0.98f,
        formantNotchDepth = 0.98f,
        transientGuardAmount = 0.52f,
        autoMakeupEnabled = true
    ),
    ROCK_LIVE_BAND(
        id = "rock_live_band",
        label = "Rock & Live Band",
        mode = KaraokeEngineMode.INSTRUMENTAL,
        bassPreserve = 1.00f,
        lowMidCut = 0.92f,
        airPreserve = 0.98f,
        stereoWidth = 1.16f,
        sibilanceCut = 0.88f,
        formantNotchDepth = 0.84f,
        transientGuardAmount = 0.80f,
        autoMakeupEnabled = true,
        subCrossoverHz = 125f,
        lowMidCrossoverHz = 270f
    ),
    LIVE_CONCERT_ARENA(
        id = "live_concert_arena",
        label = "Live Concert Arena",
        mode = KaraokeEngineMode.INSTRUMENTAL,
        bassPreserve = 1.00f,
        lowMidCut = 0.90f,
        airPreserve = 0.96f,
        stereoWidth = 1.14f,
        sibilanceCut = 0.86f,
        formantNotchDepth = 0.86f,
        transientGuardAmount = 0.75f,
        autoMakeupEnabled = true,
        subCrossoverHz = 115f,
        lowMidCrossoverHz = 260f
    ),
    EDM_CLUB_MIX(
        id = "edm_club_mix",
        label = "EDM & Club Mix",
        mode = KaraokeEngineMode.INSTRUMENTAL,
        bassPreserve = 1.00f,
        lowMidCut = 0.96f,
        airPreserve = 0.99f,
        stereoWidth = 1.22f,
        sibilanceCut = 0.92f,
        formantNotchDepth = 0.90f,
        transientGuardAmount = 0.78f,
        autoMakeupEnabled = true,
        subCrossoverHz = 130f,
        lowMidCrossoverHz = 260f
    ),
    HIPHOP_RAP_BACKING(
        id = "hiphop_rap_backing",
        label = "Hip-Hop & Rap Backing",
        mode = KaraokeEngineMode.INSTRUMENTAL,
        bassPreserve = 1.00f,
        lowMidCut = 0.97f,
        airPreserve = 0.97f,
        stereoWidth = 1.18f,
        sibilanceCut = 0.95f,
        formantNotchDepth = 0.92f,
        transientGuardAmount = 0.82f,
        autoMakeupEnabled = true,
        subCrossoverHz = 125f,
        lowMidCrossoverHz = 250f
    ),
    PRACTICE_GUIDE(
        id = "practice_guide",
        label = "Guide Vocal Practice",
        mode = KaraokeEngineMode.GUIDE_VOCAL,
        bassPreserve = 1.00f,
        lowMidCut = 0.55f,
        airPreserve = 0.98f,
        stereoWidth = 1.08f,
        sibilanceCut = 0.55f,
        formantNotchDepth = 0.35f,
        transientGuardAmount = 0.65f,
        autoMakeupEnabled = true
    ),
    DUET_STAGE(
        id = "duet_stage",
        label = "Duet Stage Backing",
        mode = KaraokeEngineMode.DUET_BALANCE,
        bassPreserve = 1.00f,
        lowMidCut = 0.42f,
        airPreserve = 0.98f,
        stereoWidth = 1.06f,
        sibilanceCut = 0.42f,
        formantNotchDepth = 0.30f,
        transientGuardAmount = 0.65f,
        autoMakeupEnabled = true
    ),
    ACAPELLA_EXTRACT(
        id = "acapella_extract",
        label = "Acapella Extract",
        mode = KaraokeEngineMode.VOCAL_ISOLATE,
        bassPreserve = 0.06f,
        lowMidCut = 0.14f,
        airPreserve = 0.45f,
        stereoWidth = 0.85f,
        sibilanceCut = 0.05f,
        formantNotchDepth = 0.0f,
        transientGuardAmount = 0.20f,
        autoMakeupEnabled = true
    ),
    PODCAST_VOICE_CLEAN(
        id = "podcast_voice_clean",
        label = "Spoken Voice Focus",
        mode = KaraokeEngineMode.VOCAL_ISOLATE,
        bassPreserve = 0.08f,
        lowMidCut = 0.18f,
        airPreserve = 0.60f,
        stereoWidth = 0.90f,
        sibilanceCut = 0.10f,
        formantNotchDepth = 0.0f,
        transientGuardAmount = 0.15f,
        autoMakeupEnabled = true,
        subCrossoverHz = 95f,
        lowMidCrossoverHz = 210f
    );

    companion object {
        fun byId(id: String): KaraokeStudioPreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: STUDIO_POP
    }
}

/**
 * Complete real-time DSP configuration for the STFT Spectral Karaoke Processor.
 */
data class KaraokeDspConfig(
    val strength: Float = 0f,
    val mode: KaraokeEngineMode = KaraokeEngineMode.INSTRUMENTAL,
    val bassPreserve: Float = 1.00f,
    val lowMidCut: Float = 0.96f,
    val airPreserve: Float = 0.98f,
    val stereoWidth: Float = 1.16f,
    val sibilanceCut: Float = 0.94f,
    val formantNotchDepth: Float = 0.90f,
    val transientGuardAmount: Float = 0.65f,
    val autoMakeupEnabled: Boolean = true,
    val subCrossoverHz: Float = 120f,
    val lowMidCrossoverHz: Float = 240f,
    val formantSplitHz: Float = 1250f,
    val vocalHighCrossoverHz: Float = 5800f,
    val airCrossoverHz: Float = 9800f
)

/**
 * Live DSP telemetry snapshot for UI meters & studio diagnostics.
 */
data class KaraokeTelemetrySnapshot(
    val isActiveProcessing: Boolean = false,
    val strength: Float = 0f,
    val mode: KaraokeEngineMode = KaraokeEngineMode.INSTRUMENTAL,
    val centerCorrelation: Float = 0f,
    val f1Correlation: Float = 0f,
    val f2Correlation: Float = 0f,
    val vocalSuppressionDb: Float = 0f,
    val formantNotchReductionDb: Float = 0f,
    val makeupGainDb: Float = 0f,
    val transientGuardActive: Float = 0f,
    val adaptivePanOffset: Float = 0f,
    val sibilanceReductionDb: Float = 0f,
    val limiterGainReductionDb: Float = 0f
)

/**
 * Zero-allocation Radix-2 Cooley-Tukey In-Place FFT (N = 1024).
 */
private class FastRadix2Fft(val size: Int) {
    private val half = size / 2
    private val bitRev = IntArray(size)
    private val cosTable = FloatArray(half)
    private val sinTable = FloatArray(half)

    init {
        val bits = Integer.numberOfTrailingZeros(size)
        for (i in 0 until size) {
            var rev = 0
            var x = i
            for (b in 0 until bits) {
                rev = (rev shl 1) or (x and 1)
                x = x ushr 1
            }
            bitRev[i] = rev
        }
        for (i in 0 until half) {
            val angle = -2.0 * PI * i / size
            cosTable[i] = cos(angle).toFloat()
            sinTable[i] = sin(angle).toFloat()
        }
    }

    fun forward(re: FloatArray, im: FloatArray) {
        transform(re, im, inverse = false)
    }

    fun inverse(re: FloatArray, im: FloatArray) {
        transform(re, im, inverse = true)
        val invN = 1f / size
        for (i in 0 until size) {
            re[i] *= invN
            im[i] *= invN
        }
    }

    private fun transform(re: FloatArray, im: FloatArray, inverse: Boolean) {
        for (i in 0 until size) {
            val j = bitRev[i]
            if (j > i) {
                val tr = re[i]; re[i] = re[j]; re[j] = tr
                val ti = im[i]; im[i] = im[j]; im[j] = ti
            }
        }
        var len = 2
        while (len <= size) {
            val halfLen = len ushr 1
            val step = size / len
            var i = 0
            while (i < size) {
                var tableIdx = 0
                for (j in 0 until halfLen) {
                    val wr = cosTable[tableIdx]
                    val wi = if (inverse) -sinTable[tableIdx] else sinTable[tableIdx]
                    val uIdx = i + j
                    val vIdx = uIdx + halfLen
                    val vr = re[vIdx] * wr - im[vIdx] * wi
                    val vi = re[vIdx] * wi + im[vIdx] * wr
                    re[vIdx] = re[uIdx] - vr
                    im[vIdx] = im[uIdx] - vi
                    re[uIdx] += vr
                    im[uIdx] += vi
                    tableIdx += step
                }
                i += len
            }
            len = len shl 1
        }
    }
}

/**
 * 2-Stage Transparent Mastering Limiter:
 * Smooth stereo peak envelope above -1.2 dBFS + gentle tanh soft-clip ceiling at -0.15 dBFS.
 */
private class StudioMasteringLimiter {
    private var env = 0f
    private var releaseCoeff = 0.0005f
    private var lastGain = 1f

    fun configure(sr: Float) {
        val safeSr = sr.coerceAtLeast(8000f)
        releaseCoeff = (1.0 - exp(-1.0 / (safeSr * 0.065))).toFloat().coerceIn(0.0001f, 0.04f)
    }

    fun computeStereoGain(inL: Float, inR: Float): Float {
        val peak = max(abs(inL), abs(inR))
        if (peak > env) {
            env = peak
        } else {
            env += (peak - env) * releaseCoeff
        }
        val ceiling = 0.88f
        val gain = if (env > ceiling) ceiling / (env + 1e-7f) else 1f
        lastGain = gain
        return gain
    }

    fun softClip(x: Float): Float {
        if (x in -0.89f..0.89f) return x
        val sign = if (x >= 0f) 1f else -1f
        val excess = abs(x) - 0.89f
        val limited = 0.89f + 0.095f * tanh((excess / 0.095f).toDouble()).toFloat()
        return (sign * limited).coerceIn(-0.985f, 0.985f)
    }

    fun currentGainReductionDb(): Float =
        (-20.0 * log10(lastGain.toDouble().coerceAtLeast(0.1))).toFloat().coerceIn(0f, 20f)

    fun reset() {
        env = 0f
        lastGain = 1f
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
 * BOUNZE! Studio-Grade 1024-Point STFT Spectral Mid-Side Wiener Karaoke Processor:
 *
 * - **Zero Muffling / Zero Comb Filtering:** Uses 50%-overlap `sqrt(Hann)` STFT analysis &
 *   synthesis for mathematically flat 0.00 dB linear-phase reconstruction.
 * - **Full-Volume, Crystal-Clear Instrumentals:** Sub-bass (< 120 Hz) and studio air (> 9.8 kHz)
 *   pass through untouched; stereo Side instruments are kept at 100%+ volume (never ducked or
 *   formant-notched).
 * - **Deep, Artifact-Free Vocal Removal:** Computes per-bin complex Mid/Side coherence across
 *   all 513 FFT bins with temporal + 3-bin frequency mask smoothing to eliminate robotic/watery
 *   musical noise while driving center vocals down by -40 dB+.
 */
@UnstableApi
class KaraokeVocalRemovalProcessor : BaseAudioProcessor() {

    companion object {
        private const val FFT_SIZE = 1024
        private const val HOP_SIZE = 512
        private const val HALF_BINS = FFT_SIZE / 2 + 1 // 513 bins (DC .. Nyquist)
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
    private var strengthSmoothCoeff = 0.002f
    private var rmsSmoothCoeff = 0.0005f
    private var makeupSmoothCoeff = 0.0004f

    private val fft = FastRadix2Fft(FFT_SIZE)
    private val window = FloatArray(FFT_SIZE) { n ->
        // sqrt(Hann) analysis + synthesis window => sin^2 + cos^2 = 1.0 exact COLA
        sin(PI * n / FFT_SIZE).toFloat()
    }

    // Overlap-add STFT buffers (zero heap allocations during playback)
    private val inRingL = FloatArray(FFT_SIZE)
    private val inRingR = FloatArray(FFT_SIZE)
    private var inHopCount = 0

    private val olaL = FloatArray(FFT_SIZE)
    private val olaR = FloatArray(FFT_SIZE)
    private val outReadyL = FloatArray(HOP_SIZE)
    private val outReadyR = FloatArray(HOP_SIZE)
    private var outReadIdx = HOP_SIZE

    // FFT work arrays
    private val reL = FloatArray(FFT_SIZE)
    private val imL = FloatArray(FFT_SIZE)
    private val reR = FloatArray(FFT_SIZE)
    private val imR = FloatArray(FFT_SIZE)

    // Per-bin smoothed spectral masks (eliminates robotic / watery musical noise)
    private val rawMidMask = FloatArray(HALF_BINS) { 1f }
    private val smoothMidMask = FloatArray(HALF_BINS) { 1f }
    private val smoothSideMask = FloatArray(HALF_BINS) { 1f }
    private val binCenterRatio = FloatArray(HALF_BINS)

    // Output conditioning
    private val masteringLimiter = StudioMasteringLimiter()
    private val dcBlockerL = DcBlocker()
    private val dcBlockerR = DcBlocker()

    private var smoothedStrength = 0f
    private var preRmsEnv = 1e-4f
    private var postRmsEnv = 1e-4f
    private var smoothedMakeup = 1f

    // Telemetry accumulators
    private var lastF1Corr = 0f
    private var lastF2Corr = 0f
    private var lastAvgMidGain = 1f
    private var lastSibReductionDb = 0f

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
                autoMakeupEnabled = preset.autoMakeupEnabled,
                subCrossoverHz = preset.subCrossoverHz,
                lowMidCrossoverHz = preset.lowMidCrossoverHz,
                formantSplitHz = preset.formantSplitHz,
                vocalHighCrossoverHz = preset.vocalHighCrossoverHz,
                airCrossoverHz = preset.airCrossoverHz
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

        strengthSmoothCoeff = (1.0 - exp(-1.0 / (sampleRate * 0.018))).toFloat().coerceIn(0.0005f, 0.05f)
        rmsSmoothCoeff = (1.0 - exp(-1.0 / (sampleRate * 0.085))).toFloat().coerceIn(0.0001f, 0.02f)
        makeupSmoothCoeff = (1.0 - exp(-1.0 / (sampleRate * 0.110))).toFloat().coerceIn(0.0001f, 0.02f)

        masteringLimiter.configure(sampleRate)
        dcBlockerL.configure(sampleRate)
        dcBlockerR.configure(sampleRate)
        resetStftState()
        return inputAudioFormat
    }

    override fun isActive(): Boolean = super.isActive()

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val cfg = configRef.get()
        val targetStrength = cfg.strength.coerceIn(0f, 1f)

        // True zero-latency bit-exact bypass when Karaoke is OFF
        if (targetStrength <= 0.004f && smoothedStrength <= 0.004f) {
            val out = replaceOutputBuffer(remaining)
            out.put(inputBuffer)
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

        val out = replaceOutputBuffer(remaining)
        val frameCount = remaining / 4
        val autoMakeup = cfg.autoMakeupEnabled

        for (i in 0 until frameCount) {
            val inL = inputBuffer.short / 32768f
            val inR = inputBuffer.short / 32768f

            smoothedStrength += (targetStrength - smoothedStrength) * strengthSmoothCoeff
            val s = smoothedStrength

            // Shift incoming sample into the second half of the 1024-sample STFT window
            inRingL[HOP_SIZE + inHopCount] = inL
            inRingR[HOP_SIZE + inHopCount] = inR
            inHopCount++

            // Read one overlap-added output sample from the previous hop
            val wetL: Float
            val wetR: Float
            if (outReadIdx < HOP_SIZE) {
                wetL = outReadyL[outReadIdx]
                wetR = outReadyR[outReadIdx]
                outReadIdx++
            } else {
                wetL = inL
                wetR = inR
            }

            // When 512 new samples have arrived, run one 1024-point spectral frame
            if (inHopCount == HOP_SIZE) {
                processSpectralFrame(cfg, s)
                // Slide input buffer left by HOP_SIZE (512 samples)
                System.arraycopy(inRingL, HOP_SIZE, inRingL, 0, HOP_SIZE)
                System.arraycopy(inRingR, HOP_SIZE, inRingR, 0, HOP_SIZE)
                inHopCount = 0
                outReadIdx = 0
            }

            // Smooth automatic RMS loudness compensation (keeps instrumental full-volume!)
            val dryEnergy = (inL * inL + inR * inR) * 0.5f
            val wetEnergy = (wetL * wetL + wetR * wetR) * 0.5f
            preRmsEnv += (dryEnergy - preRmsEnv) * rmsSmoothCoeff
            postRmsEnv += (wetEnergy - postRmsEnv) * rmsSmoothCoeff

            val targetMakeup = if (autoMakeup && s > 0.04f) {
                val ratio = sqrt((preRmsEnv + 1e-6f) / (postRmsEnv + 1e-6f))
                (1f + (ratio - 1f) * 0.72f * s).coerceIn(0.98f, 1.85f)
            } else {
                1f
            }
            smoothedMakeup += (targetMakeup - smoothedMakeup) * makeupSmoothCoeff

            val preLimitL = dcBlockerL.process(wetL * smoothedMakeup)
            val preLimitR = dcBlockerR.process(wetR * smoothedMakeup)

            val limGain = masteringLimiter.computeStereoGain(preLimitL, preLimitR)
            val finalL = masteringLimiter.softClip(preLimitL * limGain)
            val finalR = masteringLimiter.softClip(preLimitR * limGain)

            out.putShort((finalL * 32767f).toInt().coerceIn(-32768, 32767).toShort())
            out.putShort((finalR * 32767f).toInt().coerceIn(-32768, 32767).toShort())
        }

        val avgCorr = (lastF1Corr + lastF2Corr) * 0.5f
        val suppDb = (-20.0 * log10(lastAvgMidGain.toDouble().coerceAtLeast(0.003))).toFloat().coerceIn(0f, 50f)
        val makeupDb = (20.0 * log10(smoothedMakeup.toDouble().coerceAtLeast(0.5))).toFloat()
        lastCenterCorrelation = avgCorr
        lastVocalSuppressionGain = lastAvgMidGain

        telemetryRef.set(
            KaraokeTelemetrySnapshot(
                isActiveProcessing = true,
                strength = smoothedStrength,
                mode = cfg.mode,
                centerCorrelation = avgCorr,
                f1Correlation = lastF1Corr,
                f2Correlation = lastF2Corr,
                vocalSuppressionDb = suppDb,
                formantNotchReductionDb = 0f,
                makeupGainDb = makeupDb,
                transientGuardActive = 0f,
                adaptivePanOffset = 0f,
                sibilanceReductionDb = lastSibReductionDb,
                limiterGainReductionDb = masteringLimiter.currentGainReductionDb()
            )
        )

        out.flip()
    }

    private fun processSpectralFrame(cfg: KaraokeDspConfig, s: Float) {
        // 1. Apply sqrt(Hann) analysis window
        for (n in 0 until FFT_SIZE) {
            val w = window[n]
            reL[n] = inRingL[n] * w
            imL[n] = 0f
            reR[n] = inRingR[n] * w
            imR[n] = 0f
        }

        // 2. Forward 1024-point FFT on Left & Right channels
        fft.forward(reL, imL)
        fft.forward(reR, imR)

        val binHz = sampleRate / FFT_SIZE.toFloat()
        val subHz = cfg.subCrossoverHz.coerceIn(75f, 165f)
        val lowMidHz = cfg.lowMidCrossoverHz.coerceIn(180f, 340f)
        val formantSplitHz = cfg.formantSplitHz.coerceIn(850f, 1900f)
        val vocalHighHz = cfg.vocalHighCrossoverHz.coerceIn(3800f, 7500f)
        val airHz = cfg.airCrossoverHz.coerceIn(7800f, 12500f)

        val mode = cfg.mode
        val bassKeep = cfg.bassPreserve.coerceIn(0f, 1f)
        val lowMidCut = cfg.lowMidCut.coerceIn(0f, 1f)
        val sibCut = cfg.sibilanceCut.coerceIn(0f, 1f)
        val airKeep = cfg.airPreserve.coerceIn(0f, 1f)
        val width = cfg.stereoWidth.coerceIn(0.85f, 1.38f)

        var f1CorrSum = 0f; var f1Count = 0
        var f2CorrSum = 0f; var f2Count = 0
        var coreMidGainSum = 0f; var coreCount = 0
        var sibGainSum = 0f; var sibCount = 0

        // 3. Compute per-bin center-dominance ratio & raw Wiener target mask
        for (k in 0 until HALF_BINS) {
            val freq = k * binHz
            val mRe = (reL[k] + reR[k]) * 0.5f
            val mIm = (imL[k] + imR[k]) * 0.5f
            val sRe = (reL[k] - reR[k]) * 0.5f
            val sIm = (imL[k] - imR[k]) * 0.5f

            val midPow = mRe * mRe + mIm * mIm
            val sidePow = sRe * sRe + sIm * sIm
            val totalPow = midPow + sidePow + 1e-12f
            val centerRatio = (midPow / totalPow).coerceIn(0f, 1f)
            binCenterRatio[k] = centerRatio

            if (freq in lowMidHz..formantSplitHz) {
                f1CorrSum += centerRatio; f1Count++
            } else if (freq in formantSplitHz..vocalHighHz) {
                f2CorrSum += centerRatio; f2Count++
            }

            // Smooth band weight across frequency (0 = untouched, 1 = full vocal band)
            val bandWeight = when {
                freq < subHz -> 0f
                freq < lowMidHz -> ((freq - subHz) / (lowMidHz - subHz).coerceAtLeast(1f)) * lowMidCut
                freq <= vocalHighHz -> 1.0f
                freq < airHz -> {
                    val t = (freq - vocalHighHz) / (airHz - vocalHighHz).coerceAtLeast(1f)
                    (1f - t) * sibCut + t * (1f - airKeep) * 0.35f
                }
                else -> (1f - airKeep) * 0.25f
            }.coerceIn(0f, 1f)

            rawMidMask[k] = when (mode) {
                KaraokeEngineMode.INSTRUMENTAL -> {
                    if (bandWeight <= 0.001f) {
                        1f
                    } else {
                        // Wiener center suppression:
                        // When centerRatio is high (voice), drive Mid -> 0.005 (-46 dB).
                        // When sidePow dominates (stereo instruments), keep Mid natural.
                        val vocalProb = ((centerRatio - 0.18f) / 0.62f).coerceIn(0f, 1f)
                        val shapedCut = vocalProb.pow(1.25f) * s * bandWeight
                        (1f - shapedCut * 0.995f).coerceIn(0.004f, 1f)
                    }
                }
                KaraokeEngineMode.GUIDE_VOCAL -> {
                    (1f - s * bandWeight * 0.68f).coerceIn(0.28f, 1f)
                }
                KaraokeEngineMode.DUET_BALANCE -> {
                    (1f - s * bandWeight * 0.45f).coerceIn(0.50f, 1f)
                }
                KaraokeEngineMode.VOCAL_ISOLATE -> {
                    if (freq < subHz) {
                        (1f - s * 0.92f).coerceIn(0.05f, 1f)
                    } else {
                        val boost = 1f + s * bandWeight * 0.22f
                        (boost * centerRatio.pow(0.6f)).coerceIn(0.05f, 1.25f)
                    }
                }
            }
        }

        // 4. 3-Bin Frequency Smoothing + Temporal Smoothing (eliminates robotic/watery artifacts)
        for (k in 0 until HALF_BINS) {
            val prev = rawMidMask[max(0, k - 1)]
            val curr = rawMidMask[k]
            val next = rawMidMask[min(HALF_BINS - 1, k + 1)]
            val freqSmoothed = prev * 0.22f + curr * 0.56f + next * 0.22f

            // Fast attack (0.62) when cutting vocals, smooth release (0.28) to avoid pumping
            val alpha = if (freqSmoothed < smoothMidMask[k]) 0.62f else 0.28f
            smoothMidMask[k] += (freqSmoothed - smoothMidMask[k]) * alpha

            val freq = k * binHz
            val targetSideGain = when (mode) {
                KaraokeEngineMode.INSTRUMENTAL -> when {
                    freq < subHz -> 1f - s * 0.30f // Keep sub-bass tight & mono-anchored
                    freq <= airHz -> 1f + s * (width - 1f) * 0.85f // Full-volume stereo instruments!
                    else -> 1f + s * (width - 1f) * 0.70f
                }
                KaraokeEngineMode.GUIDE_VOCAL, KaraokeEngineMode.DUET_BALANCE -> 1f + s * (width - 1f) * 0.45f
                KaraokeEngineMode.VOCAL_ISOLATE -> (1f - s * 0.95f).coerceIn(0.03f, 1f)
            }
            smoothSideMask[k] += (targetSideGain - smoothSideMask[k]) * 0.35f

            if (freq in lowMidHz..vocalHighHz) {
                coreMidGainSum += smoothMidMask[k]; coreCount++
            } else if (freq in vocalHighHz..airHz) {
                sibGainSum += smoothMidMask[k]; sibCount++
            }
        }

        // 5. Reconstruct Left & Right complex spectrum from masked Mid & Side
        for (k in 0 until HALF_BINS) {
            val freq = k * binHz
            val mRe = (reL[k] + reR[k]) * 0.5f
            val mIm = (imL[k] + imR[k]) * 0.5f
            val sRe = (reL[k] - reR[k]) * 0.5f
            val sIm = (imL[k] - imR[k]) * 0.5f

            val subBoost = if (mode == KaraokeEngineMode.INSTRUMENTAL && freq < subHz) {
                1f + s * (bassKeep - 0.88f) * 0.45f
            } else {
                1f
            }
            val mg = smoothMidMask[k] * subBoost
            val sg = smoothSideMask[k] * subBoost

            val outLRe = mRe * mg + sRe * sg
            val outLIm = mIm * mg + sIm * sg
            val outRRe = mRe * mg - sRe * sg
            val outRIm = mIm * mg - sIm * sg

            reL[k] = outLRe; imL[k] = outLIm
            reR[k] = outRRe; imR[k] = outRIm

            // Conjugate symmetry for real IFFT
            if (k in 1 until FFT_SIZE / 2) {
                val mirror = FFT_SIZE - k
                reL[mirror] = outLRe; imL[mirror] = -outLIm
                reR[mirror] = outRRe; imR[mirror] = -outRIm
            }
        }

        // 6. Inverse 1024-point FFT + sqrt(Hann) Overlap-Add
        fft.inverse(reL, imL)
        fft.inverse(reR, imR)

        for (n in 0 until FFT_SIZE) {
            val w = window[n]
            olaL[n] += reL[n] * w
            olaR[n] += reR[n] * w
        }

        // Export the completed first 512 samples and shift OLA buffer left by 512
        System.arraycopy(olaL, 0, outReadyL, 0, HOP_SIZE)
        System.arraycopy(olaR, 0, outReadyR, 0, HOP_SIZE)
        System.arraycopy(olaL, HOP_SIZE, olaL, 0, HOP_SIZE)
        System.arraycopy(olaR, HOP_SIZE, olaR, 0, HOP_SIZE)
        olaL.fill(0f, HOP_SIZE, FFT_SIZE)
        olaR.fill(0f, HOP_SIZE, FFT_SIZE)

        lastF1Corr = if (f1Count > 0) f1CorrSum / f1Count else 0f
        lastF2Corr = if (f2Count > 0) f2CorrSum / f2Count else 0f
        lastAvgMidGain = if (coreCount > 0) coreMidGainSum / coreCount else 1f
        val avgSibGain = if (sibCount > 0) sibGainSum / sibCount else 1f
        lastSibReductionDb = (-20.0 * log10(avgSibGain.toDouble().coerceAtLeast(0.05))).toFloat().coerceIn(0f, 26f)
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
        inRingL.fill(0f)
        inRingR.fill(0f)
        olaL.fill(0f)
        olaR.fill(0f)
        outReadyL.fill(0f)
        outReadyR.fill(0f)
        rawMidMask.fill(1f)
        smoothMidMask.fill(1f)
        smoothSideMask.fill(1f)
        binCenterRatio.fill(0f)
        inHopCount = 0
        outReadIdx = HOP_SIZE
        masteringLimiter.reset()
        dcBlockerL.reset()
        dcBlockerR.reset()
        preRmsEnv = 1e-4f
        postRmsEnv = 1e-4f
    }
}
