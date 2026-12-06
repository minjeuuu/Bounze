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

    /**
     * Identifies whether a YouTube video item is an unofficial / user-uploaded video
     * (fan lyric video, cover, remix, fancam, reaction, sped up/slowed, karaoke, non-official upload)
     * as opposed to a studio Official Music Video or Topic Art Track.
     * Used so unofficial user-chosen YouTube uploads stay locked in BOTH Audio & Video modes,
     * while Official MVs smartly switch to Official Audio when the user toggles to Audio mode
     */
    private val explicitCoverOrUnofficialVariantRx = Regex(
        """\b(?:cover|covered\s+by|vocal\s+cover|acoustic\s+cover|piano\s+cover|guitar\s+cover|""" +
            """tribute|acapella|a\s+cappella|slowed|sped\s*up|speed\s*up|nightcore|""" +
            """mashup|bootleg|fan\s*made|lyric\s+video|color\s+coded|fancam|""" +
            """8d\s+audio|bass\s+boosted|unplugged|live\s+cover|live\s+session|""" +
            """piano\s+version|guitar\s+version|instrumental\s+cover|karaoke\s+version)\b""",
        RegexOption.IGNORE_CASE
    )

    fun isLikelyUnofficialUpload(item: YtMusicItem): Boolean {
        if (item.videoId.length != 11) return false
        if (isTopicStaticAudio(item)) return false
        val lowTitle = item.title.lowercase(Locale.US)
        val lowArtist = item.artist.lowercase(Locale.US)
        // Always honor covers, remixes, slowed/sped-up, acoustic/fan/lyric uploads BEFORE checking official MV tokens
        if (hardUnofficialTitleRx.containsMatchIn(lowTitle) ||
            hardUnofficialCjkRx.containsMatchIn(item.title) ||
            explicitCoverOrUnofficialVariantRx.containsMatchIn(lowTitle) ||
            genericCoverOrLyricRx.containsMatchIn(lowTitle)
        ) return true
        if (fanChannelBlockRx.containsMatchIn(lowArtist)) return true
        val looksOfficialMv = officialMvRx.containsMatchIn(lowTitle) ||
            lowArtist.contains("vevo") ||
            trustedLabelBroadcastTokens.any { token -> lowArtist.contains(token) }
        if (looksOfficialMv) return false
        return item.isVideo && scoreOfficialVideo(item) < 40
    }

    fun isOfficialVideo(
        item: YtMusicItem,
        expectedArtist: String = "",
        expectedTitle: String = ""
    ): Boolean = scoreOfficialVideo(item, expectedArtist, expectedTitle) >= 60

    private val strictPerformanceOrLiveBlockRx = Regex(
        """\b(?:live|performance|stage|concert|tour|session|unplugged|acoustic|""" +
            """the\s+first\s+take|tiny\s+desk|colors\s+show|vevo\s+live|studio\s+choom|""" +
            """it's\s+live|killing\s+voice|wish\s+107\.5|dance\s+practice|choreography|""" +
            """special\s+clip|behind\s+the\s+scenes|making\s+of|rehearsal|teaser|trailer|""" +
            """showcase|fancam|festival|awards|gala|grand\s+final|semi[\s-]*final|""" +
            """eurovision\s+live|live\s+on\s+tape)\b""",
        RegexOption.IGNORE_CASE
    )

    private val strictVisualizerOrAudioBlockRx = Regex(
        """\b(?:visualizer|visualiser|lyric\s+video|official\s+lyric|lyrics|""" +
            """animated\s+video|official\s+audio|audio\s+only|canvas|loop)\b""",
        RegexOption.IGNORE_CASE
    )

    /**
     * Ultra-strict filter for Album View in Artist Catalog:
     * Shows only genuine Official Music Videos — strictly excludes ALL unofficial uploads,
     * ALL live/performance/stage/choreography videos, and ALL visualizers/lyric videos
     */
    fun filterStrictAlbumOfficialMusicVideosOnly(
        items: List<YtMusicItem>,
        expectedArtist: String = "",
        albumTrackTitles: List<String> = emptyList()
    ): List<YtMusicItem> {
        if (items.isEmpty()) return emptyList()
        val normTrackTitles = albumTrackTitles
            .map { norm(it.replace(Regex("""[\(\[].*?[\)\]]"""), " ")) }
            .filter { it.length >= 2 }

        return items
            .distinctBy { it.videoId }
            .mapNotNull { item ->
                val title = item.title.trim()
                val channel = item.artist.trim()
                if (title.isBlank() || item.videoId.length != 11) return@mapNotNull null
                if (isTopicStaticAudio(item)) return@mapNotNull null
                if (hardUnofficialTitleRx.containsMatchIn(title) || hardUnofficialCjkRx.containsMatchIn(title)) return@mapNotNull null
                if (fanChannelBlockRx.containsMatchIn(channel)) return@mapNotNull null
                if (genericCoverOrLyricRx.containsMatchIn(title)) return@mapNotNull null
                // Strictly block ALL performance/live videos and ALL visualizers in Album View
                if (strictPerformanceOrLiveBlockRx.containsMatchIn(title) || officialPerfRx.containsMatchIn(title)) return@mapNotNull null
                if (strictVisualizerOrAudioBlockRx.containsMatchIn(title) || officialVisualizerRx.containsMatchIn(title)) return@mapNotNull null
                if (item.durationSec > 900L) return@mapNotNull null

                val trustedCh = isTrustedChannel(channel, expectedArtist)
                val hasExplicitMv = officialMvRx.containsMatchIn(title)
                if (!trustedCh) return@mapNotNull null
                if (!hasExplicitMv) {
                    // Only allow an unlabeled video on a trusted artist/VEVO channel if it matches an album track title cleanly
                    val normTitle = norm(title)
                    val matchesTrack = normTrackTitles.isNotEmpty() && normTrackTitles.any { t -> normTitle.contains(t) }
                    if (!matchesTrack) return@mapNotNull null
                }

                var score = 120
                if (hasExplicitMv) score += 140
                if (title.contains("official", ignoreCase = true)) score += 45
                val normTitle = norm(title)
                if (normTrackTitles.any { t -> normTitle.contains(t) }) score += 60
                item to score
            }
            .sortedByDescending { it.second }
            .map { it.first }
    }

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
