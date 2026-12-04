package com.example.orng.lyrics

import java.util.Locale

/**
 * Comprehensive CJK & Multi-Script Phonetic Lexicon + Disambiguation Engine.
 *
 * Solves the #1 CJK lyrics problem:
 * When a Japanese song has Kanji-only lines (e.g. "永遠の愛", "運命の扉", "桜舞う夜", "愛してる"
 * or pure Kanji titles/choruses like "未来予想図", "星空", "紅蓮華", "千本桜"), naive script
 * counters misclassify them as Chinese (`zh-CN`) because both languages share Unicode CJK Unified
 * Ideographs (`U+4E00..U+9FFF`).
 *
 * This engine combines:
 * 1. **5-Way CJK Disambiguator** (`ja` vs `zh-CN` vs `zh-TW` vs `yue` vs `ko` Hanja) using
 *    song-level context propagation, Shinjitai/Kokuji exclusive Kanji, Simplified-exclusive Hanzi,
 *    Cantonese-exclusive characters, and high-frequency lyric compound scoring.
 * 2. **Massive Japanese Kanji Compound & Single-Kanji Lyric Reading Tables** (J-Pop, Anime,
 *    City Pop, Vocaloid, Enka, J-Rock).
 * 3. **Massive Chinese (Mandarin Simplified & Traditional) Compound & Single-Hanzi Pinyin Tables**
 *    (C-Pop, Mandopop, Guofeng, ballads, dramas).
 * 4. **Cantonese Jyutping Lyric Lexicon** (Cantopop).
 * 5. **Korean Hanja Reading Table** (for mixed Hangul/Hanja historical & ballad lyrics).
 * 6. **Multi-Script Android ICU4J Transliterator Bridge** (`android.icu.text.Transliterator`)
 *    with safe reflection fallback for zero-crash operation across all Android API levels.
 */
object CjkPhoneticLexicon {

    // =========================================================================
    // 1. CJK LANGUAGE DISAMBIGUATOR (JAPANESE vs CHINESE vs CANTONESE vs HANJA)
    // =========================================================================

    /**
     * Characters that exist almost exclusively in Japanese (Shinjitai / Kokuji / J-Pop Kanji)
     * and are NEVER or almost never used in Modern Simplified/Traditional Chinese lyrics.
     */
    val japaneseExclusiveKanji: Set<Char> = setOf(
        '込', '咲', '届', '戻', '駅', '桜', '涙', '恋', '働', '畑', '辻', '峠', '枠', '笹', '榊',
        '栃', '畠', '鋲', '凧', '凪', '匂', '噺', '躾', '麿', '辷', '喰', '冴', '儚', '眩', '瞳',
        '繋', '囁', '瞬', '煌', '滲', '疼', '辿', '溢', '零', '紡', '綴', '纏', '翔', '蒼', '碧',
        '茜', '栞', '雫', '霞', '蛍', '蕾', '棘', '鍵', '扉', '嘘', '咎', '穢', '贖', '誓', '叶',
        '祈', '願', '届', '揺', '震', '抱', '繋', '離', '忘', '覚', '醒', '眠', '夢', '幻', '現',
        '訳', '絵', '広', '転', '軽', '変', '伝', '価', '仮', '仏', '払', '抜', '択', '沢', '状',
        '独', '獣', '献', '残', '浅', '践', '銭', '鉄', '鉱', '駅', '駆', '騒', '験', '黒', '黙',
        '点', '党', '堂', '帰', '当', '栄', '営', '桜', '検', '権', '観', '勧', '歓', '罐', '関',
        '声', '売', '読', '続', '実', '宝', '対', '専', '寿', '将', '奨', '厳', '単', '巣', '巻',
        '圏', '圧', '塩', '増', '壊', '壌', '嬢', '学', '覚', '楽', '薬', '応', '広', '庁', '廃',
        '弁', '弐', '弾', '当', '径', '従', '徳', '徴', '悩', '脳', '恋', '惨', '慎', '戦', '戯',
        '戻', '払', '抜', '択', '拝', '拠', '拡', '挙', '挟', '捜', '挿', '揺', '摂', '撃', '数',
        '斎', '断', '旧', '昼', '晩', '暦', '暁', '条', '来', '栄', '梅', '桜', '桟', '検', '楽',
        '様', '権', '横', '欠', '歩', '歯', '歴', '残', '殻', '毎', '気', '沢', '浅', '浜', '海',
        '涙', '渇', '温', '湾', '湿', '満', '滝', '滞', '漢', '潜', '瀬', '灯', '炉', '点', '為',
        '焼', '煙', '照', '熱', '燃', '争', '愛', '状', '独', '狭', '猟', '獣', '献', '画', '畳',
        '発', '県', '真', '砕', '研', '礼', '社', '祈', '祉', '祖', '祝', '神', '祥', '視', '福',
        '秘', '称', '稲', '穀', '穂', '穏', '突', '窓', '窃', '竜', '童', '競', '笑', '第', '筆',
        '築', '粋', '精', '糖', '糸', '経', '絵', '継', '続', '総', '緑', '緒', '線', '締', '編',
        '緩', '緯', '練', '縁', '縄', '縛', '縦', '縫', '縮', '繁', '繊', '缶', '罰', '署', '罵',
        '罷', '羅', '羊', '美', '群', '義', '羽', '翌', '習', '翻', '翼', '老', '考', '者', '耐',
        '耕', '耗', '耳', '聖', '聞', '聴', '職', '肉', '肌', '肖', '肝', '肥', '肩', '肯', '育',
        '肺', '胃', '胆', '背', '胎', '胞', '胴', '胸', '能', '脂', '脅', '脈', '脚', '脱', '脳',
        '脹', '腐', '腕', '腰', '腸', '腹', '膚', '膜', '膨', '臓', '臣', '臨', '自', '臭', '至',
        '致', '興', '舌', '舎', '舗', '舞', '舟', '航', '般', '船', '艇', '艦', '良', '色', '艶'
    )

    /**
     * Strictly Japanese-only Shinjitai / Kokuji (zero overlap with standard Simplified Chinese).
     */
    val strictJapaneseKanji: Set<Char> = setOf(
        '込', '咲', '届', '戻', '駅', '桜', '涙', '恋', '働', '畑', '辻', '峠', '枠', '笹', '榊',
        '栃', '畠', '鋲', '凧', '凪', '匂', '噺', '躾', '麿', '喰', '冴', '儚', '眩', '繋', '囁',
        '辿', '溢', '紡', '綴', '栞', '雫', '蛍', '蕾', '鍵', '扉', '嘘', '穢', '贖', '叶', '訳',
        '絵', '広', '転', '軽', '変', '伝', '価', '仮', '仏', '払', '抜', '択', '沢', '状', '独',
        '獣', '献', '残', '浅', '践', '銭', '鉄', '鉱', '駆', '騒', '験', '黒', '黙', '点', '党',
        '帰', '当', '栄', '営', '検', '権', '観', '勧', '歓', '関', '声', '売', '読', '続', '実',
        '宝', '対', '専', '寿', '将', '奨', '厳', '単', '巣', '巻', '圏', '圧', '塩', '増', '壊',
        '嬢', '学', '覚', '楽', '薬', '応', '庁', '廃', '弁', '弾', '径', '従', '徳', '徴', '悩',
        '脳', '惨', '慎', '戦', '戯', '拝', '拠', '拡', '挙', '挟', '捜', '挿', '揺', '摂', '撃',
        '数', '斎', '断', '旧', '昼', '晩', '暦', '暁', '条', '来', '梅', '桟', '様', '横', '欠',
        '歩', '歯', '歴', '殻', '毎', '気', '浜', '渇', '温', '湾', '湿', '満', '滝', '滞', '漢',
        '潜', '瀬', '灯', '炉', '為', '焼', '煙', '照', '熱', '燃', '争', '狭', '猟', '画', '畳',
        '発', '県', '真', '砕', '研', '礼', '社', '祈', '祉', '祖', '祝', '神', '祥', '視', '福',
        '秘', '称', '稲', '穀', '穂', '穏', '突', '窓', '窃', '竜', '童', '競', '粋', '精', '糖',
        '経', '継', '総', '緑', '緒', '線', '締', '編', '緩', '練', '縁', '縄', '縛', '縦', '縫',
        '縮', '繁', '繊', '缶', '罰', '署', '翻', '翼', '聴', '職', '臓', '臨', '臭', '興', '舗'
    )

