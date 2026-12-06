package com.example.orng.system

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.orng.data.TrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class ImportedBounzePack(
    val audioUri: String,
    val title: String,
    val artist: String,
    val album: String,
    val lrcText: String,
    val translationText: String,
    val offsetMs: Long,
    val coverArtUri: String? = null,
    val albumArtist: String = "",
    val year: Int = 2026,
    val genre: String = "Hi-Res",
    val composer: String = "",
    val producer: String = "",
    val distributor: String = "",
    val isrc: String = "",
    val copyright: String = "",
    val bpm: Int = 92,
    val trackNumber: Int = 1
)

/**
 * BOUNZE! Drop — Share Local Audio Track Files + Synced LRC Lyrics to Other Users!
 *
 * Supports TWO real-world sharing workflows:
 * 1. [shareTrackAndLrcFiles]: Sends BOTH the actual local audio file (MP3/FLAC/M4A/WAV)
 *    AND a properly formatted `.lrc` file (with `[ti:]`, `[ar:]`, `[al:]`, `[offset:]`) via
 *    Android `ACTION_SEND_MULTIPLE` (works with Quick Share, Nearby Share, Telegram, WhatsApp, etc.).
 * 2. [sharePortableBounzePack]: Packages Audio + Synced LRC + Translations + Offset metadata
 *    into a single portable `.bounzepack` ZIP bundle that another BOUNZE! user can tap to
 *    auto-import straight into their library with lyrics already synced!
 */
object LocalTrackLrcSharer {

