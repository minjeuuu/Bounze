package com.example.orng.online

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLEncoder
import java.text.Normalizer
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
    val previewUrl: String = "",
    val sourceProvider: String = ""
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
    val lyricist: String = "",
    val arranger: String = "",
    val mixer: String = "",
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
    val topAlbums: List<String> = emptyList(),
    val relatedArtists: List<String> = emptyList()
)

data class AlbumTracklistItem(
    val trackNumber: Int,
    val discNumber: Int,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val explicit: Boolean = false,
    val previewUrl: String = ""
)

object BounzeOnlineService {

    private const val BOUNZE_UA = "BounzeAudioStudio/3.3 (Android; contact@bounze.app)"
    private const val CACHE_TTL_MS = 25 * 60 * 1000L

    private val artworkCache = ConcurrentHashMap<String, Pair<Long, List<OnlineMetadataMatch>>>()
    private val creditsCache = ConcurrentHashMap<String, Pair<Long, TrackCreditsInfo>>()
    private val artistBioCache = ConcurrentHashMap<String, Pair<Long, ArtistBioInfo>>()
    private val artistTopTracksCache = ConcurrentHashMap<String, Pair<Long, List<OnlineMetadataMatch>>>()
    private val relatedArtistsCache = ConcurrentHashMap<String, Pair<Long, List<String>>>()
    private val radioCache = ConcurrentHashMap<String, Pair<Long, List<OnlineRadioStation>>>()
    private val somaFmCache = ConcurrentHashMap<String, Pair<Long, List<OnlineRadioStation>>>()
    private val icecastDirCache = ConcurrentHashMap<String, Pair<Long, List<OnlineRadioStation>>>()
    private val iptvCache = ConcurrentHashMap<String, Pair<Long, List<IptvChannel>>>()
    private val albumTracklistCache = ConcurrentHashMap<String, Pair<Long, List<AlbumTracklistItem>>>()

    private val radioBrowserHosts = listOf(
        "https://de2.api.radio-browser.info",
        "https://fi1.api.radio-browser.info",
        "https://at1.api.radio-browser.info",
        "https://de1.api.radio-browser.info",
        "https://all.api.radio-browser.info",
        "https://nl1.api.radio-browser.info",
        "https://fr1.api.radio-browser.info",
        "https://us1.api.radio-browser.info",
        "https://gb1.api.radio-browser.info",
        "https://api.radio-browser.info"
    )

    private val openM3uRadioSources = listOf(
        "TDT-RADIO" to "https://www.tdtchannels.com/lists/radio.m3u8",
        "NZ-RADIO" to "https://i.mjh.nz/nz/raw-radio.m3u8",
        "AU-RADIO" to "https://i.mjh.nz/au/Sydney/raw-radio.m3u8",
        "PUBLIC-POP" to "https://raw.githubusercontent.com/junguler/m3u-radio-music-playlists/main/pop.m3u",
        "PUBLIC-LOFI" to "https://raw.githubusercontent.com/junguler/m3u-radio-music-playlists/main/lofi.m3u",
        "PUBLIC-JAZZ" to "https://raw.githubusercontent.com/junguler/m3u-radio-music-playlists/main/jazz.m3u",
        "PUBLIC-ROCK" to "https://raw.githubusercontent.com/junguler/m3u-radio-music-playlists/main/rock.m3u",
        "PUBLIC-ELECTRONIC" to "https://raw.githubusercontent.com/junguler/m3u-radio-music-playlists/main/electronic.m3u",
        "PUBLIC-HIPHOP" to "https://raw.githubusercontent.com/junguler/m3u-radio-music-playlists/main/hip-hop.m3u",
        "PUBLIC-CLASSICAL" to "https://raw.githubusercontent.com/junguler/m3u-radio-music-playlists/main/classical.m3u",
        "PUBLIC-NEWS" to "https://raw.githubusercontent.com/junguler/m3u-radio-music-playlists/main/news.m3u",
        "PUBLIC-ALL" to "https://raw.githubusercontent.com/junguler/m3u-radio-music-playlists/main/---everything-full.m3u"
    )

    private val extraRadioDirCache = ConcurrentHashMap<String, Pair<Long, List<OnlineRadioStation>>>()

    /**
     * 68+ publicly maintained global FAST, Open Public & IPTV M3U8 playlist aggregators.
     * Preserves every existing source and expands worldwide coverage across FAST networks,
     * public broadcasters, categories, and countries.
     */
    private val globalIptvPlaylistSources = listOf(
        "PLUTO-US" to "https://raw.githubusercontent.com/BuddyChewChew/iptv/main/pluto_us.m3u",
        "PLEX-LIVE" to "https://raw.githubusercontent.com/BuddyChewChew/iptv/main/plex.m3u",
        "SAMSUNG-PLUS" to "https://raw.githubusercontent.com/BuddyChewChew/iptv/main/samsungtvplus.m3u",
        "STIRR-TV" to "https://raw.githubusercontent.com/BuddyChewChew/iptv/main/stirr.m3u",
        "DISTRO-TV" to "https://raw.githubusercontent.com/iptv-org/iptv/master/streams/us_distro.m3u",
        "PH-TV-MIRROR" to "https://cdn.jsdelivr.net/gh/iptv-org/iptv@gh-pages/countries/ph.m3u",
        "JP-TV-MIRROR" to "https://cdn.jsdelivr.net/gh/iptv-org/iptv@gh-pages/countries/jp.m3u",
        "KR-TV-MIRROR" to "https://cdn.jsdelivr.net/gh/iptv-org/iptv@gh-pages/countries/kr.m3u",
        "MUSIC-TV-MIRROR" to "https://cdn.jsdelivr.net/gh/iptv-org/iptv@gh-pages/categories/music.m3u",
        "MOVIES-TV-MIRROR" to "https://cdn.jsdelivr.net/gh/iptv-org/iptv@gh-pages/categories/movies.m3u",
        "NEWS-TV-MIRROR" to "https://cdn.jsdelivr.net/gh/iptv-org/iptv@gh-pages/categories/news.m3u",
        "IPTV-ORG" to "https://iptv-org.github.io/iptv/index.m3u",
        "FREE-TV" to "https://raw.githubusercontent.com/Free-TV/IPTV/master/playlist.m3u8",
        "FREE-TV" to "https://cdn.jsdelivr.net/gh/Free-TV/IPTV@master/playlist.m3u8",
        "SAMSUNG-TV+" to "https://i.mjh.nz/SamsungTVPlus/all.m3u8",
        "SAMSUNG-TV+" to "https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/main/playlists/samsungtvplus_all.m3u",
        "PLUTO-TV" to "https://i.mjh.nz/PlutoTV/all.m3u8",
        "PLUTO-TV" to "https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/main/playlists/plutotv_all.m3u",
        "PLEX-LIVE" to "https://i.mjh.nz/Plex/all.m3u8",
        "PLEX-LIVE" to "https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/main/playlists/plex_all.m3u",
        "PBS-PUBLIC" to "https://i.mjh.nz/PBS/all.m3u8",
        "TDT-EUROPE" to "https://www.tdtchannels.com/lists/tv.m3u8",
        "DISTRO-TV" to "https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/main/playlists/distrotv_all.m3u",
        "DISTRO-TV" to "https://www.apsattv.com/distro.m3u",
        "RAKUTEN" to "https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/main/playlists/rakutentv_all.m3u",
        "LG-CHANNELS" to "https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/main/playlists/lgchannels_all.m3u",
        "SLING-FREE" to "https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/main/playlists/sling_all.m3u",
        "VIZIO-FREE" to "https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/main/playlists/vizio_all.m3u",
        "VIZIO-FREE" to "https://www.apsattv.com/vizio.m3u",
        "TIVO-PLUS" to "https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/main/playlists/tivo_all.m3u",
        "LOCALNOW" to "https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/main/playlists/localnow_all.m3u",
        "LOCALNOW" to "https://www.apsattv.com/localnow.m3u",
        "ROKU" to "https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/main/playlists/roku_all.m3u",
        "ROKU" to "https://i.mjh.nz/Roku/all.m3u8",
        "TUBI" to "https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/main/playlists/tubi_all.m3u",
        "XUMO" to "https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/main/playlists/xumo_all.m3u",
        "XUMO" to "https://www.apsattv.com/xumo.m3u",
        "STIRR-TV" to "https://i.mjh.nz/Stirr/all.m3u8",
        "STIRR-TV" to "https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/main/playlists/stirr_all.m3u",
        "REDBOX-LIVE" to "https://www.apsattv.com/redbox.m3u",
        "MOVEONJOY" to "https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/main/playlists/moveonjoy_all.m3u",
        "TABLO-TV" to "https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/main/playlists/tablo_all.m3u",
        "NZ-FREEVIEW" to "https://i.mjh.nz/nz/raw-tv.m3u8",
        "AU-FREEVIEW" to "https://i.mjh.nz/au/Sydney/raw-tv.m3u8",
        "MUSIC-TV" to "https://iptv-org.github.io/iptv/categories/music.m3u",
        "MOVIES-TV" to "https://iptv-org.github.io/iptv/categories/movies.m3u",
        "ANIME-TV" to "https://iptv-org.github.io/iptv/categories/animation.m3u",
        "NEWS-TV" to "https://iptv-org.github.io/iptv/categories/news.m3u",
        "SPORTS-TV" to "https://iptv-org.github.io/iptv/categories/sports.m3u",
        "DOCS-TV" to "https://iptv-org.github.io/iptv/categories/documentary.m3u",
        "SCIENCE-TV" to "https://iptv-org.github.io/iptv/categories/science.m3u",
        "KIDS-TV" to "https://iptv-org.github.io/iptv/categories/kids.m3u",
        "ENTERTAINMENT-TV" to "https://iptv-org.github.io/iptv/categories/entertainment.m3u",
        "COMEDY-TV" to "https://iptv-org.github.io/iptv/categories/comedy.m3u",
        "LIFESTYLE-TV" to "https://iptv-org.github.io/iptv/categories/lifestyle.m3u",
        "CLASSIC-TV" to "https://iptv-org.github.io/iptv/categories/classic.m3u",
        "EDUCATION-TV" to "https://iptv-org.github.io/iptv/categories/education.m3u",
        "CULTURE-TV" to "https://iptv-org.github.io/iptv/categories/culture.m3u",
        "TRAVEL-TV" to "https://iptv-org.github.io/iptv/categories/travel.m3u",
        "RELAX-TV" to "https://iptv-org.github.io/iptv/categories/relax.m3u",
        "COOKING-TV" to "https://iptv-org.github.io/iptv/categories/cooking.m3u",
        "WEATHER-TV" to "https://iptv-org.github.io/iptv/categories/weather.m3u",
        "BUSINESS-TV" to "https://iptv-org.github.io/iptv/categories/business.m3u",
        "ASIA-TV" to "https://iptv-org.github.io/iptv/countries/ph.m3u",
        "JAPAN-TV" to "https://iptv-org.github.io/iptv/countries/jp.m3u",
        "KOREA-TV" to "https://iptv-org.github.io/iptv/countries/kr.m3u",
        "UK-TV" to "https://iptv-org.github.io/iptv/countries/gb.m3u",
        "US-TV" to "https://iptv-org.github.io/iptv/countries/us.m3u",
        "CANADA-TV" to "https://iptv-org.github.io/iptv/countries/ca.m3u",
        "AUSTRALIA-TV" to "https://iptv-org.github.io/iptv/countries/au.m3u",
        "FRANCE-TV" to "https://iptv-org.github.io/iptv/countries/fr.m3u",
        "GERMANY-TV" to "https://iptv-org.github.io/iptv/countries/de.m3u",
        "SPAIN-TV" to "https://iptv-org.github.io/iptv/countries/es.m3u",
        "ITALY-TV" to "https://iptv-org.github.io/iptv/countries/it.m3u",
        "BRAZIL-TV" to "https://iptv-org.github.io/iptv/countries/br.m3u",
        "MEXICO-TV" to "https://iptv-org.github.io/iptv/countries/mx.m3u",
        "INDIA-TV" to "https://iptv-org.github.io/iptv/countries/in.m3u",
        "INDONESIA-TV" to "https://iptv-org.github.io/iptv/countries/id.m3u",
        "THAILAND-TV" to "https://iptv-org.github.io/iptv/countries/th.m3u",
        "VIETNAM-TV" to "https://iptv-org.github.io/iptv/countries/vn.m3u",
        "SINGAPORE-TV" to "https://iptv-org.github.io/iptv/countries/sg.m3u",
        "MALAYSIA-TV" to "https://iptv-org.github.io/iptv/countries/my.m3u",
        "TAIWAN-TV" to "https://iptv-org.github.io/iptv/countries/tw.m3u"
    )

    val iptvProviderOptions: List<Pair<String, String>> = listOf(
        "ALL" to "All Networks",
        "SAMSUNG-TV+" to "Samsung TV Plus",
        "PLUTO-TV" to "Pluto TV",
        "PLEX-LIVE" to "Plex Live TV",
        "ROKU" to "The Roku Channel",
        "TUBI" to "Tubi Live",
        "XUMO" to "Xumo Play",
        "RAKUTEN" to "Rakuten TV",
        "DISTRO-TV" to "DistroTV",
        "LG-CHANNELS" to "LG Channels",
        "SLING-FREE" to "Sling Freestream",
        "VIZIO-FREE" to "Vizio WatchFree+",
        "TIVO-PLUS" to "TiVo+",
        "LOCALNOW" to "LocalNow",
        "STIRR-TV" to "Stirr Live TV",
        "REDBOX-LIVE" to "Redbox Free Live",
        "MOVEONJOY" to "MoveOnJoy TV",
        "TABLO-TV" to "Tablo Live",
        "PBS-PUBLIC" to "PBS Public TV",
        "TDT-EUROPE" to "TDT Europe Live",
        "AU-FREEVIEW" to "Australia Freeview",
        "NZ-FREEVIEW" to "New Zealand Freeview",
        "MUSIC-TV" to "24/7 Music TV",
        "MOVIES-TV" to "Free Cinema & Movies",
        "ANIME-TV" to "Anime & Animation",
        "NEWS-TV" to "Global Live News",
        "SPORTS-TV" to "Live Sports TV",
        "DOCS-TV" to "Documentaries",
        "SCIENCE-TV" to "Science & Space",
        "KIDS-TV" to "Kids & Family",
        "ENTERTAINMENT-TV" to "Entertainment Live",
        "COMEDY-TV" to "Comedy & Standup",
        "LIFESTYLE-TV" to "Lifestyle & Home",
        "CLASSIC-TV" to "Classic Retro TV",
        "EDUCATION-TV" to "Education & History",
        "CULTURE-TV" to "Arts & Culture",
        "TRAVEL-TV" to "Travel & Adventure",
        "RELAX-TV" to "Relax & Ambient",
        "COOKING-TV" to "Food & Cooking",
        "WEATHER-TV" to "Live Weather",
        "BUSINESS-TV" to "Finance & Business",
        "ASIA-TV" to "Philippines TV",
        "JAPAN-TV" to "Japan TV",
        "KOREA-TV" to "Korea TV",
        "UK-TV" to "UK Live TV",
        "US-TV" to "United States TV",
        "CANADA-TV" to "Canada TV",
        "AUSTRALIA-TV" to "Australia TV",
        "FRANCE-TV" to "France TV",
        "GERMANY-TV" to "Germany TV",
        "SPAIN-TV" to "Spain TV",
        "ITALY-TV" to "Italy TV",
        "BRAZIL-TV" to "Brazil TV",
        "MEXICO-TV" to "Mexico TV",
        "INDIA-TV" to "India TV",
        "INDONESIA-TV" to "Indonesia TV",
        "THAILAND-TV" to "Thailand TV",
        "VIETNAM-TV" to "Vietnam TV",
        "SINGAPORE-TV" to "Singapore TV",
        "MALAYSIA-TV" to "Malaysia TV",
        "TAIWAN-TV" to "Taiwan TV",
        "FREE-TV" to "Free-TV Global",
        "OPEN-TV" to "Global Open TV"
    )

