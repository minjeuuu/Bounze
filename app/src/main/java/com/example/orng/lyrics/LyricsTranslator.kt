package com.example.orng.lyrics

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class TranslationLanguage(val code: String, val label: String)

data class BilingualLineResult(
    val originalLine: String,
    val nativeScript: String,
    val romanization: String,
    val translation: String
)

object LyricsTranslator {

    val targetLanguages: List<TranslationLanguage> = listOf(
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
        TranslationLanguage("or", "Odia"),
        TranslationLanguage("as", "Assamese"),
        TranslationLanguage("dv", "Dhivehi"),
        TranslationLanguage("sa", "Sanskrit"),
        TranslationLanguage("kk", "Kazakh"),
        TranslationLanguage("uz", "Uzbek"),
        TranslationLanguage("ky", "Kyrgyz"),
        TranslationLanguage("tg", "Tajik"),
        TranslationLanguage("tk", "Turkmen"),
        TranslationLanguage("mn", "Mongolian"),
        TranslationLanguage("ug", "Uyghur"),
        TranslationLanguage("tt", "Tatar"),
        // Africa
        TranslationLanguage("sw", "Swahili"),
        TranslationLanguage("am", "Amharic"),
        TranslationLanguage("ti", "Tigrinya"),
        TranslationLanguage("om", "Oromo"),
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
        TranslationLanguage("ee", "Ewe"),
        TranslationLanguage("bm", "Bambara"),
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

    private val nonLatinScriptLangCodes = setOf(
        "kk", "hy", "ka", "ru", "uk", "be", "bg", "sr", "mk", "el",
        "ko", "ja", "zh-CN", "zh-TW", "ar", "fa", "hi", "th", "iw",
        "bn", "pa", "gu", "mr", "ta", "te", "kn", "ml", "si", "ne",
        "am", "ti", "ur", "ps", "ky", "tg", "mn", "km", "lo", "my",
        "dv", "ug", "tt", "yi", "or", "as"
    )

    private val inputToolsCodeMap = mapOf(
        "kk" to "kk-t-i0-und",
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
        "zh-CN" to "zh-t-i0-pinyin"
    )

    private val lingvaHosts = listOf(
        "https://lingva.ml",
        "https://lingva.lunar.icu",
        "https://translate.plausibility.cloud",
        "https://lingva.garudalinux.org"
    )

    private val translationCache = ConcurrentHashMap<String, String>()
    private val lineTranslationCache = ConcurrentHashMap<String, String>()
    private val romanizationCache = ConcurrentHashMap<String, String>()
    private val nativeScriptCache = ConcurrentHashMap<String, String>()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .callTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
            .build()
    }

