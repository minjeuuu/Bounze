package com.example.orng.online

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import android.view.TextureView
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import coil.compose.AsyncImage
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

data class YtMusicItem(
    val videoId: String,
    val title: String,
    val artist: String,
    val album: String = "YouTube Music",
    val durationSec: Long = 0L,
    val thumbnailUrl: String = "",
    val viewsText: String = "",
    val isVideo: Boolean = false
)

data class YtVideoVariant(
    val id: String,
    val label: String,
    val height: Int,
    val videoUrl: String,
    val audioUrl: String? = null,
    val bitrateKbps: Int = 0,
    val fps: Int = 30,
    val isMuxed: Boolean = true,
    val userAgent: String = YouTubeMusicService.DEFAULT_PLAYBACK_UA
)

data class YtResolvedStreams(
    val videoId: String,
    val audioStreamUrl: String?,
    val videoStreamUrl: String?,
    val title: String = "",
    val artist: String = "",
    val thumbnailUrl: String = "",
    val durationSec: Long = 0L,
    val videoVariants: List<YtVideoVariant> = emptyList(),
    val userAgent: String = YouTubeMusicService.DEFAULT_PLAYBACK_UA
)

/**
 * Pure Native Streaming Engine for BOUNZE! (Zero WebView):
 * - Cleans YouTube titles & channel names for accurate synced lyrics and square album art lookup.
 * - Races verified InnerTube profiles + Piped/Invidious, extracts multi-resolution video variants
 *   (muxed + adaptive HD merged natively in ExoPlayer), and probes URLs with Range: bytes=0-1.
 * - Preserves the winning User-Agent so ExoPlayer never hits 403 rejections.
 */
object YouTubeMusicService {

    internal const val DEFAULT_PLAYBACK_UA =
        "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    private const val CHROME_MOBILE_UA = DEFAULT_PLAYBACK_UA

    private const val ANDROID_VR_UA =
        "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip"

    private const val EMBED_ORIGIN = "https://bounze.app"

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(9, TimeUnit.SECONDS)
            .callTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val fastStreamClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .callTimeout(7, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val pipedHosts = listOf(
        "https://pipedapi.kavin.rocks",
        "https://api.piped.private.coffee",
        "https://pipedapi.adminforge.de",
        "https://pipedapi.leptons.xyz"
    )

    private val invidiousHosts = listOf(
        "https://inv.nadeko.net",
        "https://invidious.nerdvpn.de",
        "https://yewtu.be"
    )

    val moodPresets = listOf(
        "Energize" to "upbeat pop dance hits official audio",
        "Feel good" to "feel good indie pop happy songs",
        "Relax" to "lofi chill beats acoustic relaxing music",
        "Workout" to "high energy workout phonk edm hype mix",
        "Focus" to "instrumental ambient focus study music",
        "Party" to "club party dance remix official audio"
    )

    private val ytUrlRegex = Regex(
        """(?:youtu\.be/|youtube\.com/(?:watch\?.*v=|embed/|shorts/|live/)|music\.youtube\.com/watch\?.*v=)([A-Za-z0-9_-]{11})"""
    )

    private val titleNoiseRegex = Regex(
        """(?i)\s*[\[(]\s*(?:official\s*(?:music\s*)?(?:video|audio|lyric\s*video|visualizer|mv|m/v)|lyric\s*video|lyrics|audio|hd|4k|hq|full\s*audio|color\s*coded\s*lyrics)\s*[\])]"""
    )
    private val trailingPipeNoiseRegex = Regex(
        """(?i)\s*[|｜]\s*(?:official\s*(?:music\s*)?(?:video|audio|mv)|lyrics|audio).*$"""
    )
    private val artistNoiseRegex = Regex(
        """(?i)\s*(?:-\s*topic|vevo|official\s*channel|official)$"""
    )

    fun cleanTrackMetadata(rawTitle: String, rawArtist: String): Pair<String, String> {
        var artist = rawArtist.replace(artistNoiseRegex, "").trim()
        var title = rawTitle
            .replace(titleNoiseRegex, "")
            .replace(trailingPipeNoiseRegex, "")
            .trim()

        val dashParts = title.split(" - ", " — ", " – ", limit = 2)
        if (dashParts.size == 2) {
            val left = dashParts[0].trim()
            val right = dashParts[1].trim()
            if (left.isNotBlank() && right.isNotBlank()) {
                if (artist.isBlank() || artist.equals("YouTube Music", ignoreCase = true) ||
                    left.equals(artist, ignoreCase = true) || artist.contains(left, ignoreCase = true)
                ) {
                    artist = left
                    title = right
                }
            }
        }

        val finalTitle = title.ifBlank { rawTitle.trim().ifBlank { "Untitled Track" } }
        val finalArtist = artist.ifBlank { rawArtist.trim().ifBlank { "YouTube Music" } }
        return finalTitle to finalArtist
    }

    fun extractYouTubeVideoId(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.matches(Regex("^[A-Za-z0-9_-]{11}$"))) return trimmed
        return ytUrlRegex.find(trimmed)?.groupValues?.getOrNull(1)
    }

    suspend fun searchMusic(
        query: String,
        videosOnly: Boolean = false
    ): List<YtMusicItem> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext emptyList()

        extractYouTubeVideoId(clean)?.let { directId ->
            val info = resolveStreams(directId)
            val (cTitle, cArtist) = cleanTrackMetadata(
                info?.title?.ifBlank { "YouTube Track ($directId)" } ?: "YouTube Track ($directId)",
                info?.artist?.ifBlank { "YouTube Music" } ?: "YouTube Music"
            )
            return@withContext listOf(
                YtMusicItem(
                    videoId = directId,
                    title = cTitle,
                    artist = cArtist,
                    album = if (videosOnly) "Music Video" else "YouTube Music",
                    durationSec = info?.durationSec ?: 210L,
                    thumbnailUrl = info?.thumbnailUrl?.ifBlank { "https://i.ytimg.com/vi/$directId/hqdefault.jpg" }
                        ?: "https://i.ytimg.com/vi/$directId/hqdefault.jpg",
                    viewsText = "DIRECT LINK",
                    isVideo = videosOnly
                )
            )
        }

        val innerTubeHits = searchInnerTube(clean, videosOnly)
        if (innerTubeHits.isNotEmpty()) return@withContext innerTubeHits

        val filter = if (videosOnly) "music_videos" else "music_songs"

        for (host in pipedHosts) {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val body = httpGet("$host/search?q=$encoded&filter=$filter")
                ?: httpGet("$host/search?q=$encoded&filter=videos")
                ?: continue
            val parsed = parsePipedSearch(body, videosOnly)
            if (parsed.isNotEmpty()) return@withContext parsed
        }

        for (host in invidiousHosts) {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val body = httpGet("$host/api/v1/search?q=$encoded&type=video") ?: continue
            val parsed = parseInvidiousSearch(body, videosOnly)
            if (parsed.isNotEmpty()) return@withContext parsed
        }

