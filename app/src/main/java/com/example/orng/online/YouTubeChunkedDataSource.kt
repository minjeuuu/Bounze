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
 * Hardened Anti-Throttle, Auto-Retrying Chunked DataSource for BOUNZE! (Audio & HD Video):
 * - Automatically detects YouTube / GoogleVideo CDN URLs and streams them in 1.8 MB HTTP Range
 *   chunks to bypass YouTube's single-request bandwidth throttling.
 * - Passes non-YouTube URLs (live radio, HLS `.m3u8`, DASH `.mpd`, local files) straight through
 *   to the upstream DataSource with zero overhead.
 * - Recovers silently from mid-stream socket drops, timeouts, and transient HTTP errors by
 *   retrying from the exact byte offset (up to 4 attempts with exponential backoff) so ExoPlayer
 *   never stops or stalls suddenly.
 * - Parses `Content-Range` headers to prevent premature `STATE_ENDED` drops on partial chunks.
 */
@OptIn(UnstableApi::class)
class YouTubeChunkedDataSource(
    private val upstream: DataSource,
    private val chunkSizeBytes: Long = DEFAULT_CHUNK_SIZE_BYTES,
    private val maxChunkRetries: Int = DEFAULT_MAX_CHUNK_RETRIES
) : DataSource {

    companion object {
        const val DEFAULT_CHUNK_SIZE_BYTES = 1_800_000L // ~1.8 MB per Range request (optimal anti-throttle size)
        const val DEFAULT_MAX_CHUNK_RETRIES = 4
        private const val BASE_RETRY_BACKOFF_MS = 320L

        fun isChunkableYouTubeUrl(uri: Uri?): Boolean {
            if (uri == null) return false
            val scheme = uri.scheme?.lowercase(Locale.US).orEmpty()
            if (scheme != "http" && scheme != "https") return false
            val host = uri.host?.lowercase(Locale.US).orEmpty()
            val path = uri.path?.lowercase(Locale.US).orEmpty()
            // Never chunk HLS/DASH manifests or live radio streams
            if (path.endsWith(".m3u8") || path.endsWith(".mpd") || path.contains("/hls/") || path.contains("manifest/")) {
                return false
            }
            return host.contains("googlevideo.com") ||
                host.contains("youtube.com") ||
                host.contains("pipedproxy") ||
                host.contains("invidious") ||
                path.contains("videoplayback")
        }
    }

    class Factory(
        private val upstreamFactory: DataSource.Factory,
        private val chunkSizeBytes: Long = DEFAULT_CHUNK_SIZE_BYTES,
        private val maxChunkRetries: Int = DEFAULT_MAX_CHUNK_RETRIES
    ) : DataSource.Factory {
        override fun createDataSource(): DataSource {
            return YouTubeChunkedDataSource(
                upstream = upstreamFactory.createDataSource(),
                chunkSizeBytes = chunkSizeBytes,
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

    override fun addTransferListener(transferListener: TransferListener) {
        upstream.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        closeQuietly()
        originalDataSpec = dataSpec
        currentPosition = dataSpec.position
        bytesRemainingInRequest = dataSpec.length
        totalKnownLength = C.LENGTH_UNSET.toLong()
        bytesRemainingInChunk = 0L

        // Bypass chunking for non-YouTube URLs or already-bounded small requests
        val shouldChunk = isChunkableYouTubeUrl(dataSpec.uri) &&
            (dataSpec.length == C.LENGTH_UNSET.toLong() || dataSpec.length > chunkSizeBytes)

        isChunkedMode = shouldChunk

        if (!shouldChunk) {
            val len = upstream.open(dataSpec)
            isUpstreamOpen = true
            return len
        }

        openNextChunkWithRetry()

        return when {
            dataSpec.length != C.LENGTH_UNSET.toLong() -> dataSpec.length
            totalKnownLength != C.LENGTH_UNSET.toLong() -> (totalKnownLength - dataSpec.position).coerceAtLeast(0L)
            else -> C.LENGTH_UNSET.toLong()
        }
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0

        if (!isChunkedMode) {
            return upstream.read(buffer, offset, length)
        }

        // Check if we've satisfied the caller's exact requested byte range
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
                    // If we know there are still more bytes in the file, open the next chunk seamlessly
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

    /**
     * Opens the next 1.8 MB Range chunk starting at `currentPosition` with automatic retry.
     * Returns `false` if we have cleanly reached the true end of the media file.
     */
    private fun openNextChunkWithRetry(): Boolean {
        val baseSpec = originalDataSpec ?: return false
        if (totalKnownLength != C.LENGTH_UNSET.toLong() && currentPosition >= totalKnownLength) {
            return false
        }
        if (bytesRemainingInRequest == 0L) {
            return false
        }

        closeQuietly()

        var desiredChunkLen = chunkSizeBytes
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
                parseTotalLengthFromHeaders(openedLen)

                bytesRemainingInChunk = when {
                    openedLen != C.LENGTH_UNSET.toLong() -> openedLen
                    else -> desiredChunkLen
                }
                return true
            } catch (e: HttpDataSource.InvalidResponseCodeException) {
                closeQuietly()
                // HTTP 416 Range Not Satisfiable means we reached exact EOF
                if (e.responseCode == 416) {
                    totalKnownLength = currentPosition
                    return false
                }
                // Do not waste retries on hard 403/410 expired signed URLs — let ViewModel refresh URL immediately
                if (e.responseCode == 403 || e.responseCode == 410 || e.responseCode == 404) {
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

    private fun parseTotalLengthFromHeaders(openedChunkLength: Long) {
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
        // If server ignored Range and returned full 200 OK length from byte 0
        if (currentPosition == 0L && openedChunkLength > chunkSizeBytes) {
            totalKnownLength = openedChunkLength
        }
    }

    private fun sleepBackoff(attempt: Int) {
        try {
            Thread.sleep((attempt * BASE_RETRY_BACKOFF_MS).coerceAtMost(2_000L))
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
    }

    private fun closeQuietly() {
        if (isUpstreamOpen) {
            isUpstreamOpen = false
            runCatching { upstream.close() }
        }
    }
}
