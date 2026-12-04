#!/usr/bin/env bash
set -euo pipefail

# 1. Remove any stray LyricTranslatorProEngine.kt files
echo "[1/4] Removing LyricTranslatorProEngine.kt..."
find . -type f -name "LyricTranslatorProEngine.kt" -print -delete || true

# 2. Locate LyricsTranslator.kt
TARGET_FILE="${1:-$(find . -type f -name "LyricsTranslator.kt" | head -n 1)}"
if [[ -z "${TARGET_FILE}" || ! -f "${TARGET_FILE}" ]]; then
  echo "ERROR: Could not find LyricsTranslator.kt. Pass its path: bash patch_lyrics_translator.sh path/to/LyricsTranslator.kt"
  exit 1
fi

echo "[2/4] Backing up ${TARGET_FILE} -> ${TARGET_FILE}.bak"
cp "${TARGET_FILE}" "${TARGET_FILE}.bak"
BEFORE_LINES=$(wc -l < "${TARGET_FILE}")

# 3. Apply surgical in-place upgrades to LyricsTranslator.kt
echo "[3/4] Injecting phonotactic, contextual script restoration, phonological & lexicon upgrades into ${TARGET_FILE}..."
python3 - "${TARGET_FILE}" << 'PYEOF'
import sys

path = sys.argv[1]
with open(path, "r", encoding="utf-8") as f:
    src = f.read()

if "object ContextualScriptRestorer" in src:
    print("LyricsTranslator.kt already contains these upgrades. Restoring from .bak first if re-applying.")
    sys.exit(0)

# -------------------------------------------------------------------------
# BLOCK 1: New Engines & Analytics Models (inserted before object LyricsTranslator)
# -------------------------------------------------------------------------
anchor_lyrics_obj = "object LyricsTranslator {"
assert anchor_lyrics_obj in src, "Anchor 'object LyricsTranslator {' not found"

new_engines_block = r'''data class SongLanguageProfile(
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
        "ja" to mapOf("kim" to 5, "imi" to 4, "bok" to 5, "oku" to 5, "wat" to 4, "ata" to 3, "tas" to 4, "ash" to 4, "shi" to 4, "ana" to 3, "nat" to 3, "kok" to 4, "oko" to 4, "kor" to 4, "oro" to 4, "dai" to 4, "ais" to 4, "isu" to 4, "suk" to 4, "uki" to 4, "ari" to 3, "rig" to 4, "iga" to 4, "gat" to 4, "ato" to 4, "tou" to 4, "sek" to 4, "eka" to 4, "kai" to 4, "yum" to 5, "ume" to 4, "sor" to 4, "ora" to 3, "kaz" to 4, "aze" to 4, "hik" to 4, "ika" to 4, "kar" to 3, "zut" to 5, "tto" to 4, "dak" to 4, "ake" to 3, "kot" to 4, "oto" to 3, "its" to 4, "tsu" to 5, "umo" to 4, "nam" to 3, "ami" to 3, "mid" to 4, "ida" to 3, "ega" to 4, "gao" to 4),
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
    private val finals = arrayOf("", "k", "k", "k", "n", "n", "n", "t", "l", "l", "l", "l", "l", "l", "l", "l", "m", "p", "p", "t", "t", "ng", "t", "t", "k", "t", "p", "t")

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
        'क़' to "q", 'ख़' to "kh", 'ग़' to "gh", 'ज़' to "z", 'फ़' to "f", 'ड़' to "r", 'ढ़' to "rh",
        // Bengali
        'ক' to "k", 'খ' to "kh", 'গ' to "g", 'ঘ' to "gh", 'চ' to "ch", 'ছ' to "chh", 'জ' to "j", 'ঝ' to "jh",
        'ট' to "t", 'ঠ' to "th", 'ড' to "d", 'ঢ' to "dh", 'ত' to "t", 'থ' to "th", 'দ' to "d", 'ধ' to "dh", 'ন' to "n",
        'প' to "p", 'ফ' to "ph", 'ব' to "b", 'ভ' to "bh", 'ম' to "m", 'য' to "j", 'র' to "r", 'ল' to "l",
        'শ' to "sh", 'ষ' to "sh", 'স' to "s", 'হ' to "h", 'য়' to "y",
        // Gurmukhi
        'ਕ' to "k", 'ਖ' to "kh", 'ਗ' to "g", 'ਘ' to "gh", 'ਚ' to "ch", 'ਛ' to "chh", 'ਜ' to "j", 'ਝ' to "jh",
        'ਟ' to "t", 'ਠ' to "th", 'ਡ' to "d", 'ਢ' to "dh", 'ਤ' to "t", 'ਥ' to "th", 'ਦ' to "d", 'ਧ' to "dh", 'ਨ' to "n",
        'ਪ' to "p", 'ਫ' to "ph", 'ਬ' to "b", 'ਭ' to "bh", 'ਮ' to "m", 'ਯ' to "y", 'ਰ' to "r", 'ਲ' to "l", 'ਵ' to "v",
        'ਸ਼' to "sh", 'ਸ' to "s", 'ਹ' to "h",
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
        'അ' to "a", 'ആ' to "aa", 'ഇ' to "i", 'ഈ' to "ee", 'ഉ' to "u", 'ഊ' to "oo", 'എ' to "e", 'ഏ' to "ae", 'ഐ' to "ai", 'ഒ' to "o", 'ഓ' to "oo", 'ഔ' to "au"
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
        'ാ' to "aa", 'ി' to "i", 'ീ' to "ee", 'ു' to "u", 'ൂ' to "oo", 'െ' to "e", 'േ' to "ae", 'ൈ' to "ai", 'ൊ' to "o", 'ോ' to "oo", 'ൌ' to "au"
    )

    private val viramas: Set<Char> = setOf('्', '্', '੍', '્', '୍', '்', '్', '್', '്', '්')
    private val nasals: Set<Char> = setOf('ं', 'ँ', 'ং', 'ঁ', 'ਂ', 'ੰ', 'ં', 'ం', 'ಂ', 'ം')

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

'''

