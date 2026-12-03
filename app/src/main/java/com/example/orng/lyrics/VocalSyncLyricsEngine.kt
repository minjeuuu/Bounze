package com.example.orng.lyrics

import com.example.orng.audio.AudioTelemetry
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

enum class VocalFrameState {
    SILENCE,
    INSTRUMENTAL_ONLY,
    BREATH_PAUSE,
    VOCAL_ATTACK,
    VOCAL_SUSTAIN,
    MELISMA_HOLD
}

data class VocalAcousticFeatures(
    val f1VowelEnergy: Float = 0f,
    val f2PresenceEnergy: Float = 0f,
    val sibilantEnergy: Float = 0f,
    val percussiveEnergy: Float = 0f,
    val spectralTonality: Float = 0f,
    val isolatedVocalEnergy: Float = 0f,
    val agcNormalizedVocal: Float = 0f,
    val vocalOnsetFlux: Float = 0f,
    val sibilantFlux: Float = 0f,
    val energyDerivative: Float = 0f,
    val isPercussionDominant: Boolean = false,
    val hasValidSignal: Boolean = false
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
    val isSustainedTarget: Boolean = false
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
    val expectedSyllablesPerSec: Float = 3.2f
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
    val isMelismaHolding: Boolean = false
)

data class RadioPositionLockResult(
    val isLocked: Boolean = false,
    val estimatedSongMs: Long = 0L,
    val matchedLineIndex: Int = -1,
    val confidence: Float = 0f,
    val analyzedSeconds: Float = 0f,
    val statusLabel: String = "LISTENING TO VOCAL RHYTHM..."
)

/**
 * Multi-Band Vocal Formant & Harmonic Isolation Analyzer with Automatic Gain Control (AGC):
 * - Extracts F1 vowel body, F2/F3 vocal presence, and sibilant consonant energy from `fftBins`.
 * - Falls back seamlessly to `midEnergy` / `trebleEnergy` / `rms` if `fftBins` are empty or quiet.
 * - Uses smooth ratio-based bass attenuation instead of hard subtraction so heavy kick drums
 *   never zero out the singing voice.
 */
object VocalFormantAnalyzer {

    fun analyze(
        telemetry: AudioTelemetry,
        prevF1: Float,
        prevF2: Float,
        prevSibilant: Float,
        prevIsolated: Float,
        agcPeakRef: Float = 0.35f
    ): VocalAcousticFeatures {
        val bins = telemetry.fftBins
        val n = bins.size
        var binSum = 0f
        for (i in 0 until n) binSum += bins[i]
        val hasBins = n >= 24 && binSum > 0.002f

        val f1Vowel: Float
        val f2Presence: Float
        val sibilant: Float
        val percussive: Float
        val tonality: Float

        if (hasBins) {
            var bassSum = 0f
            for (i in 0..3) bassSum += bins[i]
            percussive = ((bassSum / 4f) * 0.65f + telemetry.subBassEnergy * 0.35f).coerceIn(0f, 1f)

            var f1Sum = 0f
            var f1Weight = 0f
            for (i in 4..9) {
                val w = if (i in 5..8) 1.40f else 0.90f
                f1Sum += bins[i] * w
                f1Weight += w
            }
            f1Vowel = (f1Sum / f1Weight).coerceIn(0f, 1f)

            var f2Sum = 0f
            var f2Weight = 0f
            for (i in 10..17) {
                val w = if (i in 11..15) 1.50f else 0.95f
                f2Sum += bins[i] * w
                f2Weight += w
            }
            f2Presence = (f2Sum / f2Weight).coerceIn(0f, 1f)

            var sibSum = 0f
            for (i in 18..23) sibSum += bins[i]
            sibilant = (sibSum / 6f).coerceIn(0f, 1f)

            var arithSum = 0f
            var logSum = 0.0
            val count = 14
            for (i in 4..17) {
                val v = bins[i].coerceAtLeast(0.0005f)
                arithSum += v
                logSum += ln(v.toDouble())
            }
            val arithMean = (arithSum / count).coerceAtLeast(0.0005f)
            val geomMean = exp(logSum / count).toFloat()
            val flatness = (geomMean / arithMean).coerceIn(0f, 1f)
            tonality = (1f - flatness).coerceIn(0f, 1f)
        } else {
            val mid = max(telemetry.midEnergy, telemetry.rms * 0.85f).coerceIn(0f, 1f)
            val treb = telemetry.trebleEnergy.coerceIn(0f, 1f)
            f1Vowel = mid
            f2Presence = (mid * 0.72f + treb * 0.28f).coerceIn(0f, 1f)
            sibilant = treb
            percussive = (telemetry.subBassEnergy * 0.65f + telemetry.bassEnergy * 0.35f).coerceIn(0f, 1f)
            tonality = 0.60f
        }

        val vocalBandRaw = (f1Vowel * 0.48f) + (f2Presence * 0.42f) + (sibilant * 0.10f)
        val isPercussionDominant = percussive > (vocalBandRaw * 2.15f + 0.08f) && percussive > 0.42f

        val bassAttenuation = if (isPercussionDominant) {
            0.62f
        } else {
            (1f - (percussive * 0.22f)).coerceIn(0.70f, 1.0f)
        }
        val tonalMultiplier = (0.78f + tonality * 0.38f).coerceIn(0.72f, 1.16f)
        val isolated = (vocalBandRaw * tonalMultiplier * bassAttenuation).coerceIn(0f, 1f)
        val agcNorm = (isolated / agcPeakRef.coerceAtLeast(0.04f)).coerceIn(0f, 1f)

        val f1Flux = (f1Vowel - prevF1).coerceAtLeast(0f)
        val f2Flux = (f2Presence - prevF2).coerceAtLeast(0f)
        val sibFlux = (sibilant - prevSibilant).coerceAtLeast(0f)
        val combinedVocalFlux = (f1Flux * 0.42f + f2Flux * 0.58f) * if (isPercussionDominant) 0.55f else 1.0f
        val derivative = isolated - prevIsolated
        val hasValidSignal = isolated > 0.004f || telemetry.rms > 0.004f || hasBins

        return VocalAcousticFeatures(
            f1VowelEnergy = f1Vowel,
            f2PresenceEnergy = f2Presence,
            sibilantEnergy = sibilant,
            percussiveEnergy = percussive,
            spectralTonality = tonality,
            isolatedVocalEnergy = isolated,
            agcNormalizedVocal = agcNorm,
            vocalOnsetFlux = combinedVocalFlux.coerceIn(0f, 1f),
            sibilantFlux = sibFlux.coerceIn(0f, 1f),
            energyDerivative = derivative,
            isPercussionDominant = isPercussionDominant,
            hasValidSignal = hasValidSignal
        )
    }
}

