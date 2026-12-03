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
import kotlin.math.min

/**
 * Instant-Start, Anti-Throttle Chunked DataSource for BOUNZE! (Audio & HD Video):
 * - Opens with a fast 256 KB first chunk so ExoPlayer parses headers and begins playback in < 350 ms.
 * - Steps up to 1.0 MB steady chunks on direct `googlevideo.com/videoplayback` progressive URLs
 *   to bypass YouTube's single-stream CDN throttling without stalling.
 * - Passes HLS (`.m3u8`), DASH (`.mpd`), Piped/Invidious proxy URLs, live radio, and local files
 *   straight through untouched so proxy servers never deadlock on double-chunking.
 * - Extracts `clen=` directly from the URL query string for instant seeking and exact EOF detection.
 * - Recovers silently from transient mid-chunk socket drops (2 fast retries) while immediately
 *   surfacing expired 403/410 URLs so the player can rotate to a fresh stream without endless buffering.
 */
@OptIn(UnstableApi::class)
class YouTubeChunkedDataSource(
    private val upstream: DataSource,
    private val firstChunkBytes: Long = DEFAULT_FIRST_CHUNK_BYTES,
    private val steadyChunkBytes: Long = DEFAULT_STEADY_CHUNK_BYTES,
    private val maxChunkRetries: Int = DEFAULT_MAX_CHUNK_RETRIES
) : DataSource {

    companion object {
        const val DEFAULT_FIRST_CHUNK_BYTES = 256L * 1024L      // 256 KB for instant < 350 ms start
        const val DEFAULT_STEADY_CHUNK_BYTES = 1024L * 1024L    // 1.0 MB steady anti-throttle chunks
        const val DEFAULT_MAX_CHUNK_RETRIES = 2
        private const val BASE_RETRY_BACKOFF_MS = 220L

        fun isDirectGoogleVideoProgressive(uri: Uri?): Boolean {
            if (uri == null) return false
            val scheme = uri.scheme?.lowercase(Locale.US).orEmpty()
            if (scheme != "http" && scheme != "https") return false
            val host = uri.host?.lowercase(Locale.US).orEmpty()
            val path = uri.path?.lowercase(Locale.US).orEmpty()
            val full = uri.toString().lowercase(Locale.US)

            // Only chunk direct googlevideo.com progressive streams (never proxies, HLS, DASH, or pre-ranged URLs)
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

    private var currentPosition: Long = 0L
    private var bytesRemainingInRequest: Long = C.LENGTH_UNSET.toLong()
    private var totalKnownLength: Long = C.LENGTH_UNSET.toLong()
    private var bytesRemainingInChunk: Long = 0L
    private var chunkIndex: Int = 0

    override fun addTransferListener(transferListener: TransferListener) {
        upstream.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        closeQuietly()
        originalDataSpec = dataSpec
        currentPosition = dataSpec.position.coerceAtLeast(0L)
        bytesRemainingInRequest = dataSpec.length
        totalKnownLength = C.LENGTH_UNSET.toLong()
        bytesRemainingInChunk = 0L
        chunkIndex = 0

        val shouldChunk = isDirectGoogleVideoProgressive(dataSpec.uri) &&
            (dataSpec.length == C.LENGTH_UNSET.toLong() || dataSpec.length > firstChunkBytes)

        isChunkedMode = shouldChunk

        if (!shouldChunk) {
            val len = upstream.open(dataSpec)
            isUpstreamOpen = true
            return len
        }

        // Parse `clen=` immediately from URL so ExoPlayer knows exact media length before first header
        val clenFromUrl = runCatching { dataSpec.uri.getQueryParameter("clen")?.toLongOrNull() }.getOrNull()
        if (clenFromUrl != null && clenFromUrl > 0L) {
            totalKnownLength = clenFromUrl
        }

        val opened = openNextChunkWithRetry()
        if (!opened) {
            return 0L
        }

        return when {
            dataSpec.length != C.LENGTH_UNSET.toLong() -> dataSpec.length
            totalKnownLength != C.LENGTH_UNSET.toLong() -> (totalKnownLength - currentPosition).coerceAtLeast(0L)
            else -> C.LENGTH_UNSET.toLong()
        }
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0

        if (!isChunkedMode) {
            return upstream.read(buffer, offset, length)
        }

        if (bytesRemainingInRequest == 0L) {
            return C.RESULT_END_OF_INPUT
        }
        if (totalKnownLength != C.LENGTH_UNSET.toLong() && currentPosition >= totalKnownLength) {
            return C.RESULT_END_OF_INPUT
        }

        var attempt = 0
        var lastError: IOException? = null

        while (attempt <= maxChunkRetries) {
            try {
                if (!isUpstreamOpen || bytesRemainingInChunk <= 0L) {
                    val opened = openNextChunkWithRetry()
                    if (!opened) return C.RESULT_END_OF_INPUT
                }

                val maxToRead = if (bytesRemainingInRequest != C.LENGTH_UNSET.toLong()) {
                    min(length.toLong(), bytesRemainingInRequest).toInt()
                } else {
                    length
                }

                val readBytes = upstream.read(buffer, offset, maxToRead)
                if (readBytes == C.RESULT_END_OF_INPUT) {
                    closeQuietly()
                    val moreBytesRemain = when {
                        bytesRemainingInRequest == 0L -> false
                        totalKnownLength != C.LENGTH_UNSET.toLong() -> currentPosition < totalKnownLength
                        bytesRemainingInRequest != C.LENGTH_UNSET.toLong() -> bytesRemainingInRequest > 0L
                        else -> false
                    }
                    if (!moreBytesRemain) {
                        return C.RESULT_END_OF_INPUT
                    }
                    bytesRemainingInChunk = 0L
                    continue
                }

                if (readBytes > 0) {
                    currentPosition += readBytes
                    if (bytesRemainingInChunk != C.LENGTH_UNSET.toLong()) {
                        bytesRemainingInChunk = (bytesRemainingInChunk - readBytes).coerceAtLeast(0L)
                    }
                    if (bytesRemainingInRequest != C.LENGTH_UNSET.toLong()) {
                        bytesRemainingInRequest = (bytesRemainingInRequest - readBytes).coerceAtLeast(0L)
                    }
                }
                return readBytes
            } catch (interrupted: InterruptedIOException) {
                throw interrupted
            } catch (ioe: IOException) {
                lastError = ioe
                closeQuietly()
                bytesRemainingInChunk = 0L
                attempt++
                if (attempt <= maxChunkRetries) {
                    sleepBackoff(attempt)
                }
            }
        }

        throw lastError ?: IOException("Chunked stream read failed at byte $currentPosition")
    }

    private fun openNextChunkWithRetry(): Boolean {
        val baseSpec = originalDataSpec ?: return false
        if (totalKnownLength != C.LENGTH_UNSET.toLong() && currentPosition >= totalKnownLength) {
            return false
        }
        if (bytesRemainingInRequest == 0L) {
            return false
        }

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

        val chunkSpec = baseSpec.buildUpon()
            .setPosition(currentPosition)
            .setLength(desiredChunkLen)
            .build()

        var lastError: IOException? = null
        for (attempt in 1..maxChunkRetries) {
            try {
                val openedLen = upstream.open(chunkSpec)
                isUpstreamOpen = true
                chunkIndex++
                parseTotalLengthFromHeaders(openedLen, desiredChunkLen)

                bytesRemainingInChunk = when {
                    openedLen != C.LENGTH_UNSET.toLong() -> openedLen
                    else -> desiredChunkLen
                }
                return bytesRemainingInChunk > 0L
            } catch (e: HttpDataSource.InvalidResponseCodeException) {
                closeQuietly()
                if (e.responseCode == 416) {
                    totalKnownLength = currentPosition
                    return false
                }
                // Immediately surface expired/blocked URLs so the player rotates clients without hanging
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

    private fun parseTotalLengthFromHeaders(openedChunkLength: Long, requestedChunkLen: Long) {
        if (totalKnownLength != C.LENGTH_UNSET.toLong()) return
        val headers = upstream.responseHeaders
        val contentRange = headers["Content-Range"]?.firstOrNull()
            ?: headers["content-range"]?.firstOrNull()
        if (!contentRange.isNullOrBlank() && contentRange.contains("/")) {
            val totalStr = contentRange.substringAfter("/").trim()
            val parsed = totalStr.toLongOrNull()
            if (parsed != null && parsed > 0L) {
                totalKnownLength = parsed
                return
            }
        }
        if (currentPosition == 0L && openedChunkLength > requestedChunkLen) {
            totalKnownLength = openedChunkLength
        }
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
        bytesRemainingInChunk = 0L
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
