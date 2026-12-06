package com.example.orng.lyrics

import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class LyricWord(
    val timestampMs: Long,
    val text: String,
    val endTimestampMs: Long = -1L
)

data class LyricLine(
    val timestampMs: Long,
    val text: String,
    val words: List<LyricWord> = emptyList(),
    val translation: String = "",
    val endTimestampMs: Long = -1L,
    val isInstrumental: Boolean = false,
    val sectionLabel: String = ""
) {
    val hasWordTimings: Boolean get() = words.isNotEmpty()
    val hasTranslation: Boolean get() = translation.isNotBlank()
}

data class LrcMetadata(
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val author: String = "",
    val creator: String = "",
    val lengthMs: Long = 0L,
    val offsetMs: Long = 0L,
    val sourceFormat: String = "LRC"
)

data class LrcInstrumentalGap(
    val startMs: Long,
    val endMs: Long,
    val afterLineIndex: Int
) {
    val durationMs: Long get() = (endMs - startMs).coerceAtLeast(0L)
}

data class ParsedLyrics(
    val lines: List<LyricLine>,
    val isSynced: Boolean,
    val isEnhanced: Boolean,
    val embeddedOffsetMs: Long = 0L,
    val metadata: LrcMetadata = LrcMetadata(),
    val instrumentalGaps: List<LrcInstrumentalGap> = emptyList()
) {
    val isEmpty: Boolean get() = lines.isEmpty()
    val lineCount: Int get() = lines.size
    val firstLyricTimestampMs: Long
        get() = lines.firstOrNull { !it.isInstrumental && it.text.isNotBlank() }?.timestampMs ?: 0L
    val lastLyricTimestampMs: Long
        get() = lines.lastOrNull { !it.isInstrumental && it.text.isNotBlank() }?.timestampMs ?: 0L
}

object LrcParser {

    /**
     * Explicit sentinel emitted by [LyricsTranslator] for pure English / vocal-hook lines inside
     * multilingual songs so synced & unsynced alignment never steals a neighbor's translation or shifts indices.
     */
    const val KEEP_ENGLISH_SENTINEL = "__KEEP_ENGLISH__"

    // Supports [mm:ss], [mm:ss.xx], [mm:ss.xxx], [mm:ss:xx], and [hh:mm:ss.xx]
    private val lineTimeRegex = Regex("\\[(?:(\\d{1,2}):)?(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?]")
    private val wordTimeRegex = Regex("<(?:(\\d{1,2}):)?(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?>([^<]*)")

    // Metadata tags
    private val offsetRegex = Regex("\\[offset\\s*:\\s*([+-]?\\d+)\\s*]", RegexOption.IGNORE_CASE)
    private val titleTagRegex = Regex("\\[ti\\s*:\\s*([^\\]]+)]", RegexOption.IGNORE_CASE)
    private val artistTagRegex = Regex("\\[ar\\s*:\\s*([^\\]]+)]", RegexOption.IGNORE_CASE)
    private val albumTagRegex = Regex("\\[al\\s*:\\s*([^\\]]+)]", RegexOption.IGNORE_CASE)
    private val authorTagRegex = Regex("\\[au\\s*:\\s*([^\\]]+)]", RegexOption.IGNORE_CASE)
    private val creatorTagRegex = Regex("\\[by\\s*:\\s*([^\\]]+)]", RegexOption.IGNORE_CASE)
    private val lengthTagRegex = Regex("\\[length\\s*:\\s*(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?\\s*]", RegexOption.IGNORE_CASE)

    // SRT / WebVTT cue timing: 00:01:23,456 --> 00:01:26,789 or 01:23.456 --> 01:26.789
    private val srtTimeLineRegex = Regex(
        """(?:(\d{1,2}):)?(\d{1,2}):(\d{2})[.,](\d{1,3})\s*-->\s*(?:(\d{1,2}):)?(\d{1,2}):(\d{2})[.,](\d{1,3})"""
    )

    // Section labels like [Chorus], [Verse 1], (Bridge)
    private val sectionHeaderRegex = Regex(
        """^[\[(]\s*(?:intro|verse|pre-?chorus|chorus|post-?chorus|bridge|outro|hook|rap|interlude|instrumental|solo)(?:\s*\d+)?\s*[\])]$""",
        RegexOption.IGNORE_CASE
    )

