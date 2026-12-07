package com.example.orng.online

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.graphics.drawable.ColorDrawable
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.view.Gravity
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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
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
import androidx.compose.material.icons.rounded.LiveTv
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
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.trackselection.AdaptiveTrackSelection
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import coil.compose.AsyncImage
import com.example.orng.audio.StreamPlaybackModeController
import com.example.orng.audio.StreamRecoveryAction
import com.example.orng.audio.VideoAudioTelemetryProcessor
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.io.InputStream
import java.lang.ref.WeakReference
import java.net.URLEncoder
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Single-Owner Playback Coordinator between Background Audio (`OrngPlaybackService`)
 * and Inline/Fullscreen Video Stages (`AdFreeYouTubeVideoStage`):
 * Guarantees only ONE stream ever plays at a time and switching tracks/videos
 * immediately stops & clears the previous player.
 */
data class VideoAudioHandover(
    val videoId: String?,
    val audioUrl: String?,
    val positionMs: Long,
    val durationMs: Long,
    val wasPlaying: Boolean
)

object ActiveNativePlayerCoordinator {
    private val lock = Any()
    private var activeVideoPlayerRef: WeakReference<ExoPlayer>? = null
    private val backgroundAudioStoppers = mutableListOf<() -> Unit>()
    private val generationCounter = AtomicLong(0L)
    @Volatile
    private var activeVideoIdMeta: String? = null
    @Volatile
    private var activeAudioUrlMeta: String? = null
    private val recentVideoPositions = java.util.concurrent.ConcurrentHashMap<String, Pair<Long, Long>>()

    fun rememberVideoPosition(key: String?, posMs: Long, durationMs: Long = 0L) {
        val k = key?.trim().orEmpty()
        if (k.isBlank() || posMs < 1_000L) return
        if (durationMs > 8_000L && posMs >= durationMs - 3_500L) {
            recentVideoPositions.remove(k)
            return
        }
        if (recentVideoPositions.size > 64) {
            recentVideoPositions.keys.take(16).forEach { recentVideoPositions.remove(it) }
        }
        recentVideoPositions[k] = posMs to System.currentTimeMillis()
    }

    fun getRecentVideoPosition(key: String?): Long {
        val k = key?.trim().orEmpty()
        if (k.isBlank()) return 0L
        val entry = recentVideoPositions[k] ?: return 0L
        val ageMs = System.currentTimeMillis() - entry.second
        return if (ageMs in 0L..1_800_000L) entry.first.coerceAtLeast(0L) else 0L
    }

    fun clearVideoPosition(key: String?) {
        val k = key?.trim().orEmpty()
        if (k.isNotBlank()) recentVideoPositions.remove(k)
    }

    fun nextGeneration(): Long = generationCounter.incrementAndGet()

    fun currentGeneration(): Long = generationCounter.get()

    fun updateActiveVideoMeta(videoId: String?, audioUrl: String?) {
        activeVideoIdMeta = videoId
        activeAudioUrlMeta = audioUrl
    }

    fun isVideoActivelyPlaying(): Boolean {
        val target = synchronized(lock) { activeVideoPlayerRef?.get() } ?: return false
        return runCatching { target.isPlaying || target.playWhenReady }.getOrDefault(false)
    }

    fun captureAndStopActiveVideoPlayer(): VideoAudioHandover? {
        val target = synchronized(lock) { activeVideoPlayerRef?.get() } ?: return null
        var handover: VideoAudioHandover? = null
        runCatching {
            val pos = target.currentPosition.coerceAtLeast(0L)
            val dur = target.duration.coerceAtLeast(0L)
            val wasPlaying = target.isPlaying || target.playWhenReady
            rememberVideoPosition(activeVideoIdMeta, pos, dur)
            handover = VideoAudioHandover(
                videoId = activeVideoIdMeta,
                audioUrl = activeAudioUrlMeta,
                positionMs = pos,
                durationMs = dur,
                wasPlaying = wasPlaying
            )
            target.playWhenReady = false
            target.stop()
            target.clearMediaItems()
        }
        return handover
    }

    fun registerBackgroundAudioStopper(stopper: () -> Unit) {
        synchronized(lock) {
            if (backgroundAudioStoppers.size >= 4) {
                backgroundAudioStoppers.removeAt(0)
            }
            backgroundAudioStoppers.add(stopper)
        }
    }

    fun registerVideoPlayer(player: ExoPlayer) {
        synchronized(lock) {
            val prev = activeVideoPlayerRef?.get()
            if (prev != null && prev !== player) {
                runCatching {
                    prev.playWhenReady = false
                    prev.stop()
                    prev.clearMediaItems()
                }
            }
            activeVideoPlayerRef = WeakReference(player)
        }
    }

    fun unregisterVideoPlayer(player: ExoPlayer) {
        synchronized(lock) {
            if (activeVideoPlayerRef?.get() === player) {
                activeVideoPlayerRef = null
            }
        }
    }

    fun stopActiveVideoPlayer() {
        val target = synchronized(lock) { activeVideoPlayerRef?.get() }
        if (target != null) {
            runCatching {
                target.playWhenReady = false
                target.stop()
                target.clearMediaItems()
            }
        }
    }

    fun stopBackgroundAudioPlayer() {
        val stoppers = synchronized(lock) { backgroundAudioStoppers.toList() }
        stoppers.forEach { stopper -> runCatching { stopper.invoke() } }
    }
}

/**
 * Tracks real-time stream client reliability so any InnerTube/Piped/Invidious client
 * that stalls, times out, or returns HTTP 403/429 enters a temporary 3-minute cooldown
 * and is automatically skipped on retry in favor of healthy clients.
 */
internal object StreamClientReliabilityTracker {
    private const val COOLDOWN_MS = 3 * 60 * 1000L
    private val cooldownUntilMs = ConcurrentHashMap<String, Long>()
    private val successScores = ConcurrentHashMap<String, Int>()

    fun recordFailure(clientId: String) {
        if (clientId.isBlank()) return
        cooldownUntilMs[clientId] = System.currentTimeMillis() + COOLDOWN_MS
        successScores.compute(clientId) { _, cur -> ((cur ?: 0) - 2).coerceAtLeast(-10) }
    }

    fun recordSuccess(clientId: String) {
        if (clientId.isBlank()) return
        cooldownUntilMs.remove(clientId)
        successScores.compute(clientId) { _, cur -> ((cur ?: 0) + 1).coerceAtMost(15) }
    }

    fun isCoolingDown(clientId: String): Boolean {
        val until = cooldownUntilMs[clientId] ?: return false
        if (System.currentTimeMillis() >= until) {
            cooldownUntilMs.remove(clientId)
            return false
        }
        return true
    }

    fun scoreOf(clientId: String): Int = successScores[clientId] ?: 0

    fun clearAll() {
        cooldownUntilMs.clear()
        successScores.clear()
    }
}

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
    val isHls: Boolean = false,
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
    val userAgent: String = YouTubeMusicService.DEFAULT_PLAYBACK_UA,
    val sourceClient: String = "",
    val description: String = ""
)

/**
 * Self-contained HTTP/1.1 + HTTP/2 Media3 [BaseDataSource] backed by OkHttp's multiplexed
 * connection pool:
 * Resolves the exact matching User-Agent via [StreamUserAgentRegistry] on every request.
 * never attaches an HTTP `Range:` header when the URL already uses a `range=` query param.
 * Throws [HttpDataSource.InvalidResponseCodeException] on non-2xx HTTP status codes so
 *   `YouTubeChunkedDataSource` and ExoPlayer immediately trigger recovery on 403/410/416.
 * Transparently resumes non-ranged mid-stream socket drops at the exact byte offset.
 */
@UnstableApi
internal class OkHttpStreamDataSource(
    private val httpClient: OkHttpClient,
    private val userAgent: String,
    private val defaultHeaders: Map<String, String> = emptyMap(),
    private val forceOverrideUserAgent: Boolean = false
) : BaseDataSource(/* isNetwork= */ true) {

    private var dataSpec: DataSpec? = null
    private var response: Response? = null
    private var inputStream: InputStream? = null
    private var opened = false
    private var bytesToRead = C.LENGTH_UNSET.toLong()
    private var bytesRead = 0L

    @Throws(IOException::class)
    override fun open(dataSpec: DataSpec): Long {
        this.dataSpec = dataSpec
        bytesRead = 0L
        transferInitializing(dataSpec)

        val request = buildRequest(dataSpec, resumeOffset = 0L)
        val resp = executeWithRetry(request)
        response = resp

        val code = resp.code
        if (code !in 200..299) {
            val headersMap = resp.headers.toMultimap()
            val message = resp.message
            closeQuietly()
            throw HttpDataSource.InvalidResponseCodeException(
                code,
                message,
                null,
                headersMap,
                dataSpec,
                ByteArray(0)
            )
        }

        val body = resp.body ?: run {
            closeQuietly()
            throw IOException("Empty HTTP body for ${dataSpec.uri}")
        }

        inputStream = body.byteStream()
        opened = true

        val contentLengthHeader = resp.header("Content-Length")?.trim()?.toLongOrNull()
        val bodyLen = contentLengthHeader ?: body.contentLength()
        bytesToRead = when {
            dataSpec.length != C.LENGTH_UNSET.toLong() -> dataSpec.length
            bodyLen >= 0L -> bodyLen
            else -> C.LENGTH_UNSET.toLong()
        }

        transferStarted(dataSpec)
        return bytesToRead
    }

    private fun hasQueryRangeParam(url: String): Boolean =
        url.contains("&range=", ignoreCase = true) || url.contains("?range=", ignoreCase = true)

    private fun buildRequest(spec: DataSpec, resumeOffset: Long): Request {
        val urlStr = spec.uri.toString()
        val resolvedUa = if (forceOverrideUserAgent && userAgent.isNotBlank()) {
            userAgent
        } else {
            StreamUserAgentRegistry.resolveForUrl(
                url = urlStr,
                fallback = userAgent.ifBlank { YouTubeMusicService.DEFAULT_PLAYBACK_UA }
            )
        }
        val builder = Request.Builder()
            .url(urlStr)
            .header("User-Agent", resolvedUa)
            .header("Accept", "*/*")
            .header("Accept-Encoding", "identity")
            .header("Connection", "keep-alive")

        defaultHeaders.forEach { (k, v) -> builder.header(k, v) }
        spec.httpRequestHeaders.forEach { (k, v) ->
            if (!k.equals("Range", ignoreCase = true) || !hasQueryRangeParam(urlStr)) {
                builder.header(k, v)
            }
        }

        if (!hasQueryRangeParam(urlStr)) {
            val pos = spec.position + resumeOffset
            val len = if (spec.length != C.LENGTH_UNSET.toLong()) {
                (spec.length - resumeOffset).coerceAtLeast(0L)
            } else {
                C.LENGTH_UNSET.toLong()
            }
            if (pos > 0L || len != C.LENGTH_UNSET.toLong()) {
                val rangeVal = if (len != C.LENGTH_UNSET.toLong()) {
                    "bytes=$pos-${pos + len - 1L}"
                } else {
                    "bytes=$pos-"
                }
                builder.header("Range", rangeVal)
            }
        }
        return builder.get().build()
    }

    @Throws(IOException::class)
    private fun executeWithRetry(request: Request): Response {
        var lastErr: IOException? = null
        for (attempt in 0..3) {
            try {
                val resp = httpClient.newCall(request).execute()
                if (resp.code in 500..599 && attempt < 3) {
                    resp.close()
                    continue
                }
                return resp
            } catch (ioe: IOException) {
                lastErr = ioe
                if (attempt == 3) throw ioe
            }
        }
        throw lastErr ?: IOException("Network call failed")
    }

    @Throws(IOException::class)
    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (bytesToRead != C.LENGTH_UNSET.toLong()) {
            val remaining = bytesToRead - bytesRead
            if (remaining <= 0L) return C.RESULT_END_OF_INPUT
        }
        val toRead = if (bytesToRead == C.LENGTH_UNSET.toLong()) {
            length
        } else {
            min(length.toLong(), bytesToRead - bytesRead).toInt()
        }

        for (retry in 0..2) {
            val stream = inputStream ?: return C.RESULT_END_OF_INPUT
            try {
                val read = stream.read(buffer, offset, toRead)
                if (read == -1) {
                    return C.RESULT_END_OF_INPUT
                }
                bytesRead += read
                bytesTransferred(read)
                return read
            } catch (ioe: IOException) {
                val spec = dataSpec ?: throw ioe
                if (retry == 2 || bytesRead <= 0L || hasQueryRangeParam(spec.uri.toString())) throw ioe
                closeQuietly()
                val resumeReq = buildRequest(spec, resumeOffset = bytesRead)
                val resp = executeWithRetry(resumeReq)
                if (resp.code !in 200..299) {
                    resp.close()
                    throw ioe
                }
                val body = resp.body ?: run {
                    resp.close()
                    throw ioe
                }
                response = resp
                inputStream = body.byteStream()
            }
        }
        return C.RESULT_END_OF_INPUT
    }

    override fun getUri(): Uri? = response?.request?.url?.toString()?.let { Uri.parse(it) } ?: dataSpec?.uri

    override fun getResponseHeaders(): Map<String, List<String>> =
        response?.headers?.toMultimap() ?: emptyMap()

    override fun close() {
        closeQuietly()
        if (opened) {
            opened = false
            transferEnded()
        }
        dataSpec = null
    }

    private fun closeQuietly() {
        runCatching { inputStream?.close() }
        runCatching { response?.close() }
        inputStream = null
        response = null
    }

    class Factory(
        private val httpClient: OkHttpClient,
        private val userAgent: String,
        private val defaultHeaders: Map<String, String> = emptyMap(),
        private val forceOverrideUserAgent: Boolean = false
    ) : DataSource.Factory {
        override fun createDataSource(): DataSource =
            OkHttpStreamDataSource(httpClient, userAgent, defaultHeaders, forceOverrideUserAgent)
    }
}

object YouTubeMusicService {

    internal const val DEFAULT_PLAYBACK_UA =
        "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Mobile Safari/537.36"

    private const val CHROME_MOBILE_UA = DEFAULT_PLAYBACK_UA

    private const val WEB_EMBED_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36"

    private const val TV_EMBED_UA =
        "Mozilla/5.0 (ChromiumStylePlatform) Cobalt/Version"

    private const val IOS_YT_UA =
        "com.google.ios.youtube/20.14.2 (iPhone16,2; U; CPU iOS 18_4 like Mac OS X;)"

    private const val VISIONOS_YT_UA =
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Safari/605.1.15"

    private const val STREAM_CACHE_TTL_MS = 9 * 60 * 1000L
    private const val SEARCH_CACHE_TTL_MS = 10 * 60 * 1000L

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val resolvedCache = ConcurrentHashMap<String, Pair<Long, YtResolvedStreams>>()
    private val searchCache = ConcurrentHashMap<String, Pair<Long, List<YtMusicItem>>>()
    private val relatedCache = ConcurrentHashMap<String, Pair<Long, List<YtMusicItem>>>()
    private val streamRoleByUrlKey = ConcurrentHashMap<String, Pair<String, Boolean>>()

    init {
        StreamUrlRefreshRegistry.onRefreshExpiredUrl = { expiredUrl ->
            refreshExpiredStreamUrlBlocking(expiredUrl)
        }
    }

    private fun refreshExpiredStreamUrlBlocking(expiredUrl: String): String? {
        val videoId = StreamUrlRefreshRegistry.resolveVideoId(expiredUrl) ?: return null
        val urlKey = StreamUserAgentRegistry.extractKey(expiredUrl)
        val (failedClient, wasVideo) = streamRoleByUrlKey[urlKey] ?: ("" to false)
        if (failedClient.isNotBlank()) {
            StreamClientReliabilityTracker.recordFailure(failedClient)
        }
        val excluded = if (failedClient.isNotBlank()) setOf(failedClient) else emptySet()
        val refreshed = runCatching {
            runBlocking(Dispatchers.IO) {
                withTimeoutOrNull(8_000L) {
                    resolveStreams(
                        videoId = videoId,
                        forceRefresh = true,
                        excludeClients = excluded,
                        requireVideo = wasVideo
                    )
                }
            }
        }.getOrNull() ?: return null

        val expiredItag = Regex("""[?&]itag=(\d+)""").find(expiredUrl)?.groupValues?.getOrNull(1)
        val expiredClen = Regex("""[?&]clen=(\d+)""").find(expiredUrl)?.groupValues?.getOrNull(1)
        val candidates = buildList {
            if (wasVideo) {
                refreshed.videoStreamUrl?.let { add(it) }
                refreshed.videoVariants.forEach { add(it.videoUrl) }
            } else {
                refreshed.audioStreamUrl?.let { add(it) }
                refreshed.videoVariants.mapNotNull { it.audioUrl }.forEach { add(it) }
                refreshed.videoStreamUrl?.let { add(it) }
            }
        }.filter { it.isNotBlank() && !it.contains(".m3u8", ignoreCase = true) }

        // Only hot-swap inside an open byte-range stream if container itag+clen match identically;
        // otherwise return null so ExoPlayer cleanly rebuilds MediaSource and seeks to currentPosition.
        if (!expiredItag.isNullOrBlank()) {
            return candidates.firstOrNull { url ->
                val itag = Regex("""[?&]itag=(\d+)""").find(url)?.groupValues?.getOrNull(1)
                val clen = Regex("""[?&]clen=(\d+)""").find(url)?.groupValues?.getOrNull(1)
                itag == expiredItag && (expiredClen.isNullOrBlank() || clen.isNullOrBlank() || clen == expiredClen)
            }
        }
        return candidates.firstOrNull()
    }

