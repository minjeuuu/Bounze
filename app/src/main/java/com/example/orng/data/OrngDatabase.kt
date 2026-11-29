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
    version = 2,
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

        fun getInstance(context: Context): OrngDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    OrngDatabase::class.java,
                    "orng_library.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
