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
 * Mastering-grade genre presets tuned for the 6-Band Phase-Aligned LR4 Time-Domain Matrix.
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
    val subCrossoverHz: Float = 115f,
    val lowMidCrossoverHz: Float = 260f,
    val formantSplitHz: Float = 1250f,
    val vocalHighCrossoverHz: Float = 5600f,
    val airCrossoverHz: Float = 10200f
) {
    STUDIO_POP(
        id = "studio_pop",
        label = "Studio Pop",
        mode = KaraokeEngineMode.INSTRUMENTAL,
        bassPreserve = 1.00f,
        lowMidCut = 0.96f,
        airPreserve = 0.95f,
        stereoWidth = 1.18f,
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
        airPreserve = 0.96f,
        stereoWidth = 1.22f,
        sibilanceCut = 0.95f,
        formantNotchDepth = 0.94f,
        transientGuardAmount = 0.72f,
        autoMakeupEnabled = true
    ),
    JPOP_ANIME(
        id = "jpop_anime",
        label = "J-Pop & Anime",
        mode = KaraokeEngineMode.INSTRUMENTAL,
        bassPreserve = 0.99f,
        lowMidCut = 0.95f,
        airPreserve = 0.97f,
        stereoWidth = 1.20f,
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
        bassPreserve = 0.98f,
        lowMidCut = 0.95f,
        airPreserve = 0.94f,
        stereoWidth = 1.14f,
        sibilanceCut = 0.90f,
        formantNotchDepth = 0.90f,
        transientGuardAmount = 0.45f,
        autoMakeupEnabled = true,
        subCrossoverHz = 100f,
        lowMidCrossoverHz = 230f
    ),
    RNB_SOUL_CHILL(
        id = "rnb_soul_chill",
        label = "R&B & Soul",
        mode = KaraokeEngineMode.INSTRUMENTAL,
        bassPreserve = 1.00f,
        lowMidCut = 0.96f,
        airPreserve = 0.94f,
        stereoWidth = 1.16f,
        sibilanceCut = 0.92f,
        formantNotchDepth = 0.91f,
        transientGuardAmount = 0.58f,
        autoMakeupEnabled = true,
        subCrossoverHz = 110f,
        lowMidCrossoverHz = 245f
    ),
    DEEP_INSTRUMENTAL(
        id = "deep_instrumental",
        label = "Zero-Voice Pure Instrumental",
        mode = KaraokeEngineMode.INSTRUMENTAL,
        bassPreserve = 1.00f,
        lowMidCut = 1.00f,
        airPreserve = 0.92f,
        stereoWidth = 1.20f,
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
        airPreserve = 0.96f,
        stereoWidth = 1.18f,
        sibilanceCut = 0.88f,
        formantNotchDepth = 0.84f,
        transientGuardAmount = 0.80f,
        autoMakeupEnabled = true,
        subCrossoverHz = 120f,
        lowMidCrossoverHz = 280f
    ),
    LIVE_CONCERT_ARENA(
        id = "live_concert_arena",
        label = "Live Concert Arena",
        mode = KaraokeEngineMode.INSTRUMENTAL,
        bassPreserve = 1.00f,
        lowMidCut = 0.90f,
        airPreserve = 0.95f,
        stereoWidth = 1.15f,
        sibilanceCut = 0.86f,
        formantNotchDepth = 0.86f,
        transientGuardAmount = 0.75f,
        autoMakeupEnabled = true,
        subCrossoverHz = 115f,
        lowMidCrossoverHz = 270f
    ),
    EDM_CLUB_MIX(
        id = "edm_club_mix",
        label = "EDM & Club Mix",
        mode = KaraokeEngineMode.INSTRUMENTAL,
        bassPreserve = 1.00f,
        lowMidCut = 0.96f,
        airPreserve = 0.98f,
        stereoWidth = 1.24f,
        sibilanceCut = 0.92f,
        formantNotchDepth = 0.90f,
        transientGuardAmount = 0.78f,
        autoMakeupEnabled = true,
        subCrossoverHz = 130f,
        lowMidCrossoverHz = 270f
    ),
    HIPHOP_RAP_BACKING(
        id = "hiphop_rap_backing",
        label = "Hip-Hop & Rap Backing",
        mode = KaraokeEngineMode.INSTRUMENTAL,
        bassPreserve = 1.00f,
        lowMidCut = 0.97f,
        airPreserve = 0.95f,
        stereoWidth = 1.20f,
        sibilanceCut = 0.95f,
        formantNotchDepth = 0.92f,
        transientGuardAmount = 0.82f,
        autoMakeupEnabled = true,
        subCrossoverHz = 125f,
        lowMidCrossoverHz = 260f
    ),
    PRACTICE_GUIDE(
        id = "practice_guide",
        label = "Guide Vocal Practice",
        mode = KaraokeEngineMode.GUIDE_VOCAL,
        bassPreserve = 0.98f,
        lowMidCut = 0.55f,
        airPreserve = 0.95f,
        stereoWidth = 1.10f,
        sibilanceCut = 0.55f,
        formantNotchDepth = 0.35f,
        transientGuardAmount = 0.65f,
        autoMakeupEnabled = true
    ),
    DUET_STAGE(
        id = "duet_stage",
        label = "Duet Stage Backing",
        mode = KaraokeEngineMode.DUET_BALANCE,
        bassPreserve = 0.98f,
        lowMidCut = 0.42f,
        airPreserve = 0.95f,
        stereoWidth = 1.08f,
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
 * Complete real-time DSP configuration for the 6-Band Phase-Aligned Karaoke Processor.
 */
data class KaraokeDspConfig(
    val strength: Float = 0f,
    val mode: KaraokeEngineMode = KaraokeEngineMode.INSTRUMENTAL,
    val bassPreserve: Float = 1.00f,
    val lowMidCut: Float = 0.96f,
    val airPreserve: Float = 0.95f,
    val stereoWidth: Float = 1.18f,
    val sibilanceCut: Float = 0.94f,
    val formantNotchDepth: Float = 0.90f,
    val transientGuardAmount: Float = 0.65f,
    val autoMakeupEnabled: Boolean = true,
    val subCrossoverHz: Float = 115f,
    val lowMidCrossoverHz: Float = 260f,
    val formantSplitHz: Float = 1250f,
    val vocalHighCrossoverHz: Float = 5600f,
    val airCrossoverHz: Float = 10200f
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
 * High-precision Direct-Form II Transposed 2nd-Order Biquad Filter.
 * Zero heap allocations during audio processing.
 */
private class StudioBiquadFilter {
    private var b0 = 1f
    private var b1 = 0f
    private var b2 = 0f
    private var a1 = 0f
    private var a2 = 0f
    private var z1 = 0f
    private var z2 = 0f

    fun setLowPass(sr: Float, freqHz: Float, q: Float = 0.70710678f) {
        val f = freqHz.coerceIn(20f, sr * 0.44f)
        val w0 = (2.0 * PI * f / sr).toFloat()
        val cosW = cos(w0)
        val sinW = sin(w0)
        val alpha = sinW / (2f * q)
        val a0 = 1f + alpha
        b0 = ((1f - cosW) * 0.5f) / a0
        b1 = (1f - cosW) / a0
        b2 = ((1f - cosW) * 0.5f) / a0
        a1 = (-2f * cosW) / a0
        a2 = (1f - alpha) / a0
    }

    fun setHighPass(sr: Float, freqHz: Float, q: Float = 0.70710678f) {
        val f = freqHz.coerceIn(20f, sr * 0.44f)
        val w0 = (2.0 * PI * f / sr).toFloat()
        val cosW = cos(w0)
        val sinW = sin(w0)
        val alpha = sinW / (2f * q)
        val a0 = 1f + alpha
        b0 = ((1f + cosW) * 0.5f) / a0
        b1 = -(1f + cosW) / a0
        b2 = ((1f + cosW) * 0.5f) / a0
        a1 = (-2f * cosW) / a0
        a2 = (1f - alpha) / a0
    }

    fun setAllPass2ndOrder(sr: Float, freqHz: Float, q: Float = 0.70710678f) {
        val f = freqHz.coerceIn(20f, sr * 0.44f)
        val w0 = (2.0 * PI * f / sr).toFloat()
        val cosW = cos(w0)
        val sinW = sin(w0)
        val alpha = sinW / (2f * q)
        val a0 = 1f + alpha
        b0 = (1f - alpha) / a0
        b1 = (-2f * cosW) / a0
        b2 = (1f + alpha) / a0
        a1 = (-2f * cosW) / a0
        a2 = (1f - alpha) / a0
    }

    fun setPeakingEq(sr: Float, freqHz: Float, q: Float, gainDb: Float) {
        val f = freqHz.coerceIn(30f, sr * 0.43f)
        val a = 10.0.pow(gainDb / 40.0).toFloat()
        val w0 = (2.0 * PI * f / sr).toFloat()
        val cosW = cos(w0)
        val sinW = sin(w0)
        val alpha = sinW / (2f * q.coerceIn(0.25f, 12f))
        val a0 = 1f + alpha / a
        b0 = (1f + alpha * a) / a0
        b1 = (-2f * cosW) / a0
        b2 = (1f - alpha * a) / a0
        a1 = (-2f * cosW) / a0
        a2 = (1f - alpha / a) / a0
    }

    fun setLowShelf(sr: Float, freqHz: Float, gainDb: Float) {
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
        val f = freqHz.coerceIn(1500f, sr * 0.43f)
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

/**
 * Stereo 2nd-Order All-Pass Phase Aligner:
 * Matches the exact phase response of a downstream LR4 crossover so summing all 6 bands
 * yields 0.00 dB flat frequency response with zero hollow/muffled comb filtering.
 */
private class StereoAllPassAligner {
    private val apL = StudioBiquadFilter()
    private val apR = StudioBiquadFilter()
    var outL = 0f
    var outR = 0f

    fun configure(sr: Float, freqHz: Float) {
        apL.setAllPass2ndOrder(sr, freqHz)
        apR.setAllPass2ndOrder(sr, freqHz)
    }

    fun process(inL: Float, inR: Float) {
        outL = apL.process(inL)
        outR = apR.process(inR)
    }

    fun reset() {
        apL.reset()
        apR.reset()
    }
}

/**
 * True 4th-Order Linkwitz-Riley (24 dB/oct LR4) Stereo Crossover Splitter.
 */
private class Lr4StereoBandSplitter {
    private val lpL1 = StudioBiquadFilter()
    private val lpL2 = StudioBiquadFilter()
    private val hpL1 = StudioBiquadFilter()
    private val hpL2 = StudioBiquadFilter()

    private val lpR1 = StudioBiquadFilter()
    private val lpR2 = StudioBiquadFilter()
    private val hpR1 = StudioBiquadFilter()
    private val hpR2 = StudioBiquadFilter()

    var lowL = 0f; var lowR = 0f
    var highL = 0f; var highR = 0f

    fun configure(sr: Float, cutoffHz: Float) {
        lpL1.setLowPass(sr, cutoffHz); lpL2.setLowPass(sr, cutoffHz)
        hpL1.setHighPass(sr, cutoffHz); hpL2.setHighPass(sr, cutoffHz)
        lpR1.setLowPass(sr, cutoffHz); lpR2.setLowPass(sr, cutoffHz)
        hpR1.setHighPass(sr, cutoffHz); hpR2.setHighPass(sr, cutoffHz)
    }

    fun split(inL: Float, inR: Float) {
        lowL = lpL2.process(lpL1.process(inL))
        lowR = lpR2.process(lpR1.process(inR))
        highL = hpL2.process(hpL1.process(inL))
        highR = hpR2.process(hpR1.process(inR))
    }

    fun reset() {
        lpL1.reset(); lpL2.reset(); hpL1.reset(); hpL2.reset()
        lpR1.reset(); lpR2.reset(); hpR1.reset(); hpR2.reset()
    }
}

/**
 * Coherence-Gated 3-Band Human Vocal Formant Notch Bank (F1 ~720 Hz, F2 ~1,850 Hz, F3 ~3,100 Hz):
 * Gently carves residual center-voice harmonics ONLY when coherent vocals are detected,
 * leaving stereo guitars, synths, and pianos untouched.
 */
private class VocalFormantNotchBank {
    private val f1L = StudioBiquadFilter(); private val f1R = StudioBiquadFilter()
    private val f2L = StudioBiquadFilter(); private val f2R = StudioBiquadFilter()
    private val f3L = StudioBiquadFilter(); private val f3R = StudioBiquadFilter()

    private var blendSmooth = 0f
    private var attackCoeff = 0.002f
    private var releaseCoeff = 0.0004f

    var outL = 0f
    var outR = 0f

    fun configure(sr: Float) {
        val safeSr = sr.coerceAtLeast(8000f)
        attackCoeff = (1.0 - exp(-1.0 / (safeSr * 0.025))).toFloat().coerceIn(0.0002f, 0.05f)
        releaseCoeff = (1.0 - exp(-1.0 / (safeSr * 0.095))).toFloat().coerceIn(0.0001f, 0.02f)

        f1L.setPeakingEq(safeSr, 720f, 2.2f, -5.5f)
        f1R.setPeakingEq(safeSr, 720f, 2.2f, -5.5f)
        f2L.setPeakingEq(safeSr, 1850f, 2.4f, -6.5f)
        f2R.setPeakingEq(safeSr, 1850f, 2.4f, -6.5f)
        f3L.setPeakingEq(safeSr, 3100f, 2.6f, -5.0f)
        f3R.setPeakingEq(safeSr, 3100f, 2.6f, -5.0f)
    }

    fun process(inL: Float, inR: Float, correlation: Float, depth: Float) {
        val targetBlend = if (correlation > 0.52f && depth > 0.05f) {
            val excess = ((correlation - 0.52f) / 0.48f).coerceIn(0f, 1f)
            (excess * depth * 0.85f).coerceIn(0f, 0.90f)
        } else {
            0f
        }
        val coeff = if (targetBlend > blendSmooth) attackCoeff else releaseCoeff
        blendSmooth += (targetBlend - blendSmooth) * coeff

        val notchedL = f3L.process(f2L.process(f1L.process(inL)))
        val notchedR = f3R.process(f2R.process(f1R.process(inR)))

        outL = inL * (1f - blendSmooth) + notchedL * blendSmooth
        outR = inR * (1f - blendSmooth) + notchedR * blendSmooth
    }

    fun currentReductionDb(): Float = (blendSmooth * 6.0f).coerceIn(0f, 6.5f)

    fun reset() {
        f1L.reset(); f1R.reset()
        f2L.reset(); f2R.reset()
        f3L.reset(); f3R.reset()
        blendSmooth = 0f
        outL = 0f
        outR = 0f
    }
}

/**
 * Sample-Rate-Calibrated Adaptive Pan-Balanced Center Canceler & Vocal-Presence Detector:
 * - Uses slow, artifact-free smoothing (60–110 ms) so there is ZERO zipper noise or robotic warble.
 * - Computes an exact pan-balanced projection (`L - pan*R` / `R - invPan*L`) so even slightly
 *   off-center lead vocals (up to ±22% pan) are cleanly nulled without distorting stereo instruments.
 * - Computes a smooth `vocalReverbDuckGain` to gently tame stereo vocal reverb tails while the
 *   singer is active, eliminating ghost-voice bleed without muffling the backing track.
 */
private class AdaptivePanBalancedCenterCanceler {
    private var powL = 1e-6f
    private var powR = 1e-6f
    private var crossLR = 0f
    private var panRatio = 1.0f
    private var reverbDuckSmooth = 1.0f

    private var envCoeff = 0.001f
    private var panCoeff = 0.0003f
    private var duckAttackCoeff = 0.002f
    private var duckReleaseCoeff = 0.0004f

    var correlation = 0f
        private set
    var midPure = 0f
        private set
    var sidePure = 0f
        private set
    var canceledSideL = 0f
        private set
    var canceledSideR = 0f
        private set
    var reverbDuckGain = 1f
        private set

    fun configure(sr: Float) {
        val safeSr = sr.coerceAtLeast(8000f)
        envCoeff = (1.0 - exp(-1.0 / (safeSr * 0.025))).toFloat().coerceIn(0.0002f, 0.05f)
        panCoeff = (1.0 - exp(-1.0 / (safeSr * 0.095))).toFloat().coerceIn(0.00005f, 0.02f)
        duckAttackCoeff = (1.0 - exp(-1.0 / (safeSr * 0.022))).toFloat().coerceIn(0.0002f, 0.05f)
        duckReleaseCoeff = (1.0 - exp(-1.0 / (safeSr * 0.090))).toFloat().coerceIn(0.0001f, 0.02f)
    }

    fun process(inL: Float, inR: Float, panTrackDepth: Float, vocalDuckAmount: Float) {
        powL += (inL * inL - powL) * envCoeff
        powR += (inR * inR - powR) * envCoeff
        crossLR += (inL * inR - crossLR) * envCoeff

        val denom = sqrt(powL * powR) + 1e-7f
        val corr = (crossLR / denom).coerceIn(-1f, 1f)
        correlation = corr.coerceIn(0f, 1f)

        val targetPan = if (corr > 0.45f && panTrackDepth > 0.04f) {
            val lrRatio = sqrt((powL + 1e-7f) / (powR + 1e-7f)).coerceIn(0.78f, 1.28f)
            1.0f + (lrRatio - 1.0f) * panTrackDepth * 0.65f
        } else {
            1.0f
        }
        panRatio += (targetPan - panRatio) * panCoeff

        midPure = (inL + inR) * 0.5f
        sidePure = (inL - inR) * 0.5f

        val invPan = 1f / panRatio
        val normFactor = 0.5f / (0.5f * (1f + panRatio))
        canceledSideL = (inL - panRatio * inR) * normFactor
        canceledSideR = (inR - invPan * inL) * (0.5f / (0.5f * (1f + invPan)))

        val targetDuck = if (corr > 0.55f && vocalDuckAmount > 0.05f) {
            val excess = ((corr - 0.55f) / 0.45f).coerceIn(0f, 1f)
            (1f - excess * vocalDuckAmount * 0.36f).coerceIn(0.58f, 1f)
        } else {
            1f
        }
        val dCoeff = if (targetDuck < reverbDuckSmooth) duckAttackCoeff else duckReleaseCoeff
        reverbDuckSmooth += (targetDuck - reverbDuckSmooth) * dCoeff
        reverbDuckGain = reverbDuckSmooth
    }

    fun currentPanOffset(): Float = panRatio - 1.0f

    fun reset() {
        powL = 1e-6f
        powR = 1e-6f
        crossLR = 0f
        panRatio = 1.0f
        reverbDuckSmooth = 1.0f
        correlation = 0f
        midPure = 0f
        sidePure = 0f
        canceledSideL = 0f
        canceledSideR = 0f
        reverbDuckGain = 1f
    }
}

/**
 * Dual-Envelope Percussive Transient Guard:
 * Protects sharp kick/snare/clap transients while keeping sustained vocal notes suppressed.
 */
private class DrumTransientGuard {
    private var fastEnv = 1e-5f
    private var slowEnv = 1e-5f
    private var guardSmooth = 0f
    private var fastAttack = 0.015f
    private var slowRelease = 0.0005f
    private var guardAttack = 0.02f
    private var guardRelease = 0.001f

    fun configure(sr: Float) {
        val safeSr = sr.coerceAtLeast(8000f)
        fastAttack = (1.0 - exp(-1.0 / (safeSr * 0.002))).toFloat().coerceIn(0.002f, 0.2f)
        slowRelease = (1.0 - exp(-1.0 / (safeSr * 0.050))).toFloat().coerceIn(0.0001f, 0.05f)
        guardAttack = (1.0 - exp(-1.0 / (safeSr * 0.004))).toFloat().coerceIn(0.001f, 0.15f)
        guardRelease = (1.0 - exp(-1.0 / (safeSr * 0.035))).toFloat().coerceIn(0.0002f, 0.04f)
    }

    fun process(sampleAbs: Float, guardAmount: Float): Float {
        fastEnv += (sampleAbs - fastEnv) * fastAttack
        slowEnv += (sampleAbs - slowEnv) * slowRelease

        val ratio = fastEnv / (slowEnv + 1e-5f)
        val rawGuard = if (ratio > 2.4f && sampleAbs > 0.045f) {
            ((ratio - 2.4f) * 0.20f).coerceIn(0f, 0.40f) * guardAmount
        } else {
            0f
        }
        val coeff = if (rawGuard > guardSmooth) guardAttack else guardRelease
        guardSmooth += (rawGuard - guardSmooth) * coeff
        return guardSmooth
    }

    fun reset() {
        fastEnv = 1e-5f
        slowEnv = 1e-5f
        guardSmooth = 0f
    }
}

/**
 * Smooth Sample-Rate-Calibrated Center Sibilance De-Esser (Zero Zipper Noise).
 */
private class DynamicCenterDeEsser {
    private var sibEnv = 1e-5f
    private var gainSmooth = 1f
    private var attackCoeff = 0.005f
    private var releaseCoeff = 0.0006f
    private var smoothCoeff = 0.004f

    fun configure(sr: Float) {
        val safeSr = sr.coerceAtLeast(8000f)
        attackCoeff = (1.0 - exp(-1.0 / (safeSr * 0.005))).toFloat().coerceIn(0.001f, 0.1f)
        releaseCoeff = (1.0 - exp(-1.0 / (safeSr * 0.045))).toFloat().coerceIn(0.0002f, 0.03f)
        smoothCoeff = (1.0 - exp(-1.0 / (safeSr * 0.008))).toFloat().coerceIn(0.001f, 0.08f)
    }

    fun computeGain(centerSample: Float, amount: Float): Float {
        val level = abs(centerSample)
        val c = if (level > sibEnv) attackCoeff else releaseCoeff
        sibEnv += (level - sibEnv) * c

        val targetGain = if (sibEnv > 0.015f && amount > 0.02f) {
            val excess = ((sibEnv - 0.015f) / 0.075f).coerceIn(0f, 1f)
            (1f - excess * amount * 0.90f).coerceIn(0.06f, 1f)
        } else {
            1f
        }
        gainSmooth += (targetGain - gainSmooth) * smoothCoeff
        return gainSmooth
    }

    fun currentReductionDb(): Float =
        (-20.0 * log10(gainSmooth.toDouble().coerceAtLeast(0.05))).toFloat().coerceIn(0f, 26f)

    fun reset() {
        sibEnv = 1e-5f
        gainSmooth = 1f
    }
}

/**
 * 2-Stage Transparent Mastering Limiter:
 * Smooth stereo peak envelope above -1.4 dBFS + gentle tanh soft-clip ceiling at -0.15 dBFS.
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
        val ceiling = 0.87f
        val gain = if (env > ceiling) ceiling / (env + 1e-7f) else 1f
        lastGain = gain
        return gain
    }

    fun softClip(x: Float): Float {
        if (x in -0.88f..0.88f) return x
        val sign = if (x >= 0f) 1f else -1f
        val excess = abs(x) - 0.88f
        val limited = 0.88f + 0.10f * tanh((excess / 0.10f).toDouble()).toFloat()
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
 * BOUNZE! Studio-Grade Phase-Aligned 6-Band Linkwitz-Riley (24 dB/oct LR4) Karaoke Processor:
 *
 * - **Zero Muffling / Zero Comb Filtering:** Every lower band passes through matched 2nd-order
 *   all-pass phase aligners at all upper crossover frequencies so all 6 bands sum with a flat
 *   0.00 dB magnitude and coherent phase.
 * - **Independent Vocal Formant Separation:**
 *   - Band 1 (<115 Hz): Sub-bass & kick mono-anchored for tight low-end foundation.
 *   - Band 2 (115–260 Hz): Low-mid vocal chest bleed removal with DrumTransientGuard protection.
 *   - Band 3A (260–1,250 Hz): Lower Vocal Formant (F1) pan-balanced center cancellation.
 *   - Band 3B (1,250–4,200 Hz): Upper Vocal Formant (F2/F3) pan-balanced cancellation + coherence-gated formant notch bank.
 *   - Band 4 (4,200–10,200 Hz): Upper Presence & Sibilance ("s/sh/t") center cut + smooth de-esser.
 *   - Band 5 (>10,200 Hz): Studio Air & cymbals preserved with open stereo width.
 */
@UnstableApi
class KaraokeVocalRemovalProcessor : BaseAudioProcessor() {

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
    private var strengthSmoothCoeff = 0.002f
    private var rmsSmoothCoeff = 0.0005f
    private var makeupSmoothCoeff = 0.0004f

    // 5 cascaded LR4 crossovers -> 6 phase-aligned stereo bands
    private val xoverSub = Lr4StereoBandSplitter()      // Band 1 (<115 Hz) | Band 2..5
    private val xoverLowMid = Lr4StereoBandSplitter()   // Band 2 (115–260 Hz) | Band 3A..5
    private val xoverFormant = Lr4StereoBandSplitter()  // Band 3A (260–1,250 Hz) | Band 3B..5
    private val xoverCore = Lr4StereoBandSplitter()     // Band 3B (1,250–4,200 Hz) | Band 4..5
    private val xoverAir = Lr4StereoBandSplitter()      // Band 4 (4,200–10,200 Hz) | Band 5 (>10,200 Hz)

    // Matched all-pass phase aligners so all 6 bands sum with 0.00 dB flat response
    private val alignSubAtLowMid = StereoAllPassAligner()
    private val alignSubAtFormant = StereoAllPassAligner()
    private val alignSubAtCore = StereoAllPassAligner()
    private val alignSubAtAir = StereoAllPassAligner()

    private val alignLowMidAtFormant = StereoAllPassAligner()
    private val alignLowMidAtCore = StereoAllPassAligner()
    private val alignLowMidAtAir = StereoAllPassAligner()

    private val alignF1AtCore = StereoAllPassAligner()
    private val alignF1AtAir = StereoAllPassAligner()

    private val alignF2AtAir = StereoAllPassAligner()

    // Per-band pan-balanced center cancelers + vocal reverb duckers
    private val cancelLowMid = AdaptivePanBalancedCenterCanceler()
    private val cancelF1 = AdaptivePanBalancedCenterCanceler()
    private val cancelF2 = AdaptivePanBalancedCenterCanceler()
    private val cancelPresence = AdaptivePanBalancedCenterCanceler()

    // Coherence-gated 3-band formant notch bank, drum transient guard & center de-esser
    private val formantNotchBank = VocalFormantNotchBank()
    private val drumGuard = DrumTransientGuard()
    private val centerDeEsser = DynamicCenterDeEsser()

    // Post-matrix studio warmth, clarity & air restoration shelves
    private val warmthShelfL = StudioBiquadFilter()
    private val warmthShelfR = StudioBiquadFilter()
    private val clarityPeakL = StudioBiquadFilter()
    private val clarityPeakR = StudioBiquadFilter()
    private val airShelfL = StudioBiquadFilter()
    private val airShelfR = StudioBiquadFilter()

    private val masteringLimiter = StudioMasteringLimiter()
    private val dcBlockerL = DcBlocker()
    private val dcBlockerR = DcBlocker()

    // Envelopes
    private var smoothedStrength = 0f
    private var preRmsEnv = 1e-4f
    private var postRmsEnv = 1e-4f
    private var smoothedMakeup = 1f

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

        cancelLowMid.configure(sampleRate)
        cancelF1.configure(sampleRate)
        cancelF2.configure(sampleRate)
        cancelPresence.configure(sampleRate)
        formantNotchBank.configure(sampleRate)
        drumGuard.configure(sampleRate)
        centerDeEsser.configure(sampleRate)
        masteringLimiter.configure(sampleRate)
        dcBlockerL.configure(sampleRate)
        dcBlockerR.configure(sampleRate)

        warmthShelfL.setLowShelf(sampleRate, 130f, 1.8f)
        warmthShelfR.setLowShelf(sampleRate, 130f, 1.8f)
        clarityPeakL.setPeakingEq(sampleRate, 3200f, 1.0f, 1.2f)
        clarityPeakR.setPeakingEq(sampleRate, 3200f, 1.0f, 1.2f)
        airShelfL.setHighShelf(sampleRate, 8200f, 2.2f)
        airShelfR.setHighShelf(sampleRate, 8200f, 2.2f)

        configureCrossovers(sampleRate, configRef.get(), force = true)
        resetFilterStates()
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

        configureCrossovers(sampleRate, cfg, force = false)

        val out = replaceOutputBuffer(remaining)
        val frameCount = remaining / 4

        val mode = cfg.mode
        val bassKeep = cfg.bassPreserve.coerceIn(0f, 1f)
        val lowMidCut = cfg.lowMidCut.coerceIn(0f, 1f)
        val sibCut = cfg.sibilanceCut.coerceIn(0f, 1f)
        val airKeep = cfg.airPreserve.coerceIn(0f, 1f)
        val panTrackDepth = cfg.formantNotchDepth.coerceIn(0f, 1f)
        val transGuardAmt = cfg.transientGuardAmount.coerceIn(0f, 1f)
        val width = cfg.stereoWidth.coerceIn(0.85f, 1.38f)
        val autoMakeup = cfg.autoMakeupEnabled

        var lastCoreMidGain = 1f
        var lastGuard = 0f

        for (i in 0 until frameCount) {
            val inL = inputBuffer.short / 32768f
            val inR = inputBuffer.short / 32768f

            smoothedStrength += (targetStrength - smoothedStrength) * strengthSmoothCoeff
            val s = smoothedStrength

            // 1. Phase-Aligned 6-Band Linkwitz-Riley (24 dB/oct LR4) Split
            xoverSub.split(inL, inR)
            alignSubAtLowMid.process(xoverSub.lowL, xoverSub.lowR)
            alignSubAtFormant.process(alignSubAtLowMid.outL, alignSubAtLowMid.outR)
            alignSubAtCore.process(alignSubAtFormant.outL, alignSubAtFormant.outR)
            alignSubAtAir.process(alignSubAtCore.outL, alignSubAtCore.outR)
            val subL = alignSubAtAir.outL
            val subR = alignSubAtAir.outR

            xoverLowMid.split(xoverSub.highL, xoverSub.highR)
            alignLowMidAtFormant.process(xoverLowMid.lowL, xoverLowMid.lowR)
            alignLowMidAtCore.process(alignLowMidAtFormant.outL, alignLowMidAtFormant.outR)
            alignLowMidAtAir.process(alignLowMidAtCore.outL, alignLowMidAtCore.outR)
            val lowMidL = alignLowMidAtAir.outL
            val lowMidR = alignLowMidAtAir.outR

            xoverFormant.split(xoverLowMid.highL, xoverLowMid.highR)
            alignF1AtCore.process(xoverFormant.lowL, xoverFormant.lowR)
            alignF1AtAir.process(alignF1AtCore.outL, alignF1AtCore.outR)
            val f1L = alignF1AtAir.outL
            val f1R = alignF1AtAir.outR

            xoverCore.split(xoverFormant.highL, xoverFormant.highR)
            alignF2AtAir.process(xoverCore.lowL, xoverCore.lowR)
            val f2L = alignF2AtAir.outL
            val f2R = alignF2AtAir.outR

            xoverAir.split(xoverCore.highL, xoverCore.highR)
            val presL = xoverAir.lowL
            val presR = xoverAir.lowR
            val airL = xoverAir.highL
            val airR = xoverAir.highR

            // 2. Per-Band Adaptive Pan-Balanced Center Cancellation & Vocal-Reverb Side Ducking
            val reverbDuckAmt = if (mode == KaraokeEngineMode.INSTRUMENTAL) s * panTrackDepth else 0f
            cancelLowMid.process(lowMidL, lowMidR, panTrackDepth * 0.85f, reverbDuckAmt * 0.65f)
            cancelF1.process(f1L, f1R, panTrackDepth, reverbDuckAmt * 0.92f)
            cancelF2.process(f2L, f2R, panTrackDepth, reverbDuckAmt)
            cancelPresence.process(presL, presR, panTrackDepth * 0.85f, reverbDuckAmt * 0.80f)

            val airMid = (airL + airR) * 0.5f
            val airSide = (airL - airR) * 0.5f

            // 3. Percussive Drum Transient Guard (protects kick & snare hits)
            val drumSense = abs(cancelLowMid.midPure) * 0.68f + abs(cancelF1.midPure) * 0.32f
            val guard = drumGuard.process(drumSense, transGuardAmt)
            lastGuard = guard

            // 4. Smooth Center Sibilance De-Esser on Upper Presence Band
            val deEssGain = centerDeEsser.computeGain(cancelPresence.midPure, sibCut * s)

            // 5. Mode-Specific Phase-Aligned 6-Band Matrix
            var outSubL = subL; var outSubR = subR
            var outLowMidL: Float; var outLowMidR: Float
            var outF1L: Float; var outF1R: Float
            var outF2L: Float; var outF2R: Float
            var outPresL: Float; var outPresR: Float
            var outAirL: Float; var outAirR: Float

            when (mode) {
                KaraokeEngineMode.INSTRUMENTAL -> {
                    // Band 1: Sub-Bass (< 115 Hz) — mono-anchored & preserved for tight kick/bass
                    val subMid = (subL + subR) * 0.5f
                    val subSide = (subL - subR) * 0.5f * (1f - s * 0.35f)
                    val subBoost = 1f + s * (bassKeep - 0.88f) * 0.45f
                    outSubL = (subMid + subSide) * subBoost
                    outSubR = (subMid - subSide) * subBoost

                    // Band 2: Low-Mid (115–260 Hz) — cleans deep vocal fundamentals while protecting drums
                    val lmKeep = (1f - s * lowMidCut * (0.88f - guard * 0.42f)).coerceIn(0.06f, 1f)
                    val lmSideScale = (1f + s * (width - 1f) * 0.75f) * cancelLowMid.reverbDuckGain
                    outLowMidL = lowMidL * lmKeep + (cancelLowMid.canceledSideL * lmSideScale) * (1f - lmKeep)
                    outLowMidR = lowMidR * lmKeep + (cancelLowMid.canceledSideR * lmSideScale) * (1f - lmKeep)

                    // Band 3A: Lower Vocal Formant F1 (260–1,250 Hz)
                    val f1Keep = (1f - s * 0.995f).coerceIn(0.005f, 1f)
                    val f1SideScale = (1f + s * (width - 1f) * 0.88f) * cancelF1.reverbDuckGain
                    outF1L = f1L * f1Keep + (cancelF1.canceledSideL * f1SideScale) * (1f - f1Keep)
                    outF1R = f1R * f1Keep + (cancelF1.canceledSideR * f1SideScale) * (1f - f1Keep)

                    // Band 3B: Upper Vocal Formant F2/F3 (1,250–4,200 Hz)
                    val f2Keep = (1f - s * 0.997f).coerceIn(0.003f, 1f)
                    val f2SideScale = (1f + s * (width - 1f) * 0.94f) * cancelF2.reverbDuckGain
                    lastCoreMidGain = (f1Keep + f2Keep) * 0.5f
                    outF2L = f2L * f2Keep + (cancelF2.canceledSideL * f2SideScale) * (1f - f2Keep)
                    outF2R = f2R * f2Keep + (cancelF2.canceledSideR * f2SideScale) * (1f - f2Keep)

                    // Band 4: Upper Presence & Sibilance (4,200–10,200 Hz)
                    val presKeep = ((1f - s * sibCut * 0.96f) * deEssGain).coerceIn(0.012f, 1f)
                    val presSideScale = (1f + s * (width - 1f) * 0.90f) * cancelPresence.reverbDuckGain
                    outPresL = presL * presKeep + (cancelPresence.canceledSideL * presSideScale) * (1f - presKeep)
                    outPresR = presR * presKeep + (cancelPresence.canceledSideR * presSideScale) * (1f - presKeep)

                    // Band 5: Studio Air (> 10,200 Hz)
                    val airMidGain = (1f - s * (1f - airKeep) * 0.65f).coerceIn(0.45f, 1f)
                    val airSideGain = 1f + s * (width - 1f) * 0.85f
                    outAirL = airMid * airMidGain + airSide * airSideGain
                    outAirR = airMid * airMidGain - airSide * airSideGain
                }

                KaraokeEngineMode.GUIDE_VOCAL -> {
                    val lmKeep = 1f - s * 0.58f
                    val f1Keep = 1f - s * 0.66f
                    val f2Keep = 1f - s * 0.70f
                    val presKeep = 1f - s * 0.55f
                    lastCoreMidGain = (f1Keep + f2Keep) * 0.5f
                    outLowMidL = lowMidL * lmKeep + cancelLowMid.canceledSideL * (1f - lmKeep)
                    outLowMidR = lowMidR * lmKeep + cancelLowMid.canceledSideR * (1f - lmKeep)
                    outF1L = f1L * f1Keep + cancelF1.canceledSideL * (1f - f1Keep)
                    outF1R = f1R * f1Keep + cancelF1.canceledSideR * (1f - f1Keep)
                    outF2L = f2L * f2Keep + cancelF2.canceledSideL * (1f - f2Keep)
                    outF2R = f2R * f2Keep + cancelF2.canceledSideR * (1f - f2Keep)
                    outPresL = presL * presKeep + cancelPresence.canceledSideL * (1f - presKeep)
                    outPresR = presR * presKeep + cancelPresence.canceledSideR * (1f - presKeep)
                    outAirL = airL; outAirR = airR
                }

                KaraokeEngineMode.DUET_BALANCE -> {
                    val lmKeep = 1f - s * 0.36f
                    val f1Keep = 1f - s * 0.44f
                    val f2Keep = 1f - s * 0.48f
                    val presKeep = 1f - s * 0.32f
                    lastCoreMidGain = (f1Keep + f2Keep) * 0.5f
                    outLowMidL = lowMidL * lmKeep + cancelLowMid.canceledSideL * (1f - lmKeep)
                    outLowMidR = lowMidR * lmKeep + cancelLowMid.canceledSideR * (1f - lmKeep)
                    outF1L = f1L * f1Keep + cancelF1.canceledSideL * (1f - f1Keep)
                    outF1R = f1R * f1Keep + cancelF1.canceledSideR * (1f - f1Keep)
                    outF2L = f2L * f2Keep + cancelF2.canceledSideL * (1f - f2Keep)
                    outF2R = f2R * f2Keep + cancelF2.canceledSideR * (1f - f2Keep)
                    outPresL = presL * presKeep + cancelPresence.canceledSideL * (1f - presKeep)
                    outPresR = presR * presKeep + cancelPresence.canceledSideR * (1f - presKeep)
                    outAirL = airL; outAirR = airR
                }

                KaraokeEngineMode.VOCAL_ISOLATE -> {
                    val subCut = (1f - s * 0.94f).coerceIn(0.04f, 1f)
                    val sideCut = (1f - s * 0.96f).coerceIn(0.025f, 1f)
                    lastCoreMidGain = sideCut
                    outSubL = subL * subCut; outSubR = subR * subCut
                    outLowMidL = cancelLowMid.midPure * (1f - s * 0.35f) + cancelLowMid.sidePure * sideCut
                    outLowMidR = cancelLowMid.midPure * (1f - s * 0.35f) - cancelLowMid.sidePure * sideCut
                    outF1L = cancelF1.midPure * (1f + s * 0.18f) + cancelF1.sidePure * sideCut
                    outF1R = cancelF1.midPure * (1f + s * 0.18f) - cancelF1.sidePure * sideCut
                    outF2L = cancelF2.midPure * (1f + s * 0.22f) + cancelF2.sidePure * sideCut
                    outF2R = cancelF2.midPure * (1f + s * 0.22f) - cancelF2.sidePure * sideCut
                    outPresL = cancelPresence.midPure * (1f + s * 0.10f) + cancelPresence.sidePure * sideCut
                    outPresR = cancelPresence.midPure * (1f + s * 0.10f) - cancelPresence.sidePure * sideCut
                    outAirL = airMid * (1f - s * 0.35f) + airSide * sideCut
                    outAirR = airMid * (1f - s * 0.35f) - airSide * sideCut
                }
            }

            // 6. Phase-Coherent 6-Band Summation (0.00 dB flat, zero comb-filtering)
            var wetL = outSubL + outLowMidL + outF1L + outF2L + outPresL + outAirL
            var wetR = outSubR + outLowMidR + outF1R + outF2R + outPresR + outAirR

            // 7. Coherence-Gated Vocal Formant Notch Bank + Studio Warmth/Air Restoration
            if (mode == KaraokeEngineMode.INSTRUMENTAL) {
                val avgVocalCorr = (cancelF1.correlation + cancelF2.correlation) * 0.5f
                formantNotchBank.process(wetL, wetR, avgVocalCorr, s * panTrackDepth)
                wetL = formantNotchBank.outL
                wetR = formantNotchBank.outR

                val shapedL = airShelfL.process(clarityPeakL.process(warmthShelfL.process(wetL)))
                val shapedR = airShelfR.process(clarityPeakR.process(warmthShelfR.process(wetR)))
                val shelfBlend = s * 0.45f
                wetL = wetL * (1f - shelfBlend) + shapedL * shelfBlend
                wetR = wetR * (1f - shelfBlend) + shapedR * shelfBlend
            }

            // 8. Smooth Automatic RMS Loudness Compensation
            val dryEnergy = (inL * inL + inR * inR) * 0.5f
            val wetEnergy = (wetL * wetL + wetR * wetR) * 0.5f
            preRmsEnv += (dryEnergy - preRmsEnv) * rmsSmoothCoeff
            postRmsEnv += (wetEnergy - postRmsEnv) * rmsSmoothCoeff

            val targetMakeup = if (autoMakeup && s > 0.04f) {
                val ratio = sqrt((preRmsEnv + 1e-6f) / (postRmsEnv + 1e-6f))
                (1f + (ratio - 1f) * 0.60f * s).coerceIn(0.95f, 1.65f)
            } else {
                1f
            }
            smoothedMakeup += (targetMakeup - smoothedMakeup) * makeupSmoothCoeff

            val preLimitL = dcBlockerL.process(wetL * smoothedMakeup)
            val preLimitR = dcBlockerR.process(wetR * smoothedMakeup)

            // 9. 2-Stage Transparent Mastering Limiter
            val limGain = masteringLimiter.computeStereoGain(preLimitL, preLimitR)
            val finalL = masteringLimiter.softClip(preLimitL * limGain)
            val finalR = masteringLimiter.softClip(preLimitR * limGain)

            out.putShort((finalL * 32767f).toInt().coerceIn(-32768, 32767).toShort())
            out.putShort((finalR * 32767f).toInt().coerceIn(-32768, 32767).toShort())
        }

        val avgCorr = (cancelF1.correlation + cancelF2.correlation) * 0.5f
        val suppDb = (-20.0 * log10(lastCoreMidGain.toDouble().coerceAtLeast(0.003))).toFloat().coerceIn(0f, 50f)
        val makeupDb = (20.0 * log10(smoothedMakeup.toDouble().coerceAtLeast(0.5))).toFloat()
        lastCenterCorrelation = avgCorr
        lastVocalSuppressionGain = lastCoreMidGain

        telemetryRef.set(
            KaraokeTelemetrySnapshot(
                isActiveProcessing = true,
                strength = smoothedStrength,
                mode = mode,
                centerCorrelation = avgCorr,
                f1Correlation = cancelF1.correlation,
                f2Correlation = cancelF2.correlation,
                vocalSuppressionDb = suppDb,
                formantNotchReductionDb = formantNotchBank.currentReductionDb(),
                makeupGainDb = makeupDb,
                transientGuardActive = lastGuard,
                adaptivePanOffset = (cancelF1.currentPanOffset() + cancelF2.currentPanOffset()) * 0.5f,
                sibilanceReductionDb = centerDeEsser.currentReductionDb(),
                limiterGainReductionDb = masteringLimiter.currentGainReductionDb()
            )
        )

        out.flip()
    }

    private fun configureCrossovers(sr: Float, cfg: KaraokeDspConfig, force: Boolean) {
        val subHz = cfg.subCrossoverHz.coerceIn(75f, 160f)
        val lowMidHz = cfg.lowMidCrossoverHz.coerceIn(200f, 360f)
        val formantHz = cfg.formantSplitHz.coerceIn(850f, 1900f)
        val coreHighHz = (cfg.vocalHighCrossoverHz * 0.75f).coerceIn(3200f, 5200f)
        val airHz = cfg.airCrossoverHz.coerceIn(7800f, 12500f)

        val key = "${sr.toInt()}_${subHz.toInt()}_${lowMidHz.toInt()}_${formantHz.toInt()}_${coreHighHz.toInt()}_${airHz.toInt()}"
        if (!force && key == appliedFreqKey) return
        appliedFreqKey = key

        xoverSub.configure(sr, subHz)
        xoverLowMid.configure(sr, lowMidHz)
        xoverFormant.configure(sr, formantHz)
        xoverCore.configure(sr, coreHighHz)
        xoverAir.configure(sr, airHz)

        // Phase-align every lower band to all crossovers above it
        alignSubAtLowMid.configure(sr, lowMidHz)
        alignSubAtFormant.configure(sr, formantHz)
        alignSubAtCore.configure(sr, coreHighHz)
        alignSubAtAir.configure(sr, airHz)

        alignLowMidAtFormant.configure(sr, formantHz)
        alignLowMidAtCore.configure(sr, coreHighHz)
        alignLowMidAtAir.configure(sr, airHz)

        alignF1AtCore.configure(sr, coreHighHz)
        alignF1AtAir.configure(sr, airHz)

        alignF2AtAir.configure(sr, airHz)
    }

    override fun onFlush() {
        resetFilterStates()
    }

    override fun onReset() {
        resetFilterStates()
        smoothedStrength = 0f
        smoothedMakeup = 1f
    }

    private fun resetFilterStates() {
        xoverSub.reset()
        xoverLowMid.reset()
        xoverFormant.reset()
        xoverCore.reset()
        xoverAir.reset()
        alignSubAtLowMid.reset()
        alignSubAtFormant.reset()
        alignSubAtCore.reset()
        alignSubAtAir.reset()
        alignLowMidAtFormant.reset()
        alignLowMidAtCore.reset()
        alignLowMidAtAir.reset()
        alignF1AtCore.reset()
        alignF1AtAir.reset()
        alignF2AtAir.reset()
        cancelLowMid.reset()
        cancelF1.reset()
        cancelF2.reset()
        cancelPresence.reset()
        formantNotchBank.reset()
        drumGuard.reset()
        centerDeEsser.reset()
        warmthShelfL.reset()
        warmthShelfR.reset()
        clarityPeakL.reset()
        clarityPeakR.reset()
        airShelfL.reset()
        airShelfR.reset()
        masteringLimiter.reset()
        dcBlockerL.reset()
        dcBlockerR.reset()
        preRmsEnv = 1e-4f
        postRmsEnv = 1e-4f
    }
}
