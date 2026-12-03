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
    val vocalOnsetFlux: Float = 0f,
    val sibilantFlux: Float = 0f,
    val isPercussionDominant: Boolean = false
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
 * Multi-Band Vocal Formant & Harmonic Isolation Analyzer:
 * Extracts singing-voice-specific acoustic features from `AudioTelemetry.fftBins`
 * while actively suppressing kick drums, bass drops, and unpitched percussion washes.
 */
object VocalFormantAnalyzer {

    fun analyze(
        telemetry: AudioTelemetry,
        prevF1: Float,
        prevF2: Float,
        prevSibilant: Float
    ): VocalAcousticFeatures {
        val bins = telemetry.fftBins
        val n = bins.size

        val f1Vowel: Float
        val f2Presence: Float
        val sibilant: Float
        val percussive: Float
        val tonality: Float

        if (n >= 24) {
            // Sub-bass & kick band (bins 0..3)
            var bassSum = 0f
            for (i in 0..3) bassSum += bins[i]
            percussive = ((bassSum / 4f) * 0.65f + telemetry.subBassEnergy * 0.35f).coerceIn(0f, 1f)

            // F1 Vocal Formant / Vowel Body (~300Hz - 950Hz, bins 4..9)
            var f1Sum = 0f
            var f1Weight = 0f
            for (i in 4..9) {
                val w = if (i in 5..8) 1.35f else 0.9f
                f1Sum += bins[i] * w
                f1Weight += w
            }
            f1Vowel = (f1Sum / f1Weight).coerceIn(0f, 1f)

            // F2/F3 Vocal Presence & Articulation (~1000Hz - 3400Hz, bins 10..17)
            var f2Sum = 0f
            var f2Weight = 0f
            for (i in 10..17) {
                val w = if (i in 11..15) 1.45f else 0.95f
                f2Sum += bins[i] * w
                f2Weight += w
            }
            f2Presence = (f2Sum / f2Weight).coerceIn(0f, 1f)

            // Sibilance / Consonant Attack Band (~3800Hz - 7500Hz, bins 18..23)
            var sibSum = 0f
            for (i in 18..23) sibSum += bins[i]
            sibilant = (sibSum / 6f).coerceIn(0f, 1f)

            // Spectral Tonality (1 - Spectral Flatness) across vocal band 4..17
            // Singing voice has sharp harmonic peaks (high tonality); cymbals/noise are flat (low tonality).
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
            f1Vowel = telemetry.midEnergy.coerceIn(0f, 1f)
            f2Presence = (telemetry.midEnergy * 0.72f + telemetry.trebleEnergy * 0.28f).coerceIn(0f, 1f)
            sibilant = telemetry.trebleEnergy.coerceIn(0f, 1f)
            percussive = (telemetry.subBassEnergy * 0.65f + telemetry.bassEnergy * 0.35f).coerceIn(0f, 1f)
            tonality = 0.55f
        }

        val isPercussionDominant = percussive > (f1Vowel + f2Presence) * 0.78f && percussive > 0.38f

        // Weighted isolated vocal energy with harmonic tonality boost and kick/bass rejection
        val rawVocal = (f1Vowel * 0.44f) +
            (f2Presence * 0.46f) +
            (sibilant * 0.14f) -
            (percussive * 0.34f)
        val tonalMultiplier = (0.72f + tonality * 0.42f).coerceIn(0.65f, 1.15f)
        val isolated = (rawVocal * tonalMultiplier * if (isPercussionDominant) 0.55f else 1.0f)
            .coerceIn(0f, 1f)

        val f1Flux = (f1Vowel - prevF1).coerceAtLeast(0f)
        val f2Flux = (f2Presence - prevF2).coerceAtLeast(0f)
        val sibFlux = (sibilant - prevSibilant).coerceAtLeast(0f)
        val combinedVocalFlux = (f1Flux * 0.42f + f2Flux * 0.58f) * if (isPercussionDominant) 0.45f else 1.0f

        return VocalAcousticFeatures(
            f1VowelEnergy = f1Vowel,
            f2PresenceEnergy = f2Presence,
            sibilantEnergy = sibilant,
            percussiveEnergy = percussive,
            spectralTonality = tonality,
            isolatedVocalEnergy = isolated,
            vocalOnsetFlux = combinedVocalFlux.coerceIn(0f, 1f),
            sibilantFlux = sibFlux.coerceIn(0f, 1f),
            isPercussionDominant = isPercussionDominant
        )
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
        return VocalFormantAnalyzer.analyze(telemetry, 0f, 0f, 0f).isolatedVocalEnergy
    }
}

