package com.example.orng.data

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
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
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.Charset
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs
import kotlin.math.sin
import org.json.JSONObject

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

data class StructuredTrackCredits(
    val albumArtist: String = "",
    val composer: String = "",
    val producer: String = "",
    val distributor: String = "",
    val isrc: String = "",
    val copyright: String = "",
    val releaseDate: String = "",
    val userNotes: String = ""
)

private data class RichFileTags(
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val albumArtist: String? = null,
    val genre: String? = null,
    val year: Int? = null,
    val releaseDate: String? = null,
    val trackNumber: Int? = null,
    val discNumber: String? = null,
    val bpm: Int? = null,
    val composer: String? = null,
    val producer: String? = null,
    val lyricist: String? = null,
    val arranger: String? = null,
    val engineer: String? = null,
    val musicalKey: String? = null,
    val isrc: String? = null,
    val label: String? = null,
    val copyright: String? = null,
    val comment: String? = null,
    val embeddedLyrics: String? = null
)

class AudioImporter(private val context: Context, private val db: OrngDatabase) {

    companion object {
        val SUPPORTED_AUDIO_EXTENSIONS = setOf(
            "flac", "wav", "mp3", "m4a", "aac", "ogg", "opus",
            "aiff", "aif", "webm", "alac", "wma", "ape", "wv", "dsf", "dff", "mka", "mp4"
        )

        val SUPPORTED_LYRIC_EXTENSIONS = setOf("lrc", "txt", "srt")

        private val FOLDER_COVER_NAMES = listOf(
            "cover.jpg", "cover.jpeg", "cover.png", "cover.webp",
            "folder.jpg", "folder.jpeg", "folder.png",
            "front.jpg", "front.jpeg", "front.png",
            "album.jpg", "album.png", "artwork.jpg", "artwork.png"
        )

        /**
         * Keeps linerNotes strictly for personal notes (credits now live in their own TrackEntity columns).
         */
        fun encodeStructuredLinerNotes(credits: StructuredTrackCredits): String {
            return credits.userNotes.trim()
        }

        /**
         * Reads dedicated TrackEntity credit columns first, and transparently unpacks any
         * legacy packed credits that may still exist in older rows' linerNotes.
         */
        fun parseStructuredCredits(track: TrackEntity): StructuredTrackCredits {
            var albumArtist = track.albumArtist.trim()
            var composer = track.composer.trim()
            var producer = track.producer.trim()
            var distributor = track.distributor.trim()
            var isrc = track.isrc.trim()
            var copyright = track.copyright.trim()
            var releaseDate = track.releaseDate.trim().ifBlank { if (track.year > 1900) track.year.toString() else "" }
            val freeNotes = mutableListOf<String>()

            val raw = track.linerNotes.trim()
            if (raw.isNotBlank()) {
                raw.split(" · ").map { it.trim() }.filter { it.isNotBlank() }.forEach { token ->
                    val colonIdx = token.indexOf(':')
                    if (colonIdx > 0) {
                        val key = token.substring(0, colonIdx).trim().lowercase(Locale.US)
                        val value = token.substring(colonIdx + 1).trim()
                        when (key) {
                            "album artist", "albumartist" -> if (albumArtist.isBlank()) albumArtist = value
                            "composer", "writer", "lyricist" -> if (composer.isBlank()) composer = value
                            "producer" -> if (producer.isBlank()) producer = value
                            "label", "distributor", "publisher" -> if (distributor.isBlank()) distributor = value
                            "isrc" -> if (isrc.isBlank()) isrc = value
                            "copyright" -> if (copyright.isBlank()) copyright = value
                            "release date", "date", "released" -> if (releaseDate.isBlank()) releaseDate = value
                            "notes", "note", "comment" -> if (value.isNotBlank()) freeNotes.add(value)
                            else -> freeNotes.add(token)
                        }
                    } else {
                        freeNotes.add(token)
                    }
                }
            }

            return StructuredTrackCredits(
                albumArtist = albumArtist.ifBlank { track.artist },
                composer = composer,
                producer = producer,
                distributor = distributor,
                isrc = isrc,
                copyright = copyright,
                releaseDate = releaseDate,
                userNotes = freeNotes.joinToString(" · ")
            )
        }
    }

    private val pastelSeeds = listOf(
        "#D7C5F9" to "#8C72CB",
        "#C4E2C1" to "#6D9E72",
        "#FAD4E1" to "#D47696",
        "#B9D8F4" to "#5F83D4",
        "#FAD1B5" to "#E4845C",
        "#F5E4B8" to "#C59B43"
    )

    private val leadingTrackRegex = Regex("^\\s*(?:\\d{1,2}[-.])?(\\d{1,3})[\\s._\\-)]+")
    private val srtTimestampRegex = Regex(
        """(\d{2}):(\d{2}):(\d{2})[,.](\d{3})\s*-->\s*\d{2}:\d{2}:\d{2}[,.]\d{3}"""
    )

    private val importMutex = Mutex()

    private fun canonicalPathKey(rawPath: String?): String {
        if (rawPath.isNullOrBlank()) return ""
        return runCatching { File(rawPath).canonicalPath }.getOrDefault(rawPath)
            .replace("/sdcard/", "/storage/emulated/0/", ignoreCase = true)
            .trim()
            .lowercase(Locale.US)
    }

    private fun trackFingerprintKey(title: String, artist: String, durationMs: Long): String {
        val cleanT = title.lowercase(Locale.US).replace(Regex("[^\\p{L}\\p{N}]"), "")
        val cleanA = artist.lowercase(Locale.US).replace(Regex("[^\\p{L}\\p{N}]"), "")
        val durBucket = (durationMs.coerceAtLeast(0L) / 2_000L)
        return "$cleanT|$cleanA|$durBucket"
    }

    private suspend fun pruneExistingDuplicateTracks() {
        val all = db.trackDao().getAllTracksOnce().filter { it.isLocalFile }
        val grouped = all.groupBy { trackFingerprintKey(it.title, it.artist, it.durationMs) }
        for ((fp, list) in grouped) {
            if (fp.startsWith("|") || list.size <= 1) continue
            val sorted = list.sortedWith(
                compareByDescending<TrackEntity> { it.isFavorite }
                    .thenByDescending { it.playCount }
                    .thenByDescending { !it.artUri.isNullOrBlank() }
                    .thenByDescending { it.uriString.contains("/audio/media/") }
            )
            sorted.drop(1).forEach { dup ->
                runCatching { db.trackDao().deleteTrack(dup.id) }
            }
        }
    }

