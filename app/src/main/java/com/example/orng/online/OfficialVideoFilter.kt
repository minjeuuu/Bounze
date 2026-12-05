package com.example.orng.online

import java.util.Locale

/**
 * Strictly filters auto-detected music videos, live performances, and
 * visualizers so unofficial fan lyric/tekst uploads, covers, reactions, edits,
 * and static "- Topic" audio tracks never pollute official video lists
 * or Audio->Video auto-switching.
 */
object OfficialVideoFilter {

    private val hardUnofficialTitleRx = Regex(
        """\b(?:tekst|piosenki|lyrcis|paroles|letra|testo|traduzione|""" +
            """lirik|terjemahan|subtitulada|sub\s*indo|color[\s-]*coded|""" +
            """han/rom|han\s+rom|rom/eng|karaoke|minus\s*one|off\s*vocal|""" +
            """instrumental|vocal\s*only|acapella|nightcore|sped\s*up|""" +
            """speed\s*up|slowed|reverb|8d\s*audio|bass\s*boosted|tiktok\s*ver(?:sion)?|""" +
            """edit\s*audio|reaction|reacts|mashup|fan\s*made|fanmade|""" +
            """fan\s*edit|fan\s*video|fan\s*mv|unofficial|tribute|parody|remake|""" +
            """amv|gmv|ai\s*cover|chipmunk|1\s*hour|10\s*hours|looped|""" +
            """tutorial|synthesia|guitar\s*tab|fingerstyle|piano\s*cover|""" +
            """guitar\s*cover|drum\s*cover|violin\s*cover|vocal\s*cover|""" +
            """dance\s*cover|mirrored|fancam|full\s*album|playlist|compilation|""" +
            """audio\s*only|sub\s*español|sub\s*espanol|traducida)\b""",
        RegexOption.IGNORE_CASE
    )

    private val hardUnofficialCjkRx = Regex("""(?:가사|歌詞|中字|繁中|简中|和訳|日本語字幕)""")

    private val genericCoverOrLyricRx = Regex(
        """\b(?:cover|lyrics?|lyric\s*video|subtitles?|subbed|""" +
            """english\s*sub|eng\s*sub|tagalog\s*sub|remix|bootleg)\b""",
        RegexOption.IGNORE_CASE
    )

    private val fanChannelBlockRx = Regex(
        """\b(?:lyrics?|tekst|letras?|subs?|subtitl|fan|covers?|karaoke|""" +
            """nightcore|edits?|tribute|traducid|color\s*coded|han\s*rom)\b""",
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

    private val trustedLabelBroadcastTokens = listOf(
        "vevo", "universal music", "sony music", "warner records", "warner music",
        "atlantic records", "republic records", "interscope", "columbia records",
        "rca records", "capitol records", "island records", "def jam", "epic records",
        "polydor", "parlophone", "emi records", "smtown", "hybe labels", "jyp entertainment",
        "yg entertainment", "starship", "cube entertainment", "pledis", "1thek",
        "stone music", "genie music", "kakao", "avex", "eurovision song contest",
        "junior eurovision", "telewizja polska", "tvp", "bbc radio", "mtv", "npr music",
        "colors", "studio choom", "mnet", "kbs", "sbs", "mbc", "the first take",
        "wish 107.5", "abs-cbn", "star music", "gma music", "viva records", "spinnin"
    )

    private fun norm(s: String): String = s
        .lowercase(Locale.US)
        .replace(Regex("""[^\p{L}\d\s]"""), " ")
        .replace(Regex("""\s+"""), " ")
        .trim()

    fun isTopicStaticAudio(item: YtMusicItem): Boolean {
        val ch = item.artist.trim().lowercase(Locale.US)
        return ch.endsWith("- topic") ||
            ch.endsWith("– topic") ||
            ch.endsWith("— topic") ||
            ch.contains(" - topic")
    }

    fun isTrustedChannel(
        channelName: String,
        expectedArtist: String
    ): Boolean {
        val rawLow = channelName.trim().lowercase(Locale.US)
        if (rawLow.isBlank()) return false
        if (rawLow.endsWith("- topic") || rawLow.endsWith("– topic") || rawLow.contains(" - topic")) {
            return false
        }
        // Reject fan/lyric/tekst/sub/cover channels even if they slap "Official" or "Music" in their name
        if (fanChannelBlockRx.containsMatchIn(channelName)) return false

        val ch = norm(channelName)
        if (ch.isBlank()) return false
        val art = norm(
            expectedArtist.replace(
                Regex("""\s*[-–—]\s*Topic$""", RegexOption.IGNORE_CASE),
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
        return trustedLabelBroadcastTokens.any { token -> ch.contains(token) }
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
        if (hardUnofficialTitleRx.containsMatchIn(title) || hardUnofficialCjkRx.containsMatchIn(title)) {
            return -400
        }
        if (fanChannelBlockRx.containsMatchIn(channel)) return -380

        // Reject absurdly long compilations (> 18 min)
        if (item.durationSec > 1080L) return -260

        val trustedCh = isTrustedChannel(channel, expectedArtist)
        val hasMv = officialMvRx.containsMatchIn(title)
        val hasPerf = officialPerfRx.containsMatchIn(title)
        val hasVis = officialVisualizerRx.containsMatchIn(title)
        val hasOfficialWord = title.contains("official", ignoreCase = true)

        // Reject non-official covers / fan lyric videos / random remixes
        if (genericCoverOrLyricRx.containsMatchIn(title)) {
            val isOfficialLyric = hasVis && trustedCh
            if (!isOfficialLyric) return -320
        }

        // Require at least an official channel or genuine official MV/Perf/Visualizer signal
        if (!trustedCh && !hasMv && !hasPerf && !hasVis && !hasOfficialWord) {
            return -220
        }

        var score = 0
        if (trustedCh) score += 120
        if (hasMv) score += 130
        if (hasPerf) score += 95
        if (hasVis) score += 75
        if (hasOfficialWord) score += 40

        // If expectedArtist is supplied and channel is neither artist nor trusted label/broadcast, penalize heavily
        if (expectedArtist.isNotBlank() && !trustedCh) {
            val normTitle = norm(title)
            val normArt = norm(expectedArtist)
            if (normArt.length >= 2 && !normTitle.contains(normArt)) {
                score -= 140
            } else {
                score -= 55
            }
        }

        // Verify title relevance & version compatibility when provided
        if (expectedTitle.isNotBlank()) {
            if (!TrackVersionGuard.isVersionCompatible(expectedTitle, title, allowLiveForVideo = true)) {
                score -= 180
            }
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

        // Relaxed fallback: still strictly blocks fan lyric/tekst/cover/unofficial junk
        return scored
            .filter { it.second > -100 }
            .sortedByDescending { it.second }
            .map { it.first }
    }
}
