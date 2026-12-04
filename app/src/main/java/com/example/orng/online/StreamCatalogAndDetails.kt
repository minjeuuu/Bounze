package com.example.orng.online

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

enum class StreamSearchFilter(val id: String, val label: String) {
    ALL("all", "ALL"),
    TRACKS("tracks", "TRACKS"),
    ALBUMS("albums", "ALBUMS"),
    ARTISTS("artists", "ARTISTS"),
    VIDEOS("videos", "VIDEOS")
}

data class YtAlbumItem(
    val browseId: String,
    val playlistId: String = "",
    val title: String,
    val artist: String,
    val year: String = "",
    val thumbnailUrl: String = "",
    val trackCountHint: Int = 0
)

data class YtArtistItem(
    val browseId: String,
    val name: String,
    val subscribersText: String = "",
    val thumbnailUrl: String = ""
)

data class YtAlbumDetails(
    val album: YtAlbumItem,
    val tracks: List<YtMusicItem>,
    val musicVideos: List<YtMusicItem>,
    val description: String = ""
)

data class YtArtistDetails(
    val artist: YtArtistItem,
    val topTracks: List<YtMusicItem>,
    val albums: List<YtAlbumItem>,
    val musicVideos: List<YtMusicItem>,
    val singles: List<YtAlbumItem> = emptyList(),
    val relatedArtists: List<YtArtistItem> = emptyList(),
    val bannerUrl: String = "",
    val description: String = ""
)

data class StreamSearchBundle(
    val query: String,
    val tracks: List<YtMusicItem> = emptyList(),
    val albums: List<YtAlbumItem> = emptyList(),
    val artists: List<YtArtistItem> = emptyList(),
    val videos: List<YtMusicItem> = emptyList()
)

@OptIn(ExperimentalFoundationApi::class)
private fun Modifier.catalogMarquee(): Modifier = this.basicMarquee(
    iterations = Int.MAX_VALUE,
    initialDelayMillis = 850,
    repeatDelayMillis = 1200,
    spacing = MarqueeSpacing(28.dp),
    velocity = 34.dp
)

object YouTubeCatalogService {

    private const val WEB_REMIX_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36"
    private const val CACHE_TTL_MS = 10 * 60 * 1000L

    // YouTube Music (WEB_REMIX) Search Filter Params
    private const val PARAM_SONGS = "EgWKAQIIAWoKEAkQChAFEAMQBA%3D%3D"
    private const val PARAM_ALBUMS = "EgWKAQIYAWoKEAkQChAFEAMQBA%3D%3D"
    private const val PARAM_ARTISTS = "EgWKAQIgAWoKEAkQChAFEAMQBA%3D%3D"
    private const val PARAM_VIDEOS = "EgWKAQIQAWoKEAkQChAFEAMQBA%3D%3D"

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val songSearchCache = ConcurrentHashMap<String, Pair<Long, List<YtMusicItem>>>()
    private val albumSearchCache = ConcurrentHashMap<String, Pair<Long, List<YtAlbumItem>>>()
    private val artistSearchCache = ConcurrentHashMap<String, Pair<Long, List<YtArtistItem>>>()
    private val albumDetailCache = ConcurrentHashMap<String, Pair<Long, YtAlbumDetails>>()
    private val artistDetailCache = ConcurrentHashMap<String, Pair<Long, YtArtistDetails>>()

    private val nonSongNoiseTerms = listOf(
        "reaction", "reacts to", "review", "interview", "podcast", "unboxing",
        "1 hour", "10 hours", "looped", "slowed", "sped up", "nightcore", "8d audio",
        "karaoke", "instrumental", "tutorial", "guitar lesson", "piano cover",
        "drum cover", "vocal coach", "explained", "behind the scenes", "making of",
        "teaser", "trailer", "#shorts", "fancam", "lyric prank", "megamix", "nonstop"
    )

    private val googleSizeParamRegex = Regex("""=w\d+-h\d+[^&\s]*""")
    private val googleSquareParamRegex = Regex("""=s\d+[^&\s]*""")

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .callTimeout(10, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .connectionPool(ConnectionPool(12, 5, TimeUnit.MINUTES))
            .build()
    }

    fun clearCaches() {
        songSearchCache.clear()
        albumSearchCache.clear()
        artistSearchCache.clear()
        albumDetailCache.clear()
        artistDetailCache.clear()
    }

    /**
     * Upgrades tiny YouTube Music thumbnails (`=w60-h60`, `=s88`, `default.jpg`) into crisp,
     * high-resolution, properly framed images so artist portraits and album covers never look
     * blurry, pixelated, or letterboxed.
     */
    fun upgradeArtworkUrl(rawUrl: String, targetSizePx: Int = 544, portraitFocus: Boolean = false): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return ""
        val clean = if (trimmed.startsWith("//")) "https:$trimmed" else trimmed

        if (clean.contains("googleusercontent.com", ignoreCase = true) ||
            clean.contains("ggpht.com", ignoreCase = true)
        ) {
            val suffix = if (portraitFocus) {
                "=w$targetSizePx-h$targetSizePx-p-l90-rj"
            } else {
                "=w$targetSizePx-h$targetSizePx-l90-rj"
            }
            return when {
                googleSizeParamRegex.containsMatchIn(clean) ->
                    clean.replace(googleSizeParamRegex, suffix)
                googleSquareParamRegex.containsMatchIn(clean) ->
                    clean.replace(googleSquareParamRegex, "=s$targetSizePx-c-k-c0x00ffffff-no-rj")
                else -> clean
            }
        }

        if (clean.contains("i.ytimg.com/vi/", ignoreCase = true)) {
            return when {
                clean.contains("/default.jpg") -> clean.replace("/default.jpg", "/hqdefault.jpg")
                clean.contains("/mqdefault.jpg") -> clean.replace("/mqdefault.jpg", "/hqdefault.jpg")
                else -> clean
            }
        }

