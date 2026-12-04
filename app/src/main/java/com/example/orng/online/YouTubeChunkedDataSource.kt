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
            if (uaByHostOrId.size > 160) {
                uaByHostOrId.keys.take(40).forEach { uaByHostOrId.remove(it) }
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

    private fun extractKey(url: String): String = runCatching {
        val uri = Uri.parse(url)
        uri.getQueryParameter("id")
            ?: uri.getQueryParameter("ei")
            ?: uri.host.orEmpty()
    }.getOrDefault("")
}

/**
 * Anti-Throttle Chunked DataSource for YouTube (`googlevideo.com/videoplayback`):
 * - Prevents the ~1-minute playback cutoff by slicing requests into 512 KB chunks.
 * - Automatically advances across chunk boundaries when the server closes a socket.
 * - Retries transient TCP resets / 5xx / 403 glitches per chunk without dropping playback.
 */
@OptIn(UnstableApi::class)
class YouTubeChunkedDataSource(
    private val upstream: DataSource
) : DataSource {

    companion object {
        private const val CHUNK_SIZE_BYTES = 512L * 1024L // 512 KB anti-throttle sweet spot
        private const val MAX_CHUNK_RETRIES = 5
    }

    class Factory(
        private val upstreamFactory: DataSource.Factory
    ) : DataSource.Factory {
        override fun createDataSource(): DataSource {
            return YouTubeChunkedDataSource(upstreamFactory.createDataSource())
        }
    }

    private var originalSpec: DataSpec? = null
    private var isChunkedMode = false
    private var useQueryRange = true
    private var totalLength = C.LENGTH_UNSET.toLong()
    private var currentPos = 0L
    private var remainingRequested = C.LENGTH_UNSET.toLong()
    private var chunkBytesRemaining = 0L
    private var requestNumber = 0
    private var isUpstreamOpen = false

    override fun addTransferListener(transferListener: TransferListener) {
        upstream.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        originalSpec = dataSpec
        val url = dataSpec.uri.toString()
        val isGoogleVideo = url.contains("googlevideo.com/videoplayback", ignoreCase = true)
        val isLiveHls = url.contains(".m3u8", ignoreCase = true) ||
            url.contains("manifest.googlevideo.com", ignoreCase = true)

        if (!isGoogleVideo || isLiveHls) {
            isChunkedMode = false
            val len = upstream.open(dataSpec)
            isUpstreamOpen = true
            return len
        }

        isChunkedMode = true
        useQueryRange = !url.contains("range=", ignoreCase = true)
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
                        attempts++
                        continue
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
                try {
                    Thread.sleep(attempts * 300L)
                } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                    throw ioe
                }
            }
        }
        return C.RESULT_END_OF_INPUT
    }

    private fun openNextChunkWithRetry() {
        val baseSpec = originalSpec ?: throw IOException("Missing DataSpec")
        val baseUrl = baseSpec.uri.toString()
        val ua = StreamUserAgentRegistry.resolveForUrl(baseUrl)

        var lastError: IOException? = null
        for (attempt in 1..MAX_CHUNK_RETRIES) {
            closeUpstreamQuietly()
            val endByte = computeChunkEndByte()
            val expectedChunkLen = (endByte - currentPos + 1L).coerceAtLeast(1L)

            val headers = HashMap<String, String>(baseSpec.httpRequestHeaders).apply {
                put("User-Agent", ua)
                put("Accept", "*/*")
                put("Accept-Encoding", "identity")
                put("Connection", "keep-alive")
            }

            val chunkSpec = if (useQueryRange) {
                val sep = if (baseUrl.contains("?")) "&" else "?"
                val slicedUri = Uri.parse("$baseUrl${sep}range=$currentPos-$endByte&rn=${requestNumber++}")
                baseSpec.buildUpon()
                    .setUri(slicedUri)
                    .setPosition(0L)
                    .setLength(C.LENGTH_UNSET.toLong())
                    .setHttpRequestHeaders(headers)
                    .build()
            } else {
                baseSpec.buildUpon()
                    .setPosition(currentPos)
                    .setLength(expectedChunkLen)
                    .setHttpRequestHeaders(headers)
                    .build()
            }

            try {
                val openedLen = upstream.open(chunkSpec)
                isUpstreamOpen = true
                chunkBytesRemaining = if (openedLen > 0L) openedLen else expectedChunkLen
                return
            } catch (httpErr: HttpDataSource.InvalidResponseCodeException) {
                lastError = httpErr
                if ((httpErr.responseCode == 400 || httpErr.responseCode == 403) && useQueryRange) {
                    useQueryRange = false
                    continue
                }
                if (attempt < MAX_CHUNK_RETRIES) {
                    try {
                        Thread.sleep(attempt * 350L)
                    } catch (_: InterruptedException) {
                        Thread.currentThread().interrupt()
                        throw httpErr
                    }
                }
            } catch (ioe: IOException) {
                lastError = ioe
                if (attempt < MAX_CHUNK_RETRIES) {
                    try {
                        Thread.sleep(attempt * 350L)
                    } catch (_: InterruptedException) {
                        Thread.currentThread().interrupt()
                        throw ioe
                    }
                }
            }
        }
        throw lastError ?: IOException("Failed to open YouTube stream chunk at offset $currentPos")
    }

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

    private fun closeUpstreamQuietly() {
        if (isUpstreamOpen) {
            runCatching { upstream.close() }
            isUpstreamOpen = false
        }
    }

    override fun getUri(): Uri? = originalSpec?.uri ?: upstream.uri

    override fun getResponseHeaders(): Map<String, List<String>> = upstream.responseHeaders

    override fun close() {
        closeUpstreamQuietly()
        originalSpec = null
        isChunkedMode = false
        chunkBytesRemaining = 0L
        totalLength = C.LENGTH_UNSET.toLong()
    }
}
