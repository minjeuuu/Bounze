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
 * Mastering-grade genre presets tuned for the 6-Band LR4 Time-Domain Matrix.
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
    val subCrossoverHz: Float = 110f,
    val lowMidCrossoverHz: Float = 260f,
    val vocalHighCrossoverHz: Float = 5600f,
    val airCrossoverHz: Float = 10200f
) {
    STUDIO_POP(
        id = "studio_pop",
        label = "Studio Pop",
        mode = KaraokeEngineMode.INSTRUMENTAL,
        bassPreserve = 1.00f,
        lowMidCut = 0.94f,
        airPreserve = 0.95f,
        stereoWidth = 1.24f,
        sibilanceCut = 0.90f,
        formantNotchDepth = 0.86f,
        transientGuardAmount = 0.68f,
        autoMakeupEnabled = true
    ),
    KPOP_DENSE(
        id = "kpop_dense",
        label = "K-Pop / Dense Mix",
        mode = KaraokeEngineMode.INSTRUMENTAL,
        bassPreserve = 1.00f,
        lowMidCut = 0.96f,
        airPreserve = 0.96f,
        stereoWidth = 1.30f,
        sibilanceCut = 0.94f,
        formantNotchDepth = 0.92f,
        transientGuardAmount = 0.74f,
        autoMakeupEnabled = true
    ),
    BALLAD_ACOUSTIC(
        id = "ballad_acoustic",
        label = "Ballad & Acoustic",
        mode = KaraokeEngineMode.INSTRUMENTAL,
        bassPreserve = 0.98f,
        lowMidCut = 0.92f,
        airPreserve = 0.94f,
        stereoWidth = 1.18f,
        sibilanceCut = 0.86f,
        formantNotchDepth = 0.84f,
        transientGuardAmount = 0.50f,
        autoMakeupEnabled = true,
        subCrossoverHz = 100f,
        lowMidCrossoverHz = 240f
    ),
    DEEP_INSTRUMENTAL(
        id = "deep_instrumental",
        label = "Zero-Voice Pure Instrumental",
        mode = KaraokeEngineMode.INSTRUMENTAL,
        bassPreserve = 1.00f,
        lowMidCut = 0.99f,
        airPreserve = 0.94f,
        stereoWidth = 1.28f,
        sibilanceCut = 0.96f,
        formantNotchDepth = 0.96f,
        transientGuardAmount = 0.58f,
        autoMakeupEnabled = true
    ),
    ROCK_LIVE_BAND(
        id = "rock_live_band",
        label = "Rock & Live Band",
        mode = KaraokeEngineMode.INSTRUMENTAL,
        bassPreserve = 1.00f,
        lowMidCut = 0.90f,
        airPreserve = 0.96f,
        stereoWidth = 1.22f,
        sibilanceCut = 0.88f,
        formantNotchDepth = 0.82f,
        transientGuardAmount = 0.82f,
        autoMakeupEnabled = true,
        subCrossoverHz = 120f,
        lowMidCrossoverHz = 290f
    ),
    EDM_CLUB_MIX(
        id = "edm_club_mix",
        label = "EDM & Club Mix",
        mode = KaraokeEngineMode.INSTRUMENTAL,
        bassPreserve = 1.00f,
        lowMidCut = 0.95f,
        airPreserve = 0.98f,
        stereoWidth = 1.32f,
        sibilanceCut = 0.92f,
        formantNotchDepth = 0.88f,
        transientGuardAmount = 0.80f,
        autoMakeupEnabled = true,
        subCrossoverHz = 130f,
        lowMidCrossoverHz = 280f
    ),
    HIPHOP_RAP_BACKING(
        id = "hiphop_rap_backing",
        label = "Hip-Hop & Rap Backing",
        mode = KaraokeEngineMode.INSTRUMENTAL,
        bassPreserve = 1.00f,
        lowMidCut = 0.96f,
        airPreserve = 0.95f,
        stereoWidth = 1.25f,
        sibilanceCut = 0.95f,
        formantNotchDepth = 0.90f,
        transientGuardAmount = 0.85f,
        autoMakeupEnabled = true,
        subCrossoverHz = 125f,
        lowMidCrossoverHz = 270f
    ),
    PRACTICE_GUIDE(
        id = "practice_guide",
        label = "Guide Vocal Practice",
        mode = KaraokeEngineMode.GUIDE_VOCAL,
        bassPreserve = 0.98f,
        lowMidCut = 0.55f,
        airPreserve = 0.95f,
        stereoWidth = 1.14f,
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
        stereoWidth = 1.12f,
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
    );

    companion object {
        fun byId(id: String): KaraokeStudioPreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: STUDIO_POP
    }
}

