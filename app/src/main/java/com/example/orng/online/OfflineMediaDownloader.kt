package com.example.orng.online

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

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
    val downloadedAt: Long
)

data class DownloadTaskProgress(
    val videoId: String,
    val title: String,
    val isVideo: Boolean,
    val progress: Float, // 0f..1f, -1f = indeterminate
    val status: String
)

/**
 * Real offline media downloader for online YouTube Music audio & ad-free music videos.
 * Streams resolved direct media files into app-private storage (`downloads/audio` & `downloads/video`)
 * and caches cover art locally so downloaded songs and videos play 100% offline with zero ads.
 */
object OfflineMediaDownloader {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val _activeTasks = MutableStateFlow<Map<String, DownloadTaskProgress>>(emptyMap())
    val activeTasks: StateFlow<Map<String, DownloadTaskProgress>> = _activeTasks.asStateFlow()

    private val _downloads = MutableStateFlow<List<OfflineDownloadItem>>(emptyList())
    val downloads: StateFlow<List<OfflineDownloadItem>> = _downloads.asStateFlow()

    fun refreshDownloads(context: Context) {
        val root = File(context.filesDir, "bounze_downloads")
        if (!root.exists()) {
            _downloads.value = emptyList()
            return
        }
        val list = mutableListOf<OfflineDownloadItem>()
        listOf("audio" to false, "video" to true).forEach { (sub, isVid) ->
            val dir = File(root, sub)
            dir.listFiles()?.filter { it.isFile && it.length() > 1024L && !it.name.endsWith(".meta") }?.forEach { mediaFile ->
                val metaFile = File(dir, "${mediaFile.nameWithoutExtension}.meta")
                val metaLines = runCatching { if (metaFile.exists()) metaFile.readLines() else emptyList() }.getOrDefault(emptyList())
                val videoId = metaLines.getOrNull(0)?.ifBlank { mediaFile.nameWithoutExtension } ?: mediaFile.nameWithoutExtension
                val title = metaLines.getOrNull(1)?.ifBlank { mediaFile.nameWithoutExtension } ?: mediaFile.nameWithoutExtension
                val artist = metaLines.getOrNull(2)?.ifBlank { "Offline Bounze" } ?: "Offline Bounze"
                val dur = metaLines.getOrNull(3)?.toLongOrNull() ?: 180L
                val coverFile = File(File(root, "covers"), "$videoId.jpg")
                list.add(
                    OfflineDownloadItem(
                        id = "${if (isVid) "vid" else "aud"}_$videoId",
                        videoId = videoId,
                        title = title,
                        artist = artist,
                        localPath = mediaFile.absolutePath,
                        coverLocalPath = if (coverFile.exists()) Uri.fromFile(coverFile).toString() else null,
                        isVideo = isVid,
                        sizeBytes = mediaFile.length(),
                        durationSec = dur,
                        downloadedAt = mediaFile.lastModified()
                    )
                )
            }
        }
        _downloads.value = list.sortedByDescending { it.downloadedAt }
    }

    fun getLocalVideoFile(context: Context, videoId: String): File? {
        val dir = File(File(context.filesDir, "bounze_downloads"), "video")
        val f = File(dir, "$videoId.mp4")
        return if (f.exists() && f.length() > 2048L) f else null
    }

    fun deleteDownload(context: Context, item: OfflineDownloadItem) {
        runCatching {
            val f = File(item.localPath)
            val meta = File(f.parentFile, "${f.nameWithoutExtension}.meta")
            f.delete()
            meta.delete()
        }
        refreshDownloads(context)
    }

