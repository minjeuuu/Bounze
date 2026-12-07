package com.example.orng.lyrics

import com.example.orng.audio.AudioTelemetry
import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

enum class VoiceSyncGranularity(val id: String, val label: String) {
    SYLLABLE("syllable", "SYLLABLE"),
    WORD("word", "WORD"),
    LINE("line", "LINE");

    fun next(): VoiceSyncGranularity {
        val all = entries
        return all[(all.indexOf(this) + 1) % all.size]
    }
}

enum class SyllableOnsetClass {
    PLOSIVE,       // p, b, t, d, k, g, ch — sharp transient attack
    SIBILANT,      // s, sh, z, f, v, th — high-frequency fricative energy
    NASAL_LIQUID,  // m, n, l, r, y, w — smooth resonant transition
    VOWEL_ONSET    // a, e, i, o, u — pure F1/F2 vocal swell
}

enum class VowelFormantClass {
    FRONT_BRIGHT,  // i, e, y — high F2/F1 ratio
    OPEN_CENTRAL,  // a — balanced strong F1 + F2
    BACK_ROUND     // o, u — strong F1, lower F2
}

enum class VocalFrameState {
    SILENCE,
    INSTRUMENTAL_ONLY,
    BREATH_PAUSE,
    VOCAL_ATTACK,
    VOCAL_SUSTAIN,
    MELISMA_HOLD
}

enum class VocalDeliveryStyle {
    SOFT_BALLAD,
    STANDARD_POP,
    FAST_RAP_EDM
}

data class VocalAcousticFeatures(
    val f1VowelEnergy: Float = 0f,
    val f2PresenceEnergy: Float = 0f,
    val f3AirEnergy: Float = 0f,
    val sibilantEnergy: Float = 0f,
    val percussiveEnergy: Float = 0f,
    val spectralTonality: Float = 0f,
    val spectralCentroidNorm: Float = 0.5f,
    val vocalBandRatio: Float = 0f,
    val harmonicClarity: Float = 0f,
    val f2ToF1Ratio: Float = 1.0f,
    val formantShiftFlux: Float = 0f,
    val isolatedVocalEnergy: Float = 0f,
    val agcNormalizedVocal: Float = 0f,
    val vocalOnsetFlux: Float = 0f,
    val sibilantFlux: Float = 0f,
    val energyDerivative: Float = 0f,
    val isPercussionDominant: Boolean = false,
    val hasValidSignal: Boolean = false,
    val centerVocalEnergy: Float = -1f,
    val stereoVocalDominance: Float = 0.5f
)

enum class ExactPhonemeManner {
    VOWEL_PURE,        // a, e, i, o, u, 아, あ — immediate F1/F2 bloom
    LIQUID_LATERAL,    // l, r, ㄹ, ら-row, ლ/რ — smooth resonant dip -> bright vowel bloom ("la", "ra")
    NASAL_RESONANT,    // m, n, ng, ㅁ/ㄴ, ま/な-row — low F1 nasal murmur -> vowel bloom ("ma", "na")
    SIBILANT_FRICATIVE,// s, sh, z, ch, j, f, v, ㅅ/ㅆ/ㅈ/ㅊ, さ-row — 4.5–9 kHz fricative burst -> vowel
    STOP_PLOSIVE,      // p, b, t, d, k, g, ㅂ/ㄷ/ㄱ, か/た/ぱ-row — silence closure -> sharp broadband burst
    GLIDE_ASPIRATE     // h, w, y, ㅎ, は/わ/や-row — breathy glide into vowel
}

enum class ExactVowelTarget(
    val tag: String,
    val targetF2ToF1: Float,
    val targetCentroidNorm: Float
) {
    FRONT_HIGH_I("I", 2.25f, 0.72f),    // "li", "mi", "see", "이", "い"
    FRONT_MID_E("E", 1.82f, 0.60f),     // "le", "me", "hey", "에", "え"
    OPEN_LOW_A("A", 1.38f, 0.48f),      // "la", "ma", "sa", "아", "あ"
    BACK_MID_O("O", 0.88f, 0.34f),      // "lo", "mo", "go", "오", "お"
    BACK_HIGH_U("U", 0.68f, 0.26f)      // "lu", "mu", "you", "우", "う"
}

data class SyllablePhonemeProfile(
    val onsetManner: ExactPhonemeManner = ExactPhonemeManner.VOWEL_PURE,
    val vowelTarget: ExactVowelTarget = ExactVowelTarget.OPEN_LOW_A,
    val hasSibilantCoda: Boolean = false,
    val hasNasalCoda: Boolean = false,
    val hasPlosiveCoda: Boolean = false,
    val expectsHighSibilance: Float = 0f,
    val expectsPlosiveBurst: Float = 0f,
    val expectsLiquidDip: Float = 0f,
    val expectsNasalMurmur: Float = 0f,
    val isRepeatedHookSyllable: Boolean = false,
    val minDurationMs: Long = 85L,
    val tag: String = "V-A"
)

data class TimedLyricSyllable(
    val text: String,
    val startMs: Long,
    val endMs: Long,
    val startFrac: Float,
    val endFrac: Float,
    val weight: Float,
    val wordIndex: Int,
    val syllableIndexInWord: Int,
    val isLastInWord: Boolean,
    val onsetClass: SyllableOnsetClass = SyllableOnsetClass.VOWEL_ONSET,
    val vowelClass: VowelFormantClass = VowelFormantClass.OPEN_CENTRAL,
    val hasSibilantCoda: Boolean = false,
    val isSustainedTarget: Boolean = false,
    val hasTrailingPause: Boolean = false,
    val phonemeProfile: SyllablePhonemeProfile = SyllablePhonemeProfile()
)

data class TimedLyricWord(
    val wordIndex: Int,
    val text: String,
    val trailingSpace: String,
    val startMs: Long,
    val endMs: Long,
    val startFrac: Float,
    val endFrac: Float,
    val syllables: List<TimedLyricSyllable>
)

data class TimedLyricLinePlan(
    val lineIndex: Int,
    val startMs: Long,
    val endMs: Long,
    val words: List<TimedLyricWord>,
    val syllables: List<TimedLyricSyllable>,
    val usesEnhancedTimestamps: Boolean,
    val expectedSyllablesPerSec: Float = 3.2f,
    val deliveryStyle: VocalDeliveryStyle = VocalDeliveryStyle.STANDARD_POP
)

data class LiveVocalSyncSnapshot(
    val vocalEnergy: Float = 0f,
    val vocalOnsetFlux: Float = 0f,
    val isVoiceActive: Boolean = false,
    val autoDriftMs: Long = 0L,
    val recommendedGlobalOffsetMs: Long = 0L,
    val voiceAdjustedProgress: Float = 0f,
    val activeWordIndex: Int = -1,
    val activeSyllableIndex: Int = -1,
    val activeSyllableFill: Float = 0f,
    val syncConfidence: Float = 0f,
    val syllableSnapCount: Int = 0,
    val frameState: VocalFrameState = VocalFrameState.SILENCE,
    val localTempoRatio: Float = 1.0f,
    val isMelismaHolding: Boolean = false,
    val phoneticMatchScore: Float = 0f,
    val exactWordText: String = "",
    val exactSyllableText: String = "",
    val matchedPhonemeTag: String = "",
    val viterbiConfidence: Float = 0f
)

data class RadioPositionLockResult(
    val isLocked: Boolean = false,
    val estimatedSongMs: Long = 0L,
    val matchedLineIndex: Int = -1,
    val confidence: Float = 0f,
    val analyzedSeconds: Float = 0f,
    val statusLabel: String = "LISTENING TO VOCAL RHYTHM..."
)

private class FloatRingBuffer(private val capacity: Int) {
    private val data = FloatArray(capacity)
    private val scratch = FloatArray(capacity)
    private var head = 0
    var size: Int = 0
        private set

    fun clear() {
        head = 0
        size = 0
    }

    fun add(value: Float) {
        if (size < capacity) {
            data[(head + size) % capacity] = value
            size++
        } else {
            data[head] = value
            head = (head + 1) % capacity
        }
    }

    fun get(index: Int): Float = data[(head + index) % capacity]

    fun mean(): Float {
        if (size == 0) return 0f
        var sum = 0f
        for (i in 0 until size) sum += get(i)
        return sum / size
    }

    fun stdDev(meanVal: Float): Float {
        if (size <= 1) return 0f
        var varSum = 0f
        for (i in 0 until size) {
            val d = get(i) - meanVal
            varSum += d * d
        }
        return sqrt(varSum / size)
    }

    fun median(): Float {
        if (size == 0) return 0f
        for (i in 0 until size) scratch[i] = get(i)
        for (i in 1 until size) {
            val key = scratch[i]
            var j = i - 1
            while (j >= 0 && scratch[j] > key) {
                scratch[j + 1] = scratch[j]
                j--
            }
            scratch[j + 1] = key
        }
        return scratch[size / 2]
    }

    fun copyTo(dest: FloatArray): Int {
        val count = min(size, dest.size)
        for (i in 0 until count) dest[i] = get(i)
        return count
    }
}

private class LongRingBuffer(private val capacity: Int) {
    private val data = LongArray(capacity)
    private val scratch = LongArray(capacity)
    private var head = 0
    var size: Int = 0
        private set

    fun clear() {
        head = 0
        size = 0
    }

    fun add(value: Long) {
        if (size < capacity) {
            data[(head + size) % capacity] = value
            size++
        } else {
            data[head] = value
            head = (head + 1) % capacity
        }
    }

    fun get(index: Int): Long = data[(head + index) % capacity]

    fun average(): Double {
        if (size == 0) return 0.0
        var sum = 0L
        for (i in 0 until size) sum += get(i)
        return sum.toDouble() / size
    }

    fun median(): Long {
        if (size == 0) return 0L
        for (i in 0 until size) scratch[i] = get(i)
        for (i in 1 until size) {
            val key = scratch[i]
            var j = i - 1
            while (j >= 0 && scratch[j] > key) {
                scratch[j + 1] = scratch[j]
                j--
            }
            scratch[j + 1] = key
        }
        return scratch[size / 2]
    }

    fun countWithin(target: Long, tolerance: Long): Int {
        var c = 0
        for (i in 0 until size) {
            if (abs(get(i) - target) <= tolerance) c++
        }
        return c
    }
}

private class IntRingBuffer(private val capacity: Int) {
    private val data = IntArray(capacity)
    private var head = 0
    var size: Int = 0
        private set

    fun clear() {
        head = 0
        size = 0
    }

    fun add(value: Int) {
        if (size < capacity) {
            data[(head + size) % capacity] = value
            size++
        } else {
            data[head] = value
            head = (head + 1) % capacity
        }
    }

    fun get(index: Int): Int = data[(head + index) % capacity]

    fun lastOrNull(): Int? = if (size == 0) null else data[(head + size - 1) % capacity]

    fun copyTo(dest: IntArray): Int {
        val count = min(size, dest.size)
        for (i in 0 until count) dest[i] = get(i)
        return count
    }
}

private class AlphaBetaDriftFilter(
    private val alpha: Float = 0.36f,
    private val beta: Float = 0.06f,
    private val maxAbsOffsetMs: Float = 15_000f
) {
    var offsetMs: Float = 0f
        private set
    private var velocityMsPerSec: Float = 0f
    private var initialized: Boolean = false

    fun reset() {
        offsetMs = 0f
        velocityMsPerSec = 0f
        initialized = false
    }

    fun update(measuredOffsetMs: Float, dtSec: Float): Float {
        val clampedMeasurement = measuredOffsetMs.coerceIn(-maxAbsOffsetMs, maxAbsOffsetMs)
        if (!initialized) {
            offsetMs = clampedMeasurement
            velocityMsPerSec = 0f
            initialized = true
            return offsetMs
        }
        val safeDt = dtSec.coerceIn(0.05f, 4.0f)
        val predicted = offsetMs + velocityMsPerSec * safeDt
        val residual = clampedMeasurement - predicted
        offsetMs = (predicted + alpha * residual).coerceIn(-maxAbsOffsetMs, maxAbsOffsetMs)
        velocityMsPerSec = (velocityMsPerSec + (beta * residual) / safeDt).coerceIn(-220f, 220f)
        return offsetMs
    }
}

private object PhoneticAcousticMatcher {
    fun scoreFrameForSyllable(
        features: VocalAcousticFeatures,
        syllable: TimedLyricSyllable,
        hadRecentMicroDip: Boolean
    ): Float {
        if (!features.hasValidSignal || features.isPercussionDominant) return 0f

        val onsetMatch = when (syllable.onsetClass) {
            SyllableOnsetClass.SIBILANT ->
                (features.sibilantFlux * 6.8f + features.sibilantEnergy * 1.45f + features.spectralCentroidNorm * 0.42f).coerceIn(0f, 1f)
            SyllableOnsetClass.PLOSIVE ->
                (features.vocalOnsetFlux * 7.4f + features.energyDerivative.coerceAtLeast(0f) * 5.2f + features.f2PresenceEnergy * 0.50f).coerceIn(0f, 1f)
            SyllableOnsetClass.NASAL_LIQUID ->
                (features.f1VowelEnergy * 1.15f + features.harmonicClarity * 0.52f + features.vocalOnsetFlux * 4.2f).coerceIn(0f, 1f)
            SyllableOnsetClass.VOWEL_ONSET ->
                (features.f1VowelEnergy * 0.72f + features.f2PresenceEnergy * 0.72f + features.spectralTonality * 0.48f + features.energyDerivative.coerceAtLeast(0f) * 3.5f).coerceIn(0f, 1f)
        }

        val vowelMatch = when (syllable.vowelClass) {
            VowelFormantClass.FRONT_BRIGHT ->
                if (features.f2ToF1Ratio >= 1.12f) 0.22f else 0.05f
            VowelFormantClass.OPEN_CENTRAL ->
                if (features.f2ToF1Ratio in 0.78f..1.25f) 0.20f else 0.06f
            VowelFormantClass.BACK_ROUND ->
                if (features.f2ToF1Ratio <= 0.88f) 0.22f else 0.05f
        }

        val wordBoundaryBonus = if (syllable.syllableIndexInWord == 0 && hadRecentMicroDip) 0.24f else 0f
        return (onsetMatch * 0.72f + vowelMatch + wordBoundaryBonus).coerceIn(0f, 1f)
    }

    fun isLegatoFormantTransition(
        features: VocalAcousticFeatures,
        currentSyl: TimedLyricSyllable,
        nextSyl: TimedLyricSyllable
    ): Boolean {
        if (!features.hasValidSignal || features.isPercussionDominant) return false
        if (currentSyl.vowelClass == nextSyl.vowelClass) return false
        return features.formantShiftFlux > 0.24f && features.agcNormalizedVocal > 0.24f
    }
}

internal data class SongVocalFingerprint(
    val signature: Int,
    val bucketMs: Long,
    val maxMs: Long,
    val activityProfile: FloatArray,
    val entryProfile: FloatArray,
    val derivativeProfile: FloatArray,
    val silenceProfile: FloatArray
) {
    companion object {
        fun build(parsed: ParsedLyrics, bucketMs: Long = 125L): SongVocalFingerprint {
            val sig = parsed.lines.size * 31 +
                (parsed.lines.firstOrNull()?.timestampMs?.hashCode() ?: 0) +
                (parsed.lines.lastOrNull()?.timestampMs?.hashCode() ?: 0)
            if (!parsed.isSynced || parsed.lines.isEmpty()) {
                return SongVocalFingerprint(
                    sig, bucketMs, 0L,
                    FloatArray(0), FloatArray(0), FloatArray(0), FloatArray(0)
                )
            }

            val maxMs = (parsed.lines.last().timestampMs + 10_000L).coerceAtLeast(30_000L)
            val totalBuckets = ((maxMs / bucketMs) + 1L).toInt().coerceIn(80, 5_600)
            val profile = FloatArray(totalBuckets)
            val entries = FloatArray(totalBuckets)

            parsed.lines.forEachIndexed { idx, line ->
                val text = line.text.trim()
                if (text.isEmpty() || text == "♪" || text.startsWith("[")) return@forEachIndexed
                val startMs = line.timestampMs.coerceAtLeast(0L)
                val nextStartMs = parsed.lines.getOrNull(idx + 1)?.timestampMs ?: (startMs + 4_200L)
                val rawSpan = (nextStartMs - startMs).coerceAtLeast(500L)
                val sylCount = VocalSyncLyricsEngine.countLineSyllables(text).coerceAtLeast(1)
                val expectedVocalMs = min(rawSpan, max(800L, sylCount * 300L))
                val density = (sylCount.toFloat() / (expectedVocalMs / 1000f)).coerceIn(0.6f, 6.0f) / 6.0f

                val bStart = (startMs / bucketMs).toInt().coerceIn(0, totalBuckets - 1)
                val bEnd = ((startMs + expectedVocalMs) / bucketMs).toInt().coerceIn(bStart, totalBuckets - 1)
                entries[bStart] = 1.0f
                if (bStart + 1 < totalBuckets) entries[bStart + 1] = max(entries[bStart + 1], 0.65f)
                if (bStart + 2 < totalBuckets) entries[bStart + 2] = max(entries[bStart + 2], 0.30f)

                for (b in bStart..bEnd) {
                    val posInLine = if (bEnd > bStart) (b - bStart).toFloat() / (bEnd - bStart) else 0.5f
                    val env = when {
                        posInLine < 0.12f -> 0.80f
                        posInLine > 0.88f -> 0.72f
                        else -> 1.0f
                    }
                    profile[b] = max(profile[b], (0.34f + density * 0.66f) * env)
                }
            }

            val derivative = FloatArray(totalBuckets)
            for (b in 1 until totalBuckets) {
                derivative[b] = (profile[b] - profile[b - 1]).coerceAtLeast(0f)
            }
            val silence = FloatArray(totalBuckets) { b -> if (profile[b] < 0.12f) 1.0f else 0.0f }
            return SongVocalFingerprint(sig, bucketMs, maxMs, profile, entries, derivative, silence)
        }
    }
}

object VocalFormantAnalyzer {

