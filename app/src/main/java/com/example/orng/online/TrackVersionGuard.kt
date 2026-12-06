package com.example.orng.online

import java.util.Locale

/**
 * Prevents audio/album/video resolution from swapping the user's chosen
 * language or release version (e.g. Polish/Armenian/Eurovision -> English Version,
 * Original -> Acoustic/Remix/Live/Instrumental/Sped Up/Slowed).
 */
object TrackVersionGuard {

    private val noiseTagRx = Regex(
        """[\(\[]\s*(?:official\s+(?:music\s+)?(?:video|audio|lyric\s+video|visualizer)|audio|hd|4k|hq|mv|m/v|lyrics?)\s*[\)\]]""",
        RegexOption.IGNORE_CASE
    )

    private val mvTitleRx = Regex(
        """\b(?:official\s+(?:music\s+)?video|official\s+m/?v|music\s+video|lyric\s+video|teaser|behind\s+the\s+scenes|reaction)\b""",
        RegexOption.IGNORE_CASE
    )

    private val languageVariantKeys = setOf(
        "english", "polish", "spanish", "korean", "japanese", "chinese",
        "french", "italian", "german", "tagalog", "armenian", "russian",
        "ukrainian", "portuguese", "turkish", "arabic", "hindi", "thai",
        "vietnamese", "indonesian", "dutch", "swedish", "greek", "romanian",
        "czech", "serbian", "croatian", "georgian", "hebrew"
    )

    private val strictStyleVariantKeys = setOf(
        "cover", "acoustic", "live", "remix", "instrumental", "sped_up", "slowed", "piano"
    )

    private val variantTokens: List<Pair<String, Regex>> = listOf(
        "english" to Regex("""\b(?:english|eng\.?\s*ver(?:sion)?)\b""", RegexOption.IGNORE_CASE),
        "polish" to Regex("""\b(?:polish|polska|polski|poland)\b""", RegexOption.IGNORE_CASE),
        "spanish" to Regex("""\b(?:spanish|español|espanol|spanglish)\b""", RegexOption.IGNORE_CASE),
        "korean" to Regex("""\b(?:korean|kor\.?\s*ver(?:sion)?)\b""", RegexOption.IGNORE_CASE),
        "japanese" to Regex("""\b(?:japanese|jpn\.?\s*ver(?:sion)?)\b""", RegexOption.IGNORE_CASE),
        "chinese" to Regex("""\b(?:chinese|mandarin|cantonese)\b""", RegexOption.IGNORE_CASE),
        "french" to Regex("""\b(?:french|français|francais|france)\b""", RegexOption.IGNORE_CASE),
        "italian" to Regex("""\b(?:italian|italiano|italy)\b""", RegexOption.IGNORE_CASE),
        "german" to Regex("""\b(?:german|deutsch|germany)\b""", RegexOption.IGNORE_CASE),
        "tagalog" to Regex("""\b(?:tagalog|filipino)\b""", RegexOption.IGNORE_CASE),
        "armenian" to Regex("""\b(?:armenian|armenia|hayastan)\b""", RegexOption.IGNORE_CASE),
        "russian" to Regex("""\b(?:russian|russia|русск)\b""", RegexOption.IGNORE_CASE),
        "ukrainian" to Regex("""\b(?:ukrainian|ukraine)\b""", RegexOption.IGNORE_CASE),
        "portuguese" to Regex("""\b(?:portuguese|português|portugues|brazil)\b""", RegexOption.IGNORE_CASE),
        "turkish" to Regex("""\b(?:turkish|türkçe|turkce)\b""", RegexOption.IGNORE_CASE),
        "arabic" to Regex("""\b(?:arabic)\b""", RegexOption.IGNORE_CASE),
        "hindi" to Regex("""\b(?:hindi)\b""", RegexOption.IGNORE_CASE),
        "thai" to Regex("""\b(?:thai)\b""", RegexOption.IGNORE_CASE),
        "vietnamese" to Regex("""\b(?:vietnamese)\b""", RegexOption.IGNORE_CASE),
        "indonesian" to Regex("""\b(?:indonesian|bahasa)\b""", RegexOption.IGNORE_CASE),
        "dutch" to Regex("""\b(?:dutch|nederlands)\b""", RegexOption.IGNORE_CASE),
        "swedish" to Regex("""\b(?:swedish|svenska)\b""", RegexOption.IGNORE_CASE),
        "greek" to Regex("""\b(?:greek|ελλην)\b""", RegexOption.IGNORE_CASE),
        "romanian" to Regex("""\b(?:romanian|română|romana)\b""", RegexOption.IGNORE_CASE),
        "czech" to Regex("""\b(?:czech|česk)\b""", RegexOption.IGNORE_CASE),
        "serbian" to Regex("""\b(?:serbian|srpsk)\b""", RegexOption.IGNORE_CASE),
        "croatian" to Regex("""\b(?:croatian|hrvatsk)\b""", RegexOption.IGNORE_CASE),
        "georgian" to Regex("""\b(?:georgian|georgia)\b""", RegexOption.IGNORE_CASE),
        "hebrew" to Regex("""\b(?:hebrew|israel)\b""", RegexOption.IGNORE_CASE),
        "eurovision" to Regex("""\b(?:junior\s+eurovision|eurovision|jesc|esc)\b""", RegexOption.IGNORE_CASE),
        "cover" to Regex("""\b(?:cover|vocal\s+cover|guitar\s+cover|piano\s+cover|band\s+cover|acoustic\s+cover|tribute|acapella|a\s+cappella|fancam|lyric\s+video|8d\s+audio|bass\s+boosted)\b""", RegexOption.IGNORE_CASE),
        "acoustic" to Regex("""\b(?:acoustic|unplugged)\b""", RegexOption.IGNORE_CASE),
        "live" to Regex("""\b(?:live|concert|tour|session|stage)\b""", RegexOption.IGNORE_CASE),
        "remix" to Regex("""\b(?:remix|mix|mashup|edit|bootleg|club)\b""", RegexOption.IGNORE_CASE),
        "instrumental" to Regex("""\b(?:instrumental|karaoke|minus\s+one|off\s+vocal|backing\s+track)\b""", RegexOption.IGNORE_CASE),
        "sped_up" to Regex("""\b(?:sped\s*up|speed\s*up|nightcore)\b""", RegexOption.IGNORE_CASE),
        "slowed" to Regex("""\b(?:slowed|reverb|chopped)\b""", RegexOption.IGNORE_CASE),
        "piano" to Regex("""\b(?:piano\s+ver(?:sion)?|orchestral|symphonic|ballad\s+ver)\b""", RegexOption.IGNORE_CASE),
        "demo" to Regex("""\b(?:demo|radio\s+edit|extended|clean|explicit)\b""", RegexOption.IGNORE_CASE)
    )