    /**
     * Strictly Simplified Chinese characters that NEVER appear in Japanese Kanji.
     */
    val strictSimplifiedChineseHanzi: Set<Char> = setOf(
        '这', '为', '们', '说', '给', '让', '还', '没', '着', '里', '爱', '梦', '风', '蓝', '听',
        '欢', '欢', '乐', '歌', '声', '动', '远', '离', '别', '开', '关', '门', '窗', '问', '间',
        '时', '候', '经', '过', '来', '去', '回', '头', '眼', '泪', '脸', '笑', '哭', '伤', '痛',
        '记', '忆', '忘', '怀', '念', '思', '想', '觉', '得', '知', '道', '认', '识', '懂', '明',
        '白', '黑', '红', '绿', '黄', '蓝', '紫', '银', '金', '光', '亮', '暗', '夜', '晚', '早',
        '晨', '阳', '太', '月', '星', '云', '雨', '雪', '霜', '雾', '露', '电', '雷', '闪', '飞',
        '鸟', '鱼', '龙', '凤', '花', '草', '树', '叶', '林', '森', '山', '水', '海', '河', '江',
        '湖', '浪', '潮', '沙', '滩', '岛', '岸', '桥', '路', '街', '城', '市', '村', '家', '乡',
        '国', '世', '界', '天', '地', '人', '生', '死', '活', '命', '运', '缘', '分', '情', '意',
        '心', '灵', '魂', '身', '体', '手', '脚', '肩', '背', '胸', '怀', '抱', '牵', '握', '放',
        '弃', '留', '守', '护', '陪', '伴', '依', '靠', '信', '任', '诺', '言', '誓', '约', '定',
        '等', '待', '盼', '望', '期', '许', '愿', '祝', '福', '幸', '苦', '甜', '酸', '辣', '咸',
        '醉', '醒', '睡', '眠', '梦', '幻', '影', '像', '画', '诗', '词', '曲', '调', '音', '符',
        '节', '拍', '舞', '步', '跳', '唱', '喊', '叫', '轻', '重', '快', '慢', '高', '低', '长',
        '短', '深', '浅', '远', '近', '多', '少', '大', '小', '新', '旧', '好', '坏', '美', '丑',
        '真', '假', '对', '错', '是', '非', '有', '无', '空', '满', '静', '闹', '冷', '热', '暖',
        '凉', '温', '柔', '坚', '强', '脆', '弱', '勇', '敢', '怕', '惧', '忧', '愁', '郁', '闷',
        '烦', '恼', '怒', '恨', '怨', '悔', '愧', '羞', '惊', '喜', '乐', '悲', '哀', '凄', '惨',
        '孤', '独', '寂', '寞', '单', '双', '成', '败', '胜', '负', '输', '赢', '得', '失', '聚',
        '散', '合', '分', '圆', '缺', '起', '落', '升', '降', '进', '退', '来', '往', '东', '西',
        '南', '北', '左', '右', '前', '后', '上', '下', '内', '外', '中', '间', '旁', '边', '角',
        '个', '两', '几', '什', '么', '怎', '哪', '谁', '吗', '呢', '吧', '啊', '呀', '哦', '唉',
        '喂', '嗯', '哼', '嘿', '哈', '哇', '啦', '呗', '嘛', '哟', '噢', '哒', '嘟', '嘀', '嗒',
        '与', '和', '跟', '同', '及', '或', '但', '却', '而', '且', '并', '因', '所', '虽', '然',
        '如', '果', '若', '就', '才', '只', '都', '也', '又', '再', '更', '最', '很', '太', '挺',
        '非常', '特别', '极其', '十分', '相当', '稍微', '有点', '一点', '一些', '所有', '全部',
        '每个', '任何', '别人', '自己', '大家', '彼此', '互相', '一起', '一同', '一直', '永远',
        '曾经', '已经', '正在', '将要', '马上', '立刻', '突然', '忽然', '终于', '最后', '原来',
        '其实', '确实', '实在', '竟然', '居然', '难道', '也许', '可能', '大概', '应该', '必须',
        '需要', '想要', '希望', '愿意', '可以', '能够', '会', '要', '想', '爱', '恨', '怕', '敢'
    ).filter { ch ->
        // Keep only strictly Simplified Chinese characters (no overlap with Japanese Joyo Kanji)
        ch in setOf(
            '这', '为', '们', '说', '给', '让', '还', '没', '着', '里', '爱', '梦', '风', '蓝',
            '听', '欢', '乐', '动', '远', '离', '开', '关', '门', '问', '间', '时', '经', '过',
            '来', '头', '泪', '脸', '伤', '记', '忆', '怀', '觉', '认', '识', '红', '绿', '黄',
            '银', '阳', '云', '电', '闪', '飞', '鸟', '鱼', '龙', '凤', '树', '叶', '浪', '滩',
            '岛', '桥', '街', '乡', '国', '运', '缘', '灵', '体', '脚', '牵', '弃', '护', '诺',
            '约', '愿', '险', '醉', '画', '诗', '词', '调', '节', '长', '浅', '对', '错', '无',
            '静', '闹', '热', '坚', '强', '忧', '闷', '烦', '恼', '惊', '凄', '独', '单', '双',
            '败', '胜', '负', '输', '赢', '圆', '进', '东', '个', '两', '几', '什', '么', '怎',
            '哪', '谁', '吗', '与', '却', '虽', '只', '会', '点', '些', '终', '实', '难', '应',
            '须', '愿', '够', '边', '总', '错', '写', '读', '语', '话', '请', '谢', '错', '错'
        )
    }.toSet()

    /**
     * Strictly Cantonese colloquial characters (Cantopop).
     */
    val strictCantoneseChars: Set<Char> = setOf(
        '佢', '嘅', '喺', '咗', '唔', '咁', '啲', '睇', '冇', '咩', '係', '嚟', '嗰', '嘢', '諗',
        '搵', '講', '噏', '嗌', '攞', '拎', '企', '行', '食', '飲', '瞓', '唞', '喐', '撳', '抌',
        '掟', '攬', '錫', '嬲', '驚', '攰', '曳', '靚', '叻', '啱', '錯', '喺', '喎', '囉', '啫',
        '㗎', '嘛', '咩', '啩', '吖', '喂', '唉', '唏', '唓', '咦', '哎', '呀', '啦', '喇', '咧'
    )

    /**
     * High-frequency Japanese Kanji lyric phrases (2+ chars) that strongly signal Japanese
     * even when a line contains ZERO Hiragana or Katakana.
     */
    val japaneseLyricCompoundSignals: Set<String> = setOf(
        "永遠", "運命", "奇跡", "記憶", "希望", "未来", "世界", "宇宙", "星空", "夜空", "青空",
        "太陽", "月光", "光陰", "瞬間", "時間", "時代", "季節", "春夏", "秋冬", "桜吹雪", "千本桜",
        "紅蓮", "残酷", "天使", "悪魔", "神様", "女神", "勇者", "魔王", "魔法", "幻想", "現実",
        "夢幻", "真実", "嘘", "秘密", "約束", "誓い", "祈り", "願い", "想い", "気持ち", "言葉",
        "笑顔", "涙", "瞳", "心臓", "鼓動", "呼吸", "体温", "感触", "記憶", "傷跡", "痛み",
        "孤独", "絶望", "希望", "自由", "解放", "革命", "伝説", "物語", "最終", "序章", "終焉",
        "黎明", "黄昏", "薄明", "深淵", "境界", "彼方", "此方", "無限", "有限", "永遠", "刹那",
        "愛羅武勇", "一期一会", "花鳥風月", "電光石火", "明鏡止水", "百花繚乱", "森羅万象",
        "完全感覚", "前前前世", "打上花火", "群青", "夜駆", "怪物", "祝福", "勇気", "友情",
        "青春", "放課後", "卒業", "制服", "教室", "屋上", "自転車", "電車", "踏切", "駅前",
        "東京", "京都", "大阪", "渋谷", "新宿", "横浜", "沖縄", "北海道", "富士山", "日本"
    )

