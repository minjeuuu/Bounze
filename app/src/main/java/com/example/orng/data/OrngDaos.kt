package com.example.orng.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackDao {
    @Query("SELECT * FROM tracks ORDER BY dateAdded DESC")
    fun observeAllTracks(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks ORDER BY dateAdded DESC")
    suspend fun getAllTracksOnce(): List<TrackEntity>

    @Query("SELECT * FROM tracks WHERE id = :id LIMIT 1")
    suspend fun getTrackById(id: String): TrackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrack(track: TrackEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTracks(tracks: List<TrackEntity>)

    @Query("DELETE FROM tracks WHERE id = :id")
    suspend fun deleteTrack(id: String)

    @Query("DELETE FROM tracks WHERE isDemo = 1 OR id LIKE 'demo_%'")
    suspend fun deleteDemoTracks()

    @Query("DELETE FROM tracks")
    suspend fun clearAllTracks()
}

@Dao
interface LyricsDao {
    @Query("SELECT * FROM lyrics")
    fun observeAllLyrics(): Flow<List<LyricsEntity>>

    @Query("SELECT * FROM lyrics")
    suspend fun getAllLyricsOnce(): List<LyricsEntity>

    @Query("SELECT * FROM lyrics WHERE trackId = :trackId LIMIT 1")
    fun observeLyricsForTrack(trackId: String): Flow<LyricsEntity?>

    @Query("SELECT * FROM lyrics WHERE trackId = :trackId LIMIT 1")
    suspend fun getLyricsForTrack(trackId: String): LyricsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLyrics(lyrics: LyricsEntity)

    @Query("DELETE FROM lyrics WHERE trackId LIKE 'demo_%'")
    suspend fun deleteDemoLyrics()

    @Query("DELETE FROM lyrics")
    suspend fun clearAllLyrics()
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks WHERE trackId = :trackId ORDER BY positionMs ASC")
    fun observeBookmarksForTrack(trackId: String): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks")
    suspend fun getAllBookmarksOnce(): List<BookmarkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: String)

    @Query("DELETE FROM bookmarks")
    suspend fun clearAllBookmarks()
}

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlist_tracks ORDER BY position ASC")
    fun observePlaylistTrackRefs(): Flow<List<PlaylistTrackCrossRef>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylist(playlist: PlaylistEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylistTracks(refs: List<PlaylistTrackCrossRef>)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun clearPlaylistTracks(playlistId: String)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: String)

    @Query("DELETE FROM playlist_tracks WHERE trackId LIKE 'demo_%'")
    suspend fun deleteDemoPlaylistRefs()

    @Query("DELETE FROM playlists")
    suspend fun clearAllPlaylists()

    @Query("SELECT * FROM playlists")
    suspend fun getPlaylistsOnce(): List<PlaylistEntity>

    @Query("SELECT * FROM playlist_tracks")
    suspend fun getPlaylistRefsOnce(): List<PlaylistTrackCrossRef>
}

@Dao
interface ShelfDao {
    @Query("SELECT * FROM shelves ORDER BY sortOrder ASC")
    fun observeShelves(): Flow<List<ShelfEntity>>

    @Query("SELECT * FROM shelf_items ORDER BY sortOrder ASC")
    fun observeShelfItems(): Flow<List<ShelfItemEntity>>