    private val parenContentRx = Regex("""[\(\[]([^\)\]]{2,64})[\)\]]""")

    fun looksLikeMusicVideoTitle(title: String): Boolean =
        mvTitleRx.containsMatchIn(title)

    fun hasNonLatinScript(text: String): Boolean =
        text.any { ch ->
            val code = ch.code
            code > 0x024F && ch.isLetter()
        }

    fun extractVariants(title: String): Set<String> {
        val out = LinkedHashSet<String>()
        for ((key, rx) in variantTokens) {
            if (rx.containsMatchIn(title)) out.add(key)
        }
        return out
    }

    /**
     * Preserves meaningful version/edition parentheticals (like
     * "Junior Eurovision 2019 / Poland" or "Acoustic") while removing upload noise.
     */
    fun buildVersionAwareQuery(rawTitle: String, rawArtist: String): String {
        val cleaned = noiseTagRx.replace(rawTitle, " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        val artist = rawArtist
            .replace(Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE), "")
            .trim()
        return "$artist $cleaned".replace(Regex("""\s+"""), " ").trim()
    }

    fun isVersionCompatible(
        requestedTitle: String,
        candidateTitle: String,
        allowLiveForVideo: Boolean = false
    ): Boolean {
        val reqVars = extractVariants(requestedTitle)
        val candVars = extractVariants(candidateTitle)

        // 1. Never allow an unrequested language swap (e.g. Polish/Armenian/original -> English Version)
        val unwantedLangs = (candVars - reqVars).intersect(languageVariantKeys)
        if (unwantedLangs.isNotEmpty()) return false

        // 2. If requested title is in non-Latin script (e.g. Armenian/Korean/Russian) and candidate adds "english"
        if (hasNonLatinScript(requestedTitle) && "english" in candVars && "english" !in reqVars) {
            return false
        }

        // 3. Never allow unrequested style variants (Acoustic/Remix/Instrumental/Sped Up/Slowed/Live)
        val unwantedStyles = (candVars - reqVars).intersect(strictStyleVariantKeys).let { s ->
            if (allowLiveForVideo) s - "live" else s
        }
        if (unwantedStyles.isNotEmpty()) return false

        // 4. If user explicitly requested a language or style variant, require candidate to match it
        //    (soft contest/country tags like "polish"/"eurovision" may be omitted on the studio single title
        //     as long as candidate doesn't introduce a conflicting language like "english"!)
        val strictReqStyles = reqVars.intersect(strictStyleVariantKeys)
        if (strictReqStyles.isNotEmpty() && !candVars.containsAll(strictReqStyles)) return false

        val explicitVerLangs = reqVars.intersect(
            setOf("english", "spanish", "korean", "japanese", "chinese", "french", "italian", "german", "tagalog")
        )
        if (explicitVerLangs.isNotEmpty() &&
            Regex("""(?i)\bver(?:sion)?\b""").containsMatchIn(requestedTitle) &&
            !candVars.containsAll(explicitVerLangs)
        ) {
            return false
        }

        return true
    }

