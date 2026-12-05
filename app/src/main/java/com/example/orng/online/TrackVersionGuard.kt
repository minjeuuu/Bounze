package com.example.orng.online

import java.util.Locale

/**
 * Prevents audio/album track resolution from swapping the user's chosen
 * language or release version (e.g. Polish/Eurovision -> English Version,
 * Original -> Acoustic/Remix/Live/Instrumental/Sped Up).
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

    private val variantTokens: List<Pair<String, Regex>> = listOf(
        "english" to Regex("""\b(?:english|eng\.?\s*ver(?:sion)?)\b""", RegexOption.IGNORE_CASE),
        "polish" to Regex("""\b(?:polish|polska|polski|poland)\b""", RegexOption.IGNORE_CASE),
        "spanish" to Regex("""\b(?:spanish|español|espanol|spanglish)\b""", RegexOption.IGNORE_CASE),
        "korean" to Regex("""\b(?:korean|kor\.?\s*ver(?:sion)?)\b""", RegexOption.IGNORE_CASE),
        "japanese" to Regex("""\b(?:japanese|jpn\.?\s*ver(?:sion)?)\b""", RegexOption.IGNORE_CASE),
        "chinese" to Regex("""\b(?:chinese|mandarin|cantonese)\b""", RegexOption.IGNORE_CASE),
        "french" to Regex("""\b(?:french|français|francais)\b""", RegexOption.IGNORE_CASE),
        "italian" to Regex("""\b(?:italian|italiano)\b""", RegexOption.IGNORE_CASE),
        "german" to Regex("""\b(?:german|deutsch)\b""", RegexOption.IGNORE_CASE),
        "tagalog" to Regex("""\b(?:tagalog|filipino)\b""", RegexOption.IGNORE_CASE),
        "eurovision" to Regex("""\b(?:junior\s+eurovision|eurovision|jesc|esc)\b""", RegexOption.IGNORE_CASE),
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

    fun isVersionCompatible(requestedTitle: String, candidateTitle: String): Boolean {
        val reqVars = extractVariants(requestedTitle)
        val candVars = extractVariants(candidateTitle)
        // Reject unrequested language/remix/acoustic/live/instrumental swaps
        val unwanted = candVars - reqVars
        if (unwanted.isNotEmpty()) return false
        // If user explicitly asked for a language/edition, prefer it
        val strictReq = reqVars.intersect(
            setOf("english", "spanish", "korean", "japanese", "chinese", "french", "acoustic", "instrumental", "remix", "sped_up", "slowed")
        )
        if (strictReq.isNotEmpty() && !candVars.containsAll(strictReq)) return false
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

        // 1. Exact title match is king
        if (candLow == reqLow) score += 220

        // 2. Hard penalty for unrequested variants (e.g. English Version when not requested)
        val unwanted = candVars - reqVars
        if (unwanted.isNotEmpty()) {
            score -= 160 * unwanted.size
        }

        // 3. Strong reward for matching explicitly requested qualifiers
        val matchedVars = reqVars.intersect(candVars)
        score += 90 * matchedVars.size
        val missingVars = reqVars - candVars
        score -= 55 * missingVars.size

        // 4. Preserve parenthetical edition words (e.g. "poland", "2019", "eurovision")
        val reqParenWords = parenContentRx.findAll(reqLow)
            .flatMap { it.groupValues[1].split(Regex("""[^\p{L}\d]+""")).asSequence() }
            .filter { it.length >= 3 }
            .toSet()
        for (w in reqParenWords) {
            if (candLow.contains(w)) score += 35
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
            score += 30
        }

        return score
    }

    fun pickBestVersionMatch(
        requestedTitle: String,
        requestedArtist: String,
        candidates: List<YtMusicItem>
    ): YtMusicItem? {
        if (candidates.isEmpty()) return null
        return candidates.maxByOrNull { scoreCandidate(requestedTitle, requestedArtist, it) }
    }
}
