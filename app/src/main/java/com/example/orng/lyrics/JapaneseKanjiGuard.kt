package com.example.orng.lyrics

import java.util.Locale

/**
 * Prevents Japanese Kanji lines from being misclassified as Chinese Hanzi.
 * Rule of truth:
 *  1. If ANY Hiragana or Katakana appears anywhere in the full song lyrics, title,
 *     artist, or album, EVERY Kanji-only line in that song is strictly Japanese ("ja").
 *  2. Even for a standalone Kanji-only line without full context, Japanese Shinjitai
 *     forms and J-pop vocabulary lock to "ja" unless strong Mandarin particles/Simplified
 *     Hanzi markers dominate.
 */
object JapaneseKanjiGuard {

    private val hiraganaRx = Regex("[\u3040-\u309F]")
    private val katakanaRx = Regex("[\u30A0-\u30FF\uFF65-\uFF9F]")
    private val cjkIdeographRx = Regex("[\u4E00-\u9FFF\u3400-\u4DBF]")

    // High-signal Japanese Shinjitai / J-pop lyric kanji rarely used identically in Mandarin lyrics
    private val japaneseKanjiHints = setOf(
        '駅', '桜', '涙', '瞳', '届', '繋', '嘘', '響', '溢', '輝', '咲', '戻', '辿',
        '僕', '君', '俺', '誰', '夢', '翼', '勇', '未', '誓', '叫', '揺', '儚', '零',
        '繋', '逢', '蒼', '碧', '眩', '呟', '囁', '願', '祈', '駆', '越', '超', '抱',
        '滲', '描', '刻', '紡', '照', '霞', '雫', '扉', '鍵', '鼓', '胸', '頬', '指',
        '夜', '朝', '空', '星', '風', '雨', '雪', '花', '光', '影', '声', '歌', '音',
        '愛', '恋', '心', '命', '魂', '道', '街', '海', '波', '炎', '氷', '嵐', '虹',
        '時', '今', '昔', '明', '昨', '永', '遠', '瞬', '間', '世', '界', '宇', '宙',
        '実', '変', '転', '伝', '観', '覚', '広', '帰', '気', '来', '国', '図', '団',
        '売', '読', '聴', '絵', '続', '終', '始', '戦', '残', '忘', '信', '守', '探'
    )

    // Strong Mandarin-only Simplified characters & grammatical particles
    private val chineseExclusiveMarkers = setOf(
        '的', '了', '们', '这', '那', '吗', '呢', '吧', '没', '说', '给', '让', '把',
        '被', '为', '与', '里', '么', '样', '个', '过', '还', '就', '都', '会', '着',
        '你', '他', '她', '它', '我', '谁', '怎', '哪', '些', '很', '太', '别', '从',
        '跟', '向', '对', '在', '是', '有', '不', '去', '到', '想', '要', '能', '可',
        '爱', '恋', '泪', '梦', '声', '听', '见', '风', '飞', '云', '电', '话', '欢',
        '乐', '颜', '色', '边', '远', '离', '别', '伤', '痛', '记', '忆', '经', '历',
        '现', '实', '时', '间', '世', '界', '永', '远', '开', '关', '门', '窗', '灯'
    )

    // Exclusively Simplified Chinese chars that do NOT exist as standard Joyo Kanji
    private val strictSimplifiedOnly = setOf(
        '们', '这', '吗', '没', '说', '给', '让', '为', '与', '么', '样', '个', '过',
        '还', '会', '着', '你', '谁', '怎', '哪', '爱', '泪', '梦', '听', '见', '风',
        '飞', '云', '电', '话', '欢', '乐', '颜', '边', '远', '离', '伤', '记', '忆',
        '经', '历', '现', '时', '间', '开', '关', '门', '灯', '写', '画', '唱', '响',
        '闪', '亮', '蓝', '绿', '红', '黄', '黑', '银', '错', '对', '难', '简', '单',
        '总', '拥', '抱', '牵', '手', '眼', '睛', '脸', '庞', '温', '暖', '阳', '光'
    )

    private val jpMetadataHints = listOf(
        "jpop", "j-pop", "jrock", "j-rock", "anime", "ost", "opening", "ending",
        "radwimps", "yoasobi", "ado", "kenshi yonezu", "official hige dandism",
        "mrs. green apple", "king gnu", "vaundy", "fujii kaze", "aimyon", "lisa",
        "aimer", "milet", "utada", "perfume", "arashi", "snowman", "sixtones",
        "niziu", "jo1", "ini", "be:first", "&team", "xg", "babymetal", "one ok rock",
        "bump of chicken", "spitz", "back number", "sekai no owari", "yorushika",
        "zutomayo", "eve", "mafumafu", "natori", "imase", "tuki", "creepy nuts",
        "chanmina", "kaze", "produce 101 japan", "me:i", "is:sue", "number_i",
        "japanese ver", "jp ver", "日本語"
    )

    fun containsKana(text: String): Boolean =
        hiraganaRx.containsMatchIn(text) || katakanaRx.containsMatchIn(text)

    fun containsCjk(text: String): Boolean =
        cjkIdeographRx.containsMatchIn(text)

    fun isJapaneseSongContext(
        fullLyrics: String = "",
        title: String = "",
        artist: String = "",
        album: String = ""
    ): Boolean {
        if (containsKana(fullLyrics) || containsKana(title) || containsKana(artist) || containsKana(album)) {
            return true
        }
        val meta = "$title $artist $album".lowercase(Locale.US)
        if (jpMetadataHints.any { meta.contains(it) }) return true

        // If fullLyrics has CJK and zero strict simplified Chinese chars, inspect particle balance
        if (fullLyrics.isNotBlank() && containsCjk(fullLyrics)) {
            val strictCnCount = fullLyrics.count { it in strictSimplifiedOnly }
            val jpShinjitaiCount = fullLyrics.count { it in japaneseKanjiHints }
            if (strictCnCount == 0 && jpShinjitaiCount >= 2) return true
        }
        return false
    }

    /**
     * Authoritative language resolver for any CJK-bearing line.
     * Returns "ja", "zh", or null if the line contains no CJK characters.
     */
    fun resolveCjkLanguage(
        line: String,
        fullLyrics: String = "",
        title: String = "",
        artist: String = "",
        album: String = ""
    ): String? {
        if (containsKana(line)) return "ja"
        if (!containsCjk(line)) return null

        // Song-level Japanese lock: a Kanji-only line inside a Japanese song is ALWAYS Kanji ("ja")
        if (isJapaneseSongContext(fullLyrics, title, artist, album)) {
            return "ja"
        }

        // Line-level disambiguation when no song context was supplied
        val strictCn = line.count { it in strictSimplifiedOnly }
        if (strictCn >= 1) return "zh"

        val cnMarkers = line.count { it in chineseExclusiveMarkers }
        val jpHints = line.count { it in japaneseKanjiHints }
        return if (cnMarkers > jpHints + 1) "zh" else "ja"
    }
}