/**
 * Multi-Feature Real-Time Radio Mid-Song Position Detector:
 * Never blindly starts radio lyrics at `00:00`!
 * Builds a dual-channel 4 Hz (250 ms/bucket) song fingerprint (vocal envelope + phrase-entry pulse)
 * and cross-correlates it against live radio audio to lock onto the exact airing verse, chorus, or bridge.
 */
class RadioSongPositionDetector {
    private val bucketMs = 250L
    private val maxLiveBuckets = 48 // 12 seconds rolling vocal fingerprint
    private val liveVocalProfile = ArrayDeque<Float>(maxLiveBuckets + 2)
    private val liveOnsetProfile = ArrayDeque<Float>(maxLiveBuckets + 2)
    private var songProfile: FloatArray = FloatArray(0)
    private var songEntryProfile: FloatArray = FloatArray(0)
    private var songProfileHash: Int = 0
    private var lastSampleWallMs: Long = 0L
    private var lastSearchWallMs: Long = 0L
    private var prevVocalSample: Float = 0f
    private var adaptiveFloor: Float = 0.08f
    private var currentLock: RadioPositionLockResult = RadioPositionLockResult()

    fun reset() {
        liveVocalProfile.clear()
        liveOnsetProfile.clear()
        lastSampleWallMs = 0L
        lastSearchWallMs = 0L
        prevVocalSample = 0f
        adaptiveFloor = 0.08f
        currentLock = RadioPositionLockResult()
    }

    private fun ensureSongProfile(parsed: ParsedLyrics) {
        val hash = parsed.lines.size * 31 + (parsed.lines.firstOrNull()?.timestampMs?.hashCode() ?: 0) +
            (parsed.lines.lastOrNull()?.timestampMs?.hashCode() ?: 0)
        if (hash == songProfileHash && songProfile.isNotEmpty()) return
        songProfileHash = hash

        if (!parsed.isSynced || parsed.lines.isEmpty()) {
            songProfile = FloatArray(0)
            songEntryProfile = FloatArray(0)
            return
        }

        val endMs = (parsed.lines.last().timestampMs + 6_000L).coerceAtLeast(30_000L)
        val totalBuckets = ((endMs / bucketMs) + 1L).toInt().coerceIn(40, 2_400)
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
        if (!isPlaying || !parsed.isSynced || parsed.lines.isEmpty()) return currentLock
        ensureSongProfile(parsed)
        if (songProfile.size < 24) return currentLock

        val now = System.currentTimeMillis()
        if (lastSampleWallMs == 0L || now - lastSampleWallMs >= bucketMs) {
            lastSampleWallMs = now
            val rawVocal = VocalSyncLyricsEngine.computeVocalFormantEnergy(telemetry)
            val rate = if (rawVocal < adaptiveFloor) 0.12f else 0.02f
            adaptiveFloor = (adaptiveFloor + (rawVocal - adaptiveFloor) * rate).coerceIn(0.03f, 0.30f)
            val normalizedVocal = ((rawVocal - adaptiveFloor) / (0.45f - adaptiveFloor).coerceAtLeast(0.12f))
                .coerceIn(0f, 1f)
            val onsetPulse = (normalizedVocal - prevVocalSample).coerceAtLeast(0f)
            prevVocalSample = normalizedVocal

            if (liveVocalProfile.size >= maxLiveBuckets) liveVocalProfile.removeFirst()
            if (liveOnsetProfile.size >= maxLiveBuckets) liveOnsetProfile.removeFirst()
            liveVocalProfile.addLast(normalizedVocal)
            liveOnsetProfile.addLast(onsetPulse)
        }

        val analyzedSec = (liveVocalProfile.size * bucketMs) / 1000f
        if (liveVocalProfile.size < 16) {
            currentLock = currentLock.copy(
                analyzedSeconds = analyzedSec,
                statusLabel = "DETECTING SONG POSITION (${analyzedSec.toInt()}s / 4s)..."
            )
            return currentLock
        }

        if (now - lastSearchWallMs < 1_000L) return currentLock
        lastSearchWallMs = now

        val window = liveVocalProfile.toFloatArray()
        val onsetWindow = liveOnsetProfile.toFloatArray()
        val wLen = window.size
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
        if (wVar < 0.02f) {
            currentLock = currentLock.copy(
                analyzedSeconds = analyzedSec,
                statusLabel = "WAITING FOR SINGING VOICE..."
            )
            return currentLock
        }

        var bestOffset = 0
        var bestScore = -1f
        for (offset in 0..maxOffset) {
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
                val onsetBonus = (onsetAlign / wLen).coerceIn(0f, 0.25f)
                val score = pearson * 0.85f + onsetBonus * 0.60f
                if (score > bestScore) {
                    bestScore = score
                    bestOffset = offset
                }
            }
        }

