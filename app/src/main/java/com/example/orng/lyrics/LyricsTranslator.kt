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
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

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

enum class LyricDisplayRule {
    ENGLISH_ONLY,
    LATIN_BILINGUAL,
    NON_LATIN_TRILINE,
    ROMANIZED_NON_LATIN_TRILINE,
    FILIPINO_BAYBAYIN_TRILINE
}

object LyricsTranslator {

    /**
     * Atomic single-line delimiter separating Line 2 (Pronunciation / Native Script / Baybayin)
     * from Line 3 (English / Target Translation) inside a single `[mm:ss.xx]` LRC line so
     * `LrcParser` NEVER drops Line 3 when splitting synced files by newline.
     */
    const val TRILINE_DELIMITER = " ||| "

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

    /**
     * Complete 156-language directory ordered with ALL 32 Global Major Languages FIRST,
     * followed by cleanly grouped geographic regions.
     */
    val targetLanguages: List<TranslationLanguage> = listOf(
        // TOP 32 GLOBAL MAJOR LANGUAGES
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
        TranslationLanguage("da", "Danish", "Dansk", REGION_EUROPE),
        TranslationLanguage("fi", "Finnish", "Suomi", REGION_EUROPE),
        TranslationLanguage("is", "Icelandic", "Íslenska", REGION_EUROPE),
        TranslationLanguage("fo", "Faroese", "Føroyskt", REGION_EUROPE),
        TranslationLanguage("se", "Northern Sami", "Davvisámegiella", REGION_EUROPE),
        TranslationLanguage("sk", "Slovak", "Slovenčina", REGION_EUROPE),
        TranslationLanguage("bg", "Bulgarian", "Български", REGION_EUROPE),
        TranslationLanguage("sr", "Serbian", "Српски", REGION_EUROPE),
        TranslationLanguage("hr", "Croatian", "Hrvatski", REGION_EUROPE),
        TranslationLanguage("bs", "Bosnian", "Bosanski", REGION_EUROPE),
        TranslationLanguage("sl", "Slovenian", "Slovenščina", REGION_EUROPE),
        TranslationLanguage("mk", "Macedonian", "Македонски", REGION_EUROPE),
        TranslationLanguage("be", "Belarusian", "Беларуская", REGION_EUROPE),
        TranslationLanguage("sq", "Albanian", "Shqip", REGION_EUROPE),
        TranslationLanguage("et", "Estonian", "Eesti", REGION_EUROPE),
        TranslationLanguage("lv", "Latvian", "Latviešu", REGION_EUROPE),
        TranslationLanguage("lt", "Lithuanian", "Lietuvių", REGION_EUROPE),
        TranslationLanguage("fy", "Frisian", "Frysk", REGION_EUROPE),
        TranslationLanguage("lb", "Luxembourgish", "Lëtzebuergesch", REGION_EUROPE),
        TranslationLanguage("ga", "Irish", "Gaeilge", REGION_EUROPE),
        TranslationLanguage("gd", "Scottish Gaelic", "Gàidhlig", REGION_EUROPE),
        TranslationLanguage("cy", "Welsh", "Cymraeg", REGION_EUROPE),
        TranslationLanguage("br", "Breton", "Brezhoneg", REGION_EUROPE),
        TranslationLanguage("gv", "Manx", "Gaelg", REGION_EUROPE),
        TranslationLanguage("kw", "Cornish", "Kernewek", REGION_EUROPE),
        TranslationLanguage("eu", "Basque", "Euskara", REGION_EUROPE),
        TranslationLanguage("ca", "Catalan", "Català", REGION_EUROPE),
        TranslationLanguage("gl", "Galician", "Galego", REGION_EUROPE),
        TranslationLanguage("oc", "Occitan", "Occitan", REGION_EUROPE),
        TranslationLanguage("co", "Corsican", "Corsu", REGION_EUROPE),
        TranslationLanguage("sc", "Sardinian", "Sardu", REGION_EUROPE),
        TranslationLanguage("scn", "Sicilian", "Sicilianu", REGION_EUROPE),
        TranslationLanguage("vec", "Venetian", "Vèneto", REGION_EUROPE),
        TranslationLanguage("mt", "Maltese", "Malti", REGION_EUROPE),
        TranslationLanguage("la", "Latin", "Latina", REGION_EUROPE),
        TranslationLanguage("eo", "Esperanto", "Esperanto", REGION_EUROPE),
        TranslationLanguage("yi", "Yiddish", "ייִדיש", REGION_EUROPE),

        // CAUCASUS, TURKIC & CENTRAL ASIA
        TranslationLanguage("ka", "Georgian", "ქართული", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("hy", "Armenian", "Հայերեն", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("kk", "Kazakh", "Қазақша", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("ce", "Chechen", "Нохчийн", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("az", "Azerbaijani", "Azərbaycanca", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("uz", "Uzbek", "Oʻzbekcha", REGION_CAUCASUS_TURKIC),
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
        TranslationLanguage("av", "Avar", "Авар мацӀ", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("os", "Ossetian", "Ирон", REGION_CAUCASUS_TURKIC),
        TranslationLanguage("ab", "Abkhaz", "Аԥсуа", REGION_CAUCASUS_TURKIC),

        // SOUTHEAST ASIA
        TranslationLanguage("jv", "Javanese", "Basa Jawa", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("su", "Sundanese", "Basa Sunda", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("km", "Khmer", "ខ្មែរ", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("lo", "Lao", "ລາວ", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("my", "Burmese", "မြန်မာ", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("hmn", "Hmong", "Hmoob", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("ban", "Balinese", "Basa Bali", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("ace", "Acehnese", "Acèh", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("min", "Minangkabau", "Baso Minang", REGION_SOUTHEAST_ASIA),
        TranslationLanguage("tet", "Tetum", "Tetun", REGION_SOUTHEAST_ASIA),

        // MIDDLE EAST & SOUTH ASIA
        TranslationLanguage("ku", "Kurdish (Kurmanji)", "Kurdî", REGION_MIDDLE_EAST),
        TranslationLanguage("ckb", "Kurdish (Sorani)", "کوردیی ناوەندی", REGION_MIDDLE_EAST),
        TranslationLanguage("ps", "Pashto", "پښتو", REGION_MIDDLE_EAST),
        TranslationLanguage("sd", "Sindhi", "سنڌي", REGION_SOUTH_ASIA),
        TranslationLanguage("bal", "Balochi", "بلوچی", REGION_SOUTH_ASIA),
        TranslationLanguage("pa", "Punjabi", "ਪੰਜਾਬੀ", REGION_SOUTH_ASIA),
        TranslationLanguage("gu", "Gujarati", "ગુજરાતી", REGION_SOUTH_ASIA),
        TranslationLanguage("mr", "Marathi", "मराठी", REGION_SOUTH_ASIA),
        TranslationLanguage("ta", "Tamil", "தமிழ்", REGION_SOUTH_ASIA),
        TranslationLanguage("te", "Telugu", "తెలుగు", REGION_SOUTH_ASIA),
        TranslationLanguage("kn", "Kannada", "ಕನ್ನಡ", REGION_SOUTH_ASIA),
        TranslationLanguage("ml", "Malayalam", "മലയാളം", REGION_SOUTH_ASIA),
        TranslationLanguage("si", "Sinhala", "සිංහල", REGION_SOUTH_ASIA),
        TranslationLanguage("ne", "Nepali", "नेपाली", REGION_SOUTH_ASIA),
        TranslationLanguage("or", "Odia", "ଓଡ଼ିଆ", REGION_SOUTH_ASIA),
        TranslationLanguage("as", "Assamese", "অসমীয়া", REGION_SOUTH_ASIA),
        TranslationLanguage("dv", "Dhivehi", "ދިވެހި", REGION_SOUTH_ASIA),
        TranslationLanguage("sa", "Sanskrit", "संस्कृतम्", REGION_SOUTH_ASIA),
        TranslationLanguage("bo", "Tibetan", "བོད་སྐད", REGION_EAST_ASIA),
        TranslationLanguage("dz", "Dzongkha", "རྫོང་ཁ", REGION_SOUTH_ASIA),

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

        // AFRICA
        TranslationLanguage("am", "Amharic", "አማርኛ", REGION_AFRICA),
        TranslationLanguage("ti", "Tigrinya", "ትግርኛ", REGION_AFRICA),
        TranslationLanguage("om", "Oromo", "Afaan Oromoo", REGION_AFRICA),
        TranslationLanguage("so", "Somali", "Soomaali", REGION_AFRICA),
        TranslationLanguage("ha", "Hausa", "Hausa", REGION_AFRICA),
        TranslationLanguage("yo", "Yoruba", "Yorùbá", REGION_AFRICA),
        TranslationLanguage("ig", "Igbo", "Asụsụ Igbo", REGION_AFRICA),
        TranslationLanguage("zu", "Zulu", "isiZulu", REGION_AFRICA),
        TranslationLanguage("xh", "Xhosa", "isiXhosa", REGION_AFRICA),
        TranslationLanguage("af", "Afrikaans", "Afrikaans", REGION_AFRICA),
        TranslationLanguage("mg", "Malagasy", "Malagasy", REGION_AFRICA),
        TranslationLanguage("rw", "Kinyarwanda", "Ikinyarwanda", REGION_AFRICA),
        TranslationLanguage("sn", "Shona", "chiShona", REGION_AFRICA),
        TranslationLanguage("st", "Sesotho", "Sesotho", REGION_AFRICA),
        TranslationLanguage("ny", "Chichewa", "Chichewa", REGION_AFRICA),
        TranslationLanguage("lg", "Luganda", "Luganda", REGION_AFRICA),
        TranslationLanguage("ln", "Lingala", "Lingála", REGION_AFRICA),
        TranslationLanguage("tw", "Twi", "Twi", REGION_AFRICA),
        TranslationLanguage("ee", "Ewe", "Eʋegbe", REGION_AFRICA),
        TranslationLanguage("bm", "Bambara", "Bamanankan", REGION_AFRICA),
        TranslationLanguage("wo", "Wolof", "Wolof", REGION_AFRICA),
        TranslationLanguage("ber", "Tamazight / Berber", "ⵜⴰⵎⴰⵣⵉⵖⵜ", REGION_AFRICA),

        // AMERICAS & PACIFIC
        TranslationLanguage("ht", "Haitian Creole", "Kreyòl Ayisyen", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("qu", "Quechua", "Runasimi", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("gn", "Guarani", "Avañe'ẽ", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("ay", "Aymara", "Aymar aru", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("nah", "Nahuatl", "Nāhuatl", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("chr", "Cherokee", "ᏣᎳᎩ", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("nv", "Navajo", "Diné bizaad", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("iu", "Inuktitut", "ᐃᓄᒃᑎᑐᑦ", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("mi", "Maori", "Te Reo Māori", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("sm", "Samoan", "Gagana Sāmoa", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("haw", "Hawaiian", "ʻŌlelo Hawaiʻi", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("fj", "Fijian", "Vosa Vakaviti", REGION_AMERICAS_PACIFIC),
        TranslationLanguage("to", "Tongan", "Lea Faka-Tonga", REGION_AMERICAS_PACIFIC)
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
        "tl", "fil", "ilo", "ceb", "hil", "war", "pam", "bik", "pag", "mrw", "tsg", "cbk"
    )

    private val nonLatinScriptLangCodes = setOf(
        "kk", "ce", "av", "os", "ab", "ba", "cv", "sah", "hy", "ka", "ru", "uk", "be",
        "bg", "sr", "mk", "el", "ko", "ja", "zh-CN", "zh-TW", "zh", "ar", "fa", "hi", "th",
        "iw", "he", "bn", "pa", "gu", "mr", "ta", "te", "kn", "ml", "si", "ne", "am", "ti",
        "ur", "ps", "ky", "tg", "mn", "km", "lo", "my", "dv", "ug", "tt", "yi", "or",
        "as", "bo", "dz", "chr", "iu"
    )

    /**
     * Characters exclusive to Latin-script languages (Irish, Spanish, French, German, Polish,
     * Portuguese, Romanian, Czech, Hungarian, Turkish, Vietnamese, Nordic, etc.).
     * If a Latin-script song uses these diacritics, it MUST NEVER be misclassified as Cyrillic!
     */
    private val latinExclusiveDiacritics = setOf(
        'á', 'é', 'í', 'ó', 'ú', 'à', 'è', 'ì', 'ò', 'ù', 'â', 'ê', 'î', 'ô', 'û',
        'ä', 'ë', 'ï', 'ö', 'ü', 'ã', 'õ', 'ñ', 'ç', 'ß', 'å', 'ø', 'æ', 'ð', 'þ',
        'ł', 'ą', 'ę', 'ś', 'ć', 'ź', 'ż', 'ń', 'č', 'š', 'ž', 'ř', 'ě', 'ů', 'ő', 'ű',
        'ă', 'ș', 'ț', 'ğ', 'ş', 'ı', 'đ', 'ơ', 'ư', 'ệ', 'ộ', 'ả', 'ạ', 'ấ', 'ầ', 'ễ'
    )

    private val inputToolsCodeMap = mapOf(
        "kk" to "kk-t-i0-und",
        "ce" to "ru-t-i0-und",
        "hy" to "hy-t-i0-und",
        "ka" to "ka-t-i0-und",
        "ru" to "ru-t-i0-und",
        "uk" to "uk-t-i0-und",
        "be" to "be-t-i0-und",
        "bg" to "bg-t-i0-und",
        "sr" to "sr-t-i0-und",
        "mk" to "mk-t-i0-und",
        "el" to "el-t-i0-und",
        "ar" to "ar-t-i0-und",
        "fa" to "fa-t-i0-und",
        "hi" to "hi-t-i0-und",
        "iw" to "he-t-i0-und",
        "he" to "he-t-i0-und",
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
        "th" to "th-t-i0-und",
        "ja" to "ja-t-i0-und",
        "ko" to "ko-t-i0-und",
        "zh-CN" to "zh-t-i0-pinyin",
        "zh" to "zh-t-i0-pinyin"
    )

    private val lingvaHosts = listOf(
        "https://lingva.ml",
        "https://lingva.lunar.icu",
        "https://translate.plausibility.cloud"
    )

    private val translationCache = ConcurrentHashMap<String, String>()
    private val lineTranslationCache = ConcurrentHashMap<String, String>()
    private val romanizationCache = ConcurrentHashMap<String, String>()
    private val nativeScriptCache = ConcurrentHashMap<String, String>()
    private val onlineLangDetectCache = ConcurrentHashMap<Int, String>()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(3500, TimeUnit.MILLISECONDS)
            .readTimeout(5000, TimeUnit.MILLISECONDS)
            .callTimeout(7000, TimeUnit.MILLISECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .connectionPool(ConnectionPool(14, 5, TimeUnit.MINUTES))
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
        "baby", "yeah", "just", "here", "where", "why", "because", "through", "before", "after",
        "again", "still", "every", "forever", "tonight", "today", "tomorrow", "dream",
        "dreams", "world", "eyes", "hand", "hands", "mind", "soul", "light", "dark", "fire",
        "rain", "sky", "stars", "away", "back", "over", "under", "around", "inside", "outside",
        "without", "within", "everything", "nothing", "something", "someone", "everyone", "nobody",
        "myself", "yourself", "ourselves", "holding", "falling", "running", "dancing", "singing",
        "waiting", "thinking", "feeling", "looking", "trying", "crying", "breathing", "believing",
        "leave", "stay", "hold", "break", "shine", "fly", "fall", "rise", "burn", "fade", "hide",
        "tell", "told", "hear", "heard", "keep", "kept", "give", "gave", "take", "took",
        "found", "lose", "lost", "wait", "watch", "walk", "talk", "need", "wish", "hope", "miss",
        "only", "even", "much", "very", "really", "maybe", "almost", "already", "together", "alone"
    )

    private val shortEnglishWords = setOf(
        "i", "be", "we", "he", "us", "my", "is", "it", "of", "at", "by", "up", "go", "if", "or", "as"
    )

    // Strictly unambiguous phonetic markers (ZERO generic "ng", "gh", "im", "dy", "sin"!)
    private val armenianEjectiveRegex = Regex("""(?i)\b[a-z]*(?:ch'|ts'|p'|k')[a-z]+\b""")

    /**
     * Native Latin-script languages checked FIRST with strong priority so Irish, Filipino,
     * Spanish, French, Welsh, Catalan, Hungarian, etc. are NEVER hijacked by Cyrillic/Romanized hints.
     */
    private val nativeLatinLangHints: List<Pair<String, Set<String>>> = listOf(
        "ga" to setOf(
            "agus", "tá", "ta", "bhí", "bhi", "agam", "agat", "aige", "aici", "againn", "agaibh",
            "acu", "liom", "leat", "leis", "léi", "linn", "libh", "leo", "dom", "duit", "dó",
            "di", "dúinn", "daoibh", "dóibh", "grá", "gra", "croí", "croi", "oíche", "oiche",
            "lá", "laethanta", "abhaile", "éire", "eire", "éirinn", "eirinn", "amhrán", "amhran",
            "chugham", "chugat", "anois", "ansin", "anseo", "go", "dtí", "dti", "níl", "nil",
            "nach", "mar", "ach", "fhéin", "fhein", "mhaith", "maith", "beidh", "raibh", "bhfuil",
            "cé", "cad", "cá", "cathain", "conas", "tusa", "mise", "sinne", "sibhse", "siadsan",
            "mo", "do", "ár", "bhur", "sí", "sé", "siad", "mé", "tú", "fada", "gealach", "grian",
            "farraige", "spéir", "speir", "réaltaí", "realtai", "súile", "suile", "lámh", "lamh",
            "bóthar", "bothar", "slán", "slan", "cailín", "cailin", "buachaill", "aon", "dhá",
            "trí", "ceithre", "cúig", "sé", "seacht", "ocht", "naoi", "deich", "ceol", "damhsa"
        ),
        "gd" to setOf(
            "agus", "tha", "bha", "agam", "agad", "aige", "aice", "againn", "agaibh", "aca",
            "leam", "leat", "leis", "leatha", "gaol", "cridhe", "oidhche", "latha", "dhachaigh",
            "alba", "albainn", "òran", "oran", "chan", "eil", "nach", "ach", "fhèin", "math",
            "bidh", "robh", "mise", "thusa", "sinne", "sibhse", "aig", "air", "anns", "gu",
            "grian", "gealach", "muir", "speur", "sùilean", "làmh", "slàn", "ceòl", "dannsa"
        ),
        "cy" to setOf(
            "ac", "mae", "roedd", "bydd", "bod", "fy", "dy", "ein", "eich", "eu", "ydw", "wyt",
            "ydy", "ydyn", "ydych", "ddim", "ond", "fel", "pan", "ble", "sut", "pam", "pwy",
            "beth", "cariad", "calon", "nos", "dydd", "byd", "bywyd", "gwlad", "cymru", "cân",
            "cerddoriaeth", "seren", "haul", "lleuad", "môr", "awyr", "llygaid", "llaw", "heddiw",
            "yfory", "ddoe", "bob", "amser", "byth", "bobman", "yma", "yno", "gyda", "heb"
        ),
        "tl" to setOf(
            "ang", "mga", "nang", "ako", "ikaw", "mahal", "hindi", "lang", "naman", "sana",
            "bakit", "paano", "puso", "tayo", "lahat", "walang", "hanggan", "araw", "gabi",
            "sinta", "giliw", "ngayon", "bukas", "kahit", "saan", "dito", "doon", "iyon",
            "kailangan", "kita", "mutya", "tadhana", "pangarap", "bituin", "langit", "mundo",
            "buhay", "salamat", "sayo", "akin", "iyong", "ating", "natin", "kung", "dahil",
            "habang", "pwede", "puede", "huwag", "wag", "kasi", "talaga", "parang", "tulad",
            "hanggang", "nakikita", "nadarama", "damdamin", "pagibig", "pag-ibig", "iniibig",
            "minamahal", "sinisinta", "sa'yo", "ikaw", "kayo", "siya", "nila", "namin", "atin"
        ),
        "ilo" to setOf(
            "siak", "sika", "ayat", "ayaten", "puso", "saan", "ngem", "ken", "iti", "dagiti",
            "rabii", "aldaw", "biag", "koma", "apay", "kasano", "amin", "awan", "ditoy",
            "diay", "ngamin", "napintas", "agsangit", "agayat", "bituen", "langit", "toy",
            "kanyak", "kenka", "tayo", "dakayo", "isu", "isuda", "naragsak", "naliday", "lagip"
        ),
        "ceb" to setOf(
            "gugma", "kasingkasing", "dili", "unta", "ngano", "unsaon", "tanan", "walay",
            "adlaw", "gabii", "karon", "ugma", "bisan", "asa", "diri", "didto", "kinahanglan",
            "kalibutan", "bituon", "langit", "salamat", "higugma", "kanimo", "nako", "nimo",
            "akoa", "imoha", "atong", "among", "gyud", "jud", "kaayo", "ambot", "mingaw"
        ),
        "hil" to setOf(
            "palangga", "higugma", "tagipusuon", "indi", "tani", "ngaa", "paano", "tanan",
            "wala", "adlaw", "gab-i", "subong", "buwas", "bisan", "diin", "diri", "didto",
            "imo", "akon", "naton", "namon", "gid", "katama", "hidlaw", "kalibutan"
        ),
        "pam" to setOf(
            "yaku", "ika", "kaluguran", "pusu", "ali", "sana", "bakit", "makananu",
            "gana", "ala", "aldo", "bengi", "ngeni", "bukas", "agya", "nukarin", "keni",
            "keka", "kaku", "kekami", "kekayu", "salamat", "bie", "banwa"
        ),
        "war" to setOf(
            "hinigugma", "kasingkasing", "diri", "unta", "kay-ano", "paunan-o", "ngatanan",
            "waray", "adlaw", "gab-i", "yana", "buwas", "bisan", "diin", "didi", "didto",
            "ha", "imo", "akon", "gud", "kalibutan", "bitoon"
        ),
        "bik" to setOf(
            "namomotan", "puso", "dai", "kuta", "tano", "paano", "gabos", "mayo",
            "aldaw", "banggi", "ngunyan", "aga", "maski", "sain", "digdi", "duman",
            "saimo", "sakuya", "buhay", "kinaban", "bitoon"
        ),
        "pag" to setOf(
            "siak", "sika", "aro", "inaro", "puso", "ag", "komon", "akin", "panon",
            "amin", "angapo", "agew", "labi", "natan", "nabuas", "anggano", "iner", "dia",
            "bilay", "mundo", "bitewen", "tawen"
        ),
        "es" to setOf(
            "que", "para", "con", "por", "amor", "corazon", "corazón", "quiero", "tengo", "noche",
            "siempre", "nunca", "todo", "nada", "como", "cuando", "donde", "vida", "solo",
            "eres", "estoy", "contigo", "sin", "mas", "más", "pero", "sueno", "sueño", "cielo",
            "estrellas", "porque", "ahora", "tiempo", "ojos", "alma", "beso", "besos", "bailar",
            "cantar", "llorar", "sentir", "volver", "dime", "mira", "aqui", "aquí", "tambien"
        ),
        "fr" to setOf(
            "je", "tu", "nous", "vous", "coeur", "cœur", "amour", "pour", "avec", "dans",
            "toujours", "jamais", "monde", "nuit", "jour", "rien", "tout", "mais",
            "suis", "veux", "pas", "plus", "sans", "reve", "rêve", "etoile", "étoile", "ciel",
            "vie", "ame", "âme", "elle", "moi", "toi", "comme", "quand", "encore", "demain",
            "hier", "yeux", "mains", "chanson", "danser", "pleurer", "rester", "partir", "merci"
        ),
        "pt" to setOf(
            "voce", "você", "nao", "não", "meu", "teu", "coracao", "coração", "saudade", "sempre",
            "noite", "tudo", "nada", "quero", "agora", "aqui", "comigo", "contigo", "sou", "esta",
            "está", "porque", "quando", "onde", "vida", "olhos", "sonho", "ceu", "céu", "estrelas",
            "entao", "então", "tambem", "também", "assim", "muito", "mais", "beijo", "amar"
        ),
        "it" to setOf(
            "che", "non", "sono", "per", "amore", "cuore", "sempre", "notte", "tutto",
            "niente", "quando", "dove", "vita", "senza", "come", "voglio", "sei", "mio",
            "mia", "tuo", "tua", "ancora", "adesso", "occhi", "sogno", "cielo", "stelle",
            "perche", "perché", "anche", "solo", "sempre", "bacio", "canzone", "ballare", "restare"
        ),
        "de" to setOf(
            "ich", "und", "nicht", "das", "ist", "dich", "mich", "liebe", "herz",
            "nacht", "immer", "wenn", "alles", "welt", "mein", "dein", "wir", "bist", "bin",
            "oder", "aber", "auch", "noch", "schon", "wieder", "heute", "morgen", "traum",
            "himmel", "sterne", "augen", "leben", "zeit", "ohne", "durch", "unter", "über"
        ),
        "nl" to setOf(
            "ik", "jij", "wij", "niet", "het", "een", "hart", "liefde", "nacht",
            "altijd", "nooit", "alles", "niets", "met", "zonder", "voor", "maar", "droom",
            "hemel", "sterren", "ogen", "leven", "tijd", "vandaag", "morgen", "samen", "alleen"
        ),
        "sv" to setOf(
            "jag", "du", "och", "inte", "det", "dig", "mig", "hjarta", "hjärta", "karlek", "kärlek",
            "natt", "dag", "alltid", "aldrig", "nar", "när", "var", "fran", "från", "med", "utan",
            "himmel", "stjärnor", "ögon", "livet", "dröm", "tillsammans", "ensam", "idag"
        ),
        "no" to setOf(
            "jeg", "deg", "meg", "og", "ikke", "hjerte", "kjaerlighet", "kjærlighet", "natt", "alltid",
            "aldri", "nar", "når", "hvor", "med", "uten", "som", "til", "for", "drom", "drøm",
            "himmel", "stjerner", "øyne", "livet", "sammen", "alene", "idag"
        ),
        "da" to setOf(
            "jeg", "dig", "mig", "og", "ikke", "hjerte", "kaerlighed", "kærlighed", "nat", "altid",
            "aldrig", "nar", "når", "hvor", "med", "uden", "som", "til", "for", "drom", "drøm",
            "himmel", "stjerner", "øjne", "livet", "sammen", "alene"
        ),
        "fi" to setOf(
            "mina", "minä", "sina", "sinä", "rakas", "rakkaus", "sydan", "sydän", "paiva", "päivä",
            "aina", "ei", "ole", "kun", "jos", "mutta", "niin", "nyt", "tassa", "tässä",
            "meidan", "meidän", "kaikki", "en", "yö", "taivas", "tähdet", "silmät", "elämä", "uni"
        ),
        "pl" to setOf(
            "ja", "ty", "nie", "jest", "serce", "milosc", "miłość", "noc", "dzien", "dzień",
            "zawsze", "nigdy", "wszystko", "nic", "ciebie", "mnie", "tylko", "bez", "ale", "sen",
            "niebo", "gwiazdy", "oczy", "życie", "czas", "razem", "sam", "dzisiaj", "jutro"
        ),
        "cs" to setOf(
            "jsem", "jsi", "jsme", "není", "srdce", "láska", "noc", "den", "vždy", "nikdy",
            "všechno", "nic", "tebe", "mě", "jen", "bez", "ale", "sen", "nebe", "hvězdy",
            "oči", "život", "čas", "spolu", "sám", "dnes", "zítra", "když", "proč", "kde"
        ),
        "hu" to setOf(
            "vagy", "vagyok", "nem", "szív", "szerelem", "éjjel", "nap", "mindig", "soha",
            "minden", "semmi", "csak", "nélkül", "de", "és", "álom", "ég", "csillag", "szem",
            "élet", "idő", "együtt", "egyedül", "ma", "holnap", "mikor", "miért", "hol"
        ),
        "ca" to setOf(
            "amb", "sense", "sempre", "mai", "tot", "res", "només", "però", "perquè", "quan",
            "on", "cor", "amor", "nit", "dia", "vida", "ulls", "somni", "cel", "estrelles",
            "aquest", "aquesta", "també", "ara", "demà", "avui", "vull", "sóc", "ets"
        ),
        "eu" to setOf(
            "eta", "baina", "ere", "beti", "inoiz", "dena", "ezer", "bakarrik", "gabe", "bihotz",
            "maitasun", "maite", "gau", "egun", "bizitza", "begiak", "amets", "zeru", "izarrak",
            "orain", "gaur", "bihar", "non", "noiz", "zergatik", "zu", "ni", "gu", "zure", "nire"
        ),
        "tr" to setOf(
            "ben", "sen", "biz", "ask", "aşk", "kalp", "gece", "gun", "gün", "her", "hic", "hiç",
            "degil", "değil", "icin", "için", "gibi", "ama", "ve", "bir", "seni", "beni",
            "yok", "var", "seviyorum", "hayat", "gözler", "rüya", "yıldız", "gökyüzü", "şimdi"
        ),
        "az" to setOf(
            "urek", "ürək", "sevgi", "gece", "gecə", "her", "hər", "hec", "heç", "deyil",
            "ucun", "üçün", "kimi", "amma", "və", "bir", "seni", "səni", "meni", "məni",
            "yox", "var", "sevirem", "sevirəm", "həyat", "gözlər", "ulduz"
        ),
        "sq" to setOf(
            "une", "unë", "zemer", "zemër", "dashuri", "nate", "natë", "dite", "ditë",
            "gjithmone", "gjithmonë", "kurre", "kurrë", "gjithcka", "asgje", "asgjë",
            "vetem", "vetëm", "por", "dhe", "nje", "një", "dua", "nuk", "jetë", "yje", "qiell"
        ),
        "ro" to setOf(
            "eu", "noi", "inima", "inimă", "iubire", "noapte", "zi", "mereu", "niciodata",
            "niciodată", "totul", "nimic", "doar", "fara", "fără", "dar", "si", "și", "vreau",
            "nu", "ești", "viață", "ochi", "vis", "cer", "stele", "acum", "împreună"
        ),
        "vi" to setOf(
            "anh", "em", "yeu", "yêu", "thuong", "thương", "nho", "nhớ", "khong", "không",
            "cua", "của", "cho", "voi", "với", "trong", "dem", "đêm", "ngay", "ngày", "trai",
            "trái", "tim", "doi", "đời", "nguoi", "người", "mot", "một", "nhung", "nhưng", "khi"
        ),
        "id" to setOf(
            "aku", "kamu", "cinta", "hati", "tidak", "jangan", "selalu", "malam",
            "rindu", "kita", "semua", "hanya", "untuk", "dalam", "bersama", "bisa", "pernah",
            "tetap", "dengan", "tanpa", "dunia", "mimpi", "langit", "bintang", "waktu", "pergi"
        ),
        "ms" to setOf(
            "aku", "awak", "kau", "cinta", "hati", "tidak", "jangan", "sentiasa", "malam",
            "rindu", "kita", "semua", "hanya", "untuk", "bersama", "boleh", "kerana", "tetapi",
            "dengan", "tanpa", "dunia", "mimpi", "langit", "bintang", "masa", "pergi"
        ),
        "sw" to setOf(
            "mimi", "wewe", "sisi", "moyo", "upendo", "usiku", "siku", "daima", "kamwe",
            "yote", "hakuna", "lini", "wapi", "bila", "lakini", "kwa", "nakupenda", "dunia", "nyota"
        )
    )

    /**
     * Strictly unambiguous romanized vocabularies for non-Latin languages.
     * All short cross-language stopwords ("me", "ar", "an", "bar", "men", "so", "de", "du", "san",
     * "im", "sin", "ng", "gh") are EXCLUDED so Latin languages are NEVER misclassified as Cyrillic!
     */
    private val romanizedNonLatinLangHints: List<Pair<String, Set<String>>> = listOf(
        "hy" to setOf(
            "sirts", "sirty", "sirum", "sirel", "sirelis", "sirov", "menq", "menk", "duq", "nranq",
            "qez", "kez", "indz", "dzez", "irar", "kianq", "kyanq", "kyank", "kyanqs", "luys",
            "luysy", "luysery", "gisher", "arev", "ashxarh", "ashkharh", "chka", "chkar", "chuni",
            "hogi", "hogis", "achqer", "achqery", "achker", "yeraz", "misht", "inchu", "barev",
            "gnum", "uzum", "karot", "hayastan", "qami", "tkhur", "urakh", "miayn", "astgh",
            "lusin", "lusiny", "tsov", "havet", "bayts", "ankeghts", "imast", "karmir", "ynkav",
            "yekav", "senyak", "senyakum", "katakum", "khaghanq", "khaghal", "batsir", "batsel",
            "lsem", "lsir", "nayir", "nayum", "gitem", "chigitem", "karotum", "dzayn", "dzayny",
            "anuny", "kaghak", "yerkir", "yerkinq", "andzrev", "tsurt", "havata"
        ),
        "el" to setOf(
            "thelo", "thelw", "agapi", "agaph", "kardia", "nyxta", "nichta", "nyhta", "panta",
            "twra", "einai", "poso", "sagapo", "ksero", "psichi", "psihi", "thalassa", "egw",
            "eimai", "polla", "fovos", "afise", "oneirefto", "oneiro", "dromos", "diarkos",
            "thymizeis", "thymamai", "ochi", "prepei", "irthe", "irthes", "akouseis", "akouse",
            "fevgo", "niotho", "niwtho", "ksana", "giati", "choris", "xoris", "mazi", "tipota",
            "kanenas", "kosmos", "ouranos", "asteria", "helios", "feggari", "fengari", "dakrya",
            "xamogelo", "hamogelo", "stigmi", "chronos", "xronos", "alitheia", "psemata"
        ),
        "ka" to setOf(
            "chven", "tkven", "isini", "guli", "gulshi", "siyvaruli", "miyvarxar", "miyvarhar",
            "miyvarkhar", "ghame", "dghe", "zghva", "varskvlavi", "rotsa", "chemi", "sheni",
            "chveni", "tvali", "tvalebi", "simgera", "simghera", "tsvima", "ocneba", "otsneba",
            "kvela", "yvela", "aravin", "rogor", "ratom", "minda", "vitsi", "kidev", "akhla",
            "dghes", "mtvare", "megobari", "bednieri", "sevda", "tskhovreba", "cxovreba",
            "sakartvelo", "saqartvelo", "tbilisi", "gmerti", "ghmerti", "shuki", "tkbili",
            "lamazi", "ertad", "chems", "shens", "mogoneba", "nateli", "tsetskhli", "tsqali", "khelebi"
        ),
        "kk" to setOf(
            "sender", "zhurek", "jurek", "zhuregim", "juregim", "armanym", "alemdi", "mahabbat",
            "suyemin", "suiemin", "zhuldyz", "juldyz", "aspan", "omirim", "bakytty", "bakyt",
            "zhanym", "janym", "mening", "sening", "bolady", "bolsyn", "kerek", "zhok", "birge",
            "alga", "zharqyn", "zharyq", "qazaq", "kazak", "dostarym", "erkin", "qanat", "samga",
            "sagyndym", "sagynysh", "kozin", "kozing", "sezim", "zherim", "tughan", "zholdar",
            "mangilik", "sulu", "korkem", "shyrqap", "qazir", "qalai", "qalaisyn", "rahmet",
            "otany", "ashyq", "zhylu", "koktem", "zhanbyr", "samal", "teniz", "tungi"
        ),
        "ce" to setOf(
            "hwo", "hwan", "bezam", "noxchi", "nokhchi", "noxchiycho", "marshalla", "barkalla",
            "buysa", "malkh", "sedarsh", "lamnash", "khaza", "dagah", "masso", "daymokhk"
        ),
        "uk" to setOf(
            "kokhayu", "kohayu", "tebe", "sertse", "serce", "zavzhdy", "nikoly", "zori", "misto",
            "svitlo", "tvoya", "koly", "chomu", "dyakuyu", "shcho", "mriya", "mriyi", "sontse",
            "razom", "volya", "dusha", "pisnya", "lyubov", "zhyttya", "tilky"
        ),
        "be" to setOf(
            "kakhayu", "kahayu", "cyabe", "tsyabe", "myane", "zaysyody", "nikoli", "zorki",
            "horad", "svyatlo", "tvaya", "chamu", "dzyakuy", "shto", "sontsa", "razam", "pesnya"
        ),
        "bg" to setOf(
            "obicham", "sartse", "surce", "nosht", "vinagi", "nikoga", "zvezdi", "svetlina",
            "tvoya", "kogato", "zashto", "blagodarya", "kakvo", "mechta", "zhivot", "lyubov", "nyama"
        ),
        "sr" to setOf(
            "volim", "tebe", "srce", "ljubav", "uvek", "nikad", "zvezde", "svetlo", "tvoja",
            "ovde", "kada", "zasto", "hvala", "kako", "zivot", "nema", "zajedno"
        ),
        "mk" to setOf(
            "sakam", "tebe", "srce", "ljubov", "nokj", "sekogash", "nikogash", "zvezdi",
            "svetlina", "tvoja", "tuka", "koga", "zoshto", "blagodaram", "shto", "zhivot", "zaedno"
        ),
        "ru" to setOf(
            "lyublyu", "tebya", "menya", "serdtse", "vsegda", "nikogda", "zvezdy", "gorod",
            "svet", "tvoya", "zdes", "kogda", "pochemu", "spasibo", "privet", "proshchai",
            "chto", "tolko", "esli", "tvoy", "lyubov", "zhizn", "dusha", "ogon"
        ),
        "ko" to setOf(
            "sarang", "saranghae", "neoreul", "naega", "neoga", "geudae", "jigeum", "bogo",
            "sipeo", "hajima", "gwaenchana", "michyeo", "yeogi", "jeogi", "haru", "maeum",
            "naneun", "neoneun", "eodiseo", "geurae", "johahae", "modeun", "sigan", "byeol",
            "kkum", "chingu", "oppa", "eonni", "yaegi", "neomu", "dasi", "gachi", "geunyang",
            "aljana", "mianhae", "gomawo", "nunmul", "geuttae", "ireoke", "jeongmal", "hoksi",
            "molla", "isseo", "eopseo"
        ),
        "ja" to setOf(
            "kimi", "boku", "watashi", "anata", "kokoro", "daisuki", "suki", "arigatou",
            "sekai", "yume", "sora", "kaze", "hikari", "zutto", "dake", "koto", "nani",
            "itsumo", "ashita", "namida", "egao", "hitori", "futari", "dakara", "kedo",
            "janai", "deshou", "yoake", "yoru", "hoshi", "aishiteru", "sayonara", "wakaranai",
            "shinjite", "negai", "omoi", "mirai"
        ),
        "zh-CN" to setOf(
            "women", "nimen", "aini", "xiang", "shuo", "zhege", "nage", "meiyou", "keyi",
            "zenme", "weishenme", "meng", "shijian", "yige", "suoyi", "yinwei", "danshi",
            "ruguo", "ziji", "kuaile"
        ),
        "ar" to setOf(
            "habibi", "habibti", "qalbi", "albi", "enta", "enti", "bahebak", "bahibak",
            "qamar", "shams", "rouhi", "omri", "hayati", "yalla", "wallah", "dunya",
            "donya", "shoukran", "hawa"
        ),
        "fa" to setOf(
            "delam", "eshgh", "ashegh", "shab", "rooz", "khoda", "hame", "hich", "baraye",
            "cheshm", "setareh", "aseman", "baroon", "darya"
        ),
        "hi" to setOf(
            "tum", "pyar", "pyaar", "ishq", "mohabbat", "raat", "zindagi", "sapna", "duniya",
            "saath", "bina", "nahi", "nahin", "kuch", "kyun", "kaise", "tera", "mera", "meri",
            "teri", "sanam", "jaan", "yaad"
        ),
        "th" to setOf(
            "chan", "thoe", "khun", "chai", "laeo", "khuen", "khit", "thueng", "phleng"
        ),
        "iw" to setOf(
            "ohev", "ohevet", "ahava", "laila", "sheli", "shelcha", "olam", "shemesh",
            "yareach", "kochav"
        )
    )

    fun clearCaches() {
        translationCache.clear()
        lineTranslationCache.clear()
        romanizationCache.clear()
        nativeScriptCache.clear()
        onlineLangDetectCache.clear()
    }

    fun languageLabelForCode(code: String): String =
        targetLanguages.firstOrNull { it.code.equals(code, ignoreCase = true) }?.label ?: code.uppercase(Locale.US)

    fun isFilipinoLanguage(langCode: String): Boolean =
        filipinoLangCodes.contains(langCode.lowercase(Locale.US))

    private fun normalizeLatinToken(raw: String): String = raw
        .lowercase(Locale.US)
        .replace("'", "")
        .replace("’", "")
        .replace("`", "")
        .replace("ʻ", "")
        .trim()

    fun isPureEnglishLine(line: String): Boolean {
        if (hasNonLatinScript(line)) return false
        val rawTokens = line.lowercase(Locale.US)
            .replace(Regex("[^a-z'’\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
        if (rawTokens.isEmpty()) return false
        if (armenianEjectiveRegex.containsMatchIn(line)) return false

        var enHits = 0
        for (tok in rawTokens) {
            if (strongEnglishWords.contains(tok) || shortEnglishWords.contains(tok)) {
                enHits++
            }
        }
        val ratio = enHits.toFloat() / rawTokens.size.toFloat()
        return (rawTokens.size >= 3 && ratio >= 0.55f) || (rawTokens.size == 2 && enHits == 2)
    }

    fun classifyDisplayRule(lrcText: String, targetLangCode: String = "en"): LyricDisplayRule {
        val detected = detectSourceLanguageHint(lrcText)
        val hasNonLatin = hasNonLatinScript(lrcText)
        return when {
            isFilipinoLanguage(detected) -> LyricDisplayRule.FILIPINO_BAYBAYIN_TRILINE
            hasNonLatin -> LyricDisplayRule.NON_LATIN_TRILINE
            nonLatinScriptLangCodes.contains(detected) -> LyricDisplayRule.ROMANIZED_NON_LATIN_TRILINE
            detected == "en" && targetLangCode.equals("en", ignoreCase = true) -> LyricDisplayRule.ENGLISH_ONLY
            else -> LyricDisplayRule.LATIN_BILINGUAL
        }
    }

    fun toBaybayin(line: String): String {
        if (line.isBlank()) return ""
        val consonants = mapOf(
            "k" to "\u1703", "c" to "\u1703", "q" to "\u1703",
            "g" to "\u1704",
            "ng" to "\u1705",
            "t" to "\u1706",
            "d" to "\u1707", "r" to "\u1707",
            "n" to "\u1708",
            "p" to "\u1709", "f" to "\u1709",
            "b" to "\u170A", "v" to "\u170A",
            "m" to "\u170B",
            "y" to "\u170C",
            "l" to "\u170E",
            "w" to "\u170F",
            "s" to "\u1710", "z" to "\u1710", "x" to "\u1710",
            "h" to "\u1711", "j" to "\u1707"
        )
        val standaloneVowels = mapOf(
            'a' to "\u1700",
            'e' to "\u1701", 'i' to "\u1701",
            'o' to "\u1702", 'u' to "\u1702"
        )
        val kudlitI = "\u1712"
        val kudlitU = "\u1713"
        val virama = "\u1714"

        val lower = line.lowercase(Locale.US)
        val out = StringBuilder()
        var i = 0
        while (i < lower.length) {
            val ch = lower[i]
            if (!ch.isLetter()) {
                out.append(if (ch == ',' || ch == '.') " \u1735 " else line[i])
                i++
                continue
            }

            if (standaloneVowels.containsKey(ch)) {
                out.append(standaloneVowels[ch])
                i++
                continue
            }

            val consKey = if (ch == 'n' && i + 1 < lower.length && lower[i + 1] == 'g') {
                i += 2
                "ng"
            } else {
                i += 1
                ch.toString()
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
                'e', 'i' -> {
                    out.append(kudlitI)
                    i++
                }
                'o', 'u' -> {
                    out.append(kudlitU)
                    i++
                }
                else -> out.append(virama)
            }
        }
        return out.toString().replace(Regex("\\s+"), " ").trim()
    }

    /**
     * Zero-False-Positive Language Detector:
     * 1. Detects genuine Unicode scripts first (Hangul, Kana, Han, Cyrillic, Greek, Armenian, Georgian, etc.).
     * 2. For Latin-script lyrics, scores Native Latin Languages (Irish, Gaelic, Welsh, Filipino/Tagalog,
     *    Ilocano, Cebuano, Spanish, French, German, Italian, Portuguese, etc.) FIRST.
     * 3. Blocks Cyrillic/non-Latin romanization whenever Latin-exclusive diacritics or native Latin
     *    languages match, and requires >= 4 distinct unambiguous words for romanized non-Latin scripts.
     */
    fun detectSourceLanguageHint(lrcText: String): String {
        val plain = stripTimestamps(lrcText)
        if (plain.length < 3) return "auto"

        var hangul = 0
        var kana = 0
        var cjk = 0
        var greek = 0
        var armenian = 0
        var georgian = 0
        var cyrillic = 0
        var ukrainianSpecific = 0
        var belarusianSpecific = 0
        var serbianSpecific = 0
        var macedonianSpecific = 0
        var kazakhSpecific = 0
        var chechenSpecific = 0
        var kyrgyzSpecific = 0
        var thai = 0
        var lao = 0
        var khmer = 0
        var myanmar = 0
        var arabic = 0
        var persianSpecific = 0
        var urduSpecific = 0
        var hebrew = 0
        var devanagari = 0
        var bengali = 0
        var tamil = 0
        var telugu = 0
        var kannada = 0
        var malayalam = 0
        var gurmukhi = 0
        var gujarati = 0
        var oriya = 0
        var sinhala = 0
        var ethiopic = 0
        var thaana = 0
        var tibetan = 0

        for (ch in plain) {
            val c = ch.code
            when {
                c in 0xAC00..0xD7AF -> hangul++
                c in 0x3040..0x30FF -> kana++
                c in 0x4E00..0x9FFF -> cjk++
                c in 0x0370..0x03FF || c in 0x1F00..0x1FFF -> greek++
                c in 0x0530..0x058F -> armenian++
                c in 0x10A0..0x10FF || c in 0x2D00..0x2D2F || c in 0x1C90..0x1CBF -> georgian++
                c in 0x0400..0x04FF -> {
                    cyrillic++
                    when (ch.lowercaseChar()) {
                        'є', 'ї', 'ґ' -> ukrainianSpecific++
                        'ў' -> belarusianSpecific++
                        'ђ', 'ћ' -> serbianSpecific++
                        'ѓ', 'ќ', 'ѕ' -> macedonianSpecific++
                        'ә', 'ғ', 'қ', 'ұ', 'һ', 'і' -> kazakhSpecific++
                        'ӏ', 'Ӏ' -> chechenSpecific++
                        'ң', 'ө', 'ү' -> {
                            kazakhSpecific++
                            kyrgyzSpecific++
                        }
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
                c in 0x0590..0x05FF -> hebrew++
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
            }
        }

        // Step 1: Real Unicode script detection (100% authoritative)
        when {
            hangul >= 2 -> return "ko"
            kana >= 2 -> return "ja"
            cjk >= 2 -> return "zh-CN"
            greek >= 2 -> return "el"
            armenian >= 2 -> return "hy"
            georgian >= 2 -> return "ka"
            cyrillic >= 2 -> return when {
                chechenSpecific >= 1 -> "ce"
                kazakhSpecific >= 1 -> "kk"
                kyrgyzSpecific >= 1 -> "ky"
                ukrainianSpecific >= 1 -> "uk"
                belarusianSpecific >= 1 -> "be"
                macedonianSpecific >= 1 -> "mk"
                serbianSpecific >= 1 -> "sr"
                else -> "ru"
            }
            thai >= 2 -> return "th"
            lao >= 2 -> return "lo"
            khmer >= 2 -> return "km"
            myanmar >= 2 -> return "my"
            arabic >= 2 -> return when {
                urduSpecific >= 1 -> "ur"
                persianSpecific >= 1 -> "fa"
                else -> "ar"
            }
            hebrew >= 2 -> return "iw"
            devanagari >= 2 -> return "hi"
            bengali >= 2 -> return "bn"
            gurmukhi >= 2 -> return "pa"
            gujarati >= 2 -> return "gu"
            oriya >= 2 -> return "or"
            tamil >= 2 -> return "ta"
            telugu >= 2 -> return "te"
            kannada >= 2 -> return "kn"
            malayalam >= 2 -> return "ml"
            sinhala >= 2 -> return "si"
            ethiopic >= 2 -> return "am"
            thaana >= 2 -> return "dv"
            tibetan >= 2 -> return "bo"
        }

        // Step 2: Online Google Translate detection cache (authoritative for Latin languages like Irish/Welsh/Filipino)
        onlineLangDetectCache[plain.hashCode()]?.let { cached ->
            if (cached.isNotBlank() && cached != "auto") return cached
        }

        val lowerPlain = plain.lowercase(Locale.US)
        val rawTokens = lowerPlain
            .replace(Regex("[^a-zà-öø-ÿā-ž'’\\s-]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 2 }
        if (rawTokens.isEmpty()) return "auto"

        val normalizedTokens = rawTokens.map { normalizeLatinToken(it) }.filter { it.length >= 2 }
        val normalizedSet = normalizedTokens.toSet()
        val hasLatinDiacritics = lowerPlain.any { latinExclusiveDiacritics.contains(it) }

        // Step 3: Score Native Latin Languages FIRST (Irish, Gaelic, Welsh, Filipino, Spanish, French, etc.)
        var bestLatinLang = "auto"
        var bestLatinScore = 0
        var bestLatinDistinct = 0

        for ((lang, hints) in nativeLatinLangHints) {
            val totalHits = rawTokens.count { hints.contains(it) || hints.contains(normalizeLatinToken(it)) }
            val distinctHits = normalizedSet.count { hints.contains(it) } +
                rawTokens.toSet().count { hints.contains(it) && !normalizedSet.contains(it) }
            val score = distinctHits * 4 + totalHits
            if (score > bestLatinScore && distinctHits >= 2) {
                bestLatinScore = score
                bestLatinDistinct = distinctHits
                bestLatinLang = lang
            }
        }

        val enTotalHits = rawTokens.count { strongEnglishWords.contains(it) || shortEnglishWords.contains(it) }
        val enWordRatio = enTotalHits.toFloat() / rawTokens.size.coerceAtLeast(1)
        val nonEmptyLines = plain.lines().map { it.trim() }.filter { it.length >= 4 }
        val nonEnglishLineCount = nonEmptyLines.count { !isPureEnglishLine(it) }
        val nonEnglishLineRatio = if (nonEmptyLines.isEmpty()) 0f else nonEnglishLineCount.toFloat() / nonEmptyLines.size

        // Strong Native Latin match (Irish, Filipino, Spanish, French, etc.) wins immediately!
        if (bestLatinLang != "auto" && (bestLatinDistinct >= 3 || bestLatinScore >= 12)) {
            return bestLatinLang
        }

        // Pure English check before ever considering romanized non-Latin
        if (enWordRatio >= 0.44f && nonEnglishLineRatio < 0.35f) {
            return "en"
        }

        // If any Latin-exclusive diacritic is present (e.g., Irish fadas á é í ó ú, Spanish ñ, German ü, Polish ł),
        // NEVER fall through to Cyrillic / romanized non-Latin detection!
        if (hasLatinDiacritics) {
            return if (bestLatinLang != "auto") bestLatinLang else "auto"
        }

        // Step 4: Only consider Romanized Non-Latin when NO native Latin language matched AND
        // there are at least 4 distinct unambiguous words (zero generic regex hijacking!).
        var bestRomLang = "auto"
        var bestRomScore = 0
        var bestRomDistinct = 0
        val hyEjectiveHits = armenianEjectiveRegex.findAll(plain).count()

        for ((lang, hints) in romanizedNonLatinLangHints) {
            val totalHits = normalizedTokens.count { hints.contains(it) }
            val distinctHits = normalizedSet.count { hints.contains(it) }
            val bonus = if (lang == "hy") hyEjectiveHits * 4 else 0
            val score = distinctHits * 4 + totalHits + bonus
            if (score > bestRomScore && (distinctHits >= 4 || (lang == "hy" && distinctHits >= 2 && hyEjectiveHits >= 2))) {
                bestRomScore = score
                bestRomDistinct = distinctHits
                bestRomLang = lang
            }
        }

        if (bestRomLang != "auto" && bestRomScore > bestLatinScore * 2 && bestRomDistinct >= 4) {
            return bestRomLang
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
        val plain = stripTimestamps(lrcText)
        if (plain.length < 4) return false
        if (hasNonLatinScript(lrcText)) return true
        val nonAscii = plain.count { it.code > 127 }
        if (nonAscii >= 3 || nonAscii.toFloat() / plain.length > 0.03f) return true
        val detected = detectSourceLanguageHint(lrcText)
        return detected != "en"
    }

    private fun stripTimestamps(lrc: String): String =
        lrc.lines()
            .map { it.replace(Regex("\\[[^\\]]*]"), "").replace(Regex("<[^>]*>"), "").trim() }
            .filter { it.isNotBlank() }
            .joinToString("\n")

    private fun decodeHtmlEntities(raw: String): String = raw
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&#x27;", "'")
        .replace("&#x2F;", "/")
        .replace("&nbsp;", " ")

    private fun detectLanguageOnlineViaGtx(sampleText: String): String? = runCatching {
        val sample = sampleText.lines().filter { it.trim().length >= 5 }.take(8).joinToString("\n").take(380)
        if (sample.isBlank()) return@runCatching null
        val q = URLEncoder.encode(sample, "UTF-8")
        val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=en&dt=t&q=$q"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Android 15; Mobile) Bounze/2.9")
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
        targetLang: String = "en"
    ): String = withContext(Dispatchers.IO) {
        val clean = line.trim()
        if (clean.isBlank()) return@withContext ""
        if (targetLang.equals("en", ignoreCase = true) && isPureEnglishLine(clean)) {
            return@withContext ""
        }
        val key = "$sourceLang|$targetLang|${clean.lowercase(Locale.US)}"
        lineTranslationCache[key]?.let { return@withContext it }
        val result = decodeHtmlEntities(
            translateChunkFastRace(clean, sourceLang, targetLang, expectedLineCount = 1)
                ?.lines()?.firstOrNull()?.trim().orEmpty()
        )
        if (result.isNotBlank()) {
            lineTranslationCache[key] = result
        }
        result
    }

    suspend fun translateLrc(
        lrcText: String,
        targetLangCode: String = "en"
    ): String = withContext(Dispatchers.IO) {
        if (lrcText.isBlank()) return@withContext ""
        val cacheKey = "v5|${lrcText.hashCode()}|${lrcText.length}|$targetLangCode"
        translationCache[cacheKey]?.let { return@withContext it }

        val parsed = LrcParser.parse(lrcText)
        if (parsed.lines.isEmpty()) return@withContext ""

        val plain = stripTimestamps(lrcText)
        var detectedSource = detectSourceLanguageHint(lrcText)

        if (detectedSource == "auto" && !hasNonLatinScript(lrcText)) {
            val onlineDetected = detectLanguageOnlineViaGtx(plain)
            if (!onlineDetected.isNullOrBlank()) {
                detectedSource = onlineDetected
                onlineLangDetectCache[plain.hashCode()] = onlineDetected
            }
        }

        val rule = when {
            isFilipinoLanguage(detectedSource) -> LyricDisplayRule.FILIPINO_BAYBAYIN_TRILINE
            hasNonLatinScript(lrcText) -> LyricDisplayRule.NON_LATIN_TRILINE
            nonLatinScriptLangCodes.contains(detectedSource) -> LyricDisplayRule.ROMANIZED_NON_LATIN_TRILINE
            detectedSource == "en" && targetLangCode.equals("en", ignoreCase = true) -> LyricDisplayRule.ENGLISH_ONLY
            else -> LyricDisplayRule.LATIN_BILINGUAL
        }

        if (rule == LyricDisplayRule.ENGLISH_ONLY && targetLangCode.equals("en", ignoreCase = true)) {
            return@withContext ""
        }

        val texts = parsed.lines.map { it.text.trim() }
        val linesToProcess = texts
            .filter { it.isNotBlank() }
            .distinct()
            .filterNot { orig ->
                targetLangCode.equals("en", ignoreCase = true) &&
                    !hasNonLatinScript(orig) &&
                    isPureEnglishLine(orig)
            }

        if (linesToProcess.isEmpty()) return@withContext ""

        val sourceParam = if (detectedSource.equals(targetLangCode, ignoreCase = true)) "auto" else detectedSource

        val (line2ByUnique, transByUnique) = coroutineScope {
            when (rule) {
                LyricDisplayRule.ROMANIZED_NON_LATIN_TRILINE -> {
                    val restoredList = restoreNativeScriptParallel(linesToProcess, detectedSource)
                    val nativeMap = linesToProcess.indices.associate { i ->
                        linesToProcess[i] to restoredList.getOrNull(i).orEmpty().trim()
                    }
                    val inputsForTranslation = linesToProcess.map { orig ->
                        nativeMap[orig]?.takeIf { it.isNotBlank() } ?: orig
                    }
                    val translatedList = translateBatchParallel(
                        lines = inputsForTranslation,
                        fallbackOriginalLines = linesToProcess,
                        sourceLang = sourceParam,
                        targetLang = targetLangCode
                    )
                    val tMap = linesToProcess.indices.associate { i ->
                        linesToProcess[i] to decodeHtmlEntities(translatedList.getOrNull(i).orEmpty().trim())
                    }
                    nativeMap to tMap
                }

                LyricDisplayRule.NON_LATIN_TRILINE -> {
                    val pronDef = async {
                        val romList = romanizeBatchParallel(linesToProcess)
                        linesToProcess.indices.associate { i ->
                            linesToProcess[i] to romList.getOrNull(i).orEmpty().trim()
                        }
                    }
                    val transDef = async {
                        val translatedList = translateBatchParallel(
                            lines = linesToProcess,
                            fallbackOriginalLines = linesToProcess,
                            sourceLang = sourceParam,
                            targetLang = targetLangCode
                        )
                        linesToProcess.indices.associate { i ->
                            linesToProcess[i] to decodeHtmlEntities(translatedList.getOrNull(i).orEmpty().trim())
                        }
                    }
                    pronDef.await() to transDef.await()
                }

                LyricDisplayRule.FILIPINO_BAYBAYIN_TRILINE -> {
                    val bayMap = linesToProcess.associateWith { toBaybayin(it) }
                    val translatedList = translateBatchParallel(
                        lines = linesToProcess,
                        fallbackOriginalLines = linesToProcess,
                        sourceLang = sourceParam,
                        targetLang = targetLangCode
                    )
                    val tMap = linesToProcess.indices.associate { i ->
                        linesToProcess[i] to decodeHtmlEntities(translatedList.getOrNull(i).orEmpty().trim())
                    }
                    bayMap to tMap
                }

                else -> {
                    val translatedList = translateBatchParallel(
                        lines = linesToProcess,
                        fallbackOriginalLines = linesToProcess,
                        sourceLang = sourceParam,
                        targetLang = targetLangCode
                    )
                    val tMap = linesToProcess.indices.associate { i ->
                        linesToProcess[i] to decodeHtmlEntities(translatedList.getOrNull(i).orEmpty().trim())
                    }
                    emptyMap<String, String>() to tMap
                }
            }
        }

        if (transByUnique.values.all { it.isBlank() } && line2ByUnique.values.all { it.isBlank() }) {
            return@withContext ""
        }

        val formatted = buildString {
            parsed.lines.forEach { line ->
                val rawOrig = line.text.trim()
                val rawLine2 = line2ByUnique[rawOrig].orEmpty().replace('\n', ' ').replace("|||", "").trim()
                val rawTrans = transByUnique[rawOrig].orEmpty().replace('\n', ' ').replace("|||", "").trim()

                val cleanTrans = when {
                    rawTrans.isBlank() -> ""
                    rule == LyricDisplayRule.NON_LATIN_TRILINE && hasNonLatinScript(rawTrans) && targetLangCode.equals("en", ignoreCase = true) -> ""
                    rule == LyricDisplayRule.ROMANIZED_NON_LATIN_TRILINE && rawTrans.equals(rawLine2, ignoreCase = true) -> ""
                    rawTrans.equals(rawOrig, ignoreCase = true) && targetLangCode.equals("en", ignoreCase = true) -> ""
                    else -> rawTrans
                }

                val outputLine = when (rule) {
                    LyricDisplayRule.NON_LATIN_TRILINE,
                    LyricDisplayRule.ROMANIZED_NON_LATIN_TRILINE,
                    LyricDisplayRule.FILIPINO_BAYBAYIN_TRILINE -> {
                        when {
                            rawLine2.isNotBlank() && cleanTrans.isNotBlank() ->
                                "$rawLine2$TRILINE_DELIMITER$cleanTrans"
                            rawLine2.isNotBlank() ->
                                "$rawLine2$TRILINE_DELIMITER"
                            cleanTrans.isNotBlank() ->
                                cleanTrans
                            else -> ""
                        }
                    }
                    else -> cleanTrans
                }

                if (outputLine.isNotBlank()) {
                    if (parsed.isSynced) {
                        val ms = line.timestampMs.coerceAtLeast(0L)
                        val mins = ms / 60_000L
                        val secs = (ms % 60_000L) / 1000L
                        val cs = (ms % 1000L) / 10L
                        append(String.format(Locale.US, "[%02d:%02d.%02d]", mins, secs, cs))
                    }
                    append(outputLine)
                    append('\n')
                }
            }
        }.trim()

        if (formatted.isNotBlank()) {
            translationCache[cacheKey] = formatted
        }
        formatted
    }

    suspend fun buildCompleteTriLineEntries(
        lrcText: String,
        targetLangCode: String = "en"
    ): List<BilingualLineResult> = withContext(Dispatchers.IO) {
        val parsed = LrcParser.parse(lrcText)
        if (parsed.lines.isEmpty()) return@withContext emptyList()
        val transLrc = translateLrc(lrcText, targetLangCode)
        val rule = classifyDisplayRule(lrcText, targetLangCode)
        val parsedWithTrans = LrcParser.parse(lrcText, transLrc)

        parsedWithTrans.lines.map { line ->
            val orig = line.text.trim()
            val (line2, line3) = splitDualTranslation(line.translation)
            when (rule) {
                LyricDisplayRule.ENGLISH_ONLY -> BilingualLineResult(orig, "", "", "")
                LyricDisplayRule.LATIN_BILINGUAL -> BilingualLineResult(orig, "", "", line3.ifBlank { line2 })
                LyricDisplayRule.NON_LATIN_TRILINE -> BilingualLineResult(
                    originalLine = orig,
                    nativeScript = orig,
                    romanization = line2.ifBlank { offlinePhoneticTransliterate(orig) },
                    translation = line3
                )
                LyricDisplayRule.ROMANIZED_NON_LATIN_TRILINE -> BilingualLineResult(
                    originalLine = orig,
                    nativeScript = line2,
                    romanization = orig,
                    translation = line3
                )
                LyricDisplayRule.FILIPINO_BAYBAYIN_TRILINE -> BilingualLineResult(
                    originalLine = orig,
                    nativeScript = line2.ifBlank { toBaybayin(orig) },
                    romanization = "",
                    translation = line3
                )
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
                val clean = raw.trim()
                if (clean.isBlank()) return@async ""
                val key = "$langCode|${clean.lowercase(Locale.US)}"
                nativeScriptCache[key]?.let { return@async it }

                val inputToolsQuery = if (langCode == "hy") {
                    clean.replace("'", "").replace("’", "")
                } else clean

                val online = if (itc != null) {
                    sem.withPermit {
                        withTimeoutOrNull(2600L) {
                            transliterateViaInputTools(inputToolsQuery, itc)
                        }?.takeIf { it.isNotBlank() && hasNonLatinScript(it) }
                    }
                } else null

                val restored = online ?: offlineReverseTransliterate(clean, langCode)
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
            .header("User-Agent", "Mozilla/5.0 (Android 15; Mobile) Bounze/2.9")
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
        val table: List<Pair<String, String>> = when (langCode) {
            "kk", "ce" -> listOf(
                "shch" to "щ", "zh" to "ж", "sh" to "ш", "ch" to "ч", "kh" to "х", "gh" to "ғ",
                "ng" to "ң", "ya" to "я", "yu" to "ю", "yo" to "ё", "ts" to "ц", "hw" to "хь",
                "a" to "а", "b" to "б", "v" to "в", "g" to "г", "d" to "д", "e" to "е",
                "z" to "з", "i" to "и", "y" to "ы", "k" to "к", "q" to "қ", "l" to "л",
                "m" to "м", "n" to "н", "o" to "о", "p" to "п", "r" to "р", "s" to "с",
                "t" to "т", "u" to "у", "f" to "ф", "h" to "х", "j" to "ж"
            )
            "hy" -> listOf(
                "ch'" to "չ", "ts'" to "ց", "t'" to "թ", "p'" to "փ", "k'" to "ք",
                "sh" to "շ", "ch" to "ճ", "zh" to "ժ", "kh" to "խ", "gh" to "ղ", "ts" to "ծ",
                "dz" to "ձ", "ye" to "ե", "ev" to "և", "dj" to "ջ", "ou" to "ու",
                "a" to "ա", "b" to "բ", "g" to "գ", "d" to "դ", "e" to "ե", "z" to "զ",
                "i" to "ի", "l" to "լ", "k" to "կ", "h" to "հ", "m" to "մ", "y" to "ը",
                "n" to "ն", "o" to "ո", "p" to "պ", "j" to "ջ", "r" to "ր", "s" to "ս",
                "v" to "վ", "t" to "տ", "u" to "ու", "q" to "ք", "f" to "ֆ", "x" to "խ"
            )
            "ka" -> listOf(
                "sh" to "შ", "ch" to "ჩ", "zh" to "ჟ", "kh" to "ხ", "gh" to "ღ", "ts" to "ც",
                "dz" to "ძ", "th" to "თ", "ph" to "ფ",
                "a" to "ა", "b" to "ბ", "g" to "გ", "d" to "დ", "e" to "ე", "v" to "ვ",
                "z" to "ზ", "t" to "ტ", "i" to "ი", "k" to "კ", "l" to "ლ", "m" to "მ",
                "n" to "ნ", "o" to "ო", "p" to "პ", "r" to "რ", "s" to "ს", "u" to "უ",
                "q" to "ქ", "y" to "ყ", "c" to "ც", "j" to "ჯ", "h" to "ჰ", "x" to "ხ"
            )
            "ru", "uk", "be", "bg", "sr", "mk" -> listOf(
                "shch" to "щ", "zh" to "ж", "sh" to "ш", "ch" to "ч", "kh" to "х", "ts" to "ц",
                "ya" to "я", "yu" to "ю", "yo" to "ё", "ye" to "е", "lj" to "љ", "nj" to "њ",
                "a" to "а", "b" to "б", "v" to "в", "g" to "г", "d" to "д", "e" to "е",
                "z" to "з", "i" to "и", "y" to "ы", "k" to "к", "l" to "л", "m" to "м",
                "n" to "н", "o" to "о", "p" to "п", "r" to "р", "s" to "с", "t" to "т",
                "u" to "у", "f" to "ф", "h" to "х", "j" to "й"
            )
            "el" -> listOf(
                "th" to "θ", "ch" to "χ", "ps" to "ψ", "ks" to "ξ", "ou" to "ου", "ei" to "ει",
                "ai" to "αι", "oi" to "οι", "nt" to "ντ", "mp" to "μπ",
                "a" to "α", "b" to "β", "v" to "β", "g" to "γ", "d" to "δ", "e" to "ε",
                "z" to "ζ", "i" to "ι", "k" to "κ", "l" to "λ", "m" to "μ", "n" to "ν",
                "x" to "ξ", "o" to "ο", "w" to "ω", "p" to "π", "r" to "ρ", "s" to "σ",
                "t" to "τ", "y" to "υ", "u" to "ου", "f" to "φ", "h" to "η"
            )
            else -> return ""
        }

        val lower = line.lowercase(Locale.US).replace("’", "'")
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
        val chunkSize = 16
        val sem = Semaphore(6)
        val chunks = (0 until lines.size step chunkSize).map { start ->
            start to (start + chunkSize).coerceAtMost(lines.size)
        }

        val chunkResults = chunks.map { (start, end) ->
            async(Dispatchers.IO) {
                sem.withPermit {
                    translateSliceAligned(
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

    private suspend fun translateSliceAligned(
        slice: List<String>,
        origSlice: List<String>,
        sourceLang: String,
        targetLang: String
    ): List<String> {
        if (slice.isEmpty()) return emptyList()
        val joined = slice.joinToString("\n")
        var translatedChunk = translateChunkFastRace(joined, sourceLang, targetLang, expectedLineCount = slice.size)

        val needsFallback = translatedChunk.isNullOrBlank() ||
            translatedChunk.trim().equals(joined.trim(), ignoreCase = true) ||
            (targetLang.equals("en", ignoreCase = true) && hasNonLatinScript(translatedChunk))

        if (needsFallback) {
            val origJoined = origSlice.joinToString("\n")
            translatedChunk = translateChunkFastRace(origJoined, sourceLang, targetLang, expectedLineCount = slice.size)
                ?: translateChunkFastRace(origJoined, "auto", targetLang, expectedLineCount = slice.size)
        }

        val split = translatedChunk?.split('\n')?.map { it.trim() }.orEmpty()
        if (split.size == slice.size) return split

        if (slice.size > 1) {
            val mid = slice.size / 2
            val left = translateSliceAligned(slice.subList(0, mid), origSlice.subList(0, mid), sourceLang, targetLang)
            val right = translateSliceAligned(slice.subList(mid, slice.size), origSlice.subList(mid, origSlice.size), sourceLang, targetLang)
            return left + right
        }

        val single = translateChunkFastRace(slice[0], sourceLang, targetLang, expectedLineCount = 1)
            ?: translateChunkFastRace(origSlice[0], sourceLang, targetLang, expectedLineCount = 1)
            ?: translateChunkFastRace(origSlice[0], "auto", targetLang, expectedLineCount = 1)
        return listOf(single?.lines()?.firstOrNull()?.trim().orEmpty())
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
            if (candidate.trim().equals(text.trim(), ignoreCase = true)) return false
            if (expectedLineCount > 1 && candidate.split('\n').size != expectedLineCount) return false
            return true
        }

        val fastWinner = withTimeoutOrNull(4800L) {
            coroutineScope {
                val ch = Channel<String>(capacity = Channel.UNLIMITED)
                val jobs = listOf(
                    launch(Dispatchers.IO) {
                        val res = translateViaGtx(text, sourceLang, targetLang)
                        if (isAcceptable(res)) ch.trySend(res!!)
                    },
                    launch(Dispatchers.IO) {
                        val res = translateViaClients5(text, sourceLang, targetLang)
                        if (isAcceptable(res)) ch.trySend(res!!)
                    }
                )
                val watcher = launch {
                    jobs.forEach { it.join() }
                    ch.close()
                }
                val won = ch.receiveCatching().getOrNull()
                watcher.cancel()
                jobs.forEach { it.cancel() }
                won
            }
        }
        if (!fastWinner.isNullOrBlank()) return fastWinner

        val gtxRetry = translateViaGtx(text, "auto", targetLang)
        if (!gtxRetry.isNullOrBlank() && !gtxRetry.trim().equals(text.trim(), ignoreCase = true)) return gtxRetry

        val mobileWeb = translateViaGoogleMobileWeb(text, sourceLang, targetLang)
        if (!mobileWeb.isNullOrBlank() && !mobileWeb.trim().equals(text.trim(), ignoreCase = true)) return mobileWeb

        val lingva = translateViaLingva(text, sourceLang, targetLang)
        if (!lingva.isNullOrBlank() && !lingva.trim().equals(text.trim(), ignoreCase = true)) return lingva

        return translateViaMyMemory(text, sourceLang, targetLang)
    }

    private fun translateViaGtx(text: String, sourceLang: String, targetLang: String): String? = runCatching {
        val q = URLEncoder.encode(text, "UTF-8")
        val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=$sourceLang&tl=$targetLang&dt=t&q=$q"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Android 15; Mobile) Bounze/2.9")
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
        val url = "https://translate.google.com/m?sl=$sl&tl=$targetLang&hl=en&q=$q"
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
        val sl = if (sourceLang.isBlank()) "auto" else sourceLang
        val q = URLEncoder.encode(text, "UTF-8").replace("+", "%20")
        for (host in lingvaHosts) {
            val res = runCatching {
                val url = "$host/api/v1/$sl/$targetLang/$q"
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "Bounze/2.9 (Android)")
                    .get()
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@runCatching null
                    val body = resp.body?.string() ?: return@runCatching null
                    JSONObject(body).optString("translation").trim().takeIf { it.isNotBlank() }
                }
            }.getOrNull()
            if (!res.isNullOrBlank()) return res
        }
        return null
    }

    private fun translateViaMyMemory(text: String, sourceLang: String, targetLang: String): String? = runCatching {
        val clipped = text.take(460)
        val q = URLEncoder.encode(clipped, "UTF-8")
        val pairSrc = if (sourceLang == "auto") "autodetect" else sourceLang
        val url = "https://api.mymemory.translated.net/get?q=$q&langpair=$pairSrc|$targetLang"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Bounze/2.9 (Android)")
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
                c in 0x3040..0x30FF ||
                c in 0x4E00..0x9FFF ||
                c in 0x0400..0x04FF ||
                c in 0x0370..0x03FF ||
                c in 0x1F00..0x1FFF ||
                c in 0x0530..0x058F ||
                c in 0x10A0..0x10FF ||
                c in 0x1C90..0x1CBF ||
                c in 0x2D00..0x2D2F ||
                c in 0x0E00..0x0EFF ||
                c in 0x1780..0x17FF ||
                c in 0x1000..0x109F ||
                c in 0x0600..0x06FF ||
                c in 0x0590..0x05FF ||
                c in 0x0900..0x0DFF ||
                c in 0x0F00..0x0FFF ||
                c in 0x1200..0x137F
        }
    }

    suspend fun romanizeLrc(lrcText: String): String = withContext(Dispatchers.IO) {
        if (lrcText.isBlank()) return@withContext ""
        val cacheKey = "${lrcText.hashCode()}|${lrcText.length}"
        romanizationCache[cacheKey]?.let { return@withContext it }

        val parsed = LrcParser.parse(lrcText)
        if (parsed.lines.isEmpty()) return@withContext ""

        val texts = parsed.lines.map { it.text.trim() }
        val uniqueLines = texts.filter { it.isNotBlank() }.distinct()
        val romUnique = romanizeBatchParallel(uniqueLines)
        val romMap = uniqueLines.indices.associate { i -> uniqueLines[i] to romUnique.getOrNull(i).orEmpty().trim() }

        val formatted = buildString {
            parsed.lines.forEach { line ->
                val orig = line.text.trim()
                val pron = romMap[orig].orEmpty()
                if (pron.isNotBlank() && !pron.equals(orig, ignoreCase = true)) {
                    if (parsed.isSynced) {
                        val ms = line.timestampMs.coerceAtLeast(0L)
                        val mins = ms / 60_000L
                        val secs = (ms % 60_000L) / 1000L
                        val cs = (ms % 1000L) / 10L
                        append(String.format(Locale.US, "[%02d:%02d.%02d]", mins, secs, cs))
                    }
                    append(pron)
                    append('\n')
                }
            }
        }.trim()

        if (formatted.isNotBlank()) {
            romanizationCache[cacheKey] = formatted
        }
        formatted
    }

    private suspend fun romanizeBatchParallel(lines: List<String>): List<String> = coroutineScope {
        val chunkSize = 18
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
                    } else {
                        slice.map { offlinePhoneticTransliterate(it) }
                    }
                }
            }
        }.awaitAll().flatten()
    }

    private fun romanizeViaGtx(text: String): String? = runCatching {
        val q = URLEncoder.encode(text, "UTF-8")
        val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=en&dt=rm&q=$q"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Android 15; Mobile) Bounze/2.9")
            .get()
            .build()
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
            "ου" to "ou", "αι" to "e", "ει" to "i", "οι" to "i",
            "μπ" to "b", "ντ" to "d", "γκ" to "g", "γγ" to "ng", "τσ" to "ts", "τζ" to "dz"
        )
        val cyrillicMap = mapOf(
            'а' to "a", 'ә' to "a", 'б' to "b", 'в' to "v", 'г' to "g", 'ғ' to "gh", 'ґ' to "g",
            'д' to "d", 'ђ' to "dj", 'е' to "ye", 'є' to "ye", 'ё' to "yo", 'ж' to "zh", 'з' to "z",
            'и' to "i", 'і' to "i", 'ї' to "yi", 'й' to "y", 'ј' to "j", 'к' to "k", 'қ' to "q",
            'л' to "l", 'љ' to "lj", 'м' to "m", 'н' to "n", 'ң' to "ng", 'њ' to "nj", 'о' to "o",
            'ө' to "o", 'п' to "p", 'р' to "r", 'с' to "s", 'т' to "t", 'ћ' to "c", 'у' to "u",
            'ў' to "w", 'ұ' to "u", 'ү' to "u", 'ф' to "f", 'х' to "kh", 'һ' to "h", 'ц' to "ts",
            'ч' to "ch", 'џ' to "dz", 'ш' to "sh", 'щ' to "shch", 'ъ' to "", 'ы' to "y", 'ь' to "",
            'э' to "e", 'ю' to "yu", 'я' to "ya", 'ӏ' to "'"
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
            'א' to "a", 'ב' to "b", 'ג' to "g", 'ד' to "d", 'ה' to "h", 'ו' to "v", 'ז' to "z",
            'ח' to "ch", 'ט' to "t", 'י' to "y", 'כ' to "k", 'ך' to "kh", 'ל' to "l", 'מ' to "m",
            'ם' to "m", 'נ' to "n", 'ן' to "n", 'ס' to "s", 'ע' to "a", 'פ' to "p", 'ף' to "f",
            'צ' to "ts", 'ץ' to "ts", 'ק' to "k", 'ר' to "r", 'ש' to "sh", 'ת' to "t"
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
            'ก' to "k", 'ข' to "kh", 'ค' to "kh", 'ง' to "ng", 'จ' to "ch", 'ช' to "ch",
            'ซ' to "s", 'ด' to "d", 'ต' to "t", 'ท' to "th", 'น' to "n", 'บ' to "b",
            'ป' to "p", 'ผ' to "ph", 'พ' to "ph", 'ฟ' to "f", 'ม' to "m", 'ย' to "y",
            'ร' to "r", 'ล' to "l", 'ว' to "w", 'ส' to "s", 'ห' to "h", 'อ' to "o",
            'ะ' to "a", 'า' to "aa", 'ิ' to "i", 'ี' to "ee", 'ุ' to "u", 'ู' to "oo",
            'เ' to "e", 'แ' to "ae", 'โ' to "o", 'ไ' to "ai", 'ใ' to "ai"
        )

        fun toHira(ch: Char): Char = if (ch.code in 0x30A1..0x30F6) (ch.code - 0x60).toChar() else ch
        fun normalizeGeorgian(ch: Char): Char = if (ch.code in 0x1C90..0x1CBA) (ch.code - 0x0BC0).toChar() else ch

        var changed = false
        val out = StringBuilder()
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            val lower = ch.lowercaseChar()
            val code = ch.code
            val normGeo = normalizeGeorgian(ch)

            val h0 = toHira(ch)
            if (h0 == 'っ' && i + 1 < line.length) {
                val nextRom = kanaMap[toHira(line[i + 1])]
                if (!nextRom.isNullOrEmpty() && nextRom[0].isLetter()) {
                    changed = true
                    out.append(nextRom[0])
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
                val gPair = "$lower${line[i + 1].lowercaseChar()}"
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
                kanaMap.containsKey(h0) -> { changed = true; out.append(kanaMap[h0]) }
                cyrillicMap.containsKey(lower) -> { changed = true; out.append(cyrillicMap[lower]) }
                greekMap.containsKey(lower) -> { changed = true; out.append(greekMap[lower]) }
                armenianMap.containsKey(lower) -> { changed = true; out.append(armenianMap[lower]) }
                georgianMap.containsKey(normGeo) -> { changed = true; out.append(georgianMap[normGeo]) }
                arabicMap.containsKey(ch) -> { changed = true; out.append(arabicMap[ch]) }
                hebrewMap.containsKey(ch) -> { changed = true; out.append(hebrewMap[ch]) }
                devanagariMap.containsKey(ch) -> { changed = true; out.append(devanagariMap[ch]) }
                thaiMap.containsKey(ch) -> { changed = true; out.append(thaiMap[ch]) }
                else -> out.append(ch)
            }
            i++
        }
        return if (changed) out.toString().replace(" -", " ").trim() else ""
    }
}
