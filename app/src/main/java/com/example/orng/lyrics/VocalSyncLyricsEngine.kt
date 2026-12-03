package com.example.orng.lyrics

import com.example.orng.audio.AudioTelemetry
import kotlin.math.abs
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

data class RadioPositionLockResult(
    val isLocked: Boolean = false,
    val estimatedSongMs: Long = 0L,
    val matchedLineIndex: Int = -1,
    val confidence: Float = 0f,
    val analyzedSeconds: Float = 0f,
    val statusLabel: String = "LISTENING TO VOCAL RHYTHM..."
)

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
        if (vowelCount >= 2) w += 0.28f
        if (syllable.any { it in setOf('á', 'é', 'í', 'ó', 'ú', 'ー') }) w += 0.20f
        if (syllable.length >= 4) w += 0.16f
        if (isLastInWord) {
            when {
                syllable.endsWith(",") || syllable.endsWith(";") -> w += 0.50f
                syllable.endsWith(".") || syllable.endsWith("!") || syllable.endsWith("?") -> w += 0.70f
                syllable.endsWith("—") || syllable.endsWith("-") -> w += 0.40f
            }
        }
        if (isLastInLine) w *= 1.28f
        return w.coerceIn(0.65f, 3.0f)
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
                    TimedLyricSyllable(st, sStart, sEnd.coerceAtLeast(sStart + 35L), sf, ef, sylWeights[sIdx], timedWords.size, sIdx, sIdx == sylTexts.lastIndex)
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
            return TimedLyricLinePlan(lineIndex, startMs, endMs, timedWords, allSyllables, true)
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
                val timedSyl = TimedLyricSyllable(st, sStartMs, sEndMs.coerceAtLeast(sStartMs + 35L), sStartFrac, sEndFrac, weight, wIdx, sIdx, sIdx == syls.lastIndex)
                wordSyllables.add(timedSyl)
                allSyllables.add(timedSyl)
            }

            val wEndFrac = (accWeight / totalWeight).coerceIn(wStartFrac, 1f)
            val wEndMs = startMs + (wEndFrac * vocalSpanMs).toLong()
            timedWords.add(
                TimedLyricWord(wIdx, wordStr, if (wIdx < rawWords.lastIndex) " " else "", wStartMs, wEndMs.coerceAtLeast(wStartMs + 50L), wStartFrac, wEndFrac, wordSyllables)
            )
        }
        return TimedLyricLinePlan(lineIndex, startMs, endMs, timedWords, allSyllables, false)
    }

    fun computeVocalFormantEnergy(telemetry: AudioTelemetry): Float {
        val bins = telemetry.fftBins
        val fftVocalBand = if (bins.size >= 20) {
            var weightedSum = 0f
            var weightTotal = 0f
            for (i in 4..18) {
                val w = if (i in 7..14) 1.5f else 0.85f
                weightedSum += bins[i] * w
                weightTotal += w
            }
            weightedSum / weightTotal
        } else {
            telemetry.midEnergy
        }
        val vocalRaw = (fftVocalBand * 0.60f) +
            (telemetry.midEnergy * 0.30f) +
            (telemetry.trebleEnergy * 0.16f) -
            (telemetry.subBassEnergy * 0.30f) -
            (telemetry.bassEnergy * 0.10f)
        return vocalRaw.coerceIn(0f, 1f)
    }
}

/**
 * Real-Time Radio Mid-Song Position Detector:
 * Never blindly starts radio lyrics at `00:00`!
 * 1. Builds a 4 Hz (250 ms/bucket) expected vocal-density & silence-gap profile for the entire LRC song.
 * 2. Captures the live radio vocal envelope from `AudioAnalysisBus.telemetry` into a rolling buffer.
 * 3. Runs normalized Pearson cross-correlation across the entire song timeline every second to locate
 *    the EXACT verse, chorus, or bridge currently airing on the radio and locks the radio clock to it!
 */
class RadioSongPositionDetector {
    private val bucketMs = 250L
    private val maxLiveBuckets = 48 // 12 seconds rolling vocal fingerprint
    private val liveVocalProfile = ArrayDeque<Float>(maxLiveBuckets + 2)
    private var songProfile: FloatArray = FloatArray(0)
    private var songProfileHash: Int = 0
    private var lastSampleWallMs: Long = 0L
    private var lastSearchWallMs: Long = 0L
    private var adaptiveFloor: Float = 0.08f
    private var currentLock: RadioPositionLockResult = RadioPositionLockResult()

    fun reset() {
        liveVocalProfile.clear()
        lastSampleWallMs = 0L
        lastSearchWallMs = 0L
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
            return
        }

