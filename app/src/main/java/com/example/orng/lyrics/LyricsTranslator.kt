package com.example.orng.lyrics

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.text.Normalizer
import java.util.Collections
import java.util.LinkedHashMap
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.min

data class TranslationLanguage(
    val code: String,
    val label: String,
    val nativeName: String = "",
    val region: String = "Europe",
    val isGlobalMajor: Boolean = false
)

data class BilingualLineResult(
    val originalLine: String,
    val nativeScript: String,
    val romanization: String,
    val translation: String
)

data class PolyglotTokenEntry(
    val langCode: String,
    val nativeScript: String,
    val englishGloss: String
)

data class ScriptProfile(
    val hangul: Int = 0,
    val kana: Int = 0,
    val cjk: Int = 0,
    val greek: Int = 0,
    val armenian: Int = 0,
    val georgian: Int = 0,
    val cyrillic: Int = 0,
    val ukrainianSpecific: Int = 0,
    val belarusianSpecific: Int = 0,
    val bulgarianSpecific: Int = 0,
    val serbianSpecific: Int = 0,
    val macedonianSpecific: Int = 0,
    val kazakhSpecific: Int = 0,
    val chechenSpecific: Int = 0,
    val kyrgyzSpecific: Int = 0,
    val thai: Int = 0,
    val lao: Int = 0,
    val khmer: Int = 0,
    val myanmar: Int = 0,
    val arabic: Int = 0,
    val persianSpecific: Int = 0,
    val urduSpecific: Int = 0,
    val hebrew: Int = 0,
    val yiddishSpecific: Int = 0,
    val syriac: Int = 0,
    val devanagari: Int = 0,
    val bengali: Int = 0,
    val tamil: Int = 0,
    val telugu: Int = 0,
    val kannada: Int = 0,
    val malayalam: Int = 0,
    val gurmukhi: Int = 0,
    val gujarati: Int = 0,
    val oriya: Int = 0,
    val sinhala: Int = 0,
    val ethiopic: Int = 0,
    val thaana: Int = 0,
    val tibetan: Int = 0,
    val tifinagh: Int = 0,
    val cherokee: Int = 0,
    val canadianSyllabics: Int = 0,
    val baybayin: Int = 0,
    val mongolianTraditional: Int = 0,
    val latin: Int = 0
) {
    val totalNonLatin: Int
        get() = hangul + kana + cjk + greek + armenian + georgian + cyrillic + thai + lao +
            khmer + myanmar + arabic + hebrew + syriac + devanagari + bengali + tamil + telugu +
            kannada + malayalam + gurmukhi + gujarati + oriya + sinhala + ethiopic + thaana +
            tibetan + tifinagh + cherokee + canadianSyllabics + baybayin + mongolianTraditional
}

enum class LyricDisplayRule {
    ENGLISH_ONLY,
    LATIN_BILINGUAL,
    NON_LATIN_TRILINE,
    ROMANIZED_NON_LATIN_TRILINE,
    FILIPINO_BAYBAYIN_TRILINE
}

private data class LinePlan(
    val originalLine: String,
    val detectedLang: String,
    val rule: LyricDisplayRule
)

/**
 * Thread-safe bounded LRU cache for sub-millisecond repeated line and song lookups
 * without unbounded memory growth during extended listening sessions.
 */
private class BoundedLruCache<K, V>(private val maxEntries: Int) {
    private val map: MutableMap<K, V> = Collections.synchronizedMap(
        object : LinkedHashMap<K, V>(min(maxEntries, 512), 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>?): Boolean {
                return size > maxEntries
            }
        }
    )

    operator fun get(key: K): V? = map[key]

    operator fun set(key: K, value: V) {
        map[key] = value
    }

    fun clear() {
        map.clear()
    }
}

/**
 * Real-time endpoint health & circuit-breaker tracker for translation & transliteration providers.
 */
private object TranslationEndpointTracker {
    private const val COOLDOWN_MS = 25_000L
    private const val FAILURE_THRESHOLD = 3
    private val cooldownUntil = ConcurrentHashMap<String, Long>()
    private val consecutiveFailures = ConcurrentHashMap<String, Int>()
    private val scores = ConcurrentHashMap<String, Int>()

    fun recordSuccess(endpointId: String) {
        cooldownUntil.remove(endpointId)
        consecutiveFailures.remove(endpointId)
        scores.compute(endpointId) { _, cur -> ((cur ?: 0) + 1).coerceAtMost(50) }
    }

    fun recordFailure(endpointId: String) {
        val fails = consecutiveFailures.compute(endpointId) { _, cur -> (cur ?: 0) + 1 } ?: 1
        if (fails >= FAILURE_THRESHOLD) {
            cooldownUntil[endpointId] = System.currentTimeMillis() + COOLDOWN_MS
            consecutiveFailures[endpointId] = 0
        }
        scores.compute(endpointId) { _, cur -> ((cur ?: 0) - 2).coerceAtLeast(-20) }
    }

    fun isCoolingDown(endpointId: String): Boolean {
        val until = cooldownUntil[endpointId] ?: return false
        if (System.currentTimeMillis() >= until) {
            cooldownUntil.remove(endpointId)
            return false
        }
        return true
    }

    fun score(endpointId: String): Int = scores[endpointId] ?: 0

    fun clear() {
        cooldownUntil.clear()
        consecutiveFailures.clear()
        scores.clear()
    }
}

/**
 * Morphological, Orthographic, Substring, Phonotactic, Ejective & Digraph Disambiguator:
 * Accurately identifies BOTH native Latin languages and Romanized Non-Latin scripts
 * (Kazakh 2021 Latin + BGN/PCGN, Armenian Western/Eastern Romanization, Georgian ejectives,
 * Greeklish, Romanized Korean, Romaji, Pinyin, Arabizi, Hinglish, and Cyrillic transliterations)
 * before any network request is made.
 */
private object MorphologicalLanguageScorer {

    fun scoreMorphology(lang: String, rawTokens: List<String>, normTokens: List<String>): Int {
        var score = 0
        when (lang) {
            "kk" -> {
                var hasKazakhSpecChar = false
                for (t in rawTokens) {
                    // Kazakh 2021 Latin Alphabet signature characters: ä, ğ, q, ñ, ö, ü, ş, ı, ń, ú, ý
                    if (t.contains('ğ') || t.contains('ñ') || t.contains('ń') || t.contains('ä') || t.contains('q')) {
                        score += 8
                        hasKazakhSpecChar = true
                    }
                    if ((t.contains('ş') || t.contains('ı') || t.contains('ö') || t.contains('ü')) &&
                        (t.contains('q') || t.contains('ğ') || t.contains('ñ') || t.contains('ä') ||
                            t.endsWith("ıñ") || t.endsWith("iñ") || t.endsWith("ın") || t.endsWith("in") ||
                            t.endsWith("ğan") || t.endsWith("gen") || t.endsWith("qan") || t.endsWith("ken") ||
                            t.endsWith("lıq") || t.endsWith("lik") || t.endsWith("dıq") || t.endsWith("dik"))
                    ) {
                        score += 9
                        hasKazakhSpecChar = true
                    }
                    // Kazakh vowel harmony & possessive/genitive/participle suffixes
                    if (t.endsWith("ıñ") || t.endsWith("iñ") || t.endsWith("nıñ") || t.endsWith("niñ") ||
                        t.endsWith("dıñ") || t.endsWith("diñ") || t.endsWith("tıñ") || t.endsWith("tiñ") ||
                        t.endsWith("ğan") || t.endsWith("gen") || t.endsWith("qan") || t.endsWith("ken") ||
                        t.endsWith("lıq") || t.endsWith("lik") || t.endsWith("sıñ") || t.endsWith("siñ") ||
                        t.endsWith("sın") || t.endsWith("sin") || t.endsWith("dey") || t.endsWith("day")
                    ) {
                        if (t.length >= 4) score += 7
                    }
                    // Kazakh BGN/PCGN & Latin roots
                    if (t.startsWith("zh") || t.startsWith("ş") || t.startsWith("sh") ||
                        t.endsWith("myn") || t.endsWith("syn") || t.endsWith("dar") ||
                        t.endsWith("der") || t.endsWith("lar") || t.endsWith("ler") ||
                        t.endsWith("tar") || t.endsWith("ter")
                    ) {
                        if (t.length >= 4) score += 4
                    }
                }
                if (hasKazakhSpecChar) score += 10
            }
            "hy", "hyw" -> {
                for (t in rawTokens) {
                    // Armenian Western/Eastern Romanization signature clusters:
                    // kh-, -nq, -nk, -tq, -tk, -ner, -er, -utyun, -em, -es, -enk, -eq, -um, -ts-, -dz-, -gh-
                    if (t.contains("ch'") || t.contains("p'") || t.contains("k'") || t.contains("t'") || t.contains("ts'")) {
                        score += 7
                    }
                    if (t.startsWith("kh") || t.startsWith("gh") || t.startsWith("ts") || t.startsWith("dz")) {
                        if (t.length >= 4) score += 5
                    }
                    if (t.endsWith("nq") || t.endsWith("nk") || t.endsWith("ner") || t.endsWith("utyun") ||
                        t.endsWith("ut'yun") || t.endsWith("totsi") || t.endsWith("anum") || t.endsWith("vum") ||
                        t.endsWith("em") || t.endsWith("es") || t.endsWith("um") || t.endsWith("erk") || t.endsWith("erq")
                    ) {
                        if (t.length >= 4) score += 6
                    }
                }
                for (t in normTokens) {
                    if (t == "ari" || t == "irar" || t == "het" || t == "khaganq" || t == "khagank" ||
                        t == "mer" || t == "tanq" || t == "tank" || t == "pahmtotsi" || t == "taknvum" ||
                        t == "kem" || t == "em" || t == "ko" || t == "qo" || t == "achkerk" || t == "achqerq" ||
                        t == "mi" || t == "bakir" || t == "batsir" || t == "sirum" || t == "menq" || t == "menk" ||
                        t == "qez" || t == "kez" || t == "indz" || t == "gisher" || t == "arev" || t == "luys" ||
                        t == "kyanq" || t == "kyank" || t == "hogi" || t == "yeraz" || t == "barev" || t == "uzum"
                    ) {
                        score += 9
                    }
                }
            }
            "ka" -> {
                for (t in rawTokens) {
                    if (t.contains("t'") || t.contains("ts'") || t.contains("ch'") || t.contains("p'") || t.contains("k'") || t.contains("q'")) {
                        score += 6
                    }
                    // Distinctive Georgian consonant clusters (tskh, mshv, varsk, tskh, grdzn, tsv, tkv, chv, zgh)
                    if (t.contains("tskh") || t.contains("mshv") || t.contains("varsk") ||
                        t.contains("grdzn") || t.contains("tkv") || t.contains("chv") || t.contains("zgh") ||
                        t.contains("tsv") || t.contains("samq") || t.contains("dedam")
                    ) {
                        score += 8
                    }
                    if (t.endsWith("shi") || t.endsWith("ebis") || t.endsWith("oba") || t.endsWith("ebi") ||
                        t.endsWith("ebs") || t.endsWith("ebze") || t.endsWith("pers") || t.endsWith("it")
                    ) {
                        if (t.length >= 5) score += 3
                    }
                }
            }
            "el" -> {
                for (t in normTokens) {
                    if ((t.endsWith("oudo") || t.endsWith("izo") || t.endsWith("azo") ||
                        t.endsWith("evo") || t.endsWith("ono") || t.endsWith("gelo") ||
                        t.endsWith("ome") || t.endsWith("oume") || t.endsWith("ete") ||
                        t.endsWith("oun")) && t.length >= 5
                    ) {
                        score += 5
                    }
                    if (t.contains("ou") && t.length >= 4) score += 3
                    if (t.contains("ch") && (t.startsWith("ch") || t.contains("echo") || t.contains("choro") || t.contains("cham"))) {
                        score += 4
                    }
                    if ((t.startsWith("th") || t.startsWith("ps") || t.startsWith("ks") || t.startsWith("x")) && t.length >= 3) {
                        score += 3
                    }
                    if (t.endsWith("iki") || t.endsWith("aki") || t.endsWith("oula") || t.endsWith("os") || t.endsWith("is") || t.endsWith("as")) {
                        if (t.length >= 5) score += 2
                    }
                    if (t == "tha" || t == "ke" || t == "kai" || t == "echo" || t == "eho" ||
                        t == "pantote" || t == "tragoudo" || t == "mousiki" || t == "choro" ||
                        t == "horo" || t == "gelo" || t == "zoi" || t == "chamogela" ||
                        t == "kano" || t == "onira" || t == "trela" || t == "dynami" ||
                        t == "fos" || t == "agapi" || t == "kardia" || t == "nyxta" ||
                        t == "einai" || t == "ine" || t == "mou" || t == "sou" || t == "mas" ||
                        t == "sas" || t == "tous" || t == "mesa" || t == "exo" || t == "tora" ||
                        t == "twra" || t == "panta" || t == "matia" || t == "asteria" ||
                        t == "ourano" || t == "ilios" || t == "thalassa" || t == "psichi"
                    ) {
                        score += 7
                    }
                }
            }
            "sq" -> {
                for (t in rawTokens) {
                    if (t.contains('ë') || t.contains('ç')) score += 6
                    if (t.contains("gj") || t.contains("sh") || t.contains("zh") || t.contains("nj") || t.contains("ll") || t.contains("rr") || t.contains("th") || t.contains("dh")) {
                        if (t.length >= 4) score += 3
                    }
                    if (t.endsWith("on") || t.endsWith("oj") || t.endsWith("më") || t.endsWith("me") || t.endsWith("uar") || t.endsWith("im")) {
                        if (t.length >= 5) score += 2
                    }
                }
            }
            "mk" -> {
                for (t in rawTokens) {
                    if ((t.endsWith("ot") || t.endsWith("ta") || t.endsWith("to") || t.endsWith("te")) && t.length >= 5) score += 3
                    if (t.contains("kj") || t.contains("gj") || t.contains("sh") || t == "kje" || t == "zoshto" || t == "shto") score += 5
                    if (t.endsWith("uvam") || t.endsWith("uvash") || t.endsWith("uva") || t.endsWith("chka")) score += 5
                }
            }
            "sr", "cnr" -> {
                for (t in rawTokens) {
                    if (t.contains('ć') || t.contains('đ') || t.contains("dj")) score += 6
                    if (t == "sam" || t == "smo" || t == "ste" || t == "neću" || t == "hoću" || t == "zašto" || t == "spaja" || t == "svijet") score += 5
                    if (t.endsWith("ujem") || t.endsWith("ije") || t.endsWith("imo") || t.endsWith("amo")) score += 3
                }
            }
            "hr", "bs" -> {
                for (t in rawTokens) {
                    if (t.contains("ije") || (t.contains("je") && t.length >= 6)) score += 3
                    if (t == "lijepo" || t == "svijet" || t == "zvijezde" || t == "uvijek" || t == "tko" || t == "što") score += 5
                }
            }
            "bg" -> {
                for (t in rawTokens) {
                    if (t.contains("sht") || t == "shte" || t == "nyama" || t == "zashto" || t == "vinagi" || t == "obicham") score += 5
                    if (t.endsWith("ata") || t.endsWith("oto") || t.endsWith("ite")) score += 2
                }
            }
            "uk" -> {
                for (t in normTokens) {
                    if (t.contains("shch") || t.endsWith("ty") || t.endsWith("tsya") || t.endsWith("yemo") || t.endsWith("ttya") || t.endsWith("ennia")) score += 5
                    if (t.endsWith("yi") || t.endsWith("iy") || t.endsWith("oho") || t.endsWith("omu") || t.endsWith("ymy")) score += 4
                    if (t == "shcho" || t == "yak" || t == "tilky" || t == "zavzhdy" || t == "kokhayu" || t == "kolyskova" || t == "pisnia" || t == "zhyttia" || t == "zhyttya" || t == "moho" || t == "tvoho") score += 7
                }
            }
            "be" -> {
                for (t in normTokens) {
                    if (t.contains("dz") || t.contains("ts") || t.endsWith("acca") || t.endsWith("ycca") || t.endsWith("aw") || t.endsWith("ew")) score += 4
                    if (t == "shch" || t == "shto" || t == "yak" || t == "kalyskanka" || t == "pesnya" || t == "zhyccyo" || t == "kakhayu" || t == "cyabe" || t == "myane" || t == "razam") score += 7
                }
            }
            "ru" -> {
                for (t in normTokens) {
                    if (t.endsWith("ogo") || t.endsWith("ego") || t.endsWith("yut") || t.endsWith("yat") || t.endsWith("sya") || t.endsWith("iye")) score += 4
                    if (t == "chto" || t == "kak" || t == "tolko" || t == "vsegda" || t == "lyublyu" || t == "serdtse" || t == "tebya" || t == "menya") score += 5
                }
            }
            "tl" -> {
                for (t in normTokens) {
                    if ((t.startsWith("nag") || t.startsWith("mag") || t.startsWith("nakiki") ||
                        t.startsWith("pinag") || t.startsWith("pag-") || t.startsWith("ipinag") ||
                        t.startsWith("makiki")) && t.length >= 6
                    ) {
                        score += 4
                    }
                    if (t == "ang" || t == "mga" || t == "nang" || t == "hindi" || t == "kailangan" || t == "ngayon" || t == "mahal" || t == "puso" || t == "liwanag") score += 5
                }
            }
            "ceb" -> {
                for (t in normTokens) {
                    if ((t.startsWith("nagka") || t.startsWith("gika") || t.endsWith("hon")) && t.length >= 6) score += 3
                    if (t == "dili" || t == "gyud" || t == "jud" || t == "kaayo" || t == "ngano" || t == "unsaon" || t == "kanimo" || t == "gugma") score += 6
                }
            }
            "ilo" -> {
                for (t in normTokens) {
                    if ((t.startsWith("ag") || t.startsWith("nag") || t.startsWith("mang")) && t.length >= 6) score += 3
                    if (t == "siak" || t == "ngem" || t == "dagiti" || t == "iti" || t == "ken" || t == "apay" || t == "kasano" || t == "ayaten") score += 6
                }
            }
            "hil" -> {
                for (t in normTokens) {
                    if (t == "indi" || t == "gid" || t == "ngaa" || t == "subong" || t == "palangga" || t == "tagipusuon") score += 6
                }
            }
            "war" -> {
                for (t in normTokens) {
                    if (t == "hinigugma" || t == "waray" || t == "ngatanan" || t == "kay-ano" || t == "gud" || t == "yana") score += 6
                }
            }
            "bik" -> {
                for (t in normTokens) {
                    if (t == "namomotan" || t == "dai" || t == "kuta" || t == "tano" || t == "gabos" || t == "mayo" || t == "ngunyan") score += 6
                }
            }
            "pam" -> {
                for (t in normTokens) {
                    if (t == "yaku" || t == "kaluguran" || t == "makananu" || t == "ngeni" || t == "nukarin" || t == "keka" || t == "kaku") score += 6
                }
            }
            "pag" -> {
                for (t in normTokens) {
                    if (t == "inaro" || t == "komon" || t == "panon" || t == "angapo" || t == "agew" || t == "natan" || t == "bitewen") score += 6
                }
            }
            "tr" -> {
                // Penalize Turkish if Kazakh-exclusive characters (q, ñ, ń, ä, ğ+q) are present
                val hasKazakhOrtho = rawTokens.any { it.contains('q') || it.contains('ñ') || it.contains('ń') || it.contains('ä') }
                if (!hasKazakhOrtho) {
                    for (t in rawTokens) {
                        if (t.contains('ğ') || t.contains('ş') || t.contains('ı') || t.endsWith("yorum") || t.endsWith("sin") || t.endsWith("lar")) {
                            score += 4
                        }
                    }
                }
            }
            "az" -> {
                val hasKazakhOrtho = rawTokens.any { it.contains('q') && (it.contains('ñ') || it.contains('ń') || it.contains('ä') || it.contains('ğ')) }
                if (!hasKazakhOrtho) {
                    for (t in rawTokens) {
                        if (t.contains('ə') || t.endsWith("irəm") || t.endsWith("sən") || t.endsWith("lər")) score += 6
                    }
                }
            }
            "es" -> {
                // Only score 'ñ' as Spanish when not accompanied by Kazakh letters (q, ş, ğ, ı, ä, ö, ü)
                val hasKazakhOrtho = rawTokens.any { it.contains('q') || it.contains('ş') || it.contains('ğ') || it.contains('ı') || it.contains('ä') }
                for (t in rawTokens) {
                    if (!hasKazakhOrtho && t.contains('ñ')) score += 4
                    if (t.endsWith("ción") || t.endsWith("cion") || t.endsWith("ando") || t.endsWith("iendo") || t == "que" || t == "por" || t == "para") score += 4
                }
            }
            "pt" -> {
                for (t in rawTokens) {
                    if (t.contains('ã') || t.contains('õ') || t.contains('ç') || t.endsWith("ção") || t.endsWith("nha") || t.endsWith("lho") || t == "você" || t == "não") score += 5
                }
            }
            "fr" -> {
                for (t in rawTokens) {
                    if (t.endsWith("eux") || t.endsWith("oir") || t.endsWith("ment") || t.endsWith("ais") || t.endsWith("ait") || t == "je" || t == "tu" || t == "nous" || t == "vous" || t == "avec") score += 4
                }
            }
            "it" -> {
                for (t in rawTokens) {
                    if (t.endsWith("zione") || t.endsWith("iamo") || t.endsWith("gli") || t.endsWith("zza") || t == "che" || t == "sono" || t == "non" || t == "perché") score += 4
                }
            }
            "de" -> {
                for (t in rawTokens) {
                    if (t.contains("sch") || t.contains('ß') || t.endsWith("ung") || t.endsWith("keit") || t.endsWith("lich")) score += 4
                }
            }
            "nl" -> {
                for (t in rawTokens) {
                    if (t.contains("ij") || t.contains("aa") || t.contains("ee") || t.contains("oo") || t.contains("uu") || t.endsWith("heid")) score += 4
                }
            }
            "sv" -> {
                for (t in rawTokens) {
                    if (t.contains('ä') || t.contains('ö') || t.contains('å') || t.endsWith("het") || t.endsWith("lig")) score += 4
                }
            }
            "no", "da" -> {
                for (t in rawTokens) {
                    if (t.contains('ø') || t.contains('æ') || t.contains('å')) score += 5
                }
            }
            "fi" -> {
                for (t in rawTokens) {
                    if (t.endsWith("ssa") || t.endsWith("ssä") || t.endsWith("sta") || t.endsWith("stä") || t.endsWith("lla") || t.endsWith("llä")) score += 5
                }
            }
            "pl" -> {
                for (t in rawTokens) {
                    if (t.contains('ł') || t.contains('ą') || t.contains('ę') || t.contains('ś') || t.contains('ć') || t.contains('ź') || t.contains('ż') || t.contains('ń') || t.contains("sz") || t.contains("cz") || t.contains("rz")) score += 5
                }
            }
            "vi" -> {
                for (t in rawTokens) {
                    if (t.contains('ơ') || t.contains('ư') || t.contains('đ') || t.contains('ă') || (t.contains("ng") && t.length <= 5)) score += 5
                }
            }
            "id", "ms" -> {
                for (t in normTokens) {
                    if ((t.startsWith("meng") || t.startsWith("meny") || t.startsWith("ber") || t.startsWith("ter") || t.endsWith("kan") || t.endsWith("nya")) && t.length >= 6) {
                        score += 4
                    }
                }
            }
            "ko" -> {
                for (t in normTokens) {
                    if (t.contains("eo") || t.contains("eu") || t.contains("ae") || t.endsWith("hae") || t.endsWith("neun") || t.endsWith("reul") || t.endsWith("eul") || t.endsWith("seoyo") || t.endsWith("jiyo")) score += 5
                }
            }
            "ja" -> {
                for (t in normTokens) {
                    if (t.endsWith("shite") || t.endsWith("koto") || t.endsWith("dake") || t.endsWith("kara") || t.contains("tsu") || t.endsWith("nai") || t.endsWith("desu") || t.endsWith("masu")) score += 5
                }
            }
            "ar" -> {
                for (t in normTokens) {
                    if (t.startsWith("al") && t.length >= 5) score += 3
                    if (t.contains("gh") || t.contains("kh") || t.endsWith("ak") || t.endsWith("ek") || t.endsWith("ti")) score += 3
                }
            }
            "hi" -> {
                for (t in normTokens) {
                    if (t.endsWith("hoon") || t.endsWith("hain") || t.endsWith("mera") || t.endsWith("meri") || t.endsWith("tera") || t.endsWith("teri")) score += 5
                }
            }
        }
        return score + PhonotacticNgramScorer.scoreNgrams(lang, rawTokens, normTokens)
    }
}

/**
 * Translation Quality & Hallucination Validator:
 * Rejects untranslated copy-throughs, broken script leaks, extreme length-ratio anomalies,
 * HTML artifacts, and corrupted provider responses before they ever reach the lyrics screen.
 */
private object TranslationQualityValidator {

    fun isSuspicious(
        original: String,
        candidate: String,
        targetLang: String,
        strongEnglishWords: Set<String>,
        hasNonLatinCheck: (String) -> Boolean
    ): Boolean {
        val orig = original.trim()
        val cand = candidate.trim()
        if (cand.isBlank()) return true
        if (cand.equals(orig, ignoreCase = true)) return true
        if (cand.contains("MYMEMORY WARNING", ignoreCase = true)) return true
        if (cand.contains("QUERY LENGTH LIMIT", ignoreCase = true)) return true
        if (cand.contains("PLEASE SELECT TWO DISTINCT LANGUAGES", ignoreCase = true)) return true
        if (cand.startsWith("<!DOCTYPE", ignoreCase = true) || cand.startsWith("<html", ignoreCase = true)) return true
        if (cand.contains("⟪") || cand.contains("⟫")) return true

        // Length ratio guard: catch wild hallucinations (e.g., 6x expansion on a short line)
        if (orig.length >= 6 && cand.length > orig.length * 6 + 45) return true

        // Target English should not still contain non-Latin script
        val targetIsEn = targetLang.startsWith("en", ignoreCase = true)
        if (targetIsEn && hasNonLatinCheck(cand)) return true

        // Catch untranslated Latin copy-through when translating to English
        if (!hasNonLatinCheck(orig) && targetIsEn) {
            val origWords = orig.lowercase(Locale.US)
                .replace(Regex("""[^\p{L}\d'\s-]"""), " ")
                .split(Regex("\\s+"))
                .filter { it.length >= 3 }
                .toSet()
            val candWords = cand.lowercase(Locale.US)
                .replace(Regex("""[^\p{L}\d'\s-]"""), " ")
                .split(Regex("\\s+"))
                .filter { it.length >= 3 }
                .toSet()
            if (origWords.size >= 2 && candWords.isNotEmpty()) {
                val overlap = origWords.count { candWords.contains(it) && !strongEnglishWords.contains(it) }
                if (overlap.toFloat() / origWords.size >= 0.60f) return true
            }
        }
        // Catch leaked anchor tags or garbled vocalization babble across ALL languages
        if (Regex("""[\[\(【<]\s*#?\s*\d+\s*#?\s*[\]\)】>]""").containsMatchIn(cand) &&
            !Regex("""[\[\(【<]\s*#?\s*\d+\s*#?\s*[\]\)】>]""").containsMatchIn(orig)
        ) return true
        if (LyricsTranslatorProEngine.hasGarbledMelismaBabble(cand)) return true
        return false
    }
}

data class SongLanguageProfile(
    val dominantLanguageCode: String,
    val dominantLanguageLabel: String,
    val secondaryLanguages: List<String>,
    val totalLines: Int,
    val translatedLines: Int,
    val trilineCount: Int,
    val bilingualCount: Int,
    val englishOnlyCount: Int,
    val hasNonLatinScript: Boolean,
    val isRomanizedNonLatin: Boolean,
    val isFilipinoBaybayin: Boolean
)

/**
 * Weighted Character Bigram/Trigram & Syllable-Structure Phonotactic Scorer:
 * Identifies unseen inflected lyric lines across 40+ native Latin and Romanized Non-Latin
 * languages when exact dictionary words are absent.
 */
private object PhonotacticNgramScorer {

    private val trigramWeights: Map<String, Map<String, Int>> = mapOf(
        "kk" to mapOf("ğan" to 6, "gen" to 5, "qan" to 6, "ken" to 5, "lıq" to 6, "lik" to 5, "dıñ" to 7, "niñ" to 7, "nıñ" to 7, "sıñ" to 7, "zhy" to 5, "zhu" to 5, "zha" to 4, "sha" to 3, "bal" to 3, "arm" to 4, "mah" to 4, "kün" to 6, "büg" to 6, "özi" to 6, "tağ" to 6),
        "hy" to mapOf("uty" to 7, "yun" to 5, "ank" to 5, "anq" to 6, "erk" to 5, "erq" to 6, "kha" to 5, "gha" to 5, "tsa" to 4, "dza" to 5, "sir" to 4, "gis" to 5, "hog" to 5, "ach" to 4, "yer" to 4, "ash" to 4, "luy" to 5, "kar" to 3, "mis" to 3, "vum" to 5, "num" to 4),
        "ka" to mapOf("tsv" to 7, "tsk" to 8, "msh" to 7, "var" to 4, "skv" to 7, "grd" to 7, "dzn" to 7, "zgh" to 7, "ghv" to 6, "khl" to 5, "ebi" to 4, "ebs" to 4, "shi" to 3, "oba" to 3, "sam" to 3, "ded" to 3, "guli" to 5, "siy" to 6, "miy" to 6),
        "el" to mapOf("oud" to 6, "oum" to 5, "oun" to 4, "izo" to 4, "azo" to 4, "evo" to 4, "ono" to 3, "aki" to 4, "iki" to 4, "oul" to 4, "tha" to 4, "psich" to 7, "kard" to 6, "agap" to 6, "nyxt" to 6, "thal" to 5, "oura" to 5, "aste" to 4, "fegg" to 6, "trag" to 5, "mous" to 5, "cham" to 4),
        "mk" to mapOf("kje" to 7, "gje" to 6, "sht" to 4, "uva" to 5, "vam" to 5, "ash" to 4, "nok" to 5, "src" to 6, "lju" to 5, "zve" to 4, "sve" to 3, "son" to 3, "pes" to 4, "den" to 3, "pat" to 3, "dus" to 4),
        "sr" to mapOf("nje" to 4, "lje" to 4, "ije" to 4, "ćemo" to 6, "ću" to 5, "đ" to 6, "ć" to 6, "svi" to 4, "zve" to 4, "sre" to 4, "lju" to 5, "vol" to 4, "src" to 5, "duš" to 5, "noć" to 5),
        "bg" to mapOf("sht" to 6, "obi" to 5, "cha" to 3, "vin" to 4, "agi" to 4, "bla" to 3, "god" to 3, "nos" to 4, "sal" to 4, "lzi" to 5, "sur" to 4, "sar" to 4, "dus" to 4, "rad" to 3),
        "uk" to mapOf("shc" to 7, "tsy" to 6, "tty" to 6, "nni" to 5, "oho" to 5, "omu" to 5, "ymy" to 6, "kok" to 5, "kha" to 4, "ser" to 3, "zav" to 5, "zhd" to 5, "svi" to 4, "mri" to 5, "pis" to 4, "zhy" to 5, "kol" to 4),
        "be" to mapOf("tsy" to 6, "cya" to 6, "mya" to 5, "zay" to 5, "syo" to 6, "dzy" to 7, "khu" to 5, "svy" to 5, "yat" to 4, "son" to 3, "voc" to 5, "zhy" to 5, "kal" to 4),
        "ru" to mapOf("lyu" to 6, "bly" to 6, "teb" to 5, "men" to 3, "ser" to 3, "dts" to 6, "vse" to 5, "egd" to 5, "zve" to 4, "ezd" to 4, "sol" to 3, "lnt" to 5, "gla" to 3, "pes" to 4, "dus" to 4, "zhi" to 4, "sly" to 5, "mec" to 4),
        "tl" to mapOf("nag" to 4, "mag" to 4, "pag" to 4, "ang" to 4, "ing" to 3, "ung" to 4, "mga" to 7, "nan" to 4, "hin" to 3, "ndi" to 4, "kai" to 4, "ila" to 3, "nga" to 5, "ayo" to 4, "mah" to 4, "pus" to 4, "liw" to 5, "lig" to 4, "tad" to 5, "pan" to 3, "bit" to 4, "lan" to 3),
        "ceb" to mapOf("gyu" to 7, "jud" to 6, "kaa" to 5, "ayo" to 4, "dil" to 4, "gug" to 6, "gma" to 5, "kas" to 4, "sing" to 4, "nga" to 4, "ano" to 3, "uns" to 5, "kan" to 3, "nim" to 4, "kal" to 4, "kah" to 4),
        "ilo" to mapOf("sia" to 5, "iak" to 5, "nge" to 5, "gem" to 5, "dag" to 5, "git" to 4, "iti" to 4, "aya" to 4, "ate" to 3, "nar" to 4, "rag" to 4, "ags" to 4, "rab" to 4, "bii" to 5, "ald" to 5, "daw" to 4, "ran" to 3),
        "hil" to mapOf("pal" to 4, "lang" to 4, "gga" to 5, "tag" to 4, "gip" to 5, "pus" to 4, "sub" to 4, "bon" to 3, "nga" to 4, "gaa" to 5, "kas" to 4, "san" to 3, "sad" to 4, "dya" to 5, "gid" to 6),
        "es" to mapOf("que" to 4, "ció" to 6, "cio" to 4, "and" to 3, "ien" to 4, "ndo" to 4, "est" to 3, "cor" to 3, "raz" to 4, "zón" to 5, "sie" to 4, "emp" to 4, "nun" to 4, "nca" to 4, "con" to 3, "par" to 3, "amo" to 4, "vid" to 3, "noc" to 4, "che" to 3, "sue" to 4, "cie" to 4),
        "pt" to mapOf("ção" to 7, "çõe" to 7, "nha" to 5, "nho" to 5, "lha" to 5, "lho" to 5, "voc" to 5, "ocê" to 6, "não" to 6, "sau" to 5, "uda" to 4, "sem" to 3, "mpr" to 4, "noi" to 4, "ite" to 3, "cor" to 3, "tud" to 4, "com" to 3, "meu" to 4),
        "fr" to mapOf("eux" to 5, "euse" to 5, "oir" to 4, "men" to 3, "ent" to 3, "tou" to 4, "jou" to 4, "urs" to 4, "jam" to 4, "mai" to 3, "amo" to 4, "mou" to 4, "coe" to 6, "œur" to 7, "nui" to 4, "uit" to 3, "ave" to 3, "vec" to 4, "dan" to 3, "ans" to 3, "lum" to 4),
        "it" to mapOf("zio" to 5, "one" to 3, "iam" to 5, "amo" to 4, "gli" to 5, "zza" to 5, "zzo" to 5, "che" to 4, "per" to 3, "ché" to 5, "sem" to 3, "mpr" to 4, "not" to 4, "tte" to 4, "cuo" to 5, "ore" to 3, "vog" to 5, "glio" to 6, "tut" to 4, "tto" to 4),
        "de" to mapOf("sch" to 5, "ich" to 5, "nic" to 4, "cht" to 5, "ung" to 4, "kei" to 5, "eit" to 4, "lic" to 4, "lie" to 4, "ebe" to 4, "her" to 3, "erz" to 5, "nac" to 4, "ach" to 4, "imm" to 4, "mme" to 3, "all" to 3, "lle" to 3, "wel" to 4, "elt" to 4),
        "nl" to mapOf("ij" to 4, "ijk" to 6, "hei" to 5, "eid" to 4, "nie" to 4, "iet" to 4, "alt" to 4, "tij" to 5, "noo" to 5, "oit" to 5, "lie" to 4, "efd" to 6, "har" to 3, "art" to 3, "nac" to 4, "dro" to 4, "oom" to 4, "zon" to 4, "nde" to 3),
        "sv" to mapOf("jag" to 5, "och" to 5, "int" to 4, "nte" to 4, "dig" to 5, "mig" to 5, "hjä" to 7, "jär" to 6, "kär" to 6, "lek" to 4, "all" to 3, "tid" to 4, "ald" to 4, "rig" to 4, "nat" to 3, "att" to 3),
        "pl" to mapOf("prz" to 6, "szc" to 6, "cz" to 4, "sz" to 4, "rz" to 4, "dzi" to 5, "cie" to 4, "nie" to 4, "jes" to 4, "est" to 3, "ser" to 3, "rce" to 5, "mił" to 6, "łoś" to 6, "noc" to 4, "dzie" to 5, "wsz" to 5),
        "tr" to mapOf("yor" to 6, "oru" to 5, "rum" to 4, "sin" to 3, "sın" to 5, "lar" to 3, "ler" to 3, "ğım" to 7, "ğim" to 7, "kal" to 3, "alp" to 4, "gec" to 4, "ece" to 4, "gün" to 5, "hiç" to 6, "aşk" to 6, "sev" to 4, "evi" to 4),
        "vi" to mapOf("anh" to 5, "yêu" to 7, "yeu" to 5, "thư" to 7, "ươn" to 7, "nhớ" to 7, "nho" to 4, "khô" to 7, "ông" to 6, "ngư" to 6, "ười" to 7, "trá" to 6, "tim" to 4, "đêm" to 6, "ngà" to 6),
        "id" to mapOf("men" to 3, "eng" to 4, "eny" to 5, "ber" to 4, "ter" to 4, "kan" to 3, "nya" to 5, "aku" to 5, "kam" to 4, "amu" to 4, "cin" to 4, "nta" to 4, "hat" to 3, "ati" to 3, "tid" to 4, "dak" to 4, "jan" to 3, "nga" to 4, "sel" to 3, "lal" to 4, "mal" to 3, "rin" to 4, "ndu" to 4),
        "sw" to mapOf("mim" to 5, "imi" to 4, "wew" to 6, "ewe" to 4, "sis" to 4, "isi" to 4, "moy" to 5, "oyo" to 5, "upe" to 5, "pen" to 4, "end" to 4, "ndo" to 4, "usi" to 4, "sik" to 4, "iku" to 4, "dai" to 4, "ima" to 3, "nak" to 4, "kup" to 4),
        "sq" to mapOf("dëg" to 6, "gjo" to 5, "jon" to 4, "ush" to 5, "sht" to 4, "muz" to 4, "zik" to 4, "kër" to 6, "rce" to 4, "zem" to 5, "emë" to 6, "das" to 4, "shu" to 4, "uri" to 3, "gji" to 5, "ith" to 4, "ënd" to 6, "dri" to 4, "shp" to 5),
        "ko" to mapOf("sar" to 4, "ara" to 4, "ran" to 4, "ang" to 4, "ngh" to 5, "hae" to 5, "neo" to 6, "eor" to 5, "reu" to 5, "eul" to 5, "nae" to 5, "aeg" to 5, "geu" to 5, "eud" to 5, "dae" to 5, "jig" to 5, "ige" to 4, "eum" to 5, "bog" to 4, "sip" to 4, "peo" to 5, "gwa" to 5, "wae" to 5, "enc" to 4, "cha" to 3, "han" to 3, "yeo" to 5, "eog" to 5, "jeo" to 5, "mae" to 5, "aeu" to 5, "joh" to 5, "oha" to 4, "bye" to 4, "eol" to 4),
        "ja" to mapOf("kim" to 5, "bok" to 5, "oku" to 4, "wat" to 4, "kok" to 4, "dai" to 4, "suk" to 4, "uki" to 4, "rig" to 4, "gat" to 4, "tou" to 4, "sek" to 4, "kai" to 4, "yum" to 5, "ume" to 4, "kaz" to 4, "aze" to 4, "hik" to 4, "zut" to 5, "tto" to 4, "dak" to 4, "kot" to 4, "its" to 4, "tsu" to 6, "umo" to 4, "mid" to 4, "ega" to 4, "gao" to 4, "desu" to 7, "masu" to 7, "nai" to 4),
        "zh-CN" to mapOf("wom" to 5, "ome" to 4, "men" to 3, "nim" to 5, "ime" to 4, "ain" to 4, "ini" to 4, "xia" to 5, "ian" to 4, "ang" to 3, "shu" to 4, "huo" to 4, "zhe" to 5, "heg" to 5, "ege" to 4, "nag" to 4, "age" to 3, "mei" to 4, "eiy" to 5, "iyo" to 4, "you" to 3, "key" to 4, "eyi" to 4, "zen" to 5, "enm" to 5, "nme" to 4, "wei" to 4, "eis" to 4, "ish" to 3, "she" to 3, "hen" to 3, "men" to 3, "meng" to 5, "shij" to 5, "jie" to 4, "suo" to 4, "uoy" to 5, "oyi" to 4, "yin" to 4, "inw" to 5, "nwe" to 4, "dan" to 3, "ans" to 3, "nsh" to 4, "shi" to 3),
        "ar" to mapOf("hab" to 5, "abi" to 4, "bib" to 5, "ibi" to 5, "ibt" to 6, "qal" to 6, "alb" to 5, "lbi" to 5, "bah" to 5, "ahe" to 5, "heb" to 5, "eba" to 4, "bak" to 4, "qam" to 6, "ama" to 3, "mar" to 3, "sha" to 3, "ham" to 3, "ams" to 4, "rou" to 4, "ouh" to 5, "uhi" to 4, "omr" to 5, "mri" to 4, "hay" to 4, "aya" to 4, "yat" to 4, "ati" to 3, "yal" to 4, "all" to 3, "lla" to 4, "wal" to 4, "lah" to 4, "dun" to 4, "uny" to 5, "nya" to 4),
        "hi" to mapOf("pya" to 6, "yaa" to 5, "aar" to 4, "ish" to 4, "shq" to 7, "moh" to 4, "oha" to 4, "hab" to 4, "abb" to 4, "bba" to 4, "bat" to 3, "raa" to 4, "aat" to 4, "zin" to 5, "ind" to 4, "nda" to 4, "dag" to 4, "agi" to 4, "sap" to 4, "apn" to 5, "pna" to 4, "dun" to 4, "uni" to 4, "niy" to 4, "iya" to 4, "hoo" to 5, "oon" to 5, "hai" to 4, "ain" to 4, "mer" to 4, "era" to 3, "eri" to 3, "ter" to 3)
    )

    fun scoreNgrams(lang: String, rawTokens: List<String>, normTokens: List<String>): Int {
        val weights = trigramWeights[lang] ?: return 0
        var total = 0
        val seen = HashSet<String>()
        for (tok in rawTokens) {
            if (tok.length < 3) continue
            for (i in 0..tok.length - 3) {
                val tri = tok.substring(i, i + 3)
                val w = weights[tri]
                if (w != null && seen.add("r:$tri")) {
                    total += w
                }
            }
        }
        for (tok in normTokens) {
            if (tok.length < 3) continue
            for (i in 0..tok.length - 3) {
                val tri = tok.substring(i, i + 3)
                val w = weights[tri]
                if (w != null && seen.add("n:$tri")) {
                    total += (w - 1).coerceAtLeast(1)
                }
            }
        }
        return total.coerceAtMost(18)
    }
}

/**
 * Context-Aware Syllabic & Phonological Native Script Restorer:
 * Restores Romanized Korean (Hangul syllable assembly), Japanese (Kana + lyric Kanji),
 * Mandarin (Pinyin -> Hanzi), Greeklish (with word-final sigma ς), Kazakh 2021 Latin,
 * Armenian (Eastern/Western), Georgian (ejective-aware), Slavic Cyrillic (with soft signs),
 * Arabizi/Arabic, Hebrew, and Hinglish into authentic native scripts offline or before translation.
 */
private object ContextualScriptRestorer {

    private val koreanLyricLexicon: Map<String, String> = mapOf(
        "sarang" to "사랑", "saranghae" to "사랑해", "saranghaeyo" to "사랑해요",
        "saranghanda" to "사랑한다", "neoreul" to "너를", "nareul" to "나를",
        "naega" to "내가", "neoga" to "네가", "naneun" to "나는", "neoneun" to "너는",
        "uri" to "우리", "urineun" to "우리는", "geudae" to "그대", "geudaereul" to "그대를",
        "jigeum" to "지금", "yeongwonhi" to "영원히", "hamkke" to "함께",
        "bogo" to "보고", "sipeo" to "싶어", "bogosipeo" to "보고 싶어",
        "gwaenchana" to "괜찮아", "hajima" to "하지마", "gajima" to "가지마",
        "gomawo" to "고마워", "gamsahamnida" to "감사합니다", "mianhae" to "미안해",
        "haengbokhae" to "행복해", "gieokhae" to "기억해", "ijeul" to "잊을",
        "nunmul" to "눈물", "maeum" to "마음", "gaseum" to "가슴",
        "byeol" to "별", "byeoldeul" to "별들", "kkum" to "꿈", "kkumeul" to "꿈을",
        "bam" to "밤", "i" to "이", "bame" to "밤에", "oneul" to "오늘", "naeil" to "내일",
        "bit" to "빛", "bichi" to "빛이", "eodum" to "어둠", "segye" to "세계", "sesang" to "세상",
        "haru" to "하루", "sigan" to "시간", "modeun" to "모든", "geurae" to "그래",
        "johahae" to "좋아해", "michyeo" to "미쳐", "yeogi" to "여기", "jeogi" to "저기",
        "eodiseo" to "어디서", "wae" to "왜", "eonjena" to "언제나", "dasin" to "다신",
        "dasi" to "다시", "son" to "손", "soneul" to "손을", "jaba" to "잡아",
        "norae" to "노래", "moksori" to "목소리", "baram" to "바람", "haneul" to "하늘",
        "bada" to "바다", "kkot" to "꽃", "bom" to "봄", "yeoreum" to "여름",
        "gaeul" to "가을", "gyeoul" to "겨울", "jeulgeoum" to "즐거움", "huimang" to "희망"
    )

    private val japaneseLyricLexicon: Map<String, String> = mapOf(
        "aishiteru" to "愛してる", "ai" to "愛", "koi" to "恋", "kokoro" to "心",
        "hikari" to "光", "mirai" to "未来", "yume" to "夢", "namida" to "涙",
        "sekai" to "世界", "sora" to "空", "kaze" to "風", "hoshi" to "星",
        "tsuki" to "月", "hana" to "花", "umi" to "海", "ame" to "雨", "yuki" to "雪",
        "kimi" to "君", "boku" to "僕", "watashi" to "私", "anata" to "あなた",
        "bokura" to "僕ら", "kimitachi" to "君たち", "futari" to "二人", "hitori" to "一人",
        "arigatou" to "ありがとう", "sayonara" to "さよなら", "gomen" to "ごめん",
        "daisuki" to "大好き", "suki" to "好き", "zutto" to "ずっと", "itsumo" to "いつも",
        "ashita" to "明日", "kinou" to "昨日", "kyou" to "今日", "ima" to "今",
        "eien" to "永遠", "kiseki" to "奇跡", "unmei" to "運命", "yakusoku" to "約束",
        "egao" to "笑顔", "koe" to "声", "uta" to "歌", "oto" to "音", "yoru" to "夜",
        "asa" to "朝", "taiyou" to "太陽", "kibou" to "希望", "yorokobi" to "喜び",
        "yuuki" to "勇気", "tsubasa" to "翼", "natsu" to "夏", "haru" to "春",
        "aki" to "秋", "fuyu" to "冬", "sakura" to "桜", "dake" to "だけ",
        "koto" to "こと", "nani" to "何", "nande" to "なんで", "doushite" to "どうして",
        "dakara" to "だから", "kedo" to "けど", "shinjite" to "信じて", "hashire" to "走れ"
    )

    private val chineseLyricLexicon: Map<String, String> = mapOf(
        "wo" to "我", "ni" to "你", "ta" to "他", "women" to "我们", "nimen" to "你们",
        "tamen" to "他们", "ai" to "爱", "aini" to "爱你", "xiang" to "想", "xiangni" to "想你",
        "xin" to "心", "meng" to "梦", "mengxiang" to "梦想", "xiwang" to "希望",
        "yangguang" to "阳光", "xiyue" to "喜悦", "xingxing" to "星星", "yueliang" to "月亮",
        "shijie" to "世界", "yongyuan" to "永远", "huiyi" to "回忆", "yanlei" to "眼泪",
        "weixiao" to "微笑", "xingfu" to "幸福", "kuaile" to "快乐", "tiankong" to "天空",
        "haiyang" to "海洋", "feng" to "风", "yu" to "雨", "xue" to "雪", "hua" to "花",
        "shijian" to "时间", "rensheng" to "人生", "shengming" to "生命", "ziyou" to "自由",
        "yongqi" to "勇气", "qiji" to "奇迹", "mingyun" to "命运", "chengnuo" to "承诺",
        "meiyou" to "没有", "keyi" to "可以", "weishenme" to "为什么", "zenme" to "怎么",
        "zhege" to "这个", "nage" to "那个", "suoyi" to "所以", "yinwei" to "因为",
        "danshi" to "但是", "ruguo" to "如果", "yiqi" to "一起", "gudan" to "孤单",
        "jimo" to "寂寞", "wenrou" to "温柔", "meili" to "美丽", "guangmang" to "光芒",
        "heiye" to "黑夜", "baitian" to "白天", "mingtian" to "明天", "zuotian" to "昨天",
        "jintian" to "今天", "xianzai" to "现在", "ge" to "歌", "shengyin" to "声音"
    )

    private val chineseSyllableMap: Map<String, String> = mapOf(
        "a" to "啊", "ai" to "爱", "an" to "安", "ang" to "昂", "ao" to "奥",
        "ba" to "吧", "bai" to "白", "ban" to "半", "bang" to "帮", "bao" to "抱",
        "bei" to "悲", "ben" to "本", "beng" to "梦", "bi" to "比", "bian" to "变",
        "biao" to "表", "bie" to "别", "bin" to "滨", "bing" to "冰", "bo" to "波",
        "bu" to "不", "cai" to "彩", "can" to "灿", "cang" to "藏", "cao" to "草",
        "ce" to "侧", "ceng" to "曾", "cha" to "茶", "chai" to "拆", "chan" to "蝉",
        "chang" to "唱", "chao" to "潮", "che" to "车", "chen" to "尘", "cheng" to "城",
        "chi" to "痴", "chong" to "冲", "chou" to "愁", "chu" to "初", "chuan" to "穿",
        "chuang" to "窗", "chui" to "吹", "chun" to "春", "ci" to "此", "cong" to "从",
        "cuo" to "错", "da" to "大", "dai" to "带", "dan" to "但", "dang" to "当",
        "dao" to "道", "de" to "的", "deng" to "等", "di" to "地", "dian" to "点",
        "diao" to "掉", "die" to "蝶", "ding" to "定", "dong" to "懂", "dou" to "都",
        "du" to "独", "duan" to "断", "dui" to "对", "duo" to "多", "e" to "恶",
        "en" to "恩", "er" to "而", "fa" to "发", "fan" to "繁", "fang" to "放",
        "fei" to "飞", "fen" to "分", "feng" to "风", "fo" to "佛", "fou" to "否",
        "fu" to "浮", "gai" to "该", "gan" to "感", "gang" to "刚", "gao" to "高",
        "ge" to "歌", "gei" to "给", "gen" to "跟", "geng" to "更", "gong" to "共",
        "gou" to "够", "gu" to "孤", "gua" to "挂", "guai" to "怪", "guan" to "光",
        "guang" to "光", "gui" to "归", "guo" to "过", "hai" to "海", "han" to "寒",
        "hang" to "航", "hao" to "好", "he" to "和", "hei" to "黑", "hen" to "很",
        "hong" to "红", "hou" to "后", "hu" to "呼", "hua" to "花", "huai" to "怀",
        "huan" to "欢", "huang" to "荒", "hui" to "回", "hun" to "魂", "huo" to "火",
        "ji" to "记", "jia" to "家", "jian" to "见", "jiang" to "将", "jiao" to "交",
        "jie" to "界", "jin" to "今", "jing" to "静", "jiu" to "就", "ju" to "聚",
        "juan" to "眷", "jue" to "觉", "jun" to "君", "kai" to "开", "kan" to "看",
        "kang" to "抗", "kao" to "靠", "ke" to "可", "ken" to "肯", "kong" to "空",
        "kou" to "口", "ku" to "哭", "kuai" to "快", "kuan" to "宽", "kuang" to "狂",
        "kui" to "亏", "kun" to "困", "kuo" to "阔", "la" to "啦", "lai" to "来",
        "lan" to "蓝", "lang" to "浪", "lao" to "老", "le" to "了", "lei" to "泪",
        "leng" to "冷", "li" to "离", "lian" to "恋", "liang" to "亮", "liao" to "聊",
        "lie" to "烈", "lin" to "林", "ling" to "灵", "liu" to "流", "long" to "龙",
        "lou" to "楼", "lu" to "路", "luan" to "乱", "lun" to "轮", "luo" to "落",
        "lv" to "绿", "ma" to "吗", "mai" to "埋", "man" to "慢", "mang" to "茫",
        "mao" to "猫", "me" to "么", "mei" to "美", "men" to "们", "meng" to "梦",
        "mi" to "迷", "mian" to "面", "miao" to "秒", "mie" to "灭", "min" to "民",
        "ming" to "明", "mo" to "寞", "mou" to "某", "mu" to "目", "na" to "那",
        "nai" to "耐", "nan" to "难", "nao" to "闹", "ne" to "呢", "nei" to "内",
        "neng" to "能", "ni" to "你", "nian" to "念", "niang" to "娘", "niao" to "鸟",
        "nin" to "您", "ning" to "宁", "niu" to "牛", "nong" to "浓", "nu" to "怒",
        "nuan" to "暖", "nuo" to "诺", "nv" to "女", "ou" to "偶", "pa" to "怕",
        "pai" to "拍", "pan" to "盼", "pang" to "旁", "pao" to "跑", "pei" to "陪",
        "peng" to "碰", "pi" to "披", "pian" to "片", "piao" to "飘", "pin" to "拼",
        "ping" to "平", "po" to "破", "pu" to "扑", "qi" to "起", "qia" to "恰",
        "qian" to "千", "qiang" to "强", "qiao" to "悄", "qie" to "切", "qin" to "亲",
        "qing" to "情", "qiong" to "穷", "qiu" to "秋", "qu" to "去", "quan" to "全",
        "que" to "却", "qun" to "群", "ran" to "燃", "rang" to "让", "rao" to "绕",
        "re" to "热", "ren" to "人", "reng" to "仍", "ri" to "日", "rong" to "融",
        "rou" to "柔", "ru" to "如", "ruan" to "软", "rui" to "瑞", "run" to "润",
        "ruo" to "若", "sa" to "洒", "sai" to "赛", "san" to "散", "sang" to "桑",
        "sao" to "扫", "se" to "色", "sen" to "森", "sha" to "沙", "shai" to "晒",
        "shan" to "山", "shang" to "伤", "shao" to "少", "she" to "舍", "shei" to "谁",
        "shen" to "深", "sheng" to "声", "shi" to "是", "shou" to "手", "shu" to "书",
        "shuang" to "双", "shui" to "谁", "shun" to "瞬", "shuo" to "说", "si" to "思",
        "song" to "送", "sou" to "搜", "su" to "诉", "suan" to "酸", "sui" to "碎",
        "sun" to "损", "suo" to "所", "ta" to "他", "tai" to "太", "tan" to "叹",
        "tang" to "躺", "tao" to "逃", "te" to "特", "teng" to "疼", "ti" to "体",
        "tian" to "天", "tiao" to "跳", "tie" to "贴", "ting" to "听", "tong" to "痛",
        "tou" to "偷", "tu" to "图", "tuan" to "团", "tui" to "退", "tun" to "吞",
        "tuo" to "脱", "wa" to "哇", "wai" to "外", "wan" to "晚", "wang" to "忘",
        "wei" to "为", "wen" to "问", "weng" to "嗡", "wo" to "我", "wu" to "无",
        "xi" to "惜", "xia" to "夏", "xian" to "现", "xiang" to "想", "xiao" to "笑",
        "xie" to "写", "xin" to "心", "xing" to "星", "xiong" to "胸", "xiu" to "休",
        "xu" to "许", "xuan" to "选", "xue" to "雪", "xun" to "寻", "ya" to "呀",
        "yan" to "眼", "yang" to "阳", "yao" to "要", "ye" to "夜", "yi" to "一",
        "yin" to "音", "ying" to "影", "yong" to "永", "you" to "有", "yu" to "雨",
        "yuan" to "远", "yue" to "月", "yun" to "云", "zai" to "在", "zan" to "赞",
        "zao" to "早", "ze" to "择", "zei" to "贼", "zen" to "怎", "zeng" to "增",
        "zha" to "扎", "zhai" to "摘", "zhan" to "站", "zhang" to "张", "zhao" to "照",
        "zhe" to "这", "zhen" to "真", "zheng" to "正", "zhi" to "只", "zhong" to "终",
        "zhou" to "舟", "zhu" to "住", "zhua" to "抓", "zhuan" to "转", "zhuang" to "装",
        "zhui" to "追", "zhun" to "准", "zhuo" to "着", "zi" to "字", "zong" to "总",
        "zou" to "走", "zu" to "足", "zuan" to "钻", "zui" to "最", "zun" to "尊",
        "zuo" to "做"
    )

    private val greekLyricLexicon: Map<String, String> = mapOf(
        "agapi" to "αγάπη", "agaph" to "αγάπη", "sagapo" to "σ' αγαπώ",
        "kardia" to "καρδιά", "nyxta" to "νύχτα", "nichta" to "νύχτα", "nyhta" to "νύχτα",
        "panta" to "πάντα", "pantote" to "πάντοτε", "twra" to "τώρα", "tora" to "τώρα",
        "einai" to "είναι", "ine" to "είναι", "poso" to "πόσο", "ksero" to "ξέρω",
        "xero" to "ξέρω", "psichi" to "ψυχή", "psihi" to "ψυχή", "thalassa" to "θάλασσα",
        "egw" to "εγώ", "ego" to "εγώ", "eimai" to "είμαι", "ime" to "είμαι",
        "polla" to "πολλά", "fovos" to "φόβος", "afise" to "άφησε", "oneirefto" to "ονειρευτώ",
        "oneiro" to "όνειρο", "oniro" to "όνειρο", "onira" to "όνειρα", "dromos" to "δρόμος",
        "diarkos" to "διαρκώς", "irthe" to "ήρθε", "ora" to "ώρα", "diki" to "δική",
        "mou" to "μου", "sou" to "σου", "mas" to "μας", "sas" to "σας", "tous" to "τους",
        "foni" to "φωνή", "ena" to "ένα", "echo" to "έχω", "eho" to "έχω",
        "dynami" to "δύναμη", "dinami" to "δύναμη", "fos" to "φως", "tha" to "θα",
        "tragoudo" to "τραγουδώ", "tragoudw" to "τραγουδώ", "mousiki" to "μουσική",
        "mousikh" to "μουσική", "ke" to "και", "kai" to "και", "choro" to "χορό",
        "horo" to "χορό", "chorevo" to "χορεύω", "gelo" to "γελώ", "gelw" to "γελώ",
        "zoi" to "ζωή", "zwh" to "ζωή", "chamogela" to "χαμογέλα", "hamogela" to "χαμογέλα",
        "kano" to "κάνω", "kanw" to "κάνω", "trela" to "τρέλα", "trelos" to "τρελός",
        "matia" to "μάτια", "asteria" to "αστέρια", "asteri" to "αστέρι",
        "ourano" to "ουρανό", "ouranos" to "ουρανός", "ilios" to "ήλιος", "hlios" to "ήλιος",
        "feggari" to "φεγγάρι", "fengari" to "φεγγάρι", "mesa" to "μέσα", "exo" to "έξω",
        "giati" to "γιατί", "otan" to "όταν", "pou" to "πού", "pote" to "ποτέ",
        "tipota" to "τίποτα", "ola" to "όλα", "oli" to "όλοι", "olos" to "όλος",
        "monos" to "μόνος", "moni" to "μόνη", "mazi" to "μαζί", "fili" to "φιλί",
        "filia" to "φιλία", "elpida" to "ελπίδα", "xana" to "ξανά", "ksana" to "ξανά",
        "pali" to "πάλι", "simera" to "σήμερα", "avrio" to "αύριο", "kosmos" to "κόσμος",
        "kosmo" to "κόσμο", "tragoudi" to "τραγούδι", "rythmos" to "ρυθμός",
        "peto" to "πετώ", "psila" to "ψηλά", "makria" to "μακριά", "konta" to "κοντά"
    )

    private val kazakhLyricLexicon: Map<String, String> = mapOf(
        "qayta" to "қайта", "oralmas" to "оралмас", "balaliq" to "балалық", "balalyq" to "балалық",
        "shagyn" to "шағың", "anashynnyn" to "анашыңның", "zhyluyn" to "жылуын", "jyluyn" to "жылуын",
        "umytpadyn" to "ұмытпадың", "ar" to "әр", "kunin" to "күнің", "bugindey" to "бүгіндей",
        "bolsyn" to "болсын", "qashan" to "қашан", "shuaqqa" to "шуаққа", "toly" to "толы",
        "kezderin" to "кездерің", "esinde" to "есіңде", "qalgan" to "қалған",
        "tagdyryn" to "тағдырың", "ozine" to "өзіңе", "sen" to "сен", "sender" to "сендер",
        "zhurek" to "жүрек", "jurek" to "жүрек", "zhuregim" to "жүрегім", "juregim" to "жүрегім",
        "arman" to "арман", "armanym" to "арманым", "alem" to "әлем", "alemdi" to "әлемді",
        "mahabbat" to "махаббат", "suyemin" to "сүйемін", "suiemin" to "сүйемін",
        "zhuldyz" to "жұлдыз", "juldyz" to "жұлдыз", "aspan" to "аспан", "omirim" to "өмірім",
        "bakytty" to "бақытты", "bakyt" to "бақыт", "zhanym" to "жаным", "janym" to "жаным",
        "mening" to "менің", "sening" to "сенің", "bolady" to "болады", "bolsa" to "болса",
        "kerek" to "керек", "zhok" to "жоқ", "zhoq" to "жоқ", "birge" to "бірге",
        "alga" to "алға", "zharqyn" to "жарқын", "zharyq" to "жарық", "qazaq" to "қазақ",
        "dostarym" to "достарым", "erkin" to "еркін", "qanat" to "қанат", "samga" to "самға"
    )

    private val slavicLyricLexicon: Map<String, Map<String, String>> = mapOf(
        "ru" to mapOf(
            "lyublyu" to "люблю", "tebya" to "тебя", "menya" to "меня", "serdtse" to "сердце",
            "vsegda" to "всегда", "nikogda" to "никогда", "zvezdy" to "звёзды", "gorod" to "город",
            "svet" to "свет", "tvoya" to "твоя", "zdes" to "здесь", "kogda" to "когда",
            "pochemu" to "почему", "spasibo" to "спасибо", "privet" to "привет", "proshchai" to "прощай",
            "noch" to "ночь", "den" to "день", "solntse" to "солнце", "nebo" to "небо",
            "glaza" to "глаза", "pesnya" to "песня", "dusha" to "душа", "zhizn" to "жизнь",
            "lyubov" to "любовь", "vmeste" to "месте", "ostansya" to "останься", "vernis" to "вернись",
            "slyozy" to "слёзы", "mechta" to "мечта", "golos" to "голос", "put" to "путь",
            "ruki" to "руки", "mir" to "мир", "eto" to "это", "chto" to "что", "kak" to "как",
            "tolko" to "только", "schastye" to "счастье", "veter" to "ветер", "more" to "море"
        ),
        "uk" to mapOf(
            "kokhayu" to "кохаю", "kohayu" to "кохаю", "tebe" to "тебе", "sertse" to "серце",
            "serce" to "серце", "zavzhdy" to "завжди", "nikoly" to "ніколи", "zori" to "зорі",
            "misto" to "місто", "svitlo" to "світло", "tvoya" to "твоя", "koly" to "коли",
            "chomu" to "чому", "dyakuyu" to "дякую", "shcho" to "що", "mriya" to "мрія",
            "mriyi" to "мрії", "sontse" to "сонце", "nebo" to "небо", "ochi" to "очі",
            "pisnya" to "пісня", "pisnia" to "пісня", "nich" to "ніч", "den" to "день",
            "razom" to "разом", "lyubov" to "любов", "dusha" to "душа", "slozy" to "сльози",
            "zhyttya" to "життя", "zhyttia" to "життя", "svit" to "світ", "ukrayina" to "Україна",
            "holos" to "голос", "shlyakh" to "шлях", "ruky" to "руки", "kolyskova" to "колискова",
            "minoru" to "мінору", "vsi" to "всі", "vtomylys" to "втомились", "prosto" to "просто",
            "moho" to "мого", "tvoho" to "твого", "vid" to "від", "yak" to "як", "tilky" to "тільки"
        ),
        "be" to mapOf(
            "kakhayu" to "кахаю", "kahayu" to "кахаю", "cyabe" to "цябе", "tsyabe" to "цябе",
            "myane" to "мяне", "zaysyody" to "заўсёды", "nikoli" to "ніколі", "zorki" to "зоркі",
            "horad" to "горад", "svyatlo" to "святло", "tvaya" to "твая", "chamu" to "чаму",
            "dzyakuy" to "дзякуй", "shto" to "што", "sontsa" to "сонца", "razam" to "разам",
            "pesnya" to "песня", "noch" to "ноч", "dzen" to "дзень", "neba" to "неба",
            "vochy" to "вочы", "dusha" to "душа", "zhytsyo" to "жыццё", "zhyccyo" to "жыццё",
            "svet" to "свет", "belarus" to "Беларусь", "holas" to "голас", "kalyskanka" to "калыханка"
        ),
        "mk" to mapOf(
            "sakam" to "сакам", "tebe" to "тебе", "srce" to "срце", "srceto" to "срцето",
            "ljubov" to "љубов", "ljubovta" to "љубовта", "nokj" to "ноќ", "nokjta" to "ноќта",
            "sekogash" to "секогаш", "nikogash" to "никогаш", "zvezdi" to "ѕвезди", "svetlina" to "светлина",
            "tvoja" to "твоја", "tvoj" to "твој", "tvoeto" to "твоето", "moeto" to "моето",
            "tuka" to "тука", "koga" to "кога", "zoshto" to "зошто", "blagodaram" to "благодарам",
            "shto" to "што", "zhivot" to "живот", "zhivotot" to "животот", "son" to "сон",
            "sonuvam" to "сонувам", "sonce" to "сонце", "nebo" to "небо", "neboto" to "небото",
            "ochi" to "очи", "ochite" to "очите", "pesna" to "песна", "peam" to "пеам",
            "zaedno" to "заедно", "samo" to "само", "nema" to "нема", "ima" to "има",
            "znam" to "знам", "radost" to "радост", "dusha" to "душа", "kje" to "ќе",
            "megju" to "меѓу", "site" to "сите", "stari" to "стари", "memoari" to "мемоари",
            "dnevnik" to "дневник", "pishuvam" to "пишувам", "malechka" to "малечка"
        ),
        "sr" to mapOf(
            "volim" to "волим", "tebe" to "тебе", "srce" to "срце", "ljubav" to "љубав",
            "uvek" to "увек", "nikad" to "никад", "nikada" to "никада", "zvezde" to "звезде",
            "svetlo" to "светло", "tvoja" to "твоја", "tvoj" to "твој", "moja" to "моја",
            "moje" to "моје", "ovde" to "овде", "kada" to "када", "zasto" to "зашто",
            "hvala" to "хвала", "kako" to "како", "zivot" to "живот", "nema" to "нема",
            "zajedno" to "заједно", "noc" to "ноћ", "noci" to "ноћи", "dan" to "дан",
            "san" to "сан", "sanjam" to "сањам", "sunce" to "сунце", "nebo" to "небо",
            "oci" to "очи", "pesma" to "песма", "pevam" to "певам", "cekam" to "чекам",
            "dodji" to "дођи", "ostani" to "остани", "vrati" to "врати", "gde" to "где",
            "sada" to "сада", "sutra" to "сутра", "samo" to "само", "znam" to "знам",
            "necu" to "нећу", "hocu" to "хоћу", "dusa" to "душа", "suze" to "сузе",
            "sreca" to "срећа", "muzika" to "музика", "spaja" to "спаја", "jedan" to "један",
            "svijet" to "свијет", "jedna" to "једна", "pjesma" to "пјесма"
        ),
        "bg" to mapOf(
            "obicham" to "обичам", "sartse" to "сърце", "surce" to "сърце", "nosht" to "нощ",
            "vinagi" to "винаги", "nikoga" to "никога", "zvezdi" to "звезди", "svetlina" to "светлина",
            "tvoya" to "твоя", "kogato" to "когато", "zashto" to "защо", "blagodarya" to "благодаря",
            "kakvo" to "какво", "mechta" to "мечта", "zhivot" to "живот", "lyubov" to "любов",
            "slance" to "слънце", "nebe" to "небе", "ochi" to "очи", "pesen" to "песен",
            "peya" to "пея", "chakam" to "чакам", "ostani" to "остани", "varni" to "върни",
            "kade" to "къде", "sega" to "сега", "utre" to "утре", "zaedno" to "заедно",
            "samo" to "само", "nyama" to "няма", "znam" to "знам", "dusha" to "душа",
            "salzi" to "сълзи", "radost" to "радост", "shte" to "ще"
        )
    )

    private val armenianLyricLexicon: Map<String, String> = mapOf(
        "sirts" to "սիրտս", "sirty" to "սիրտը", "sirum" to "սիրում", "sirel" to "սիրել",
        "sirelis" to "սիրելիս", "sirov" to "սիրով", "menq" to "մենք", "menk" to "մենք",
        "duq" to "դուք", "nranq" to "նրանք", "qez" to "քեզ", "kez" to "քեզ", "indz" to "ինձ",
        "dzez" to "ձեզ", "irar" to "իրար", "kianq" to "կյանք", "kyanq" to "կյանք",
        "kyank" to "կյանք", "kyanqs" to "կյանքս", "luys" to "լույս", "luysy" to "լույսը",
        "gisher" to "գիշեր", "arev" to "արև", "ashxarh" to "աշխարհ", "ashkharh" to "աշխարհ",
        "chka" to "չկա", "chkar" to "չկար", "chuni" to "չունի", "hogi" to "հոգի",
        "hogis" to "հոգիս", "achqer" to "աչքեր", "achker" to "աչքեր", "yeraz" to "երազ",
        "misht" to "միշտ", "inchu" to "ինչու", "barev" to "բարև", "gnum" to "գնում",
        "uzum" to "ուզում", "karot" to "կարոտ", "hayastan" to "Հայաստան", "qami" to "քամի",
        "tkhur" to "տխուր", "urakh" to "ուրախ", "miayn" to "միայն", "astgh" to "աստղ",
        "ari" to "արի", "het" to "հետ", "khaganq" to "խաղանք", "khagank" to "խաղանք",
        "mer" to "մեր", "tanq" to "տանք", "tank" to "տանք", "pahmtotsi" to "պահմտոցի",
        "taknvum" to "թաքնվում", "em" to "եմ", "es" to "ես", "qo" to "քո", "ko" to "քո",
        "mi" to "մի", "bakir" to "փակիր", "batsir" to "բացիր", "lusiny" to "լուսինը",
        "urakhutyun" to "ուրախություն", "ser" to "սեր", "huys" to "հույս"
    )

    private val georgianLyricLexicon: Map<String, String> = mapOf(
        "chven" to "ჩვენ", "tkven" to "თქვენ", "isini" to "ისინი", "guli" to "გული",
        "gulis" to "გულის", "gulshi" to "გულში", "siyvaruli" to "სიყვარული",
        "miyvarxar" to "მიყვარხარ", "miyvarhar" to "მიყვარხარ", "miyvarkhar" to "მიყვარხარ",
        "ghame" to "ღამე", "dghe" to "დღე", "dghes" to "დღეს", "zghva" to "ზღვა",
        "varskvlavi" to "ვარსკვლავი", "varskvlavebs" to "ვარსკვლავებს", "rotsa" to "როცა",
        "chemi" to "ჩემი", "sheni" to "შენი", "shenta" to "შენთან", "shenshi" to "შენში",
        "chveni" to "ჩვენი", "tvali" to "თვალი", "tvalebi" to "თვალები", "simgera" to "სიმღერა",
        "simghera" to "სიმღერა", "tsvima" to "წვიმა", "ocneba" to "ოცნება", "otsneba" to "ოცნება",
        "kvela" to "ყველა", "yvela" to "ყველა", "aravin" to "არავინ", "rogor" to "როგორ",
        "ratom" to "რატომ", "minda" to "მინდა", "vitsi" to "ვიცი", "kidev" to "კიდევ",
        "akhla" to "ახლა", "usmen" to "უსმენ", "khedav" to "ხედავ", "maghla" to "მაღლა",
        "sinatlit" to "სინათლით", "sinatle" to "სინათლე", "sikharuli" to "სიხარული",
        "imedi" to "იმედი", "savse" to "სავსე", "tsas" to "ცას", "samqaro" to "სამყარო",
        "gmiri" to "გმირი", "khar" to "ხარ", "amitom" to "ამიტომ", "khmas" to "ხმას",
        "usasrulod" to "უსასრულოდ", "grdznobit" to "გრძნობით", "dedamitsis" to "დედამიწის",
        "dro" to "დრო", "sitbos" to "სითბოს", "suntkavs" to "სუნთქავს", "sizmrebs" to "სიზმრებს",
        "kalakshi" to "ქალაქში", "mze" to "მზე", "khels" to "ხელს", "tskhovreba" to "ცხოვრება",
        "mshvenieria" to "მშვენიერია", "musika" to "მუსიკა"
    )

    private val arabicHebrewHindiLexicon: Map<String, Map<String, String>> = mapOf(
        "ar" to mapOf(
            "habibi" to "حبيبي", "habibti" to "حبيبتي", "qalbi" to "قلبي", "albi" to "قلبي",
            "enta" to "إنت", "enti" to "إنتي", "bahebak" to "بحبك", "bahibak" to "بحبك",
            "qamar" to "قمر", "shams" to "شمس", "rouhi" to "روحي", "omri" to "عمري",
            "hayati" to "حياتي", "yalla" to "يلا", "wallah" to "والله", "dunya" to "دنيا",
            "noor" to "نور", "nur" to "نور", "farah" to "فرح", "salam" to "سلام",
            "amal" to "أمل", "leil" to "ليل", "leila" to "ليلة", "hob" to "حب",
            "hobi" to "حبي", "ya" to "يا", "ana" to "أنا", "maak" to "معاك", "wayak" to "وياك"
        ),
        "iw" to mapOf(
            "ohev" to "אוהב", "ohevet" to "אוהבת", "ahava" to "אהבה", "laila" to "לילה",
            "sheli" to "שלי", "shelcha" to "שלך", "shelach" to "שלך", "olam" to "עולם",
            "shemesh" to "שמש", "or" to "אור", "osher" to "אושר", "shalom" to "שלום",
            "lev" to "לב", "kochavim" to "כוכבים", "tikva" to "תקווה", "tamid" to "תמיד"
        ),
        "hi" to mapOf(
            "tum" to "तुम", "tumhe" to "तुम्हें", "main" to "मैं", "hum" to "हम",
            "pyar" to "प्यार", "pyaar" to "प्यार", "ishq" to "इश्क़", "mohabbat" to "मोहब्बत",
            "dil" to "दिल", "raat" to "रात", "din" to "दिन", "zindagi" to "ज़िंदगी",
            "sapna" to "सपना", "sapne" to "सपने", "duniya" to "दुनिया", "khushi" to "ख़ुशी",
            "roshni" to "रोशनी", "chand" to "चाँद", "taare" to "तारे", "aasmaan" to "आसमान",
            "mera" to "मेरा", "meri" to "मेरी", "tera" to "तेरा", "teri" to "तेरी",
            "hoon" to "हूँ", "hain" to "हैं", "hai" to "है", "nahi" to "नहीं", "kabhi" to "कभी"
        )
    )

    fun restore(line: String, langCode: String): String {
        val clean = line.trim()
        if (clean.isBlank()) return ""
        return when (langCode) {
            "ko" -> restoreKoreanHangul(clean)
            "ja" -> restoreJapaneseKana(clean)
            "zh-CN", "zh", "zh-TW" -> restoreChineseHanzi(clean)
            "el" -> restoreGreeklish(clean)
            "kk" -> restoreKazakhCyrillic(clean)
            "hy", "hyw" -> restoreArmenian(clean)
            "ka" -> restoreGeorgian(clean)
            "ru", "uk", "be", "mk", "sr", "cnr", "bg" -> restoreSlavicCyrillic(clean, langCode)
            "ar", "arz", "fa", "ur" -> restoreArabicOrArabizi(clean)
            "iw", "he" -> restoreHebrew(clean)
            "hi" -> restoreHinglish(clean)
            else -> ""
        }
    }

    private fun mapWordsPreservingPunct(line: String, wordTransform: (String) -> String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            if (ch.isLetter() || ch == '\'' || ch == '’' || ch.isDigit()) {
                val start = i
                while (i < line.length && (line[i].isLetter() || line[i] == '\'' || line[i] == '’' || line[i].isDigit())) {
                    i++
                }
                val token = line.substring(start, i)
                sb.append(wordTransform(token))
            } else {
                sb.append(ch)
                i++
            }
        }
        return sb.toString().trim()
    }

    private fun restoreKoreanHangul(line: String): String {
        val iniList = listOf(
            "kk" to 1, "tt" to 4, "pp" to 8, "ss" to 10, "jj" to 13, "ch" to 14,
            "g" to 0, "n" to 2, "d" to 3, "r" to 5, "l" to 5, "m" to 6, "b" to 7,
            "s" to 9, "j" to 12, "k" to 15, "t" to 16, "p" to 17, "h" to 18
        )
        val medList = listOf(
            "yae" to 3, "yeo" to 6, "wae" to 10,
            "ae" to 1, "ya" to 2, "eo" to 4, "ye" to 7, "wa" to 9, "oe" to 11,
            "yo" to 12, "wo" to 14, "we" to 15, "wi" to 16, "yu" to 17, "eu" to 18, "ui" to 19,
            "a" to 0, "e" to 5, "o" to 8, "u" to 13, "i" to 20
        )
        val finList = listOf(
            "ng" to 21, "kk" to 2, "ss" to 20,
            "k" to 1, "n" to 4, "t" to 7, "l" to 8, "r" to 8, "m" to 16, "p" to 17, "b" to 17, "g" to 1, "d" to 7, "s" to 19
        )

        fun assembleWord(raw: String): String {
            val norm = raw.lowercase(Locale.US).replace("'", "").replace("’", "")
            koreanLyricLexicon[norm]?.let { return it }
            if (!norm.any { it in 'a'..'z' }) return raw

            val out = StringBuilder()
            var idx = 0
            while (idx < norm.length) {
                var iniIdx = 11 // ㅇ (silent initial)
                var consumedIni = 0
                for ((pat, code) in iniList) {
                    if (norm.startsWith(pat, idx)) {
                        iniIdx = code
                        consumedIni = pat.length
                        break
                    }
                }
                val afterIni = idx + consumedIni
                var medIdx = -1
                var consumedMed = 0
                for ((pat, code) in medList) {
                    if (norm.startsWith(pat, afterIni)) {
                        medIdx = code
                        consumedMed = pat.length
                        break
                    }
                }
                if (medIdx == -1) {
                    // Lone consonant fallback (e.g., "-n" or "m")
                    if (consumedIni > 0) {
                        out.append(norm.substring(idx, idx + consumedIni))
                        idx += consumedIni
                    } else {
                        out.append(norm[idx])
                        idx++
                    }
                    continue
                }
                val afterMed = afterIni + consumedMed
                var finIdx = 0
                var consumedFin = 0
                for ((pat, code) in finList) {
                    if (norm.startsWith(pat, afterMed)) {
                        val rem = afterMed + pat.length
                        // Only attach coda if end-of-word or NOT immediately followed by a vowel (unless 'ng' before vowel)
                        val nextIsVowel = rem < norm.length && norm[rem] in setOf('a', 'e', 'i', 'o', 'u', 'y', 'w')
                        if (!nextIsVowel || pat == "ng") {
                            finIdx = code
                            consumedFin = pat.length
                            break
                        }
                    }
                }
                val syllable = (0xAC00 + (iniIdx * 21 + medIdx) * 28 + finIdx).toChar()
                out.append(syllable)
                idx = afterMed + consumedFin
            }
            return out.toString()
        }

        return mapWordsPreservingPunct(line, ::assembleWord)
    }

    private fun restoreJapaneseKana(line: String): String {
        val hiraTable = listOf(
            "kya" to "きゃ", "kyu" to "きゅ", "kyo" to "きょ",
            "sha" to "しゃ", "shu" to "しゅ", "sho" to "しょ",
            "cha" to "ちゃ", "chu" to "ちゅ", "cho" to "ちょ",
            "nya" to "にゃ", "nyu" to "にゅ", "nyo" to "にょ",
            "hya" to "ひゃ", "hyu" to "ひゅ", "hyo" to "ひょ",
            "mya" to "みゃ", "myu" to "みゅ", "myo" to "みょ",
            "rya" to "りゃ", "ryu" to "りゅ", "ryo" to "りょ",
            "gya" to "ぎゃ", "gyu" to "ぎゅ", "gyo" to "ぎょ",
            "ja" to "じゃ", "ju" to "じゅ", "jo" to "じょ",
            "bya" to "びゃ", "byu" to "びゅ", "byo" to "びょ",
            "pya" to "ぴゃ", "pyu" to "ぴゅ", "pyo" to "ぴょ",
            "shi" to "し", "chi" to "ち", "tsu" to "つ", "fu" to "ふ",
            "ka" to "か", "ki" to "き", "ku" to "く", "ke" to "け", "ko" to "こ",
            "ga" to "が", "gi" to "ぎ", "gu" to "ぐ", "ge" to "げ", "go" to "ご",
            "sa" to "さ", "su" to "す", "se" to "せ", "so" to "そ",
            "za" to "ざ", "ji" to "じ", "zu" to "ず", "ze" to "ぜ", "zo" to "ぞ",
            "ta" to "た", "te" to "て", "to" to "と",
            "da" to "だ", "de" to "で", "do" to "ど",
            "na" to "な", "ni" to "に", "nu" to "ぬ", "ne" to "ね", "no" to "の",
            "ha" to "は", "hi" to "ひ", "he" to "へ", "ho" to "ほ",
            "ba" to "ば", "bi" to "び", "bu" to "ぶ", "be" to "べ", "bo" to "ぼ",
            "pa" to "ぱ", "pi" to "ぴ", "pu" to "ぷ", "pe" to "ぺ", "po" to "ぽ",
            "ma" to "ま", "mi" to "み", "mu" to "む", "me" to "め", "mo" to "も",
            "ya" to "や", "yu" to "ゆ", "yo" to "よ",
            "ra" to "ら", "ri" to "り", "ru" to "る", "re" to "れ", "ro" to "ろ",
            "wa" to "わ", "wo" to "を",
            "a" to "あ", "i" to "い", "u" to "う", "e" to "え", "o" to "お"
        )

        return mapWordsPreservingPunct(line) { raw ->
            val norm = raw.lowercase(Locale.US).replace("'", "").replace("’", "")
            japaneseLyricLexicon[norm]?.let { return@mapWordsPreservingPunct it }
            val out = StringBuilder()
            var i = 0
            while (i < norm.length) {
                if (i + 1 < norm.length && norm[i] == norm[i + 1] && norm[i] in setOf('k', 's', 't', 'p', 'c', 'g', 'z', 'd', 'b')) {
                    out.append('っ')
                    i++
                    continue
                }
                if (norm[i] == 'n' && (i + 1 == norm.length || norm[i + 1] !in setOf('a', 'i', 'u', 'e', 'o', 'y'))) {
                    out.append('ん')
                    i++
                    continue
                }
                var matched = false
                for ((rom, kana) in hiraTable) {
                    if (norm.startsWith(rom, i)) {
                        out.append(kana)
                        i += rom.length
                        matched = true
                        break
                    }
                }
                if (!matched) {
                    out.append(raw[i])
                    i++
                }
            }
            out.toString()
        }
    }

    private fun restoreChineseHanzi(line: String): String {
        val sortedSyllables = chineseSyllableMap.keys.sortedByDescending { it.length }
        return mapWordsPreservingPunct(line) { raw ->
            val norm = raw.lowercase(Locale.US).replace("'", "").replace("’", "")
            chineseLyricLexicon[norm]?.let { return@mapWordsPreservingPunct it }
            val out = StringBuilder()
            var i = 0
            while (i < norm.length) {
                var matched = false
                for (syl in sortedSyllables) {
                    if (norm.startsWith(syl, i)) {
                        out.append(chineseSyllableMap[syl])
                        i += syl.length
                        matched = true
                        break
                    }
                }
                if (!matched) {
                    out.append(raw[i])
                    i++
                }
            }
            out.toString()
        }
    }

    private fun restoreGreeklish(line: String): String {
        val table = listOf(
            "th" to "θ", "ch" to "χ", "ps" to "ψ", "ks" to "ξ",
            "ou" to "ου", "ei" to "ει", "ai" to "αι", "oi" to "οι",
            "nt" to "ντ", "mp" to "μπ", "gk" to "γκ", "gg" to "γγ", "ts" to "τσ", "tz" to "τζ",
            "a" to "α", "b" to "β", "v" to "β", "g" to "γ", "d" to "δ", "e" to "ε",
            "z" to "ζ", "i" to "ι", "k" to "κ", "l" to "λ", "m" to "μ", "n" to "ν",
            "x" to "ξ", "o" to "ο", "w" to "ω", "p" to "π", "r" to "ρ", "s" to "σ",
            "t" to "τ", "y" to "υ", "u" to "ου", "f" to "φ", "h" to "η"
        )
        return mapWordsPreservingPunct(line) { raw ->
            val norm = raw.lowercase(Locale.US).replace("'", "").replace("’", "")
            greekLyricLexicon[norm]?.let { return@mapWordsPreservingPunct it }
            val out = StringBuilder()
            var i = 0
            while (i < norm.length) {
                var matched = false
                for ((lat, gr) in table) {
                    if (norm.startsWith(lat, i)) {
                        out.append(gr)
                        i += lat.length
                        matched = true
                        break
                    }
                }
                if (!matched) {
                    out.append(raw[i])
                    i++
                }
            }
            val converted = out.toString()
            if (converted.endsWith('σ')) converted.dropLast(1) + 'ς' else converted
        }
    }

    private fun restoreKazakhCyrillic(line: String): String {
        val table = listOf(
            "shch" to "щ", "zh" to "ж", "sh" to "ш", "ch" to "ч", "kh" to "х", "gh" to "ғ",
            "ng" to "ң", "ya" to "я", "yu" to "ю", "yo" to "ё", "ts" to "ц",
            "ş" to "ш", "ğ" to "ғ", "ñ" to "ң", "ń" to "ң", "ä" to "ә", "ö" to "ө",
            "ü" to "ү", "ı" to "ы", "ú" to "ұ", "ý" to "у", "q" to "қ",
            "a" to "а", "b" to "б", "v" to "в", "w" to "у", "g" to "г", "d" to "д", "e" to "е",
            "z" to "з", "i" to "і", "y" to "ы", "k" to "к", "l" to "л",
            "m" to "м", "n" to "н", "o" to "о", "p" to "п", "r" to "р", "s" to "с",
            "t" to "т", "u" to "у", "f" to "ф", "h" to "һ", "j" to "ж"
        )
        return mapWordsPreservingPunct(line) { raw ->
            val norm = raw.lowercase(Locale.US).replace("'", "").replace("’", "")
            kazakhLyricLexicon[norm]?.let { return@mapWordsPreservingPunct it }
            val out = StringBuilder()
            var i = 0
            while (i < norm.length) {
                var matched = false
                for ((lat, cyr) in table) {
                    if (norm.startsWith(lat, i)) {
                        out.append(cyr)
                        i += lat.length
                        matched = true
                        break
                    }
                }
                if (!matched) {
                    out.append(raw[i])
                    i++
                }
            }
            out.toString()
        }
    }

    private fun restoreArmenian(line: String): String {
        val table = listOf(
            "ch'" to "չ", "ts'" to "ց", "t'" to "թ", "p'" to "փ", "k'" to "ք",
            "sh" to "շ", "ch" to "ճ", "zh" to "ժ", "kh" to "խ", "gh" to "ղ", "ts" to "ծ",
            "dz" to "ձ", "yev" to "և", "ye" to "ե", "ev" to "և", "dj" to "ջ", "ou" to "ու",
            "a" to "ա", "b" to "բ", "g" to "գ", "d" to "դ", "e" to "ե", "z" to "զ",
            "i" to "ի", "l" to "լ", "k" to "կ", "h" to "հ", "m" to "մ", "y" to "ը",
            "n" to "ն", "o" to "ո", "p" to "պ", "j" to "ջ", "r" to "ր", "s" to "ս",
            "v" to "վ", "t" to "տ", "u" to "ու", "q" to "ք", "f" to "ֆ", "x" to "խ"
        )
        return mapWordsPreservingPunct(line) { raw ->
            val lower = raw.lowercase(Locale.US).replace("’", "'")
            armenianLyricLexicon[lower.replace("'", "")]?.let { return@mapWordsPreservingPunct it }
            val out = StringBuilder()
            var i = 0
            while (i < lower.length) {
                if (i == 0 && lower.startsWith("vo")) {
                    out.append("ո")
                    i += 2
                    continue
                }
                var matched = false
                for ((lat, arm) in table) {
                    if (lower.startsWith(lat, i)) {
                        out.append(arm)
                        i += lat.length
                        matched = true
                        break
                    }
                }
                if (!matched) {
                    if (lower[i] != '\'') out.append(raw[i])
                    i++
                }
            }
            out.toString()
        }
    }

    private fun restoreGeorgian(line: String): String {
        val table = listOf(
            "ts'" to "წ", "ch'" to "ჭ", "t'" to "თ", "p'" to "ფ", "k'" to "ქ", "q'" to "ყ",
            "sh" to "შ", "ch" to "ჩ", "zh" to "ჟ", "kh" to "ხ", "gh" to "ღ", "ts" to "ც",
            "dz" to "ძ", "th" to "თ", "ph" to "ფ",
            "a" to "ა", "b" to "ბ", "g" to "გ", "d" to "დ", "e" to "ე", "v" to "ვ",
            "z" to "ზ", "t" to "ტ", "i" to "ი", "k" to "კ", "l" to "ლ", "m" to "მ",
            "n" to "ნ", "o" to "ო", "p" to "პ", "r" to "რ", "s" to "ს", "u" to "უ",
            "q" to "ყ", "y" to "ყ", "c" to "ც", "j" to "ჯ", "h" to "ჰ", "x" to "ხ"
        )
        return mapWordsPreservingPunct(line) { raw ->
            val lower = raw.lowercase(Locale.US).replace("’", "'")
            georgianLyricLexicon[lower.replace("'", "")]?.let { return@mapWordsPreservingPunct it }
            val out = StringBuilder()
            var i = 0
            while (i < lower.length) {
                var matched = false
                for ((lat, geo) in table) {
                    if (lower.startsWith(lat, i)) {
                        out.append(geo)
                        i += lat.length
                        matched = true
                        break
                    }
                }
                if (!matched) {
                    if (lower[i] != '\'') out.append(raw[i])
                    i++
                }
            }
            out.toString()
        }
    }

    private fun restoreSlavicCyrillic(line: String, langCode: String): String {
        val lex = slavicLyricLexicon[langCode] ?: slavicLyricLexicon["ru"].orEmpty()
        val table: List<Pair<String, String>> = when (langCode) {
            "uk" -> listOf(
                "shch" to "щ", "zh" to "ж", "sh" to "ш", "ch" to "ч", "kh" to "х", "ts" to "ц",
                "ya" to "я", "ia" to "я", "yu" to "ю", "iu" to "ю", "ye" to "є", "ie" to "є", "yi" to "ї",
                "a" to "а", "b" to "б", "v" to "в", "h" to "г", "g" to "ґ", "d" to "д", "e" to "е",
                "z" to "з", "y" to "и", "i" to "і", "k" to "к", "l" to "л", "m" to "м",
                "n" to "н", "o" to "о", "p" to "п", "r" to "р", "s" to "с", "t" to "т",
                "u" to "у", "f" to "ф", "j" to "й"
            )
            "be" -> listOf(
                "zh" to "ж", "sh" to "ш", "ch" to "ч", "kh" to "х", "ts" to "ц",
                "ya" to "я", "ia" to "я", "yu" to "ю", "iu" to "ю", "yo" to "ё", "ye" to "е", "ie" to "е",
                "a" to "а", "b" to "б", "v" to "в", "h" to "г", "g" to "г", "d" to "д", "e" to "е",
                "z" to "з", "i" to "і", "y" to "ы", "w" to "ў", "k" to "к", "l" to "л", "m" to "м",
                "n" to "н", "o" to "о", "p" to "п", "r" to "р", "s" to "с", "t" to "т",
                "u" to "у", "f" to "ф", "j" to "й"
            )
            "mk" -> listOf(
                "dzh" to "џ", "dž" to "џ", "gj" to "ѓ", "kj" to "ќ", "lj" to "љ", "nj" to "њ",
                "zh" to "ж", "sh" to "ш", "ch" to "ч", "dz" to "ѕ", "ts" to "ц",
                "ž" to "ж", "š" to "ш", "č" to "ч", "ć" to "ќ", "đ" to "ѓ",
                "a" to "а", "b" to "б", "v" to "в", "g" to "г", "d" to "д", "e" to "е",
                "z" to "з", "i" to "и", "j" to "ј", "k" to "к", "l" to "л", "m" to "м",
                "n" to "н", "o" to "о", "p" to "п", "r" to "р", "s" to "с", "t" to "т",
                "u" to "у", "f" to "ф", "h" to "х", "c" to "ц"
            )
            "sr", "cnr" -> listOf(
                "dž" to "џ", "dzh" to "џ", "dj" to "ђ", "lj" to "љ", "nj" to "њ",
                "ž" to "ж", "š" to "ш", "č" to "ч", "ć" to "ћ", "đ" to "ђ",
                "zh" to "ж", "sh" to "ш", "ch" to "ч",
                "a" to "а", "b" to "б", "v" to "в", "g" to "г", "d" to "д", "e" to "е",
                "z" to "з", "i" to "и", "j" to "ј", "k" to "к", "l" to "л", "m" to "м",
                "n" to "н", "o" to "о", "p" to "п", "r" to "р", "s" to "с", "t" to "т",
                "u" to "у", "f" to "ф", "h" to "х", "c" to "ц"
            )
            "bg" -> listOf(
                "sht" to "щ", "zh" to "ж", "sh" to "ш", "ch" to "ч", "kh" to "х", "ts" to "ц",
                "ya" to "я", "yu" to "ю",
                "a" to "а", "b" to "б", "v" to "в", "g" to "г", "d" to "д", "e" to "е",
                "z" to "з", "i" to "и", "y" to "й", "k" to "к", "l" to "л", "m" to "м",
                "n" to "н", "o" to "о", "p" to "п", "r" to "р", "s" to "с", "t" to "т",
                "u" to "у", "f" to "ф", "h" to "х"
            )
            else -> listOf(
                "shch" to "щ", "zh" to "ж", "sh" to "ш", "ch" to "ч", "kh" to "х", "ts" to "ц",
                "ya" to "я", "yu" to "ю", "yo" to "ё", "ye" to "е",
                "a" to "а", "b" to "б", "v" to "в", "g" to "г", "d" to "д", "e" to "е",
                "z" to "з", "i" to "и", "y" to "ы", "k" to "к", "l" to "л", "m" to "м",
                "n" to "н", "o" to "о", "p" to "п", "r" to "р", "s" to "с", "t" to "т",
                "u" to "у", "f" to "ф", "h" to "х", "j" to "й"
            )
        }
        return mapWordsPreservingPunct(line) { raw ->
            val norm = raw.lowercase(Locale.US).replace("'", "").replace("’", "")
            lex[norm]?.let { return@mapWordsPreservingPunct it }
            val out = StringBuilder()
            var i = 0
            while (i < norm.length) {
                var matched = false
                for ((lat, cyr) in table) {
                    if (norm.startsWith(lat, i)) {
                        out.append(cyr)
                        i += lat.length
                        matched = true
                        break
                    }
                }
                if (!matched) {
                    out.append(raw[i])
                    i++
                }
            }
            out.toString()
        }
    }

    private fun restoreArabicOrArabizi(line: String): String {
        val lex = arabicHebrewHindiLexicon["ar"].orEmpty()
        val table = listOf(
            "sh" to "ش", "kh" to "خ", "gh" to "غ", "th" to "ث", "dh" to "ذ", "ch" to "چ",
            "3'" to "غ", "7'" to "خ", "6'" to "ظ", "9'" to "ض",
            "2" to "ء", "3" to "ع", "5" to "خ", "6" to "ط", "7" to "ح", "8" to "ق", "9" to "ص",
            "a" to "ا", "b" to "ب", "t" to "ت", "j" to "ج", "h" to "ح", "d" to "د",
            "r" to "ر", "z" to "ز", "s" to "س", "f" to "ف", "q" to "ق", "k" to "ك",
            "l" to "ل", "m" to "م", "n" to "ن", "w" to "و", "o" to "و", "u" to "و",
            "y" to "ي", "i" to "ي", "e" to "ي"
        )
        return mapWordsPreservingPunct(line) { raw ->
            val norm = raw.lowercase(Locale.US).replace("'", "").replace("’", "")
            lex[norm]?.let { return@mapWordsPreservingPunct it }
            val out = StringBuilder()
            var i = 0
            while (i < norm.length) {
                var matched = false
                for ((lat, ar) in table) {
                    if (norm.startsWith(lat, i)) {
                        out.append(ar)
                        i += lat.length
                        matched = true
                        break
                    }
                }
                if (!matched) {
                    out.append(raw[i])
                    i++
                }
            }
            out.toString()
        }
    }

    private fun restoreHebrew(line: String): String {
        val lex = arabicHebrewHindiLexicon["iw"].orEmpty()
        val table = listOf(
            "sh" to "ש", "ch" to "ח", "kh" to "ח", "ts" to "צ", "tz" to "צ", "th" to "ת",
            "a" to "א", "b" to "ב", "v" to "ו", "g" to "ג", "d" to "ד", "h" to "ה",
            "o" to "ו", "u" to "ו", "z" to "ז", "t" to "ת", "y" to "י", "i" to "י",
            "k" to "כ", "l" to "ל", "m" to "מ", "n" to "נ", "s" to "ס", "e" to "ע",
            "p" to "פ", "f" to "פ", "q" to "ק", "r" to "ר"
        )
        return mapWordsPreservingPunct(line) { raw ->
            val norm = raw.lowercase(Locale.US).replace("'", "").replace("’", "")
            lex[norm]?.let { return@mapWordsPreservingPunct it }
            val out = StringBuilder()
            var i = 0
            while (i < norm.length) {
                var matched = false
                for ((lat, he) in table) {
                    if (norm.startsWith(lat, i)) {
                        out.append(he)
                        i += lat.length
                        matched = true
                        break
                    }
                }
                if (!matched) {
                    out.append(raw[i])
                    i++
                }
            }
            val res = out.toString()
            when {
                res.endsWith('כ') -> res.dropLast(1) + 'ך'
                res.endsWith('מ') -> res.dropLast(1) + 'ם'
                res.endsWith('נ') -> res.dropLast(1) + 'ן'
                res.endsWith('פ') -> res.dropLast(1) + 'ף'
                res.endsWith('צ') -> res.dropLast(1) + 'ץ'
                else -> res
            }
        }
    }

    private fun restoreHinglish(line: String): String {
        val lex = arabicHebrewHindiLexicon["hi"].orEmpty()
        val table = listOf(
            "sh" to "श", "ch" to "च", "kh" to "ख", "gh" to "घ", "th" to "थ", "dh" to "ध",
            "ph" to "फ", "bh" to "भ", "aa" to "आ", "ee" to "ई", "oo" to "ऊ",
            "a" to "अ", "i" to "इ", "u" to "उ", "e" to "ए", "o" to "ओ",
            "k" to "क", "g" to "ग", "j" to "ज", "t" to "त", "d" to "द", "n" to "न",
            "p" to "प", "b" to "ब", "m" to "म", "y" to "य", "r" to "र", "l" to "ल",
            "v" to "व", "w" to "व", "s" to "स", "h" to "ह"
        )
        return mapWordsPreservingPunct(line) { raw ->
            val norm = raw.lowercase(Locale.US).replace("'", "").replace("’", "")
            lex[norm]?.let { return@mapWordsPreservingPunct it }
            val out = StringBuilder()
            var i = 0
            while (i < norm.length) {
                var matched = false
                for ((lat, dev) in table) {
                    if (norm.startsWith(lat, i)) {
                        out.append(dev)
                        i += lat.length
                        matched = true
                        break
                    }
                }
                if (!matched) {
                    out.append(raw[i])
                    i++
                }
            }
            out.toString()
        }
    }
}

/**
 * Korean Phonological Liaison, Nasalization, Palatalization & Liquid Assimilation Engine:
 * Produces natural sung pronunciation for Hangul lines (e.g., "있어" -> "i-sseo",
 * "합니다" -> "ham-ni-da", "같이" -> "ga-chi", "빛나는" -> "bin-na-neun").
 */
private object KoreanPhonologicalEngine {

    private val initials = arrayOf("g", "kk", "n", "d", "tt", "r", "m", "b", "pp", "s", "ss", "", "j", "jj", "ch", "k", "t", "p", "h")
    private val medials = arrayOf("a", "ae", "ya", "yae", "eo", "e", "yeo", "ye", "o", "wa", "wae", "oe", "yo", "u", "wo", "we", "wi", "yu", "eu", "ui", "i")
    private val finals = arrayOf("", "k", "k", "k", "n", "n", "n", "t", "l", "k", "m", "l", "l", "l", "p", "l", "m", "p", "p", "t", "t", "ng", "t", "t", "k", "t", "p", "t")

    // Mapping single batchim index -> initial index when resyllabified before 'ㅇ'
    private val singleBatchimToInitial = mapOf(
        1 to 0,   // ㄱ -> g
        2 to 1,   // ㄲ -> kk
        4 to 2,   // ㄴ -> n
        7 to 3,   // ㄷ -> d
        8 to 5,   // ㄹ -> r
        16 to 6,  // ㅁ -> m
        17 to 7,  // ㅂ -> b
        19 to 9,  // ㅅ -> s
        20 to 10, // ㅆ -> ss
        22 to 12, // ㅈ -> j
        23 to 14, // ㅊ -> ch
        24 to 15, // ㅋ -> k
        25 to 16, // ㅌ -> t
        26 to 17  // ㅍ -> p
    )

    // Double batchim -> Pair(remaining coda index, moved initial index)
    private val doubleBatchimSplit = mapOf(
        3 to (1 to 9),    // ㄳ -> ㄱ + ㅅ
        5 to (4 to 12),   // ㄵ -> ㄴ + ㅈ
        6 to (4 to 18),   // ㄶ -> ㄴ (ㅎ drops)
        9 to (8 to 0),    // ㄺ -> ㄹ + ㄱ
        10 to (8 to 6),   // ㄻ -> ㄹ + ㅁ
        11 to (8 to 7),   // ㄼ -> ㄹ + ㅂ
        12 to (8 to 9),   // ㄽ -> ㄹ + ㅅ
        13 to (8 to 16),  // ㄾ -> ㄹ + ㅌ
        14 to (8 to 17),  // ㄿ -> ㄹ + ㅍ
        15 to (8 to 18),  // ㅀ -> ㄹ
        18 to (17 to 9)   // ㅄ -> ㅂ + ㅅ
    )

    fun romanizeHangulWord(word: String): String {
        if (word.isEmpty()) return ""
        val n = word.length
        val ini = IntArray(n)
        val med = IntArray(n)
        val fin = IntArray(n)
        for (i in 0 until n) {
            val sIdx = word[i].code - 0xAC00
            ini[i] = sIdx / 588
            med[i] = (sIdx % 588) / 28
            fin[i] = sIdx % 28
        }

        val yVowels = setOf(2, 6, 12, 17, 20) // 야, 여, 요, 유, 이
        for (i in 0 until n - 1) {
            val c = fin[i]
            val nextIni = ini[i + 1]
            if (c == 0) continue

            // 1. Palatalization (ㄷ/ㅌ + 이/여 -> 지/치)
            if ((c == 7 || c == 25) && nextIni == 11 && med[i + 1] in yVowels) {
                fin[i] = 0
                ini[i + 1] = if (c == 7) 12 else 14
                continue
            }

            // 2. Liaison before silent 'ㅇ' (11)
            if (nextIni == 11 && c != 21) {
                if (c == 27) {
                    // ㅎ batchim drops before vowel
                    fin[i] = 0
                    continue
                }
                val doubleSplit = doubleBatchimSplit[c]
                if (doubleSplit != null) {
                    fin[i] = doubleSplit.first
                    if (doubleSplit.second != 18) {
                        ini[i + 1] = doubleSplit.second
                    }
                    continue
                }
                val moved = singleBatchimToInitial[c]
                if (moved != null) {
                    fin[i] = 0
                    ini[i + 1] = moved
                    continue
                }
            }

            // 3. Nasalization before ㄴ(2) or ㅁ(6)
            if (nextIni == 2 || nextIni == 6) {
                when (c) {
                    17, 26, 18 -> fin[i] = 16 // ㅂ/ㅍ/ㅄ -> ㅁ
                    7, 19, 20, 22, 23, 25, 27 -> fin[i] = 4 // ㄷ/ㅅ/ㅆ/ㅈ/ㅊ/ㅌ/ㅎ -> ㄴ
                    1, 2, 24, 3, 9 -> fin[i] = 21 // ㄱ/ㄲ/ㅋ/ㄳ/ㄺ -> ㅇ
                }
            }

            // 4. Liquid assimilation (ㄴ+ㄹ or ㄹ+ㄴ -> ll)
            if (fin[i] == 4 && nextIni == 5) {
                fin[i] = 8
            } else if (fin[i] == 8 && nextIni == 2) {
                ini[i + 1] = 5
            }
        }

        val sb = StringBuilder()
        for (i in 0 until n) {
            if (i > 0) sb.append('-')
            val iniStr = if (i > 0 && ini[i] == 5 && fin[i - 1] == 8) "l" else initials[ini[i]]
            sb.append(iniStr).append(medials[med[i]]).append(finals[fin[i]])
        }
        return sb.toString()
    }
}

/**
 * South Asian Abugida (Brahmic Script) Phonetic Engine:
 * Properly suppresses inherent 'a' before vowel matras and virama/halant across
 * Devanagari, Bengali, Gurmukhi, Gujarati, Odia, Tamil, Telugu, Kannada, Malayalam & Sinhala.
 */
private object SouthAsianAbugidaEngine {

    private val consonantStems: Map<Char, String> = mapOf(
        // Devanagari
        'क' to "k", 'ख' to "kh", 'ग' to "g", 'घ' to "gh", 'ङ' to "ng",
        'च' to "ch", 'छ' to "chh", 'ज' to "j", 'झ' to "jh", 'ञ' to "ny",
        'ट' to "t", 'ठ' to "th", 'ड' to "d", 'ढ' to "dh", 'ण' to "n",
        'त' to "t", 'थ' to "th", 'द' to "d", 'ध' to "dh", 'न' to "n",
        'प' to "p", 'फ' to "ph", 'ब' to "b", 'भ' to "bh", 'म' to "m",
        'य' to "y", 'र' to "r", 'ल' to "l", 'व' to "v",
        'श' to "sh", 'ष' to "sh", 'स' to "s", 'ह' to "h", 'ळ' to "l",
        '\u0958' to "q", '\u0959' to "kh", '\u095A' to "gh", '\u095B' to "z", '\u095C' to "r", '\u095D' to "rh", '\u095E' to "f", '\u095F' to "y",
        // Bengali
        'ক' to "k", 'খ' to "kh", 'গ' to "g", 'ঘ' to "gh", 'চ' to "ch", 'ছ' to "chh", 'জ' to "j", 'ঝ' to "jh",
        'ট' to "t", 'ঠ' to "th", 'ড' to "d", 'ঢ' to "dh", 'ত' to "t", 'থ' to "th", 'দ' to "d", 'ধ' to "dh", 'ন' to "n",
        'প' to "p", 'ফ' to "ph", 'ব' to "b", 'ভ' to "bh", 'ম' to "m", 'য' to "j", 'র' to "r", 'ল' to "l",
        'শ' to "sh", 'ষ' to "sh", 'স' to "s", 'হ' to "h", '\u09DC' to "r", '\u09DD' to "rh", '\u09DF' to "y",
        // Gurmukhi
        'ਕ' to "k", 'ਖ' to "kh", 'ਗ' to "g", 'ਘ' to "gh", 'ਚ' to "ch", 'ਛ' to "chh", 'ਜ' to "j", 'ਝ' to "jh",
        'ਟ' to "t", 'ਠ' to "th", 'ਡ' to "d", 'ਢ' to "dh", 'ਤ' to "t", 'ਥ' to "th", 'ਦ' to "d", 'ਧ' to "dh", 'ਨ' to "n",
        'ਪ' to "p", 'ਫ' to "ph", 'ਬ' to "b", 'ਭ' to "bh", 'ਮ' to "m", 'ਯ' to "y", 'ਰ' to "r", 'ਲ' to "l", 'ਵ' to "v",
        '\u0A33' to "l", '\u0A36' to "sh", 'ਸ' to "s", 'ਹ' to "h",
        '\u0A59' to "kh", '\u0A5A' to "gh", '\u0A5B' to "z", '\u0A5C' to "r", '\u0A5E' to "f",
        // Odia
        'କ' to "k", 'ଖ' to "kh", 'ଗ' to "g", 'ଘ' to "gh", 'ଙ' to "ng",
        'ଚ' to "ch", 'ଛ' to "chh", 'ଜ' to "j", 'ଝ' to "jh", 'ଞ' to "ny",
        'ଟ' to "t", 'ଠ' to "th", 'ଡ' to "d", 'ଢ' to "dh", 'ଣ' to "n",
        'ତ' to "t", 'ଥ' to "th", 'ଦ' to "d", 'ଧ' to "dh", 'ନ' to "n",
        'ପ' to "p", 'ଫ' to "ph", 'ବ' to "b", 'ଭ' to "bh", 'ମ' to "m",
        'ଯ' to "j", 'ୟ' to "y", 'ର' to "r", 'ଲ' to "l", 'ଳ' to "l", 'ଵ' to "v", 'ୱ' to "w",
        'ଶ' to "sh", 'ଷ' to "sh", 'ସ' to "s", 'ହ' to "h",
        // Sinhala
        'ක' to "k", 'ඛ' to "kh", 'ග' to "g", 'ඝ' to "gh", 'ඞ' to "ng", 'ඟ' to "ng",
        'ච' to "ch", 'ඡ' to "chh", 'ජ' to "j", 'ඣ' to "jh", 'ඤ' to "ny",
        'ට' to "t", 'ඨ' to "th", 'ඩ' to "d", 'ඪ' to "dh", 'ණ' to "n", 'ඬ' to "nd",
        'ත' to "th", 'ථ' to "th", 'ද' to "d", 'ධ' to "dh", 'න' to "n", 'ඳ' to "nd",
        'ප' to "p", 'ඵ' to "ph", 'බ' to "b", 'භ' to "bh", 'ම' to "m", 'ඹ' to "mb",
        'ය' to "y", 'ර' to "r", 'ල' to "l", 'ව' to "v", 'ශ' to "sh", 'ෂ' to "sh", 'ස' to "s", 'හ' to "h", 'ළ' to "l", 'ෆ' to "f",
        // Gujarati
        'ક' to "k", 'ખ' to "kh", 'ગ' to "g", 'ઘ' to "gh", 'ચ' to "ch", 'છ' to "chh", 'જ' to "j", 'ઝ' to "jh",
        'ટ' to "t", 'ઠ' to "th", 'ડ' to "d", 'ઢ' to "dh", 'ત' to "t", 'થ' to "th", 'દ' to "d", 'ધ' to "dh", 'ન' to "n",
        'પ' to "p", 'ફ' to "ph", 'બ' to "b", 'ભ' to "bh", 'મ' to "m", 'ય' to "y", 'ર' to "r", 'લ' to "l", 'વ' to "v",
        'શ' to "sh", 'ષ' to "sh", 'સ' to "s", 'હ' to "h",
        // Tamil
        'க' to "k", 'ங' to "ng", 'ச' to "s", 'ஞ' to "ny", 'ட' to "t", 'ண' to "n", 'த' to "th",
        'ந' to "n", 'ப' to "p", 'ம' to "m", 'ய' to "y", 'ர' to "r", 'ல' to "l", 'வ' to "v",
        'ழ' to "zh", 'ள' to "l", 'ற' to "r", 'ன' to "n", 'ஜ' to "j", 'ஸ' to "s", 'ஷ' to "sh", 'ஹ' to "h",
        // Telugu
        'క' to "k", 'ఖ' to "kh", 'గ' to "g", 'ఘ' to "gh", 'చ' to "ch", 'ఛ' to "chh", 'జ' to "j", 'ఝ' to "jh",
        'ట' to "t", 'ఠ' to "th", 'డ' to "d", 'ఢ' to "dh", 'త' to "th", 'థ' to "th", 'ద' to "d", 'ధ' to "dh", 'న' to "n",
        'ప' to "p", 'ఫ' to "ph", 'బ' to "b", 'భ' to "bh", 'మ' to "m", 'య' to "y", 'ర' to "r", 'ల' to "l", 'వ' to "v",
        'శ' to "sh", 'ష' to "sh", 'స' to "s", 'హ' to "h",
        // Kannada
        'ಕ' to "k", 'ಖ' to "kh", 'ಗ' to "g", 'ಘ' to "gh", 'ಚ' to "ch", 'ಛ' to "chh", 'ಜ' to "j", 'ಝ' to "jh",
        'ಟ' to "t", 'ಠ' to "th", 'ಡ' to "d", 'ಢ' to "dh", 'ತ' to "th", 'ಥ' to "th", 'ದ' to "d", 'ಧ' to "dh", 'ನ' to "n",
        'ಪ' to "p", 'ಫ' to "ph", 'ಬ' to "b", 'ಭ' to "bh", 'ಮ' to "m", 'ಯ' to "y", 'ರ' to "r", 'ಲ' to "l", 'ವ' to "v",
        'ಶ' to "sh", 'ಷ' to "sh", 'ಸ' to "s", 'ಹ' to "h",
        // Malayalam
        'ക' to "k", 'ഖ' to "kh", 'ഗ' to "g", 'ഘ' to "gh", 'ച' to "ch", 'ഛ' to "chh", 'ജ' to "j", 'ഝ' to "jh",
        'ട' to "t", 'ഠ' to "th", 'ഡ' to "d", 'ഢ' to "dh", 'ത' to "th", 'ഥ' to "th", 'ദ' to "d", 'ധ' to "dh", 'ന' to "n",
        'പ' to "p", 'ഫ' to "ph", 'ബ' to "b", 'ഭ' to "bh", 'മ' to "m", 'യ' to "y", 'ര' to "r", 'ല' to "l", 'വ' to "v",
        'ശ' to "sh", 'ഷ' to "sh", 'സ' to "s", 'ഹ' to "h"
    )

    private val independentVowels: Map<Char, String> = mapOf(
        'अ' to "a", 'आ' to "aa", 'इ' to "i", 'ई' to "ee", 'उ' to "u", 'ऊ' to "oo", 'ऋ' to "ri", 'ए' to "e", 'ऐ' to "ai", 'ओ' to "o", 'औ' to "au",
        'অ' to "o", 'আ' to "a", 'ই' to "i", 'ঈ' to "ee", 'উ' to "u", 'ঊ' to "oo", 'এ' to "e", 'ঐ' to "oi", 'ও' to "o", 'ঔ' to "ou",
        'ਅ' to "a", 'ਆ' to "aa", 'ਇ' to "i", 'ਈ' to "ee", 'ਉ' to "u", 'ਊ' to "oo", 'ਏ' to "e", 'ਐ' to "ai", 'ਓ' to "o", 'ਔ' to "au",
        'અ' to "a", 'આ' to "aa", 'ઇ' to "i", 'ઈ' to "ee", 'ઉ' to "u", 'ઊ' to "oo", 'એ' to "e", 'ઐ' to "ai", 'ઓ' to "o", 'ઔ' to "au",
        'அ' to "a", 'ஆ' to "aa", 'இ' to "i", 'ஈ' to "ee", 'உ' to "u", 'ஊ' to "oo", 'எ' to "e", 'ஏ' to "ae", 'ஐ' to "ai", 'ஒ' to "o", 'ஓ' to "oo", 'ஔ' to "au",
        'అ' to "a", 'ఆ' to "aa", 'ఇ' to "i", 'ఈ' to "ee", 'ఉ' to "u", 'ఊ' to "oo", 'ఎ' to "e", 'ఏ' to "ae", 'ఐ' to "ai", 'ఒ' to "o", 'ఓ' to "oo", 'ఔ' to "au",
        'ಅ' to "a", 'ಆ' to "aa", 'ಇ' to "i", 'ಈ' to "ee", 'ಉ' to "u", 'ಊ' to "oo", 'ಎ' to "e", 'ಏ' to "ae", 'ಐ' to "ai", 'ಒ' to "o", 'ಓ' to "oo", 'ಔ' to "au",
        'അ' to "a", 'ആ' to "aa", 'ഇ' to "i", 'ഈ' to "ee", 'ഉ' to "u", 'ഊ' to "oo", 'എ' to "e", 'ഏ' to "ae", 'ഐ' to "ai", 'ഒ' to "o", 'ഓ' to "oo", 'ഔ' to "au",
        // Odia
        'ଅ' to "a", 'ଆ' to "aa", 'ଇ' to "i", 'ଈ' to "ee", 'ଉ' to "u", 'ଊ' to "oo", 'ଋ' to "ri", 'ଏ' to "e", 'ଐ' to "ai", 'ଓ' to "o", 'ଔ' to "au",
        // Sinhala
        'අ' to "a", 'ආ' to "aa", 'ඇ' to "ae", 'ඈ' to "aae", 'ඉ' to "i", 'ඊ' to "ee", 'උ' to "u", 'ඌ' to "oo", 'එ' to "e", 'ඒ' to "ee", 'ඓ' to "ai", 'ඔ' to "o", 'ඕ' to "oo", 'ඖ' to "au"
    )

    private val vowelMatras: Map<Char, String> = mapOf(
        // Devanagari
        'ा' to "aa", 'ि' to "i", 'ी' to "ee", 'ु' to "u", 'ू' to "oo", 'ृ' to "ri", 'े' to "e", 'ै' to "ai", 'ो' to "o", 'ौ' to "au",
        // Bengali
        'া' to "a", 'ি' to "i", 'ী' to "ee", 'ু' to "u", 'ূ' to "oo", 'ে' to "e", 'ৈ' to "oi", 'ো' to "o", 'ৌ' to "ou",
        // Gurmukhi
        'ਾ' to "aa", 'ਿ' to "i", 'ੀ' to "ee", 'ੁ' to "u", 'ੂ' to "oo", 'ੇ' to "e", 'ੈ' to "ai", 'ੋ' to "o", 'ੌ' to "au",
        // Gujarati
        'ા' to "aa", 'િ' to "i", 'ી' to "ee", 'ુ' to "u", 'ૂ' to "oo", 'ે' to "e", 'ૈ' to "ai", 'ો' to "o", 'ૌ' to "au",
        // Tamil
        'ா' to "aa", 'ி' to "i", 'ீ' to "ee", 'ு' to "u", 'ூ' to "oo", 'ெ' to "e", 'ே' to "ae", 'ை' to "ai", 'ொ' to "o", 'ோ' to "oo", 'ௌ' to "au",
        // Telugu
        'ా' to "aa", 'ి' to "i", 'ీ' to "ee", 'ు' to "u", 'ూ' to "oo", 'ె' to "e", 'ే' to "ae", 'ై' to "ai", 'ొ' to "o", 'ో' to "oo", 'ౌ' to "au",
        // Kannada
        'ಾ' to "aa", 'ಿ' to "i", 'ೀ' to "ee", 'ು' to "u", 'ೂ' to "oo", 'ೆ' to "e", 'ೇ' to "ae", 'ೈ' to "ai", 'ೊ' to "o", 'ೋ' to "oo", 'ೌ' to "au",
        // Malayalam
        'ാ' to "aa", 'ി' to "i", 'ീ' to "ee", 'ു' to "u", 'ൂ' to "oo", 'െ' to "e", 'േ' to "ae", 'ൈ' to "ai", 'ൊ' to "o", 'ോ' to "oo", 'ൌ' to "au",
        // Odia
        'ା' to "aa", 'ି' to "i", 'ୀ' to "ee", 'ୁ' to "u", 'ୂ' to "oo", 'ୃ' to "ri", 'େ' to "e", 'ୈ' to "ai", 'ୋ' to "o", 'ୌ' to "au",
        // Sinhala
        'ා' to "aa", 'ැ' to "ae", 'ෑ' to "aae", 'ි' to "i", 'ී' to "ee", 'ු' to "u", 'ූ' to "oo", 'ෙ' to "e", 'ේ' to "ee", 'ෛ' to "ai", 'ො' to "o", 'ෝ' to "oo", 'ෞ' to "au"
    )

    private val viramas: Set<Char> = setOf('्', '্', '੍', '્', '୍', '்', '్', '್', '്', '්')
    private val nasals: Set<Char> = setOf('ं', 'ँ', 'ং', 'ঁ', 'ਂ', 'ੰ', 'ં', 'ଂ', 'ం', 'ಂ', 'ം', 'ං')
    private val visargas: Set<Char> = setOf('ः', 'ঃ', 'ઃ', 'ଃ', 'ః', 'ಃ', 'ഃ', 'ඃ')

    fun transliterate(run: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < run.length) {
            val ch = run[i]
            val stem = consonantStems[ch]
            if (stem != null) {
                val next = if (i + 1 < run.length) run[i + 1] else '\u0000'
                if (next == '़' || next == '਼') {
                    // Nukta-modified consonant
                    val afterNukta = if (i + 2 < run.length) run[i + 2] else '\u0000'
                    val modded = when (ch) {
                        'क', 'ਕ' -> "q"
                        'ख', 'ਖ' -> "kh"
                        'ग', 'ਗ' -> "gh"
                        'ज', 'ਜ' -> "z"
                        'फ', 'ਫ' -> "f"
                        'ड', 'ੜ' -> "r"
                        else -> stem
                    }
                    when {
                        afterNukta in viramas -> { sb.append(modded); i += 3 }
                        vowelMatras.containsKey(afterNukta) -> { sb.append(modded).append(vowelMatras[afterNukta]); i += 3 }
                        else -> { sb.append(modded).append('a'); i += 2 }
                    }
                    continue
                }
                when {
                    next in viramas -> {
                        sb.append(stem)
                        i += 2
                    }
                    vowelMatras.containsKey(next) -> {
                        sb.append(stem).append(vowelMatras[next])
                        i += 2
                    }
                    else -> {
                        val isWordEnd = (i + 1 == run.length) || !run[i + 1].isLetter()
                        if (isWordEnd && sb.length >= 2) {
                            sb.append(stem)
                        } else {
                            sb.append(stem).append('a')
                        }
                        i++
                    }
                }
            } else if (independentVowels.containsKey(ch)) {
                sb.append(independentVowels[ch])
                i++
            } else if (vowelMatras.containsKey(ch)) {
                sb.append(vowelMatras[ch])
                i++
            } else if (ch in nasals) {
                sb.append('n')
                i++
            } else if (ch in visargas) {
                sb.append('h')
                i++
            } else if (ch in viramas) {
                i++
            } else {
                sb.append(ch)
                i++
            }
        }
        return sb.toString()
    }
}

/**
 * Multilingual Poetic & Musical Idiom Memory + Chorus Normalization:
 * Ensures idiomatic song hooks translate naturally and identically across repeated choruses.
 */
private object LyricIdiomMemory {

    private val enIdioms: Map<String, String> = mapOf(
        "saranghae" to "I love you",
        "saranghaeyo" to "I love you",
        "bogo sipeo" to "I miss you",
        "bogosipeo" to "I miss you",
        "gwaenchana" to "It's okay",
        "aishiteru" to "I love you",
        "ai shiteru" to "I love you",
        "arigatou" to "Thank you",
        "sayonara" to "Goodbye",
        "wo ai ni" to "I love you",
        "xiang ni" to "I miss you",
        "te quiero" to "I love you",
        "te amo" to "I love you",
        "je t'aime" to "I love you",
        "ti amo" to "I love you",
        "ich liebe dich" to "I love you",
        "eu te amo" to "I love you",
        "mahal kita" to "I love you",
        "gihigugma tika" to "I love you",
        "ay-ayaten ka" to "I love you",
        "palangga ta ka" to "I love you",
        "kaluguran daka" to "I love you",
        "namomotan taka" to "I love you",
        "inaro taka" to "I love you",
        "habibi" to "My love",
        "habibti" to "My love",
        "ya habibi" to "Oh my love",
        "miyvarxar" to "I love you",
        "miyvarhar" to "I love you",
        "sirum em qez" to "I love you",
        "sirum em kez" to "I love you",
        "men seni suyemin" to "I love you",
        "ya lyublyu tebya" to "I love you",
        "ya tebe kokhayu" to "I love you",
        "s' agapo" to "I love you",
        "sagapo" to "I love you",
        "nakupenda" to "I love you",
        "ngiyakuthanda" to "I love you",
        "seni seviyorum" to "I love you",
        "anh yeu em" to "I love you",
        "em yeu anh" to "I love you",
        "aku cinta kamu" to "I love you",
        "chan rak thoe" to "I love you",
        "pom rak khun" to "I love you"
    )

    fun normalizeChorusKey(line: String): String = line
        .lowercase(Locale.US)
        .replace(Regex("[!?.,;:\"“”'’()\\[\\]~…-]+"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    fun lookupIdiom(line: String, targetLang: String): String? {
        if (!targetLang.equals("en", ignoreCase = true)) return null
        val norm = normalizeChorusKey(line)
        return enIdioms[norm]
    }
}

object LyricsTranslator {

    /**
     * Atomic single-line delimiter separating Line 2 (Pronunciation / Native Script / Baybayin)
     * from Line 3 (Target Translation) inside a single `[mm:ss.xx]` LRC line so
     * `LrcParser` never drops Line 3 when splitting synced files by newline.
     */
    const val TRILINE_DELIMITER = " ||| "

    @Volatile
    var activeTargetLanguageCode: String = "en"
        private set

    fun setActiveTargetLanguage(langCode: String) {
        val clean = langCode.trim()
        if (clean.isNotBlank()) {
            activeTargetLanguageCode = clean
        }
    }

    const val REGION_ALL = "All"
    const val REGION_GLOBAL = "Global Major"
    const val REGION_EUROPE = "Europe"
    const val REGION_EAST_ASIA = "East Asia"
    const val REGION_SOUTHEAST_ASIA = "Southeast Asia"
    const val REGION_CAUCASUS_TURKIC = "Caucasus & Turkic"
    const val REGION_MIDDLE_EAST = "Middle East"
    const val REGION_SOUTH_ASIA = "South Asia"
    const val REGION_PHILIPPINES = "Philippines"
    const val REGION_AFRICA = "Africa"
    const val REGION_AMERICAS_PACIFIC = "Americas & Pacific"

    val languageRegions: List<String> = listOf(
        REGION_GLOBAL,
        REGION_ALL,
        REGION_EUROPE,
        REGION_EAST_ASIA,
        REGION_SOUTHEAST_ASIA,
        REGION_CAUCASUS_TURKIC,
        REGION_MIDDLE_EAST,
        REGION_SOUTH_ASIA,
        REGION_PHILIPPINES,
        REGION_AFRICA,
        REGION_AMERICAS_PACIFIC
    )

    fun splitDualTranslation(raw: String): Pair<String, String> {
        val clean = raw.trim()
        if (clean.isBlank()) return "" to ""
        if (clean.contains("|||")) {
            val parts = clean.split("|||", limit = 2)
            return parts[0].trim() to parts.getOrNull(1).orEmpty().trim()
        }
        if (clean.contains('\n')) {
            val parts = clean.split('\n', limit = 2)
            return parts[0].trim() to parts.getOrNull(1).orEmpty().trim()
        }
        return "" to clean
    }

    val targetLanguages: List<TranslationLanguage> = listOf(
        // Top 32 global major languages
        TranslationLanguage("en", "English", "English", REGION_EUROPE, isGlobalMajor = true),
        TranslationLanguage("es", "Spanish", "Español", REGION_EUROPE, isGlobalMajor = true),
        TranslationLanguage("fr", "French", "Français", REGION_EUROPE, isGlobalMajor = true),
        TranslationLanguage("pt", "Portuguese", "Português", REGION_EUROPE, isGlobalMajor = true),
        TranslationLanguage("de", "German", "Deutsch", REGION_EUROPE, isGlobalMajor = true),
        TranslationLanguage("it", "Italian", "Italiano", REGION_EUROPE, isGlobalMajor = true),
        TranslationLanguage("ko", "Korean", "한국어", REGION_EAST_ASIA, isGlobalMajor = true),
        TranslationLanguage("ja", "Japanese", "日本語", REGION_EAST_ASIA, isGlobalMajor = true),
        TranslationLanguage("zh-CN", "Chinese (Simplified)", "简体中文", REGION_EAST_ASIA, isGlobalMajor = true),
        TranslationLanguage("zh-TW", "Chinese (Traditional)", "繁體中文", REGION_EAST_ASIA, isGlobalMajor = true),
        TranslationLanguage("ru", "Russian", "Русский", REGION_EUROPE, isGlobalMajor = true),
        TranslationLanguage("ar", "Arabic", "العربية", REGION_MIDDLE_EAST, isGlobalMajor = true),
        TranslationLanguage("hi", "Hindi", "हिन्दी", REGION_SOUTH_ASIA, isGlobalMajor = true),
        TranslationLanguage("id", "Indonesian", "Bahasa Indonesia", REGION_SOUTHEAST_ASIA, isGlobalMajor = true),
        TranslationLanguage("ms", "Malay", "Bahasa Melayu", REGION_SOUTHEAST_ASIA, isGlobalMajor = true),
        TranslationLanguage("th", "Thai", "ไทย", REGION_SOUTHEAST_ASIA, isGlobalMajor = true),
        TranslationLanguage("vi", "Vietnamese", "Tiếng Việt", REGION_SOUTHEAST_ASIA, isGlobalMajor = true),
        TranslationLanguage("tl", "Filipino / Tagalog", "Filipino", REGION_PHILIPPINES, isGlobalMajor = true),
        TranslationLanguage("tr", "Turkish", "Türkçe", REGION_CAUCASUS_TURKIC, isGlobalMajor = true),
        TranslationLanguage("nl", "Dutch", "Nederlands", REGION_EUROPE, isGlobalMajor = true),
        TranslationLanguage("pl", "Polish", "Polski", REGION_EUROPE, isGlobalMajor = true),
        TranslationLanguage("uk", "Ukrainian", "Українська", REGION_EUROPE, isGlobalMajor = true),
        TranslationLanguage("el", "Greek", "Ελληνικά", REGION_EUROPE, isGlobalMajor = true),
        TranslationLanguage("sv", "Swedish", "Svenska", REGION_EUROPE, isGlobalMajor = true),
        TranslationLanguage("ro", "Romanian", "Română", REGION_EUROPE, isGlobalMajor = true),
        TranslationLanguage("cs", "Czech", "Čeština", REGION_EUROPE, isGlobalMajor = true),
        TranslationLanguage("hu", "Hungarian", "Magyar", REGION_EUROPE, isGlobalMajor = true),
        TranslationLanguage("fa", "Persian", "فارسی", REGION_MIDDLE_EAST, isGlobalMajor = true),
        TranslationLanguage("iw", "Hebrew", "עברית", REGION_MIDDLE_EAST, isGlobalMajor = true),
        TranslationLanguage("bn", "Bengali", "বাংলা", REGION_SOUTH_ASIA, isGlobalMajor = true),
        TranslationLanguage("ur", "Urdu", "اردو", REGION_SOUTH_ASIA, isGlobalMajor = true),
        TranslationLanguage("sw", "Swahili", "Kiswahili", REGION_AFRICA, isGlobalMajor = true),

        // EUROPE
        TranslationLanguage("no", "Norwegian", "Norsk", REGION_EUROPE),
        TranslationLanguage("nb", "Norwegian Bokmål", "Bokmål", REGION_EUROPE),
        TranslationLanguage("nn", "Norwegian Nynorsk", "Nynorsk", REGION_EUROPE),
        TranslationLanguage("da", "Danish", "Dansk", REGION_EUROPE),
        TranslationLanguage("fi", "Finnish", "Suomi", REGION_EUROPE),
        TranslationLanguage("krl", "Karelian", "Karjala", REGION_EUROPE),
        TranslationLanguage("olo", "Livvi-Karelian", "Livvin kieli", REGION_EUROPE),
        TranslationLanguage("lud", "Ludic", "Lüüdin kiel'", REGION_EUROPE),
        TranslationLanguage("vep", "Veps", "Vepsän kel'", REGION_EUROPE),
        TranslationLanguage("vot", "Votic", "Vaďďa tšeeli", REGION_EUROPE),
        TranslationLanguage("izh", "Ingrian", "Ižoran keeli", REGION_EUROPE),
        TranslationLanguage("liv", "Livonian", "Līvõ kēļ", REGION_EUROPE),
        TranslationLanguage("fit", "Meänkieli", "Meänkieli", REGION_EUROPE),
        TranslationLanguage("fkv", "Kven", "Kainun kieli", REGION_EUROPE),
        TranslationLanguage("is", "Icelandic", "Íslenska", REGION_EUROPE),
        TranslationLanguage("fo", "Faroese", "Føroyskt", REGION_EUROPE),
        TranslationLanguage("se", "Northern Sami", "Davvisámegiella", REGION_EUROPE),
        TranslationLanguage("smn", "Inari Sami", "Anarâškielâ", REGION_EUROPE),
        TranslationLanguage("sms", "Skolt Sami", "Sääʹmǩiõll", REGION_EUROPE),
        TranslationLanguage("smj", "Lule Sami", "Julevsámegiella", REGION_EUROPE),
        TranslationLanguage("sma", "Southern Sami", "Åarjelsaemien", REGION_EUROPE),
        TranslationLanguage("sju", "Ume Sami", "Ubmejesámiengiälla", REGION_EUROPE),
        TranslationLanguage("sje", "Pite Sami", "Bidumsámegiella", REGION_EUROPE),
        TranslationLanguage("sjd", "Kildin Sami", "Кӣллт са̄мь кӣлл", REGION_EUROPE),
        TranslationLanguage("sjt", "Ter Sami", "Са̄мь кӣлл", REGION_EUROPE),
        TranslationLanguage("sia", "Akkala Sami", "А̄ккыль са̄мь кӣлл", REGION_EUROPE),
        TranslationLanguage("kl", "Greenlandic", "Kalaallisut", REGION_EUROPE),
        TranslationLanguage("sk", "Slovak", "Slovenčina", REGION_EUROPE),
        TranslationLanguage("bg", "Bulgarian", "Български", REGION_EUROPE),
        TranslationLanguage("sr", "Serbian", "Српски", REGION_EUROPE),
        TranslationLanguage("hr", "Croatian", "Hrvatski", REGION_EUROPE),
        TranslationLanguage("bs", "Bosnian", "Bosanski", REGION_EUROPE),
        TranslationLanguage("cnr", "Montenegrin", "Црногорски", REGION_EUROPE),
        TranslationLanguage("sl", "Slovenian", "Slovenščina", REGION_EUROPE),
        TranslationLanguage("mk", "Macedonian", "Македонски", REGION_EUROPE),
        TranslationLanguage("be", "Belarusian", "Беларуская", REGION_EUROPE),
        TranslationLanguage("rue", "Rusyn", "Русиньскый", REGION_EUROPE),
        TranslationLanguage("sq", "Albanian", "Shqip", REGION_EUROPE),
        TranslationLanguage("rup", "Aromanian", "Armãneashti", REGION_EUROPE),
        TranslationLanguage("ruq", "Megleno-Romanian", "Vlăhește", REGION_EUROPE),
        TranslationLanguage("ruo", "Istro-Romanian", "Vlășește", REGION_EUROPE),
        TranslationLanguage("et", "Estonian", "Eesti", REGION_EUROPE),
        TranslationLanguage("vro", "Võro", "Võro", REGION_EUROPE),
        TranslationLanguage("lv", "Latvian", "Latviešu", REGION_EUROPE),
        TranslationLanguage("ltg", "Latgalian", "Latgaļu", REGION_EUROPE),
        TranslationLanguage("lt", "Lithuanian", "Lietuvių", REGION_EUROPE),
        TranslationLanguage("sgs", "Samogitian", "Žemaitėška", REGION_EUROPE),
        TranslationLanguage("fy", "West Frisian", "Frysk", REGION_EUROPE),
        TranslationLanguage("frr", "North Frisian", "Nordfriisk", REGION_EUROPE),
        TranslationLanguage("stq", "Saterland Frisian", "Seeltersk", REGION_EUROPE),
        TranslationLanguage("lb", "Luxembourgish", "Lëtzebuergesch", REGION_EUROPE),
        TranslationLanguage("li", "Limburgish", "Limburgs", REGION_EUROPE),
        TranslationLanguage("vls", "West Flemish", "West-Vlams", REGION_EUROPE),
        TranslationLanguage("zea", "Zeelandic", "Zeêuws", REGION_EUROPE),
        TranslationLanguage("nds", "Low German", "Plattdüütsch", REGION_EUROPE),
        TranslationLanguage("bar", "Bavarian", "Boarisch", REGION_EUROPE),
        TranslationLanguage("gsw", "Swiss German", "Schwiizerdütsch", REGION_EUROPE),
        TranslationLanguage("ksh", "Colognian / Kölsch", "Ripoarisch", REGION_EUROPE),
        TranslationLanguage("pfl", "Palatine German", "Pälzisch", REGION_EUROPE),
        TranslationLanguage("pdc", "Pennsylvania German", "Deitsch", REGION_EUROPE),
        TranslationLanguage("swg", "Swabian", "Schwäbisch", REGION_EUROPE),
        TranslationLanguage("ga", "Irish", "Gaeilge", REGION_EUROPE),
        TranslationLanguage("gd", "Scottish Gaelic", "Gàidhlig", REGION_EUROPE),
        TranslationLanguage("sco", "Scots", "Scots", REGION_EUROPE),
        TranslationLanguage("cy", "Welsh", "Cymraeg", REGION_EUROPE),
        TranslationLanguage("br", "Breton", "Brezhoneg", REGION_EUROPE),
        TranslationLanguage("gv", "Manx", "Gaelg", REGION_EUROPE),
        TranslationLanguage("kw", "Cornish", "Kernewek", REGION_EUROPE),
        TranslationLanguage("eu", "Basque", "Euskara", REGION_EUROPE),
        TranslationLanguage("ca", "Catalan", "Català", REGION_EUROPE),
        TranslationLanguage("gl", "Galician", "Galego", REGION_EUROPE),
        TranslationLanguage("ast", "Asturian", "Asturianu", REGION_EUROPE),
        TranslationLanguage("ext", "Extremaduran", "Estremeñu", REGION_EUROPE),
        TranslationLanguage("mwl", "Mirandese", "Mirandés", REGION_EUROPE),
        TranslationLanguage("an", "Aragonese", "Aragonés", REGION_EUROPE),
        TranslationLanguage("oc", "Occitan", "Occitan", REGION_EUROPE),
        TranslationLanguage("frp", "Arpitan / Franco-Provençal", "Arpitan", REGION_EUROPE),
        TranslationLanguage("wa", "Walloon", "Walon", REGION_EUROPE),
        TranslationLanguage("pcd", "Picard", "Picard", REGION_EUROPE),
        TranslationLanguage("nrm", "Norman", "Nouormand", REGION_EUROPE),
        TranslationLanguage("co", "Corsican", "Corsu", REGION_EUROPE),
        TranslationLanguage("sc", "Sardinian", "Sardu", REGION_EUROPE),
        TranslationLanguage("scn", "Sicilian", "Sicilianu", REGION_EUROPE),
        TranslationLanguage("nap", "Neapolitan", "Napulitano", REGION_EUROPE),
        TranslationLanguage("vec", "Venetian", "Vèneto", REGION_EUROPE),
        TranslationLanguage("lij", "Ligurian", "Ligure", REGION_EUROPE),
        TranslationLanguage("lmo", "Lombard", "Lombard", REGION_EUROPE),
        TranslationLanguage("pms", "Piedmontese", "Piemontèis", REGION_EUROPE),
        TranslationLanguage("eml", "Emilian-Romagnol", "Emiliàn e rumagnòl", REGION_EUROPE),
        TranslationLanguage("fur", "Friulian", "Furlan", REGION_EUROPE),
        TranslationLanguage("lld", "Ladin", "Ladin", REGION_EUROPE),
        TranslationLanguage("rm", "Romansh", "Rumantsch", REGION_EUROPE),
        TranslationLanguage("mt", "Maltese", "Malti", REGION_EUROPE),
        TranslationLanguage("la", "Latin", "Latina", REGION_EUROPE),
        TranslationLanguage("grc", "Ancient Greek", "Ἀρχαία Ἑλληνική", REGION_EUROPE),
        TranslationLanguage("eo", "Esperanto", "Esperanto", REGION_EUROPE),
        TranslationLanguage("ia", "Interlingua", "Interlingua", REGION_EUROPE),
        TranslationLanguage("ie", "Interlingue", "Interlingue", REGION_EUROPE),
        TranslationLanguage("io", "Ido", "Ido", REGION_EUROPE),
        TranslationLanguage("vo", "Volapük", "Volapük", REGION_EUROPE),
        TranslationLanguage("jbo", "Lojban", "la .lojban.", REGION_EUROPE),
        TranslationLanguage("tok", "Toki Pona", "toki pona", REGION_EUROPE),
        TranslationLanguage("yi", "Yiddish", "ייִדיש", REGION_EUROPE),
        TranslationLanguage("lad", "Ladino", "Ladino", REGION_EUROPE),
        TranslationLanguage("rom", "Romani", "Romani čhib", REGION_EUROPE),
        TranslationLanguage("rmn", "Balkan Romani", "Romani", REGION_EUROPE),
        TranslationLanguage("rml", "Baltic Romani", "Romani", REGION_EUROPE),
        TranslationLanguage("rmf", "Kalo Finnish Romani", "Kaalengo tšimb", REGION_EUROPE),
        TranslationLanguage("hsb", "Upper Sorbian", "Hornjoserbšćina", REGION_EUROPE),
        TranslationLanguage("dsb", "Lower Sorbian", "Dolnoserbšćina", REGION_EUROPE),
        TranslationLanguage("csb", "Kashubian", "Kaszëbsczi", REGION_EUROPE),
        TranslationLanguage("szl", "Silesian", "Ślůnski", REGION_EUROPE),
        TranslationLanguage("pnt", "Pontic Greek", "Ποντιακά", REGION_EUROPE),
        TranslationLanguage("tsd", "Tsakonian", "Τσακωνικά", REGION_EUROPE),
        TranslationLanguage("gmy", "Cypriot Greek", "Κυπριακά", REGION_EUROPE),
        TranslationLanguage("cpg", "Cappadocian Greek", "Καππαδοκικά", REGION_EUROPE),
        TranslationLanguage("aln", "Gheg Albanian", "Gegnisht", REGION_EUROPE),
        TranslationLanguage("als", "Tosk Albanian", "Toskërisht", REGION_EUROPE),
        TranslationLanguage("aae", "Arbëresh", "Arbërisht", REGION_EUROPE),
        TranslationLanguage("aat", "Arvanitika", "Αρβανίτικα", REGION_EUROPE),
        TranslationLanguage("cim", "Cimbrian", "Zimbrisch", REGION_EUROPE),
        TranslationLanguage("mhn", "Mòcheno", "Bersntolerisch", REGION_EUROPE),
        TranslationLanguage("sli", "Lower Silesian", "Schläsch", REGION_EUROPE),
        TranslationLanguage("gos", "Gronings", "Grönnegs", REGION_EUROPE),
        TranslationLanguage("drt", "Drents", "Drèents", REGION_EUROPE),
        TranslationLanguage("twd", "Twents", "Twents", REGION_EUROPE),
        TranslationLanguage("act", "Achterhoeks", "Achterhooks", REGION_EUROPE),
        TranslationLanguage("wep", "Westphalian", "Westfäölsk", REGION_EUROPE),
        TranslationLanguage("sxu", "Upper Saxon", "Sächsisch", REGION_EUROPE),
        TranslationLanguage("vmf", "Main-Franconian", "Fränggisch", REGION_EUROPE),
        TranslationLanguage("rgn", "Romagnol", "Rumagnôl", REGION_EUROPE),
        TranslationLanguage("egl", "Emilian", "Emiliàn", REGION_EUROPE),
        TranslationLanguage("sdc", "Sassarese", "Sassaresu", REGION_EUROPE),
        TranslationLanguage("sdn", "Gallurese", "Gaddhuresu", REGION_EUROPE),
        TranslationLanguage("sro", "Campidanese Sardinian", "Sardu campidanesu", REGION_EUROPE),
        TranslationLanguage("src", "Logudorese Sardinian", "Sardu logudoresu", REGION_EUROPE),
        TranslationLanguage("ist", "Istriot", "Istrioto", REGION_EUROPE),
        TranslationLanguage("jut", "Jutish", "Jysk", REGION_EUROPE),
        TranslationLanguage("ovd", "Elfdalian", "Övdalsk", REGION_EUROPE),
        TranslationLanguage("gmq-osw", "Gutnish", "Gutamål", REGION_EUROPE),
        TranslationLanguage("wym", "Vilamovian", "Wymysiöeryś", REGION_EUROPE),
        TranslationLanguage("prg", "Old Prussian", "Prūsiskan", REGION_EUROPE),
        TranslationLanguage("cu", "Church Slavonic", "Словѣньскъ", REGION_EUROPE),
        TranslationLanguage("dlm", "Dalmatian", "Langhe dalmata", REGION_EUROPE),
        TranslationLanguage("fax", "Fala", "Fala", REGION_EUROPE),
        TranslationLanguage("gsc", "Gascon", "Gascon", REGION_EUROPE),
        TranslationLanguage("prv", "Provençal", "Provençau", REGION_EUROPE),
        TranslationLanguage("lnc", "Languedocien", "Lengadocian", REGION_EUROPE),
        TranslationLanguage("lms", "Limousin", "Lemosin", REGION_EUROPE),
        TranslationLanguage("auv", "Auvergnat", "Auvernhat", REGION_EUROPE),
        TranslationLanguage("gallo", "Gallo", "Galo", REGION_EUROPE),
        TranslationLanguage("val", "Valencian", "Valencià", REGION_EUROPE),
        TranslationLanguage("bal-ca", "Balearic Catalan", "Català balear", REGION_EUROPE),
        TranslationLanguage("es-AR", "Rioplatense Spanish", "Español rioplatense", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("es-MX", "Mexican Spanish", "Español mexicano", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("pt-BR", "Brazilian Portuguese", "Português do Brasil", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("fr-CA", "Canadian French", "Français canadien", REGION_AMERICAS_PACIFIC),

        // Caucasus, turkic & central asia
        TranslationLanguage("ka", "Georgian", "ქართული", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("xmf", "Mingrelian", "მარგალური", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("sva", "Svan", "ლუშნუ ნინ", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("lzz", "Laz", "ლაზური ნენა", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("hy", "Armenian", "Հայերեն", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("hyw", "Western Armenian", "Արեւմտահայերէն", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("kk", "Kazakh", "Қазақша", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("ce", "Chechen", "Нохчийн", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("inh", "Ingush", "ГӀалгӀай", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("az", "Azerbaijani", "Azərbaycanca", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("azb", "South Azerbaijani", "تۆرکجه", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("uz", "Uzbek", "Oʻzbekcha", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("kaa", "Karakalpak", "Qaraqalpaqsha", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("ky", "Kyrgyz", "Кыргызча", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("tg", "Tajik", "Тоҷикӣ", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("tk", "Turkmen", "Türkmençe", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("mn", "Mongolian", "Монгол", REGION_EAST_ASIA),
        TranslationLanguage("ug", "Uyghur", "ئۇيغۇرچە", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("tt", "Tatar", "Татарча", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("ba", "Bashkir", "Башҡортса", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("cv", "Chuvash", "Чӑвашла", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("sah", "Yakut (Sakha)", "Саха тыла", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("crh", "Crimean Tatar", "Qırımtatarca", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("gag", "Gagauz", "Gagauzça", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("krc", "Karachay-Balkar", "Къарачай-малкъар", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("kum", "Kumyk", "Къумукъ тил", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("nog", "Nogai", "Ногай тили", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("av", "Avar", "Авар мацӀ", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("lez", "Lezgian", "Лезги чӀал", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("dar", "Dargwa", "Дарган мез", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("lbe", "Lak", "Лакку маз", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("tab", "Tabasaran", "Табасаран чӀал", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("kbd", "Kabardian", "Адыгэбзэ", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("ady", "Adyghe", "Адыгабзэ", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("os", "Ossetian", "Ирон", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("ab", "Abkhaz", "Аԥсуа", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("tyv", "Tuvan", "Тыва дыл", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("alt", "Southern Altai", "Алтай тил", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("atv", "Northern Altai", "Түндүк Алтай", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("kjh", "Khakas", "Хакас тілі", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("cjs", "Shor", "Шор тили", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("bua", "Buryat", "Буряад хэлэн", REGION_EAST_ASIA),
        TranslationLanguage("xal", "Kalmyk", "Хальмг келн", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("udm", "Udmurt", "Удмурт кыл", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("kv", "Komi", "Коми кыв", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("koi", "Komi-Permyak", "Перем коми", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("mhr", "Meadow Mari", "Олык марий", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("mrj", "Hill Mari", "Кырык мары", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("myv", "Erzya", "Эрзянь кель", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("mdf", "Moksha", "Мокшень кяль", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("evn", "Evenki", "Эвэды̄", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("eve", "Even", "Эвэды", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("ckt", "Chukchi", "Ԓыгъоравэтԓьэн", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("yrk", "Nenets", "Ненэцяʼ вада", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("kca", "Khanty", "Хӑнты ясаң", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("mns", "Mansi", "Маньси латың", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("sgh", "Shughni", "Хуғну̊н", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("wbl", "Wakhi", "وخی", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("udi", "Udi", "Удин муз", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("rut", "Rutul", "МыхаӀбишды", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("tkr", "Tsakhur", "ЦӀаӀхна миз", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("agx", "Aghul", "Агъул чӀал", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("abq", "Abaza", "Абаза бызшва", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("dlg", "Dolgan", "Долган тыла", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("slr", "Salar", "Salırça", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("ybe", "Western Yugur", "Sarïg Yogïr", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("qxq", "Qashqai", "قشقایی", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("klj", "Khalaj", "خلجی", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("kpy", "Koryak", "Нымылан", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("niv", "Nivkh", "Нивхгу диф", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("ket", "Ket", "Остыганна ӄа'", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("sel", "Selkup", "Шӧльӄумыт әты", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("bbl", "Batsbi", "ბაცბური", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("kdr", "Karaim", "Къарай тили", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("uum", "Urum", "Урум тили", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("jct", "Krymchak", "Кърымчах тыльы", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("ani", "Andi", "ГӀандисезул мацӀ", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("ddo", "Tsez", "Цез мец", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("kap", "Bezhta", "Бежкьалас миц", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("kjj", "Khinalug", "Каьтш мицӀ", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("bdk", "Budukh", "Будад мез", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("kry", "Kryts", "КърыцӀ мез", REGION_CAUCASUS_TURKIC),

        // East & southeast asia
        TranslationLanguage("yue", "Cantonese", "粵語", REGION_EAST_ASIA),
        TranslationLanguage("nan", "Hokkien / Min Nan", "閩南語", REGION_EAST_ASIA),
        TranslationLanguage("hak", "Hakka", "客家語", REGION_EAST_ASIA),
        TranslationLanguage("wuu", "Wu Chinese (Shanghainese)", "吳語", REGION_EAST_ASIA),
        TranslationLanguage("gan", "Gan Chinese", "贛語", REGION_EAST_ASIA),
        TranslationLanguage("cdo", "Min Dong (Fuzhounese)", "閩東語", REGION_EAST_ASIA),
        TranslationLanguage("hsn", "Xiang Chinese", "湘語", REGION_EAST_ASIA),
        TranslationLanguage("cjy", "Jin Chinese", "晉語", REGION_EAST_ASIA),
        TranslationLanguage("czh", "Huizhou Chinese", "徽語", REGION_EAST_ASIA),
        TranslationLanguage("cpx", "Pu-Xian Min", "莆仙語", REGION_EAST_ASIA),
        TranslationLanguage("mnp", "Min Bei", "閩北語", REGION_EAST_ASIA),
        TranslationLanguage("lzh", "Classical Chinese", "文言", REGION_EAST_ASIA),
        TranslationLanguage("za", "Zhuang", "Vahcuengh", REGION_EAST_ASIA),
        TranslationLanguage("ii", "Sichuan Yi", "ꆈꌠꉙ", REGION_EAST_ASIA),
        TranslationLanguage("mnc", "Manchu", "ᠮᠠᠨᠵᡠ ᡤᡳᠰᡠᠨ", REGION_EAST_ASIA),
        TranslationLanguage("ryu", "Okinawan", "うちなーぐち", REGION_EAST_ASIA),
        TranslationLanguage("ain", "Ainu", "アイヌ・イタㇰ", REGION_EAST_ASIA),
        TranslationLanguage("jje", "Jeju", "제주말", REGION_EAST_ASIA),
        TranslationLanguage("jv", "Javanese", "Basa Jawa", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("su", "Sundanese", "Basa Sunda", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("mad", "Madurese", "Bhâsa Madhurâ", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("km", "Khmer", "ខ្មែរ", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("lo", "Lao", "ລາວ", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("nod", "Northern Thai (Lanna)", "คำเมือง", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("tts", "Isan", "ภาษาอีสาน", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("sou", "Southern Thai", "ภาษาใต้", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("my", "Burmese", "မြန်မာ", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("shn", "Shan", "လိၵ်ႈတႆး", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("mnw", "Mon", "ဘာသာမန်", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("rki", "Rakhine", "ရခိုင်", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("kac", "Jingpho / Kachin", "Jinghpaw", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("kar", "Karen", "ကညီကျိာ်", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("hmn", "Hmong", "Hmoob", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("ium", "Iu Mien", "Iu Mienh", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("ban", "Balinese", "Basa Bali", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("sas", "Sasak", "Base Sasak", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("ace", "Acehnese", "Acèh", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("min", "Minangkabau", "Baso Minang", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("bjn", "Banjar", "Bahasa Banjar", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("bug", "Buginese", "Basa Ugi", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("mak", "Makassarese", "Basa Mangkasara", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("gor", "Gorontalo", "Bahasa Hulontalo", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("nia", "Nias", "Li Niha", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("bew", "Betawi", "Bahasa Betawi", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("tet", "Tetum", "Tetun", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("bbc", "Batak Toba", "Hata Batak", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("btx", "Batak Karo", "Cakap Karo", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("bts", "Batak Simalungun", "Sahap Simalungun", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("btm", "Batak Mandailing", "Hata Mandailing", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("iba", "Iban", "Jaku Iban", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("dtp", "Kadazandusun", "Boros Dusun", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("cjm", "Cham", "ꨌꩌ", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("khb", "Tai Lü", "ᦅᧄᦑᦺᦟᦹᧉ", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("kjp", "Eastern Pwo Karen", "ဖၠုံ", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("ksw", "S'gaw Karen", "စှီၤ", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("tdd", "Tai Nüa", "ᥖᥭᥰᥖᥬᥳᥑᥨᥒᥰ", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("blt", "Tai Dam", "ꪼꪕꪒꪾ", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("lhu", "Lahu", "Lâhu", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("lis", "Lisu", "ꓡꓲ-ꓢꓴ", REGION_EAST_ASIA),
        TranslationLanguage("nxq", "Naxi", "Naqxi", REGION_EAST_ASIA),
        TranslationLanguage("bca", "Bai", "Baip", REGION_EAST_ASIA),
        TranslationLanguage("pcc", "Bouyei", "Haausqyaix", REGION_EAST_ASIA),
        TranslationLanguage("kmc", "Southern Dong", "Gaeml", REGION_EAST_ASIA),
        TranslationLanguage("ami", "Amis", "Pangcah", REGION_EAST_ASIA),
        TranslationLanguage("tay", "Atayal", "Tayal", REGION_EAST_ASIA),
        TranslationLanguage("pwn", "Paiwan", "Pinayuanan", REGION_EAST_ASIA),
        TranslationLanguage("bnn", "Bunun", "Bunun", REGION_EAST_ASIA),
        TranslationLanguage("trv", "Seediq / Truku", "Seediq", REGION_EAST_ASIA),
        TranslationLanguage("pyu", "Puyuma", "Pinuyumayan", REGION_EAST_ASIA),
        TranslationLanguage("dru", "Rukai", "Drekay", REGION_EAST_ASIA),
        TranslationLanguage("tsu", "Tsou", "Cou", REGION_EAST_ASIA),
        TranslationLanguage("tao", "Yami / Tao", "Cirin no Tao", REGION_EAST_ASIA),
        TranslationLanguage("kzg", "Kikai", "しまゆみた", REGION_EAST_ASIA),
        TranslationLanguage("mvi", "Miyako", "ミャークフツ", REGION_EAST_ASIA),
        TranslationLanguage("rys", "Yaeyama", "ヤイマムニ", REGION_EAST_ASIA),
        TranslationLanguage("yoi", "Yonaguni", "どぅなんむぬい", REGION_EAST_ASIA),
        TranslationLanguage("xug", "Kunigami", "山原言葉", REGION_EAST_ASIA),
        TranslationLanguage("tkn", "Toku-no-Shima", "シマグチ", REGION_EAST_ASIA),
        TranslationLanguage("ams", "Southern Amami-Oshima", "島口", REGION_EAST_ASIA),
        TranslationLanguage("okn", "Oki-no-Erabu", "島ムニ", REGION_EAST_ASIA),
        TranslationLanguage("yox", "Yoron", "ユンヌフトゥバ", REGION_EAST_ASIA),
        TranslationLanguage("mwf", "Murrinh-Patha", "Murrinh-Patha", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("wbp", "Warlpiri", "Warlpiri", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("pjt", "Pitjantjatjara", "Pitjantjatjara", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("rop", "Australian Kriol", "Kriol", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("zlm", "Malay (Standard)", "Bahasa Melayu", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("mfa", "Pattani Malay", "بهاس نايو", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("msi", "Sabah Malay", "Bahasa Melayu Sabah", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("abs", "Ambonese Malay", "Bahasa Ambon", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("xmm", "Manado Malay", "Bahasa Manado", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("mkn", "Kupang Malay", "Bahasa Kupang", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("pmy", "Papuan Malay", "Bahasa Melayu Papua", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("lbw", "Tolaki", "Tolaki", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("mqy", "Manggarai", "Tombo Manggarai", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("mwv", "Mentawai", "Mentawai", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("rej", "Rejang", "ꤺꥆꤰ꥓ ꤽꥍꤺꥏ", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("ljp", "Lampung", "Bahasa Lampung", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("osn", "Old Sundanese", "ᮘᮞ ᮞᮥᮔ᮪ᮓ", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("kaw", "Kawi / Old Javanese", "Bhāṣa Kawi", REGION_SOUTHEAST_ASIA),

        // Middle east & south asia
        TranslationLanguage("he", "Hebrew (ISO)", "עברית", REGION_MIDDLE_EAST),
        TranslationLanguage("arz", "Egyptian Arabic", "مصري", REGION_MIDDLE_EAST),
        TranslationLanguage("ary", "Moroccan Arabic (Darija)", "الدارجة", REGION_MIDDLE_EAST),
        TranslationLanguage("apc", "Levantine Arabic", "شامي", REGION_MIDDLE_EAST),
        TranslationLanguage("afb", "Gulf Arabic", "خليجي", REGION_MIDDLE_EAST),
        TranslationLanguage("acw", "Hejazi Arabic", "حجازي", REGION_MIDDLE_EAST),
        TranslationLanguage("aeb", "Tunisian Arabic", "تونسي", REGION_MIDDLE_EAST),
        TranslationLanguage("acm", "Mesopotamian Arabic", "عراقي", REGION_MIDDLE_EAST),
        TranslationLanguage("apd", "Sudanese Arabic", "سوداني", REGION_MIDDLE_EAST),
        TranslationLanguage("arq", "Algerian Arabic", "جزائري", REGION_MIDDLE_EAST),
        TranslationLanguage("ayl", "Libyan Arabic", "ليبي", REGION_MIDDLE_EAST),
        TranslationLanguage("ayn", "Sanaani Arabic", "صنعاني", REGION_MIDDLE_EAST),
        TranslationLanguage("acx", "Omani Arabic", "عماني", REGION_MIDDLE_EAST),
        TranslationLanguage("abh", "Tajiki Arabic", "عربي", REGION_MIDDLE_EAST),
        TranslationLanguage("ku", "Kurdish (Kurmanji)", "Kurdî", REGION_MIDDLE_EAST),
        TranslationLanguage("ckb", "Kurdish (Sorani)", "کوردیی ناوەندی", REGION_MIDDLE_EAST),
        TranslationLanguage("sdh", "Southern Kurdish", "کوردیی خوارگ", REGION_MIDDLE_EAST),
        TranslationLanguage("zza", "Zazaki", "Zazaki", REGION_MIDDLE_EAST),
        TranslationLanguage("glk", "Gilaki", "گیلکی", REGION_MIDDLE_EAST),
        TranslationLanguage("mzn", "Mazanderani", "مازرونی", REGION_MIDDLE_EAST),
        TranslationLanguage("tly", "Talysh", "Tolışə zıvon", REGION_MIDDLE_EAST),
        TranslationLanguage("lrc", "Northern Luri", "لۊری شومالی", REGION_MIDDLE_EAST),
        TranslationLanguage("luz", "Southern Luri", "لری بختیاری", REGION_MIDDLE_EAST),
        TranslationLanguage("prs", "Dari", "دری", REGION_MIDDLE_EAST),
        TranslationLanguage("ps", "Pashto", "پښتو", REGION_MIDDLE_EAST),
        TranslationLanguage("syr", "Syriac / Aramaic", "ܣܘܪܝܝܐ", REGION_MIDDLE_EAST),
        TranslationLanguage("aii", "Assyrian Neo-Aramaic", "ܣܘܪܝܬ", REGION_MIDDLE_EAST),
        TranslationLanguage("cld", "Chaldean Neo-Aramaic", "ܣܘܪܝܬ", REGION_MIDDLE_EAST),
        TranslationLanguage("tru", "Turoyo", "ܛܘܪܝܐ", REGION_MIDDLE_EAST),
        TranslationLanguage("mid", "Mandaic", "ࡀࡓࡀࡌࡀࡉࡀ", REGION_MIDDLE_EAST),
        TranslationLanguage("sd", "Sindhi", "سنڌي", REGION_SOUTH_ASIA),
        TranslationLanguage("bal", "Balochi", "بلوچی", REGION_SOUTH_ASIA),
        TranslationLanguage("bgn", "Western Balochi", "بلوچی", REGION_SOUTH_ASIA),
        TranslationLanguage("brh", "Brahui", "براہوئی", REGION_SOUTH_ASIA),
        TranslationLanguage("pa", "Punjabi (Gurmukhi)", "ਪੰਜਾਬੀ", REGION_SOUTH_ASIA),
        TranslationLanguage("pnb", "Punjabi (Shahmukhi)", "پنجابی", REGION_SOUTH_ASIA),
        TranslationLanguage("skr", "Saraiki", "سرائیکی", REGION_SOUTH_ASIA),
        TranslationLanguage("hno", "Hindko", "ہندکو", REGION_SOUTH_ASIA),
        TranslationLanguage("gu", "Gujarati", "ગુજરાતી", REGION_SOUTH_ASIA),
        TranslationLanguage("mr", "Marathi", "मराठी", REGION_SOUTH_ASIA),
        TranslationLanguage("ta", "Tamil", "தமிழ்", REGION_SOUTH_ASIA),
        TranslationLanguage("te", "Telugu", "తెలుగు", REGION_SOUTH_ASIA),
        TranslationLanguage("kn", "Kannada", "ಕನ್ನಡ", REGION_SOUTH_ASIA),
        TranslationLanguage("ml", "Malayalam", "മലയാളം", REGION_SOUTH_ASIA),
        TranslationLanguage("tcy", "Tulu", "ತುಳು", REGION_SOUTH_ASIA),
        TranslationLanguage("kfa", "Kodava", "ಕೊಡವ", REGION_SOUTH_ASIA),
        TranslationLanguage("si", "Sinhala", "සිංහල", REGION_SOUTH_ASIA),
        TranslationLanguage("ne", "Nepali", "नेपाली", REGION_SOUTH_ASIA),
        TranslationLanguage("new", "Newari", "नेपाल भाषा", REGION_SOUTH_ASIA),
        TranslationLanguage("or", "Odia", "ଓଡ଼ିଆ", REGION_SOUTH_ASIA),
        TranslationLanguage("as", "Assamese", "অসমীয়া", REGION_SOUTH_ASIA),
        TranslationLanguage("bpy", "Bishnupriya Manipuri", "বিষ্ণুপ্রিয়া মণিপুরী", REGION_SOUTH_ASIA),
        TranslationLanguage("syl", "Sylheti", "ꠍꠤꠟꠐꠤ", REGION_SOUTH_ASIA),
        TranslationLanguage("ctg", "Chittagonian", "চাঁটগাঁইয়া", REGION_SOUTH_ASIA),
        TranslationLanguage("dv", "Dhivehi", "ދިވެހި", REGION_SOUTH_ASIA),
        TranslationLanguage("sa", "Sanskrit", "संस्कृतम्", REGION_SOUTH_ASIA),
        TranslationLanguage("pi", "Pali", "पाळि", REGION_SOUTH_ASIA),
        TranslationLanguage("bho", "Bhojpuri", "भोजपुरी", REGION_SOUTH_ASIA),
        TranslationLanguage("mai", "Maithili", "मैथिली", REGION_SOUTH_ASIA),
        TranslationLanguage("awa", "Awadhi", "अवधी", REGION_SOUTH_ASIA),
        TranslationLanguage("mag", "Magahi", "मगही", REGION_SOUTH_ASIA),
        TranslationLanguage("hne", "Chhattisgarhi", "छत्तीसगढ़ी", REGION_SOUTH_ASIA),
        TranslationLanguage("raj", "Rajasthani", "राजस्थानी", REGION_SOUTH_ASIA),
        TranslationLanguage("mwr", "Marwari", "मारवाड़ी", REGION_SOUTH_ASIA),
        TranslationLanguage("bgc", "Haryanvi", "हरियाणवी", REGION_SOUTH_ASIA),
        TranslationLanguage("doi", "Dogri", "डोगरी", REGION_SOUTH_ASIA),
        TranslationLanguage("kok", "Konkani", "कोंकणी", REGION_SOUTH_ASIA),
        TranslationLanguage("ks", "Kashmiri", "کٲشُر", REGION_SOUTH_ASIA),
        TranslationLanguage("lus", "Mizo", "Mizo ṭawng", REGION_SOUTH_ASIA),
        TranslationLanguage("kha", "Khasi", "Ka Ktien Khasi", REGION_SOUTH_ASIA),
        TranslationLanguage("grt", "Garo", "A·chik", REGION_SOUTH_ASIA),
        TranslationLanguage("brx", "Bodo", "बड़ो", REGION_SOUTH_ASIA),
        TranslationLanguage("sat", "Santali", "ᱥᱟᱱᱛᱟᱲᱤ", REGION_SOUTH_ASIA),
        TranslationLanguage("mni-Mtei", "Meiteilon (Manipuri)", "ꯃꯩꯇꯩꯂꯣꯟ", REGION_SOUTH_ASIA),
        TranslationLanguage("bo", "Tibetan", "བོད་སྐད", REGION_EAST_ASIA),
        TranslationLanguage("dz", "Dzongkha", "རྫོང་ཁ", REGION_SOUTH_ASIA),
        TranslationLanguage("kfr", "Kachchi", "કચ્છી", REGION_SOUTH_ASIA),
        TranslationLanguage("gbm", "Garhwali", "गढ़वळि", REGION_SOUTH_ASIA),
        TranslationLanguage("kfy", "Kumaoni", "कुमाऊँनी", REGION_SOUTH_ASIA),
        TranslationLanguage("scl", "Shina", "ݜینا", REGION_SOUTH_ASIA),
        TranslationLanguage("khw", "Khowar", "کھوار", REGION_SOUTH_ASIA),
        TranslationLanguage("bft", "Balti", "بلتی", REGION_SOUTH_ASIA),
        TranslationLanguage("bsk", "Burushaski", "بروشسکی", REGION_SOUTH_ASIA),
        TranslationLanguage("rhg", "Rohingya", "𐴌𐴟𐴇𐴥𐴝𐴚𐴒𐴙𐴝", REGION_SOUTH_ASIA),
        TranslationLanguage("unr", "Mundari", "मुंडारी", REGION_SOUTH_ASIA),
        TranslationLanguage("hoc", "Ho", "𑢹𑣉𑣉", REGION_SOUTH_ASIA),
        TranslationLanguage("kru", "Kurukh", "कुड़ुख़", REGION_SOUTH_ASIA),
        TranslationLanguage("gon", "Gondi", "गोंडी", REGION_SOUTH_ASIA),
        TranslationLanguage("bhb", "Bhili", "भीली", REGION_SOUTH_ASIA),
        TranslationLanguage("bra", "Braj", "ब्रज भाषा", REGION_SOUTH_ASIA),
        TranslationLanguage("bns", "Bundeli", "बुंदेली", REGION_SOUTH_ASIA),
        TranslationLanguage("bfy", "Bagheli", "बघेली", REGION_SOUTH_ASIA),
        TranslationLanguage("anp", "Angika", "अंगिका", REGION_SOUTH_ASIA),
        TranslationLanguage("taj", "Tamang", "तामाङ", REGION_SOUTH_ASIA),
        TranslationLanguage("lif", "Limbu", "ᤕᤠᤰᤌᤢᤱ", REGION_SOUTH_ASIA),
        TranslationLanguage("lep", "Lepcha", "ᰛᰩᰵ", REGION_SOUTH_ASIA),
        TranslationLanguage("sip", "Sikkimese / Bhutia", "འབྲས་ལྗོངས་སྐད", REGION_SOUTH_ASIA),
        TranslationLanguage("lbj", "Ladakhi", "ལ་དྭགས་སྐད", REGION_SOUTH_ASIA),
        TranslationLanguage("trp", "Kokborok", "ককবরক", REGION_SOUTH_ASIA),
        TranslationLanguage("njz", "Nyishi", "Nyishi", REGION_SOUTH_ASIA),
        TranslationLanguage("adi", "Adi", "Adi", REGION_SOUTH_ASIA),
        TranslationLanguage("njo", "Ao Naga", "Ao", REGION_SOUTH_ASIA),
        TranslationLanguage("njm", "Angami", "Tenyidie", REGION_SOUTH_ASIA),
        TranslationLanguage("bfq", "Badaga", "படகு", REGION_SOUTH_ASIA),
        TranslationLanguage("iru", "Irula", "இருளா", REGION_SOUTH_ASIA),
        TranslationLanguage("kfb", "Northwestern Kolami", "కోలామి", REGION_SOUTH_ASIA),
        TranslationLanguage("sck", "Sadri / Nagpuri", "सादरी", REGION_SOUTH_ASIA),

        // PHILIPPINES
        TranslationLanguage("ilo", "Ilocano", "Ilokano", REGION_PHILIPPINES),
        TranslationLanguage("ceb", "Cebuano / Bisaya", "Binisaya", REGION_PHILIPPINES),
        TranslationLanguage("hil", "Hiligaynon / Ilonggo", "Hiligaynon", REGION_PHILIPPINES),
        TranslationLanguage("war", "Waray-Waray", "Winaray", REGION_PHILIPPINES),
        TranslationLanguage("pam", "Kapampangan", "Kapampangan", REGION_PHILIPPINES),
        TranslationLanguage("bik", "Bikol", "Bikolano", REGION_PHILIPPINES),
        TranslationLanguage("pag", "Pangasinan", "Pangasinense", REGION_PHILIPPINES),
        TranslationLanguage("mrw", "Maranao", "Mëranaw", REGION_PHILIPPINES),
        TranslationLanguage("tsg", "Tausug", "Bahasa Sūg", REGION_PHILIPPINES),
        TranslationLanguage("cbk", "Chavacano", "Chavacano", REGION_PHILIPPINES),
        TranslationLanguage("kne", "Kankanaey", "Kankanaey", REGION_PHILIPPINES),
        TranslationLanguage("ibl", "Ibaloi", "Ibaloi", REGION_PHILIPPINES),
        TranslationLanguage("krj", "Kinaray-a", "Kinaray-a", REGION_PHILIPPINES),
        TranslationLanguage("mdh", "Maguindanaon", "Maguindanaon", REGION_PHILIPPINES),
        TranslationLanguage("akl", "Aklanon", "Akeanon", REGION_PHILIPPINES),
        TranslationLanguage("ivv", "Ivatan", "Chirin nu Ibatan", REGION_PHILIPPINES),
        TranslationLanguage("ibg", "Ibanag", "Ibanag", REGION_PHILIPPINES),
        TranslationLanguage("ifb", "Ifugao", "Ifugao", REGION_PHILIPPINES),
        TranslationLanguage("ifu", "Tuwali Ifugao", "Tuwali", REGION_PHILIPPINES),
        TranslationLanguage("kqe", "Kalagan", "Kalagan", REGION_PHILIPPINES),
        TranslationLanguage("yka", "Yakan", "Yakan", REGION_PHILIPPINES),
        TranslationLanguage("cps", "Capiznon", "Capiznon", REGION_PHILIPPINES),
        TranslationLanguage("msb", "Masbatenyo", "Minasbate", REGION_PHILIPPINES),
        TranslationLanguage("sgd", "Surigaonon", "Surigaonon", REGION_PHILIPPINES),
        TranslationLanguage("bno", "Bantoanon / Asi", "Asi", REGION_PHILIPPINES),
        TranslationLanguage("rol", "Romblomanon", "Romblomanon", REGION_PHILIPPINES),
        TranslationLanguage("sbl", "Sambal", "Sambali", REGION_PHILIPPINES),
        TranslationLanguage("itw", "Itawis", "Itawit", REGION_PHILIPPINES),
        TranslationLanguage("gad", "Gaddang", "Gaddang", REGION_PHILIPPINES),
        TranslationLanguage("ksc", "Kalinga", "Kalinga", REGION_PHILIPPINES),
        TranslationLanguage("bto", "Rinconada Bikol", "Rinconada", REGION_PHILIPPINES),
        TranslationLanguage("xsb", "Tinà Sambal", "Tinà", REGION_PHILIPPINES),
        TranslationLanguage("mbb", "Manobo", "Manobo", REGION_PHILIPPINES),
        TranslationLanguage("bla", "Blaan", "Blaan", REGION_PHILIPPINES),
        TranslationLanguage("tbl", "Tboli", "Tboli", REGION_PHILIPPINES),
        TranslationLanguage("sub", "Subanen", "Subanen", REGION_PHILIPPINES),
        TranslationLanguage("cyo", "Cuyonon", "Cuyonon", REGION_PHILIPPINES),
        TranslationLanguage("agz", "Mt. Iriga Agta", "Agta", REGION_PHILIPPINES),
        TranslationLanguage("bnc", "Bontok", "Finontok", REGION_PHILIPPINES),
        TranslationLanguage("isd", "Isnag", "Isnag", REGION_PHILIPPINES),
        TranslationLanguage("yog", "Yogad", "Yogad", REGION_PHILIPPINES),
        TranslationLanguage("mta", "Cotabato Manobo", "Manobo", REGION_PHILIPPINES),
        TranslationLanguage("sja", "Sama / Sinama", "Sinama", REGION_PHILIPPINES),
        TranslationLanguage("hnn", "Hanunoo", "Hanunó'o", REGION_PHILIPPINES),
        TranslationLanguage("tbw", "Tagbanwa", "Tagbanwa", REGION_PHILIPPINES),
        TranslationLanguage("plw", "Palawano", "Palawano", REGION_PHILIPPINES),
        TranslationLanguage("bku", "Buhid", "ᝊᝓᝑᝒ", REGION_PHILIPPINES),
        TranslationLanguage("kyk", "Kamayo", "Kinamayo", REGION_PHILIPPINES),
        TranslationLanguage("mry", "Mandaya", "Mandaya", REGION_PHILIPPINES),
        TranslationLanguage("msk", "Mansaka", "Mansaka", REGION_PHILIPPINES),
        TranslationLanguage("tiy", "Teduray", "Teduray", REGION_PHILIPPINES),
        TranslationLanguage("bya", "Batak (Palawan)", "Batak", REGION_PHILIPPINES),
        TranslationLanguage("cln", "Casiguran Dumagat", "Dumagat", REGION_PHILIPPINES),
        TranslationLanguage("itv", "Itbayat", "Ichbayaten", REGION_PHILIPPINES),
        TranslationLanguage("ebk", "Eastern Bontok", "Finallig", REGION_PHILIPPINES),
        TranslationLanguage("kgh", "Upper Tanudan Kalinga", "Kalinga", REGION_PHILIPPINES),
        TranslationLanguage("bln", "Southern Catanduanes Bikol", "Bikol", REGION_PHILIPPINES),
        TranslationLanguage("cts", "Northern Catanduanes Bikol", "Pandan Bikol", REGION_PHILIPPINES),
        TranslationLanguage("fbl", "West Albay Bikol", "Bikol", REGION_PHILIPPINES),
        TranslationLanguage("lbl", "Libon Bikol", "Libon", REGION_PHILIPPINES),
        TranslationLanguage("ubl", "Buhi'non Bikol", "Buhi'non", REGION_PHILIPPINES),
        TranslationLanguage("onh", "Onin / Onhan", "Onhan", REGION_PHILIPPINES),
        TranslationLanguage("kyn", "Northern Binukidnon", "Binukid", REGION_PHILIPPINES),
        TranslationLanguage("bkd", "Binukid", "Binukid", REGION_PHILIPPINES),
        TranslationLanguage("hvn", "Higaonon", "Higaonon", REGION_PHILIPPINES),
        TranslationLanguage("mmn", "Mamanwa", "Minamanwa", REGION_PHILIPPINES),
        TranslationLanguage("dgc", "Casiguran Agta", "Agta", REGION_PHILIPPINES),
        TranslationLanguage("smk", "Bolinao", "Binubolinao", REGION_PHILIPPINES),

        // AFRICA
        TranslationLanguage("am", "Amharic", "አማርኛ", REGION_AFRICA),
        TranslationLanguage("ti", "Tigrinya", "ትግርኛ", REGION_AFRICA),
        TranslationLanguage("om", "Oromo", "Afaan Oromoo", REGION_AFRICA),
        TranslationLanguage("so", "Somali", "Soomaali", REGION_AFRICA),
        TranslationLanguage("aa", "Afar", "Qafar af", REGION_AFRICA),
        TranslationLanguage("sid", "Sidamo", "Sidaamu Afoo", REGION_AFRICA),
        TranslationLanguage("wal", "Wolaytta", "Wolayttattuwaa", REGION_AFRICA),
        TranslationLanguage("ha", "Hausa", "Hausa", REGION_AFRICA),
        TranslationLanguage("yo", "Yoruba", "Yorùbá", REGION_AFRICA),
        TranslationLanguage("ig", "Igbo", "Asụsụ Igbo", REGION_AFRICA),
        TranslationLanguage("ibb", "Ibibio", "Ibibio", REGION_AFRICA),
        TranslationLanguage("efi", "Efik", "Efik", REGION_AFRICA),
        TranslationLanguage("tiv", "Tiv", "Tiv", REGION_AFRICA),
        TranslationLanguage("bin", "Edo", "Ẹ̀dó", REGION_AFRICA),
        TranslationLanguage("kr", "Kanuri", "Kanuri", REGION_AFRICA),
        TranslationLanguage("zu", "Zulu", "isiZulu", REGION_AFRICA),
        TranslationLanguage("xh", "Xhosa", "isiXhosa", REGION_AFRICA),
        TranslationLanguage("af", "Afrikaans", "Afrikaans", REGION_AFRICA),
        TranslationLanguage("mg", "Malagasy", "Malagasy", REGION_AFRICA),
        TranslationLanguage("rw", "Kinyarwanda", "Ikinyarwanda", REGION_AFRICA),
        TranslationLanguage("rn", "Kirundi", "Ikirundi", REGION_AFRICA),
        TranslationLanguage("sn", "Shona", "chiShona", REGION_AFRICA),
        TranslationLanguage("nd", "Northern Ndebele", "isiNdebele", REGION_AFRICA),
        TranslationLanguage("nr", "Southern Ndebele", "isiNdebele", REGION_AFRICA),
        TranslationLanguage("st", "Sesotho", "Sesotho", REGION_AFRICA),
        TranslationLanguage("tn", "Tswana", "Setswana", REGION_AFRICA),
        TranslationLanguage("nso", "Sepedi", "Sepedi", REGION_AFRICA),
        TranslationLanguage("ts", "Tsonga", "Xitsonga", REGION_AFRICA),
        TranslationLanguage("ss", "Swati", "siSwati", REGION_AFRICA),
        TranslationLanguage("ve", "Venda", "Tshivenḓa", REGION_AFRICA),
        TranslationLanguage("hz", "Herero", "Otjiherero", REGION_AFRICA),
        TranslationLanguage("ng", "Ndonga", "Oshindonga", REGION_AFRICA),
        TranslationLanguage("kj", "Kwanyama", "Oshikwanyama", REGION_AFRICA),
        TranslationLanguage("ny", "Chichewa", "Chichewa", REGION_AFRICA),
        TranslationLanguage("tum", "Tumbuka", "chiTumbuka", REGION_AFRICA),
        TranslationLanguage("bem", "Bemba", "Ichibemba", REGION_AFRICA),
        TranslationLanguage("loz", "Lozi", "Silozi", REGION_AFRICA),
        TranslationLanguage("toi", "Tonga (Zambia)", "Chitonga", REGION_AFRICA),
        TranslationLanguage("lg", "Luganda", "Luganda", REGION_AFRICA),
        TranslationLanguage("nyn", "Runyankore", "Runyankore", REGION_AFRICA),
        TranslationLanguage("cgg", "Rukiga", "Rukiga", REGION_AFRICA),
        TranslationLanguage("xog", "Lusoga", "Lusoga", REGION_AFRICA),
        TranslationLanguage("ach", "Acholi", "Lwo", REGION_AFRICA),
        TranslationLanguage("luo", "Luo", "Dholuo", REGION_AFRICA),
        TranslationLanguage("ki", "Kikuyu", "Gĩkũyũ", REGION_AFRICA),
        TranslationLanguage("kam", "Kamba", "Kikamba", REGION_AFRICA),
        TranslationLanguage("luy", "Luhya", "Luluhia", REGION_AFRICA),
        TranslationLanguage("mer", "Meru", "Kĩmĩĩru", REGION_AFRICA),
        TranslationLanguage("kln", "Kalenjin", "Kalenjin", REGION_AFRICA),
        TranslationLanguage("mas", "Maasai", "ɔl Maa", REGION_AFRICA),
        TranslationLanguage("din", "Dinka", "Thuɔŋjäŋ", REGION_AFRICA),
        TranslationLanguage("nus", "Nuer", "Thok Naath", REGION_AFRICA),
        TranslationLanguage("ln", "Lingala", "Lingála", REGION_AFRICA),
        TranslationLanguage("kg", "Kongo", "Kikongo", REGION_AFRICA),
        TranslationLanguage("lua", "Tshiluba", "Tshiluba", REGION_AFRICA),
        TranslationLanguage("sg", "Sango", "Sängö", REGION_AFRICA),
        TranslationLanguage("tw", "Twi", "Twi", REGION_AFRICA),
        TranslationLanguage("ak", "Akan", "Akan", REGION_AFRICA),
        TranslationLanguage("fat", "Fante", "Mfantse", REGION_AFRICA),
        TranslationLanguage("gaa", "Ga", "Gã", REGION_AFRICA),
        TranslationLanguage("ee", "Ewe", "Eʋegbe", REGION_AFRICA),
        TranslationLanguage("fon", "Fon", "Fɔngbe", REGION_AFRICA),
        TranslationLanguage("bm", "Bambara", "Bamanankan", REGION_AFRICA),
        TranslationLanguage("dyu", "Dyula", "Julakan", REGION_AFRICA),
        TranslationLanguage("mos", "Mossi", "Mooré", REGION_AFRICA),
        TranslationLanguage("wo", "Wolof", "Wolof", REGION_AFRICA),
        TranslationLanguage("ff", "Fulani", "Fulfulde", REGION_AFRICA),
        TranslationLanguage("sus", "Susu", "Sosoxui", REGION_AFRICA),
        TranslationLanguage("men", "Mende", "Mɛnde", REGION_AFRICA),
        TranslationLanguage("tem", "Temne", "KʌThemnɛ", REGION_AFRICA),
        TranslationLanguage("kri", "Krio", "Krio", REGION_AFRICA),
        TranslationLanguage("pcm", "Nigerian Pidgin", "Naijá", REGION_AFRICA),
        TranslationLanguage("wes", "Cameroonian Pidgin", "Kamtok", REGION_AFRICA),
        TranslationLanguage("gpe", "Ghanaian Pidgin", "Kru English", REGION_AFRICA),
        TranslationLanguage("mfe", "Mauritian Creole", "Kreol Morisien", REGION_AFRICA),
        TranslationLanguage("crs", "Seychellois Creole", "Kreol Seselwa", REGION_AFRICA),
        TranslationLanguage("kea", "Cape Verdean Creole", "Kabuverdianu", REGION_AFRICA),
        TranslationLanguage("rcf", "Réunion Creole", "Kréol Rényoné", REGION_AFRICA),
        TranslationLanguage("kab", "Kabyle", "Taqbaylit", REGION_AFRICA),
        TranslationLanguage("ber", "Tamazight / Berber", "ⵜⴰⵎⴰⵣⵉⵖⵜ", REGION_AFRICA),
        TranslationLanguage("tzm", "Central Atlas Tamazight", "ⵜⴰⵎⴰⵣⵉⵖⵜ", REGION_AFRICA),
        TranslationLanguage("shi", "Tachelhit", "ⵜⴰⵛⵍⵃⵉⵜ", REGION_AFRICA),
        TranslationLanguage("rif", "Riffian", "Tarifit", REGION_AFRICA),
        TranslationLanguage("taq", "Tamasheq", "ⵜⴰⵎⴰⵌⴰⵆ", REGION_AFRICA),
        TranslationLanguage("kmb", "Kimbundu", "Kimbundu", REGION_AFRICA),
        TranslationLanguage("umb", "Umbundu", "Umbundu", REGION_AFRICA),
        TranslationLanguage("srr", "Serer", "Seereer", REGION_AFRICA),
        TranslationLanguage("snk", "Soninke", "Sooninkanxanne", REGION_AFRICA),
        TranslationLanguage("mnk", "Mandinka", "Mandinkakango", REGION_AFRICA),
        TranslationLanguage("bci", "Baoulé", "Wawle", REGION_AFRICA),
        TranslationLanguage("dua", "Duala", "Duálá", REGION_AFRICA),
        TranslationLanguage("ewo", "Ewondo", "Ewondo", REGION_AFRICA),
        TranslationLanguage("bas", "Basaa", "ɓasaá", REGION_AFRICA),
        TranslationLanguage("yao", "Yao", "Chiyao", REGION_AFRICA),
        TranslationLanguage("vmw", "Makhuwa", "Emakhuwa", REGION_AFRICA),
        TranslationLanguage("seh", "Sena", "Cisena", REGION_AFRICA),
        TranslationLanguage("ndc", "Ndau", "ChiNdau", REGION_AFRICA),
        TranslationLanguage("cop", "Coptic", "ϯⲙⲉⲧⲣⲉⲙⲛ̀ⲭⲏⲙⲓ", REGION_AFRICA),
        TranslationLanguage("gez", "Ge'ez", "ግዕዝ", REGION_AFRICA),
        TranslationLanguage("had", "Hadiyya", "Hadiyyisa", REGION_AFRICA),
        TranslationLanguage("ktb", "Kambaata", "Kambaatissa", REGION_AFRICA),
        TranslationLanguage("gur", "Farefare / Gurenne", "Gurenɛ", REGION_AFRICA),
        TranslationLanguage("dag", "Dagbani", "Dagbanli", REGION_AFRICA),
        TranslationLanguage("kpo", "Ikposo", "Ikpɔsɔ", REGION_AFRICA),
        TranslationLanguage("ann", "Obolo", "Obolo", REGION_AFRICA),
        TranslationLanguage("igb", "Ebira", "Ebira", REGION_AFRICA),
        TranslationLanguage("nup", "Nupe", "Nupe", REGION_AFRICA),
        TranslationLanguage("urh", "Urhobo", "Urhobo", REGION_AFRICA),
        TranslationLanguage("its", "Itsekiri", "Itsekiri", REGION_AFRICA),

        // Americas & pacific
        TranslationLanguage("ht", "Haitian Creole", "Kreyòl Ayisyen", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("pap", "Papiamento", "Papiamentu", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("jam", "Jamaican Patois", "Patwa", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("srn", "Sranan Tongo", "Sranantongo", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("gcr", "Guianese Creole", "Kriyòl Gwiyannen", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("gcf", "Guadeloupean Creole", "Kreyòl Gwadloupéyen", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("acf", "Saint Lucian Creole", "Kwéyòl", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("bzj", "Belizean Kriol", "Bileez Kriol", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("gul", "Gullah", "Geechee", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("qu", "Quechua", "Runasimi", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("quz", "Cusco Quechua", "Qusqu Qhichwa", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("quy", "Ayacucho Quechua", "Chanka Qhichwa", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("qvi", "Imbabura Highland Quichua", "Kichwa", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("gn", "Guarani", "Avañe'ẽ", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("ay", "Aymara", "Aymar aru", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("arn", "Mapudungun", "Mapuzugun", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("nah", "Nahuatl", "Nāhuatl", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("nci", "Classical Nahuatl", "Nāhuatlahtōlli", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("yua", "Yucatec Maya", "Maaya T'aan", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("kek", "Q'eqchi'", "Q'eqchi'", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("quc", "K'iche'", "K'iche'", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("mam", "Mam", "Qyol Mam", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("tzj", "Tz'utujil", "Tz'utujil", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("cak", "Kaqchikel", "Kaqchikel", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("tzo", "Tzotzil", "Bats'i k'op", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("tzh", "Tzeltal", "Bats'il k'op", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("zap", "Zapotec", "Diidxazá", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("mix", "Mixtec", "Tu'un Savi", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("otm", "Otomi", "Hñähñu", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("tar", "Tarahumara", "Rarámuri", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("tsz", "Purépecha", "P'urhépecha", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("hch", "Huichol / Wixárika", "Wixárika", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("crn", "Cora", "Náayeri", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("yaq", "Yaqui", "Yoem Noki", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("guc", "Wayuu", "Wayuunaiki", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("shp", "Shipibo-Conibo", "Joni Konibo", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("ash", "Asháninka", "Asháninka", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("jiv", "Shuar", "Shuar Chicham", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("agr", "Aguaruna / Awajún", "Awajún", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("chr", "Cherokee", "ᏣᎳᎩ", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("nv", "Navajo", "Diné bizaad", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("iu", "Inuktitut", "ᐃᓄᒃᑎᑐᑦ", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("ike", "Eastern Canadian Inuktitut", "ᐃᓄᒃᑎᑐᑦ", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("ikt", "Inuinnaqtun", "Inuinnaqtun", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("ik", "Inupiaq", "Iñupiatun", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("esu", "Central Yup'ik", "Yugtun", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("cr", "Cree", "ᓀᐦᐃᔭᐍᐏᐣ", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("crk", "Plains Cree", "ᓀᐦᐃᔭᐍᐏᐣ", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("oj", "Ojibwe", "Anishinaabemowin", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("lkt", "Lakota", "Lakȟótiyapi", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("dak", "Dakota", "Dakhótiyapi", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("cho", "Choctaw", "Chahta'", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("cic", "Chickasaw", "Chikashshanompa'", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("mus", "Muscogee / Creek", "Mvskoke", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("moh", "Mohawk", "Kanien’kéha", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("chy", "Cheyenne", "Tsėhésenėstsestȯtse", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("bla-na", "Blackfoot", "Siksiká", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("arp", "Arapaho", "Hinónoʼeitíít", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("com", "Comanche", "Nʉmʉ Tekwapʉ̲", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("hop", "Hopi", "Hopilàvayi", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("zun", "Zuni", "Shiwi'ma", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("apw", "Western Apache", "Ndee biyati'", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("mic", "Mi'kmaq", "Míkmawísimk", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("den", "Slavey", "Dene Zhatıé", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("chp", "Chipewyan / Dene Suline", "Dënesųłıné", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("tli", "Tlingit", "Lingít", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("hai", "Haida", "X̱aat Kíl", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("mi", "Maori", "Te Reo Māori", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("sm", "Samoan", "Gagana Sāmoa", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("haw", "Hawaiian", "ʻŌlelo Hawaiʻi", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("fj", "Fijian", "Vosa Vakaviti", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("hif", "Fiji Hindi", "Fiji Baat", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("to", "Tongan", "Lea Faka-Tonga", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("ty", "Tahitian", "Reo Tahiti", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("rar", "Cook Islands Māori", "Māori Kūki 'Āirani", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("niu", "Niuean", "Ko e vagahau Niuē", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("rap", "Rapa Nui", "Vananga Rapa Nui", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("ch", "Chamorro", "Finu' Chamoru", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("tpi", "Tok Pisin", "Tok Pisin", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("bi", "Bislama", "Bislama", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("pis", "Pijin", "Pijin", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("ho", "Hiri Motu", "Hiri Motu", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("mh", "Marshallese", "Kajin M̧ajeļ", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("gil", "Gilbertese", "Taetae ni Kiribati", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("pau", "Palauan", "Tekoi er a Belau", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("tvl", "Tuvaluan", "Te Ggana Tuvalu", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("na", "Nauruan", "Dorerin Naoero", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("chk", "Chuukese", "Fosun Chuuk", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("pon", "Pohnpeian", "Lokaiahn Pohnpei", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("kos", "Kosraean", "Kosrae", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("yap", "Yapese", "Thin nu Wa'ab", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("wls", "Wallisian", "Fakaʻuvea", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("fud", "Futunan", "Fakafutuna", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("tkl", "Tokelauan", "Gagana Tokelau", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("rot", "Rotuman", "Fäeag Rotuma", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("mrq", "North Marquesan", "ʻEo ʻenana", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("mrv", "Mangarevan", "Reo Mangareva", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("frc", "Cajun French", "Français cadien", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("scu", "Shumcho", "Shumcho", REGION_SOUTH_ASIA),
        TranslationLanguage("bhd", "Bhadrawahi", "भद्रवाही", REGION_SOUTH_ASIA),
        TranslationLanguage("mjl", "Mandeali", "मंडयाली", REGION_SOUTH_ASIA),
        TranslationLanguage("kfs", "Bilaspuri", "बिलासपुरी", REGION_SOUTH_ASIA),
        TranslationLanguage("srx", "Sirmauri", "सिरमौरी", REGION_SOUTH_ASIA),
        TranslationLanguage("dhd", "Dhundari", "ढूंढाड़ी", REGION_SOUTH_ASIA),
        TranslationLanguage("mtr", "Mewari", "मेवाड़ी", REGION_SOUTH_ASIA),
        TranslationLanguage("swv", "Shekhawati", "शेखावाटी", REGION_SOUTH_ASIA),
        TranslationLanguage("wbr", "Wagdi", "वागड़ी", REGION_SOUTH_ASIA),
        TranslationLanguage("noj", "Nonuya", "Nonuya", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("cbs", "Cashinahua", "Hantxa Kuin", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("quh", "South Bolivian Quechua", "Qichwa", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("qup", "Southern Pastaza Quechua", "Inka", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("chd", "Highland Oaxaca Chontal", "Slijuala Xanuc'", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("tlc", "Yecuatla Totonac", "Tachihuiin", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("pua", "Western Highland Purepecha", "P'urhépecha", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("kjb", "Q'anjob'al", "Q'anjob'al", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("ixl", "Ixil", "Ixil", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("jac", "Popti' / Jakaltek", "Abxubal", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("agu", "Awakateko", "Qa'yol", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("usp", "Uspanteko", "Uspanteko", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("mop", "Mopán Maya", "Mopán", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("itz", "Itza'", "Itza'", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("lac", "Lacandon", "Jach-t'aan", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("chf", "Tabasco Chontal", "Yokot'an", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("ctu", "Chol", "Lak ty'añ", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("toj", "Tojolabal", "Tojol-ab'al", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("cab", "Garifuna", "Garífuna", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("car", "Carib / Kali'na", "Kari'nja", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("arw", "Arawak / Lokono", "Lokono", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("way", "Wayana", "Wayana", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("tri", "Trió", "Tiriyó", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("ako", "Akurio", "Akurio", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("srm", "Saramaccan", "Saamáka", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("djk", "Aukan / Ndyuka", "Okanisi", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("kea-cv", "Barlavento Kriolu", "Kriolu", REGION_AFRICA),
        TranslationLanguage("pov", "Guinea-Bissau Creole", "Kiriol", REGION_AFRICA),
        TranslationLanguage("cri", "Sãotomense", "Forro", REGION_AFRICA),
        TranslationLanguage("pre", "Principense", "Lung'Ie", REGION_AFRICA),
        TranslationLanguage("fab", "Fa d'Ambô", "Fá d'Ambô", REGION_AFRICA),
        TranslationLanguage("mzw", "Deg", "Deg", REGION_AFRICA),
        TranslationLanguage("vag", "Vagla", "Vagla", REGION_AFRICA),
        TranslationLanguage("cko", "Anufo", "Chokosi", REGION_AFRICA),
        TranslationLanguage("nzi", "Nzema", "Nzema", REGION_AFRICA),
        TranslationLanguage("any", "Anyin", "Anyin", REGION_AFRICA),
        TranslationLanguage("seh-mz", "Chisena", "Cisena", REGION_AFRICA),
        TranslationLanguage("nyu", "Nyungwe", "Chinyungwe", REGION_AFRICA),
        TranslationLanguage("rng", "Ronga", "Xironga", REGION_AFRICA),
        TranslationLanguage("tsc", "Tswa", "Xitswa", REGION_AFRICA),
        TranslationLanguage("cjk", "Chokwe", "Chokwe", REGION_AFRICA),
        TranslationLanguage("lun", "Lunda", "Chilunda", REGION_AFRICA),
        TranslationLanguage("luv", "Luvale", "Luvale", REGION_AFRICA),
        TranslationLanguage("kqn", "Kaonde", "Kiikaonde", REGION_AFRICA),
        TranslationLanguage("nyk", "Nyaneka", "Olunyaneka", REGION_AFRICA),
        TranslationLanguage("kck", "Kalanga", "Ikalanga", REGION_AFRICA),
        TranslationLanguage("nmq", "Nambya", "Chinambya", REGION_AFRICA),
        TranslationLanguage("twx", "Tewe", "Chitewe", REGION_AFRICA),
        TranslationLanguage("mxc", "Manyika", "Chimanyika", REGION_AFRICA)
    )

    val globalMajorLanguages: List<TranslationLanguage> by lazy {
        targetLanguages.filter { it.isGlobalMajor }
    }

    fun languagesForRegion(region: String): List<TranslationLanguage> = when (region) {
        REGION_GLOBAL -> globalMajorLanguages
        REGION_ALL -> targetLanguages
        else -> targetLanguages.filter { it.region.equals(region, ignoreCase = true) }
    }

    fun searchLanguages(query: String, region: String = REGION_ALL): List<TranslationLanguage> {
        val base = languagesForRegion(region)
        val q = query.trim().lowercase(Locale.US)
        if (q.isEmpty()) return base
        return base.filter { lang ->
            lang.label.lowercase(Locale.US).contains(q) ||
                lang.nativeName.lowercase(Locale.US).contains(q) ||
                lang.code.lowercase(Locale.US).contains(q) ||
                lang.region.lowercase(Locale.US).contains(q)
        }
    }

    fun languageEntryForCode(code: String): TranslationLanguage =
        targetLanguages.firstOrNull { it.code.equals(code, ignoreCase = true) }
            ?: TranslationLanguage(code, code.uppercase(Locale.US), code.uppercase(Locale.US), REGION_GLOBAL)

    val filipinoLangCodes = setOf(
        "tl", "fil", "ilo", "ceb", "hil", "war", "pam", "bik", "pag", "mrw", "tsg",
        "cbk", "kne", "ibl", "krj", "mdh", "akl", "ivv", "ibg", "ifb", "ifu", "kqe", "yka",
        "cps", "msb", "sgd", "bno", "rol", "sbl", "itw", "gad", "ksc", "bto", "xsb",
        "mbb", "bla", "tbl", "sub", "cyo", "agz", "bnc", "isd", "yog", "mta", "sja",
        "hnn", "tbw", "plw", "bku", "kyk", "mry", "msk", "tiy", "bya", "cln", "itv",
        "ebk", "kgh", "bln", "cts", "fbl", "lbl", "ubl", "onh", "kyn", "bkd", "hvn", "mmn", "dgc", "smk"
    )

    private val nonLatinScriptLangCodes = setOf(
        "kk", "ce", "inh", "av", "lez", "dar", "lbe", "tab", "kbd", "ady", "os", "ab", "ba", "cv",
        "sah", "hy", "hyw", "ka", "xmf", "sva", "lzz", "ru", "uk", "be", "rue", "bg", "sr", "cnr", "mk",
        "el", "grc", "pnt", "tsd", "gmy", "cpg", "ko", "jje", "ja", "zh-CN", "zh-TW", "zh", "yue", "nan",
        "hak", "wuu", "gan", "cdo", "hsn", "cjy", "czh", "cpx", "mnp", "lzh", "ii", "mnc", "ar", "arz", "ary", "apc",
        "afb", "acw", "aeb", "acm", "apd", "arq", "ayl", "ayn", "acx", "abh", "fa", "prs", "glk", "mzn", "lrc", "luz",
        "azb", "hi", "th", "nod", "tts", "sou", "iw", "he", "bn", "bpy", "syl", "ctg", "pa", "pnb",
        "skr", "hno", "gu", "mr", "ta", "te", "kn", "ml", "tcy", "kfa", "si", "ne", "new", "am",
        "ti", "ur", "ps", "ky", "tg", "mn", "km", "lo", "my", "shn", "mnw", "rki", "kar", "dv",
        "ug", "tt", "yi", "or", "as", "bo", "dz", "chr", "iu", "ike", "cr", "crk", "tyv", "alt", "atv", "kjh", "cjs",
        "bua", "xal", "udm", "kv", "koi", "mhr", "mrj", "myv", "mdf", "bho", "mai", "awa", "mag",
        "hne", "raj", "mwr", "bgc", "doi", "kok", "ks", "brx", "syr", "aii", "cld", "tru", "mid",
        "ber", "tzm", "shi", "sat", "mni-Mtei", "krc", "kum", "nog", "pi", "sa", "sd", "bal", "brh", "ckb", "sdh", "evn",
        "eve", "ckt", "yrk", "kca", "mns", "cjm", "khb", "kjp", "ksw", "tdd", "blt", "sgh", "wbl",
        "rut", "tkr", "agx", "abq", "dlg", "kpy", "niv", "ket", "sel", "lis", "rhg", "hoc", "taq",
        "cu", "bbl", "kdr", "uum", "jct", "cop", "gez", "bra", "bns", "bfy", "anp", "taj", "lif", "lep", "sip", "lbj"
    )

    /**
     * Expanded Polyglot Phrase & Token Lexicon for multi-language hooks,
     * festival choruses, international collaborations, and multilingual pop/EDM/Latin/Asian/European tracks.
     */
    private val polyglotSegmentLexicon: Map<String, PolyglotTokenEntry> = mapOf(
        // Spanish / Portuguese / Italian / French / Catalan / Romanian / Albanian
        "claridad" to PolyglotTokenEntry("es", "", "Brightness"),
        "alegria" to PolyglotTokenEntry("es", "", "Joy"),
        "alegría" to PolyglotTokenEntry("es", "", "Joy"),
        "luz" to PolyglotTokenEntry("es", "", "Light"),
        "amor" to PolyglotTokenEntry("es", "", "Love"),
        "corazon" to PolyglotTokenEntry("es", "", "Heart"),
        "corazón" to PolyglotTokenEntry("es", "", "Heart"),
        "vida" to PolyglotTokenEntry("es", "", "Life"),
        "fuego" to PolyglotTokenEntry("es", "", "Fire"),
        "bailar" to PolyglotTokenEntry("es", "", "Dance"),
        "esperanza" to PolyglotTokenEntry("es", "", "Hope"),
        "saudade" to PolyglotTokenEntry("pt", "", "Longing"),
        "paixao" to PolyglotTokenEntry("pt", "", "Passion"),
        "paixão" to PolyglotTokenEntry("pt", "", "Passion"),
        "illumina" to PolyglotTokenEntry("it", "", "Light"),
        "gioia" to PolyglotTokenEntry("it", "", "Joy"),
        "amore" to PolyglotTokenEntry("it", "", "Love"),
        "cuore" to PolyglotTokenEntry("it", "", "Heart"),
        "sogno" to PolyglotTokenEntry("it", "", "Dream"),
        "lumiere" to PolyglotTokenEntry("fr", "", "Light"),
        "lumière" to PolyglotTokenEntry("fr", "", "Light"),
        "joie" to PolyglotTokenEntry("fr", "", "Joy"),
        "amour" to PolyglotTokenEntry("fr", "", "Love"),
        "coeur" to PolyglotTokenEntry("fr", "", "Heart"),
        "cœur" to PolyglotTokenEntry("fr", "", "Heart"),
        "espoir" to PolyglotTokenEntry("fr", "", "Hope"),
        "dragoste" to PolyglotTokenEntry("ro", "", "Love"),
        "inima" to PolyglotTokenEntry("ro", "", "Heart"),
        "inimă" to PolyglotTokenEntry("ro", "", "Heart"),
        "dashuri" to PolyglotTokenEntry("sq", "", "Love"),
        "zemer" to PolyglotTokenEntry("sq", "", "Heart"),
        "zemër" to PolyglotTokenEntry("sq", "", "Heart"),
        "drite" to PolyglotTokenEntry("sq", "", "Light"),
        "dritë" to PolyglotTokenEntry("sq", "", "Light"),
        "shprese" to PolyglotTokenEntry("sq", "", "Hope"),
        "shpresë" to PolyglotTokenEntry("sq", "", "Hope"),

        // Philippine Regional Languages
        "kasanag" to PolyglotTokenEntry("hil", "", "Light"),
        "kasadya" to PolyglotTokenEntry("hil", "", "Joy"),
        "palangga" to PolyglotTokenEntry("hil", "", "Beloved"),
        "lamrag" to PolyglotTokenEntry("war", "", "Light"),
        "hinigugma" to PolyglotTokenEntry("war", "", "Beloved"),
        "kalipay" to PolyglotTokenEntry("ceb", "", "Joy"),
        "kahayag" to PolyglotTokenEntry("ceb", "", "Light"),
        "gugma" to PolyglotTokenEntry("ceb", "", "Love"),
        "sahaya" to PolyglotTokenEntry("tsg", "", "Light"),
        "kakuyagan" to PolyglotTokenEntry("tsg", "", "Joy"),
        "lasa" to PolyglotTokenEntry("tsg", "", "Love"),
        "raniag" to PolyglotTokenEntry("ilo", "", "Light"),
        "ragsak" to PolyglotTokenEntry("ilo", "", "Joy"),
        "ayat" to PolyglotTokenEntry("ilo", "", "Love"),
        "liwawa" to PolyglotTokenEntry("pag", "", "Light"),
        "liket" to PolyglotTokenEntry("pag", "", "Joy"),
        "aro" to PolyglotTokenEntry("pag", "", "Love"),
        "sigay" to PolyglotTokenEntry("mrw", "", "Light"),
        "lilini" to PolyglotTokenEntry("mrw", "", "Joy"),
        "liwanag" to PolyglotTokenEntry("tl", "", "Light"),
        "ligaya" to PolyglotTokenEntry("tl", "", "Joy"),
        "mahal" to PolyglotTokenEntry("tl", "", "Love"),
        "pag-asa" to PolyglotTokenEntry("tl", "", "Hope"),
        "pagibig" to PolyglotTokenEntry("tl", "", "Love"),
        "pag-ibig" to PolyglotTokenEntry("tl", "", "Love"),
        "tadhana" to PolyglotTokenEntry("tl", "", "Destiny"),
        "pangarap" to PolyglotTokenEntry("tl", "", "Dream"),
        "kaogmahan" to PolyglotTokenEntry("bik", "", "Joy"),
        "namomotan" to PolyglotTokenEntry("bik", "", "Beloved"),
        "sulu" to PolyglotTokenEntry("pam", "", "Light"),
        "sulu at ing tula" to PolyglotTokenEntry("pam", "", "Light and joy"),
        "kaluguran" to PolyglotTokenEntry("pam", "", "Love"),

        // Japanese / Chinese / Korean
        "kibou" to PolyglotTokenEntry("ja", "希望", "Hope"),
        "yorokobi" to PolyglotTokenEntry("ja", "喜び", "Joy"),
        "hikari" to PolyglotTokenEntry("ja", "光", "Light"),
        "ai" to PolyglotTokenEntry("ja", "愛", "Love"),
        "yume" to PolyglotTokenEntry("ja", "夢", "Dream"),
        "kokoro" to PolyglotTokenEntry("ja", "心", "Heart"),
        "mirai" to PolyglotTokenEntry("ja", "未来", "Future"),
        "yangguang" to PolyglotTokenEntry("zh-CN", "阳光", "Sunlight"),
        "xiyue" to PolyglotTokenEntry("zh-CN", "喜悦", "Joy"),
        "xiwang" to PolyglotTokenEntry("zh-CN", "希望", "Hope"),
        "aini" to PolyglotTokenEntry("zh-CN", "爱你", "Love you"),
        "bit" to PolyglotTokenEntry("ko", "빛", "Light"),
        "jeulgeoum" to PolyglotTokenEntry("ko", "즐거움", "Joy"),
        "sarang" to PolyglotTokenEntry("ko", "사랑", "Love"),
        "saranghae" to PolyglotTokenEntry("ko", "사랑해", "I love you"),
        "huimang" to PolyglotTokenEntry("ko", "희망", "Hope"),
        "kkum" to PolyglotTokenEntry("ko", "꿈", "Dream"),

        // Arabic / Hebrew / Persian / Turkish / Hindi / Thai / Indonesian
        "adwaa" to PolyglotTokenEntry("ar", "أضواء", "Lights"),
        "farah" to PolyglotTokenEntry("ar", "فرح", "Joy"),
        "noor" to PolyglotTokenEntry("ar", "نور", "Light"),
        "nur" to PolyglotTokenEntry("ar", "نور", "Light"),
        "habibi" to PolyglotTokenEntry("ar", "حبيبي", "My love"),
        "salam" to PolyglotTokenEntry("ar", "سلام", "Peace"),
        "amal" to PolyglotTokenEntry("ar", "أمل", "Hope"),
        "or" to PolyglotTokenEntry("iw", "אור", "Light"),
        "osher" to PolyglotTokenEntry("iw", "אושר", "Happiness"),
        "ahava" to PolyglotTokenEntry("iw", "אהבה", "Love"),
        "shalom" to PolyglotTokenEntry("iw", "שלום", "Peace"),
        "eshgh" to PolyglotTokenEntry("fa", "عشق", "Love"),
        "omid" to PolyglotTokenEntry("fa", "امید", "Hope"),
        "ask" to PolyglotTokenEntry("tr", "", "Love"),
        "aşk" to PolyglotTokenEntry("tr", "", "Love"),
        "umut" to PolyglotTokenEntry("tr", "", "Hope"),
        "isik" to PolyglotTokenEntry("tr", "", "Light"),
        "ışık" to PolyglotTokenEntry("tr", "", "Light"),
        "pyar" to PolyglotTokenEntry("hi", "प्यार", "Love"),
        "ishq" to PolyglotTokenEntry("hi", "इश्क़", "Love"),
        "roshni" to PolyglotTokenEntry("hi", "रोशनी", "Light"),
        "khushi" to PolyglotTokenEntry("hi", "ख़ुशी", "Happiness"),
        "cinta" to PolyglotTokenEntry("id", "", "Love"),
        "cahaya" to PolyglotTokenEntry("id", "", "Light"),
        "bahagia" to PolyglotTokenEntry("id", "", "Happiness"),
        "harapan" to PolyglotTokenEntry("id", "", "Hope"),

        // Georgian / Armenian / Slavic / Greek / African / Kazakh
        "sinatle" to PolyglotTokenEntry("ka", "სინათლე", "Light"),
        "sikharuli" to PolyglotTokenEntry("ka", "სიხარული", "Joy"),
        "siyvaruli" to PolyglotTokenEntry("ka", "სიყვარული", "Love"),
        "imedi" to PolyglotTokenEntry("ka", "იმედი", "Hope"),
        "luys" to PolyglotTokenEntry("hy", "լույս", "Light"),
        "urakhutyun" to PolyglotTokenEntry("hy", "ուրախություն", "Joy"),
        "ser" to PolyglotTokenEntry("hy", "սեր", "Love"),
        "huys" to PolyglotTokenEntry("hy", "հույս", "Hope"),
        "svitlo" to PolyglotTokenEntry("uk", "світло", "Light"),
        "radist" to PolyglotTokenEntry("uk", "радість", "Joy"),
        "nadiya" to PolyglotTokenEntry("uk", "надія", "Hope"),
        "svetlina" to PolyglotTokenEntry("mk", "светлина", "Light"),
        "radost" to PolyglotTokenEntry("mk", "радост", "Joy"),
        "ljubov" to PolyglotTokenEntry("mk", "љубов", "Love"),
        "svetlo" to PolyglotTokenEntry("sr", "светло", "Light"),
        "sreća" to PolyglotTokenEntry("sr", "срећа", "Happiness"),
        "ljubav" to PolyglotTokenEntry("sr", "љубав", "Love"),
        "agapi" to PolyglotTokenEntry("el", "αγάπη", "Love"),
        "fos" to PolyglotTokenEntry("el", "φως", "Light"),
        "elpida" to PolyglotTokenEntry("el", "ελπίδα", "Hope"),
        "upendo" to PolyglotTokenEntry("sw", "", "Love"),
        "furaha" to PolyglotTokenEntry("sw", "", "Joy"),
        "nuru" to PolyglotTokenEntry("sw", "", "Light"),
        "amani" to PolyglotTokenEntry("sw", "", "Peace"),
        "ubuntu" to PolyglotTokenEntry("zu", "", "Humanity"),
        "zhurek" to PolyglotTokenEntry("kk", "жүрек", "Heart"),
        "arman" to PolyglotTokenEntry("kk", "арман", "Dream"),
        "mahabbat" to PolyglotTokenEntry("kk", "махаббат", "Love")
    )

    // č, š, ž, ć, đ intentionally excluded so Serbian/Montenegrin/Macedonian reach Cyrillic restoration.
    // ä, ö, ü, ñ, ş, ğ, ı, ń, ú, ý intentionally excluded so Kazakh 2021 Latin reaches Cyrillic restoration.
    private val latinExclusiveDiacritics = setOf(
        'á', 'é', 'í', 'ó', 'à', 'è', 'ì', 'ò', 'ù', 'â', 'ê', 'î', 'ô', 'û',
        'ë', 'ï', 'ã', 'õ', 'ç', 'ß', 'å', 'ø', 'æ', 'ð', 'þ',
        'ł', 'ą', 'ę', 'ś', 'ź', 'ż', 'ř', 'ě', 'ů', 'ő', 'ű',
        'ă', 'ș', 'ț', 'ơ', 'ư', 'ệ', 'ộ', 'ả', 'ạ', 'ấ', 'ầ', 'ễ', 'ə'
    )

    private val inputToolsCodeMap = mapOf(
        "kk" to "kk-t-i0-und",
        "ce" to "ru-t-i0-und",
        "hy" to "hy-t-i0-und",
        "hyw" to "hy-t-i0-und",
        "ka" to "ka-t-i0-und",
        "ru" to "ru-t-i0-und",
        "uk" to "uk-t-i0-und",
        "be" to "be-t-i0-und",
        "bg" to "bg-t-i0-und",
        "sr" to "sr-t-i0-und",
        "cnr" to "sr-t-i0-und",
        "mk" to "mk-t-i0-und",
        "el" to "el-t-i0-und",
        "ar" to "ar-t-i0-und",
        "arz" to "ar-t-i0-und",
        "fa" to "fa-t-i0-und",
        "hi" to "hi-t-i0-und",
        "iw" to "he-t-i0-und",
        "he" to "he-t-i0-und",
        "yi" to "yi-t-i0-und",
        "bn" to "bn-t-i0-und",
        "ta" to "ta-t-i0-und",
        "te" to "te-t-i0-und",
        "kn" to "kn-t-i0-und",
        "ml" to "ml-t-i0-und",
        "mr" to "mr-t-i0-und",
        "gu" to "gu-t-i0-und",
        "pa" to "pa-t-i0-und",
        "ne" to "ne-t-i0-und",
        "si" to "si-t-i0-und",
        "ur" to "ur-t-i0-und",
        "am" to "am-t-i0-und",
        "ti" to "ti-t-i0-und",
        "th" to "th-t-i0-und",
        "km" to "km-t-i0-und",
        "lo" to "lo-t-i0-und",
        "my" to "my-t-i0-und",
        "ja" to "ja-t-i0-und",
        "ko" to "ko-t-i0-und",
        "zh-CN" to "zh-t-i0-pinyin",
        "zh" to "zh-t-i0-pinyin"
    )

    private val lingvaHosts = listOf(
        "https://lingva.ml",
        "https://lingva.lunar.icu",
        "https://translate.plausibility.cloud",
        "https://lingva.garudalinux.org"
    )

    private val translationCache = BoundedLruCache<String, String>(260)
    private val lineTranslationCache = BoundedLruCache<String, String>(3000)
    private val chorusTranslationCache = BoundedLruCache<String, String>(1200)
    private val romanizationCache = BoundedLruCache<String, String>(260)
    private val nativeScriptCache = BoundedLruCache<String, String>(3000)
    private val onlineLangDetectCache = BoundedLruCache<Int, String>(420)
    private val artistCountryCache = BoundedLruCache<String, String>(500)

    /**
     * Resolves an artist's actual Country of Origin (ISO 3166-1 alpha-2, e.g. "GE", "KR", "JP", "FI")
     * via cached MusicBrainz Artist lookup so romanized songs (like Georgian, Armenian, Kazakh, Greek,
     * Finnish, Serbian, Ukrainian) get exact country-aware language priors with zero cross-script bleed
     */
    fun resolveArtistCountryOnline(rawArtist: String): String {
        val cleanArtist = rawArtist
            .substringBefore(" feat.")
            .substringBefore(" ft.")
            .substringBefore(" &")
            .substringBefore(",")
            .trim()
        if (cleanArtist.length < 2 || cleanArtist.equals("Unknown Artist", ignoreCase = true) ||
            cleanArtist.equals("YouTube Music", ignoreCase = true)
        ) return ""
        val key = cleanArtist.lowercase(Locale.US)
        artistCountryCache[key]?.let { return it }

        val resolved = runCatching {
            val encoded = URLEncoder.encode("artist:\"$cleanArtist\"", "UTF-8")
            val req = Request.Builder()
                .url("https://musicbrainz.org/ws/2/artist/?query=$encoded&fmt=json&limit=3")
                .header("User-Agent", "BOUNZE/3.5 (https://github.com/minjeuuu/Bounze)")
                .header("Accept", "application/json")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching ""
                val artists = org.json.JSONObject(resp.body?.string().orEmpty()).optJSONArray("artists") ?: return@runCatching ""
                for (i in 0 until artists.length()) {
                    val obj = artists.optJSONObject(i) ?: continue
                    val score = obj.optInt("score", 0)
                    if (score < 72) continue
                    val directCountry = obj.optString("country", "").trim().uppercase(Locale.US)
                    if (directCountry.length == 2) return@runCatching directCountry
                    val areaIso = obj.optJSONObject("area")
                        ?.optJSONArray("iso-3166-1-codes")
                        ?.optString(0, "")
                        .orEmpty()
                        .trim()
                        .uppercase(Locale.US)
                    if (areaIso.length == 2) return@runCatching areaIso
                }
                ""
            }
        }.getOrDefault("")
        artistCountryCache[key] = resolved
        return resolved
    }

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
            .connectTimeout(3200, TimeUnit.MILLISECONDS)
            .readTimeout(4800, TimeUnit.MILLISECONDS)
            .callTimeout(6500, TimeUnit.MILLISECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .connectionPool(ConnectionPool(32, 5, TimeUnit.MINUTES))
            .build()
    }

    private val strongEnglishWords = setOf(
        "the", "and", "you", "that", "was", "for", "are", "with", "his", "they", "this",
        "have", "from", "one", "had", "word", "but", "not", "what", "all", "were", "when",
        "your", "can", "said", "there", "each", "which", "she", "how", "their", "will",
        "about", "out", "many", "then", "them", "these", "some", "her", "would", "make", "like",
        "into", "time", "has", "look", "two", "more", "write", "see", "way", "could", "my",
        "than", "been", "call", "who", "now", "find", "down", "day", "did", "get", "come",
        "made", "may", "love", "heart", "night", "never", "always", "know", "feel", "want",
        "gonna", "wanna", "gotta", "don't", "can't", "won't", "i'm", "you're", "we're", "it's",
        "they're", "that's", "there's", "didn't", "couldn't", "wouldn't", "shouldn't", "ain't",
        "let's", "what's", "who's", "where's", "how's", "i'll", "you'll", "we'll", "i've", "you've",
        "baby", "baddie", "ready", "yeah", "just", "here", "where", "why", "because", "through",
        "before", "after", "again", "still", "every", "forever", "tonight", "today", "tomorrow",
        "dream", "dreams", "world", "eyes", "hand", "hands", "mind", "soul", "light", "dark", "fire",
        "rain", "sky", "stars", "away", "back", "over", "under", "around", "inside", "outside",
        "without", "within", "everything", "nothing", "something", "someone", "everyone", "nobody",
        "myself", "yourself", "ourselves", "holding", "falling", "running", "dancing", "singing",
        "waiting", "thinking", "feeling", "looking", "trying", "crying", "breathing", "believing",
        "leave", "stay", "hold", "break", "shine", "fly", "fall", "rise", "burn", "fade", "hide",
        "tell", "told", "hear", "heard", "keep", "kept", "give", "gave", "take", "took",
        "found", "lose", "lost", "wait", "watch", "walk", "talk", "need", "wish", "hope", "miss",
        "only", "even", "much", "very", "really", "maybe", "almost", "already", "together", "alone",
        "hey", "hello", "bye", "goodbye", "okay", "alright", "please", "sorry", "thanks", "thank",
        "dance", "party", "move", "groove", "vibe", "queen", "king", "girl", "boy", "star", "stage",
        "beat", "rhythm", "music", "song", "sing", "voice", "sound", "clap", "jump", "body", "smile",
        "kiss", "touch", "mine", "yours", "stop", "play", "game", "show", "high", "low", "fast",
        "slow", "loud", "wild", "crazy", "sweet", "good", "bad", "best", "better", "right", "left",
        "hot", "cool", "real", "true", "free", "yes", "nope", "yep", "nah", "mama", "papa",
        "should", "must", "might", "while", "until", "since", "though", "enough", "little",
        "ever", "close", "open", "start", "begin", "end", "home", "life", "live", "alive", "dead",
        "strong", "weak", "deep", "far", "near", "long", "short", "bright", "shadow", "silence",
        "lullaby", "gravity", "pulling", "door", "key", "manifest", "manifesto"
    )

    private val shortEnglishWords = setOf(
        "i", "be", "we", "he", "us", "my", "is", "it", "of", "at", "by", "up", "go", "if", "or",
        "as", "on", "in", "to", "so", "no", "ok", "hi", "yo", "am", "do", "me", "an"
    )

    private val universalVocalTokens = setOf(
        "hey", "heyy", "yo", "yoo", "yooo", "oh", "ooh", "oooh", "ah", "aah", "aaah", "eh",
        "uh", "huh", "whoa", "woah", "yeah", "yea", "yay", "la", "na", "da", "ra", "pa", "ba",
        "ta", "ka", "ma", "ha", "ho", "hm", "hmm", "mmm", "shh", "tik", "tak", "tick", "tock",
        "boom", "bam", "pow", "dum", "bum", "cha", "ay", "ayy", "aye", "ey", "mama", "papa",
        "skrrt", "brr", "woo", "wooo", "uhh", "mmh"
    )

    private val exclusiveFilipinoContentMarkers = setOf(
        "puso", "pag-ibig", "pagibig", "liwanag", "ligaya", "hindi", "kailangan",
        "kailangang", "ngayon", "ngayong", "tadhana", "pangarap", "bituin", "salamat",
        "gugma", "kasingkasing", "palangga", "tagipusuon", "ayaten", "naragsak", "hinigugma",
        "namomotan", "kaluguran", "inaro", "mga", "nang", "ikaw", "ako", "tayo", "walang", "hanggan",
        "kahapon", "kailan", "bakit", "paano", "kahit", "habang", "hanggang", "patawad", "paalam"
    )

    private val nativeLatinLangHints: List<Pair<String, Set<String>>> = listOf(
        "sq" to setOf(
            "dëgjon", "degjon", "ushton", "lart", "çon", "con", "kjo", "muzikë", "muzike",
            "fto", "fton", "kërce", "kerce", "mua", "zemër", "zemer", "dashuri", "natë", "nate",
            "ditë", "dite", "gjithë", "gjithe", "shumë", "shume", "bashkë", "bashke", "botë", "bote",
            "ëndërr", "enderr", "dritë", "drite", "shpresë", "shprese", "shpirt", "këngë", "kenge",
            "vetëm", "vetem", "kurrë", "kurre", "gjithmonë", "gjithmone", "tani", "sot", "nesër", "neser",
            "pse", "kur", "ku", "kush", "çfarë", "cfare", "unë", "une", "ti", "ne", "ju", "ata",
            "meje", "teje", "së", "të", "në", "për", "per", "nga", "dhe", "por", "ose", "nuk", "s'ka"
        ),
        "tl" to setOf(
            "ang", "mga", "nang", "ako", "ikaw", "mahal", "hindi", "lang", "naman", "sana",
            "bakit", "paano", "puso", "tayo", "lahat", "walang", "hanggan", "araw", "gabi",
            "sinta", "giliw", "ngayon", "ngayong", "bukas", "kahit", "saan", "dito", "doon",
            "iyon", "kailangan", "kailangang", "kita", "mutya", "tadhana", "pangarap", "bituin",
            "langit", "mundo", "buhay", "salamat", "sayo", "akin", "iyong", "ating", "natin",
            "kung", "dahil", "habang", "pwede", "puede", "huwag", "wag", "kasi", "talaga",
            "parang", "tulad", "hanggang", "nakikita", "nadarama", "damdamin", "pagibig",
            "pag-ibig", "iniibig", "minamahal", "sinisinta", "sa'yo", "kayo", "siya", "nila",
            "namin", "atin", "liwanag", "ligaya", "nagmumula", "ikakalat", "sa", "ng", "na",
            "at", "ay", "ko", "mo", "ka", "para", "gawin", "kaming", "lilim", "nagningning",
            "mas", "isa't", "isa", "pasko", "pamilya", "kapwa", "pag-asang", "pag-asa",
            "sumisinag", "magdiriwang", "himala", "panibagong", "hinahanap", "kahapon",
            "dumaan", "dilim", "napuno", "mahigpit", "yakap", "pakawalan", "gabay", "landas"
        ),
        "ilo" to setOf(
            "siak", "sika", "ayat", "ayaten", "puso", "saan", "ngem", "ken", "iti", "dagiti",
            "rabii", "aldaw", "biag", "koma", "apay", "kasano", "amin", "awan", "ditoy",
            "diay", "ngamin", "napintas", "agsangit", "agayat", "bituen", "langit", "toy",
            "kanyak", "kenka", "tayo", "dakayo", "isu", "isuda", "naragsak", "naliday", "lagip",
            "raniag", "ragsak"
        ),
        "ceb" to setOf(
            "gugma", "kasingkasing", "dili", "unta", "ngano", "unsaon", "tanan", "walay",
            "adlaw", "gabii", "karon", "ugma", "bisan", "asa", "diri", "didto", "kinahanglan",
            "kalibutan", "bituon", "langit", "salamat", "higugma", "kanimo", "nako", "nimo",
            "akoa", "imoha", "atong", "among", "gyud", "jud", "kaayo", "ambot", "mingaw",
            "kahayag", "kalipay"
        ),
        "hil" to setOf(
            "palangga", "higugma", "tagipusuon", "indi", "tani", "ngaa", "paano", "tanan",
            "wala", "adlaw", "gab-i", "subong", "buwas", "bisan", "diin", "diri", "didto",
            "imo", "akon", "naton", "namon", "gid", "katama", "hidlaw", "kalibutan",
            "kasanag", "kasadya"
        ),
        "pam" to setOf(
            "yaku", "ika", "kaluguran", "pusu", "ali", "sana", "bakit", "makananu",
            "gana", "ala", "aldo", "bengi", "ngeni", "bukas", "agya", "nukarin", "keni",
            "keka", "kaku", "kekami", "kekayu", "salamat", "bie", "banwa", "sulu", "ing", "tula"
        ),
        "war" to setOf(
            "hinigugma", "kasingkasing", "diri", "unta", "kay-ano", "paunan-o", "ngatanan",
            "waray", "adlaw", "gab-i", "yana", "buwas", "bisan", "diin", "didi", "didto",
            "ha", "imo", "akon", "gud", "kalibutan", "bitoon", "lamrag"
        ),
        "bik" to setOf(
            "namomotan", "puso", "dai", "kuta", "tano", "paano", "gabos", "mayo",
            "aldaw", "banggi", "ngunyan", "aga", "maski", "sain", "digdi", "duman",
            "saimo", "sakuya", "buhay", "kinaban", "bitoon", "kaogmahan"
        ),
        "pag" to setOf(
            "siak", "sika", "aro", "inaro", "puso", "ag", "komon", "akin", "panon",
            "amin", "angapo", "agew", "labi", "natan", "nabuas", "anggano", "iner", "dia",
            "bilay", "mundo", "bitewen", "tawen", "liwawa", "liket"
        ),
        "ga" to setOf(
            "agus", "tá", "ta", "bhí", "bhi", "agam", "agat", "aige", "aici", "againn", "agaibh",
            "acu", "liom", "leat", "leis", "léi", "linn", "libh", "leo", "dom", "duit", "dó",
            "di", "dúinn", "daoibh", "dóibh", "grá", "gra", "croí", "croi", "oíche", "oiche",
            "lá", "laethanta", "abhaile", "éire", "eire", "éirinn", "eirinn", "amhrán", "amhran"
        ),
        "gd" to setOf(
            "agus", "tha", "bha", "agam", "agad", "aige", "aice", "againn", "agaibh", "aca",
            "leam", "leat", "leis", "leatha", "gaol", "cridhe", "oidhche", "latha", "dhachaigh"
        ),
        "cy" to setOf(
            "ac", "mae", "roedd", "bydd", "bod", "fy", "dy", "ein", "eich", "eu", "ydw", "wyt",
            "ydy", "ydyn", "ydych", "ddim", "ond", "fel", "pan", "ble", "sut", "pam", "pwy"
        ),
        "es" to setOf(
            "que", "para", "con", "por", "amor", "corazon", "corazón", "quiero", "tengo", "noche",
            "siempre", "nunca", "todo", "nada", "como", "cuando", "donde", "vida", "solo",
            "eres", "estoy", "contigo", "sin", "mas", "más", "pero", "sueno", "sueño", "cielo",
            "estrellas", "porque", "ahora", "tiempo", "ojos", "alma", "beso", "besos", "bailar",
            "claridad", "alegria", "alegría", "luz"
        ),
        "fr" to setOf(
            "je", "tu", "nous", "vous", "coeur", "cœur", "amour", "pour", "avec", "dans",
            "toujours", "jamais", "monde", "nuit", "jour", "rien", "tout", "mais",
            "suis", "veux", "pas", "plus", "sans", "reve", "rêve", "etoile", "étoile", "ciel",
            "lumiere", "lumière", "joie"
        ),
        "pt" to setOf(
            "voce", "você", "nao", "não", "meu", "teu", "coracao", "coração", "saudade", "sempre",
            "noite", "tudo", "nada", "quero", "agora", "aqui", "comigo", "contigo", "sou", "esta"
        ),
        "it" to setOf(
            "che", "non", "sono", "per", "amore", "cuore", "sempre", "notte", "tutto",
            "niente", "quando", "dove", "vita", "senza", "come", "voglio", "sei", "mio",
            "illumina", "gioia"
        ),
        "de" to setOf(
            "ich", "und", "nicht", "das", "ist", "dich", "mich", "liebe", "herz",
            "nacht", "immer", "wenn", "alles", "welt", "mein", "dein", "wir", "bist", "bin"
        ),
        "nl" to setOf(
            "ik", "jij", "wij", "niet", "het", "een", "hart", "liefde", "nacht",
            "altijd", "nooit", "alles", "niets", "met", "zonder", "voor", "maar", "droom"
        ),
        "sv" to setOf("jag", "du", "och", "inte", "det", "dig", "mig", "hjarta", "hjärta", "karlek", "kärlek"),
        "no" to setOf("jeg", "deg", "meg", "og", "ikke", "hjerte", "kjaerlighet", "kjærlighet", "natt", "alltid"),
        "da" to setOf("jeg", "dig", "mig", "og", "ikke", "hjerte", "kaerlighed", "kærlighed", "nat", "altid"),
        "fi" to setOf("mina", "minä", "sina", "sinä", "rakas", "rakkaus", "sydan", "sydän", "paiva", "päivä"),
        "pl" to setOf("ja", "ty", "nie", "jest", "serce", "milosc", "miłość", "noc", "dzien", "dzień", "grawitacja", "dzisiaj", "biegu", "gotowi", "życie", "zmieńmy", "szansy", "procent"),
        "cs" to setOf("jsem", "jsi", "jsme", "není", "srdce", "láska", "noc", "den", "vždy", "nikdy"),
        "hu" to setOf("vagy", "vagyok", "nem", "szív", "szerelem", "éjjel", "nap", "mindig", "soha"),
        "ca" to setOf("amb", "sense", "sempre", "mai", "tot", "res", "només", "però", "perquè", "quan"),
        "eu" to setOf("eta", "baina", "ere", "beti", "inoiz", "dena", "ezer", "bakarrik", "gabe", "bihotz"),
        "tr" to setOf("ben", "sen", "biz", "ask", "aşk", "kalp", "gece", "gun", "gün", "her", "hic", "hiç"),
        "az" to setOf("urek", "ürək", "sevgi", "gece", "gecə", "her", "hər", "hec", "heç", "deyil"),
        "ro" to setOf("eu", "noi", "inima", "inimă", "iubire", "noapte", "zi", "mereu", "niciodata"),
        "vi" to setOf("anh", "em", "yeu", "yêu", "thuong", "thương", "nho", "nhớ", "khong", "không"),
        "id" to setOf("aku", "kamu", "cinta", "hati", "tidak", "jangan", "selalu", "malam", "rindu"),
        "ms" to setOf("aku", "awak", "kau", "cinta", "hati", "tidak", "jangan", "sentiasa", "malam"),
        "sw" to setOf("mimi", "wewe", "sisi", "moyo", "upendo", "usiku", "siku", "daima", "nakupenda"),
        "ht" to setOf("mwen", "ou", "nou", "yo", "renmen", "kè", "lanmou", "toujou", "janm"),
        "af" to setOf("ek", "jy", "ons", "nie", "hart", "liefde", "nag", "altyd", "nooit"),
        "zu" to setOf("ngiyakuthanda", "uthando", "inhliziyo", "ubusuku", "ngoba", "mina", "wena"),
        "yo" to setOf("ife", "ifẹ", "okan", "ọkàn", "emi", "iwo", "olufe", "olùfẹ́", "ayo")
    )

    private val romanizedNonLatinLangHints: List<Pair<String, Set<String>>> = listOf(
        "kk" to setOf(
            // Kazakh 2021 Latin Alphabet & BGN/PCGN Romanization
            "qayta", "oralmas", "balalıq", "balalyq", "şağıñ", "şagyñ", "shagyn", "anaşıñnıñ",
            "anashynnyn", "jılwıñ", "jyluyn", "zhyluyn", "umıtpadıñ", "umytpadyn", "är", "ar",
            "küniñ", "kunin", "bügindey", "bugindey", "bolsın", "bolsyn", "qaşan", "qashan",
            "şwaqqa", "shuaqqa", "tolı", "toly", "kezderiñ", "kezderin", "esiñde", "esinde",
            "qalğan", "qalgan", "tağdırıñ", "tagdyryn", "öziñe", "ozine", "sen", "sender",
            "zhurek", "jurek", "zhuregim", "juregim", "arman", "armanym", "armanyng",
            "armanynnan", "alem", "alemdi", "mahabbat", "suyemin", "suiemin", "zhuldyz", "juldyz",
            "aspan", "omirim", "bakytty", "bakyt", "zhanym", "janym", "zhandy", "mening", "sening",
            "bolady", "bolsa", "bolmay", "kerek", "zhok", "zhoq", "birge", "alga", "algha",
            "zharq", "zharqyn", "zharyq", "qazaq", "kazak", "dostarym", "erkin", "qanat", "samga"
        ),
        "hy" to setOf(
            "sirts", "sirty", "sirum", "sirel", "sirelis", "sirov", "menq", "menk", "duq", "nranq",
            "qez", "kez", "indz", "dzez", "irar", "kianq", "kyanq", "kyank", "kyanqs", "luys",
            "luysy", "luysery", "gisher", "arev", "ashxarh", "ashkharh", "chka", "chkar", "chuni",
            "hogi", "hogis", "achqer", "achqery", "achker", "achkerk", "yeraz", "misht", "inchu", "barev",
            "gnum", "uzum", "karot", "hayastan", "qami", "tkhur", "urakh", "miayn", "astgh",
            "ari", "het", "khaganq", "khagank", "mer", "tanq", "tank", "pahmtotsi", "taknvum",
            "kem", "ko", "qo", "mi", "bakir", "batsir", "lusiny", "lusine", "senyakum", "katakum"
        ),
        "el" to setOf(
            "thelo", "thelw", "agapi", "agaph", "kardia", "nyxta", "nichta", "nyhta", "panta",
            "twra", "tora", "einai", "ine", "poso", "sagapo", "ksero", "xero", "psichi", "psihi",
            "thalassa", "egw", "ego", "eimai", "ime", "polla", "fovos", "afise", "oneirefto",
            "oneiro", "oniro", "onira", "dromos", "diarkos", "irthe", "ora", "diki", "mou",
            "foni", "ena", "echo", "eho", "dynami", "dinami", "fos", "pantote", "tha",
            "tragoudo", "tragoudw", "mousiki", "mousikh", "ke", "kai", "choro", "horo",
            "gelo", "gelw", "zoi", "zwh", "chamogela", "hamogela", "kano", "kanw", "trela",
            "trelos", "treli", "matia", "asteria", "asteri", "ourano", "ouranos", "ilios",
            "hlios", "feggari", "fengari", "mesa", "exo", "ekso", "giati", "yiati", "otan",
            "pou", "pote", "tipota", "ola", "oli", "olos", "monos", "moni", "mazi", "fili",
            "filia", "elpida", "xana", "ksana", "pali", "simera", "avrio", "xthes", "chthes",
            "kalokairi", "chimonas", "anoiksi", "fthinoporo", "vradia", "proi", "kosmo", "kosmos",
            "tragoudi", "rythmos", "chorevo", "horevo", "peto", "petaw", "psila", "makria", "konta"
        ),
        "mk" to setOf(
            "sakam", "tebe", "srce", "srceto", "ljubov", "ljubovta", "nokj", "nokjta", "nok",
            "sekogash", "nikogash", "zvezdi", "svetlina", "tvoja", "tvoj", "tvoeto", "moeto",
            "tuka", "koga", "zoshto", "blagodaram", "shto", "zhivot", "zhivotot", "son", "sonuvam",
            "sonce", "nebo", "neboto", "ochi", "ochite", "pesna", "peam", "chekam", "dojdov",
            "odi", "odam", "zaminuvam", "ostani", "vrati", "kade", "kako", "sega", "utre",
            "vchera", "zaedno", "sama", "samo", "nema", "ima", "znam", "neznam", "mozham",
            "sakash", "gori", "bolka", "radost", "dusha", "dusata", "dushata", "makedonija",
            "skopje", "glas", "glasot", "pat", "patot", "raka", "race", "den", "denot", "kje", "sum", "sme",
            "megju", "site", "stari", "memoari", "dnevnik", "pishuvam", "malechka", "sokriv", "kratka", "vredna", "zlatnik", "ispratam"
        ),
        "sr" to setOf(
            "volim", "tebe", "srce", "ljubav", "uvek", "nikad", "nikada", "zvezde", "svetlo",
            "tvoja", "tvoj", "moja", "moje", "ovde", "kada", "zasto", "zašto", "hvala", "kako",
            "zivot", "život", "nema", "zajedno", "noć", "noc", "noći", "noci", "dan", "dana",
            "san", "sanjam", "sunce", "nebo", "oči", "oci", "pesma", "pevam", "čekam", "cekam",
            "dođi", "dodji", "ostani", "vrati", "gde", "sada", "sutra", "juče", "juce", "samo",
            "znam", "neću", "necu", "hoću", "hocu", "može", "moze", "duša", "dusa", "dušu",
            "suze", "bol", "sreća", "sreca", "beograd", "srbija", "glas", "put", "ruke", "svet", "sam", "smo",
            "muzika", "spaja", "jedan", "svijet", "jedna", "pjesma", "hajde", "idemo", "skupa"
        ),
        "bg" to setOf(
            "obicham", "sartse", "surce", "nosht", "vinagi", "nikoga", "zvezdi", "svetlina",
            "tvoya", "kogato", "zashto", "blagodarya", "kakvo", "mechta", "zhivot", "lyubov",
            "slance", "nebe", "ochi", "pesen", "peya", "chakam", "ostani", "varni", "kade",
            "sega", "utre", "zaedno", "samo", "nyama", "znam", "moga", "dusha", "salzi", "radost", "shte"
        ),
        "uk" to setOf(
            "kokhayu", "kohayu", "tebe", "sertse", "serce", "zavzhdy", "nikoly", "zori", "misto",
            "svitlo", "tvoya", "koly", "chomu", "dyakuyu", "shcho", "mriya", "mriyi", "sontse",
            "nebo", "ochi", "pisnya", "pisnia", "nich", "den", "razom", "zalyshys", "povernys", "lyubov",
            "dusha", "slozy", "zhyttya", "zhyttia", "svit", "ukrayina", "kyiv", "holos", "shlyakh", "ruky",
            "kolyskova", "minoru", "vsi", "vtomylys", "prosto", "moho", "tvoho", "vid", "bo", "ne"
        ),
        "be" to setOf(
            "kakhayu", "kahayu", "cyabe", "tsyabe", "myane", "zaysyody", "nikoli", "zorki",
            "horad", "svyatlo", "tvaya", "chamu", "dzyakuy", "shto", "sontsa", "razam", "pesnya",
            "noch", "dzen", "neba", "vochy", "dusha", "zhytsyo", "svet", "belarus", "holas", "kalyskanka"
        ),
        "ru" to setOf(
            "lyublyu", "tebya", "menya", "serdtse", "vsegda", "nikogda", "zvezdy", "gorod",
            "svet", "tvoya", "zdes", "kogda", "pochemu", "spasibo", "privet", "proshchai",
            "noch", "den", "solntse", "nebo", "glaza", "pesnya", "dusha", "zhizn", "lyubov",
            "vmeste", "ostansya", "vernis", "slyozy", "mechta", "golos", "put", "ruki", "mir"
        ),
        "ka" to setOf(
            "chven", "tkven", "isini", "guli", "gulis", "gulshi", "siyvaruli", "miyvarxar",
            "miyvarhar", "miyvarkhar", "ghame", "dghe", "dghes", "dges", "zghva", "varskvlavi", "varskvlavebs", "rotsa",
            "chemi", "chems", "sheni", "shens", "shenta", "shentan", "shents", "shenshi", "chveni",
            "tvali", "tvalebi", "tvalebze", "tvalebshi", "simgera", "simghera", "simgheras", "tsvima",
            "ocneba", "otsneba", "ocnebebi", "kvela", "yvela", "qvelapers", "qvelgan", "aravin", "rogor", "ratom",
            "minda", "vitsi", "kidev", "akhla", "axla", "usmen", "usmine", "khedav", "maghla", "sinatlit", "sinatle",
            "savse", "tsas", "tsaze", "zghapars", "zghapris", "hgavs", "ubralod", "samqaro", "samqaros", "tsignis",
            "gmiri", "khar", "xar", "amitom", "ahqevi", "skhmas", "khmas", "khma", "xma", "usasrulod", "usasrulo",
            "grdznobit", "grdznoba", "dedamitsis", "movlis", "dadga", "dro", "sitbos", "sitbo", "moitkhovs",
            "radgan", "suntkavs", "sizmrebs", "sizmari", "tsaighebs", "datovebs", "isev", "dadis", "qoveldghe",
            "kalakshi", "mze", "mzes", "mtvare", "sakhuravebze", "chagkideb", "khels", "kheli", "khelebi",
            "tskhovreba", "cxovreba", "mshvenieria", "musika", "paravs", "ertad", "rodesac", "mashin", "magram",
            "tundac", "albat", "mxolod", "mkholod", "bavshvoba", "sakartvelo", "tbilisi", "qartuli", "kartuli",
            "suli", "bednieri", "shors", "akhlos", "khval", "gushin", "tsqali", "gza", "sakhli", "qveqana", "kvekana",
            "imedi", "sikharuli", "mgheris", "vmgheri", "mogatans", "didi", "patara", "lamazi", "nateli"
        ),
        "ce" to setOf("hwo", "hwan", "bezam", "noxchi", "nokhchi", "noxchiycho", "marshalla", "barkalla"),
        "ko" to setOf(
            "sarang", "saranghae", "neoreul", "naega", "neoga", "geudae", "jigeum", "bogo",
            "sipeo", "hajima", "gwaenchana", "michyeo", "yeogi", "jeogi", "haru", "maeum",
            "naneun", "neoneun", "eodiseo", "geurae", "johahae", "modeun", "sigan", "byeol"
        ),
        "ja" to setOf(
            "kimi", "boku", "watashi", "anata", "kokoro", "daisuki", "suki", "arigatou",
            "sekai", "yume", "sora", "kaze", "hikari", "zutto", "dake", "koto", "nani",
            "itsumo", "ashita", "namida", "egao", "hitori", "futari", "dakara", "kedo"
        ),
        "zh-CN" to setOf(
            "women", "nimen", "aini", "xiang", "shuo", "zhege", "nage", "meiyou", "keyi",
            "zenme", "weishenme", "meng", "shijian", "yige", "suoyi", "yinwei", "danshi"
        ),
        "ar" to setOf(
            "habibi", "habibti", "qalbi", "albi", "enta", "enti", "bahebak", "bahibak",
            "qamar", "shams", "rouhi", "omri", "hayati", "yalla", "wallah", "dunya"
        ),
        "fa" to setOf("delam", "eshgh", "ashegh", "shab", "rooz", "khoda", "hame", "hich", "baraye"),
        "hi" to setOf("tum", "pyar", "pyaar", "ishq", "mohabbat", "raat", "zindagi", "sapna", "duniya"),
        "th" to setOf("chan", "thoe", "khun", "chai", "laeo", "khuen", "khit", "thueng", "phleng"),
        "iw" to setOf("ohev", "ohevet", "ahava", "laila", "sheli", "shelcha", "shelach", "olam", "shemesh")
    )

    private val discriminativeMarkers: Map<String, Set<String>> = mapOf(
        "kk" to setOf(
            "qayta", "oralmas", "balalıq", "şağıñ", "anaşıñnıñ", "jılwıñ", "umıtpadıñ",
            "küniñ", "bügindey", "bolsın", "qaşan", "şwaqqa", "tolı", "kezderiñ", "esiñde",
            "qalğan", "tağdırıñ", "öziñe", "zhurek", "suyemin", "qazaq", "bolady", "zhanym", "armanym", "zhuldyz"
        ),
        "hy" to setOf(
            "sirum", "menq", "menk", "ashxarh", "ashkharh", "chka", "gisher", "hayastan", "achqer", "achkerk",
            "khaganq", "khagank", "pahmtotsi", "taknvum", "irar", "tanq", "tank", "bakir", "batsir", "lusiny", "senyakum"
        ),
        "el" to setOf(
            "pantote", "tragoudo", "mousiki", "chamogela", "onira", "dynami", "choro",
            "agapi", "kardia", "nyxta", "sagapo", "psichi", "thalassa", "ourano", "asteria"
        ),
        "sq" to setOf("dëgjon", "degjon", "ushton", "çon", "muzikë", "muzike", "fton", "kërce", "kerce", "zemër", "gjithë"),
        "mk" to setOf("zoshto", "sekogash", "nikogash", "blagodaram", "sakam", "nokj", "kje", "srceto", "ljubovta", "denot", "megju", "pishuvam", "malechka"),
        "sr" to setOf("zašto", "zasto", "volim", "uvek", "nikada", "hvala", "zajedno", "ovde", "neću", "hoću", "noć", "sreća", "spaja", "pjesma", "svijet"),
        "bg" to setOf("obicham", "vinagi", "blagodarya", "shte", "nyama", "zashto", "nosht"),
        "uk" to setOf("kolyskova", "pisnia", "pisnya", "zhyttia", "zhyttya", "vtomylys", "minoru", "moho", "shcho", "zavzhdy", "kokhayu"),
        "be" to setOf("kalyskanka", "cyabe", "tsyabe", "myane", "kakhayu", "zhyccyo", "razam"),
        "tl" to setOf("hindi", "naman", "kailangan", "talaga", "ngayon", "liwanag", "ligaya", "pag-ibig", "mahal", "puso"),
        "ceb" to setOf("dili", "gyud", "kaayo", "kasingkasing", "higugma", "ngano", "unsaon", "gugma"),
        "ilo" to setOf("siak", "ngem", "dagiti", "ayaten", "naragsak", "apay", "kasano"),
        "hil" to setOf("indi", "gid", "palangga", "tagipusuon", "subong", "ngaa"),
        "ka" to setOf("siyvaruli", "miyvarxar", "chven", "tkven", "zghva", "sinatlit", "samqaros", "akhla", "sizmrebs", "tsaighebs", "varskvlavebs", "qoveldghe", "kalakshi", "sakhuravebze", "tskhovreba", "mshvenieria", "qvelapers")
    )

    fun clearCaches() {
        translationCache.clear()
        lineTranslationCache.clear()
        romanizationCache.clear()
        nativeScriptCache.clear()
        onlineLangDetectCache.clear()
        TranslationEndpointTracker.clear()
        LyricsTranslatorProEngine.clearCaches()
    }

    fun languageLabelForCode(code: String): String =
        targetLanguages.firstOrNull { it.code.equals(code, ignoreCase = true) }?.label ?: code.uppercase(Locale.US)

    fun isFilipinoLanguage(langCode: String): Boolean =
        filipinoLangCodes.contains(langCode.lowercase(Locale.US))

    private fun normalizeApostrophesAndQuotes(raw: String): String = raw
        .replace('’', '\'')
        .replace('‘', '\'')
        .replace('‛', '\'')
        .replace('′', '\'')
        .replace('ʻ', '\'')
        .replace('`', '\'')
        .replace('“', '"')
        .replace('”', '"')
        .replace('„', '"')
        .replace('«', '"')
        .replace('»', '"')

    private fun normalizeLatinToken(raw: String): String = normalizeApostrophesAndQuotes(raw)
        .lowercase(Locale.US)
        .replace("'", "")
        .replace(Regex("[^a-zà-öø-ÿā-ž0-9\\s-]"), "")
        .trim()

    fun isUniversalVocalOrOnomatopoeiaLine(line: String): Boolean {
        if (hasNonLatinScript(line)) return false
        val tokens = line.lowercase(Locale.US)
            .replace(Regex("[^a-z\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
        if (tokens.isEmpty()) return true
        return tokens.all { tok ->
            universalVocalTokens.contains(tok) ||
                tok.replace(Regex("(.)\\1+"), "$1").let { universalVocalTokens.contains(it) }
        }
    }

    private val strongForeignDisqualifiers = setOf(
        // Filipino / Tagalog / Cebuano
        "ang", "mga", "ako", "ikaw", "mahal", "hindi", "wala", "naman", "dito", "kasi", "tayo",
        "sana", "kung", "ngunit", "dahil", "bakit", "paano", "saan", "kahit", "habang", "puso",
        "mundo", "gabi", "araw", "luha", "ngiti", "tanging", "ikaw", "sinta", "giliw", "hiling",
        // Spanish / Portuguese
        "que", "pero", "como", "todo", "nada", "quiero", "siempre", "contigo", "corazon", "porque",
        "donde", "nunca", "eres", "estoy", "noche", "vida", "amor", "alma", "cuando", "siento",
        "voce", "nao", "muito", "coracao", "saudade", "tudo", "meu", "teu", "nosso", "agora",
        // French
        "nous", "vous", "avec", "pour", "dans", "mais", "comme", "tout", "jamais", "coeur",
        "toujours", "amour", "nuit", "jour", "suis", "etre", "sans", "rien", "encore", "monde",
        // Romanized Korean
        "sarang", "saranghae", "saranghaeyo", "neomu", "geurae", "uri", "jigeum", "michyeo",
        "bogo", "sipeo", "gajima", "mianhae", "gomawo", "annyeong", "neowa", "naega", "niga",
        "haejwo", "aljana", "gwaenchana", "yeogi", "eodi", "haru", "bam", "byeol", "kkum", "maeum",
        "nunmul", "geudae", "neoreul", "nareul", "hamkke", "yeongwonhi", "deullini", "boyeojwo",
        // Romanized Japanese
        "aishiteru", "suki", "daisuki", "kokoro", "yume", "namida", "kimi", "boku", "watashi",
        "arigatou", "sayonara", "kawaii", "sekai", "hikari", "zutto", "motto", "dakedo", "dakara",
        "hontou", "itsumo", "kono", "sono", "ano", "sora", "hoshi", "kaze", "ame", "yoru", "ashita",
        // Romanized Georgian / Slavic / Turkish / Indonesian / German / Italian
        "chemi", "guli", "siyvaruli", "gamarjoba", "rogor", "minda", "vici", "sheni", "gulis",
        "aku", "kamu", "cinta", "hati", "rindu", "selalu", "jangan", "tidak", "hanya", "dengan",
        "untuk", "karena", "ich", "nicht", "aber", "mein", "dein", "liebe", "herz", "immer",
        "wieder", "sono", "amore", "cuore", "sempre", "perche", "tutto", "niente", "voglio",
        "seni", "seviyorum", "kalbim", "gece", "askim", "benim", "senin"
    )

    private val modernEnglishLyricSlaps = setOf(
        "i'm", "you're", "we're", "they're", "he's", "she's", "it's", "that's", "what's", "who's",
        "there's", "here's", "let's", "don't", "doesn't", "didn't", "can't", "couldn't", "won't",
        "wouldn't", "shouldn't", "isn't", "aren't", "wasn't", "weren't", "haven't", "hasn't", "hadn't",
        "i'll", "you'll", "we'll", "they'll", "i've", "you've", "we've", "they've", "i'd", "you'd",
        "ain't", "y'all", "gonna", "wanna", "gotta", "outta", "kinda", "sorta", "tryna", "finna",
        "'cause", "cause", "cuz", "yeah", "yea", "nah", "babe", "baby", "shawty", "homie",
        "vibin", "vibin'", "lovin", "lovin'", "feelin", "feelin'", "runnin", "runnin'", "fallin",
        "fallin'", "callin", "callin'", "waitin", "waitin'", "dancin", "dancin'", "singin", "singin'",
        "cryin", "cryin'", "dreamin", "dreamin'", "chillin", "chillin'", "nothin", "nothin'",
        "somethin", "somethin'", "tonight", "forever", "heartbeat", "midnight", "sunlight", "moonlight",
        "starlight", "goodbye", "everybody", "somebody", "nobody", "everything", "anything", "nothing"
    )

    fun isPureEnglishLine(line: String): Boolean {
        if (hasNonLatinScript(line)) return false
        if (isUniversalVocalOrOnomatopoeiaLine(line)) return true
        if (line.any { latinExclusiveDiacritics.contains(it.lowercaseChar()) }) return false

        val normLine = normalizeApostrophesAndQuotes(line)
        val rawTokens = normLine.lowercase(Locale.US)
            .replace(Regex("[^a-z'\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
        if (rawTokens.isEmpty()) return false

        // Zero-False-Positive Guard: if ANY clear foreign token exists (Filipino, Spanish, French,
        // Romanized Korean/Japanese/Georgian/Indonesian/German/Italian/Turkish), never skip translating
        if (rawTokens.any { tok -> strongForeignDisqualifiers.contains(tok) }) return false

        if (LyricsMultilingualBrain.isDefinitelyEnglishLine(line)) return true

        var weightedHits = 0f
        var strongHits = 0
        for (tok in rawTokens) {
            when {
                modernEnglishLyricSlaps.contains(tok) || strongEnglishWords.contains(tok) -> {
                    weightedHits += 1.0f
                    strongHits++
                }
                LyricsMultilingualBrain.isEnglishToken(tok) -> {
                    weightedHits += 0.92f
                    strongHits++
                }
                shortEnglishWords.contains(tok) -> {
                    weightedHits += 0.62f
                }
            }
        }
        val ratio = weightedHits / rawTokens.size.toFloat()
        return when (rawTokens.size) {
            1 -> strongHits == 1
            2 -> weightedHits >= 1.6f
            else -> ratio >= 0.60f && strongHits >= 1
        }
    }

    fun profileScripts(text: String): ScriptProfile {
        var hangul = 0; var kana = 0; var cjk = 0; var greek = 0; var armenian = 0
        var georgian = 0; var cyrillic = 0; var ukrainianSpecific = 0; var belarusianSpecific = 0
        var bulgarianSpecific = 0; var serbianSpecific = 0; var macedonianSpecific = 0
        var kazakhSpecific = 0; var chechenSpecific = 0; var kyrgyzSpecific = 0
        var thai = 0; var lao = 0; var khmer = 0; var myanmar = 0; var arabic = 0
        var persianSpecific = 0; var urduSpecific = 0; var hebrew = 0; var yiddishSpecific = 0
        var syriac = 0; var devanagari = 0; var bengali = 0; var tamil = 0; var telugu = 0
        var kannada = 0; var malayalam = 0; var gurmukhi = 0; var gujarati = 0; var oriya = 0
        var sinhala = 0; var ethiopic = 0; var thaana = 0; var tibetan = 0; var tifinagh = 0
        var cherokee = 0; var canadianSyllabics = 0; var baybayin = 0; var mongolianTraditional = 0
        var latin = 0

        for (ch in text) {
            val c = ch.code
            when {
                c in 0x0041..0x024F -> latin++
                c in 0xAC00..0xD7AF -> hangul++
                c in 0x3040..0x30FF -> kana++
                c in 0x4E00..0x9FFF -> cjk++
                c in 0x0370..0x03FF || c in 0x1F00..0x1FFF -> greek++
                c in 0x0530..0x058F -> armenian++
                c in 0x10A0..0x10FF || c in 0x2D00..0x2D2F || c in 0x1C90..0x1CBF -> georgian++
                c in 0x0400..0x04FF -> {
                    cyrillic++
                    when (ch.lowercaseChar()) {
                        'є', 'ї', 'ґ', 'і' -> ukrainianSpecific++
                        'ў' -> belarusianSpecific++
                        'ъ' -> bulgarianSpecific++
                        'ђ', 'ћ' -> serbianSpecific++
                        'ѓ', 'ќ', 'ѕ' -> macedonianSpecific++
                        'ә', 'ғ', 'қ', 'ұ', 'һ' -> kazakhSpecific++
                        'ӏ', 'Ӏ' -> chechenSpecific++
                        'ң', 'ө', 'ү' -> { kazakhSpecific++; kyrgyzSpecific++ }
                    }
                }
                c in 0x0E00..0x0E7F -> thai++
                c in 0x0E80..0x0EFF -> lao++
                c in 0x1780..0x17FF -> khmer++
                c in 0x1000..0x109F -> myanmar++
                c in 0x0600..0x06FF -> {
                    arabic++
                    when (ch) {
                        'پ', 'چ', 'ژ', 'گ', 'ی', 'ک' -> persianSpecific++
                        'ٹ', 'ڈ', 'ڑ', 'ں', 'ے', 'ھ' -> urduSpecific++
                    }
                }
                c in 0x0590..0x05FF -> {
                    hebrew++
                    if (ch == 'װ' || ch == 'ױ' || ch == 'ײ') yiddishSpecific++
                }
                c in 0x0700..0x074F -> syriac++
                c in 0x0900..0x097F -> devanagari++
                c in 0x0980..0x09FF -> bengali++
                c in 0x0A00..0x0A7F -> gurmukhi++
                c in 0x0A80..0x0AFF -> gujarati++
                c in 0x0B00..0x0B7F -> oriya++
                c in 0x0B80..0x0BFF -> tamil++
                c in 0x0C00..0x0C7F -> telugu++
                c in 0x0C80..0x0CFF -> kannada++
                c in 0x0D00..0x0D7F -> malayalam++
                c in 0x0D80..0x0DFF -> sinhala++
                c in 0x1200..0x137F -> ethiopic++
                c in 0x0780..0x07BF -> thaana++
                c in 0x0F00..0x0FFF -> tibetan++
                c in 0x2D30..0x2D7F -> tifinagh++
                c in 0x13A0..0x13FF -> cherokee++
                c in 0x1400..0x167F -> canadianSyllabics++
                c in 0x1700..0x177F -> baybayin++
                c in 0x1800..0x18AF -> mongolianTraditional++
            }
        }
        return ScriptProfile(
            hangul, kana, cjk, greek, armenian, georgian, cyrillic, ukrainianSpecific,
            belarusianSpecific, bulgarianSpecific, serbianSpecific, macedonianSpecific,
            kazakhSpecific, chechenSpecific, kyrgyzSpecific, thai, lao, khmer, myanmar,
            arabic, persianSpecific, urduSpecific, hebrew, yiddishSpecific, syriac,
            devanagari, bengali, tamil, telugu, kannada, malayalam, gurmukhi, gujarati,
            oriya, sinhala, ethiopic, thaana, tibetan, tifinagh, cherokee, canadianSyllabics,
            baybayin, mongolianTraditional, latin
        )
    }

    private fun discriminativeBonus(lang: String, rawTokens: List<String>, normSet: Set<String>): Int {
        val markers = discriminativeMarkers[lang] ?: return 0
        var bonus = 0
        for (tok in rawTokens) {
            if (markers.contains(tok) || markers.contains(normalizeLatinToken(tok))) bonus += 8
        }
        for (nt in normSet) {
            if (markers.contains(nt)) bonus += 6
        }
        return bonus
    }

    private fun hasGenuineFilipinoContentEvidence(rawTokens: List<String>, normSet: Set<String>): Boolean {
        return rawTokens.any { exclusiveFilipinoContentMarkers.contains(it) } ||
            normSet.any { exclusiveFilipinoContentMarkers.contains(it) }
    }

    private fun detectSingleLineLanguage(line: String, songDefaultLang: String): String {
        val clean = normalizeApostrophesAndQuotes(line).trim()
        if (clean.isBlank()) return "en"

        if (hasNonLatinScript(clean)) {
            val scriptLang = detectSourceLanguageHint(clean)
            if (scriptLang != "auto") return scriptLang
        }

        if (isUniversalVocalOrOnomatopoeiaLine(clean) || isPureEnglishLine(clean)) {
            return "en"
        }

        val lower = clean.lowercase(Locale.US)
        val rawTokens = lower
            .replace(Regex("[^a-zà-öø-ÿā-ž'\\s-]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 2 }
        if (rawTokens.isEmpty()) return songDefaultLang

        val normTokens = rawTokens.map { normalizeLatinToken(it) }.filter { it.length >= 2 }
        val normSet = normTokens.toSet()

        val songIsRomanizedNonLatin = nonLatinScriptLangCodes.contains(songDefaultLang)
        val songIsLatinLanguage = songDefaultLang != "auto" && songDefaultLang != "en" && !songIsRomanizedNonLatin

        var bestLatin = "auto"
        var bestLatinScore = 0
        for ((lang, hints) in nativeLatinLangHints) {
            if (isFilipinoLanguage(lang) && !hasGenuineFilipinoContentEvidence(rawTokens, normSet)) {
                continue
            }
            val hits = rawTokens.count { hints.contains(it) || hints.contains(normalizeLatinToken(it)) }
            val score = hits * 4 + discriminativeBonus(lang, rawTokens, normSet) +
                MorphologicalLanguageScorer.scoreMorphology(lang, rawTokens, normTokens)
            val threshold = if (songIsRomanizedNonLatin) 3 else if (rawTokens.size <= 3) 1 else 2
            if (hits >= threshold && score > bestLatinScore) {
                bestLatinScore = score
                bestLatin = lang
            }
        }

        var bestRom = "auto"
        var bestRomScore = 0
        for ((lang, hints) in romanizedNonLatinLangHints) {
            val hits = normSet.count { hints.contains(it) } +
                rawTokens.count { hints.contains(it) && !normSet.contains(it) }
            var score = hits * 6 + discriminativeBonus(lang, rawTokens, normSet) +
                MorphologicalLanguageScorer.scoreMorphology(lang, rawTokens, normTokens)

            // Strong song-level coherence lock: prevents Georgian/Armenian/Kazakh/Greek/Slavic lines
            // from EVER getting hijacked by Japanese/Korean/Chinese false positives on generic syllables
            if (songIsRomanizedNonLatin && lang == songDefaultLang && (hits > 0 || score > 0)) {
                score += 18
            }

            val threshold = when {
                songIsLatinLanguage -> 3
                songIsRomanizedNonLatin && lang != songDefaultLang -> 3
                rawTokens.size <= 3 -> 1
                else -> 2
            }
            // Apply False-Friend Shield: penalize candidate languages that collide with known false friends
            // of the song's locked native language (e.g. Georgian/Japanese, Korean/Japanese, Slavic overlaps).
            if (songDefaultLang != "auto" && lang != songDefaultLang) {
                score -= BounzeFalseFriendShield.computeFalseFriendPenalty(rawTokens, songDefaultLang, lang)
            }
            // strict LEXICAL GUARD: never allow pure trigram/morphology noise (hits == 0) to hijack a line
            // into a DIFFERENT non-Latin language (e.g. Japanese appearing inside a pure Georgian song!).
            val allowSwitch = if (songIsRomanizedNonLatin && lang != songDefaultLang) {
                hits >= 3 && score >= 22
            } else {
                hits >= threshold || (lang == songDefaultLang && score >= 8)
            }
            if (allowSwitch && score > bestRomScore) {
                bestRomScore = score
                bestRom = lang
            }
        }

        return when {
            bestLatin != "auto" && (songIsLatinLanguage || bestLatinScore > bestRomScore) -> bestLatin
            bestRom != "auto" && bestRomScore >= bestLatinScore -> bestRom
            songDefaultLang != "en" && songDefaultLang != "auto" -> songDefaultLang
            else -> "auto"
        }
    }

    /**
     * Multi-Stage Polyglot Resolver:
     * Only activates when a line genuinely mixes TWO OR MORE DISTINCT languages across segments
     * (e.g., "Saranghae my love, mahal kita" or "Claridad, alegria, kasanag, kasadya").
     * Single-language lines with commas bypass the polyglot splitter so the ENTIRE line receives
     * full native script restoration
     */
    private suspend fun resolvePolyglotLineSegments(
        line: String,
        targetLang: String,
        songDefaultLang: String = "auto"
    ): Pair<String, String>? {
        val clean = normalizeApostrophesAndQuotes(line)
        val normalizedLine = clean
            .replace('(', ',')
            .replace(')', ',')
            .replace(';', ',')
            .replace('—', ',')
            .replace('–', ',')

        val rawSegments = normalizedLine
            .split(Regex("[,/|·]"))
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val tokensInLine = clean.lowercase(Locale.US)
            .split(Regex("[^a-zà-öø-ÿā-ž'-]+"))
            .map { normalizeLatinToken(it) }
            .filter { it.isNotBlank() }
        val inlineLexiconHits = tokensInLine.count { polyglotSegmentLexicon.containsKey(it) }

        if (rawSegments.size < 2 && inlineLexiconHits < 2) return null

        val segmentsToProcess = if (rawSegments.size >= 2) {
            rawSegments
        } else {
            clean.split(Regex("\\s+")).filter { it.isNotBlank() }
        }

        val distinctDetectedLangs = mutableSetOf<String>()
        var lexiconHits = 0
        for (seg in segmentsToProcess) {
            val norm = normalizeLatinToken(seg)
            val entry = polyglotSegmentLexicon[norm]
            if (entry != null) {
                lexiconHits++
                distinctDetectedLangs.add(entry.langCode)
            } else if (isPureEnglishLine(seg)) {
                distinctDetectedLangs.add("en")
            } else {
                val segLang = detectSingleLineLanguage(seg, songDefaultLang)
                if (segLang != "auto") distinctDetectedLangs.add(segLang)
            }
        }

        // Strict Zero-False-Positive Polyglot Guard:
        // Only split a line into multiple scripts when there is indisputable multi-language evidence
        // AND zero false-friend overlap with the song's locked native language
        if (!BounzePolyglotAccuracyGuard.shouldAllowPolyglotSplit(
                line = clean,
                segments = segmentsToProcess,
                detectedLangs = distinctDetectedLangs,
                lexiconHits = lexiconHits,
                songDefaultLang = songDefaultLang
            )
        ) return null

        val line2Parts = mutableListOf<String>()
        val line3Parts = mutableListOf<String>()
        var hasAnySecondary = false
        val joinSep = if (rawSegments.size >= 2) ", " else " "

        for (seg in segmentsToProcess) {
            val norm = normalizeLatinToken(seg)
            val entry = polyglotSegmentLexicon[norm]
            if (entry != null) {
                val sec = when {
                    entry.nativeScript.isNotBlank() -> {
                        hasAnySecondary = true
                        entry.nativeScript
                    }
                    isFilipinoLanguage(entry.langCode) -> {
                        hasAnySecondary = true
                        toBaybayin(seg)
                    }
                    else -> seg
                }
                line2Parts.add(sec)
                val tr = if (targetLang.equals("en", ignoreCase = true)) {
                    entry.englishGloss
                } else {
                    translateSingleLine(entry.englishGloss, "en", targetLang).ifBlank { entry.englishGloss }
                }
                line3Parts.add(tr)
            } else if (!isFilipinoLanguage(songDefaultLang) && isPureEnglishLine(seg)) {
                line2Parts.add(seg)
                val tr = if (targetLang.equals("en", ignoreCase = true)) {
                    seg
                } else {
                    translateSingleLine(seg, "en", targetLang).ifBlank { seg }
                }
                line3Parts.add(tr)
            } else {
                val segLang = if (isFilipinoLanguage(songDefaultLang) &&
                    (LyricsTranslatorProEngine.isLikelyFilipino(seg) || seg.trim().equals("at", ignoreCase = true))
                ) {
                    "tl"
                } else {
                    detectSingleLineLanguage(seg, songDefaultLang)
                }
                val sec = when {
                    hasNonLatinScript(seg) -> {
                        hasAnySecondary = true
                        offlinePhoneticTransliterate(seg).ifBlank { seg }
                    }
                    isFilipinoLanguage(segLang) -> {
                        hasAnySecondary = true
                        toBaybayin(seg)
                    }
                    nonLatinScriptLangCodes.contains(segLang) -> {
                        hasAnySecondary = true
                        offlineReverseTransliterate(seg, segLang).ifBlank { seg }
                    }
                    else -> seg
                }
                line2Parts.add(sec)
                val tr = translateSingleLine(seg, segLang.ifBlank { "auto" }, targetLang).ifBlank { seg }
                line3Parts.add(tr)
            }
        }

        val finalLine2 = if (hasAnySecondary) line2Parts.joinToString(joinSep) else ""
        val finalLine3 = line3Parts.joinToString(joinSep)
        return finalLine2 to finalLine3
    }

    fun classifyDisplayRule(
        lrcText: String,
        targetLangCode: String = activeTargetLanguageCode,
        trackContext: TrackLanguageContext = TrackLanguageContext()
    ): LyricDisplayRule {
        val detected = detectSourceLanguageHint(lrcText, trackContext)
        val hasNonLatin = hasNonLatinScript(lrcText)
        return when {
            isFilipinoLanguage(detected) -> LyricDisplayRule.FILIPINO_BAYBAYIN_TRILINE
            hasNonLatin -> LyricDisplayRule.NON_LATIN_TRILINE
            nonLatinScriptLangCodes.contains(detected) -> LyricDisplayRule.ROMANIZED_NON_LATIN_TRILINE
            (detected == "en" || (detected == "auto" && !looksNonEnglish(lrcText))) &&
                targetLangCode.startsWith("en", ignoreCase = true) -> LyricDisplayRule.ENGLISH_ONLY
            else -> LyricDisplayRule.LATIN_BILINGUAL
        }
    }

    fun toBaybayin(line: String): String {
        if (line.isBlank()) return ""
        val proResult = runCatching { LyricsTranslatorProEngine.toCompleteBaybayin(line) }.getOrNull()
        if (!proResult.isNullOrBlank()) return proResult

        val consonants = mapOf(
            "k" to "\u1703", "c" to "\u1703", "q" to "\u1703",
            "g" to "\u1704", "ng" to "\u1705", "t" to "\u1706",
            "d" to "\u1707", "r" to "\u1707", "n" to "\u1708",
            "p" to "\u1709", "f" to "\u1709", "b" to "\u170A",
            "v" to "\u170A", "m" to "\u170B", "y" to "\u170C",
            "l" to "\u170E", "w" to "\u170F", "s" to "\u1710",
            "z" to "\u1710", "x" to "\u1710", "h" to "\u1711", "j" to "\u1707"
        )
        val standaloneVowels = mapOf(
            'a' to "\u1700", 'e' to "\u1701", 'i' to "\u1701", 'o' to "\u1702", 'u' to "\u1702"
        )
        val kudlitI = "\u1712"
        val kudlitU = "\u1713"
        val virama = "\u1714"

        val lower = normalizeApostrophesAndQuotes(line)
            .lowercase(Locale.US)
            .replace(Regex("\\bmga\\b"), "manga")
            .replace(Regex("\\bng\\b"), "nang")
        val out = StringBuilder()
        var i = 0
        while (i < lower.length) {
            val ch = lower[i]
            if (!ch.isLetter()) {
                out.append(if (ch == ',' || ch == '.') " \u1735 " else ch)
                i++
                continue
            }
            if (standaloneVowels.containsKey(ch)) {
                out.append(standaloneVowels[ch])
                i++
                continue
            }
            val consKey = if (ch == 'n' && i + 1 < lower.length && lower[i + 1] == 'g') {
                i += 2; "ng"
            } else {
                i += 1; ch.toString()
            }
            val baseGlyph = consonants[consKey]
            if (baseGlyph == null) {
                out.append(consKey)
                continue
            }
            out.append(baseGlyph)
            val next = if (i < lower.length) lower[i] else ' '
            when (next) {
                'a' -> i++
                'e', 'i' -> { out.append(kudlitI); i++ }
                'o', 'u' -> { out.append(kudlitU); i++ }
                else -> out.append(virama)
            }
        }
        return out.toString().replace(Regex("\\s+"), " ").trim()
    }

    fun detectSourceLanguageHint(
        lrcText: String,
        trackContext: TrackLanguageContext = TrackLanguageContext()
    ): String {
        val plain = normalizeApostrophesAndQuotes(stripTimestamps(lrcText))
        if (plain.length < 2) return "auto"

        val p = profileScripts(plain)
        // Use CjkPhoneticLexicon disambiguator so Kanji-heavy Japanese lyrics are never misclassified as Chinese
        val cjkLangHint = if (p.cjk > 0 || p.kana > 0) {
            runCatching { CjkPhoneticLexicon.detectCjkLanguage(plain) }.getOrNull()
        } else null
        val jaScore = when {
            cjkLangHint == "ja" -> (p.kana * 3 + p.cjk).coerceAtLeast(p.cjk + 2)
            p.kana >= 1 -> p.kana * 3 + p.cjk
            else -> 0
        }
        val zhScore = if (jaScore > 0) 0 else p.cjk
        val nonLatinCandidates = listOf(
            "ko" to p.hangul,
            "ja" to jaScore,
            "zh-CN" to zhScore,
            "el" to p.greek,
            "hy" to p.armenian,
            "ka" to p.georgian,
            "cyr" to p.cyrillic,
            "th" to p.thai,
            "lo" to p.lao,
            "km" to p.khmer,
            "my" to p.myanmar,
            "ar" to p.arabic,
            "iw" to p.hebrew,
            "syr" to p.syriac,
            "hi" to p.devanagari,
            "bn" to p.bengali,
            "pa" to p.gurmukhi,
            "gu" to p.gujarati,
            "or" to p.oriya,
            "ta" to p.tamil,
            "te" to p.telugu,
            "kn" to p.kannada,
            "ml" to p.malayalam,
            "si" to p.sinhala,
            "am" to p.ethiopic,
            "dv" to p.thaana,
            "bo" to p.tibetan,
            "ber" to p.tifinagh,
            "chr" to p.cherokee,
            "iu" to p.canadianSyllabics,
            "tl" to p.baybayin,
            "mn" to p.mongolianTraditional
        )
        val topScript = nonLatinCandidates.maxByOrNull { it.second }
        val totalLetters = (p.latin + nonLatinCandidates.sumOf { it.second }).coerceAtLeast(1)
        val isSingleLine = !plain.contains('\n')
        // Prevent a single stray Hangul/Kana/Han symbol from hijacking a predominantly Latin/English song,
        // while single-line detection still catches every individual non-Latin line accurately.
        val minScriptChars = if (isSingleLine) 1 else if (p.latin > 40) 3 else 2
        if (topScript != null && (topScript.second >= minScriptChars || topScript.second.toFloat() / totalLetters >= 0.20f)) {
            return when (topScript.first) {
                "cyr" -> when {
                    p.chechenSpecific >= 1 -> "ce"
                    p.belarusianSpecific >= 1 -> "be"
                    p.kazakhSpecific >= 1 && p.ukrainianSpecific == 0 -> "kk"
                    p.ukrainianSpecific >= 1 -> "uk"
                    p.kazakhSpecific >= 1 -> "kk"
                    p.kyrgyzSpecific >= 1 -> "ky"
                    p.macedonianSpecific >= 1 -> "mk"
                    p.serbianSpecific >= 1 -> "sr"
                    p.bulgarianSpecific >= 2 && !plain.contains('ы') && !plain.contains('э') -> "bg"
                    else -> "ru"
                }
                "ar" -> when {
                    p.urduSpecific >= 1 -> "ur"
                    p.persianSpecific >= 1 -> "fa"
                    else -> "ar"
                }
                "iw" -> if (p.yiddishSpecific >= 2) "yi" else "iw"
                else -> topScript.first
            }
        }

        if (trackContext.isEmpty) {
            onlineLangDetectCache[plain.hashCode()]?.let { cached ->
                if (cached.isNotBlank() && cached != "auto") return cached
            }
        }

        val lowerPlain = LyricsMultilingualBrain.stripTypographicSymbols(plain).lowercase(Locale.US)
        val metadataPriors = LyricsMultilingualBrain.inferLanguagePriorsFromMetadata(trackContext)
        // High-precision English & Latin arbiter FIRST so English songs are never hijacked by
        // Greek/Dutch/Arabic/Pinyin substring morphology rules
        val arbitrated = LyricsMultilingualBrain.arbitrateLatinSongLanguage(plain, trackContext)
        if (arbitrated != null) return arbitrated

        val rawTokens = lowerPlain
            .replace(Regex("""[^\p{L}'\s-]"""), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 2 }
        if (rawTokens.isEmpty()) return "auto"

        val normalizedTokens = rawTokens.map { normalizeLatinToken(it) }.filter { it.length >= 2 }
        val normalizedSet = normalizedTokens.toSet()
        val hasLatinDiacritics = lowerPlain.any { latinExclusiveDiacritics.contains(it) }
        val hasFilipinoContent = hasGenuineFilipinoContentEvidence(rawTokens, normalizedSet)

        val enTotalHits = rawTokens.count {
            strongEnglishWords.contains(it) || shortEnglishWords.contains(it) || LyricsMultilingualBrain.isEnglishToken(it)
        }
        val enWordRatio = enTotalHits.toFloat() / rawTokens.size.coerceAtLeast(1)
        val nonEmptyLines = plain.lines().map { it.trim() }.filter { it.length >= 4 }
        val nonEnglishLineCount = nonEmptyLines.count { !isPureEnglishLine(it) }
        val nonEnglishLineRatio = if (nonEmptyLines.isEmpty()) 0f else nonEnglishLineCount.toFloat() / nonEmptyLines.size

        var bestLatinLang = "auto"
        var bestLatinScore = 0
        var bestLatinDistinct = 0

        for ((lang, hints) in nativeLatinLangHints) {
            if (isFilipinoLanguage(lang) && !hasFilipinoContent) continue
            val totalHits = rawTokens.count { hints.contains(it) || hints.contains(normalizeLatinToken(it)) }
            val distinctHits = normalizedSet.count { hints.contains(it) } +
                rawTokens.toSet().count { hints.contains(it) && !normalizedSet.contains(it) }
            // Require real lexical dictionary evidence (distinctHits >= 2) — never morphology alone
            if (distinctHits < 2) continue
            val score = distinctHits * 4 + totalHits +
                discriminativeBonus(lang, rawTokens, normalizedSet) +
                LyricsMultilingualBrain.computeLanguageDisambiguationBonus(lang, lowerPlain, rawTokens) +
                (metadataPriors[lang] ?: 0) +
                MorphologicalLanguageScorer.scoreMorphology(lang, rawTokens, normalizedTokens)
            if (score > bestLatinScore) {
                bestLatinScore = score
                bestLatinDistinct = distinctHits
                bestLatinLang = lang
            }
        }

        var bestRomLang = "auto"
        var bestRomScore = 0
        var bestRomDistinct = 0
        for ((lang, hints) in romanizedNonLatinLangHints) {
            val totalHits = normalizedTokens.count { hints.contains(it) } +
                rawTokens.count { hints.contains(it) && !normalizedSet.contains(it) }
            val distinctHits = normalizedSet.count { hints.contains(it) } +
                rawTokens.toSet().count { hints.contains(it) && !normalizedSet.contains(it) }
            // Require >= 3 distinct romanized hits when song also contains significant English
            val minDistinct = if (enWordRatio >= 0.30f) 3 else 2
            if (distinctHits < minDistinct) continue
            val score = distinctHits * 5 + totalHits +
                discriminativeBonus(lang, rawTokens, normalizedSet) +
                (metadataPriors[lang] ?: 0) +
                MorphologicalLanguageScorer.scoreMorphology(lang, rawTokens, normalizedTokens)
            if (score > bestRomScore) {
                bestRomScore = score
                bestRomDistinct = distinctHits
                bestRomLang = lang
            }
        }

        // Check English dominance BEFORE committing to weak Latin/romanized guesses
        if (enWordRatio >= 0.45f && nonEnglishLineRatio < 0.32f && bestLatinDistinct < 4 && bestRomDistinct < 4) {
            return "en"
        }
        if (bestLatinLang != "auto" && bestLatinScore > bestRomScore && bestLatinDistinct >= 2) {
            return bestLatinLang
        }
        if (bestRomLang != "auto" && bestRomDistinct >= 2) {
            return bestRomLang
        }
        if (enWordRatio >= 0.38f && nonEnglishLineRatio < 0.40f) {
            return "en"
        }
        if (hasLatinDiacritics) {
            return if (bestLatinLang != "auto") bestLatinLang else "auto"
        }

        return if (bestLatinLang != "auto" && bestLatinDistinct >= 2 && enWordRatio < 0.50f) {
            bestLatinLang
        } else {
            "auto"
        }
    }

    fun isRomanizedNonLatinLrc(lrcText: String): Boolean {
        if (hasNonLatinScript(lrcText)) return false
        val detected = detectSourceLanguageHint(lrcText)
        return nonLatinScriptLangCodes.contains(detected)
    }

    fun looksNonEnglish(lrcText: String): Boolean {
        val plain = LyricsMultilingualBrain.stripTypographicSymbols(stripTimestamps(lrcText))
        if (plain.length < 4) return false
        if (hasNonLatinScript(lrcText)) return true
        val nonAscii = plain.count { it.code > 127 }
        if (nonAscii >= 3) return true
        val lines = plain.lines().map { it.trim() }.filter { it.length >= 4 }
        val nonEngLines = lines.count { !isPureEnglishLine(it) }
        if (lines.isNotEmpty() && nonEngLines.toFloat() / lines.size.toFloat() >= 0.30f && nonEngLines >= 3) return true
        return detectSourceLanguageHint(lrcText) !in setOf("en", "auto")
    }

    private fun stripTimestamps(lrc: String): String =
        lrc.lines()
            .map { it.replace(Regex("\\[[^\\]]*]"), "").replace(Regex("<[^>]*>"), "").trim() }
            .filter { it.isNotBlank() }
            .joinToString("\n")

    private fun cleanInputText(raw: String): String =
        normalizeApostrophesAndQuotes(
            Normalizer.normalize(raw, Normalizer.Form.NFC)
                .replace("\u200B", "")
                .replace("\uFEFF", "")
        ).trim()

    private fun decodeHtmlEntities(raw: String): String = raw
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#34;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&#x27;", "'")
        .replace("&#x22;", "\"")
        .replace("&#x2F;", "/")
        .replace("&nbsp;", " ")

    private fun detectLanguageOnlineViaGtx(sampleText: String): String? = runCatching {
        val sample = sampleText.lines().filter { it.trim().length >= 5 }.take(8).joinToString("\n").take(380)
        if (sample.isBlank()) return@runCatching null
        val q = URLEncoder.encode(sample, "UTF-8")
        val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=en&dt=t&q=$q"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Android 15; Mobile) Bounze/3.0")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching null
            val body = resp.body?.string() ?: return@runCatching null
            val root = JSONArray(body)
            val lang = root.optString(2).trim()
            lang.takeIf { it.isNotBlank() && it != "null" }
        }
    }.getOrNull()

    suspend fun translateSingleLine(
        line: String,
        sourceLang: String = "auto",
        targetLang: String = activeTargetLanguageCode
    ): String = withContext(Dispatchers.IO) {
        val clean = cleanInputText(line)
        val effectiveTarget = targetLang.ifBlank { activeTargetLanguageCode }
        if (clean.isBlank()) return@withContext ""
        if (sourceLang.equals(effectiveTarget, ignoreCase = true)) {
            return@withContext ""
        }
        if (effectiveTarget.startsWith("en", ignoreCase = true) && isPureEnglishLine(clean)) {
            return@withContext ""
        }
        LyricsMultilingualBrain.lookupCuratedTranslation(clean, effectiveTarget)?.let { return@withContext it }
        LyricIdiomMemory.lookupIdiom(clean, effectiveTarget)?.let { return@withContext it }
        val chorusKey = "$effectiveTarget|${LyricIdiomMemory.normalizeChorusKey(clean)}"
        chorusTranslationCache[chorusKey]?.let { return@withContext it }
        val polyglot = resolvePolyglotLineSegments(clean, effectiveTarget)
        if (polyglot != null && polyglot.second.isNotBlank()) {
            return@withContext polyglot.second
        }
        val key = "$sourceLang|$effectiveTarget|${clean.lowercase(Locale.US)}"
        lineTranslationCache[key]?.let { return@withContext it }

        var result = decodeHtmlEntities(
            translateChunkFastRace(clean, sourceLang, effectiveTarget, expectedLineCount = 1)
                ?.lines()?.firstOrNull()?.trim().orEmpty()
        )
        if (TranslationQualityValidator.isSuspicious(clean, result, effectiveTarget, strongEnglishWords, ::hasNonLatinScript) &&
            sourceLang != "auto"
        ) {
            val retry = decodeHtmlEntities(
                translateChunkFastRace(clean, "auto", effectiveTarget, expectedLineCount = 1)
                    ?.lines()?.firstOrNull()?.trim().orEmpty()
            )
            if (retry.isNotBlank() &&
                !TranslationQualityValidator.isSuspicious(clean, retry, effectiveTarget, strongEnglishWords, ::hasNonLatinScript)
            ) {
                result = retry
            }
        }
        if (result.isBlank()) {
            val proFallback = runCatching {
                LyricsTranslatorProEngine.translateLineFast(clean, effectiveTarget, sourceLang)
            }.getOrNull()?.trim().orEmpty()
            if (proFallback.isNotBlank() && !proFallback.equals(clean, ignoreCase = true)) {
                result = decodeHtmlEntities(proFallback)
            }
        }
        if (result.isNotBlank()) {
            lineTranslationCache[key] = result
            chorusTranslationCache[chorusKey] = result
        }
        result
    }

    suspend fun translateLrc(
        lrcText: String,
        targetLangCode: String = activeTargetLanguageCode,
        trackContext: TrackLanguageContext = TrackLanguageContext()
    ): String = withContext(Dispatchers.IO) {
        if (lrcText.isBlank()) return@withContext ""
        val effectiveTarget = targetLangCode.ifBlank { activeTargetLanguageCode }
        activeTargetLanguageCode = effectiveTarget

        // 1. Check translation cache FIRST (before any network / MusicBrainz call!)
        val baseMetaSig = if (trackContext.isEmpty) 0 else trackContext.hashCode()
        val fastCacheKey = "v35_fast_ctx|${lrcText.hashCode()}|${lrcText.length}|$effectiveTarget|$baseMetaSig"
        translationCache[fastCacheKey]?.let { return@withContext it }

        // 2. Only call MusicBrainz country lookup for ambiguous pure-LATIN songs (never stall on Korean/Japanese/Armenian/etc.!)
        val enrichedContext = if (
            !hasNonLatinScript(lrcText) &&
            trackContext.countryCode.isBlank() &&
            trackContext.isrc.isBlank() &&
            trackContext.artist.isNotBlank()
        ) {
            val resolvedCountry = withTimeoutOrNull(1_200L) { resolveArtistCountryOnline(trackContext.artist) }.orEmpty()
            if (resolvedCountry.isNotBlank()) trackContext.copy(countryCode = resolvedCountry) else trackContext
        } else {
            trackContext
        }

        val metaSig = if (enrichedContext.isEmpty) 0 else enrichedContext.hashCode()
        val cacheKey = "v35_fast_ctx|${lrcText.hashCode()}|${lrcText.length}|$effectiveTarget|$metaSig"
        translationCache[cacheKey]?.let { return@withContext it }

        val parsed = LrcParser.parse(lrcText)
        if (parsed.lines.isEmpty()) return@withContext ""

        val texts = parsed.lines.map { cleanInputText(it.text) }
        val uniqueNonBlank = texts.filter { it.isNotBlank() }.distinct()
        if (uniqueNonBlank.isEmpty()) return@withContext ""

        // Evaluate the full song first (with country + track metadata tie-breaker) so English songs stay pure English
        val fullSongDetected = detectSourceLanguageHint(lrcText, enrichedContext)
        val nonEnglishLines = uniqueNonBlank.filterNot { isPureEnglishLine(it) }
        if (effectiveTarget.startsWith("en", ignoreCase = true) &&
            fullSongDetected == "en" &&
            !hasNonLatinScript(lrcText) &&
            nonEnglishLines.size <= (uniqueNonBlank.size * 0.15f).toInt().coerceAtLeast(1)
        ) {
            return@withContext ""
        }

        val nonEnglishSample = nonEnglishLines.joinToString("\n")
        var songDefaultLang = when {
            fullSongDetected != "auto" && fullSongDetected != "en" -> fullSongDetected
            nonEnglishSample.isNotBlank() -> detectSourceLanguageHint(nonEnglishSample, enrichedContext)
            else -> fullSongDetected
        }

        if (songDefaultLang == "auto" && nonEnglishSample.isNotBlank()) {
            val onlineDetected = detectLanguageOnlineViaGtx(nonEnglishSample)
            if (!onlineDetected.isNullOrBlank()) {
                songDefaultLang = onlineDetected
                onlineLangDetectCache[nonEnglishSample.hashCode()] = onlineDetected
            }
        }

        // First-pass line language detection
        val rawLineLangs = ConcurrentHashMap<String, String>()
        coroutineScope {
            uniqueNonBlank.map { orig ->
                async(Dispatchers.IO) {
                    if (!hasNonLatinScript(orig) && (isUniversalVocalOrOnomatopoeiaLine(orig) || isPureEnglishLine(orig))) {
                        rawLineLangs[orig] = "en"
                    } else {
                        rawLineLangs[orig] = detectSingleLineLanguage(orig, songDefaultLang)
                    }
                }
            }.awaitAll()
        }

        // Context-window smoothing: propagate dominant non-English language to adjacent "auto" lines
        val smoothedLineLangs = HashMap<String, String>(uniqueNonBlank.size)
        for (idx in uniqueNonBlank.indices) {
            val orig = uniqueNonBlank[idx]
            val current = rawLineLangs[orig] ?: "auto"
            if (current != "auto") {
                smoothedLineLangs[orig] = current
            } else {
                val windowVotes = mutableMapOf<String, Int>()
                for (offset in -3..3) {
                    if (offset == 0) continue
                    val neighbor = uniqueNonBlank.getOrNull(idx + offset) ?: continue
                    val nLang = rawLineLangs[neighbor] ?: "auto"
                    if (nLang != "auto" && nLang != "en") {
                        windowVotes[nLang] = (windowVotes[nLang] ?: 0) + (4 - abs(offset))
                    }
                }
                val bestNeighbor = windowVotes.maxByOrNull { it.value }?.key
                smoothedLineLangs[orig] = bestNeighbor ?: songDefaultLang
            }
        }

        val line2Map = ConcurrentHashMap<String, String>()
        val line3Map = ConcurrentHashMap<String, String>()
        val linePlans = mutableListOf<LinePlan>()

        coroutineScope {
            uniqueNonBlank.map { orig ->
                async(Dispatchers.IO) {
                    if (!hasNonLatinScript(orig) && isUniversalVocalOrOnomatopoeiaLine(orig)) {
                        // Universal vocal hooks stay clean 1-line
                    } else if (!hasNonLatinScript(orig) &&
                        !LyricsTranslatorProEngine.isLikelyFilipino(orig) &&
                        isPureEnglishLine(orig)
                    ) {
                        // Pure English lines never get non-Latin native script or Baybayin attached
                        if (!effectiveTarget.equals("en", ignoreCase = true)) {
                            synchronized(linePlans) {
                                linePlans.add(LinePlan(orig, "en", LyricDisplayRule.LATIN_BILINGUAL))
                            }
                        }
                    } else {
                        val poly = resolvePolyglotLineSegments(orig, effectiveTarget, songDefaultLang)
                        if (poly != null) {
                            if (poly.first.isNotBlank()) line2Map[orig] = decodeHtmlEntities(poly.first)
                            if (poly.second.isNotBlank()) line3Map[orig] = decodeHtmlEntities(poly.second)
                        } else {
                            val lineLang = smoothedLineLangs[orig] ?: songDefaultLang
                            val rule = when {
                                isFilipinoLanguage(lineLang) -> LyricDisplayRule.FILIPINO_BAYBAYIN_TRILINE
                                hasNonLatinScript(orig) -> LyricDisplayRule.NON_LATIN_TRILINE
                                nonLatinScriptLangCodes.contains(lineLang) -> LyricDisplayRule.ROMANIZED_NON_LATIN_TRILINE
                                lineLang == "en" && effectiveTarget.equals("en", ignoreCase = true) -> LyricDisplayRule.ENGLISH_ONLY
                                else -> LyricDisplayRule.LATIN_BILINGUAL
                            }
                            if (rule != LyricDisplayRule.ENGLISH_ONLY) {
                                synchronized(linePlans) { linePlans.add(LinePlan(orig, lineLang, rule)) }
                            }
                        }
                    }
                }
            }.awaitAll()
        }

        // Preserve exact chronological song order inside every language group so verse/chorus
        // pronouns, metaphors, and idioms translate with full narrative context
        val origOrderIndex = uniqueNonBlank.withIndex().associate { (i, line) -> line to i }
        val orderedLinePlans = linePlans.sortedBy { origOrderIndex[it.originalLine] ?: Int.MAX_VALUE }
        val grouped = orderedLinePlans.groupBy { it.rule to it.detectedLang }
        coroutineScope {
            grouped.map { (key, plans) ->
                val (rule, lang) = key
                val groupLines = plans.map { it.originalLine }
                val sameAsTarget = lang.equals(effectiveTarget, ignoreCase = true)
                val sourceParam = if (sameAsTarget) "auto" else lang
                async(Dispatchers.IO) {
                    when (rule) {
                        LyricDisplayRule.ROMANIZED_NON_LATIN_TRILINE -> {
                            val restoredList = restoreNativeScriptParallel(groupLines, lang)
                            val inputsForTrans = groupLines.indices.map { i ->
                                val nat = decodeHtmlEntities(restoredList.getOrNull(i).orEmpty()).trim()
                                if (nat.isNotBlank()) line2Map[groupLines[i]] = nat
                                nat.ifBlank { groupLines[i] }
                            }
                            if (!sameAsTarget) {
                                val translatedList = translateBatchParallel(
                                    lines = inputsForTrans,
                                    fallbackOriginalLines = groupLines,
                                    sourceLang = sourceParam,
                                    targetLang = effectiveTarget
                                )
                                groupLines.indices.forEach { i ->
                                    val tr = decodeHtmlEntities(translatedList.getOrNull(i).orEmpty().trim())
                                    if (tr.isNotBlank()) line3Map[groupLines[i]] = tr
                                }
                            }
                        }

                        LyricDisplayRule.NON_LATIN_TRILINE -> {
                            val pronDef = async { romanizeBatchParallel(groupLines) }
                            val transDef = if (!sameAsTarget) {
                                async {
                                    translateBatchParallel(
                                        lines = groupLines,
                                        fallbackOriginalLines = groupLines,
                                        sourceLang = sourceParam,
                                        targetLang = effectiveTarget
                                    )
                                }
                            } else null
                            val pronList = pronDef.await()
                            val transList = transDef?.await().orEmpty()
                            groupLines.indices.forEach { i ->
                                val pr = decodeHtmlEntities(pronList.getOrNull(i).orEmpty().trim())
                                val tr = decodeHtmlEntities(transList.getOrNull(i).orEmpty().trim())
                                if (pr.isNotBlank()) line2Map[groupLines[i]] = pr
                                if (tr.isNotBlank()) line3Map[groupLines[i]] = tr
                            }
                        }

                        LyricDisplayRule.FILIPINO_BAYBAYIN_TRILINE -> {
                            groupLines.forEach { line2Map[it] = toBaybayin(it) }
                            if (!sameAsTarget) {
                                val translatedList = translateBatchParallel(
                                    lines = groupLines,
                                    fallbackOriginalLines = groupLines,
                                    sourceLang = sourceParam,
                                    targetLang = effectiveTarget
                                )
                                groupLines.indices.forEach { i ->
                                    val tr = decodeHtmlEntities(translatedList.getOrNull(i).orEmpty().trim())
                                    if (tr.isNotBlank()) line3Map[groupLines[i]] = tr
                                }
                            }
                        }

                        else -> {
                            if (!sameAsTarget) {
                                val translatedList = translateBatchParallel(
                                    lines = groupLines,
                                    fallbackOriginalLines = groupLines,
                                    sourceLang = sourceParam,
                                    targetLang = effectiveTarget
                                )
                                groupLines.indices.forEach { i ->
                                    val tr = decodeHtmlEntities(translatedList.getOrNull(i).orEmpty().trim())
                                    if (tr.isNotBlank()) line3Map[groupLines[i]] = tr
                                }
                            }
                        }
                    }
                }
            }.awaitAll()
        }

        // Guaranteed zero-skip final pass across ALL languages: any non-target line missing or weak
        // gets a 3-line verse-context rescue + multi-tier explicit/auto/ProEngine fallback
        val missingTransPlans = orderedLinePlans.filter { plan ->
            !plan.detectedLang.equals(effectiveTarget, ignoreCase = true) && (
                line3Map[plan.originalLine].isNullOrBlank() ||
                    TranslationQualityValidator.isSuspicious(
                        plan.originalLine,
                        line3Map[plan.originalLine].orEmpty(),
                        effectiveTarget,
                        strongEnglishWords,
                        ::hasNonLatinScript
                    )
                )
        }
        if (missingTransPlans.isNotEmpty()) {
            val sem = Semaphore(6)
            coroutineScope {
                missingTransPlans.map { plan ->
                    async(Dispatchers.IO) {
                        sem.withPermit {
                            val primaryInput = if (plan.rule == LyricDisplayRule.ROMANIZED_NON_LATIN_TRILINE) {
                                line2Map[plan.originalLine]?.takeIf { it.isNotBlank() } ?: plan.originalLine
                            } else {
                                plan.originalLine
                            }
                            val explicitSrc = normalizeApiSourceLang(plan.detectedLang, effectiveTarget)
                            // Try contextual 3-line verse window FIRST so short/idiomatic lines keep song context
                            val posIdx = origOrderIndex[plan.originalLine] ?: -1
                            val prevCtx = if (posIdx > 0) uniqueNonBlank.getOrNull(posIdx - 1).orEmpty() else ""
                            val nextCtx = if (posIdx >= 0) uniqueNonBlank.getOrNull(posIdx + 1).orEmpty() else ""
                            var rescue = if (prevCtx.isNotBlank() || nextCtx.isNotBlank()) {
                                val ctxPayload = buildString {
                                    if (prevCtx.isNotBlank()) append("[#0#] ").append(prevCtx).append('\n')
                                    append("[#1#] ").append(primaryInput)
                                    if (nextCtx.isNotBlank()) append('\n').append("[#2#] ").append(nextCtx)
                                }
                                val rawCtx = translateChunkFastRace(ctxPayload, explicitSrc, effectiveTarget, expectedLineCount = -1)
                                extractAnchoredSlot(rawCtx.orEmpty(), targetSlot = 1)
                            } else ""

                            if (rescue.isBlank() || TranslationQualityValidator.isSuspicious(
                                    plan.originalLine, rescue, effectiveTarget, strongEnglishWords, ::hasNonLatinScript
                                )
                            ) {
                                rescue = decodeHtmlEntities(
                                    translateChunkFastRace(primaryInput, explicitSrc, effectiveTarget, expectedLineCount = 1)
                                        ?.lines()?.firstOrNull()?.trim().orEmpty()
                                )
                            }
                            if (rescue.isBlank() || TranslationQualityValidator.isSuspicious(
                                    plan.originalLine, rescue, effectiveTarget, strongEnglishWords, ::hasNonLatinScript
                                )
                            ) {
                                rescue = decodeHtmlEntities(
                                    translateChunkFastRace(plan.originalLine, explicitSrc, effectiveTarget, expectedLineCount = 1)
                                        ?.lines()?.firstOrNull()?.trim().orEmpty()
                                )
                            }
                            if (rescue.isBlank() || TranslationQualityValidator.isSuspicious(
                                    plan.originalLine, rescue, effectiveTarget, strongEnglishWords, ::hasNonLatinScript
                                )
                            ) {
                                rescue = decodeHtmlEntities(
                                    translateChunkFastRace(plan.originalLine, "auto", effectiveTarget, expectedLineCount = 1)
                                        ?.lines()?.firstOrNull()?.trim().orEmpty()
                                )
                            }
                            if (rescue.isBlank() || TranslationQualityValidator.isSuspicious(
                                    plan.originalLine, rescue, effectiveTarget, strongEnglishWords, ::hasNonLatinScript
                                )
                            ) {
                                val proRes = runCatching {
                                    LyricsTranslatorProEngine.translateLineFast(primaryInput, effectiveTarget, explicitSrc)
                                }.getOrNull()?.trim().orEmpty()
                                if (proRes.isNotBlank() && !proRes.equals(primaryInput, ignoreCase = true) &&
                                    !(effectiveTarget.startsWith("en", true) && hasNonLatinScript(proRes))
                                ) {
                                    rescue = decodeHtmlEntities(proRes)
                                }
                            }
                            if (rescue.isNotBlank()) {
                                val polished = if (effectiveTarget.startsWith("en", ignoreCase = true)) {
                                    LyricsTranslatorProEngine.postProcessTranslation(plan.originalLine, rescue)
                                } else {
                                    rescue
                                }
                                if (polished.isNotBlank() &&
                                    !(effectiveTarget.startsWith("en", true) && hasNonLatinScript(polished))
                                ) {
                                    line3Map[plan.originalLine] = polished
                                }
                            }
                        }
                    }
                }.awaitAll()
            }
        }

        // Always emit every line's timestamp (even when outputLine is empty for
        // ENGLISH_ONLY lines) so 1-to-1 line alignment in LrcParser never shifts subsequent lines
        val formatted = buildString {
            parsed.lines.forEach { line ->
                val rawOrig = cleanInputText(line.text)
                val rawLine2 = decodeHtmlEntities(line2Map[rawOrig].orEmpty())
                    .replace('\n', ' ')
                    .replace("|||", "")
                    .trim()
                val rawTransRaw = decodeHtmlEntities(line3Map[rawOrig].orEmpty())
                    .replace('\n', ' ')
                    .replace("|||", "")
                    .trim()
                val rawTrans = if (rawTransRaw.isNotBlank() && effectiveTarget.startsWith("en", ignoreCase = true)) {
                    LyricsTranslatorProEngine.postProcessTranslation(rawOrig, rawTransRaw)
                } else {
                    rawTransRaw
                }

                val cleanTrans = when {
                    rawTrans.isBlank() -> ""
                    hasNonLatinScript(rawTrans) && effectiveTarget.equals("en", ignoreCase = true) -> ""
                    rawTrans.equals(rawOrig, ignoreCase = true) && effectiveTarget.equals("en", ignoreCase = true) &&
                        hasNonLatinScript(rawOrig) -> ""
                    else -> rawTrans
                }

                val outputLine = when {
                    rawLine2.isNotBlank() && cleanTrans.isNotBlank() ->
                        "$rawLine2$TRILINE_DELIMITER$cleanTrans"
                    rawLine2.isNotBlank() ->
                        "$rawLine2$TRILINE_DELIMITER"
                    cleanTrans.isNotBlank() ->
                        cleanTrans
                    else -> ""
                }

                // Emit KEEP_ENGLISH_SENTINEL for skipped English/vocal lines so
                // LrcParser never steals an adjacent foreign line's translation or shifts unsynced indices
                val serializedLine = outputLine.ifBlank { LrcParser.KEEP_ENGLISH_SENTINEL }
                if (parsed.isSynced) {
                    val ms = line.timestampMs.coerceAtLeast(0L)
                    val mins = ms / 60_000L
                    val secs = (ms % 60_000L) / 1000L
                    val cs = (ms % 1000L) / 10L
                    append(String.format(Locale.US, "[%02d:%02d.%02d]", mins, secs, cs))
                    append(serializedLine)
                    append('\n')
                } else {
                    append(serializedLine)
                    append('\n')
                }
            }
        }.trimEnd()

        if (formatted.isNotBlank()) {
            translationCache[cacheKey] = formatted
        }
        formatted
    }

    suspend fun buildCompleteTriLineEntries(
        lrcText: String,
        targetLangCode: String = activeTargetLanguageCode
    ): List<BilingualLineResult> = withContext(Dispatchers.IO) {
        val parsed = LrcParser.parse(lrcText)
        if (parsed.lines.isEmpty()) return@withContext emptyList()
        val transLrc = translateLrc(lrcText, targetLangCode)
        val parsedWithTrans = LrcParser.parse(lrcText, transLrc)

        parsedWithTrans.lines.map { line ->
            val orig = cleanInputText(line.text)
            val (line2, line3) = splitDualTranslation(line.translation)
            when {
                hasNonLatinScript(orig) -> BilingualLineResult(
                    originalLine = orig,
                    nativeScript = orig,
                    romanization = line2.ifBlank { offlinePhoneticTransliterate(orig) },
                    translation = line3
                )
                line2.isNotBlank() -> BilingualLineResult(
                    originalLine = orig,
                    nativeScript = line2,
                    romanization = orig,
                    translation = line3
                )
                else -> BilingualLineResult(orig, "", "", line3)
            }
        }
    }

    private suspend fun restoreNativeScriptParallel(
        lines: List<String>,
        langCode: String
    ): List<String> = coroutineScope {
        val itc = inputToolsCodeMap[langCode]
        val sem = Semaphore(6)
        lines.map { raw ->
            async(Dispatchers.IO) {
                val clean = cleanInputText(raw)
                if (clean.isBlank() || isPureEnglishLine(clean) || isUniversalVocalOrOnomatopoeiaLine(clean)) {
                    return@async ""
                }
                val key = "$langCode|${clean.lowercase(Locale.US)}"
                nativeScriptCache[key]?.let { return@async it }

                // Normalize Kazakh 2021 Latin letters (q -> k, ğ -> g, ñ/ń -> n, ş -> sh, ä -> a, ı -> y, ö -> o, ü -> u)
                // so Google Input Tools (`kk-t-i0-und`) restores accurate Kazakh Cyrillic
                val inputToolsQuery = when (langCode) {
                    "hy", "hyw", "ka" -> clean.replace("'", "")
                    "kk" -> clean
                        .replace("ş", "sh").replace("Ş", "Sh")
                        .replace("ğ", "g").replace("Ğ", "G")
                        .replace("q", "k").replace("Q", "K")
                        .replace("ñ", "n").replace("Ñ", "N")
                        .replace("ń", "n").replace("Ń", "N")
                        .replace("ä", "a").replace("Ä", "A")
                        .replace("ö", "o").replace("Ö", "O")
                        .replace("ü", "u").replace("Ü", "U")
                        .replace("ı", "y").replace("İ", "I")
                        .replace("ú", "u").replace("Ú", "U")
                        .replace("ý", "y").replace("Ý", "Y")
                    else -> clean
                }

                val localContextual = ContextualScriptRestorer.restore(clean, langCode)
                    .takeIf { it.isNotBlank() && hasNonLatinScript(it) }

                val online = if (itc != null) {
                    sem.withPermit {
                        withTimeoutOrNull(2600L) {
                            transliterateViaInputTools(inputToolsQuery, itc)
                        }?.takeIf { it.isNotBlank() && hasNonLatinScript(it) }
                    }
                } else null

                val restored = decodeHtmlEntities(
                    online
                        ?: localContextual
                        ?: offlineReverseTransliterate(clean, langCode)
                )
                if (restored.isNotBlank()) {
                    nativeScriptCache[key] = restored
                }
                restored
            }
        }.awaitAll()
    }

    private fun transliterateViaInputTools(line: String, itc: String): String? = runCatching {
        val q = URLEncoder.encode(line.take(240), "UTF-8")
        val url = "https://inputtools.google.com/request?text=$q&itc=$itc&num=1&cp=0&cs=1&ie=utf-8&oe=utf-8"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Android 15; Mobile) Bounze/3.0")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching null
            val body = resp.body?.string() ?: return@runCatching null
            val root = JSONArray(body)
            if (root.optString(0) != "SUCCESS") return@runCatching null
            val entries = root.optJSONArray(1) ?: return@runCatching null
            buildString {
                for (i in 0 until entries.length()) {
                    val item = entries.optJSONArray(i) ?: continue
                    val candidates = item.optJSONArray(1)
                    val best = candidates?.optString(0)?.trim()
                    if (!best.isNullOrBlank()) {
                        if (isNotEmpty()) append(' ')
                        append(best)
                    }
                }
            }.trim().takeIf { it.isNotBlank() }
        }
    }.getOrNull()

    private fun offlineReverseTransliterate(line: String, langCode: String): String {
        val contextual = ContextualScriptRestorer.restore(line, langCode)
        if (contextual.isNotBlank() && hasNonLatinScript(contextual)) return contextual
        val table: List<Pair<String, String>> = when (langCode) {
            "kk" -> listOf(
                "shch" to "щ", "zh" to "ж", "sh" to "ш", "ch" to "ч", "kh" to "х", "gh" to "ғ",
                "ng" to "ң", "ya" to "я", "yu" to "ю", "yo" to "ё", "ts" to "ц",
                "ş" to "ш", "ğ" to "ғ", "ñ" to "ң", "ń" to "ң", "ä" to "ә", "ö" to "ө",
                "ü" to "ү", "ı" to "ы", "ú" to "ұ", "ý" to "у", "q" to "қ",
                "a" to "а", "b" to "б", "v" to "в", "w" to "у", "g" to "г", "d" to "д", "e" to "е",
                "z" to "з", "i" to "і", "y" to "ы", "k" to "к", "l" to "л",
                "m" to "м", "n" to "н", "o" to "о", "p" to "п", "r" to "р", "s" to "с",
                "t" to "т", "u" to "у", "f" to "ф", "h" to "һ", "j" to "ж"
            )
            "mk" -> listOf(
                "dzh" to "џ", "dž" to "џ", "gj" to "ѓ", "kj" to "ќ", "lj" to "љ", "nj" to "њ",
                "zh" to "ж", "sh" to "ш", "ch" to "ч", "dz" to "ѕ", "ts" to "ц",
                "ž" to "ж", "š" to "ш", "č" to "ч", "ć" to "ќ", "đ" to "ѓ",
                "a" to "а", "b" to "б", "v" to "в", "g" to "г", "d" to "д", "e" to "е",
                "z" to "з", "i" to "и", "j" to "ј", "k" to "к", "l" to "л", "m" to "м",
                "n" to "н", "o" to "о", "p" to "п", "r" to "р", "s" to "с", "t" to "т",
                "u" to "у", "f" to "ф", "h" to "х", "c" to "ц"
            )
            "sr", "cnr" -> listOf(
                "dž" to "џ", "dzh" to "џ", "dj" to "ђ", "lj" to "љ", "nj" to "њ",
                "ž" to "ж", "š" to "ш", "č" to "ч", "ć" to "ћ", "đ" to "ђ",
                "zh" to "ж", "sh" to "ш", "ch" to "ч",
                "a" to "а", "b" to "б", "v" to "в", "g" to "г", "d" to "д", "e" to "е",
                "z" to "з", "i" to "и", "j" to "ј", "k" to "к", "l" to "л", "m" to "м",
                "n" to "н", "o" to "о", "p" to "п", "r" to "р", "s" to "с", "t" to "т",
                "u" to "у", "f" to "ф", "h" to "х", "c" to "ц"
            )
            "uk" -> listOf(
                "shch" to "щ", "zh" to "ж", "sh" to "ш", "ch" to "ч", "kh" to "х", "ts" to "ц",
                "ya" to "я", "ia" to "я", "yu" to "ю", "iu" to "ю", "ye" to "є", "ie" to "є", "yi" to "ї",
                "a" to "а", "b" to "б", "v" to "в", "h" to "г", "g" to "ґ", "d" to "д", "e" to "е",
                "z" to "з", "y" to "и", "i" to "і", "k" to "к", "l" to "л", "m" to "м",
                "n" to "н", "o" to "о", "p" to "п", "r" to "р", "s" to "с", "t" to "т",
                "u" to "у", "f" to "ф", "j" to "й"
            )
            "be" -> listOf(
                "zh" to "ж", "sh" to "ш", "ch" to "ч", "kh" to "х", "ts" to "ц",
                "ya" to "я", "ia" to "я", "yu" to "ю", "iu" to "ю", "yo" to "ё", "ye" to "е", "ie" to "е",
                "a" to "а", "b" to "б", "v" to "в", "h" to "г", "g" to "г", "d" to "д", "e" to "е",
                "z" to "з", "i" to "і", "y" to "ы", "w" to "ў", "k" to "к", "l" to "л", "m" to "м",
                "n" to "н", "o" to "о", "p" to "п", "r" to "р", "s" to "с", "t" to "т",
                "u" to "у", "f" to "ф", "j" to "й"
            )
            "bg" -> listOf(
                "sht" to "щ", "zh" to "ж", "sh" to "ш", "ch" to "ч", "kh" to "х", "ts" to "ц",
                "ya" to "я", "yu" to "ю",
                "a" to "а", "b" to "б", "v" to "в", "g" to "г", "d" to "д", "e" to "е",
                "z" to "з", "i" to "и", "y" to "й", "k" to "к", "l" to "л", "m" to "м",
                "n" to "н", "o" to "о", "p" to "п", "r" to "р", "s" to "с", "t" to "т",
                "u" to "у", "f" to "ф", "h" to "х"
            )
            "ru" -> listOf(
                "shch" to "щ", "zh" to "ж", "sh" to "ш", "ch" to "ч", "kh" to "х", "ts" to "ц",
                "ya" to "я", "yu" to "ю", "yo" to "ё", "ye" to "е",
                "a" to "а", "b" to "б", "v" to "в", "g" to "г", "d" to "д", "e" to "е",
                "z" to "з", "i" to "и", "y" to "ы", "k" to "к", "l" to "л", "m" to "м",
                "n" to "н", "o" to "о", "p" to "п", "r" to "р", "s" to "с", "t" to "т",
                "u" to "у", "f" to "ф", "h" to "х", "j" to "й"
            )
            "ka" -> listOf(
                "ts'" to "წ", "ch'" to "ჭ", "t'" to "თ", "p'" to "ფ", "k'" to "ქ", "q'" to "ყ",
                "sh" to "შ", "ch" to "ჩ", "zh" to "ჟ", "kh" to "ხ", "gh" to "ღ", "ts" to "ც",
                "dz" to "ძ", "th" to "თ", "ph" to "ფ",
                "a" to "ა", "b" to "ბ", "g" to "გ", "d" to "დ", "e" to "ე", "v" to "ვ",
                "z" to "ზ", "t" to "ტ", "i" to "ი", "k" to "კ", "l" to "ლ", "m" to "მ",
                "n" to "ნ", "o" to "ო", "p" to "პ", "r" to "რ", "s" to "ს", "u" to "უ",
                "q" to "ყ", "y" to "ყ", "c" to "ც", "j" to "ჯ", "h" to "ჰ", "x" to "ხ"
            )
            "iw", "he" -> listOf(
                "sh" to "ש", "ch" to "ח", "kh" to "ח", "ts" to "צ", "tz" to "צ", "th" to "ת",
                "a" to "א", "b" to "ב", "v" to "ו", "g" to "ג", "d" to "ד", "h" to "ה",
                "o" to "ו", "u" to "ו", "z" to "ז", "t" to "ת", "y" to "י", "i" to "י",
                "k" to "כ", "l" to "ל", "m" to "מ", "n" to "נ", "s" to "ס", "e" to "ע",
                "p" to "פ", "f" to "פ", "q" to "ק", "r" to "ר"
            )
            "ar", "arz", "fa", "ur" -> listOf(
                "sh" to "ش", "kh" to "خ", "gh" to "غ", "th" to "ث", "dh" to "ذ", "ch" to "چ",
                "a" to "ا", "b" to "ب", "t" to "ت", "j" to "ج", "h" to "ح", "d" to "د",
                "r" to "ر", "z" to "ز", "s" to "س", "f" to "ف", "q" to "ق", "k" to "ك",
                "l" to "ل", "m" to "م", "n" to "ن", "w" to "و", "o" to "و", "u" to "و",
                "y" to "ي", "i" to "ي", "e" to "ي"
            )
            "ce", "ky", "mn", "tg" -> listOf(
                "shch" to "щ", "zh" to "ж", "sh" to "ш", "ch" to "ч", "kh" to "х", "gh" to "ғ",
                "ng" to "ң", "ya" to "я", "yu" to "ю", "yo" to "ё", "ts" to "ц", "hw" to "хь",
                "a" to "а", "b" to "б", "v" to "в", "g" to "г", "d" to "д", "e" to "е",
                "z" to "з", "i" to "и", "y" to "ы", "k" to "к", "q" to "қ", "l" to "л",
                "m" to "м", "n" to "н", "o" to "о", "p" to "п", "r" to "р", "s" to "с",
                "t" to "т", "u" to "у", "f" to "ф", "h" to "х", "j" to "ж"
            )
            "hy", "hyw" -> listOf(
                "ch'" to "չ", "ts'" to "ց", "t'" to "թ", "p'" to "փ", "k'" to "ք",
                "sh" to "շ", "ch" to "ճ", "zh" to "ժ", "kh" to "խ", "gh" to "ղ", "ts" to "ծ",
                "dz" to "ձ", "ye" to "ե", "ev" to "և", "dj" to "ջ", "ou" to "ու",
                "a" to "ա", "b" to "բ", "g" to "գ", "d" to "դ", "e" to "ե", "z" to "զ",
                "i" to "ի", "l" to "լ", "k" to "կ", "h" to "հ", "m" to "մ", "y" to "ը",
                "n" to "ն", "o" to "ո", "p" to "պ", "j" to "ջ", "r" to "ր", "s" to "ս",
                "v" to "վ", "t" to "տ", "u" to "ու", "q" to "ք", "f" to "ֆ", "x" to "խ"
            )
            "el" -> listOf(
                "th" to "θ", "ch" to "χ", "ps" to "ψ", "ks" to "ξ", "ou" to "ου", "ei" to "ει",
                "ai" to "αι", "oi" to "οι", "nt" to "ντ", "mp" to "μπ", "gk" to "γκ",
                "a" to "α", "b" to "β", "v" to "β", "g" to "γ", "d" to "δ", "e" to "ε",
                "z" to "ζ", "i" to "ι", "k" to "κ", "l" to "λ", "m" to "μ", "n" to "ν",
                "x" to "ξ", "o" to "ο", "w" to "ω", "p" to "π", "r" to "ρ", "s" to "σ",
                "t" to "τ", "y" to "υ", "u" to "ου", "f" to "φ", "h" to "η"
            )
            "hi" -> listOf(
                "sh" to "श", "ch" to "च", "kh" to "ख", "gh" to "घ", "th" to "थ", "dh" to "ध",
                "ph" to "फ", "bh" to "भ", "aa" to "आ", "ee" to "ई", "oo" to "ऊ",
                "a" to "अ", "i" to "इ", "u" to "उ", "e" to "ए", "o" to "ओ",
                "k" to "क", "g" to "ग", "j" to "ज", "t" to "त", "d" to "द", "n" to "न",
                "p" to "प", "b" to "ब", "m" to "म", "y" to "य", "r" to "र", "l" to "ल",
                "v" to "व", "w" to "व", "s" to "स", "h" to "ह"
            )
            else -> return ""
        }

        val lower = normalizeApostrophesAndQuotes(line).lowercase(Locale.US)
        val out = StringBuilder()
        var i = 0
        while (i < lower.length) {
            var matched = false
            for ((lat, nat) in table) {
                if (lower.startsWith(lat, i)) {
                    out.append(nat)
                    i += lat.length
                    matched = true
                    break
                }
            }
            if (!matched) {
                out.append(line[i])
                i++
            }
        }
        return out.toString().trim()
    }

    private suspend fun translateBatchParallel(
        lines: List<String>,
        fallbackOriginalLines: List<String>,
        sourceLang: String,
        targetLang: String
    ): List<String> = coroutineScope {
        val chunkSize = 10
        val sem = Semaphore(6)
        val chunks = (0 until lines.size step chunkSize).map { start ->
            start to (start + chunkSize).coerceAtMost(lines.size)
        }

        val chunkResults = chunks.map { (start, end) ->
            async(Dispatchers.IO) {
                sem.withPermit {
                    translateSliceAnchored(
                        slice = lines.subList(start, end),
                        origSlice = fallbackOriginalLines.subList(start, end),
                        sourceLang = sourceLang,
                        targetLang = targetLang
                    )
                }
            }
        }.awaitAll()

        val flattened = chunkResults.flatten()
        if (flattened.any { it.isNotBlank() }) flattened else emptyList()
    }

    private fun normalizeApiSourceLang(sourceLang: String, targetLang: String): String {
        val raw = sourceLang.trim().lowercase(Locale.US)
        if (raw.isBlank() || raw == "auto" || raw.equals(targetLang.trim(), ignoreCase = true)) return "auto"
        return when (raw) {
            "fil" -> "tl"
            "hyw" -> "hy"
            "he" -> "iw"
            "cnr" -> "sr"
            "arz" -> "ar"
            "zh" -> "zh-CN"
            "nb", "nn" -> "no"
            "krl", "olo" -> "fi"
            "syr" -> "ar"
            "hil", "war", "bik", "pam", "pag" -> "tl"
            else -> if (raw.matches(Regex("^[a-z]{2,3}(-[a-z]{2,4})?$"))) raw else "auto"
        }
    }

    private fun normalizeApiTargetLang(targetLang: String, provider: String = "gtx"): String {
        val raw = targetLang.trim()
        if (raw.isBlank()) return "en"
        val low = raw.lowercase(Locale.US)
        val mapped = when (low) {
            "fil", "hil", "war", "bik", "pam", "pag" -> "tl"
            "hyw" -> "hy"
            "cnr" -> "sr"
            "arz", "syr" -> "ar"
            "nb", "nn" -> "no"
            "krl", "olo" -> "fi"
            "zh", "zh-hans" -> "zh-CN"
            "zh-hant" -> "zh-TW"
            "en-us", "en-gb" -> "en"
            "he", "iw" -> if (provider == "gtx" || provider == "clients5") "iw" else "he"
            else -> if (raw.contains('-')) {
                val parts = raw.split('-', limit = 2)
                "${parts[0].lowercase(Locale.US)}-${parts[1].uppercase(Locale.US)}"
            } else low
        }
        return if (mapped.matches(Regex("^[a-z]{2,3}(-[A-Za-z]{2,4})?$"))) mapped else "en"
    }

    private fun foldUnicodeDigits(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            val num = Character.getNumericValue(ch)
            if (num in 0..9 && ch !in '0'..'9') sb.append(('0'.code + num).toChar())
            else if (ch == '＃') sb.append('#')
            else sb.append(ch)
        }
        return sb.toString()
    }

    private fun extractAnchoredSlot(raw: String, targetSlot: Int): String {
        if (raw.isBlank()) return ""
        val folded = foldUnicodeDigits(raw)
        val markerRegex = Regex("""(?:<<<|[\[\(【])\s*#?\s*(\d+)\s*#?\s*(?:>>>|[\]\)】])\s*""")
        val matches = markerRegex.findAll(folded).toList()
        for (i in matches.indices) {
            val slot = matches[i].groupValues[1].toIntOrNull() ?: continue
            if (slot == targetSlot) {
                val start = matches[i].range.last + 1
                val end = if (i + 1 < matches.size) matches[i + 1].range.first else folded.length
                if (start <= end) {
                    return decodeHtmlEntities(folded.substring(start, end))
                        .replace('\n', ' ')
                        .replace(Regex("""(?:<<<|[\[\(【])\s*#?\s*\d+\s*#?\s*(?:>>>|[\]\)】])"""), "")
                        .replace(Regex("\\s+"), " ")
                        .trim()
                }
            }
        }
        return ""
    }

    private suspend fun translateSliceAnchored(
        slice: List<String>,
        origSlice: List<String>,
        sourceLang: String,
        targetLang: String
    ): List<String> {
        if (slice.isEmpty()) return emptyList()
        val effectiveApiSource = normalizeApiSourceLang(sourceLang, targetLang)
        if (slice.size == 1) {
            val single = translateChunkFastRace(slice[0], effectiveApiSource, targetLang, expectedLineCount = 1)
                ?: translateChunkFastRace(origSlice[0], effectiveApiSource, targetLang, expectedLineCount = 1)
                ?: translateChunkFastRace(origSlice[0], "auto", targetLang, expectedLineCount = 1)
            val cleanedSingle = decodeHtmlEntities(single.orEmpty()).replace('\n', ' ').replace(Regex("\\s+"), " ").trim()
            return listOf(cleanedSingle)
        }

        // Fast, marker-free newline batching FIRST: preserves exact 1:1 sentence structure across CJK, RTL,
        // and all Latin/Slavic scripts without synthetic bracket tokens warping machine translation context!
        val newlinePayload = slice.joinToString("\n")
        val pureNewlineResp = translateChunkFastRace(
            newlinePayload,
            effectiveApiSource,
            targetLang,
            expectedLineCount = slice.size
        )
        val parsedSlots: List<String>? = if (!pureNewlineResp.isNullOrBlank()) {
            val lines = pureNewlineResp.split('\n').map { it.trim() }
            if (lines.size == slice.size && lines.all { it.isNotBlank() }) lines else null
        } else null

        val resolvedSlots = parsedSlots ?: run {
            val anchoredPayload = slice.mapIndexed { idx, s -> "[#$idx#] $s" }.joinToString("\n")
            val rawResp = translateChunkFastRace(anchoredPayload, effectiveApiSource, targetLang, expectedLineCount = -slice.size)
                ?: translateChunkFastRace(
                    origSlice.mapIndexed { idx, s -> "[#$idx#] $s" }.joinToString("\n"),
                    effectiveApiSource,
                    targetLang,
                    expectedLineCount = -slice.size
                )
                ?: if (effectiveApiSource != "auto") {
                    translateChunkFastRace(
                        origSlice.mapIndexed { idx, s -> "[#$idx#] $s" }.joinToString("\n"),
                        "auto",
                        targetLang,
                        expectedLineCount = -slice.size
                    )
                } else null
            rawResp?.let { parseAnchoredResponse(it, slice.size) }
        }

        if (resolvedSlots != null) {
            val validated = slice.indices.map { idx ->
                val candidate = decodeHtmlEntities(resolvedSlots[idx])
                    .replace(Regex("""(?:<<<|[\[\(【])\s*#?\s*\d+\s*#?\s*(?:>>>|[\]\)】])"""), "")
                    .replace(Regex("\\s+"), " ")
                    .trim()
                if (candidate.isNotBlank() &&
                    !TranslationQualityValidator.isSuspicious(
                        origSlice[idx], candidate, targetLang, strongEnglishWords, ::hasNonLatinScript
                    )
                ) {
                    candidate
                } else {
                    val prevL = slice.getOrNull(idx - 1).orEmpty()
                    val nextL = slice.getOrNull(idx + 1).orEmpty()
                    val ctxRescue = if (prevL.isNotBlank() || nextL.isNotBlank()) {
                        val ctxPayload = buildString {
                            if (prevL.isNotBlank()) append("[#0#] ").append(prevL).append('\n')
                            append("[#1#] ").append(slice[idx])
                            if (nextL.isNotBlank()) append('\n').append("[#2#] ").append(nextL)
                        }
                        extractAnchoredSlot(
                            translateChunkFastRace(ctxPayload, effectiveApiSource, targetLang, expectedLineCount = -1).orEmpty(),
                            targetSlot = 1
                        ).takeUnless {
                            TranslationQualityValidator.isSuspicious(
                                origSlice[idx], it, targetLang, strongEnglishWords, ::hasNonLatinScript
                            )
                        }.orEmpty()
                    } else ""

                    val rescue = ctxRescue.ifBlank {
                        translateChunkFastRace(slice[idx], effectiveApiSource, targetLang, expectedLineCount = 1)
                            ?.replace('\n', ' ')?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
                    }.ifBlank {
                        translateChunkFastRace(origSlice[idx], effectiveApiSource, targetLang, expectedLineCount = 1)
                            ?.replace('\n', ' ')?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
                    }.ifBlank {
                        translateChunkFastRace(origSlice[idx], "auto", targetLang, expectedLineCount = 1)
                            ?.replace('\n', ' ')?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
                    }.ifBlank {
                        runCatching {
                            LyricsTranslatorProEngine.translateLineFast(slice[idx], targetLang, effectiveApiSource)
                        }.getOrNull().orEmpty()
                    }
                    decodeHtmlEntities(rescue)
                        .replace(Regex("""(?:<<<|[\[\(【])\s*#?\s*\d+\s*#?\s*(?:>>>|[\]\)】])"""), "")
                        .replace(Regex("\\s+"), " ")
                        .trim()
                }
            }
            return validated
        }

        val mid = slice.size / 2
        val left = translateSliceAnchored(slice.subList(0, mid), origSlice.subList(0, mid), sourceLang, targetLang)
        val right = translateSliceAnchored(slice.subList(mid, slice.size), origSlice.subList(mid, origSlice.size), sourceLang, targetLang)
        return left + right
    }

    private fun parseAnchoredResponse(raw: String, expectedCount: Int): List<String>? {
        val folded = foldUnicodeDigits(raw)
        val slots = arrayOfNulls<String>(expectedCount)
        val markerRegex = Regex("""(?:<<<|[\[\(【])\s*#\s*(\d+)\s*#?\s*(?:>>>|[\]\)】])\s*""")
        val matches = markerRegex.findAll(folded).toList()
        if (matches.size < expectedCount) return null

        for (mIdx in matches.indices) {
            val match = matches[mIdx]
            val slotIdx = match.groupValues[1].toIntOrNull() ?: continue
            if (slotIdx !in 0 until expectedCount) continue
            val contentStart = match.range.last + 1
            val contentEnd = if (mIdx + 1 < matches.size) matches[mIdx + 1].range.first else folded.length
            if (contentStart <= contentEnd && slots[slotIdx].isNullOrBlank()) {
                slots[slotIdx] = folded.substring(contentStart, contentEnd).replace('\n', ' ').trim()
            }
        }
        if (slots.any { it.isNullOrBlank() }) return null
        return slots.map { it.orEmpty() }
    }

    private suspend fun translateChunkFastRace(
        text: String,
        sourceLang: String,
        targetLang: String,
        expectedLineCount: Int
    ): String? {
        if (text.isBlank()) return null

        fun isAcceptable(candidate: String?): Boolean {
            if (candidate.isNullOrBlank()) return false
            if (expectedLineCount > 1 && candidate.split('\n').size != expectedLineCount) return false
            if (expectedLineCount < -1) {
                return parseAnchoredResponse(candidate, -expectedLineCount) != null
            }
            if (expectedLineCount == -1) {
                val folded = foldUnicodeDigits(candidate)
                return Regex("""(?:<<<|[\[\(【])\s*#\s*[01]\s*#?\s*(?:>>>|[\]\)】])""").containsMatchIn(folded)
            }
            return !TranslationQualityValidator.isSuspicious(text, candidate, targetLang, strongEnglishWords, ::hasNonLatinScript)
        }

        // Primary fast path: Google GTX POST (supports up to 5000+ chars with zero 414 URL overflow and halves 429 rate burn!)
        if (!TranslationEndpointTracker.isCoolingDown("gtx")) {
            val gtxRes = withTimeoutOrNull(4_500L) { translateViaGtxAsync(text, sourceLang, targetLang) }
            if (gtxRes == null) {
                TranslationEndpointTracker.recordFailure("gtx")
            } else if (isAcceptable(gtxRes)) {
                TranslationEndpointTracker.recordSuccess("gtx")
                return gtxRes
            }
        }

        // Fast failover #1: Google clients5 (cancellable async)
        if (!TranslationEndpointTracker.isCoolingDown("clients5")) {
            val c5Res = withTimeoutOrNull(4_000L) { translateViaClients5Async(text, sourceLang, targetLang) }
            if (c5Res == null) {
                TranslationEndpointTracker.recordFailure("clients5")
            } else if (isAcceptable(c5Res)) {
                TranslationEndpointTracker.recordSuccess("clients5")
                return c5Res
            }
        }

        if (sourceLang != "auto") {
            val gtxRetry = withTimeoutOrNull(3_800L) { translateViaGtxAsync(text, "auto", targetLang) }
            if (isAcceptable(gtxRetry)) return gtxRetry
        }

        val mobileWeb = translateViaGoogleMobileWeb(text, sourceLang, targetLang)
        if (isAcceptable(mobileWeb)) return mobileWeb

        val lingva = translateViaLingva(text, sourceLang, targetLang)
        if (isAcceptable(lingva)) return lingva

        return translateViaMyMemory(text, sourceLang, targetLang)?.takeIf { isAcceptable(it) }
    }

    private suspend fun executeHttpTextCancellable(req: Request): String? =
        kotlinx.coroutines.suspendCancellableCoroutine { cont ->
            val call = client.newCall(req)
            cont.invokeOnCancellation { runCatching { call.cancel() } }
            call.enqueue(object : okhttp3.Callback {
                override fun onFailure(call: okhttp3.Call, e: java.io.IOException) {
                    if (cont.isActive) cont.resumeWith(Result.success(null))
                }
                override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                    val text = runCatching {
                        response.use { r -> if (r.isSuccessful) r.body?.string() else null }
                    }.getOrNull()
                    if (cont.isActive) cont.resumeWith(Result.success(text))
                }
            })
        }

    private fun parseGtxSentences(body: String): String? = runCatching {
        val root = JSONArray(body)
        val sentences = root.optJSONArray(0) ?: return@runCatching null
        buildString {
            for (i in 0 until sentences.length()) {
                val seg = sentences.optJSONArray(i)?.optString(0)
                if (!seg.isNullOrEmpty()) append(seg)
            }
        }.trim().takeIf { it.isNotBlank() }
    }.getOrNull()

    private fun buildGtxPostRequest(text: String, sourceLang: String, targetLang: String, dtParam: String = "t"): Request {
        val tl = normalizeApiTargetLang(targetLang, "gtx")
        val formBody = okhttp3.FormBody.Builder(Charsets.UTF_8)
            .add("q", text)
            .build()
        val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=$sourceLang&tl=$tl&dt=$dtParam"
        return Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Android 15; Mobile) Bounze/3.8")
            .post(formBody)
            .build()
    }

    private suspend fun translateViaGtxAsync(text: String, sourceLang: String, targetLang: String): String? {
        val body = executeHttpTextCancellable(buildGtxPostRequest(text, sourceLang, targetLang, "t")) ?: return null
        return parseGtxSentences(body)
    }

    private fun translateViaGtx(text: String, sourceLang: String, targetLang: String): String? = runCatching {
        val req = buildGtxPostRequest(text, sourceLang, targetLang, "t")
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching null
            val body = resp.body?.string() ?: return@runCatching null
            parseGtxSentences(body)
        }
    }.getOrNull()

    private suspend fun translateViaClients5Async(text: String, sourceLang: String, targetLang: String): String? {
        val sl = if (sourceLang.isBlank()) "auto" else sourceLang
        val tl = normalizeApiTargetLang(targetLang, "clients5")
        val formBody = okhttp3.FormBody.Builder(Charsets.UTF_8).add("q", text).build()
        val url = "https://clients5.google.com/translate_a/t?client=dict-chrome-ex&sl=$sl&tl=$tl"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 Chrome/134.0.0.0 Mobile Safari/537.36")
            .post(formBody)
            .build()
        val body = executeHttpTextCancellable(req)?.trim() ?: return null
        return runCatching {
            val root = JSONArray(body)
            buildString {
                for (i in 0 until root.length()) {
                    val item = root.opt(i)
                    when (item) {
                        is String -> append(item)
                        is JSONArray -> {
                            val s = item.optString(0)
                            if (!s.isNullOrEmpty()) append(s)
                        }
                    }
                }
            }.trim().takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    private fun translateViaClients5(text: String, sourceLang: String, targetLang: String): String? = runCatching {
        val q = URLEncoder.encode(text, "UTF-8")
        val sl = if (sourceLang.isBlank()) "auto" else sourceLang
        val url = "https://clients5.google.com/translate_a/t?client=dict-chrome-ex&sl=$sl&tl=$targetLang&q=$q"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 Chrome/134.0.0.0 Mobile Safari/537.36")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching null
            val body = resp.body?.string()?.trim() ?: return@runCatching null
            val root = JSONArray(body)
            buildString {
                for (i in 0 until root.length()) {
                    val item = root.opt(i)
                    when (item) {
                        is String -> append(item)
                        is JSONArray -> {
                            val s = item.optString(0)
                            if (!s.isNullOrEmpty()) append(s)
                        }
                    }
                }
            }.trim().takeIf { it.isNotBlank() }
        }
    }.getOrNull()

    private fun translateViaGoogleMobileWeb(text: String, sourceLang: String, targetLang: String): String? = runCatching {
        val q = URLEncoder.encode(text, "UTF-8")
        val sl = if (sourceLang.isBlank()) "auto" else sourceLang
        val tl = normalizeApiTargetLang(targetLang, "gtx")
        val url = "https://translate.google.com/m?sl=$sl&tl=$tl&hl=en&q=$q"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 15; Mobile) AppleWebKit/537.36")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching null
            val html = resp.body?.string() ?: return@runCatching null
            val match = Regex("""class="result-container">(.*?)</div>""", RegexOption.DOT_MATCHES_ALL).find(html)
            match?.groupValues?.getOrNull(1)?.let { decodeHtmlEntities(it).trim() }?.takeIf { it.isNotBlank() }
        }
    }.getOrNull()

    private fun translateViaLingva(text: String, sourceLang: String, targetLang: String): String? {
        if (text.contains('/') || text.length > 480) return null
        val sl = if (sourceLang.isBlank()) "auto" else sourceLang
        val tl = normalizeApiTargetLang(targetLang, "lingva")
        val q = URLEncoder.encode(text, "UTF-8").replace("+", "%20")
        val orderedHosts = lingvaHosts.sortedByDescending { TranslationEndpointTracker.score(it) }
        for (host in orderedHosts) {
            if (TranslationEndpointTracker.isCoolingDown(host)) continue
            val res = runCatching {
                val url = "$host/api/v1/$sl/$tl/$q"
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "Bounze/3.0 (Android)")
                    .get()
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@runCatching null
                    val body = resp.body?.string() ?: return@runCatching null
                    JSONObject(body).optString("translation").trim().takeIf { it.isNotBlank() }
                }
            }.getOrNull()
            if (!res.isNullOrBlank()) {
                TranslationEndpointTracker.recordSuccess(host)
                return res
            } else {
                TranslationEndpointTracker.recordFailure(host)
            }
        }
        return null
    }

    private fun translateViaMyMemory(text: String, sourceLang: String, targetLang: String): String? = runCatching {
        if (text.length > 420 || text.contains('\n')) return@runCatching null
        val q = URLEncoder.encode(text, "UTF-8")
        val pairSrc = if (sourceLang == "auto") "autodetect" else sourceLang
        val tl = normalizeApiTargetLang(targetLang, "mymemory")
        val url = "https://api.mymemory.translated.net/get?q=$q&langpair=${URLEncoder.encode("$pairSrc|$tl", "UTF-8")}"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Bounze/3.0 (Android)")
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

    fun hasNonLatinScript(lrcText: String): Boolean {
        val plain = stripTimestamps(lrcText)
        return plain.any { ch ->
            val c = ch.code
            c in 0xAC00..0xD7AF ||
                c in 0x1100..0x11FF ||
                c in 0x3130..0x318F ||
                c in 0x3040..0x30FF ||
                c in 0x3400..0x4DBF ||
                c in 0x4E00..0x9FFF ||
                c in 0x0400..0x04FF ||
                c in 0x0370..0x03FF ||
                c in 0x1F00..0x1FFF ||
                c in 0x0530..0x058F ||
                c in 0x10A0..0x10FF ||
                c in 0x1C90..0x1CBF ||
                c in 0x2D00..0x2D7F ||
                c in 0x0E00..0x0EFF ||
                c in 0x1780..0x17FF ||
                c in 0x1000..0x109F ||
                c in 0x0600..0x07BF ||
                c in 0xFB50..0xFDFF ||
                c in 0xFE70..0xFEFF ||
                c in 0x0590..0x05FF ||
                c in 0x0900..0x0DFF ||
                c in 0x0F00..0x0FFF ||
                c in 0x1200..0x18AF
        }
    }

    suspend fun romanizeLrc(lrcText: String): String = withContext(Dispatchers.IO) {
        if (lrcText.isBlank()) return@withContext ""
        val cacheKey = "${lrcText.hashCode()}|${lrcText.length}"
        romanizationCache[cacheKey]?.let { return@withContext it }

        val parsed = LrcParser.parse(lrcText)
        if (parsed.lines.isEmpty()) return@withContext ""

        val texts = parsed.lines.map { cleanInputText(it.text) }
        val uniqueLines = texts.filter { it.isNotBlank() }.distinct()
        val romUnique = romanizeBatchParallel(uniqueLines)
        val romMap = uniqueLines.indices.associate { i -> uniqueLines[i] to romUnique.getOrNull(i).orEmpty().trim() }

        val formatted = buildString {
            parsed.lines.forEach { line ->
                val orig = cleanInputText(line.text)
                val pron = romMap[orig].orEmpty()
                val validPron = if (pron.isNotBlank() && !pron.equals(orig, ignoreCase = true)) pron else ""
                if (parsed.isSynced) {
                    val ms = line.timestampMs.coerceAtLeast(0L)
                    val mins = ms / 60_000L
                    val secs = (ms % 60_000L) / 1000L
                    val cs = (ms % 1000L) / 10L
                    append(String.format(Locale.US, "[%02d:%02d.%02d]", mins, secs, cs))
                    append(validPron)
                    append('\n')
                } else if (validPron.isNotBlank()) {
                    append(validPron)
                    append('\n')
                }
            }
        }.trimEnd()

        if (formatted.isNotBlank()) {
            romanizationCache[cacheKey] = formatted
        }
        formatted
    }

    private suspend fun romanizeBatchParallel(lines: List<String>): List<String> = coroutineScope {
        val chunkSize = 10
        val sem = Semaphore(6)
        val chunks = (0 until lines.size step chunkSize).map { start ->
            start to (start + chunkSize).coerceAtMost(lines.size)
        }
        chunks.map { (start, end) ->
            async(Dispatchers.IO) {
                sem.withPermit {
                    val slice = lines.subList(start, end)
                    val joined = slice.joinToString("\n")
                    val online = romanizeViaGtx(joined)
                    val onlineLines = online?.split('\n')
                    if (onlineLines != null && onlineLines.size == slice.size) {
                        slice.indices.map { i ->
                            val candidate = onlineLines[i].trim()
                            candidate.ifBlank { offlinePhoneticTransliterate(slice[i]) }
                        }
                    } else if (slice.size > 3) {
                        // Retry in halves so one mixed-English line doesn't discard all online romanizations
                        val mid = slice.size / 2
                        val left = slice.subList(0, mid)
                        val right = slice.subList(mid, slice.size)
                        val lLines = romanizeViaGtx(left.joinToString("\n"))?.split('\n')
                        val rLines = romanizeViaGtx(right.joinToString("\n"))?.split('\n')
                        val lRes = if (lLines != null && lLines.size == left.size) {
                            left.indices.map { i -> lLines[i].trim().ifBlank { offlinePhoneticTransliterate(left[i]) } }
                        } else left.map { offlinePhoneticTransliterate(it) }
                        val rRes = if (rLines != null && rLines.size == right.size) {
                            right.indices.map { i -> rLines[i].trim().ifBlank { offlinePhoneticTransliterate(right[i]) } }
                        } else right.map { offlinePhoneticTransliterate(it) }
                        lRes + rRes
                    } else {
                        slice.map { offlinePhoneticTransliterate(it) }
                    }
                }
            }
        }.awaitAll().flatten()
    }

    private fun romanizeViaGtx(text: String): String? = runCatching {
        val req = buildGtxPostRequest(text, "auto", "en", "rm")
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching null
            val body = resp.body?.string() ?: return@runCatching null
            val root = JSONArray(body)
            val sentences = root.optJSONArray(0) ?: return@runCatching null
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

    fun offlinePhoneticTransliterate(line: String): String {
        if (line.isBlank()) return ""
        val hasKanaContext = line.any { it.code in 0x3040..0x30FF }

        val initials = arrayOf("g", "kk", "n", "d", "tt", "r", "m", "b", "pp", "s", "ss", "", "j", "jj", "ch", "k", "t", "p", "h")
        val medials = arrayOf("a", "ae", "ya", "yae", "eo", "e", "yeo", "ye", "o", "wa", "wae", "oe", "yo", "u", "wo", "we", "wi", "yu", "eu", "ui", "i")
        val finals = arrayOf("", "k", "k", "k", "n", "n", "n", "t", "l", "l", "l", "l", "l", "l", "l", "l", "m", "p", "p", "t", "t", "ng", "t", "t", "k", "t", "p", "t")

        val kanaDigraphs = mapOf(
            "きゃ" to "kya", "きゅ" to "kyu", "きょ" to "kyo",
            "しゃ" to "sha", "しゅ" to "shu", "しょ" to "sho",
            "ちゃ" to "cha", "ちゅ" to "chu", "ちょ" to "cho",
            "にゃ" to "nya", "にゅ" to "nyu", "にょ" to "nyo",
            "ひゃ" to "hya", "ひゅ" to "hyu", "ひょ" to "hyo",
            "みゃ" to "mya", "みゅ" to "myu", "みょ" to "myo",
            "りゃ" to "rya", "りゅ" to "ryu", "りょ" to "ryo",
            "ぎゃ" to "gya", "ぎゅ" to "gyu", "ぎょ" to "gyo",
            "じゃ" to "ja", "じゅ" to "ju", "じょ" to "jo",
            "びゃ" to "bya", "びゅ" to "byu", "びょ" to "byo",
            "ぴゃ" to "pya", "ぴゅ" to "pyu", "ぴょ" to "pyo"
        )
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
            'わ' to "wa", 'を' to "wo", 'ん' to "n", 'ー' to "-"
        )
        val greekDigraphs = mapOf(
            "ου" to "ou", "αι" to "e", "ει" to "i", "οι" to "i", "αυ" to "av", "ευ" to "ev", "υι" to "i",
            "μπ" to "b", "ντ" to "d", "γκ" to "g", "γγ" to "ng", "τσ" to "ts", "τζ" to "dz"
        )
        fun stripGreekTonos(c: Char): Char = when (c) {
            'ά' -> 'α'; 'έ' -> 'ε'; 'ή' -> 'η'; 'ί', 'ϊ', 'ΐ' -> 'ι'; 'ό' -> 'ο'; 'ύ', 'ϋ', 'ΰ' -> 'υ'; 'ώ' -> 'ω'
            else -> c
        }
        val cyrillicMap = mapOf(
            'а' to "a", 'ә' to "a", 'б' to "b", 'в' to "v", 'г' to "g", 'ғ' to "gh", 'ґ' to "g",
            'ѓ' to "gj", 'д' to "d", 'ђ' to "dj", 'е' to "e", 'є' to "ye", 'ё' to "yo", 'ж' to "zh",
            'з' to "z", 'ѕ' to "dz", 'и' to "i", 'і' to "i", 'ї' to "yi", 'й' to "y", 'ј' to "j",
            'к' to "k", 'қ' to "q", 'ќ' to "kj", 'л' to "l", 'љ' to "lj", 'м' to "m", 'н' to "n",
            'ң' to "ng", 'њ' to "nj", 'о' to "o", 'ө' to "o", 'п' to "p", 'р' to "r", 'с' to "s",
            'т' to "t", 'ћ' to "c", 'у' to "u", 'ў' to "w", 'ұ' to "u", 'ү' to "u", 'ф' to "f",
            'х' to "kh", 'һ' to "h", 'ц' to "ts", 'ч' to "ch", 'џ' to "dzh", 'ш' to "sh",
            'щ' to "shch", 'ъ' to "", 'ы' to "y", 'ь' to "", 'э' to "e", 'ю' to "yu", 'я' to "ya",
            'ӏ' to "'"
        )
        val greekMap = mapOf(
            'α' to "a", 'ά' to "a", 'β' to "v", 'γ' to "g", 'δ' to "d", 'ε' to "e", 'έ' to "e",
            'ζ' to "z", 'η' to "i", 'ή' to "i", 'θ' to "th", 'ι' to "i", 'ί' to "i", 'ϊ' to "i",
            'κ' to "k", 'λ' to "l", 'μ' to "m", 'ν' to "n", 'ξ' to "x", 'ο' to "o", 'ό' to "o",
            'π' to "p", 'ρ' to "r", 'σ' to "s", 'ς' to "s", 'τ' to "t", 'υ' to "y", 'ύ' to "y",
            'ϋ' to "y", 'φ' to "f", 'χ' to "ch", 'ψ' to "ps", 'ω' to "o", 'ώ' to "o"
        )
        val armenianMap = mapOf(
            'ա' to "a", 'բ' to "b", 'գ' to "g", 'դ' to "d", 'ե' to "e", 'զ' to "z", 'է' to "e",
            'ը' to "y", 'թ' to "t", 'ժ' to "zh", 'ի' to "i", 'լ' to "l", 'խ' to "kh", 'ծ' to "ts",
            'կ' to "k", 'հ' to "h", 'ձ' to "dz", 'ղ' to "gh", 'ճ' to "ch", 'մ' to "m", 'յ' to "y",
            'ն' to "n", 'շ' to "sh", 'ո' to "o", 'չ' to "ch", 'պ' to "p", 'ջ' to "j", 'ռ' to "r",
            'ս' to "s", 'վ' to "v", 'տ' to "t", 'ր' to "r", 'ց' to "ts", 'ւ' to "v", 'փ' to "p",
            'ք' to "k", 'և' to "yev", 'օ' to "o", 'ֆ' to "f"
        )
        val georgianMap = mapOf(
            'ა' to "a", 'ბ' to "b", 'გ' to "g", 'დ' to "d", 'ე' to "e", 'ვ' to "v", 'ზ' to "z",
            'თ' to "t", 'ი' to "i", 'კ' to "k", 'ლ' to "l", 'მ' to "m", 'ნ' to "n", 'ო' to "o",
            'პ' to "p", 'ჟ' to "zh", 'რ' to "r", 'ს' to "s", 'ტ' to "t", 'უ' to "u", 'ფ' to "p",
            'ქ' to "k", 'ღ' to "gh", 'ყ' to "q", 'შ' to "sh", 'ჩ' to "ch", 'ც' to "ts", 'ძ' to "dz",
            'წ' to "ts", 'ჭ' to "ch", 'ხ' to "kh", 'ჯ' to "j", 'ჰ' to "h"
        )
        val arabicMap = mapOf(
            'ا' to "a", 'أ' to "a", 'إ' to "i", 'آ' to "aa", 'ب' to "b", 'پ' to "p", 'ت' to "t",
            'ث' to "th", 'ج' to "j", 'چ' to "ch", 'ح' to "h", 'خ' to "kh", 'د' to "d", 'ذ' to "dh",
            'ر' to "r", 'ز' to "z", 'ژ' to "zh", 'س' to "s", 'ش' to "sh", 'ص' to "s", 'ض' to "d",
            'ط' to "t", 'ظ' to "z", 'ع' to "a", 'غ' to "gh", 'ف' to "f", 'ق' to "q", 'ك' to "k",
            'ک' to "k", 'گ' to "g", 'ل' to "l", 'م' to "m", 'ن' to "n", 'ه' to "h", 'ة' to "a",
            'و' to "w", 'ي' to "y", 'ی' to "y", 'ى' to "a", 'ے' to "e"
        )
        val hebrewMap = mapOf(
            'א' to "a", 'ב' to "b", 'ג' to "g", 'ד' to "d", 'ה' to "h", 'ו' to "o", 'ז' to "z",
            'ח' to "ch", 'ט' to "t", 'י' to "i", 'כ' to "k", 'ך' to "kh", 'ל' to "l", 'מ' to "m",
            'ם' to "m", 'נ' to "n", 'ן' to "n", 'ס' to "s", 'ע' to "a", 'פ' to "p", 'ף' to "f",
            'צ' to "ts", 'ץ' to "ts", 'ק' to "k", 'ר' to "r", 'ש' to "sh", 'ת' to "t",
            'װ' to "v", 'ױ' to "oy", 'ײ' to "ey",
            '\u05B0' to "e", '\u05B1' to "e", '\u05B2' to "a", '\u05B3' to "o", '\u05B4' to "i",
            '\u05B5' to "e", '\u05B6' to "e", '\u05B7' to "a", '\u05B8' to "a", '\u05B9' to "o",
            '\u05BA' to "o", '\u05BB' to "u", '\u05BC' to "", '\u05C1' to "", '\u05C2' to ""
        )
        val syriacMap = mapOf(
            'ܐ' to "a", 'ܒ' to "b", 'ܓ' to "g", 'ܕ' to "d", 'ܗ' to "h", 'ܘ' to "w", 'ܙ' to "z",
            'ܚ' to "kh", 'ܛ' to "t", 'ܝ' to "y", 'ܟ' to "k", 'ܠ' to "l", 'ܡ' to "m", 'ܢ' to "n",
            'ܣ' to "s", 'ܥ' to "a", 'ܦ' to "p", 'ܨ' to "ts", 'ܩ' to "q", 'ܪ' to "r", 'ܫ' to "sh", 'ܬ' to "t"
        )
        val devanagariMap = mapOf(
            'अ' to "a", 'आ' to "aa", 'इ' to "i", 'ई' to "ee", 'उ' to "u", 'ऊ' to "oo",
            'ए' to "e", 'ऐ' to "ai", 'ओ' to "o", 'औ' to "au", 'क' to "ka", 'ख' to "kha",
            'ग' to "ga", 'घ' to "gha", 'च' to "cha", 'छ' to "chha", 'ज' to "ja", 'झ' to "jha",
            'ट' to "ta", 'ठ' to "tha", 'ड' to "da", 'ढ' to "dha", 'त' to "ta", 'थ' to "tha",
            'द' to "da", 'ध' to "dha", 'न' to "na", 'प' to "pa", 'फ' to "pha", 'ब' to "ba",
            'भ' to "bha", 'म' to "ma", 'य' to "ya", 'र' to "ra", 'ल' to "la", 'व' to "va",
            'श' to "sha", 'ष' to "sha", 'स' to "sa", 'ह' to "ha", 'ा' to "a", 'ि' to "i",
            'ी' to "ee", 'ु' to "u", 'ू' to "oo", 'े' to "e", 'ै' to "ai", 'ो' to "o", 'ौ' to "au",
            'ं' to "n", '्' to ""
        )
        val thaiMap = mapOf(
            'ก' to "k", 'ข' to "kh", 'ฃ' to "kh", 'ค' to "kh", 'ฅ' to "kh", 'ฆ' to "kh",
            'ง' to "ng", 'จ' to "ch", 'ฉ' to "ch", 'ช' to "ch", 'ซ' to "s", 'ฌ' to "ch",
            'ญ' to "y", 'ฎ' to "d", 'ฏ' to "t", 'ฐ' to "th", 'ฑ' to "th", 'ฒ' to "th",
            'ณ' to "n", 'ด' to "d", 'ต' to "t", 'ถ' to "th", 'ท' to "th", 'ธ' to "th",
            'น' to "n", 'บ' to "b", 'ป' to "p", 'ผ' to "ph", 'ฝ' to "f", 'พ' to "ph",
            'ฟ' to "f", 'ภ' to "ph", 'ม' to "m", 'ย' to "y", 'ร' to "r", 'ล' to "l",
            'ว' to "w", 'ศ' to "s", 'ษ' to "s", 'ส' to "s", 'ห' to "h", 'ฬ' to "l",
            'อ' to "o", 'ฮ' to "h",
            'ะ' to "a", 'ั' to "a", 'า' to "aa", 'ำ' to "am", 'ิ' to "i", 'ี' to "ee",
            'ึ' to "ue", 'ื' to "ue", 'ุ' to "u", 'ู' to "oo", '็' to "", '่' to "",
            '้' to "", '๊' to "", '๋' to "", '์' to "",
            'เ' to "e", 'แ' to "ae", 'โ' to "o", 'ไ' to "ai", 'ใ' to "ai"
        )
        val khmerMap = mapOf(
            'ក' to "k", 'ខ' to "kh", 'គ' to "k", 'ឃ' to "kh", 'ង' to "ng", 'ច' to "ch", 'ឆ' to "chh",
            'ជ' to "ch", 'ឈ' to "chh", 'ញ' to "nh", 'ដ' to "d", 'ឋ' to "th", 'ឌ' to "d", 'ឍ' to "th",
            'ណ' to "n", 'ត' to "t", 'ថ' to "th", 'ទ' to "t", 'ធ' to "th", 'ន' to "n", 'ប' to "b",
            'ផ' to "ph", 'ព' to "p", 'ភ' to "ph", 'ម' to "m", 'យ' to "y", 'រ' to "r", 'ល' to "l",
            'វ' to "v", 'ស' to "s", 'ហ' to "h", 'ឡ' to "l", 'អ' to "a",
            'ា' to "a", 'ិ' to "i", 'ី' to "ei", 'ឹ' to "oe", 'ឺ' to "eu", 'ុ' to "o", 'ូ' to "ou",
            'ួ' to "uo", 'ើ' to "aeu", 'ឿ' to "oea", 'ៀ' to "ie", 'េ' to "e", 'ែ' to "ae", 'ៃ' to "ai",
            'ោ' to "ao", 'ៅ' to "au", 'ំ' to "am", 'ះ' to "ah"
        )
        val laoMap = mapOf(
            'ກ' to "k", 'ຂ' to "kh", 'ຄ' to "kh", 'ງ' to "ng", 'ຈ' to "ch", 'ສ' to "s", 'ຊ' to "s",
            'ຍ' to "ny", 'ດ' to "d", 'ຕ' to "t", 'ຖ' to "th", 'ທ' to "th", 'ນ' to "n", 'ບ' to "b",
            'ປ' to "p", 'ຜ' to "ph", 'ຝ' to "f", 'ພ' to "ph", 'ຟ' to "f", 'ມ' to "m", 'ຢ' to "y",
            'ຣ' to "r", 'ລ' to "l", 'ວ' to "w", 'ຫ' to "h", 'ອ' to "o", 'ຮ' to "h",
            'ະ' to "a", 'າ' to "aa", 'ິ' to "i", 'ີ' to "ee", 'ຶ' to "ue", 'ື' to "ue", 'ຸ' to "u",
            'ູ' to "oo", 'ເ' to "e", 'ແ' to "ae", 'ໂ' to "o", 'ໄ' to "ai", 'ໃ' to "ai"
        )
        val burmeseMap = mapOf(
            'က' to "k", 'ခ' to "kh", 'ဂ' to "g", 'ဃ' to "gh", 'င' to "ng", 'စ' to "s", 'ဆ' to "hs",
            'ဇ' to "z", 'ည' to "ny", 'တ' to "t", 'ထ' to "ht", 'ဒ' to "d", 'ဓ' to "dh", 'န' to "n",
            'ပ' to "p", 'ဖ' to "hp", 'ဗ' to "b", 'ဘ' to "bh", 'မ' to "m", 'ယ' to "y", 'ရ' to "r",
            'လ' to "l", 'ဝ' to "w", 'သ' to "th", 'ဟ' to "h", 'အ' to "a",
            'ာ' to "a", 'ါ' to "a", 'ိ' to "i", 'ီ' to "ee", 'ု' to "u", 'ူ' to "oo", 'ေ' to "e", 'ဲ' to "ae"
        )
        val bengaliMap = mapOf(
            'অ' to "o", 'আ' to "a", 'ই' to "i", 'ঈ' to "ee", 'উ' to "u", 'ঊ' to "oo", 'এ' to "e", 'ও' to "o",
            'ক' to "k", 'খ' to "kh", 'গ' to "g", 'ঘ' to "gh", 'চ' to "ch", 'ছ' to "chh", 'জ' to "j",
            'ত' to "t", 'থ' to "th", 'দ' to "d", 'ধ' to "dh", 'ন' to "n", 'প' to "p", 'ফ' to "ph",
            'ব' to "b", 'ভ' to "bh", 'ম' to "m", 'য' to "j", 'র' to "r", 'ল' to "l", 'শ' to "sh",
            'স' to "s", 'হ' to "h", 'া' to "a", 'ি' to "i", 'ী' to "ee", 'ু' to "u", 'ূ' to "oo", 'ে' to "e", 'ো' to "o"
        )
        val tamilMap = mapOf(
            'அ' to "a", 'ஆ' to "aa", 'இ' to "i", 'ஈ' to "ee", 'உ' to "u", 'ஊ' to "oo", 'எ' to "e", 'ஏ' to "ae", 'ஒ' to "o", 'ஓ' to "oo",
            'க' to "ka", 'ங' to "nga", 'ச' to "sa", 'ஞ' to "nya", 'ட' to "ta", 'ண' to "na", 'த' to "tha",
            'ந' to "na", 'ப' to "pa", 'ம' to "ma", 'ய' to "ya", 'ர' to "ra", 'ல' to "la", 'வ' to "va",
            'ழ' to "zha", 'ள' to "la", 'ற' to "ra", 'ன' to "na", 'ா' to "aa", 'ி' to "i", 'ீ' to "ee", 'ு' to "u", 'ூ' to "oo", 'ெ' to "e", 'ே' to "ae"
        )
        val teluguMap = mapOf(
            'అ' to "a", 'ఆ' to "aa", 'ఇ' to "i", 'ఈ' to "ee", 'ఉ' to "u", 'ఊ' to "oo", 'ఎ' to "e", 'ఏ' to "ae", 'ఒ' to "o", 'ఓ' to "oo",
            'క' to "ka", 'ఖ' to "kha", 'గ' to "ga", 'చ' to "cha", 'జ' to "ja", 'ట' to "ta", 'డ' to "da",
            'త' to "tha", 'ద' to "da", 'న' to "na", 'ప' to "pa", 'బ' to "ba", 'మ' to "ma", 'య' to "ya",
            'ర' to "ra", 'ల' to "la", 'వ' to "va", 'శ' to "sha", 'స' to "sa", 'హ' to "ha",
            'ా' to "aa", 'ి' to "i", 'ీ' to "ee", 'ు' to "u", 'ూ' to "oo", 'ె' to "e", 'ే' to "ae", 'ొ' to "o", 'ో' to "oo"
        )
        val kannadaMap = mapOf(
            'ಅ' to "a", 'ಆ' to "aa", 'ಇ' to "i", 'ಈ' to "ee", 'ಉ' to "u", 'ಊ' to "oo", 'ಎ' to "e", 'ಏ' to "ae", 'ಒ' to "o", 'ಓ' to "oo",
            'ಕ' to "ka", 'ಖ' to "kha", 'ಗ' to "ga", 'ಚ' to "cha", 'ಜ' to "ja", 'ಟ' to "ta", 'ಡ' to "da",
            'ತ' to "tha", 'ದ' to "da", 'ನ' to "na", 'ಪ' to "pa", 'ಬ' to "ba", 'ಮ' to "ma", 'ಯ' to "ya",
            'ರ' to "ra", 'ಲ' to "la", 'ವ' to "va", 'ಶ' to "sha", 'ಸ' to "sa", 'ಹ' to "ha",
            'ಾ' to "aa", 'ಿ' to "i", 'ೀ' to "ee", 'ು' to "u", 'ೂ' to "oo", 'ೆ' to "e", 'ೇ' to "ae", 'ೊ' to "o", 'ೋ' to "oo"
        )
        val malayalamMap = mapOf(
            'അ' to "a", 'ആ' to "aa", 'ഇ' to "i", 'ഈ' to "ee", 'ഉ' to "u", 'ഊ' to "oo", 'എ' to "e", 'ഏ' to "ae", 'ഒ' to "o", 'ഓ' to "oo",
            'ക' to "ka", 'ഖ' to "kha", 'ഗ' to "ga", 'ച' to "cha", 'ജ' to "ja", 'ട' to "ta", 'ഡ' to "da",
            'ത' to "tha", 'ദ' to "da", 'ന' to "na", 'പ' to "pa", 'ബ' to "ba", 'മ' to "ma", 'യ' to "ya",
            'ര' to "ra", 'ല' to "la", 'വ' to "va", 'ശ' to "sha", 'സ' to "sa", 'ഹ' to "ha",
            'ാ' to "aa", 'ി' to "i", 'ീ' to "ee", 'ു' to "u", 'ൂ' to "oo", 'െ' to "e", 'േ' to "ae", 'ൊ' to "o", 'ോ' to "oo"
        )
        val gurmukhiMap = mapOf(
            'ਅ' to "a", 'ਆ' to "aa", 'ਇ' to "i", 'ਈ' to "ee", 'ਉ' to "u", 'ਊ' to "oo", 'ਏ' to "e", 'ਓ' to "o",
            'ਕ' to "ka", 'ਖ' to "kha", 'ਗ' to "ga", 'ਚ' to "cha", 'ਜ' to "ja", 'ਟ' to "ta", 'ਡ' to "da",
            'ਤ' to "ta", 'ਦ' to "da", 'ਨ' to "na", 'ਪ' to "pa", 'ਬ' to "ba", 'ਮ' to "ma", 'ਯ' to "ya",
            'ਰ' to "ra", 'ਲ' to "la", 'ਵ' to "va", 'ਸ' to "sa", 'ਹ' to "ha",
            'ਾ' to "aa", 'ਿ' to "i", 'ੀ' to "ee", 'ੁ' to "u", 'ੂ' to "oo", 'ੇ' to "e", 'ੋ' to "o"
        )
        val gujaratiMap = mapOf(
            'અ' to "a", 'આ' to "aa", 'ઇ' to "i", 'ઈ' to "ee", 'ઉ' to "u", 'ઊ' to "oo", 'એ' to "e", 'ઓ' to "o",
            'ક' to "ka", 'ખ' to "kha", 'ગ' to "ga", 'ચ' to "cha", 'જ' to "ja", 'ટ' to "ta", 'ડ' to "da",
            'ત' to "ta", 'દ' to "da", 'ન' to "na", 'પ' to "pa", 'બ' to "ba", 'મ' to "ma", 'ય' to "ya",
            'ર' to "ra", 'લ' to "la", 'વ' to "va", 'શ' to "sha", 'સ' to "sa", 'હ' to "ha",
            'ા' to "aa", 'ਿ' to "i", 'ી' to "ee", 'ુ' to "u", 'ૂ' to "oo", 'ે' to "e", 'ો' to "o"
        )
        val oriyaMap = mapOf(
            'ଅ' to "a", 'ଆ' to "aa", 'ଇ' to "i", 'ଈ' to "ee", 'ଉ' to "u", 'ଊ' to "oo", 'ଏ' to "e", 'ଓ' to "o",
            'କ' to "ka", 'ଖ' to "kha", 'ଗ' to "ga", 'ଚ' to "cha", 'ଜ' to "ja", 'ଟ' to "ta", 'ଡ' to "da",
            'ତ' to "ta", 'ଦ' to "da", 'ନ' to "na", 'ପ' to "pa", 'ବ' to "ba", 'ମ' to "ma", 'ଯ' to "ya",
            'ର' to "ra", 'ଲ' to "la", 'ଶ' to "sha", 'ସ' to "sa", 'ହ' to "ha",
            'ା' to "aa", 'ି' to "i", 'ୀ' to "ee", 'ୁ' to "u", 'ୂ' to "oo", 'େ' to "e", 'ୋ' to "o"
        )
        val sinhalaMap = mapOf(
            'අ' to "a", 'ආ' to "aa", 'ඉ' to "i", 'ඊ' to "ee", 'උ' to "u", 'ඌ' to "oo", 'එ' to "e", 'ඔ' to "o",
            'ක' to "ka", 'ග' to "ga", 'ච' to "cha", 'ජ' to "ja", 'ට' to "ta", 'ඩ' to "da",
            'ත' to "tha", 'ද' to "da", 'න' to "na", 'ප' to "pa", 'බ' to "ba", 'ම' to "ma", 'ය' to "ya",
            'ර' to "ra", 'ල' to "la", 'ව' to "va", 'ස' to "sa", 'හ' to "ha",
            'ා' to "aa", 'ි' to "i", 'ී' to "ee", 'ු' to "u", 'ූ' to "oo", 'ෙ' to "e", 'ො' to "o"
        )
        val tibetanMap = mapOf(
            'ཀ' to "ka", 'ཁ' to "kha", 'ག' to "ga", 'ང' to "nga", 'ཅ' to "cha", 'ཆ' to "chha", 'ཇ' to "ja", 'ཉ' to "nya",
            'ཏ' to "ta", 'ཐ' to "tha", 'ད' to "da", 'ན' to "na", 'པ' to "pa", 'ཕ' to "pha", 'བ' to "ba", 'མ' to "ma",
            'ཙ' to "tsa", 'ཚ' to "tsha", 'ཛ' to "dza", 'ཝ' to "wa", 'ཞ' to "zha", 'ཟ' to "za", 'འ' to "a", 'ཡ' to "ya",
            'ར' to "ra", 'ལ' to "la", 'ཤ' to "sha", 'ས' to "sa", 'ཧ' to "ha", 'ཨ' to "a",
            'ི' to "i", 'ུ' to "u", 'ེ' to "e", 'ོ' to "o"
        )
        val thaanaMap = mapOf(
            'ހ' to "h", 'ށ' to "sh", 'ނ' to "n", 'ރ' to "r", 'ބ' to "b", 'ޅ' to "lh", 'ކ' to "k", 'އ' to "a",
            'ވ' to "v", 'މ' to "m", 'ފ' to "f", 'ދ' to "dh", 'ތ' to "th", 'ލ' to "l", 'ގ' to "g", 'ސ' to "s",
            'ޑ' to "d", 'ޒ' to "z", 'ޓ' to "t", 'ޔ' to "y", 'ޕ' to "p", 'ޖ' to "j", 'ޗ' to "ch",
            'ަ' to "a", 'ާ' to "aa", 'ި' to "i", 'ީ' to "ee", 'ު' to "u", 'ޫ' to "oo", 'ެ' to "e", 'ޭ' to "ey", 'ޮ' to "o"
        )
        val tifinaghMap = mapOf(
            'ⴰ' to "a", 'ⴱ' to "b", 'ⴳ' to "g", 'ⴷ' to "d", 'ⴻ' to "e", 'ⴼ' to "f", 'ⴽ' to "k", 'ⵀ' to "h",
            'ⵉ' to "i", 'ⵊ' to "j", 'ⵍ' to "l", 'ⵎ' to "m", 'ⵏ' to "n", 'ⵓ' to "u", 'ⵔ' to "r", 'ⵙ' to "s",
            'ⵜ' to "t", 'ⵡ' to "w", 'ⵢ' to "y", 'ⵣ' to "z", 'ⵛ' to "sh", 'ⵅ' to "kh", 'ⵇ' to "q"
        )
        val cherokeeMap = mapOf(
            'Ꭰ' to "a", 'Ꭱ' to "e", 'Ꭲ' to "i", 'Ꭳ' to "o", 'Ꭴ' to "u", 'Ꭵ' to "v",
            'Ꭶ' to "ga", 'Ꭷ' to "ka", 'Ꭸ' to "ge", 'Ꭹ' to "gi", 'Ꭺ' to "go", 'Ꭻ' to "gu", 'Ꭼ' to "gv",
            'Ꭽ' to "ha", 'Ꭾ' to "he", 'Ꭿ' to "hi", 'Ꮀ' to "ho", 'Ꮁ' to "hu", 'Ꮂ' to "hv",
            'Ꮃ' to "la", 'Ꮄ' to "le", 'Ꮅ' to "li", 'Ꮆ' to "lo", 'Ꮇ' to "lu", 'Ꮈ' to "lv",
            'Ꮉ' to "ma", 'Ꮊ' to "me", 'Ꮋ' to "mi", 'Ꮌ' to "mo", 'Ꮍ' to "mu",
            'Ꮎ' to "na", 'Ꮑ' to "ne", 'Ꮒ' to "ni", 'Ꮓ' to "no", 'Ꮔ' to "nu", 'Ꮕ' to "nv",
            'Ꮜ' to "sa", 'Ꮝ' to "s", 'Ꮞ' to "se", 'Ꮟ' to "si", 'Ꮠ' to "so", 'Ꮡ' to "su", 'Ꮢ' to "sv",
            'Ꮣ' to "da", 'Ꮤ' to "ta", 'Ꮥ' to "de", 'Ꮦ' to "te", 'Ꮧ' to "di", 'Ꮨ' to "ti", 'Ꮩ' to "do", 'Ꮪ' to "du", 'Ꮫ' to "dv",
            'Ꮳ' to "tsa", 'Ꮴ' to "tse", 'Ꮵ' to "tsi", 'Ꮶ' to "tso", 'Ꮷ' to "tsu", 'Ꮸ' to "tsv",
            'Ꮹ' to "wa", 'Ꮺ' to "we", 'Ꮻ' to "wi", 'Ꮼ' to "wo", 'Ꮽ' to "wu", 'Ꮾ' to "wv",
            'Ꮿ' to "ya", 'Ᏸ' to "ye", 'Ᏹ' to "yi", 'Ᏺ' to "yo", 'Ᏻ' to "yu", 'Ᏼ' to "yv"
        )
        val canadianSyllabicsMap = mapOf(
            'ᐃ' to "i", 'ᐅ' to "u", 'ᐊ' to "a", 'ᐁ' to "ai",
            'ᐱ' to "pi", 'ᐳ' to "pu", 'ᐸ' to "pa", 'ᑉ' to "p",
            'ᑎ' to "ti", 'ᑐ' to "tu", 'ᑕ' to "ta", 'ᑦ' to "t",
            'ᑭ' to "ki", 'ᑯ' to "ku", 'ᑲ' to "ka", 'ᒃ' to "k",
            'ᒋ' to "gi", 'ᒍ' to "gu", 'ᒐ' to "ga", 'ᒡ' to "g",
            'ᒥ' to "mi", 'ᒧ' to "mu", 'ᒪ' to "ma", 'ᒻ' to "m",
            'ᓂ' to "ni", 'ᓄ' to "nu", 'ᓇ' to "na", 'ᓐ' to "n",
            'ᓯ' to "si", 'ᓱ' to "su", 'ᓴ' to "sa", 'ᔅ' to "s",
            'ᓕ' to "li", 'ᓗ' to "lu", 'ᓚ' to "la", 'ᓪ' to "l",
            'ᔨ' to "ji", 'ᔪ' to "ju", 'ᔭ' to "ja", 'ᔾ' to "j",
            'ᕕ' to "vi", 'ᕗ' to "vu", 'ᕙ' to "va", 'ᕝ' to "v",
            'ᕆ' to "ri", 'ᕈ' to "ru", 'ᕋ' to "ra", 'ᕐ' to "r",
            'ᕿ' to "qi", 'ᖁ' to "qu", 'ᖃ' to "qa", 'ᖅ' to "q",
            'ᖏ' to "ngi", 'ᖑ' to "ngu", 'ᖓ' to "nga", 'ᖕ' to "ng"
        )
        val traditionalMongolianMap = mapOf(
            'ᠠ' to "a", 'ᠡ' to "e", 'ᠢ' to "i", 'ᠣ' to "o", 'ᠤ' to "u", 'ᠥ' to "o", 'ᠦ' to "u",
            'ᠨ' to "n", 'ᠩ' to "ng", 'ᠪ' to "b", 'ᠫ' to "p", 'ᠬ' to "kh", 'ᠭ' to "g", 'ᠮ' to "m",
            'ᠯ' to "l", 'ᠰ' to "s", 'ᠱ' to "sh", 'ᠲ' to "t", 'ᠳ' to "d", 'ᠴ' to "ch", 'ᠵ' to "j",
            'ᠶ' to "y", 'ᠷ' to "r", 'ᠸ' to "w"
        )
        val ethiopicBases = mapOf(
            0x1200 to "h", 0x1208 to "l", 0x1210 to "h", 0x1218 to "m", 0x1220 to "s", 0x1228 to "r",
            0x1230 to "s", 0x1238 to "sh", 0x1240 to "q", 0x1260 to "b", 0x1270 to "t", 0x1278 to "ch",
            0x1290 to "n", 0x1298 to "ny", 0x12A0 to "", 0x12A8 to "k", 0x12C8 to "w", 0x12D0 to "",
            0x12D8 to "z", 0x12E8 to "y", 0x12F0 to "d", 0x1300 to "j", 0x1308 to "g", 0x1320 to "t",
            0x1338 to "ts", 0x1348 to "f", 0x1350 to "p"
        )
        val ethiopicVowels = arrayOf("e", "u", "i", "a", "ie", "", "o")

        fun toHira(ch: Char): Char = if (ch.code in 0x30A1..0x30F6) (ch.code - 0x60).toChar() else ch
        fun normalizeGeorgian(ch: Char): Char = if (ch.code in 0x1C90..0x1CBA) (ch.code - 0x0BC0).toChar() else ch

        val extendedKatakana = mapOf(
            "ヴァ" to "va", "ヴィ" to "vi", "ヴ" to "vu", "ヴェ" to "ve", "ヴォ" to "vo",
            "ファ" to "fa", "フィ" to "fi", "フェ" to "fe", "フォ" to "fo",
            "ティ" to "ti", "ディ" to "di", "トゥ" to "tu", "ドゥ" to "du",
            "ウィ" to "wi", "ウェ" to "we", "ウォ" to "wo",
            "シェ" to "she", "ジェ" to "je", "チェ" to "che"
        )

        var changed = false
        val out = StringBuilder()
        var i = 0
        while (i < line.length) {
            if (i + 1 < line.length) {
                val rawPair = line.substring(i, i + 2)
                val extKana = extendedKatakana[rawPair]
                if (extKana != null) {
                    changed = true
                    out.append(extKana)
                    i += 2
                    continue
                }
            }

            if (line[i].code in 0xAC00..0xD7AF) {
                val start = i
                while (i < line.length && line[i].code in 0xAC00..0xD7AF) {
                    i++
                }
                val hangulRun = line.substring(start, i)
                changed = true
                if (out.isNotEmpty() && out.last().isLetter()) out.append(' ')
                out.append(KoreanPhonologicalEngine.romanizeHangulWord(hangulRun))
                continue
            }

            if (line[i].code in 0x0900..0x0DFF) {
                val start = i
                while (i < line.length && line[i].code in 0x0900..0x0DFF) {
                    i++
                }
                val indicRun = line.substring(start, i)
                changed = true
                out.append(SouthAsianAbugidaEngine.transliterate(indicRun))
                continue
            }
            val ch = line[i]
            val lower = ch.lowercaseChar()
            val code = ch.code
            val normGeo = normalizeGeorgian(ch)

            if (code in 0x4E00..0x9FFF) {
                val compounds = if (hasKanaContext) CjkPhoneticLexicon.japaneseKanjiCompounds else CjkPhoneticLexicon.chineseHanziCompounds
                var matchedCompound = false
                for ((word, reading) in compounds) {
                    if (line.startsWith(word, i)) {
                        changed = true
                        if (out.isNotEmpty() && out.last().isLetter()) out.append(' ')
                        out.append(reading)
                        i += word.length
                        matchedCompound = true
                        break
                    }
                }
                if (matchedCompound) continue
            }

            // Japanese Katakana long vowel 'ー': prolong previous vowel cleanly (ヒーロー -> hiiroo)
            if (ch == 'ー') {
                val prevVowel = out.lastOrNull()?.takeIf { it in "aeiouAEIOU" }
                if (prevVowel != null) {
                    changed = true
                    out.append(prevVowel)
                }
                i++
                continue
            }

            // Armenian digraph 'ու' -> 'u' (սիրում -> sirum, լույս -> luys) + word-initial ե->ye / ո->vo
            if (lower == 'ո' && i + 1 < line.length && line[i + 1].lowercaseChar() == 'ւ') {
                changed = true
                out.append("u")
                i += 2
                continue
            }
            if ((lower == 'ե' || lower == 'ո') && (i == 0 || !line[i - 1].isLetter())) {
                val isOv = lower == 'ո' && i + 1 < line.length && line[i + 1].lowercaseChar() == 'վ'
                if (!isOv) {
                    changed = true
                    out.append(if (lower == 'ե') "ye" else "vo")
                    i++
                    continue
                }
            }

            // Thai preposed vowels (เ แ โ ไ ใ) precede their consonant visually -> reorder phonetically (ไป -> pai, ใจ -> chai)
            if (ch in "เแโไใ" && i + 1 < line.length && line[i + 1].code in 0x0E01..0x0E2E) {
                val cRom = thaiMap[line[i + 1]] ?: ""
                val vRom = thaiMap[ch] ?: ""
                if (cRom.isNotEmpty() && vRom.isNotEmpty()) {
                    changed = true
                    out.append(cRom).append(vRom)
                    i += 2
                    continue
                }
            }

            val h0 = toHira(ch)
            if (h0 == 'っ' && i + 1 < line.length) {
                val nextRom = kanaMap[toHira(line[i + 1])]
                if (!nextRom.isNullOrEmpty() && nextRom[0].isLetter()) {
                    changed = true
                    out.append(if (nextRom.startsWith("ch")) 't' else nextRom[0])
                    i++
                    continue
                }
            }
            if (i + 1 < line.length) {
                val hPair = "$h0${toHira(line[i + 1])}"
                val dg = kanaDigraphs[hPair]
                if (dg != null) {
                    changed = true
                    out.append(dg)
                    i += 2
                    continue
                }
                val gPair = "${stripGreekTonos(lower)}${stripGreekTonos(line[i + 1].lowercaseChar())}"
                val gDg = greekDigraphs[gPair]
                if (gDg != null) {
                    changed = true
                    out.append(gDg)
                    i += 2
                    continue
                }
            }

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
                code in 0x4E00..0x9FFF -> {
                    val reading = if (hasKanaContext) {
                        CjkPhoneticLexicon.japaneseSingleKanjiMap[ch]
                            ?: CjkPhoneticLexicon.chineseHanziPinyinMap[ch]
                            ?: CjkPhoneticLexicon.transliterateHanViaIcu(ch.toString()).takeIf { it.isNotBlank() }
                    } else {
                        CjkPhoneticLexicon.chineseHanziPinyinMap[ch]
                            ?: CjkPhoneticLexicon.transliterateHanViaIcu(ch.toString()).takeIf { it.isNotBlank() }
                            ?: CjkPhoneticLexicon.japaneseSingleKanjiMap[ch]
                    }
                    if (reading != null) {
                        changed = true
                        if (out.isNotEmpty() && out.last().isLetter()) out.append(' ')
                        out.append(reading)
                    } else {
                        out.append(ch)
                    }
                }
                code in 0x1200..0x1357 -> {
                    val baseCode = code and 0xFFF8
                    val vowelIdx = code and 0x0007
                    val cons = ethiopicBases[baseCode]
                    if (cons != null && vowelIdx < ethiopicVowels.size) {
                        changed = true
                        out.append(cons).append(ethiopicVowels[vowelIdx])
                    } else {
                        out.append(ch)
                    }
                }
                kanaMap.containsKey(h0) -> { changed = true; out.append(kanaMap[h0]) }
                cyrillicMap.containsKey(lower) -> { changed = true; out.append(cyrillicMap[lower]) }
                greekMap.containsKey(lower) -> { changed = true; out.append(greekMap[lower]) }
                armenianMap.containsKey(lower) -> { changed = true; out.append(armenianMap[lower]) }
                georgianMap.containsKey(normGeo) -> { changed = true; out.append(georgianMap[normGeo]) }
                arabicMap.containsKey(ch) -> { changed = true; out.append(arabicMap[ch]) }
                hebrewMap.containsKey(ch) -> { changed = true; out.append(hebrewMap[ch]) }
                syriacMap.containsKey(ch) -> { changed = true; out.append(syriacMap[ch]) }
                devanagariMap.containsKey(ch) -> { changed = true; out.append(devanagariMap[ch]) }
                thaiMap.containsKey(ch) -> { changed = true; out.append(thaiMap[ch]) }
                khmerMap.containsKey(ch) -> { changed = true; out.append(khmerMap[ch]) }
                laoMap.containsKey(ch) -> { changed = true; out.append(laoMap[ch]) }
                burmeseMap.containsKey(ch) -> { changed = true; out.append(burmeseMap[ch]) }
                bengaliMap.containsKey(ch) -> { changed = true; out.append(bengaliMap[ch]) }
                tamilMap.containsKey(ch) -> { changed = true; out.append(tamilMap[ch]) }
                teluguMap.containsKey(ch) -> { changed = true; out.append(teluguMap[ch]) }
                kannadaMap.containsKey(ch) -> { changed = true; out.append(kannadaMap[ch]) }
                malayalamMap.containsKey(ch) -> { changed = true; out.append(malayalamMap[ch]) }
                gurmukhiMap.containsKey(ch) -> { changed = true; out.append(gurmukhiMap[ch]) }
                gujaratiMap.containsKey(ch) -> { changed = true; out.append(gujaratiMap[ch]) }
                oriyaMap.containsKey(ch) -> { changed = true; out.append(oriyaMap[ch]) }
                sinhalaMap.containsKey(ch) -> { changed = true; out.append(sinhalaMap[ch]) }
                tibetanMap.containsKey(ch) -> { changed = true; out.append(tibetanMap[ch]) }
                thaanaMap.containsKey(ch) -> { changed = true; out.append(thaanaMap[ch]) }
                tifinaghMap.containsKey(ch) -> { changed = true; out.append(tifinaghMap[ch]) }
                cherokeeMap.containsKey(ch) -> { changed = true; out.append(cherokeeMap[ch]) }
                canadianSyllabicsMap.containsKey(ch) -> { changed = true; out.append(canadianSyllabicsMap[ch]) }
                traditionalMongolianMap.containsKey(ch) -> { changed = true; out.append(traditionalMongolianMap[ch]) }
                else -> out.append(ch)
            }
            i++
        }
        val result = if (changed) out.toString().replace(" -", " ").replace(Regex("\\s+"), " ").trim() else ""
        if (result.isBlank() && hasNonLatinScript(line)) {
            return CjkPhoneticLexicon.transliterateAnyViaIcu(line)
        }
        return result
    }

    fun analyzeSongLanguageProfile(lrcText: String): SongLanguageProfile {
        val parsed = LrcParser.parse(lrcText)
        val lines = parsed.lines.map { cleanInputText(it.text) }.filter { it.isNotBlank() }
        val nonEnglishSample = lines.filterNot { isPureEnglishLine(it) }.joinToString("\n")
        val dominant = if (nonEnglishSample.isNotBlank()) {
            detectSourceLanguageHint(nonEnglishSample)
        } else {
            detectSourceLanguageHint(lrcText)
        }
        val detectedCounts = mutableMapOf<String, Int>()
        var triline = 0
        var bilingual = 0
        var englishOnly = 0
        for (line in lines) {
            val lang = detectSingleLineLanguage(line, dominant)
            if (lang != "auto") {
                detectedCounts[lang] = (detectedCounts[lang] ?: 0) + 1
            }
            when (classifyDisplayRule(line, activeTargetLanguageCode)) {
                LyricDisplayRule.NON_LATIN_TRILINE,
                LyricDisplayRule.ROMANIZED_NON_LATIN_TRILINE,
                LyricDisplayRule.FILIPINO_BAYBAYIN_TRILINE -> triline++
                LyricDisplayRule.LATIN_BILINGUAL -> bilingual++
                LyricDisplayRule.ENGLISH_ONLY -> englishOnly++
            }
        }
        val secondary = detectedCounts.entries
            .filter { it.key != dominant && it.key != "en" }
            .sortedByDescending { it.value }
            .map { it.key }
        return SongLanguageProfile(
            dominantLanguageCode = dominant,
            dominantLanguageLabel = languageLabelForCode(dominant),
            secondaryLanguages = secondary,
            totalLines = lines.size,
            translatedLines = triline + bilingual,
            trilineCount = triline,
            bilingualCount = bilingual,
            englishOnlyCount = englishOnly,
            hasNonLatinScript = hasNonLatinScript(lrcText),
            isRomanizedNonLatin = isRomanizedNonLatinLrc(lrcText),
            isFilipinoBaybayin = isFilipinoLanguage(dominant)
        )
    }

    fun formatForDisplayMode(
        bilingual: BilingualLineResult,
        showPronunciation: Boolean = true,
        showTranslation: Boolean = true
    ): String = buildString {
        append(bilingual.originalLine)
        val secondary = if (hasNonLatinScript(bilingual.originalLine)) {
            bilingual.romanization
        } else {
            bilingual.nativeScript
        }
        if (showPronunciation && secondary.isNotBlank()) {
            append('\n').append(secondary)
        }
        if (showTranslation && bilingual.translation.isNotBlank()) {
            append('\n').append(bilingual.translation)
        }
    }

    fun batchDetectLineLanguages(lines: List<String>): Map<String, String> {
        val nonBlank = lines.map { cleanInputText(it) }.filter { it.isNotBlank() }.distinct()
        if (nonBlank.isEmpty()) return emptyMap()
        val sample = nonBlank.filterNot { isPureEnglishLine(it) }.joinToString("\n")
        val dominant = if (sample.isNotBlank()) detectSourceLanguageHint(sample) else "en"
        return nonBlank.associateWith { detectSingleLineLanguage(it, dominant) }
    }

    suspend fun prefetchSongTranslations(
        lrcText: String,
        targetLangCodes: List<String>
    ) = withContext(Dispatchers.IO) {
        val uniqueTargets = targetLangCodes.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (uniqueTargets.isEmpty() || lrcText.isBlank()) return@withContext
        coroutineScope {
            uniqueTargets.map { code ->
                async(Dispatchers.IO) {
                    runCatching { translateLrc(lrcText, code) }
                }
            }.awaitAll()
        }
    }
}


// Bounze! ultra-precision multilingual, polyglot, false-friend & country engine


/**
 * Zero-False-Positive Polyglot Segment Guard:
 * Prevents single-language songs (Georgian, Armenian, Korean, Japanese, Filipino, Finnish, Slavic,
 * Romance, etc.) from EVER being mistakenly split into mixed scripts on punctuation or false-friend
 * syllables, while preserving genuine multilingual hooks (e.g. K-Pop + English, OPM + Spanish).
 */
private object BounzePolyglotAccuracyGuard {
    private val nonLatinLockedCodes = setOf(
        "ka", "hy", "kk", "uk", "ru", "be", "bg", "sr", "mk", "el",
        "ko", "ja", "zh-CN", "zh-TW", "th", "ar", "fa", "iw", "hi", "ur", "bn", "ta", "te"
    )

    private fun countDistinctNonLatinScripts(text: String): Int {
        var scripts = 0
        var hasHangul = false
        var hasKana = false
        var hasHan = false
        var hasGeorgian = false
        var hasArmenian = false
        var hasCyrillic = false
        var hasGreek = false
        var hasThai = false
        var hasArabic = false
        var hasHebrew = false
        var hasDevanagari = false
        for (ch in text) {
            val c = ch.code
            when {
                c in 0xAC00..0xD7AF -> hasHangul = true
                c in 0x3040..0x30FF -> hasKana = true
                c in 0x4E00..0x9FFF -> hasHan = true
                c in 0x10A0..0x10FF || c in 0x1C90..0x1CBF -> hasGeorgian = true
                c in 0x0530..0x058F -> hasArmenian = true
                c in 0x0400..0x04FF -> hasCyrillic = true
                c in 0x0370..0x03FF -> hasGreek = true
                c in 0x0E00..0x0E7F -> hasThai = true
                c in 0x0600..0x06FF -> hasArabic = true
                c in 0x0590..0x05FF -> hasHebrew = true
                c in 0x0900..0x097F -> hasDevanagari = true
            }
        }
        if (hasHangul) scripts++
        if (hasKana) scripts++
        if (hasHan && !hasKana) scripts++
        if (hasGeorgian) scripts++
        if (hasArmenian) scripts++
        if (hasCyrillic) scripts++
        if (hasGreek) scripts++
        if (hasThai) scripts++
        if (hasArabic) scripts++
        if (hasHebrew) scripts++
        if (hasDevanagari) scripts++
        return scripts
    }

    fun shouldAllowPolyglotSplit(
        line: String,
        segments: List<String>,
        detectedLangs: Set<String>,
        lexiconHits: Int,
        songDefaultLang: String
    ): Boolean {
        if (segments.size < 2) return false
        val nonAuto = detectedLangs.filter { it != "auto" }.toSet()
        if (nonAuto.size < 2) return false

        // Genuine dual-script Unicode lines (e.g. Hangul + Kana, Cyrillic + Georgian) are always truly polyglot
        if (countDistinctNonLatinScripts(line) >= 2) return true

        // If the song is locked to a single non-Latin language (like pure Georgian "ka"),
        // never split on commas unless there are >= 2 explicit multi-language dictionary hits
        // from genuinely distinct non-English languages (or clear English + native split with >= 2 hits)
        if (songDefaultLang in nonLatinLockedCodes) {
            val foreignNonDefault = nonAuto.filter { it != songDefaultLang && it != "en" }
            if (foreignNonDefault.isNotEmpty() && lexiconHits < 2) return false
            if (nonAuto.all { it == songDefaultLang || it == "en" } && lexiconHits < 2) return false
        }
        return lexiconHits >= 1
    }
}


/**
 * Cross-Language False-Friend Shield:
 * Prevents overlapping romanized tokens/syllables between closely confusable language pairs
 * (Georgian/Japanese, Korean/Japanese, Filipino/Indonesian/Malay, Spanish/Portuguese/Italian,
 * Russian/Ukrainian/Serbian/Bulgarian, Finnish/Estonian, German/Dutch, Swedish/Norwegian)
 * from hijacking lines away from the song's verified native language.
 */
private object BounzeFalseFriendShield {
    private val falseFriendMap: Map<Pair<String, String>, Set<String>> by lazy {
        buildMap {
            put("ka" to "ja", setOf(
                "ka", "ki", "ku", "ke", "ko", "sa", "shi", "su", "se", "so",
                "ta", "chi", "tsu", "te", "to", "na", "ni", "nu", "ne", "no",
                "ha", "hi", "he", "ho", "ma", "mi", "mu", "me", "mo", "ya",
                "ra", "ri", "ru", "re", "ro", "wa", "ga", "gi", "gu", "ge", "go",
                "da", "de", "do", "ba", "bi", "bu", "be", "bo", "pa", "pi",
                "kako", "kato", "nato", "dato", "saba", "mari", "nino", "maka", "tako",
                "ara", "ari", "ana", "ani", "ama", "ami", "ata", "ato", "ora", "ori",
                "kari", "kara", "kaki", "kamo", "sami", "tami", "nami", "mami", "rami"
            ))
            put("ka" to "ko", setOf(
                "da", "na", "ga", "ra", "ma", "sa", "ha", "ka", "ba", "pa",
                "me", "ne", "ge", "se", "che", "mo", "no", "go", "so", "ro",
                "mi", "ni", "gi", "si", "ri", "ani", "ara", "uri", "sari", "mari"
            ))
            put("hy" to "ja", setOf(
                "ka", "ki", "ko", "ma", "mi", "mo", "na", "ni", "no", "ra",
                "ri", "ro", "sa", "si", "so", "ta", "to", "ha", "he", "ho",
                "ari", "ani", "ara", "kar", "mar", "nar", "sar", "tar"
            ))
            put("ka" to "hy", setOf("da", "me", "ar", "mi", "es", "is", "ra", "sa", "tu"))
            put("fi" to "et", setOf("ja", "on", "ei", "ma", "sa", "ta", "me", "te", "nad", "kui", "kui", "sinu", "minu"))
            put("fi" to "ja", setOf("ka", "ki", "ku", "ko", "ma", "mi", "mu", "mo", "na", "ni", "no", "sa", "si", "su", "ta", "ti", "tu", "to", "kuka", "talo", "sata", "sana", "kana", "maki", "saki", "koko", "koti", "nimi"))
            put("tl" to "id", setOf("aku", "kamu", "kita", "kami", "ini", "itu", "ada", "apa", "bila", "mata", "hati", "hari", "bulan", "bintang", "langit", "bumi", "angin", "hujan", "jalan", "malam", "pagi", "sore", "cinta", "sayang", "sakit", "mati", "hidup", "anak", "bapa", "ibu", "sama", "lain", "baru", "lama", "tahu", "mau", "bisa", "lagi", "saja", "juga", "kalau", "untuk", "dari", "dalam", "atas", "bawah"))
            put("tl" to "ja", setOf("ka", "ko", "mo", "na", "ni", "no", "sa", "ta", "to", "ba", "ma", "pa", "ra", "wa", "ya", "ako", "ito", "ino", "ano", "sana", "tama", "kama", "nama", "mata", "bata", "kaka", "taka", "saka", "maka", "naka"))
            put("es" to "pt", setOf("amor", "vida", "corazon", "sol", "mar", "luz", "flor", "alma", "dolor", "calor", "color", "favor", "valor", "cielo", "tiempo", "mundo", "noche", "dia", "siempre", "nunca", "todo", "nada", "algo", "como", "cuando", "donde", "para", "pero", "porque", "entre", "sobre", "hasta", "desde"))
            put("es" to "it", setOf("amore", "vita", "sole", "mare", "luce", "fiore", "anima", "dolore", "calore", "colore", "cielo", "tempo", "mondo", "notte", "sempre", "tutto", "come", "quando", "dove", "per", "tra", "fra", "senza", "con", "mio", "tuo", "suo", "noi", "voi", "loro"))
            put("ru" to "uk", setOf("ty", "ya", "my", "vy", "on", "ona", "oni", "da", "net", "ne", "no", "za", "na", "po", "do", "ot", "iz", "kak", "tak", "tam", "tut", "den", "noch", "svet", "mir", "dom", "son", "put", "glas", "dusha", "lyubov"))
            put("sr" to "mk", setOf("da", "ne", "ja", "ti", "mi", "vi", "on", "ona", "oni", "se", "je", "su", "za", "na", "po", "do", "od", "iz", "srce", "dusa", "ljubav", "nebo", "sunce", "more", "dan", "noc", "san", "put", "glas"))
            put("ko" to "ja", setOf("na", "no", "ne", "ni", "nu", "ma", "mi", "mo", "mu", "ka", "ki", "ko", "ku", "sa", "si", "so", "su", "ta", "to", "ha", "hi", "ho", "ya", "yo", "ra", "ri", "ro", "wa", "ga", "go", "da", "do", "ba", "bo"))
            put("de" to "nl", setOf("in", "an", "am", "im", "zu", "so", "da", "wo", "ja", "du", "er", "es", "wir", "ihr", "sie", "der", "die", "das", "den", "dem", "ein", "eine", "und", "oder", "aber", "mit", "von", "auf", "aus", "bei", "nach", "seit", "vor", "weg", "hier", "dort", "gut", "neu", "alt"))
            put("sv" to "no", setOf("du", "vi", "ni", "de", "en", "et", "ett", "den", "det", "som", "och", "og", "men", "med", "for", "fra", "til", "paa", "av", "om", "ut", "inn", "opp", "ned", "her", "der", "hvor", "naar", "hva", "hvem", "alt", "alle", "min", "din", "sin", "var", "kan", "vil", "skal"))
        }
    }

    fun computeFalseFriendPenalty(tokens: List<String>, songLang: String, candidateLang: String): Int {
        val shielded = falseFriendMap[songLang to candidateLang] ?: return 0
        var penalty = 0
        for (t in tokens) {
            if (shielded.contains(t)) penalty += 7
        }
        return penalty.coerceAtMost(35)
    }
}