src = src.replace(anchor_lyrics_obj, new_engines_block + anchor_lyrics_obj, 1)

# -------------------------------------------------------------------------
# BLOCK 2: Enhance MorphologicalLanguageScorer with PhonotacticNgramScorer
# -------------------------------------------------------------------------
anchor_morph = """        return score
    }
}

/**
 * Translation Quality & Hallucination Validator:"""
assert anchor_morph in src, "Anchor MorphologicalLanguageScorer end not found"

replacement_morph = """        return score + PhonotacticNgramScorer.scoreNgrams(lang, rawTokens, normTokens)
    }
}

/**
 * Translation Quality & Hallucination Validator:"""
src = src.replace(anchor_morph, replacement_morph, 1)

# -------------------------------------------------------------------------
# BLOCK 3: Upgrade toBaybayin with authentic Tagalog 'mga' / 'ng' / 'ay' rules
# -------------------------------------------------------------------------
anchor_baybayin = """        val lower = normalizeApostrophesAndQuotes(line).lowercase(Locale.US)
        val out = StringBuilder()"""
assert anchor_baybayin in src, "Anchor toBaybayin not found"

replacement_baybayin = """        val lower = normalizeApostrophesAndQuotes(line)
            .lowercase(Locale.US)
            .replace(Regex("\\bmga\\b"), "manga")
            .replace(Regex("\\bng\\b"), "nang")
        val out = StringBuilder()"""
src = src.replace(anchor_baybayin, replacement_baybayin, 1)

# -------------------------------------------------------------------------
# BLOCK 4: Add chorusTranslationCache + LyricIdiomMemory in translateSingleLine
# -------------------------------------------------------------------------
anchor_cache = """    private val lineTranslationCache = BoundedLruCache<String, String>(3000)"""
assert anchor_cache in src, "Anchor lineTranslationCache not found"

replacement_cache = """    private val lineTranslationCache = BoundedLruCache<String, String>(3000)
    private val chorusTranslationCache = BoundedLruCache<String, String>(1200)"""
src = src.replace(anchor_cache, replacement_cache, 1)

anchor_single = """        val polyglot = resolvePolyglotLineSegments(clean, effectiveTarget)"""
assert anchor_single in src, "Anchor translateSingleLine polyglot not found"

replacement_single = """        LyricIdiomMemory.lookupIdiom(clean, effectiveTarget)?.let { return@withContext it }
        val chorusKey = "$effectiveTarget|${LyricIdiomMemory.normalizeChorusKey(clean)}"
        chorusTranslationCache[chorusKey]?.let { return@withContext it }
        val polyglot = resolvePolyglotLineSegments(clean, effectiveTarget)"""
