package com.example.orng.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@Serializable
data class OrngBackupBundle(
    val schemaVersion: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val settings: OrngSettingsState,
    val tracks: List<TrackEntity>,
    val lyrics: List<LyricsEntity>,
    val bookmarks: List<BookmarkEntity>,
    val playlists: List<PlaylistEntity>,
    val playlistRefs: List<PlaylistTrackCrossRef>,
    val shelves: List<ShelfEntity>,
    val shelfItems: List<ShelfItemEntity>,
    val shelfDecor: List<ShelfDecorEntity>,
    val companion: CompanionEntity?,
    val coinLedger: List<CoinLedgerEntity>,
    val arcadeScores: List<ArcadeScoreEntity>,
    val listeningEvents: List<ListeningEventEntity>,
    val customThemes: List<CustomThemeEntity>,
    val customEqPresets: List<CustomEqPresetEntity>,
    val visualizerPresets: List<VisualizerPresetEntity>,
    val widgetLayouts: List<WidgetLayoutEntity>
)

class BackupManager(
    private val context: Context,
    private val db: OrngDatabase,
    private val prefs: OrngPreferences
) {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    suspend fun exportJsonToUri(uri: Uri, currentSettings: OrngSettingsState): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bundle = buildBundle(currentSettings)
            val payload = json.encodeToString(bundle)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(payload.toByteArray(Charsets.UTF_8))
            } ?: error("Unable to open output stream")
            "Exported ${bundle.tracks.size} tracks & profile settings"
        }
    }

    suspend fun exportZipToUri(uri: Uri, currentSettings: OrngSettingsState): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bundle = buildBundle(currentSettings)
            val payload = json.encodeToString(bundle)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                ZipOutputStream(BufferedOutputStream(out)).use { zos ->
                    zos.putNextEntry(ZipEntry("orng_backup.json"))
                    zos.write(payload.toByteArray(Charsets.UTF_8))
                    zos.closeEntry()

                    val coversDir = File(context.filesDir, "covers")
                    coversDir.listFiles()?.forEach { file ->
                        zos.putNextEntry(ZipEntry("covers/${file.name}"))
                        file.inputStream().use { it.copyTo(zos) }
                        zos.closeEntry()
                    }
                    val demosDir = File(context.filesDir, "demos")
                    demosDir.listFiles()?.forEach { file ->
                        zos.putNextEntry(ZipEntry("demos/${file.name}"))
                        file.inputStream().use { it.copyTo(zos) }
                        zos.closeEntry()
                    }
                }
            } ?: error("Unable to open ZIP output stream")
            "Exported full ZIP archive (${bundle.tracks.size} tracks + media assets)"
        }
    }

    suspend fun importFromUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val mime = context.contentResolver.getType(uri) ?: ""
            val isZip = mime.contains("zip") || uri.toString().lowercase().endsWith(".zip")
            var jsonPayload: String? = null

            if (isZip) {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    ZipInputStream(BufferedInputStream(input)).use { zis ->
                        var entry = zis.nextEntry
                        while (entry != null) {
                            when {
                                entry.name == "orng_backup.json" -> {
                                    jsonPayload = zis.readBytes().toString(Charsets.UTF_8)
                                }
                                entry.name.startsWith("covers/") -> {
                                    val target = File(context.filesDir, entry.name)
                                    target.parentFile?.mkdirs()
                                    target.outputStream().use { zis.copyTo(it) }
                                }
                                entry.name.startsWith("demos/") -> {
                                    val target = File(context.filesDir, entry.name)
                                    target.parentFile?.mkdirs()
                                    target.outputStream().use { zis.copyTo(it) }
                                }
                            }
                            zis.closeEntry()
                            entry = zis.nextEntry
                        }
                    }
                }
            } else {
                jsonPayload = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText()
            }

            val raw = jsonPayload ?: error("No valid backup payload found")
            val bundle = json.decodeFromString<OrngBackupBundle>(raw)
            applyBundle(bundle)
            "Restored ${bundle.tracks.size} tracks, ${bundle.playlists.size} playlists & settings"
        }
    }

    suspend fun wipeAllData() = withContext(Dispatchers.IO) {
        db.trackDao().clearAllTracks()
        db.lyricsDao().clearAllLyrics()
        db.bookmarkDao().clearAllBookmarks()
        db.playlistDao().clearAllPlaylists()
        db.shelfDao().clearShelves()
        db.shelfDao().clearShelfItems()
        db.shelfDao().clearShelfDecor()
        db.companionDao().clearLedger()
        db.arcadeAndStatsDao().clearArcadeScores()
        db.arcadeAndStatsDao().clearListeningEvents()
        db.customizationDao().clearCustomThemes()
        db.customizationDao().clearEqPresets()
        db.customizationDao().clearVisualizerPresets()
        db.customizationDao().clearWidgetLayouts()
        prefs.restoreFromState(OrngSettingsState())
        DemoLibraryGenerator.ensureInitialized(db, context)
    }

    private suspend fun buildBundle(settings: OrngSettingsState): OrngBackupBundle = OrngBackupBundle(
        settings = settings,
        tracks = db.trackDao().getAllTracksOnce(),
        lyrics = db.lyricsDao().getAllLyricsOnce(),
        bookmarks = db.bookmarkDao().getAllBookmarksOnce(),
        playlists = db.playlistDao().getPlaylistsOnce(),
        playlistRefs = db.playlistDao().getPlaylistRefsOnce(),
        shelves = db.shelfDao().getShelvesOnce(),
        shelfItems = db.shelfDao().getShelfItemsOnce(),
        shelfDecor = db.shelfDao().getShelfDecorOnce(),
        companion = db.companionDao().getCompanionOnce(),
        coinLedger = db.companionDao().getCoinLedgerOnce(),
        arcadeScores = db.arcadeAndStatsDao().getArcadeScoresOnce(),
        listeningEvents = db.arcadeAndStatsDao().getListeningEventsOnce(),
        customThemes = db.customizationDao().getCustomThemesOnce(),
        customEqPresets = db.customizationDao().getCustomEqPresetsOnce(),
        visualizerPresets = db.customizationDao().getVisualizerPresetsOnce(),
        widgetLayouts = db.customizationDao().getWidgetLayoutsOnce()
    )

    private suspend fun applyBundle(bundle: OrngBackupBundle) {
        db.trackDao().clearAllTracks()
        db.trackDao().upsertTracks(bundle.tracks)
        bundle.lyrics.forEach { db.lyricsDao().upsertLyrics(it) }
        db.bookmarkDao().clearAllBookmarks()
        bundle.bookmarks.forEach { db.bookmarkDao().upsertBookmark(it) }
        db.playlistDao().clearAllPlaylists()
        bundle.playlists.forEach { db.playlistDao().upsertPlaylist(it) }
        db.playlistDao().upsertPlaylistTracks(bundle.playlistRefs)
        db.shelfDao().clearShelves()
        db.shelfDao().upsertShelves(bundle.shelves)
        db.shelfDao().clearShelfItems()
        db.shelfDao().upsertShelfItems(bundle.shelfItems)
        db.shelfDao().clearShelfDecor()
        db.shelfDao().upsertShelfDecor(bundle.shelfDecor)
        bundle.companion?.let { db.companionDao().upsertCompanion(it) }
        db.companionDao().clearLedger()
        bundle.coinLedger.forEach { db.companionDao().insertLedgerEntry(it) }
        db.arcadeAndStatsDao().clearArcadeScores()
        bundle.arcadeScores.forEach { db.arcadeAndStatsDao().insertArcadeScore(it) }
        db.arcadeAndStatsDao().clearListeningEvents()
        bundle.listeningEvents.forEach { db.arcadeAndStatsDao().insertListeningEvent(it) }
        db.customizationDao().clearCustomThemes()
        bundle.customThemes.forEach { db.customizationDao().upsertCustomTheme(it) }
        db.customizationDao().clearEqPresets()
        bundle.customEqPresets.forEach { db.customizationDao().upsertEqPreset(it) }
        db.customizationDao().clearVisualizerPresets()
        bundle.visualizerPresets.forEach { db.customizationDao().upsertVisualizerPreset(it) }
        db.customizationDao().clearWidgetLayouts()
        bundle.widgetLayouts.forEach { db.customizationDao().upsertWidgetLayout(it) }
        prefs.restoreFromState(bundle.settings)
    }
}
