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
import java.io.InterruptedIOException
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.min

/**
 * Thread-safe registry mapping each resolved stream URL to:
 * 1. The exact User-Agent that generated it (ANDROID_VR, IOS, TVHTML5, WEB_EMBEDDED, PIPED, etc.).
 * 2. Its embedded `expire=` epoch timestamp so stale URLs are never reused near expiration.
 */
object StreamUserAgentRegistry {
    private const val MAX_ENTRIES = 200
    private val urlToUserAgent = ConcurrentHashMap<String, String>()
    private val urlToExpireEpochSec = ConcurrentHashMap<String, Long>()

    fun register(url: String?, userAgent: String) {
        if (url.isNullOrBlank() || userAgent.isBlank()) return
        if (urlToUserAgent.size >= MAX_ENTRIES) {
            urlToUserAgent.clear()
            urlToExpireEpochSec.clear()
        }
        urlToUserAgent[url] = userAgent
        val baseKey = stripRangeParams(url)
        urlToUserAgent[baseKey] = userAgent

        val expireSec = extractExpireEpochSec(url)
        if (expireSec > 0L) {
            urlToExpireEpochSec[url] = expireSec
            urlToExpireEpochSec[baseKey] = expireSec
        }
    }

    fun resolveForUrl(url: String?, fallback: String = YouTubeMusicService.DEFAULT_PLAYBACK_UA): String {
        if (url.isNullOrBlank()) return fallback
        urlToUserAgent[url]?.let { return it }
        val baseKey = stripRangeParams(url)
        return urlToUserAgent[baseKey] ?: fallback
    }

    fun isNearExpiry(url: String?, bufferSec: Long = 90L): Boolean {
        if (url.isNullOrBlank()) return false
        val expireSec = urlToExpireEpochSec[url]
            ?: urlToExpireEpochSec[stripRangeParams(url)]
            ?: extractExpireEpochSec(url)
        if (expireSec <= 0L) return false
        val nowSec = System.currentTimeMillis() / 1000L
        return (expireSec - nowSec) <= bufferSec
    }

    private fun stripRangeParams(url: String): String =
        url.substringBefore("&range=").substringBefore("?range=").substringBefore("&rn=")

    private fun extractExpireEpochSec(url: String): Long = runCatching {
        Uri.parse(url).getQueryParameter("expire")?.toLongOrNull() ?: 0L
    }.getOrDefault(0L)
}

/**
 * Zero-Stop, Bandwidth-Adaptive Chunked DataSource for BOUNZE! (Audio & HD Video):
 * - Fixes the ~1-minute sudden stop bug: `googlevideo.com` often ends a single HTTP response
 *   at a 512 KB–1 MB media cluster boundary even when a larger `&range=` was requested.
 *   Instead of falsely treating a cluster boundary as EOF, this DataSource parses `Content-Range`
 *   and `clen=` to track the exact total byte length and seamlessly opens the next chunk at
 *   `currentPosition` until the true end of the media file is reached.
 * - Adaptive Chunk Sizing: starts with a fast 192 KB initial slice (< 250 ms first audio/video frame)
 *   and dynamically scales subsequent slices between 256 KB and 1,024 KB based on measured throughput.
 * - Mid-Chunk Socket Recovery: if an upstream socket resets mid-chunk, it transparently reconnects
 *   at the exact `currentPosition` byte offset without interrupting ExoPlayer.
 * - Passes HLS (`.m3u8`), DASH (`.mpd`), Piped/Invidious proxies, live radio, and local files untouched.
 */
