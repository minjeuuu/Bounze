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
 * Online metadata enrichment & global live radio client running on Dispatchers.IO.
 * Combines Radio Browser live stations with curated Radio Garden / SomaFM / global streams
 * and gracefully falls back when offline or rate-limited.
 */
object BounzeOnlineService {

    private val curatedGlobalStations: List<OnlineRadioStation> = listOf(
        OnlineRadioStation("rg_somafm_groovesalad", "SomaFM · Groove Salad (Radio Garden)", "https://ice1.somafm.com/groovesalad-128-mp3", "lofi", "US", 128, null),
        OnlineRadioStation("rg_somafm_dronezone", "SomaFM · Drone Zone (Radio Garden)", "https://ice1.somafm.com/dronezone-128-mp3", "ambient", "US", 128, null),
        OnlineRadioStation("rg_somafm_defcon", "SomaFM · DEF CON Radio (Radio Garden)", "https://ice1.somafm.com/defcon-128-mp3", "synthwave", "US", 128, null),
        OnlineRadioStation("rg_somafm_fluid", "SomaFM · Fluid Chill (Radio Garden)", "https://ice1.somafm.com/fluid-128-mp3", "lofi", "US", 128, null),
        OnlineRadioStation("rg_somafm_sonicuniverse", "SomaFM · Sonic Universe (Radio Garden)", "https://ice1.somafm.com/sonicuniverse-128-mp3", "jazz", "US", 128, null),
        OnlineRadioStation("rg_somafm_bootliquor", "SomaFM · Boot Liquor (Radio Garden)", "https://ice1.somafm.com/bootliquor-128-mp3", "rock", "US", 128, null),
        OnlineRadioStation("rg_somafm_secretagent", "SomaFM · Secret Agent (Radio Garden)", "https://ice1.somafm.com/secretagent-128-mp3", "jazz", "US", 128, null),
        OnlineRadioStation("rg_somafm_subpop", "SomaFM · Underground 80s (Radio Garden)", "https://ice1.somafm.com/u80s-128-mp3", "electronic", "US", 128, null),
        OnlineRadioStation("rg_kexp_seattle", "KEXP 90.3 FM Seattle (Radio Garden)", "https://kexp-mp3-128.streamguys1.com/kexp128.mp3", "rock", "US", 128, null),
        OnlineRadioStation("rg_nts_1", "NTS Radio · Channel 1 London (Radio Garden)", "https://stream-relay-geo.ntslive.net/stream", "electronic", "GB", 128, null),
        OnlineRadioStation("rg_nts_2", "NTS Radio · Channel 2 London (Radio Garden)", "https://stream-relay-geo.ntslive.net/stream2", "hiphop", "GB", 128, null),
        OnlineRadioStation("rg_dublab_la", "Dublab · Los Angeles (Radio Garden)", "https://dublab.out.airtime.pro/dublab_a", "electronic", "US", 128, null)
    )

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
        val cleanTag = tag.trim().lowercase()
        val cleanQuery = query.trim().lowercase()

        val matchingCurated = curatedGlobalStations.filter { st ->
            when {
                cleanQuery.isNotBlank() ->
                    st.name.lowercase().contains(cleanQuery) ||
                        st.genre.lowercase().contains(cleanQuery) ||
                        st.country.lowercase().contains(cleanQuery)
                cleanTag == "radio-garden" || cleanTag == "radiogarden" || cleanTag == "global" || cleanTag == "all" -> true
                else -> st.genre.equals(cleanTag, ignoreCase = true) || st.name.lowercase().contains(cleanTag)
            }
        }

        val hosts = listOf(
            "https://de1.api.radio-browser.info",
            "https://nl1.api.radio-browser.info",
            "https://at1.api.radio-browser.info"
        )
        for (host in hosts) {
            val remote = runCatching {
                val url = if (query.isNotBlank()) {
                    val q = URLEncoder.encode(query.trim(), "UTF-8")
                    "$host/json/stations/search?name=$q&limit=18&hidebroken=true&order=clickcount&reverse=true"
                } else {
                    val t = URLEncoder.encode(cleanTag, "UTF-8")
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
                                genre = o.optString("tags").split(',').firstOrNull()?.trim().orEmpty().ifBlank { cleanTag },
                                country = o.optString("countrycode").trim().ifBlank { "INTL" },
                                bitrateKbps = o.optInt("bitrate", 128).coerceAtLeast(64),
                                faviconUrl = o.optString("favicon").trim().takeIf { it.startsWith("http") }
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())

            if (remote.isNotEmpty()) {
                return@withContext (matchingCurated + remote).distinctBy { it.streamUrl }
            }
        }

        matchingCurated.ifEmpty { curatedGlobalStations }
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
