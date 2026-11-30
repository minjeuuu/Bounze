package com.example.orng.online

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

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

data class StreamHealthProbeResult(
    val streamUrl: String,
    val isReachable: Boolean,
    val latencyMs: Long,
    val httpCode: Int,
    val contentType: String,
    val icyBitrateKbps: Int = 0,
    val icyStationName: String = ""
)

data class IcyNowPlayingInfo(
    val rawStreamTitle: String,
    val artist: String,
    val title: String,
    val stationName: String = "",
    val bitrateKbps: Int = 0,
    val fetchedAtMs: Long = System.currentTimeMillis()
)

data class RadioGenrePack(
    val tag: String,
    val label: String,
    val badge: String,
    val accentHex: Long
)

/**
 * Online metadata enrichment, live ICY stream metadata reader, latency prober,
 * and global live radio client running on Dispatchers.IO.
 * Combines Radio Browser live stations with 30+ curated global streams and
 * gracefully falls back when offline or rate-limited.
 */
object BounzeOnlineService {

    private const val BOUNZE_UA = "BounzeAudioStudio/2.5 (Android; NativeExo; contact@bounze.app)"

    private val artworkCache = ConcurrentHashMap<String, List<OnlineMetadataMatch>>()
    private val creditsCache = ConcurrentHashMap<String, TrackCreditsInfo>()
    private val artistBioCache = ConcurrentHashMap<String, ArtistBioInfo>()

    val radioGenrePacks: List<RadioGenrePack> = listOf(
        RadioGenrePack("all", "Global All", "WORLD", 0xFFCCFF00),
        RadioGenrePack("lofi", "Lo-Fi & Chill", "STUDY", 0xFF7CD4FF),
        RadioGenrePack("synthwave", "Synthwave", "NEON", 0xFFFF9DE2),
        RadioGenrePack("electronic", "Electronic", "CLUB", 0xFF4BE3B0),
        RadioGenrePack("jazz", "Jazz Lounge", "VINYL", 0xFFFFD84D),
        RadioGenrePack("ambient", "Ambient Space", "DRIFT", 0xFFC7B8FF),
        RadioGenrePack("pop", "Pop & Hits", "TOP", 0xFFFF9F68),
        RadioGenrePack("kpop", "K-Pop & Asian", "SEOUL", 0xFFFDA4AF),
        RadioGenrePack("citypop", "City Pop & J-Pop", "TOKYO", 0xFFFFE548),
        RadioGenrePack("rock", "Indie & Rock", "STAGE", 0xFFFF6B57),
        RadioGenrePack("hiphop", "Hip-Hop & R&B", "BEATS", 0xFFA8F5D4),
        RadioGenrePack("classical", "Classical & Score", "ORCH", 0xFFE0E7FF)
    )

