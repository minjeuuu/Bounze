@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.example.orng.online

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.ui.BounzeMascotLoader
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Global live Now Playing bridge so users inside full-screen Artist Profile or Album View
 * can control playback or jump straight to Now Playing with 1 tap — no pressing Back needed!
 */
data class CatalogMiniPlayerSnapshot(
    val title: String = "",
    val artist: String = "",
    val artworkUrl: String = "",
    val isPlaying: Boolean = false
)

object CatalogNowPlayingBridge {
    private val _snapshot = MutableStateFlow(CatalogMiniPlayerSnapshot())
    val snapshot = _snapshot.asStateFlow()

    @Volatile var onTogglePlayPause: (() -> Unit)? = null
    @Volatile var onSkipNext: (() -> Unit)? = null
    @Volatile var onOpenFullNowPlaying: (() -> Unit)? = null

    fun publish(
        title: String,
        artist: String,
        artworkUrl: String,
        isPlaying: Boolean,
        togglePlayPause: () -> Unit,
        skipNext: () -> Unit,
        openNowPlaying: () -> Unit
    ) {
        onTogglePlayPause = togglePlayPause
        onSkipNext = skipNext
        onOpenFullNowPlaying = openNowPlaying
        _snapshot.value = CatalogMiniPlayerSnapshot(
            title = title,
            artist = artist,
            artworkUrl = artworkUrl,
            isPlaying = isPlaying
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CatalogFloatingNowPlayingBar(
    onDismissParentAndOpenPlayer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snap by CatalogNowPlayingBridge.snapshot.collectAsState()
    if (snap.title.isBlank()) return
    val tokens = LocalOrngTokens.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .padding(end = 4.dp, bottom = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 4.dp, y = 4.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF000000))
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF141622))
                .border(2.4.dp, Color(0xFFCCFF00), RoundedCornerShape(16.dp))
                .clickable {
                    onDismissParentAndOpenPlayer()
                    CatalogNowPlayingBridge.onOpenFullNowPlaying?.invoke()
                }
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF23263A))
                    .border(1.8.dp, Color(0xFFCCFF00), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (snap.artworkUrl.isNotBlank()) {
                    AsyncImage(
                        model = snap.artworkUrl,
                        contentDescription = snap.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Rounded.Album, contentDescription = null, tint = Color(0xFFCCFF00), modifier = Modifier.size(22.dp))
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "NOW PLAYING · TAP TO OPEN",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 8.5.sp,
                        letterSpacing = 0.8.sp
                    ),
                    color = Color(0xFFCCFF00),
                    maxLines = 1
                )
                Text(
                    text = snap.title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.fillMaxWidth().catalogMarquee()
                )
                Text(
                    text = snap.artist.ifBlank { "BOUNZE! Audio" },
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 10.sp),
                    color = Color(0xFFCBD5E1),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFCCFF00))
                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                    .clickable { CatalogNowPlayingBridge.onTogglePlayPause?.invoke() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (snap.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (snap.isPlaying) "Pause" else "Play",
                    tint = Color(0xFF111111),
                    modifier = Modifier.size(22.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF23263A))
                    .border(1.8.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                    .clickable { CatalogNowPlayingBridge.onSkipNext?.invoke() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

enum class StreamSearchFilter(val id: String, val label: String) {
    ALL("all", "ALL"),
    TRACKS("tracks", "TRACKS"),
    ALBUMS("albums", "ALBUMS"),
    ARTISTS("artists", "ARTISTS"),
    VIDEOS("videos", "VIDEOS")
}

private enum class ArtistProfileTab(val id: String, val label: String) {
    OVERVIEW("overview", "OVERVIEW"),
    ALL_SONGS("songs", "SONGS"),
    DISCOGRAPHY("discography", "ALBUMS"),
    VIDEOS("videos", "VIDEOS")
}

data class YtAlbumItem(
    val browseId: String,
    val playlistId: String = "",
    val title: String,
    val artist: String,
    val year: String = "",
    val thumbnailUrl: String = "",
    val trackCountHint: Int = 0,
    val releaseType: String = "Album",
    val releaseDateIso: String = ""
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
    val description: String = "",
    val monthlyListenersText: String = "",
    val allSongs: List<YtMusicItem> = topTracks
)

data class StreamSearchBundle(
    val query: String,
    val tracks: List<YtMusicItem> = emptyList(),
    val albums: List<YtAlbumItem> = emptyList(),
    val artists: List<YtArtistItem> = emptyList(),
    val videos: List<YtMusicItem> = emptyList()
)

private data class RemixBrowseEndpoint(
    val browseId: String,
    val params: String = ""
)

private data class ParsedArtistPageShell(
    val details: YtArtistDetails,
    val allSongsEndpoint: RemixBrowseEndpoint? = null,
    val allAlbumsEndpoint: RemixBrowseEndpoint? = null,
    val allSinglesEndpoint: RemixBrowseEndpoint? = null,
    val allVideosEndpoint: RemixBrowseEndpoint? = null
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
    private const val CACHE_TTL_MS = 12 * 60 * 1000L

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
    private val artistBioCache = ConcurrentHashMap<String, Pair<Long, Pair<String, String>>>()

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
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .callTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .connectionPool(ConnectionPool(16, 5, TimeUnit.MINUTES))
            .build()
    }

    fun clearCaches() {
        songSearchCache.clear()
        albumSearchCache.clear()
        artistSearchCache.clear()
        albumDetailCache.clear()
        artistDetailCache.clear()
        artistBioCache.clear()
    }

    /**
     * Upgrades tiny YouTube Music thumbnails (`=w60-h60`, `=s88`, `default.jpg`) into crisp,
     * high-resolution, face-centered images (`-p-l95-rj` for portraits) so artist photos and
     * album covers are always razor-sharp and never blurry or letterboxed.
     */
    fun upgradeArtworkUrl(rawUrl: String, targetSizePx: Int = 720, portraitFocus: Boolean = false): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return ""
        val clean = if (trimmed.startsWith("//")) "https:$trimmed" else trimmed

        if (clean.contains("googleusercontent.com", ignoreCase = true) ||
            clean.contains("ggpht.com", ignoreCase = true)
        ) {
            val suffix = if (portraitFocus) {
                "=w$targetSizePx-h$targetSizePx-p-l95-rj"
            } else {
                "=w$targetSizePx-h$targetSizePx-l95-rj"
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
     * Unified parallel catalog search returning Official Songs, Albums, Artists, and Music Videos.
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

            StreamSearchBundle(
                query = clean,
                tracks = tracksDeferred?.await().orEmpty(),
                albums = albumsDeferred?.await().orEmpty(),
                artists = artistsDeferred?.await().orEmpty(),
                videos = videosDeferred?.await().orEmpty()
            )
        }
    }

    suspend fun searchOfficialSongs(query: String, maxItems: Int = 30): List<YtMusicItem> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext emptyList()
        val key = "${clean.lowercase(Locale.US)}|$maxItems"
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
            parseRemixSongs(remixBody, defaultArtist = "", defaultAlbum = "Official Audio", maxItems = maxItems)
        } else {
            emptyList()
        }

        val finalSongs = if (remixSongs.isNotEmpty()) {
            remixSongs
        } else {
            YouTubeMusicService.searchMusic(clean, videosOnly = false)
                .filter { !it.isVideo && !isNoiseVideo(it.title, it.artist, it.durationSec, clean) }
                .take(maxItems)
        }

        if (finalSongs.isNotEmpty()) {
            songSearchCache[key] = System.currentTimeMillis() to finalSongs
        }
        finalSongs
    }

    suspend fun searchOfficialVideos(query: String, maxItems: Int = 20): List<YtMusicItem> = withContext(Dispatchers.IO) {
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
            parseRemixSongs(remixBody, defaultArtist = "", defaultAlbum = "Music Video", maxItems = maxItems)
                .map { it.copy(isVideo = true) }
        } else {
            emptyList()
        }

        if (remixVids.isNotEmpty()) {
            remixVids.take(maxItems)
        } else {
            YouTubeMusicService.searchMusic(clean, videosOnly = true)
                .filter { it.videoId.length == 11 && !isNoiseVideo(it.title, it.artist, it.durationSec, clean) }
                .distinctBy { it.videoId }
                .take(maxItems)
        }
    }

    suspend fun searchAlbums(query: String, maxItems: Int = 24): List<YtAlbumItem> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext emptyList()
        val key = "${clean.lowercase(Locale.US)}|$maxItems"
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
            parseRemixAlbums(remixBody, maxItems = maxItems)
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
                        thumbnailUrl = upgradeArtworkUrl(lead.thumbnailUrl, 600),
                        trackCountHint = group.size
                    )
                }
                .take(maxItems)
        }

        if (finalAlbums.isNotEmpty()) {
            albumSearchCache[key] = System.currentTimeMillis() to finalAlbums
        }
        finalAlbums
    }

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
                        thumbnailUrl = upgradeArtworkUrl(thumb, 720, portraitFocus = true)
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
                thumbnailUrl = upgradeArtworkUrl(track.thumbnailUrl, 600)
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
                thumbnailUrl = upgradeArtworkUrl(track.thumbnailUrl, 720, portraitFocus = true)
            )
    }

    private fun fetchDeezerAlbumTracks(dzAlbumId: String, album: YtAlbumItem): List<YtMusicItem> = runCatching {
        val cleanId = dzAlbumId.removePrefix("dz_alb_").trim()
        if (cleanId.isBlank() || !cleanId.all { it.isDigit() }) return@runCatching emptyList()
        val req = Request.Builder()
            .url("https://api.deezer.com/album/$cleanId/tracks?limit=100")
            .header("User-Agent", "BOUNZE/3.2 (Android)")
            .get()
            .build()
        val body = httpClient.newCall(req).execute().use { if (it.isSuccessful) it.body?.string() else null }
            ?: return@runCatching emptyList()
        val data = JSONObject(body).optJSONArray("data") ?: return@runCatching emptyList()
        val art = upgradeArtworkUrl(album.thumbnailUrl, 800)
        buildList {
            for (i in 0 until data.length()) {
                val t = data.optJSONObject(i) ?: continue
                val title = t.optString("title").trim()
                if (title.isBlank()) continue
                val artist = t.optJSONObject("artist")?.optString("name")?.trim().orEmpty()
                    .ifBlank { album.artist }
                val dur = t.optLong("duration", 0L).coerceAtLeast(0L)
                val dzTrackId = t.optLong("id", i.toLong())
                add(
                    YtMusicItem(
                        videoId = "search_dz_${cleanId}_$dzTrackId",
                        title = title,
                        artist = artist,
                        album = album.title,
                        durationSec = dur,
                        thumbnailUrl = art,
                        isVideo = false
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    /**
     * Loads ALL official tracks, release metadata, and matching Music Videos inside an Album.
     */
    suspend fun fetchAlbumDetails(album: YtAlbumItem): YtAlbumDetails = withContext(Dispatchers.IO) {
        val cacheKey = "${album.browseId}|${album.playlistId}|${album.title}|${album.artist}"
        albumDetailCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS && cached.tracks.isNotEmpty()) {
                return@withContext cached
            }
        }

        val normTargetAlbum = normalizeText(album.title)
        val normTargetArtist = normalizeText(album.artist)

        coroutineScope {
            val browseDef = async {
                if (album.browseId.startsWith("MPREb_") || album.browseId.startsWith("VL")) {
                    val body = postWebRemix("browse", JSONObject().put("browseId", album.browseId))
                    if (body != null) parseRemixAlbumPage(body, album) else null
                } else if (album.browseId.startsWith("dz_alb_")) {
                    // strict artist + album matching so a Deezer album never resolves to a namesake album by another artist
                    val matched = searchAlbums("${album.artist} ${album.title}", maxItems = 10)
                        .firstOrNull { cand ->
                            cand.browseId.startsWith("MPREb_") &&
                                normalizeText(cand.title).let { ct ->
                                    ct == normTargetAlbum || (normTargetAlbum.length >= 4 && (ct.contains(normTargetAlbum) || normTargetAlbum.contains(ct)))
                                } &&
                                (normTargetArtist.isBlank() ||
                                    normalizeText(cand.artist).contains(normTargetArtist) ||
                                    normTargetArtist.contains(normalizeText(cand.artist)))
                        }
                    if (matched != null) {
                        val body = postWebRemix("browse", JSONObject().put("browseId", matched.browseId))
                        if (body != null) parseRemixAlbumPage(body, album.copy(browseId = matched.browseId)) else null
                    } else null
                } else null
            }

            val deezerTracksDef = async {
                if (album.browseId.startsWith("dz_alb_")) {
                    fetchDeezerAlbumTracks(album.browseId, album)
                } else emptyList()
            }

            val videosDef = async {
                val albumWide = searchOfficialVideos("${album.artist} ${album.title}", maxItems = 14)
                val albumVis = searchOfficialVideos("${album.artist} ${album.title} official visualizer", maxItems = 10)
                (albumWide + albumVis).distinctBy { it.videoId }
            }

            val browseParsed = browseDef.await()
            val dzTracks = deezerTracksDef.await()
            val rawTracks = when {
                browseParsed != null && browseParsed.tracks.isNotEmpty() -> browseParsed.tracks
                dzTracks.isNotEmpty() -> dzTracks
                album.playlistId.isNotBlank() -> YouTubeMusicService.fetchYouTubePlaylistItems(album.playlistId).second
                else -> {
                    val hits = searchOfficialSongs("${album.artist} ${album.title}", maxItems = 30)
                        .filter { !it.isVideo }
                    // Strictly keep tracks by THIS artist (and matching this album when present)
                    val sameArtist = if (normTargetArtist.length >= 2) {
                        hits.filter { h ->
                            val ha = normalizeText(h.artist.replace(" - Topic", "", ignoreCase = true))
                            ha.contains(normTargetArtist) || normTargetArtist.contains(ha)
                        }
                    } else hits
                    val sameAlbum = sameArtist.filter { h ->
                        val hal = normalizeText(h.album)
                        hal.isNotBlank() && (hal == normTargetAlbum || hal.contains(normTargetAlbum) || normTargetAlbum.contains(hal))
                    }
                    sameAlbum.ifEmpty { sameArtist }.ifEmpty { hits }
                }
            }

            val resolvedAlbum = (browseParsed?.album ?: album).copy(
                thumbnailUrl = upgradeArtworkUrl((browseParsed?.album?.thumbnailUrl ?: album.thumbnailUrl), 800),
                trackCountHint = rawTracks.size
            )
            // Guarantee every album track carries exact album identity & audio-only flag
            val tracks = rawTracks.map { t ->
                t.copy(
                    album = resolvedAlbum.title.ifBlank { t.album },
                    artist = t.artist.ifBlank { resolvedAlbum.artist },
                    thumbnailUrl = resolvedAlbum.thumbnailUrl.ifBlank { t.thumbnailUrl },
                    isVideo = false
                )
            }

            // Concurrently discover Official Music Videos, Official Performance Videos (when no MV),
            // and Official Visualizers for every track in the album (official channels ONLY!)
            val perTrackVideos = tracks.take(10).map { trk ->
                async(Dispatchers.IO) {
                    val cleanTrk = trk.title.replace(Regex("""[\(\[].*?[\)\]]"""), "").trim()
                    if (cleanTrk.isBlank()) return@async emptyList()
                    val artistLead = resolvedAlbum.artist.ifBlank { trk.artist }
                    val mvHits = runCatching { searchOfficialVideos("$artistLead $cleanTrk official music video", maxItems = 4) }.getOrDefault(emptyList())
                    val visPerfHits = runCatching { searchOfficialVideos("$artistLead $cleanTrk official visualizer performance", maxItems = 4) }.getOrDefault(emptyList())
                    mvHits + visPerfHits
                }
            }.awaitAll().flatten()

            val allAlbumVideos = (videosDef.await() + perTrackVideos)
                .distinctBy { it.videoId }
                .filter { v ->
                    normTargetArtist.isBlank() ||
                        OfficialVideoFilter.isTrustedChannel(v.artist, resolvedAlbum.artist) ||
                        normalizeText(v.artist).contains(normTargetArtist) ||
                        normalizeText(v.title).contains(normTargetArtist)
                }

            val details = YtAlbumDetails(
                album = resolvedAlbum,
                tracks = tracks,
                musicVideos = allAlbumVideos,
                description = browseParsed?.description.orEmpty()
            )
            if (tracks.isNotEmpty()) {
                albumDetailCache[cacheKey] = System.currentTimeMillis() to details
            }
            details
        }
    }

    /**
     * Loads the COMPLETE YouTube Music Artist Page (`UC...` browseId):
     * Ultra-HD Artist Portrait & Banner (face-centered `-p-l95-rj` + Deezer `picture_xl` upgrade)
     * Short Artist Info / Bio (YouTube Music description + Wikipedia summary fallback)
     * ALL Official Songs (follows `allSongsEndpoint` + continuation tokens up to 150 songs)
     * WHOLE Discography: ALL Albums + ALL Singles & EPs (follows `moreContentButton` `MPAD...` endpoints)
     * ALL Official Music Videos + Related Artists
     */
    suspend fun fetchArtistDetails(artist: YtArtistItem): YtArtistDetails = withContext(Dispatchers.IO) {
        val cacheKey = "${artist.browseId}|${artist.name.lowercase(Locale.US)}"
        artistDetailCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS &&
                (cached.allSongs.isNotEmpty() || cached.albums.isNotEmpty())
            ) {
                return@withContext cached
            }
        }

        val resolvedBrowseId = if (artist.browseId.startsWith("UC")) {
            artist.browseId
        } else {
            val hits = searchArtists(artist.name)
            hits.firstOrNull { it.browseId.startsWith("UC") && normalizeText(it.name) == normalizeText(artist.name) }?.browseId
                ?: hits.firstOrNull { it.browseId.startsWith("UC") }?.browseId
                ?: artist.browseId
        }

        val shell = if (resolvedBrowseId.startsWith("UC")) {
            val body = postWebRemix("browse", JSONObject().put("browseId", resolvedBrowseId))
            if (body != null) parseRemixArtistPage(body, artist.copy(browseId = resolvedBrowseId)) else null
        } else null

        val baseDetails = shell?.details
        val officialName = baseDetails?.artist?.name?.takeIf { it.isNotBlank() } ?: artist.name
        val normArtist = normalizeText(officialName)

        fun isExactArtistNameMatch(candidateArtist: String): Boolean {
            if (normArtist.isBlank()) return true
            val cleaned = candidateArtist
                .replace(" - Topic", "", ignoreCase = true)
                .replace("VEVO", "", ignoreCase = true)
            val normFull = normalizeText(cleaned)
            if (normFull == normArtist) return true
            // Split multi-artist credits cleanly ("Artist A, Artist B", "Artist A & Artist B", "Artist A feat. Artist B")
            val parts = cleaned
                .split(Regex("""\s*(?:,|&|•|·|/|\bx\b|\bfeat\.?\b|\bft\.?\b|\bwith\b)\s*""", RegexOption.IGNORE_CASE))
                .map { normalizeText(it) }
                .filter { it.isNotBlank() }
            return parts.any { it == normArtist }
        }

        fun matchesArtistStrictly(item: YtMusicItem): Boolean {
            if (isNoiseVideo(item.title, item.artist, item.durationSec, officialName)) return false
            return isExactArtistNameMatch(item.artist)
        }

        val finalDetails = coroutineScope {
            // 1. Expand ALL SONGS via official YouTube Music "See All Songs" browseId + unlimited continuations
            val fullSongsDef = async {
                val ep = shell?.allSongsEndpoint
                val fromBrowse = if (ep != null) {
                    fetchAllSongsFromBrowseEndpoint(ep, defaultArtist = officialName, maxSongs = 5000)
                } else emptyList()

                if (fromBrowse.size >= 40) {
                    fromBrowse
                } else {
                    val extraSearch = searchOfficialSongs(officialName, maxItems = 80)
                        .filter { matchesArtistStrictly(it) }
                    (fromBrowse + extraSearch).distinctBy { it.videoId }
                }
            }

            // 2. Fetch Entity-Locked Deezer + iTunes complete artist discography (zero namesake wrong-artist mixing!)
            val seedReleaseTitles = buildSet {
                baseDetails?.albums.orEmpty().forEach { add(normalizeText(it.title)) }
                baseDetails?.singles.orEmpty().forEach { add(normalizeText(it.title)) }
                baseDetails?.topTracks.orEmpty().forEach { add(normalizeText(it.title)) }
            }.filter { it.length >= 2 }.toSet()
            val deezerDiscogDef = async {
                fetchDeezerArtistCompleteDiscography(officialName, seedReleaseTitles)
            }

            // 3. Expand ALL ALBUMS via official "See All Albums" MPAD browse endpoint + unlimited continuations
            val fullAlbumsDef = async {
                val ep = shell?.allAlbumsEndpoint
                val fromBrowse = if (ep != null) {
                    fetchAllReleasesFromBrowseEndpoint(ep, defaultArtist = officialName, defaultType = "Album", maxReleases = 1000)
                } else emptyList()

                val extraSearch = if (fromBrowse.isEmpty() && baseDetails?.albums.orEmpty().isEmpty()) {
                    searchAlbums(officialName, maxItems = 30).filter { alb ->
                        isExactArtistNameMatch(alb.artist)
                    }
                } else emptyList()

                (fromBrowse + baseDetails?.albums.orEmpty() + extraSearch)
                    .distinctBy { alb ->
                        if (alb.browseId.isNotBlank() && !alb.browseId.startsWith("dz_")) alb.browseId
                        else "${normalizeText(alb.title)}|${alb.year}"
                    }
                    .sortedByDescending { it.year.toIntOrNull() ?: 0 }
            }

            // 4. Expand ALL SINGLES & EPS via official "See All Singles" MPAD browse endpoint + unlimited continuations
            val fullSinglesDef = async {
                val ep = shell?.allSinglesEndpoint
                val fromBrowse = if (ep != null) {
                    fetchAllReleasesFromBrowseEndpoint(ep, defaultArtist = officialName, defaultType = "Single", maxReleases = 1000)
                } else emptyList()

                (fromBrowse + baseDetails?.singles.orEmpty())
                    .distinctBy { sng ->
                        if (sng.browseId.isNotBlank() && !sng.browseId.startsWith("dz_")) sng.browseId
                        else "${normalizeText(sng.title)}|${sng.year}"
                    }
                    .sortedByDescending { it.year.toIntOrNull() ?: 0 }
            }

            // 5. Expand ALL OFFICIAL MUSIC VIDEOS (unlimited continuations up to 120)
            val fullVideosDef = async {
                val ep = shell?.allVideosEndpoint
                val fromBrowse = if (ep != null) {
                    fetchAllSongsFromBrowseEndpoint(ep, defaultArtist = officialName, maxSongs = 120)
                        .map { it.copy(isVideo = true, album = "Music Video") }
                } else emptyList()

                val extraVids = if (fromBrowse.size < 8 && baseDetails?.musicVideos.orEmpty().size < 8) {
                    searchOfficialVideos(officialName, maxItems = 35)
                        .filter { matchesArtistStrictly(it) }
                } else emptyList()

                (baseDetails?.musicVideos.orEmpty() + fromBrowse + extraVids)
                    .distinctBy { it.videoId }
                    .take(120)
            }

            // 6. Enrich Artist Bio & Ultra-HD Portrait (Deezer XL portrait + Wikipedia summary fallback)
            val bioAndPortraitDef = async {
                fetchArtistBioAndHdPortrait(
                    artistName = officialName,
                    existingDescription = baseDetails?.description.orEmpty()
                )
            }

            val expandedSongs = fullSongsDef.await()
            val (dzAlbums, dzSingles) = deezerDiscogDef.await()
            val ytAlbums = fullAlbumsDef.await()
            val ytSingles = fullSinglesDef.await()
            fun baseReleaseKey(title: String): String = normalizeText(
                title.replace(Regex("""\s*[\(\[](?:deluxe|remaster(?:ed)?|expanded|special|edition|explicit|clean|bonus|anniversary)[^\)\]]*[\)\]]""", RegexOption.IGNORE_CASE), "")
                    .replace(Regex("""\s*-\s*(Single|EP)$""", RegexOption.IGNORE_CASE), "")
            )

            // Harvest album tracklists FIRST so we know the real exact track count of every release
            // before deciding Album (7+ tracks) vs EP (4-6 tracks) vs Single (1-3 tracks)
            val harvestedByBrowseId = mutableMapOf<String, List<YtMusicItem>>()
            if (ytAlbums.isNotEmpty() || ytSingles.isNotEmpty()) {
                val harvestReleases = (ytAlbums.filter { it.browseId.startsWith("MPREb_") }.take(40) +
                    ytSingles.filter { it.browseId.startsWith("MPREb_") }.take(35))
                    .distinctBy { it.browseId }
                harvestReleases.chunked(8).forEach { batch ->
                    batch.map { rel ->
                        async {
                            rel.browseId to runCatching { fetchAlbumTracksOnly(rel) }.getOrDefault(emptyList())
                        }
                    }.forEach { def ->
                        val (bid, trks) = def.await()
                        if (trks.isNotEmpty()) harvestedByBrowseId[bid] = trks
                    }
                }
            }
            val albumHarvestedSongs = harvestedByBrowseId.values.flatten()

            // Build exact full-date (YYYY-MM-DD) & trackCount lookup from Deezer/iTunes only to enrich
            // metadata of releases ALREADY confirmed on this artist's verified YouTube channel
            val dateAndCountMeta = (dzAlbums + dzSingles)
                .associateBy { baseReleaseKey(it.title) }

            fun enrichWithExactDateAndCount(item: YtAlbumItem): YtAlbumItem {
                val meta = dateAndCountMeta[baseReleaseKey(item.title)]
                val iso = item.releaseDateIso.ifBlank { meta?.releaseDateIso.orEmpty() }
                    .ifBlank { item.year.take(4).takeIf { it.length == 4 }?.let { "$it-00-00" }.orEmpty() }
                val yr = item.year.ifBlank { iso.take(4) }
                val harvestedCount = harvestedByBrowseId[item.browseId]?.size ?: 0
                val tc = maxOf(item.trackCountHint, harvestedCount, meta?.trackCountHint ?: 0)
                return item.copy(year = yr, trackCountHint = tc, releaseDateIso = iso)
            }

            // Entity-locked discography:
            // Strictly trust only the artist's verified YouTube Music UC channel discography (`ytAlbums` + `ytSingles`)
            // so namesake artists with identical names never contaminate this artist's catalog
            // Only fall back to Deezer releases if YT returned zero releases AND Deezer overlapped with a known seed track.
            val ytHasVerifiedDiscog = ytAlbums.isNotEmpty() || ytSingles.isNotEmpty()
            val ytKeys = (ytAlbums + ytSingles).mapTo(mutableSetOf()) { baseReleaseKey(it.title) }
            val dzCrossVerified = !ytHasVerifiedDiscog &&
                seedReleaseTitles.isNotEmpty() &&
                (dzAlbums + dzSingles).any { rel ->
                    val k = baseReleaseKey(rel.title)
                    k.length >= 3 && seedReleaseTitles.any { st -> st == k }
                }

            val combinedReleases = buildList {
                val seenKeys = mutableSetOf<String>()
                fun addIfNew(rawItem: YtAlbumItem, fromYtAlbumsShelf: Boolean) {
                    val item = enrichWithExactDateAndCount(rawItem)
                    val key = baseReleaseKey(item.title)
                    if (key.isBlank()) return
                    if (!seenKeys.add(key)) return

                    // Strict music-industry Album vs EP vs Single classification by real track count:
                    // Single: 1–3 tracks (or explicit Single with ≤3 tracks)
                    // EP: 4–6 tracks (or explicit EP / Mini-Album with ≤6 tracks)
                    // Album: 7+ tracks (or from YT Albums shelf when track count unavailable and not labeled EP/Single)
                    val tLow = item.title.lowercase(Locale.US)
                    val rtLow = item.releaseType.lowercase(Locale.US)
                    val explicitEp = rtLow == "ep" ||
                        tLow.contains(" - ep") ||
                        Regex("""\b(mini[- ]?album|ep)\b""").containsMatchIn(tLow)
                    val explicitSingle = rtLow == "single" ||
                        tLow.contains(" - single") ||
                        Regex("""\b(digital single|maxi[- ]?single|1st single|2nd single|3rd single|single album)\b""").containsMatchIn(tLow)

                    val classifiedType = when {
                        item.trackCountHint >= 7 -> "Album"
                        item.trackCountHint in 4..6 -> "EP"
                        item.trackCountHint in 1..3 -> "Single"
                        explicitEp -> "EP"
                        explicitSingle -> "Single"
                        fromYtAlbumsShelf -> "Album"
                        else -> "Single"
                    }
                    add(item.copy(releaseType = classifiedType))
                }
                ytAlbums.forEach { addIfNew(it, fromYtAlbumsShelf = true) }
                ytSingles.forEach { addIfNew(it, fromYtAlbumsShelf = false) }
                if (dzCrossVerified) {
                    dzAlbums.forEach { addIfNew(it, fromYtAlbumsShelf = true) }
                    dzSingles.forEach { addIfNew(it, fromYtAlbumsShelf = false) }
                }
            }
            val newestFirstComparator = compareByDescending<YtAlbumItem> { it.releaseDateIso.ifBlank { "${it.year.padStart(4, '0')}-00-00" } }
                .thenByDescending { it.year.toIntOrNull() ?: 0 }
                .thenByDescending { it.trackCountHint }

            val allAlbums = combinedReleases
                .filter { it.releaseType.equals("Album", ignoreCase = true) }
                .sortedWith(newestFirstComparator)
            val allSingles = combinedReleases
                .filter { it.releaseType.equals("EP", ignoreCase = true) || it.releaseType.equals("Single", ignoreCase = true) }
                .sortedWith(newestFirstComparator)
            val allVideos = fullVideosDef.await()
            val (enrichedBio, deezerPortraitXl) = bioAndPortraitDef.await()

            val mergedTopTracks = (baseDetails?.topTracks.orEmpty() + expandedSongs)
                .filter { track -> track.videoId.isNotBlank() && (expandedSongs.isNotEmpty() || matchesArtistStrictly(track)) }
                .distinctBy { it.videoId }
                .take(50)
            val primaryIds = expandedSongs.mapTo(mutableSetOf()) { it.videoId }
            val seenTitleKeys = mutableSetOf<String>()
            val mergedAllSongs = (baseDetails?.topTracks.orEmpty() + expandedSongs + albumHarvestedSongs)
                .distinctBy { it.videoId }
                .filter { track ->
                    val belongsToArtist = track.videoId in primaryIds ||
                        track.videoId in baseDetails?.topTracks.orEmpty().map { it.videoId } ||
                        isExactArtistNameMatch(track.artist)
                    if (!belongsToArtist) return@filter false
                    val tk = "${normalizeText(track.title)}|${track.durationSec / 10L}"
                    seenTitleKeys.add(tk) || track.videoId in primaryIds
                }
                .take(5000)

            // Prefer official YouTube Music portrait (1080px face-centered) or Deezer 1000x1000 portrait
            val ytPortraitRaw = baseDetails?.artist?.thumbnailUrl?.takeIf {
                it.isNotBlank() && !it.contains("i.ytimg.com/vi/", ignoreCase = true)
            }
            val bestAvatar = when {
                !ytPortraitRaw.isNullOrBlank() -> upgradeArtworkUrl(ytPortraitRaw, targetSizePx = 1080, portraitFocus = true)
                deezerPortraitXl.isNotBlank() -> deezerPortraitXl
                artist.thumbnailUrl.isNotBlank() -> upgradeArtworkUrl(artist.thumbnailUrl, targetSizePx = 1080, portraitFocus = true)
                else -> upgradeArtworkUrl(allAlbums.firstOrNull()?.thumbnailUrl.orEmpty(), targetSizePx = 1080, portraitFocus = true)
            }

            val bestBanner = when {
                !baseDetails?.bannerUrl.isNullOrBlank() -> upgradeArtworkUrl(baseDetails!!.bannerUrl, targetSizePx = 1600, portraitFocus = true)
                deezerPortraitXl.isNotBlank() -> deezerPortraitXl
                else -> upgradeArtworkUrl(bestAvatar, targetSizePx = 1600, portraitFocus = true)
            }

            val finalArtist = (baseDetails?.artist ?: artist).copy(
                browseId = resolvedBrowseId,
                name = officialName,
                thumbnailUrl = bestAvatar
            )

            YtArtistDetails(
                artist = finalArtist,
                topTracks = mergedTopTracks,
                allSongs = mergedAllSongs,
                albums = allAlbums,
                singles = allSingles,
                musicVideos = allVideos,
                relatedArtists = baseDetails?.relatedArtists.orEmpty(),
                bannerUrl = bestBanner,
                description = enrichedBio,
                monthlyListenersText = baseDetails?.monthlyListenersText.orEmpty()
            )
        }

        if (finalDetails.allSongs.isNotEmpty() || finalDetails.albums.isNotEmpty() || finalDetails.singles.isNotEmpty()) {
            artistDetailCache[cacheKey] = System.currentTimeMillis() to finalDetails
        }
        finalDetails
    }

    /**
     * Fetches a concise artist bio (if YouTube Music didn't provide one) from Wikipedia REST API
     * and an 1000x1000 artist portrait (`picture_xl`) from Deezer in parallel.
     */
    private suspend fun fetchArtistBioAndHdPortrait(
        artistName: String,
        existingDescription: String
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        val cleanName = artistName.trim()
        val key = cleanName.lowercase(Locale.US)
        artistBioCache[key]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) {
                val bio = existingDescription.ifBlank { cached.first }
                return@withContext bio to cached.second
            }
        }

        coroutineScope {
            val deezerDef = async {
                runCatching {
                    val q = URLEncoder.encode(cleanName, "UTF-8")
                    val req = Request.Builder()
                        .url("https://api.deezer.com/search/artist?q=$q&limit=3")
                        .header("Accept", "application/json")
                        .get()
                        .build()
                    httpClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) return@runCatching ""
                        val data = JSONObject(resp.body?.string().orEmpty()).optJSONArray("data") ?: return@runCatching ""
                        val targetNorm = normalizeText(cleanName)
                        var bestUrl = ""
                        for (i in 0 until data.length()) {
                            val obj = data.optJSONObject(i) ?: continue
                            val name = normalizeText(obj.optString("name"))
                            val pic = obj.optString("picture_xl").ifBlank { obj.optString("picture_big") }
                            if (pic.startsWith("http") && !pic.contains("artist//")) {
                                if (name == targetNorm) return@runCatching pic
                                if (bestUrl.isBlank() && (name.contains(targetNorm) || targetNorm.contains(name))) {
                                    bestUrl = pic
                                }
                            }
                        }
                        bestUrl
                    }
                }.getOrDefault("")
            }

            val wikiDef = async {
                if (existingDescription.length >= 40) return@async existingDescription
                runCatching {
                    val slug = URLEncoder.encode(cleanName.replace(' ', '_'), "UTF-8")
                    val req = Request.Builder()
                        .url("https://en.wikipedia.org/api/rest_v1/page/summary/$slug")
                        .header("Accept", "application/json")
                        .header("User-Agent", "BOUNZEAudioStudio/3.0 (Android)")
                        .get()
                        .build()
                    httpClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) return@runCatching existingDescription
                        val obj = JSONObject(resp.body?.string().orEmpty())
                        val type = obj.optString("type")
                        if (type.equals("disambiguation", ignoreCase = true)) return@runCatching existingDescription
                        val extract = obj.optString("extract").trim()
                        val low = extract.lowercase(Locale.US)
                        val musicRelated = low.contains("singer") || low.contains("musician") ||
                            low.contains("band") || low.contains("rapper") || low.contains("composer") ||
                            low.contains("songwriter") || low.contains("producer") || low.contains("dj") ||
                            low.contains("vocalist") || low.contains("group") || low.contains("artist") ||
                            low.contains("album") || low.contains("music")
                        if (extract.isNotBlank() && musicRelated) extract else existingDescription
                    }
                }.getOrDefault(existingDescription)
            }

            val bio = wikiDef.await().trim()
            val portrait = deezerDef.await().trim()
            artistBioCache[key] = System.currentTimeMillis() to (bio to portrait)
            bio to portrait
        }
    }

    private fun fetchDeezerArtistCompleteDiscography(
        artistName: String,
        seedReleaseTitles: Set<String> = emptySet()
    ): Pair<List<YtAlbumItem>, List<YtAlbumItem>> {
        val emptyPair: Pair<List<YtAlbumItem>, List<YtAlbumItem>> = emptyList<YtAlbumItem>() to emptyList()
        if (artistName.isBlank()) return emptyPair
        return runCatching<Pair<List<YtAlbumItem>, List<YtAlbumItem>>> {
            val encoded = URLEncoder.encode(artistName, "UTF-8")
            val normExpected = normalizeText(artistName)

            // 1. Entity-Locked Deezer Artist Disambiguation:
            // Picks the exact artist entity (e.g. K-pop CRAVITY, never a random namesake!) by verifying
            // exact name match + fan popularity + release-title overlap against YouTube Music seeds
            val searchReq = Request.Builder()
                .url("https://api.deezer.com/search/artist?q=$encoded&limit=10")
                .header("User-Agent", WEB_REMIX_UA)
                .get()
                .build()
            val candidateIds = httpClient.newCall(searchReq).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList<Pair<Long, Long>>()
                val data = JSONObject(resp.body?.string().orEmpty()).optJSONArray("data")
                    ?: return@use emptyList()
                buildList {
                    for (i in 0 until data.length()) {
                        val obj = data.optJSONObject(i) ?: continue
                        val n = normalizeText(obj.optString("name"))
                        val candId = obj.optLong("id", 0L)
                        val fans = obj.optLong("nb_fan", 0L)
                        if (candId > 0L && n == normExpected) {
                            add(candId to fans)
                        }
                    }
                }.sortedByDescending { it.second }
            }

            val albums = mutableListOf<YtAlbumItem>()
            val singles = mutableListOf<YtAlbumItem>()

            // Pick the winning Deezer artistId whose releases actually overlap YouTube Music seed titles (or highest-fan exact match)
            var winningDeezerAlbumsJson: List<JSONObject> = emptyList()
            for ((candId, _) in candidateIds.take(3)) {
                val candList = mutableListOf<JSONObject>()
                var nextUrl: String? = "https://api.deezer.com/artist/$candId/albums?limit=100"
                var pages = 0
                while (!nextUrl.isNullOrBlank() && pages < 8) {
                    pages++
                    val req = Request.Builder().url(nextUrl).header("User-Agent", WEB_REMIX_UA).get().build()
                    val body = httpClient.newCall(req).execute().use { r -> if (r.isSuccessful) r.body?.string() else null }
                        ?: break
                    val root = JSONObject(body)
                    val arr = root.optJSONArray("data") ?: break
                    for (i in 0 until arr.length()) {
                        arr.optJSONObject(i)?.let { candList.add(it) }
                    }
                    nextUrl = root.optString("next").takeIf { it.startsWith("http") }
                }
                if (seedReleaseTitles.isEmpty()) {
                    winningDeezerAlbumsJson = candList
                    break
                }
                val overlapCount = candList.count { obj ->
                    val normT = normalizeText(obj.optString("title"))
                    normT.isNotBlank() && seedReleaseTitles.any { seed ->
                        seed == normT || (seed.length >= 4 && normT.contains(seed)) || (normT.length >= 4 && seed.contains(normT))
                    }
                }
                if (overlapCount >= 1) {
                    winningDeezerAlbumsJson = candList
                    break
                }
            }

            for (obj in winningDeezerAlbumsJson) {
                val id = obj.optLong("id", 0L)
                val title = obj.optString("title").trim()
                if (title.isBlank()) continue
                val recType = obj.optString("record_type").lowercase(Locale.US)
                val nbTracks = obj.optInt("nb_tracks", 0)
                val isoDate = obj.optString("release_date").take(10)
                val year = isoDate.take(4)
                val cover = obj.optString("cover_xl").ifBlank { obj.optString("cover_big") }
                val isEpOrSingle = recType == "single" || recType == "ep" ||
                    title.contains(" - Single", true) || title.contains(" - EP", true) ||
                    (nbTracks in 1..6)
                val labelType = when {
                    recType == "ep" || title.contains("mini", true) || title.contains(" - ep", true) || (nbTracks in 4..6) -> "EP"
                    isEpOrSingle -> "Single"
                    recType == "compile" -> "Compilation"
                    else -> "Album"
                }
                val item = YtAlbumItem(
                    browseId = "dz_alb_$id",
                    playlistId = "",
                    title = title,
                    artist = artistName,
                    year = year,
                    thumbnailUrl = cover,
                    trackCountHint = nbTracks,
                    releaseType = labelType,
                    releaseDateIso = isoDate
                )
                if (isEpOrSingle) singles.add(item) else albums.add(item)
            }

            // 2. Entity-Locked iTunes Artist ID Discography Lookup (zero wrong-artist namesake mixing!):
            // Groups candidate results strictly by numeric `artistId`, verifies overlap with our verified artist's
            // seed titles (so CRAVITY K-pop never pulls in another artist named Cravity!), then fetches that exact `artistId`'s catalog
            runCatching {
                val itunesSearchReq = Request.Builder()
                    .url("https://itunes.apple.com/search?term=$encoded&entity=album&limit=200")
                    .header("User-Agent", WEB_REMIX_UA)
                    .get()
                    .build()
                val rawResults = httpClient.newCall(itunesSearchReq).execute().use { r ->
                    if (!r.isSuccessful) return@use emptyList<JSONObject>()
                    val arr = JSONObject(r.body?.string().orEmpty()).optJSONArray("results") ?: return@use emptyList()
                    (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }
                }
                val verifiedSeeds = (seedReleaseTitles + (albums + singles).map { normalizeText(it.title) })
                    .filter { it.length >= 2 }
                    .toSet()

                // Strictly keep only albums whose artistName is an exact match to `normExpected`, grouped by numeric `artistId`
                val byArtistId = rawResults
                    .filter { normalizeText(it.optString("artistName")) == normExpected && it.optLong("artistId", 0L) > 0L }
                    .groupBy { it.optLong("artistId", 0L) }

                // Pick only the single winning `artistId` with highest seed overlap (never merge two different artists with the same name!)
                val winningEntry = byArtistId.entries
                    .map { (aid, list) ->
                        val overlap = list.count { o ->
                            val cleanT = normalizeText(
                                o.optString("collectionName").replace(Regex("""\s*-\s*(Single|EP)$""", RegexOption.IGNORE_CASE), "")
                            )
                            cleanT.isNotBlank() && verifiedSeeds.any { seed ->
                                seed == cleanT || (seed.length >= 4 && cleanT.contains(seed)) || (cleanT.length >= 4 && seed.contains(cleanT))
                            }
                        }
                        Triple(aid, list, overlap)
                    }
                    .filter { (_, _, overlap) -> verifiedSeeds.isEmpty() || overlap >= 1 }
                    .maxByOrNull { (_, list, overlap) -> overlap * 1000 + list.size }

                if (winningEntry != null) {
                    val winningArtistId = winningEntry.first
                    // Fetch complete catalog strictly for that ONE verified iTunes artistId
                    val lookupReq = Request.Builder()
                        .url("https://itunes.apple.com/lookup?id=$winningArtistId&entity=album&limit=200")
                        .header("User-Agent", WEB_REMIX_UA)
                        .get()
                        .build()
                    val fullEntityAlbums = httpClient.newCall(lookupReq).execute().use { r ->
                        if (!r.isSuccessful) return@use winningEntry.second
                        val arr = JSONObject(r.body?.string().orEmpty()).optJSONArray("results") ?: return@use winningEntry.second
                        (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }
                            .filter { it.optString("wrapperType") == "collection" && it.optLong("artistId", 0L) == winningArtistId }
                    }
                    val existingKeys = (albums + singles).map { normalizeText(it.title) }.toMutableSet()
                    for (o in fullEntityAlbums) {
                        val rawTitle = o.optString("collectionName").trim()
                        if (rawTitle.isBlank()) continue
                        val tc = o.optInt("trackCount", 0)
                        val isSingleOrEp = rawTitle.endsWith(" - Single", true) ||
                            rawTitle.endsWith(" - EP", true) ||
                            Regex("""\b(mini[- ]?album|single album|digital single)\b""", RegexOption.IGNORE_CASE).containsMatchIn(rawTitle) ||
                            tc in 1..6
                        val cleanTitle = rawTitle.replace(Regex("""\s*-\s*(Single|EP)$""", RegexOption.IGNORE_CASE), "").trim()
                        val key = normalizeText(cleanTitle)
                        if (key.isBlank() || !existingKeys.add(key)) continue
                        val isoDate = o.optString("releaseDate").take(10)
                        val year = isoDate.take(4)
                        val art = o.optString("artworkUrl100").replace("100x100bb", "600x600bb")
                        val item = YtAlbumItem(
                            browseId = "it_alb_${o.optLong("collectionId", 0L)}",
                            playlistId = "",
                            title = cleanTitle,
                            artist = artistName,
                            year = year,
                            thumbnailUrl = art,
                            trackCountHint = tc,
                            releaseType = when {
                                rawTitle.endsWith(" - EP", true) || tc in 4..6 -> "EP"
                                isSingleOrEp -> "Single"
                                else -> "Album"
                            },
                            releaseDateIso = isoDate
                        )
                        if (isSingleOrEp) singles.add(item) else albums.add(item)
                    }
                }
            }
            albums.toList() to singles.toList()
        }.getOrDefault(emptyPair)
    }

    /**
     * single-POST album tracklist fetcher used during artist catalog expansion.
     * Never triggers video searches or noisy keyword fallbacks
     */
    private fun fetchAlbumTracksOnly(album: YtAlbumItem): List<YtMusicItem> {
        if (!album.browseId.startsWith("MPREb_")) return emptyList()
        val body = postWebRemix("browse", JSONObject().put("browseId", album.browseId)) ?: return emptyList()
        return parseRemixAlbumTracks(body, album)
    }

    /**
     * Fetches ALL songs from a YouTube Music `VL...` / `OLAK5uy_...` / `MPAD...` browse endpoint,
     * following continuation tokens across up to 40 pages so the artist's entire song catalog loads.
     */
    private fun fetchAllSongsFromBrowseEndpoint(
        endpoint: RemixBrowseEndpoint,
        defaultArtist: String,
        maxSongs: Int = 5000
    ): List<YtMusicItem> {
        val out = mutableListOf<YtMusicItem>()
        val seen = mutableSetOf<String>()
        val usedTokens = mutableSetOf<String>()

        // YouTube Music /browse requires OLAK5uy_ playlists to be prefixed with "VL"
        val normalizedBrowseId = if (endpoint.browseId.startsWith("OLAK5uy_")) {
            "VL${endpoint.browseId}"
        } else {
            endpoint.browseId
        }
        val firstPayload = JSONObject().put("browseId", normalizedBrowseId).apply {
            if (endpoint.params.isNotBlank()) put("params", endpoint.params)
        }
        var body = postWebRemix("browse", firstPayload) ?: return emptyList()
        var pagesFetched = 0

        while (pagesFetched < 40 && out.size < maxSongs) {
            pagesFetched++
            val root = runCatching { JSONObject(body) }.getOrNull() ?: break
            val prevCount = out.size
            collectRemixSongRenderers(root, defaultArtist, "Official Audio", out, seen, maxSongs)
            val nextToken = extractContinuationToken(root)
            if (nextToken.isNullOrBlank() || !usedTokens.add(nextToken) || out.size >= maxSongs || (pagesFetched > 1 && out.size == prevCount)) break
            body = postWebRemixContinuation(nextToken) ?: break
        }
        return out
    }

    /**
     * Fetches ALL albums or singles from a YouTube Music `MPAD...` discography browse endpoint,
     * following continuation tokens across up to 40 pages so the COMPLETE discography is returned.
     */
    private fun fetchAllReleasesFromBrowseEndpoint(
        endpoint: RemixBrowseEndpoint,
        defaultArtist: String,
        defaultType: String,
        maxReleases: Int = 1500
    ): List<YtAlbumItem> {
        val out = mutableListOf<YtAlbumItem>()
        val seen = mutableSetOf<String>()
        val usedTokens = mutableSetOf<String>()

        val firstPayload = JSONObject().put("browseId", endpoint.browseId).apply {
            if (endpoint.params.isNotBlank()) put("params", endpoint.params)
        }
        var body = postWebRemix("browse", firstPayload) ?: return emptyList()
        var pagesFetched = 0

        while (pagesFetched < 40 && out.size < maxReleases) {
            pagesFetched++
            val root = runCatching { JSONObject(body) }.getOrNull() ?: break
            val prevCount = out.size
            collectDiscographyTwoRowItems(root, defaultArtist, defaultType, out, seen, maxReleases)
            val nextToken = extractContinuationToken(root)
            if (nextToken.isNullOrBlank() || !usedTokens.add(nextToken) || out.size >= maxReleases || (pagesFetched > 1 && out.size == prevCount)) break
            body = postWebRemixContinuation(nextToken) ?: break
        }
        return out
    }

    private fun postWebRemix(endpoint: String, payload: JSONObject): String? = runCatching {
        payload.put(
            "context",
            JSONObject().put(
                "client",
                JSONObject()
                    .put("clientName", "WEB_REMIX")
                    .put("clientVersion", "1.20250601.01.00")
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

    private fun postWebRemixContinuation(continuationToken: String): String? = runCatching {
        val payload = JSONObject()
            .put("continuation", continuationToken)
            .put(
                "context",
                JSONObject().put(
                    "client",
                    JSONObject()
                        .put("clientName", "WEB_REMIX")
                        .put("clientVersion", "1.20250601.01.00")
                        .put("hl", "en")
                        .put("gl", "US")
                )
            )
        val cleanReq = Request.Builder()
            .url("https://music.youtube.com/youtubei/v1/browse?prettyPrint=false")
            .header("User-Agent", WEB_REMIX_UA)
            .header("Accept", "application/json")
            .header("Origin", "https://music.youtube.com")
            .header("Referer", "https://music.youtube.com/")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        val primaryBody = httpClient.newCall(cleanReq).execute().use { resp ->
            if (resp.isSuccessful) resp.body?.string() else null
        }
        if (!primaryBody.isNullOrBlank()) return@runCatching primaryBody

        val encoded = URLEncoder.encode(continuationToken, "UTF-8")
        val legacyReq = Request.Builder()
            .url("https://music.youtube.com/youtubei/v1/browse?ctoken=$encoded&continuation=$encoded&type=next&prettyPrint=false")
            .header("User-Agent", WEB_REMIX_UA)
            .header("Accept", "application/json")
            .header("Origin", "https://music.youtube.com")
            .header("Referer", "https://music.youtube.com/")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        httpClient.newCall(legacyReq).execute().use { resp ->
            if (resp.isSuccessful) resp.body?.string() else null
        }
    }.getOrNull()

    private fun extractContinuationToken(node: Any?): String? {
        if (node == null) return null
        when (node) {
            is JSONObject -> {
                val modernTok = node.optJSONObject("continuationCommand")?.optString("token")
                if (!modernTok.isNullOrBlank()) return modernTok
                val modernNested = node.optJSONObject("continuationEndpoint")
                    ?.optJSONObject("continuationCommand")
                    ?.optString("token")
                if (!modernNested.isNullOrBlank()) return modernNested
                val execCmds = node.optJSONObject("commandExecutorCommand")?.optJSONArray("commands")
                if (execCmds != null) {
                    for (i in 0 until execCmds.length()) {
                        val cmdTok = execCmds.optJSONObject(i)
                            ?.optJSONObject("continuationCommand")
                            ?.optString("token")
                        if (!cmdTok.isNullOrBlank()) return cmdTok
                    }
                }
                val nextCont = node.optJSONObject("nextContinuationData")?.optString("continuation")
                if (!nextCont.isNullOrBlank()) return nextCont
                val radioCont = node.optJSONObject("nextRadioContinuationData")?.optString("continuation")
                if (!radioCont.isNullOrBlank()) return radioCont
                val keys = node.keys()
                while (keys.hasNext()) {
                    val found = extractContinuationToken(node.opt(keys.next()))
                    if (!found.isNullOrBlank()) return found
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    val found = extractContinuationToken(node.opt(i))
                    if (!found.isNullOrBlank()) return found
                }
            }
        }
        return null
    }

    // Web_remix parsers (songs, full discography, artist page, album page)

    private fun parseRemixSongs(
        body: String,
        defaultArtist: String,
        defaultAlbum: String,
        maxItems: Int = 24
    ): List<YtMusicItem> = runCatching {
        val root = JSONObject(body)
        val out = mutableListOf<YtMusicItem>()
        val seen = mutableSetOf<String>()
        collectRemixSongRenderers(root, defaultArtist, defaultAlbum, out, seen, maxItems)
        out.take(maxItems)
    }.getOrDefault(emptyList())

    private fun collectRemixSongRenderers(
        node: Any?,
        defaultArtist: String,
        defaultAlbum: String,
        out: MutableList<YtMusicItem>,
        seen: MutableSet<String>,
        maxItems: Int = 24
    ) {
        if (out.size >= maxItems || node == null) return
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
                while (keys.hasNext() && out.size < maxItems) {
                    collectRemixSongRenderers(node.opt(keys.next()), defaultArtist, defaultAlbum, out, seen, maxItems)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    if (out.size >= maxItems) break
                    collectRemixSongRenderers(node.opt(i), defaultArtist, defaultAlbum, out, seen, maxItems)
                }
            }
        }
    }

    private fun collectDiscographyTwoRowItems(
        node: Any?,
        defaultArtist: String,
        defaultType: String,
        out: MutableList<YtAlbumItem>,
        seen: MutableSet<String>,
        maxItems: Int = 120
    ) {
        if (out.size >= maxItems || node == null) return
        when (node) {
            is JSONObject -> {
                val twoRow = node.optJSONObject("musicTwoRowItemRenderer")
                if (twoRow != null) {
                    val title = extractRunsText(twoRow.optJSONObject("title")).trim()
                    val subtitle = extractRunsText(twoRow.optJSONObject("subtitle")).trim()
                    val nav = twoRow.optJSONObject("navigationEndpoint")
                    val browseId = nav?.optJSONObject("browseEndpoint")?.optString("browseId").orEmpty()
                    val thumb = extractBestThumbFromArray(
                        twoRow.optJSONObject("thumbnailRenderer")
                            ?.optJSONObject("musicThumbnailRenderer")
                            ?.optJSONObject("thumbnail")
                            ?.optJSONArray("thumbnails")
                    )
                    if (browseId.startsWith("MPREb_") && title.isNotBlank() && seen.add(browseId)) {
                        val year = Regex("""\b(19|20)\d{2}\b""").find(subtitle)?.value.orEmpty()
                        val relType = when {
                            subtitle.contains("EP", ignoreCase = true) -> "EP"
                            subtitle.contains("Single", ignoreCase = true) -> "Single"
                            subtitle.contains("Album", ignoreCase = true) -> "Album"
                            else -> defaultType
                        }
                        out.add(
                            YtAlbumItem(
                                browseId = browseId,
                                title = title,
                                artist = defaultArtist,
                                year = year,
                                thumbnailUrl = upgradeArtworkUrl(thumb, 600),
                                releaseType = relType
                            )
                        )
                    }
                    return
                }
                val listItem = node.optJSONObject("musicResponsiveListItemRenderer")
                if (listItem != null) {
                    val browseId = listItem.optJSONObject("navigationEndpoint")
                        ?.optJSONObject("browseEndpoint")
                        ?.optString("browseId").orEmpty()
                    if (browseId.startsWith("MPREb_") && seen.add(browseId)) {
                        val cols = listItem.optJSONArray("flexColumns")
                        val title = extractFlexColText(cols, 0).trim()
                        val subtitle = extractFlexColText(cols, 1).trim()
                        val thumb = extractRemixThumb(listItem)
                        if (title.isNotBlank()) {
                            val year = Regex("""\b(19|20)\d{2}\b""").find(subtitle)?.value.orEmpty()
                            val relType = when {
                                subtitle.contains("EP", ignoreCase = true) -> "EP"
                                subtitle.contains("Single", ignoreCase = true) -> "Single"
                                subtitle.contains("Album", ignoreCase = true) -> "Album"
                                else -> defaultType
                            }
                            out.add(
                                YtAlbumItem(
                                    browseId = browseId,
                                    title = title,
                                    artist = defaultArtist,
                                    year = year,
                                    thumbnailUrl = upgradeArtworkUrl(thumb, 600),
                                    releaseType = relType
                                )
                            )
                        }
                    }
                    return
                }
                val keys = node.keys()
                while (keys.hasNext() && out.size < maxItems) {
                    collectDiscographyTwoRowItems(node.opt(keys.next()), defaultArtist, defaultType, out, seen, maxItems)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    if (out.size >= maxItems) break
                    collectDiscographyTwoRowItems(node.opt(i), defaultArtist, defaultType, out, seen, maxItems)
                }
            }
        }
    }

    private fun parseResponsiveSongItem(
        item: JSONObject,
        defaultArtist: String,
        defaultAlbum: String
    ): YtMusicItem? {
        val cols = item.optJSONArray("flexColumns")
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
            .ifBlank {
                cols?.optJSONObject(0)
                    ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                    ?.optJSONObject("text")
                    ?.optJSONArray("runs")
                    ?.optJSONObject(0)
                    ?.optJSONObject("navigationEndpoint")
                    ?.optJSONObject("watchEndpoint")
                    ?.optString("videoId").orEmpty()
            }
            .ifBlank {
                item.optJSONObject("navigationEndpoint")
                    ?.optJSONObject("watchEndpoint")
                    ?.optString("videoId").orEmpty()
            }
        if (vid.length != 11) return null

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

    private fun extractBrowseEndpoint(obj: JSONObject?): RemixBrowseEndpoint? {
        val be = obj?.optJSONObject("browseEndpoint") ?: return null
        val bid = be.optString("browseId").trim()
        if (bid.isBlank()) return null
        return RemixBrowseEndpoint(browseId = bid, params = be.optString("params").trim())
    }

    private fun parseRemixArtistPage(body: String, fallbackArtist: YtArtistItem): ParsedArtistPageShell? = runCatching {
        val root = JSONObject(body)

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

        val monthlyAudience = extractRunsText(immersiveHeader?.optJSONObject("monthlyListenerCount")).trim()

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
            targetSizePx = 1080,
            portraitFocus = true
        )
        val bannerUrl = upgradeArtworkUrl(
            rawHeaderThumb.ifBlank { fallbackArtist.thumbnailUrl },
            targetSizePx = 1600,
            portraitFocus = true
        )

        val topTracks = mutableListOf<YtMusicItem>()
        val albums = mutableListOf<YtAlbumItem>()
        val singles = mutableListOf<YtAlbumItem>()
        val videos = mutableListOf<YtMusicItem>()
        val relatedArtists = mutableListOf<YtArtistItem>()

        var allSongsEp: RemixBrowseEndpoint? = null
        var allAlbumsEp: RemixBrowseEndpoint? = null
        var allSinglesEp: RemixBrowseEndpoint? = null
        var allVideosEp: RemixBrowseEndpoint? = null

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
                        val shelfTitle = extractRunsText(songShelf.optJSONObject("title")).lowercase(Locale.US)
                        val isSongsShelf = shelfTitle.isBlank() || shelfTitle.contains("song") || shelfTitle.contains("top")
                        if (isSongsShelf) {
                            val bottomEp = extractBrowseEndpoint(songShelf.optJSONObject("bottomEndpoint"))
                                ?: extractBrowseEndpoint(
                                    songShelf.optJSONObject("bottomText")
                                        ?.optJSONArray("runs")
                                        ?.optJSONObject(0)
                                        ?.optJSONObject("navigationEndpoint")
                                )
                                ?: extractBrowseEndpoint(
                                    songShelf.optJSONObject("moreContentButton")
                                        ?.optJSONObject("buttonRenderer")
                                        ?.optJSONObject("navigationEndpoint")
                                )
                                ?: extractBrowseEndpoint(
                                    songShelf.optJSONObject("title")
                                        ?.optJSONArray("runs")
                                        ?.optJSONObject(0)
                                        ?.optJSONObject("navigationEndpoint")
                                )
                            if (allSongsEp == null && bottomEp != null) {
                                allSongsEp = bottomEp
                            }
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
                    }

                    val carousel = node.optJSONObject("musicCarouselShelfRenderer")
                    if (carousel != null) {
                        val headerRenderer = carousel.optJSONObject("header")
                            ?.optJSONObject("musicCarouselShelfBasicHeaderRenderer")
                        val shelfTitle = extractRunsText(headerRenderer?.optJSONObject("title")).lowercase(Locale.US)
                        val isExternalCarousel = shelfTitle.contains("featured on") ||
                            shelfTitle.contains("appears on") ||
                            shelfTitle.contains("playlist") ||
                            shelfTitle.contains("live performance") ||
                            shelfTitle.contains("podcast") ||
                            shelfTitle.contains("episode")
                        val moreBtn = headerRenderer?.optJSONObject("moreContentButton")?.optJSONObject("buttonRenderer")
                        val moreEp = extractBrowseEndpoint(moreBtn?.optJSONObject("navigationEndpoint"))
                            ?: extractBrowseEndpoint(moreBtn?.optJSONObject("command"))
                            ?: extractBrowseEndpoint(
                                headerRenderer?.optJSONObject("title")
                                    ?.optJSONArray("runs")
                                    ?.optJSONObject(0)
                                    ?.optJSONObject("navigationEndpoint")
                            )

                        val epWordRegex = Regex("""\bep\b|\beps\b""", RegexOption.IGNORE_CASE)
                        if (moreEp != null && !isExternalCarousel) {
                            when {
                                shelfTitle.contains("album") -> if (allAlbumsEp == null) allAlbumsEp = moreEp
                                shelfTitle.contains("single") || epWordRegex.containsMatchIn(shelfTitle) -> if (allSinglesEp == null) allSinglesEp = moreEp
                                shelfTitle.contains("video") -> if (allVideosEp == null) allVideosEp = moreEp
                            }
                        }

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
                                    browseId.startsWith("MPREb_") && !isExternalCarousel && title.isNotBlank() && seenAlbums.add(browseId) -> {
                                        val year = Regex("""\b(19|20)\d{2}\b""").find(subtitle)?.value.orEmpty()
                                        val hasWordEp = epWordRegex.containsMatchIn(subtitle)
                                        val isSingleOrEp = shelfTitle.contains("single") ||
                                            epWordRegex.containsMatchIn(shelfTitle) ||
                                            subtitle.contains("Single", ignoreCase = true) ||
                                            hasWordEp
                                        val albumObj = YtAlbumItem(
                                            browseId = browseId,
                                            title = title,
                                            artist = officialName,
                                            year = year,
                                            thumbnailUrl = upgradeArtworkUrl(thumb, 600),
                                            releaseType = if (hasWordEp) "EP" else if (isSingleOrEp) "Single" else "Album"
                                        )
                                        if (isSingleOrEp) singles.add(albumObj) else albums.add(albumObj)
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
                                                thumbnailUrl = upgradeArtworkUrl(thumb.ifBlank { "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" }, 600),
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
                                                thumbnailUrl = upgradeArtworkUrl(thumb, 480, portraitFocus = true)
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

        ParsedArtistPageShell(
            details = YtArtistDetails(
                artist = fallbackArtist.copy(
                    name = officialName,
                    subscribersText = subsText.ifBlank { "Official Artist" },
                    thumbnailUrl = avatarUrl
                ),
                topTracks = topTracks,
                allSongs = topTracks,
                albums = albums,
                musicVideos = videos,
                singles = singles,
                relatedArtists = relatedArtists.take(12),
                bannerUrl = bannerUrl,
                description = description,
                monthlyListenersText = monthlyAudience
            ),
            allSongsEndpoint = allSongsEp,
            allAlbumsEndpoint = allAlbumsEp,
            allSinglesEndpoint = allSinglesEp,
            allVideosEndpoint = allVideosEp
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
            thumbnailUrl = upgradeArtworkUrl(headerThumb.ifBlank { fallbackAlbum.thumbnailUrl }, 800)
        )
        val tracks = parseRemixAlbumTracks(body, updatedAlbum)
        YtAlbumDetails(
            album = updatedAlbum.copy(trackCountHint = tracks.size),
            tracks = tracks,
            musicVideos = emptyList(),
            description = headerDesc
        )
    }.getOrNull()

    private fun parseRemixAlbums(body: String, maxItems: Int = 24): List<YtAlbumItem> = runCatching {
        val root = JSONObject(body)
        val out = mutableListOf<YtAlbumItem>()
        val seen = mutableSetOf<String>()
        collectRemixAlbumRenderers(root, out, seen, maxItems)
        out.take(maxItems)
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
        seen: MutableSet<String>,
        maxItems: Int = 24
    ) {
        if (out.size >= maxItems || node == null) return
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
                        val thumb = upgradeArtworkUrl(extractRemixThumb(item), 600)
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
                while (keys.hasNext() && out.size < maxItems) {
                    collectRemixAlbumRenderers(node.opt(keys.next()), out, seen, maxItems)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    if (out.size >= maxItems) break
                    collectRemixAlbumRenderers(node.opt(i), out, seen, maxItems)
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
                // Capture YouTube Music #1 Top Result Artist Card (`musicCardShelfRenderer`)
                val cardShelf = node.optJSONObject("musicCardShelfRenderer")
                if (cardShelf != null) {
                    val titleObj = cardShelf.optJSONObject("title")
                    val browseId = titleObj?.optJSONArray("runs")?.optJSONObject(0)
                        ?.optJSONObject("navigationEndpoint")
                        ?.optJSONObject("browseEndpoint")
                        ?.optString("browseId").orEmpty()
                        .ifBlank {
                            cardShelf.optJSONObject("onTap")
                                ?.optJSONObject("browseEndpoint")
                                ?.optString("browseId").orEmpty()
                        }
                    if (browseId.startsWith("UC") && seen.add(browseId)) {
                        val name = extractRunsText(titleObj).trim()
                        val subtitle = extractRunsText(cardShelf.optJSONObject("subtitle")).trim()
                        val thumb = upgradeArtworkUrl(
                            extractBestThumbFromArray(
                                cardShelf.optJSONObject("thumbnail")
                                    ?.optJSONObject("musicThumbnailRenderer")
                                    ?.optJSONObject("thumbnail")
                                    ?.optJSONArray("thumbnails")
                            ),
                            720,
                            portraitFocus = true
                        )
                        if (name.isNotBlank()) {
                            out.add(
                                YtArtistItem(
                                    browseId = browseId,
                                    name = name,
                                    subscribersText = subtitle.ifBlank { "Official Artist" },
                                    thumbnailUrl = thumb
                                )
                            )
                        }
                    }
                }
                val item = node.optJSONObject("musicResponsiveListItemRenderer")
                if (item != null) {
                    val cols = item.optJSONArray("flexColumns")
                    val browseId = item.optJSONObject("navigationEndpoint")
                        ?.optJSONObject("browseEndpoint")
                        ?.optString("browseId").orEmpty()
                        .ifBlank {
                            cols?.optJSONObject(0)
                                ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                                ?.optJSONObject("text")
                                ?.optJSONArray("runs")
                                ?.optJSONObject(0)
                                ?.optJSONObject("navigationEndpoint")
                                ?.optJSONObject("browseEndpoint")
                                ?.optString("browseId").orEmpty()
                        }
                    if (browseId.startsWith("UC") && seen.add(browseId)) {
                        val name = extractFlexColText(cols, 0).trim()
                        val subtitle = extractFlexColText(cols, 1).trim()
                        val thumb = upgradeArtworkUrl(extractRemixThumb(item), 720, portraitFocus = true)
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
        if (out.size >= 400 || node == null) return
        when (node) {
            is JSONObject -> {
                val item = node.optJSONObject("musicResponsiveListItemRenderer")
                if (item != null) {
                    val cols = item.optJSONArray("flexColumns")
                    val vid = item.optJSONObject("playlistItemData")?.optString("videoId").orEmpty()
                        .ifBlank {
                            cols?.optJSONObject(0)
                                ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                                ?.optJSONObject("text")
                                ?.optJSONArray("runs")
                                ?.optJSONObject(0)
                                ?.optJSONObject("navigationEndpoint")
                                ?.optJSONObject("watchEndpoint")
                                ?.optString("videoId").orEmpty()
                        }
                    if (vid.length == 11 && seen.add(vid)) {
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
                while (keys.hasNext() && out.size < 400) {
                    collectAlbumTrackRenderers(node.opt(keys.next()), album, out, seen)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    if (out.size >= 400) break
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
                    model = YouTubeCatalogService.upgradeArtworkUrl(track.thumbnailUrl, 360),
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
                        text = buildString {
                            append(track.artist.ifBlank { "Artist" })
                            val cleanAlbum = track.album.trim()
                            val isPlaceholderAlbum = cleanAlbum.isBlank() ||
                                cleanAlbum.equals("Official Audio", ignoreCase = true) ||
                                cleanAlbum.equals("Official Music Video", ignoreCase = true) ||
                                cleanAlbum.equals("Music Video", ignoreCase = true) ||
                                cleanAlbum.equals("Top Song", ignoreCase = true) ||
                                cleanAlbum.equals("YouTube Music", ignoreCase = true) ||
                                cleanAlbum.equals("Single", ignoreCase = true) ||
                                cleanAlbum.equals(track.title, ignoreCase = true) ||
                                cleanAlbum.equals(track.artist, ignoreCase = true)
                            if (!isPlaceholderAlbum) {
                                append(" · ")
                                append(cleanAlbum)
                            }
                        },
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
                BounzeMascotLoader(
                    label = "LOADING ALBUM TRACKLIST",
                    subLabel = album.title
                )
            }
            return@Column
        }

        val data = details
        val resolvedAlbum = data?.album ?: album
        val tracks = data?.tracks.orEmpty()
        val classifiedVideos = remember(data?.musicVideos, resolvedAlbum.artist, tracks) {
            OfficialVideoFilter.filterAlbumOfficialVideoSuite(
                items = data?.musicVideos.orEmpty(),
                expectedArtist = resolvedAlbum.artist,
                albumTrackTitles = tracks.map { it.title }
            )
        }
        val videos = remember(classifiedVideos) { classifiedVideos.map { it.item } }
        val albumCover = YouTubeCatalogService.upgradeArtworkUrl(resolvedAlbum.thumbnailUrl, 800)

        val albumScreenWidthDp = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
        val albumIsTablet = albumScreenWidthDp >= 900

        if (albumIsTablet) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 1360.dp)
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    // LEFT STICKY ALBUM HERO PANE (scrollable + 300dp cover cap so Play/Shuffle never clip on 1280x800!)
                    Column(
                        modifier = Modifier
                            .weight(0.38f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = navBarBottom + 110.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 296.dp)
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .padding(end = 6.dp, bottom = 6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .offset(x = 6.dp, y = 6.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(tokens.palette.ink)
                            )
                            AsyncImage(
                                model = albumCover,
                                contentDescription = resolvedAlbum.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color(0xFF14151C))
                                    .border(2.8.dp, tokens.palette.ink, RoundedCornerShape(18.dp))
                            )
                        }
                        Text(
                            text = resolvedAlbum.title,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = tokens.palette.ink,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(Color(0xFF111111))
                                .border(1.8.dp, tokens.palette.ink, RoundedCornerShape(9.dp))
                                .clickable {
                                    onOpenArtist(
                                        YtArtistItem(
                                            browseId = "search_artist_${resolvedAlbum.artist.lowercase(Locale.US).hashCode()}",
                                            name = resolvedAlbum.artist,
                                            thumbnailUrl = albumCover
                                        )
                                    )
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = resolvedAlbum.artist,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color(0xFF7CD4FF),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (resolvedAlbum.year.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(Color(0xFFFFD84D))
                                        .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(7.dp))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = resolvedAlbum.year,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                        color = Color(0xFF111111)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(Color(0xFF7CD4FF))
                                    .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(7.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "${tracks.size} TRACKS",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = Color(0xFF111111)
                                )
                            }
                            if (videos.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(Color(0xFFFF9DE2))
                                        .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(7.dp))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "${videos.size} VIDEOS",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                        color = Color(0xFF111111)
                                    )
                                }
                            }
                        }
                        if (tracks.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFCCFF00))
                                        .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                        .clickable { onPlayTrack(tracks.first(), tracks) }
                                        .padding(vertical = 12.dp),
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
                                        .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                        .clickable {
                                            val shuffled = tracks.shuffled()
                                            onPlayTrack(shuffled.first(), shuffled)
                                        }
                                        .padding(vertical = 12.dp),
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
                    }

                    // Right scrollable tracklist & official videos pane
                    LazyColumn(
                        modifier = Modifier
                            .weight(0.62f)
                            .fillMaxHeight(),
                        contentPadding = PaddingValues(bottom = navBarBottom + 104.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        if (tracks.isNotEmpty()) {
                            item {
                                Text(
                                    text = "TRACKLIST (${tracks.size})",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = tokens.palette.ink
                                )
                            }
                            itemsIndexed(tracks, key = { idx, t -> "tab_alb_tr_${idx}_${t.videoId}" }) { idx, track ->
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
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                        if (classifiedVideos.isNotEmpty()) {
                            item {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "OFFICIAL VIDEOS, PERFORMANCES & VISUALIZERS (${classifiedVideos.size})",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = tokens.palette.ink
                                )
                            }
                            item {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    itemsIndexed(classifiedVideos, key = { idx, it -> "tab_alb_vid_${idx}_${it.item.videoId}" }) { _, entry ->
                                        CatalogVideoCard(
                                            video = entry.item,
                                            badgeText = entry.kind.badge,
                                            onClick = { onPlayVideo(entry.item) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                CatalogFloatingNowPlayingBar(
                    onDismissParentAndOpenPlayer = onBack,
                    modifier = Modifier.align(Alignment.BottomCenter).widthIn(max = 720.dp)
                )
            }
            return@Column
        }

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1060.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 10.dp,
                bottom = navBarBottom + 104.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(124.dp).padding(end = 4.dp, bottom = 4.dp)) {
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
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(Color(0xFF111111))
                                .border(1.8.dp, tokens.palette.ink, RoundedCornerShape(9.dp))
                                .clickable {
                                    onOpenArtist(
                                        YtArtistItem(
                                            browseId = "search_artist_${resolvedAlbum.artist.lowercase(Locale.US).hashCode()}",
                                            name = resolvedAlbum.artist,
                                            thumbnailUrl = albumCover
                                        )
                                    )
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = resolvedAlbum.artist,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color(0xFF7CD4FF),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (resolvedAlbum.year.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFFFFD84D))
                                        .border(1.4.dp, Color(0xFF111111), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = resolvedAlbum.year,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                        color = Color(0xFF111111)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF7CD4FF))
                                    .border(1.4.dp, Color(0xFF111111), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${tracks.size} TRACKS",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = Color(0xFF111111)
                                )
                            }
                            if (videos.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFFFF9DE2))
                                        .border(1.4.dp, Color(0xFF111111), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "${videos.size} VIDEOS",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                        color = Color(0xFF111111)
                                    )
                                }
                            }
                        }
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

            if (classifiedVideos.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "OFFICIAL VIDEOS, PERFORMANCES & VISUALIZERS (${classifiedVideos.size})",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = tokens.palette.ink
                    )
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        itemsIndexed(classifiedVideos, key = { idx, it -> "alb_vid_${idx}_${it.item.videoId}" }) { _, entry ->
                            CatalogVideoCard(
                                video = entry.item,
                                badgeText = entry.kind.badge,
                                onClick = { onPlayVideo(entry.item) }
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(92.dp)) }
        }
        CatalogFloatingNowPlayingBar(
            onDismissParentAndOpenPlayer = onBack,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
        }
    }
}

/**
 * Full-bleed Neo-Brutalist Artist Detail Screen:
 * Ultra-HD portrait avatar + 1600px full-bleed hero backdrop with clean scrim.
 * Expandable Short Artist Info / Bio card (YouTube Music + Wikipedia fallback).
 * Full-discography tabs: OVERVIEW | ALL SONGS | ALBUMS & SINGLES | VIDEOS.
 * Inline search filter for large catalogs so every song & album is immediately reachable.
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
    var activeTab by remember(currentArtist.browseId, currentArtist.name) { mutableStateOf(ArtistProfileTab.OVERVIEW) }
    var bioExpanded by remember(currentArtist.browseId, currentArtist.name) { mutableStateOf(false) }
    var catalogFilter by remember(currentArtist.browseId, currentArtist.name) { mutableStateOf("") }

    LaunchedEffect(currentArtist.browseId, currentArtist.name) {
        loading = true
        details = YouTubeCatalogService.fetchArtistDetails(currentArtist)
        loading = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.palette.surface)
    ) {
        if (loading && details == null) {
            Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(Color(0xFFFF9DE2))
                            .border(2.dp, Color(0xFF111111), RoundedCornerShape(11.dp))
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color(0xFF111111))
                    }
                    Text(
                        text = "ARTIST PROFILE",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = tokens.palette.ink
                    )
                }
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    BounzeMascotLoader(
                        label = "LOADING COMPLETE DISCOGRAPHY",
                        subLabel = currentArtist.name
                    )
                }
            }
            return@Box
        }

        val data = details
        val resolvedArtist = data?.artist ?: currentArtist
        val topTracks = data?.topTracks.orEmpty()
        val allSongs = data?.allSongs?.takeIf { it.isNotEmpty() } ?: topTracks
        val albums = data?.albums.orEmpty()
        val singles = data?.singles.orEmpty()
        val allReleases = remember(albums, singles) {
            (albums + singles).distinctBy { it.browseId }.sortedByDescending { it.year.toIntOrNull() ?: 0 }
        }
        val videos = remember(data?.musicVideos, resolvedArtist.name) {
            val official = OfficialVideoFilter.filterOfficialVideos(
                items = data?.musicVideos.orEmpty(),
                expectedArtist = resolvedArtist.name
            )
            official.ifEmpty { data?.musicVideos.orEmpty() }
        }
        val related = data?.relatedArtists.orEmpty()
        val bioText = data?.description.orEmpty().trim()
        val avatarUrl = YouTubeCatalogService.upgradeArtworkUrl(resolvedArtist.thumbnailUrl, 1080, portraitFocus = true)
        val bannerUrl = YouTubeCatalogService.upgradeArtworkUrl(
            data?.bannerUrl?.takeIf { it.isNotBlank() } ?: avatarUrl,
            targetSizePx = 1600,
            portraitFocus = true
        )

        val filterNorm = catalogFilter.trim().lowercase(Locale.US)
        val filteredSongs = remember(allSongs, filterNorm) {
            if (filterNorm.isBlank()) allSongs
            else allSongs.filter {
                it.title.lowercase(Locale.US).contains(filterNorm) ||
                    it.album.lowercase(Locale.US).contains(filterNorm)
            }
        }
        val filteredReleases = remember(allReleases, filterNorm) {
            if (filterNorm.isBlank()) allReleases
            else allReleases.filter {
                it.title.lowercase(Locale.US).contains(filterNorm) ||
                    it.year.contains(filterNorm) ||
                    it.releaseType.lowercase(Locale.US).contains(filterNorm)
            }
        }

        val artistScreenWidthDp = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
        val artistIsTablet = artistScreenWidthDp >= 680
        val artistTwoColSongs = artistScreenWidthDp >= 860
        val discogGridCols = when {
            artistScreenWidthDp >= 1100 -> 5
            artistScreenWidthDp >= 860 -> 4
            artistScreenWidthDp >= 640 -> 3
            else -> 2
        }
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 1440.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = if (artistIsTablet) 24.dp else 16.dp,
                end = if (artistIsTablet) 24.dp else 16.dp,
                top = 0.dp,
                bottom = navBarBottom + 116.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Editorial Apple Music / Spotify × Neo-Brutalist Artist Poster Hero (ZERO redundant duplicate circle photo!)
            item {
                Spacer(Modifier.statusBarsPadding().height(8.dp))
                Box(modifier = Modifier.fillMaxWidth().padding(end = 5.dp, bottom = 5.dp)) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(x = 5.dp, y = 5.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(tokens.palette.ink)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (artistIsTablet) 380.dp else 330.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFF12141E))
                            .border(2.8.dp, tokens.palette.ink, RoundedCornerShape(22.dp))
                    ) {
                        if (bannerUrl.isNotBlank()) {
                            AsyncImage(
                                model = bannerUrl,
                                contentDescription = resolvedArtist.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = Color(0xFFCCFF00).copy(alpha = 0.35f),
                                    modifier = Modifier.size(110.dp)
                                )
                            }
                        }
                        // Cinematic editorial gradient scrim keeping top portrait crisp and bottom typography razor-sharp
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to Color(0x6608090F),
                                        0.28f to Color(0x1408090F),
                                        0.58f to Color(0x990D0F18),
                                        1.0f to Color(0xFA0E1018)
                                    )
                                )
                        )

                        // Floating top navigation overlay inside the editorial poster
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFFCCFF00))
                                    .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                    .clickable(onClick = onBack),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color(0xFF111111))
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(Color(0xD9111111))
                                        .border(1.8.dp, Color(0xFF7CD4FF), RoundedCornerShape(9.dp))
                                        .padding(horizontal = 9.dp, vertical = 5.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(
                                            Icons.Rounded.Verified,
                                            contentDescription = null,
                                            tint = Color(0xFF7CD4FF),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "VERIFIED ARTIST",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 9.sp,
                                                letterSpacing = 0.8.sp
                                            ),
                                            color = Color(0xFF7CD4FF)
                                        )
                                    }
                                }
                            }
                        }

                        // Bottom editorial showcase: huge headline, listener readout, Neo-Brutalist stat chips & Play/Shuffle deck
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val subInfo = buildString {
                                if (resolvedArtist.subscribersText.isNotBlank()) append(resolvedArtist.subscribersText.uppercase(Locale.US))
                                if (!data?.monthlyListenersText.isNullOrBlank()) {
                                    if (isNotEmpty()) append(" · ")
                                    append(data!!.monthlyListenersText.uppercase(Locale.US))
                                }
                            }
                            if (subInfo.isNotBlank()) {
                                Text(
                                    text = subInfo,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 10.sp,
                                        letterSpacing = 0.9.sp
                                    ),
                                    color = Color(0xFFCCFF00),
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.fillMaxWidth().catalogMarquee()
                                )
                            }
                            Text(
                                text = resolvedArtist.name,
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = if (artistIsTablet) 38.sp else 30.sp,
                                    lineHeight = if (artistIsTablet) 42.sp else 34.sp
                                ),
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val epCount = singles.count { it.releaseType.equals("EP", ignoreCase = true) }
                            val pureSingleCount = singles.size - epCount
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                listOf(
                                    "${allSongs.size} SONGS" to Color(0xFFCCFF00),
                                    "${albums.size} ALBUMS" to Color(0xFFFFD84D),
                                    if (epCount > 0) "$epCount EPs" to Color(0xFFC7B8FF) else "$pureSingleCount SINGLES" to Color(0xFF7CD4FF),
                                    if (videos.isNotEmpty()) "${videos.size} VIDEOS" to Color(0xFFFF9DE2) else null
                                ).filterNotNull().forEach { (statLbl, chipCol) ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(chipCol)
                                            .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = statLbl,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 9.sp
                                            ),
                                            color = Color(0xFF111111),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                            if (allSongs.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFFCCFF00))
                                            .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                            .clickable { onPlayTrack(allSongs.first(), allSongs) }
                                            .padding(vertical = 10.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "PLAY TOP",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                            color = Color(0xFF111111)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFFFF9DE2))
                                            .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                            .clickable {
                                                val shuf = allSongs.shuffled()
                                                onPlayTrack(shuf.first(), shuf)
                                            }
                                            .padding(vertical = 10.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "SHUFFLE",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                            color = Color(0xFF111111)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. short artist info / bio card (expandable)
            if (bioText.isNotBlank()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(tokens.palette.surface2)
                            .border(2.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
                            .clickable { bioExpanded = !bioExpanded }
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF111111)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.Info,
                                        contentDescription = null,
                                        tint = Color(0xFFFF9DE2),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = "ABOUT ${resolvedArtist.name.uppercase(Locale.US)}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = tokens.palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = if (bioExpanded) "LESS" else "MORE",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 9.sp
                                    ),
                                    color = tokens.palette.inkMuted
                                )
                                Icon(
                                    imageVector = if (bioExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = "Toggle Artist Info",
                                    tint = tokens.palette.inkMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = bioText,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.palette.ink,
                            maxLines = if (bioExpanded) 20 else 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 3. play all / shuffle action row
            if (allSongs.isNotEmpty()) {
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
                                .clickable { onPlayTrack(allSongs.first(), allSongs) }
                                .padding(vertical = 11.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF111111))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "PLAY ALL (${allSongs.size})",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color(0xFF111111),
                                maxLines = 1
                            )
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF7CD4FF))
                                .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                .clickable {
                                    val shuf = allSongs.shuffled()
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
            }

            // 4. profile section tabs (overview | songs | albums | videos)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ArtistProfileTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        val tabColor = when (tab) {
                            ArtistProfileTab.OVERVIEW -> Color(0xFFCCFF00)
                            ArtistProfileTab.ALL_SONGS -> Color(0xFF7CD4FF)
                            ArtistProfileTab.DISCOGRAPHY -> Color(0xFFFFD84D)
                            ArtistProfileTab.VIDEOS -> Color(0xFFFF9DE2)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) tabColor else tokens.palette.surface2)
                                .border(
                                    width = if (selected) 2.2.dp else 1.5.dp,
                                    color = if (selected) Color(0xFF111111) else tokens.palette.ink,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    activeTab = tab
                                    catalogFilter = ""
                                }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.sp
                                ),
                                color = if (selected) Color(0xFF111111) else tokens.palette.ink,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Inline Filter Bar for ALL SONGS and DISCOGRAPHY tabs
            if (activeTab == ArtistProfileTab.ALL_SONGS || activeTab == ArtistProfileTab.DISCOGRAPHY) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.palette.surface2)
                            .border(2.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(18.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (catalogFilter.isEmpty()) {
                                Text(
                                    text = if (activeTab == ArtistProfileTab.ALL_SONGS) {
                                        "Filter ${allSongs.size} songs..."
                                    } else {
                                        "Filter ${allReleases.size} albums & singles..."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.palette.inkMuted
                                )
                            }
                            BasicTextField(
                                value = catalogFilter,
                                onValueChange = { catalogFilter = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall.copy(
                                    color = tokens.palette.ink,
                                    fontWeight = FontWeight.Bold
                                ),
                                cursorBrush = SolidColor(tokens.palette.accent),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (catalogFilter.isNotEmpty()) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Clear",
                                tint = tokens.palette.ink,
                                modifier = Modifier.size(16.dp).clickable { catalogFilter = "" }
                            )
                        }
                    }
                }
            }

            // 5. TAB CONTENT
            when (activeTab) {
                ArtistProfileTab.OVERVIEW -> {
                    if (topTracks.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "TOP SONGS (${allSongs.size} TOTAL)",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = tokens.palette.ink
                                )
                                if (allSongs.size > 8) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFF7CD4FF))
                                            .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                            .clickable { activeTab = ArtistProfileTab.ALL_SONGS }
                                            .padding(horizontal = 9.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "SEE ALL",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = Color(0xFF111111)
                                        )
                                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }

                        if (artistTwoColSongs) {
                            val topPairs = topTracks.take(16).withIndex().toList().chunked(2)
                            itemsIndexed(topPairs, key = { rowIdx, pair -> "art_ov_tr2_${rowIdx}_${pair.first().value.videoId}" }) { _, pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEach { indexed ->
                                        Box(modifier = Modifier.weight(1f)) {
                                            ArtistTrackListRow(
                                                index = indexed.index + 1,
                                                track = indexed.value,
                                                onClick = { onPlayTrack(indexed.value, allSongs) },
                                                onLongClick = { onLongPressTrack(indexed.value) }
                                            )
                                        }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        } else {
                            itemsIndexed(topTracks.take(15), key = { idx, t -> "art_ov_tr_${idx}_${t.videoId}" }) { idx, track ->
                                ArtistTrackListRow(
                                    index = idx + 1,
                                    track = track,
                                    onClick = { onPlayTrack(track, allSongs) },
                                    onLongClick = { onLongPressTrack(track) }
                                )
                            }
                        }
                    }

                    if (albums.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ALBUMS (${albums.size})",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = tokens.palette.ink
                                )
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFFFD84D))
                                        .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                        .clickable { activeTab = ArtistProfileTab.DISCOGRAPHY }
                                        .padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "FULL DISCOGRAPHY",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = Color(0xFF111111)
                                    )
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                itemsIndexed(albums, key = { idx, it -> "art_alb_${idx}_${it.browseId}_${it.title}_${it.year}" }) { _, album ->
                                    CatalogAlbumCard(album = album, onClick = { onOpenAlbum(album) })
                                }
                            }
                        }
                    }

                    val pureEps = singles.filter { it.releaseType.equals("EP", ignoreCase = true) }
                    val pureSingles = singles.filterNot { it.releaseType.equals("EP", ignoreCase = true) }

                    if (pureEps.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "EPs & MINI-ALBUMS (${pureEps.size})",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = tokens.palette.ink
                                )
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFC7B8FF))
                                        .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                        .clickable { activeTab = ArtistProfileTab.DISCOGRAPHY }
                                        .padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "SEE ALL",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = Color(0xFF111111)
                                    )
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                itemsIndexed(pureEps, key = { idx, it -> "art_ep_${idx}_${it.browseId}_${it.title}_${it.year}" }) { _, ep ->
                                    CatalogAlbumCard(album = ep, onClick = { onOpenAlbum(ep) })
                                }
                            }
                        }
                    }

                    if (pureSingles.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "SINGLES (${pureSingles.size})",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = tokens.palette.ink
                                )
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF7CD4FF))
                                        .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                        .clickable { activeTab = ArtistProfileTab.DISCOGRAPHY }
                                        .padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "SEE ALL",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = Color(0xFF111111)
                                    )
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                itemsIndexed(pureSingles, key = { idx, it -> "art_sng_${idx}_${it.browseId}_${it.title}_${it.year}" }) { _, single ->
                                    CatalogAlbumCard(album = single, onClick = { onOpenAlbum(single) })
                                }
                            }
                        }
                    }

                    if (videos.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "MUSIC VIDEOS (${videos.size})",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = tokens.palette.ink
                                )
                                if (videos.size > 4) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFFFF9DE2))
                                            .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                            .clickable { activeTab = ArtistProfileTab.VIDEOS }
                                            .padding(horizontal = 9.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "SEE ALL",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = Color(0xFF111111)
                                        )
                                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                itemsIndexed(videos, key = { idx, it -> "art_vid_${idx}_${it.videoId}".replace("it.videoId", "it.item.videoId") }) { _, entry ->
                                CatalogVideoCard(
                                    video = entry.item,
                                    badgeText = entry.kind.badge,
                                    onClick = { onPlayVideo(entry.item) }
                                )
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
                                itemsIndexed(related, key = { idx, it -> "art_rel_${idx}_${it.browseId}" }) { _, rel ->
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
                }

                ArtistProfileTab.ALL_SONGS -> {
                    item {
                        Text(
                            text = "ALL SONGS (${filteredSongs.size})",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = tokens.palette.ink
                        )
                    }
                    itemsIndexed(filteredSongs, key = { idx, t -> "art_all_tr_${idx}_${t.videoId}" }) { idx, track ->
                        ArtistTrackListRow(
                            index = idx + 1,
                            track = track,
                            onClick = { onPlayTrack(track, filteredSongs) },
                            onLongClick = { onLongPressTrack(track) }
                        )
                    }
                }

                ArtistProfileTab.DISCOGRAPHY -> {
                    item {
                        Text(
                            text = "COMPLETE DISCOGRAPHY (${filteredReleases.size})",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = tokens.palette.ink
                        )
                    }
                    itemsIndexed(filteredReleases.chunked(discogGridCols), key = { idx, row -> "disc_row_${idx}_${row.firstOrNull()?.browseId.orEmpty()}" }) { _, rowReleases ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowReleases.forEach { rel ->
                                CatalogAlbumCard(
                                    album = rel,
                                    onClick = { onOpenAlbum(rel) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat((discogGridCols - rowReleases.size).coerceAtLeast(0)) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                ArtistProfileTab.VIDEOS -> {
                    item {
                        Text(
                            text = "ALL MUSIC VIDEOS (${videos.size})",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = tokens.palette.ink
                        )
                    }
                    itemsIndexed(videos, key = { idx, it -> "art_all_vid_${idx}_${it.videoId}" }) { _, video ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF141620))
                                .border(2.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
                                .clickable { onPlayVideo(video) }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AsyncImage(
                                model = YouTubeCatalogService.upgradeArtworkUrl(video.thumbnailUrl, 480),
                                contentDescription = video.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(110.dp)
                                    .height(64.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF0A0B10))
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = video.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black),
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(video.artist)
                                        val d = formatCatalogDuration(video.durationSec)
                                        if (d.isNotBlank()) append(" · $d")
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                    color = Color(0xFFCCFF00),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(92.dp)) }
        }
        CatalogFloatingNowPlayingBar(
            onDismissParentAndOpenPlayer = onBack,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 720.dp)
        )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ArtistTrackListRow(
    index: Int,
    track: YtMusicItem,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.palette.surface2)
            .border(1.8.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = String.format(Locale.US, "%02d", index),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black
            ),
            color = tokens.palette.inkMuted
        )
        AsyncImage(
            model = YouTubeCatalogService.upgradeArtworkUrl(track.thumbnailUrl, 280),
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
                    val artistLabel = track.artist.trim().ifBlank { "Artist" }
                    append(artistLabel)
                    val cleanAlbum = track.album.trim()
                    val isPlaceholderAlbum = cleanAlbum.isBlank() ||
                        cleanAlbum.equals("Official Audio", ignoreCase = true) ||
                        cleanAlbum.equals("Official Music Video", ignoreCase = true) ||
                        cleanAlbum.equals("Music Video", ignoreCase = true) ||
                        cleanAlbum.equals("Top Song", ignoreCase = true) ||
                        cleanAlbum.equals("YouTube Music", ignoreCase = true) ||
                        cleanAlbum.equals("Single", ignoreCase = true) ||
                        cleanAlbum.equals(track.title, ignoreCase = true) ||
                        cleanAlbum.equals(artistLabel, ignoreCase = true)
                    if (!isPlaceholderAlbum) {
                        append(" · ")
                        append(cleanAlbum)
                    }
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
                .clickable(onClick = onLongClick)
        )
    }
}

@Composable
private fun CatalogAlbumGridCard(
    album: YtAlbumItem,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val coverUrl = remember(album.thumbnailUrl) {
        YouTubeCatalogService.upgradeArtworkUrl(album.thumbnailUrl, 500)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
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
                .aspectRatio(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF14151C))
                .border(1.5.dp, tokens.palette.ink, RoundedCornerShape(8.dp))
        )
        Text(
            text = album.title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
            color = tokens.palette.ink,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = buildString {
                append(album.releaseType.uppercase(Locale.US))
                if (album.year.isNotBlank()) append(" · ${album.year}")
            },
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.5.sp),
            color = tokens.palette.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CatalogAlbumCard(
    album: YtAlbumItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.width(150.dp)
) {
    val tokens = LocalOrngTokens.current
    val coverUrl = remember(album.thumbnailUrl) {
        YouTubeCatalogService.upgradeArtworkUrl(album.thumbnailUrl, 500)
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.palette.surface2)
            .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(9.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        AsyncImage(
            model = coverUrl,
            contentDescription = album.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(9.dp))
                .background(Color(0xFF14151C))
                .border(1.6.dp, tokens.palette.ink, RoundedCornerShape(9.dp))
        )
        Text(
            text = album.title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
            color = tokens.palette.ink,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = if (album.year.isNotBlank()) "${album.releaseType} · ${album.year}" else album.artist.ifBlank { album.releaseType },
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.5.sp),
            color = tokens.palette.inkMuted,
            minLines = 1,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CatalogArtistChipCard(
    artist: YtArtistItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.width(126.dp)
) {
    val tokens = LocalOrngTokens.current
    val avatarUrl = remember(artist.thumbnailUrl) {
        YouTubeCatalogService.upgradeArtworkUrl(artist.thumbnailUrl, 480, portraitFocus = true)
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.palette.surface2)
            .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .widthIn(min = 68.dp, max = 104.dp)
                .fillMaxWidth(0.68f)
                .aspectRatio(1f)
                .clip(CircleShape)
                .background(Color(0xFF14151C))
                .border(2.2.dp, tokens.palette.ink, CircleShape),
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
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = "ARTIST",
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 8.5.sp,
                letterSpacing = 0.8.sp
            ),
            color = tokens.palette.inkMuted,
            maxLines = 1
        )
    }
}

@Composable
fun CatalogVideoCard(
    video: YtMusicItem,
    onClick: () -> Unit,
    badgeText: String = ""
) {
    val tokens = LocalOrngTokens.current
    val thumbUrl = remember(video.thumbnailUrl) {
        YouTubeCatalogService.upgradeArtworkUrl(video.thumbnailUrl, 544)
    }
    val badgeBg = when (badgeText) {
        badgeText -> Color(0xFFCCFF00)
        "PERFORMANCE" -> Color(0xFFFF9DE2)
        "VISUALIZER" -> Color(0xFF7CD4FF)
        else -> Color(0xFFFFD84D)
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
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF0A0B10))
        ) {
            AsyncImage(
                model = thumbUrl,
                contentDescription = video.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (badgeText.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeBg)
                        .border(1.4.dp, Color(0xFF111111), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 8.sp
                        ),
                        color = Color(0xFF111111)
                    )
                }
            }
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
            minLines = 2,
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
