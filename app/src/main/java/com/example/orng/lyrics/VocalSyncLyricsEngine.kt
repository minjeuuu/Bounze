package com.example.orng.lyrics

import com.example.orng.audio.AudioTelemetry
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

enum class VoiceSyncGranularity(val id: String, val label: String) {
    SYLLABLE("syllable", "SYLLABLE"),
    WORD("word", "WORD"),
    LINE("line", "LINE");

    fun next(): VoiceSyncGranularity {
        val all = entries
        return all[(all.indexOf(this) + 1) % all.size]
    }
}

data class TimedLyricSyllable(
    val text: String,
    val startMs: Long,
    val endMs: Long,
    val startFrac: Float,
    val endFrac: Float,
    val weight: Float,
    val wordIndex: Int,
    val syllableIndexInWord: Int,
    val isLastInWord: Boolean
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
    val usesEnhancedTimestamps: Boolean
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
    val syllableSnapCount: Int = 0
)

/**
 * Real-Time Voice-Synced Word-by-Word & Syllable-by-Syllable Karaoke Engine:
 * - Works on Standard Synced LRC, Enhanced LRC (`<mm:ss.xx>`), and Unsynced lyrics.
 * - Splits any language (English, Filipino, Irish, Spanish, Hangul, Kana, CJK, Cyrillic, Greek, etc.)
 *   into phonetically-weighted syllables & words.
 * - Uses live `AudioAnalysisBus.telemetry` vocal formants (300Hz–3.4kHz) with an adaptive noise floor
 *   to detect real syllable attacks, hold during singer breath pauses, and auto-calibrate global LRC
 *   drift up to ±1,800 ms so unreliable LRC timestamps stay locked to the actual voice.
 */
object VocalSyncLyricsEngine {

    private val latinVowelChars = setOf(
        'a', 'e', 'i', 'o', 'u', 'y',
        'á', 'é', 'í', 'ó', 'ú', 'à', 'è', 'ì', 'ò', 'ù',
        'â', 'ê', 'î', 'ô', 'û', 'ä', 'ë', 'ï', 'ö', 'ü',
        'ã', 'õ', 'å', 'ø', 'æ', 'œ', 'ą', 'ę', 'ő', 'ű', 'ă', 'ơ', 'ư'
    )

    private val cyrillicVowelChars = setOf(
        'а', 'е', 'ё', 'и', 'о', 'у', 'ы', 'э', 'ю', 'я',
        'є', 'і', 'ї', 'ә', 'ө', 'ү', 'ұ'
    )

    private val greekVowelChars = setOf(
        'α', 'ε', 'η', 'ι', 'ο', 'υ', 'ω',
        'ά', 'έ', 'ή', 'ί', 'ό', 'ύ', 'ώ', 'ϊ', 'ϋ'
    )

    private val smallJapaneseKana = setOf(
        'ゃ', 'ゅ', 'ょ', 'ぁ', 'ぃ', 'ぅ', 'ぇ', 'ぉ', 'っ', 'ー',
        'ャ', 'ュ', 'ョ', 'ァ', 'ィ', 'ゥ', 'ェ', 'ォ', 'ッ'
    )

    private fun isVowel(ch: Char): Boolean {
        val low = ch.lowercaseChar()
        return latinVowelChars.contains(low) ||
            cyrillicVowelChars.contains(low) ||
            greekVowelChars.contains(low)
    }

    private fun isCjkOrHangulOrKana(ch: Char): Boolean {
        val c = ch.code
        return c in 0xAC00..0xD7AF || // Hangul Syllables
            c in 0x3040..0x30FF ||    // Hiragana & Katakana
            c in 0x4E00..0x9FFF       // CJK Unified Ideographs
    }