    private val curatedGlobalStations: List<OnlineRadioStation> = listOf(
        // Lo-Fi & Chill
        OnlineRadioStation("rg_somafm_groovesalad", "SomaFM · Groove Salad", "https://ice1.somafm.com/groovesalad-128-mp3", "lofi", "US", 128, null),
        OnlineRadioStation("rg_somafm_groovesalad_classic", "SomaFM · Groove Salad Classic", "https://ice1.somafm.com/gsclassic-128-mp3", "lofi", "US", 128, null),
        OnlineRadioStation("rg_somafm_fluid", "SomaFM · Fluid Chillhop", "https://ice1.somafm.com/fluid-128-mp3", "lofi", "US", 128, null),
        OnlineRadioStation("rg_somafm_lush", "SomaFM · Lush Dream Vocals", "https://ice1.somafm.com/lush-128-mp3", "lofi", "US", 128, null),
        OnlineRadioStation("rg_somafm_vaporwaves", "SomaFM · Vaporwaves", "https://ice1.somafm.com/vaporwaves-128-mp3", "lofi", "US", 128, null),

        // Ambient & Space
        OnlineRadioStation("rg_somafm_dronezone", "SomaFM · Drone Zone", "https://ice1.somafm.com/dronezone-128-mp3", "ambient", "US", 128, null),
        OnlineRadioStation("rg_somafm_deepspace", "SomaFM · Deep Space One", "https://ice1.somafm.com/deepspaceone-128-mp3", "ambient", "US", 128, null),
        OnlineRadioStation("rg_somafm_spacestation", "SomaFM · Space Station Soma", "https://ice1.somafm.com/spacestation-128-mp3", "ambient", "US", 128, null),
        OnlineRadioStation("rg_somafm_synphaera", "SomaFM · Synphaera Ambient", "https://ice1.somafm.com/synphaera-128-mp3", "ambient", "US", 128, null),

        // Synthwave & Retro
        OnlineRadioStation("rg_somafm_defcon", "SomaFM · DEF CON Radio", "https://ice1.somafm.com/defcon-128-mp3", "synthwave", "US", 128, null),
        OnlineRadioStation("rg_nightride_fm", "Nightride FM · Synthwave", "https://stream.nightride.fm/nightride.m4a", "synthwave", "EU", 192, null),
        OnlineRadioStation("rg_nightride_chillsynth", "Nightride FM · Chillsynth", "https://stream.nightride.fm/chillsynth.m4a", "synthwave", "EU", 192, null),
        OnlineRadioStation("rg_nightride_datawave", "Nightride FM · Datawave", "https://stream.nightride.fm/datawave.m4a", "synthwave", "EU", 192, null),

        // Electronic & Club
        OnlineRadioStation("rg_nts_1", "NTS Radio · Channel 1 London", "https://stream-relay-geo.ntslive.net/stream", "electronic", "GB", 128, null),
        OnlineRadioStation("rg_dublab_la", "Dublab · Los Angeles", "https://dublab.out.airtime.pro/dublab_a", "electronic", "US", 128, null),
        OnlineRadioStation("rg_somafm_beatblender", "SomaFM · Beat Blender", "https://ice1.somafm.com/beatblender-128-mp3", "electronic", "US", 128, null),
        OnlineRadioStation("rg_somafm_cliqhop", "SomaFM · Cliqhop IDM", "https://ice1.somafm.com/cliqhop-128-mp3", "electronic", "US", 128, null),
        OnlineRadioStation("rg_somafm_subpop", "SomaFM · Underground 80s", "https://ice1.somafm.com/u80s-128-mp3", "electronic", "US", 128, null),
        OnlineRadioStation("rg_fip_electro", "FIP Electro · Paris", "https://icecast.radiofrance.fr/fipelectro-midfi.mp3", "electronic", "FR", 128, null),

        // Jazz & Lounge
        OnlineRadioStation("rg_somafm_sonicuniverse", "SomaFM · Sonic Universe", "https://ice1.somafm.com/sonicuniverse-128-mp3", "jazz", "US", 128, null),
        OnlineRadioStation("rg_somafm_secretagent", "SomaFM · Secret Agent Lounge", "https://ice1.somafm.com/secretagent-128-mp3", "jazz", "US", 128, null),
        OnlineRadioStation("rg_somafm_illstreet", "SomaFM · Illinois Street Lounge", "https://ice1.somafm.com/illstreet-128-mp3", "jazz", "US", 128, null),
        OnlineRadioStation("rg_fip_jazz", "FIP Jazz · Paris", "https://icecast.radiofrance.fr/fipjazz-midfi.mp3", "jazz", "FR", 128, null),

        // Indie, Pop & Rock
        OnlineRadioStation("rg_kexp_seattle", "KEXP 90.3 FM Seattle", "https://kexp-mp3-128.streamguys1.com/kexp128.mp3", "rock", "US", 128, null),
        OnlineRadioStation("rg_somafm_indiepop", "SomaFM · Indie Pop Rocks!", "https://ice1.somafm.com/indiepop-128-mp3", "pop", "US", 128, null),
        OnlineRadioStation("rg_somafm_poptron", "SomaFM · PopTron Electropop", "https://ice1.somafm.com/poptron-128-mp3", "pop", "US", 128, null),
        OnlineRadioStation("rg_somafm_bootliquor", "SomaFM · Boot Liquor", "https://ice1.somafm.com/bootliquor-128-mp3", "rock", "US", 128, null),
        OnlineRadioStation("rg_fip_pop", "FIP Pop · Paris", "https://icecast.radiofrance.fr/fippop-midfi.mp3", "pop", "FR", 128, null),

        // Hip-Hop, Groove & Soul
        OnlineRadioStation("rg_nts_2", "NTS Radio · Channel 2 London", "https://stream-relay-geo.ntslive.net/stream2", "hiphop", "GB", 128, null),
        OnlineRadioStation("rg_fip_groove", "FIP Groove · Paris", "https://icecast.radiofrance.fr/fipgroove-midfi.mp3", "hiphop", "FR", 128, null),
        OnlineRadioStation("rg_somafm_seveninch", "SomaFM · Seven Inch Soul", "https://ice1.somafm.com/7soul-128-mp3", "hiphop", "US", 128, null),

        // City Pop / Asian / Classical
        OnlineRadioStation("rg_asia_dream_jpop", "Asia DREAM · J-Pop Sakura", "https://igor.torontocast.com:1710/;", "citypop", "JP", 128, null),
        OnlineRadioStation("rg_big_b_kpop", "Big B Radio · K-Pop Station", "https://antares.dribbcast.com/proxy/kpop?mp=/s", "kpop", "KR", 128, null),
        OnlineRadioStation("rg_france_musique", "France Musique · Classique", "https://icecast.radiofrance.fr/francemusiqueclassiqueeasy-midfi.mp3", "classical", "FR", 128, null)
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

        val cacheKey = rawTerm.lowercase()
        artworkCache[cacheKey]?.let { return@withContext it }

        val parsed = runCatching {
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

        if (parsed.isNotEmpty()) {
            artworkCache[cacheKey] = parsed
        }
        parsed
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
                cleanTag == "radio-garden" || cleanTag == "radiogarden" || cleanTag == "global" || cleanTag == "all" || cleanTag.isBlank() -> true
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
                val url = when {
                    query.isNotBlank() -> {
                        val q = URLEncoder.encode(query.trim(), "UTF-8")
                        "$host/json/stations/search?name=$q&limit=24&hidebroken=true&order=clickcount&reverse=true"
                    }
                    cleanTag == "all" || cleanTag == "global" || cleanTag.isBlank() -> {
                        "$host/json/stations/topclick/24"
                    }
                    else -> {
                        val t = URLEncoder.encode(cleanTag, "UTF-8")
                        "$host/json/stations/bytag/$t?limit=24&hidebroken=true&order=clickcount&reverse=true"
                    }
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
                                genre = o.optString("tags").split(',').firstOrNull()?.trim().orEmpty().ifBlank { cleanTag.ifBlank { "radio" } },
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

    /**
     * Measures real connection latency, HTTP status, content type, and ICY headers
     * for any live audio/video stream URL before or during native ExoPlayer playback.
     */
    suspend fun probeStreamHealth(streamUrl: String): StreamHealthProbeResult = withContext(Dispatchers.IO) {
        val startMs = System.currentTimeMillis()
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(streamUrl).openConnection() as? HttpURLConnection)
                ?: return@withContext StreamHealthProbeResult(streamUrl, false, 0L, -1, "")
            conn.requestMethod = "GET"
            conn.instanceFollowRedirects = true
            conn.connectTimeout = 4500
            conn.readTimeout = 4500
            conn.setRequestProperty("User-Agent", BOUNZE_UA)
            conn.setRequestProperty("Icy-MetaData", "1")
            conn.setRequestProperty("Range", "bytes=0-1")
            val code = conn.responseCode
            val latency = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            val contentType = conn.contentType.orEmpty()
            val icyBr = conn.getHeaderField("icy-br")?.toIntOrNull() ?: 0
            val icyName = conn.getHeaderField("icy-name").orEmpty()
            StreamHealthProbeResult(
                streamUrl = streamUrl,
                isReachable = code in 200..399,
                latencyMs = latency,
                httpCode = code,
                contentType = contentType,
                icyBitrateKbps = icyBr,
                icyStationName = icyName
            )
        } catch (_: Throwable) {
            StreamHealthProbeResult(
                streamUrl = streamUrl,
                isReachable = false,
                latencyMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L),
                httpCode = -1,
                contentType = ""
            )
        } finally {
            conn?.disconnect()
        }
    }