    // Common LRC credit/watermark noise at the very start of files
    private val lrcJunkCreditRegex = Regex(
        """(?i)^(?:synced\s+by|lyrics\s+by|lrc\s+by|made\s+by|encoded\s+by|www\.|https?://|作[词詞曲]\s*[:：]|编[曲輯]\s*[:：])"""
    )

    private val htmlTagRegex = Regex("<[^>]+>")

    /**
     * Parses Standard LRC, Enhanced LRC, SRT, WebVTT, or plain unsynced lyrics with optional
     * synchronized translation alignment, duplicate-timestamp merging, and instrumental gap mapping.
     */
    fun parse(raw: String, translationRaw: String = ""): ParsedLyrics {
        val cleanedRaw = normalizeRawInput(raw)
        if (cleanedRaw.isBlank()) {
            return ParsedLyrics(emptyList(), isSynced = false, isEnhanced = false)
        }

        // Auto-detect SRT / WebVTT subtitle format
        if (srtTimeLineRegex.containsMatchIn(cleanedRaw)) {
            return parseSrtOrVtt(cleanedRaw, normalizeRawInput(translationRaw))
        }

        val metadata = extractMetadata(cleanedRaw, sourceFormat = "LRC")
        val embeddedOffsetMs = metadata.offsetMs

        val cleanTransRaw = normalizeRawInput(translationRaw)
        val translationByTs = if (cleanTransRaw.isNotBlank()) {
            parseSyncedTranslationMap(cleanTransRaw)
        } else {
            emptyMap()
        }
        val plainTranslationLines = if (cleanTransRaw.isNotBlank() && translationByTs.isEmpty()) {
            cleanTransRaw.lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("[") }
                .map { if (it == KEEP_ENGLISH_SENTINEL) "" else it }
        } else {
            emptyList()
        }

        val rawParsed = mutableListOf<LyricLine>()
        val blankEndMarkers = mutableListOf<Long>()
        var hasEnhanced = false
        var currentSection = ""

        cleanedRaw.lines().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return@forEach