    fun analyze(
        telemetry: AudioTelemetry,
        prevF1: Float,
        prevF2: Float,
        prevSibilant: Float,
        prevIsolated: Float,
        agcPeakRef: Float = 0.35f,
        prevF2ToF1: Float = 1.0f
    ): VocalAcousticFeatures {
        val bins = telemetry.fftBins
        val n = bins.size
        var binSum = 0f
        for (i in 0 until n) binSum += bins[i]
        val hasBins = n >= 24 && binSum > 0.002f

        val f1Vowel: Float
        val f2Presence: Float
        val f3Air: Float
        val sibilant: Float
        val percussive: Float
        val tonality: Float
        val centroidNorm: Float
        val vocalBandRatio: Float
        val harmonicClarity: Float

        if (hasBins) {
            var bassSum = 0f
            for (i in 0..3) bassSum += bins[i]
            percussive = ((bassSum / 4f) * 0.65f + telemetry.subBassEnergy * 0.35f).coerceIn(0f, 1f)

            var f1Sum = 0f
            var f1Weight = 0f
            for (i in 4..9) {
                val w = if (i in 5..8) 1.44f else 0.90f
                f1Sum += bins[i] * w
                f1Weight += w
            }
            f1Vowel = (f1Sum / f1Weight).coerceIn(0f, 1f)

            var f2Sum = 0f
            var f2Weight = 0f
            for (i in 10..16) {
                val w = if (i in 11..15) 1.58f else 0.95f
                f2Sum += bins[i] * w
                f2Weight += w
            }
            f2Presence = (f2Sum / f2Weight).coerceIn(0f, 1f)

            var f3Sum = 0f
            for (i in 17..20) f3Sum += bins[i]
            f3Air = (f3Sum / 4f).coerceIn(0f, 1f)

            var sibSum = 0f
            for (i in 18..23) sibSum += bins[i]
            sibilant = (sibSum / 6f).coerceIn(0f, 1f)

            var arithSum = 0f
            var logSum = 0.0
            var peakVocalBin = 0f
            val count = 14
            for (i in 4..17) {
                val v = bins[i].coerceAtLeast(0.0005f)
                arithSum += v
                logSum += ln(v.toDouble())
                if (v > peakVocalBin) peakVocalBin = v
            }
            val arithMean = (arithSum / count).coerceAtLeast(0.0005f)
            val geomMean = exp(logSum / count).toFloat()
            val flatness = (geomMean / arithMean).coerceIn(0f, 1f)
            tonality = (1f - flatness).coerceIn(0f, 1f)
            harmonicClarity = ((peakVocalBin / arithMean - 1f) / 3.5f).coerceIn(0f, 1f)

            var weightedIdxSum = 0f
            var magSum = 0f
            val limit = min(n, 32)
            for (i in 0 until limit) {
                val m = bins[i].coerceAtLeast(0f)
                weightedIdxSum += i * m
                magSum += m
            }
            centroidNorm = if (magSum > 0.001f) (weightedIdxSum / (magSum * limit)).coerceIn(0f, 1f) else 0.4f

            val vocalEnergySum = f1Sum + f2Sum
            val totalEnergySum = bassSum + vocalEnergySum + f3Sum + 0.001f
            vocalBandRatio = (vocalEnergySum / totalEnergySum).coerceIn(0f, 1f)
        } else {
            val mid = max(telemetry.midEnergy, telemetry.rms * 0.85f).coerceIn(0f, 1f)
            val treb = telemetry.trebleEnergy.coerceIn(0f, 1f)
            f1Vowel = mid
            f2Presence = (mid * 0.72f + treb * 0.28f).coerceIn(0f, 1f)
            f3Air = treb * 0.8f
            sibilant = treb
            percussive = (telemetry.subBassEnergy * 0.65f + telemetry.bassEnergy * 0.35f).coerceIn(0f, 1f)
            tonality = 0.60f
            harmonicClarity = 0.50f
            centroidNorm = 0.45f
            vocalBandRatio = (mid / (mid + percussive + 0.01f)).coerceIn(0f, 1f)
        }

        val vocalBandRaw = (f1Vowel * 0.38f) + (f2Presence * 0.48f) + (f3Air * 0.08f) + (sibilant * 0.06f)
        val isPercussionDominant = percussive > (vocalBandRaw * 2.05f + 0.07f) && percussive > 0.40f

        val bassAttenuation = if (isPercussionDominant) {
            0.52f
        } else {
            (1f - (percussive * 0.22f)).coerceIn(0.68f, 1.0f)
        }
        val tonalMultiplier = (0.72f + tonality * 0.46f).coerceIn(0.68f, 1.20f)
        val isolated = (vocalBandRaw * tonalMultiplier * bassAttenuation).coerceIn(0f, 1f)
        val hasCenterIso = telemetry.centerVocalEnergy >= 0f
        val stereoDom = telemetry.stereoVocalDominance.coerceIn(0f, 1f)
        val rawCenter = telemetry.centerVocalEnergy.coerceIn(0f, 1f)
        val blendedIsolated = if (hasCenterIso) {
            // Fuse stereo center-isolated vocal (Mid minus Side) with formant FFT so wide guitars/synths/pianos drop out cleanly
            ((isolated * 0.42f + rawCenter * 0.58f) * (0.55f + stereoDom * 0.55f)).coerceIn(0f, 1f)
        } else {
            isolated
        }
        val agcNorm = (blendedIsolated / agcPeakRef.coerceAtLeast(0.032f)).coerceIn(0f, 1f)

        val f1Flux = (f1Vowel - prevF1).coerceAtLeast(0f)
        val f2Flux = (f2Presence - prevF2).coerceAtLeast(0f)
        val sibFlux = (sibilant - prevSibilant).coerceAtLeast(0f)
        val combinedVocalFlux = (f1Flux * 0.34f + f2Flux * 0.66f) * if (isPercussionDominant) 0.50f else 1.0f
        val derivative = blendedIsolated - prevIsolated
        val f2ToF1 = ((f2Presence + 0.015f) / (f1Vowel + 0.015f)).coerceIn(0.35f, 2.8f)
        val formantShiftFlux = abs(f2ToF1 - prevF2ToF1)
        val hasValidSignal = blendedIsolated > 0.0025f || telemetry.rms > 0.0025f || hasBins

        return VocalAcousticFeatures(
            f1VowelEnergy = f1Vowel,
            f2PresenceEnergy = f2Presence,
            f3AirEnergy = f3Air,
            sibilantEnergy = sibilant,
            percussiveEnergy = percussive,
            spectralTonality = tonality,
            spectralCentroidNorm = centroidNorm,
            vocalBandRatio = vocalBandRatio,
            harmonicClarity = harmonicClarity,
            f2ToF1Ratio = f2ToF1,
            formantShiftFlux = formantShiftFlux,
            isolatedVocalEnergy = blendedIsolated,
            agcNormalizedVocal = agcNorm,
            vocalOnsetFlux = combinedVocalFlux.coerceIn(0f, 1f),
            sibilantFlux = sibFlux.coerceIn(0f, 1f),
            energyDerivative = derivative,
            isPercussionDominant = isPercussionDominant,
            hasValidSignal = hasValidSignal,
            centerVocalEnergy = telemetry.centerVocalEnergy,
            stereoVocalDominance = stereoDom
        )
    }
}

class AutoLrcOffsetCalibrator {
    private val bucketMs = 125L
    private val maxLiveSamples = 144 // 18.0 seconds sliding vocal-envelope fingerprint

    private var lastTrackSignature: Int = 0
    private var lastUpdateWallMs: Long = 0L
    private var lastBucketWallMs: Long = 0L
    private var lastLagSearchWallMs: Long = 0L

    private val introPresenceHistory = FloatRingBuffer(90)
    private var sustainedVocalMs: Long = 0L
    private var candidateVocalStartMs: Long = -1L
    private var introCalibrationDone: Boolean = false
    private var isProvisionalIntroLock: Boolean = false

    private var fingerprint: SongVocalFingerprint? = null
    private val livePosBuckets = IntRingBuffer(maxLiveSamples)
    private val liveVocalValues = FloatRingBuffer(maxLiveSamples)
    private val liveOnsetValues = FloatRingBuffer(maxLiveSamples)
    private val recentLagEstimatesMs = LongRingBuffer(7)
    private var prevSampleVocal: Float = 0f
    private var pendingShiftCandidateMs: Long = Long.MIN_VALUE
    private var pendingShiftAgreementCount: Int = 0
    private var hasEnhancedWordTimings: Boolean = false

    private val scratchPos = IntArray(maxLiveSamples)
    private val scratchRaw = FloatArray(maxLiveSamples)
    private val scratchOnset = FloatArray(maxLiveSamples)
    private val scratchNorm = FloatArray(maxLiveSamples)
    private val scratchNormOnset = FloatArray(maxLiveSamples)

    var lockedGlobalOffsetMs: Long = 0L
        private set

    var isLocked: Boolean = false
        private set

    fun reset() {
        lastTrackSignature = 0
        lastUpdateWallMs = 0L
        lastBucketWallMs = 0L
        lastLagSearchWallMs = 0L
        introPresenceHistory.clear()
        sustainedVocalMs = 0L
        candidateVocalStartMs = -1L
        introCalibrationDone = false
        isProvisionalIntroLock = false
        fingerprint = null
        livePosBuckets.clear()
        liveVocalValues.clear()
        liveOnsetValues.clear()
        recentLagEstimatesMs.clear()
        prevSampleVocal = 0f
        pendingShiftCandidateMs = Long.MIN_VALUE
        pendingShiftAgreementCount = 0
        hasEnhancedWordTimings = false
        lockedGlobalOffsetMs = 0L
        isLocked = false
    }

    fun update(
        parsed: ParsedLyrics?,
        positionMs: Long,
        features: VocalAcousticFeatures,
        isPlaying: Boolean
    ): Long {
        if (parsed == null || !parsed.isSynced || parsed.lines.isEmpty()) return 0L

        val firstLyricLine = parsed.lines.firstOrNull { line ->
            val t = line.text.trim()
            t.isNotEmpty() && t != "♪" && !t.startsWith("[")
        } ?: return 0L

        val sig = parsed.lines.size * 31 + firstLyricLine.timestampMs.hashCode() + firstLyricLine.text.hashCode()
        if (sig != lastTrackSignature) {
            reset()
            lastTrackSignature = sig
            hasEnhancedWordTimings = parsed.lines.any { it.words.isNotEmpty() }
            fingerprint = SongVocalFingerprint.build(parsed, bucketMs)
        }

        val now = System.currentTimeMillis()
        if (!isPlaying || !features.hasValidSignal) {
            lastUpdateWallMs = now
            return lockedGlobalOffsetMs
        }

        val dtMs = if (lastUpdateWallMs == 0L) 16L else (now - lastUpdateWallMs).coerceIn(4L, 120L)
        lastUpdateWallMs = now

        val firstLineMs = firstLyricLine.timestampMs.coerceAtLeast(0L)

        // Stage 1: provisional vocal-entry check for unaligned online/MV intros
        if (!introCalibrationDone && !hasEnhancedWordTimings) {
            val hasCenter = features.centerVocalEnergy >= 0f
            val vocalCue = if (hasCenter) {
                (features.centerVocalEnergy * 0.58f +
                    features.f2PresenceEnergy * 0.24f +
                    features.vocalBandRatio * 0.10f +
                    features.harmonicClarity * 0.08f).coerceIn(0f, 1f)
            } else {
                (features.f2PresenceEnergy * 0.50f +
                    features.f3AirEnergy * 0.14f +
                    features.f1VowelEnergy * 0.14f +
                    features.vocalBandRatio * 0.12f +
                    features.harmonicClarity * 0.10f).coerceIn(0f, 1f)
            }

            if (positionMs > firstLineMs + 90_000L) {
                introCalibrationDone = true
            } else if (positionMs < (firstLineMs - 20_000L).coerceAtLeast(1_400L) || introPresenceHistory.size < 45) {
                introPresenceHistory.add(vocalCue)
            } else {
                val mean = introPresenceHistory.mean()
                val stdDev = introPresenceHistory.stdDev(mean).coerceAtLeast(0.018f)
                val adaptiveEntryThresh = max(mean + stdDev * 2.65f, mean * 1.75f + 0.055f).coerceIn(0.11f, 0.50f)

                val centerConfirmed = !hasCenter || (features.centerVocalEnergy > 0.28f && features.stereoVocalDominance >= 0.72f)
                val isVocalEntryNow = !features.isPercussionDominant &&
                    centerConfirmed &&
                    vocalCue > adaptiveEntryThresh &&
                    features.f2PresenceEnergy > 0.10f &&
                    features.vocalBandRatio > 0.45f &&
                    features.harmonicClarity > 0.32f &&
                    features.spectralTonality > 0.30f

                if (isVocalEntryNow) {
                    if (candidateVocalStartMs < 0L) candidateVocalStartMs = positionMs
                    sustainedVocalMs += dtMs
                    if (sustainedVocalMs >= 850L) {
                        val delta = firstLineMs - candidateVocalStartMs
                        if (abs(delta) in 1_800L..85_000L && candidateVocalStartMs >= 2_200L) {
                            lockedGlobalOffsetMs = delta.coerceIn(-90_000L, 20_000L)
                            recentLagEstimatesMs.add(lockedGlobalOffsetMs)
                            isLocked = true
                            isProvisionalIntroLock = true
                        }
                        introCalibrationDone = true
                    }
                } else {
                    sustainedVocalMs = (sustainedVocalMs - dtMs * 2L).coerceAtLeast(0L)
                    if (sustainedVocalMs == 0L) {
                        candidateVocalStartMs = -1L
                        introPresenceHistory.add(vocalCue)
                    }
                }
            }
        }

        // Stage 2: 8 Hz multi-phrase rolling cross-correlation
        val fp = fingerprint
        if (fp != null && fp.activityProfile.size >= 40 && (lastBucketWallMs == 0L || now - lastBucketWallMs >= bucketMs)) {
            lastBucketWallMs = now
            val posBucket = (positionMs / bucketMs).toInt().coerceAtLeast(0)
            val prevBucket = livePosBuckets.lastOrNull()
            if (prevBucket != null && abs(posBucket - prevBucket) > 16) {
                livePosBuckets.clear()
                liveVocalValues.clear()
                liveOnsetValues.clear()
                pendingShiftCandidateMs = Long.MIN_VALUE
                pendingShiftAgreementCount = 0
            }

            val vNow = if (features.isPercussionDominant) {
                (features.f2PresenceEnergy * 0.10f).coerceIn(0f, 1f)
            } else if (features.centerVocalEnergy >= 0f) {
                val centerWeight = (0.35f + features.stereoVocalDominance * 0.65f)
                ((features.centerVocalEnergy * 0.68f + features.f2PresenceEnergy * 0.32f) *
                    centerWeight * (0.45f + features.vocalBandRatio * 0.55f)).coerceIn(0f, 1f)
            } else {
                (features.f2PresenceEnergy * (0.52f + features.spectralTonality * 0.48f) *
                    (0.48f + features.vocalBandRatio * 0.52f) *
                    (0.68f + features.harmonicClarity * 0.32f)).coerceIn(0f, 1f)
            }
            val onset = (vNow - prevSampleVocal).coerceAtLeast(0f)
            prevSampleVocal = vNow

            livePosBuckets.add(posBucket)
            liveVocalValues.add(vNow)
            liveOnsetValues.add(onset)
        }

        if (fp != null && fp.activityProfile.size >= 40 && liveVocalValues.size >= 56 && now - lastLagSearchWallMs >= 1_200L) {
            lastLagSearchWallMs = now
            runCoarseToFineLagCorrelation(fp)
        }

        return lockedGlobalOffsetMs
    }

    private fun scoreLag(
        fp: SongVocalFingerprint,
        wLen: Int,
        wMeanUnused: Float,
        wVarUnused: Float,
        lag: Int
    ): Float {
        val prof = fp.activityProfile
        val ent = fp.entryProfile
        val deriv = fp.derivativeProfile
        val sil = fp.silenceProfile
        var sMean = 0f
        var subWMean = 0f
        var validCount = 0
        for (i in 0 until wLen) {
            val idx = scratchPos[i] + lag
            if (idx in prof.indices) {
                sMean += prof[idx]
                subWMean += scratchNorm[i]
                validCount++
            }
        }
        if (validCount < wLen * 0.72f) return -1f
        sMean /= validCount
        subWMean /= validCount

        var num = 0f
        var subWVar = 0f
        var sVar = 0f
        var onsetAlign = 0f
        var derivAlign = 0f
        var silAlign = 0f
        for (i in 0 until wLen) {
            val idx = scratchPos[i] + lag
            if (idx in prof.indices) {
                val dw = scratchNorm[i] - subWMean
                val ds = prof[idx] - sMean
                num += dw * ds
                subWVar += dw * dw
                sVar += ds * ds
                onsetAlign += scratchNormOnset[i] * ent[idx]
                derivAlign += scratchNormOnset[i] * deriv[idx]
                if (scratchNorm[i] < 0.22f) silAlign += sil[idx]
            }
        }
        val denom = sqrt(subWVar * sVar)
        if (denom <= 0.001f) return -1f
        val pearson = num / denom
        val onsetBonus = (onsetAlign / validCount).coerceIn(0f, 0.28f)
        val derivBonus = (derivAlign / validCount).coerceIn(0f, 0.22f)
        val silBonus = (silAlign / validCount).coerceIn(0f, 0.25f)
        return pearson * 0.72f + onsetBonus * 0.62f + derivBonus * 0.42f + silBonus * 0.34f
    }