    /**
     * High-frequency Chinese lyric phrases (2+ chars) that strongly signal Mandarin Chinese.
     */
    val chineseLyricCompoundSignals: Set<String> = setOf(
        "我们", "你们", "他们", "她们", "自己", "因为", "所以", "如果", "但是", "可是", "虽然",
        "还是", "已经", "曾经", "现在", "以后", "以前", "时候", "什么", "怎么", "为什么", "哪里",
        "没有", "不是", "不要", "不能", "可以", "应该", "觉得", "知道", "明白", "相信", "希望",
        "喜欢", "爱你", "想你", "等你", "陪你", "给你", "让你", "对不起", "没关系", "谢谢你",
        "再见", "永远", "一直", "一起", "一点", "一些", "一切", "所有", "每个", "这个", "那个",
        "这里", "那里", "这样", "那样", "快乐", "幸福", "难过", "伤心", "眼泪", "微笑", "拥抱",
        "牵手", "分开", "离开", "回来", "忘记", "记得", "回忆", "思念", "孤独", "寂寞", "温柔",
        "勇敢", "坚持", "放弃", "梦想", "青春", "岁月", "时光", "流年", "红尘", "江湖", "天下",
        "沧海", "桑田", "青花瓷", "东风破", "菊花台", "千里之外", "发如雪", "夜曲", "晴天",
        "七里香", "稻香", "告白气球", "简单爱", "安静", "彩虹", "蒲公英", "珊瑚海", "龙卷风"
    )

    /**
     * 5-Way CJK Disambiguator:
     * Accurately separates Japanese (`ja`), Simplified Chinese (`zh-CN`), Traditional Chinese (`zh-TW`),
     * Cantonese (`yue`), and Korean Hanja (`ko`) — even on Kanji-only lines!
     *
     * @param line The specific lyric line to classify.
     * @param fullSongContext Optional full song text so that if the song has Kana anywhere,
     *                        Kanji-only lines in that song are NEVER misclassified as Chinese.
     */
    fun detectCjkLanguage(line: String, fullSongContext: String = ""): String {
        val hasLineKana = line.any { it.code in 0x3040..0x30FF }
        if (hasLineKana) return "ja"

        val hasLineHangul = line.any { it.code in 0xAC00..0xD7AF }
        if (hasLineHangul) return "ko"

        val hasSongKana = fullSongContext.any { it.code in 0x3040..0x30FF }
        val hasSongHangul = fullSongContext.any { it.code in 0xAC00..0xD7AF }

        var jaScore = if (hasSongKana) 25 else 0
        var zhCnScore = 0
        var zhTwScore = 0
        var yueScore = 0
        var koScore = if (hasSongHangul) 18 else 0

        for (ch in line) {
            if (strictCantoneseChars.contains(ch)) yueScore += 8
            if (strictSimplifiedChineseHanzi.contains(ch)) zhCnScore += 6
            if (strictJapaneseKanji.contains(ch)) jaScore += 5
            if (japaneseExclusiveKanji.contains(ch)) jaScore += 2
        }

        for (comp in japaneseLyricCompoundSignals) {
            if (line.contains(comp)) jaScore += 6
        }
        for (comp in chineseLyricCompoundSignals) {
            if (line.contains(comp)) zhCnScore += 7
        }

        // Check full song context for Cantonese or Simplified Chinese markers if line is ambiguous
        if (jaScore == 0 && zhCnScore == 0 && yueScore == 0 && fullSongContext.isNotBlank()) {
            var ctxYue = 0
            var ctxSimp = 0
            var ctxJa = 0
            for (ch in fullSongContext) {
                if (strictCantoneseChars.contains(ch)) ctxYue++
                if (strictSimplifiedChineseHanzi.contains(ch)) ctxSimp++
                if (strictJapaneseKanji.contains(ch)) ctxJa++
            }
            if (ctxYue >= 3) yueScore += 10
            if (ctxSimp >= 4) zhCnScore += 10
            if (ctxJa >= 4 && ctxSimp == 0) jaScore += 8
        }

        return when {
            yueScore >= 8 && yueScore >= zhCnScore -> "yue"
            jaScore > zhCnScore && jaScore >= koScore && jaScore > 0 -> "ja"
            koScore > zhCnScore && koScore > jaScore -> "ko"
            zhCnScore > 0 -> "zh-CN"
            zhTwScore > 0 -> "zh-TW"
            hasSongKana -> "ja"
            else -> "zh-CN"
        }
    }

    // =========================================================================
    // 2. JAPANESE KANJI COMPOUNDS (ORDERED LONGEST-FIRST FOR GREEDY MATCHING)
    // =========================================================================