    suspend fun importDocumentUris(
        uris: List<Uri>,
        sourceLabel: String = "Imported Files",
        onProgress: (ImportProgress) -> Unit = {}
    ): Pair<Int, Int> = withContext(Dispatchers.IO) {
        importMutex.withLock {
            val existingTracks = db.trackDao().getAllTracksOnce()
            val existingUris = existingTracks.map { it.uriString }.toHashSet()
            val existingFingerprints = existingTracks.map {
                trackFingerprintKey(it.title, it.artist, it.durationMs)
            }.toHashSet()
            val lrcMap = mutableMapOf<String, Uri>()
            val audioCandidates = mutableListOf<Pair<Uri, String>>()
            val skippedCounter = AtomicInteger(0)

            uris.forEach { uri ->
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                val displayName = resolveDisplayName(uri)
                val ext = displayName.substringAfterLast('.', "").lowercase(Locale.US)
                if (SUPPORTED_LYRIC_EXTENSIONS.contains(ext)) {
                    val base = displayName.substringBeforeLast('.').trim()
                    if (base.isNotEmpty()) lrcMap[base] = uri
                } else if (existingUris.contains(uri.toString()) || TrackSanitizer.isGarbageFilePath(uri.path, displayName)) {
                    skippedCounter.incrementAndGet()
                } else {
                    audioCandidates.add(uri to displayName)
                }
            }

            val processedCounter = AtomicInteger(0)
            val total = audioCandidates.size.coerceAtLeast(1)
            val semaphore = Semaphore(4)

            val extractedResults = coroutineScope {
                audioCandidates.map { (uri, displayName) ->
                    async(Dispatchers.IO) {
                        semaphore.withPermit {
                            val cur = processedCounter.incrementAndGet()
                            onProgress(ImportProgress(cur, total, displayName, skippedCounter.get()))
                            extractTrackAndEmbeddedLyricsFromUri(uri, displayName, sourceLabel)
                        }
                    }
                }.awaitAll()
            }

            var added = 0
            val newTracks = mutableListOf<TrackEntity>()
            extractedResults.forEach { pair ->
                val track = pair?.first
                val embeddedLrc = pair?.second
                if (track != null && !TrackSanitizer.isGarbageTrack(track)) {
                    val fp = trackFingerprintKey(track.title, track.artist, track.durationMs)
                    if (existingUris.add(track.uriString) && existingFingerprints.add(fp)) {
                        db.trackDao().upsertTrack(track)
                        newTracks.add(track)
                        added++
                        if (!embeddedLrc.isNullOrBlank()) {
                            db.lyricsDao().upsertLyrics(
                                LyricsEntity(
                                    trackId = track.id,
                                    lrcText = embeddedLrc,
                                    isEnhanced = embeddedLrc.contains("<"),
                                    source = "EMBEDDED",
                                    trustExactTiming = true
                                )
                            )
                        }
                    } else {
                        skippedCounter.incrementAndGet()
                    }
                } else {
                    skippedCounter.incrementAndGet()
                }
            }

            ensureShelfItemsForTracks(newTracks)
            if (lrcMap.isNotEmpty()) {
                pairLrcUriMapToTracks(lrcMap)
            }
            added to skippedCounter.get()
        }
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
        val folderCoverMap = mutableMapOf<String, Uri>()
        collectTreeDocuments(treeUri, audioUris, lrcMap, folderCoverMap)

        val folderName = resolveDisplayName(treeUri).ifBlank { "Local / Cloud Folder" }
        // Register any folder cover images discovered inside the SAF tree (works 100% on Android 10-15!)
        folderCoverMap.forEach { (dirLabel, imgUri) ->
            AlbumFolderCoverRegistry.registerFolderCoverUri(
                context = context,
                folderLabel = dirLabel,
                albumName = dirLabel,
                imageUri = imgUri
            )
        }
        val result = importDocumentUris(audioUris, folderName, onProgress)
        if (lrcMap.isNotEmpty()) {
            pairLrcUriMapToTracks(lrcMap)
        }
        result
    }

