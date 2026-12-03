package com.example.orng.online

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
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
    val musicVideos: List<YtMusicItem>
)

data class YtArtistDetails(
    val artist: YtArtistItem,
    val topTracks: List<YtMusicItem>,
    val albums: List<YtAlbumItem>,
    val musicVideos: List<YtMusicItem>
)

data class StreamSearchBundle(
    val query: String,
    val tracks: List<YtMusicItem> = emptyList(),
    val albums: List<YtAlbumItem> = emptyList(),
    val artists: List<YtArtistItem> = emptyList(),
    val videos: List<YtMusicItem> = emptyList()
)

object YouTubeCatalogService {

    private const val WEB_REMIX_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36"
    private const val CACHE_TTL_MS = 10 * 60 * 1000L

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val albumSearchCache = ConcurrentHashMap<String, Pair<Long, List<YtAlbumItem>>>()
    private val artistSearchCache = ConcurrentHashMap<String, Pair<Long, List<YtArtistItem>>>()
    private val albumDetailCache = ConcurrentHashMap<String, Pair<Long, YtAlbumDetails>>()
    private val artistDetailCache = ConcurrentHashMap<String, Pair<Long, YtArtistDetails>>()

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
        albumSearchCache.clear()
        artistSearchCache.clear()
        albumDetailCache.clear()
        artistDetailCache.clear()
    }

    /**
     * Unified parallel catalog search returning Tracks (strictly first), Albums, Artists, and Music Videos.
     */
    suspend fun searchCatalog(
        query: String,
        filter: StreamSearchFilter = StreamSearchFilter.ALL
    ): StreamSearchBundle = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext StreamSearchBundle(query = "")

        coroutineScope {
            val tracksDeferred = if (filter == StreamSearchFilter.ALL || filter == StreamSearchFilter.TRACKS) {
                async { YouTubeMusicService.searchMusic(clean, videosOnly = false) }
            } else null

            val albumsDeferred = if (filter == StreamSearchFilter.ALL || filter == StreamSearchFilter.ALBUMS) {
                async { searchAlbums(clean) }
            } else null

            val artistsDeferred = if (filter == StreamSearchFilter.ALL || filter == StreamSearchFilter.ARTISTS) {
                async { searchArtists(clean) }
            } else null

            val videosDeferred = if (filter == StreamSearchFilter.ALL || filter == StreamSearchFilter.VIDEOS) {
                async { YouTubeMusicService.searchMusic(clean, videosOnly = true) }
            } else null

            val rawTracksAndVids = tracksDeferred?.await().orEmpty()
            val pureTracks = rawTracksAndVids.filter { !it.isVideo }
            val trailingVideos = rawTracksAndVids.filter { it.isVideo }
            val explicitVideos = videosDeferred?.await().orEmpty()

            val mergedVideos = (explicitVideos + trailingVideos)
                .distinctBy { it.videoId }
                .take(20)

            StreamSearchBundle(
                query = clean,
                tracks = pureTracks,
                albums = albumsDeferred?.await().orEmpty(),
                artists = artistsDeferred?.await().orEmpty(),
                videos = mergedVideos
            )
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

        // Params "EgWKAQIYAWoKEAkQChAFEAMQBA%3D%3D" filters YouTube Music search to Albums
        val remixBody = postWebRemix(
            endpoint = "search",
            payload = JSONObject().apply {
                put("query", clean)
                put("params", "EgWKAQIYAWoKEAkQChAFEAMQBA%3D%3D")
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
            // Fallback: synthesize album cards from track search results
            val hits = YouTubeMusicService.searchMusic("$clean full album", videosOnly = false)
            hits.groupBy { it.artist.lowercase(Locale.US) }
                .values
                .mapNotNull { group ->
                    val lead = group.firstOrNull() ?: return@mapNotNull null
                    YtAlbumItem(
                        browseId = "search_album_${lead.artist.hashCode()}_${lead.title.hashCode()}",
                        playlistId = "",
                        title = lead.album.takeIf {
                            it.isNotBlank() &&
                                !it.equals("Official Audio", ignoreCase = true) &&
                                !it.equals("YouTube Music", ignoreCase = true)
                        } ?: lead.title,
                        artist = lead.artist,
                        year = "",
                        thumbnailUrl = lead.thumbnailUrl,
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
     * Searches YouTube Music (WEB_REMIX) for official Artists, with resilient fallback.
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

        // Params "EgWKAQIgAWoKEAkQChAFEAMQBA%3D%3D" filters YouTube Music search to Artists
        val remixBody = postWebRemix(
            endpoint = "search",
            payload = JSONObject().apply {
                put("query", clean)
                put("params", "EgWKAQIgAWoKEAkQChAFEAMQBA%3D%3D")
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
            val hits = YouTubeMusicService.searchMusic(clean, videosOnly = false)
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
                        thumbnailUrl = thumb
                    )
                }
        }

        if (finalArtists.isNotEmpty()) {
            artistSearchCache[key] = System.currentTimeMillis() to finalArtists
        }
        finalArtists
    }

    /**
     * Resolves the best matching Album for a long-pressed track ("Go to Album").
     */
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
                thumbnailUrl = track.thumbnailUrl
            )
    }

    /**
     * Resolves the best matching Artist for a long-pressed track ("Go to Artist").
     */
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
                thumbnailUrl = track.thumbnailUrl
            )
    }

    /**
     * Loads all tracks AND any matching music videos inside an Album.
     */
    suspend fun fetchAlbumDetails(album: YtAlbumItem): YtAlbumDetails = withContext(Dispatchers.IO) {
        val cacheKey = "${album.browseId}|${album.playlistId}|${album.title}|${album.artist}"
        albumDetailCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS && cached.tracks.isNotEmpty()) {
                return@withContext cached
            }
        }

        coroutineScope {
            val tracksDef = async {
                val fromBrowse = if (album.browseId.startsWith("MPREb_") || album.browseId.startsWith("VL")) {
                    val body = postWebRemix("browse", JSONObject().put("browseId", album.browseId))
                    if (body != null) parseRemixAlbumTracks(body, album) else emptyList()
                } else emptyList()

                if (fromBrowse.isNotEmpty()) {
                    fromBrowse
                } else if (album.playlistId.isNotBlank()) {
                    YouTubeMusicService.fetchYouTubePlaylistItems(album.playlistId).second
                } else {
                    YouTubeMusicService.searchMusic("${album.artist} ${album.title} official audio", videosOnly = false)
                        .filter { !it.isVideo }
                        .take(18)
                }
            }

            val videosDef = async {
                YouTubeMusicService.searchMusic("${album.artist} ${album.title} official music video", videosOnly = true)
                    .filter { it.videoId.length == 11 }
                    .distinctBy { it.videoId }
                    .take(8)
            }

            val tracks = tracksDef.await()
            val videos = videosDef.await()
            val details = YtAlbumDetails(
                album = album.copy(trackCountHint = tracks.size),
                tracks = tracks,
                musicVideos = videos
            )
            if (tracks.isNotEmpty()) {
                albumDetailCache[cacheKey] = System.currentTimeMillis() to details
            }
            details
        }
    }

    /**
     * Loads an Artist's Top Tracks, Albums, and Music Videos in parallel.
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

        coroutineScope {
            val topTracksDef = async {
                YouTubeMusicService.searchMusic("${artist.name} top songs official audio", videosOnly = false)
                    .filter { !it.isVideo }
                    .distinctBy { it.videoId }
                    .take(18)
            }
            val albumsDef = async {
                searchAlbums(artist.name)
                    .distinctBy { it.title.lowercase(Locale.US) }
                    .take(16)
            }
            val videosDef = async {
                YouTubeMusicService.searchMusic("${artist.name} official music video", videosOnly = true)
                    .filter { it.videoId.length == 11 }
                    .distinctBy { it.videoId }
                    .take(12)
            }

            val details = YtArtistDetails(
                artist = artist,
                topTracks = topTracksDef.await(),
                albums = albumsDef.await(),
                musicVideos = videosDef.await()
            )
            artistDetailCache[cacheKey] = System.currentTimeMillis() to details
            details
        }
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

    private fun parseRemixAlbums(body: String): List<YtAlbumItem> = runCatching {
        val root = JSONObject(body)
        val out = mutableListOf<YtAlbumItem>()
        val seen = mutableSetOf<String>()
        collectRemixRenderers(root, out, seen, wantArtists = false)
        out.take(16)
    }.getOrDefault(emptyList())

    private fun parseRemixArtists(body: String): List<YtArtistItem> = runCatching {
        val root = JSONObject(body)
        val out = mutableListOf<YtArtistItem>()
        val seen = mutableSetOf<String>()
        collectRemixArtistRenderers(root, out, seen)
        out.take(14)
    }.getOrDefault(emptyList())

    private fun collectRemixRenderers(
        node: Any?,
        out: MutableList<YtAlbumItem>,
        seen: MutableSet<String>,
        wantArtists: Boolean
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
                        val thumb = extractRemixThumb(item)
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
                    collectRemixRenderers(node.opt(keys.next()), out, seen, wantArtists)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    if (out.size >= 16) break
                    collectRemixRenderers(node.opt(i), out, seen, wantArtists)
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
                        val thumb = extractRemixThumb(item)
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
                        val thumb = extractRemixThumb(item).ifBlank {
                            album.thumbnailUrl.ifBlank { "https://i.ytimg.com/vi/$vid/hqdefault.jpg" }
                        }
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

    private fun extractRemixThumb(item: JSONObject): String {
        val arr = item.optJSONObject("thumbnail")
            ?.optJSONObject("musicThumbnailRenderer")
            ?.optJSONObject("thumbnail")
            ?.optJSONArray("thumbnails") ?: return ""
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
 * Neo-Brutalist Long-Press Action Sheet for any online track:
 * Offers Play Now, Queue Next, Go to Album, Go to Artist, and Watch Music Video.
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
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AsyncImage(
                    model = track.thumbnailUrl,
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(52.dp)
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
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${track.artist} · ${track.album}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                        color = tokens.palette.inkMuted,
                        maxLines = 1,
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
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Full-bleed Neo-Brutalist Album Detail Screen:
 * View & play all tracks (with Play All / Shuffle & long-press) + Music Videos section if available.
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
        // Top Header Bar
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
        val tracks = data?.tracks.orEmpty()
        val videos = data?.musicVideos.orEmpty()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = album.thumbnailUrl,
                        contentDescription = album.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(116.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(2.6.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = album.title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = tokens.palette.ink,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = album.artist,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF7CD4FF),
                            modifier = Modifier.clickable {
                                onOpenArtist(
                                    YtArtistItem(
                                        browseId = "search_artist_${album.artist.lowercase(Locale.US).hashCode()}",
                                        name = album.artist,
                                        thumbnailUrl = album.thumbnailUrl
                                    )
                                )
                            }
                        )
                        Text(
                            text = buildString {
                                if (album.year.isNotBlank()) append("${album.year} · ")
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
                                maxLines = 1,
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
            item { Spacer(Modifier.height(36.dp)) }
        }
    }
}

/**
 * Full-bleed Neo-Brutalist Artist Detail Screen:
 * View & play Top Tracks (with long-press), browse all Albums, and watch Music Videos.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StreamArtistDetailScreen(
    artist: YtArtistItem,
    onBack: () -> Unit,
    onPlayTrack: (track: YtMusicItem, queue: List<YtMusicItem>) -> Unit,
    onOpenAlbum: (YtAlbumItem) -> Unit,
    onPlayVideo: (YtMusicItem) -> Unit,
    onLongPressTrack: (YtMusicItem) -> Unit
) {
    val tokens = LocalOrngTokens.current
    var details by remember(artist.browseId, artist.name) { mutableStateOf<YtArtistDetails?>(null) }
    var loading by remember(artist.browseId, artist.name) { mutableStateOf(true) }

    LaunchedEffect(artist.browseId, artist.name) {
        loading = true
        details = YouTubeCatalogService.fetchArtistDetails(artist)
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
                text = "ARTIST",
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
        val topTracks = data?.topTracks.orEmpty()
        val albums = data?.albums.orEmpty()
        val videos = data?.musicVideos.orEmpty()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AsyncImage(
                        model = artist.thumbnailUrl,
                        contentDescription = artist.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .border(2.6.dp, tokens.palette.ink, CircleShape)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = artist.name,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = tokens.palette.ink,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${topTracks.size} TRACKS · ${albums.size} ALBUMS · ${videos.size} VIDEOS",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                            color = tokens.palette.inkMuted
                        )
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
                        text = "TOP TRACKS",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = tokens.palette.ink
                    )
                }

                itemsIndexed(topTracks.take(10), key = { idx, t -> "art_tr_${idx}_${t.videoId}" }) { _, track ->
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
                        AsyncImage(
                            model = track.thumbnailUrl,
                            contentDescription = track.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.5.dp, tokens.palette.ink, RoundedCornerShape(8.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black),
                                color = tokens.palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${track.album} · ${formatCatalogDuration(track.durationSec)}",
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
                        items(albums, key = { "art_alb_${it.browseId}" }) { album ->
                            CatalogAlbumCard(album = album, onClick = { onOpenAlbum(album) })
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
            item { Spacer(Modifier.height(36.dp)) }
        }
    }
}

@Composable
fun CatalogAlbumCard(
    album: YtAlbumItem,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Column(
        modifier = Modifier
            .width(138.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.palette.surface2)
            .border(2.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        AsyncImage(
            model = album.thumbnailUrl,
            contentDescription = album.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .clip(RoundedCornerShape(8.dp))
                .border(1.5.dp, tokens.palette.ink, RoundedCornerShape(8.dp))
        )
        Text(
            text = album.title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
            color = tokens.palette.ink,
            maxLines = 1,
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
    Column(
        modifier = Modifier
            .width(114.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.palette.surface2)
            .border(2.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        AsyncImage(
            model = artist.thumbnailUrl,
            contentDescription = artist.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(66.dp)
                .clip(CircleShape)
                .border(2.dp, tokens.palette.ink, CircleShape)
        )
        Text(
            text = artist.name,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
            color = tokens.palette.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CatalogVideoCard(
    video: YtMusicItem,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Column(
        modifier = Modifier
            .width(190.dp)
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
                .height(104.dp)
                .clip(RoundedCornerShape(8.dp))
        ) {
            AsyncImage(
                model = video.thumbnailUrl,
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
            maxLines = 1,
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
