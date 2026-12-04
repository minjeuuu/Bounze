package com.example.orng.online

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import com.example.orng.lyrics.LyricsTranslator
import com.example.orng.lyrics.OnlineLyricsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Call
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.coroutineContext

data class OfflineDownloadItem(
    val id: String,
    val videoId: String,
    val title: String,
    val artist: String,
    val localPath: String,
    val coverLocalPath: String?,
    val isVideo: Boolean,
    val sizeBytes: Long,
    val durationSec: Long,
    val downloadedAt: Long,
    val qualityLabel: String = if (isVideo) "HD MP4" else "M4A HQ",
    val codec: String = if (isVideo) "MP4" else "M4A",
    val album: String = "Offline Downloads",
    val genre: String = "",
    val releaseYear: String = "",
    val lrcLocalPath: String? = null,
    val translationLrcLocalPath: String? = null,
    val hasSyncedLyrics: Boolean = false
)

data class DownloadTaskProgress(
    val videoId: String,
    val title: String,
    val isVideo: Boolean,
    val progress: Float, // 0f..1f, -1f = indeterminate
    val status: String,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = -1L,
    val speedKbps: Int = 0,
    val etaSeconds: Int = -1
)

data class OfflineVaultStats(
    val totalFiles: Int = 0,
    val audioCount: Int = 0,
    val videoCount: Int = 0,
    val syncedLyricsCount: Int = 0,
    val totalSizeBytes: Long = 0L,
    val availableStorageBytes: Long = 0L
)

/**
 * High-Speed Native Offline Media Downloader for BOUNZE!:
 * - Resolves official square 1000x1000+ album artwork & studio metadata (title, artist, album,
 *   genre, release year) via `YouTubeOfficialMetadataResolver`.
 * - Routes Audio downloads to Official Audio / Topic and Video downloads to Official Music Video
 *   via `YouTubeStreamVersionRouter`.
 * - Downloads adaptive HD Video + HQ Audio **concurrently** in parallel coroutines, then natively
 *   muxes them into a single MP4 via Android `MediaExtractor` + `MediaMuxer` with orientation
 *   preservation and strictly monotonic PTS normalization.
 * - Uses anti-throttle 512 KB chunked slices for `googlevideo.com` (with automatic `?range=` to
 *   HTTP `Range:` header fallback) and 1 MB chunks for other CDNs, plus automatic URL refresh on
 *   HTTP 403/410 CDN expiration.
 * - Fetches & saves complete synced `.lrc` lyrics + translations in the user's active target
 *   language (`LyricsTranslator.activeTargetLanguageCode`).
 * - Verifies available disk space (`StatFs`), enforces bounded concurrency (`Semaphore`), and
 *   validates final file integrity (`MediaExtractor`) before atomically committing to storage.
 */
object OfflineMediaDownloader {

    private const val GOOGLE_VIDEO_CHUNK_BYTES = 512L * 1024L // 512 KB anti-throttle sweet spot
    private const val GENERIC_CDN_CHUNK_BYTES = 1024L * 1024L // 1 MB for non-GoogleVideo CDNs
    private const val MAX_CHUNK_RETRIES = 4
    private const val MUX_BUFFER_BYTES = 2 * 1024 * 1024 // 2 MB sample buffer for 1080p keyframes
    private const val PROGRESS_EMIT_INTERVAL_MS = 120L
    private const val MIN_FREE_SPACE_BYTES = 48L * 1024L * 1024L // 48 MB safety floor
    private const val MIN_VALID_MEDIA_BYTES = 4096L

    private val downloadSemaphore = Semaphore(3)
    private val muxSemaphore = Semaphore(1)

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .protocols(listOf(Protocol.HTTP_1_1, Protocol.HTTP_2))
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .pingInterval(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .connectionPool(ConnectionPool(12, 5, TimeUnit.MINUTES))
            .build()
    }

    private val _activeTasks = MutableStateFlow(emptyMap<String, DownloadTaskProgress>())
    val activeTasks = _activeTasks.asStateFlow()

    private val _downloads = MutableStateFlow(emptyList<OfflineDownloadItem>())
    val downloads = _downloads.asStateFlow()

    private val activeCalls = ConcurrentHashMap<String, Call>()
    private val cancelledKeys = ConcurrentHashMap.newKeySet<String>()

    fun taskKeyFor(videoId: String, isVideo: Boolean): String =
        "${if (isVideo) "v" else "a"}_$videoId"

    fun activeTaskFor(videoId: String, isVideo: Boolean): DownloadTaskProgress? =
        _activeTasks.value[taskKeyFor(videoId, isVideo)]

    fun isDownloaded(context: Context, videoId: String, isVideo: Boolean): Boolean =
        if (isVideo) getLocalVideoFile(context, videoId) != null else getLocalAudioFile(context, videoId) != null

    fun cancelDownload(videoId: String, isVideo: Boolean) {
        val key = taskKeyFor(videoId, isVideo)
        cancelledKeys.add(key)
        activeCalls.entries
            .filter { it.key == key || it.key.startsWith("${key}_") }
            .forEach { entry ->
                activeCalls.remove(entry.key)?.cancel()
            }
        _activeTasks.value = _activeTasks.value - key
    }

    fun cancelAllDownloads() {
        _activeTasks.value.keys.forEach { cancelledKeys.add(it) }
        activeCalls.values.forEach { runCatching { it.cancel() } }
        activeCalls.clear()
        _activeTasks.value = emptyMap()
    }

    fun readOfflineLyrics(context: Context, videoId: String): Pair<String, String> {
        val dir = File(File(context.filesDir, "bounze_downloads"), "audio")
        val lrcFile = File(dir, "$videoId.lrc")
        val trFile = File(dir, "$videoId.tr.lrc")
        val lrc = runCatching { if (lrcFile.exists()) lrcFile.readText() else "" }.getOrDefault("")
        val tr = runCatching { if (trFile.exists()) trFile.readText() else "" }.getOrDefault("")
        return lrc to tr
    }