    fun scoreCandidate(
        requestedTitle: String,
        requestedArtist: String,
        candidate: YtMusicItem
    ): Int {
        var score = 0
        val reqLow = requestedTitle.lowercase(Locale.US).trim()
        val candLow = candidate.title.lowercase(Locale.US).trim()
        val reqVars = extractVariants(requestedTitle)
        val candVars = extractVariants(candidate.title)

        // Core title normalization (strip noise tags + brackets for exact title comparison)
        val reqCore = YouTubeOfficialMetadataResolver.normalizeText(
            requestedTitle.replace(noiseTagRx, " ").replace(Regex("""[\(\[].*?[\)\]]"""), " ")
        )
        val candCore = YouTubeOfficialMetadataResolver.normalizeText(
            candidate.title.replace(noiseTagRx, " ").replace(Regex("""[\(\[].*?[\)\]]"""), " ")
        )
        val cleanReqArtistNorm = YouTubeOfficialMetadataResolver.normalizeText(
            requestedArtist.replace(Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE), "")
        )
        val reqWords = reqCore.split(" ").filter { it.isNotBlank() }.toSet()
        val candWords = candCore.split(" ").filter { it.isNotBlank() }.toSet()
        val artWords = cleanReqArtistNorm.split(" ").filter { it.isNotBlank() }.toSet()
        val benignTags = setOf(
            "official", "audio", "video", "music", "mv", "hd", "4k", "hq", "topic",
            "feat", "ft", "ver", "version", "original", "remastered", "single", "edit", "explicit"
        )

        // 1. Exact core title match is king; extra/missing words are heavily penalized so
        //    "Star" by CRAVITY can NEVER tie with or lose to "Wish Upon a Star" by CRAVITY!
        if (candLow == reqLow || (reqCore.isNotBlank() && candCore == reqCore)) {
            score += 320
        } else if (reqWords.isNotEmpty()) {
            val matchedWords = reqWords.intersect(candWords).size
            val missingWords = (reqWords - candWords).size
            val extraWords = candWords.count { w ->
                w !in reqWords && w !in artWords && w !in benignTags && !w.all { it.isDigit() }
            }
            val recall = matchedWords.toFloat() / reqWords.size.toFloat()
            val precision = if (candWords.isEmpty()) 0f else matchedWords.toFloat() / (matchedWords + extraWords).coerceAtLeast(1).toFloat()
            val f1 = if (recall + precision > 0f) (2f * recall * precision) / (recall + precision) else 0f
            score += (f1 * 180f).toInt()
            score -= missingWords * 85
            val extraWeight = if (reqWords.size <= 2) 115 else 65
            score -= extraWords * extraWeight
            if (reqWords.size <= 2 && extraWords >= 2) {
                score -= 180
            }
        }

        // 2. Hard penalty for unrequested variants (especially language swaps like English Version!)
        val unwanted = candVars - reqVars
        if (unwanted.isNotEmpty()) {
            val langPenalty = unwanted.intersect(languageVariantKeys).size * 280
            val otherPenalty = (unwanted - languageVariantKeys).size * 165
            score -= (langPenalty + otherPenalty)
        }

        // 3. Strong reward for matching explicitly requested qualifiers (e.g. Poland, Eurovision, Acoustic)
        val matchedVars = reqVars.intersect(candVars)
        score += 105 * matchedVars.size
        val missingVars = reqVars - candVars
        score -= 55 * missingVars.size

        // 4. Preserve parenthetical edition words (e.g. "poland", "2019", "eurovision")
        val reqParenWords = parenContentRx.findAll(reqLow)
            .flatMap { it.groupValues[1].split(Regex("""[^\p{L}\d]+""")).asSequence() }
            .filter { it.length >= 3 }
            .toSet()
        for (w in reqParenWords) {
            if (candLow.contains(w)) score += 38
        }

        // 5. Prefer official Topic / audio over unofficial MVs
        val artistLow = candidate.artist.lowercase(Locale.US)
        if (artistLow.endsWith("- topic")) score += 45
        if (!candidate.isVideo) score += 35
        if (looksLikeMusicVideoTitle(candidate.title) && !looksLikeMusicVideoTitle(requestedTitle)) {
            score -= 40
        }

        // 6. Artist sanity check
        val cleanReqArtist = requestedArtist
            .replace(Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE), "")
            .lowercase(Locale.US)
            .trim()
        if (cleanReqArtist.length >= 2 && artistLow.contains(cleanReqArtist)) {
            score += 32
        }

        return score
    }

    fun pickBestVersionMatch(
        requestedTitle: String,
        requestedArtist: String,
        candidates: List<YtMusicItem>
    ): YtMusicItem? {
        if (candidates.isEmpty()) return null
        val compatible = candidates.filter { isVersionCompatible(requestedTitle, it.title) }
        val pool = compatible.ifEmpty { candidates }
        return pool.maxByOrNull { scoreCandidate(requestedTitle, requestedArtist, it) }
    }
}