        val itunes = BounzeOnlineService.searchOnlineArtworkAndTags(clean, "")
        itunes.mapIndexed { idx, m ->
            YtMusicItem(
                videoId = "search_${idx}_${m.title.hashCode()}",
                title = m.title,
                artist = m.artist,
                album = m.album,
                durationSec = 205L,
                thumbnailUrl = m.artworkUrl,
                viewsText = m.genre,
                isVideo = videosOnly
            )
        }
    }

    private val ytPlaylistRegex = Regex("""[?&]list=([A-Za-z0-9_-]{10,})""")

    fun extractPlaylistId(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.matches(Regex("^(PL|OLAK|RD|UU|FL)[A-Za-z0-9_-]{8,}$"))) return trimmed
        return ytPlaylistRegex.find(trimmed)?.groupValues?.getOrNull(1)
    }

    suspend fun fetchYouTubePlaylistItems(playlistUrlOrId: String): Pair<String, List<YtMusicItem>> = withContext(Dispatchers.IO) {
        val plId = extractPlaylistId(playlistUrlOrId) ?: return@withContext ("Playlist" to emptyList())

        runCatching {
            val payload = JSONObject().apply {
                put("browseId", if (plId.startsWith("VL")) plId else "VL$plId")
                put(
                    "context",
                    JSONObject().put(
                        "client",
                        JSONObject()
                            .put("clientName", "WEB")
                            .put("clientVersion", "2.20260201.01.00")
                            .put("hl", "en")
                            .put("gl", "US")
                    )
                )
            }
            val body = httpPostJson(
                url = "https://www.youtube.com/youtubei/v1/browse?prettyPrint=false",
                json = payload.toString(),
                userAgent = CHROME_MOBILE_UA
            )
            if (body != null) {
                val root = JSONObject(body)
                val title = root.optJSONObject("metadata")
                    ?.optJSONObject("playlistMetadataRenderer")
                    ?.optString("title")
                    .orEmpty()
                    .ifBlank { "YouTube Playlist" }
                val collected = mutableListOf<YtMusicItem>()
                val seen = mutableSetOf<String>()
                collectPlaylistRenderers(root, seen, collected)
                if (collected.isNotEmpty()) return@withContext (title to collected.take(40))
            }
        }

        for (host in pipedHosts) {
            val body = httpGet("$host/playlists/$plId") ?: continue
            val parsed = runCatching {
                val root = JSONObject(body)
                val title = root.optString("name").ifBlank { "YouTube Playlist" }
                val arr = root.optJSONArray("relatedStreams") ?: return@runCatching null
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val url = o.optString("url")
                        val vid = url.substringAfter("v=", "").substringBefore("&").ifBlank { url.substringAfterLast("/") }
                        if (vid.length !in 8..16) continue
                        val (cTitle, cArtist) = cleanTrackMetadata(
                            o.optString("title").ifBlank { "YouTube Track" },
                            o.optString("uploaderName").ifBlank { "YouTube Music" }
                        )
                        add(
                            YtMusicItem(
                                videoId = vid,
                                title = cTitle,
                                artist = cArtist,
                                album = title,
                                durationSec = o.optLong("duration", 200L),
                                thumbnailUrl = o.optString("thumbnail").ifBlank { "https://i.ytimg.com/vi/$vid/hqdefault.jpg" },
                                viewsText = "PLAYLIST",
                                isVideo = false
                            )
                        )
                    }
                }
                title to list
            }.getOrNull()
            if (parsed != null && parsed.second.isNotEmpty()) return@withContext parsed
        }
        "YouTube Playlist" to emptyList()
    }

    private fun collectPlaylistRenderers(
        node: Any?,
        seenIds: MutableSet<String>,
        out: MutableList<YtMusicItem>
    ) {
        if (out.size >= 40 || node == null) return
        when (node) {
            is JSONObject -> {
                val vr = node.optJSONObject("playlistVideoRenderer") ?: node.optJSONObject("videoRenderer")
                if (vr != null) {
                    val vid = vr.optString("videoId").trim()
                    if (vid.length == 11 && seenIds.add(vid)) {
                        val rawTitle = extractYtText(vr.optJSONObject("title")).trim()
                        if (rawTitle.isNotBlank()) {
                            val rawArtist = extractYtText(vr.optJSONObject("shortBylineText"))
                                .ifBlank { extractYtText(vr.optJSONObject("ownerText")) }
                                .ifBlank { "YouTube Music" }
                            val (cTitle, cArtist) = cleanTrackMetadata(rawTitle, rawArtist)
                            val durText = extractYtText(vr.optJSONObject("lengthText"))
                            val thumb = extractBestThumbnail(vr.optJSONObject("thumbnail"))
                                .ifBlank { "https://i.ytimg.com/vi/$vid/hqdefault.jpg" }
                            out.add(
                                YtMusicItem(
                                    videoId = vid,
                                    title = cTitle,
                                    artist = cArtist,
                                    album = "YouTube Playlist",
                                    durationSec = parseDurationTextToSec(durText),
                                    thumbnailUrl = thumb,
                                    viewsText = "PLAYLIST",
                                    isVideo = false
                                )
                            )
                        }
                    }
                    return
                }
                val keys = node.keys()
                while (keys.hasNext() && out.size < 40) {
                    collectPlaylistRenderers(node.opt(keys.next()), seenIds, out)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    if (out.size >= 40) break
                    collectPlaylistRenderers(node.opt(i), seenIds, out)
                }
            }
        }
    }

    suspend fun fetchPersonalizedAlgorithmMix(
        mixType: String,
        seedArtists: List<String>,
        seedTitles: List<String>
    ): List<YtMusicItem> = withContext(Dispatchers.IO) {
        val cleanArtists = seedArtists
            .map { it.split("·", "•", ",").firstOrNull()?.trim().orEmpty() }
            .filter { it.length >= 2 && !it.equals("Unknown Artist", ignoreCase = true) && !it.equals("YouTube Music", ignoreCase = true) }
            .distinct()
        val seedA = cleanArtists.firstOrNull()
        val seedB = cleanArtists.getOrNull(1)
        val seedTitle = seedTitles.firstOrNull { it.length >= 3 }

        val query = when (mixType) {
            "QUICK_PICKS" -> when {
                seedA != null && seedB != null -> "$seedA $seedB similar songs official audio"
                seedA != null -> "$seedA top tracks mix official audio"
                else -> "trending indie pop rnb official audio 2026"
            }
            "DEEP_CUTS" -> when {
                seedA != null -> "$seedA rare live session b-sides remix audio"
                seedTitle != null -> "$seedTitle acoustic remix session"
                else -> "underground electronic soul vinyl mix audio"
            }
            else -> when {
                seedA != null && seedTitle != null -> "$seedA $seedTitle radio mix official audio"
                seedA != null -> "$seedA radio mix playlist official audio"
                else -> "personalized pop chill vibes official audio mix"
            }
        }
        searchMusic(query, videosOnly = false)
    }

    suspend fun fetchMoodMix(mood: String): List<YtMusicItem> {
        val q = moodPresets.firstOrNull { it.first.equals(mood, ignoreCase = true) }?.second
            ?: "$mood music official audio"
        return searchMusic(q, videosOnly = false)
    }

    suspend fun fetchNewMusicVideos(): List<YtMusicItem> {
        return searchMusic("official music video 2026 pop hits", videosOnly = true)
    }

    suspend fun fetchGenreRadio(genre: String): List<YtMusicItem> {
        return searchMusic("$genre official songs mix", videosOnly = false)
    }

    /**
     * Resolves ad-free direct audio & multi-quality video URLs for native ExoPlayer,
     * probes candidates with a 2-byte Range request, preserves the matching User-Agent,
     * cleans track metadata, and upgrades artwork to square album art when available.
     */
    suspend fun resolveStreams(videoId: String): YtResolvedStreams? = withContext(Dispatchers.IO) {
        if (videoId.isBlank() || videoId.startsWith("search_")) return@withContext null

        val resolved = withTimeoutOrNull(8500L) {
            coroutineScope {
                val winner = Channel<YtResolvedStreams>(capacity = Channel.UNLIMITED)
                var unverifiedFallback: YtResolvedStreams? = null
                val jobs = buildList {
                    playerProfiles.forEach { profile ->
                        add(launch {
                            val parsed = resolveViaInnerTubeProfile(videoId, profile) ?: return@launch
                            if (unverifiedFallback == null) unverifiedFallback = parsed
                            val audioOk = parsed.audioStreamUrl?.let { isStreamPlayable(it, profile.userAgent) } == true
                            val primaryVideoUrl = parsed.videoVariants.firstOrNull()?.videoUrl ?: parsed.videoStreamUrl
                            val videoOk = primaryVideoUrl?.let { isStreamPlayable(it, profile.userAgent) } == true
                            if (audioOk || videoOk) {
                                winner.trySend(
                                    parsed.copy(
                                        audioStreamUrl = if (audioOk) parsed.audioStreamUrl else if (videoOk) primaryVideoUrl else null,
                                        videoStreamUrl = if (videoOk) primaryVideoUrl else parsed.videoStreamUrl
                                    )
                                )
                            }
                        })
                    }
                    pipedHosts.take(3).forEach { host ->
                        add(launch {
                            val body = httpGet("$host/streams/$videoId", fast = true) ?: return@launch
                            val parsed = parsePipedStreams(videoId, body) ?: return@launch
                            if (unverifiedFallback == null) unverifiedFallback = parsed
                            val audioOk = parsed.audioStreamUrl?.let { isStreamPlayable(it, CHROME_MOBILE_UA) } == true
                            val videoOk = parsed.videoStreamUrl?.let { isStreamPlayable(it, CHROME_MOBILE_UA) } == true
                            if (audioOk || videoOk) winner.trySend(parsed)
                        })
                    }
                    invidiousHosts.take(2).forEach { host ->
                        add(launch {
                            val body = httpGet("$host/api/v1/videos/$videoId", fast = true) ?: return@launch
                            val parsed = parseInvidiousStreams(videoId, body) ?: return@launch
                            if (unverifiedFallback == null) unverifiedFallback = parsed
                            val audioOk = parsed.audioStreamUrl?.let { isStreamPlayable(it, CHROME_MOBILE_UA) } == true
                            val videoOk = parsed.videoStreamUrl?.let { isStreamPlayable(it, CHROME_MOBILE_UA) } == true
                            if (audioOk || videoOk) winner.trySend(parsed)
                        })
                    }
                }
                val watcher = launch {
                    jobs.forEach { it.join() }
                    winner.close()
                }
                val firstValid = winner.receiveCatching().getOrNull() ?: unverifiedFallback
                watcher.cancel()
                jobs.forEach { it.cancel() }
                firstValid
            }
        } ?: return@withContext null

        val (cTitle, cArtist) = cleanTrackMetadata(resolved.title, resolved.artist)

        val bestSquareArt = withTimeoutOrNull(1800L) {
            runCatching {
                BounzeOnlineService.searchOnlineArtworkAndTags(cTitle, cArtist)
                    .firstOrNull { it.artworkUrl.startsWith("http") }
                    ?.artworkUrl
            }.getOrNull()
        }

        resolved.copy(
            title = cTitle,
            artist = cArtist,
            thumbnailUrl = bestSquareArt ?: resolved.thumbnailUrl.ifBlank { "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" }
        )
    }

    private fun isStreamPlayable(url: String, userAgent: String): Boolean = runCatching {
        if (!url.startsWith("http")) return false
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .header("Range", "bytes=0-1")
            .get()
            .build()
        fastStreamClient.newCall(req).execute().use { resp ->
            resp.code == 200 || resp.code == 206
        }
    }.getOrDefault(false)

    suspend fun findVideoIdForTrack(title: String, artist: String): YtMusicItem? {
        val cleanArtist = artist.takeIf { it.isNotBlank() && !it.equals("Unknown Artist", ignoreCase = true) }.orEmpty()
        val audioHits = searchMusic("$cleanArtist $title official audio".trim(), videosOnly = false)
        return audioHits.firstOrNull { !it.videoId.startsWith("search_") }
            ?: searchMusic("$cleanArtist $title official music video".trim(), videosOnly = true)
                .firstOrNull { !it.videoId.startsWith("search_") }
    }

    private fun searchInnerTube(query: String, videosOnly: Boolean): List<YtMusicItem> {
        val payload = JSONObject().apply {
            put("query", if (videosOnly) "$query official video" else "$query official audio")
            put("params", "EgIQAQ%3D%3D")
            put(
                "context",
                JSONObject().put(
                    "client",
                    JSONObject()
                        .put("clientName", "WEB")
                        .put("clientVersion", "2.20260201.01.00")
                        .put("hl", "en")
                        .put("gl", "US")
                )
            )
        }
        val body = httpPostJson(
            url = "https://www.youtube.com/youtubei/v1/search?prettyPrint=false",
            json = payload.toString(),
            userAgent = CHROME_MOBILE_UA
        ) ?: return emptyList()

        return runCatching {
            val root = JSONObject(body)
            val collected = mutableListOf<YtMusicItem>()
            val seenIds = mutableSetOf<String>()
            collectVideoRenderers(root, videosOnly, seenIds, collected)
            collected.take(24)
        }.getOrDefault(emptyList())
    }

    private fun collectVideoRenderers(
        node: Any?,
        videosOnly: Boolean,
        seenIds: MutableSet<String>,
        out: MutableList<YtMusicItem>
    ) {
        if (out.size >= 24 || node == null) return
        when (node) {
            is JSONObject -> {
                val vr = node.optJSONObject("videoRenderer")
                if (vr != null) {
                    val vid = vr.optString("videoId").trim()
                    if (vid.length == 11 && seenIds.add(vid)) {
                        val rawTitle = extractYtText(vr.optJSONObject("title")).trim()
                        if (rawTitle.isNotBlank()) {
                            val rawArtist = extractYtText(vr.optJSONObject("ownerText"))
                                .ifBlank { extractYtText(vr.optJSONObject("longBylineText")) }
                                .ifBlank { "YouTube Music" }
                            val (cTitle, cArtist) = cleanTrackMetadata(rawTitle, rawArtist)
                            val durText = extractYtText(vr.optJSONObject("lengthText"))
                            val viewsText = extractYtText(vr.optJSONObject("shortViewCountText"))
                                .ifBlank { extractYtText(vr.optJSONObject("viewCountText")) }
                            val thumb = extractBestThumbnail(vr.optJSONObject("thumbnail"))
                                .ifBlank { "https://i.ytimg.com/vi/$vid/hqdefault.jpg" }
                            out.add(
                                YtMusicItem(
                                    videoId = vid,
                                    title = cTitle,
                                    artist = cArtist,
                                    album = if (videosOnly) "Music Video" else "YouTube Music",
                                    durationSec = parseDurationTextToSec(durText),
                                    thumbnailUrl = thumb,
                                    viewsText = viewsText,
                                    isVideo = videosOnly
                                )
                            )
                        }
                    }
                    return
                }
                val keys = node.keys()
                while (keys.hasNext() && out.size < 24) {
                    collectVideoRenderers(node.opt(keys.next()), videosOnly, seenIds, out)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    if (out.size >= 24) break
                    collectVideoRenderers(node.opt(i), videosOnly, seenIds, out)
                }
            }
        }
    }

    private fun extractYtText(obj: JSONObject?): String {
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

    private fun extractBestThumbnail(obj: JSONObject?): String {
        val arr = obj?.optJSONArray("thumbnails") ?: return ""
        var best = ""
        var bestWidth = -1
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val url = item.optString("url").orEmpty()
            val w = item.optInt("width", 0)
            if (url.startsWith("http") && w >= bestWidth) {
                bestWidth = w
                best = url
            }
        }
        return best
    }

    private fun parseDurationTextToSec(text: String): Long {
        val parts = text.trim().split(":").mapNotNull { it.toLongOrNull() }
        return when (parts.size) {
            2 -> parts[0] * 60L + parts[1]
            3 -> parts[0] * 3600L + parts[1] * 60L + parts[2]
            else -> 210L
        }
    }

    private data class InnerTubeClientProfile(
        val clientName: String,
        val clientVersion: String,
        val clientIdHeader: String,
        val userAgent: String,
        val extraFields: Map<String, Any> = emptyMap(),
        val includeThirdPartyEmbed: Boolean = false
    )

    private val playerProfiles = listOf(
        InnerTubeClientProfile(
            clientName = "ANDROID_VR",
            clientVersion = "1.60.19",
            clientIdHeader = "28",
            userAgent = ANDROID_VR_UA,
            extraFields = mapOf("deviceMake" to "Oculus", "deviceModel" to "Quest 3", "osName" to "Android", "osVersion" to "12L")
        ),
        InnerTubeClientProfile(
            clientName = "IOS",
            clientVersion = "21.26.4",
            clientIdHeader = "5",
            userAgent = "com.google.ios.youtube/21.26.4 (iPhone16,2; U; CPU iOS 18_1_0 like Mac OS X;)",
            extraFields = mapOf("deviceMake" to "Apple", "deviceModel" to "iPhone16,2", "osName" to "iPhone", "osVersion" to "18.1.0.22B83")
        ),
        InnerTubeClientProfile(
            clientName = "ANDROID_MUSIC",
            clientVersion = "7.19.52",
            clientIdHeader = "21",
            userAgent = "com.google.android.apps.youtube.music/7.19.52 (Linux; U; Android 14) gzip",
            extraFields = mapOf("androidSdkVersion" to 34, "osName" to "Android", "osVersion" to "14")
        ),
        InnerTubeClientProfile(
            clientName = "WEB_EMBEDDED_PLAYER",
            clientVersion = "1.20260201.01.00",
            clientIdHeader = "56",
            userAgent = CHROME_MOBILE_UA,
            includeThirdPartyEmbed = true
        ),
        InnerTubeClientProfile(
            clientName = "TVHTML5_SIMPLY_EMBEDDED_PLAYER",
            clientVersion = "2.0",
            clientIdHeader = "85",
            userAgent = CHROME_MOBILE_UA,
            includeThirdPartyEmbed = true
        )
    )

    private fun resolveViaInnerTubeProfile(videoId: String, profile: InnerTubeClientProfile): YtResolvedStreams? {
        val clientObj = JSONObject()
            .put("clientName", profile.clientName)
            .put("clientVersion", profile.clientVersion)
            .put("hl", "en")
            .put("gl", "US")
        profile.extraFields.forEach { (k, v) -> clientObj.put(k, v) }

        val contextObj = JSONObject().put("client", clientObj)
        if (profile.includeThirdPartyEmbed) {
            contextObj.put("thirdParty", JSONObject().put("embedUrl", "$EMBED_ORIGIN/"))
        }

        val payload = JSONObject()
            .put("videoId", videoId)
            .put("contentCheckOk", true)
            .put("racyCheckOk", true)
            .put("context", contextObj)

        val headers = mutableMapOf(
            "X-YouTube-Client-Name" to profile.clientIdHeader,
            "X-YouTube-Client-Version" to profile.clientVersion
        )
        if (profile.includeThirdPartyEmbed) {
            headers["Referer"] = "$EMBED_ORIGIN/"
            headers["Origin"] = EMBED_ORIGIN
        }

        val body = httpPostJson(
            url = "https://www.youtube.com/youtubei/v1/player?prettyPrint=false",
            json = payload.toString(),
            userAgent = profile.userAgent,
            extraHeaders = headers,
            fast = true
        ) ?: return null

        val parsed = parseInnerTubePlayer(videoId, body, profile.userAgent)
        return parsed?.takeIf {
            !it.audioStreamUrl.isNullOrBlank() ||
                !it.videoStreamUrl.isNullOrBlank() ||
                it.videoVariants.isNotEmpty()
        }
    }

    private fun parseInnerTubePlayer(
        videoId: String,
        body: String,
        userAgent: String
    ): YtResolvedStreams? = runCatching {
        val root = JSONObject(body)
        val details = root.optJSONObject("videoDetails")
        val streaming = root.optJSONObject("streamingData") ?: return@runCatching null

        var bestAudio: String? = null
        var bestAudioScore = -1
        val muxedVariants = mutableListOf<YtVideoVariant>()
        val adaptiveVideoRaw = mutableListOf<YtVideoVariant>()

        val formats = streaming.optJSONArray("formats")
        if (formats != null) {
            for (i in 0 until formats.length()) {
                val f = formats.optJSONObject(i) ?: continue
                val url = f.optString("url").trim()
                if (!url.startsWith("http")) continue
                val mime = f.optString("mimeType").lowercase()
                val height = f.optInt("height", 360).coerceAtLeast(144)
                val fps = f.optInt("fps", 30)
                val bitrateKbps = (f.optInt("bitrate", 0) / 1000).coerceAtLeast(0)
                val label = buildString {
                    append("${height}p")
                    if (fps >= 50) append("60")
                }
                if (mime.contains("mp4") || mime.contains("webm")) {
                    muxedVariants.add(
                        YtVideoVariant(
                            id = "mux_${height}_${fps}_$i",
                            label = label,
                            height = height,
                            videoUrl = url,
                            audioUrl = null,
                            bitrateKbps = bitrateKbps,
                            fps = fps,
                            isMuxed = true,
                            userAgent = userAgent
                        )
                    )
                }
            }
        }

        val adaptive = streaming.optJSONArray("adaptiveFormats")
        if (adaptive != null) {
            for (i in 0 until adaptive.length()) {
                val f = adaptive.optJSONObject(i) ?: continue
                val url = f.optString("url").trim()
                if (!url.startsWith("http")) continue
                val mime = f.optString("mimeType").lowercase()
                val bitrate = f.optInt("bitrate", 0)
                if (mime.startsWith("audio/")) {
                    val bonus = if (mime.contains("mp4") || mime.contains("m4a")) 60000 else 0
                    if (bitrate + bonus > bestAudioScore) {
                        bestAudioScore = bitrate + bonus
                        bestAudio = url
                    }
                } else if (mime.startsWith("video/") && (mime.contains("mp4") || mime.contains("webm"))) {
                    val height = f.optInt("height", 0)
                    if (height in 240..2160) {
                        val fps = f.optInt("fps", 30)
                        val isH264 = mime.contains("avc1") || mime.contains("mp4")
                        val label = buildString {
                            append("${height}p")
                            if (fps >= 50) append("60")
                            if (height >= 1080) append(" HD")
                        }
                        adaptiveVideoRaw.add(
                            YtVideoVariant(
                                id = "adp_${height}_${fps}_${if (isH264) "mp4" else "webm"}_$i",
                                label = label,
                                height = height,
                                videoUrl = url,
                                audioUrl = null,
                                bitrateKbps = (bitrate / 1000).coerceAtLeast(0),
                                fps = fps,
                                isMuxed = false,
                                userAgent = userAgent
                            )
                        )
                    }
                }
            }
        }

        val sortedMuxed = muxedVariants.sortedByDescending { it.height * 10 + it.bitrateKbps }
        if (bestAudio == null) bestAudio = sortedMuxed.firstOrNull()?.videoUrl

        // Pair adaptive HD video-only streams with bestAudio for native ExoPlayer MergingMediaSource
        val mergedAdaptive = if (!bestAudio.isNullOrBlank()) {
            adaptiveVideoRaw
                .sortedByDescending {
                    val mp4Bonus = if (it.id.contains("mp4")) 5000 else 0
                    it.height * 100 + it.fps * 10 + mp4Bonus
                }
                .distinctBy { it.height }
                .map { it.copy(audioUrl = bestAudio) }
        } else {
            emptyList()
        }

        val allVariants = (mergedAdaptive + sortedMuxed)
            .sortedByDescending { it.height * 1000 + (if (it.isMuxed) 200 else 0) + it.bitrateKbps }
            .distinctBy { "${it.height}_${it.isMuxed}" }
            .take(6)

        val hls = streaming.optString("hlsManifestUrl").takeIf { it.startsWith("http") }
        val primaryVideo = sortedMuxed.firstOrNull()?.videoUrl ?: allVariants.firstOrNull()?.videoUrl ?: hls

        YtResolvedStreams(
            videoId = videoId,
            audioStreamUrl = bestAudio,
            videoStreamUrl = primaryVideo,
            title = details?.optString("title").orEmpty(),
            artist = details?.optString("author").orEmpty(),
            thumbnailUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
            durationSec = details?.optString("lengthSeconds")?.toLongOrNull() ?: 0L,
            videoVariants = allVariants,
            userAgent = userAgent
        )
    }.getOrNull()

    private fun parsePipedSearch(body: String, videosOnly: Boolean): List<YtMusicItem> = runCatching {
        val root = JSONObject(body)
        val items = root.optJSONArray("items") ?: return@runCatching emptyList()
        buildList {
            for (i in 0 until items.length()) {
                val o = items.optJSONObject(i) ?: continue
                val url = o.optString("url")
                val vid = url.substringAfter("v=", "").substringBefore("&")
                    .ifBlank { url.substringAfterLast("/") }
                if (vid.length !in 8..16) continue
                val rawTitle = o.optString("title").trim()
                if (rawTitle.isBlank()) continue
                val rawArtist = o.optString("uploaderName").trim().ifBlank { "YouTube Music" }
                val (cTitle, cArtist) = cleanTrackMetadata(rawTitle, rawArtist)
                val dur = o.optLong("duration", 0L).coerceAtLeast(0L)
                val thumb = o.optString("thumbnail").trim()
                    .ifBlank { "https://i.ytimg.com/vi/$vid/hqdefault.jpg" }
                val views = o.optLong("views", -1L)
                add(
                    YtMusicItem(
                        videoId = vid,
                        title = cTitle,
                        artist = cArtist,
                        album = if (videosOnly) "Music Video" else "YouTube Music",
                        durationSec = dur,
                        thumbnailUrl = thumb,
                        viewsText = formatViews(views),
                        isVideo = videosOnly
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun parseInvidiousSearch(body: String, videosOnly: Boolean): List<YtMusicItem> = runCatching {
        val arr = JSONArray(body)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val vid = o.optString("videoId").trim()
                if (vid.length !in 8..16) continue
                val rawTitle = o.optString("title").trim()
                if (rawTitle.isBlank()) continue
                val rawArtist = o.optString("author").trim().ifBlank { "YouTube Music" }
                val (cTitle, cArtist) = cleanTrackMetadata(rawTitle, rawArtist)
                val dur = o.optLong("lengthSeconds", 0L).coerceAtLeast(0L)
                val views = o.optLong("viewCount", -1L)
                add(
                    YtMusicItem(
                        videoId = vid,
                        title = cTitle,
                        artist = cArtist,
                        album = if (videosOnly) "Music Video" else "YouTube Music",
                        durationSec = dur,
                        thumbnailUrl = "https://i.ytimg.com/vi/$vid/hqdefault.jpg",
                        viewsText = formatViews(views),
                        isVideo = videosOnly
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun parsePipedStreams(videoId: String, body: String): YtResolvedStreams? = runCatching {
        val root = JSONObject(body)
        val audioArr = root.optJSONArray("audioStreams")
        var bestAudio: String? = null
        var bestBitrate = -1
        if (audioArr != null) {
            for (i in 0 until audioArr.length()) {
                val s = audioArr.optJSONObject(i) ?: continue
                val url = s.optString("url").trim()
                val mime = s.optString("mimeType").lowercase()
                val bitrate = s.optInt("bitrate", 0)
                if (url.startsWith("http") && (mime.contains("mp4") || mime.contains("m4a") || mime.contains("webm"))) {
                    val bonus = if (mime.contains("mp4") || mime.contains("m4a")) 50000 else 0
                    if (bitrate + bonus > bestBitrate) {
                        bestBitrate = bitrate + bonus
                        bestAudio = url
                    }
                }
            }
        }
        val hls = root.optString("hls").takeIf { it.startsWith("http") }
        val videoArr = root.optJSONArray("videoStreams")
        val variants = mutableListOf<YtVideoVariant>()
        if (videoArr != null) {
            for (i in 0 until videoArr.length()) {
                val s = videoArr.optJSONObject(i) ?: continue
                val url = s.optString("url").trim()
                val videoOnly = s.optBoolean("videoOnly", true)
                val height = s.optInt("height", 360)
                val fps = s.optInt("fps", 30)
                val bitrateKbps = (s.optInt("bitrate", 0) / 1000).coerceAtLeast(0)
                if (url.startsWith("http") && (!videoOnly || !bestAudio.isNullOrBlank())) {
                    variants.add(
                        YtVideoVariant(
                            id = "piped_${height}_${if (videoOnly) "adp" else "mux"}_$i",
                            label = "${height}p${if (fps >= 50) "60" else ""}",
                            height = height,
                            videoUrl = url,
                            audioUrl = if (videoOnly) bestAudio else null,
                            bitrateKbps = bitrateKbps,
                            fps = fps,
                            isMuxed = !videoOnly,
                            userAgent = CHROME_MOBILE_UA
                        )
                    )
                }
            }
        }
        val sortedVariants = variants
            .sortedByDescending { it.height * 100 + (if (it.isMuxed) 50 else 0) + it.bitrateKbps }
            .distinctBy { "${it.height}_${it.isMuxed}" }
            .take(6)
        val bestMuxed = sortedVariants.firstOrNull { it.isMuxed }?.videoUrl
        YtResolvedStreams(
            videoId = videoId,
            audioStreamUrl = bestAudio ?: bestMuxed,
            videoStreamUrl = bestMuxed ?: sortedVariants.firstOrNull()?.videoUrl ?: hls,
            title = root.optString("title"),
            artist = root.optString("uploader"),
            thumbnailUrl = root.optString("thumbnailUrl").ifBlank { "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" },
            durationSec = root.optLong("duration", 0L),
            videoVariants = sortedVariants,
            userAgent = CHROME_MOBILE_UA
        )
    }.getOrNull()

    private fun parseInvidiousStreams(videoId: String, body: String): YtResolvedStreams? = runCatching {
        val root = JSONObject(body)
        val adaptive = root.optJSONArray("adaptiveFormats")
        var bestAudio: String? = null
        var bestBitrate = -1
        if (adaptive != null) {
            for (i in 0 until adaptive.length()) {
                val f = adaptive.optJSONObject(i) ?: continue
                val type = f.optString("type").lowercase()
                val url = f.optString("url").trim()
                val bitrate = f.optString("bitrate").toIntOrNull() ?: 0
                if (type.startsWith("audio/") && url.startsWith("http") && bitrate > bestBitrate) {
                    bestBitrate = bitrate
                    bestAudio = url
                }
            }
        }
        val formats = root.optJSONArray("formatStreams")
        val variants = mutableListOf<YtVideoVariant>()
        if (formats != null) {
            for (i in 0 until formats.length()) {
                val f = formats.optJSONObject(i) ?: continue
                val url = f.optString("url").trim()
                val res = f.optString("resolution").filter { it.isDigit() }.toIntOrNull() ?: 360
                if (url.startsWith("http")) {
                    variants.add(
                        YtVideoVariant(
                            id = "inv_${res}_$i",
                            label = "${res}p",
                            height = res,
                            videoUrl = url,
                            audioUrl = null,
                            bitrateKbps = 0,
                            fps = 30,
                            isMuxed = true,
                            userAgent = CHROME_MOBILE_UA
                        )
                    )
                }
            }
        }
        val sortedVariants = variants.sortedByDescending { it.height }.distinctBy { it.height }
        val hls = root.optString("hlsUrl").takeIf { it.startsWith("http") }
        YtResolvedStreams(
            videoId = videoId,
            audioStreamUrl = bestAudio ?: sortedVariants.firstOrNull()?.videoUrl,
            videoStreamUrl = sortedVariants.firstOrNull()?.videoUrl ?: hls,
            title = root.optString("title"),
            artist = root.optString("author"),
            thumbnailUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
            durationSec = root.optLong("lengthSeconds", 0L),
            videoVariants = sortedVariants,
            userAgent = CHROME_MOBILE_UA
        )
    }.getOrNull()

    private fun formatViews(views: Long): String = when {
        views < 0 -> ""
        views >= 1_000_000_000 -> String.format(Locale.US, "%.1fB views", views / 1_000_000_000.0)
        views >= 1_000_000 -> String.format(Locale.US, "%.1fM views", views / 1_000_000.0)
        views >= 1_000 -> String.format(Locale.US, "%.1fK views", views / 1_000.0)
        else -> "$views views"
    }

    private fun httpGet(url: String, fast: Boolean = false): String? = runCatching {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", CHROME_MOBILE_UA)
            .header("Accept", "application/json")
            .get()
            .build()
        val http = if (fast) fastStreamClient else client
        http.newCall(req).execute().use { resp ->
            if (resp.isSuccessful) resp.body?.string() else null
        }
    }.getOrNull()

    private fun httpPostJson(
        url: String,
        json: String,
        userAgent: String,
        extraHeaders: Map<String, String> = emptyMap(),
        fast: Boolean = false
    ): String? = runCatching {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .header("Accept", "application/json")
            .header("Origin", "https://www.youtube.com")
            .header("Referer", "https://www.youtube.com/")
            .post(json.toRequestBody(jsonMediaType))
        extraHeaders.forEach { (k, v) -> builder.header(k, v) }
        val http = if (fast) fastStreamClient else client
        http.newCall(builder.build()).execute().use { resp ->
            if (resp.isSuccessful) resp.body?.string() else null
        }
    }.getOrNull()
}

private enum class NativeScaleMode(val tag: String) {
    FIT("FIT"),
    FILL("FILL"),
    ZOOM("ZOOM")
}

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

private fun applySystemFullscreen(activity: Activity?, enable: Boolean, landscape: Boolean) {
    if (activity == null) return
    val window = activity.window
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    if (enable) {
        controller.hide(WindowInsetsCompat.Type.systemBars())
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        activity.requestedOrientation = if (landscape) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    } else {
        controller.show(WindowInsetsCompat.Type.systemBars())
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }
}

private fun formatNativeClock(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.US, "%02d:%02d", m, s)
    }
}

/**
 * 100% Native Media3 ExoPlayer Stage for BOUNZE! (ZERO WebView, ZERO HTML, ZERO iframe):
 * - Hardware-accelerated TextureView surface with seamless zero-buffer Fullscreen Dialog handover.
 * - Supports online multi-quality video (1080p/720p/480p/360p via MergingMediaSource & Progressive),
 *   Audio-Deck mode with Neo-Brutalist visualizer, and offline downloaded MP4 files.
 * - Full gesture suite: double-tap +/-10s seek ripples, swipe brightness/volume, pinch aspect zoom,
 *   lock screen, speed control, loop toggle, live telemetry HUD, and automatic failover.
 */
@OptIn(UnstableApi::class)
@Composable
fun AdFreeYouTubeVideoStage(
    videoId: String?,
    directVideoUrl: String? = null,
    trackTitle: String,
    trackArtist: String,
    onCloseVideo: () -> Unit,
    onDownloadVideo: ((resolvedId: String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val hostActivity = remember(context) { context.findHostActivity() }

    val cleanInputId = videoId?.takeIf { it.isNotBlank() && !it.startsWith("search_") }
    val (cleanTitle, cleanArtist) = remember(trackTitle, trackArtist) {
        YouTubeMusicService.cleanTrackMetadata(trackTitle, trackArtist)
    }

    var resolvedVideoId by remember(cleanInputId, trackTitle, trackArtist) { mutableStateOf(cleanInputId) }
    var resolvedStreams by remember(cleanInputId, trackTitle, trackArtist) { mutableStateOf<YtResolvedStreams?>(null) }
    var localOfflineFile by remember(cleanInputId) {
        mutableStateOf(cleanInputId?.let { OfflineMediaDownloader.getLocalVideoFile(context, it) })
    }
    var resolving by remember(cleanInputId, trackTitle, trackArtist) { mutableStateOf(true) }
    var reloadNonce by remember { mutableIntStateOf(0) }

    // Playback & View Modes
    var audioOnlyMode by remember(cleanInputId, trackTitle) { mutableStateOf(false) }
    var selectedVariantIndex by remember(cleanInputId, trackTitle) { mutableIntStateOf(0) }
    var isFullscreen by remember { mutableStateOf(false) }
    var preferLandscapeFullscreen by remember { mutableStateOf(true) }
    var scaleMode by remember { mutableStateOf(NativeScaleMode.FIT) }
    var isHudVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var isLooping by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var showQualityMenu by remember { mutableStateOf(false) }
    var showTelemetry by remember { mutableStateOf(false) }

    // Live ExoPlayer State
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var bufferedMs by remember { mutableLongStateOf(0L) }
    var videoWidth by remember { mutableIntStateOf(16) }
    var videoHeight by remember { mutableIntStateOf(9) }
    var isUserScrubbing by remember { mutableStateOf(false) }
    var scrubPreviewMs by remember { mutableLongStateOf(0L) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Gesture Feedback Overlay State
    var gestureHudText by remember { mutableStateOf<String?>(null) }
    var gestureHudIcon by remember { mutableStateOf<ImageVector?>(null) }
    var gestureHudNonce by remember { mutableIntStateOf(0) }
    var hudInteractionNonce by remember { mutableIntStateOf(0) }

    var currentBrightness by remember {
        mutableFloatStateOf(
            hostActivity?.window?.attributes?.screenBrightness?.takeIf { it > 0f } ?: 0.72f
        )
    }

    val exoPlayer = remember(context) {
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 10_000,
                /* maxBufferMs = */ 45_000,
                /* bufferForPlaybackMs = */ 1_200,
                /* bufferForPlaybackAfterRebufferMs = */ 2_500
            )
            .build()
        ExoPlayer.Builder(context)
            .setLoadControl(loadControl)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                /* handleAudioFocus = */ true
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
    }

    fun showGestureFeedback(text: String, icon: ImageVector) {
        gestureHudText = text
        gestureHudIcon = icon
        gestureHudNonce++
    }

    fun touchHud() {
        isHudVisible = true
        hudInteractionNonce++
    }

    // Build & prepare native MediaSource whenever stream, quality, or audio-only toggles
    fun prepareNativeMedia(preservePosition: Boolean) {
        val resumePos = if (preservePosition) exoPlayer.currentPosition.coerceAtLeast(0L) else 0L
        errorMessage = null

        val offlineFile = localOfflineFile
        if (offlineFile != null && offlineFile.exists()) {
            val dataSourceFactory = DefaultDataSource.Factory(context)
            val source = ProgressiveMediaSource.Factory(dataSourceFactory)
                .createMediaSource(MediaItem.fromUri(Uri.fromFile(offlineFile)))
            exoPlayer.setMediaSource(source, resumePos)
            exoPlayer.repeatMode = if (isLooping) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            exoPlayer.playbackParameters = PlaybackParameters(playbackSpeed)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
            return
        }

        val streams = resolvedStreams
        val activeUserAgent = streams?.userAgent ?: YouTubeMusicService.DEFAULT_PLAYBACK_UA
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(activeUserAgent)
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(10_000)
            .setReadTimeoutMs(12_000)

        if (audioOnlyMode) {
            val audioUrl = streams?.audioStreamUrl ?: directVideoUrl ?: streams?.videoStreamUrl
            if (audioUrl.isNullOrBlank()) {
                errorMessage = "No playable native audio stream found"
                isBuffering = false
                return
            }
            val source = DefaultMediaSourceFactory(httpFactory)
                .createMediaSource(MediaItem.fromUri(Uri.parse(audioUrl)))
            exoPlayer.setMediaSource(source, resumePos)
            exoPlayer.repeatMode = if (isLooping) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            exoPlayer.playbackParameters = PlaybackParameters(playbackSpeed)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
            return
        }

        val variants = streams?.videoVariants.orEmpty()
        val chosenVariant = variants.getOrNull(selectedVariantIndex) ?: variants.firstOrNull()
        val fallbackDirect = directVideoUrl?.takeIf { it.startsWith("http") } ?: streams?.videoStreamUrl

        when {
            chosenVariant != null && !chosenVariant.isMuxed && !chosenVariant.audioUrl.isNullOrBlank() -> {
                val variantHttp = DefaultHttpDataSource.Factory()
                    .setUserAgent(chosenVariant.userAgent)
                    .setAllowCrossProtocolRedirects(true)
                    .setConnectTimeoutMs(10_000)
                    .setReadTimeoutMs(12_000)
                val videoSource = ProgressiveMediaSource.Factory(variantHttp)
                    .createMediaSource(MediaItem.fromUri(Uri.parse(chosenVariant.videoUrl)))
                val audioSource = ProgressiveMediaSource.Factory(variantHttp)
                    .createMediaSource(MediaItem.fromUri(Uri.parse(chosenVariant.audioUrl)))
                val merged = MergingMediaSource(videoSource, audioSource)
                exoPlayer.setMediaSource(merged, resumePos)
            }
            chosenVariant != null -> {
                val variantHttp = DefaultHttpDataSource.Factory()
                    .setUserAgent(chosenVariant.userAgent)
                    .setAllowCrossProtocolRedirects(true)
                    .setConnectTimeoutMs(10_000)
                    .setReadTimeoutMs(12_000)
                val source = DefaultMediaSourceFactory(variantHttp)
                    .createMediaSource(MediaItem.fromUri(Uri.parse(chosenVariant.videoUrl)))
                exoPlayer.setMediaSource(source, resumePos)
            }
            !fallbackDirect.isNullOrBlank() -> {
                val source = DefaultMediaSourceFactory(httpFactory)
                    .createMediaSource(MediaItem.fromUri(Uri.parse(fallbackDirect)))
                exoPlayer.setMediaSource(source, resumePos)
            }
            !streams?.audioStreamUrl.isNullOrBlank() -> {
                audioOnlyMode = true
                val source = DefaultMediaSourceFactory(httpFactory)
                    .createMediaSource(MediaItem.fromUri(Uri.parse(streams!!.audioStreamUrl!!)))
                exoPlayer.setMediaSource(source, resumePos)
            }
            else -> {
                errorMessage = "Stream unavailable — tap Reload to retry"
                isBuffering = false
                return
            }
        }

        exoPlayer.repeatMode = if (isLooping) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        exoPlayer.playbackParameters = PlaybackParameters(playbackSpeed)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    // ExoPlayer listener + automatic variant failover
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    errorMessage = null
                    durationMs = exoPlayer.duration.takeIf { it > 0L } ?: durationMs
                }
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoWidth = videoSize.width
                    videoHeight = videoSize.height
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                val variants = resolvedStreams?.videoVariants.orEmpty()
                if (!audioOnlyMode && selectedVariantIndex + 1 < variants.size) {
                    // Automatic seamless failover to next playable quality variant
                    selectedVariantIndex += 1
                    prepareNativeMedia(preservePosition = true)
                } else if (!audioOnlyMode && !resolvedStreams?.audioStreamUrl.isNullOrBlank()) {
                    audioOnlyMode = true
                    prepareNativeMedia(preservePosition = true)
                    showGestureFeedback("Switched to Native Audio", Icons.Rounded.Headphones)
                } else {
                    isBuffering = false
                    errorMessage = "Native stream error (${error.errorCodeName}) — tap Reload"
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            applySystemFullscreen(hostActivity, enable = false, landscape = false)
            exoPlayer.release()
        }
    }

    // Resolve stream URLs & local offline files
    LaunchedEffect(cleanInputId, trackTitle, trackArtist, reloadNonce) {
        resolving = true
        errorMessage = null
        selectedVariantIndex = 0
        var targetId = cleanInputId

        if (targetId.isNullOrBlank()) {
            val found = withTimeoutOrNull(5500L) {
                YouTubeMusicService.findVideoIdForTrack(cleanTitle, cleanArtist)
            }
            targetId = found?.videoId
            resolvedVideoId = targetId
        } else {
            resolvedVideoId = targetId
        }

        if (!targetId.isNullOrBlank()) {
            val cachedFile = OfflineMediaDownloader.getLocalVideoFile(context, targetId)
            if (cachedFile != null && cachedFile.exists()) {
                localOfflineFile = cachedFile
                audioOnlyMode = false
                resolving = false
                prepareNativeMedia(preservePosition = false)
                return@LaunchedEffect
            }
            val streams = withTimeoutOrNull(8500L) {
                YouTubeMusicService.resolveStreams(targetId)
            }
            resolvedStreams = streams
            if (streams == null && directVideoUrl.isNullOrBlank()) {
                errorMessage = "Could not resolve native stream — tap Reload"
            } else {
                // Prefer muxed 720p/360p or highest adaptive HD cleanly
                val hasVideo = streams?.videoVariants?.isNotEmpty() == true ||
                    !streams?.videoStreamUrl.isNullOrBlank() ||
                    !directVideoUrl.isNullOrBlank()
                audioOnlyMode = !hasVideo
                prepareNativeMedia(preservePosition = false)
            }
        } else if (!directVideoUrl.isNullOrBlank()) {
            audioOnlyMode = false
            prepareNativeMedia(preservePosition = false)
        } else {
            errorMessage = "No matching stream found for $cleanTitle"
        }
        resolving = false
    }

    // Apply fullscreen system bars & orientation
    LaunchedEffect(isFullscreen, preferLandscapeFullscreen) {
        applySystemFullscreen(
            activity = hostActivity,
            enable = isFullscreen,
            landscape = preferLandscapeFullscreen
        )
    }

    // Poll ExoPlayer position & buffer smoothly
    LaunchedEffect(exoPlayer) {
        while (isActive) {
            if (!isUserScrubbing) {
                positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            }
            bufferedMs = exoPlayer.bufferedPosition.coerceAtLeast(0L)
            val dur = exoPlayer.duration
            if (dur > 0L) durationMs = dur
            delay(220L)
        }
    }

    // Auto-hide HUD after 3.4 seconds when playing video
    LaunchedEffect(hudInteractionNonce, isPlaying, audioOnlyMode, showQualityMenu, isLocked) {
        if (isHudVisible && isPlaying && !audioOnlyMode && !showQualityMenu) {
            delay(3_400L)
            isHudVisible = false
        }
    }

    // Clear gesture feedback banner
    LaunchedEffect(gestureHudNonce) {
        if (gestureHudText != null) {
            delay(850L)
            gestureHudText = null
            gestureHudIcon = null
        }
    }

    val activeCoverUrl = remember(resolvedStreams, resolvedVideoId) {
        resolvedStreams?.thumbnailUrl?.takeIf { it.isNotBlank() }
            ?: resolvedVideoId?.let { "https://i.ytimg.com/vi/$it/hqdefault.jpg" }.orEmpty()
    }
    val variants = resolvedStreams?.videoVariants.orEmpty()
    val activeVariantLabel = when {
        localOfflineFile != null -> "OFFLINE HD"
        audioOnlyMode -> "AUDIO"
        else -> variants.getOrNull(selectedVariantIndex)?.label ?: "HD"
    }

    @Composable
    fun RenderNativeStageBody(inFullscreen: Boolean, stageModifier: Modifier) {
        var pinchScaleAccum by remember { mutableFloatStateOf(1f) }

        Box(
            modifier = stageModifier
                .background(Color(0xFF0B0C11))
                .pointerInput(isLocked, audioOnlyMode) {
                    detectTapGestures(
                        onTap = {
                            if (showQualityMenu) {
                                showQualityMenu = false
                            } else {
                                isHudVisible = !isHudVisible
                                if (isHudVisible) hudInteractionNonce++
                            }
                        },
                        onDoubleTap = { tapOffset ->
                            if (isLocked) return@detectTapGestures
                            val delta = if (tapOffset.x < size.width / 2f) -10_000L else 10_000L
                            val nextPos = (exoPlayer.currentPosition + delta)
                                .coerceIn(0L, durationMs.coerceAtLeast(1L))
                            exoPlayer.seekTo(nextPos)
                            positionMs = nextPos
                            showGestureFeedback(
                                text = if (delta > 0) "+10s" else "-10s",
                                icon = if (delta > 0) Icons.Rounded.Forward10 else Icons.Rounded.Replay10
                            )
                        }
                    )
                }
                .pointerInput(isLocked, inFullscreen) {
                    if (!inFullscreen || isLocked) return@pointerInput
                    detectVerticalDragGestures { change, dragAmount ->
                        val delta = -dragAmount / size.height.toFloat().coerceAtLeast(350f)
                        if (change.position.x < size.width / 2f) {
                            val nextBright = (currentBrightness + delta).coerceIn(0.05f, 1.0f)
                            currentBrightness = nextBright
                            hostActivity?.window?.let { w ->
                                val attrs = w.attributes
                                attrs.screenBrightness = nextBright
                                w.attributes = attrs
                            }
                            showGestureFeedback("BRIGHT ${(nextBright * 100).roundToInt()}%", Icons.Rounded.Brightness6)
                        } else {
                            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                            if (am != null) {
                                val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                val curVol = am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol
                                val nextVol = (curVol + delta).coerceIn(0f, 1f)
                                am.setStreamVolume(AudioManager.STREAM_MUSIC, (nextVol * maxVol).roundToInt(), 0)
                                isMuted = nextVol <= 0.01f
                                exoPlayer.volume = if (isMuted) 0f else 1f
                                showGestureFeedback("VOL ${(nextVol * 100).roundToInt()}%", Icons.Rounded.VolumeUp)
                            }
                        }
                    }
                }
                .pointerInput(isLocked, inFullscreen, audioOnlyMode) {
                    if (!inFullscreen || isLocked || audioOnlyMode) return@pointerInput
                    detectTransformGestures { _, _, zoom, _ ->
                        pinchScaleAccum *= zoom
                        if (pinchScaleAccum > 1.18f) {
                            scaleMode = NativeScaleMode.FILL
                            showGestureFeedback("FILL SCREEN", Icons.Rounded.AspectRatio)
                            pinchScaleAccum = 1f
                        } else if (pinchScaleAccum < 0.84f) {
                            scaleMode = NativeScaleMode.FIT
                            showGestureFeedback("FIT SCREEN", Icons.Rounded.AspectRatio)
                            pinchScaleAccum = 1f
                        }
                    }
                }
        ) {
            // 1. NATIVE HARDWARE VIDEO SURFACE OR AUDIO DECK
            if (audioOnlyMode) {
                NativeAudioDeckCanvas(
                    coverUrl = activeCoverUrl,
                    title = cleanTitle,
                    artist = cleanArtist,
                    isPlaying = isPlaying,
                    inFullscreen = inFullscreen,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (!resolving && errorMessage == null) {
                NativeExoTextureViewport(
                    exoPlayer = exoPlayer,
                    videoWidth = videoWidth,
                    videoHeight = videoHeight,
                    scaleMode = scaleMode,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // 2. RESOLVING / BUFFERING INDICATOR
            if (resolving || (isBuffering && errorMessage == null)) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xD9111219))
                        .border(2.dp, Color(0xFFCCFF00), RoundedCornerShape(14.dp))
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        color = Color(0xFFCCFF00),
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        text = if (resolving) "LOADING NATIVE STREAM..." else "BUFFERING HD...",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp
                        ),
                        color = Color(0xFFCCFF00)
                    )
                }
            }

            // 3. ERROR + 1-TAP RELOAD CARD
            if (errorMessage != null && !resolving) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(20.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xEE14161F))
                        .border(2.4.dp, Color(0xFFFF6B57), RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = Color(0xFFFF6B57),
                        modifier = Modifier.size(30.dp)
                    )
                    Text(
                        text = errorMessage ?: "Playback interrupted",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFCCFF00))
                            .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                            .clickable { reloadNonce++ }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                        Text(
                            "RELOAD STREAM",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = Color(0xFF111111)
                        )
                    }
                }
            }

            // 4. TELEMETRY HUD OVERLAY
            AnimatedVisibility(
                visible = showTelemetry && !resolving,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 52.dp, start = 10.dp)
            ) {
                val activeVar = variants.getOrNull(selectedVariantIndex)
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xDD0D0F16))
                        .border(1.8.dp, Color(0xFFCCFF00), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "BOUNZE NATIVE EXOPLAYER",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 9.sp
                        ),
                        color = Color(0xFFCCFF00)
                    )
                    Text(
                        text = "RES: ${videoWidth}x${videoHeight} | MODE: ${if (audioOnlyMode) "AUDIO" else scaleMode.tag}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.sp),
                        color = Color.White
                    )
                    Text(
                        text = "SRC: ${if (localOfflineFile != null) "LOCAL MP4" else if (activeVar?.isMuxed == false) "MERGED HD" else "DIRECT"} | BUF: ${(bufferedMs - positionMs).coerceAtLeast(0L)}ms",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.sp),
                        color = Color(0xFFCBD5E1)
                    )
                }
            }

            // 5. GESTURE FEEDBACK PILL (SEEK / VOLUME / BRIGHTNESS / ZOOM)
            AnimatedVisibility(
                visible = gestureHudText != null,
                enter = fadeIn(tween(100)),
                exit = fadeOut(tween(180)),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xE6111219))
                        .border(2.dp, Color(0xFFCCFF00), RoundedCornerShape(12.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    gestureHudIcon?.let {
                        Icon(it, contentDescription = null, tint = Color(0xFFCCFF00), modifier = Modifier.size(20.dp))
                    }
                    Text(
                        text = gestureHudText.orEmpty(),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = Color.White
                    )
                }
            }

            // 6. FULL NEO-BRUTALIST NATIVE CONTROLS HUD
            AnimatedVisibility(
                visible = isHudVisible || audioOnlyMode,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(200)),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color(0xCC0A0B10),
                                0.25f to Color(0x18000000),
                                0.72f to Color(0x18000000),
                                1.0f to Color(0xE60A0B10)
                            )
                        )
                ) {
                    if (isLocked) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = 16.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFCCFF00))
                                .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                .clickable {
                                    isLocked = false
                                    touchHud()
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = "Unlock", tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                            Text(
                                "UNLOCK",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color(0xFF111111)
                            )
                        }
                    } else {
                        // TOP BAR
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .padding(
                                    horizontal = if (inFullscreen) 18.dp else 8.dp,
                                    vertical = if (inFullscreen) 14.dp else 8.dp
                                ),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Audio Deck <-> Video HD Toggle
                                if (localOfflineFile == null) {
                                    NativeHudChip(
                                        icon = if (audioOnlyMode) Icons.Rounded.Headphones else Icons.Rounded.OndemandVideo,
                                        label = if (audioOnlyMode) "AUDIO" else "VIDEO",
                                        bgColor = if (audioOnlyMode) Color(0xFFCCFF00) else Color(0xFF7CD4FF),
                                        onClick = {
                                            audioOnlyMode = !audioOnlyMode
                                            prepareNativeMedia(preservePosition = true)
                                            touchHud()
                                        }
                                    )
                                }

                                // Quality Selector Pill
                                if (!audioOnlyMode && variants.size > 1 && localOfflineFile == null) {
                                    NativeHudChip(
                                        icon = Icons.Rounded.HighQuality,
                                        label = activeVariantLabel,
                                        bgColor = Color(0xFFFFD84D),
                                        onClick = {
                                            showQualityMenu = !showQualityMenu
                                            touchHud()
                                        }
                                    )
                                } else {
                                    NativeHudChip(
                                        icon = Icons.Rounded.HighQuality,
                                        label = activeVariantLabel,
                                        bgColor = Color(0xFFFFD84D),
                                        onClick = {
                                            showTelemetry = !showTelemetry
                                            touchHud()
                                        }
                                    )
                                }

                                // Speed Pill
                                NativeHudChip(
                                    icon = Icons.Rounded.Speed,
                                    label = "${String.format(Locale.US, "%.2gx", playbackSpeed)}",
                                    bgColor = Color(0xFFFF9DE2),
                                    onClick = {
                                        val steps = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
                                        val nextIdx = (steps.indexOf(playbackSpeed) + 1) % steps.size
                                        playbackSpeed = steps[nextIdx]
                                        exoPlayer.playbackParameters = PlaybackParameters(playbackSpeed)
                                        showGestureFeedback("SPEED ${playbackSpeed}x", Icons.Rounded.Speed)
                                        touchHud()
                                    }
                                )

                                if (inFullscreen) {
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "$cleanTitle · $cleanArtist",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = tokens.displayFont,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Telemetry Toggle
                                NativeIconBlockButton(
                                    icon = Icons.Rounded.Equalizer,
                                    contentDescription = "Stats",
                                    active = showTelemetry,
                                    onClick = {
                                        showTelemetry = !showTelemetry
                                        touchHud()
                                    }
                                )

                                // Download Button (wired to Bounze OfflineMediaDownloader)
                                if (onDownloadVideo != null && !resolvedVideoId.isNullOrBlank() && localOfflineFile == null) {
                                    NativeIconBlockButton(
                                        icon = Icons.Rounded.Download,
                                        contentDescription = "Download Video",
                                        active = false,
                                        onClick = {
                                            onDownloadVideo(resolvedVideoId!!)
                                            touchHud()
                                        }
                                    )
                                }

                                // Orientation Toggle when in Fullscreen
                                if (inFullscreen) {
                                    NativeIconBlockButton(
                                        icon = Icons.Rounded.ScreenRotation,
                                        contentDescription = "Rotate",
                                        active = false,
                                        onClick = {
                                            preferLandscapeFullscreen = !preferLandscapeFullscreen
                                            touchHud()
                                        }
                                    )
                                }

                                // Close / Exit Fullscreen
                                NativeIconBlockButton(
                                    icon = if (inFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Close,
                                    contentDescription = if (inFullscreen) "Exit Fullscreen" else "Close Player",
                                    active = false,
                                    bgOverride = Color(0xFF14151E),
                                    onClick = {
                                        if (inFullscreen) {
                                            isFullscreen = false
                                        } else {
                                            exoPlayer.pause()
                                            onCloseVideo()
                                        }
                                    }
                                )
                            }
                        }

                        // CENTER TRANSPORT CONTROLS
                        if (!resolving && errorMessage == null) {
                            Row(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalArrangement = Arrangement.spacedBy(22.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xCC14151F))
                                        .border(2.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                                        .clickable {
                                            val target = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                                            exoPlayer.seekTo(target)
                                            positionMs = target
                                            showGestureFeedback("-10s", Icons.Rounded.Replay10)
                                            touchHud()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Replay10, contentDescription = "Rewind 10s", tint = Color.White, modifier = Modifier.size(24.dp))
                                }

                                // Bold Neo-Brutalist Play/Pause Trigger
                                Box(modifier = Modifier.size(62.dp).padding(end = 3.dp, bottom = 3.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .offset(x = 3.dp, y = 3.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(Color(0xFF111111))
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(Color(0xFFCCFF00))
                                            .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                                            .clickable {
                                                if (exoPlayer.isPlaying) {
                                                    exoPlayer.pause()
                                                } else {
                                                    if (exoPlayer.playbackState == Player.STATE_ENDED) {
                                                        exoPlayer.seekTo(0L)
                                                    }
                                                    exoPlayer.play()
                                                }
                                                touchHud()
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = if (isPlaying) "Pause" else "Play",
                                            tint = Color(0xFF111111),
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xCC14151F))
                                        .border(2.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                                        .clickable {
                                            val target = (exoPlayer.currentPosition + 10_000L)
                                                .coerceAtMost(durationMs.coerceAtLeast(1L))
                                            exoPlayer.seekTo(target)
                                            positionMs = target
                                            showGestureFeedback("+10s", Icons.Rounded.Forward10)
                                            touchHud()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10s", tint = Color.White, modifier = Modifier.size(24.dp))
                                }
                            }
                        }

                        // BOTTOM SCRUBBER & ACTION RAIL
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(
                                    horizontal = if (inFullscreen) 20.dp else 10.dp,
                                    vertical = if (inFullscreen) 14.dp else 8.dp
                                ),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val activePos = if (isUserScrubbing) scrubPreviewMs else positionMs
                            NativeBrutalScrubber(
                                positionMs = activePos,
                                bufferedMs = bufferedMs,
                                durationMs = durationMs,
                                onScrubStart = { frac ->
                                    isUserScrubbing = true
                                    scrubPreviewMs = (durationMs * frac).toLong()
                                    touchHud()
                                },
                                onScrubMove = { frac ->
                                    scrubPreviewMs = (durationMs * frac).toLong()
                                },
                                onScrubEnd = { frac ->
                                    val target = (durationMs * frac).toLong().coerceIn(0L, durationMs.coerceAtLeast(1L))
                                    exoPlayer.seekTo(target)
                                    positionMs = target
                                    isUserScrubbing = false
                                    touchHud()
                                }
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    NativeIconBlockButton(
                                        icon = if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                        contentDescription = "Mute",
                                        active = isMuted,
                                        onClick = {
                                            isMuted = !isMuted
                                            exoPlayer.volume = if (isMuted) 0f else 1f
                                            touchHud()
                                        }
                                    )
                                    Text(
                                        text = "${formatNativeClock(activePos)} / ${formatNativeClock(durationMs)}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 10.5.sp
                                        ),
                                        color = Color.White
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    NativeIconBlockButton(
                                        icon = if (isLooping) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                        contentDescription = "Loop",
                                        active = isLooping,
                                        onClick = {
                                            isLooping = !isLooping
                                            exoPlayer.repeatMode = if (isLooping) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
                                            showGestureFeedback(if (isLooping) "LOOP ON" else "LOOP OFF", Icons.Rounded.RepeatOne)
                                            touchHud()
                                        }
                                    )

                                    if (!audioOnlyMode) {
                                        NativeIconBlockButton(
                                            icon = Icons.Rounded.AspectRatio,
                                            contentDescription = "Scale Mode",
                                            active = scaleMode != NativeScaleMode.FIT,
                                            onClick = {
                                                val all = NativeScaleMode.entries
                                                scaleMode = all[(all.indexOf(scaleMode) + 1) % all.size]
                                                showGestureFeedback("VIEW: ${scaleMode.tag}", Icons.Rounded.AspectRatio)
                                                touchHud()
                                            }
                                        )
                                    }

                                    NativeIconBlockButton(
                                        icon = Icons.Rounded.LockOpen,
                                        contentDescription = "Lock Controls",
                                        active = false,
                                        onClick = {
                                            isLocked = true
                                            touchHud()
                                        }
                                    )

                                    // Dedicated Fullscreen Toggle Button
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(Color(0xFFCCFF00))
                                            .border(2.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                                            .clickable {
                                                isFullscreen = !isFullscreen
                                                touchHud()
                                            }
                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (inFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                            contentDescription = "Toggle Fullscreen",
                                            tint = Color(0xFF111111),
                                            modifier = Modifier.size(17.dp)
                                        )
                                        if (inFullscreen) {
                                            Text(
                                                "EXIT",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 9.5.sp
                                                ),
                                                color = Color(0xFF111111)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 7. FLOATING QUALITY PICKER OVERLAY
            AnimatedVisibility(
                visible = showQualityMenu && variants.isNotEmpty(),
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 48.dp, start = 12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .width(175.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xF512141E))
                        .border(2.4.dp, Color(0xFFCCFF00), RoundedCornerShape(14.dp))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "VIDEO QUALITY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 9.5.sp
                        ),
                        color = Color(0xFFCCFF00),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                    variants.forEachIndexed { idx, variant ->
                        val isSel = idx == selectedVariantIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSel) Color(0xFFCCFF00) else Color(0xFF1E2130))
                                .clickable {
                                    selectedVariantIndex = idx
                                    showQualityMenu = false
                                    prepareNativeMedia(preservePosition = true)
                                    showGestureFeedback("QUALITY ${variant.label}", Icons.Rounded.HighQuality)
                                }
                                .padding(horizontal = 8.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = variant.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = if (isSel) Color(0xFF111111) else Color.White
                            )
                            if (isSel) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    // INLINE PLAYER CONTAINER
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF0B0C11))
            .border(2.6.dp, tokens.palette.ink, RoundedCornerShape(18.dp))
    ) {
        if (!isFullscreen) {
            RenderNativeStageBody(
                inFullscreen = false,
                stageModifier = Modifier.fillMaxSize()
            )
        } else {
            // Compact placeholder while live ExoPlayer surface is mounted in Fullscreen Dialog
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    "PLAYING IN FULLSCREEN",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = Color(0xFFCCFF00)
                )
            }
        }
    }

    // TRUE EDGE-TO-EDGE NATIVE FULLSCREEN DIALOG (ZERO REBUFFER HANDOVER)
    if (isFullscreen) {
        Dialog(
            onDismissRequest = { isFullscreen = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
                dismissOnClickOutside = false
            )
        ) {
            BackHandler { isFullscreen = false }
            val dialogView = LocalView.current
            LaunchedEffect(dialogView) {
                val dialogWindow = (dialogView.parent as? DialogWindowProvider)?.window
                if (dialogWindow != null) {
                    dialogWindow.setLayout(
                        WindowManager.LayoutParams.MATCH_PARENT,
                        WindowManager.LayoutParams.MATCH_PARENT
                    )
                    val ctrl = WindowCompat.getInsetsController(dialogWindow, dialogView)
                    ctrl.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    ctrl.hide(WindowInsetsCompat.Type.systemBars())
                }
            }
            RenderNativeStageBody(
                inFullscreen = true,
                stageModifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun NativeExoTextureViewport(
    exoPlayer: ExoPlayer,
    videoWidth: Int,
    videoHeight: Int,
    scaleMode: NativeScaleMode,
    modifier: Modifier = Modifier
) {
    val safeVideoAspect = remember(videoWidth, videoHeight) {
        if (videoWidth > 0 && videoHeight > 0) videoWidth.toFloat() / videoHeight.toFloat() else 16f / 9f
    }

    BoxWithConstraints(
        modifier = modifier.clipToBounds(),
        contentAlignment = Alignment.Center
    ) {
        val boxW = maxWidth.value.coerceAtLeast(1f)
        val boxH = maxHeight.value.coerceAtLeast(1f)
        val boxAspect = boxW / boxH

        val (targetW, targetH) = when (scaleMode) {
            NativeScaleMode.FIT -> {
                if (boxAspect > safeVideoAspect) {
                    (boxH * safeVideoAspect).dp to maxHeight
                } else {
                    maxWidth to (boxW / safeVideoAspect).dp
                }
            }
            NativeScaleMode.FILL, NativeScaleMode.ZOOM -> {
                if (boxAspect > safeVideoAspect) {
                    maxWidth to (boxW / safeVideoAspect).dp
                } else {
                    (boxH * safeVideoAspect).dp to maxHeight
                }
            }
        }

        val extraZoom = if (scaleMode == NativeScaleMode.ZOOM) 1.22f else 1.0f

        AndroidView(
            modifier = Modifier
                .size(width = targetW, height = targetH)
                .graphicsLayer {
                    scaleX = extraZoom
                    scaleY = extraZoom
                },
            factory = { ctx ->
                TextureView(ctx).apply {
                    isOpaque = false
                    exoPlayer.setVideoTextureView(this)
                }
            },
            update = { tv ->
                exoPlayer.setVideoTextureView(tv)
            },
            onRelease = { tv ->
                exoPlayer.clearVideoTextureView(tv)
            }
        )
    }
}

@Composable
private fun NativeAudioDeckCanvas(
    coverUrl: String,
    title: String,
    artist: String,
    isPlaying: Boolean,
    inFullscreen: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val transition = rememberInfiniteTransition(label = "nativeAudioEq")
    val bar1 by transition.animateFloat(
        initialValue = 0.2f,
        targetValue = if (isPlaying) 1f else 0.25f,
        animationSpec = infiniteRepeatable(tween(380, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b1"
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.9f,
        targetValue = if (isPlaying) 0.25f else 0.35f,
        animationSpec = infiniteRepeatable(tween(520, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b2"
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = if (isPlaying) 0.95f else 0.2f,
        animationSpec = infiniteRepeatable(tween(310, easing = LinearEasing), RepeatMode.Reverse),
        label = "b3"
    )
    val bar4 by transition.animateFloat(
        initialValue = 0.8f,
        targetValue = if (isPlaying) 0.2f else 0.3f,
        animationSpec = infiniteRepeatable(tween(460, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b4"
    )

    Column(
        modifier = modifier
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF1B1F2E), Color(0xFF0B0C11))
                )
            )
            .padding(horizontal = 20.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        val artSize = if (inFullscreen) 200.dp else 132.dp
        Box(modifier = Modifier.size(artSize).padding(end = 5.dp, bottom = 5.dp)) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 5.dp, y = 5.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFCCFF00))
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF171923))
                    .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
            ) {
                if (coverUrl.isNotBlank()) {
                    AsyncImage(
                        model = coverUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.height(18.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            listOf(bar1, bar2, bar3, bar4, bar2, bar1).forEach { level ->
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .fillMaxHeight(level)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xFFCCFF00))
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = tokens.displayFont,
                fontWeight = FontWeight.Black
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = artist,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold
            ),
            color = Color(0xFFCCFF00),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun NativeBrutalScrubber(
    positionMs: Long,
    bufferedMs: Long,
    durationMs: Long,
    onScrubStart: (Float) -> Unit,
    onScrubMove: (Float) -> Unit,
    onScrubEnd: (Float) -> Unit
) {
    val safeDur = durationMs.coerceAtLeast(1L)
    val playedFrac = (positionMs.toFloat() / safeDur).coerceIn(0f, 1f)
    val bufFrac = (bufferedMs.toFloat() / safeDur).coerceIn(playedFrac, 1f)
    var latestFrac by remember { mutableFloatStateOf(playedFrac) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(24.dp)
            .pointerInput(durationMs) {
                detectTapGestures { offset ->
                    val f = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    onScrubEnd(f)
                }
            }
            .pointerInput(durationMs) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        val f = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        latestFrac = f
                        onScrubStart(f)
                    },
                    onHorizontalDrag = { change, _ ->
                        val f = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        latestFrac = f
                        onScrubMove(f)
                    },
                    onDragEnd = { onScrubEnd(latestFrac) },
                    onDragCancel = { onScrubEnd(latestFrac) }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(14.dp)) {
            val trackH = 6.dp.toPx()
            val cy = size.height / 2f
            val corner = CornerRadius(3.dp.toPx(), 3.dp.toPx())

            // Base rail
            drawRoundRect(
                color = Color(0x4DFFFFFF),
                topLeft = Offset(0f, cy - trackH / 2f),
                size = Size(size.width, trackH),
                cornerRadius = corner
            )
            // Buffer rail
            drawRoundRect(
                color = Color(0x997CD4FF),
                topLeft = Offset(0f, cy - trackH / 2f),
                size = Size(size.width * bufFrac, trackH),
                cornerRadius = corner
            )
            // Played acid-lime rail
            drawRoundRect(
                color = Color(0xFFCCFF00),
                topLeft = Offset(0f, cy - trackH / 2f),
                size = Size((size.width * playedFrac).coerceAtLeast(2f), trackH),
                cornerRadius = corner
            )
            // Brutalist chunky square thumb
            val thumbSize = 13.dp.toPx()
            val tx = (size.width * playedFrac).coerceIn(thumbSize / 2f, size.width - thumbSize / 2f)
            drawRoundRect(
                color = Color(0xFF111111),
                topLeft = Offset(tx - thumbSize / 2f - 1.5.dp.toPx(), cy - thumbSize / 2f - 1.5.dp.toPx()),
                size = Size(thumbSize + 3.dp.toPx(), thumbSize + 3.dp.toPx()),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            drawRoundRect(
                color = Color(0xFFCCFF00),
                topLeft = Offset(tx - thumbSize / 2f, cy - thumbSize / 2f),
                size = Size(thumbSize, thumbSize),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
        }
    }
}

@Composable
private fun NativeHudChip(
    icon: ImageVector,
    label: String,
    bgColor: Color,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(icon, contentDescription = label, tint = Color(0xFF111111), modifier = Modifier.size(13.dp))
        Text(
            text = label,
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

@Composable
private fun NativeIconBlockButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    bgOverride: Color? = null,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(31.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                when {
                    active -> Color(0xFFCCFF00)
                    bgOverride != null -> bgOverride
                    else -> Color(0xB8141620)
                }
            )
            .border(
                width = 1.6.dp,
                color = if (active) Color(0xFF111111) else Color.White.copy(alpha = 0.35f),
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) Color(0xFF111111) else Color.White,
            modifier = Modifier.size(17.dp)
        )
    }
}
