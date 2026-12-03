package com.example.orng.online

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.net.HttpURLConnection
import java.net.URI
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
    val artworkUrl: String,
    val durationMs: Long = 0L,
    val trackNumber: Int = 0,
    val discNumber: Int = 1,
    val explicit: Boolean = false,
    val isrc: String = "",
    val previewUrl: String = ""
)

data class OnlineRadioStation(
    val id: String,
    val name: String,
    val streamUrl: String,
    val genre: String,
    val country: String,
    val bitrateKbps: Int,
    val faviconUrl: String?,
    val homepageUrl: String? = null,
    val codec: String = "MP3",
    val language: String = "",
    val votes: Int = 0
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
    val countryCode: String,
    val providerTag: String = "LIVE"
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
    val trackNumber: String = "",
    val releaseDate: String = "",
    val copyright: String = "",
    val bpm: Int = 0,
    val musicalKey: String = "",
    val mood: String = "",
    val genre: String = "",
    val explicit: Boolean = false,
    val language: String = "",
    val previewUrl: String = "",
    val artworkUrl: String = ""
)

data class ArtistBioInfo(
    val name: String,
    val tagline: String,
    val summary: String,
    val thumbnailUrl: String? = null,
    val country: String = "",
    val formedYear: String = "",
    val genres: List<String> = emptyList(),
    val fanCount: Int = 0,
    val topAlbums: List<String> = emptyList()
)

data class AlbumTracklistItem(
    val trackNumber: Int,
    val discNumber: Int,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val explicit: Boolean = false
)

object BounzeOnlineService {

    private const val BOUNZE_UA = "BounzeAudioStudio/3.0 (Android; contact@bounze.app)"
    private const val CACHE_TTL_MS = 25 * 60 * 1000L

    private val artworkCache = ConcurrentHashMap<String, Pair<Long, List<OnlineMetadataMatch>>>()
    private val creditsCache = ConcurrentHashMap<String, Pair<Long, TrackCreditsInfo>>()
    private val artistBioCache = ConcurrentHashMap<String, Pair<Long, ArtistBioInfo>>()
    private val radioCache = ConcurrentHashMap<String, Pair<Long, List<OnlineRadioStation>>>()
    private val iptvCache = ConcurrentHashMap<String, Pair<Long, List<IptvChannel>>>()
    private val albumTracklistCache = ConcurrentHashMap<String, Pair<Long, List<AlbumTracklistItem>>>()

    private val radioBrowserHosts = listOf(
        "https://de1.api.radio-browser.info",
        "https://nl1.api.radio-browser.info",
        "https://at1.api.radio-browser.info",
        "https://fr1.api.radio-browser.info",
        "https://fi1.api.radio-browser.info",
        "https://de2.api.radio-browser.info"
    )

    /**
     * Publicly maintained global FAST & IPTV M3U8 playlist aggregators.
     * Provides thousands of verified, working live HLS (.m3u8) TV channels worldwide.
     */
    private val globalIptvPlaylistSources = listOf(
        "IPTV-ORG" to "https://iptv-org.github.io/iptv/index.m3u",
        "FREE-TV" to "https://raw.githubusercontent.com/Free-TV/IPTV/master/playlist.m3u8",
        "SAMSUNG-TV+" to "https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/main/playlists/samsungtvplus_all.m3u",
        "PLUTO-TV" to "https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/main/playlists/plutotv_all.m3u",
        "PLEX-LIVE" to "https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/main/playlists/plex_all.m3u",
        "DISTRO-TV" to "https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/main/playlists/distrotv_all.m3u",
        "RAKUTEN" to "https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/main/playlists/rakutentv_all.m3u",
        "IPTV-MIRROR" to "https://raw.githubusercontent.com/iptv-org/iptv/gh-pages/index.m3u"
    )

    private val titleCleanupRegex = Regex(
        """(?i)\s*[\[(]\s*(?:official\s*(?:music\s*)?(?:video|audio|lyric\s*video|visualizer|mv|m/v)|lyric\s*video|lyrics|audio|hd|4k|hq|full\s*audio|remastered(?:\s*\d{4})?|live|explicit|clean)\s*[\])]"""
    )
    private val featCleanupRegex = Regex("""(?i)\s+(?:feat\.?|ft\.?|featuring)\s+.*$""")
    private val artistCleanupRegex = Regex("""(?i)\s*(?:-\s*topic|vevo|official\s*channel|official)$""")

    val radioGenrePacks: List<RadioGenrePack> = listOf(
        RadioGenrePack("all", "Global All", "WORLD", 0xFFCCFF00),
        RadioGenrePack("opm", "OPM & Philippines", "MANILA", 0xFFFFD166),
        RadioGenrePack("pop", "Pop & Hits", "TOP", 0xFFFF9F68),
        RadioGenrePack("lofi", "Lo-Fi & Chill", "STUDY", 0xFF7CD4FF),
        RadioGenrePack("kpop", "K-Pop", "SEOUL", 0xFFFDA4AF),
        RadioGenrePack("citypop", "J-Pop & City Pop", "TOKYO", 0xFFFFE548),
        RadioGenrePack("eurovision", "Eurovision & Euro", "EURO", 0xFF8CFF9B),
        RadioGenrePack("electronic", "Electronic & EDM", "CLUB", 0xFF4BE3B0),
        RadioGenrePack("synthwave", "Synthwave", "NEON", 0xFFFF9DE2),
        RadioGenrePack("jazz", "Jazz Lounge", "VINYL", 0xFFFFD84D),
        RadioGenrePack("ambient", "Ambient & Focus", "DRIFT", 0xFFC7B8FF),
        RadioGenrePack("rock", "Indie & Rock", "STAGE", 0xFFFF6B57),
        RadioGenrePack("hiphop", "Hip-Hop & R&B", "BEATS", 0xFFA8F5D4),
        RadioGenrePack("latin", "Latin & Reggaeton", "LATIN", 0xFFFFB58A),
        RadioGenrePack("classical", "Classical", "ORCH", 0xFFE0E7FF),
        RadioGenrePack("country", "Country & Folk", "ACOUSTIC", 0xFFFCD34D),
        RadioGenrePack("metal", "Metal & Punk", "LOUD", 0xFFF87171),
        RadioGenrePack("anime", "Anime & Game OST", "OTAKU", 0xFFC084FC),
        RadioGenrePack("news", "World News & Talk", "LIVE", 0xFFD9F99D)
    )

