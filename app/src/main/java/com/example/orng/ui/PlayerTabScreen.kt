package com.example.orng.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import com.example.orng.lyrics.LyricsTranslator
import com.example.orng.online.AdFreeYouTubeVideoStage
import com.example.orng.online.ArtistBioInfo
import com.example.orng.online.BounzeOnlineService
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.ui.draw.blur
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.example.orng.PlaybackUiState
import com.example.orng.audio.AudioTelemetry
import com.example.orng.companion.AutoPlayCartoonTheater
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
import androidx.compose.ui.graphics.graphicsLayer
import com.example.orng.visualizer.RetroD3VisualizerStage
import com.example.orng.visualizer.VisualizerCanvas
import com.example.orng.visualizer.VisualizerConfig
import com.example.orng.visualizer.liquidGlassVisualizer
import com.example.ui.theme.AlbumArtPastelExtractor
import com.example.ui.theme.LocalOrngTokens
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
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
    var kineticPosterMode by remember { mutableStateOf(false) }
    var beatBorderPulseEnabled by remember { mutableStateOf(true) }
    var showKaraokeSlider by remember { mutableStateOf(false) }
    var showLyricsSourceDrawer by remember { mutableStateOf(false) }
    var showMoreLyricsSources by remember { mutableStateOf(true) }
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
    var coverZoomMode by remember { mutableIntStateOf(0) } // 0 = FIT, 1 = FILL, 2 = CINEMA
    var pinchAccum by remember { mutableFloatStateOf(1f) }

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
    val progress = (playback.positionMs.toFloat() / playback.durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
    val abStartFrac = playback.abLoopStartMs?.let { it.toFloat() / playback.durationMs.coerceAtLeast(1L) }
    val abEndFrac = playback.abLoopEndMs?.let { it.toFloat() / playback.durationMs.coerceAtLeast(1L) }

    val visAlpha = when (settings.visualizerMode) {
        "FULL_BLEED" -> 0.88f
        "DIM" -> 0.34f
        else -> 0f
    }
    val visActive = settings.visualizerMode != "OFF" && settings.visualizerOnPlayer

    BackHandler(enabled = mode != "DECK") {
        mode = "DECK"
    }

    // Use edge-to-edge iOS Glass atmosphere whenever iOS Liquid Glass theme OR iOS Glass skin is active
    val isBlurredGlassStage = tokens.isIosGlass || (mode == "DECK" && settings.nowPlayingStageMode == "SKIN" && activeSkin == NowPlayingSkin.APPLE_GLASS)
    val stageInk = if (isBlurredGlassStage) Color.White else tokens.palette.ink
    val stageMuted = if (isBlurredGlassStage) Color.White.copy(alpha = 0.78f) else tokens.palette.inkMuted
    val rep = runCatching { RepeatModeState.valueOf(settings.repeatMode) }.getOrDefault(RepeatModeState.ALL)
    val isShuf = settings.shuffleMode != ShuffleModeState.OFF.name
    val ytVideoId = remember(track?.id) {
        track?.id?.takeIf { it.startsWith("yt_") }?.removePrefix("yt_")
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isBlurredGlassStage) Color(0xFF0E0D15) else tokens.palette.bg)
            .liquidGlassVisualizer(
                telemetry = telemetry,
                isPlaying = playback.isPlaying,
                enabled = visActive && mode == "DECK",
                intensity = if (settings.visualizerMode == "FULL_BLEED") 0.86f else 0.42f,
                reducedMotion = settings.reducedMotion
            )
    ) {
        // Alternating colored Neo-Brutalist squares pattern across Now Playing & Lyrics!
        if (!isBlurredGlassStage) {
            OrngBackdrop(modifier = Modifier.fillMaxSize()) {}
        }

        // Blurred vibrant artwork atmosphere ONLY when explicit iOS Glass skin is active
        if (isBlurredGlassStage && !track?.artUri.isNullOrBlank()) {
            AsyncImage(
                model = track?.artUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(46.dp)
                    .alpha(0.54f)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xAA0C0B14),
                                Color(0x880C0B14),
                                Color(0xE60C0B14)
                            )
                        )
                    )
            )
        }

        AnimatedVisibility(
            visible = visActive && mode == "DECK" && settings.nowPlayingStageMode == "VISUALIZER",
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(modifier = Modifier.fillMaxSize().alpha(visAlpha)) {
                VisualizerCanvas(
                    config = visConfig,
                    telemetry = telemetry,
                    isPlaying = playback.isPlaying,
                    reducedMotion = settings.reducedMotion,
                    bpm = track?.bpm ?: 96,
                    trackTitle = track?.title ?: ""
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. TOP BAR WITH SWIPE-DOWN-TO-MINIMIZE GESTURE: [Collapse]  Header  [Video] [Menu]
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
                        .border(if (isBlurredGlassStage) 1.dp else 2.dp, if (isBlurredGlassStage) Color.White.copy(alpha = 0.28f) else tokens.palette.ink, RoundedCornerShape(if (isBlurredGlassStage) 22.dp else 12.dp))
                        .testTag("np_collapse_button")
                        .bouncyClick { onCollapse() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Collapse player", tint = stageInk)
                }

                Text(
                    text = when (mode) {
                        "LYRICS" -> "LYRICS"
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

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (onToggleDarkMode != null) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(if (isBlurredGlassStage) 22.dp else 12.dp))
                                .background(
                                    when {
                                        isBlurredGlassStage -> Color.White.copy(alpha = 0.14f)
                                        isDarkTheme -> Color(0xFFFFD84D)
                                        else -> tokens.palette.surface
                                    }
                                )
                                .border(
                                    if (isBlurredGlassStage) 1.dp else 2.dp,
                                    if (isBlurredGlassStage) Color.White.copy(alpha = 0.28f) else tokens.palette.ink,
                                    RoundedCornerShape(if (isBlurredGlassStage) 22.dp else 12.dp)
                                )
                                .testTag("np_dark_mode_toggle")
                                .bouncyClick { onToggleDarkMode() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = if (isDarkTheme) "Switch to Light Mode" else "Switch to Dark Mode",
                                tint = if (!isBlurredGlassStage && isDarkTheme) Color(0xFF111111) else stageInk,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    val videoActive = mode == "VIDEO"
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(if (isBlurredGlassStage) 22.dp else 12.dp))
                            .background(
                                when {
                                    videoActive -> Color(0xFFCCFF00)
                                    isBlurredGlassStage -> Color.White.copy(alpha = 0.14f)
                                    else -> tokens.palette.surface
                                }
                            )
                            .border(
                                if (isBlurredGlassStage && !videoActive) 1.dp else 2.dp,
                                if (videoActive) Color(0xFF111111) else if (isBlurredGlassStage) Color.White.copy(alpha = 0.28f) else tokens.palette.ink,
                                RoundedCornerShape(if (isBlurredGlassStage) 22.dp else 12.dp)
                            )
                            .testTag("np_video_toggle")
                            .bouncyClick {
                                if (track == null) {
                                    onShowToast("Play a song first to watch its video")
                                } else {
                                    mode = if (videoActive) "DECK" else "VIDEO"
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.OndemandVideo,
                            contentDescription = "Watch music video",
                            tint = if (videoActive) Color(0xFF111111) else stageInk,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(if (isBlurredGlassStage) 22.dp else 12.dp))
                            .background(if (isBlurredGlassStage) Color.White.copy(alpha = 0.14f) else tokens.palette.surface)
                            .border(if (isBlurredGlassStage) 1.dp else 2.dp, if (isBlurredGlassStage) Color.White.copy(alpha = 0.28f) else tokens.palette.ink, RoundedCornerShape(if (isBlurredGlassStage) 22.dp else 12.dp))
                            .testTag("np_track_menu_btn")
                            .bouncyClick { showTrackMenuSheet = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Track options", tint = stageInk, modifier = Modifier.size(20.dp))
                    }
                }
            }

            // 1B. 1-TAP STAGE STYLE SELECTOR PILL (Opens 2-Column Neo-Brutal Grid Modal — Zero Horizontal Scroll!)
            if (mode == "DECK") {
                val activeStageLabel = when (settings.nowPlayingStageMode) {
                    "COVER" -> "BRUTAL COVER"
                    "ZINE_POSTER" -> "ZINE POSTER COLLAGE"
                    "DOT_MATRIX_SCOPE" -> "DOT-MATRIX SCOPE"
                    "CARTOON" -> "NEO-BRUTAL ART"
                    "VISUALIZER" -> "CANVAS VISUALIZER"
                    "RETRO_D3" -> "RETRO D3 VISUALIZER"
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
                            Icon(
                                Icons.Rounded.GridView,
                                contentDescription = "Choose stage style",
                                tint = pillInk,
                                modifier = Modifier.size(16.dp)
                            )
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
                            Icon(
                                Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = pillInk,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // 2. FLEXIBLE MAIN STAGE (Cover / Skins / Cartoon / Lyrics+Pronunciation+Translate+Karaoke / Ad-Free Video / Queue / Quick EQ / Info)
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
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // CURRENTLY PLAYING SONG BANNER ON TOP OF LYRICS + KINETIC POSTER TOGGLE
                            Box(modifier = Modifier.fillMaxWidth().padding(end = 3.dp, bottom = 3.dp)) {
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
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isBlurredGlassStage) Color.White.copy(alpha = 0.14f) else tokens.palette.surface)
                                        .border(
                                            if (isBlurredGlassStage) 1.dp else 2.2.dp,
                                            if (isBlurredGlassStage) Color.White.copy(alpha = 0.28f) else tokens.palette.ink,
                                            RoundedCornerShape(14.dp)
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
                                            text = track?.artist ?: "Tap Library or YouTube Music",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = stageMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BrutalMechanicalButton(
                                        onClick = { kineticPosterMode = !kineticPosterMode },
                                        containerColor = if (kineticPosterMode) Color(0xFFCCFF00) else Color(0xFFFFD84D),
                                        shadowOffset = 2.dp,
                                        cornerRadius = 9.dp,
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 9.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("lyrics_poster_toggle")
                                    ) {
                                        Text(
                                            text = if (kineticPosterMode) "LIST" else "POSTER",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 9.5.sp
                                            ),
                                            color = Color(0xFF111111)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(if (track?.isFavorite == true) Color(0xFFFF9DE2) else tokens.palette.surface2)
                                            .border(2.dp, tokens.palette.ink, RoundedCornerShape(9.dp))
                                            .bouncyClick {
                                                if (track != null) {
                                                    sparkleBurstKey++
                                                    onToggleFavorite(track)
                                                    onTriggerSlapStamp(if (track.isFavorite) "UNLIKED" else "LIKED!", Color(0xFFFF9DE2))
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            if (track?.isFavorite == true) Icons.Rounded.Check else Icons.Rounded.Add,
                                            contentDescription = "Favorite track",
                                            tint = if (track?.isFavorite == true) Color(0xFF111111) else tokens.palette.ink,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                                if (showLyricsSourceDrawer) {
                                // Full Neo-Brutalist Lyrics Source, Style & Translation Drawer
                                Box(modifier = Modifier.fillMaxSize().padding(end = 4.dp, bottom = 4.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .offset(x = 4.dp, y = 4.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(tokens.palette.ink)
                                    )
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(tokens.palette.surface)
                                            .border(2.6.dp, tokens.palette.ink, RoundedCornerShape(16.dp))
                                            .padding(14.dp)
                                            .verticalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "LYRICS ENGINE",
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontFamily = tokens.displayFont,
                                                    fontWeight = FontWeight.Black
                                                ),
                                                color = tokens.palette.ink
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .background(Color(0xFFFFD84D))
                                                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                                                    .bouncyClick { showLyricsSourceDrawer = false },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Rounded.Close, contentDescription = "Close source drawer", tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                                            }
                                        }

                                        Text(
                                            "PROVIDERS",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp),
                                            color = tokens.palette.inkMuted
                                        )

                                        val primaryProviders = listOf(LyricsProvider.APPLE_MUSIC, LyricsProvider.LYRICS_OVH)
                                        val moreProviders = listOf(
                                            LyricsProvider.BETTER_LYRICS,
                                            LyricsProvider.LRCLIB,
                                            LyricsProvider.NETEASE,
                                            LyricsProvider.KUGOU
                                        )

                                        @Composable
                                        fun ProviderRow(p: LyricsProvider) {
                                            val isActive = lyricsFetchStatus.lastProviderUsed == p || settings.preferredLyricsProviderId == p.id
                                            val statusLabel = when {
                                                lyricsFetchStatus.isLoading && lyricsFetchStatus.activeProvider == p -> "Searching..."
                                                lyricsFetchStatus.lastProviderUsed == p && parsedLyrics.isSynced -> "Synced"
                                                lyricsFetchStatus.lastProviderUsed == p && parsedLyrics.lines.isNotEmpty() -> "Loaded"
                                                else -> "Fetch"
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(if (isActive) Color(0xFFCCFF00) else tokens.palette.surface2)
                                                    .border(2.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                                                    .bouncyClick {
                                                        onSelectLyricsProviderAndFetch(p, track?.title, track?.artist)
                                                        showLyricsSourceDrawer = false
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    p.label,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                                    color = if (isActive) Color(0xFF111111) else tokens.palette.ink
                                                )
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                    Text(
                                                        statusLabel.uppercase(),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                                        color = if (isActive) Color(0xFF111111) else tokens.palette.inkMuted
                                                    )
                                                    if (isActive) {
                                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                                    }
                                                }
                                            }
                                        }

                                        primaryProviders.forEach { ProviderRow(it) }

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .bouncyClick { showMoreLyricsSources = !showMoreLyricsSources }
                                                .padding(horizontal = 4.dp, vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("MORE PROVIDERS", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.inkMuted)
                                            Icon(
                                                if (showMoreLyricsSources) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                contentDescription = null,
                                                tint = tokens.palette.ink
                                            )
                                        }
                                        if (showMoreLyricsSources) {
                                            moreProviders.forEach { ProviderRow(it) }
                                        }

                                        Text(
                                            "STYLE",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp),
                                            color = tokens.palette.inkMuted
                                        )
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            listOf("ANIMATED" to "BOUNCY FOCUS", "CLASSIC" to "CLASSIC CARDS").forEach { (stKey, stLabel) ->
                                                val sel = settings.lyricsStyleMode == stKey
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(if (sel) Color(0xFFFF9DE2) else tokens.palette.surface2)
                                                        .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                                                        .bouncyClick { onUpdateLyricsStyle(stKey) }
                                                        .padding(vertical = 10.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        stLabel,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                                        color = if (sel) Color(0xFF111111) else tokens.palette.ink
                                                    )
                                                }
                                            }
                                        }

                                        Text(
                                            "TRANSLATION TARGET",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp),
                                            color = tokens.palette.inkMuted
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            LyricsTranslator.targetLanguages.take(5).forEach { lang ->
                                                val sel = settings.lyricsTranslationTargetLang == lang.code
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(if (sel) Color(0xFF00E5FF) else tokens.palette.surface2)
                                                        .border(2.dp, tokens.palette.ink, RoundedCornerShape(8.dp))
                                                        .bouncyClick {
                                                            onTranslateLyrics(lang.code)
                                                            showTranslation = true
                                                            showLyricsSourceDrawer = false
                                                        }
                                                        .padding(vertical = 8.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        lang.code.uppercase(),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                                        color = if (sel) Color(0xFF111111) else tokens.palette.ink
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else if (parsedLyrics.lines.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(end = 60.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    OrngCard(containerColor = Color(0xFFFFD84D)) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = if (lyricsFetchStatus.isLoading) lyricsFetchStatus.message else "NO LYRICS LOADED YET",
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontFamily = tokens.displayFont,
                                                    fontWeight = FontWeight.Black
                                                ),
                                                color = Color(0xFF111111),
                                                textAlign = TextAlign.Center
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(Color(0xFF111111))
                                                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                                        .bouncyClick { onSelectLyricsProviderAndFetch(LyricsProvider.AUTO, track?.title, track?.artist) }
                                                        .padding(horizontal = 14.dp, vertical = 9.dp)
                                                ) {
                                                    Text("AUTO-FETCH", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black), color = Color(0xFFCCFF00))
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(Color.White)
                                                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                                        .bouncyClick { showLyricsSourceDrawer = true }
                                                        .padding(horizontal = 14.dp, vertical = 9.dp)
                                                ) {
                                                    Text("SOURCES", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black), color = Color(0xFF111111))
                                                }
                                            }
                                        }
                                    }
                                }
                            } else if (kineticPosterMode) {
                                // BRUTALIST KINETIC LYRIC POSTER MODE (Full-Screen Swiss Typography Poster)
                                KineticLyricPosterView(
                                    lines = parsedLyrics.lines,
                                    pronunciationLines = parsedPronunciation.lines,
                                    activeIndex = activeLyricIdx,
                                    showPronunciation = showPronunciation,
                                    showTranslation = showTranslation,
                                    bassEnergy = if (playback.isPlaying) telemetry.bassEnergy else 0f,
                                    onSeekMs = onSeekMs,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                // CLEAN SYNCED LYRICS CARDS
                                LazyColumn(
                                    state = lyricsListState,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(end = 60.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    itemsIndexed(parsedLyrics.lines) { idx, line ->
                                        val isCurrent = idx == activeLyricIdx
                                        val animatedMode = settings.lyricsStyleMode != "CLASSIC"
                                        val pronLine = parsedPronunciation.lines.getOrNull(idx)?.text
                                            ?: parsedPronunciation.lines.firstOrNull { kotlin.math.abs(it.timestampMs - line.timestampMs) < 900L }?.text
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
                                                    .padding(horizontal = 13.dp, vertical = if (isCurrent) 12.dp else 9.dp),
                                                verticalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Text(
                                                    text = line.text,
                                                    style = MaterialTheme.typography.titleLarge.copy(
                                                        fontFamily = tokens.displayFont,
                                                        fontWeight = if (isCurrent) FontWeight.Black else FontWeight.Bold,
                                                        fontSize = if (isCurrent && animatedMode) (settings.lyricsFontSizeSp + 2f).sp else (settings.lyricsFontSizeSp - 2f).coerceAtLeast(15f).sp,
                                                        lineHeight = (settings.lyricsFontSizeSp + 6f).sp
                                                    ),
                                                    color = primaryInk
                                                )
                                                // Sing-Along Phonetic Pronunciation Line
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
                                                // Translation Line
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
                                                            style = MaterialTheme.typography.bodySmall.copy(
                                                                fontWeight = FontWeight.Bold
                                                            ),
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

                            // RIGHT-SIDE NEO-BRUTALIST 4-BUTTON ACTION RAIL:
                            // [Source ❞] · [Sing-Along PRON] · [Translate 文A] · [Karaoke 🎤 Expandable Vertical Slider]
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(bottom = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (showKaraokeSlider) {
                                    Box(
                                        modifier = Modifier
                                            .width(48.dp)
                                            .height(170.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(tokens.palette.surface)
                                            .border(2.6.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
                                            .pointerInput(Unit) {
                                                detectVerticalDragGestures { change, _ ->
                                                    change.consume()
                                                    val frac = 1f - (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                    onKaraokeChange(frac)
                                                }
                                            }
                                            .bouncyClick { showKaraokeSlider = false }
                                            .testTag("lyrics_karaoke_slider"),
                                        contentAlignment = Alignment.BottomCenter
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .fillMaxSize(settings.karaokeStrength.coerceIn(0.08f, 1f))
                                                .align(Alignment.BottomCenter)
                                                .background(Color(0xFFCCFF00))
                                        )
                                        Column(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .padding(bottom = 10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                "${(settings.karaokeStrength * 100).toInt()}%",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Black),
                                                color = if (settings.karaokeStrength > 0.25f) Color(0xFF111111) else tokens.palette.ink
                                            )
                                            Icon(
                                                Icons.Rounded.Mic,
                                                contentDescription = "Close Karaoke Slider",
                                                tint = if (settings.karaokeStrength > 0.25f) Color(0xFF111111) else tokens.palette.ink,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                } else {
                                    @Composable
                                    fun BrutalRailBtn(
                                        bg: Color,
                                        fg: Color,
                                        tag: String,
                                        onClick: () -> Unit,
                                        content: @Composable () -> Unit
                                    ) {
                                        Box(modifier = Modifier.padding(end = 2.dp, bottom = 2.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(46.dp)
                                                    .offset(x = 2.dp, y = 2.dp)
                                                    .clip(RoundedCornerShape(11.dp))
                                                    .background(tokens.palette.ink)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(46.dp)
                                                    .clip(RoundedCornerShape(11.dp))
                                                    .background(bg)
                                                    .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(11.dp))
                                                    .bouncyClick { onClick() }
                                                    .testTag(tag),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                content()
                                            }
                                        }
                                    }

                                    // 1. Source Drawer (❞)
                                    BrutalRailBtn(
                                        bg = if (showLyricsSourceDrawer) Color(0xFFCCFF00) else tokens.palette.surface,
                                        fg = if (showLyricsSourceDrawer) Color(0xFF111111) else tokens.palette.ink,
                                        tag = "lyrics_source_btn",
                                        onClick = { showLyricsSourceDrawer = !showLyricsSourceDrawer }
                                    ) {
                                        Icon(
                                            Icons.Rounded.FormatQuote,
                                            contentDescription = "Lyrics Sources",
                                            tint = if (showLyricsSourceDrawer) Color(0xFF111111) else tokens.palette.ink,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    // 2. Sing-Along Pronunciation / Romanization (Clean icon-only matching rail)
                                    val pronActive = showPronunciation && parsedPronunciation.lines.isNotEmpty()
                                    BrutalRailBtn(
                                        bg = if (pronActive) Color(0xFFC7B8FF) else tokens.palette.surface,
                                        fg = if (pronActive) Color(0xFF111111) else tokens.palette.ink,
                                        tag = "lyrics_pronunciation_btn",
                                        onClick = {
                                            if (parsedPronunciation.lines.isEmpty()) {
                                                showPronunciation = true
                                                onTogglePronunciation(true)
                                                onGeneratePronunciation()
                                            } else {
                                                val next = !showPronunciation
                                                showPronunciation = next
                                                onTogglePronunciation(next)
                                            }
                                        }
                                    ) {
                                        Icon(
                                            Icons.Rounded.RecordVoiceOver,
                                            contentDescription = "Sing-Along Pronunciation",
                                            tint = if (pronActive) Color(0xFF111111) else tokens.palette.ink,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    // 3. Translate Non-English Lyrics (文A)
                                    val transActive = showTranslation && parsedLyrics.lines.any { it.translation.isNotBlank() }
                                    BrutalRailBtn(
                                        bg = if (transActive) Color(0xFFFFD84D) else tokens.palette.surface,
                                        fg = if (transActive) Color(0xFF111111) else tokens.palette.ink,
                                        tag = "lyrics_translate_btn",
                                        onClick = {
                                            if (parsedLyrics.lines.none { it.translation.isNotBlank() }) {
                                                showTranslation = true
                                                onTranslateLyrics(settings.lyricsTranslationTargetLang)
                                            } else {
                                                showTranslation = !showTranslation
                                            }
                                        }
                                    ) {
                                        Icon(
                                            Icons.Rounded.Translate,
                                            contentDescription = "Translate Lyrics",
                                            tint = if (transActive) Color(0xFF111111) else tokens.palette.ink,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    // 4. Live Karaoke Vocal Remover Slider (🎤)
                                    val karaokeActive = settings.karaokeStrength > 0.05f
                                    BrutalRailBtn(
                                        bg = if (karaokeActive) Color(0xFFFF9DE2) else tokens.palette.surface,
                                        fg = if (karaokeActive) Color(0xFF111111) else tokens.palette.ink,
                                        tag = "lyrics_karaoke_btn",
                                        onClick = { showKaraokeSlider = true }
                                    ) {
                                        Icon(
                                            Icons.Rounded.Mic,
                                            contentDescription = "Karaoke Vocal Control",
                                            tint = if (karaokeActive) Color(0xFF111111) else tokens.palette.ink,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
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
                                    itemsIndexed(playback.queue) { idx, qTrack ->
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
                        val isOriginalPreset = kotlin.math.abs(settings.playbackSpeed - 1.0f) < 0.03f &&
                            kotlin.math.abs(settings.pitchShiftSemitones) < 0.2f &&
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

                                // LIVE TWIN ANALOG VU NEEDLE METER
                                AnalogVuNeedleMeter(
                                    leftLevel = telemetry.leftVu,
                                    rightLevel = telemetry.rightVu,
                                    isClipping = telemetry.isClipping,
                                    isPlaying = playback.isPlaying
                                )

                                // HEAVY FLIP-UP HARDWARE TOGGLE SWITCHES WITH GLOWING LEDS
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

                                // 2x2 CHUNKY NOTCHED ROTARY SYNTH KNOBS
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

                                // SPRING-LOADED MILLIMETER TICK-MARK FADER FOR KARAOKE VOCAL ISOLATION
                                BrutalMillimeterFader(
                                    label = "KARAOKE VOCAL FADER",
                                    valueText = "${(settings.karaokeStrength * 100).toInt()}%",
                                    value = settings.karaokeStrength.coerceIn(0f, 1f),
                                    valueRange = 0f..1f,
                                    onValueChange = onKaraokeChange,
                                    accentColor = Color(0xFFFF9DE2)
                                )

                                // Sleep Timer row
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
                                            (mins > 0 && sleepTimerRemainingSec > 0 && kotlin.math.abs(sleepTimerRemainingSec - mins * 60) < 65)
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
                                // Track Header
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

                                // SINGLE DEDUPLICATED AUDIO SPEC BAR (Never two sets of 24-bit!)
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

                                    // COMPLETE MUSIC CREDITS & METADATA TABLE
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

                                    // Online Artist Biography Card (loaded automatically)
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

                                    // Action Buttons (No squished words!)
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
                                                "FETCH CREDITS ONLINE (ISRC · PRODUCER · LABEL)",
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
                        // COVER / RETRO D3 / SKINS / CARTOON STAGE with Swipe Left/Right Skip + Swipe Down Collapse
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
                                    OrngCard(
                                        containerColor = Color(0xFFFFD84D),
                                        onClick = onOpenLibrary
                                    ) {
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
                                settings.nowPlayingStageMode == "CARTOON" -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(end = if (isBlurredGlassStage) 0.dp else 5.dp, bottom = if (isBlurredGlassStage) 0.dp else 5.dp)
                                    ) {
                                        if (!isBlurredGlassStage) {
                                            Box(
                                                modifier = Modifier
                                                    .matchParentSize()
                                                    .offset(x = 5.dp, y = 5.dp)
                                                    .clip(RoundedCornerShape(18.dp))
                                                    .background(tokens.palette.ink)
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(18.dp))
                                                .border(2.6.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
                                        ) {
                                            AutoPlayCartoonTheater(
                                                isPlayingAudio = playback.isPlaying,
                                                beatPulse = telemetry.beatPulse,
                                                autoPlayDefault = true,
                                                trackTitle = track.title,
                                                compactMode = false,
                                                fillStage = true,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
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
                                    // STRICT SQUARE Brutal Cover Stage (never crops vertically!) + Pinch-to-Zoom modes (FIT / FILL / CINEMA)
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
                                                    .border(
                                                        livePulseBorder,
                                                        livePulseBorderColor,
                                                        RoundedCornerShape(coverRadius)
                                                    )
                                                    .bouncyClick {
                                                        if (activeLyricLine.isNotBlank()) mode = "LYRICS"
                                                        else showStageGridSheet = true
                                                    }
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
                                                // Top Stamp Row: Codec + BPM + Zoom cycle + Offline Save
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

            // 3. TRACK TITLE PILL CARD (Hidden in INFO & LYRICS modes so Lyrics keeps song banner on TOP!)
            if (mode != "INFO" && mode != "LYRICS") {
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
                                text = track?.artist ?: "Tap Library or YouTube Music",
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

            // 3B. KINETIC MARQUEE CODEC SPEC TICKER (Bass-Reactive)
            if (track != null && mode == "DECK") {
                val specLine = listOfNotNull(
                    track.codec.uppercase().takeIf { it.isNotBlank() },
                    "${track.bitDepth}-BIT",
                    "${(track.sampleRateHz / 1000)}KHZ",
                    "${track.bitrateKbps} KBPS",
                    "${track.bpm} BPM",
                    if (track.id.startsWith("yt_")) "YOUTUBE AUDIO" else "LOCAL MASTER"
                ).joinToString("  •  ")
                BrutalMarqueeTicker(
                    text = specLine,
                    bassPulse = if (playback.isPlaying) telemetry.bassEnergy else 0f,
                    bgColor = if (isBlurredGlassStage) Color(0xCC111111) else Color(0xFF111111),
                    textColor = Color(0xFFCCFF00)
                )
            }

            // 4. MAGNETIC SNAP & ELASTIC BRUTALIST SCRUBBER BAR
            BrutalElasticScrubber(
                positionMs = playback.positionMs,
                durationMs = playback.durationMs,
                snapPointsMs = bookmarks.map { it.positionMs },
                isBlurredGlassStage = isBlurredGlassStage,
                onScrubbingChanged = onScrubbingChanged,
                onSeekMs = onSeekMs
            )

            // 5. BOLD MECHANICAL KEYCAP TRANSPORT ROW: [Shuffle] [Prev] [BIG PLAY] [Next] [Repeat]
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
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                    modifier = Modifier.size(56.dp).testTag("np_prev_btn")
                ) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = stageInk, modifier = Modifier.size(28.dp))
                }

                // Hero Play / Pause Mechanical Keycap Button
                BrutalMechanicalButton(
                    onClick = {
                        sparkleBurstKey++
                        onTogglePlay()
                    },
                    containerColor = Color(0xFFCCFF00),
                    borderColor = Color(0xFF111111),
                    shadowOffset = 5.dp,
                    cornerRadius = 999.dp,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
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
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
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

            // 6. NEO-BRUTALIST SHADOWED 5-ICON BOTTOM DOCK:
            // [Cover Disc] · [Lyrics Aa] · [Queue] · [EQ Sliders] · [Track Info]
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp)
                    .padding(end = 3.dp, bottom = 3.dp)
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
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isBlurredGlassStage) Color.White.copy(alpha = 0.12f) else tokens.palette.surface)
                        .border(2.4.dp, if (isBlurredGlassStage) Color.White.copy(alpha = 0.28f) else tokens.palette.ink, RoundedCornerShape(16.dp))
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

    // POWERAMP TRACK ACTION SHEET (⋮) matching screenshot 004945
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

                // 3-Button Row: Delete | Add to Playlist | Album Art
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
                        icon = Icons.Rounded.Album,
                        label = "Album Art",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            showTrackMenuSheet = false
                            onEditTags(track)
                        }
                    )
                }

                // 2-Column Grid matching Poweramp screenshot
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

                // Clean 2-Row Action Footer — Zero Word Cuts (No "Setting\ns"!)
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

    // DOCKED NEO-BRUTALIST INFO / CREDITS BOTTOM SHEET (No floating cropped AlertDialog!)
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
                    NeoBrutalCircleButton(
                        bgColor = tokens.palette.surface,
                        onClick = { showInfoTagsDialog = false }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close info",
                            tint = tokens.palette.ink,
                            modifier = Modifier.size(20.dp)
                        )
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
                                Text(st.label, style = MaterialTheme.typography.titleMedium, color = tokens.palette.ink)
                                Text(st.subtitle, style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                            }
                            OrngPillBadge(text = if (isSelected) "Active" else "Use")
                        }
                    }
                }
                Text("Visual Deck Skins (12)", style = MaterialTheme.typography.titleMedium, color = tokens.palette.ink)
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
                                    Text(skin.label, style = MaterialTheme.typography.labelLarge, color = tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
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

    // 2-COLUMN NEO-BRUTALIST STAGE & VISUALIZER PICKER SHEET (Replaces Horizontal Scroll Ribbon!)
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
                StageGridItem("zine_poster", "Zine Poster Collage", "RISOGRAPH", "ZINE_POSTER", null, Color(0xFFFF9DE2)),
                StageGridItem("dot_scope", "Dot-Matrix Scope", "TE LED RACK", "DOT_MATRIX_SCOPE", null, Color(0xFF00E5FF)),
                StageGridItem("retro_d3", "Retro D3 Visualizer", "LIVE D3.JS", "RETRO_D3", null, Color(0xFFFFD84D)),
                StageGridItem("vinyl", "Vinyl Turntable", "SLEEVE + DISC", "SKIN", NowPlayingSkin.VINYL_TURNTABLE.id, Color(0xFFFF9DE2)),
                StageGridItem("cd", "CD Discman", "ART PRINT CD", "SKIN", NowPlayingSkin.CD_DISCMAN.id, Color(0xFFC7B8FF)),
                StageGridItem("ipod", "iPod Classic", "CLICK WHEEL", "SKIN", NowPlayingSkin.IPOD_CLASSIC.id, Color(0xFFA8F5D4)),
                StageGridItem("cassette", "Transparent Cassette", "J-CARD + VU", "SKIN", NowPlayingSkin.CASSETTE_DECK.id, Color(0xFFFFB58A)),
                StageGridItem("minidisc", "Hi-Res MiniDisc", "OPTICAL MD", "SKIN", NowPlayingSkin.MINIDISC.id, Color(0xFF8BE5C9)),
                StageGridItem("cartoon", "Neo-Brutal Art", "ZINE STAGE", "CARTOON", null, Color(0xFFFFE14D)),
                StageGridItem("y2k", "Y2K Desktop", "RETRO POPUP", "SKIN", NowPlayingSkin.STATIONERY.id, Color(0xFFD8B4FE)),
                StageGridItem("book", "Photobook", "SPREAD VIEW", "SKIN", NowPlayingSkin.BOOK_SPREAD.id, Color(0xFFFDE68A)),
                StageGridItem("coverflow", "Vinyl Coverflow", "3D STACK", "SKIN", NowPlayingSkin.COVERFLOW_VINYL.id, Color(0xFF93C5FD)),
                StageGridItem("poster", "Editorial Poster", "ZINE PRINT", "SKIN", NowPlayingSkin.EDITORIAL.id, Color(0xFFFDA4AF)),
                StageGridItem("glass", "iOS Liquid Glass", "EDGE-TO-EDGE", "SKIN", NowPlayingSkin.APPLE_GLASS.id, Color(0xFFE0E7FF)),
                StageGridItem("vis", "Canvas Visualizer", "FULL BLEED", "VISUALIZER", null, Color(0xFFBEF264))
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
                            "Tap any deck, hardware player, or live visualizer",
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
                            val isSelected = when (item.stageMode) {
                                "COVER" -> settings.nowPlayingStageMode == "COVER"
                                "ZINE_POSTER" -> settings.nowPlayingStageMode == "ZINE_POSTER"
                                "DOT_MATRIX_SCOPE" -> settings.nowPlayingStageMode == "DOT_MATRIX_SCOPE"
                                "RETRO_D3" -> settings.nowPlayingStageMode == "RETRO_D3"
                                "CARTOON" -> settings.nowPlayingStageMode == "CARTOON"
                                "VISUALIZER" -> settings.nowPlayingStageMode == "VISUALIZER"
                                else -> settings.nowPlayingStageMode == "SKIN" && settings.activeSkinId == item.skinId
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

@Composable
private fun PowerampRoundActionButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val bg = if (active) tokens.palette.cardHighlight else tokens.palette.surface
    val fg = if (active) Color(0xFF1A1526) else tokens.palette.ink
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(bg)
            .border(2.dp, tokens.palette.ink, CircleShape)
            .bouncyClick { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = fg, modifier = Modifier.size(22.dp))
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

/**
 * Full-bleed Apple Music iOS Now Playing deck with vibrant blurred artwork bleed,
 * bold left-aligned title/artist + favorite star & more buttons, thin translucent progress bar
 * with centered Lossless pill, clean twin-triangle transport buttons, volume bar, and bottom icons.
 */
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
                    .blur(40.dp)
                    .alpha(0.42f)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.14f),
                                Color.Black.copy(alpha = 0.34f),
                                Color.Black.copy(alpha = 0.62f)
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
            // Top iOS drag grabber + quick stage / deck switcher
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
                    horizontalArrangement = Arrangement.SpaceBetween,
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
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.16f))
                                .bouncyClick { onSwitchToStage("CARTOON") }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text("Cartoon", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.16f))
                                .bouncyClick { onOpenSkinPicker() }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text("Deck Style", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                        }
                    }
                }
            }

            // Full-bleed vibrant square album artwork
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
                    modifier = Modifier.fillMaxSize(0.94f)
                )
            }

            // Bottom Apple Music iOS controls block
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Title + Artist on left, Star + More buttons on right
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track?.artist ?: "Import audio from Library",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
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
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.18f))
                                .bouncyClick { onOpenTrackMenu() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "Track options", tint = Color.White, modifier = Modifier.size(19.dp))
                        }
                    }
                }

                // Thin Apple Music progress bar + timestamps + centered glossy Lossless badge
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
                            Icon(
                                imageVector = RetroMuseIcons.LosslessWave,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.92f),
                                modifier = Modifier.size(13.dp)
                            )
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

                // Twin-triangle Apple Music transport row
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

                // Apple Music volume bar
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

                // Bottom Apple Music icon trio: Lyrics Quote, Output/Deck Cast, Queue Stack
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