    suspend fun downloadMedia(
        context: Context,
        item: YtMusicItem,
        downloadVideo: Boolean
    ): Result<OfflineDownloadItem> = withContext(Dispatchers.IO) {
        val taskKey = "${if (downloadVideo) "v" else "a"}_${item.videoId}"
        fun updateTask(progress: Float, status: String) {
            _activeTasks.value = _activeTasks.value + (taskKey to DownloadTaskProgress(item.videoId, item.title, downloadVideo, progress, status))
        }
        try {
            updateTask(-1f, "Resolving direct stream...")
            val resolved = YouTubeMusicService.resolveStreams(item.videoId)
            val targetUrl = if (downloadVideo) {
                resolved?.videoStreamUrl ?: resolved?.audioStreamUrl
            } else {
                resolved?.audioStreamUrl ?: resolved?.videoStreamUrl
            }
            if (targetUrl.isNullOrBlank()) {
                _activeTasks.value = _activeTasks.value - taskKey
                return@withContext Result.failure(IllegalStateException("Stream resolver busy — try again in a moment"))
            }

            val root = File(context.filesDir, "bounze_downloads").apply { mkdirs() }
            val subDir = File(root, if (downloadVideo) "video" else "audio").apply { mkdirs() }
            val coverDir = File(root, "covers").apply { mkdirs() }

            // Cache cover art locally for offline display
            val coverUrl = item.thumbnailUrl.ifBlank { resolved?.thumbnailUrl.orEmpty() }
            val coverFile = File(coverDir, "${item.videoId}.jpg")
            if (coverUrl.isNotBlank() && !coverFile.exists()) {
                runCatching {
                    val cReq = Request.Builder().url(coverUrl).header("User-Agent", "Mozilla/5.0").build()
                    client.newCall(cReq).execute().use { cResp ->
                        if (cResp.isSuccessful) {
                            cResp.body?.byteStream()?.use { inp ->
                                FileOutputStream(coverFile).use { out -> inp.copyTo(out) }
                            }
                        }
                    }
                }
            }

            val ext = if (downloadVideo) "mp4" else "m4a"
            val outFile = File(subDir, "${item.videoId}.$ext")
            val tmpFile = File(subDir, "${item.videoId}.$ext.part")

            updateTask(0.05f, if (downloadVideo) "Downloading offline video..." else "Downloading offline audio...")
            val req = Request.Builder()
                .url(targetUrl)
                .header("User-Agent", "Mozilla/5.0 (Android 14; Mobile) Bounze/2.0")
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("HTTP ${resp.code} while downloading stream")
                }
                val body = resp.body ?: throw IllegalStateException("Empty stream body")
                val totalBytes = body.contentLength()
                body.byteStream().use { input ->
                    FileOutputStream(tmpFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var copied = 0L
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            output.write(buffer, 0, read)
                            copied += read
                            if (totalBytes > 0L) {
                                val pct = (copied.toFloat() / totalBytes.toFloat()).coerceIn(0.05f, 0.99f)
                                updateTask(pct, "${(pct * 100).toInt()}% · ${copied / 1024} KB")
                            } else {
                                updateTask(-1f, "${copied / 1024} KB saved...")
                            }
                        }
                    }
                }
            }

            if (outFile.exists()) outFile.delete()
            tmpFile.renameTo(outFile)

            val dur = (resolved?.durationSec?.takeIf { it > 0 } ?: item.durationSec).coerceAtLeast(180L)
            File(subDir, "${item.videoId}.meta").writeText(
                listOf(item.videoId, item.title, item.artist, dur.toString()).joinToString("\n")
            )

            val savedItem = OfflineDownloadItem(
                id = "${if (downloadVideo) "vid" else "aud"}_${item.videoId}",
                videoId = item.videoId,
                title = item.title,
                artist = item.artist,
                localPath = outFile.absolutePath,
                coverLocalPath = if (coverFile.exists()) Uri.fromFile(coverFile).toString() else null,
                isVideo = downloadVideo,
                sizeBytes = outFile.length(),
                durationSec = dur,
                downloadedAt = System.currentTimeMillis()
            )
            _activeTasks.value = _activeTasks.value - taskKey
            refreshDownloads(context)
            Result.success(savedItem)
        } catch (e: Exception) {
            _activeTasks.value = _activeTasks.value - taskKey
            Result.failure(e)
        }
    }
}