    val allCountriesAndDependencies: List<RadioCountryOption> = listOf(
        RadioCountryOption("ALL", "Worldwide"),
        RadioCountryOption("PH", "Philippines"),
        RadioCountryOption("US", "United States"),
        RadioCountryOption("GB", "United Kingdom"),
        RadioCountryOption("JP", "Japan"),
        RadioCountryOption("KR", "South Korea"),
        RadioCountryOption("AF", "Afghanistan"),
        RadioCountryOption("AX", "Åland Islands"),
        RadioCountryOption("AL", "Albania"),
        RadioCountryOption("DZ", "Algeria"),
        RadioCountryOption("AS", "American Samoa"),
        RadioCountryOption("AD", "Andorra"),
        RadioCountryOption("AO", "Angola"),
        RadioCountryOption("AI", "Anguilla"),
        RadioCountryOption("AG", "Antigua and Barbuda"),
        RadioCountryOption("AR", "Argentina"),
        RadioCountryOption("AM", "Armenia"),
        RadioCountryOption("AW", "Aruba"),
        RadioCountryOption("AU", "Australia"),
        RadioCountryOption("AT", "Austria"),
        RadioCountryOption("AZ", "Azerbaijan"),
        RadioCountryOption("BS", "Bahamas"),
        RadioCountryOption("BH", "Bahrain"),
        RadioCountryOption("BD", "Bangladesh"),
        RadioCountryOption("BB", "Barbados"),
        RadioCountryOption("BY", "Belarus"),
        RadioCountryOption("BE", "Belgium"),
        RadioCountryOption("BZ", "Belize"),
        RadioCountryOption("BJ", "Benin"),
        RadioCountryOption("BM", "Bermuda"),
        RadioCountryOption("BT", "Bhutan"),
        RadioCountryOption("BO", "Bolivia"),
        RadioCountryOption("BA", "Bosnia and Herzegovina"),
        RadioCountryOption("BW", "Botswana"),
        RadioCountryOption("BR", "Brazil"),
        RadioCountryOption("VG", "British Virgin Islands"),
        RadioCountryOption("BN", "Brunei"),
        RadioCountryOption("BG", "Bulgaria"),
        RadioCountryOption("BF", "Burkina Faso"),
        RadioCountryOption("BI", "Burundi"),
        RadioCountryOption("CV", "Cabo Verde"),
        RadioCountryOption("KH", "Cambodia"),
        RadioCountryOption("CM", "Cameroon"),
        RadioCountryOption("CA", "Canada"),
        RadioCountryOption("KY", "Cayman Islands"),
        RadioCountryOption("CF", "Central African Republic"),
        RadioCountryOption("TD", "Chad"),
        RadioCountryOption("CL", "Chile"),
        RadioCountryOption("CN", "China"),
        RadioCountryOption("CO", "Colombia"),
        RadioCountryOption("KM", "Comoros"),
        RadioCountryOption("CG", "Congo"),
        RadioCountryOption("CD", "DR Congo"),
        RadioCountryOption("CK", "Cook Islands"),
        RadioCountryOption("CR", "Costa Rica"),
        RadioCountryOption("CI", "Côte d'Ivoire"),
        RadioCountryOption("HR", "Croatia"),
        RadioCountryOption("CU", "Cuba"),
        RadioCountryOption("CW", "Curaçao"),
        RadioCountryOption("CY", "Cyprus"),
        RadioCountryOption("CZ", "Czechia"),
        RadioCountryOption("DK", "Denmark"),
        RadioCountryOption("DJ", "Djibouti"),
        RadioCountryOption("DM", "Dominica"),
        RadioCountryOption("DO", "Dominican Republic"),
        RadioCountryOption("EC", "Ecuador"),
        RadioCountryOption("EG", "Egypt"),
        RadioCountryOption("SV", "El Salvador"),
        RadioCountryOption("GQ", "Equatorial Guinea"),
        RadioCountryOption("ER", "Eritrea"),
        RadioCountryOption("EE", "Estonia"),
        RadioCountryOption("SZ", "Eswatini"),
        RadioCountryOption("ET", "Ethiopia"),
        RadioCountryOption("FO", "Faroe Islands"),
        RadioCountryOption("FJ", "Fiji"),
        RadioCountryOption("FI", "Finland"),
        RadioCountryOption("FR", "France"),
        RadioCountryOption("GF", "French Guiana"),
        RadioCountryOption("PF", "French Polynesia"),
        RadioCountryOption("GA", "Gabon"),
        RadioCountryOption("GM", "Gambia"),
        RadioCountryOption("GE", "Georgia"),
        RadioCountryOption("DE", "Germany"),
        RadioCountryOption("GH", "Ghana"),
        RadioCountryOption("GI", "Gibraltar"),
        RadioCountryOption("GR", "Greece"),
        RadioCountryOption("GL", "Greenland"),
        RadioCountryOption("GD", "Grenada"),
        RadioCountryOption("GP", "Guadeloupe"),
        RadioCountryOption("GU", "Guam"),
        RadioCountryOption("GT", "Guatemala"),
        RadioCountryOption("GG", "Guernsey"),
        RadioCountryOption("GN", "Guinea"),
        RadioCountryOption("GW", "Guinea-Bissau"),
        RadioCountryOption("GY", "Guyana"),
        RadioCountryOption("HT", "Haiti"),
        RadioCountryOption("HN", "Honduras"),
        RadioCountryOption("HK", "Hong Kong"),
        RadioCountryOption("HU", "Hungary"),
        RadioCountryOption("IS", "Iceland"),
        RadioCountryOption("IN", "India"),
        RadioCountryOption("ID", "Indonesia"),
        RadioCountryOption("IR", "Iran"),
        RadioCountryOption("IQ", "Iraq"),
        RadioCountryOption("IE", "Ireland"),
        RadioCountryOption("IM", "Isle of Man"),
        RadioCountryOption("IL", "Israel"),
        RadioCountryOption("IT", "Italy"),
        RadioCountryOption("JM", "Jamaica"),
        RadioCountryOption("JE", "Jersey"),
        RadioCountryOption("JO", "Jordan"),
        RadioCountryOption("KZ", "Kazakhstan"),
        RadioCountryOption("KE", "Kenya"),
        RadioCountryOption("KI", "Kiribati"),
        RadioCountryOption("XK", "Kosovo"),
        RadioCountryOption("KW", "Kuwait"),
        RadioCountryOption("KG", "Kyrgyzstan"),
        RadioCountryOption("LA", "Laos"),
        RadioCountryOption("LV", "Latvia"),
        RadioCountryOption("LB", "Lebanon"),
        RadioCountryOption("LS", "Lesotho"),
        RadioCountryOption("LR", "Liberia"),
        RadioCountryOption("LY", "Libya"),
        RadioCountryOption("LI", "Liechtenstein"),
        RadioCountryOption("LT", "Lithuania"),
        RadioCountryOption("LU", "Luxembourg"),
        RadioCountryOption("MO", "Macao"),
        RadioCountryOption("MG", "Madagascar"),
        RadioCountryOption("MW", "Malawi"),
        RadioCountryOption("MY", "Malaysia"),
        RadioCountryOption("MV", "Maldives"),
        RadioCountryOption("ML", "Mali"),
        RadioCountryOption("MT", "Malta"),
        RadioCountryOption("MQ", "Martinique"),
        RadioCountryOption("MR", "Mauritania"),
        RadioCountryOption("MU", "Mauritius"),
        RadioCountryOption("YT", "Mayotte"),
        RadioCountryOption("MX", "Mexico"),
        RadioCountryOption("FM", "Micronesia"),
        RadioCountryOption("MD", "Moldova"),
        RadioCountryOption("MC", "Monaco"),
        RadioCountryOption("MN", "Mongolia"),
        RadioCountryOption("ME", "Montenegro"),
        RadioCountryOption("MS", "Montserrat"),
        RadioCountryOption("MA", "Morocco"),
        RadioCountryOption("MZ", "Mozambique"),
        RadioCountryOption("MM", "Myanmar"),
        RadioCountryOption("NA", "Namibia"),
        RadioCountryOption("NP", "Nepal"),
        RadioCountryOption("NL", "Netherlands"),
        RadioCountryOption("NC", "New Caledonia"),
        RadioCountryOption("NZ", "New Zealand"),
        RadioCountryOption("NI", "Nicaragua"),
        RadioCountryOption("NE", "Niger"),
        RadioCountryOption("NG", "Nigeria"),
        RadioCountryOption("MK", "North Macedonia"),
        RadioCountryOption("NO", "Norway"),
        RadioCountryOption("OM", "Oman"),
        RadioCountryOption("PK", "Pakistan"),
        RadioCountryOption("PW", "Palau"),
        RadioCountryOption("PS", "Palestine"),
        RadioCountryOption("PA", "Panama"),
        RadioCountryOption("PG", "Papua New Guinea"),
        RadioCountryOption("PY", "Paraguay"),
        RadioCountryOption("PE", "Peru"),
        RadioCountryOption("PL", "Poland"),
        RadioCountryOption("PT", "Portugal"),
        RadioCountryOption("PR", "Puerto Rico"),
        RadioCountryOption("QA", "Qatar"),
        RadioCountryOption("RE", "Réunion"),
        RadioCountryOption("RO", "Romania"),
        RadioCountryOption("RU", "Russia"),
        RadioCountryOption("RW", "Rwanda"),
        RadioCountryOption("KN", "Saint Kitts and Nevis"),
        RadioCountryOption("LC", "Saint Lucia"),
        RadioCountryOption("VC", "Saint Vincent and the Grenadines"),
        RadioCountryOption("WS", "Samoa"),
        RadioCountryOption("SM", "San Marino"),
        RadioCountryOption("ST", "São Tomé and Príncipe"),
        RadioCountryOption("SA", "Saudi Arabia"),
        RadioCountryOption("SN", "Senegal"),
        RadioCountryOption("RS", "Serbia"),
        RadioCountryOption("SC", "Seychelles"),
        RadioCountryOption("SL", "Sierra Leone"),
        RadioCountryOption("SG", "Singapore"),
        RadioCountryOption("SX", "Sint Maarten"),
        RadioCountryOption("SK", "Slovakia"),
        RadioCountryOption("SI", "Slovenia"),
        RadioCountryOption("SB", "Solomon Islands"),
        RadioCountryOption("SO", "Somalia"),
        RadioCountryOption("ZA", "South Africa"),
        RadioCountryOption("SS", "South Sudan"),
        RadioCountryOption("ES", "Spain"),
        RadioCountryOption("LK", "Sri Lanka"),
        RadioCountryOption("SD", "Sudan"),
        RadioCountryOption("SR", "Suriname"),
        RadioCountryOption("SE", "Sweden"),
        RadioCountryOption("CH", "Switzerland"),
        RadioCountryOption("SY", "Syria"),
        RadioCountryOption("TW", "Taiwan"),
        RadioCountryOption("TJ", "Tajikistan"),
        RadioCountryOption("TZ", "Tanzania"),
        RadioCountryOption("TH", "Thailand"),
        RadioCountryOption("TL", "Timor-Leste"),
        RadioCountryOption("TG", "Togo"),
        RadioCountryOption("TO", "Tonga"),
        RadioCountryOption("TT", "Trinidad and Tobago"),
        RadioCountryOption("TN", "Tunisia"),
        RadioCountryOption("TR", "Turkey"),
        RadioCountryOption("TM", "Turkmenistan"),
        RadioCountryOption("TC", "Turks and Caicos Islands"),
        RadioCountryOption("UG", "Uganda"),
        RadioCountryOption("UA", "Ukraine"),
        RadioCountryOption("AE", "United Arab Emirates"),
        RadioCountryOption("VI", "US Virgin Islands"),
        RadioCountryOption("UY", "Uruguay"),
        RadioCountryOption("UZ", "Uzbekistan"),
        RadioCountryOption("VU", "Vanuatu"),
        RadioCountryOption("VA", "Vatican City"),
        RadioCountryOption("VE", "Venezuela"),
        RadioCountryOption("VN", "Vietnam"),
        RadioCountryOption("YE", "Yemen"),
        RadioCountryOption("ZM", "Zambia"),
        RadioCountryOption("ZW", "Zimbabwe")
    )

    val featuredCountries: List<RadioCountryOption>
        get() = allCountriesAndDependencies

    val iptvCategories: List<Pair<String, String>> = listOf(
        "all" to "All Worldwide",
        "entertainment" to "Entertainment",
        "music" to "Music TV",
        "news" to "World News",
        "movies" to "Movies",
        "sports" to "Sports",
        "animation" to "Anime & Cartoons",
        "documentary" to "Documentary",
        "kids" to "Kids",
        "classic" to "Classic TV",
        "lifestyle" to "Lifestyle",
        "comedy" to "Comedy",
        "science" to "Science",
        "education" to "Education",
        "travel" to "Travel",
        "culture" to "Culture",
        "business" to "Business",
        "weather" to "Weather",
        "cooking" to "Cooking",
        "relax" to "Relax & Nature",
        "religious" to "Religious",
        "shop" to "Shopping",
        "general" to "General"
    )

    private const val SOMAFM_LOGO = "https://somafm.com/img3/groovesalad-400.jpg"
    private const val NIGHTRIDE_LOGO = "https://www.google.com/s2/favicons?domain=nightride.fm&sz=128"
    private const val NTS_LOGO = "https://www.google.com/s2/favicons?domain=nts.live&sz=128"
    private const val FIP_LOGO = "https://www.google.com/s2/favicons?domain=radiofrance.fr&sz=128"
    private const val KEXP_LOGO = "https://www.google.com/s2/favicons?domain=kexp.org&sz=128"
    private const val NPR_LOGO = "https://www.google.com/s2/favicons?domain=npr.org&sz=128"
    private const val TSF_LOGO = "https://www.google.com/s2/favicons?domain=tsfjazz.com&sz=128"
    private const val ESC_LOGO = "https://www.google.com/s2/favicons?domain=escradio.com&sz=128"
    private const val BIGB_LOGO = "https://www.google.com/s2/favicons?domain=bigbradio.net&sz=128"
    private const val ASIADREAM_LOGO = "https://www.google.com/s2/favicons?domain=asiadreamradio.com&sz=128"
    private const val BBC_LOGO = "https://www.google.com/s2/favicons?domain=bbc.co.uk&sz=128"
    private const val PARADISE_LOGO = "https://www.google.com/s2/favicons?domain=radioparadise.com&sz=128"
    private const val WISH_LOGO = "https://www.google.com/s2/favicons?domain=wish1075.com&sz=128"
    private const val GMA_LOGO = "https://www.google.com/s2/favicons?domain=gmanetwork.com&sz=128"