/**
 * Automatic Global LRC Offset Calibrator (±15,000 ms):
 * Solves delayed or early LRC files (e.g., singer starts at 00:08 while LRC Line 0 is at 00:12.58):
 * - Listens during the intro BEFORE Line 0's timestamp arrives.
 * - Tracks the instrumental intro floor (piano/synth/drums) and detects the exact moment the
 *   human singing voice enters (sustained F2 vocal presence jump for ≥ 260 ms).
 * - Immediately computes `globalOffsetMs = firstLyricMs - detectedVocalStartMs` so Line 0 and
 *   every subsequent line snap to 0 ms delay automatically!
 */
class AutoLrcOffsetCalibrator {
    private var lastTrackSignature: Int = 0
    private var introBaselineVocal: Float = 0.05f
    private var introSampleCount: Int = 0
    private var sustainedVocalMs: Long = 0L
    private var candidateVocalStartMs: Long = -1L
    private var lastUpdateWallMs: Long = 0L

    var lockedGlobalOffsetMs: Long = 0L
        private set

    var isLocked: Boolean = false
        private set

    fun reset() {
        lastTrackSignature = 0
        introBaselineVocal = 0.05f
        introSampleCount = 0
        sustainedVocalMs = 0L
        candidateVocalStartMs = -1L
        lastUpdateWallMs = 0L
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
        }

        if (!isPlaying || !features.hasValidSignal || isLocked) {
            lastUpdateWallMs = System.currentTimeMillis()
            return lockedGlobalOffsetMs
        }

        val now = System.currentTimeMillis()
        val dtMs = if (lastUpdateWallMs == 0L) 16L else (now - lastUpdateWallMs).coerceIn(4L, 120L)
        lastUpdateWallMs = now

        val firstLineMs = firstLyricLine.timestampMs.coerceAtLeast(0L)
        // Only calibrate if we are within 15 seconds before the first LRC line
        if (positionMs < (firstLineMs - 15_000L).coerceAtLeast(1_200L)) {
            introBaselineVocal = introBaselineVocal * 0.92f + features.f2PresenceEnergy * 0.08f
            introSampleCount++
            return 0L
        }

        // If playback already passed the first line without an early vocal entry, lock at 0 ms
        if (positionMs > firstLineMs + 1_500L) {
            isLocked = true
            lockedGlobalOffsetMs = 0L
            return 0L
        }

        // Learn intro instrumental floor during the first ~1.5s of playback
        if (introSampleCount < 30 && positionMs < 3_000L) {
            introBaselineVocal = introBaselineVocal * 0.85f + features.f2PresenceEnergy * 0.15f
            introSampleCount++
            return 0L
        }

        // Detect true singing voice entry: strong F2 vocal presence jump above intro instrumental floor
        val vocalEntryThreshold = (introBaselineVocal * 1.65f + 0.045f).coerceIn(0.085f, 0.36f)
        val isStrongSingingNow = !features.isPercussionDominant &&
            features.f2PresenceEnergy > vocalEntryThreshold &&
            features.f1VowelEnergy > 0.06f &&
            features.spectralTonality > 0.25f

        if (isStrongSingingNow) {
            if (candidateVocalStartMs < 0L) {
                candidateVocalStartMs = positionMs
            }
            sustainedVocalMs += dtMs
            if (sustainedVocalMs >= 260L) {
                val delta = firstLineMs - candidateVocalStartMs
                // Only apply automatic global shift if LRC is genuinely delayed by > 700 ms (up to 15 s)
                if (delta in 700L..15_000L) {
                    lockedGlobalOffsetMs = delta
                } else {
                    lockedGlobalOffsetMs = 0L
                }
                isLocked = true
            }
        } else {
            sustainedVocalMs = (sustainedVocalMs - dtMs * 2L).coerceAtLeast(0L)
            if (sustainedVocalMs == 0L) {
                candidateVocalStartMs = -1L
                introBaselineVocal = introBaselineVocal * 0.96f + features.f2PresenceEnergy * 0.04f
            }
        }

        return lockedGlobalOffsetMs
    }
}

/**
 * Adaptive Rising-Edge Syllable Onset Detector:
 * Maintains a rolling median of vocal spectral flux so it detects genuine syllable articulations
 * immediately on the rising edge (zero delay) across both quiet ballads and fast rap/pop tracks.
 */
