package com.example.orng.online

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class OfficialAudioTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val artworkUrl: String,
    val streamUrl: String,
    val durationMs: Long,
    val genre: String = "",
    val source: String = "AUDIUS"
)

data class EnrichedTrackMetadata(
    val title: String,
    val artist: String,
    val album: String,
    val artworkUrl: String,
    val genre: String,
    val year: Int
)

object OfficialAudioPriorityService {

    private const val AUDIUS_BASE = "https://api.audius.co/v1"
    private const val APP_NAME = "BOUNZE"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    /**
     * Searches Audius Open Audio Protocol for direct playable audio tracks (no OAuth required for reads).
     */
    suspend fun searchOfficialAudio(query: String): List<OfficialAudioTrack> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext emptyList()

        val encoded = URLEncoder.encode(clean, "UTF-8")
        val url = "$AUDIUS_BASE/tracks/search?query=$encoded&app_name=$APP_NAME"
        val body = httpGet(url) ?: return@withContext emptyList()

        runCatching {
            val data = JSONObject(body).optJSONArray("data") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until data.length().coerceAtMost(20)) {
                    val item = data.optJSONObject(i) ?: continue
                    val trackId = item.optString("id").trim()
                    if (trackId.isBlank()) continue

                    val rawTitle = item.optString("title").trim()
                    val userObj = item.optJSONObject("user")
                    val artist = userObj?.optString("name")?.trim().orEmpty().ifBlank { "Independent Artist" }
                    val artworkObj = item.optJSONObject("artwork")
                    val artUrl = artworkObj?.optString("1000x1000")
                        ?.ifBlank { artworkObj.optString("480x480") }
                        ?.ifBlank { artworkObj.optString("150x150") }
                        .orEmpty()
                    val durationSec = item.optLong("duration", 180L).coerceAtLeast(1L)
                    val genre = item.optString("genre").trim()

                    // Direct Audius stream endpoint compatible with Media3 ExoPlayer
                    val directStream = "$AUDIUS_BASE/tracks/$trackId/stream?app_name=$APP_NAME"

                    add(
                        OfficialAudioTrack(
                            id = "audius_$trackId",
                            title = cleanTrackTitle(rawTitle),
                            artist = artist,
                            album = item.optString("mood").ifBlank { "Audius Official" },
                            artworkUrl = artUrl,
                            streamUrl = directStream,
                            durationMs = durationSec * 1000L,
                            genre = genre
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    /**
     * Enriches any playing track with canonical Title, Artist, Album, Genre, Year, and Hi-Res Cover Art
     * using the iTunes Search API.
     */
    suspend fun enrichMetadata(rawTitle: String, rawArtist: String): EnrichedTrackMetadata? = withContext(Dispatchers.IO) {
        val cleanTitle = cleanTrackTitle(rawTitle)
        val cleanArtist = rawArtist.replace(Regex("\\s*-\\s*Topic$", RegexOption.IGNORE_CASE), "").trim()
        val term = URLEncoder.encode("$cleanArtist $cleanTitle".trim(), "UTF-8")
        val url = "https://itunes.apple.com/search?term=$term&media=music&entity=song&limit=3"
        val body = httpGet(url) ?: return@withContext null

        runCatching {
            val results = JSONObject(body).optJSONArray("results") ?: return@runCatching null
            if (results.length() == 0) return@runCatching null
            val best = results.optJSONObject(0) ?: return@runCatching null

            val art100 = best.optString("artworkUrl100")
            val artHiRes = if (art100.isNotBlank()) art100.replace("100x100bb", "1000x1000bb") else ""
            val releaseDate = best.optString("releaseDate")
            val year = releaseDate.take(4).toIntOrNull() ?: 2026

            EnrichedTrackMetadata(
                title = best.optString("trackName").ifBlank { cleanTitle },
                artist = best.optString("artistName").ifBlank { cleanArtist },
                album = best.optString("collectionName").ifBlank { "Single" },
                artworkUrl = artHiRes,
                genre = best.optString("primaryGenreName").ifBlank { "Music" },
                year = year
            )
        }.getOrNull()
    }

    /**
     * Strips noisy suffixes like "(Official Audio)", "[Lyrics]", "(Visualizer)" so metadata & lyrics match cleanly.
     */
    fun cleanTrackTitle(raw: String): String {
        return raw
            .replace(Regex("\\s*[(\\[](?:official\\s*(?:audio|video|music\\s*video|lyric\\s*video)|lyrics?|hd|4k|hq|visualizer)[)\\]]", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s{2,}"), " ")
            .trim()
            .ifBlank { raw.trim() }
    }

    private fun httpGet(url: String): String? = runCatching {
        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "BOUNZE-Android/1.0")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            if (resp.isSuccessful) resp.body?.string() else null
        }
    }.getOrNull()
}
