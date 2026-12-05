package com.example.orng.online

import java.util.Locale

/**
 * Strictly filters auto-detected music videos, live performances, and
 * visualizers so unofficial fan lyric uploads, covers, reactions, edits,
 * and static "- Topic" audio tracks never pollute official video lists
 * or Audio->Video auto-switching.
 */
object OfficialVideoFilter {

    private val hardUnofficialTitleRx = Regex(
        """\b(?:tekst|lyrcis|color\s*coded|han/rom|rom/eng|karaoke|""" +
            """minus\s*one|off\s*vocal|instrumental|nightcore|""" +
            """sped\s*up|speed\s*up|slowed|8d\s*audio|bass\s*boosted|""" +
            """reaction|reacts|mashup|fan\s*made|fanmade|fan\s*edit|""" +
            """amv|gmv|ai\s*cover|chipmunk|1\s*hour|10\s*hours|""" +
            """looped|tutorial|synthesia|piano\s*cover|guitar\s*cover|""" +
            """drum\s*cover|violin\s*cover|vocal\s*cover|dance\s*cover|""" +
            """mirrored|fancam|full\s*album|playlist|compilation|""" +
            """audio\s*only|sub\s*español|sub\s*espanol|traducida)\b""",
        RegexOption.IGNORE_CASE
    )

    private val genericCoverOrLyricRx = Regex(
        """\b(?:cover|lyrics?|lyric\s*video|subtitles?|subbed|""" +
            """english\s*sub|eng\s*sub|tagalog\s*sub|remix|bootleg)\b""",
        RegexOption.IGNORE_CASE
    )

    private val officialMvRx = Regex(
        """\b(?:official\s+music\s+video|official\s+video|""" +
            """official\s+m/?v|music\s+video|mv)\b""",
        RegexOption.IGNORE_CASE
    )

    private val officialPerfRx = Regex(
        """\b(?:official\s+live|live\s+performance|performance\s+video|""" +
            """stage\s+mix|live\s+session|live\s+at|acoustic\s+live|""" +
            """unplugged|eurovision|junior\s+eurovision|the\s+first\s+take|""" +
            """tiny\s+desk|colors\s+show|vevo\s+live|studio\s+choom|""" +
            """it's\s+live|killing\s+voice|wish\s+107\.5|""" +
            """dance\s+performance|choreography\s+video)\b""",
        RegexOption.IGNORE_CASE
    )

    private val officialVisualizerRx = Regex(
        """\b(?:official\s+visualizer|official\s+visualiser|""" +
            """official\s+lyric\s+video|official\s+animated\s+video|""" +
            """visualizer|visualiser)\b""",
        RegexOption.IGNORE_CASE
    )

    private val trustedChannelTokens = listOf(
        "vevo", "official", "records", "music", "entertainment",
        "universal", "sony", "warner", "atlantic", "republic",
        "interscope", "columbia", "rca", "capitol", "island",
        "def jam", "epic", "polydor", "parlophone", "emi",
        "smtown", "hybe", "jyp", "yg", "starship", "cube", "pledis",
        "1thek", "stone music", "genie music", "kakao", "avex",
        "eurovision", "junior eurovision", "telewizja polska", "tvp",
        "bbc", "mtv", "npr", "colors", "studio choom", "mnet",
        "kbs", "sbs", "mbc", "the first take", "wish 107.5",
        "abs-cbn", "star music", "gma", "viva records", "spinnin"
    )

    private fun norm(s: String): String = s
        .lowercase(Locale.US)
        .replace(Regex("""[^\p{L}\d\s]"""), " ")
        .replace(Regex("""\s+"""), " ")
        .trim()

    fun isTopicStaticAudio(item: YtMusicItem): Boolean {
        val ch = item.artist.trim().lowercase(Locale.US)
        return ch.endsWith("- topic") || ch.endsWith("topic")
    }