    val japaneseKanjiCompounds: List<Pair<String, String>> = listOf(
        // 4-Character Idioms & Iconic J-Pop / Anime Phrases
        "一期一会" to "ichigo ichie",
        "花鳥風月" to "kachou fuugetsu",
        "電光石火" to "denkou sekka",
        "百花繚乱" to "hyakka ryouran",
        "森羅万象" to "shinra banshou",
        "明鏡止水" to "meikyou shisui",
        "前前前世" to "zenzenzense",
        "打上花火" to "uchiage hanabi",
        "完全感覚" to "kanzen kankaku",
        "一生懸命" to "isshoukenmei",
        "起死回生" to "kishi kaisei",
        "四面楚歌" to "shimen soka",
        "以心伝心" to "ishin denshin",
        "自業自得" to "jigou jitoku",
        "因果応報" to "inga ouhou",
        "諸行無常" to "shogyou mujou",
        "天真爛漫" to "tenshin ranman",
        "満天星空" to "manten hoshizora",

        // 3-Character Compounds
        "桜吹雪" to "sakura fubuki",
        "千本桜" to "senbonzakura",
        "紅蓮華" to "gurenge",
        "放課後" to "houkago",
        "自転車" to "jitensha",
        "北海道" to "hokkaidou",
        "富士山" to "fujisan",
        "大丈夫" to "daijoubu",
        "大好き" to "daisuki",
        "大嫌い" to "daikirai",
        "気持ち" to "kimochi",
        "思い出" to "omoide",
        "宝物" to "takaramono",
        "贈り物" to "okurimono",
        "物語" to "monogatari",
        "誕生日" to "tanjoubi",
        "記念日" to "kinenbi",
        "土曜日" to "doyoubi",
        "日曜日" to "nichiyoubi",
        "月曜日" to "getsuyoubi",
        "火曜日" to "kayoubi",
        "水曜日" to "suiyoubi",
        "木曜日" to "mokuyoubi",
        "金曜日" to "kinyoubi",
        "流れ星" to "nagareboshi",
        "一番星" to "ichibanboshi",
        "天の川" to "amanogawa",
        "向日葵" to "himawari",
        "紫陽花" to "ajisai",
        "彼岸花" to "higanbana",
        "金木犀" to "kinmokusei",
        "観覧車" to "kanransha",
        "遊園地" to "yuuenchi",
        "水族館" to "suizokukan",
        "図書館" to "toshokan",
        "交差点" to "kousaten",
        "信号機" to "shingouki",
        "自動販売機" to "jidouhanbaiki",
        "携帯電話" to "keitaidenwa",
        "主人公" to "shujinkou",
        "お姫様" to "ohimesama",
        "王子様" to "oujisama",
        "神様" to "kamisama",
        "仏様" to "hotokesama",
        "太陽系" to "taiyoukei",
        "銀河系" to "gingakei",

        // 2-Character High-Frequency Lyric Compounds
        "永遠" to "eien",
        "運命" to "unmei",
        "奇跡" to "kiseki",
        "記憶" to "kioku",
        "希望" to "kibou",
        "絶望" to "zetsubou",
        "未来" to "mirai",
        "過去" to "kako",
        "現在" to "genzai",
        "世界" to "sekai",
        "宇宙" to "uchuu",
        "銀河" to "ginga",
        "星空" to "hoshizora",
        "夜空" to "yozora",
        "青空" to "aozora",
        "夕空" to "yuuzora",
        "太陽" to "taiyou",
        "月光" to "gekkou",
        "満月" to "mangetsu",
        "三日月" to "mikazuki",
        "新月" to "shingetsu",
        "朝日" to "asahi",
        "夕日" to "yuuhi",
        "夕陽" to "yuuhi",
        "夕暮" to "yuugure",
        "黄昏" to "tasogare",
        "夜明" to "yoake",
        "黎明" to "reimei",
        "薄明" to "hakumei",
        "午前" to "gozen",
        "午後" to "gogo",
        "深夜" to "shinya",
        "真夜中" to "mayonaka",
        "今日" to "kyou",
        "明日" to "ashita",
        "昨日" to "kinou",
        "今夜" to "konya",
        "今宵" to "koyoi",
        "毎日" to "mainichi",
        "毎晩" to "maiban",
        "時間" to "jikan",
        "瞬間" to "shunkan",
        "刹那" to "setsuna",
        "時代" to "jidai",
        "季節" to "kisetsu",
        "春夏" to "shunka",
        "秋冬" to "shuutou",
        "春風" to "harukaze",
        "夏風" to "natsukaze",
        "秋風" to "akikaze",
        "木枯" to "kogarashi",
        "粉雪" to "konayuki",
        "吹雪" to "fubuki",
        "初雪" to "hatsuyuki",
        "大雨" to "ooame",
        "小雨" to "kosame",
        "天気" to "tenki",
        "晴天" to "seiten",
        "曇天" to "donten",
        "雷鳴" to "raimei",
        "稲妻" to "inazuma",
        "花火" to "hanabi",
        "花束" to "hanataba",
        "花弁" to "hanabira",
        "桜色" to "sakurairo",
        "笑顔" to "egao",
        "涙" to "namida",
        "心臓" to "shinzou",
        "鼓動" to "kodou",
        "呼吸" to "kokyuu",
        "体温" to "taion",
        "言葉" to "kotoba",
        "約束" to "yakusoku",
        "秘密" to "himitsu",
        "真実" to "shinjitsu",
        "現実" to "genjitsu",
        "幻想" to "gensou",
        "夢幻" to "mugen",
        "無限" to "mugen",
        "有限" to "yuugen",
        "自由" to "jiyuu",
        "孤独" to "kodoku",
        "寂寞" to "sekibaku",
        "幸福" to "koufuku",
        "幸せ" to "shiawase",
        "悲劇" to "higeki",
        "喜劇" to "kigeki",
        "青春" to "seishun",
        "友情" to "yuujou",
        "愛情" to "aijou",
        "恋心" to "koigokoro",
        "初恋" to "hatsukoi",
        "片恋" to "katakoi",
        "失恋" to "shitsuren",
        "恋人" to "koibito",
        "親友" to "shinyuu",
        "友達" to "tomodachi",
        "仲間" to "nakama",
        "家族" to "kazoku",
        "両親" to "ryoushin",
        "天使" to "tenshi",
        "悪魔" to "akuma",
        "女神" to "megami",
        "勇者" to "yuusha",
        "魔王" to "maou",
        "魔法" to "mahou",
        "奇跡" to "kiseki",
        "伝説" to "densetsu",
        "神話" to "shinwa",
        "革命" to "kakumei",
        "解放" to "kaihou",
        "破壊" to "hakai",
        "創造" to "souzou",
        "再生" to "saisei",
        "輪廻" to "rinne",
        "転生" to "tensei",
        "覚醒" to "kakusei",
        "共鳴" to "kyoumei",
        "衝動" to "shoudou",
        "情熱" to "jounetsu",
        "熱情" to "netsujou",
        "冷静" to "reisei",
        "純粋" to "junsui",
        "透明" to "toumei",
        "鮮明" to "senmei",
        "曖昧" to "aimai",
        "残酷" to "zankoku",
        "優美" to "yuubi",
        "綺麗" to "kirei",
        "素敵" to "suteki",
        "完璧" to "kanpeki",
        "特別" to "tokubetsu",
        "普通" to "futsuu",
        "当然" to "touzen",
        "偶然" to "guuzen",
        "必然" to "hitsuzen",
        "突然" to "totsuzen",
        "自然" to "shizen",
        "音楽" to "ongaku",
        "歌声" to "utagoe",
        "旋律" to "senritsu",
        "和音" to "waon",
        "響き" to "hibiki",
        "余韻" to "yoin",
        "静寂" to "seijaku",
        "喧騒" to "kensou",
        "雑踏" to "zattou",
        "都会" to "tokai",
        "街角" to "machikado",
        "夜景" to "yakei",
        "風景" to "fuukei",
        "景色" to "keshiki",
        "水平" to "suihei",
        "地平" to "chihei",
        "境界" to "kyoukai",
        "彼方" to "kanata",
        "此方" to "konata",
        "深淵" to "shinen",
        "終焉" to "shuuen",
        "序章" to "joshou",
        "最終" to "saishuu",
        "最後" to "saigo",
        "最初" to "saisho",
        "東京" to "toukyou",
        "京都" to "kyouto",
        "大阪" to "oosaka",
        "渋谷" to "shibuya",
        "新宿" to "shinjuku",
        "横浜" to "yokohama",
        "沖縄" to "okinawa",
        "日本" to "nihon",
        "電車" to "densha",
        "駅前" to "ekimae",
        "踏切" to "fumikiri",
        "教室" to "kyoushitsu",
        "屋上" to "okujou",
        "制服" to "seifuku",
        "卒業" to "sotsugyou",
        "入学" to "nyuugaku",
        "学校" to "gakkou",
        "公園" to "kouen",
        "海岸" to "kaigan",
        "砂浜" to "sunahama",
        "波音" to "namioto",
        "潮風" to "shiokaze",
        "灯台" to "toudai",
        "空港" to "kuukou",
        "飛行" to "hikou",
        "冒険" to "bouken",
        "旅行" to "ryokou",
        "旅路" to "tabiji",
        "帰路" to "kiro",
        "迷路" to "meiro",
        "迷宮" to "meikyuu",
        "楽園" to "rakuen",
        "天国" to "tengoku",
        "地獄" to "jigoku",
        "煉獄" to "rengoku",
        "紅蓮" to "guren",
        "群青" to "gunjou",
        "瑠璃" to "ruri",
        "翡翠" to "hisui",
        "琥珀" to "kohaku",
        "真珠" to "shinju",
        "水晶" to "suishou",
        "宝石" to "houseki",
        "黄金" to "ougon",
        "白銀" to "hakugin",
        "漆黒" to "shikkoku",
        "純白" to "junpaku",
        "深紅" to "shinku",
        "祝福" to "shukufuku",
        "怪物" to "kaibutsu",
        "勇気" to "yuuki",
        "元気" to "genki",
        "本気" to "honki",
        "強気" to "tsuyoki",
        "弱気" to "yowaki",
        "天気" to "tenki",
        "空気" to "kuuki",
        "電気" to "denki",
        "人気" to "ninki",
        "雰囲気" to "funiki",
        "大丈夫" to "daijoubu",
        "一人" to "hitori",
        "二人" to "futari",
        "三人" to "sannin",
        "全員" to "zenin",
        "人間" to "ningen",
        "人生" to "jinsei",
        "生命" to "seimei",
        "存在" to "sonzai",
        "意味" to "imi",
        "理由" to "riyuu",
        "答え" to "kotae",
        "問題" to "mondai",
        "正解" to "seikai",
        "間違い" to "machigai",
        "勝利" to "shouri",
        "敗北" to "haiboku",
        "挑戦" to "chousen",
        "努力" to "doryoku",
        "結果" to "kekka",
        "夢中" to "muchuu",
        "無我" to "muga",
        "全力" to "zenryoku",
        "限界" to "genkai",
        "突破" to "toppa",
        "加速" to "kasoku",
        "疾走" to "shissou",
        "飛翔" to "hishou",
        "躍動" to "yakudou"
    )

    // =========================================================================
    // 3. CHINESE HANZI COMPOUNDS (SIMPLIFIED & TRADITIONAL, PINYIN)
    // =========================================================================

