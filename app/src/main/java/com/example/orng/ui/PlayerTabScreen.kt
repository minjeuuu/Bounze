package com.example.orng.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.PlaybackUiState
import com.example.orng.audio.AudioTelemetry
import com.example.orng.companion.CompanionUiSnapshot
import com.example.orng.data.BookmarkEntity
import com.example.orng.data.LyricsEntity
import com.example.orng.data.NowPlayingSkin
import com.example.orng.data.OrngSettingsState
import com.example.orng.data.PlaylistEntity
import com.example.orng.data.RepeatModeState
import com.example.orng.data.SeekbarStyle
import com.example.orng.data.ShuffleModeState
import com.example.orng.data.TrackEntity
import com.example.orng.data.VisualizerPresetEntity
import com.example.orng.lyrics.LrcParser
import com.example.orng.lyrics.LyricsFetchStatus
import com.example.orng.lyrics.LyricsProvider
import com.example.orng.online.AdFreeYouTubeVideoStage
import com.example.orng.online.ArtistBioInfo
import com.example.orng.online.BounzeOnlineService
import com.example.orng.visualizer.RetroD3VisualizerStage
import com.example.orng.visualizer.VisualizerCanvas
import com.example.orng.visualizer.VisualizerConfig
import com.example.orng.visualizer.liquidGlassVisualizer
import com.example.ui.theme.AlbumArtPastelExtractor
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun PlayerTabScreen(
    playback: PlaybackUiState,
    settings: OrngSettingsState,
    telemetry: AudioTelemetry,
    visConfig: VisualizerConfig,
    visFavorites: List<VisualizerPresetEntity>,
    unlockedGeometryIds: Set<String>,
    bookmarks: List<BookmarkEntity>,
    playlists: List<PlaylistEntity>,
    lyricsEntity: LyricsEntity?,
    companionBuddyId: String,
    equippedAccessories: Set<String>,
    showCompanionOnStage: Boolean,
    coins: Int,
    companionSnapshot: CompanionUiSnapshot = CompanionUiSnapshot(),
    onSelectSkin: (String) -> Unit,
    onSelectSeekbarStyle: (String) -> Unit = {},
    onSetStageMode: (String) -> Unit = {},
    onScrubbingChanged: (Boolean) -> Unit = {},
    onCycleMood: () -> Unit,
    onCycleVisualizerMode: () -> Unit,
    onSetVisualizerMode: (String) -> Unit,
    onUpdateVisualizer: ((VisualizerConfig) -> VisualizerConfig) -> Unit,
    onUnlockGeometry: (String, Int, String) -> Unit,
    onSaveVisualizerFavorite: (String) -> Unit,
    onRandomizeVisualizer: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onSkipDelta: (Int) -> Unit,
    onCycleRepeat: () -> Unit,
    onCycleShuffle: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit,
    onToggleDislike: (String) -> Unit = {},
    onDeleteTrack: (TrackEntity) -> Unit = {},
    onEditTags: (TrackEntity) -> Unit = {},
    onAddTrackToPlaylist: (String, String) -> Unit = { _, _ -> },
    onSetAbLoop: (Long?, Long?) -> Unit,
    onAddBookmark: (String, Long, String) -> Unit,
    onExportWavTrim: (Long, Long) -> Unit,
    onSelectTrack: (TrackEntity) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onSaveQueueAsPlaylist: (String) -> Unit,
    onNudgeLyricsOffset: (String, Long) -> Unit,
    onSaveLyrics: (String, String, Long) -> Unit,
    onExportLrc: (String) -> Unit,
    onExportLyricCard: (List<String>) -> Unit,
    onPetCompanion: () -> Unit,
    onCollapse: () -> Unit = {},
    onOpenLibrary: () -> Unit,
    onOpenQuickJump: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTimer: () -> Unit,
    lyricsFetchStatus: LyricsFetchStatus = LyricsFetchStatus(),
    onSelectLyricsProviderAndFetch: (LyricsProvider, String?, String?) -> Unit = { _, _, _ -> },
    initialMode: String = "DECK",
    pronunciationLrc: String = "",
    onTogglePronunciation: (Boolean) -> Unit = {},
    onGeneratePronunciation: () -> Unit = {},
    onDownloadCurrentTrack: (Boolean) -> Unit = {},
    onDownloadVideoById: (String) -> Unit = {},
    onTranslateLyrics: (String) -> Unit = {},
    onKaraokeChange: (Float) -> Unit = {},
    onOpenFullDsp: () -> Unit = {},
    onStartTrackRadio: (TrackEntity) -> Unit = {},
    onUpdateLyricsStyle: (String) -> Unit = {},
    onPitchChange: (Float) -> Unit = {},
    onReverbChange: (String, Float) -> Unit = { _, _ -> },
    onApplyEffectsPreset: (String) -> Unit = {},
    onSetLyricsOffsetMs: (String, Long) -> Unit = { _, _ -> },
    onSetSleepTimerMinutes: (Int) -> Unit = {},
    sleepTimerRemainingSec: Int = 0,
    onOpenCreativeStudio: () -> Unit = {},
    onTriggerSlapStamp: (String, Color) -> Unit = { _, _ -> },
    onEnrichTrackCredits: (TrackEntity) -> Unit = {},
    isDarkTheme: Boolean = false,
    onToggleDarkMode: (() -> Unit)? = null,
    onShowToast: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val track = playback.currentTrack
    val activeSkin = remember(settings.activeSkinId) {
        NowPlayingSkin.entries.firstOrNull { it.id == settings.activeSkinId } ?: NowPlayingSkin.POWERAMP_PRO
    }
    val activeSeekbar = remember(settings.seekbarStyleId) {
        SeekbarStyle.entries.firstOrNull { it.id == settings.seekbarStyleId } ?: SeekbarStyle.POWERAMP_WAVE
    }
    val dislikedIds = remember(settings.dislikedTrackIdsJson) {
        runCatching { Json.decodeFromString<List<String>>(settings.dislikedTrackIdsJson).toSet() }.getOrDefault(emptySet())
    }
    val isDisliked = track != null && dislikedIds.contains(track.id)

    var mode by remember(initialMode, track?.id) { mutableStateOf(initialMode) } // DECK, LYRICS, VIDEO, QUEUE, EQ, INFO
    var showTranslation by remember { mutableStateOf(settings.lyricsShowTranslation) }
    var showPronunciation by remember(settings.lyricsShowPronunciation) { mutableStateOf(settings.lyricsShowPronunciation) }
    var beatBorderPulseEnabled by remember { mutableStateOf(true) }
    var showQueueDialog by remember { mutableStateOf(false) }
    var showTrimmerDialog by remember { mutableStateOf(false) }
    var showBookmarkDialog by remember { mutableStateOf(false) }
    var showVisTunerSheet by remember { mutableStateOf(false) }
    var showSkinPickerSheet by remember { mutableStateOf(false) }
    var showStageGridSheet by remember { mutableStateOf(false) }
    var showTrackMenuSheet by remember { mutableStateOf(false) }
    var showInfoTagsDialog by remember { mutableStateOf(false) }
    var showAddPlaylistDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var sparkleBurstKey by remember { mutableIntStateOf(0) }
    var artSwipeX by remember { mutableFloatStateOf(0f) }
    var swipeDownY by remember { mutableFloatStateOf(0f) }
    var coverZoomMode by remember { mutableIntStateOf(0) }
    var pinchAccum by remember { mutableFloatStateOf(1f) }
    var selectedArtBoardIdx by remember { mutableIntStateOf(0) }
    var selectedCanvasVisIdx by remember { mutableIntStateOf(0) }

    val parsedLyrics = remember(lyricsEntity?.lrcText, lyricsEntity?.translationText) {
        LrcParser.parse(lyricsEntity?.lrcText.orEmpty(), lyricsEntity?.translationText.orEmpty())
    }
    val parsedPronunciation = remember(pronunciationLrc) {
        LrcParser.parse(pronunciationLrc, "")
    }
    val offsetMs = lyricsEntity?.offsetMs ?: 0L
    val activeLyricIdx = remember(parsedLyrics, playback.positionMs, offsetMs) {
        LrcParser.activeLineIndex(parsedLyrics, playback.positionMs, offsetMs)
    }
    val activeLyricLine = parsedLyrics.lines.getOrNull(activeLyricIdx)?.text.orEmpty()
    val pomodoroText = String.format("%02d:%02d", playback.pomodoroRemainingSec / 60, playback.pomodoroRemainingSec % 60)

    val visActive = settings.visualizerMode != "OFF" && settings.visualizerOnPlayer

    BackHandler(enabled = mode != "DECK") {
        mode = "DECK"
    }

    val isBlurredGlassStage = tokens.isIosGlass || (mode == "DECK" && settings.nowPlayingStageMode == "SKIN" && activeSkin == NowPlayingSkin.APPLE_GLASS)
    val stageInk = if (isBlurredGlassStage) Color.White else tokens.palette.ink
    val stageMuted = if (isBlurredGlassStage) Color.White.copy(alpha = 0.78f) else tokens.palette.inkMuted
    val rep = runCatching { RepeatModeState.valueOf(settings.repeatMode) }.getOrDefault(RepeatModeState.ALL)
    val isShuf = settings.shuffleMode != ShuffleModeState.OFF.name
    val ytVideoId = remember(track?.id) {
        track?.id?.takeIf { it.startsWith("yt_") }?.removePrefix("yt_")
    }

    val isFullScreenPanel = mode == "LYRICS" || mode == "EQ" || mode == "INFO"

    // Full Apple Music Deck when iOS Liquid Glass is active in DECK mode
    if (isBlurredGlassStage && mode == "DECK" && settings.nowPlayingStageMode == "SKIN" && activeSkin == NowPlayingSkin.APPLE_GLASS) {
        AppleMusicFullScreenDeck(
            track = track,
            isPlaying = playback.isPlaying,
            positionMs = playback.positionMs,
            durationMs = playback.durationMs,
            volume = playback.volume,
            activeLyricLine = activeLyricLine,
            onTogglePlay = onTogglePlay,
            onNext = onNext,
            onPrev = onPrev,
            onSeekMs = onSeekMs,
            onVolumeChange = onVolumeChange,
            onToggleFavorite = { track?.let(onToggleFavorite) },
            onOpenLyrics = {
                mode = "LYRICS"
                if (parsedLyrics.lines.isEmpty() && track != null) {
                    onSelectLyricsProviderAndFetch(LyricsProvider.AUTO, track.title, track.artist)
                }
            },
            onOpenQueue = { mode = "QUEUE" },
            onOpenTrackMenu = { showTrackMenuSheet = true },
            onOpenSkinPicker = { showStageGridSheet = true },
            onCollapse = onCollapse,
            onSwitchToStage = { onSetStageMode(it) }
        )
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (isBlurredGlassStage) Color(0xFF0E0D15) else tokens.palette.bg)
                .liquidGlassVisualizer(
                    telemetry = telemetry,
                    isPlaying = playback.isPlaying,
                    enabled = visActive && mode == "DECK" && settings.nowPlayingStageMode != "VISUALIZER",
                    intensity = if (settings.visualizerMode == "FULL_BLEED") 0.86f else 0.42f,
                    reducedMotion = settings.reducedMotion
                )
        ) {
            if (!isBlurredGlassStage) {
                OrngBackdrop(modifier = Modifier.fillMaxSize()) {}
            }

            if (isBlurredGlassStage && !track?.artUri.isNullOrBlank()) {
                AsyncImage(
                    model = track?.artUri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(54.dp)
                        .alpha(0.58f)
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xAA0C0B14),
                                    Color(0x880C0B14),
                                    Color(0xE80C0B14)
                                )
                            )
                        )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. TOP BAR: Only Back/Collapse button + Header (Hidden completely in LYRICS mode!)
                if (mode != "LYRICS") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragStart = { swipeDownY = 0f },
                                    onVerticalDrag = { _, drag -> swipeDownY += drag },
                                    onDragEnd = {
                                        if (swipeDownY > 72f) onCollapse()
                                        swipeDownY = 0f
                                    }
                                )
                            },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(if (isBlurredGlassStage) 22.dp else 12.dp))
                                .background(if (isBlurredGlassStage) Color.White.copy(alpha = 0.14f) else tokens.palette.surface)
                                .border(
                                    if (isBlurredGlassStage) 1.dp else 2.dp,
                                    if (isBlurredGlassStage) Color.White.copy(alpha = 0.28f) else tokens.palette.ink,
                                    RoundedCornerShape(if (isBlurredGlassStage) 22.dp else 12.dp)
                                )
                                .testTag("np_collapse_button")
                                .bouncyClick { onCollapse() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Collapse player", tint = stageInk)
                        }

                        Text(
                            text = when (mode) {
                                "VIDEO" -> "MUSIC VIDEO"
                                "QUEUE" -> "UP NEXT"
                                "EQ" -> "EFFECTS"
                                "INFO" -> "TRACK SPEC"
                                else -> "NOW PLAYING"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.1.sp
                            ),
                            color = stageInk
                        )

                        Spacer(Modifier.size(44.dp))
                    }
                }

                // 1B. STAGE STYLE SELECTOR PILL (Only in DECK mode)
                if (mode == "DECK") {
                    val activeStageLabel = when (settings.nowPlayingStageMode) {
                        "COVER" -> "BRUTAL COVER"
                        "ZINE_POSTER" -> "ZINE POSTER COLLAGE"
                        "DOT_MATRIX_SCOPE" -> "DOT-MATRIX SCOPE"
                        "CARTOON" -> "NEO-BRUTAL ART STUDIO"
                        "VISUALIZER" -> "CANVAS VISUALIZER"
                        "RETRO_D3" -> "RETRO D3 VISUALIZER"
                        "RETRO_RADIO" -> "RETRO FM RADIO"
                        "REEL_TO_REEL" -> "REEL-TO-REEL DECK"
                        "BOOMBOX" -> "80S BOOMBOX"
                        "DRUM_MACHINE" -> "MPC DRUM PAD"
                        "CRT_TV" -> "CRT MONITOR"
                        else -> activeSkin.label.uppercase()
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.padding(end = if (isBlurredGlassStage) 0.dp else 3.dp, bottom = if (isBlurredGlassStage) 0.dp else 3.dp)) {
                            if (!isBlurredGlassStage) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .offset(x = 3.dp, y = 3.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(tokens.palette.ink)
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(if (isBlurredGlassStage) 999.dp else 12.dp))
                                    .background(if (isBlurredGlassStage) Color.White.copy(alpha = 0.16f) else tokens.palette.cardHighlight)
                                    .border(
                                        if (isBlurredGlassStage) 1.dp else 2.2.dp,
                                        if (isBlurredGlassStage) Color.White.copy(alpha = 0.34f) else tokens.palette.ink,
                                        RoundedCornerShape(if (isBlurredGlassStage) 999.dp else 12.dp)
                                    )
                                    .bouncyClick { showStageGridSheet = true }
                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                                    .testTag("np_stage_grid_btn"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                val pillInk = if (isBlurredGlassStage) Color.White else AlbumArtPastelExtractor.ensureReadableInk(tokens.palette.ink, tokens.palette.cardHighlight)
                                Icon(Icons.Rounded.GridView, contentDescription = "Choose stage style", tint = pillInk, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "STAGE: $activeStageLabel",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 10.5.sp
                                    ),
                                    color = pillInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = pillInk, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                // 2. FLEXIBLE MAIN STAGE
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    when (mode) {
                        "VIDEO" -> {
                            if (track != null) {
                                AdFreeYouTubeVideoStage(
                                    videoId = ytVideoId,
                                    trackTitle = track.title,
                                    trackArtist = track.artist,
                                    onCloseVideo = { mode = "DECK" },
                                    onDownloadVideo = onDownloadVideoById,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        "LYRICS" -> {
                            // FULL-SCREEN LYRICS: Compact Now Playing banner on top + Full-Screen Lyrics (zero extra buttons!)
                            val lyricsListState = rememberLazyListState()
                            LaunchedEffect(activeLyricIdx) {
                                if (activeLyricIdx >= 0 && activeLyricIdx < parsedLyrics.lines.size) {
                                    runCatching {
                                        lyricsListState.animateScrollToItem((activeLyricIdx - 1).coerceAtLeast(0))
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Compact Now Playing Banner on Top (Tap to Play/Pause, Long-Press for Track Options)
                                Box(modifier = Modifier.fillMaxWidth().padding(end = if (isBlurredGlassStage) 0.dp else 3.dp, bottom = if (isBlurredGlassStage) 0.dp else 3.dp)) {
                                    if (!isBlurredGlassStage) {
                                        Box(
                                            modifier = Modifier
                                                .matchParentSize()
                                                .offset(x = 3.dp, y = 3.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(tokens.palette.ink)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(if (isBlurredGlassStage) 18.dp else 14.dp))
                                            .background(if (isBlurredGlassStage) Color.White.copy(alpha = 0.14f) else tokens.palette.surface)
                                            .border(
                                                if (isBlurredGlassStage) 1.dp else 2.2.dp,
                                                if (isBlurredGlassStage) Color.White.copy(alpha = 0.25f) else tokens.palette.ink,
                                                RoundedCornerShape(if (isBlurredGlassStage) 18.dp else 14.dp)
                                            )
                                            .combinedClickable(
                                                onClick = { onTogglePlay() },
                                                onLongClick = { showTrackMenuSheet = true }
                                            )
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        GenerativeAlbumCover(track = track, size = 44.dp, cornerRadius = 9.dp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = track?.title ?: "No Track Loaded",
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFamily = tokens.displayFont,
                                                    fontWeight = FontWeight.Black
                                                ),
                                                color = stageInk,
                                                maxLines = 1,
                                                modifier = Modifier.basicMarquee()
                                            )
                                            Text(
                                                text = track?.artist ?: "Tap Library",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = stageMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(
                                            imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = "Play or Pause",
                                            tint = stageInk,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }

                                // Full-Screen Synced Lyrics Area
                                if (parsedLyrics.lines.isEmpty()) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        OrngCard(containerColor = if (isBlurredGlassStage) Color.White.copy(alpha = 0.12f) else Color(0xFFFFD84D)) {
                                            Column(
                                                modifier = Modifier.fillMaxWidth().padding(20.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(
                                                    text = if (lyricsFetchStatus.isLoading) lyricsFetchStatus.message else "NO LYRICS LOADED",
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontFamily = tokens.displayFont,
                                                        fontWeight = FontWeight.Black
                                                    ),
                                                    color = if (isBlurredGlassStage) Color.White else Color(0xFF111111),
                                                    textAlign = TextAlign.Center
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(if (isBlurredGlassStage) Color.White.copy(alpha = 0.22f) else Color(0xFF111111))
                                                        .bouncyClick { onSelectLyricsProviderAndFetch(LyricsProvider.AUTO, track?.title, track?.artist) }
                                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                                ) {
                                                    Text(
                                                        "FETCH LYRICS",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                                        color = if (isBlurredGlassStage) Color.White else Color(0xFFCCFF00)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                } else if (isBlurredGlassStage) {
                                    // APPLE MUSIC STYLE FULL-SCREEN LYRICS (for iOS Liquid Glass theme)
                                    LazyColumn(
                                        state = lyricsListState,
                                        modifier = Modifier.fillMaxSize(),
                                        contentPadding = PaddingValues(vertical = 24.dp, horizontal = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(20.dp)
                                    ) {
                                        itemsIndexed(parsedLyrics.lines) { idx, line ->
                                            val isCurrent = idx == activeLyricIdx
                                            val pronLine = parsedPronunciation.lines.getOrNull(idx)?.text
                                                ?: parsedPronunciation.lines.firstOrNull { abs(it.timestampMs - line.timestampMs) < 900L }?.text
                                                ?: ""
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable { if (parsedLyrics.isSynced) onSeekMs(line.timestampMs) }
                                                    .padding(vertical = 4.dp, horizontal = 4.dp)
                                                    .graphicsLayer {
                                                        val sc = if (isCurrent) 1.03f else 0.96f
                                                        scaleX = sc
                                                        scaleY = sc
                                                        alpha = if (isCurrent) 1f else 0.42f
                                                    },
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = line.text,
                                                    style = MaterialTheme.typography.headlineSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = if (isCurrent) 27.sp else 23.sp,
                                                        lineHeight = if (isCurrent) 33.sp else 28.sp
                                                    ),
                                                    color = Color.White
                                                )
                                                if (showPronunciation && pronLine.isNotBlank() && !pronLine.equals(line.text, ignoreCase = true)) {
                                                    Text(
                                                        text = pronLine,
                                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                                        color = Color.White.copy(alpha = 0.78f)
                                                    )
                                                }
                                                if (showTranslation && line.translation.isNotBlank()) {
                                                    Text(
                                                        text = line.translation,
                                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                        color = Color.White.copy(alpha = 0.85f)
                                                    )
                                                }
                                            }
                                        }
                                        item { Spacer(Modifier.height(48.dp)) }
                                    }
                                } else {
                                    // NEO-BRUTALIST FULL-SCREEN SYNCED LYRICS CARDS
                                    LazyColumn(
                                        state = lyricsListState,
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        itemsIndexed(parsedLyrics.lines) { idx, line ->
                                            val isCurrent = idx == activeLyricIdx
                                            val pronLine = parsedPronunciation.lines.getOrNull(idx)?.text
                                                ?: parsedPronunciation.lines.firstOrNull { abs(it.timestampMs - line.timestampMs) < 900L }?.text
                                                ?: ""
                                            val cardBg = if (isCurrent) Color(0xFFCCFF00) else tokens.palette.surface
                                            val primaryInk = if (isCurrent) Color(0xFF111111) else tokens.palette.ink
                                            val shadowDp = if (isCurrent) 4.dp else 2.dp

                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(end = shadowDp, bottom = shadowDp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .matchParentSize()
                                                        .offset(x = shadowDp, y = shadowDp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(tokens.palette.ink)
                                                )
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(cardBg)
                                                        .border(
                                                            width = if (isCurrent) 2.8.dp else 2.dp,
                                                            color = tokens.palette.ink,
                                                            shape = RoundedCornerShape(14.dp)
                                                        )
                                                        .bouncyClick {
                                                            if (parsedLyrics.isSynced) onSeekMs(line.timestampMs)
                                                        }
                                                        .padding(horizontal = 14.dp, vertical = if (isCurrent) 14.dp else 10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Text(
                                                        text = line.text,
                                                        style = MaterialTheme.typography.titleLarge.copy(
                                                            fontFamily = tokens.displayFont,
                                                            fontWeight = if (isCurrent) FontWeight.Black else FontWeight.Bold,
                                                            fontSize = if (isCurrent) (settings.lyricsFontSizeSp + 3f).sp else (settings.lyricsFontSizeSp - 1f).coerceAtLeast(15f).sp,
                                                            lineHeight = (settings.lyricsFontSizeSp + 7f).sp
                                                        ),
                                                        color = primaryInk
                                                    )
                                                    if (showPronunciation && pronLine.isNotBlank() && !pronLine.equals(line.text, ignoreCase = true)) {
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(7.dp))
                                                                .background(Color(0xFFC7B8FF))
                                                                .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(7.dp))
                                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                                        ) {
                                                            Text(
                                                                text = pronLine,
                                                                style = MaterialTheme.typography.labelMedium.copy(
                                                                    fontFamily = tokens.monoFont,
                                                                    fontWeight = FontWeight.Black
                                                                ),
                                                                color = Color(0xFF111111)
                                                            )
                                                        }
                                                    }
                                                    if (showTranslation && line.translation.isNotBlank()) {
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(7.dp))
                                                                .background(if (isCurrent) Color(0xFFFFD84D) else tokens.palette.surface2)
                                                                .border(1.5.dp, tokens.palette.ink, RoundedCornerShape(7.dp))
                                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                                        ) {
                                                            Text(
                                                                text = line.translation,
                                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                                color = if (isCurrent) Color(0xFF111111) else tokens.palette.ink
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        item { Spacer(Modifier.height(36.dp)) }
                                    }
                                }
                            }
                        }

                        "QUEUE" -> {
                            OrngCard(containerColor = tokens.palette.surface, modifier = Modifier.fillMaxSize()) {
                                Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "PLAYING QUEUE (${playback.queue.size})",
                                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                            color = tokens.palette.ink
                                        )
                                        OutlinedButton(onClick = { showQueueDialog = true }) { Text("Manage") }
                                    }
                                    LazyColumn(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        itemsIndexed(playback.queue) { _, qTrack ->
                                            val isCur = qTrack.id == track?.id
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(if (isCur) Color(0xFFCCFF00) else tokens.palette.surface2)
                                                    .border(1.8.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                                                    .clickable { onSelectTrack(qTrack) }
                                                    .padding(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                GenerativeAlbumCover(track = qTrack, size = 40.dp, cornerRadius = 8.dp)
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        qTrack.title,
                                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                                        color = if (isCur) Color(0xFF111111) else tokens.palette.ink,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        qTrack.artist,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isCur) Color(0xFF222222) else tokens.palette.inkMuted,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Text(
                                                    formatDurationMs(qTrack.durationMs),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                                    color = if (isCur) Color(0xFF111111) else tokens.palette.inkMuted
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        "EQ" -> {
                            // FULL-SCREEN SYNTH EFFECTS RACK
                            val isOriginalPreset = abs(settings.playbackSpeed - 1.0f) < 0.03f &&
                                abs(settings.pitchShiftSemitones) < 0.2f &&
                                settings.reverbWet < 0.04f
                            val isSlowedPreset = settings.playbackSpeed < 0.90f && settings.reverbWet > 0.20f
                            val isSpedUpPreset = settings.playbackSpeed > 1.15f && settings.pitchShiftSemitones > 1.0f
                            val delaySec = (offsetMs / 1000f).coerceIn(-5f, 5f)

                            OrngCard(containerColor = tokens.palette.surface, modifier = Modifier.fillMaxSize()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .brutalElasticOverscroll()
                                        .verticalScroll(rememberScrollState())
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "SYNTH EFFECTS RACK",
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontFamily = tokens.displayFont,
                                                    fontWeight = FontWeight.Black
                                                ),
                                                color = tokens.palette.ink
                                            )
                                            Text(
                                                text = "DRAG KNOBS VERTICALLY · TAP TO RESET",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 9.sp
                                                ),
                                                color = tokens.palette.inkMuted
                                            )
                                        }
                                        NeoBrutalOptionPill(
                                            label = "10-Band EQ",
                                            trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                                            selected = true,
                                            selectedColor = tokens.palette.cardHighlight,
                                            onClick = {
                                                onCollapse()
                                                onOpenFullDsp()
                                            }
                                        )
                                    }

                                    AnalogVuNeedleMeter(
                                        leftLevel = if (playback.isPlaying) telemetry.leftVu else 0f,
                                        rightLevel = if (playback.isPlaying) telemetry.rightVu else 0f,
                                        isClipping = playback.isPlaying && telemetry.isClipping,
                                        isPlaying = playback.isPlaying
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        BrutalFlipToggleSwitch(
                                            label = "ORIGINAL",
                                            checked = isOriginalPreset,
                                            onCheckedChange = { onApplyEffectsPreset("ORIGINAL") },
                                            ledColor = Color(0xFFCCFF00)
                                        )
                                        BrutalFlipToggleSwitch(
                                            label = "SLOW+REV",
                                            checked = isSlowedPreset,
                                            onCheckedChange = {
                                                onApplyEffectsPreset(if (it) "SLOWED_REVERB" else "ORIGINAL")
                                            },
                                            ledColor = Color(0xFFC7B8FF)
                                        )
                                        BrutalFlipToggleSwitch(
                                            label = "SPED UP",
                                            checked = isSpedUpPreset,
                                            onCheckedChange = {
                                                onApplyEffectsPreset(if (it) "SPED_UP" else "ORIGINAL")
                                            },
                                            ledColor = Color(0xFFFF9DE2)
                                        )
                                        BrutalFlipToggleSwitch(
                                            label = "BEAT GLOW",
                                            checked = beatBorderPulseEnabled,
                                            onCheckedChange = { beatBorderPulseEnabled = it },
                                            ledColor = Color(0xFFFFD84D)
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        BrutalRotaryKnob(
                                            label = "SPEED",
                                            valueText = String.format(Locale.US, "%.2fx", settings.playbackSpeed),
                                            value = settings.playbackSpeed.coerceIn(0.5f, 2.0f),
                                            valueRange = 0.5f..2.0f,
                                            onValueChange = onSpeedChange,
                                            onReset = { onSpeedChange(1.0f) },
                                            accentColor = Color(0xFFCCFF00)
                                        )
                                        BrutalRotaryKnob(
                                            label = "PITCH",
                                            valueText = String.format(Locale.US, "%+.1fst", settings.pitchShiftSemitones),
                                            value = settings.pitchShiftSemitones.coerceIn(-12f, 12f),
                                            valueRange = -12f..12f,
                                            onValueChange = onPitchChange,
                                            onReset = { onPitchChange(0f) },
                                            accentColor = Color(0xFFC7B8FF)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        BrutalRotaryKnob(
                                            label = "REVERB",
                                            valueText = "${(settings.reverbWet * 100).toInt()}%",
                                            value = settings.reverbWet.coerceIn(0f, 1f),
                                            valueRange = 0f..1f,
                                            onValueChange = { wet ->
                                                val preset = if (wet <= 0.02f) "NONE" else if (wet < 0.45f) "SMALL_ROOM" else "LARGE_HALL"
                                                onReverbChange(preset, wet)
                                            },
                                            onReset = { onReverbChange("NONE", 0f) },
                                            accentColor = Color(0xFFFFD84D)
                                        )
                                        BrutalRotaryKnob(
                                            label = "LRC DELAY",
                                            valueText = String.format(Locale.US, "%+.1fs", delaySec),
                                            value = delaySec,
                                            valueRange = -5f..5f,
                                            onValueChange = { sec ->
                                                track?.let { trk -> onSetLyricsOffsetMs(trk.id, (sec * 1000f).toLong()) }
                                            },
                                            onReset = {
                                                track?.let { trk -> onSetLyricsOffsetMs(trk.id, 0L) }
                                            },
                                            accentColor = Color(0xFFFF9DE2)
                                        )
                                    }

                                    BrutalMillimeterFader(
                                        label = "KARAOKE VOCAL FADER",
                                        valueText = "${(settings.karaokeStrength * 100).toInt()}%",
                                        value = settings.karaokeStrength.coerceIn(0f, 1f),
                                        valueRange = 0f..1f,
                                        onValueChange = onKaraokeChange,
                                        accentColor = Color(0xFFFF9DE2)
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "SLEEP TIMER",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = tokens.displayFont,
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = tokens.palette.ink
                                        )
                                        if (sleepTimerRemainingSec > 0) {
                                            OrngPillBadge(
                                                text = String.format(Locale.US, "%02d:%02d", sleepTimerRemainingSec / 60, sleepTimerRemainingSec % 60),
                                                bgColor = Color(0xFFCCFF00),
                                                contentColor = Color(0xFF111111),
                                                useMono = true
                                            )
                                        }
                                    }
                                    @OptIn(ExperimentalLayoutApi::class)
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf(0 to "Off", 5 to "5 min", 15 to "15 min", 30 to "30 min", 45 to "45 min", 60 to "60 min").forEach { (mins, lbl) ->
                                            val isActiveTimer = (mins == 0 && sleepTimerRemainingSec <= 0) ||
                                                (mins > 0 && sleepTimerRemainingSec > 0 && abs(sleepTimerRemainingSec - mins * 60) < 65)
                                            NeoBrutalOptionPill(
                                                label = lbl,
                                                selected = isActiveTimer,
                                                selectedColor = tokens.palette.cardHighlight,
                                                onClick = { onSetSleepTimerMinutes(mins) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        "INFO" -> {
                            // FULL-SCREEN TRACK SPEC & CREDITS
                            var artistBio by remember(track?.artist) { mutableStateOf<ArtistBioInfo?>(null) }
                            LaunchedEffect(track?.artist) {
                                artistBio = track?.artist?.let { BounzeOnlineService.fetchArtistBio(it) }
                            }
                            OrngCard(containerColor = tokens.palette.surface, modifier = Modifier.fillMaxSize()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .brutalElasticOverscroll()
                                        .verticalScroll(rememberScrollState())
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(74.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
                                        ) {
                                            GenerativeAlbumCover(track = track, size = 74.dp, cornerRadius = 12.dp)
                                        }
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                track?.title ?: "No Track Loaded",
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontFamily = tokens.displayFont,
                                                    fontWeight = FontWeight.Black
                                                ),
                                                color = tokens.palette.ink,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                track?.artist?.ifBlank { "Unknown Artist" } ?: "—",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                color = tokens.palette.accent,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                track?.album?.ifBlank { "Single" } ?: "",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = tokens.palette.inkMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    if (track != null) {
                                        val khz = String.format(Locale.US, "%.1f kHz", track.sampleRateHz / 1000f)
                                        @OptIn(ExperimentalLayoutApi::class)
                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            OrngPillBadge(text = track.codec.uppercase(), bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF111111), useMono = true)
                                            OrngPillBadge(text = "${track.bitDepth}-BIT", bgColor = Color(0xFFFFD84D), contentColor = Color(0xFF111111), useMono = true)
                                            OrngPillBadge(text = khz, bgColor = Color(0xFF7CD4FF), contentColor = Color(0xFF111111), useMono = true)
                                            OrngPillBadge(text = "${track.bitrateKbps} KBPS", bgColor = Color(0xFFC7B8FF), contentColor = Color(0xFF111111), useMono = true)
                                            OrngPillBadge(text = "${track.bpm} BPM", bgColor = Color(0xFFFF9DE2), contentColor = Color(0xFF111111), useMono = true)
                                        }

                                        val creditRows = listOf(
                                            "Title" to track.title,
                                            "Artist" to track.artist,
                                            "Album" to track.album,
                                            "Album Artist" to track.albumArtist.ifBlank { track.artist },
                                            "Composer" to track.composer.ifBlank { "Not tagged — tap Fetch Credits" },
                                            "Producer" to track.producer.ifBlank { "Not tagged — tap Fetch Credits" },
                                            "Distributor / Label" to track.distributor.ifBlank { "Not tagged — tap Fetch Credits" },
                                            "ISRC" to track.isrc.ifBlank { "—" },
                                            "Genre" to track.genre.ifBlank { "—" },
                                            "Year" to if (track.year > 0) track.year.toString() else "—",
                                            "Track / Disc" to "Track #${track.trackNumber} · Disc ${track.discNumber.ifBlank { "1" }}",
                                            "Duration" to formatDurationMs(track.durationMs),
                                            "Copyright" to track.copyright.ifBlank { "—" },
                                            "Liner Notes" to track.linerNotes.ifBlank { "—" }
                                        )
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(tokens.palette.surface2)
                                                .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
                                                .padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                "CREDITS & RELEASE METADATA",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Black,
                                                    letterSpacing = 0.8.sp
                                                ),
                                                color = tokens.palette.ink
                                            )
                                            creditRows.forEachIndexed { idx, (label, value) ->
                                                if (idx > 0) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(1.dp)
                                                            .background(tokens.palette.ink.copy(alpha = 0.14f))
                                                    )
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.Top
                                                ) {
                                                    Text(
                                                        text = label.uppercase(),
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontFamily = tokens.monoFont,
                                                            fontWeight = FontWeight.Black,
                                                            fontSize = 10.sp
                                                        ),
                                                        color = tokens.palette.inkMuted,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        modifier = Modifier.width(126.dp)
                                                    )
                                                    Text(
                                                        text = value,
                                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                        color = tokens.palette.ink,
                                                        textAlign = TextAlign.End,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                        }

                                        artistBio?.let { bio ->
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(tokens.palette.cardHighlight.copy(alpha = 0.35f))
                                                    .border(2.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
                                                    .padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    "ABOUT ${bio.name.uppercase()}",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = tokens.monoFont,
                                                        fontWeight = FontWeight.Black
                                                    ),
                                                    color = tokens.palette.ink
                                                )
                                                if (bio.tagline.isNotBlank()) {
                                                    Text(
                                                        bio.tagline,
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                        color = tokens.palette.accent
                                                    )
                                                }
                                                Text(
                                                    bio.summary,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = tokens.palette.ink,
                                                    maxLines = 5,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        BrutalMechanicalButton(
                                            onClick = { onEnrichTrackCredits(track) },
                                            containerColor = Color(0xFFCCFF00),
                                            modifier = Modifier.fillMaxWidth(),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                                                Text(
                                                    "FETCH CREDITS ONLINE",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = tokens.monoFont,
                                                        fontWeight = FontWeight.Black
                                                    ),
                                                    color = Color(0xFF111111),
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }

                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            BrutalMechanicalButton(
                                                onClick = { onEditTags(track) },
                                                containerColor = Color(0xFFFFD84D),
                                                modifier = Modifier.weight(1f),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                                            ) {
                                                Text(
                                                    "EDIT TAGS",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = tokens.monoFont,
                                                        fontWeight = FontWeight.Black
                                                    ),
                                                    color = Color(0xFF111111),
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                            BrutalMechanicalButton(
                                                onClick = { showTrimmerDialog = true },
                                                containerColor = tokens.palette.surface2,
                                                modifier = Modifier.weight(1f),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                                            ) {
                                                Text(
                                                    "TRIM WAV",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = tokens.monoFont,
                                                        fontWeight = FontWeight.Black
                                                    ),
                                                    color = tokens.palette.ink,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            // DECK STAGE (Cover / Visualizers / Neo-Brutal Art Studio / Hardware Stages / Skins)
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(track?.id) {
                                        detectHorizontalDragGestures(
                                            onDragStart = { artSwipeX = 0f },
                                            onHorizontalDrag = { _, drag -> artSwipeX += drag },
                                            onDragEnd = {
                                                if (artSwipeX < -85f) onNext()
                                                else if (artSwipeX > 85f) onPrev()
                                                artSwipeX = 0f
                                            }
                                        )
                                    }
                                    .pointerInput(mode) {
                                        detectVerticalDragGestures(
                                            onDragStart = { swipeDownY = 0f },
                                            onVerticalDrag = { _, drag -> swipeDownY += drag },
                                            onDragEnd = {
                                                if (swipeDownY > 110f) onCollapse()
                                                swipeDownY = 0f
                                            }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                when {
                                    track == null -> {
                                        OrngCard(containerColor = Color(0xFFFFD84D), onClick = onOpenLibrary) {
                                            Column(
                                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Text(
                                                    "BOUNZE STAGE READY",
                                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                                    color = Color(0xFF111111)
                                                )
                                                Text(
                                                    "Play local Hi-Res files or stream from YouTube Music.",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = Color(0xFF222222),
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }

                                    settings.nowPlayingStageMode == "VISUALIZER" -> {
                                        NeoBrutalCanvasVisualizerStage(
                                            selectedStyleIdx = selectedCanvasVisIdx,
                                            onSelectStyle = { selectedCanvasVisIdx = it },
                                            telemetry = telemetry,
                                            isPlaying = playback.isPlaying,
                                            bpm = track.bpm.coerceIn(60, 200),
                                            trackTitle = track.title,
                                            onOpenTuner = { showVisTunerSheet = true },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    settings.nowPlayingStageMode == "CARTOON" -> {
                                        NeoBrutalArtStudioStage(
                                            selectedBoardIdx = selectedArtBoardIdx,
                                            onSelectBoard = { selectedArtBoardIdx = it },
                                            telemetry = telemetry,
                                            isPlaying = playback.isPlaying,
                                            bpm = track.bpm.coerceIn(60, 200),
                                            trackTitle = track.title,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    settings.nowPlayingStageMode == "RETRO_RADIO" -> {
                                        RetroRadioBrutalStage(
                                            track = track,
                                            telemetry = telemetry,
                                            isPlaying = playback.isPlaying,
                                            bpm = track.bpm.coerceIn(60, 200),
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    settings.nowPlayingStageMode == "REEL_TO_REEL" -> {
                                        ReelToReelBrutalStage(
                                            track = track,
                                            telemetry = telemetry,
                                            isPlaying = playback.isPlaying,
                                            bpm = track.bpm.coerceIn(60, 200),
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    settings.nowPlayingStageMode == "BOOMBOX" -> {
                                        BoomboxBrutalStage(
                                            track = track,
                                            telemetry = telemetry,
                                            isPlaying = playback.isPlaying,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    settings.nowPlayingStageMode == "DRUM_MACHINE" -> {
                                        DrumMachineBrutalStage(
                                            track = track,
                                            telemetry = telemetry,
                                            isPlaying = playback.isPlaying,
                                            bpm = track.bpm.coerceIn(60, 200),
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    settings.nowPlayingStageMode == "CRT_TV" -> {
                                        CrtMonitorBrutalStage(
                                            track = track,
                                            telemetry = telemetry,
                                            isPlaying = playback.isPlaying,
                                            bpm = track.bpm.coerceIn(60, 200),
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    settings.nowPlayingStageMode == "ZINE_POSTER" -> {
                                        ZinePosterStage(
                                            track = track,
                                            telemetry = telemetry,
                                            isPlaying = playback.isPlaying,
                                            beatPulseBorderEnabled = beatBorderPulseEnabled,
                                            onTapOpenLyrics = { mode = "LYRICS" },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    settings.nowPlayingStageMode == "DOT_MATRIX_SCOPE" -> {
                                        DotMatrixOscilloscopeStage(
                                            telemetry = telemetry,
                                            isPlaying = playback.isPlaying,
                                            track = track,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    settings.nowPlayingStageMode == "RETRO_D3" -> {
                                        RetroD3VisualizerStage(
                                            telemetry = telemetry,
                                            isPlaying = playback.isPlaying,
                                            trackTitle = track.title,
                                            bpm = track.bpm,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    settings.nowPlayingStageMode == "SKIN" -> {
                                        NowPlayingSkinDeck(
                                            skin = activeSkin,
                                            track = track,
                                            queue = playback.queue,
                                            isPlaying = playback.isPlaying,
                                            positionMs = playback.positionMs,
                                            durationMs = playback.durationMs,
                                            playbackSpeed = settings.playbackSpeed,
                                            volume = playback.volume,
                                            telemetry = telemetry,
                                            pomodoroText = pomodoroText,
                                            reducedMotion = settings.reducedMotion,
                                            activeLyricLine = activeLyricLine,
                                            onTogglePlay = onTogglePlay,
                                            onNext = onNext,
                                            onPrev = onPrev,
                                            onSeekMs = onSeekMs,
                                            onSpeedChange = onSpeedChange,
                                            onVolumeChange = onVolumeChange,
                                            onSelectTrack = onSelectTrack,
                                            onSwipeDownToLibrary = onCollapse,
                                            companionBuddyId = companionBuddyId,
                                            moodState = companionSnapshot.moodState
                                        )
                                    }

                                    else -> {
                                        BoxWithConstraints(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .pointerInput(Unit) {
                                                    detectTransformGestures { _, _, zoom, _ ->
                                                        pinchAccum *= zoom
                                                        if (pinchAccum > 1.24f) {
                                                            coverZoomMode = (coverZoomMode + 1) % 3
                                                            pinchAccum = 1f
                                                        } else if (pinchAccum < 0.78f) {
                                                            coverZoomMode = (coverZoomMode + 2) % 3
                                                            pinchAccum = 1f
                                                        }
                                                    }
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            val squareSide = (minOf(maxWidth, maxHeight) - 10.dp).coerceAtLeast(180.dp)
                                            val coverScale = when (coverZoomMode) {
                                                1 -> 1.12f
                                                2 -> 1.24f
                                                else -> 1f
                                            }
                                            val zoomLabel = when (coverZoomMode) {
                                                1 -> "ZOOM FILL"
                                                2 -> "CINEMA"
                                                else -> "SQUARE FIT"
                                            }
                                            val coverRadius = if (isBlurredGlassStage) 26.dp else 18.dp
                                            val shadowSize = if (isBlurredGlassStage) 0.dp else 7.dp
                                            val livePulseBorder = if (beatBorderPulseEnabled && playback.isPlaying && !isBlurredGlassStage) {
                                                3.dp + (telemetry.beatPulse.coerceIn(0f, 1f) * 3.5f).dp
                                            } else if (isBlurredGlassStage) 1.2.dp else 3.dp
                                            val livePulseBorderColor = if (beatBorderPulseEnabled && playback.isPlaying && telemetry.beatPulse > 0.55f && !isBlurredGlassStage) {
                                                Color(0xFFCCFF00)
                                            } else if (isBlurredGlassStage) {
                                                Color.White.copy(alpha = 0.35f)
                                            } else {
                                                tokens.palette.ink
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .size(squareSide)
                                                    .padding(end = shadowSize, bottom = shadowSize)
                                            ) {
                                                if (shadowSize > 0.dp) {
                                                    Box(
                                                        modifier = Modifier
                                                            .matchParentSize()
                                                            .offset(x = shadowSize, y = shadowSize)
                                                            .clip(RoundedCornerShape(coverRadius))
                                                            .background(tokens.palette.accent)
                                                            .border(2.6.dp, tokens.palette.ink, RoundedCornerShape(coverRadius))
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .clip(RoundedCornerShape(coverRadius))
                                                        .background(tokens.palette.surface)
                                                        .border(livePulseBorder, livePulseBorderColor, RoundedCornerShape(coverRadius))
                                                        .combinedClickable(
                                                            onClick = {
                                                                if (activeLyricLine.isNotBlank()) mode = "LYRICS"
                                                                else showStageGridSheet = true
                                                            },
                                                            onLongClick = { showTrackMenuSheet = true }
                                                        )
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .graphicsLayer {
                                                                scaleX = coverScale
                                                                scaleY = coverScale
                                                            }
                                                    ) {
                                                        GenerativeAlbumCover(
                                                            track = track,
                                                            size = squareSide,
                                                            cornerRadius = coverRadius,
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                    }
                                                    Row(
                                                        modifier = Modifier
                                                            .align(Alignment.TopStart)
                                                            .fillMaxWidth()
                                                            .padding(10.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .clip(RoundedCornerShape(7.dp))
                                                                    .background(Color(0xFFCCFF00))
                                                                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(7.dp))
                                                                    .bouncyClick { showStageGridSheet = true }
                                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                                            ) {
                                                                Text(
                                                                    text = track.codec.uppercase(),
                                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.sp),
                                                                    color = Color(0xFF111111)
                                                                )
                                                            }
                                                            Box(
                                                                modifier = Modifier
                                                                    .clip(RoundedCornerShape(7.dp))
                                                                    .background(Color(0xFFFF9DE2))
                                                                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(7.dp))
                                                                    .bouncyClick { coverZoomMode = (coverZoomMode + 1) % 3 }
                                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                                                    .testTag("np_cover_zoom_btn")
                                                            ) {
                                                                Text(
                                                                    text = if (coverZoomMode == 0) "${track.bpm} BPM" else zoomLabel,
                                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.sp),
                                                                    color = Color(0xFF111111)
                                                                )
                                                            }
                                                        }
                                                        if (track.id.startsWith("yt_") && !track.codec.contains("OFFLINE", ignoreCase = true)) {
                                                            Row(
                                                                modifier = Modifier
                                                                    .clip(RoundedCornerShape(7.dp))
                                                                    .background(Color(0xFFC7B8FF))
                                                                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(7.dp))
                                                                    .bouncyClick { onDownloadCurrentTrack(false) }
                                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                                                    .testTag("np_download_offline_btn"),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                            ) {
                                                                Icon(Icons.Rounded.Download, contentDescription = "Save Offline", tint = Color(0xFF111111), modifier = Modifier.size(13.dp))
                                                                Text(
                                                                    "OFFLINE",
                                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.sp),
                                                                    color = Color(0xFF111111)
                                                                )
                                                            }
                                                        }
                                                    }

                                                    if (activeLyricLine.isNotBlank()) {
                                                        Box(
                                                            modifier = Modifier
                                                                .align(Alignment.BottomCenter)
                                                                .padding(10.dp)
                                                                .clip(RoundedCornerShape(10.dp))
                                                                .background(Color(0xF0111111))
                                                                .border(2.2.dp, Color(0xFFCCFF00), RoundedCornerShape(10.dp))
                                                                .bouncyClick { mode = "LYRICS" }
                                                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                                        ) {
                                                            Text(
                                                                text = activeLyricLine,
                                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                                                color = Color(0xFFCCFF00),
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. TRACK TITLE PILL CARD (Long-Press opens Track Options! Hidden in full-screen LYRICS, EQ, INFO modes)
                if (!isFullScreenPanel) {
                    Box(modifier = Modifier.fillMaxWidth().padding(end = if (isBlurredGlassStage) 0.dp else 3.dp, bottom = if (isBlurredGlassStage) 0.dp else 3.dp)) {
                        if (!isBlurredGlassStage) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .offset(x = 3.dp, y = 3.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(tokens.palette.ink)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(if (isBlurredGlassStage) 24.dp else 18.dp))
                                .background(if (isBlurredGlassStage) Color.White.copy(alpha = 0.14f) else tokens.palette.surface)
                                .border(
                                    if (isBlurredGlassStage) 1.dp else 2.2.dp,
                                    if (isBlurredGlassStage) Color.White.copy(alpha = 0.28f) else tokens.palette.ink,
                                    RoundedCornerShape(if (isBlurredGlassStage) 24.dp else 18.dp)
                                )
                                .combinedClickable(
                                    onClick = {},
                                    onLongClick = { showTrackMenuSheet = true }
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track?.title ?: "No Track Loaded",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 18.sp
                                    ),
                                    color = stageInk,
                                    maxLines = 1,
                                    modifier = Modifier.basicMarquee()
                                )
                                Text(
                                    text = track?.artist ?: "Hold card for track options",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = stageMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(if (isBlurredGlassStage) 21.dp else 10.dp))
                                    .background(if (isBlurredGlassStage) Color.White.copy(alpha = 0.16f) else tokens.palette.surface2)
                                    .border(if (isBlurredGlassStage) 1.dp else 2.dp, if (isBlurredGlassStage) Color.White.copy(alpha = 0.28f) else tokens.palette.ink, RoundedCornerShape(if (isBlurredGlassStage) 21.dp else 10.dp))
                                    .bouncyClick {
                                        if (track != null) {
                                            onStartTrackRadio(track)
                                            onTriggerSlapStamp("RADIO MIX!", Color(0xFF00E5FF))
                                        } else onShowToast("Play a track to start smart radio")
                                    }
                                    .testTag("np_radio_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Radio, contentDescription = "Start track radio", tint = stageInk, modifier = Modifier.size(19.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(if (isBlurredGlassStage) 21.dp else 10.dp))
                                    .background(if (track?.isFavorite == true) Color(0xFFFF9DE2) else if (isBlurredGlassStage) Color.White.copy(alpha = 0.16f) else tokens.palette.surface2)
                                    .border(if (isBlurredGlassStage) 1.dp else 2.dp, if (isBlurredGlassStage) Color.White.copy(alpha = 0.28f) else tokens.palette.ink, RoundedCornerShape(if (isBlurredGlassStage) 21.dp else 10.dp))
                                    .bouncyClick {
                                        if (track != null) {
                                            sparkleBurstKey++
                                            onToggleFavorite(track)
                                            onTriggerSlapStamp(if (track.isFavorite) "UNLIKED" else "LIKED!", Color(0xFFFF9DE2))
                                        }
                                    }
                                    .testTag("np_thumb_up"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    if (track?.isFavorite == true) Icons.Rounded.Check else Icons.Rounded.Add,
                                    contentDescription = "Favorite or add track",
                                    tint = if (track?.isFavorite == true) Color(0xFF111111) else stageInk,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // 3B. SMOOTH INFINITE HI-RES SPEC MARQUEE (Never clips or stutters)
                if (track != null && mode == "DECK") {
                    val khzText = if (track.sampleRateHz % 1000 == 0) {
                        "${track.sampleRateHz / 1000}KHZ"
                    } else {
                        String.format(Locale.US, "%.1fKHZ", track.sampleRateHz / 1000f)
                    }
                    val specLine = listOfNotNull(
                        track.codec.uppercase().takeIf { it.isNotBlank() },
                        "${track.bitDepth}-BIT",
                        khzText,
                        "${track.bitrateKbps} KBPS",
                        "${track.bpm} BPM",
                        if (track.id.startsWith("yt_")) "YOUTUBE AUDIO" else "LOCAL MASTER"
                    ).joinToString("   •   ") + "   •   "
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isBlurredGlassStage) Color.White.copy(alpha = 0.14f) else Color(0xFF111111))
                            .border(
                                if (isBlurredGlassStage) 1.dp else 2.dp,
                                if (isBlurredGlassStage) Color.White.copy(alpha = 0.24f) else tokens.palette.borderColor,
                                RoundedCornerShape(10.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = specLine + specLine,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            ),
                            color = if (isBlurredGlassStage) Color.White else Color(0xFFCCFF00),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .basicMarquee(
                                    iterations = Int.MAX_VALUE,
                                    initialDelayMillis = 0,
                                    repeatDelayMillis = 0,
                                    velocity = 38.dp
                                )
                        )
                    }
                }

                // 4 & 5. SCRUBBER & TRANSPORT ROW (Hidden in Full-Screen LYRICS, EQ, INFO modes)
                if (!isFullScreenPanel) {
                    BrutalElasticScrubber(
                        positionMs = playback.positionMs,
                        durationMs = playback.durationMs,
                        snapPointsMs = bookmarks.map { it.positionMs },
                        isBlurredGlassStage = isBlurredGlassStage,
                        onScrubbingChanged = onScrubbingChanged,
                        onSeekMs = onSeekMs
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onCycleShuffle,
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("np_shuffle_btn")
                        ) {
                            Icon(
                                Icons.Rounded.Shuffle,
                                contentDescription = "Shuffle",
                                tint = if (isShuf) Color(0xFFCCFF00).takeIf { isBlurredGlassStage } ?: tokens.palette.accent else stageMuted,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        BrutalMechanicalButton(
                            onClick = onPrev,
                            containerColor = if (isBlurredGlassStage) Color(0xFF1F212B) else tokens.palette.surface,
                            shadowOffset = 3.dp,
                            cornerRadius = 999.dp,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(56.dp).testTag("np_prev_btn")
                        ) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = stageInk, modifier = Modifier.size(28.dp))
                        }

                        BrutalMechanicalButton(
                            onClick = {
                                sparkleBurstKey++
                                onTogglePlay()
                            },
                            containerColor = if (isBlurredGlassStage) Color.White else Color(0xFFCCFF00),
                            borderColor = Color(0xFF111111),
                            shadowOffset = if (isBlurredGlassStage) 0.dp else 5.dp,
                            cornerRadius = 999.dp,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(76.dp).testTag("np_play_pause_btn")
                        ) {
                            Icon(
                                if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playback.isPlaying) "Pause" else "Play",
                                tint = Color(0xFF111111),
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        BrutalMechanicalButton(
                            onClick = onNext,
                            containerColor = if (isBlurredGlassStage) Color(0xFF1F212B) else tokens.palette.surface,
                            shadowOffset = 3.dp,
                            cornerRadius = 999.dp,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(56.dp).testTag("np_next_btn")
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = stageInk, modifier = Modifier.size(28.dp))
                        }

                        IconButton(
                            onClick = onCycleRepeat,
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("np_repeat_btn")
                        ) {
                            Icon(
                                if (rep == RepeatModeState.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                contentDescription = "Repeat",
                                tint = if (rep != RepeatModeState.OFF) Color(0xFFCCFF00).takeIf { isBlurredGlassStage } ?: tokens.palette.accent else stageMuted,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // 6. NOW PLAYING 5-ICON BOTTOM NAV BAR (Always visible across DECK, LYRICS, QUEUE, EQ, INFO)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp)
                        .padding(end = if (isBlurredGlassStage) 0.dp else 3.dp, bottom = if (isBlurredGlassStage) 0.dp else 3.dp)
                ) {
                    if (!isBlurredGlassStage) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = 3.dp, y = 3.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(tokens.palette.ink)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(if (isBlurredGlassStage) 22.dp else 16.dp))
                            .background(if (isBlurredGlassStage) Color.White.copy(alpha = 0.14f) else tokens.palette.surface)
                            .border(
                                if (isBlurredGlassStage) 1.dp else 2.4.dp,
                                if (isBlurredGlassStage) Color.White.copy(alpha = 0.28f) else tokens.palette.ink,
                                RoundedCornerShape(if (isBlurredGlassStage) 22.dp else 16.dp)
                            )
                            .padding(5.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val dockItems = listOf(
                            Triple("DECK", Icons.Rounded.Album, "Cover"),
                            Triple("LYRICS", Icons.Rounded.TextFields, "Lyrics"),
                            Triple("QUEUE", Icons.Rounded.QueueMusic, "Queue"),
                            Triple("EQ", Icons.Rounded.Tune, "Equalizer"),
                            Triple("INFO", Icons.Rounded.Info, "Track Info")
                        )
                        dockItems.forEach { (key, icon, cd) ->
                            val active = mode == key || (key == "DECK" && mode == "VIDEO")
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(
                                        when {
                                            active && isBlurredGlassStage -> Color.White.copy(alpha = 0.26f)
                                            active -> Color(0xFFCCFF00)
                                            else -> Color.Transparent
                                        }
                                    )
                                    .then(
                                        if (active && !isBlurredGlassStage) Modifier.border(2.dp, Color(0xFF111111), RoundedCornerShape(11.dp)) else Modifier
                                    )
                                    .bouncyClick {
                                        mode = key
                                        if (key == "LYRICS" && parsedLyrics.lines.isEmpty() && track != null) {
                                            onSelectLyricsProviderAndFetch(LyricsProvider.AUTO, track.title, track.artist)
                                        }
                                    }
                                    .testTag("np_dock_${key.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = cd,
                                    tint = when {
                                        active && isBlurredGlassStage -> Color.White
                                        active -> Color(0xFF111111)
                                        else -> stageInk
                                    },
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }
            }
            CuteSparkleOverlay(burstKey = sparkleBurstKey)
        }
    }

    // TRACK ACTION SHEET (Opened via Long-Press on Track Card!)
    if (showTrackMenuSheet && track != null) {
        ModalBottomSheet(
            onDismissRequest = { showTrackMenuSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = tokens.palette.bg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GenerativeAlbumCover(track = track, size = 56.dp, cornerRadius = 12.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            track.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.ExtraBold),
                            color = tokens.palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(track.artist, style = MaterialTheme.typography.bodySmall, color = tokens.palette.inkMuted, maxLines = 1)
                        Text(
                            "${formatDurationMs(track.durationMs)} | ${track.codec} | ${track.bitrateKbps} kbps",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                            color = tokens.palette.accent
                        )
                    }
                    IconButton(onClick = { onToggleFavorite(track) }) {
                        Icon(
                            Icons.Rounded.ThumbUp,
                            contentDescription = "Favorite",
                            tint = if (track.isFavorite) tokens.palette.accent else tokens.palette.inkMuted
                        )
                    }
                    IconButton(onClick = { onToggleDislike(track.id) }) {
                        Icon(
                            Icons.Rounded.ThumbDown,
                            contentDescription = "Dislike",
                            tint = if (isDisliked) tokens.palette.danger else tokens.palette.inkMuted
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PowerampMenuTile(
                        icon = Icons.Rounded.DeleteOutline,
                        label = "Delete",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            showTrackMenuSheet = false
                            showDeleteConfirm = true
                        }
                    )
                    PowerampMenuTile(
                        icon = Icons.Rounded.PlaylistAdd,
                        label = "Playlist",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            showTrackMenuSheet = false
                            showAddPlaylistDialog = true
                        }
                    )
                    PowerampMenuTile(
                        icon = Icons.Rounded.OndemandVideo,
                        label = "Video",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            showTrackMenuSheet = false
                            mode = "VIDEO"
                        }
                    )
                }

                val rows = listOf(
                    Triple(Icons.Rounded.Info, "Info / Tags") {
                        showTrackMenuSheet = false
                        showInfoTagsDialog = true
                    } to Triple(Icons.Rounded.Lyrics, "Lyrics") {
                        showTrackMenuSheet = false
                        mode = "LYRICS"
                    },
                    Triple(Icons.Rounded.Edit, "Edit Tags") {
                        showTrackMenuSheet = false
                        onEditTags(track)
                    } to Triple(Icons.Rounded.QueueMusic, "Up Next Queue") {
                        showTrackMenuSheet = false
                        showQueueDialog = true
                    },
                    Triple(Icons.Rounded.BookmarkAdd, "Bookmark (${bookmarks.size})") {
                        showTrackMenuSheet = false
                        showBookmarkDialog = true
                    } to Triple(Icons.Rounded.ContentCut, "WAV Trim / Clip") {
                        showTrackMenuSheet = false
                        showTrimmerDialog = true
                    },
                    Triple(Icons.Rounded.Palette, "Skins & Seekbar") {
                        showTrackMenuSheet = false
                        showSkinPickerSheet = true
                    } to Triple(Icons.Rounded.AutoAwesome, "Creative Zine Lab") {
                        showTrackMenuSheet = false
                        onOpenCreativeStudio()
                    }
                )
                rows.forEach { (left, right) ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PowerampMenuRowTile(icon = left.first, label = left.second, modifier = Modifier.weight(1f), onClick = left.third)
                        PowerampMenuRowTile(icon = right.first, label = right.second, modifier = Modifier.weight(1f), onClick = right.third)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BrutalMechanicalButton(
                        onClick = {
                            when {
                                playback.abLoopStartMs == null -> onSetAbLoop(playback.positionMs, null)
                                playback.abLoopEndMs == null -> onSetAbLoop(playback.abLoopStartMs, playback.positionMs)
                                else -> onSetAbLoop(null, null)
                            }
                        },
                        containerColor = if (playback.abLoopStartMs != null) Color(0xFFCCFF00) else tokens.palette.surface,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = when {
                                playback.abLoopStartMs == null -> "SET A-B LOOP START"
                                playback.abLoopEndMs == null -> "SET A-B LOOP END"
                                else -> "CLEAR A-B LOOP"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = if (playback.abLoopStartMs != null) Color(0xFF111111) else tokens.palette.ink,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BrutalMechanicalButton(
                            onClick = {
                                showTrackMenuSheet = false
                                onOpenQuickJump()
                            },
                            containerColor = Color(0xFFFFD84D),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Search, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                Text(
                                    "Quick Jump",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                    color = Color(0xFF111111),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        BrutalMechanicalButton(
                            onClick = {
                                showTrackMenuSheet = false
                                onOpenSettings()
                            },
                            containerColor = Color(0xFFC7B8FF),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                Text(
                                    "Settings",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                    color = Color(0xFF111111),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.navigationBarsPadding().height(12.dp))
            }
        }
    }

    if (showInfoTagsDialog && track != null) {
        val lastPlayedStr = if (track.lastPlayedAt > 0L) {
            SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.US).format(Date(track.lastPlayedAt))
        } else "Never"
        ModalBottomSheet(
            onDismissRequest = { showInfoTagsDialog = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = tokens.palette.bg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "TRACK CREDITS & SPEC",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = tokens.palette.ink
                    )
                    NeoBrutalCircleButton(bgColor = tokens.palette.surface, onClick = { showInfoTagsDialog = false }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close info", tint = tokens.palette.ink, modifier = Modifier.size(20.dp))
                    }
                }

                val khz = String.format(Locale.US, "%.1f kHz", track.sampleRateHz / 1000f)
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OrngPillBadge(text = track.codec.uppercase(), bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF111111), useMono = true)
                    OrngPillBadge(text = "${track.bitDepth}-BIT", bgColor = Color(0xFFFFD84D), contentColor = Color(0xFF111111), useMono = true)
                    OrngPillBadge(text = khz, bgColor = Color(0xFF7CD4FF), contentColor = Color(0xFF111111), useMono = true)
                    OrngPillBadge(text = "${track.bitrateKbps} KBPS", bgColor = Color(0xFFC7B8FF), contentColor = Color(0xFF111111), useMono = true)
                }

                val rows = listOf(
                    "Title" to track.title,
                    "Artist" to track.artist,
                    "Album" to track.album,
                    "Album Artist" to track.albumArtist.ifBlank { track.artist },
                    "Composer" to track.composer.ifBlank { "—" },
                    "Producer" to track.producer.ifBlank { "—" },
                    "Distributor / Label" to track.distributor.ifBlank { "—" },
                    "ISRC" to track.isrc.ifBlank { "—" },
                    "Genre" to track.genre.ifBlank { "—" },
                    "Year · Disc" to "${track.year} · Track #${track.trackNumber} · Disc ${track.discNumber.ifBlank { "1" }}",
                    "Copyright" to track.copyright.ifBlank { "—" },
                    "Played" to "${track.playCount} times ($lastPlayedStr)",
                    "Folder" to track.folderLabel
                )
                OrngCard(containerColor = tokens.palette.surface) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        rows.forEachIndexed { idx, (k, v) ->
                            if (idx > 0) {
                                Box(Modifier.fillMaxWidth().height(1.dp).background(tokens.palette.ink.copy(alpha = 0.14f)))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    k.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 10.sp
                                    ),
                                    color = tokens.palette.inkMuted,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.width(126.dp)
                                )
                                Text(
                                    v,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.palette.ink,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BrutalMechanicalButton(
                        onClick = { onEnrichTrackCredits(track) },
                        containerColor = Color(0xFFCCFF00),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Text(
                            "FETCH ONLINE",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = Color(0xFF111111),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    BrutalMechanicalButton(
                        onClick = {
                            showInfoTagsDialog = false
                            onEditTags(track)
                        },
                        containerColor = Color(0xFFFFD84D),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Text(
                            "EDIT TAGS",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = Color(0xFF111111),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showAddPlaylistDialog && track != null) {
        AlertDialog(
            onDismissRequest = { showAddPlaylistDialog = false },
            title = { Text("Add to Playlist") },
            text = {
                if (playlists.isEmpty()) {
                    Text("No playlists created yet. Create one in Library / Playlists!")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        playlists.forEach { pl ->
                            OrngCard(onClick = {
                                onAddTrackToPlaylist(pl.id, track.id)
                                showAddPlaylistDialog = false
                            }) {
                                Text(pl.name, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAddPlaylistDialog = false }) { Text("Close") } }
        )
    }

    if (showDeleteConfirm && track != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Remove from Library?") },
            text = { Text("Remove \"${track.title}\" from your indexed music library?") },
            confirmButton = {
                Button(onClick = {
                    showDeleteConfirm = false
                    onDeleteTrack(track)
                }) { Text("Remove") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } }
        )
    }

    if (showSkinPickerSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSkinPickerSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = tokens.palette.bg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Deck Skins & Progress Bar Studio", style = MaterialTheme.typography.titleLarge.copy(fontFamily = tokens.displayFont), color = tokens.palette.ink)
                SeekbarStyle.entries.forEach { st ->
                    val isSelected = activeSeekbar == st
                    OrngCard(
                        containerColor = if (isSelected) tokens.palette.cardHighlight else tokens.palette.surface,
                        onClick = { onSelectSeekbarStyle(st.id) },
                        modifier = Modifier.testTag("modal_seekbar_${st.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(st.label, style = MaterialTheme.typography.titleMedium, color = if (isSelected) Color(0xFF111111) else tokens.palette.ink)
                                Text(st.subtitle, style = MaterialTheme.typography.labelSmall, color = if (isSelected) Color(0xFF282433) else tokens.palette.inkMuted)
                            }
                            OrngPillBadge(text = if (isSelected) "Active" else "Use")
                        }
                    }
                }
                Text("Visual Deck Skins", style = MaterialTheme.typography.titleMedium, color = tokens.palette.ink)
                NowPlayingSkin.entries.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { skin ->
                            val isSelected = activeSkin == skin
                            OrngCard(
                                containerColor = if (isSelected) tokens.palette.cardHighlight else tokens.palette.surface,
                                onClick = {
                                    onSelectSkin(skin.id)
                                    onSetStageMode("SKIN")
                                    showSkinPickerSheet = false
                                },
                                modifier = Modifier.weight(1f).testTag("skin_chip_${skin.id}")
                            ) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(skin.label, style = MaterialTheme.typography.labelLarge, color = if (isSelected) Color(0xFF111111) else tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    OrngPillBadge(text = if (isSelected) "Active" else skin.shortName)
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    // EXPANDED 2-COLUMN NEO-BRUTALIST STAGE & VISUALIZER PICKER SHEET
    if (showStageGridSheet) {
        data class StageGridItem(
            val id: String,
            val label: String,
            val tag: String,
            val stageMode: String,
            val skinId: String?,
            val accent: Color
        )
        val allStages = remember {
            listOf(
                StageGridItem("cover", "Brutal Cover", "SQUARE ART", "COVER", null, Color(0xFFCCFF00)),
                StageGridItem("cartoon", "Neo-Brutal Art Studio", "12 BOARDS", "CARTOON", null, Color(0xFFFFE14D)),
                StageGridItem("vis", "Canvas Visualizer", "12 BRUTAL FX", "VISUALIZER", null, Color(0xFFBEF264)),
                StageGridItem("retro_radio", "Retro FM Radio", "ANALOG DIAL", "RETRO_RADIO", null, Color(0xFFFF9F68)),
                StageGridItem("reel", "Reel-to-Reel Deck", "DUAL TAPE", "REEL_TO_REEL", null, Color(0xFF7CD4FF)),
                StageGridItem("boombox", "80s Boombox", "BASS WOOFERS", "BOOMBOX", null, Color(0xFFFF85C8)),
                StageGridItem("drum", "MPC Drum Pad", "16 LIVE PADS", "DRUM_MACHINE", null, Color(0xFFC7B8FF)),
                StageGridItem("crt", "CRT Monitor", "PHOSPHOR WAVE", "CRT_TV", null, Color(0xFF4BE3B0)),
                StageGridItem("zine_poster", "Zine Poster Collage", "RISOGRAPH", "ZINE_POSTER", null, Color(0xFFFF9DE2)),
                StageGridItem("dot_scope", "Dot-Matrix Scope", "TE LED RACK", "DOT_MATRIX_SCOPE", null, Color(0xFF00E5FF)),
                StageGridItem("retro_d3", "Retro D3 Visualizer", "LIVE D3.JS", "RETRO_D3", null, Color(0xFFFFD84D)),
                StageGridItem("vinyl", "Vinyl Turntable", "SLEEVE + DISC", "SKIN", NowPlayingSkin.VINYL_TURNTABLE.id, Color(0xFFFF9DE2)),
                StageGridItem("cd", "CD Discman", "ART PRINT CD", "SKIN", NowPlayingSkin.CD_DISCMAN.id, Color(0xFFC7B8FF)),
                StageGridItem("ipod", "iPod Classic", "CLICK WHEEL", "SKIN", NowPlayingSkin.IPOD_CLASSIC.id, Color(0xFFA8F5D4)),
                StageGridItem("cassette", "Transparent Cassette", "J-CARD + VU", "SKIN", NowPlayingSkin.CASSETTE_DECK.id, Color(0xFFFFB58A)),
                StageGridItem("minidisc", "Hi-Res MiniDisc", "OPTICAL MD", "SKIN", NowPlayingSkin.MINIDISC.id, Color(0xFF8BE5C9)),
                StageGridItem("y2k", "Y2K Desktop", "RETRO POPUP", "SKIN", NowPlayingSkin.STATIONERY.id, Color(0xFFD8B4FE)),
                StageGridItem("book", "Photobook", "SPREAD VIEW", "SKIN", NowPlayingSkin.BOOK_SPREAD.id, Color(0xFFFDE68A)),
                StageGridItem("coverflow", "Vinyl Coverflow", "3D STACK", "SKIN", NowPlayingSkin.COVERFLOW_VINYL.id, Color(0xFF93C5FD)),
                StageGridItem("poster", "Editorial Poster", "ZINE PRINT", "SKIN", NowPlayingSkin.EDITORIAL.id, Color(0xFFFDA4AF)),
                StageGridItem("glass", "iOS Liquid Glass", "APPLE MUSIC", "SKIN", NowPlayingSkin.APPLE_GLASS.id, Color(0xFFE0E7FF))
            )
        }
        ModalBottomSheet(
            onDismissRequest = { showStageGridSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = tokens.palette.bg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "CHOOSE STAGE STYLE",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = tokens.palette.ink
                        )
                        Text(
                            "21 Neo-Brutalist decks, visualizers & art stages",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.palette.inkMuted
                        )
                    }
                    NeoBrutalOptionPill(
                        label = "Seekbars",
                        selected = false,
                        onClick = {
                            showStageGridSheet = false
                            showSkinPickerSheet = true
                        }
                    )
                }

                allStages.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { item ->
                            val isSelected = if (item.skinId != null) {
                                settings.nowPlayingStageMode == "SKIN" && settings.activeSkinId == item.skinId
                            } else {
                                settings.nowPlayingStageMode == item.stageMode
                            }
                            OrngCard(
                                containerColor = if (isSelected) item.accent else tokens.palette.surface,
                                onClick = {
                                    if (item.skinId != null) onSelectSkin(item.skinId)
                                    if (item.stageMode == "VISUALIZER" && settings.visualizerMode == "OFF") {
                                        onSetVisualizerMode("FULL_BLEED")
                                    }
                                    onSetStageMode(item.stageMode)
                                    showStageGridSheet = false
                                },
                                modifier = Modifier.weight(1f).testTag("np_stage_${item.id}")
                            ) {
                                val cardInk = if (isSelected) Color(0xFF111111) else tokens.palette.ink
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) Color(0xFF111111) else item.accent)
                                                .border(1.4.dp, tokens.palette.ink, CircleShape)
                                        )
                                        Text(
                                            text = if (isSelected) "ACTIVE" else item.tag,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 9.sp
                                            ),
                                            color = if (isSelected) Color(0xFF111111) else tokens.palette.inkMuted
                                        )
                                    }
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = tokens.displayFont,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = cardInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    if (showQueueDialog) {
        var newPlName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showQueueDialog = false },
            title = { Text("Up Next Queue (${playback.queue.size})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newPlName,
                            onValueChange = { newPlName = it },
                            placeholder = { Text("Save queue as...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            onSaveQueueAsPlaylist(newPlName.ifBlank { "Queue Mix" })
                            newPlName = ""
                        }) { Text("Save") }
                    }
                    LazyColumn(modifier = Modifier.height(260.dp)) {
                        itemsIndexed(playback.queue, key = { idx, t -> "${t.id}_$idx" }) { idx, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectTrack(item) }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${idx + 1}. ${item.title}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (idx == playback.queueIndex) tokens.palette.accent else tokens.palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { if (idx > 0) onMoveQueueItem(idx, idx - 1) }) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = { if (idx < playback.queue.lastIndex) onMoveQueueItem(idx, idx + 1) }) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showQueueDialog = false }) { Text("Done") } }
        )
    }

    if (showBookmarkDialog && track != null) {
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showBookmarkDialog = false },
            title = { Text("Add Timestamp Bookmark") },
            text = {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note at ${formatDurationMs(playback.positionMs)}") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    onAddBookmark(track.id, playback.positionMs, note)
                    showBookmarkDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showBookmarkDialog = false }) { Text("Cancel") } }
        )
    }

    if (showTrimmerDialog && track != null) {
        val dur = playback.durationMs.coerceAtLeast(5000L)
        val startMs = playback.abLoopStartMs ?: 0L
        val endMs = playback.abLoopEndMs ?: minOf(dur, startMs + 15_000L)
        AlertDialog(
            onDismissRequest = { showTrimmerDialog = false },
            title = { Text("Export WAV Clip / Ringtone") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Selection: ${formatDurationMs(startMs)} to ${formatDurationMs(endMs)}")
                    OutlinedButton(onClick = {
                        onSetAbLoop(playback.positionMs, minOf(dur, playback.positionMs + 30_000L))
                    }) { Text("Use 30s Clip from Current Position") }
                }
            },
            confirmButton = {
                Button(onClick = {
                    showTrimmerDialog = false
                    onExportWavTrim(startMs, endMs)
                }) { Text("Export WAV") }
            },
            dismissButton = { TextButton(onClick = { showTrimmerDialog = false }) { Text("Cancel") } }
        )
    }

    if (showVisTunerSheet) {
        ModalBottomSheet(
            onDismissRequest = { showVisTunerSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = tokens.palette.bg
        ) {
            VisualizerTunerSheetContent(
                config = visConfig,
                telemetry = telemetry,
                track = track,
                isPlaying = playback.isPlaying,
                reducedMotion = settings.reducedMotion,
                activeLyricLine = activeLyricLine,
                favorites = visFavorites,
                unlockedGeometryIds = unlockedGeometryIds,
                visualizerMode = settings.visualizerMode,
                onSetVisualizerMode = onSetVisualizerMode,
                onUpdateConfig = onUpdateVisualizer,
                onUnlockGeometry = onUnlockGeometry,
                onSaveFavorite = onSaveVisualizerFavorite,
                onShowToast = onShowToast
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

/**
 * 12-BOARD NEO-BRUTALIST ART STUDIO
 * - Completely frozen when music is paused (!isPlaying)
 * - Movement speed & bounce scale strictly with live loudness + track BPM
 * - Manual switching only (never auto-switches)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NeoBrutalArtStudioStage(
    selectedBoardIdx: Int,
    onSelectBoard: (Int) -> Unit,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    bpm: Int,
    trackTitle: String,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val boards = remember {
        listOf(
            "Brutal Smiley", "Pop Starburst", "Acid Eye", "Zine Lightning",
            "Bauhaus Totem", "Swiss Checkers", "Vinyl Sunburst", "Pixel Heart",
            "Cyber Pyramid", "Kinetic Spiral", "Comic Boom", "Mono Robot"
        )
    }
    val safeIdx = selectedBoardIdx.coerceIn(0, boards.lastIndex)
    val loudness = if (isPlaying) ((telemetry.bassEnergy + telemetry.midEnergy + telemetry.trebleEnergy) / 3f).coerceIn(0f, 1f) else 0f
    val bass = if (isPlaying) telemetry.bassEnergy.coerceIn(0f, 1f) else 0f
    val treble = if (isPlaying) telemetry.trebleEnergy.coerceIn(0f, 1f) else 0f

    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying, bpm) {
        while (isPlaying) {
            val beatsPerSec = bpm.coerceIn(60, 200) / 60f
            val curLoud = ((telemetry.bassEnergy + telemetry.midEnergy + telemetry.trebleEnergy) / 3f).coerceIn(0.15f, 1f)
            phase += 0.016f * beatsPerSec * (0.6f + curLoud * 1.4f) * (2f * PI.toFloat())
            delay(16L)
        }
    }

    val beatBounce = if (isPlaying) (1f + bass * 0.22f + abs(sin(phase * 0.5f)) * loudness * 0.12f) else 1f
    val beatTilt = if (isPlaying) (sin(phase * 0.5f) * (6f + loudness * 14f)) else 0f

    Box(modifier = modifier.padding(end = 5.dp, bottom = 5.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 5.dp, y = 5.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(tokens.palette.ink)
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(18.dp))
                .background(tokens.palette.surface)
                .border(2.6.dp, tokens.palette.ink, RoundedCornerShape(18.dp))
        ) {
            // Top Window Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFFFD84D))
                    .border(1.5.dp, Color(0xFF111111))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "BOARD ${String.format(Locale.US, "%02d", safeIdx + 1)} · ${boards[safeIdx].uppercase()}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                    color = Color(0xFF111111),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF111111))
                        .bouncyClick { onSelectBoard((safeIdx + 1) % boards.size) }
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text("NEXT ART", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp), color = Color(0xFFCCFF00))
                }
            }

            // Live Audio-Reactive Canvas
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(if (safeIdx % 2 == 0) Color(0xFFFFFBF0) else Color(0xFF16161C))
            ) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val r = size.minDimension * 0.28f * beatBounce
                val ink = Color(0xFF111111)
                val stroke = Stroke(width = 6f, cap = StrokeCap.Round)

                when (safeIdx) {
                    0 -> {
                        // Brutal Smiley + Loudness EQ bars
                        val bars = 12
                        val bw = size.width / (bars + 2)
                        for (i in 0 until bars) {
                            val h = if (isPlaying) {
                                (size.height * 0.14f) + (abs(sin(phase + i * 0.6f)) * loudness * size.height * 0.25f)
                            } else size.height * 0.12f
                            drawRect(Color(0xFFFFD84D), Offset(bw * (i + 1), size.height - h), Size(bw * 0.82f, h))
                            drawRect(ink, Offset(bw * (i + 1), size.height - h), Size(bw * 0.82f, h), style = Stroke(4f))
                        }
                        rotate(beatTilt, Offset(cx, cy - 16f)) {
                            drawCircle(Color(0xFFFFD84D), r, Offset(cx, cy - 16f))
                            drawCircle(ink, r, Offset(cx, cy - 16f), style = stroke)
                            drawOval(ink, Offset(cx - r * 0.36f, cy - 16f - r * 0.34f), Size(r * 0.18f, r * 0.34f))
                            drawOval(ink, Offset(cx + r * 0.18f, cy - 16f - r * 0.34f), Size(r * 0.18f, r * 0.34f))
                            drawArc(ink, 20f, 140f, false, Offset(cx - r * 0.52f, cy - 16f - r * 0.36f), Size(r * 1.04f, r * 0.9f), style = stroke)
                        }
                    }
                    1 -> {
                        // Pop Starburst
                        val rays = 16
                        rotate(if (isPlaying) (phase * 18f) % 360f else 0f, Offset(cx, cy)) {
                            val path = Path()
                            for (i in 0 until rays * 2) {
                                val ang = (i * PI / rays).toFloat()
                                val rad = if (i % 2 == 0) r * 1.45f else r * 0.65f
                                val px = cx + cos(ang) * rad
                                val py = cy + sin(ang) * rad
                                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                            }
                            path.close()
                            drawPath(path, Color(0xFFFF9DE2))
                            drawPath(path, Color(0xFFCCFF00), style = stroke)
                        }
                        drawCircle(Color(0xFFCCFF00), r * 0.45f, Offset(cx, cy))
                        drawCircle(ink, r * 0.45f, Offset(cx, cy), style = stroke)
                    }
                    2 -> {
                        // Acid All-Seeing Eye
                        val eyeW = r * 2.1f
                        val eyeH = r * (0.95f + bass * 0.45f)
                        drawOval(Color(0xFFCCFF00), Offset(cx - eyeW / 2f, cy - eyeH / 2f), Size(eyeW, eyeH))
                        drawOval(ink, Offset(cx - eyeW / 2f, cy - eyeH / 2f), Size(eyeW, eyeH), style = stroke)
                        val lookX = if (isPlaying) sin(phase) * r * 0.25f else 0f
                        drawCircle(Color(0xFF00E5FF), r * 0.48f, Offset(cx + lookX, cy))
                        drawCircle(ink, r * 0.48f, Offset(cx + lookX, cy), style = stroke)
                        drawCircle(ink, r * 0.22f * beatBounce, Offset(cx + lookX, cy))
                    }
                    3 -> {
                        // Zine Lightning Bolt
                        rotate(beatTilt, Offset(cx, cy)) {
                            val bolt = Path().apply {
                                moveTo(cx + r * 0.15f, cy - r * 1.25f)
                                lineTo(cx - r * 0.65f, cy + r * 0.1f)
                                lineTo(cx + r * 0.05f, cy + r * 0.1f)
                                lineTo(cx - r * 0.2f, cy + r * 1.25f)
                                lineTo(cx + r * 0.7f, cy - r * 0.15f)
                                lineTo(cx, cy - r * 0.15f)
                                close()
                            }
                            drawPath(bolt, Color(0xFFCCFF00))
                            drawPath(bolt, Color(0xFFFF9DE2), style = stroke)
                        }
                    }
                    4 -> {
                        // Bauhaus Totem
                        val shift = if (isPlaying) sin(phase) * 24f * loudness else 0f
                        drawRect(Color(0xFF00E5FF), Offset(cx - r * 0.9f + shift, cy - r * 1.1f), Size(r * 1.8f, r * 0.65f))
                        drawRect(ink, Offset(cx - r * 0.9f + shift, cy - r * 1.1f), Size(r * 1.8f, r * 0.65f), style = stroke)
                        drawCircle(Color(0xFFFF6B6B), r * 0.55f, Offset(cx - shift, cy))
                        drawCircle(ink, r * 0.55f, Offset(cx - shift, cy), style = stroke)
                        drawRect(Color(0xFFFFD84D), Offset(cx - r * 0.7f + shift * 0.6f, cy + r * 0.55f), Size(r * 1.4f, r * 0.55f))
                        drawRect(ink, Offset(cx - r * 0.7f + shift * 0.6f, cy + r * 0.55f), Size(r * 1.4f, r * 0.55f), style = stroke)
                    }
                    5 -> {
                        // Swiss Checkers Pulse
                        val cols = 6
                        val rows = 4
                        val cw = size.width / cols
                        val ch = size.height / rows
                        for (c in 0 until cols) {
                            for (rr in 0 until rows) {
                                val on = (c + rr) % 2 == 0
                                val pulse = if (isPlaying) (0.75f + abs(sin(phase + (c + rr) * 0.5f)) * loudness * 0.25f) else 0.82f
                                val col = if (on) Color(0xFFCCFF00) else Color(0xFFFF9DE2)
                                drawRect(col, Offset(c * cw + cw * (1f - pulse) / 2f, rr * ch + ch * (1f - pulse) / 2f), Size(cw * pulse, ch * pulse))
                            }
                        }
                    }
                    6 -> {
                        // Vinyl Sunburst
                        val rings = 6
                        for (i in rings downTo 1) {
                            val rr = r * (i / 4f) * (1f + treble * 0.18f)
                            val col = listOf(Color(0xFFCCFF00), Color(0xFFFF9DE2), Color(0xFF7CD4FF), Color(0xFFFFD84D), Color(0xFFC7B8FF), Color(0xFF111111))[i % 6]
                            drawCircle(col, rr, Offset(cx, cy))
                            drawCircle(ink, rr, Offset(cx, cy), style = Stroke(4f))
                        }
                    }
                    7 -> {
                        // Pixel Heart
                        val s = r * 0.26f
                        val pts = listOf(
                            -2 to -2, -1 to -2, 1 to -2, 2 to -2,
                            -3 to -1, -2 to -1, -1 to -1, 0 to -1, 1 to -1, 2 to -1, 3 to -1,
                            -3 to 0, -2 to 0, -1 to 0, 0 to 0, 1 to 0, 2 to 0, 3 to 0,
                            -2 to 1, -1 to 1, 0 to 1, 1 to 1, 2 to 1,
                            -1 to 2, 0 to 2, 1 to 2,
                            0 to 3
                        )
                        pts.forEach { (gx, gy) ->
                            drawRect(Color(0xFFFF4D8D), Offset(cx + gx * s - s / 2f, cy + gy * s - s / 2f), Size(s, s))
                            drawRect(Color(0xFFCCFF00), Offset(cx + gx * s - s / 2f, cy + gy * s - s / 2f), Size(s, s), style = Stroke(2.5f))
                        }
                    }
                    8 -> {
                        // Cyber Pyramid
                        for (i in 0..4) {
                            val scale = 1.4f - i * 0.24f
                            val yOff = if (isPlaying) sin(phase + i * 0.5f) * 10f * loudness else 0f
                            val p = Path().apply {
                                moveTo(cx, cy - r * scale + yOff)
                                lineTo(cx - r * scale, cy + r * 0.9f + yOff)
                                lineTo(cx + r * scale, cy + r * 0.9f + yOff)
                                close()
                            }
                            drawPath(p, if (i % 2 == 0) Color(0xFF7CD4FF) else Color(0xFFFFD84D))
                            drawPath(p, ink, style = Stroke(4.5f))
                        }
                    }
                    9 -> {
                        // Kinetic Spiral
                        rotate(if (isPlaying) (phase * 28f) % 360f else 0f, Offset(cx, cy)) {
                            val spiral = Path()
                            for (i in 0..70) {
                                val t = i * 0.32f
                                val rad = i * (r / 42f)
                                val px = cx + cos(t) * rad
                                val py = cy + sin(t) * rad
                                if (i == 0) spiral.moveTo(px, py) else spiral.lineTo(px, py)
                            }
                            drawPath(spiral, Color(0xFFCCFF00), style = Stroke(width = 8f + bass * 8f, cap = StrokeCap.Round))
                        }
                    }
                    10 -> {
                        // Comic Boom Halftone
                        drawCircle(Color(0xFFFF6B6B), r * 1.25f, Offset(cx, cy))
                        drawCircle(ink, r * 1.25f, Offset(cx, cy), style = stroke)
                        drawCircle(Color(0xFFFFD84D), r * 0.85f, Offset(cx, cy))
                        drawCircle(ink, r * 0.85f, Offset(cx, cy), style = stroke)
                        drawCircle(Color(0xFFCCFF00), r * 0.42f, Offset(cx, cy))
                        drawCircle(ink, r * 0.42f, Offset(cx, cy), style = stroke)
                    }
                    else -> {
                        // Mono Robot Face
                        rotate(beatTilt * 0.5f, Offset(cx, cy)) {
                            drawRoundRect(Color(0xFFC7B8FF), Offset(cx - r, cy - r * 0.85f), Size(r * 2f, r * 1.7f), CornerRadius(20f, 20f))
                            drawRoundRect(Color(0xFFCCFF00), Offset(cx - r, cy - r * 0.85f), Size(r * 2f, r * 1.7f), CornerRadius(20f, 20f), style = stroke)
                            drawRect(Color(0xFF111111), Offset(cx - r * 0.6f, cy - r * 0.35f), Size(r * 0.42f, r * 0.42f))
                            drawRect(Color(0xFF111111), Offset(cx + r * 0.18f, cy - r * 0.35f), Size(r * 0.42f, r * 0.42f))
                            val mouthH = r * (0.15f + loudness * 0.32f)
                            drawRect(Color(0xFFCCFF00), Offset(cx - r * 0.55f, cy + r * 0.25f), Size(r * 1.1f, mouthH))
                            drawRect(ink, Offset(cx - r * 0.55f, cy + r * 0.25f), Size(r * 1.1f, mouthH), style = Stroke(4f))
                        }
                    }
                }
            }

            // Manual Art Selector Strip
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.palette.surface)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "${if (isPlaying) "LIVE · $bpm BPM" else "PAUSED · FROZEN"} · $trackTitle",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                    color = tokens.palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    boards.forEachIndexed { idx, name ->
                        val active = idx == safeIdx
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) Color(0xFFCCFF00) else tokens.palette.surface2)
                                .border(1.6.dp, tokens.palette.ink, RoundedCornerShape(8.dp))
                                .bouncyClick { onSelectBoard(idx) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Black),
                                color = if (active) Color(0xFF111111) else tokens.palette.ink
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 12 AESTHETIC NEO-BRUTALIST CANVAS VISUALIZERS
 * Strictly audio-reactive to loudness + BPM, completely frozen when paused.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NeoBrutalCanvasVisualizerStage(
    selectedStyleIdx: Int,
    onSelectStyle: (Int) -> Unit,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    bpm: Int,
    trackTitle: String,
    onOpenTuner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val styles = remember {
        listOf(
            "Swiss EQ", "Acid Scope", "Halftone", "Barcode",
            "Iso Towers", "Starburst", "CRT Lines", "Orbit",
            "Riso Dots", "Shockwave", "Glitch Grid", "Ribbon"
        )
    }
    val safeIdx = selectedStyleIdx.coerceIn(0, styles.lastIndex)
    val bass = if (isPlaying) telemetry.bassEnergy.coerceIn(0f, 1f) else 0f
    val mid = if (isPlaying) telemetry.midEnergy.coerceIn(0f, 1f) else 0f
    val treble = if (isPlaying) telemetry.trebleEnergy.coerceIn(0f, 1f) else 0f
    val loudness = ((bass + mid + treble) / 3f).coerceIn(0f, 1f)

    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying, bpm) {
        while (isPlaying) {
            val bps = bpm.coerceIn(60, 200) / 60f
            phase += 0.016f * bps * 3.8f
            delay(16L)
        }
    }

    Box(modifier = modifier.padding(end = 5.dp, bottom = 5.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 5.dp, y = 5.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(tokens.palette.ink)
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF121216))
                .border(2.6.dp, tokens.palette.ink, RoundedCornerShape(18.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFCCFF00))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "VISUALIZER · ${styles[safeIdx].uppercase()}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                    color = Color(0xFF111111)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF111111))
                            .bouncyClick { onSelectStyle((safeIdx + 1) % styles.size) }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("NEXT FX", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp), color = Color(0xFFCCFF00))
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White)
                            .border(1.4.dp, Color(0xFF111111), RoundedCornerShape(6.dp))
                            .bouncyClick { onOpenTuner() }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("TUNE", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp), color = Color(0xFF111111))
                    }
                }
            }

            Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val palette = listOf(Color(0xFFCCFF00), Color(0xFFFF9DE2), Color(0xFF7CD4FF), Color(0xFFFFD84D), Color(0xFFC7B8FF))

                when (safeIdx) {
                    0 -> {
                        // Swiss EQ Blocks
                        val cols = 14
                        val cw = size.width / cols
                        for (i in 0 until cols) {
                            val energy = if (isPlaying) (0.15f + abs(sin(phase + i * 0.45f)) * (bass * 0.6f + treble * 0.4f + 0.15f)) else 0.12f
                            val h = (size.height * 0.85f * energy).coerceIn(14f, size.height * 0.9f)
                            drawRect(palette[i % palette.size], Offset(i * cw + 4f, size.height - h), Size(cw - 8f, h))
                            drawRect(Color(0xFF111111), Offset(i * cw + 4f, size.height - h), Size(cw - 8f, h), style = Stroke(3f))
                        }
                    }
                    1 -> {
                        // Acid Oscilloscope
                        val path = Path()
                        val pts = 48
                        for (i in 0..pts) {
                            val x = (i.toFloat() / pts) * size.width
                            val amp = if (isPlaying) size.height * (0.14f + loudness * 0.34f) else 6f
                            val y = cy + sin(phase * 1.4f + i * 0.35f) * amp
                            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(path, Color(0xFFCCFF00), style = Stroke(width = 8f, cap = StrokeCap.Round))
                    }
                    2 -> {
                        // Halftone Pulse Matrix
                        val cols = 9
                        val rows = 6
                        val dx = size.width / (cols + 1)
                        val dy = size.height / (rows + 1)
                        for (c in 1..cols) {
                            for (r in 1..rows) {
                                val rad = (minOf(dx, dy) * 0.22f) * (1f + (if (isPlaying) abs(sin(phase + c * 0.5f + r * 0.4f)) * loudness * 1.3f else 0f))
                                drawCircle(palette[(c + r) % palette.size], rad, Offset(c * dx, r * dy))
                            }
                        }
                    }
                    3 -> {
                        // Kinetic Barcode
                        val bars = 26
                        val step = size.width / bars
                        for (i in 0 until bars) {
                            val w = step * (0.25f + (if (isPlaying) abs(sin(phase + i * 0.8f)) * bass * 0.65f else 0.3f))
                            drawRect(if (i % 3 == 0) Color(0xFFCCFF00) else Color.White, Offset(i * step, size.height * 0.14f), Size(w, size.height * 0.72f))
                        }
                    }
                    4 -> {
                        // Isometric Towers
                        val count = 8
                        val step = size.width / (count + 1)
                        for (i in 0 until count) {
                            val h = size.height * (0.18f + (if (isPlaying) abs(cos(phase + i * 0.6f)) * loudness * 0.65f else 0f))
                            val x = (i + 0.5f) * step
                            val y = size.height - h - 16f
                            drawRect(palette[i % palette.size], Offset(x, y), Size(step * 0.7f, h))
                            drawRect(Color(0xFF111111), Offset(x, y), Size(step * 0.7f, h), style = Stroke(4f))
                        }
                    }
                    5 -> {
                        // Radial Starburst
                        val spokes = 24
                        for (i in 0 until spokes) {
                            val ang = (i * 2f * PI / spokes).toFloat() + (if (isPlaying) phase * 0.25f else 0f)
                            val len = size.minDimension * (0.18f + (if (isPlaying) abs(sin(phase * 1.2f + i)) * loudness * 0.3f else 0f))
                            drawLine(palette[i % palette.size], Offset(cx, cy), Offset(cx + cos(ang) * len, cy + sin(ang) * len), strokeWidth = 8f, cap = StrokeCap.Round)
                        }
                    }
                    6 -> {
                        // CRT Scanlines
                        val lines = 16
                        val dy = size.height / lines
                        for (i in 0 until lines) {
                            val y = i * dy + dy / 2f
                            val w = size.width * (0.35f + (if (isPlaying) abs(sin(phase + i * 0.5f)) * loudness * 0.6f else 0.1f))
                            drawLine(if (i % 2 == 0) Color(0xFF4BE3B0) else Color(0xFFCCFF00), Offset(cx - w / 2f, y), Offset(cx + w / 2f, y), strokeWidth = 6f)
                        }
                    }
                    7 -> {
                        // Bauhaus Orbit
                        for (ring in 1..4) {
                            val rr = size.minDimension * 0.1f * ring
                            drawCircle(Color.White.copy(alpha = 0.25f), rr, Offset(cx, cy), style = Stroke(3f))
                            val ang = if (isPlaying) phase * (0.4f * ring) else ring * 1.1f
                            drawCircle(palette[ring % palette.size], 12f + bass * 14f, Offset(cx + cos(ang) * rr, cy + sin(ang) * rr))
                        }
                    }
                    8 -> {
                        // Risograph Concentric Dots
                        for (i in 0 until 20) {
                            val ang = i * 0.7f + (if (isPlaying) phase * 0.5f else 0f)
                            val rad = (size.minDimension * 0.36f) * ((i + 1) / 20f)
                            drawCircle(palette[i % palette.size], 8f + treble * 14f, Offset(cx + cos(ang) * rad, cy + sin(ang) * rad))
                        }
                    }
                    9 -> {
                        // Comic Shockwave
                        for (i in 1..5) {
                            val rr = size.minDimension * 0.09f * i * (1f + bass * 0.35f)
                            drawCircle(palette[i % palette.size], rr, Offset(cx, cy), style = Stroke(width = 6f + bass * 4f))
                        }
                    }
                    10 -> {
                        // Glitch Blocks
                        val cols = 6
                        val rows = 4
                        val cw = size.width / cols
                        val ch = size.height / rows
                        for (c in 0 until cols) {
                            for (r in 0 until rows) {
                                val shift = if (isPlaying) sin(phase * 1.8f + r * 2f) * bass * 22f else 0f
                                if ((c + r) % 2 == 0) {
                                    drawRect(palette[(c * 2 + r) % palette.size], Offset(c * cw + shift, r * ch + 4f), Size(cw - 8f, ch - 8f))
                                }
                            }
                        }
                    }
                    else -> {
                        // Dual Neon Ribbon
                        for (layer in 0..1) {
                            val path = Path()
                            for (i in 0..36) {
                                val x = (i / 36f) * size.width
                                val y = cy + sin(phase + i * 0.4f + layer * 1.5f) * (size.height * (0.12f + loudness * 0.3f))
                                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }
                            drawPath(path, if (layer == 0) Color(0xFFFF9DE2) else Color(0xFF7CD4FF), style = Stroke(width = 10f, cap = StrokeCap.Round))
                        }
                    }
                }
            }

            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.palette.surface)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                styles.forEachIndexed { idx, name ->
                    val active = idx == safeIdx
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) Color(0xFFCCFF00) else tokens.palette.surface2)
                            .border(1.6.dp, tokens.palette.ink, RoundedCornerShape(8.dp))
                            .bouncyClick { onSelectStyle(idx) }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Black),
                            color = if (active) Color(0xFF111111) else tokens.palette.ink
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RetroRadioBrutalStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    bpm: Int,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val bass = if (isPlaying) telemetry.bassEnergy.coerceIn(0f, 1f) else 0f
    var dialPos by remember { mutableFloatStateOf(0.45f) }
    LaunchedEffect(isPlaying, bpm) {
        while (isPlaying) {
            dialPos = 0.5f + sin(System.currentTimeMillis() / 900.0).toFloat() * 0.28f
            delay(32L)
        }
    }
    OrngCard(containerColor = Color(0xFFFF9F68), modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                OrngPillBadge(text = "FM 104.7 MHZ · STEREO", bgColor = Color(0xFF111111), contentColor = Color(0xFFCCFF00), useMono = true)
                OrngPillBadge(text = if (isPlaying) "ON AIR" else "STANDBY", bgColor = if (isPlaying) Color(0xFFCCFF00) else Color.White, contentColor = Color(0xFF111111), useMono = true)
            }
            // Frequency Dial Window
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF141418))
                    .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
            ) {
                for (i in 1..22) {
                    val x = (i / 23f) * size.width
                    val h = if (i % 4 == 0) size.height * 0.45f else size.height * 0.25f
                    drawLine(Color(0xFFFFFBF0), Offset(x, size.height - h - 8f), Offset(x, size.height - 8f), strokeWidth = 3f)
                }
                val nx = dialPos.coerceIn(0.08f, 0.92f) * size.width
                drawLine(Color(0xFFFF4D4D), Offset(nx, 8f), Offset(nx, size.height - 8f), strokeWidth = 6f)
            }
            // Perforated Speaker Grille + Bass Cone
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF1C1C22))
                    .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = size.minDimension * (0.32f + bass * 0.08f)
                    drawCircle(Color(0xFF2B2B34), r, Offset(cx, cy))
                    drawCircle(Color(0xFFCCFF00), r, Offset(cx, cy), style = Stroke(5f))
                    drawCircle(Color(0xFF111111), r * 0.42f, Offset(cx, cy))
                }
                GenerativeAlbumCover(track = track, size = 72.dp, cornerRadius = 36.dp)
            }
        }
    }
}

@Composable
private fun ReelToReelBrutalStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    bpm: Int,
    modifier: Modifier = Modifier
) {
    var angle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying, bpm) {
        while (isPlaying) {
            angle = (angle + (bpm / 30f)) % 360f
            delay(16L)
        }
    }
    OrngCard(containerColor = Color(0xFFE7E5DC), modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                OrngPillBadge(text = "REEL-TO-REEL · 15 IPS", bgColor = Color(0xFF111111), contentColor = Color(0xFF7CD4FF), useMono = true)
                OrngPillBadge(text = "${track.bpm} BPM", bgColor = Color(0xFFFFD84D), contentColor = Color(0xFF111111), useMono = true)
            }
            Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
                val r = size.minDimension * 0.34f
                val leftC = Offset(size.width * 0.28f, size.height * 0.48f)
                val rightC = Offset(size.width * 0.72f, size.height * 0.48f)
                listOf(leftC, rightC).forEach { c ->
                    rotate(angle, c) {
                        drawCircle(Color(0xFF18181D), r, c)
                        drawCircle(Color(0xFF7CD4FF), r * 0.85f, c, style = Stroke(6f))
                        for (s in 0..2) {
                            val a = (s * 120f) * (PI / 180f).toFloat()
                            drawLine(Color(0xFFFFFBF0), c, Offset(c.x + cos(a) * r * 0.75f, c.y + sin(a) * r * 0.75f), strokeWidth = 10f, cap = StrokeCap.Round)
                        }
                        drawCircle(Color(0xFFFFD84D), r * 0.22f, c)
                    }
                }
                drawLine(Color(0xFF111111), Offset(leftC.x, leftC.y + r), Offset(rightC.x, rightC.y + r), strokeWidth = 6f)
            }
            Text(
                text = track.title.uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                color = Color(0xFF111111),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BoomboxBrutalStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val bass = if (isPlaying) telemetry.bassEnergy.coerceIn(0f, 1f) else 0f
    OrngCard(containerColor = Color(0xFFFF85C8), modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                OrngPillBadge(text = "GHETTOBLASTER 1986", bgColor = Color(0xFF111111), contentColor = Color(0xFFCCFF00), useMono = true)
                OrngPillBadge(text = "BASS ${(bass * 100).toInt()}%", bgColor = Color(0xFFFFD84D), contentColor = Color(0xFF111111), useMono = true)
            }
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(2) { idx ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF15151B))
                            .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val r = size.minDimension * (0.34f + bass * 0.1f)
                            drawCircle(Color(0xFF282833), r, center)
                            drawCircle(if (idx == 0) Color(0xFFCCFF00) else Color(0xFF7CD4FF), r, center, style = Stroke(6f))
                            drawCircle(Color(0xFF111111), r * 0.45f, center)
                        }
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF111111))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GenerativeAlbumCover(track = track, size = 38.dp, cornerRadius = 6.dp)
                Text(track.title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black), color = Color(0xFFCCFF00), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun DrumMachineBrutalStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    bpm: Int,
    modifier: Modifier = Modifier
) {
    var step by remember { mutableIntStateOf(0) }
    LaunchedEffect(isPlaying, bpm) {
        while (isPlaying) {
            step = (step + 1) % 16
            delay((60_000L / (bpm.coerceIn(60, 200) * 4)).coerceIn(70L, 400L))
        }
    }
    val padColors = listOf(Color(0xFFCCFF00), Color(0xFFFF9DE2), Color(0xFF7CD4FF), Color(0xFFFFD84D))
    OrngCard(containerColor = Color(0xFF1C1C24), modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                OrngPillBadge(text = "MPC-16 BRUTAL SAMPLER", bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF111111), useMono = true)
                OrngPillBadge(text = if (isPlaying) "STEP ${step + 1}/16" else "STOPPED", bgColor = Color(0xFFC7B8FF), contentColor = Color(0xFF111111), useMono = true)
            }
            Column(modifier = Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (r in 0 until 4) {
                    Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (c in 0 until 4) {
                            val idx = r * 4 + c
                            val lit = isPlaying && (idx == step || (telemetry.bassEnergy > 0.55f && idx == (step + 4) % 16))
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (lit) padColors[r] else Color(0xFF2C2C38))
                                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "P${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                    color = if (lit) Color(0xFF111111) else Color(0xFF9EA2B3)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CrtMonitorBrutalStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    bpm: Int,
    modifier: Modifier = Modifier
) {
    val loudness = if (isPlaying) ((telemetry.bassEnergy + telemetry.midEnergy + telemetry.trebleEnergy) / 3f).coerceIn(0f, 1f) else 0f
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying, bpm) {
        while (isPlaying) {
            phase += 0.016f * (bpm / 60f) * 5f
            delay(16L)
        }
    }
    OrngCard(containerColor = Color(0xFFD9D6CC), modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                OrngPillBadge(text = "CRT-90 PHOSPHOR", bgColor = Color(0xFF111111), contentColor = Color(0xFF4BE3B0), useMono = true)
                OrngPillBadge(text = "${track.codec.uppercase()} · ${track.bpm} BPM", bgColor = Color(0xFF4BE3B0), contentColor = Color(0xFF111111), useMono = true)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF0A1F18))
                    .border(4.dp, Color(0xFF111111), RoundedCornerShape(22.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    for (y in 0 until size.height.toInt() step 10) {
                        drawLine(Color(0x224BE3B0), Offset(0f, y.toFloat()), Offset(size.width, y.toFloat()), strokeWidth = 2f)
                    }
                    val path = Path()
                    val cy = size.height / 2f
                    for (i in 0..44) {
                        val x = (i / 44f) * size.width
                        val y = cy + sin(phase + i * 0.42f) * (if (isPlaying) size.height * (0.1f + loudness * 0.32f) else 3f)
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(path, Color(0xFF4BE3B0), style = Stroke(width = 6f, cap = StrokeCap.Round))
                }
            }
        }
    }
}

@Composable
private fun PowerampMenuTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    OrngCard(containerColor = tokens.palette.surface, onClick = onClick, modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = label, tint = tokens.palette.ink, modifier = Modifier.size(22.dp))
            Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink, maxLines = 1)
        }
    }
}

@Composable
private fun PowerampMenuRowTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    OrngCard(containerColor = tokens.palette.surface2, onClick = onClick, modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tokens.palette.accent, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppleMusicFullScreenDeck(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    volume: Float,
    activeLyricLine: String,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenTrackMenu: () -> Unit,
    onOpenSkinPicker: () -> Unit,
    onCollapse: () -> Unit,
    onSwitchToStage: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val artSeed = AlbumArtPastelExtractor.hexToColor(track?.artSeedColorHex ?: "#A6286B", Color(0xFFA6286B))
    val artAccent = AlbumArtPastelExtractor.hexToColor(track?.artAccentColorHex ?: "#5B1A42", Color(0xFF5B1A42))
    val progress = (positionMs.toFloat() / durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
    val remainingMs = (durationMs - positionMs).coerceAtLeast(0L)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        artSeed.copy(alpha = 0.96f),
                        artAccent.copy(alpha = 0.94f),
                        Color(0xFF2B1020)
                    )
                )
            )
    ) {
        if (!track?.artUri.isNullOrBlank()) {
            AsyncImage(
                model = track?.artUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(46.dp)
                    .alpha(0.46f)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.14f),
                                Color.Black.copy(alpha = 0.34f),
                                Color.Black.copy(alpha = 0.65f)
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.48f))
                        .bouncyClick { onCollapse() }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .testTag("np_collapse_button")
                            .bouncyClick { onCollapse() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Collapse", tint = Color.White)
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                GenerativeAlbumCover(
                    track = track,
                    size = 310.dp,
                    cornerRadius = 18.dp,
                    modifier = Modifier
                        .fillMaxSize(0.94f)
                        .combinedClickable(
                            onClick = { onOpenSkinPicker() },
                            onLongClick = { onOpenTrackMenu() }
                        )
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = {},
                            onLongClick = { onOpenTrackMenu() }
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track?.title ?: "No Track Loaded",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 21.sp
                            ),
                            color = Color.White,
                            maxLines = 1,
                            modifier = Modifier.basicMarquee()
                        )
                        Text(
                            text = track?.artist ?: "Import audio from Library",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f))
                            .bouncyClick { onToggleFavorite() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (track?.isFavorite == true) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = "Favorite",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Slider(
                        value = progress,
                        onValueChange = { frac -> onSeekMs((frac * durationMs).toLong()) },
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color.White.copy(alpha = 0.92f),
                            inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                        ),
                        modifier = Modifier.fillMaxWidth().height(22.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatDurationMs(positionMs),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                            color = Color.White.copy(alpha = 0.76f)
                        )
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.White.copy(alpha = 0.18f))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(RetroMuseIcons.LosslessWave, contentDescription = null, tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(13.dp))
                            Text(
                                text = if ((track?.codec ?: "").contains("FLAC", ignoreCase = true) || (track?.codec ?: "").contains("WAV", ignoreCase = true)) {
                                    "Hi-Res Lossless"
                                } else "Lossless",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }
                        Text(
                            text = "-${formatDurationMs(remainingMs)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                            color = Color.White.copy(alpha = 0.76f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onPrev, modifier = Modifier.size(54.dp).testTag("np_prev_btn")) {
                        Icon(RetroMuseIcons.SkipPrevTwin, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(34.dp))
                    }
                    IconButton(onClick = onTogglePlay, modifier = Modifier.size(64.dp).testTag("np_play_pause_btn")) {
                        Icon(
                            imageVector = if (isPlaying) RetroMuseIcons.PauseSolid else RetroMuseIcons.PlaySolid,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                    IconButton(onClick = onNext, modifier = Modifier.size(54.dp).testTag("np_next_btn")) {
                        Icon(RetroMuseIcons.SkipNextTwin, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(34.dp))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.VolumeDown, contentDescription = null, tint = Color.White.copy(alpha = 0.72f), modifier = Modifier.size(18.dp))
                    Slider(
                        value = volume.coerceIn(0f, 1f),
                        onValueChange = onVolumeChange,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color.White.copy(alpha = 0.88f),
                            inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                        ),
                        modifier = Modifier.weight(1f).height(20.dp)
                    )
                    Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = Color.White.copy(alpha = 0.72f), modifier = Modifier.size(18.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onOpenLyrics, modifier = Modifier.minimumInteractiveComponentSize().testTag("player_mode_lyrics")) {
                        Icon(RetroMuseIcons.LyricsQuote, contentDescription = "Synced Lyrics", tint = Color.White.copy(alpha = 0.90f), modifier = Modifier.size(22.dp))
                    }
                    IconButton(onClick = onOpenSkinPicker, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(RetroMuseIcons.AudioOutputCast, contentDescription = "Player Skins & Output", tint = Color.White.copy(alpha = 0.90f), modifier = Modifier.size(22.dp))
                    }
                    IconButton(onClick = onOpenQueue, modifier = Modifier.minimumInteractiveComponentSize().testTag("open_queue_button")) {
                        Icon(RetroMuseIcons.QueueStack, contentDescription = "Playing Queue", tint = Color.White.copy(alpha = 0.90f), modifier = Modifier.size(22.dp))
                    }
                }
            }
        }
    }
}