    private val curatedGlobalStations: List<OnlineRadioStation> = listOf(
        // Philippines (OPM, Manila FM & News Radio)
        OnlineRadioStation("rg_ph_wish_1075", "Wish 107.5 FM · Manila", "https://stream.zeno.fm/49y37s11e0quv", "opm", "PH", 128, WISH_LOGO, "https://wish1075.com"),
        OnlineRadioStation("rg_ph_barangay_ls", "Barangay LS 97.1 · GMA Manila", "https://stream.zeno.fm/66146609798uv", "opm", "PH", 128, GMA_LOGO, "https://www.gmanetwork.com/radio/dzls"),
        OnlineRadioStation("rg_ph_dzbb_594", "Super Radyo DZBB 594 · GMA", "https://stream.zeno.fm/0r0xa792kwzuv", "news", "PH", 96, GMA_LOGO, "https://www.gmanetwork.com/radio/dzbb"),
        OnlineRadioStation("rg_ph_love_radio", "90.7 Love Radio · Manila", "https://stream.zeno.fm/89049709798uv", "opm", "PH", 128, "https://www.google.com/s2/favicons?domain=loveradio.com.ph&sz=128", "https://www.loveradio.com.ph"),
        OnlineRadioStation("rg_ph_yes_best", "101.1 Yes The Best · Manila", "https://stream.zeno.fm/12913219798uv", "opm", "PH", 128, "https://www.google.com/s2/favicons?domain=yesthebest.com.ph&sz=128", "https://www.yesthebest.com.ph"),
        OnlineRadioStation("rg_ph_easy_rock", "96.3 Easy Rock · Manila", "https://stream.zeno.fm/95605409798uv", "opm", "PH", 128, "https://www.google.com/s2/favicons?domain=easyrock.com.ph&sz=128", "https://www.easyrock.com.ph"),
        OnlineRadioStation("rg_ph_monster_rx", "Monster RX 93.1 · Manila", "https://stream.zeno.fm/09166809798uv", "pop", "PH", 128, "https://www.google.com/s2/favicons?domain=rx931.com&sz=128", "https://rx931.com"),
        OnlineRadioStation("rg_ph_magic_899", "Magic 89.9 · Manila", "https://stream.zeno.fm/49386809798uv", "pop", "PH", 128, "https://www.google.com/s2/favicons?domain=magic899.fm&sz=128", "https://magic899.fm"),
        OnlineRadioStation("rg_ph_win_radio", "91.5 Win Radio · Manila", "https://stream.zeno.fm/67498809798uv", "opm", "PH", 128, "https://www.google.com/s2/favicons?domain=winradio.com.ph&sz=128", "https://winradio.com.ph"),
        OnlineRadioStation("rg_ph_dzrh_666", "DZRH 666 AM · Nationwide PH", "https://stream.zeno.fm/52248809798uv", "news", "PH", 96, "https://www.google.com/s2/favicons?domain=dzrh.com.ph&sz=128", "https://www.dzrh.com.ph"),
        OnlineRadioStation("rg_ph_mellow_947", "Mellow 94.7 · Sounds Good", "https://stream.zeno.fm/75148809798uv", "lofi", "PH", 128, "https://www.google.com/s2/favicons?domain=mellow947.fm&sz=128", "https://mellow947.fm"),
        OnlineRadioStation("rg_ph_energy_fm", "106.7 Energy FM · Manila", "https://stream.zeno.fm/83148809798uv", "opm", "PH", 128, "https://www.google.com/s2/favicons?domain=energyfm.com.ph&sz=128", "https://energyfm.com.ph"),

        // Lo-Fi & Chill
        OnlineRadioStation("rg_somafm_groovesalad", "SomaFM · Groove Salad", "https://ice1.somafm.com/groovesalad-128-mp3", "lofi", "US", 128, "https://somafm.com/img3/groovesalad-400.jpg", "https://somafm.com/groovesalad/"),
        OnlineRadioStation("rg_somafm_fluid", "SomaFM · Fluid Chillhop", "https://ice1.somafm.com/fluid-128-mp3", "lofi", "US", 128, "https://somafm.com/img3/fluid-400.jpg", "https://somafm.com/fluid/"),
        OnlineRadioStation("rg_somafm_lush", "SomaFM · Lush Dream Vocals", "https://ice1.somafm.com/lush-128-mp3", "lofi", "US", 128, "https://somafm.com/img3/lush-400.jpg", "https://somafm.com/lush/"),
        OnlineRadioStation("rg_somafm_vaporwaves", "SomaFM · Vaporwaves", "https://ice1.somafm.com/vaporwaves-128-mp3", "lofi", "US", 128, "https://somafm.com/img3/vaporwaves-400.jpg", "https://somafm.com/vaporwaves/"),
        OnlineRadioStation("rg_somafm_beatblender", "SomaFM · Beat Blender", "https://ice1.somafm.com/beatblender-128-mp3", "lofi", "US", 128, "https://somafm.com/img3/beatblender-400.jpg", "https://somafm.com/beatblender/"),
        OnlineRadioStation("rg_somafm_illstreet", "SomaFM · Illinois Street Lounge", "https://ice1.somafm.com/illstreet-128-mp3", "lofi", "US", 128, "https://somafm.com/img3/illstreet-400.jpg", "https://somafm.com/illstreet/"),
        OnlineRadioStation("rg_somafm_gsclassic", "SomaFM · Groove Salad Classic", "https://ice1.somafm.com/gsclassic-128-mp3", "lofi", "US", 128, SOMAFM_LOGO, "https://somafm.com/gsclassic/"),
        OnlineRadioStation("rg_rp_mellow", "Radio Paradise · Mellow Mix", "https://stream.radioparadise.com/mellow-320", "lofi", "US", 320, PARADISE_LOGO, "https://radioparadise.com"),

        // Ambient & Focus
        OnlineRadioStation("rg_somafm_dronezone", "SomaFM · Drone Zone", "https://ice1.somafm.com/dronezone-128-mp3", "ambient", "US", 128, "https://somafm.com/img3/dronezone-400.jpg", "https://somafm.com/dronezone/"),
        OnlineRadioStation("rg_somafm_deepspace", "SomaFM · Deep Space One", "https://ice1.somafm.com/deepspaceone-128-mp3", "ambient", "US", 128, "https://somafm.com/img3/deepspaceone-400.jpg", "https://somafm.com/deepspaceone/"),
        OnlineRadioStation("rg_somafm_spacestation", "SomaFM · Space Station", "https://ice1.somafm.com/spacestation-128-mp3", "ambient", "US", 128, "https://somafm.com/img3/spacestation-400.jpg", "https://somafm.com/spacestation/"),
        OnlineRadioStation("rg_somafm_synphaera", "SomaFM · Synphaera Ambient", "https://ice1.somafm.com/synphaera-128-mp3", "ambient", "US", 128, "https://somafm.com/img3/synphaera-400.jpg", "https://somafm.com/synphaera/"),
        OnlineRadioStation("rg_somafm_darkzone", "SomaFM · Dark Zone", "https://ice1.somafm.com/darkzone-128-mp3", "ambient", "US", 128, "https://somafm.com/img3/darkzone-400.jpg", "https://somafm.com/darkzone/"),

        // Synthwave & Retro
        OnlineRadioStation("rg_nightride_fm", "Nightride FM · Synthwave", "https://stream.nightride.fm/nightride.m4a", "synthwave", "EU", 192, NIGHTRIDE_LOGO, "https://nightride.fm"),
        OnlineRadioStation("rg_nightride_chillsynth", "Nightride FM · Chillsynth", "https://stream.nightride.fm/chillsynth.m4a", "synthwave", "EU", 192, NIGHTRIDE_LOGO, "https://nightride.fm"),
        OnlineRadioStation("rg_nightride_datawave", "Nightride FM · Datawave", "https://stream.nightride.fm/datawave.m4a", "synthwave", "EU", 192, NIGHTRIDE_LOGO, "https://nightride.fm"),
        OnlineRadioStation("rg_nightride_spacesynth", "Nightride FM · Spacesynth", "https://stream.nightride.fm/spacesynth.m4a", "synthwave", "EU", 192, NIGHTRIDE_LOGO, "https://nightride.fm"),
        OnlineRadioStation("rg_nightride_horrorsynth", "Nightride FM · Dark Synth", "https://stream.nightride.fm/darksynth.m4a", "synthwave", "EU", 192, NIGHTRIDE_LOGO, "https://nightride.fm"),
        OnlineRadioStation("rg_nightride_ebsm", "Nightride FM · EBSM Industrial", "https://stream.nightride.fm/ebsm.m4a", "synthwave", "EU", 192, NIGHTRIDE_LOGO, "https://nightride.fm"),

        // Electronic & Club
        OnlineRadioStation("rg_nts_1", "NTS Radio · Channel 1 London", "https://stream-relay-geo.ntslive.net/stream", "electronic", "GB", 128, NTS_LOGO, "https://nts.live"),
        OnlineRadioStation("rg_nts_2", "NTS Radio · Channel 2 London", "https://stream-relay-geo.ntslive.net/stream2", "electronic", "GB", 128, NTS_LOGO, "https://nts.live"),
        OnlineRadioStation("rg_fip_electro", "FIP Electro · Paris", "https://icecast.radiofrance.fr/fipelectro-midfi.mp3", "electronic", "FR", 128, FIP_LOGO, "https://www.radiofrance.fr/fip"),
        OnlineRadioStation("rg_somafm_defcon", "SomaFM · DEF CON Radio", "https://ice1.somafm.com/defcon-128-mp3", "electronic", "US", 128, "https://somafm.com/img3/defcon-400.jpg", "https://somafm.com/defcon/"),
        OnlineRadioStation("rg_somafm_cliqhop", "SomaFM · cliqhop idm", "https://ice1.somafm.com/cliqhop-128-mp3", "electronic", "US", 128, "https://somafm.com/img3/cliqhop-400.jpg", "https://somafm.com/cliqhop/"),
        OnlineRadioStation("rg_somafm_dubstep", "SomaFM · Dub Step Beyond", "https://ice1.somafm.com/dubstep-128-mp3", "electronic", "US", 128, "https://somafm.com/img3/dubstep-400.jpg", "https://somafm.com/dubstep/"),
        OnlineRadioStation("rg_somafm_thetrip", "SomaFM · The Trip Progressive", "https://ice1.somafm.com/thetrip-128-mp3", "electronic", "US", 128, "https://somafm.com/img3/thetrip-400.jpg", "https://somafm.com/thetrip/"),

        // Jazz & Lounge
        OnlineRadioStation("rg_fip_jazz", "FIP Jazz · Paris", "https://icecast.radiofrance.fr/fipjazz-midfi.mp3", "jazz", "FR", 128, FIP_LOGO, "https://www.radiofrance.fr/fip"),
        OnlineRadioStation("rg_somafm_sonicuniverse", "SomaFM · Sonic Universe Jazz", "https://ice1.somafm.com/sonicuniverse-128-mp3", "jazz", "US", 128, "https://somafm.com/img3/sonicuniverse-400.jpg", "https://somafm.com/sonicuniverse/"),
        OnlineRadioStation("rg_fip_groove", "FIP Groove · Paris", "https://icecast.radiofrance.fr/fipgroove-midfi.mp3", "jazz", "FR", 128, FIP_LOGO, "https://www.radiofrance.fr/fip"),
        OnlineRadioStation("rg_tsf_jazz", "TSF Jazz · Paris", "https://tsfjazz.ice.infomaniak.ch/tsfjazz-high.mp3", "jazz", "FR", 128, TSF_LOGO, "https://www.tsfjazz.com"),
        OnlineRadioStation("rg_somafm_secretagent", "SomaFM · Secret Agent", "https://ice1.somafm.com/secretagent-128-mp3", "jazz", "US", 128, "https://somafm.com/img3/secretagent-400.jpg", "https://somafm.com/secretagent/"),

        // Indie & Rock
        OnlineRadioStation("rg_kexp_seattle", "KEXP 90.3 FM Seattle", "https://kexp-mp3-128.streamguys1.com/kexp128.mp3", "rock", "US", 128, KEXP_LOGO, "https://kexp.org"),
        OnlineRadioStation("rg_somafm_indiepop", "SomaFM · Indie Pop Rocks!", "https://ice1.somafm.com/indiepop-128-mp3", "rock", "US", 128, "https://somafm.com/img3/indiepop-400.jpg", "https://somafm.com/indiepop/"),
        OnlineRadioStation("rg_fip_rock", "FIP Rock · Paris", "https://icecast.radiofrance.fr/fiprock-midfi.mp3", "rock", "FR", 128, FIP_LOGO, "https://www.radiofrance.fr/fip"),
        OnlineRadioStation("rg_somafm_bagel", "SomaFM · BAGeL Radio", "https://ice1.somafm.com/bagel-128-mp3", "rock", "US", 128, "https://somafm.com/img3/bagel-400.jpg", "https://somafm.com/bagel/"),
        OnlineRadioStation("rg_rp_rock", "Radio Paradise · Rock Mix", "https://stream.radioparadise.com/rock-320", "rock", "US", 320, PARADISE_LOGO, "https://radioparadise.com"),

        // Pop & Eurovision
        OnlineRadioStation("rg_fip_pop", "FIP Pop · Paris", "https://icecast.radiofrance.fr/fippop-midfi.mp3", "pop", "FR", 128, FIP_LOGO, "https://www.radiofrance.fr/fip"),
        OnlineRadioStation("rg_fip_main", "FIP · Radio France", "https://icecast.radiofrance.fr/fip-midfi.mp3", "pop", "FR", 128, FIP_LOGO, "https://www.radiofrance.fr/fip"),
        OnlineRadioStation("rg_fip_nouveautes", "FIP Nouveautés · New Hits", "https://icecast.radiofrance.fr/fipnouveautes-midfi.mp3", "pop", "FR", 128, FIP_LOGO, "https://www.radiofrance.fr/fip"),
        OnlineRadioStation("rg_rp_main", "Radio Paradise · Main 320k", "https://stream.radioparadise.com/aac-320", "pop", "US", 320, PARADISE_LOGO, "https://radioparadise.com"),
        OnlineRadioStation("rg_eurovision_radio", "ESC Radio · Eurovision 24/7", "https://listen.escradio.com/escradio", "eurovision", "DE", 128, ESC_LOGO, "https://escradio.com"),
        OnlineRadioStation("rg_somafm_poptron", "SomaFM · PopTron Electropop", "https://ice1.somafm.com/poptron-128-mp3", "pop", "US", 128, "https://somafm.com/img3/poptron-400.jpg", "https://somafm.com/poptron/"),

        // K-Pop, J-Pop, City Pop & Anime
        OnlineRadioStation("rg_asia_dream_jpop", "Asia DREAM · J-Pop Sakura", "https://igor.torontocast.com:1710/;", "citypop", "JP", 128, ASIADREAM_LOGO, "https://asiadreamradio.com"),
        OnlineRadioStation("rg_big_b_kpop", "Big B Radio · K-Pop Station", "https://antares.dribbcast.com/proxy/kpop?mp=/s", "kpop", "KR", 128, BIGB_LOGO, "https://bigbradio.net"),
        OnlineRadioStation("rg_big_b_jpop", "Big B Radio · J-Pop Station", "https://antares.dribbcast.com/proxy/jpop?mp=/s", "citypop", "JP", 128, BIGB_LOGO, "https://bigbradio.net"),
        OnlineRadioStation("rg_big_b_cpop", "Big B Radio · C-Pop Station", "https://antares.dribbcast.com/proxy/cpop?mp=/s", "kpop", "TW", 128, BIGB_LOGO, "https://bigbradio.net"),
        OnlineRadioStation("rg_big_b_apop", "Big B Radio · Asian Pop", "https://antares.dribbcast.com/proxy/apop?mp=/s", "opm", "SG", 128, BIGB_LOGO, "https://bigbradio.net"),
        OnlineRadioStation("rg_listen_moe_jpop", "LISTEN.moe · J-Pop Live", "https://listen.moe/fallback", "anime", "JP", 192, "https://www.google.com/s2/favicons?domain=listen.moe&sz=128", "https://listen.moe"),
        OnlineRadioStation("rg_listen_moe_kpop", "LISTEN.moe · K-Pop Live", "https://listen.moe/kpop/fallback", "kpop", "KR", 192, "https://www.google.com/s2/favicons?domain=listen.moe&sz=128", "https://listen.moe"),

        // Hip-Hop & R&B
        OnlineRadioStation("rg_fip_hiphop", "FIP Hip-Hop · Paris", "https://icecast.radiofrance.fr/fiphiphop-midfi.mp3", "hiphop", "FR", 128, FIP_LOGO, "https://www.radiofrance.fr/fip"),
        OnlineRadioStation("rg_somafm_seventies", "SomaFM · Left Coast 70s", "https://ice1.somafm.com/seventies-128-mp3", "hiphop", "US", 128, "https://somafm.com/img3/seventies-400.jpg", "https://somafm.com/seventies/"),
        OnlineRadioStation("rg_somafm_u80s", "SomaFM · Underground 80s", "https://ice1.somafm.com/u80s-128-mp3", "pop", "US", 128, "https://somafm.com/img3/u80s-400.jpg", "https://somafm.com/u80s/"),

        // Latin & World
        OnlineRadioStation("rg_fip_world", "FIP World · Paris", "https://icecast.radiofrance.fr/fipworld-midfi.mp3", "latin", "FR", 128, FIP_LOGO, "https://www.radiofrance.fr/fip"),
        OnlineRadioStation("rg_fip_reggae", "FIP Reggae · Paris", "https://icecast.radiofrance.fr/fipreggae-midfi.mp3", "latin", "FR", 128, FIP_LOGO, "https://www.radiofrance.fr/fip"),
        OnlineRadioStation("rg_rp_global", "Radio Paradise · Global Mix", "https://stream.radioparadise.com/global-320", "latin", "US", 320, PARADISE_LOGO, "https://radioparadise.com"),

        // Country & Metal
        OnlineRadioStation("rg_somafm_bootliquor", "SomaFM · Boot Liquor Country", "https://ice1.somafm.com/bootliquor-128-mp3", "country", "US", 128, "https://somafm.com/img3/bootliquor-400.jpg", "https://somafm.com/bootliquor/"),
        OnlineRadioStation("rg_somafm_folkfwd", "SomaFM · Folk Forward", "https://ice1.somafm.com/folkfwd-128-mp3", "country", "US", 128, "https://somafm.com/img3/folkfwd-400.jpg", "https://somafm.com/folkfwd/"),
        OnlineRadioStation("rg_somafm_metal", "SomaFM · Metal Detector", "https://ice1.somafm.com/metal-128-mp3", "metal", "US", 128, "https://somafm.com/img3/metal-400.jpg", "https://somafm.com/metal/"),

        // Classical
        OnlineRadioStation("rg_france_musique", "France Musique · Classique", "https://icecast.radiofrance.fr/francemusiqueclassiqueeasy-midfi.mp3", "classical", "FR", 128, FIP_LOGO, "https://www.radiofrance.fr/francemusique"),
        OnlineRadioStation("rg_france_musique_conc", "France Musique · Concerts", "https://icecast.radiofrance.fr/francemusiqueconcertsradiofrance-midfi.mp3", "classical", "FR", 128, FIP_LOGO, "https://www.radiofrance.fr/francemusique"),
        OnlineRadioStation("rg_france_musique_baroque", "France Musique · Baroque", "https://icecast.radiofrance.fr/francemusiquebaroque-midfi.mp3", "classical", "FR", 128, FIP_LOGO, "https://www.radiofrance.fr/francemusique"),

        // News & Talk
        OnlineRadioStation("rg_france_info", "France Info · Live News", "https://icecast.radiofrance.fr/franceinfo-midfi.mp3", "news", "FR", 128, FIP_LOGO, "https://www.francetvinfo.fr"),
        OnlineRadioStation("rg_npr_live", "NPR Program Stream", "https://npr-ice.streamguys1.com/live.mp3", "news", "US", 128, NPR_LOGO, "https://npr.org"),
        OnlineRadioStation("rg_bbc_world", "BBC World Service", "https://stream.live.vc.bbcmedia.co.uk/bbc_world_service", "news", "GB", 96, BBC_LOGO, "https://www.bbc.co.uk/worldserviceradio")
    )

