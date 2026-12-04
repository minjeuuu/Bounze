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

    /**
     * Returns true if a YouTube/GoogleVideo URL's `expire=` epoch second parameter
     * is within [bufferSec] seconds of expiring (or already expired).
     */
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
 * drops the socket before `clen`, `YouTubeChunkedDataSource` calls this refresher
 * to obtain a fresh signed URL and resumes seamlessly from the exact byte offset.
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
 * Unlimited-Length, Anti-Throttle, Anti-Cutoff Chunked DataSource for YouTube (`googlevideo.com/videoplayback`):
 * - No lifetime cap on total stream size, total chunk count, or total URL refreshes.
 * - Uses standard HTTP `Range: bytes=start-end` headers FIRST (preserving signed URLs untouched)
 *   and automatically flips to query `&range=` if a CDN node rejects HTTP Range headers.
 * - Adapts chunk size dynamically (256 KB – 512 KB) to defeat YouTube's ~55-second connection drop.
 * - Resets retry & refresh counters whenever `currentPos` advances by >= 4 KB so long tracks
 *   and multi-hour streams play continuously from start to finish without stopping.
 */
@OptIn(UnstableApi::class)
class YouTubeChunkedDataSource(
    private val upstream: DataSource
) : DataSource {

    companion object {
        private const val DEFAULT_CHUNK_BYTES = 512L * 1024L // 512 KB stays under YouTube's ~55s throttle window
        private const val MIN_CHUNK_BYTES = 256L * 1024L     // 256 KB fast-recovery chunk after a drop
        private const val MAX_CHUNK_BYTES = 768L * 1024L     // 768 KB when connection is fast & stable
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
    private var isChunkedMode = false
    private var useQueryRange = false
    private var totalLength = C.LENGTH_UNSET.toLong()
    private var currentPos = 0L
    private var lastHealthyPos = 0L
    private var remainingRequested = C.LENGTH_UNSET.toLong()
    private var chunkBytesRemaining = 0L
    private var activeChunkSizeBytes = DEFAULT_CHUNK_BYTES
    private var cleanChunksInRow = 0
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
        activeChunkSizeBytes = DEFAULT_CHUNK_BYTES
        cleanChunksInRow = 0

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
        currentPos = dataSpec.position.coerceAtLeast(0L)
        lastHealthyPos = currentPos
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

        var consecutiveIoErrors = 0
        var consecutiveZeroProgressEofs = 0

        while (consecutiveIoErrors < MAX_CONSECUTIVE_OPEN_RETRIES) {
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
                    val endedPrematurely = chunkBytesRemaining > 0L
                    chunkBytesRemaining = 0L

                    // Known totalLength reached -> true end of track
                    if (totalLength > 0L && currentPos >= totalLength) {
                        return C.RESULT_END_OF_INPUT
                    }

                    // If we haven't reached totalLength (or totalLength is unknown), continue seamlessly
                    if (totalLength == C.LENGTH_UNSET.toLong() || currentPos < totalLength) {
                        if (endedPrematurely) {
                            // Shrink chunk size to avoid the CDN's throttle cutoff
                            activeChunkSizeBytes = MIN_CHUNK_BYTES
                            cleanChunksInRow = 0
                        } else {
                            cleanChunksInRow++
                            if (cleanChunksInRow >= 4 && activeChunkSizeBytes < MAX_CHUNK_BYTES) {
                                activeChunkSizeBytes = (activeChunkSizeBytes + 128L * 1024L).coerceAtMost(MAX_CHUNK_BYTES)
                            }
                        }

                        val progressed = currentPos - lastHealthyPos >= PROGRESS_RESET_THRESHOLD_BYTES
                        if (progressed) {
                            lastHealthyPos = currentPos
                            consecutiveZeroProgressEofs = 0
                            refreshesAtCurrentOffset = 0
                        } else {
                            consecutiveZeroProgressEofs++
                        }

                        // If googlevideo.com drops the socket without progress, rotate to a fresh URL at currentPos
                        if (consecutiveZeroProgressEofs >= 2 && refreshesAtCurrentOffset < MAX_REFRESHES_AT_SAME_OFFSET) {
                            if (tryRefreshActiveUrl()) {
                                consecutiveZeroProgressEofs = 0
                            }
                        }

                        if (consecutiveZeroProgressEofs <= MAX_CONSECUTIVE_ZERO_PROGRESS_EOFS) {
                            continue
                        }
                    }
                    return C.RESULT_END_OF_INPUT
                }

                if (bytesRead > 0) {
                    currentPos += bytesRead
                    if (currentPos - lastHealthyPos >= PROGRESS_RESET_THRESHOLD_BYTES) {
                        lastHealthyPos = currentPos
                        refreshesAtCurrentOffset = 0
                    }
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
                activeChunkSizeBytes = MIN_CHUNK_BYTES
                cleanChunksInRow = 0
                consecutiveIoErrors++

                // On repeated socket failures at the same offset, try refreshing the URL
                if (consecutiveIoErrors >= 2 && refreshesAtCurrentOffset < MAX_REFRESHES_AT_SAME_OFFSET) {
                    tryRefreshActiveUrl()
                }
                if (consecutiveIoErrors >= MAX_CONSECUTIVE_OPEN_RETRIES) throw ioe
                sleepBackoff((consecutiveIoErrors * 220L).coerceAtMost(1500L), ioe)
            }
        }
        return C.RESULT_END_OF_INPUT
    }

    private fun openNextChunkWithRetry() {
        val baseSpec = originalSpec ?: throw IOException("Missing DataSpec")

        // Proactively refresh URL if it is approaching its expire= timestamp (no lifetime limit)
        if (StreamUserAgentRegistry.isNearExpiry(activeUrl, bufferSec = 90L) &&
            refreshesAtCurrentOffset < MAX_REFRESHES_AT_SAME_OFFSET
        ) {
            tryRefreshActiveUrl()
        }

        var lastError: IOException? = null
        for (attempt in 1..MAX_CONSECUTIVE_OPEN_RETRIES) {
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
                        if (refreshesAtCurrentOffset < MAX_REFRESHES_AT_SAME_OFFSET && tryRefreshActiveUrl()) {
                            continue
                        }
                        if (!useQueryRange) {
                            useQueryRange = true
                            continue
                        }
                    }
                    416 -> {
                        // Range Not Satisfiable: if we are past EOF when totalLength was unknown, end cleanly
                        if (totalLength == C.LENGTH_UNSET.toLong() && currentPos > 0L) {
                            totalLength = currentPos
                            chunkBytesRemaining = 0L
                            return
                        }
                        useQueryRange = !useQueryRange
                        continue
                    }
                    400 -> {
                        useQueryRange = !useQueryRange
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
        throw lastError ?: IOException("Failed to open YouTube stream chunk at offset $currentPos")
    }

    private fun tryRefreshActiveUrl(): Boolean {
        val refresher = StreamUrlRefreshRegistry.onRefreshExpiredUrl ?: return false
        val refreshed = runCatching { refresher(activeUrl) }.getOrNull()
        if (!refreshed.isNullOrBlank() && refreshed != activeUrl) {
            activeUrl = refreshed
            refreshesAtCurrentOffset++
            useQueryRange = false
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

    private fun computeChunkEndByte(): Long {
        var end = currentPos + activeChunkSizeBytes - 1L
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

    override fun getUri(): Uri? =
        if (activeUrl.isNotBlank()) Uri.parse(activeUrl) else (originalSpec?.uri ?: upstream.uri)

    override fun getResponseHeaders(): Map<String, List<String>> = upstream.responseHeaders

    override fun close() {
        closeUpstreamQuietly()
        originalSpec = null
        activeUrl = ""
        isChunkedMode = false
        chunkBytesRemaining = 0L
        totalLength = C.LENGTH_UNSET.toLong()
        refreshesAtCurrentOffset = 0
        activeChunkSizeBytes = DEFAULT_CHUNK_BYTES
        cleanChunksInRow = 0
    }
}