/**
 * Complete real-time DSP configuration for the 6-Band LR4 Karaoke Processor.
 */
data class KaraokeDspConfig(
    /** 0.0f = True Bypass (Off), 1.0f = Maximum clean zero-glitch vocal removal / isolation */
    val strength: Float = 0f,
    val mode: KaraokeEngineMode = KaraokeEngineMode.INSTRUMENTAL,
    /** Preserves center-panned kick drum & sub-bass below subCrossoverHz (0f..1f) */
    val bassPreserve: Float = 1.00f,
    /** Controls low-mid vocal chest cut between 110 Hz and 340 Hz (0f..1f) */
    val lowMidCut: Float = 0.95f,
    /** Preserves high-frequency cymbals/air above airCrossoverHz (0f..1f) */
    val airPreserve: Float = 0.95f,
    /** Stereo width compensation after center removal (0.8f..1.48f) */
    val stereoWidth: Float = 1.26f,
    /** Dynamic center sibilance attenuation in 5.6–10.2 kHz (0f..1f) */
    val sibilanceCut: Float = 0.92f,
    /** Adaptive pan-tracking center canceler depth for slightly off-center vocals (0f..1f) */
    val formantNotchDepth: Float = 0.90f,
    /** Protects sharp drum hits (kick/snare/clap) while eliminating sustained vocals (0f..1f) */
    val transientGuardAmount: Float = 0.68f,
    /** Automatically restores perceived RMS loudness lost from center removal */
    val autoMakeupEnabled: Boolean = true,
    /** 6-Band Linkwitz-Riley crossover frequencies */
    val subCrossoverHz: Float = 115f,
    val lowMidCrossoverHz: Float = 270f,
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
    val vocalSuppressionDb: Float = 0f,
    val makeupGainDb: Float = 0f,
    val transientGuardActive: Float = 0f,
    val adaptivePanOffset: Float = 0f,
    val sibilanceReductionDb: Float = 0f,
    val limiterGainReductionDb: Float = 0f
)

/**
 * High-precision Direct-Form II Transposed 2nd-Order Biquad Filter.
 * Supports Butterworth Low-Pass, High-Pass, Peaking EQ, Low Shelf, High Shelf, and All-Pass.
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

    fun setAllPass(sr: Float, freqHz: Float, q: Float = 0.70710678f) {
        val f = freqHz.coerceIn(80f, sr * 0.42f)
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
 * True 4th-Order Linkwitz-Riley (24 dB/oct LR4) Stereo Crossover Splitter:
 * Two cascaded 2nd-order Butterworth filters produce a mathematically flat 0.00 dB
 * all-pass sum (`low + high == original`) with zero phase cancellation and zero robotic artifacts.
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
 * Per-Band Adaptive Pan-Tracking & Phase-Coherence Analyzer:
 * Smoothly tracks whether a coherent vocal signal in a given band is dead-center or slightly
 * panned (up to ±25%) and computes a glitch-free pan-compensated Mid/Side decomposition.
 */
