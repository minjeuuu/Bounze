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
 * googlevideo.com never rejects mid-playback requests with HTTP 403, and checks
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
            if (uaByHostOrId.size > 300) {
                uaByHostOrId.keys.take(60).forEach { uaByHostOrId.remove(it) }
            }
        }
    }

    fun resolveForUrl(url: String?, fallback: String = DEFAULT_MOBILE_UA): String {
        if (url.isNullOrBlank()) return fallback.ifBlank { DEFAULT_MOBILE_UA }
        val key = extractKey(url)
        return uaByHostOrId[key]?.takeIf { it.isNotBlank() }
            ?: fallback.ifBlank { DEFAULT_MOBILE_UA }
    }

    fun isNearExpiry(url: String?, bufferSec: Long = 120L): Boolean {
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
 * Mid-stream URL refresher registry.
 * Whenever `googlevideo.com` returns HTTP 403/410, approaches expiry, or silently
 * drops the socket before the end of the file, `YouTubeChunkedDataSource` calls
 * this refresher to obtain a fresh signed URL and resumes from the exact byte offset.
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
            if (videoIdByUrlKey.size > 300) {
                videoIdByUrlKey.keys.take(60).forEach { videoIdByUrlKey.remove(it) }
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
 * Continuous, Unlimited-Length YouTube DataSource (No Chunk Limits, No KB/MB Caps):
 * - Streams continuously from `currentPos` to the end of the media without artificial
 *   KB/MB chunk slicing so playback stays smooth with zero sudden transitions.
 * - If the socket drops early or the CDN returns 403/410 mid-playback, it seamlessly
 *   reconnects at the exact byte offset `currentPos` (and rotates to a fresh signed URL
 *   via [StreamUrlRefreshRegistry] when needed).
 * - Resets retry & refresh counters whenever playback advances by >= 4 KB so tracks
 *   and multi-hour streams play continuously without stopping.
 */
@OptIn(UnstableApi::class)
class YouTubeChunkedDataSource(
    private val upstream: DataSource
) : DataSource {

    companion object {
        private const val MAX_CONSECUTIVE_OPEN_RETRIES = 8
        private const val MAX_CONSECUTIVE_ZERO_PROGRESS_EOFS = 6
        private const val MAX_REFRESHES_AT_SAME_OFFSET = 4
        private const val PROGRESS_RESET_THRESHOLD_BYTES = 4096L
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
    private var isManagedGoogleVideo = false
    private var useQueryRangeFallback = false
    private var totalLength = C.LENGTH_UNSET.toLong()
    private var currentPos = 0L
    private var lastHealthyPos = 0L
    private var remainingRequested = C.LENGTH_UNSET.toLong()
    private var requestNumber = 0
    private var isUpstreamOpen = false
    private var refreshesAtCurrentOffset = 0

    override fun addTransferListener(transferListener: TransferListener) {
        upstream.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        originalSpec = dataSpec
        activeUrl = dataSpec.uri.toString()
        refreshesAtCurrentOffset = 0

        val isGoogleVideo = activeUrl.contains("googlevideo.com/videoplayback", ignoreCase = true)
        val isLiveHls = activeUrl.contains(".m3u8", ignoreCase = true) ||
            activeUrl.contains("manifest.googlevideo.com", ignoreCase = true)

        if (!isGoogleVideo || isLiveHls) {
            isManagedGoogleVideo = false
            val len = upstream.open(dataSpec)
            isUpstreamOpen = true
            return len
        }

        isManagedGoogleVideo = true
        useQueryRangeFallback = false
        currentPos = dataSpec.position.coerceAtLeast(0L)
        lastHealthyPos = currentPos
        remainingRequested = dataSpec.length
        requestNumber = 0
        totalLength = extractClenFromUri(dataSpec.uri)

        openContinuousStreamWithRetry()

        return when {
            remainingRequested != C.LENGTH_UNSET.toLong() -> remainingRequested
            totalLength > 0L -> (totalLength - currentPos).coerceAtLeast(0L)
            else -> C.LENGTH_UNSET.toLong()
        }
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (!isManagedGoogleVideo) {
            return upstream.read(buffer, offset, length)
        }

        if (remainingRequested == 0L) return C.RESULT_END_OF_INPUT
        if (totalLength > 0L && currentPos >= totalLength) return C.RESULT_END_OF_INPUT

        var consecutiveIoErrors = 0
        var consecutiveZeroProgressEofs = 0

        while (consecutiveIoErrors < MAX_CONSECUTIVE_OPEN_RETRIES) {
            if (!isUpstreamOpen) {
                if (totalLength > 0L && currentPos >= totalLength) {
                    return C.RESULT_END_OF_INPUT
                }
                openContinuousStreamWithRetry()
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

                    // Reached true end of file
                    if (totalLength > 0L && currentPos >= totalLength) {
                        return C.RESULT_END_OF_INPUT
                    }
                    // If totalLength is unknown and we received no bytes on a fresh open, we are at EOF
                    if (totalLength == C.LENGTH_UNSET.toLong() && currentPos == lastHealthyPos && consecutiveZeroProgressEofs >= 2) {
                        return C.RESULT_END_OF_INPUT
                    }

                    // Premature socket EOF before end of track: seamlessly reconnect at exact currentPos
                    val progressed = currentPos - lastHealthyPos >= PROGRESS_RESET_THRESHOLD_BYTES
                    if (progressed) {
                        lastHealthyPos = currentPos
                        consecutiveZeroProgressEofs = 0
                        refreshesAtCurrentOffset = 0
                    } else {
                        consecutiveZeroProgressEofs++
                    }

                    if (consecutiveZeroProgressEofs >= 2 && refreshesAtCurrentOffset < MAX_REFRESHES_AT_SAME_OFFSET) {
                        if (tryRefreshActiveUrl()) {
                            consecutiveZeroProgressEofs = 0
                        }
                    }

                    if (consecutiveZeroProgressEofs <= MAX_CONSECUTIVE_ZERO_PROGRESS_EOFS) {
                        continue
                    }
                    return C.RESULT_END_OF_INPUT
                }

                if (bytesRead > 0) {
                    currentPos += bytesRead
                    if (currentPos - lastHealthyPos >= PROGRESS_RESET_THRESHOLD_BYTES) {
                        lastHealthyPos = currentPos
                        refreshesAtCurrentOffset = 0
                    }
                    if (remainingRequested != C.LENGTH_UNSET.toLong()) {
                        remainingRequested = (remainingRequested - bytesRead).coerceAtLeast(0L)
                    }
                    return bytesRead
                }
            } catch (ioe: IOException) {
                closeUpstreamQuietly()
                consecutiveIoErrors++

                if (consecutiveIoErrors >= 2 && refreshesAtCurrentOffset < MAX_REFRESHES_AT_SAME_OFFSET) {
                    tryRefreshActiveUrl()
                }
                if (consecutiveIoErrors >= MAX_CONSECUTIVE_OPEN_RETRIES) throw ioe
                sleepBackoff((consecutiveIoErrors * 220L).coerceAtMost(1500L), ioe)
            }
        }
        return C.RESULT_END_OF_INPUT
    }

    private fun openContinuousStreamWithRetry() {
        val baseSpec = originalSpec ?: throw IOException("Missing DataSpec")

        if (StreamUserAgentRegistry.isNearExpiry(activeUrl, bufferSec = 90L) &&
            refreshesAtCurrentOffset < MAX_REFRESHES_AT_SAME_OFFSET
        ) {
            tryRefreshActiveUrl()
        }

        var lastError: IOException? = null
        for (attempt in 1..MAX_CONSECUTIVE_OPEN_RETRIES) {
            closeUpstreamQuietly()
            val ua = StreamUserAgentRegistry.resolveForUrl(activeUrl)

            val headers = HashMap<String, String>(baseSpec.httpRequestHeaders).apply {
                put("User-Agent", ua)
                put("Accept", "*/*")
                put("Accept-Encoding", "identity")
                put("Connection", "keep-alive")
            }

            // Request full remaining stream with NO artificial KB/MB chunk cap
            val requestLen = if (remainingRequested != C.LENGTH_UNSET.toLong()) {
                remainingRequested
            } else {
                C.LENGTH_UNSET.toLong()
            }

            val streamSpec = if (useQueryRangeFallback && totalLength > 0L) {
                val cleanBase = stripRangeParams(activeUrl)
                val sep = if (cleanBase.contains("?")) "&" else "?"
                val endByte = if (requestLen != C.LENGTH_UNSET.toLong()) {
                    min(currentPos + requestLen - 1L, totalLength - 1L)
                } else {
                    totalLength - 1L
                }.coerceAtLeast(currentPos)
                val rangedUri = Uri.parse("$cleanBase${sep}range=$currentPos-$endByte&rn=${requestNumber++}")
                baseSpec.buildUpon()
                    .setUri(rangedUri)
                    .setPosition(0L)
                    .setLength(C.LENGTH_UNSET.toLong())
                    .setHttpRequestHeaders(headers)
                    .build()
            } else {
                baseSpec.buildUpon()
                    .setUri(Uri.parse(activeUrl))
                    .setPosition(currentPos)
                    .setLength(requestLen)
                    .setHttpRequestHeaders(headers)
                    .build()
            }

            try {
                val openedLen = upstream.open(streamSpec)
                isUpstreamOpen = true
                if (totalLength == C.LENGTH_UNSET.toLong()) {
                    extractTotalLengthFromHeaders()?.let { totalLength = it }
                        ?: if (openedLen > 0L) {
                            totalLength = currentPos + openedLen
                        }
                }
                return
            } catch (httpErr: HttpDataSource.InvalidResponseCodeException) {
                lastError = httpErr
                when (httpErr.responseCode) {
                    403, 410 -> {
                        if (refreshesAtCurrentOffset < MAX_REFRESHES_AT_SAME_OFFSET && tryRefreshActiveUrl()) {
                            continue
                        }
                        if (!useQueryRangeFallback && totalLength > 0L) {
                            useQueryRangeFallback = true
                            continue
                        }
                    }
                    416 -> {
                        if (totalLength == C.LENGTH_UNSET.toLong() && currentPos > 0L) {
                            totalLength = currentPos
                            return
                        }
                        useQueryRangeFallback = !useQueryRangeFallback
                        continue
                    }
                    400 -> {
                        useQueryRangeFallback = !useQueryRangeFallback
                        continue
                    }
                }
                if (attempt < MAX_CONSECUTIVE_OPEN_RETRIES) {
                    sleepBackoff((attempt * 280L).coerceAtMost(1800L), httpErr)
                }
            } catch (ioe: IOException) {
                lastError = ioe
                if (attempt >= 3 && refreshesAtCurrentOffset < MAX_REFRESHES_AT_SAME_OFFSET) {
                    tryRefreshActiveUrl()
                }
                if (attempt < MAX_CONSECUTIVE_OPEN_RETRIES) {
                    sleepBackoff((attempt * 280L).coerceAtMost(1800L), ioe)
                }
            }
        }
        throw lastError ?: IOException("Failed to open YouTube stream at offset $currentPos")
    }

    private fun tryRefreshActiveUrl(): Boolean {
        val refresher = StreamUrlRefreshRegistry.onRefreshExpiredUrl ?: return false
        val refreshed = runCatching { refresher(activeUrl) }.getOrNull()
        if (!refreshed.isNullOrBlank() && refreshed != activeUrl) {
            activeUrl = refreshed
            refreshesAtCurrentOffset++
            useQueryRangeFallback = false
            val newClen = extractClenFromUri(Uri.parse(refreshed))
            if (newClen > 0L) totalLength = newClen
            return true
        }
        refreshesAtCurrentOffset++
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

    override fun getUri(): Uri? =
        if (activeUrl.isNotBlank()) Uri.parse(activeUrl) else (originalSpec?.uri ?: upstream.uri)

    override fun getResponseHeaders(): Map<String, List<String>> = upstream.responseHeaders

    override fun close() {
        closeUpstreamQuietly()
        originalSpec = null
        activeUrl = ""
        isManagedGoogleVideo = false
        totalLength = C.LENGTH_UNSET.toLong()
        refreshesAtCurrentOffset = 0
    }
}
