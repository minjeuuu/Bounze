package com.example.orng.online

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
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

data class RadioCountryOption(
    val code: String,
    val name: String,
    val stationCount: Int = 0
)

data class IptvChannel(
    val id: String,
    val name: String,
    val streamUrl: String,
    val logoUrl: String?,
    val category: String,
    val countryCode: String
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

object BounzeOnlineService {

    private const val BOUNZE_UA = "BounzeAudioStudio/2.7 (Android; contact@bounze.app)"
    private const val CACHE_TTL_MS = 20 * 60 * 1000L

    private val artworkCache = ConcurrentHashMap<String, Pair<Long, List<OnlineMetadataMatch>>>()
    private val creditsCache = ConcurrentHashMap<String, Pair<Long, TrackCreditsInfo>>()
    private val artistBioCache = ConcurrentHashMap<String, Pair<Long, ArtistBioInfo>>()
    private val radioCache = ConcurrentHashMap<String, Pair<Long, List<OnlineRadioStation>>>()
    private val iptvCache = ConcurrentHashMap<String, Pair<Long, List<IptvChannel>>>()

    private val radioBrowserHosts = listOf(
        "https://de1.api.radio-browser.info",
        "https://nl1.api.radio-browser.info",
        "https://at1.api.radio-browser.info",
        "https://fr1.api.radio-browser.info",
        "https://fi1.api.radio-browser.info"
    )

    val radioGenrePacks: List<RadioGenrePack> = listOf(
        RadioGenrePack("all", "Global Top", "WORLD", 0xFFCCFF00),
        RadioGenrePack("lofi", "Lo-Fi & Chill", "STUDY", 0xFF7CD4FF),
        RadioGenrePack("pop", "Pop & Hits", "TOP", 0xFFFF9F68),
        RadioGenrePack("kpop", "K-Pop", "SEOUL", 0xFFFDA4AF),
        RadioGenrePack("citypop", "City Pop & J-Pop", "TOKYO", 0xFFFFE548),
        RadioGenrePack("eurovision", "Eurovision & Euro", "EURO", 0xFF8CFF9B),
        RadioGenrePack("electronic", "Electronic", "CLUB", 0xFF4BE3B0),
        RadioGenrePack("synthwave", "Synthwave", "NEON", 0xFFFF9DE2),
        RadioGenrePack("jazz", "Jazz Lounge", "VINYL", 0xFFFFD84D),
        RadioGenrePack("ambient", "Ambient", "DRIFT", 0xFFC7B8FF),
        RadioGenrePack("rock", "Indie & Rock", "STAGE", 0xFFFF6B57),
        RadioGenrePack("hiphop", "Hip-Hop & R&B", "BEATS", 0xFFA8F5D4),
        RadioGenrePack("latin", "Latin & Reggaeton", "LATIN", 0xFFFFB58A),
        RadioGenrePack("classical", "Classical", "ORCH", 0xFFE0E7FF),
        RadioGenrePack("news", "News & Talk", "LIVE", 0xFFD9F99D)
    )

    val allCountriesAndDependencies: List<RadioCountryOption> = listOf(
        RadioCountryOption("ALL", "Worldwide"),
        RadioCountryOption("AF", "Afghanistan"),
        RadioCountryOption("AL", "Albania"),
        RadioCountryOption("DZ", "Algeria"),
        RadioCountryOption("AD", "Andorra"),
        RadioCountryOption("AO", "Angola"),
        RadioCountryOption("AR", "Argentina"),
        RadioCountryOption("AM", "Armenia"),
        RadioCountryOption("AU", "Australia"),
        RadioCountryOption("AT", "Austria"),
        RadioCountryOption("AZ", "Azerbaijan"),
        RadioCountryOption("BS", "Bahamas"),
        RadioCountryOption("BH", "Bahrain"),
        RadioCountryOption("BD", "Bangladesh"),
        RadioCountryOption("BY", "Belarus"),
        RadioCountryOption("BE", "Belgium"),
        RadioCountryOption("BO", "Bolivia"),
        RadioCountryOption("BA", "Bosnia and Herzegovina"),
        RadioCountryOption("BR", "Brazil"),
        RadioCountryOption("BG", "Bulgaria"),
        RadioCountryOption("KH", "Cambodia"),
        RadioCountryOption("CA", "Canada"),
        RadioCountryOption("CL", "Chile"),
        RadioCountryOption("CN", "China"),
        RadioCountryOption("CO", "Colombia"),
        RadioCountryOption("CR", "Costa Rica"),
        RadioCountryOption("HR", "Croatia"),
        RadioCountryOption("CU", "Cuba"),
        RadioCountryOption("CY", "Cyprus"),
        RadioCountryOption("CZ", "Czechia"),
        RadioCountryOption("DK", "Denmark"),
        RadioCountryOption("DO", "Dominican Republic"),
        RadioCountryOption("EC", "Ecuador"),
        RadioCountryOption("EG", "Egypt"),
        RadioCountryOption("EE", "Estonia"),
        RadioCountryOption("FI", "Finland"),
        RadioCountryOption("FR", "France"),
        RadioCountryOption("GE", "Georgia"),
        RadioCountryOption("DE", "Germany"),
        RadioCountryOption("GH", "Ghana"),
        RadioCountryOption("GR", "Greece"),
        RadioCountryOption("HK", "Hong Kong"),
        RadioCountryOption("HU", "Hungary"),
        RadioCountryOption("IS", "Iceland"),
        RadioCountryOption("IN", "India"),
        RadioCountryOption("ID", "Indonesia"),
        RadioCountryOption("IR", "Iran"),
        RadioCountryOption("IE", "Ireland"),
        RadioCountryOption("IL", "Israel"),
        RadioCountryOption("IT", "Italy"),
        RadioCountryOption("JM", "Jamaica"),
        RadioCountryOption("JP", "Japan"),
        RadioCountryOption("KZ", "Kazakhstan"),
        RadioCountryOption("KE", "Kenya"),
        RadioCountryOption("LV", "Latvia"),
        RadioCountryOption("LT", "Lithuania"),
        RadioCountryOption("LU", "Luxembourg"),
        RadioCountryOption("MY", "Malaysia"),
        RadioCountryOption("MT", "Malta"),
        RadioCountryOption("MX", "Mexico"),
        RadioCountryOption("MD", "Moldova"),
        RadioCountryOption("MA", "Morocco"),
        RadioCountryOption("NL", "Netherlands"),
        RadioCountryOption("NZ", "New Zealand"),
        RadioCountryOption("NG", "Nigeria"),
        RadioCountryOption("MK", "North Macedonia"),
        RadioCountryOption("NO", "Norway"),
        RadioCountryOption("PK", "Pakistan"),
        RadioCountryOption("PE", "Peru"),
        RadioCountryOption("PH", "Philippines"),
        RadioCountryOption("PL", "Poland"),
        RadioCountryOption("PT", "Portugal"),
        RadioCountryOption("PR", "Puerto Rico"),
        RadioCountryOption("RO", "Romania"),
        RadioCountryOption("RU", "Russia"),
        RadioCountryOption("SA", "Saudi Arabia"),
        RadioCountryOption("RS", "Serbia"),
        RadioCountryOption("SG", "Singapore"),
        RadioCountryOption("SK", "Slovakia"),
        RadioCountryOption("SI", "Slovenia"),
        RadioCountryOption("ZA", "South Africa"),
        RadioCountryOption("KR", "South Korea"),
        RadioCountryOption("ES", "Spain"),
        RadioCountryOption("SE", "Sweden"),
        RadioCountryOption("CH", "Switzerland"),
        RadioCountryOption("TW", "Taiwan"),
        RadioCountryOption("TH", "Thailand"),
        RadioCountryOption("TR", "Turkey"),
        RadioCountryOption("UA", "Ukraine"),
        RadioCountryOption("AE", "United Arab Emirates"),
        RadioCountryOption("GB", "United Kingdom"),
        RadioCountryOption("US", "United States"),
        RadioCountryOption("UY", "Uruguay"),
        RadioCountryOption("VE", "Venezuela"),
        RadioCountryOption("VN", "Vietnam")
    )

    val featuredCountries: List<RadioCountryOption>
        get() = allCountriesAndDependencies

    val iptvCategories: List<Pair<String, String>> = listOf(
        "music" to "Music TV",
        "entertainment" to "Entertainment",
        "movies" to "Movies",
        "news" to "World News",
        "sports" to "Sports",
        "animation" to "Anime & Cartoons",
        "documentary" to "Documentary",
        "kids" to "Kids",
        "classic" to "Classic TV",
        "general" to "General"
    )

    private val curatedGlobalStations: List<OnlineRadioStation> = listOf(
        // Lo-Fi & Chill
        OnlineRadioStation("rg_somafm_groovesalad", "SomaFM · Groove Salad", "https://ice1.somafm.com/groovesalad-128-mp3", "lofi", "US", 128, null),
        OnlineRadioStation("rg_somafm_fluid", "SomaFM · Fluid Chillhop", "https://ice1.somafm.com/fluid-128-mp3", "lofi", "US", 128, null),
        OnlineRadioStation("rg_somafm_lush", "SomaFM · Lush Dream Vocals", "https://ice1.somafm.com/lush-128-mp3", "lofi", "US", 128, null),
        OnlineRadioStation("rg_somafm_vaporwaves", "SomaFM · Vaporwaves", "https://ice1.somafm.com/vaporwaves-128-mp3", "lofi", "US", 128, null),
        OnlineRadioStation("rg_somafm_beatblender", "SomaFM · Beat Blender", "https://ice1.somafm.com/beatblender-128-mp3", "lofi", "US", 128, null),
        OnlineRadioStation("rg_somafm_illstreet", "SomaFM · Illinois Street Lounge", "https://ice1.somafm.com/illstreet-128-mp3", "lofi", "US", 128, null),
        // Ambient & Focus
        OnlineRadioStation("rg_somafm_dronezone", "SomaFM · Drone Zone", "https://ice1.somafm.com/dronezone-128-mp3", "ambient", "US", 128, null),
        OnlineRadioStation("rg_somafm_deepspace", "SomaFM · Deep Space One", "https://ice1.somafm.com/deepspaceone-128-mp3", "ambient", "US", 128, null),
        OnlineRadioStation("rg_somafm_spacestation", "SomaFM · Space Station", "https://ice1.somafm.com/spacestation-128-mp3", "ambient", "US", 128, null),
        OnlineRadioStation("rg_somafm_synphaera", "SomaFM · Synphaera Ambient", "https://ice1.somafm.com/synphaera-128-mp3", "ambient", "US", 128, null),
        // Synthwave & Retro
        OnlineRadioStation("rg_nightride_fm", "Nightride FM · Synthwave", "https://stream.nightride.fm/nightride.m4a", "synthwave", "EU", 192, null),
        OnlineRadioStation("rg_nightride_chillsynth", "Nightride FM · Chillsynth", "https://stream.nightride.fm/chillsynth.m4a", "synthwave", "EU", 192, null),
        OnlineRadioStation("rg_nightride_datawave", "Nightride FM · Datawave", "https://stream.nightride.fm/datawave.m4a", "synthwave", "EU", 192, null),
        OnlineRadioStation("rg_nightride_spacesynth", "Nightride FM · Spacesynth", "https://stream.nightride.fm/spacesynth.m4a", "synthwave", "EU", 192, null),
        OnlineRadioStation("rg_nightride_horrorsynth", "Nightride FM · Dark Synth", "https://stream.nightride.fm/darksynth.m4a", "synthwave", "EU", 192, null),
        // Electronic & Club
        OnlineRadioStation("rg_nts_1", "NTS Radio · Channel 1 London", "https://stream-relay-geo.ntslive.net/stream", "electronic", "GB", 128, null),
        OnlineRadioStation("rg_nts_2", "NTS Radio · Channel 2 London", "https://stream-relay-geo.ntslive.net/stream2", "electronic", "GB", 128, null),
        OnlineRadioStation("rg_fip_electro", "FIP Electro · Paris", "https://icecast.radiofrance.fr/fipelectro-midfi.mp3", "electronic", "FR", 128, null),
        OnlineRadioStation("rg_somafm_defcon", "SomaFM · DEF CON Radio", "https://ice1.somafm.com/defcon-128-mp3", "electronic", "US", 128, null),
        OnlineRadioStation("rg_somafm_cliqhop", "SomaFM · cliqhop idm", "https://ice1.somafm.com/cliqhop-128-mp3", "electronic", "US", 128, null),
        // Jazz & Lounge
        OnlineRadioStation("rg_fip_jazz", "FIP Jazz · Paris", "https://icecast.radiofrance.fr/fipjazz-midfi.mp3", "jazz", "FR", 128, null),
        OnlineRadioStation("rg_somafm_sonicuniverse", "SomaFM · Sonic Universe Jazz", "https://ice1.somafm.com/sonicuniverse-128-mp3", "jazz", "US", 128, null),
        OnlineRadioStation("rg_fip_groove", "FIP Groove · Paris", "https://icecast.radiofrance.fr/fipgroove-midfi.mp3", "jazz", "FR", 128, null),
        OnlineRadioStation("rg_tsf_jazz", "TSF Jazz · Paris", "https://tsfjazz.ice.infomaniak.ch/tsfjazz-high.mp3", "jazz", "FR", 128, null),
        // Indie & Rock
        OnlineRadioStation("rg_kexp_seattle", "KEXP 90.3 FM Seattle", "https://kexp-mp3-128.streamguys1.com/kexp128.mp3", "rock", "US", 128, null),
        OnlineRadioStation("rg_somafm_indiepop", "SomaFM · Indie Pop Rocks!", "https://ice1.somafm.com/indiepop-128-mp3", "rock", "US", 128, null),
        OnlineRadioStation("rg_fip_rock", "FIP Rock · Paris", "https://icecast.radiofrance.fr/fiprock-midfi.mp3", "rock", "FR", 128, null),
        OnlineRadioStation("rg_somafm_bagel", "SomaFM · BAGeL Radio", "https://ice1.somafm.com/bagel-128-mp3", "rock", "US", 128, null),
        // Pop & Eurovision
        OnlineRadioStation("rg_fip_pop", "FIP Pop · Paris", "https://icecast.radiofrance.fr/fippop-midfi.mp3", "pop", "FR", 128, null),
        OnlineRadioStation("rg_fip_main", "FIP · Radio France", "https://icecast.radiofrance.fr/fip-midfi.mp3", "pop", "FR", 128, null),
        OnlineRadioStation("rg_eurovision_radio", "ESC Radio · Eurovision 24/7", "https://listen.escradio.com/escradio", "eurovision", "DE", 128, null),
        OnlineRadioStation("rg_fip_nouveautes", "FIP Nouveautés · New Hits", "https://icecast.radiofrance.fr/fipnouveautes-midfi.mp3", "pop", "FR", 128, null),
        // K-Pop & J-Pop / City Pop
        OnlineRadioStation("rg_asia_dream_jpop", "Asia DREAM · J-Pop Sakura", "https://igor.torontocast.com:1710/;", "citypop", "JP", 128, null),
        OnlineRadioStation("rg_big_b_kpop", "Big B Radio · K-Pop Station", "https://antares.dribbcast.com/proxy/kpop?mp=/s", "kpop", "KR", 128, null),
        OnlineRadioStation("rg_big_b_jpop", "Big B Radio · J-Pop Station", "https://antares.dribbcast.com/proxy/jpop?mp=/s", "citypop", "JP", 128, null),
        OnlineRadioStation("rg_big_b_cpop", "Big B Radio · C-Pop Station", "https://antares.dribbcast.com/proxy/cpop?mp=/s", "kpop", "TW", 128, null),
        // Hip-Hop & R&B
        OnlineRadioStation("rg_fip_hiphop", "FIP Hip-Hop · Paris", "https://icecast.radiofrance.fr/fiphiphop-midfi.mp3", "hiphop", "FR", 128, null),
        OnlineRadioStation("rg_somafm_seventies", "SomaFM · Left Coast 70s", "https://ice1.somafm.com/seventies-128-mp3", "hiphop", "US", 128, null),
        // Latin & World
        OnlineRadioStation("rg_fip_world", "FIP World · Paris", "https://icecast.radiofrance.fr/fipworld-midfi.mp3", "latin", "FR", 128, null),
        OnlineRadioStation("rg_fip_reggae", "FIP Reggae · Paris", "https://icecast.radiofrance.fr/fipreggae-midfi.mp3", "latin", "FR", 128, null),
        // Classical
        OnlineRadioStation("rg_france_musique", "France Musique · Classique", "https://icecast.radiofrance.fr/francemusiqueclassiqueeasy-midfi.mp3", "classical", "FR", 128, null),
        OnlineRadioStation("rg_france_musique_conc", "France Musique · Concerts", "https://icecast.radiofrance.fr/francemusiqueconcertsradiofrance-midfi.mp3", "classical", "FR", 128, null),
        OnlineRadioStation("rg_france_musique_baroque", "France Musique · Baroque", "https://icecast.radiofrance.fr/francemusiquebaroque-midfi.mp3", "classical", "FR", 128, null),
        // News & Talk
        OnlineRadioStation("rg_france_info", "France Info · Live News", "https://icecast.radiofrance.fr/franceinfo-midfi.mp3", "news", "FR", 128, null),
        OnlineRadioStation("rg_npr_live", "NPR Program Stream", "https://npr-ice.streamguys1.com/live.mp3", "news", "US", 128, null)
    )

    private val fallbackIptvChannels: List<IptvChannel> = listOf(
        IptvChannel("tv_france24_en", "France 24 English", "https://static.france24.com/live/F24_EN_HI_HLS/live_web.m3u8", null, "NEWS", "FR"),
        IptvChannel("tv_dw_en", "DW News English", "https://dwamdstream102.akamaized.net/hls/live/2015525/dwstream102/index.m3u8", null, "NEWS", "DE"),
        IptvChannel("tv_nhk_world", "NHK World Japan", "https://nhkwlive-ojp.akamaized.net/hls/live/2003459/nhkwlive-ojp-en/index.m3u8", null, "NEWS", "JP"),
        IptvChannel("tv_arirang", "Arirang TV Korea", "https://amdlive-ch01-ctnd-com.akamaized.net/arirang_1ch/smil:arirang_1ch.smil/playlist.m3u8", null, "ENTERTAINMENT", "KR"),
        IptvChannel("tv_euronews", "Euronews English", "https://euronews-euronews-world-1-au.samsung.wurl.tv/playlist.m3u8", null, "NEWS", "EU")
    )

    fun clearCaches() {
        artworkCache.clear()
        creditsCache.clear()
        artistBioCache.clear()
        radioCache.clear()
        iptvCache.clear()
    }

    /**
     * Upgrades any Apple Music / iTunes or Deezer CDN artwork URL to the absolute highest
     * available master resolution (up to 3000x3000+ uncompressed for Apple, 1400x1400 Q100 for Deezer).
     */
    fun upgradeToMaxResArtwork(rawUrl: String): String {
        val url = rawUrl.trim()
        if (!url.startsWith("http")) return url
        return when {
            url.contains("mzstatic.com", ignoreCase = true) -> {
                url
                    .replace(Regex("\\d+x\\d+bb\\.(jpg|jpeg|png|webp)", RegexOption.IGNORE_CASE), "3000x3000bb.$1")
                    .replace(Regex("\\d+x\\d+-\\d+\\.(jpg|jpeg|png|webp)", RegexOption.IGNORE_CASE), "3000x3000-999.$1")
                    .replace("100x100", "3000x3000")
            }
            url.contains("dzcdn.net", ignoreCase = true) || url.contains("deezer.com", ignoreCase = true) -> {
                url.replace(Regex("\\d+x\\d+-\\d+-\\d+-\\d+-\\d+\\.jpg", RegexOption.IGNORE_CASE), "1400x1400-000000-100-0-0.jpg")
            }
            else -> url
        }
    }

    /**
     * Parallel 3-source online metadata & maximum-resolution artwork search:
     * 1. Apple Music / iTunes (3000x3000 master covers)
     * 2. Deezer Public API (1400x1400 Q100 XL covers)
     * 3. MusicBrainz + Cover Art Archive (full original uncompressed /front covers)
     */
    suspend fun searchOnlineArtworkAndTags(
        title: String,
        artist: String
    ): List<OnlineMetadataMatch> = withContext(Dispatchers.IO) {
        val rawTerm = listOf(artist, title)
            .filter { it.isNotBlank() && !it.equals("Unknown Artist", ignoreCase = true) }
            .joinToString(" ")
            .trim()
        if (rawTerm.isBlank()) return@withContext emptyList()

        val cacheKey = rawTerm.lowercase(Locale.US)
        artworkCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }

        val encoded = URLEncoder.encode(rawTerm, "UTF-8")

        val combined = coroutineScope {
            val appleJob = async(Dispatchers.IO) {
                runCatching {
                    val body = httpGet("https://itunes.apple.com/search?term=$encoded&media=music&entity=song&limit=6")
                        ?: return@runCatching emptyList()
                    val arr = JSONObject(body).optJSONArray("results") ?: return@runCatching emptyList()
                    buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val trackName = obj.optString("trackName").trim()
                            val artistName = obj.optString("artistName").trim()
                            val albumName = obj.optString("collectionName").trim()
                            val genre = obj.optString("primaryGenreName").trim()
                            val year = obj.optString("releaseDate").take(4).toIntOrNull() ?: 2026
                            val artMax = upgradeToMaxResArtwork(obj.optString("artworkUrl100").trim())
                            if (trackName.isNotBlank() && artMax.startsWith("http")) {
                                add(
                                    OnlineMetadataMatch(
                                        title = trackName,
                                        artist = artistName.ifBlank { "Unknown Artist" },
                                        album = albumName.ifBlank { "Single" },
                                        genre = genre.ifBlank { "Pop" },
                                        year = year,
                                        artworkUrl = artMax
                                    )
                                )
                            }
                        }
                    }
                }.getOrDefault(emptyList())
            }

            val deezerJob = async(Dispatchers.IO) {
                runCatching {
                    val body = httpGet("https://api.deezer.com/search?q=$encoded&limit=6")
                        ?: return@runCatching emptyList()
                    val arr = JSONObject(body).optJSONArray("data") ?: return@runCatching emptyList()
                    buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val trackName = obj.optString("title").trim()
                            val artistName = obj.optJSONObject("artist")?.optString("name").orEmpty().trim()
                            val albumObj = obj.optJSONObject("album")
                            val albumName = albumObj?.optString("title").orEmpty().trim()
                            val coverRaw = albumObj?.optString("cover_xl").orEmpty().trim()
                                .ifBlank { albumObj?.optString("cover_big").orEmpty().trim() }
                            val coverMax = upgradeToMaxResArtwork(coverRaw)
                            if (trackName.isNotBlank() && coverMax.startsWith("http")) {
                                add(
                                    OnlineMetadataMatch(
                                        title = trackName,
                                        artist = artistName.ifBlank { "Unknown Artist" },
                                        album = albumName.ifBlank { "Single" },
                                        genre = "Pop",
                                        year = 2026,
                                        artworkUrl = coverMax
                                    )
                                )
                            }
                        }
                    }
                }.getOrDefault(emptyList())
            }

            val caaJob = async(Dispatchers.IO) {
                runCatching {
                    val mbq = URLEncoder.encode(rawTerm, "UTF-8")
                    val body = httpGet("https://musicbrainz.org/ws/2/release/?query=$mbq&fmt=json&limit=3")
                        ?: return@runCatching emptyList()
                    val releases = JSONObject(body).optJSONArray("releases") ?: return@runCatching emptyList()
                    buildList {
                        for (i in 0 until releases.length()) {
                            val rel = releases.optJSONObject(i) ?: continue
                            val mbid = rel.optString("id").trim()
                            if (mbid.isBlank()) continue
                            val relTitle = rel.optString("title").trim()
                            val relArtist = rel.optJSONArray("artist-credit")
                                ?.optJSONObject(0)?.optString("name").orEmpty().trim()
                            val relYear = rel.optString("date").take(4).toIntOrNull() ?: 2026
                            // Full uncompressed original front cover from Cover Art Archive
                            val frontUrl = "https://coverartarchive.org/release/$mbid/front"
                            if (isImageUrlReachable(frontUrl)) {
                                add(
                                    OnlineMetadataMatch(
                                        title = title.ifBlank { relTitle },
                                        artist = relArtist.ifBlank { artist.ifBlank { "Unknown Artist" } },
                                        album = relTitle.ifBlank { "Single" },
                                        genre = "Music",
                                        year = relYear,
                                        artworkUrl = frontUrl
                                    )
                                )
                            }
                        }
                    }
                }.getOrDefault(emptyList())
            }

            appleJob.await() + caaJob.await() + deezerJob.await()
        }

        val deduped = combined.distinctBy { "${it.title.lowercase(Locale.US)}|${it.artist.lowercase(Locale.US)}|${it.artworkUrl}" }
        if (deduped.isNotEmpty()) {
            artworkCache[cacheKey] = System.currentTimeMillis() to deduped
        }
        deduped
    }

    suspend fun fetchLiveRadioStations(
        tag: String = "lofi",
        query: String = "",
        countryCode: String = "ALL",
        limit: Int = 80
    ): List<OnlineRadioStation> = withContext(Dispatchers.IO) {
        val cleanTag = tag.trim().lowercase(Locale.US)
        val cleanQuery = query.trim()
        val cleanCountry = countryCode.trim().uppercase(Locale.US)

        val cacheKey = "$cleanTag|$cleanQuery|$cleanCountry|$limit"
        radioCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }

        val matchingCurated = curatedGlobalStations.filter { st ->
            val countryOk = cleanCountry == "ALL" || st.country.equals(cleanCountry, ignoreCase = true)
            val queryOk = when {
                cleanQuery.isNotBlank() ->
                    st.name.contains(cleanQuery, ignoreCase = true) ||
                        st.genre.contains(cleanQuery, ignoreCase = true) ||
                        st.country.contains(cleanQuery, ignoreCase = true)
                cleanTag == "all" || cleanTag == "global" || cleanTag.isBlank() -> true
                else -> st.genre.equals(cleanTag, ignoreCase = true) || st.name.contains(cleanTag, ignoreCase = true)
            }
            countryOk && queryOk
        }

        for (host in radioBrowserHosts) {
            val remote = runCatching {
                val url = when {
                    cleanQuery.isNotBlank() && cleanCountry != "ALL" && cleanCountry.length == 2 -> {
                        val q = URLEncoder.encode(cleanQuery, "UTF-8")
                        "$host/json/stations/search?name=$q&countrycode=$cleanCountry&limit=$limit&hidebroken=true&order=clickcount&reverse=true"
                    }
                    cleanQuery.isNotBlank() -> {
                        val q = URLEncoder.encode(cleanQuery, "UTF-8")
                        "$host/json/stations/search?name=$q&limit=$limit&hidebroken=true&order=clickcount&reverse=true"
                    }
                    cleanCountry != "ALL" && cleanCountry.length == 2 && cleanTag != "all" && cleanTag.isNotBlank() -> {
                        val t = URLEncoder.encode(cleanTag, "UTF-8")
                        "$host/json/stations/search?countrycode=$cleanCountry&tag=$t&limit=$limit&hidebroken=true&order=clickcount&reverse=true"
                    }
                    cleanCountry != "ALL" && cleanCountry.length == 2 -> {
                        "$host/json/stations/bycountrycodeexact/$cleanCountry?limit=$limit&hidebroken=true&order=clickcount&reverse=true"
                    }
                    cleanTag == "all" || cleanTag == "global" || cleanTag.isBlank() -> {
                        "$host/json/stations/topclick/$limit"
                    }
                    else -> {
                        val t = URLEncoder.encode(cleanTag, "UTF-8")
                        "$host/json/stations/bytag/$t?limit=$limit&hidebroken=true&order=clickcount&reverse=true"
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
                                country = o.optString("countrycode").trim().ifBlank { cleanCountry.takeIf { it != "ALL" } ?: "INTL" },
                                bitrateKbps = o.optInt("bitrate", 128).coerceAtLeast(64),
                                faviconUrl = o.optString("favicon").trim().takeIf { it.startsWith("http") }
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())

            if (remote.isNotEmpty()) {
                val merged = (matchingCurated + remote).distinctBy { it.streamUrl }
                radioCache[cacheKey] = System.currentTimeMillis() to merged
                return@withContext merged
            }
        }

        val fallback = matchingCurated.ifEmpty { curatedGlobalStations }
        radioCache[cacheKey] = System.currentTimeMillis() to fallback
        fallback
    }

    suspend fun fetchIptvChannelsByCountry(countryCode: String): List<IptvChannel> = withContext(Dispatchers.IO) {
        val cc = countryCode.trim().lowercase(Locale.US)
        if (cc.isBlank() || cc == "all") {
            return@withContext fetchIptvChannelsByCategory("music")
        }
        val cacheKey = "country_$cc"
        iptvCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }

        val urls = listOf(
            "https://iptv-org.github.io/iptv/countries/$cc.m3u",
            "https://raw.githubusercontent.com/iptv-org/iptv/gh-pages/countries/$cc.m3u"
        )
        for (url in urls) {
            val raw = httpGet(url, accept = "*/*") ?: continue
            val parsed = parseM3uChannels(raw, defaultCountry = cc.uppercase(Locale.US))
            if (parsed.isNotEmpty()) {
                iptvCache[cacheKey] = System.currentTimeMillis() to parsed
                return@withContext parsed
            }
        }
        fallbackIptvChannels
    }

    suspend fun fetchIptvChannelsByCategory(category: String): List<IptvChannel> = withContext(Dispatchers.IO) {
        val cat = category.trim().lowercase(Locale.US).ifBlank { "music" }
        val cacheKey = "cat_$cat"
        iptvCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }

        val urls = listOf(
            "https://iptv-org.github.io/iptv/categories/$cat.m3u",
            "https://raw.githubusercontent.com/iptv-org/iptv/gh-pages/categories/$cat.m3u"
        )
        for (url in urls) {
            val raw = httpGet(url, accept = "*/*") ?: continue
            val parsed = parseM3uChannels(raw, defaultCountry = "WORLD", defaultCategory = cat.uppercase(Locale.US))
            if (parsed.isNotEmpty()) {
                iptvCache[cacheKey] = System.currentTimeMillis() to parsed
                return@withContext parsed
            }
        }
        fallbackIptvChannels
    }

    private fun parseM3uChannels(
        m3uText: String,
        defaultCountry: String = "WORLD",
        defaultCategory: String = "LIVE TV"
    ): List<IptvChannel> {
        val lines = m3uText.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        val out = mutableListOf<IptvChannel>()
        val logoRegex = Regex("""tvg-logo="([^"]+)"""")
        val groupRegex = Regex("""group-title="([^"]+)"""")
        val idRegex = Regex("""tvg-id="([^"]+)"""")

        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            if (line.startsWith("#EXTINF")) {
                var j = i + 1
                while (j < lines.size && lines[j].startsWith("#")) j++
                val nextUrl = lines.getOrNull(j).orEmpty()
                if (nextUrl.startsWith("http://") || nextUrl.startsWith("https://")) {
                    val name = line.substringAfterLast(',', "").trim().ifBlank { "Live Channel" }
                    val logo = logoRegex.find(line)?.groupValues?.getOrNull(1)?.takeIf { it.startsWith("http") }
                    val group = groupRegex.find(line)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() } ?: defaultCategory
                    val cid = idRegex.find(line)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() } ?: "tv_${out.size}_${name.hashCode()}"
                    out.add(
                        IptvChannel(
                            id = cid,
                            name = name,
                            streamUrl = nextUrl,
                            logoUrl = logo,
                            category = group,
                            countryCode = defaultCountry
                        )
                    )
                    i = j + 1
                    continue
                }
            }
            i++
        }
        return out.distinctBy { it.streamUrl }
    }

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

    /**
     * Parallel multi-source extended track credits:
     * 1. Apple Music / iTunes (Album Artist, Disc Number, Release Date, Copyright / Label)
     * 2. Deezer Track Detail (ISRC, exact Release Date)
     * 3. MusicBrainz (Composer, Lyricist, Producer, ISRC)
     */
    suspend fun fetchExtendedTrackCredits(
        title: String,
        artist: String
    ): TrackCreditsInfo = withContext(Dispatchers.IO) {
        val cleanTitle = title.replace(Regex("\\([^)]*\\)|\\[[^]]*]"), "").trim()
        val cleanArtist = artist.split("·", "•", ",").firstOrNull()?.trim().orEmpty()
        val cacheKey = "${cleanArtist.lowercase(Locale.US)}|${cleanTitle.lowercase(Locale.US)}"
        creditsCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }

        val term = URLEncoder.encode("$cleanArtist $cleanTitle".trim(), "UTF-8")

        val result = coroutineScope {
            val appleDeferred = async(Dispatchers.IO) {
                var albumArtist = cleanArtist
                var discNumber = "1"
                var releaseDate = ""
                var copyright = ""
                var distributor = ""
                runCatching {
                    val body = httpGet("https://itunes.apple.com/search?term=$term&media=music&entity=song&limit=1")
                    val obj = body?.let { JSONObject(it).optJSONArray("results")?.optJSONObject(0) }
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
                                if (copyright.isNotBlank()) {
                                    distributor = copyright.replace(Regex("^[℗©\\d\\s]+"), "").trim()
                                }
                            }
                        }
                    }
                }
                TrackCreditsInfo(
                    albumArtist = albumArtist,
                    distributor = distributor,
                    discNumber = discNumber,
                    releaseDate = releaseDate,
                    copyright = copyright
                )
            }

            val deezerDeferred = async(Dispatchers.IO) {
                var isrc = ""
                var releaseDate = ""
                runCatching {
                    val searchBody = httpGet("https://api.deezer.com/search?q=$term&limit=1")
                    val dzId = searchBody?.let { JSONObject(it).optJSONArray("data")?.optJSONObject(0)?.optLong("id", 0L) } ?: 0L
                    if (dzId > 0L) {
                        val detailBody = httpGet("https://api.deezer.com/track/$dzId")
                        if (detailBody != null) {
                            val dObj = JSONObject(detailBody)
                            isrc = dObj.optString("isrc").trim()
                            releaseDate = dObj.optString("release_date").take(10)
                        }
                    }
                }
                isrc to releaseDate
            }

            val mbDeferred = async(Dispatchers.IO) {
                var isrc = ""
                var composer = ""
                var producer = ""
                runCatching {
                    val mbQuery = URLEncoder.encode("recording:\"$cleanTitle\" AND artist:\"$cleanArtist\"", "UTF-8")
                    val body = httpGet("https://musicbrainz.org/ws/2/recording/?query=$mbQuery&fmt=json&limit=1")
                    val rec = body?.let { JSONObject(it).optJSONArray("recordings")?.optJSONObject(0) }
                    if (rec != null) {
                        isrc = rec.optJSONArray("isrcs")?.optString(0).orEmpty().trim()
                        val recId = rec.optString("id").trim()
                        if (recId.isNotBlank()) {
                            val detailBody = httpGet("https://musicbrainz.org/ws/2/recording/$recId?inc=artist-rels+work-rels+releases+isrcs&fmt=json")
                            if (detailBody != null) {
                                val dObj = JSONObject(detailBody)
                                if (isrc.isBlank()) {
                                    isrc = dObj.optJSONArray("isrcs")?.optString(0).orEmpty().trim()
                                }
                                val rels = dObj.optJSONArray("relations")
                                val producers = mutableListOf<String>()
                                val composers = mutableListOf<String>()
                                if (rels != null) {
                                    for (i in 0 until rels.length()) {
                                        val r = rels.optJSONObject(i) ?: continue
                                        val rType = r.optString("type").lowercase(Locale.US)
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
                Triple(isrc, composer, producer)
            }

            val apple = appleDeferred.await()
            val (dzIsrc, dzDate) = deezerDeferred.await()
            val (mbIsrc, mbComposer, mbProducer) = mbDeferred.await()

            TrackCreditsInfo(
                albumArtist = apple.albumArtist,
                composer = mbComposer,
                producer = mbProducer,
                distributor = apple.distributor,
                isrc = dzIsrc.ifBlank { mbIsrc },
                discNumber = apple.discNumber,
                releaseDate = apple.releaseDate.ifBlank { dzDate },
                copyright = apple.copyright
            )
        }

        creditsCache[cacheKey] = System.currentTimeMillis() to result
        result
    }

    suspend fun fetchArtistBio(artist: String): ArtistBioInfo? = withContext(Dispatchers.IO) {
        val clean = artist.split("·", "•", ",", "&", "feat.", "ft.").firstOrNull()?.trim().orEmpty()
        if (clean.isBlank() || clean.equals("Unknown Artist", ignoreCase = true) || clean.equals("YouTube Music", ignoreCase = true)) {
            return@withContext null
        }
        val cacheKey = clean.lowercase(Locale.US)
        artistBioCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }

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
                thumbnailUrl = obj.optJSONObject("originalimage")?.optString("source")
                    ?.ifBlank { obj.optJSONObject("thumbnail")?.optString("source") }
            )
        }.getOrNull()

        if (bio != null) {
            artistBioCache[cacheKey] = System.currentTimeMillis() to bio
        }
        bio
    }

    private fun isImageUrlReachable(endpoint: String): Boolean = runCatching {
        val conn = (URL(endpoint).openConnection() as? HttpURLConnection) ?: return@runCatching false
        try {
            conn.requestMethod = "HEAD"
            conn.instanceFollowRedirects = true
            conn.connectTimeout = 3000
            conn.readTimeout = 3000
            conn.setRequestProperty("User-Agent", BOUNZE_UA)
            conn.responseCode in 200..399
        } finally {
            conn.disconnect()
        }
    }.getOrDefault(false)

    private fun httpGet(endpoint: String, accept: String = "application/json"): String? {
        val conn = (URL(endpoint).openConnection() as? HttpURLConnection) ?: return null
        return try {
            conn.requestMethod = "GET"
            conn.instanceFollowRedirects = true
            conn.connectTimeout = 6000
            conn.readTimeout = 8000
            conn.setRequestProperty("User-Agent", BOUNZE_UA)
            conn.setRequestProperty("Accept", accept)
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else null
        } catch (_: Throwable) {
            null
        } finally {
            conn.disconnect()
        }
    }
}