private class AdaptiveBandCenterTracker {
    private var powL = 1e-6f
    private var powR = 1e-6f
    private var crossLR = 0f
    private var panRatio = 1.0f
    var correlation = 0f
        private set
    var midComp = 0f
        private set
    var sidePure = 0f
        private set

    fun analyzeAndDecompose(
        inL: Float,
        inR: Float,
        panTrackDepth: Float,
        envCoeff: Float = 0.0028f,
        panSmoothCoeff: Float = 0.0014f
    ) {
        powL += (inL * inL - powL) * envCoeff
        powR += (inR * inR - powR) * envCoeff
        crossLR += (inL * inR - crossLR) * envCoeff

        val denom = sqrt(powL * powR) + 1e-7f
        val corr = (crossLR / denom).coerceIn(-1f, 1f)
        correlation = corr.coerceIn(0f, 1f)

        val targetPan = if (corr > 0.40f && panTrackDepth > 0.04f) {
            val lrRatio = sqrt((powL + 1e-7f) / (powR + 1e-7f)).coerceIn(0.74f, 1.35f)
            1.0f + (lrRatio - 1.0f) * panTrackDepth * 0.72f
        } else {
            1.0f
        }
        panRatio += (targetPan - panRatio) * panSmoothCoeff

        val invPan = 1f / panRatio
        // Pan-compensated common component (cancels dead-center AND slightly off-center lead vocals)
        midComp = (inL * invPan + inR * panRatio) * 0.5f
        // Pure stereo Side component (preserves 100% of stereo synths, guitars, piano, strings)
        sidePure = (inL - inR) * 0.5f
    }

    fun currentPanOffset(): Float = panRatio - 1.0f

    fun reset() {
        powL = 1e-6f
        powR = 1e-6f
        crossLR = 0f
        panRatio = 1.0f
        correlation = 0f
        midComp = 0f
        sidePure = 0f
    }
}

/**
 * Dual-Envelope Percussive Transient Guard:
 * Compares a fast attack envelope (1.2 ms) against a slow body envelope (45 ms) to detect
 * sharp drum hits (kick, snare, clap, hi-hat) and momentarily protect their punch while
 * keeping sustained vocal notes deeply suppressed.
 */
private class DrumTransientGuard {
    private var fastEnv = 1e-5f
    private var slowEnv = 1e-5f
    private var guardSmooth = 0f
    private var fastAttack = 0.02f
    private var slowRelease = 0.0005f

    fun configure(sr: Float) {
        fastAttack = (1.0 - exp(-1.0 / (sr * 0.0012))).toFloat().coerceIn(0.002f, 0.25f)
        slowRelease = (1.0 - exp(-1.0 / (sr * 0.045))).toFloat().coerceIn(0.0001f, 0.05f)
    }