src = src.replace(anchor_single, replacement_single, 1)

anchor_single_save = """        if (result.isNotBlank()) {
            lineTranslationCache[key] = result
        }"""
assert anchor_single_save in src, "Anchor lineTranslationCache save not found"

replacement_single_save = """        if (result.isNotBlank()) {
            lineTranslationCache[key] = result
            chorusTranslationCache[chorusKey] = result
        }"""
src = src.replace(anchor_single_save, replacement_single_save, 1)

# -------------------------------------------------------------------------
# BLOCK 5: Upgrade restoreNativeScriptParallel & offlineReverseTransliterate
# -------------------------------------------------------------------------
anchor_restore = """                val online = if (itc != null) {
                    sem.withPermit {
                        withTimeoutOrNull(2600L) {
                            transliterateViaInputTools(inputToolsQuery, itc)
                        }?.takeIf { it.isNotBlank() && hasNonLatinScript(it) }
                    }
                } else null

                val restored = decodeHtmlEntities(online ?: offlineReverseTransliterate(clean, langCode))"""
assert anchor_restore in src, "Anchor restoreNativeScriptParallel not found"

replacement_restore = """                val localContextual = ContextualScriptRestorer.restore(clean, langCode)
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
                )"""
src = src.replace(anchor_restore, replacement_restore, 1)

anchor_rev_fn = """    private fun offlineReverseTransliterate(line: String, langCode: String): String {"""
assert anchor_rev_fn in src, "Anchor offlineReverseTransliterate not found"

replacement_rev_fn = """    private fun offlineReverseTransliterate(line: String, langCode: String): String {
        val contextual = ContextualScriptRestorer.restore(line, langCode)
        if (contextual.isNotBlank() && hasNonLatinScript(contextual)) return contextual"""
src = src.replace(anchor_rev_fn, replacement_rev_fn, 1)

# -------------------------------------------------------------------------
# BLOCK 6: Upgrade offlinePhoneticTransliterate with Korean Liaison,
#          South Asian Abugida Engine & Extended Katakana Digraphs
# -------------------------------------------------------------------------
anchor_phonetic_loop = """        var changed = false
        val out = StringBuilder()
        var i = 0
        while (i < line.length) {"""
assert anchor_phonetic_loop in src, "Anchor offlinePhoneticTransliterate loop not found"

replacement_phonetic_loop = """        val extendedKatakana = mapOf(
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

            if (line[i].code in 0x0900..0x0D7F) {
                val start = i
                while (i < line.length && line[i].code in 0x0900..0x0D7F) {
                    i++
                }
                val indicRun = line.substring(start, i)
                changed = true
                out.append(SouthAsianAbugidaEngine.transliterate(indicRun))
                continue
            }"""
src = src.replace(anchor_phonetic_loop, replacement_phonetic_loop, 1)

# -------------------------------------------------------------------------
# BLOCK 7: Add Song Analytics, Display Formatting & Prefetch Helpers at end
# -------------------------------------------------------------------------
assert src.rstrip().endswith("}"), "File does not end with closing brace '}'"

analytics_helpers = r'''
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
'''

idx_last_brace = src.rfind("}")
src = src[:idx_last_brace] + analytics_helpers

with open(path, "w", encoding="utf-8") as f:
    f.write(src)

print("Successfully upgraded LyricsTranslator.kt!")
PYEOF

# 4. Verify brace balance and report line count
AFTER_LINES=$(wc -l < "${TARGET_FILE}")
OPEN_BRACES=$(grep -o '{' "${TARGET_FILE}" | wc -l)
CLOSE_BRACES=$(grep -o '}' "${TARGET_FILE}" | wc -l)

echo "[4/4] Verification:"
echo "  Lines before : ${BEFORE_LINES}"
echo "  Lines after  : ${AFTER_LINES}"
echo "  Open braces  : ${OPEN_BRACES}"
echo "  Close braces : ${CLOSE_BRACES}"

if [[ "${OPEN_BRACES}" -ne "${CLOSE_BRACES}" ]]; then
  echo "WARNING: Brace count mismatch! Restoring backup..."
  cp "${TARGET_FILE}.bak" "${TARGET_FILE}"
  exit 1
fi

echo "Done! All upgrades applied directly inside ${TARGET_FILE} with zero extra files."
