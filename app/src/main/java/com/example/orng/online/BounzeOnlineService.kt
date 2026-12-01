package com.example.orng.online

import kotlinx.coroutines.Dispatchers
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

object BounzeOnlineService {

    private const val BOUNZE_UA = "BounzeAudioStudio/2.5 (Android; contact@bounze.app)"

    private val artworkCache = ConcurrentHashMap<String, List<OnlineMetadataMatch>>()
    private val creditsCache = ConcurrentHashMap<String, TrackCreditsInfo>()
    private val artistBioCache = ConcurrentHashMap<String, ArtistBioInfo>()
    private val iptvCache = ConcurrentHashMap<String, List<IptvChannel>>()

    private val radioBrowserHosts = listOf(
        "https://de1.api.radio-browser.info",
        "https://nl1.api.radio-browser.info",
        "https://at1.api.radio-browser.info",
        "https://fr1.api.radio-browser.info"
    )

    val radioGenrePacks: List<RadioGenrePack> = listOf(
        RadioGenrePack("all", "Global Top", "WORLD", 0xFFCCFF00),
        RadioGenrePack("lofi", "Lo-Fi & Chill", "STUDY", 0xFF7CD4FF),
        RadioGenrePack("pop", "Pop & Hits", "TOP", 0xFFFF9F68),
        RadioGenrePack("kpop", "K-Pop", "SEOUL", 0xFFFDA4AF),
        RadioGenrePack("citypop", "City Pop & J-Pop", "TOKYO", 0xFFFFE548),
        RadioGenrePack("electronic", "Electronic", "CLUB", 0xFF4BE3B0),
        RadioGenrePack("synthwave", "Synthwave", "NEON", 0xFFFF9DE2),
        RadioGenrePack("jazz", "Jazz Lounge", "VINYL", 0xFFFFD84D),
        RadioGenrePack("ambient", "Ambient", "DRIFT", 0xFFC7B8FF),
        RadioGenrePack("rock", "Indie & Rock", "STAGE", 0xFFFF6B57),
        RadioGenrePack("hiphop", "Hip-Hop & R&B", "BEATS", 0xFFA8F5D4),
        RadioGenrePack("classical", "Classical", "ORCH", 0xFFE0E7FF),
        RadioGenrePack("news", "News & Talk", "LIVE", 0xFFD9F99D)
    )

