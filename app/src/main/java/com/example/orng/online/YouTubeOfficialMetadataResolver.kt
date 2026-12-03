package com.example.orng.online

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class OfficialTrackMetadata(
    val title: String,
    val artist: String,
    val album: String,
    val artworkUrl: String,
    val releaseYear: String = "",
    val genre: String = "",
    val isOfficialMatch: Boolean = false
)

/**
 * Resolves raw YouTube video titles & 16:9 thumbnails into official square album artwork
 * (1000x1000) and clean studio metadata (Title, Artist, Album, Year, Genre).
 */
object YouTubeOfficialMetadataResolver {

    private val cache = ConcurrentHashMap<String, OfficialTrackMetadata>()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .callTimeout(7, TimeUnit.SECONDS)
            .connectionPool(ConnectionPool(6, 5, TimeUnit.MINUTES))
            .build()
    }

    private val noiseTagRegex = Regex(
        """(?i)[\(\[\{]\s*(?:official\s*(?:music\s*)?(?:video|audio|lyric(?:s)?\s*video|visualizer|mv|m/v|performance|live|hd|4k|8k)|lyric(?:s)?|audio\s*only|music\s*video|m/v|mv|hq|hd|4k|visualizer|color\s*coded(?:\s*lyrics)?|eng\s*sub|full\s*ver\.?|topic)\s*[\)\]\}]"""
    )
    private val trailingNoiseRegex = Regex(
        """(?i)\s*(?:\||//|—|–|-)\s*(?:official\s*(?:music\s*)?(?:video|audio|mv|m/v|lyric(?:s)?)|lyric(?:s)?|hd|4k).*$"""
    )

    fun cleanYouTubeTitleAndArtist(rawTitle: String, rawChannel: String): Pair<String, String> {
        val cleanedChannel = rawChannel
            .trim()
            .removeSuffix(" - Topic")
            .removeSuffix("VEVO")
            .removeSuffix("Official")
            .trim()

        var title = rawTitle
            .replace(noiseTagRegex, " ")
            .replace(trailingNoiseRegex, "")
            .replace(Regex("\\s+"), " ")
            .trim()

        // Split "Artist - Song Title" format if present in the YouTube title
        val dashSplit = Regex("""\s+[-–—]\s+""").split(title, limit = 2)
        return if (dashSplit.size == 2 && dashSplit[0].length in 2..45 && dashSplit[1].length >= 2) {
            val parsedArtist = dashSplit[0].trim()
            val parsedTitle = dashSplit[1].trim()
            parsedTitle to parsedArtist
        } else {
            title.ifBlank { rawTitle.trim() } to cleanedChannel.ifBlank { "YouTube Music" }
        }
    }

    suspend fun resolve(
        videoId: String,
        rawTitle: String,
        rawChannel: String,
        fallbackThumbnailUrl: String
    ): OfficialTrackMetadata = withContext(Dispatchers.IO) {
        val cacheKey = videoId.ifBlank { "${rawTitle.lowercase(Locale.US)}|${rawChannel.lowercase(Locale.US)}" }
        cache[cacheKey]?.let { return@withContext it }

        val (cleanTitle, cleanArtist) = cleanYouTubeTitleAndArtist(rawTitle, rawChannel)
        val query = "$cleanArtist $cleanTitle".trim()

        val resolved = fetchFromItunes(query, cleanTitle, cleanArtist)
            ?: fetchFromDeezer(query, cleanTitle, cleanArtist)
            ?: OfficialTrackMetadata(
                title = cleanTitle,
                artist = cleanArtist,
                album = "YouTube Music",
                artworkUrl = fallbackThumbnailUrl,
                isOfficialMatch = false
            )

        cache[cacheKey] = resolved
        resolved
    }

    private fun fetchFromItunes(
        query: String,
        expectedTitle: String,
        expectedArtist: String
    ): OfficialTrackMetadata? = runCatching {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://itunes.apple.com/search?term=$encoded&media=music&entity=song&limit=5"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "BOUNZE/2.6 (Android)")
            .get()
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching null
            val body = resp.body?.string().orEmpty()
            if (body.isBlank()) return@runCatching null
            val results = JSONObject(body).optJSONArray("results") ?: return@runCatching null
            if (results.length() == 0) return@runCatching null

            var bestObj: JSONObject? = null
            var bestScore = -1

            for (i in 0 until results.length()) {
                val obj = results.optJSONObject(i) ?: continue
                val tName = obj.optString("trackName")
                val aName = obj.optString("artistName")
                val score = matchScore(tName, aName, expectedTitle, expectedArtist)
                if (score > bestScore) {
                    bestScore = score
                    bestObj = obj
                }
            }

            val chosen = bestObj ?: results.optJSONObject(0) ?: return@runCatching null
            val art100 = chosen.optString("artworkUrl100")
            val artHighRes = art100
                .replace("100x100bb", "1000x1000bb")
                .replace("100x100-", "1000x1000-")
            if (artHighRes.isBlank()) return@runCatching null

            OfficialTrackMetadata(
                title = chosen.optString("trackName").ifBlank { expectedTitle },
                artist = chosen.optString("artistName").ifBlank { expectedArtist },
                album = chosen.optString("collectionName").ifBlank { "Single" },
                artworkUrl = artHighRes,
                releaseYear = chosen.optString("releaseDate").take(4),
                genre = chosen.optString("primaryGenreName"),
                isOfficialMatch = true
            )
        }
    }.getOrNull()

    private fun fetchFromDeezer(
        query: String,
        expectedTitle: String,
        expectedArtist: String
    ): OfficialTrackMetadata? = runCatching {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://api.deezer.com/search?q=$encoded&limit=5"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "BOUNZE/2.6 (Android)")
            .get()
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching null
            val body = resp.body?.string().orEmpty()
            if (body.isBlank()) return@runCatching null
            val data = JSONObject(body).optJSONArray("data") ?: return@runCatching null
            if (data.length() == 0) return@runCatching null

            val chosen = data.optJSONObject(0) ?: return@runCatching null
            val albumObj = chosen.optJSONObject("album")
            val artistObj = chosen.optJSONObject("artist")
            val cover = albumObj?.optString("cover_xl")?.takeIf { it.isNotBlank() }
                ?: albumObj?.optString("cover_big").orEmpty()
            if (cover.isBlank()) return@runCatching null

            OfficialTrackMetadata(
                title = chosen.optString("title").ifBlank { expectedTitle },
                artist = artistObj?.optString("name").orEmpty().ifBlank { expectedArtist },
                album = albumObj?.optString("title").orEmpty().ifBlank { "Single" },
                artworkUrl = cover,
                isOfficialMatch = true
            )
        }
    }.getOrNull()

    private fun matchScore(
        candidateTitle: String,
        candidateArtist: String,
        expectedTitle: String,
        expectedArtist: String
    ): Int {
        val ct = candidateTitle.lowercase(Locale.US)
        val ca = candidateArtist.lowercase(Locale.US)
        val et = expectedTitle.lowercase(Locale.US)
        val ea = expectedArtist.lowercase(Locale.US)
        var score = 0
        if (ct == et) score += 10
        else if (ct.contains(et) || et.contains(ct)) score += 6
        if (ca == ea) score += 8
        else if (ca.contains(ea) || ea.contains(ca)) score += 4
        return score
    }
}
