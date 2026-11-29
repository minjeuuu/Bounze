package com.example.orng.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.orngDataStore: DataStore<Preferences> by preferencesDataStore(name = "orng_settings")

enum class NowPlayingSkin(val id: String, val label: String, val shortName: String) {
    POWERAMP_PRO("poweramp_pro", "Studio Pro Deck", "Studio Pro"),
    APPLE_GLASS("apple_glass", "iOS Liquid Glass", "iOS Glass"),
    HYBRID_POWER_APPLE("hybrid_power_apple", "Editorial Hi-Fi", "Editorial"),
    NEOBRUTAL_CREAM("neobrutal_cream", "Cream Pill Brutal", "Cream Pill"),
    COVERFLOW_VINYL("coverflow_vinyl", "Vinyl 3D Coverflow", "Coverflow"),
    VINYL_TURNTABLE("vinyl_turntable", "Turntable Vinyl", "Vinyl"),
    IPOD_CLASSIC("ipod_classic", "Classic Click-Wheel", "Click-Wheel"),
    STATIONERY("stationery", "Y2K Pop-Up Window", "Y2K Window"),
    CASSETTE_DECK("cassette_deck", "Cassette Deck", "Cassette"),
    CD_DISCMAN("cd_discman", "CD & Discman", "CD"),
    MINIDISC("minidisc", "Mini-Disc Pocket", "MiniDisc"),
    BOOK_SPREAD("book_spread", "Book / Photobook", "Book"),
    EDITORIAL("editorial", "Gallery Poster", "Poster"),
    SOFT_M3("soft_m3", "Soft Pastel Card", "Pastel")
}

enum class SeekbarStyle(val id: String, val label: String, val subtitle: String) {
    POWERAMP_WAVE("poweramp_wave", "Hi-Res Waveform", "High-density wave bars + A-B loop span"),
    CARTOON_RUNNER("cartoon_runner", "Cartoon Runner", "Animated rubber-hose runner along ink rail"),
    APPLE_CAPSULE("apple_capsule", "Glass Capsule", "Minimal translucent bar + Lossless pill")
}

enum class ShelfStyle(val id: String, val label: String) {
    BRUTAL_GRID("brutal_grid", "Neo-Brutal Grid Rack"),
    PASTEL_WOOD("pastel_wood", "Warm Oak Bookshelf"),
    FROSTED_GLASS("frosted_glass", "Floating Acrylic Glass"),
    ACRYLIC_CD("acrylic_cd", "Acrylic CD Jewel Rack"),
    VINYL_CRATE("vinyl_crate", "Record-Store Vinyl Crate"),
    COZY_HUTCH("cozy_hutch", "Studio Desk Hutch")
}

enum class RepeatModeState { OFF, ALL, ONE, AB_LOOP }
enum class ShuffleModeState { OFF, STANDARD, SMART }