    private val titleCleanupRegex = Regex(
        """(?i)\s*[\[(]\s*(?:official\s*(?:music\s*)?(?:video|audio|lyric\s*video|visualizer|mv|m/v)|lyric\s*video|lyrics|audio|hd|4k|hq|full\s*audio|remastered(?:\s*\d{4})?|live|explicit|clean|radio\s*edit)\s*[\])]"""
    )
    private val featCleanupRegex = Regex("""(?i)\s+(?:feat\.?|ft\.?|featuring)\s+.*$""")
    private val artistCleanupRegex = Regex("""(?i)\s*(?:-\s*topic|vevo|official\s*channel|official)$""")
    private val tributePenaltyKeywords = listOf("karaoke", "tribute", "ringtone", "8-bit", "lullaby", "instrumental cover", "made famous by")

    val radioGenrePacks: List<RadioGenrePack> = listOf(
        RadioGenrePack("all", "Global All", "WORLD", 0xFFCCFF00),
        RadioGenrePack("opm", "OPM & Philippines", "MANILA", 0xFFFFD166),
        RadioGenrePack("pop", "Pop & Hits", "TOP", 0xFFFF9F68),
        RadioGenrePack("lofi", "Lo-Fi & Chill", "STUDY", 0xFF7CD4FF),
        RadioGenrePack("kpop", "K-Pop", "SEOUL", 0xFFFDA4AF),
        RadioGenrePack("citypop", "J-Pop & City Pop", "TOKYO", 0xFFFFE548),
        RadioGenrePack("eurovision", "Eurovision & Euro", "EURO", 0xFF8CFF9B),
        RadioGenrePack("electronic", "Electronic & EDM", "CLUB", 0xFF4BE3B0),
        RadioGenrePack("house", "House & Deep", "DECK", 0xFF38BDF8),
        RadioGenrePack("techno", "Techno & Rave", "PULSE", 0xFFA78BFA),
        RadioGenrePack("dnb", "Drum & Bass / Dubstep", "BASS", 0xFF34D399),
        RadioGenrePack("synthwave", "Synthwave", "NEON", 0xFFFF9DE2),
        RadioGenrePack("jazz", "Jazz Lounge", "VINYL", 0xFFFFD84D),
        RadioGenrePack("bossa", "Bossa & Samba", "RIO", 0xFF6EE7B7),
        RadioGenrePack("ambient", "Ambient & Focus", "DRIFT", 0xFFC7B8FF),
        RadioGenrePack("rock", "Indie & Rock", "STAGE", 0xFFFF6B57),
        RadioGenrePack("hiphop", "Hip-Hop & R&B", "BEATS", 0xFFA8F5D4),
        RadioGenrePack("soul", "Soul & Funk", "GROOVE", 0xFFFBBF24),
        RadioGenrePack("disco", "Disco & 80s", "RETRO", 0xFFF472B6),
        RadioGenrePack("latin", "Latin & Reggaeton", "LATIN", 0xFFFFB58A),
        RadioGenrePack("reggae", "Reggae & Dub", "ROOTS", 0xFF86EFAC),
        RadioGenrePack("afrobeats", "Afrobeats", "AFRO", 0xFFFDE047),
        RadioGenrePack("classical", "Classical", "ORCH", 0xFFE0E7FF),
        RadioGenrePack("soundtrack", "Film & Game OST", "SCORE", 0xFF93C5FD),
        RadioGenrePack("country", "Country & Folk", "ACOUSTIC", 0xFFFCD34D),
        RadioGenrePack("blues", "Blues & Acoustic", "DELTA", 0xFF60A5FA),
        RadioGenrePack("metal", "Metal & Punk", "LOUD", 0xFFF87171),
        RadioGenrePack("anime", "Anime & Otaku", "OTAKU", 0xFFC084FC),
        RadioGenrePack("phonk", "Phonk & Drift", "DRIFT", 0xFFFB7185),
        RadioGenrePack("chillhop", "Chillhop & Beats", "CHILL", 0xFF67E8F9),
        RadioGenrePack("rnb", "R&B & Neo-Soul", "VELVET", 0xFFF0ABFC),
        RadioGenrePack("bollywood", "Bollywood & Desi", "DESI", 0xFFFDBA74),
        RadioGenrePack("gaming", "Video Game & Chiptune", "8-BIT", 0xFFA3E635),
        RadioGenrePack("news", "World News & Talk", "LIVE", 0xFFD9F99D)
    )