    private fun sanitizeFileName(raw: String): String {
        return raw
            .replace(Regex("""[\\/:*?"<>|]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .take(72)
            .ifBlank { "Bounze_Track" }
    }

    private fun detectExtension(track: TrackEntity): String {
        val codec = track.codec.lowercase(Locale.US)
        val uriLower = track.uriString.lowercase(Locale.US)
        return when {
            codec.contains("flac") || uriLower.endsWith(".flac") -> "flac"
            codec.contains("wav") || uriLower.endsWith(".wav") -> "wav"
            codec.contains("ogg") || codec.contains("opus") || uriLower.endsWith(".ogg") || uriLower.endsWith(".opus") -> "ogg"
            codec.contains("aac") || codec.contains("m4a") || codec.contains("alac") || uriLower.endsWith(".m4a") -> "m4a"
            else -> "mp3"
        }
    }

    fun isLocalShareableTrack(track: TrackEntity?): Boolean {
        val u = track?.uriString?.trim().orEmpty()
        if (u.isBlank()) return false
        return u.startsWith("content://") || u.startsWith("file://") || u.startsWith("/")
    }

    fun buildStandardLrcContent(
        track: TrackEntity,
        rawLrc: String,
        offsetMs: Long
    ): String {
        val trimmed = rawLrc.trim()
        val hasTitle = trimmed.contains("[ti:", ignoreCase = true)
        val hasArtist = trimmed.contains("[ar:", ignoreCase = true)
        val hasOffset = trimmed.contains("[offset:", ignoreCase = true)
        return buildString {
            if (!hasTitle) appendLine("[ti:${track.title}]")
            if (!hasArtist) appendLine("[ar:${track.artist}]")
            if (track.album.isNotBlank() && !trimmed.contains("[al:", ignoreCase = true)) {
                appendLine("[al:${track.album}]")
            }
            if (!hasOffset && offsetMs != 0L) {
                appendLine("[offset:$offsetMs]")
            }
            appendLine("[by:BOUNZE! Hi-Res Studio]")
            if (trimmed.isNotBlank()) {
                append(trimmed)
            }
        }.trimEnd() + "\n"
    }

    private fun copyTrackAudioToFile(context: Context, track: TrackEntity, targetFile: File): Boolean {
        return runCatching {
            val uriStr = track.uriString.trim()
            val input = when {
                uriStr.startsWith("/") -> FileInputStream(File(uriStr))
                uriStr.startsWith("file://") -> FileInputStream(File(Uri.parse(uriStr).path ?: return false))
                else -> context.contentResolver.openInputStream(Uri.parse(uriStr)) ?: return false
            }
            input.use { src ->
                FileOutputStream(targetFile).use { dst ->
                    src.copyTo(dst, bufferSize = 32 * 1024)
                }
            }
            targetFile.exists() && targetFile.length() > 1024L
        }.getOrDefault(false)
    }

    /**
     * Shares BOTH the local audio track file AND its synced `.lrc` file via Android Share Sheet!
     */
    suspend fun shareTrackAndLrcFiles(
        context: Context,
        track: TrackEntity,
        lrcText: String?,
        offsetMs: Long = 0L
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (!isLocalShareableTrack(track)) {
                error("Only local or downloaded audio files can be shared directly.")
            }
            val shareDir = File(context.cacheDir, "shared_tracks").apply {
                mkdirs()
                listFiles()?.sortedBy { it.lastModified() }?.dropLast(8)?.forEach { runCatching { it.delete() } }
            }
            val baseName = sanitizeFileName("${track.artist} - ${track.title}")
            val ext = detectExtension(track)
            val audioFile = File(shareDir, "$baseName.$ext")
            // Embed COMPLETE tags (ID3v2.3 / FLAC Vorbis) + Cover Art + Synced LRC directly into the audio file (< 25ms)!
            val taggedSummary = BounzeAudioTagWriter.writeCompleteTaggedAudio(
                context = context,
                track = track,
                lrcText = lrcText,
                offsetMs = offsetMs,
                targetFile = audioFile
            )
            if (taggedSummary == null) {
                error("Could not read local audio file from storage.")
            }

            val authority = "${context.packageName}.fileprovider"
            val audioUri = FileProvider.getUriForFile(context, authority, audioFile)
            val uris = ArrayList<Uri>(2).apply { add(audioUri) }

            val cleanLrc = lrcText?.trim().orEmpty()
            val attachedLrc = cleanLrc.isNotBlank()
            if (attachedLrc) {
                val lrcFile = File(shareDir, "$baseName.lrc")
                lrcFile.writeText(buildStandardLrcContent(track, cleanLrc, offsetMs), Charsets.UTF_8)
                uris.add(FileProvider.getUriForFile(context, authority, lrcFile))
            }

            val shareIntent = if (uris.size > 1) {
                Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = "*/*"
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                    putExtra(Intent.EXTRA_SUBJECT, "${track.title} + Synced LRC (BOUNZE!)")
                    putExtra(Intent.EXTRA_TEXT, "Shared from BOUNZE!: ${track.title} by ${track.artist} (Audio + Synced .LRC)")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            } else {
                Intent(Intent.ACTION_SEND).apply {
                    type = "audio/*"
                    putExtra(Intent.EXTRA_STREAM, audioUri)
                    putExtra(Intent.EXTRA_SUBJECT, "${track.title} (BOUNZE!)")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }

            val chooser = Intent.createChooser(
                shareIntent,
                if (attachedLrc) "Share Audio + Synced LRC" else "Share Local Audio File"
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            withContext(Dispatchers.Main) {
                context.startActivity(chooser)
            }
            if (attachedLrc) "Sharing ${audioFile.name} + synced .lrc!" else "Sharing ${audioFile.name}!"
        }
    }

    /**
     * Packages Audio + Synced LRC + Translations + Offset into a single 1-file `.bounzepack` bundle
     * that any BOUNZE! user can tap to import track + lyrics together in 1 click!
     */
    suspend fun sharePortableBounzePack(
        context: Context,
        track: TrackEntity,
        lrcText: String?,
        translationText: String? = null,
        offsetMs: Long = 0L
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (!isLocalShareableTrack(track)) {
                error("Only local or downloaded audio files can be bundled.")
            }
            val shareDir = File(context.cacheDir, "shared_tracks").apply { mkdirs() }
            val baseName = sanitizeFileName("${track.artist} - ${track.title}")
            val ext = detectExtension(track)
            val tmpAudio = File(shareDir, "_tmp_$baseName.$ext")
            val taggedSummary = BounzeAudioTagWriter.writeCompleteTaggedAudio(
                context = context,
                track = track,
                lrcText = lrcText,
                offsetMs = offsetMs,
                targetFile = tmpAudio
            ) ?: error("Could not read local audio file.")

            val packFile = File(shareDir, "$baseName.bounzepack")
            val manifest = JSONObject().apply {
                put("version", 2)
                put("title", track.title)
                put("artist", track.artist)
                put("album", track.album)
                put("albumArtist", track.albumArtist)
                put("year", track.year)
                put("genre", track.genre)
                put("composer", track.composer)
                put("producer", track.producer)
                put("distributor", track.distributor)
                put("isrc", track.isrc)
                put("copyright", track.copyright)
                put("bpm", track.bpm)
                put("trackNumber", track.trackNumber)
                put("audioFile", "audio.$ext")
                put("offsetMs", 0L) // embedded cleanly in lyrics.lrc
                put("hasLrc", !lrcText.isNullOrBlank())
                put("hasTranslation", !translationText.isNullOrBlank())
                put("hasCover", taggedSummary.coverJpegBytes != null)
            }

            ZipOutputStream(BufferedOutputStream(FileOutputStream(packFile))).use { zos ->
                zos.putNextEntry(ZipEntry("manifest.json"))
                zos.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
                zos.closeEntry()

                if (!lrcText.isNullOrBlank()) {
                    zos.putNextEntry(ZipEntry("lyrics.lrc"))
                    zos.write(buildStandardLrcContent(track, lrcText, offsetMs).toByteArray(Charsets.UTF_8))
                    zos.closeEntry()
                }
                if (!translationText.isNullOrBlank()) {
                    zos.putNextEntry(ZipEntry("translation.lrc"))
                    zos.write(translationText.toByteArray(Charsets.UTF_8))
                    zos.closeEntry()
                }
                taggedSummary.coverJpegBytes?.takeIf { it.size > 256 }?.let { coverBytes ->
                    zos.putNextEntry(ZipEntry("cover.jpg"))
                    zos.write(coverBytes)
                    zos.closeEntry()
                }
                zos.putNextEntry(ZipEntry("audio.$ext"))
                BufferedInputStream(FileInputStream(tmpAudio)).use { bis ->
                    bis.copyTo(zos, 64 * 1024)
                }
                zos.closeEntry()
            }
            runCatching { tmpAudio.delete() }

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", packFile)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/octet-stream"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "${track.title}.bounzepack (Track + LRC)")
                putExtra(Intent.EXTRA_TEXT, "Open with BOUNZE! to import \"${track.title}\" with synced LRC lyrics!")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share BOUNZE! Pack (Audio + LRC)").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            withContext(Dispatchers.Main) {
                context.startActivity(chooser)
            }
            "Sharing ${packFile.name} (Audio + Synced LRC Bundle)!"
        }
    }

    /**
     * Saves an audio byte stream + optional LRC directly into `Music/BOUNZE_Shared` and returns the
     * saved MediaStore/file URI so the receiver can play it immediately offline!
     */
    suspend fun saveReceivedTrackAndLrc(
        context: Context,
        title: String,
        artist: String,
        album: String,
        ext: String,
        audioSource: File,
        lrcText: String,
        translationText: String = "",
        offsetMs: Long = 0L,
        coverArtUri: String? = null,
        albumArtist: String = "",
        year: Int = 2026,
        genre: String = "Hi-Res",
        composer: String = "",
        producer: String = "",
        distributor: String = "",
        isrc: String = "",
        copyright: String = "",
        bpm: Int = 92,
        trackNumber: Int = 1
    ): ImportedBounzePack? = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = sanitizeFileName("$artist - $title")
            val cleanExt = ext.lowercase(Locale.US).ifBlank { "mp3" }
            val mime = when (cleanExt) {
                "flac" -> "audio/flac"
                "wav" -> "audio/wav"
                "m4a" -> "audio/mp4"
                "ogg", "opus" -> "audio/ogg"
                else -> "audio/mpeg"
            }

            val savedAudioUri: String = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Audio.Media.DISPLAY_NAME, "$safeName.$cleanExt")
                    put(MediaStore.Audio.Media.MIME_TYPE, mime)
                    put(MediaStore.Audio.Media.TITLE, title)
                    put(MediaStore.Audio.Media.ARTIST, artist)
                    put(MediaStore.Audio.Media.ALBUM, album.ifBlank { "BOUNZE Shared" })
                    put(MediaStore.Audio.Media.IS_MUSIC, 1)
                    put(MediaStore.Audio.Media.RELATIVE_PATH, Environment.DIRECTORY_MUSIC + "/BOUNZE_Shared")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val itemUri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                if (itemUri != null) {
                    resolver.openOutputStream(itemUri)?.use { out ->
                        audioSource.inputStream().use { inp -> inp.copyTo(out) }
                    }
                    values.clear()
                    values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    resolver.update(itemUri, values, null, null)
                    itemUri.toString()
                } else {
                    val dst = File(context.getExternalFilesDir(Environment.DIRECTORY_MUSIC), "$safeName.$cleanExt")
                    audioSource.copyTo(dst, overwrite = true)
                    Uri.fromFile(dst).toString()
                }
            } else {
                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_MUSIC), "BOUNZE_Shared").apply { mkdirs() }
                val dst = File(dir, "$safeName.$cleanExt")
                audioSource.copyTo(dst, overwrite = true)
                runCatching { MediaScannerConnection.scanFile(context, arrayOf(dst.absolutePath), arrayOf(mime), null) }
                Uri.fromFile(dst).toString()
            }

            // Also save matching sidecar .lrc inside app external music folder for portability
            if (lrcText.isNotBlank()) {
                runCatching {
                    val lrcDir = File(context.getExternalFilesDir(Environment.DIRECTORY_MUSIC), "BOUNZE_Shared").apply { mkdirs() }
                    File(lrcDir, "$safeName.lrc").writeText(lrcText, Charsets.UTF_8)
                }
            }

            ImportedBounzePack(
                audioUri = savedAudioUri,
                title = title,
                artist = artist,
                album = album.ifBlank { "BOUNZE Shared" },
                lrcText = lrcText,
                translationText = translationText,
                offsetMs = offsetMs,
                coverArtUri = coverArtUri,
                albumArtist = albumArtist,
                year = year,
                genre = genre,
                composer = composer,
                producer = producer,
                distributor = distributor,
                isrc = isrc,
                copyright = copyright,
                bpm = bpm,
                trackNumber = trackNumber
            )
        }.getOrNull()
    }

    /**
     * Imports a `.bounzepack` file received from another user via Share Sheet / File Manager!
     */
    suspend fun importBounzePackUri(context: Context, packUri: Uri): ImportedBounzePack? = withContext(Dispatchers.IO) {
        runCatching {
            val tmpDir = File(context.cacheDir, "bounze_import_${System.currentTimeMillis()}").apply { mkdirs() }
            var manifestJson: JSONObject? = null
            var lrcText = ""
            var translationText = ""
            var extractedAudio: File? = null
            var extractedExt = "mp3"
            var savedCoverUri: String? = null

            try {
                val input = context.contentResolver.openInputStream(packUri) ?: return@runCatching null
                ZipInputStream(BufferedInputStream(input)).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        val name = entry.name.substringAfterLast('/')
                        when {
                            name == "manifest.json" -> {
                                manifestJson = JSONObject(zis.readBytes().toString(Charsets.UTF_8))
                            }
                            name == "lyrics.lrc" -> {
                                lrcText = zis.readBytes().toString(Charsets.UTF_8)
                            }
                            name == "translation.lrc" -> {
                                translationText = zis.readBytes().toString(Charsets.UTF_8)
                            }
                            name == "cover.jpg" || name == "cover.png" -> {
                                val coverBytes = zis.readBytes()
                                if (coverBytes.size > 256) {
                                    val coverDir = File(context.filesDir, "covers").apply { mkdirs() }
                                    val cf = File(coverDir, "pack_${System.currentTimeMillis()}.jpg")
                                    cf.writeBytes(coverBytes)
                                    savedCoverUri = Uri.fromFile(cf).toString()
                                }
                            }
                            name.startsWith("audio.") -> {
                                extractedExt = name.substringAfterLast('.', "mp3")
                                val outAudio = File(tmpDir, "audio.$extractedExt")
                                FileOutputStream(outAudio).use { fos -> zis.copyTo(fos, 64 * 1024) }
                                extractedAudio = outAudio
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
                val audioFile = extractedAudio ?: return@runCatching null
                val title = manifestJson?.optString("title").orEmpty().ifBlank { "Shared BOUNZE Track" }
                val artist = manifestJson?.optString("artist").orEmpty().ifBlank { "BOUNZE Friend" }
                val album = manifestJson?.optString("album").orEmpty().ifBlank { "BOUNZE Shared" }
                val offsetMs = if (lrcText.contains("[offset:", ignoreCase = true)) {
                    0L // Avoid double-applying [offset:] already embedded in lyrics.lrc!
                } else {
                    manifestJson?.optLong("offsetMs", 0L) ?: 0L
                }
                saveReceivedTrackAndLrc(
                    context = context,
                    title = title,
                    artist = artist,
                    album = album,
                    ext = extractedExt,
                    audioSource = audioFile,
                    lrcText = lrcText,
                    translationText = translationText,
                    offsetMs = offsetMs,
                    coverArtUri = savedCoverUri,
                    albumArtist = manifestJson?.optString("albumArtist").orEmpty(),
                    year = manifestJson?.optInt("year", 2026) ?: 2026,
                    genre = manifestJson?.optString("genre").orEmpty().ifBlank { "Hi-Res" },
                    composer = manifestJson?.optString("composer").orEmpty(),
                    producer = manifestJson?.optString("producer").orEmpty(),
                    distributor = manifestJson?.optString("distributor").orEmpty(),
                    isrc = manifestJson?.optString("isrc").orEmpty(),
                    copyright = manifestJson?.optString("copyright").orEmpty(),
                    bpm = manifestJson?.optInt("bpm", 92) ?: 92,
                    trackNumber = manifestJson?.optInt("trackNumber", 1) ?: 1
                )
            } finally {
                runCatching { tmpDir.deleteRecursively() }
            }
        }.getOrNull()
    }
}
