package com.example.orng.lyrics

import android.os.Build
import java.util.concurrent.ConcurrentHashMap

/**
 * High-Coverage Offline CJK & Universal Script Phonetic Engine:
 * 1. Matches multi-character Japanese Kanji compounds (J-Pop, City Pop, Anime, Ballads, Vocaloid,
 *    Rock, and JLPT N5–N1 vocabulary) and multi-character Chinese Hanzi compounds (C-Pop / Mandopop
 *    Simplified + Traditional) using longest-first greedy matching for authentic word spacing and
 *    accurate polyphone disambiguation.
 * 2. Falls back to extensive single-Kanji and single-Hanzi phonetic tables.
 * 3. For any of the remaining 20,900+ CJK Unified Ideographs or rare Unicode scripts on API 29+,
 *    uses Android's native `android.icu.text.Transliterator` (`Han-Latin; Any-Latin`) with an
 *    in-memory cache for 0 ms repeated offline lookups.
 */
object CjkPhoneticLexicon {

    private val icuCache = ConcurrentHashMap<String, String>()

    private val icuHanLatin: Any? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                android.icu.text.Transliterator.getInstance("Han-Latin; NFD; [:Nonspacing Mark:] Remove; NFC")
            }.getOrNull()
        } else null
    }

    private val icuAnyLatin: Any? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                android.icu.text.Transliterator.getInstance("Any-Latin; NFD; [:Nonspacing Mark:] Remove; NFC")
            }.getOrNull()
        } else null
    }

    fun transliterateHanViaIcu(text: String): String {
        if (text.isBlank()) return ""
        val key = "han|$text"
        icuCache[key]?.let { return it }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val tr = icuHanLatin as? android.icu.text.Transliterator ?: return ""
            val res = runCatching { tr.transliterate(text).trim() }.getOrDefault("")
            if (res.isNotBlank()) icuCache[key] = res
            return res
        }
        return ""
    }

    fun transliterateAnyViaIcu(text: String): String {
        if (text.isBlank()) return ""
        val key = "any|$text"
        icuCache[key]?.let { return it }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val tr = icuAnyLatin as? android.icu.text.Transliterator ?: return ""
            val res = runCatching { tr.transliterate(text).trim() }.getOrDefault("")
            if (res.isNotBlank()) icuCache[key] = res
            return res
        }
        return ""
    }

    /**
     * Extensive Japanese Kanji Compound Readings (ordered longest-first for greedy matching).
     */
    val japaneseKanjiCompounds: List<Pair<String, String>> = listOf(
        // 4-character & 3-character lyric expressions, idioms, and okurigana
        "ありがとう" to "arigatou", "さようなら" to "sayounara", "愛している" to "aishiteiru",
        "愛してる" to "aishiteru", "大好き" to "daisuki", "大丈夫" to "daijoubu",
        "一生懸命" to "isshoukenmei", "春夏秋冬" to "shunkashuutou", "一世一代" to "isseiichidai",
        "電光石火" to "denkousekka", "天真爛漫" to "tenshinranman", "一期一会" to "ichigoichie",
        "以心伝心" to "ishindenshin", "花鳥風月" to "kachoufuugetsu", "起死回生" to "kishikaisei",
        "完全無欠" to "kanzenmuketsu", "絶体絶命" to "zettaizetsumei", "満身創痍" to "manshinsoui",
        "一蓮托生" to "ichirentakushou", "不撓不屈" to "futoufukutsu", "晴天霹靂" to "seitenhekireki",
        "思い出" to "omoide", "物語" to "monogatari", "始まり" to "hajimari", "終わり" to "owari",
        "悲しみ" to "kanashimi", "喜び" to "yorokobi", "優しさ" to "yasashisa", "寂しさ" to "sabishisa",
        "切なさ" to "setsunasa", "温もり" to "nukumori", "輝き" to "kagayaki", "瞬き" to "mabataki",
        "呟き" to "tsubuyaki", "囁き" to "sasayaki", "足跡" to "ashiato", "指先" to "yubisaki",
        "手のひら" to "tenohira", "心拍数" to "shinpakusuu", "午前零時" to "gozenreiji",
        "真夜中" to "mayonaka", "夕暮れ" to "yuugure", "朝焼け" to "asayake", "夕焼け" to "yuuyake",
        "三日月" to "mikazuki", "流れ星" to "nagareboshi", "一番星" to "ichibanboshi",
        "天の川" to "amanogawa", "太陽系" to "taiyoukei", "平行線" to "heikousen",
        "交差点" to "kousaten", "観覧車" to "kanransha", "飛行機" to "hikouki", "自転車" to "jitensha",
        "新幹線" to "shinkansen", "図書館" to "toshokan", "遊園地" to "yuuenchi", "水族館" to "suizokukan",
        "映画館" to "eigakan", "美術館" to "bijutsukan", "誕生日" to "tanjoubi", "記念日" to "kinenbi",
        "日曜日" to "nichiyoubi", "月曜日" to "getsuyoubi", "火曜日" to "kayoubi", "水曜日" to "suiyoubi",
        "木曜日" to "mokuyoubi", "金曜日" to "kinyoubi", "土曜日" to "doyoubi",
        "夏休み" to "natsuyasumi", "冬休み" to "fuyuyasumi", "春休み" to "haruyasumi", "卒業式" to "sotsugyoushiki",
        "主人公" to "shujinkou", "お姫様" to "ohimesama", "王子様" to "oujisama", "神様" to "kamisama",
        "魔法使い" to "mahoutsukai", "水平線" to "suiheisen", "地平線" to "chiheisen", "流星群" to "ryuuseigun",
        "万華鏡" to "mangekyou", "走馬灯" to "soumatou", "木漏れ日" to "komorebi", "雪景色" to "yukigeshiki",
        "腕時計" to "udedokei", "泣き顔" to "nakigao", "片想い" to "kataomoi", "居場所" to "ibasho",
        "変わら" to "kawara", "変わり" to "kawari", "変わる" to "kawaru", "変わっ" to "kawat",
        "忘れて" to "wasurete", "忘れない" to "wasurenai", "信じて" to "shinjite", "願って" to "negatte",
        "祈って" to "inotte", "待って" to "matte", "走って" to "hashitte", "歩いて" to "aruite",
        "笑って" to "waratte", "泣いて" to "naite", "叫んで" to "sakende", "歌って" to "utatte",
        "踊って" to "odotte", "抱いて" to "daite", "触れて" to "furete", "離れて" to "hanarete",
        "繋いで" to "tsunaide", "守って" to "mamotte", "壊して" to "kowashite", "消えて" to "kiete",
        "輝いて" to "kagayaite", "揺れて" to "yurete", "流れて" to "nagarete", "届いて" to "todoite",
        "探して" to "sagashite", "見つけて" to "mitsukete", "愛して" to "aishite", "恋して" to "koishite",

        // 2-character high-frequency lyric & JLPT compounds
        "世界" to "sekai", "未来" to "mirai", "過去" to "kako", "現在" to "ima", "時間" to "jikan",
        "時代" to "jidai", "永遠" to "eien", "瞬間" to "shunkan", "無限" to "mugen", "有限" to "yuugen",
        "明日" to "ashita", "昨日" to "kinou", "今日" to "kyou", "今夜" to "konya", "今朝" to "kesa",
        "毎日" to "mainichi", "毎晩" to "maiban", "毎年" to "maitoshi", "毎週" to "maishuu",
        "夜空" to "yozora", "星空" to "hoshizora", "青空" to "aozora", "大空" to "oozora",
        "朝日" to "asahi", "夕日" to "yuuhi", "夜明け" to "yoake", "日の出" to "hinode",
        "太陽" to "taiyou", "満月" to "mangetsu", "新月" to "shingetsu", "月光" to "gekkou",
        "流星" to "ryuusei", "星座" to "seiza", "宇宙" to "uchuu", "銀河" to "ginga",
        "地球" to "chikyuu", "惑星" to "wakusei", "彗星" to "suisei", "閃光" to "senkou",
        "笑顔" to "egao", "横顔" to "yokogao", "寝顔" to "negao", "屋根" to "yane",
        "気持ち" to "kimochi", "気分" to "kibun", "想い" to "omoi", "記憶" to "kioku",
        "記録" to "kiroku", "約束" to "yakusoku", "秘密" to "himitsu", "奇跡" to "kiseki",
        "運命" to "unmei", "宿命" to "shukumei", "季節" to "kisetsu", "景色" to "keshiki",
        "風景" to "fuukei", "情景" to "joukei", "一人" to "hitori", "二人" to "futari",
        "三人" to "sannin", "一緒" to "issho", "友達" to "tomodachi", "友人" to "yuujin",
        "親友" to "shinyuu", "仲間" to "nakama", "恋人" to "koibito", "恋愛" to "renai",
        "初恋" to "hatsukoi", "家族" to "kazoku", "両親" to "ryoushin", "兄弟" to "kyoudai",
        "姉妹" to "shimai", "大人" to "otona", "子供" to "kodomo", "少年" to "shounen",
        "少女" to "shoujo", "人間" to "ningen", "人生" to "jinsei", "青春" to "seishun",
        "生命" to "seimei", "名前" to "namae", "言葉" to "kotoba", "台詞" to "serifu",
        "会話" to "kaiwa", "手紙" to "tegami", "電話" to "denwa", "携帯" to "keitai",
        "写真" to "shashin", "映像" to "eizou", "映画" to "eiga", "音楽" to "ongaku",
        "歌声" to "utagoe", "旋律" to "senritsu", "音色" to "neiro", "響き" to "hibiki",
        "鼓動" to "kodou", "呼吸" to "kokyuu", "体温" to "taion", "脈拍" to "myakuhaku",
        "感情" to "kanjou", "愛情" to "aijou", "情熱" to "jounetsu", "衝動" to "shoudou",
        "本能" to "honnou", "理性" to "risei", "本音" to "honne", "建前" to "tatemae",
        "本気" to "honki", "自由" to "jiyuu", "希望" to "kibou", "絶望" to "zetsubou",
        "勇気" to "yuuki", "元気" to "genki", "病気" to "byouki", "孤独" to "kodoku",
        "不安" to "fuan", "安心" to "anshin", "幸せ" to "shiawase", "幸福" to "koufuku",
        "不幸" to "fukou", "強さ" to "tsuyosa", "弱さ" to "yowasa", "本当" to "hontou",
        "真実" to "shinjitsu", "現実" to "genjitsu", "理想" to "risou", "幻想" to "gensou",
        "妄想" to "mousou", "空想" to "kuusou", "夢中" to "muchuu", "悪夢" to "akumu",
        "正夢" to "masayume", "最初" to "saisho", "最後" to "saigo", "全部" to "zenbu",
        "全て" to "subete", "何度" to "nando", "何回" to "nankai", "何時" to "itsu",
        "何故" to "naze", "場所" to "basho", "部屋" to "heya", "教室" to "kyoushitsu",
        "学校" to "gakkou", "高校" to "koukou", "大学" to "daigaku", "都会" to "tokai",
        "都市" to "toshi", "街角" to "machikado", "駅前" to "ekimae", "海辺" to "umibe",
        "海岸" to "kaigan", "砂浜" to "sunahama", "電車" to "densha", "列車" to "ressha",
        "終電" to "shuuden", "始発" to "shihatsu", "時計" to "tokei", "秒針" to "byoushin",
        "指輪" to "yubiwa", "宝石" to "houseki", "結晶" to "kesshou", "魔法" to "mahou",
        "呪文" to "jumon", "悪魔" to "akuma", "天使" to "tenshi", "英雄" to "eiyuu",
        "伝説" to "densetsu", "神話" to "shinwa", "歴史" to "rekishi", "答え" to "kotae",
        "正解" to "seikai", "間違い" to "machigai", "理由" to "riyuu", "意味" to "imi",
        "価値" to "kachi", "正義" to "seigi", "平和" to "heiwa", "戦争" to "sensou",
        "勝利" to "shouri", "敗北" to "haiboku", "挑戦" to "chousen", "冒険" to "bouken",
        "旅立ち" to "tabidachi", "出発" to "shuppatsu", "到着" to "touchaku", "再会" to "saikai",
        "別れ" to "wakare", "出会い" to "deai", "花火" to "hanabi", "雨音" to "amaoto",
        "春風" to "harukaze", "夏空" to "natsuzora", "秋風" to "akikaze", "冬空" to "fuyuzora",
        "残像" to "zanzou", "余韻" to "yoin", "静寂" to "seijaku", "喧騒" to "kensou",
        "暗闇" to "kurayami", "光明" to "koumyou", "夜風" to "yokaze", "潮風" to "shiokaze",
        "限界" to "genkai", "境界" to "kyoukai", "存在" to "sonzai", "証明" to "shoumei",
        "革命" to "kakumei", "進化" to "shinka", "変化" to "henka", "成長" to "seichou",
        "感謝" to "kansha", "謝罪" to "shazai", "後悔" to "koukai", "反省" to "hansei",
        "決意" to "ketsui", "覚悟" to "kakugo", "信念" to "shinnen", "信頼" to "shinrai",
        "裏切り" to "uragiri", "許し" to "yurushi", "痛み" to "itami", "傷跡" to "kizuato",
        "癒やし" to "iyashi", "救い" to "sukui", "天気" to "tenki", "空気" to "kuuki",
        "景色" to "keshiki", "視線" to "shisen", "瞳孔" to "doukou", "微笑" to "hohoemi",
        "吐息" to "toiki", "溜息" to "tameiki", "鼓膜" to "komaku", "心臓" to "shinzou",
        "血管" to "kekkan", "細胞" to "saibou", "記憶" to "kioku", "意識" to "ishiki",
        "無意識" to "muishiki", "精神" to "seishin", "肉体" to "nikutai", "魂" to "tamashii",
        "輪廻" to "rinne", "転生" to "tensei", "覚醒" to "kakusei", "解放" to "kaihou",
        "束縛" to "sokubaku", "支配" to "shihai", "反逆" to "hangyaku", "破壊" to "hakai",
        "創造" to "souzou", "再生" to "saisei", "崩壊" to "houkai", "終焉" to "shuuen",
        "黎明" to "reimei", "黄昏" to "tasogare", "白昼" to "hakuchuu", "深夜" to "shinya",
        "刹那" to "setsuna", "悠久" to "yuukyuu", "彼方" to "kanata", "此方" to "kochira"
    )

    /**
     * Extensive Chinese Hanzi Compound Pinyin Readings (Simplified + Traditional)
     * for natural word spacing and accurate polyphone disambiguation in C-Pop / Mandopop.
     */
    val chineseHanziCompounds: List<Pair<String, String>> = listOf(
        "我爱你" to "wo ai ni", "我愛你" to "wo ai ni", "对不起" to "dui bu qi", "對不起" to "dui bu qi",
        "没关系" to "mei guan xi", "沒關係" to "mei guan xi", "为什么" to "wei shen me", "為什麼" to "wei shen me",
        "全世界" to "quan shi jie", "一辈子" to "yi bei zi", "一輩子" to "yi bei zi",
        "喜欢" to "xi huan", "喜歡" to "xi huan", "忘记" to "wang ji", "忘記" to "wang ji",
        "永远" to "yong yuan", "永遠" to "yong yuan", "思念" to "si nian", "想念" to "xiang nian",
        "温柔" to "wen rou", "溫柔" to "wen rou", "孤单" to "gu dan", "孤單" to "gu dan",
        "孤独" to "gu du", "孤獨" to "gu du", "寂寞" to "ji mo", "幸福" to "xing fu",
        "快乐" to "kuai le", "快樂" to "kuai le", "谢谢" to "xie xie", "謝謝" to "xie xie",
        "再见" to "zai jian", "再見" to "zai jian", "世界" to "shi jie", "未来" to "wei lai",
        "未來" to "wei lai", "过去" to "guo qu", "過去" to "guo qu", "现在" to "xian zai",
        "現在" to "xian zai", "时间" to "shi jian", "時間" to "shi jian", "回忆" to "hui yi",
        "回憶" to "hui yi", "记忆" to "ji yi", "記憶" to "ji yi", "梦想" to "meng xiang",
        "夢想" to "meng xiang", "希望" to "xi wang", "星光" to "xing guang", "星空" to "xing kong",
        "月光" to "yue guang", "阳光" to "yang guang", "陽光" to "yang guang", "太阳" to "tai yang",
        "太陽" to "tai yang", "天空" to "tian kong", "黑夜" to "hei ye", "夜晚" to "ye wan",
        "黎明" to "li ming", "黄昏" to "huang hun", "黃昏" to "huang hun", "春天" to "chun tian",
        "夏天" to "xia tian", "秋天" to "qiu tian", "冬天" to "dong tian", "风雨" to "feng yu",
        "風雨" to "feng yu", "彩虹" to "cai hong", "海洋" to "hai yang", "眼泪" to "yan lei",
        "眼淚" to "yan lei", "微笑" to "wei xiao", "笑容" to "xiao rong", "心痛" to "xin tong",
        "心跳" to "xin tiao", "呼吸" to "hu xi", "拥抱" to "yong bao", "擁抱" to "yong bao",
        "牵手" to "qian shou", "牽手" to "qian shou", "放手" to "fang shou", "离开" to "li kai",
        "離開" to "li kai", "陪伴" to "pei ban", "守护" to "shou hu", "守護" to "shou hu",
        "等待" to "deng dai", "寻找" to "xun zhao", "尋找" to "xun zhao", "遇见" to "yu jian",
        "遇見" to "yu jian", "错过" to "cuo guo", "錯過" to "cuo guo", "相信" to "xiang xin",
        "勇敢" to "yong gan", "坚强" to "jian qiang", "堅強" to "jian qiang", "自由" to "zi you",
        "美丽" to "mei li", "美麗" to "mei li", "浪漫" to "lang man", "甜蜜" to "tian mi",
        "温暖" to "wen nuan", "溫暖" to "wen nuan", "安静" to "an jing", "安靜" to "an jing",
        "秘密" to "mi mi", "奇迹" to "qi ji", "奇蹟" to "qi ji", "命运" to "ming yun",
        "命運" to "ming yun", "缘分" to "yuan fen", "緣分" to "yuan fen", "约定" to "yue ding",
        "約定" to "yue ding", "承诺" to "cheng nuo", "承諾" to "cheng nuo", "声音" to "sheng yin",
        "聲音" to "sheng yin", "音乐" to "yin yue", "音樂" to "yin yue", "旋律" to "xuan lv",
        "歌词" to "ge ci", "歌詞" to "ge ci", "故事" to "gu shi", "青春" to "qing chun",
        "生命" to "sheng ming", "朋友" to "peng you", "恋人" to "lian ren", "戀人" to "lian ren",
        "宝贝" to "bao bei", "寶貝" to "bao bei", "亲爱" to "qin ai", "親愛" to "qin ai",
        "自己" to "zi ji", "我们" to "wo men", "我們" to "wo men", "你们" to "ni men",
        "你們" to "ni men", "他们" to "ta men", "他們" to "ta men", "什么" to "shen me",
        "什麼" to "shen me", "怎么" to "zen me", "怎麼" to "zen me", "如果" to "ru guo",
        "因为" to "yin wei", "因為" to "yin wei", "所以" to "suo yi", "但是" to "dan shi",
        "可是" to "ke shi", "虽然" to "sui ran", "雖然" to "sui ran", "已经" to "yi jing",
        "已經" to "yi jing", "还是" to "hai shi", "還是" to "hai shi", "只是" to "zhi shi",
        "一直" to "yi zhi", "一起" to "yi qi", "一切" to "yi qie", "一样" to "yi yang",
        "一樣" to "yi yang", "知道" to "zhi dao", "明白" to "ming bai", "感觉" to "gan jue",
        "感覺" to "gan jue", "感动" to "gan dong", "感動" to "gan dong", "放弃" to "fang qi",
        "放棄" to "fang qi", "坚持" to "jian chi", "堅持" to "jian chi", "努力" to "nu li"
    )

    /**
     * Expanded Single Japanese Kanji Map (strictly single-Char keys, zero duplicates).
     */
    val japaneseSingleKanjiMap: Map<Char, String> = mapOf(
        // Pronouns & People
        '私' to "watashi", '僕' to "boku", '俺' to "ore", '君' to "kimi", '貴' to "anata", '彼' to "kare", '誰' to "dare",
        '人' to "hito", '男' to "otoko", '女' to "onna", '子' to "ko", '父' to "chichi", '母' to "haha", '兄' to "ani",
        '弟' to "otouto", '姉' to "ane", '妹' to "imouto", '友' to "tomo", '敵' to "teki", '王' to "ou", '神' to "kami",
        '鬼' to "oni", '竜' to "ryuu", '龍' to "ryuu", '鳥' to "tori", '猫' to "neko", '犬' to "inu", '魚' to "sakana",
        '蝶' to "chou", '狼' to "ookami", '狐' to "kitsune", '兎' to "usagi",
        // Emotions & Abstract
        '愛' to "ai", '恋' to "koi", '心' to "kokoro", '夢' to "yume", '命' to "inochi", '魂' to "tamashii", '霊' to "rei",
        '涙' to "namida", '笑' to "wara", '泣' to "na", '叫' to "sake", '怒' to "ika", '悲' to "kana", '喜' to "yoroko",
        '楽' to "tano", '苦' to "kuru", '痛' to "ita", '寂' to "sabi", '好' to "su", '嫌' to "kira", '怖' to "kowa",
        '恐' to "oso", '嘘' to "uso", '真' to "makoto", '正' to "tada", '悪' to "aku", '善' to "zen", '罪' to "tsumi",
        '罰' to "batsu", '毒' to "doku", '薬' to "kusuri", '傷' to "kizu", '血' to "chi", '汗' to "ase", '息' to "iki",
        '声' to "koe", '音' to "oto", '歌' to "uta", '詩' to "uta", '曲' to "kyoku", '舞' to "mai", '踊' to "odo",
        // Nature & Sky
        '空' to "sora", '星' to "hoshi", '月' to "tsuki", '日' to "hi", '陽' to "hi", '夜' to "yoru", '朝' to "asa",
        '昼' to "hiru", '夕' to "yuu", '晩' to "ban", '今' to "ima", '時' to "toki", '年' to "toshi", '週' to "shuu",
        '春' to "haru", '夏' to "natsu", '秋' to "aki", '冬' to "fuyu", '風' to "kaze", '雨' to "ame", '雪' to "yuki",
        '雲' to "kumo", '霧' to "kiri", '霞' to "kasumi", '霜' to "shimo", '露' to "tsuyu", '雷' to "kaminari", '嵐' to "arashi",
        '虹' to "niji", '海' to "umi", '波' to "nami", '潮' to "shio", '浜' to "hama", '島' to "shima", '山' to "yama",
        '川' to "kawa", '河' to "kawa", '湖' to "mizuumi", '池' to "ike", '滝' to "taki", '泉' to "izumi", '谷' to "tani",
        '森' to "mori", '林' to "hayashi", '木' to "ki", '樹' to "ki", '枝' to "eda", '葉' to "ha", '根' to "ne",
        '花' to "hana", '桜' to "sakura", '薔' to "bara", '菊' to "kiku", '草' to "kusa", '種' to "tane", '実' to "mi",
        '火' to "hi", '炎' to "honoo", '煙' to "kemuri", '灰' to "hai", '水' to "mizu", '氷' to "koori", '土' to "tsuchi",
        '砂' to "suna", '石' to "ishi", '岩' to "iwa", '鉄' to "tetsu", '金' to "kin", '銀' to "gin", '玉' to "tama",
        '光' to "hikari", '輝' to "kagaya", '明' to "aka", '暗' to "kura", '闇' to "yami", '影' to "kage",
        // Colors
        '色' to "iro", '白' to "shiro", '黒' to "kuro", '赤' to "aka", '紅' to "kurenai", '朱' to "aka", '青' to "ao",
        '蒼' to "ao", '碧' to "ao", '藍' to "ai", '黄' to "ki", '緑' to "midori", '翠' to "midori", '紫' to "murasaki",
        '桃' to "momo", '茶' to "cha",
        // Body
        '目' to "me", '瞳' to "hitomi", '耳' to "mimi", '鼻' to "hana", '口' to "kuchi", '唇' to "kuchibiru", '歯' to "ha",
        '舌' to "shita", '顔' to "kao", '頭' to "atama", '髪' to "kami", '首' to "kubi", '肩' to "kata", '腕' to "ude",
        '手' to "te", '指' to "yubi", '爪' to "tsume", '胸' to "mune", '腹' to "hara", '背' to "se", '腰' to "koshi",
        '足' to "ashi", '脚' to "ashi", '膝' to "hiza", '骨' to "hone", '肌' to "hada", '体' to "karada", '身' to "mi",
        '羽' to "hane", '翼' to "tsubasa",
        // Verbs & Actions
        '見' to "mi", '観' to "mi", '視' to "mi", '聞' to "ki", '聴' to "ki", '言' to "i", '語' to "kata", '話' to "hana",
        '思' to "omo", '想' to "omo", '考' to "kanga", '感' to "kan", '知' to "shi", '分' to "wa", '解' to "to",
        '忘' to "wasu", '覚' to "obo", '信' to "shin", '疑' to "utaga", '願' to "nega", '祈' to "ino", '望' to "nozo",
        '待' to "ma", '会' to "a", '逢' to "a", '行' to "i", '来' to "ku", '帰' to "kae", '戻' to "modo", '去' to "sa",
        '走' to "hashi", '歩' to "aru", '駆' to "ka", '飛' to "to", '跳' to "to", '泳' to "oyo", '登' to "nobo",
        '落' to "o", '降' to "fu", '沈' to "shizu", '浮' to "u", '立' to "ta", '座' to "suwa", '寝' to "ne", '眠' to "nemu",
        '起' to "o", '醒' to "sa", '生' to "i", '死' to "shi", '殺' to "koro", '育' to "soda",
        '開' to "hira", '閉' to "to", '触' to "fu", '抱' to "da", '離' to "hana", '繋' to "tsuna", '結' to "musu",
        '守' to "mamo", '護' to "mamo", '助' to "tasu", '救' to "suku", '壊' to "kowa", '砕' to "kuda", '破' to "yabu",
        '消' to "ki", '燃' to "mo", '焼' to "ya", '溶' to "to", '凍' to "koo", '濡' to "nu", '乾' to "kawa",
        '揺' to "yu", '震' to "furu", '流' to "naga", '届' to "todo", '探' to "saga", '捜' to "saga", '求' to "moto",
        '失' to "ushina", '逃' to "ni", '追' to "o", '捕' to "tsuka", '掴' to "tsuka", '握' to "nigi",
        '押' to "o", '引' to "hi", '投' to "na", '打' to "u", '撃' to "u", '斬' to "ki", '切' to "ki", '刺' to "sa",
        '作' to "tsuku", '創' to "tsuku", '描' to "ega", '書' to "ka", '読' to "yo", '学' to "mana", '教' to "oshi",
        '遊' to "aso", '働' to "hatara", '休' to "yasu", '戦' to "tataka", '勝' to "ka", '負' to "ma",
        '変' to "ka", '続' to "tsuzu", '始' to "haji", '終' to "o", '残' to "noko", '越' to "ko",
        '超' to "ko", '渡' to "wata", '通' to "too", '進' to "susu", '止' to "to", '動' to "ugo", '回' to "mawa",
        '廻' to "megu", '巡' to "megu", '迷' to "mayo", '悩' to "naya", '困' to "koma", '驚' to "odoro", '選' to "era",
        '決' to "ki", '許' to "yuru", '謝' to "ayama", '憎' to "niku", '恨' to "ura", '羨' to "uraya",
        '誇' to "hoko", '恥' to "ha", '隠' to "kaku", '示' to "shime", '伝' to "tsuta", '呼' to "yo",
        '答' to "kota", '問' to "to", '買' to "ka", '売' to "u", '食' to "ta", '飲' to "no", '吸' to "su", '吐' to "ha",
        // Places, Objects & Numbers
        '道' to "michi", '路' to "michi", '街' to "machi", '町' to "machi", '村' to "mura", '国' to "kuni", '都' to "miyako",
        '家' to "ie", '室' to "heya", '窓' to "mado", '扉' to "tobira", '門' to "mon", '壁' to "kabe", '床' to "yuka",
        '橋' to "hashi", '駅' to "eki", '港' to "minato", '船' to "fune", '車' to "kuruma", '鐘' to "kane",
        '鏡' to "kagami", '鍵' to "kagi", '傘' to "kasa", '靴' to "kutsu", '服' to "fuku", '糸' to "ito", '針' to "hari",
        '剣' to "ken", '刀' to "katana", '銃' to "juu", '盾' to "tate", '矢' to "ya", '弓' to "yumi", '旗' to "hata",
        '本' to "hon", '紙' to "kami", '筆' to "fude", '絵' to "e", '箱' to "hako", '瓶' to "bin", '杯' to "hai",
        '天' to "ten", '地' to "chi", '世' to "yo", '界' to "kai", '東' to "higashi", '西' to "nishi", '南' to "minami",
        '北' to "kita", '上' to "ue", '下' to "shita", '左' to "hidari", '右' to "migi", '前' to "mae", '後' to "ushiro",
        '中' to "naka", '外' to "soto", '内' to "uchi", '間' to "aida", '隣' to "tonari", '奥' to "oku", '端' to "hashi",
        '一' to "ichi", '二' to "ni", '三' to "san", '四' to "yon", '五' to "go", '六' to "roku", '七' to "nana",
        '八' to "hachi", '九' to "kyuu", '十' to "juu", '百' to "hyaku", '千' to "sen", '万' to "man", '億' to "oku",
        '零' to "zero", '半' to "han", '何' to "nani", '全' to "sube", '無' to "mu", '有' to "a",
        // Adjectives
        '新' to "atara", '古' to "furu", '高' to "taka", '低' to "hiku", '長' to "naga", '短' to "mijika",
        '遠' to "too", '近' to "chika", '広' to "hiro", '狭' to "sema", '大' to "oo", '小' to "chii",
        '多' to "oo", '少' to "suku", '強' to "tsuyo", '弱' to "yowa", '重' to "omo", '軽' to "karu",
        '深' to "fuka", '浅' to "asa", '厚' to "atsu", '薄' to "usu", '熱' to "atsu", '暑' to "atsu",
        '冷' to "tsume", '寒' to "samu", '暖' to "atata", '温' to "atata", '涼' to "suzu", '甘' to "ama",
        '辛' to "kara", '酸' to "su", '優' to "yasa", '美' to "utsuku", '麗' to "uruwa",
        '清' to "kiyo", '純' to "jun", '淡' to "awa", '濃' to "ko", '鮮' to "azaya", '眩' to "mabu",
        '儚' to "hakana", '脆' to "moro", '鋭' to "surudo", '鈍' to "nibu", '速' to "haya", '早' to "haya",
        '遅' to "oso", '静' to "shizu", '騒' to "sawa", '激' to "hage", '穏' to "oda", '柔' to "yawa",
        '硬' to "kata", '固' to "kata", '丸' to "maru", '細' to "hoso", '太' to "futo", '若' to "waka", '老' to "o"
    )

    /**
     * Expanded Chinese Hanzi Pinyin Map (Simplified + Traditional, strictly single-Char keys).
     * Any character beyond this map is automatically handled offline by Android ICU `Han-Latin`.
     */
    val chineseHanziPinyinMap: Map<Char, String> = mapOf(
        '我' to "wo", '你' to "ni", '妳' to "ni", '他' to "ta", '她' to "ta", '它' to "ta", '们' to "men", '們' to "men",
        '的' to "de", '地' to "de", '得' to "de", '是' to "shi", '不' to "bu", '了' to "le", '在' to "zai", '有' to "you",
        '人' to "ren", '这' to "zhe", '這' to "zhe", '那' to "na", '中' to "zhong", '大' to "da", '小' to "xiao",
        '来' to "lai", '來' to "lai", '上' to "shang", '下' to "xia", '个' to "ge", '個' to "ge", '到' to "dao",
        '说' to "shuo", '說' to "shuo", '要' to "yao", '就' to "jiu", '出' to "chu", '会' to "hui", '會' to "hui",
        '可' to "ke", '以' to "yi", '也' to "ye", '和' to "he", '与' to "yu", '與' to "yu", '都' to "dou",
        '没' to "mei", '沒' to "mei", '很' to "hen", '好' to "hao", '想' to "xiang", '念' to "nian",
        '爱' to "ai", '愛' to "ai", '恋' to "lian", '戀' to "lian", '心' to "xin", '情' to "qing", '意' to "yi",
        '梦' to "meng", '夢' to "meng", '醒' to "xing", '睡' to "shui", '天' to "tian", '空' to "kong",
        '星' to "xing", '辰' to "chen", '月' to "yue", '亮' to "liang", '夜' to "ye", '晚' to "wan", '晨' to "chen",
        '风' to "feng", '風' to "feng", '雨' to "yu", '雪' to "xue", '霜' to "shuang", '雾' to "wu", '霧' to "wu",
        '云' to "yun", '雲' to "yun", '雷' to "lei", '电' to "dian", '電' to "dian", '虹' to "hong",
        '海' to "hai", '洋' to "yang", '浪' to "lang", '潮' to "chao", '山' to "shan", '川' to "chuan",
        '河' to "he", '江' to "jiang", '湖' to "hu", '水' to "shui", '火' to "huo", '冰' to "bing", '土' to "tu",
        '花' to "hua", '草' to "cao", '树' to "shu", '樹' to "shu", '叶' to "ye", '葉' to "ye", '林' to "lin",
        '光' to "guang", '芒' to "mang", '影' to "ying", '暗' to "an", '闪' to "shan", '閃' to "shan",
        '泪' to "lei", '淚' to "lei", '笑' to "xiao", '哭' to "ku", '痛' to "tong", '伤' to "shang", '傷' to "shang",
        '甜' to "tian", '苦' to "ku", '酸' to "suan", '辣' to "la", '美' to "mei", '丽' to "li", '麗' to "li",
        '真' to "zhen", '假' to "jia", '对' to "dui", '對' to "dui", '错' to "cuo", '錯' to "cuo",
        '看' to "kan", '见' to "jian", '見' to "jian", '望' to "wang", '听' to "ting", '聽' to "ting",
        '闻' to "wen", '聞' to "wen", '走' to "zou", '跑' to "pao", '跳' to "tiao", '飞' to "fei", '飛' to "fei",
        '回' to "hui", '去' to "qu", '留' to "liu", '停' to "ting", '等' to "deng", '待' to "dai",
        '找' to "zhao", '寻' to "xun", '尋' to "xun", '给' to "gei", '給' to "gei", '送' to "song",
        '让' to "rang", '讓' to "rang", '把' to "ba", '被' to "bei", '为' to "wei", '為' to "wei",
        '什' to "shen", '么' to "me", '麼' to "me", '怎' to "zen", '样' to "yang", '樣' to "yang",
        '谁' to "shei", '誰' to "shei", '哪' to "na", '里' to "li", '裡' to "li", '儿' to "er", '兒' to "er",
        '时' to "shi", '時' to "shi", '间' to "jian", '間' to "jian", '候' to "hou", '刻' to "ke", '秒' to "miao",
        '分' to "fen", '年' to "nian", '岁' to "sui", '歲' to "sui", '春' to "chun", '夏' to "xia", '秋' to "qiu", '冬' to "dong",
        '世' to "shi", '界' to "jie", '永' to "yong", '远' to "yuan", '遠' to "yuan", '恒' to "heng", '恆' to "heng",
        '一' to "yi", '二' to "er", '两' to "liang", '兩' to "liang", '三' to "san", '四' to "si", '五' to "wu",
        '六' to "liu", '七' to "qi", '八' to "ba", '九' to "jiu", '十' to "shi", '百' to "bai", '千' to "qian",
        '万' to "wan", '萬' to "wan", '亿' to "yi", '億' to "yi", '零' to "ling", '半' to "ban",
        '生' to "sheng", '命' to "ming", '活' to "huo", '死' to "si", '老' to "lao", '少' to "shao",
        '手' to "shou", '指' to "zhi", '眼' to "yan", '睛' to "jing", '眸' to "mou", '脸' to "lian", '臉' to "lian",
        '唇' to "chun", '吻' to "wen", '发' to "fa", '髮' to "fa", '肩' to "jian", '背' to "bei", '抱' to "bao",
        '拥' to "yong", '擁' to "yong", '牵' to "qian", '牽' to "qian", '放' to "fang", '抓' to "zhua", '握' to "wo",
        '声' to "sheng", '聲' to "sheng", '音' to "yin", '歌' to "ge", '曲' to "qu", '唱' to "chang", '舞' to "wu",
        '路' to "lu", '街' to "jie", '道' to "dao", '桥' to "qiao", '橋' to "qiao", '门' to "men", '門' to "men",
        '窗' to "chuang", '房' to "fang", '家' to "jia", '城' to "cheng", '市' to "shi", '国' to "guo", '國' to "guo",
        '明' to "ming", '白' to "bai", '黑' to "hei", '红' to "hong", '紅' to "hong", '蓝' to "lan", '藍' to "lan",
        '绿' to "lv", '綠' to "lv", '黄' to "huang", '黃' to "huang", '紫' to "zi", '粉' to "fen", '灰' to "hui",
        '金' to "jin", '银' to "yin", '銀' to "yin", '太' to "tai", '阳' to "yang", '陽' to "yang",
        '温' to "wen", '溫' to "wen", '暖' to "nuan", '热' to "re", '熱' to "re", '冷' to "leng", '凉' to "liang", '涼' to "liang",
        '孤' to "gu", '独' to "du", '獨' to "du", '寂' to "ji", '寞' to "mo", '安' to "an", '静' to "jing", '靜' to "jing",
        '幸' to "xing", '福' to "fu", '快' to "kuai", '乐' to "le", '樂' to "le", '喜' to "xi", '欢' to "huan", '歡' to "huan",
        '忘' to "wang", '记' to "ji", '記' to "ji", '忆' to "yi", '憶' to "yi", '着' to "zhe", '著' to "zhe",
        '过' to "guo", '過' to "guo", '还' to "hai", '還' to "hai", '再' to "zai", '又' to "you", '仍' to "reng",
        '因' to "yin", '所' to "suo", '但' to "dan", '却' to "que", '卻' to "que", '如' to "ru", '果' to "guo",
        '只' to "zhi", '能' to "neng", '愿' to "yuan", '願' to "yuan", '希' to "xi", '陪' to "pei", '伴' to "ban",
        '身' to "shen", '边' to "bian", '邊' to "bian", '旁' to "pang", '外' to "wai", '内' to "nei", '內' to "nei",
        '前' to "qian", '后' to "hou", '後' to "hou", '左' to "zuo", '右' to "you", '东' to "dong", '東' to "dong",
        '西' to "xi", '南' to "nan", '北' to "bei", '开' to "kai", '開' to "kai", '关' to "guan", '關' to "guan",
        '始' to "shi", '结' to "jie", '結' to "jie", '束' to "shu", '终' to "zhong", '終' to "zhong",
        '变' to "bian", '變' to "bian", '化' to "hua", '成' to "cheng", '长' to "zhang", '長' to "chang",
        '短' to "duan", '高' to "gao", '低' to "di", '深' to "shen", '浅' to "qian", '淺' to "qian",
        '重' to "zhong", '轻' to "qing", '輕' to "qing", '强' to "qiang", '強' to "qiang", '弱' to "ruo",
        '新' to "xin", '旧' to "jiu", '舊' to "jiu", '早' to "zao", '慢' to "man", '急' to "ji",
        '难' to "nan", '難' to "nan", '易' to "yi", '多' to "duo", '全' to "quan", '部' to "bu", '每' to "mei",
        '无' to "wu", '無' to "wu", '非' to "fei", '常' to "chang", '最' to "zui", '更' to "geng",
        '请' to "qing", '請' to "qing", '谢' to "xie", '謝' to "xie", '别' to "bie", '別' to "bie", '离' to "li", '離' to "li",
        '聚' to "ju", '散' to "san", '遇' to "yu", '缘' to "yuan", '緣' to "yuan", '份' to "fen", '约' to "yue", '約' to "yue",
        '定' to "ding", '守' to "shou", '护' to "hu", '護' to "hu", '信' to "xin", '仰' to "yang",
        '勇' to "yong", '敢' to "gan", '怕' to "pa", '叹' to "tan", '嘆' to "tan",
        '问' to "wen", '問' to "wen", '答' to "da", '懂' to "dong", '知' to "zhi", '觉' to "jue", '覺' to "jue",
        '感' to "gan", '受' to "shou", '触' to "chu", '觸' to "chu", '碰' to "peng", '碎' to "sui", '破' to "po",
        '翔' to "xiang", '落' to "luo", '坠' to "zhui", '墜' to "zhui", '升' to "sheng", '起' to "qi"
    )

    /**
     * Convenience full-line CJK transliterator that greedily matches multi-character compounds first
     * (Japanese or Chinese depending on context) and falls back to single-char + Android ICU.
     */
    fun transliterateCjkLine(line: String, preferJapanese: Boolean): String {
        if (line.isBlank()) return ""
        val compounds = if (preferJapanese) japaneseKanjiCompounds else chineseHanziCompounds
        val out = StringBuilder()
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            if (ch.code in 0x4E00..0x9FFF) {
                var matched = false
                for ((word, reading) in compounds) {
                    if (line.startsWith(word, i)) {
                        if (out.isNotEmpty() && out.last().isLetter()) out.append(' ')
                        out.append(reading)
                        i += word.length
                        matched = true
                        break
                    }
                }
                if (matched) continue

                val single = if (preferJapanese) {
                    japaneseSingleKanjiMap[ch]
                        ?: chineseHanziPinyinMap[ch]
                        ?: transliterateHanViaIcu(ch.toString()).takeIf { it.isNotBlank() }
                } else {
                    chineseHanziPinyinMap[ch]
                        ?: transliterateHanViaIcu(ch.toString()).takeIf { it.isNotBlank() }
                        ?: japaneseSingleKanjiMap[ch]
                }
                if (single != null) {
                    if (out.isNotEmpty() && out.last().isLetter()) out.append(' ')
                    out.append(single)
                } else {
                    out.append(ch)
                }
            } else {
                out.append(ch)
            }
            i++
        }
        return out.toString().replace(Regex("\\s+"), " ").trim()
    }
}
