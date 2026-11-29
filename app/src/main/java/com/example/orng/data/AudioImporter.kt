package com.example.orng.data

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.abs
import kotlin.math.sin

data class ImportProgress(
    val current: Int,
    val total: Int,
    val currentName: String,
    val skippedCount: Int = 0
)

data class AutoDiscoveryResult(
    val audioAdded: Int,
    val lrcPaired: Int,
    val skipped: Int
)

class AudioImporter(private val context: Context, private val db: OrngDatabase) {

    private val pastelSeeds = listOf(
        "#D7C5F9" to "#8C72CB",
        "#C4E2C1" to "#6D9E72",
        "#FAD4E1" to "#D47696",
        "#B9D8F4" to "#5F83D4",
        "#FAD1B5" to "#E4845C",
        "#F5E4B8" to "#C59B43"
    )

    private val audioExtensions = setOf(
        "flac", "wav", "mp3", "m4a", "aac", "ogg", "opus", "aiff", "aif", "webm", "alac"
    )

    private val leadingTrackRegex = Regex("^\\s*(?:\\d{1,2}[-.])?(\\d{1,3})[\\s._\\-)]")

    suspend fun importDocumentUris(
        uris: List<Uri>,
        sourceLabel: String = "Imported Files",
        onProgress: (ImportProgress) -> Unit = {}
    ): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val existingUris = db.trackDao().getAllTracksOnce().map { it.uriString }.toHashSet()
        val lrcMap = mutableMapOf<String, Uri>()
        var added = 0
        var skipped = 0
        val newTracks = mutableListOf<TrackEntity>()