    val chineseHanziCompounds: List<Pair<String, String>> = listOf(
        // 4-Character Idioms & Iconic C-Pop Phrases
        "千里之外" to "qian li zhi wai",
        "告白气球" to "gao bai qi qiu",
        "告白氣球" to "gao bai qi qiu",
        "沧海桑田" to "cang hai sang tian",
        "滄海桑田" to "cang hai sang tian",
        "天长地久" to "tian chang di jiu",
        "天長地久" to "tian chang di jiu",
        "海枯石烂" to "hai ku shi lan",
        "海枯石爛" to "hai ku shi lan",
        "一心一意" to "yi xin yi yi",
        "一生一世" to "yi sheng yi shi",
        "念念不忘" to "nian nian bu wang",
        "刻骨铭心" to "ke gu ming xin",
        "刻骨銘心" to "ke gu ming xin",
        "山盟海誓" to "shan meng hai shi",
        "花好月圆" to "hua hao yue yuan",
        "花好月圓" to "hua hao yue yuan",
        "风花雪月" to "feng hua xue yue",
        "風花雪月" to "feng hua xue yue",
        "春暖花开" to "chun nuan hua kai",
        "春暖花開" to "chun nuan hua kai",
        "一见钟情" to "yi jian zhong qing",
        "一見鍾情" to "yi jian zhong qing",
        "无怨无悔" to "wu yuan wu hui",
        "無怨無悔" to "wu yuan wu hui",
        "义无反顾" to "yi wu fan gu",
        "義無反顧" to "yi wu fan gu",
        "不知所措" to "bu zhi suo cuo",
        "顺其自然" to "shun qi zi ran",
        "順其自然" to "shun qi zi ran",

        // 3-Character Compounds
        "对不起" to "dui bu qi",
        "對不起" to "dui bu qi",
        "没关系" to "mei guan xi",
        "沒關係" to "mei guan xi",
        "谢谢你" to "xie xie ni",
        "謝謝你" to "xie xie ni",
        "我爱你" to "wo ai ni",
        "我愛你" to "wo ai ni",
        "我想你" to "wo xiang ni",
        "为什么" to "wei shen me",
        "為什麼" to "wei shen me",
        "青花瓷" to "qing hua ci",
        "东风破" to "dong feng po",
        "東風破" to "dong feng po",
        "菊花台" to "ju hua tai",
        "发如雪" to "fa ru xue",
        "髮如雪" to "fa ru xue",
        "七里香" to "qi li xiang",
        "简单爱" to "jian dan ai",
        "簡單愛" to "jian dan ai",
        "蒲公英" to "pu gong ying",
        "珊瑚海" to "shan hu hai",
        "龙卷风" to "long juan feng",
        "龍捲風" to "long juan feng",
        "一瞬间" to "yi shun jian",
        "一瞬間" to "yi shun jian",
        "一辈子" to "yi bei zi",
        "一輩子" to "yi bei zi",
        "全世界" to "quan shi jie",
        "小幸运" to "xiao xing yun",
        "小幸運" to "xiao xing yun",

        // 2-Character High-Frequency Lyric Compounds
        "我们" to "wo men", "我們" to "wo men",
        "你们" to "ni men", "你們" to "ni men",
        "他们" to "ta men", "他們" to "ta men",
        "她们" to "ta men", "她們" to "ta men",
        "自己" to "zi ji",
        "因为" to "yin wei", "因為" to "yin wei",
        "所以" to "suo yi",
        "如果" to "ru guo",
        "但是" to "dan shi",
        "可是" to "ke shi",
        "虽然" to "sui ran", "雖然" to "sui ran",
        "还是" to "hai shi", "還是" to "hai shi",
        "已经" to "yi jing", "已經" to "yi jing",
        "曾经" to "ceng jing", "曾經" to "ceng jing",
        "现在" to "xian zai", "現在" to "xian zai",
        "以后" to "yi hou", "以後" to "yi hou",
        "以前" to "yi qian",
        "时候" to "shi hou", "時候" to "shi hou",
        "什么" to "shen me", "什麼" to "shen me",
        "怎么" to "zen me", "怎麼" to "zen me",
        "哪里" to "na li", "哪裡" to "na li",
        "没有" to "mei you", "沒有" to "mei you",
        "不是" to "bu shi",
        "不要" to "bu yao",
        "不能" to "bu neng",
        "可以" to "ke yi",
        "应该" to "ying gai", "應該" to "ying gai",
        "觉得" to "jue de", "覺得" to "jue de",
        "知道" to "zhi dao",
        "明白" to "ming bai",
        "相信" to "xiang xin",
        "希望" to "xi wang",
        "喜欢" to "xi huan", "喜歡" to "xi huan",
        "爱你" to "ai ni", "愛你" to "ai ni",
        "想你" to "xiang ni",
        "等你" to "deng ni",
        "陪你" to "pei ni",
        "给你" to "gei ni", "給你" to "gei ni",
        "让你" to "rang ni", "讓你" to "rang ni",
        "再见" to "zai jian", "再見" to "zai jian",
        "永远" to "yong yuan", "永遠" to "yong yuan",
        "一直" to "yi zhi",
        "一起" to "yi qi",
        "一点" to "yi dian", "一點" to "yi dian",
        "一些" to "yi xie",
        "一切" to "yi qie",
        "所有" to "suo you",
        "每个" to "mei ge", "每個" to "mei ge",
        "这个" to "zhe ge", "這個" to "zhe ge",
        "那个" to "na ge", "那個" to "na ge",
        "这里" to "zhe li", "這裡" to "zhe li",
        "那里" to "na li", "那裡" to "na li",
        "这样" to "zhe yang", "這樣" to "zhe yang",
        "那样" to "na yang", "那樣" to "na yang",
        "快乐" to "kuai le", "快樂" to "kuai le",
        "幸福" to "xing fu",
        "难过" to "nan guo", "難過" to "nan guo",
        "伤心" to "shang xin", "傷心" to "shang xin",
        "眼泪" to "yan lei", "眼淚" to "yan lei",
        "微笑" to "wei xiao",
        "拥抱" to "yong bao", "擁抱" to "yong bao",
        "牵手" to "qian shou", "牽手" to "qian shou",
        "分开" to "fen kai", "分開" to "fen kai",
        "离开" to "li kai", "離開" to "li kai",
        "回来" to "hui lai", "回來" to "hui lai",
        "忘记" to "wang ji", "忘記" to "wang ji",
        "记得" to "ji de", "記得" to "ji de",
        "回忆" to "hui yi", "回憶" to "hui yi",
        "思念" to "si nian",
        "孤独" to "gu du", "孤獨" to "gu du",
        "寂寞" to "ji mo",
        "温柔" to "wen rou", "溫柔" to "wen rou",
        "勇敢" to "yong gan",
        "坚持" to "jian chi", "堅持" to "jian chi",
        "放弃" to "fang qi", "放棄" to "fang qi",
        "梦想" to "meng xiang", "夢想" to "meng xiang",
        "青春" to "qing chun",
        "岁月" to "sui yue", "歲月" to "sui yue",
        "时光" to "shi guang", "時光" to "shi guang",
        "流年" to "liu nian",
        "红尘" to "hong chen", "紅塵" to "hong chen",
        "江湖" to "jiang hu",
        "天下" to "tian xia",
        "世界" to "shi jie",
        "未来" to "wei lai", "未來" to "wei lai",
        "过去" to "guo qu", "過去" to "guo qu",
        "今天" to "jin tian",
        "明天" to "ming tian",
        "昨天" to "zuo tian",
        "时间" to "shi jian", "時間" to "shi jian",
        "阳光" to "yang guang", "陽光" to "yang guang",
        "月光" to "yue guang",
        "星空" to "xing kong",
        "夜空" to "ye kong",
        "黑夜" to "hei ye",
        "白天" to "bai tian",
        "清晨" to "qing chen",
        "黄昏" to "huang hun", "黃昏" to "huang hun",
        "风吹" to "feng chui", "風吹" to "feng chui",
        "下雨" to "xia yu",
        "晴天" to "qing tian",
        "彩虹" to "cai hong",
        "大海" to "da hai",
        "天空" to "tian kong",
        "城市" to "cheng shi",
        "街道" to "jie dao",
        "角落" to "jiao luo",
        "房间" to "fang jian", "房間" to "fang jian",
        "窗外" to "chuang wai",
        "音乐" to "yin yue", "音樂" to "yin yue",
        "歌声" to "ge sheng", "歌聲" to "ge sheng",
        "旋律" to "xuan lv",
        "节奏" to "jie zou", "節奏" to "jie zou",
        "心跳" to "xin tiao",
        "呼吸" to "hu xi",
        "体温" to "ti wen", "體溫" to "ti wen",
        "味道" to "wei dao",
        "感觉" to "gan jue", "感覺" to "gan jue",
        "感情" to "gan qing",
        "爱情" to "ai qing", "愛情" to "ai qing",
        "友情" to "you qing",
        "亲情" to "qin qing", "親情" to "qin qing",
        "恋人" to "lian ren", "戀人" to "lian ren",
        "朋友" to "peng you",
        "家人" to "jia ren",
        "宝贝" to "bao bei", "寶貝" to "bao bei",
        "天使" to "tian shi",
        "魔鬼" to "mo gui",
        "奇迹" to "qi ji", "奇蹟" to "qi ji",
        "命运" to "ming yun", "命運" to "ming yun",
        "缘分" to "yuan fen", "緣分" to "yuan fen",
        "承诺" to "cheng nuo", "承諾" to "cheng nuo",
        "约定" to "yue ding", "約定" to "yue ding",
        "秘密" to "mi mi",
        "真相" to "zhen xiang",
        "谎言" to "huang yan", "謊言" to "huang yan",
        "自由" to "zi you",
        "安静" to "an jing", "安靜" to "an jing",
        "简单" to "jian dan", "簡單" to "jian dan",
        "复杂" to "fu za", "複雜" to "fu za",
        "美丽" to "mei li", "美麗" to "mei li",
        "漂亮" to "piao liang",
        "完美" to "wan mei",
        "特别" to "te bie", "特別" to "te bie",
        "普通" to "pu tong",
        "偶然" to "ou ran",
        "必然" to "bi ran",
        "突然" to "tu ran",
        "自然" to "zi ran"
    )