        val estimatedNowMs = (bestOffset + wLen) * bucketMs
        val matchedLineIdx = LrcParser.activeLineIndex(parsed, estimatedNowMs, 0L)
        val confidence = ((bestScore + 0.15f) / 0.85f).coerceIn(0f, 1f)
        val locked = bestScore >= 0.30f && matchedLineIdx >= 0

        currentLock = RadioPositionLockResult(
            isLocked = locked,
            estimatedSongMs = estimatedNowMs,
            matchedLineIndex = matchedLineIdx,
            confidence = confidence,
            analyzedSeconds = analyzedSec,
            statusLabel = if (locked) {
                "AUTO-LOCKED AT ${LrcParser.formatTimestamp(estimatedNowMs)} (${(confidence * 100).toInt()}%)"
            } else {
                "SCANNING LIVE PART OF SONG (${analyzedSec.toInt()}s)..."
            }
        )
        return currentLock
    }
}

/**
 * Voice-Dominant Real-Time Syllable & Melisma Alignment Tracker:
 * - Does NOT solely rely on LRC timestamps: uses LRC only as a macro anchor while driving
 *   syllable progression directly from isolated human vocal formants (F1/F2/F3), consonant attacks,
 *   sustained vowel melisma holds, breath-pause freezes, and ±5,000 ms Huber-robust drift locking.
 */
class LiveVocalSyncTracker {
    private var lastLineIndex: Int = -1
    private var lastUpdateWallMs: Long = 0L
    private var lastSyllableSnapWallMs: Long = 0L
    private var prevF1: Float = 0f
    private var prevF2: Float = 0f
    private var prevSibilant: Float = 0f
    private var smoothedVocalEnergy: Float = 0f
    private var adaptiveNoiseFloor: Float = 0.065f
    private var voiceCursorFrac: Float = 0f
    private var lineVocalEntered: Boolean = false
    private var silenceHoldMs: Long = 0L
    private var sustainHoldMs: Long = 0L
    private var calibratedDriftMs: Float = 0f
    private var localTempoRatio: Float = 1.0f
    private var syllableSnapCount: Int = 0
    private val recentEntryDrifts = ArrayDeque<Float>(9)
    private val recentAttackIntervalsMs = ArrayDeque<Long>(8)