        val endMs = (parsed.lines.last().timestampMs + 6_000L).coerceAtLeast(30_000L)
        val totalBuckets = ((endMs / bucketMs) + 1L).toInt().coerceIn(40, 2_400)
        val profile = FloatArray(totalBuckets) { 0f }

        parsed.lines.forEachIndexed { idx, line ->
            val text = line.text.trim()
            if (text.isEmpty() || text == "♪" || text.startsWith("[")) return@forEachIndexed
            val startMs = line.timestampMs.coerceAtLeast(0L)
            val nextStartMs = parsed.lines.getOrNull(idx + 1)?.timestampMs ?: (startMs + 4_000L)
            val rawSpan = (nextStartMs - startMs).coerceAtLeast(600L)
            val sylCount = VocalSyncLyricsEngine.countLineSyllables(text).coerceAtLeast(1)
            // Realistic vocal singing span (instrumental pauses remain 0f in the profile!)
            val expectedVocalMs = min(rawSpan, max(900L, sylCount * 320L))
            val density = (sylCount.toFloat() / (expectedVocalMs / 1000f)).coerceIn(0.6f, 5.5f) / 5.5f

            val bStart = (startMs / bucketMs).toInt().coerceIn(0, totalBuckets - 1)
            val bEnd = ((startMs + expectedVocalMs) / bucketMs).toInt().coerceIn(bStart, totalBuckets - 1)
            for (b in bStart..bEnd) {
                // Slight attack/decay envelope per line for sharper cross-correlation peaks
                val posInLine = if (bEnd > bStart) (b - bStart).toFloat() / (bEnd - bStart) else 0.5f
                val env = if (posInLine < 0.15f) 0.75f else if (posInLine > 0.85f) 0.70f else 1.0f
                profile[b] = max(profile[b], (0.35f + density * 0.65f) * env)
            }
        }
        songProfile = profile
    }

    /**
     * Feeds live `AudioAnalysisBus.telemetry` into the detector and returns the latest
     * mid-song position lock estimate.
     */
    fun feedAndDetect(
        parsed: ParsedLyrics,
        telemetry: AudioTelemetry,
        isPlaying: Boolean
    ): RadioPositionLockResult {
        if (!isPlaying || !parsed.isSynced || parsed.lines.isEmpty()) {
            return currentLock
        }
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
            if (liveVocalProfile.size >= maxLiveBuckets) liveVocalProfile.removeFirst()
            liveVocalProfile.addLast(normalizedVocal)
        }

        val analyzedSec = (liveVocalProfile.size * bucketMs) / 1000f
        if (liveVocalProfile.size < 16) { // Need at least 4 seconds of audio to match mid-song
            currentLock = currentLock.copy(
                analyzedSeconds = analyzedSec,
                statusLabel = "DETECTING SONG POSITION (${analyzedSec.toInt()}s / 4s)..."
            )
            return currentLock
        }

        if (now - lastSearchWallMs < 1_000L) {
            return currentLock
        }
        lastSearchWallMs = now

        val window = liveVocalProfile.toFloatArray()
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
        var bestCorr = -1f
        for (offset in 0..maxOffset) {
            var sMean = 0f
            for (i in 0 until wLen) sMean += songProfile[offset + i]
            sMean /= wLen

            var num = 0f
            var sVar = 0f
            for (i in 0 until wLen) {
                val dw = window[i] - wMean
                val ds = songProfile[offset + i] - sMean
                num += dw * ds
                sVar += ds * ds
            }
            val denom = sqrt(wVar * sVar)
            if (denom > 0.0001f) {
                val corr = num / denom
                if (corr > bestCorr) {
                    bestCorr = corr
                    bestOffset = offset
                }
            }
        }

        val estimatedNowMs = (bestOffset + wLen) * bucketMs
        val matchedLineIdx = LrcParser.activeLineIndex(parsed, estimatedNowMs, 0L)
        val confidence = ((bestCorr + 0.15f) / 0.85f).coerceIn(0f, 1f)
        val locked = bestCorr >= 0.34f && matchedLineIdx >= 0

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
 * High-Speed Voice-Dominant Syllable Tracker:
 * - Auto-corrects unreliable LRC drift up to ±3,500ms starting from the VERY FIRST vocal onset.
 * - Snaps immediately to real syllable attacks (90ms refractory window) with wide ±28% vocal authority.
 */
class LiveVocalSyncTracker {
    private var lastLineIndex: Int = -1
    private var lastUpdateWallMs: Long = 0L
    private var lastSyllableSnapWallMs: Long = 0L
    private var prevVocalEnergy: Float = 0f
    private var smoothedVocalEnergy: Float = 0f
    private var adaptiveNoiseFloor: Float = 0.07f
    private var voiceCursorFrac: Float = 0f
    private var lineVocalEntered: Boolean = false
    private var silenceHoldMs: Long = 0L
    private var calibratedDriftMs: Float = 0f
    private var syllableSnapCount: Int = 0
    private val recentEntryDrifts = ArrayDeque<Float>(7)