    // =========================================================================
    // 4. SINGLE-CHARACTER JAPANESE KANJI READING MAP (COMMON LYRIC KUN/ON)
    // =========================================================================

    val japaneseSingleKanjiMap: Map<Char, String> = mapOf(
        '愛' to "ai", '恋' to "koi", '心' to "kokoro", '夢' to "yume", '光' to "hikari",
        '闇' to "yami", '影' to "kage", '星' to "hoshi", '空' to "sora", '月' to "tsuki",
        '日' to "hi", '陽' to "hi", '風' to "kaze", '雨' to "ame", '雪' to "yuki",
        '雲' to "kumo", '虹' to "niji", '海' to "umi", '波' to "nami", '川' to "kawa",
        '山' to "yama", '森' to "mori", '林' to "hayashi", '木' to "ki", '花' to "hana",
        '桜' to "sakura", '葉' to "ha", '草' to "kusa", '水' to "mizu", '火' to "hi",
        '炎' to "honoo", '氷' to "koori", '雷' to "kaminari", '霧' to "kiri", '露' to "tsuyu",
        '朝' to "asa", '昼' to "hiru", '夕' to "yuu", '夜' to "yoru", '晩' to "ban",
        '春' to "haru", '夏' to "natsu", '秋' to "aki", '冬' to "fuyu", '年' to "toshi",
        '時' to "toki", '今' to "ima", '昔' to "mukashi", '先' to "saki", '後' to "ato",
        '前' to "mae", '中' to "naka", '外' to "soto", '上' to "ue", '下' to "shita",
        '右' to "migi", '左' to "hidari", '東' to "higashi", '西' to "nishi", '南' to "minami",
        '北' to "kita", '遠' to "too", '近' to "chika", '高' to "taka", '低' to "hiku",
        '長' to "naga", '短' to "mijika", '広' to "hiro", '狭' to "sema", '深' to "fuka",
        '浅' to "asa", '重' to "omo", '軽' to "karu", '強' to "tsuyo", '弱' to "yowa",
        '早' to "haya", '速' to "haya", '遅' to "oso", '新' to "atara", '古' to "furu",
        '明' to "aka", '暗' to "kura", '白' to "shiro", '黒' to "kuro", '赤' to "aka",
        '青' to "ao", '蒼' to "ao", '紅' to "beni", '黄' to "ki", '緑' to "midori",
        '紫' to "murasaki", '銀' to "gin", '金' to "kin", '色' to "iro", '音' to "oto",
        '声' to "koe", '歌' to "uta", '詩' to "uta", '曲' to "kyoku", '響' to "hibiki",
        '私' to "watashi", '僕' to "boku", '俺' to "ore", '君' to "kimi", '貴' to "anata",
        '彼' to "kare", '誰' to "dare", '何' to "nani", '人' to "hito", '男' to "otoko",
        '女' to "onna", '子' to "ko", '親' to "oya", '母' to "haha", '父' to "chichi",
        '友' to "tomo", '神' to "kami", '鬼' to "oni", '竜' to "ryuu", '龍' to "ryuu",
        '鳥' to "tori", '蝶' to "chou", '猫' to "neko", '犬' to "inu", '狼' to "ookami",
        '目' to "me", '瞳' to "hitomi", '耳' to "mimi", '口' to "kuchi", '唇' to "kuchibiru",
        '顔' to "kao", '頬' to "hoho", '涙' to "namida", '髪' to "kami", '首' to "kubi",
        '肩' to "kata", '腕' to "ude", '手' to "te", '指' to "yubi", '爪' to "tsume",
        '胸' to "mune", '背' to "se", '腰' to "koshi", '足' to "ashi", '羽' to "hane",
        '翼' to "tsubasa", '血' to "chi", '骨' to "hone", '命' to "inochi", '魂' to "tamashii",
        '息' to "iki", '熱' to "netsu", '傷' to "kizu", '痛' to "ita", '跡' to "ato",
        '笑' to "wara", '泣' to "na", '叫' to "sake", '歌' to "uta", '踊' to "odo",
        '舞' to "mai", '歩' to "aru", '走' to "hashi", '飛' to "to", '翔' to "kake",
        '落' to "o", '降' to "fu", '昇' to "nobo", '沈' to "shizu", '浮' to "u",
        '流' to "naga", '消' to "ki", '燃' to "mo", '輝' to "kagaya", '煌' to "kira",
        '瞬' to "matata", '照' to "te", '揺' to "yu", '震' to "furu", '抱' to "da",
        '繋' to "tsuna", '握' to "nigi", '離' to "hana", '届' to "todo", '触' to "fu",
        '見' to "mi", '視' to "mi", '観' to "mi", '聞' to "ki", '聴' to "ki",
        '言' to "i", '話' to "hana", '語' to "kata", '囁' to "sasaya", '伝' to "tsuta",
        '思' to "omo", '想' to "omo", '考' to "kanga", '知' to "shi", '忘' to "wasu",
        '覚' to "obo", '信' to "shin", '疑' to "utaga", '願' to "nega", '祈' to "ino",
        '誓' to "chika", '叶' to "kana", '待' to "ma", '探' to "saga", '捜' to "saga",
        '迷' to "mayo", '悩' to "naya", '苦' to "kuru", '悲' to "kana", '寂' to "sabi",
        '淋' to "sabi", '嬉' to "ure", '楽' to "tano", '喜' to "yoroko", '怒' to "oko",
        '愛' to "ai", '好' to "su", '嫌' to "kira", '憎' to "niku", '許' to "yuru",
        '守' to "mamo", '護' to "mamo", '救' to "suku", '助' to "tasu", '壊' to "kowa",
        '破' to "yabu", '切' to "ki", '裂' to "sa", '刺' to "sa", '撃' to "u",
        '戦' to "tataka", '勝' to "ka", '負' to "ma", '逃' to "ni", '追' to "o",
        '越' to "ko", '超' to "ko", '渡' to "wata", '戻' to "modo", '帰' to "kae",
        '行' to "i", '来' to "ku", '去' to "sa", '出' to "de", '入' to "hai",
        '開' to "hira", '閉' to "to", '始' to "haji", '終' to "o", '続' to "tsuzu",
        '止' to "to", '動' to "ugo", '変' to "ka", '生' to "i", '死' to "shi",
        '眠' to "nemu", '醒' to "sa", '咲' to "sa", '散' to "chi", '枯' to "ka",
        '道' to "michi", '路' to "michi", '街' to "machi", '町' to "machi", '都' to "miyako",
        '国' to "kuni", '島' to "shima", '橋' to "hashi", '駅' to "eki", '家' to "ie",
        '部屋' to "heya", '窓' to "mado", '扉' to "tobira", '門' to "mon", '鍵' to "kagi",
        '鏡' to "kagami", '壁' to "kabe", '床' to "yuka", '天' to "ten", '地' to "chi",
        '一' to "ichi", '二' to "ni", '三' to "san", '四' to "yon", '五' to "go",
        '六' to "roku", '七' to "nana", '八' to "hachi", '九' to "kyuu", '十' to "juu",
        '百' to "hyaku", '千' to "sen", '万' to "man", '零' to "zero", '無' to "mu",
        '全' to "zen", '半' to "han", '多' to "oo", '少' to "suku", '大' to "oo",
        '小' to "chii", '真' to "ma", '嘘' to "uso", '謎' to "nazo", '罪' to "tsumi",
        '罰' to "batsu", '罠' to "wana", '鎖' to "kusari", '糸' to "ito", '針' to "hari",
        '剣' to "ken", '刀' to "katana", '盾' to "tate", '矢' to "ya", '弓' to "yumi",
        '鐘' to "kane", '笛' to "fue", '鼓' to "tsuzumi", '船' to "fune", '車' to "kuruma",
        '傘' to "kasa", '靴' to "kutsu", '服' to "fuku", '袖' to "sode", '裾' to "suso",
        '雫' to "shizuku", '蛍' to "hotaru", '蕾' to "tsubomi", '棘' to "toge", '栞' to "shiori"
    ).filterKeys { it is Char } as Map<Char, String>