class SyllableOnsetDetector {
    private val fluxWindow = ArrayDeque<Float>(12)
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
        minRefractoryMs: Long = 65L
    ): Boolean {
        val flux = features.vocalOnsetFlux
        if (fluxWindow.size >= 10) fluxWindow.removeFirst()
        fluxWindow.addLast(flux)

        val sorted = fluxWindow.sorted()
        val medianFlux = if (sorted.isNotEmpty()) sorted[sorted.size / 2] else 0.012f

        if (flux < medianFlux * 1.05f || features.energyDerivative < -0.008f) {
            armedAfterDip = true
        }

        val elapsed = nowWallMs - lastTriggerWallMs
        if (elapsed < minRefractoryMs || features.isPercussionDominant) {
            prevFlux = flux
            return false
        }

        val adaptiveThresh = (medianFlux * 1.50f + 0.015f).coerceIn(0.017f, 0.14f)
        val sibilantThresh = (medianFlux * 1.35f + 0.022f).coerceIn(0.024f, 0.18f)
        val risingEdge = flux > prevFlux * 1.05f || features.energyDerivative > 0.016f

        val triggered = when (expectedClass) {
            SyllableOnsetClass.SIBILANT ->
                (features.sibilantFlux > sibilantThresh || flux > adaptiveThresh * 0.90f) && risingEdge
            SyllableOnsetClass.PLOSIVE ->
                flux > adaptiveThresh && risingEdge
            SyllableOnsetClass.NASAL_LIQUID, SyllableOnsetClass.VOWEL_ONSET ->
                (flux > adaptiveThresh * 0.76f || features.energyDerivative > 0.020f) &&
                    features.agcNormalizedVocal > 0.16f
        }

        prevFlux = flux
        if (triggered && (armedAfterDip || elapsed >= 130L)) {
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

    private val cyrillicVowelChars = setOf(
        'а', 'е', 'ё', 'и', 'о', 'у', 'ы', 'э', 'ю', 'я',
        'є', 'і', 'ї', 'ә', 'ө', 'ү', 'ұ', 'ъ'
    )

    private val greekVowelChars = setOf(
        'α', 'ε', 'η', 'ι', 'ο', 'υ', 'ω',
        'ά', 'έ', 'ή', 'ί', 'ό', 'ύ', 'ώ', 'ϊ', 'ϋ'
    )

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
            greekVowelChars.contains(low)
    }

    private fun isSyllabicScript(ch: Char): Boolean {
        val c = ch.code
        return c in 0xAC00..0xD7AF || // Hangul
            c in 0x3040..0x30FF ||    // Kana
            c in 0x4E00..0x9FFF ||    // CJK
            c in 0x1780..0x17FF ||    // Khmer
            c in 0x0E00..0x0EFF ||    // Thai / Lao
            c in 0x1000..0x109F       // Burmese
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

    fun splitWordIntoSyllables(word: String): List<String> {
        if (word.isBlank()) return emptyList()
        if (word.length <= 2) return listOf(word)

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
                                !word[i + 1].isLetterOrDigit()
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
            val trailingPart = word.substring(last.first).lowercase()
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
                    val pair = word.substring(nextVStart - 2, nextVStart).lowercase()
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

    private fun syllablePhoneticWeight(
        syllable: String,
        isLastInWord: Boolean,
        isLastInLine: Boolean
    ): Float {
        var w = 1.0f
        val vowelCount = syllable.count { isVowel(it) }
        if (vowelCount >= 2) w += 0.30f
        if (syllable.any { it in setOf('á', 'é', 'í', 'ó', 'ú', 'ー', '~') }) w += 0.24f
        if (syllable.length >= 4) w += 0.16f
        if (isLastInWord) {
            when {
                syllable.endsWith(",") || syllable.endsWith(";") -> w += 0.52f
                syllable.endsWith(".") || syllable.endsWith("!") || syllable.endsWith("?") -> w += 0.72f
                syllable.endsWith("—") || syllable.endsWith("-") -> w += 0.42f
            }
        }
        if (isLastInLine) w *= 1.32f
        return w.coerceIn(0.65f, 3.2f)
    }

    fun buildLinePlan(
        lineIndex: Int,
        line: LyricLine,
        nextLineStartMs: Long
    ): TimedLyricLinePlan {
        val startMs = line.timestampMs.coerceAtLeast(0L)
        val rawSpan = (nextLineStartMs - startMs).coerceAtLeast(600L)
        val vocalSpanMs = when {
            rawSpan > 7_500L -> (rawSpan * 0.72f).toLong().coerceAtLeast(2_000L)
            rawSpan > 4_500L -> (rawSpan * 0.84f).toLong().coerceAtLeast(1_400L)
            else -> (rawSpan * 0.93f).toLong().coerceAtLeast(550L)
        }
        val endMs = startMs + vocalSpanMs

        if (line.words.isNotEmpty()) {
            val timedWords = mutableListOf<TimedLyricWord>()
            val allSyllables = mutableListOf<TimedLyricSyllable>()

            line.words.forEachIndexed { wIdx, lw ->
                val rawWord = lw.text.trim()
                if (rawWord.isEmpty()) return@forEachIndexed
                val wStart = lw.timestampMs.coerceIn(startMs, endMs)
                val wEnd = (line.words.getOrNull(wIdx + 1)?.timestampMs ?: endMs)
                    .coerceIn(wStart + 70L, max(endMs, wStart + 70L))
                val trailingSpace = if (lw.text.endsWith(" ") || wIdx < line.words.lastIndex) " " else ""

                val sylTexts = splitWordIntoSyllables(rawWord)
                val sylWeights = sylTexts.mapIndexed { sIdx, st ->
                    syllablePhoneticWeight(st, sIdx == sylTexts.lastIndex, wIdx == line.words.lastIndex && sIdx == sylTexts.lastIndex)
                }
                val totalW = sylWeights.sum().coerceAtLeast(0.01f)
                var accW = 0f
                val wordSyllables = sylTexts.mapIndexed { sIdx, st ->
                    val sStart = wStart + ((accW / totalW) * (wEnd - wStart)).toLong()
                    accW += sylWeights[sIdx]
                    val sEnd = wStart + ((accW / totalW) * (wEnd - wStart)).toLong()
                    val sf = ((sStart - startMs).toFloat() / vocalSpanMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
                    val ef = ((sEnd - startMs).toFloat() / vocalSpanMs.coerceAtLeast(1L)).coerceIn(sf, 1f)
                    val isLastInLine = wIdx == line.words.lastIndex && sIdx == sylTexts.lastIndex
                    TimedLyricSyllable(
                        text = st,
                        startMs = sStart,
                        endMs = sEnd.coerceAtLeast(sStart + 35L),
                        startFrac = sf,
                        endFrac = ef,
                        weight = sylWeights[sIdx],
                        wordIndex = timedWords.size,
                        syllableIndexInWord = sIdx,
                        isLastInWord = sIdx == sylTexts.lastIndex,
                        onsetClass = classifySyllableOnset(st),
                        isSustainedTarget = isLastInLine || sylWeights[sIdx] >= 1.45f
                    )
                }
                allSyllables.addAll(wordSyllables)
                timedWords.add(
                    TimedLyricWord(
                        timedWords.size, rawWord, trailingSpace, wStart, wEnd,
                        ((wStart - startMs).toFloat() / vocalSpanMs.coerceAtLeast(1L)).coerceIn(0f, 1f),
                        ((wEnd - startMs).toFloat() / vocalSpanMs.coerceAtLeast(1L)).coerceIn(0f, 1f),
                        wordSyllables
                    )
                )
            }
            val expectedRate = (allSyllables.size.toFloat() / (vocalSpanMs / 1000f).coerceAtLeast(0.4f)).coerceIn(0.8f, 9.0f)
            return TimedLyricLinePlan(lineIndex, startMs, endMs, timedWords, allSyllables, true, expectedRate)
        }

        val rawText = line.text.trim()
        if (rawText.isEmpty()) return TimedLyricLinePlan(lineIndex, startMs, endMs, emptyList(), emptyList(), false)

        val rawWords = rawText.split(Regex("\\s+")).filter { it.isNotBlank() }
        val wordSyllableLists = rawWords.map { splitWordIntoSyllables(it) }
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
                val isLastInLine = wIdx == rawWords.lastIndex && sIdx == syls.lastIndex
                val timedSyl = TimedLyricSyllable(
                    text = st,
                    startMs = sStartMs,
                    endMs = sEndMs.coerceAtLeast(sStartMs + 35L),
                    startFrac = sStartFrac,
                    endFrac = sEndFrac,
                    weight = weight,
                    wordIndex = wIdx,
                    syllableIndexInWord = sIdx,
                    isLastInWord = sIdx == syls.lastIndex,
                    onsetClass = classifySyllableOnset(st),
                    isSustainedTarget = isLastInLine || weight >= 1.45f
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
        val expectedRate = (allSyllables.size.toFloat() / (vocalSpanMs / 1000f).coerceAtLeast(0.4f)).coerceIn(0.8f, 9.0f)
        return TimedLyricLinePlan(lineIndex, startMs, endMs, timedWords, allSyllables, false, expectedRate)
    }

    fun computeVocalFormantEnergy(telemetry: AudioTelemetry): Float {
        return VocalFormantAnalyzer.analyze(telemetry, 0f, 0f, 0f, 0f).isolatedVocalEnergy
    }
}

/**
 * Two-Phase Real-Time Radio Mid-Song Position Detector (Acquire -> Monotonic Local Track):
 * - Phase 1 (Acquire): Cross-correlates 4 Hz auto-ranged vocal envelope + phrase-entry pulses.
 * - Phase 2 (Track): Advances `trackedSongMs` smoothly at 1:1 real-time wall-clock speed and
 *   only fine-tunes within ±3,500 ms so repeated choruses never hijack sync backward.
 */
class RadioSongPositionDetector {
    private val bucketMs = 250L
    private val maxLiveBuckets = 48
    private val liveRawVocal = ArrayDeque<Float>(maxLiveBuckets + 2)
    private val liveOnsetProfile = ArrayDeque<Float>(maxLiveBuckets + 2)
    private var songProfile: FloatArray = FloatArray(0)
    private var songEntryProfile: FloatArray = FloatArray(0)
    private var songProfileHash: Int = 0
    private var songMaxMs: Long = 0L

    private var lastFrameWallMs: Long = 0L
    private var lastSampleWallMs: Long = 0L
    private var lastSearchWallMs: Long = 0L
    private var prevVocalSample: Float = 0f

    private var isTrackingLocked: Boolean = false
    private var trackedSongMs: Long = 0L
    private var lockedConfidence: Float = 0f
    private var currentLock: RadioPositionLockResult = RadioPositionLockResult()

    fun reset() {
        liveRawVocal.clear()
        liveOnsetProfile.clear()
        lastFrameWallMs = 0L
        lastSampleWallMs = 0L
        lastSearchWallMs = 0L
        prevVocalSample = 0f
        isTrackingLocked = false
        trackedSongMs = 0L
        lockedConfidence = 0f
        currentLock = RadioPositionLockResult()
    }

    fun anchorToSongMs(songMs: Long, parsed: ParsedLyrics) {
        val clamped = songMs.coerceAtLeast(0L)
        isTrackingLocked = true
        trackedSongMs = clamped
        lockedConfidence = 0.95f
        lastFrameWallMs = System.currentTimeMillis()
        lastSearchWallMs = lastFrameWallMs
        val idx = LrcParser.activeLineIndex(parsed, clamped, 0L).coerceAtLeast(0)
        currentLock = RadioPositionLockResult(
            isLocked = true,
            estimatedSongMs = clamped,
            matchedLineIndex = idx,
            confidence = 0.95f,
            analyzedSeconds = (liveRawVocal.size * bucketMs) / 1000f,
            statusLabel = "SYNC LOCKED AT ${LrcParser.formatTimestamp(clamped)}"
        )
    }

    private fun ensureSongProfile(parsed: ParsedLyrics) {
        val hash = parsed.lines.size * 31 + (parsed.lines.firstOrNull()?.timestampMs?.hashCode() ?: 0) +
            (parsed.lines.lastOrNull()?.timestampMs?.hashCode() ?: 0)
        if (hash == songProfileHash && songProfile.isNotEmpty()) return
        songProfileHash = hash
        isTrackingLocked = false

        if (!parsed.isSynced || parsed.lines.isEmpty()) {
            songProfile = FloatArray(0)
            songEntryProfile = FloatArray(0)
            songMaxMs = 0L
            return
        }

        songMaxMs = (parsed.lines.last().timestampMs + 8_000L).coerceAtLeast(30_000L)
        val totalBuckets = ((songMaxMs / bucketMs) + 1L).toInt().coerceIn(40, 2_400)
        val profile = FloatArray(totalBuckets) { 0f }
        val entries = FloatArray(totalBuckets) { 0f }

        parsed.lines.forEachIndexed { idx, line ->
            val text = line.text.trim()
            if (text.isEmpty() || text == "♪" || text.startsWith("[")) return@forEachIndexed
            val startMs = line.timestampMs.coerceAtLeast(0L)
            val nextStartMs = parsed.lines.getOrNull(idx + 1)?.timestampMs ?: (startMs + 4_000L)
            val rawSpan = (nextStartMs - startMs).coerceAtLeast(600L)
            val sylCount = VocalSyncLyricsEngine.countLineSyllables(text).coerceAtLeast(1)
            val expectedVocalMs = min(rawSpan, max(900L, sylCount * 320L))
            val density = (sylCount.toFloat() / (expectedVocalMs / 1000f)).coerceIn(0.6f, 5.5f) / 5.5f

            val bStart = (startMs / bucketMs).toInt().coerceIn(0, totalBuckets - 1)
            val bEnd = ((startMs + expectedVocalMs) / bucketMs).toInt().coerceIn(bStart, totalBuckets - 1)
            entries[bStart] = 1.0f
            if (bStart + 1 < totalBuckets) entries[bStart + 1] = max(entries[bStart + 1], 0.5f)

            for (b in bStart..bEnd) {
                val posInLine = if (bEnd > bStart) (b - bStart).toFloat() / (bEnd - bStart) else 0.5f
                val env = if (posInLine < 0.15f) 0.75f else if (posInLine > 0.85f) 0.70f else 1.0f
                profile[b] = max(profile[b], (0.35f + density * 0.65f) * env)
            }
        }
        songProfile = profile
        songEntryProfile = entries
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
        ensureSongProfile(parsed)
        if (songProfile.size < 20) return currentLock

        val now = System.currentTimeMillis()
        val dtWall = if (lastFrameWallMs == 0L) 0L else (now - lastFrameWallMs).coerceIn(0L, 500L)
        lastFrameWallMs = now

        if (lastSampleWallMs == 0L || now - lastSampleWallMs >= bucketMs) {
            lastSampleWallMs = now
            val rawVocal = max(
                VocalSyncLyricsEngine.computeVocalFormantEnergy(telemetry),
                telemetry.rms * 0.65f
            ).coerceIn(0f, 1f)
            val onsetPulse = (rawVocal - prevVocalSample).coerceAtLeast(0f)
            prevVocalSample = rawVocal

            if (liveRawVocal.size >= maxLiveBuckets) liveRawVocal.removeFirst()
            if (liveOnsetProfile.size >= maxLiveBuckets) liveOnsetProfile.removeFirst()
            liveRawVocal.addLast(rawVocal)
            liveOnsetProfile.addLast(onsetPulse)
        }

        val analyzedSec = (liveRawVocal.size * bucketMs) / 1000f

        if (isTrackingLocked) {
            trackedSongMs = (trackedSongMs + dtWall).coerceIn(0L, songMaxMs)
            val liveLineIdx = LrcParser.activeLineIndex(parsed, trackedSongMs, 0L).coerceAtLeast(0)
            currentLock = currentLock.copy(
                isLocked = true,
                estimatedSongMs = trackedSongMs,
                matchedLineIndex = liveLineIdx,
                analyzedSeconds = analyzedSec,
                statusLabel = "AUTO-LOCKED AT ${LrcParser.formatTimestamp(trackedSongMs)} (${(lockedConfidence * 100).toInt()}%)"
            )
            if (now - lastSearchWallMs < 2_500L || liveRawVocal.size < 16) {
                return currentLock
            }
        } else {
            if (liveRawVocal.size < 14) {
                currentLock = currentLock.copy(
                    analyzedSeconds = analyzedSec,
                    statusLabel = "DETECTING SONG POSITION (${analyzedSec.toInt()}s / 3.5s)..."
                )
                return currentLock
            }
            if (now - lastSearchWallMs < 900L) return currentLock
        }

        lastSearchWallMs = now

        val rawArr = liveRawVocal.toFloatArray()
        val wLen = rawArr.size
        var minV = Float.MAX_VALUE
        var maxV = 0f
        for (v in rawArr) {
            if (v < minV) minV = v
            if (v > maxV) maxV = v
        }
        val spanV = maxV - minV

        if (spanV < 0.002f) {
            if (!isTrackingLocked && analyzedSec >= 7.5f) {
                val firstStart = parsed.lines.firstOrNull()?.timestampMs ?: 0L
                anchorToSongMs(firstStart, parsed)
            }
            return currentLock
        }

        val window = FloatArray(wLen) { idx -> ((rawArr[idx] - minV) / spanV).coerceIn(0f, 1f) }
        val onsetRaw = liveOnsetProfile.toFloatArray()
        val onsetWindow = FloatArray(wLen) { idx -> (onsetRaw[idx] / spanV).coerceIn(0f, 1f) }

        val maxOffset = songProfile.size - wLen
        if (maxOffset <= 0) return currentLock

        var wMean = 0f
        for (v in window) wMean += v
        wMean /= wLen

        var wVar = 0f
        for (v in window) {
            val d = v - wMean
            wVar += d * d
        }
        if (wVar < 0.0005f) return currentLock

        val searchStart: Int
        val searchEnd: Int
        if (isTrackingLocked) {
            val expectedOffset = ((trackedSongMs / bucketMs).toInt() - wLen).coerceIn(0, maxOffset)
            searchStart = (expectedOffset - 14).coerceIn(0, maxOffset)
            searchEnd = (expectedOffset + 14).coerceIn(searchStart, maxOffset)
        } else {
            searchStart = 0
            searchEnd = maxOffset
        }

        var bestOffset = searchStart
        var bestScore = -1f
        for (offset in searchStart..searchEnd) {
            var sMean = 0f
            for (i in 0 until wLen) sMean += songProfile[offset + i]
            sMean /= wLen

            var num = 0f
            var sVar = 0f
            var onsetAlign = 0f
            for (i in 0 until wLen) {
                val dw = window[i] - wMean
                val ds = songProfile[offset + i] - sMean
                num += dw * ds
                sVar += ds * ds
                onsetAlign += onsetWindow[i] * songEntryProfile[offset + i]
            }
            val denom = sqrt(wVar * sVar)
            if (denom > 0.0001f) {
                val pearson = num / denom
                val onsetBonus = (onsetAlign / wLen).coerceIn(0f, 0.28f)
                val score = pearson * 0.82f + onsetBonus * 0.65f
                if (score > bestScore) {
                    bestScore = score
                    bestOffset = offset
                }
            }
        }

        val candidateMs = (bestOffset + wLen) * bucketMs
        val confidence = ((bestScore + 0.22f) / 0.85f).coerceIn(0f, 1f)

        if (isTrackingLocked) {
            if (bestScore >= 0.30f) {
                val delta = (candidateMs - trackedSongMs).coerceIn(-2_000L, 2_000L)
                trackedSongMs = (trackedSongMs + (delta * 0.35f).toLong()).coerceIn(0L, songMaxMs)
                lockedConfidence = (lockedConfidence * 0.7f + confidence * 0.3f).coerceIn(0.5f, 0.99f)
            }
        } else {
            val locked = bestScore >= 0.26f || analyzedSec >= 7.5f
            if (locked) {
                isTrackingLocked = true
                trackedSongMs = candidateMs.coerceIn(0L, songMaxMs)
                lockedConfidence = confidence.coerceIn(0.45f, 0.99f)
            }
        }

        val finalMs = if (isTrackingLocked) trackedSongMs else candidateMs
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
                "SCANNING LIVE PART OF SONG (${analyzedSec.toInt()}s)..."
            }
        )
        return currentLock
    }
}

/**
 * Zero-Delay Syllable-by-Syllable Voice-Locked Alignment Tracker with Intro Global Offset Auto-Calibration:
 * - Automatically detects delayed LRC files during the intro via `AutoLrcOffsetCalibrator` (±15,000 ms)
 *   and exposes `recommendedGlobalOffsetMs` in `LiveVocalSyncSnapshot`.
 * - Enforces a monotonic LRC floor during active singing so fast rap/pop lines never lag behind.
 */
class LiveVocalSyncTracker {
    private val onsetDetector = SyllableOnsetDetector()
    private val globalOffsetCalibrator = AutoLrcOffsetCalibrator()
    private var lastLineIndex: Int = -1
    private var lastUpdateWallMs: Long = 0L
    private var lastSyllableAttackWallMs: Long = 0L
    private var prevF1: Float = 0f
    private var prevF2: Float = 0f
    private var prevSibilant: Float = 0f
    private var prevIsolated: Float = 0f
    private var smoothedVocalEnergy: Float = 0f
    private var adaptiveNoiseFloor: Float = 0.025f
    private var agcPeakEnergy: Float = 0.22f

    private var lockedSyllableIdx: Int = 0
    private var syllableInternalFill: Float = 0f
    private var voiceCursorFrac: Float = 0f
    private var lineVocalEntered: Boolean = false
    private var silenceHoldMs: Long = 0L
    private var sustainHoldMs: Long = 0L
    private var calibratedDriftMs: Float = 0f
    private var localTempoRatio: Float = 1.0f
    private var syllableSnapCount: Int = 0

    private val recentEntryDrifts = ArrayDeque<Float>(9)
    private val recentAttackIntervalsMs = ArrayDeque<Long>(8)
    private val predictiveVisualLeadMs: Long = 85L

    fun reset() {
        onsetDetector.reset()
        globalOffsetCalibrator.reset()
        lastLineIndex = -1
        lastUpdateWallMs = 0L
        lastSyllableAttackWallMs = 0L
        prevF1 = 0f
        prevF2 = 0f
        prevSibilant = 0f
        prevIsolated = 0f
        smoothedVocalEnergy = 0f
        adaptiveNoiseFloor = 0.025f
        agcPeakEnergy = 0.22f
        lockedSyllableIdx = 0
        syllableInternalFill = 0f
        voiceCursorFrac = 0f
        lineVocalEntered = false
        silenceHoldMs = 0L
        sustainHoldMs = 0L
        calibratedDriftMs = 0f
        localTempoRatio = 1.0f
        syllableSnapCount = 0
        recentEntryDrifts.clear()
        recentAttackIntervalsMs.clear()
    }

    fun step(
        plan: TimedLyricLinePlan?,
        positionMs: Long,
        telemetry: AudioTelemetry,
        isPlaying: Boolean,
        voiceSyncEnabled: Boolean,
        parsedLyrics: ParsedLyrics? = null
    ): LiveVocalSyncSnapshot {
        val nowWall = System.currentTimeMillis()
        val dtMs = if (lastUpdateWallMs == 0L) 16L else (nowWall - lastUpdateWallMs).coerceIn(4L, 120L)
        val dtSec = dtMs / 1000f
        lastUpdateWallMs = nowWall

        val features = VocalFormantAnalyzer.analyze(
            telemetry = telemetry,
            prevF1 = prevF1,
            prevF2 = prevF2,
            prevSibilant = prevSibilant,
            prevIsolated = prevIsolated,
            agcPeakRef = agcPeakEnergy
        )
        prevF1 = features.f1VowelEnergy
        prevF2 = features.f2PresenceEnergy
        prevSibilant = features.sibilantEnergy
        prevIsolated = features.isolatedVocalEnergy

        smoothedVocalEnergy = smoothedVocalEnergy * 0.55f + features.isolatedVocalEnergy * 0.45f

        if (isPlaying && features.hasValidSignal) {
            agcPeakEnergy = if (smoothedVocalEnergy > agcPeakEnergy) {
                agcPeakEnergy * 0.70f + smoothedVocalEnergy * 0.30f
            } else {
                (agcPeakEnergy * 0.992f).coerceAtLeast(0.06f)
            }
            val floorRate = if (smoothedVocalEnergy < adaptiveNoiseFloor) 0.16f else 0.012f
            adaptiveNoiseFloor = (adaptiveNoiseFloor + (smoothedVocalEnergy - adaptiveNoiseFloor) * floorRate)
                .coerceIn(0.008f, agcPeakEnergy * 0.55f)
        }

        // Run intro global offset calibrator BEFORE Line 0 so delayed LRCs snap to 0 ms immediately
        val autoGlobalOffsetMs = if (voiceSyncEnabled && parsedLyrics != null) {
            globalOffsetCalibrator.update(parsedLyrics, positionMs, features, isPlaying)
        } else {
            0L
        }

        val vocalThreshold = (adaptiveNoiseFloor + (agcPeakEnergy - adaptiveNoiseFloor) * 0.20f)
            .coerceIn(0.018f, 0.35f)
        val isVoiceActive = isPlaying && features.hasValidSignal && !features.isPercussionDominant &&
            (smoothedVocalEnergy > vocalThreshold || features.vocalOnsetFlux > 0.025f)

        if (isVoiceActive) {
            silenceHoldMs = 0L
            if (features.vocalOnsetFlux < 0.022f && features.agcNormalizedVocal > 0.28f) {
                sustainHoldMs = (sustainHoldMs + dtMs).coerceAtMost(4_000L)
            } else {
                sustainHoldMs = 0L
            }
        } else if (isPlaying) {
            silenceHoldMs = (silenceHoldMs + dtMs).coerceAtMost(5_000L)
            sustainHoldMs = 0L
        }

        val totalAutoDriftMs = autoGlobalOffsetMs + calibratedDriftMs.toLong()
        val confidence = if (globalOffsetCalibrator.isLocked && autoGlobalOffsetMs != 0L) {
            0.92f
        } else {
            (recentEntryDrifts.size / 3f).coerceIn(0f, 1f)
        }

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
                localTempoRatio = localTempoRatio
            )
        }

        val spanMs = (plan.endMs - plan.startMs).coerceAtLeast(500L)
        val effectivePosMs = positionMs + if (voiceSyncEnabled) (totalAutoDriftMs + predictiveVisualLeadMs) else 0L
        val linearFrac = ((effectivePosMs - plan.startMs).toFloat() / spanMs.toFloat()).coerceIn(0f, 1f)

        if (plan.lineIndex != lastLineIndex) {
            lastLineIndex = plan.lineIndex
            onsetDetector.reset()
            syllableSnapCount = 0
            sustainHoldMs = 0L
            val initIdx = plan.syllables.indexOfLast { linearFrac >= it.startFrac }.coerceIn(0, plan.syllables.lastIndex)
            lockedSyllableIdx = initIdx
            val syl = plan.syllables[initIdx]
            val sylSpan = (syl.endFrac - syl.startFrac).coerceAtLeast(0.005f)
            syllableInternalFill = ((linearFrac - syl.startFrac) / sylSpan).coerceIn(0f, 1f)
            voiceCursorFrac = linearFrac
            lineVocalEntered = isVoiceActive || !features.hasValidSignal || linearFrac > 0.18f
        }

        var frameState = VocalFrameState.SILENCE
        var isMelismaHolding = false

        if (!voiceSyncEnabled || !isPlaying || !features.hasValidSignal) {
            voiceCursorFrac = linearFrac
            lockedSyllableIdx = plan.syllables.indexOfLast { linearFrac >= it.startFrac }.coerceIn(0, plan.syllables.lastIndex)
            val syl = plan.syllables[lockedSyllableIdx]
            val sylSpan = (syl.endFrac - syl.startFrac).coerceAtLeast(0.005f)
            syllableInternalFill = ((linearFrac - syl.startFrac) / sylSpan).coerceIn(0f, 1f)
            frameState = if (isPlaying) VocalFrameState.VOCAL_SUSTAIN else VocalFrameState.SILENCE
        } else {
            if (!lineVocalEntered && isVoiceActive) {
                lineVocalEntered = true
                val entryDeltaMs = (plan.startMs - (positionMs + autoGlobalOffsetMs)).toFloat()
                if (abs(entryDeltaMs) <= 6_000f) {
                    if (recentEntryDrifts.size >= 7) recentEntryDrifts.removeFirst()
                    recentEntryDrifts.addLast(entryDeltaMs)
                    val sorted = recentEntryDrifts.sorted()
                    val medianDrift = sorted[sorted.size / 2]
                    val blend = if (recentEntryDrifts.size == 1) 0.55f else 0.35f
                    calibratedDriftMs = (calibratedDriftMs * (1f - blend) + medianDrift * blend)
                        .coerceIn(-6_000f, 6_000f)
                }
                lastSyllableAttackWallMs = nowWall
            }

            if (linearFrac + 0.25f < voiceCursorFrac) {
                val seekIdx = plan.syllables.indexOfLast { linearFrac >= it.startFrac }.coerceIn(0, plan.syllables.lastIndex)
                lockedSyllableIdx = seekIdx
                syllableInternalFill = 0f
                voiceCursorFrac = linearFrac
            }

            val nextSyl = plan.syllables.getOrNull(lockedSyllableIdx + 1)
            val nextAttack = nextSyl != null && onsetDetector.detectSyllableAttack(
                features = features,
                expectedClass = nextSyl.onsetClass,
                nowWallMs = nowWall,
                minRefractoryMs = 65L
            )

            if (nextAttack && nextSyl != null && (syllableInternalFill >= 0.20f || nowWall - lastSyllableAttackWallMs >= 95L)) {
                if (nextSyl.startFrac <= linearFrac + 0.35f) {
                    val gapMs = nowWall - lastSyllableAttackWallMs
                    if (gapMs in 70L..1_500L) {
                        if (recentAttackIntervalsMs.size >= 6) recentAttackIntervalsMs.removeFirst()
                        recentAttackIntervalsMs.addLast(gapMs)
                        val avgGapSec = (recentAttackIntervalsMs.average() / 1000.0).toFloat().coerceAtLeast(0.085f)
                        val liveRate = 1f / avgGapSec
                        val ratio = (liveRate / plan.expectedSyllablesPerSec.coerceAtLeast(0.8f)).coerceIn(0.65f, 1.85f)
                        localTempoRatio = localTempoRatio * 0.60f + ratio * 0.40f
                    }
                    lockedSyllableIdx = (lockedSyllableIdx + 1).coerceAtMost(plan.syllables.lastIndex)
                    syllableInternalFill = 0.08f
                    lastSyllableAttackWallMs = nowWall
                    syllableSnapCount++
                    frameState = VocalFrameState.VOCAL_ATTACK
                }
            } else {
                val activeSyl = plan.syllables[lockedSyllableIdx.coerceIn(0, plan.syllables.lastIndex)]
                val expectedSylSec = ((activeSyl.endMs - activeSyl.startMs).coerceAtLeast(80L) / 1000f) / localTempoRatio

                when {
                    activeSyl.isSustainedTarget && isVoiceActive && sustainHoldMs >= 260L && features.vocalOnsetFlux < 0.025f && linearFrac < activeSyl.endFrac + 0.12f -> {
                        isMelismaHolding = true
                        frameState = VocalFrameState.MELISMA_HOLD
                        syllableInternalFill = (syllableInternalFill + (dtSec / expectedSylSec) * 0.28f).coerceIn(0f, 0.96f)
                    }
                    isVoiceActive -> {
                        frameState = VocalFrameState.VOCAL_SUSTAIN
                        val speedBoost = 0.95f + features.agcNormalizedVocal * 0.30f
                        syllableInternalFill += (dtSec / expectedSylSec) * speedBoost
                        if (syllableInternalFill >= 1.0f && lockedSyllableIdx < plan.syllables.lastIndex) {
                            lockedSyllableIdx++
                            syllableInternalFill = 0.05f
                            lastSyllableAttackWallMs = nowWall
                        } else {
                            syllableInternalFill = syllableInternalFill.coerceIn(0f, 1f)
                        }
                    }
                    else -> {
                        frameState = VocalFrameState.INSTRUMENTAL_ONLY
                    }
                }
            }

            val lrcSylIdx = plan.syllables.indexOfLast { linearFrac >= it.startFrac }.coerceIn(0, plan.syllables.lastIndex)
            if (lrcSylIdx > lockedSyllableIdx) {
                lockedSyllableIdx = lrcSylIdx
                val syl = plan.syllables[lrcSylIdx]
                val sylSpan = (syl.endFrac - syl.startFrac).coerceAtLeast(0.005f)
                syllableInternalFill = ((linearFrac - syl.startFrac) / sylSpan).coerceIn(0f, 1f)
            }

            val finalSyl = plan.syllables[lockedSyllableIdx.coerceIn(0, plan.syllables.lastIndex)]
            val finalSpan = (finalSyl.endFrac - finalSyl.startFrac).coerceAtLeast(0.005f)
            voiceCursorFrac = max(linearFrac, (finalSyl.startFrac + finalSpan * syllableInternalFill)).coerceIn(0f, 1f)
        }

        val activeSyl = plan.syllables[lockedSyllableIdx.coerceIn(0, plan.syllables.lastIndex)]
        return LiveVocalSyncSnapshot(
            vocalEnergy = features.agcNormalizedVocal,
            vocalOnsetFlux = features.vocalOnsetFlux,
            isVoiceActive = isVoiceActive,
            autoDriftMs = totalAutoDriftMs,
            recommendedGlobalOffsetMs = totalAutoDriftMs,
            voiceAdjustedProgress = voiceCursorFrac,
            activeWordIndex = activeSyl.wordIndex,
            activeSyllableIndex = lockedSyllableIdx,
            activeSyllableFill = syllableInternalFill.coerceIn(0f, 1f),
            syncConfidence = confidence,
            syllableSnapCount = syllableSnapCount,
            frameState = frameState,
            localTempoRatio = localTempoRatio,
            isMelismaHolding = isMelismaHolding
        )
    }
}