    /**
     * Reads Shoutcast/Icecast inline ICY metadata (`StreamTitle='Artist - Song';`)
     * directly from a live radio stream so Bounze displays what's currently airing in real time.
     */
    suspend fun fetchIcyNowPlaying(streamUrl: String): IcyNowPlayingInfo? = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(streamUrl).openConnection() as? HttpURLConnection) ?: return@withContext null
            conn.requestMethod = "GET"
            conn.instanceFollowRedirects = true
            conn.connectTimeout = 4000
            conn.readTimeout = 4500
            conn.setRequestProperty("User-Agent", BOUNZE_UA)
            conn.setRequestProperty("Icy-MetaData", "1")
            conn.setRequestProperty("Connection", "close")

            if (conn.responseCode !in 200..299) return@withContext null
            val metaInt = conn.getHeaderField("icy-metaint")?.toIntOrNull() ?: return@withContext null
            if (metaInt <= 0 || metaInt > 131_072) return@withContext null

            val stationName = conn.getHeaderField("icy-name").orEmpty().trim()
            val bitrate = conn.getHeaderField("icy-br")?.toIntOrNull() ?: 0

            BufferedInputStream(conn.inputStream).use { input ->
                var remaining = metaInt
                val skipBuf = ByteArray(4096)
                while (remaining > 0) {
                    val read = input.read(skipBuf, 0, minOf(skipBuf.size, remaining))
                    if (read <= 0) return@withContext null
                    remaining -= read
                }
                val lengthByte = input.read()
                if (lengthByte <= 0) return@withContext null
                val metaLen = lengthByte * 16
                val metaBytes = ByteArray(metaLen)
                var offset = 0
                while (offset < metaLen) {
                    val read = input.read(metaBytes, offset, metaLen - offset)
                    if (read <= 0) break
                    offset += read
                }
                val metaStr = String(metaBytes, 0, offset, Charsets.UTF_8)
                val match = Regex("StreamTitle='(.*?)';").find(metaStr)
                val rawTitle = match?.groupValues?.getOrNull(1)?.trim().orEmpty()
                if (rawTitle.isBlank()) return@withContext null

                val parts = rawTitle.split(" - ", limit = 2)
                val artist = if (parts.size == 2) parts[0].trim() else stationName.ifBlank { "Live Broadcast" }
                val title = if (parts.size == 2) parts[1].trim() else rawTitle

                IcyNowPlayingInfo(
                    rawStreamTitle = rawTitle,
                    artist = artist,
                    title = title,
                    stationName = stationName,
                    bitrateKbps = bitrate
                )
            }
        } catch (_: Throwable) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun httpGet(endpoint: String): String? {
        val conn = (URL(endpoint).openConnection() as? HttpURLConnection) ?: return null
        return try {
            conn.requestMethod = "GET"
            conn.connectTimeout = 5000
            conn.readTimeout = 6000
            conn.setRequestProperty("User-Agent", BOUNZE_UA)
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
        val cacheKey = "${cleanArtist.lowercase()}|${cleanTitle.lowercase()}"
        creditsCache[cacheKey]?.let { return@withContext it }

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

        val result = TrackCreditsInfo(
            albumArtist = albumArtist,
            composer = composer,
            producer = producer,
            distributor = distributor,
            isrc = isrc,
            discNumber = discNumber,
            releaseDate = releaseDate,
            copyright = copyright
        )
        creditsCache[cacheKey] = result
        result
    }

    suspend fun fetchArtistBio(artist: String): ArtistBioInfo? = withContext(Dispatchers.IO) {
        val clean = artist.split("·", "•", ",", "&", "feat.", "ft.").firstOrNull()?.trim().orEmpty()
        if (clean.isBlank() || clean.equals("Unknown Artist", ignoreCase = true) || clean.equals("YouTube Music", ignoreCase = true)) {
            return@withContext null
        }
        val cacheKey = clean.lowercase()
        artistBioCache[cacheKey]?.let { return@withContext it }

        val bio = runCatching {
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

        if (bio != null) {
            artistBioCache[cacheKey] = bio
        }
        bio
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
