package com.example.orng.online

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class OnlineMetadataMatch(
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val year: Int,
    val artworkUrl: String
)

data class OnlineRadioStation(
    val id: String,
    val name: String,
    val streamUrl: String,
    val genre: String,
    val country: String,
    val bitrateKbps: Int,
    val faviconUrl: String?
)

/**
 * Lightweight, zero-dependency online enrichment & global radio client running on Dispatchers.IO.
 * Gracefully returns empty results when offline without blocking the UI thread.
 */
object BounzeOnlineService {

    suspend fun searchOnlineArtworkAndTags(
        title: String,
        artist: String
    ): List<OnlineMetadataMatch> = withContext(Dispatchers.IO) {
        val rawTerm = listOf(artist, title)
            .filter { it.isNotBlank() && !it.equals("Unknown Artist", ignoreCase = true) }
            .joinToString(" ")
            .trim()
        if (rawTerm.isBlank()) return@withContext emptyList()

        runCatching {
            val encoded = URLEncoder.encode(rawTerm, "UTF-8")
            val endpoint = "https://itunes.apple.com/search?term=$encoded&media=music&entity=song&limit=6"
            val body = httpGet(endpoint) ?: return@runCatching emptyList()
            val root = JSONObject(body)
            val arr = root.optJSONArray("results") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val trackName = obj.optString("trackName").trim()
                    val artistName = obj.optString("artistName").trim()
                    val albumName = obj.optString("collectionName").trim()
                    val genre = obj.optString("primaryGenreName").trim()
                    val releaseDate = obj.optString("releaseDate")
                    val year = releaseDate.take(4).toIntOrNull() ?: 2025
                    val art100 = obj.optString("artworkUrl100").trim()
                    val art600 = if (art100.contains("100x100")) {
                        art100.replace("100x100bb", "600x600bb").replace("100x100", "600x600")
                    } else art100
                    if (trackName.isNotBlank() && art600.isNotBlank()) {
                        add(
                            OnlineMetadataMatch(
                                title = trackName,
                                artist = artistName.ifBlank { "Unknown Artist" },
                                album = albumName.ifBlank { "Single" },
                                genre = genre.ifBlank { "Electronic" },
                                year = year,
                                artworkUrl = art600
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun fetchLiveRadioStations(
        tag: String = "lofi",
        query: String = ""
    ): List<OnlineRadioStation> = withContext(Dispatchers.IO) {
        val hosts = listOf(
            "https://de1.api.radio-browser.info",
            "https://nl1.api.radio-browser.info",
            "https://at1.api.radio-browser.info"
        )
        for (host in hosts) {
            val result = runCatching {
                val url = if (query.isNotBlank()) {
                    val q = URLEncoder.encode(query.trim(), "UTF-8")
                    "$host/json/stations/search?name=$q&limit=18&hidebroken=true&order=clickcount&reverse=true"
                } else {
                    val t = URLEncoder.encode(tag.trim().lowercase(), "UTF-8")
                    "$host/json/stations/bytag/$t?limit=18&hidebroken=true&order=clickcount&reverse=true"
                }
                val body = httpGet(url) ?: return@runCatching emptyList()
                val arr = JSONArray(body)
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val resolved = o.optString("url_resolved").trim().ifBlank { o.optString("url").trim() }
                        val name = o.optString("name").trim()
                        if (name.isBlank() || (!resolved.startsWith("http://") && !resolved.startsWith("https://"))) continue
                        add(
                            OnlineRadioStation(
                                id = o.optString("stationuuid").ifBlank { "rad_$i" },
                                name = name,
                                streamUrl = resolved,
                                genre = o.optString("tags").split(',').firstOrNull()?.trim().orEmpty().ifBlank { tag },
                                country = o.optString("countrycode").trim().ifBlank { "INTL" },
                                bitrateKbps = o.optInt("bitrate", 128).coerceAtLeast(64),
                                faviconUrl = o.optString("favicon").trim().takeIf { it.startsWith("http") }
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())
            if (result.isNotEmpty()) return@withContext result
        }
        emptyList()
    }

    private fun httpGet(endpoint: String): String? {
        val conn = (URL(endpoint).openConnection() as? HttpURLConnection) ?: return null
        return try {
            conn.requestMethod = "GET"
            conn.connectTimeout = 5000
            conn.readTimeout = 6000
            conn.setRequestProperty("User-Agent", "BounzeAudioStudio/2.0 (Android; contact@bounze.app)")
            conn.setRequestProperty("Accept", "application/json")
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else null
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Fetches real music recording credits (ISRC, Composer, Producer, Record Label / Distributor,
     * Album Artist, Disc #, Release Date, Copyright) via MusicBrainz & iTunes APIs.
     */
    suspend fun fetchExtendedTrackCredits(
        title: String,
        artist: String
    ): TrackCreditsInfo = withContext(Dispatchers.IO) {
        val cleanTitle = title.replace(Regex("\\([^)]*\\)|\\[[^]]*]"), "").trim()
        val cleanArtist = artist.split("·", "•", ",").firstOrNull()?.trim().orEmpty()
        var albumArtist = cleanArtist
        var composer = ""
        var producer = ""
        var distributor = ""
        var isrc = ""
        var discNumber = "1"
        var releaseDate = ""
        var copyright = ""

        // 1. iTunes Search for copyright, disc number, release date, album artist
        runCatching {
            val term = URLEncoder.encode("$cleanArtist $cleanTitle".trim(), "UTF-8")
            val body = httpGet("https://itunes.apple.com/search?term=$term&media=music&entity=song&limit=1")
            if (body != null) {
                val arr = JSONObject(body).optJSONArray("results")
                val obj = arr?.optJSONObject(0)
                if (obj != null) {
                    albumArtist = obj.optString("collectionArtistName").ifBlank { obj.optString("artistName").ifBlank { albumArtist } }
                    val dNum = obj.optInt("discNumber", 1)
                    val dCnt = obj.optInt("discCount", 1)
                    discNumber = if (dCnt > 1) "$dNum / $dCnt" else "$dNum"
                    releaseDate = obj.optString("releaseDate").take(10)
                    val colId = obj.optLong("collectionId", 0L)
                    if (colId > 0L) {
                        val lookup = httpGet("https://itunes.apple.com/lookup?id=$colId")
                        val colObj = lookup?.let { JSONObject(it).optJSONArray("results")?.optJSONObject(0) }
                        if (colObj != null) {
                            copyright = colObj.optString("copyright").trim()
                            if (distributor.isBlank() && copyright.isNotBlank()) {
                                distributor = copyright.replace(Regex("^[℗©\\d\\s]+"), "").trim()
                            }
                        }
                    }
                }
            }
        }

        // 2. MusicBrainz Recording Lookup for ISRC, Label, Composer, Producer
        runCatching {
            val mbQuery = URLEncoder.encode("recording:\"$cleanTitle\" AND artist:\"$cleanArtist\"", "UTF-8")
            val body = httpGet("https://musicbrainz.org/ws/2/recording/?query=$mbQuery&fmt=json&limit=1")
            if (body != null) {
                val rec = JSONObject(body).optJSONArray("recordings")?.optJSONObject(0)
                if (rec != null) {
                    val isrcs = rec.optJSONArray("isrcs")
                    if (isrcs != null && isrcs.length() > 0) {
                        isrc = isrcs.optString(0).trim()
                    }
                    val recId = rec.optString("id").trim()
                    if (recId.isNotBlank()) {
                        val detailBody = httpGet("https://musicbrainz.org/ws/2/recording/$recId?inc=artist-rels+work-rels+releases+isrcs&fmt=json")
                        if (detailBody != null) {
                            val dObj = JSONObject(detailBody)
                            if (isrc.isBlank()) {
                                isrc = dObj.optJSONArray("isrcs")?.optString(0).orEmpty()
                            }
                            val rels = dObj.optJSONArray("relations")
                            val producers = mutableListOf<String>()
                            val composers = mutableListOf<String>()
                            if (rels != null) {
                                for (i in 0 until rels.length()) {
                                    val r = rels.optJSONObject(i) ?: continue
                                    val rType = r.optString("type").lowercase()
                                    val name = r.optJSONObject("artist")?.optString("name").orEmpty()
                                    if (name.isBlank()) continue
                                    when {
                                        rType.contains("producer") -> producers.add(name)
                                        rType.contains("composer") || rType.contains("writer") || rType.contains("lyricist") -> composers.add(name)
                                    }
                                }
                            }
                            if (producers.isNotEmpty()) producer = producers.distinct().joinToString(", ")
                            if (composers.isNotEmpty()) composer = composers.distinct().joinToString(", ")
                        }
                    }
                }
            }
        }

        TrackCreditsInfo(
            albumArtist = albumArtist,
            composer = composer,
            producer = producer,
            distributor = distributor,
            isrc = isrc,
            discNumber = discNumber,
            releaseDate = releaseDate,
            copyright = copyright
        )
    }

    /**
     * Fetches a crisp, real artist biography summary from Wikipedia REST API.
     */
    suspend fun fetchArtistBio(artist: String): ArtistBioInfo? = withContext(Dispatchers.IO) {
        val clean = artist.split("·", "•", ",", "&", "feat.", "ft.").firstOrNull()?.trim().orEmpty()
        if (clean.isBlank() || clean.equals("Unknown Artist", ignoreCase = true) || clean.equals("YouTube Music", ignoreCase = true)) {
            return@withContext null
        }
        runCatching {
            val encoded = URLEncoder.encode(clean.replace(' ', '_'), "UTF-8")
            val body = httpGet("https://en.wikipedia.org/api/rest_v1/page/summary/$encoded") ?: return@runCatching null
            val obj = JSONObject(body)
            val extract = obj.optString("extract").trim()
            if (extract.isBlank()) return@runCatching null
            ArtistBioInfo(
                name = obj.optString("title").ifBlank { clean },
                tagline = obj.optString("description").trim(),
                summary = extract,
                thumbnailUrl = obj.optJSONObject("thumbnail")?.optString("source")
            )
        }.getOrNull()
    }
}

data class TrackCreditsInfo(
    val albumArtist: String = "",
    val composer: String = "",
    val producer: String = "",
    val distributor: String = "",
    val isrc: String = "",
    val discNumber: String = "1",
    val releaseDate: String = "",
    val copyright: String = ""
)

data class ArtistBioInfo(
    val name: String,
    val tagline: String,
    val summary: String,
    val thumbnailUrl: String? = null
)