    fun refreshDownloads(context: Context) {
        val root = File(context.filesDir, "bounze_downloads")
        if (!root.exists()) {
            _downloads.value = emptyList()
            return
        }
        val list = mutableListOf<OfflineDownloadItem>()
        val coverDir = File(root, "covers")

        listOf("audio" to false, "video" to true).forEach { (sub, isVid) ->
            val dir = File(root, sub)
            dir.listFiles()
                ?.filter {
                    it.isFile &&
                        it.length() > MIN_VALID_MEDIA_BYTES &&
                        !it.name.endsWith(".meta") &&
                        !it.name.endsWith(".meta.json") &&
                        !it.name.endsWith(".lrc") &&
                        !it.name.endsWith(".part") &&
                        !it.name.endsWith(".tmp")
                }
                ?.forEach { mediaFile ->
                    val meta = readMetadata(dir, mediaFile.nameWithoutExtension, isVid)
                    val coverFile = File(coverDir, "${meta.videoId}.jpg")
                    val lrcFile = File(dir, "${meta.videoId}.lrc")
                    val trLrcFile = File(dir, "${meta.videoId}.tr.lrc")
                    list.add(
                        OfflineDownloadItem(
                            id = "${if (isVid) "vid" else "aud"}_${meta.videoId}",
                            videoId = meta.videoId,
                            title = meta.title,
                            artist = meta.artist,
                            localPath = mediaFile.absolutePath,
                            coverLocalPath = if (coverFile.exists()) Uri.fromFile(coverFile).toString() else null,
                            isVideo = isVid,
                            sizeBytes = mediaFile.length(),
                            durationSec = meta.durationSec,
                            downloadedAt = mediaFile.lastModified(),
                            qualityLabel = meta.qualityLabel,
                            codec = mediaFile.extension.uppercase(Locale.US).ifBlank { if (isVid) "MP4" else "M4A" },
                            album = meta.album,
                            genre = meta.genre,
                            releaseYear = meta.releaseYear,
                            lrcLocalPath = if (lrcFile.exists()) lrcFile.absolutePath else null,
                            translationLrcLocalPath = if (trLrcFile.exists()) trLrcFile.absolutePath else null,
                            hasSyncedLyrics = lrcFile.exists() && lrcFile.length() > 16L
                        )
                    )
                }
        }
        _downloads.value = list.sortedByDescending { it.downloadedAt }
    }

    fun getLocalVideoFile(context: Context, videoId: String): File? {
        val dir = File(File(context.filesDir, "bounze_downloads"), "video")
        val mp4 = File(dir, "$videoId.mp4")
        if (mp4.exists() && mp4.length() > MIN_VALID_MEDIA_BYTES) return mp4
        val webm = File(dir, "$videoId.webm")
        return if (webm.exists() && webm.length() > MIN_VALID_MEDIA_BYTES) webm else null
    }