    val allCountriesAndDependencies: List<RadioCountryOption> = listOf(
        RadioCountryOption("ALL", "Worldwide"),
        RadioCountryOption("AF", "Afghanistan"),
        RadioCountryOption("AX", "Aland Islands"),
        RadioCountryOption("AL", "Albania"),
        RadioCountryOption("DZ", "Algeria"),
        RadioCountryOption("AS", "American Samoa"),
        RadioCountryOption("AD", "Andorra"),
        RadioCountryOption("AO", "Angola"),
        RadioCountryOption("AI", "Anguilla"),
        RadioCountryOption("AQ", "Antarctica"),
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
        RadioCountryOption("BQ", "Bonaire, Sint Eustatius and Saba"),
        RadioCountryOption("BA", "Bosnia and Herzegovina"),
        RadioCountryOption("BW", "Botswana"),
        RadioCountryOption("BV", "Bouvet Island"),
        RadioCountryOption("BR", "Brazil"),
        RadioCountryOption("IO", "British Indian Ocean Territory"),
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
        RadioCountryOption("CX", "Christmas Island"),
        RadioCountryOption("CC", "Cocos (Keeling) Islands"),
        RadioCountryOption("CO", "Colombia"),
        RadioCountryOption("KM", "Comoros"),
        RadioCountryOption("CG", "Congo"),
        RadioCountryOption("CD", "Congo (DRC)"),
        RadioCountryOption("CK", "Cook Islands"),
        RadioCountryOption("CR", "Costa Rica"),
        RadioCountryOption("CI", "Cote d'Ivoire"),
        RadioCountryOption("HR", "Croatia"),
        RadioCountryOption("CU", "Cuba"),
        RadioCountryOption("CW", "Curacao"),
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
        RadioCountryOption("FK", "Falkland Islands"),
        RadioCountryOption("FO", "Faroe Islands"),
        RadioCountryOption("FJ", "Fiji"),
        RadioCountryOption("FI", "Finland"),
        RadioCountryOption("FR", "France"),
        RadioCountryOption("GF", "French Guiana"),
        RadioCountryOption("PF", "French Polynesia"),
        RadioCountryOption("TF", "French Southern Territories"),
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
        RadioCountryOption("HM", "Heard Island and McDonald Islands"),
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
        RadioCountryOption("JP", "Japan"),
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
        RadioCountryOption("MO", "Macau"),
        RadioCountryOption("MG", "Madagascar"),
        RadioCountryOption("MW", "Malawi"),
        RadioCountryOption("MY", "Malaysia"),
        RadioCountryOption("MV", "Maldives"),
        RadioCountryOption("ML", "Mali"),
        RadioCountryOption("MT", "Malta"),
        RadioCountryOption("MH", "Marshall Islands"),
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
        RadioCountryOption("NR", "Nauru"),
        RadioCountryOption("NP", "Nepal"),
        RadioCountryOption("NL", "Netherlands"),
        RadioCountryOption("NC", "New Caledonia"),
        RadioCountryOption("NZ", "New Zealand"),
        RadioCountryOption("NI", "Nicaragua"),
        RadioCountryOption("NE", "Niger"),
        RadioCountryOption("NG", "Nigeria"),
        RadioCountryOption("NU", "Niue"),
        RadioCountryOption("NF", "Norfolk Island"),
        RadioCountryOption("KP", "North Korea"),
        RadioCountryOption("MK", "North Macedonia"),
        RadioCountryOption("MP", "Northern Mariana Islands"),
        RadioCountryOption("NO", "Norway"),
        RadioCountryOption("OM", "Oman"),
        RadioCountryOption("PK", "Pakistan"),
        RadioCountryOption("PW", "Palau"),
        RadioCountryOption("PS", "Palestine"),
        RadioCountryOption("PA", "Panama"),
        RadioCountryOption("PG", "Papua New Guinea"),
        RadioCountryOption("PY", "Paraguay"),
        RadioCountryOption("PE", "Peru"),
        RadioCountryOption("PH", "Philippines"),
        RadioCountryOption("PN", "Pitcairn Islands"),
        RadioCountryOption("PL", "Poland"),
        RadioCountryOption("PT", "Portugal"),
        RadioCountryOption("PR", "Puerto Rico"),
        RadioCountryOption("QA", "Qatar"),
        RadioCountryOption("RE", "Reunion"),
        RadioCountryOption("RO", "Romania"),
        RadioCountryOption("RU", "Russia"),
        RadioCountryOption("RW", "Rwanda"),
        RadioCountryOption("BL", "Saint Barthelemy"),
        RadioCountryOption("SH", "Saint Helena, Ascension and Tristan da Cunha"),
        RadioCountryOption("KN", "Saint Kitts and Nevis"),
        RadioCountryOption("LC", "Saint Lucia"),
        RadioCountryOption("MF", "Saint Martin"),
        RadioCountryOption("PM", "Saint Pierre and Miquelon"),
        RadioCountryOption("VC", "Saint Vincent and the Grenadines"),
        RadioCountryOption("WS", "Samoa"),
        RadioCountryOption("SM", "San Marino"),
        RadioCountryOption("ST", "Sao Tome and Principe"),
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
        RadioCountryOption("GS", "South Georgia and the South Sandwich Islands"),
        RadioCountryOption("KR", "South Korea"),
        RadioCountryOption("SS", "South Sudan"),
        RadioCountryOption("ES", "Spain"),
        RadioCountryOption("LK", "Sri Lanka"),
        RadioCountryOption("SD", "Sudan"),
        RadioCountryOption("SR", "Suriname"),
        RadioCountryOption("SJ", "Svalbard and Jan Mayen"),
        RadioCountryOption("SE", "Sweden"),
        RadioCountryOption("CH", "Switzerland"),
        RadioCountryOption("SY", "Syria"),
        RadioCountryOption("TW", "Taiwan"),
        RadioCountryOption("TJ", "Tajikistan"),
        RadioCountryOption("TZ", "Tanzania"),
        RadioCountryOption("TH", "Thailand"),
        RadioCountryOption("TL", "Timor-Leste"),
        RadioCountryOption("TG", "Togo"),
        RadioCountryOption("TK", "Tokelau"),
        RadioCountryOption("TO", "Tonga"),
        RadioCountryOption("TT", "Trinidad and Tobago"),
        RadioCountryOption("TN", "Tunisia"),
        RadioCountryOption("TR", "Turkey"),
        RadioCountryOption("TM", "Turkmenistan"),
        RadioCountryOption("TC", "Turks and Caicos Islands"),
        RadioCountryOption("TV", "Tuvalu"),
        RadioCountryOption("UG", "Uganda"),
        RadioCountryOption("UA", "Ukraine"),
        RadioCountryOption("AE", "United Arab Emirates"),
        RadioCountryOption("GB", "United Kingdom"),
        RadioCountryOption("US", "United States"),
        RadioCountryOption("UM", "United States Minor Outlying Islands"),
        RadioCountryOption("VI", "United States Virgin Islands"),
        RadioCountryOption("UY", "Uruguay"),
        RadioCountryOption("UZ", "Uzbekistan"),
        RadioCountryOption("VU", "Vanuatu"),
        RadioCountryOption("VA", "Vatican City"),
        RadioCountryOption("VE", "Venezuela"),
        RadioCountryOption("VN", "Vietnam"),
        RadioCountryOption("WF", "Wallis and Futuna"),
        RadioCountryOption("EH", "Western Sahara"),
        RadioCountryOption("YE", "Yemen"),
        RadioCountryOption("ZM", "Zambia"),
        RadioCountryOption("ZW", "Zimbabwe")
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
        query: String = "",
        countryCode: String = "ALL",
        limit: Int = 80
    ): List<OnlineRadioStation> = withContext(Dispatchers.IO) {
        val cleanTag = tag.trim().lowercase(Locale.US)
        val cleanQuery = query.trim()
        val cleanCountry = countryCode.trim().uppercase(Locale.US)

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
                return@withContext (matchingCurated + remote).distinctBy { it.streamUrl }
            }
        }

        matchingCurated.ifEmpty { curatedGlobalStations }
    }

    suspend fun fetchIptvChannelsByCountry(countryCode: String): List<IptvChannel> = withContext(Dispatchers.IO) {
        val cc = countryCode.trim().lowercase(Locale.US)
        if (cc.isBlank() || cc == "all") {
            return@withContext fetchIptvChannelsByCategory("music")
        }
        val cacheKey = "country_$cc"
        iptvCache[cacheKey]?.let { return@withContext it }

        val url = "https://iptv-org.github.io/iptv/countries/$cc.m3u"
        val raw = httpGet(url, accept = "*/*") ?: return@withContext emptyList()
        val parsed = parseM3uChannels(raw, defaultCountry = cc.uppercase(Locale.US))
        if (parsed.isNotEmpty()) iptvCache[cacheKey] = parsed
        parsed
    }

    suspend fun fetchIptvChannelsByCategory(category: String): List<IptvChannel> = withContext(Dispatchers.IO) {
        val cat = category.trim().lowercase(Locale.US).ifBlank { "music" }
        val cacheKey = "cat_$cat"
        iptvCache[cacheKey]?.let { return@withContext it }

        val url = "https://iptv-org.github.io/iptv/categories/$cat.m3u"
        val raw = httpGet(url, accept = "*/*") ?: return@withContext emptyList()
        val parsed = parseM3uChannels(raw, defaultCountry = "WORLD", defaultCategory = cat.uppercase(Locale.US))
        if (parsed.isNotEmpty()) iptvCache[cacheKey] = parsed
        parsed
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
                val nextUrl = lines.getOrNull(i + 1).orEmpty()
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
                    i += 2
                    continue
                }
            }
            i++
        }
        return out.distinctBy { it.streamUrl }.take(250)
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

    private fun httpGet(endpoint: String, accept: String = "application/json"): String? {
        val conn = (URL(endpoint).openConnection() as? HttpURLConnection) ?: return null
        return try {
            conn.requestMethod = "GET"
            conn.connectTimeout = 6000
            conn.readTimeout = 8000
            conn.setRequestProperty("User-Agent", BOUNZE_UA)
            conn.setRequestProperty("Accept", accept)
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
