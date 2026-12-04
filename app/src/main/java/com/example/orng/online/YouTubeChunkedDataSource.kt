package com.example.orng.online

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.TransferListener
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.min

/**
 * Keeps the exact User-Agent bound to each resolved YouTube stream URL so
 * googlevideo.com never rejects mid-playback chunks with HTTP 403, and checks
 * `expire=` timestamps to proactively refresh URLs before they expire.
 */
object StreamUserAgentRegistry {
    private const val DEFAULT_MOBILE_UA =
        "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Mobile Safari/537.36"

    private val uaByHostOrId = ConcurrentHashMap<String, String>()

    fun register(url: String?, userAgent: String?) {
        if (url.isNullOrBlank() || userAgent.isNullOrBlank()) return
        val key = extractKey(url)
        if (key.isNotBlank()) {
            uaByHostOrId[key] = userAgent
            if (uaByHostOrId.size > 200) {
                uaByHostOrId.keys.take(50).forEach { uaByHostOrId.remove(it) }
            }
        }
    }

    fun resolveForUrl(url: String?, fallback: String = DEFAULT_MOBILE_UA): String {
        if (url.isNullOrBlank()) return fallback.ifBlank { DEFAULT_MOBILE_UA }
        val key = extractKey(url)
        return uaByHostOrId[key]?.takeIf { it.isNotBlank() }
            ?: fallback.ifBlank { DEFAULT_MOBILE_UA }
    }

    /**
     * Returns true if a YouTube/GoogleVideo URL's `expire=` epoch second parameter
     * is within [bufferSec] seconds of expiring (or already expired).
     */
    fun isNearExpiry(url: String?, bufferSec: Long = 90L): Boolean {
        if (url.isNullOrBlank()) return false
        return runCatching {
            val uri = Uri.parse(url)
            val expireSec = uri.getQueryParameter("expire")?.toLongOrNull()
                ?: Regex("""[/?&]expire[=/](\d{9,12})""").find(url)?.groupValues?.getOrNull(1)?.toLongOrNull()
                ?: return@runCatching false
            val nowSec = System.currentTimeMillis() / 1000L
            nowSec >= (expireSec - bufferSec.coerceAtLeast(0L))
        }.getOrDefault(false)
    }

    fun clear() {
        uaByHostOrId.clear()
    }

    internal fun extractKey(url: String): String = runCatching {
        val uri = Uri.parse(url)
        uri.getQueryParameter("id")
            ?: uri.getQueryParameter("ei")
            ?: uri.host.orEmpty()
    }.getOrDefault("")
}

/**
 * Optional mid-stream URL refresher registry.
 * If `googlevideo.com` returns HTTP 403/410 mid-song (the classic ~55s cutoff),
 * `YouTubeChunkedDataSource` calls this refresher to obtain a fresh signed URL
 * and resumes seamlessly from the exact byte offset `currentPos`.
 */
object StreamUrlRefreshRegistry {
    @Volatile
    var onRefreshExpiredUrl: ((expiredUrl: String) -> String?)? = null

    private val videoIdByUrlKey = ConcurrentHashMap<String, String>()

    fun registerVideoId(url: String?, videoId: String?) {
        if (url.isNullOrBlank() || videoId.isNullOrBlank()) return
        val key = StreamUserAgentRegistry.extractKey(url)
        if (key.isNotBlank()) {
            videoIdByUrlKey[key] = videoId
            if (videoIdByUrlKey.size > 200) {
                videoIdByUrlKey.keys.take(50).forEach { videoIdByUrlKey.remove(it) }
            }
        }
    }

    fun resolveVideoId(url: String?): String? {
        if (url.isNullOrBlank()) return null
        return videoIdByUrlKey[StreamUserAgentRegistry.extractKey(url)]
    }

    fun clear() {
        videoIdByUrlKey.clear()
    }
}

/**
 * Anti-Throttle, Anti-Cutoff Chunked DataSource for YouTube (`googlevideo.com/videoplayback`):
 * - Uses standard HTTP `Range: bytes=start-end` headers FIRST (never mutates signed query params).
 * - Slices playback into 1 MB chunks to defeat YouTube's ~55-second connection throttle/drop.
 * - Automatically flips to query `&range=` only if the CDN rejects HTTP Range headers (400/416).
 * - Transparently refreshes expired/403 URLs mid-stream via [StreamUrlRefreshRegistry] and
 *   resumes at the exact byte offset without stopping or resetting playback.
 */