    /**
     * Parallel MediaStore + FileSystem Audio & .LRC Scanner:
     * 1. Pre-filters invalid cache/temp files (like `au_uu_SzH34yR2`, chat voice notes, and system sounds)
     *    via `TrackSanitizer.isGarbageFilePath` BEFORE opening files.
     * 2. Scans ALL MediaStore.Audio.Media + MediaStore.Files entries so valid music never stops early.
     * 3. Extracts metadata & embedded artwork concurrently (4 parallel workers) for blazing speed.
     * 4. Pairs matching .lrc/.txt/.srt files from the same folder, Lyrics/ subfolder, or parent Lyrics/ folder.
     */
    @Suppress("DEPRECATION")
    suspend fun scanDeviceMediaStore(
        ignoreShortTracksSec: Int = 0,
        preferFilenameIfNoTitle: Boolean = true,
        onProgress: (ImportProgress) -> Unit = {}
    ): Pair<Int, Int> = withContext(Dispatchers.IO) {
        importMutex.withLock {
            pruneExistingDuplicateTracks()
            val existingTracks = db.trackDao().getAllTracksOnce()
            val existingByUri = existingTracks.associateBy { it.uriString }
            val existingFingerprints = existingTracks.map {
                trackFingerprintKey(it.title, it.artist, it.durationMs)
            }.toHashSet()
            val seenMediaStoreIds = HashSet<Long>()
            existingTracks.forEach { tr ->
                runCatching {
                    val lastSeg = Uri.parse(tr.uriString).lastPathSegment?.toLongOrNull()
                    if (lastSeg != null) seenMediaStoreIds.add(lastSeg)
                }
            }
            val existingPaths = existingTracks.mapNotNull { tr ->
                val raw = runCatching { Uri.parse(tr.uriString).path }.getOrNull()
                if (raw != null && (raw.startsWith("/storage") || raw.startsWith("/sdcard"))) canonicalPathKey(raw) else null
            }.toHashSet()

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

        val urisToProcess = mutableListOf<Pair<Uri, Map<String, String>>>()
        val seenUriStrings = HashSet<String>(existingByUri.keys)
        val seenFilePaths = HashSet<String>(existingPaths)
        val siblingLrcByTrackUri = mutableMapOf<String, File>()

        // Pass 1: Full MediaStore.Audio.Media scan
        runCatching {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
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
                    seenMediaStoreIds.add(id)
                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id
                    )
                    val uriStr = contentUri.toString()
                    val titleStr = cursor.getString(titleCol) ?: "Untitled"
                    val artistStr = cursor.getString(artistCol) ?: "Unknown Artist"
                    val albumStr = cursor.getString(albumCol) ?: "Device Library"
                    val durMs = cursor.getLong(durCol)
                    val displayName = cursor.getString(nameCol) ?: "Track"
                    val rawPath = if (dataCol >= 0) cursor.getString(dataCol) else null
                    val canonPath = canonicalPathKey(rawPath)
                    if (canonPath.isNotBlank()) seenFilePaths.add(canonPath)
                    val effectiveTitle = if (preferFilenameIfNoTitle && (titleStr.isBlank() || titleStr.equals("Untitled", ignoreCase = true) || titleStr.equals("<unknown>", ignoreCase = true))) {
                        displayName.substringBeforeLast('.').ifBlank { titleStr }
                    } else {
                        titleStr
                    }

                    // Respect user's ignoreShortTracksSec scanner setting
                    if (ignoreShortTracksSec > 0 && durMs > 0L && durMs < ignoreShortTracksSec * 1000L) continue

                    // Immediately reject garbage/cache IDs like au_uu_SzH34yR2, voice notes & tiny blips
                    if (TrackSanitizer.isGarbageFilePath(rawPath, displayName, durMs)) continue
                    if (TrackSanitizer.isGarbageFilePath(rawPath, effectiveTitle, durMs)) continue

                    if (!rawPath.isNullOrBlank()) {
                        val audioFile = File(rawPath)
                        findMatchingSiblingLrcFile(audioFile, titleStr, artistStr)?.let { lrcFile ->
                            siblingLrcByTrackUri[uriStr] = lrcFile
                        }
                    }

                    val preFp = trackFingerprintKey(effectiveTitle, artistStr, durMs)
                    if (existingFingerprints.contains(preFp)) continue

                    if (seenUriStrings.add(uriStr)) {
                        val folderLabel = rawPath
                            ?.let { File(it).parentFile?.name }
                            ?.takeIf { it.isNotBlank() }
                            ?: "Device Music"
                        urisToProcess.add(
                            contentUri to mapOf(
                                "title" to titleStr,
                                "artist" to artistStr,
                                "album" to albumStr,
                                "duration" to durMs.toString(),
                                "track" to cursor.getInt(trackCol).toString(),
                                "year" to cursor.getInt(yearCol).toString(),
                                "mime" to (cursor.getString(mimeCol) ?: ""),
                                "name" to displayName,
                                "folder" to folderLabel,
                                "path" to rawPath.orEmpty()
                            )
                        )
                    }
                }
            }
        }

        // Pass 2: Secondary MediaStore.Files scan for lossless/hi-res formats missed by MediaStore.Audio
        runCatching {
            val filesUri = MediaStore.Files.getContentUri("external")
            val fileProj = arrayOf(
                MediaStore.Files.FileColumns._ID,
                MediaStore.Files.FileColumns.DISPLAY_NAME,
                MediaStore.Files.FileColumns.MIME_TYPE,
                MediaStore.Files.FileColumns.DATA
            )
            context.contentResolver.query(filesUri, fileProj, null, null, null)?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
                val nameCol = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
                val mimeCol = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MIME_TYPE)
                val dataCol = c.getColumnIndex(MediaStore.Files.FileColumns.DATA)

                while (c.moveToNext()) {
                    val name = c.getString(nameCol) ?: continue
                    val ext = name.substringAfterLast('.', "").lowercase(Locale.US)
                    val mime = c.getString(mimeCol) ?: ""
                    if (!SUPPORTED_AUDIO_EXTENSIONS.contains(ext) && !mime.startsWith("audio/")) continue

                    val fileId = c.getLong(idCol)
                    // Skip any MediaStore row ID already scanned in Pass 1 (prevents audio/media vs file/ duplication!)
                    if (!seenMediaStoreIds.add(fileId)) continue

                    val rawPath = if (dataCol >= 0) c.getString(dataCol) else null
                    if (TrackSanitizer.isGarbageFilePath(rawPath, name)) continue
                    val canonPath = canonicalPathKey(rawPath)
                    if (canonPath.isNotBlank() && !seenFilePaths.add(canonPath)) continue

                    val docUri = ContentUris.withAppendedId(filesUri, fileId)
                    val uriStr = docUri.toString()
                    if (!seenUriStrings.add(uriStr)) continue

                    if (!rawPath.isNullOrBlank()) {
                        val audioFile = File(rawPath)
                        findMatchingSiblingLrcFile(audioFile, name.substringBeforeLast('.'), "")?.let { lrcFile ->
                            siblingLrcByTrackUri[uriStr] = lrcFile
                        }
                    }

                    val folderLabel = rawPath
                        ?.let { File(it).parentFile?.name }
                        ?.takeIf { it.isNotBlank() }
                        ?: "Device Music"
                    urisToProcess.add(
                        docUri to mapOf(
                            "name" to name,
                            "mime" to mime,
                            "folder" to folderLabel,
                            "path" to rawPath.orEmpty()
                        )
                    )
                }
            }
        }

        val total = urisToProcess.size
        val processedCounter = AtomicInteger(0)
        val skippedCounter = AtomicInteger(0)
        val semaphore = Semaphore(4)

        val extractedResults = coroutineScope {
            urisToProcess.map { (uri, hints) ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        val name = hints["name"] ?: "Track"
                        val folder = hints["folder"] ?: "Device Music"
                        val cur = processedCounter.incrementAndGet()
                        onProgress(ImportProgress(cur, total, name, skippedCounter.get()))
                        extractTrackAndEmbeddedLyricsFromUri(uri, name, folder, hints)
                    }
                }
            }.awaitAll()
        }

        var added = 0
        val newTracks = mutableListOf<TrackEntity>()
        extractedResults.forEach { pair ->
            val track = pair?.first
            val embeddedLrc = pair?.second
            if (track != null && !TrackSanitizer.isGarbageTrack(track)) {
                val fp = trackFingerprintKey(track.title, track.artist, track.durationMs)
                if (existingFingerprints.add(fp)) {
                    db.trackDao().upsertTrack(track)
                    newTracks.add(track)
                    added++
                    if (!embeddedLrc.isNullOrBlank()) {
                        db.lyricsDao().upsertLyrics(
                            LyricsEntity(
                                trackId = track.id,
                                lrcText = embeddedLrc,
                                isEnhanced = embeddedLrc.contains("<"),
                                source = "EMBEDDED",
                                trustExactTiming = true
                            )
                        )
                    }
                } else {
                    skippedCounter.incrementAndGet()
                }
            } else {
                skippedCounter.incrementAndGet()
            }
        }
        ensureShelfItemsForTracks(newTracks)

        // Pair all sibling .lrc/.txt/.srt files (for both newly imported and existing tracks)
        if (siblingLrcByTrackUri.isNotEmpty()) {
            val allTracksByUri = db.trackDao().getAllTracksOnce().associateBy { it.uriString }
            val existingLyrics = db.lyricsDao().getAllLyricsOnce().associateBy { it.trackId }
            siblingLrcByTrackUri.forEach { (uriStr, lrcFile) ->
                val trk = allTracksByUri[uriStr] ?: return@forEach
                val rawText = readTextFileWithBomDetection(lrcFile) ?: return@forEach
                val lrcText = if (lrcFile.extension.equals("srt", ignoreCase = true)) {
                    convertSrtToLrc(rawText)
                } else rawText
                if (lrcText.isNotBlank()) {
                    val prev = existingLyrics[trk.id]
                    db.lyricsDao().upsertLyrics(
                        LyricsEntity(
                            trackId = trk.id,
                            lrcText = lrcText,
                            isEnhanced = lrcText.contains("<"),
                            offsetMs = prev?.offsetMs ?: 0L,
                            translationText = prev?.translationText ?: "",
                            source = "LOCAL_SIDECAR",
                            trustExactTiming = true
                        )
                    )
                }
            }
        }

        added to skippedCounter.get()
        }
    }

    private fun findMatchingSiblingLrcFile(
        audioFile: File,
        trackTitle: String,
        trackArtist: String
    ): File? {
        val parent = audioFile.parentFile ?: return null
        val baseName = audioFile.nameWithoutExtension
        val candidateDirs = listOfNotNull(
            parent,
            File(parent, "Lyrics"),
            File(parent, "lyrics"),
            File(parent, "lrc"),
            File(parent, "LRC"),
            parent.parentFile?.let { File(it, "Lyrics") },
            parent.parentFile?.let { File(it, "lyrics") }
        ).distinct().filter { it.exists() && it.isDirectory }

        val candidateBaseNames = buildList {
            add(baseName)
            if (trackTitle.isNotBlank()) add(trackTitle.trim())
            if (trackArtist.isNotBlank() && trackTitle.isNotBlank()) {
                add("${trackArtist.trim()} - ${trackTitle.trim()}")
                add("${trackTitle.trim()} - ${trackArtist.trim()}")
            }
        }.distinct()

        for (dir in candidateDirs) {
            for (cand in candidateBaseNames) {
                for (ext in listOf("lrc", "LRC", "srt", "txt")) {
                    val exact = File(dir, "$cand.$ext")
                    if (exact.exists() && exact.isFile && exact.canRead()) {
                        return exact
                    }
                }
            }
        }

        fun norm(s: String): String = s.lowercase(Locale.US).replace(Regex("[^a-z0-9\\u00C0-\\uFFFF]"), "")
        val targetNorms = candidateBaseNames.map { norm(it) }.filter { it.length >= 3 }.toSet()
        if (targetNorms.isEmpty()) return null

        for (dir in candidateDirs.take(3)) {
            val files = runCatching { dir.listFiles() }.getOrNull() ?: continue
            val match = files.firstOrNull { f ->
                f.isFile && f.canRead() &&
                    SUPPORTED_LYRIC_EXTENSIONS.contains(f.extension.lowercase(Locale.US)) &&
                    targetNorms.contains(norm(f.nameWithoutExtension))
            }
            if (match != null) return match
        }
        return null
    }

    suspend fun autoPairDeviceLrcFiles(): Int = withContext(Dispatchers.IO) {
        val lrcUriMap = mutableMapOf<String, Uri>()
        val lrcFileMap = mutableMapOf<String, File>()

        runCatching {
            val filesUri = MediaStore.Files.getContentUri("external")
            val projection = arrayOf(
                MediaStore.Files.FileColumns._ID,
                MediaStore.Files.FileColumns.DISPLAY_NAME,
                MediaStore.Files.FileColumns.DATA
            )
            val selection = "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE '%.lrc' OR " +
                "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE '%.LRC' OR " +
                "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE '%.srt'"
            context.contentResolver.query(filesUri, projection, selection, null, null)?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
                val nameCol = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
                val dataCol = c.getColumnIndex(MediaStore.Files.FileColumns.DATA)
                while (c.moveToNext()) {
                    val id = c.getLong(idCol)
                    val name = c.getString(nameCol) ?: continue
                    val base = name.substringBeforeLast('.').trim()
                    if (base.isEmpty()) continue
                    val uri = ContentUris.withAppendedId(filesUri, id)
                    lrcUriMap[base] = uri
                    if (dataCol >= 0) {
                        val path = c.getString(dataCol)
                        if (!path.isNullOrBlank()) {
                            val f = File(path)
                            if (f.exists() && f.canRead()) lrcFileMap[base] = f
                        }
                    }
                }
            }
        }

        var count = 0
        if (lrcFileMap.isNotEmpty()) {
            count += pairLrcFileMapToTracks(lrcFileMap)
        }
        if (lrcUriMap.isNotEmpty()) {
            count += pairLrcUriMapToTracks(lrcUriMap)
        }
        count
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
            val (added, skipped) = scanDeviceMediaStore(onProgress = onProgress)
            totalAdded += added
            totalSkipped += skipped
            lrcPaired += autoPairDeviceLrcFiles()
        }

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
                    lrcPaired += pairLrcUriMapToTracks(lrcMap)
                }
            }
        }

        AutoDiscoveryResult(totalAdded, lrcPaired, totalSkipped)
    }

    private suspend fun pairLrcFileMapToTracks(lrcMap: Map<String, File>): Int {
        if (lrcMap.isEmpty()) return 0
        val tracks = db.trackDao().getAllTracksOnce()
        val existingLyrics = db.lyricsDao().getAllLyricsOnce().associateBy { it.trackId }
        var pairedCount = 0

        fun norm(s: String): String = s.lowercase(Locale.US).replace(Regex("[^a-z0-9\\u00C0-\\uFFFF]"), "")
        val normalizedLrc = lrcMap.entries.map { norm(it.key) to it.value }

        for (track in tracks) {
            val fileBaseNorm = norm(resolveDisplayName(Uri.parse(track.uriString)).substringBeforeLast('.'))
            val titleNorm = norm(track.title)
            val artistTitleNorm = norm("${track.artist}${track.title}")
            val titleArtistNorm = norm("${track.title}${track.artist}")

            val matchFile = normalizedLrc.firstOrNull { (keyNorm, _) ->
                keyNorm.isNotEmpty() && (
                    keyNorm == fileBaseNorm ||
                        keyNorm == titleNorm ||
                        keyNorm == artistTitleNorm ||
                        keyNorm == titleArtistNorm ||
                        (titleNorm.length >= 4 && keyNorm.contains(titleNorm)) ||
                        (keyNorm.length >= 4 && fileBaseNorm.contains(keyNorm))
                    )
            }?.second ?: continue

            val rawText = readTextFileWithBomDetection(matchFile) ?: continue
            val lrcText = if (matchFile.extension.equals("srt", ignoreCase = true)) {
                convertSrtToLrc(rawText)
            } else rawText

            if (lrcText.isNotBlank()) {
                val prev = existingLyrics[track.id]
                db.lyricsDao().upsertLyrics(
                    LyricsEntity(
                        trackId = track.id,
                        lrcText = lrcText,
                        isEnhanced = lrcText.contains("<"),
                        offsetMs = prev?.offsetMs ?: 0L,
                        translationText = prev?.translationText ?: "",
                        source = "LOCAL_SIDECAR",
                        trustExactTiming = true
                    )
                )
                pairedCount++
            }
        }
        return pairedCount
    }

    private suspend fun pairLrcUriMapToTracks(lrcMap: Map<String, Uri>): Int {
        if (lrcMap.isEmpty()) return 0
        val tracks = db.trackDao().getAllTracksOnce()
        val existingLyrics = db.lyricsDao().getAllLyricsOnce().associateBy { it.trackId }
        var pairedCount = 0

        fun norm(s: String): String = s.lowercase(Locale.US).replace(Regex("[^a-z0-9\\u00C0-\\uFFFF]"), "")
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

            val rawText = readUriTextWithBomDetection(matchUri) ?: continue
            val lrcText = if (srtTimestampRegex.containsMatchIn(rawText)) convertSrtToLrc(rawText) else rawText
            if (lrcText.isNotBlank()) {
                val prev = existingLyrics[track.id]
                db.lyricsDao().upsertLyrics(
                    LyricsEntity(
                        trackId = track.id,
                        lrcText = lrcText,
                        isEnhanced = lrcText.contains("<"),
                        offsetMs = prev?.offsetMs ?: 0L,
                        translationText = prev?.translationText ?: "",
                        source = "LOCAL_SIDECAR",
                        trustExactTiming = true
                    )
                )
                pairedCount++
            }
        }
        return pairedCount
    }

    private fun convertSrtToLrc(srt: String): String {
        val sb = StringBuilder()
        val blocks = srt.replace("\r\n", "\n").split(Regex("\n{2,}"))
        for (block in blocks) {
            val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
            val tsLineIdx = lines.indexOfFirst { srtTimestampRegex.containsMatchIn(it) }
            if (tsLineIdx < 0) continue
            val m = srtTimestampRegex.find(lines[tsLineIdx]) ?: continue
            val hrs = m.groupValues[1].toLongOrNull() ?: 0L
            val mins = m.groupValues[2].toLongOrNull() ?: 0L
            val secs = m.groupValues[3].toLongOrNull() ?: 0L
            val ms = m.groupValues[4].toLongOrNull() ?: 0L
            val totalMin = hrs * 60L + mins
            val centis = (ms / 10L).coerceIn(0L, 99L)
            val text = lines.drop(tsLineIdx + 1).joinToString(" ").replace(Regex("<[^>]+>"), "").trim()
            if (text.isNotBlank()) {
                sb.append(String.format(Locale.US, "[%02d:%02d.%02d]%s\n", totalMin, secs, centis, text))
            }
        }
        return sb.toString().trim()
    }

    private fun readTextFileWithBomDetection(file: File): String? = runCatching {
        if (!file.exists() || !file.canRead() || file.length() > 2_000_000L) return@runCatching null
        decodeBytesWithCharsetDetection(file.readBytes())
    }.getOrNull()

    private fun readUriTextWithBomDetection(uri: Uri): String? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val bytes = stream.readBytes()
            if (bytes.isEmpty() || bytes.size > 2_000_000) return@runCatching null
            decodeBytesWithCharsetDetection(bytes)
        }
    }.getOrNull()

    private fun decodeBytesWithCharsetDetection(bytes: ByteArray): String? {
        if (bytes.isEmpty()) return null
        val text = when {
            bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte() ->
                String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
            bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte() ->
                String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
            bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte() ->
                String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
            else -> {
                val utf8 = String(bytes, Charsets.UTF_8)
                if (utf8.contains('\uFFFD')) String(bytes, Charset.forName("Windows-1252")) else utf8
            }
        }
        return text.trim().takeIf { it.isNotBlank() }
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
        lrcOut: MutableMap<String, Uri>,
        folderCoversOut: MutableMap<String, Uri> = mutableMapOf()
    ) {
        runCatching {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
            val rootLabel = resolveDisplayName(treeUri).ifBlank { "Local Folder" }
            collectRecursive(treeUri, childrenUri, rootLabel, audioOut, lrcOut, folderCoversOut, depth = 0)
        }
    }

    private fun collectRecursive(
        rootTreeUri: Uri,
        childrenUri: Uri,
        currentDirLabel: String,
        audioOut: MutableList<Uri>,
        lrcOut: MutableMap<String, Uri>,
        folderCoversOut: MutableMap<String, Uri>,
        depth: Int
    ) {
        if (depth > 12) return
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
        runCatching {
            var preferredCoverInDir: Uri? = null
            var fallbackImageInDir: Uri? = null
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
                        val lowerDir = name.lowercase(Locale.US)
                        if (lowerDir !in setOf("alarms", "notifications", "ringtones", "ui", "system", ".cache", ".trash")) {
                            val sub = DocumentsContract.buildChildDocumentsUriUsingTree(rootTreeUri, docId)
                            collectRecursive(rootTreeUri, sub, name.ifBlank { currentDirLabel }, audioOut, lrcOut, folderCoversOut, depth + 1)
                        }
                    } else {
                        val ext = name.substringAfterLast('.', "").lowercase(Locale.US)
                        if (mime.startsWith("audio/") || SUPPORTED_AUDIO_EXTENSIONS.contains(ext)) {
                            if (!TrackSanitizer.isGarbageFilePath(docUri.path, name)) {
                                audioOut.add(docUri)
                            }
                        } else if (SUPPORTED_LYRIC_EXTENSIONS.contains(ext)) {
                            val base = name.substringBeforeLast('.').trim()
                            if (base.isNotEmpty()) {
                                lrcOut[base] = docUri
                            }
                        } else if (mime.startsWith("image/") || ext in setOf("jpg", "jpeg", "png", "webp")) {
                            val low = name.lowercase(Locale.US)
                            val isNamedCover = low.startsWith("cover") || low.startsWith("folder") ||
                                low.startsWith("front") || low.startsWith("album") || low.startsWith("artwork")
                            if (isNamedCover && preferredCoverInDir == null) {
                                preferredCoverInDir = docUri
                            } else if (fallbackImageInDir == null) {
                                fallbackImageInDir = docUri
                            }
                        }
                    }
                }
            }
            val chosenCover = preferredCoverInDir ?: fallbackImageInDir
            if (chosenCover != null && currentDirLabel.isNotBlank()) {
                folderCoversOut[currentDirLabel] = chosenCover
            }
        }
    }

    private fun extractTrackAndEmbeddedLyricsFromUri(
        uri: Uri,
        displayName: String,
        folderLabel: String,
        hints: Map<String, String> = emptyMap()
    ): Pair<TrackEntity, String?>? {
        val id = "trk_${UUID.randomUUID().toString().take(12)}"
        val retriever = MediaMetadataRetriever()
        val rawBaseName = displayName.substringBeforeLast('.').trim()
        var title = hints["title"]?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: rawBaseName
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
        var codec = displayName.substringAfterLast('.', "AUDIO").uppercase(Locale.US)
        var artPath: String? = null
        var mmrComposer: String? = null
        var mmrAlbumArtist: String? = null

        val retrieved = runCatching {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }?.let { title = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }?.let { artist = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.takeIf { it.isNotBlank() }?.let { album = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)?.takeIf { it.isNotBlank() }?.let { genre = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)?.toIntOrNull()?.takeIf { it > 1900 }?.let { year = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_COMPOSER)?.takeIf { it.isNotBlank() }?.let { mmrComposer = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST)?.takeIf { it.isNotBlank() }?.let { mmrAlbumArtist = it }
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
            val embeddedBytes = retriever.embeddedPicture
            embeddedBytes?.let { bytes ->
                val coversDir = File(context.filesDir, "covers").apply { mkdirs() }
                val outFile = File(coversDir, "${id}_hd.jpg")
                runCatching {
                    val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                    if (maxDim in 1..2048 && bytes.size <= 4_500_000) {
                        // Preserve native embedded cover bytes losslessly without blurry downsampling
                        FileOutputStream(outFile).use { fos -> fos.write(bytes) }
                        artPath = Uri.fromFile(outFile).toString()
                    } else {
                        com.example.orng.audio.BounzeSafeBitmap.decodeByteArray(bytes, 1440)?.let { bmp ->
                            FileOutputStream(outFile).use { fos ->
                                bmp.compress(Bitmap.CompressFormat.JPEG, 95, fos)
                            }
                            bmp.recycle()
                            artPath = Uri.fromFile(outFile).toString()
                        }
                    }
                }
            }
        }
        runCatching { retriever.release() }

        // Fast 5-format binary header parser (FLAC, ID3v2, MP4/M4A, WAV RIFF INFO, OGG Vorbis)
        // Run BEFORE folder cover registration so `album` has the real album tag
        val richTags = parseRichBinaryTags(uri)
        richTags.title?.let { if (title == rawBaseName || title == "Untitled") title = it }
        richTags.artist?.let { if (artist == "Unknown Artist") artist = it }
        richTags.album?.let { if (album == "Imported Collection" || album == "Device Library") album = it }
        richTags.genre?.let { if (genre == "Local Audio") genre = it }
        richTags.year?.takeIf { it > 1900 }?.let { year = it }
        richTags.trackNumber?.let { if (trackNum <= 0) trackNum = it }
        richTags.discNumber?.let { discNumber = it }

        // Folder artwork detection (cover.jpg / folder.jpg / front.jpg / album.jpg or any image in album folder).
        // Registers folder cover for Album/CD views while keeping each track's individual embedded artUri
        val rawPath = hints["path"]
        if (!rawPath.isNullOrBlank()) {
            findFolderCoverArt(File(rawPath).parentFile)?.let { coverFile ->
                val cachedFolderUri = AlbumFolderCoverRegistry.registerFolderCoverFile(
                    context = context,
                    folderLabel = folderLabel,
                    albumName = album,
                    sourceFile = coverFile
                )
                if (artPath == null && !cachedFolderUri.isNullOrBlank()) {
                    artPath = cachedFolderUri
                }
            }
        }

        // Smart filename fallback ("01. Artist - Song Title") when artist tag is still Unknown
        if (artist == "Unknown Artist") {
            val stripped = rawBaseName.replace(leadingTrackRegex, "").trim()
            val dashSplit = stripped.split(" - ", " — ", " – ", limit = 2)
            if (dashSplit.size == 2 && dashSplit[0].isNotBlank() && dashSplit[1].isNotBlank()) {
                artist = dashSplit[0].trim()
                if (title == rawBaseName || title == "Untitled") {
                    title = dashSplit[1].trim()
                }
            }
        }

        if (trackNum <= 0) {
            trackNum = leadingTrackRegex.find(displayName)?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?: leadingTrackRegex.find(title)?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?: 1
        }

        // Fast MediaExtractor format inspection (zero seeking -> ~1ms per track!)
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
        val estBpm = richTags.bpm?.takeIf { it in 55..220 } ?: (80 + abs(title.hashCode()) % 56)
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

        val entity = TrackEntity(
            id = id,
            uriString = uri.toString(),
            isDemo = false,
            title = title,
            artist = artist,
            album = album,
            albumArtist = (richTags.albumArtist ?: mmrAlbumArtist).orEmpty(),
            composer = (richTags.composer ?: mmrComposer).orEmpty(),
            producer = richTags.producer.orEmpty(),
            lyricist = richTags.lyricist.orEmpty(),
            arranger = richTags.arranger.orEmpty(),
            engineer = richTags.engineer.orEmpty(),
            releaseDate = richTags.releaseDate.orEmpty(),
            musicalKey = richTags.musicalKey.orEmpty(),
            distributor = richTags.label.orEmpty(),
            isrc = richTags.isrc.orEmpty(),
            copyright = richTags.copyright.orEmpty(),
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
            linerNotes = richTags.comment.orEmpty(),
            folderLabel = folderLabel
        )
        return entity to richTags.embeddedLyrics?.takeIf { it.isNotBlank() }
    }

    private fun findFolderCoverArt(folder: File?): File? {
        if (folder == null || !folder.exists() || !folder.isDirectory) return null
        val files = folder.listFiles() ?: return null
        val preferredNames = setOf(
            "cover.jpg", "cover.jpeg", "cover.png", "cover.webp",
            "folder.jpg", "folder.jpeg", "folder.png", "folder.webp",
            "front.jpg", "front.jpeg", "front.png", "front.webp",
            "album.jpg", "album.jpeg", "album.png", "album.webp",
            "albumart.jpg", "albumart.jpeg", "albumart.png", "albumartsmall.jpg",
            "artwork.jpg", "artwork.jpeg", "artwork.png", "artwork.webp"
        )
        // Exact priority match (case-insensitive)
        val byLower = files.filter { it.isFile && it.canRead() && it.length() in 1024L..16_000_000L }
            .associateBy { it.name.lowercase(Locale.US) }
        for (target in preferredNames) {
            byLower[target]?.let { return it }
        }
        // Fuzzy fallback: any image whose filename starts with cover / folder / front / album
        return files.firstOrNull { f ->
            if (!f.isFile || !f.canRead() || f.length() !in 1024L..16_000_000L) return@firstOrNull false
            val low = f.name.lowercase(Locale.US)
            val isImg = low.endsWith(".jpg") || low.endsWith(".jpeg") || low.endsWith(".png") || low.endsWith(".webp")
            isImg && (low.startsWith("cover") || low.startsWith("folder") || low.startsWith("front") || low.startsWith("album"))
        }
    }

    /**
     * Parses FLAC VORBIS_COMMENT blocks, ID3v2.3/2.4 frames (including USLT lyrics),
     * MP4/M4A iTunes atoms, WAV RIFF INFO chunks, and OGG Vorbis comment headers.
     */
    private fun parseRichBinaryTags(uri: Uri): RichFileTags = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val maxHeader = 131_072 // Fast 128 KB header read
            val buf = ByteArray(maxHeader)
            var readTotal = 0
            while (readTotal < maxHeader) {
                val n = stream.read(buf, readTotal, maxHeader - readTotal)
                if (n <= 0) break
                readTotal += n
            }
            if (readTotal < 16) return@runCatching RichFileTags()

            // 1. FLAC ("fLaC")
            if (buf[0] == 'f'.code.toByte() && buf[1] == 'L'.code.toByte() &&
                buf[2] == 'a'.code.toByte() && buf[3] == 'C'.code.toByte()
            ) {
                return@runCatching parseFlacVorbisComments(buf, readTotal)
            }

            // 2. ID3v2 ("ID3")
            if (buf[0] == 'I'.code.toByte() && buf[1] == 'D'.code.toByte() && buf[2] == '3'.code.toByte()) {
                return@runCatching parseId3v2Frames(buf, readTotal)
            }

            // 3. MP4 / M4A / ALAC ("....ftyp")
            if (readTotal >= 12 &&
                buf[4] == 'f'.code.toByte() && buf[5] == 't'.code.toByte() &&
                buf[6] == 'y'.code.toByte() && buf[7] == 'p'.code.toByte()
            ) {
                return@runCatching parseMp4Atoms(buf, readTotal)
            }

            // 4. WAV ("RIFF....WAVE")
            if (buf[0] == 'R'.code.toByte() && buf[1] == 'I'.code.toByte() &&
                buf[2] == 'F'.code.toByte() && buf[3] == 'F'.code.toByte() &&
                buf[8] == 'W'.code.toByte() && buf[9] == 'A'.code.toByte()
            ) {
                return@runCatching parseWavRiffInfo(buf, readTotal)
            }

            // 5. OGG ("OggS")
            if (buf[0] == 'O'.code.toByte() && buf[1] == 'g'.code.toByte() &&
                buf[2] == 'g'.code.toByte() && buf[3] == 'S'.code.toByte()
            ) {
                return@runCatching parseOggVorbisComments(buf, readTotal)
            }

            RichFileTags()
        } ?: RichFileTags()
    }.getOrDefault(RichFileTags())

    private fun parseFlacVorbisComments(buf: ByteArray, len: Int): RichFileTags {
        val map = mutableMapOf<String, String>()
        var pos = 4
        while (pos + 4 <= len) {
            val header = buf[pos].toInt() and 0xFF
            val isLast = (header and 0x80) != 0
            val blockType = header and 0x7F
            val blockLen = ((buf[pos + 1].toInt() and 0xFF) shl 16) or
                ((buf[pos + 2].toInt() and 0xFF) shl 8) or
                (buf[pos + 3].toInt() and 0xFF)
            pos += 4
            if (blockType == 4 && pos + blockLen <= len) {
                parseVorbisCommentBlock(buf, pos, pos + blockLen, map)
                break
            }
            pos += blockLen
            if (isLast) break
        }
        return vorbisMapToRichTags(map)
    }

    private fun parseOggVorbisComments(buf: ByteArray, len: Int): RichFileTags {
        val map = mutableMapOf<String, String>()
        val limit = minOf(len - 12, 16_384)
        for (i in 0 until limit) {
            if (buf[i] == 3.toByte() && buf[i + 1] == 'v'.code.toByte() &&
                buf[i + 2] == 'o'.code.toByte() && buf[i + 3] == 'r'.code.toByte() &&
                buf[i + 4] == 'b'.code.toByte() && buf[i + 5] == 'i'.code.toByte() &&
                buf[i + 6] == 's'.code.toByte()
            ) {
                parseVorbisCommentBlock(buf, i + 7, len, map)
                break
            }
            if (buf[i] == 'O'.code.toByte() && buf[i + 1] == 'p'.code.toByte() &&
                buf[i + 2] == 'u'.code.toByte() && buf[i + 3] == 's'.code.toByte() &&
                buf[i + 4] == 'T'.code.toByte() && buf[i + 5] == 'a'.code.toByte() &&
                buf[i + 6] == 'g'.code.toByte() && buf[i + 7] == 's'.code.toByte()
            ) {
                parseVorbisCommentBlock(buf, i + 8, len, map)
                break
            }
        }
        return vorbisMapToRichTags(map)
    }

    private fun parseVorbisCommentBlock(buf: ByteArray, start: Int, end: Int, out: MutableMap<String, String>) {
        var p = start
        if (p + 4 > end) return
        val vendorLen = readLeInt(buf, p)
        p += 4 + vendorLen.coerceAtLeast(0)
        if (p + 4 > end) return
        val commentCount = readLeInt(buf, p).coerceIn(0, 512)
        p += 4
        for (i in 0 until commentCount) {
            if (p + 4 > end) break
            val cLen = readLeInt(buf, p)
            p += 4
            if (cLen <= 0 || p + cLen > end) break
            val entry = String(buf, p, cLen, Charsets.UTF_8)
            p += cLen
            val eq = entry.indexOf('=')
            if (eq > 0) {
                val k = entry.substring(0, eq).trim().uppercase(Locale.US)
                val v = entry.substring(eq + 1).trim()
                if (v.isNotBlank() && !out.containsKey(k)) {
                    out[k] = v
                }
            }
        }
    }

    private fun vorbisMapToRichTags(map: Map<String, String>): RichFileTags {
        val rawDate = map["DATE"] ?: map["YEAR"] ?: map["ORIGINALDATE"]
        return RichFileTags(
            title = map["TITLE"],
            artist = map["ARTIST"],
            album = map["ALBUM"],
            albumArtist = map["ALBUMARTIST"] ?: map["ALBUM_ARTIST"],
            genre = map["GENRE"],
            year = rawDate?.take(4)?.toIntOrNull(),
            releaseDate = rawDate?.take(10),
            trackNumber = map["TRACKNUMBER"]?.substringBefore('/')?.toIntOrNull(),
            discNumber = map["DISCNUMBER"]?.substringBefore('/'),
            bpm = map["BPM"]?.toFloatOrNull()?.toInt(),
            composer = map["COMPOSER"] ?: map["WRITER"],
            producer = map["PRODUCER"],
            lyricist = map["LYRICIST"],
            arranger = map["ARRANGER"],
            engineer = map["ENGINEER"] ?: map["MIXER"],
            musicalKey = map["INITIALKEY"] ?: map["KEY"],
            isrc = map["ISRC"],
            label = map["LABEL"] ?: map["PUBLISHER"] ?: map["ORGANIZATION"] ?: map["DISTRIBUTOR"],
            copyright = map["COPYRIGHT"],
            comment = map["COMMENT"] ?: map["DESCRIPTION"],
            embeddedLyrics = map["LYRICS"] ?: map["UNSYNCEDLYRICS"] ?: map["SYNCEDLYRICS"]
        )
    }

    private fun parseWavRiffInfo(buf: ByteArray, len: Int): RichFileTags {
        val map = mutableMapOf<String, String>()
        var pos = 12
        while (pos + 8 <= len) {
            val chunkId = String(buf, pos, 4, Charsets.ISO_8859_1)
            val chunkSize = readLeInt(buf, pos + 4).coerceAtLeast(0)
            pos += 8
            if (chunkId == "LIST" && pos + 4 <= len) {
                val listType = String(buf, pos, 4, Charsets.ISO_8859_1)
                if (listType == "INFO") {
                    var p = pos + 4
                    val listEnd = minOf(len, pos + chunkSize)
                    while (p + 8 <= listEnd) {
                        val subId = String(buf, p, 4, Charsets.ISO_8859_1)
                        val subSize = readLeInt(buf, p + 4).coerceAtLeast(0)
                        p += 8
                        if (subSize > 0 && p + subSize <= listEnd) {
                            val v = String(buf, p, subSize, Charsets.UTF_8).replace("\u0000", "").trim()
                            if (v.isNotBlank()) map[subId] = v
                        }
                        p += subSize + (subSize and 1)
                    }
                    break
                }
            }
            if (chunkId == "data") break
            pos += chunkSize + (chunkSize and 1)
        }
        val rawDate = map["ICRD"]
        return RichFileTags(
            title = map["INAM"],
            artist = map["IART"],
            album = map["IPRD"],
            genre = map["IGNR"],
            year = rawDate?.take(4)?.toIntOrNull(),
            releaseDate = rawDate?.take(10),
            trackNumber = map["ITRK"]?.toIntOrNull(),
            copyright = map["ICOP"],
            comment = map["ICMT"]
        )
    }

    private fun parseId3v2Frames(buf: ByteArray, len: Int): RichFileTags {
        val map = mutableMapOf<String, String>()
        var usltLyrics: String? = null
        val majorVer = buf[3].toInt() and 0xFF
        val tagSize = ((buf[6].toInt() and 0x7F) shl 21) or
            ((buf[7].toInt() and 0x7F) shl 14) or
            ((buf[8].toInt() and 0x7F) shl 7) or
            (buf[9].toInt() and 0x7F)
        val limit = minOf(len, 10 + tagSize)
        var pos = 10
        while (pos + 10 <= limit) {
            val frameId = String(buf, pos, 4, Charsets.ISO_8859_1)
            if (frameId[0] == '\u0000' || !frameId.all { it.isLetterOrDigit() }) break
            val frameSize = if (majorVer >= 4) {
                ((buf[pos + 4].toInt() and 0x7F) shl 21) or
                    ((buf[pos + 5].toInt() and 0x7F) shl 14) or
                    ((buf[pos + 6].toInt() and 0x7F) shl 7) or
                    (buf[pos + 7].toInt() and 0x7F)
            } else {
                ((buf[pos + 4].toInt() and 0xFF) shl 24) or
                    ((buf[pos + 5].toInt() and 0xFF) shl 16) or
                    ((buf[pos + 6].toInt() and 0xFF) shl 8) or
                    (buf[pos + 7].toInt() and 0xFF)
            }
            pos += 10
            if (frameSize <= 1 || pos + frameSize > limit) break
            if (frameId.startsWith("T") && frameId != "TXXX") {
                val enc = buf[pos].toInt() and 0xFF
                val charset = when (enc) {
                    1, 2 -> Charsets.UTF_16
                    3 -> Charsets.UTF_8
                    else -> Charsets.ISO_8859_1
                }
                val value = String(buf, pos + 1, frameSize - 1, charset)
                    .replace("\u0000", "")
                    .trim()
                if (value.isNotBlank() && !map.containsKey(frameId)) {
                    map[frameId] = value
                }
            } else if (frameId == "TXXX" && frameSize > 2) {
                val enc = buf[pos].toInt() and 0xFF
                val charset = when (enc) {
                    1, 2 -> Charsets.UTF_16
                    3 -> Charsets.UTF_8
                    else -> Charsets.ISO_8859_1
                }
                val rawTxxx = String(buf, pos + 1, frameSize - 1, charset)
                val nullIdx = rawTxxx.indexOf('\u0000')
                if (nullIdx > 0 && nullIdx + 1 < rawTxxx.length) {
                    val desc = rawTxxx.substring(0, nullIdx).trim().uppercase(Locale.US)
                    val value = rawTxxx.substring(nullIdx + 1).replace("\u0000", "").trim()
                    if (desc.isNotBlank() && value.isNotBlank()) {
                        map.putIfAbsent("TXXX:$desc", value)
                    }
                }
            } else if (frameId == "USLT" && usltLyrics == null && frameSize > 5) {
                val enc = buf[pos].toInt() and 0xFF
                val charset = when (enc) {
                    1, 2 -> Charsets.UTF_16
                    3 -> Charsets.UTF_8
                    else -> Charsets.ISO_8859_1
                }
                var textStart = pos + 4
                while (textStart < pos + frameSize && buf[textStart] != 0.toByte()) {
                    textStart++
                }
                while (textStart < pos + frameSize && buf[textStart] == 0.toByte()) {
                    textStart++
                }
                if (textStart < pos + frameSize) {
                    val rawLyrics = String(buf, textStart, (pos + frameSize) - textStart, charset)
                        .replace("\u0000", "")
                        .trim()
                    if (rawLyrics.isNotBlank()) usltLyrics = rawLyrics
                }
            }
            pos += frameSize
        }
        val rawDate = map["TDRC"] ?: map["TYER"]
        return RichFileTags(
            title = map["TIT2"],
            artist = map["TPE1"],
            album = map["TALB"],
            albumArtist = map["TPE2"],
            genre = map["TCON"],
            year = rawDate?.take(4)?.toIntOrNull(),
            releaseDate = rawDate?.take(10),
            trackNumber = map["TRCK"]?.substringBefore('/')?.toIntOrNull(),
            discNumber = map["TPOS"]?.substringBefore('/'),
            bpm = map["TBPM"]?.toFloatOrNull()?.toInt(),
            composer = map["TCOM"],
            producer = map["TXXX:PRODUCER"] ?: map["TIPL"] ?: map["TMCL"],
            lyricist = map["TEXT"] ?: map["TXXX:LYRICIST"],
            arranger = map["TPE4"] ?: map["TXXX:ARRANGER"],
            engineer = map["TXXX:ENGINEER"] ?: map["TXXX:MIXER"],
            musicalKey = map["TKEY"] ?: map["TXXX:KEY"] ?: map["TXXX:INITIALKEY"],
            isrc = map["TSRC"],
            label = map["TPUB"],
            copyright = map["TCOP"],
            embeddedLyrics = usltLyrics
        )
    }

    private fun parseMp4Atoms(buf: ByteArray, len: Int): RichFileTags {
        val map = mutableMapOf<String, String>()
        val atomNames = setOf("©nam", "©ART", "aART", "©alb", "©gen", "©day", "©wrt", "©lyr", "cprt", "soal")
        for (i in 0 until len - 24) {
            val tag = String(buf, i, 4, Charsets.ISO_8859_1)
            if (atomNames.contains(tag)) {
                val dataIdx = i + 8
                if (dataIdx + 12 <= len &&
                    buf[dataIdx] == 'd'.code.toByte() &&
                    buf[dataIdx + 1] == 'a'.code.toByte() &&
                    buf[dataIdx + 2] == 't'.code.toByte() &&
                    buf[dataIdx + 3] == 'a'.code.toByte()
                ) {
                    val atomSize = ((buf[i - 4].toInt() and 0xFF) shl 24) or
                        ((buf[i - 3].toInt() and 0xFF) shl 16) or
                        ((buf[i - 2].toInt() and 0xFF) shl 8) or
                        (buf[i - 1].toInt() and 0xFF)
                    val textStart = dataIdx + 12
                    val textLen = (atomSize - 24).coerceIn(0, (len - textStart).coerceAtLeast(0))
                    if (textLen > 0) {
                        val value = String(buf, textStart, textLen, Charsets.UTF_8).replace("\u0000", "").trim()
                        if (value.isNotBlank() && !map.containsKey(tag)) {
                            map[tag] = value
                        }
                    }
                }
            }
        }
        val rawDate = map["©day"]
        return RichFileTags(
            title = map["©nam"],
            artist = map["©ART"],
            album = map["©alb"],
            albumArtist = map["aART"],
            genre = map["©gen"],
            year = rawDate?.take(4)?.toIntOrNull(),
            releaseDate = rawDate?.take(10),
            composer = map["©wrt"],
            copyright = map["cprt"],
            embeddedLyrics = map["©lyr"]
        )
    }

    private fun readLeInt(buf: ByteArray, off: Int): Int =
        (buf[off].toInt() and 0xFF) or
            ((buf[off + 1].toInt() and 0xFF) shl 8) or
            ((buf[off + 2].toInt() and 0xFF) shl 16) or
            ((buf[off + 3].toInt() and 0xFF) shl 24)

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
}