@Serializable
data class OrngSettingsState(
    // First-launch unskippable walkthrough & Centralized Theme Manager overrides
    val walkthroughCompleted: Boolean = false,
    val activeThemeId: String = "paper_grid",
    val chromeStyleOverrideId: String = "auto",
    val borderThicknessOverrideDp: Float = -1f, // -1f = theme default
    val shadowOffsetOverrideDp: Float = -1f,    // -1f = theme default
    val customAccentHex: String = "",
    val gridPaperEnabled: Boolean = true,
    val paperBackdropStyle: String = "SQUARES_CHECKER", // SQUARES_CHECKER, GRAPH_GRID, BRUTAL_TILES, DOT_MATRIX, NOTEBOOK_RULED, VINTAGE_NEWSPRINT, TECH_WIREFRAME, FLAT_BOLD
    val stickersEnabled: Boolean = true,
    val albumArtTintEnabled: Boolean = false,
    val activeSkinId: String = NowPlayingSkin.POWERAMP_PRO.id,
    val shelfStyleId: String = ShelfStyle.BRUTAL_GRID.id,
    val spineViewEnabled: Boolean = false,
    val fontPairingId: String = "auto_theme",
    val autoThemeFont: Boolean = true,
    val seekbarStyleId: String = SeekbarStyle.POWERAMP_WAVE.id,
    // Cartoon transitions & watchable Cartoon Theater
    val cartoonTransitionsEnabled: Boolean = true,
    val cartoonCharacterId: String = "worly_blob",
    val cartoonTheaterAutoPlay: Boolean = true,
    // Online multi-provider lyrics settings
    val preferredLyricsProviderId: String = "auto",
    val autoFetchOnlineLyrics: Boolean = true,
    // Poweramp Full Settings (Look & Feel, Audio, Background, Album Art, Library, Lists, Headset, Lock Screen)
    val gaplessPlayback: Boolean = true,
    val directVolumeControl: Boolean = false,
    val replayGainMode: String = "OFF", // OFF, TRACK, ALBUM
    val backgroundBlurIntensity: Float = 0.72f,
    val hiResAlbumArtDownload: Boolean = true,
    val headsetResumeOnConnect: Boolean = true,
    val bluetoothAutoPlay: Boolean = false,
    val lockScreenShowArt: Boolean = true,
    val lockScreenWakeOnTrack: Boolean = false,
    val libraryViewMode: String = "LIST", // LIST, GRID_2, GRID_3, COMPACT
    val librarySortOrder: String = "TITLE", // TITLE, ARTIST, ALBUM, YEAR, DURATION, DATE_ADDED, RATING, PLAY_COUNT
    val librarySortReversed: Boolean = false,
    val showTrackCounters: Boolean = true,
    val dailyQuestClaimedDay: String = "",
    val fontScale: Float = 1.0f,
    val moodBadge: String = "Hype",
    val reducedMotion: Boolean = false,
    val repeatMode: String = RepeatModeState.ALL.name,
    val shuffleMode: String = ShuffleModeState.OFF.name,
    val crossfadeSeconds: Float = 0f,
    val playbackSpeed: Float = 1.0f,
    val pitchShiftSemitones: Float = 0f,
    val pitchPreserve: Boolean = true,
    val skipSilence: Boolean = false,
    val loudnessNormalize: Boolean = false,
    val karaokeStrength: Float = 0f,
    val eqEnabled: Boolean = true,
    val eqPresetName: String = "Flat",
    val eqPreampDb: Float = 0f,
    val eqBandsJson: String = "[0,0,0,0,0,0,0,0,0,0]",
    val bassBoostLevel: Float = 0f,
    val stereoWidth: Float = 0.5f,
    val autoPan8dSpeed: Float = 0f,
    val balanceLr: Float = 0f,
    val monoDownmix: Boolean = false,
    val reverbPreset: String = "Off",
    val reverbWet: Float = 0f,
    val tactileUiSounds: Boolean = true,
    val marqueeTitle: Boolean = false,
    val activeTrackId: String = "",
    val activePositionMs: Long = 0L,
    val pomodoroMinutes: Int = 25,
    val ambientRain: Float = 0f,
    val ambientCafe: Float = 0f,
    val ambientVinyl: Float = 0f,
    val ambientOcean: Float = 0f,
    val ambientFire: Float = 0f,
    val ambientNoise: Float = 0f,
    val rhythmLatencyMs: Int = 0,
    val autoScanOnLaunch: Boolean = false,
    val visualizerOnPlayer: Boolean = true,
    val visualizerMode: String = "DIM", // OFF, DIM, FULL_BLEED
    val toneEnabled: Boolean = true,
    val trebleBoostLevel: Float = 0f,
    val limiterEnabled: Boolean = true,
    val nowPlayingStageMode: String = "ART", // ART, CARTOON, SKIN, VISUALIZER
    val libraryVisibleCategoriesJson: String = "[\"All Songs\",\"Folders\",\"Folders Hierarchy\",\"Albums\",\"Artists\",\"Album Artists\",\"Albums by Artist\",\"Genres\",\"Years\",\"Composers\",\"Playlists\",\"Recently Played\",\"Recently Added\",\"Top Rated\",\"Most Played\",\"Low Rated\",\"Bookmarks\",\"Shelves\",\"Favorites\"]",
    val dislikedTrackIdsJson: String = "[]",
    val savedSafTreeUrisJson: String = "[]",
    val unlockedThemeIdsJson: String = "[\"acid_lime_brutal\",\"brutalism_fest\",\"apricot_analytics_brutal\",\"moon_drop_cream_brutal\",\"newsprint_zine_brutal\",\"structure_cobalt_brutal\",\"dark_elements_brutal\",\"lavender_lime_brutal\",\"diner_alien_fries\",\"handdrawn_brutal_windows\",\"poweramp_dark_pro\",\"apple_liquid_glass\",\"apple_ios_light_frost\",\"game_dmg_lime\",\"game_block_blast\",\"game_famicom_pop\",\"game_snes_lavender\",\"game_cyber_arcade\",\"game_burger_brutal\",\"lilac_cream_neobrutal\",\"worly_mascot_violet\",\"plushie_bow_coverflow\",\"editorial_soft_bento\",\"midnight_editorial_lime\",\"vinyl_espresso_desk\",\"lavender_stationery\",\"lavender_milk\",\"stationery_grid\",\"cloud_periwinkle\",\"matcha_cream\",\"sage_notebook\",\"sakura_cloud\",\"blueberry_frost\",\"buttercream_vanilla\",\"mint_milk\",\"periwinkle_mist\",\"cotton_candy_sky\",\"rose_quartz\",\"taro_milk\",\"berry_yogurt\",\"milk_tea_cream\",\"pastel_peach\",\"seafoam_latte\",\"monochrome_editorial\",\"pastel_dark\",\"mocha_latte_dark\"]",
    val unlockedGeometryIdsJson: String = "",
    // Navigation & Look & Feel Power Controls
    val hideNavOnScroll: Boolean = true,
    val immersiveFullscreen: Boolean = false,
    val albumArtCornerDp: Float = 20f,
    val coverChangeAnimation: String = "ZOOM", // ZOOM, SLIDE, FLIP, FADE
    // Pro Audio Engine & Output Chain
    val audioOutputPlugin: String = "AAUDIO", // AAUDIO, OPENSL_ES, AUDIOTRACK, HI_RES_DIRECT
    val sampleRateHz: Int = 0,                // 0 = Auto, 44100, 48000, 96000, 192000
    val bitDepth: Int = 24,                   // 16, 24, 32
    val resamplerQuality: String = "SOX_VHQ", // SOX_VHQ, SOX_HQ, SW_LINEAR
    val dvcHeadroomDb: Float = -3f,
    val replayGainPreampDb: Float = 0f,
    val replayGainNoTagPreampDb: Float = -2f,
    val crossfadeOnManualChange: Boolean = false,
    val fadePlayPauseMs: Int = 250,
    val skipSilenceThresholdDb: Float = -45f,
    val volumeSteps: Int = 50,                // 15, 30, 50, 76, 100
    val duckOnNotifications: Boolean = true,
    // Equalizer & Tone Engine
    val eqMode: String = "GRAPHIC_10",        // GRAPHIC_10, PARAMETRIC, GRAPHIC_15, GRAPHIC_31
    val eqSmoothRamp: Boolean = true,
    val eqAutoAssignPerOutput: Boolean = true,
    val bassToneFreqHz: Int = 90,
    val trebleToneFreqHz: Int = 10000,
    // Visualization Engine
    val visFpsCap: Int = 60,                  // 30, 60, 120
    val visFadeControlsSec: Int = 5,          // 0, 2, 5, 10
    val visKeepScreenOn: Boolean = true,
    // Background & Album Art
    val bgSaturationBoost: Float = 1.15f,
    val bgDimOpacity: Float = 0.28f,
    val autoDownloadArtWifiOnly: Boolean = true,
    val forceSquareCoverArt: Boolean = true,
    // Library & Scanner Rules
    val ignoreShortTracksSec: Int = 15,       // 0, 15, 30, 60
    val parseCueSheets: Boolean = true,
    val preferFilenameIfNoTitle: Boolean = true,
    // Lists, Headers & Queue Behavior
    val showCodecBadgesInLists: Boolean = true,
    val showTrackNumbersInAlbums: Boolean = true,
    val listClickAction: String = "PLAY_AND_GO", // PLAY_AND_GO, PLAY_STAY, ENQUEUE
    val swipeTrackAction: String = "PLAY_NEXT",  // PLAY_NEXT, ENQUEUE, FAVORITE, PLAYLIST
    val queueAutoAdvance: Boolean = true,
    // Headset & Bluetooth Controls
    val headsetPauseOnDisconnect: Boolean = true,
    val headsetDoublePressAction: String = "NEXT", // NEXT, SEEK_10, FAVORITE
    val headsetBeepOnCommand: Boolean = false,
    val headsetHighPriorityCapture: Boolean = true,
    // Lock Screen & Notifications
    val lockScreenBlurArt: Boolean = false,
    val notificationKeepPinned: Boolean = true,
    val notificationColoredAccent: Boolean = true,
    // Lyrics Display Engine
    val lyricsKeepScreenOn: Boolean = true,
    val lyricsShowTranslation: Boolean = true,
    val lyricsShowPronunciation: Boolean = true,
    val lyricsFontSizeSp: Float = 22f,
    // Gestures & Controls
    val gestureSwipeCoverTrack: Boolean = true,
    val gestureDoubleTapCover: String = "LYRICS", // PLAY_PAUSE, LYRICS, FAVORITE, VISUALIZER, AUDIO_INFO
    val gestureVolumeLongPressSkip: Boolean = true,
    val gestureShakeToShuffle: Boolean = false,
    // Sleep Timer & Focus
    val sleepWaitTrackEnd: Boolean = true,
    val sleepFadeLast10s: Boolean = true,
    // YouTube Music, Lyrics Translation & Search History
    val youtubeAccountHandle: String = "",
    val lyricsTranslationTargetLang: String = "en",
    val lyricsStyleMode: String = "ANIMATED", // ANIMATED, CLASSIC
    val recentSearchesJson: String = "[]"
)