@OptIn(UnstableApi::class)
class YouTubeChunkedDataSource(
    private val upstream: DataSource,
    private val firstChunkBytes: Long = DEFAULT_FIRST_CHUNK_BYTES,
    private val steadyChunkBytes: Long = DEFAULT_STEADY_CHUNK_BYTES,
    private val maxChunkRetries: Int = DEFAULT_MAX_CHUNK_RETRIES
) : DataSource {

    companion object {
        const val DEFAULT_FIRST_CHUNK_BYTES = 192L * 1024L       // 192 KB instant first frame
        const val DEFAULT_STEADY_CHUNK_BYTES = 768L * 1024L      // 768 KB anti-throttle steady slice
        const val MIN_ADAPTIVE_CHUNK_BYTES = 256L * 1024L        // 256 KB on slow connections
        const val MAX_ADAPTIVE_CHUNK_BYTES = 1024L * 1024L       // 1,024 KB on fast connections
        const val DEFAULT_MAX_CHUNK_RETRIES = 3
        private const val BASE_RETRY_BACKOFF_MS = 180L

        private val contentRangeTotalRegex = Regex("""bytes\s+\d+-\d+/(\d+)""", RegexOption.IGNORE_CASE)

        fun isDirectGoogleVideoProgressive(uri: Uri?): Boolean {
            if (uri == null) return false
            val scheme = uri.scheme?.lowercase(Locale.US).orEmpty()
            if (scheme != "http" && scheme != "https") return false
            val host = uri.host?.lowercase(Locale.US).orEmpty()
            val path = uri.path?.lowercase(Locale.US).orEmpty()
            val full = uri.toString().lowercase(Locale.US)

            if (!host.contains("googlevideo.com") || !path.contains("videoplayback")) return false
            if (full.contains(".m3u8") ||
                full.contains(".mpd") ||
                full.contains("manifest/hls") ||
                full.contains("manifest/dash") ||
                full.contains("&range=") ||
                full.contains("?range=")
            ) {
                return false
            }
            return true
        }
    }

    class Factory(
        private val upstreamFactory: DataSource.Factory,
        private val firstChunkBytes: Long = DEFAULT_FIRST_CHUNK_BYTES,
        private val steadyChunkBytes: Long = DEFAULT_STEADY_CHUNK_BYTES,
        private val maxChunkRetries: Int = DEFAULT_MAX_CHUNK_RETRIES
    ) : DataSource.Factory {
        override fun createDataSource(): DataSource {
            return YouTubeChunkedDataSource(
                upstream = upstreamFactory.createDataSource(),
                firstChunkBytes = firstChunkBytes,
                steadyChunkBytes = steadyChunkBytes,
                maxChunkRetries = maxChunkRetries
            )
        }
    }

    private var originalDataSpec: DataSpec? = null
    private var isChunkedMode: Boolean = false
    private var isUpstreamOpen: Boolean = false
    private var reachedTrueEof: Boolean = false

    private var currentPosition: Long = 0L
    private var bytesRemainingInRequest: Long = C.LENGTH_UNSET.toLong()
    private var totalKnownLength: Long = C.LENGTH_UNSET.toLong()
    private var bytesReadInCurrentChunk: Long = 0L
    private var chunkOpenedWallMs: Long = 0L
    private var adaptiveSteadyChunkBytes: Long = steadyChunkBytes
    private var consecutiveTinyChunks: Int = 0
    private var chunkIndex: Int = 0

    override fun addTransferListener(transferListener: TransferListener) {
        upstream.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        closeQuietly()
        val matchedUa = StreamUserAgentRegistry.resolveForUrl(dataSpec.uri.toString())
        val mergedHeaders = HashMap<String, String>(dataSpec.httpRequestHeaders).apply {
            put("User-Agent", matchedUa)
            put("Accept", "*/*")
            put("Accept-Encoding", "identity")
        }
        val enrichedSpec = dataSpec.buildUpon()
            .setHttpRequestHeaders(mergedHeaders)
            .build()

        originalDataSpec = enrichedSpec
        currentPosition = enrichedSpec.position.coerceAtLeast(0L)
        bytesRemainingInRequest = enrichedSpec.length
        totalKnownLength = C.LENGTH_UNSET.toLong()
        bytesReadInCurrentChunk = 0L
        adaptiveSteadyChunkBytes = steadyChunkBytes.coerceIn(MIN_ADAPTIVE_CHUNK_BYTES, MAX_ADAPTIVE_CHUNK_BYTES)
        consecutiveTinyChunks = 0
        chunkIndex = 0
        reachedTrueEof = false

        val shouldChunk = isDirectGoogleVideoProgressive(enrichedSpec.uri) &&
            (enrichedSpec.length == C.LENGTH_UNSET.toLong() || enrichedSpec.length > firstChunkBytes)

        isChunkedMode = shouldChunk

        if (!shouldChunk) {
            val len = upstream.open(enrichedSpec)
            isUpstreamOpen = true
            return len
        }

        val clenFromUrl = runCatching { enrichedSpec.uri.getQueryParameter("clen")?.toLongOrNull() }.getOrNull()
        if (clenFromUrl != null && clenFromUrl > 0L) {
            totalKnownLength = clenFromUrl
        }

        val opened = openNextChunkWithRetry()
        if (!opened) {
            reachedTrueEof = true
            return 0L
        }

        return when {
            enrichedSpec.length != C.LENGTH_UNSET.toLong() -> enrichedSpec.length
            totalKnownLength != C.LENGTH_UNSET.toLong() -> (totalKnownLength - currentPosition).coerceAtLeast(0L)
            else -> C.LENGTH_UNSET.toLong()
        }
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0

        if (!isChunkedMode) {
            return upstream.read(buffer, offset, length)
        }

        if (reachedTrueEof) return C.RESULT_END_OF_INPUT
        if (bytesRemainingInRequest == 0L) {
            reachedTrueEof = true
            return C.RESULT_END_OF_INPUT
        }
        if (totalKnownLength != C.LENGTH_UNSET.toLong() && currentPosition >= totalKnownLength) {
            reachedTrueEof = true
            return C.RESULT_END_OF_INPUT
        }

        var attempt = 0
        var lastError: IOException? = null

        while (attempt <= maxChunkRetries) {
            try {
                if (!isUpstreamOpen) {
                    val opened = openNextChunkWithRetry()
                    if (!opened) {
                        reachedTrueEof = true
                        return C.RESULT_END_OF_INPUT
                    }
                }

                val maxToRead = if (bytesRemainingInRequest != C.LENGTH_UNSET.toLong()) {
                    min(length.toLong(), bytesRemainingInRequest).toInt()
                } else {
                    length
                }

                val readBytes = upstream.read(buffer, offset, maxToRead)
                if (readBytes == C.RESULT_END_OF_INPUT) {
                    val finishedChunkBytes = bytesReadInCurrentChunk
                    updateAdaptiveChunkSizing(finishedChunkBytes)
                    closeQuietly()

                    // True EOF checks:
                    // 1. Caller's bounded byte request is 100% fulfilled.
                    // 2. Total file size (`clen` or `Content-Range`) has been reached.
                    // 3. Server returned 0 bytes for this range (past end of stream).
                    // 4. Multiple consecutive tiny (< 4 KB) fragments indicate stream end.
                    val hitRequestedEnd = bytesRemainingInRequest == 0L
                    val hitKnownEnd = totalKnownLength != C.LENGTH_UNSET.toLong() && currentPosition >= totalKnownLength
                    val emptyChunk = finishedChunkBytes == 0L

                    if (finishedChunkBytes in 1L..4095L) {
                        consecutiveTinyChunks++
                    } else if (finishedChunkBytes >= 4096L) {
                        consecutiveTinyChunks = 0
                    }

                    if (hitRequestedEnd || hitKnownEnd || emptyChunk || consecutiveTinyChunks >= 3) {
                        reachedTrueEof = true
                        return C.RESULT_END_OF_INPUT
                    }

                    // Server closed this HTTP chunk at a media cluster boundary -> open next chunk!
                    val openedNext = openNextChunkWithRetry()
                    if (!openedNext) {
                        reachedTrueEof = true
                        return C.RESULT_END_OF_INPUT
                    }
                    continue
                }

                if (readBytes > 0) {
                    currentPosition += readBytes
                    bytesReadInCurrentChunk += readBytes
                    if (bytesRemainingInRequest != C.LENGTH_UNSET.toLong()) {
                        bytesRemainingInRequest = (bytesRemainingInRequest - readBytes).coerceAtLeast(0L)
                    }
                }
                return readBytes
            } catch (interrupted: InterruptedIOException) {
                throw interrupted
            } catch (httpErr: HttpDataSource.InvalidResponseCodeException) {
                closeQuietly()
                if (httpErr.responseCode == 416) {
                    totalKnownLength = currentPosition
                    reachedTrueEof = true
                    return C.RESULT_END_OF_INPUT
                }
                throw httpErr
            } catch (ioe: IOException) {
                lastError = ioe
                closeQuietly()
                attempt++
                if (attempt <= maxChunkRetries) {
                    sleepBackoff(attempt)
                }
            }
        }

        throw lastError ?: IOException("Chunked stream read failed at byte $currentPosition")
    }

    private fun updateAdaptiveChunkSizing(deliveredBytes: Long) {
        if (deliveredBytes < 32L * 1024L || chunkOpenedWallMs <= 0L) return
        val elapsedMs = max(1L, System.currentTimeMillis() - chunkOpenedWallMs)
        val bytesPerSec = (deliveredBytes * 1000L) / elapsedMs
        adaptiveSteadyChunkBytes = when {
            bytesPerSec >= 1_200_000L -> MAX_ADAPTIVE_CHUNK_BYTES     // >= 1.2 MB/s -> 1 MB chunks
            bytesPerSec >= 450_000L -> DEFAULT_STEADY_CHUNK_BYTES     // >= 450 KB/s -> 768 KB chunks
            else -> MIN_ADAPTIVE_CHUNK_BYTES                          // slower network -> 256 KB chunks
        }
    }

    private fun extractTotalLengthFromHeaders(headers: Map<String, List<String>>) {
        if (totalKnownLength != C.LENGTH_UNSET.toLong()) return
        for ((key, values) in headers) {
            if (key.equals("Content-Range", ignoreCase = true)) {
                for (v in values) {
                    val total = contentRangeTotalRegex.find(v)?.groupValues?.getOrNull(1)?.toLongOrNull()
                    if (total != null && total > 0L) {
                        totalKnownLength = total
                        return
                    }
                }
            }
        }
    }

    private fun openNextChunkWithRetry(): Boolean {
        val baseSpec = originalDataSpec ?: return false
        if (totalKnownLength != C.LENGTH_UNSET.toLong() && currentPosition >= totalKnownLength) {
            return false
        }
        if (bytesRemainingInRequest == 0L) return false

        closeQuietly()

        var desiredChunkLen = if (chunkIndex == 0) firstChunkBytes else adaptiveSteadyChunkBytes
        if (bytesRemainingInRequest != C.LENGTH_UNSET.toLong()) {
            desiredChunkLen = min(desiredChunkLen, bytesRemainingInRequest)
        }
        if (totalKnownLength != C.LENGTH_UNSET.toLong()) {
            val leftInFile = (totalKnownLength - currentPosition).coerceAtLeast(0L)
            if (leftInFile == 0L) return false
            desiredChunkLen = min(desiredChunkLen, leftInFile)
        }

        val rangeEnd = (currentPosition + desiredChunkLen - 1L).coerceAtLeast(currentPosition)
        val baseUrlStr = baseSpec.uri.toString()
        val sep = if (baseUrlStr.contains("?")) "&" else "?"
        val rangedUri = Uri.parse("$baseUrlStr${sep}range=$currentPosition-$rangeEnd&rn=$chunkIndex")

        val chunkSpec = baseSpec.buildUpon()
            .setUri(rangedUri)
            .setPosition(0L)
            .setLength(C.LENGTH_UNSET.toLong())
            .build()

        var lastError: IOException? = null
        for (attempt in 1..maxChunkRetries) {
            try {
                chunkOpenedWallMs = System.currentTimeMillis()
                val openedLen = upstream.open(chunkSpec)
                isUpstreamOpen = true
                chunkIndex++
                bytesReadInCurrentChunk = 0L

                extractTotalLengthFromHeaders(upstream.responseHeaders)

                if (openedLen == 0L) {
                    closeQuietly()
                    return false
                }
                return true
            } catch (e: HttpDataSource.InvalidResponseCodeException) {
                closeQuietly()
                if (e.responseCode == 416) {
                    totalKnownLength = currentPosition
                    return false
                }
                if (e.responseCode in setOf(403, 404, 410, 429)) {
                    throw e
                }
                lastError = e
                if (attempt < maxChunkRetries) sleepBackoff(attempt)
            } catch (interrupted: InterruptedIOException) {
                closeQuietly()
                throw interrupted
            } catch (ioe: IOException) {
                closeQuietly()
                lastError = ioe
                if (attempt < maxChunkRetries) sleepBackoff(attempt)
            }
        }

        throw lastError ?: IOException("Failed to open chunk at offset $currentPosition")
    }

    private fun sleepBackoff(attempt: Int) {
        try {
            Thread.sleep((attempt * BASE_RETRY_BACKOFF_MS).coerceAtMost(900L))
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
    }

    override fun getUri(): Uri? = upstream.uri ?: originalDataSpec?.uri

    override fun getResponseHeaders(): Map<String, List<String>> = upstream.responseHeaders

    override fun close() {
        closeQuietly()
        originalDataSpec = null
        isChunkedMode = false
        reachedTrueEof = false
        bytesReadInCurrentChunk = 0L
        chunkOpenedWallMs = 0L
        consecutiveTinyChunks = 0
        bytesRemainingInRequest = C.LENGTH_UNSET.toLong()
        totalKnownLength = C.LENGTH_UNSET.toLong()
        chunkIndex = 0
    }

    private fun closeQuietly() {
        if (isUpstreamOpen) {
            isUpstreamOpen = false
            runCatching { upstream.close() }
        }
    }
}
