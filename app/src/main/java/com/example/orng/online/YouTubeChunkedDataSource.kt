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
import kotlin.math.min

/**
 * Thread-safe registry mapping each resolved stream URL to the exact User-Agent
 * that generated it (ANDROID_VR, IOS, TVHTML5, WEB_EMBEDDED, PIPED, etc.).
 * Ensures `OrngPlaybackService` and `AdFreeYouTubeVideoStage` always send the
 * matching User-Agent to `googlevideo.com`, eliminating HTTP 403 / instant stalls.
 */
object StreamUserAgentRegistry {
    private const val MAX_ENTRIES = 160
    private val urlToUserAgent = ConcurrentHashMap<String, String>()

    fun register(url: String?, userAgent: String) {
        if (url.isNullOrBlank() || userAgent.isBlank()) return
        if (urlToUserAgent.size >= MAX_ENTRIES) {
            urlToUserAgent.clear()
        }
        urlToUserAgent[url] = userAgent
    }

    fun resolveForUrl(url: String?, fallback: String = YouTubeMusicService.DEFAULT_PLAYBACK_UA): String {
        if (url.isNullOrBlank()) return fallback
        urlToUserAgent[url]?.let { return it }
        val baseKey = url.substringBefore("&range=").substringBefore("&rn=")
        return urlToUserAgent[baseKey] ?: fallback
    }
}

/**
 * Zero-Stop, Anti-Throttle Chunked DataSource for BOUNZE! (Audio & HD Video):
 * - Fixes the ~1-minute sudden stop bug: tracks `bytesReadInCurrentChunk` vs `currentChunkRequestedLen`.
 *   Even when `clen=` is absent from the URL, if a chunk delivered its full requested byte slice,
 *   the DataSource seamlessly opens the next chunk instead of returning premature EOF!
 * - Uses YouTube's native `&range=start-end&rn=N` query parameter on `googlevideo.com` progressive URLs.
 * - Opens with a fast 256 KB first chunk (< 300 ms startup), then steps up to 1.5 MB steady chunks.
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
        const val DEFAULT_FIRST_CHUNK_BYTES = 256L * 1024L       // 256 KB instant startup
        const val DEFAULT_STEADY_CHUNK_BYTES = 1536L * 1024L     // 1.5 MB steady anti-throttle slice
        const val DEFAULT_MAX_CHUNK_RETRIES = 2
        private const val BASE_RETRY_BACKOFF_MS = 220L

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
    private var currentChunkRequestedLen: Long = 0L
    private var bytesReadInCurrentChunk: Long = 0L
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
        currentChunkRequestedLen = 0L
        bytesReadInCurrentChunk = 0L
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
                    closeQuietly()

                    // Determine if this was the end of the CURRENT chunk or true end-of-file:
                    val hitRequestedEnd = bytesRemainingInRequest == 0L
                    val hitKnownEnd = totalKnownLength != C.LENGTH_UNSET.toLong() && currentPosition >= totalKnownLength
                    val shortChunk = bytesReadInCurrentChunk == 0L ||
                        (currentChunkRequestedLen > 0L && bytesReadInCurrentChunk < currentChunkRequestedLen)

                    if (hitRequestedEnd || hitKnownEnd || shortChunk) {
                        reachedTrueEof = true
                        return C.RESULT_END_OF_INPUT
                    }

                    // Full chunk was delivered -> seamlessly advance to next chunk!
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
                    reachedTrueEof = true
                    return C.RESULT_END_OF_INPUT
                }
                throw httpErr
            } catch (ioe: IOException) {
                lastError = ioe
                closeQuietly()
                attempt++
                if (attempt <= maxChunkRetries) sleepBackoff(attempt)
            }
        }

        throw lastError ?: IOException("Chunked stream read failed at byte $currentPosition")
    }

    private fun openNextChunkWithRetry(): Boolean {
        val baseSpec = originalDataSpec ?: return false
        if (totalKnownLength != C.LENGTH_UNSET.toLong() && currentPosition >= totalKnownLength) {
            return false
        }
        if (bytesRemainingInRequest == 0L) return false

        closeQuietly()

        var desiredChunkLen = if (chunkIndex == 0) firstChunkBytes else steadyChunkBytes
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
                val openedLen = upstream.open(chunkSpec)
                isUpstreamOpen = true
                chunkIndex++
                currentChunkRequestedLen = desiredChunkLen
                bytesReadInCurrentChunk = 0L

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
            Thread.sleep((attempt * BASE_RETRY_BACKOFF_MS).coerceAtMost(800L))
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
        currentChunkRequestedLen = 0L
        bytesReadInCurrentChunk = 0L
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