        uris.forEachIndexed { idx, uri ->
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val displayName = resolveDisplayName(uri)
            val ext = displayName.substringAfterLast('.', "").lowercase()
            onProgress(ImportProgress(idx + 1, uris.size, displayName, skipped))

            if (ext == "lrc" || ext == "txt") {
                lrcMap[displayName.substringBeforeLast('.')] = uri
            } else if (existingUris.contains(uri.toString())) {
                skipped++
            } else {
                val track = extractTrackFromUri(uri, displayName, sourceLabel)
                if (track != null) {
                    db.trackDao().upsertTrack(track)
                    existingUris.add(uri.toString())
                    newTracks.add(track)
                    added++
                } else {
                    skipped++
                }
            }
        }
        ensureShelfItemsForTracks(newTracks)
        if (lrcMap.isNotEmpty()) {
            pairLrcMapToTracks(lrcMap)
        }
        added to skipped
    }

    suspend fun importFolderTree(
        treeUri: Uri,
        onProgress: (ImportProgress) -> Unit = {}
    ): Pair<Int, Int> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val audioUris = mutableListOf<Uri>()
        val lrcMap = mutableMapOf<String, Uri>()
        collectTreeDocuments(treeUri, audioUris, lrcMap)

        val folderName = resolveDisplayName(treeUri).ifBlank { "Local / Cloud Folder" }
        val result = importDocumentUris(audioUris, folderName, onProgress)
        if (lrcMap.isNotEmpty()) {
            pairLrcMapToTracks(lrcMap)
        }
        result
    }

    @Suppress("DEPRECATION")
    suspend fun scanDeviceMediaStore(
        onProgress: (ImportProgress) -> Unit = {}
    ): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val existingByUri = db.trackDao().getAllTracksOnce().associateBy { it.uriString }
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.YEAR,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.DATA
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val urisToProcess = mutableListOf<Pair<Uri, Map<String, String>>>()
        val siblingLrcByTrackUri = mutableMapOf<String, File>()

        runCatching {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                "${MediaStore.Audio.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val trackCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
                val yearCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id
                    )
                    val uriStr = contentUri.toString()

                    // Check for sibling .lrc file right next to the audio file on disk
                    if (dataCol >= 0) {
                        val path = cursor.getString(dataCol)
                        if (!path.isNullOrBlank()) {
                            val audioFile = File(path)
                            val siblingLrc = File(audioFile.parentFile, "${audioFile.nameWithoutExtension}.lrc")
                            if (siblingLrc.exists() && siblingLrc.canRead()) {
                                siblingLrcByTrackUri[uriStr] = siblingLrc
                            }
                        }
                    }

                    if (!existingByUri.containsKey(uriStr)) {
                        urisToProcess.add(
                            contentUri to mapOf(
                                "title" to (cursor.getString(titleCol) ?: "Untitled"),
                                "artist" to (cursor.getString(artistCol) ?: "Unknown Artist"),
                                "album" to (cursor.getString(albumCol) ?: "Device Library"),
                                "duration" to cursor.getLong(durCol).toString(),
                                "track" to cursor.getInt(trackCol).toString(),
                                "year" to cursor.getInt(yearCol).toString(),
                                "mime" to (cursor.getString(mimeCol) ?: ""),
                                "name" to (cursor.getString(nameCol) ?: "Track")
                            )
                        )
                    }
                }
            }
        }

        var added = 0
        var skipped = 0
        val newTracks = mutableListOf<TrackEntity>()
        urisToProcess.forEachIndexed { idx, (uri, hints) ->
            val name = hints["name"] ?: "Track"
            onProgress(ImportProgress(idx + 1, urisToProcess.size, name, skipped))
            val track = extractTrackFromUri(uri, name, "Device Music", hints)
            if (track != null) {
                db.trackDao().upsertTrack(track)
                newTracks.add(track)
                added++
            } else {
                skipped++
            }
        }
        ensureShelfItemsForTracks(newTracks)

        // Pair any directly discovered sibling .lrc files (always overrides online lyrics)
        if (siblingLrcByTrackUri.isNotEmpty()) {
            val allTracksByUri = db.trackDao().getAllTracksOnce().associateBy { it.uriString }
            siblingLrcByTrackUri.forEach { (uriStr, lrcFile) ->
                val trk = allTracksByUri[uriStr] ?: return@forEach
                val lrcText = runCatching { lrcFile.readText(Charsets.UTF_8) }.getOrNull()
                if (!lrcText.isNullOrBlank()) {
                    db.lyricsDao().upsertLyrics(
                        LyricsEntity(
                            trackId = trk.id,
                            lrcText = lrcText,
                            isEnhanced = lrcText.contains("<")
                        )
                    )
                }
            }
        }

        added to skipped
    }

    suspend fun autoPairDeviceLrcFiles(): Int = withContext(Dispatchers.IO) {
        val lrcMap = mutableMapOf<String, Uri>()
        runCatching {
            val filesUri = MediaStore.Files.getContentUri("external")
            val projection = arrayOf(
                MediaStore.Files.FileColumns._ID,
                MediaStore.Files.FileColumns.DISPLAY_NAME
            )
            val selection = "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE '%.lrc'"
            context.contentResolver.query(filesUri, projection, selection, null, null)?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
                val nameCol = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
                while (c.moveToNext()) {
                    val id = c.getLong(idCol)
                    val name = c.getString(nameCol) ?: continue
                    val uri = ContentUris.withAppendedId(filesUri, id)
                    lrcMap[name.substringBeforeLast('.')] = uri
                }
            }
        }
        if (lrcMap.isEmpty()) 0 else pairLrcMapToTracks(lrcMap)
    }

    suspend fun autoDiscoverAllSources(
        scanMediaStore: Boolean,
        savedTreeUris: List<String>,
        onProgress: (ImportProgress) -> Unit = {}
    ): AutoDiscoveryResult = withContext(Dispatchers.IO) {
        var totalAdded = 0
        var totalSkipped = 0
        var lrcPaired = 0

        if (scanMediaStore) {
            val (added, skipped) = scanDeviceMediaStore(onProgress)
            totalAdded += added
            totalSkipped += skipped
            lrcPaired += autoPairDeviceLrcFiles()
        }

        // Re-scan persisted SAF folders (local or cloud drives)
        val persistedTrees = context.contentResolver.persistedUriPermissions
            .filter { it.isReadPermission }
            .map { it.uri }
            .toMutableSet()
        savedTreeUris.forEach { raw ->
            runCatching { Uri.parse(raw) }.getOrNull()?.let { persistedTrees.add(it) }
        }

        persistedTrees.forEach { uri ->
            if (DocumentsContract.isTreeUri(uri)) {
                val audioUris = mutableListOf<Uri>()
                val lrcMap = mutableMapOf<String, Uri>()
                collectTreeDocuments(uri, audioUris, lrcMap)
                if (audioUris.isNotEmpty()) {
                    val folderName = resolveDisplayName(uri).ifBlank { "Saved Folder" }
                    val (added, skipped) = importDocumentUris(audioUris, folderName, onProgress)
                    totalAdded += added
                    totalSkipped += skipped
                }
                if (lrcMap.isNotEmpty()) {
                    lrcPaired += pairLrcMapToTracks(lrcMap)
                }
            }
        }

        AutoDiscoveryResult(totalAdded, lrcPaired, totalSkipped)
    }

    /**
     * Pairs local .lrc files to tracks. Local .lrc files ALWAYS take priority
     * over previously cached online lyrics (Apple Music / LRCLIB).
     */
    private suspend fun pairLrcMapToTracks(lrcMap: Map<String, Uri>): Int {
        if (lrcMap.isEmpty()) return 0
        val tracks = db.trackDao().getAllTracksOnce()
        val existingLyrics = db.lyricsDao().getAllLyricsOnce().associateBy { it.trackId }
        var pairedCount = 0

        fun norm(s: String): String = s.lowercase().replace(Regex("[^a-z0-9]"), "")

        val normalizedLrc = lrcMap.entries.map { norm(it.key) to it.value }

        for (track in tracks) {
            val fileBaseNorm = norm(resolveDisplayName(Uri.parse(track.uriString)).substringBeforeLast('.'))
            val titleNorm = norm(track.title)
            val artistTitleNorm = norm("${track.artist}${track.title}")
            val titleArtistNorm = norm("${track.title}${track.artist}")

            val matchUri = normalizedLrc.firstOrNull { (keyNorm, _) ->
                keyNorm.isNotEmpty() && (
                    keyNorm == fileBaseNorm ||
                        keyNorm == titleNorm ||
                        keyNorm == artistTitleNorm ||
                        keyNorm == titleArtistNorm ||
                        (titleNorm.length >= 4 && keyNorm.contains(titleNorm)) ||
                        (keyNorm.length >= 4 && fileBaseNorm.contains(keyNorm))
                    )
            }?.second ?: continue

            val lrcText = runCatching {
                context.contentResolver.openInputStream(matchUri)?.bufferedReader(Charsets.UTF_8)?.readText()
            }.getOrNull()

            if (!lrcText.isNullOrBlank()) {
                val prev = existingLyrics[track.id]
                db.lyricsDao().upsertLyrics(
                    LyricsEntity(
                        trackId = track.id,
                        lrcText = lrcText,
                        isEnhanced = lrcText.contains("<"),
                        offsetMs = prev?.offsetMs ?: 0L,
                        translationText = prev?.translationText ?: ""
                    )
                )
                pairedCount++
            }
        }
        return pairedCount
    }

    private suspend fun ensureShelfItemsForTracks(newTracks: List<TrackEntity>) {
        if (newTracks.isEmpty()) return
        val existingItems = db.shelfDao().getShelfItemsOnce()
        val existingAlbumKeys = existingItems.map { it.albumKey }.toHashSet()
        var order = existingItems.size
        val toInsert = mutableListOf<ShelfItemEntity>()
        for (t in newTracks) {
            val key = "${t.album}__${t.artist}"
            if (!existingAlbumKeys.contains(key)) {
                existingAlbumKeys.add(key)
                toInsert.add(
                    ShelfItemEntity(
                        id = "shelf_item_${UUID.randomUUID().toString().take(8)}",
                        shelfId = if (t.isHiRes) "shelf_hires" else "shelf_study",
                        albumKey = key,
                        title = t.album,
                        artist = t.artist,
                        seedHex = t.artSeedColorHex,
                        accentHex = t.artAccentColorHex,
                        year = t.year,
                        sortOrder = order++
                    )
                )
            }
        }
        if (toInsert.isNotEmpty()) {
            db.shelfDao().upsertShelfItems(toInsert)
        }
    }

    private fun collectTreeDocuments(
        treeUri: Uri,
        audioOut: MutableList<Uri>,
        lrcOut: MutableMap<String, Uri>
    ) {
        runCatching {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
            collectRecursive(treeUri, childrenUri, audioOut, lrcOut, depth = 0)
        }
    }

    private fun collectRecursive(
        rootTreeUri: Uri,
        childrenUri: Uri,
        audioOut: MutableList<Uri>,
        lrcOut: MutableMap<String, Uri>,
        depth: Int
    ) {
        if (depth > 4) return
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
        runCatching {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { c ->
                val idCol = c.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameCol = c.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeCol = c.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
                while (c.moveToNext()) {
                    val docId = c.getString(idCol)
                    val name = c.getString(nameCol) ?: ""
                    val mime = c.getString(mimeCol) ?: ""
                    val docUri = DocumentsContract.buildDocumentUriUsingTree(rootTreeUri, docId)
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        val sub = DocumentsContract.buildChildDocumentsUriUsingTree(rootTreeUri, docId)
                        collectRecursive(rootTreeUri, sub, audioOut, lrcOut, depth + 1)
                    } else {
                        val ext = name.substringAfterLast('.', "").lowercase()
                        if (mime.startsWith("audio/") || audioExtensions.contains(ext)) {
                            audioOut.add(docUri)
                        } else if (ext == "lrc" || ext == "txt") {
                            lrcOut[name.substringBeforeLast('.')] = docUri
                        }
                    }
                }
            }
        }
    }

    private fun extractTrackFromUri(
        uri: Uri,
        displayName: String,
        folderLabel: String,
        hints: Map<String, String> = emptyMap()
    ): TrackEntity? {
        val id = "trk_${UUID.randomUUID().toString().take(12)}"
        val retriever = MediaMetadataRetriever()
        var title = hints["title"]?.takeIf { it.isNotBlank() && it != "<unknown>" }
            ?: displayName.substringBeforeLast('.')
        var artist = hints["artist"]?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Unknown Artist"
        var album = hints["album"]?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Imported Collection"
        var genre = "Local Audio"
        var year = hints["year"]?.toIntOrNull()?.takeIf { it > 1900 } ?: 2026

        val rawMediaStoreTrack = hints["track"]?.toIntOrNull() ?: 0
        var discNumber = if (rawMediaStoreTrack >= 1000) (rawMediaStoreTrack / 1000).toString() else "1"
        var trackNum = (rawMediaStoreTrack % 1000).takeIf { it > 0 } ?: 0

        var durationMs = hints["duration"]?.toLongOrNull() ?: 0L
        var bitrateKbps = 0
        var sampleRate = 44100
        var channels = 2
        var bitDepth = 16
        var codec = displayName.substringAfterLast('.', "AUDIO").uppercase()
        var artPath: String? = null

        val retrieved = runCatching {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }?.let { title = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }?.let { artist = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.takeIf { it.isNotBlank() }?.let { album = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)?.takeIf { it.isNotBlank() }?.let { genre = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)?.toIntOrNull()?.let { year = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)
                ?.substringBefore('/')?.trim()?.toIntOrNull()?.takeIf { it > 0 }?.let { trackNum = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DISC_NUMBER)
                ?.substringBefore('/')?.trim()?.toIntOrNull()?.takeIf { it > 0 }?.let { discNumber = it.toString() }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.let { durationMs = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull()?.let { bitrateKbps = it / 1000 }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull()?.let { sampleRate = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITS_PER_SAMPLE)?.toIntOrNull()?.let { bitDepth = it }
            }
            val embeddedBytes = retriever.embeddedPicture ?: extractEmbeddedArtFallback(uri)
            embeddedBytes?.let { bytes ->
                val coversDir = File(context.filesDir, "covers").apply { mkdirs() }
                val outFile = File(coversDir, "$id.jpg")
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.let { bmp ->
                    FileOutputStream(outFile).use { fos ->
                        bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, fos)
                    }
                    artPath = Uri.fromFile(outFile).toString()
                }
            }
        }
        runCatching { retriever.release() }

        // Fallback to leading track number in filename if metadata didn't include one
        if (trackNum <= 0) {
            trackNum = leadingTrackRegex.find(displayName)?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?: leadingTrackRegex.find(title)?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?: 1
        }

        val extractor = MediaExtractor()
        runCatching {
            extractor.setDataSource(context, uri, null)
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    if (fmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                        sampleRate = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    }
                    if (fmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                        channels = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    }
                    if (durationMs <= 0 && fmt.containsKey(MediaFormat.KEY_DURATION)) {
                        durationMs = fmt.getLong(MediaFormat.KEY_DURATION) / 1000L
                    }
                    codec = when {
                        mime.contains("flac") -> "FLAC"
                        mime.contains("alac") -> "ALAC"
                        mime.contains("opus") -> "OPUS"
                        mime.contains("vorbis") -> "OGG"
                        mime.contains("mp4a") -> "AAC"
                        mime.contains("mpeg") -> "MP3"
                        mime.contains("raw") -> "WAV"
                        else -> codec
                    }
                    break
                }
            }
        }
        runCatching { extractor.release() }

        if (retrieved.isFailure && durationMs <= 0L) {
            return null
        }

        val palettePair = pastelSeeds[abs("$title#$id".hashCode()) % pastelSeeds.size]
        val estBpm = (80 + abs(title.hashCode()) % 56)
        val peaks = List(80) { idx ->
            (0.22f + 0.72f * abs(sin((idx + abs(title.hashCode()) % 7) * 0.41f))).coerceIn(0.14f, 1f)
        }
        val onsets = mutableListOf<Long>()
        val stepMs = (60_000.0 / estBpm).toLong().coerceAtLeast(300L)
        var t = 300L
        val safeDur = durationMs.coerceAtLeast(10_000L)
        while (t < safeDur - 400L && onsets.size < 240) {
            onsets.add(t)
            t += stepMs
        }

        return TrackEntity(
            id = id,
            uriString = uri.toString(),
            isDemo = false,
            title = title,
            artist = artist,
            album = album,
            genre = genre,
            year = year,
            trackNumber = trackNum,
            discNumber = discNumber,
            durationMs = safeDur,
            codec = codec,
            sampleRateHz = sampleRate,
            bitDepth = if (codec == "FLAC" || codec == "ALAC") 24 else bitDepth,
            bitrateKbps = if (bitrateKbps > 0) bitrateKbps else (sampleRate * bitDepth * channels / 1000),
            channels = channels,
            bpm = estBpm,
            artUri = artPath,
            artSeedColorHex = palettePair.first,
            artAccentColorHex = palettePair.second,
            waveformPeaksJson = Json.encodeToString(peaks),
            beatOnsetsJson = Json.encodeToString(onsets),
            folderLabel = folderLabel
        )
    }

    private fun resolveDisplayName(uri: Uri): String {
        if (uri.scheme == ContentResolver.SCHEME_CONTENT) {
            runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) return c.getString(idx) ?: "Audio"
                    }
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "Audio"
    }

    /**
     * Binary fallback scanner for embedded JPEG/PNG artwork inside ID3v2 APIC, FLAC PICTURE,
     * or MP4 covr headers when Android MediaMetadataRetriever returns null or groups by album.
     */
    private fun extractEmbeddedArtFallback(uri: Uri): ByteArray? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val maxRead = 1_600_000
            val buf = ByteArray(maxRead)
            var total = 0
            while (total < maxRead) {
                val n = stream.read(buf, total, maxRead - total)
                if (n <= 0) break
                total += n
            }
            if (total < 64) return@runCatching null

            for (i in 0 until total - 4) {
                if (buf[i] == 0xFF.toByte() && buf[i + 1] == 0xD8.toByte() && buf[i + 2] == 0xFF.toByte()) {
                    for (j in (i + 32) until total - 1) {
                        if (buf[j] == 0xFF.toByte() && buf[j + 1] == 0xD9.toByte()) {
                            val len = (j + 2) - i
                            if (len in 1024..1_500_000) {
                                return@runCatching buf.copyOfRange(i, j + 2)
                            }
                        }
                    }
                }
            }
            for (i in 0 until total - 12) {
                if (buf[i] == 0x89.toByte() && buf[i + 1] == 0x50.toByte() && buf[i + 2] == 0x4E.toByte() && buf[i + 3] == 0x47.toByte()) {
                    for (j in (i + 32) until total - 7) {
                        if (buf[j] == 0x49.toByte() && buf[j + 1] == 0x45.toByte() && buf[j + 2] == 0x4E.toByte() && buf[j + 3] == 0x44.toByte()) {
                            val end = (j + 8).coerceAtMost(total)
                            if (end - i in 1024..1_500_000) {
                                return@runCatching buf.copyOfRange(i, end)
                            }
                        }
                    }
                }
            }
            null
        }
    }.getOrNull()
}