    fun getLocalAudioFile(context: Context, videoId: String): File? {
        val dir = File(File(context.filesDir, "bounze_downloads"), "audio")
        for (ext in listOf("m4a", "mp3", "webm", "opus", "ogg")) {
            val f = File(dir, "$videoId.$ext")
            if (f.exists() && f.length() > MIN_VALID_MEDIA_BYTES) return f
        }
        return null
    }
        val webm = File(dir, "$videoId.webm")
        if (webm.exists() && webm.length() > MIN_VALID_MEDIA_BYTES) return webm
        val mp3 = File(dir, "$videoId.mp3")
        return if (mp3.exists() && mp3.length() > MIN_VALID_MEDIA_BYTES) mp3 else null
    }

    fun getTotalVaultSizeBytes(context: Context): Long {
        val root = File(context.filesDir, "bounze_downloads")
        if (!root.exists()) return 0L
        return root.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun getAvailableStorageBytes(context: Context): Long = runCatching {
        val stat = StatFs(context.filesDir.absolutePath)
        stat.availableBlocksLong * stat.blockSizeLong
    }.getOrDefault(Long.MAX_VALUE)

    fun getVaultStats(context: Context): OfflineVaultStats {
        val items = _downloads.value
        return OfflineVaultStats(
            totalFiles = items.size,
            audioCount = items.count { !it.isVideo },
            videoCount = items.count { it.isVideo },
            syncedLyricsCount = items.count { it.hasSyncedLyrics },
            totalSizeBytes = getTotalVaultSizeBytes(context),
            availableStorageBytes = getAvailableStorageBytes(context)
        )
    }

    fun formatBytes(bytes: Long): String = when {
        bytes >= 1024L * 1024L * 1024L -> String.format(Locale.US, "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
        bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        bytes >= 1024L -> String.format(Locale.US, "%d KB", bytes / 1024L)
        else -> "$bytes B"
    }

    fun cleanupStalePartFiles(context: Context) {
        val root = File(context.filesDir, "bounze_downloads")
        if (!root.exists()) return
        val cutoffMs = System.currentTimeMillis() - (2L * 60L * 60L * 1000L) // 2 hours
        root.walkTopDown()
            .filter { it.isFile && (it.name.endsWith(".part") || it.name.endsWith(".tmp")) && it.lastModified() < cutoffMs }
            .forEach { runCatching { it.delete() } }
    }

    /**
     * Scans the offline vault and removes any corrupted or zero-byte media files.
     */
    suspend fun pruneCorruptedDownloads(context: Context): Int = withContext(Dispatchers.IO) {
        refreshDownloads(context)
        var removed = 0
        _downloads.value.forEach { item ->
            val file = File(item.localPath)
            if (!verifyMediaIntegrity(file, expectVideo = item.isVideo)) {
                deleteDownload(context, item)
                removed++
            }
        }
        removed
    }

    fun deleteDownload(context: Context, item: OfflineDownloadItem) {
        runCatching {
            val f = File(item.localPath)
            val base = f.nameWithoutExtension
            f.delete()
            File(f.parentFile, "$base.meta").delete()
            File(f.parentFile, "$base.meta.json").delete()
            File(f.parentFile, "$base.lrc").delete()
            File(f.parentFile, "$base.tr.lrc").delete()
            val stillHasOther = if (item.isVideo) {
                getLocalAudioFile(context, item.videoId) != null
            } else {
                getLocalVideoFile(context, item.videoId) != null
            }
            if (!stillHasOther) {
                val coverFile = File(File(File(context.filesDir, "bounze_downloads"), "covers"), "${item.videoId}.jpg")
                if (coverFile.exists()) coverFile.delete()
            }
        }
        refreshDownloads(context)
    }

    fun clearAllDownloads(context: Context) {
        runCatching {
            activeCalls.values.forEach { it.cancel() }
            activeCalls.clear()
            cancelledKeys.clear()
            _activeTasks.value = emptyMap()
            File(context.filesDir, "bounze_downloads").deleteRecursively()
        }
        refreshDownloads(context)
    }

    /**
     * Downloads a batch of tracks/videos (e.g., an album or playlist) using bounded concurrency.
     */
    suspend fun downloadBatch(
        context: Context,
        items: List<YtMusicItem>,
        downloadVideo: Boolean = false,
        preferredMaxHeight: Int = 1080
    ): List<Result<OfflineDownloadItem>> = coroutineScope {
        items.map { item ->
            async(Dispatchers.IO) {
                if (isDownloaded(context, item.videoId, downloadVideo)) {
                    val existing = _downloads.value.firstOrNull {
                        it.videoId == item.videoId && it.isVideo == downloadVideo
                    }
                    if (existing != null) return@async Result.success(existing)
                }
                downloadMedia(
                    context = context,
                    item = item,
                    downloadVideo = downloadVideo,
                    preferredMaxHeight = preferredMaxHeight
                )
            }
        }.awaitAll()
    }

    /**
     * Exports an already-downloaded offline item to the public Music/BOUNZE or Movies/BOUNZE folder
     * with full MediaStore metadata tags (Title, Artist, Album, Duration).
     */
    suspend fun exportToPublicMediaStore(
        context: Context,
        item: OfflineDownloadItem
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val src = File(item.localPath)
            if (!src.exists() || src.length() < MIN_VALID_MEDIA_BYTES) return@runCatching false
            val safeName = "${item.artist} - ${item.title}"
                .replace(Regex("[^A-Za-z0-9 ._\\-]"), "")
                .trim()
                .ifBlank { item.videoId }
                .take(80)
            val ext = src.extension.ifBlank { if (item.isVideo) "mp4" else "m4a" }
            val mime = when {
                item.isVideo && ext.equals("webm", ignoreCase = true) -> "video/webm"
                item.isVideo -> "video/mp4"
                ext.equals("webm", ignoreCase = true) -> "audio/webm"
                ext.equals("mp3", ignoreCase = true) -> "audio/mpeg"
                else -> "audio/mp4"
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val collection = if (item.isVideo) {
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                } else {
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                }
                val relPath = if (item.isVideo) {
                    "${Environment.DIRECTORY_MOVIES}/BOUNZE"
                } else {
                    "${Environment.DIRECTORY_MUSIC}/BOUNZE"
                }
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, "$safeName.$ext")
                    put(MediaStore.MediaColumns.MIME_TYPE, mime)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
                    put(MediaStore.MediaColumns.TITLE, item.title)
                    if (!item.isVideo) {
                        put(MediaStore.Audio.Media.ARTIST, item.artist)
                        put(MediaStore.Audio.Media.ALBUM, item.album.ifBlank { "BOUNZE! Offline" })
                        if (item.durationSec > 0L) {
                            put(MediaStore.Audio.Media.DURATION, item.durationSec * 1000L)
                        }
                    } else {
                        put(MediaStore.Video.Media.ARTIST, item.artist)
                        put(MediaStore.Video.Media.ALBUM, item.album.ifBlank { "BOUNZE! Videos" })
                        if (item.durationSec > 0L) {
                            put(MediaStore.Video.Media.DURATION, item.durationSec * 1000L)
                        }
                    }
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(collection, values) ?: return@runCatching false
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(src).use { inp -> inp.copyTo(out) }
                } ?: return@runCatching false
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                true
            } else {
                val baseDir = context.getExternalFilesDir(
                    if (item.isVideo) Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_MUSIC
                ) ?: return@runCatching false
                val outDir = File(baseDir, "BOUNZE").apply { mkdirs() }
                src.copyTo(File(outDir, "$safeName.$ext"), overwrite = true)
                item.lrcLocalPath?.let { lrcPath ->
                    val lrcSrc = File(lrcPath)
                    if (lrcSrc.exists()) {
                        lrcSrc.copyTo(File(outDir, "$safeName.lrc"), overwrite = true)
                    }
                }
                true
            }
        }.getOrDefault(false)
    }

    suspend fun downloadMedia(
        context: Context,
        item: YtMusicItem,
        downloadVideo: Boolean,
        preferredMaxHeight: Int = 1080
    ): Result<OfflineDownloadItem> = withContext(Dispatchers.IO) {
        val rawVideoId = item.videoId.trim().replace(Regex("[^A-Za-z0-9_\\-]"), "")
        if (rawVideoId.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Invalid track video ID"))
        }

        val taskKey = taskKeyFor(rawVideoId, downloadVideo)
        if (_activeTasks.value.containsKey(taskKey)) {
            return@withContext Result.failure(IllegalStateException("Already downloading ${item.title}"))
        }
        cancelledKeys.remove(taskKey)

        if (getAvailableStorageBytes(context) < MIN_FREE_SPACE_BYTES) {
            return@withContext Result.failure(IllegalStateException("Low storage space — free at least 48 MB to download"))
        }

        fun updateTask(
            progress: Float,
            status: String,
            downloadedBytes: Long = 0L,
            totalBytes: Long = -1L,
            speedKbps: Int = 0,
            etaSeconds: Int = -1
        ) {
            if (cancelledKeys.contains(taskKey)) return
            _activeTasks.value = _activeTasks.value + (
                taskKey to DownloadTaskProgress(
                    videoId = rawVideoId,
                    title = item.title,
                    isVideo = downloadVideo,
                    progress = progress,
                    status = status,
                    downloadedBytes = downloadedBytes,
                    totalBytes = totalBytes,
                    speedKbps = speedKbps,
                    etaSeconds = etaSeconds
                )
            )
        }

        updateTask(-1f, "Queued...")

        downloadSemaphore.withPermit {
            val root = File(context.filesDir, "bounze_downloads").apply { mkdirs() }
            val subDir = File(root, if (downloadVideo) "video" else "audio").apply { mkdirs() }
            val coverDir = File(root, "covers").apply { mkdirs() }
            val cleanupFiles = mutableListOf<File>()

            try {
                cleanupStalePartFiles(context)

                val (ytTitle, ytArtist) = YouTubeMusicService.cleanTrackMetadata(item.title, item.artist)
                updateTask(-1f, "Resolving official metadata & best version...")

                // 1. Resolve official studio metadata (title, artist, album, genre, year, high-res square art)
                val officialMeta = withTimeoutOrNull(3_500L) {
                    YouTubeOfficialMetadataResolver.resolve(
                        videoId = rawVideoId,
                        rawTitle = ytTitle,
                        rawChannel = ytArtist,
                        fallbackThumbnailUrl = item.thumbnailUrl
                    )
                }
                val finalTitle = officialMeta?.title?.takeIf { it.isNotBlank() } ?: ytTitle
                val finalArtist = officialMeta?.artist?.takeIf { it.isNotBlank() } ?: ytArtist
                val finalAlbum = officialMeta?.album?.takeIf { it.isNotBlank() } ?: item.album.ifBlank { "Offline Downloads" }
                val finalGenre = officialMeta?.genre?.takeIf { it.isNotBlank() }
                    ?: if (downloadVideo) "Music Video" else "Audio"
                val finalYear = officialMeta?.releaseYear.orEmpty()

                // 2. Route to the best Official Audio (Topic) or Official Music/Performance Video
                val routedItem = withTimeoutOrNull(4_000L) {
                    if (downloadVideo) {
                        YouTubeStreamVersionRouter.resolveBestOfficialVideoItem(item, officialMeta)
                    } else {
                        YouTubeStreamVersionRouter.resolveBestOfficialAudioItem(item, officialMeta)
                    }
                } ?: item
                val effectiveVideoId = routedItem.videoId.trim().replace(Regex("[^A-Za-z0-9_\\-]"), "").ifBlank { rawVideoId }

                // 3. Concurrently resolve streams AND fetch synced lyrics + translation for audio downloads
                val (resolvedPrimary, fetchedLyricsPair) = coroutineScope {
                    val streamDef = async(Dispatchers.IO) {
                        YouTubeMusicService.resolveStreams(effectiveVideoId, requireVideo = downloadVideo)
                            ?: YouTubeMusicService.resolveStreams(effectiveVideoId, forceRefresh = true, requireVideo = downloadVideo)
                            ?: if (effectiveVideoId != rawVideoId) {
                                YouTubeMusicService.resolveStreams(rawVideoId, forceRefresh = true, requireVideo = downloadVideo)
                            } else null
                    }
                    val lyricsDef = async(Dispatchers.IO) {
                        if (!downloadVideo) {
                            fetchAndTranslateOfflineLyrics(
                                title = finalTitle,
                                artist = finalArtist,
                                album = finalAlbum,
                                durationMs = item.durationSec.coerceAtLeast(180L) * 1000L
                            )
                        } else null
                    }
                    streamDef.await() to lyricsDef.await()
                }

                val resolved = resolvedPrimary
                    ?: return@withPermit Result.failure(IllegalStateException("Stream resolver busy — try again in a moment"))
                val activeUserAgent = resolved.userAgent.ifBlank { YouTubeMusicService.DEFAULT_PLAYBACK_UA }

                // 4. Download official square cover art with YouTube thumbnail fallback
                val coverUrl = officialMeta?.artworkUrl?.takeIf { it.isNotBlank() }
                    ?: resolved.thumbnailUrl.ifBlank { item.thumbnailUrl }
                val coverFile = File(coverDir, "$rawVideoId.jpg")
                if (coverUrl.isNotBlank()) {
                    runCatching {
                        val cReq = Request.Builder()
                            .url(coverUrl)
                            .header("User-Agent", activeUserAgent)
                            .build()
                        client.newCall(cReq).execute().use { cResp ->
                            if (cResp.isSuccessful) {
                                val tmpCover = File(coverDir, "$rawVideoId.jpg.tmp").also { cleanupFiles.add(it) }
                                cResp.body?.byteStream()?.use { inp ->
                                    FileOutputStream(tmpCover).use { out -> inp.copyTo(out) }
                                }
                                if (tmpCover.length() > 1024L) {
                                    moveAtomically(tmpCover, coverFile)
                                }
                            }
                        }
                    }
                }

                val ext = if (downloadVideo) "mp4" else "m4a"
                val outFile = File(subDir, "$rawVideoId.$ext")
                var resolvedQualityLabel = if (downloadVideo) "HD MP4" else "M4A HQ"

                if (downloadVideo) {
                    val variants = resolved.videoVariants
                    val bestAdaptiveMp4 = variants.firstOrNull {
                        !it.isMuxed &&
                            !it.audioUrl.isNullOrBlank() &&
                            it.height <= preferredMaxHeight &&
                            it.id.contains("mp4", ignoreCase = true)
                    }
                    val bestMuxed = variants.firstOrNull { it.isMuxed && !it.isHls && it.height <= preferredMaxHeight }
                        ?: variants.firstOrNull { it.isMuxed && !it.isHls }

                    var savedViaNativeMux = false

                    if (bestAdaptiveMp4 != null && !bestAdaptiveMp4.audioUrl.isNullOrBlank()) {
                        val tmpVid = File(subDir, "${rawVideoId}_vid.mp4.part").also { cleanupFiles.add(it) }
                        val tmpAud = File(subDir, "${rawVideoId}_aud.m4a.part").also { cleanupFiles.add(it) }
                        val tmpMux = File(subDir, "${rawVideoId}_mux.mp4.part").also { cleanupFiles.add(it) }

                        val vidBytes = AtomicLong(0L)
                        val audBytes = AtomicLong(0L)
                        val vidTotal = AtomicLong(-1L)
                        val audTotal = AtomicLong(-1L)
                        val parallelStartMs = System.currentTimeMillis()
                        val lastCombinedEmit = AtomicLong(0L)

                        fun emitCombined(force: Boolean = false) {
                            val now = System.currentTimeMillis()
                            if (!force && now - lastCombinedEmit.get() < PROGRESS_EMIT_INTERVAL_MS) return
                            lastCombinedEmit.set(now)
                            val done = vidBytes.get() + audBytes.get()
                            val vt = vidTotal.get()
                            val at = audTotal.get()
                            val total = if (vt > 0L && at > 0L) vt + at else -1L
                            val elapsedSec = ((now - parallelStartMs) / 1000.0).coerceAtLeast(0.2)
                            val speedKbps = ((done / 1024.0) / elapsedSec).toInt().coerceAtLeast(0)
                            val etaSec = if (total > done && speedKbps > 0) {
                                (((total - done) / 1024.0) / speedKbps).toInt().coerceAtLeast(1)
                            } else -1
                            if (total > 0L) {
                                val frac = (done.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                                val mapped = 0.04f + frac * 0.86f
                                updateTask(
                                    mapped,
                                    String.format(
                                        Locale.US,
                                        "HD %s · %.1f/%.1f MB (%d KB/s)",
                                        bestAdaptiveMp4.label,
                                        done / (1024f * 1024f),
                                        total / (1024f * 1024f),
                                        speedKbps
                                    ),
                                    done,
                                    total,
                                    speedKbps,
                                    etaSec
                                )
                            } else {
                                updateTask(
                                    -1f,
                                    String.format(Locale.US, "HD %s · %.1f MB (%d KB/s)", bestAdaptiveMp4.label, done / (1024f * 1024f), speedKbps),
                                    done,
                                    -1L,
                                    speedKbps,
                                    -1
                                )
                            }
                        }

                        // Download Video and Audio streams CONCURRENTLY for maximum speed
                        val (videoOk, audioOk) = coroutineScope {
                            val vDef = async(Dispatchers.IO) {
                                runCatching {
                                    downloadFileChunked(
                                        taskKey = "${taskKey}_v",
                                        parentCancelKey = taskKey,
                                        initialUrl = bestAdaptiveMp4.videoUrl,
                                        userAgent = bestAdaptiveMp4.userAgent,
                                        destFile = tmpVid,
                                        progressStart = 0f,
                                        progressEnd = 1f,
                                        phaseLabel = "HD ${bestAdaptiveMp4.label} video",
                                        onRefreshUrl = {
                                            YouTubeMusicService.resolveStreams(effectiveVideoId, forceRefresh = true, requireVideo = true)
                                                ?.videoVariants
                                                ?.firstOrNull { !it.isMuxed && it.height <= preferredMaxHeight && it.id.contains("mp4", true) }
                                                ?.videoUrl
                                        },
                                        onProgress = { _, _, done, total, _, _ ->
                                            vidBytes.set(done)
                                            if (total > 0L) vidTotal.set(total)
                                            emitCombined()
                                        }
                                    )
                                }.isSuccess
                            }
                            val aDef = async(Dispatchers.IO) {
                                runCatching {
                                    downloadFileChunked(
                                        taskKey = "${taskKey}_a",
                                        parentCancelKey = taskKey,
                                        initialUrl = bestAdaptiveMp4.audioUrl,
                                        userAgent = bestAdaptiveMp4.userAgent,
                                        destFile = tmpAud,
                                        progressStart = 0f,
                                        progressEnd = 1f,
                                        phaseLabel = "HQ audio track",
                                        onRefreshUrl = {
                                            YouTubeMusicService.resolveStreams(effectiveVideoId, forceRefresh = true)?.audioStreamUrl
                                        },
                                        onProgress = { _, _, done, total, _, _ ->
                                            audBytes.set(done)
                                            if (total > 0L) audTotal.set(total)
                                            emitCombined()
                                        }
                                    )
                                }.isSuccess
                            }
                            vDef.await() to aDef.await()
                        }

                        if (videoOk && audioOk) {
                            emitCombined(force = true)
                            updateTask(0.93f, "Muxing ${bestAdaptiveMp4.label} MP4...")
                            val muxedOk = muxSemaphore.withPermit {
                                runCatching {
                                    muxMp4AudioVideo(videoFile = tmpVid, audioFile = tmpAud, outFile = tmpMux)
                                }.getOrDefault(false)
                            }

                            if (muxedOk && verifyMediaIntegrity(tmpMux, expectVideo = true)) {
                                moveAtomically(tmpMux, outFile)
                                resolvedQualityLabel = bestAdaptiveMp4.label
                                savedViaNativeMux = true
                            }
                        }
                        tmpVid.delete()
                        tmpAud.delete()
                        if (!savedViaNativeMux) tmpMux.delete()
                    }

                    if (!savedViaNativeMux) {
                        val directUrl = bestMuxed?.videoUrl
                            ?: resolved.videoStreamUrl?.takeIf { !it.contains(".m3u8", ignoreCase = true) }
                            ?: resolved.audioStreamUrl
                        val ua = bestMuxed?.userAgent ?: activeUserAgent
                        if (directUrl.isNullOrBlank()) {
                            return@withPermit Result.failure(IllegalStateException("No downloadable progressive video stream available"))
                        }
                        val tmpFile = File(subDir, "$rawVideoId.$ext.part").also { cleanupFiles.add(it) }
                        downloadFileChunked(
                            taskKey = taskKey,
                            parentCancelKey = taskKey,
                            initialUrl = directUrl,
                            userAgent = ua,
                            destFile = tmpFile,
                            progressStart = 0.05f,
                            progressEnd = 0.98f,
                            phaseLabel = bestMuxed?.label ?: "HD video",
                            onRefreshUrl = {
                                val fresh = YouTubeMusicService.resolveStreams(effectiveVideoId, forceRefresh = true, requireVideo = true)
                                fresh?.videoVariants?.firstOrNull { it.isMuxed && !it.isHls }?.videoUrl
                                    ?: fresh?.videoStreamUrl
                                    ?: fresh?.audioStreamUrl
                            },
                            onProgress = ::updateTask
                        )
                        if (!verifyMediaIntegrity(tmpFile, expectVideo = false)) {
                            tmpFile.delete()
                            return@withPermit Result.failure(IllegalStateException("Downloaded video file failed integrity check"))
                        }
                        moveAtomically(tmpFile, outFile)
                        resolvedQualityLabel = bestMuxed?.label ?: "MP4"
                    }
                } else {
                    val audioUrl = resolved.audioStreamUrl?.takeIf { !it.contains(".m3u8", ignoreCase = true) }
                        ?: resolved.videoVariants.firstOrNull { it.isMuxed && !it.isHls && !it.videoUrl.contains(".m3u8", ignoreCase = true) }?.videoUrl
                        ?: resolved.videoStreamUrl?.takeIf { !it.contains(".m3u8", ignoreCase = true) }
                    if (audioUrl.isNullOrBlank()) {
                        return@withPermit Result.failure(IllegalStateException("No downloadable audio stream available"))
                    }
                    val tmpFile = File(subDir, "$rawVideoId.$ext.part").also { cleanupFiles.add(it) }
                    downloadFileChunked(
                        taskKey = taskKey,
                        parentCancelKey = taskKey,
                        initialUrl = audioUrl,
                        userAgent = activeUserAgent,
                        destFile = tmpFile,
                        progressStart = 0.05f,
                        progressEnd = 0.96f,
                        phaseLabel = "Official HQ audio",
                        onRefreshUrl = {
                            val fresh = YouTubeMusicService.resolveStreams(effectiveVideoId, forceRefresh = true)
                            fresh?.audioStreamUrl?.takeIf { !it.contains(".m3u8", ignoreCase = true) }
                                ?: fresh?.videoVariants?.firstOrNull { it.isMuxed && !it.isHls && !it.videoUrl.contains(".m3u8", ignoreCase = true) }?.videoUrl
                                ?: fresh?.videoStreamUrl?.takeIf { !it.contains(".m3u8", ignoreCase = true) }
                        },
                        onProgress = ::updateTask
                    )
                    if (!verifyMediaIntegrity(tmpFile, expectVideo = false)) {
                        tmpFile.delete()
                        return@withPermit Result.failure(IllegalStateException("Downloaded audio file failed integrity check"))
                    }
                    moveAtomically(tmpFile, outFile)
                    resolvedQualityLabel = "M4A 256K"
                }

                if (cancelledKeys.contains(taskKey)) {
                    outFile.delete()
                    throw CancellationException("Download cancelled")
                }

                // 5. Persist synced .lrc + translation sidecars for offline audio
                var savedLrcPath: String? = null
                var savedTrLrcPath: String? = null
                if (!downloadVideo && fetchedLyricsPair != null && fetchedLyricsPair.first.isNotBlank()) {
                    val lrcFile = File(subDir, "$rawVideoId.lrc")
                    runCatching {
                        lrcFile.writeText(fetchedLyricsPair.first)
                        savedLrcPath = lrcFile.absolutePath
                    }
                    if (fetchedLyricsPair.second.isNotBlank()) {
                        val trFile = File(subDir, "$rawVideoId.tr.lrc")
                        runCatching {
                            trFile.writeText(fetchedLyricsPair.second)
                            savedTrLrcPath = trFile.absolutePath
                        }
                    }
                }

                val dur = (resolved.durationSec.takeIf { it > 0L } ?: item.durationSec).coerceAtLeast(0L)
                writeMetadata(
                    dir = subDir,
                    baseName = rawVideoId,
                    meta = DownloadMetaRecord(
                        videoId = rawVideoId,
                        title = finalTitle,
                        artist = finalArtist,
                        album = finalAlbum,
                        genre = finalGenre,
                        releaseYear = finalYear,
                        durationSec = dur,
                        qualityLabel = resolvedQualityLabel
                    )
                )

                val savedItem = OfflineDownloadItem(
                    id = "${if (downloadVideo) "vid" else "aud"}_$rawVideoId",
                    videoId = rawVideoId,
                    title = finalTitle,
                    artist = finalArtist,
                    localPath = outFile.absolutePath,
                    coverLocalPath = if (coverFile.exists()) Uri.fromFile(coverFile).toString() else null,
                    isVideo = downloadVideo,
                    sizeBytes = outFile.length(),
                    durationSec = dur,
                    downloadedAt = System.currentTimeMillis(),
                    qualityLabel = resolvedQualityLabel,
                    codec = ext.uppercase(Locale.US),
                    album = finalAlbum,
                    genre = finalGenre,
                    releaseYear = finalYear,
                    lrcLocalPath = savedLrcPath,
                    translationLrcLocalPath = savedTrLrcPath,
                    hasSyncedLyrics = !savedLrcPath.isNullOrBlank()
                )

                _activeTasks.value = _activeTasks.value - taskKey
                activeCalls.remove(taskKey)
                cancelledKeys.remove(taskKey)
                refreshDownloads(context)
                Result.success(savedItem)
            } catch (e: Exception) {
                cleanupFiles.forEach { runCatching { if (it.exists()) it.delete() } }
                _activeTasks.value = _activeTasks.value - taskKey
                activeCalls.remove(taskKey)
                cancelledKeys.remove(taskKey)
                Result.failure(e)
            }
        }
    }

    private suspend fun fetchAndTranslateOfflineLyrics(
        title: String,
        artist: String,
        album: String,
        durationMs: Long
    ): Pair<String, String>? = withTimeoutOrNull(9_000L) {
        val fetched = OnlineLyricsRepository.fetchLyrics(
            title = title,
            artist = artist,
            album = album,
            durationMs = durationMs
        ) ?: return@withTimeoutOrNull null
        if (fetched.lrcText.isBlank()) return@withTimeoutOrNull null

        val targetLang = LyricsTranslator.activeTargetLanguageCode.ifBlank { "en" }
        val translated = fetched.translationText.takeIf { it.isNotBlank() && targetLang.equals("en", ignoreCase = true) }
            ?: runCatching { LyricsTranslator.translateLrc(fetched.lrcText, targetLang) }.getOrDefault("")
        fetched.lrcText to translated
    }

    private fun verifyMediaIntegrity(file: File, expectVideo: Boolean): Boolean {
        if (!file.exists() || file.length() < MIN_VALID_MEDIA_BYTES) return false
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(file.absolutePath)
            var hasAudio = false
            var hasVideo = false
            for (i in 0 until extractor.trackCount) {
                val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME).orEmpty().lowercase(Locale.US)
                if (mime.startsWith("audio/")) hasAudio = true
                if (mime.startsWith("video/")) hasVideo = true
            }
            if (expectVideo) hasAudio && hasVideo else hasAudio
        } catch (_: Throwable) {
            false
        } finally {
            runCatching { extractor.release() }
        }
    }

    private fun moveAtomically(src: File, dst: File) {
        if (dst.exists()) dst.delete()
        if (!src.renameTo(dst)) {
            src.copyTo(dst, overwrite = true)
            src.delete()
        }
    }

    private suspend fun downloadFileChunked(
        taskKey: String,
        parentCancelKey: String,
        initialUrl: String,
        userAgent: String,
        destFile: File,
        progressStart: Float,
        progressEnd: Float,
        phaseLabel: String,
        onRefreshUrl: suspend () -> String?,
        onProgress: (Float, String, Long, Long, Int, Int) -> Unit
    ) {
        coroutineContext.ensureActive()
        if (cancelledKeys.contains(parentCancelKey)) throw CancellationException("Download cancelled")

        var activeUrl = initialUrl
        val resolvedUa = StreamUserAgentRegistry.resolveForUrl(activeUrl, userAgent)
        val isGoogleVideo = activeUrl.contains("googlevideo.com/videoplayback", ignoreCase = true)
        val chunkSize = if (isGoogleVideo) GOOGLE_VIDEO_CHUNK_BYTES else GENERIC_CDN_CHUNK_BYTES
        var useQueryRange = isGoogleVideo && !activeUrl.contains("range=", ignoreCase = true)

        var totalLength = probeContentLength(taskKey, activeUrl, resolvedUa)
        if (totalLength == -403L) {
            val refreshed = onRefreshUrl()
            if (!refreshed.isNullOrBlank()) {
                activeUrl = refreshed
                totalLength = probeContentLength(taskKey, activeUrl, StreamUserAgentRegistry.resolveForUrl(activeUrl, resolvedUa))
            }
        }

        val startedAt = System.currentTimeMillis()
        var lastEmitMs = 0L

        fun emitProgress(copied: Long, total: Long, force: Boolean = false) {
            val now = System.currentTimeMillis()
            if (!force && now - lastEmitMs < PROGRESS_EMIT_INTERVAL_MS) return
            lastEmitMs = now
            val elapsedSec = ((now - startedAt) / 1000.0).coerceAtLeast(0.2)
            val speedKbps = ((copied / 1024.0) / elapsedSec).toInt().coerceAtLeast(0)
            val etaSec = if (total > copied && speedKbps > 0) {
                (((total - copied) / 1024.0) / speedKbps).toInt().coerceAtLeast(1)
            } else -1

            if (total > 0L) {
                val rawFrac = (copied.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                val mapped = progressStart + rawFrac * (progressEnd - progressStart)
                val mbDone = copied / (1024f * 1024f)
                val mbTotal = total / (1024f * 1024f)
                onProgress(
                    mapped,
                    String.format(Locale.US, "%s · %.1f/%.1f MB (%d KB/s)", phaseLabel, mbDone, mbTotal, speedKbps),
                    copied,
                    total,
                    speedKbps,
                    etaSec
                )
            } else {
                val mbDone = copied / (1024f * 1024f)
                onProgress(
                    -1f,
                    String.format(Locale.US, "%s · %.1f MB (%d KB/s)", phaseLabel, mbDone, speedKbps),
                    copied,
                    -1L,
                    speedKbps,
                    -1
                )
            }
        }

        if (totalLength <= 0L) {
            if (destFile.exists()) destFile.delete()
            val req = Request.Builder()
                .url(activeUrl)
                .header("User-Agent", resolvedUa)
                .header("Accept", "*/*")
                .header("Accept-Encoding", "identity")
                .get()
                .build()
            val call = client.newCall(req)
            activeCalls[taskKey] = call
            call.execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code} downloading $phaseLabel")
                val body = resp.body ?: throw IllegalStateException("Empty stream body")
                val knownLen = body.contentLength()
                var copied = 0L
                val buf = ByteArray(32 * 1024)
                body.byteStream().use { input ->
                    FileOutputStream(destFile).use { output ->
                        var read: Int
                        while (input.read(buf).also { read = it } != -1) {
                            coroutineContext.ensureActive()
                            if (cancelledKeys.contains(parentCancelKey)) throw CancellationException("Download cancelled")
                            output.write(buf, 0, read)
                            copied += read
                            emitProgress(copied, knownLen)
                        }
                    }
                }
                emitProgress(copied, knownLen, force = true)
            }
            return
        }

        var offset = if (destFile.exists() && destFile.length() in 1L until totalLength) {
            destFile.length()
        } else {
            if (destFile.exists()) destFile.delete()
            0L
        }

        val buf = ByteArray(32 * 1024)
        var chunkIdx = 0
        FileOutputStream(destFile, offset > 0L).use { output ->
            while (offset < totalLength) {
                coroutineContext.ensureActive()
                if (cancelledKeys.contains(parentCancelKey)) throw CancellationException("Download cancelled")
                val endByte = minOf(offset + chunkSize - 1L, totalLength - 1L)
                var chunkSaved = false
                var lastErr: Exception? = null

                for (attempt in 1..MAX_CHUNK_RETRIES) {
                    try {
                        val reqBuilder = if (useQueryRange) {
                            val sep = if (activeUrl.contains("?")) "&" else "?"
                            Request.Builder()
                                .url("$activeUrl${sep}range=$offset-$endByte&rn=$chunkIdx")
                        } else {
                            Request.Builder()
                                .url(activeUrl)
                                .header("Range", "bytes=$offset-$endByte")
                        }
                        val req = reqBuilder
                            .header("User-Agent", StreamUserAgentRegistry.resolveForUrl(activeUrl, resolvedUa))
                            .header("Accept", "*/*")
                            .header("Accept-Encoding", "identity")
                            .get()
                            .build()

                        val call = client.newCall(req)
                        activeCalls[taskKey] = call
                        call.execute().use { resp ->
                            if (resp.code == 400 && useQueryRange) {
                                useQueryRange = false
                                throw IllegalStateException("Switching to HTTP Range header")
                            }
                            if (resp.code == 403 || resp.code == 410) {
                                if (useQueryRange && attempt == 1) {
                                    useQueryRange = false
                                } else {
                                    val refreshed = onRefreshUrl()
                                    if (!refreshed.isNullOrBlank()) {
                                        activeUrl = refreshed
                                    }
                                }
                                throw IllegalStateException("HTTP ${resp.code} expired stream URL")
                            }
                            if (resp.code != 200 && resp.code != 206) {
                                throw IllegalStateException("HTTP ${resp.code} on chunk $offset-$endByte")
                            }
                            // If server ignored HTTP Range header and sent 200 OK from byte 0 while we
                            // already wrote partial bytes, truncate & rewind so we never corrupt the container!
                            if (!useQueryRange && resp.code == 200 && offset > 0L) {
                                output.flush()
                                output.channel.truncate(0L)
                                output.channel.position(0L)
                                offset = 0L
                            }
                            val body = resp.body ?: throw IllegalStateException("Empty chunk body")
                            body.byteStream().use { input ->
                                var read: Int
                                while (input.read(buf).also { read = it } != -1) {
                                    coroutineContext.ensureActive()
                                    if (cancelledKeys.contains(parentCancelKey)) throw CancellationException("Download cancelled")
                                    output.write(buf, 0, read)
                                    offset += read
                                    emitProgress(offset, totalLength)
                                    if (!useQueryRange && resp.code == 200 && offset >= totalLength) break
                                }
                            }
                            if (!useQueryRange && resp.code == 200) {
                                offset = totalLength
                            }
                        }
                        chunkIdx++
                        chunkSaved = true
                        break
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (e: Exception) {
                        lastErr = e
                        if (attempt < MAX_CHUNK_RETRIES) {
                            delay(attempt * 550L)
                        }
                    }
                }
                if (!chunkSaved) {
                    throw lastErr ?: IllegalStateException("Failed downloading chunk at $offset")
                }
            }
            emitProgress(totalLength, totalLength, force = true)
        }
    }

    private fun probeContentLength(taskKey: String, url: String, userAgent: String): Long = runCatching {
        // Fast path: extract exact byte length from GoogleVideo `clen=` query parameter if present
        val clen = runCatching { Uri.parse(url).getQueryParameter("clen")?.toLongOrNull() }.getOrNull()
        if (clen != null && clen > 0L) return@runCatching clen

        val req = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .header("Range", "bytes=0-1")
            .header("Accept-Encoding", "identity")
            .get()
            .build()
        val call = client.newCall(req)
        activeCalls[taskKey] = call
        call.execute().use { resp ->
            if (resp.code == 403 || resp.code == 410) return@runCatching -403L
            val contentRange = resp.header("Content-Range")
            if (!contentRange.isNullOrBlank() && contentRange.contains("/")) {
                contentRange.substringAfter("/").trim().toLongOrNull() ?: -1L
            } else if (resp.code == 200) {
                resp.body?.contentLength() ?: -1L
            } else {
                -1L
            }
        }
    }.getOrDefault(-1L)

    /**
     * Natively muxes adaptive MP4 video + M4A audio into a single offline MP4 with:
     * - Rotation / orientation hint preservation (`MediaFormat.KEY_ROTATION`).
     * - Strictly monotonic PTS normalization (prevents MediaMuxer IllegalStateException on B-frames).
     */
    private fun muxMp4AudioVideo(videoFile: File, audioFile: File, outFile: File): Boolean {
        val videoExtractor = MediaExtractor()
        val audioExtractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        var started = false
        return try {
            videoExtractor.setDataSource(videoFile.absolutePath)
            audioExtractor.setDataSource(audioFile.absolutePath)

            var videoTrackIdx = -1
            var videoFormat: MediaFormat? = null
            for (i in 0 until videoExtractor.trackCount) {
                val fmt = videoExtractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty().lowercase(Locale.US)
                if (mime == "video/avc" || mime == "video/hevc" || mime == "video/mp4v-es") {
                    videoTrackIdx = i
                    videoFormat = fmt
                    break
                }
            }

            var audioTrackIdx = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until audioExtractor.trackCount) {
                val fmt = audioExtractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty().lowercase(Locale.US)
                if (mime == "audio/mp4a-latm" || mime == "audio/mpeg") {
                    audioTrackIdx = i
                    audioFormat = fmt
                    break
                }
            }

            if (videoTrackIdx < 0 || videoFormat == null || audioTrackIdx < 0 || audioFormat == null) {
                return false
            }

            videoExtractor.selectTrack(videoTrackIdx)
            audioExtractor.selectTrack(audioTrackIdx)

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            if (videoFormat.containsKey(MediaFormat.KEY_ROTATION)) {
                runCatching { muxer.setOrientationHint(videoFormat.getInteger(MediaFormat.KEY_ROTATION)) }
            }
            val muxVideoTrack = muxer.addTrack(videoFormat)
            val muxAudioTrack = muxer.addTrack(audioFormat)
            muxer.start()
            started = true

            val buffer = ByteBuffer.allocate(MUX_BUFFER_BYTES)
            val bufferInfo = MediaCodec.BufferInfo()

            fun copyTrackNormalized(extractor: MediaExtractor, targetTrack: Int) {
                var basePts = -1L
                var lastWrittenPts = -1L
                while (true) {
                    buffer.clear()
                    val sampleSize = extractor.readSampleData(buffer, 0)
                    if (sampleSize < 0) break
                    val pts = extractor.sampleTime
                    if (pts < 0L) {
                        extractor.advance()
                        continue
                    }
                    if (basePts < 0L) basePts = pts
                    var normalizedPts = (pts - basePts).coerceAtLeast(0L)
                    if (lastWrittenPts >= 0L && normalizedPts <= lastWrittenPts) {
                        normalizedPts = lastWrittenPts + 1L
                    }
                    lastWrittenPts = normalizedPts

                    val flags = extractor.sampleFlags
                    bufferInfo.offset = 0
                    bufferInfo.size = sampleSize
                    bufferInfo.presentationTimeUs = normalizedPts
                    bufferInfo.flags = if ((flags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                        MediaCodec.BUFFER_FLAG_KEY_FRAME
                    } else {
                        0
                    }
                    muxer.writeSampleData(targetTrack, buffer, bufferInfo)
                    extractor.advance()
                }
            }

            copyTrackNormalized(videoExtractor, muxVideoTrack)
            copyTrackNormalized(audioExtractor, muxAudioTrack)
            true
        } catch (_: Throwable) {
            false
        } finally {
            runCatching { videoExtractor.release() }
            runCatching { audioExtractor.release() }
            runCatching {
                if (started) muxer?.stop()
            }
            runCatching { muxer?.release() }
        }
    }

    private data class DownloadMetaRecord(
        val videoId: String,
        val title: String,
        val artist: String,
        val album: String = "Offline Downloads",
        val genre: String = "",
        val releaseYear: String = "",
        val durationSec: Long,
        val qualityLabel: String
    )

    private fun writeMetadata(dir: File, baseName: String, meta: DownloadMetaRecord) {
        val json = JSONObject().apply {
            put("videoId", meta.videoId)
            put("title", meta.title)
            put("artist", meta.artist)
            put("album", meta.album)
            put("genre", meta.genre)
            put("releaseYear", meta.releaseYear)
            put("durationSec", meta.durationSec)
            put("qualityLabel", meta.qualityLabel)
        }
        File(dir, "$baseName.meta.json").writeText(json.toString())
        File(dir, "$baseName.meta").writeText(
            listOf(meta.videoId, meta.title, meta.artist, meta.durationSec.toString()).joinToString("\n")
        )
    }

    private fun readMetadata(dir: File, baseName: String, isVideo: Boolean): DownloadMetaRecord {
        val jsonFile = File(dir, "$baseName.meta.json")
        if (jsonFile.exists()) {
            val parsed = runCatching {
                val o = JSONObject(jsonFile.readText())
                DownloadMetaRecord(
                    videoId = o.optString("videoId").ifBlank { baseName },
                    title = o.optString("title").ifBlank { baseName },
                    artist = o.optString("artist").ifBlank { "Offline Bounze" },
                    album = o.optString("album").ifBlank { "Offline Downloads" },
                    genre = o.optString("genre"),
                    releaseYear = o.optString("releaseYear"),
                    durationSec = o.optLong("durationSec", 180L).coerceAtLeast(1L),
                    qualityLabel = o.optString("qualityLabel").ifBlank { if (isVideo) "HD MP4" else "M4A HQ" }
                )
            }.getOrNull()
            if (parsed != null) return parsed
        }
        val legacyFile = File(dir, "$baseName.meta")
        val lines = runCatching { if (legacyFile.exists()) legacyFile.readLines() else emptyList() }.getOrDefault(emptyList())
        return DownloadMetaRecord(
            videoId = lines.getOrNull(0)?.ifBlank { baseName } ?: baseName,
            title = lines.getOrNull(1)?.ifBlank { baseName } ?: baseName,
            artist = lines.getOrNull(2)?.ifBlank { "Offline Bounze" } ?: "Offline Bounze",
            album = "Offline Downloads",
            durationSec = lines.getOrNull(3)?.toLongOrNull() ?: 180L,
            qualityLabel = if (isVideo) "HD MP4" else "M4A HQ"
        )
    }
}