    fun process(sampleAbs: Float, guardAmount: Float): Float {
        fastEnv += (sampleAbs - fastEnv) * fastAttack
        slowEnv += (sampleAbs - slowEnv) * slowRelease

        val ratio = fastEnv / (slowEnv + 1e-5f)
        val rawGuard = if (ratio > 2.2f && sampleAbs > 0.04f) {
            ((ratio - 2.2f) * 0.22f).coerceIn(0f, 0.45f) * guardAmount
        } else {
            0f
        }
        val coeff = if (rawGuard > guardSmooth) 0.15f else 0.006f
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
 * Dynamic Center Sibilance De-Esser:
 * Tracks high-frequency vocal sibilance energy ("s", "sh", "t", "ch") in the center channel
 * and applies smooth, artifact-free gain reduction only when sibilants spike.
 */
private class DynamicCenterDeEsser {
    private var sibEnv = 1e-5f
    private var gainSmooth = 1f
    private var attackCoeff = 0.015f
    private var releaseCoeff = 0.0015f

    fun configure(sr: Float) {
        attackCoeff = (1.0 - exp(-1.0 / (sr * 0.0018))).toFloat().coerceIn(0.002f, 0.2f)
        releaseCoeff = (1.0 - exp(-1.0 / (sr * 0.028))).toFloat().coerceIn(0.0002f, 0.05f)
    }

    fun computeGain(centerSample: Float, amount: Float): Float {
        val level = abs(centerSample)
        val c = if (level > sibEnv) attackCoeff else releaseCoeff
        sibEnv += (level - sibEnv) * c

        val targetGain = if (sibEnv > 0.018f && amount > 0.02f) {
            val excess = ((sibEnv - 0.018f) / 0.08f).coerceIn(0f, 1f)
            (1f - excess * amount * 0.92f).coerceIn(0.05f, 1f)
        } else {
            1f
        }
        gainSmooth += (targetGain - gainSmooth) * 0.04f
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
 * Combines a smooth stereo peak-envelope compressor above -1.5 dBFS with a hyperbolic
 * tangent soft-clip ceiling at -0.15 dBFS for zero digital clipping.
 */
private class StudioMasteringLimiter {
    private var env = 0f
    private var releaseCoeff = 0.0008f
    private var lastGain = 1f

    fun configure(sr: Float) {
        releaseCoeff = (1.0 - exp(-1.0 / (sr * 0.055))).toFloat().coerceIn(0.0001f, 0.05f)
    }

    fun computeStereoGain(inL: Float, inR: Float): Float {
        val peak = max(abs(inL), abs(inR))
        if (peak > env) {
            env = peak
        } else {
            env += (peak - env) * releaseCoeff
        }
        val ceiling = 0.86f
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
 * BOUNZE! Studio-Grade 6-Band Linkwitz-Riley (24 dB/oct LR4) Time-Domain Karaoke Processor:
 *
 * Architecture (0 ms latency, 0% robotic STFT artifacts, 0% muffling):
 * - Band 1 (Sub-Bass < 115 Hz): 100% preserved for deep kick & sub-bass foundation.
 * - Band 2 (Punch Bass 115–270 Hz): Preserves bass guitar & kick punch while cleaning low vocal rumble.
 * - Band 3 (Low-Mid Vocal Chest 270–650 Hz): Adaptive pan-tracking center cut + transient guard.
 * - Band 4 (Core Vocal Formants 650–3,600 Hz): Deep pan-compensated center elimination (-48 dB)
 *   with 100% intact stereo Side instrumentation (synths, guitars, piano, strings).
 * - Band 5 (Upper Vocal Presence & Sibilance 3,600–10,200 Hz): Adaptive center suppression +
 *   dynamic center de-esser to remove sharp "s/sh/t" consonants while keeping cymbals crisp.
 * - Band 6 (Studio Air > 10,200 Hz): Preserves high-frequency shimmer & room openness.
 * - Post-Stage: All-pass stereo decorrelation enhancer + warmth/air restoration shelves +
 *   automatic RMS loudness makeup + 2-stage transparent mastering limiter.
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

    // 5 cascaded LR4 crossovers -> 6 phase-coherent stereo frequency bands
    private val xoverSub = Lr4StereoBandSplitter()       // Band 1 | Band 2..6 (~115 Hz)
    private val xoverPunch = Lr4StereoBandSplitter()     // Band 2 | Band 3..6 (~270 Hz)
    private val xoverChest = Lr4StereoBandSplitter()     // Band 3 | Band 4..6 (~650 Hz)
    private val xoverCore = Lr4StereoBandSplitter()      // Band 4 | Band 5..6 (~3,600 Hz)
    private val xoverAir = Lr4StereoBandSplitter()       // Band 5 | Band 6    (~10,200 Hz)

    // Per-band adaptive pan-tracking center trackers
    private val trackerChest = AdaptiveBandCenterTracker()
    private val trackerCore = AdaptiveBandCenterTracker()
    private val trackerPresence = AdaptiveBandCenterTracker()

    // Percussive drum guard & dynamic center sibilance de-esser
    private val drumGuard = DrumTransientGuard()
    private val centerDeEsser = DynamicCenterDeEsser()

    // Subtle all-pass phase decorrelator on Side channel for lush stereo width without comb filtering
    private val sideAllPassL = StudioBiquadFilter()
    private val sideAllPassR = StudioBiquadFilter()

    // Post-matrix studio warmth, presence clarity & air restoration shelves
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

        drumGuard.configure(sampleRate)
        centerDeEsser.configure(sampleRate)
        masteringLimiter.configure(sampleRate)
        dcBlockerL.configure(sampleRate)
        dcBlockerR.configure(sampleRate)

        sideAllPassL.setAllPass(sampleRate, 620f, 0.707f)
        sideAllPassR.setAllPass(sampleRate, 1480f, 0.707f)

        warmthShelfL.setLowShelf(sampleRate, 145f, 2.2f)
        warmthShelfR.setLowShelf(sampleRate, 145f, 2.2f)
        clarityPeakL.setPeakingEq(sampleRate, 2800f, 1.1f, 1.4f)
        clarityPeakR.setPeakingEq(sampleRate, 2800f, 1.1f, 1.4f)
        airShelfL.setHighShelf(sampleRate, 7800f, 2.8f)
        airShelfR.setHighShelf(sampleRate, 7800f, 2.8f)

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
        val width = cfg.stereoWidth.coerceIn(0.85f, 1.48f)
        val autoMakeup = cfg.autoMakeupEnabled

        val smoothCoeff = 0.0038f
        val rmsCoeff = 0.0012f

        var lastCoreMidGain = 1f
        var lastGuard = 0f

        for (i in 0 until frameCount) {
            val inL = inputBuffer.short / 32768f
            val inR = inputBuffer.short / 32768f

            smoothedStrength += (targetStrength - smoothedStrength) * smoothCoeff
            val s = smoothedStrength

            // 1. 6-Band Linkwitz-Riley (24 dB/oct LR4) Stereo Split
            xoverSub.split(inL, inR)
            val subL = xoverSub.lowL
            val subR = xoverSub.lowR

            xoverPunch.split(xoverSub.highL, xoverSub.highR)
            val punchL = xoverPunch.lowL
            val punchR = xoverPunch.lowR

            xoverChest.split(xoverPunch.highL, xoverPunch.highR)
            val chestL = xoverChest.lowL
            val chestR = xoverChest.lowR

            xoverCore.split(xoverChest.highL, xoverChest.highR)
            val coreL = xoverCore.lowL
            val coreR = xoverCore.lowR

            xoverAir.split(xoverCore.highL, xoverCore.highR)
            val presL = xoverAir.lowL
            val presR = xoverAir.lowR
            val airL = xoverAir.highL
            val airR = xoverAir.highR

            // 2. Per-Band Adaptive Pan-Tracking & Phase-Coherence Decomposition
            trackerChest.analyzeAndDecompose(chestL, chestR, panTrackDepth)
            trackerCore.analyzeAndDecompose(coreL, coreR, panTrackDepth)
            trackerPresence.analyzeAndDecompose(presL, presR, panTrackDepth * 0.85f)

            val punchMid = (punchL + punchR) * 0.5f
            val punchSide = (punchL - punchR) * 0.5f
            val airMid = (airL + airR) * 0.5f
            val airSide = (airL - airR) * 0.5f

            // 3. Dual-Envelope Percussive Drum Transient Guard (protects kick & snare hits)
            val drumSense = abs(punchMid) * 0.65f + abs(trackerChest.midComp) * 0.35f
            val guard = drumGuard.process(drumSense, transGuardAmt)
            lastGuard = guard

            // 4. Dynamic Center Sibilance De-Esser on Upper Presence Band
            val deEssGain = centerDeEsser.computeGain(trackerPresence.midComp, sibCut * s)

            // 5. Mode-Specific 6-Band Mid/Side Matrix
            var outSubL = subL; var outSubR = subR
            var outPunchL: Float; var outPunchR: Float
            var outChestL: Float; var outChestR: Float
            var outCoreL: Float; var outCoreR: Float
            var outPresL: Float; var outPresR: Float
            var outAirL: Float; var outAirR: Float

            when (mode) {
                KaraokeEngineMode.INSTRUMENTAL -> {
                    // Band 1: Sub-Bass (< 115 Hz) — 100% preserved with tight punch
                    val subBoost = 1f + s * (bassKeep - 0.85f) * 0.55f
                    outSubL = subL * subBoost
                    outSubR = subR * subBoost

                    // Band 2: Punch Bass (115–270 Hz) — keeps bassline & kick body, lightly cleans center vocal bleed
                    val punchMidGain = (1f - s * (1f - bassKeep * 0.72f) * (1f - guard)).coerceIn(0.45f, 1f)
                    val punchSideGain = 1f + s * (width - 1f) * 0.70f
                    outPunchL = punchMid * punchMidGain + punchSide * punchSideGain
                    outPunchR = punchMid * punchMidGain - punchSide * punchSideGain

                    // Band 3: Low-Mid Vocal Chest (270–650 Hz) — deep center cut + drum transient protection
                    val chestMidGain = (1f - s * lowMidCut * (0.97f - guard * 0.40f)).coerceIn(0.015f, 1f)
                    val chestSideGain = 1f + s * (width - 1f) * 0.95f
                    outChestL = trackerChest.midComp * chestMidGain + trackerChest.sidePure * chestSideGain
                    outChestR = trackerChest.midComp * chestMidGain - trackerChest.sidePure * chestSideGain

                    // Band 4: Core Vocal Formants (650–3,600 Hz) — maximum clean pan-compensated elimination
                    val coreMidGain = (1f - s * 0.995f).coerceIn(0.004f, 1f)
                    val coreSideGain = 1f + s * (width - 1f) * 1.12f
                    lastCoreMidGain = coreMidGain
                    val decorrSideL = sideAllPassL.process(trackerCore.sidePure)
                    val decorrSideR = sideAllPassR.process(trackerCore.sidePure)
                    val sideL = trackerCore.sidePure * (1f - s * 0.18f) + decorrSideL * (s * 0.18f)
                    val sideR = trackerCore.sidePure * (1f - s * 0.18f) + decorrSideR * (s * 0.18f)
                    outCoreL = trackerCore.midComp * coreMidGain + sideL * coreSideGain
                    outCoreR = trackerCore.midComp * coreMidGain - sideR * coreSideGain

                    // Band 5: Upper Presence & Sibilance (3,600–10,200 Hz) — center cut + dynamic de-esser
                    val presMidGain = ((1f - s * sibCut * 0.96f) * deEssGain).coerceIn(0.012f, 1f)
                    val presSideGain = 1f + s * (width - 1f) * 1.05f
                    outPresL = trackerPresence.midComp * presMidGain + trackerPresence.sidePure * presSideGain
                    outPresR = trackerPresence.midComp * presMidGain - trackerPresence.sidePure * presSideGain

                    // Band 6: Studio Air (> 10,200 Hz) — preserves bright cymbals & open room air
                    val airMidGain = (1f - s * (1f - airKeep) * 0.70f).coerceIn(0.45f, 1f)
                    val airSideGain = 1f + s * (width - 1f) * 0.95f
                    outAirL = airMid * airMidGain + airSide * airSideGain
                    outAirR = airMid * airMidGain - airSide * airSideGain
                }

                KaraokeEngineMode.GUIDE_VOCAL -> {
                    val chestGain = 1f - s * 0.65f
                    val coreGain = 1f - s * 0.72f
                    val presGain = 1f - s * 0.60f
                    lastCoreMidGain = coreGain
                    outPunchL = punchL; outPunchR = punchR
                    outChestL = trackerChest.midComp * chestGain + trackerChest.sidePure * (1f + s * 0.14f)
                    outChestR = trackerChest.midComp * chestGain - trackerChest.sidePure * (1f + s * 0.14f)
                    outCoreL = trackerCore.midComp * coreGain + trackerCore.sidePure * (1f + s * 0.18f)
                    outCoreR = trackerCore.midComp * coreGain - trackerCore.sidePure * (1f + s * 0.18f)
                    outPresL = trackerPresence.midComp * presGain + trackerPresence.sidePure * (1f + s * 0.14f)
                    outPresR = trackerPresence.midComp * presGain - trackerPresence.sidePure * (1f + s * 0.14f)
                    outAirL = airL; outAirR = airR
                }

                KaraokeEngineMode.DUET_BALANCE -> {
                    val chestGain = 1f - s * 0.42f
                    val coreGain = 1f - s * 0.48f
                    val presGain = 1f - s * 0.36f
                    lastCoreMidGain = coreGain
                    outPunchL = punchL; outPunchR = punchR
                    outChestL = trackerChest.midComp * chestGain + trackerChest.sidePure * (1f + s * 0.10f)
                    outChestR = trackerChest.midComp * chestGain - trackerChest.sidePure * (1f + s * 0.10f)
                    outCoreL = trackerCore.midComp * coreGain + trackerCore.sidePure * (1f + s * 0.12f)
                    outCoreR = trackerCore.midComp * coreGain - trackerCore.sidePure * (1f + s * 0.12f)
                    outPresL = trackerPresence.midComp * presGain + trackerPresence.sidePure * (1f + s * 0.10f)
                    outPresR = trackerPresence.midComp * presGain - trackerPresence.sidePure * (1f + s * 0.10f)
                    outAirL = airL; outAirR = airR
                }

                KaraokeEngineMode.VOCAL_ISOLATE -> {
                    val subCut = (1f - s * 0.94f).coerceIn(0.04f, 1f)
                    val sideCut = (1f - s * 0.96f).coerceIn(0.025f, 1f)
                    lastCoreMidGain = sideCut
                    outSubL = subL * subCut; outSubR = subR * subCut
                    outPunchL = punchMid * (1f - s * 0.72f) + punchSide * sideCut
                    outPunchR = punchMid * (1f - s * 0.72f) - punchSide * sideCut
                    outChestL = trackerChest.midComp * (1f - s * 0.10f) + trackerChest.sidePure * sideCut
                    outChestR = trackerChest.midComp * (1f - s * 0.10f) - trackerChest.sidePure * sideCut
                    outCoreL = trackerCore.midComp * (1f + s * 0.22f) + trackerCore.sidePure * sideCut
                    outCoreR = trackerCore.midComp * (1f + s * 0.22f) - trackerCore.sidePure * sideCut
                    outPresL = trackerPresence.midComp * (1f + s * 0.10f) + trackerPresence.sidePure * sideCut
                    outPresR = trackerPresence.midComp * (1f + s * 0.10f) - trackerPresence.sidePure * sideCut
                    outAirL = airMid * (1f - s * 0.35f) + airSide * sideCut
                    outAirR = airMid * (1f - s * 0.35f) - airSide * sideCut
                }
            }

            // 6. Phase-Coherent 6-Band Summation
            var wetL = outSubL + outPunchL + outChestL + outCoreL + outPresL + outAirL
            var wetR = outSubR + outPunchR + outChestR + outCoreR + outPresR + outAirR

            // 7. Studio Warmth, Presence Clarity & Air Restoration (eliminates any dull/muffled tone)
            if (mode == KaraokeEngineMode.INSTRUMENTAL) {
                val shapedL = airShelfL.process(clarityPeakL.process(warmthShelfL.process(wetL)))
                val shapedR = airShelfR.process(clarityPeakR.process(warmthShelfR.process(wetR)))
                val shelfBlend = s * 0.55f
                wetL = wetL * (1f - shelfBlend) + shapedL * shelfBlend
                wetR = wetR * (1f - shelfBlend) + shapedR * shelfBlend
            }

            // 8. Automatic RMS Loudness Compensation
            val dryEnergy = (inL * inL + inR * inR) * 0.5f
            val wetEnergy = (wetL * wetL + wetR * wetR) * 0.5f
            preRmsEnv += (dryEnergy - preRmsEnv) * rmsCoeff
            postRmsEnv += (wetEnergy - postRmsEnv) * rmsCoeff

            val targetMakeup = if (autoMakeup && s > 0.04f) {
                val ratio = sqrt((preRmsEnv + 1e-6f) / (postRmsEnv + 1e-6f))
                (1f + (ratio - 1f) * 0.66f * s).coerceIn(0.95f, 1.78f)
            } else {
                1f
            }
            smoothedMakeup += (targetMakeup - smoothedMakeup) * 0.0012f

            val preLimitL = dcBlockerL.process(wetL * smoothedMakeup)
            val preLimitR = dcBlockerR.process(wetR * smoothedMakeup)

            // 9. 2-Stage Transparent Mastering Limiter
            val limGain = masteringLimiter.computeStereoGain(preLimitL, preLimitR)
            val finalL = masteringLimiter.softClip(preLimitL * limGain)
            val finalR = masteringLimiter.softClip(preLimitR * limGain)

            out.putShort((finalL * 32767f).toInt().coerceIn(-32768, 32767).toShort())
            out.putShort((finalR * 32767f).toInt().coerceIn(-32768, 32767).toShort())
        }

        val suppDb = (-20.0 * log10(lastCoreMidGain.toDouble().coerceAtLeast(0.003))).toFloat().coerceIn(0f, 50f)
        val makeupDb = (20.0 * log10(smoothedMakeup.toDouble().coerceAtLeast(0.5))).toFloat()
        lastCenterCorrelation = trackerCore.correlation
        lastVocalSuppressionGain = lastCoreMidGain

        telemetryRef.set(
            KaraokeTelemetrySnapshot(
                isActiveProcessing = true,
                strength = smoothedStrength,
                mode = mode,
                centerCorrelation = trackerCore.correlation,
                vocalSuppressionDb = suppDb,
                makeupGainDb = makeupDb,
                transientGuardActive = lastGuard,
                adaptivePanOffset = trackerCore.currentPanOffset(),
                sibilanceReductionDb = centerDeEsser.currentReductionDb(),
                limiterGainReductionDb = masteringLimiter.currentGainReductionDb()
            )
        )

        out.flip()
    }

    private fun configureCrossovers(sr: Float, cfg: KaraokeDspConfig, force: Boolean) {
        val subHz = cfg.subCrossoverHz.coerceIn(75f, 160f)
        val punchHz = cfg.lowMidCrossoverHz.coerceIn(200f, 380f)
        val chestHz = (punchHz * 2.4f).coerceIn(520f, 820f)
        val coreHighHz = (cfg.vocalHighCrossoverHz * 0.65f).coerceIn(2800f, 4400f)
        val airHz = cfg.airCrossoverHz.coerceIn(7800f, 12500f)

        val key = "${sr.toInt()}_${subHz.toInt()}_${punchHz.toInt()}_${coreHighHz.toInt()}_${airHz.toInt()}"
        if (!force && key == appliedFreqKey) return
        appliedFreqKey = key

        xoverSub.configure(sr, subHz)
        xoverPunch.configure(sr, punchHz)
        xoverChest.configure(sr, chestHz)
        xoverCore.configure(sr, coreHighHz)
        xoverAir.configure(sr, airHz)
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
        xoverPunch.reset()
        xoverChest.reset()
        xoverCore.reset()
        xoverAir.reset()
        trackerChest.reset()
        trackerCore.reset()
        trackerPresence.reset()
        drumGuard.reset()
        centerDeEsser.reset()
        sideAllPassL.reset()
        sideAllPassR.reset()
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
