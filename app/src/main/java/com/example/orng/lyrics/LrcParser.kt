package com.example.orng.lyrics

data class LyricWord(
    val timestampMs: Long,
    val text: String
)

data class LyricLine(
    val timestampMs: Long,
    val text: String,
    val words: List<LyricWord> = emptyList(),
    val translation: String = ""
)

data class ParsedLyrics(
    val lines: List<LyricLine>,
    val isSynced: Boolean,
    val isEnhanced: Boolean,
    val embeddedOffsetMs: Long = 0L
)

object LrcParser {
    private val lineTimeRegex = Regex("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?]")
    private val wordTimeRegex = Regex("<(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?>([^<]*)")
    private val offsetRegex = Regex("\\[offset:([+-]?\\d+)]", RegexOption.IGNORE_CASE)

    fun parse(raw: String, translationRaw: String = ""): ParsedLyrics {
        if (raw.isBlank()) {
            return ParsedLyrics(emptyList(), isSynced = false, isEnhanced = false)
        }
        var embeddedOffsetMs = 0L
        offsetRegex.find(raw)?.let { m ->
            embeddedOffsetMs = m.groupValues[1].toLongOrNull() ?: 0L
        }

        val translationLines = if (translationRaw.isNotBlank()) {
            parseSyncedOnly(translationRaw)
        } else {
            emptyMap()
        }

        val parsed = mutableListOf<LyricLine>()
        var hasEnhanced = false

        raw.lines().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return@forEach
            val timeMatches = lineTimeRegex.findAll(trimmed).toList()
            if (timeMatches.isNotEmpty()) {
                val content = trimmed.replace(lineTimeRegex, "").trim()
                val wordMatches = wordTimeRegex.findAll(content).toList()
                val words = if (wordMatches.isNotEmpty()) {
                    hasEnhanced = true
                    wordMatches.map { wm ->
                        val wt = toMs(wm.groupValues[1], wm.groupValues[2], wm.groupValues[3])
                        LyricWord(wt, wm.groupValues[4])
                    }
                } else {
                    emptyList()
                }
                val cleanText = if (words.isNotEmpty()) {
                    words.joinToString("") { it.text }.trim()
                } else {
                    content
                }
                timeMatches.forEach { tm ->
                    val ts = toMs(tm.groupValues[1], tm.groupValues[2], tm.groupValues[3])
                    val trans = translationLines.entries
                        .minByOrNull { kotlin.math.abs(it.key - ts) }
                        ?.takeIf { kotlin.math.abs(it.key - ts) <= 1200L }
                        ?.value ?: ""
                    parsed.add(
                        LyricLine(
                            timestampMs = ts,
                            text = cleanText,
                            words = words,
                            translation = trans
                        )
                    )
                }
            }
        }

        if (parsed.isNotEmpty()) {
            return ParsedLyrics(
                lines = parsed.sortedBy { it.timestampMs },
                isSynced = true,
                isEnhanced = hasEnhanced,
                embeddedOffsetMs = embeddedOffsetMs
            )
        }

        // Fallback: plain unsynced text
        val plain = raw.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("[") }
            .mapIndexed { idx, s ->
                LyricLine(timestampMs = idx * 4000L, text = s)
            }
        return ParsedLyrics(plain, isSynced = false, isEnhanced = false)
    }

    private fun parseSyncedOnly(raw: String): Map<Long, String> {
        val map = mutableMapOf<Long, String>()
        raw.lines().forEach { line ->
            val m = lineTimeRegex.find(line) ?: return@forEach
            val ts = toMs(m.groupValues[1], m.groupValues[2], m.groupValues[3])
            val text = line.replace(lineTimeRegex, "").trim()
            if (text.isNotEmpty()) map[ts] = text
        }
        return map
    }

    fun activeLineIndex(parsed: ParsedLyrics, positionMs: Long, userOffsetMs: Long): Int {
        if (!parsed.isSynced || parsed.lines.isEmpty()) return -1
        val adj = positionMs + parsed.embeddedOffsetMs + userOffsetMs
        var active = -1
        for (i in parsed.lines.indices) {
            if (parsed.lines[i].timestampMs <= adj) active = i else break
        }
        return active
    }

    fun formatTimestamp(ms: Long): String {
        val clamped = ms.coerceAtLeast(0L)
        val totalSec = clamped / 1000L
        val min = totalSec / 60L
        val sec = totalSec % 60L
        val cs = (clamped % 1000L) / 10L
        return String.format("%02d:%02d.%02d", min, sec, cs)
    }

    fun exportLrc(lines: List<LyricLine>, enhanced: Boolean = false): String = buildString {
        lines.sortedBy { it.timestampMs }.forEach { line ->
            append("[${formatTimestamp(line.timestampMs)}]")
            if (enhanced && line.words.isNotEmpty()) {
                line.words.forEach { w ->
                    append("<${formatTimestamp(w.timestampMs)}>${w.text}")
                }
            } else {
                append(line.text)
            }
            append('\n')
        }
    }

    private fun toMs(minStr: String, secStr: String, fracStr: String): Long {
        val min = minStr.toLongOrNull() ?: 0L
        val sec = secStr.toLongOrNull() ?: 0L
        val frac = when (fracStr.length) {
            0 -> 0L
            1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
            2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
            else -> fracStr.take(3).toLongOrNull() ?: 0L
        }
        return min * 60_000L + sec * 1000L + frac
    }
}