    internal val mediaStreamHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(12, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .followSslRedirects(true)
            .connectionPool(ConnectionPool(20, 5, TimeUnit.MINUTES))
            .build()
    }

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .callTimeout(10, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
            .build()
    }

    private val fastStreamClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
            .connectTimeout(3200, TimeUnit.MILLISECONDS)
            .readTimeout(4500, TimeUnit.MILLISECONDS)
            .callTimeout(5800, TimeUnit.MILLISECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .connectionPool(ConnectionPool(16, 5, TimeUnit.MINUTES))
            .build()
    }

    private val probeClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
            .connectTimeout(2200, TimeUnit.MILLISECONDS)
            .readTimeout(2600, TimeUnit.MILLISECONDS)
            .callTimeout(3200, TimeUnit.MILLISECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .connectionPool(ConnectionPool(16, 2, TimeUnit.MINUTES))
            .build()
    }

    private val pipedHosts = listOf(
        "https://pipedapi.kavin.rocks",
        "https://api.piped.private.coffee",
        "https://pipedapi.adminforge.de",
        "https://pipedapi.leptons.xyz",
        "https://pipedapi.us.projectsegfau.lt",
        "https://pipedapi.moomoo.me"
    )

    private val invidiousHosts = listOf(
        "https://inv.nadeko.net",
        "https://invidious.nerdvpn.de",
        "https://yewtu.be",
        "https://invidious.jing.rocks",
        "https://invidious.privacyredirect.com"
    )

    val moodPresets = listOf(
        "Energize" to "upbeat pop dance hits official audio",
        "Feel good" to "feel good indie pop happy songs official audio",
        "Relax" to "lofi chill beats acoustic relaxing music audio",
        "Workout" to "high energy workout phonk edm hype mix audio",
        "Focus" to "instrumental ambient focus study music audio",
        "Party" to "club party dance remix official audio",
        "Late Night" to "late night chill rnb synthwave vibes official audio",
        "Throwback" to "throwback 2000s 2010s pop classics official audio",
        "Acoustic" to "unplugged acoustic guitar vocal sessions official audio",
        "Heartbreak" to "emotional ballad indie heartbreak songs official audio",
        "Roadtrip" to "roadtrip sing along pop rock classics official audio",
        "Hyper" to "hyperpop glitch electronic high bpm official audio"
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

    private val videoKeywords = listOf(
        "official music video", "official video", "music video", "m/v", " mv",
        "live performance", "concert", "dance practice", "behind the scenes",
        "trailer", "vlog", "reaction", "performance video", "stage mix",
        "music bank", "inkigayo", "m countdown", "fancam",
        "cover", "acoustic", "unplugged", "remix", "slowed", "sped up",
        "nightcore", "mashup", "lyric video", "lyrics", "piano", "guitar",
        "live at", "session", "acapella"
    )

    private val officialVideoBoostTerms = listOf(
        "official music video", "official video", "official mv", "official m/v",
        "performance video", "live performance", "official live", "dance performance",
        "stage performance", "music video", "vevo", "tiny desk"
    )

    private val randomVideoRejectTerms = listOf(
        "reaction", "reacts", "review", "cover", "karaoke", "instrumental",
        "lyric video", "lyrics", "color coded", "slowed", "sped up", "nightcore",
        "1 hour", "10 hours", "looped", "tutorial", "piano", "guitar lesson",
        "fancam", "shorts", "#shorts", "podcast", "interview", "unboxing",
        "teaser", "trailer", "making of", "behind the scenes", "explained"
    )

    private val unsupportedAudioCodecs = listOf("ec-3", "ac-3", "ac-4", "dtse", "dtsx", "iamf", "mlpa")
    private val unstableVideoCodecs = listOf("av01", "vp09.02", "vp09.03", "hev1", "hvc1")

    private fun isSafeHardwareVideoMime(mime: String): Boolean {
        val low = mime.lowercase(Locale.US)
        if (!low.startsWith("video/")) return false
        if (unstableVideoCodecs.any { low.contains(it) }) return false
        return low.contains("mp4") || low.contains("webm")
    }

    private fun isSafeStereoAudioMime(mime: String, channels: Int): Boolean {
        if (channels > 2) return false
        val low = mime.lowercase(Locale.US)
        if (!low.startsWith("audio/")) return false
        if (unsupportedAudioCodecs.any { low.contains(it) }) return false
        return low.contains("mp4a") || low.contains("opus") || low.contains("vorbis") ||
            low.contains("mpeg") || low.contains("m4a") ||
            (low.contains("mp4") && !low.contains("codecs=")) ||
            (low.contains("webm") && !low.contains("codecs="))
    }

    private fun scoreStereoAudioFormat(mime: String, itag: Int, bitrate: Int, channels: Int, isDefaultTrack: Boolean): Int {
        if (!isSafeStereoAudioMime(mime, channels)) return -1
        val low = mime.lowercase(Locale.US)
        var score = bitrate.coerceIn(0, 280_000)
        score += when {
            itag == 774 -> 360_000 // 256kbps Opus Hi-Res
            itag == 141 -> 350_000 // 256kbps AAC
            itag == 251 -> 320_000 // 160kbps Opus
            itag == 140 -> 300_000 // 128kbps AAC
            itag == 250 -> 235_000
            itag == 139 -> 220_000
            low.contains("opus") -> 270_000
            low.contains("mp4a.40.2") -> 255_000
            low.contains("mp4a") -> 225_000
            else -> 120_000
        }
        if (isDefaultTrack) score += 120_000
        if (channels == 2) score += 20_000
        return score
    }

    fun clearCaches() {
        resolvedCache.clear()
        searchCache.clear()
        relatedCache.clear()
        streamRoleByUrlKey.clear()
        StreamClientReliabilityTracker.clearAll()
        StreamUrlRefreshRegistry.clear()
    }

    fun isLikelyAudioStream(rawTitle: String, rawArtist: String = "", isVideoFlag: Boolean = false): Boolean {
        if (isVideoFlag) return false
        val tLow = rawTitle.lowercase(Locale.US)
        val aLow = rawArtist.lowercase(Locale.US)
        if (aLow.endsWith("- topic") || tLow.contains("official audio") || tLow.contains("audio only")) {
            return true
        }
        return videoKeywords.none { kw -> tLow.contains(kw) }
    }

    private fun sortTracksBeforeVideos(items: List<YtMusicItem>, videosOnly: Boolean): List<YtMusicItem> {
        if (videosOnly || items.size <= 1) return items
        val tracks = items.filter { !it.isVideo }
        val videos = items.filter { it.isVideo }
        return tracks + videos
    }

    private fun normalizeMatchText(raw: String): String {
        val nfd = Normalizer.normalize(raw.trim(), Normalizer.Form.NFD)
        return nfd
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9\\s\\u3040-\\u30ff\\u4e00-\\u9fff\\uac00-\\ud7af]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun cleanTrackMetadata(rawTitle: String, rawArtist: String): Pair<String, String> {
        var artist = rawArtist.replace(artistNoiseRegex, "").trim()
        var title = rawTitle
            .replace(titleNoiseRegex, "")
            .replace(trailingPipeNoiseRegex, "")
            .trim()

        val dashParts = title.split(" - ", " | ", " – ", limit = 2)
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

    fun buildBestYtThumbnail(videoId: String): String =
        "https://i.ytimg.com/vi/$videoId/maxresdefault.jpg"

    private fun fetchOEmbedMetadata(videoId: String): Pair<String, String>? = runCatching {
        val url = "https://www.youtube.com/oembed?url=https://www.youtube.com/watch?v=$videoId&format=json"
        val body = httpGet(url, fast = true) ?: return@runCatching null
        val obj = JSONObject(body)
        val t = obj.optString("title").trim()
        val a = obj.optString("author_name").trim()
        if (t.isBlank()) null else (t to a)
    }.getOrNull()

    suspend fun searchMusic(
        query: String,
        videosOnly: Boolean = false
    ): List<YtMusicItem> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext emptyList()

        extractYouTubeVideoId(clean)?.let { directId ->
            val info = resolveStreams(directId, requireVideo = videosOnly)
            val fallbackOEmbed = if (info?.title.isNullOrBlank()) fetchOEmbedMetadata(directId) else null
            val (cTitle, cArtist) = cleanTrackMetadata(
                info?.title?.ifBlank { fallbackOEmbed?.first ?: "Track ($directId)" }
                    ?: fallbackOEmbed?.first
                    ?: "Track ($directId)",
                info?.artist?.ifBlank { fallbackOEmbed?.second ?: "Stream" }
                    ?: fallbackOEmbed?.second
                    ?: "Stream"
            )
            return@withContext listOf(
                YtMusicItem(
                    videoId = directId,
                    title = cTitle,
                    artist = cArtist,
                    album = if (videosOnly) "Music Video" else "Official Audio",
                    durationSec = info?.durationSec ?: 210L,
                    thumbnailUrl = info?.thumbnailUrl?.ifBlank { "https://i.ytimg.com/vi/$directId/hqdefault.jpg" }
                        ?: "https://i.ytimg.com/vi/$directId/hqdefault.jpg",
                    viewsText = "DIRECT LINK",
                    isVideo = videosOnly
                )
            )
        }

        val cacheKey = "v2_tracks_first|${clean.lowercase(Locale.US)}|$videosOnly"
        searchCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < SEARCH_CACHE_TTL_MS && cached.isNotEmpty()) {
                return@withContext cached
            }
        }

        val innerTubeHits = sortTracksBeforeVideos(searchInnerTube(clean, videosOnly), videosOnly)
        if (innerTubeHits.isNotEmpty()) {
            searchCache[cacheKey] = System.currentTimeMillis() to innerTubeHits
            return@withContext innerTubeHits
        }

        val filter = if (videosOnly) "music_videos" else "music_songs"

        for (host in pipedHosts) {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val body = httpGet("$host/search?q=$encoded&filter=$filter")
                ?: httpGet("$host/search?q=$encoded&filter=videos")
                ?: continue
            val parsed = sortTracksBeforeVideos(parsePipedSearch(body, videosOnly), videosOnly)
            if (parsed.isNotEmpty()) {
                searchCache[cacheKey] = System.currentTimeMillis() to parsed
                return@withContext parsed
            }
        }

        for (host in invidiousHosts) {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val body = httpGet("$host/api/v1/search?q=$encoded&type=video") ?: continue
            val parsed = sortTracksBeforeVideos(parseInvidiousSearch(body, videosOnly), videosOnly)
            if (parsed.isNotEmpty()) {
                searchCache[cacheKey] = System.currentTimeMillis() to parsed
                return@withContext parsed
            }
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

    /**
     * Strict 3-Tier Official Video / Official Audio resolver:
     * Uses [YouTubeStreamVersionRouter] (Official MV -> Performance Video -> Artist-Official Visualizer),
     * falling back to clean Official Audio (`isVideo = false`) if none exists.
     */
    suspend fun findBestOfficialVideoOrAudio(title: String, artist: String): YtMusicItem? = withContext(Dispatchers.IO) {
        val cleanArtist = artist.takeIf {
            it.isNotBlank() && !it.equals("Unknown Artist", ignoreCase = true)
        }.orEmpty()

        val seed = YtMusicItem(
            videoId = "",
            title = title,
            artist = cleanArtist,
            album = "",
            durationSec = 0L,
            thumbnailUrl = "",
            isVideo = false
        )
        val routedVideo = runCatching {
            YouTubeStreamVersionRouter.resolveDetailedVideoCandidate(seed)
        }.getOrNull()

        if (routedVideo != null && routedVideo.isOfficialVideoVersion && routedVideo.item.videoId.length == 11) {
            return@withContext routedVideo.item.copy(isVideo = true)
        }

        val normTitle = normalizeMatchText(title)
        val normArtist = normalizeMatchText(cleanArtist)
        val titleTokens = normTitle.split(' ').filter { it.length >= 2 }

        val audioCandidates = searchMusic("$cleanArtist $title official audio".trim(), videosOnly = false)
            .filter { !it.videoId.startsWith("search_") && it.videoId.length == 11 }

        val bestAudio = TrackVersionGuard.pickBestVersionMatch(title, cleanArtist, audioCandidates)
            ?: audioCandidates.maxByOrNull { item ->
                val nt = normalizeMatchText(item.title)
                val na = normalizeMatchText(item.artist)
                val artistBonus = if (normArtist.isNotBlank() && (na.contains(normArtist) || nt.contains(normArtist))) 45 else 0
                val exactBonus = if (nt == normTitle) 260 else (YouTubeOfficialMetadataResolver.tokenOverlap(normTitle, nt) * 90f).toInt()
                val extraPen = YouTubeOfficialMetadataResolver.extraTitleWordPenalty(normTitle, nt, normArtist)
                exactBonus + artistBonus - extraPen
            }
            ?: audioCandidates.firstOrNull()

        bestAudio?.copy(isVideo = false)
    }

    suspend fun findVideoIdForTrack(title: String, artist: String): YtMusicItem? =
        findBestOfficialVideoOrAudio(title, artist)

    suspend fun fetchRelatedTracks(videoId: String): List<YtMusicItem> = withContext(Dispatchers.IO) {
        if (videoId.isBlank() || videoId.startsWith("search_")) return@withContext emptyList()
        relatedCache[videoId]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < SEARCH_CACHE_TTL_MS && cached.isNotEmpty()) {
                return@withContext cached
            }
        }

        val innerTubeRelated = runCatching {
            val payload = JSONObject().apply {
                put("videoId", videoId)
                put(
                    "context",
                    JSONObject().put(
                        "client",
                        JSONObject()
                            .put("clientName", "WEB")
                            .put("clientVersion", "2.20261101.01.00")
                            .put("hl", "en")
                            .put("gl", "US")
                    )
                )
            }
            val body = httpPostJson(
                url = "https://www.youtube.com/youtubei/v1/next?prettyPrint=false",
                json = payload.toString(),
                userAgent = CHROME_MOBILE_UA,
                fast = true
            ) ?: return@runCatching emptyList()
            val root = JSONObject(body)
            val collected = mutableListOf<YtMusicItem>()
            val seen = mutableSetOf(videoId)
            collectCompactVideoRenderers(root, seen, collected)
            sortTracksBeforeVideos(collected.take(18), videosOnly = false)
        }.getOrDefault(emptyList())

        if (innerTubeRelated.isNotEmpty()) {
            relatedCache[videoId] = System.currentTimeMillis() to innerTubeRelated
            return@withContext innerTubeRelated
        }