@OptIn(UnstableApi::class)
class YouTubeChunkedDataSource(
    private val upstream: DataSource
) : DataSource {

    companion object {
        private const val CHUNK_SIZE_BYTES = 1024L * 1024L // 1 MB anti-throttle chunk
        private const val MAX_CHUNK_RETRIES = 6
        private const val MAX_EOF_CONTINUATIONS = 8
    }

    class Factory(
        private val upstreamFactory: DataSource.Factory
    ) : DataSource.Factory {
        override fun createDataSource(): DataSource {
            return YouTubeChunkedDataSource(upstreamFactory.createDataSource())
        }
    }

    private var originalSpec: DataSpec? = null
    private var activeUrl: String = ""
    private var isChunkedMode = false
    private var useQueryRange = false // HTTP Range header FIRST to preserve URL signature
    private var totalLength = C.LENGTH_UNSET.toLong()
    private var currentPos = 0L
    private var remainingRequested = C.LENGTH_UNSET.toLong()
    private var chunkBytesRemaining = 0L
    private var requestNumber = 0
    private var isUpstreamOpen = false
    private var urlRefreshedCount = 0

    override fun addTransferListener(transferListener: TransferListener) {
        upstream.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        originalSpec = dataSpec
        activeUrl = dataSpec.uri.toString()
        urlRefreshedCount = 0

        val isGoogleVideo = activeUrl.contains("googlevideo.com/videoplayback", ignoreCase = true)
        val isLiveHls = activeUrl.contains(".m3u8", ignoreCase = true) ||
            activeUrl.contains("manifest.googlevideo.com", ignoreCase = true)

        if (!isGoogleVideo || isLiveHls) {
            isChunkedMode = false
            val len = upstream.open(dataSpec)
            isUpstreamOpen = true
            return len
        }

        isChunkedMode = true
        useQueryRange = false
        currentPos = dataSpec.position
        remainingRequested = dataSpec.length
        requestNumber = 0
        totalLength = extractClenFromUri(dataSpec.uri)

        openNextChunkWithRetry()

        return when {
            remainingRequested != C.LENGTH_UNSET.toLong() -> remainingRequested
            totalLength > 0L -> (totalLength - currentPos).coerceAtLeast(0L)
            else -> C.LENGTH_UNSET.toLong()
        }
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (!isChunkedMode) {
            return upstream.read(buffer, offset, length)
        }

        if (remainingRequested == 0L) return C.RESULT_END_OF_INPUT
        if (totalLength > 0L && currentPos >= totalLength) return C.RESULT_END_OF_INPUT

        var attempts = 0
        var eofContinuations = 0
        while (attempts < MAX_CHUNK_RETRIES) {
            if (!isUpstreamOpen || chunkBytesRemaining == 0L) {
                if (totalLength > 0L && currentPos >= totalLength) {
                    return C.RESULT_END_OF_INPUT
                }
                openNextChunkWithRetry()
                if (chunkBytesRemaining == 0L && totalLength > 0L && currentPos >= totalLength) {
                    return C.RESULT_END_OF_INPUT
                }
            }

            val maxRead = if (remainingRequested != C.LENGTH_UNSET.toLong()) {
                min(length.toLong(), remainingRequested).toInt()
            } else {
                length
            }

            try {
                val bytesRead = upstream.read(buffer, offset, maxRead)
                if (bytesRead == C.RESULT_END_OF_INPUT) {
                    closeUpstreamQuietly()
                    chunkBytesRemaining = 0L
                    if (totalLength > 0L && currentPos < totalLength) {
                        eofContinuations++
                        if (eofContinuations <= MAX_EOF_CONTINUATIONS) {
                            continue
                        }
                    }
                    return C.RESULT_END_OF_INPUT
                }

                if (bytesRead > 0) {
                    currentPos += bytesRead
                    if (chunkBytesRemaining > 0L) {
                        chunkBytesRemaining = (chunkBytesRemaining - bytesRead).coerceAtLeast(0L)
                    }
                    if (remainingRequested != C.LENGTH_UNSET.toLong()) {
                        remainingRequested = (remainingRequested - bytesRead).coerceAtLeast(0L)
                    }
                    return bytesRead
                }
            } catch (ioe: IOException) {
                closeUpstreamQuietly()
                chunkBytesRemaining = 0L
                attempts++
                if (attempts >= MAX_CHUNK_RETRIES) throw ioe
                sleepBackoff(attempts * 250L, ioe)
            }
        }
        return C.RESULT_END_OF_INPUT
    }

    private fun openNextChunkWithRetry() {
        val baseSpec = originalSpec ?: throw IOException("Missing DataSpec")

        // Proactively refresh URL if it is about to expire
        if (StreamUserAgentRegistry.isNearExpiry(activeUrl, bufferSec = 60L) && urlRefreshedCount < 2) {
            tryRefreshActiveUrl()
        }

        var lastError: IOException? = null
        for (attempt in 1..MAX_CHUNK_RETRIES) {
            closeUpstreamQuietly()
            val endByte = computeChunkEndByte()
            val expectedChunkLen = (endByte - currentPos + 1L).coerceAtLeast(1L)
            val ua = StreamUserAgentRegistry.resolveForUrl(activeUrl)

            val headers = HashMap<String, String>(baseSpec.httpRequestHeaders).apply {
                put("User-Agent", ua)
                put("Accept", "*/*")
                put("Accept-Encoding", "identity")
                put("Connection", "keep-alive")
            }

            val chunkSpec = if (useQueryRange) {
                val cleanBase = stripRangeParams(activeUrl)
                val sep = if (cleanBase.contains("?")) "&" else "?"
                val slicedUri = Uri.parse("$cleanBase${sep}range=$currentPos-$endByte&rn=${requestNumber++}")
                baseSpec.buildUpon()
                    .setUri(slicedUri)
                    .setPosition(0L)
                    .setLength(C.LENGTH_UNSET.toLong())
                    .setHttpRequestHeaders(headers)
                    .build()
            } else {
                baseSpec.buildUpon()
                    .setUri(Uri.parse(activeUrl))
                    .setPosition(currentPos)
                    .setLength(expectedChunkLen)
                    .setHttpRequestHeaders(headers)
                    .build()
            }

            try {
                val openedLen = upstream.open(chunkSpec)
                isUpstreamOpen = true
                if (totalLength == C.LENGTH_UNSET.toLong()) {
                    extractTotalLengthFromHeaders()?.let { totalLength = it }
                }
                chunkBytesRemaining = if (openedLen > 0L) openedLen else expectedChunkLen
                return
            } catch (httpErr: HttpDataSource.InvalidResponseCodeException) {
                lastError = httpErr
                when (httpErr.responseCode) {
                    403, 410 -> {
                        if (urlRefreshedCount < 2 && tryRefreshActiveUrl()) {
                            continue
                        }
                        if (!useQueryRange) {
                            useQueryRange = true
                            continue
                        }
                    }
                    400, 416 -> {
                        useQueryRange = !useQueryRange
                        continue
                    }
                }
                if (attempt < MAX_CHUNK_RETRIES) {
                    sleepBackoff(attempt * 300L, httpErr)
                }
            } catch (ioe: IOException) {
                lastError = ioe
                if (attempt < MAX_CHUNK_RETRIES) {
                    sleepBackoff(attempt * 300L, ioe)
                }
            }
        }
        throw lastError ?: IOException("Failed to open YouTube stream chunk at offset $currentPos")
    }

    private fun tryRefreshActiveUrl(): Boolean {
        val refresher = StreamUrlRefreshRegistry.onRefreshExpiredUrl ?: return false
        val refreshed = runCatching { refresher(activeUrl) }.getOrNull()
        if (!refreshed.isNullOrBlank() && refreshed != activeUrl) {
            activeUrl = refreshed
            urlRefreshedCount++
            val newClen = extractClenFromUri(Uri.parse(refreshed))
            if (newClen > 0L) totalLength = newClen
            return true
        }
        return false
    }

    private fun extractTotalLengthFromHeaders(): Long? = runCatching {
        val contentRange = upstream.responseHeaders["Content-Range"]?.firstOrNull()
            ?: upstream.responseHeaders["content-range"]?.firstOrNull()
            ?: return@runCatching null
        contentRange.substringAfter('/', "").trim().toLongOrNull()?.takeIf { it > 0L }
    }.getOrNull()

    private fun stripRangeParams(url: String): String =
        url.replace(Regex("""([?&])(range|rn)=[^&]*"""), "$1")
            .replace("?&", "?")
            .replace("&&", "&")
            .trimEnd('&', '?')

    private fun computeChunkEndByte(): Long {
        var end = currentPos + CHUNK_SIZE_BYTES - 1L
        if (totalLength > 0L) {
            end = min(end, totalLength - 1L)
        }
        if (remainingRequested != C.LENGTH_UNSET.toLong()) {
            end = min(end, currentPos + remainingRequested - 1L)
        }
        return end.coerceAtLeast(currentPos)
    }

    private fun extractClenFromUri(uri: Uri): Long = runCatching {
        uri.getQueryParameter("clen")?.toLongOrNull()?.takeIf { it > 0L } ?: C.LENGTH_UNSET.toLong()
    }.getOrDefault(C.LENGTH_UNSET.toLong())

    private fun sleepBackoff(ms: Long, cause: IOException) {
        try {
            Thread.sleep(ms)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
            throw cause
        }
    }

    private fun closeUpstreamQuietly() {
        if (isUpstreamOpen) {
            runCatching { upstream.close() }
            isUpstreamOpen = false
        }
    }

    override fun getUri(): Uri? = if (activeUrl.isNotBlank()) Uri.parse(activeUrl) else (originalSpec?.uri ?: upstream.uri)

    override fun getResponseHeaders(): Map<String, List<String>> = upstream.responseHeaders

    override fun close() {
        closeUpstreamQuietly()
        originalSpec = null
        activeUrl = ""
        isChunkedMode = false
        chunkBytesRemaining = 0L
        totalLength = C.LENGTH_UNSET.toLong()
        urlRefreshedCount = 0
    }
}