    /**
     * Only verified, globally accessible, non-geo-blocked official HLS (.m3u8) fallback streams.
     * Dead/geo-blocked private streams are never hardcoded here.
     */
    private val verifiedFallbackIptvChannels: List<IptvChannel> = listOf(
        IptvChannel("tv_france24_en", "France 24 English", "https://static.france24.com/live/F24_EN_HI_HLS/live_web.m3u8", "https://www.google.com/s2/favicons?domain=france24.com&sz=128", "NEWS", "FR", "OFFICIAL"),
        IptvChannel("tv_dw_en", "DW News English", "https://dwamdstream102.akamaized.net/hls/live/2015525/dwstream102/index.m3u8", "https://www.google.com/s2/favicons?domain=dw.com&sz=128", "NEWS", "DE", "OFFICIAL"),
        IptvChannel("tv_nhk_world", "NHK World Japan", "https://nhkwlive-ojp.akamaized.net/hls/live/2003459/nhkwlive-ojp-en/index.m3u8", "https://www.google.com/s2/favicons?domain=nhk.or.jp&sz=128", "NEWS", "JP", "OFFICIAL"),
        IptvChannel("tv_arirang", "Arirang TV Korea", "https://amdlive-ch01-ctnd-com.akamaized.net/arirang_1ch/smil:arirang_1ch.smil/playlist.m3u8", "https://www.google.com/s2/favicons?domain=arirang.com&sz=128", "ENTERTAINMENT", "KR", "OFFICIAL"),
        IptvChannel("tv_euronews", "Euronews English", "https://euronews-euronews-world-1-au.samsung.wurl.tv/playlist.m3u8", "https://www.google.com/s2/favicons?domain=euronews.com&sz=128", "NEWS", "EU", "OFFICIAL"),
        IptvChannel("tv_aljazeera_en", "Al Jazeera English", "https://live-hls-web-aje.getaj.net/AJE/index.m3u8", "https://www.google.com/s2/favicons?domain=aljazeera.com&sz=128", "NEWS", "QA", "OFFICIAL"),
        IptvChannel("tv_nasa_plus", "NASA+ Live TV", "https://ntv1.akamaized.net/hls/live/2014075/NASA-NTV1-HLS/master.m3u8", "https://www.google.com/s2/favicons?domain=nasa.gov&sz=128", "SCIENCE", "US", "OFFICIAL"),
        IptvChannel("tv_redbull_tv", "Red Bull TV Global", "https://rbmn-live.akamaized.net/hls/live/590964/BoRB-AT/master.m3u8", "https://www.google.com/s2/favicons?domain=redbull.com&sz=128", "SPORTS", "AT", "OFFICIAL"),
        IptvChannel("tv_trace_urban", "Trace Urban Music", "https://lightning-traceurban-samsungau.amagi.tv/playlist.m3u8", "https://www.google.com/s2/favicons?domain=trace.tv&sz=128", "MUSIC", "FR", "OFFICIAL"),
        IptvChannel("tv_clubbing_tv", "Clubbing TV HD", "https://clubbingtv-rakuten.amagi.tv/playlist.m3u8", "https://www.google.com/s2/favicons?domain=clubbingtv.com&sz=128", "MUSIC", "FR", "OFFICIAL"),
        IptvChannel("tv_deluxe_music", "Deluxe Music TV", "https://sdn-global-live-streaming-packager-cache.3qsdn.com/13456/13456_264_live.m3u8", "https://www.google.com/s2/favicons?domain=deluxemusic.de&sz=128", "MUSIC", "DE", "OFFICIAL"),
        IptvChannel("tv_cna_asia", "CNA News Asia", "https://d2e1asnsl7br7b.cloudfront.net/7782e205e72f43aeb4a48ec97f66ebbe/index.m3u8", "https://www.google.com/s2/favicons?domain=channelnewsasia.com&sz=128", "NEWS", "SG", "OFFICIAL")
    )