    fun reset() {
        lastLineIndex = -1
        lastUpdateWallMs = 0L
        lastSyllableSnapWallMs = 0L
        prevVocalEnergy = 0f
        smoothedVocalEnergy = 0f
        adaptiveNoiseFloor = 0.07f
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
        smoothedVocalEnergy = smoothedVocalEnergy * 0.62f + rawVocal * 0.38f

        if (isPlaying) {
            val floorRate = if (smoothedVocalEnergy < adaptiveNoiseFloor) 0.12f else 0.015f
            adaptiveNoiseFloor = (adaptiveNoiseFloor + (smoothedVocalEnergy - adaptiveNoiseFloor) * floorRate)
                .coerceIn(0.035f, 0.32f)
        }

        val vocalThreshold = (adaptiveNoiseFloor + 0.065f).coerceIn(0.095f, 0.42f)
        val onsetThreshold = (adaptiveNoiseFloor * 0.40f + 0.045f).coerceIn(0.05f, 0.20f)
        val isVoiceActive = isPlaying && (smoothedVocalEnergy > vocalThreshold || flux > onsetThreshold)

        if (isVoiceActive) silenceHoldMs = 0L
        else if (isPlaying) silenceHoldMs = (silenceHoldMs + dtMs).coerceAtMost(5_000L)

        val confidence = (recentEntryDrifts.size / 3f).coerceIn(0f, 1f)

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

        if (plan.lineIndex != lastLineIndex) {
            lastLineIndex = plan.lineIndex
            voiceCursorFrac = if (voiceSyncEnabled && !isVoiceActive && linearFrac < 0.30f) 0f else linearFrac
            lineVocalEntered = isVoiceActive || linearFrac > 0.32f
            syllableSnapCount = 0
        }

        if (!voiceSyncEnabled || !isPlaying) {
            voiceCursorFrac = linearFrac
        } else {
            if (!lineVocalEntered && isVoiceActive) {
                lineVocalEntered = true
                val entryDeltaMs = (plan.startMs - positionMs).toFloat()
                if (abs(entryDeltaMs) <= 3_500f) {
                    if (recentEntryDrifts.size >= 5) recentEntryDrifts.removeFirst()
                    recentEntryDrifts.addLast(entryDeltaMs)
                    val sorted = recentEntryDrifts.sorted()
                    val medianDrift = sorted[sorted.size / 2]
                    val blend = if (recentEntryDrifts.size == 1) 0.70f else 0.45f
                    calibratedDriftMs = (calibratedDriftMs * (1f - blend) + medianDrift * blend)
                        .coerceIn(-3_500f, 3_500f)
                }
            }

            val currentSylIdx = plan.syllables.indexOfLast { voiceCursorFrac >= it.startFrac }
                .coerceIn(0, plan.syllables.lastIndex)
            val isSyllableAttack = flux > onsetThreshold && (nowWall - lastSyllableSnapWallMs) >= 90L

            if (isSyllableAttack && currentSylIdx < plan.syllables.lastIndex) {
                val nextSyl = plan.syllables[currentSylIdx + 1]
                val distToNext = nextSyl.startFrac - voiceCursorFrac
                if (distToNext in 0.004f..0.28f && nextSyl.startFrac <= linearFrac + 0.28f) {
                    voiceCursorFrac = nextSyl.startFrac + 0.005f
                    lastSyllableSnapWallMs = nowWall
                    syllableSnapCount++
                }
            }

            val maxLead = if (plan.usesEnhancedTimestamps) 0.14f else 0.28f
            val maxLag = if (plan.usesEnhancedTimestamps) 0.14f else 0.26f

            val targetFrac = when {
                !lineVocalEntered && linearFrac < 0.28f -> linearFrac * 0.15f
                !isVoiceActive && silenceHoldMs in 110L..850L && linearFrac < 0.88f ->
                    (linearFrac - 0.10f).coerceAtLeast(voiceCursorFrac)
                isVoiceActive -> (linearFrac + (smoothedVocalEnergy * 0.07f + flux * 0.11f).coerceAtMost(maxLead))
                else -> linearFrac
            }.coerceIn((linearFrac - maxLag).coerceAtLeast(0f), min(1f, linearFrac + maxLead))

            val catchupRate = if (isVoiceActive) 16.0f else 4.5f
            val alpha = (dtSec * catchupRate).coerceIn(0.10f, 0.78f)
            val nextFrac = voiceCursorFrac + (targetFrac - voiceCursorFrac) * alpha

            voiceCursorFrac = if (linearFrac + 0.12f < voiceCursorFrac) {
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