    fun isTrustedChannel(
        channelName: String,
        expectedArtist: String
    ): Boolean {
        val ch = norm(channelName)
        if (ch.isBlank()) return false
        if (channelName.trim().lowercase(Locale.US).endsWith("- topic")) {
            return false
        }
        val art = norm(
            expectedArtist.replace(
                Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE),
                ""
            )
        )
        if (art.length >= 2) {
            if (ch.contains(art) || art.contains(ch)) return true
            val artCompact = art.replace(" ", "")
            val chCompact = ch.replace(" ", "")
            if (artCompact.length >= 4 && chCompact.contains(artCompact)) {
                return true
            }
        }
        return trustedChannelTokens.any { token -> ch.contains(token) }
    }

    fun scoreOfficialVideo(
        item: YtMusicItem,
        expectedArtist: String = "",
        expectedTitle: String = ""
    ): Int {
        val title = item.title.trim()
        val channel = item.artist.trim()
        if (title.isBlank() || item.videoId.length != 11) return -500

        // Reject static Topic album-art tracks when searching for videos
        if (isTopicStaticAudio(item)) return -350

        // Reject obvious fan / unofficial uploads immediately
        if (hardUnofficialTitleRx.containsMatchIn(title)) return -400

        // Reject absurdly long compilations (> 18 min)
        if (item.durationSec > 1080L) return -260

        val trustedCh = isTrustedChannel(channel, expectedArtist)
        val hasMv = officialMvRx.containsMatchIn(title)
        val hasPerf = officialPerfRx.containsMatchIn(title)
        val hasVis = officialVisualizerRx.containsMatchIn(title)
        val hasOfficialWord = title.contains("official", ignoreCase = true)

        // Reject non-official covers / fan lyric videos / random remixes
        if (genericCoverOrLyricRx.containsMatchIn(title)) {
            val isOfficialLyric = hasVis && (trustedCh || hasOfficialWord)
            if (!isOfficialLyric) return -320
        }

        // If neither the channel nor the title carries any official signal,
        // reject random unofficial reuploads
        if (!trustedCh && !hasMv && !hasPerf && !hasVis && !hasOfficialWord) {
            return -220
        }

        var score = 0
        if (trustedCh) score += 110
        if (hasMv) score += 130
        if (hasPerf) score += 95
        if (hasVis) score += 75
        if (hasOfficialWord) score += 45

        // Verify artist / title relevance when provided
        val normTitle = norm(title)
        val normExpTitle = norm(
            expectedTitle.replace(Regex("""[\(\[].*?[\)\]]"""), " ")
        )
        if (normExpTitle.length >= 2) {
            if (normTitle.contains(normExpTitle)) {
                score += 65
            } else {
                val words = normExpTitle.split(" ").filter { it.length >= 3 }
                val hits = words.count { normTitle.contains(it) }
                if (words.isNotEmpty() && hits == 0) score -= 120
            }
        }

        // Slightly demote multi-song medleys when a single song is requested
        if (expectedTitle.isNotBlank() &&
            !expectedTitle.contains("/") &&
            title.contains(" / ")
        ) {
            score -= 35
        }

        return score
    }

    fun isOfficialVideo(
        item: YtMusicItem,
        expectedArtist: String = "",
        expectedTitle: String = ""
    ): Boolean = scoreOfficialVideo(item, expectedArtist, expectedTitle) >= 60

    fun filterOfficialVideos(
        items: List<YtMusicItem>,
        expectedArtist: String = "",
        expectedTitle: String = ""
    ): List<YtMusicItem> {
        if (items.isEmpty()) return emptyList()
        val dedup = items.distinctBy { it.videoId }
        val scored = dedup.map { it to scoreOfficialVideo(it, expectedArtist, expectedTitle) }

        val strict = scored
            .filter { it.second >= 60 }
            .sortedByDescending { it.second }
            .map { it.first }
        if (strict.isNotEmpty()) return strict

        // Relaxed fallback: still strictly blocks fan lyric/cover/unofficial junk
        return scored
            .filter { it.second > -100 }
            .sortedByDescending { it.second }
            .map { it.first }
    }
}
