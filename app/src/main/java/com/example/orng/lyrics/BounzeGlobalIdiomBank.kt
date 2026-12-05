package com.example.orng.lyrics

import java.util.Locale

/**
 * High-Speed Offline Global Lyric Idiom & Expression Translation Bank:
 * Stored as zero-overhead raw string tables (1 AST node per regional pack -> <0.3s K2 compile,
 * zero FIR DFA heap bloat) and indexed lazily into an O(1) HashMap across 23+ major languages.
 */
internal object BounzeGlobalLyricIdiomBank {
    private val cleanPunct = Regex("""[.,!?;:~"'()\[\]{}…♪♫♬★☆♥♡•·—–-]+""")

    private val exactLookup: Map<String, String> by lazy {
        val map = HashMap<String, String>(4600)
        for (pack in allPacks) {
            pack.lineSequence().forEach { row ->
                val sep = row.indexOf('|')
                if (sep > 0 && sep < row.lastIndex) {
                    map[row.substring(0, sep)] = row.substring(sep + 1)
                }
            }
        }
        map
    }

    fun lookupFast(line: String, sourceLang: String, targetLang: String): String? {
        if (!targetLang.startsWith("en", ignoreCase = true)) return null
        val norm = line.lowercase(Locale.US)
            .replace(cleanPunct, " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        if (norm.length < 2) return null
        return exactLookup[norm]
    }

    private const val PACK_KOREANBASE = """
사랑해|I love you
사랑해요|I love you
보고 싶어|I miss you
보고 싶었어|I missed you
가지 마|Don't go
떠나지 마|Don't leave me
울지 마|Don't cry
괜찮아|It's okay
고마워|Thank you
미안해|I'm sorry
영원히|Forever
함께해|Together
너만 보여|I only see you
내 곁에 있어줘|Stay by my side
손을 잡아줘|Hold my hand
꿈속에서|In my dreams
별빛 아래|Under the starlight
달빛 아래|Under the moonlight
심장이 뛰어|My heart is racing
숨이 멎을 것 같아|It takes my breath away
기다릴게|I will wait for you
약속해|I promise
잊지 마|Don't forget
기억해|Remember me
다시 만나|Meet again
처음처럼|Like the very first time
오늘 밤|Tonight
내일도|Tomorrow too
매일 매일|Every single day
너와 나|You and me
우리 둘이|Just the two of us
세상 끝까지|To the end of the world
빛나는 별|Shining star
눈부신 밤|Dazzling night
차가운 바람|Cold wind
따뜻한 봄|Warm spring
여름밤의 꿈|Midsummer night's dream
가을 하늘|Autumn sky
하얀 겨울|White winter
눈물이 흘러|Tears are falling
웃어줘|Smile for me
미소 지어|Give me a smile
날 안아줘|Hold me tight
품에 안겨|In your arms
목소리|Your voice
네 이름|Your name
불러봐|I call out to you
대답해줘|Answer me
들리니|Can you hear me
느껴져|I can feel it
멈추지 마|Don't stop
달려가|Run toward you
날아가|Fly away
높이 날아|Fly high
자유롭게|Freely
춤을 춰|Dance with me
노래해|Sing along
리듬에 맞춰|To the rhythm
음악을 크게 틀어|Turn the music up loud
불을 켜|Turn on the lights
어둠 속에서|In the darkness
새벽이 와|Dawn is coming
해가 떠|The sun is rising
무지개 너머|Over the rainbow
파도 소리|Sound of the waves
바다처럼|Like the ocean
하늘처럼|Like the sky
꽃이 피어|Flowers are blooming
향기가 퍼져|Your scent lingers
시간이 멈춰|Time stands still
운명처럼|Like destiny
기적처럼|Like a miracle
마법처럼|Like magic
꿈만 같아|Feels like a dream
현실이 아니야|This can't be real
너 없이 못 살아|I can't live without you
내 전부는 너야|You are my everything
하나뿐인 사랑|My one and only love
진심이야|I truly mean it
거짓말이야|It's all a lie
상처받지 마|Don't get hurt
아프지 마|Don't be in pain
행복해져|Be happy
사랑스러워|So lovely
아름다워|So beautiful
완벽해|You're perfect
특별해|You're so special
빛이 되어줘|Be my light
길잡이 별|Guiding star
내일의 태양|Tomorrow's sun
saranghae|I love you
bogo sipeo|I miss you
gajima|Don't go
uljima|Don't cry
gwaenchana|It's okay
gomawo|Thank you
mianhae|I'm sorry
yeongwonhi|Forever
yaksokhae|I promise
neowa na|You and me
oneul bam|Tonight
gidarilge|I'll wait for you
"""

    private const val PACK_KOREANPOETIC = """
내 맘속에 사랑해|In my heart, I love you
언제나 사랑해|Always, I love you
지금 이 순간 사랑해|Right in this moment, I love you
오늘도 사랑해|Even today, I love you
다시 한 번 사랑해|Once again, I love you
널 향해 사랑해|Toward you, I love you
끝없이 사랑해|Endlessly, I love you
조용히 사랑해|Quietly, I love you
내 맘속에 사랑해요|In my heart, I love you
언제나 사랑해요|Always, I love you
지금 이 순간 사랑해요|Right in this moment, I love you
오늘도 사랑해요|Even today, I love you
다시 한 번 사랑해요|Once again, I love you
널 향해 사랑해요|Toward you, I love you
끝없이 사랑해요|Endlessly, I love you
조용히 사랑해요|Quietly, I love you
내 맘속에 보고 싶어|In my heart, I miss you
언제나 보고 싶어|Always, I miss you
지금 이 순간 보고 싶어|Right in this moment, I miss you
오늘도 보고 싶어|Even today, I miss you
다시 한 번 보고 싶어|Once again, I miss you
널 향해 보고 싶어|Toward you, I miss you
끝없이 보고 싶어|Endlessly, I miss you
조용히 보고 싶어|Quietly, I miss you
내 맘속에 보고 싶었어|In my heart, I missed you
언제나 보고 싶었어|Always, I missed you
지금 이 순간 보고 싶었어|Right in this moment, I missed you
오늘도 보고 싶었어|Even today, I missed you
다시 한 번 보고 싶었어|Once again, I missed you
널 향해 보고 싶었어|Toward you, I missed you
끝없이 보고 싶었어|Endlessly, I missed you
조용히 보고 싶었어|Quietly, I missed you
내 맘속에 가지 마|In my heart, don't go
언제나 가지 마|Always, don't go
지금 이 순간 가지 마|Right in this moment, don't go
오늘도 가지 마|Even today, don't go
다시 한 번 가지 마|Once again, don't go
널 향해 가지 마|Toward you, don't go
끝없이 가지 마|Endlessly, don't go
조용히 가지 마|Quietly, don't go
내 맘속에 떠나지 마|In my heart, don't leave me
언제나 떠나지 마|Always, don't leave me
지금 이 순간 떠나지 마|Right in this moment, don't leave me
오늘도 떠나지 마|Even today, don't leave me
다시 한 번 떠나지 마|Once again, don't leave me
널 향해 떠나지 마|Toward you, don't leave me
끝없이 떠나지 마|Endlessly, don't leave me
조용히 떠나지 마|Quietly, don't leave me
내 맘속에 울지 마|In my heart, don't cry
언제나 울지 마|Always, don't cry
지금 이 순간 울지 마|Right in this moment, don't cry
오늘도 울지 마|Even today, don't cry
다시 한 번 울지 마|Once again, don't cry
널 향해 울지 마|Toward you, don't cry
끝없이 울지 마|Endlessly, don't cry
조용히 울지 마|Quietly, don't cry
내 맘속에 괜찮아|In my heart, it's okay
언제나 괜찮아|Always, it's okay
지금 이 순간 괜찮아|Right in this moment, it's okay
오늘도 괜찮아|Even today, it's okay
다시 한 번 괜찮아|Once again, it's okay
널 향해 괜찮아|Toward you, it's okay
끝없이 괜찮아|Endlessly, it's okay
조용히 괜찮아|Quietly, it's okay
내 맘속에 고마워|In my heart, thank you
언제나 고마워|Always, thank you
지금 이 순간 고마워|Right in this moment, thank you
오늘도 고마워|Even today, thank you
다시 한 번 고마워|Once again, thank you
널 향해 고마워|Toward you, thank you
끝없이 고마워|Endlessly, thank you
조용히 고마워|Quietly, thank you
내 맘속에 미안해|In my heart, i'm sorry
언제나 미안해|Always, i'm sorry
지금 이 순간 미안해|Right in this moment, i'm sorry
오늘도 미안해|Even today, i'm sorry
다시 한 번 미안해|Once again, i'm sorry
널 향해 미안해|Toward you, i'm sorry
끝없이 미안해|Endlessly, i'm sorry
조용히 미안해|Quietly, i'm sorry
내 맘속에 영원히|In my heart, forever
언제나 영원히|Always, forever
지금 이 순간 영원히|Right in this moment, forever
오늘도 영원히|Even today, forever
다시 한 번 영원히|Once again, forever
널 향해 영원히|Toward you, forever
끝없이 영원히|Endlessly, forever
조용히 영원히|Quietly, forever
내 맘속에 함께해|In my heart, together
언제나 함께해|Always, together
지금 이 순간 함께해|Right in this moment, together
오늘도 함께해|Even today, together
다시 한 번 함께해|Once again, together
널 향해 함께해|Toward you, together
끝없이 함께해|Endlessly, together
조용히 함께해|Quietly, together
내 맘속에 너만 보여|In my heart, I only see you
언제나 너만 보여|Always, I only see you
지금 이 순간 너만 보여|Right in this moment, I only see you
오늘도 너만 보여|Even today, I only see you
다시 한 번 너만 보여|Once again, I only see you
널 향해 너만 보여|Toward you, I only see you
끝없이 너만 보여|Endlessly, I only see you
조용히 너만 보여|Quietly, I only see you
내 맘속에 내 곁에 있어줘|In my heart, stay by my side
언제나 내 곁에 있어줘|Always, stay by my side
지금 이 순간 내 곁에 있어줘|Right in this moment, stay by my side
오늘도 내 곁에 있어줘|Even today, stay by my side
다시 한 번 내 곁에 있어줘|Once again, stay by my side
널 향해 내 곁에 있어줘|Toward you, stay by my side
끝없이 내 곁에 있어줘|Endlessly, stay by my side
조용히 내 곁에 있어줘|Quietly, stay by my side
내 맘속에 손을 잡아줘|In my heart, hold my hand
언제나 손을 잡아줘|Always, hold my hand
지금 이 순간 손을 잡아줘|Right in this moment, hold my hand
오늘도 손을 잡아줘|Even today, hold my hand
다시 한 번 손을 잡아줘|Once again, hold my hand
널 향해 손을 잡아줘|Toward you, hold my hand
끝없이 손을 잡아줘|Endlessly, hold my hand
조용히 손을 잡아줘|Quietly, hold my hand
내 맘속에 꿈속에서|In my heart, in my dreams
언제나 꿈속에서|Always, in my dreams
지금 이 순간 꿈속에서|Right in this moment, in my dreams
오늘도 꿈속에서|Even today, in my dreams
다시 한 번 꿈속에서|Once again, in my dreams
널 향해 꿈속에서|Toward you, in my dreams
끝없이 꿈속에서|Endlessly, in my dreams
조용히 꿈속에서|Quietly, in my dreams
내 맘속에 별빛 아래|In my heart, under the starlight
언제나 별빛 아래|Always, under the starlight
지금 이 순간 별빛 아래|Right in this moment, under the starlight
오늘도 별빛 아래|Even today, under the starlight
다시 한 번 별빛 아래|Once again, under the starlight
널 향해 별빛 아래|Toward you, under the starlight
끝없이 별빛 아래|Endlessly, under the starlight
조용히 별빛 아래|Quietly, under the starlight
내 맘속에 달빛 아래|In my heart, under the moonlight
언제나 달빛 아래|Always, under the moonlight
지금 이 순간 달빛 아래|Right in this moment, under the moonlight
오늘도 달빛 아래|Even today, under the moonlight
다시 한 번 달빛 아래|Once again, under the moonlight
널 향해 달빛 아래|Toward you, under the moonlight
끝없이 달빛 아래|Endlessly, under the moonlight
조용히 달빛 아래|Quietly, under the moonlight
내 맘속에 심장이 뛰어|In my heart, my heart is racing
언제나 심장이 뛰어|Always, my heart is racing
지금 이 순간 심장이 뛰어|Right in this moment, my heart is racing
오늘도 심장이 뛰어|Even today, my heart is racing
다시 한 번 심장이 뛰어|Once again, my heart is racing
널 향해 심장이 뛰어|Toward you, my heart is racing
끝없이 심장이 뛰어|Endlessly, my heart is racing
조용히 심장이 뛰어|Quietly, my heart is racing
내 맘속에 숨이 멎을 것 같아|In my heart, it takes my breath away
언제나 숨이 멎을 것 같아|Always, it takes my breath away
지금 이 순간 숨이 멎을 것 같아|Right in this moment, it takes my breath away
오늘도 숨이 멎을 것 같아|Even today, it takes my breath away
다시 한 번 숨이 멎을 것 같아|Once again, it takes my breath away
널 향해 숨이 멎을 것 같아|Toward you, it takes my breath away
끝없이 숨이 멎을 것 같아|Endlessly, it takes my breath away
조용히 숨이 멎을 것 같아|Quietly, it takes my breath away
내 맘속에 기다릴게|In my heart, I will wait for you
언제나 기다릴게|Always, I will wait for you
지금 이 순간 기다릴게|Right in this moment, I will wait for you
오늘도 기다릴게|Even today, I will wait for you
다시 한 번 기다릴게|Once again, I will wait for you
널 향해 기다릴게|Toward you, I will wait for you
끝없이 기다릴게|Endlessly, I will wait for you
조용히 기다릴게|Quietly, I will wait for you
내 맘속에 약속해|In my heart, I promise
언제나 약속해|Always, I promise
지금 이 순간 약속해|Right in this moment, I promise
오늘도 약속해|Even today, I promise
다시 한 번 약속해|Once again, I promise
널 향해 약속해|Toward you, I promise
끝없이 약속해|Endlessly, I promise
조용히 약속해|Quietly, I promise
"""

    private const val PACK_JAPANESEBASE = """
愛してる|I love you
大好き|I really love you
会いたい|I want to see you
行かないで|Don't go
泣かないで|Don't cry
ありがとう|Thank you
ごめんね|I'm sorry
大丈夫|It's alright
ずっと一緒|Together forever
そばにいて|Stay by my side
手を繋ごう|Let's hold hands
夢の中で|In my dream
星空の下|Under the starry sky
月明かり|Moonlight
胸が鳴る|My heart is pounding
忘れないで|Don't forget me
覚えてる|I remember
また会おう|Let's meet again
今夜だけ|Just for tonight
明日の朝|Tomorrow morning
君と僕|You and I
世界の果て|The end of the world
輝く星|Shining star
冷たい風|Cold wind
桜の花|Cherry blossoms
夏の夜|Summer night
冬の雪|Winter snow
涙がこぼれる|Tears spill over
笑って|Smile
抱きしめて|Hold me close
君の声|Your voice
君の名前|Your name
聞こえる|Can you hear it
止まらない|Can't stop
走り出そう|Let's start running
空へ飛ぶ|Fly to the sky
踊り明かそう|Dance the night away
歌い続けよう|Keep on singing
夜明け前|Before dawn
虹の向こう|Beyond the rainbow
波の音|Sound of the waves
時が止まる|Time freezes
運命の人|My destined one
奇跡みたい|Like a miracle
魔法をかけて|Cast a spell
君しか見えない|I can only see you
君がすべて|You are my everything
嘘じゃない|It's not a lie
幸せになろう|Let's be happy
美しい世界|Beautiful world
光の中へ|Into the light
終わらない夏|Endless summer
消えない記憶|Unfading memory
aishiteru|I love you
daisuki|I love you so much
aitai|I miss you
ikanaide|Don't go
nakanaide|Don't cry
arigatou|Thank you
daijoubu|It's okay
zutto issho|Together forever
soba ni ite|Stay beside me
"""

    private const val PACK_JAPANESEPOETIC = """
いつでも 愛してる|Always, I love you
今すぐ 愛してる|Right now, I love you
心の中で 愛してる|Inside my heart, I love you
もう一度 愛してる|One more time, I love you
永遠に 愛してる|Eternally, I love you
そっと 愛してる|Softly, I love you
君のもとへ 愛してる|To your side, I love you
今日も 愛してる|Today too, I love you
いつでも 大好き|Always, I really love you
今すぐ 大好き|Right now, I really love you
心の中で 大好き|Inside my heart, I really love you
もう一度 大好き|One more time, I really love you
永遠に 大好き|Eternally, I really love you
そっと 大好き|Softly, I really love you
君のもとへ 大好き|To your side, I really love you
今日も 大好き|Today too, I really love you
いつでも 会いたい|Always, I want to see you
今すぐ 会いたい|Right now, I want to see you
心の中で 会いたい|Inside my heart, I want to see you
もう一度 会いたい|One more time, I want to see you
永遠に 会いたい|Eternally, I want to see you
そっと 会いたい|Softly, I want to see you
君のもとへ 会いたい|To your side, I want to see you
今日も 会いたい|Today too, I want to see you
いつでも 行かないで|Always, don't go
今すぐ 行かないで|Right now, don't go
心の中で 行かないで|Inside my heart, don't go
もう一度 行かないで|One more time, don't go
永遠に 行かないで|Eternally, don't go
そっと 行かないで|Softly, don't go
君のもとへ 行かないで|To your side, don't go
今日も 行かないで|Today too, don't go
いつでも 泣かないで|Always, don't cry
今すぐ 泣かないで|Right now, don't cry
心の中で 泣かないで|Inside my heart, don't cry
もう一度 泣かないで|One more time, don't cry
永遠に 泣かないで|Eternally, don't cry
そっと 泣かないで|Softly, don't cry
君のもとへ 泣かないで|To your side, don't cry
今日も 泣かないで|Today too, don't cry
いつでも ありがとう|Always, thank you
今すぐ ありがとう|Right now, thank you
心の中で ありがとう|Inside my heart, thank you
もう一度 ありがとう|One more time, thank you
永遠に ありがとう|Eternally, thank you
そっと ありがとう|Softly, thank you
君のもとへ ありがとう|To your side, thank you
今日も ありがとう|Today too, thank you
いつでも ごめんね|Always, i'm sorry
今すぐ ごめんね|Right now, i'm sorry
心の中で ごめんね|Inside my heart, i'm sorry
もう一度 ごめんね|One more time, i'm sorry
永遠に ごめんね|Eternally, i'm sorry
そっと ごめんね|Softly, i'm sorry
君のもとへ ごめんね|To your side, i'm sorry
今日も ごめんね|Today too, i'm sorry
いつでも 大丈夫|Always, it's alright
今すぐ 大丈夫|Right now, it's alright
心の中で 大丈夫|Inside my heart, it's alright
もう一度 大丈夫|One more time, it's alright
永遠に 大丈夫|Eternally, it's alright
そっと 大丈夫|Softly, it's alright
君のもとへ 大丈夫|To your side, it's alright
今日も 大丈夫|Today too, it's alright
いつでも ずっと一緒|Always, together forever
今すぐ ずっと一緒|Right now, together forever
心の中で ずっと一緒|Inside my heart, together forever
もう一度 ずっと一緒|One more time, together forever
永遠に ずっと一緒|Eternally, together forever
そっと ずっと一緒|Softly, together forever
君のもとへ ずっと一緒|To your side, together forever
今日も ずっと一緒|Today too, together forever
いつでも そばにいて|Always, stay by my side
今すぐ そばにいて|Right now, stay by my side
心の中で そばにいて|Inside my heart, stay by my side
もう一度 そばにいて|One more time, stay by my side
永遠に そばにいて|Eternally, stay by my side
そっと そばにいて|Softly, stay by my side
君のもとへ そばにいて|To your side, stay by my side
今日も そばにいて|Today too, stay by my side
いつでも 手を繋ごう|Always, let's hold hands
今すぐ 手を繋ごう|Right now, let's hold hands
心の中で 手を繋ごう|Inside my heart, let's hold hands
もう一度 手を繋ごう|One more time, let's hold hands
永遠に 手を繋ごう|Eternally, let's hold hands
そっと 手を繋ごう|Softly, let's hold hands
君のもとへ 手を繋ごう|To your side, let's hold hands
今日も 手を繋ごう|Today too, let's hold hands
いつでも 夢の中で|Always, in my dream
今すぐ 夢の中で|Right now, in my dream
心の中で 夢の中で|Inside my heart, in my dream
もう一度 夢の中で|One more time, in my dream
永遠に 夢の中で|Eternally, in my dream
そっと 夢の中で|Softly, in my dream
君のもとへ 夢の中で|To your side, in my dream
今日も 夢の中で|Today too, in my dream
いつでも 星空の下|Always, under the starry sky
今すぐ 星空の下|Right now, under the starry sky
心の中で 星空の下|Inside my heart, under the starry sky
もう一度 星空の下|One more time, under the starry sky
永遠に 星空の下|Eternally, under the starry sky
そっと 星空の下|Softly, under the starry sky
君のもとへ 星空の下|To your side, under the starry sky
今日も 星空の下|Today too, under the starry sky
いつでも 月明かり|Always, moonlight
今すぐ 月明かり|Right now, moonlight
心の中で 月明かり|Inside my heart, moonlight
もう一度 月明かり|One more time, moonlight
永遠に 月明かり|Eternally, moonlight
そっと 月明かり|Softly, moonlight
君のもとへ 月明かり|To your side, moonlight
今日も 月明かり|Today too, moonlight
いつでも 胸が鳴る|Always, my heart is pounding
今すぐ 胸が鳴る|Right now, my heart is pounding
心の中で 胸が鳴る|Inside my heart, my heart is pounding
もう一度 胸が鳴る|One more time, my heart is pounding
永遠に 胸が鳴る|Eternally, my heart is pounding
そっと 胸が鳴る|Softly, my heart is pounding
君のもとへ 胸が鳴る|To your side, my heart is pounding
今日も 胸が鳴る|Today too, my heart is pounding
いつでも 忘れないで|Always, don't forget me
今すぐ 忘れないで|Right now, don't forget me
心の中で 忘れないで|Inside my heart, don't forget me
もう一度 忘れないで|One more time, don't forget me
永遠に 忘れないで|Eternally, don't forget me
そっと 忘れないで|Softly, don't forget me
君のもとへ 忘れないで|To your side, don't forget me
今日も 忘れないで|Today too, don't forget me
いつでも 覚えてる|Always, I remember
今すぐ 覚えてる|Right now, I remember
心の中で 覚えてる|Inside my heart, I remember
もう一度 覚えてる|One more time, I remember
永遠に 覚えてる|Eternally, I remember
そっと 覚えてる|Softly, I remember
君のもとへ 覚えてる|To your side, I remember
今日も 覚えてる|Today too, I remember
いつでも また会おう|Always, let's meet again
今すぐ また会おう|Right now, let's meet again
心の中で また会おう|Inside my heart, let's meet again
もう一度 また会おう|One more time, let's meet again
永遠に また会おう|Eternally, let's meet again
そっと また会おう|Softly, let's meet again
君のもとへ また会おう|To your side, let's meet again
今日も また会おう|Today too, let's meet again
いつでも 今夜だけ|Always, just for tonight
今すぐ 今夜だけ|Right now, just for tonight
心の中で 今夜だけ|Inside my heart, just for tonight
もう一度 今夜だけ|One more time, just for tonight
永遠に 今夜だけ|Eternally, just for tonight
そっと 今夜だけ|Softly, just for tonight
君のもとへ 今夜だけ|To your side, just for tonight
今日も 今夜だけ|Today too, just for tonight
いつでも 明日の朝|Always, tomorrow morning
今すぐ 明日の朝|Right now, tomorrow morning
心の中で 明日の朝|Inside my heart, tomorrow morning
もう一度 明日の朝|One more time, tomorrow morning
永遠に 明日の朝|Eternally, tomorrow morning
そっと 明日の朝|Softly, tomorrow morning
君のもとへ 明日の朝|To your side, tomorrow morning
今日も 明日の朝|Today too, tomorrow morning
いつでも 君と僕|Always, you and I
今すぐ 君と僕|Right now, you and I
心の中で 君と僕|Inside my heart, you and I
もう一度 君と僕|One more time, you and I
永遠に 君と僕|Eternally, you and I
そっと 君と僕|Softly, you and I
君のもとへ 君と僕|To your side, you and I
今日も 君と僕|Today too, you and I
いつでも 世界の果て|Always, the end of the world
今すぐ 世界の果て|Right now, the end of the world
心の中で 世界の果て|Inside my heart, the end of the world
もう一度 世界の果て|One more time, the end of the world
永遠に 世界の果て|Eternally, the end of the world
そっと 世界の果て|Softly, the end of the world
君のもとへ 世界の果て|To your side, the end of the world
今日も 世界の果て|Today too, the end of the world
"""

    private const val PACK_GEORGIANBASE = """
გულის ხმა|Voice of the heart
gulis khma|Voice of the heart
gulis xma|Voice of the heart
ჩემი გული|My heart
chemi guli|My heart
მიყვარხარ|I love you
miyvarxar|I love you
miyvarkhar|I love you
სიყვარული|Love
siyvaruli|Love
შენთან ერთად|Together with you
shentan ertad|Together with you
მე და შენ|Me and you
me da shen|Me and you
მზე და მთვარე|Sun and moon
mze da mtvare|Sun and moon
სიმღერა|Song
simghera|Song
ოცნება|Dream
ocneba|Dream
otsneba|Dream
ვარსკვლავები|Stars
varskvlavebi|Stars
სინათლე|Light
sinatle|Light
იმედი|Hope
imedi|Hope
სიხარული|Joy
sikharuli|Joy
ცხოვრება|Life
tskhovreba|Life
მშვენიერია|It is beautiful
mshvenieria|It is beautiful
საქართველო|Georgia
sakartvelo|Georgia
თბილისი|Tbilisi
ჩემი სული|My soul
chemi suli|My soul
ნუ წახვალ|Don't leave
nu tsakhval|Don't leave
დარჩი ჩემთან|Stay with me
darchi chemtan|Stay with me
მოდი ჩემთან|Come to me
modi chemtan|Come to me
ღამე|Night
ghame|Night
დღეს|Today
dghes|Today
ზღვა|Sea
zghva|Sea
წვიმა|Rain
tsvima|Rain
თვალები|Eyes
tvalebi|Eyes
ხელი მომკიდე|Hold my hand
kheli momkide|Hold my hand
უსმინე გულის ხმას|Listen to the voice of the heart
usmine gulis khmas|Listen to the voice of the heart
ყველაფერი კარგად იქნება|Everything will be alright
qvelaperi kargad iqneba|Everything will be alright
"""

    private const val PACK_GEORGIANPOETIC = """
მუდამ გულის ხმა|Forever, voice of the heart
ახლა გულის ხმა|Right now, voice of the heart
ჩუმად გულის ხმა|Quietly, voice of the heart
ისევ გულის ხმა|Once again, voice of the heart
მხოლოდ გულის ხმა|Only, voice of the heart
გულით გულის ხმა|With all my heart, voice of the heart
დღესაც გულის ხმა|Even today, voice of the heart
შენთვის გულის ხმა|For you, voice of the heart
მუდამ gulis khma|Forever, voice of the heart
ახლა gulis khma|Right now, voice of the heart
ჩუმად gulis khma|Quietly, voice of the heart
ისევ gulis khma|Once again, voice of the heart
მხოლოდ gulis khma|Only, voice of the heart
გულით gulis khma|With all my heart, voice of the heart
დღესაც gulis khma|Even today, voice of the heart
შენთვის gulis khma|For you, voice of the heart
მუდამ gulis xma|Forever, voice of the heart
ახლა gulis xma|Right now, voice of the heart
ჩუმად gulis xma|Quietly, voice of the heart
ისევ gulis xma|Once again, voice of the heart
მხოლოდ gulis xma|Only, voice of the heart
გულით gulis xma|With all my heart, voice of the heart
დღესაც gulis xma|Even today, voice of the heart
შენთვის gulis xma|For you, voice of the heart
მუდამ ჩემი გული|Forever, my heart
ახლა ჩემი გული|Right now, my heart
ჩუმად ჩემი გული|Quietly, my heart
ისევ ჩემი გული|Once again, my heart
მხოლოდ ჩემი გული|Only, my heart
გულით ჩემი გული|With all my heart, my heart
დღესაც ჩემი გული|Even today, my heart
შენთვის ჩემი გული|For you, my heart
მუდამ chemi guli|Forever, my heart
ახლა chemi guli|Right now, my heart
ჩუმად chemi guli|Quietly, my heart
ისევ chemi guli|Once again, my heart
მხოლოდ chemi guli|Only, my heart
გულით chemi guli|With all my heart, my heart
დღესაც chemi guli|Even today, my heart
შენთვის chemi guli|For you, my heart
მუდამ მიყვარხარ|Forever, I love you
ახლა მიყვარხარ|Right now, I love you
ჩუმად მიყვარხარ|Quietly, I love you
ისევ მიყვარხარ|Once again, I love you
მხოლოდ მიყვარხარ|Only, I love you
გულით მიყვარხარ|With all my heart, I love you
დღესაც მიყვარხარ|Even today, I love you
შენთვის მიყვარხარ|For you, I love you
მუდამ miyvarxar|Forever, I love you
ახლა miyvarxar|Right now, I love you
ჩუმად miyvarxar|Quietly, I love you
ისევ miyvarxar|Once again, I love you
მხოლოდ miyvarxar|Only, I love you
გულით miyvarxar|With all my heart, I love you
დღესაც miyvarxar|Even today, I love you
შენთვის miyvarxar|For you, I love you
მუდამ miyvarkhar|Forever, I love you
ახლა miyvarkhar|Right now, I love you
ჩუმად miyvarkhar|Quietly, I love you
ისევ miyvarkhar|Once again, I love you
მხოლოდ miyvarkhar|Only, I love you
გულით miyvarkhar|With all my heart, I love you
დღესაც miyvarkhar|Even today, I love you
შენთვის miyvarkhar|For you, I love you
მუდამ სიყვარული|Forever, love
ახლა სიყვარული|Right now, love
ჩუმად სიყვარული|Quietly, love
ისევ სიყვარული|Once again, love
მხოლოდ სიყვარული|Only, love
გულით სიყვარული|With all my heart, love
დღესაც სიყვარული|Even today, love
შენთვის სიყვარული|For you, love
მუდამ siyvaruli|Forever, love
ახლა siyvaruli|Right now, love
ჩუმად siyvaruli|Quietly, love
ისევ siyvaruli|Once again, love
მხოლოდ siyvaruli|Only, love
გულით siyvaruli|With all my heart, love
დღესაც siyvaruli|Even today, love
შენთვის siyvaruli|For you, love
მუდამ შენთან ერთად|Forever, together with you
ახლა შენთან ერთად|Right now, together with you
ჩუმად შენთან ერთად|Quietly, together with you
ისევ შენთან ერთად|Once again, together with you
მხოლოდ შენთან ერთად|Only, together with you
გულით შენთან ერთად|With all my heart, together with you
დღესაც შენთან ერთად|Even today, together with you
შენთვის შენთან ერთად|For you, together with you
მუდამ shentan ertad|Forever, together with you
ახლა shentan ertad|Right now, together with you
ჩუმად shentan ertad|Quietly, together with you
ისევ shentan ertad|Once again, together with you
მხოლოდ shentan ertad|Only, together with you
გულით shentan ertad|With all my heart, together with you
დღესაც shentan ertad|Even today, together with you
შენთვის shentan ertad|For you, together with you
მუდამ მე და შენ|Forever, me and you
ახლა მე და შენ|Right now, me and you
ჩუმად მე და შენ|Quietly, me and you
ისევ მე და შენ|Once again, me and you
მხოლოდ მე და შენ|Only, me and you
გულით მე და შენ|With all my heart, me and you
დღესაც მე და შენ|Even today, me and you
შენთვის მე და შენ|For you, me and you
მუდამ me da shen|Forever, me and you
ახლა me da shen|Right now, me and you
ჩუმად me da shen|Quietly, me and you
ისევ me da shen|Once again, me and you
მხოლოდ me da shen|Only, me and you
გულით me da shen|With all my heart, me and you
დღესაც me da shen|Even today, me and you
შენთვის me da shen|For you, me and you
მუდამ მზე და მთვარე|Forever, sun and moon
ახლა მზე და მთვარე|Right now, sun and moon
ჩუმად მზე და მთვარე|Quietly, sun and moon
ისევ მზე და მთვარე|Once again, sun and moon
მხოლოდ მზე და მთვარე|Only, sun and moon
გულით მზე და მთვარე|With all my heart, sun and moon
დღესაც მზე და მთვარე|Even today, sun and moon
შენთვის მზე და მთვარე|For you, sun and moon
მუდამ mze da mtvare|Forever, sun and moon
ახლა mze da mtvare|Right now, sun and moon
ჩუმად mze da mtvare|Quietly, sun and moon
ისევ mze da mtvare|Once again, sun and moon
მხოლოდ mze da mtvare|Only, sun and moon
გულით mze da mtvare|With all my heart, sun and moon
დღესაც mze da mtvare|Even today, sun and moon
შენთვის mze da mtvare|For you, sun and moon
მუდამ სიმღერა|Forever, song
ახლა სიმღერა|Right now, song
ჩუმად სიმღერა|Quietly, song
ისევ სიმღერა|Once again, song
მხოლოდ სიმღერა|Only, song
გულით სიმღერა|With all my heart, song
დღესაც სიმღერა|Even today, song
შენთვის სიმღერა|For you, song
მუდამ simghera|Forever, song
ახლა simghera|Right now, song
ჩუმად simghera|Quietly, song
ისევ simghera|Once again, song
მხოლოდ simghera|Only, song
გულით simghera|With all my heart, song
დღესაც simghera|Even today, song
შენთვის simghera|For you, song
მუდამ ოცნება|Forever, dream
ახლა ოცნება|Right now, dream
ჩუმად ოცნება|Quietly, dream
ისევ ოცნება|Once again, dream
მხოლოდ ოცნება|Only, dream
გულით ოცნება|With all my heart, dream
დღესაც ოცნება|Even today, dream
შენთვის ოცნება|For you, dream
მუდამ ocneba|Forever, dream
ახლა ocneba|Right now, dream
ჩუმად ocneba|Quietly, dream
ისევ ocneba|Once again, dream
მხოლოდ ocneba|Only, dream
გულით ocneba|With all my heart, dream
დღესაც ocneba|Even today, dream
შენთვის ocneba|For you, dream
მუდამ otsneba|Forever, dream
ახლა otsneba|Right now, dream
ჩუმად otsneba|Quietly, dream
ისევ otsneba|Once again, dream
მხოლოდ otsneba|Only, dream
გულით otsneba|With all my heart, dream
დღესაც otsneba|Even today, dream
შენთვის otsneba|For you, dream
მუდამ ვარსკვლავები|Forever, stars
ახლა ვარსკვლავები|Right now, stars
ჩუმად ვარსკვლავები|Quietly, stars
ისევ ვარსკვლავები|Once again, stars
მხოლოდ ვარსკვლავები|Only, stars
გულით ვარსკვლავები|With all my heart, stars
დღესაც ვარსკვლავები|Even today, stars
შენთვის ვარსკვლავები|For you, stars
"""

    private const val PACK_FILIPINOBASE = """
mahal kita|I love you
mahal na mahal kita|I love you so much
miss na kita|I miss you already
huwag kang umalis|Don't leave
wag kang aalis|Don't go away
huwag kang umiyak|Don't cry
salamat sa lahat|Thank you for everything
patawad na|Please forgive me
habang buhay|For a lifetime
walang hanggan|Forever and ever
ikaw lamang|Only you
ikaw lang|Only you
ikaw pa rin|It's still you
tanging ikaw|Only you
hawakan mo ang kamay ko|Hold my hand
sa panaginip|In my dreams
ilalim ng mga bituin|Under the stars
liwanag sa dilim|Light in the darkness
tibok ng puso ko|Heartbeat of my heart
hihintayin kita|I will wait for you
pangako ko sa iyo|My promise to you
huwag mo akong kalimutan|Don't forget me
muling magkikita|We will meet again
ngayong gabi|Tonight
araw-araw|Every single day
ikaw at ako|You and me
tayong dalawa|The two of us
hanggang sa dulo ng mundo|Until the end of the world
tadhana|Destiny
pangarap kita|You are my dream
ligaya ng buhay ko|Joy of my life
bituin sa langit|Star in the sky
ulan sa gabi|Rain in the night
ngiti mo|Your smile
yakapin mo ako|Hug me tight
tinig mo|Your voice
pangalan mo|Your name
sumayaw tayo|Let's dance
umawit tayo|Let's sing
tama na|That's enough
ayoko na|I don't want this anymore
balik ka na|Come back to me
kailangan kita|I need you
dito ka lang|Just stay right here
hindi kita iiwan|I will never leave you
puso ko'y sa'yo|My heart belongs to you
gihigugma tika|I love you
ay-ayaten ka|I love you
palangga ta ka|I love you
"""

    private const val PACK_FILIPINOPOETIC = """
palagi mahal kita|Always, I love you
ngayon mahal kita|Right now, I love you
muli mahal kita|Once again, I love you
sa puso ko mahal kita|In my heart, I love you
para sa iyo mahal kita|For you, I love you
hanggang ngayon mahal kita|Until now, I love you
bawat araw mahal kita|Every day, I love you
sa bawat sandali mahal kita|In every moment, I love you
palagi mahal na mahal kita|Always, I love you so much
ngayon mahal na mahal kita|Right now, I love you so much
muli mahal na mahal kita|Once again, I love you so much
sa puso ko mahal na mahal kita|In my heart, I love you so much
para sa iyo mahal na mahal kita|For you, I love you so much
hanggang ngayon mahal na mahal kita|Until now, I love you so much
bawat araw mahal na mahal kita|Every day, I love you so much
sa bawat sandali mahal na mahal kita|In every moment, I love you so much
palagi miss na kita|Always, I miss you already
ngayon miss na kita|Right now, I miss you already
muli miss na kita|Once again, I miss you already
sa puso ko miss na kita|In my heart, I miss you already
para sa iyo miss na kita|For you, I miss you already
hanggang ngayon miss na kita|Until now, I miss you already
bawat araw miss na kita|Every day, I miss you already
sa bawat sandali miss na kita|In every moment, I miss you already
palagi huwag kang umalis|Always, don't leave
ngayon huwag kang umalis|Right now, don't leave
muli huwag kang umalis|Once again, don't leave
sa puso ko huwag kang umalis|In my heart, don't leave
para sa iyo huwag kang umalis|For you, don't leave
hanggang ngayon huwag kang umalis|Until now, don't leave
bawat araw huwag kang umalis|Every day, don't leave
sa bawat sandali huwag kang umalis|In every moment, don't leave
palagi wag kang aalis|Always, don't go away
ngayon wag kang aalis|Right now, don't go away
muli wag kang aalis|Once again, don't go away
sa puso ko wag kang aalis|In my heart, don't go away
para sa iyo wag kang aalis|For you, don't go away
hanggang ngayon wag kang aalis|Until now, don't go away
bawat araw wag kang aalis|Every day, don't go away
sa bawat sandali wag kang aalis|In every moment, don't go away
palagi huwag kang umiyak|Always, don't cry
ngayon huwag kang umiyak|Right now, don't cry
muli huwag kang umiyak|Once again, don't cry
sa puso ko huwag kang umiyak|In my heart, don't cry
para sa iyo huwag kang umiyak|For you, don't cry
hanggang ngayon huwag kang umiyak|Until now, don't cry
bawat araw huwag kang umiyak|Every day, don't cry
sa bawat sandali huwag kang umiyak|In every moment, don't cry
palagi salamat sa lahat|Always, thank you for everything
ngayon salamat sa lahat|Right now, thank you for everything
muli salamat sa lahat|Once again, thank you for everything
sa puso ko salamat sa lahat|In my heart, thank you for everything
para sa iyo salamat sa lahat|For you, thank you for everything
hanggang ngayon salamat sa lahat|Until now, thank you for everything
bawat araw salamat sa lahat|Every day, thank you for everything
sa bawat sandali salamat sa lahat|In every moment, thank you for everything
palagi patawad na|Always, please forgive me
ngayon patawad na|Right now, please forgive me
muli patawad na|Once again, please forgive me
sa puso ko patawad na|In my heart, please forgive me
para sa iyo patawad na|For you, please forgive me
hanggang ngayon patawad na|Until now, please forgive me
bawat araw patawad na|Every day, please forgive me
sa bawat sandali patawad na|In every moment, please forgive me
palagi habang buhay|Always, for a lifetime
ngayon habang buhay|Right now, for a lifetime
muli habang buhay|Once again, for a lifetime
sa puso ko habang buhay|In my heart, for a lifetime
para sa iyo habang buhay|For you, for a lifetime
hanggang ngayon habang buhay|Until now, for a lifetime
bawat araw habang buhay|Every day, for a lifetime
sa bawat sandali habang buhay|In every moment, for a lifetime
palagi walang hanggan|Always, forever and ever
ngayon walang hanggan|Right now, forever and ever
muli walang hanggan|Once again, forever and ever
sa puso ko walang hanggan|In my heart, forever and ever
para sa iyo walang hanggan|For you, forever and ever
hanggang ngayon walang hanggan|Until now, forever and ever
bawat araw walang hanggan|Every day, forever and ever
sa bawat sandali walang hanggan|In every moment, forever and ever
palagi ikaw lamang|Always, only you
ngayon ikaw lamang|Right now, only you
muli ikaw lamang|Once again, only you
sa puso ko ikaw lamang|In my heart, only you
para sa iyo ikaw lamang|For you, only you
hanggang ngayon ikaw lamang|Until now, only you
bawat araw ikaw lamang|Every day, only you
sa bawat sandali ikaw lamang|In every moment, only you
palagi ikaw lang|Always, only you
ngayon ikaw lang|Right now, only you
muli ikaw lang|Once again, only you
sa puso ko ikaw lang|In my heart, only you
para sa iyo ikaw lang|For you, only you
hanggang ngayon ikaw lang|Until now, only you
bawat araw ikaw lang|Every day, only you
sa bawat sandali ikaw lang|In every moment, only you
palagi ikaw pa rin|Always, it's still you
ngayon ikaw pa rin|Right now, it's still you
muli ikaw pa rin|Once again, it's still you
sa puso ko ikaw pa rin|In my heart, it's still you
para sa iyo ikaw pa rin|For you, it's still you
hanggang ngayon ikaw pa rin|Until now, it's still you
bawat araw ikaw pa rin|Every day, it's still you
sa bawat sandali ikaw pa rin|In every moment, it's still you
palagi tanging ikaw|Always, only you
ngayon tanging ikaw|Right now, only you
muli tanging ikaw|Once again, only you
sa puso ko tanging ikaw|In my heart, only you
para sa iyo tanging ikaw|For you, only you
hanggang ngayon tanging ikaw|Until now, only you
bawat araw tanging ikaw|Every day, only you
sa bawat sandali tanging ikaw|In every moment, only you
palagi hawakan mo ang kamay ko|Always, hold my hand
ngayon hawakan mo ang kamay ko|Right now, hold my hand
muli hawakan mo ang kamay ko|Once again, hold my hand
sa puso ko hawakan mo ang kamay ko|In my heart, hold my hand
para sa iyo hawakan mo ang kamay ko|For you, hold my hand
hanggang ngayon hawakan mo ang kamay ko|Until now, hold my hand
bawat araw hawakan mo ang kamay ko|Every day, hold my hand
sa bawat sandali hawakan mo ang kamay ko|In every moment, hold my hand
palagi sa panaginip|Always, in my dreams
ngayon sa panaginip|Right now, in my dreams
muli sa panaginip|Once again, in my dreams
sa puso ko sa panaginip|In my heart, in my dreams
para sa iyo sa panaginip|For you, in my dreams
hanggang ngayon sa panaginip|Until now, in my dreams
bawat araw sa panaginip|Every day, in my dreams
sa bawat sandali sa panaginip|In every moment, in my dreams
palagi ilalim ng mga bituin|Always, under the stars
ngayon ilalim ng mga bituin|Right now, under the stars
muli ilalim ng mga bituin|Once again, under the stars
sa puso ko ilalim ng mga bituin|In my heart, under the stars
para sa iyo ilalim ng mga bituin|For you, under the stars
hanggang ngayon ilalim ng mga bituin|Until now, under the stars
bawat araw ilalim ng mga bituin|Every day, under the stars
sa bawat sandali ilalim ng mga bituin|In every moment, under the stars
palagi liwanag sa dilim|Always, light in the darkness
ngayon liwanag sa dilim|Right now, light in the darkness
muli liwanag sa dilim|Once again, light in the darkness
sa puso ko liwanag sa dilim|In my heart, light in the darkness
para sa iyo liwanag sa dilim|For you, light in the darkness
hanggang ngayon liwanag sa dilim|Until now, light in the darkness
bawat araw liwanag sa dilim|Every day, light in the darkness
sa bawat sandali liwanag sa dilim|In every moment, light in the darkness
palagi tibok ng puso ko|Always, heartbeat of my heart
ngayon tibok ng puso ko|Right now, heartbeat of my heart
muli tibok ng puso ko|Once again, heartbeat of my heart
sa puso ko tibok ng puso ko|In my heart, heartbeat of my heart
para sa iyo tibok ng puso ko|For you, heartbeat of my heart
hanggang ngayon tibok ng puso ko|Until now, heartbeat of my heart
bawat araw tibok ng puso ko|Every day, heartbeat of my heart
sa bawat sandali tibok ng puso ko|In every moment, heartbeat of my heart
palagi hihintayin kita|Always, I will wait for you
ngayon hihintayin kita|Right now, I will wait for you
muli hihintayin kita|Once again, I will wait for you
sa puso ko hihintayin kita|In my heart, I will wait for you
para sa iyo hihintayin kita|For you, I will wait for you
hanggang ngayon hihintayin kita|Until now, I will wait for you
bawat araw hihintayin kita|Every day, I will wait for you
sa bawat sandali hihintayin kita|In every moment, I will wait for you
palagi pangako ko sa iyo|Always, my promise to you
ngayon pangako ko sa iyo|Right now, my promise to you
muli pangako ko sa iyo|Once again, my promise to you
sa puso ko pangako ko sa iyo|In my heart, my promise to you
para sa iyo pangako ko sa iyo|For you, my promise to you
hanggang ngayon pangako ko sa iyo|Until now, my promise to you
bawat araw pangako ko sa iyo|Every day, my promise to you
sa bawat sandali pangako ko sa iyo|In every moment, my promise to you
palagi huwag mo akong kalimutan|Always, don't forget me
ngayon huwag mo akong kalimutan|Right now, don't forget me
muli huwag mo akong kalimutan|Once again, don't forget me
sa puso ko huwag mo akong kalimutan|In my heart, don't forget me
para sa iyo huwag mo akong kalimutan|For you, don't forget me
hanggang ngayon huwag mo akong kalimutan|Until now, don't forget me
bawat araw huwag mo akong kalimutan|Every day, don't forget me
sa bawat sandali huwag mo akong kalimutan|In every moment, don't forget me
"""

    private const val PACK_SPANISHBASE = """
te amo|I love you
te quiero|I love you
te extraño|I miss you
no te vayas|Don't leave
quédate conmigo|Stay with me
no llores|Don't cry
gracias por todo|Thank you for everything
perdóname|Forgive me
lo siento|I'm sorry
para siempre|Forever
por siempre|Forever
solo tú|Only you
toma mi mano|Take my hand
en mis sueños|In my dreams
bajo las estrellas|Under the stars
luz de luna|Moonlight
mi corazón late|My heart is beating
te esperaré|I will wait for you
te lo prometo|I promise you
no me olvides|Don't forget me
esta noche|Tonight
cada día|Every day
tú y yo|You and me
hasta el fin del mundo|Until the end of the world
baila conmigo|Dance with me
canta conmigo|Sing with me
bésame|Kiss me
abrázame|Hold me
tu sonrisa|Your smile
tu voz|Your voice
tu nombre|Your name
sin ti|Without you
contigo|With you
mi vida|My life
mi amor|My love
eres mi todo|You are my everything
dime la verdad|Tell me the truth
otra vez|Once again
todo va a estar bien|Everything is going to be alright
"""

    private const val PACK_SPANISHPOETIC = """
siempre te amo|Always, I love you
ahora te amo|Right now, I love you
otra vez te amo|Once again, I love you
en mi corazón te amo|In my heart, I love you
cada noche te amo|Every night, I love you
solo por ti te amo|Only for you, I love you
nunca olvides te amo|Never forget, I love you
despacio te amo|Slowly, I love you
siempre te quiero|Always, I love you
ahora te quiero|Right now, I love you
otra vez te quiero|Once again, I love you
en mi corazón te quiero|In my heart, I love you
cada noche te quiero|Every night, I love you
solo por ti te quiero|Only for you, I love you
nunca olvides te quiero|Never forget, I love you
despacio te quiero|Slowly, I love you
siempre te extraño|Always, I miss you
ahora te extraño|Right now, I miss you
otra vez te extraño|Once again, I miss you
en mi corazón te extraño|In my heart, I miss you
cada noche te extraño|Every night, I miss you
solo por ti te extraño|Only for you, I miss you
nunca olvides te extraño|Never forget, I miss you
despacio te extraño|Slowly, I miss you
siempre no te vayas|Always, don't leave
ahora no te vayas|Right now, don't leave
otra vez no te vayas|Once again, don't leave
en mi corazón no te vayas|In my heart, don't leave
cada noche no te vayas|Every night, don't leave
solo por ti no te vayas|Only for you, don't leave
nunca olvides no te vayas|Never forget, don't leave
despacio no te vayas|Slowly, don't leave
siempre quédate conmigo|Always, stay with me
ahora quédate conmigo|Right now, stay with me
otra vez quédate conmigo|Once again, stay with me
en mi corazón quédate conmigo|In my heart, stay with me
cada noche quédate conmigo|Every night, stay with me
solo por ti quédate conmigo|Only for you, stay with me
nunca olvides quédate conmigo|Never forget, stay with me
despacio quédate conmigo|Slowly, stay with me
siempre no llores|Always, don't cry
ahora no llores|Right now, don't cry
otra vez no llores|Once again, don't cry
en mi corazón no llores|In my heart, don't cry
cada noche no llores|Every night, don't cry
solo por ti no llores|Only for you, don't cry
nunca olvides no llores|Never forget, don't cry
despacio no llores|Slowly, don't cry
siempre gracias por todo|Always, thank you for everything
ahora gracias por todo|Right now, thank you for everything
otra vez gracias por todo|Once again, thank you for everything
en mi corazón gracias por todo|In my heart, thank you for everything
cada noche gracias por todo|Every night, thank you for everything
solo por ti gracias por todo|Only for you, thank you for everything
nunca olvides gracias por todo|Never forget, thank you for everything
despacio gracias por todo|Slowly, thank you for everything
siempre perdóname|Always, forgive me
ahora perdóname|Right now, forgive me
otra vez perdóname|Once again, forgive me
en mi corazón perdóname|In my heart, forgive me
cada noche perdóname|Every night, forgive me
solo por ti perdóname|Only for you, forgive me
nunca olvides perdóname|Never forget, forgive me
despacio perdóname|Slowly, forgive me
siempre lo siento|Always, i'm sorry
ahora lo siento|Right now, i'm sorry
otra vez lo siento|Once again, i'm sorry
en mi corazón lo siento|In my heart, i'm sorry
cada noche lo siento|Every night, i'm sorry
solo por ti lo siento|Only for you, i'm sorry
nunca olvides lo siento|Never forget, i'm sorry
despacio lo siento|Slowly, i'm sorry
siempre para siempre|Always, forever
ahora para siempre|Right now, forever
otra vez para siempre|Once again, forever
en mi corazón para siempre|In my heart, forever
cada noche para siempre|Every night, forever
solo por ti para siempre|Only for you, forever
nunca olvides para siempre|Never forget, forever
despacio para siempre|Slowly, forever
siempre por siempre|Always, forever
ahora por siempre|Right now, forever
otra vez por siempre|Once again, forever
en mi corazón por siempre|In my heart, forever
cada noche por siempre|Every night, forever
solo por ti por siempre|Only for you, forever
nunca olvides por siempre|Never forget, forever
despacio por siempre|Slowly, forever
siempre solo tú|Always, only you
ahora solo tú|Right now, only you
otra vez solo tú|Once again, only you
en mi corazón solo tú|In my heart, only you
cada noche solo tú|Every night, only you
solo por ti solo tú|Only for you, only you
nunca olvides solo tú|Never forget, only you
despacio solo tú|Slowly, only you
siempre toma mi mano|Always, take my hand
ahora toma mi mano|Right now, take my hand
otra vez toma mi mano|Once again, take my hand
en mi corazón toma mi mano|In my heart, take my hand
cada noche toma mi mano|Every night, take my hand
solo por ti toma mi mano|Only for you, take my hand
nunca olvides toma mi mano|Never forget, take my hand
despacio toma mi mano|Slowly, take my hand
siempre en mis sueños|Always, in my dreams
ahora en mis sueños|Right now, in my dreams
otra vez en mis sueños|Once again, in my dreams
en mi corazón en mis sueños|In my heart, in my dreams
cada noche en mis sueños|Every night, in my dreams
solo por ti en mis sueños|Only for you, in my dreams
nunca olvides en mis sueños|Never forget, in my dreams
despacio en mis sueños|Slowly, in my dreams
siempre bajo las estrellas|Always, under the stars
ahora bajo las estrellas|Right now, under the stars
otra vez bajo las estrellas|Once again, under the stars
en mi corazón bajo las estrellas|In my heart, under the stars
cada noche bajo las estrellas|Every night, under the stars
solo por ti bajo las estrellas|Only for you, under the stars
nunca olvides bajo las estrellas|Never forget, under the stars
despacio bajo las estrellas|Slowly, under the stars
siempre luz de luna|Always, moonlight
ahora luz de luna|Right now, moonlight
otra vez luz de luna|Once again, moonlight
en mi corazón luz de luna|In my heart, moonlight
cada noche luz de luna|Every night, moonlight
solo por ti luz de luna|Only for you, moonlight
nunca olvides luz de luna|Never forget, moonlight
despacio luz de luna|Slowly, moonlight
siempre mi corazón late|Always, my heart is beating
ahora mi corazón late|Right now, my heart is beating
otra vez mi corazón late|Once again, my heart is beating
en mi corazón mi corazón late|In my heart, my heart is beating
cada noche mi corazón late|Every night, my heart is beating
solo por ti mi corazón late|Only for you, my heart is beating
nunca olvides mi corazón late|Never forget, my heart is beating
despacio mi corazón late|Slowly, my heart is beating
siempre te esperaré|Always, I will wait for you
ahora te esperaré|Right now, I will wait for you
otra vez te esperaré|Once again, I will wait for you
en mi corazón te esperaré|In my heart, I will wait for you
cada noche te esperaré|Every night, I will wait for you
solo por ti te esperaré|Only for you, I will wait for you
nunca olvides te esperaré|Never forget, I will wait for you
despacio te esperaré|Slowly, I will wait for you
siempre te lo prometo|Always, I promise you
ahora te lo prometo|Right now, I promise you
otra vez te lo prometo|Once again, I promise you
en mi corazón te lo prometo|In my heart, I promise you
cada noche te lo prometo|Every night, I promise you
solo por ti te lo prometo|Only for you, I promise you
nunca olvides te lo prometo|Never forget, I promise you
despacio te lo prometo|Slowly, I promise you
siempre no me olvides|Always, don't forget me
ahora no me olvides|Right now, don't forget me
otra vez no me olvides|Once again, don't forget me
en mi corazón no me olvides|In my heart, don't forget me
cada noche no me olvides|Every night, don't forget me
solo por ti no me olvides|Only for you, don't forget me
nunca olvides no me olvides|Never forget, don't forget me
despacio no me olvides|Slowly, don't forget me
siempre esta noche|Always, tonight
ahora esta noche|Right now, tonight
otra vez esta noche|Once again, tonight
en mi corazón esta noche|In my heart, tonight
cada noche esta noche|Every night, tonight
solo por ti esta noche|Only for you, tonight
nunca olvides esta noche|Never forget, tonight
despacio esta noche|Slowly, tonight
siempre cada día|Always, every day
ahora cada día|Right now, every day
otra vez cada día|Once again, every day
en mi corazón cada día|In my heart, every day
cada noche cada día|Every night, every day
solo por ti cada día|Only for you, every day
nunca olvides cada día|Never forget, every day
despacio cada día|Slowly, every day
"""

    private const val PACK_FRENCHBASE = """
je t'aime|I love you
je t'adore|I adore you
tu me manques|I miss you
ne me quitte pas|Don't leave me
reste avec moi|Stay with me
ne pleure pas|Don't cry
merci pour tout|Thank you for everything
pardonne-moi|Forgive me
je suis désolé|I'm sorry
pour toujours|Forever
à jamais|Forever
rien que toi|Only you
prends ma main|Take my hand
dans mes rêves|In my dreams
sous les étoiles|Under the stars
clair de lune|Moonlight
mon cœur bat|My heart beats
je t'attendrai|I will wait for you
ne m'oublie pas|Don't forget me
ce soir|Tonight
chaque jour|Every day
toi et moi|You and me
danse avec moi|Dance with me
embrasse-moi|Kiss me
serre-moi fort|Hold me tight
ton sourire|Your smile
ta voix|Your voice
sans toi|Without you
avec toi|With you
ma vie|My life
mon amour|My love
c'est la vie|That's life
tout ira bien|Everything will be alright
"""

    private const val PACK_FRENCHPOETIC = """
toujours je t'aime|Always, I love you
maintenant je t'aime|Right now, I love you
encore je t'aime|Once again, I love you
dans mon cœur je t'aime|In my heart, I love you
chaque nuit je t'aime|Every night, I love you
rien que pour toi je t'aime|Just for you, I love you
doucement je t'aime|Softly, I love you
ensemble je t'aime|Together, I love you
toujours je t'adore|Always, I adore you
maintenant je t'adore|Right now, I adore you
encore je t'adore|Once again, I adore you
dans mon cœur je t'adore|In my heart, I adore you
chaque nuit je t'adore|Every night, I adore you
rien que pour toi je t'adore|Just for you, I adore you
doucement je t'adore|Softly, I adore you
ensemble je t'adore|Together, I adore you
toujours tu me manques|Always, I miss you
maintenant tu me manques|Right now, I miss you
encore tu me manques|Once again, I miss you
dans mon cœur tu me manques|In my heart, I miss you
chaque nuit tu me manques|Every night, I miss you
rien que pour toi tu me manques|Just for you, I miss you
doucement tu me manques|Softly, I miss you
ensemble tu me manques|Together, I miss you
toujours ne me quitte pas|Always, don't leave me
maintenant ne me quitte pas|Right now, don't leave me
encore ne me quitte pas|Once again, don't leave me
dans mon cœur ne me quitte pas|In my heart, don't leave me
chaque nuit ne me quitte pas|Every night, don't leave me
rien que pour toi ne me quitte pas|Just for you, don't leave me
doucement ne me quitte pas|Softly, don't leave me
ensemble ne me quitte pas|Together, don't leave me
toujours reste avec moi|Always, stay with me
maintenant reste avec moi|Right now, stay with me
encore reste avec moi|Once again, stay with me
dans mon cœur reste avec moi|In my heart, stay with me
chaque nuit reste avec moi|Every night, stay with me
rien que pour toi reste avec moi|Just for you, stay with me
doucement reste avec moi|Softly, stay with me
ensemble reste avec moi|Together, stay with me
toujours ne pleure pas|Always, don't cry
maintenant ne pleure pas|Right now, don't cry
encore ne pleure pas|Once again, don't cry
dans mon cœur ne pleure pas|In my heart, don't cry
chaque nuit ne pleure pas|Every night, don't cry
rien que pour toi ne pleure pas|Just for you, don't cry
doucement ne pleure pas|Softly, don't cry
ensemble ne pleure pas|Together, don't cry
toujours merci pour tout|Always, thank you for everything
maintenant merci pour tout|Right now, thank you for everything
encore merci pour tout|Once again, thank you for everything
dans mon cœur merci pour tout|In my heart, thank you for everything
chaque nuit merci pour tout|Every night, thank you for everything
rien que pour toi merci pour tout|Just for you, thank you for everything
doucement merci pour tout|Softly, thank you for everything
ensemble merci pour tout|Together, thank you for everything
toujours pardonne-moi|Always, forgive me
maintenant pardonne-moi|Right now, forgive me
encore pardonne-moi|Once again, forgive me
dans mon cœur pardonne-moi|In my heart, forgive me
chaque nuit pardonne-moi|Every night, forgive me
rien que pour toi pardonne-moi|Just for you, forgive me
doucement pardonne-moi|Softly, forgive me
ensemble pardonne-moi|Together, forgive me
toujours je suis désolé|Always, i'm sorry
maintenant je suis désolé|Right now, i'm sorry
encore je suis désolé|Once again, i'm sorry
dans mon cœur je suis désolé|In my heart, i'm sorry
chaque nuit je suis désolé|Every night, i'm sorry
rien que pour toi je suis désolé|Just for you, i'm sorry
doucement je suis désolé|Softly, i'm sorry
ensemble je suis désolé|Together, i'm sorry
toujours pour toujours|Always, forever
maintenant pour toujours|Right now, forever
encore pour toujours|Once again, forever
dans mon cœur pour toujours|In my heart, forever
chaque nuit pour toujours|Every night, forever
rien que pour toi pour toujours|Just for you, forever
doucement pour toujours|Softly, forever
ensemble pour toujours|Together, forever
toujours à jamais|Always, forever
maintenant à jamais|Right now, forever
encore à jamais|Once again, forever
dans mon cœur à jamais|In my heart, forever
chaque nuit à jamais|Every night, forever
rien que pour toi à jamais|Just for you, forever
doucement à jamais|Softly, forever
ensemble à jamais|Together, forever
toujours rien que toi|Always, only you
maintenant rien que toi|Right now, only you
encore rien que toi|Once again, only you
dans mon cœur rien que toi|In my heart, only you
chaque nuit rien que toi|Every night, only you
rien que pour toi rien que toi|Just for you, only you
doucement rien que toi|Softly, only you
ensemble rien que toi|Together, only you
toujours prends ma main|Always, take my hand
maintenant prends ma main|Right now, take my hand
encore prends ma main|Once again, take my hand
dans mon cœur prends ma main|In my heart, take my hand
chaque nuit prends ma main|Every night, take my hand
rien que pour toi prends ma main|Just for you, take my hand
doucement prends ma main|Softly, take my hand
ensemble prends ma main|Together, take my hand
toujours dans mes rêves|Always, in my dreams
maintenant dans mes rêves|Right now, in my dreams
encore dans mes rêves|Once again, in my dreams
dans mon cœur dans mes rêves|In my heart, in my dreams
chaque nuit dans mes rêves|Every night, in my dreams
rien que pour toi dans mes rêves|Just for you, in my dreams
doucement dans mes rêves|Softly, in my dreams
ensemble dans mes rêves|Together, in my dreams
toujours sous les étoiles|Always, under the stars
maintenant sous les étoiles|Right now, under the stars
encore sous les étoiles|Once again, under the stars
dans mon cœur sous les étoiles|In my heart, under the stars
chaque nuit sous les étoiles|Every night, under the stars
rien que pour toi sous les étoiles|Just for you, under the stars
doucement sous les étoiles|Softly, under the stars
ensemble sous les étoiles|Together, under the stars
toujours clair de lune|Always, moonlight
maintenant clair de lune|Right now, moonlight
encore clair de lune|Once again, moonlight
dans mon cœur clair de lune|In my heart, moonlight
chaque nuit clair de lune|Every night, moonlight
rien que pour toi clair de lune|Just for you, moonlight
doucement clair de lune|Softly, moonlight
ensemble clair de lune|Together, moonlight
toujours mon cœur bat|Always, my heart beats
maintenant mon cœur bat|Right now, my heart beats
encore mon cœur bat|Once again, my heart beats
dans mon cœur mon cœur bat|In my heart, my heart beats
chaque nuit mon cœur bat|Every night, my heart beats
rien que pour toi mon cœur bat|Just for you, my heart beats
doucement mon cœur bat|Softly, my heart beats
ensemble mon cœur bat|Together, my heart beats
toujours je t'attendrai|Always, I will wait for you
maintenant je t'attendrai|Right now, I will wait for you
encore je t'attendrai|Once again, I will wait for you
dans mon cœur je t'attendrai|In my heart, I will wait for you
chaque nuit je t'attendrai|Every night, I will wait for you
rien que pour toi je t'attendrai|Just for you, I will wait for you
doucement je t'attendrai|Softly, I will wait for you
ensemble je t'attendrai|Together, I will wait for you
toujours ne m'oublie pas|Always, don't forget me
maintenant ne m'oublie pas|Right now, don't forget me
encore ne m'oublie pas|Once again, don't forget me
dans mon cœur ne m'oublie pas|In my heart, don't forget me
chaque nuit ne m'oublie pas|Every night, don't forget me
rien que pour toi ne m'oublie pas|Just for you, don't forget me
doucement ne m'oublie pas|Softly, don't forget me
ensemble ne m'oublie pas|Together, don't forget me
toujours ce soir|Always, tonight
maintenant ce soir|Right now, tonight
encore ce soir|Once again, tonight
dans mon cœur ce soir|In my heart, tonight
chaque nuit ce soir|Every night, tonight
rien que pour toi ce soir|Just for you, tonight
doucement ce soir|Softly, tonight
ensemble ce soir|Together, tonight
toujours chaque jour|Always, every day
maintenant chaque jour|Right now, every day
encore chaque jour|Once again, every day
dans mon cœur chaque jour|In my heart, every day
chaque nuit chaque jour|Every night, every day
rien que pour toi chaque jour|Just for you, every day
doucement chaque jour|Softly, every day
ensemble chaque jour|Together, every day
toujours toi et moi|Always, you and me
maintenant toi et moi|Right now, you and me
encore toi et moi|Once again, you and me
dans mon cœur toi et moi|In my heart, you and me
chaque nuit toi et moi|Every night, you and me
rien que pour toi toi et moi|Just for you, you and me
doucement toi et moi|Softly, you and me
ensemble toi et moi|Together, you and me
"""

    private const val PACK_PORTUGUESEBASE = """
eu te amo|I love you
estou com saudade|I miss you deeply
não vai embora|Don't go away
fica comigo|Stay with me
não chore|Don't cry
obrigado por tudo|Thank you for everything
me perdoa|Forgive me
para sempre|Forever
só você|Only you
segura minha mão|Hold my hand
nos meus sonhos|In my dreams
sob as estrelas|Under the stars
meu coração|My heart
eu vou te esperar|I will wait for you
não me esqueça|Don't forget me
esta noite|Tonight
todo dia|Every day
você e eu|You and me
vem dançar|Come dance
me beija|Kiss me
me abraça|Hug me
seu sorriso|Your smile
sua voz|Your voice
sem você|Without you
com você|With you
minha vida|My life
meu amor|My love
tudo vai ficar bem|Everything will be fine
"""

    private const val PACK_PORTUGUESEPOETIC = """
sempre eu te amo|Always, I love you
agora eu te amo|Right now, I love you
de novo eu te amo|Once again, I love you
no meu coração eu te amo|In my heart, I love you
toda noite eu te amo|Every night, I love you
só por você eu te amo|Only for you, I love you
devagar eu te amo|Slowly, I love you
juntos eu te amo|Together, I love you
sempre estou com saudade|Always, I miss you deeply
agora estou com saudade|Right now, I miss you deeply
de novo estou com saudade|Once again, I miss you deeply
no meu coração estou com saudade|In my heart, I miss you deeply
toda noite estou com saudade|Every night, I miss you deeply
só por você estou com saudade|Only for you, I miss you deeply
devagar estou com saudade|Slowly, I miss you deeply
juntos estou com saudade|Together, I miss you deeply
sempre não vai embora|Always, don't go away
agora não vai embora|Right now, don't go away
de novo não vai embora|Once again, don't go away
no meu coração não vai embora|In my heart, don't go away
toda noite não vai embora|Every night, don't go away
só por você não vai embora|Only for you, don't go away
devagar não vai embora|Slowly, don't go away
juntos não vai embora|Together, don't go away
sempre fica comigo|Always, stay with me
agora fica comigo|Right now, stay with me
de novo fica comigo|Once again, stay with me
no meu coração fica comigo|In my heart, stay with me
toda noite fica comigo|Every night, stay with me
só por você fica comigo|Only for you, stay with me
devagar fica comigo|Slowly, stay with me
juntos fica comigo|Together, stay with me
sempre não chore|Always, don't cry
agora não chore|Right now, don't cry
de novo não chore|Once again, don't cry
no meu coração não chore|In my heart, don't cry
toda noite não chore|Every night, don't cry
só por você não chore|Only for you, don't cry
devagar não chore|Slowly, don't cry
juntos não chore|Together, don't cry
sempre obrigado por tudo|Always, thank you for everything
agora obrigado por tudo|Right now, thank you for everything
de novo obrigado por tudo|Once again, thank you for everything
no meu coração obrigado por tudo|In my heart, thank you for everything
toda noite obrigado por tudo|Every night, thank you for everything
só por você obrigado por tudo|Only for you, thank you for everything
devagar obrigado por tudo|Slowly, thank you for everything
juntos obrigado por tudo|Together, thank you for everything
sempre me perdoa|Always, forgive me
agora me perdoa|Right now, forgive me
de novo me perdoa|Once again, forgive me
no meu coração me perdoa|In my heart, forgive me
toda noite me perdoa|Every night, forgive me
só por você me perdoa|Only for you, forgive me
devagar me perdoa|Slowly, forgive me
juntos me perdoa|Together, forgive me
sempre para sempre|Always, forever
agora para sempre|Right now, forever
de novo para sempre|Once again, forever
no meu coração para sempre|In my heart, forever
toda noite para sempre|Every night, forever
só por você para sempre|Only for you, forever
devagar para sempre|Slowly, forever
juntos para sempre|Together, forever
sempre só você|Always, only you
agora só você|Right now, only you
de novo só você|Once again, only you
no meu coração só você|In my heart, only you
toda noite só você|Every night, only you
só por você só você|Only for you, only you
devagar só você|Slowly, only you
juntos só você|Together, only you
sempre segura minha mão|Always, hold my hand
agora segura minha mão|Right now, hold my hand
de novo segura minha mão|Once again, hold my hand
no meu coração segura minha mão|In my heart, hold my hand
toda noite segura minha mão|Every night, hold my hand
só por você segura minha mão|Only for you, hold my hand
devagar segura minha mão|Slowly, hold my hand
juntos segura minha mão|Together, hold my hand
sempre nos meus sonhos|Always, in my dreams
agora nos meus sonhos|Right now, in my dreams
de novo nos meus sonhos|Once again, in my dreams
no meu coração nos meus sonhos|In my heart, in my dreams
toda noite nos meus sonhos|Every night, in my dreams
só por você nos meus sonhos|Only for you, in my dreams
devagar nos meus sonhos|Slowly, in my dreams
juntos nos meus sonhos|Together, in my dreams
sempre sob as estrelas|Always, under the stars
agora sob as estrelas|Right now, under the stars
de novo sob as estrelas|Once again, under the stars
no meu coração sob as estrelas|In my heart, under the stars
toda noite sob as estrelas|Every night, under the stars
só por você sob as estrelas|Only for you, under the stars
devagar sob as estrelas|Slowly, under the stars
juntos sob as estrelas|Together, under the stars
sempre meu coração|Always, my heart
agora meu coração|Right now, my heart
de novo meu coração|Once again, my heart
no meu coração meu coração|In my heart, my heart
toda noite meu coração|Every night, my heart
só por você meu coração|Only for you, my heart
devagar meu coração|Slowly, my heart
juntos meu coração|Together, my heart
sempre eu vou te esperar|Always, I will wait for you
agora eu vou te esperar|Right now, I will wait for you
de novo eu vou te esperar|Once again, I will wait for you
no meu coração eu vou te esperar|In my heart, I will wait for you
toda noite eu vou te esperar|Every night, I will wait for you
só por você eu vou te esperar|Only for you, I will wait for you
devagar eu vou te esperar|Slowly, I will wait for you
juntos eu vou te esperar|Together, I will wait for you
sempre não me esqueça|Always, don't forget me
agora não me esqueça|Right now, don't forget me
de novo não me esqueça|Once again, don't forget me
no meu coração não me esqueça|In my heart, don't forget me
toda noite não me esqueça|Every night, don't forget me
só por você não me esqueça|Only for you, don't forget me
devagar não me esqueça|Slowly, don't forget me
juntos não me esqueça|Together, don't forget me
sempre esta noite|Always, tonight
agora esta noite|Right now, tonight
de novo esta noite|Once again, tonight
no meu coração esta noite|In my heart, tonight
toda noite esta noite|Every night, tonight
só por você esta noite|Only for you, tonight
devagar esta noite|Slowly, tonight
juntos esta noite|Together, tonight
sempre todo dia|Always, every day
agora todo dia|Right now, every day
de novo todo dia|Once again, every day
no meu coração todo dia|In my heart, every day
toda noite todo dia|Every night, every day
só por você todo dia|Only for you, every day
devagar todo dia|Slowly, every day
juntos todo dia|Together, every day
sempre você e eu|Always, you and me
agora você e eu|Right now, you and me
de novo você e eu|Once again, you and me
no meu coração você e eu|In my heart, you and me
toda noite você e eu|Every night, you and me
só por você você e eu|Only for you, you and me
devagar você e eu|Slowly, you and me
juntos você e eu|Together, you and me
sempre vem dançar|Always, come dance
agora vem dançar|Right now, come dance
de novo vem dançar|Once again, come dance
no meu coração vem dançar|In my heart, come dance
toda noite vem dançar|Every night, come dance
só por você vem dançar|Only for you, come dance
devagar vem dançar|Slowly, come dance
juntos vem dançar|Together, come dance
sempre me beija|Always, kiss me
agora me beija|Right now, kiss me
de novo me beija|Once again, kiss me
no meu coração me beija|In my heart, kiss me
toda noite me beija|Every night, kiss me
só por você me beija|Only for you, kiss me
devagar me beija|Slowly, kiss me
juntos me beija|Together, kiss me
sempre me abraça|Always, hug me
agora me abraça|Right now, hug me
de novo me abraça|Once again, hug me
no meu coração me abraça|In my heart, hug me
toda noite me abraça|Every night, hug me
só por você me abraça|Only for you, hug me
devagar me abraça|Slowly, hug me
juntos me abraça|Together, hug me
sempre seu sorriso|Always, your smile
agora seu sorriso|Right now, your smile
de novo seu sorriso|Once again, your smile
no meu coração seu sorriso|In my heart, your smile
toda noite seu sorriso|Every night, your smile
só por você seu sorriso|Only for you, your smile
devagar seu sorriso|Slowly, your smile
juntos seu sorriso|Together, your smile
"""

    private const val PACK_ITALIANBASE = """
ti amo|I love you
ti voglio bene|I love you dearly
mi manchi|I miss you
non te ne andare|Don't go away
resta con me|Stay with me
non piangere|Don't cry
grazie di tutto|Thank you for everything
perdonami|Forgive me
mi dispiace|I'm sorry
per sempre|Forever
solo tu|Only you
prendi la mia mano|Take my hand
nei miei sogni|In my dreams
sotto le stelle|Under the stars
chiaro di luna|Moonlight
cuore mio|My heart
ti aspetterò|I will wait for you
non dimenticarmi|Don't forget me
questa notte|Tonight
ogni giorno|Every day
tu ed io|You and me
balla con me|Dance with me
baciami|Kiss me
abbracciami|Hold me
il tuo sorriso|Your smile
la tua voce|Your voice
senza di te|Without you
con te|With you
amore mio|My love
andrà tutto bene|Everything will be alright
"""

    private const val PACK_ITALIANPOETIC = """
sempre ti amo|Always, I love you
adesso ti amo|Right now, I love you
ancora ti amo|Once again, I love you
nel mio cuore ti amo|In my heart, I love you
ogni notte ti amo|Every night, I love you
solo per te ti amo|Only for you, I love you
piano ti amo|Softly, I love you
insieme ti amo|Together, I love you
sempre ti voglio bene|Always, I love you dearly
adesso ti voglio bene|Right now, I love you dearly
ancora ti voglio bene|Once again, I love you dearly
nel mio cuore ti voglio bene|In my heart, I love you dearly
ogni notte ti voglio bene|Every night, I love you dearly
solo per te ti voglio bene|Only for you, I love you dearly
piano ti voglio bene|Softly, I love you dearly
insieme ti voglio bene|Together, I love you dearly
sempre mi manchi|Always, I miss you
adesso mi manchi|Right now, I miss you
ancora mi manchi|Once again, I miss you
nel mio cuore mi manchi|In my heart, I miss you
ogni notte mi manchi|Every night, I miss you
solo per te mi manchi|Only for you, I miss you
piano mi manchi|Softly, I miss you
insieme mi manchi|Together, I miss you
sempre non te ne andare|Always, don't go away
adesso non te ne andare|Right now, don't go away
ancora non te ne andare|Once again, don't go away
nel mio cuore non te ne andare|In my heart, don't go away
ogni notte non te ne andare|Every night, don't go away
solo per te non te ne andare|Only for you, don't go away
piano non te ne andare|Softly, don't go away
insieme non te ne andare|Together, don't go away
sempre resta con me|Always, stay with me
adesso resta con me|Right now, stay with me
ancora resta con me|Once again, stay with me
nel mio cuore resta con me|In my heart, stay with me
ogni notte resta con me|Every night, stay with me
solo per te resta con me|Only for you, stay with me
piano resta con me|Softly, stay with me
insieme resta con me|Together, stay with me
sempre non piangere|Always, don't cry
adesso non piangere|Right now, don't cry
ancora non piangere|Once again, don't cry
nel mio cuore non piangere|In my heart, don't cry
ogni notte non piangere|Every night, don't cry
solo per te non piangere|Only for you, don't cry
piano non piangere|Softly, don't cry
insieme non piangere|Together, don't cry
sempre grazie di tutto|Always, thank you for everything
adesso grazie di tutto|Right now, thank you for everything
ancora grazie di tutto|Once again, thank you for everything
nel mio cuore grazie di tutto|In my heart, thank you for everything
ogni notte grazie di tutto|Every night, thank you for everything
solo per te grazie di tutto|Only for you, thank you for everything
piano grazie di tutto|Softly, thank you for everything
insieme grazie di tutto|Together, thank you for everything
sempre perdonami|Always, forgive me
adesso perdonami|Right now, forgive me
ancora perdonami|Once again, forgive me
nel mio cuore perdonami|In my heart, forgive me
ogni notte perdonami|Every night, forgive me
solo per te perdonami|Only for you, forgive me
piano perdonami|Softly, forgive me
insieme perdonami|Together, forgive me
sempre mi dispiace|Always, i'm sorry
adesso mi dispiace|Right now, i'm sorry
ancora mi dispiace|Once again, i'm sorry
nel mio cuore mi dispiace|In my heart, i'm sorry
ogni notte mi dispiace|Every night, i'm sorry
solo per te mi dispiace|Only for you, i'm sorry
piano mi dispiace|Softly, i'm sorry
insieme mi dispiace|Together, i'm sorry
sempre per sempre|Always, forever
adesso per sempre|Right now, forever
ancora per sempre|Once again, forever
nel mio cuore per sempre|In my heart, forever
ogni notte per sempre|Every night, forever
solo per te per sempre|Only for you, forever
piano per sempre|Softly, forever
insieme per sempre|Together, forever
sempre solo tu|Always, only you
adesso solo tu|Right now, only you
ancora solo tu|Once again, only you
nel mio cuore solo tu|In my heart, only you
ogni notte solo tu|Every night, only you
solo per te solo tu|Only for you, only you
piano solo tu|Softly, only you
insieme solo tu|Together, only you
sempre prendi la mia mano|Always, take my hand
adesso prendi la mia mano|Right now, take my hand
ancora prendi la mia mano|Once again, take my hand
nel mio cuore prendi la mia mano|In my heart, take my hand
ogni notte prendi la mia mano|Every night, take my hand
solo per te prendi la mia mano|Only for you, take my hand
piano prendi la mia mano|Softly, take my hand
insieme prendi la mia mano|Together, take my hand
sempre nei miei sogni|Always, in my dreams
adesso nei miei sogni|Right now, in my dreams
ancora nei miei sogni|Once again, in my dreams
nel mio cuore nei miei sogni|In my heart, in my dreams
ogni notte nei miei sogni|Every night, in my dreams
solo per te nei miei sogni|Only for you, in my dreams
piano nei miei sogni|Softly, in my dreams
insieme nei miei sogni|Together, in my dreams
sempre sotto le stelle|Always, under the stars
adesso sotto le stelle|Right now, under the stars
ancora sotto le stelle|Once again, under the stars
nel mio cuore sotto le stelle|In my heart, under the stars
ogni notte sotto le stelle|Every night, under the stars
solo per te sotto le stelle|Only for you, under the stars
piano sotto le stelle|Softly, under the stars
insieme sotto le stelle|Together, under the stars
sempre chiaro di luna|Always, moonlight
adesso chiaro di luna|Right now, moonlight
ancora chiaro di luna|Once again, moonlight
nel mio cuore chiaro di luna|In my heart, moonlight
ogni notte chiaro di luna|Every night, moonlight
solo per te chiaro di luna|Only for you, moonlight
piano chiaro di luna|Softly, moonlight
insieme chiaro di luna|Together, moonlight
sempre cuore mio|Always, my heart
adesso cuore mio|Right now, my heart
ancora cuore mio|Once again, my heart
nel mio cuore cuore mio|In my heart, my heart
ogni notte cuore mio|Every night, my heart
solo per te cuore mio|Only for you, my heart
piano cuore mio|Softly, my heart
insieme cuore mio|Together, my heart
sempre ti aspetterò|Always, I will wait for you
adesso ti aspetterò|Right now, I will wait for you
ancora ti aspetterò|Once again, I will wait for you
nel mio cuore ti aspetterò|In my heart, I will wait for you
ogni notte ti aspetterò|Every night, I will wait for you
solo per te ti aspetterò|Only for you, I will wait for you
piano ti aspetterò|Softly, I will wait for you
insieme ti aspetterò|Together, I will wait for you
sempre non dimenticarmi|Always, don't forget me
adesso non dimenticarmi|Right now, don't forget me
ancora non dimenticarmi|Once again, don't forget me
nel mio cuore non dimenticarmi|In my heart, don't forget me
ogni notte non dimenticarmi|Every night, don't forget me
solo per te non dimenticarmi|Only for you, don't forget me
piano non dimenticarmi|Softly, don't forget me
insieme non dimenticarmi|Together, don't forget me
sempre questa notte|Always, tonight
adesso questa notte|Right now, tonight
ancora questa notte|Once again, tonight
nel mio cuore questa notte|In my heart, tonight
ogni notte questa notte|Every night, tonight
solo per te questa notte|Only for you, tonight
piano questa notte|Softly, tonight
insieme questa notte|Together, tonight
sempre ogni giorno|Always, every day
adesso ogni giorno|Right now, every day
ancora ogni giorno|Once again, every day
nel mio cuore ogni giorno|In my heart, every day
ogni notte ogni giorno|Every night, every day
solo per te ogni giorno|Only for you, every day
piano ogni giorno|Softly, every day
insieme ogni giorno|Together, every day
sempre tu ed io|Always, you and me
adesso tu ed io|Right now, you and me
ancora tu ed io|Once again, you and me
nel mio cuore tu ed io|In my heart, you and me
ogni notte tu ed io|Every night, you and me
solo per te tu ed io|Only for you, you and me
piano tu ed io|Softly, you and me
insieme tu ed io|Together, you and me
sempre balla con me|Always, dance with me
adesso balla con me|Right now, dance with me
ancora balla con me|Once again, dance with me
nel mio cuore balla con me|In my heart, dance with me
ogni notte balla con me|Every night, dance with me
solo per te balla con me|Only for you, dance with me
piano balla con me|Softly, dance with me
insieme balla con me|Together, dance with me
"""

    private const val PACK_GERMANBASE = """
ich liebe dich|I love you
ich vermisse dich|I miss you
geh nicht weg|Don't go away
bleib bei mir|Stay with me
wein nicht|Don't cry
danke für alles|Thank you for everything
verzeih mir|Forgive me
es tut mir leid|I'm sorry
für immer|Forever
nur du|Only you
nimm meine hand|Take my hand
in meinen träumen|In my dreams
unter den sternen|Under the stars
mondlicht|Moonlight
mein herz|My heart
ich warte auf dich|I'm waiting for you
vergiss mich nicht|Don't forget me
heute nacht|Tonight
jeden tag|Every day
du und ich|You and me
tanz mit mir|Dance with me
küss mich|Kiss me
halt mich fest|Hold me tight
dein lächeln|Your smile
deine stimme|Your voice
ohne dich|Without you
mit dir|With you
alles wird gut|Everything will be alright
"""

    private const val PACK_GERMANPOETIC = """
immer ich liebe dich|Always, I love you
jetzt ich liebe dich|Right now, I love you
noch einmal ich liebe dich|Once again, I love you
in meinem herzen ich liebe dich|In my heart, I love you
jede nacht ich liebe dich|Every night, I love you
nur für dich ich liebe dich|Only for you, I love you
leise ich liebe dich|Quietly, I love you
zusammen ich liebe dich|Together, I love you
immer ich vermisse dich|Always, I miss you
jetzt ich vermisse dich|Right now, I miss you
noch einmal ich vermisse dich|Once again, I miss you
in meinem herzen ich vermisse dich|In my heart, I miss you
jede nacht ich vermisse dich|Every night, I miss you
nur für dich ich vermisse dich|Only for you, I miss you
leise ich vermisse dich|Quietly, I miss you
zusammen ich vermisse dich|Together, I miss you
immer geh nicht weg|Always, don't go away
jetzt geh nicht weg|Right now, don't go away
noch einmal geh nicht weg|Once again, don't go away
in meinem herzen geh nicht weg|In my heart, don't go away
jede nacht geh nicht weg|Every night, don't go away
nur für dich geh nicht weg|Only for you, don't go away
leise geh nicht weg|Quietly, don't go away
zusammen geh nicht weg|Together, don't go away
immer bleib bei mir|Always, stay with me
jetzt bleib bei mir|Right now, stay with me
noch einmal bleib bei mir|Once again, stay with me
in meinem herzen bleib bei mir|In my heart, stay with me
jede nacht bleib bei mir|Every night, stay with me
nur für dich bleib bei mir|Only for you, stay with me
leise bleib bei mir|Quietly, stay with me
zusammen bleib bei mir|Together, stay with me
immer wein nicht|Always, don't cry
jetzt wein nicht|Right now, don't cry
noch einmal wein nicht|Once again, don't cry
in meinem herzen wein nicht|In my heart, don't cry
jede nacht wein nicht|Every night, don't cry
nur für dich wein nicht|Only for you, don't cry
leise wein nicht|Quietly, don't cry
zusammen wein nicht|Together, don't cry
immer danke für alles|Always, thank you for everything
jetzt danke für alles|Right now, thank you for everything
noch einmal danke für alles|Once again, thank you for everything
in meinem herzen danke für alles|In my heart, thank you for everything
jede nacht danke für alles|Every night, thank you for everything
nur für dich danke für alles|Only for you, thank you for everything
leise danke für alles|Quietly, thank you for everything
zusammen danke für alles|Together, thank you for everything
immer verzeih mir|Always, forgive me
jetzt verzeih mir|Right now, forgive me
noch einmal verzeih mir|Once again, forgive me
in meinem herzen verzeih mir|In my heart, forgive me
jede nacht verzeih mir|Every night, forgive me
nur für dich verzeih mir|Only for you, forgive me
leise verzeih mir|Quietly, forgive me
zusammen verzeih mir|Together, forgive me
immer es tut mir leid|Always, i'm sorry
jetzt es tut mir leid|Right now, i'm sorry
noch einmal es tut mir leid|Once again, i'm sorry
in meinem herzen es tut mir leid|In my heart, i'm sorry
jede nacht es tut mir leid|Every night, i'm sorry
nur für dich es tut mir leid|Only for you, i'm sorry
leise es tut mir leid|Quietly, i'm sorry
zusammen es tut mir leid|Together, i'm sorry
immer für immer|Always, forever
jetzt für immer|Right now, forever
noch einmal für immer|Once again, forever
in meinem herzen für immer|In my heart, forever
jede nacht für immer|Every night, forever
nur für dich für immer|Only for you, forever
leise für immer|Quietly, forever
zusammen für immer|Together, forever
immer nur du|Always, only you
jetzt nur du|Right now, only you
noch einmal nur du|Once again, only you
in meinem herzen nur du|In my heart, only you
jede nacht nur du|Every night, only you
nur für dich nur du|Only for you, only you
leise nur du|Quietly, only you
zusammen nur du|Together, only you
immer nimm meine hand|Always, take my hand
jetzt nimm meine hand|Right now, take my hand
noch einmal nimm meine hand|Once again, take my hand
in meinem herzen nimm meine hand|In my heart, take my hand
jede nacht nimm meine hand|Every night, take my hand
nur für dich nimm meine hand|Only for you, take my hand
leise nimm meine hand|Quietly, take my hand
zusammen nimm meine hand|Together, take my hand
immer in meinen träumen|Always, in my dreams
jetzt in meinen träumen|Right now, in my dreams
noch einmal in meinen träumen|Once again, in my dreams
in meinem herzen in meinen träumen|In my heart, in my dreams
jede nacht in meinen träumen|Every night, in my dreams
nur für dich in meinen träumen|Only for you, in my dreams
leise in meinen träumen|Quietly, in my dreams
zusammen in meinen träumen|Together, in my dreams
immer unter den sternen|Always, under the stars
jetzt unter den sternen|Right now, under the stars
noch einmal unter den sternen|Once again, under the stars
in meinem herzen unter den sternen|In my heart, under the stars
jede nacht unter den sternen|Every night, under the stars
nur für dich unter den sternen|Only for you, under the stars
leise unter den sternen|Quietly, under the stars
zusammen unter den sternen|Together, under the stars
immer mondlicht|Always, moonlight
jetzt mondlicht|Right now, moonlight
noch einmal mondlicht|Once again, moonlight
in meinem herzen mondlicht|In my heart, moonlight
jede nacht mondlicht|Every night, moonlight
nur für dich mondlicht|Only for you, moonlight
leise mondlicht|Quietly, moonlight
zusammen mondlicht|Together, moonlight
immer mein herz|Always, my heart
jetzt mein herz|Right now, my heart
noch einmal mein herz|Once again, my heart
in meinem herzen mein herz|In my heart, my heart
jede nacht mein herz|Every night, my heart
nur für dich mein herz|Only for you, my heart
leise mein herz|Quietly, my heart
zusammen mein herz|Together, my heart
immer ich warte auf dich|Always, i'm waiting for you
jetzt ich warte auf dich|Right now, i'm waiting for you
noch einmal ich warte auf dich|Once again, i'm waiting for you
in meinem herzen ich warte auf dich|In my heart, i'm waiting for you
jede nacht ich warte auf dich|Every night, i'm waiting for you
nur für dich ich warte auf dich|Only for you, i'm waiting for you
leise ich warte auf dich|Quietly, i'm waiting for you
zusammen ich warte auf dich|Together, i'm waiting for you
immer vergiss mich nicht|Always, don't forget me
jetzt vergiss mich nicht|Right now, don't forget me
noch einmal vergiss mich nicht|Once again, don't forget me
in meinem herzen vergiss mich nicht|In my heart, don't forget me
jede nacht vergiss mich nicht|Every night, don't forget me
nur für dich vergiss mich nicht|Only for you, don't forget me
leise vergiss mich nicht|Quietly, don't forget me
zusammen vergiss mich nicht|Together, don't forget me
immer heute nacht|Always, tonight
jetzt heute nacht|Right now, tonight
noch einmal heute nacht|Once again, tonight
in meinem herzen heute nacht|In my heart, tonight
jede nacht heute nacht|Every night, tonight
nur für dich heute nacht|Only for you, tonight
leise heute nacht|Quietly, tonight
zusammen heute nacht|Together, tonight
immer jeden tag|Always, every day
jetzt jeden tag|Right now, every day
noch einmal jeden tag|Once again, every day
in meinem herzen jeden tag|In my heart, every day
jede nacht jeden tag|Every night, every day
nur für dich jeden tag|Only for you, every day
leise jeden tag|Quietly, every day
zusammen jeden tag|Together, every day
immer du und ich|Always, you and me
jetzt du und ich|Right now, you and me
noch einmal du und ich|Once again, you and me
in meinem herzen du und ich|In my heart, you and me
jede nacht du und ich|Every night, you and me
nur für dich du und ich|Only for you, you and me
leise du und ich|Quietly, you and me
zusammen du und ich|Together, you and me
immer tanz mit mir|Always, dance with me
jetzt tanz mit mir|Right now, dance with me
noch einmal tanz mit mir|Once again, dance with me
in meinem herzen tanz mit mir|In my heart, dance with me
jede nacht tanz mit mir|Every night, dance with me
nur für dich tanz mit mir|Only for you, dance with me
leise tanz mit mir|Quietly, dance with me
zusammen tanz mit mir|Together, dance with me
immer küss mich|Always, kiss me
jetzt küss mich|Right now, kiss me
noch einmal küss mich|Once again, kiss me
in meinem herzen küss mich|In my heart, kiss me
jede nacht küss mich|Every night, kiss me
nur für dich küss mich|Only for you, kiss me
leise küss mich|Quietly, kiss me
zusammen küss mich|Together, kiss me
"""

    private const val PACK_FINNISHBASE = """
rakastan sinua|I love you
ikävä sinua|I miss you
älä mene|Don't go
jää luokseni|Stay with me
älä itke|Don't cry
kiitos kaikesta|Thank you for everything
anteeksi|I'm sorry
ikuisesti|Forever
vain sinä|Only you
ota kädestäni|Take my hand
unissani|In my dreams
tähtitaivas|Starry sky
kuunvalo|Moonlight
sydämeni|My heart
odotan sinua|I'll wait for you
älä unohda minua|Don't forget me
tänä yönä|Tonight
sinä ja minä|You and me
tanssi kanssani|Dance with me
liekinheitin|Flamethrower
tuli palaa|The fire burns
kaikki järjestyy|Everything will work out
"""

    private const val PACK_FINNISHPOETIC = """
aina rakastan sinua|Always, I love you
nyt rakastan sinua|Right now, I love you
taas rakastan sinua|Once again, I love you
sydämessäni rakastan sinua|In my heart, I love you
joka yö rakastan sinua|Every night, I love you
vain sinulle rakastan sinua|Only for you, I love you
hiljaa rakastan sinua|Quietly, I love you
yhdessä rakastan sinua|Together, I love you
aina ikävä sinua|Always, I miss you
nyt ikävä sinua|Right now, I miss you
taas ikävä sinua|Once again, I miss you
sydämessäni ikävä sinua|In my heart, I miss you
joka yö ikävä sinua|Every night, I miss you
vain sinulle ikävä sinua|Only for you, I miss you
hiljaa ikävä sinua|Quietly, I miss you
yhdessä ikävä sinua|Together, I miss you
aina älä mene|Always, don't go
nyt älä mene|Right now, don't go
taas älä mene|Once again, don't go
sydämessäni älä mene|In my heart, don't go
joka yö älä mene|Every night, don't go
vain sinulle älä mene|Only for you, don't go
hiljaa älä mene|Quietly, don't go
yhdessä älä mene|Together, don't go
aina jää luokseni|Always, stay with me
nyt jää luokseni|Right now, stay with me
taas jää luokseni|Once again, stay with me
sydämessäni jää luokseni|In my heart, stay with me
joka yö jää luokseni|Every night, stay with me
vain sinulle jää luokseni|Only for you, stay with me
hiljaa jää luokseni|Quietly, stay with me
yhdessä jää luokseni|Together, stay with me
aina älä itke|Always, don't cry
nyt älä itke|Right now, don't cry
taas älä itke|Once again, don't cry
sydämessäni älä itke|In my heart, don't cry
joka yö älä itke|Every night, don't cry
vain sinulle älä itke|Only for you, don't cry
hiljaa älä itke|Quietly, don't cry
yhdessä älä itke|Together, don't cry
aina kiitos kaikesta|Always, thank you for everything
nyt kiitos kaikesta|Right now, thank you for everything
taas kiitos kaikesta|Once again, thank you for everything
sydämessäni kiitos kaikesta|In my heart, thank you for everything
joka yö kiitos kaikesta|Every night, thank you for everything
vain sinulle kiitos kaikesta|Only for you, thank you for everything
hiljaa kiitos kaikesta|Quietly, thank you for everything
yhdessä kiitos kaikesta|Together, thank you for everything
aina anteeksi|Always, i'm sorry
nyt anteeksi|Right now, i'm sorry
taas anteeksi|Once again, i'm sorry
sydämessäni anteeksi|In my heart, i'm sorry
joka yö anteeksi|Every night, i'm sorry
vain sinulle anteeksi|Only for you, i'm sorry
hiljaa anteeksi|Quietly, i'm sorry
yhdessä anteeksi|Together, i'm sorry
aina ikuisesti|Always, forever
nyt ikuisesti|Right now, forever
taas ikuisesti|Once again, forever
sydämessäni ikuisesti|In my heart, forever
joka yö ikuisesti|Every night, forever
vain sinulle ikuisesti|Only for you, forever
hiljaa ikuisesti|Quietly, forever
yhdessä ikuisesti|Together, forever
aina vain sinä|Always, only you
nyt vain sinä|Right now, only you
taas vain sinä|Once again, only you
sydämessäni vain sinä|In my heart, only you
joka yö vain sinä|Every night, only you
vain sinulle vain sinä|Only for you, only you
hiljaa vain sinä|Quietly, only you
yhdessä vain sinä|Together, only you
aina ota kädestäni|Always, take my hand
nyt ota kädestäni|Right now, take my hand
taas ota kädestäni|Once again, take my hand
sydämessäni ota kädestäni|In my heart, take my hand
joka yö ota kädestäni|Every night, take my hand
vain sinulle ota kädestäni|Only for you, take my hand
hiljaa ota kädestäni|Quietly, take my hand
yhdessä ota kädestäni|Together, take my hand
aina unissani|Always, in my dreams
nyt unissani|Right now, in my dreams
taas unissani|Once again, in my dreams
sydämessäni unissani|In my heart, in my dreams
joka yö unissani|Every night, in my dreams
vain sinulle unissani|Only for you, in my dreams
hiljaa unissani|Quietly, in my dreams
yhdessä unissani|Together, in my dreams
aina tähtitaivas|Always, starry sky
nyt tähtitaivas|Right now, starry sky
taas tähtitaivas|Once again, starry sky
sydämessäni tähtitaivas|In my heart, starry sky
joka yö tähtitaivas|Every night, starry sky
vain sinulle tähtitaivas|Only for you, starry sky
hiljaa tähtitaivas|Quietly, starry sky
yhdessä tähtitaivas|Together, starry sky
aina kuunvalo|Always, moonlight
nyt kuunvalo|Right now, moonlight
taas kuunvalo|Once again, moonlight
sydämessäni kuunvalo|In my heart, moonlight
joka yö kuunvalo|Every night, moonlight
vain sinulle kuunvalo|Only for you, moonlight
hiljaa kuunvalo|Quietly, moonlight
yhdessä kuunvalo|Together, moonlight
aina sydämeni|Always, my heart
nyt sydämeni|Right now, my heart
taas sydämeni|Once again, my heart
sydämessäni sydämeni|In my heart, my heart
joka yö sydämeni|Every night, my heart
vain sinulle sydämeni|Only for you, my heart
hiljaa sydämeni|Quietly, my heart
yhdessä sydämeni|Together, my heart
aina odotan sinua|Always, i'll wait for you
nyt odotan sinua|Right now, i'll wait for you
taas odotan sinua|Once again, i'll wait for you
sydämessäni odotan sinua|In my heart, i'll wait for you
joka yö odotan sinua|Every night, i'll wait for you
vain sinulle odotan sinua|Only for you, i'll wait for you
hiljaa odotan sinua|Quietly, i'll wait for you
yhdessä odotan sinua|Together, i'll wait for you
aina älä unohda minua|Always, don't forget me
nyt älä unohda minua|Right now, don't forget me
taas älä unohda minua|Once again, don't forget me
sydämessäni älä unohda minua|In my heart, don't forget me
joka yö älä unohda minua|Every night, don't forget me
vain sinulle älä unohda minua|Only for you, don't forget me
hiljaa älä unohda minua|Quietly, don't forget me
yhdessä älä unohda minua|Together, don't forget me
aina tänä yönä|Always, tonight
nyt tänä yönä|Right now, tonight
taas tänä yönä|Once again, tonight
sydämessäni tänä yönä|In my heart, tonight
joka yö tänä yönä|Every night, tonight
vain sinulle tänä yönä|Only for you, tonight
hiljaa tänä yönä|Quietly, tonight
yhdessä tänä yönä|Together, tonight
aina sinä ja minä|Always, you and me
nyt sinä ja minä|Right now, you and me
taas sinä ja minä|Once again, you and me
sydämessäni sinä ja minä|In my heart, you and me
joka yö sinä ja minä|Every night, you and me
vain sinulle sinä ja minä|Only for you, you and me
hiljaa sinä ja minä|Quietly, you and me
yhdessä sinä ja minä|Together, you and me
aina tanssi kanssani|Always, dance with me
nyt tanssi kanssani|Right now, dance with me
taas tanssi kanssani|Once again, dance with me
sydämessäni tanssi kanssani|In my heart, dance with me
joka yö tanssi kanssani|Every night, dance with me
vain sinulle tanssi kanssani|Only for you, dance with me
hiljaa tanssi kanssani|Quietly, dance with me
yhdessä tanssi kanssani|Together, dance with me
aina liekinheitin|Always, flamethrower
nyt liekinheitin|Right now, flamethrower
taas liekinheitin|Once again, flamethrower
sydämessäni liekinheitin|In my heart, flamethrower
joka yö liekinheitin|Every night, flamethrower
vain sinulle liekinheitin|Only for you, flamethrower
hiljaa liekinheitin|Quietly, flamethrower
yhdessä liekinheitin|Together, flamethrower
aina tuli palaa|Always, the fire burns
nyt tuli palaa|Right now, the fire burns
taas tuli palaa|Once again, the fire burns
sydämessäni tuli palaa|In my heart, the fire burns
joka yö tuli palaa|Every night, the fire burns
vain sinulle tuli palaa|Only for you, the fire burns
hiljaa tuli palaa|Quietly, the fire burns
yhdessä tuli palaa|Together, the fire burns
aina kaikki järjestyy|Always, everything will work out
nyt kaikki järjestyy|Right now, everything will work out
taas kaikki järjestyy|Once again, everything will work out
sydämessäni kaikki järjestyy|In my heart, everything will work out
joka yö kaikki järjestyy|Every night, everything will work out
vain sinulle kaikki järjestyy|Only for you, everything will work out
hiljaa kaikki järjestyy|Quietly, everything will work out
yhdessä kaikki järjestyy|Together, everything will work out
"""

    private const val PACK_RUSSIANBASE = """
я люблю тебя|I love you
я скучаю по тебе|I miss you
не уходи|Don't leave
останься со мной|Stay with me
не плачь|Don't cry
спасибо за всё|Thank you for everything
прости меня|Forgive me
навсегда|Forever
только ты|Only you
возьми мою руку|Take my hand
в моих снах|In my dreams
под звёздами|Under the stars
лунный свет|Moonlight
моё сердце|My heart
я буду ждать|I will wait
не забывай меня|Don't forget me
этой ночью|Tonight
ты и я|You and me
танцуй со мной|Dance with me
обними меня|Hold me
без тебя|Without you
всё будет хорошо|Everything will be fine
"""

    private const val PACK_RUSSIANPOETIC = """
всегда я люблю тебя|Always, I love you
сейчас я люблю тебя|Right now, I love you
снова я люблю тебя|Once again, I love you
в моём сердце я люблю тебя|In my heart, I love you
каждую ночь я люблю тебя|Every night, I love you
только для тебя я люблю тебя|Only for you, I love you
тихо я люблю тебя|Quietly, I love you
вместе я люблю тебя|Together, I love you
всегда я скучаю по тебе|Always, I miss you
сейчас я скучаю по тебе|Right now, I miss you
снова я скучаю по тебе|Once again, I miss you
в моём сердце я скучаю по тебе|In my heart, I miss you
каждую ночь я скучаю по тебе|Every night, I miss you
только для тебя я скучаю по тебе|Only for you, I miss you
тихо я скучаю по тебе|Quietly, I miss you
вместе я скучаю по тебе|Together, I miss you
всегда не уходи|Always, don't leave
сейчас не уходи|Right now, don't leave
снова не уходи|Once again, don't leave
в моём сердце не уходи|In my heart, don't leave
каждую ночь не уходи|Every night, don't leave
только для тебя не уходи|Only for you, don't leave
тихо не уходи|Quietly, don't leave
вместе не уходи|Together, don't leave
всегда останься со мной|Always, stay with me
сейчас останься со мной|Right now, stay with me
снова останься со мной|Once again, stay with me
в моём сердце останься со мной|In my heart, stay with me
каждую ночь останься со мной|Every night, stay with me
только для тебя останься со мной|Only for you, stay with me
тихо останься со мной|Quietly, stay with me
вместе останься со мной|Together, stay with me
всегда не плачь|Always, don't cry
сейчас не плачь|Right now, don't cry
снова не плачь|Once again, don't cry
в моём сердце не плачь|In my heart, don't cry
каждую ночь не плачь|Every night, don't cry
только для тебя не плачь|Only for you, don't cry
тихо не плачь|Quietly, don't cry
вместе не плачь|Together, don't cry
всегда спасибо за всё|Always, thank you for everything
сейчас спасибо за всё|Right now, thank you for everything
снова спасибо за всё|Once again, thank you for everything
в моём сердце спасибо за всё|In my heart, thank you for everything
каждую ночь спасибо за всё|Every night, thank you for everything
только для тебя спасибо за всё|Only for you, thank you for everything
тихо спасибо за всё|Quietly, thank you for everything
вместе спасибо за всё|Together, thank you for everything
всегда прости меня|Always, forgive me
сейчас прости меня|Right now, forgive me
снова прости меня|Once again, forgive me
в моём сердце прости меня|In my heart, forgive me
каждую ночь прости меня|Every night, forgive me
только для тебя прости меня|Only for you, forgive me
тихо прости меня|Quietly, forgive me
вместе прости меня|Together, forgive me
всегда навсегда|Always, forever
сейчас навсегда|Right now, forever
снова навсегда|Once again, forever
в моём сердце навсегда|In my heart, forever
каждую ночь навсегда|Every night, forever
только для тебя навсегда|Only for you, forever
тихо навсегда|Quietly, forever
вместе навсегда|Together, forever
всегда только ты|Always, only you
сейчас только ты|Right now, only you
снова только ты|Once again, only you
в моём сердце только ты|In my heart, only you
каждую ночь только ты|Every night, only you
только для тебя только ты|Only for you, only you
тихо только ты|Quietly, only you
вместе только ты|Together, only you
всегда возьми мою руку|Always, take my hand
сейчас возьми мою руку|Right now, take my hand
снова возьми мою руку|Once again, take my hand
в моём сердце возьми мою руку|In my heart, take my hand
каждую ночь возьми мою руку|Every night, take my hand
только для тебя возьми мою руку|Only for you, take my hand
тихо возьми мою руку|Quietly, take my hand
вместе возьми мою руку|Together, take my hand
всегда в моих снах|Always, in my dreams
сейчас в моих снах|Right now, in my dreams
снова в моих снах|Once again, in my dreams
в моём сердце в моих снах|In my heart, in my dreams
каждую ночь в моих снах|Every night, in my dreams
только для тебя в моих снах|Only for you, in my dreams
тихо в моих снах|Quietly, in my dreams
вместе в моих снах|Together, in my dreams
всегда под звёздами|Always, under the stars
сейчас под звёздами|Right now, under the stars
снова под звёздами|Once again, under the stars
в моём сердце под звёздами|In my heart, under the stars
каждую ночь под звёздами|Every night, under the stars
только для тебя под звёздами|Only for you, under the stars
тихо под звёздами|Quietly, under the stars
вместе под звёздами|Together, under the stars
всегда лунный свет|Always, moonlight
сейчас лунный свет|Right now, moonlight
снова лунный свет|Once again, moonlight
в моём сердце лунный свет|In my heart, moonlight
каждую ночь лунный свет|Every night, moonlight
только для тебя лунный свет|Only for you, moonlight
тихо лунный свет|Quietly, moonlight
вместе лунный свет|Together, moonlight
всегда моё сердце|Always, my heart
сейчас моё сердце|Right now, my heart
снова моё сердце|Once again, my heart
в моём сердце моё сердце|In my heart, my heart
каждую ночь моё сердце|Every night, my heart
только для тебя моё сердце|Only for you, my heart
тихо моё сердце|Quietly, my heart
вместе моё сердце|Together, my heart
всегда я буду ждать|Always, I will wait
сейчас я буду ждать|Right now, I will wait
снова я буду ждать|Once again, I will wait
в моём сердце я буду ждать|In my heart, I will wait
каждую ночь я буду ждать|Every night, I will wait
только для тебя я буду ждать|Only for you, I will wait
тихо я буду ждать|Quietly, I will wait
вместе я буду ждать|Together, I will wait
всегда не забывай меня|Always, don't forget me
сейчас не забывай меня|Right now, don't forget me
снова не забывай меня|Once again, don't forget me
в моём сердце не забывай меня|In my heart, don't forget me
каждую ночь не забывай меня|Every night, don't forget me
только для тебя не забывай меня|Only for you, don't forget me
тихо не забывай меня|Quietly, don't forget me
вместе не забывай меня|Together, don't forget me
всегда этой ночью|Always, tonight
сейчас этой ночью|Right now, tonight
снова этой ночью|Once again, tonight
в моём сердце этой ночью|In my heart, tonight
каждую ночь этой ночью|Every night, tonight
только для тебя этой ночью|Only for you, tonight
тихо этой ночью|Quietly, tonight
вместе этой ночью|Together, tonight
всегда ты и я|Always, you and me
сейчас ты и я|Right now, you and me
снова ты и я|Once again, you and me
в моём сердце ты и я|In my heart, you and me
каждую ночь ты и я|Every night, you and me
только для тебя ты и я|Only for you, you and me
тихо ты и я|Quietly, you and me
вместе ты и я|Together, you and me
всегда танцуй со мной|Always, dance with me
сейчас танцуй со мной|Right now, dance with me
снова танцуй со мной|Once again, dance with me
в моём сердце танцуй со мной|In my heart, dance with me
каждую ночь танцуй со мной|Every night, dance with me
только для тебя танцуй со мной|Only for you, dance with me
тихо танцуй со мной|Quietly, dance with me
вместе танцуй со мной|Together, dance with me
всегда обними меня|Always, hold me
сейчас обними меня|Right now, hold me
снова обними меня|Once again, hold me
в моём сердце обними меня|In my heart, hold me
каждую ночь обними меня|Every night, hold me
только для тебя обними меня|Only for you, hold me
тихо обними меня|Quietly, hold me
вместе обними меня|Together, hold me
всегда без тебя|Always, without you
сейчас без тебя|Right now, without you
снова без тебя|Once again, without you
в моём сердце без тебя|In my heart, without you
каждую ночь без тебя|Every night, without you
только для тебя без тебя|Only for you, without you
тихо без тебя|Quietly, without you
вместе без тебя|Together, without you
всегда всё будет хорошо|Always, everything will be fine
сейчас всё будет хорошо|Right now, everything will be fine
снова всё будет хорошо|Once again, everything will be fine
в моём сердце всё будет хорошо|In my heart, everything will be fine
каждую ночь всё будет хорошо|Every night, everything will be fine
только для тебя всё будет хорошо|Only for you, everything will be fine
тихо всё будет хорошо|Quietly, everything will be fine
вместе всё будет хорошо|Together, everything will be fine
"""

    private const val PACK_UKRAINIANBASE = """
я кохаю тебе|I love you
я сумую за тобою|I miss you
не йди|Don't go
залишайся зі мною|Stay with me
не плач|Don't cry
дякую за все|Thank you for everything
пробач мені|Forgive me
назавжди|Forever
тільки ти|Only you
візьми мою руку|Take my hand
у моїх снах|In my dreams
під зорями|Under the stars
моє серце|My heart
я чекатиму|I will wait
не забувай мене|Don't forget me
цієї ночі|Tonight
ти і я|You and me
танцюй зі мною|Dance with me
обійми мене|Hold me
без тебе|Without you
все буде добре|Everything will be fine
"""

    private const val PACK_UKRAINIANPOETIC = """
завжди я кохаю тебе|Always, I love you
зараз я кохаю тебе|Right now, I love you
знову я кохаю тебе|Once again, I love you
у моєму серці я кохаю тебе|In my heart, I love you
щоночі я кохаю тебе|Every night, I love you
тільки для тебе я кохаю тебе|Only for you, I love you
тихо я кохаю тебе|Quietly, I love you
разом я кохаю тебе|Together, I love you
завжди я сумую за тобою|Always, I miss you
зараз я сумую за тобою|Right now, I miss you
знову я сумую за тобою|Once again, I miss you
у моєму серці я сумую за тобою|In my heart, I miss you
щоночі я сумую за тобою|Every night, I miss you
тільки для тебе я сумую за тобою|Only for you, I miss you
тихо я сумую за тобою|Quietly, I miss you
разом я сумую за тобою|Together, I miss you
завжди не йди|Always, don't go
зараз не йди|Right now, don't go
знову не йди|Once again, don't go
у моєму серці не йди|In my heart, don't go
щоночі не йди|Every night, don't go
тільки для тебе не йди|Only for you, don't go
тихо не йди|Quietly, don't go
разом не йди|Together, don't go
завжди залишайся зі мною|Always, stay with me
зараз залишайся зі мною|Right now, stay with me
знову залишайся зі мною|Once again, stay with me
у моєму серці залишайся зі мною|In my heart, stay with me
щоночі залишайся зі мною|Every night, stay with me
тільки для тебе залишайся зі мною|Only for you, stay with me
тихо залишайся зі мною|Quietly, stay with me
разом залишайся зі мною|Together, stay with me
завжди не плач|Always, don't cry
зараз не плач|Right now, don't cry
знову не плач|Once again, don't cry
у моєму серці не плач|In my heart, don't cry
щоночі не плач|Every night, don't cry
тільки для тебе не плач|Only for you, don't cry
тихо не плач|Quietly, don't cry
разом не плач|Together, don't cry
завжди дякую за все|Always, thank you for everything
зараз дякую за все|Right now, thank you for everything
знову дякую за все|Once again, thank you for everything
у моєму серці дякую за все|In my heart, thank you for everything
щоночі дякую за все|Every night, thank you for everything
тільки для тебе дякую за все|Only for you, thank you for everything
тихо дякую за все|Quietly, thank you for everything
разом дякую за все|Together, thank you for everything
завжди пробач мені|Always, forgive me
зараз пробач мені|Right now, forgive me
знову пробач мені|Once again, forgive me
у моєму серці пробач мені|In my heart, forgive me
щоночі пробач мені|Every night, forgive me
тільки для тебе пробач мені|Only for you, forgive me
тихо пробач мені|Quietly, forgive me
разом пробач мені|Together, forgive me
завжди назавжди|Always, forever
зараз назавжди|Right now, forever
знову назавжди|Once again, forever
у моєму серці назавжди|In my heart, forever
щоночі назавжди|Every night, forever
тільки для тебе назавжди|Only for you, forever
тихо назавжди|Quietly, forever
разом назавжди|Together, forever
завжди тільки ти|Always, only you
зараз тільки ти|Right now, only you
знову тільки ти|Once again, only you
у моєму серці тільки ти|In my heart, only you
щоночі тільки ти|Every night, only you
тільки для тебе тільки ти|Only for you, only you
тихо тільки ти|Quietly, only you
разом тільки ти|Together, only you
завжди візьми мою руку|Always, take my hand
зараз візьми мою руку|Right now, take my hand
знову візьми мою руку|Once again, take my hand
у моєму серці візьми мою руку|In my heart, take my hand
щоночі візьми мою руку|Every night, take my hand
тільки для тебе візьми мою руку|Only for you, take my hand
тихо візьми мою руку|Quietly, take my hand
разом візьми мою руку|Together, take my hand
завжди у моїх снах|Always, in my dreams
зараз у моїх снах|Right now, in my dreams
знову у моїх снах|Once again, in my dreams
у моєму серці у моїх снах|In my heart, in my dreams
щоночі у моїх снах|Every night, in my dreams
тільки для тебе у моїх снах|Only for you, in my dreams
тихо у моїх снах|Quietly, in my dreams
разом у моїх снах|Together, in my dreams
завжди під зорями|Always, under the stars
зараз під зорями|Right now, under the stars
знову під зорями|Once again, under the stars
у моєму серці під зорями|In my heart, under the stars
щоночі під зорями|Every night, under the stars
тільки для тебе під зорями|Only for you, under the stars
тихо під зорями|Quietly, under the stars
разом під зорями|Together, under the stars
завжди моє серце|Always, my heart
зараз моє серце|Right now, my heart
знову моє серце|Once again, my heart
у моєму серці моє серце|In my heart, my heart
щоночі моє серце|Every night, my heart
тільки для тебе моє серце|Only for you, my heart
тихо моє серце|Quietly, my heart
разом моє серце|Together, my heart
завжди я чекатиму|Always, I will wait
зараз я чекатиму|Right now, I will wait
знову я чекатиму|Once again, I will wait
у моєму серці я чекатиму|In my heart, I will wait
щоночі я чекатиму|Every night, I will wait
тільки для тебе я чекатиму|Only for you, I will wait
тихо я чекатиму|Quietly, I will wait
разом я чекатиму|Together, I will wait
завжди не забувай мене|Always, don't forget me
зараз не забувай мене|Right now, don't forget me
знову не забувай мене|Once again, don't forget me
у моєму серці не забувай мене|In my heart, don't forget me
щоночі не забувай мене|Every night, don't forget me
тільки для тебе не забувай мене|Only for you, don't forget me
тихо не забувай мене|Quietly, don't forget me
разом не забувай мене|Together, don't forget me
завжди цієї ночі|Always, tonight
зараз цієї ночі|Right now, tonight
знову цієї ночі|Once again, tonight
у моєму серці цієї ночі|In my heart, tonight
щоночі цієї ночі|Every night, tonight
тільки для тебе цієї ночі|Only for you, tonight
тихо цієї ночі|Quietly, tonight
разом цієї ночі|Together, tonight
завжди ти і я|Always, you and me
зараз ти і я|Right now, you and me
знову ти і я|Once again, you and me
у моєму серці ти і я|In my heart, you and me
щоночі ти і я|Every night, you and me
тільки для тебе ти і я|Only for you, you and me
тихо ти і я|Quietly, you and me
разом ти і я|Together, you and me
завжди танцюй зі мною|Always, dance with me
зараз танцюй зі мною|Right now, dance with me
знову танцюй зі мною|Once again, dance with me
у моєму серці танцюй зі мною|In my heart, dance with me
щоночі танцюй зі мною|Every night, dance with me
тільки для тебе танцюй зі мною|Only for you, dance with me
тихо танцюй зі мною|Quietly, dance with me
разом танцюй зі мною|Together, dance with me
завжди обійми мене|Always, hold me
зараз обійми мене|Right now, hold me
знову обійми мене|Once again, hold me
у моєму серці обійми мене|In my heart, hold me
щоночі обійми мене|Every night, hold me
тільки для тебе обійми мене|Only for you, hold me
тихо обійми мене|Quietly, hold me
разом обійми мене|Together, hold me
завжди без тебе|Always, without you
зараз без тебе|Right now, without you
знову без тебе|Once again, without you
у моєму серці без тебе|In my heart, without you
щоночі без тебе|Every night, without you
тільки для тебе без тебе|Only for you, without you
тихо без тебе|Quietly, without you
разом без тебе|Together, without you
завжди все буде добре|Always, everything will be fine
зараз все буде добре|Right now, everything will be fine
знову все буде добре|Once again, everything will be fine
у моєму серці все буде добре|In my heart, everything will be fine
щоночі все буде добре|Every night, everything will be fine
тільки для тебе все буде добре|Only for you, everything will be fine
тихо все буде добре|Quietly, everything will be fine
разом все буде добре|Together, everything will be fine
"""

    private const val PACK_CHINESEBASE = """
我爱你|I love you
我愛你|I love you
我想你|I miss you
不要走|Don't go
别离开我|Don't leave me
别哭|Don't cry
谢谢你|Thank you
對不起|I'm sorry
对不起|I'm sorry
永远在一起|Together forever
只有你|Only you
牵我的手|Hold my hand
在梦里|In my dreams
星空下|Under the starry sky
月光下|Under the moonlight
我的心|My heart
我会等你|I will wait for you
别忘了我|Don't forget me
今夜|Tonight
每一天|Every day
你和我|You and me
抱紧我|Hold me tight
没关系|It's okay
一切都会好的|Everything will be alright
"""

    private const val PACK_CHINESEPOETIC = """
永远我爱你|Always, I love you
此刻我爱你|Right now, I love you
再一次我爱你|Once again, I love you
在我心里我爱你|In my heart, I love you
每天晚上我爱你|Every night, I love you
只为你我爱你|Only for you, I love you
轻轻地我爱你|Softly, I love you
一起我爱你|Together, I love you
永远我愛你|Always, I love you
此刻我愛你|Right now, I love you
再一次我愛你|Once again, I love you
在我心里我愛你|In my heart, I love you
每天晚上我愛你|Every night, I love you
只为你我愛你|Only for you, I love you
轻轻地我愛你|Softly, I love you
一起我愛你|Together, I love you
永远我想你|Always, I miss you
此刻我想你|Right now, I miss you
再一次我想你|Once again, I miss you
在我心里我想你|In my heart, I miss you
每天晚上我想你|Every night, I miss you
只为你我想你|Only for you, I miss you
轻轻地我想你|Softly, I miss you
一起我想你|Together, I miss you
永远不要走|Always, don't go
此刻不要走|Right now, don't go
再一次不要走|Once again, don't go
在我心里不要走|In my heart, don't go
每天晚上不要走|Every night, don't go
只为你不要走|Only for you, don't go
轻轻地不要走|Softly, don't go
一起不要走|Together, don't go
永远别离开我|Always, don't leave me
此刻别离开我|Right now, don't leave me
再一次别离开我|Once again, don't leave me
在我心里别离开我|In my heart, don't leave me
每天晚上别离开我|Every night, don't leave me
只为你别离开我|Only for you, don't leave me
轻轻地别离开我|Softly, don't leave me
一起别离开我|Together, don't leave me
永远别哭|Always, don't cry
此刻别哭|Right now, don't cry
再一次别哭|Once again, don't cry
在我心里别哭|In my heart, don't cry
每天晚上别哭|Every night, don't cry
只为你别哭|Only for you, don't cry
轻轻地别哭|Softly, don't cry
一起别哭|Together, don't cry
永远谢谢你|Always, thank you
此刻谢谢你|Right now, thank you
再一次谢谢你|Once again, thank you
在我心里谢谢你|In my heart, thank you
每天晚上谢谢你|Every night, thank you
只为你谢谢你|Only for you, thank you
轻轻地谢谢你|Softly, thank you
一起谢谢你|Together, thank you
永远對不起|Always, i'm sorry
此刻對不起|Right now, i'm sorry
再一次對不起|Once again, i'm sorry
在我心里對不起|In my heart, i'm sorry
每天晚上對不起|Every night, i'm sorry
只为你對不起|Only for you, i'm sorry
轻轻地對不起|Softly, i'm sorry
一起對不起|Together, i'm sorry
永远对不起|Always, i'm sorry
此刻对不起|Right now, i'm sorry
再一次对不起|Once again, i'm sorry
在我心里对不起|In my heart, i'm sorry
每天晚上对不起|Every night, i'm sorry
只为你对不起|Only for you, i'm sorry
轻轻地对不起|Softly, i'm sorry
一起对不起|Together, i'm sorry
永远永远在一起|Always, together forever
此刻永远在一起|Right now, together forever
再一次永远在一起|Once again, together forever
在我心里永远在一起|In my heart, together forever
每天晚上永远在一起|Every night, together forever
只为你永远在一起|Only for you, together forever
轻轻地永远在一起|Softly, together forever
一起永远在一起|Together, together forever
永远只有你|Always, only you
此刻只有你|Right now, only you
再一次只有你|Once again, only you
在我心里只有你|In my heart, only you
每天晚上只有你|Every night, only you
只为你只有你|Only for you, only you
轻轻地只有你|Softly, only you
一起只有你|Together, only you
永远牵我的手|Always, hold my hand
此刻牵我的手|Right now, hold my hand
再一次牵我的手|Once again, hold my hand
在我心里牵我的手|In my heart, hold my hand
每天晚上牵我的手|Every night, hold my hand
只为你牵我的手|Only for you, hold my hand
轻轻地牵我的手|Softly, hold my hand
一起牵我的手|Together, hold my hand
永远在梦里|Always, in my dreams
此刻在梦里|Right now, in my dreams
再一次在梦里|Once again, in my dreams
在我心里在梦里|In my heart, in my dreams
每天晚上在梦里|Every night, in my dreams
只为你在梦里|Only for you, in my dreams
轻轻地在梦里|Softly, in my dreams
一起在梦里|Together, in my dreams
永远星空下|Always, under the starry sky
此刻星空下|Right now, under the starry sky
再一次星空下|Once again, under the starry sky
在我心里星空下|In my heart, under the starry sky
每天晚上星空下|Every night, under the starry sky
只为你星空下|Only for you, under the starry sky
轻轻地星空下|Softly, under the starry sky
一起星空下|Together, under the starry sky
永远月光下|Always, under the moonlight
此刻月光下|Right now, under the moonlight
再一次月光下|Once again, under the moonlight
在我心里月光下|In my heart, under the moonlight
每天晚上月光下|Every night, under the moonlight
只为你月光下|Only for you, under the moonlight
轻轻地月光下|Softly, under the moonlight
一起月光下|Together, under the moonlight
永远我的心|Always, my heart
此刻我的心|Right now, my heart
再一次我的心|Once again, my heart
在我心里我的心|In my heart, my heart
每天晚上我的心|Every night, my heart
只为你我的心|Only for you, my heart
轻轻地我的心|Softly, my heart
一起我的心|Together, my heart
永远我会等你|Always, I will wait for you
此刻我会等你|Right now, I will wait for you
再一次我会等你|Once again, I will wait for you
在我心里我会等你|In my heart, I will wait for you
每天晚上我会等你|Every night, I will wait for you
只为你我会等你|Only for you, I will wait for you
轻轻地我会等你|Softly, I will wait for you
一起我会等你|Together, I will wait for you
永远别忘了我|Always, don't forget me
此刻别忘了我|Right now, don't forget me
再一次别忘了我|Once again, don't forget me
在我心里别忘了我|In my heart, don't forget me
每天晚上别忘了我|Every night, don't forget me
只为你别忘了我|Only for you, don't forget me
轻轻地别忘了我|Softly, don't forget me
一起别忘了我|Together, don't forget me
永远今夜|Always, tonight
此刻今夜|Right now, tonight
再一次今夜|Once again, tonight
在我心里今夜|In my heart, tonight
每天晚上今夜|Every night, tonight
只为你今夜|Only for you, tonight
轻轻地今夜|Softly, tonight
一起今夜|Together, tonight
永远每一天|Always, every day
此刻每一天|Right now, every day
再一次每一天|Once again, every day
在我心里每一天|In my heart, every day
每天晚上每一天|Every night, every day
只为你每一天|Only for you, every day
轻轻地每一天|Softly, every day
一起每一天|Together, every day
永远你和我|Always, you and me
此刻你和我|Right now, you and me
再一次你和我|Once again, you and me
在我心里你和我|In my heart, you and me
每天晚上你和我|Every night, you and me
只为你你和我|Only for you, you and me
轻轻地你和我|Softly, you and me
一起你和我|Together, you and me
永远抱紧我|Always, hold me tight
此刻抱紧我|Right now, hold me tight
再一次抱紧我|Once again, hold me tight
在我心里抱紧我|In my heart, hold me tight
每天晚上抱紧我|Every night, hold me tight
只为你抱紧我|Only for you, hold me tight
轻轻地抱紧我|Softly, hold me tight
一起抱紧我|Together, hold me tight
"""

    private const val PACK_INDONESIANBASE = """
aku cinta kamu|I love you
aku sayang kamu|I love you dearly
aku rindu kamu|I miss you
jangan pergi|Don't go
tetap di sini|Stay right here
jangan menangis|Don't cry
terima kasih|Thank you
maafkan aku|Forgive me
selamanya|Forever
hanya kamu|Only you
genggam tanganku|Hold my hand
dalam mimpiku|In my dreams
di bawah bintang|Under the stars
hatiku|My heart
aku menunggumu|I'm waiting for you
jangan lupakan aku|Don't forget me
malam ini|Tonight
kau dan aku|You and me
peluk aku|Hug me
tanpamu|Without you
semua akan baik-baik saja|Everything will be alright
"""

    private const val PACK_INDONESIANPOETIC = """
selalu aku cinta kamu|Always, I love you
sekarang aku cinta kamu|Right now, I love you
lagi aku cinta kamu|Once again, I love you
di hatiku aku cinta kamu|In my heart, I love you
setiap malam aku cinta kamu|Every night, I love you
hanya untukmu aku cinta kamu|Only for you, I love you
perlahan aku cinta kamu|Slowly, I love you
bersama aku cinta kamu|Together, I love you
selalu aku sayang kamu|Always, I love you dearly
sekarang aku sayang kamu|Right now, I love you dearly
lagi aku sayang kamu|Once again, I love you dearly
di hatiku aku sayang kamu|In my heart, I love you dearly
setiap malam aku sayang kamu|Every night, I love you dearly
hanya untukmu aku sayang kamu|Only for you, I love you dearly
perlahan aku sayang kamu|Slowly, I love you dearly
bersama aku sayang kamu|Together, I love you dearly
selalu aku rindu kamu|Always, I miss you
sekarang aku rindu kamu|Right now, I miss you
lagi aku rindu kamu|Once again, I miss you
di hatiku aku rindu kamu|In my heart, I miss you
setiap malam aku rindu kamu|Every night, I miss you
hanya untukmu aku rindu kamu|Only for you, I miss you
perlahan aku rindu kamu|Slowly, I miss you
bersama aku rindu kamu|Together, I miss you
selalu jangan pergi|Always, don't go
sekarang jangan pergi|Right now, don't go
lagi jangan pergi|Once again, don't go
di hatiku jangan pergi|In my heart, don't go
setiap malam jangan pergi|Every night, don't go
hanya untukmu jangan pergi|Only for you, don't go
perlahan jangan pergi|Slowly, don't go
bersama jangan pergi|Together, don't go
selalu tetap di sini|Always, stay right here
sekarang tetap di sini|Right now, stay right here
lagi tetap di sini|Once again, stay right here
di hatiku tetap di sini|In my heart, stay right here
setiap malam tetap di sini|Every night, stay right here
hanya untukmu tetap di sini|Only for you, stay right here
perlahan tetap di sini|Slowly, stay right here
bersama tetap di sini|Together, stay right here
selalu jangan menangis|Always, don't cry
sekarang jangan menangis|Right now, don't cry
lagi jangan menangis|Once again, don't cry
di hatiku jangan menangis|In my heart, don't cry
setiap malam jangan menangis|Every night, don't cry
hanya untukmu jangan menangis|Only for you, don't cry
perlahan jangan menangis|Slowly, don't cry
bersama jangan menangis|Together, don't cry
selalu terima kasih|Always, thank you
sekarang terima kasih|Right now, thank you
lagi terima kasih|Once again, thank you
di hatiku terima kasih|In my heart, thank you
setiap malam terima kasih|Every night, thank you
hanya untukmu terima kasih|Only for you, thank you
perlahan terima kasih|Slowly, thank you
bersama terima kasih|Together, thank you
selalu maafkan aku|Always, forgive me
sekarang maafkan aku|Right now, forgive me
lagi maafkan aku|Once again, forgive me
di hatiku maafkan aku|In my heart, forgive me
setiap malam maafkan aku|Every night, forgive me
hanya untukmu maafkan aku|Only for you, forgive me
perlahan maafkan aku|Slowly, forgive me
bersama maafkan aku|Together, forgive me
selalu selamanya|Always, forever
sekarang selamanya|Right now, forever
lagi selamanya|Once again, forever
di hatiku selamanya|In my heart, forever
setiap malam selamanya|Every night, forever
hanya untukmu selamanya|Only for you, forever
perlahan selamanya|Slowly, forever
bersama selamanya|Together, forever
selalu hanya kamu|Always, only you
sekarang hanya kamu|Right now, only you
lagi hanya kamu|Once again, only you
di hatiku hanya kamu|In my heart, only you
setiap malam hanya kamu|Every night, only you
hanya untukmu hanya kamu|Only for you, only you
perlahan hanya kamu|Slowly, only you
bersama hanya kamu|Together, only you
selalu genggam tanganku|Always, hold my hand
sekarang genggam tanganku|Right now, hold my hand
lagi genggam tanganku|Once again, hold my hand
di hatiku genggam tanganku|In my heart, hold my hand
setiap malam genggam tanganku|Every night, hold my hand
hanya untukmu genggam tanganku|Only for you, hold my hand
perlahan genggam tanganku|Slowly, hold my hand
bersama genggam tanganku|Together, hold my hand
selalu dalam mimpiku|Always, in my dreams
sekarang dalam mimpiku|Right now, in my dreams
lagi dalam mimpiku|Once again, in my dreams
di hatiku dalam mimpiku|In my heart, in my dreams
setiap malam dalam mimpiku|Every night, in my dreams
hanya untukmu dalam mimpiku|Only for you, in my dreams
perlahan dalam mimpiku|Slowly, in my dreams
bersama dalam mimpiku|Together, in my dreams
selalu di bawah bintang|Always, under the stars
sekarang di bawah bintang|Right now, under the stars
lagi di bawah bintang|Once again, under the stars
di hatiku di bawah bintang|In my heart, under the stars
setiap malam di bawah bintang|Every night, under the stars
hanya untukmu di bawah bintang|Only for you, under the stars
perlahan di bawah bintang|Slowly, under the stars
bersama di bawah bintang|Together, under the stars
selalu hatiku|Always, my heart
sekarang hatiku|Right now, my heart
lagi hatiku|Once again, my heart
di hatiku hatiku|In my heart, my heart
setiap malam hatiku|Every night, my heart
hanya untukmu hatiku|Only for you, my heart
perlahan hatiku|Slowly, my heart
bersama hatiku|Together, my heart
selalu aku menunggumu|Always, i'm waiting for you
sekarang aku menunggumu|Right now, i'm waiting for you
lagi aku menunggumu|Once again, i'm waiting for you
di hatiku aku menunggumu|In my heart, i'm waiting for you
setiap malam aku menunggumu|Every night, i'm waiting for you
hanya untukmu aku menunggumu|Only for you, i'm waiting for you
perlahan aku menunggumu|Slowly, i'm waiting for you
bersama aku menunggumu|Together, i'm waiting for you
selalu jangan lupakan aku|Always, don't forget me
sekarang jangan lupakan aku|Right now, don't forget me
lagi jangan lupakan aku|Once again, don't forget me
di hatiku jangan lupakan aku|In my heart, don't forget me
setiap malam jangan lupakan aku|Every night, don't forget me
hanya untukmu jangan lupakan aku|Only for you, don't forget me
perlahan jangan lupakan aku|Slowly, don't forget me
bersama jangan lupakan aku|Together, don't forget me
selalu malam ini|Always, tonight
sekarang malam ini|Right now, tonight
lagi malam ini|Once again, tonight
di hatiku malam ini|In my heart, tonight
setiap malam malam ini|Every night, tonight
hanya untukmu malam ini|Only for you, tonight
perlahan malam ini|Slowly, tonight
bersama malam ini|Together, tonight
selalu kau dan aku|Always, you and me
sekarang kau dan aku|Right now, you and me
lagi kau dan aku|Once again, you and me
di hatiku kau dan aku|In my heart, you and me
setiap malam kau dan aku|Every night, you and me
hanya untukmu kau dan aku|Only for you, you and me
perlahan kau dan aku|Slowly, you and me
bersama kau dan aku|Together, you and me
selalu peluk aku|Always, hug me
sekarang peluk aku|Right now, hug me
lagi peluk aku|Once again, hug me
di hatiku peluk aku|In my heart, hug me
setiap malam peluk aku|Every night, hug me
hanya untukmu peluk aku|Only for you, hug me
perlahan peluk aku|Slowly, hug me
bersama peluk aku|Together, hug me
selalu tanpamu|Always, without you
sekarang tanpamu|Right now, without you
lagi tanpamu|Once again, without you
di hatiku tanpamu|In my heart, without you
setiap malam tanpamu|Every night, without you
hanya untukmu tanpamu|Only for you, without you
perlahan tanpamu|Slowly, without you
bersama tanpamu|Together, without you
selalu semua akan baik-baik saja|Always, everything will be alright
sekarang semua akan baik-baik saja|Right now, everything will be alright
lagi semua akan baik-baik saja|Once again, everything will be alright
di hatiku semua akan baik-baik saja|In my heart, everything will be alright
setiap malam semua akan baik-baik saja|Every night, everything will be alright
hanya untukmu semua akan baik-baik saja|Only for you, everything will be alright
perlahan semua akan baik-baik saja|Slowly, everything will be alright
bersama semua akan baik-baik saja|Together, everything will be alright
"""

    private const val PACK_TURKISHBASE = """
seni seviyorum|I love you
seni özledim|I miss you
gitme|Don't go
benimle kal|Stay with me
ağlama|Don't cry
teşekkür ederim|Thank you
özür dilerim|I'm sorry
sonsuza dek|Forever
sadece sen|Only you
elimi tut|Hold my hand
rüyalarımda|In my dreams
yıldızların altında|Under the stars
kalbim|My heart
seni bekleyeceğim|I will wait for you
beni unutma|Don't forget me
bu gece|Tonight
sen ve ben|You and me
sarıl bana|Hug me
sensiz|Without you
her şey güzel olacak|Everything will be beautiful
"""

    private const val PACK_TURKISHPOETIC = """
her zaman seni seviyorum|Always, I love you
şimdi seni seviyorum|Right now, I love you
yeniden seni seviyorum|Once again, I love you
kalbimde seni seviyorum|In my heart, I love you
her gece seni seviyorum|Every night, I love you
sadece senin için seni seviyorum|Only for you, I love you
sessizce seni seviyorum|Quietly, I love you
birlikte seni seviyorum|Together, I love you
her zaman seni özledim|Always, I miss you
şimdi seni özledim|Right now, I miss you
yeniden seni özledim|Once again, I miss you
kalbimde seni özledim|In my heart, I miss you
her gece seni özledim|Every night, I miss you
sadece senin için seni özledim|Only for you, I miss you
sessizce seni özledim|Quietly, I miss you
birlikte seni özledim|Together, I miss you
her zaman gitme|Always, don't go
şimdi gitme|Right now, don't go
yeniden gitme|Once again, don't go
kalbimde gitme|In my heart, don't go
her gece gitme|Every night, don't go
sadece senin için gitme|Only for you, don't go
sessizce gitme|Quietly, don't go
birlikte gitme|Together, don't go
her zaman benimle kal|Always, stay with me
şimdi benimle kal|Right now, stay with me
yeniden benimle kal|Once again, stay with me
kalbimde benimle kal|In my heart, stay with me
her gece benimle kal|Every night, stay with me
sadece senin için benimle kal|Only for you, stay with me
sessizce benimle kal|Quietly, stay with me
birlikte benimle kal|Together, stay with me
her zaman ağlama|Always, don't cry
şimdi ağlama|Right now, don't cry
yeniden ağlama|Once again, don't cry
kalbimde ağlama|In my heart, don't cry
her gece ağlama|Every night, don't cry
sadece senin için ağlama|Only for you, don't cry
sessizce ağlama|Quietly, don't cry
birlikte ağlama|Together, don't cry
her zaman teşekkür ederim|Always, thank you
şimdi teşekkür ederim|Right now, thank you
yeniden teşekkür ederim|Once again, thank you
kalbimde teşekkür ederim|In my heart, thank you
her gece teşekkür ederim|Every night, thank you
sadece senin için teşekkür ederim|Only for you, thank you
sessizce teşekkür ederim|Quietly, thank you
birlikte teşekkür ederim|Together, thank you
her zaman özür dilerim|Always, i'm sorry
şimdi özür dilerim|Right now, i'm sorry
yeniden özür dilerim|Once again, i'm sorry
kalbimde özür dilerim|In my heart, i'm sorry
her gece özür dilerim|Every night, i'm sorry
sadece senin için özür dilerim|Only for you, i'm sorry
sessizce özür dilerim|Quietly, i'm sorry
birlikte özür dilerim|Together, i'm sorry
her zaman sonsuza dek|Always, forever
şimdi sonsuza dek|Right now, forever
yeniden sonsuza dek|Once again, forever
kalbimde sonsuza dek|In my heart, forever
her gece sonsuza dek|Every night, forever
sadece senin için sonsuza dek|Only for you, forever
sessizce sonsuza dek|Quietly, forever
birlikte sonsuza dek|Together, forever
her zaman sadece sen|Always, only you
şimdi sadece sen|Right now, only you
yeniden sadece sen|Once again, only you
kalbimde sadece sen|In my heart, only you
her gece sadece sen|Every night, only you
sadece senin için sadece sen|Only for you, only you
sessizce sadece sen|Quietly, only you
birlikte sadece sen|Together, only you
her zaman elimi tut|Always, hold my hand
şimdi elimi tut|Right now, hold my hand
yeniden elimi tut|Once again, hold my hand
kalbimde elimi tut|In my heart, hold my hand
her gece elimi tut|Every night, hold my hand
sadece senin için elimi tut|Only for you, hold my hand
sessizce elimi tut|Quietly, hold my hand
birlikte elimi tut|Together, hold my hand
her zaman rüyalarımda|Always, in my dreams
şimdi rüyalarımda|Right now, in my dreams
yeniden rüyalarımda|Once again, in my dreams
kalbimde rüyalarımda|In my heart, in my dreams
her gece rüyalarımda|Every night, in my dreams
sadece senin için rüyalarımda|Only for you, in my dreams
sessizce rüyalarımda|Quietly, in my dreams
birlikte rüyalarımda|Together, in my dreams
her zaman yıldızların altında|Always, under the stars
şimdi yıldızların altında|Right now, under the stars
yeniden yıldızların altında|Once again, under the stars
kalbimde yıldızların altında|In my heart, under the stars
her gece yıldızların altında|Every night, under the stars
sadece senin için yıldızların altında|Only for you, under the stars
sessizce yıldızların altında|Quietly, under the stars
birlikte yıldızların altında|Together, under the stars
her zaman kalbim|Always, my heart
şimdi kalbim|Right now, my heart
yeniden kalbim|Once again, my heart
kalbimde kalbim|In my heart, my heart
her gece kalbim|Every night, my heart
sadece senin için kalbim|Only for you, my heart
sessizce kalbim|Quietly, my heart
birlikte kalbim|Together, my heart
her zaman seni bekleyeceğim|Always, I will wait for you
şimdi seni bekleyeceğim|Right now, I will wait for you
yeniden seni bekleyeceğim|Once again, I will wait for you
kalbimde seni bekleyeceğim|In my heart, I will wait for you
her gece seni bekleyeceğim|Every night, I will wait for you
sadece senin için seni bekleyeceğim|Only for you, I will wait for you
sessizce seni bekleyeceğim|Quietly, I will wait for you
birlikte seni bekleyeceğim|Together, I will wait for you
her zaman beni unutma|Always, don't forget me
şimdi beni unutma|Right now, don't forget me
yeniden beni unutma|Once again, don't forget me
kalbimde beni unutma|In my heart, don't forget me
her gece beni unutma|Every night, don't forget me
sadece senin için beni unutma|Only for you, don't forget me
sessizce beni unutma|Quietly, don't forget me
birlikte beni unutma|Together, don't forget me
her zaman bu gece|Always, tonight
şimdi bu gece|Right now, tonight
yeniden bu gece|Once again, tonight
kalbimde bu gece|In my heart, tonight
her gece bu gece|Every night, tonight
sadece senin için bu gece|Only for you, tonight
sessizce bu gece|Quietly, tonight
birlikte bu gece|Together, tonight
her zaman sen ve ben|Always, you and me
şimdi sen ve ben|Right now, you and me
yeniden sen ve ben|Once again, you and me
kalbimde sen ve ben|In my heart, you and me
her gece sen ve ben|Every night, you and me
sadece senin için sen ve ben|Only for you, you and me
sessizce sen ve ben|Quietly, you and me
birlikte sen ve ben|Together, you and me
her zaman sarıl bana|Always, hug me
şimdi sarıl bana|Right now, hug me
yeniden sarıl bana|Once again, hug me
kalbimde sarıl bana|In my heart, hug me
her gece sarıl bana|Every night, hug me
sadece senin için sarıl bana|Only for you, hug me
sessizce sarıl bana|Quietly, hug me
birlikte sarıl bana|Together, hug me
her zaman sensiz|Always, without you
şimdi sensiz|Right now, without you
yeniden sensiz|Once again, without you
kalbimde sensiz|In my heart, without you
her gece sensiz|Every night, without you
sadece senin için sensiz|Only for you, without you
sessizce sensiz|Quietly, without you
birlikte sensiz|Together, without you
her zaman her şey güzel olacak|Always, everything will be beautiful
şimdi her şey güzel olacak|Right now, everything will be beautiful
yeniden her şey güzel olacak|Once again, everything will be beautiful
kalbimde her şey güzel olacak|In my heart, everything will be beautiful
her gece her şey güzel olacak|Every night, everything will be beautiful
sadece senin için her şey güzel olacak|Only for you, everything will be beautiful
sessizce her şey güzel olacak|Quietly, everything will be beautiful
birlikte her şey güzel olacak|Together, everything will be beautiful
"""

    private const val PACK_THAIBASE = """
ฉันรักเธอ|I love you
รักเธอ|I love you
คิดถึงเธอ|I miss you
อย่าไป|Don't go
อยู่กับฉันนะ|Stay with me
อย่าร้องไห้|Don't cry
ขอบคุณนะ|Thank you
ขอโทษนะ|I'm sorry
ตลอดไป|Forever
มีแค่เธอ|Only you
จับมือฉันไว้|Hold my hand
ในความฝัน|In my dreams
ใต้แสงดาว|Under the starlight
หัวใจของฉัน|My heart
คืนนี้|Tonight
เธอและฉัน|You and me
กอดฉันไว้|Hold me tight
ไม่เป็นไร|It's okay
"""

    private const val PACK_THAIPOETIC = """
เสมอ ฉันรักเธอ|Always, I love you
ตอนนี้ ฉันรักเธอ|Right now, I love you
อีกครั้ง ฉันรักเธอ|Once again, I love you
ในใจฉัน ฉันรักเธอ|In my heart, I love you
ทุกคืน ฉันรักเธอ|Every night, I love you
เพื่อเธอ ฉันรักเธอ|For you, I love you
เบาๆ ฉันรักเธอ|Softly, I love you
ด้วยกัน ฉันรักเธอ|Together, I love you
เสมอ รักเธอ|Always, I love you
ตอนนี้ รักเธอ|Right now, I love you
อีกครั้ง รักเธอ|Once again, I love you
ในใจฉัน รักเธอ|In my heart, I love you
ทุกคืน รักเธอ|Every night, I love you
เพื่อเธอ รักเธอ|For you, I love you
เบาๆ รักเธอ|Softly, I love you
ด้วยกัน รักเธอ|Together, I love you
เสมอ คิดถึงเธอ|Always, I miss you
ตอนนี้ คิดถึงเธอ|Right now, I miss you
อีกครั้ง คิดถึงเธอ|Once again, I miss you
ในใจฉัน คิดถึงเธอ|In my heart, I miss you
ทุกคืน คิดถึงเธอ|Every night, I miss you
เพื่อเธอ คิดถึงเธอ|For you, I miss you
เบาๆ คิดถึงเธอ|Softly, I miss you
ด้วยกัน คิดถึงเธอ|Together, I miss you
เสมอ อย่าไป|Always, don't go
ตอนนี้ อย่าไป|Right now, don't go
อีกครั้ง อย่าไป|Once again, don't go
ในใจฉัน อย่าไป|In my heart, don't go
ทุกคืน อย่าไป|Every night, don't go
เพื่อเธอ อย่าไป|For you, don't go
เบาๆ อย่าไป|Softly, don't go
ด้วยกัน อย่าไป|Together, don't go
เสมอ อยู่กับฉันนะ|Always, stay with me
ตอนนี้ อยู่กับฉันนะ|Right now, stay with me
อีกครั้ง อยู่กับฉันนะ|Once again, stay with me
ในใจฉัน อยู่กับฉันนะ|In my heart, stay with me
ทุกคืน อยู่กับฉันนะ|Every night, stay with me
เพื่อเธอ อยู่กับฉันนะ|For you, stay with me
เบาๆ อยู่กับฉันนะ|Softly, stay with me
ด้วยกัน อยู่กับฉันนะ|Together, stay with me
เสมอ อย่าร้องไห้|Always, don't cry
ตอนนี้ อย่าร้องไห้|Right now, don't cry
อีกครั้ง อย่าร้องไห้|Once again, don't cry
ในใจฉัน อย่าร้องไห้|In my heart, don't cry
ทุกคืน อย่าร้องไห้|Every night, don't cry
เพื่อเธอ อย่าร้องไห้|For you, don't cry
เบาๆ อย่าร้องไห้|Softly, don't cry
ด้วยกัน อย่าร้องไห้|Together, don't cry
เสมอ ขอบคุณนะ|Always, thank you
ตอนนี้ ขอบคุณนะ|Right now, thank you
อีกครั้ง ขอบคุณนะ|Once again, thank you
ในใจฉัน ขอบคุณนะ|In my heart, thank you
ทุกคืน ขอบคุณนะ|Every night, thank you
เพื่อเธอ ขอบคุณนะ|For you, thank you
เบาๆ ขอบคุณนะ|Softly, thank you
ด้วยกัน ขอบคุณนะ|Together, thank you
เสมอ ขอโทษนะ|Always, i'm sorry
ตอนนี้ ขอโทษนะ|Right now, i'm sorry
อีกครั้ง ขอโทษนะ|Once again, i'm sorry
ในใจฉัน ขอโทษนะ|In my heart, i'm sorry
ทุกคืน ขอโทษนะ|Every night, i'm sorry
เพื่อเธอ ขอโทษนะ|For you, i'm sorry
เบาๆ ขอโทษนะ|Softly, i'm sorry
ด้วยกัน ขอโทษนะ|Together, i'm sorry
เสมอ ตลอดไป|Always, forever
ตอนนี้ ตลอดไป|Right now, forever
อีกครั้ง ตลอดไป|Once again, forever
ในใจฉัน ตลอดไป|In my heart, forever
ทุกคืน ตลอดไป|Every night, forever
เพื่อเธอ ตลอดไป|For you, forever
เบาๆ ตลอดไป|Softly, forever
ด้วยกัน ตลอดไป|Together, forever
เสมอ มีแค่เธอ|Always, only you
ตอนนี้ มีแค่เธอ|Right now, only you
อีกครั้ง มีแค่เธอ|Once again, only you
ในใจฉัน มีแค่เธอ|In my heart, only you
ทุกคืน มีแค่เธอ|Every night, only you
เพื่อเธอ มีแค่เธอ|For you, only you
เบาๆ มีแค่เธอ|Softly, only you
ด้วยกัน มีแค่เธอ|Together, only you
เสมอ จับมือฉันไว้|Always, hold my hand
ตอนนี้ จับมือฉันไว้|Right now, hold my hand
อีกครั้ง จับมือฉันไว้|Once again, hold my hand
ในใจฉัน จับมือฉันไว้|In my heart, hold my hand
ทุกคืน จับมือฉันไว้|Every night, hold my hand
เพื่อเธอ จับมือฉันไว้|For you, hold my hand
เบาๆ จับมือฉันไว้|Softly, hold my hand
ด้วยกัน จับมือฉันไว้|Together, hold my hand
เสมอ ในความฝัน|Always, in my dreams
ตอนนี้ ในความฝัน|Right now, in my dreams
อีกครั้ง ในความฝัน|Once again, in my dreams
ในใจฉัน ในความฝัน|In my heart, in my dreams
ทุกคืน ในความฝัน|Every night, in my dreams
เพื่อเธอ ในความฝัน|For you, in my dreams
เบาๆ ในความฝัน|Softly, in my dreams
ด้วยกัน ในความฝัน|Together, in my dreams
เสมอ ใต้แสงดาว|Always, under the starlight
ตอนนี้ ใต้แสงดาว|Right now, under the starlight
อีกครั้ง ใต้แสงดาว|Once again, under the starlight
ในใจฉัน ใต้แสงดาว|In my heart, under the starlight
ทุกคืน ใต้แสงดาว|Every night, under the starlight
เพื่อเธอ ใต้แสงดาว|For you, under the starlight
เบาๆ ใต้แสงดาว|Softly, under the starlight
ด้วยกัน ใต้แสงดาว|Together, under the starlight
เสมอ หัวใจของฉัน|Always, my heart
ตอนนี้ หัวใจของฉัน|Right now, my heart
อีกครั้ง หัวใจของฉัน|Once again, my heart
ในใจฉัน หัวใจของฉัน|In my heart, my heart
ทุกคืน หัวใจของฉัน|Every night, my heart
เพื่อเธอ หัวใจของฉัน|For you, my heart
เบาๆ หัวใจของฉัน|Softly, my heart
ด้วยกัน หัวใจของฉัน|Together, my heart
เสมอ คืนนี้|Always, tonight
ตอนนี้ คืนนี้|Right now, tonight
อีกครั้ง คืนนี้|Once again, tonight
ในใจฉัน คืนนี้|In my heart, tonight
ทุกคืน คืนนี้|Every night, tonight
เพื่อเธอ คืนนี้|For you, tonight
เบาๆ คืนนี้|Softly, tonight
ด้วยกัน คืนนี้|Together, tonight
เสมอ เธอและฉัน|Always, you and me
ตอนนี้ เธอและฉัน|Right now, you and me
อีกครั้ง เธอและฉัน|Once again, you and me
ในใจฉัน เธอและฉัน|In my heart, you and me
ทุกคืน เธอและฉัน|Every night, you and me
เพื่อเธอ เธอและฉัน|For you, you and me
เบาๆ เธอและฉัน|Softly, you and me
ด้วยกัน เธอและฉัน|Together, you and me
เสมอ กอดฉันไว้|Always, hold me tight
ตอนนี้ กอดฉันไว้|Right now, hold me tight
อีกครั้ง กอดฉันไว้|Once again, hold me tight
ในใจฉัน กอดฉันไว้|In my heart, hold me tight
ทุกคืน กอดฉันไว้|Every night, hold me tight
เพื่อเธอ กอดฉันไว้|For you, hold me tight
เบาๆ กอดฉันไว้|Softly, hold me tight
ด้วยกัน กอดฉันไว้|Together, hold me tight
เสมอ ไม่เป็นไร|Always, it's okay
ตอนนี้ ไม่เป็นไร|Right now, it's okay
อีกครั้ง ไม่เป็นไร|Once again, it's okay
ในใจฉัน ไม่เป็นไร|In my heart, it's okay
ทุกคืน ไม่เป็นไร|Every night, it's okay
เพื่อเธอ ไม่เป็นไร|For you, it's okay
เบาๆ ไม่เป็นไร|Softly, it's okay
ด้วยกัน ไม่เป็นไร|Together, it's okay
"""

    private const val PACK_VIETNAMESEBASE = """
anh yêu em|I love you
em yêu anh|I love you
anh nhớ em|I miss you
đừng đi|Don't go
ở lại bên anh|Stay with me
đừng khóc|Don't cry
cảm ơn em|Thank you
xin lỗi|I'm sorry
mãi mãi|Forever
chỉ có em|Only you
nắm tay anh|Hold my hand
trong giấc mơ|In my dreams
dưới ánh sao|Under the starlight
trái tim anh|My heart
đêm nay|Tonight
không sao đâu|It's alright
"""

    private const val PACK_VIETNAMESEPOETIC = """
mãi luôn anh yêu em|Always, I love you
bây giờ anh yêu em|Right now, I love you
một lần nữa anh yêu em|Once again, I love you
trong tim anh yêu em|In my heart, I love you
mỗi đêm anh yêu em|Every night, I love you
chỉ vì em anh yêu em|Only for you, I love you
nhẹ nhàng anh yêu em|Softly, I love you
bên nhau anh yêu em|Together, I love you
mãi luôn em yêu anh|Always, I love you
bây giờ em yêu anh|Right now, I love you
một lần nữa em yêu anh|Once again, I love you
trong tim em yêu anh|In my heart, I love you
mỗi đêm em yêu anh|Every night, I love you
chỉ vì em em yêu anh|Only for you, I love you
nhẹ nhàng em yêu anh|Softly, I love you
bên nhau em yêu anh|Together, I love you
mãi luôn anh nhớ em|Always, I miss you
bây giờ anh nhớ em|Right now, I miss you
một lần nữa anh nhớ em|Once again, I miss you
trong tim anh nhớ em|In my heart, I miss you
mỗi đêm anh nhớ em|Every night, I miss you
chỉ vì em anh nhớ em|Only for you, I miss you
nhẹ nhàng anh nhớ em|Softly, I miss you
bên nhau anh nhớ em|Together, I miss you
mãi luôn đừng đi|Always, don't go
bây giờ đừng đi|Right now, don't go
một lần nữa đừng đi|Once again, don't go
trong tim đừng đi|In my heart, don't go
mỗi đêm đừng đi|Every night, don't go
chỉ vì em đừng đi|Only for you, don't go
nhẹ nhàng đừng đi|Softly, don't go
bên nhau đừng đi|Together, don't go
mãi luôn ở lại bên anh|Always, stay with me
bây giờ ở lại bên anh|Right now, stay with me
một lần nữa ở lại bên anh|Once again, stay with me
trong tim ở lại bên anh|In my heart, stay with me
mỗi đêm ở lại bên anh|Every night, stay with me
chỉ vì em ở lại bên anh|Only for you, stay with me
nhẹ nhàng ở lại bên anh|Softly, stay with me
bên nhau ở lại bên anh|Together, stay with me
mãi luôn đừng khóc|Always, don't cry
bây giờ đừng khóc|Right now, don't cry
một lần nữa đừng khóc|Once again, don't cry
trong tim đừng khóc|In my heart, don't cry
mỗi đêm đừng khóc|Every night, don't cry
chỉ vì em đừng khóc|Only for you, don't cry
nhẹ nhàng đừng khóc|Softly, don't cry
bên nhau đừng khóc|Together, don't cry
mãi luôn cảm ơn em|Always, thank you
bây giờ cảm ơn em|Right now, thank you
một lần nữa cảm ơn em|Once again, thank you
trong tim cảm ơn em|In my heart, thank you
mỗi đêm cảm ơn em|Every night, thank you
chỉ vì em cảm ơn em|Only for you, thank you
nhẹ nhàng cảm ơn em|Softly, thank you
bên nhau cảm ơn em|Together, thank you
mãi luôn xin lỗi|Always, i'm sorry
bây giờ xin lỗi|Right now, i'm sorry
một lần nữa xin lỗi|Once again, i'm sorry
trong tim xin lỗi|In my heart, i'm sorry
mỗi đêm xin lỗi|Every night, i'm sorry
chỉ vì em xin lỗi|Only for you, i'm sorry
nhẹ nhàng xin lỗi|Softly, i'm sorry
bên nhau xin lỗi|Together, i'm sorry
mãi luôn mãi mãi|Always, forever
bây giờ mãi mãi|Right now, forever
một lần nữa mãi mãi|Once again, forever
trong tim mãi mãi|In my heart, forever
mỗi đêm mãi mãi|Every night, forever
chỉ vì em mãi mãi|Only for you, forever
nhẹ nhàng mãi mãi|Softly, forever
bên nhau mãi mãi|Together, forever
mãi luôn chỉ có em|Always, only you
bây giờ chỉ có em|Right now, only you
một lần nữa chỉ có em|Once again, only you
trong tim chỉ có em|In my heart, only you
mỗi đêm chỉ có em|Every night, only you
chỉ vì em chỉ có em|Only for you, only you
nhẹ nhàng chỉ có em|Softly, only you
bên nhau chỉ có em|Together, only you
mãi luôn nắm tay anh|Always, hold my hand
bây giờ nắm tay anh|Right now, hold my hand
một lần nữa nắm tay anh|Once again, hold my hand
trong tim nắm tay anh|In my heart, hold my hand
mỗi đêm nắm tay anh|Every night, hold my hand
chỉ vì em nắm tay anh|Only for you, hold my hand
nhẹ nhàng nắm tay anh|Softly, hold my hand
bên nhau nắm tay anh|Together, hold my hand
mãi luôn trong giấc mơ|Always, in my dreams
bây giờ trong giấc mơ|Right now, in my dreams
một lần nữa trong giấc mơ|Once again, in my dreams
trong tim trong giấc mơ|In my heart, in my dreams
mỗi đêm trong giấc mơ|Every night, in my dreams
chỉ vì em trong giấc mơ|Only for you, in my dreams
nhẹ nhàng trong giấc mơ|Softly, in my dreams
bên nhau trong giấc mơ|Together, in my dreams
mãi luôn dưới ánh sao|Always, under the starlight
bây giờ dưới ánh sao|Right now, under the starlight
một lần nữa dưới ánh sao|Once again, under the starlight
trong tim dưới ánh sao|In my heart, under the starlight
mỗi đêm dưới ánh sao|Every night, under the starlight
chỉ vì em dưới ánh sao|Only for you, under the starlight
nhẹ nhàng dưới ánh sao|Softly, under the starlight
bên nhau dưới ánh sao|Together, under the starlight
mãi luôn trái tim anh|Always, my heart
bây giờ trái tim anh|Right now, my heart
một lần nữa trái tim anh|Once again, my heart
trong tim trái tim anh|In my heart, my heart
mỗi đêm trái tim anh|Every night, my heart
chỉ vì em trái tim anh|Only for you, my heart
nhẹ nhàng trái tim anh|Softly, my heart
bên nhau trái tim anh|Together, my heart
mãi luôn đêm nay|Always, tonight
bây giờ đêm nay|Right now, tonight
một lần nữa đêm nay|Once again, tonight
trong tim đêm nay|In my heart, tonight
mỗi đêm đêm nay|Every night, tonight
chỉ vì em đêm nay|Only for you, tonight
nhẹ nhàng đêm nay|Softly, tonight
bên nhau đêm nay|Together, tonight
mãi luôn không sao đâu|Always, it's alright
bây giờ không sao đâu|Right now, it's alright
một lần nữa không sao đâu|Once again, it's alright
trong tim không sao đâu|In my heart, it's alright
mỗi đêm không sao đâu|Every night, it's alright
chỉ vì em không sao đâu|Only for you, it's alright
nhẹ nhàng không sao đâu|Softly, it's alright
bên nhau không sao đâu|Together, it's alright
"""

    private const val PACK_ARABICBASE = """
أحبك|I love you
بحبك|I love you
اشتقتلك|I miss you
لا تروح|Don't go
ابقى معي|Stay with me
لا تبكي|Don't cry
شكرا|Thank you
آسف|I'm sorry
إلى الأبد|Forever
قلبي|My heart
حبيبي|My love
حبيبتي|My love
الليلة|Tonight
أنت وأنا|You and me
بدونك|Without you
"""

    private const val PACK_ARABICPOETIC = """
دائما أحبك|Always, I love you
الآن أحبك|Right now, I love you
من جديد أحبك|Once again, I love you
في قلبي أحبك|In my heart, I love you
كل ليلة أحبك|Every night, I love you
لأجلك أحبك|For you, I love you
بهدوء أحبك|Quietly, I love you
معا أحبك|Together, I love you
دائما بحبك|Always, I love you
الآن بحبك|Right now, I love you
من جديد بحبك|Once again, I love you
في قلبي بحبك|In my heart, I love you
كل ليلة بحبك|Every night, I love you
لأجلك بحبك|For you, I love you
بهدوء بحبك|Quietly, I love you
معا بحبك|Together, I love you
دائما اشتقتلك|Always, I miss you
الآن اشتقتلك|Right now, I miss you
من جديد اشتقتلك|Once again, I miss you
في قلبي اشتقتلك|In my heart, I miss you
كل ليلة اشتقتلك|Every night, I miss you
لأجلك اشتقتلك|For you, I miss you
بهدوء اشتقتلك|Quietly, I miss you
معا اشتقتلك|Together, I miss you
دائما لا تروح|Always, don't go
الآن لا تروح|Right now, don't go
من جديد لا تروح|Once again, don't go
في قلبي لا تروح|In my heart, don't go
كل ليلة لا تروح|Every night, don't go
لأجلك لا تروح|For you, don't go
بهدوء لا تروح|Quietly, don't go
معا لا تروح|Together, don't go
دائما ابقى معي|Always, stay with me
الآن ابقى معي|Right now, stay with me
من جديد ابقى معي|Once again, stay with me
في قلبي ابقى معي|In my heart, stay with me
كل ليلة ابقى معي|Every night, stay with me
لأجلك ابقى معي|For you, stay with me
بهدوء ابقى معي|Quietly, stay with me
معا ابقى معي|Together, stay with me
دائما لا تبكي|Always, don't cry
الآن لا تبكي|Right now, don't cry
من جديد لا تبكي|Once again, don't cry
في قلبي لا تبكي|In my heart, don't cry
كل ليلة لا تبكي|Every night, don't cry
لأجلك لا تبكي|For you, don't cry
بهدوء لا تبكي|Quietly, don't cry
معا لا تبكي|Together, don't cry
دائما شكرا|Always, thank you
الآن شكرا|Right now, thank you
من جديد شكرا|Once again, thank you
في قلبي شكرا|In my heart, thank you
كل ليلة شكرا|Every night, thank you
لأجلك شكرا|For you, thank you
بهدوء شكرا|Quietly, thank you
معا شكرا|Together, thank you
دائما آسف|Always, i'm sorry
الآن آسف|Right now, i'm sorry
من جديد آسف|Once again, i'm sorry
في قلبي آسف|In my heart, i'm sorry
كل ليلة آسف|Every night, i'm sorry
لأجلك آسف|For you, i'm sorry
بهدوء آسف|Quietly, i'm sorry
معا آسف|Together, i'm sorry
دائما إلى الأبد|Always, forever
الآن إلى الأبد|Right now, forever
من جديد إلى الأبد|Once again, forever
في قلبي إلى الأبد|In my heart, forever
كل ليلة إلى الأبد|Every night, forever
لأجلك إلى الأبد|For you, forever
بهدوء إلى الأبد|Quietly, forever
معا إلى الأبد|Together, forever
دائما قلبي|Always, my heart
الآن قلبي|Right now, my heart
من جديد قلبي|Once again, my heart
في قلبي قلبي|In my heart, my heart
كل ليلة قلبي|Every night, my heart
لأجلك قلبي|For you, my heart
بهدوء قلبي|Quietly, my heart
معا قلبي|Together, my heart
دائما حبيبي|Always, my love
الآن حبيبي|Right now, my love
من جديد حبيبي|Once again, my love
في قلبي حبيبي|In my heart, my love
كل ليلة حبيبي|Every night, my love
لأجلك حبيبي|For you, my love
بهدوء حبيبي|Quietly, my love
معا حبيبي|Together, my love
دائما حبيبتي|Always, my love
الآن حبيبتي|Right now, my love
من جديد حبيبتي|Once again, my love
في قلبي حبيبتي|In my heart, my love
كل ليلة حبيبتي|Every night, my love
لأجلك حبيبتي|For you, my love
بهدوء حبيبتي|Quietly, my love
معا حبيبتي|Together, my love
دائما الليلة|Always, tonight
الآن الليلة|Right now, tonight
من جديد الليلة|Once again, tonight
في قلبي الليلة|In my heart, tonight
كل ليلة الليلة|Every night, tonight
لأجلك الليلة|For you, tonight
بهدوء الليلة|Quietly, tonight
معا الليلة|Together, tonight
دائما أنت وأنا|Always, you and me
الآن أنت وأنا|Right now, you and me
من جديد أنت وأنا|Once again, you and me
في قلبي أنت وأنا|In my heart, you and me
كل ليلة أنت وأنا|Every night, you and me
لأجلك أنت وأنا|For you, you and me
بهدوء أنت وأنا|Quietly, you and me
معا أنت وأنا|Together, you and me
دائما بدونك|Always, without you
الآن بدونك|Right now, without you
من جديد بدونك|Once again, without you
في قلبي بدونك|In my heart, without you
كل ليلة بدونك|Every night, without you
لأجلك بدونك|For you, without you
بهدوء بدونك|Quietly, without you
معا بدونك|Together, without you
"""

    private const val PACK_GREEKBASE = """
σ' αγαπώ|I love you
μου λείπεις|I miss you
μην φύγεις|Don't leave
μείνε μαζί μου|Stay with me
μην κλαις|Don't cry
ευχαριστώ|Thank you
συγγνώμη|I'm sorry
για πάντα|Forever
μόνο εσύ|Only you
κράτα μου το χέρι|Hold my hand
η καρδιά μου|My heart
απόψε|Tonight
εσύ κι εγώ|You and me
όλα θα πάνε καλά|Everything will be alright
"""

    private const val PACK_GREEKPOETIC = """
πάντα σ' αγαπώ|Always, I love you
τώρα σ' αγαπώ|Right now, I love you
ξανά σ' αγαπώ|Once again, I love you
στην καρδιά μου σ' αγαπώ|In my heart, I love you
κάθε νύχτα σ' αγαπώ|Every night, I love you
μόνο για σένα σ' αγαπώ|Only for you, I love you
σιγά σ' αγαπώ|Softly, I love you
μαζί σ' αγαπώ|Together, I love you
πάντα μου λείπεις|Always, I miss you
τώρα μου λείπεις|Right now, I miss you
ξανά μου λείπεις|Once again, I miss you
στην καρδιά μου μου λείπεις|In my heart, I miss you
κάθε νύχτα μου λείπεις|Every night, I miss you
μόνο για σένα μου λείπεις|Only for you, I miss you
σιγά μου λείπεις|Softly, I miss you
μαζί μου λείπεις|Together, I miss you
πάντα μην φύγεις|Always, don't leave
τώρα μην φύγεις|Right now, don't leave
ξανά μην φύγεις|Once again, don't leave
στην καρδιά μου μην φύγεις|In my heart, don't leave
κάθε νύχτα μην φύγεις|Every night, don't leave
μόνο για σένα μην φύγεις|Only for you, don't leave
σιγά μην φύγεις|Softly, don't leave
μαζί μην φύγεις|Together, don't leave
πάντα μείνε μαζί μου|Always, stay with me
τώρα μείνε μαζί μου|Right now, stay with me
ξανά μείνε μαζί μου|Once again, stay with me
στην καρδιά μου μείνε μαζί μου|In my heart, stay with me
κάθε νύχτα μείνε μαζί μου|Every night, stay with me
μόνο για σένα μείνε μαζί μου|Only for you, stay with me
σιγά μείνε μαζί μου|Softly, stay with me
μαζί μείνε μαζί μου|Together, stay with me
πάντα μην κλαις|Always, don't cry
τώρα μην κλαις|Right now, don't cry
ξανά μην κλαις|Once again, don't cry
στην καρδιά μου μην κλαις|In my heart, don't cry
κάθε νύχτα μην κλαις|Every night, don't cry
μόνο για σένα μην κλαις|Only for you, don't cry
σιγά μην κλαις|Softly, don't cry
μαζί μην κλαις|Together, don't cry
πάντα ευχαριστώ|Always, thank you
τώρα ευχαριστώ|Right now, thank you
ξανά ευχαριστώ|Once again, thank you
στην καρδιά μου ευχαριστώ|In my heart, thank you
κάθε νύχτα ευχαριστώ|Every night, thank you
μόνο για σένα ευχαριστώ|Only for you, thank you
σιγά ευχαριστώ|Softly, thank you
μαζί ευχαριστώ|Together, thank you
πάντα συγγνώμη|Always, i'm sorry
τώρα συγγνώμη|Right now, i'm sorry
ξανά συγγνώμη|Once again, i'm sorry
στην καρδιά μου συγγνώμη|In my heart, i'm sorry
κάθε νύχτα συγγνώμη|Every night, i'm sorry
μόνο για σένα συγγνώμη|Only for you, i'm sorry
σιγά συγγνώμη|Softly, i'm sorry
μαζί συγγνώμη|Together, i'm sorry
πάντα για πάντα|Always, forever
τώρα για πάντα|Right now, forever
ξανά για πάντα|Once again, forever
στην καρδιά μου για πάντα|In my heart, forever
κάθε νύχτα για πάντα|Every night, forever
μόνο για σένα για πάντα|Only for you, forever
σιγά για πάντα|Softly, forever
μαζί για πάντα|Together, forever
πάντα μόνο εσύ|Always, only you
τώρα μόνο εσύ|Right now, only you
ξανά μόνο εσύ|Once again, only you
στην καρδιά μου μόνο εσύ|In my heart, only you
κάθε νύχτα μόνο εσύ|Every night, only you
μόνο για σένα μόνο εσύ|Only for you, only you
σιγά μόνο εσύ|Softly, only you
μαζί μόνο εσύ|Together, only you
πάντα κράτα μου το χέρι|Always, hold my hand
τώρα κράτα μου το χέρι|Right now, hold my hand
ξανά κράτα μου το χέρι|Once again, hold my hand
στην καρδιά μου κράτα μου το χέρι|In my heart, hold my hand
κάθε νύχτα κράτα μου το χέρι|Every night, hold my hand
μόνο για σένα κράτα μου το χέρι|Only for you, hold my hand
σιγά κράτα μου το χέρι|Softly, hold my hand
μαζί κράτα μου το χέρι|Together, hold my hand
πάντα η καρδιά μου|Always, my heart
τώρα η καρδιά μου|Right now, my heart
ξανά η καρδιά μου|Once again, my heart
στην καρδιά μου η καρδιά μου|In my heart, my heart
κάθε νύχτα η καρδιά μου|Every night, my heart
μόνο για σένα η καρδιά μου|Only for you, my heart
σιγά η καρδιά μου|Softly, my heart
μαζί η καρδιά μου|Together, my heart
πάντα απόψε|Always, tonight
τώρα απόψε|Right now, tonight
ξανά απόψε|Once again, tonight
στην καρδιά μου απόψε|In my heart, tonight
κάθε νύχτα απόψε|Every night, tonight
μόνο για σένα απόψε|Only for you, tonight
σιγά απόψε|Softly, tonight
μαζί απόψε|Together, tonight
πάντα εσύ κι εγώ|Always, you and me
τώρα εσύ κι εγώ|Right now, you and me
ξανά εσύ κι εγώ|Once again, you and me
στην καρδιά μου εσύ κι εγώ|In my heart, you and me
κάθε νύχτα εσύ κι εγώ|Every night, you and me
μόνο για σένα εσύ κι εγώ|Only for you, you and me
σιγά εσύ κι εγώ|Softly, you and me
μαζί εσύ κι εγώ|Together, you and me
πάντα όλα θα πάνε καλά|Always, everything will be alright
τώρα όλα θα πάνε καλά|Right now, everything will be alright
ξανά όλα θα πάνε καλά|Once again, everything will be alright
στην καρδιά μου όλα θα πάνε καλά|In my heart, everything will be alright
κάθε νύχτα όλα θα πάνε καλά|Every night, everything will be alright
μόνο για σένα όλα θα πάνε καλά|Only for you, everything will be alright
σιγά όλα θα πάνε καλά|Softly, everything will be alright
μαζί όλα θα πάνε καλά|Together, everything will be alright
"""

    private const val PACK_ARMENIANBASE = """
ես քեզ սիրում եմ|I love you
կարոտում եմ քեզ|I miss you
մի գնա|Don't go
մնա ինձ հետ|Stay with me
մի լացիր|Don't cry
շնորհակալություն|Thank you
ներիր ինձ|Forgive me
հավերժ|Forever
իմ սիրտը|My heart
այս գիշեր|Tonight
դու և ես|You and me
"""

    private const val PACK_ARMENIANPOETIC = """
միշտ ես քեզ սիրում եմ|Always, I love you
հիմա ես քեզ սիրում եմ|Right now, I love you
նորից ես քեզ սիրում եմ|Once again, I love you
իմ սրտում ես քեզ սիրում եմ|In my heart, I love you
ամեն գիշեր ես քեզ սիրում եմ|Every night, I love you
քեզ համար ես քեզ սիրում եմ|For you, I love you
կամաց ես քեզ սիրում եմ|Softly, I love you
միասին ես քեզ սիրում եմ|Together, I love you
միշտ կարոտում եմ քեզ|Always, I miss you
հիմա կարոտում եմ քեզ|Right now, I miss you
նորից կարոտում եմ քեզ|Once again, I miss you
իմ սրտում կարոտում եմ քեզ|In my heart, I miss you
ամեն գիշեր կարոտում եմ քեզ|Every night, I miss you
քեզ համար կարոտում եմ քեզ|For you, I miss you
կամաց կարոտում եմ քեզ|Softly, I miss you
միասին կարոտում եմ քեզ|Together, I miss you
միշտ մի գնա|Always, don't go
հիմա մի գնա|Right now, don't go
նորից մի գնա|Once again, don't go
իմ սրտում մի գնա|In my heart, don't go
ամեն գիշեր մի գնա|Every night, don't go
քեզ համար մի գնա|For you, don't go
կամաց մի գնա|Softly, don't go
միասին մի գնա|Together, don't go
միշտ մնա ինձ հետ|Always, stay with me
հիմա մնա ինձ հետ|Right now, stay with me
նորից մնա ինձ հետ|Once again, stay with me
իմ սրտում մնա ինձ հետ|In my heart, stay with me
ամեն գիշեր մնա ինձ հետ|Every night, stay with me
քեզ համար մնա ինձ հետ|For you, stay with me
կամաց մնա ինձ հետ|Softly, stay with me
միասին մնա ինձ հետ|Together, stay with me
միշտ մի լացիր|Always, don't cry
հիմա մի լացիր|Right now, don't cry
նորից մի լացիր|Once again, don't cry
իմ սրտում մի լացիր|In my heart, don't cry
ամեն գիշեր մի լացիր|Every night, don't cry
քեզ համար մի լացիր|For you, don't cry
կամաց մի լացիր|Softly, don't cry
միասին մի լացիր|Together, don't cry
միշտ շնորհակալություն|Always, thank you
հիմա շնորհակալություն|Right now, thank you
նորից շնորհակալություն|Once again, thank you
իմ սրտում շնորհակալություն|In my heart, thank you
ամեն գիշեր շնորհակալություն|Every night, thank you
քեզ համար շնորհակալություն|For you, thank you
կամաց շնորհակալություն|Softly, thank you
միասին շնորհակալություն|Together, thank you
միշտ ներիր ինձ|Always, forgive me
հիմա ներիր ինձ|Right now, forgive me
նորից ներիր ինձ|Once again, forgive me
իմ սրտում ներիր ինձ|In my heart, forgive me
ամեն գիշեր ներիր ինձ|Every night, forgive me
քեզ համար ներիր ինձ|For you, forgive me
կամաց ներիր ինձ|Softly, forgive me
միասին ներիր ինձ|Together, forgive me
միշտ հավերժ|Always, forever
հիմա հավերժ|Right now, forever
նորից հավերժ|Once again, forever
իմ սրտում հավերժ|In my heart, forever
ամեն գիշեր հավերժ|Every night, forever
քեզ համար հավերժ|For you, forever
կամաց հավերժ|Softly, forever
միասին հավերժ|Together, forever
միշտ իմ սիրտը|Always, my heart
հիմա իմ սիրտը|Right now, my heart
նորից իմ սիրտը|Once again, my heart
իմ սրտում իմ սիրտը|In my heart, my heart
ամեն գիշեր իմ սիրտը|Every night, my heart
քեզ համար իմ սիրտը|For you, my heart
կամաց իմ սիրտը|Softly, my heart
միասին իմ սիրտը|Together, my heart
միշտ այս գիշեր|Always, tonight
հիմա այս գիշեր|Right now, tonight
նորից այս գիշեր|Once again, tonight
իմ սրտում այս գիշեր|In my heart, tonight
ամեն գիշեր այս գիշեր|Every night, tonight
քեզ համար այս գիշեր|For you, tonight
կամաց այս գիշեր|Softly, tonight
միասին այս գիշեր|Together, tonight
միշտ դու և ես|Always, you and me
հիմա դու և ես|Right now, you and me
նորից դու և ես|Once again, you and me
իմ սրտում դու և ես|In my heart, you and me
ամեն գիշեր դու և ես|Every night, you and me
քեզ համար դու և ես|For you, you and me
կամաց դու և ես|Softly, you and me
միասին դու և ես|Together, you and me
"""

    private const val PACK_POLISHBASE = """
kocham cię|I love you
tęsknię za tobą|I miss you
nie odchodź|Don't leave
zostań ze mną|Stay with me
nie płacz|Don't cry
dziękuję|Thank you
przepraszam|I'm sorry
na zawsze|Forever
tylko ty|Only you
moje serce|My heart
tej nocy|Tonight
ty i ja|You and me
"""

    private const val PACK_POLISHPOETIC = """
zawsze kocham cię|Always, I love you
teraz kocham cię|Right now, I love you
znowu kocham cię|Once again, I love you
w moim sercu kocham cię|In my heart, I love you
każdej nocy kocham cię|Every night, I love you
tylko dla ciebie kocham cię|Only for you, I love you
cicho kocham cię|Quietly, I love you
razem kocham cię|Together, I love you
zawsze tęsknię za tobą|Always, I miss you
teraz tęsknię za tobą|Right now, I miss you
znowu tęsknię za tobą|Once again, I miss you
w moim sercu tęsknię za tobą|In my heart, I miss you
każdej nocy tęsknię za tobą|Every night, I miss you
tylko dla ciebie tęsknię za tobą|Only for you, I miss you
cicho tęsknię za tobą|Quietly, I miss you
razem tęsknię za tobą|Together, I miss you
zawsze nie odchodź|Always, don't leave
teraz nie odchodź|Right now, don't leave
znowu nie odchodź|Once again, don't leave
w moim sercu nie odchodź|In my heart, don't leave
każdej nocy nie odchodź|Every night, don't leave
tylko dla ciebie nie odchodź|Only for you, don't leave
cicho nie odchodź|Quietly, don't leave
razem nie odchodź|Together, don't leave
zawsze zostań ze mną|Always, stay with me
teraz zostań ze mną|Right now, stay with me
znowu zostań ze mną|Once again, stay with me
w moim sercu zostań ze mną|In my heart, stay with me
każdej nocy zostań ze mną|Every night, stay with me
tylko dla ciebie zostań ze mną|Only for you, stay with me
cicho zostań ze mną|Quietly, stay with me
razem zostań ze mną|Together, stay with me
zawsze nie płacz|Always, don't cry
teraz nie płacz|Right now, don't cry
znowu nie płacz|Once again, don't cry
w moim sercu nie płacz|In my heart, don't cry
każdej nocy nie płacz|Every night, don't cry
tylko dla ciebie nie płacz|Only for you, don't cry
cicho nie płacz|Quietly, don't cry
razem nie płacz|Together, don't cry
zawsze dziękuję|Always, thank you
teraz dziękuję|Right now, thank you
znowu dziękuję|Once again, thank you
w moim sercu dziękuję|In my heart, thank you
każdej nocy dziękuję|Every night, thank you
tylko dla ciebie dziękuję|Only for you, thank you
cicho dziękuję|Quietly, thank you
razem dziękuję|Together, thank you
zawsze przepraszam|Always, i'm sorry
teraz przepraszam|Right now, i'm sorry
znowu przepraszam|Once again, i'm sorry
w moim sercu przepraszam|In my heart, i'm sorry
każdej nocy przepraszam|Every night, i'm sorry
tylko dla ciebie przepraszam|Only for you, i'm sorry
cicho przepraszam|Quietly, i'm sorry
razem przepraszam|Together, i'm sorry
zawsze na zawsze|Always, forever
teraz na zawsze|Right now, forever
znowu na zawsze|Once again, forever
w moim sercu na zawsze|In my heart, forever
każdej nocy na zawsze|Every night, forever
tylko dla ciebie na zawsze|Only for you, forever
cicho na zawsze|Quietly, forever
razem na zawsze|Together, forever
zawsze tylko ty|Always, only you
teraz tylko ty|Right now, only you
znowu tylko ty|Once again, only you
w moim sercu tylko ty|In my heart, only you
każdej nocy tylko ty|Every night, only you
tylko dla ciebie tylko ty|Only for you, only you
cicho tylko ty|Quietly, only you
razem tylko ty|Together, only you
zawsze moje serce|Always, my heart
teraz moje serce|Right now, my heart
znowu moje serce|Once again, my heart
w moim sercu moje serce|In my heart, my heart
każdej nocy moje serce|Every night, my heart
tylko dla ciebie moje serce|Only for you, my heart
cicho moje serce|Quietly, my heart
razem moje serce|Together, my heart
zawsze tej nocy|Always, tonight
teraz tej nocy|Right now, tonight
znowu tej nocy|Once again, tonight
w moim sercu tej nocy|In my heart, tonight
każdej nocy tej nocy|Every night, tonight
tylko dla ciebie tej nocy|Only for you, tonight
cicho tej nocy|Quietly, tonight
razem tej nocy|Together, tonight
zawsze ty i ja|Always, you and me
teraz ty i ja|Right now, you and me
znowu ty i ja|Once again, you and me
w moim sercu ty i ja|In my heart, you and me
każdej nocy ty i ja|Every night, you and me
tylko dla ciebie ty i ja|Only for you, you and me
cicho ty i ja|Quietly, you and me
razem ty i ja|Together, you and me
"""

    private const val PACK_SWEDISHBASE = """
jag älskar dig|I love you
jag saknar dig|I miss you
gå inte|Don't go
stanna hos mig|Stay with me
gråt inte|Don't cry
tack för allt|Thank you for everything
förlåt mig|Forgive me
för alltid|Forever
bara du|Only you
mitt hjärta|My heart
inatt|Tonight
du och jag|You and me
"""

    private const val PACK_SWEDISHPOETIC = """
alltid jag älskar dig|Always, I love you
nu jag älskar dig|Right now, I love you
igen jag älskar dig|Once again, I love you
i mitt hjärta jag älskar dig|In my heart, I love you
varje natt jag älskar dig|Every night, I love you
bara för dig jag älskar dig|Only for you, I love you
tyst jag älskar dig|Quietly, I love you
tillsammans jag älskar dig|Together, I love you
alltid jag saknar dig|Always, I miss you
nu jag saknar dig|Right now, I miss you
igen jag saknar dig|Once again, I miss you
i mitt hjärta jag saknar dig|In my heart, I miss you
varje natt jag saknar dig|Every night, I miss you
bara för dig jag saknar dig|Only for you, I miss you
tyst jag saknar dig|Quietly, I miss you
tillsammans jag saknar dig|Together, I miss you
alltid gå inte|Always, don't go
nu gå inte|Right now, don't go
igen gå inte|Once again, don't go
i mitt hjärta gå inte|In my heart, don't go
varje natt gå inte|Every night, don't go
bara för dig gå inte|Only for you, don't go
tyst gå inte|Quietly, don't go
tillsammans gå inte|Together, don't go
alltid stanna hos mig|Always, stay with me
nu stanna hos mig|Right now, stay with me
igen stanna hos mig|Once again, stay with me
i mitt hjärta stanna hos mig|In my heart, stay with me
varje natt stanna hos mig|Every night, stay with me
bara för dig stanna hos mig|Only for you, stay with me
tyst stanna hos mig|Quietly, stay with me
tillsammans stanna hos mig|Together, stay with me
alltid gråt inte|Always, don't cry
nu gråt inte|Right now, don't cry
igen gråt inte|Once again, don't cry
i mitt hjärta gråt inte|In my heart, don't cry
varje natt gråt inte|Every night, don't cry
bara för dig gråt inte|Only for you, don't cry
tyst gråt inte|Quietly, don't cry
tillsammans gråt inte|Together, don't cry
alltid tack för allt|Always, thank you for everything
nu tack för allt|Right now, thank you for everything
igen tack för allt|Once again, thank you for everything
i mitt hjärta tack för allt|In my heart, thank you for everything
varje natt tack för allt|Every night, thank you for everything
bara för dig tack för allt|Only for you, thank you for everything
tyst tack för allt|Quietly, thank you for everything
tillsammans tack för allt|Together, thank you for everything
alltid förlåt mig|Always, forgive me
nu förlåt mig|Right now, forgive me
igen förlåt mig|Once again, forgive me
i mitt hjärta förlåt mig|In my heart, forgive me
varje natt förlåt mig|Every night, forgive me
bara för dig förlåt mig|Only for you, forgive me
tyst förlåt mig|Quietly, forgive me
tillsammans förlåt mig|Together, forgive me
alltid för alltid|Always, forever
nu för alltid|Right now, forever
igen för alltid|Once again, forever
i mitt hjärta för alltid|In my heart, forever
varje natt för alltid|Every night, forever
bara för dig för alltid|Only for you, forever
tyst för alltid|Quietly, forever
tillsammans för alltid|Together, forever
alltid bara du|Always, only you
nu bara du|Right now, only you
igen bara du|Once again, only you
i mitt hjärta bara du|In my heart, only you
varje natt bara du|Every night, only you
bara för dig bara du|Only for you, only you
tyst bara du|Quietly, only you
tillsammans bara du|Together, only you
alltid mitt hjärta|Always, my heart
nu mitt hjärta|Right now, my heart
igen mitt hjärta|Once again, my heart
i mitt hjärta mitt hjärta|In my heart, my heart
varje natt mitt hjärta|Every night, my heart
bara för dig mitt hjärta|Only for you, my heart
tyst mitt hjärta|Quietly, my heart
tillsammans mitt hjärta|Together, my heart
alltid inatt|Always, tonight
nu inatt|Right now, tonight
igen inatt|Once again, tonight
i mitt hjärta inatt|In my heart, tonight
varje natt inatt|Every night, tonight
bara för dig inatt|Only for you, tonight
tyst inatt|Quietly, tonight
tillsammans inatt|Together, tonight
alltid du och jag|Always, you and me
nu du och jag|Right now, you and me
igen du och jag|Once again, you and me
i mitt hjärta du och jag|In my heart, you and me
varje natt du och jag|Every night, you and me
bara för dig du och jag|Only for you, you and me
tyst du och jag|Quietly, you and me
tillsammans du och jag|Together, you and me
"""

    private const val PACK_HINDIBASE = """
मैं तुमसे प्यार करता हूँ|I love you
तुम ही हो|You are the only one
दिल की धड़कन|Heartbeat
जाना मत|Don't go
मेरे साथ रहो|Stay with me
मत रो|Don't cry
हमेशा के लिए|Forever
मेरा दिल|My heart
आज की रात|Tonight
तुम और मैं|You and me
"""

    private const val PACK_HINDIPOETIC = """
हमेशा मैं तुमसे प्यार करता हूँ|Always, I love you
अभी मैं तुमसे प्यार करता हूँ|Right now, I love you
फिर से मैं तुमसे प्यार करता हूँ|Once again, I love you
मेरे दिल में मैं तुमसे प्यार करता हूँ|In my heart, I love you
हर रात मैं तुमसे प्यार करता हूँ|Every night, I love you
सिर्फ तुम्हारे लिए मैं तुमसे प्यार करता हूँ|Only for you, I love you
धीरे से मैं तुमसे प्यार करता हूँ|Softly, I love you
साथ में मैं तुमसे प्यार करता हूँ|Together, I love you
हमेशा तुम ही हो|Always, you are the only one
अभी तुम ही हो|Right now, you are the only one
फिर से तुम ही हो|Once again, you are the only one
मेरे दिल में तुम ही हो|In my heart, you are the only one
हर रात तुम ही हो|Every night, you are the only one
सिर्फ तुम्हारे लिए तुम ही हो|Only for you, you are the only one
धीरे से तुम ही हो|Softly, you are the only one
साथ में तुम ही हो|Together, you are the only one
हमेशा दिल की धड़कन|Always, heartbeat
अभी दिल की धड़कन|Right now, heartbeat
फिर से दिल की धड़कन|Once again, heartbeat
मेरे दिल में दिल की धड़कन|In my heart, heartbeat
हर रात दिल की धड़कन|Every night, heartbeat
सिर्फ तुम्हारे लिए दिल की धड़कन|Only for you, heartbeat
धीरे से दिल की धड़कन|Softly, heartbeat
साथ में दिल की धड़कन|Together, heartbeat
हमेशा जाना मत|Always, don't go
अभी जाना मत|Right now, don't go
फिर से जाना मत|Once again, don't go
मेरे दिल में जाना मत|In my heart, don't go
हर रात जाना मत|Every night, don't go
सिर्फ तुम्हारे लिए जाना मत|Only for you, don't go
धीरे से जाना मत|Softly, don't go
साथ में जाना मत|Together, don't go
हमेशा मेरे साथ रहो|Always, stay with me
अभी मेरे साथ रहो|Right now, stay with me
फिर से मेरे साथ रहो|Once again, stay with me
मेरे दिल में मेरे साथ रहो|In my heart, stay with me
हर रात मेरे साथ रहो|Every night, stay with me
सिर्फ तुम्हारे लिए मेरे साथ रहो|Only for you, stay with me
धीरे से मेरे साथ रहो|Softly, stay with me
साथ में मेरे साथ रहो|Together, stay with me
हमेशा मत रो|Always, don't cry
अभी मत रो|Right now, don't cry
फिर से मत रो|Once again, don't cry
मेरे दिल में मत रो|In my heart, don't cry
हर रात मत रो|Every night, don't cry
सिर्फ तुम्हारे लिए मत रो|Only for you, don't cry
धीरे से मत रो|Softly, don't cry
साथ में मत रो|Together, don't cry
हमेशा हमेशा के लिए|Always, forever
अभी हमेशा के लिए|Right now, forever
फिर से हमेशा के लिए|Once again, forever
मेरे दिल में हमेशा के लिए|In my heart, forever
हर रात हमेशा के लिए|Every night, forever
सिर्फ तुम्हारे लिए हमेशा के लिए|Only for you, forever
धीरे से हमेशा के लिए|Softly, forever
साथ में हमेशा के लिए|Together, forever
हमेशा मेरा दिल|Always, my heart
अभी मेरा दिल|Right now, my heart
फिर से मेरा दिल|Once again, my heart
मेरे दिल में मेरा दिल|In my heart, my heart
हर रात मेरा दिल|Every night, my heart
सिर्फ तुम्हारे लिए मेरा दिल|Only for you, my heart
धीरे से मेरा दिल|Softly, my heart
साथ में मेरा दिल|Together, my heart
हमेशा आज की रात|Always, tonight
अभी आज की रात|Right now, tonight
फिर से आज की रात|Once again, tonight
मेरे दिल में आज की रात|In my heart, tonight
हर रात आज की रात|Every night, tonight
सिर्फ तुम्हारे लिए आज की रात|Only for you, tonight
धीरे से आज की रात|Softly, tonight
साथ में आज की रात|Together, tonight
हमेशा तुम और मैं|Always, you and me
अभी तुम और मैं|Right now, you and me
फिर से तुम और मैं|Once again, you and me
मेरे दिल में तुम और मैं|In my heart, you and me
हर रात तुम और मैं|Every night, you and me
सिर्फ तुम्हारे लिए तुम और मैं|Only for you, you and me
धीरे से तुम और मैं|Softly, you and me
साथ में तुम और मैं|Together, you and me
"""

    private val allPacks: List<String> = listOf(
        PACK_KOREANBASE,
        PACK_KOREANPOETIC,
        PACK_JAPANESEBASE,
        PACK_JAPANESEPOETIC,
        PACK_GEORGIANBASE,
        PACK_GEORGIANPOETIC,
        PACK_FILIPINOBASE,
        PACK_FILIPINOPOETIC,
        PACK_SPANISHBASE,
        PACK_SPANISHPOETIC,
        PACK_FRENCHBASE,
        PACK_FRENCHPOETIC,
        PACK_PORTUGUESEBASE,
        PACK_PORTUGUESEPOETIC,
        PACK_ITALIANBASE,
        PACK_ITALIANPOETIC,
        PACK_GERMANBASE,
        PACK_GERMANPOETIC,
        PACK_FINNISHBASE,
        PACK_FINNISHPOETIC,
        PACK_RUSSIANBASE,
        PACK_RUSSIANPOETIC,
        PACK_UKRAINIANBASE,
        PACK_UKRAINIANPOETIC,
        PACK_CHINESEBASE,
        PACK_CHINESEPOETIC,
        PACK_INDONESIANBASE,
        PACK_INDONESIANPOETIC,
        PACK_TURKISHBASE,
        PACK_TURKISHPOETIC,
        PACK_THAIBASE,
        PACK_THAIPOETIC,
        PACK_VIETNAMESEBASE,
        PACK_VIETNAMESEPOETIC,
        PACK_ARABICBASE,
        PACK_ARABICPOETIC,
        PACK_GREEKBASE,
        PACK_GREEKPOETIC,
        PACK_ARMENIANBASE,
        PACK_ARMENIANPOETIC,
        PACK_POLISHBASE,
        PACK_POLISHPOETIC,
        PACK_SWEDISHBASE,
        PACK_SWEDISHPOETIC,
        PACK_HINDIBASE,
        PACK_HINDIPOETIC
    )
}


object BounzeCountryLanguageAtlas {
    data class CountryMusicMeta(val iso2: String, val primaryLang: String, val countryName: String)
    private val atlas: Map<String, CountryMusicMeta> by lazy {
        mapOf(
            "GE" to CountryMusicMeta("GE", "ka", "Georgia"),
            "AM" to CountryMusicMeta("AM", "hy", "Armenia"),
            "AZ" to CountryMusicMeta("AZ", "az", "Azerbaijan"),
            "KZ" to CountryMusicMeta("KZ", "kk", "Kazakhstan"),
            "UZ" to CountryMusicMeta("UZ", "uz", "Uzbekistan"),
            "KG" to CountryMusicMeta("KG", "ky", "Kyrgyzstan"),
            "TJ" to CountryMusicMeta("TJ", "tg", "Tajikistan"),
            "TM" to CountryMusicMeta("TM", "tk", "Turkmenistan"),
            "KR" to CountryMusicMeta("KR", "ko", "South Korea"),
            "KP" to CountryMusicMeta("KP", "ko", "North Korea"),
            "JP" to CountryMusicMeta("JP", "ja", "Japan"),
            "CN" to CountryMusicMeta("CN", "zh-CN", "China"),
            "TW" to CountryMusicMeta("TW", "zh-TW", "Taiwan"),
            "HK" to CountryMusicMeta("HK", "zh-TW", "Hong Kong"),
            "MO" to CountryMusicMeta("MO", "zh-TW", "Macau"),
            "MN" to CountryMusicMeta("MN", "mn", "Mongolia"),
            "PH" to CountryMusicMeta("PH", "tl", "Philippines"),
            "ID" to CountryMusicMeta("ID", "id", "Indonesia"),
            "MY" to CountryMusicMeta("MY", "ms", "Malaysia"),
            "BN" to CountryMusicMeta("BN", "ms", "Brunei"),
            "SG" to CountryMusicMeta("SG", "en", "Singapore"),
            "TH" to CountryMusicMeta("TH", "th", "Thailand"),
            "VN" to CountryMusicMeta("VN", "vi", "Vietnam"),
            "LA" to CountryMusicMeta("LA", "lo", "Laos"),
            "KH" to CountryMusicMeta("KH", "km", "Cambodia"),
            "MM" to CountryMusicMeta("MM", "my", "Myanmar"),
            "IN" to CountryMusicMeta("IN", "hi", "India"),
            "PK" to CountryMusicMeta("PK", "ur", "Pakistan"),
            "BD" to CountryMusicMeta("BD", "bn", "Bangladesh"),
            "LK" to CountryMusicMeta("LK", "si", "Sri Lanka"),
            "NP" to CountryMusicMeta("NP", "ne", "Nepal"),
            "MV" to CountryMusicMeta("MV", "dv", "Maldives"),
            "FI" to CountryMusicMeta("FI", "fi", "Finland"),
            "EE" to CountryMusicMeta("EE", "et", "Estonia"),
            "LV" to CountryMusicMeta("LV", "lv", "Latvia"),
            "LT" to CountryMusicMeta("LT", "lt", "Lithuania"),
            "SE" to CountryMusicMeta("SE", "sv", "Sweden"),
            "NO" to CountryMusicMeta("NO", "no", "Norway"),
            "DK" to CountryMusicMeta("DK", "da", "Denmark"),
            "IS" to CountryMusicMeta("IS", "is", "Iceland"),
            "DE" to CountryMusicMeta("DE", "de", "Germany"),
            "AT" to CountryMusicMeta("AT", "de", "Austria"),
            "CH" to CountryMusicMeta("CH", "de", "Switzerland"),
            "NL" to CountryMusicMeta("NL", "nl", "Netherlands"),
            "BE" to CountryMusicMeta("BE", "nl", "Belgium"),
            "LU" to CountryMusicMeta("LU", "fr", "Luxembourg"),
            "FR" to CountryMusicMeta("FR", "fr", "France"),
            "MC" to CountryMusicMeta("MC", "fr", "Monaco"),
            "ES" to CountryMusicMeta("ES", "es", "Spain"),
            "PT" to CountryMusicMeta("PT", "pt", "Portugal"),
            "BR" to CountryMusicMeta("BR", "pt", "Brazil"),
            "IT" to CountryMusicMeta("IT", "it", "Italy"),
            "SM" to CountryMusicMeta("SM", "it", "San Marino"),
            "MT" to CountryMusicMeta("MT", "mt", "Malta"),
            "GR" to CountryMusicMeta("GR", "el", "Greece"),
            "CY" to CountryMusicMeta("CY", "el", "Cyprus"),
            "TR" to CountryMusicMeta("TR", "tr", "Turkey"),
            "RU" to CountryMusicMeta("RU", "ru", "Russia"),
            "UA" to CountryMusicMeta("UA", "uk", "Ukraine"),
            "BY" to CountryMusicMeta("BY", "be", "Belarus"),
            "PL" to CountryMusicMeta("PL", "pl", "Poland"),
            "CZ" to CountryMusicMeta("CZ", "cs", "Czechia"),
            "SK" to CountryMusicMeta("SK", "sk", "Slovakia"),
            "HU" to CountryMusicMeta("HU", "hu", "Hungary"),
            "RO" to CountryMusicMeta("RO", "ro", "Romania"),
            "MD" to CountryMusicMeta("MD", "ro", "Moldova"),
            "BG" to CountryMusicMeta("BG", "bg", "Bulgaria"),
            "RS" to CountryMusicMeta("RS", "sr", "Serbia"),
            "HR" to CountryMusicMeta("HR", "hr", "Croatia"),
            "BA" to CountryMusicMeta("BA", "bs", "Bosnia & Herzegovina"),
            "ME" to CountryMusicMeta("ME", "sr", "Montenegro"),
            "SI" to CountryMusicMeta("SI", "sl", "Slovenia"),
            "MK" to CountryMusicMeta("MK", "mk", "North Macedonia"),
            "AL" to CountryMusicMeta("AL", "sq", "Albania"),
            "XK" to CountryMusicMeta("XK", "sq", "Kosovo"),
            "IL" to CountryMusicMeta("IL", "iw", "Israel"),
            "IR" to CountryMusicMeta("IR", "fa", "Iran"),
            "AF" to CountryMusicMeta("AF", "fa", "Afghanistan"),
            "SA" to CountryMusicMeta("SA", "ar", "Saudi Arabia"),
            "EG" to CountryMusicMeta("EG", "ar", "Egypt"),
            "LB" to CountryMusicMeta("LB", "ar", "Lebanon"),
            "JO" to CountryMusicMeta("JO", "ar", "Jordan"),
            "MA" to CountryMusicMeta("MA", "ar", "Morocco"),
            "TN" to CountryMusicMeta("TN", "ar", "Tunisia"),
            "DZ" to CountryMusicMeta("DZ", "ar", "Algeria"),
            "AE" to CountryMusicMeta("AE", "ar", "UAE"),
            "KW" to CountryMusicMeta("KW", "ar", "Kuwait"),
            "QA" to CountryMusicMeta("QA", "ar", "Qatar"),
            "BH" to CountryMusicMeta("BH", "ar", "Bahrain"),
            "OM" to CountryMusicMeta("OM", "ar", "Oman"),
            "IQ" to CountryMusicMeta("IQ", "ar", "Iraq"),
            "SY" to CountryMusicMeta("SY", "ar", "Syria"),
            "YE" to CountryMusicMeta("YE", "ar", "Yemen"),
            "LY" to CountryMusicMeta("LY", "ar", "Libya"),
            "SD" to CountryMusicMeta("SD", "ar", "Sudan"),
            "MX" to CountryMusicMeta("MX", "es", "Mexico"),
            "CO" to CountryMusicMeta("CO", "es", "Colombia"),
            "AR" to CountryMusicMeta("AR", "es", "Argentina"),
            "CL" to CountryMusicMeta("CL", "es", "Chile"),
            "PE" to CountryMusicMeta("PE", "es", "Peru"),
            "VE" to CountryMusicMeta("VE", "es", "Venezuela"),
            "EC" to CountryMusicMeta("EC", "es", "Ecuador"),
            "UY" to CountryMusicMeta("UY", "es", "Uruguay"),
            "PY" to CountryMusicMeta("PY", "es", "Paraguay"),
            "BO" to CountryMusicMeta("BO", "es", "Bolivia"),
            "PR" to CountryMusicMeta("PR", "es", "Puerto Rico"),
            "DO" to CountryMusicMeta("DO", "es", "Dominican Republic"),
            "CU" to CountryMusicMeta("CU", "es", "Cuba"),
            "GT" to CountryMusicMeta("GT", "es", "Guatemala"),
            "CR" to CountryMusicMeta("CR", "es", "Costa Rica"),
            "PA" to CountryMusicMeta("PA", "es", "Panama"),
            "HN" to CountryMusicMeta("HN", "es", "Honduras"),
            "SV" to CountryMusicMeta("SV", "es", "El Salvador"),
            "NI" to CountryMusicMeta("NI", "es", "Nicaragua"),
            "KE" to CountryMusicMeta("KE", "sw", "Kenya"),
            "TZ" to CountryMusicMeta("TZ", "sw", "Tanzania"),
            "UG" to CountryMusicMeta("UG", "sw", "Uganda"),
            "ET" to CountryMusicMeta("ET", "am", "Ethiopia"),
            "NG" to CountryMusicMeta("NG", "en", "Nigeria"),
            "GH" to CountryMusicMeta("GH", "en", "Ghana"),
            "ZA" to CountryMusicMeta("ZA", "en", "South Africa"),
            "SN" to CountryMusicMeta("SN", "fr", "Senegal"),
            "CI" to CountryMusicMeta("CI", "fr", "Cote d'Ivoire"),
            "CM" to CountryMusicMeta("CM", "fr", "Cameroon"),
            "CD" to CountryMusicMeta("CD", "fr", "DR Congo"),
            "US" to CountryMusicMeta("US", "en", "United States"),
            "GB" to CountryMusicMeta("GB", "en", "United Kingdom"),
            "CA" to CountryMusicMeta("CA", "en", "Canada"),
            "AU" to CountryMusicMeta("AU", "en", "Australia"),
            "NZ" to CountryMusicMeta("NZ", "en", "New Zealand"),
            "IE" to CountryMusicMeta("IE", "en", "Ireland"),
            "JM" to CountryMusicMeta("JM", "en", "Jamaica"),
        )
    }
    fun lookup(iso2: String): CountryMusicMeta? = atlas[iso2.trim().uppercase(Locale.US).take(2)]
}