        for (host in pipedHosts) {
            val body = httpGet("$host/streams/$videoId", fast = true) ?: continue
            val parsed = runCatching {
                val arr = JSONObject(body).optJSONArray("relatedStreams") ?: return@runCatching emptyList()
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val url = o.optString("url")
                        val vid = url.substringAfter("v=", "").substringBefore("&").ifBlank { url.substringAfterLast("/") }
                        if (vid.length !in 8..16 || vid == videoId) continue
                        val (cTitle, cArtist) = cleanTrackMetadata(
                            o.optString("title").ifBlank { "Track" },
                            o.optString("uploaderName").ifBlank { "Stream" }
                        )
                        add(
                            YtMusicItem(
                                videoId = vid,
                                title = cTitle,
                                artist = cArtist,
                                album = "Up Next",
                                durationSec = o.optLong("duration", 200L),
                                thumbnailUrl = o.optString("thumbnail").ifBlank { "https://i.ytimg.com/vi/$vid/hqdefault.jpg" },
                                viewsText = "RELATED",
                                isVideo = false
                            )
                        )
                    }
                }.take(18)
            }.getOrDefault(emptyList())
            if (parsed.isNotEmpty()) {
                relatedCache[videoId] = System.currentTimeMillis() to parsed
                return@withContext parsed
            }
        }
        emptyList()
    }

    private fun collectCompactVideoRenderers(
        node: Any?,
        seenIds: MutableSet<String>,
        out: MutableList<YtMusicItem>
    ) {
        if (out.size >= 18 || node == null) return
        when (node) {
            is JSONObject -> {
                val vr = node.optJSONObject("compactVideoRenderer") ?: node.optJSONObject("videoRenderer")
                if (vr != null) {
                    val vid = vr.optString("videoId").trim()
                    if (vid.length == 11 && seenIds.add(vid)) {
                        val rawTitle = extractYtText(vr.optJSONObject("title")).trim()
                        if (rawTitle.isNotBlank()) {
                            val rawArtist = extractYtText(vr.optJSONObject("shortBylineText"))
                                .ifBlank { extractYtText(vr.optJSONObject("longBylineText")) }
                                .ifBlank { "Stream" }
                            val (cTitle, cArtist) = cleanTrackMetadata(rawTitle, rawArtist)
                            val durText = extractYtText(vr.optJSONObject("lengthText"))
                            val thumb = extractBestThumbnail(vr.optJSONObject("thumbnail"))
                                .ifBlank { "https://i.ytimg.com/vi/$vid/hqdefault.jpg" }
                            out.add(
                                YtMusicItem(
                                    videoId = vid,
                                    title = cTitle,
                                    artist = cArtist,
                                    album = "Up Next",
                                    durationSec = parseDurationTextToSec(durText),
                                    thumbnailUrl = thumb,
                                    viewsText = "RELATED",
                                    isVideo = !isLikelyAudioStream(rawTitle, rawArtist, false)
                                )
                            )
                        }
                    }
                    return
                }
                val keys = node.keys()
                while (keys.hasNext() && out.size < 18) {
                    collectCompactVideoRenderers(node.opt(keys.next()), seenIds, out)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    if (out.size >= 18) break
                    collectCompactVideoRenderers(node.opt(i), seenIds, out)
                }
            }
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
                            .put("clientVersion", "2.20261101.01.00")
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
                    .ifBlank { "Playlist" }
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
                val title = root.optString("name").ifBlank { "Playlist" }
                val arr = root.optJSONArray("relatedStreams") ?: return@runCatching null
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val url = o.optString("url")
                        val vid = url.substringAfter("v=", "").substringBefore("&").ifBlank { url.substringAfterLast("/") }
                        if (vid.length !in 8..16) continue
                        val (cTitle, cArtist) = cleanTrackMetadata(
                            o.optString("title").ifBlank { "Track" },
                            o.optString("uploaderName").ifBlank { "Stream" }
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
        "Playlist" to emptyList()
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
                                .ifBlank { "Stream" }
                            val (cTitle, cArtist) = cleanTrackMetadata(rawTitle, rawArtist)
                            val durText = extractYtText(vr.optJSONObject("lengthText"))
                            val thumb = extractBestThumbnail(vr.optJSONObject("thumbnail"))
                                .ifBlank { "https://i.ytimg.com/vi/$vid/hqdefault.jpg" }
                            out.add(
                                YtMusicItem(
                                    videoId = vid,
                                    title = cTitle,
                                    artist = cArtist,
                                    album = "Playlist",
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
            .filter {
                it.length >= 2 &&
                    !it.equals("Unknown Artist", ignoreCase = true) &&
                    !it.equals("YouTube Music", ignoreCase = true) &&
                    !it.equals("Stream", ignoreCase = true)
            }
            .distinct()
        val seedA = cleanArtists.firstOrNull()
        val seedB = cleanArtists.getOrNull(1)
        val seedC = cleanArtists.getOrNull(2)
        val seedTitle = seedTitles.firstOrNull { it.length >= 3 }

        val queries = when (mixType) {
            "QUICK_PICKS" -> listOfNotNull(
                seedA?.let { "$it top songs official audio" },
                seedB?.let { "$it similar artists official audio" },
                if (seedA == null) "trending pop indie rnb official audio 2026" else null
            )
            "DEEP_CUTS" -> listOfNotNull(
                seedA?.let { "$it acoustic live session remix audio" },
                seedTitle?.let { "$it b-side live version" },
                seedC?.let { "$it hidden gems official audio" },
                if (seedA == null) "underground chill electronic soul vinyl mix audio" else null
            )
            else -> listOfNotNull(
                if (seedA != null && seedTitle != null) "$seedA $seedTitle radio mix official audio" else null,
                seedA?.let { "$it radio playlist official audio" },
                seedB?.let { "$it essentials official audio" },
                if (seedA == null) "personalized pop chill vibes official audio mix 2026" else null
            )
        }.take(3)

        val batched = coroutineScope {
            queries.map { q ->
                async(Dispatchers.IO) {
                    runCatching { searchMusic(q, videosOnly = false) }.getOrDefault(emptyList())
                }
            }.awaitAll()
        }.flatten()

        val seenIds = mutableSetOf<String>()
        val deduped = batched.filter { it.videoId.isNotBlank() && seenIds.add(it.videoId) }
        val artistOccurrenceIndex = mutableMapOf<String, Int>()
        val scored = deduped.map { item ->
            val aKey = item.artist.lowercase(Locale.US)
            val count = artistOccurrenceIndex[aKey] ?: 0
            artistOccurrenceIndex[aKey] = count + 1
            var score = 100 - count * 18
            if (isLikelyAudioStream(item.title, item.artist, item.isVideo)) score += 35
            if (cleanArtists.any { a -> item.artist.contains(a, ignoreCase = true) }) score += 20
            if (item.durationSec in 90L..420L) score += 15
            item to score
        }
        val ranked = scored
            .sortedByDescending { it.second }
            .map { it.first }
            .take(24)
        sortTracksBeforeVideos(ranked, videosOnly = false)
    }

    suspend fun fetchMoodMix(mood: String): List<YtMusicItem> {
        val q = moodPresets.firstOrNull { it.first.equals(mood, ignoreCase = true) }?.second
            ?: "$mood music official audio"
        return searchMusic(q, videosOnly = false)
    }

    suspend fun fetchNewMusicVideos(): List<YtMusicItem> = coroutineScope {
        val queries = listOf(
            "official music video 2026 vevo",
            "new official music video pop hits",
            "official music video kpop rnb hiphop"
        )
        val combined = queries.map { q ->
            async(Dispatchers.IO) {
                runCatching { searchMusic(q, videosOnly = true) }.getOrDefault(emptyList())
            }
        }.awaitAll().flatten().distinctBy { it.videoId }
        val strictOfficial = OfficialVideoFilter.filterOfficialVideos(combined)
        strictOfficial.ifEmpty {
            combined.filter { item ->
                val low = item.title.lowercase(Locale.US)
                (low.contains("official music video") || low.contains("official video") || low.contains("official m/v")) &&
                    OfficialVideoFilter.scoreOfficialVideo(item) >= 0
            }
        }.map { it.copy(isVideo = true) }
    }

    suspend fun fetchGenreRadio(genre: String): List<YtMusicItem> {
        return searchMusic("$genre official songs mix", videosOnly = false)
    }

    suspend fun prefetchStreams(videoId: String) {
        if (videoId.isBlank() || videoId.startsWith("search_")) return
        val cached = resolvedCache[videoId]
        if (cached != null &&
            System.currentTimeMillis() - cached.first < STREAM_CACHE_TTL_MS &&
            !StreamUserAgentRegistry.isNearExpiry(cached.second.audioStreamUrl)
        ) return
        runCatching { resolveStreams(videoId, forceRefresh = false) }
    }

    private fun registerStreamsInUaRegistry(streams: YtResolvedStreams) {
        fun registerUrl(url: String?, ua: String, isVideoUrl: Boolean) {
            if (url.isNullOrBlank()) return
            StreamUserAgentRegistry.register(url, ua)
            StreamUrlRefreshRegistry.registerVideoId(url, streams.videoId)
            val key = StreamUserAgentRegistry.extractKey(url)
            if (key.isNotBlank()) {
                streamRoleByUrlKey[key] = streams.sourceClient to isVideoUrl
                if (streamRoleByUrlKey.size > 300) {
                    streamRoleByUrlKey.keys.take(60).forEach { streamRoleByUrlKey.remove(it) }
                }
            }
        }

        registerUrl(streams.audioStreamUrl, streams.userAgent, isVideoUrl = false)
        registerUrl(streams.videoStreamUrl, streams.userAgent, isVideoUrl = true)
        streams.videoVariants.forEach { v ->
            registerUrl(v.videoUrl, v.userAgent, isVideoUrl = true)
            registerUrl(v.audioUrl, v.userAgent, isVideoUrl = false)
        }
    }

    suspend fun resolveStreams(
        videoId: String,
        forceRefresh: Boolean = false,
        excludeClients: Set<String> = emptySet(),
        requireVideo: Boolean = false
    ): YtResolvedStreams? = withContext(Dispatchers.IO) {
        if (videoId.isBlank() || videoId.startsWith("search_")) return@withContext null

        if (!forceRefresh && excludeClients.isEmpty()) {
            resolvedCache[videoId]?.let { (ts, cached) ->
                val freshInCache = System.currentTimeMillis() - ts < STREAM_CACHE_TTL_MS
                val urlNotExpiring = !StreamUserAgentRegistry.isNearExpiry(cached.audioStreamUrl, bufferSec = 90L) &&
                    !StreamUserAgentRegistry.isNearExpiry(cached.videoStreamUrl, bufferSec = 90L)
                val satisfiesVideoReq = !requireVideo ||
                    (cached.videoVariants.isNotEmpty() && !cached.videoStreamUrl.isNullOrBlank())
                if (freshInCache && urlNotExpiring && satisfiesVideoReq &&
                    !StreamClientReliabilityTracker.isCoolingDown(cached.sourceClient)
                ) {
                    registerStreamsInUaRegistry(cached)
                    return@withContext cached
                }
            }
        } else {
            resolvedCache.remove(videoId)
        }

        val fallbackAudioCandidate = AtomicReference<YtResolvedStreams?>(null)

        suspend fun verifyCandidateAsync(parsed: YtResolvedStreams, ua: String): YtResolvedStreams? {
            if (parsed.audioStreamUrl.isNullOrBlank() &&
                parsed.videoStreamUrl.isNullOrBlank() &&
                parsed.videoVariants.isEmpty()
            ) return null

            val audioOk = parsed.audioStreamUrl?.let { quickVerifyStreamUrlAsync(it, ua) } ?: false

            // FAST AUDIO PATH: When playing audio-only, never waste 2-6 HTTP round-trips probing video variants
            if (!requireVideo && audioOk && !parsed.audioStreamUrl.isNullOrBlank()) {
                StreamClientReliabilityTracker.recordSuccess(parsed.sourceClient)
                return parsed
            }

            val verifiedVariants = mutableListOf<YtVideoVariant>()
            // Probe top 3 video variants in parallel (1080p-first!) so video starts in < 400ms
            val topProbes = parsed.videoVariants.take(3)
            val probeResults = coroutineScope {
                topProbes.map { v ->
                    async {
                        val vidOk = quickVerifyStreamUrlAsync(v.videoUrl, v.userAgent)
                        val vAudioOk = if (v.isMuxed) {
                            true
                        } else {
                            val aUrl = v.audioUrl
                            !aUrl.isNullOrBlank() && (if (aUrl == parsed.audioStreamUrl) audioOk else quickVerifyStreamUrlAsync(aUrl, v.userAgent))
                        }
                        if (vidOk && vAudioOk) v else null
                    }
                }.mapNotNull { it.await() }
            }
            verifiedVariants.addAll(probeResults)

            if (verifiedVariants.isNotEmpty()) {
                val lead = verifiedVariants.first()
                val rest = parsed.videoVariants.filterNot { candidate -> verifiedVariants.any { it.id == candidate.id } }
                StreamClientReliabilityTracker.recordSuccess(parsed.sourceClient)
                return parsed.copy(
                    videoStreamUrl = lead.videoUrl,
                    audioStreamUrl = if (audioOk) parsed.audioStreamUrl else lead.audioUrl ?: lead.videoUrl,
                    videoVariants = verifiedVariants + rest
                )
            }

            if (audioOk && !parsed.audioStreamUrl.isNullOrBlank()) {
                val audioOnlyRes = parsed.copy(videoStreamUrl = null, videoVariants = emptyList())
                fallbackAudioCandidate.compareAndSet(null, audioOnlyRes)
                if (!requireVideo) {
                    StreamClientReliabilityTracker.recordSuccess(parsed.sourceClient)
                    return audioOnlyRes
                }
                return null
            }

            StreamClientReliabilityTracker.recordFailure(parsed.sourceClient)
            return null
        }

        val activeProfiles = playerProfiles
            .filterNot { excludeClients.contains(it.profileKey) }
            .filterNot { requireVideo && it.profileKey == "ANDROID_MUSIC" }
            .sortedByDescending { p ->
                val coolPenalty = if (StreamClientReliabilityTracker.isCoolingDown(p.profileKey)) -50 else 0
                StreamClientReliabilityTracker.scoreOf(p.profileKey) + coolPenalty
            }
            .ifEmpty { playerProfiles }

        // Two-tier cancellable race:
        // Tier 1 races native Innertube clients (ANDROID_VR, IOS, ANDROID, TVHTML5, VISIONOS) with true OkHttp call.cancel().
        // Tier 2 (Piped/Invidious) only fires after 1.8s if Tier 1 hasn't returned a verified winner
        val resolved = withTimeoutOrNull(7_500L) {
            coroutineScope {
                val winner = Channel<YtResolvedStreams>(capacity = Channel.UNLIMITED)
                val jobs = mutableListOf<kotlinx.coroutines.Job>()
                activeProfiles.forEach { profile ->
                    jobs.add(launch {
                        val parsed = resolveViaInnerTubeProfileAsync(videoId, profile) ?: return@launch
                        verifyCandidateAsync(parsed, profile.userAgent)?.let { winner.trySend(it) }
                    })
                }
                val tier2Job = launch {
                    delay(1_850L)
                    if (!excludeClients.contains("PIPED")) {
                        pipedHosts.take(3).forEach { host ->
                            launch {
                                val body = httpGetAsync("$host/streams/$videoId", fast = true) ?: return@launch
                                val parsed = parsePipedStreams(videoId, body) ?: return@launch
                                verifyCandidateAsync(parsed, CHROME_MOBILE_UA)?.let { winner.trySend(it) }
                            }
                        }
                    }
                    if (!excludeClients.contains("INVIDIOUS")) {
                        invidiousHosts.take(3).forEach { host ->
                            launch {
                                val body = httpGetAsync("$host/api/v1/videos/$videoId", fast = true) ?: return@launch
                                val parsed = parseInvidiousStreams(videoId, body) ?: return@launch
                                verifyCandidateAsync(parsed, CHROME_MOBILE_UA)?.let { winner.trySend(it) }
                            }
                        }
                    }
                }
                jobs.add(tier2Job)
                val watcher = launch {
                    jobs.forEach { it.join() }
                    winner.close()
                }
                val firstVerified = winner.receiveCatching().getOrNull()
                watcher.cancel()
                jobs.forEach { it.cancel() }
                firstVerified
            }
        } ?: fallbackAudioCandidate.get() ?: return@withContext null

        val (cTitle, cArtist) = cleanTrackMetadata(resolved.title, resolved.artist)
        val finalStreams = resolved.copy(
            title = cTitle,
            artist = cArtist,
            thumbnailUrl = resolved.thumbnailUrl.ifBlank { "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" }
        )
        registerStreamsInUaRegistry(finalStreams)
        val existingCached = resolvedCache[videoId]?.second
        val shouldStore = finalStreams.videoVariants.isNotEmpty() || existingCached == null || existingCached.videoVariants.isEmpty()
        if (shouldStore) {
            resolvedCache[videoId] = System.currentTimeMillis() to finalStreams
        }
        finalStreams
    }

    private suspend fun quickVerifyStreamUrlAsync(url: String, userAgent: String): Boolean = runCatching {
        if (!url.startsWith("http")) return false
        val isHls = url.contains(".m3u8", ignoreCase = true) || url.contains("manifest/hls", ignoreCase = true)
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent.ifBlank { DEFAULT_PLAYBACK_UA })
            .header("Accept", "*/*")
            .header("Accept-Encoding", "identity")
            .get()
        if (!isHls && !url.contains("range=", ignoreCase = true)) {
            builder.header("Range", "bytes=0-4095")
        }
        executeCallCancellable(probeClient, builder.build()) { resp ->
            if (resp.code !in 200..299) return@executeCallCancellable false
            val ct = resp.header("Content-Type").orEmpty().lowercase(Locale.US)
            if (ct.contains("text/html")) return@executeCallCancellable false
            if (isHls) {
                val head = resp.body?.string()?.take(2048).orEmpty()
                head.contains("#EXTM3U", ignoreCase = true) && head.contains("http", ignoreCase = true)
            } else {
                val buf = ByteArray(256)
                val read = resp.body?.byteStream()?.read(buf) ?: -1
                read > 32
            }
        } ?: false
    }.getOrDefault(false)

    private fun searchInnerTube(query: String, videosOnly: Boolean): List<YtMusicItem> {
        val qLow = query.lowercase(Locale.US)
        val alreadyQualified = qLow.contains("official") ||
            qLow.contains("music video") ||
            qLow.contains("visualizer") ||
            qLow.contains(" mv") ||
            qLow.contains("audio") ||
            qLow.contains("live performance") ||
            qLow.contains("cover") ||
            qLow.contains("remix") ||
            qLow.contains("slowed") ||
            qLow.contains("sped up") ||
            qLow.contains("nightcore") ||
            qLow.contains("acoustic") ||
            qLow.contains("unplugged") ||
            qLow.contains("live ") ||
            qLow.contains(" live") ||
            qLow.contains("piano") ||
            qLow.contains("guitar") ||
            qLow.contains("lyrics") ||
            qLow.contains("mashup") ||
            qLow.contains("acapella") ||
            qLow.contains("karaoke") ||
            qLow.contains("instrumental") ||
            qLow.contains("session") ||
            qLow.contains("fancam")
        // Preserve exact user search query so non-official covers, indie uploads, live clips,
        // and fan videos are freely discoverable in Search & Hub (never force-rewrite with "official")
        val finalQuery = query.trim()
        val payload = JSONObject().apply {
            put("query", finalQuery)
            put("params", "EgIQAQ%3D%3D")
            put(
                "context",
                JSONObject().put(
                    "client",
                    JSONObject()
                        .put("clientName", "WEB")
                        .put("clientVersion", "2.20261101.01.00")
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
                                .ifBlank { "Stream" }
                            val (cTitle, cArtist) = cleanTrackMetadata(rawTitle, rawArtist)
                            val durText = extractYtText(vr.optJSONObject("lengthText"))
                            val viewsText = extractYtText(vr.optJSONObject("shortViewCountText"))
                                .ifBlank { extractYtText(vr.optJSONObject("viewCountText")) }
                            val thumb = extractBestThumbnail(vr.optJSONObject("thumbnail"))
                                .ifBlank { "https://i.ytimg.com/vi/$vid/hqdefault.jpg" }
                            val detectedVideo = videosOnly || !isLikelyAudioStream(rawTitle, rawArtist, videosOnly)
                            out.add(
                                YtMusicItem(
                                    videoId = vid,
                                    title = cTitle,
                                    artist = cArtist,
                                    album = if (detectedVideo) "Music Video" else "Official Audio",
                                    durationSec = parseDurationTextToSec(durText),
                                    thumbnailUrl = thumb,
                                    viewsText = viewsText,
                                    isVideo = detectedVideo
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
        val profileKey: String,
        val clientName: String,
        val clientVersion: String,
        val clientIdHeader: String,
        val userAgent: String,
        val extraFields: Map<String, Any> = emptyMap(),
        val thirdPartyEmbedUrl: String? = null,
        val playerParams: String? = null
    )

    private val playerProfiles = listOf(
        // ANDROID_VR returns clean direct adaptive audio (251 Opus / 140 AAC) & HD video without PO-token 403s
        InnerTubeClientProfile(
            profileKey = "ANDROID_VR",
            clientName = "ANDROID_VR",
            clientVersion = "1.61.48",
            clientIdHeader = "28",
            userAgent = "com.google.android.apps.youtube.vr.oculus/1.61.48 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip",
            extraFields = mapOf(
                "deviceMake" to "Oculus",
                "deviceModel" to "Quest 3",
                "androidSdkVersion" to 32,
                "osName" to "Android",
                "osVersion" to "12L"
            )
        ),
        InnerTubeClientProfile(
            profileKey = "IOS_2AMB",
            clientName = "IOS",
            clientVersion = "20.14.2",
            clientIdHeader = "5",
            userAgent = IOS_YT_UA,
            extraFields = mapOf(
                "deviceMake" to "Apple",
                "deviceModel" to "iPhone16,2",
                "osName" to "iPhone",
                "osVersion" to "18.4.0.22E240"
            ),
            playerParams = "2AMB"
        ),
        InnerTubeClientProfile(
            profileKey = "ANDROID_2AMB",
            clientName = "ANDROID",
            clientVersion = "20.10.38",
            clientIdHeader = "3",
            userAgent = "com.google.android.youtube/20.10.38 (Linux; U; Android 15; Pixel 9) gzip",
            extraFields = mapOf(
                "deviceMake" to "Google",
                "deviceModel" to "Pixel 9",
                "androidSdkVersion" to 35,
                "osName" to "Android",
                "osVersion" to "15"
            ),
            playerParams = "2AMB"
        ),
        InnerTubeClientProfile(
            profileKey = "TVHTML5_EMBED",
            clientName = "TVHTML5_SIMPLY_EMBEDDED_PLAYER",
            clientVersion = "2.0",
            clientIdHeader = "85",
            userAgent = TV_EMBED_UA,
            thirdPartyEmbedUrl = "https://www.youtube.com/"
        ),
        InnerTubeClientProfile(
            profileKey = "WEB_EMBEDDED",
            clientName = "WEB_EMBEDDED_PLAYER",
            clientVersion = "1.20250401.01.00",
            clientIdHeader = "56",
            userAgent = WEB_EMBED_UA,
            thirdPartyEmbedUrl = "https://www.youtube.com/"
        ),
        InnerTubeClientProfile(
            profileKey = "VISIONOS",
            clientName = "VISIONOS",
            clientVersion = "0.1",
            clientIdHeader = "101",
            userAgent = VISIONOS_YT_UA,
            extraFields = mapOf(
                "deviceMake" to "Apple",
                "deviceModel" to "RealityDevice14,1",
                "osName" to "visionOS",
                "osVersion" to "2.0"
            ),
            playerParams = "2AMB"
        ),
        InnerTubeClientProfile(
            profileKey = "ANDROID_MUSIC",
            clientName = "ANDROID_MUSIC",
            clientVersion = "7.29.52",
            clientIdHeader = "21",
            userAgent = "com.google.android.apps.youtube.music/7.29.52 (Linux; U; Android 14) gzip",
            extraFields = mapOf("androidSdkVersion" to 34, "osName" to "Android", "osVersion" to "14"),
            playerParams = "2AMB"
        )
    )

    private suspend fun resolveViaInnerTubeProfileAsync(videoId: String, profile: InnerTubeClientProfile): YtResolvedStreams? {
        val clientObj = JSONObject()
            .put("clientName", profile.clientName)
            .put("clientVersion", profile.clientVersion)
            .put("hl", "en")
            .put("gl", "US")
        profile.extraFields.forEach { (k, v) -> clientObj.put(k, v) }

        val contextObj = JSONObject().put("client", clientObj)
        profile.thirdPartyEmbedUrl?.let { embed ->
            contextObj.put("thirdParty", JSONObject().put("embedUrl", embed))
        }

        val payload = JSONObject()
            .put("videoId", videoId)
            .put("contentCheckOk", true)
            .put("racyCheckOk", true)
            .put("context", contextObj)
        profile.playerParams?.takeIf { it.isNotBlank() }?.let { p ->
            payload.put("params", p)
        }

        val isWebClient = profile.clientName.startsWith("WEB") || profile.clientName.startsWith("TVHTML5")
        val headers = buildMap {
            put("X-YouTube-Client-Name", profile.clientIdHeader)
            put("X-YouTube-Client-Version", profile.clientVersion)
            if (isWebClient) {
                put("Origin", "https://www.youtube.com")
                put("Referer", "https://www.youtube.com/")
            }
        }

        val body = httpPostJsonAsync(
            url = "https://www.youtube.com/youtubei/v1/player?prettyPrint=false",
            json = payload.toString(),
            userAgent = profile.userAgent,
            extraHeaders = headers,
            fast = true,
            includeWebOrigin = isWebClient
        ) ?: return null

        val parsed = parseInnerTubePlayer(videoId, body, profile.userAgent, profile.profileKey)
        return parsed?.takeIf {
            !it.audioStreamUrl.isNullOrBlank() ||
                !it.videoStreamUrl.isNullOrBlank() ||
                it.videoVariants.isNotEmpty()
        }
    }

    private fun parseInnerTubePlayer(
        videoId: String,
        body: String,
        userAgent: String,
        clientKey: String
    ): YtResolvedStreams? = runCatching {
        val root = JSONObject(body)
        val playabilityStatus = root.optJSONObject("playabilityStatus")?.optString("status").orEmpty()
        if (playabilityStatus.isNotBlank() && !playabilityStatus.equals("OK", ignoreCase = true)) {
            return@runCatching null
        }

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
                val mime = f.optString("mimeType").lowercase(Locale.US)
                val hasMuxedAudio = mime.contains("mp4a") || mime.contains("opus") ||
                    f.optInt("audioChannels", 0) > 0 ||
                    f.optString("audioQuality").isNotBlank() ||
                    f.optInt("itag", 0) in setOf(18, 22, 37)
                if (!hasMuxedAudio || !isSafeHardwareVideoMime(mime)) continue
                val height = f.optInt("height", 360).coerceAtLeast(144)
                val fps = f.optInt("fps", 30)
                val bitrateKbps = (f.optInt("bitrate", 0) / 1000).coerceAtLeast(0)
                val label = buildString {
                    append("${height}p")
                    if (fps >= 50) append("60")
                }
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
                        isHls = false,
                        userAgent = userAgent
                    )
                )
            }
        }

        val adaptive = streaming.optJSONArray("adaptiveFormats")
        if (adaptive != null) {
            for (i in 0 until adaptive.length()) {
                val f = adaptive.optJSONObject(i) ?: continue
                val url = f.optString("url").trim()
                if (!url.startsWith("http")) continue
                val mime = f.optString("mimeType").lowercase(Locale.US)
                val bitrate = f.optInt("bitrate", 0)
                val itag = f.optInt("itag", 0)

                if (mime.startsWith("audio/")) {
                    val channels = f.optInt("audioChannels", 2).coerceAtLeast(1)
                    val audioTrackObj = f.optJSONObject("audioTrack")
                    val trackName = audioTrackObj?.optString("displayName").orEmpty().lowercase(Locale.US)
                    if (trackName.contains("descriptive")) continue
                    val isDefault = audioTrackObj?.optBoolean("audioIsDefault", true) ?: true

                    val score = scoreStereoAudioFormat(mime, itag, bitrate, channels, isDefault)
                    if (score > bestAudioScore) {
                        bestAudioScore = score
                        bestAudio = url
                    }
                } else if (isSafeHardwareVideoMime(mime)) {
                    val height = f.optInt("height", 0)
                    // Allow up to 2160p (4K UHD) for crisp video playback
                    if (height in 240..2160) {
                        val fps = f.optInt("fps", 30)
                        val isH264 = mime.contains("avc1") || mime.contains("mp4")
                        val label = when {
                            height >= 2160 -> "4K${if (fps >= 50) "60" else ""} UHD"
                            height >= 1440 -> "1440p${if (fps >= 50) "60" else ""} QHD"
                            height >= 1080 -> "1080p${if (fps >= 50) "60" else ""} HD"
                            height >= 720 -> "720p${if (fps >= 50) "60" else ""} HD"
                            else -> "${height}p"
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
                                isHls = false,
                                userAgent = userAgent
                            )
                        )
                    }
                }
            }
        }

        val hls = streaming.optString("hlsManifestUrl").takeIf { it.startsWith("http") }
        val sortedMuxed = muxedVariants.sortedByDescending { it.height * 10 + it.bitrateKbps }
        val preferHlsFirst = hls != null && (clientKey.startsWith("IOS") || clientKey == "VISIONOS")
        if (bestAudio == null) bestAudio = hls ?: sortedMuxed.firstOrNull()?.videoUrl

        val hlsVariant = hls?.let {
            listOf(
                YtVideoVariant(
                    id = "hls_auto",
                    label = "AUTO HD",
                    height = 1080,
                    videoUrl = it,
                    audioUrl = null,
                    bitrateKbps = 0,
                    fps = 60,
                    isMuxed = true,
                    isHls = true,
                    userAgent = userAgent
                )
            )
        }.orEmpty()

        // Sort adaptive variants highest resolution first (4K -> 1440p -> 1080p60 -> 720p60 -> 480p)
        val mergedAdaptive = if (!bestAudio.isNullOrBlank() && !bestAudio.contains(".m3u8", ignoreCase = true)) {
            adaptiveVideoRaw
                .sortedWith(
                    compareByDescending<YtVideoVariant> { it.height }
                        .thenByDescending { it.fps }
                        .thenByDescending { if (it.id.contains("mp4")) 1 else 0 }
                        .thenByDescending { it.bitrateKbps }
                )
                .distinctBy { it.height }
                .map { it.copy(audioUrl = bestAudio) }
        } else {
            emptyList()
        }

        // Prefer smooth 1080p/720p as default lead variant so mobile playback starts fast without 4K stalls,
        // while keeping 1440p/4K cleanly selectable in the quality menu
        val hd1080And720 = mergedAdaptive.filter { it.height in 720..1080 }
        val uhdAdaptive = mergedAdaptive.filter { it.height > 1080 }
        val sdAdaptive = mergedAdaptive.filter { it.height < 720 }
        val orderedVariants = if (preferHlsFirst) {
            hlsVariant + hd1080And720 + uhdAdaptive + sortedMuxed + sdAdaptive
        } else {
            hd1080And720 + uhdAdaptive + hlsVariant + sdAdaptive + sortedMuxed
        }

        val allVariants = orderedVariants
            .distinctBy { "${it.height}_${it.isMuxed}_${it.isHls}" }
            .take(8)

        val primaryVideo = allVariants.firstOrNull()?.videoUrl ?: hls ?: sortedMuxed.firstOrNull()?.videoUrl
        val detailThumb = extractBestThumbnail(details?.optJSONObject("thumbnail"))
            .ifBlank { "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" }

        // never overwrite direct adaptive stereo bestAudio with an HLS video+audio manifest
        val resolvedAudio = bestAudio ?: hls ?: sortedMuxed.firstOrNull()?.videoUrl

        YtResolvedStreams(
            videoId = videoId,
            audioStreamUrl = resolvedAudio,
            videoStreamUrl = primaryVideo,
            title = details?.optString("title").orEmpty(),
            artist = details?.optString("author").orEmpty(),
            thumbnailUrl = detailThumb,
            durationSec = details?.optString("lengthSeconds")?.toLongOrNull() ?: 0L,
            videoVariants = allVariants,
            userAgent = userAgent,
            sourceClient = clientKey,
            description = details?.optString("shortDescription").orEmpty()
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
                val rawArtist = o.optString("uploaderName").trim().ifBlank { "Stream" }
                val (cTitle, cArtist) = cleanTrackMetadata(rawTitle, rawArtist)
                val dur = o.optLong("duration", 0L).coerceAtLeast(0L)
                val thumb = o.optString("thumbnail").trim()
                    .ifBlank { "https://i.ytimg.com/vi/$vid/hqdefault.jpg" }
                val views = o.optLong("views", -1L)
                val detectedVideo = videosOnly || !isLikelyAudioStream(rawTitle, rawArtist, videosOnly)
                add(
                    YtMusicItem(
                        videoId = vid,
                        title = cTitle,
                        artist = cArtist,
                        album = if (detectedVideo) "Music Video" else "Official Audio",
                        durationSec = dur,
                        thumbnailUrl = thumb,
                        viewsText = formatViews(views),
                        isVideo = detectedVideo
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
                val rawArtist = o.optString("author").trim().ifBlank { "Stream" }
                val (cTitle, cArtist) = cleanTrackMetadata(rawTitle, rawArtist)
                val dur = o.optLong("lengthSeconds", 0L).coerceAtLeast(0L)
                val views = o.optLong("viewCount", -1L)
                val detectedVideo = videosOnly || !isLikelyAudioStream(rawTitle, rawArtist, videosOnly)
                add(
                    YtMusicItem(
                        videoId = vid,
                        title = cTitle,
                        artist = cArtist,
                        album = if (detectedVideo) "Music Video" else "Official Audio",
                        durationSec = dur,
                        thumbnailUrl = "https://i.ytimg.com/vi/$vid/hqdefault.jpg",
                        viewsText = formatViews(views),
                        isVideo = detectedVideo
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun parsePipedStreams(videoId: String, body: String): YtResolvedStreams? = runCatching {
        val root = JSONObject(body)
        val audioArr = root.optJSONArray("audioStreams")
        var bestAudio: String? = null
        var bestAudioScore = -1
        if (audioArr != null) {
            for (i in 0 until audioArr.length()) {
                val s = audioArr.optJSONObject(i) ?: continue
                val url = s.optString("url").trim()
                val mime = s.optString("mimeType").lowercase(Locale.US)
                val codec = s.optString("codec").lowercase(Locale.US)
                val bitrate = s.optInt("bitrate", 0)
                val itag = s.optInt("itag", 0)
                if (!url.startsWith("http")) continue
                val fullMime = if (codec.isNotBlank() && !mime.contains("codecs=")) "$mime; codecs=\"$codec\"" else mime
                val score = scoreStereoAudioFormat(fullMime, itag, bitrate, channels = 2, isDefaultTrack = true)
                if (score > bestAudioScore) {
                    bestAudioScore = score
                    bestAudio = url
                }
            }
        }
        val hls = root.optString("hls").takeIf { it.startsWith("http") }
        val videoArr = root.optJSONArray("videoStreams")
        val muxed = mutableListOf<YtVideoVariant>()
        val adaptive = mutableListOf<YtVideoVariant>()
        if (videoArr != null) {
            for (i in 0 until videoArr.length()) {
                val s = videoArr.optJSONObject(i) ?: continue
                val url = s.optString("url").trim()
                val mime = s.optString("mimeType").lowercase(Locale.US)
                val codec = s.optString("codec").lowercase(Locale.US)
                if (unstableVideoCodecs.any { codec.contains(it) || mime.contains(it) }) continue
                val videoOnly = s.optBoolean("videoOnly", true)
                val height = s.optInt("height", 360)
                val fps = s.optInt("fps", 30)
                val bitrateKbps = (s.optInt("bitrate", 0) / 1000).coerceAtLeast(0)
                if (url.startsWith("http") && height <= 2160 && (!videoOnly || !bestAudio.isNullOrBlank())) {
                    val label = when {
                        height >= 2160 -> "4K${if (fps >= 50) "60" else ""} UHD"
                        height >= 1440 -> "1440p${if (fps >= 50) "60" else ""} QHD"
                        height >= 1080 -> "1080p${if (fps >= 50) "60" else ""} HD"
                        height >= 720 -> "720p${if (fps >= 50) "60" else ""} HD"
                        else -> "${height}p"
                    }
                    val v = YtVideoVariant(
                        id = "piped_${height}_${if (videoOnly) "adp" else "mux"}_$i",
                        label = label,
                        height = height,
                        videoUrl = url,
                        audioUrl = if (videoOnly) bestAudio else null,
                        bitrateKbps = bitrateKbps,
                        fps = fps,
                        isMuxed = !videoOnly,
                        isHls = false,
                        userAgent = CHROME_MOBILE_UA
                    )
                    if (videoOnly) adaptive.add(v) else muxed.add(v)
                }
            }
        }
        val hlsList = hls?.let {
            listOf(
                YtVideoVariant(
                    id = "piped_hls",
                    label = "AUTO HD",
                    height = 1080,
                    videoUrl = it,
                    audioUrl = null,
                    isMuxed = true,
                    isHls = true,
                    userAgent = CHROME_MOBILE_UA
                )
            )
        }.orEmpty()
        // Prioritize HD adaptive (720p-4K) + HLS ahead of 360p muxed
        val sortedVariants = (adaptive.sortedByDescending { it.height * 100 + it.fps } + hlsList + muxed.sortedByDescending { it.height })
            .distinctBy { "${it.height}_${it.isMuxed}_${it.isHls}" }
            .take(8)
        YtResolvedStreams(
            videoId = videoId,
            audioStreamUrl = bestAudio ?: muxed.firstOrNull()?.videoUrl ?: hls,
            videoStreamUrl = sortedVariants.firstOrNull()?.videoUrl ?: hls,
            title = root.optString("title"),
            artist = root.optString("uploader"),
            thumbnailUrl = root.optString("thumbnailUrl").ifBlank { "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" },
            durationSec = root.optLong("duration", 0L),
            videoVariants = sortedVariants,
            userAgent = CHROME_MOBILE_UA,
            sourceClient = "PIPED"
        )
    }.getOrNull()

    private fun parseInvidiousStreams(videoId: String, body: String): YtResolvedStreams? = runCatching {
        val root = JSONObject(body)
        val adaptive = root.optJSONArray("adaptiveFormats")
        var bestAudio: String? = null
        var bestAudioScore = -1
        if (adaptive != null) {
            for (i in 0 until adaptive.length()) {
                val f = adaptive.optJSONObject(i) ?: continue
                val type = f.optString("type").lowercase(Locale.US)
                val url = f.optString("url").trim()
                val bitrate = f.optString("bitrate").toIntOrNull() ?: 0
                val itag = f.optString("itag").toIntOrNull() ?: 0
                val channels = f.optInt("audioChannels", 2).coerceAtLeast(1)
                if (!url.startsWith("http")) continue
                val score = scoreStereoAudioFormat(type, itag, bitrate, channels, isDefaultTrack = true)
                if (score > bestAudioScore) {
                    bestAudioScore = score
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
                            isHls = false,
                            userAgent = CHROME_MOBILE_UA
                        )
                    )
                }
            }
        }
        val hls = root.optString("hlsUrl").takeIf { it.startsWith("http") }
        val hlsList = hls?.let {
            listOf(
                YtVideoVariant(
                    id = "inv_hls",
                    label = "AUTO HD",
                    height = 1080,
                    videoUrl = it,
                    audioUrl = null,
                    isMuxed = true,
                    isHls = true,
                    userAgent = CHROME_MOBILE_UA
                )
            )
        }.orEmpty()
        val sortedVariants = (hlsList + variants.sortedByDescending { it.height }).distinctBy { "${it.height}_${it.isHls}" }
        YtResolvedStreams(
            videoId = videoId,
            audioStreamUrl = bestAudio ?: variants.firstOrNull { it.isMuxed }?.videoUrl ?: hls,
            videoStreamUrl = sortedVariants.firstOrNull()?.videoUrl ?: hls,
            title = root.optString("title"),
            artist = root.optString("author"),
            thumbnailUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
            durationSec = root.optLong("lengthSeconds", 0L),
            videoVariants = sortedVariants,
            userAgent = CHROME_MOBILE_UA,
            sourceClient = "INVIDIOUS"
        )
    }.getOrNull()

    private fun formatViews(views: Long): String = when {
        views < 0 -> ""
        views >= 1_000_000_000 -> String.format(Locale.US, "%.1fB views", views / 1_000_000_000.0)
        views >= 1_000_000 -> String.format(Locale.US, "%.1fM views", views / 1_000_000.0)
        views >= 1_000 -> String.format(Locale.US, "%.1fK views", views / 1_000.0)
        else -> "$views views"
    }

    private suspend fun <T> executeCallCancellable(
        http: OkHttpClient,
        req: Request,
        transform: (okhttp3.Response) -> T?
    ): T? = kotlinx.coroutines.suspendCancellableCoroutine { cont ->
        val call = http.newCall(req)
        cont.invokeOnCancellation { runCatching { call.cancel() } }
        call.enqueue(object : okhttp3.Callback {
            override fun onFailure(call: okhttp3.Call, e: java.io.IOException) {
                if (cont.isActive) cont.resumeWith(Result.success(null))
            }
            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                val res = runCatching { response.use(transform) }.getOrNull()
                if (cont.isActive) cont.resumeWith(Result.success(res))
            }
        })
    }

    private suspend fun httpGetAsync(url: String, fast: Boolean = false): String? {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", CHROME_MOBILE_UA)
            .header("Accept", "application/json")
            .get()
            .build()
        val http = if (fast) fastStreamClient else client
        return executeCallCancellable(http, req) { resp ->
            if (resp.isSuccessful) resp.body?.string() else null
        }
    }

    private suspend fun httpPostJsonAsync(
        url: String,
        json: String,
        userAgent: String,
        extraHeaders: Map<String, String> = emptyMap(),
        fast: Boolean = false,
        includeWebOrigin: Boolean = false
    ): String? {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .header("Accept", "application/json")
            .post(json.toRequestBody(jsonMediaType))
        if (includeWebOrigin) {
            builder.header("Origin", "https://www.youtube.com")
            builder.header("Referer", "https://www.youtube.com/")
        }
        extraHeaders.forEach { (k, v) -> builder.header(k, v) }
        val http = if (fast) fastStreamClient else client
        return executeCallCancellable(http, builder.build()) { resp ->
            if (resp.isSuccessful) resp.body?.string() else null
        }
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
            .post(json.toRequestBody(jsonMediaType))
        if (userAgent.contains("Mozilla/", ignoreCase = true)) {
            builder.header("Origin", "https://www.youtube.com")
            builder.header("Referer", "https://www.youtube.com/")
        }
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

private fun buildSmartMediaItem(url: String, forceHls: Boolean = false): MediaItem {
    return StreamPlaybackModeController.buildResilientMediaItem(
        streamUrl = url,
        mediaId = url,
        forceHls = forceHls
    )
}

@OptIn(UnstableApi::class)
@Composable
fun AdFreeYouTubeVideoStage(
    videoId: String?,
    directVideoUrl: String? = null,
    trackTitle: String,
    trackArtist: String,
    onCloseVideo: () -> Unit,
    onDownloadVideo: ((resolvedId: String) -> Unit)? = null,
    onPreviousTrack: (() -> Unit)? = null,
    onNextTrack: (() -> Unit)? = null,
    onTrackEnded: (() -> Unit)? = null,
    onPositionUpdate: ((Long, Boolean) -> Unit)? = null,
    isInPipMode: Boolean = false,
    preferExactVideoId: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val hostActivity = remember(context) { context.findHostActivity() }

    var overrideItem by remember(videoId, directVideoUrl, trackTitle, trackArtist) { mutableStateOf<YtMusicItem?>(null) }
    var playedHistory by remember(videoId, directVideoUrl, trackTitle, trackArtist) { mutableStateOf<List<YtMusicItem>>(emptyList()) }
    var upNextQueue by remember(videoId, directVideoUrl, trackTitle, trackArtist) { mutableStateOf<List<YtMusicItem>>(emptyList()) }

    val effectiveVideoId = overrideItem?.videoId ?: videoId
    val effectiveTitle = overrideItem?.title ?: trackTitle
    val effectiveArtist = overrideItem?.artist ?: trackArtist

    val cleanInputId = effectiveVideoId?.takeIf { it.isNotBlank() && !it.startsWith("search_") }
    val (cleanTitle, cleanArtist) = remember(effectiveTitle, effectiveArtist) {
        YouTubeMusicService.cleanTrackMetadata(effectiveTitle, effectiveArtist)
    }
    // Key on stable media identity only so async metadata enrichment never destroys & restarts ExoPlayer from 0ms
    val streamKey = if (!cleanInputId.isNullOrBlank() || !directVideoUrl.isNullOrBlank()) {
        "${cleanInputId.orEmpty()}|${directVideoUrl.orEmpty()}"
    } else {
        "|$cleanTitle|$cleanArtist"
    }

    val stageScope = rememberCoroutineScope()
    var resolvedVideoId by remember(streamKey) { mutableStateOf(cleanInputId) }
    var cachedOfficialVideoId by remember(streamKey) { mutableStateOf<String?>(null) }
    var cachedOfficialAudioId by remember(streamKey) { mutableStateOf<String?>(null) }
    var resolvedStreams by remember(streamKey) { mutableStateOf<YtResolvedStreams?>(null) }
    var localOfflineFile by remember(streamKey) {
        mutableStateOf(
            if (directVideoUrl.isNullOrBlank()) cleanInputId?.let { OfflineMediaDownloader.getLocalVideoFile(context, it) }
            else null
        )
    }
    var resolving by remember(streamKey) { mutableStateOf(true) }
    var reloadNonce by remember(streamKey) { mutableIntStateOf(0) }

    var serverSwitchCount by remember(streamKey) { mutableIntStateOf(0) }
    var sessionRecoveryTotal by remember(streamKey) { mutableIntStateOf(0) }
    var prematureEndRetryCount by remember(streamKey) { mutableIntStateOf(0) }
    var silentAudioFixCount by remember(streamKey) { mutableIntStateOf(0) }
    var forceHlsMime by remember(streamKey) { mutableStateOf(false) }
    var headerRetryIndex by remember(streamKey) { mutableIntStateOf(0) }
    var excludedClients by remember(streamKey) { mutableStateOf(emptySet<String>()) }
    var attemptedVariantIds by remember(streamKey) { mutableStateOf(emptySet<String>()) }
    var lastRecoveryWallMs by remember(streamKey) { mutableLongStateOf(0L) }
    var forceMergedAudioOverlay by remember(streamKey) { mutableStateOf(false) }

    var audioOnlyMode by remember(streamKey) { mutableStateOf(false) }
    var selectedVariantIndex by remember(streamKey) { mutableIntStateOf(0) }
    var isFullscreen by remember(streamKey) { mutableStateOf(false) }
    var preferLandscapeFullscreen by remember { mutableStateOf(true) }
    var scaleMode by remember { mutableStateOf(NativeScaleMode.FIT) }
    var isHudVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var isLooping by remember { mutableStateOf(false) }
    var isMuted by remember(streamKey) { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var isTempBoost2x by remember { mutableStateOf(false) }
    var showQualityMenu by remember { mutableStateOf(false) }
    var showSpeedMenu by remember { mutableStateOf(false) }
    var showTelemetry by remember { mutableStateOf(false) }

    var abLoopStartMs by remember(streamKey) { mutableStateOf<Long?>(null) }
    var abLoopEndMs by remember(streamKey) { mutableStateOf<Long?>(null) }

    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var isReadyState by remember { mutableStateOf(false) }
    var hasRenderedFirstFrame by remember(streamKey) { mutableStateOf(false) }
    var positionMs by remember(streamKey) { mutableLongStateOf(0L) }
    var durationMs by remember(streamKey) { mutableLongStateOf(0L) }
    var bufferedMs by remember(streamKey) { mutableLongStateOf(0L) }
    var videoWidth by remember { mutableIntStateOf(16) }
    var videoHeight by remember { mutableIntStateOf(9) }
    var isUserScrubbing by remember { mutableStateOf(false) }
    var scrubPreviewMs by remember { mutableLongStateOf(0L) }
    var errorMessage by remember(streamKey) { mutableStateOf<String?>(null) }

    var gestureHudText by remember { mutableStateOf<String?>(null) }
    var gestureHudIcon by remember { mutableStateOf<ImageVector?>(null) }
    var gestureHudNonce by remember { mutableIntStateOf(0) }
    var hudInteractionNonce by remember { mutableIntStateOf(0) }

    var currentBrightness by remember {
        mutableFloatStateOf(
            hostActivity?.window?.attributes?.screenBrightness?.takeIf { it > 0f } ?: 0.72f
        )
    }

    val resilientPolicy = remember {
        object : DefaultLoadErrorHandlingPolicy(6) {
            override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorHandlingPolicy.LoadErrorInfo): Long {
                val err = loadErrorInfo.exception
                if (err is HttpDataSource.InvalidResponseCodeException &&
                    err.responseCode in setOf(401, 403, 404, 410, 429)
                ) {
                    return C.TIME_UNSET
                }
                val base = super.getRetryDelayMsFor(loadErrorInfo)
                if (base == C.TIME_UNSET) {
                    return (loadErrorInfo.errorCount * 450L).coerceAtMost(2_500L)
                }
                return base.coerceAtMost(2_500L)
            }
        }
    }

    // High-Resolution TrackSelector: forces immediate 1080p/4K selection on HLS & adaptive streams
    val highResTrackSelector = remember(context) {
        val adaptiveFactory = AdaptiveTrackSelection.Factory(
            /* minDurationForQualityIncreaseMs = */ 1_500,
            /* maxDurationForQualityDecreaseMs = */ 12_000,
            /* minDurationToRetainAfterDiscardMs = */ 10_000,
            /* bandwidthFraction = */ 0.85f
        )
        DefaultTrackSelector(context, adaptiveFactory).apply {
            parameters = buildUponParameters()
                .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, false)
                .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                .setMaxVideoSize(3840, 2160)
                .setForceHighestSupportedBitrate(true)
                .setMaxAudioChannelCount(2)
                .setPreferredVideoMimeTypes(MimeTypes.VIDEO_H264, MimeTypes.VIDEO_VP9)
                .setPreferredAudioMimeTypes(MimeTypes.AUDIO_AAC, MimeTypes.AUDIO_OPUS, MimeTypes.AUDIO_MPEG)
                .setAllowVideoMixedMimeTypeAdaptiveness(true)
                .setAllowAudioMixedMimeTypeAdaptiveness(true)
                .setExceedVideoConstraintsIfNecessary(true)
                .setExceedAudioConstraintsIfNecessary(true)
                .build()
        }
    }

    val exoPlayer = remember(context) {
        val videoTelemetryTap = VideoAudioTelemetryProcessor()
        val videoRenderersFactory = object : DefaultRenderersFactory(context) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf(videoTelemetryTap))
                    .build()
            }
        }.setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)

        ExoPlayer.Builder(context, videoRenderersFactory)
            .setTrackSelector(highResTrackSelector)
            .setLoadControl(StreamPlaybackModeController.buildSmoothVideoLoadControl())
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
            .apply {
                videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT
                volume = 1f
            }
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

    fun triggerNextTrack(fromAutoEnd: Boolean = false) {
        if (fromAutoEnd && onTrackEnded != null) {
            onTrackEnded()
            return
        }
        if (onNextTrack != null) {
            onNextTrack()
            return
        }
        val nextItem = upNextQueue.firstOrNull()
        if (nextItem != null) {
            val currentItem = YtMusicItem(
                videoId = resolvedVideoId.orEmpty(),
                title = cleanTitle,
                artist = cleanArtist,
                isVideo = !audioOnlyMode
            )
            if (currentItem.videoId.isNotBlank()) {
                playedHistory = (playedHistory + currentItem).takeLast(25)
            }
            upNextQueue = upNextQueue.drop(1)
            overrideItem = nextItem
            showGestureFeedback("NEXT: ${nextItem.title.take(22)}", Icons.Rounded.SkipNext)
        } else {
            showGestureFeedback("LOADING NEXT TRACK...", Icons.Rounded.SkipNext)
        }
    }

    fun triggerPreviousTrack() {
        if (exoPlayer.currentPosition > 3_500L) {
            ActiveNativePlayerCoordinator.clearVideoPosition(resolvedVideoId ?: cleanInputId)
            exoPlayer.seekTo(0L)
            positionMs = 0L
            showGestureFeedback("RESTART TRACK", Icons.Rounded.SkipPrevious)
            return
        }
        if (onPreviousTrack != null) {
            onPreviousTrack()
            return
        }
        val prevItem = playedHistory.lastOrNull()
        if (prevItem != null) {
            playedHistory = playedHistory.dropLast(1)
            overrideItem = prevItem
            showGestureFeedback("PREV: ${prevItem.title.take(22)}", Icons.Rounded.SkipPrevious)
        } else {
            exoPlayer.seekTo(0L)
            positionMs = 0L
            showGestureFeedback("RESTART TRACK", Icons.Rounded.SkipPrevious)
        }
    }

    fun buildChunkedOkHttpFactory(ua: String, forceUa: Boolean = false): DataSource.Factory {
        val okFactory = OkHttpStreamDataSource.Factory(
            httpClient = YouTubeMusicService.mediaStreamHttpClient,
            userAgent = ua.ifBlank { YouTubeMusicService.DEFAULT_PLAYBACK_UA },
            forceOverrideUserAgent = forceUa
        )
        return YouTubeChunkedDataSource.Factory(okFactory)
    }

    fun currentActiveStreamUrl(): String {
        val streams = resolvedStreams
        val chosenVariant = streams?.videoVariants?.getOrNull(selectedVariantIndex)
            ?: streams?.videoVariants?.firstOrNull()
        return chosenVariant?.videoUrl
            ?: directVideoUrl
            ?: streams?.videoStreamUrl
            ?: streams?.audioStreamUrl
            ?: ""
    }

    fun prepareNativeMedia(preservePosition: Boolean) {
        val posKey = resolvedVideoId?.takeIf { it.isNotBlank() } ?: cleanInputId?.ifBlank { directVideoUrl.orEmpty() }
        val handoffMs = if (!preservePosition) StreamPlaybackModeController.consumePendingResumePositionMs() else 0L
        val savedRecentMs = if (handoffMs <= 0L && !preservePosition) ActiveNativePlayerCoordinator.getRecentVideoPosition(posKey) else 0L
        val resumePos = if (preservePosition) {
            maxOf(exoPlayer.currentPosition, positionMs).coerceAtLeast(0L)
        } else {
            maxOf(handoffMs, savedRecentMs).coerceAtLeast(0L)
        }
        if (resumePos > 0L) positionMs = resumePos
        errorMessage = null
        isBuffering = true
        isReadyState = false
        if (!preservePosition) {
            hasRenderedFirstFrame = false
        }

        ActiveNativePlayerCoordinator.stopBackgroundAudioPlayer()
        ActiveNativePlayerCoordinator.registerVideoPlayer(exoPlayer)

        runCatching {
            exoPlayer.playWhenReady = false
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
        }

        exoPlayer.volume = if (isMuted) 0f else 1f
        highResTrackSelector.parameters = highResTrackSelector.buildUponParameters()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, audioOnlyMode)
            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
            .setMaxVideoSize(3840, 2160)
            .setForceHighestSupportedBitrate(true)
            .setMaxAudioChannelCount(2)
            .setPreferredVideoMimeTypes(MimeTypes.VIDEO_H264, MimeTypes.VIDEO_VP9)
            .setPreferredAudioMimeTypes(MimeTypes.AUDIO_AAC, MimeTypes.AUDIO_OPUS, MimeTypes.AUDIO_MPEG)
            .setExceedVideoConstraintsIfNecessary(true)
            .setExceedAudioConstraintsIfNecessary(true)
            .build()

        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (am != null && am.getStreamVolume(AudioManager.STREAM_MUSIC) == 0 && !isMuted) {
            showGestureFeedback("MEDIA VOL 0% | TURN UP", Icons.Rounded.VolumeOff)
        }

        val offlineFile = localOfflineFile
        if (offlineFile != null && offlineFile.exists()) {
            val dataSourceFactory = DefaultDataSource.Factory(context)
            val source = ProgressiveMediaSource.Factory(dataSourceFactory)
                .setLoadErrorHandlingPolicy(resilientPolicy)
                .createMediaSource(MediaItem.fromUri(Uri.fromFile(offlineFile)))
            exoPlayer.setMediaSource(source, resumePos)
            val activeAudioCandidate = localOfflineFile?.let { android.net.Uri.fromFile(it).toString() }
            ?: resolvedStreams?.audioStreamUrl
            ?: resolvedStreams?.videoVariants?.firstOrNull { it.isMuxed }?.videoUrl
            ?: directVideoUrl
        ActiveNativePlayerCoordinator.updateActiveVideoMeta(
            videoId = resolvedVideoId ?: cleanInputId,
            audioUrl = activeAudioCandidate
        )
        exoPlayer.repeatMode = if (isLooping) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            exoPlayer.playbackParameters = PlaybackParameters(playbackSpeed)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
            return
        }

        val streams = resolvedStreams
        val isDirectHttp = !directVideoUrl.isNullOrBlank()
        val rotatedUa = if (headerRetryIndex > 0) {
            StreamPlaybackModeController.userAgentForRetry(headerRetryIndex)
        } else {
            streams?.userAgent ?: YouTubeMusicService.DEFAULT_PLAYBACK_UA
        }
        val chunkedFactory = buildChunkedOkHttpFactory(rotatedUa, forceUa = headerRetryIndex > 0 && isDirectHttp)

        if (audioOnlyMode) {
            val audioUrl = streams?.audioStreamUrl
                ?: streams?.videoVariants?.firstOrNull { !it.audioUrl.isNullOrBlank() }?.audioUrl
                ?: streams?.videoVariants?.firstOrNull { it.isMuxed }?.videoUrl
                ?: directVideoUrl
                ?: streams?.videoStreamUrl
            if (audioUrl.isNullOrBlank()) {
                errorMessage = "Audio stream unavailable | tap Reload"
                isBuffering = false
                return
            }
            val source = DefaultMediaSourceFactory(chunkedFactory)
                .setLoadErrorHandlingPolicy(resilientPolicy)
                .createMediaSource(buildSmartMediaItem(audioUrl, forceHls = forceHlsMime))
            exoPlayer.setMediaSource(source, resumePos)
            val activeAudioCandidate = localOfflineFile?.let { android.net.Uri.fromFile(it).toString() }
            ?: resolvedStreams?.audioStreamUrl
            ?: resolvedStreams?.videoVariants?.firstOrNull { it.isMuxed }?.videoUrl
            ?: directVideoUrl
        ActiveNativePlayerCoordinator.updateActiveVideoMeta(
            videoId = resolvedVideoId ?: cleanInputId,
            audioUrl = activeAudioCandidate
        )
        exoPlayer.repeatMode = if (isLooping) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            exoPlayer.playbackParameters = PlaybackParameters(playbackSpeed)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
            return
        }

        val variants = streams?.videoVariants.orEmpty()
        val chosenVariant = variants.getOrNull(selectedVariantIndex) ?: variants.firstOrNull()
        if (chosenVariant != null) {
            attemptedVariantIds = attemptedVariantIds + chosenVariant.id
        }
        val fallbackDirect = directVideoUrl?.takeIf { it.startsWith("http") } ?: streams?.videoStreamUrl
        val sidecarAudio = chosenVariant?.audioUrl ?: streams?.audioStreamUrl

        when {
            chosenVariant != null && ((!chosenVariant.isMuxed) || forceMergedAudioOverlay) &&
                !sidecarAudio.isNullOrBlank() && sidecarAudio != chosenVariant.videoUrl &&
                !chosenVariant.isHls -> {
                val variantFactory = buildChunkedOkHttpFactory(chosenVariant.userAgent)
                val videoSource = DefaultMediaSourceFactory(variantFactory)
                    .setLoadErrorHandlingPolicy(resilientPolicy)
                    .createMediaSource(buildSmartMediaItem(chosenVariant.videoUrl, forceHls = false))
                val audioIsHls = sidecarAudio.contains(".m3u8", ignoreCase = true) ||
                    sidecarAudio.contains("/playlist/index.m3u8", ignoreCase = true)
                val audioSource = DefaultMediaSourceFactory(variantFactory)
                    .setLoadErrorHandlingPolicy(resilientPolicy)
                    .createMediaSource(buildSmartMediaItem(sidecarAudio, forceHls = audioIsHls))
                val merged = MergingMediaSource(
                    /* adjustPeriodTimeOffsets = */ true,
                    /* clipDurations = */ true,
                    videoSource,
                    audioSource
                )
                exoPlayer.setMediaSource(merged, resumePos)
            }
            chosenVariant != null -> {
                val variantFactory = buildChunkedOkHttpFactory(chosenVariant.userAgent)
                val source = DefaultMediaSourceFactory(variantFactory)
                    .setLoadErrorHandlingPolicy(resilientPolicy)
                    .createMediaSource(buildSmartMediaItem(chosenVariant.videoUrl, forceHls = forceHlsMime || chosenVariant.isHls))
                exoPlayer.setMediaSource(source, resumePos)
            }
            !fallbackDirect.isNullOrBlank() -> {
                val source = DefaultMediaSourceFactory(chunkedFactory)
                    .setLoadErrorHandlingPolicy(resilientPolicy)
                    .createMediaSource(buildSmartMediaItem(fallbackDirect, forceHls = forceHlsMime))
                exoPlayer.setMediaSource(source, resumePos)
            }
            !streams?.audioStreamUrl.isNullOrBlank() -> {
                audioOnlyMode = true
                val source = DefaultMediaSourceFactory(chunkedFactory)
                    .setLoadErrorHandlingPolicy(resilientPolicy)
                    .createMediaSource(buildSmartMediaItem(streams!!.audioStreamUrl!!, forceHls = forceHlsMime))
                exoPlayer.setMediaSource(source, resumePos)
            }
            else -> {
                errorMessage = "Stream unavailable | tap Reload"
                isBuffering = false
                return
            }
        }

        val activeAudioCandidate = localOfflineFile?.let { android.net.Uri.fromFile(it).toString() }
            ?: resolvedStreams?.audioStreamUrl
            ?: resolvedStreams?.videoVariants?.firstOrNull { it.isMuxed }?.videoUrl
            ?: directVideoUrl
        ActiveNativePlayerCoordinator.updateActiveVideoMeta(
            videoId = resolvedVideoId ?: cleanInputId,
            audioUrl = activeAudioCandidate
        )
        exoPlayer.repeatMode = if (isLooping) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        exoPlayer.playbackParameters = PlaybackParameters(playbackSpeed)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    fun recoverFromPlaybackStallOrError(
        reason: String,
        playbackError: PlaybackException? = null
    ) {
        val now = System.currentTimeMillis()
        if (now - lastRecoveryWallMs < 450L) return
        lastRecoveryWallMs = now

        if (playbackError != null) {
            val activeUrlNow = currentActiveStreamUrl()
            val diag = StreamPlaybackModeController.diagnosePlaybackError(playbackError, activeUrlNow)
            when (diag.recommendedAction) {
                StreamRecoveryAction.SEEK_TO_LIVE_EDGE -> {
                    showGestureFeedback("SYNCING LIVE EDGE...", Icons.Rounded.LiveTv)
                    exoPlayer.seekToDefaultPosition()
                    exoPlayer.prepare()
                    exoPlayer.playWhenReady = true
                    return
                }
                StreamRecoveryAction.RETRY_FORCE_HLS_MIME -> {
                    val isProgressiveGoogleVideo = activeUrlNow.contains("googlevideo.com/videoplayback", ignoreCase = true)
                    if (!isProgressiveGoogleVideo && !forceHlsMime && sessionRecoveryTotal < 8) {
                        sessionRecoveryTotal += 1
                        forceHlsMime = true
                        showGestureFeedback("FORCING HLS (.M3U8)...", Icons.Rounded.LiveTv)
                        prepareNativeMedia(preservePosition = true)
                        return
                    }
                }
                StreamRecoveryAction.RETRY_ROTATE_HEADERS -> {
                    if (!directVideoUrl.isNullOrBlank() && headerRetryIndex < 3 && sessionRecoveryTotal < 8) {
                        sessionRecoveryTotal += 1
                        headerRetryIndex += 1
                        showGestureFeedback("ROTATING HEADERS ($headerRetryIndex/3)...", Icons.Rounded.Refresh)
                        prepareNativeMedia(preservePosition = false)
                        return
                    }
                }
                else -> Unit
            }
        }

        if (sessionRecoveryTotal >= 8) {
            isBuffering = false
            exoPlayer.playWhenReady = false
            errorMessage = "$reason | tap Reload"
            return
        }
        sessionRecoveryTotal += 1

        val variants = resolvedStreams?.videoVariants.orEmpty()
        val failedClient = resolvedStreams?.sourceClient.orEmpty()

        val nextUntriedVariantIdx = if (!audioOnlyMode) {
            variants.indexOfFirst { !attemptedVariantIds.contains(it.id) }
        } else -1

        if (nextUntriedVariantIdx >= 0 && nextUntriedVariantIdx < 4) {
            selectedVariantIndex = nextUntriedVariantIdx
            forceMergedAudioOverlay = false
            showGestureFeedback("SWITCHING TO ${variants[nextUntriedVariantIdx].label}", Icons.Rounded.HighQuality)
            prepareNativeMedia(preservePosition = true)
        } else if (serverSwitchCount < 4 && !resolvedVideoId.isNullOrBlank()) {
            if (failedClient.isNotBlank()) {
                StreamClientReliabilityTracker.recordFailure(failedClient)
                excludedClients = excludedClients + failedClient
            }
            serverSwitchCount += 1
            isBuffering = true
            showGestureFeedback("REFRESHING SERVER ($serverSwitchCount/4)...", Icons.Rounded.Refresh)
            reloadNonce += 1
        } else if (!audioOnlyMode && !resolvedStreams?.audioStreamUrl.isNullOrBlank()) {
            audioOnlyMode = true
            prepareNativeMedia(preservePosition = true)
            showGestureFeedback("SWITCHED TO AUDIO", Icons.Rounded.Headphones)
        } else {
            isBuffering = false
            exoPlayer.playWhenReady = false
            errorMessage = "$reason | tap Reload"
        }
    }

    LaunchedEffect(resolvedVideoId) {
        val vid = resolvedVideoId
        if (!vid.isNullOrBlank() && vid.length == 11 && upNextQueue.size < 3) {
            val related = withTimeoutOrNull(6_000L) {
                YouTubeMusicService.fetchRelatedTracks(vid)
            }.orEmpty()
            if (related.isNotEmpty()) {
                val existingIds = (playedHistory.map { it.videoId } + vid + upNextQueue.map { it.videoId }).toSet()
                val fresh = related.filterNot { it.videoId in existingIds }
                if (fresh.isNotEmpty()) {
                    upNextQueue = upNextQueue + fresh
                }
            }
        }
    }

    LaunchedEffect(isPlaying, streamKey) {
        if (isPlaying) {
            delay(12_000L)
            if (isPlaying) {
                sessionRecoveryTotal = 0
                serverSwitchCount = 0
                prematureEndRetryCount = 0
                excludedClients = emptySet()
            }
        }
    }

    DisposableEffect(exoPlayer) {
        ActiveNativePlayerCoordinator.registerVideoPlayer(exoPlayer)
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                hasRenderedFirstFrame = true
                isBuffering = false
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (playing) {
                    isBuffering = false
                    resolvedStreams?.sourceClient?.takeIf { it.isNotBlank() }?.let {
                        StreamClientReliabilityTracker.recordSuccess(it)
                    }
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                isReadyState = playbackState == Player.STATE_READY
                if (playbackState == Player.STATE_READY) {
                    errorMessage = null
                    exoPlayer.volume = if (isMuted) 0f else 1f
                    durationMs = exoPlayer.duration.takeIf { it > 0L } ?: durationMs
                } else if (playbackState == Player.STATE_ENDED && localOfflineFile == null) {
                    val dur = exoPlayer.duration
                    val pos = maxOf(exoPlayer.currentPosition, positionMs)
                    val isPrematureDrop = dur > 20_000L && pos in 3_000L..(dur - 6_500L)
                    if (isPrematureDrop && prematureEndRetryCount < 6) {
                        prematureEndRetryCount += 1
                        if (prematureEndRetryCount == 1) {
                            exoPlayer.seekTo(pos)
                            exoPlayer.prepare()
                            exoPlayer.playWhenReady = true
                        } else if (!resolvedVideoId.isNullOrBlank()) {
                            positionMs = pos
                            resolvedStreams?.sourceClient?.takeIf { it.isNotBlank() }?.let {
                                StreamClientReliabilityTracker.recordFailure(it)
                                excludedClients = excludedClients + it
                            }
                            showGestureFeedback("REFRESHING STREAM AT ${formatNativeClock(pos)}...", Icons.Rounded.Refresh)
                            reloadNonce += 1
                        }
                    } else if (!isLooping) {
                        triggerNextTrack(fromAutoEnd = true)
                    }
                }
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoWidth = videoSize.width
                    videoHeight = videoSize.height
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                recoverFromPlaybackStallOrError(
                    reason = "Playback error (${error.errorCodeName})",
                    playbackError = error
                )
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            val posKey = resolvedVideoId?.takeIf { it.isNotBlank() } ?: cleanInputId.orEmpty().ifBlank { directVideoUrl.orEmpty() }
            val livePos = runCatching { maxOf(exoPlayer.currentPosition, positionMs) }.getOrDefault(positionMs)
            val liveDur = runCatching { maxOf(exoPlayer.duration, durationMs) }.getOrDefault(durationMs)
            ActiveNativePlayerCoordinator.rememberVideoPosition(posKey, livePos, liveDur)
            exoPlayer.removeListener(listener)
            ActiveNativePlayerCoordinator.unregisterVideoPlayer(exoPlayer)
            applySystemFullscreen(hostActivity, enable = false, landscape = false)
            runCatching {
                exoPlayer.stop()
                exoPlayer.clearMediaItems()
                exoPlayer.release()
            }
        }
    }

    LaunchedEffect(isReadyState, audioOnlyMode, selectedVariantIndex, streamKey) {
        if (isReadyState && !audioOnlyMode && localOfflineFile == null) {
            delay(450L)
            if (!isReadyState || audioOnlyMode) return@LaunchedEffect
            if (!isMuted && exoPlayer.volume < 0.99f) {
                exoPlayer.volume = 1f
            }
            val tracks: Tracks = exoPlayer.currentTracks
            val hasSelectedVideo = tracks.groups.any { it.type == C.TRACK_TYPE_VIDEO && it.isSelected }
            val hasSelectedAudio = tracks.groups.any { it.type == C.TRACK_TYPE_AUDIO && it.isSelected }
            if (hasSelectedVideo && !hasSelectedAudio && silentAudioFixCount < 3) {
                silentAudioFixCount += 1
                // If streams weren't resolved yet (e.g. a video-only directVideoUrl), resolve full streams now
                if (resolvedStreams == null && !resolvedVideoId.isNullOrBlank()) {
                    val fresh = withContext(Dispatchers.IO) {
                        YouTubeMusicService.resolveStreams(resolvedVideoId!!, forceRefresh = true, requireVideo = true)
                    }
                    if (fresh != null) {
                        resolvedStreams = fresh
                    }
                }
                val hasSidecar = !resolvedStreams?.audioStreamUrl.isNullOrBlank() ||
                    resolvedStreams?.videoVariants?.any { !it.audioUrl.isNullOrBlank() } == true
                if (hasSidecar && !forceMergedAudioOverlay) {
                    forceMergedAudioOverlay = true
                    showGestureFeedback("RESTORING AUDIO TRACK...", Icons.Rounded.VolumeUp)
                    prepareNativeMedia(preservePosition = true)
                } else {
                    val variants = resolvedStreams?.videoVariants.orEmpty()
                    val nextIdx = variants.indexOfFirst { !attemptedVariantIds.contains(it.id) }
                    if (nextIdx >= 0) {
                        selectedVariantIndex = nextIdx
                        forceMergedAudioOverlay = false
                        prepareNativeMedia(preservePosition = true)
                    }
                }
            }
        }
    }

    // Watchdog: never leave a frozen cover thumbnail while audio plays
    // If playback is running in Video mode without a first rendered frame, either clear the
    // overlay once a video format/size is active OR auto-switch to a muxed H.264 / HLS variant.
    LaunchedEffect(isPlaying, hasRenderedFirstFrame, audioOnlyMode, selectedVariantIndex, streamKey) {
        if (!audioOnlyMode && isPlaying && !hasRenderedFirstFrame && localOfflineFile == null) {
            delay(2_200L)
            if (audioOnlyMode || !isPlaying || hasRenderedFirstFrame) return@LaunchedEffect
            val tracks: Tracks = exoPlayer.currentTracks
            val hasSelectedVideo = tracks.groups.any { it.type == C.TRACK_TYPE_VIDEO && it.isSelected }
            val hasActiveVideoSurface = exoPlayer.videoSize.width > 0 && exoPlayer.videoSize.height > 0 && exoPlayer.videoFormat != null
            if (hasSelectedVideo && hasActiveVideoSurface && exoPlayer.currentPosition > 900L) {
                hasRenderedFirstFrame = true
                isBuffering = false
            } else if (exoPlayer.currentPosition > 1_100L) {
                val variants = resolvedStreams?.videoVariants.orEmpty()
                val nextMuxedIdx = variants.indexOfFirst {
                    !attemptedVariantIds.contains(it.id) && (it.isMuxed || it.isHls)
                }.takeIf { it >= 0 } ?: variants.indexOfFirst { !attemptedVariantIds.contains(it.id) }
                if (nextMuxedIdx >= 0 && sessionRecoveryTotal < 8) {
                    sessionRecoveryTotal += 1
                    selectedVariantIndex = nextMuxedIdx
                    forceMergedAudioOverlay = false
                    showGestureFeedback("SWITCHING TO ${variants[nextMuxedIdx].label} VIDEO...", Icons.Rounded.HighQuality)
                    prepareNativeMedia(preservePosition = true)
                } else {
                    recoverFromPlaybackStallOrError("Video decoder stalled")
                }
            }
        }
    }

    LaunchedEffect(isBuffering, isPlaying, resolving, selectedVariantIndex, reloadNonce, errorMessage, streamKey) {
        if (!resolving && errorMessage == null && isBuffering && !isPlaying) {
            val startPos = exoPlayer.currentPosition
            val startBuf = exoPlayer.bufferedPosition
            delay(8_000L)
            if (isBuffering && !isPlaying && errorMessage == null) {
                val posMoved = exoPlayer.currentPosition > startPos + 250L
                val bufMoved = exoPlayer.bufferedPosition > startBuf + 1_500L
                if (!posMoved && !bufMoved) {
                    recoverFromPlaybackStallOrError("Stream timed out")
                }
            }
        }
    }

    LaunchedEffect(streamKey, reloadNonce) {
        val myGen = ActiveNativePlayerCoordinator.nextGeneration()
        val savedContPos = VideoContinuityRegistry.getPosition(streamKey)
        val preservedPos = maxOf(exoPlayer.currentPosition, positionMs, savedContPos).coerceAtLeast(0L)

        exoPlayer.playWhenReady = false
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        ActiveNativePlayerCoordinator.stopBackgroundAudioPlayer()

        isPlaying = false
        isBuffering = true
        isReadyState = false
        hasRenderedFirstFrame = false
        errorMessage = null
        selectedVariantIndex = 0
        attemptedVariantIds = emptySet()
        silentAudioFixCount = 0
        prematureEndRetryCount = 0
        forceMergedAudioOverlay = false
        isMuted = false
        exoPlayer.volume = 1f
        if (reloadNonce == 0 && preservedPos <= 0L) {
            positionMs = 0L
            durationMs = 0L
            bufferedMs = 0L
            forceHlsMime = false
            headerRetryIndex = 0
        } else {
            positionMs = preservedPos
        }
        resolvedStreams = null
        localOfflineFile = null

        if (!directVideoUrl.isNullOrBlank()) {
            resolving = false
            audioOnlyMode = false
            if (myGen == ActiveNativePlayerCoordinator.currentGeneration()) {
                prepareNativeMedia(preservePosition = reloadNonce > 0 || preservedPos > 0L)
            }
            return@LaunchedEffect
        }

        resolving = true
        var targetId = cleanInputId
        var matchedOfficialVideo = false

        // 0. Instant Offline-First Video Check | if this videoId is already in our local Offline Vault,
        // play it immediately with zero network wait or online routing
        if (!cleanInputId.isNullOrBlank()) {
            val instantOffline = OfflineMediaDownloader.getLocalVideoFile(context, cleanInputId)
            if (instantOffline != null && instantOffline.exists()) {
                resolvedVideoId = cleanInputId
                localOfflineFile = instantOffline
                audioOnlyMode = false
                resolving = false
                if (myGen == ActiveNativePlayerCoordinator.currentGeneration()) {
                    prepareNativeMedia(preservePosition = reloadNonce > 0 || preservedPos > 0L)
                }
                return@LaunchedEffect
            }
        }

        // When the user explicitly clicked a Music Video in Search/Catalog, play THAT exact videoId immediately
        // Only run Official MV search routing when switching from an audio-only track or when no videoId was given.
        if (preferExactVideoId && !cleanInputId.isNullOrBlank() && cleanInputId.length == 11) {
            targetId = cleanInputId
            cachedOfficialVideoId = cleanInputId
            matchedOfficialVideo = true
            resolvedVideoId = cleanInputId
        } else if (cleanTitle.isNotBlank()) {
            val routed = withTimeoutOrNull(6_000L) {
                YouTubeStreamVersionRouter.resolveDetailedVideoCandidate(
                    sourceItem = YtMusicItem(
                        videoId = cleanInputId.orEmpty(),
                        title = cleanTitle,
                        artist = cleanArtist,
                        isVideo = preferExactVideoId
                    )
                )
            }
            if (myGen != ActiveNativePlayerCoordinator.currentGeneration()) return@LaunchedEffect
            if (routed != null && routed.isOfficialVideoVersion && routed.item.videoId.length == 11) {
                targetId = routed.item.videoId
                cachedOfficialVideoId = targetId
                matchedOfficialVideo = true
                resolvedVideoId = targetId
            } else if (!cleanInputId.isNullOrBlank() && cleanInputId.length == 11) {
                // Keep the clicked videoId if official router didn't find a better override
                targetId = cleanInputId
                cachedOfficialVideoId = targetId
                matchedOfficialVideo = true
                resolvedVideoId = targetId
            } else {
                // Retry broader Official MV search before ever falling back
                val found = withTimeoutOrNull(4_500L) {
                    YouTubeMusicService.searchMusic("$cleanArtist $cleanTitle official music video", videosOnly = true)
                        .firstOrNull { !it.artist.endsWith("- Topic", ignoreCase = true) && it.videoId.length == 11 }
                        ?: YouTubeMusicService.findBestOfficialVideoOrAudio(cleanTitle, cleanArtist)
                }
                if (myGen != ActiveNativePlayerCoordinator.currentGeneration()) return@LaunchedEffect
                if (found != null && !found.artist.endsWith("- Topic", ignoreCase = true) && found.isVideo) {
                    targetId = found.videoId
                    cachedOfficialVideoId = targetId
                    matchedOfficialVideo = true
                    resolvedVideoId = targetId
                } else {
                    targetId = targetId ?: found?.videoId
                    cachedOfficialAudioId = targetId
                    matchedOfficialVideo = !targetId.isNullOrBlank()
                    resolvedVideoId = targetId
                }
            }
        } else {
            matchedOfficialVideo = !targetId.isNullOrBlank()
            resolvedVideoId = targetId
        }

        if (!targetId.isNullOrBlank()) {
            val cachedFile = OfflineMediaDownloader.getLocalVideoFile(context, targetId)
                ?: cleanInputId?.let { OfflineMediaDownloader.getLocalVideoFile(context, it) }
            if (cachedFile != null && cachedFile.exists()) {
                if (myGen != ActiveNativePlayerCoordinator.currentGeneration()) return@LaunchedEffect
                localOfflineFile = cachedFile
                audioOnlyMode = false
                resolving = false
                prepareNativeMedia(preservePosition = false)
                return@LaunchedEffect
            }
            val streams = withTimeoutOrNull(9_000L) {
                YouTubeMusicService.resolveStreams(
                    videoId = targetId,
                    forceRefresh = reloadNonce > 0,
                    excludeClients = excludedClients,
                    requireVideo = true
                )
            }
            if (myGen != ActiveNativePlayerCoordinator.currentGeneration()) return@LaunchedEffect
            resolvedStreams = streams
            resolving = false
            if (streams == null) {
                errorMessage = "Stream unavailable | tap Reload"
                isBuffering = false
            } else {
                val hasVideo = streams.videoVariants.isNotEmpty() || !streams.videoStreamUrl.isNullOrBlank()
                // Never lock a real video stream behind a static audio cover! Only use audio-only if no video stream exists.
                audioOnlyMode = !hasVideo
                prepareNativeMedia(preservePosition = reloadNonce > 0 || preservedPos > 0L)
            }
        } else {
            resolving = false
            isBuffering = false
            errorMessage = "No matching stream found for $cleanTitle"
        }
    }

    LaunchedEffect(isFullscreen, preferLandscapeFullscreen) {
        applySystemFullscreen(
            activity = hostActivity,
            enable = isFullscreen,
            landscape = preferLandscapeFullscreen
        )
    }

    LaunchedEffect(exoPlayer, abLoopStartMs, abLoopEndMs) {
        while (isActive) {
            if (!isUserScrubbing) {
                val cur = exoPlayer.currentPosition.coerceAtLeast(0L)
                positionMs = cur
                onPositionUpdate?.invoke(cur, exoPlayer.isPlaying)
                val a = abLoopStartMs
                val b = abLoopEndMs
                if (a != null && b != null && b > a + 500L && cur >= b) {
                    exoPlayer.seekTo(a)
                    positionMs = a
                }
            }
            bufferedMs = exoPlayer.bufferedPosition.coerceAtLeast(0L)
            val dur = exoPlayer.duration
            if (dur > 0L) durationMs = dur
            delay(24L)
        }
    }

    LaunchedEffect(hudInteractionNonce, isPlaying, audioOnlyMode, showQualityMenu, showSpeedMenu, isLocked) {
        if (isHudVisible && isPlaying && !audioOnlyMode && !showQualityMenu && !showSpeedMenu) {
            delay(3_400L)
            isHudVisible = false
        }
    }

    LaunchedEffect(gestureHudNonce) {
        if (gestureHudText != null && !isTempBoost2x) {
            delay(900L)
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
        forceHlsMime -> "HLS HD"
        else -> {
            val actualH = videoHeight
            if (actualH >= 720 && variants.getOrNull(selectedVariantIndex)?.isHls == true) {
                "${actualH}p HD"
            } else {
                variants.getOrNull(selectedVariantIndex)?.label ?: "HD"
            }
        }
    }

    @kotlin.OptIn(ExperimentalFoundationApi::class)
    @Composable
    fun RenderNativeStageBody(inFullscreen: Boolean, stageModifier: Modifier) {
        var pinchScaleAccum by remember { mutableFloatStateOf(1f) }
        var dragScrubStartPos by remember { mutableLongStateOf(0L) }
        var dragScrubAccumPx by remember { mutableFloatStateOf(0f) }

        Box(
            modifier = stageModifier
                .background(Color(0xFF0B0C11))
                .pointerInput(isLocked, audioOnlyMode, playbackSpeed) {
                    detectTapGestures(
                        onTap = {
                            if (showQualityMenu || showSpeedMenu) {
                                showQualityMenu = false
                                showSpeedMenu = false
                            } else {
                                isHudVisible = !isHudVisible
                                if (isHudVisible) hudInteractionNonce++
                            }
                        },
                        onDoubleTap = { tapOffset ->
                            if (isLocked || !directVideoUrl.isNullOrBlank() || durationMs <= 0L) return@detectTapGestures
                            val delta = if (tapOffset.x < size.width / 2f) -10_000L else 10_000L
                            val nextPos = (exoPlayer.currentPosition + delta)
                                .coerceIn(0L, durationMs.coerceAtLeast(1L))
                            exoPlayer.seekTo(nextPos)
                            positionMs = nextPos
                            showGestureFeedback(
                                text = if (delta > 0) "+10s" else "-10s",
                                icon = if (delta > 0) Icons.Rounded.Forward10 else Icons.Rounded.Replay10
                            )
                        },
                        onPress = {
                            if (isLocked) return@detectTapGestures
                            var boosted = false
                            coroutineScope {
                                val holdJob = launch {
                                    delay(360L)
                                    boosted = true
                                    isTempBoost2x = true
                                    exoPlayer.playbackParameters = PlaybackParameters(2.0f)
                                    gestureHudText = "2.0x BOOST"
                                    gestureHudIcon = Icons.Rounded.Speed
                                    gestureHudNonce++
                                }
                                try {
                                    tryAwaitRelease()
                                } finally {
                                    holdJob.cancel()
                                }
                            }
                            if (boosted) {
                                isTempBoost2x = false
                                exoPlayer.playbackParameters = PlaybackParameters(playbackSpeed)
                                gestureHudText = null
                                gestureHudIcon = null
                            }
                        }
                    )
                }
                .pointerInput(isLocked, inFullscreen, durationMs) {
                    if (!inFullscreen || isLocked || durationMs <= 0L) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = {
                            isUserScrubbing = true
                            dragScrubStartPos = exoPlayer.currentPosition.coerceAtLeast(0L)
                            dragScrubAccumPx = 0f
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            dragScrubAccumPx += dragAmount
                            val deltaMs = ((dragScrubAccumPx / size.width.toFloat().coerceAtLeast(300f)) * 90_000L).toLong()
                            val target = (dragScrubStartPos + deltaMs).coerceIn(0L, durationMs)
                            scrubPreviewMs = target
                            val sign = if (deltaMs >= 0L) "+" else "-"
                            showGestureFeedback(
                                "$sign${formatNativeClock(abs(deltaMs))} (${formatNativeClock(target)})",
                                if (deltaMs >= 0L) Icons.Rounded.Forward10 else Icons.Rounded.Replay10
                            )
                        },
                        onDragEnd = {
                            exoPlayer.seekTo(scrubPreviewMs)
                            positionMs = scrubPreviewMs
                            isUserScrubbing = false
                        },
                        onDragCancel = {
                            isUserScrubbing = false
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
            if (!audioOnlyMode) {
                NativeExoTextureViewport(
                    exoPlayer = exoPlayer,
                    videoWidth = videoWidth,
                    videoHeight = videoHeight,
                    scaleMode = scaleMode,
                    onFrameRendered = {
                        if (!hasRenderedFirstFrame) {
                            hasRenderedFirstFrame = true
                            isBuffering = false
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                AnimatedVisibility(
                    visible = !hasRenderedFirstFrame && activeCoverUrl.isNotBlank(),
                    enter = fadeIn(tween(100)),
                    exit = fadeOut(tween(240)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AsyncImage(
                            model = activeCoverUrl,
                            contentDescription = cleanTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0x660B0C11))
                        )
                    }
                }
            }
            if (audioOnlyMode) {
                NativeAudioDeckCanvas(
                    coverUrl = activeCoverUrl,
                    title = cleanTitle,
                    artist = cleanArtist,
                    isPlaying = isPlaying,
                    inFullscreen = inFullscreen,
                    modifier = Modifier.fillMaxSize()
                )
            }

            if ((resolving || isBuffering) && !isPlaying && errorMessage == null) {
                com.example.orng.ui.BounzeMascotLoader(
                    label = if (resolving) "LOADING OFFICIAL HD STREAM…" else "BOUNZING VIDEO…",
                    subLabel = if (audioOnlyMode) "High-bitrate audio deck" else "Syncing video + audio",
                    compact = true,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFCCFF00))
                                .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                .clickable {
                                    serverSwitchCount = 0
                                    sessionRecoveryTotal = 0
                                    headerRetryIndex = (headerRetryIndex + 1) % 4
                                    excludedClients = emptySet()
                                    attemptedVariantIds = emptySet()
                                    forceMergedAudioOverlay = false
                                    StreamClientReliabilityTracker.clearAll()
                                    reloadNonce++
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(15.dp))
                            Text(
                                "RELOAD",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color(0xFF111111)
                            )
                        }
                        if (!directVideoUrl.isNullOrBlank()) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFFFD84D))
                                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                    .clickable {
                                        sessionRecoveryTotal = 0
                                        forceHlsMime = true
                                        headerRetryIndex = (headerRetryIndex + 1) % 4
                                        prepareNativeMedia(preservePosition = false)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.LiveTv, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(15.dp))
                                Text(
                                    "FORCE HLS",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = Color(0xFF111111)
                                )
                            }
                        } else if (!audioOnlyMode && !resolvedStreams?.audioStreamUrl.isNullOrBlank()) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF7CD4FF))
                                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                    .clickable {
                                        audioOnlyMode = true
                                        prepareNativeMedia(preservePosition = false)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Rounded.Headphones, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(15.dp))
                                Text(
                                    "AUDIO ONLY",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = Color(0xFF111111)
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = showTelemetry && !resolving,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 46.dp, start = 12.dp)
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
                        text = "BOUNZE PLAYER · ${resolvedStreams?.sourceClient?.ifBlank { "DIRECT" } ?: "LIVE"}",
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
                        text = "SRC: ${if (localOfflineFile != null) "LOCAL MP4" else if (forceHlsMime || activeVar?.isHls == true) "HLS HD" else if (activeVar?.isMuxed == false || forceMergedAudioOverlay) "ADAPTIVE HD MERGE" else "CHUNKED H1/H2"} | BUF: ${(bufferedMs - positionMs).coerceAtLeast(0L)}ms",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.sp),
                        color = Color(0xFFCBD5E1)
                    )
                }
            }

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

            val inPipNow = isInPipMode || (hostActivity?.isInPictureInPictureMode == true)
            AnimatedVisibility(
                visible = !inPipNow && (isHudVisible || audioOnlyMode),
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
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .padding(
                                    start = if (inFullscreen) 14.dp else 8.dp,
                                    end = if (inFullscreen) 14.dp else 8.dp,
                                    top = 6.dp,
                                    bottom = 8.dp
                                ),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (localOfflineFile == null) {
                                    NativeHudChip(
                                        icon = if (audioOnlyMode) Icons.Rounded.Headphones else Icons.Rounded.OndemandVideo,
                                        label = if (audioOnlyMode) "AUDIO" else "VIDEO",
                                        bgColor = if (audioOnlyMode) Color(0xFFCCFF00) else Color(0xFF7CD4FF),
                                        onClick = {
                                            val wantAudioOnly = !audioOnlyMode
                                            audioOnlyMode = wantAudioOnly
                                            touchHud()
                                            if (directVideoUrl.isNullOrBlank() && cleanTitle.isNotBlank()) {
                                                stageScope.launch {
                                                    val targetVersionId = if (wantAudioOnly) {
                                                        cachedOfficialAudioId ?: withTimeoutOrNull(4_500L) {
                                                            YouTubeStreamVersionRouter.resolveBestOfficialAudioItem(
                                                                YtMusicItem(
                                                                    videoId = resolvedVideoId.orEmpty(),
                                                                    title = cleanTitle,
                                                                    artist = cleanArtist,
                                                                    isVideo = false
                                                                )
                                                            ).videoId
                                                        }?.also { cachedOfficialAudioId = it }
                                                    } else {
                                                        cachedOfficialVideoId ?: withTimeoutOrNull(4_500L) {
                                                            val r = YouTubeStreamVersionRouter.resolveDetailedVideoCandidate(
                                                                YtMusicItem(
                                                                    videoId = resolvedVideoId.orEmpty(),
                                                                    title = cleanTitle,
                                                                    artist = cleanArtist,
                                                                    isVideo = false
                                                                )
                                                            )
                                                            if (r.isOfficialVideoVersion) r.item.videoId else null
                                                        }?.also { cachedOfficialVideoId = it }
                                                    }
                                                    if (!targetVersionId.isNullOrBlank() && targetVersionId != resolvedVideoId) {
                                                        val switched = withTimeoutOrNull(7_000L) {
                                                            YouTubeMusicService.resolveStreams(
                                                                videoId = targetVersionId,
                                                                requireVideo = !wantAudioOnly
                                                            )
                                                        }
                                                        if (switched != null) {
                                                            resolvedVideoId = targetVersionId
                                                            resolvedStreams = switched
                                                        }
                                                    }
                                                    prepareNativeMedia(preservePosition = true)
                                                }
                                            } else {
                                                prepareNativeMedia(preservePosition = true)
                                            }
                                        }
                                    )
                                }

                                if (!audioOnlyMode && variants.size > 1 && localOfflineFile == null) {
                                    NativeHudChip(
                                        icon = Icons.Rounded.HighQuality,
                                        label = activeVariantLabel,
                                        bgColor = Color(0xFFFFD84D),
                                        onClick = {
                                            showSpeedMenu = false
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

                                NativeHudChip(
                                    icon = Icons.Rounded.Speed,
                                    label = String.format(Locale.US, "%.2gx", playbackSpeed),
                                    bgColor = Color(0xFFFF9DE2),
                                    onClick = {
                                        showQualityMenu = false
                                        showSpeedMenu = !showSpeedMenu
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
                                        softWrap = false,
                                        modifier = Modifier
                                            .weight(1f, fill = false)
                                            .basicMarquee(
                                                iterations = Int.MAX_VALUE,
                                                initialDelayMillis = 850,
                                                repeatDelayMillis = 1200,
                                                spacing = MarqueeSpacing(28.dp),
                                                velocity = 34.dp
                                            )
                                    )
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                NativeIconBlockButton(
                                    icon = Icons.Rounded.Analytics,
                                    contentDescription = "Stats",
                                    active = showTelemetry,
                                    onClick = {
                                        showTelemetry = !showTelemetry
                                        touchHud()
                                    }
                                )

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

                                NativeIconBlockButton(
                                    icon = if (inFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Close,
                                    contentDescription = if (inFullscreen) "Exit Fullscreen" else "Close Player",
                                    active = false,
                                    bgOverride = Color(0xFF14151E),
                                    onClick = {
                                        if (inFullscreen) {
                                            isFullscreen = false
                                        } else {
                                            exoPlayer.playWhenReady = false
                                            exoPlayer.stop()
                                            onCloseVideo()
                                        }
                                    }
                                )
                            }
                        }

                        if (!resolving && !isBuffering && errorMessage == null) {
                            Row(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xCC14151F))
                                        .border(2.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                                        .clickable {
                                            triggerPreviousTrack()
                                            touchHud()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous Track", tint = Color.White, modifier = Modifier.size(22.dp))
                                }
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
                                                    ActiveNativePlayerCoordinator.stopBackgroundAudioPlayer()
                                                    exoPlayer.volume = if (isMuted) 0f else 1f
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

                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xCC14151F))
                                        .border(2.dp, Color(0xFFCCFF00), RoundedCornerShape(12.dp))
                                        .clickable {
                                            triggerNextTrack(fromAutoEnd = false)
                                            touchHud()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next Track", tint = Color(0xFFCCFF00), modifier = Modifier.size(22.dp))
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(
                                    horizontal = if (inFullscreen) 14.dp else 10.dp,
                                    vertical = if (inFullscreen) 10.dp else 8.dp
                                ),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val activePos = if (isUserScrubbing) scrubPreviewMs else positionMs
                            NativeBrutalScrubber(
                                positionMs = activePos,
                                bufferedMs = bufferedMs,
                                durationMs = durationMs,
                                abStartMs = abLoopStartMs,
                                abEndMs = abLoopEndMs,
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
                                    if (inFullscreen) {
                                        val abLabel = when {
                                            abLoopStartMs == null -> "A-B"
                                            abLoopEndMs == null -> "SET B"
                                            else -> "A-B ON"
                                        }
                                        NativeHudChip(
                                            icon = Icons.Rounded.SyncAlt,
                                            label = abLabel,
                                            bgColor = if (abLoopEndMs != null) Color(0xFFCCFF00) else Color(0xFFC7B8FF),
                                            onClick = {
                                                val now = exoPlayer.currentPosition.coerceAtLeast(0L)
                                                when {
                                                    abLoopStartMs == null -> {
                                                        abLoopStartMs = now
                                                        showGestureFeedback("LOOP A: ${formatNativeClock(now)}", Icons.Rounded.SyncAlt)
                                                    }
                                                    abLoopEndMs == null -> {
                                                        if (now > (abLoopStartMs ?: 0L) + 500L) {
                                                            abLoopEndMs = now
                                                            showGestureFeedback("LOOP A-B ACTIVE", Icons.Rounded.SyncAlt)
                                                        } else {
                                                            abLoopStartMs = null
                                                        }
                                                    }
                                                    else -> {
                                                        abLoopStartMs = null
                                                        abLoopEndMs = null
                                                        showGestureFeedback("LOOP A-B OFF", Icons.Rounded.SyncAlt)
                                                    }
                                                }
                                                touchHud()
                                            }
                                        )
                                    }

                                    NativeIconBlockButton(
                                        icon = if (isLooping) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                        contentDescription = "Loop",
                                        active = isLooping,
                                        onClick = {
                                            isLooping = !isLooping
                                            val activeAudioCandidate = localOfflineFile?.let { android.net.Uri.fromFile(it).toString() }
            ?: resolvedStreams?.audioStreamUrl
            ?: resolvedStreams?.videoVariants?.firstOrNull { it.isMuxed }?.videoUrl
            ?: directVideoUrl
        ActiveNativePlayerCoordinator.updateActiveVideoMeta(
            videoId = resolvedVideoId ?: cleanInputId,
            audioUrl = activeAudioCandidate
        )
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

            AnimatedVisibility(
                visible = showQualityMenu && variants.isNotEmpty(),
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 42.dp, start = 12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .width(180.dp)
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
                                    forceMergedAudioOverlay = false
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

            AnimatedVisibility(
                visible = showSpeedMenu,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 42.dp, start = 104.dp)
            ) {
                val speedSteps = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
                Column(
                    modifier = Modifier
                        .width(150.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xF512141E))
                        .border(2.4.dp, Color(0xFFFF9DE2), RoundedCornerShape(14.dp))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "PLAYBACK SPEED",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 9.5.sp
                        ),
                        color = Color(0xFFFF9DE2),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                    speedSteps.forEach { spd ->
                        val isSel = abs(playbackSpeed - spd) < 0.01f
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSel) Color(0xFFFF9DE2) else Color(0xFF1E2130))
                                .clickable {
                                    playbackSpeed = spd
                                    showSpeedMenu = false
                                    exoPlayer.playbackParameters = PlaybackParameters(spd)
                                    showGestureFeedback("SPEED ${spd}x", Icons.Rounded.Speed)
                                }
                                .padding(horizontal = 8.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.2gx", spd),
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

    if (!isFullscreen) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF0B0C11))
                .border(2.6.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
        ) {
            RenderNativeStageBody(
                inFullscreen = false,
                stageModifier = Modifier.fillMaxSize()
            )
        }
    }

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
            SideEffect {
                val dialogWindow = (dialogView.parent as? DialogWindowProvider)?.window
                if (dialogWindow != null) {
                    WindowCompat.setDecorFitsSystemWindows(dialogWindow, false)
                    dialogWindow.setLayout(
                        WindowManager.LayoutParams.MATCH_PARENT,
                        WindowManager.LayoutParams.MATCH_PARENT
                    )
                    dialogWindow.setGravity(Gravity.FILL)
                    dialogWindow.setBackgroundDrawable(ColorDrawable(android.graphics.Color.BLACK))
                    dialogWindow.decorView.setPadding(0, 0, 0, 0)
                    dialogWindow.addFlags(
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                            WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS
                    )
                    dialogWindow.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                    dialogWindow.setDimAmount(0f)
                    val attrs = dialogWindow.attributes
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        attrs.fitInsetsTypes = 0
                        attrs.setFitInsetsIgnoringVisibility(true)
                        attrs.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        attrs.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
                    dialogWindow.attributes = attrs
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
    onFrameRendered: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val safeVideoAspect = remember(videoWidth, videoHeight) {
        if (videoWidth > 0 && videoHeight > 0) videoWidth.toFloat() / videoHeight.toFloat() else 16f / 9f
    }
    val boundTextureRef = remember(exoPlayer) { AtomicReference<TextureView?>(null) }
    val latestOnFrameRendered by rememberUpdatedState(onFrameRendered)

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
                    isOpaque = true
                    keepScreenOn = true
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(surface: android.graphics.SurfaceTexture, width: Int, height: Int) {
                            boundTextureRef.set(this@apply)
                            exoPlayer.setVideoTextureView(this@apply)
                        }

                        override fun onSurfaceTextureSizeChanged(surface: android.graphics.SurfaceTexture, width: Int, height: Int) = Unit

                        override fun onSurfaceTextureDestroyed(surface: android.graphics.SurfaceTexture): Boolean {
                            if (boundTextureRef.compareAndSet(this@apply, null)) {
                                exoPlayer.clearVideoTextureView(this@apply)
                            }
                            return true
                        }

                        override fun onSurfaceTextureUpdated(surface: android.graphics.SurfaceTexture) {
                            if (exoPlayer.isPlaying || exoPlayer.videoSize.width > 0) {
                                latestOnFrameRendered()
                            }
                        }
                    }
                    boundTextureRef.set(this)
                    exoPlayer.setVideoTextureView(this)
                }
            },
            update = { tv ->
                if (boundTextureRef.get() !== tv) {
                    boundTextureRef.set(tv)
                    exoPlayer.setVideoTextureView(tv)
                } else if (tv.isAvailable && exoPlayer.videoSize.width > 0 && exoPlayer.isPlaying) {
                    latestOnFrameRendered()
                }
            },
            onRelease = { tv ->
                tv.surfaceTextureListener = null
                if (boundTextureRef.compareAndSet(tv, null)) {
                    exoPlayer.clearVideoTextureView(tv)
                }
            }
        )
    }
}