class OrngPreferences(private val context: Context) {

    private object Keys {
        val WALKTHROUGH_DONE = booleanPreferencesKey("walkthrough_completed")
        val THEME_ID = stringPreferencesKey("active_theme_id")
        val CHROME_OVERRIDE = stringPreferencesKey("chrome_style_override")
        val BORDER_OVERRIDE = floatPreferencesKey("border_thickness_override")
        val SHADOW_OVERRIDE = floatPreferencesKey("shadow_offset_override")
        val CUSTOM_ACCENT = stringPreferencesKey("custom_accent_hex")
        val GRID_PAPER = booleanPreferencesKey("grid_paper_enabled")
        val STICKERS = booleanPreferencesKey("stickers_enabled")
        val ART_TINT = booleanPreferencesKey("album_art_tint")
        val SKIN_ID = stringPreferencesKey("active_skin_id")
        val SHELF_STYLE = stringPreferencesKey("shelf_style_id")
        val SPINE_VIEW = booleanPreferencesKey("spine_view_enabled")
        val FONT_PAIRING = stringPreferencesKey("font_pairing_id")
        val AUTO_THEME_FONT = booleanPreferencesKey("auto_theme_font")
        val SEEKBAR_STYLE = stringPreferencesKey("seekbar_style_id")
        val CARTOON_TRANSITIONS = booleanPreferencesKey("cartoon_transitions_enabled")
        val CARTOON_CHAR = stringPreferencesKey("cartoon_character_id")
        val CARTOON_THEATER_AUTO = booleanPreferencesKey("cartoon_theater_auto_play")
        val LYRICS_PROVIDER = stringPreferencesKey("preferred_lyrics_provider_id")
        val AUTO_FETCH_LYRICS = booleanPreferencesKey("auto_fetch_online_lyrics")
        val GAPLESS_PLAYBACK = booleanPreferencesKey("gapless_playback")
        val DVC_ENABLED = booleanPreferencesKey("direct_volume_control")
        val REPLAY_GAIN = stringPreferencesKey("replay_gain_mode")
        val BG_BLUR = floatPreferencesKey("background_blur_intensity")
        val HIRES_ART = booleanPreferencesKey("hires_album_art_download")
        val HEADSET_RESUME = booleanPreferencesKey("headset_resume_on_connect")
        val BT_AUTOPLAY = booleanPreferencesKey("bluetooth_auto_play")
        val LOCK_SHOW_ART = booleanPreferencesKey("lock_screen_show_art")
        val LOCK_WAKE = booleanPreferencesKey("lock_screen_wake_on_track")
        val LIB_VIEW_MODE = stringPreferencesKey("library_view_mode")
        val LIB_SORT_ORDER = stringPreferencesKey("library_sort_order")
        val LIB_SORT_REV = booleanPreferencesKey("library_sort_reversed")
        val SHOW_COUNTERS = booleanPreferencesKey("show_track_counters")
        val DAILY_QUEST_DAY = stringPreferencesKey("daily_quest_claimed_day")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val MOOD_BADGE = stringPreferencesKey("mood_badge")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val REPEAT_MODE = stringPreferencesKey("repeat_mode")
        val SHUFFLE_MODE = stringPreferencesKey("shuffle_mode")
        val CROSSFADE = floatPreferencesKey("crossfade_sec")
        val SPEED = floatPreferencesKey("playback_speed")
        val PITCH_PRESERVE = booleanPreferencesKey("pitch_preserve")
        val SKIP_SILENCE = booleanPreferencesKey("skip_silence")
        val LOUDNESS_NORM = booleanPreferencesKey("loudness_norm")
        val KARAOKE = floatPreferencesKey("karaoke_strength")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = stringPreferencesKey("eq_preset_name")
        val EQ_PREAMP = floatPreferencesKey("eq_preamp")
        val EQ_BANDS = stringPreferencesKey("eq_bands_json")
        val BASS_BOOST = floatPreferencesKey("bass_boost")
        val STEREO_WIDTH = floatPreferencesKey("stereo_width")
        val PAN_8D = floatPreferencesKey("pan_8d_speed")
        val BALANCE = floatPreferencesKey("balance_lr")
        val MONO = booleanPreferencesKey("mono_downmix")
        val REVERB_PRESET = stringPreferencesKey("reverb_preset")
        val REVERB_WET = floatPreferencesKey("reverb_wet")
        val TACTILE_SOUNDS = booleanPreferencesKey("tactile_ui_sounds")
        val MARQUEE = booleanPreferencesKey("marquee_title")
        val ACTIVE_TRACK_ID = stringPreferencesKey("active_track_id")
        val ACTIVE_POS_MS = longPreferencesKey("active_pos_ms")
        val POMODORO_MIN = intPreferencesKey("pomodoro_minutes")
        val AMB_RAIN = floatPreferencesKey("amb_rain")
        val AMB_CAFE = floatPreferencesKey("amb_cafe")
        val AMB_VINYL = floatPreferencesKey("amb_vinyl")
        val AMB_OCEAN = floatPreferencesKey("amb_ocean")
        val AMB_FIRE = floatPreferencesKey("amb_fire")
        val AMB_NOISE = floatPreferencesKey("amb_noise")
        val RHYTHM_LATENCY = intPreferencesKey("rhythm_latency_ms")
        val AUTO_SCAN = booleanPreferencesKey("auto_scan_on_launch")
        val PLAYER_VIS = booleanPreferencesKey("visualizer_on_player")
        val VIS_MODE = stringPreferencesKey("visualizer_mode")
        val TONE_ENABLED = booleanPreferencesKey("tone_enabled")
        val TREBLE_BOOST = floatPreferencesKey("treble_boost")
        val LIMITER_ENABLED = booleanPreferencesKey("limiter_enabled")
        val STAGE_MODE = stringPreferencesKey("now_playing_stage_mode")
        val LIB_VISIBLE_CATS = stringPreferencesKey("lib_visible_cats")
        val DISLIKED_TRACKS = stringPreferencesKey("disliked_tracks")
        val SAVED_SAF_TREES = stringPreferencesKey("saved_saf_trees")
        val UNLOCKED_THEMES = stringPreferencesKey("unlocked_theme_ids")
        val UNLOCKED_GEOMS = stringPreferencesKey("unlocked_geom_ids")
        val PRO_SETTINGS_JSON = stringPreferencesKey("pro_settings_json")
    }