        return clean
    }

    private fun normalizeText(raw: String): String {
        val nfd = Normalizer.normalize(raw.trim(), Normalizer.Form.NFD)
        return nfd
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9\\s\\u3040-\\u30ff\\u4e00-\\u9fff\\uac00-\\ud7af]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun isNoiseVideo(title: String, artist: String, durationSec: Long, queryContext: String): Boolean {
        val low = "$title $artist".lowercase(Locale.US)
        val qLow = queryContext.lowercase(Locale.US)
        if (durationSec in 1L..25L || durationSec > 1_100L) return true
        return nonSongNoiseTerms.any { term -> low.contains(term) && !qLow.contains(term) }
    }

    /**
     * Unified parallel catalog search returning Official Songs (strictly first), Albums, Artists, and Music Videos.
     */
    suspend fun searchCatalog(
        query: String,
        filter: StreamSearchFilter = StreamSearchFilter.ALL
    ): StreamSearchBundle = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext StreamSearchBundle(query = "")

        coroutineScope {
            val tracksDeferred = if (filter == StreamSearchFilter.ALL || filter == StreamSearchFilter.TRACKS) {
                async { searchOfficialSongs(clean) }
            } else null

            val albumsDeferred = if (filter == StreamSearchFilter.ALL || filter == StreamSearchFilter.ALBUMS) {
                async { searchAlbums(clean) }
            } else null

            val artistsDeferred = if (filter == StreamSearchFilter.ALL || filter == StreamSearchFilter.ARTISTS) {
                async { searchArtists(clean) }
            } else null

            val videosDeferred = if (filter == StreamSearchFilter.ALL || filter == StreamSearchFilter.VIDEOS) {
                async { searchOfficialVideos(clean) }
            } else null

            val songs = tracksDeferred?.await().orEmpty()
            val videos = videosDeferred?.await().orEmpty()

            StreamSearchBundle(
                query = clean,
                tracks = songs,
                albums = albumsDeferred?.await().orEmpty(),
                artists = artistsDeferred?.await().orEmpty(),
                videos = videos
            )
        }
    }

    /**
     * Searches YouTube Music (WEB_REMIX) specifically for Official Songs (no random YouTube videos).
     */
    suspend fun searchOfficialSongs(query: String): List<YtMusicItem> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext emptyList()
        val key = clean.lowercase(Locale.US)
        songSearchCache[key]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS && cached.isNotEmpty()) {
                return@withContext cached
            }
        }

        val remixBody = postWebRemix(
            endpoint = "search",
            payload = JSONObject().apply {
                put("query", clean)
                put("params", PARAM_SONGS)
            }
        )

        val remixSongs = if (remixBody != null) {
            parseRemixSongs(remixBody, defaultArtist = "", defaultAlbum = "Official Audio")
        } else {
            emptyList()
        }

        val finalSongs = if (remixSongs.isNotEmpty()) {
            remixSongs
        } else {
            YouTubeMusicService.searchMusic(clean, videosOnly = false)
                .filter { !it.isVideo && !isNoiseVideo(it.title, it.artist, it.durationSec, clean) }
        }

        if (finalSongs.isNotEmpty()) {
            songSearchCache[key] = System.currentTimeMillis() to finalSongs
        }
        finalSongs
    }

    /**
     * Searches YouTube Music (WEB_REMIX) specifically for Official Music Videos.
     */
    suspend fun searchOfficialVideos(query: String): List<YtMusicItem> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext emptyList()

        val remixBody = postWebRemix(
            endpoint = "search",
            payload = JSONObject().apply {
                put("query", clean)
                put("params", PARAM_VIDEOS)
            }
        )

        val remixVids = if (remixBody != null) {
            parseRemixSongs(remixBody, defaultArtist = "", defaultAlbum = "Music Video")
                .map { it.copy(isVideo = true) }
        } else {
            emptyList()
        }

        if (remixVids.isNotEmpty()) {
            remixVids.take(16)
        } else {
            YouTubeMusicService.searchMusic(clean, videosOnly = true)
                .filter { it.videoId.length == 11 && !isNoiseVideo(it.title, it.artist, it.durationSec, clean) }
                .distinctBy { it.videoId }
                .take(16)
        }
    }

    /**
     * Searches YouTube Music (WEB_REMIX) for official Albums, with resilient fallback.
     */
    suspend fun searchAlbums(query: String): List<YtAlbumItem> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext emptyList()
        val key = clean.lowercase(Locale.US)
        albumSearchCache[key]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS && cached.isNotEmpty()) {
                return@withContext cached
            }
        }

        val remixBody = postWebRemix(
            endpoint = "search",
            payload = JSONObject().apply {
                put("query", clean)
                put("params", PARAM_ALBUMS)
            }
        )

        val parsed = if (remixBody != null) {
            parseRemixAlbums(remixBody)
        } else {
            emptyList()
        }

        val finalAlbums = if (parsed.isNotEmpty()) {
            parsed
        } else {
            val hits = searchOfficialSongs(clean)
            hits.groupBy { it.album.lowercase(Locale.US) }
                .values
                .mapNotNull { group ->
                    val lead = group.firstOrNull() ?: return@mapNotNull null
                    val albumName = lead.album.takeIf {
                        it.isNotBlank() &&
                            !it.equals("Official Audio", ignoreCase = true) &&
                            !it.equals("YouTube Music", ignoreCase = true)
                    } ?: lead.title
                    YtAlbumItem(
                        browseId = "search_album_${lead.artist.hashCode()}_${albumName.hashCode()}",
                        playlistId = "",
                        title = albumName,
                        artist = lead.artist,
                        year = "",
                        thumbnailUrl = upgradeArtworkUrl(lead.thumbnailUrl, 544),
                        trackCountHint = group.size
                    )
                }
                .take(12)
        }

        if (finalAlbums.isNotEmpty()) {
            albumSearchCache[key] = System.currentTimeMillis() to finalAlbums
        }
        finalAlbums
    }

    /**
     * Searches YouTube Music (WEB_REMIX) for official Artists with high-res portrait avatars.
     */
    suspend fun searchArtists(query: String): List<YtArtistItem> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext emptyList()
        val key = clean.lowercase(Locale.US)
        artistSearchCache[key]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS && cached.isNotEmpty()) {
                return@withContext cached
            }
        }

        val remixBody = postWebRemix(
            endpoint = "search",
            payload = JSONObject().apply {
                put("query", clean)
                put("params", PARAM_ARTISTS)
            }
        )

        val parsed = if (remixBody != null) {
            parseRemixArtists(remixBody)
        } else {
            emptyList()
        }

        val finalArtists = if (parsed.isNotEmpty()) {
            parsed
        } else {
            val hits = searchOfficialSongs(clean)
            hits.map { it.artist.trim() }
                .filter { it.isNotBlank() && !it.equals("YouTube Music", ignoreCase = true) }
                .distinctBy { it.lowercase(Locale.US) }
                .take(10)
                .map { artistName ->
                    val thumb = hits.firstOrNull { it.artist.equals(artistName, ignoreCase = true) }?.thumbnailUrl.orEmpty()
                    YtArtistItem(
                        browseId = "search_artist_${artistName.lowercase(Locale.US).hashCode()}",
                        name = artistName,
                        subscribersText = "Artist",
                        thumbnailUrl = upgradeArtworkUrl(thumb, 544, portraitFocus = true)
                    )
                }
        }

        if (finalArtists.isNotEmpty()) {
            artistSearchCache[key] = System.currentTimeMillis() to finalArtists
        }
        finalArtists
    }

    suspend fun resolveAlbumForTrack(track: YtMusicItem): YtAlbumItem = withContext(Dispatchers.IO) {
        val albumHint = track.album.takeIf {
            it.isNotBlank() &&
                !it.equals("Official Audio", ignoreCase = true) &&
                !it.equals("Music Video", ignoreCase = true) &&
                !it.equals("YouTube Music", ignoreCase = true) &&
                !it.equals("Up Next", ignoreCase = true)
        }
        val query = if (albumHint != null) "${track.artist} $albumHint" else "${track.artist} ${track.title}"
        val hits = searchAlbums(query)
        hits.firstOrNull { it.artist.contains(track.artist, ignoreCase = true) }
            ?: hits.firstOrNull()
            ?: YtAlbumItem(
                browseId = "search_album_${track.artist.hashCode()}_${track.title.hashCode()}",
                title = albumHint ?: track.title,
                artist = track.artist,
                thumbnailUrl = upgradeArtworkUrl(track.thumbnailUrl, 544)
            )
    }

    suspend fun resolveArtistForTrack(track: YtMusicItem): YtArtistItem = withContext(Dispatchers.IO) {
        val cleanArtist = track.artist.split("·", "•", ",", "feat.", "ft.").firstOrNull()?.trim()
            .orEmpty().ifBlank { track.artist }
        val hits = searchArtists(cleanArtist)
        hits.firstOrNull { it.name.equals(cleanArtist, ignoreCase = true) }
            ?: hits.firstOrNull()
            ?: YtArtistItem(
                browseId = "search_artist_${cleanArtist.lowercase(Locale.US).hashCode()}",
                name = cleanArtist,
                subscribersText = "Artist",
                thumbnailUrl = upgradeArtworkUrl(track.thumbnailUrl, 544, portraitFocus = true)
            )
    }

    /**
     * Loads official tracks, release metadata, and matching Music Videos inside an Album.
     */
    suspend fun fetchAlbumDetails(album: YtAlbumItem): YtAlbumDetails = withContext(Dispatchers.IO) {
        val cacheKey = "${album.browseId}|${album.playlistId}|${album.title}|${album.artist}"
        albumDetailCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS && cached.tracks.isNotEmpty()) {
                return@withContext cached
            }
        }

        coroutineScope {
            val browseDef = async {
                if (album.browseId.startsWith("MPREb_") || album.browseId.startsWith("VL")) {
                    val body = postWebRemix("browse", JSONObject().put("browseId", album.browseId))
                    if (body != null) parseRemixAlbumPage(body, album) else null
                } else null
            }

            val videosDef = async {
                searchOfficialVideos("${album.artist} ${album.title}")
                    .filter { v ->
                        val normArt = normalizeText(album.artist)
                        normArt.isBlank() ||
                            normalizeText(v.artist).contains(normArt) ||
                            normalizeText(v.title).contains(normArt) ||
                            normalizeText(v.title).contains(normalizeText(album.title))
                    }
                    .take(8)
            }

            val browseParsed = browseDef.await()
            val tracks = when {
                browseParsed != null && browseParsed.tracks.isNotEmpty() -> browseParsed.tracks
                album.playlistId.isNotBlank() -> YouTubeMusicService.fetchYouTubePlaylistItems(album.playlistId).second
                else -> searchOfficialSongs("${album.artist} ${album.title}")
                    .filter { !it.isVideo }
                    .take(18)
            }

            val resolvedAlbum = (browseParsed?.album ?: album).copy(
                thumbnailUrl = upgradeArtworkUrl((browseParsed?.album?.thumbnailUrl ?: album.thumbnailUrl), 600),
                trackCountHint = tracks.size
            )

            val details = YtAlbumDetails(
                album = resolvedAlbum,
                tracks = tracks,
                musicVideos = videosDef.await(),
                description = browseParsed?.description.orEmpty()
            )
            if (tracks.isNotEmpty()) {
                albumDetailCache[cacheKey] = System.currentTimeMillis() to details
            }
            details
        }
    }

    /**
     * Loads the REAL YouTube Music Artist Page (`UC...` browseId):
     * - Official Artist Portrait & Banner (HD upgraded, never stretched video frames)
     * - Official Top Songs shelf (never random YouTube videos!)
     * - Official Albums & Singles/EPs discography
     * - Official Music Videos & Related Artists ("Fans Might Also Like")
     */
    suspend fun fetchArtistDetails(artist: YtArtistItem): YtArtistDetails = withContext(Dispatchers.IO) {
        val cacheKey = "${artist.browseId}|${artist.name.lowercase(Locale.US)}"
        artistDetailCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS &&
                (cached.topTracks.isNotEmpty() || cached.albums.isNotEmpty())
            ) {
                return@withContext cached
            }
        }

        // Resolve real UC... channel browseId if caller passed a synthetic search_artist_ id
        val resolvedBrowseId = if (artist.browseId.startsWith("UC")) {
            artist.browseId
        } else {
            searchArtists(artist.name)
                .firstOrNull { it.browseId.startsWith("UC") && normalizeText(it.name) == normalizeText(artist.name) }
                ?.browseId
                ?: searchArtists(artist.name).firstOrNull { it.browseId.startsWith("UC") }?.browseId
                ?: artist.browseId
        }

        // 1. Fetch official YouTube Music Artist Page via WEB_REMIX /browse
        val browseParsed = if (resolvedBrowseId.startsWith("UC")) {
            val body = postWebRemix("browse", JSONObject().put("browseId", resolvedBrowseId))
            if (body != null) parseRemixArtistPage(body, artist.copy(browseId = resolvedBrowseId)) else null
        } else null

        // 2. Fill any missing sections using strict, artist-verified YouTube Music searches
        val normArtist = normalizeText(browseParsed?.artist?.name ?: artist.name)

        fun matchesArtistStrictly(item: YtMusicItem): Boolean {
            if (isNoiseVideo(item.title, item.artist, item.durationSec, artist.name)) return false
            if (normArtist.isBlank()) return true
            val na = normalizeText(item.artist)
            val nt = normalizeText(item.title)
            val artistTokens = normArtist.split(' ').filter { it.length >= 2 }
            return na.contains(normArtist) ||
                normArtist.contains(na) && na.length >= 3 ||
                nt.contains(normArtist) ||
                (artistTokens.isNotEmpty() && artistTokens.all { tok -> na.contains(tok) })
        }

        val finalDetails = coroutineScope {
            val fallbackSongsDef = if (browseParsed == null || browseParsed.topTracks.size < 4) {
                async {
                    searchOfficialSongs(artist.name)
                        .filter { matchesArtistStrictly(it) }
                        .distinctBy { it.videoId }
                        .take(15)
                }
            } else null

            val fallbackAlbumsDef = if (browseParsed == null || browseParsed.albums.isEmpty()) {
                async {
                    searchAlbums(artist.name)
                        .filter { alb ->
                            val na = normalizeText(alb.artist)
                            normArtist.isBlank() || na.contains(normArtist) || normArtist.contains(na)
                        }
                        .distinctBy { normalizeText(it.title) }
                        .take(16)
                }
            } else null

            val fallbackVideosDef = if (browseParsed == null || browseParsed.musicVideos.isEmpty()) {
                async {
                    searchOfficialVideos(artist.name)
                        .filter { matchesArtistStrictly(it) }
                        .distinctBy { it.videoId }
                        .take(12)
                }
            } else null

            val mergedTracks = (browseParsed?.topTracks.orEmpty() + fallbackSongsDef?.await().orEmpty())
                .distinctBy { it.videoId }
                .take(18)

            val mergedAlbums = (browseParsed?.albums.orEmpty() + fallbackAlbumsDef?.await().orEmpty())
                .distinctBy { normalizeText(it.title) }
                .take(18)

            val mergedVideos = (browseParsed?.musicVideos.orEmpty() + fallbackVideosDef?.await().orEmpty())
                .distinctBy { it.videoId }
                .take(12)

            val bestAvatar = upgradeArtworkUrl(
                browseParsed?.artist?.thumbnailUrl?.takeIf { it.isNotBlank() }
                    ?: artist.thumbnailUrl.takeIf { it.isNotBlank() }
                    ?: mergedAlbums.firstOrNull()?.thumbnailUrl.orEmpty(),
                targetSizePx = 544,
                portraitFocus = true
            )

            val bestBanner = upgradeArtworkUrl(
                browseParsed?.bannerUrl?.takeIf { it.isNotBlank() } ?: bestAvatar,
                targetSizePx = 1080,
                portraitFocus = true
            )

            val finalArtist = (browseParsed?.artist ?: artist).copy(
                browseId = resolvedBrowseId,
                thumbnailUrl = bestAvatar
            )

            YtArtistDetails(
                artist = finalArtist,
                topTracks = mergedTracks,
                albums = mergedAlbums,
                musicVideos = mergedVideos,
                singles = browseParsed?.singles.orEmpty(),
                relatedArtists = browseParsed?.relatedArtists.orEmpty(),
                bannerUrl = bestBanner,
                description = browseParsed?.description.orEmpty()
            )
        }

        if (finalDetails.topTracks.isNotEmpty() || finalDetails.albums.isNotEmpty()) {
            artistDetailCache[cacheKey] = System.currentTimeMillis() to finalDetails
        }
        finalDetails
    }

    private fun postWebRemix(endpoint: String, payload: JSONObject): String? = runCatching {
        payload.put(
            "context",
            JSONObject().put(
                "client",
                JSONObject()
                    .put("clientName", "WEB_REMIX")
                    .put("clientVersion", "1.20261101.01.00")
                    .put("hl", "en")
                    .put("gl", "US")
            )
        )
        val req = Request.Builder()
            .url("https://music.youtube.com/youtubei/v1/$endpoint?prettyPrint=false")
            .header("User-Agent", WEB_REMIX_UA)
            .header("Accept", "application/json")
            .header("Origin", "https://music.youtube.com")
            .header("Referer", "https://music.youtube.com/")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (resp.isSuccessful) resp.body?.string() else null
        }
    }.getOrNull()

    // =========================================================================
    // WEB_REMIX PARSERS (SONGS, ALBUMS, ARTISTS, ARTIST PAGE, ALBUM PAGE)
    // =========================================================================

    private fun parseRemixSongs(
        body: String,
        defaultArtist: String,
        defaultAlbum: String
    ): List<YtMusicItem> = runCatching {
        val root = JSONObject(body)
        val out = mutableListOf<YtMusicItem>()
        val seen = mutableSetOf<String>()
        collectRemixSongRenderers(root, defaultArtist, defaultAlbum, out, seen)
        out.take(20)
    }.getOrDefault(emptyList())

    private fun collectRemixSongRenderers(
        node: Any?,
        defaultArtist: String,
        defaultAlbum: String,
        out: MutableList<YtMusicItem>,
        seen: MutableSet<String>
    ) {
        if (out.size >= 24 || node == null) return
        when (node) {
            is JSONObject -> {
                val item = node.optJSONObject("musicResponsiveListItemRenderer")
                if (item != null) {
                    parseResponsiveSongItem(item, defaultArtist, defaultAlbum)?.let { parsed ->
                        if (seen.add(parsed.videoId)) out.add(parsed)
                    }
                    return
                }
                val keys = node.keys()
                while (keys.hasNext() && out.size < 24) {
                    collectRemixSongRenderers(node.opt(keys.next()), defaultArtist, defaultAlbum, out, seen)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    if (out.size >= 24) break
                    collectRemixSongRenderers(node.opt(i), defaultArtist, defaultAlbum, out, seen)
                }
            }
        }
    }

    private fun parseResponsiveSongItem(
        item: JSONObject,
        defaultArtist: String,
        defaultAlbum: String
    ): YtMusicItem? {
        val vid = item.optJSONObject("playlistItemData")?.optString("videoId").orEmpty()
            .ifBlank {
                item.optJSONObject("overlay")
                    ?.optJSONObject("musicItemThumbnailOverlayRenderer")
                    ?.optJSONObject("content")
                    ?.optJSONObject("musicPlayButtonRenderer")
                    ?.optJSONObject("playNavigationEndpoint")
                    ?.optJSONObject("watchEndpoint")
                    ?.optString("videoId").orEmpty()
            }
        if (vid.length != 11) return null

        val cols = item.optJSONArray("flexColumns")
        val rawTitle = extractFlexColText(cols, 0).trim()
        if (rawTitle.isBlank()) return null

        val col1Runs = extractFlexColParts(cols, 1)
        val col2Text = extractFlexColText(cols, 2).trim()

        var artist = ""
        var album = ""
        var durSec = 0L
        var views = ""

        for (part in col1Runs) {
            val cleanPart = part.trim()
            if (cleanPart.isBlank() || cleanPart == "•" || cleanPart == "·") continue
            when {
                cleanPart.equals("Song", ignoreCase = true) || cleanPart.equals("Video", ignoreCase = true) -> Unit
                cleanPart.matches(Regex("^\\d{1,2}:\\d{2}(:\\d{2})?$")) -> durSec = parseClockToSec(cleanPart)
                cleanPart.contains("plays", ignoreCase = true) || cleanPart.contains("views", ignoreCase = true) -> views = cleanPart
                artist.isBlank() -> artist = cleanPart
                album.isBlank() -> album = cleanPart
            }
        }

        if (album.isBlank() && col2Text.isNotBlank() &&
            !col2Text.contains("plays", ignoreCase = true) &&
            !col2Text.contains("views", ignoreCase = true)
        ) {
            album = col2Text
        }
        if (durSec <= 0L) {
            val fixedDur = extractFixedColText(item.optJSONArray("fixedColumns"), 0)
            if (fixedDur.isNotBlank()) durSec = parseClockToSec(fixedDur)
        }

        val (cTitle, cArtist) = YouTubeMusicService.cleanTrackMetadata(
            rawTitle,
            artist.ifBlank { defaultArtist.ifBlank { "YouTube Music" } }
        )
        val thumb = upgradeArtworkUrl(
            extractRemixThumb(item).ifBlank { "https://i.ytimg.com/vi/$vid/hqdefault.jpg" },
            targetSizePx = 544
        )
        return YtMusicItem(
            videoId = vid,
            title = cTitle,
            artist = cArtist,
            album = album.ifBlank { defaultAlbum },
            durationSec = durSec.takeIf { it > 0L } ?: 200L,
            thumbnailUrl = thumb,
            viewsText = views,
            isVideo = defaultAlbum.equals("Music Video", ignoreCase = true)
        )
    }

    private fun parseRemixArtistPage(body: String, fallbackArtist: YtArtistItem): YtArtistDetails? = runCatching {
        val root = JSONObject(body)

        // 1. Parse official header (name, subscribers, HD portrait/banner, bio)
        val header = root.optJSONObject("header")
        val immersiveHeader = header?.optJSONObject("musicImmersiveHeaderRenderer")
            ?: header?.optJSONObject("musicVisualHeaderRenderer")
            ?: header?.optJSONObject("musicHeaderRenderer")

        val officialName = extractRunsText(immersiveHeader?.optJSONObject("title")).trim()
            .ifBlank { fallbackArtist.name }
        val description = extractRunsText(immersiveHeader?.optJSONObject("description")).trim()
        val subsText = extractRunsText(
            immersiveHeader?.optJSONObject("subscriptionButton")
                ?.optJSONObject("subscribeButtonRenderer")
                ?.optJSONObject("subscriberCountText")
        ).trim().ifBlank { fallbackArtist.subscribersText }

        val rawHeaderThumb = extractBestThumbFromArray(
            immersiveHeader?.optJSONObject("thumbnail")
                ?.optJSONObject("musicThumbnailRenderer")
                ?.optJSONObject("thumbnail")
                ?.optJSONArray("thumbnails")
        ).ifBlank {
            extractBestThumbFromArray(
                immersiveHeader?.optJSONObject("foregroundThumbnail")
                    ?.optJSONObject("musicThumbnailRenderer")
                    ?.optJSONObject("thumbnail")
                    ?.optJSONArray("thumbnails")
            )
        }

        val avatarUrl = upgradeArtworkUrl(
            rawHeaderThumb.ifBlank { fallbackArtist.thumbnailUrl },
            targetSizePx = 544,
            portraitFocus = true
        )
        val bannerUrl = upgradeArtworkUrl(
            rawHeaderThumb.ifBlank { fallbackArtist.thumbnailUrl },
            targetSizePx = 1080,
            portraitFocus = true
        )

        // 2. Parse shelves inside singleColumnBrowseResultsRenderer
        val topTracks = mutableListOf<YtMusicItem>()
        val albums = mutableListOf<YtAlbumItem>()
        val singles = mutableListOf<YtAlbumItem>()
        val videos = mutableListOf<YtMusicItem>()
        val relatedArtists = mutableListOf<YtArtistItem>()

        val seenSongs = mutableSetOf<String>()
        val seenAlbums = mutableSetOf<String>()
        val seenVideos = mutableSetOf<String>()
        val seenArtists = mutableSetOf<String>()

        fun walkShelves(node: Any?) {
            if (node == null) return
            when (node) {
                is JSONObject -> {
                    val songShelf = node.optJSONObject("musicShelfRenderer")
                    if (songShelf != null) {
                        val contents = songShelf.optJSONArray("contents")
                        if (contents != null) {
                            for (i in 0 until contents.length()) {
                                val r = contents.optJSONObject(i)?.optJSONObject("musicResponsiveListItemRenderer") ?: continue
                                parseResponsiveSongItem(r, defaultArtist = officialName, defaultAlbum = "Top Song")?.let { song ->
                                    if (seenSongs.add(song.videoId)) topTracks.add(song)
                                }
                            }
                        }
                    }

                    val carousel = node.optJSONObject("musicCarouselShelfRenderer")
                    if (carousel != null) {
                        val shelfTitle = extractRunsText(
                            carousel.optJSONObject("header")
                                ?.optJSONObject("musicCarouselShelfBasicHeaderRenderer")
                                ?.optJSONObject("title")
                        ).lowercase(Locale.US)

                        val contents = carousel.optJSONArray("contents")
                        if (contents != null) {
                            for (i in 0 until contents.length()) {
                                val twoRow = contents.optJSONObject(i)?.optJSONObject("musicTwoRowItemRenderer") ?: continue
                                val title = extractRunsText(twoRow.optJSONObject("title")).trim()
                                val subtitle = extractRunsText(twoRow.optJSONObject("subtitle")).trim()
                                val nav = twoRow.optJSONObject("navigationEndpoint")
                                val browseId = nav?.optJSONObject("browseEndpoint")?.optString("browseId").orEmpty()
                                val videoId = nav?.optJSONObject("watchEndpoint")?.optString("videoId").orEmpty()
                                val thumb = extractBestThumbFromArray(
                                    twoRow.optJSONObject("thumbnailRenderer")
                                        ?.optJSONObject("musicThumbnailRenderer")
                                        ?.optJSONObject("thumbnail")
                                        ?.optJSONArray("thumbnails")
                                )

                                when {
                                    browseId.startsWith("MPREb_") && title.isNotBlank() && seenAlbums.add(browseId) -> {
                                        val year = Regex("""\b(19|20)\d{2}\b""").find(subtitle)?.value.orEmpty()
                                        val albumObj = YtAlbumItem(
                                            browseId = browseId,
                                            title = title,
                                            artist = officialName,
                                            year = year,
                                            thumbnailUrl = upgradeArtworkUrl(thumb, 544)
                                        )
                                        if (shelfTitle.contains("single") || subtitle.contains("Single", ignoreCase = true)) {
                                            singles.add(albumObj)
                                        } else {
                                            albums.add(albumObj)
                                        }
                                    }
                                    videoId.length == 11 && title.isNotBlank() && seenVideos.add(videoId) -> {
                                        val (cTitle, cArtist) = YouTubeMusicService.cleanTrackMetadata(title, officialName)
                                        videos.add(
                                            YtMusicItem(
                                                videoId = videoId,
                                                title = cTitle,
                                                artist = cArtist,
                                                album = "Music Video",
                                                durationSec = 210L,
                                                thumbnailUrl = upgradeArtworkUrl(thumb.ifBlank { "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" }, 544),
                                                viewsText = subtitle,
                                                isVideo = true
                                            )
                                        )
                                    }
                                    browseId.startsWith("UC") && title.isNotBlank() && seenArtists.add(browseId) -> {
                                        relatedArtists.add(
                                            YtArtistItem(
                                                browseId = browseId,
                                                name = title,
                                                subscribersText = subtitle.ifBlank { "Artist" },
                                                thumbnailUrl = upgradeArtworkUrl(thumb, 400, portraitFocus = true)
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val keys = node.keys()
                    while (keys.hasNext()) walkShelves(node.opt(keys.next()))
                }
                is JSONArray -> {
                    for (i in 0 until node.length()) walkShelves(node.opt(i))
                }
            }
        }

        walkShelves(root.optJSONObject("contents"))

        YtArtistDetails(
            artist = fallbackArtist.copy(
                name = officialName,
                subscribersText = subsText.ifBlank { "Official Artist" },
                thumbnailUrl = avatarUrl
            ),
            topTracks = topTracks,
            albums = albums,
            musicVideos = videos,
            singles = singles,
            relatedArtists = relatedArtists.take(10),
            bannerUrl = bannerUrl,
            description = description
        )
    }.getOrNull()

    private fun parseRemixAlbumPage(body: String, fallbackAlbum: YtAlbumItem): YtAlbumDetails? = runCatching {
        val root = JSONObject(body)
        val header = root.optJSONObject("header")
            ?.optJSONObject("musicDetailHeaderRenderer")
            ?: root.optJSONObject("contents")
                ?.optJSONObject("twoColumnBrowseResultsRenderer")
                ?.optJSONArray("tabs")
                ?.optJSONObject(0)
                ?.optJSONObject("tabRenderer")
                ?.optJSONObject("content")
                ?.optJSONObject("sectionListRenderer")
                ?.optJSONArray("contents")
                ?.optJSONObject(0)
                ?.optJSONObject("musicResponsiveHeaderRenderer")

        val headerTitle = extractRunsText(header?.optJSONObject("title")).trim().ifBlank { fallbackAlbum.title }
        val headerDesc = extractRunsText(header?.optJSONObject("description")).trim()
        val headerThumb = extractBestThumbFromArray(
            header?.optJSONObject("thumbnail")
                ?.optJSONObject("croppedSquareThumbnailRenderer")
                ?.optJSONObject("thumbnail")
                ?.optJSONArray("thumbnails")
        ).ifBlank {
            extractBestThumbFromArray(
                header?.optJSONObject("thumbnail")
                    ?.optJSONObject("musicThumbnailRenderer")
                    ?.optJSONObject("thumbnail")
                    ?.optJSONArray("thumbnails")
            )
        }

        val updatedAlbum = fallbackAlbum.copy(
            title = headerTitle,
            thumbnailUrl = upgradeArtworkUrl(headerThumb.ifBlank { fallbackAlbum.thumbnailUrl }, 600)
        )
        val tracks = parseRemixAlbumTracks(body, updatedAlbum)
        YtAlbumDetails(
            album = updatedAlbum.copy(trackCountHint = tracks.size),
            tracks = tracks,
            musicVideos = emptyList(),
            description = headerDesc
        )
    }.getOrNull()

    private fun parseRemixAlbums(body: String): List<YtAlbumItem> = runCatching {
        val root = JSONObject(body)
        val out = mutableListOf<YtAlbumItem>()
        val seen = mutableSetOf<String>()
        collectRemixAlbumRenderers(root, out, seen)
        out.take(16)
    }.getOrDefault(emptyList())

    private fun parseRemixArtists(body: String): List<YtArtistItem> = runCatching {
        val root = JSONObject(body)
        val out = mutableListOf<YtArtistItem>()
        val seen = mutableSetOf<String>()
        collectRemixArtistRenderers(root, out, seen)
        out.take(14)
    }.getOrDefault(emptyList())

    private fun collectRemixAlbumRenderers(
        node: Any?,
        out: MutableList<YtAlbumItem>,
        seen: MutableSet<String>
    ) {
        if (out.size >= 16 || node == null) return
        when (node) {
            is JSONObject -> {
                val item = node.optJSONObject("musicResponsiveListItemRenderer")
                if (item != null) {
                    val nav = item.optJSONObject("navigationEndpoint")?.optJSONObject("browseEndpoint")
                    val browseId = nav?.optString("browseId").orEmpty()
                    if (browseId.startsWith("MPREb_") && seen.add(browseId)) {
                        val cols = item.optJSONArray("flexColumns")
                        val title = extractFlexColText(cols, 0).trim()
                        val subtitle = extractFlexColText(cols, 1).trim()
                        val subParts = subtitle.split("•", "·").map { it.trim() }.filter { it.isNotBlank() }
                        val year = subParts.lastOrNull { it.matches(Regex("^\\d{4}$")) }.orEmpty()
                        val artist = subParts.firstOrNull {
                            !it.equals("Album", ignoreCase = true) &&
                                !it.equals("EP", ignoreCase = true) &&
                                !it.equals("Single", ignoreCase = true) &&
                                it != year
                        }.orEmpty().ifBlank { "Various Artists" }
                        val thumb = upgradeArtworkUrl(extractRemixThumb(item), 544)
                        if (title.isNotBlank()) {
                            out.add(
                                YtAlbumItem(
                                    browseId = browseId,
                                    title = title,
                                    artist = artist,
                                    year = year,
                                    thumbnailUrl = thumb
                                )
                            )
                        }
                    }
                    return
                }
                val keys = node.keys()
                while (keys.hasNext() && out.size < 16) {
                    collectRemixAlbumRenderers(node.opt(keys.next()), out, seen)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    if (out.size >= 16) break
                    collectRemixAlbumRenderers(node.opt(i), out, seen)
                }
            }
        }
    }

    private fun collectRemixArtistRenderers(
        node: Any?,
        out: MutableList<YtArtistItem>,
        seen: MutableSet<String>
    ) {
        if (out.size >= 14 || node == null) return
        when (node) {
            is JSONObject -> {
                val item = node.optJSONObject("musicResponsiveListItemRenderer")
                if (item != null) {
                    val nav = item.optJSONObject("navigationEndpoint")?.optJSONObject("browseEndpoint")
                    val browseId = nav?.optString("browseId").orEmpty()
                    if (browseId.startsWith("UC") && seen.add(browseId)) {
                        val cols = item.optJSONArray("flexColumns")
                        val name = extractFlexColText(cols, 0).trim()
                        val subtitle = extractFlexColText(cols, 1).trim()
                        val thumb = upgradeArtworkUrl(extractRemixThumb(item), 544, portraitFocus = true)
                        if (name.isNotBlank()) {
                            out.add(
                                YtArtistItem(
                                    browseId = browseId,
                                    name = name,
                                    subscribersText = subtitle.ifBlank { "Artist" },
                                    thumbnailUrl = thumb
                                )
                            )
                        }
                    }
                    return
                }
                val keys = node.keys()
                while (keys.hasNext() && out.size < 14) {
                    collectRemixArtistRenderers(node.opt(keys.next()), out, seen)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    if (out.size >= 14) break
                    collectRemixArtistRenderers(node.opt(i), out, seen)
                }
            }
        }
    }

    private fun parseRemixAlbumTracks(body: String, album: YtAlbumItem): List<YtMusicItem> = runCatching {
        val root = JSONObject(body)
        val out = mutableListOf<YtMusicItem>()
        val seen = mutableSetOf<String>()
        collectAlbumTrackRenderers(root, album, out, seen)
        out
    }.getOrDefault(emptyList())

    private fun collectAlbumTrackRenderers(
        node: Any?,
        album: YtAlbumItem,
        out: MutableList<YtMusicItem>,
        seen: MutableSet<String>
    ) {
        if (out.size >= 40 || node == null) return
        when (node) {
            is JSONObject -> {
                val item = node.optJSONObject("musicResponsiveListItemRenderer")
                if (item != null) {
                    val vid = item.optJSONObject("playlistItemData")?.optString("videoId").orEmpty()
                    if (vid.length == 11 && seen.add(vid)) {
                        val cols = item.optJSONArray("flexColumns")
                        val rawTitle = extractFlexColText(cols, 0).trim()
                        val rawArtist = extractFlexColText(cols, 1).trim().ifBlank { album.artist }
                        val (cTitle, cArtist) = YouTubeMusicService.cleanTrackMetadata(rawTitle, rawArtist)
                        val durText = extractFixedColText(item.optJSONArray("fixedColumns"), 0)
                        val durSec = parseClockToSec(durText)
                        val thumb = upgradeArtworkUrl(
                            extractRemixThumb(item).ifBlank {
                                album.thumbnailUrl.ifBlank { "https://i.ytimg.com/vi/$vid/hqdefault.jpg" }
                            },
                            targetSizePx = 544
                        )
                        if (cTitle.isNotBlank()) {
                            out.add(
                                YtMusicItem(
                                    videoId = vid,
                                    title = cTitle,
                                    artist = cArtist,
                                    album = album.title,
                                    durationSec = durSec,
                                    thumbnailUrl = thumb,
                                    viewsText = album.year,
                                    isVideo = false
                                )
                            )
                        }
                    }
                    return
                }
                val keys = node.keys()
                while (keys.hasNext() && out.size < 40) {
                    collectAlbumTrackRenderers(node.opt(keys.next()), album, out, seen)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    if (out.size >= 40) break
                    collectAlbumTrackRenderers(node.opt(i), album, out, seen)
                }
            }
        }
    }

    private fun extractRunsText(obj: JSONObject?): String {
        if (obj == null) return ""
        val simple = obj.optString("simpleText")
        if (simple.isNotBlank()) return simple
        val runs = obj.optJSONArray("runs") ?: return ""
        return buildString {
            for (i in 0 until runs.length()) {
                append(runs.optJSONObject(i)?.optString("text").orEmpty())
            }
        }
    }

    private fun extractFlexColText(cols: JSONArray?, index: Int): String {
        val runs = cols?.optJSONObject(index)
            ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
            ?.optJSONObject("text")
            ?.optJSONArray("runs") ?: return ""
        return buildString {
            for (i in 0 until runs.length()) {
                append(runs.optJSONObject(i)?.optString("text").orEmpty())
            }
        }
    }

    private fun extractFlexColParts(cols: JSONArray?, index: Int): List<String> {
        val runs = cols?.optJSONObject(index)
            ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
            ?.optJSONObject("text")
            ?.optJSONArray("runs") ?: return emptyList()
        return buildList {
            for (i in 0 until runs.length()) {
                val t = runs.optJSONObject(i)?.optString("text").orEmpty()
                if (t.isNotBlank()) add(t)
            }
        }
    }

    private fun extractFixedColText(cols: JSONArray?, index: Int): String {
        val runs = cols?.optJSONObject(index)
            ?.optJSONObject("musicResponsiveListItemFixedColumnRenderer")
            ?.optJSONObject("text")
            ?.optJSONArray("runs") ?: return ""
        return buildString {
            for (i in 0 until runs.length()) {
                append(runs.optJSONObject(i)?.optString("text").orEmpty())
            }
        }
    }

    private fun extractBestThumbFromArray(arr: JSONArray?): String {
        if (arr == null) return ""
        var best = ""
        var bestW = -1
        for (i in 0 until arr.length()) {
            val t = arr.optJSONObject(i) ?: continue
            val u = t.optString("url")
            val w = t.optInt("width", 0)
            if (u.startsWith("http") && w >= bestW) {
                bestW = w
                best = u
            }
        }
        return best
    }

    private fun extractRemixThumb(item: JSONObject): String =
        extractBestThumbFromArray(
            item.optJSONObject("thumbnail")
                ?.optJSONObject("musicThumbnailRenderer")
                ?.optJSONObject("thumbnail")
                ?.optJSONArray("thumbnails")
        )

    private fun parseClockToSec(text: String): Long {
        val parts = text.trim().split(":").mapNotNull { it.toLongOrNull() }
        return when (parts.size) {
            2 -> parts[0] * 60L + parts[1]
            3 -> parts[0] * 3600L + parts[1] * 60L + parts[2]
            else -> 200L
        }
    }
}

private fun formatCatalogDuration(sec: Long): String {
    if (sec <= 0L) return ""
    val m = sec / 60L
    val s = sec % 60L
    return String.format(Locale.US, "%d:%02d", m, s)
}

/**
 * Neo-Brutalist Long-Press Action Sheet for any online track.
 */
@Composable
fun StreamTrackLongPressSheet(
    track: YtMusicItem,
    onDismiss: () -> Unit,
    onPlayTrack: (YtMusicItem) -> Unit,
    onQueueNext: ((YtMusicItem) -> Unit)? = null,
    onGoToAlbum: (YtMusicItem) -> Unit,
    onGoToArtist: (YtMusicItem) -> Unit,
    onWatchVideo: ((YtMusicItem) -> Unit)? = null
) {
    val tokens = LocalOrngTokens.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB8000000))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                .background(tokens.palette.surface)
                .border(2.6.dp, tokens.palette.ink, RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                .clickable(enabled = false) {}
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AsyncImage(
                    model = YouTubeCatalogService.upgradeArtworkUrl(track.thumbnailUrl, 320),
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(2.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = tokens.palette.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${track.artist} · ${track.album}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                        color = tokens.palette.inkMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(tokens.palette.surface2)
                        .border(1.8.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.palette.ink, modifier = Modifier.size(18.dp))
                }
            }

            Spacer(Modifier.height(2.dp))

            CatalogActionRow(
                icon = Icons.Rounded.PlayArrow,
                label = "PLAY NOW",
                accent = Color(0xFFCCFF00),
                onClick = { onDismiss(); onPlayTrack(track) }
            )
            if (onQueueNext != null) {
                CatalogActionRow(
                    icon = Icons.Rounded.QueueMusic,
                    label = "PLAY NEXT IN QUEUE",
                    accent = Color(0xFF7CD4FF),
                    onClick = { onDismiss(); onQueueNext(track) }
                )
            }
            CatalogActionRow(
                icon = Icons.Rounded.Album,
                label = "GO TO ALBUM",
                accent = Color(0xFFFFD84D),
                onClick = { onDismiss(); onGoToAlbum(track) }
            )
            CatalogActionRow(
                icon = Icons.Rounded.Person,
                label = "GO TO ARTIST (${track.artist.uppercase(Locale.US)})",
                accent = Color(0xFFFF9DE2),
                onClick = { onDismiss(); onGoToArtist(track) }
            )
            if (onWatchVideo != null) {
                CatalogActionRow(
                    icon = Icons.Rounded.OndemandVideo,
                    label = "WATCH MUSIC VIDEO",
                    accent = Color(0xFFC7B8FF),
                    onClick = { onDismiss(); onWatchVideo(track) }
                )
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun CatalogActionRow(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(accent)
            .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(20.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black
            ),
            color = Color(0xFF111111),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(1f).catalogMarquee()
        )
    }
}

/**
 * Full-bleed Neo-Brutalist Album Detail Screen with full bottom clearance above Now Playing bar.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StreamAlbumDetailScreen(
    album: YtAlbumItem,
    onBack: () -> Unit,
    onPlayTrack: (track: YtMusicItem, queue: List<YtMusicItem>) -> Unit,
    onPlayVideo: (YtMusicItem) -> Unit,
    onOpenArtist: (YtArtistItem) -> Unit,
    onLongPressTrack: (YtMusicItem) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var details by remember(album.browseId, album.title) { mutableStateOf<YtAlbumDetails?>(null) }
    var loading by remember(album.browseId, album.title) { mutableStateOf(true) }

    LaunchedEffect(album.browseId, album.title) {
        loading = true
        details = YouTubeCatalogService.fetchAlbumDetails(album)
        loading = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.palette.surface)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFCCFF00))
                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color(0xFF111111))
            }
            Text(
                text = "ALBUM",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black
                ),
                color = tokens.palette.ink
            )
        }

        if (loading && details == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFFCCFF00))
            }
            return@Column
        }

        val data = details
        val resolvedAlbum = data?.album ?: album
        val tracks = data?.tracks.orEmpty()
        val videos = data?.musicVideos.orEmpty()
        val albumCover = YouTubeCatalogService.upgradeArtworkUrl(resolvedAlbum.thumbnailUrl, 600)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 10.dp,
                bottom = navBarBottom + 220.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(120.dp).padding(end = 4.dp, bottom = 4.dp)) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = 4.dp, y = 4.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(tokens.palette.ink)
                        )
                        AsyncImage(
                            model = albumCover,
                            contentDescription = resolvedAlbum.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF14151C))
                                .border(2.4.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = resolvedAlbum.title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = tokens.palette.ink,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = resolvedAlbum.artist,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black),
                            color = Color(0xFF7CD4FF),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable {
                                onOpenArtist(
                                    YtArtistItem(
                                        browseId = "search_artist_${resolvedAlbum.artist.lowercase(Locale.US).hashCode()}",
                                        name = resolvedAlbum.artist,
                                        thumbnailUrl = albumCover
                                    )
                                )
                            }
                        )
                        Text(
                            text = buildString {
                                if (resolvedAlbum.year.isNotBlank()) append("${resolvedAlbum.year} · ")
                                append("${tracks.size} TRACKS")
                                if (videos.isNotEmpty()) append(" · ${videos.size} VIDEOS")
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                            color = tokens.palette.inkMuted
                        )
                    }
                }
            }

            if (tracks.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFCCFF00))
                                .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                .clickable { onPlayTrack(tracks.first(), tracks) }
                                .padding(vertical = 11.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF111111))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "PLAY ALL",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color(0xFF111111)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFFFD84D))
                                .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                .clickable {
                                    val shuffled = tracks.shuffled()
                                    onPlayTrack(shuffled.first(), shuffled)
                                }
                                .padding(vertical = 11.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = Color(0xFF111111))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "SHUFFLE",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color(0xFF111111)
                            )
                        }
                    }
                }

                itemsIndexed(tracks, key = { idx, t -> "alb_tr_${idx}_${t.videoId}" }) { idx, track ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.palette.surface2)
                            .border(1.8.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
                            .combinedClickable(
                                onClick = { onPlayTrack(track, tracks) },
                                onLongClick = { onLongPressTrack(track) }
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = String.format(Locale.US, "%02d", idx + 1),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = tokens.palette.inkMuted
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black),
                                color = tokens.palette.ink,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = track.artist,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                color = tokens.palette.inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = formatCatalogDuration(track.durationSec),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                            color = tokens.palette.inkMuted
                        )
                        Icon(
                            Icons.Rounded.MoreVert,
                            contentDescription = "Options",
                            tint = tokens.palette.ink,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable { onLongPressTrack(track) }
                        )
                    }
                }
            }

            if (videos.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "MUSIC VIDEOS (${videos.size})",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = tokens.palette.ink
                    )
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(videos, key = { "alb_vid_${it.videoId}" }) { video ->
                            CatalogVideoCard(video = video, onClick = { onPlayVideo(video) })
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

/**
 * Full-bleed Neo-Brutalist Artist Detail Screen:
 * - Crisp HD portrait avatar + full-bleed dark gradient hero card (never stretched/blurry).
 * - Official Top Songs from YouTube Music artist channel (zero random YouTube videos).
 * - Official Albums, Singles & EPs, Music Videos, and Related Artists.
 * - Full bottom clearance above the floating Now Playing bar.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StreamArtistDetailScreen(
    artist: YtArtistItem,
    onBack: () -> Unit,
    onPlayTrack: (track: YtMusicItem, queue: List<YtMusicItem>) -> Unit,
    onOpenAlbum: (YtAlbumItem) -> Unit,
    onPlayVideo: (YtMusicItem) -> Unit,
    onLongPressTrack: (YtMusicItem) -> Unit,
    onOpenRelatedArtist: ((YtArtistItem) -> Unit)? = null
) {
    val tokens = LocalOrngTokens.current
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var currentArtist by remember(artist.browseId, artist.name) { mutableStateOf(artist) }
    var details by remember(currentArtist.browseId, currentArtist.name) { mutableStateOf<YtArtistDetails?>(null) }
    var loading by remember(currentArtist.browseId, currentArtist.name) { mutableStateOf(true) }

    LaunchedEffect(currentArtist.browseId, currentArtist.name) {
        loading = true
        details = YouTubeCatalogService.fetchArtistDetails(currentArtist)
        loading = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.palette.surface)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFF9DE2))
                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color(0xFF111111))
            }
            Text(
                text = "ARTIST PROFILE",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black
                ),
                color = tokens.palette.ink
            )
        }

        if (loading && details == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFFFF9DE2))
            }
            return@Column
        }

        val data = details
        val resolvedArtist = data?.artist ?: currentArtist
        val topTracks = data?.topTracks.orEmpty()
        val albums = data?.albums.orEmpty()
        val singles = data?.singles.orEmpty()
        val videos = data?.musicVideos.orEmpty()
        val related = data?.relatedArtists.orEmpty()
        val avatarUrl = YouTubeCatalogService.upgradeArtworkUrl(resolvedArtist.thumbnailUrl, 544, portraitFocus = true)
        val bannerUrl = YouTubeCatalogService.upgradeArtworkUrl(
            data?.bannerUrl?.takeIf { it.isNotBlank() } ?: avatarUrl,
            targetSizePx = 1080,
            portraitFocus = true
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = navBarBottom + 220.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Neo-Brutalist Artist Hero Card with Crisp HD Portrait + Scrim Backdrop
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(x = 4.dp, y = 4.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(tokens.palette.ink)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(172.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF141620))
                            .border(2.6.dp, tokens.palette.ink, RoundedCornerShape(18.dp))
                    ) {
                        if (bannerUrl.isNotBlank()) {
                            AsyncImage(
                                model = bannerUrl,
                                contentDescription = resolvedArtist.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to Color(0x660A0B10),
                                        0.45f to Color(0x880A0B10),
                                        1.0f to Color(0xF212141D)
                                    )
                                )
                        )

                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(84.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF1E202C))
                                    .border(2.6.dp, Color(0xFFCCFF00), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (avatarUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = avatarUrl,
                                        contentDescription = resolvedArtist.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = Color(0xFFCCFF00),
                                        modifier = Modifier.size(38.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Verified,
                                        contentDescription = null,
                                        tint = Color(0xFF7CD4FF),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = resolvedArtist.subscribersText.ifBlank { "VERIFIED ARTIST" }.uppercase(Locale.US),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 9.sp
                                        ),
                                        color = Color(0xFF7CD4FF),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = resolvedArtist.name,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${topTracks.size} SONGS · ${albums.size + singles.size} RELEASES · ${videos.size} VIDEOS",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontSize = 9.5.sp
                                    ),
                                    color = Color(0xFFCCFF00),
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.fillMaxWidth().catalogMarquee()
                                )
                            }
                        }
                    }
                }
            }

            if (topTracks.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFCCFF00))
                                .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                .clickable { onPlayTrack(topTracks.first(), topTracks) }
                                .padding(vertical = 11.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF111111))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "PLAY TOP",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color(0xFF111111)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF7CD4FF))
                                .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                .clickable {
                                    val shuf = topTracks.shuffled()
                                    onPlayTrack(shuf.first(), shuf)
                                }
                                .padding(vertical = 11.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = Color(0xFF111111))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "SHUFFLE",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color(0xFF111111)
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = "TOP SONGS (${topTracks.size})",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = tokens.palette.ink
                    )
                }

                itemsIndexed(topTracks.take(12), key = { idx, t -> "art_tr_${idx}_${t.videoId}" }) { idx, track ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.palette.surface2)
                            .border(1.8.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
                            .combinedClickable(
                                onClick = { onPlayTrack(track, topTracks) },
                                onLongClick = { onLongPressTrack(track) }
                            )
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = String.format(Locale.US, "%02d", idx + 1),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = tokens.palette.inkMuted
                        )
                        AsyncImage(
                            model = YouTubeCatalogService.upgradeArtworkUrl(track.thumbnailUrl, 240),
                            contentDescription = track.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF14151C))
                                .border(1.5.dp, tokens.palette.ink, RoundedCornerShape(8.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black),
                                color = tokens.palette.ink,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append(track.album)
                                    val d = formatCatalogDuration(track.durationSec)
                                    if (d.isNotBlank()) append(" · $d")
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                color = tokens.palette.inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            Icons.Rounded.MoreVert,
                            contentDescription = "Options",
                            tint = tokens.palette.ink,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable { onLongPressTrack(track) }
                        )
                    }
                }
            }

            if (albums.isNotEmpty()) {
                item {
                    Text(
                        text = "ALBUMS (${albums.size})",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = tokens.palette.ink
                    )
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(albums, key = { "art_alb_${it.browseId}_${it.title}" }) { album ->
                            CatalogAlbumCard(album = album, onClick = { onOpenAlbum(album) })
                        }
                    }
                }
            }

            if (singles.isNotEmpty()) {
                item {
                    Text(
                        text = "SINGLES & EPS (${singles.size})",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = tokens.palette.ink
                    )
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(singles, key = { "art_sng_${it.browseId}_${it.title}" }) { single ->
                            CatalogAlbumCard(album = single, onClick = { onOpenAlbum(single) })
                        }
                    }
                }
            }

            if (videos.isNotEmpty()) {
                item {
                    Text(
                        text = "MUSIC VIDEOS (${videos.size})",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = tokens.palette.ink
                    )
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(videos, key = { "art_vid_${it.videoId}" }) { video ->
                            CatalogVideoCard(video = video, onClick = { onPlayVideo(video) })
                        }
                    }
                }
            }

            if (related.isNotEmpty()) {
                item {
                    Text(
                        text = "FANS ALSO LIKE (${related.size})",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = tokens.palette.ink
                    )
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(related, key = { "art_rel_${it.browseId}" }) { rel ->
                            CatalogArtistChipCard(
                                artist = rel,
                                onClick = {
                                    if (onOpenRelatedArtist != null) {
                                        onOpenRelatedArtist(rel)
                                    } else {
                                        currentArtist = rel
                                    }
                                }
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
fun CatalogAlbumCard(
    album: YtAlbumItem,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val coverUrl = remember(album.thumbnailUrl) {
        YouTubeCatalogService.upgradeArtworkUrl(album.thumbnailUrl, 400)
    }
    Column(
        modifier = Modifier
            .width(142.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.palette.surface2)
            .border(2.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        AsyncImage(
            model = coverUrl,
            contentDescription = album.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(124.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF14151C))
                .border(1.5.dp, tokens.palette.ink, RoundedCornerShape(8.dp))
        )
        Text(
            text = album.title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
            color = tokens.palette.ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = if (album.year.isNotBlank()) "${album.artist} · ${album.year}" else album.artist,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.5.sp),
            color = tokens.palette.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CatalogArtistChipCard(
    artist: YtArtistItem,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val avatarUrl = remember(artist.thumbnailUrl) {
        YouTubeCatalogService.upgradeArtworkUrl(artist.thumbnailUrl, 360, portraitFocus = true)
    }
    Column(
        modifier = Modifier
            .width(118.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.palette.surface2)
            .border(2.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(Color(0xFF14151C))
                .border(2.dp, tokens.palette.ink, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (avatarUrl.isNotBlank()) {
                AsyncImage(
                    model = avatarUrl,
                    contentDescription = artist.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(Icons.Rounded.Person, contentDescription = null, tint = Color(0xFFCCFF00), modifier = Modifier.size(30.dp))
            }
        }
        Text(
            text = artist.name,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
            color = tokens.palette.ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun CatalogVideoCard(
    video: YtMusicItem,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val thumbUrl = remember(video.thumbnailUrl) {
        YouTubeCatalogService.upgradeArtworkUrl(video.thumbnailUrl, 480)
    }
    Column(
        modifier = Modifier
            .width(196.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF141620))
            .border(2.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(106.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF0A0B10))
        ) {
            AsyncImage(
                model = thumbUrl,
                contentDescription = video.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xE6111111))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = formatCatalogDuration(video.durationSec).ifBlank { "VIDEO" },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.sp
                    ),
                    color = Color(0xFFCCFF00)
                )
            }
        }
        Text(
            text = video.title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = video.artist,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.5.sp),
            color = Color(0xFFCBD5E1),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