    /**
     * Splits a single word into phonetic syllables across Latin, Filipino, Irish, Cyrillic,
     * Greek, Hangul, Kana, and CJK scripts without losing punctuation or apostrophes.
     */
    fun splitWordIntoSyllables(word: String): List<String> {
        if (word.isBlank()) return emptyList()
        if (word.length <= 2) return listOf(word)

        if (word.any { isCjkOrHangulOrKana(it) }) {
            val out = mutableListOf<String>()
            var i = 0
            while (i < word.length) {
                val ch = word[i]
                if (isCjkOrHangulOrKana(ch)) {
                    val sb = StringBuilder().append(ch)
                    while (i + 1 < word.length && (smallJapaneseKana.contains(word[i + 1]) || !word[i + 1].isLetterOrDigit())) {
                        sb.append(word[i + 1])
                        i++
                    }
                    out.add(sb.toString())
                    i++
                } else {
                    val start = i
                    while (i < word.length && !isCjkOrHangulOrKana(word[i])) i++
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

        // Silent trailing 'e' in English words (e.g., "love", "time", "shine")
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
            if (cut in 1 until word.length) {
                cutPoints.add(cut)
            }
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
        if (prev < word.length) {
            result.add(word.substring(prev))
        }
        return result.filter { it.isNotEmpty() }
    }

    private fun syllablePhoneticWeight(
        syllable: String,
        isLastInWord: Boolean,
        isLastInLine: Boolean
    ): Float {
        var w = 1.0f
        val vowelCount = syllable.count { isVowel(it) }
        if (vowelCount >= 2) w += 0.30f
        if (syllable.any { it in setOf('á', 'é', 'í', 'ó', 'ú', 'ー') }) w += 0.22f
        if (syllable.length >= 4) w += 0.18f
        if (isLastInWord) {
            when {
                syllable.endsWith(",") || syllable.endsWith(";") -> w += 0.55f
                syllable.endsWith(".") || syllable.endsWith("!") || syllable.endsWith("?") -> w += 0.75f
                syllable.endsWith("—") || syllable.endsWith("-") -> w += 0.45f
            }
        }
        if (isLastInLine) w *= 1.32f
        return w.coerceIn(0.65f, 3.2f)
    }

    /**
     * Builds a complete syllable-by-syllable and word-by-word timing plan for a lyric line.
     */
    fun buildLinePlan(
        lineIndex: Int,
        line: LyricLine,
        nextLineStartMs: Long
    ): TimedLyricLinePlan {
        val startMs = line.timestampMs.coerceAtLeast(0L)
        val rawSpan = (nextLineStartMs - startMs).coerceAtLeast(650L)
        // Compress long instrumental tails so syllables finish when the singer finishes
        val vocalSpanMs = when {
            rawSpan > 7_500L -> (rawSpan * 0.74f).toLong().coerceAtLeast(2_200L)
            rawSpan > 4_500L -> (rawSpan * 0.85f).toLong().coerceAtLeast(1_500L)
            else -> (rawSpan * 0.94f).toLong().coerceAtLeast(600L)
        }
        val endMs = startMs + vocalSpanMs

        // Case 1: Native Enhanced LRC (`<mm:ss.xx>word`)
        if (line.words.isNotEmpty()) {
            val timedWords = mutableListOf<TimedLyricWord>()
            val allSyllables = mutableListOf<TimedLyricSyllable>()

            line.words.forEachIndexed { wIdx, lw ->
                val rawWord = lw.text.trim()
                if (rawWord.isEmpty()) return@forEachIndexed
                val wStart = lw.timestampMs.coerceIn(startMs, endMs)
                val wEnd = (line.words.getOrNull(wIdx + 1)?.timestampMs ?: endMs)
                    .coerceIn(wStart + 80L, max(endMs, wStart + 80L))
                val trailingSpace = if (lw.text.endsWith(" ") || wIdx < line.words.lastIndex) " " else ""

                val sylTexts = splitWordIntoSyllables(rawWord)
                val sylWeights = sylTexts.mapIndexed { sIdx, st ->
                    syllablePhoneticWeight(
                        syllable = st,
                        isLastInWord = sIdx == sylTexts.lastIndex,
                        isLastInLine = wIdx == line.words.lastIndex && sIdx == sylTexts.lastIndex
                    )
                }
                val totalW = sylWeights.sum().coerceAtLeast(0.01f)
                var accW = 0f
                val wordSyllables = sylTexts.mapIndexed { sIdx, st ->
                    val sStart = wStart + ((accW / totalW) * (wEnd - wStart)).toLong()
                    accW += sylWeights[sIdx]
                    val sEnd = wStart + ((accW / totalW) * (wEnd - wStart)).toLong()
                    val sf = ((sStart - startMs).toFloat() / vocalSpanMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
                    val ef = ((sEnd - startMs).toFloat() / vocalSpanMs.coerceAtLeast(1L)).coerceIn(sf, 1f)
                    TimedLyricSyllable(
                        text = st,
                        startMs = sStart,
                        endMs = sEnd.coerceAtLeast(sStart + 40L),
                        startFrac = sf,
                        endFrac = ef,
                        weight = sylWeights[sIdx],
                        wordIndex = timedWords.size,
                        syllableIndexInWord = sIdx,
                        isLastInWord = sIdx == sylTexts.lastIndex
                    )
                }
                allSyllables.addAll(wordSyllables)
                timedWords.add(
                    TimedLyricWord(
                        wordIndex = timedWords.size,
                        text = rawWord,
                        trailingSpace = trailingSpace,
                        startMs = wStart,
                        endMs = wEnd,
                        startFrac = ((wStart - startMs).toFloat() / vocalSpanMs.coerceAtLeast(1L)).coerceIn(0f, 1f),
                        endFrac = ((wEnd - startMs).toFloat() / vocalSpanMs.coerceAtLeast(1L)).coerceIn(0f, 1f),
                        syllables = wordSyllables
                    )
                )
            }

            return TimedLyricLinePlan(
                lineIndex = lineIndex,
                startMs = startMs,
                endMs = endMs,
                words = timedWords,
                syllables = allSyllables,
                usesEnhancedTimestamps = true
            )
        }

        // Case 2: Standard Synced LRC -> Phonetic Word & Syllable Timing Plan
        val rawText = line.text.trim()
        if (rawText.isEmpty()) {
            return TimedLyricLinePlan(lineIndex, startMs, endMs, emptyList(), emptyList(), false)
        }

        val rawWords = rawText.split(Regex("\\s+")).filter { it.isNotBlank() }
        val wordSyllableLists = rawWords.map { splitWordIntoSyllables(it) }

        val flatWeights = mutableListOf<Float>()
        wordSyllableLists.forEachIndexed { wIdx, syls ->
            syls.forEachIndexed { sIdx, st ->
                flatWeights.add(
                    syllablePhoneticWeight(
                        syllable = st,
                        isLastInWord = sIdx == syls.lastIndex,
                        isLastInLine = wIdx == wordSyllableLists.lastIndex && sIdx == syls.lastIndex
                    )
                )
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
                val timedSyl = TimedLyricSyllable(
                    text = st,
                    startMs = sStartMs,
                    endMs = sEndMs.coerceAtLeast(sStartMs + 40L),
                    startFrac = sStartFrac,
                    endFrac = sEndFrac,
                    weight = weight,
                    wordIndex = wIdx,
                    syllableIndexInWord = sIdx,
                    isLastInWord = sIdx == syls.lastIndex
                )
                wordSyllables.add(timedSyl)
                allSyllables.add(timedSyl)
            }

            val wEndFrac = (accWeight / totalWeight).coerceIn(wStartFrac, 1f)
            val wEndMs = startMs + (wEndFrac * vocalSpanMs).toLong()
            timedWords.add(
                TimedLyricWord(
                    wordIndex = wIdx,
                    text = wordStr,
                    trailingSpace = if (wIdx < rawWords.lastIndex) " " else "",
                    startMs = wStartMs,
                    endMs = wEndMs.coerceAtLeast(wStartMs + 60L),
                    startFrac = wStartFrac,
                    endFrac = wEndFrac,
                    syllables = wordSyllables
                )
            )
        }

        return TimedLyricLinePlan(
            lineIndex = lineIndex,
            startMs = startMs,
            endMs = endMs,
            words = timedWords,
            syllables = allSyllables,
            usesEnhancedTimestamps = false
        )
    }

    /**
     * Extracts human singing-voice formant energy (0f..1f) from `AudioAnalysisBus.telemetry`.
     * Focuses on 300Hz–3.4kHz vocal presence bins while subtracting sub-bass kick-drum bleed.
     */
    fun computeVocalFormantEnergy(telemetry: AudioTelemetry): Float {
        val bins = telemetry.fftBins
        val fftVocalBand = if (bins.size >= 20) {
            var weightedSum = 0f
            var weightTotal = 0f
            for (i in 4..18) {
                // Peak sensitivity around 800Hz–2.4kHz (human vocal 1st/2nd formants)
                val w = if (i in 7..14) 1.4f else 0.9f
                weightedSum += bins[i] * w
                weightTotal += w
            }
            weightedSum / weightTotal
        } else {
            telemetry.midEnergy
        }
        val vocalRaw = (fftVocalBand * 0.58f) +
            (telemetry.midEnergy * 0.32f) +
            (telemetry.trebleEnergy * 0.16f) -
            (telemetry.subBassEnergy * 0.28f) -
            (telemetry.bassEnergy * 0.08f)
        return vocalRaw.coerceIn(0f, 1f)
    }
}

/**
 * Stateful Real-Time Syllable-Onset & Auto-Drift Voice-Lock Tracker:
 * - Active on BOTH Standard Synced LRC and Enhanced LRC (never bypassed on unreliable LRCs).
 * - Maintains an adaptive vocal noise floor so ballads and loud tracks both track accurately.
 * - Detects discrete vocal syllable attacks (spectral flux peaks with 115ms refractory debounce)
 *   and magnetically snaps the syllable cursor to the singer's real articulation.
 * - Auto-calibrates global LRC drift up to ±1,800ms using a median-filtered rolling window.
 */
class LiveVocalSyncTracker {
    private var lastLineIndex: Int = -1
    private var lastUpdateWallMs: Long = 0L
    private var lastSyllableSnapWallMs: Long = 0L
    private var prevVocalEnergy: Float = 0f
    private var smoothedVocalEnergy: Float = 0f
    private var adaptiveNoiseFloor: Float = 0.08f
    private var voiceCursorFrac: Float = 0f
    private var lineVocalEntered: Boolean = false
    private var silenceHoldMs: Long = 0L
    private var calibratedDriftMs: Float = 0f
    private var syllableSnapCount: Int = 0
    private val recentEntryDrifts = ArrayDeque<Float>(9)

    fun reset() {
        lastLineIndex = -1
        lastUpdateWallMs = 0L
        lastSyllableSnapWallMs = 0L
        prevVocalEnergy = 0f
        smoothedVocalEnergy = 0f
        adaptiveNoiseFloor = 0.08f
        voiceCursorFrac = 0f
        lineVocalEntered = false
        silenceHoldMs = 0L
        calibratedDriftMs = 0f
        syllableSnapCount = 0
        recentEntryDrifts.clear()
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

        val rawVocal = VocalSyncLyricsEngine.computeVocalFormantEnergy(telemetry)
        val flux = (rawVocal - prevVocalEnergy).coerceAtLeast(0f)
        prevVocalEnergy = rawVocal
        smoothedVocalEnergy = smoothedVocalEnergy * 0.68f + rawVocal * 0.32f

        // Adaptive noise floor: tracks quiet background slowly upward, drops faster on silence
        if (isPlaying) {
            val floorRate = if (smoothedVocalEnergy < adaptiveNoiseFloor) 0.10f else 0.012f
            adaptiveNoiseFloor = (adaptiveNoiseFloor + (smoothedVocalEnergy - adaptiveNoiseFloor) * floorRate)
                .coerceIn(0.04f, 0.35f)
        }

        val vocalThreshold = (adaptiveNoiseFloor + 0.075f).coerceIn(0.11f, 0.45f)
        val onsetThreshold = (adaptiveNoiseFloor * 0.45f + 0.055f).coerceIn(0.06f, 0.22f)
        val isVoiceActive = isPlaying && (smoothedVocalEnergy > vocalThreshold || flux > onsetThreshold)

        if (isVoiceActive) {
            silenceHoldMs = 0L
        } else if (isPlaying) {
            silenceHoldMs = (silenceHoldMs + dtMs).coerceAtMost(5_000L)
        }

        val confidence = (recentEntryDrifts.size / 5f).coerceIn(0f, 1f)

        if (plan == null || plan.syllables.isEmpty()) {
            return LiveVocalSyncSnapshot(
                vocalEnergy = smoothedVocalEnergy,
                vocalOnsetFlux = flux,
                isVoiceActive = isVoiceActive,
                autoDriftMs = calibratedDriftMs.toLong(),
                syncConfidence = confidence,
                syllableSnapCount = syllableSnapCount
            )
        }

        val spanMs = (plan.endMs - plan.startMs).coerceAtLeast(500L)
        val effectivePosMs = positionMs + if (voiceSyncEnabled) calibratedDriftMs.toLong() else 0L
        val linearFrac = ((effectivePosMs - plan.startMs).toFloat() / spanMs.toFloat()).coerceIn(0f, 1f)

        // New line transition -> reset line state & watch for real vocal entry
        if (plan.lineIndex != lastLineIndex) {
            lastLineIndex = plan.lineIndex
            voiceCursorFrac = if (voiceSyncEnabled && !isVoiceActive && linearFrac < 0.22f) 0f else linearFrac
            lineVocalEntered = isVoiceActive || linearFrac > 0.24f
            syllableSnapCount = 0
        }

        if (!voiceSyncEnabled || !isPlaying) {
            voiceCursorFrac = linearFrac
        } else {
            // 1. Wide-Range Auto-Drift Calibration (±1,800ms) for unreliable LRC files
            if (!lineVocalEntered && isVoiceActive) {
                lineVocalEntered = true
                val entryDeltaMs = (plan.startMs - positionMs).toFloat()
                if (abs(entryDeltaMs) <= 1_800f) {
                    if (recentEntryDrifts.size >= 7) recentEntryDrifts.removeFirst()
                    recentEntryDrifts.addLast(entryDeltaMs)
                    val sorted = recentEntryDrifts.sorted()
                    val medianDrift = sorted[sorted.size / 2]
                    calibratedDriftMs = (calibratedDriftMs * 0.65f + medianDrift * 0.35f)
                        .coerceIn(-1_800f, 1_800f)
                }
            }

            // 2. Syllable-Onset Magnetic Snapping (115ms refractory debounce)
            val currentSylIdx = plan.syllables.indexOfLast { voiceCursorFrac >= it.startFrac }
                .coerceIn(0, plan.syllables.lastIndex)
            val isSyllableAttack = flux > onsetThreshold && (nowWall - lastSyllableSnapWallMs) >= 115L

            if (isSyllableAttack && currentSylIdx < plan.syllables.lastIndex) {
                val nextSyl = plan.syllables[currentSylIdx + 1]
                val distToNext = nextSyl.startFrac - voiceCursorFrac
                // Snap cleanly to the next syllable if the singer articulates it within ±16% of linear clock
                if (distToNext in 0.005f..0.18f && nextSyl.startFrac <= linearFrac + 0.16f) {
                    voiceCursorFrac = nextSyl.startFrac + 0.004f
                    lastSyllableSnapWallMs = nowWall
                    syllableSnapCount++
                }
            }

            // 3. Voice-Elastic Pacing (holds during breaths, glides smoothly on vocal sustain)
            val maxLead = if (plan.usesEnhancedTimestamps) 0.08f else 0.16f
            val maxLag = if (plan.usesEnhancedTimestamps) 0.10f else 0.18f

            val targetFrac = when {
                // Singer hasn't started the line yet -> hold at start briefly instead of racing ahead
                !lineVocalEntered && linearFrac < 0.20f -> (linearFrac * 0.25f)
                // Singer paused mid-line for a breath -> ease gently behind linear clock
                !isVoiceActive && silenceHoldMs in 140L..650L && linearFrac < 0.85f ->
                    (linearFrac - 0.07f).coerceAtLeast(voiceCursorFrac)
                // Active singing -> track vocal energy & onset momentum slightly ahead
                isVoiceActive -> (linearFrac + (smoothedVocalEnergy * 0.05f + flux * 0.08f).coerceAtMost(maxLead))
                // Long instrumental tail after singing ended -> finish cleanly with linear clock
                else -> linearFrac
            }.coerceIn((linearFrac - maxLag).coerceAtLeast(0f), min(1f, linearFrac + maxLead))

            val catchupRate = if (isVoiceActive) 13.5f else 5.5f
            val alpha = (dtSec * catchupRate).coerceIn(0.08f, 0.72f)
            val nextFrac = voiceCursorFrac + (targetFrac - voiceCursorFrac) * alpha

            // Keep monotonic forward progress unless the user scrubbed backward
            voiceCursorFrac = if (linearFrac + 0.10f < voiceCursorFrac) {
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
            vocalOnsetFlux = flux,
            isVoiceActive = isVoiceActive,
            autoDriftMs = calibratedDriftMs.toLong(),
            voiceAdjustedProgress = voiceCursorFrac,
            activeWordIndex = activeSyl.wordIndex,
            activeSyllableIndex = activeSylIdx,
            activeSyllableFill = sylFill,
            syncConfidence = confidence,
            syllableSnapCount = syllableSnapCount
        )
    }
}
