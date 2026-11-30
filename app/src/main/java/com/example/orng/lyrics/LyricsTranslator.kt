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
        // Global & Major
        TranslationLanguage("en", "English"),
        TranslationLanguage("es", "Spanish"),
        TranslationLanguage("fr", "French"),
        TranslationLanguage("pt", "Portuguese"),
        TranslationLanguage("de", "German"),
        TranslationLanguage("it", "Italian"),
        TranslationLanguage("ko", "Korean"),
        TranslationLanguage("ja", "Japanese"),
        TranslationLanguage("zh-CN", "Chinese (Simplified)"),
        TranslationLanguage("zh-TW", "Chinese (Traditional)"),
        TranslationLanguage("ru", "Russian"),
        TranslationLanguage("ar", "Arabic"),
        TranslationLanguage("hi", "Hindi"),
        // Philippines & Southeast Asia
        TranslationLanguage("tl", "Filipino / Tagalog"),
        TranslationLanguage("ilo", "Ilocano"),
        TranslationLanguage("ceb", "Cebuano"),
        TranslationLanguage("th", "Thai"),
        TranslationLanguage("vi", "Vietnamese"),
        TranslationLanguage("id", "Indonesian"),
        TranslationLanguage("ms", "Malay"),
        TranslationLanguage("jv", "Javanese"),
        TranslationLanguage("su", "Sundanese"),
        TranslationLanguage("km", "Khmer"),
        TranslationLanguage("lo", "Lao"),
        TranslationLanguage("my", "Burmese"),
        TranslationLanguage("hmn", "Hmong"),
        // Caucasus, Balkans & Eastern Europe
        TranslationLanguage("el", "Greek"),
        TranslationLanguage("hy", "Armenian"),
        TranslationLanguage("ka", "Georgian"),
        TranslationLanguage("az", "Azerbaijani"),
        TranslationLanguage("tr", "Turkish"),
        TranslationLanguage("uk", "Ukrainian"),
        TranslationLanguage("be", "Belarusian"),
        TranslationLanguage("pl", "Polish"),
        TranslationLanguage("cs", "Czech"),
        TranslationLanguage("sk", "Slovak"),
        TranslationLanguage("hu", "Hungarian"),
        TranslationLanguage("ro", "Romanian"),
        TranslationLanguage("bg", "Bulgarian"),
        TranslationLanguage("sr", "Serbian"),
        TranslationLanguage("hr", "Croatian"),
        TranslationLanguage("bs", "Bosnian"),
        TranslationLanguage("sl", "Slovenian"),
        TranslationLanguage("mk", "Macedonian"),
        TranslationLanguage("sq", "Albanian"),
        TranslationLanguage("et", "Estonian"),
        TranslationLanguage("lv", "Latvian"),
        TranslationLanguage("lt", "Lithuanian"),
        // Nordic, Celtic & Regional European
        TranslationLanguage("sv", "Swedish"),
        TranslationLanguage("no", "Norwegian"),
        TranslationLanguage("da", "Danish"),
        TranslationLanguage("fi", "Finnish"),
        TranslationLanguage("is", "Icelandic"),
        TranslationLanguage("nl", "Dutch"),
        TranslationLanguage("fy", "Frisian"),
        TranslationLanguage("lb", "Luxembourgish"),
        TranslationLanguage("ga", "Irish"),
        TranslationLanguage("gd", "Scottish Gaelic"),
        TranslationLanguage("cy", "Welsh"),
        TranslationLanguage("eu", "Basque"),
        TranslationLanguage("ca", "Catalan"),
        TranslationLanguage("gl", "Galician"),
        TranslationLanguage("co", "Corsican"),
        TranslationLanguage("mt", "Maltese"),
        TranslationLanguage("la", "Latin"),
        TranslationLanguage("eo", "Esperanto"),
        // Middle East, Central & South Asia
        TranslationLanguage("iw", "Hebrew"),
        TranslationLanguage("fa", "Persian"),
        TranslationLanguage("ku", "Kurdish (Kurmanji)"),
        TranslationLanguage("ckb", "Kurdish (Sorani)"),
        TranslationLanguage("ps", "Pashto"),
        TranslationLanguage("ur", "Urdu"),
        TranslationLanguage("bn", "Bengali"),
        TranslationLanguage("pa", "Punjabi"),
        TranslationLanguage("gu", "Gujarati"),
        TranslationLanguage("mr", "Marathi"),
        TranslationLanguage("ta", "Tamil"),
        TranslationLanguage("te", "Telugu"),
        TranslationLanguage("kn", "Kannada"),
        TranslationLanguage("ml", "Malayalam"),
        TranslationLanguage("si", "Sinhala"),
        TranslationLanguage("ne", "Nepali"),
        TranslationLanguage("dv", "Dhivehi"),
        TranslationLanguage("sa", "Sanskrit"),
        TranslationLanguage("kk", "Kazakh"),
        TranslationLanguage("uz", "Uzbek"),
        TranslationLanguage("ky", "Kyrgyz"),
        TranslationLanguage("tg", "Tajik"),
        TranslationLanguage("tk", "Turkmen"),
        TranslationLanguage("mn", "Mongolian"),
        TranslationLanguage("ug", "Uyghur"),
        // Africa
        TranslationLanguage("sw", "Swahili"),
        TranslationLanguage("am", "Amharic"),
        TranslationLanguage("ti", "Tigrinya"),
        TranslationLanguage("so", "Somali"),
        TranslationLanguage("ha", "Hausa"),
        TranslationLanguage("yo", "Yoruba"),
        TranslationLanguage("ig", "Igbo"),
        TranslationLanguage("zu", "Zulu"),
        TranslationLanguage("xh", "Xhosa"),
        TranslationLanguage("af", "Afrikaans"),
        TranslationLanguage("mg", "Malagasy"),
        TranslationLanguage("rw", "Kinyarwanda"),
        TranslationLanguage("sn", "Shona"),
        TranslationLanguage("st", "Sesotho"),
        TranslationLanguage("ny", "Chichewa"),
        TranslationLanguage("lg", "Luganda"),
        TranslationLanguage("ln", "Lingala"),
        TranslationLanguage("tw", "Twi"),
        // Americas & Pacific
        TranslationLanguage("ht", "Haitian Creole"),
        TranslationLanguage("qu", "Quechua"),
        TranslationLanguage("gn", "Guarani"),
        TranslationLanguage("ay", "Aymara"),
        TranslationLanguage("mi", "Maori"),
        TranslationLanguage("sm", "Samoan"),
        TranslationLanguage("haw", "Hawaiian"),
        TranslationLanguage("yi", "Yiddish")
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
     * High-signal vocabulary hints for 45+ romanized & Latin-script languages
     * (including romanized non-Latin scripts like Greeklish, Arabizi, Finglish, Hinglish,
     * Romanized Armenian/Georgian/Russian/Korean/Japanese/Chinese/Thai, plus regional languages).
     */
    private val romanizedLangHints: List<Pair<String, List<String>>> = listOf(
        "ko" to listOf(
            "sarang", "saranghae", "neoreul", "naega", "neoga", "geudae", "uri", "jigeum",
            "bogo", "sipeo", "hajima", "gwaenchana", "michyeo", "yeogi", "jeogi", "haru",
            "maeum", "naneun", "neoneun", "eodiseo", "geurae", "ani", "joha", "johahae",
            "modeun", "sigan", "bam", "byeol", "kkum", "chingu", "oppa", "eonni", "yaegi",
            "neomu", "dasi", "gachi", "geunyang", "aljana", "mianhae", "gomawo", "nunmul"
        ),
        "ja" to listOf(
            "kimi", "boku", "watashi", "anata", "kokoro", "daisuki", "suki", "arigatou",
            "sekai", "yume", "sora", "kaze", "hikari", "zutto", "dake", "koto", "nani",
            "itsumo", "ima", "ashita", "namida", "egao", "hitori", "futari", "koe", "uta",
            "dakara", "demo", "kedo", "janai", "deshou", "yoake", "yoru", "hoshi", "koi", "tsuki"
        ),
        "zh-CN" to listOf(
            "wo", "ni", "ta", "women", "nimen", "aini", "xiang", "shuo", "zhege",
            "nage", "meiyou", "keyi", "zenme", "weishenme", "xin", "meng", "shijian",
            "yige", "suoyi", "yinwei", "danshi", "ruguo", "ziji", "kuaile", "bu", "shi", "shijie"
        ),
        "el" to listOf(
            "agapi", "kardia", "mou", "sou", "thelo", "ela", "matia", "nyxta", "nichta",
            "fos", "zoi", "mesa", "panta", "tora", "mono", "ola", "den", "tha", "einai",
            "poso", "s'agapo", "sagapo", "ksero", "xero", "psichi", "psihi", "fevgw", "fego", "kalokairi"
        ),
        "hy" to listOf(
            "sirt", "sirts", "ser", "sirum", "yes", "du", "menq", "qez", "indz", "kianq",
            "kyanq", "luys", "gisher", "arev", "ashxarh", "kam", "chem", "im", "qo", "mer",
            "hogi", "achqer", "eraz", "erg", "mish", "misht", "ov", "inchu"
        ),
        "ka" to listOf(
            "shen", "me", "chven", "guli", "siyvaruli", "miyvarxar", "mze", "game", "dge",
            "zghva", "varskvlavi", "roca", "rom", "chemi", "sheni", "tvali", "suli",
            "simgera", "qari", "tsvim", "ocneba", "gza", "kvela", "aravin"
        ),
        "ru" to listOf(
            "lyublyu", "tebya", "menya", "serdtse", "noch", "den", "vsegda", "nikogda",
            "zvezdy", "nebo", "gorod", "svet", "tma", "moya", "tvoya", "nash", "zdes",
            "tam", "kogda", "pochemu", "spasibo", "privet", "proshchai", "bez", "chto"
        ),
        "uk" to listOf(
            "kokhayu", "tebe", "mene", "sertse", "nich", "zavzhdy", "nikoly", "zori",
            "misto", "svitlo", "moya", "tvoya", "tut", "koly", "chomu", "dyakuyu", "shcho", "yak"
        ),
        "ar" to listOf(
            "habibi", "habibti", "qalbi", "albi", "ana", "enta", "enti", "bahebak", "bahibak",
            "ya", "leil", "layl", "qamar", "shams", "rohi", "rouhi", "omri", "hayati",
            "yalla", "wallah", "mish", "mesh", "kull", "dunya", "donya", "shoukran"
        ),
        "fa" to listOf(
            "man", "to", "delam", "eshgh", "ashegh", "shab", "rooz", "khoda", "hame",
            "hich", "baraye", "ba", "bi", "cheshm", "setareh", "aseman", "baroon", "darya", "zendegi"
        ),
        "hi" to listOf(
            "tum", "main", "hum", "dil", "pyar", "pyaar", "ishq", "mohabbat", "raat",
            "din", "zindagi", "sapna", "duniya", "saath", "bina", "nahi", "nahin", "kuch",
            "kyun", "kaise", "tera", "mera", "meri", "teri", "sanam", "jaan", "yaad"
        ),
        "th" to listOf(
            "chan", "rak", "ter", "thoe", "khun", "jai", "chai", "mai", "dai", "laeo",
            "khuen", "wan", "khit", "thueng", "yu", "kap", "kwa", "mak", "phleng", "dao", "fa"
        ),
        "iw" to listOf(
            "ani", "ata", "at", "ohev", "ohevet", "lev", "ahava", "laila", "yom",
            "kol", "lo", "ken", "sheli", "shelcha", "olam", "shemesh", "yareach", "kochav", "shir"
        ),
        "tl" to listOf(
            "ako", "ikaw", "mahal", "hindi", "lang", "naman", "sana", "bakit", "paano",
            "puso", "tayo", "lahat", "walang", "hanggan", "araw", "gabi", "sinta", "giliw",
            "ngayon", "bukas", "kahit", "saan", "dito", "doon", "iyon", "kailangan", "kita", "mutya"
        ),
        "ilo" to listOf(
            "siak", "sika", "ayat", "ayaten", "puso", "saan", "ngem", "ken", "iti",
            "rabii", "aldaw", "biag", "koma", "apay", "kasano", "amin", "awan", "ditoy", "diay", "ngamin"
        ),
        "ceb" to listOf(
            "ako", "ikaw", "gugma", "kasingkasing", "dili", "unta", "ngano", "unsaon",
            "tanan", "walay", "adlaw", "gabii", "karon", "ugma", "bisan", "asa", "diri", "didto", "kinahanglan"
        ),
        "vi" to listOf(
            "anh", "em", "yeu", "thuong", "nho", "khong", "cua", "cho", "voi", "trong",
            "dem", "ngay", "trai", "tim", "doi", "nguoi", "mot", "nhung", "khi", "sao", "mai"
        ),
        "id" to listOf(
            "aku", "kamu", "cinta", "hati", "tidak", "jangan", "selalu", "malam",
            "rindu", "kita", "semua", "hanya", "untuk", "dalam", "bersama", "bisa", "pernah", "tak"
        ),
        "ms" to listOf(
            "aku", "awak", "kau", "cinta", "hati", "tidak", "jangan", "sentiasa", "malam",
            "rindu", "kita", "semua", "hanya", "untuk", "bersama", "boleh", "kerana", "tetapi"
        ),
        "es" to listOf(
            "que", "para", "con", "por", "amor", "corazon", "quiero", "tengo", "noche",
            "siempre", "nunca", "todo", "nada", "como", "cuando", "donde", "vida", "solo",
            "eres", "estoy", "contigo", "sin", "mas", "pero", "sueno", "cielo"
        ),
        "fr" to listOf(
            "je", "tu", "nous", "vous", "c'est", "coeur", "amour", "pour", "avec",
            "dans", "toujours", "jamais", "monde", "nuit", "jour", "rien", "tout", "mais",
            "suis", "veux", "pas", "plus", "sans", "reve", "etoile"
        ),
        "pt" to listOf(
            "voce", "nao", "meu", "teu", "coracao", "saudade", "sempre", "noite",
            "tudo", "nada", "quero", "agora", "aqui", "comigo", "contigo", "sou", "esta", "paixao"
        ),
        "it" to listOf(
            "che", "non", "sono", "per", "amore", "cuore", "sempre", "notte", "tutto",
            "niente", "quando", "dove", "vita", "senza", "come", "voglio", "sei", "mio", "stella"
        ),
        "de" to listOf(
            "ich", "und", "nicht", "das", "ist", "dich", "mich", "liebe", "herz",
            "nacht", "immer", "wenn", "alles", "welt", "mein", "dein", "wir", "bist", "bin", "traum"
        ),
        "nl" to listOf(
            "ik", "jij", "wij", "niet", "het", "een", "hart", "liefde", "nacht",
            "altijd", "nooit", "alles", "niets", "met", "zonder", "voor", "maar", "droom"
        ),
        "sv" to listOf(
            "jag", "du", "och", "inte", "det", "dig", "mig", "hjarta", "karlek",
            "natt", "dag", "alltid", "aldrig", "nar", "var", "fran", "med", "utan", "drom"
        ),
        "no" to listOf(
            "jeg", "deg", "meg", "og", "ikke", "hjerte", "kjaerlighet", "natt", "alltid",
            "aldri", "nar", "hvor", "med", "uten", "som", "til", "for", "drom"
        ),
        "da" to listOf(
            "jeg", "dig", "mig", "og", "ikke", "hjerte", "kaerlighed", "nat", "altid",
            "aldrig", "nar", "hvor", "med", "uden", "som", "til", "for", "drom"
        ),
        "fi" to listOf(
            "mina", "sina", "rakas", "rakkaus", "sydan", "paiva", "aina", "ei", "ole",
            "kun", "jos", "mutta", "niin", "nyt", "tassa", "meidan", "kaikki", "en", "uni"
        ),
        "et" to listOf(
            "mina", "sina", "armastus", "suda", "oo", "paev", "alati", "mitte", "kui",
            "aga", "nii", "nuud", "siin", "meie", "koik", "ei", "ole"
        ),
        "is" to listOf(
            "eg", "thu", "ekki", "hjarta", "ast", "nott", "dagur", "alltaf", "aldrei",
            "allt", "ekkert", "thegar", "hvar", "med", "an", "fyrir", "en"
        ),
        "ga" to listOf(
            "ta", "me", "tu", "gra", "croi", "oiche", "la", "agus", "ach",
            "gan", "leis", "bhfuil", "agam", "agat", "mise", "tusa", "fein", "is"
        ),
        "cy" to listOf(
            "fi", "ti", "ni", "cariad", "calon", "nos", "dydd", "bob", "amser",
            "dim", "byth", "pan", "ble", "gyda", "heb", "ond", "ac", "yn"
        ),
        "eu" to listOf(
            "ni", "zu", "gu", "maite", "bihotz", "gau", "egun", "beti", "inoiz",
            "ez", "eta", "baina", "gabe", "rekin", "non", "noiz", "dena", "ezer"
        ),
        "ca" to listOf(
            "jo", "tu", "amb", "sense", "cor", "estimar", "nit", "dia", "sempre",
            "mai", "tot", "res", "quan", "on", "pero", "perque", "meu", "teu"
        ),
        "mt" to listOf(
            "jien", "int", "qalb", "imhabba", "lejl", "jum", "dejjem", "qatt", "kollox",
            "xejn", "meta", "fejn", "minghajr", "ma", "imma", "ghax", "tieghek", "tieghi"
        ),
        "pl" to listOf(
            "ja", "ty", "nie", "jest", "serce", "milosc", "noc", "dzien", "zawsze",
            "nigdy", "wszystko", "nic", "ciebie", "mnie", "tylko", "bez", "ale", "sen"
        ),
        "cs" to listOf(
            "ja", "ty", "neni", "srdce", "laska", "noc", "den", "vzdy", "nikdy",
            "vsechno", "nic", "tebe", "mne", "jen", "bez", "ale", "kdyz", "kde"
        ),
        "hu" to listOf(
            "en", "te", "nem", "sziv", "szerelem", "ejszaka", "nap", "mindig", "soha",
            "minden", "semmi", "amikor", "hol", "nelkul", "velem", "veled", "de", "es"
        ),
        "ro" to listOf(
            "eu", "tu", "nu", "este", "inima", "iubire", "noapte", "zi", "mereu",
            "niciodata", "tot", "nimic", "cand", "unde", "fara", "cu", "dar", "pentru"
        ),
        "sq" to listOf(
            "une", "ti", "nuk", "eshte", "zemer", "dashuri", "nate", "dite", "gjithmone",
            "kurre", "gjithcka", "asgje", "kur", "ku", "pa", "me", "por", "per"
        ),
        "hr" to listOf(
            "ja", "ti", "nije", "srce", "ljubav", "noc", "dan", "uvijek", "nikad",
            "sve", "nista", "kad", "gdje", "bez", "ali", "tvoje", "moje", "volim"
        ),
        "tr" to listOf(
            "ben", "sen", "biz", "ask", "kalp", "gece", "gun", "her", "hic", "degil",
            "icin", "gibi", "ama", "ve", "bir", "seni", "beni", "yok", "var", "seviyorum"
        ),
        "az" to listOf(
            "men", "sen", "biz", "urek", "sevgi", "gece", "gun", "her", "hec", "deyil",
            "ucun", "kimi", "amma", "ve", "bir", "seni", "meni", "yox", "var", "sevirem"
        ),
        "sw" to listOf(
            "mimi", "wewe", "sisi", "moyo", "upendo", "usiku", "siku", "daima", "kamwe",
            "yote", "hakuna", "lini", "wapi", "bila", "na", "lakini", "kwa", "nakupenda"
        ),
        "yo" to listOf(
            "emi", "iwo", "awa", "okan", "ife", "oru", "ojo", "gbogbo", "ko", "si",
            "ati", "sugbon", "fun", "pelu", "ni", "mo", "fe", "re"
        ),
        "zu" to listOf(
            "mina", "wena", "thina", "inhliziyo", "uthando", "ubusuku", "usuku", "njalo",
            "konke", "lutho", "nini", "kuphi", "ngaphandle", "futhi", "kodwa", "ngiyakuthanda"
        ),
        "af" to listOf(
            "ek", "jy", "ons", "nie", "hart", "liefde", "nag", "dag", "altyd",
            "nooit", "alles", "niks", "wanneer", "waar", "sonder", "met", "maar", "vir"
        )
    )

    /**
     * Detects the source language of LRC lyrics across 23 Unicode scripts AND 45+ romanized/Latin languages.
     * Returns a Google Translate language code (e.g. "el", "hy", "ka", "ko", "ilo", "tl") or "auto".
     */
    fun detectSourceLanguageHint(lrcText: String): String {
        val plain = stripTimestamps(lrcText)
        if (plain.length < 6) return "auto"

        var hangul = 0
        var kana = 0
        var cjk = 0
        var greek = 0
        var armenian = 0
        var georgian = 0
        var cyrillic = 0
        var ukrainianSpecific = 0
        var serbianSpecific = 0
        var kazakhSpecific = 0
        var thai = 0
        var lao = 0
        var khmer = 0
        var myanmar = 0
        var arabic = 0
        var persianSpecific = 0
        var hebrew = 0
        var devanagari = 0
        var bengali = 0
        var tamil = 0
        var telugu = 0
        var kannada = 0
        var malayalam = 0
        var gurmukhi = 0
        var gujarati = 0
        var sinhala = 0
        var ethiopic = 0
        var thaana = 0

        for (ch in plain) {
            val c = ch.code
            when {
                c in 0xAC00..0xD7AF -> hangul++
                c in 0x3040..0x30FF -> kana++
                c in 0x4E00..0x9FFF -> cjk++
                c in 0x0370..0x03FF || c in 0x1F00..0x1FFF -> greek++
                c in 0x0530..0x058F -> armenian++
                c in 0x10A0..0x10FF || c in 0x2D00..0x2D2F -> georgian++
                c in 0x0400..0x04FF -> {
                    cyrillic++
                    when (ch.lowercaseChar()) {
                        'є', 'і', 'ї', 'ґ' -> ukrainianSpecific++
                        'ђ', 'ј', 'љ', 'њ', 'ћ', 'џ' -> serbianSpecific++
                        'ә', 'ғ', 'қ', 'ң', 'ө', 'ұ', 'ү', 'һ' -> kazakhSpecific++
                    }
                }
                c in 0x0E00..0x0E7F -> thai++
                c in 0x0E80..0x0EFF -> lao++
                c in 0x1780..0x17FF -> khmer++
                c in 0x1000..0x109F -> myanmar++
                c in 0x0600..0x06FF -> {
                    arabic++
                    if (ch in setOf('پ', 'چ', 'ژ', 'گ', 'ی', 'ک')) persianSpecific++
                }
                c in 0x0590..0x05FF -> hebrew++
                c in 0x0900..0x097F -> devanagari++
                c in 0x0980..0x09FF -> bengali++
                c in 0x0A00..0x0A7F -> gurmukhi++
                c in 0x0A80..0x0AFF -> gujarati++
                c in 0x0B80..0x0BFF -> tamil++
                c in 0x0C00..0x0C7F -> telugu++
                c in 0x0C80..0x0CFF -> kannada++
                c in 0x0D00..0x0D7F -> malayalam++
                c in 0x0D80..0x0DFF -> sinhala++
                c in 0x1200..0x137F -> ethiopic++
                c in 0x0780..0x07BF -> thaana++
            }
        }

        when {
            hangul >= 3 -> return "ko"
            kana >= 3 -> return "ja"
            cjk >= 4 -> return "zh-CN"
            greek >= 3 -> return "el"
            armenian >= 3 -> return "hy"
            georgian >= 3 -> return "ka"
            cyrillic >= 4 -> return when {
                kazakhSpecific >= 2 -> "kk"
                ukrainianSpecific >= 2 -> "uk"
                serbianSpecific >= 2 -> "sr"
                else -> "ru"
            }
            thai >= 4 -> return "th"
            lao >= 4 -> return "lo"
            khmer >= 4 -> return "km"
            myanmar >= 4 -> return "my"
            arabic >= 4 -> return if (persianSpecific >= 2) "fa" else "ar"
            hebrew >= 4 -> return "iw"
            devanagari >= 4 -> return "hi"
            bengali >= 4 -> return "bn"
            gurmukhi >= 4 -> return "pa"
            gujarati >= 4 -> return "gu"
            tamil >= 4 -> return "ta"
            telugu >= 4 -> return "te"
            kannada >= 4 -> return "kn"
            malayalam >= 4 -> return "ml"
            sinhala >= 4 -> return "si"
            ethiopic >= 4 -> return "am"
            thaana >= 4 -> return "dv"
        }

        val words = plain.lowercase()
            .replace(Regex("[^a-zà-öø-ÿ'\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 2 }
        if (words.isEmpty()) return "auto"
        val wordSet = words.toSet()

        var bestLang = "auto"
        var bestScore = 0
        for ((lang, hints) in romanizedLangHints) {
            val hits = hints.count { hint -> wordSet.contains(hint) }
            if (hits > bestScore) {
                bestScore = hits
                bestLang = lang
            }
        }
        return if (bestScore >= 2) bestLang else "auto"
    }

    /**
     * Returns true if the lyrics appear to be non-English (any native script OR romanized language).
     */
    fun looksNonEnglish(lrcText: String): Boolean {
        val plain = stripTimestamps(lrcText)
        if (plain.length < 8) return false
        val nonAscii = plain.count { it.code > 127 }
        if (nonAscii >= 4 || nonAscii.toFloat() / plain.length > 0.03f) return true
        return detectSourceLanguageHint(lrcText) != "auto"
    }

    private fun stripTimestamps(lrc: String): String =
        lrc.lines()
            .map { it.replace(Regex("\\[[^\\]]*]"), "").replace(Regex("<[^>]*>"), "").trim() }
            .filter { it.isNotBlank() }
            .joinToString("\n")

    /**
     * Translates synced or plain LRC lyrics line-by-line while preserving original timestamps.
     * Automatically detects source language (including Greek, Armenian, Georgian, and romanized LRC).
     */
    suspend fun translateLrc(
        lrcText: String,
        targetLangCode: String = "en"
    ): String = withContext(Dispatchers.IO) {
        if (lrcText.isBlank()) return@withContext ""
        val parsed = LrcParser.parse(lrcText)
        if (parsed.lines.isEmpty()) return@withContext ""

        val detectedSource = detectSourceLanguageHint(lrcText)
        val sourceParam = if (detectedSource.equals(targetLangCode, ignoreCase = true)) "auto" else detectedSource

        val texts = parsed.lines.map { it.text.trim() }
        val translatedLines = translateBatch(texts, sourceParam, targetLangCode)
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

    private fun translateBatch(lines: List<String>, sourceLang: String, targetLang: String): List<String> {
        val result = MutableList(lines.size) { "" }
        val chunkSize = 18
        var offset = 0
        while (offset < lines.size) {
            val end = (offset + chunkSize).coerceAtMost(lines.size)
            val slice = lines.subList(offset, end)
            val joined = slice.joinToString("\n")
            val translatedChunk = translateViaGtx(joined, sourceLang, targetLang)
                ?: (if (sourceLang != "auto") translateViaGtx(joined, "auto", targetLang) else null)
                ?: translateViaMyMemory(joined, sourceLang, targetLang)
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

    private fun translateViaGtx(text: String, sourceLang: String, targetLang: String): String? = runCatching {
        val q = URLEncoder.encode(text, "UTF-8")
        val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=$sourceLang&tl=$targetLang&dt=t&q=$q"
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
     * Checks whether the lyrics contain any non-Latin script that benefits from phonetic romanization.
     */
    fun hasNonLatinScript(lrcText: String): Boolean {
        val plain = stripTimestamps(lrcText)
        return plain.any { ch ->
            val c = ch.code
            c in 0xAC00..0xD7AF || // Hangul
                c in 0x3040..0x30FF || // Hiragana & Katakana
                c in 0x4E00..0x9FFF || // CJK
                c in 0x0400..0x04FF || // Cyrillic
                c in 0x0370..0x03FF || // Greek
                c in 0x1F00..0x1FFF || // Greek Extended
                c in 0x0530..0x058F || // Armenian
                c in 0x10A0..0x10FF || // Georgian
                c in 0x2D00..0x2D2F || // Georgian Supplement
                c in 0x0E00..0x0EFF || // Thai & Lao
                c in 0x1780..0x17FF || // Khmer
                c in 0x1000..0x109F || // Myanmar
                c in 0x0600..0x06FF || // Arabic & Persian
                c in 0x0590..0x05FF || // Hebrew
                c in 0x0900..0x0DFF || // Indic (Devanagari, Bengali, Tamil, Telugu, etc.)
                c in 0x1200..0x137F    // Ethiopic (Amharic, Tigrinya)
        }
    }

    /**
     * Generates sing-along phonetic pronunciation (romanization) line-by-line while preserving
     * LRC timestamps, with online Google Translate `dt=rm` and offline phonetic transliteration fallback.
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
     * Offline phonetic transliterator supporting Korean Hangul, Japanese Kana,
     * Cyrillic (Russian/Ukrainian/Serbian/Kazakh), Greek, Armenian, Georgian,
     * Arabic/Persian, Hebrew, and Devanagari.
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
            'а' to "a", 'ә' to "a", 'б' to "b", 'в' to "v", 'г' to "g", 'ғ' to "gh", 'ґ' to "g",
            'д' to "d", 'ђ' to "dj", 'е' to "ye", 'є' to "ye", 'ё' to "yo", 'ж' to "zh", 'з' to "z",
            'и' to "i", 'і' to "i", 'ї' to "yi", 'й' to "y", 'ј' to "j", 'к' to "k", 'қ' to "q",
            'л' to "l", 'љ' to "lj", 'м' to "m", 'н' to "n", 'ң' to "ng", 'њ' to "nj", 'о' to "o",
            'ө' to "o", 'п' to "p", 'р' to "r", 'с' to "s", 'т' to "t", 'ћ' to "c", 'у' to "u",
            'ұ' to "u", 'ү' to "u", 'ф' to "f", 'х' to "kh", 'һ' to "h", 'ц' to "ts", 'ч' to "ch",
            'џ' to "dz", 'ш' to "sh", 'щ' to "shch", 'ъ' to "", 'ы' to "y", 'ь' to "", 'э' to "e",
            'ю' to "yu", 'я' to "ya"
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
            'و' to "w", 'ي' to "y", 'ی' to "y", 'ى' to "a"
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

        var changed = false
        val out = StringBuilder()
        for (i in line.indices) {
            val ch = line[i]
            val lower = ch.lowercaseChar()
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
                cyrillicMap.containsKey(lower) -> {
                    changed = true
                    out.append(cyrillicMap[lower])
                }
                greekMap.containsKey(lower) -> {
                    changed = true
                    out.append(greekMap[lower])
                }
                armenianMap.containsKey(lower) -> {
                    changed = true
                    out.append(armenianMap[lower])
                }
                georgianMap.containsKey(ch) -> {
                    changed = true
                    out.append(georgianMap[ch])
                }
                arabicMap.containsKey(ch) -> {
                    changed = true
                    out.append(arabicMap[ch])
                }
                hebrewMap.containsKey(ch) -> {
                    changed = true
                    out.append(hebrewMap[ch])
                }
                devanagariMap.containsKey(ch) -> {
                    changed = true
                    out.append(devanagariMap[ch])
                }
                else -> out.append(ch)
            }
        }
        return if (changed) out.toString().replace(" -", " ").trim() else ""
    }

    private fun translateViaMyMemory(text: String, sourceLang: String, targetLang: String): String? = runCatching {
        val clipped = text.take(460)
        val q = URLEncoder.encode(clipped, "UTF-8")
        val pairSrc = if (sourceLang == "auto") "autodetect" else sourceLang
        val url = "https://api.mymemory.translated.net/get?q=$q&langpair=$pairSrc|$targetLang"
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