@kotlin.OptIn(ExperimentalFoundationApi::class)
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
            softWrap = false,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .basicMarquee(
                    iterations = Int.MAX_VALUE,
                    initialDelayMillis = 850,
                    repeatDelayMillis = 1200,
                    spacing = MarqueeSpacing(28.dp),
                    velocity = 34.dp
                )
        )
        Text(
            text = artist,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold
            ),
            color = Color(0xFFCCFF00),
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .basicMarquee(
                    iterations = Int.MAX_VALUE,
                    initialDelayMillis = 850,
                    repeatDelayMillis = 1200,
                    spacing = MarqueeSpacing(28.dp),
                    velocity = 34.dp
                )
        )
    }
}

@Composable
private fun NativeBrutalScrubber(
    positionMs: Long,
    bufferedMs: Long,
    durationMs: Long,
    abStartMs: Long? = null,
    abEndMs: Long? = null,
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

            drawRoundRect(
                color = Color(0x4DFFFFFF),
                topLeft = Offset(0f, cy - trackH / 2f),
                size = Size(size.width, trackH),
                cornerRadius = corner
            )
            drawRoundRect(
                color = Color(0x997CD4FF),
                topLeft = Offset(0f, cy - trackH / 2f),
                size = Size(size.width * bufFrac, trackH),
                cornerRadius = corner
            )
            if (abStartMs != null) {
                val aX = size.width * (abStartMs.toFloat() / safeDur).coerceIn(0f, 1f)
                val bX = abEndMs?.let { size.width * (it.toFloat() / safeDur).coerceIn(0f, 1f) } ?: aX
                if (bX > aX) {
                    drawRoundRect(
                        color = Color(0xCCFF9DE2),
                        topLeft = Offset(aX, cy - trackH / 2f),
                        size = Size((bX - aX).coerceAtLeast(4f), trackH),
                        cornerRadius = corner
                    )
                }
                drawRect(
                    color = Color(0xFFFF9DE2),
                    topLeft = Offset(aX - 1.5.dp.toPx(), 1.dp.toPx()),
                    size = Size(3.dp.toPx(), size.height - 2.dp.toPx())
                )
                if (abEndMs != null) {
                    drawRect(
                        color = Color(0xFFFF9DE2),
                        topLeft = Offset(bX - 1.5.dp.toPx(), 1.dp.toPx()),
                        size = Size(3.dp.toPx(), size.height - 2.dp.toPx())
                    )
                }
            }
            drawRoundRect(
                color = Color(0xFFCCFF00),
                topLeft = Offset(0f, cy - trackH / 2f),
                size = Size((size.width * playedFrac).coerceAtLeast(2f), trackH),
                cornerRadius = corner
            )
            val thumbSize = 13.dp.toPx()
            val halfThumb = thumbSize / 2f
            val maxTx = (size.width - halfThumb).coerceAtLeast(halfThumb)
            val tx = (size.width * playedFrac).coerceIn(halfThumb, maxTx)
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