    fun clearCaches() {
        artworkCache.clear()
        creditsCache.clear()
        artistBioCache.clear()
        radioCache.clear()
        iptvCache.clear()
        albumTracklistCache.clear()
    }

    private fun cleanMetadataQuery(title: String, artist: String): Pair<String, String> {
        val cleanTitle = title
            .replace(titleCleanupRegex, "")
            .replace(featCleanupRegex, "")
            .trim()
            .ifBlank { title.trim() }
        val cleanArtist = artist
            .replace(artistCleanupRegex, "")
            .split("·", "•", ",", "feat.", "ft.")
            .firstOrNull()
            ?.trim()
            .orEmpty()
            .takeIf { !it.equals("Unknown Artist", ignoreCase = true) && !it.equals("YouTube Music", ignoreCase = true) }
            .orEmpty()
        return cleanTitle to cleanArtist
    }

    fun resolveStationLogoUrl(
        rawFavicon: String?,
        homepageUrl: String?,
        streamUrl: String
    ): String? {
        val cleanFav = rawFavicon?.trim().orEmpty()
        if (cleanFav.startsWith("https://") || cleanFav.startsWith("http://")) {
            return cleanFav
        }
        val homeDomain = extractRootDomain(homepageUrl)
        if (!homeDomain.isNullOrBlank()) {
            return "https://www.google.com/s2/favicons?domain=$homeDomain&sz=128"
        }
        val streamDomain = extractRootDomain(streamUrl)
        if (!streamDomain.isNullOrBlank()) {
            return "https://www.google.com/s2/favicons?domain=$streamDomain&sz=128"
        }
        return null
    }

    private fun extractRootDomain(rawUrl: String?): String? {
        if (rawUrl.isNullOrBlank()) return null
        return runCatching {
            val host = URI(rawUrl.trim()).host?.lowercase(Locale.US)?.removePrefix("www.") ?: return@runCatching null
            if (host.isBlank() || host.all { it.isDigit() || it == '.' }) return@runCatching null
            val parts = host.split('.')
            if (parts.size >= 2) {
                val tail = "${parts[parts.size - 2]}.${parts.last()}"
                if (parts.size >= 3 && parts[parts.size - 2].length <= 3 && parts.last().length == 2) {
                    "${parts[parts.size - 3]}.$tail"
                } else {
                    tail
                }
            } else {
                host
            }
        }.getOrNull()
    }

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
     * Parallel 4-source online metadata & maximum-resolution artwork search:
     * Apple Music (3000x3000), Deezer (1400x1400), TheAudioDB, and MusicBrainz Cover Art Archive.
     */
    suspend fun searchOnlineArtworkAndTags(
        title: String,
        artist: String
    ): List<OnlineMetadataMatch> = withContext(Dispatchers.IO) {
        val (cleanTitle, cleanArtist) = cleanMetadataQuery(title, artist)
        val rawTerm = listOf(cleanArtist, cleanTitle)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .trim()
        if (rawTerm.isBlank()) return@withContext emptyList()

        val cacheKey = "v4_${rawTerm.lowercase(Locale.US)}"
        artworkCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }

        val encoded = URLEncoder.encode(rawTerm, "UTF-8")