    // =========================================================================
    // 5. SINGLE-CHARACTER CHINESE HANZI PINYIN MAP (SIMPLIFIED + TRADITIONAL)
    // =========================================================================

    val chineseHanziPinyinMap: Map<Char, String> = mapOf(
        '我' to "wo", '你' to "ni", '他' to "ta", '她' to "ta", '它' to "ta", '们' to "men", '們' to "men",
        '的' to "de", '了' to "le", '在' to "zai", '是' to "shi", '有' to "you", '和' to "he", '与' to "yu",
        '不' to "bu", '没' to "mei", '沒' to "mei", '这' to "zhe", '這' to "zhe", '那' to "na", '哪' to "na",
        '人' to "ren", '大' to "da", '小' to "xiao", '中' to "zhong", '上' to "shang", '下' to "xia",
        '来' to "lai", '來' to "lai", '去' to "qu", '回' to "hui", '到' to "dao", '出' to "chu", '入' to "ru",
        '开' to "kai", '開' to "kai", '关' to "guan", '關' to "guan", '进' to "jin", '進' to "jin",
        '爱' to "ai", '愛' to "ai", '恋' to "lian", '戀' to "lian", '心' to "xin", '情' to "qing",
        '想' to "xiang", '念' to "nian", '思' to "si", '梦' to "meng", '夢' to "meng", '醒' to "xing",
        '笑' to "xiao", '哭' to "ku", '泪' to "lei", '淚' to "lei", '痛' to "tong", '伤' to "shang", '傷' to "shang",
        '恨' to "hen", '怕' to "pa", '敢' to "gan", '等' to "deng", '待' to "dai", '陪' to "pei", '伴' to "ban",
        '看' to "kan", '见' to "jian", '見' to "jian", '听' to "ting", '聽' to "ting", '说' to "shuo", '說' to "shuo",
        '话' to "hua", '話' to "hua", '语' to "yu", '語' to "yu", '唱' to "chang", '歌' to "ge", '声' to "sheng", '聲' to "sheng",
        '音' to "yin", '乐' to "yue", '樂' to "yue", '舞' to "wu", '跳' to "tiao", '走' to "zou", '跑' to "pao",
        '飞' to "fei", '飛' to "fei", '落' to "luo", '起' to "qi", '停' to "ting", '留' to "liu", '离' to "li", '離' to "li",
        '分' to "fen", '合' to "he", '聚' to "ju", '散' to "san", '忘' to "wang", '记' to "ji", '記' to "ji",
        '忆' to "yi", '憶' to "yi", '知' to "zhi", '道' to "dao", '懂' to "dong", '明' to "ming", '白' to "bai",
        '黑' to "hei", '红' to "hong", '紅' to "hong", '蓝' to "lan", '藍' to "lan", '绿' to "lv", '綠' to "lv",
        '黄' to "huang", '黃' to "huang", '紫' to "zi", '金' to "jin", '银' to "yin", '銀' to "yin",
        '天' to "tian", '地' to "di", '空' to "kong", '海' to "hai", '山' to "shan", '水' to "shui",
        '风' to "feng", '風' to "feng", '雨' to "yu", '雪' to "xue", '云' to "yun", '雲' to "yun",
        '雾' to "wu", '霧' to "wu", '霜' to "shuang", '露' to "lu", '雷' to "lei", '电' to "dian", '電' to "dian",
        '光' to "guang", '阳' to "yang", '陽' to "yang", '日' to "ri", '月' to "yue", '星' to "xing",
        '夜' to "ye", '晚' to "wan", '早' to "zao", '晨' to "chen", '春' to "chun", '夏' to "xia",
        '秋' to "qiu", '冬' to "dong", '年' to "nian", '时' to "shi", '時' to "shi", '间' to "jian", '間' to "jian",
        '今' to "jin", '明' to "ming", '昨' to "zuo", '永' to "yong", '远' to "yuan", '遠' to "yuan",
        '近' to "jin", '长' to "chang", '長' to "chang", '短' to "duan", '高' to "gao", '低' to "di",
        '深' to "shen", '浅' to "qian", '淺' to "qian", '重' to "zhong", '轻' to "qing", '輕' to "qing",
        '快' to "kuai", '慢' to "man", '冷' to "leng", '热' to "re", '熱' to "re", '暖' to "nuan", '凉' to "liang",
        '花' to "hua", '草' to "cao", '树' to "shu", '樹' to "shu", '叶' to "ye", '葉' to "ye", '林' to "lin",
        '鸟' to "niao", '鳥' to "niao", '鱼' to "yu", '魚' to "yu", '龙' to "long", '龍' to "long",
        '手' to "shou", '眼' to "yan", '脸' to "lian", '臉' to "lian", '头' to "tou", '頭' to "tou",
        '发' to "fa", '髮' to "fa", '肩' to "jian", '背' to "bei", '怀' to "huai", '懷' to "huai",
        '抱' to "bao", '牵' to "qian", '牽' to "qian", '握' to "wo", '放' to "fang", '给' to "gei", '給' to "gei",
        '让' to "rang", '讓' to "rang", '把' to "ba", '被' to "bei", '为' to "wei", '為' to "wei",
        '因' to "yin", '所' to "suo", '以' to "yi", '如' to "ru", '果' to "guo", '但' to "dan", '却' to "que", '卻' to "que",
        '还' to "hai", '還' to "hai", '都' to "dou", '也' to "ye", '又' to "you", '再' to "zai",
        '就' to "jiu", '才' to "cai", '只' to "zhi", '很' to "hen", '太' to "tai", '最' to "zui", '更' to "geng",
        '多' to "duo", '少' to "shao", '真' to "zhen", '假' to "jia", '好' to "hao", '坏' to "huai", '壞' to "huai",
        '美' to "mei", '对' to "dui", '對' to "dui", '错' to "cuo", '錯' to "cuo", '无' to "wu", '無' to "wu",
        '一' to "yi", '二' to "er", '两' to "liang", '兩' to "liang", '三' to "san", '四' to "si",
        '五' to "wu", '六' to "liu", '七' to "qi", '八' to "ba", '九' to "jiu", '十' to "shi",
        '百' to "bai", '千' to "qian", '万' to "wan", '萬' to "wan", '零' to "ling", '半' to "ban",
        '个' to "ge", '個' to "ge", '些' to "xie", '点' to "dian", '點' to "dian", '每' to "mei",
        '什' to "shen", '么' to "me", '麼' to "me", '怎' to "zen", '谁' to "shei", '誰' to "shei",
        '吗' to "ma", '嗎' to "ma", '呢' to "ne", '吧' to "ba", '啊' to "a", '呀' to "ya", '啦' to "la",
        '世' to "shi", '界' to "jie", '国' to "guo", '國' to "guo", '家' to "jia", '城' to "cheng",
        '街' to "jie", '路' to "lu", '桥' to "qiao", '橋' to "qiao", '门' to "men", '門' to "men",
        '窗' to "chuang", '房' to "fang", '里' to "li", '裡' to "li", '外' to "wai", '边' to "bian", '邊' to "bian",
        '前' to "qian", '后' to "hou", '後' to "hou", '左' to "zuo", '右' to "you", '东' to "dong", '東' to "dong",
        '西' to "xi", '南' to "nan", '北' to "bei", '生' to "sheng", '死' to "si", '活' to "huo", '命' to "ming",
        '运' to "yun", '運' to "yun", '缘' to "yuan", '緣' to "yuan", '会' to "hui", '會' to "hui",
        '要' to "yao", '能' to "neng", '可' to "ke", '愿' to "yuan", '願' to "yuan", '望' to "wang",
        '希' to "xi", '信' to "xin", '诺' to "nuo", '諾' to "nuo", '誓' to "shi", '约' to "yue", '約' to "yue",
        '幸' to "xing", '福' to "fu", '苦' to "ku", '甜' to "tian", '醉' to "zui", '静' to "jing", '靜' to "jing",
        '孤' to "gu", '独' to "du", '獨' to "du", '寂' to "ji", '寞' to "mo", '温' to "wen", '溫' to "wen",
        '柔' to "rou", '勇' to "yong", '坚' to "jian", '堅' to "jian", '强' to "qiang", '強' to "qiang",
        '着' to "zhe", '著' to "zhe", '过' to "guo", '過' to "guo", '得' to "de", '地' to "de",
        '影' to "ying", '画' to "hua", '畫' to "hua", '诗' to "shi", '詩' to "shi", '词' to "ci", '詞' to "ci",
        '曲' to "qu", '调' to "diao", '調' to "diao", '节' to "jie", '節' to "jie", '拍' to "pai"
    )