    private val romanizedLangHints: List<Pair<String, List<String>>> = listOf(
        "kk" to listOf(
            "men", "sen", "biz", "zhurek", "jurek", "zhuregim", "arman", "armanym", "alem",
            "alemdi", "mahabbat", "suyemin", "suiemin", "zhuldyz", "juldyz", "aspan", "kun",
            "tun", "omir", "omirim", "bakytty", "bakyt", "zhanym", "janym", "mening", "menin",
            "sening", "senin", "bolady", "bolsyn", "kerek", "zhok", "jok", "bar", "birge",
            "alga", "zharqyn", "zharyq", "qazaq", "kazak", "ana", "bala", "dostarym", "erkin",
            "qanat", "kanat", "samga", "sagyndym", "sagynysh", "koz", "kozin", "sezim", "uly",
            "dala", "zher", "zherim", "elim", "tughan", "tugan", "zhol", "zholdar", "bary",
            "mangilik", "sulu", "korkem", "shyrqap", "an", "anim", "kui", "kuy", "qazir",
            "qalai", "qalaisyn", "rahmet", "otan", "otany", "shyn", "ashyq", "zhylu", "zhaz"
        ),
        "hy" to listOf(
            "sirt", "sirts", "ser", "sirum", "sirel", "yes", "es", "du", "menq", "menk",
            "qez", "kez", "indz", "kianq", "kyanq", "kyank", "luys", "gisher", "arev",
            "ashxarh", "ashkharh", "kam", "chem", "im", "qo", "ko", "mer", "hogi", "achqer",
            "achker", "eraz", "yeraz", "erg", "yerg", "misht", "ov", "inchu", "barev",
            "jan", "djan", "ari", "gnum", "uzum", "karot", "hayastan", "qami", "kami", "par",
            "imn", "qonn", "sirelis", "txur", "urax", "shat", "miayn", "het", "nor", "hin",
            "astgh", "lusin", "tsov", "sar", "tun", "or", "tari", "havet", "ankեղts", "kyanqs",
            "hogis", "arevս", "sirov", "chka", "ka", "vor", "bayts", "u", "ev", "yev"
        ),
        "ka" to listOf(
            "shen", "me", "chven", "guli", "guls", "siyvaruli", "miyvarxar", "miyvarhar",
            "mze", "game", "ghame", "dge", "dghe", "zghva", "varskvlavi", "roca", "rom",
            "chemi", "sheni", "tvali", "suli", "simgera", "simghera", "qari", "kari",
            "tsvim", "ocneba", "otsneba", "gza", "kvela", "yvela", "aravin", "modi", "sad",
            "rogor", "ratom", "minda", "vici", "ara", "ki", "kidev", "axla", "akhla", "dges",
            "mtvare", "ca", "tsa", "deda", "mama", "megobari", "bednieri", "sevda", "tskhovreba",
            "cxovreba", "dro", "khma", "xma", "gmerto", "ghmerto", "saqartvelo", "sakartvelo"
        ),
        "uk" to listOf(
            "kokhayu", "kohayu", "tebe", "mene", "sertse", "nich", "zavzhdy", "nikoly",
            "zori", "misto", "svitlo", "moya", "tvoya", "tut", "koly", "chomu", "dyakuyu",
            "shcho", "scho", "yak", "mriya", "mriyi", "nebo", "sonce", "sontse", "razom",
            "serce", "volya", "dusha", "pisnya", "lyubov", "zhyttya", "svit", "vse", "tilky",
            "mova", "ukrayina", "kvity", "vesna", "zima", "osin", "lito", "krayina"
        ),
        "be" to listOf(
            "kakhayu", "kahayu", "cyabe", "tsyabe", "myane", "serca", "noch", "zaysyody",
            "nikoli", "zorki", "horad", "svyatlo", "maya", "tvaya", "tut", "kali", "chamu",
            "dzyakuy", "shto", "yak", "mara", "neba", "sontsa", "razam", "dusha", "pesnya",
            "kray", "vyasna", "zima", "leta", "vosen", "zhyccyo", "svet"
        ),
        "bg" to listOf(
            "obicham", "teb", "men", "sartse", "surce", "nosht", "den", "vinagi", "nikoga",
            "zvezdi", "nebe", "svetlina", "moya", "tvoya", "tuk", "kogato", "zashto",
            "blagodarya", "kakvo", "kak", "mechta", "zhivot", "lyubov", "samo", "nyama",
            "slance", "sluntse", "more", "vyatar", "pesen", "dusha"
        ),
        "sr" to listOf(
            "volim", "tebe", "mene", "srce", "ljubav", "noc", "dan", "uvek", "nikad",
            "zvezde", "nebo", "svetlo", "moja", "tvoja", "ovde", "kada", "zasto",
            "hvala", "sta", "kako", "san", "zivot", "samo", "nema", "bez", "zajedno",
            "pesma", "dusa", "sunce", "mesec", "vetar", "kisa"
        ),
        "mk" to listOf(
            "sakam", "tebe", "mene", "srce", "ljubov", "nokj", "den", "sekogash", "nikogash",
            "zvezdi", "nebo", "svetlina", "moja", "tvoja", "tuka", "koga", "zoshto",
            "blagodaram", "shto", "kako", "son", "zhivot", "samo", "nema", "zaedno",
            "pesna", "dusha", "sonce", "mesecina"
        ),
        "ko" to listOf(
            "sarang", "saranghae", "neoreul", "naega", "neoga", "geudae", "uri", "jigeum",
            "bogo", "sipeo", "hajima", "gwaenchana", "michyeo", "yeogi", "jeogi", "haru",
            "maeum", "naneun", "neoneun", "eodiseo", "geurae", "ani", "joha", "johahae",
            "modeun", "sigan", "bam", "byeol", "kkum", "chingu", "oppa", "eonni", "yaegi",
            "neomu", "dasi", "gachi", "geunyang", "aljana", "mianhae", "gomawo", "nunmul",
            "babo", "yeojeonhi", "jinjja", "jeongmal", "norae", "sesang", "haneul", "baram"
        ),
        "ja" to listOf(
            "kimi", "boku", "watashi", "anata", "kokoro", "daisuki", "suki", "arigatou",
            "sekai", "yume", "sora", "kaze", "hikari", "zutto", "dake", "koto", "nani",
            "itsumo", "ima", "ashita", "namida", "egao", "hitori", "futari", "koe", "uta",
            "dakara", "demo", "kedo", "janai", "deshou", "yoake", "yoru", "hoshi", "koi",
            "tsuki", "taiyou", "ame", "yuki", "hana", "sakura", "mirai", "kiseki", "ai"
        ),
        "zh-CN" to listOf(
            "wo", "ni", "ta", "women", "nimen", "aini", "xiang", "shuo", "zhege",
            "nage", "meiyou", "keyi", "zenme", "weishenme", "xin", "meng", "shijian",
            "yige", "suoyi", "yinwei", "danshi", "ruguo", "ziji", "kuaile", "bu", "shi",
            "shijie", "tiankong", "xingxing", "yueliang", "taiyang", "yongyuan", "aiqing"
        ),
        "el" to listOf(
            "agapi", "kardia", "mou", "sou", "thelo", "ela", "matia", "nyxta", "nichta",
            "fos", "zoi", "mesa", "panta", "tora", "mono", "ola", "den", "tha", "einai",
            "poso", "s'agapo", "sagapo", "ksero", "xero", "psichi", "psihi", "fevgw", "fego",
            "kalokairi", "thalassa", "ilios", "feggari", "asteria", "oneiro", "tragoudi"
        ),
        "ru" to listOf(
            "lyublyu", "tebya", "menya", "serdtse", "noch", "den", "vsegda", "nikogda",
            "zvezdy", "nebo", "gorod", "svet", "tma", "moya", "tvoya", "nash", "zdes",
            "tam", "kogda", "pochemu", "spasibo", "privet", "proshchai", "bez", "chto",
            "mechta", "zhizn", "dusha", "pesnya", "solntse", "luna", "veter", "dozhd"
        ),
        "ar" to listOf(
            "habibi", "habibti", "qalbi", "albi", "ana", "enta", "enti", "bahebak", "bahibak",
            "ya", "leil", "layl", "qamar", "shams", "rohi", "rouhi", "omri", "hayati",
            "yalla", "wallah", "mish", "mesh", "kull", "dunya", "donya", "shoukran",
            "ayni", "eini", "hob", "hobb", "sama", "noor", "nour", "gharam"
        ),
        "fa" to listOf(
            "man", "to", "delam", "eshgh", "ashegh", "shab", "rooz", "khoda", "hame",
            "hich", "baraye", "ba", "bi", "cheshm", "setareh", "aseman", "baroon", "darya",
            "zendegi", "khaterat", "ghese", "taraneh", "bahar", "paeez", "khorshid", "mah"
        ),
        "hi" to listOf(
            "tum", "main", "hum", "dil", "pyar", "pyaar", "ishq", "mohabbat", "raat",
            "din", "zindagi", "sapna", "duniya", "saath", "bina", "nahi", "nahin", "kuch",
            "kyun", "kaise", "tera", "mera", "meri", "teri", "sanam", "jaan", "yaad",
            "aankhen", "khuda", "chahat", "dhadkan", "safar", "manzil", "chand", "taare"
        ),
        "th" to listOf(
            "chan", "rak", "ter", "thoe", "khun", "jai", "chai", "mai", "dai", "laeo",
            "khuen", "wan", "khit", "thueng", "yu", "kap", "kwa", "mak", "phleng", "dao",
            "fa", "fon", "lom", "saeng", "fan", "kwaam", "ruk", "naa", "kae"
        ),
        "iw" to listOf(
            "ani", "ata", "at", "ohev", "ohevet", "lev", "ahava", "laila", "yom",
            "kol", "lo", "ken", "sheli", "shelcha", "olam", "shemesh", "yareach", "kochav",
            "shir", "ruach", "shamayim", "chayim", "or", "choshech", "tamid", "achshav"
        ),
        "tl" to listOf(
            "ako", "ikaw", "mahal", "hindi", "lang", "naman", "sana", "bakit", "paano",
            "puso", "tayo", "lahat", "walang", "hanggan", "araw", "gabi", "sinta", "giliw",
            "ngayon", "bukas", "kahit", "saan", "dito", "doon", "iyon", "kailangan", "kita",
            "mutya", "tadhana", "pangarap", "bituin", "langit", "mundo", "buhay", "salamat"
        ),
        "ilo" to listOf(
            "siak", "sika", "ayat", "ayaten", "puso", "saan", "ngem", "ken", "iti",
            "rabii", "aldaw", "biag", "koma", "apay", "kasano", "amin", "awan", "ditoy",
            "diay", "ngamin", "napintas", "agsangit", "agayat", "bituen", "langit"
        ),
        "ceb" to listOf(
            "ako", "ikaw", "gugma", "kasingkasing", "dili", "unta", "ngano", "unsaon",
            "tanan", "walay", "adlaw", "gabii", "karon", "ugma", "bisan", "asa", "diri",
            "didto", "kinahanglan", "kalibutan", "bituon", "langit", "salamat", "higugma"
        ),
        "vi" to listOf(
            "anh", "em", "yeu", "thuong", "nho", "khong", "cua", "cho", "voi", "trong",
            "dem", "ngay", "trai", "tim", "doi", "nguoi", "mot", "nhung", "khi", "sao",
            "mai", "mua", "nang", "gio", "may", "troi", "giac", "mo", "hanh", "phuc"
        ),
        "id" to listOf(
            "aku", "kamu", "cinta", "hati", "tidak", "jangan", "selalu", "malam",
            "rindu", "kita", "semua", "hanya", "untuk", "dalam", "bersama", "bisa", "pernah",
            "tak", "bintang", "langit", "mimpi", "jiwa", "dunia", "waktu", "bahagia"
        ),
        "ms" to listOf(
            "aku", "awak", "kau", "cinta", "hati", "tidak", "jangan", "sentiasa", "malam",
            "rindu", "kita", "semua", "hanya", "untuk", "bersama", "boleh", "kerana", "tetapi",
            "bintang", "langit", "mimpi", "jiwa", "dunia", "masa", "bahagia"
        ),
        "es" to listOf(
            "que", "para", "con", "por", "amor", "corazon", "quiero", "tengo", "noche",
            "siempre", "nunca", "todo", "nada", "como", "cuando", "donde", "vida", "solo",
            "eres", "estoy", "contigo", "sin", "mas", "pero", "sueno", "cielo", "estrellas",
            "alma", "tiempo", "mundo", "luz", "fuego", "beso"
        ),
        "fr" to listOf(
            "je", "tu", "nous", "vous", "c'est", "coeur", "amour", "pour", "avec",
            "dans", "toujours", "jamais", "monde", "nuit", "jour", "rien", "tout", "mais",
            "suis", "veux", "pas", "plus", "sans", "reve", "etoile", "ciel", "vie", "ame"
        ),
        "pt" to listOf(
            "voce", "nao", "meu", "teu", "coracao", "saudade", "sempre", "noite",
            "tudo", "nada", "quero", "agora", "aqui", "comigo", "contigo", "sou", "esta",
            "paixao", "estrelas", "ceu", "vida", "alma", "sonho", "mundo", "tempo"
        ),
        "it" to listOf(
            "che", "non", "sono", "per", "amore", "cuore", "sempre", "notte", "tutto",
            "niente", "quando", "dove", "vita", "senza", "come", "voglio", "sei", "mio",
            "stella", "cielo", "anima", "sogno", "mondo", "tempo", "luce"
        ),
        "de" to listOf(
            "ich", "und", "nicht", "das", "ist", "dich", "mich", "liebe", "herz",
            "nacht", "immer", "wenn", "alles", "welt", "mein", "dein", "wir", "bist", "bin",
            "traum", "sterne", "himmel", "leben", "seele", "zeit", "licht"
        ),
        "nl" to listOf(
            "ik", "jij", "wij", "niet", "het", "een", "hart", "liefde", "nacht",
            "altijd", "nooit", "alles", "niets", "met", "zonder", "voor", "maar", "droom",
            "sterren", "hemel", "leven", "wereld", "tijd", "licht"
        ),
        "sv" to listOf(
            "jag", "du", "och", "inte", "det", "dig", "mig", "hjarta", "karlek",
            "natt", "dag", "alltid", "aldrig", "nar", "var", "fran", "med", "utan", "drom",
            "stjarnor", "himmel", "liv", "varld", "tid", "ljus"
        ),
        "no" to listOf(
            "jeg", "deg", "meg", "og", "ikke", "hjerte", "kjaerlighet", "natt", "alltid",
            "aldri", "nar", "hvor", "med", "uten", "som", "til", "for", "drom",
            "stjerner", "himmel", "liv", "verden", "tid", "lys"
        ),
        "da" to listOf(
            "jeg", "dig", "mig", "og", "ikke", "hjerte", "kaerlighed", "nat", "altid",
            "aldrig", "nar", "hvor", "med", "uden", "som", "til", "for", "drom",
            "stjerner", "himmel", "liv", "verden", "tid", "lys"
        ),
        "fi" to listOf(
            "mina", "sina", "rakas", "rakkaus", "sydan", "paiva", "aina", "ei", "ole",
            "kun", "jos", "mutta", "niin", "nyt", "tassa", "meidan", "kaikki", "en", "uni",
            "tahdet", "taivas", "elama", "maailma", "aika", "valo"
        ),
        "et" to listOf(
            "mina", "sina", "armastus", "suda", "oo", "paev", "alati", "mitte", "kui",
            "aga", "nii", "nuud", "siin", "meie", "koik", "ei", "ole", "tahed", "taevas"
        ),
        "is" to listOf(
            "eg", "thu", "ekki", "hjarta", "ast", "nott", "dagur", "alltaf", "aldrei",
            "allt", "ekkert", "thegar", "hvar", "med", "an", "fyrir", "en", "stjornur", "himinn"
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
            "nigdy", "wszystko", "nic", "ciebie", "mnie", "tylko", "bez", "ale", "sen",
            "gwiazdy", "niebo", "zycie", "swiat", "czas", "swiatlo"
        ),
        "cs" to listOf(
            "ja", "ty", "neni", "srdce", "laska", "noc", "den", "vzdy", "nikdy",
            "vsechno", "nic", "tebe", "mne", "jen", "bez", "ale", "kdyz", "kde",
            "hvezdy", "nebe", "zivot", "svet", "cas", "svetlo"
        ),
        "hu" to listOf(
            "en", "te", "nem", "sziv", "szerelem", "ejszaka", "nap", "mindig", "soha",
            "minden", "semmi", "amikor", "hol", "nelkul", "velem", "veled", "de", "es",
            "csillag", "eg", "elet", "vilag", "ido", "feny"
        ),
        "ro" to listOf(
            "eu", "tu", "nu", "este", "inima", "iubire", "noapte", "zi", "mereu",
            "niciodata", "tot", "nimic", "cand", "unde", "fara", "cu", "dar", "pentru",
            "stele", "cer", "viata", "lume", "timp", "lumina"
        ),
        "sq" to listOf(
            "une", "ti", "nuk", "eshte", "zemer", "dashuri", "nate", "dite", "gjithmone",
            "kurre", "gjithcka", "asgje", "kur", "ku", "pa", "me", "por", "per",
            "yje", "qiell", "jete", "bote", "kohe", "drite"
        ),
        "hr" to listOf(
            "ja", "ti", "nije", "srce", "ljubav", "noc", "dan", "uvijek", "nikad",
            "sve", "nista", "kad", "gdje", "bez", "ali", "tvoje", "moje", "volim",
            "zvijezde", "nebo", "zivot", "svijet", "vrijeme", "svjetlo"
        ),
        "tr" to listOf(
            "ben", "sen", "biz", "ask", "kalp", "gece", "gun", "her", "hic", "degil",
            "icin", "gibi", "ama", "ve", "bir", "seni", "beni", "yok", "var", "seviyorum",
            "yildiz", "gokyuzu", "hayat", "dunya", "zaman", "isik"
        ),
        "az" to listOf(
            "men", "sen", "biz", "urek", "sevgi", "gece", "gun", "her", "hec", "deyil",
            "ucun", "kimi", "amma", "ve", "bir", "seni", "meni", "yox", "var", "sevirem",
            "ulduz", "goy", "heyat", "dunya", "zaman", "isiq"
        ),
        "uz" to listOf(
            "men", "sen", "biz", "yurak", "sevgi", "kecha", "kun", "har", "hech", "emas",
            "uchun", "kabi", "lekin", "va", "bir", "seni", "meni", "yoq", "bor", "sevaman",
            "yulduz", "osmon", "hayot", "dunyo", "vaqt"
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

    fun clearCaches() {
        translationCache.clear()
        lineTranslationCache.clear()
        romanizationCache.clear()
        nativeScriptCache.clear()
    }

    fun languageLabelForCode(code: String): String =
        targetLanguages.firstOrNull { it.code.equals(code, ignoreCase = true) }?.label ?: code.uppercase(Locale.US)

    fun detectSourceLanguageHint(lrcText: String): String {
        val plain = stripTimestamps(lrcText)
        if (plain.length < 4) return "auto"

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
                        'є', 'ї', 'ґ' -> ukrainianSpecific++
                        'ў' -> belarusianSpecific++
                        'ђ', 'ћ' -> serbianSpecific++
                        'ѓ', 'ќ', 'ѕ' -> macedonianSpecific++
                        'ә', 'ғ', 'қ', 'ұ', 'һ' -> kazakhSpecific++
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
                kyrgyzSpecific >= 2 -> "ky"
                ukrainianSpecific >= 2 -> "uk"
                belarusianSpecific >= 2 -> "be"
                macedonianSpecific >= 2 -> "mk"
                serbianSpecific >= 2 -> "sr"
                else -> "ru"
            }
            thai >= 4 -> return "th"
            lao >= 4 -> return "lo"
            khmer >= 4 -> return "km"
            myanmar >= 4 -> return "my"
            arabic >= 4 -> return when {
                urduSpecific >= 2 -> "ur"
                persianSpecific >= 2 -> "fa"
                else -> "ar"
            }
            hebrew >= 4 -> return "iw"
            devanagari >= 4 -> return "hi"
            bengali >= 4 -> return "bn"
            gurmukhi >= 4 -> return "pa"
            gujarati >= 4 -> return "gu"
            oriya >= 4 -> return "or"
            tamil >= 4 -> return "ta"
            telugu >= 4 -> return "te"
            kannada >= 4 -> return "kn"
            malayalam >= 4 -> return "ml"
            sinhala >= 4 -> return "si"
            ethiopic >= 4 -> return "am"
            thaana >= 4 -> return "dv"
        }

        val words = plain.lowercase(Locale.US)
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

    fun isRomanizedNonLatinLrc(lrcText: String): Boolean {
        if (hasNonLatinScript(lrcText)) return false
        val detected = detectSourceLanguageHint(lrcText)
        return nonLatinScriptLangCodes.contains(detected)
    }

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

    /**
     * Translates a single line with full 6-engine failover and caching.
     */
    suspend fun translateSingleLine(
        line: String,
        sourceLang: String = "auto",
        targetLang: String = "en"
    ): String = withContext(Dispatchers.IO) {
        val clean = line.trim()
        if (clean.isBlank()) return@withContext ""
        val key = "$sourceLang|$targetLang|${clean.lowercase(Locale.US)}"
        lineTranslationCache[key]?.let { return@withContext it }
        val result = decodeHtmlEntities(
            translateChunkMultiEngine(clean, sourceLang, targetLang)?.lines()?.firstOrNull()?.trim().orEmpty()
        )
        if (result.isNotBlank()) {
            lineTranslationCache[key] = result
        }
        result
    }

    /**
     * Translates synced or plain LRC lyrics line-by-line while preserving exact timestamps.
     * - Deduplicates repeated chorus lines before calling the network for 3x faster speed.
     * - For romanized non-Latin lyrics (Kazakh, Armenian, Georgian, Russian, Greek, etc.):
     *   1. Restores the native script (Google Input Tools online + offline digraph fallback).
     *   2. Translates the restored native script into [targetLangCode] across 6 resilient engines.
     *   3. Separates Original Script and Translation with a NEWLINE (`\n`) so they stack cleanly
     *      on separate lines below the lyric, and never repeats romanization as a fake translation.
     */
    suspend fun translateLrc(
        lrcText: String,
        targetLangCode: String = "en"
    ): String = withContext(Dispatchers.IO) {
        if (lrcText.isBlank()) return@withContext ""
        val cacheKey = "${lrcText.hashCode()}|${lrcText.length}|$targetLangCode"
        translationCache[cacheKey]?.let { return@withContext it }

        val parsed = LrcParser.parse(lrcText)
        if (parsed.lines.isEmpty()) return@withContext ""

        val detectedSource = detectSourceLanguageHint(lrcText)
        val isRomanized = !hasNonLatinScript(lrcText) && nonLatinScriptLangCodes.contains(detectedSource)
        val texts = parsed.lines.map { it.text.trim() }

        // Deduplicate unique lines so repeated choruses only translate once
        val uniqueOriginals = texts.filter { it.isNotBlank() }.distinct()
        val nativeByUnique: Map<String, String> = if (isRomanized) {
            val restored = restoreNativeScriptParallel(uniqueOriginals, detectedSource)
            uniqueOriginals.indices.associate { i -> uniqueOriginals[i] to restored.getOrNull(i).orEmpty() }
        } else {
            emptyMap()
        }

        val sourceParam = if (detectedSource.equals(targetLangCode, ignoreCase = true)) "auto" else detectedSource
        val uniqueForTranslate = uniqueOriginals.map { orig ->
            if (isRomanized) nativeByUnique[orig]?.takeIf { it.isNotBlank() } ?: orig else orig
        }

        val translatedUnique = translateBatchParallel(
            lines = uniqueForTranslate,
            fallbackOriginalLines = uniqueOriginals,
            sourceLang = sourceParam,
            targetLang = targetLangCode
        )
        val transByUnique = uniqueOriginals.indices.associate { i ->
            uniqueOriginals[i] to decodeHtmlEntities(translatedUnique.getOrNull(i).orEmpty().trim())
        }

        if (transByUnique.values.all { it.isBlank() } && nativeByUnique.values.all { it.isBlank() }) {
            return@withContext ""
        }

        val formatted = buildString {
            parsed.lines.forEach { line ->
                val rawOrig = line.text.trim()
                val nativeScript = nativeByUnique[rawOrig].orEmpty().trim()
                val rawTrans = transByUnique[rawOrig].orEmpty().trim()
                val cleanTrans = if (isRomanized && rawTrans.equals(rawOrig, ignoreCase = true)) "" else rawTrans

                val outputLine = when {
                    isRomanized && nativeScript.isNotBlank() && cleanTrans.isNotBlank() &&
                        !cleanTrans.equals(nativeScript, ignoreCase = true) ->
                        "$nativeScript\n$cleanTrans"
                    isRomanized && nativeScript.isNotBlank() ->
                        nativeScript
                    cleanTrans.isNotBlank() ->
                        cleanTrans
                    else -> ""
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

    private suspend fun restoreNativeScriptParallel(
        lines: List<String>,
        langCode: String
    ): List<String> = coroutineScope {
        val itc = inputToolsCodeMap[langCode]
        val sem = Semaphore(4)
        lines.map { raw ->
            async(Dispatchers.IO) {
                val clean = raw.trim()
                if (clean.isBlank()) return@async ""
                val key = "$langCode|${clean.lowercase(Locale.US)}"
                nativeScriptCache[key]?.let { return@async it }

                val online = if (itc != null) {
                    sem.withPermit {
                        transliterateViaInputTools(clean, itc)
                            ?.takeIf { it.isNotBlank() && !it.equals(clean, ignoreCase = true) }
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
        val q = URLEncoder.encode(line.take(220), "UTF-8")
        val url = "https://inputtools.google.com/request?text=$q&itc=$itc&num=1&cp=0&cs=1&ie=utf-8&oe=utf-8"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Android 15; Mobile) Bounze/2.5")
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
            "kk" -> listOf(
                "shch" to "щ", "zh" to "ж", "sh" to "ш", "ch" to "ч", "kh" to "х", "gh" to "ғ",
                "ng" to "ң", "ya" to "я", "yu" to "ю", "yo" to "ё", "ts" to "ц",
                "a" to "а", "b" to "б", "v" to "в", "g" to "г", "d" to "д", "e" to "е",
                "z" to "з", "i" to "и", "y" to "ы", "k" to "к", "q" to "қ", "l" to "л",
                "m" to "м", "n" to "н", "o" to "о", "p" to "п", "r" to "р", "s" to "с",
                "t" to "т", "u" to "у", "f" to "ф", "h" to "һ", "j" to "ж"
            )
            "hy" -> listOf(
                "sh" to "շ", "ch" to "չ", "zh" to "ժ", "kh" to "խ", "gh" to "ղ", "ts" to "ց",
                "dz" to "ձ", "ye" to "ե", "ev" to "և", "dj" to "ջ",
                "a" to "ա", "b" to "բ", "g" to "գ", "d" to "դ", "e" to "ե", "z" to "զ",
                "i" to "ի", "l" to "լ", "k" to "կ", "h" to "հ", "m" to "մ", "y" to "յ",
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
                "th" to "θ", "ch" to "χ", "ps" to "ψ", "ks" to "ξ", "ou" to "ου",
                "a" to "α", "b" to "β", "v" to "β", "g" to "γ", "d" to "δ", "e" to "ε",
                "z" to "ζ", "i" to "ι", "k" to "κ", "l" to "λ", "m" to "μ", "n" to "ν",
                "x" to "ξ", "o" to "ο", "p" to "π", "r" to "ρ", "s" to "σ", "t" to "τ",
                "y" to "υ", "u" to "ου", "f" to "φ"
            )
            "ja" -> listOf(
                "shi" to "し", "chi" to "ち", "tsu" to "つ", "sha" to "しゃ", "shu" to "しゅ", "sho" to "しょ",
                "cha" to "ちゃ", "chu" to "ちゅ", "cho" to "ちょ", "kya" to "きゃ", "kyu" to "きゅ", "kyo" to "きょ",
                "ka" to "か", "ki" to "き", "ku" to "く", "ke" to "け", "ko" to "こ",
                "ga" to "が", "gi" to "ぎ", "gu" to "ぐ", "ge" to "げ", "go" to "ご",
                "sa" to "さ", "su" to "す", "se" to "せ", "so" to "そ",
                "za" to "ざ", "ji" to "じ", "zu" to "ず", "ze" to "ぜ", "zo" to "ぞ",
                "ta" to "た", "te" to "て", "to" to "と", "da" to "だ", "de" to "で", "do" to "ど",
                "na" to "な", "ni" to "に", "nu" to "ぬ", "ne" to "ね", "no" to "の",
                "ha" to "は", "hi" to "ひ", "fu" to "ふ", "he" to "へ", "ho" to "ほ",
                "ba" to "ば", "bi" to "び", "bu" to "ぶ", "be" to "べ", "bo" to "ぼ",
                "pa" to "ぱ", "pi" to "ぴ", "pu" to "ぷ", "pe" to "ぺ", "po" to "ぽ",
                "ma" to "ま", "mi" to "み", "mu" to "む", "me" to "め", "mo" to "も",
                "ya" to "や", "yu" to "ゆ", "yo" to "よ",
                "ra" to "ら", "ri" to "り", "ru" to "る", "re" to "れ", "ro" to "ろ",
                "wa" to "わ", "wo" to "を", "n" to "ん",
                "a" to "あ", "i" to "い", "u" to "う", "e" to "え", "o" to "お"
            )
            else -> return ""
        }

        val lower = line.lowercase(Locale.US)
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
        val chunkSize = 12
        val sem = Semaphore(4)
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

    private fun translateSliceAligned(
        slice: List<String>,
        origSlice: List<String>,
        sourceLang: String,
        targetLang: String
    ): List<String> {
        if (slice.isEmpty()) return emptyList()
        val joined = slice.joinToString("\n")
        var translatedChunk = translateChunkMultiEngine(joined, sourceLang, targetLang)

        if (translatedChunk.isNullOrBlank() || translatedChunk.trim().equals(joined.trim(), ignoreCase = true)) {
            val origJoined = origSlice.joinToString("\n")
            translatedChunk = translateChunkMultiEngine(origJoined, "auto", targetLang)
        }

        val split = translatedChunk?.split('\n')?.map { it.trim() }.orEmpty()
        if (split.size == slice.size) {
            return split
        }

        if (slice.size > 1) {
            val mid = slice.size / 2
            val left = translateSliceAligned(slice.subList(0, mid), origSlice.subList(0, mid), sourceLang, targetLang)
            val right = translateSliceAligned(slice.subList(mid, slice.size), origSlice.subList(mid, origSlice.size), sourceLang, targetLang)
            return left + right
        }

        val single = translateChunkMultiEngine(slice[0], sourceLang, targetLang)
            ?: translateChunkMultiEngine(origSlice[0], "auto", targetLang)
        return listOf(single?.lines()?.firstOrNull()?.trim().orEmpty())
    }

    /**
     * 6-Engine Resilient Translation Chain:
     * 1. Google GTX (explicit source)
     * 2. Google GTX (auto-detect)
     * 3. Google Clients5 Extension API
     * 4. Google Translate Mobile Web HTML
     * 5. Lingva Multi-Host Failover
     * 6. MyMemory Translation API
     */
    private fun translateChunkMultiEngine(text: String, sourceLang: String, targetLang: String): String? {
        if (text.isBlank()) return null

        val gtx = translateViaGtx(text, sourceLang, targetLang)
        if (!gtx.isNullOrBlank() && !gtx.trim().equals(text.trim(), ignoreCase = true)) return gtx

        val gtxAuto = if (sourceLang != "auto") translateViaGtx(text, "auto", targetLang) else null
        if (!gtxAuto.isNullOrBlank() && !gtxAuto.trim().equals(text.trim(), ignoreCase = true)) return gtxAuto

        val clients5 = translateViaClients5(text, sourceLang, targetLang)
        if (!clients5.isNullOrBlank() && !clients5.trim().equals(text.trim(), ignoreCase = true)) return clients5

        val mobileWeb = translateViaGoogleMobileWeb(text, sourceLang, targetLang)
        if (!mobileWeb.isNullOrBlank() && !mobileWeb.trim().equals(text.trim(), ignoreCase = true)) return mobileWeb

        val lingva = translateViaLingva(text, sourceLang, targetLang)
        if (!lingva.isNullOrBlank() && !lingva.trim().equals(text.trim(), ignoreCase = true)) return lingva

        val myMem = translateViaMyMemory(text, sourceLang, targetLang)
        if (!myMem.isNullOrBlank()) return myMem

        return gtx ?: gtxAuto ?: clients5 ?: mobileWeb ?: lingva
    }

    private fun translateViaGtx(text: String, sourceLang: String, targetLang: String): String? = runCatching {
        val q = URLEncoder.encode(text, "UTF-8")
        val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=$sourceLang&tl=$targetLang&dt=t&q=$q"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Android 15; Mobile) Bounze/2.5")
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
            val first = root.opt(0)
            when (first) {
                is String -> first.trim().takeIf { it.isNotBlank() }
                is JSONArray -> first.optString(0)?.trim()?.takeIf { it.isNotBlank() }
                else -> null
            }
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
                    .header("User-Agent", "Bounze/2.5 (Android)")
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
            .header("User-Agent", "Bounze/2.5 (Android)")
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
                c in 0x2D00..0x2D2F ||
                c in 0x0E00..0x0EFF ||
                c in 0x1780..0x17FF ||
                c in 0x1000..0x109F ||
                c in 0x0600..0x06FF ||
                c in 0x0590..0x05FF ||
                c in 0x0900..0x0DFF ||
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
        val chunkSize = 14
        val sem = Semaphore(4)
        val chunks = (0 until lines.size step chunkSize).map { start ->
            start to (start + chunkSize).coerceAtMost(lines.size)
        }
        chunks.map { (start, end) ->
            async(Dispatchers.IO) {
                sem.withPermit {
                    val slice = lines.subList(start, end)
                    val joined = slice.joinToString("\n")
                    val online = romanizeViaGtx(joined)
                    if (!online.isNullOrBlank()) {
                        val split = online.split('\n')
                        slice.indices.map { i ->
                            val candidate = split.getOrNull(i)?.trim().orEmpty()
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
            .header("User-Agent", "Mozilla/5.0 (Android 15; Mobile) Bounze/2.5")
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
     * Comprehensive offline phonetic transliterator supporting:
     * Hangul (Revised Romanization), Hiragana & Katakana (Hepburn with digraphs & sokuon っ),
     * Cyrillic (Russian, Kazakh, Ukrainian, Serbian, Bulgarian, Belarusian, Macedonian),
     * Modern Greek (with digraphs ου/αι/ει/οι/μπ/ντ/γκ), Armenian, Georgian,
     * Arabic / Persian / Urdu, Hebrew, Devanagari, Bengali, Tamil, and Thai.
     */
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
            'э' to "e", 'ю' to "yu", 'я' to "ya"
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

        var changed = false
        val out = StringBuilder()
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            val lower = ch.lowercaseChar()
            val code = ch.code

            // Japanese digraphs & sokuon (っ)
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
                georgianMap.containsKey(ch) -> { changed = true; out.append(georgianMap[ch]) }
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
