package com.example.orng.lyrics

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class TranslationLanguage(val code: String, val label: String)

object LyricsTranslator {
    val targetLanguages = listOf(
        TranslationLanguage("en", "English"),
        TranslationLanguage("es", "Spanish"),
        TranslationLanguage("fr", "French"),
        TranslationLanguage("ja", "Japanese"),
        TranslationLanguage("ko", "Korean"),
        TranslationLanguage("de", "German"),
        TranslationLanguage("tl", "Filipino"),
        TranslationLanguage("pt", "Portuguese")
    )

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .callTimeout(14, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    /**
     * Heuristic check for non-English lyrics (non-ASCII scripts or common non-English diacritics/words).
     */
    fun looksNonEnglish(lrcText: String): Boolean {
        val plain = stripTimestamps(lrcText)
        if (plain.length < 8) return false
        val nonAscii = plain.count { it.code > 127 }
        if (nonAscii >= 4 || nonAscii.toFloat() / plain.length > 0.03f) return true
        val lower = plain.lowercase()
        val foreignHints = listOf(
            " je ", " tu ", " nous ", " vous ", " c'est ", " coeur ", " amour ", " pour ",
            " que ", " para ", " con ", " por ", " mi ", " amor ", " corazon ",
            " ich ", " und ", " nicht ", " das ", " ist ",
            " che ", " non ", " sono ", " per ", " amore ",
            " ako ", " ikaw ", " mahal ", " hindi ", " lang "
        )
        val padded = " $lower "
        return foreignHints.count { padded.contains(it) } >= 2
    }

    private fun stripTimestamps(lrc: String): String =
        lrc.lines()
            .map { it.replace(Regex("\\[[^\\]]*]"), "").replace(Regex("<[^>]*>"), "").trim() }
            .filter { it.isNotBlank() }
            .joinToString("\n")

    /**
     * Translates synced or plain LRC lyrics line-by-line while preserving original timestamps.
     * Uses public Google Translate gtx endpoint with MyMemory failover on Dispatchers.IO.
     */
    suspend fun translateLrc(
        lrcText: String,
        targetLangCode: String = "en"
    ): String = withContext(Dispatchers.IO) {
        if (lrcText.isBlank()) return@withContext ""
        val parsed = LrcParser.parse(lrcText)
        if (parsed.lines.isEmpty()) return@withContext ""

        val texts = parsed.lines.map { it.text.trim() }
        val translatedLines = translateBatch(texts, targetLangCode)
        if (translatedLines.isEmpty()) return@withContext ""

        buildString {
            parsed.lines.forEachIndexed { idx, line ->
                val translated = translatedLines.getOrNull(idx).orEmpty().trim()
                if (translated.isNotBlank()) {
                    if (parsed.isSynced) {
                        val ms = line.timestampMs.coerceAtLeast(0L)
                        val mins = ms / 60_000L
                        val secs = (ms % 60_000L) / 1000L
                        val cs = (ms % 1000L) / 10L
                        append(String.format("[%02d:%02d.%02d]", mins, secs, cs))
                    }
                    append(translated)
                    append('\n')
                }
            }
        }.trim()
    }

    private fun translateBatch(lines: List<String>, targetLang: String): List<String> {
        val result = MutableList(lines.size) { "" }
        // Chunk into batches of ~18 lines so URL lengths stay safe and fast
        val chunkSize = 18
        var offset = 0
        while (offset < lines.size) {
            val end = (offset + chunkSize).coerceAtMost(lines.size)
            val slice = lines.subList(offset, end)
            val joined = slice.joinToString("\n")
            val translatedChunk = translateViaGtx(joined, targetLang)
                ?: translateViaMyMemory(joined, targetLang)
            if (!translatedChunk.isNullOrBlank()) {
                val split = translatedChunk.split('\n')
                for (i in slice.indices) {
                    result[offset + i] = split.getOrNull(i)?.trim().orEmpty()
                }
            }
            offset = end
        }
        return if (result.any { it.isNotBlank() }) result else emptyList()
    }

    private fun translateViaGtx(text: String, targetLang: String): String? = runCatching {
        val q = URLEncoder.encode(text, "UTF-8")
        val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=$targetLang&dt=t&q=$q"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Android 15; Mobile) Bounze/2.0")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching null
            val body = resp.body?.string() ?: return@runCatching null
            val root = JSONArray(body)
            val sentences = root.optJSONArray(0) ?: return@runCatching null
            buildString {
                for (i in 0 until sentences.length()) {
                    val seg = sentences.optJSONArray(i)?.optString(0)
                    if (!seg.isNullOrEmpty()) append(seg)
                }
            }.trim().takeIf { it.isNotBlank() }
        }
    }.getOrNull()

    /**
     * Checks whether the lyrics contain non-Latin scripts (Korean Hangul, Japanese Kana/Kanji,
     * Chinese Hanzi, Cyrillic, Greek, Thai, Arabic, Devanagari, etc.) that benefit from
     * sing-along phonetic pronunciation (romanization).
     */
    fun hasNonLatinScript(lrcText: String): Boolean {
        val plain = stripTimestamps(lrcText)
        return plain.any { ch ->
            val c = ch.code
            c in 0xAC00..0xD7AF || // Hangul Syllables
                c in 0x3040..0x30FF || // Hiragana & Katakana
                c in 0x4E00..0x9FFF || // CJK Unified Ideographs
                c in 0x0400..0x04FF || // Cyrillic
                c in 0x0370..0x03FF || // Greek
                c in 0x0E00..0x0E7F || // Thai
                c in 0x0600..0x06FF || // Arabic
                c in 0x0900..0x097F    // Devanagari
        }
    }

    /**
     * Generates sing-along phonetic pronunciation (romanization) line-by-line while preserving
     * LRC timestamps. Uses Google Translate `dt=rm` online and falls back seamlessly to an
     * instant offline Hangul / Kana / Cyrillic / Greek phonetic transliterator.
     */
    suspend fun romanizeLrc(lrcText: String): String = withContext(Dispatchers.IO) {
        if (lrcText.isBlank()) return@withContext ""
        val parsed = LrcParser.parse(lrcText)
        if (parsed.lines.isEmpty()) return@withContext ""

        val texts = parsed.lines.map { it.text.trim() }
        val romanized = romanizeBatch(texts)
        if (romanized.isEmpty()) return@withContext ""

        buildString {
            parsed.lines.forEachIndexed { idx, line ->
                val pron = romanized.getOrNull(idx).orEmpty().trim()
                if (pron.isNotBlank() && !pron.equals(line.text.trim(), ignoreCase = true)) {
                    if (parsed.isSynced) {
                        val ms = line.timestampMs.coerceAtLeast(0L)
                        val mins = ms / 60_000L
                        val secs = (ms % 60_000L) / 1000L
                        val cs = (ms % 1000L) / 10L
                        append(String.format("[%02d:%02d.%02d]", mins, secs, cs))
                    }
                    append(pron)
                    append('\n')
                }
            }
        }.trim()
    }

    private fun romanizeBatch(lines: List<String>): List<String> {
        val result = MutableList(lines.size) { "" }
        val chunkSize = 14
        var offset = 0
        while (offset < lines.size) {
            val end = (offset + chunkSize).coerceAtMost(lines.size)
            val slice = lines.subList(offset, end)
            val joined = slice.joinToString("\n")
            val online = romanizeViaGtx(joined)
            if (!online.isNullOrBlank()) {
                val split = online.split('\n')
                for (i in slice.indices) {
                    val candidate = split.getOrNull(i)?.trim().orEmpty()
                    result[offset + i] = candidate.ifBlank { offlinePhoneticTransliterate(slice[i]) }
                }
            } else {
                for (i in slice.indices) {
                    result[offset + i] = offlinePhoneticTransliterate(slice[i])
                }
            }
            offset = end
        }
        return result
    }

    private fun romanizeViaGtx(text: String): String? = runCatching {
        val q = URLEncoder.encode(text, "UTF-8")
        val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=en&dt=rm&q=$q"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Android 15; Mobile) Bounze/2.0")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching null
            val body = resp.body?.string() ?: return@runCatching null
            val root = JSONArray(body)
            val sentences = root.optJSONArray(0) ?: return@runCatching null
            // With dt=rm, source transliteration sits at index 3 of the last tuple (or index 3 per tuple)
            val collected = buildString {
                for (i in 0 until sentences.length()) {
                    val seg = sentences.optJSONArray(i) ?: continue
                    val rm = seg.optString(3).takeIf { it.isNotBlank() && it != "null" }
                        ?: seg.optString(2).takeIf { it.isNotBlank() && it != "null" }
                    if (!rm.isNullOrBlank()) {
                        if (isNotEmpty()) append('\n')
                        append(rm)
                    }
                }
            }.trim()
            collected.takeIf { it.isNotBlank() }
        }
    }.getOrNull()

    /**
     * Offline syllable-accurate phonetic transliterator for Korean Hangul, Japanese Hiragana/Katakana,
     * Cyrillic, and Greek scripts so sing-along pronunciation works even with zero internet.
     */
    fun offlinePhoneticTransliterate(line: String): String {
        if (line.isBlank()) return ""
        val initials = arrayOf("g", "kk", "n", "d", "tt", "r", "m", "b", "pp", "s", "ss", "", "j", "jj", "ch", "k", "t", "p", "h")
        val medials = arrayOf("a", "ae", "ya", "yae", "eo", "e", "yeo", "ye", "o", "wa", "wae", "oe", "yo", "u", "wo", "we", "wi", "yu", "eu", "ui", "i")
        val finals = arrayOf("", "k", "k", "k", "n", "n", "n", "t", "l", "l", "l", "l", "l", "l", "l", "l", "m", "p", "p", "t", "t", "ng", "t", "t", "k", "t", "p", "t")

        val kanaMap = mapOf(
            'あ' to "a", 'い' to "i", 'う' to "u", 'え' to "e", 'お' to "o",
            'か' to "ka", 'き' to "ki", 'く' to "ku", 'け' to "ke", 'こ' to "ko",
            'が' to "ga", 'ぎ' to "gi", 'ぐ' to "gu", 'げ' to "ge", 'ご' to "go",
            'さ' to "sa", 'し' to "shi", 'す' to "su", 'せ' to "se", 'そ' to "so",
            'ざ' to "za", 'じ' to "ji", 'ず' to "zu", 'ぜ' to "ze", 'ぞ' to "zo",
            'た' to "ta", 'ち' to "chi", 'つ' to "tsu", 'て' to "te", 'と' to "to",
            'だ' to "da", 'ぢ' to "ji", 'づ' to "zu", 'で' to "de", 'ど' to "do",
            'な' to "na", 'に' to "ni", 'ぬ' to "nu", 'ね' to "ne", 'の' to "no",
            'は' to "ha", 'ひ' to "hi", 'ふ' to "fu", 'へ' to "he", 'ほ' to "ho",
            'ば' to "ba", 'び' to "bi", 'ぶ' to "bu", 'べ' to "be", 'ぼ' to "bo",
            'ぱ' to "pa", 'ぴ' to "pi", 'ぷ' to "pu", 'ぺ' to "pe", 'ぽ' to "po",
            'ま' to "ma", 'み' to "mi", 'む' to "mu", 'め' to "me", 'も' to "mo",
            'や' to "ya", 'ゆ' to "yu", 'よ' to "yo",
            'ら' to "ra", 'り' to "ri", 'る' to "ru", 'れ' to "re", 'ろ' to "ro",
            'わ' to "wa", 'を' to "wo", 'ん' to "n",
            'っ' to "", 'ー' to "-"
        )
        val cyrillicMap = mapOf(
            'а' to "a", 'б' to "b", 'в' to "v", 'г' to "g", 'д' to "d", 'е' to "ye", 'ё' to "yo",
            'ж' to "zh", 'з' to "z", 'и' to "i", 'й' to "y", 'к' to "k", 'л' to "l", 'м' to "m",
            'н' to "n", 'о' to "o", 'п' to "p", 'р' to "r", 'с' to "s", 'т' to "t", 'у' to "u",
            'ф' to "f", 'х' to "kh", 'ц' to "ts", 'ч' to "ch", 'ш' to "sh", 'щ' to "shch",
            'ъ' to "", 'ы' to "y", 'ь' to "", 'э' to "e", 'ю' to "yu", 'я' to "ya"
        )
        val greekMap = mapOf(
            'α' to "a", 'β' to "v", 'γ' to "g", 'δ' to "d", 'ε' to "e", 'ζ' to "z", 'η' to "i",
            'θ' to "th", 'ι' to "i", 'κ' to "k", 'λ' to "l", 'μ' to "m", 'ν' to "n", 'ξ' to "x",
            'ο' to "o", 'π' to "p", 'ρ' to "r", 'σ' to "s", 'ς' to "s", 'τ' to "t", 'υ' to "y",
            'φ' to "f", 'χ' to "ch", 'ψ' to "ps", 'ω' to "o"
        )

        var changed = false
        val out = StringBuilder()
        for (i in line.indices) {
            val ch = line[i]
            val code = ch.code
            when {
                code in 0xAC00..0xD7AF -> {
                    changed = true
                    val sIdx = code - 0xAC00
                    val ini = sIdx / 588
                    val med = (sIdx % 588) / 28
                    val fin = sIdx % 28
                    if (out.isNotEmpty() && out.last().isLetter()) out.append('-')
                    out.append(initials[ini]).append(medials[med]).append(finals[fin])
                }
                code in 0x30A1..0x30F6 -> {
                    val hira = (code - 0x60).toChar()
                    val rom = kanaMap[hira]
                    if (rom != null) {
                        changed = true
                        out.append(rom)
                    } else out.append(ch)
                }
                kanaMap.containsKey(ch) -> {
                    changed = true
                    out.append(kanaMap[ch])
                }
                cyrillicMap.containsKey(ch.lowercaseChar()) -> {
                    changed = true
                    out.append(cyrillicMap[ch.lowercaseChar()])
                }
                greekMap.containsKey(ch.lowercaseChar()) -> {
                    changed = true
                    out.append(greekMap[ch.lowercaseChar()])
                }
                else -> out.append(ch)
            }
        }
        return if (changed) out.toString().replace(" -", " ").trim() else ""
    }

    private fun translateViaMyMemory(text: String, targetLang: String): String? = runCatching {
        // MyMemory prefers <= 480 chars per request
        val clipped = text.take(460)
        val q = URLEncoder.encode(clipped, "UTF-8")
        val url = "https://api.mymemory.translated.net/get?q=$q&langpair=autodetect|$targetLang"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Bounze/2.0 (Android)")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching null
            val body = resp.body?.string() ?: return@runCatching null
            val obj = JSONObject(body)
            obj.optJSONObject("responseData")
                ?.optString("translatedText")
                ?.trim()
                ?.takeIf { it.isNotBlank() }
        }
    }.getOrNull()
}