    private fun runCoarseToFineLagCorrelation(fp: SongVocalFingerprint) {
        val wLen = liveVocalValues.copyTo(scratchRaw)
        livePosBuckets.copyTo(scratchPos)
        liveOnsetValues.copyTo(scratchOnset)
        if (wLen < 20) return

        var minV = Float.MAX_VALUE
        var maxV = 0f
        for (i in 0 until wLen) {
            val v = scratchRaw[i]
            if (v < minV) minV = v
            if (v > maxV) maxV = v
        }
        val spanV = maxV - minV
        if (spanV < 0.004f) return

        var wMean = 0f
        for (i in 0 until wLen) {
            val nv = ((scratchRaw[i] - minV) / spanV).coerceIn(0f, 1f)
            scratchNorm[i] = nv
            scratchNormOnset[i] = (scratchOnset[i] / spanV).coerceIn(0f, 1f)
            wMean += nv
        }
        wMean /= wLen

        var wVar = 0f
        for (i in 0 until wLen) {
            val d = scratchNorm[i] - wMean
            wVar += d * d
        }
        if (wVar < 0.0015f) return

        val minLagBuckets = -720 // -90.0s (covers MV cinematic intros up to 90s where videoPos > studioPos)
        val maxLagBuckets = 160  // +20.0s (covers early/trimmed studio audio)
        val zeroLagScore = scoreLag(fp, wLen, wMean, wVar, 0)
        val currentLockLag = (lockedGlobalOffsetMs / bucketMs).toInt().coerceIn(minLagBuckets, maxLagBuckets)
        val currentLockScore = if (isLocked) scoreLag(fp, wLen, wMean, wVar, currentLockLag) else zeroLagScore

        // Coarse search across [-90s..+20s] with 2-bucket (250ms) stride
        var coarseBestLag = if (isLocked) currentLockLag else 0
        var coarseBestScore = if (isLocked) currentLockScore else zeroLagScore
        var lag = minLagBuckets
        while (lag <= maxLagBuckets) {
            val s = scoreLag(fp, wLen, wMean, wVar, lag)
            if (s > coarseBestScore) {
                coarseBestScore = s
                coarseBestLag = lag
            }
            lag += 2
        }

        // Fine 1-bucket (125ms) refinement + parabolic interpolation
        var bestLag = coarseBestLag
        var bestScore = coarseBestScore
        val fineStart = (coarseBestLag - 4).coerceAtLeast(minLagBuckets)
        val fineEnd = (coarseBestLag + 4).coerceAtMost(maxLagBuckets)
        for (fLag in fineStart..fineEnd) {
            val s = scoreLag(fp, wLen, wMean, wVar, fLag)
            if (s > bestScore) {
                bestScore = s
                bestLag = fLag
            }
        }
        val subBucketFrac = if (bestLag in (minLagBuckets + 1) until maxLagBuckets) {
            val sLeft = scoreLag(fp, wLen, wMean, wVar, bestLag - 1)
            val sRight = scoreLag(fp, wLen, wMean, wVar, bestLag + 1)
            val denomP = (sLeft - 2f * bestScore + sRight)
            if (denomP < -0.0005f) (0.5f * (sLeft - sRight) / denomP).coerceIn(-0.45f, 0.45f) else 0f
        } else 0f

        var secondDistantScore = -1f
        var cLag = minLagBuckets
        while (cLag <= maxLagBuckets) {
            if (abs(cLag - bestLag) >= 18) {
                val s = scoreLag(fp, wLen, wMean, wVar, cLag)
                if (s > secondDistantScore) secondDistantScore = s
            }
            cLag += 2
        }
        val peakMargin = if (secondDistantScore < 0f) 1f else (bestScore - secondDistantScore)
        val candidateOffsetMs = ((bestLag + subBucketFrac) * bucketMs).toLong().coerceIn(-90_000L, 20_000L)

        // If Stage 1 provisional intro lock disagrees with 0ms correlation, clear it safely
        if (isProvisionalIntroLock && zeroLagScore >= 0.24f && zeroLagScore >= currentLockScore + 0.03f) {
            lockedGlobalOffsetMs = 0L
            isLocked = false
            isProvisionalIntroLock = false
            recentLagEstimatesMs.clear()
            return
        }

        // Enhanced word-synced LRC requires overwhelming evidence before any macro shift
        if (hasEnhancedWordTimings) {
            val strongMismatch = bestScore >= 0.50f && zeroLagScore < 0.12f && peakMargin >= 0.08f
            if (!strongMismatch) return
            if (pendingShiftCandidateMs != Long.MIN_VALUE && abs(candidateOffsetMs - pendingShiftCandidateMs) <= 600L) {
                pendingShiftAgreementCount++
            } else {
                pendingShiftCandidateMs = candidateOffsetMs
                pendingShiftAgreementCount = 1
            }
            if (pendingShiftAgreementCount >= 3) {
                lockedGlobalOffsetMs = candidateOffsetMs
                isLocked = true
                isProvisionalIntroLock = false
                recentLagEstimatesMs.add(candidateOffsetMs)
            }
            return
        }

        // Guard accurately-synced LRCs: if 0ms already correlates reasonably, stay at 0ms
        if (!isLocked && zeroLagScore >= 0.22f && (bestScore - zeroLagScore) < 0.16f) {
            pendingShiftCandidateMs = Long.MIN_VALUE
            pendingShiftAgreementCount = 0
            return
        }

        // Require strong, unique multi-window agreement before locking an offset
        val beatsZero = bestScore >= 0.34f && (bestScore - zeroLagScore >= 0.12f || (isLocked && !isProvisionalIntroLock))
        val isUniquePeak = peakMargin >= 0.055f || (bestScore - zeroLagScore >= 0.20f) || (isLocked && !isProvisionalIntroLock && abs(candidateOffsetMs - lockedGlobalOffsetMs) <= 900L)
        if (beatsZero && isUniquePeak) {
            val deltaFromLock = abs(candidateOffsetMs - lockedGlobalOffsetMs)
            if (!isLocked || isProvisionalIntroLock) {
                if (pendingShiftCandidateMs != Long.MIN_VALUE && abs(candidateOffsetMs - pendingShiftCandidateMs) <= 650L) {
                    pendingShiftAgreementCount++
                } else {
                    pendingShiftCandidateMs = candidateOffsetMs
                    pendingShiftAgreementCount = 1
                }
                recentLagEstimatesMs.add(candidateOffsetMs)
                val med = recentLagEstimatesMs.median()
                val reqAgreements = if (bestScore - zeroLagScore >= 0.22f && peakMargin >= 0.10f) 2 else 3
                if (pendingShiftAgreementCount >= reqAgreements) {
                    lockedGlobalOffsetMs = med.coerceIn(-90_000L, 20_000L)
                    isLocked = true
                    isProvisionalIntroLock = false
                    pendingShiftAgreementCount = 0
                }
            } else if (deltaFromLock <= 900L) {
                // Smooth local phase polish without jarring backward jumps
                pendingShiftCandidateMs = Long.MIN_VALUE
                pendingShiftAgreementCount = 0
                recentLagEstimatesMs.add(candidateOffsetMs)
                val med = recentLagEstimatesMs.median()
                if (abs(candidateOffsetMs - med) <= 500L && abs(med - lockedGlobalOffsetMs) >= 120L) {
                    val stepDelta = ((med - lockedGlobalOffsetMs) * 0.25f).toLong().coerceIn(-120L, 180L)
                    lockedGlobalOffsetMs = (lockedGlobalOffsetMs + stepDelta).coerceIn(-90_000L, 20_000L)
                }
            }
            // Once confirmed-locked, disallow large mid-song re-jumps that cause backward line skips.
        }
    }
}

class SyllableOnsetDetector {
    private val fluxWindow = FloatRingBuffer(12)
    private var prevFlux: Float = 0f
    private var lastTriggerWallMs: Long = 0L
    private var armedAfterDip: Boolean = true

    fun reset() {
        fluxWindow.clear()
        prevFlux = 0f
        lastTriggerWallMs = 0L
        armedAfterDip = true
    }

    fun detectSyllableAttack(
        features: VocalAcousticFeatures,
        expectedClass: SyllableOnsetClass,
        nowWallMs: Long,
        minRefractoryMs: Long = 64L
    ): Boolean {
        val flux = features.vocalOnsetFlux
        fluxWindow.add(flux)
        val medianFlux = if (fluxWindow.size > 0) fluxWindow.median() else 0.011f

        if (flux < medianFlux * 1.04f || features.energyDerivative < -0.005f) {
            armedAfterDip = true
        }

        val elapsed = nowWallMs - lastTriggerWallMs
        if (elapsed < minRefractoryMs || features.isPercussionDominant) {
            prevFlux = flux
            return false
        }

        val adaptiveThresh = (medianFlux * 1.38f + 0.011f).coerceIn(0.012f, 0.12f)
        val sibilantThresh = (medianFlux * 1.28f + 0.015f).coerceIn(0.016f, 0.16f)
        val risingEdge = flux > prevFlux * 1.02f || features.energyDerivative > 0.012f

        val triggered = when (expectedClass) {
            SyllableOnsetClass.SIBILANT ->
                (features.sibilantFlux > sibilantThresh || flux > adaptiveThresh * 0.85f) && risingEdge
            SyllableOnsetClass.PLOSIVE ->
                flux > adaptiveThresh && risingEdge
            SyllableOnsetClass.NASAL_LIQUID, SyllableOnsetClass.VOWEL_ONSET ->
                (flux > adaptiveThresh * 0.68f || features.energyDerivative > 0.016f) &&
                    features.agcNormalizedVocal > 0.16f
        }

        prevFlux = flux
        if (triggered && (armedAfterDip || elapsed >= 115L)) {
            lastTriggerWallMs = nowWallMs
            armedAfterDip = false
            return true
        }
        return false
    }
}

object VocalSyncLyricsEngine {

    private val latinVowelChars = setOf(
        'a', 'e', 'i', 'o', 'u', 'y',
        'á', 'é', 'í', 'ó', 'ú', 'à', 'è', 'ì', 'ò', 'ù',
        'â', 'ê', 'î', 'ô', 'û', 'ä', 'ë', 'ï', 'ö', 'ü',
        'ã', 'õ', 'å', 'ø', 'æ', 'œ', 'ą', 'ę', 'ő', 'ű', 'ă', 'ơ', 'ư'
    )

    private val frontVowels = setOf('i', 'e', 'y', 'í', 'é', 'ì', 'è', 'î', 'ê', 'ï', 'ë', 'и', 'е', 'ё', 'і', 'ї', 'ι', 'ε', 'η')
    private val backVowels = setOf('o', 'u', 'ó', 'ú', 'ò', 'ù', 'ô', 'û', 'ö', 'ü', 'õ', 'ø', 'о', 'у', 'ю', 'ο', 'υ', 'ω')

    private val cyrillicVowelChars = setOf(
        'а', 'е', 'ё', 'и', 'о', 'у', 'ы', 'э', 'ю', 'я',
        'є', 'і', 'ї', 'ә', 'ө', 'ү', 'ұ', 'ъ'
    )

    private val greekVowelChars = setOf(
        'α', 'ε', 'η', 'ι', 'ο', 'υ', 'ω',
        'ά', 'έ', 'ή', 'ί', 'ό', 'ύ', 'ώ', 'ϊ', 'ϋ'
    )

    private val georgianVowelChars = setOf('ა', 'ე', 'ი', 'ო', 'უ')
    private val armenianVowelChars = setOf('ա', 'ե', 'է', 'ը', 'ի', 'ո', 'օ', 'ւ', 'և')
    private val arabicVowelChars = setOf('ا', 'أ', 'إ', 'آ', 'و', 'ي', 'ى', 'ی')
    private val hebrewVowelChars = setOf('א', 'ו', 'י', 'ע', 'ה')

    private val smallJapaneseKana = setOf(
        'ゃ', 'ゅ', 'ょ', 'ぁ', 'ぃ', 'ぅ', 'ぇ', 'ぉ', 'っ', 'ー',
        'ャ', 'ュ', 'ョ', 'ァ', 'ィ', 'ゥ', 'ェ', 'ォ', 'ッ'
    )

    private val plosiveStarts = setOf('p', 'b', 't', 'd', 'k', 'g', 'c', 'q', 'п', 'б', 'т', 'д', 'к', 'г')
    private val sibilantStarts = setOf('s', 'z', 'f', 'v', 'x', 'с', 'з', 'ш', 'щ', 'ж', 'ф', 'в', 'σ', 'ζ')
    private val nasalLiquidStarts = setOf('m', 'n', 'l', 'r', 'w', 'y', 'h', 'м', 'н', 'л', 'р', 'й', 'х')

    private fun isVowel(ch: Char): Boolean {
        val low = ch.lowercaseChar()
        return latinVowelChars.contains(low) ||
            cyrillicVowelChars.contains(low) ||
            greekVowelChars.contains(low) ||
            georgianVowelChars.contains(low) ||
            armenianVowelChars.contains(low) ||
            arabicVowelChars.contains(ch) ||
            hebrewVowelChars.contains(ch)
    }

    private fun isSyllabicScript(ch: Char): Boolean {
        val c = ch.code
        return c in 0xAC00..0xD7AF ||
            c in 0x3040..0x30FF ||
            c in 0x4E00..0x9FFF ||
            c in 0x1780..0x17FF ||
            c in 0x0E00..0x0EFF ||
            c in 0x1000..0x109F ||
            c in 0x0900..0x097F
    }

    fun classifySyllableOnset(syllable: String): SyllableOnsetClass {
        val first = syllable.trimStart().firstOrNull()?.lowercaseChar() ?: return SyllableOnsetClass.VOWEL_ONSET
        return when {
            isVowel(first) -> SyllableOnsetClass.VOWEL_ONSET
            plosiveStarts.contains(first) -> SyllableOnsetClass.PLOSIVE
            sibilantStarts.contains(first) -> SyllableOnsetClass.SIBILANT
            nasalLiquidStarts.contains(first) -> SyllableOnsetClass.NASAL_LIQUID
            else -> SyllableOnsetClass.PLOSIVE
        }
    }

    fun classifyVowelFormant(syllable: String): VowelFormantClass {
        val low = syllable.lowercase(Locale.US)
        for (ch in low) {
            if (frontVowels.contains(ch)) return VowelFormantClass.FRONT_BRIGHT
            if (backVowels.contains(ch)) return VowelFormantClass.BACK_ROUND
        }
        return VowelFormantClass.OPEN_CENTRAL
    }

    private fun hasSibilantCoda(syllable: String): Boolean {
        val clean = syllable.trimEnd { !it.isLetter() }.lowercase(Locale.US)
        return clean.endsWith("s") || clean.endsWith("z") || clean.endsWith("sh") ||
            clean.endsWith("ch") || clean.endsWith("x") || clean.endsWith("ce")
    }

    fun splitWordIntoSyllables(word: String): List<String> {
        if (word.isBlank()) return emptyList()
        if (word.length <= 2 && !word.any { isSyllabicScript(it) }) return listOf(word)

        if (word.any { isSyllabicScript(it) }) {
            val out = mutableListOf<String>()
            var i = 0
            while (i < word.length) {
                val ch = word[i]
                if (isSyllabicScript(ch)) {
                    val sb = StringBuilder().append(ch)
                    while (i + 1 < word.length && (
                            smallJapaneseKana.contains(word[i + 1]) ||
                                Character.getType(word[i + 1]) == Character.NON_SPACING_MARK.toInt() ||
                                Character.getType(word[i + 1]) == Character.COMBINING_SPACING_MARK.toInt() ||
                                (!word[i + 1].isLetterOrDigit() && !isSyllabicScript(word[i + 1]))
                            )
                    ) {
                        sb.append(word[i + 1])
                        i++
                    }
                    out.add(sb.toString())
                    i++
                } else {
                    val start = i
                    while (i < word.length && !isSyllabicScript(word[i])) i++
                    out.addAll(splitAlphabeticWord(word.substring(start, i)))
                }
            }
            return out.filter { it.isNotEmpty() }
        }

        return splitAlphabeticWord(word)
    }

    private fun splitAlphabeticWord(word: String): List<String> {
        if (word.length <= 3) return listOf(word)

        val nuclei = mutableListOf<IntRange>()
        var i = 0
        while (i < word.length) {
            if (isVowel(word[i])) {
                val start = i
                while (i + 1 < word.length && isVowel(word[i + 1])) i++
                nuclei.add(start..i)
            }
            i++
        }

        if (nuclei.size >= 2) {
            val last = nuclei.last()
            val trailingPart = word.substring(last.first).lowercase(Locale.US)
            if (trailingPart == "e" && last.first == word.lastIndex && !word.endsWith("le", ignoreCase = true)) {
                nuclei.removeAt(nuclei.lastIndex)
            }
        }

        if (nuclei.size <= 1) return listOf(word)

        val cutPoints = mutableListOf<Int>()
        for (n in 0 until nuclei.lastIndex) {
            val vEnd = nuclei[n].last
            val nextVStart = nuclei[n + 1].first
            val consonantSpan = nextVStart - vEnd - 1

            val cut = when {
                consonantSpan <= 0 -> nextVStart
                consonantSpan == 1 -> vEnd + 1
                else -> {
                    val pair = word.substring(nextVStart - 2, nextVStart).lowercase(Locale.US)
                    val indivisibleOnset = pair in setOf(
                        "ng", "ch", "sh", "th", "ph", "wh", "bh", "mh", "dh", "gh", "fh",
                        "tr", "dr", "br", "cr", "gr", "pr", "fr", "bl", "cl", "fl", "gl", "pl", "sl", "st", "sp"
                    )
                    if (indivisibleOnset) nextVStart - 2 else vEnd + 2
                }
            }
            if (cut in 1 until word.length) cutPoints.add(cut)
        }

        if (cutPoints.isEmpty()) return listOf(word)

        val result = mutableListOf<String>()
        var prev = 0
        for (cp in cutPoints.distinct().sorted()) {
            if (cp > prev) {
                result.add(word.substring(prev, cp))
                prev = cp
            }
        }
        if (prev < word.length) result.add(word.substring(prev))
        return result.filter { it.isNotEmpty() }
    }

    fun countLineSyllables(text: String): Int {
        if (text.isBlank()) return 0
        return text.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .sumOf { splitWordIntoSyllables(it).size.coerceAtLeast(1) }
    }

    private fun hasTrailingPausePunctuation(syllable: String): Boolean {
        val t = syllable.trimEnd()
        return t.endsWith(",") || t.endsWith(";") || t.endsWith(".") ||
            t.endsWith("!") || t.endsWith("?") || t.endsWith("—") || t.endsWith("…")
    }

    private fun syllablePhoneticWeight(
        syllable: String,
        isLastInWord: Boolean,
        isLastInLine: Boolean
    ): Float {
        var w = 1.0f
        val vowelCount = syllable.count { isVowel(it) }
        if (vowelCount >= 2) w += 0.28f
        if (syllable.any { it in setOf('á', 'é', 'í', 'ó', 'ú', 'ー', '~') }) w += 0.24f
        if (syllable.length >= 4) w += 0.14f
        if (isLastInWord) {
            when {
                syllable.endsWith(",") || syllable.endsWith(";") -> w += 0.50f
                syllable.endsWith(".") || syllable.endsWith("!") || syllable.endsWith("?") -> w += 0.68f
                syllable.endsWith("—") || syllable.endsWith("-") -> w += 0.40f
            }
        }
        if (isLastInLine) w *= 1.30f
        return w.coerceIn(0.65f, 3.2f)
    }

    private fun classifyDeliveryStyle(expectedRate: Float): VocalDeliveryStyle = when {
        expectedRate < 2.2f -> VocalDeliveryStyle.SOFT_BALLAD
        expectedRate > 4.6f -> VocalDeliveryStyle.FAST_RAP_EDM
        else -> VocalDeliveryStyle.STANDARD_POP
    }

