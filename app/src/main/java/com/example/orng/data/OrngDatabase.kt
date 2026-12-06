package com.example.orng.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TrackEntity::class,
        LyricsEntity::class,
        BookmarkEntity::class,
        PlaylistEntity::class,
        PlaylistTrackCrossRef::class,
        ShelfEntity::class,
        ShelfItemEntity::class,
        ShelfDecorEntity::class,
        CompanionEntity::class,
        CoinLedgerEntity::class,
        ArcadeScoreEntity::class,
        ListeningEventEntity::class,
        CustomThemeEntity::class,
        CustomEqPresetEntity::class,
        VisualizerPresetEntity::class,
        WidgetLayoutEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class OrngDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
    abstract fun lyricsDao(): LyricsDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun shelfDao(): ShelfDao
    abstract fun companionDao(): CompanionDao
    abstract fun arcadeAndStatsDao(): ArcadeAndStatsDao
    abstract fun customizationDao(): CustomizationDao

    companion object {
        @Volatile
        private var INSTANCE: OrngDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tracks ADD COLUMN albumArtist TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tracks ADD COLUMN composer TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tracks ADD COLUMN producer TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tracks ADD COLUMN distributor TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tracks ADD COLUMN isrc TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tracks ADD COLUMN discNumber TEXT NOT NULL DEFAULT '1'")
                db.execSQL("ALTER TABLE tracks ADD COLUMN copyright TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tracks ADD COLUMN lyricist TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tracks ADD COLUMN arranger TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tracks ADD COLUMN engineer TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tracks ADD COLUMN releaseDate TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tracks ADD COLUMN musicalKey TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE lyrics ADD COLUMN source TEXT NOT NULL DEFAULT 'ONLINE'")
                db.execSQL("ALTER TABLE lyrics ADD COLUMN trustExactTiming INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    "UPDATE lyrics SET source = 'LOCAL_SIDECAR', trustExactTiming = 1 " +
                        "WHERE trackId IN (" +
                        "SELECT id FROM tracks WHERE id NOT LIKE 'stream_%' AND id NOT LIKE 'yt_%' " +
                        "AND uriString NOT LIKE 'http%' AND uriString NOT LIKE 'https%')"
                )
            }
        }

        fun getInstance(context: Context): OrngDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    OrngDatabase::class.java,
                    "orng_library.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