            val timeMatches = lineTimeRegex.findAll(trimmed).toList()
            if (timeMatches.isNotEmpty()) {
                val content = trimmed.replace(lineTimeRegex, "").trim()
                if (content.isEmpty()) {
                    timeMatches.forEach { tm -> blankEndMarkers.add(matchToMs(tm)) }
                    return@forEach
                }

                // Skip credit watermark lines at the very beginning (first 3 seconds)
                val firstTs = matchToMs(timeMatches.first())
                if (firstTs <= 3_500L && lrcJunkCreditRegex.containsMatchIn(content)) {
                    return@forEach
                }

                if (sectionHeaderRegex.matches(content)) {
                    currentSection = content.trim('[', ']', '(', ')').trim()
                    return@forEach
                }

                val wordMatches = wordTimeRegex.findAll(content).toList()
                val baseWords = if (wordMatches.isNotEmpty()) {
                    hasEnhanced = true
                    val built = buildTimedWords(wordMatches)
                    // Standard ELRC often omits the redundant opening <ts> tag before the first word:
                    // e.g. "[00:12.34]Hello <00:12.80>world" -> preserve "Hello " at firstTs
                    val prefixEnd = wordMatches.first().range.first
                    if (prefixEnd > 0) {
                        val prefixText = content.substring(0, prefixEnd)
                        if (prefixText.isNotBlank()) {
                            val firstWordTs = built.firstOrNull()?.timestampMs ?: (firstTs + 350L)
                            listOf(
                                LyricWord(
                                    timestampMs = firstTs,
                                    endTimestampMs = firstWordTs.coerceAtLeast(firstTs + 60L),
                                    text = prefixText
                                )
                            ) + built
                        } else built
                    } else built
                } else {
                    emptyList()
                }

                val cleanText = if (baseWords.isNotEmpty()) {
                    joinTimedWordsCleanly(baseWords).replace(Regex("\\s+"), " ").trim()
                } else {
                    content
                }
                if (cleanText.isEmpty()) return@forEach

                val isInstr = cleanText == "♪" || cleanText == "♫" || cleanText == "..." || cleanText == "•••"

                timeMatches.forEach { tm ->
                    val ts = matchToMs(tm)
                    val deltaMs = ts - firstTs
                    val shiftedWords = if (baseWords.isNotEmpty() && deltaMs != 0L) {
                        baseWords.map { w ->
                            w.copy(
                                timestampMs = (w.timestampMs + deltaMs).coerceAtLeast(0L),
                                endTimestampMs = (w.endTimestampMs + deltaMs).coerceAtLeast(0L)
                            )
                        }
                    } else baseWords
                    val matchedTrans = findClosestTranslation(translationByTs, ts)
                    rawParsed.add(
                        LyricLine(
                            timestampMs = ts,
                            text = cleanText,
                            words = shiftedWords,
                            translation = matchedTrans,
                            isInstrumental = isInstr,
                            sectionLabel = currentSection
                        )
                    )
                }
                currentSection = ""
            } else if (sectionHeaderRegex.matches(trimmed)) {
                currentSection = trimmed.trim('[', ']', '(', ')').trim()
            }
        }

        if (rawParsed.isNotEmpty()) {
            val sorted = rawParsed.sortedBy { it.timestampMs }
            val merged = mergeSameTimestampLines(sorted)
            val finalized = populateEndTimestamps(merged, metadata.lengthMs, blankEndMarkers.sorted())
            val gaps = detectInstrumentalGaps(finalized)
            return ParsedLyrics(
                lines = finalized,
                isSynced = true,
                isEnhanced = hasEnhanced,
                embeddedOffsetMs = embeddedOffsetMs,
                metadata = metadata.copy(sourceFormat = if (hasEnhanced) "ELRC" else "LRC"),
                instrumentalGaps = gaps
            )
        }

        // Fallback: plain unsynced text
        val plainLines = cleanedRaw.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("[") && !lrcJunkCreditRegex.containsMatchIn(it) }
            .mapIndexed { idx, s ->
                val trans = plainTranslationLines.getOrNull(idx).orEmpty()
                LyricLine(
                    timestampMs = idx * 4_000L,
                    text = s,
                    translation = trans,
                    endTimestampMs = (idx + 1) * 4_000L
                )
            }
        return ParsedLyrics(
            lines = plainLines,
            isSynced = false,
            isEnhanced = false,
            embeddedOffsetMs = embeddedOffsetMs,
            metadata = metadata.copy(sourceFormat = "PLAIN")
        )
    }

    /**
     * Parses SRT and WebVTT subtitle files into synced [ParsedLyrics].
     */
    private fun parseSrtOrVtt(raw: String, translationRaw: String): ParsedLyrics {
        val translationByTs = if (translationRaw.isNotBlank()) {
            parseSyncedTranslationMap(translationRaw)
        } else {
            emptyMap()
        }

        val lines = raw.lines()
        val parsed = mutableListOf<LyricLine>()
        var i = 0
        while (i < lines.size) {
            val line = lines[i].trim()
            val match = srtTimeLineRegex.find(line)
            if (match != null) {
                val startMs = toMs(
                    hourStr = match.groupValues[1],
                    minStr = match.groupValues[2],
                    secStr = match.groupValues[3],
                    fracStr = match.groupValues[4]
                )
                val endMs = toMs(
                    hourStr = match.groupValues[5],
                    minStr = match.groupValues[6],
                    secStr = match.groupValues[7],
                    fracStr = match.groupValues[8]
                )
                i++
                val textParts = mutableListOf<String>()
                while (i < lines.size && lines[i].trim().isNotEmpty()) {
                    val cleaned = lines[i].trim().replace(htmlTagRegex, "").trim()
                    if (cleaned.isNotEmpty()) textParts.add(cleaned)
                    i++
                }
                if (textParts.isNotEmpty()) {
                    val mainText = textParts.first()
                    val inlineTrans = if (textParts.size >= 2) textParts.drop(1).joinToString(" ") else ""
                    val extTrans = findClosestTranslation(translationByTs, startMs)
                    parsed.add(
                        LyricLine(
                            timestampMs = startMs,
                            text = mainText,
                            translation = extTrans.ifBlank { inlineTrans },
                            endTimestampMs = endMs.coerceAtLeast(startMs + 400L)
                        )
                    )
                }
            }
            i++
        }

        val sorted = parsed.sortedBy { it.timestampMs }
        val finalized = populateEndTimestamps(sorted, 0L)
        val gaps = detectInstrumentalGaps(finalized)
        val fmt = if (raw.startsWith("WEBVTT", ignoreCase = true)) "VTT" else "SRT"
        return ParsedLyrics(
            lines = finalized,
            isSynced = finalized.isNotEmpty(),
            isEnhanced = false,
            embeddedOffsetMs = 0L,
            metadata = LrcMetadata(sourceFormat = fmt),
            instrumentalGaps = gaps
        )
    }

    /**
     * Merges consecutive lines that share the exact same timestamp (or within 40 ms):
     * If the first line has no translation and the second line is different text, merges
     *   the second line as the translation (standard bilingual LRC convention).
     * If both lines are identical duplicates, collapses them into one.
     */
    private fun mergeSameTimestampLines(sorted: List<LyricLine>): List<LyricLine> {
        if (sorted.size <= 1) return sorted
        val result = ArrayList<LyricLine>(sorted.size)
        for (line in sorted) {
            val prev = result.lastOrNull()
            if (prev != null && abs(prev.timestampMs - line.timestampMs) <= 40L) {
                when {
                    prev.text.equals(line.text, ignoreCase = true) -> {
                        if (prev.translation.isBlank() && line.translation.isNotBlank()) {
                            result[result.lastIndex] = prev.copy(translation = line.translation)
                        }
                    }
                    prev.translation.isBlank() && line.translation.isBlank() -> {
                        result[result.lastIndex] = prev.copy(translation = line.text)
                    }
                    else -> result.add(line)
                }
            } else {
                result.add(line)
            }
        }
        return result
    }

    /**
     * Computes accurate `endTimestampMs` for every line and word so progress bars,
     * karaoke sweeps, and instrumental gap detectors have exact spans.
     */
    private fun populateEndTimestamps(
        lines: List<LyricLine>,
        trackLengthMs: Long,
        blankEndMarkers: List<Long> = emptyList()
    ): List<LyricLine> {
        if (lines.isEmpty()) return lines
        return lines.mapIndexed { idx, line ->
            val nextStart = lines.getOrNull(idx + 1)?.timestampMs
            val blankStop = if (blankEndMarkers.isNotEmpty()) {
                blankEndMarkers.firstOrNull { marker ->
                    marker > line.timestampMs + 150L && (nextStart == null || marker <= nextStart)
                }
            } else null
            val computedEnd = when {
                line.endTimestampMs > line.timestampMs -> line.endTimestampMs
                blankStop != null -> blankStop
                nextStart != null && nextStart > line.timestampMs -> nextStart
                trackLengthMs > line.timestampMs -> min(trackLengthMs, line.timestampMs + 6_000L)
                else -> line.timestampMs + 4_500L
            }
            val updatedWords = if (line.words.isNotEmpty()) {
                line.words.mapIndexed { wIdx, w ->
                    val nextW = line.words.getOrNull(wIdx + 1)?.timestampMs ?: computedEnd
                    w.copy(endTimestampMs = max(w.timestampMs + 40L, nextW))
                }
            } else {
                emptyList()
            }
            line.copy(endTimestampMs = computedEnd, words = updatedWords)
        }
    }

    /**
     * Detects instrumental breaks >= 8 seconds (including intros before Line 0).
     */
    private fun detectInstrumentalGaps(lines: List<LyricLine>, minGapMs: Long = 8_000L): List<LrcInstrumentalGap> {
        if (lines.isEmpty()) return emptyList()
        val gaps = mutableListOf<LrcInstrumentalGap>()
        val firstTs = lines.first().timestampMs
        if (firstTs >= minGapMs) {
            gaps.add(LrcInstrumentalGap(startMs = 0L, endMs = firstTs, afterLineIndex = -1))
        }
        for (i in 0 until lines.lastIndex) {
            val cur = lines[i]
            val next = lines[i + 1]
            val estimatedVocalEnd = cur.timestampMs + max(1_800L, cur.text.length * 95L)
            if (next.timestampMs - estimatedVocalEnd >= minGapMs) {
                gaps.add(LrcInstrumentalGap(startMs = estimatedVocalEnd, endMs = next.timestampMs, afterLineIndex = i))
            }
        }
        return gaps
    }

    private fun buildTimedWords(wordMatches: List<MatchResult>): List<LyricWord> {
        val raw = wordMatches.map { wm ->
            val wt = toMs(wm.groupValues[1], wm.groupValues[2], wm.groupValues[3], wm.groupValues[4])
            LyricWord(timestampMs = wt, text = wm.groupValues[5])
        }
        return raw.mapIndexed { idx, w ->
            val nextTs = raw.getOrNull(idx + 1)?.timestampMs ?: -1L
            if (nextTs > w.timestampMs) w.copy(endTimestampMs = nextTs) else w
        }
    }

    /**
     * Joins Enhanced LRC `<ts>word<ts>word` segments cleanly: preserves intentional spaces
     * and inserts a space between adjacent non-CJK word tokens when the LRC omitted spaces
     * between timestamps (prevents fused lines like "ineedyouinmyheart").
     */
    private fun joinTimedWordsCleanly(words: List<LyricWord>): String {
        if (words.isEmpty()) return ""
        val sb = StringBuilder(words.size * 6)
        for (i in words.indices) {
            val cur = words[i].text
            if (cur.isEmpty()) continue
            if (sb.isNotEmpty()) {
                val prevCh = sb[sb.length - 1]
                val nextCh = cur[0]
                val prevNeedsSpace = !prevCh.isWhitespace() && prevCh != '-' && prevCh != '\'' && prevCh != '’' && prevCh != '(' && prevCh != '[' && prevCh != '"' && !isCjkOrKanaChar(prevCh)
                val nextNeedsSpace = !nextCh.isWhitespace() && !isCjkOrKanaChar(nextCh) && (nextCh.isLetterOrDigit() || nextCh == '(' || nextCh == '"' || nextCh == '\'')
                if (prevNeedsSpace && nextNeedsSpace) {
                    // Only glue together if there are NO spaces anywhere in the raw enhanced line tokens
                    // or if both tokens look like complete words (not single-char split syllables inside one word)
                    val curTrim = cur.trim()
                    val prevWord = words[i - 1].text.trim()
                    val isLikelyWordBoundary = prevWord.length >= 2 || curTrim.length >= 2 || prevWord.equals("I", ignoreCase = true) || prevWord.equals("a", ignoreCase = true)
                    if (isLikelyWordBoundary) {
                        sb.append(' ')
                    }
                }
            }
            sb.append(cur)
        }
        return sb.toString()
    }

    private fun isCjkOrKanaChar(ch: Char): Boolean {
        val code = ch.code
        return code in 0x3040..0x30FF || code in 0x4E00..0x9FFF || code in 0x3400..0x4DBF || code in 0xFF00..0xFFEF
    }

    private fun extractMetadata(raw: String, sourceFormat: String): LrcMetadata {
        val offsetMs = offsetRegex.find(raw)?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L
        val title = titleTagRegex.find(raw)?.groupValues?.getOrNull(1)?.trim().orEmpty()
        val artist = artistTagRegex.find(raw)?.groupValues?.getOrNull(1)?.trim().orEmpty()
        val album = albumTagRegex.find(raw)?.groupValues?.getOrNull(1)?.trim().orEmpty()
        val author = authorTagRegex.find(raw)?.groupValues?.getOrNull(1)?.trim().orEmpty()
        val creator = creatorTagRegex.find(raw)?.groupValues?.getOrNull(1)?.trim().orEmpty()
        val lengthMs = lengthTagRegex.find(raw)?.let { m ->
            toMs("", m.groupValues[1], m.groupValues[2], m.groupValues[3])
        } ?: 0L
        return LrcMetadata(
            title = title,
            artist = artist,
            album = album,
            author = author,
            creator = creator,
            lengthMs = lengthMs,
            offsetMs = offsetMs,
            sourceFormat = sourceFormat
        )
    }

    private fun parseSyncedTranslationMap(raw: String): Map<Long, String> {
        val map = LinkedHashMap<Long, String>()
        raw.lines().forEach { line ->
            val matches = lineTimeRegex.findAll(line).toList()
            if (matches.isEmpty()) return@forEach
            val text = line.replace(lineTimeRegex, "").trim()
            if (text.isEmpty()) return@forEach
            matches.forEach { m ->
                val ts = matchToMs(m)
                map[ts] = text
            }
        }
        return map
    }

    private fun findClosestTranslation(map: Map<Long, String>, targetTs: Long, toleranceMs: Long = 90L): String {
        if (map.isEmpty()) return ""
        map[targetTs]?.let { exact ->
            return if (exact == KEEP_ENGLISH_SENTINEL) "" else exact
        }
        var bestVal = ""
        var bestDiff = Long.MAX_VALUE
        for ((ts, text) in map) {
            val diff = abs(ts - targetTs)
            if (diff < bestDiff) {
                bestDiff = diff
                bestVal = text
            }
        }
        if (bestDiff > toleranceMs || bestVal == KEEP_ENGLISH_SENTINEL) return ""
        return bestVal
    }

    private fun normalizeRawInput(raw: String): String =
        raw.removePrefix("\uFEFF")
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .trim()

    /**
     * O(log N) binary-search active line lookup.
     * Supports both manual `userOffsetMs` and automatic `autoOffsetMs` (e.g., from
     * `LiveVocalSyncSnapshot.recommendedGlobalOffsetMs`) so delayed LRCs snap to 0 ms.
     */
    fun activeLineIndex(
        parsed: ParsedLyrics,
        positionMs: Long,
        userOffsetMs: Long,
        autoOffsetMs: Long = 0L
    ): Int {
        if (!parsed.isSynced || parsed.lines.isEmpty()) return -1
        val adj = positionMs + parsed.embeddedOffsetMs + userOffsetMs + autoOffsetMs
        val lines = parsed.lines
        if (adj < lines[0].timestampMs) return -1

        var lo = 0
        var hi = lines.lastIndex
        var ans = -1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (lines[mid].timestampMs <= adj) {
                ans = mid
                lo = mid + 1
            } else {
                hi = mid - 1
            }
        }
        return ans
    }

    /**
     * Returns the normalized progress [0f..1f] within the currently active lyric line.
     */
    fun lineProgress(
        parsed: ParsedLyrics,
        lineIndex: Int,
        positionMs: Long,
        userOffsetMs: Long = 0L,
        autoOffsetMs: Long = 0L
    ): Float {
        if (!parsed.isSynced || lineIndex !in parsed.lines.indices) return 0f
        val line = parsed.lines[lineIndex]
        val adj = positionMs + parsed.embeddedOffsetMs + userOffsetMs + autoOffsetMs
        val endMs = if (line.endTimestampMs > line.timestampMs) {
            line.endTimestampMs
        } else {
            parsed.lines.getOrNull(lineIndex + 1)?.timestampMs ?: (line.timestampMs + 4_000L)
        }
        val span = (endMs - line.timestampMs).coerceAtLeast(250L)
        return ((adj - line.timestampMs).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }

    /**
     * Returns the active word index within an Enhanced LRC line using binary search.
     */
    fun activeWordIndex(
        line: LyricLine,
        positionMs: Long,
        embeddedOffsetMs: Long = 0L,
        userOffsetMs: Long = 0L,
        autoOffsetMs: Long = 0L
    ): Int {
        val words = line.words
        if (words.isEmpty()) return -1
        val adj = positionMs + embeddedOffsetMs + userOffsetMs + autoOffsetMs
        if (adj < words[0].timestampMs) return -1
        var lo = 0
        var hi = words.lastIndex
        var ans = -1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (words[mid].timestampMs <= adj) {
                ans = mid
                lo = mid + 1
            } else {
                hi = mid - 1
            }
        }
        return ans
    }

    /**
     * Returns a new [ParsedLyrics] with every line & word timestamp permanently shifted by [shiftMs].
     */
    fun shiftTimestamps(parsed: ParsedLyrics, shiftMs: Long): ParsedLyrics {
        if (shiftMs == 0L || parsed.lines.isEmpty()) return parsed
        val shifted = parsed.lines.map { line ->
            val newStart = (line.timestampMs + shiftMs).coerceAtLeast(0L)
            val newEnd = if (line.endTimestampMs > 0L) (line.endTimestampMs + shiftMs).coerceAtLeast(newStart + 200L) else -1L
            val newWords = line.words.map { w ->
                val ws = (w.timestampMs + shiftMs).coerceAtLeast(0L)
                val we = if (w.endTimestampMs > 0L) (w.endTimestampMs + shiftMs).coerceAtLeast(ws + 40L) else -1L
                w.copy(timestampMs = ws, endTimestampMs = we)
            }
            line.copy(timestampMs = newStart, endTimestampMs = newEnd, words = newWords)
        }
        return parsed.copy(lines = shifted, instrumentalGaps = detectInstrumentalGaps(shifted))
    }

    fun formatTimestamp(ms: Long): String {
        val clamped = ms.coerceAtLeast(0L)
        val totalSec = clamped / 1000L
        val min = totalSec / 60L
        val sec = totalSec % 60L
        val cs = (clamped % 1000L) / 10L
        return String.format(Locale.US, "%02d:%02d.%02d", min, sec, cs)
    }

    fun formatSrtTimestamp(ms: Long): String {
        val clamped = ms.coerceAtLeast(0L)
        val hours = clamped / 3_600_000L
        val mins = (clamped % 3_600_000L) / 60_000L
        val secs = (clamped % 60_000L) / 1000L
        val millis = clamped % 1000L
        return String.format(Locale.US, "%02d:%02d:%02d,%03d", hours, mins, secs, millis)
    }

    fun exportLrc(
        lines: List<LyricLine>,
        enhanced: Boolean = false,
        includeTranslations: Boolean = false,
        metadata: LrcMetadata? = null
    ): String = buildString {
        if (metadata != null) {
            if (metadata.title.isNotBlank()) append("[ti:${metadata.title}]\n")
            if (metadata.artist.isNotBlank()) append("[ar:${metadata.artist}]\n")
            if (metadata.album.isNotBlank()) append("[al:${metadata.album}]\n")
            if (metadata.offsetMs != 0L) append("[offset:${metadata.offsetMs}]\n")
        }
        lines.sortedBy { it.timestampMs }.forEach { line ->
            val ts = formatTimestamp(line.timestampMs)
            append("[$ts]")
            if (enhanced && line.words.isNotEmpty()) {
                line.words.forEach { w ->
                    append("<${formatTimestamp(w.timestampMs)}>${w.text}")
                }
            } else {
                append(line.text)
            }
            append('\n')
            if (includeTranslations && line.translation.isNotBlank()) {
                append("[$ts]${line.translation}\n")
            }
        }
    }

    fun exportSrt(lines: List<LyricLine>, includeTranslations: Boolean = true): String = buildString {
        val sorted = lines.sortedBy { it.timestampMs }
        sorted.forEachIndexed { idx, line ->
            val endMs = if (line.endTimestampMs > line.timestampMs) {
                line.endTimestampMs
            } else {
                sorted.getOrNull(idx + 1)?.timestampMs ?: (line.timestampMs + 4_000L)
            }
            append("${idx + 1}\n")
            append("${formatSrtTimestamp(line.timestampMs)} --> ${formatSrtTimestamp(endMs)}\n")
            append("${line.text}\n")
            if (includeTranslations && line.translation.isNotBlank()) {
                append("${line.translation}\n")
            }
            append('\n')
        }
    }.trim()

    private fun matchToMs(m: MatchResult): Long =
        toMs(m.groupValues[1], m.groupValues[2], m.groupValues[3], m.groupValues[4])

    private fun toMs(hourStr: String, minStr: String, secStr: String, fracStr: String): Long {
        val hour = hourStr.toLongOrNull() ?: 0L
        val min = minStr.toLongOrNull() ?: 0L
        val sec = secStr.toLongOrNull() ?: 0L
        val frac = when (fracStr.length) {
            0 -> 0L
            1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
            2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
            else -> fracStr.take(3).toLongOrNull() ?: 0L
        }
        return hour * 3_600_000L + min * 60_000L + sec * 1000L + frac
    }
}
