package com.example.orng

import android.app.Application
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.orng.audio.AmbientAudioEngine
import com.example.orng.audio.AmbientLevels
import com.example.orng.audio.AudioAnalysisBus
import com.example.orng.audio.AudioTelemetry
import com.example.orng.audio.DetectedSongResult
import com.example.orng.audio.DspStudioPreset
import com.example.orng.audio.EqPresets
import com.example.orng.audio.KaraokeEngineMode
import com.example.orng.audio.KaraokeStudioPreset
import com.example.orng.audio.OrngPlaybackService
import com.example.orng.audio.StreamPlaybackModeController
import com.example.orng.audio.WavTrimmerExporter
import com.example.orng.companion.CartoonTransitionEvent
import com.example.orng.companion.CompanionCatalog
import com.example.orng.companion.CompanionStateManager
import com.example.orng.companion.CompanionUiSnapshot
import com.example.orng.companion.WeirdCartoonCast
import com.example.orng.data.ArcadeScoreEntity
import com.example.orng.data.AudioImporter
import com.example.orng.data.BackupManager
import com.example.orng.data.BookmarkEntity
import com.example.orng.data.CoinLedgerEntity
import com.example.orng.data.CompanionEntity
import com.example.orng.data.CustomEqPresetEntity
import com.example.orng.data.CustomThemeEntity
import com.example.orng.data.DemoLibraryGenerator
import com.example.orng.data.ImportProgress
import com.example.orng.data.ListeningEventEntity
import com.example.orng.data.LyricsEntity
import com.example.orng.data.OrngDatabase
import com.example.orng.data.OrngPreferences
import com.example.orng.data.OrngSettingsState
import com.example.orng.data.PlaylistEntity
import com.example.orng.data.PlaylistTrackCrossRef
import com.example.orng.data.RepeatModeState
import com.example.orng.data.ShelfDecorEntity
import com.example.orng.data.ShelfEntity
import com.example.orng.data.ShelfItemEntity
import com.example.orng.data.ShuffleModeState
import com.example.orng.data.TrackEntity
import com.example.orng.data.TrackSanitizer
import com.example.orng.data.VisualizerPresetEntity
import com.example.orng.data.WidgetLayoutEntity
import com.example.orng.data.encodeFloatList
import com.example.orng.data.parseFloatList
import com.example.orng.lyrics.LrcParser
import com.example.orng.lyrics.LyricDisplayRule
import com.example.orng.lyrics.LyricsFetchStatus
import com.example.orng.lyrics.LyricsProvider
import com.example.orng.lyrics.LyricsTranslator
import com.example.orng.lyrics.OnlineLyricsRepository
import com.example.orng.lyrics.ParsedLyrics
import com.example.orng.online.ActiveNativePlayerCoordinator
import com.example.orng.online.BounzeOnlineService
import com.example.orng.online.IcyNowPlayingInfo
import com.example.orng.online.OfflineDownloadItem
import com.example.orng.online.OfflineMediaDownloader
import com.example.orng.online.OnlineRadioStation
import com.example.orng.online.StreamHealthProbeResult
import com.example.orng.online.YouTubeCatalogService
import com.example.orng.online.YouTubeMusicService
import com.example.orng.online.YouTubeOfficialMetadataResolver
import com.example.orng.online.YouTubeStreamVersionRouter
import com.example.orng.online.YtMusicItem
import com.example.orng.online.YtResolvedStreams
import com.example.orng.visualizer.VisualizerConfig
import com.example.orng.widgets.WidgetCommandBus
import com.example.orng.widgets.WidgetSyncManager
import com.example.ui.theme.AlbumArtPastelExtractor
import com.example.ui.theme.BorderStyle
import com.example.ui.theme.DecorativeOverlay
import com.example.ui.theme.OrngThemePalette
import com.example.ui.theme.OrngThemes
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs

data class ToastMessage(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null
)

data class PlaybackUiState(
    val currentTrack: TrackEntity? = null,
    val queue: List<TrackEntity> = emptyList(),
    val queueIndex: Int = 0,
    val historyIds: List<String> = emptyList(),
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val abLoopStartMs: Long? = null,
    val abLoopEndMs: Long? = null,
    val volume: Float = 1f,
    val isMuted: Boolean = false,
    val sleepRemainingSec: Int = 0,
    val pomodoroRemainingSec: Int = 25 * 60,
    val pomodoroTotalSec: Int = 25 * 60,
    val pomodoroRunning: Boolean = false,
    val pomodoroSessionsCompleted: Int = 0
)

data class NativeStreamSessionState(
    val isTheaterOpen: Boolean = false,
    val isVideoMode: Boolean = false,
    val isFullscreenRequested: Boolean = false,
    val isResolvingStream: Boolean = false,
    val activeVideoId: String? = null,
    val activeItem: YtMusicItem? = null,
    val resolvedStreams: YtResolvedStreams? = null,
    val streamQueue: List<YtMusicItem> = emptyList(),
    val streamQueueIndex: Int = 0,
    val recentStreams: List<YtMusicItem> = emptyList(),
    val activeRadioStation: OnlineRadioStation? = null,
    val radioNowPlaying: IcyNowPlayingInfo? = null,
    val streamHealth: StreamHealthProbeResult? = null,
    val autoRecoveryAttempts: Int = 0
)

class OrngViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    val db: OrngDatabase = OrngDatabase.getInstance(context)
    val prefs: OrngPreferences = OrngPreferences(context)
    val importer: AudioImporter = AudioImporter(context, db)
    val backupManager: BackupManager = BackupManager(context, db, prefs)
    private val ambientEngine: AmbientAudioEngine = AmbientAudioEngine()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null

    private val deletedBlocklistFile: File = File(context.filesDir, "deleted_tracks_blocklist.json")
    private val _deletedTrackKeys: MutableStateFlow<Set<String>> = MutableStateFlow(loadDeletedTrackKeys())

    private val streamResolutionCache = ConcurrentHashMap<String, Pair<Long, YtResolvedStreams>>()
    private val streamCacheTtlMs = 20 * 60 * 1000L

    private val _nativeStreamSession = MutableStateFlow(NativeStreamSessionState())
    val nativeStreamSession: StateFlow<NativeStreamSessionState> = _nativeStreamSession.asStateFlow()

    private var icyPollJob: Job? = null
    private var streamPrefetchJob: Job? = null
    private var ytPlayJob: Job? = null
    private var lastWidgetLrcCacheKey: String = ""
    private var lastWidgetParsedLrc: com.example.orng.lyrics.ParsedLyrics? = null
    private val playbackRequestToken = AtomicLong(0L)
    private val streamErrorRetryIds = ConcurrentHashMap<String, Int>()
    private val silentTrackRecoveryIds = ConcurrentHashMap<String, Int>()

    // Optimistic synchronous settings stream so font/theme/dark-mode taps recompose on the very next frame (<16ms!)
    private val _optimisticSettings = MutableStateFlow<OrngSettingsState?>(null)
    val settings: StateFlow<OrngSettingsState> = combine(
        prefs.settingsFlow,
        _optimisticSettings
    ) { persisted, optimistic ->
        optimistic ?: persisted
    }.stateIn(viewModelScope, SharingStarted.Eagerly, OrngSettingsState())

    val tracks: StateFlow<List<TrackEntity>> = combine(
        db.trackDao().observeAllTracks(),
        _deletedTrackKeys
    ) { list, deleted ->
        list.filter {
            it.isLocalFile &&
                !deleted.contains(it.id) &&
                !deleted.contains(it.uriString) &&
                !TrackSanitizer.isGarbageTrack(it)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val allLyrics: StateFlow<List<LyricsEntity>> = db.lyricsDao().observeAllLyrics()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val playlists: StateFlow<List<PlaylistEntity>> = db.playlistDao().observePlaylists()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val playlistRefs: StateFlow<List<PlaylistTrackCrossRef>> = db.playlistDao().observePlaylistTrackRefs()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val shelves: StateFlow<List<ShelfEntity>> = db.shelfDao().observeShelves()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val shelfItems: StateFlow<List<ShelfItemEntity>> = db.shelfDao().observeShelfItems()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val shelfDecor: StateFlow<List<ShelfDecorEntity>> = db.shelfDao().observeShelfDecor()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val companionState: StateFlow<CompanionEntity> = db.companionDao().observeCompanion()
        .combine(MutableStateFlow(Unit)) { entity, _ -> entity ?: CompanionEntity() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, CompanionEntity())

    val coinLedger: StateFlow<List<CoinLedgerEntity>> = db.companionDao().observeCoinLedger()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val arcadeScores: StateFlow<List<ArcadeScoreEntity>> = db.arcadeAndStatsDao().observeArcadeScores()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val listeningEvents: StateFlow<List<ListeningEventEntity>> = db.arcadeAndStatsDao().observeListeningEvents()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val customThemes: StateFlow<List<CustomThemeEntity>> = db.customizationDao().observeCustomThemes()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val customEqPresets: StateFlow<List<CustomEqPresetEntity>> = db.customizationDao().observeCustomEqPresets()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val visualizerPresets: StateFlow<List<VisualizerPresetEntity>> = db.customizationDao().observeVisualizerPresets()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val widgetLayouts: StateFlow<List<WidgetLayoutEntity>> = db.customizationDao().observeWidgetLayouts()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val telemetry: StateFlow<AudioTelemetry> = AudioAnalysisBus.telemetry

    val companionManager: CompanionStateManager = CompanionStateManager()
    val companionUiState: StateFlow<CompanionUiSnapshot> = companionManager.snapshot
    private val _isLyricsMode: MutableStateFlow<Boolean> = MutableStateFlow(false)

    private val _playback: MutableStateFlow<PlaybackUiState> = MutableStateFlow(PlaybackUiState())
    val playback: StateFlow<PlaybackUiState> = _playback.asStateFlow()

    private val _visualizerConfig: MutableStateFlow<VisualizerConfig> = MutableStateFlow(VisualizerConfig())
    val visualizerConfig: StateFlow<VisualizerConfig> = _visualizerConfig.asStateFlow()

    private val _importProgress: MutableStateFlow<ImportProgress?> = MutableStateFlow(null)
    val importProgress: StateFlow<ImportProgress?> = _importProgress.asStateFlow()

    private val _toast: MutableStateFlow<ToastMessage?> = MutableStateFlow(null)
    val toast: StateFlow<ToastMessage?> = _toast.asStateFlow()

    private val _autoScanStatus: MutableStateFlow<String> = MutableStateFlow("Ready")
    val autoScanStatus: StateFlow<String> = _autoScanStatus.asStateFlow()

    private val _hasAudioPermission: MutableStateFlow<Boolean> = MutableStateFlow(checkAudioPermission())
    val hasAudioPermission: StateFlow<Boolean> = _hasAudioPermission.asStateFlow()

    private val _lyricsFetchStatus: MutableStateFlow<LyricsFetchStatus> = MutableStateFlow(LyricsFetchStatus())
    val lyricsFetchStatus: StateFlow<LyricsFetchStatus> = _lyricsFetchStatus.asStateFlow()

    private val _cartoonTransition: MutableStateFlow<CartoonTransitionEvent?> = MutableStateFlow(null)
    val cartoonTransition: StateFlow<CartoonTransitionEvent?> = _cartoonTransition.asStateFlow()

    val offlineDownloads: StateFlow<List<OfflineDownloadItem>> = OfflineMediaDownloader.downloads
    val activeDownloadTasks = OfflineMediaDownloader.activeTasks

    private val _pronunciationByTrack = MutableStateFlow(emptyMap<String, String>())
    val pronunciationByTrack = _pronunciationByTrack.asStateFlow()

    private val _youtubeFallbackEvent: MutableStateFlow<Pair<Long, String>?> = MutableStateFlow(null)
    val youtubeFallbackEvent: StateFlow<Pair<Long, String>?> = _youtubeFallbackEvent.asStateFlow()

    private var lyricsFetchJob: Job? = null

    private val _extractedArtTheme: MutableStateFlow<OrngThemePalette?> = MutableStateFlow(null)
    private val _forceDarkOverride: MutableStateFlow<Boolean?> = MutableStateFlow(null)

    private val _baseAndArtPalette: StateFlow<OrngThemePalette> = combine(
        settings,
        customThemes,
        _extractedArtTheme
    ) { s, customs, artTheme ->
        val customMatch = customs.firstOrNull { it.id == s.activeThemeId }
        val base = customMatch?.toPalette() ?: OrngThemes.byId(s.activeThemeId)
        if (s.albumArtTintEnabled && artTheme != null && artTheme.isDark == base.isDark) artTheme else base
    }.stateIn(viewModelScope, SharingStarted.Eagerly, OrngThemes.AcidLimeBrutal)

    val activePalette: StateFlow<OrngThemePalette> = combine(
        _baseAndArtPalette,
        _forceDarkOverride
    ) { tinted, forceDark ->
        val raw = when {
            forceDark == true && !tinted.isDark -> tinted.copy(
                isDark = true,
                bg = Color(0xFF0C0D12),
                surface = Color(0xFF151722),
                surface2 = Color(0xFF1F2232),
                ink = Color(0xFFF8F9FC),
                inkMuted = Color(0xFFB8C0D4),
                accent = Color(0xFFCCFF00),
                accent2 = Color(0xFFC7B8FF),
                cardHighlight = Color(0xFF323952),
                borderColor = Color(0xFFCCFF00),
                fontWeightBoost = true
            )
            forceDark == false && tinted.isDark -> tinted.copy(
                isDark = false,
                bg = Color(0xFFFAF8F0),
                surface = Color(0xFFFFFFFF),
                surface2 = Color(0xFFF1EFE6),
                ink = Color(0xFF141218),
                inkMuted = Color(0xFF4E4A59),
                borderColor = Color(0xFF141218)
            )
            else -> tinted
        }

        if (raw.isDark) {
            val safeBg = if (AlbumArtPastelExtractor.contrastRatio(Color.White, raw.bg) < 7.0f) Color(0xFF0C0D12) else raw.bg
            val safeSurface = if (AlbumArtPastelExtractor.contrastRatio(Color.White, raw.surface) < 5.5f) Color(0xFF151722) else raw.surface
            val safeSurface2 = if (AlbumArtPastelExtractor.contrastRatio(Color.White, raw.surface2) < 4.5f) Color(0xFF1F2232) else raw.surface2
            val safeInk = AlbumArtPastelExtractor.ensureReadableInk(raw.ink, safeSurface)
            val safeMuted = if (AlbumArtPastelExtractor.contrastRatio(raw.inkMuted, safeSurface) < 4.2f) Color(0xFFB8C0D4) else raw.inkMuted
            val safeAccent = if (AlbumArtPastelExtractor.contrastRatio(raw.accent, safeSurface) < 3.4f) Color(0xFFCCFF00) else raw.accent
            val safeOnAccent = AlbumArtPastelExtractor.ensureReadableInk(Color(0xFF111111), safeAccent)
            val safeBorder = if (AlbumArtPastelExtractor.contrastRatio(raw.borderColor, safeBg) < 3.0f) Color(0xFFE2E8F0) else raw.borderColor
            val safeHighlight = if (AlbumArtPastelExtractor.contrastRatio(safeInk, raw.cardHighlight) < 4.5f) Color(0xFF262A3C) else raw.cardHighlight
            raw.copy(
                bg = safeBg,
                surface = safeSurface,
                surface2 = safeSurface2,
                ink = safeInk,
                inkMuted = safeMuted,
                accent = safeAccent,
                onAccent = safeOnAccent,
                borderColor = safeBorder,
                cardHighlight = safeHighlight
            )
        } else {
            val safeInk = AlbumArtPastelExtractor.ensureReadableInk(raw.ink, raw.surface)
            val safeOnAccent = AlbumArtPastelExtractor.ensureReadableInk(raw.onAccent, raw.accent)
            raw.copy(ink = safeInk, onAccent = safeOnAccent)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, OrngThemes.AcidLimeBrutal)

    private var sleepJob: Job? = null
    private var pomodoroJob: Job? = null
    private var playbackTickAccum = 0
    private var lastWidgetPushMs = 0L

    private val widgetCommandReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val cmd = intent?.getStringExtra(WidgetCommandBus.EXTRA_CMD) ?: return
            val arg = intent.getStringExtra(WidgetCommandBus.EXTRA_ARG) ?: ""
            when (cmd) {
                "TOGGLE_PLAY" -> togglePlayPause()
                "NEXT" -> skipNext()
                "PREV" -> skipPrevious()
                "SHUFFLE" -> cycleShuffleMode()
                "TOGGLE_FAVORITE" -> _playback.value.currentTrack?.let { toggleFavorite(it) }
                "TOGGLE_TIMER" -> togglePomodoro()
                "RESET_TIMER" -> resetPomodoro()
                "PLAY_ALBUM" -> {
                    val match = tracks.value.firstOrNull { it.album.equals(arg, ignoreCase = true) }
                        ?: tracks.value.firstOrNull()
                    match?.let { playTrack(it) }
                }
            }
        }
    }

    private val safeCoroutineHandler = CoroutineExceptionHandler { _, throwable ->
        android.util.Log.e("OrngViewModel", "Guarded coroutine exception prevented crash", throwable)
    }

    init {
        StreamPlaybackModeController.lockAudioOnly()

        ActiveNativePlayerCoordinator.registerBackgroundAudioStopper {
            stopBackgroundPlaybackForVideo()
        }

        ContextCompat.registerReceiver(
            context,
            widgetCommandReceiver,
            IntentFilter(WidgetCommandBus.ACTION_ORNG_WIDGET_CMD),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        viewModelScope.launch(safeCoroutineHandler) {
            DemoLibraryGenerator.ensureInitialized(db, context)
            runCatching {
                db.trackDao().getAllTracksOnce()
                    .filter { !it.isLocalFile || TrackSanitizer.isGarbageTrack(it) }
                    .forEach { db.trackDao().deleteTrack(it.id) }
            }
            OfflineMediaDownloader.refreshDownloads(context)
            loadPronunciationCacheFromDisk()
            connectMediaController()
            if (settings.value.autoScanOnLaunch) {
                runAutoDiscovery(showFeedback = false)
            }
            healWeakCachedTranslationsInBackground()
        }

        viewModelScope.launch(safeCoroutineHandler) {
            combine(playback, telemetry, settings, _isLyricsMode) { pb, tel, st, lyricsActive ->
                Triple(pb, tel, st) to lyricsActive
            }.collect { (triple, lyricsActive) ->
                val (pb, tel, st) = triple
                companionManager.onContextChanged(
                    isPlaying = pb.isPlaying,
                    telemetry = tel,
                    bpm = pb.currentTrack?.bpm ?: 104,
                    moodBadge = st.moodBadge,
                    isLyricsMode = lyricsActive,
                    isStudying = pb.pomodoroRunning
                )
            }
        }

        viewModelScope.launch {
            settings.collect { s ->
                ambientEngine.updateLevels(
                    AmbientLevels(
                        rain = s.ambientRain,
                        cafe = s.ambientCafe,
                        vinyl = s.ambientVinyl,
                        ocean = s.ambientOcean,
                        fireplace = s.ambientFire,
                        brownNoise = s.ambientNoise
                    )
                )
            }
        }

        viewModelScope.launch {
            tracks.collect { list ->
                val cur = _playback.value
                val isPlayingOnlineStream = cur.currentTrack?.let {
                    it.id.startsWith("yt_") || it.id.startsWith("stream_")
                } == true
                if (isPlayingOnlineStream) return@collect

                if (list.isEmpty()) {
                    if (cur.currentTrack != null || cur.queue.isNotEmpty()) {
                        mediaController?.stop()
                        mediaController?.clearMediaItems()
                        _playback.value = PlaybackUiState(
                            volume = cur.volume,
                            isMuted = cur.isMuted,
                            sleepRemainingSec = cur.sleepRemainingSec,
                            pomodoroRemainingSec = cur.pomodoroRemainingSec,
                            pomodoroRunning = cur.pomodoroRunning,
                            pomodoroSessionsCompleted = cur.pomodoroSessionsCompleted
                        )
                        prefs.update { it.copy(activeTrackId = "", activePositionMs = 0L) }
                    }
                    return@collect
                }

                val currentStillExists = cur.currentTrack?.let { ct -> list.any { it.id == ct.id } } ?: false
                if (cur.queue.isEmpty() || !currentStillExists) {
                    val savedId = settings.value.activeTrackId
                    val startTrack = list.firstOrNull { it.id == savedId } ?: list.first()
                    val startIndex = list.indexOf(startTrack).coerceAtLeast(0)
                    _playback.value = cur.copy(
                        currentTrack = startTrack,
                        queue = list,
                        queueIndex = startIndex,
                        durationMs = startTrack.durationMs
                    )
                    updateArtTintForTrack(startTrack)
                    syncControllerQueue(list, startIndex, autoPlay = false)
                }
            }
        }

        // 45 ms (~22 Hz) playback clock for low-latency synced lyrics & waveform tracking
        viewModelScope.launch {
            while (true) {
                delay(45L)
                val mc = mediaController
                if (mc != null) {
                    val pos = mc.currentPosition.coerceAtLeast(0L)
                    val dur = mc.duration.takeIf { it > 0 } ?: _playback.value.currentTrack?.durationMs ?: 0L
                    val playing = mc.isPlaying
                    val cur = _playback.value

                    val a = cur.abLoopStartMs
                    val b = cur.abLoopEndMs
                    if (playing && a != null && b != null && b > a + 500L && pos >= b) {
                        mc.seekTo(a)
                    }

                    if (cur.isPlaying != playing || cur.positionMs != pos || cur.durationMs != dur) {
                        _playback.value = cur.copy(
                            isPlaying = playing,
                            positionMs = pos,
                            durationMs = dur
                        )
                    }

                    if (playing && !cur.isMuted && cur.volume > 0.05f) {
                        playbackTickAccum++
                        if (playbackTickAccum >= 222) { // ~10 seconds at 45 ms/tick
                            playbackTickAccum = 0
                            onRealPlaybackChunk(cur.currentTrack)
                        }
                    }

                    val curTrack = cur.currentTrack
                    if (playing && curTrack != null) {
                        val lyr = allLyrics.value.firstOrNull { it.trackId == curTrack.id }
                        if (lyr != null && lyr.lrcText.isNotBlank()) {
                            val cacheKey = "${curTrack.id}|${lyr.lrcText.hashCode()}|${lyr.translationText.hashCode()}"
                            val parsed = if (cacheKey == lastWidgetLrcCacheKey && lastWidgetParsedLrc != null) {
                                lastWidgetParsedLrc!!
                            } else {
                                LrcParser.parse(lyr.lrcText, lyr.translationText).also {
                                    lastWidgetLrcCacheKey = cacheKey
                                    lastWidgetParsedLrc = it
                                }
                            }
                            val effectivePosForLyrics = if (curTrack.id.startsWith("stream_")) {
                                com.example.orng.lyrics.LiveRadioLyricsBus.currentSongClockMs()
                            } else {
                                pos
                            }
                            val idx = if (effectivePosForLyrics >= 0L) {
                                LrcParser.activeLineIndex(parsed, effectivePosForLyrics, lyr.offsetMs)
                            } else -1
                            val l1 = parsed.lines.getOrNull(idx)?.text.orEmpty()
                            val l2 = parsed.lines.getOrNull(idx + 1)?.text.orEmpty()
                            if (l1 != WidgetSyncManager.liveLyricCurrent || l2 != WidgetSyncManager.liveLyricNext) {
                                WidgetSyncManager.updateLiveLyricsBuffer(l1, l2)
                                pushWidgets()
                            }
                        }
                    }
                }
            }
        }
    }

    fun stopBackgroundPlaybackForVideo() {
        viewModelScope.launch(Dispatchers.Main.immediate) {
            stopIcyMetadataPolling()
            mediaController?.let { mc ->
                runCatching {
                    mc.playWhenReady = false
                    mc.pause()
                    mc.stop()
                    mc.clearMediaItems()
                }
            }
            if (_playback.value.isPlaying) {
                _playback.value = _playback.value.copy(isPlaying = false)
            }
        }
    }

    private fun ensureAudibleVolumeState(): Float {
        val cur = _playback.value
        val restoredVol = if (cur.volume <= 0.05f) 1f else cur.volume.coerceIn(0.05f, 1f)
        if (cur.isMuted || cur.volume != restoredVol) {
            _playback.value = cur.copy(isMuted = false, volume = restoredVol)
        }
        return restoredVol
    }

    private fun enforceStereoControllerConfig(mc: MediaController, audibleVolume: Float) {
        runCatching {
            val disableVideoTrack = !StreamPlaybackModeController.isVideoTheaterActive
            mc.trackSelectionParameters = mc.trackSelectionParameters
                .buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, disableVideoTrack)
                .setPreferredAudioMimeTypes(
                    MimeTypes.AUDIO_AAC,
                    MimeTypes.AUDIO_OPUS,
                    MimeTypes.AUDIO_MPEG
                )
                .build()
        }
        mc.volume = if (_playback.value.isMuted) 0f else audibleVolume
    }

    private fun buildSmartTrackMediaItem(t: TrackEntity): MediaItem {
        val uriStr = t.uriString.trim()
        val lower = uriStr.lowercase(Locale.US)
        val builder = MediaItem.Builder()
            .setMediaId(t.id)
            .setUri(Uri.parse(uriStr))
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(t.title)
                    .setArtist(t.artist)
                    .setAlbumTitle(t.album)
                    .setArtworkUri(t.artUri?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) })
                    .build()
            )
        when {
            lower.contains(".m3u8") || lower.contains("manifest/hls") || lower.contains("/hls/") ->
                builder.setMimeType(MimeTypes.APPLICATION_M3U8)
            lower.contains(".mpd") || lower.contains("manifest/dash") ->
                builder.setMimeType(MimeTypes.APPLICATION_MPD)
        }
        return builder.build()
    }

    fun getCachedResolvedStreams(videoId: String): YtResolvedStreams? {
        val entry = streamResolutionCache[videoId] ?: return null
        if (System.currentTimeMillis() - entry.first > streamCacheTtlMs) {
            streamResolutionCache.remove(videoId)
            return null
        }
        return entry.second
    }

    fun cacheResolvedStreams(streams: YtResolvedStreams) {
        if (streams.videoId.isNotBlank()) {
            streamResolutionCache[streams.videoId] = System.currentTimeMillis() to streams
        }
    }

    fun prefetchStreamForVideoId(videoId: String) {
        if (videoId.isBlank() || videoId.startsWith("search_")) return
        if (getCachedResolvedStreams(videoId) != null) return
        streamPrefetchJob?.cancel()
        streamPrefetchJob = viewModelScope.launch(Dispatchers.IO) {
            val resolved = withTimeoutOrNull(7500L) { YouTubeMusicService.resolveStreams(videoId) }
            if (resolved != null) {
                cacheResolvedStreams(resolved)
            }
        }
    }

    /**
     * Opens Native Video Theater cleanly from Audio mode:
     * Captures the current playback position so the video resumes right where audio left off.
     * Routes to the Official Music Video / Official Performance Video via `YouTubeStreamVersionRouter`.
     * Immediately resolves and populates `resolvedStreams` into `_nativeStreamSession` so the
     * video theater never displays a blank black screen.
     */
    fun openNativeStreamTheater(videoMode: Boolean = true) {
        if (videoMode) {
            val resumeMs = _playback.value.positionMs.coerceAtLeast(0L)
            val currentItem = _nativeStreamSession.value.activeItem
                ?: _playback.value.currentTrack?.let { trk ->
                    YtMusicItem(
                        videoId = trk.id.removePrefix("yt_"),
                        title = trk.title,
                        artist = trk.artist,
                        album = trk.album,
                        durationSec = (trk.durationMs / 1000L).coerceAtLeast(180L),
                        thumbnailUrl = trk.artUri.orEmpty(),
                        isVideo = com.example.orng.online.ExactVideoSelectionLock.isLocked(trk.id.removePrefix("yt_")) ||
                            trk.album.contains("Video", ignoreCase = true) ||
                            trk.genre.contains("Video", ignoreCase = true)
                    )
                }

            StreamPlaybackModeController.openVideoTheater(mediaController, resumePositionMs = resumeMs)
            stopBackgroundPlaybackForVideo()

            if (currentItem != null) {
                val isUnofficialLocked = com.example.orng.online.ExactVideoSelectionLock.isUnofficialLocked(currentItem.videoId)
                val alreadyOfficialMv = currentItem.isVideo &&
                    currentItem.videoId.length == 11 &&
                    !currentItem.artist.lowercase(Locale.US).endsWith("- topic") &&
                    !com.example.orng.online.OfficialVideoFilter.isLikelyUnofficialUpload(currentItem)
                if (isUnofficialLocked && currentItem.videoId.length == 11) {
                    com.example.orng.online.ExactVideoSelectionLock.lock(
                        videoId = currentItem.videoId,
                        title = currentItem.title,
                        artist = currentItem.artist,
                        thumbnailUrl = currentItem.thumbnailUrl,
                        isUnofficialUpload = true
                    )
                }
                _nativeStreamSession.value = _nativeStreamSession.value.copy(
                    isTheaterOpen = true,
                    isVideoMode = true,
                    isResolvingStream = true,
                    activeItem = currentItem.copy(isVideo = true)
                )
                viewModelScope.launch(safeCoroutineHandler) {
                    if (isUnofficialLocked || alreadyOfficialMv) {
                        playYouTubeMusicItem(currentItem.copy(isVideo = true), openVideo = true)
                        return@launch
                    }
                    // Switching from Official Audio -> Official Music Video: force isVideo=false seed so
                    // router EXCLUDES the static Topic audio videoId and switches to the real Official MV
                    val audioSeed = currentItem.copy(isVideo = false)
                    val officialMeta = withTimeoutOrNull(2500L) {
                        YouTubeOfficialMetadataResolver.resolve(
                            videoId = audioSeed.videoId,
                            rawTitle = audioSeed.title,
                            rawChannel = audioSeed.artist,
                            fallbackThumbnailUrl = audioSeed.thumbnailUrl
                        )
                    }
                    val officialVideoItem = withTimeoutOrNull(5000L) {
                        YouTubeStreamVersionRouter.resolveBestOfficialVideoItem(audioSeed, officialMeta)
                    } ?: audioSeed.copy(isVideo = true)
                    playYouTubeMusicItem(officialVideoItem.copy(isVideo = true), openVideo = true)
                }
                return
            }
        } else {
            switchCurrentTrackToOfficialAudio()
            return
        }

        _nativeStreamSession.value = _nativeStreamSession.value.copy(
            isTheaterOpen = videoMode,
            isVideoMode = videoMode
        )
    }

    /**
     * Seamlessly hands off the exact audio of the currently playing video (official MV, cover,
     * unofficial upload, or local/offline video) to the foreground OrngPlaybackService at the exact
     * playback position so users can keep listening while navigating anywhere in the app or outside it.
     */
    fun continueVideoAudioInBackground(
        resumePositionMs: Long = -1L,
        onlyIfPlaying: Boolean = false
    ) {
        val handover = ActiveNativePlayerCoordinator.captureAndStopActiveVideoPlayer()
        if (onlyIfPlaying && handover?.wasPlaying != true) return
        val curTrack = _playback.value.currentTrack
        val curSession = _nativeStreamSession.value
        val exactPos = when {
            resumePositionMs > 0L -> resumePositionMs
            handover != null && handover.positionMs > 0L -> handover.positionMs
            else -> 0L
        }

        StreamPlaybackModeController.lockAudioOnly(mediaController)
        _nativeStreamSession.value = curSession.copy(
            isTheaterOpen = false,
            isVideoMode = false,
            isFullscreenRequested = false
        )
        if (curTrack == null) return

        // Direct handoff URL from active video player, cached resolved streams, or local video URI
        val directAudioUrl = handover?.audioUrl?.takeIf { it.isNotBlank() }
            ?: curSession.resolvedStreams?.audioStreamUrl?.takeIf { it.isNotBlank() }
            ?: curSession.resolvedStreams?.videoVariants?.firstOrNull { it.isMuxed }?.videoUrl?.takeIf { it.isNotBlank() }
            ?: curTrack.uriString.takeIf {
                it.startsWith("content://") || it.startsWith("file://") || it.contains("googlevideo.com", ignoreCase = true)
            }

        if (!directAudioUrl.isNullOrBlank()) {
            val myToken = playbackRequestToken.incrementAndGet()
            val bgTrack = curTrack.copy(
                uriString = directAudioUrl,
                durationMs = handover?.durationMs?.takeIf { it > 0L } ?: curTrack.durationMs,
                codec = if (curTrack.id.startsWith("yt_")) "VIDEO AUDIO" else curTrack.codec
            )
            playTrackInternal(bgTrack, listOf(bgTrack), expectedToken = myToken)
            if (exactPos > 1_200L) {
                viewModelScope.launch {
                    delay(260L)
                    if (myToken == playbackRequestToken.get()) {
                        seekTo(exactPos)
                    }
                }
            }
            return
        }

        // Local file or non-YouTube track fallback
        if (!curTrack.id.startsWith("yt_")) {
            if (exactPos > 0L) seekTo(exactPos)
            if (!_playback.value.isPlaying) togglePlayPause()
            return
        }

        val currentVid = handover?.videoId?.takeIf { it.length == 11 } ?: curTrack.id.removePrefix("yt_")
        if (currentVid.length == 11) {
            com.example.orng.online.ExactVideoSelectionLock.lock(
                videoId = currentVid,
                title = curTrack.title,
                artist = curTrack.artist,
                thumbnailUrl = curTrack.artUri.orEmpty(),
                isUnofficialUpload = true
            )
        }
        val baseItem = curSession.activeItem ?: YtMusicItem(
            videoId = currentVid,
            title = curTrack.title,
            artist = curTrack.artist,
            album = curTrack.album,
            durationSec = (curTrack.durationMs / 1000L).coerceAtLeast(180L),
            thumbnailUrl = curTrack.artUri.orEmpty(),
            isVideo = false
        )
        playYouTubeMusicItem(
            item = baseItem.copy(videoId = currentVid, isVideo = false),
            openVideo = false
        )
        if (exactPos > 1_200L) {
            viewModelScope.launch {
                delay(900L)
                if (_playback.value.currentTrack?.id == "yt_$currentVid") {
                    seekTo(exactPos)
                }
            }
        }
    }

    fun switchCurrentTrackToOfficialAudio(resumePositionMs: Long = -1L) {
        continueVideoAudioInBackground(resumePositionMs = resumePositionMs, onlyIfPlaying = false)
    }

    fun closeNativeStreamTheater() {
        continueVideoAudioInBackground(resumePositionMs = -1L, onlyIfPlaying = false)
    }

    fun setNativeStreamFullscreen(enabled: Boolean) {
        _nativeStreamSession.value = _nativeStreamSession.value.copy(
            isFullscreenRequested = enabled
        )
    }

    private fun startIcyMetadataPolling(streamUrl: String) {
        com.example.orng.lyrics.LiveRadioLyricsBus.clearIfDifferentStream(streamUrl)
        icyPollJob?.cancel()
        icyPollJob = viewModelScope.launch {
            val probe = BounzeOnlineService.probeStreamHealth(streamUrl)
            _nativeStreamSession.value = _nativeStreamSession.value.copy(streamHealth = probe)
            var lastMatchedSongKey = ""
            var lastInStreamEventAt = 0L

            suspend fun handleDetectedIcySong(
                rawStreamTitle: String,
                icyArtist: String,
                icyTitle: String,
                stationNameFallback: String,
                songAnchorWallMs: Long,
                isExactTransition: Boolean
            ) {
                val curTrack = _playback.value.currentTrack ?: return
                if (!curTrack.id.startsWith("stream_")) return
                val stationName = _nativeStreamSession.value.activeRadioStation?.name
                    ?: stationNameFallback.ifBlank { curTrack.title }
                val exactSong = OnlineLyricsRepository.extractExactRadioSong(
                    icyRawTitle = rawStreamTitle,
                    icyArtist = icyArtist,
                    stationName = stationName
                ) ?: return
                val key = "${exactSong.artist.lowercase(Locale.US)}|${exactSong.title.lowercase(Locale.US)}"
                if (key == lastMatchedSongKey) return
                lastMatchedSongKey = key

                // Clear stale previous-song lyrics IMMEDIATELY on song change so old lyrics never linger
                com.example.orng.lyrics.LiveRadioLyricsBus.clearSongLyrics(streamUrl)
                _pronunciationByTrack.value = _pronunciationByTrack.value - curTrack.id
                runCatching { db.lyricsDao().upsertLyrics(LyricsEntity(trackId = curTrack.id, lrcText = "", translationText = "")) }

                val lyricRes = OnlineLyricsRepository.fetchLyricsForRadioStream(
                    icyRawTitle = rawStreamTitle,
                    icyArtist = icyArtist,
                    stationName = stationName
                )
                if (lyricRes != null && lyricRes.lrcText.isNotBlank()) {
                    persistThreeLineLyricsForTrack(
                        trackId = curTrack.id,
                        lrcText = lyricRes.lrcText,
                        isWordSynced = lyricRes.isWordSynced,
                        existingOffsetMs = 0L,
                        forceReTranslate = true
                    )
                    val savedEntity = runCatching { allLyrics.value.firstOrNull { it.trackId == curTrack.id } }.getOrNull()
                    com.example.orng.lyrics.LiveRadioLyricsBus.publish(
                        streamUrl = streamUrl,
                        songTitle = exactSong.title,
                        songArtist = exactSong.artist,
                        lrcText = lyricRes.lrcText,
                        translationText = savedEntity?.translationText?.ifBlank { lyricRes.translationText } ?: lyricRes.translationText,
                        pronunciationText = _pronunciationByTrack.value[curTrack.id].orEmpty(),
                        initialAnchorSongMs = 0L,
                        initialAnchorWallMs = songAnchorWallMs,
                        isAudioLocked = isExactTransition,
                        startClockImmediately = true
                    )
                }
            }

            // Tier 1: Real-time push collector directly from ExoPlayer in-stream IcyInfo (sub-second transition accuracy!)
            launch {
                com.example.orng.lyrics.LiveRadioLyricsBus.icyEvent.collect { ev ->
                    if (ev == null || ev.streamUrl != streamUrl) return@collect
                    lastInStreamEventAt = System.currentTimeMillis()
                    _nativeStreamSession.value = _nativeStreamSession.value.copy(
                        radioNowPlaying = com.example.orng.online.IcyNowPlayingInfo(
                            rawStreamTitle = ev.rawTitle,
                            artist = ev.artist,
                            title = ev.title,
                            stationName = _nativeStreamSession.value.activeRadioStation?.name.orEmpty(),
                            bitrateKbps = _nativeStreamSession.value.streamHealth?.icyBitrateKbps ?: 0
                        )
                    )
                    val startWall = (ev.receivedWallMs - ev.bufferLeadMs).coerceAtLeast(1L)
                    handleDetectedIcySong(
                        rawStreamTitle = ev.rawTitle,
                        icyArtist = ev.artist,
                        icyTitle = ev.title,
                        stationNameFallback = "",
                        songAnchorWallMs = startWall,
                        isExactTransition = ev.isSongTransition
                    )
                }
            }

            // Tier 2: HTTP ICY fallback poller when stream doesn't deliver in-band IcyInfo
            while (isActive) {
                val curTrack = _playback.value.currentTrack
                if (curTrack == null || !curTrack.id.startsWith("stream_")) break
                if (System.currentTimeMillis() - lastInStreamEventAt > 18_000L) {
                    val icy = BounzeOnlineService.fetchIcyNowPlaying(streamUrl)
                    if (icy != null) {
                        _nativeStreamSession.value = _nativeStreamSession.value.copy(radioNowPlaying = icy)
                        handleDetectedIcySong(
                            rawStreamTitle = icy.rawStreamTitle,
                            icyArtist = icy.artist,
                            icyTitle = icy.title,
                            stationNameFallback = icy.stationName,
                            songAnchorWallMs = System.currentTimeMillis(),
                            isExactTransition = false
                        )
                    }
                }
                delay(10_000L)
            }
        }
    }

    private fun stopIcyMetadataPolling() {
        icyPollJob?.cancel()
        icyPollJob = null
        com.example.orng.lyrics.LiveRadioLyricsBus.clear()
    }

    private fun loadDeletedTrackKeys(): Set<String> = runCatching {
        if (!deletedBlocklistFile.exists()) return emptySet()
        Json.decodeFromString<List<String>>(deletedBlocklistFile.readText()).toSet()
    }.getOrDefault(emptySet())

    private fun persistDeletedTrackKeys(keys: Set<String>) {
        runCatching {
            deletedBlocklistFile.writeText(Json.encodeToString(keys.toList()))
        }
    }

    private val streamAutoplayPlayedIds = mutableSetOf<String>()
    private var lastAutoplayTrackId: String = ""
    private var lastAutoplayWallMs: Long = 0L

    /**
     * Discovers nonstop similar tracks for a streamed song using YouTube Music's real Radio Mix (`RDAMVM<vid>`)
     * + official YouTube Music catalog songs fallback so playback never stops after 1 track
     */
    private suspend fun discoverNonstopSimilarStreamTracks(
        seedVideoId: String,
        seedTitle: String,
        seedArtist: String,
        seedGenre: String,
        excludeVideoIds: Set<String>
    ): List<YtMusicItem> = withContext(Dispatchers.IO) {
        val curTitleLow = seedTitle.trim().lowercase(Locale.US)
        val cleanArtist = seedArtist
            .replace(" - Topic", "", ignoreCase = true)
            .replace("VEVO", "", ignoreCase = true)
            .trim()
        val rawCandidates = mutableListOf<YtMusicItem>()

        // 1. Primary: Official YouTube Music Radio Mix (`RDAMVM<videoId>`) — true similar-track autoplay queue
        if (seedVideoId.length == 11) {
            val (_, mixItems) = runCatching {
                withTimeoutOrNull(5500L) {
                    YouTubeMusicService.fetchYouTubePlaylistItems("https://www.youtube.com/watch?v=$seedVideoId&list=RDAMVM$seedVideoId")
                }
            }.getOrNull() ?: ("" to emptyList())
            rawCandidates.addAll(mixItems)
        }

        // 2. Secondary: Official YouTube Music Songs catalog (same artist & similar mood/genre)
        if (rawCandidates.size < 6 && cleanArtist.isNotBlank() && !cleanArtist.equals("YouTube Music", ignoreCase = true)) {
            val artistOfficial = runCatching {
                withTimeoutOrNull(4500L) {
                    YouTubeCatalogService.searchOfficialSongs(cleanArtist, maxItems = 15)
                }
            }.getOrNull().orEmpty()
            rawCandidates.addAll(artistOfficial)
        }

        // 3. Tertiary: Broad similar song & genre search so autoplay never runs dry
        if (rawCandidates.size < 6) {
            val query = when {
                cleanArtist.isNotBlank() && !cleanArtist.equals("YouTube Music", ignoreCase = true) -> "$cleanArtist official audio"
                seedTitle.isNotBlank() -> "$seedTitle similar songs official audio"
                else -> "${seedGenre.ifBlank { "pop" }} top hits official audio"
            }
            val fallbackHits = runCatching {
                withTimeoutOrNull(4500L) {
                    YouTubeMusicService.searchMusic(query, videosOnly = false)
                }
            }.getOrNull().orEmpty()
            rawCandidates.addAll(fallbackHits)
        }

        rawCandidates
            .distinctBy { it.videoId }
            .filter { cand ->
                cand.videoId.length == 11 &&
                    cand.videoId != seedVideoId &&
                    cand.videoId !in excludeVideoIds &&
                    !cand.title.trim().lowercase(Locale.US).equals(curTitleLow)
            }
            .map { it.copy(isVideo = false) }
            .take(18)
    }

    /**
     * Background Nonstop Radio Queue Pre-Seeder:
     * Whenever a streamed track starts outside an album (or fewer than 3 tracks remain ahead),
     * silently queues similar tracks AND prefetches the very next stream URL for instant gapless autoplay
     */
    private fun ensureNonstopStreamQueueInBackground(
        seedVideoId: String,
        seedTitle: String,
        seedArtist: String,
        seedGenre: String,
        expectedToken: Long
    ) {
        viewModelScope.launch(safeCoroutineHandler) {
            val session = _nativeStreamSession.value
            val curIdx = session.streamQueue.indexOfFirst { it.videoId == seedVideoId }
            val remainingAhead = if (curIdx >= 0) (session.streamQueue.lastIndex - curIdx) else 0
            if (remainingAhead >= 3) return@launch

            val existingIds = session.streamQueue.mapTo(mutableSetOf()) { it.videoId }
            existingIds.addAll(streamAutoplayPlayedIds)
            val discovered = discoverNonstopSimilarStreamTracks(
                seedVideoId = seedVideoId,
                seedTitle = seedTitle,
                seedArtist = seedArtist,
                seedGenre = seedGenre,
                excludeVideoIds = existingIds
            )
            if (discovered.isEmpty() || expectedToken != playbackRequestToken.get()) return@launch

            val latest = _nativeStreamSession.value
            val merged = (latest.streamQueue + discovered).distinctBy { it.videoId }.takeLast(45)
            val updatedIdx = merged.indexOfFirst { it.videoId == seedVideoId }.coerceAtLeast(0)
            _nativeStreamSession.value = latest.copy(
                streamQueue = merged,
                streamQueueIndex = updatedIdx
            )
            // Prefetch the very next track so autoplay transition is instant
            merged.getOrNull(updatedIdx + 1)?.let { nextUp ->
                prefetchStreamForVideoId(nextUp.videoId)
            }
        }
    }

    /**
     * Endless Smart Stream Autoplay:
     * When a YouTube Music / online stream track finishes (or user taps Next) and Repeat One is NOT enabled,
     * immediately plays the next track in the stream queue OR discovers & queues similar Official Audio tracks
     * via YouTube Music Radio Mix (`RDAMVM`) so streaming never stops dead
     */
    private fun triggerStreamAutoplayNext(finishedTrack: TrackEntity, openVideo: Boolean = false) {
        val now = System.currentTimeMillis()
        if (finishedTrack.id == lastAutoplayTrackId && now - lastAutoplayWallMs < 2_500L) return
        lastAutoplayTrackId = finishedTrack.id
        lastAutoplayWallMs = now

        val curVid = finishedTrack.id.removePrefix("yt_")
        if (curVid.isNotBlank()) streamAutoplayPlayedIds.add(curVid)

        // 1. Play immediately from pre-populated streamQueue if a next track is ready
        val session = _nativeStreamSession.value
        val curSessionIdx = session.streamQueue.indexOfFirst { it.videoId == curVid }
        val nextQueued = if (curSessionIdx in 0 until session.streamQueue.lastIndex) {
            session.streamQueue[curSessionIdx + 1]
        } else {
            session.streamQueue.firstOrNull { it.videoId != curVid && it.videoId !in streamAutoplayPlayedIds }
        }
        if (nextQueued != null) {
            val nextIdx = session.streamQueue.indexOfFirst { it.videoId == nextQueued.videoId }.coerceAtLeast(0)
            _nativeStreamSession.value = session.copy(streamQueueIndex = nextIdx)
            playYouTubeMusicItem(nextQueued, openVideo = openVideo)
            return
        }

        // 2. Otherwise discover fresh similar radio tracks right away
        viewModelScope.launch(safeCoroutineHandler) {
            val discovered = discoverNonstopSimilarStreamTracks(
                seedVideoId = curVid,
                seedTitle = finishedTrack.title,
                seedArtist = finishedTrack.artist,
                seedGenre = finishedTrack.genre,
                excludeVideoIds = streamAutoplayPlayedIds
            )
            val nextItem = discovered.firstOrNull()
            if (nextItem != null) {
                val mergedQueue = (_nativeStreamSession.value.streamQueue + discovered).distinctBy { it.videoId }.takeLast(45)
                val nextIdx = mergedQueue.indexOfFirst { it.videoId == nextItem.videoId }.coerceAtLeast(0)
                _nativeStreamSession.value = _nativeStreamSession.value.copy(
                    streamQueue = mergedQueue,
                    streamQueueIndex = nextIdx
                )
                playYouTubeMusicItem(nextItem, openVideo = openVideo)
            }
        }
    }

    private fun connectMediaController() {
        val token = SessionToken(context, ComponentName(context, OrngPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener({
            runCatching {
                val controller = future.get()
                mediaController = controller
                enforceStereoControllerConfig(controller, _playback.value.volume.coerceIn(0.05f, 1f))
                controller.addListener(object : Player.Listener {
                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        val id = mediaItem?.mediaId ?: return
                        val track = _playback.value.queue.firstOrNull { it.id == id }
                            ?: tracks.value.firstOrNull { it.id == id }
                        if (track != null) {
                            val idx = _playback.value.queue.indexOfFirst { it.id == id }.coerceAtLeast(0)
                            val prev = _playback.value.currentTrack
                            val nextHist = if (prev != null && prev.id != track.id) {
                                (_playback.value.historyIds + prev.id).takeLast(30)
                            } else _playback.value.historyIds
                            _playback.value = _playback.value.copy(
                                currentTrack = track,
                                queueIndex = idx,
                                historyIds = nextHist,
                                positionMs = 0L,
                                abLoopStartMs = null,
                                abLoopEndMs = null
                            )
                            if (!track.id.startsWith("stream_")) {
                                stopIcyMetadataPolling()
                            }
                            StreamPlaybackModeController.applyToPlayer(controller)
                            viewModelScope.launch {
                                prefs.update { it.copy(activeTrackId = track.id) }
                                if (track.isLocalFile) {
                                    db.trackDao().upsertTrack(
                                        track.copy(playCount = track.playCount + 1, lastPlayedAt = System.currentTimeMillis())
                                    )
                                }
                                updateArtTintForTrack(track)
                                ensureOnlineLyricsForTrack(track)
                                pushWidgets()
                            }
                        }
                    }

                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        _playback.value = _playback.value.copy(isPlaying = isPlaying)
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_ENDED) {
                            val cur = _playback.value.currentTrack ?: return
                            val isOnlineMusicStream = (cur.id.startsWith("yt_") || cur.id.startsWith("audius_")) && !cur.isLocalFile
                            val repeatMode = runCatching { RepeatModeState.valueOf(settings.value.repeatMode) }
                                .getOrDefault(RepeatModeState.ALL)
                            if (isOnlineMusicStream && repeatMode != RepeatModeState.ONE) {
                                triggerStreamAutoplayNext(cur)
                            }
                        }
                    }

                    override fun onTracksChanged(tracks: Tracks) {
                        val cur = _playback.value.currentTrack ?: return
                        if (!cur.id.startsWith("yt_") || cur.isLocalFile) return
                        if (tracks.groups.isEmpty()) return
                        val hasAudio = tracks.groups.any { it.type == C.TRACK_TYPE_AUDIO && it.isSelected }
                        if (!hasAudio) {
                            val vid = cur.id.removePrefix("yt_")
                            val tries = silentTrackRecoveryIds.getOrDefault(vid, 0)
                            if (tries < 3) {
                                silentTrackRecoveryIds[vid] = tries + 1
                                streamResolutionCache.remove(vid)
                                val myToken = playbackRequestToken.get()
                                viewModelScope.launch(safeCoroutineHandler) {
                                    val fresh = withTimeoutOrNull(8500L) {
                                        YouTubeMusicService.resolveStreams(vid, forceRefresh = true)
                                    }
                                    if (myToken != playbackRequestToken.get()) return@launch
                                    val fallbackUrl = fresh?.audioStreamUrl
                                        ?: fresh?.videoVariants?.firstOrNull { it.isMuxed }?.videoUrl
                                        ?: fresh?.videoStreamUrl
                                    if (fresh != null && !fallbackUrl.isNullOrBlank()) {
                                        cacheResolvedStreams(fresh)
                                        val refreshedTrack = cur.copy(uriString = fallbackUrl)
                                        _playback.value = _playback.value.copy(currentTrack = refreshedTrack)
                                        syncControllerQueue(listOf(refreshedTrack), 0, autoPlay = true, startPositionMs = _playback.value.positionMs)
                                    }
                                }
                            }
                        }
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        val cur = _playback.value.currentTrack ?: return
                        if (cur.id.startsWith("yt_") && !cur.isLocalFile) {
                            val vid = cur.id.removePrefix("yt_")
                            val myToken = playbackRequestToken.get()
                            val attempts = streamErrorRetryIds.getOrDefault(vid, 0)
                            if (attempts < 4) {
                                streamErrorRetryIds[vid] = attempts + 1
                                streamResolutionCache.remove(vid)
                                val resumePos = _playback.value.positionMs.coerceAtLeast(0L)
                                viewModelScope.launch(safeCoroutineHandler) {
                                    _nativeStreamSession.value = _nativeStreamSession.value.copy(
                                        isResolvingStream = true,
                                        autoRecoveryAttempts = attempts + 1
                                    )
                                    delay(attempts * 450L)
                                    val fresh = withTimeoutOrNull(9000L) {
                                        YouTubeMusicService.resolveStreams(vid, forceRefresh = true)
                                    }
                                    if (myToken != playbackRequestToken.get()) return@launch
                                    _nativeStreamSession.value = _nativeStreamSession.value.copy(
                                        isResolvingStream = false,
                                        resolvedStreams = fresh ?: _nativeStreamSession.value.resolvedStreams
                                    )
                                    val freshUrl = fresh?.audioStreamUrl
                                        ?: fresh?.videoVariants?.firstOrNull { it.isMuxed }?.videoUrl
                                        ?: fresh?.videoStreamUrl
                                    if (fresh != null && !freshUrl.isNullOrBlank()) {
                                        cacheResolvedStreams(fresh)
                                        val refreshedTrack = cur.copy(uriString = freshUrl)
                                        _playback.value = _playback.value.copy(currentTrack = refreshedTrack)
                                        syncControllerQueue(listOf(refreshedTrack), 0, autoPlay = true, startPositionMs = resumePos)
                                    } else if (StreamPlaybackModeController.isVideoTheaterActive) {
                                        stopBackgroundPlaybackForVideo()
                                        _youtubeFallbackEvent.value = System.nanoTime() to vid
                                    } else {
                                        showToast("Audio stream interrupted — tap Play to retry")
                                    }
                                }
                            } else if (StreamPlaybackModeController.isVideoTheaterActive) {
                                stopBackgroundPlaybackForVideo()
                                _youtubeFallbackEvent.value = System.nanoTime() to vid
                            } else {
                                showToast("Audio stream unavailable right now — tap Retry or pick another track")
                            }
                        } else if (cur.id.startsWith("stream_")) {
                            showToast("Stream temporarily offline — try another station")
                        }
                    }
                })

                val q = _playback.value.queue
                if (q.isNotEmpty() && controller.mediaItemCount == 0 && !_nativeStreamSession.value.isTheaterOpen) {
                    syncControllerQueue(q, _playback.value.queueIndex, autoPlay = false)
                }
            }
        }, MoreExecutors.directExecutor())
    }

    private fun syncControllerQueue(
        queue: List<TrackEntity>,
        startIndex: Int,
        autoPlay: Boolean,
        startPositionMs: Long = 0L
    ) {
        val mc = mediaController ?: return
        val items = queue
            .filter { it.uriString.isNotBlank() }
            .map { t -> buildSmartTrackMediaItem(t) }
        if (items.isEmpty()) return

        if (autoPlay) {
            ActiveNativePlayerCoordinator.stopActiveVideoPlayer()
        }

        val audibleVol = if (autoPlay) ensureAudibleVolumeState() else _playback.value.volume.coerceIn(0.05f, 1f)
        enforceStereoControllerConfig(mc, audibleVol)

        mc.playWhenReady = false
        mc.stop()
        mc.clearMediaItems()
        mc.setMediaItems(items, startIndex.coerceIn(0, items.lastIndex), startPositionMs.coerceAtLeast(0L))
        mc.prepare()
        applyRepeatAndShuffle(mc)
        applySpeedAndPitch(mc)
        mc.volume = if (_playback.value.isMuted) 0f else audibleVol
        if (autoPlay) mc.play()
    }

    fun playTrack(track: TrackEntity, newQueue: List<TrackEntity>? = null) {
        ytPlayJob?.cancel()
        val myToken = playbackRequestToken.incrementAndGet()
        ActiveNativePlayerCoordinator.nextGeneration()
        ActiveNativePlayerCoordinator.stopActiveVideoPlayer()
        StreamPlaybackModeController.lockAudioOnly(mediaController)

        _nativeStreamSession.value = _nativeStreamSession.value.copy(
            isTheaterOpen = false,
            isVideoMode = false,
            isResolvingStream = false
        )

        playTrackInternal(track = track, newQueue = newQueue, expectedToken = myToken)
    }

    private fun playTrackInternal(
        track: TrackEntity,
        newQueue: List<TrackEntity>?,
        expectedToken: Long
    ) {
        if (expectedToken != playbackRequestToken.get()) return
        val q = newQueue ?: if (_playback.value.queue.any { it.id == track.id }) {
            _playback.value.queue
        } else {
            tracks.value.ifEmpty { listOf(track) }
        }
        val idx = q.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        val restoredVol = ensureAudibleVolumeState()
        _playback.value = _playback.value.copy(
            currentTrack = track,
            queue = q,
            queueIndex = idx,
            positionMs = 0L,
            durationMs = track.durationMs,
            abLoopStartMs = null,
            abLoopEndMs = null,
            isMuted = false,
            volume = restoredVol
        )
        if (!track.id.startsWith("stream_")) {
            stopIcyMetadataPolling()
        }
        updateArtTintForTrack(track)
        ensureOnlineLyricsForTrack(track)
        autoEnrichTrackCreditsSilently(track)
        viewModelScope.launch {
            prefs.update { it.copy(activeTrackId = track.id) }
            track.eqPresetId?.let { applyNamedEqPreset(it) }
        }
        syncControllerQueue(q, idx, autoPlay = true)
    }

    fun playDetectedSongFromRadar(detected: DetectedSongResult) {
        val localMatch = detected.matchedLocalTrackId?.let { id ->
            tracks.value.firstOrNull { it.id == id }
        }
        if (localMatch != null) {
            detected.syncedLyrics?.let { lrc ->
                if (lrc.lrcText.isNotBlank()) {
                    viewModelScope.launch {
                        persistThreeLineLyricsForTrack(
                            trackId = localMatch.id,
                            lrcText = lrc.lrcText,
                            isWordSynced = lrc.isWordSynced,
                            existingOffsetMs = 0L,
                            forceReTranslate = true
                        )
                    }
                }
            }
            playTrack(localMatch)
            showToast("Playing from library: ${localMatch.title}")
            return
        }

        val item = YtMusicItem(
            videoId = "search_radar_${detected.title.hashCode()}",
            title = detected.title,
            artist = detected.artist,
            album = detected.album,
            thumbnailUrl = detected.artworkUrl
        )
        playYouTubeMusicItem(item, openVideo = false)
    }

    fun playNextInQueue(track: TrackEntity) {
        val curQ = _playback.value.queue.toMutableList()
        val existingIdx = curQ.indexOfFirst { it.id == track.id }
        val curIdx = _playback.value.queueIndex
        if (existingIdx >= 0 && existingIdx != curIdx) curQ.removeAt(existingIdx)
        val insertIdx = (curIdx + 1).coerceIn(0, curQ.size)
        curQ.add(insertIdx, track)
        _playback.value = _playback.value.copy(queue = curQ)
        mediaController?.let { mc ->
            mc.addMediaItem(
                insertIdx.coerceAtMost(mc.mediaItemCount),
                buildSmartTrackMediaItem(track)
            )
        }
        showToast("Playing next: ${track.title}")
    }

    fun addToQueue(track: TrackEntity) {
        val curQ = _playback.value.queue.toMutableList()
        curQ.add(track)
        _playback.value = _playback.value.copy(queue = curQ)
        mediaController?.addMediaItem(buildSmartTrackMediaItem(track))
        showToast("Added to queue: ${track.title}")
    }

    fun moveQueueItem(from: Int, to: Int) {
        val curQ = _playback.value.queue.toMutableList()
        if (from !in curQ.indices || to !in curQ.indices) return
        val item = curQ.removeAt(from)
        curQ.add(to, item)
        val curIdx = _playback.value.queueIndex
        val newIdx = when {
            curIdx == from -> to
            from < curIdx && to >= curIdx -> curIdx - 1
            from > curIdx && to <= curIdx -> curIdx + 1
            else -> curIdx
        }
        _playback.value = _playback.value.copy(queue = curQ, queueIndex = newIdx)
        mediaController?.moveMediaItem(from, to)
    }

    fun removeQueueItem(index: Int) {
        val curQ = _playback.value.queue.toMutableList()
        if (index !in curQ.indices) return
        val removed = curQ.removeAt(index)
        val curIdx = _playback.value.queueIndex
        val nextIdx = when {
            curQ.isEmpty() -> 0
            index < curIdx -> (curIdx - 1).coerceAtLeast(0)
            index == curIdx -> curIdx.coerceAtMost(curQ.lastIndex)
            else -> curIdx
        }
        _playback.value = _playback.value.copy(
            queue = curQ,
            queueIndex = nextIdx,
            currentTrack = curQ.getOrNull(nextIdx)
        )
        mediaController?.removeMediaItem(index)
        showToast("Removed ${removed.title} from queue")
    }

    fun shuffleCurrentQueue() {
        val curQ = _playback.value.queue
        if (curQ.size <= 1) return
        val active = _playback.value.currentTrack
        val rest = curQ.filter { it.id != active?.id }.shuffled()
        val nextQ = if (active != null) listOf(active) + rest else curQ.shuffled()
        _playback.value = _playback.value.copy(queue = nextQ, queueIndex = 0)
        syncControllerQueue(nextQ, 0, autoPlay = _playback.value.isPlaying)
        showToast("Shuffled ${nextQ.size} tracks in queue")
    }

    fun clearQueue() {
        ytPlayJob?.cancel()
        playbackRequestToken.incrementAndGet()
        stopIcyMetadataPolling()
        ActiveNativePlayerCoordinator.stopActiveVideoPlayer()
        StreamPlaybackModeController.lockAudioOnly(mediaController)
        mediaController?.stop()
        mediaController?.clearMediaItems()
        _playback.value = _playback.value.copy(
            queue = emptyList(),
            queueIndex = 0,
            currentTrack = null,
            isPlaying = false,
            positionMs = 0L
        )
        showToast("Queue cleared")
    }

    fun clearImageCache() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                getApplication<Application>().cacheDir.listFiles()?.forEach { it.deleteRecursively() }
            }
            streamResolutionCache.clear()
            YouTubeMusicService.clearCaches()
            LyricsTranslator.clearCaches()
            showToast("Cleared image, stream & lyrics temp cache")
        }
    }

    fun togglePlayPause() {
        val mc = mediaController
        if (mc == null) {
            _playback.value.currentTrack?.let { playTrack(it) }
            return
        }
        if (mc.mediaItemCount == 0 && _playback.value.queue.isNotEmpty()) {
            syncControllerQueue(_playback.value.queue, _playback.value.queueIndex, autoPlay = true)
            return
        }
        if (mc.isPlaying) {
            mc.pause()
        } else {
            ActiveNativePlayerCoordinator.stopActiveVideoPlayer()
            val vol = if (_playback.value.isMuted) 0f else _playback.value.volume.coerceIn(0.05f, 1f)
            mc.volume = vol
            mc.play()
        }
    }

    fun skipNext() {
        val session = _nativeStreamSession.value
        val curTrack = _playback.value.currentTrack
        if (curTrack != null && curTrack.id.startsWith("yt_") && !curTrack.isLocalFile) {
            val openVid = StreamPlaybackModeController.isVideoTheaterActive
            if (session.streamQueue.size > 1) {
                skipNextOnlineStream(openVideo = openVid)
            } else {
                triggerStreamAutoplayNext(curTrack, openVideo = openVid)
            }
            return
        }

        val s = settings.value
        if (s.shuffleMode == ShuffleModeState.SMART.name && _playback.value.queue.size > 2) {
            val cur = _playback.value.currentTrack
            val candidates = _playback.value.queue.filter {
                it.id != cur?.id && it.artist != cur?.artist && it.album != cur?.album
            }.ifEmpty { _playback.value.queue.filter { it.id != cur?.id } }
            candidates.randomOrNull()?.let {
                companionManager.onTrackSkipped(it.title)
                playTrack(it)
            }
            return
        }
        val q = _playback.value.queue
        val nextTrack = q.getOrNull(_playback.value.queueIndex + 1) ?: q.firstOrNull()
        nextTrack?.let { companionManager.onTrackSkipped(it.title) }
        mediaController?.seekToNextMediaItem()
    }

    fun skipPrevious() {
        val mc = mediaController
        if (mc != null && mc.currentPosition > 3500L) {
            mc.seekTo(0L)
            return
        }
        val session = _nativeStreamSession.value
        val curTrack = _playback.value.currentTrack
        if (curTrack != null && curTrack.id.startsWith("yt_") && session.streamQueue.size > 1) {
            skipPreviousOnlineStream(openVideo = StreamPlaybackModeController.isVideoTheaterActive)
            return
        }
        val q = _playback.value.queue
        val prevTrack = q.getOrNull(_playback.value.queueIndex - 1)
        prevTrack?.let { companionManager.onTrackSkipped(it.title) }
        mc?.seekToPreviousMediaItem()
    }

    fun setScrubbing(scrubbing: Boolean) {
        companionManager.onScrubbingChanged(scrubbing)
    }

    fun setLyricsMode(active: Boolean) {
        _isLyricsMode.value = active
    }

    fun setKaraokeStrength(strength: Float, mode: KaraokeEngineMode? = null) {
        val clamped = strength.coerceIn(0f, 1f)
        OrngPlaybackService.karaokeProcessor.setStrength(clamped)
        if (mode != null) {
            OrngPlaybackService.karaokeProcessor.setMode(mode)
        }
        val activeModeName = mode?.name ?: OrngPlaybackService.karaokeProcessor.getConfig().mode.name
        viewModelScope.launch {
            prefs.update {
                it.copy(
                    karaokeStrength = clamped,
                    karaokeMode = activeModeName
                )
            }
        }
    }

    fun applyKaraokePreset(preset: KaraokeStudioPreset) {
        OrngPlaybackService.karaokeProcessor.applyPreset(preset, keepStrength = false)
        val cfg = OrngPlaybackService.karaokeProcessor.getConfig()
        viewModelScope.launch {
            prefs.update {
                it.copy(
                    karaokeStrength = cfg.strength,
                    karaokeMode = preset.mode.name,
                    karaokePresetId = preset.id,
                    karaokeBassPreserve = preset.bassPreserve,
                    karaokeAirPreserve = preset.airPreserve,
                    karaokeFormantDepth = preset.formantNotchDepth,
                    karaokeTransientGuard = preset.transientGuardAmount
                )
            }
        }
        showToast("Karaoke Preset: ${preset.label}")
    }

    fun applyDspStudioPreset(preset: DspStudioPreset) {
        OrngPlaybackService.dspProcessor.applyStudioPreset(preset)
        val cfg = OrngPlaybackService.dspProcessor.getConfig()
        viewModelScope.launch {
            prefs.update {
                it.copy(
                    eqEnabled = true,
                    eqPresetName = preset.label,
                    eqPreampDb = cfg.preampDb,
                    eqBandsJson = encodeFloatList(cfg.bandsDb),
                    bassBoostLevel = cfg.bassBoost,
                    stereoWidth = cfg.stereoWidth,
                    reverbPreset = cfg.reverbPreset,
                    reverbWet = cfg.reverbWet
                )
            }
        }
        showToast("Studio DSP: ${preset.label}")
    }

    fun startSmartAutoDjQueue() {
        val all = tracks.value
        if (all.isEmpty()) {
            showToast("Import tracks first to start Smart Auto-DJ")
            return
        }
        val anchor = _playback.value.currentTrack ?: all.first()
        val ordered = buildList {
            add(anchor)
            val remaining = all.filter { it.id != anchor.id }.toMutableList()
            var cur = anchor
            while (remaining.isNotEmpty()) {
                val next = remaining.minByOrNull { cand ->
                    val bpmDist = abs(cand.bpm - cur.bpm)
                    val genreBonus = if (cand.genre.equals(cur.genre, ignoreCase = true)) -12 else 0
                    val artistPenalty = if (cand.artist.equals(cur.artist, ignoreCase = true)) 18 else 0
                    bpmDist + genreBonus + artistPenalty
                } ?: break
                add(next)
                remaining.remove(next)
                cur = next
            }
        }
        companionManager.onCheer("Auto-DJ Mix Ready!")
        playTrack(ordered.first(), ordered)
        showToast("Smart Auto-DJ queued ${ordered.size} BPM-matched tracks")
    }

    fun batchTagFolderMood(folderLabel: String, moodTag: String) {
        val matching = tracks.value.filter { it.folderLabel == folderLabel }
        if (matching.isEmpty()) return
        viewModelScope.launch {
            matching.forEach { t ->
                val existing = t.moodTags.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                val merged = (existing + moodTag).distinct().joinToString(", ")
                db.trackDao().upsertTrack(t.copy(moodTags = merged))
            }
            companionManager.onCheer("Tagged $folderLabel!")
            showToast("Tagged ${matching.size} tracks in $folderLabel as $moodTag")
        }
    }

    fun restartTrack() {
        mediaController?.seekTo(0L)
        _playback.value = _playback.value.copy(positionMs = 0L)
    }

    fun seekTo(ms: Long) {
        val clamped = ms.coerceIn(0L, _playback.value.durationMs.coerceAtLeast(1L))
        mediaController?.seekTo(clamped)
        _playback.value = _playback.value.copy(positionMs = clamped)
    }

    fun skipDeltaSeconds(deltaSec: Int) {
        seekTo(_playback.value.positionMs + deltaSec * 1000L)
    }

    fun setVolume(vol: Float) {
        val v = vol.coerceIn(0f, 1f)
        val unmute = v > 0.01f && _playback.value.isMuted
        val nextMuted = if (unmute) false else _playback.value.isMuted
        mediaController?.volume = if (nextMuted) 0f else v
        _playback.value = _playback.value.copy(volume = v, isMuted = nextMuted)
    }

    fun toggleMute() {
        val muted = !_playback.value.isMuted
        mediaController?.volume = if (muted) 0f else _playback.value.volume.coerceIn(0.05f, 1f)
        _playback.value = _playback.value.copy(isMuted = muted)
    }

    fun cycleRepeatMode() {
        val modes = RepeatModeState.entries
        val cur = runCatching { RepeatModeState.valueOf(settings.value.repeatMode) }.getOrDefault(RepeatModeState.ALL)
        val next = modes[(modes.indexOf(cur) + 1) % modes.size]
        viewModelScope.launch {
            prefs.update { it.copy(repeatMode = next.name) }
            mediaController?.let { applyRepeatAndShuffle(it) }
        }
        showToast("Repeat: ${next.name.replace('_', ' ')}")
    }

    fun cycleShuffleMode() {
        val modes = ShuffleModeState.entries
        val cur = runCatching { ShuffleModeState.valueOf(settings.value.shuffleMode) }.getOrDefault(ShuffleModeState.OFF)
        val next = modes[(modes.indexOf(cur) + 1) % modes.size]
        viewModelScope.launch {
            prefs.update { it.copy(shuffleMode = next.name) }
            mediaController?.let { applyRepeatAndShuffle(it) }
        }
        showToast("Shuffle: ${next.name}")
    }

    private fun applyRepeatAndShuffle(mc: MediaController) {
        val rep = runCatching { RepeatModeState.valueOf(settings.value.repeatMode) }.getOrDefault(RepeatModeState.ALL)
        val cur = _playback.value.currentTrack
        val isSingleOnlineStream = cur != null && (cur.id.startsWith("yt_") || cur.id.startsWith("audius_")) && !cur.isLocalFile
        // For single streamed tracks, never set REPEAT_MODE_ALL on a 1-item ExoPlayer queue
        // Keep REPEAT_MODE_OFF (unless user chose REPEAT ONE) so ExoPlayer fires STATE_ENDED -> nonstop similar-track autoplay
        mc.repeatMode = when {
            rep == RepeatModeState.ONE -> Player.REPEAT_MODE_ONE
            isSingleOnlineStream -> Player.REPEAT_MODE_OFF
            rep == RepeatModeState.OFF -> Player.REPEAT_MODE_OFF
            else -> Player.REPEAT_MODE_ALL
        }
        mc.shuffleModeEnabled = settings.value.shuffleMode == ShuffleModeState.STANDARD.name
    }

    fun setAbPoints(startMs: Long?, endMs: Long?) {
        _playback.value = _playback.value.copy(abLoopStartMs = startMs, abLoopEndMs = endMs)
    }

    fun setPlaybackSpeed(speed: Float, pitchPreserve: Boolean = settings.value.pitchPreserve) {
        val sp = speed.coerceIn(0.25f, 3.0f)
        viewModelScope.launch {
            prefs.update { it.copy(playbackSpeed = sp, pitchPreserve = pitchPreserve) }
            mediaController?.let { applySpeedAndPitch(it, sp, pitchPreserve, settings.value.pitchShiftSemitones) }
        }
    }

    fun setPitchShiftSemitones(semitones: Float) {
        val st = semitones.coerceIn(-12f, 12f)
        viewModelScope.launch {
            prefs.update { it.copy(pitchShiftSemitones = st) }
            mediaController?.let { applySpeedAndPitch(it, settings.value.playbackSpeed, settings.value.pitchPreserve, st) }
        }
    }

    fun setReverbEffect(preset: String, wet: Float) {
        val clamped = wet.coerceIn(0f, 1f)
        viewModelScope.launch {
            prefs.update {
                it.copy(
                    reverbPreset = if (clamped <= 0.01f) "Off" else preset.ifBlank { "Hall" },
                    reverbWet = clamped
                )
            }
        }
    }

    fun applyEffectsPreset(presetKey: String) {
        viewModelScope.launch {
            when (presetKey) {
                "SLOWED_REVERB" -> {
                    prefs.update {
                        it.copy(
                            playbackSpeed = 0.85f,
                            pitchShiftSemitones = -2.0f,
                            pitchPreserve = true,
                            reverbPreset = "Hall",
                            reverbWet = 0.55f
                        )
                    }
                    mediaController?.let { applySpeedAndPitch(it, 0.85f, true, -2.0f) }
                    showToast("Effects: Slowed + Reverb")
                }
                "SPED_UP" -> {
                    prefs.update {
                        it.copy(
                            playbackSpeed = 1.22f,
                            pitchShiftSemitones = 2.0f,
                            pitchPreserve = true,
                            reverbPreset = "Off",
                            reverbWet = 0f
                        )
                    }
                    mediaController?.let { applySpeedAndPitch(it, 1.22f, true, 2.0f) }
                    showToast("Effects: Sped Up")
                }
                else -> {
                    prefs.update {
                        it.copy(
                            playbackSpeed = 1.0f,
                            pitchShiftSemitones = 0f,
                            pitchPreserve = true,
                            reverbPreset = "Off",
                            reverbWet = 0f
                        )
                    }
                    mediaController?.let { applySpeedAndPitch(it, 1.0f, true, 0f) }
                    showToast("Effects: Original")
                }
            }
        }
    }

    private fun applySpeedAndPitch(
        mc: MediaController,
        speed: Float = settings.value.playbackSpeed,
        pitchPreserve: Boolean = settings.value.pitchPreserve,
        pitchSemitones: Float = settings.value.pitchShiftSemitones
    ) {
        val semiFactor = java.lang.Math.pow(2.0, pitchSemitones.toDouble() / 12.0).toFloat()
        val basePitch = if (pitchPreserve) 1.0f else speed
        val finalPitch = (basePitch * semiFactor).coerceIn(0.25f, 3f)
        mc.playbackParameters = PlaybackParameters(speed.coerceIn(0.25f, 3f), finalPitch)
    }

    fun applyVibePreset(name: String) {
        val preset = EqPresets.vibePresets.firstOrNull { it.name == name } ?: return
        val eq = EqPresets.builtIn.firstOrNull { it.name == preset.eqPresetName } ?: EqPresets.builtIn.first()
        viewModelScope.launch {
            prefs.update {
                it.copy(
                    playbackSpeed = preset.speed,
                    pitchShiftSemitones = 0f,
                    pitchPreserve = preset.pitchPreserve,
                    reverbPreset = preset.reverbPreset,
                    reverbWet = preset.reverbWet,
                    eqPresetName = eq.name,
                    eqPreampDb = eq.preampDb,
                    eqBandsJson = encodeFloatList(eq.bandsDb)
                )
            }
            mediaController?.let { applySpeedAndPitch(it, preset.speed, preset.pitchPreserve, 0f) }
        }
        showToast("Applied vibe: $name")
    }

    fun applyNamedEqPreset(name: String) {
        val builtin = EqPresets.builtIn.firstOrNull { it.name == name }
        if (builtin != null) {
            viewModelScope.launch {
                prefs.update {
                    it.copy(
                        eqPresetName = builtin.name,
                        eqPreampDb = builtin.preampDb,
                        eqBandsJson = encodeFloatList(builtin.bandsDb)
                    )
                }
            }
            return
        }
        val custom = customEqPresets.value.firstOrNull { it.name == name } ?: return
        viewModelScope.launch {
            prefs.update {
                it.copy(
                    eqPresetName = custom.name,
                    eqPreampDb = custom.preampDb,
                    eqBandsJson = custom.bandsJson
                )
            }
        }
    }

    fun saveCustomEqPreset(name: String) {
        if (name.isBlank()) return
        val s = settings.value
        viewModelScope.launch {
            db.customizationDao().upsertEqPreset(
                CustomEqPresetEntity(
                    id = "eq_${UUID.randomUUID().toString().take(8)}",
                    name = name.trim(),
                    preampDb = s.eqPreampDb,
                    bandsJson = s.eqBandsJson
                )
            )
            prefs.update { it.copy(eqPresetName = name.trim()) }
            showToast("Saved EQ profile: ${name.trim()}")
        }
    }

    fun deleteCustomEqPreset(id: String) {
        viewModelScope.launch {
            db.customizationDao().deleteEqPreset(id)
            showToast("Deleted custom EQ profile")
        }
    }

    fun renameCustomEqPreset(preset: CustomEqPresetEntity, newName: String) {
        val clean = newName.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            db.customizationDao().upsertEqPreset(preset.copy(name = clean))
            if (settings.value.eqPresetName == preset.name) {
                prefs.update { it.copy(eqPresetName = clean) }
            }
            showToast("Renamed profile to $clean")
        }
    }

    fun duplicateCustomEqPreset(preset: CustomEqPresetEntity) {
        viewModelScope.launch {
            val copyName = "${preset.name} Copy"
            db.customizationDao().upsertEqPreset(
                preset.copy(
                    id = "eq_${UUID.randomUUID().toString().take(8)}",
                    name = copyName
                )
            )
            showToast("Duplicated profile: $copyName")
        }
    }

    fun importCustomEqPresetJson(rawJson: String) {
        viewModelScope.launch {
            runCatching {
                val obj = org.json.JSONObject(rawJson.trim())
                val name = obj.optString("name", "Imported Profile").trim().ifBlank { "Imported Profile" }
                val preamp = obj.optDouble("preampDb", 0.0).toFloat().coerceIn(-12f, 12f)
                val arr = obj.getJSONArray("bands")
                val bands = List(10) { idx ->
                    if (idx < arr.length()) arr.optDouble(idx, 0.0).toFloat().coerceIn(-12f, 12f) else 0f
                }
                val encoded = encodeFloatList(bands)
                db.customizationDao().upsertEqPreset(
                    CustomEqPresetEntity(
                        id = "eq_${UUID.randomUUID().toString().take(8)}",
                        name = name,
                        preampDb = preamp,
                        bandsJson = encoded
                    )
                )
                prefs.update {
                    it.copy(eqPresetName = name, eqPreampDb = preamp, eqBandsJson = encoded)
                }
                showToast("Imported & loaded EQ profile: $name")
            }.onFailure {
                showToast("Invalid EQ profile JSON format")
            }
        }
    }

    fun applyEqBandsDirect(name: String, preampDb: Float, bands: List<Float>) {
        viewModelScope.launch {
            val normalized = List(10) { idx -> bands.getOrElse(idx) { 0f }.coerceIn(-12f, 12f) }
            prefs.update {
                it.copy(
                    eqPresetName = name,
                    eqPreampDb = preampDb.coerceIn(-12f, 12f),
                    eqBandsJson = encodeFloatList(normalized)
                )
            }
        }
    }

    fun assignEqToCurrentTrack() {
        val track = _playback.value.currentTrack ?: return
        val presetName = settings.value.eqPresetName
        viewModelScope.launch {
            if (track.isLocalFile) {
                db.trackDao().upsertTrack(track.copy(eqPresetId = presetName))
            }
            showToast("Assigned $presetName EQ to ${track.title}")
        }
    }

    fun updateTrackBpm(trackId: String, bpm: Int) {
        val cleanBpm = bpm.coerceIn(40, 240)
        viewModelScope.launch {
            val target = tracks.value.firstOrNull { it.id == trackId } ?: _playback.value.currentTrack ?: return@launch
            val updated = target.copy(bpm = cleanBpm)
            if (updated.isLocalFile) {
                db.trackDao().upsertTrack(updated)
            }
            if (_playback.value.currentTrack?.id == updated.id) {
                _playback.value = _playback.value.copy(currentTrack = updated)
            }
            showToast("Saved $cleanBpm BPM to ${updated.title}")
        }
    }

    fun playOnlineRadioStream(
        stationName: String,
        genre: String,
        streamUrl: String,
        country: String,
        faviconUrl: String? = null
    ) {
        val cleanUrl = streamUrl.trim()
        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
            showToast("Enter a valid http:// or https:// audio stream URL")
            return
        }
        val resolvedLogo = BounzeOnlineService.resolveStationLogoUrl(faviconUrl, null, cleanUrl)
        val stationObj = OnlineRadioStation(
            id = "stream_${UUID.randomUUID().toString().take(8)}",
            name = stationName.ifBlank { "Bounze Live Stream" },
            streamUrl = cleanUrl,
            genre = genre.ifBlank { "Radio" },
            country = country.uppercase(),
            bitrateKbps = 192,
            faviconUrl = resolvedLogo
        )
        val streamTrack = TrackEntity(
            id = stationObj.id,
            uriString = cleanUrl,
            title = stationObj.name,
            artist = "LIVE RADIO · ${country.uppercase()}",
            album = genre.ifBlank { "Online Stream" },
            genre = genre.ifBlank { "Radio" },
            durationMs = 0L,
            codec = "LIVE STREAM",
            sampleRateHz = 48000,
            bitDepth = 16,
            bitrateKbps = 192,
            artUri = resolvedLogo,
            folderLabel = "Online Radio"
        )
        StreamPlaybackModeController.lockAudioOnly(mediaController)
        _nativeStreamSession.value = _nativeStreamSession.value.copy(
            activeRadioStation = stationObj,
            radioNowPlaying = null,
            streamHealth = null,
            isVideoMode = false,
            isTheaterOpen = false
        )
        playTrack(streamTrack, listOf(streamTrack))
        startIcyMetadataPolling(cleanUrl)
        showToast("Tuning live stream: ${streamTrack.title}")
    }

    fun playYouTubeMusicQueue(
        items: List<YtMusicItem>,
        startIndex: Int = 0,
        openVideo: Boolean = false,
        onReadyOpenPlayer: (videoMode: Boolean) -> Unit = {}
    ) {
        if (items.isEmpty()) return
        // Preserve explicit video-origin locks for every video item entering the queue
        items.forEach { qItem ->
            if (qItem.isVideo && qItem.videoId.length == 11) {
                com.example.orng.online.ExactVideoSelectionLock.lock(
                    videoId = qItem.videoId,
                    title = qItem.title,
                    artist = qItem.artist,
                    thumbnailUrl = qItem.thumbnailUrl,
                    isUnofficialUpload = com.example.orng.online.OfficialVideoFilter.isLikelyUnofficialUpload(qItem)
                )
            }
        }
        val safeIdx = startIndex.coerceIn(0, items.lastIndex)
        _nativeStreamSession.value = _nativeStreamSession.value.copy(
            streamQueue = items,
            streamQueueIndex = safeIdx
        )
        playYouTubeMusicItem(
            item = items[safeIdx],
            openVideo = openVideo,
            onReadyOpenPlayer = onReadyOpenPlayer
        )
        items.getOrNull(safeIdx + 1)?.let { next ->
            prefetchStreamForVideoId(next.videoId)
        }
    }

    fun skipNextOnlineStream(
        openVideo: Boolean = StreamPlaybackModeController.isVideoTheaterActive,
        onReadyOpenPlayer: (videoMode: Boolean) -> Unit = {}
    ) {
        val session = _nativeStreamSession.value
        if (session.streamQueue.isEmpty()) return
        val nextIdx = (session.streamQueueIndex + 1) % session.streamQueue.size
        playYouTubeMusicQueue(session.streamQueue, nextIdx, openVideo, onReadyOpenPlayer)
    }

    fun skipPreviousOnlineStream(
        openVideo: Boolean = StreamPlaybackModeController.isVideoTheaterActive,
        onReadyOpenPlayer: (videoMode: Boolean) -> Unit = {}
    ) {
        val session = _nativeStreamSession.value
        if (session.streamQueue.isEmpty()) return
        val prevIdx = if (session.streamQueueIndex > 0) session.streamQueueIndex - 1 else session.streamQueue.lastIndex
        playYouTubeMusicQueue(session.streamQueue, prevIdx, openVideo, onReadyOpenPlayer)
    }

    /**
     * Dual-Version Official Stream Switcher with Square Studio Metadata & Zero-Blank-Video:
     * 1. Locks `StreamPlaybackModeController` to AUDIO_ONLY when `openVideo == false`.
     * 2. Resolves official square 1000x1000 album artwork + clean studio metadata first.
     * 3. Routes Audio mode -> Best Official Audio / Topic version; Video mode -> Official Music/Performance Video.
     * 4. Populates `resolvedStreams` in `_nativeStreamSession` for BOTH Audio and Video modes so
     *    switching to Video Theater starts immediately with zero blank black screen.
     */
    fun playYouTubeMusicItem(
        item: YtMusicItem,
        openVideo: Boolean = false,
        onReadyOpenPlayer: (videoMode: Boolean) -> Unit = {}
    ) {
        ytPlayJob?.cancel()
        val myToken = playbackRequestToken.incrementAndGet()
        ActiveNativePlayerCoordinator.nextGeneration()

        if (openVideo) {
            StreamPlaybackModeController.openVideoTheater(mediaController)
        } else {
            StreamPlaybackModeController.lockAudioOnly(mediaController)
        }

        stopIcyMetadataPolling()
        ActiveNativePlayerCoordinator.stopActiveVideoPlayer()
        mediaController?.let { mc ->
            runCatching {
                mc.playWhenReady = false
                mc.pause()
                mc.stop()
                mc.clearMediaItems()
            }
        }

        ytPlayJob = viewModelScope.launch(safeCoroutineHandler) {
            val initialVideoId = item.videoId.takeIf { it.isNotBlank() && !it.startsWith("search_") }
            // Instant Offline-First Playback: if this track/video is already saved in the Offline Vault,
            // play the verified local file & offline synced lyrics immediately without touching the network
            if (!initialVideoId.isNullOrBlank()) {
                val localFile = if (openVideo) {
                    OfflineMediaDownloader.getLocalVideoFile(context, initialVideoId)
                } else {
                    OfflineMediaDownloader.getLocalAudioFile(context, initialVideoId)
                }
                if (localFile != null && localFile.exists()) {
                    val existingMeta = OfflineMediaDownloader.downloads.value.firstOrNull {
                        it.videoId == initialVideoId && it.isVideo == openVideo
                    }
                    val dlItem = existingMeta ?: OfflineDownloadItem(
                        id = "${if (openVideo) "vid" else "aud"}_$initialVideoId",
                        videoId = initialVideoId,
                        title = item.title.ifBlank { "Offline Track" },
                        artist = item.artist.ifBlank { "BOUNZE! Vault" },
                        localPath = localFile.absolutePath,
                        coverLocalPath = item.thumbnailUrl.takeIf { it.isNotBlank() },
                        isVideo = openVideo,
                        sizeBytes = localFile.length(),
                        durationSec = item.durationSec,
                        downloadedAt = localFile.lastModified(),
                        album = item.album.ifBlank { "Offline Downloads" }
                    )
                    playOfflineDownload(dlItem, onReadyOpenPlayer)
                    return@launch
                }
            }
            val (ytCleanTitle, ytCleanArtist) = YouTubeMusicService.cleanTrackMetadata(
                item.title.ifBlank { "YouTube Music" },
                item.artist.ifBlank { "YouTube Music" }
            )
            val (cleanTitle, cleanArtist) = YouTubeOfficialMetadataResolver.cleanYouTubeTitleAndArtist(
                ytCleanTitle,
                ytCleanArtist
            )
            val cleanedItem = item.copy(title = cleanTitle, artist = cleanArtist)

            val prevSession = _nativeStreamSession.value
            val updatedRecent = (listOf(cleanedItem) + prevSession.recentStreams.filterNot { it.videoId == cleanedItem.videoId }).take(24)
            val updatedQueue = if (prevSession.streamQueue.any { it.videoId == cleanedItem.videoId }) {
                prevSession.streamQueue
            } else {
                listOf(cleanedItem) + prevSession.streamQueue.take(19)
            }
            val qIdx = updatedQueue.indexOfFirst { it.videoId == cleanedItem.videoId }.coerceAtLeast(0)

            _nativeStreamSession.value = prevSession.copy(
                isTheaterOpen = openVideo,
                isVideoMode = openVideo,
                isResolvingStream = true,
                activeVideoId = initialVideoId,
                activeItem = cleanedItem,
                resolvedStreams = null,
                activeRadioStation = null,
                radioNowPlaying = null,
                streamQueue = updatedQueue,
                streamQueueIndex = qIdx,
                recentStreams = updatedRecent,
                autoRecoveryAttempts = 0
            )

            val restoredVol = ensureAudibleVolumeState()
            val provisionalTrack = TrackEntity(
                id = if (initialVideoId != null) "yt_$initialVideoId" else "yt_${cleanTitle.hashCode()}",
                uriString = if (initialVideoId != null) "https://www.youtube.com/watch?v=$initialVideoId" else "",
                title = cleanTitle,
                artist = cleanArtist,
                album = item.album.ifBlank { "YouTube Music" },
                genre = if (openVideo) "Music Video" else "YouTube Music",
                durationMs = item.durationSec.coerceAtLeast(180L) * 1000L,
                codec = if (openVideo) "NATIVE HD" else "STREAMING",
                sampleRateHz = 48000,
                bitDepth = 24,
                bitrateKbps = 256,
                artUri = item.thumbnailUrl,
                folderLabel = "YouTube Stream"
            )
            _playback.value = _playback.value.copy(
                currentTrack = provisionalTrack,
                queue = listOf(provisionalTrack),
                queueIndex = 0,
                isPlaying = false,
                positionMs = 0L,
                durationMs = provisionalTrack.durationMs,
                abLoopStartMs = null,
                abLoopEndMs = null,
                isMuted = false,
                volume = restoredVol
            )

            // Lock unofficial / cover / remix / fancam uploads synchronously BEFORE opening player or theater
            val earlyUnofficialUpload = initialVideoId != null && (
                com.example.orng.online.ExactVideoSelectionLock.isUnofficialLocked(initialVideoId) ||
                    com.example.orng.online.OfficialVideoFilter.isLikelyUnofficialUpload(item) ||
                    com.example.orng.online.TrackVersionGuard.extractVariants(item.title).any {
                        it in setOf("cover", "remix", "slowed", "sped_up", "acoustic", "live", "instrumental")
                    }
                )
            if (earlyUnofficialUpload && initialVideoId != null) {
                com.example.orng.online.ExactVideoSelectionLock.lock(
                    videoId = initialVideoId,
                    title = item.title,
                    artist = item.artist,
                    thumbnailUrl = item.thumbnailUrl,
                    isUnofficialUpload = true
                )
            }

            onReadyOpenPlayer(openVideo)

            val isSpecificAlbumTrack = !openVideo && !item.isVideo && item.album.isNotBlank() &&
                !item.album.equals("YouTube Music", ignoreCase = true) &&
                !item.album.equals("Official Audio", ignoreCase = true) &&
                !item.album.equals("Music Video", ignoreCase = true) &&
                !item.album.equals("YouTube Video", ignoreCase = true) &&
                !item.album.equals("YouTube Stream", ignoreCase = true) &&
                !item.album.equals("Offline Downloads", ignoreCase = true)
            val hasExplicitChosenArtwork = isSpecificAlbumTrack && item.thumbnailUrl.startsWith("http")

            // Kick off direct stream resolution IMMEDIATELY in parallel when we already have a valid 11-char videoId
            // This eliminates the 3.5s metadata + 5s router sequential waterfall and drops stream start to < 1s
            val eagerStreamDeferred = if (initialVideoId != null) {
                async(Dispatchers.IO) {
                    getCachedResolvedStreams(initialVideoId)
                        ?.takeIf { !openVideo || it.videoVariants.isNotEmpty() || !it.videoStreamUrl.isNullOrBlank() }
                        ?: withTimeoutOrNull(7_000L) {
                            YouTubeMusicService.resolveStreams(initialVideoId, requireVideo = openVideo)
                        }?.also { cacheResolvedStreams(it) }
                }
            } else null

            // Resolve Official Studio Metadata with tight 1.3s cap so playback never stalls on MusicBrainz
            val officialMeta = if (isSpecificAlbumTrack) {
                null
            } else {
                withTimeoutOrNull(1_350L) {
                    YouTubeOfficialMetadataResolver.resolve(
                        videoId = initialVideoId.orEmpty(),
                        rawTitle = item.title.ifBlank { cleanTitle },
                        rawChannel = cleanArtist,
                        fallbackThumbnailUrl = item.thumbnailUrl
                    )
                }
            }
            if (myToken != playbackRequestToken.get()) {
                eagerStreamDeferred?.cancel()
                return@launch
            }

            val baseItem = if (initialVideoId == null) {
                // Album / Deezer track without a YouTube ID yet: search YouTube Music SONGS catalog first
                // with exact artist + title + album + version compatibility (never a random artist or MV!)
                val targetTitle = item.title.ifBlank { cleanTitle }
                val targetArtist = cleanArtist.ifBlank { item.artist }
                val targetAlbum = item.album.takeIf { isSpecificAlbumTrack }.orEmpty()
                val versionSpec = listOf(targetTitle, targetAlbum).filter { it.isNotBlank() }.joinToString(" ")
                val albumSongHit = withTimeoutOrNull(5000L) {
                    val primaryQuery = listOf(targetArtist, targetTitle, targetAlbum)
                        .filter { it.isNotBlank() }
                        .joinToString(" ")
                    val songs = (com.example.orng.online.YouTubeCatalogService.searchOfficialSongs(primaryQuery, maxItems = 14) +
                        if (targetAlbum.isNotBlank()) {
                            com.example.orng.online.YouTubeCatalogService.searchOfficialSongs("$targetArtist $targetTitle".trim(), maxItems = 12)
                        } else emptyList())
                        .distinctBy { it.videoId }
                        .filter { !it.isVideo && it.videoId.length == 11 }
                    val normArt = YouTubeOfficialMetadataResolver.normalizeText(targetArtist)
                    val sameArtistSongs = songs.filter { c ->
                        val ca = YouTubeOfficialMetadataResolver.normalizeText(c.artist.replace(" - Topic", "", ignoreCase = true))
                        val ct = YouTubeOfficialMetadataResolver.normalizeText(c.title)
                        normArt.length < 2 || ca.contains(normArt) || normArt.contains(ca) || ct.contains(normArt)
                    }
                    val compatible = sameArtistSongs.filter { c ->
                        val cVer = listOf(c.title, c.album).filter { it.isNotBlank() }.joinToString(" ")
                        com.example.orng.online.TrackVersionGuard.isVersionCompatible(versionSpec, cVer)
                    }
                    val pool = compatible.ifEmpty { sameArtistSongs }.ifEmpty { songs }
                    // Pass pure targetTitle (not album-concatenated versionSpec) so exact single-word titles like "Star" never lose to "Wish Upon a Star"
                    com.example.orng.online.TrackVersionGuard.pickBestVersionMatch(targetTitle, targetArtist, pool)
                        ?.let { hit ->
                            hit.copy(
                                title = targetTitle,
                                artist = targetArtist,
                                album = targetAlbum.ifBlank { item.album },
                                thumbnailUrl = item.thumbnailUrl.ifBlank { hit.thumbnailUrl },
                                isVideo = false
                            )
                        }
                }
                albumSongHit ?: withTimeoutOrNull(4500L) {
                    YouTubeMusicService.findVideoIdForTrack(
                        officialMeta?.title ?: targetTitle,
                        officialMeta?.artist ?: targetArtist
                    )
                } ?: cleanedItem
            } else {
                // Keep exact raw title & album for Album View tracks so (Live)/(Acoustic)/(Remastered) aren't stripped
                if (isSpecificAlbumTrack) item.copy(artist = cleanArtist.ifBlank { item.artist }, isVideo = false)
                else cleanedItem
            }
            if (myToken != playbackRequestToken.get()) return@launch

            // Detect covers, remixes, live/acoustic/slowed/unofficial videos REGARDLESS of item.isVideo so they are never overwritten
            val isUnofficialUserUpload = initialVideoId != null && (
                com.example.orng.online.ExactVideoSelectionLock.isUnofficialLocked(initialVideoId) ||
                    com.example.orng.online.OfficialVideoFilter.isLikelyUnofficialUpload(item) ||
                    com.example.orng.online.TrackVersionGuard.extractVariants(item.title).any {
                        it in setOf("cover", "remix", "slowed", "sped_up", "acoustic", "live", "instrumental")
                    }
                )
            if (isUnofficialUserUpload && initialVideoId != null) {
                com.example.orng.online.ExactVideoSelectionLock.lock(
                    videoId = initialVideoId,
                    title = item.title,
                    artist = item.artist,
                    thumbnailUrl = item.thumbnailUrl,
                    isUnofficialUpload = true
                )
            }
            val isKnownTopicAudio = item.artist.trim().endsWith("- topic", ignoreCase = true) ||
                item.artist.contains(" - topic", ignoreCase = true)
            val alreadyMatchesMode = initialVideoId != null && (
                isUnofficialUserUpload ||
                    (!openVideo && !item.isVideo && isKnownTopicAudio) ||
                    (openVideo && item.isVideo)
                )
            val routedItem = when {
                alreadyMatchesMode -> baseItem.copy(isVideo = openVideo)
                openVideo -> {
                    withTimeoutOrNull(3_200L) {
                        YouTubeStreamVersionRouter.resolveBestOfficialVideoItem(baseItem, officialMeta)
                    } ?: baseItem.copy(isVideo = true)
                }
                else -> {
                    // Always verify & route to pure Official Studio Audio ("- Topic" / Art Track)
                    // so clicking a track inside an Album never plays MV audio or unofficial reuploads,
                    // while strictly preserving the user's chosen version's album title & cover art!
                    val studioAudio = withTimeoutOrNull(3_600L) {
                        YouTubeStreamVersionRouter.resolveBestOfficialAudioItem(baseItem, officialMeta)
                    } ?: baseItem.copy(isVideo = false)
                    if (isSpecificAlbumTrack) {
                        studioAudio.copy(
                            title = item.title.ifBlank { studioAudio.title },
                            artist = cleanArtist.ifBlank { item.artist.ifBlank { studioAudio.artist } },
                            album = item.album,
                            thumbnailUrl = if (hasExplicitChosenArtwork) item.thumbnailUrl else studioAudio.thumbnailUrl,
                            isVideo = false
                        )
                    } else {
                        studioAudio.copy(isVideo = false)
                    }
                }
            }
            if (myToken != playbackRequestToken.get()) {
                eagerStreamDeferred?.cancel()
                return@launch
            }

            streamErrorRetryIds.remove(routedItem.videoId)
            silentTrackRecoveryIds.remove(routedItem.videoId)

            var resolved = if (routedItem.videoId == initialVideoId && eagerStreamDeferred != null) {
                eagerStreamDeferred.await()
            } else {
                eagerStreamDeferred?.cancel()
                getCachedResolvedStreams(routedItem.videoId)
                    ?.takeIf { !openVideo || it.videoVariants.isNotEmpty() || !it.videoStreamUrl.isNullOrBlank() }
                    ?: withTimeoutOrNull(7_500L) {
                        YouTubeMusicService.resolveStreams(routedItem.videoId, requireVideo = openVideo)
                    }?.also { cacheResolvedStreams(it) }
            }

            if (myToken != playbackRequestToken.get()) return@launch

            // If routed stream failed, retry with forceRefresh or fall back to original videoId
            if (resolved == null || (openVideo && resolved.videoStreamUrl.isNullOrBlank() && resolved.videoVariants.isEmpty()) ||
                (!openVideo && resolved.audioStreamUrl.isNullOrBlank() && resolved.videoStreamUrl.isNullOrBlank())
            ) {
                streamResolutionCache.remove(routedItem.videoId)
                resolved = withTimeoutOrNull(8500L) {
                    YouTubeMusicService.resolveStreams(routedItem.videoId, forceRefresh = true, requireVideo = openVideo)
                }?.also { cacheResolvedStreams(it) }
                    ?: if (routedItem.videoId != baseItem.videoId && baseItem.videoId.isNotBlank()) {
                        withTimeoutOrNull(8000L) {
                            YouTubeMusicService.resolveStreams(baseItem.videoId, forceRefresh = true, requireVideo = openVideo)
                        }?.also { cacheResolvedStreams(it) }
                    } else null
            }
            if (myToken != playbackRequestToken.get()) return@launch

            val metaTitleCompatible = officialMeta?.title?.takeIf {
                it.isNotBlank() &&
                    !isUnofficialUserUpload &&
                    !isSpecificAlbumTrack &&
                    officialMeta.isOfficialMatch &&
                    com.example.orng.online.TrackVersionGuard.isVersionCompatible(item.title, it)
            }
            val finalTitle = when {
                isUnofficialUserUpload -> item.title.ifBlank { cleanTitle.ifBlank { resolved?.title.orEmpty() } }
                isSpecificAlbumTrack -> item.title.ifBlank { cleanTitle }
                metaTitleCompatible != null -> metaTitleCompatible
                else -> cleanTitle.ifBlank { resolved?.title.orEmpty() }
            }
            val finalArtist = when {
                isUnofficialUserUpload -> item.artist.ifBlank { cleanArtist.ifBlank { resolved?.artist.orEmpty() } }
                isSpecificAlbumTrack -> cleanArtist.ifBlank { item.artist }
                metaTitleCompatible != null -> officialMeta?.artist?.takeIf { it.isNotBlank() }
                    ?: cleanArtist.ifBlank { resolved?.artist.orEmpty() }
                else -> cleanArtist.ifBlank { item.artist.ifBlank { resolved?.artist.orEmpty() } }
            }
            val finalAlbum = when {
                isUnofficialUserUpload -> item.album.ifBlank { "YouTube Video" }
                isSpecificAlbumTrack -> item.album
                metaTitleCompatible != null -> officialMeta?.album?.takeIf { it.isNotBlank() }
                    ?: item.album.ifBlank { "YouTube Music" }
                else -> item.album.ifBlank { "YouTube Music" }
            }
            val finalGenre = when {
                isUnofficialUserUpload -> if (openVideo) "YouTube Video" else "YouTube Audio"
                openVideo -> "Music Video"
                metaTitleCompatible != null -> officialMeta?.genre?.takeIf { it.isNotBlank() } ?: "YouTube Music"
                else -> "YouTube Music"
            }
            val finalArtUrl = when {
                isUnofficialUserUpload -> item.thumbnailUrl.ifBlank { resolved?.thumbnailUrl.orEmpty() }
                hasExplicitChosenArtwork -> item.thumbnailUrl
                isSpecificAlbumTrack && item.thumbnailUrl.isNotBlank() -> item.thumbnailUrl
                metaTitleCompatible != null -> officialMeta?.artworkUrl?.takeIf { it.isNotBlank() }
                    ?: resolved?.thumbnailUrl?.takeIf { it.isNotBlank() }
                    ?: routedItem.thumbnailUrl
                else -> item.thumbnailUrl.ifBlank { resolved?.thumbnailUrl.orEmpty() }
            }

            val effectiveVideoId = resolved?.videoId?.takeIf { it.isNotBlank() } ?: routedItem.videoId
            if (isUnofficialUserUpload && effectiveVideoId.length == 11) {
                com.example.orng.online.ExactVideoSelectionLock.lock(
                    videoId = effectiveVideoId,
                    title = finalTitle,
                    artist = finalArtist,
                    thumbnailUrl = finalArtUrl,
                    isUnofficialUpload = true
                )
            }
            val enrichedItem = routedItem.copy(
                videoId = effectiveVideoId,
                title = finalTitle,
                artist = finalArtist,
                album = finalAlbum,
                thumbnailUrl = finalArtUrl,
                isVideo = openVideo
            )

            val audioUrl = resolved?.audioStreamUrl
                ?: resolved?.videoVariants?.firstOrNull { it.isMuxed }?.videoUrl
                ?: resolved?.videoStreamUrl

            val ytTrack = TrackEntity(
                id = "yt_$effectiveVideoId",
                uriString = audioUrl ?: "https://www.youtube.com/watch?v=$effectiveVideoId",
                title = finalTitle,
                artist = finalArtist,
                album = finalAlbum,
                genre = finalGenre,
                durationMs = (resolved?.durationSec?.takeIf { it > 0 } ?: routedItem.durationSec).coerceAtLeast(180L) * 1000L,
                codec = if (openVideo) "NATIVE HD" else if (audioUrl != null) "OFFICIAL AUDIO" else "STREAMING",
                sampleRateHz = 48000,
                bitDepth = 24,
                bitrateKbps = 256,
                artUri = finalArtUrl,
                folderLabel = if (isUnofficialUserUpload || openVideo) "YouTube Video" else "YouTube Stream"
            )

            _nativeStreamSession.value = _nativeStreamSession.value.copy(
                isResolvingStream = false,
                isTheaterOpen = openVideo,
                isVideoMode = openVideo,
                activeVideoId = effectiveVideoId,
                activeItem = enrichedItem,
                resolvedStreams = resolved
            )

            if (openVideo) {
                _playback.value = _playback.value.copy(
                    currentTrack = ytTrack,
                    queue = listOf(ytTrack),
                    queueIndex = 0,
                    isPlaying = false,
                    durationMs = ytTrack.durationMs
                )
                updateArtTintForTrack(ytTrack)
                ensureOnlineLyricsForTrack(ytTrack)
                autoEnrichTrackCreditsSilently(ytTrack)
                updatedQueue.getOrNull(qIdx + 1)?.let { prefetchStreamForVideoId(it.videoId) }
                ensureNonstopStreamQueueInBackground(effectiveVideoId, finalTitle, finalArtist, finalGenre, myToken)
                return@launch
            }

            if (audioUrl != null) {
                playTrackInternal(ytTrack, listOf(ytTrack), expectedToken = myToken)
                updatedQueue.getOrNull(qIdx + 1)?.let { prefetchStreamForVideoId(it.videoId) }
                ensureNonstopStreamQueueInBackground(effectiveVideoId, finalTitle, finalArtist, finalGenre, myToken)
            } else {
                _playback.value = _playback.value.copy(
                    currentTrack = ytTrack,
                    queue = listOf(ytTrack),
                    queueIndex = 0,
                    isPlaying = false,
                    durationMs = ytTrack.durationMs
                )
                updateArtTintForTrack(ytTrack)
                ensureOnlineLyricsForTrack(ytTrack)
                autoEnrichTrackCreditsSilently(ytTrack)
                showToast("Audio stream unavailable right now — tap Retry or Watch Video")
            }
        }
    }

    fun playYouTubeUrl(
        urlOrId: String,
        openVideo: Boolean = false,
        onReadyOpenPlayer: (videoMode: Boolean) -> Unit = {}
    ) {
        val vid = YouTubeMusicService.extractYouTubeVideoId(urlOrId)
        if (vid == null) {
            showToast("Paste a valid YouTube or YouTube Music link")
            return
        }
        // Lock onto the exact pasted videoId & resolve its real title/artist first so version routing never replaces it
        viewModelScope.launch {
            val preResolved = withTimeoutOrNull(6_000L) {
                YouTubeMusicService.resolveStreams(vid, requireVideo = openVideo)
            }?.also { cacheResolvedStreams(it) }
            com.example.orng.online.ExactVideoSelectionLock.lock(
                videoId = vid,
                title = preResolved?.title?.ifBlank { "YouTube Stream" } ?: "YouTube Stream",
                artist = preResolved?.artist?.ifBlank { "YouTube Music" } ?: "YouTube Music",
                thumbnailUrl = preResolved?.thumbnailUrl ?: "https://i.ytimg.com/vi/$vid/hqdefault.jpg",
                isUnofficialUpload = true
            )
            playYouTubeMusicItem(
                item = YtMusicItem(
                    videoId = vid,
                    title = preResolved?.title?.ifBlank { "YouTube Stream" } ?: "YouTube Stream",
                    artist = preResolved?.artist?.ifBlank { "YouTube Music" } ?: "YouTube Music",
                    durationSec = preResolved?.durationSec ?: 0L,
                    thumbnailUrl = preResolved?.thumbnailUrl ?: "https://i.ytimg.com/vi/$vid/hqdefault.jpg",
                    isVideo = openVideo
                ),
                openVideo = openVideo,
                onReadyOpenPlayer = onReadyOpenPlayer
            )
        }
    }

    fun playRandomDiceTrack(): TrackEntity? {
        val pool = tracks.value
        if (pool.isEmpty()) {
            showToast("Import music or stream from YouTube to roll the dice!")
            return null
        }
        val currentId = _playback.value.currentTrack?.id
        val candidates = pool.filter { it.id != currentId }.ifEmpty { pool }
        val picked = candidates.random()
        playTrack(picked, pool.shuffled())
        return picked
    }

    private var lastLightThemeId: String = "acid_lime_brutal"
    private var lastDarkThemeId: String = "electric_neon"

    fun toggleQuickDarkMode() {
        val currentlyDark = activePalette.value.isDark
        // Toggle only the dark/light polarity override so the user's current theme accent & font pairing never jump unexpectedly
        _forceDarkOverride.value = !currentlyDark
        showToast(if (currentlyDark) "Switched to Light Mode" else "Switched to Dark Mode")
    }

    fun cleanDuplicateAndBrokenTracks() {
        viewModelScope.launch {
            val all = db.trackDao().getAllTracksOnce()
            val seenKeys = mutableSetOf<String>()
            var removed = 0
            all.forEach { t ->
                val isOnlineStray = !t.isLocalFile
                val isGarbage = TrackSanitizer.isGarbageTrack(t)
                val isMissingFile = t.uriString.startsWith("file://") &&
                    !File(Uri.parse(t.uriString).path.orEmpty()).exists()
                val key = "${t.title.trim().lowercase()}|${t.artist.trim().lowercase()}|${t.durationMs / 2000L}"
                if (isOnlineStray || isGarbage || isMissingFile || !seenKeys.add(key)) {
                    db.trackDao().deleteTrack(t.id)
                    removed++
                }
            }
            showToast(if (removed > 0) "Cleaned $removed duplicate or broken entries" else "Library is spotless — 0 duplicates found")
        }
    }

    fun downloadYouTubeMedia(item: YtMusicItem, downloadVideo: Boolean) {
        viewModelScope.launch {
            showToast(if (downloadVideo) "Downloading video '${item.title}'..." else "Downloading audio '${item.title}'...")
            val isLockedExactVideo = com.example.orng.online.ExactVideoSelectionLock.isLocked(item.videoId)
            val official = withTimeoutOrNull(3000L) {
                YouTubeOfficialMetadataResolver.resolve(
                    videoId = item.videoId,
                    rawTitle = item.title,
                    rawChannel = item.artist,
                    fallbackThumbnailUrl = item.thumbnailUrl
                )
            }
            val allowOfficialTitle = official != null &&
                !isLockedExactVideo &&
                com.example.orng.online.TrackVersionGuard.isVersionCompatible(item.title, official.title)
            val enrichedItem = if (official != null) {
                item.copy(
                    title = if (allowOfficialTitle) official.title else item.title,
                    artist = if (!isLockedExactVideo && official.artist.isNotBlank()) official.artist else item.artist,
                    album = official.album.ifBlank { item.album },
                    thumbnailUrl = official.artworkUrl.ifBlank { item.thumbnailUrl }
                )
            } else item

            val result = OfflineMediaDownloader.downloadMedia(context, enrichedItem, downloadVideo = downloadVideo)
            result.onSuccess { dl ->
                if (!downloadVideo) {
                    val localFile = File(dl.localPath)
                    val offlineTrack = TrackEntity(
                        id = "yt_${dl.videoId}",
                        uriString = Uri.fromFile(localFile).toString(),
                        title = dl.title.ifBlank { enrichedItem.title },
                        artist = dl.artist.ifBlank { enrichedItem.artist },
                        album = dl.album.takeIf { it.isNotBlank() } ?: "Offline Downloads",
                        genre = dl.genre.takeIf { it.isNotBlank() } ?: "Downloaded Audio",
                        durationMs = dl.durationSec.coerceAtLeast(180L) * 1000L,
                        codec = "${dl.codec.ifBlank { "M4A" }} OFFLINE",
                        sampleRateHz = 48000,
                        bitDepth = 24,
                        bitrateKbps = 256,
                        artUri = dl.coverLocalPath?.takeIf { it.isNotBlank() }
                            ?: official?.artworkUrl?.takeIf { it.isNotBlank() }
                            ?: item.thumbnailUrl,
                        folderLabel = "Offline Downloads"
                    )
                    db.trackDao().upsertTrack(offlineTrack)
                }
                showToast(if (downloadVideo) "Video saved offline: ${dl.title}" else "Audio saved offline: ${dl.title}")
            }.onFailure { err ->
                showToast(err.message ?: "Download failed — check connection")
            }
        }
    }

    fun downloadCurrentTrackOrVideo(downloadVideo: Boolean, overrideVideoId: String? = null) {
        val track = _playback.value.currentTrack ?: return
        val vid = overrideVideoId?.takeIf { it.isNotBlank() }
            ?: track.id.takeIf { it.startsWith("yt_") }?.removePrefix("yt_")
        if (vid.isNullOrBlank()) {
            viewModelScope.launch {
                val found = YouTubeMusicService.findVideoIdForTrack(track.title, track.artist)
                if (found != null) {
                    downloadYouTubeMedia(found, downloadVideo)
                } else {
                    showToast("Track is already local or not matched online")
                }
            }
            return
        }
        downloadYouTubeMedia(
            YtMusicItem(
                videoId = vid,
                title = track.title,
                artist = track.artist,
                album = track.album,
                durationSec = (track.durationMs / 1000L).coerceAtLeast(180L),
                thumbnailUrl = track.artUri.orEmpty(),
                isVideo = downloadVideo
            ),
            downloadVideo = downloadVideo
        )
    }

    fun playOfflineDownload(dl: OfflineDownloadItem, onReadyOpenPlayer: (videoMode: Boolean) -> Unit) {
        val file = File(dl.localPath)
        if (!file.exists()) {
            showToast("Downloaded file missing — refreshing vault")
            OfflineMediaDownloader.refreshDownloads(context)
            return
        }
        ytPlayJob?.cancel()
        playbackRequestToken.incrementAndGet()
        ActiveNativePlayerCoordinator.nextGeneration()
        ActiveNativePlayerCoordinator.stopActiveVideoPlayer()

        val trk = TrackEntity(
            id = "yt_${dl.videoId}",
            uriString = Uri.fromFile(file).toString(),
            title = dl.title,
            artist = dl.artist,
            album = dl.album.ifBlank { "Offline Downloads" },
            genre = if (dl.isVideo) "Offline Video" else "Offline Audio",
            durationMs = dl.durationSec.coerceAtLeast(1L) * 1000L,
            codec = "${dl.codec.ifBlank { if (dl.isVideo) "MP4" else "M4A" }} OFFLINE",
            sampleRateHz = 48000,
            bitDepth = 24,
            bitrateKbps = 256,
            artUri = dl.coverLocalPath?.takeIf { it.isNotBlank() },
            folderLabel = "Offline Downloads"
        )
        // Hydrate saved offline .lrc & translation sidecars immediately so synced lyrics work 100% offline
        viewModelScope.launch(Dispatchers.IO) {
            val (offlineLrc, offlineTr) = OfflineMediaDownloader.readOfflineLyrics(context, dl.videoId)
            if (offlineLrc.isNotBlank()) {
                runCatching {
                    db.lyricsDao().upsertLyrics(
                        LyricsEntity(
                            trackId = trk.id,
                            lrcText = offlineLrc,
                            isEnhanced = offlineLrc.contains("<") && offlineLrc.contains(">"),
                            offsetMs = 0L,
                            translationText = offlineTr
                        )
                    )
                }
            }
        }
        if (dl.isVideo) {
            StreamPlaybackModeController.openVideoTheater(mediaController)
            stopBackgroundPlaybackForVideo()
            _playback.value = _playback.value.copy(
                currentTrack = trk,
                queue = listOf(trk),
                queueIndex = 0,
                isPlaying = false,
                durationMs = trk.durationMs
            )
            _nativeStreamSession.value = _nativeStreamSession.value.copy(
                isVideoMode = true,
                isTheaterOpen = true,
                activeVideoId = dl.videoId
            )
            onReadyOpenPlayer(true)
        } else {
            StreamPlaybackModeController.lockAudioOnly(mediaController)
            playTrack(trk, listOf(trk))
            onReadyOpenPlayer(false)
        }
    }

    fun deleteOfflineDownload(dl: OfflineDownloadItem) {
        OfflineMediaDownloader.deleteDownload(context, dl)
        showToast("Deleted offline ${if (dl.isVideo) "video" else "audio"}: ${dl.title}")
    }

    private suspend fun loadPronunciationCacheFromDisk() = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "lyrics_pron")
        if (!dir.exists()) return@withContext
        val map = mutableMapOf<String, String>()
        dir.listFiles()?.filter { it.extension == "lrc" }?.forEach { file ->
            runCatching {
                val id = file.nameWithoutExtension
                val text = file.readText()
                if (text.isNotBlank()) map[id] = text
            }
        }
        _pronunciationByTrack.value = map
    }

    private suspend fun persistPronunciation(trackId: String, pronLrc: String) = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "lyrics_pron").apply { mkdirs() }
        val safeName = trackId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        File(dir, "$safeName.lrc").writeText(pronLrc)
        _pronunciationByTrack.value = _pronunciationByTrack.value + (trackId to pronLrc)
    }

    private fun buildBaybayinLrc(lrcText: String): String {
        val parsed = LrcParser.parse(lrcText)
        if (parsed.lines.isEmpty()) return ""
        return buildString {
            parsed.lines.forEach { line ->
                val bay = LyricsTranslator.toBaybayin(line.text)
                if (bay.isNotBlank()) {
                    if (parsed.isSynced) {
                        val ms = line.timestampMs.coerceAtLeast(0L)
                        val mins = ms / 60_000L
                        val secs = (ms % 60_000L) / 1000L
                        val cs = (ms % 1000L) / 10L
                        append(String.format(Locale.US, "[%02d:%02d.%02d]", mins, secs, cs))
                    }
                    append(bay)
                    append('\n')
                }
            }
        }.trim()
    }

    private fun extractLine2LrcFromAtomic(lrcText: String, atomicTranslationLrc: String): String {
        val parsed = LrcParser.parse(lrcText, atomicTranslationLrc)
        if (parsed.lines.isEmpty()) return ""
        return buildString {
            parsed.lines.forEach { line ->
                val (line2, _) = LyricsTranslator.splitDualTranslation(line.translation)
                if (line2.isNotBlank()) {
                    if (parsed.isSynced) {
                        val ms = line.timestampMs.coerceAtLeast(0L)
                        val mins = ms / 60_000L
                        val secs = (ms % 60_000L) / 1000L
                        val cs = (ms % 1000L) / 10L
                        append(String.format(Locale.US, "[%02d:%02d.%02d]", mins, secs, cs))
                    }
                    append(line2)
                    append('\n')
                }
            }
        }.trim()
    }

    private var lyricsTranslationJob: Job? = null

    private suspend fun persistThreeLineLyricsForTrack(
        trackId: String,
        lrcText: String,
        isWordSynced: Boolean,
        existingOffsetMs: Long,
        initialTranslation: String = "",
        forceReTranslate: Boolean = false,
        targetLangOverride: String? = null,
        sourceOverride: String? = null,
        trustExactOverride: Boolean? = null
    ) {
        val prevLyrics = db.lyricsDao().getLyricsForTrack(trackId)
        val resolvedSource = sourceOverride ?: prevLyrics?.source ?: "ONLINE"
        val resolvedTrustExact = trustExactOverride ?: prevLyrics?.trustExactTiming ?: false
        val targetLang = (targetLangOverride?.takeIf { it.isNotBlank() }
            ?: settings.value.lyricsTranslationTargetLang).ifBlank { "en" }
        val trackMeta = tracks.value.firstOrNull { it.id == trackId }
            ?: _playback.value.currentTrack?.takeIf { it.id == trackId }
        val trackContext = com.example.orng.lyrics.TrackLanguageContext(
            artist = trackMeta?.artist.orEmpty(),
            title = trackMeta?.title.orEmpty(),
            album = trackMeta?.album.orEmpty(),
            genre = trackMeta?.genre.orEmpty(),
            isrc = trackMeta?.isrc.orEmpty()
        )
        val rule = LyricsTranslator.classifyDisplayRule(lrcText, targetLang, trackContext)

        if (rule == LyricDisplayRule.ENGLISH_ONLY && targetLang.equals("en", ignoreCase = true)) {
            db.lyricsDao().upsertLyrics(
                LyricsEntity(
                    trackId = trackId,
                    lrcText = lrcText,
                    isEnhanced = isWordSynced,
                    offsetMs = existingOffsetMs,
                    translationText = "",
                    source = resolvedSource,
                    trustExactTiming = resolvedTrustExact
                )
            )
            return
        }

        val hasWeakCached = initialTranslation.isNotBlank() &&
            com.example.orng.lyrics.LyricsTranslatorProEngine.hasWeakTranslationLines(
                lrcText = lrcText,
                translationText = initialTranslation,
                targetLang = targetLang
            )
        val needsAtomicRebuild = forceReTranslate ||
            initialTranslation.isBlank() ||
            hasWeakCached ||
            (rule in setOf(
                LyricDisplayRule.NON_LATIN_TRILINE,
                LyricDisplayRule.ROMANIZED_NON_LATIN_TRILINE,
                LyricDisplayRule.FILIPINO_BAYBAYIN_TRILINE
            ) && !initialTranslation.contains("|||"))

        val finalTranslation = if (needsAtomicRebuild) {
            LyricsTranslator.translateLrc(lrcText, targetLang, trackContext).ifBlank { initialTranslation }
        } else {
            initialTranslation
        }

        val extractedLine2 = extractLine2LrcFromAtomic(lrcText, finalTranslation)
        when {
            extractedLine2.isNotBlank() -> persistPronunciation(trackId, extractedLine2)
            rule == LyricDisplayRule.NON_LATIN_TRILINE -> {
                val pron = LyricsTranslator.romanizeLrc(lrcText)
                if (pron.isNotBlank()) persistPronunciation(trackId, pron)
            }
            rule == LyricDisplayRule.FILIPINO_BAYBAYIN_TRILINE -> {
                val bay = buildBaybayinLrc(lrcText)
                if (bay.isNotBlank()) persistPronunciation(trackId, bay)
            }
        }

        db.lyricsDao().upsertLyrics(
            LyricsEntity(
                trackId = trackId,
                lrcText = lrcText,
                isEnhanced = isWordSynced,
                offsetMs = existingOffsetMs,
                translationText = finalTranslation,
                source = resolvedSource,
                trustExactTiming = resolvedTrustExact
            )
        )
    }

    /**
     * Background Room DB Cache Re-Healing Pass:
     * Scans stored [LyricsEntity] rows after startup idle and upgrades stale weak/offline-fallback
     * or melisma-babble translations once online without impacting startup speed.
     */
    private fun healWeakCachedTranslationsInBackground() {
        viewModelScope.launch(Dispatchers.IO + safeCoroutineHandler) {
            delay(6_500L)
            val targetLang = settings.value.lyricsTranslationTargetLang.ifBlank { "en" }
            val allRows = runCatching { db.lyricsDao().getAllLyricsOnce() }.getOrDefault(emptyList())
            val staleRows = allRows.filter { row ->
                row.lrcText.isNotBlank() &&
                    row.translationText.isNotBlank() &&
                    com.example.orng.lyrics.LyricsTranslatorProEngine.hasWeakTranslationLines(
                        lrcText = row.lrcText,
                        translationText = row.translationText,
                        targetLang = targetLang
                    )
            }.take(12)

            for (row in staleRows) {
                runCatching {
                    persistThreeLineLyricsForTrack(
                        trackId = row.trackId,
                        lrcText = row.lrcText,
                        isWordSynced = row.isEnhanced,
                        existingOffsetMs = row.offsetMs,
                        initialTranslation = row.translationText,
                        forceReTranslate = true
                    )
                }
                delay(450L)
            }
        }
    }

    fun generatePronunciationForCurrentTrack() {
        val track = _playback.value.currentTrack ?: return
        viewModelScope.launch {
            val existing = db.lyricsDao().getLyricsForTrack(track.id)
            if (existing == null || existing.lrcText.isBlank()) {
                showToast("Load lyrics first to generate pronunciation")
                return@launch
            }
            _lyricsFetchStatus.value = _lyricsFetchStatus.value.copy(
                isLoading = true,
                message = "Generating pronunciation / Baybayin..."
            )
            val detected = LyricsTranslator.detectSourceLanguageHint(existing.lrcText)
            val pron = if (LyricsTranslator.isFilipinoLanguage(detected)) {
                buildBaybayinLrc(existing.lrcText)
            } else {
                LyricsTranslator.romanizeLrc(existing.lrcText)
            }
            if (pron.isNotBlank()) {
                persistPronunciation(track.id, pron)
                prefs.update { it.copy(lyricsShowPronunciation = true) }
                _lyricsFetchStatus.value = _lyricsFetchStatus.value.copy(
                    isLoading = false,
                    message = if (LyricsTranslator.isFilipinoLanguage(detected)) "Baybayin ready" else "Pronunciation ready"
                )
                showToast(if (LyricsTranslator.isFilipinoLanguage(detected)) "Baybayin script generated!" else "Sing-along pronunciation generated!")
            } else {
                _lyricsFetchStatus.value = _lyricsFetchStatus.value.copy(
                    isLoading = false,
                    message = "Lyrics already use Latin script"
                )
                showToast("These lyrics are already in Latin characters")
            }
        }
    }

    fun translateLyricsForCurrentTrack(targetLang: String = settings.value.lyricsTranslationTargetLang) {
        val track = _playback.value.currentTrack ?: return
        val resolvedLang = targetLang.ifBlank { "en" }
        lyricsTranslationJob?.cancel()
        lyricsTranslationJob = viewModelScope.launch {
            val existing = db.lyricsDao().getLyricsForTrack(track.id)
            if (existing == null || existing.lrcText.isBlank()) {
                showToast("Load lyrics first to translate")
                return@launch
            }
            val trackContext = com.example.orng.lyrics.TrackLanguageContext(
                artist = track.artist,
                title = track.title,
                album = track.album,
                genre = track.genre,
                isrc = track.isrc
            )
            prefs.update { it.copy(lyricsTranslationTargetLang = resolvedLang) }
            val rule = LyricsTranslator.classifyDisplayRule(existing.lrcText, resolvedLang, trackContext)
            if (rule == LyricDisplayRule.ENGLISH_ONLY && resolvedLang.equals("en", ignoreCase = true)) {
                db.lyricsDao().upsertLyrics(existing.copy(translationText = ""))
                _lyricsFetchStatus.value = _lyricsFetchStatus.value.copy(
                    isLoading = false,
                    message = "English track · 1-line mode"
                )
                showToast("English track — displaying 1-line lyrics")
                return@launch
            }

            _lyricsFetchStatus.value = _lyricsFetchStatus.value.copy(
                isLoading = true,
                message = "Translating (${resolvedLang.uppercase()})..."
            )
            persistThreeLineLyricsForTrack(
                trackId = track.id,
                lrcText = existing.lrcText,
                isWordSynced = existing.isEnhanced,
                existingOffsetMs = existing.offsetMs,
                forceReTranslate = true,
                targetLangOverride = resolvedLang
            )
            prefs.update { it.copy(lyricsShowTranslation = true, lyricsShowPronunciation = true) }
            _lyricsFetchStatus.value = _lyricsFetchStatus.value.copy(
                isLoading = false,
                message = "Translated to ${resolvedLang.uppercase()}"
            )
            showToast("3-line lyrics ready (${resolvedLang.uppercase()})")
        }
    }

    fun updateEqBand(index: Int, dbVal: Float) {
        viewModelScope.launch {
            val list = parseFloatList(settings.value.eqBandsJson, 10).toMutableList()
            if (index in list.indices) list[index] = dbVal.coerceIn(-12f, 12f)
            prefs.update { it.copy(eqPresetName = "Custom", eqBandsJson = encodeFloatList(list)) }
        }
    }

    fun updateSettings(transform: (OrngSettingsState) -> OrngSettingsState) {
        val next = transform(settings.value)
        _optimisticSettings.value = next
        viewModelScope.launch {
            prefs.update { next }
            _optimisticSettings.value = null
            launch { pushWidgets() }
        }
    }

    fun selectTheme(themeId: String) {
        val theme = OrngThemes.byId(themeId)
        val wantGrid = theme.overlay == DecorativeOverlay.GRID_PAPER
        val wantStickers = false
        _forceDarkOverride.value = null
        _extractedArtTheme.value = null
        updateSettings {
            it.copy(
                activeThemeId = themeId,
                gridPaperEnabled = wantGrid,
                stickersEnabled = wantStickers
            )
        }
    }

    fun saveCustomTheme(
        name: String,
        isDark: Boolean,
        bgHex: String,
        surfaceHex: String,
        inkHex: String,
        accentHex: String,
        accent2Hex: String,
        cornerRadiusDp: Float,
        borderStyle: BorderStyle,
        overlay: DecorativeOverlay
    ) {
        val id = "custom_theme_${UUID.randomUUID().toString().take(8)}"
        viewModelScope.launch {
            db.customizationDao().upsertCustomTheme(
                CustomThemeEntity(
                    id = id,
                    name = name.ifBlank { "My Pastel Theme" },
                    isDark = isDark,
                    bgHex = bgHex,
                    surfaceHex = surfaceHex,
                    surface2Hex = surfaceHex,
                    inkHex = inkHex,
                    accentHex = accentHex,
                    accent2Hex = accent2Hex,
                    cornerRadiusDp = cornerRadiusDp,
                    borderStyle = borderStyle.name,
                    overlay = overlay.name
                )
            )
            _forceDarkOverride.value = null
            prefs.update { it.copy(activeThemeId = id) }
            showToast("Saved custom theme: $name")
        }
    }

    private fun updateArtTintForTrack(track: TrackEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            var activeTrack = track
            // Automatically upgrade legacy low-res 512px cached local covers to native lossless HD covers
            if (track.isLocalFile && !track.uriString.isBlank() &&
                (track.artUri.isNullOrBlank() || !track.artUri.endsWith("_hd.jpg"))
            ) {
                runCatching {
                    val mmr = android.media.MediaMetadataRetriever()
                    try {
                        mmr.setDataSource(context, Uri.parse(track.uriString))
                        val bytes = mmr.embeddedPicture
                        if (bytes != null && bytes.size > 1024) {
                            val coversDir = File(context.filesDir, "covers").apply { mkdirs() }
                            val hdFile = File(coversDir, "${track.id}_hd.jpg")
                            val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                            if (maxDim in 1..2048 && bytes.size <= 4_500_000) {
                                java.io.FileOutputStream(hdFile).use { it.write(bytes) }
                            } else {
                                com.example.orng.audio.BounzeSafeBitmap.decodeByteArray(bytes, 1440)?.let { hdBmp ->
                                    java.io.FileOutputStream(hdFile).use { hdBmp.compress(Bitmap.CompressFormat.JPEG, 95, it) }
                                    hdBmp.recycle()
                                }
                            }
                            if (hdFile.exists() && hdFile.length() > 1024L) {
                                val hdUri = Uri.fromFile(hdFile).toString()
                                val upgraded = track.copy(artUri = hdUri)
                                db.trackDao().upsertTrack(upgraded)
                                activeTrack = upgraded
                                if (_playback.value.currentTrack?.id == track.id) {
                                    _playback.value = _playback.value.copy(currentTrack = upgraded)
                                }
                            }
                        }
                    } finally {
                        runCatching { mmr.release() }
                    }
                }
            }
            val bmp = loadTrackBitmap(activeTrack)
            val base = activePalette.value
            if (bmp != null) {
                _extractedArtTheme.value = AlbumArtPastelExtractor.extractPastelTheme(bmp, base)
            } else {
                val seed = AlbumArtPastelExtractor.hexToColor(activeTrack.artSeedColorHex, OrngThemes.LavenderMilk.accent2)
                val acc = AlbumArtPastelExtractor.hexToColor(activeTrack.artAccentColorHex, OrngThemes.LavenderMilk.accent)
                _extractedArtTheme.value = base.copy(accent = acc, accent2 = seed)
            }
        }
    }

    fun loadTrackBitmap(track: TrackEntity): Bitmap? {
        val uriStr = track.artUri?.trim() ?: return null
        if (uriStr.isBlank()) return null
        return runCatching {
            val uri = Uri.parse(uriStr)
            when (uri.scheme?.lowercase(Locale.US)) {
                "file" -> com.example.orng.audio.BounzeSafeBitmap.decodeFile(uri.path, 512)
                "http", "https" -> {
                    val conn = (URL(uriStr).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 3500
                        readTimeout = 4000
                        setRequestProperty("User-Agent", "BOUNZE/2.9 (Android)")
                    }
                    conn.inputStream.use { com.example.orng.audio.BounzeSafeBitmap.decodeStream(it, 512) }.also {
                        conn.disconnect()
                    }
                }
                else -> context.contentResolver.openInputStream(uri)?.use { com.example.orng.audio.BounzeSafeBitmap.decodeStream(it, 512) }
            }
        }.getOrNull()
    }

    private fun checkAudioPermission(): Boolean {
        val perm = if (Build.VERSION.SDK_INT >= 33) {
            android.Manifest.permission.READ_MEDIA_AUDIO
        } else {
            android.Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(context, perm) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    fun refreshAudioPermissionAndAutoScan() {
        val granted = checkAudioPermission()
        _hasAudioPermission.value = granted
        if (granted) {
            runAutoDiscovery(showFeedback = true)
        }
    }

    fun runAutoDiscovery(showFeedback: Boolean = true) {
        viewModelScope.launch {
            val granted = checkAudioPermission()
            _hasAudioPermission.value = granted
            val savedTrees = parseUnlockedSet(settings.value.savedSafTreeUrisJson).toList()
            if (!granted && savedTrees.isEmpty()) {
                _autoScanStatus.value = "Grant audio permission or add a folder for auto-detection"
                return@launch
            }
            _autoScanStatus.value = "Auto-detecting audio & .lrc files..."
            val res = importer.autoDiscoverAllSources(
                scanMediaStore = granted,
                savedTreeUris = savedTrees
            ) { prog ->
                _importProgress.value = prog
            }
            _importProgress.value = null
            _autoScanStatus.value = "Auto-synced · +${res.audioAdded} audio, +${res.lrcPaired} .lrc"
            if (showFeedback || res.audioAdded > 0 || res.lrcPaired > 0) {
                showToast("Auto-detected ${res.audioAdded} audio & ${res.lrcPaired} .lrc files")
            }
        }
    }

    fun importFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val (added, skipped) = importer.importDocumentUris(uris) { prog ->
                _importProgress.value = prog
            }
            _importProgress.value = null
            showToast("Imported $added tracks ($skipped skipped)")
        }
    }

    fun importFolder(treeUri: Uri) {
        viewModelScope.launch {
            val existingTrees = parseUnlockedSet(settings.value.savedSafTreeUrisJson)
            val nextTrees = (existingTrees + treeUri.toString()).toList()
            prefs.update { it.copy(savedSafTreeUrisJson = Json.encodeToString(nextTrees)) }
            val (added, skipped) = importer.importFolderTree(treeUri) { prog ->
                _importProgress.value = prog
            }
            _importProgress.value = null
            _autoScanStatus.value = "Folder synced · +$added tracks"
            showToast("Folder synced: $added added ($skipped skipped) & .lrc paired")
        }
    }

    fun scanDeviceMusic() {
        viewModelScope.launch {
            _hasAudioPermission.value = checkAudioPermission()
            val curSettings = settings.value
            val (added, skipped) = importer.scanDeviceMediaStore(
                ignoreShortTracksSec = curSettings.ignoreShortTracksSec,
                preferFilenameIfNoTitle = curSettings.preferFilenameIfNoTitle
            ) { prog ->
                _importProgress.value = prog
            }
            val lrcPaired = importer.autoPairDeviceLrcFiles()
            _importProgress.value = null
            _autoScanStatus.value = "Auto-synced · +$added audio, +$lrcPaired .lrc"
            showToast("Detected $added tracks & paired $lrcPaired .lrc files ($skipped existing)")
        }
    }

    fun updateTrackMetadata(updated: TrackEntity) {
        viewModelScope.launch {
            if (updated.isLocalFile) {
                db.trackDao().upsertTrack(updated)
            }
            if (_playback.value.currentTrack?.id == updated.id) {
                _playback.value = _playback.value.copy(currentTrack = updated)
            }
            showToast("Updated metadata for ${updated.title}")
        }
    }

    private val autoEnrichedCreditTrackIds = mutableSetOf<String>()

    /**
     * Automatically fills rich Credits & Metadata (Composer, Producer, Label/Distributor, ISRC,
     * Album Artist, Copyright, Release Album & Genre) in the background for BOTH Local AND Stream tracks
     */
    private fun autoEnrichTrackCreditsSilently(track: TrackEntity) {
        if (track.title.isBlank() || track.artist.isBlank() || track.isDemo) return
        if (track.id.startsWith("stream_radio_") && track.artist.equals("Live Radio", ignoreCase = true)) return
        val ytVid = track.id.removePrefix("yt_").takeIf { it.length == 11 }.orEmpty()
        // Never overwrite unofficial/cover YouTube uploads with studio metadata
        if (ytVid.length == 11 && com.example.orng.online.ExactVideoSelectionLock.isUnofficialLocked(ytVid)) return
        val needsCredits = track.composer.isBlank() || track.producer.isBlank() ||
            track.lyricist.isBlank() || track.engineer.isBlank() ||
            track.distributor.isBlank() || track.isrc.isBlank() || track.copyright.isBlank()
        if (!needsCredits) return
        if (!autoEnrichedCreditTrackIds.add(track.id)) return

        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val cachedDesc = if (ytVid.length == 11) getCachedResolvedStreams(ytVid)?.description.orEmpty() else ""
                val credits = BounzeOnlineService.fetchExtendedTrackCredits(
                    title = track.title,
                    artist = track.artist,
                    knownVideoId = ytVid,
                    knownDescription = cachedDesc,
                    knownIsrc = track.isrc
                )
                val official = if (!track.isLocalFile &&
                    !track.album.equals("YouTube Video", ignoreCase = true) &&
                    (track.album.isBlank() || track.album.equals("YouTube Music", ignoreCase = true) || track.genre.isBlank())
                ) {
                    com.example.orng.online.YouTubeOfficialMetadataResolver.resolve(
                        videoId = ytVid,
                        rawTitle = track.title,
                        rawChannel = track.artist,
                        fallbackThumbnailUrl = track.artUri.orEmpty()
                    ).takeIf { it.isOfficialMatch }
                } else null

                val latestCurrent = _playback.value.currentTrack
                val base = if (latestCurrent?.id == track.id) latestCurrent else track
                val parsedRelYear = credits.releaseDate.take(4).toIntOrNull()
                    ?: official?.releaseYear?.take(4)?.toIntOrNull()
                val merged = base.copy(
                    album = official?.album?.takeIf { it.isNotBlank() }?.takeIf {
                        base.album.isBlank() || base.album.equals("YouTube Music", true) || base.album.equals("Single", true)
                    } ?: base.album,
                    genre = credits.genre.ifBlank { official?.genre.orEmpty() }.takeIf { it.isNotBlank() }?.takeIf {
                        base.genre.isBlank() || base.genre.equals("Online Stream", true) || base.genre.equals("YouTube Music", true) || base.genre.equals("Lo-Fi Pastel", true)
                    } ?: base.genre,
                    year = parsedRelYear?.takeIf { it in 1900..2030 && (base.year <= 1900 || base.year >= 2026) } ?: base.year,
                    bpm = if (credits.bpm in 45..220 && (base.bpm == 92 || base.bpm <= 0)) credits.bpm else base.bpm,
                    moodTags = credits.mood.takeIf { it.isNotBlank() && base.moodTags == "Cozy,Focus" } ?: base.moodTags,
                    albumArtist = credits.albumArtist.ifBlank { base.albumArtist.ifBlank { base.artist } },
                    composer = credits.composer.ifBlank { base.composer },
                    producer = credits.producer.ifBlank { base.producer },
                    lyricist = credits.lyricist.ifBlank { base.lyricist },
                    arranger = credits.arranger.ifBlank { base.arranger },
                    engineer = credits.mixer.ifBlank { base.engineer },
                    releaseDate = credits.releaseDate.ifBlank { base.releaseDate },
                    musicalKey = credits.musicalKey.ifBlank { base.musicalKey },
                    distributor = credits.distributor.ifBlank { base.distributor },
                    isrc = credits.isrc.ifBlank { base.isrc },
                    discNumber = credits.discNumber.ifBlank { base.discNumber },
                    copyright = credits.copyright.ifBlank { base.copyright }
                )
                if (merged != base) {
                    if (merged.isLocalFile) {
                        db.trackDao().upsertTrack(merged)
                    }
                    withContext(Dispatchers.Main) {
                        val cur = _playback.value
                        val updatedQueue = cur.queue.map { if (it.id == merged.id) merged else it }
                        _playback.value = cur.copy(
                            currentTrack = if (cur.currentTrack?.id == merged.id) merged else cur.currentTrack,
                            queue = updatedQueue
                        )
                    }
                }
            }
        }
    }

    fun enrichTrackCreditsOnline(track: TrackEntity) {
        viewModelScope.launch {
            showToast("Looking up full credits for ${track.title}...")
            val ytVid = track.id.removePrefix("yt_").takeIf { it.length == 11 }.orEmpty()
            val cachedDesc = if (ytVid.length == 11) getCachedResolvedStreams(ytVid)?.description.orEmpty() else ""
            val credits = BounzeOnlineService.fetchExtendedTrackCredits(
                title = track.title,
                artist = track.artist,
                knownVideoId = ytVid,
                knownDescription = cachedDesc,
                knownIsrc = track.isrc
            )
            val parsedRelYear = credits.releaseDate.take(4).toIntOrNull()
            val merged = track.copy(
                albumArtist = credits.albumArtist.ifBlank { track.albumArtist.ifBlank { track.artist } },
                composer = credits.composer.ifBlank { track.composer },
                producer = credits.producer.ifBlank { track.producer },
                lyricist = credits.lyricist.ifBlank { track.lyricist },
                arranger = credits.arranger.ifBlank { track.arranger },
                engineer = credits.mixer.ifBlank { track.engineer },
                releaseDate = credits.releaseDate.ifBlank { track.releaseDate },
                musicalKey = credits.musicalKey.ifBlank { track.musicalKey },
                bpm = if (credits.bpm in 45..220) credits.bpm else track.bpm,
                genre = credits.genre.ifBlank { track.genre },
                year = parsedRelYear?.takeIf { it in 1900..2030 } ?: track.year,
                distributor = credits.distributor.ifBlank { track.distributor },
                isrc = credits.isrc.ifBlank { track.isrc },
                discNumber = credits.discNumber.ifBlank { track.discNumber },
                copyright = credits.copyright.ifBlank { track.copyright }
            )
            if (merged.isLocalFile) {
                db.trackDao().upsertTrack(merged)
            }
            if (_playback.value.currentTrack?.id == merged.id) {
                _playback.value = _playback.value.copy(currentTrack = merged)
            }
            val foundAny = listOf(credits.composer, credits.producer, credits.lyricist, credits.arranger, credits.mixer, credits.distributor, credits.isrc).any { it.isNotBlank() }
            showToast(if (foundAny) "Loaded full track credits & metadata!" else "Updated available credits for ${track.title}")
        }
    }

    fun toggleFavorite(track: TrackEntity) {
        com.example.orng.ui.GlobalLikeToastBus.emit(!track.isFavorite, track.title)
        updateTrackMetadata(track.copy(isFavorite = !track.isFavorite))
    }

    fun toggleDislike(trackId: String) {
        viewModelScope.launch {
            val current = parseUnlockedSet(settings.value.dislikedTrackIdsJson)
            val next = if (current.contains(trackId)) current - trackId else current + trackId
            prefs.update { it.copy(dislikedTrackIdsJson = Json.encodeToString(next.toList())) }
            showToast(if (next.contains(trackId)) "Marked thumbs down" else "Cleared thumbs down")
        }
    }

    fun deleteTrack(track: TrackEntity) {
        viewModelScope.launch {
            val updatedBlocklist = _deletedTrackKeys.value + track.id + track.uriString
            _deletedTrackKeys.value = updatedBlocklist
            withContext(Dispatchers.IO) {
                persistDeletedTrackKeys(updatedBlocklist)
                runCatching {
                    val uri = Uri.parse(track.uriString)
                    val path = uri.path
                    if (uri.scheme == "file" && path != null) {
                        val f = File(path)
                        if (f.exists() && f.canonicalPath.startsWith(context.filesDir.canonicalPath)) {
                            f.delete()
                        }
                    }
                }
            }
            db.trackDao().deleteTrack(track.id)
            db.lyricsDao().upsertLyrics(
                LyricsEntity(
                    trackId = track.id,
                    lrcText = "",
                    isEnhanced = false,
                    offsetMs = 0L,
                    translationText = ""
                )
            )
            val curQ = _playback.value.queue.filterNot { it.id == track.id }
            if (curQ.isEmpty()) {
                mediaController?.stop()
                mediaController?.clearMediaItems()
                _playback.value = _playback.value.copy(
                    currentTrack = null,
                    queue = emptyList(),
                    queueIndex = 0,
                    isPlaying = false,
                    positionMs = 0L,
                    durationMs = 0L
                )
            } else if (_playback.value.currentTrack?.id == track.id) {
                val nextTrack = curQ.first()
                _playback.value = _playback.value.copy(
                    currentTrack = nextTrack,
                    queue = curQ,
                    queueIndex = 0,
                    durationMs = nextTrack.durationMs
                )
                syncControllerQueue(curQ, 0, autoPlay = _playback.value.isPlaying)
            } else {
                val nextIdx = curQ.indexOfFirst { it.id == _playback.value.currentTrack?.id }.coerceAtLeast(0)
                _playback.value = _playback.value.copy(queue = curQ, queueIndex = nextIdx)
            }
            pushWidgets()
            showToast("Deleted ${track.title} from library")
        }
    }

    fun setNowPlayingStageMode(mode: String) {
        updateSettings { it.copy(nowPlayingStageMode = mode) }
    }

    fun toggleLibraryCategory(category: String) {
        viewModelScope.launch {
            val current = runCatching {
                Json.decodeFromString<List<String>>(settings.value.libraryVisibleCategoriesJson)
            }.getOrDefault(emptyList())
            val next = if (current.contains(category)) {
                if (current.size <= 1) current else current - category
            } else {
                current + category
            }
            prefs.update { it.copy(libraryVisibleCategoriesJson = Json.encodeToString(next)) }
        }
    }

    fun addTrackToPlaylist(playlistId: String, trackId: String) {
        viewModelScope.launch {
            val existing = db.playlistDao().getPlaylistRefsOnce().filter { it.playlistId == playlistId }
            if (existing.none { it.trackId == trackId }) {
                db.playlistDao().upsertPlaylistTracks(
                    listOf(PlaylistTrackCrossRef(playlistId, trackId, existing.size))
                )
            }
            val plName = playlists.value.firstOrNull { it.id == playlistId }?.name ?: "Playlist"
            showToast("Added to $plName")
        }
    }

    fun addBookmark(trackId: String, posMs: Long, note: String) {
        viewModelScope.launch {
            db.bookmarkDao().upsertBookmark(
                BookmarkEntity(
                    id = "bm_${UUID.randomUUID().toString().take(8)}",
                    trackId = trackId,
                    positionMs = posMs,
                    note = note.ifBlank { "Bookmark at ${LrcParser.formatTimestamp(posMs)}" }
                )
            )
            showToast("Saved bookmark")
        }
    }

    fun saveLyrics(trackId: String, lrcText: String, offsetMs: Long, isEnhanced: Boolean = lrcText.contains("<")) {
        viewModelScope.launch {
            val existing = db.lyricsDao().getLyricsForTrack(trackId)
            db.lyricsDao().upsertLyrics(
                LyricsEntity(
                    trackId = trackId,
                    lrcText = lrcText,
                    isEnhanced = isEnhanced,
                    offsetMs = offsetMs,
                    translationText = existing?.translationText ?: "",
                    source = "USER_EDITED",
                    trustExactTiming = true
                )
            )
            showToast("Lyrics saved")
        }
    }

    fun nudgeLyricsOffset(trackId: String, deltaMs: Long) {
        viewModelScope.launch {
            val existing = db.lyricsDao().getLyricsForTrack(trackId) ?: return@launch
            val next = (existing.offsetMs + deltaMs).coerceIn(-45_000L, 45_000L)
            db.lyricsDao().upsertLyrics(existing.copy(offsetMs = next))
        }
    }

    fun setLyricsOffsetMs(trackId: String, offsetMs: Long) {
        viewModelScope.launch {
            val existing = db.lyricsDao().getLyricsForTrack(trackId) ?: return@launch
            db.lyricsDao().upsertLyrics(existing.copy(offsetMs = offsetMs.coerceIn(-45_000L, 45_000L)))
        }
    }

    fun shareLocalTrackWithLrc(track: TrackEntity, asBounzePack: Boolean = false) {
        viewModelScope.launch {
            val lyricsEnt = db.lyricsDao().getLyricsForTrack(track.id)
            val result = if (asBounzePack) {
                com.example.orng.system.LocalTrackLrcSharer.sharePortableBounzePack(
                    context = context,
                    track = track,
                    lrcText = lyricsEnt?.lrcText,
                    translationText = lyricsEnt?.translationText,
                    offsetMs = lyricsEnt?.offsetMs ?: 0L
                )
            } else {
                com.example.orng.system.LocalTrackLrcSharer.shareTrackAndLrcFiles(
                    context = context,
                    track = track,
                    lrcText = lyricsEnt?.lrcText,
                    offsetMs = lyricsEnt?.offsetMs ?: 0L
                )
            }
            result.onSuccess { msg -> showToast(msg) }
                .onFailure { err -> showToast(err.message ?: "Could not share local track") }
        }
    }

    fun importReceivedBounzePack(
        pack: com.example.orng.system.ImportedBounzePack,
        playImmediately: Boolean = true
    ) {
        viewModelScope.launch {
            val durationMs = kotlinx.coroutines.withContext(Dispatchers.IO) {
                runCatching {
                    val mmr = android.media.MediaMetadataRetriever()
                    try {
                        mmr.setDataSource(context, Uri.parse(pack.audioUri))
                        mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                    } finally {
                        runCatching { mmr.release() }
                    }
                }.getOrDefault(0L)
            }
            val cleanId = "drop_${java.util.UUID.randomUUID().toString().take(10)}"
            val ext = pack.audioUri.substringAfterLast('.', "mp3").take(4).uppercase()
            val track = TrackEntity(
                id = cleanId,
                uriString = pack.audioUri,
                title = pack.title.ifBlank { "Shared Track" },
                artist = pack.artist.ifBlank { "BOUNZE! Drop" },
                album = pack.album.ifBlank { "BOUNZE! Drop" },
                genre = pack.genre.ifBlank { "Hi-Res" },
                year = pack.year.takeIf { it in 1900..2100 } ?: 2026,
                trackNumber = pack.trackNumber.coerceAtLeast(1),
                durationMs = durationMs,
                codec = ext.ifBlank { "MP3" },
                sampleRateHz = 48000,
                bitDepth = if (ext == "FLAC" || ext == "WAV") 24 else 16,
                bitrateKbps = if (ext == "FLAC" || ext == "WAV") 1411 else 320,
                bpm = pack.bpm.coerceIn(40, 220),
                artUri = pack.coverArtUri,
                albumArtist = pack.albumArtist,
                composer = pack.composer,
                producer = pack.producer,
                distributor = pack.distributor,
                isrc = pack.isrc,
                copyright = pack.copyright,
                folderLabel = "BOUNZE! Drops"
            )
            db.trackDao().upsertTrack(track)
            if (pack.lrcText.isNotBlank()) {
                db.lyricsDao().upsertLyrics(
                    LyricsEntity(
                        trackId = cleanId,
                        lrcText = pack.lrcText,
                        isEnhanced = pack.lrcText.contains("<"),
                        offsetMs = pack.offsetMs,
                        translationText = pack.translationText,
                        source = "BOUNZE_PACK",
                        trustExactTiming = true
                    )
                )
            }
            showToast(
                if (pack.lrcText.isNotBlank()) "Saved ${track.title} + synced LRC!"
                else "Saved ${track.title} to Library!"
            )
            if (playImmediately) {
                playTrack(track, listOf(track))
            }
        }
    }

    private var lastSyncedPartyTrackKey: String = ""

    fun syncGuestPartyPlayback(
        nowPlaying: com.example.orng.party.BounzePartyNowPlaying,
        streamUrl: String?,
        lrcText: String?,
        targetPosMs: Long
    ) {
        viewModelScope.launch {
            val key = "${nowPlaying.trackId}|${nowPlaying.youtubeVideoId}|${streamUrl.orEmpty()}"
            val cur = _playback.value.currentTrack
            val isSameTrack = key == lastSyncedPartyTrackKey && cur != null
            if (!isSameTrack) {
                lastSyncedPartyTrackKey = key
                when {
                    nowPlaying.youtubeVideoId.length == 11 -> {
                        val ytItem = YtMusicItem(
                            videoId = nowPlaying.youtubeVideoId,
                            title = nowPlaying.title.ifBlank { "BOUNZE! Party Track" },
                            artist = nowPlaying.artist.ifBlank { "Party Host" },
                            album = nowPlaying.album,
                            durationSec = (nowPlaying.durationMs / 1000L).coerceAtLeast(0L),
                            thumbnailUrl = nowPlaying.artUri,
                            isVideo = false
                        )
                        playYouTubeMusicItem(ytItem, openVideo = false) { _ ->
                            if (targetPosMs > 1200L) seekTo(targetPosMs)
                        }
                    }
                    !streamUrl.isNullOrBlank() -> {
                        val partyTrackId = "party_${nowPlaying.trackId.ifBlank { "live" }}"
                        val partyTrack = TrackEntity(
                            id = partyTrackId,
                            uriString = streamUrl,
                            title = nowPlaying.title.ifBlank { "BOUNZE! Party Live" },
                            artist = nowPlaying.artist.ifBlank { "Party Host" },
                            album = nowPlaying.album.ifBlank { "BOUNZE! Party" },
                            durationMs = nowPlaying.durationMs,
                            codec = nowPlaying.audioExt.uppercase().ifBlank { "STREAM" },
                            sampleRateHz = 48000,
                            bitDepth = 16,
                            bitrateKbps = 320,
                            artUri = nowPlaying.artUri.ifBlank { null },
                            folderLabel = "BOUNZE! Party"
                        )
                        if (!lrcText.isNullOrBlank()) {
                            db.lyricsDao().upsertLyrics(
                                LyricsEntity(
                                    trackId = partyTrackId,
                                    lrcText = lrcText,
                                    isEnhanced = lrcText.contains("<"),
                                    offsetMs = nowPlaying.lrcOffsetMs,
                                    translationText = ""
                                )
                            )
                        }
                        playTrack(partyTrack, listOf(partyTrack))
                        if (targetPosMs > 1200L) {
                            kotlinx.coroutines.delay(450L)
                            seekTo(targetPosMs)
                        }
                    }
                }
            } else {
                // Keep playback state and position tight with the host
                val curPlaying = _playback.value.isPlaying
                if (nowPlaying.isPlaying != curPlaying) {
                    togglePlayPause()
                }
                val drift = kotlin.math.abs(_playback.value.positionMs - targetPosMs)
                if (nowPlaying.durationMs > 0L && drift > 1100L) {
                    seekTo(targetPosMs.coerceIn(0L, nowPlaying.durationMs))
                }
                if (!lrcText.isNullOrBlank() && cur != null) {
                    val existing = db.lyricsDao().getLyricsForTrack(cur.id)
                    if (existing == null || existing.lrcText != lrcText || existing.offsetMs != nowPlaying.lrcOffsetMs) {
                        db.lyricsDao().upsertLyrics(
                            LyricsEntity(
                                trackId = cur.id,
                                lrcText = lrcText,
                                isEnhanced = lrcText.contains("<"),
                                offsetMs = nowPlaying.lrcOffsetMs,
                                translationText = existing?.translationText ?: ""
                            )
                        )
                    }
                }
            }
        }
    }

    fun enqueuePartyItem(item: com.example.orng.party.BounzePartyQueueItem) {
        viewModelScope.launch {
            val existing = tracks.value.firstOrNull {
                it.title.equals(item.title, ignoreCase = true) &&
                    it.artist.equals(item.artist, ignoreCase = true)
            }
            if (existing != null) {
                addToQueue(existing)
                showToast("${item.addedBy} queued ${existing.title}!")
            } else if (item.youtubeVideoId.length == 11) {
                val ytTrack = TrackEntity(
                    id = "yt_${item.youtubeVideoId}",
                    uriString = "https://www.youtube.com/watch?v=${item.youtubeVideoId}",
                    title = item.title,
                    artist = item.artist,
                    album = item.album,
                    durationMs = item.durationMs,
                    artUri = item.artUri.ifBlank { null },
                    folderLabel = "YouTube Stream"
                )
                addToQueue(ytTrack)
                showToast("${item.addedBy} queued ${ytTrack.title}!")
            }
        }
    }

    fun triggerCartoonTransition(label: String) {
        if (!settings.value.cartoonTransitionsEnabled || settings.value.reducedMotion) return
        val cast = WeirdCartoonCast.byId(settings.value.cartoonCharacterId)
        _cartoonTransition.value = CartoonTransitionEvent(
            id = System.nanoTime(),
            label = label,
            cast = cast
        )
    }

    fun completeWalkthrough() {
        viewModelScope.launch {
            prefs.update { it.copy(walkthroughCompleted = true) }
            triggerCartoonTransition("WELCOME TO BOUNZE")
        }
    }

    fun resetWalkthrough() {
        viewModelScope.launch {
            prefs.update { it.copy(walkthroughCompleted = false) }
        }
    }

    fun moveLibraryCategory(category: String, delta: Int) {
        viewModelScope.launch {
            val current = runCatching {
                Json.decodeFromString<List<String>>(settings.value.libraryVisibleCategoriesJson)
            }.getOrDefault(emptyList()).toMutableList()
            val idx = current.indexOf(category)
            val target = (idx + delta).coerceIn(0, current.lastIndex)
            if (idx >= 0 && idx != target) {
                val item = current.removeAt(idx)
                current.add(target, item)
                prefs.update { it.copy(libraryVisibleCategoriesJson = Json.encodeToString(current)) }
            }
        }
    }

    fun ensureOnlineLyricsForTrack(track: TrackEntity) {
        if (track.id.startsWith("stream_")) return
        viewModelScope.launch {
            val existing = db.lyricsDao().getLyricsForTrack(track.id)
            if (existing != null && existing.lrcText.isNotBlank()) {
                val targetLang = settings.value.lyricsTranslationTargetLang.ifBlank { "en" }
                val rule = LyricsTranslator.classifyDisplayRule(existing.lrcText, targetLang)
                val needsTriLineUpgrade = rule in setOf(
                    LyricDisplayRule.NON_LATIN_TRILINE,
                    LyricDisplayRule.ROMANIZED_NON_LATIN_TRILINE,
                    LyricDisplayRule.FILIPINO_BAYBAYIN_TRILINE
                ) && !existing.translationText.contains("|||")
                val needsBilingualUpgrade = rule == LyricDisplayRule.LATIN_BILINGUAL && existing.translationText.isBlank()
                if ((needsTriLineUpgrade || needsBilingualUpgrade) &&
                    (settings.value.lyricsShowTranslation || settings.value.lyricsShowPronunciation)
                ) {
                    persistThreeLineLyricsForTrack(
                        trackId = track.id,
                        lrcText = existing.lrcText,
                        isWordSynced = existing.isEnhanced,
                        existingOffsetMs = existing.offsetMs,
                        initialTranslation = existing.translationText,
                        forceReTranslate = true
                    )
                }
                return@launch
            }
            if (!settings.value.autoFetchOnlineLyrics) return@launch
            val preferred = LyricsProvider.byId(settings.value.preferredLyricsProviderId)
            fetchOnlineLyricsForTrack(track = track, provider = preferred, silent = true)
        }
    }

    fun fetchOnlineLyricsForTrack(
        track: TrackEntity,
        provider: LyricsProvider = LyricsProvider.byId(settings.value.preferredLyricsProviderId),
        customTitle: String? = null,
        customArtist: String? = null,
        silent: Boolean = false
    ) {
        lyricsFetchJob?.cancel()
        lyricsFetchJob = viewModelScope.launch {
            val icyNow = _nativeStreamSession.value.radioNowPlaying
            val (queryTitle, queryArtist) = if (track.id.startsWith("stream_") && customTitle.isNullOrBlank()) {
                val exact = icyNow?.let {
                    OnlineLyricsRepository.extractExactRadioSong(
                        icyRawTitle = it.rawStreamTitle,
                        icyArtist = it.artist,
                        stationName = track.title
                    )
                }
                if (exact == null) {
                    _lyricsFetchStatus.value = LyricsFetchStatus(
                        isLoading = false,
                        message = "Waiting for radio station to broadcast song title..."
                    )
                    if (!silent) showToast("No song title broadcast yet — use Song Detector!")
                    return@launch
                }
                exact.title to exact.artist
            } else {
                (customTitle?.takeIf { it.isNotBlank() } ?: track.title) to
                    (customArtist?.takeIf { it.isNotBlank() } ?: track.artist)
            }

            _lyricsFetchStatus.value = LyricsFetchStatus(
                isLoading = true,
                activeProvider = provider,
                message = "Searching ${provider.label}..."
            )
            val result = OnlineLyricsRepository.fetchLyrics(
                title = queryTitle,
                artist = queryArtist,
                album = if (track.id.startsWith("stream_")) "" else track.album,
                durationMs = track.durationMs,
                preferredProvider = provider,
                onTryingProvider = { trying ->
                    _lyricsFetchStatus.value = LyricsFetchStatus(
                        isLoading = true,
                        activeProvider = trying,
                        message = "Trying ${trying.label}..."
                    )
                }
            )
            if (result != null && result.lrcText.isNotBlank()) {
                val existing = db.lyricsDao().getLyricsForTrack(track.id)
                persistThreeLineLyricsForTrack(
                    trackId = track.id,
                    lrcText = result.lrcText,
                    isWordSynced = result.isWordSynced,
                    existingOffsetMs = existing?.offsetMs ?: 0L,
                    initialTranslation = result.translationText,
                    forceReTranslate = true
                )
                _lyricsFetchStatus.value = LyricsFetchStatus(
                    isLoading = false,
                    lastProviderUsed = result.provider,
                    message = "Loaded from ${result.provider.label}" +
                        (if (result.isWordSynced) " · Word-Sync" else if (result.isSynced) " · Synced" else " · Plain")
                )
                if (!silent) showToast("Lyrics loaded from ${result.provider.label}")
                pushWidgets()
            } else {
                _lyricsFetchStatus.value = LyricsFetchStatus(
                    isLoading = false,
                    lastProviderUsed = null,
                    message = "No lyrics found on ${provider.label} — try another provider or manual query"
                )
                if (!silent) showToast("No lyrics matched on ${provider.label}")
            }
        }
    }

    fun createPlaylist(name: String, trackIds: List<String>, isSmart: Boolean = false, rulesJson: String = "") {
        viewModelScope.launch {
            val pid = "pl_${UUID.randomUUID().toString().take(8)}"
            db.playlistDao().upsertPlaylist(
                PlaylistEntity(
                    id = pid,
                    name = name.ifBlank { "Untitled Mix" },
                    isSmart = isSmart,
                    smartRulesJson = rulesJson
                )
            )
            db.playlistDao().upsertPlaylistTracks(
                trackIds.mapIndexed { idx, tid -> PlaylistTrackCrossRef(pid, tid, idx) }
            )
            showToast("Created playlist: $name")
        }
    }

    fun saveQueueAsPlaylist(name: String) {
        createPlaylist(name, _playback.value.queue.map { it.id })
    }

    fun moveShelfItem(item: ShelfItemEntity, targetShelfId: String) {
        viewModelScope.launch {
            db.shelfDao().upsertShelfItem(item.copy(shelfId = targetShelfId))
            showToast("Moved ${item.title}")
        }
    }

    fun autoSortShelfItems(mode: String) {
        viewModelScope.launch {
            val items = shelfItems.value
            val sorted = when (mode) {
                "artist" -> items.sortedBy { it.artist.lowercase() }
                "year" -> items.sortedByDescending { it.year }
                "color" -> items.sortedBy { it.seedHex }
                else -> items.sortedBy { it.title.lowercase() }
            }
            db.shelfDao().upsertShelfItems(sorted.mapIndexed { idx, it -> it.copy(sortOrder = idx) })
            showToast("Shelves sorted by $mode")
        }
    }

    fun unlockOrToggleDecor(decor: ShelfDecorEntity) {
        viewModelScope.launch {
            db.shelfDao().upsertDecorItem(decor.copy(isUnlocked = !decor.isUnlocked))
            showToast(if (!decor.isUnlocked) "Added ${decor.label} to shelf" else "Removed ${decor.label} from shelf")
        }
    }

    fun updateVisualizer(transform: (VisualizerConfig) -> VisualizerConfig) {
        _visualizerConfig.value = transform(_visualizerConfig.value)
    }

    fun saveVisualizerFavorite(name: String) {
        val c = _visualizerConfig.value
        viewModelScope.launch {
            db.customizationDao().upsertVisualizerPreset(
                VisualizerPresetEntity(
                    id = "vis_${UUID.randomUUID().toString().take(8)}",
                    name = name.ifBlank { "Saved Visual" },
                    geometryId = c.geometryId,
                    motionId = c.motionId,
                    paletteId = c.paletteId,
                    reactivityId = c.reactivityId,
                    density = c.density,
                    glow = c.glowSoftness,
                    speed = c.speed,
                    symmetry = c.symmetry,
                    trail = c.trailLength,
                    gain = c.reactivityGain
                )
            )
            showToast("Saved visualizer preset")
        }
    }

    fun selectCompanionBuddy(buddyId: String) {
        viewModelScope.launch {
            val cur = companionState.value
            db.companionDao().upsertCompanion(cur.copy(selectedBuddy = buddyId))
            pushWidgets()
        }
    }

    fun setCompanionPlacement(mode: String) {
        viewModelScope.launch {
            val cur = companionState.value
            db.companionDao().upsertCompanion(cur.copy(placementMode = mode))
        }
    }

    fun toggleIdleChatter() {
        viewModelScope.launch {
            val cur = companionState.value
            db.companionDao().upsertCompanion(cur.copy(idleChatterEnabled = !cur.idleChatterEnabled))
        }
    }

    fun onPetCompanion() {
        companionManager.onPet()
        viewModelScope.launch {
            val cur = companionState.value
            db.companionDao().upsertCompanion(cur.copy(totalPets = cur.totalPets + 1))
        }
    }

    fun buyOrEquipWardrobe(itemId: String, cost: Int, name: String) {
        val cur = companionState.value
        val unlocked = parseUnlockedSet(cur.unlockedItemsJson)
        val equipped = parseUnlockedSet(cur.equippedAccessoriesJson).toMutableSet()
        if (!unlocked.contains(itemId)) {
            spendCoins(cost, "Bought wardrobe: $name") {
                viewModelScope.launch {
                    val latest = db.companionDao().getCompanionOnce() ?: cur
                    val nextUnlocked = unlocked + itemId
                    equipped.add(itemId)
                    db.companionDao().upsertCompanion(
                        latest.copy(
                            unlockedItemsJson = Json.encodeToString(nextUnlocked.toList()),
                            equippedAccessoriesJson = Json.encodeToString(equipped.toList())
                        )
                    )
                }
            }
        } else {
            if (equipped.contains(itemId)) equipped.remove(itemId) else equipped.add(itemId)
            viewModelScope.launch {
                db.companionDao().upsertCompanion(
                    cur.copy(equippedAccessoriesJson = Json.encodeToString(equipped.toList()))
                )
            }
        }
    }

    fun recordArcadeResult(gameId: String, trackId: String?, score: Int, accuracy: Float, grade: String, coinsWon: Int = 0) {
        viewModelScope.launch {
            db.arcadeAndStatsDao().insertArcadeScore(
                ArcadeScoreEntity(
                    id = "arc_${UUID.randomUUID().toString().take(8)}",
                    gameId = gameId,
                    trackId = trackId,
                    score = score,
                    accuracy = accuracy,
                    grade = grade
                )
            )
            showToast("Saved $gameId high score: $score ($grade)")
        }
    }

    fun claimDailyQuestCoins(amount: Int = 15) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        if (settings.value.dailyQuestClaimedDay == today) {
            showToast("Today's Daily Quest already completed!")
            return
        }
        viewModelScope.launch {
            prefs.update { it.copy(dailyQuestClaimedDay = today) }
            showToast("Daily Listening Streak logged!")
        }
    }

    private suspend fun onRealPlaybackChunk(track: TrackEntity?) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        if (track != null) {
            db.arcadeAndStatsDao().insertListeningEvent(
                ListeningEventEntity(
                    id = "evt_${UUID.randomUUID().toString().take(8)}",
                    trackId = track.id,
                    durationMs = 10_000L,
                    dayKey = today,
                    codec = track.codec
                )
            )
        }
    }

    suspend fun awardCoins(amount: Int, reason: String) {
        // Unlocked mode; no coin economy.
    }

    fun spendCoins(cost: Int, reason: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            onSuccess()
        }
    }

    fun startSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        if (minutes <= 0) {
            _playback.value = _playback.value.copy(sleepRemainingSec = 0)
            return
        }
        sleepJob = viewModelScope.launch {
            var rem = minutes * 60
            val origVol = _playback.value.volume
            while (rem > 0) {
                _playback.value = _playback.value.copy(sleepRemainingSec = rem)
                if (rem <= 10 && settings.value.sleepFadeLast10s) {
                    mediaController?.volume = origVol * (rem / 10f)
                }
                delay(1000L)
                rem--
            }
            if (settings.value.sleepWaitTrackEnd && _playback.value.isPlaying) {
                val finishingTrackId = _playback.value.currentTrack?.id
                showToast("Sleep timer waiting for current track to finish…")
                var waitedSec = 0
                while (_playback.value.isPlaying &&
                    _playback.value.currentTrack?.id == finishingTrackId &&
                    waitedSec < 600
                ) {
                    val remainingMs = (_playback.value.durationMs - _playback.value.positionMs).coerceAtLeast(0L)
                    if (settings.value.sleepFadeLast10s && remainingMs in 1L..5_000L) {
                        mediaController?.volume = origVol * (remainingMs / 5_000f)
                    }
                    delay(500L)
                    waitedSec++
                }
            }
            mediaController?.pause()
            mediaController?.volume = origVol
            _playback.value = _playback.value.copy(sleepRemainingSec = 0)
            showToast("Sleep timer paused playback gently")
        }
    }

    fun togglePomodoro() {
        if (_playback.value.pomodoroRunning) {
            pomodoroJob?.cancel()
            _playback.value = _playback.value.copy(pomodoroRunning = false)
            viewModelScope.launch { pushWidgets() }
        } else {
            val startRem = _playback.value.pomodoroRemainingSec.coerceAtLeast(1)
            val endRealtimeMs = android.os.SystemClock.elapsedRealtime() + startRem * 1000L
            _playback.value = _playback.value.copy(
                pomodoroRunning = true,
                pomodoroTotalSec = _playback.value.pomodoroTotalSec.coerceAtLeast(startRem)
            )
            pomodoroJob?.cancel()
            pomodoroJob = viewModelScope.launch {
                while (isActive) {
                    val leftSec = (((endRealtimeMs - android.os.SystemClock.elapsedRealtime()) + 499L) / 1000L).toInt().coerceAtLeast(0)
                    if (leftSec != _playback.value.pomodoroRemainingSec) {
                        _playback.value = _playback.value.copy(pomodoroRemainingSec = leftSec)
                        if (leftSec % 5 == 0) pushWidgets()
                    }
                    if (leftSec <= 0) break
                    delay(250L)
                }
                val defaultSec = settings.value.pomodoroMinutes.coerceAtLeast(1) * 60
                _playback.value = _playback.value.copy(
                    pomodoroRunning = false,
                    pomodoroRemainingSec = defaultSec,
                    pomodoroTotalSec = defaultSec,
                    pomodoroSessionsCompleted = _playback.value.pomodoroSessionsCompleted + 1
                )
                showToast("Focus session complete! Take a breather.")
                pushWidgets()
            }
        }
    }

    fun resetPomodoro(minutes: Int = settings.value.pomodoroMinutes) {
        pomodoroJob?.cancel()
        val safeMins = minutes.coerceIn(1, 180)
        viewModelScope.launch { prefs.update { it.copy(pomodoroMinutes = safeMins) } }
        _playback.value = _playback.value.copy(
            pomodoroRunning = false,
            pomodoroRemainingSec = safeMins * 60,
            pomodoroTotalSec = safeMins * 60
        )
        viewModelScope.launch { pushWidgets() }
    }

    fun exportWavTrim(destUri: Uri, startMs: Long, endMs: Long) {
        val track = _playback.value.currentTrack ?: return
        viewModelScope.launch {
            val res = WavTrimmerExporter.exportTrimmedWav(context, Uri.parse(track.uriString), destUri, startMs, endMs)
            showToast(res.getOrElse { it.message ?: "Export failed" })
        }
    }

    fun exportLyricCard(destUri: Uri, lines: List<String>) {
        val track = _playback.value.currentTrack ?: return
        val palette = activePalette.value
        val grid = settings.value.gridPaperEnabled
        viewModelScope.launch {
            val bmp = withContext(Dispatchers.Default) {
                LyricCardExporter.renderLyricCardBitmap(lines, track.title, track.artist, palette, grid)
            }
            val res = LyricCardExporter.exportPng(context, destUri, bmp)
            showToast(res.getOrElse { it.message ?: "Export failed" })
        }
    }

    fun importTtBluescreensFont(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val dir = File(context.filesDir, "fonts").apply { mkdirs() }
                val dest = File(dir, "tt_bluescreens.ttf")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { input.copyTo(it) }
                } ?: error("Cannot read font file")
                com.example.ui.theme.OrngFonts.invalidateImportedFontCache()
            }.onSuccess {
                updateSettings {
                    it.copy(
                        fontPairingId = com.example.ui.theme.FontPairing.TT_BLUESCREENS_INTER.id,
                        autoThemeFont = false
                    )
                }
                showToast("Installed & activated TT Bluescreens local font!")
            }.onFailure {
                showToast("Font import failed: ${it.message}")
            }
        }
    }

    fun exportBackupJson(uri: Uri) {
        viewModelScope.launch {
            val res = backupManager.exportJsonToUri(uri, settings.value)
            showToast(res.getOrElse { it.message ?: "Backup failed" })
        }
    }

    fun exportBackupZip(uri: Uri) {
        viewModelScope.launch {
            val res = backupManager.exportZipToUri(uri, settings.value)
            showToast(res.getOrElse { it.message ?: "ZIP backup failed" })
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            val res = backupManager.importFromUri(uri)
            showToast(res.getOrElse { it.message ?: "Restore failed" })
        }
    }

    fun wipeProfile() {
        viewModelScope.launch {
            _deletedTrackKeys.value = emptySet()
            withContext(Dispatchers.IO) { runCatching { deletedBlocklistFile.delete() } }
            backupManager.wipeAllData()
            showToast("Profile wiped & reset to default pastel")
        }
    }

    fun showToast(text: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
        _toast.value = ToastMessage(text = text, actionLabel = actionLabel, onAction = onAction)
    }

    fun dismissToast() {
        _toast.value = null
    }

    fun saveWidgetLayout(layout: WidgetLayoutEntity) {
        viewModelScope.launch {
            db.customizationDao().upsertWidgetLayout(layout)
            pushWidgets()
            showToast("Saved widget preset: ${layout.name}")
        }
    }

    suspend fun pushWidgets() = withContext(Dispatchers.IO) {
        val pb = _playback.value
        val t = pb.currentTrack
        val lyricsObj = allLyrics.value.firstOrNull { it.trackId == t?.id }
        val parsed: ParsedLyrics? = lyricsObj?.let { LrcParser.parse(it.lrcText, it.translationText) }
        val activeIdx = if (parsed != null) {
            LrcParser.activeLineIndex(parsed, pb.positionMs, lyricsObj?.offsetMs ?: 0L)
        } else {
            -1
        }
        val radioLive = _nativeStreamSession.value.radioNowPlaying?.rawStreamTitle
        val cleanNotes = t?.let { AudioImporter.parseStructuredCredits(it).userNotes }.orEmpty()
        val curLine = radioLive?.takeIf { t?.id?.startsWith("stream_") == true }
            ?: parsed?.lines?.getOrNull(activeIdx)?.text
            ?: cleanNotes.takeIf { it.isNotBlank() }
            ?: "Tap to view synced lyrics"
        val nextLine = parsed?.lines?.getOrNull(activeIdx + 1)?.text ?: ""
        val min = pb.pomodoroRemainingSec / 60
        val sec = pb.pomodoroRemainingSec % 60
        val buddy = CompanionCatalog.buddyById(companionState.value.selectedBuddy).name
        val progFrac = if (pb.durationMs > 0L) (pb.positionMs.toFloat() / pb.durationMs.toFloat()).coerceIn(0f, 1f) else 0.35f

        WidgetSyncManager.pushAllUpdates(
            context = context,
            title = t?.title ?: "No track loaded",
            artist = t?.artist ?: "Import music to start",
            isPlaying = pb.isPlaying,
            techBadge = t?.technicalBadge ?: "Offline · Hi-Res Ready",
            lyricCurrent = curLine,
            lyricNext = nextLine,
            buddyName = buddy,
            coins = companionState.value.coins,
            timerText = String.format(Locale.US, "%02d:%02d", min, sec),
            timerRunning = pb.pomodoroRunning,
            shelfAlbums = tracks.value.map { it.album }.distinct().take(4),
            themeId = settings.value.activeThemeId,
            artUri = t?.artUri,
            progressFrac = progFrac
        )
    }

    override fun onCleared() {
        ytPlayJob?.cancel()
        streamPrefetchJob?.cancel()
        lyricsFetchJob?.cancel()
        sleepJob?.cancel()
        pomodoroJob?.cancel()
        stopIcyMetadataPolling()
        ActiveNativePlayerCoordinator.registerBackgroundAudioStopper {}
        ActiveNativePlayerCoordinator.stopActiveVideoPlayer()
        runCatching { context.unregisterReceiver(widgetCommandReceiver) }
        ambientEngine.stop()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onCleared()
    }

    private fun parseUnlockedSet(json: String): Set<String> = runCatching {
        Json.decodeFromString<List<String>>(json).toSet()
    }.getOrDefault(emptySet())

    private fun CustomThemeEntity.toPalette(): OrngThemePalette = OrngThemePalette(
        id = id,
        name = name,
        subtitle = "Custom theme",
        isDark = isDark,
        bg = AlbumArtPastelExtractor.hexToColor(bgHex, OrngThemes.LavenderMilk.bg),
        surface = AlbumArtPastelExtractor.hexToColor(surfaceHex, OrngThemes.LavenderMilk.surface),
        surface2 = AlbumArtPastelExtractor.hexToColor(surface2Hex, OrngThemes.LavenderMilk.surface2),
        ink = AlbumArtPastelExtractor.hexToColor(inkHex, OrngThemes.LavenderMilk.ink),
        inkMuted = AlbumArtPastelExtractor.hexToColor(inkHex, OrngThemes.LavenderMilk.ink).copy(alpha = 0.65f),
        accent = AlbumArtPastelExtractor.hexToColor(accentHex, OrngThemes.LavenderMilk.accent),
        accent2 = AlbumArtPastelExtractor.hexToColor(accent2Hex, OrngThemes.LavenderMilk.accent2),
        onAccent = if (isDark) Color(0xFF1A1626) else Color.White,
        cornerRadiusDp = cornerRadiusDp,
        borderStyle = runCatching { BorderStyle.valueOf(borderStyle) }.getOrDefault(BorderStyle.SOFT_ELEVATED),
        overlay = runCatching { DecorativeOverlay.valueOf(overlay) }.getOrDefault(DecorativeOverlay.NONE)
    )
}