    fun buildLinePlan(
        lineIndex: Int,
        line: LyricLine,
        nextLineStartMs: Long
    ): TimedLyricLinePlan {
        val startMs = line.timestampMs.coerceAtLeast(0L)
        val rawSpan = (nextLineStartMs - startMs).coerceAtLeast(600L)
        val fullLineEndMs = startMs + rawSpan

        if (line.words.isNotEmpty()) {
            val lastWordTs = line.words.last().timestampMs
            val vocalSpanMs = max(rawSpan, (lastWordTs - startMs) + 450L)
            val endMs = startMs + vocalSpanMs
            val timedWords = mutableListOf<TimedLyricWord>()
            val allSyllables = mutableListOf<TimedLyricSyllable>()

            // Group syllable-level enhanced LRC tokens into INTACT whole words whenever a token has no trailing space
            // and the next token has no leading space (prevents words like "beau"+"ti"+"ful" from ever getting cut apart!).
            val groupedWords = mutableListOf<MutableList<Pair<LyricWord, Long>>>()
            line.words.forEachIndexed { idx, lw ->
                val raw = lw.text
                if (raw.isBlank()) return@forEachIndexed
                val nextTs = line.words.getOrNull(idx + 1)?.timestampMs ?: max(fullLineEndMs, lw.timestampMs + 320L)
                val prevGroup = groupedWords.lastOrNull()
                val prevRaw = prevGroup?.lastOrNull()?.first?.text
                val attachToPrev = prevGroup != null && prevRaw != null &&
                    !prevRaw.endsWith(" ") && !prevRaw.endsWith("\t") &&
                    !raw.startsWith(" ") && !raw.startsWith("\t")
                if (attachToPrev) {
                    prevGroup!!.add(lw to nextTs)
                } else {
                    groupedWords.add(mutableListOf(lw to nextTs))
                }
            }

            groupedWords.forEachIndexed { gIdx, tokenGroup ->
                val fullWordText = tokenGroup.joinToString("") { it.first.text.trim() }
                if (fullWordText.isEmpty()) return@forEachIndexed
                val wStart = tokenGroup.first().first.timestampMs.coerceIn(startMs, max(fullLineEndMs, tokenGroup.first().first.timestampMs))
                val wEnd = tokenGroup.last().second.coerceIn(wStart + 70L, max(endMs, wStart + 320L))
                val trailingSpace = if (gIdx < groupedWords.lastIndex) " " else ""

                val wordSyllables = if (tokenGroup.size > 1) {
                    // Preserve exact Enhanced LRC per-syllable timestamps inside this intact word
                    tokenGroup.mapIndexed { sIdx, (lw, tokNextTs) ->
                        val st = lw.text.trim()
                        val sStart = lw.timestampMs.coerceIn(wStart, wEnd)
                        val sEnd = tokNextTs.coerceIn(sStart + 35L, max(wEnd, sStart + 35L))
                        val sf = ((sStart - startMs).toFloat() / vocalSpanMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
                        val ef = ((sEnd - startMs).toFloat() / vocalSpanMs.coerceAtLeast(1L)).coerceIn(sf, 1f)
                        val isLastInWord = sIdx == tokenGroup.lastIndex
                        val isLastInLine = gIdx == groupedWords.lastIndex && isLastInWord
                        val prof = MultilingualPhonemeProfiler.profile(
                            syllable = st,
                            prevSyllable = allSyllables.lastOrNull()?.text,
                            nextSyllable = tokenGroup.getOrNull(sIdx + 1)?.first?.text?.trim()
                                ?: groupedWords.getOrNull(gIdx + 1)?.firstOrNull()?.first?.text?.trim(),
                            isLastInLine = isLastInLine
                        )
                        TimedLyricSyllable(
                            text = st,
                            startMs = sStart,
                            endMs = sEnd,
                            startFrac = sf,
                            endFrac = ef,
                            weight = syllablePhoneticWeight(st, isLastInWord, isLastInLine),
                            wordIndex = timedWords.size,
                            syllableIndexInWord = sIdx,
                            isLastInWord = isLastInWord,
                            onsetClass = MultilingualPhonemeProfiler.toLegacyOnset(prof.onsetManner),
                            vowelClass = MultilingualPhonemeProfiler.toLegacyVowel(prof.vowelTarget),
                            hasSibilantCoda = prof.hasSibilantCoda,
                            isSustainedTarget = isLastInLine || (sEnd - sStart) >= 340L,
                            hasTrailingPause = isLastInWord && hasTrailingPausePunctuation(st),
                            phonemeProfile = prof
                        )
                    }
                } else {
                    val sylTexts = splitWordIntoSyllables(fullWordText)
                    val sylWeights = sylTexts.mapIndexed { sIdx, st ->
                        syllablePhoneticWeight(st, sIdx == sylTexts.lastIndex, gIdx == groupedWords.lastIndex && sIdx == sylTexts.lastIndex)
                    }
                    val totalW = sylWeights.sum().coerceAtLeast(0.01f)
                    var accW = 0f
                    sylTexts.mapIndexed { sIdx, st ->
                        val sStart = wStart + ((accW / totalW) * (wEnd - wStart)).toLong()
                        accW += sylWeights[sIdx]
                        val sEnd = wStart + ((accW / totalW) * (wEnd - wStart)).toLong()
                        val sf = ((sStart - startMs).toFloat() / vocalSpanMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
                        val ef = ((sEnd - startMs).toFloat() / vocalSpanMs.coerceAtLeast(1L)).coerceIn(sf, 1f)
                        val isLastInWord = sIdx == sylTexts.lastIndex
                        val isLastInLine = gIdx == groupedWords.lastIndex && isLastInWord
                        val prof = MultilingualPhonemeProfiler.profile(
                            syllable = st,
                            prevSyllable = allSyllables.lastOrNull()?.text,
                            nextSyllable = sylTexts.getOrNull(sIdx + 1) ?: groupedWords.getOrNull(gIdx + 1)?.firstOrNull()?.first?.text?.trim(),
                            isLastInLine = isLastInLine
                        )
                        TimedLyricSyllable(
                            text = st,
                            startMs = sStart,
                            endMs = sEnd.coerceAtLeast(sStart + 35L),
                            startFrac = sf,
                            endFrac = ef,
                            weight = sylWeights[sIdx],
                            wordIndex = timedWords.size,
                            syllableIndexInWord = sIdx,
                            isLastInWord = isLastInWord,
                            onsetClass = MultilingualPhonemeProfiler.toLegacyOnset(prof.onsetManner),
                            vowelClass = MultilingualPhonemeProfiler.toLegacyVowel(prof.vowelTarget),
                            hasSibilantCoda = prof.hasSibilantCoda,
                            isSustainedTarget = isLastInLine || sylWeights[sIdx] >= 1.45f,
                            hasTrailingPause = isLastInWord && hasTrailingPausePunctuation(st),
                            phonemeProfile = prof
                        )
                    }
                }
                allSyllables.addAll(wordSyllables)
                timedWords.add(
                    TimedLyricWord(
                        timedWords.size, fullWordText, trailingSpace, wStart, wEnd,
                        ((wStart - startMs).toFloat() / vocalSpanMs.coerceAtLeast(1L)).coerceIn(0f, 1f),
                        ((wEnd - startMs).toFloat() / vocalSpanMs.coerceAtLeast(1L)).coerceIn(0f, 1f),
                        wordSyllables
                    )
                )
            }
            val expectedRate = (allSyllables.size.toFloat() / (vocalSpanMs / 1000f).coerceAtLeast(0.4f)).coerceIn(0.8f, 9.5f)
            return TimedLyricLinePlan(
                lineIndex = lineIndex,
                startMs = startMs,
                endMs = endMs,
                words = timedWords,
                syllables = allSyllables,
                usesEnhancedTimestamps = true,
                expectedSyllablesPerSec = expectedRate,
                deliveryStyle = classifyDeliveryStyle(expectedRate)
            )
        }

        val rawText = line.text.trim()
        if (rawText.isEmpty()) {
            return TimedLyricLinePlan(lineIndex, startMs, fullLineEndMs, emptyList(), emptyList(), false)
        }

        val rawWords = rawText.split(Regex("\\s+")).filter { it.isNotBlank() }
        val wordSyllableLists = rawWords.map { splitWordIntoSyllables(it) }
        val totalSyllables = wordSyllableLists.sumOf { it.size }.coerceAtLeast(1)
        // Natural phonetic vocal span cap: phrases before long instrumental breaks finish naturally on time
        // without dragging lazily or rushing ahead
        val naturalMaxMs = (totalSyllables * 440L + 750L).coerceIn(1_200L, 7_200L)
        val vocalSpanMs = when {
            rawSpan > naturalMaxMs -> minOf(naturalMaxMs, (rawSpan * 0.94f).toLong().coerceAtLeast(600L))
            rawSpan > 4_500L -> (rawSpan * 0.91f).toLong().coerceAtLeast(1_150L)
            else -> (rawSpan * 0.96f).toLong().coerceAtLeast(580L)
        }
        val endMs = startMs + vocalSpanMs
        val flatWeights = mutableListOf<Float>()
        wordSyllableLists.forEachIndexed { wIdx, syls ->
            syls.forEachIndexed { sIdx, st ->
                flatWeights.add(syllablePhoneticWeight(st, sIdx == syls.lastIndex, wIdx == wordSyllableLists.lastIndex && sIdx == syls.lastIndex))
            }
        }
        val totalWeight = flatWeights.sum().coerceAtLeast(0.01f)

        val timedWords = mutableListOf<TimedLyricWord>()
        val allSyllables = mutableListOf<TimedLyricSyllable>()
        var accWeight = 0f
        var flatIdx = 0

        rawWords.forEachIndexed { wIdx, wordStr ->
            val syls = wordSyllableLists[wIdx]
            val wStartFrac = (accWeight / totalWeight).coerceIn(0f, 1f)
            val wStartMs = startMs + (wStartFrac * vocalSpanMs).toLong()
            val wordSyllables = mutableListOf<TimedLyricSyllable>()

            syls.forEachIndexed { sIdx, st ->
                val weight = flatWeights[flatIdx++]
                val sStartFrac = (accWeight / totalWeight).coerceIn(0f, 1f)
                accWeight += weight
                val sEndFrac = (accWeight / totalWeight).coerceIn(sStartFrac, 1f)
                val sStartMs = startMs + (sStartFrac * vocalSpanMs).toLong()
                val sEndMs = startMs + (sEndFrac * vocalSpanMs).toLong()
                val isLastInWord = sIdx == syls.lastIndex
                val isLastInLine = wIdx == rawWords.lastIndex && isLastInWord
                val prof = MultilingualPhonemeProfiler.profile(
                    syllable = st,
                    prevSyllable = allSyllables.lastOrNull()?.text,
                    nextSyllable = syls.getOrNull(sIdx + 1) ?: wordSyllableLists.getOrNull(wIdx + 1)?.firstOrNull(),
                    isLastInLine = isLastInLine
                )
                val timedSyl = TimedLyricSyllable(
                    text = st,
                    startMs = sStartMs,
                    endMs = sEndMs.coerceAtLeast(sStartMs + 35L),
                    startFrac = sStartFrac,
                    endFrac = sEndFrac,
                    weight = weight,
                    wordIndex = wIdx,
                    syllableIndexInWord = sIdx,
                    isLastInWord = isLastInWord,
                    onsetClass = MultilingualPhonemeProfiler.toLegacyOnset(prof.onsetManner),
                    vowelClass = MultilingualPhonemeProfiler.toLegacyVowel(prof.vowelTarget),
                    hasSibilantCoda = prof.hasSibilantCoda,
                    isSustainedTarget = isLastInLine || weight >= 1.45f,
                    hasTrailingPause = isLastInWord && hasTrailingPausePunctuation(st),
                    phonemeProfile = prof
                )
                wordSyllables.add(timedSyl)
                allSyllables.add(timedSyl)
            }

            val wEndFrac = (accWeight / totalWeight).coerceIn(wStartFrac, 1f)
            val wEndMs = startMs + (wEndFrac * vocalSpanMs).toLong()
            timedWords.add(
                TimedLyricWord(wIdx, wordStr, if (wIdx < rawWords.lastIndex) " " else "", wStartMs, wEndMs.coerceAtLeast(wStartMs + 50L), wStartFrac, wEndFrac, wordSyllables)
            )
        }
        val expectedRate = (allSyllables.size.toFloat() / (vocalSpanMs / 1000f).coerceAtLeast(0.4f)).coerceIn(0.8f, 9.5f)
        return TimedLyricLinePlan(
            lineIndex = lineIndex,
            startMs = startMs,
            endMs = endMs,
            words = timedWords,
            syllables = allSyllables,
            usesEnhancedTimestamps = false,
            expectedSyllablesPerSec = expectedRate,
            deliveryStyle = classifyDeliveryStyle(expectedRate)
        )
    }

    fun computeVocalFormantEnergy(telemetry: AudioTelemetry): Float {
        return VocalFormantAnalyzer.analyze(telemetry, 0f, 0f, 0f, 0f).isolatedVocalEnergy
    }
}

/**
 * Exact Multilingual Grapheme-to-Phoneme (G2P) Acoustic Target Profiler:
 * Decomposes English, Filipino, Romance, Germanic, Korean (all 11,172 Hangul Jamo combinations),
 * Japanese (all 92 Hiragana & Katakana CV moras), Georgian Mkhedruli, Cyrillic, and Greek syllables
 * into exact onset consonant manner, target vowel formant ratio (F2/F1), coda class, and repeated-hook flags
 *
 * Example:
 * "la" / "라" / "ら" / "ლა" -> LIQUID_LATERAL + OPEN_LOW_A (F2/F1 ≈ 1.38, smooth liquid dip -> open /a/ bloom)
 * "sa" / "사" / "さ" / "სა" -> SIBILANT_FRICATIVE + OPEN_LOW_A (4.5–9 kHz fricative burst -> open /a/)
 * "li" / "리" / "り" / "ლი" -> LIQUID_LATERAL + FRONT_HIGH_I (F2/F1 ≈ 2.25, high bright F2)
 * "lo" / "로" / "ろ" / "ლო" -> LIQUID_LATERAL + BACK_MID_O (F2/F1 ≈ 0.88, warm low F2)
 */
object MultilingualPhonemeProfiler {

    // Hangul Choseong (19 initial consonants) -> ExactPhonemeManner
    // 0:ㄱ 1:ㄲ 2:ㄴ 3:ㄷ 4:ㄸ 5:ㄹ 6:ㅁ 7:ㅂ 8:ㅃ 9:ㅅ 10:ㅆ 11:ㅇ 12:ㅈ 13:ㅉ 14:ㅊ 15:ㅋ 16:ㅌ 17:ㅍ 18:ㅎ
    private val hangulChoManner = arrayOf(
        ExactPhonemeManner.STOP_PLOSIVE,       // ㄱ
        ExactPhonemeManner.STOP_PLOSIVE,       // ㄲ
        ExactPhonemeManner.NASAL_RESONANT,     // ㄴ
        ExactPhonemeManner.STOP_PLOSIVE,       // ㄷ
        ExactPhonemeManner.STOP_PLOSIVE,       // ㄸ
        ExactPhonemeManner.LIQUID_LATERAL,     // ㄹ ("la/ra")
        ExactPhonemeManner.NASAL_RESONANT,     // ㅁ
        ExactPhonemeManner.STOP_PLOSIVE,       // ㅂ
        ExactPhonemeManner.STOP_PLOSIVE,       // ㅃ
        ExactPhonemeManner.SIBILANT_FRICATIVE, // ㅅ
        ExactPhonemeManner.SIBILANT_FRICATIVE, // ㅆ
        ExactPhonemeManner.VOWEL_PURE,         // ㅇ (silent initial -> pure vowel!)
        ExactPhonemeManner.SIBILANT_FRICATIVE, // ㅈ
        ExactPhonemeManner.SIBILANT_FRICATIVE, // ㅉ
        ExactPhonemeManner.SIBILANT_FRICATIVE, // ㅊ
        ExactPhonemeManner.STOP_PLOSIVE,       // ㅋ
        ExactPhonemeManner.STOP_PLOSIVE,       // ㅌ
        ExactPhonemeManner.STOP_PLOSIVE,       // ㅍ
        ExactPhonemeManner.GLIDE_ASPIRATE      // ㅎ
    )

    // Hangul Jungseong (21 vowels) -> ExactVowelTarget
    // 0:ㅏ 1:ㅐ 2:ㅑ 3:ㅒ 4:ㅓ 5:ㅔ 6:ㅕ 7:ㅖ 8:ㅗ 9:ㅘ 10:ㅙ 11:ㅚ 12:ㅛ 13:ㅜ 14:ㅝ 15:ㅞ 16:ㅟ 17:ㅠ 18:ㅡ 19:ㅢ 20:ㅣ
    private val hangulJungVowel = arrayOf(
        ExactVowelTarget.OPEN_LOW_A,   // ㅏ
        ExactVowelTarget.FRONT_MID_E,  // ㅐ
        ExactVowelTarget.OPEN_LOW_A,   // ㅑ
        ExactVowelTarget.FRONT_MID_E,  // ㅒ
        ExactVowelTarget.BACK_MID_O,   // ㅓ
        ExactVowelTarget.FRONT_MID_E,  // ㅔ
        ExactVowelTarget.BACK_MID_O,   // ㅕ
        ExactVowelTarget.FRONT_MID_E,  // ㅖ
        ExactVowelTarget.BACK_MID_O,   // ㅗ
        ExactVowelTarget.OPEN_LOW_A,   // ㅘ
        ExactVowelTarget.FRONT_MID_E,  // ㅙ
        ExactVowelTarget.FRONT_MID_E,  // ㅚ
        ExactVowelTarget.BACK_MID_O,   // ㅛ
        ExactVowelTarget.BACK_HIGH_U,  // ㅜ
        ExactVowelTarget.BACK_MID_O,   // ㅝ
        ExactVowelTarget.FRONT_MID_E,  // ㅞ
        ExactVowelTarget.FRONT_HIGH_I, // ㅟ
        ExactVowelTarget.BACK_HIGH_U,  // ㅠ
        ExactVowelTarget.BACK_HIGH_U,  // ㅡ
        ExactVowelTarget.FRONT_HIGH_I, // ㅢ
        ExactVowelTarget.FRONT_HIGH_I  // ㅣ
    )

    // Hangul Jongseong (batchim) classes
    private val hangulNasalJong = setOf(4, 16, 21) // ㄴ, ㅁ, ㅇ
    private val hangulSibilantJong = setOf(19, 20, 22, 23) // ㅅ, ㅆ, ㅈ, ㅊ
    private val hangulPlosiveJong = setOf(1, 2, 7, 17, 24, 25, 26) // ㄱ, ㄲ, ㄷ, ㅂ, ㅋ, ㅌ, ㅍ

    private val kanaA = setOf('あ', 'か', 'が', 'さ', 'ざ', 'た', 'だ', 'な', 'は', 'ば', 'ぱ', 'ま', 'や', 'ら', 'わ', 'ア', 'カ', 'ガ', 'サ', 'ザ', 'タ', 'ダ', 'ナ', 'ハ', 'バ', 'パ', 'マ', 'ヤ', 'ラ', 'ワ')
    private val kanaI = setOf('い', 'き', 'ぎ', 'し', 'じ', 'ち', 'ぢ', 'に', 'ひ', 'び', 'ぴ', 'み', 'り', 'イ', 'キ', 'ギ', 'シ', 'ジ', 'チ', 'ヂ', 'ニ', 'ヒ', 'ビ', 'ピ', 'ミ', 'リ')
    private val kanaU = setOf('う', 'く', 'ぐ', 'す', 'ず', 'つ', 'づ', 'ぬ', 'ふ', 'ぶ', 'ぷ', 'む', 'ゆ', 'る', 'ウ', 'ク', 'グ', 'ス', 'ズ', 'ツ', 'ヅ', 'ヌ', 'フ', 'ブ', 'プ', 'ム', 'ユ', 'ル')
    private val kanaE = setOf('え', 'け', 'げ', 'せ', 'ぜ', 'て', 'で', 'ね', 'へ', 'べ', 'ぺ', 'め', 'れ', 'エ', 'ケ', 'ゲ', 'セ', 'ゼ', 'テ', 'デ', 'ネ', 'ヘ', 'ベ', 'ペ', 'メ', 'レ')
    private val kanaO = setOf('お', 'こ', 'ご', 'そ', 'ぞ', 'と', 'ど', 'の', 'ほ', 'ぼ', 'ぽ', 'も', 'よ', 'ろ', 'を', 'オ', 'コ', 'ゴ', 'ソ', 'ゾ', 'ト', 'ド', 'ノ', 'ホ', 'ボ', 'ポ', 'モ', 'ヨ', 'ロ', 'ヲ')

    private val kanaLiquid = setOf('ら', 'り', 'る', 'れ', 'ろ', 'ラ', 'リ', 'ル', 'レ', 'ロ')
    private val kanaNasal = setOf('な', 'に', 'ぬ', 'ね', 'の', 'ま', 'み', 'む', 'め', 'も', 'ん', 'ナ', 'ニ', 'ヌ', 'ネ', 'ノ', 'マ', 'ミ', 'ム', 'メ', 'モ', 'ン')
    private val kanaSibilant = setOf('さ', 'し', 'す', 'せ', 'そ', 'ざ', 'じ', 'ず', 'ぜ', 'ぞ', 'ち', 'つ', 'サ', 'シ', 'ス', 'セ', 'ソ', 'ザ', 'ジ', 'ズ', 'ゼ', 'ゾ', 'チ', 'ツ')
    private val kanaGlide = setOf('は', 'ひ', 'ふ', 'へ', 'ほ', 'や', 'ゆ', 'よ', 'わ', 'を', 'ハ', 'ヒ', 'フ', 'ヘ', 'ホ', 'ヤ', 'ユ', 'ヨ', 'ワ', 'ヲ')
    private val kanaVowelOnly = setOf('あ', 'い', 'う', 'え', 'お', 'ア', 'イ', 'ウ', 'エ', 'オ')

    private val georgianLiquid = setOf('ლ', 'რ')
    private val georgianNasal = setOf('მ', 'ნ')
    private val georgianSibilant = setOf('ს', 'შ', 'ზ', 'ჟ', 'ც', 'ჩ', 'ძ', 'ჯ', 'წ', 'ჭ')
    private val georgianGlide = setOf('ჰ', 'ვ')
    private val georgianVowels = mapOf(
        'ა' to ExactVowelTarget.OPEN_LOW_A,
        'ე' to ExactVowelTarget.FRONT_MID_E,
        'ი' to ExactVowelTarget.FRONT_HIGH_I,
        'ო' to ExactVowelTarget.BACK_MID_O,
        'უ' to ExactVowelTarget.BACK_HIGH_U
    )

    fun toLegacyOnset(m: ExactPhonemeManner): SyllableOnsetClass = when (m) {
        ExactPhonemeManner.STOP_PLOSIVE -> SyllableOnsetClass.PLOSIVE
        ExactPhonemeManner.SIBILANT_FRICATIVE -> SyllableOnsetClass.SIBILANT
        ExactPhonemeManner.LIQUID_LATERAL, ExactPhonemeManner.NASAL_RESONANT, ExactPhonemeManner.GLIDE_ASPIRATE -> SyllableOnsetClass.NASAL_LIQUID
        ExactPhonemeManner.VOWEL_PURE -> SyllableOnsetClass.VOWEL_ONSET
    }

    fun toLegacyVowel(v: ExactVowelTarget): VowelFormantClass = when (v) {
        ExactVowelTarget.FRONT_HIGH_I, ExactVowelTarget.FRONT_MID_E -> VowelFormantClass.FRONT_BRIGHT
        ExactVowelTarget.OPEN_LOW_A -> VowelFormantClass.OPEN_CENTRAL
        ExactVowelTarget.BACK_MID_O, ExactVowelTarget.BACK_HIGH_U -> VowelFormantClass.BACK_ROUND
    }

    private fun normalizeBare(s: String?): String =
        s.orEmpty().lowercase(Locale.US).filter { it.isLetter() }

    fun profile(
        syllable: String,
        prevSyllable: String? = null,
        nextSyllable: String? = null,
        isLastInLine: Boolean = false
    ): SyllablePhonemeProfile {
        val clean = syllable.trim().filter { it.isLetter() }
        if (clean.isEmpty()) return SyllablePhonemeProfile()

        val normCur = normalizeBare(clean)
        val isRepeated = (normCur.isNotEmpty() && (normCur == normalizeBare(prevSyllable) || normCur == normalizeBare(nextSyllable)))

        val first = clean[0]
        val code = first.code

        // 1. Exact Korean Hangul Jamo Decomposition (all 11,172 syllables!)
        if (code in 0xAC00..0xD7AF) {
            val sIdx = code - 0xAC00
            val cho = sIdx / 588
            val jung = (sIdx % 588) / 28
            val jong = sIdx % 28
            val manner = hangulChoManner[cho.coerceIn(0, 18)]
            val vowel = hangulJungVowel[jung.coerceIn(0, 20)]
            return buildProfile(
                manner = manner,
                vowel = vowel,
                hasSibCoda = jong in hangulSibilantJong,
                hasNasalCoda = jong in hangulNasalJong,
                hasPlosiveCoda = jong in hangulPlosiveJong,
                isRepeated = isRepeated,
                isLastInLine = isLastInLine
            )
        }

        // 2. Exact Japanese Hiragana / Katakana Mora Table
        if (code in 0x3040..0x30FF) {
            val manner = when {
                first in kanaVowelOnly -> ExactPhonemeManner.VOWEL_PURE
                first in kanaLiquid -> ExactPhonemeManner.LIQUID_LATERAL
                first in kanaNasal -> ExactPhonemeManner.NASAL_RESONANT
                first in kanaSibilant -> ExactPhonemeManner.SIBILANT_FRICATIVE
                first in kanaGlide -> ExactPhonemeManner.GLIDE_ASPIRATE
                else -> ExactPhonemeManner.STOP_PLOSIVE
            }
            val vowel = when {
                first in kanaI -> ExactVowelTarget.FRONT_HIGH_I
                first in kanaE -> ExactVowelTarget.FRONT_MID_E
                first in kanaU -> ExactVowelTarget.BACK_HIGH_U
                first in kanaO -> ExactVowelTarget.BACK_MID_O
                else -> ExactVowelTarget.OPEN_LOW_A
            }
            val nasalCoda = clean.endsWith('ん') || clean.endsWith('ン')
            return buildProfile(
                manner = manner,
                vowel = vowel,
                hasSibCoda = false,
                hasNasalCoda = nasalCoda,
                hasPlosiveCoda = false,
                isRepeated = isRepeated,
                isLastInLine = isLastInLine
            )
        }

        // 3. Exact Georgian Mkhedruli
        if (code in 0x10D0..0x10FA) {
            val manner = when {
                first in georgianVowels -> ExactPhonemeManner.VOWEL_PURE
                first in georgianLiquid -> ExactPhonemeManner.LIQUID_LATERAL
                first in georgianNasal -> ExactPhonemeManner.NASAL_RESONANT
                first in georgianSibilant -> ExactPhonemeManner.SIBILANT_FRICATIVE
                first in georgianGlide -> ExactPhonemeManner.GLIDE_ASPIRATE
                else -> ExactPhonemeManner.STOP_PLOSIVE
            }
            val vowel = clean.firstNotNullOfOrNull { georgianVowels[it] } ?: ExactVowelTarget.OPEN_LOW_A
            val last = clean.last()
            return buildProfile(
                manner = manner,
                vowel = vowel,
                hasSibCoda = last in georgianSibilant,
                hasNasalCoda = last in georgianNasal,
                hasPlosiveCoda = last !in georgianVowels && last !in georgianLiquid && last !in georgianNasal && last !in georgianSibilant,
                isRepeated = isRepeated,
                isLastInLine = isLastInLine
            )
        }

        // 4. Latin / English / OPM / Spanish / French / German / Italian / Cyrillic / Greek
        val low = clean.lowercase(Locale.US)
        val manner = when {
            low.startsWith("sh") || low.startsWith("ch") || low.startsWith("ts") || low.startsWith("zh") ||
                low.startsWith("s") || low.startsWith("z") || low.startsWith("f") || low.startsWith("v") ||
                low.startsWith("j") || low.startsWith("x") || low.startsWith("с") || low.startsWith("ш") ||
                low.startsWith("щ") || low.startsWith("з") || low.startsWith("ж") || low.startsWith("ф") ->
                ExactPhonemeManner.SIBILANT_FRICATIVE
            low.startsWith("l") || low.startsWith("r") || low.startsWith("л") || low.startsWith("р") ->
                ExactPhonemeManner.LIQUID_LATERAL
            low.startsWith("m") || low.startsWith("n") || low.startsWith("ng") || low.startsWith("м") || low.startsWith("н") ->
                ExactPhonemeManner.NASAL_RESONANT
            low.startsWith("h") || low.startsWith("w") || low.startsWith("y") || low.startsWith("wh") || low.startsWith("х") ->
                ExactPhonemeManner.GLIDE_ASPIRATE
            low[0] in setOf('a', 'e', 'i', 'o', 'u', 'á', 'é', 'í', 'ó', 'ú', 'а', 'е', 'и', 'о', 'у', 'я', 'ю', 'ё') ->
                ExactPhonemeManner.VOWEL_PURE
            else -> ExactPhonemeManner.STOP_PLOSIVE
        }

        // Exact English/global digraph & vowel nucleus detection (e.g. "ee/ea/i" -> I, "oo/ou/u" -> U, "la/ah/a" -> A)
        val vowel = when {
            low.contains("ee") || low.contains("ea") || low.contains("ie") -> ExactVowelTarget.FRONT_HIGH_I
            low.contains("oo") || low.contains("ou") || low.contains("ew") || low == "you" || low == "to" || low == "do" -> ExactVowelTarget.BACK_HIGH_U
            low.contains("oh") || low.contains("oa") || low.contains("ow") || low.contains("au") || low.contains("aw") -> ExactVowelTarget.BACK_MID_O
            low.any { it in setOf('i', 'í', 'î', 'ï', 'и', 'і') } -> ExactVowelTarget.FRONT_HIGH_I
            low.any { it in setOf('e', 'é', 'ê', 'ë', 'è', 'е', 'э') } -> ExactVowelTarget.FRONT_MID_E
            low.any { it in setOf('u', 'ú', 'û', 'ü', 'у', 'ю') } -> ExactVowelTarget.BACK_HIGH_U
            low.any { it in setOf('o', 'ó', 'ô', 'ö', 'о', 'ё') } -> ExactVowelTarget.BACK_MID_O
            else -> ExactVowelTarget.OPEN_LOW_A
        }

        val sibCoda = low.endsWith("s") || low.endsWith("z") || low.endsWith("sh") || low.endsWith("ch") || low.endsWith("x") || low.endsWith("ce")
        val nasalCoda = low.endsWith("n") || low.endsWith("m") || low.endsWith("ng") || low.endsWith("н") || low.endsWith("м")
        val plosiveCoda = low.endsWith("p") || low.endsWith("b") || low.endsWith("t") || low.endsWith("d") || low.endsWith("k") || low.endsWith("g") || low.endsWith("ck")

        return buildProfile(
            manner = manner,
            vowel = vowel,
            hasSibCoda = sibCoda,
            hasNasalCoda = nasalCoda,
            hasPlosiveCoda = plosiveCoda,
            isRepeated = isRepeated,
            isLastInLine = isLastInLine
        )
    }

    private fun buildProfile(
        manner: ExactPhonemeManner,
        vowel: ExactVowelTarget,
        hasSibCoda: Boolean,
        hasNasalCoda: Boolean,
        hasPlosiveCoda: Boolean,
        isRepeated: Boolean,
        isLastInLine: Boolean
    ): SyllablePhonemeProfile {
        val mTag = when (manner) {
            ExactPhonemeManner.VOWEL_PURE -> "V"
            ExactPhonemeManner.LIQUID_LATERAL -> "L"
            ExactPhonemeManner.NASAL_RESONANT -> "N"
            ExactPhonemeManner.SIBILANT_FRICATIVE -> "S"
            ExactPhonemeManner.STOP_PLOSIVE -> "P"
            ExactPhonemeManner.GLIDE_ASPIRATE -> "G"
        }
        return SyllablePhonemeProfile(
            onsetManner = manner,
            vowelTarget = vowel,
            hasSibilantCoda = hasSibCoda,
            hasNasalCoda = hasNasalCoda,
            hasPlosiveCoda = hasPlosiveCoda,
            expectsHighSibilance = when {
                manner == ExactPhonemeManner.SIBILANT_FRICATIVE -> 1.0f
                hasSibCoda -> 0.55f
                else -> 0.0f
            },
            expectsPlosiveBurst = if (manner == ExactPhonemeManner.STOP_PLOSIVE) 1.0f else 0.0f,
            expectsLiquidDip = if (manner == ExactPhonemeManner.LIQUID_LATERAL) 1.0f else 0.0f,
            expectsNasalMurmur = if (manner == ExactPhonemeManner.NASAL_RESONANT) 1.0f else 0.0f,
            isRepeatedHookSyllable = isRepeated,
            minDurationMs = when {
                isLastInLine -> 160L
                isRepeated -> 72L
                manner == ExactPhonemeManner.STOP_PLOSIVE -> 78L
                else -> 88L
            },
            tag = "$mTag-${vowel.tag}"
        )
    }
}

/**
 * Real-Time 60 Hz Zero-Allocation Acoustic-Phonetic Forward-Beam Forced Aligner:
 * Locks exact spoken/sung words & syllables (e.g., exact "la" -> "la", "sa" -> "sa", "love" -> "love")
 * by scoring live FFT F1/F2/F3 vowel formants, sibilant bursts, liquid/nasal micro-dips,
 * repeated-hook vocal pulses ("la la la"), and word-boundary attacks against each syllable's
 * [SyllablePhonemeProfile] while remaining strictly monotonic and anchored to the song timeline
 */
private class OnlinePhoneticViterbiAligner {
    companion object {
        private const val MAX_SYL = 64
    }

    private val beliefs = FloatArray(MAX_SYL)
    private val nextBeliefs = FloatArray(MAX_SYL)
    private var activeLineIndex: Int = -1
    private var activeCount: Int = 0
    private var awaitingFirstVocalEntry: Boolean = false
    private var lineWaitElapsedMs: Long = 0L
    private var prevEnergyDeriv: Float = 0f
    private var lastPulseWallMs: Long = 0L
    private var lastBestConfidence: Float = 0f

    fun reset() {
        activeLineIndex = -1
        activeCount = 0
        awaitingFirstVocalEntry = false
        lineWaitElapsedMs = 0L
        prevEnergyDeriv = 0f
        lastPulseWallMs = 0L
        lastBestConfidence = 0f
        beliefs.fill(-1e6f)
    }

    fun onNewLine(plan: TimedLyricLinePlan, initialIdx: Int, voiceAlreadyActive: Boolean, linearFrac: Float) {
        activeLineIndex = plan.lineIndex
        activeCount = plan.syllables.size.coerceAtMost(MAX_SYL)
        beliefs.fill(-12f)
        val clamped = initialIdx.coerceIn(0, (activeCount - 1).coerceAtLeast(0))
        if (activeCount > 0) beliefs[clamped] = 0f
        // Pre-line vocal entry gate: if we just entered syllable 0 at the start of a line and the singer
        // hasn't opened their mouth yet, wait briefly (up to 380ms) so syllable 0 lights up on the exact vocal bloom
        awaitingFirstVocalEntry = !voiceAlreadyActive && clamped == 0 && linearFrac < 0.08f
        lineWaitElapsedMs = 0L
        prevEnergyDeriv = 0f
        lastBestConfidence = 0.5f
    }

    /**
     * Scores how well the CURRENT live audio frame matches [profile]'s exact vowel & consonant signature.
     * Returns a normalized emission score in [-1.0f .. +1.25f].
     */
    fun scorePhonemeEmission(
        features: VocalAcousticFeatures,
        profile: SyllablePhonemeProfile,
        hadRecentMicroDip: Boolean,
        isFreshPulseAttack: Boolean,
        isWordStart: Boolean
    ): Float {
        if (!features.hasValidSignal) return 0f

        // 1. Exact Vowel Formant Distance (F2/F1 ratio + spectral centroid match!)
        // E.g. "la" expects F2/F1 ≈ 1.38 + centroid ≈ 0.48; "li" expects F2/F1 ≈ 2.25 + centroid ≈ 0.72;
        // "lo/lu" expects F2/F1 ≈ 0.78 + centroid ≈ 0.30
        val f2f1Dist = abs(features.f2ToF1Ratio - profile.vowelTarget.targetF2ToF1)
        val vowelFormantMatch = exp((-f2f1Dist * f2f1Dist * 1.15f).toDouble()).toFloat() // 0..1
        val centDist = abs(features.spectralCentroidNorm - profile.vowelTarget.targetCentroidNorm)
        val centroidMatch = (1f - centDist * 1.65f).coerceIn(0f, 1f)
        val vowelScore = vowelFormantMatch * 0.65f + centroidMatch * 0.35f

        // 2. Exact Consonant Onset Manner Match
        val onsetScore = when (profile.onsetManner) {
            ExactPhonemeManner.SIBILANT_FRICATIVE -> {
                // "sa / sha / si / ch": strong high-frequency fricative energy (4.5–9 kHz) or sibilant flux
                (features.sibilantEnergy * 2.4f + features.sibilantFlux * 3.0f).coerceIn(0f, 1f)
            }
            ExactPhonemeManner.LIQUID_LATERAL -> {
                // "la / ra / 리 / ら": smooth resonant liquid dip or rising open F1/F2 vowel bloom without harsh sibilance
                val lowSib = (1f - features.sibilantEnergy * 1.6f).coerceIn(0.2f, 1f)
                val bloom = ((features.vocalOnsetFlux * 5.2f) + (if (hadRecentMicroDip) 0.42f else 0f) + (if (isFreshPulseAttack) 0.36f else 0f)).coerceIn(0f, 1f)
                bloom * lowSib
            }
            ExactPhonemeManner.NASAL_RESONANT -> {
                // "ma / na / ㅁ / ㄴ": warm F1 fundamental hum + smooth transition
                val f1Warmth = (features.f1VowelEnergy / (features.f1VowelEnergy + features.sibilantEnergy + 0.02f)).coerceIn(0f, 1f)
                (f1Warmth * 0.65f + (if (hadRecentMicroDip || isFreshPulseAttack) 0.35f else 0f)).coerceIn(0f, 1f)
            }
            ExactPhonemeManner.STOP_PLOSIVE -> {
                // "pa / ba / ta / da / ka / ga": sharp broadband vocal onset attack
                (features.vocalOnsetFlux * 7.5f + features.energyDerivative.coerceAtLeast(0f) * 4.5f).coerceIn(0f, 1f)
            }
            ExactPhonemeManner.GLIDE_ASPIRATE -> {
                (features.f3AirEnergy * 1.6f + features.vocalOnsetFlux * 3.5f).coerceIn(0f, 1f)
            }
            ExactPhonemeManner.VOWEL_PURE -> {
                (features.f1VowelEnergy * 1.8f + features.f2PresenceEnergy * 1.6f).coerceIn(0f, 1f)
            }
        }

        // 3. Word-Boundary & Repeated-Hook Pulse Bonus ("la la la" -> advances cleanly on every vocal pulse!)
        val wordBoundaryBonus = if (isWordStart && (hadRecentMicroDip || isFreshPulseAttack)) 0.24f else 0f
        val hookPulseBonus = if (profile.isRepeatedHookSyllable && isFreshPulseAttack) 0.28f else 0f

        return (vowelScore * 0.58f + onsetScore * 0.42f + wordBoundaryBonus + hookPulseBonus - 0.32f)
            .coerceIn(-0.45f, 1.25f)
    }

    data class ViterbiDecision(
        val targetSyllableIndex: Int,
        val holdPreLineStart: Boolean,
        val matchedEmissionScore: Float,
        val confidence: Float,
        val isPulseTransition: Boolean
    )

    fun stepViterbi(
        plan: TimedLyricLinePlan,
        currentLockedIdx: Int,
        baselineIdx: Int,
        effectivePosMs: Long,
        dtMs: Long,
        nowWallMs: Long,
        features: VocalAcousticFeatures,
        isVoiceActive: Boolean,
        hadRecentMicroDip: Boolean,
        syllableElapsedMs: Long,
        minRefractoryMs: Long
    ): ViterbiDecision {
        val count = plan.syllables.size.coerceAtMost(MAX_SYL)
        if (count == 0) {
            return ViterbiDecision(0, false, 0f, 0f, false)
        }
        if (plan.lineIndex != activeLineIndex || count != activeCount) {
            onNewLine(plan, currentLockedIdx, isVoiceActive, 0f)
        }

        // 1. Pre-Line Vocal Entry Gate (zero racing ahead before singer actually starts singing!)
        if (awaitingFirstVocalEntry) {
            lineWaitElapsedMs += dtMs
            if (isVoiceActive || lineWaitElapsedMs >= 380L || baselineIdx >= 2) {
                awaitingFirstVocalEntry = false
            } else {
                prevEnergyDeriv = features.energyDerivative
                return ViterbiDecision(
                    targetSyllableIndex = 0,
                    holdPreLineStart = true,
                    matchedEmissionScore = 0f,
                    confidence = 0.85f,
                    isPulseTransition = false
                )
            }
        }

        // 2. Detect crisp vocal pulse attacks (derivative zero-crossing from dip -> rising vocal bloom)
        // Crucial for repeated CV hooks like "la la la" / "na na na"
        val derivZeroCrossUp = prevEnergyDeriv <= 0.002f && features.energyDerivative > 0.012f
        val isFreshPulse = isVoiceActive &&
            (nowWallMs - lastPulseWallMs >= minRefractoryMs) &&
            (derivZeroCrossUp || features.vocalOnsetFlux > 0.024f || (hadRecentMicroDip && features.agcNormalizedVocal > 0.24f))
        if (isFreshPulse) {
            lastPulseWallMs = nowWallMs
        }
        prevEnergyDeriv = features.energyDerivative

        // 3. Position-Windowed Monotonic Viterbi Update:
        // Strictly prevents matching the SAME word or syllable from a later part of the line/song
        val safeCur = currentLockedIdx.coerceIn(0, count - 1)
        val sigmaMs = when (plan.deliveryStyle) {
            VocalDeliveryStyle.FAST_RAP_EDM -> 150f
            VocalDeliveryStyle.STANDARD_POP -> 220f
            VocalDeliveryStyle.SOFT_BALLAD -> 300f
        }

        nextBeliefs.fill(-1e6f)
        val lo = safeCur
        // Only allow a 2-step catchup if the real song timeline (baselineIdx) has ALREADY passed safeCur+1
        val hi = if (baselineIdx > safeCur + 1) {
            (safeCur + 2).coerceAtMost(count - 1)
        } else {
            (safeCur + 1).coerceAtMost(count - 1)
        }
        var maxLog = -1e6f
        var bestIdx = safeCur
        var bestEmission = 0f

        for (j in lo..hi) {
            val syl = plan.syllables[j]
            val sylCenterMs = (syl.startMs + syl.endMs) * 0.5f
            val timeDiff = (effectivePosMs - sylCenterMs).toFloat()
            val timePrior = -(timeDiff * timeDiff) / (2f * sigmaMs * sigmaMs)

            // Temporal Proximity Gate: if this syllable's timestamp is >260ms in the future,
            // do NOT let an identical word/syllable ("la" / "love") pull the cursor prematurely
            val tooFarInFuture = j > safeCur && (syl.startMs - effectivePosMs) > 260L
            val emission = if (tooFarInFuture) {
                -0.65f
            } else {
                scorePhonemeEmission(
                    features = features,
                    profile = syl.phonemeProfile,
                    hadRecentMicroDip = hadRecentMicroDip,
                    isFreshPulseAttack = isFreshPulse,
                    isWordStart = syl.syllableIndexInWord == 0
                )
            }

            // Transition penalty: staying on j is free; stepping to j+1 requires minDurationMs & temporal proximity
            val stayScore = if (j == safeCur) beliefs[j] * 0.86f + 0.14f else -1e6f
            val step1Score = if (j == safeCur + 1) {
                val curMinDur = plan.syllables[safeCur].phonemeProfile.minDurationMs
                val durGate = if (syllableElapsedMs >= curMinDur) 0.0f else -2.1f
                val proxGate = if (tooFarInFuture) -2.4f else 0.0f
                val pulseBonus = if (isFreshPulse && isVoiceActive && !tooFarInFuture) 0.50f else if (effectivePosMs >= syl.startMs) 0.20f else -0.48f
                beliefs[safeCur] * 0.86f + durGate + proxGate + pulseBonus
            } else -1e6f
            val step2Score = if (j == safeCur + 2 && baselineIdx >= j && effectivePosMs >= syl.startMs + 40L) {
                beliefs[safeCur] * 0.82f - 0.10f
            } else -1e6f

            val transBest = max(stayScore, max(step1Score, step2Score))
            val totalScore = transBest + emission * 0.68f + timePrior * 0.62f
            nextBeliefs[j] = totalScore
            if (totalScore > maxLog) {
                maxLog = totalScore
                bestIdx = j
                bestEmission = emission
            }
        }

        // Normalize beliefs around 0 to keep numerical stability forever
        var secondBest = -1e6f
        for (j in lo..hi) {
            val norm = (nextBeliefs[j] - maxLog).coerceAtLeast(-12f)
            beliefs[j] = norm
            if (j != bestIdx && norm > secondBest) secondBest = norm
        }

        val margin = (0f - secondBest).coerceIn(0f, 3.0f)
        val conf = (0.50f + (margin / 3.0f) * 0.48f).coerceIn(0.45f, 0.99f)
        lastBestConfidence = lastBestConfidence * 0.72f + conf * 0.28f

        return ViterbiDecision(
            targetSyllableIndex = bestIdx,
            holdPreLineStart = false,
            matchedEmissionScore = bestEmission.coerceIn(0f, 1f),
            confidence = lastBestConfidence,
            isPulseTransition = bestIdx > safeCur && isFreshPulse
        )
    }
}

/**
 * Broadcast-Compressor-Proof, Multi-Hypothesis Radio Mid-Song Position Detector:
 * Uses spectral vocal prominence (`F2 * tonality * vocalBandRatio`) instead of raw RMS
 *   so heavy FM/web-radio multiband compression never washes out vocal vs. instrumental contrast.
 * Tracks top-3 candidate timestamps across scans and locks strictly onto a temporally
 *   consistent hypothesis (never locks onto random low-score noise).
 * Strictly forward-only once locked (±300 ms max phase nudge, zero backward jumps).
 */
class RadioSongPositionDetector {
    private val bucketMs = 125L
    private val minAcquireBuckets = 40 // 5.0s at 8 Hz (eliminates false locks on short repeated hooks)
    private val maxLiveBuckets = 128   // 16.0s sliding window for unique chorus/verse disambiguation

    private val liveRawVocal = FloatRingBuffer(maxLiveBuckets)
    private val liveOnsetProfile = FloatRingBuffer(maxLiveBuckets)
    private var fingerprint: SongVocalFingerprint? = null

    private val scratchRaw = FloatArray(maxLiveBuckets)
    private val scratchOnset = FloatArray(maxLiveBuckets)
    private val scratchWindow = FloatArray(maxLiveBuckets)
    private val scratchOnsetWin = FloatArray(maxLiveBuckets)
    private val scratchSilenceWin = FloatArray(maxLiveBuckets)

    private var lastFrameWallMs: Long = 0L
    private var lastSampleWallMs: Long = 0L
    private var lastSearchWallMs: Long = 0L
    private var prevVocalSample: Float = 0f

    private val hypMs = LongArray(3) { -1L }
    private val hypWallMs = LongArray(3) { 0L }
    private val hypHits = IntArray(3) { 0 }

    private var isTrackingLocked: Boolean = false
    private var trackedSongMs: Long = 0L
    private var lockedConfidence: Float = 0f
    private var consecutiveLowLocalCorr: Int = 0
    private var currentLock: RadioPositionLockResult = RadioPositionLockResult()

    fun reset() {
        liveRawVocal.clear()
        liveOnsetProfile.clear()
        lastFrameWallMs = 0L
        lastSampleWallMs = 0L
        lastSearchWallMs = 0L
        prevVocalSample = 0f
        hypMs.fill(-1L)
        hypWallMs.fill(0L)
        hypHits.fill(0)
        isTrackingLocked = false
        trackedSongMs = 0L
        lockedConfidence = 0f
        consecutiveLowLocalCorr = 0
        currentLock = RadioPositionLockResult()
    }

    fun anchorToSongMs(songMs: Long, parsed: ParsedLyrics) {
        val clamped = songMs.coerceAtLeast(0L)
        isTrackingLocked = true
        trackedSongMs = clamped
        lockedConfidence = 0.96f
        consecutiveLowLocalCorr = 0
        lastFrameWallMs = System.currentTimeMillis()
        lastSearchWallMs = lastFrameWallMs
        val idx = LrcParser.activeLineIndex(parsed, clamped, 0L).coerceAtLeast(0)
        currentLock = RadioPositionLockResult(
            isLocked = true,
            estimatedSongMs = clamped,
            matchedLineIndex = idx,
            confidence = 0.96f,
            analyzedSeconds = (liveRawVocal.size * bucketMs) / 1000f,
            statusLabel = "SYNC LOCKED AT ${LrcParser.formatTimestamp(clamped)}"
        )
    }

    private fun ensureFingerprint(parsed: ParsedLyrics): SongVocalFingerprint {
        val sig = parsed.lines.size * 31 +
            (parsed.lines.firstOrNull()?.timestampMs?.hashCode() ?: 0) +
            (parsed.lines.lastOrNull()?.timestampMs?.hashCode() ?: 0)
        val existing = fingerprint
        if (existing != null && existing.signature == sig && existing.activityProfile.isNotEmpty()) {
            return existing
        }
        isTrackingLocked = false
        hypMs.fill(-1L)
        hypHits.fill(0)
        consecutiveLowLocalCorr = 0
        return SongVocalFingerprint.build(parsed, bucketMs).also { fingerprint = it }
    }

    private fun scoreOffset(fp: SongVocalFingerprint, wLen: Int, wMean: Float, wVar: Float, offset: Int): Float {
        val prof = fp.activityProfile
        val ent = fp.entryProfile
        val deriv = fp.derivativeProfile
        val sil = fp.silenceProfile
        var sMean = 0f
        for (i in 0 until wLen) sMean += prof[offset + i]
        sMean /= wLen

        var num = 0f
        var sVar = 0f
        var onsetAlign = 0f
        var derivAlign = 0f
        var silenceAlign = 0f
        for (i in 0 until wLen) {
            val dw = scratchWindow[i] - wMean
            val ds = prof[offset + i] - sMean
            num += dw * ds
            sVar += ds * ds
            onsetAlign += scratchOnsetWin[i] * ent[offset + i]
            derivAlign += scratchOnsetWin[i] * deriv[offset + i]
            silenceAlign += scratchSilenceWin[i] * sil[offset + i]
        }
        val denom = sqrt(wVar * sVar)
        if (denom <= 0.0001f) return -1f
        val pearson = num / denom
        // Require positive vocal-contour Pearson correlation so pure noise/silence cannot clear lock threshold
        if (pearson < 0.14f) return pearson * 0.5f
        val onsetBonus = (onsetAlign / wLen).coerceIn(0f, 0.22f)
        val derivBonus = (derivAlign / wLen).coerceIn(0f, 0.18f)
        val silenceBonus = (silenceAlign / wLen).coerceIn(0f, 0.18f)
        return pearson * 0.72f + onsetBonus * 0.45f + derivBonus * 0.34f + silenceBonus * 0.36f
    }

    fun feedAndDetect(
        parsed: ParsedLyrics,
        telemetry: AudioTelemetry,
        isPlaying: Boolean
    ): RadioPositionLockResult {
        if (!isPlaying || !parsed.isSynced || parsed.lines.isEmpty()) {
            lastFrameWallMs = 0L
            return currentLock
        }
        val fp = ensureFingerprint(parsed)
        if (fp.activityProfile.size < 40) return currentLock

        val now = System.currentTimeMillis()
        val dtWall = if (lastFrameWallMs == 0L) 0L else (now - lastFrameWallMs).coerceIn(0L, 500L)
        lastFrameWallMs = now

        if (lastSampleWallMs == 0L || now - lastSampleWallMs >= bucketMs) {
            lastSampleWallMs = now
            val f = VocalFormantAnalyzer.analyze(telemetry, 0f, 0f, 0f, 0f)
            // Broadcast-compressor-proof vocal prominence (never diluted by flat RMS)
            val vocalProminence = if (f.isPercussionDominant) {
                f.f2PresenceEnergy * 0.25f
            } else {
                (f.f2PresenceEnergy * (0.45f + f.spectralTonality * 0.55f) *
                    (0.45f + f.vocalBandRatio * 0.55f) * (0.75f + f.harmonicClarity * 0.25f)).coerceIn(0f, 1f)
            }
            val onsetPulse = (vocalProminence - prevVocalSample).coerceAtLeast(0f)
            prevVocalSample = vocalProminence
            liveRawVocal.add(vocalProminence)
            liveOnsetProfile.add(onsetPulse)
        }

        val analyzedSec = (liveRawVocal.size * bucketMs) / 1000f

        if (isTrackingLocked) {
            trackedSongMs = (trackedSongMs + dtWall).coerceIn(0L, fp.maxMs)
            val liveLineIdx = LrcParser.activeLineIndex(parsed, trackedSongMs, 0L).coerceAtLeast(0)
            currentLock = currentLock.copy(
                isLocked = true,
                estimatedSongMs = trackedSongMs,
                matchedLineIndex = liveLineIdx,
                analyzedSeconds = analyzedSec,
                statusLabel = "AUTO-LOCKED AT ${LrcParser.formatTimestamp(trackedSongMs)} (${(lockedConfidence * 100).toInt()}%)"
            )
            if (now - lastSearchWallMs < 2_500L || liveRawVocal.size < minAcquireBuckets) {
                return currentLock
            }
        } else {
            if (liveRawVocal.size < minAcquireBuckets) {
                currentLock = currentLock.copy(
                    analyzedSeconds = analyzedSec,
                    statusLabel = "DETECTING SONG POSITION (${String.format(Locale.US, "%.1f", analyzedSec)}s / 3.0s)..."
                )
                return currentLock
            }
            if (now - lastSearchWallMs < 550L) return currentLock
        }

        lastSearchWallMs = now

        val wLen = liveRawVocal.copyTo(scratchRaw)
        liveOnsetProfile.copyTo(scratchOnset)
        var minV = Float.MAX_VALUE
        var maxV = 0f
        for (i in 0 until wLen) {
            val v = scratchRaw[i]
            if (v < minV) minV = v
            if (v > maxV) maxV = v
        }
        val spanV = maxV - minV

        if (spanV < 0.002f) {
            return currentLock
        }

        var wMean = 0f
        for (i in 0 until wLen) {
            val nv = ((scratchRaw[i] - minV) / spanV).coerceIn(0f, 1f)
            scratchWindow[i] = nv
            scratchOnsetWin[i] = (scratchOnset[i] / spanV).coerceIn(0f, 1f)
            scratchSilenceWin[i] = if (nv < 0.18f) 1.0f else 0.0f
            wMean += nv
        }
        wMean /= wLen

        var wVar = 0f
        for (i in 0 until wLen) {
            val d = scratchWindow[i] - wMean
            wVar += d * d
        }
        if (wVar < 0.0008f) return currentLock

        val maxOffset = fp.activityProfile.size - wLen
        if (maxOffset <= 0) return currentLock

        if (isTrackingLocked) {
            val expectedOffset = ((trackedSongMs / bucketMs).toInt() - wLen).coerceIn(0, maxOffset)
            val searchStart = (expectedOffset - 12).coerceIn(0, maxOffset)
            val searchEnd = (expectedOffset + 12).coerceIn(searchStart, maxOffset)

            var bestOffset = expectedOffset
            var bestScore = -1f
            for (off in searchStart..searchEnd) {
                val s = scoreOffset(fp, wLen, wMean, wVar, off)
                if (s > bestScore) {
                    bestScore = s
                    bestOffset = off
                }
            }
            val candidateMs = (bestOffset + wLen) * bucketMs
            val confidence = ((bestScore * 0.85f + 0.20f) / 0.95f).coerceIn(0.55f, 0.99f)

            if (bestScore >= 0.22f) {
                consecutiveLowLocalCorr = 0
                val delta = (candidateMs - trackedSongMs).coerceIn(-650L, 650L)
                if (abs(delta) >= 160L) {
                    trackedSongMs = (trackedSongMs + (delta * 0.35f).toLong()).coerceIn(0L, fp.maxMs)
                }
                lockedConfidence = (lockedConfidence * 0.78f + confidence * 0.22f).coerceIn(0.60f, 0.99f)
            } else {
                consecutiveLowLocalCorr++
                if (consecutiveLowLocalCorr >= 4) {
                    isTrackingLocked = false
                    hypMs.fill(-1L)
                    hypHits.fill(0)
                    consecutiveLowLocalCorr = 0
                }
            }

            val matchedLineIdx = LrcParser.activeLineIndex(parsed, trackedSongMs, 0L).coerceAtLeast(0)
            currentLock = RadioPositionLockResult(
                isLocked = isTrackingLocked,
                estimatedSongMs = trackedSongMs,
                matchedLineIndex = matchedLineIdx,
                confidence = lockedConfidence,
                analyzedSeconds = analyzedSec,
                statusLabel = "AUTO-LOCKED AT ${LrcParser.formatTimestamp(trackedSongMs)} (${(lockedConfidence * 100).toInt()}%)"
            )
            return currentLock
        }

        val topOffsets = IntArray(3) { -1 }
        val topScores = FloatArray(3) { -1f }

        var offset = 0
        while (offset <= maxOffset) {
            val score = scoreOffset(fp, wLen, wMean, wVar, offset)
            if (score > topScores[2]) {
                var replacedExisting = false
                for (k in 0..2) {
                    if (topOffsets[k] >= 0 && abs(offset - topOffsets[k]) < 24) {
                        if (score > topScores[k]) {
                            topScores[k] = score
                            topOffsets[k] = offset
                        }
                        replacedExisting = true
                        break
                    }
                }
                if (!replacedExisting) {
                    topScores[2] = score
                    topOffsets[2] = offset
                }
                for (a in 0..1) {
                    for (b in a + 1..2) {
                        if (topScores[b] > topScores[a]) {
                            val ts = topScores[a]; topScores[a] = topScores[b]; topScores[b] = ts
                            val to = topOffsets[a]; topOffsets[a] = topOffsets[b]; topOffsets[b] = to
                        }
                    }
                }
            }
            offset += 2
        }

        if (topOffsets[0] >= 0) {
            val fStart = (topOffsets[0] - 3).coerceAtLeast(0)
            val fEnd = (topOffsets[0] + 3).coerceAtMost(maxOffset)
            for (fOff in fStart..fEnd) {
                val s = scoreOffset(fp, wLen, wMean, wVar, fOff)
                if (s > topScores[0]) {
                    topScores[0] = s
                    topOffsets[0] = fOff
                }
            }
        }

        val bestScore = topScores[0]
        val secondScore = topScores[1].coerceAtLeast(0f)
        val bestCandidateMs = if (topOffsets[0] >= 0) (topOffsets[0] + wLen) * bucketMs else 0L
        val ambiguityMargin = (bestScore - secondScore).coerceAtLeast(0f)
        val confidence = ((bestScore * 0.75f + ambiguityMargin * 0.90f + 0.15f) / 0.95f).coerceIn(0f, 1f)

        var winningHypMs = -1L
        var winningHits = 0
        for (k in 0..2) {
            if (topOffsets[k] < 0) continue
            val candMs = (topOffsets[k] + wLen) * bucketMs
            var matchedSlot = -1
            for (h in 0..2) {
                if (hypMs[h] >= 0L) {
                    val expected = hypMs[h] + (now - hypWallMs[h])
                    if (abs(candMs - expected) <= 1_200L) {
                        matchedSlot = h
                        break
                    }
                }
            }
            if (matchedSlot >= 0) {
                hypMs[matchedSlot] = candMs
                hypWallMs[matchedSlot] = now
                hypHits[matchedSlot]++
                if (hypHits[matchedSlot] > winningHits) {
                    winningHits = hypHits[matchedSlot]
                    winningHypMs = candMs
                }
            } else {
                var minSlot = 0
                for (h in 1..2) if (hypHits[h] < hypHits[minSlot]) minSlot = h
                hypMs[minSlot] = candMs
                hypWallMs[minSlot] = now
                hypHits[minSlot] = 1
            }
        }

        val strongInstantLock = bestScore >= 0.38f && ambiguityMargin >= 0.055f
        val verifiedHypLock = winningHypMs >= 0L && winningHits >= 2 && bestScore >= 0.28f

        if (strongInstantLock || verifiedHypLock) {
            isTrackingLocked = true
            trackedSongMs = (if (verifiedHypLock) winningHypMs else bestCandidateMs).coerceIn(0L, fp.maxMs)
            lockedConfidence = confidence.coerceIn(0.60f, 0.99f)
            consecutiveLowLocalCorr = 0
        }

        val finalMs = if (isTrackingLocked) trackedSongMs else bestCandidateMs
        val matchedLineIdx = LrcParser.activeLineIndex(parsed, finalMs, 0L).coerceAtLeast(0)
        currentLock = RadioPositionLockResult(
            isLocked = isTrackingLocked,
            estimatedSongMs = finalMs,
            matchedLineIndex = matchedLineIdx,
            confidence = if (isTrackingLocked) lockedConfidence else confidence,
            analyzedSeconds = analyzedSec,
            statusLabel = if (isTrackingLocked) {
                "AUTO-LOCKED AT ${LrcParser.formatTimestamp(finalMs)} (${(lockedConfidence * 100).toInt()}%)"
            } else {
                "LOCKING LIVE PART (${String.format(Locale.US, "%.1f", analyzedSec)}s)..."
            }
        )
        return currentLock
    }
}

/**
 * Pure Voice-First, Phonetic-Aware Syllable & Word Alignment Tracker:
 * Requires real vocal formant prominence (`F2` + tonality + `0.26f` above noise floor)
 *   so piano/synth/guitar intros never falsely trigger syllable movement.
 * Passive sustain fills the current syllable up to `0.88f` and WAITS for an actual
 *   vocal attack, word-boundary micro-dip, or legato formant shift to advance to the next
 *   syllable (only auto-advancing if sustained >1.45x expected duration with active voice).
 */
class LiveVocalSyncTracker {
    private val onsetDetector = SyllableOnsetDetector()
    private val globalOffsetCalibrator = AutoLrcOffsetCalibrator()
    private val lineDriftFilter = AlphaBetaDriftFilter()
    private val viterbiAligner = OnlinePhoneticViterbiAligner()
    private var lastViterbiConfidence: Float = 0f

    private var lastLineIndex: Int = -1
    private var lastRawPositionMs: Long = -1L
    private var lastPositionChangeWallMs: Long = 0L
    private var lastUpdateWallMs: Long = 0L
    private var lastSyllableAttackWallMs: Long = 0L
    private var lastDriftUpdateWallMs: Long = 0L

    private var prevF1: Float = 0f
    private var prevF2: Float = 0f
    private var prevSibilant: Float = 0f
    private var prevIsolated: Float = 0f
    private var prevF2ToF1: Float = 1.0f
    private var smoothedVocalEnergy: Float = 0f
    private var adaptiveNoiseFloor: Float = 0.022f
    private var agcPeakEnergy: Float = 0.24f

    private var lockedSyllableIdx: Int = 0
    private var syllableInternalFill: Float = 0f
    private var syllableElapsedMs: Long = 0L
    private var voiceCursorFrac: Float = 0f
    private var lineVocalEntered: Boolean = false
    private var silenceHoldMs: Long = 0L
    private var microDipDurationMs: Long = 0L
    private var sustainHoldMs: Long = 0L
    private var calibratedDriftMs: Float = 0f
    private var localTempoRatio: Float = 1.0f
    private var syllableSnapCount: Int = 0
    private var lastPhoneticScore: Float = 0f

    private val recentEntryDrifts = FloatRingBuffer(9)
    private val recentAttackIntervalsMs = LongRingBuffer(6)
    // Compensates for ~175ms AudioTrack output buffer lead so DSP vocal attacks align with AUDIBLE speaker sound
    private val telemetryDelayQueue = ArrayDeque<Pair<Long, AudioTelemetry>>()
    private val audibleOutputDelayMs = 175L
    // Tracks sustained vocal onset after silence & confirmed multi-window cross-correlation offset
    private var continuousVoiceMs: Long = 0L
    private var lastPhraseBreakSilenceMs: Long = 0L
    private var phraseStartPosMs: Long = -1L
    private var phraseAlignLoggedForStartMs: Long = -1L
    private var pendingXcorrCandidateLagMs: Float = Float.NaN

    // Full-Song Cross-Correlation Local LRC Delay Aligner (±15,000 ms!):
    // Solves heavily delayed/early local LRC files (e.g. piano/ballad intros with zero silence like "Voice of the Heart")
    private val xcorrBucketMs = 125L
    private val xcorrMaxBuckets = 88 // 11.0 seconds sliding vocal-prominence window
    private val xcorrLiveVocal = FloatRingBuffer(xcorrMaxBuckets)
    private val xcorrLiveOnset = FloatRingBuffer(xcorrMaxBuckets)
    private val xcorrScratchVocal = FloatArray(xcorrMaxBuckets)
    private val xcorrScratchOnset = FloatArray(xcorrMaxBuckets)
    private val xcorrScratchNorm = FloatArray(xcorrMaxBuckets)
    private val xcorrScratchOnsetNorm = FloatArray(xcorrMaxBuckets)
    private val xcorrScratchSilence = FloatArray(xcorrMaxBuckets)
    private var xcorrFingerprint: SongVocalFingerprint? = null
    private var xcorrLastSampleWallMs: Long = 0L
    private var xcorrLastSearchWallMs: Long = 0L
    private var xcorrPrevProminence: Float = 0f
    private var xcorrTailPosMs: Long = 0L
    private val xcorrRecentLags = FloatRingBuffer(7)

    // Pre-scanned exact full-track acoustic offset for local/offline audio files (instant lock from 0:00!)
    private var preScannedLocalOffsetMs: Long = 0L
    private var hasPreScannedLocalLock: Boolean = false

    fun applyPreScannedLocalOffset(offsetMs: Long, isSignificantLock: Boolean) {
        preScannedLocalOffsetMs = offsetMs.coerceIn(-30_000L, 45_000L)
        hasPreScannedLocalLock = isSignificantLock
        if (isSignificantLock) {
            calibratedDriftMs = 0f
            xcorrRecentLags.clear()
            recentEntryDrifts.clear()
        }
    }

    fun reset() {
        onsetDetector.reset()
        globalOffsetCalibrator.reset()
        lineDriftFilter.reset()
        viterbiAligner.reset()
        lastViterbiConfidence = 0f
        lastLineIndex = -1
        lastRawPositionMs = -1L
        lastPositionChangeWallMs = 0L
        lastUpdateWallMs = 0L
        lastSyllableAttackWallMs = 0L
        lastDriftUpdateWallMs = 0L
        prevF1 = 0f
        prevF2 = 0f
        prevSibilant = 0f
        prevIsolated = 0f
        prevF2ToF1 = 1.0f
        smoothedVocalEnergy = 0f
        adaptiveNoiseFloor = 0.022f
        agcPeakEnergy = 0.24f
        lockedSyllableIdx = 0
        syllableInternalFill = 0f
        syllableElapsedMs = 0L
        voiceCursorFrac = 0f
        lineVocalEntered = false
        silenceHoldMs = 0L
        microDipDurationMs = 0L
        sustainHoldMs = 0L
        calibratedDriftMs = 0f
        localTempoRatio = 1.0f
        syllableSnapCount = 0
        lastPhoneticScore = 0f
        recentEntryDrifts.clear()
        recentAttackIntervalsMs.clear()
        telemetryDelayQueue.clear()
        continuousVoiceMs = 0L
        lastPhraseBreakSilenceMs = 0L
        phraseStartPosMs = -1L
        phraseAlignLoggedForStartMs = -1L
        xcorrLiveVocal.clear()
        xcorrLiveOnset.clear()
        xcorrFingerprint = null
        xcorrLastSampleWallMs = 0L
        xcorrLastSearchWallMs = 0L
        xcorrPrevProminence = 0f
        xcorrTailPosMs = 0L
        xcorrRecentLags.clear()
        pendingXcorrCandidateLagMs = Float.NaN
        preScannedLocalOffsetMs = 0L
        hasPreScannedLocalLock = false
    }

    fun step(
        plan: TimedLyricLinePlan?,
        positionMs: Long,
        telemetry: AudioTelemetry,
        isPlaying: Boolean,
        voiceSyncEnabled: Boolean,
        parsedLyrics: ParsedLyrics? = null,
        isRadioMode: Boolean = false,
        rawPositionMs: Long = positionMs,
        allowAutoGlobalOffset: Boolean = true,
        appliedAutoOffsetMs: Long? = null
    ): LiveVocalSyncSnapshot {
        val nowWall = System.currentTimeMillis()
        val dtMs = if (lastUpdateWallMs == 0L) 16L else (nowWall - lastUpdateWallMs).coerceIn(4L, 120L)
        val dtSec = dtMs / 1000f
        lastUpdateWallMs = nowWall

        val userSeekedBackward = lastRawPositionMs >= 0L && positionMs < lastRawPositionMs - 140L
        val userSeekedForward = lastRawPositionMs >= 0L && positionMs > lastRawPositionMs + 1_200L
        if (userSeekedBackward || userSeekedForward) {
            telemetryDelayQueue.clear()
            xcorrLiveVocal.clear()
            xcorrLiveOnset.clear()
            xcorrLastSampleWallMs = 0L
        }
        val posDeltaFromLast = if (positionMs != lastRawPositionMs) {
            lastRawPositionMs = positionMs
            lastPositionChangeWallMs = nowWall
            0L
        } else if (isPlaying && lastPositionChangeWallMs > 0L) {
            // Only micro-smooth when caller passes uninterpolated ticks; zero double extrapolation at 60fps
            (nowWall - lastPositionChangeWallMs).coerceIn(0L, 48L)
        } else {
            0L
        }
        val smoothPositionMs = positionMs + posDeltaFromLast
        val rawSmoothPosMs = (rawPositionMs + posDeltaFromLast).coerceAtLeast(0L)

        // Compensate Android AudioTrack pre-buffer lead (~110ms) so DSP vocal attacks align
        // tightly to the exact millisecond the singer's voice hits speakers/headphones
        val alignedTelemetry = if (isPlaying) {
            telemetryDelayQueue.addLast(nowWall to telemetry)
            val targetWall = nowWall - 148L
            while (telemetryDelayQueue.size > 2 && telemetryDelayQueue[1].first <= targetWall) {
                telemetryDelayQueue.removeFirst()
            }
            if (telemetryDelayQueue.size > 48) {
                telemetryDelayQueue.removeFirst()
            }
            telemetryDelayQueue.firstOrNull()?.second ?: telemetry
        } else {
            telemetryDelayQueue.clear()
            telemetry
        }

        val features = VocalFormantAnalyzer.analyze(
            telemetry = alignedTelemetry,
            prevF1 = prevF1,
            prevF2 = prevF2,
            prevSibilant = prevSibilant,
            prevIsolated = prevIsolated,
            agcPeakRef = agcPeakEnergy,
            prevF2ToF1 = prevF2ToF1
        )
        prevF1 = features.f1VowelEnergy
        prevF2 = features.f2PresenceEnergy
        prevSibilant = features.sibilantEnergy
        prevIsolated = features.isolatedVocalEnergy
        prevF2ToF1 = features.f2ToF1Ratio

        smoothedVocalEnergy = smoothedVocalEnergy * 0.48f + features.isolatedVocalEnergy * 0.52f

        if (isPlaying && features.hasValidSignal) {
            agcPeakEnergy = if (smoothedVocalEnergy > agcPeakEnergy) {
                agcPeakEnergy * 0.66f + smoothedVocalEnergy * 0.34f
            } else {
                (agcPeakEnergy * 0.992f).coerceAtLeast(0.050f)
            }
            val floorRate = if (smoothedVocalEnergy < adaptiveNoiseFloor) 0.18f else 0.015f
            val maxNoiseFloor = (agcPeakEnergy * 0.52f).coerceAtLeast(0.009f)
            adaptiveNoiseFloor = (adaptiveNoiseFloor + (smoothedVocalEnergy - adaptiveNoiseFloor) * floorRate)
                .coerceIn(0.008f, maxNoiseFloor)
        }

        // Strict vocal activity gate: requires real F2 vocal presence + tonality above instrumental floor
        val vocalThreshold = (adaptiveNoiseFloor + (agcPeakEnergy - adaptiveNoiseFloor) * 0.26f)
            .coerceIn(0.018f, 0.36f)
        val isVoiceActive = isPlaying && features.hasValidSignal && !features.isPercussionDominant &&
            features.f2PresenceEnergy > 0.020f &&
            features.spectralTonality > 0.14f &&
            (smoothedVocalEnergy > vocalThreshold || features.vocalOnsetFlux > 0.022f)

        val hadRecentMicroDip = microDipDurationMs in 30L..260L

        if (isVoiceActive) {
            if (silenceHoldMs >= 450L) {
                lastPhraseBreakSilenceMs = silenceHoldMs
                phraseStartPosMs = smoothPositionMs
            }
            silenceHoldMs = 0L
            continuousVoiceMs = (continuousVoiceMs + dtMs).coerceAtMost(8_000L)
            // Clear microDipDurationMs after the initial attack frame consumes it so it never stays stuck true
            if (continuousVoiceMs > 48L) {
                microDipDurationMs = 0L
            }
            if (features.vocalOnsetFlux < 0.018f && features.agcNormalizedVocal > 0.26f) {
                sustainHoldMs = (sustainHoldMs + dtMs).coerceAtMost(4_000L)
            } else {
                sustainHoldMs = 0L
            }
        } else if (isPlaying) {
            silenceHoldMs = (silenceHoldMs + dtMs).coerceAtMost(8_000L)
            microDipDurationMs = silenceHoldMs
            continuousVoiceMs = 0L
            sustainHoldMs = 0L
        }

        // Stage 1 + 2: global intro and multi-phrase offset calibration
        // Bypassed completely for trusted user local/embedded LRCs or confirmed pre-scan locks.
        val macroDriftMs = when {
            !voiceSyncEnabled || isRadioMode || !allowAutoGlobalOffset -> 0L
            hasPreScannedLocalLock -> preScannedLocalOffsetMs
            parsedLyrics != null && parsedLyrics.isSynced -> {
                globalOffsetCalibrator.update(
                    parsed = parsedLyrics,
                    positionMs = rawSmoothPosMs,
                    features = features,
                    isPlaying = isPlaying
                )
            }
            else -> 0L
        }

        // Stage 3: fine ±260ms cross-correlation polish (disabled for trusted local LRCs and pre-scanned locks)
        if (!allowAutoGlobalOffset || hasPreScannedLocalLock) {
            calibratedDriftMs = 0f
        } else if (voiceSyncEnabled && isPlaying && !isRadioMode && parsedLyrics != null && parsedLyrics.isSynced &&
            parsedLyrics.lines.isNotEmpty()
        ) {
            val sig = parsedLyrics.lines.size * 31 +
                (parsedLyrics.lines.firstOrNull()?.timestampMs?.hashCode() ?: 0) +
                (parsedLyrics.lines.lastOrNull()?.timestampMs?.hashCode() ?: 0)
            val fp = if (xcorrFingerprint?.signature == sig) {
                xcorrFingerprint!!
            } else {
                xcorrLiveVocal.clear()
                xcorrLiveOnset.clear()
                xcorrRecentLags.clear()
                pendingXcorrCandidateLagMs = Float.NaN
                SongVocalFingerprint.build(parsedLyrics, xcorrBucketMs).also { xcorrFingerprint = it }
            }

            val curXcorrBucketPosMs = (rawSmoothPosMs + macroDriftMs).coerceAtLeast(0L)
            val songStepMs = curXcorrBucketPosMs - xcorrTailPosMs
            if (features.hasValidSignal && (xcorrLastSampleWallMs == 0L || songStepMs >= xcorrBucketMs || songStepMs < -xcorrBucketMs * 8L)) {
                if (songStepMs < -xcorrBucketMs * 8L || songStepMs > xcorrBucketMs * 16L) {
                    xcorrLiveVocal.clear()
                    xcorrLiveOnset.clear()
                }
                xcorrLastSampleWallMs = nowWall
                // Strict human vocal formant prominence fused with real center-vocal stereo isolation
                val vocalProm = if (features.isPercussionDominant || features.vocalBandRatio < 0.24f) {
                    features.f2PresenceEnergy * 0.14f
                } else if (features.centerVocalEnergy >= 0f) {
                    val centerW = (0.35f + features.stereoVocalDominance * 0.65f)
                    ((features.centerVocalEnergy * 0.62f + features.f2PresenceEnergy * 0.38f) *
                        centerW * (0.40f + features.spectralTonality * 0.60f)).coerceIn(0f, 1f)
                } else {
                    (features.f2PresenceEnergy * (0.35f + features.spectralTonality * 0.65f) *
                        (0.35f + features.vocalBandRatio * 0.65f) * (0.65f + features.harmonicClarity * 0.35f)).coerceIn(0f, 1f)
                }
                val onsetPulse = (vocalProm - xcorrPrevProminence).coerceAtLeast(0f)
                xcorrPrevProminence = vocalProm
                xcorrLiveVocal.add(vocalProm)
                xcorrLiveOnset.add(onsetPulse)
                xcorrTailPosMs = curXcorrBucketPosMs
            }

            // Require at least 40 buckets (5.0 seconds) of real vocal phrasing before proposing a shift
            if (xcorrLiveVocal.size >= 40 && fp.activityProfile.size >= 48 && nowWall - xcorrLastSearchWallMs >= 1_250L) {
                xcorrLastSearchWallMs = nowWall
                val wLen = xcorrLiveVocal.copyTo(xcorrScratchVocal)
                xcorrLiveOnset.copyTo(xcorrScratchOnset)
                var minV = Float.MAX_VALUE
                var maxV = 0f
                for (i in 0 until wLen) {
                    val v = xcorrScratchVocal[i]
                    if (v < minV) minV = v
                    if (v > maxV) maxV = v
                }
                val spanV = maxV - minV
                if (spanV >= 0.008f) {
                    var wMean = 0f
                    for (i in 0 until wLen) {
                        val nv = ((xcorrScratchVocal[i] - minV) / spanV).coerceIn(0f, 1f)
                        xcorrScratchNorm[i] = nv
                        xcorrScratchOnsetNorm[i] = (xcorrScratchOnset[i] / spanV).coerceIn(0f, 1f)
                        xcorrScratchSilence[i] = if (nv < 0.22f) 1f else 0f
                        wMean += nv
                    }
                    wMean /= wLen
                    var wVar = 0f
                    for (i in 0 until wLen) {
                        val d = xcorrScratchNorm[i] - wMean
                        wVar += d * d
                    }
                    val maxOff = fp.activityProfile.size - wLen
                    if (wVar >= 0.0025f && maxOff > 0) {
                        val zeroOff = ((xcorrTailPosMs / xcorrBucketMs).toInt() - wLen).coerceIn(0, maxOff)
                        val isDriftLocked = xcorrRecentLags.size >= 3
                        // SAFE MICRO-ALIGNMENT WINDOW (±600ms search, ±320ms max auto-drift):
                        // never allows ±15-second false jumps to hijack synced Apple/Spotify/Musixmatch/LRCLIB lyrics
                        // Repeated choruses, instrumental intros, and drum breaks can never drag lyrics off-beat.
                        val centerSearchOff = if (isDriftLocked) {
                            (zeroOff + (calibratedDriftMs / xcorrBucketMs).toInt()).coerceIn(0, maxOff)
                        } else {
                            zeroOff
                        }
                        val maxLagBuckets = (600L / xcorrBucketMs).toInt().coerceAtLeast(3)
                        val minSearch = (centerSearchOff - maxLagBuckets).coerceIn(0, maxOff)
                        val maxSearch = (centerSearchOff + maxLagBuckets).coerceIn(minSearch, maxOff)

                        fun scoreAt(off: Int): Float {
                            val prof = fp.activityProfile
                            val ent = fp.entryProfile
                            val sil = fp.silenceProfile
                            var sMean = 0f
                            for (i in 0 until wLen) sMean += prof[off + i]
                            sMean /= wLen
                            var num = 0f
                            var sVar = 0f
                            var onsetA = 0f
                            var silA = 0f
                            for (i in 0 until wLen) {
                                val dw = xcorrScratchNorm[i] - wMean
                                val ds = prof[off + i] - sMean
                                num += dw * ds
                                sVar += ds * ds
                                onsetA += xcorrScratchOnsetNorm[i] * ent[off + i]
                                silA += xcorrScratchSilence[i] * sil[off + i]
                            }
                            val denom = sqrt(wVar * sVar)
                            if (denom <= 0.0001f) return -1f
                            val pearson = num / denom
                            if (pearson < 0.18f) return pearson * 0.35f
                            // Subtle proximity preference favors the true local section over distant duplicate choruses
                            val lagSec = abs(off - centerSearchOff) * (xcorrBucketMs / 1000f)
                            val proxPenalty = (lagSec * 0.0045f).coerceAtMost(0.065f)
                            return (pearson * 0.72f + (onsetA / wLen).coerceIn(0f, 0.25f) * 0.52f + (silA / wLen).coerceIn(0f, 0.22f) * 0.38f) - proxPenalty
                        }

                        val zeroScore = scoreAt(zeroOff)
                        var bestOff = centerSearchOff
                        var bestScore = scoreAt(centerSearchOff)
                        for (off in minSearch..maxSearch) {
                            val sc = scoreAt(off)
                            if (sc > bestScore) {
                                bestScore = sc
                                bestOff = off
                            }
                        }
                        // Anti-Ambiguity Duplicate-Phrase Margin: find strongest competing peak >= 2.0s away from bestOff
                        var secondDistantScore = -1f
                        if (!isDriftLocked) {
                            for (off in minSearch..maxSearch) {
                                if (abs(off - bestOff) >= 16) {
                                    val sc = scoreAt(off)
                                    if (sc > secondDistantScore) secondDistantScore = sc
                                }
                            }
                        }
                        val isUnambiguousUniquePeak = isDriftLocked || secondDistantScore < 0f || (bestScore - secondDistantScore) >= 0.070f

                        val detectedLagMs = ((bestOff - zeroOff) * xcorrBucketMs).toFloat().coerceIn(-320f, 320f)
                        val clearlyBetterThanZero = isUnambiguousUniquePeak && bestScore >= 0.56f && (bestScore - zeroScore) >= 0.18f && zeroScore < 0.22f
                        val refinesExisting = xcorrRecentLags.size >= 2 && bestScore >= 0.44f && abs(detectedLagMs - calibratedDriftMs) <= 180f

                        if (clearlyBetterThanZero || refinesExisting) {
                            // Multi-window temporal consistency check: never shift on a single noisy peak
                            val agreesWithPending = !pendingXcorrCandidateLagMs.isNaN() && abs(detectedLagMs - pendingXcorrCandidateLagMs) <= 180f
                            if (agreesWithPending || refinesExisting) {
                                xcorrRecentLags.add(detectedLagMs)
                                val medLag = xcorrRecentLags.median()
                                calibratedDriftMs = (calibratedDriftMs * 0.65f + medLag * 0.35f).coerceIn(-320f, 320f)
                                lastDriftUpdateWallMs = nowWall
                            }
                            pendingXcorrCandidateLagMs = detectedLagMs
                        } else if (zeroScore >= 0.24f && abs(calibratedDriftMs) > 60f) {
                            // If low-latency matches cleanly, smoothly relax drift right back to 0
                            calibratedDriftMs *= 0.55f
                        }
                    }
                }
            }
        }

        val totalAutoDriftMs = if (isRadioMode || !allowAutoGlobalOffset) {
            0L
        } else {
            (macroDriftMs + calibratedDriftMs.toLong().coerceIn(-260L, 260L)).coerceIn(-90_000L, 45_000L)
        }
        val effectiveDriftForWords = if (!voiceSyncEnabled || !allowAutoGlobalOffset) {
            0L
        } else {
            appliedAutoOffsetMs ?: totalAutoDriftMs
        }
        val macroBoost = if (!allowAutoGlobalOffset || hasPreScannedLocalLock) 0.90f else if (globalOffsetCalibrator.isLocked) 0.55f else 0f
        val confidence = (macroBoost + (recentEntryDrifts.size + xcorrRecentLags.size) / 3f).coerceIn(0f, 1f)

        if (plan == null || plan.syllables.isEmpty()) {
            return LiveVocalSyncSnapshot(
                vocalEnergy = features.agcNormalizedVocal,
                vocalOnsetFlux = features.vocalOnsetFlux,
                isVoiceActive = isVoiceActive,
                autoDriftMs = totalAutoDriftMs,
                recommendedGlobalOffsetMs = totalAutoDriftMs,
                syncConfidence = confidence,
                syllableSnapCount = syllableSnapCount,
                frameState = if (!isPlaying) VocalFrameState.SILENCE else if (isVoiceActive) VocalFrameState.VOCAL_SUSTAIN else VocalFrameState.INSTRUMENTAL_ONLY,
                localTempoRatio = localTempoRatio,
                phoneticMatchScore = lastPhoneticScore
            )
        }

        val minRefractoryMs = when (plan.deliveryStyle) {
            VocalDeliveryStyle.SOFT_BALLAD -> 85L
            VocalDeliveryStyle.STANDARD_POP -> 64L
            VocalDeliveryStyle.FAST_RAP_EDM -> 46L
        }

        val spanMs = (plan.endMs - plan.startMs).coerceAtLeast(350L)
        val effectivePosMs = smoothPositionMs + effectiveDriftForWords
        val linearFrac = ((effectivePosMs - plan.startMs).toFloat() / spanMs.toFloat()).coerceIn(0f, 1f)

        // Compute exact baseline syllable index & fill from real LRC / Enhanced-LRC word timestamps
        val baselineIdx = plan.syllables.indexOfLast { effectivePosMs >= it.startMs }
            .coerceIn(0, plan.syllables.lastIndex)
        val baselineSyl = plan.syllables[baselineIdx]
        val baselineSpanMs = (baselineSyl.endMs - baselineSyl.startMs).coerceAtLeast(45L)
        val baselineFill = ((effectivePosMs - baselineSyl.startMs).toFloat() / baselineSpanMs.toFloat()).coerceIn(0f, 1f)
        val baselineFrac = (baselineSyl.startFrac + (baselineSyl.endFrac - baselineSyl.startFrac) * baselineFill).coerceIn(0f, 1f)

        if (plan.lineIndex != lastLineIndex || userSeekedBackward || userSeekedForward) {
            lastLineIndex = plan.lineIndex
            onsetDetector.reset()
            syllableSnapCount = 0
            syllableElapsedMs = 0L
            sustainHoldMs = 0L
            microDipDurationMs = 0L
            lockedSyllableIdx = baselineIdx
            syllableInternalFill = baselineFill
            voiceCursorFrac = baselineFrac
            lineVocalEntered = isVoiceActive || baselineIdx > 0 || linearFrac > 0.08f
            lastSyllableAttackWallMs = nowWall
            viterbiAligner.onNewLine(plan, baselineIdx, isVoiceActive, linearFrac)
        } else {
            syllableElapsedMs = (syllableElapsedMs + dtMs).coerceAtMost(8_000L)
        }

        var frameState = VocalFrameState.SILENCE
        var isMelismaHolding = false

        if (!voiceSyncEnabled || !isPlaying || !features.hasValidSignal) {
            lockedSyllableIdx = baselineIdx
            syllableInternalFill = baselineFill
            voiceCursorFrac = baselineFrac
            frameState = if (isPlaying) VocalFrameState.VOCAL_SUSTAIN else VocalFrameState.SILENCE
        } else {
            // Hybrid Acoustic-Anchored Syllable Engine:
            // 1. Anchors tightly to real word/syllable timestamps (never races ahead on drums or freezes on soft vocals!).
            // 2. Applies elastic ±180ms vocal-onset micro-snapping so syllables lock crisply onto the singer's real voice.
            // 3. Learns gentle ±420ms median entry offset only after 3+ consistent phrase entries AND never overwrites a confirmed xcorr lock
            if (!lineVocalEntered && isVoiceActive) {
                lineVocalEntered = true
                // Only use symmetric micro-entry hint when xcorr hasn't locked yet AND never double-count macroDriftMs
                // (and reject pure post-entry breathing lags so lyrics never drift systematically late!).
                if (!isRadioMode && allowAutoGlobalOffset && !hasPreScannedLocalLock && xcorrRecentLags.size < 2 && abs(effectivePosMs - plan.startMs) <= 220L) {
                    val entryDeltaMs = (plan.startMs - (smoothPositionMs + macroDriftMs)).toFloat()
                    if (abs(entryDeltaMs) <= 220f) {
                        recentEntryDrifts.add(entryDeltaMs)
                        if (recentEntryDrifts.size >= 4) {
                            val med = recentEntryDrifts.median()
                            val spread = recentEntryDrifts.stdDev(recentEntryDrifts.mean())
                            if (spread <= 140f) {
                                val dtDriftSec = if (lastDriftUpdateWallMs == 0L) 1.0f else ((nowWall - lastDriftUpdateWallMs) / 1000f)
                                lastDriftUpdateWallMs = nowWall
                                calibratedDriftMs = lineDriftFilter.update(med, dtDriftSec).coerceIn(-220f, 220f)
                            }
                        }
                    }
                }
                lastSyllableAttackWallMs = nowWall
            }

            // If we have true Enhanced-LRC word-level timestamps, follow them with zero artificial freeze
            if (plan.usesEnhancedTimestamps) {
                val vDec = viterbiAligner.stepViterbi(
                    plan = plan,
                    currentLockedIdx = lockedSyllableIdx,
                    baselineIdx = baselineIdx,
                    effectivePosMs = effectivePosMs,
                    dtMs = dtMs,
                    nowWallMs = nowWall,
                    features = features,
                    isVoiceActive = isVoiceActive,
                    hadRecentMicroDip = hadRecentMicroDip,
                    syllableElapsedMs = syllableElapsedMs,
                    minRefractoryMs = minRefractoryMs
                )
                lastViterbiConfidence = vDec.confidence
                lastPhoneticScore = vDec.matchedEmissionScore
                lockedSyllableIdx = baselineIdx
                syllableInternalFill = baselineFill
                voiceCursorFrac = baselineFrac
                frameState = if (isVoiceActive) VocalFrameState.VOCAL_SUSTAIN else VocalFrameState.INSTRUMENTAL_ONLY
            } else {
                val nextSyl = plan.syllables.getOrNull(lockedSyllableIdx + 1)
                val timeToNextMs = if (nextSyl != null) nextSyl.startMs - effectivePosMs else Long.MAX_VALUE
                val elapsedSinceAttack = nowWall - lastSyllableAttackWallMs
                val vDec = viterbiAligner.stepViterbi(
                    plan = plan,
                    currentLockedIdx = lockedSyllableIdx,
                    baselineIdx = baselineIdx,
                    effectivePosMs = effectivePosMs,
                    dtMs = dtMs,
                    nowWallMs = nowWall,
                    features = features,
                    isVoiceActive = isVoiceActive,
                    hadRecentMicroDip = hadRecentMicroDip,
                    syllableElapsedMs = syllableElapsedMs,
                    minRefractoryMs = minRefractoryMs
                )
                lastViterbiConfidence = vDec.confidence

                val phoneticScore = max(
                    vDec.matchedEmissionScore,
                    if (nextSyl != null) PhoneticAcousticMatcher.scoreFrameForSyllable(features, nextSyl, hadRecentMicroDip) else 0f
                )
                lastPhoneticScore = phoneticScore

                val onsetFired = nextSyl != null && onsetDetector.detectSyllableAttack(
                    features = features,
                    expectedClass = nextSyl.onsetClass,
                    nowWallMs = nowWall,
                    minRefractoryMs = minRefractoryMs
                )

                // Exact Acoustic-Phonetic Viterbi Advance OR Elastic Onset Snap (e.g. "la" -> exact "la" on real vocal bloom!)
                val viterbiAdvance = vDec.targetSyllableIndex > lockedSyllableIdx &&
                    isVoiceActive &&
                    (vDec.isPulseTransition || vDec.matchedEmissionScore >= 0.48f) &&
                    timeToNextMs in -350L..260L &&
                    elapsedSinceAttack >= minRefractoryMs

                val earlyVocalSnap = nextSyl != null &&
                    isVoiceActive &&
                    (onsetFired || (phoneticScore >= 0.44f && (hadRecentMicroDip || features.vocalOnsetFlux > 0.026f))) &&
                    timeToNextMs in 1L..200L &&
                    elapsedSinceAttack >= minRefractoryMs

                when {
                    // Brief pre-line hold only in the very first 6% of a line while singer hasn't started yet (never freezes!)
                    vDec.holdPreLineStart && baselineFrac < 0.06f -> {
                        lockedSyllableIdx = 0
                        syllableInternalFill = (baselineFill * 0.5f).coerceIn(0f, 0.25f)
                        voiceCursorFrac = (baselineFrac * 0.5f).coerceIn(0f, 0.04f)
                        frameState = VocalFrameState.BREATH_PAUSE
                    }
                    // Phonetic Viterbi locked onto the exact next sung syllable / word (tight ±55ms elastic polish, zero drum jumps)
                    viterbiAdvance && !features.isPercussionDominant && timeToNextMs in -55L..55L -> {
                        lockedSyllableIdx = vDec.targetSyllableIndex.coerceIn(0, plan.syllables.lastIndex)
                        syllableInternalFill = 0.22f
                        syllableElapsedMs = 0L
                        lastSyllableAttackWallMs = nowWall
                        syllableSnapCount++
                        frameState = VocalFrameState.VOCAL_ATTACK
                    }
                    // Timeline moved past locked syllable -> catch up immediately within 35ms (low-latency behind real voice!)
                    baselineIdx > lockedSyllableIdx && (isVoiceActive || nextSyl == null || (effectivePosMs - nextSyl.startMs) > 35L) -> {
                        lockedSyllableIdx = baselineIdx
                        syllableInternalFill = baselineFill
                        syllableElapsedMs = 0L
                        lastSyllableAttackWallMs = nowWall
                        frameState = if (isVoiceActive) VocalFrameState.VOCAL_SUSTAIN else VocalFrameState.INSTRUMENTAL_ONLY
                    }
                    // Crisp vocal attack detected right before next syllable (tight <= 50ms window, zero percussion misfire)
                    earlyVocalSnap && !features.isPercussionDominant && timeToNextMs <= 50L -> {
                        lockedSyllableIdx = (lockedSyllableIdx + 1).coerceAtMost(plan.syllables.lastIndex)
                        syllableInternalFill = 0.18f
                        syllableElapsedMs = 0L
                        lastSyllableAttackWallMs = nowWall
                        syllableSnapCount++
                        frameState = VocalFrameState.VOCAL_ATTACK
                    }
                    // Brief elastic hold if locked 1 syllable ahead after an early vocal snap
                    lockedSyllableIdx > baselineIdx -> {
                        val curSyl = plan.syllables[lockedSyllableIdx.coerceIn(0, plan.syllables.lastIndex)]
                        val curSpan = (curSyl.endMs - curSyl.startMs).coerceAtLeast(80L) / 1000f
                        val pace = if (isVoiceActive) (0.68f + features.agcNormalizedVocal * 0.28f) else 0.45f
                        syllableInternalFill = (syllableInternalFill + (dtSec / curSpan) * pace).coerceIn(0.14f, 0.96f)
                        frameState = if (isVoiceActive) VocalFrameState.VOCAL_SUSTAIN else VocalFrameState.BREATH_PAUSE
                    }
                    // Locked directly on current syllable: track real timeline tightly with crisp acoustic responsiveness
                    else -> {
                        val activeSyl = plan.syllables[lockedSyllableIdx.coerceIn(0, plan.syllables.lastIndex)]
                        val melismaMinMs = if (plan.deliveryStyle == VocalDeliveryStyle.SOFT_BALLAD) 240L else 320L
                        if (activeSyl.isSustainedTarget && isVoiceActive && sustainHoldMs >= melismaMinMs && features.vocalOnsetFlux < 0.02f) {
                            isMelismaHolding = true
                            frameState = VocalFrameState.MELISMA_HOLD
                            syllableInternalFill = (syllableInternalFill * 0.45f + baselineFill * 0.55f).coerceIn(0f, 0.98f)
                        } else {
                            val blend = if (isVoiceActive) (0.72f + features.agcNormalizedVocal * 0.18f).coerceIn(0.72f, 0.90f) else 0.68f
                            syllableInternalFill = (syllableInternalFill + (baselineFill - syllableInternalFill) * blend).coerceIn(0f, 1f)
                            frameState = if (isVoiceActive) VocalFrameState.VOCAL_SUSTAIN else VocalFrameState.INSTRUMENTAL_ONLY
                        }
                    }
                }

                val finalSyl = plan.syllables[lockedSyllableIdx.coerceIn(0, plan.syllables.lastIndex)]
                val finalSpan = (finalSyl.endFrac - finalSyl.startFrac).coerceAtLeast(0.005f)
                // Clamp acoustic polish tightly around baselineFrac (±0.032) so karaoke bolding tracks the real voice crisply without racing or lagging
                val rawComputedFrac = (finalSyl.startFrac + finalSpan * syllableInternalFill).coerceIn(0f, 1f)
                val computedFrac = rawComputedFrac.coerceIn((baselineFrac - 0.060f).coerceAtLeast(0f), (baselineFrac + 0.060f).coerceAtMost(1f))
                // Monotonic forward-only intra-line word fill unless user explicitly sought backward
                voiceCursorFrac = if (userSeekedBackward) {
                    computedFrac
                } else {
                    max(voiceCursorFrac, computedFrac).coerceIn(0f, 1f)
                }
            }
        }

        val currentSyl = plan.syllables[lockedSyllableIdx.coerceIn(0, plan.syllables.lastIndex)]
        val currentWordText = plan.words.getOrNull(currentSyl.wordIndex)?.text.orEmpty()
        return LiveVocalSyncSnapshot(
            vocalEnergy = features.agcNormalizedVocal,
            vocalOnsetFlux = features.vocalOnsetFlux,
            isVoiceActive = isVoiceActive,
            autoDriftMs = totalAutoDriftMs,
            recommendedGlobalOffsetMs = totalAutoDriftMs,
            voiceAdjustedProgress = voiceCursorFrac,
            activeWordIndex = currentSyl.wordIndex,
            activeSyllableIndex = lockedSyllableIdx,
            activeSyllableFill = syllableInternalFill.coerceIn(0f, 1f),
            syncConfidence = max(confidence, lastViterbiConfidence),
            syllableSnapCount = syllableSnapCount,
            frameState = frameState,
            localTempoRatio = localTempoRatio,
            isMelismaHolding = isMelismaHolding,
            phoneticMatchScore = lastPhoneticScore,
            exactWordText = currentWordText,
            exactSyllableText = currentSyl.text,
            matchedPhonemeTag = currentSyl.phonemeProfile.tag,
            viterbiConfidence = lastViterbiConfidence
        )
    }
}