        val combined = coroutineScope {
            val appleJob = async(Dispatchers.IO) {
                runCatching {
                    val body = httpGet("https://itunes.apple.com/search?term=$encoded&media=music&entity=song&limit=8")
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
                            val explicit = obj.optString("trackExplicitness").equals("explicit", ignoreCase = true)
                            if (trackName.isNotBlank() && artMax.startsWith("http")) {
                                add(
                                    OnlineMetadataMatch(
                                        title = trackName,
                                        artist = artistName.ifBlank { "Unknown Artist" },
                                        album = albumName.ifBlank { "Single" },
                                        genre = genre.ifBlank { "Pop" },
                                        year = year,
                                        artworkUrl = artMax,
                                        durationMs = obj.optLong("trackTimeMillis", 0L),
                                        trackNumber = obj.optInt("trackNumber", 0),
                                        discNumber = obj.optInt("discNumber", 1),
                                        explicit = explicit,
                                        previewUrl = obj.optString("previewUrl").trim()
                                    )
                                )
                            }
                        }
                    }
                }.getOrDefault(emptyList())
            }

            val deezerJob = async(Dispatchers.IO) {
                runCatching {
                    val body = httpGet("https://api.deezer.com/search?q=$encoded&limit=8")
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
                                        artworkUrl = coverMax,
                                        durationMs = obj.optLong("duration", 0L) * 1000L,
                                        explicit = obj.optBoolean("explicit_lyrics", false),
                                        previewUrl = obj.optString("preview").trim()
                                    )
                                )
                            }
                        }
                    }
                }.getOrDefault(emptyList())
            }

            val audioDbJob = async(Dispatchers.IO) {
                runCatching {
                    if (cleanArtist.isBlank() || cleanTitle.isBlank()) return@runCatching emptyList()
                    val sParam = URLEncoder.encode(cleanArtist, "UTF-8")
                    val tParam = URLEncoder.encode(cleanTitle, "UTF-8")
                    val body = httpGet("https://www.theaudiodb.com/api/v1/json/2/searchtrack.php?s=$sParam&t=$tParam")
                        ?: return@runCatching emptyList()
                    val tracksArr = JSONObject(body).optJSONArray("track") ?: return@runCatching emptyList()
                    buildList {
                        for (i in 0 until tracksArr.length()) {
                            val tObj = tracksArr.optJSONObject(i) ?: continue
                            val tName = tObj.optString("strTrack").trim()
                            val aName = tObj.optString("strArtist").trim()
                            val albName = tObj.optString("strAlbum").trim()
                            val genre = tObj.optString("strGenre").trim()
                            val thumb = tObj.optString("strTrackThumb").trim()
                            if (tName.isNotBlank() && thumb.startsWith("http")) {
                                add(
                                    OnlineMetadataMatch(
                                        title = tName,
                                        artist = aName.ifBlank { cleanArtist },
                                        album = albName.ifBlank { "Single" },
                                        genre = genre.ifBlank { "Music" },
                                        year = 2026,
                                        artworkUrl = thumb,
                                        durationMs = tObj.optLong("intDuration", 0L)
                                    )
                                )
                            }
                        }
                    }
                }.getOrDefault(emptyList())
            }

            val caaJob = async(Dispatchers.IO) {
                runCatching {
                    val mbQuery = if (cleanArtist.isNotBlank() && cleanTitle.isNotBlank()) {
                        "recording:\"$cleanTitle\" AND artist:\"$cleanArtist\""
                    } else {
                        rawTerm
                    }
                    val mbq = URLEncoder.encode(mbQuery, "UTF-8")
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
                            val frontUrl = "https://coverartarchive.org/release/$mbid/front"
                            if (isImageUrlReachable(frontUrl)) {
                                add(
                                    OnlineMetadataMatch(
                                        title = cleanTitle.ifBlank { relTitle },
                                        artist = relArtist.ifBlank { cleanArtist.ifBlank { "Unknown Artist" } },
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

            appleJob.await() + audioDbJob.await() + caaJob.await() + deezerJob.await()
        }

        val ranked = combined
            .distinctBy { "${it.title.lowercase(Locale.US)}|${it.artist.lowercase(Locale.US)}|${it.artworkUrl}" }
            .sortedByDescending { match ->
                var score = 0
                if (cleanTitle.isNotBlank() && match.title.equals(cleanTitle, ignoreCase = true)) score += 60
                else if (cleanTitle.isNotBlank() && match.title.contains(cleanTitle, ignoreCase = true)) score += 30
                if (cleanArtist.isNotBlank() && match.artist.equals(cleanArtist, ignoreCase = true)) score += 50
                else if (cleanArtist.isNotBlank() && match.artist.contains(cleanArtist, ignoreCase = true)) score += 25
                if (match.artworkUrl.contains("3000x3000")) score += 20
                score
            }

        if (ranked.isNotEmpty()) {
            artworkCache[cacheKey] = System.currentTimeMillis() to ranked
        }
        ranked
    }

    /**
     * Fetches the full official tracklist of an album via Apple Music / iTunes Lookup API.
     */
    suspend fun fetchAlbumTracklist(
        album: String,
        artist: String
    ): List<AlbumTracklistItem> = withContext(Dispatchers.IO) {
        val cleanAlb = album.trim()
        val cleanArt = artist.replace(artistCleanupRegex, "").trim()
        if (cleanAlb.isBlank()) return@withContext emptyList()
        val cacheKey = "${cleanArt.lowercase(Locale.US)}|${cleanAlb.lowercase(Locale.US)}"
        albumTracklistCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }

        val term = URLEncoder.encode("$cleanArt $cleanAlb".trim(), "UTF-8")
        val colId = runCatching {
            val body = httpGet("https://itunes.apple.com/search?term=$term&media=music&entity=album&limit=1")
                ?: return@runCatching 0L
            JSONObject(body).optJSONArray("results")?.optJSONObject(0)?.optLong("collectionId", 0L) ?: 0L
        }.getOrDefault(0L)
        if (colId <= 0L) return@withContext emptyList()

        val list = runCatching {
            val body = httpGet("https://itunes.apple.com/lookup?id=$colId&entity=song") ?: return@runCatching emptyList()
            val arr = JSONObject(body).optJSONArray("results") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    if (!o.optString("wrapperType").equals("track", ignoreCase = true)) continue
                    add(
                        AlbumTracklistItem(
                            trackNumber = o.optInt("trackNumber", size + 1),
                            discNumber = o.optInt("discNumber", 1),
                            title = o.optString("trackName").trim(),
                            artist = o.optString("artistName").trim(),
                            durationMs = o.optLong("trackTimeMillis", 0L),
                            explicit = o.optString("trackExplicitness").equals("explicit", ignoreCase = true)
                        )
                    )
                }
            }.sortedWith(compareBy({ it.discNumber }, { it.trackNumber }))
        }.getOrDefault(emptyList())

        if (list.isNotEmpty()) {
            albumTracklistCache[cacheKey] = System.currentTimeMillis() to list
        }
        list
    }

    /**
     * Fetches comprehensive global Radio-Browser stations using concurrent multi-mirror race
     * with large pagination support (up to 5000 per page + offset paging).
     */
    suspend fun fetchLiveRadioStations(
        tag: String = "all",
        query: String = "",
        countryCode: String = "ALL",
        limit: Int = 2500,
        offset: Int = 0
    ): List<OnlineRadioStation> = withContext(Dispatchers.IO) {
        val cleanTag = tag.trim().lowercase(Locale.US)
        val cleanQuery = query.trim()
        val cleanCountry = countryCode.trim().uppercase(Locale.US)
        val safeLimit = limit.coerceIn(100, 5000)
        val safeOffset = offset.coerceAtLeast(0)

        val cacheKey = "v4|$cleanTag|$cleanQuery|$cleanCountry|$safeLimit|$safeOffset"
        radioCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }

        val matchingCurated = if (safeOffset == 0) {
            curatedGlobalStations.filter { st ->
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
        } else {
            emptyList()
        }

        fun buildRadioUrl(host: String): String = when {
            cleanQuery.isNotBlank() && cleanCountry != "ALL" && cleanCountry.length == 2 -> {
                val q = URLEncoder.encode(cleanQuery, "UTF-8")
                "$host/json/stations/search?name=$q&countrycode=$cleanCountry&limit=$safeLimit&offset=$safeOffset&hidebroken=true&order=clickcount&reverse=true"
            }
            cleanQuery.isNotBlank() -> {
                val q = URLEncoder.encode(cleanQuery, "UTF-8")
                "$host/json/stations/search?name=$q&limit=$safeLimit&offset=$safeOffset&hidebroken=true&order=clickcount&reverse=true"
            }
            cleanCountry != "ALL" && cleanCountry.length == 2 && cleanTag != "all" && cleanTag.isNotBlank() -> {
                val t = URLEncoder.encode(cleanTag, "UTF-8")
                "$host/json/stations/search?countrycode=$cleanCountry&tag=$t&limit=$safeLimit&offset=$safeOffset&hidebroken=true&order=clickcount&reverse=true"
            }
            cleanCountry != "ALL" && cleanCountry.length == 2 -> {
                "$host/json/stations/bycountrycodeexact/$cleanCountry?limit=$safeLimit&offset=$safeOffset&hidebroken=true&order=clickcount&reverse=true"
            }
            cleanTag == "all" || cleanTag == "global" || cleanTag.isBlank() -> {
                "$host/json/stations/search?limit=$safeLimit&offset=$safeOffset&hidebroken=true&order=clickcount&reverse=true"
            }
            else -> {
                val t = URLEncoder.encode(cleanTag, "UTF-8")
                "$host/json/stations/bytag/$t?limit=$safeLimit&offset=$safeOffset&hidebroken=true&order=clickcount&reverse=true"
            }
        }

        val remoteWinner = withTimeoutOrNull(14_000L) {
            coroutineScope {
                val ch = Channel<List<OnlineRadioStation>>(capacity = Channel.UNLIMITED)
                val jobs = radioBrowserHosts.take(4).map { host ->
                    launch(Dispatchers.IO) {
                        val parsed = runCatching {
                            val body = httpGet(buildRadioUrl(host), readTimeoutMs = 13_000) ?: return@runCatching emptyList()
                            val arr = JSONArray(body)
                            buildList {
                                for (i in 0 until arr.length()) {
                                    val o = arr.optJSONObject(i) ?: continue
                                    val resolved = o.optString("url_resolved").trim().ifBlank { o.optString("url").trim() }
                                    val name = o.optString("name").trim()
                                    if (name.isBlank() || (!resolved.startsWith("http://") && !resolved.startsWith("https://"))) continue
                                    val rawFav = o.optString("favicon").trim()
                                    val homepage = o.optString("homepage").trim().takeIf { it.startsWith("http") }
                                    val logo = resolveStationLogoUrl(rawFav, homepage, resolved)
                                    val codec = o.optString("codec").trim().uppercase(Locale.US).ifBlank { "MP3" }
                                    add(
                                        OnlineRadioStation(
                                            id = o.optString("stationuuid").ifBlank { "rad_${safeOffset}_$i" },
                                            name = name,
                                            streamUrl = resolved,
                                            genre = o.optString("tags").split(',').firstOrNull()?.trim().orEmpty()
                                                .ifBlank { cleanTag.takeIf { it != "all" } ?: "radio" },
                                            country = o.optString("countrycode").trim()
                                                .ifBlank { cleanCountry.takeIf { it != "ALL" } ?: "INTL" },
                                            bitrateKbps = o.optInt("bitrate", 128).coerceAtLeast(64),
                                            faviconUrl = logo,
                                            homepageUrl = homepage,
                                            codec = codec,
                                            language = o.optString("language").trim(),
                                            votes = o.optInt("votes", 0)
                                        )
                                    )
                                }
                            }
                        }.getOrDefault(emptyList())
                        if (parsed.isNotEmpty()) ch.trySend(parsed)
                    }
                }
                val watcher = launch {
                    jobs.forEach { it.join() }
                    ch.close()
                }
                val won = ch.receiveCatching().getOrNull()
                watcher.cancel()
                jobs.forEach { it.cancel() }
                won
            }
        }.orEmpty()

        if (remoteWinner.isNotEmpty()) {
            val merged = (matchingCurated + remoteWinner).distinctBy { it.streamUrl }
            radioCache[cacheKey] = System.currentTimeMillis() to merged
            return@withContext merged
        }

        val fallback = if (safeOffset == 0) matchingCurated.ifEmpty { curatedGlobalStations } else emptyList()
        if (fallback.isNotEmpty()) {
            radioCache[cacheKey] = System.currentTimeMillis() to fallback
        }
        fallback
    }

    /**
     * Loads the complete worldwide IPTV master index across 8 public M3U8 aggregators
     * (iptv-org, Free-TV, Samsung TV Plus, Pluto TV, Plex Live, DistroTV, Rakuten TV).
     */
    suspend fun fetchAllGlobalIptvChannels(): List<IptvChannel> = withContext(Dispatchers.IO) {
        val cacheKey = "iptv_all_worldwide_v3"
        iptvCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }

        val fetchedLists = coroutineScope {
            globalIptvPlaylistSources.map { (provider, url) ->
                async(Dispatchers.IO) {
                    val raw = httpGet(url, accept = "*/*", readTimeoutMs = 16_000) ?: return@async emptyList()
                    parseM3uChannels(
                        m3uText = raw,
                        defaultCountry = "WORLD",
                        defaultCategory = "LIVE TV",
                        providerTag = provider
                    )
                }
            }.awaitAll()
        }.flatten()

        if (fetchedLists.isNotEmpty()) {
            val merged = (fetchedLists + verifiedFallbackIptvChannels).distinctBy { it.streamUrl }
            iptvCache[cacheKey] = System.currentTimeMillis() to merged
            return@withContext merged
        }
        verifiedFallbackIptvChannels
    }

    /**
     * Fetches live public IPTV channels for any country from iptv-org + jsDelivr mirrors
     * without injecting dead hardcoded streams.
     */
    suspend fun fetchIptvChannelsByCountry(countryCode: String): List<IptvChannel> = withContext(Dispatchers.IO) {
        val cc = countryCode.trim().lowercase(Locale.US)
        if (cc.isBlank() || cc == "all") {
            return@withContext fetchAllGlobalIptvChannels()
        }
        val cacheKey = "country_v3_$cc"
        iptvCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }

        val urls = listOf(
            "IPTV-ORG" to "https://iptv-org.github.io/iptv/countries/$cc.m3u",
            "IPTV-GH" to "https://raw.githubusercontent.com/iptv-org/iptv/gh-pages/countries/$cc.m3u",
            "IPTV-CDN" to "https://cdn.jsdelivr.net/gh/iptv-org/iptv@gh-pages/countries/$cc.m3u"
        )

        val remote = coroutineScope {
            urls.map { (provider, url) ->
                async(Dispatchers.IO) {
                    val raw = httpGet(url, accept = "*/*", readTimeoutMs = 14_000) ?: return@async emptyList()
                    parseM3uChannels(raw, defaultCountry = cc.uppercase(Locale.US), providerTag = provider)
                }
            }.awaitAll()
        }.flatten().distinctBy { it.streamUrl }

        if (remote.isNotEmpty()) {
            iptvCache[cacheKey] = System.currentTimeMillis() to remote
            return@withContext remote
        }
        verifiedFallbackIptvChannels.filter { it.countryCode.equals(cc, ignoreCase = true) }
            .ifEmpty { verifiedFallbackIptvChannels }
    }

    suspend fun fetchIptvChannelsByCategory(category: String): List<IptvChannel> = withContext(Dispatchers.IO) {
        val cat = category.trim().lowercase(Locale.US).ifBlank { "all" }
        if (cat == "all") {
            return@withContext fetchAllGlobalIptvChannels()
        }
        val cacheKey = "cat_v3_$cat"
        iptvCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }

        val urls = listOf(
            "IPTV-ORG" to "https://iptv-org.github.io/iptv/categories/$cat.m3u",
            "IPTV-GH" to "https://raw.githubusercontent.com/iptv-org/iptv/gh-pages/categories/$cat.m3u",
            "IPTV-CDN" to "https://cdn.jsdelivr.net/gh/iptv-org/iptv@gh-pages/categories/$cat.m3u"
        )

        val remote = coroutineScope {
            urls.map { (provider, url) ->
                async(Dispatchers.IO) {
                    val raw = httpGet(url, accept = "*/*", readTimeoutMs = 14_000) ?: return@async emptyList()
                    parseM3uChannels(raw, defaultCountry = "WORLD", defaultCategory = cat.uppercase(Locale.US), providerTag = provider)
                }
            }.awaitAll()
        }.flatten().distinctBy { it.streamUrl }

        if (remote.isNotEmpty()) {
            iptvCache[cacheKey] = System.currentTimeMillis() to remote
            return@withContext remote
        }
        verifiedFallbackIptvChannels.filter { it.category.equals(cat, ignoreCase = true) }
            .ifEmpty { verifiedFallbackIptvChannels }
    }

    suspend fun fetchIptvChannels(
        category: String = "all",
        countryCode: String = "ALL"
    ): List<IptvChannel> = withContext(Dispatchers.IO) {
        val cleanCat = category.trim().lowercase(Locale.US).ifBlank { "all" }
        val cleanCc = countryCode.trim().uppercase(Locale.US).ifBlank { "ALL" }
        when {
            cleanCc == "ALL" && cleanCat == "all" -> fetchAllGlobalIptvChannels()
            cleanCc == "ALL" -> fetchIptvChannelsByCategory(cleanCat)
            cleanCat == "all" -> fetchIptvChannelsByCountry(cleanCc)
            else -> {
                val byCountry = fetchIptvChannelsByCountry(cleanCc)
                val filtered = byCountry.filter { ch ->
                    ch.category.contains(cleanCat, ignoreCase = true) ||
                        ch.name.contains(cleanCat, ignoreCase = true)
                }
                filtered.ifEmpty { byCountry }
            }
        }
    }

    suspend fun searchIptvChannels(
        query: String,
        countryCode: String = "ALL",
        category: String = "all"
    ): List<IptvChannel> = withContext(Dispatchers.IO) {
        val pool = fetchIptvChannels(category = category, countryCode = countryCode)
        val q = query.trim().lowercase(Locale.US)
        if (q.isBlank()) return@withContext pool
        pool.filter { ch ->
            ch.name.lowercase(Locale.US).contains(q) ||
                ch.category.lowercase(Locale.US).contains(q) ||
                ch.countryCode.lowercase(Locale.US).contains(q) ||
                ch.providerTag.lowercase(Locale.US).contains(q)
        }
    }

    /**
     * Quickly verifies that an HLS (.m3u8) manifest returns HTTP 2xx and valid `#EXTM3U` content.
     */
    suspend fun verifyHlsStreamQuick(streamUrl: String): Boolean = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(streamUrl).openConnection() as? HttpURLConnection) ?: return@withContext false
            conn.requestMethod = "GET"
            conn.instanceFollowRedirects = true
            conn.connectTimeout = 3000
            conn.readTimeout = 3000
            conn.setRequestProperty("User-Agent", BOUNZE_UA)
            if (conn.responseCode !in 200..299) return@withContext false
            val head = conn.inputStream.bufferedReader().use { r ->
                val buf = CharArray(512)
                val n = r.read(buf)
                if (n > 0) String(buf, 0, n) else ""
            }
            head.contains("#EXTM3U", ignoreCase = true)
        } catch (_: Throwable) {
            false
        } finally {
            conn?.disconnect()
        }
    }

    private fun parseM3uChannels(
        m3uText: String,
        defaultCountry: String = "WORLD",
        defaultCategory: String = "LIVE TV",
        providerTag: String = "LIVE"
    ): List<IptvChannel> {
        val lines = m3uText.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        val out = ArrayList<IptvChannel>(lines.size / 2)
        val logoRegex = Regex("""tvg-logo="([^"]+)"""")
        val groupRegex = Regex("""group-title="([^"]+)"""")
        val idRegex = Regex("""tvg-id="([^"]+)"""")
        val countryRegex = Regex("""tvg-country="([^"]+)"""")

        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            if (line.startsWith("#EXTINF")) {
                var j = i + 1
                while (j < lines.size && lines[j].startsWith("#")) j++
                val nextUrl = lines.getOrNull(j).orEmpty()
                if (nextUrl.startsWith("http://") || nextUrl.startsWith("https://")) {
                    val name = line.substringAfterLast(',', "").trim().ifBlank { "Live Channel" }
                    val rawLogo = logoRegex.find(line)?.groupValues?.getOrNull(1)?.takeIf { it.startsWith("http") }
                    val group = groupRegex.find(line)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() } ?: defaultCategory
                    val cid = idRegex.find(line)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
                        ?: "tv_${out.size}_${name.hashCode()}"
                    val country = countryRegex.find(line)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
                        ?: cid.substringAfterLast('.', "").uppercase(Locale.US).takeIf { it.length == 2 }
                        ?: defaultCountry
                    out.add(
                        IptvChannel(
                            id = "${providerTag}_${cid}_${out.size}",
                            name = name,
                            streamUrl = nextUrl,
                            logoUrl = rawLogo ?: resolveStationLogoUrl(null, null, nextUrl),
                            category = group,
                            countryCode = country,
                            providerTag = providerTag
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
     * Parallel 4-source extended track credits & technical attributes:
     * Apple Music, Deezer (ISRC, BPM, Release Date), MusicBrainz (Composer, Producer, Lyricist),
     * and TheAudioDB (Mood, Genre).
     */
    suspend fun fetchExtendedTrackCredits(
        title: String,
        artist: String
    ): TrackCreditsInfo = withContext(Dispatchers.IO) {
        val (cleanTitle, cleanArtist) = cleanMetadataQuery(title, artist)
        val cacheKey = "v4_${cleanArtist.lowercase(Locale.US)}|${cleanTitle.lowercase(Locale.US)}"
        creditsCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }

        val term = URLEncoder.encode("$cleanArtist $cleanTitle".trim(), "UTF-8")

        val result = coroutineScope {
            val appleDeferred = async(Dispatchers.IO) {
                var albumArtist = cleanArtist
                var discNumber = "1"
                var trackNumber = ""
                var releaseDate = ""
                var copyright = ""
                var distributor = ""
                var genre = ""
                var explicit = false
                var previewUrl = ""
                var artworkUrl = ""
                runCatching {
                    val body = httpGet("https://itunes.apple.com/search?term=$term&media=music&entity=song&limit=1")
                    val obj = body?.let { JSONObject(it).optJSONArray("results")?.optJSONObject(0) }
                    if (obj != null) {
                        albumArtist = obj.optString("collectionArtistName").ifBlank { obj.optString("artistName").ifBlank { albumArtist } }
                        val dNum = obj.optInt("discNumber", 1)
                        val dCnt = obj.optInt("discCount", 1)
                        discNumber = if (dCnt > 1) "$dNum / $dCnt" else "$dNum"
                        val tNum = obj.optInt("trackNumber", 0)
                        val tCnt = obj.optInt("trackCount", 0)
                        trackNumber = if (tNum > 0 && tCnt > 0) "$tNum / $tCnt" else if (tNum > 0) "$tNum" else ""
                        releaseDate = obj.optString("releaseDate").take(10)
                        genre = obj.optString("primaryGenreName").trim()
                        explicit = obj.optString("trackExplicitness").equals("explicit", ignoreCase = true)
                        previewUrl = obj.optString("previewUrl").trim()
                        artworkUrl = upgradeToMaxResArtwork(obj.optString("artworkUrl100").trim())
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
                    trackNumber = trackNumber,
                    releaseDate = releaseDate,
                    copyright = copyright,
                    genre = genre,
                    explicit = explicit,
                    previewUrl = previewUrl,
                    artworkUrl = artworkUrl
                )
            }

            val deezerDeferred = async(Dispatchers.IO) {
                var isrc = ""
                var releaseDate = ""
                var bpm = 0
                runCatching {
                    val searchBody = httpGet("https://api.deezer.com/search?q=$term&limit=1")
                    val dzId = searchBody?.let { JSONObject(it).optJSONArray("data")?.optJSONObject(0)?.optLong("id", 0L) } ?: 0L
                    if (dzId > 0L) {
                        val detailBody = httpGet("https://api.deezer.com/track/$dzId")
                        if (detailBody != null) {
                            val dObj = JSONObject(detailBody)
                            isrc = dObj.optString("isrc").trim()
                            releaseDate = dObj.optString("release_date").take(10)
                            bpm = dObj.optDouble("bpm", 0.0).toInt().coerceIn(0, 260)
                        }
                    }
                }
                Triple(isrc, releaseDate, bpm)
            }

            val audioDbDeferred = async(Dispatchers.IO) {
                var mood = ""
                var genre = ""
                runCatching {
                    if (cleanArtist.isNotBlank() && cleanTitle.isNotBlank()) {
                        val sParam = URLEncoder.encode(cleanArtist, "UTF-8")
                        val tParam = URLEncoder.encode(cleanTitle, "UTF-8")
                        val body = httpGet("https://www.theaudiodb.com/api/v1/json/2/searchtrack.php?s=$sParam&t=$tParam")
                        val tObj = body?.let { JSONObject(it).optJSONArray("track")?.optJSONObject(0) }
                        if (tObj != null) {
                            mood = tObj.optString("strMood").trim()
                            genre = tObj.optString("strGenre").trim()
                        }
                    }
                }
                mood to genre
            }

            val mbDeferred = async(Dispatchers.IO) {
                var isrc = ""
                var composer = ""
                var producer = ""
                var label = ""
                runCatching {
                    val mbQuery = if (cleanArtist.isNotBlank()) {
                        URLEncoder.encode("recording:\"$cleanTitle\" AND artist:\"$cleanArtist\"", "UTF-8")
                    } else {
                        URLEncoder.encode("recording:\"$cleanTitle\"", "UTF-8")
                    }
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
                                            rType.contains("producer") || rType.contains("mix") -> producers.add(name)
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
                listOf(isrc, composer, producer, label)
            }

            val apple = appleDeferred.await()
            val (dzIsrc, dzDate, dzBpm) = deezerDeferred.await()
            val (adbMood, adbGenre) = audioDbDeferred.await()
            val mbParts = mbDeferred.await()

            TrackCreditsInfo(
                albumArtist = apple.albumArtist,
                composer = mbParts.getOrNull(1).orEmpty(),
                producer = mbParts.getOrNull(2).orEmpty(),
                distributor = apple.distributor.ifBlank { mbParts.getOrNull(3).orEmpty() },
                isrc = dzIsrc.ifBlank { mbParts.getOrNull(0).orEmpty() },
                discNumber = apple.discNumber,
                trackNumber = apple.trackNumber,
                releaseDate = apple.releaseDate.ifBlank { dzDate },
                copyright = apple.copyright,
                bpm = dzBpm,
                mood = adbMood,
                genre = apple.genre.ifBlank { adbGenre },
                explicit = apple.explicit,
                previewUrl = apple.previewUrl,
                artworkUrl = apple.artworkUrl
            )
        }

        creditsCache[cacheKey] = System.currentTimeMillis() to result
        result
    }

    /**
     * Parallel 3-source Artist Biography, Portrait, Discography & Stats Finder.
     */
    suspend fun fetchArtistBio(artist: String): ArtistBioInfo? = withContext(Dispatchers.IO) {
        val clean = artist
            .replace(artistCleanupRegex, "")
            .split("·", "•", ",", "&", "feat.", "ft.")
            .firstOrNull()
            ?.trim()
            .orEmpty()
        if (clean.isBlank() || clean.equals("Unknown Artist", ignoreCase = true) || clean.equals("YouTube Music", ignoreCase = true)) {
            return@withContext null
        }
        val cacheKey = "v4_${clean.lowercase(Locale.US)}"
        artistBioCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }

        val bio = coroutineScope {
            val wikiDef = async(Dispatchers.IO) {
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
                        thumbnailUrl = obj.optJSONObject("originalimage")?.optString("source")
                            ?.ifBlank { obj.optJSONObject("thumbnail")?.optString("source") }
                    )
                }.getOrNull()
            }

            val audioDbDef = async(Dispatchers.IO) {
                runCatching {
                    val encoded = URLEncoder.encode(clean, "UTF-8")
                    val body = httpGet("https://www.theaudiodb.com/api/v1/json/2/search.php?s=$encoded") ?: return@runCatching null
                    val artObj = JSONObject(body).optJSONArray("artists")?.optJSONObject(0) ?: return@runCatching null
                    val bioText = artObj.optString("strBiographyEN").trim()
                    val genre = artObj.optString("strGenre").trim()
                    val style = artObj.optString("strStyle").trim()
                    val country = artObj.optString("strCountry").trim()
                    val formed = artObj.optString("intFormedYear").trim().takeIf { it != "0" }.orEmpty()
                    val thumb = artObj.optString("strArtistThumb").trim().takeIf { it.startsWith("http") }
                    if (bioText.isBlank() && thumb == null) return@runCatching null
                    val genres = listOf(genre, style).filter { it.isNotBlank() }.distinct()
                    val tagline = listOf(genre, country).filter { it.isNotBlank() }.joinToString(" · ")
                    ArtistBioInfo(
                        name = artObj.optString("strArtist").ifBlank { clean },
                        tagline = tagline,
                        summary = bioText.ifBlank { "Featured recording artist ($tagline)." },
                        thumbnailUrl = thumb,
                        country = country,
                        formedYear = formed,
                        genres = genres
                    )
                }.getOrNull()
            }

            val deezerDef = async(Dispatchers.IO) {
                runCatching {
                    val encoded = URLEncoder.encode(clean, "UTF-8")
                    val body = httpGet("https://api.deezer.com/search/artist?q=$encoded&limit=1") ?: return@runCatching null
                    val obj = JSONObject(body).optJSONArray("data")?.optJSONObject(0) ?: return@runCatching null
                    val pic = obj.optString("picture_xl").ifBlank { obj.optString("picture_big") }.takeIf { it.startsWith("http") }
                    val fans = obj.optInt("nb_fan", 0)
                    ArtistBioInfo(
                        name = obj.optString("name").ifBlank { clean },
                        tagline = if (fans > 0) "${String.format(Locale.US, "%,d", fans)} listeners" else "Recording Artist",
                        summary = "",
                        thumbnailUrl = pic,
                        fanCount = fans
                    )
                }.getOrNull()
            }

            val topAlbumsDef = async(Dispatchers.IO) {
                runCatching {
                    val encoded = URLEncoder.encode(clean, "UTF-8")
                    val body = httpGet("https://itunes.apple.com/search?term=$encoded&media=music&entity=album&limit=5")
                        ?: return@runCatching emptyList()
                    val arr = JSONObject(body).optJSONArray("results") ?: return@runCatching emptyList()
                    buildList {
                        for (i in 0 until arr.length()) {
                            val alb = arr.optJSONObject(i)?.optString("collectionName")?.trim().orEmpty()
                            if (alb.isNotBlank()) add(alb)
                        }
                    }.distinct()
                }.getOrDefault(emptyList())
            }

            val wiki = wikiDef.await()
            val adb = audioDbDef.await()
            val dz = deezerDef.await()
            val albums = topAlbumsDef.await()

            when {
                wiki != null -> wiki.copy(
                    tagline = wiki.tagline.ifBlank { adb?.tagline.orEmpty() },
                    thumbnailUrl = wiki.thumbnailUrl ?: adb?.thumbnailUrl ?: dz?.thumbnailUrl,
                    country = adb?.country.orEmpty(),
                    formedYear = adb?.formedYear.orEmpty(),
                    genres = adb?.genres.orEmpty(),
                    fanCount = dz?.fanCount ?: 0,
                    topAlbums = albums
                )
                adb != null -> adb.copy(
                    thumbnailUrl = adb.thumbnailUrl ?: dz?.thumbnailUrl,
                    fanCount = dz?.fanCount ?: 0,
                    topAlbums = albums
                )
                dz != null -> dz.copy(
                    summary = "${dz.name} is an active recording artist available to stream and explore across BOUNZE!.",
                    topAlbums = albums
                )
                else -> null
            }
        }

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

    private fun httpGet(
        endpoint: String,
        accept: String = "application/json",
        readTimeoutMs: Int = 9000
    ): String? {
        val conn = (URL(endpoint).openConnection() as? HttpURLConnection) ?: return null
        return try {
            conn.requestMethod = "GET"
            conn.instanceFollowRedirects = true
            conn.connectTimeout = 7000
            conn.readTimeout = readTimeoutMs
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
