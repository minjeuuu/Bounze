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
import kotlin.math.ln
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
        bassPreserve = 0.98f,
        lowMidCut = 0.72f,
        airPreserve = 0.90f,
        stereoWidth = 1.26f,
        sibilanceCut = 0.86f,
        formantNotchDepth = 0.68f,
        transientGuardAmount = 0.82f,
        autoMakeupEnabled = true
    ),
    KPOP_DENSE(
        id = "kpop_dense",
        label = "K-Pop / Dense Mix",
        mode = KaraokeEngineMode.INSTRUMENTAL,
        bassPreserve = 1.00f,
        lowMidCut = 0.80f,
        airPreserve = 0.94f,
        stereoWidth = 1.32f,
        sibilanceCut = 0.90f,
        formantNotchDepth = 0.78f,
        transientGuardAmount = 0.90f,
        autoMakeupEnabled = true
    ),
    BALLAD_ACOUSTIC(
        id = "ballad_acoustic",
        label = "Ballad & Acoustic",
        mode = KaraokeEngineMode.INSTRUMENTAL,
        bassPreserve = 0.92f,
        lowMidCut = 0.65f,
        airPreserve = 0.85f,
        stereoWidth = 1.18f,
        sibilanceCut = 0.78f,
        formantNotchDepth = 0.55f,
        transientGuardAmount = 0.55f,
        autoMakeupEnabled = true
    ),
    PRACTICE_GUIDE(
        id = "practice_guide",
        label = "Guide Vocal Practice",
        mode = KaraokeEngineMode.GUIDE_VOCAL,
        bassPreserve = 0.96f,
        lowMidCut = 0.45f,
        airPreserve = 0.92f,
        stereoWidth = 1.14f,
        sibilanceCut = 0.52f,
        formantNotchDepth = 0.30f,
        transientGuardAmount = 0.75f,
        autoMakeupEnabled = true
    ),
    ACAPELLA_EXTRACT(
        id = "acapella_extract",
        label = "Acapella Extract",
        mode = KaraokeEngineMode.VOCAL_ISOLATE,
        bassPreserve = 0.12f,
        lowMidCut = 0.25f,
        airPreserve = 0.55f,
        stereoWidth = 0.90f,
        sibilanceCut = 0.10f,
        formantNotchDepth = 0.0f,
        transientGuardAmount = 0.30f,
        autoMakeupEnabled = true
    );

    companion object {
        fun byId(id: String): KaraokeStudioPreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: STUDIO_POP
    }
}