    private val settingsJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private fun readState(p: Preferences): OrngSettingsState {
        val blob = p[Keys.PRO_SETTINGS_JSON]
        if (!blob.isNullOrBlank()) {
            val decoded = runCatching { settingsJson.decodeFromString<OrngSettingsState>(blob) }.getOrNull()
            if (decoded != null) return decoded
        }
        val d = OrngSettingsState()
        return OrngSettingsState(
            walkthroughCompleted = p[Keys.WALKTHROUGH_DONE] ?: d.walkthroughCompleted,
            activeThemeId = p[Keys.THEME_ID] ?: d.activeThemeId,
            chromeStyleOverrideId = p[Keys.CHROME_OVERRIDE] ?: d.chromeStyleOverrideId,
            borderThicknessOverrideDp = p[Keys.BORDER_OVERRIDE] ?: d.borderThicknessOverrideDp,
            shadowOffsetOverrideDp = p[Keys.SHADOW_OVERRIDE] ?: d.shadowOffsetOverrideDp,
            customAccentHex = p[Keys.CUSTOM_ACCENT] ?: d.customAccentHex,
            gridPaperEnabled = p[Keys.GRID_PAPER] ?: d.gridPaperEnabled,
            stickersEnabled = p[Keys.STICKERS] ?: d.stickersEnabled,
            albumArtTintEnabled = p[Keys.ART_TINT] ?: d.albumArtTintEnabled,
            activeSkinId = p[Keys.SKIN_ID] ?: d.activeSkinId,
            shelfStyleId = p[Keys.SHELF_STYLE] ?: d.shelfStyleId,
            spineViewEnabled = p[Keys.SPINE_VIEW] ?: d.spineViewEnabled,
            fontPairingId = p[Keys.FONT_PAIRING] ?: d.fontPairingId,
            autoThemeFont = p[Keys.AUTO_THEME_FONT] ?: d.autoThemeFont,
            seekbarStyleId = p[Keys.SEEKBAR_STYLE] ?: d.seekbarStyleId,
            cartoonTransitionsEnabled = p[Keys.CARTOON_TRANSITIONS] ?: d.cartoonTransitionsEnabled,
            cartoonCharacterId = p[Keys.CARTOON_CHAR] ?: d.cartoonCharacterId,
            cartoonTheaterAutoPlay = p[Keys.CARTOON_THEATER_AUTO] ?: d.cartoonTheaterAutoPlay,
            preferredLyricsProviderId = p[Keys.LYRICS_PROVIDER] ?: d.preferredLyricsProviderId,
            autoFetchOnlineLyrics = p[Keys.AUTO_FETCH_LYRICS] ?: d.autoFetchOnlineLyrics,
            gaplessPlayback = p[Keys.GAPLESS_PLAYBACK] ?: d.gaplessPlayback,
            directVolumeControl = p[Keys.DVC_ENABLED] ?: d.directVolumeControl,
            replayGainMode = p[Keys.REPLAY_GAIN] ?: d.replayGainMode,
            backgroundBlurIntensity = p[Keys.BG_BLUR] ?: d.backgroundBlurIntensity,
            hiResAlbumArtDownload = p[Keys.HIRES_ART] ?: d.hiResAlbumArtDownload,
            headsetResumeOnConnect = p[Keys.HEADSET_RESUME] ?: d.headsetResumeOnConnect,
            bluetoothAutoPlay = p[Keys.BT_AUTOPLAY] ?: d.bluetoothAutoPlay,
            lockScreenShowArt = p[Keys.LOCK_SHOW_ART] ?: d.lockScreenShowArt,
            lockScreenWakeOnTrack = p[Keys.LOCK_WAKE] ?: d.lockScreenWakeOnTrack,
            libraryViewMode = p[Keys.LIB_VIEW_MODE] ?: d.libraryViewMode,
            librarySortOrder = p[Keys.LIB_SORT_ORDER] ?: d.librarySortOrder,
            librarySortReversed = p[Keys.LIB_SORT_REV] ?: d.librarySortReversed,
            showTrackCounters = p[Keys.SHOW_COUNTERS] ?: d.showTrackCounters,
            dailyQuestClaimedDay = p[Keys.DAILY_QUEST_DAY] ?: d.dailyQuestClaimedDay,
            fontScale = p[Keys.FONT_SCALE] ?: d.fontScale,
            moodBadge = p[Keys.MOOD_BADGE] ?: d.moodBadge,
            reducedMotion = p[Keys.REDUCED_MOTION] ?: d.reducedMotion,
            repeatMode = p[Keys.REPEAT_MODE] ?: d.repeatMode,
            shuffleMode = p[Keys.SHUFFLE_MODE] ?: d.shuffleMode,
            crossfadeSeconds = p[Keys.CROSSFADE] ?: d.crossfadeSeconds,
            playbackSpeed = p[Keys.SPEED] ?: d.playbackSpeed,
            pitchPreserve = p[Keys.PITCH_PRESERVE] ?: d.pitchPreserve,
            skipSilence = p[Keys.SKIP_SILENCE] ?: d.skipSilence,
            loudnessNormalize = p[Keys.LOUDNESS_NORM] ?: d.loudnessNormalize,
            karaokeStrength = p[Keys.KARAOKE] ?: d.karaokeStrength,
            eqEnabled = p[Keys.EQ_ENABLED] ?: d.eqEnabled,
            eqPresetName = p[Keys.EQ_PRESET] ?: d.eqPresetName,
            eqPreampDb = p[Keys.EQ_PREAMP] ?: d.eqPreampDb,
            eqBandsJson = p[Keys.EQ_BANDS] ?: d.eqBandsJson,
            bassBoostLevel = p[Keys.BASS_BOOST] ?: d.bassBoostLevel,
            stereoWidth = p[Keys.STEREO_WIDTH] ?: d.stereoWidth,
            autoPan8dSpeed = p[Keys.PAN_8D] ?: d.autoPan8dSpeed,
            balanceLr = p[Keys.BALANCE] ?: d.balanceLr,
            monoDownmix = p[Keys.MONO] ?: d.monoDownmix,
            reverbPreset = p[Keys.REVERB_PRESET] ?: d.reverbPreset,
            reverbWet = p[Keys.REVERB_WET] ?: d.reverbWet,
            tactileUiSounds = p[Keys.TACTILE_SOUNDS] ?: d.tactileUiSounds,
            marqueeTitle = p[Keys.MARQUEE] ?: d.marqueeTitle,
            activeTrackId = p[Keys.ACTIVE_TRACK_ID] ?: d.activeTrackId,
            activePositionMs = p[Keys.ACTIVE_POS_MS] ?: d.activePositionMs,
            pomodoroMinutes = p[Keys.POMODORO_MIN] ?: d.pomodoroMinutes,
            ambientRain = p[Keys.AMB_RAIN] ?: d.ambientRain,
            ambientCafe = p[Keys.AMB_CAFE] ?: d.ambientCafe,
            ambientVinyl = p[Keys.AMB_VINYL] ?: d.ambientVinyl,
            ambientOcean = p[Keys.AMB_OCEAN] ?: d.ambientOcean,
            ambientFire = p[Keys.AMB_FIRE] ?: d.ambientFire,
            ambientNoise = p[Keys.AMB_NOISE] ?: d.ambientNoise,
            rhythmLatencyMs = p[Keys.RHYTHM_LATENCY] ?: d.rhythmLatencyMs,
            autoScanOnLaunch = p[Keys.AUTO_SCAN] ?: d.autoScanOnLaunch,
            visualizerOnPlayer = p[Keys.PLAYER_VIS] ?: d.visualizerOnPlayer,
            visualizerMode = p[Keys.VIS_MODE] ?: d.visualizerMode,
            toneEnabled = p[Keys.TONE_ENABLED] ?: d.toneEnabled,
            trebleBoostLevel = p[Keys.TREBLE_BOOST] ?: d.trebleBoostLevel,
            limiterEnabled = p[Keys.LIMITER_ENABLED] ?: d.limiterEnabled,
            nowPlayingStageMode = p[Keys.STAGE_MODE] ?: d.nowPlayingStageMode,
            libraryVisibleCategoriesJson = p[Keys.LIB_VISIBLE_CATS] ?: d.libraryVisibleCategoriesJson,
            dislikedTrackIdsJson = p[Keys.DISLIKED_TRACKS] ?: d.dislikedTrackIdsJson,
            savedSafTreeUrisJson = p[Keys.SAVED_SAF_TREES] ?: d.savedSafTreeUrisJson,
            unlockedThemeIdsJson = p[Keys.UNLOCKED_THEMES] ?: d.unlockedThemeIdsJson,
            unlockedGeometryIdsJson = p[Keys.UNLOCKED_GEOMS] ?: d.unlockedGeometryIdsJson
        )
    }

    val settingsFlow: Flow<OrngSettingsState> = context.orngDataStore.data.map { readState(it) }

    suspend fun update(transform: (OrngSettingsState) -> OrngSettingsState) {
        context.orngDataStore.edit { p ->
            val next = transform(readState(p))
            p[Keys.PRO_SETTINGS_JSON] = settingsJson.encodeToString(next)
            p[Keys.WALKTHROUGH_DONE] = next.walkthroughCompleted
            p[Keys.THEME_ID] = next.activeThemeId
            p[Keys.ACTIVE_TRACK_ID] = next.activeTrackId
            p[Keys.ACTIVE_POS_MS] = next.activePositionMs
        }
    }

    suspend fun restoreFromState(next: OrngSettingsState) {
        update { next }
    }
}

fun parseFloatList(json: String, expectedSize: Int = 10): List<Float> = runCatching {
    val parsed = Json.decodeFromString<List<Float>>(json)
    if (parsed.size == expectedSize) parsed else List(expectedSize) { parsed.getOrElse(it) { 0f } }
}.getOrDefault(List(expectedSize) { 0f })

fun encodeFloatList(values: List<Float>): String = Json.encodeToString(values)