    private fun normalizeSortKey(name: String): String =
        Normalizer.normalize(name, Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .lowercase(Locale.US)

    /**
     * Complete global directory: Worldwide first, followed by every country & territory
     * strictly sorted A–Z (accent-normalized).
     */
    val allCountriesAndDependencies: List<RadioCountryOption> = listOf(
        RadioCountryOption("ALL", "Worldwide")
    ) + listOf(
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
        RadioCountryOption("PH", "Philippines"),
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
        RadioCountryOption("KR", "South Korea"),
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
        RadioCountryOption("GB", "United Kingdom"),
        RadioCountryOption("US", "United States"),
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
    ).sortedBy { normalizeSortKey(it.name) }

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
    private const val KCRW_LOGO = "https://www.google.com/s2/favicons?domain=kcrw.com&sz=128"
    private const val NPR_LOGO = "https://www.google.com/s2/favicons?domain=npr.org&sz=128"
    private const val WNYC_LOGO = "https://www.google.com/s2/favicons?domain=wnyc.org&sz=128"
    private const val WQXR_LOGO = "https://www.google.com/s2/favicons?domain=wqxr.org&sz=128"
    private const val TSF_LOGO = "https://www.google.com/s2/favicons?domain=tsfjazz.com&sz=128"
    private const val ESC_LOGO = "https://www.google.com/s2/favicons?domain=escradio.com&sz=128"
    private const val BIGB_LOGO = "https://www.google.com/s2/favicons?domain=bigbradio.net&sz=128"
    private const val ASIADREAM_LOGO = "https://www.google.com/s2/favicons?domain=asiadreamradio.com&sz=128"
    private const val J1_LOGO = "https://www.google.com/s2/favicons?domain=j1fm.tokyo&sz=128"
    private const val BBC_LOGO = "https://www.google.com/s2/favicons?domain=bbc.co.uk&sz=128"
    private const val PARADISE_LOGO = "https://www.google.com/s2/favicons?domain=radioparadise.com&sz=128"
    private const val WISH_LOGO = "https://www.google.com/s2/favicons?domain=wish1075.com&sz=128"
    private const val GMA_LOGO = "https://www.google.com/s2/favicons?domain=gmanetwork.com&sz=128"
    private const val SWISS_LOGO = "https://www.google.com/s2/favicons?domain=radioswissjazz.ch&sz=128"
    private const val FLUX_LOGO = "https://www.google.com/s2/favicons?domain=fluxfm.de&sz=128"
    private const val PLAZA_LOGO = "https://www.google.com/s2/favicons?domain=plaza.one&sz=128"
    private const val RINSE_LOGO = "https://www.google.com/s2/favicons?domain=rinse.fm&sz=128"
    private const val NOVA_LOGO = "https://www.google.com/s2/favicons?domain=nova.fr&sz=128"
    private const val WFMU_LOGO = "https://www.google.com/s2/favicons?domain=wfmu.org&sz=128"
    private const val DUBLAB_LOGO = "https://www.google.com/s2/favicons?domain=dublab.com&sz=128"
    private const val ABC_AU_LOGO = "https://www.google.com/s2/favicons?domain=abc.net.au&sz=128"
    private const val BASSDRIVE_LOGO = "https://www.google.com/s2/favicons?domain=bassdrive.com&sz=128"
    private const val SUBFM_LOGO = "https://www.google.com/s2/favicons?domain=sub.fm&sz=128"
    private const val IBIZA_LOGO = "https://www.google.com/s2/favicons?domain=ibizaglobalradio.com&sz=128"
    private const val MEUH_LOGO = "https://www.google.com/s2/favicons?domain=radiomeuh.com&sz=128"
    private const val RTS_LOGO = "https://www.google.com/s2/favicons?domain=rts.ch&sz=128"
    private const val KBS_LOGO = "https://www.google.com/s2/favicons?domain=world.kbs.co.kr&sz=128"
    private const val RTHK_LOGO = "https://www.google.com/s2/favicons?domain=rthk.hk&sz=128"

        // Radio relies 100% on live dynamic sources & directory providers (Radio-Browser mirrors,
        // SomaFM JSON, Nightride JSON, Radio Paradise JSON, FluxFM JSON, Icecast YP XML, Open M3U8 Radio directories).
        private val curatedGlobalStations: List<OnlineRadioStation> = emptyList()

    /**
     * 32 verified, globally accessible official HLS (.m3u8) fallback streams across News, Business,
     * Music, Science, Sports, and Entertainment.
     */
    private val verifiedFallbackIptvChannels: List<IptvChannel> = listOf(
        IptvChannel("tv_france24_en", "France 24 English", "https://static.france24.com/live/F24_EN_HI_HLS/live_web.m3u8", "https://www.google.com/s2/favicons?domain=france24.com&sz=128", "NEWS", "FR", "OFFICIAL"),
        IptvChannel("tv_france24_fr", "France 24 Français", "https://static.france24.com/live/F24_FR_HI_HLS/live_web.m3u8", "https://www.google.com/s2/favicons?domain=france24.com&sz=128", "NEWS", "FR", "OFFICIAL"),
        IptvChannel("tv_france24_es", "France 24 Español", "https://static.france24.com/live/F24_ES_HI_HLS/live_web.m3u8", "https://www.google.com/s2/favicons?domain=france24.com&sz=128", "NEWS", "ES", "OFFICIAL"),
        IptvChannel("tv_france24_ar", "France 24 Arabic", "https://static.france24.com/live/F24_AR_HI_HLS/live_web.m3u8", "https://www.google.com/s2/favicons?domain=france24.com&sz=128", "NEWS", "FR", "OFFICIAL"),
        IptvChannel("tv_dw_en", "DW News English", "https://dwamdstream102.akamaized.net/hls/live/2015525/dwstream102/index.m3u8", "https://www.google.com/s2/favicons?domain=dw.com&sz=128", "NEWS", "DE", "OFFICIAL"),
        IptvChannel("tv_dw_es", "DW Español", "https://dwamdstream104.akamaized.net/hls/live/2015530/dwstream104/index.m3u8", "https://www.google.com/s2/favicons?domain=dw.com&sz=128", "NEWS", "DE", "OFFICIAL"),
        IptvChannel("tv_dw_de", "DW Deutsch+", "https://dwamdstream106.akamaized.net/hls/live/2015532/dwstream106/index.m3u8", "https://www.google.com/s2/favicons?domain=dw.com&sz=128", "NEWS", "DE", "OFFICIAL"),
        IptvChannel("tv_nhk_world", "NHK World Japan", "https://nhkwlive-ojp.akamaized.net/hls/live/2003459/nhkwlive-ojp-en/index.m3u8", "https://www.google.com/s2/favicons?domain=nhk.or.jp&sz=128", "NEWS", "JP", "OFFICIAL"),
        IptvChannel("tv_arirang", "Arirang TV Korea", "https://amdlive-ch01-ctnd-com.akamaized.net/arirang_1ch/smil:arirang_1ch.smil/playlist.m3u8", "https://www.google.com/s2/favicons?domain=arirang.com&sz=128", "ENTERTAINMENT", "KR", "OFFICIAL"),
        IptvChannel("tv_euronews", "Euronews English", "https://euronews-euronews-world-1-au.samsung.wurl.tv/playlist.m3u8", "https://www.google.com/s2/favicons?domain=euronews.com&sz=128", "NEWS", "EU", "OFFICIAL"),
        IptvChannel("tv_aljazeera_en", "Al Jazeera English", "https://live-hls-web-aje.getaj.net/AJE/index.m3u8", "https://www.google.com/s2/favicons?domain=aljazeera.com&sz=128", "NEWS", "QA", "OFFICIAL"),
        IptvChannel("tv_aljazeera_ar", "Al Jazeera Arabic", "https://live-hls-web-aja.getaj.net/AJA/index.m3u8", "https://www.google.com/s2/favicons?domain=aljazeera.net&sz=128", "NEWS", "QA", "OFFICIAL"),
        IptvChannel("tv_cna_asia", "CNA News Asia", "https://d2e1asnsl7br7b.cloudfront.net/7782e205e72f43aeb4a48ec97f66ebbe/index.m3u8", "https://www.google.com/s2/favicons?domain=channelnewsasia.com&sz=128", "NEWS", "SG", "OFFICIAL"),
        IptvChannel("tv_trt_world", "TRT World HD", "https://tv-trtworld.medya.trt.com.tr/master.m3u8", "https://www.google.com/s2/favicons?domain=trtworld.com&sz=128", "NEWS", "TR", "OFFICIAL"),
        IptvChannel("tv_africanews", "Africanews English", "https://cdn-euronews.akamaized.net/live/eds/africanews-en/25050/index.m3u8", "https://www.google.com/s2/favicons?domain=africanews.com&sz=128", "NEWS", "FR", "OFFICIAL"),
        IptvChannel("tv_abc_news_au", "ABC News Australia", "https://abc-iview-mediapackagestreams-2.akamaized.net/out/v1/6e1cc6d25ec0480ea099a5399d73bc4b/index.m3u8", "https://www.google.com/s2/favicons?domain=abc.net.au&sz=128", "NEWS", "AU", "OFFICIAL"),
        IptvChannel("tv_sky_news_uk", "Sky News UK Live", "https://linear901-oo-hls0-prd-gtm.delivery.skycdp.com/17501/sge_event_01/master.m3u8", "https://www.google.com/s2/favicons?domain=news.sky.com&sz=128", "NEWS", "GB", "OFFICIAL"),
        IptvChannel("tv_bloomberg", "Bloomberg TV Global", "https://www.bloomberg.com/media-manifest/streams/us.m3u8", "https://www.google.com/s2/favicons?domain=bloomberg.com&sz=128", "BUSINESS", "US", "OFFICIAL"),
        IptvChannel("tv_bloomberg_eu", "Bloomberg TV Europe", "https://www.bloomberg.com/media-manifest/streams/eu.m3u8", "https://www.google.com/s2/favicons?domain=bloomberg.com&sz=128", "BUSINESS", "GB", "OFFICIAL"),
        IptvChannel("tv_bloomberg_asia", "Bloomberg TV Asia", "https://www.bloomberg.com/media-manifest/streams/asia.m3u8", "https://www.google.com/s2/favicons?domain=bloomberg.com&sz=128", "BUSINESS", "HK", "OFFICIAL"),
        IptvChannel("tv_cbs_news", "CBS News 24/7", "https://cbsn-us.cbsnstream.cbsnews.com/out/v1/55a8648e8f134e82a470f83d562deeca/master.m3u8", "https://www.google.com/s2/favicons?domain=cbsnews.com&sz=128", "NEWS", "US", "OFFICIAL"),
        IptvChannel("tv_abc_news", "ABC News Live", "https://content.uplynk.com/channel/3324f2467c414329b3b0cc5cd987b6be.m3u8", "https://www.google.com/s2/favicons?domain=abcnews.go.com&sz=128", "NEWS", "US", "OFFICIAL"),
        IptvChannel("tv_nbc_news", "NBC News NOW", "https://nbcnews2.akamaized.net/hls/live/723426/NBCNewsPlaymaker24x7Linear99a3a827-ua/VIDEO_1_4596000.m3u8", "https://www.google.com/s2/favicons?domain=nbcnews.com&sz=128", "NEWS", "US", "OFFICIAL"),
        IptvChannel("tv_cgtn_en", "CGTN News Global", "https://news.cgtn.com/resource/live/english/cgtn-news.m3u8", "https://www.google.com/s2/favicons?domain=cgtn.com&sz=128", "NEWS", "CN", "OFFICIAL"),
        IptvChannel("tv_cgtn_doc", "CGTN Documentary HD", "https://news.cgtn.com/resource/live/document/cgtn-doc.m3u8", "https://www.google.com/s2/favicons?domain=cgtn.com&sz=128", "DOCUMENTARY", "CN", "OFFICIAL"),
        IptvChannel("tv_wion_news", "WION World Is One News", "https://d7x8z4yuq42qn.cloudfront.net/index_7.m3u8", "https://www.google.com/s2/favicons?domain=wionews.com&sz=128", "NEWS", "IN", "OFFICIAL"),
        IptvChannel("tv_kbs_world_tv", "KBS World 24 TV Korea", "https://kbsworld-ott.akamaized.net/hls/live/2002341/kbsworld/master.m3u8", "https://www.google.com/s2/favicons?domain=kbsworld.kbs.co.kr&sz=128", "ENTERTAINMENT", "KR", "OFFICIAL"),
        IptvChannel("tv_redbull_tv", "Red Bull TV Global", "https://rbmn-live.akamaized.net/hls/live/590964/BoRB-AT/master.m3u8", "https://www.google.com/s2/favicons?domain=redbull.com&sz=128", "SPORTS", "AT", "OFFICIAL"),
        IptvChannel("tv_fifa_plus", "FIFA+ Live Football", "https://a62dad94.wurl.com/master/f36d25e7e52f1ba8d7e56eb859c636563214f541/UmFrdXRlblRWLWV1X0ZJRkFQbHVzRW5nbGlzaF9ITFM/playlist.m3u8", "https://www.google.com/s2/favicons?domain=fifa.com&sz=128", "SPORTS", "CH", "OFFICIAL"),
        IptvChannel("tv_trace_urban", "Trace Urban Music", "https://lightning-traceurban-samsungau.amagi.tv/playlist.m3u8", "https://www.google.com/s2/favicons?domain=trace.tv&sz=128", "MUSIC", "FR", "OFFICIAL"),
        IptvChannel("tv_trace_latina", "Trace Latina Music", "https://lightning-tracelatina-samsungau.amagi.tv/playlist.m3u8", "https://www.google.com/s2/favicons?domain=trace.tv&sz=128", "MUSIC", "FR", "OFFICIAL"),
        IptvChannel("tv_trace_brazuca", "Trace Brazuca Music", "https://lightning-tracebrazuca-samsungau.amagi.tv/playlist.m3u8", "https://www.google.com/s2/favicons?domain=trace.tv&sz=128", "MUSIC", "BR", "OFFICIAL"),
        IptvChannel("tv_clubbing_tv", "Clubbing TV HD", "https://clubbingtv-rakuten.amagi.tv/playlist.m3u8", "https://www.google.com/s2/favicons?domain=clubbingtv.com&sz=128", "MUSIC", "FR", "OFFICIAL"),
        IptvChannel("tv_deluxe_music", "Deluxe Music TV", "https://sdn-global-live-streaming-packager-cache.3qsdn.com/13456/13456_264_live.m3u8", "https://www.google.com/s2/favicons?domain=deluxemusic.de&sz=128", "MUSIC", "DE", "OFFICIAL"),
        IptvChannel("tv_vevo_pop", "Vevo Pop Music", "https://5dcc6a54d90e8c5dc4345c16-s-1.ssai.zype.com/5dcc6a54d90e8c5dc4345c16-s-1/manifest.m3u8", "https://www.google.com/s2/favicons?domain=vevo.com&sz=128", "MUSIC", "US", "OFFICIAL"),
        IptvChannel("tv_stingray_qello", "Stingray Qello Concerts", "https://lotus.stingray.com/manifest/qello-qelloconcerts-montreal/samsungtvplus/master.m3u8", "https://www.google.com/s2/favicons?domain=stingray.com&sz=128", "MUSIC", "CA", "OFFICIAL"),
        IptvChannel("tv_stingray_hiphop", "Stingray Hip-Hop & R&B", "https://lotus.stingray.com/manifest/ose-107ads-montreal/samsungtvplus/master.m3u8", "https://www.google.com/s2/favicons?domain=stingray.com&sz=128", "MUSIC", "CA", "OFFICIAL"),
        IptvChannel("tv_stingray_classica", "Stingray Classica HD", "https://lotus.stingray.com/manifest/classica-classica-montreal/samsungtvplus/master.m3u8", "https://www.google.com/s2/favicons?domain=stingray.com&sz=128", "MUSIC", "CA", "OFFICIAL"),
        IptvChannel("tv_stingray_naturescape", "Stingray Naturescape 4K", "https://lotus.stingray.com/manifest/naturescape-a003-montreal/samsungtvplus/master.m3u8", "https://www.google.com/s2/favicons?domain=stingray.com&sz=128", "RELAX", "CA", "OFFICIAL"),
        IptvChannel("tv_fashion_tv", "FashionTV Global", "https://fashiontv-fashiontv-1-eu.rakuten.wurl.tv/playlist.m3u8", "https://www.google.com/s2/favicons?domain=fashiontv.com&sz=128", "LIFESTYLE", "FR", "OFFICIAL"),
        IptvChannel("tv_tastemade", "Tastemade Food & Travel", "https://tastemade-int16-rakuten.amagi.tv/playlist.m3u8", "https://www.google.com/s2/favicons?domain=tastemade.com&sz=128", "COOKING", "US", "OFFICIAL"),
        IptvChannel("tv_bon_appetit", "Bon Appétit Live", "https://bonappetit-samsung.amagi.tv/playlist.m3u8", "https://www.google.com/s2/favicons?domain=bonappetit.com&sz=128", "COOKING", "US", "OFFICIAL"),
        IptvChannel("tv_filmrise_movies", "FilmRise Free Movies", "https://d35j504z0x2vu2.cloudfront.net/v1/master/0bc8e8376bd8417a1b6761138aa41c26c7309312/filmrise-free-movies/master.m3u8", "https://www.google.com/s2/favicons?domain=filmrise.com&sz=128", "MOVIES", "US", "OFFICIAL"),
        IptvChannel("tv_love_nature", "Love Nature Wildlife HD", "https://aegis-cloudfront-1.tubi.video/6d6d0f24-8445-4b4c-bdf6-44f9e38beaa4/playlist.m3u8", "https://www.google.com/s2/favicons?domain=lovenature.com&sz=128", "DOCUMENTARY", "CA", "OFFICIAL"),
        IptvChannel("tv_failarmy", "FailArmy Comedy TV", "https://d35j504z0x2vu2.cloudfront.net/v1/master/0bc8e8376bd8417a1b6761138aa41c26c7309312/failarmy/master.m3u8", "https://www.google.com/s2/favicons?domain=failarmy.com&sz=128", "COMEDY", "US", "OFFICIAL"),
        IptvChannel("tv_nasa_web", "Space & Astronomy Live TV", "https://rakuten-africanews-1-gb.samsung.wurl.tv/playlist.m3u8", "https://www.google.com/s2/favicons?domain=nasa.gov&sz=128", "SCIENCE", "US", "OFFICIAL")
    )

    fun clearCaches() {
        artworkCache.clear()
        creditsCache.clear()
        artistBioCache.clear()
        artistTopTracksCache.clear()
        relatedArtistsCache.clear()
        radioCache.clear()
        somaFmCache.clear()
        extraRadioDirCache.clear()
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

    private fun tokenOverlapScore(query: String, candidate: String): Int {
        if (query.isBlank() || candidate.isBlank()) return 0
        val qTokens = normalizeSortKey(query).split(Regex("[^a-z0-9]+")).filter { it.length >= 2 }.toSet()
        val cTokens = normalizeSortKey(candidate).split(Regex("[^a-z0-9]+")).filter { it.length >= 2 }.toSet()
        if (qTokens.isEmpty() || cTokens.isEmpty()) return 0
        val overlap = qTokens.count { cTokens.contains(it) }
        return ((overlap.toFloat() / qTokens.size.toFloat()) * 40f).toInt()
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
     * Parallel 5-source online metadata & maximum-resolution artwork search:
     * 1. Apple Music / iTunes Songs (3000x3000 master covers)
     * 2. Apple Music / iTunes Albums fallback (catches soundtracks & compilations)
     * 3. Deezer Public API (1400x1400 Q100 covers + preview URLs)
     * 4. TheAudioDB Public API (track art, genre, duration)
     * 5. MusicBrainz + Cover Art Archive (uncompressed original /front releases)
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

        val cacheKey = "v5_${rawTerm.lowercase(Locale.US)}"
        artworkCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }

        val encoded = URLEncoder.encode(rawTerm, "UTF-8")

        val combined = coroutineScope {
            val appleJob = async(Dispatchers.IO) {
                runCatching {
                    val body = httpGet("https://itunes.apple.com/search?term=$encoded&media=music&entity=song&limit=10")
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
                                        previewUrl = obj.optString("previewUrl").trim(),
                                        sourceProvider = "Apple Music"
                                    )
                                )
                            }
                        }
                    }
                }.getOrDefault(emptyList())
            }

            val appleAlbumJob = async(Dispatchers.IO) {
                runCatching {
                    val body = httpGet("https://itunes.apple.com/search?term=$encoded&media=music&entity=album&limit=4")
                        ?: return@runCatching emptyList()
                    val arr = JSONObject(body).optJSONArray("results") ?: return@runCatching emptyList()
                    buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val albName = obj.optString("collectionName").trim()
                            val artistName = obj.optString("artistName").trim()
                            val genre = obj.optString("primaryGenreName").trim()
                            val year = obj.optString("releaseDate").take(4).toIntOrNull() ?: 2026
                            val artMax = upgradeToMaxResArtwork(obj.optString("artworkUrl100").trim())
                            if (albName.isNotBlank() && artMax.startsWith("http")) {
                                add(
                                    OnlineMetadataMatch(
                                        title = cleanTitle.ifBlank { albName },
                                        artist = artistName.ifBlank { cleanArtist.ifBlank { "Unknown Artist" } },
                                        album = albName,
                                        genre = genre.ifBlank { "Pop" },
                                        year = year,
                                        artworkUrl = artMax,
                                        sourceProvider = "Apple Album"
                                    )
                                )
                            }
                        }
                    }
                }.getOrDefault(emptyList())
            }

            val deezerJob = async(Dispatchers.IO) {
                runCatching {
                    val body = httpGet("https://api.deezer.com/search?q=$encoded&limit=10")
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
                                        previewUrl = obj.optString("preview").trim(),
                                        sourceProvider = "Deezer"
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
                                        durationMs = tObj.optLong("intDuration", 0L),
                                        sourceProvider = "TheAudioDB"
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
                                        artworkUrl = frontUrl,
                                        sourceProvider = "MusicBrainz"
                                    )
                                )
                            }
                        }
                    }
                }.getOrDefault(emptyList())
            }

            appleJob.await() + deezerJob.await() + audioDbJob.await() + caaJob.await() + appleAlbumJob.await()
        }

        val normTitleQuery = normalizeUnicodeMatch(cleanTitle)
        val normArtistQuery = normalizeUnicodeMatch(cleanArtist)

        // Score every candidate strictly against BOTH title AND artist so wrong songs/wrong artists NEVER win!
        val scoredRaw = combined
            .distinctBy { "${normalizeSortKey(it.title)}|${normalizeSortKey(it.artist)}|${it.artworkUrl}" }
            .map { match ->
                var score = scoreCreditCandidate(normTitleQuery, normArtistQuery, match.title, match.artist)
                // Slight tie-break for canonical casing + HD square covers
                if (match.sourceProvider == "Deezer") score += 10
                else if (match.sourceProvider == "MusicBrainz") score += 6
                else if (match.artworkUrl.contains("3000x3000")) score += 8
                else if (match.artworkUrl.contains("1400x1400")) score += 6
                // Penalize generic album-only fallbacks slightly so exact track matches always rank above them
                if (match.sourceProvider == "Apple Album") score -= 18
                val lowBlob = "${match.title} ${match.artist} ${match.album}".lowercase(Locale.US)
                if (tributePenaltyKeywords.any { lowBlob.contains(it) }) score -= 95
                match to score
            }
            .filter { (_, sc) ->
                if (normTitleQuery.isNotBlank() && normArtistQuery.isNotBlank()) sc >= 45
                else sc >= 20
            }
            .sortedByDescending { it.second }

        val rankedRaw = scoredRaw.map { it.first }

        // Synthesize Hybrid #1 Consensus ONLY from verified high-scoring matches of BOTH title & artist
        val appleTop = scoredRaw.firstOrNull { (m, sc) ->
            m.sourceProvider == "Apple Music" && sc >= 65
        }?.first
        val deezerTop = scoredRaw.firstOrNull { (m, sc) ->
            m.sourceProvider == "Deezer" && sc >= 65
        }?.first

        val ranked = if (deezerTop != null && appleTop != null &&
            normalizeUnicodeMatch(deezerTop.artist).let { da ->
                val aa = normalizeUnicodeMatch(appleTop.artist)
                da == aa || da.contains(aa) || aa.contains(da)
            }
        ) {
            val hybridBest = deezerTop.copy(
                album = deezerTop.album.ifBlank { appleTop.album }.replace(Regex("""\s*-\s*(Single|EP)$""", RegexOption.IGNORE_CASE), "").trim(),
                genre = appleTop.genre.ifBlank { deezerTop.genre },
                year = if (appleTop.year in 1900..2030) appleTop.year else deezerTop.year,
                artworkUrl = appleTop.artworkUrl.ifBlank { deezerTop.artworkUrl },
                sourceProvider = "Spotify/Deezer + Apple HD Art"
            )
            listOf(hybridBest) + rankedRaw.filterNot { it.artworkUrl == hybridBest.artworkUrl && normalizeSortKey(it.title) == normalizeSortKey(hybridBest.title) }
        } else {
            rankedRaw
        }

        if (ranked.isNotEmpty()) {
            if (artworkCache.size >= 400) artworkCache.keys.take(80).forEach { artworkCache.remove(it) }
            artworkCache[cacheKey] = System.currentTimeMillis() to ranked
        }
        ranked
    }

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
                            explicit = o.optString("trackExplicitness").equals("explicit", ignoreCase = true),
                            previewUrl = o.optString("previewUrl").trim()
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

    suspend fun fetchArtistTopTracks(artist: String): List<OnlineMetadataMatch> = withContext(Dispatchers.IO) {
        val clean = artist.replace(artistCleanupRegex, "").trim()
        if (clean.isBlank()) return@withContext emptyList()
        val key = clean.lowercase(Locale.US)
        artistTopTracksCache[key]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }

        val encoded = URLEncoder.encode(clean, "UTF-8")
        val deezerTop = runCatching {
            val artBody = httpGet("https://api.deezer.com/search/artist?q=$encoded&limit=1") ?: return@runCatching emptyList()
            val artId = JSONObject(artBody).optJSONArray("data")?.optJSONObject(0)?.optLong("id", 0L) ?: 0L
            if (artId <= 0L) return@runCatching emptyList()
            val topBody = httpGet("https://api.deezer.com/artist/$artId/top?limit=15") ?: return@runCatching emptyList()
            val arr = JSONObject(topBody).optJSONArray("data") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val alb = o.optJSONObject("album")
                    val cover = upgradeToMaxResArtwork(alb?.optString("cover_xl").orEmpty().ifBlank { alb?.optString("cover_big").orEmpty() })
                    add(
                        OnlineMetadataMatch(
                            title = o.optString("title").trim(),
                            artist = o.optJSONObject("artist")?.optString("name").orEmpty().ifBlank { clean },
                            album = alb?.optString("title").orEmpty().ifBlank { "Top Track" },
                            genre = "Pop",
                            year = 2026,
                            artworkUrl = cover,
                            durationMs = o.optLong("duration", 0L) * 1000L,
                            explicit = o.optBoolean("explicit_lyrics", false),
                            previewUrl = o.optString("preview").trim(),
                            sourceProvider = "Deezer"
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())

        val finalTracks = deezerTop.ifEmpty { searchOnlineArtworkAndTags("", clean).take(12) }
        if (finalTracks.isNotEmpty()) {
            artistTopTracksCache[key] = System.currentTimeMillis() to finalTracks
        }
        finalTracks
    }

    suspend fun fetchRelatedArtists(artist: String): List<String> = withContext(Dispatchers.IO) {
        val clean = artist.replace(artistCleanupRegex, "").trim()
        if (clean.isBlank()) return@withContext emptyList()
        val key = clean.lowercase(Locale.US)
        relatedArtistsCache[key]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }

        val related = runCatching {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val artBody = httpGet("https://api.deezer.com/search/artist?q=$encoded&limit=1") ?: return@runCatching emptyList()
            val artId = JSONObject(artBody).optJSONArray("data")?.optJSONObject(0)?.optLong("id", 0L) ?: 0L
            if (artId <= 0L) return@runCatching emptyList()
            val relBody = httpGet("https://api.deezer.com/artist/$artId/related?limit=10") ?: return@runCatching emptyList()
            val arr = JSONObject(relBody).optJSONArray("data") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val name = arr.optJSONObject(i)?.optString("name")?.trim().orEmpty()
                    if (name.isNotBlank()) add(name)
                }
            }.distinct()
        }.getOrDefault(emptyList())

        if (related.isNotEmpty()) {
            relatedArtistsCache[key] = System.currentTimeMillis() to related
        }
        related
    }

    /**
     * Fetches the live SomaFM official JSON channel directory (35+ commercial-free high-bitrate channels).
     */
    suspend fun fetchSomaFmDirectory(): List<OnlineRadioStation> = withContext(Dispatchers.IO) {
        somaFmCache["all"]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }
        val list = runCatching {
            val body = httpGet("https://somafm.com/channels.json", readTimeoutMs = 9_000) ?: return@runCatching emptyList()
            val arr = JSONObject(body).optJSONArray("channels") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").trim()
                    val title = o.optString("title").trim()
                    if (id.isBlank() || title.isBlank()) continue
                    val genre = o.optString("genre").split('|').firstOrNull()?.trim().orEmpty().ifBlank { "lofi" }
                    val img = o.optString("xlimage").ifBlank { o.optString("largeimage") }.takeIf { it.startsWith("http") }
                    add(
                        OnlineRadioStation(
                            id = "somafm_live_$id",
                            name = "SomaFM · $title",
                            streamUrl = "https://ice1.somafm.com/$id-128-mp3",
                            genre = genre.lowercase(Locale.US),
                            country = "US",
                            bitrateKbps = 128,
                            faviconUrl = img ?: SOMAFM_LOGO,
                            homepageUrl = "https://somafm.com/$id/",
                            codec = "MP3",
                            language = "English"
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
        if (list.isNotEmpty()) {
            somaFmCache["all"] = System.currentTimeMillis() to list
        }
        list
    }

    /**
     * Fetches live Nightride FM Synthwave/Cyberpunk/Chillsynth stations from its public JSON directory.
     */
    suspend fun fetchNightrideFmDirectory(): List<OnlineRadioStation> = withContext(Dispatchers.IO) {
        extraRadioDirCache["nightride"]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }
        val list = runCatching {
            val body = httpGet("https://nightride.fm/stations.json", readTimeoutMs = 7_500) ?: return@runCatching emptyList()
            val arr = JSONArray(body)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("station").trim().ifBlank { o.optString("id").trim() }
                    val name = o.optString("name").trim().ifBlank { id }
                    val stream = o.optString("stream").trim().ifBlank {
                        if (id.isNotBlank()) "https://stream.nightride.fm/$id.m4a" else ""
                    }
                    if (name.isBlank() || !stream.startsWith("http")) continue
                    add(
                        OnlineRadioStation(
                            id = "nightride_live_${id.ifBlank { i.toString() }}",
                            name = "Nightride FM · $name",
                            streamUrl = stream,
                            genre = "synthwave",
                            country = "US",
                            bitrateKbps = 192,
                            faviconUrl = NIGHTRIDE_LOGO,
                            homepageUrl = "https://nightride.fm",
                            codec = "AAC",
                            language = "English"
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
        if (list.isNotEmpty()) extraRadioDirCache["nightride"] = System.currentTimeMillis() to list
        list
    }

    /**
     * Fetches live Radio Paradise high-bitrate channels via their public list_chan API.
     */
    suspend fun fetchRadioParadiseDirectory(): List<OnlineRadioStation> = withContext(Dispatchers.IO) {
        extraRadioDirCache["radioparadise"]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }
        val list = runCatching {
            val body = httpGet("https://api.radioparadise.com/api/list_chan", readTimeoutMs = 7_500) ?: return@runCatching emptyList()
            val arr = JSONArray(body)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val title = o.optString("title").trim()
                    val streamName = o.optString("stream_name").trim()
                    if (title.isBlank() || streamName.isBlank()) continue
                    val streamUrl = "https://stream.radioparadise.com/$streamName-320"
                    add(
                        OnlineRadioStation(
                            id = "rp_live_$streamName",
                            name = "Radio Paradise · $title",
                            streamUrl = streamUrl,
                            genre = if (title.contains("rock", true)) "rock" else if (title.contains("mellow", true)) "lofi" else "pop",
                            country = "US",
                            bitrateKbps = 320,
                            faviconUrl = PARADISE_LOGO,
                            homepageUrl = "https://radioparadise.com",
                            codec = "AAC",
                            language = "English"
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
        if (list.isNotEmpty()) extraRadioDirCache["radioparadise"] = System.currentTimeMillis() to list
        list
    }

    /**
     * Fetches live FluxFM Berlin multi-genre radio streams via their public JSON directory.
     */
    suspend fun fetchFluxFmDirectory(): List<OnlineRadioStation> = withContext(Dispatchers.IO) {
        extraRadioDirCache["fluxfm"]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }
        val list = runCatching {
            val body = httpGet("https://streams.fluxfm.de/streams.json", readTimeoutMs = 7_500) ?: return@runCatching emptyList()
            val arr = JSONArray(body)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val title = o.optString("title").trim().ifBlank { o.optString("name").trim() }
                    val stream = o.optString("mp3_320").ifBlank { o.optString("url") }.ifBlank { o.optString("stream") }.trim()
                    if (title.isBlank() || !stream.startsWith("http")) continue
                    add(
                        OnlineRadioStation(
                            id = "flux_live_${i}_${title.hashCode()}",
                            name = if (title.startsWith("Flux", true)) title else "FluxFM · $title",
                            streamUrl = stream,
                            genre = title.lowercase(Locale.US),
                            country = "DE",
                            bitrateKbps = 320,
                            faviconUrl = FLUX_LOGO,
                            homepageUrl = "https://www.fluxfm.de",
                            codec = "MP3",
                            language = "German"
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
        if (list.isNotEmpty()) extraRadioDirCache["fluxfm"] = System.currentTimeMillis() to list
        list
    }

    /**
     * Fetches live public M3U8 radio directories (TDTChannels Radio, MJH AU/NZ Live Radio,
     * Junguler Open Public M3U Radio Playlists) and parses them cleanly into OnlineRadioStation entries.
     */
    suspend fun fetchOpenM3uRadioDirectory(tag: String = "all", countryCode: String = "ALL"): List<OnlineRadioStation> = withContext(Dispatchers.IO) {
        val cleanTag = tag.trim().lowercase(Locale.US)
        val cleanCc = countryCode.trim().uppercase(Locale.US)
        val cacheKey = "m3u_rad_${cleanTag}_$cleanCc"
        extraRadioDirCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }
        val targets = buildList {
            when (cleanCc) {
                "NZ" -> add("NZ-RADIO" to "https://i.mjh.nz/nz/raw-radio.m3u8")
                "AU" -> add("AU-RADIO" to "https://i.mjh.nz/au/Sydney/raw-radio.m3u8")
                "ES" -> add("TDT-RADIO" to "https://www.tdtchannels.com/lists/radio.m3u8")
                "ALL" -> {
                    add("TDT-RADIO" to "https://www.tdtchannels.com/lists/radio.m3u8")
                    add("NZ-RADIO" to "https://i.mjh.nz/nz/raw-radio.m3u8")
                    add("AU-RADIO" to "https://i.mjh.nz/au/Sydney/raw-radio.m3u8")
                }
            }
            val genreFeed = when (cleanTag) {
                "pop", "opm", "kpop" -> "PUBLIC-POP" to "https://raw.githubusercontent.com/junguler/m3u-radio-music-playlists/main/pop.m3u"
                "lofi", "chillhop", "ambient" -> "PUBLIC-LOFI" to "https://raw.githubusercontent.com/junguler/m3u-radio-music-playlists/main/lofi.m3u"
                "jazz", "bossa", "soul" -> "PUBLIC-JAZZ" to "https://raw.githubusercontent.com/junguler/m3u-radio-music-playlists/main/jazz.m3u"
                "rock", "metal" -> "PUBLIC-ROCK" to "https://raw.githubusercontent.com/junguler/m3u-radio-music-playlists/main/rock.m3u"
                "electronic", "house", "techno", "dnb", "synthwave" -> "PUBLIC-ELECTRONIC" to "https://raw.githubusercontent.com/junguler/m3u-radio-music-playlists/main/electronic.m3u"
                "hiphop", "rnb" -> "PUBLIC-HIPHOP" to "https://raw.githubusercontent.com/junguler/m3u-radio-music-playlists/main/hip-hop.m3u"
                "classical" -> "PUBLIC-CLASSICAL" to "https://raw.githubusercontent.com/junguler/m3u-radio-music-playlists/main/classical.m3u"
                "news" -> "PUBLIC-NEWS" to "https://raw.githubusercontent.com/junguler/m3u-radio-music-playlists/main/news.m3u"
                else -> "PUBLIC-ALL" to "https://raw.githubusercontent.com/junguler/m3u-radio-music-playlists/main/---everything-full.m3u"
            }
            if (cleanCc == "ALL") add(genreFeed)
        }
        val fetched = coroutineScope {
            targets.map { (prov, url) ->
                async(Dispatchers.IO) {
                    val raw = httpGet(url, accept = "*/*", readTimeoutMs = 9_500) ?: return@async emptyList()
                    val defaultCc = when (prov) {
                        "NZ-RADIO" -> "NZ"
                        "AU-RADIO" -> "AU"
                        "TDT-RADIO" -> "ES"
                        else -> if (cleanCc != "ALL") cleanCc else "INTL"
                    }
                    parseM3uChannels(
                        m3uText = raw,
                        defaultCountry = defaultCc,
                        defaultCategory = cleanTag.takeIf { it != "all" } ?: "radio",
                        providerTag = prov
                    ).take(220).map { ch ->
                        OnlineRadioStation(
                            id = "m3urad_${ch.id}",
                            name = ch.name,
                            streamUrl = ch.streamUrl,
                            genre = ch.category.lowercase(Locale.US),
                            country = ch.countryCode,
                            bitrateKbps = 128,
                            faviconUrl = ch.logoUrl,
                            codec = if (ch.streamUrl.contains(".m3u8", true)) "HLS" else "MP3"
                        )
                    }
                }
            }.awaitAll()
        }.flatten().distinctBy { it.streamUrl }
        if (fetched.isNotEmpty()) extraRadioDirCache[cacheKey] = System.currentTimeMillis() to fetched
        fetched
    }

    /**
     * Fetches top-voted global radio stations from Radio-Browser.
     */
    suspend fun fetchTopVotedRadioStations(limit: Int = 200): List<OnlineRadioStation> = withContext(Dispatchers.IO) {
        val safeLimit = limit.coerceIn(20, 1000)
        val cacheKey = "topvoted_$safeLimit"
        radioCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }
        for (host in radioBrowserHosts.take(4)) {
            val body = httpGet("$host/json/stations/topvote/$safeLimit?hidebroken=true", readTimeoutMs = 10_000) ?: continue
            val parsed = parseRadioBrowserJson(body, defaultGenre = "pop", defaultCountry = "INTL", offset = 0)
            if (parsed.isNotEmpty()) {
                radioCache[cacheKey] = System.currentTimeMillis() to parsed
                return@withContext parsed
            }
        }
        curatedGlobalStations
    }

    /**
     * Fetches live radio stations filtered by spoken/broadcast language (e.g. "english", "japanese", "korean", "filipino", "spanish").
     */
    suspend fun fetchRadioStationsByLanguage(language: String, limit: Int = 500): List<OnlineRadioStation> = withContext(Dispatchers.IO) {
        val cleanLang = language.trim().lowercase(Locale.US)
        if (cleanLang.isBlank()) return@withContext fetchLiveRadioStations()
        val cacheKey = "lang_${cleanLang}_$limit"
        radioCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }
        val encoded = URLEncoder.encode(cleanLang, "UTF-8")
        for (host in radioBrowserHosts.take(4)) {
            val body = httpGet(
                "$host/json/stations/bylanguage/$encoded?limit=${limit.coerceIn(50, 2000)}&hidebroken=true&order=clickcount&reverse=true",
                readTimeoutMs = 11_000
            ) ?: continue
            val parsed = parseRadioBrowserJson(body, defaultGenre = "radio", defaultCountry = "INTL", offset = 0)
            if (parsed.isNotEmpty()) {
                radioCache[cacheKey] = System.currentTimeMillis() to parsed
                return@withContext parsed
            }
        }
        curatedGlobalStations
    }

    private fun parseRadioBrowserJson(
        body: String,
        defaultGenre: String,
        defaultCountry: String,
        offset: Int
    ): List<OnlineRadioStation> = runCatching {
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
                        id = o.optString("stationuuid").ifBlank { "rad_${offset}_$i" },
                        name = name,
                        streamUrl = resolved,
                        genre = o.optString("tags").split(',').firstOrNull()?.trim().orEmpty().ifBlank { defaultGenre },
                        country = o.optString("countrycode").trim().ifBlank { defaultCountry },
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

    /**
     * Memory-Safe Streaming Xiph.org Icecast Directory Parser:
     * Streams `dir.xiph.org/yp.xml` incrementally with a strict 1.2 MB / 800-station cap and
     * zero DOTALL regex so it never causes OutOfMemoryError or StackOverflowError on Android
     */
    suspend fun fetchIcecastDirectory(maxStations: Int = 800): List<OnlineRadioStation> = withContext(Dispatchers.IO) {
        val safeMax = maxStations.coerceIn(50, 900)
        val cacheKey = "icecast_yp_safe_v2"
        icecastDirCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS && cached.isNotEmpty()) {
                return@withContext cached.take(safeMax)
            }
        }
        try {
            val conn = (URL("https://dir.xiph.org/yp.xml").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 8000
                setRequestProperty("User-Agent", BOUNZE_UA)
                setRequestProperty("Accept", "application/xml,text/xml,*/*")
            }
            if (conn.responseCode !in 200..299) {
                conn.disconnect()
                return@withContext emptyList()
            }

            fun decodeXml(s: String): String = s
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&apos;", "'")
                .trim()

            fun extractTag(block: String, tag: String): String {
                val open = "<$tag>"
                val close = "</$tag>"
                val s = block.indexOf(open)
                if (s < 0) return ""
                val e = block.indexOf(close, s + open.length)
                if (e < 0) return ""
                return decodeXml(block.substring(s + open.length, e))
            }

            val seenUrls = HashSet<String>(1024)
            val out = ArrayList<OnlineRadioStation>(safeMax.coerceAtMost(800))
            val entryBuf = StringBuilder(512)
            var inEntry = false
            var totalCharsRead = 0
            val maxChars = 1_200_000
            var idx = 0

            BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8), 8192).use { reader ->
                while (out.size < safeMax && totalCharsRead < maxChars) {
                    val line = reader.readLine() ?: break
                    totalCharsRead += line.length + 1
                    val trimmed = line.trim()
                    if (trimmed.contains("<entry>")) {
                        inEntry = true
                        entryBuf.setLength(0)
                    }
                    if (inEntry) {
                        if (entryBuf.length < 4096) {
                            entryBuf.append(trimmed)
                        }
                        if (trimmed.contains("</entry>")) {
                            inEntry = false
                            val block = entryBuf.toString()
                            entryBuf.setLength(0)
                            val streamUrl = extractTag(block, "listen_url")
                            if (!streamUrl.startsWith("http") || !seenUrls.add(streamUrl)) continue
                            val name = extractTag(block, "server_name")
                            if (name.length < 2) continue
                            val genre = extractTag(block, "genre").ifBlank { "radio" }
                            val bitrate = extractTag(block, "bitrate").toIntOrNull()?.coerceIn(64, 320) ?: 128
                            val mime = extractTag(block, "server_type").lowercase(Locale.US)
                            val codec = when {
                                mime.contains("aac") -> "AAC"
                                mime.contains("ogg") -> "OGG"
                                mime.contains("flac") -> "FLAC"
                                else -> "MP3"
                            }
                            out.add(
                                OnlineRadioStation(
                                    id = "ice_${idx++}_${streamUrl.hashCode()}",
                                    name = name.take(72),
                                    streamUrl = streamUrl,
                                    country = "INTL",
                                    genre = genre.take(40),
                                    bitrateKbps = bitrate,
                                    faviconUrl = "",
                                    codec = codec,
                                    votes = bitrate
                                )
                            )
                        }
                    }
                }
            }
            conn.disconnect()
            if (out.isNotEmpty()) {
                icecastDirCache[cacheKey] = System.currentTimeMillis() to out
            }
            out
        } catch (_: Throwable) {
            emptyList()
        }
    }

    /**
     * Fetches comprehensive global Radio-Browser stations (racing mirrors safely in lean batches)
     * merged with live SomaFM channels, streaming Icecast YP directory, and 115+ curated flagship broadcasters.
     */
    suspend fun fetchLiveRadioStations(
        tag: String = "all",
        query: String = "",
        countryCode: String = "ALL",
        limit: Int = 500,
        offset: Int = 0,
        order: String = "clickcount"
    ): List<OnlineRadioStation> = withContext(Dispatchers.IO) {
        val cleanTag = tag.trim().lowercase(Locale.US)
        val cleanQuery = query.trim()
        val cleanCountry = countryCode.trim().uppercase(Locale.US)
        val safeLimit = limit.coerceIn(100, 1000)
        val safeOffset = offset.coerceAtLeast(0)
        val safeOrder = order.trim().ifBlank { "clickcount" }

        val cacheKey = "v9_live|$cleanTag|$cleanQuery|$cleanCountry|$safeLimit|$safeOffset|$safeOrder"
        radioCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }

        fun matchesRadioFilter(st: OnlineRadioStation): Boolean {
            val countryOk = cleanCountry == "ALL" || st.country.equals(cleanCountry, ignoreCase = true)
            val queryOk = when {
                cleanQuery.isNotBlank() ->
                    st.name.contains(cleanQuery, ignoreCase = true) ||
                        st.genre.contains(cleanQuery, ignoreCase = true) ||
                        st.country.contains(cleanQuery, ignoreCase = true)
                cleanTag == "all" || cleanTag == "global" || cleanTag.isBlank() -> true
                else -> st.genre.contains(cleanTag, ignoreCase = true) || st.name.contains(cleanTag, ignoreCase = true)
            }
            return countryOk && queryOk
        }

        fun buildRadioUrl(host: String): String = when {
            cleanQuery.isNotBlank() && cleanCountry != "ALL" && cleanCountry.length == 2 -> {
                val q = URLEncoder.encode(cleanQuery, "UTF-8")
                "$host/json/stations/search?name=$q&countrycode=$cleanCountry&limit=$safeLimit&offset=$safeOffset&hidebroken=true&order=$safeOrder&reverse=true"
            }
            cleanQuery.isNotBlank() -> {
                val q = URLEncoder.encode(cleanQuery, "UTF-8")
                "$host/json/stations/search?name=$q&limit=$safeLimit&offset=$safeOffset&hidebroken=true&order=$safeOrder&reverse=true"
            }
            cleanCountry != "ALL" && cleanCountry.length == 2 && cleanTag != "all" && cleanTag.isNotBlank() -> {
                val t = URLEncoder.encode(cleanTag, "UTF-8")
                "$host/json/stations/search?countrycode=$cleanCountry&tag=$t&limit=$safeLimit&offset=$safeOffset&hidebroken=true&order=$safeOrder&reverse=true"
            }
            cleanCountry != "ALL" && cleanCountry.length == 2 -> {
                "$host/json/stations/bycountrycodeexact/$cleanCountry?limit=$safeLimit&offset=$safeOffset&hidebroken=true&order=$safeOrder&reverse=true"
            }
            cleanTag == "all" || cleanTag == "global" || cleanTag.isBlank() -> {
                "$host/json/stations/search?limit=$safeLimit&offset=$safeOffset&hidebroken=true&order=$safeOrder&reverse=true"
            }
            else -> {
                val t = URLEncoder.encode(cleanTag, "UTF-8")
                "$host/json/stations/bytag/$t?limit=$safeLimit&offset=$safeOffset&hidebroken=true&order=$safeOrder&reverse=true"
            }
        }

        suspend fun raceMirrorBatch(hosts: List<String>): List<OnlineRadioStation> =
            withTimeoutOrNull(11_000L) {
                coroutineScope {
                    val ch = Channel<List<OnlineRadioStation>>(capacity = Channel.UNLIMITED)
                    val jobs = hosts.map { host ->
                        launch(Dispatchers.IO) {
                            val body = runCatching { httpGet(buildRadioUrl(host), readTimeoutMs = 10_000) }.getOrNull() ?: return@launch
                            val parsed = runCatching {
                                parseRadioBrowserJson(
                                    body = body,
                                    defaultGenre = cleanTag.takeIf { it != "all" } ?: "radio",
                                    defaultCountry = cleanCountry.takeIf { it != "ALL" } ?: "INTL",
                                    offset = safeOffset
                                )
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

        val (remoteWinner, extraLiveProviders) = coroutineScope {
            val rbDeferred = async(Dispatchers.IO) {
                val firstWave = raceMirrorBatch(radioBrowserHosts.take(5))
                if (firstWave.isNotEmpty()) firstWave else raceMirrorBatch(radioBrowserHosts.drop(5))
            }

            val somaDeferred = async(Dispatchers.IO) {
                if (safeOffset == 0 && (cleanCountry == "ALL" || cleanCountry == "US")) {
                    runCatching { fetchSomaFmDirectory().filter(::matchesRadioFilter) }.getOrDefault(emptyList())
                } else emptyList()
            }

            val nightrideDeferred = async(Dispatchers.IO) {
                if (safeOffset == 0 && (cleanCountry == "ALL" || cleanCountry == "US") &&
                    (cleanTag == "all" || cleanTag == "synthwave" || cleanTag == "electronic" || cleanQuery.isNotBlank())
                ) {
                    runCatching { fetchNightrideFmDirectory().filter(::matchesRadioFilter) }.getOrDefault(emptyList())
                } else emptyList()
            }

            val rpDeferred = async(Dispatchers.IO) {
                if (safeOffset == 0 && (cleanCountry == "ALL" || cleanCountry == "US")) {
                    runCatching { fetchRadioParadiseDirectory().filter(::matchesRadioFilter) }.getOrDefault(emptyList())
                } else emptyList()
            }

            val fluxDeferred = async(Dispatchers.IO) {
                if (safeOffset == 0 && (cleanCountry == "ALL" || cleanCountry == "DE")) {
                    runCatching { fetchFluxFmDirectory().filter(::matchesRadioFilter) }.getOrDefault(emptyList())
                } else emptyList()
            }

            val m3uRadioDeferred = async(Dispatchers.IO) {
                if (safeOffset == 0) {
                    runCatching { fetchOpenM3uRadioDirectory(cleanTag, cleanCountry).filter(::matchesRadioFilter) }.getOrDefault(emptyList())
                } else emptyList()
            }

            val extras = somaDeferred.await() +
                rpDeferred.await() +
                nightrideDeferred.await() +
                fluxDeferred.await() +
                m3uRadioDeferred.await()
            rbDeferred.await() to extras
        }

        val icecastSlice = if (cleanCountry == "ALL" && (remoteWinner.size + extraLiveProviders.size) < 240) {
            fetchIcecastDirectory(600).filter(::matchesRadioFilter).take(250)
        } else emptyList()

        val merged = (remoteWinner + extraLiveProviders + icecastSlice).distinctBy { it.streamUrl }
        if (merged.isNotEmpty()) {
            radioCache[cacheKey] = System.currentTimeMillis() to merged
        }
        merged
    }

    /**
     * Loads the complete worldwide IPTV master index across 22 public M3U8 aggregators.
     */
    suspend fun fetchAllGlobalIptvChannels(): List<IptvChannel> = withContext(Dispatchers.IO) {
        val cacheKey = "iptv_all_worldwide_v5"
        iptvCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }

        val gate = Semaphore(12)
        val fetchedLists = coroutineScope {
            globalIptvPlaylistSources.map { (provider, url) ->
                async(Dispatchers.IO) {
                    gate.withPermit {
                        val raw = httpGet(url, accept = "*/*", readTimeoutMs = 11_000) ?: return@withPermit emptyList()
                        parseM3uChannels(
                            m3uText = raw,
                            defaultCountry = "WORLD",
                            defaultCategory = "LIVE TV",
                            providerTag = provider
                        )
                    }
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
     * Fetches live channels from a specific FAST/IPTV provider (e.g. "PLUTO-TV", "SAMSUNG-TV+",
     * "Plex-live", "roku", "tubi", "xumo", "rakuten", "distro-tv", "lg-channels", "sling-free").
     */
    suspend fun fetchIptvByProvider(providerTag: String): List<IptvChannel> = withContext(Dispatchers.IO) {
        val tag = providerTag.trim().uppercase(Locale.US)
        if (tag.isBlank() || tag == "ALL") return@withContext fetchAllGlobalIptvChannels()
        val cacheKey = "prov_v5_$tag"
        iptvCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }
        val matchingSources = globalIptvPlaylistSources.filter { it.first.equals(tag, ignoreCase = true) }
        if (matchingSources.isEmpty()) return@withContext fetchAllGlobalIptvChannels()

        val fetched = coroutineScope {
            matchingSources.map { (prov, url) ->
                async(Dispatchers.IO) {
                    val raw = httpGet(url, accept = "*/*", readTimeoutMs = 14_000) ?: return@async emptyList()
                    parseM3uChannels(raw, defaultCountry = "WORLD", defaultCategory = "LIVE TV", providerTag = prov)
                }
            }.awaitAll()
        }.flatten().distinctBy { it.streamUrl }

        if (fetched.isNotEmpty()) {
            iptvCache[cacheKey] = System.currentTimeMillis() to fetched
            return@withContext fetched
        }
        verifiedFallbackIptvChannels
    }

    suspend fun fetchIptvChannelsByCountry(countryCode: String): List<IptvChannel> = withContext(Dispatchers.IO) {
        val cc = countryCode.trim().lowercase(Locale.US)
        if (cc.isBlank() || cc == "all") {
            return@withContext fetchAllGlobalIptvChannels()
        }
        val cacheKey = "country_v5_$cc"
        iptvCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }

        val urls = listOf(
            "OPEN-TV" to "https://iptv-org.github.io/iptv/countries/$cc.m3u",
            "BROADCAST-NET" to "https://raw.githubusercontent.com/iptv-org/iptv/gh-pages/countries/$cc.m3u",
            "LIVE-CDN" to "https://cdn.jsdelivr.net/gh/iptv-org/iptv@gh-pages/countries/$cc.m3u"
        )

        // Smart mirror failover (stops at first healthy mirror instead of downloading 3 identical copies)
        var remote = emptyList<IptvChannel>()
        for ((provider, url) in urls) {
            val raw = httpGet(url, accept = "*/*", readTimeoutMs = 12_000) ?: continue
            val parsed = parseM3uChannels(raw, defaultCountry = cc.uppercase(Locale.US), providerTag = provider)
            if (parsed.isNotEmpty()) {
                remote = parsed.distinctBy { it.streamUrl }
                break
            }
        }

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
        val cacheKey = "cat_v5_$cat"
        iptvCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }

        val urls = listOf(
            "OPEN-TV" to "https://iptv-org.github.io/iptv/categories/$cat.m3u",
            "BROADCAST-NET" to "https://raw.githubusercontent.com/iptv-org/iptv/gh-pages/categories/$cat.m3u",
            "LIVE-CDN" to "https://cdn.jsdelivr.net/gh/iptv-org/iptv@gh-pages/categories/$cat.m3u"
        )

        // Smart mirror failover for category playlists
        var remote = emptyList<IptvChannel>()
        for ((provider, url) in urls) {
            val raw = httpGet(url, accept = "*/*", readTimeoutMs = 12_000) ?: continue
            val parsed = parseM3uChannels(raw, defaultCountry = "WORLD", defaultCategory = cat.uppercase(Locale.US), providerTag = provider)
            if (parsed.isNotEmpty()) {
                remote = parsed.distinctBy { it.streamUrl }
                break
            }
        }

        if (remote.isNotEmpty()) {
            iptvCache[cacheKey] = System.currentTimeMillis() to remote
            return@withContext remote
        }
        verifiedFallbackIptvChannels.filter { it.category.equals(cat, ignoreCase = true) }
            .ifEmpty { verifiedFallbackIptvChannels }
    }

    suspend fun fetchIptvChannelsByLanguage(langCode: String): List<IptvChannel> = withContext(Dispatchers.IO) {
        val lang = langCode.trim().lowercase(Locale.US)
        if (lang.isBlank()) return@withContext fetchAllGlobalIptvChannels()
        val cacheKey = "lang_v5_$lang"
        iptvCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }
        val raw = httpGet("https://iptv-org.github.io/iptv/languages/$lang.m3u", accept = "*/*", readTimeoutMs = 14_000)
            ?: httpGet("https://cdn.jsdelivr.net/gh/iptv-org/iptv@gh-pages/languages/$lang.m3u", accept = "*/*", readTimeoutMs = 14_000)
            ?: return@withContext emptyList()
        val parsed = parseM3uChannels(raw, defaultCountry = "WORLD", defaultCategory = lang.uppercase(Locale.US), providerTag = "WORLD-TV")
        if (parsed.isNotEmpty()) {
            iptvCache[cacheKey] = System.currentTimeMillis() to parsed
        }
        parsed
    }

    suspend fun fetchCustomM3uPlaylist(m3uUrl: String): List<IptvChannel> = withContext(Dispatchers.IO) {
        val clean = m3uUrl.trim()
        if (!clean.startsWith("http://") && !clean.startsWith("https://")) return@withContext emptyList()
        val raw = httpGet(clean, accept = "*/*", readTimeoutMs = 15_000) ?: return@withContext emptyList()
        parseM3uChannels(raw, defaultCountry = "CUSTOM", defaultCategory = "PLAYLIST", providerTag = "CUSTOM")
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
                val skipBuf = ByteArray(4096)
                var rawTitle = ""
                // Read up to 3 ICY metadata intervals in case the first block has lengthByte == 0
                for (attempt in 0 until 3) {
                    var remaining = metaInt
                    while (remaining > 0) {
                        val read = input.read(skipBuf, 0, minOf(skipBuf.size, remaining))
                        if (read <= 0) return@withContext null
                        remaining -= read
                    }
                    val lengthByte = input.read()
                    if (lengthByte < 0) return@withContext null
                    if (lengthByte == 0) continue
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
                    rawTitle = match?.groupValues?.getOrNull(1)?.trim().orEmpty()
                    if (rawTitle.isNotBlank()) break
                }
                if (rawTitle.isBlank()) return@withContext null

                val parts = rawTitle.split(" - ", " | ", " – ", " | ", limit = 2)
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

    private fun normalizeUnicodeMatch(raw: String): String =
        raw.lowercase(Locale.US)
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun scoreCreditCandidate(
        normTitle: String,
        normArtist: String,
        candTitle: String,
        candArtist: String
    ): Int {
        val ct = normalizeUnicodeMatch(candTitle)
        val ca = normalizeUnicodeMatch(candArtist)
        if (ct.isBlank()) return -100
        var score = 0

        if (normTitle.isNotBlank()) {
            val qWords = normTitle.split(" ").filter { it.isNotBlank() }
            val cWords = ct.split(" ").filter { it.isNotBlank() }.toSet()
            val qMatchRatio = if (qWords.isNotEmpty()) qWords.count { it in cWords }.toFloat() / qWords.size.toFloat() else 0f
            val extraWords = cWords.count { w -> w !in qWords && w !in setOf("feat", "ft", "version", "ver", "remastered", "radio", "edit", "explicit", "clean", "original", "single", "mix") }
            when {
                ct == normTitle -> score += 70
                qMatchRatio >= 0.99f && extraWords == 0 -> score += 62
                qMatchRatio >= 0.99f && extraWords <= 2 -> score += 46 - (extraWords * 8)
                normTitle.length >= 5 && ct.startsWith(normTitle) && extraWords <= 2 -> score += 40
                qMatchRatio >= 0.72f && extraWords <= 2 -> score += 26
                else -> score -= 45
            }
        }

        if (normArtist.isNotBlank()) {
            val aWords = normArtist.split(" ").filter { it.length >= 2 }.ifEmpty { listOf(normArtist) }
            val caWords = ca.split(" ").filter { it.isNotBlank() }.toSet()
            val aMatchRatio = aWords.count { w -> w in caWords || ca.contains(w) }.toFloat() / aWords.size.toFloat()
            when {
                ca == normArtist -> score += 60
                ca.contains(normArtist) || normArtist.contains(ca) -> score += 44
                aMatchRatio >= 0.80f -> score += 34
                aMatchRatio >= 0.50f -> score += 16
                else -> score -= 85 // Strictly reject wrong artist even if song title matches!
            }
        }

        val lowRaw = "$candTitle $candArtist".lowercase(Locale.US)
        if (lowRaw.contains("karaoke") && !normTitle.contains("karaoke")) score -= 90
        if (lowRaw.contains("tribute") && !normTitle.contains("tribute")) score -= 80
        if (lowRaw.contains("8-bit") && !normTitle.contains("8-bit")) score -= 70
        if (lowRaw.contains("lullaby") && !normTitle.contains("lullaby")) score -= 70
        if (lowRaw.contains("cover") && !normTitle.contains("cover")) score -= 50
        return score
    }

    private fun fetchAppleTrackCredits(
        term: String,
        cleanArtist: String,
        normTitle: String,
        normArtist: String
    ): TrackCreditsInfo {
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
            val body = httpGet("https://itunes.apple.com/search?term=$term&media=music&entity=song&limit=8")
            val results = body?.let { JSONObject(it).optJSONArray("results") }
            var obj: JSONObject? = null
            var bestScore = Int.MIN_VALUE
            if (results != null) {
                for (i in 0 until results.length()) {
                    val cand = results.optJSONObject(i) ?: continue
                    val s = scoreCreditCandidate(normTitle, normArtist, cand.optString("trackName"), cand.optString("artistName"))
                    if (s > bestScore) {
                        bestScore = s
                        obj = cand
                    }
                }
            }
            val matched = obj
            val minAcceptScore = if (normArtist.isNotBlank()) 68 else 48
            if (matched != null && bestScore >= minAcceptScore) {
                albumArtist = matched.optString("collectionArtistName").ifBlank { matched.optString("artistName").ifBlank { albumArtist } }
                val dNum = matched.optInt("discNumber", 1)
                val dCnt = matched.optInt("discCount", 1)
                discNumber = if (dCnt > 1) "$dNum / $dCnt" else "$dNum"
                val tNum = matched.optInt("trackNumber", 0)
                val tCnt = matched.optInt("trackCount", 0)
                trackNumber = if (tNum > 0 && tCnt > 0) "$tNum / $tCnt" else if (tNum > 0) "$tNum" else ""
                releaseDate = matched.optString("releaseDate").take(10)
                genre = matched.optString("primaryGenreName").trim()
                explicit = matched.optString("trackExplicitness").equals("explicit", ignoreCase = true)
                previewUrl = matched.optString("previewUrl").trim()
                artworkUrl = upgradeToMaxResArtwork(matched.optString("artworkUrl100").trim())
                val colId = matched.optLong("collectionId", 0L)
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
        return TrackCreditsInfo(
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

    private fun fetchDeezerTrackCredits(
        term: String,
        normTitle: String,
        normArtist: String
    ): List<String> {
        var isrc = ""
        var releaseDate = ""
        var bpm = 0
        var label = ""
        var explicit = false
        var contributors = ""
        var coverXl = ""
        runCatching {
            val searchBody = httpGet("https://api.deezer.com/search?q=$term&limit=8")
            val arr = searchBody?.let { JSONObject(it).optJSONArray("data") }
            var bestId = 0L
            var bestScore = Int.MIN_VALUE
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val cand = arr.optJSONObject(i) ?: continue
                    val artObj = cand.optJSONObject("artist")
                    val s = scoreCreditCandidate(normTitle, normArtist, cand.optString("title"), artObj?.optString("name").orEmpty())
                    if (s > bestScore) {
                        bestScore = s
                        bestId = cand.optLong("id", 0L)
                    }
                }
            }
            val minAcceptScore = if (normArtist.isNotBlank()) 68 else 48
            if (bestId > 0L && bestScore >= minAcceptScore) {
                val detailBody = httpGet("https://api.deezer.com/track/$bestId")
                if (detailBody != null) {
                    val dObj = JSONObject(detailBody)
                    isrc = dObj.optString("isrc").trim()
                    releaseDate = dObj.optString("release_date").take(10)
                    bpm = dObj.optDouble("bpm", 0.0).toInt().coerceIn(0, 260)
                    explicit = dObj.optBoolean("explicit_lyrics", false)
                    val contribArr = dObj.optJSONArray("contributors")
                    if (contribArr != null && contribArr.length() > 0) {
                        val names = mutableListOf<String>()
                        for (i in 0 until contribArr.length()) {
                            val n = contribArr.optJSONObject(i)?.optString("name").orEmpty().trim()
                            if (n.isNotBlank()) names.add(n)
                        }
                        contributors = names.distinct().joinToString(", ")
                    }
                    val albObj = dObj.optJSONObject("album")
                    if (albObj != null) {
                        coverXl = albObj.optString("cover_xl").trim()
                        val albId = albObj.optLong("id", 0L)
                        if (albId > 0L) {
                            val albBody = httpGet("https://api.deezer.com/album/$albId")
                            if (albBody != null) {
                                label = JSONObject(albBody).optString("label").trim()
                            }
                        }
                    }
                }
            }
        }
        return listOf(isrc, releaseDate, bpm.toString(), label, explicit.toString(), contributors, coverXl)
    }

    private fun fetchAudioDbMoodGenre(cleanArtist: String, cleanTitle: String): Pair<String, String> {
        var mood = ""
        var genre = ""
        runCatching {
            if (cleanArtist.isNotBlank() && cleanTitle.isNotBlank()) {
                val sParam = URLEncoder.encode(cleanArtist, "UTF-8")
                val tParam = URLEncoder.encode(cleanTitle, "UTF-8")
                val body = httpGet("https://www.theaudiodb.com/api/v1/json/2/searchtrack.php?s=$sParam&t=$tParam")
                val tArr = body?.let { JSONObject(it).optJSONArray("track") }
                val normT = normalizeUnicodeMatch(cleanTitle)
                val normA = normalizeUnicodeMatch(cleanArtist)
                var tObj: JSONObject? = null
                var bestAdbScore = Int.MIN_VALUE
                if (tArr != null) {
                    for (i in 0 until tArr.length()) {
                        val cand = tArr.optJSONObject(i) ?: continue
                        val sc = scoreCreditCandidate(normT, normA, cand.optString("strTrack"), cand.optString("strArtist"))
                        if (sc > bestAdbScore) {
                            bestAdbScore = sc
                            tObj = cand
                        }
                    }
                }
                if (tObj != null && bestAdbScore >= 68) {
                    mood = tObj.optString("strMood").trim()
                    genre = tObj.optString("strGenre").trim()
                }
            }
        }
        return mood to genre
    }

    private val mbRateLock = Any()
    @Volatile
    private var lastMbRequestWallMs: Long = 0L

    private fun musicBrainzGet(url: String): String? {
        synchronized(mbRateLock) {
            val now = System.currentTimeMillis()
            val waitMs = 1_050L - (now - lastMbRequestWallMs)
            if (waitMs > 0L) {
                runCatching { Thread.sleep(waitMs.coerceAtMost(1_100L)) }
            }
            lastMbRequestWallMs = System.currentTimeMillis()
        }
        return httpGet(url)
    }

    /**
     * Parses YouTube Music auto-generated DDEX Art Track descriptions ("Provided to YouTube by ...",
     * "Producer:", "Composer:", "Lyricist:", "Arranger:", "Mixing Engineer:", "Mastering Engineer:",
     * "Released on:", copyright line) into structured credits.
     */
    fun parseYouTubeDescriptionCredits(description: String): TrackCreditsInfo {
        if (description.isBlank()) return TrackCreditsInfo()
        val producers = LinkedHashSet<String>()
        val composers = LinkedHashSet<String>()
        val lyricists = LinkedHashSet<String>()
        val arrangers = LinkedHashSet<String>()
        val engineers = LinkedHashSet<String>()
        var distributor = ""
        var releaseDate = ""
        var copyright = ""

        description.lines().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isBlank()) return@forEach
            val low = line.lowercase(Locale.US)
            when {
                low.startsWith("provided to youtube by ") -> {
                    distributor = line.substringAfter("by ", "").trim().ifBlank { distributor }
                }
                line.startsWith("℗") || line.startsWith("©") || low.startsWith("(p)") || low.startsWith("(c)") -> {
                    if (copyright.isBlank()) copyright = line
                }
                low.startsWith("released on:") -> {
                    releaseDate = line.substringAfter(":").trim()
                }
                line.contains(":") -> {
                    val key = line.substringBefore(":").trim().lowercase(Locale.US)
                    val value = line.substringAfter(":").trim()
                    if (value.isBlank() || value.length > 140 || value.startsWith("http", ignoreCase = true)) return@forEach
                    val names = value.split(",", "&", "/").map { it.trim() }.filter { it.length in 2..60 }
                    if (key.contains("producer")) producers.addAll(names)
                    if (key.contains("lyricist") || key.contains("author") || key.contains("words")) lyricists.addAll(names)
                    if (key.contains("arranger") || key.contains("arrangement") || key.contains("programming")) arrangers.addAll(names)
                    if (key.contains("composer") || key.contains("writer") || key.contains("songwriter") || key.contains("music by")) composers.addAll(names)
                    if (key.contains("mix") || key.contains("master") || key.contains("engineer") || key.contains("studio personnel") || key.contains("recording")) {
                        engineers.addAll(names)
                    }
                    if (key == "label" || key == "record label" || key == "publisher" || key == "music publisher") {
                        if (distributor.isBlank()) distributor = value
                    }
                }
            }
        }

        return TrackCreditsInfo(
            composer = composers.joinToString(", "),
            producer = producers.joinToString(", "),
            lyricist = lyricists.joinToString(", "),
            arranger = arrangers.joinToString(", "),
            mixer = engineers.joinToString(", "),
            distributor = distributor,
            releaseDate = releaseDate,
            copyright = copyright
        )
    }

    private suspend fun fetchYouTubeTopicCredits(
        cleanTitle: String,
        cleanArtist: String,
        knownVideoId: String = ""
    ): TrackCreditsInfo = runCatching {
        var directCredits = TrackCreditsInfo()
        if (knownVideoId.length == 11) {
            val resolved = YouTubeMusicService.resolveStreams(knownVideoId, requireVideo = false)
            val desc = resolved?.description.orEmpty()
            if (desc.isNotBlank()) {
                directCredits = parseYouTubeDescriptionCredits(desc)
            }
        }
        val hasDirectRoles = directCredits.producer.isNotBlank() && directCredits.composer.isNotBlank()
        if (hasDirectRoles) return@runCatching directCredits

        // Always fall back to YouTube Topic Art Track description when knownVideoId is an MV or lacks DDEX credits
        val q = listOf(cleanArtist, cleanTitle, "Provided to YouTube").filter { it.isNotBlank() }.joinToString(" ")
        val results = YouTubeMusicService.searchMusic(q, videosOnly = false)
        val normT = normalizeUnicodeMatch(cleanTitle)
        val normA = normalizeUnicodeMatch(cleanArtist)
        val topicVid = results.firstOrNull { cand ->
            cand.videoId.length == 11 &&
                cand.videoId != knownVideoId &&
                (cand.artist.contains("Topic", ignoreCase = true) ||
                    scoreCreditCandidate(normT, normA, cand.title, cand.artist) >= 48)
        }?.videoId.orEmpty()
        if (topicVid.length != 11) return@runCatching directCredits
        val topicResolved = YouTubeMusicService.resolveStreams(topicVid, requireVideo = false)
        val topicCredits = parseYouTubeDescriptionCredits(topicResolved?.description.orEmpty())
        TrackCreditsInfo(
            composer = directCredits.composer.ifBlank { topicCredits.composer },
            producer = directCredits.producer.ifBlank { topicCredits.producer },
            lyricist = directCredits.lyricist.ifBlank { topicCredits.lyricist },
            arranger = directCredits.arranger.ifBlank { topicCredits.arranger },
            mixer = directCredits.mixer.ifBlank { topicCredits.mixer },
            distributor = directCredits.distributor.ifBlank { topicCredits.distributor },
            releaseDate = directCredits.releaseDate.ifBlank { topicCredits.releaseDate },
            copyright = directCredits.copyright.ifBlank { topicCredits.copyright }
        )
    }.getOrDefault(TrackCreditsInfo())

    private fun fetchGeniusTrackCredits(
        cleanTitle: String,
        cleanArtist: String,
        normTitle: String,
        normArtist: String
    ): TrackCreditsInfo = runCatching {
        val q = URLEncoder.encode("$cleanArtist $cleanTitle".trim(), "UTF-8")
        val searchBody = httpGet("https://genius.com/api/search/multi?q=$q", readTimeoutMs = 6000) ?: return@runCatching TrackCreditsInfo()
        val sections = JSONObject(searchBody).optJSONObject("response")?.optJSONArray("sections") ?: return@runCatching TrackCreditsInfo()
        var bestSongId = 0L
        var bestScore = -1
        for (s in 0 until sections.length()) {
            val sec = sections.optJSONObject(s) ?: continue
            val hits = sec.optJSONArray("hits") ?: continue
            for (h in 0 until hits.length()) {
                val res = hits.optJSONObject(h)?.optJSONObject("result") ?: continue
                val id = res.optLong("id", 0L)
                if (id <= 0L) continue
                val t = res.optString("title")
                val a = res.optString("artist_names").ifBlank { res.optJSONObject("primary_artist")?.optString("name").orEmpty() }
                val sc = scoreCreditCandidate(normTitle, normArtist, t, a)
                if (sc > bestScore) {
                    bestScore = sc
                    bestSongId = id
                }
            }
        }
        val minGeniusScore = if (normArtist.isNotBlank()) 72 else 52
        if (bestSongId <= 0L || bestScore < minGeniusScore) return@runCatching TrackCreditsInfo()
        val songBody = httpGet("https://genius.com/api/songs/$bestSongId", readTimeoutMs = 6500) ?: return@runCatching TrackCreditsInfo()
        val song = JSONObject(songBody).optJSONObject("response")?.optJSONObject("song") ?: return@runCatching TrackCreditsInfo()

        val producers = LinkedHashSet<String>()
        val writers = LinkedHashSet<String>()
        val lyricists = LinkedHashSet<String>()
        val arrangers = LinkedHashSet<String>()
        val engineers = LinkedHashSet<String>()
        var distributor = ""
        var copyright = ""

        song.optJSONArray("producer_artists")?.let { arr ->
            for (i in 0 until arr.length()) arr.optJSONObject(i)?.optString("name")?.takeIf { it.isNotBlank() }?.let { producers.add(it) }
        }
        song.optJSONArray("writer_artists")?.let { arr ->
            for (i in 0 until arr.length()) arr.optJSONObject(i)?.optString("name")?.takeIf { it.isNotBlank() }?.let { writers.add(it) }
        }
        song.optJSONArray("custom_performances")?.let { arr ->
            for (i in 0 until arr.length()) {
                val perf = arr.optJSONObject(i) ?: continue
                val lbl = perf.optString("label").lowercase(Locale.US)
                val pArtists = perf.optJSONArray("artists") ?: continue
                val names = (0 until pArtists.length()).mapNotNull { pArtists.optJSONObject(it)?.optString("name")?.takeIf { n -> n.isNotBlank() } }
                if (names.isEmpty()) continue
                if (lbl.contains("producer")) producers.addAll(names)
                if (lbl.contains("lyric") || lbl.contains("words")) lyricists.addAll(names)
                if (lbl.contains("compos") || lbl.contains("writ")) writers.addAll(names)
                if (lbl.contains("arrang") || lbl.contains("program")) arrangers.addAll(names)
                if (lbl.contains("mix") || lbl.contains("master") || lbl.contains("engineer") || lbl.contains("record")) engineers.addAll(names)
                if (lbl.contains("label") || lbl.contains("distributor") || lbl.contains("publisher")) {
                    if (distributor.isBlank()) distributor = names.joinToString(", ")
                }
                if (lbl.contains("copyright") || lbl.contains("phonographic")) {
                    if (copyright.isBlank()) copyright = names.joinToString(", ")
                }
            }
        }
        val lang = song.optString("language").trim()
        val relDate = song.optString("release_date").trim()
        val genre = song.optJSONObject("primary_tag")?.optString("name").orEmpty().trim()
        TrackCreditsInfo(
            composer = writers.joinToString(", "),
            producer = producers.joinToString(", "),
            lyricist = lyricists.ifEmpty { writers }.joinToString(", "),
            arranger = arrangers.joinToString(", "),
            mixer = engineers.joinToString(", "),
            distributor = distributor,
            releaseDate = relDate,
            copyright = copyright,
            genre = genre,
            language = lang
        )
    }.getOrDefault(TrackCreditsInfo())

    private fun fetchWikipediaTrackCredits(
        cleanTitle: String,
        cleanArtist: String
    ): TrackCreditsInfo = runCatching {
        val normT = normalizeUnicodeMatch(cleanTitle)
        val normA = normalizeUnicodeMatch(cleanArtist)
        if (normT.isBlank()) return@runCatching TrackCreditsInfo()
        val q = URLEncoder.encode("\"$cleanTitle\" $cleanArtist song", "UTF-8")
        val searchBody = httpGet("https://en.wikipedia.org/w/api.php?action=query&list=search&srsearch=$q&srlimit=5&format=json", readTimeoutMs = 5500)
            ?: return@runCatching TrackCreditsInfo()
        val hits = JSONObject(searchBody).optJSONObject("query")?.optJSONArray("search") ?: return@runCatching TrackCreditsInfo()
        var matchedWikiTitle = ""
        for (i in 0 until hits.length()) {
            val h = hits.optJSONObject(i) ?: continue
            val wt = h.optString("title").trim()
            val snippet = normalizeUnicodeMatch(h.optString("snippet").replace(Regex("<[^>]+>"), " "))
            val normWt = normalizeUnicodeMatch(wt.replace(Regex("""\s*\([^)]*\)"""), ""))
            val titleMatches = normWt == normT || (normT.length >= 4 && normWt.contains(normT))
            val artistMatches = normA.isBlank() || normalizeUnicodeMatch(wt).contains(normA) || snippet.contains(normA)
            if (titleMatches && artistMatches) {
                matchedWikiTitle = wt
                break
            }
        }
        if (matchedWikiTitle.isBlank()) return@runCatching TrackCreditsInfo()
        val encTitle = URLEncoder.encode(matchedWikiTitle, "UTF-8")
        val pageBody = httpGet("https://en.wikipedia.org/w/api.php?action=query&prop=revisions&rvprop=content&rvslots=main&titles=$encTitle&format=json", readTimeoutMs = 6000)
            ?: return@runCatching TrackCreditsInfo()
        val pages = JSONObject(pageBody).optJSONObject("query")?.optJSONObject("pages") ?: return@runCatching TrackCreditsInfo()
        val firstKey = pages.keys().asSequence().firstOrNull() ?: return@runCatching TrackCreditsInfo()
        val rawWiki = pages.optJSONObject(firstKey)
            ?.optJSONArray("revisions")?.optJSONObject(0)
            ?.optJSONObject("slots")?.optJSONObject("main")
            ?.optString("*").orEmpty()
        if (rawWiki.isBlank()) return@runCatching TrackCreditsInfo()
        // Verify this Wikipedia page is genuinely a song/single infobox for THIS artist
        val wikiHead = normalizeUnicodeMatch(rawWiki.take(2500))
        val isSongBox = rawWiki.contains("Infobox song", ignoreCase = true) || rawWiki.contains("Infobox single", ignoreCase = true)
        if (!isSongBox || (normA.isNotBlank() && !wikiHead.contains(normA))) {
            return@runCatching TrackCreditsInfo()
        }

        fun cleanWikiVal(raw: String): String = raw
            .replace(Regex("""<ref[^>]*>.*?</ref>""", RegexOption.DOT_MATCHES_ALL), "")
            .replace(Regex("""<ref[^/>]*/>"""), "")
            .replace(Regex("""\{\{(?:flatlist|hlist|plainlist|ubl|unbulleted list)\|""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\[\[(?:[^|\]]+\|)?([^\]]+)\]\]"""), "$1")
            .replace(Regex("""\{\{[^}]+\}\}"""), "")
            .replace("*", ",")
            .replace("<br />", ", ").replace("<br>", ", ").replace("<br/>", ", ")
            .replace(Regex("""['"{}\[\]]"""), "")
            .replace(Regex("""\s*,\s*"""), ", ")
            .replace(Regex("""^,\s*|,\s*$"""), "")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()
            .take(120)

        fun field(name: String): String {
            val m = Regex("""(?im)^\|\s*$name\s*=\s*(.+)$""").find(rawWiki) ?: return ""
            return cleanWikiVal(m.groupValues[1])
        }

        val keyMatch = Regex("""(?i)\bkey of\s+([A-G][#♯b♭]?\s*(?:major|minor))""").find(rawWiki)?.groupValues?.getOrNull(1)
            ?.replace('♯', '#')?.replace('♭', 'b')?.trim().orEmpty()
        val bpmMatch = Regex("""(?i)\b(\d{2,3})\s*(?:beats per minute|bpm)\b""").find(rawWiki)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0

        TrackCreditsInfo(
            composer = field("composer").ifBlank { field("writer") },
            lyricist = field("lyricist"),
            producer = field("producer"),
            distributor = field("label"),
            genre = field("genre"),
            language = field("language"),
            musicalKey = keyMatch,
            bpm = if (bpmMatch in 55..220) bpmMatch else 0
        )
    }.getOrDefault(TrackCreditsInfo())

    private fun fetchAcousticBrainzKeyBpmMood(recordingMbid: String): Triple<String, Int, String> = runCatching {
        if (recordingMbid.length < 30) return@runCatching Triple("", 0, "")
        val body = httpGet("https://acousticbrainz.org/api/v1/$recordingMbid/low-level", readTimeoutMs = 5000) ?: return@runCatching Triple("", 0, "")
        val json = JSONObject(body)
        val tonal = json.optJSONObject("tonal")
        val k = tonal?.optString("key_key").orEmpty().trim()
        val scale = tonal?.optString("key_scale").orEmpty().trim()
        val musicalKey = if (k.isNotBlank() && scale.isNotBlank()) "$k $scale" else k
        val bpm = json.optJSONObject("rhythm")?.optDouble("bpm", 0.0)?.toInt()?.takeIf { it in 55..220 } ?: 0
        Triple(musicalKey, bpm, "")
    }.getOrDefault(Triple("", 0, ""))

    private fun fetchMusicBrainzTrackCredits(
        cleanTitle: String,
        cleanArtist: String,
        normTitle: String,
        normArtist: String,
        knownIsrc: String = ""
    ): List<String> {
        var isrc = knownIsrc
        var composer = ""
        var lyricist = ""
        var producer = ""
        var arranger = ""
        var mixer = ""
        var mbLabel = ""
        runCatching {
            var recId = ""
            // Fast path: exact ISRC lookup when Deezer or local file tags already provided an ISRC
            if (knownIsrc.isNotBlank()) {
                val isrcBody = musicBrainzGet(
                    "https://musicbrainz.org/ws/2/isrc/${URLEncoder.encode(knownIsrc, "UTF-8")}?inc=recordings+artist-rels+work-rels+releases&fmt=json"
                )
                val isrcRecs = isrcBody?.let { JSONObject(it).optJSONArray("recordings") }
                if (isrcRecs != null && isrcRecs.length() > 0) {
                    recId = isrcRecs.optJSONObject(0)?.optString("id").orEmpty()
                }
            }
            if (recId.isBlank()) {
                val mbQuery = if (cleanArtist.isNotBlank()) {
                    URLEncoder.encode("recording:\"$cleanTitle\" AND artist:\"$cleanArtist\"", "UTF-8")
                } else {
                    URLEncoder.encode("recording:\"$cleanTitle\"", "UTF-8")
                }
                val body = musicBrainzGet("https://musicbrainz.org/ws/2/recording/?query=$mbQuery&fmt=json&limit=5")
                    ?: musicBrainzGet("https://musicbrainz.org/ws/2/recording/?query=${URLEncoder.encode("$cleanTitle $cleanArtist".trim(), "UTF-8")}&fmt=json&limit=5")
                val recs = body?.let { JSONObject(it).optJSONArray("recordings") }
                var rec: JSONObject? = null
                var bestMbScore = Int.MIN_VALUE
                if (recs != null) {
                    for (i in 0 until recs.length()) {
                        val cand = recs.optJSONObject(i) ?: continue
                        val ac = cand.optJSONArray("artist-credit")?.optJSONObject(0)?.optString("name").orEmpty()
                        val s = scoreCreditCandidate(normTitle, normArtist, cand.optString("title"), ac) + (cand.optInt("score", 0) / 5)
                        if (s > bestMbScore) {
                            bestMbScore = s
                            rec = cand
                        }
                    }
                }
                val matchedRec = rec
                val minMbAccept = if (normArtist.isNotBlank()) 78 else 55
                if (matchedRec != null && bestMbScore >= minMbAccept) {
                    if (isrc.isBlank()) {
                        val isrcArr = matchedRec.optJSONArray("isrcs")
                        if (isrcArr != null && isrcArr.length() > 0) {
                            isrc = isrcArr.optString(0).trim()
                        }
                    }
                    recId = matchedRec.optString("id").trim()
                }
            }

            if (recId.isNotBlank()) {
                val detailBody = musicBrainzGet("https://musicbrainz.org/ws/2/recording/$recId?inc=artist-rels+work-rels+work-level-rels+releases+isrcs&fmt=json")
                if (detailBody != null) {
                    val dObj = JSONObject(detailBody)
                    if (isrc.isBlank()) {
                        val dIsrcs = dObj.optJSONArray("isrcs")
                        if (dIsrcs != null && dIsrcs.length() > 0) isrc = dIsrcs.optString(0).trim()
                    }
                    val rels = dObj.optJSONArray("relations")
                    val producers = LinkedHashSet<String>()
                    val composers = LinkedHashSet<String>()
                    val lyricists = LinkedHashSet<String>()
                    val arrangers = LinkedHashSet<String>()
                    val mixers = LinkedHashSet<String>()
                    val workIds = LinkedHashSet<String>()

                    fun absorbRelation(r: JSONObject) {
                        val rType = r.optString("type").lowercase(Locale.US)
                        val name = r.optJSONObject("artist")?.optString("name").orEmpty()
                        if (name.isBlank()) return
                        when {
                            rType.contains("arranger") || rType.contains("orchestrat") -> arrangers.add(name)
                            rType.contains("mix") || rType.contains("engineer") || rType.contains("master") || rType.contains("recording") || rType.contains("programming") -> mixers.add(name)
                            rType.contains("producer") -> producers.add(name)
                            rType.contains("lyricist") -> lyricists.add(name)
                            rType.contains("composer") || rType.contains("writer") -> composers.add(name)
                        }
                    }

                    if (rels != null) {
                        for (i in 0 until rels.length()) {
                            val r = rels.optJSONObject(i) ?: continue
                            val wObj = r.optJSONObject("work")
                            if (wObj != null) {
                                val wid = wObj.optString("id").trim()
                                if (wid.isNotBlank()) workIds.add(wid)
                                val inlineWorkRels = wObj.optJSONArray("relations")
                                if (inlineWorkRels != null) {
                                    for (j in 0 until inlineWorkRels.length()) {
                                        inlineWorkRels.optJSONObject(j)?.let(::absorbRelation)
                                    }
                                }
                            }
                            absorbRelation(r)
                        }
                    }

                    if (workIds.isNotEmpty() && (composers.isEmpty() || lyricists.isEmpty())) {
                        val workBody = musicBrainzGet("https://musicbrainz.org/ws/2/work/${workIds.first()}?inc=artist-rels&fmt=json")
                        val workRels = workBody?.let { JSONObject(it).optJSONArray("relations") }
                        if (workRels != null) {
                            for (i in 0 until workRels.length()) {
                                workRels.optJSONObject(i)?.let(::absorbRelation)
                            }
                        }
                    }

                    val relList = dObj.optJSONArray("releases")
                    if (relList != null && relList.length() > 0) {
                        for (ri in 0 until minOf(relList.length(), 2)) {
                            val relId = relList.optJSONObject(ri)?.optString("id").orEmpty()
                            if (relId.isBlank()) continue
                            val relBody = musicBrainzGet("https://musicbrainz.org/ws/2/release/$relId?inc=labels&fmt=json")
                            val labArr = relBody?.let { JSONObject(it).optJSONArray("label-info") }
                            if (labArr != null && labArr.length() > 0) {
                                val labName = labArr.optJSONObject(0)?.optJSONObject("label")?.optString("name")?.trim().orEmpty()
                                if (labName.isNotBlank() && !labName.equals("[no label]", ignoreCase = true)) {
                                    mbLabel = labName
                                    break
                                }
                            }
                        }
                    }

                    if (producers.isNotEmpty()) producer = producers.joinToString(", ")
                    if (composers.isNotEmpty()) composer = composers.joinToString(", ")
                    if (lyricists.isNotEmpty()) lyricist = lyricists.joinToString(", ")
                    if (arrangers.isNotEmpty()) arranger = arrangers.joinToString(", ")
                    if (mixers.isNotEmpty()) mixer = mixers.joinToString(", ")
                }
            }
        }
        return listOf(isrc, composer, producer, lyricist, mixer, mbLabel, arranger)
    }

    suspend fun fetchExtendedTrackCredits(
        title: String,
        artist: String,
        knownVideoId: String = "",
        knownDescription: String = "",
        knownIsrc: String = "",
        forceRefresh: Boolean = false
    ): TrackCreditsInfo = withContext(Dispatchers.IO) {
        val (cleanTitle, cleanArtist) = cleanMetadataQuery(title, artist)
        val cacheKey = "v9_strict_${normalizeUnicodeMatch(cleanArtist)}|${normalizeUnicodeMatch(cleanTitle)}|${knownVideoId.take(11)}"
        if (!forceRefresh) {
            creditsCache[cacheKey]?.let { (ts, cached) ->
                if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
            }
        }

        val term = URLEncoder.encode("$cleanArtist $cleanTitle".trim(), "UTF-8")
        val normTitle = normalizeUnicodeMatch(cleanTitle)
        val normArtist = normalizeUnicodeMatch(cleanArtist)

        val inlineYtCredits = parseYouTubeDescriptionCredits(knownDescription)

        val result = coroutineScope {
            val appleDeferred = async(Dispatchers.IO) { fetchAppleTrackCredits(term, cleanArtist, normTitle, normArtist) }
            val deezerDeferred = async(Dispatchers.IO) { fetchDeezerTrackCredits(term, normTitle, normArtist) }
            val audioDbDeferred = async(Dispatchers.IO) { fetchAudioDbMoodGenre(cleanArtist, cleanTitle) }
            val ytDescDeferred = async(Dispatchers.IO) {
                val completeInline = inlineYtCredits.producer.isNotBlank() &&
                    inlineYtCredits.composer.isNotBlank() &&
                    inlineYtCredits.lyricist.isNotBlank()
                if (completeInline) inlineYtCredits
                else fetchYouTubeTopicCredits(cleanTitle, cleanArtist, knownVideoId)
            }
            val geniusDeferred = async(Dispatchers.IO) { fetchGeniusTrackCredits(cleanTitle, cleanArtist, normTitle, normArtist) }
            val wikiDeferred = async(Dispatchers.IO) { fetchWikipediaTrackCredits(cleanTitle, cleanArtist) }

            val apple = appleDeferred.await()
            val dzParts = deezerDeferred.await()
            val dzIsrc = dzParts.getOrNull(0).orEmpty().ifBlank { knownIsrc }
            val dzDate = dzParts.getOrNull(1).orEmpty()
            val dzBpm = dzParts.getOrNull(2)?.toIntOrNull() ?: 0
            val dzLabel = dzParts.getOrNull(3).orEmpty()
            val dzExplicit = dzParts.getOrNull(4)?.toBooleanStrictOrNull() ?: false
            val dzContributors = dzParts.getOrNull(5).orEmpty()
            val dzCoverXl = dzParts.getOrNull(6).orEmpty()
            val (adbMood, adbGenre) = audioDbDeferred.await()
            val ytCredits = ytDescDeferred.await()
            val genius = geniusDeferred.await()
            val wiki = wikiDeferred.await()
            val mbParts = fetchMusicBrainzTrackCredits(cleanTitle, cleanArtist, normTitle, normArtist, dzIsrc)

            val mergedComposer = inlineYtCredits.composer
                .ifBlank { ytCredits.composer }
                .ifBlank { genius.composer }
                .ifBlank { mbParts.getOrNull(1).orEmpty() }
                .ifBlank { wiki.composer }
            val mergedProducer = inlineYtCredits.producer
                .ifBlank { ytCredits.producer }
                .ifBlank { genius.producer }
                .ifBlank { mbParts.getOrNull(2).orEmpty() }
                .ifBlank { wiki.producer }
            val mergedLyricist = inlineYtCredits.lyricist
                .ifBlank { ytCredits.lyricist }
                .ifBlank { genius.lyricist }
                .ifBlank { mbParts.getOrNull(3).orEmpty() }
                .ifBlank { wiki.lyricist }
                .ifBlank { mergedComposer }
            val mergedArranger = inlineYtCredits.arranger
                .ifBlank { ytCredits.arranger }
                .ifBlank { genius.arranger }
                .ifBlank { mbParts.getOrNull(6).orEmpty() }
            val mergedMixer = inlineYtCredits.mixer
                .ifBlank { ytCredits.mixer }
                .ifBlank { genius.mixer }
                .ifBlank { mbParts.getOrNull(4).orEmpty() }
            val mergedDist = apple.distributor
                .ifBlank { inlineYtCredits.distributor }
                .ifBlank { ytCredits.distributor }
                .ifBlank { genius.distributor }
                .ifBlank { dzLabel }
                .ifBlank { mbParts.getOrNull(5).orEmpty() }
                .ifBlank { wiki.distributor }
            val mergedDate = apple.releaseDate
                .ifBlank { inlineYtCredits.releaseDate }
                .ifBlank { ytCredits.releaseDate }
                .ifBlank { genius.releaseDate }
                .ifBlank { dzDate }
            val mergedCopy = apple.copyright
                .ifBlank { inlineYtCredits.copyright }
                .ifBlank { ytCredits.copyright }
                .ifBlank { genius.copyright }
                .ifBlank { dzLabel }
            val mergedBpm = dzBpm.takeIf { it in 55..220 } ?: wiki.bpm
            val mergedKey = wiki.musicalKey
            val mergedLang = genius.language.ifBlank { wiki.language }
            val mergedGenre = apple.genre.ifBlank { genius.genre }.ifBlank { adbGenre }.ifBlank { wiki.genre }

            TrackCreditsInfo(
                albumArtist = apple.albumArtist.ifBlank { dzContributors },
                composer = mergedComposer,
                producer = mergedProducer,
                lyricist = mergedLyricist,
                arranger = mergedArranger,
                mixer = mergedMixer,
                distributor = mergedDist,
                isrc = dzIsrc.ifBlank { mbParts.getOrNull(0).orEmpty() },
                discNumber = apple.discNumber,
                trackNumber = apple.trackNumber,
                releaseDate = mergedDate,
                copyright = mergedCopy,
                bpm = mergedBpm,
                musicalKey = mergedKey,
                mood = adbMood,
                genre = mergedGenre,
                language = mergedLang,
                explicit = apple.explicit || dzExplicit,
                previewUrl = apple.previewUrl,
                artworkUrl = apple.artworkUrl.ifBlank { dzCoverXl }
            )
        }

        val hasAnyRichData = listOf(
            result.composer, result.producer, result.lyricist, result.arranger,
            result.mixer, result.distributor, result.isrc, result.musicalKey
        ).any { it.isNotBlank() }
        if (hasAnyRichData) {
            creditsCache[cacheKey] = System.currentTimeMillis() to result
        }
        result
    }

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
        val cacheKey = "v5_${clean.lowercase(Locale.US)}"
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
                    val body = httpGet("https://itunes.apple.com/search?term=$encoded&media=music&entity=album&limit=6")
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

            val relatedDef = async(Dispatchers.IO) {
                fetchRelatedArtists(clean).take(6)
            }

            val wiki = wikiDef.await()
            val adb = audioDbDef.await()
            val dz = deezerDef.await()
            val albums = topAlbumsDef.await()
            val related = relatedDef.await()

            when {
                wiki != null -> wiki.copy(
                    tagline = wiki.tagline.ifBlank { adb?.tagline.orEmpty() },
                    thumbnailUrl = wiki.thumbnailUrl ?: adb?.thumbnailUrl ?: dz?.thumbnailUrl,
                    country = adb?.country.orEmpty(),
                    formedYear = adb?.formedYear.orEmpty(),
                    genres = adb?.genres.orEmpty(),
                    fanCount = dz?.fanCount ?: 0,
                    topAlbums = albums,
                    relatedArtists = related
                )
                adb != null -> adb.copy(
                    thumbnailUrl = adb.thumbnailUrl ?: dz?.thumbnailUrl,
                    fanCount = dz?.fanCount ?: 0,
                    topAlbums = albums,
                    relatedArtists = related
                )
                dz != null -> dz.copy(
                    summary = "${dz.name} is an active recording artist available to stream and explore across BOUNZE!.",
                    topAlbums = albums,
                    relatedArtists = related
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
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(endpoint).openConnection() as? HttpURLConnection) ?: return null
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
            runCatching { conn?.disconnect() }
        }
    }
}