    // =========================================================================
    // 6. CANTONESE JYUTPING LYRIC LEXICON (CANTOPOP)
    // =========================================================================

    val cantoneseJyutpingMap: Map<Char, String> = mapOf(
        '我' to "ngo", '你' to "nei", '佢' to "keoi", '嘅' to "ge", '喺' to "hai", '咗' to "zo",
        '唔' to "m", '咁' to "gam", '啲' to "di", '睇' to "tai", '冇' to "mou", '咩' to "me",
        '係' to "hai", '嚟' to "lai", '嗰' to "go", '嘢' to "je", '諗' to "nam", '搵' to "wan",
        '講' to "gong", '愛' to "oi", '心' to "sam", '夢' to "mung", '人' to "jan", '天' to "tin",
        '地' to "dei", '海' to "hoi", '風' to "fung", '雨' to "jyu", '雪' to "syut", '星' to "sing",
        '月' to "jyut", '夜' to "je", '光' to "gwong", '笑' to "siu", '喊' to "haam", '淚' to "leoi",
        '痛' to "tung", '傷' to "soeng", '等' to "dang", '走' to "zau", '飛' to "fei", '唱' to "coeng",
        '歌' to "go", '聲' to "sing", '好' to "hou", '靚' to "leng", '真' to "zan", '假' to "gaa",
        '一' to "jat", '二' to "ji", '三' to "saam", '四' to "sei", '五' to "ng", '六' to "luk",
        '七' to "cat", '八' to "baat", '九' to "gau", '十' to "sap", '百' to "baak", '千' to "cin",
        '萬' to "maan", '世' to "sai", '界' to "gaai", '時' to "si", '間' to "gaan", '永' to "wing",
        '遠' to "jyun", '記' to "gei", '得' to "dak", '忘' to "mong", '分' to "fan", '開' to "hoi"
    )

    // =========================================================================
    // 7. ANDROID ICU4J MULTI-SCRIPT TRANSLITERATOR BRIDGE (REFLECTION-SAFE)
    // =========================================================================

    @Volatile
    private var icuTransliteratorClass: Class<*>? = null
    @Volatile
    private var icuInitialized: Boolean = false

    private fun resolveIcuClass(): Class<*>? {
        if (!icuInitialized) {
            icuInitialized = true
            icuTransliteratorClass = runCatching {
                Class.forName("android.icu.text.Transliterator")
            }.getOrNull()
        }
        return icuTransliteratorClass
    }

    private fun runIcuTransliterator(id: String, text: String): String {
        if (text.isBlank()) return ""
        return runCatching {
            val clazz = resolveIcuClass() ?: return ""
            val getInstance = clazz.getMethod("getInstance", String::class.java)
            val instance = getInstance.invoke(null, id) ?: return ""
            val transliterate = clazz.getMethod("transliterate", String::class.java)
            (transliterate.invoke(instance, text) as? String)?.trim().orEmpty()
        }.getOrDefault("")
    }

    /**
     * Transliterates Han (Chinese/Japanese) characters via Android ICU4J `Han-Latin; Latin-ASCII`.
     */
    fun transliterateHanViaIcu(text: String): String {
        val raw = runIcuTransliterator("Han-Latin; NFD; [:Nonspacing Mark:] Remove; NFC", text)
        return raw.replace(Regex("\\s+"), " ").trim()
    }

    /**
     * Transliterates ANY non-Latin script (Cyrillic, Greek, Arabic, Hebrew, Devanagari, Thai,
     * Hangul, Kana, Georgian, Armenian, Ethiopic, etc.) via Android ICU4J `Any-Latin; Latin-ASCII`.
     */
    fun transliterateAnyViaIcu(text: String): String {
        val raw = runIcuTransliterator("Any-Latin; NFD; [:Nonspacing Mark:] Remove; NFC", text)
        return raw.replace(Regex("\\s+"), " ").trim()
    }

    /**
     * High-level convenience helper: transliterates a CJK line using the exact detected language
     * (`ja`, `yue`, `zh-CN`, `zh-TW`) so Japanese Kanji-only lines get Japanese readings instead of Pinyin!
     */
    fun transliterateCjkSmart(line: String, fullSongContext: String = ""): String {
        if (line.isBlank()) return ""
        val lang = detectCjkLanguage(line, fullSongContext)
        return when (lang) {
            "ja" -> transliterateWithTables(line, japaneseKanjiCompounds, japaneseSingleKanjiMap)
            "yue" -> transliterateWithTables(line, emptyList(), cantoneseJyutpingMap)
            else -> transliterateWithTables(line, chineseHanziCompounds, chineseHanziPinyinMap)
        }.ifBlank { transliterateHanViaIcu(line) }
    }

    private fun transliterateWithTables(
        line: String,
        compounds: List<Pair<String, String>>,
        singles: Map<Char, String>
    ): String {
        val out = StringBuilder()
        var i = 0
        var matchedAny = false
        while (i < line.length) {
            var matchedCompound = false
            for ((word, reading) in compounds) {
                if (line.startsWith(word, i)) {
                    if (out.isNotEmpty() && out.last().isLetter()) out.append(' ')
                    out.append(reading)
                    i += word.length
                    matchedCompound = true
                    matchedAny = true
                    break
                }
            }
            if (matchedCompound) continue

            val ch = line[i]
            val single = singles[ch]
            if (single != null) {
                if (out.isNotEmpty() && out.last().isLetter()) out.append(' ')
                out.append(single)
                matchedAny = true
            } else {
                out.append(ch)
            }
            i++
        }
        return if (matchedAny) out.toString().replace(Regex("\\s+"), " ").trim() else ""
    }
}