data class KaraokeDspConfig(
    /** 0.0f = Bypass (Off), 1.0f = Maximum vocal removal / isolation */
    val strength: Float = 0f,
    val mode: KaraokeEngineMode = KaraokeEngineMode.INSTRUMENTAL,
    /** Preserves center-panned kick drum & sub-bass below 140 Hz (0f..1f) */
    val bassPreserve: Float = 0.98f,
    /** Controls low-mid vocal body cut between 140 Hz and 380 Hz (0f..1f) */
    val lowMidCut: Float = 0.74f,
    /** Preserves high-frequency cymbals/air above 8.5 kHz (0f..1f) */
    val airPreserve: Float = 0.90f,
    /** Stereo width compensation after mid cancellation (0.8f..1.48f) */
    val stereoWidth: Float = 1.26f,
    /** Extra de-essing / sibilance attenuation in 3.4-8.5 kHz center (0f..1f) */
    val sibilanceCut: Float = 0.86f,
    /** Dynamic formant notch depth targeting nasal/chest lead vocal resonances (0f..1f) */
    val formantNotchDepth: Float = 0.68f,
    /** Protects center snare & percussive transients from vocal gating (0f..1f) */
    val transientGuardAmount: Float = 0.82f,
    /** Automatically restores perceived RMS loudness lost from center removal */
    val autoMakeupEnabled: Boolean = true,
    /** Crossover frequency tuning */
    val subCrossoverHz: Float = 140f,
    val lowMidCrossoverHz: Float = 380f,
    val vocalHighCrossoverHz: Float = 3400f,
    val airCrossoverHz: Float = 8500f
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

private class KaraokeBiquad {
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

    fun setLowPass(sr: Float, freqHz: Float, q: Float = 0.70710678f) {
        val f = freqHz.coerceIn(20f, sr * 0.45f)
        val w0 = (2.0 * PI * f / sr).toFloat()
        val cosW = cos(w0)
        val alpha = sin(w0) / (2f * q.coerceAtLeast(0.1f))
        val a0 = 1f + alpha
        b0 = ((1f - cosW) * 0.5f) / a0
        b1 = (1f - cosW) / a0
        b2 = ((1f - cosW) * 0.5f) / a0
        a1 = (-2f * cosW) / a0
        a2 = (1f - alpha) / a0
    }

    fun setHighPass(sr: Float, freqHz: Float, q: Float = 0.70710678f) {
        val f = freqHz.coerceIn(20f, sr * 0.45f)
        val w0 = (2.0 * PI * f / sr).toFloat()
        val cosW = cos(w0)
        val alpha = sin(w0) / (2f * q.coerceAtLeast(0.1f))
        val a0 = 1f + alpha
        b0 = ((1f + cosW) * 0.5f) / a0
        b1 = (-(1f + cosW)) / a0
        b2 = ((1f + cosW) * 0.5f) / a0
        a1 = (-2f * cosW) / a0
        a2 = (1f - alpha) / a0
    }

    fun setAllPass(sr: Float, freqHz: Float, q: Float = 0.70710678f) {
        val f = freqHz.coerceIn(40f, sr * 0.44f)
        val w0 = (2.0 * PI * f / sr).toFloat()
        val cosW = cos(w0)
        val alpha = sin(w0) / (2f * q.coerceAtLeast(0.1f))
        val a0 = 1f + alpha
        b0 = (1f - alpha) / a0
        b1 = (-2f * cosW) / a0
        b2 = (1f + alpha) / a0
        a1 = (-2f * cosW) / a0
        a2 = (1f - alpha) / a0
    }

    fun setPeaking(sr: Float, freqHz: Float, q: Float, gainDb: Float) {
        if (abs(gainDb) < 0.05f) {
            setBypass()
            return
        }
        val f = freqHz.coerceIn(40f, sr * 0.44f)
        val a = 10.0.pow(gainDb / 40.0).toFloat()
        val w0 = (2.0 * PI * f / sr).toFloat()
        val cosW = cos(w0)
        val alpha = sin(w0) / (2f * q.coerceAtLeast(0.25f))
        val a0 = 1f + alpha / a
        b0 = (1f + alpha * a) / a0
        b1 = (-2f * cosW) / a0
        b2 = (1f - alpha * a) / a0
        a1 = (-2f * cosW) / a0
        a2 = (1f - alpha / a) / a0
    }

    fun setLowShelf(sr: Float, freqHz: Float, gainDb: Float) {
        val f = freqHz.coerceIn(30f, sr * 0.42f)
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
        val f = freqHz.coerceIn(1000f, sr * 0.42f)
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
    private var r = 0.9965f

    fun configure(sr: Float) {
        r = (1.0 - (2.0 * PI * 14.0 / sr.coerceAtLeast(8000f))).toFloat().coerceIn(0.985f, 0.9992f)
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
 * Studio-Grade Phase-Coherent 5-Band 4th-Order Linkwitz-Riley (24 dB/oct) Adaptive Mid-Side
 * Karaoke & Vocal Isolation AudioProcessor for Media3 ExoPlayer.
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
    private var appliedFormantDepth = -1f
    private var appliedCrossoversKey = ""

    // Crossover 1: 140 Hz (Sub-Bass vs Above-Sub)
    private val lr1Lp1 = KaraokeBiquad(); private val lr1Lp2 = KaraokeBiquad()
    private val lr1Hp1 = KaraokeBiquad(); private val lr1Hp2 = KaraokeBiquad()

    // Crossover 2: 380 Hz (Low-Mid Vocal Body vs Above-LowMid)
    private val lr2Lp1 = KaraokeBiquad(); private val lr2Lp2 = KaraokeBiquad()
    private val lr2Hp1 = KaraokeBiquad(); private val lr2Hp2 = KaraokeBiquad()

    // Crossover 3: 3400 Hz (Lead Vocal Core vs Presence/Air)
    private val lr3Lp1 = KaraokeBiquad(); private val lr3Lp2 = KaraokeBiquad()
    private val lr3Hp1 = KaraokeBiquad(); private val lr3Hp2 = KaraokeBiquad()

    // Crossover 4: 8500 Hz (Presence/Sibilance vs High Air)
    private val lr4Lp1 = KaraokeBiquad(); private val lr4Lp2 = KaraokeBiquad()
    private val lr4Hp1 = KaraokeBiquad(); private val lr4Hp2 = KaraokeBiquad()

    // Cascaded All-Pass Phase-Alignment filters so all 5 bands sum flat with zero comb filtering
    private val subAlignAt380 = KaraokeBiquad()
    private val subAlignAt3k4 = KaraokeBiquad()
    private val subAlignAt8k5 = KaraokeBiquad()

    private val lowMidAlignAt3k4 = KaraokeBiquad()
    private val lowMidAlignAt8k5 = KaraokeBiquad()

    private val vocalAlignAt8k5 = KaraokeBiquad()

    // Vocal Formant Notch Bank on the residual mid vocal core (850 Hz, 1.65 kHz, 2.85 kHz)
    private val formantNotch1 = KaraokeBiquad()
    private val formantNotch2 = KaraokeBiquad()
    private val formantNotch3 = KaraokeBiquad()

    // Side-channel warmth, presence & air restoration shelves
    private val sideWarmthShelf = KaraokeBiquad()
    private val sideBodyBell = KaraokeBiquad()
    private val sideAirShelf = KaraokeBiquad()

    // Output DC blockers
    private val dcBlockerL = DcBlocker()
    private val dcBlockerR = DcBlocker()

    // Adaptive stereo correlation, Wiener dominance, percussive transient & auto-makeup envelopes
    private var envL2 = 1e-6f
    private var envR2 = 1e-6f
    private var envLR = 0f
    private var envMidVocalSq = 1e-6f
    private var envMidLowSq = 1e-6f
    private var envSideSq = 1e-6f
    private var fastTransEnv = 0f
    private var slowTransEnv = 0f
    private var preRmsEnv = 1e-4f
    private var postRmsEnv = 1e-4f
    private var smoothedStrength = 0f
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
                strength = if (keepStrength) cur.strength else 0.88f,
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
        computeCrossoverCoefficients(sampleRate, configRef.get(), force = true)
        resetFilterStates()
        return inputAudioFormat
    }

    /**
     * Always stay active in ExoPlayer's AudioSink chain for valid stereo PCM so enabling
     * or sliding Karaoke mid-track responds instantaneously without flushing or restarting playback.
     */
    override fun isActive(): Boolean = super.isActive()

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val cfg = configRef.get()
        val targetStrength = cfg.strength.coerceIn(0f, 1f)

        // Zero-overhead pass-through when karaoke is completely off and already settled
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

        computeCrossoverCoefficients(sampleRate, cfg, force = false)

        val out = replaceOutputBuffer(remaining)
        val frameCount = remaining / 4
        val smoothCoeff = 0.0032f
        val envCoeff = 0.0068f
        val rmsCoeff = 0.0018f

        val bassKeep = cfg.bassPreserve.coerceIn(0f, 1f)
        val lowMidCut = cfg.lowMidCut.coerceIn(0f, 1f)
        val airKeep = cfg.airPreserve.coerceIn(0f, 1f)
        val width = cfg.stereoWidth.coerceIn(0.8f, 1.48f)
        val sibCut = cfg.sibilanceCut.coerceIn(0f, 1f)
        val transAmount = cfg.transientGuardAmount.coerceIn(0f, 1f)
        val autoMakeup = cfg.autoMakeupEnabled
        val mode = cfg.mode

        var corrAccum = 0f
        var midGainAccum = 0f
        var transAccum = 0f

        for (i in 0 until frameCount) {
            val inL = inputBuffer.short / 32768f
            val inR = inputBuffer.short / 32768f

            smoothedStrength += (targetStrength - smoothedStrength) * smoothCoeff
            val s = smoothedStrength

            val preEnergy = (inL * inL + inR * inR) * 0.5f
            preRmsEnv += (preEnergy - preRmsEnv) * rmsCoeff

            val rawMid = (inL + inR) * 0.5f
            val rawSide = (inL - inR) * 0.5f

            // Phase-Coherent 5-Band 4th-Order Linkwitz-Riley Mid Split
            val subRaw = lr1Lp2.process(lr1Lp1.process(rawMid))
            val midSubBass = subAlignAt8k5.process(subAlignAt3k4.process(subAlignAt380.process(subRaw)))

            val aboveSub = lr1Hp2.process(lr1Hp1.process(rawMid))
            val lowMidRaw = lr2Lp2.process(lr2Lp1.process(aboveSub))
            val midLowBody = lowMidAlignAt8k5.process(lowMidAlignAt3k4.process(lowMidRaw))

            val aboveLowMid = lr2Hp2.process(lr2Hp1.process(aboveSub))
            val vocalRaw = lr3Lp2.process(lr3Lp1.process(aboveLowMid))
            val midVocalCore = vocalAlignAt8k5.process(vocalRaw)

            val aboveVocal = lr3Hp2.process(lr3Hp1.process(aboveLowMid))
            val midSibilance = lr4Lp2.process(lr4Lp1.process(aboveVocal))
            val midAir = lr4Hp2.process(lr4Hp1.process(aboveVocal))

            // True L/R stereo cross-correlation & Wiener vocal dominance estimation
            envL2 += (inL * inL - envL2) * envCoeff
            envR2 += (inR * inR - envR2) * envCoeff
            envLR += (inL * inR - envLR) * envCoeff
            val corr = (envLR / (sqrt(envL2 * envR2) + 1e-6f)).coerceIn(0f, 1f)
            corrAccum += corr

            envMidVocalSq += (midVocalCore * midVocalCore - envMidVocalSq) * envCoeff
            envMidLowSq += (midLowBody * midLowBody - envMidLowSq) * envCoeff
            envSideSq += (rawSide * rawSide - envSideSq) * envCoeff

            val centerVocalRatio = (envMidVocalSq / (envMidVocalSq + envSideSq * 1.12f + 1e-7f)).coerceIn(0.24f, 1f)
            val centerLowRatio = (envMidLowSq / (envMidLowSq + envSideSq * 1.25f + 1e-7f)).coerceIn(0.20f, 1f)

            // Percussive transient guard (protects snare, claps, and sharp drum attacks in center)
            val absVocal = abs(midVocalCore)
            fastTransEnv += (absVocal - fastTransEnv) * 0.15f
            slowTransEnv += (absVocal - slowTransEnv) * 0.0038f
            val rawTransient = ((fastTransEnv - slowTransEnv * 1.75f) * 1.85f).coerceIn(0f, 0.30f)
            val transGuard = rawTransient * transAmount
            transAccum += transGuard

            val adaptiveVocalWeight = ((0.64f + 0.24f * corr + 0.12f * centerVocalRatio) - transGuard).coerceIn(0.42f, 1f)
            val adaptiveLowWeight = ((0.58f + 0.24f * corr + 0.18f * centerLowRatio) - transGuard * 0.8f).coerceIn(0.35f, 1f)

            // Formant-notched vocal core for deep instrumental rejection
            val notchedVocalCore = formantNotch3.process(formantNotch2.process(formantNotch1.process(midVocalCore)))

            // Side-channel warmth + midrange body + air restoration so instrumental stays rich & wide
            val enhancedSide = sideAirShelf.process(sideBodyBell.process(sideWarmthShelf.process(rawSide)))
            val blendedSide = rawSide * (1f - s * 0.62f) + enhancedSide * (s * 0.62f)

            val processedMid: Float
            val sideScale: Float
            val baseMakeup: Float

            when (mode) {
                KaraokeEngineMode.INSTRUMENTAL -> {
                    val midGain = (1f - s * 0.985f * adaptiveVocalWeight).coerceIn(0.012f, 1f)
                    val lowBodyGain = (1f - s * lowMidCut * adaptiveLowWeight).coerceIn(0.14f, 1f)
                    val sibGain = (1f - s * sibCut * adaptiveVocalWeight).coerceIn(0.07f, 1f)
                    val subGain = (1f + s * (bassKeep - 0.76f)).coerceIn(0.92f, 1.24f)
                    val airGain = (1f - s * (1f - airKeep) * 0.40f).coerceIn(0.74f, 1f)

                    val vocalResidual = (midVocalCore * (1f - s * 0.65f) + notchedVocalCore * (s * 0.65f)) * midGain
                    processedMid = midSubBass * subGain +
                        midLowBody * lowBodyGain +
                        vocalResidual +
                        midSibilance * sibGain +
                        midAir * airGain
                    sideScale = 1f + s * (width - 1f) * 1.32f
                    baseMakeup = 1f + s * 0.14f
                    midGainAccum += midGain
                }

                KaraokeEngineMode.GUIDE_VOCAL -> {
                    val midGain = (1f - s * 0.64f * adaptiveVocalWeight).coerceIn(0.26f, 1f)
                    val lowBodyGain = (1f - s * lowMidCut * 0.46f).coerceIn(0.52f, 1f)
                    val sibGain = (1f - s * sibCut * 0.45f).coerceIn(0.46f, 1f)
                    processedMid = midSubBass * (1f + s * 0.10f) +
                        midLowBody * lowBodyGain +
                        midVocalCore * midGain +
                        midSibilance * sibGain +
                        midAir * (1f - s * 0.06f)
                    sideScale = 1f + s * 0.18f
                    baseMakeup = 1f + s * 0.06f
                    midGainAccum += midGain
                }

                KaraokeEngineMode.DUET_BALANCE -> {
                    val midGain = (1f - s * 0.44f * adaptiveVocalWeight).coerceIn(0.45f, 1f)
                    val lowBodyGain = (1f - s * lowMidCut * 0.30f).coerceIn(0.68f, 1f)
                    processedMid = midSubBass * (1f + s * 0.06f) +
                        midLowBody * lowBodyGain +
                        midVocalCore * midGain +
                        midSibilance * (1f - s * 0.28f) +
                        midAir
                    sideScale = 1f + s * 0.12f
                    baseMakeup = 1f + s * 0.04f
                    midGainAccum += midGain
                }

                KaraokeEngineMode.VOCAL_ISOLATE -> {
                    val sideGain = (1f - s * 0.95f).coerceIn(0.025f, 1f)
                    val vocalBoost = 1f + s * 0.40f * adaptiveVocalWeight
                    val lowBodyKeep = (1f - s * 0.22f).coerceIn(0.65f, 1f)
                    processedMid = midSubBass * (1f - s * 0.88f) +
                        midLowBody * lowBodyKeep +
                        midVocalCore * vocalBoost +
                        midSibilance * (1f + s * 0.10f) +
                        midAir * (1f - s * 0.56f)
                    sideScale = sideGain
                    baseMakeup = 1f + s * 0.08f
                    midGainAccum += sideGain
                }
            }

            val sideOut = blendedSide * sideScale
            val rawOutL = processedMid + sideOut
            val rawOutR = processedMid - sideOut

            // Automatic RMS Loudness Compensation so enabling Karaoke keeps consistent loudness
            val postEnergy = (rawOutL * rawOutL + rawOutR * rawOutR) * 0.5f
            postRmsEnv += (postEnergy - postRmsEnv) * rmsCoeff
            val targetAutoGain = if (autoMakeup && s > 0.05f) {
                val ratio = sqrt((preRmsEnv + 1e-6f) / (postRmsEnv + 1e-6f))
                (1f + (ratio - 1f) * 0.52f * s).coerceIn(0.92f, 1.55f)
            } else {
                1f
            }
            smoothedMakeup += (targetAutoGain - smoothedMakeup) * 0.0015f

            val totalGain = baseMakeup * smoothedMakeup
            val outL = softLimit(dcBlockerL.process(rawOutL * totalGain))
            val outR = softLimit(dcBlockerR.process(rawOutR * totalGain))

            out.putShort((outL * 32767f).toInt().coerceIn(-32768, 32767).toShort())
            out.putShort((outR * 32767f).toInt().coerceIn(-32768, 32767).toShort())
        }

        if (frameCount > 0) {
            val avgCorr = (corrAccum / frameCount).coerceIn(-1f, 1f)
            val avgGain = (midGainAccum / frameCount).coerceIn(0.01f, 1f)
            val avgTrans = (transAccum / frameCount).coerceIn(0f, 1f)
            lastCenterCorrelation = avgCorr
            lastVocalSuppressionGain = avgGain
            val suppDb = (-20.0 * log10(avgGain.toDouble().coerceAtLeast(0.01))).toFloat().coerceIn(0f, 36f)
            val makeupDb = (20.0 * log10(smoothedMakeup.toDouble().coerceAtLeast(0.5))).toFloat()
            telemetryRef.set(
                KaraokeTelemetrySnapshot(
                    isActiveProcessing = true,
                    strength = smoothedStrength,
                    mode = mode,
                    centerCorrelation = avgCorr,
                    vocalSuppressionDb = suppDb,
                    makeupGainDb = makeupDb,
                    transientGuardActive = avgTrans
                )
            )
        }

        out.flip()
    }

    override fun onFlush() {
        resetFilterStates()
    }

    override fun onReset() {
        resetFilterStates()
        smoothedStrength = 0f
        smoothedMakeup = 1f
    }

    private fun softLimit(x: Float): Float {
        if (x in -0.88f..0.88f) return x
        return tanh(x.toDouble()).toFloat() * 0.965f
    }

    private fun computeCrossoverCoefficients(sr: Float, cfg: KaraokeDspConfig, force: Boolean) {
        val f1 = cfg.subCrossoverHz.coerceIn(90f, 200f)
        val f2 = cfg.lowMidCrossoverHz.coerceIn(240f, 550f)
        val f3 = cfg.vocalHighCrossoverHz.coerceIn(2400f, 4500f)
        val f4 = cfg.airCrossoverHz.coerceIn(6500f, 11000f)
        val xKey = "${sr.toInt()}_${f1.toInt()}_${f2.toInt()}_${f3.toInt()}_${f4.toInt()}"

        if (force || xKey != appliedCrossoversKey) {
            val q = 0.70710678f
            lr1Lp1.setLowPass(sr, f1, q); lr1Lp2.setLowPass(sr, f1, q)
            lr1Hp1.setHighPass(sr, f1, q); lr1Hp2.setHighPass(sr, f1, q)

            lr2Lp1.setLowPass(sr, f2, q); lr2Lp2.setLowPass(sr, f2, q)
            lr2Hp1.setHighPass(sr, f2, q); lr2Hp2.setHighPass(sr, f2, q)

            lr3Lp1.setLowPass(sr, f3, q); lr3Lp2.setLowPass(sr, f3, q)
            lr3Hp1.setHighPass(sr, f3, q); lr3Hp2.setHighPass(sr, f3, q)

            lr4Lp1.setLowPass(sr, f4, q); lr4Lp2.setLowPass(sr, f4, q)
            lr4Hp1.setHighPass(sr, f4, q); lr4Hp2.setHighPass(sr, f4, q)

            subAlignAt380.setAllPass(sr, f2, q)
            subAlignAt3k4.setAllPass(sr, f3, q)
            subAlignAt8k5.setAllPass(sr, f4, q)

            lowMidAlignAt3k4.setAllPass(sr, f3, q)
            lowMidAlignAt8k5.setAllPass(sr, f4, q)

            vocalAlignAt8k5.setAllPass(sr, f4, q)

            sideWarmthShelf.setLowShelf(sr, 300f, 3.2f)
            sideBodyBell.setPeaking(sr, 1250f, 0.9f, 1.4f)
            sideAirShelf.setHighShelf(sr, 7800f, 2.0f)

            appliedCrossoversKey = xKey
        }

        val notchDepth = cfg.formantNotchDepth.coerceIn(0f, 1f)
        if (force || abs(notchDepth - appliedFormantDepth) > 0.02f) {
            val cut1 = -notchDepth * 6.5f
            val cut2 = -notchDepth * 7.5f
            val cut3 = -notchDepth * 5.5f
            formantNotch1.setPeaking(sr, 850f, 2.2f, cut1)
            formantNotch2.setPeaking(sr, 1650f, 2.4f, cut2)
            formantNotch3.setPeaking(sr, 2850f, 2.5f, cut3)
            appliedFormantDepth = notchDepth
        }
    }

    private fun resetFilterStates() {
        lr1Lp1.reset(); lr1Lp2.reset(); lr1Hp1.reset(); lr1Hp2.reset()
        lr2Lp1.reset(); lr2Lp2.reset(); lr2Hp1.reset(); lr2Hp2.reset()
        lr3Lp1.reset(); lr3Lp2.reset(); lr3Hp1.reset(); lr3Hp2.reset()
        lr4Lp1.reset(); lr4Lp2.reset(); lr4Hp1.reset(); lr4Hp2.reset()
        subAlignAt380.reset(); subAlignAt3k4.reset(); subAlignAt8k5.reset()
        lowMidAlignAt3k4.reset(); lowMidAlignAt8k5.reset()
        vocalAlignAt8k5.reset()
        formantNotch1.reset(); formantNotch2.reset(); formantNotch3.reset()
        sideWarmthShelf.reset(); sideBodyBell.reset(); sideAirShelf.reset()
        dcBlockerL.reset(); dcBlockerR.reset()
        envL2 = 1e-6f
        envR2 = 1e-6f
        envLR = 0f
        envMidVocalSq = 1e-6f
        envMidLowSq = 1e-6f
        envSideSq = 1e-6f
        fastTransEnv = 0f
        slowTransEnv = 0f
        preRmsEnv = 1e-4f
        postRmsEnv = 1e-4f
    }
}