    @Query("SELECT * FROM shelf_decor ORDER BY slotIndex ASC")
    fun observeShelfDecor(): Flow<List<ShelfDecorEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShelves(shelves: List<ShelfEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShelfItems(items: List<ShelfItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShelfItem(item: ShelfItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShelfDecor(decor: List<ShelfDecorEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDecorItem(decor: ShelfDecorEntity)

    @Query("DELETE FROM shelves")
    suspend fun clearShelves()

    @Query("DELETE FROM shelf_items")
    suspend fun clearShelfItems()

    @Query("DELETE FROM shelf_items WHERE id LIKE 'shelf_item_demo_%'")
    suspend fun deleteDemoShelfItems()

    @Query("DELETE FROM shelf_decor")
    suspend fun clearShelfDecor()

    @Query("SELECT * FROM shelves")
    suspend fun getShelvesOnce(): List<ShelfEntity>

    @Query("SELECT * FROM shelf_items")
    suspend fun getShelfItemsOnce(): List<ShelfItemEntity>

    @Query("SELECT * FROM shelf_decor")
    suspend fun getShelfDecorOnce(): List<ShelfDecorEntity>
}

@Dao
interface CompanionDao {
    @Query("SELECT * FROM companion_state WHERE id = 1 LIMIT 1")
    fun observeCompanion(): Flow<CompanionEntity?>

    @Query("SELECT * FROM companion_state WHERE id = 1 LIMIT 1")
    suspend fun getCompanionOnce(): CompanionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCompanion(entity: CompanionEntity)

    @Query("SELECT * FROM coin_ledger ORDER BY timestamp DESC LIMIT 100")
    fun observeCoinLedger(): Flow<List<CoinLedgerEntity>>

    @Query("SELECT * FROM coin_ledger")
    suspend fun getCoinLedgerOnce(): List<CoinLedgerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLedgerEntry(entry: CoinLedgerEntity)

    @Query("DELETE FROM coin_ledger")
    suspend fun clearLedger()
}

@Dao
interface ArcadeAndStatsDao {
    @Query("SELECT * FROM arcade_scores ORDER BY score DESC")
    fun observeArcadeScores(): Flow<List<ArcadeScoreEntity>>

    @Query("SELECT * FROM arcade_scores")
    suspend fun getArcadeScoresOnce(): List<ArcadeScoreEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArcadeScore(score: ArcadeScoreEntity)

    @Query("DELETE FROM arcade_scores")
    suspend fun clearArcadeScores()

    @Query("SELECT * FROM listening_events ORDER BY timestamp DESC")
    fun observeListeningEvents(): Flow<List<ListeningEventEntity>>

    @Query("SELECT * FROM listening_events")
    suspend fun getListeningEventsOnce(): List<ListeningEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertListeningEvent(event: ListeningEventEntity)

    @Query("DELETE FROM listening_events")
    suspend fun clearListeningEvents()
}

@Dao
interface CustomizationDao {
    @Query("SELECT * FROM custom_themes")
    fun observeCustomThemes(): Flow<List<CustomThemeEntity>>

    @Query("SELECT * FROM custom_themes")
    suspend fun getCustomThemesOnce(): List<CustomThemeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomTheme(theme: CustomThemeEntity)

    @Query("DELETE FROM custom_themes WHERE id = :id")
    suspend fun deleteCustomTheme(id: String)

    @Query("DELETE FROM custom_themes")
    suspend fun clearCustomThemes()

    @Query("SELECT * FROM custom_eq_presets")
    fun observeCustomEqPresets(): Flow<List<CustomEqPresetEntity>>

    @Query("SELECT * FROM custom_eq_presets")
    suspend fun getCustomEqPresetsOnce(): List<CustomEqPresetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEqPreset(preset: CustomEqPresetEntity)

    @Query("DELETE FROM custom_eq_presets WHERE id = :id")
    suspend fun deleteEqPreset(id: String)

    @Query("DELETE FROM custom_eq_presets")
    suspend fun clearEqPresets()

    @Query("SELECT * FROM visualizer_presets")
    fun observeVisualizerPresets(): Flow<List<VisualizerPresetEntity>>

    @Query("SELECT * FROM visualizer_presets")
    suspend fun getVisualizerPresetsOnce(): List<VisualizerPresetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVisualizerPreset(preset: VisualizerPresetEntity)

    @Query("DELETE FROM visualizer_presets WHERE id = :id")
    suspend fun deleteVisualizerPreset(id: String)

    @Query("DELETE FROM visualizer_presets")
    suspend fun clearVisualizerPresets()

    @Query("SELECT * FROM widget_layouts")
    fun observeWidgetLayouts(): Flow<List<WidgetLayoutEntity>>

    @Query("SELECT * FROM widget_layouts")
    suspend fun getWidgetLayoutsOnce(): List<WidgetLayoutEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWidgetLayout(layout: WidgetLayoutEntity)

    @Query("DELETE FROM widget_layouts")
    suspend fun clearWidgetLayouts()
}