/**
 * Persistent registry mapping album folders (e.g. `cover.jpg`, `folder.jpg`, `front.png`) to
 * app-private cached artwork URIs. Used by Album/CD/Bookshelf views to display the folder cover
 * as the album cover while keeping every individual track's own embedded `track.artUri` intact
 */
object AlbumFolderCoverRegistry {
    private val map = ConcurrentHashMap<String, String>()
    private val probedMisses = ConcurrentHashMap<String, Boolean>()
    @Volatile
    private var loadedFromDisk = false

    private fun ensureLoaded(context: Context) {
        if (loadedFromDisk) return
        loadedFromDisk = true
        runCatching {
            val file = File(File(context.filesDir, "covers"), "folder_covers_map.json")
            if (!file.exists()) return
            val obj = JSONObject(file.readText())
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optString(k)
                if (k.isNotBlank() && v.isNotBlank()) {
                    val f = File(Uri.parse(v).path.orEmpty())
                    if (f.exists()) map[k] = v
                }
            }
        }
    }

    private fun persist(context: Context) {
        runCatching {
            val dir = File(context.filesDir, "covers").apply { mkdirs() }
            val obj = JSONObject()
            map.forEach { (k, v) -> obj.put(k, v) }
            File(dir, "folder_covers_map.json").writeText(obj.toString())
        }
    }

    fun registerFolderCoverFile(
        context: Context,
        folderLabel: String,
        albumName: String,
        sourceFile: File
    ): String? {
        ensureLoaded(context)
        if (!sourceFile.exists() || !sourceFile.canRead()) return null
        val coversDir = File(context.filesDir, "covers").apply { mkdirs() }
        val hash = abs(sourceFile.absolutePath.lowercase(Locale.US).hashCode())
        val cached = File(coversDir, "folder_hd_$hash.jpg")
        if (!cached.exists() || cached.length() < 1024L) {
            runCatching {
                val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                android.graphics.BitmapFactory.decodeFile(sourceFile.absolutePath, bounds)
                val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                if (maxDim in 1..2048 && sourceFile.length() <= 4_500_000L) {
                    sourceFile.copyTo(cached, overwrite = true)
                } else {
                    val bmp = com.example.orng.audio.BounzeSafeBitmap.decodeFile(sourceFile.absolutePath, 1440)
                    if (bmp != null) {
                        FileOutputStream(cached).use { fos ->
                            bmp.compress(Bitmap.CompressFormat.JPEG, 95, fos)
                        }
                        bmp.recycle()
                    } else {
                        sourceFile.copyTo(cached, overwrite = true)
                    }
                }
            }.onFailure { return null }
        }
        return storeMapping(context, folderLabel, albumName, Uri.fromFile(cached).toString())
    }

    /**
     * Copies a SAF or MediaStore image URI into app-private covers storage so Album/CD views
     * can display folder artwork reliably across app restarts & Android 10–15 Scoped Storage
     */
    fun registerFolderCoverUri(
        context: Context,
        folderLabel: String,
        albumName: String,
        imageUri: Uri
    ): String? {
        ensureLoaded(context)
        val coversDir = File(context.filesDir, "covers").apply { mkdirs() }
        val hash = abs(imageUri.toString().lowercase(Locale.US).hashCode())
        val cached = File(coversDir, "folder_hd_u_$hash.jpg")
        if (!cached.exists() || cached.length() < 1024L) {
            val saved = runCatching {
                context.contentResolver.openInputStream(imageUri)?.use { inp ->
                    val bmp = com.example.orng.audio.BounzeSafeBitmap.decodeStream(inp, 1440)
                    if (bmp != null) {
                        FileOutputStream(cached).use { fos ->
                            bmp.compress(Bitmap.CompressFormat.JPEG, 95, fos)
                        }
                        bmp.recycle()
                        true
                    } else false
                } ?: false
            }.getOrDefault(false)
            if (!saved) return null
        }
        return storeMapping(context, folderLabel, albumName, Uri.fromFile(cached).toString())
    }

    private fun storeMapping(
        context: Context,
        folderLabel: String,
        albumName: String,
        uriStr: String
    ): String {
        val cleanAlbum = albumName.trim().lowercase(Locale.US)
        val cleanFolder = folderLabel.trim().lowercase(Locale.US)
        if (cleanAlbum.isNotBlank() && cleanAlbum !in setOf("unknown album", "imported collection", "device library")) {
            map["a:$cleanAlbum"] = uriStr
            probedMisses.remove("a:$cleanAlbum")
        }
        // Only map folderLabel when it is a specific album folder (not top-level Music/Download)
        if (cleanFolder.isNotBlank() && cleanFolder !in setOf("local", "music", "download", "downloads", "audio", "songs", "imported")) {
            map["f:$cleanFolder"] = uriStr
            probedMisses.remove("f:$cleanFolder")
        }
        persist(context)
        return uriStr
    }

    private val preferredCoverNames = setOf(
        "cover.jpg", "cover.jpeg", "cover.png", "cover.webp",
        "folder.jpg", "folder.jpeg", "folder.png", "folder.webp",
        "front.jpg", "front.jpeg", "front.png", "front.webp",
        "album.jpg", "album.jpeg", "album.png", "album.webp",
        "albumart.jpg", "albumart.jpeg", "albumart.png", "albumartsmall.jpg",
        "artwork.jpg", "artwork.jpeg", "artwork.png", "artwork.webp"
    )

    private fun isNamedCoverFile(fileName: String): Boolean {
        val low = fileName.lowercase(Locale.US)
        if (low in preferredCoverNames) return true
        val isImg = low.endsWith(".jpg") || low.endsWith(".jpeg") || low.endsWith(".png") || low.endsWith(".webp")
        return isImg && (low.startsWith("cover") || low.startsWith("folder") || low.startsWith("front") || low.startsWith("album") || low.startsWith("artwork"))
    }

    suspend fun resolveForAlbum(context: Context, albumTracks: List<TrackEntity>): String? = withContext(Dispatchers.IO) {
        if (albumTracks.isEmpty()) return@withContext null
        ensureLoaded(context)
        val lead = albumTracks.first()
        val aKey = "a:${lead.album.trim().lowercase(Locale.US)}"
        val fKey = "f:${lead.folderLabel.trim().lowercase(Locale.US)}"
        // Prioritize exact album key FIRST before folder label to prevent shared-folder collisions
        map[aKey]?.let { return@withContext it }
        map[fKey]?.let { return@withContext it }

        for (trk in albumTracks.take(2)) {
            val uri = runCatching { Uri.parse(trk.uriString) }.getOrNull() ?: continue

            // Strategy 1: Android 10–15 Scoped Storage MediaStore.Images query matching RELATIVE_PATH
            if (uri.scheme == "content" && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val relPath = runCatching {
                    context.contentResolver.query(uri, arrayOf(MediaStore.Audio.Media.RELATIVE_PATH), null, null, null)?.use { c ->
                        if (c.moveToFirst()) c.getString(0) else null
                    }
                }.getOrNull()
                if (!relPath.isNullOrBlank()) {
                    val imgMatch = queryMediaStoreImageInRelativePath(context, relPath)
                    if (imgMatch != null) {
                        return@withContext registerFolderCoverUri(context, trk.folderLabel, trk.album, imgMatch)
                    }
                }
            }

            // Strategy 2: Direct File folder scan (prefers cover/folder/front/album OR any single image in an album subfolder)
            val parentDir: File? = when (uri.scheme) {
                "file" -> File(uri.path.orEmpty()).parentFile
                "content" -> runCatching {
                    context.contentResolver.query(uri, arrayOf(MediaStore.Audio.Media.DATA), null, null, null)?.use { c ->
                        if (c.moveToFirst()) {
                            val p = c.getString(0)
                            if (!p.isNullOrBlank()) File(p).parentFile else null
                        } else null
                    }
                }.getOrNull()
                else -> null
            }
            if (parentDir != null && parentDir.exists() && parentDir.isDirectory) {
                val imgFiles = parentDir.listFiles().orEmpty().filter { f ->
                    if (!f.isFile || !f.canRead() || f.length() !in 1024L..16_000_000L) return@filter false
                    val low = f.name.lowercase(Locale.US)
                    low.endsWith(".jpg") || low.endsWith(".jpeg") || low.endsWith(".png") || low.endsWith(".webp")
                }
                val exactMatch = imgFiles.firstOrNull { it.name.lowercase(Locale.US) in preferredCoverNames }
                    ?: imgFiles.firstOrNull { isNamedCoverFile(it.name) }
                    ?: imgFiles.singleOrNull() // If an album folder has 1 image (e.g. "MyAlbumCover.png"), use it!
                if (exactMatch != null) {
                    return@withContext registerFolderCoverFile(context, trk.folderLabel, trk.album, exactMatch)
                }
            }
        }
        null
    }

    private fun queryMediaStoreImageInRelativePath(context: Context, relativePath: String): Uri? = runCatching {
        val normalized = if (relativePath.endsWith("/")) relativePath else "$relativePath/"
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME
        )
        val selection = "${MediaStore.Images.Media.RELATIVE_PATH} = ?"
        val candidates = mutableListOf<Pair<Uri, String>>()
        context.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            arrayOf(normalized),
            null
        )?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            while (c.moveToNext()) {
                val id = c.getLong(idCol)
                val name = c.getString(nameCol) ?: ""
                val imgUri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                candidates.add(imgUri to name)
            }
        }
        if (candidates.isEmpty()) return@runCatching null
        candidates.firstOrNull { it.second.lowercase(Locale.US) in preferredCoverNames }?.first
            ?: candidates.firstOrNull { isNamedCoverFile(it.second) }?.first
            ?: if (candidates.size <= 2) candidates.first().first else null
    }.getOrNull()
}