    fun reset() {
        lastLineIndex = -1
        lastUpdateWallMs = 0L
        lastSyllableSnapWallMs = 0L
        prevF1 = 0f
        prevF2 = 0f
        prevSibilant = 0f
        smoothedVocalEnergy = 0f
        adaptiveNoiseFloor = 0.065f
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
        voiceSyncEnabled: Boolean
    ): LiveVocalSyncSnapshot {
        val nowWall = System.currentTimeMillis()
        val dtMs = if (lastUpdateWallMs == 0L) 16L else (nowWall - lastUpdateWallMs).coerceIn(4L, 120L)
        val dtSec = dtMs / 1000f
        lastUpdateWallMs = nowWall

        val features = VocalFormantAnalyzer.analyze(telemetry, prevF1, prevF2, prevSibilant)
        prevF1 = features.f1VowelEnergy
        prevF2 = features.f2PresenceEnergy
        prevSibilant = features.sibilantEnergy

        smoothedVocalEnergy = smoothedVocalEnergy * 0.58f + features.isolatedVocalEnergy * 0.42f

        if (isPlaying) {
            val floorRate = if (smoothedVocalEnergy < adaptiveNoiseFloor) 0.14f else 0.012f
            adaptiveNoiseFloor = (adaptiveNoiseFloor + (smoothedVocalEnergy - adaptiveNoiseFloor) * floorRate)
                .coerceIn(0.03f, 0.30f)
        }

        val vocalThreshold = (adaptiveNoiseFloor + 0.060f).coerceIn(0.085f, 0.40f)
        val onsetThreshold = (adaptiveNoiseFloor * 0.38f + 0.042f).coerceIn(0.045f, 0.18f)
        val sibilantThreshold = (adaptiveNoiseFloor * 0.32f + 0.055f).coerceIn(0.055f, 0.22f)

        val isVoiceActive = isPlaying && !features.isPercussionDominant &&
            (smoothedVocalEnergy > vocalThreshold || features.vocalOnsetFlux > onsetThreshold)

        if (isVoiceActive) {
            silenceHoldMs = 0L
            if (features.vocalOnsetFlux < onsetThreshold * 0.6f && features.f1VowelEnergy > vocalThreshold * 0.9f) {
                sustainHoldMs = (sustainHoldMs + dtMs).coerceAtMost(4_000L)
            } else {
                sustainHoldMs = 0L
            }
        } else if (isPlaying) {
            silenceHoldMs = (silenceHoldMs + dtMs).coerceAtMost(5_000L)
            sustainHoldMs = 0L
        }

        val confidence = (recentEntryDrifts.size / 3f).coerceIn(0f, 1f)

        if (plan == null || plan.syllables.isEmpty()) {
            return LiveVocalSyncSnapshot(
                vocalEnergy = smoothedVocalEnergy,
                vocalOnsetFlux = features.vocalOnsetFlux,
                isVoiceActive = isVoiceActive,
                autoDriftMs = calibratedDriftMs.toLong(),
                syncConfidence = confidence,
                syllableSnapCount = syllableSnapCount,
                frameState = if (!isPlaying) VocalFrameState.SILENCE else if (isVoiceActive) VocalFrameState.VOCAL_SUSTAIN else VocalFrameState.INSTRUMENTAL_ONLY,
                localTempoRatio = localTempoRatio
            )
        }

        val spanMs = (plan.endMs - plan.startMs).coerceAtLeast(500L)
        val effectivePosMs = positionMs + if (voiceSyncEnabled) calibratedDriftMs.toLong() else 0L
        val linearFrac = ((effectivePosMs - plan.startMs).toFloat() / spanMs.toFloat()).coerceIn(0f, 1f)

        if (plan.lineIndex != lastLineIndex) {
            lastLineIndex = plan.lineIndex
            // Wait for the real singer's voice if we arrived early on an instrumental intro/gap!
            voiceCursorFrac = if (voiceSyncEnabled && !isVoiceActive && linearFrac < 0.35f) 0f else linearFrac
            lineVocalEntered = isVoiceActive || linearFrac > 0.38f
            syllableSnapCount = 0
            sustainHoldMs = 0L
        }

        var frameState = VocalFrameState.SILENCE
        var isMelismaHolding = false

        if (!voiceSyncEnabled || !isPlaying) {
            voiceCursorFrac = linearFrac
            frameState = if (isPlaying) VocalFrameState.VOCAL_SUSTAIN else VocalFrameState.SILENCE
        } else {
            // 1. ±5,000 ms Huber-Robust Auto-Drift Calibration on Real Vocal Entry
            if (!lineVocalEntered && isVoiceActive) {
                lineVocalEntered = true
                val entryDeltaMs = (plan.startMs - positionMs).toFloat()
                if (abs(entryDeltaMs) <= 5_000f) {
                    if (recentEntryDrifts.size >= 7) recentEntryDrifts.removeFirst()
                    recentEntryDrifts.addLast(entryDeltaMs)
                    val sorted = recentEntryDrifts.sorted()
                    val medianDrift = sorted[sorted.size / 2]
                    val blend = if (recentEntryDrifts.size == 1) 0.75f else 0.48f
                    calibratedDriftMs = (calibratedDriftMs * (1f - blend) + medianDrift * blend)
                        .coerceIn(-5_000f, 5_000f)
                }
            }

            val currentSylIdx = plan.syllables.indexOfLast { voiceCursorFrac >= it.startFrac }
                .coerceIn(0, plan.syllables.lastIndex)
            val currentSyl = plan.syllables[currentSylIdx]
            val nextSyl = plan.syllables.getOrNull(currentSylIdx + 1)

            // 2. Phonetic-Aware Syllable Attack Detection (matches plosives, sibilants, and vowel swells)
            val refractoryMs = 78L
            val nextAttackTriggered = nextSyl != null &&
                (nowWall - lastSyllableSnapWallMs) >= refractoryMs &&
                !features.isPercussionDominant &&
                when (nextSyl.onsetClass) {
                    SyllableOnsetClass.SIBILANT ->
                        features.sibilantFlux > sibilantThreshold || features.vocalOnsetFlux > onsetThreshold * 0.9f
                    SyllableOnsetClass.PLOSIVE ->
                        features.vocalOnsetFlux > onsetThreshold
                    SyllableOnsetClass.NASAL_LIQUID, SyllableOnsetClass.VOWEL_ONSET ->
                        features.vocalOnsetFlux > onsetThreshold * 0.82f && features.f1VowelEnergy > vocalThreshold * 0.85f
                }

            if (nextAttackTriggered && nextSyl != null) {
                val distToNext = nextSyl.startFrac - voiceCursorFrac
                // Wide ±34% vocal authority so voice attacks override imprecise LRC timing!
                if (distToNext in 0.003f..0.34f && nextSyl.startFrac <= linearFrac + 0.34f) {
                    val attackGap = nowWall - lastSyllableSnapWallMs
                    if (attackGap in 80L..1_600L) {
                        if (recentAttackIntervalsMs.size >= 6) recentAttackIntervalsMs.removeFirst()
                        recentAttackIntervalsMs.addLast(attackGap)
                        val avgGapSec = (recentAttackIntervalsMs.average() / 1000.0).toFloat().coerceAtLeast(0.09f)
                        val liveSylPerSec = 1f / avgGapSec
                        val ratio = (liveSylPerSec / plan.expectedSyllablesPerSec.coerceAtLeast(0.8f)).coerceIn(0.55f, 1.85f)
                        localTempoRatio = localTempoRatio * 0.65f + ratio * 0.35f
                    }
                    voiceCursorFrac = nextSyl.startFrac + 0.004f
                    lastSyllableSnapWallMs = nowWall
                    syllableSnapCount++
                    frameState = VocalFrameState.VOCAL_ATTACK
                }
            }

            // 3. Sustained Vowel / Melisma Hold Detection (keeps active syllable glowing while held)
            if (currentSyl.isSustainedTarget && isVoiceActive && sustainHoldMs >= 260L && features.vocalOnsetFlux < onsetThreshold * 0.55f) {
                isMelismaHolding = true
                frameState = VocalFrameState.MELISMA_HOLD
            } else if (!isVoiceActive) {
                frameState = if (silenceHoldMs in 90L..900L) VocalFrameState.BREATH_PAUSE else VocalFrameState.INSTRUMENTAL_ONLY
            } else if (frameState != VocalFrameState.VOCAL_ATTACK) {
                frameState = VocalFrameState.VOCAL_SUSTAIN
            }

            // 4. Voice-Dominant Cursor Integration (LRC only acts as a ±35% safety corridor)
            val maxLead = if (plan.usesEnhancedTimestamps) 0.18f else 0.36f
            val maxLag = if (plan.usesEnhancedTimestamps) 0.18f else 0.34f

            val baseAdvancePerSec = (1f / (spanMs / 1000f)) * localTempoRatio
            val targetFrac = when {
                !lineVocalEntered && linearFrac < 0.32f -> linearFrac * 0.10f
                isMelismaHolding -> min(currentSyl.endFrac - 0.004f, voiceCursorFrac + baseAdvancePerSec * dtSec * 0.25f)
                    .coerceAtLeast(voiceCursorFrac)
                !isVoiceActive && silenceHoldMs in 90L..1_100L && linearFrac < 0.90f ->
                    // Freeze cursor during breath/instrumental pauses instead of drifting ahead
                    voiceCursorFrac
                isVoiceActive -> {
                    val acousticStep = voiceCursorFrac + baseAdvancePerSec * dtSec * (0.90f + smoothedVocalEnergy * 0.35f)
                    val lrcPull = linearFrac + (smoothedVocalEnergy * 0.06f + features.vocalOnsetFlux * 0.10f).coerceAtMost(maxLead)
                    acousticStep * 0.62f + lrcPull * 0.38f
                }
                else -> linearFrac
            }.coerceIn((linearFrac - maxLag).coerceAtLeast(0f), min(1f, linearFrac + maxLead))

            val catchupRate = when (frameState) {
                VocalFrameState.VOCAL_ATTACK -> 22.0f
                VocalFrameState.VOCAL_SUSTAIN -> 15.0f
                VocalFrameState.MELISMA_HOLD -> 3.5f
                VocalFrameState.BREATH_PAUSE -> 2.0f
                else -> 4.5f
            }
            val alpha = (dtSec * catchupRate).coerceIn(0.06f, 0.85f)
            val nextFrac = voiceCursorFrac + (targetFrac - voiceCursorFrac) * alpha

            voiceCursorFrac = if (linearFrac + 0.14f < voiceCursorFrac) {
                linearFrac
            } else {
                max(voiceCursorFrac, nextFrac).coerceIn(0f, 1f)
            }
        }

        val activeSylIdx = plan.syllables.indexOfLast { voiceCursorFrac >= it.startFrac }
            .coerceIn(0, plan.syllables.lastIndex)
        val activeSyl = plan.syllables[activeSylIdx]
        val sylSpan = (activeSyl.endFrac - activeSyl.startFrac).coerceAtLeast(0.005f)
        val sylFill = ((voiceCursorFrac - activeSyl.startFrac) / sylSpan).coerceIn(0f, 1f)

        return LiveVocalSyncSnapshot(
            vocalEnergy = smoothedVocalEnergy,
            vocalOnsetFlux = features.vocalOnsetFlux,
            isVoiceActive = isVoiceActive,
            autoDriftMs = calibratedDriftMs.toLong(),
            voiceAdjustedProgress = voiceCursorFrac,
            activeWordIndex = activeSyl.wordIndex,
            activeSyllableIndex = activeSylIdx,
            activeSyllableFill = sylFill,
            syncConfidence = confidence,
            syllableSnapCount = syllableSnapCount,
            frameState = frameState,
            localTempoRatio = localTempoRatio,
            isMelismaHolding = isMelismaHolding
        )
    }
}
