package com.example.orng.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "tracks")
data class TrackEntity(
    @PrimaryKey val id: String,
    val uriString: String,
    val isDemo: Boolean = false,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String = "Lo-Fi Pastel",
    val year: Int = 2026,
    val trackNumber: Int = 1,
    val durationMs: Long = 0L,
    val codec: String = "WAV",
    val sampleRateHz: Int = 44100,
    val bitDepth: Int = 16,
    val bitrateKbps: Int = 1411,
    val channels: Int = 2,
    val bpm: Int = 92,
    val rating: Int = 0,
    val moodTags: String = "Cozy,Focus",
    val artUri: String? = null,
    val artSeedColorHex: String = "#D0B8F6",
    val artAccentColorHex: String = "#8C72CB",
    val linerNotes: String = "",
    val waveformPeaksJson: String = "[]",
    val beatOnsetsJson: String = "[]",
    val replayGainDb: Float = 0f,
    val playCount: Int = 0,
    val lastPlayedAt: Long = 0L,
    val dateAdded: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false,
    val eqPresetId: String? = null,
    val folderLabel: String = "Starter Collection",
    val albumArtist: String = "",
    val composer: String = "",
    val producer: String = "",
    val distributor: String = "",
    val isrc: String = "",
    val discNumber: String = "1",
    val copyright: String = "",
    val lyricist: String = "",
    val arranger: String = "",
    val engineer: String = "",
    val releaseDate: String = "",
    val musicalKey: String = ""
) {
    val isHiRes: Boolean
        get() = bitDepth > 16 || sampleRateHz > 48000

    val isLocalFile: Boolean
        get() {
            if (id.startsWith("stream_")) return false
            if (folderLabel.equals("Online Radio", ignoreCase = true) ||
                folderLabel.equals("YouTube Stream", ignoreCase = true)
            ) return false
            if (uriString.isBlank()) return false
            if (uriString.startsWith("http://", ignoreCase = true) ||
                uriString.startsWith("https://", ignoreCase = true)
            ) return false
            if (id.startsWith("yt_") &&
                !uriString.startsWith("file://", ignoreCase = true) &&
                !uriString.startsWith("content://", ignoreCase = true)
            ) return false
            return true
        }

    val technicalBadge: String
        get() = buildString {
            append(codec.uppercase())
            append(" · ")
            append("${bitDepth}-bit")
            append(" · ")
            val khz = if (sampleRateHz % 1000 == 0) "${sampleRateHz / 1000} kHz"
            else String.format("%.1f kHz", sampleRateHz / 1000f)
            append(khz)
            if (bitrateKbps > 0) append(" · $bitrateKbps kbps")
        }
}

@Serializable
@Entity(tableName = "lyrics")
data class LyricsEntity(
    @PrimaryKey val trackId: String,
    val lrcText: String,
    val isEnhanced: Boolean = false,
    val offsetMs: Long = 0L,
    val translationText: String = "",
    val source: String = "ONLINE",
    val trustExactTiming: Boolean = false
) {
    val isTrustedLocal: Boolean
        get() = trustExactTiming ||
            source.equals("LOCAL_SIDECAR", ignoreCase = true) ||
            source.equals("EMBEDDED", ignoreCase = true) ||
            source.equals("USER_EDITED", ignoreCase = true) ||
            source.equals("BOUNZE_PACK", ignoreCase = true)
}

@Serializable
@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val id: String,
    val trackId: String,
    val positionMs: Long,
    val note: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val coverSeedHex: String = "#D0B8F6",
    val coverIcon: String = "music_note",
    val isSmart: Boolean = false,
    val smartRulesJson: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "playlist_tracks", primaryKeys = ["playlistId", "trackId"])
data class PlaylistTrackCrossRef(
    val playlistId: String,
    val trackId: String,
    val position: Int
)

@Serializable
@Entity(tableName = "shelves")
data class ShelfEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val sortOrder: Int
)

@Serializable
@Entity(tableName = "shelf_items")
data class ShelfItemEntity(
    @PrimaryKey val id: String,
    val shelfId: String,
    val albumKey: String,
    val title: String,
    val artist: String,
    val seedHex: String,
    val accentHex: String,
    val year: Int,
    val sortOrder: Int
)

@Serializable
@Entity(tableName = "shelf_decor")
data class ShelfDecorEntity(
    @PrimaryKey val id: String,
    val decorType: String,
    val label: String,
    val shelfId: String,
    val slotIndex: Int,
    val isUnlocked: Boolean = false,
    val cost: Int = 15
)

@Serializable
@Entity(tableName = "companion_state")
data class CompanionEntity(
    @PrimaryKey val id: Int = 1,
    val selectedBuddy: String = "mochi_cat",
    val placementMode: String = "CORNER_BUDDY",
    val coins: Int = 45,
    val dailyListeningCoins: Int = 0,
    val lastCoinDayKey: String = "",
    val unlockedItemsJson: String = "[\"mochi_cat\",\"cloud_bunny\",\"pastel_ghost\",\"mini_shiba\",\"star_spirit\",\"vinyl_bear\",\"headphones_pastel\"]",
    val equippedAccessoriesJson: String = "[\"headphones_pastel\"]",
    val idleChatterEnabled: Boolean = true,
    val totalPets: Int = 0
)

@Serializable
@Entity(tableName = "coin_ledger")
data class CoinLedgerEntity(
    @PrimaryKey val id: String,
    val amount: Int,
    val reason: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "arcade_scores")
data class ArcadeScoreEntity(
    @PrimaryKey val id: String,
    val gameId: String,
    val trackId: String? = null,
    val score: Int,
    val accuracy: Float = 1f,
    val grade: String = "A",
    val playedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "listening_events")
data class ListeningEventEntity(
    @PrimaryKey val id: String,
    val trackId: String,
    val durationMs: Long,
    val dayKey: String,
    val codec: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "custom_themes")
data class CustomThemeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val isDark: Boolean,
    val bgHex: String,
    val surfaceHex: String,
    val surface2Hex: String,
    val inkHex: String,
    val accentHex: String,
    val accent2Hex: String,
    val cornerRadiusDp: Float = 18f,
    val borderStyle: String = "SOFT_ELEVATED",
    val overlay: String = "NONE"
)

@Serializable
@Entity(tableName = "custom_eq_presets")
data class CustomEqPresetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val preampDb: Float,
    val bandsJson: String
)

@Serializable
@Entity(tableName = "visualizer_presets")
data class VisualizerPresetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val geometryId: String,
    val motionId: String,
    val paletteId: String,
    val reactivityId: String,
    val density: Float = 0.7f,
    val glow: Float = 0.6f,
    val speed: Float = 0.65f,
    val symmetry: Float = 0.5f,
    val trail: Float = 0.45f,
    val gain: Float = 0.75f,
    val isFavorite: Boolean = true
)

@Serializable
@Entity(tableName = "widget_layouts")
data class WidgetLayoutEntity(
    @PrimaryKey val id: String,
    val name: String,
    val widgetType: String,
    val sizePreset: String,
    val themeId: String,
    val opacity: Float = 0.96f,
    val cornerRadiusDp: Float = 22f,
    val showTechBadge: Boolean = true,
    val showLyricsLine: Boolean = true
)
