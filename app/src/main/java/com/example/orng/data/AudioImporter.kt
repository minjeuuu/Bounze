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
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.util.Locale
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
            "aiff", "aif", "webm", "alac", "wma", "ape", "wv", "dsf", "dff", "mka"
        )

        val SUPPORTED_LYRIC_EXTENSIONS = setOf("lrc", "txt", "srt")

        /**
         * Encodes detected credits into a structured metadata string so every field
         * (Album Artist, Composer, Producer, Distributor, ISRC, Copyright, Release Date)
         * can be displayed and edited in its own dedicated UI field rather than mixed into Notes.
         */
        fun encodeStructuredLinerNotes(credits: StructuredTrackCredits): String {
            val parts = mutableListOf<String>()
            if (credits.albumArtist.isNotBlank()) parts.add("Album Artist: ${credits.albumArtist.trim()}")
            if (credits.composer.isNotBlank()) parts.add("Composer: ${credits.composer.trim()}")
            if (credits.producer.isNotBlank()) parts.add("Producer: ${credits.producer.trim()}")
            if (credits.distributor.isNotBlank()) parts.add("Label: ${credits.distributor.trim()}")
            if (credits.isrc.isNotBlank()) parts.add("ISRC: ${credits.isrc.trim()}")
            if (credits.releaseDate.isNotBlank()) parts.add("Release Date: ${credits.releaseDate.trim()}")
            if (credits.copyright.isNotBlank()) parts.add("Copyright: ${credits.copyright.trim()}")
            if (credits.userNotes.isNotBlank()) parts.add("Notes: ${credits.userNotes.trim()}")
            return parts.joinToString(" · ")
        }

        /**
         * Parses a track's linerNotes string back into dedicated credit fields for the
         * Track Info & Tag Editor screens.
         */
        fun parseStructuredCredits(track: TrackEntity): StructuredTrackCredits {
            val raw = track.linerNotes.trim()
            if (raw.isBlank()) {
                return StructuredTrackCredits(albumArtist = track.artist)
            }
            var albumArtist = ""
            var composer = ""
            var producer = ""
            var distributor = ""
            var isrc = ""
            var copyright = ""
            var releaseDate = ""
            val freeNotes = mutableListOf<String>()

            raw.split(" · ").map { it.trim() }.filter { it.isNotBlank() }.forEach { token ->
                val colonIdx = token.indexOf(':')
                if (colonIdx > 0) {
                    val key = token.substring(0, colonIdx).trim().lowercase(Locale.US)
                    val value = token.substring(colonIdx + 1).trim()
                    when (key) {
                        "album artist", "albumartist" -> albumArtist = value
                        "composer", "writer", "lyricist" -> composer = value
                        "producer" -> producer = value
                        "label", "distributor", "publisher" -> distributor = value
                        "isrc" -> isrc = value
                        "copyright" -> copyright = value
                        "release date", "date", "released" -> releaseDate = value
                        "notes", "note", "comment" -> if (value.isNotBlank()) freeNotes.add(value)
                        else -> freeNotes.add(token)
                    }
                } else {
                    freeNotes.add(token)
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

    private val leadingTrackRegex = Regex("^\\s*(?:\\d{1,2}[-.])?(\\d{1,3})[\\s._\\-)]")

    private val excludedSystemFolders = setOf(
        "alarms", "notifications", "ringtones", "ui", "sounds", "system", "android"
    )

    suspend fun importDocumentUris(
        uris: List<Uri>,
        sourceLabel: String = "Imported Files",
        onProgress: (ImportProgress) -> Unit = {}
    ): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val existingTracks = db.trackDao().getAllTracksOnce()
        val existingUris = existingTracks.map { it.uriString }.toHashSet()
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
            val ext = displayName.substringAfterLast('.', "").lowercase(Locale.US)
            onProgress(ImportProgress(idx + 1, uris.size, displayName, skipped))

            if (SUPPORTED_LYRIC_EXTENSIONS.contains(ext)) {
                val base = displayName.substringBeforeLast('.').trim()
                if (base.isNotEmpty()) {
                    lrcMap[base] = uri
                }
            } else if (existingUris.contains(uri.toString())) {
                skipped++
            } else {
                val extracted = extractTrackAndEmbeddedLyricsFromUri(uri, displayName, sourceLabel)
                val track = extracted?.first
                val embeddedLrc = extracted?.second
                if (track != null && !TrackSanitizer.isGarbageTrack(track)) {
                    db.trackDao().upsertTrack(track)
                    existingUris.add(uri.toString())
                    newTracks.add(track)
                    added++

                    if (!embeddedLrc.isNullOrBlank()) {
                        db.lyricsDao().upsertLyrics(
                            LyricsEntity(
                                trackId = track.id,
                                lrcText = embeddedLrc,
                                isEnhanced = embeddedLrc.contains("<")
                            )
                        )
                    }
                } else {
                    skipped++
                }
            }
        }
        ensureShelfItemsForTracks(newTracks)
        if (lrcMap.isNotEmpty()) {
            pairLrcUriMapToTracks(lrcMap)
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
            pairLrcUriMapToTracks(lrcMap)
        }
        result
    }

    /**
     * Complete MediaStore + FileSystem Audio & .LRC Scanner:
     * 1. Scans ALL entries in MediaStore.Audio.Media (including Downloads & hi-res files where IS_MUSIC=0).
     * 2. Runs a secondary MediaStore.Files pass to catch any FLAC/WAV/OPUS/ALAC/OGG files missed by Audio index.
     * 3. Pairs matching .lrc/.txt files from the same folder, Lyrics/ subfolder, or parent Lyrics/ folder.
     */
    @Suppress("DEPRECATION")
    suspend fun scanDeviceMediaStore(
        onProgress: (ImportProgress) -> Unit = {}
    ): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val existingTracks = db.trackDao().getAllTracksOnce()
        val existingByUri = existingTracks.associateBy { it.uriString }
        val existingPaths = existingTracks.mapNotNull { tr ->
            runCatching { Uri.parse(tr.uriString).path }.getOrNull()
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

        // Pass 1: Full MediaStore.Audio.Media scan (do NOT restrict by IS_MUSIC != 0 so Downloads/FLAC/WAV are never skipped)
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

                    // Skip tiny UI/notification blips (< 3s) or system ringtone/alarm folders
                    if (durMs in 1L..2999L) continue
                    if (!rawPath.isNullOrBlank()) {
                        val lowerPath = rawPath.lowercase(Locale.US)
                        if (excludedSystemFolders.any { sys -> lowerPath.contains("/$sys/") }) continue
                        seenFilePaths.add(rawPath)

                        val audioFile = File(rawPath)
                        findMatchingSiblingLrcFile(audioFile, titleStr, artistStr)?.let { lrcFile ->
                            siblingLrcByTrackUri[uriStr] = lrcFile
                        }
                    }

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
                                "folder" to folderLabel
                            )
                        )
                    }
                }
            }
        }

        // Pass 2: Secondary MediaStore.Files scan for any audio formats missed by MediaStore.Audio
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

                    val rawPath = if (dataCol >= 0) c.getString(dataCol) else null
                    if (!rawPath.isNullOrBlank()) {
                        val lowerPath = rawPath.lowercase(Locale.US)
                        if (excludedSystemFolders.any { sys -> lowerPath.contains("/$sys/") }) continue
                        if (!seenFilePaths.add(rawPath)) continue
                    }

                    val fileId = c.getLong(idCol)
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
                            "folder" to folderLabel
                        )
                    )
                }
            }
        }

        var added = 0
        var skipped = 0
        val newTracks = mutableListOf<TrackEntity>()
        urisToProcess.forEachIndexed { idx, (uri, hints) ->
            val name = hints["name"] ?: "Track"
            val folder = hints["folder"] ?: "Device Music"
            onProgress(ImportProgress(idx + 1, urisToProcess.size, name, skipped))
            val extracted = extractTrackAndEmbeddedLyricsFromUri(uri, name, folder, hints)
            val track = extracted?.first
            val embeddedLrc = extracted?.second
            if (track != null && !TrackSanitizer.isGarbageTrack(track)) {
                db.trackDao().upsertTrack(track)
                newTracks.add(track)
                added++

                if (!embeddedLrc.isNullOrBlank()) {
                    db.lyricsDao().upsertLyrics(
                        LyricsEntity(
                            trackId = track.id,
                            lrcText = embeddedLrc,
                            isEnhanced = embeddedLrc.contains("<")
                        )
                    )
                }
            } else {
                skipped++
            }
        }
        ensureShelfItemsForTracks(newTracks)

        // Pair all sibling .lrc files (both for newly imported tracks AND existing tracks)
        if (siblingLrcByTrackUri.isNotEmpty()) {
            val allTracksByUri = db.trackDao().getAllTracksOnce().associateBy { it.uriString }
            val existingLyrics = db.lyricsDao().getAllLyricsOnce().associateBy { it.trackId }
            siblingLrcByTrackUri.forEach { (uriStr, lrcFile) ->
                val trk = allTracksByUri[uriStr] ?: return@forEach
                val lrcText = readTextFileWithBomDetection(lrcFile)
                if (!lrcText.isNullOrBlank()) {
                    val prev = existingLyrics[trk.id]
                    db.lyricsDao().upsertLyrics(
                        LyricsEntity(
                            trackId = trk.id,
                            lrcText = lrcText,
                            isEnhanced = lrcText.contains("<"),
                            offsetMs = prev?.offsetMs ?: 0L,
                            translationText = prev?.translationText ?: ""
                        )
                    )
                }
            }
        }

        added to skipped
    }

    /**
     * Searches the audio file's directory, `Lyrics/` / `lrc/` subfolders, and parent `Lyrics/` folder
     * for matching `.lrc` or `.txt` synced lyric files.
     */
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
                for (ext in listOf("lrc", "LRC", "txt")) {
                    val exact = File(dir, "$cand.$ext")
                    if (exact.exists() && exact.isFile && exact.canRead()) {
                        return exact
                    }
                }
            }
        }

        // Normalized fuzzy filename match in the immediate parent & Lyrics subfolder
        fun norm(s: String): String = s.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "")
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
            val selection = "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE '%.lrc' OR ${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE '%.LRC'"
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
            val (added, skipped) = scanDeviceMediaStore(onProgress)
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

            val lrcText = readTextFileWithBomDetection(matchFile)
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

            val lrcText = readUriTextWithBomDetection(matchUri)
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
        if (depth > 12) return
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
                        val lowerDir = name.lowercase(Locale.US)
                        if (!excludedSystemFolders.contains(lowerDir)) {
                            val sub = DocumentsContract.buildChildDocumentsUriUsingTree(rootTreeUri, docId)
                            collectRecursive(rootTreeUri, sub, audioOut, lrcOut, depth + 1)
                        }
                    } else {
                        val ext = name.substringAfterLast('.', "").lowercase(Locale.US)
                        if (mime.startsWith("audio/") || SUPPORTED_AUDIO_EXTENSIONS.contains(ext)) {
                            audioOut.add(docUri)
                        } else if (SUPPORTED_LYRIC_EXTENSIONS.contains(ext)) {
                            val base = name.substringBeforeLast('.').trim()
                            if (base.isNotEmpty()) {
                                lrcOut[base] = docUri
                            }
                        }
                    }
                }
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
            val embeddedBytes = retriever.embeddedPicture ?: extractEmbeddedArtFallback(uri)
            embeddedBytes?.let { bytes ->
                val coversDir = File(context.filesDir, "covers").apply { mkdirs() }
                val outFile = File(coversDir, "$id.jpg")
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.let { bmp ->
                    FileOutputStream(outFile).use { fos ->
                        bmp.compress(Bitmap.CompressFormat.JPEG, 92, fos)
                    }
                    bmp.recycle()
                    artPath = Uri.fromFile(outFile).toString()
                }
            }
        }
        runCatching { retriever.release() }

        // Deep binary parser for FLAC Vorbis Comments, ID3v2 tags, and MP4/M4A atoms
        val richTags = parseRichBinaryTags(uri)
        richTags.title?.let { if (title == displayName.substringBeforeLast('.') || title == "Untitled") title = it }
        richTags.artist?.let { if (artist == "Unknown Artist") artist = it }
        richTags.album?.let { if (album == "Imported Collection" || album == "Device Library") album = it }
        richTags.genre?.let { if (genre == "Local Audio") genre = it }
        richTags.year?.takeIf { it > 1900 }?.let { year = it }
        richTags.trackNumber?.let { if (trackNum <= 0) trackNum = it }
        richTags.discNumber?.let { discNumber = it }

        if (trackNum <= 0) {
            trackNum = leadingTrackRegex.find(displayName)?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?: leadingTrackRegex.find(title)?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?: 1
        }

        val extractor = MediaExtractor()
        var realPeaks: List<Float>? = null
        runCatching {
            extractor.setDataSource(context, uri, null)
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    extractor.selectTrack(i)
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
                    realPeaks = extractRealEnvelopePeaks(extractor, durationMs.coerceAtLeast(10_000L), 80)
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
        val peaks = realPeaks ?: List(80) { idx ->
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

        val structuredCredits = StructuredTrackCredits(
            albumArtist = (richTags.albumArtist ?: mmrAlbumArtist).orEmpty(),
            composer = (richTags.composer ?: mmrComposer).orEmpty(),
            producer = richTags.producer.orEmpty(),
            distributor = richTags.label.orEmpty(),
            isrc = richTags.isrc.orEmpty(),
            copyright = richTags.copyright.orEmpty(),
            releaseDate = richTags.releaseDate.orEmpty(),
            userNotes = richTags.comment.orEmpty()
        )
        val encodedCredits = encodeStructuredLinerNotes(structuredCredits)

        val entity = TrackEntity(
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
            linerNotes = encodedCredits,
            folderLabel = folderLabel
        )
        return entity to richTags.embeddedLyrics?.takeIf { it.isNotBlank() }
    }

    private fun extractRealEnvelopePeaks(
        extractor: MediaExtractor,
        durationMs: Long,
        bins: Int
    ): List<Float>? = runCatching {
        val raw = FloatArray(bins)
        val durUs = durationMs * 1000L
        val stepUs = (durUs / bins).coerceAtLeast(100_000L)
        val buf = ByteBuffer.allocate(8192)
        var maxVal = 1f

        for (i in 0 until bins) {
            val targetUs = i * stepUs
            extractor.seekTo(targetUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            buf.clear()
            val sampleSize = extractor.readSampleData(buf, 0)
            if (sampleSize > 0) {
                var energy = 0f
                val limit = minOf(sampleSize, 2048)
                for (b in 0 until limit step 2) {
                    energy += abs(buf.get(b).toInt())
                }
                val avg = energy / (limit / 2f).coerceAtLeast(1f)
                val combined = avg * 0.65f + (sampleSize.coerceAtMost(8192) / 64f) * 0.35f
                raw[i] = combined
                if (combined > maxVal) maxVal = combined
            }
        }
        if (maxVal <= 1.5f) return@runCatching null
        raw.map { v -> (0.14f + 0.86f * (v / maxVal)).coerceIn(0.14f, 1f) }
    }.getOrNull()

    /**
     * Parses FLAC VORBIS_COMMENT blocks, ID3v2.3/2.4 frames (including USLT lyrics),
     * and MP4/M4A iTunes metadata atoms directly from the file header.
     */
    private fun parseRichBinaryTags(uri: Uri): RichFileTags = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val maxHeader = 524_288
            val buf = ByteArray(maxHeader)
            var readTotal = 0
            while (readTotal < maxHeader) {
                val n = stream.read(buf, readTotal, maxHeader - readTotal)
                if (n <= 0) break
                readTotal += n
            }
            if (readTotal < 16) return@runCatching RichFileTags()

            if (buf[0] == 'f'.code.toByte() && buf[1] == 'L'.code.toByte() &&
                buf[2] == 'a'.code.toByte() && buf[3] == 'C'.code.toByte()
            ) {
                return@runCatching parseFlacVorbisComments(buf, readTotal)
            }

            if (buf[0] == 'I'.code.toByte() && buf[1] == 'D'.code.toByte() && buf[2] == '3'.code.toByte()) {
                return@runCatching parseId3v2Frames(buf, readTotal)
            }

            if (readTotal >= 12 &&
                buf[4] == 'f'.code.toByte() && buf[5] == 't'.code.toByte() &&
                buf[6] == 'y'.code.toByte() && buf[7] == 'p'.code.toByte()
            ) {
                return@runCatching parseMp4Atoms(buf, readTotal)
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
                var p = pos
                if (p + 4 <= pos + blockLen) {
                    val vendorLen = readLeInt(buf, p)
                    p += 4 + vendorLen.coerceAtLeast(0)
                    if (p + 4 <= pos + blockLen) {
                        val commentCount = readLeInt(buf, p).coerceIn(0, 512)
                        p += 4
                        for (i in 0 until commentCount) {
                            if (p + 4 > pos + blockLen) break
                            val cLen = readLeInt(buf, p)
                            p += 4
                            if (cLen <= 0 || p + cLen > pos + blockLen) break
                            val entry = String(buf, p, cLen, Charsets.UTF_8)
                            p += cLen
                            val eq = entry.indexOf('=')
                            if (eq > 0) {
                                val k = entry.substring(0, eq).trim().uppercase(Locale.US)
                                val v = entry.substring(eq + 1).trim()
                                if (v.isNotBlank() && !map.containsKey(k)) {
                                    map[k] = v
                                }
                            }
                        }
                    }
                }
                break
            }
            pos += blockLen
            if (isLast) break
        }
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
            composer = map["COMPOSER"] ?: map["WRITER"] ?: map["LYRICIST"],
            producer = map["PRODUCER"] ?: map["ENGINEER"],
            isrc = map["ISRC"],
            label = map["LABEL"] ?: map["PUBLISHER"] ?: map["ORGANIZATION"] ?: map["DISTRIBUTOR"],
            copyright = map["COPYRIGHT"],
            comment = map["COMMENT"] ?: map["DESCRIPTION"],
            embeddedLyrics = map["LYRICS"] ?: map["UNSYNCEDLYRICS"] ?: map["SYNCEDLYRICS"]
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
            } else if (frameId == "USLT" && usltLyrics == null && frameSize > 5) {
                val enc = buf[pos].toInt() and 0xFF
                val charset = when (enc) {
                    1, 2 -> Charsets.UTF_16
                    3 -> Charsets.UTF_8
                    else -> Charsets.ISO_8859_1
                }
                // Skip 1 byte encoding + 3 bytes language + descriptor until null terminator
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
            producer = map["TIPL"] ?: map["TMCL"],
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
                    val textLen = (atomSize - 24).coerceIn(0, len - textStart)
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
