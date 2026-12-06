package com.example.orng.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.VerticalSplit
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.PlaybackUiState
import com.example.orng.audio.AudioTelemetry
import com.example.orng.companion.CompanionUiSnapshot
import com.example.orng.data.AudioImporter
import com.example.orng.data.BookmarkEntity
import com.example.orng.data.LyricsEntity
import com.example.orng.data.NowPlayingSkin
import com.example.orng.data.OrngSettingsState
import com.example.orng.data.PlaylistEntity
import com.example.orng.data.RepeatModeState
import com.example.orng.data.SeekbarStyle
import com.example.orng.data.ShuffleModeState
import com.example.orng.data.StructuredTrackCredits
import com.example.orng.data.TrackEntity
import com.example.orng.data.VisualizerPresetEntity
import com.example.orng.lyrics.LrcParser
import com.example.orng.lyrics.LyricDisplayRule
import com.example.orng.lyrics.LyricsFetchStatus
import com.example.orng.lyrics.LyricsProvider
import com.example.orng.lyrics.LyricsTranslator
import com.example.orng.lyrics.ParsedLyrics
import com.example.orng.online.AdFreeYouTubeVideoStage
import com.example.orng.visualizer.RetroD3VisualizerStage
import com.example.orng.visualizer.VisualizerConfig
import com.example.orng.visualizer.liquidGlassVisualizer
import com.example.ui.theme.AlbumArtPastelExtractor
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.json.Json
import java.util.Locale
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private tailrec fun Context.findPlayerHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findPlayerHostActivity()
    else -> null
}

private data class PlayerVideoVectorBurst(
    val id: String = UUID.randomUUID().toString(),
    val icon: ImageVector,
    val badgeBg: Color,
    val horizontalBias: Float,
    val swayPx: Float,
    val rotationDeg: Float
)

/**
 * Unpacks both dedicated TrackEntity columns and any legacy packed credit tokens in linerNotes
 * so PlayerTabScreen INFO mode never compresses credits into the Notes row.
 */
private fun resolveDedicatedTrackCredits(track: TrackEntity): StructuredTrackCredits {
    val parsed = AudioImporter.parseStructuredCredits(track)
    var albumArtist = track.albumArtist.trim().ifBlank { parsed.albumArtist }
    var composer = track.composer.trim().ifBlank { parsed.composer }
    var producer = track.producer.trim().ifBlank { parsed.producer }
    var distributor = track.distributor.trim().ifBlank { parsed.distributor }
    var isrc = track.isrc.trim().ifBlank { parsed.isrc }
    var copyright = track.copyright.trim().ifBlank { parsed.copyright }
    var releaseDate = parsed.releaseDate.ifBlank { if (track.year > 1900) track.year.toString() else "" }
    val cleanNotes = mutableListOf<String>()

    val raw = track.linerNotes.trim()
    if (raw.isNotBlank()) {
        raw.split(Regex("""\s*(?:·|\||;|\r?\n)+\s*"""))
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .forEach { seg ->
                val colon = seg.indexOf(':')
                if (colon in 1..28) {
                    val key = seg.substring(0, colon).trim().lowercase(Locale.US)
                    val value = seg.substring(colon + 1).trim()
                    if (value.isNotBlank()) {
                        when (key) {
                            "album artist", "albumartist", "album_artist" -> if (albumArtist.isBlank() || albumArtist == track.artist) albumArtist = value
                            "composer", "writer", "writers", "songwriter", "lyricist", "composed by" -> if (composer.isBlank()) composer = value
                            "producer", "producers", "produced by", "engineer" -> if (producer.isBlank()) producer = value
                            "label", "record label", "distributor", "publisher", "organization" -> if (distributor.isBlank()) distributor = value
                            "isrc", "isrc code" -> if (isrc.isBlank()) isrc = value.uppercase(Locale.US)
                            "copyright", "(c)", "(p)" -> if (copyright.isBlank()) copyright = value
                            "release date", "date", "released", "year" -> if (releaseDate.isBlank() || releaseDate.length == 4) releaseDate = value
                            "notes", "note", "comment", "comments" -> cleanNotes.add(value)
                            else -> cleanNotes.add(seg)
                        }
                    }
                } else {
                    cleanNotes.add(seg)
                }
            }
    }

    return StructuredTrackCredits(
        albumArtist = albumArtist.ifBlank { track.artist },
        composer = composer,
        producer = producer,
        distributor = distributor,
        isrc = isrc,
        copyright = copyright,
        releaseDate = releaseDate,
        userNotes = cleanNotes.distinct().joinToString("\n")
    )
}

private fun resolveEffectivePlayerLyrics(
    lyricsEntity: LyricsEntity?,
    liveRadioLyrics: com.example.orng.lyrics.LiveRadioSyncedLyricsState,
    isRadioStream: Boolean,
    track: TrackEntity?
): LyricsEntity? {
    val uri = track?.uriString.orEmpty()
    val radioMatch = isRadioStream &&
        liveRadioLyrics.lrcText.isNotBlank() &&
        (liveRadioLyrics.streamUrl.isBlank() || liveRadioLyrics.streamUrl == uri)
    if (radioMatch && (lyricsEntity == null || lyricsEntity.lrcText.isBlank() || liveRadioLyrics.lrcText != lyricsEntity.lrcText)) {
        return LyricsEntity(
            trackId = track?.id ?: "stream_radio",
            lrcText = liveRadioLyrics.lrcText,
            isEnhanced = liveRadioLyrics.lrcText.contains("<") && liveRadioLyrics.lrcText.contains(">"),
            offsetMs = lyricsEntity?.offsetMs ?: 0L,
            translationText = liveRadioLyrics.translationText.ifBlank { lyricsEntity?.translationText.orEmpty() }
        )
    }
    return lyricsEntity
}

private fun buildPlayerTrackLangContext(
    track: TrackEntity?,
    isRadioStream: Boolean,
    liveRadioLyrics: com.example.orng.lyrics.LiveRadioSyncedLyricsState
): com.example.orng.lyrics.TrackLanguageContext {
    val effectiveArtist = if (isRadioStream && liveRadioLyrics.songArtist.isNotBlank()) liveRadioLyrics.songArtist else track?.artist.orEmpty()
    val effectiveTitle = if (isRadioStream && liveRadioLyrics.songTitle.isNotBlank()) liveRadioLyrics.songTitle else track?.title.orEmpty()
    return com.example.orng.lyrics.TrackLanguageContext(
        artist = effectiveArtist,
        title = effectiveTitle,
        album = track?.album.orEmpty(),
        genre = track?.genre.orEmpty(),
        isrc = track?.isrc.orEmpty()
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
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
    onOpenSongDetector: () -> Unit = {},
    onOpenFullScreenVisualizer: () -> Unit = {},
    onOpenParty: () -> Unit = {},
    onSetAppWideVisualizer: (Boolean) -> Unit = {},
    onSetAppWideVisualizerOpacity: (Float) -> Unit = {},
    isInPipMode: Boolean = false,
    onSwitchToOfficialAudio: (Long) -> Unit = {},
    onShowToast: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val hostActivity = remember(context) { context.findPlayerHostActivity() }
    val safeTop = rememberSafeEdgeTopPadding()
    val track = playback.currentTrack
    val isRadioStream = track?.id?.startsWith("stream_") == true

    val activeSkin = remember(settings.activeSkinId) {
        val raw = NowPlayingSkin.entries.firstOrNull { it.id == settings.activeSkinId } ?: NowPlayingSkin.POWERAMP_PRO
        if (raw == NowPlayingSkin.APPLE_GLASS) NowPlayingSkin.POWERAMP_PRO else raw
    }
    val activeSeekbar = remember(settings.seekbarStyleId) {
        SeekbarStyle.entries.firstOrNull { it.id == settings.seekbarStyleId } ?: SeekbarStyle.entries.first()
    }
    val dislikedIds = remember(settings.dislikedTrackIdsJson) {
        runCatching { Json.decodeFromString<List<String>>(settings.dislikedTrackIdsJson).toSet() }.getOrDefault(emptySet())
    }
    val isDisliked = track != null && dislikedIds.contains(track.id)

    var mode by remember(initialMode, track?.id) {
        mutableStateOf(
            when (initialMode) {
                "VIDEO", "LYRICS", "QUEUE", "EQ", "INFO" -> initialMode
                else -> "DECK"
            }
        )
    }

    LaunchedEffect(mode) {
        if (mode == "VIDEO" && playback.isPlaying) {
            onTogglePlay()
        }
    }

    var showTranslation by remember(settings.lyricsShowTranslation) { mutableStateOf(settings.lyricsShowTranslation) }
    var showPronunciation by remember(settings.lyricsShowPronunciation) { mutableStateOf(settings.lyricsShowPronunciation) }
    var showKaraokeBar by remember { mutableStateOf(settings.karaokeStrength > 0.05f) }
    var showLyricsSyncBar by remember { mutableStateOf(false) }
    var lyricsLatencyPreset by remember { mutableStateOf(AudioLatencyPreset.SPEAKER) }

    var showLyricsSourceDialog by remember { mutableStateOf(false) }
    var showQueueManageOverlay by remember { mutableStateOf(false) }
    var showCastPickerSheet by remember { mutableStateOf(false) }
    var showTrimmerDialog by remember { mutableStateOf(false) }
    var showBookmarkDialog by remember { mutableStateOf(false) }
    var showVisTunerSheet by remember { mutableStateOf(false) }
    var showSkinPickerSheet by remember { mutableStateOf(false) }
    var showStageGridSheet by remember { mutableStateOf(false) }
    var showTrackMenuSheet by remember { mutableStateOf(false) }
    var showAddPlaylistDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var sparkleBurstKey by remember { mutableIntStateOf(0) }
    var artSwipeX by remember { mutableFloatStateOf(0f) }
    var swipeDownY by remember { mutableFloatStateOf(0f) }
    var coverZoomMode by remember { mutableIntStateOf(0) }
    var pinchAccum by remember { mutableFloatStateOf(1f) }
    var selectedArtBoardIdx by remember { mutableIntStateOf(0) }
    var selectedCanvasVisIdx by remember { mutableIntStateOf(0) }
    var lastRequestedTranslationTrackId by remember { mutableStateOf<String?>(null) }

    val videoVectorBursts = remember { mutableStateListOf<PlayerVideoVectorBurst>() }

    fun fireVideoVectorBurst(icon: ImageVector, bg: Color) {
        val burst = PlayerVideoVectorBurst(
            icon = icon,
            badgeBg = bg,
            horizontalBias = Random.nextFloat().coerceIn(0.14f, 0.86f),
            swayPx = Random.nextFloat() * 52f - 26f,
            rotationDeg = Random.nextFloat() * 32f - 16f
        )
        videoVectorBursts.add(burst)
        scope.launch {
            delay(1_850L)
            videoVectorBursts.remove(burst)
        }
    }

    // Live Radio Synced Lyrics Bridge: instantly mirrors synced lyrics found in Radio (ICY / manual / Song Detector)
    val liveRadioLyrics by com.example.orng.lyrics.LiveRadioLyricsBus.state.collectAsState()
    val safeTrackId = track?.id.orEmpty()
    val effectiveLyricsEntity = remember(lyricsEntity, liveRadioLyrics, isRadioStream, safeTrackId) {
        resolveEffectivePlayerLyrics(lyricsEntity, liveRadioLyrics, isRadioStream, track)
    }
    val safeLrcText = effectiveLyricsEntity?.lrcText.orEmpty()
    val safeTransText = effectiveLyricsEntity?.translationText.orEmpty()

    // Live Video Playback Position & Persistent Video Session (keeps Video playing while viewing full Lyrics screen!)
    var videoLivePosMs by remember(safeTrackId) { mutableLongStateOf(playback.positionMs.coerceAtLeast(0L)) }
    var videoIsLivePlaying by remember(safeTrackId) { mutableStateOf(false) }
    var showVideoLyricsPanel by remember(safeTrackId) { mutableStateOf(true) }
    var videoSessionActive by remember(safeTrackId) { mutableStateOf(false) }
    var activeVideoIdForLyrics by remember(safeTrackId) { mutableStateOf<String?>(null) }
    var videoAlignedLyrics by remember(safeTrackId, safeLrcText, activeVideoIdForLyrics) {
        mutableStateOf<com.example.orng.lyrics.YouTubeVideoTimedLyricsAligner.VideoAlignedLyricsResult?>(null)
    }

    // Music Video Lyric Aligner (Eurovision / JESC / Official MVs with custom intros, skits & cuts!):
    // Anchors studio LRC + 3-line translations onto the exact YouTube Music Video timeline
    LaunchedEffect(videoSessionActive, activeVideoIdForLyrics, safeLrcText, safeTransText, pronunciationLrc) {
        val vid = activeVideoIdForLyrics
        if (!videoSessionActive || vid.isNullOrBlank()) return@LaunchedEffect
        val aligned = com.example.orng.lyrics.YouTubeVideoTimedLyricsAligner.alignForMusicVideo(
            videoId = vid,
            studioLrc = safeLrcText,
            studioTranslationLrc = safeTransText,
            studioPronunciationLrc = pronunciationLrc,
            studioTrackDurationMs = playback.durationMs
        )
        if (aligned != null) {
            videoAlignedLyrics = aligned
        }
    }

    val alignedSnapshot = videoAlignedLyrics
    val activeDisplayLrcText = if (videoSessionActive && alignedSnapshot != null) {
        alignedSnapshot.alignedLrc
    } else safeLrcText
    val activeDisplayTransText = if (videoSessionActive && alignedSnapshot != null && alignedSnapshot.alignedTranslationLrc.isNotBlank()) {
        alignedSnapshot.alignedTranslationLrc
    } else safeTransText
    val activeDisplayPronText = if (videoSessionActive && alignedSnapshot != null && alignedSnapshot.alignedPronunciationLrc.isNotBlank()) {
        alignedSnapshot.alignedPronunciationLrc
    } else pronunciationLrc

    // Unified 3-Line Resolver (handles atomic `Line2 ||| Line3` + fallback pronunciation/Baybayin)
    val targetLangCode = settings.lyricsTranslationTargetLang.ifBlank { "en" }
    val trackLanguageContext = remember(safeTrackId, isRadioStream, liveRadioLyrics.songTitle, liveRadioLyrics.songArtist) {
        buildPlayerTrackLangContext(track, isRadioStream, liveRadioLyrics)
    }
    val triLineBundle = remember(
        activeDisplayLrcText,
        activeDisplayTransText,
        activeDisplayPronText,
        liveRadioLyrics.pronunciationText,
        targetLangCode,
        playback.durationMs,
        trackLanguageContext
    ) {
        TriLineLyricsResolver.buildBundle(
            lrcText = activeDisplayLrcText,
            translationLrc = activeDisplayTransText,
            pronunciationLrc = activeDisplayPronText.ifBlank { if (isRadioStream) liveRadioLyrics.pronunciationText else "" },
            targetLangCode = targetLangCode,
            trackDurationMs = playback.durationMs,
            trackContext = trackLanguageContext
        )
    }
    val parsedLyrics = triLineBundle.parsed
    val lyricRule = triLineBundle.rule
    val hasAnyLine3Translation = remember(triLineBundle) {
        triLineBundle.items.any { it.hasLine3 }
    }

    // Per-line automatic English translation healer so NO Georgian/Armenian/Kazakh/Chechen/Filipino line misses Line 3
    val healedTranslations = remember(safeTrackId, safeLrcText, targetLangCode) {
        mutableStateMapOf<Int, String>()
    }
    var isHealingMissingLines by remember(safeTrackId, safeLrcText, targetLangCode) {
        mutableStateOf(false)
    }

    LaunchedEffect(safeTrackId, showTranslation, triLineBundle.items.size, hasAnyLine3Translation, lyricRule) {
        val needsTrans = lyricRule != LyricDisplayRule.ENGLISH_ONLY || !targetLangCode.equals("en", ignoreCase = true)
        if (showTranslation && needsTrans && safeTrackId.isNotEmpty() && triLineBundle.items.isNotEmpty() && !hasAnyLine3Translation && lastRequestedTranslationTrackId != safeTrackId) {
            lastRequestedTranslationTrackId = safeTrackId
            onTranslateLyrics(targetLangCode)
        }
    }

    LaunchedEffect(safeTrackId, safeLrcText, safeTransText, showTranslation, targetLangCode, lyricsFetchStatus.isLoading) {
        if (!showTranslation || triLineBundle.items.isEmpty() || lyricsFetchStatus.isLoading) {
            isHealingMissingLines = false
            return@LaunchedEffect
        }
        if (lyricRule == LyricDisplayRule.ENGLISH_ONLY && targetLangCode.equals("en", ignoreCase = true)) {
            isHealingMissingLines = false
            return@LaunchedEffect
        }
        delay(1_800L)
        val missing = triLineBundle.items.filter { item ->
            item.line1Original.isNotBlank() &&
                item.line3Translation.isBlank() &&
                healedTranslations[item.index].isNullOrBlank() &&
                !(targetLangCode.startsWith("en", ignoreCase = true) &&
                    com.example.orng.lyrics.LyricsMultilingualBrain.isDefinitelyEnglishLine(item.line1Original))
        }
        if (missing.isEmpty()) {
            isHealingMissingLines = false
            return@LaunchedEffect
        }
        isHealingMissingLines = true
        val sem = Semaphore(3)
        val srcHint = triLineBundle.detectedSourceCode.takeIf { !it.equals(targetLangCode, ignoreCase = true) } ?: "auto"
        coroutineScope {
            missing.map { item ->
                async(Dispatchers.IO) {
                    sem.withPermit {
                        val query = if (item.rule == LyricDisplayRule.ROMANIZED_NON_LATIN_TRILINE && item.line2Secondary.isNotBlank()) {
                            item.line2Secondary
                        } else {
                            item.line1Original
                        }
                        var tr = LyricsTranslator.translateSingleLine(query, srcHint, targetLangCode)
                        if (tr.isBlank() || (targetLangCode.equals("en", ignoreCase = true) && LyricsTranslator.hasNonLatinScript(tr))) {
                            tr = LyricsTranslator.translateSingleLine(item.line1Original, "auto", targetLangCode)
                        }
                        if (tr.isNotBlank()) {
                            withContext(Dispatchers.Main.immediate) {
                                healedTranslations[item.index] = tr
                            }
                        }
                    }
                }
            }.awaitAll()
        }
        isHealingMissingLines = false
    }

    // Radio Auto-Sync + Tap-to-Sync Clock (starts immediately on ICY transition & locks cleanly to audio/timecode!)
    val playerRadioDetector = remember(safeTrackId, safeLrcText) { com.example.orng.lyrics.RadioSongPositionDetector() }
    var radioAnchorSongMs by remember(safeTrackId, safeLrcText) {
        mutableLongStateOf(if (isRadioStream && liveRadioLyrics.isClockActive) liveRadioLyrics.anchorSongMs else 0L)
    }
    var radioAnchorWallMs by remember(safeTrackId, safeLrcText) {
        mutableLongStateOf(if (isRadioStream && liveRadioLyrics.anchorWallMs > 0L) liveRadioLyrics.anchorWallMs else System.currentTimeMillis())
    }
    var radioAutoSyncOn by remember(safeTrackId, safeLrcText) { mutableStateOf(isRadioStream && triLineBundle.parsed.isSynced) }
    var radioDriftMs by remember(safeTrackId, safeLrcText) { mutableLongStateOf(0L) }
    var radioLiveClockMs by remember(safeTrackId, safeLrcText) { mutableLongStateOf(0L) }
    var radioLockedByAudio by remember(safeTrackId, safeLrcText) {
        mutableStateOf(isRadioStream && (liveRadioLyrics.isAudioLocked || liveRadioLyrics.isClockActive))
    }
    var radioUserManuallyAnchored by remember(safeTrackId, safeLrcText) { mutableStateOf(false) }

    // Synchronize external clock locks (in-stream ICY transitions, AudD timecode, Explore Radio card taps) reactively
    LaunchedEffect(
        isRadioStream,
        liveRadioLyrics.anchorSongMs,
        liveRadioLyrics.anchorWallMs,
        liveRadioLyrics.isAudioLocked,
        liveRadioLyrics.isClockActive
    ) {
        if (isRadioStream && liveRadioLyrics.isClockActive && !radioUserManuallyAnchored) {
            radioAnchorSongMs = liveRadioLyrics.anchorSongMs.coerceAtLeast(0L)
            radioAnchorWallMs = liveRadioLyrics.anchorWallMs.takeIf { it > 0L } ?: System.currentTimeMillis()
            radioLockedByAudio = liveRadioLyrics.isAudioLocked || liveRadioLyrics.isClockActive
        }
    }

    LaunchedEffect(mode) {
        if (mode == "VIDEO") {
            videoSessionActive = true
        } else if (mode == "DECK") {
            val wasVideo = videoSessionActive
            videoSessionActive = false
            if (wasVideo) {
                onSwitchToOfficialAudio(videoLivePosMs)
            }
        }
    }

    // If user closes Now Playing screen while watching a video, seamlessly hand off exact video audio to background service!
    DisposableEffect(Unit) {
        onDispose {
            if (videoSessionActive && videoIsLivePlaying) {
                onSwitchToOfficialAudio(videoLivePosMs)
            }
        }
    }

    LaunchedEffect(isRadioStream, radioAutoSyncOn, triLineBundle, playback.isPlaying, radioUserManuallyAnchored) {
        while (isActive && isRadioStream && radioAutoSyncOn && playback.isPlaying) {
            if (triLineBundle.parsed.isSynced && !radioUserManuallyAnchored) {
                val lock = playerRadioDetector.feedAndDetect(
                    parsed = triLineBundle.parsed,
                    telemetry = com.example.orng.audio.AudioAnalysisBus.telemetry.value,
                    isPlaying = true
                )
                if (lock.isLocked && lock.estimatedSongMs >= 0L) {
                    val nowWall = System.currentTimeMillis()
                    val proj = if (radioLockedByAudio) (radioAnchorSongMs + (nowWall - radioAnchorWallMs)) else -1L
                    if (!radioLockedByAudio || kotlin.math.abs(lock.estimatedSongMs - proj) >= 220L) {
                        radioLockedByAudio = true
                        radioAnchorSongMs = lock.estimatedSongMs
                        radioAnchorWallMs = nowWall
                        val curUrl = liveRadioLyrics.streamUrl
                        if (curUrl.isNotBlank()) {
                            com.example.orng.lyrics.LiveRadioLyricsBus.updateClock(
                                streamUrl = curUrl,
                                anchorSongMs = lock.estimatedSongMs,
                                anchorWallMs = nowWall,
                                isAudioLocked = true
                            )
                        }
                    }
                }
            }
            if (radioLockedByAudio || radioUserManuallyAnchored) {
                val elapsed = (System.currentTimeMillis() - radioAnchorWallMs).coerceAtLeast(0L)
                radioLiveClockMs = (radioAnchorSongMs + elapsed + radioDriftMs).coerceAtLeast(0L)
            }
            delay(25L)
        }
    }

    // Real-Time 60fps Hybrid Vocal Syllable & Continuous Per-Phrase Drift Sync Engine
    // Keyed on (safeTrackId, activeDisplayLrcText, videoSessionActive, activeVideoIdForLyrics) so switching
    // to Video Mode or receiving async MV caption alignment never leaves a stale local/studio offset active
    val vocalKey = remember(safeTrackId, activeDisplayLrcText, videoSessionActive, activeVideoIdForLyrics) {
        "$safeTrackId|$videoSessionActive|$activeVideoIdForLyrics|${activeDisplayLrcText.hashCode()}"
    }
    val playerVocalTracker = remember(vocalKey) { com.example.orng.lyrics.LiveVocalSyncTracker() }
    var playerAutoVocalOffsetMs by remember(vocalKey) { mutableLongStateOf(0L) }
    var playerActiveLinePlan by remember(vocalKey) { mutableStateOf<com.example.orng.lyrics.TimedLyricLinePlan?>(null) }
    var playerVocalSnap by remember(vocalKey) { mutableStateOf(com.example.orng.lyrics.LiveVocalSyncSnapshot()) }
    var liveSmoothLyricPosMs by remember(safeTrackId) { mutableLongStateOf(playback.positionMs.coerceAtLeast(0L)) }
    val offsetMs = lyricsEntity?.offsetMs ?: 0L
    val latestPlaybackPosMs by rememberUpdatedState(playback.positionMs)
    val latestIsPlaying by rememberUpdatedState(playback.isPlaying)
    val latestDurationMs by rememberUpdatedState(playback.durationMs)
    val latestPlaybackSpeed by rememberUpdatedState(settings.playbackSpeed.coerceIn(0.25f, 3.0f))
    val latestVideoSessionActive by rememberUpdatedState(videoSessionActive)
    val latestVideoPosMs by rememberUpdatedState(videoLivePosMs)
    val latestVideoPlaying by rememberUpdatedState(videoIsLivePlaying)

    val latestRadioClockMs by rememberUpdatedState(radioLiveClockMs)
    val latestRadioLocked by rememberUpdatedState(radioAutoSyncOn && (radioLockedByAudio || radioAnchorSongMs > 0L))

    val isTrustedLocalLrc = (lyricsEntity?.isTrustedLocal == true) ||
        (!videoSessionActive && !isRadioStream && (track?.isLocalFile == true) &&
            lyricsEntity != null && !lyricsEntity.source.equals("ONLINE", ignoreCase = true))

    var localPreScanDetectedOffset by remember(vocalKey) { mutableStateOf(false) }

    // Pre-playback vocal offset scanner: runs for ALL synced tracks when user offsetMs == 0.
    // Accurately-timed local LRCs score strongly at 0ms and stay locked at 0ms;
    // badly-timed local LRCs (shifted relative to the sung vocals) automatically lock to the verified vocal offset.
    LaunchedEffect(vocalKey, isRadioStream, videoSessionActive, offsetMs, isTrustedLocalLrc, videoAlignedLyrics) {
        localPreScanDetectedOffset = false
        if (offsetMs != 0L) {
            playerVocalTracker.applyPreScannedLocalOffset(0L, isSignificantLock = true)
            playerAutoVocalOffsetMs = 0L
        } else if (videoSessionActive && videoAlignedLyrics != null) {
            playerVocalTracker.applyPreScannedLocalOffset(0L, isSignificantLock = true)
            playerAutoVocalOffsetMs = 0L
        } else if (!isRadioStream && !videoSessionActive && triLineBundle.parsed.isSynced && track != null) {
            val scan = com.example.orng.lyrics.LocalTrackVocalOffsetScanner.scanExactOffset(
                context = context,
                trackId = track.id,
                uriString = track.uriString,
                parsedLyrics = triLineBundle.parsed
            )
            val decisiveForLocal = scan != null && scan.isSignificantShift &&
                kotlin.math.abs(scan.offsetMs) >= 450L &&
                scan.peakScore >= 0.30f &&
                (scan.peakScore - scan.zeroScore) >= 0.08f
            val acceptShift = scan != null && (if (isTrustedLocalLrc) decisiveForLocal else scan.isSignificantShift)
            if (acceptShift && scan != null) {
                localPreScanDetectedOffset = true
                playerVocalTracker.applyPreScannedLocalOffset(scan.offsetMs, isSignificantLock = true)
                playerAutoVocalOffsetMs = scan.offsetMs
            } else {
                playerVocalTracker.applyPreScannedLocalOffset(0L, isSignificantLock = true)
                playerAutoVocalOffsetMs = 0L
            }
        }
    }

    LaunchedEffect(vocalKey, triLineBundle, isRadioStream, offsetMs, lyricsLatencyPreset, isTrustedLocalLrc, localPreScanDetectedOffset, videoAlignedLyrics) {
        if (!triLineBundle.parsed.isSynced) {
            playerAutoVocalOffsetMs = 0L
            playerActiveLinePlan = null
            playerVocalSnap = com.example.orng.lyrics.LiveVocalSyncSnapshot()
            return@LaunchedEffect
        }
        val allowAutoGlobal = !isRadioStream &&
            offsetMs == 0L &&
            (!isTrustedLocalLrc || localPreScanDetectedOffset) &&
            !(videoSessionActive && videoAlignedLyrics != null)

        var lastAnchorPosMs = when {
            isRadioStream -> latestRadioClockMs
            latestVideoSessionActive -> latestVideoPosMs
            else -> latestPlaybackPosMs
        }
        var lastAnchorWallMs = System.nanoTime() / 1_000_000L
        var lastWasVideo = latestVideoSessionActive
        var prevSmoothPosMs = lastAnchorPosMs.coerceAtLeast(0L)
        var lastConfirmedLineIdx = -1
        var cachedPlanIdx = -2
        var cachedPlanTs = -1L
        var cachedPlan: com.example.orng.lyrics.TimedLyricLinePlan? = null
        while (isActive) {
            val videoNow = !isRadioStream && latestVideoSessionActive
            val playingNow = if (videoNow) latestVideoPlaying else latestIsPlaying
            val radioReady = isRadioStream && latestRadioLocked
            if (isRadioStream && !radioReady) {
                playerActiveLinePlan = null
                delay(120L)
                continue
            }
            val polledPos = when {
                isRadioStream -> latestRadioClockMs
                videoNow -> latestVideoPosMs
                else -> latestPlaybackPosMs
            }
            val nowWallMs = System.nanoTime() / 1_000_000L
            val explicitSeek = videoNow != lastWasVideo ||
                polledPos < lastAnchorPosMs - 220L ||
                polledPos > lastAnchorPosMs + 1_400L
            if (polledPos != lastAnchorPosMs || videoNow != lastWasVideo) {
                lastAnchorPosMs = polledPos
                lastAnchorWallMs = nowWallMs
                lastWasVideo = videoNow
            }
            val speedNow = if (videoNow || isRadioStream) 1f else latestPlaybackSpeed
            val rawSmoothMs = if (playingNow) {
                polledPos + ((nowWallMs - lastAnchorWallMs).coerceIn(0L, 65L) * speedNow).toLong()
            } else {
                polledPos
            }
            // Monotonic forward clock prevents IPC poll jitter or pause from pulling lines backward
            val smoothPosMs = when {
                explicitSeek -> {
                    lastConfirmedLineIdx = -1
                    rawSmoothMs.coerceAtLeast(0L)
                }
                playingNow -> kotlin.math.max(prevSmoothPosMs, rawSmoothMs).coerceAtLeast(0L)
                kotlin.math.abs(polledPos - prevSmoothPosMs) <= 220L -> prevSmoothPosMs
                else -> polledPos.coerceAtLeast(0L)
            }
            prevSmoothPosMs = smoothPosMs
            liveSmoothLyricPosMs = smoothPosMs

            val embeddedOff = triLineBundle.parsed.embeddedOffsetMs
            val appliedAutoOff = if (allowAutoGlobal) playerAutoVocalOffsetMs else 0L
            val appliedLeadMs = if (isRadioStream) 0L else lyricsLatencyPreset.leadMs
            val basePos = when {
                isRadioStream -> smoothPosMs.coerceAtLeast(0L)
                else -> (smoothPosMs + appliedLeadMs + offsetMs + embeddedOff).coerceAtLeast(0L)
            }
            val rawCurIdx = LrcParser.activeLineIndex(
                parsed = triLineBundle.parsed,
                positionMs = if (isRadioStream) (basePos - embeddedOff).coerceAtLeast(0L) else (smoothPosMs + appliedLeadMs).coerceAtLeast(0L),
                userOffsetMs = if (isRadioStream) 0L else offsetMs,
                autoOffsetMs = appliedAutoOff
            )
            // Forward-only line ratchet during continuous playback (never jump back to an already-finished line)
            val curIdx = if (!explicitSeek && playingNow && lastConfirmedLineIdx >= 0 && rawCurIdx in 0 until lastConfirmedLineIdx) {
                lastConfirmedLineIdx
            } else {
                rawCurIdx
            }
            if (curIdx >= 0) lastConfirmedLineIdx = curIdx

            val curLine = triLineBundle.parsed.lines.getOrNull(curIdx)
            val plan = if (curLine != null && curIdx >= 0) {
                if (curIdx == cachedPlanIdx && curLine.timestampMs == cachedPlanTs && cachedPlan != null) {
                    cachedPlan
                } else {
                    val fixedNextStart = triLineBundle.parsed.lines.getOrNull(curIdx + 1)?.timestampMs
                        ?.takeIf { it > curLine.timestampMs }
                        ?: latestDurationMs.takeIf { it > curLine.timestampMs }
                        ?: (curLine.timestampMs + 4_500L)
                    com.example.orng.lyrics.VocalSyncLyricsEngine.buildLinePlan(curIdx, curLine, fixedNextStart).also {
                        cachedPlan = it
                        cachedPlanIdx = curIdx
                        cachedPlanTs = curLine.timestampMs
                    }
                }
            } else {
                cachedPlan = null
                cachedPlanIdx = -2
                cachedPlanTs = -1L
                null
            }
            val rawTrackPosMs = when {
                isRadioStream -> basePos
                else -> (smoothPosMs + embeddedOff).coerceAtLeast(0L)
            }
            val snap = playerVocalTracker.step(
                plan = plan,
                positionMs = basePos,
                telemetry = com.example.orng.audio.AudioAnalysisBus.telemetry.value,
                isPlaying = playingNow,
                voiceSyncEnabled = true,
                parsedLyrics = triLineBundle.parsed,
                isRadioMode = isRadioStream,
                rawPositionMs = rawTrackPosMs,
                allowAutoGlobalOffset = allowAutoGlobal,
                appliedAutoOffsetMs = appliedAutoOff
            )
            playerActiveLinePlan = plan
            playerVocalSnap = snap
            if (allowAutoGlobal) {
                val targetOff = snap.recommendedGlobalOffsetMs.coerceIn(-90_000L, 45_000L)
                val deltaOff = targetOff - playerAutoVocalOffsetMs
                val candidateNextOff = when {
                    kotlin.math.abs(deltaOff) >= 1_200L -> targetOff
                    kotlin.math.abs(deltaOff) <= 25L -> targetOff
                    else -> playerAutoVocalOffsetMs + (deltaOff * 0.28f).toLong()
                }
                // Guard against backward jumps: only reduce auto offset if it does not push active line backward
                val safeNextOff = if (playingNow && !explicitSeek && candidateNextOff < playerAutoVocalOffsetMs && curIdx > 0) {
                    val testIdx = LrcParser.activeLineIndex(
                        parsed = triLineBundle.parsed,
                        positionMs = (smoothPosMs + appliedLeadMs).coerceAtLeast(0L),
                        userOffsetMs = 0L,
                        autoOffsetMs = candidateNextOff
                    )
                    if (testIdx < curIdx) playerAutoVocalOffsetMs else candidateNextOff
                } else {
                    candidateNextOff
                }
                if (safeNextOff != playerAutoVocalOffsetMs) {
                    playerAutoVocalOffsetMs = safeNextOff
                }
            } else if (playerAutoVocalOffsetMs != 0L) {
                playerAutoVocalOffsetMs = 0L
            }
            delay(if (playingNow) 16L else 85L)
        }
    }

    // Real Audio-Structure Waveform Peak Extractor (decodes true RMS structure from local/offline audio
    // and dynamically sculpts live envelope from AudioAnalysisBus for streams!)
    var extractedWaveformJson by remember(track?.id) { mutableStateOf(track?.waveformPeaksJson?.takeIf { it.length > 10 } ?: "[]") }
    LaunchedEffect(track?.id, track?.uriString) {
        val t = track ?: return@LaunchedEffect
        val existing = t.waveformPeaksJson
        if (existing.length > 20 && existing != "[]") {
            extractedWaveformJson = existing
        }
        val decoded = com.example.orng.audio.AudioWaveformExtractor.extractOrLoad(
            context = context,
            trackId = t.id,
            uriString = t.uriString,
            bucketCount = 96
        )
        if (!decoded.isNullOrEmpty()) {
            extractedWaveformJson = decoded.joinToString(prefix = "[", postfix = "]") {
                String.format(Locale.US, "%.3f", it)
            }
        }
    }
    LaunchedEffect(track?.id, playback.isPlaying, playback.positionMs / 500L) {
        val t = track ?: return@LaunchedEffect
        if (playback.isPlaying && playback.durationMs > 1_000L && (extractedWaveformJson == "[]" || extractedWaveformJson.length < 20)) {
            val frac = (playback.positionMs.toFloat() / playback.durationMs.toFloat()).coerceIn(0f, 1f)
            val live = com.example.orng.audio.AudioAnalysisBus.telemetry.value
            com.example.orng.audio.AudioWaveformExtractor.recordLiveStreamSample(
                trackId = t.id,
                progressFraction = frac,
                rmsLevel = live.rmsLevel.coerceAtLeast(live.overallEnergy),
                bassEnergy = live.bassEnergy
            )
            com.example.orng.audio.AudioWaveformExtractor.getBestWaveformForUi(t.id, t.title, 72)?.let { livePeaks ->
                extractedWaveformJson = livePeaks.joinToString(prefix = "[", postfix = "]") {
                    String.format(Locale.US, "%.3f", it)
                }
            }
        }
    }

    val effectiveLyricsPosMs = when {
        isRadioStream -> if (radioAutoSyncOn && (radioLockedByAudio || radioUserManuallyAnchored)) {
            (radioLiveClockMs - triLineBundle.parsed.embeddedOffsetMs).coerceAtLeast(0L)
        } else -1L
        else -> (liveSmoothLyricPosMs + lyricsLatencyPreset.leadMs + offsetMs + triLineBundle.parsed.embeddedOffsetMs + playerAutoVocalOffsetMs).coerceAtLeast(0L)
    }

    val activeLyricIdx = remember(
        triLineBundle,
        liveSmoothLyricPosMs,
        videoSessionActive,
        videoLivePosMs,
        offsetMs,
        playerAutoVocalOffsetMs,
        playerActiveLinePlan?.lineIndex,
        lyricsLatencyPreset,
        isRadioStream,
        radioAutoSyncOn,
        radioLiveClockMs,
        radioLockedByAudio,
        radioUserManuallyAnchored
    ) {
        when {
            isRadioStream -> {
                if (!radioAutoSyncOn || !triLineBundle.parsed.isSynced || (!radioLockedByAudio && !radioUserManuallyAnchored)) -1
                else LrcParser.activeLineIndex(
                    triLineBundle.parsed,
                    (radioLiveClockMs - triLineBundle.parsed.embeddedOffsetMs).coerceAtLeast(0L),
                    0L
                )
            }
            videoSessionActive -> {
                if (!triLineBundle.parsed.isSynced) 0
                else playerActiveLinePlan?.lineIndex
                    ?: LrcParser.activeLineIndex(triLineBundle.parsed, liveSmoothLyricPosMs, offsetMs, playerAutoVocalOffsetMs)
            }
            else -> {
                playerActiveLinePlan?.lineIndex ?: TriLineLyricsResolver.resolveActiveIndex(
                    bundle = triLineBundle,
                    positionMs = liveSmoothLyricPosMs,
                    offsetMs = offsetMs + playerAutoVocalOffsetMs,
                    latencyLeadMs = lyricsLatencyPreset.leadMs
                )
            }
        }
    }
    val activeLyricLine = triLineBundle.items.getOrNull(activeLyricIdx)?.line1Original.orEmpty()
    val nextLyricLine = triLineBundle.items.getOrNull(activeLyricIdx + 1)?.line1Original.orEmpty()
    val resolvedCastStageStyleId = remember(settings.nowPlayingStageMode, settings.activeSkinId) {
        if (settings.nowPlayingStageMode.equals("SKIN", ignoreCase = true)) settings.activeSkinId
        else settings.nowPlayingStageMode
    }

    // Keep connected TV / Chromecast Stage synced live with track, exact chosen stage style, progress & lyrics
    LaunchedEffect(
        track?.id,
        resolvedCastStageStyleId,
        activeLyricLine,
        nextLyricLine,
        playback.isPlaying,
        playback.positionMs / 1000L,
        mode
    ) {
        val dur = playback.durationMs.coerceAtLeast(1L)
        com.example.orng.system.BounzeCastManager.updateStagePayload(
            context = context,
            payload = com.example.orng.system.CastStagePayload(
                trackTitle = track?.title ?: "BOUNZE! TV Stage",
                trackArtist = track?.artist ?: "Local Hi-Res Audio",
                stageStyleId = resolvedCastStageStyleId,
                activeLyricLine = activeLyricLine,
                nextLyricLine = nextLyricLine,
                progressFrac = (playback.positionMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f),
                artUri = track?.artUri,
                isPlaying = playback.isPlaying,
                isVideoMode = mode == "VIDEO"
            )
        )
    }

    // true VIDEO-only PICTURE-IN-PICTURE: Hide ALL app chrome when in PiP during Video playback
    if (isInPipMode && mode == "VIDEO") {
        val pipVid = track?.id?.takeIf { it.startsWith("yt_") }?.removePrefix("yt_")
            ?: track?.uriString?.let { u ->
                Regex("""(?:[?&]v=|youtu\.be/)([A-Za-z0-9_-]{11})""").find(u)?.groupValues?.getOrNull(1)
            }
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            AdFreeYouTubeVideoStage(
                videoId = pipVid,
                directVideoUrl = if (pipVid.isNullOrBlank()) {
                    track?.uriString?.takeIf {
                        it.startsWith("http") && !it.contains("youtube.com/watch") && !it.contains("googlevideo.com")
                    }
                } else null,
                trackTitle = track?.title ?: "BOUNZE Video",
                trackArtist = track?.artist ?: "BOUNZE",
                onCloseVideo = { mode = "DECK" },
                isInPipMode = true,
                modifier = Modifier.fillMaxSize()
            )
        }
        return
    }
    val pomodoroText = String.format(Locale.US, "%02d:%02d", playback.pomodoroRemainingSec / 60, playback.pomodoroRemainingSec % 60)

    val visActive = settings.visualizerMode != "OFF" && settings.visualizerOnPlayer

    BackHandler(enabled = showQueueManageOverlay || mode != "DECK") {
        if (showQueueManageOverlay) showQueueManageOverlay = false
        else mode = "DECK"
    }

    val stageInk = tokens.palette.ink
    val stageMuted = tokens.palette.inkMuted
    val rep = runCatching { RepeatModeState.valueOf(settings.repeatMode) }.getOrDefault(RepeatModeState.ALL)
    val isShuf = settings.shuffleMode != ShuffleModeState.OFF.name

    val isFullScreenPanel = mode == "LYRICS" || mode == "EQ" || mode == "INFO" || mode == "QUEUE" || mode == "VIDEO"

    val isDominantIpodMode = mode == "DECK" && settings.nowPlayingStageMode == "SKIN" && activeSkin == NowPlayingSkin.IPOD_CLASSIC
    val hideExternalProgressBar = mode == "DECK" && settings.nowPlayingStageMode == "SKIN" && activeSkin in setOf(
        NowPlayingSkin.IPOD_CLASSIC,
        NowPlayingSkin.STATIONERY,
        NowPlayingSkin.NEOBRUTAL_CREAM,
        NowPlayingSkin.CASSETTE_DECK,
        NowPlayingSkin.MINIDISC
    )
    val isDominantHeroStage = mode == "DECK" && (
        isDominantIpodMode ||
            settings.nowPlayingStageMode in setOf("HOLO_CARD", "POLAROID", "SWISS_POSTER", "ZINE_POSTER", "NEON_JUKEBOX", "BAUHAUS_GRID", "RISO_PRINT") ||
            (settings.nowPlayingStageMode == "SKIN" && activeSkin in setOf(
                NowPlayingSkin.VINYL_TURNTABLE,
                NowPlayingSkin.CD_DISCMAN,
                NowPlayingSkin.CASSETTE_DECK,
                NowPlayingSkin.MINIDISC
            ))
        )

    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val isBorderlessVideoPip = NativePictureInPictureHelper.isActivityInPipMode && videoSessionActive

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isBorderlessVideoPip) Color.Black else tokens.palette.bg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .liquidGlassVisualizer(
                telemetry = telemetry,
                isPlaying = playback.isPlaying,
                enabled = !isBorderlessVideoPip && visActive && mode == "DECK" && settings.nowPlayingStageMode != "VISUALIZER",
                intensity = if (settings.visualizerMode == "FULL_BLEED") 0.86f else 0.42f,
                reducedMotion = settings.reducedMotion
            )
    ) {
        if (!isBorderlessVideoPip) {
            OrngBackdrop(modifier = Modifier.fillMaxSize()) {}
        }

        val cfg = androidx.compose.ui.platform.LocalConfiguration.current
        val playerScreenWidthDp = cfg.screenWidthDp
        val playerScreenHeightDp = cfg.screenHeightDp
        val isTabletPlayer = playerScreenWidthDp >= 680
        val canOfferSplitDeck = playerScreenWidthDp >= 900 &&
            (playerScreenWidthDp > playerScreenHeightDp || playerScreenWidthDp >= 1040) &&
            mode == "DECK" &&
            !isBorderlessVideoPip
        var userSplitDeckPref by remember { mutableStateOf(false) }
        val useTabletSplitDeck = canOfferSplitDeck && userSplitDeckPref
        val playerMaxContentWidth = when {
            isBorderlessVideoPip -> Dp.Unspecified
            !isTabletPlayer -> Dp.Unspecified
            useTabletSplitDeck -> 1440.dp
            mode == "VIDEO" -> 1280.dp
            mode == "LYRICS" || mode == "QUEUE" || mode == "EQ" || mode == "INFO" -> 1180.dp
            else -> 1040.dp
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. SOLID EDGE-TO-EDGE SYMMETRIC TOP BAR (hidden in LYRICS and 100% borderless PiP mode!)
            if (mode != "LYRICS" && !isBorderlessVideoPip) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isFullScreenPanel) tokens.palette.surface else Color.Transparent)
                        .statusBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .then(if (isTabletPlayer) Modifier.widthIn(max = 1320.dp) else Modifier)
                            .fillMaxWidth()
                            .padding(horizontal = if (isTabletPlayer) 24.dp else 16.dp, vertical = 8.dp)
                            .height(44.dp)
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragStart = { swipeDownY = 0f },
                                    onVerticalDrag = { _, drag -> swipeDownY += drag },
                                    onDragEnd = {
                                        if (swipeDownY > 72f) onCollapse()
                                        swipeDownY = 0f
                                    }
                                )
                            }
                    ) {
                        // Left: Uniform 40dp Collapse / Back Button
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .size(40.dp)
                                .coachAnchor("coach_player_collapse")
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.palette.surface)
                                .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                                .testTag("np_collapse_button")
                                .bouncyClick {
                                    if (mode != "DECK") mode = "DECK" else onCollapse()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Collapse or back",
                                tint = stageInk,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        // Center: True dead-center mode label (never pushed off-center by right buttons)
                        Text(
                            text = when (mode) {
                                "VIDEO" -> "VIDEO"
                                "QUEUE" -> "UP NEXT (${playback.queue.size})"
                                "EQ" -> "EFFECTS"
                                "INFO" -> "TRACK INFO"
                                else -> "NOW PLAYING"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.2.sp
                            ),
                            color = stageInk,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 96.dp)
                        )

                        // Right: Max 2 clean uniform 40dp buttons
                        Row(
                            modifier = Modifier.align(Alignment.CenterEnd),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            when (mode) {
                                "QUEUE" -> {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFFFFD84D))
                                            .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                            .bouncyClick { showQueueManageOverlay = true }
                                            .testTag("np_queue_manage_btn"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.Reorder,
                                            contentDescription = "Manage Queue",
                                            tint = Color(0xFF111111),
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    TopRightVideoIconButton(
                                        isVideoActive = false,
                                        isPlaying = playback.isPlaying,
                                        onClick = {
                                            if (track != null) mode = "VIDEO"
                                            else onShowToast("Select a track to watch video")
                                        }
                                    )
                                }

                                "VIDEO" -> {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .coachAnchor("coach_video_pip")
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFFFFD84D))
                                            .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                            .bouncyClick {
                                                val ok = NativePictureInPictureHelper.enterNativePiP(hostActivity)
                                                if (!ok) onShowToast("Picture-in-Picture is not supported on this device")
                                            }
                                            .testTag("np_video_pip_btn"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.PictureInPictureAlt,
                                            contentDescription = "Picture in Picture",
                                            tint = Color(0xFF111111),
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    TopRightVideoIconButton(
                                        isVideoActive = true,
                                        isPlaying = playback.isPlaying,
                                        onClick = { mode = "DECK" }
                                    )
                                }

                                else -> {
                                    // Compact Quick Tools / Menu trigger (Song Detector, Full-Screen Visualizer, Output Switcher, Track Tools)
                                    if (canOfferSplitDeck) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (useTabletSplitDeck) Color(0xFFCCFF00) else tokens.palette.surface)
                                                .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                                                .bouncyClick { userSplitDeckPref = !userSplitDeckPref },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (useTabletSplitDeck) Icons.Rounded.ViewStream else Icons.Rounded.VerticalSplit,
                                                contentDescription = if (useTabletSplitDeck) "Full Stage Layout" else "Split Studio Layout",
                                                tint = if (useTabletSplitDeck) Color(0xFF111111) else stageInk,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .coachAnchor("coach_player_tools")
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(tokens.palette.surface)
                                            .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                                            .bouncyClick {
                                                if (track != null) showTrackMenuSheet = true
                                                else onOpenSongDetector()
                                            }
                                            .testTag("np_quick_tools_btn"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.MoreVert,
                                            contentDescription = "Tools & Options",
                                            tint = stageInk,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Box(modifier = Modifier.coachAnchor("coach_player_video_btn")) {
                                        TopRightVideoIconButton(
                                            isVideoActive = false,
                                            isPlaying = playback.isPlaying,
                                            onClick = {
                                                if (track != null) mode = "VIDEO"
                                                else onShowToast("Play a track to open video")
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (isFullScreenPanel) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.2.dp)
                                .background(tokens.palette.borderColor)
                        )
                    }
                }
            }

            // MAIN CONTENT AREA (True Spotify/Apple-Music 2-Pane Split Stage on Tablets — 100% borderless in PiP!)
            Row(
                modifier = Modifier
                    .then(if (playerMaxContentWidth != Dp.Unspecified) Modifier.widthIn(max = playerMaxContentWidth) else Modifier)
                    .fillMaxWidth()
                    .weight(1f)
                    .then(
                        if (mode == "LYRICS" || isBorderlessVideoPip) Modifier
                        else Modifier.padding(horizontal = if (isTabletPlayer) 24.dp else 16.dp).padding(top = 4.dp)
                    ),
                horizontalArrangement = Arrangement.spacedBy(if (useTabletSplitDeck) 24.dp else 0.dp)
            ) {
            Column(
                modifier = Modifier
                    .weight(if (useTabletSplitDeck) 0.46f else 1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(if (isBorderlessVideoPip) 0.dp else if (useTabletSplitDeck || isDominantHeroStage) 6.dp else 8.dp)
            ) {
                if (mode == "DECK" && !isBorderlessVideoPip) {
                    val activeStageLabel = when (settings.nowPlayingStageMode) {
                        "COVER" -> "BRUTAL COVER"
                        "ZINE_POSTER" -> "ZINE POSTER"
                        "DOT_MATRIX_SCOPE" -> "DOT-MATRIX SCOPE"
                        "CARTOON" -> "NEO-BRUTAL ART"
                        "VISUALIZER" -> "CANVAS FX (24)"
                        "RETRO_D3" -> "RETRO D3"
                        "RETRO_RADIO" -> "RETRO FM RADIO"
                        "REEL_TO_REEL" -> "REEL-TO-REEL"
                        "BOOMBOX" -> "80S BOOMBOX"
                        "DRUM_MACHINE" -> "MPC DRUM PAD"
                        "CRT_TV" -> "CRT MONITOR"
                        "HOLO_CARD" -> "PHOTOCARD"
                        "POLAROID" -> "POLAROID"
                        "HANDHELD_DMG" -> "HANDHELD LCD"
                        "VU_CONSOLE" -> "VU CONSOLE"
                        "CLEAR_WALKMAN" -> "WALKMAN"
                        "SWISS_POSTER" -> "SWISS POSTER"
                        "BAUHAUS_GRID" -> "BAUHAUS GRID"
                        "RISO_PRINT" -> "RISO HALFTONE"
                        "DUAL_DJ" -> "DUAL DJ DECK"
                        "NEON_JUKEBOX" -> "NEON JUKEBOX"
                        else -> if (activeSkin == NowPlayingSkin.CASSETTE_DECK) "CASSETTE" else activeSkin.label.uppercase()
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f, fill = false).padding(end = 3.dp, bottom = 3.dp)) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .offset(x = 3.dp, y = 3.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(tokens.palette.ink)
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(tokens.palette.cardHighlight)
                                    .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                                    .coachAnchor("coach_player_stage_pill")
                                    .bouncyClick { showStageGridSheet = true }
                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                                    .testTag("np_stage_grid_btn"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                val pillInk = AlbumArtPastelExtractor.ensureReadableInk(tokens.palette.ink, tokens.palette.cardHighlight)
                                Icon(Icons.Rounded.GridView, contentDescription = "Choose stage style", tint = pillInk, modifier = Modifier.size(16.dp))
                                Text(
                                    text = activeStageLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 10.sp
                                    ),
                                    color = pillInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = pillInk, modifier = Modifier.size(16.dp))
                            }
                        }

                        if (onToggleDarkMode != null) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .coachAnchor("coach_player_dark_toggle")
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(tokens.palette.surface)
                                    .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                    .bouncyClick { onToggleDarkMode() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = "Toggle Theme",
                                    tint = stageInk,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }

                // 2. FLEXIBLE MAIN STAGE (Persistent Video Stage stays alive when viewing full Lyrics!)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val playerVideoLiveForPip =
                        (mode == "VIDEO" && videoSessionActive && videoIsLivePlaying)
                    androidx.compose.runtime.DisposableEffect(
                        playerVideoLiveForPip,
                        hostActivity
                    ) {
                        NativePictureInPictureHelper.isPlayerTabVideoActive = playerVideoLiveForPip
                        NativePictureInPictureHelper.syncAutoEnterPiP(
                            hostActivity,
                            enabled = playerVideoLiveForPip
                        )
                        onDispose {
                            NativePictureInPictureHelper.isPlayerTabVideoActive = false
                            NativePictureInPictureHelper.syncAutoEnterPiP(
                                hostActivity,
                                enabled = false
                            )
                        }
                    }
                    val keepVideoAlive = videoSessionActive
                    PlayerPersistentVideoSlot(
                        track = track,
                        mode = mode,
                        keepVideoAlive = keepVideoAlive,
                        videoIsLivePlaying = videoIsLivePlaying,
                        videoVectorBursts = videoVectorBursts,
                        isBorderlessPip = isBorderlessVideoPip,
                        onOpenVideoMode = { mode = "VIDEO" },
                        onCloseVideo = {
                            videoSessionActive = false
                            mode = "DECK"
                            onSwitchToOfficialAudio(videoLivePosMs)
                        },
                        onDownloadVideoById = { vid ->
                            onDownloadVideoById(vid)
                            onTriggerSlapStamp("SAVING MP4", Color(0xFF7CD4FF))
                        },
                        onPositionUpdate = { vPos, vPlaying ->
                            videoLivePosMs = vPos
                            videoIsLivePlaying = vPlaying
                        },
                        onResolvedVideoId = { vid ->
                            if (vid != activeVideoIdForLyrics) {
                                activeVideoIdForLyrics = vid
                            }
                        }
                    )

                    if (!isBorderlessVideoPip) {
                        AnimatedContent(
                        targetState = mode,
                        transitionSpec = { fadeIn(tween(170)) togetherWith fadeOut(tween(130)) },
                        label = "np_mode_switch",
                        modifier = Modifier.fillMaxWidth().weight(1f)
                    ) { activeMode ->
                        when (activeMode) {
                            "VIDEO" -> {
                                PlayerVideoModePanel(
                                    track = track,
                                    playback = playback,
                                    telemetry = telemetry,
                                    triLineBundle = triLineBundle,
                                    healedTranslations = healedTranslations,
                                    videoLivePosMs = liveSmoothLyricPosMs,
                                    offsetMs = offsetMs,
                                    autoVocalOffsetMs = playerAutoVocalOffsetMs,
                                    showVideoLyricsPanel = showVideoLyricsPanel,
                                    onOpenFullLyrics = {
                                        if (triLineBundle.items.isEmpty() && track != null) {
                                            onSelectLyricsProviderAndFetch(LyricsProvider.AUTO, track.title, track.artist)
                                        }
                                        mode = "LYRICS"
                                    },
                                    onFireReaction = { ic, tint -> fireVideoVectorBurst(ic, tint) },
                                    onPrev = onPrev,
                                    onSwitchToAudio = {
                                        videoSessionActive = false
                                        mode = "DECK"
                                        onSwitchToOfficialAudio(videoLivePosMs)
                                    },
                                    onNext = onNext,
                                    onFetchLyrics = { t -> onSelectLyricsProviderAndFetch(LyricsProvider.AUTO, t.title, t.artist) },
                                    onSaveMp4 = {
                                        onDownloadCurrentTrack(true)
                                        onTriggerSlapStamp("SAVING MP4", Color(0xFF7CD4FF))
                                    },
                                    onSelectTrack = onSelectTrack
                                )
                            }

                            "LYRICS" -> {
                                PlayerLyricsModePanel(
                                    track = track,
                                    playback = playback,
                                    settings = settings,
                                    triLineBundle = triLineBundle,
                                    parsedLyrics = parsedLyrics,
                                    lyricRule = lyricRule,
                                    targetLangCode = targetLangCode,
                                    healedTranslations = healedTranslations,
                                    activeLyricIdx = activeLyricIdx,
                                    effectiveLyricsPosMs = effectiveLyricsPosMs,
                                    playerActiveLinePlan = playerActiveLinePlan,
                                    playerVocalSnap = playerVocalSnap,
                                    isRadioStream = isRadioStream,
                                    radioDriftMs = radioDriftMs,
                                    offsetMs = offsetMs,
                                    lyricsLatencyPreset = lyricsLatencyPreset,
                                    showTranslation = showTranslation,
                                    hasAnyLine3Translation = hasAnyLine3Translation,
                                    showPronunciation = showPronunciation,
                                    pronunciationLrc = pronunciationLrc,
                                    showKaraokeBar = showKaraokeBar,
                                    showLyricsSyncBar = showLyricsSyncBar,
                                    lyricsFetchStatus = lyricsFetchStatus,
                                    videoSessionActive = videoSessionActive,
                                    videoIsLivePlaying = videoIsLivePlaying,
                                    safeTop = safeTop,
                                    navBottomInset = navBottomInset,
                                    stageInk = stageInk,
                                    stageMuted = stageMuted,
                                    onReturnFromLyrics = { mode = if (videoSessionActive) "VIDEO" else "DECK" },
                                    onOpenTrackMenu = { showTrackMenuSheet = true },
                                    onTogglePlay = onTogglePlay,
                                    onOpenVideo = {
                                        if (track != null) mode = "VIDEO"
                                        else onShowToast("Play a track to open video")
                                    },
                                    onOpenLyricsSource = { showLyricsSourceDialog = true },
                                    onToggleTranslation = {
                                        val next = !showTranslation
                                        showTranslation = next
                                        if (next && !hasAnyLine3Translation) {
                                            lastRequestedTranslationTrackId = track?.id
                                            onTranslateLyrics(targetLangCode)
                                        }
                                    },
                                    onTogglePronunciationClick = {
                                        val next = !showPronunciation
                                        showPronunciation = next
                                        onTogglePronunciation(next)
                                        if (next && pronunciationLrc.isBlank()) {
                                            onGeneratePronunciation()
                                        }
                                    },
                                    onToggleKaraokeBar = {
                                        showKaraokeBar = !showKaraokeBar
                                        if (showKaraokeBar && settings.karaokeStrength <= 0.05f) {
                                            onKaraokeChange(1.0f)
                                        }
                                    },
                                    onToggleSyncBar = { showLyricsSyncBar = !showLyricsSyncBar },
                                    onCycleLatencyPreset = { lyricsLatencyPreset = lyricsLatencyPreset.next() },
                                    onAdjustSyncOffset = { delta ->
                                        if (isRadioStream) {
                                            radioDriftMs = if (delta == 0L) 220L else radioDriftMs + delta
                                        } else if (track != null) {
                                            if (delta == 0L) {
                                                onSetLyricsOffsetMs(track.id, 0L)
                                            } else if (offsetMs == 0L && playerAutoVocalOffsetMs != 0L) {
                                                onSetLyricsOffsetMs(track.id, (playerAutoVocalOffsetMs + delta).coerceIn(-45_000L, 45_000L))
                                            } else {
                                                onNudgeLyricsOffset(track.id, delta)
                                            }
                                        }
                                    },
                                    onKaraokeChange = onKaraokeChange,
                                    onPitchChange = onPitchChange,
                                    onFetchLyrics = { onSelectLyricsProviderAndFetch(LyricsProvider.AUTO, track?.title, track?.artist) },
                                    onSeekLyricLine = { ts ->
                                        if (isRadioStream) {
                                            val nowWall = System.currentTimeMillis()
                                            radioAnchorSongMs = ts.coerceAtLeast(0L)
                                            radioAnchorWallMs = nowWall
                                            radioAutoSyncOn = true
                                            radioLockedByAudio = true
                                            radioUserManuallyAnchored = true
                                            val curUrl = liveRadioLyrics.streamUrl
                                            if (curUrl.isNotBlank()) {
                                                com.example.orng.lyrics.LiveRadioLyricsBus.updateClock(
                                                    streamUrl = curUrl,
                                                    anchorSongMs = ts.coerceAtLeast(0L),
                                                    anchorWallMs = nowWall,
                                                    isAudioLocked = true
                                                )
                                            }
                                        } else {
                                            val appliedAuto = if (offsetMs != 0L) 0L else playerAutoVocalOffsetMs
                                            val seekTarget = (ts - triLineBundle.parsed.embeddedOffsetMs - offsetMs - appliedAuto).coerceAtLeast(0L)
                                            onSeekMs(seekTarget)
                                        }
                                    }
                                )
                            }

                            "QUEUE" -> {
                                PlayerQueueModePanel(
                                    queue = playback.queue,
                                    currentTrackId = track?.id,
                                    onSelectTrack = onSelectTrack
                                )
                            }

                            "EQ" -> {
                                PlayerEqModePanel(
                                    track = track,
                                    playback = playback,
                                    settings = settings,
                                    telemetry = telemetry,
                                    offsetMs = offsetMs,
                                    sleepTimerRemainingSec = sleepTimerRemainingSec,
                                    onCollapse = onCollapse,
                                    onOpenFullDsp = onOpenFullDsp,
                                    onApplyEffectsPreset = onApplyEffectsPreset,
                                    onSpeedChange = onSpeedChange,
                                    onPitchChange = onPitchChange,
                                    onReverbChange = onReverbChange,
                                    onSetLyricsOffsetMs = onSetLyricsOffsetMs,
                                    onKaraokeChange = onKaraokeChange,
                                    onSetSleepTimerMinutes = onSetSleepTimerMinutes
                                )
                            }

                            "INFO" -> {
                                PlayerTrackInfoModePanel(
                                    track = track,
                                    playback = playback,
                                    settings = settings,
                                    onEnrichTrackCredits = onEnrichTrackCredits,
                                    onEditTags = onEditTags,
                                    onOpenTrimmer = { showTrimmerDialog = true }
                                )
                            }

                            else -> {
                                PlayerDeckModePanel(
                                    track = track,
                                    playback = playback,
                                    settings = settings,
                                    telemetry = telemetry,
                                    activeSkin = activeSkin,
                                    mode = mode,
                                    activeLyricLine = activeLyricLine,
                                    pomodoroText = pomodoroText,
                                    companionBuddyId = companionBuddyId,
                                    companionSnapshot = companionSnapshot,
                                    selectedCanvasVisIdx = selectedCanvasVisIdx,
                                    onSelectCanvasVisIdx = { selectedCanvasVisIdx = it },
                                    selectedArtBoardIdx = selectedArtBoardIdx,
                                    onSelectArtBoardIdx = { selectedArtBoardIdx = it },
                                    coverZoomMode = coverZoomMode,
                                    onChangeCoverZoomMode = { coverZoomMode = it },
                                    onTogglePlay = onTogglePlay,
                                    onNext = onNext,
                                    onPrev = onPrev,
                                    onSeekMs = onSeekMs,
                                    onSpeedChange = onSpeedChange,
                                    onVolumeChange = onVolumeChange,
                                    onSelectTrack = onSelectTrack,
                                    onCollapse = onCollapse,
                                    onOpenLibrary = onOpenLibrary,
                                    onOpenLyricsMode = { mode = "LYRICS" },
                                    onOpenStageGrid = { showStageGridSheet = true },
                                    onOpenTrackMenu = { showTrackMenuSheet = true },
                                    onOpenVisTuner = { showVisTunerSheet = true }
                                )
                            }
                        }
                        }
                    }
                }

                // 3. track title card
                if (!isFullScreenPanel && !isDominantIpodMode && !isBorderlessVideoPip) {
                    Box(modifier = Modifier.fillMaxWidth().padding(end = 3.dp, bottom = 3.dp)) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = 3.dp, y = 3.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(tokens.palette.ink)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(tokens.palette.surface)
                                .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
                                .combinedClickable(
                                    onClick = {},
                                    onLongClick = { showTrackMenuSheet = true }
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val fullSongLyricsContext = remember(safeTrackId, triLineBundle.items.size, healedTranslations.size) {
                                buildString(2048) {
                                    triLineBundle.items.take(80).forEach { item ->
                                        if (item.line1Original.isNotBlank()) {
                                            append(item.line1Original)
                                            append(' ')
                                        }
                                        val tr = item.line3Translation.ifBlank {
                                            healedTranslations[item.index].orEmpty()
                                        }
                                        if (tr.isNotBlank()) {
                                            append(tr)
                                            append(' ')
                                        }
                                    }
                                }
                            }
                            val activeLyricTranslation = remember(triLineBundle, activeLyricIdx, healedTranslations.size) {
                                val item = triLineBundle.items.getOrNull(activeLyricIdx)
                                item?.line3Translation?.ifBlank { healedTranslations[item.index].orEmpty() }.orEmpty()
                            }
                            val combinedActiveLyric = remember(activeLyricLine, activeLyricTranslation) {
                                if (activeLyricTranslation.isNotBlank()) {
                                    "$activeLyricLine $activeLyricTranslation"
                                } else {
                                    activeLyricLine
                                }
                            }
                            // Smooth rolling audio envelope (ignores twitchy per-beat spikes)
                            var smoothEnergy by remember(safeTrackId) { mutableStateOf(telemetry.overallEnergy) }
                            var smoothVocalMid by remember(safeTrackId) { mutableStateOf(telemetry.midEnergy) }
                            LaunchedEffect(telemetry.overallEnergy, telemetry.midEnergy, playback.isPlaying) {
                                if (!playback.isPlaying) {
                                    smoothEnergy *= 0.85f
                                    smoothVocalMid *= 0.85f
                                } else {
                                    smoothEnergy = (smoothEnergy * 0.84f) + (telemetry.overallEnergy * 0.16f)
                                    smoothVocalMid = (smoothVocalMid * 0.82f) + (telemetry.midEnergy * 0.18f)
                                }
                            }
                            val macroEnergyTier = when {
                                smoothEnergy < 0.34f -> 0
                                smoothEnergy < 0.60f -> 1
                                else -> 2
                            }
                            val candidateMood = remember(
                                safeTrackId,
                                playback.isPlaying,
                                combinedActiveLyric,
                                fullSongLyricsContext,
                                settings.karaokeStrength,
                                settings.reverbWet,
                                settings.playbackSpeed,
                                isRadioStream,
                                macroEnergyTier
                            ) {
                                BounzyMusicReactor.resolveMoodForTrack(
                                    track = track,
                                    isPlaying = playback.isPlaying,
                                    telemetry = telemetry,
                                    activeLyricLine = combinedActiveLyric,
                                    karaokeStrength = settings.karaokeStrength,
                                    reverbWet = settings.reverbWet,
                                    playbackSpeed = settings.playbackSpeed,
                                    isRadioStream = isRadioStream,
                                    fullLyricsContext = fullSongLyricsContext,
                                    sustainedEnergy = smoothEnergy,
                                    vocalPresence = smoothVocalMid
                                )
                            }
                            // Hysteresis mood hold: keeps each expression clear & stable (zero flickering)
                            var stableMood by remember(safeTrackId) { mutableStateOf(candidateMood) }
                            var lastMoodSwitchMs by remember(safeTrackId) { mutableStateOf(0L) }
                            var lastMoodLyric by remember(safeTrackId) { mutableStateOf(combinedActiveLyric) }
                            LaunchedEffect(
                                safeTrackId,
                                playback.isPlaying,
                                candidateMood,
                                settings.karaokeStrength,
                                settings.reverbWet,
                                settings.playbackSpeed
                            ) {
                                val now = android.os.SystemClock.uptimeMillis()
                                val isImmediateEvent = !playback.isPlaying || lastMoodSwitchMs == 0L ||
                                    settings.karaokeStrength >= 0.30f ||
                                    settings.playbackSpeed <= 0.88f ||
                                    settings.playbackSpeed >= 1.18f
                                val lyricChanged = combinedActiveLyric != lastMoodLyric && combinedActiveLyric.isNotBlank()
                                val minHoldMs = if (lyricChanged) 2800L else 4800L
                                if (candidateMood != stableMood) {
                                    if (isImmediateEvent || (now - lastMoodSwitchMs) >= minHoldMs) {
                                        stableMood = candidateMood
                                        lastMoodSwitchMs = now
                                        lastMoodLyric = combinedActiveLyric
                                    } else {
                                        val waitMs = (minHoldMs - (now - lastMoodSwitchMs)).coerceAtLeast(150L)
                                        kotlinx.coroutines.delay(waitMs)
                                        stableMood = candidateMood
                                        lastMoodSwitchMs = android.os.SystemClock.uptimeMillis()
                                        lastMoodLyric = combinedActiveLyric
                                    }
                                }
                            }
                            val reactiveMood = stableMood
                            val motionProfile = remember(reactiveMood) {
                                BounzyMusicReactor.motionProfileFor(reactiveMood)
                            }
                            val mascotCycle = androidx.compose.animation.core.rememberInfiniteTransition(
                                label = "np_mascot_musical_cycle"
                            )
                            val breathWave by mascotCycle.animateFloat(
                                initialValue = 0f,
                                targetValue = (2.0 * kotlin.math.PI).toFloat(),
                                animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                                    animation = androidx.compose.animation.core.tween(
                                        durationMillis = motionProfile.breathPeriodMs,
                                        easing = androidx.compose.animation.core.LinearEasing
                                    ),
                                    repeatMode = androidx.compose.animation.core.RepeatMode.Restart
                                ),
                                label = "np_mascot_breath"
                            )
                            val swayWave by mascotCycle.animateFloat(
                                initialValue = 0f,
                                targetValue = (2.0 * kotlin.math.PI).toFloat(),
                                animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                                    animation = androidx.compose.animation.core.tween(
                                        durationMillis = motionProfile.swayPeriodMs,
                                        easing = androidx.compose.animation.core.LinearEasing
                                    ),
                                    repeatMode = androidx.compose.animation.core.RepeatMode.Restart
                                ),
                                label = "np_mascot_sway"
                            )
                            val breathSin = kotlin.math.sin(breathWave.toDouble()).toFloat()
                            val swaySin = kotlin.math.sin(swayWave.toDouble()).toFloat()
                            val energyLift = (smoothEnergy * motionProfile.energyWeight).coerceIn(0f, 0.35f)
                            val targetScaleY = if (playback.isPlaying) {
                                (1.0f + breathSin * motionProfile.breathAmp + energyLift * 0.14f).coerceIn(0.95f, 1.09f)
                            } else {
                                0.97f
                            }
                            val targetScaleX = if (playback.isPlaying) {
                                (1.0f - breathSin * (motionProfile.breathAmp * 0.55f) + energyLift * 0.06f).coerceIn(0.96f, 1.06f)
                            } else {
                                0.98f
                            }
                            val targetHopPx = if (playback.isPlaying && motionProfile.maxLiftPx > 0.1f) {
                                -((breathSin * 0.5f + 0.5f) * motionProfile.maxLiftPx * (0.45f + smoothEnergy * 0.55f))
                                    .coerceIn(0f, motionProfile.maxLiftPx)
                            } else {
                                0f
                            }
                            val targetTilt = if (playback.isPlaying) {
                                (swaySin * motionProfile.swayDeg).coerceIn(-6.5f, 6.5f)
                            } else {
                                0f
                            }
                            val liveScaleY by animateFloatAsState(
                                targetValue = targetScaleY,
                                animationSpec = spring(
                                    dampingRatio = motionProfile.springDamping,
                                    stiffness = motionProfile.springStiffness
                                ),
                                label = "np_mascot_scale_y"
                            )
                            val liveScaleX by animateFloatAsState(
                                targetValue = targetScaleX,
                                animationSpec = spring(
                                    dampingRatio = motionProfile.springDamping,
                                    stiffness = motionProfile.springStiffness
                                ),
                                label = "np_mascot_scale_x"
                            )
                            val liveHopPx by animateFloatAsState(
                                targetValue = targetHopPx,
                                animationSpec = spring(
                                    dampingRatio = motionProfile.springDamping,
                                    stiffness = motionProfile.springStiffness
                                ),
                                label = "np_mascot_lift"
                            )
                            val liveTilt by animateFloatAsState(
                                targetValue = targetTilt,
                                animationSpec = spring(
                                    dampingRatio = motionProfile.springDamping,
                                    stiffness = motionProfile.springStiffness
                                ),
                                label = "np_mascot_sway_tilt"
                            )
                            var mascotTapKick by remember { mutableStateOf(0) }
                            val tapPopScale by animateFloatAsState(
                                targetValue = if (mascotTapKick % 2 == 1) 1.22f else 1f,
                                animationSpec = spring(dampingRatio = 0.30f, stiffness = 520f),
                                label = "np_mascot_tap_pop"
                            )
                            LaunchedEffect(mascotTapKick) {
                                if (mascotTapKick % 2 == 1) {
                                    delay(220L)
                                    mascotTapKick++
                                }
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(50.dp)
                                    .bouncyClick { mascotTapKick++ }
                            ) {
                                BounzeMascotCanvas(
                                    mood = reactiveMood,
                                    accentColor = tokens.palette.accent,
                                    secondaryColor = Color(0xFFFF9DE2),
                                    stableBodyColor = true,
                                    beatPulse = if (playback.isPlaying) telemetry.beatPulse else 0f,
                                    vocalLevel = if (playback.isPlaying) telemetry.centerVocalEnergy.coerceAtLeast(telemetry.midEnergy * 0.6f) else 0f,
                                    energy = if (playback.isPlaying) smoothEnergy else 0.25f,
                                    choreoSeed = BounzyMusicReactor.trackChoreoSeed(track),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .graphicsLayer {
                                            scaleX = (liveScaleX * tapPopScale).coerceIn(0.90f, 1.32f)
                                            scaleY = (liveScaleY * tapPopScale).coerceIn(0.92f, 1.36f)
                                            translationY = liveHopPx
                                            rotationZ = liveTilt
                                        }
                                )
                            }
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
                                    softWrap = false,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .basicMarquee(
                                            iterations = Int.MAX_VALUE,
                                            initialDelayMillis = 1200,
                                            repeatDelayMillis = 1500,
                                            spacing = MarqueeSpacing(28.dp),
                                            velocity = 36.dp
                                        )
                                )
                                Text(
                                    text = track?.artist ?: "Long-press for track options",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = stageMuted,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .basicMarquee(
                                            iterations = Int.MAX_VALUE,
                                            initialDelayMillis = 1600,
                                            repeatDelayMillis = 1800,
                                            spacing = MarqueeSpacing(28.dp),
                                            velocity = 32.dp
                                        )
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(tokens.palette.surface2)
                                    .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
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
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (track?.isFavorite == true) Color(0xFFFF9DE2) else tokens.palette.surface2)
                                    .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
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

                // 3B. hi-res spec marquee
                if (track != null && mode == "DECK" && !isDominantHeroStage) {
                    val khzText = if (track.sampleRateHz % 1000 == 0) {
                        "${track.sampleRateHz / 1000}KHZ"
                    } else {
                        String.format(Locale.US, "%.1fKHZ", track.sampleRateHz / 1000f)
                    }
                    val baseChunk = listOfNotNull(
                        track.codec.uppercase().takeIf { it.isNotBlank() },
                        "${track.bitDepth}-BIT",
                        khzText,
                        "${track.bitrateKbps} KBPS",
                        "${track.bpm} BPM",
                        if (track.id.startsWith("yt_") || track.id.startsWith("audius_") || track.id.startsWith("stream_")) "STREAM" else "LOCAL"
                    ).joinToString("   *   ")
                    val specLine = "$baseChunk   *   $baseChunk   *   "

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF111111))
                            .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = specLine,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            ),
                            color = Color(0xFFCCFF00),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .basicMarquee(
                                    iterations = Int.MAX_VALUE,
                                    initialDelayMillis = 0,
                                    repeatDelayMillis = 0,
                                    spacing = MarqueeSpacing(0.dp),
                                    velocity = 42.dp
                                )
                        )
                    }
                }

                // 4 & 5. all 12 seekbars + transport row
                if (!isFullScreenPanel && !isDominantIpodMode) {
                    if (!hideExternalProgressBar) {
                        Box(modifier = Modifier.fillMaxWidth().coachAnchor("coach_player_seekbar")) {
                        BounzeMultiStyleScrubber(
                            seekbarStyle = activeSeekbar,
                            peaksJson = extractedWaveformJson,
                            positionMs = playback.positionMs,
                            durationMs = playback.durationMs,
                            abStartFrac = playback.abLoopStartMs?.let { it.toFloat() / playback.durationMs.coerceAtLeast(1L) },
                            abEndFrac = playback.abLoopEndMs?.let { it.toFloat() / playback.durationMs.coerceAtLeast(1L) },
                            buddyId = companionBuddyId,
                            codecBadge = track?.codec ?: "HI-RES",
                            telemetry = telemetry,
                            isPlaying = playback.isPlaying,
                            onScrubbingChanged = onScrubbingChanged,
                            onSeekMs = onSeekMs
                        )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onCycleShuffle,
                            modifier = Modifier
                                .coachAnchor("coach_player_shuffle")
                                .minimumInteractiveComponentSize()
                                .testTag("np_shuffle_btn")
                        ) {
                            Icon(
                                Icons.Rounded.Shuffle,
                                contentDescription = "Shuffle",
                                tint = if (isShuf) tokens.palette.accent else stageMuted,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        BrutalMechanicalButton(
                            onClick = onPrev,
                            containerColor = tokens.palette.surface,
                            shadowOffset = 3.dp,
                            cornerRadius = 999.dp,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(56.dp).testTag("np_prev_btn")
                        ) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = stageInk, modifier = Modifier.size(28.dp))
                        }

                        BrutalMechanicalButton(
                            onClick = { onTogglePlay() },
                            containerColor = Color(0xFFCCFF00),
                            borderColor = Color(0xFF111111),
                            shadowOffset = 5.dp,
                            cornerRadius = 999.dp,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier
                                .size(76.dp)
                                .coachAnchor("coach_player_play")
                                .testTag("np_play_pause_btn")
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
                            containerColor = tokens.palette.surface,
                            shadowOffset = 3.dp,
                            cornerRadius = 999.dp,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(56.dp).testTag("np_next_btn")
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = stageInk, modifier = Modifier.size(28.dp))
                        }

                        IconButton(
                            onClick = onCycleRepeat,
                            modifier = Modifier
                                .coachAnchor("coach_player_repeat")
                                .minimumInteractiveComponentSize()
                                .testTag("np_repeat_btn")
                        ) {
                            Icon(
                                if (rep == RepeatModeState.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                contentDescription = "Repeat",
                                tint = if (rep != RepeatModeState.OFF) tokens.palette.accent else stageMuted,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            if (useTabletSplitDeck) {
                PlayerTabletSidePanel(
                    track = track,
                    playback = playback,
                    settings = settings,
                    triLineBundle = triLineBundle,
                    healedTranslations = healedTranslations,
                    activeLyricIdx = activeLyricIdx,
                    showTranslation = showTranslation,
                    showPronunciation = showPronunciation,
                    onSeekMs = onSeekMs,
                    onSelectTrack = onSelectTrack,
                    onOpenFullLyrics = {
                        if (triLineBundle.items.isEmpty() && track != null) {
                            onSelectLyricsProviderAndFetch(LyricsProvider.AUTO, track.title, track.artist)
                        }
                        mode = "LYRICS"
                    },
                    onOpenManageQueue = { showQueueManageOverlay = true },
                    onToggleTranslation = {
                        val next = !showTranslation
                        showTranslation = next
                        if (next && !hasAnyLine3Translation && track != null) {
                            lastRequestedTranslationTrackId = track.id
                            onTranslateLyrics(targetLangCode)
                        }
                    },
                    onKaraokeChange = onKaraokeChange,
                    onSpeedChange = onSpeedChange,
                    onFetchLyrics = { t -> onSelectLyricsProviderAndFetch(LyricsProvider.AUTO, t.title, t.artist) },
                    modifier = Modifier
                        .weight(0.52f)
                        .fillMaxHeight()
                        .padding(vertical = 4.dp)
                )
            }
            }

            // 6. solid opaque 5-icon bottom dock
            if (mode != "LYRICS") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isFullScreenPanel) tokens.palette.surface else Color.Transparent),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (isFullScreenPanel) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.2.dp)
                                .background(tokens.palette.borderColor)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .then(if (isTabletPlayer) Modifier.widthIn(max = 640.dp) else Modifier)
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = if (useTabletSplitDeck) 5.dp else 8.dp)
                            .padding(end = 3.dp, bottom = 3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = 3.dp, y = 3.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(tokens.palette.ink)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(tokens.palette.surface)
                                .border(2.4.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
                                .padding(5.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val dockItems = listOf(
                                Triple("DECK", Icons.Rounded.Album, "Cover"),
                                Triple("LYRICS", Icons.Rounded.Lyrics, "Lyrics"),
                                Triple("QUEUE", Icons.Rounded.QueueMusic, "Queue"),
                                Triple("EQ", Icons.Rounded.Tune, "Effects"),
                                Triple("INFO", Icons.Rounded.Info, "Info")
                            )
                            dockItems.forEach { (key, icon, cd) ->
                                val active = mode == key
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .coachAnchor("coach_player_dock_${key.lowercase()}")
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(if (active) Color(0xFFCCFF00) else Color.Transparent)
                                        .then(if (active) Modifier.border(2.dp, Color(0xFF111111), RoundedCornerShape(11.dp)) else Modifier)
                                        .bouncyClick {
                                            mode = key
                                            if (key == "LYRICS" && triLineBundle.items.isEmpty() && track != null) {
                                                onSelectLyricsProviderAndFetch(LyricsProvider.AUTO, track.title, track.artist)
                                            }
                                        }
                                        .testTag("np_dock_${key.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = cd,
                                        tint = if (active) Color(0xFF111111) else stageInk,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showQueueManageOverlay,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut()
        ) {
            BackHandler(enabled = true) { showQueueManageOverlay = false }
            var newPlName by remember { mutableStateOf("") }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(tokens.palette.bg)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .imePadding(),
                contentAlignment = Alignment.TopCenter
            ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 980.dp)
                    .fillMaxSize()
            ) {
                BrutalModalTopHeader(
                    title = "MANAGE UP NEXT",
                    subtitle = "${playback.queue.size} TRACKS · REORDER OR SAVE MIX",
                    headerBg = Color(0xFFFFD84D),
                    onClose = { showQueueManageOverlay = false }
                )

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f).brutalElasticOverscroll(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = navBottomInset + 28.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = newPlName,
                                onValueChange = { newPlName = it },
                                placeholder = { Text("Save queue as playlist...") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            BrutalMechanicalButton(
                                onClick = {
                                    onSaveQueueAsPlaylist(newPlName.ifBlank { "BOUNZE! Mix" })
                                    newPlName = ""
                                    onTriggerSlapStamp("MIX SAVED!", Color(0xFFCCFF00))
                                },
                                containerColor = Color(0xFFCCFF00),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Text(
                                    "SAVE",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = Color(0xFF111111)
                                )
                            }
                        }
                    }

                    itemsIndexed(playback.queue, key = { idx, t -> "mng_${t.id}_$idx" }) { idx, item ->
                        val isCur = idx == playback.queueIndex
                        Box(modifier = Modifier.fillMaxWidth().padding(end = 3.dp, bottom = 3.dp)) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .offset(x = 3.dp, y = 3.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(tokens.palette.ink)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isCur) Color(0xFFCCFF00) else tokens.palette.surface)
                                    .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                                    .clickable { onSelectTrack(item) }
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%02d", idx + 1),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = if (isCur) Color(0xFF111111) else tokens.palette.inkMuted
                                )
                                GenerativeAlbumCover(track = item, size = 40.dp, cornerRadius = 8.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black),
                                        color = if (isCur) Color(0xFF111111) else tokens.palette.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.artist,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isCur) Color(0xFF282433) else tokens.palette.inkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (idx > 0) Color(0xFF7CD4FF) else tokens.palette.surface2)
                                        .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                        .bouncyClick { if (idx > 0) onMoveQueueItem(idx, idx - 1) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (idx < playback.queue.lastIndex) Color(0xFFFF9DE2) else tokens.palette.surface2)
                                        .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                        .bouncyClick { if (idx < playback.queue.lastIndex) onMoveQueueItem(idx, idx + 1) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
            }
        }

        CuteSparkleOverlay(burstKey = sparkleBurstKey)

        if (mode == "VIDEO") {
            BounzeCoachMarkOverlay(
                screenId = "player_video",
                steps = BounzeCoachMarkStore.playerVideoSteps
            )
        }
    }

    if (showCastPickerSheet) {
        com.example.orng.system.BounzeCastPickerSheet(
            track = track,
            stageStyleId = resolvedCastStageStyleId,
            activeLyricLine = activeLyricLine,
            isPlaying = playback.isPlaying,
            isVideoMode = mode == "VIDEO",
            onDismiss = { showCastPickerSheet = false }
        )
    }

    if (showLyricsSourceDialog) {
        LyricsSourceFullScreen(
            initialTitle = track?.title.orEmpty(),
            initialArtist = track?.artist.orEmpty(),
            preferredProviderId = settings.preferredLyricsProviderId,
            onSelectProvider = { prov, customT, customA ->
                onSelectLyricsProviderAndFetch(prov, customT, customA)
            },
            onDismiss = { showLyricsSourceDialog = false }
        )
    }

    if (showTrackMenuSheet && track != null) {
        PlayerTrackMenuBottomSheet(
            track = track,
            playback = playback,
            isDisliked = isDisliked,
            bookmarksCount = bookmarks.size,
            onDismiss = { showTrackMenuSheet = false },
            onToggleFavorite = onToggleFavorite,
            onToggleDislike = onToggleDislike,
            onOpenSongDetector = onOpenSongDetector,
            onOpenFullScreenVisualizer = onOpenFullScreenVisualizer,
            onOpenParty = onOpenParty,
            onOpenCastPicker = { showCastPickerSheet = true },
            onOpenAddPlaylist = { showAddPlaylistDialog = true },
            onSetMode = { mode = it },
            onStartTrackRadio = onStartTrackRadio,
            onOpenDeleteConfirm = { showDeleteConfirm = true },
            onEditTags = onEditTags,
            onDownloadCurrentTrack = onDownloadCurrentTrack,
            onOpenQueueManage = { showQueueManageOverlay = true },
            onOpenBookmark = { showBookmarkDialog = true },
            onOpenTrimmer = { showTrimmerDialog = true },
            onOpenSkinPicker = { showSkinPickerSheet = true },
            onOpenCreativeStudio = onOpenCreativeStudio,
            onCollapse = onCollapse,
            onOpenFullDsp = onOpenFullDsp,
            onSetAbLoop = onSetAbLoop,
            onOpenQuickJump = onOpenQuickJump,
            onOpenSettings = onOpenSettings
        )
    }

    if (showSkinPickerSheet) {
        PlayerSeekbarStudioDialog(
            track = track,
            playback = playback,
            activeSeekbar = activeSeekbar,
            extractedWaveformJson = extractedWaveformJson,
            companionBuddyId = companionBuddyId,
            telemetry = telemetry,
            navBottomInset = navBottomInset,
            onDismiss = { showSkinPickerSheet = false },
            onOpenStages = {
                showSkinPickerSheet = false
                showStageGridSheet = true
            },
            onScrubbingChanged = onScrubbingChanged,
            onSeekMs = onSeekMs,
            onSelectSeekbarStyle = onSelectSeekbarStyle
        )
    }

    if (showStageGridSheet) {
        PlayerStageGridDialog(
            settings = settings,
            navBottomInset = navBottomInset,
            onDismiss = { showStageGridSheet = false },
            onOpenSeekbars = {
                showStageGridSheet = false
                showSkinPickerSheet = true
            },
            onSelectSkin = onSelectSkin,
            onSetVisualizerMode = onSetVisualizerMode,
            onSetStageMode = onSetStageMode
        )
    }

    if (showBookmarkDialog && track != null) {
        PlayerBookmarkStudioDialog(
            track = track,
            positionMs = playback.positionMs,
            bookmarks = bookmarks,
            navBottomInset = navBottomInset,
            onDismiss = { showBookmarkDialog = false },
            onAddBookmark = { id, pos, note ->
                onAddBookmark(id, pos, note)
                showBookmarkDialog = false
                onTriggerSlapStamp("BOOKMARKED!", Color(0xFF7CD4FF))
            },
            onSeekMs = { pos ->
                onSeekMs(pos)
                showBookmarkDialog = false
            }
        )
    }

    if (showTrimmerDialog && track != null) {
        val dur = playback.durationMs.coerceAtLeast(5000L)
        val startMs = playback.abLoopStartMs ?: 0L
        val endMs = playback.abLoopEndMs ?: minOf(dur, startMs + 15_000L)
        ExportWavClipFullScreen(
            track = track,
            durationMs = dur,
            initialStartMs = startMs,
            initialEndMs = endMs,
            onExportWav = onExportWavTrim,
            onDismiss = { showTrimmerDialog = false }
        )
    }

    if (showVisTunerSheet) {
        ModalBottomSheet(
            onDismissRequest = { showVisTunerSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            sheetMaxWidth = 680.dp,
            containerColor = tokens.palette.bg,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            dragHandle = null,
            contentWindowInsets = { WindowInsets(0) }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .border(2.6.dp, tokens.palette.borderColor, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFC7B8FF))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "VISUALIZER TUNER",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                            color = Color(0xFF111111)
                        )
                        Text(
                            "REALTIME GEOMETRY, PALETTE & MOTION",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold, fontSize = 9.5.sp),
                            color = Color(0xFF282433)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF111111))
                            .bouncyClick { showVisTunerSheet = false },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
                Box(modifier = Modifier.fillMaxWidth().height(2.4.dp).background(tokens.palette.borderColor))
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
                    onShowToast = onShowToast,
                    appWideEnabled = settings.appWideVisualizerBg,
                    appWideOpacity = settings.appWideVisualizerOpacity,
                    visFpsCap = settings.visFpsCap,
                    visFadeControlsSec = settings.visFadeControlsSec,
                    visKeepScreenOn = settings.visKeepScreenOn,
                    onSetAppWideEnabled = onSetAppWideVisualizer,
                    onSetAppWideOpacity = onSetAppWideVisualizerOpacity,
                    onTogglePlay = onTogglePlay,
                    onSkipPrev = onPrev,
                    onSkipNext = onNext
                )
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showAddPlaylistDialog && track != null) {
        PlayerAddPlaylistDialog(
            track = track,
            playlists = playlists,
            navBottomInset = navBottomInset,
            onDismiss = { showAddPlaylistDialog = false },
            onAddTrackToPlaylist = { plId, tId ->
                onAddTrackToPlaylist(plId, tId)
                showAddPlaylistDialog = false
            }
        )
    }

    if (showDeleteConfirm && track != null) {
        PlayerDeleteConfirmDialog(
            track = track,
            onDismiss = { showDeleteConfirm = false },
            onConfirmDelete = {
                showDeleteConfirm = false
                onDeleteTrack(track)
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlayerLyricsModePanel(
    track: TrackEntity?,
    playback: PlaybackUiState,
    settings: OrngSettingsState,
    triLineBundle: TriLineParsedBundle,
    parsedLyrics: ParsedLyrics,
    lyricRule: LyricDisplayRule,
    targetLangCode: String,
    healedTranslations: Map<Int, String>,
    activeLyricIdx: Int,
    effectiveLyricsPosMs: Long,
    playerActiveLinePlan: com.example.orng.lyrics.TimedLyricLinePlan?,
    playerVocalSnap: com.example.orng.lyrics.LiveVocalSyncSnapshot,
    isRadioStream: Boolean,
    radioDriftMs: Long,
    offsetMs: Long,
    lyricsLatencyPreset: AudioLatencyPreset,
    showTranslation: Boolean,
    hasAnyLine3Translation: Boolean,
    showPronunciation: Boolean,
    pronunciationLrc: String,
    showKaraokeBar: Boolean,
    showLyricsSyncBar: Boolean,
    lyricsFetchStatus: LyricsFetchStatus,
    videoSessionActive: Boolean,
    videoIsLivePlaying: Boolean,
    safeTop: Dp,
    navBottomInset: Dp,
    stageInk: Color,
    stageMuted: Color,
    onReturnFromLyrics: () -> Unit,
    onOpenTrackMenu: () -> Unit,
    onTogglePlay: () -> Unit,
    onOpenVideo: () -> Unit,
    onOpenLyricsSource: () -> Unit,
    onToggleTranslation: () -> Unit,
    onTogglePronunciationClick: () -> Unit,
    onToggleKaraokeBar: () -> Unit,
    onToggleSyncBar: () -> Unit,
    onCycleLatencyPreset: () -> Unit,
    onAdjustSyncOffset: (Long) -> Unit,
    onKaraokeChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    onFetchLyrics: () -> Unit,
    onSeekLyricLine: (Long) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val lyricsListState = rememberLazyListState()
    LaunchedEffect(activeLyricIdx) {
        if (activeLyricIdx >= 0 && activeLyricIdx < triLineBundle.items.size) {
            runCatching {
                lyricsListState.animateScrollToItem((activeLyricIdx - 1).coerceAtLeast(0))
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(tokens.palette.surface)
                .padding(top = safeTop)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = onReturnFromLyrics,
                        onLongClick = onOpenTrackMenu
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GenerativeAlbumCover(track = track, size = 44.dp, cornerRadius = 9.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track?.title ?: "No Track Loaded",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                        color = stageInk,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 1000, repeatDelayMillis = 1500, spacing = MarqueeSpacing(24.dp), velocity = 36.dp)
                    )
                    Text(
                        text = "${track?.artist ?: "Tap Library"} · Tap to return",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = stageMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFCCFF00))
                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                        .bouncyClick { onTogglePlay() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play or Pause",
                        tint = Color(0xFF111111),
                        modifier = Modifier.size(21.dp)
                    )
                }
                TopRightVideoIconButton(
                    isVideoActive = videoSessionActive,
                    isPlaying = playback.isPlaying || videoIsLivePlaying,
                    onClick = onOpenVideo
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(Color(0xFF7CD4FF)).border(2.dp, Color(0xFF111111), RoundedCornerShape(11.dp)).bouncyClick { onOpenLyricsSource() },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.CloudDownload, contentDescription = "Lyrics Source", tint = Color(0xFF111111), modifier = Modifier.size(19.dp)) }
                Box(
                    modifier = Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(if (showTranslation) Color(0xFFFFD84D) else tokens.palette.surface).border(2.dp, tokens.palette.borderColor, RoundedCornerShape(11.dp)).bouncyClick { onToggleTranslation() },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.Translate, contentDescription = "Translate", tint = if (showTranslation) Color(0xFF111111) else tokens.palette.ink, modifier = Modifier.size(19.dp)) }
                Box(
                    modifier = Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(if (showPronunciation) Color(0xFFC7B8FF) else tokens.palette.surface).border(2.dp, tokens.palette.borderColor, RoundedCornerShape(11.dp)).bouncyClick { onTogglePronunciationClick() },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.RecordVoiceOver, contentDescription = "Pronunciation", tint = if (showPronunciation) Color(0xFF111111) else tokens.palette.ink, modifier = Modifier.size(19.dp)) }
                Box(
                    modifier = Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(if (showKaraokeBar || settings.karaokeStrength > 0.05f) Color(0xFFFF9DE2) else tokens.palette.surface).border(2.dp, tokens.palette.borderColor, RoundedCornerShape(11.dp)).bouncyClick { onToggleKaraokeBar() },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.MicOff, contentDescription = "Karaoke Vocal Removal", tint = if (showKaraokeBar || settings.karaokeStrength > 0.05f) Color(0xFF111111) else tokens.palette.ink, modifier = Modifier.size(19.dp)) }
                Box(
                    modifier = Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(if (showLyricsSyncBar || offsetMs != 0L) Color(0xFFCCFF00) else tokens.palette.surface).border(2.dp, tokens.palette.borderColor, RoundedCornerShape(11.dp)).bouncyClick { onToggleSyncBar() },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.Sync, contentDescription = "Lyrics Sync Timing", tint = if (showLyricsSyncBar || offsetMs != 0L) Color(0xFF111111) else tokens.palette.ink, modifier = Modifier.size(19.dp)) }
            }

            AnimatedVisibility(visible = showLyricsSyncBar, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(tokens.palette.surface2).border(2.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (isRadioStream) "RADIO DRIFT: ${if (radioDriftMs > 0) "+" else ""}${radioDriftMs}ms" else "SYNC OFFSET: ${if (offsetMs > 0) "+" else ""}${offsetMs}ms",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                            color = tokens.palette.ink
                        )
                        if (!isRadioStream) {
                            OrngPillBadge(
                                text = lyricsLatencyPreset.label,
                                bgColor = Color(0xFFC7B8FF),
                                contentColor = Color(0xFF111111),
                                useMono = true,
                                modifier = Modifier.bouncyClick {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onCycleLatencyPreset()
                                }
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf("-0.5s" to -500L, "-0.1s" to -100L, "RESET" to 0L, "+0.1s" to 100L, "+0.5s" to 500L).forEach { (lbl, delta) ->
                            Box(
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(if (delta == 0L) Color(0xFFFFD84D) else Color(0xFFCCFF00)).border(1.6.dp, Color(0xFF111111), RoundedCornerShape(8.dp)).bouncyClick {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onAdjustSyncOffset(delta)
                                }.padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = lbl, style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp), color = Color(0xFF111111))
                            }
                        }
                    }
                    if (!isRadioStream && track != null && parsedLyrics.isSynced) {
                        val vocalScanCtx = LocalContext.current
                        var isScanningVocalAlign by remember(track.id) { mutableStateOf(false) }
                        val syncScope = rememberCoroutineScope()
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (isScanningVocalAlign) Color(0xFFFFD84D) else Color(0xFF111111))
                                .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                                .bouncyClick {
                                    if (isScanningVocalAlign) return@bouncyClick
                                    isScanningVocalAlign = true
                                    syncScope.launch {
                                        val scan = com.example.orng.lyrics.LocalTrackVocalOffsetScanner.scanExactOffset(
                                            context = vocalScanCtx,
                                            trackId = "${track.id}_force_${System.currentTimeMillis() / 1000L}",
                                            uriString = track.uriString,
                                            parsedLyrics = parsedLyrics
                                        )
                                        isScanningVocalAlign = false
                                        if (scan != null && kotlin.math.abs(scan.offsetMs) >= 150L) {
                                            onAdjustSyncOffset(0L)
                                            onAdjustSyncOffset(scan.offsetMs)
                                        } else {
                                            onAdjustSyncOffset(0L)
                                        }
                                    }
                                }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isScanningVocalAlign) "SCANNING VOCALS FOR EXACT TIMING..." else "AUTO-ALIGN TO REAL VOCALS",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                                color = if (isScanningVocalAlign) Color(0xFF111111) else Color(0xFFCCFF00)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = showKaraokeBar) {
                var activeKaraokeMode by remember(settings.karaokeMode) {
                    mutableStateOf(settings.karaokeMode.ifBlank { "INSTRUMENTAL" })
                }
                var activePresetId by remember(settings.karaokePresetId) {
                    mutableStateOf(settings.karaokePresetId.ifBlank { "studio_pop" })
                }
                val karaokeAudioTelemetry by com.example.orng.audio.AudioAnalysisBus.telemetry.collectAsState()
                val liveKaraokeTelemetry = remember(karaokeAudioTelemetry.overallEnergy, settings.karaokeStrength, activeKaraokeMode) {
                    com.example.orng.audio.OrngPlaybackService.karaokeProcessor.getTelemetry()
                }
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(tokens.palette.surface2).border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "KTV KARAOKE STAGE",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                            color = tokens.palette.ink
                        )
                        if (settings.karaokeStrength > 0.04f) {
                            Text(
                                text = String.format(Locale.US, "NULL -%.1fdB · CTR %d%%", liveKaraokeTelemetry.vocalSuppressionDb, (liveKaraokeTelemetry.centerCorrelation * 100f).toInt()),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.5.sp),
                                color = tokens.palette.accent
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(text = "VOCAL CUT", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.ink)
                        Slider(value = settings.karaokeStrength.coerceIn(0f, 1f), onValueChange = onKaraokeChange, modifier = Modifier.weight(1f))
                        Text(text = "${(settings.karaokeStrength * 100).toInt()}%", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.accent)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf(
                            "OFF" to (0f to com.example.orng.audio.KaraokeEngineMode.INSTRUMENTAL),
                            "GUIDE" to (0.72f to com.example.orng.audio.KaraokeEngineMode.GUIDE_VOCAL),
                            "DUET" to (0.85f to com.example.orng.audio.KaraokeEngineMode.DUET_BALANCE),
                            "PURE" to (1.0f to com.example.orng.audio.KaraokeEngineMode.INSTRUMENTAL),
                            "VOCAL" to (1.0f to com.example.orng.audio.KaraokeEngineMode.VOCAL_ISOLATE)
                        ).forEach { (lbl, pair) ->
                            val (targetStrength, targetMode) = pair
                            val picked = if (lbl == "OFF") {
                                settings.karaokeStrength <= 0.05f
                            } else {
                                settings.karaokeStrength > 0.05f &&
                                    activeKaraokeMode.equals(targetMode.name, ignoreCase = true) &&
                                    (lbl != "PURE" || settings.karaokeStrength >= 0.80f)
                            }
                            Box(
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(if (picked) Color(0xFFFF9DE2) else tokens.palette.surface).border(1.6.dp, Color(0xFF111111), RoundedCornerShape(8.dp)).bouncyClick {
                                    activeKaraokeMode = targetMode.name
                                    com.example.orng.audio.OrngPlaybackService.karaokeProcessor.setMode(targetMode)
                                    onKaraokeChange(targetStrength)
                                }.padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = lbl, style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.5.sp), color = if (picked) Color(0xFF111111) else tokens.palette.ink, maxLines = 1)
                            }
                        }
                    }
                    // Studio genre preset strip
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        com.example.orng.audio.KaraokeStudioPreset.entries.forEach { preset ->
                            val picked = activePresetId.equals(preset.id, ignoreCase = true) && settings.karaokeStrength > 0.05f
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (picked) Color(0xFFCCFF00) else tokens.palette.surface)
                                    .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(7.dp))
                                    .bouncyClick {
                                        activePresetId = preset.id
                                        activeKaraokeMode = preset.mode.name
                                        com.example.orng.audio.OrngPlaybackService.karaokeProcessor.applyPreset(preset, keepStrength = false)
                                        onKaraokeChange(preset.defaultStrength)
                                    }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = preset.label.uppercase(Locale.US),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.sp),
                                    color = if (picked) Color(0xFF111111) else tokens.palette.ink,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        val keyTag = track?.musicalKey?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                        Text(
                            text = if (abs(settings.pitchShiftSemitones) < 0.05f) "KEY 0$keyTag" else String.format(Locale.US, "KEY %+.0f ST", settings.pitchShiftSemitones),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.5.sp),
                            color = tokens.palette.ink
                        )
                        Spacer(Modifier.width(2.dp))
                        listOf("-2" to -2f, "-1" to -1f, "ORIG" to 0f, "+1" to 1f, "+2" to 2f).forEach { (lbl, step) ->
                            Box(
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(7.dp)).background(if (step == 0f && abs(settings.pitchShiftSemitones) < 0.05f) Color(0xFFCCFF00) else tokens.palette.surface).border(1.5.dp, Color(0xFF111111), RoundedCornerShape(7.dp)).bouncyClick {
                                    val nextSt = if (step == 0f) 0f else (settings.pitchShiftSemitones + step).coerceIn(-12f, 12f)
                                    onPitchChange(nextSt)
                                }.padding(vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = lbl, style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.5.sp), color = if (step == 0f && abs(settings.pitchShiftSemitones) < 0.05f) Color(0xFF111111) else tokens.palette.ink, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(2.2.dp).background(tokens.palette.borderColor))

        // 3-2-1 KTV visual lead-in countdown cue before vocal entrances after long instrumental breaks
        if (parsedLyrics.isSynced && triLineBundle.items.isNotEmpty() && playback.isPlaying) {
            val nextIdx = if (activeLyricIdx < 0) 0 else (activeLyricIdx + 1)
            val nextItem = triLineBundle.items.getOrNull(nextIdx)
            val prevEndMs = if (activeLyricIdx >= 0) {
                triLineBundle.items.getOrNull(activeLyricIdx)?.let { it.endTimestampMs.takeIf { e -> e > it.timestampMs } ?: (it.timestampMs + 3200L) } ?: 0L
            } else 0L
            val gapBeforeNext = if (nextItem != null) nextItem.timestampMs - prevEndMs else 0L
            val timeToNextMs = if (nextItem != null) nextItem.timestampMs - effectiveLyricsPosMs else -1L
            val showCountdown = nextItem != null &&
                (activeLyricIdx < 0 || gapBeforeNext >= 2_500L) &&
                timeToNextMs in 150L..3_500L

            AnimatedVisibility(visible = showCountdown, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                val secsLeft = ((timeToNextMs + 850L) / 1000L).coerceIn(1L, 3L).toInt()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF141621))
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "GET READY TO SING",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                        color = Color(0xFFCCFF00)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        for (dot in 3 downTo 1) {
                            val lit = dot >= secsLeft
                            Box(
                                modifier = Modifier
                                    .size(if (dot == secsLeft) 22.dp else 16.dp)
                                    .clip(CircleShape)
                                    .background(if (lit) Color(0xFFFF9DE2) else Color(0x33FFFFFF))
                                    .border(1.5.dp, Color.White, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$dot",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                                    color = if (lit) Color(0xFF111111) else Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        if (triLineBundle.items.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                OrngCard(containerColor = Color(0xFFFFD84D)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = if (lyricsFetchStatus.isLoading) lyricsFetchStatus.message else "NO LYRICS LOADED", style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), textAlign = TextAlign.Center)
                        Box(modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xFF111111)).bouncyClick { onFetchLyrics() }.padding(horizontal = 16.dp, vertical = 10.dp)) {
                            Text("FETCH LYRICS", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black), color = Color(0xFFCCFF00))
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                state = lyricsListState,
                modifier = Modifier.fillMaxWidth().weight(1f).brutalElasticOverscroll(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = navBottomInset + 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(triLineBundle.items, key = { idx, it -> "np_lrc_${idx}_${it.timestampMs}" }) { idx, item ->
                    val isCurrent = idx == activeLyricIdx
                    val isPast = activeLyricIdx >= 0 && idx < activeLyricIdx
                    val line1Primary = item.line1Original
                    val line2Secondary = item.line2Secondary
                    val line3English = item.line3Translation.ifBlank { healedTranslations[idx].orEmpty() }
                    val lineProgress = if (isCurrent && parsedLyrics.isSynced && effectiveLyricsPosMs >= 0L) {
                        if (playerActiveLinePlan?.lineIndex == idx) {
                            playerVocalSnap.voiceAdjustedProgress.coerceIn(0f, 1f)
                        } else {
                            TriLineLyricsResolver.computeLineProgress(item, effectiveLyricsPosMs)
                        }
                    } else if (isPast) 1f else 0f

                    val cardBg = if (isCurrent) Color(0xFFCCFF00) else tokens.palette.surface
                    val primaryInk = if (isCurrent) Color(0xFF111111) else tokens.palette.ink
                    val shadowDp = if (isCurrent) 4.dp else 2.dp

                    Box(modifier = Modifier.fillMaxWidth().padding(end = shadowDp, bottom = shadowDp)) {
                        Box(modifier = Modifier.matchParentSize().offset(x = shadowDp, y = shadowDp).clip(RoundedCornerShape(14.dp)).background(tokens.palette.ink))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(cardBg)
                                .border(width = if (isCurrent) 2.6.dp else 1.8.dp, color = if (isCurrent) Color(0xFF111111) else tokens.palette.borderColor, shape = RoundedCornerShape(14.dp))
                                .bouncyClick {
                                    if (parsedLyrics.isSynced) {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        onSeekLyricLine(item.timestampMs)
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = if (isCurrent) 14.dp else 11.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            if (isCurrent && parsedLyrics.isSynced) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = LrcParser.formatTimestamp(item.timestampMs), style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp), color = Color(0xFF111111))
                                    Box(modifier = Modifier.width(72.dp).height(5.dp).clip(CircleShape).background(Color(0x33111111))) {
                                        Box(modifier = Modifier.fillMaxWidth(lineProgress.coerceIn(0.06f, 1f)).fillMaxHeight().background(Color(0xFF111111)))
                                    }
                                }
                            }
                            if (isCurrent && playerActiveLinePlan != null && playerActiveLinePlan.lineIndex == idx) {
                                VoiceSyncedSyllableLine(
                                    plan = playerActiveLinePlan,
                                    fallbackText = line1Primary,
                                    snapshot = playerVocalSnap,
                                    granularity = com.example.orng.lyrics.VoiceSyncGranularity.SYLLABLE,
                                    isActiveLine = true,
                                    isPassedLine = false,
                                    fontSize = (settings.lyricsFontSizeSp + 3f).sp,
                                    activeColor = Color(0xFF111111),
                                    sungColor = Color(0xFF111111),
                                    upcomingColor = Color(0xFF111111).copy(alpha = 0.42f),
                                    activePillBg = Color(0xFFFFD84D),
                                    activePillInk = Color(0xFF111111)
                                )
                            } else {
                                Text(
                                    text = line1Primary,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = if (isCurrent) FontWeight.Black else FontWeight.Bold,
                                        fontSize = if (isCurrent) (settings.lyricsFontSizeSp + 3f).sp else (settings.lyricsFontSizeSp - 1f).coerceAtLeast(15f).sp,
                                        lineHeight = (settings.lyricsFontSizeSp + 7f).sp
                                    ),
                                    color = primaryInk
                                )
                            }
                            val showLine2 = line2Secondary.isNotBlank() &&
                                !line2Secondary.equals(line1Primary, ignoreCase = true) &&
                                (showPronunciation || lyricRule == LyricDisplayRule.ROMANIZED_NON_LATIN_TRILINE || lyricRule == LyricDisplayRule.FILIPINO_BAYBAYIN_TRILINE)
                            if (showLine2) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(if (lyricRule == LyricDisplayRule.FILIPINO_BAYBAYIN_TRILINE) Color(0xFF7CD4FF) else Color(0xFFC7B8FF))
                                        .border(1.4.dp, Color(0xFF111111), RoundedCornerShape(7.dp))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(text = line2Secondary, style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                                }
                            }
                            if (showTranslation && line3English.isNotBlank()) {
                                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Box(modifier = Modifier.fillMaxWidth().height(1.2.dp).background(if (isCurrent) Color(0xFF111111).copy(alpha = 0.28f) else tokens.palette.ink.copy(alpha = 0.16f)))
                                    Text(text = line3English, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, lineHeight = 20.sp), color = if (isCurrent) Color(0xFF1C1C22) else tokens.palette.inkMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlayerVideoModePanel(
    track: TrackEntity?,
    playback: PlaybackUiState,
    telemetry: AudioTelemetry,
    triLineBundle: TriLineParsedBundle,
    healedTranslations: Map<Int, String>,
    videoLivePosMs: Long,
    offsetMs: Long,
    autoVocalOffsetMs: Long = 0L,
    showVideoLyricsPanel: Boolean,
    onOpenFullLyrics: () -> Unit,
    onFireReaction: (ImageVector, Color) -> Unit,
    onPrev: () -> Unit,
    onSwitchToAudio: () -> Unit,
    onNext: () -> Unit,
    onFetchLyrics: (TrackEntity) -> Unit,
    onSaveMp4: () -> Unit,
    onSelectTrack: (TrackEntity) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val upNextTracks = remember(playback.queue, playback.queueIndex) {
        if (playback.queue.size <= 1) emptyList()
        else {
            val after = playback.queue.drop((playback.queueIndex + 1).coerceAtMost(playback.queue.size))
            val wrapped = if (after.size < 3) after + playback.queue.take(playback.queueIndex) else after
            wrapped.take(3)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .brutalElasticOverscroll()
            .verticalScroll(rememberScrollState())
            .padding(top = 6.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 4.dp, y = 4.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(tokens.palette.ink)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(tokens.palette.surface)
                    .border(2.4.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OrngPillBadge(text = "VIDEO", bgColor = Color(0xFF7CD4FF), contentColor = Color(0xFF111111), useMono = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(Color(0xFFCCFF00))
                                .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                                .bouncyClick { onOpenFullLyrics() }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "FULL LYRICS",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                                color = Color(0xFF111111)
                            )
                        }
                        VideoReactionIconChip(Icons.Rounded.Favorite, Color(0xFFFF6B8B)) { onFireReaction(Icons.Rounded.Favorite, Color(0xFFFF6B8B)) }
                        VideoReactionIconChip(Icons.Rounded.LocalFireDepartment, Color(0xFFFFB547)) { onFireReaction(Icons.Rounded.LocalFireDepartment, Color(0xFFFFB547)) }
                        VideoReactionIconChip(Icons.Rounded.Bolt, Color(0xFFCCFF00)) { onFireReaction(Icons.Rounded.Bolt, Color(0xFFCCFF00)) }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = track?.title ?: "No Track Selected",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                        color = tokens.palette.ink,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 1000, repeatDelayMillis = 1400, spacing = MarqueeSpacing(26.dp), velocity = 34.dp)
                    )
                    Text(
                        text = track?.artist ?: "BOUNZE",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                        color = tokens.palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                PlayerVideoSpectrumRibbon(telemetry = telemetry, modifier = Modifier.fillMaxWidth().height(34.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BrutalMechanicalButton(onClick = onPrev, containerColor = tokens.palette.surface2, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = null, tint = tokens.palette.ink, modifier = Modifier.size(18.dp))
                            Text("PREV", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.ink)
                        }
                    }
                    BrutalMechanicalButton(onClick = onSwitchToAudio, containerColor = Color(0xFFCCFF00), modifier = Modifier.weight(1.3f), contentPadding = PaddingValues(vertical = 10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Rounded.Headphones, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(17.dp))
                            Text("AUDIO", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                        }
                    }
                    BrutalMechanicalButton(onClick = onNext, containerColor = tokens.palette.surface2, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("NEXT", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.ink)
                            Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = tokens.palette.ink, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                if (showVideoLyricsPanel) {
                    val videoLyricIdx = remember(triLineBundle, videoLivePosMs, offsetMs, autoVocalOffsetMs) {
                        if (!triLineBundle.parsed.isSynced || triLineBundle.items.isEmpty()) -1
                        else LrcParser.activeLineIndex(parsed = triLineBundle.parsed, positionMs = videoLivePosMs, userOffsetMs = offsetMs, autoOffsetMs = autoVocalOffsetMs)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF12141E))
                            .border(2.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            OrngPillBadge(text = if (triLineBundle.parsed.isSynced) "LIVE VIDEO SYNC" else "LYRICS", bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF111111), useMono = true)
                            if (triLineBundle.items.isEmpty() && track != null) {
                                Text(
                                    text = "FETCH",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = Color(0xFF7CD4FF),
                                    modifier = Modifier.bouncyClick { onFetchLyrics(track) }
                                )
                            }
                        }
                        if (triLineBundle.items.isEmpty()) {
                            Text(text = "Tap FETCH to load synced lyrics alongside this music video.", style = MaterialTheme.typography.bodySmall, color = Color(0xFFCBD5E1))
                        } else {
                            val startWindow = (videoLyricIdx - 1).coerceAtLeast(0)
                            val endWindow = (videoLyricIdx + 3).coerceAtMost(triLineBundle.items.lastIndex)
                            for (li in startWindow..endWindow) {
                                val lItem = triLineBundle.items[li]
                                val activeLine = li == videoLyricIdx
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (activeLine) Color(0xFFCCFF00) else Color.White.copy(alpha = 0.06f))
                                        .padding(horizontal = 10.dp, vertical = if (activeLine) 9.dp else 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = lItem.line1Original,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = tokens.displayFont, fontWeight = if (activeLine) FontWeight.Black else FontWeight.SemiBold),
                                        color = if (activeLine) Color(0xFF111111) else Color.White.copy(alpha = 0.72f)
                                    )
                                    if (lItem.line2Secondary.isNotBlank()) {
                                        Text(text = lItem.line2Secondary, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (activeLine) Color(0xFF282B36) else Color(0xFF7CD4FF))
                                    }
                                    val l3 = lItem.line3Translation.ifBlank { healedTranslations[li].orEmpty() }
                                    if (l3.isNotBlank()) {
                                        Text(text = l3, style = MaterialTheme.typography.labelSmall, color = if (activeLine) Color(0xFF1B1E28) else Color(0xFFFF9DE2))
                                    }
                                }
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BrutalMechanicalButton(onClick = onSaveMp4, containerColor = Color(0xFF7CD4FF), modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 9.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Rounded.Download, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                            Text("SAVE MP4", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp), color = Color(0xFF111111))
                        }
                    }
                    BrutalMechanicalButton(onClick = onOpenFullLyrics, containerColor = Color(0xFFFFD84D), modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 9.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Rounded.Lyrics, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                            Text("LYRICS", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp), color = Color(0xFF111111))
                        }
                    }
                }
            }
        }

        if (upNextTracks.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(text = "UP NEXT IN QUEUE", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, letterSpacing = 1.sp), color = tokens.palette.inkMuted)
                upNextTracks.forEach { nextTrk ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.palette.surface)
                            .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                            .bouncyClick { onSelectTrack(nextTrk) }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GenerativeAlbumCover(track = nextTrk, size = 40.dp, cornerRadius = 8.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = nextTrk.title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(text = "${nextTrk.artist} · ${formatDurationMs(nextTrk.durationMs)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = tokens.palette.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Box(
                            modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF7CD4FF)).border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Switch track", tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerQueueModePanel(
    queue: List<TrackEntity>,
    currentTrackId: String?,
    onSelectTrack: (TrackEntity) -> Unit
) {
    val tokens = LocalOrngTokens.current
    LazyColumn(
        modifier = Modifier.fillMaxSize().brutalElasticOverscroll(),
        contentPadding = PaddingValues(top = 10.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        itemsIndexed(queue) { idx, qTrack ->
            val isCur = qTrack.id == currentTrackId
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isCur) Color(0xFFCCFF00) else tokens.palette.surface)
                    .border(if (isCur) 2.4.dp else 1.8.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                    .clickable { onSelectTrack(qTrack) }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "${idx + 1}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                    color = if (isCur) Color(0xFF111111) else tokens.palette.inkMuted,
                    modifier = Modifier.width(22.dp)
                )
                GenerativeAlbumCover(track = qTrack, size = 44.dp, cornerRadius = 8.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(qTrack.title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black), color = if (isCur) Color(0xFF111111) else tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(qTrack.artist, style = MaterialTheme.typography.labelSmall, color = if (isCur) Color(0xFF222222) else tokens.palette.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(formatDurationMs(qTrack.durationMs), style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = if (isCur) Color(0xFF111111) else tokens.palette.inkMuted)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayerEqModePanel(
    track: TrackEntity?,
    playback: PlaybackUiState,
    settings: OrngSettingsState,
    telemetry: AudioTelemetry,
    offsetMs: Long,
    sleepTimerRemainingSec: Int,
    onCollapse: () -> Unit,
    onOpenFullDsp: () -> Unit,
    onApplyEffectsPreset: (String) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    onReverbChange: (String, Float) -> Unit,
    onSetLyricsOffsetMs: (String, Long) -> Unit,
    onKaraokeChange: (Float) -> Unit,
    onSetSleepTimerMinutes: (Int) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val isOriginalPreset = abs(settings.playbackSpeed - 1.0f) < 0.03f && abs(settings.pitchShiftSemitones) < 0.2f && settings.reverbWet < 0.04f
    val isSlowedPreset = settings.playbackSpeed < 0.90f && settings.reverbWet > 0.20f
    val isSpedUpPreset = settings.playbackSpeed > 1.15f && settings.pitchShiftSemitones > 1.0f
    val delaySec = (offsetMs / 1000f).coerceIn(-5f, 5f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .brutalElasticOverscroll()
            .verticalScroll(rememberScrollState())
            .padding(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(text = "DRAG KNOBS · TAP TO RESET", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold, fontSize = 9.5.sp), color = tokens.palette.inkMuted)
            NeoBrutalOptionPill(
                label = "10-Band EQ",
                trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                selected = true,
                selectedColor = tokens.palette.cardHighlight,
                onClick = { onCollapse(); onOpenFullDsp() }
            )
        }
        AnalogVuNeedleMeter(
            leftLevel = if (playback.isPlaying) telemetry.leftVu else 0f,
            rightLevel = if (playback.isPlaying) telemetry.rightVu else 0f,
            isClipping = playback.isPlaying && telemetry.isClipping,
            isPlaying = playback.isPlaying
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            BrutalFlipToggleSwitch(label = "ORIGINAL", checked = isOriginalPreset, onCheckedChange = { onApplyEffectsPreset("ORIGINAL") }, ledColor = Color(0xFFCCFF00))
            BrutalFlipToggleSwitch(label = "SLOW+REV", checked = isSlowedPreset, onCheckedChange = { onApplyEffectsPreset(if (it) "SLOWED_REVERB" else "ORIGINAL") }, ledColor = Color(0xFFC7B8FF))
            BrutalFlipToggleSwitch(label = "SPED UP", checked = isSpedUpPreset, onCheckedChange = { onApplyEffectsPreset(if (it) "SPED_UP" else "ORIGINAL") }, ledColor = Color(0xFFFF9DE2))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            BrutalRotaryKnob(label = "SPEED", valueText = String.format(Locale.US, "%.2fx", settings.playbackSpeed), value = settings.playbackSpeed.coerceIn(0.5f, 2.0f), valueRange = 0.5f..2.0f, onValueChange = onSpeedChange, onReset = { onSpeedChange(1.0f) }, accentColor = Color(0xFFCCFF00))
            BrutalRotaryKnob(label = "PITCH", valueText = String.format(Locale.US, "%+.1fst", settings.pitchShiftSemitones), value = settings.pitchShiftSemitones.coerceIn(-12f, 12f), valueRange = -12f..12f, onValueChange = onPitchChange, onReset = { onPitchChange(0f) }, accentColor = Color(0xFFC7B8FF))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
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
                label = "LRC SYNC",
                valueText = String.format(Locale.US, "%+.1fs", delaySec),
                value = delaySec,
                valueRange = -5f..5f,
                onValueChange = { sec -> track?.let { trk -> onSetLyricsOffsetMs(trk.id, (sec * 1000f).toLong()) } },
                onReset = { track?.let { trk -> onSetLyricsOffsetMs(trk.id, 0L) } },
                accentColor = Color(0xFFFF9DE2)
            )
        }
        BrutalMillimeterFader(
            label = "KARAOKE VOCAL CANCELLATION",
            valueText = "${(settings.karaokeStrength * 100).toInt()}%",
            value = settings.karaokeStrength.coerceIn(0f, 1f),
            valueRange = 0f..1f,
            onValueChange = onKaraokeChange,
            accentColor = Color(0xFFFF9DE2)
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(text = "SLEEP TIMER", style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = tokens.palette.ink)
            if (sleepTimerRemainingSec > 0) {
                OrngPillBadge(text = String.format(Locale.US, "%02d:%02d", sleepTimerRemainingSec / 60, sleepTimerRemainingSec % 60), bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF111111), useMono = true)
            }
        }
        FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0 to "Off", 5 to "5 min", 15 to "15 min", 30 to "30 min", 45 to "45 min", 60 to "60 min").forEach { (mins, lbl) ->
                val isActiveTimer = (mins == 0 && sleepTimerRemainingSec <= 0) || (mins > 0 && sleepTimerRemainingSec > 0 && abs(sleepTimerRemainingSec - mins * 60) < 65)
                NeoBrutalOptionPill(label = lbl, selected = isActiveTimer, selectedColor = tokens.palette.cardHighlight, onClick = { onSetSleepTimerMinutes(mins) })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerTrackMenuBottomSheet(
    track: TrackEntity,
    playback: PlaybackUiState,
    isDisliked: Boolean,
    bookmarksCount: Int,
    onDismiss: () -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit,
    onToggleDislike: (String) -> Unit,
    onOpenSongDetector: () -> Unit,
    onOpenFullScreenVisualizer: () -> Unit,
    onOpenParty: () -> Unit,
    onOpenCastPicker: () -> Unit,
    onOpenAddPlaylist: () -> Unit,
    onSetMode: (String) -> Unit,
    onStartTrackRadio: (TrackEntity) -> Unit,
    onOpenDeleteConfirm: () -> Unit,
    onEditTags: (TrackEntity) -> Unit,
    onDownloadCurrentTrack: (Boolean) -> Unit,
    onOpenQueueManage: () -> Unit,
    onOpenBookmark: () -> Unit,
    onOpenTrimmer: () -> Unit,
    onOpenSkinPicker: () -> Unit,
    onOpenCreativeStudio: () -> Unit,
    onCollapse: () -> Unit,
    onOpenFullDsp: () -> Unit,
    onSetAbLoop: (Long?, Long?) -> Unit,
    onOpenQuickJump: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val openBounzeDrop = LocalOpenBounzeDrop.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        sheetMaxWidth = 640.dp,
        containerColor = tokens.palette.bg,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0) }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .border(2.6.dp, tokens.palette.borderColor, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().background(Color(0xFFCCFF00)).padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    InteractiveBounzyBuddy(defaultMood = BounzyMood.CASSETTE_BOOGIE, size = 44.dp)
                    Box(modifier = Modifier.size(54.dp).clip(RoundedCornerShape(12.dp)).border(2.2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))) {
                        GenerativeAlbumCover(track = track, size = 54.dp, cornerRadius = 12.dp)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(text = track.title, style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(text = "${track.artist} · ${formatDurationMs(track.durationMs)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold), color = Color(0xFF282433), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Box(
                        modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(if (track.isFavorite) Color(0xFFFF9DE2) else Color.White).border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp)).bouncyClick { onToggleFavorite(track) },
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Rounded.ThumbUp, contentDescription = "Favorite", tint = Color(0xFF111111), modifier = Modifier.size(18.dp)) }
                    Box(
                        modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(if (isDisliked) Color(0xFFFF6B6B) else Color.White).border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp)).bouncyClick { onToggleDislike(track.id) },
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Rounded.ThumbDown, contentDescription = "Dislike", tint = Color(0xFF111111), modifier = Modifier.size(18.dp)) }
                }
                Box(modifier = Modifier.fillMaxWidth().height(2.4.dp).background(Color(0xFF111111)))

                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth().coachAnchor("coach_tools_cast_vis"), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PowerampMenuTile(Icons.Rounded.Hearing, "Detect", { onDismiss(); onOpenSongDetector() }, Modifier.weight(1f))
                        PowerampMenuTile(Icons.Rounded.GraphicEq, "Visualizer", { onDismiss(); onOpenFullScreenVisualizer() }, Modifier.weight(1f))
                        PowerampMenuTile(Icons.Rounded.Cast, "TV Cast", { onDismiss(); onOpenCastPicker() }, Modifier.weight(1f))
                        PowerampMenuTile(Icons.Rounded.Headphones, "Output", { onDismiss(); com.example.orng.system.BounzeAudioOutputHelper.openSystemOutputSwitcher(context) }, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PowerampMenuTile(Icons.Rounded.PlaylistAdd, "Playlist", { onDismiss(); onOpenAddPlaylist() }, Modifier.weight(1f))
                        PowerampMenuTile(Icons.Rounded.Info, "Info", { onDismiss(); onSetMode("INFO") }, Modifier.weight(1f))
                        PowerampMenuTile(Icons.Rounded.Radio, "Radio Mix", { onDismiss(); onStartTrackRadio(track) }, Modifier.weight(1f))
                        PowerampMenuTile(Icons.Rounded.DeleteOutline, "Delete", { onDismiss(); onOpenDeleteConfirm() }, Modifier.weight(1f))
                    }
                    val rows = buildList {
                        add(
                            Triple(Icons.Rounded.Groups, "BOUNZE! Party") { onDismiss(); onCollapse(); onOpenParty() } to
                                Triple(Icons.Rounded.SendToMobile, "BOUNZE! It") { onDismiss(); openBounzeDrop?.invoke(track); Unit }
                        )
                        add(
                            Triple(Icons.Rounded.Lyrics, "Lyrics") { onDismiss(); onSetMode("LYRICS") } to
                                Triple(Icons.Rounded.Edit, "Edit Tags") { onDismiss(); onEditTags(track) }
                        )
                        add(
                            Triple(Icons.Rounded.VideoFile, "Save Video") { onDismiss(); onDownloadCurrentTrack(true) } to
                                Triple(Icons.Rounded.QueueMusic, "Manage Queue") { onDismiss(); onOpenQueueManage() }
                        )
                        add(
                            Triple(Icons.Rounded.BookmarkAdd, "Bookmark ($bookmarksCount)") { onDismiss(); onOpenBookmark() } to
                                Triple(Icons.Rounded.ContentCut, "Trim WAV") { onDismiss(); onOpenTrimmer() }
                        )
                        add(
                            Triple(Icons.Rounded.LinearScale, "Seekbars") { onDismiss(); onOpenSkinPicker() } to
                                Triple(Icons.Rounded.DesignServices, "Export Lab") { onDismiss(); onOpenCreativeStudio() }
                        )
                        add(
                            Triple(Icons.Rounded.Equalizer, "10-Band EQ") { onDismiss(); onCollapse(); onOpenFullDsp() } to
                                Triple(Icons.Rounded.AudioFile, "Save Audio") { onDismiss(); onDownloadCurrentTrack(false) }
                        )
                    }
                    rows.forEach { (left, right) ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PowerampMenuRowTile(left.first, left.second, left.third, Modifier.weight(1f))
                            PowerampMenuRowTile(right.first, right.second, right.third, Modifier.weight(1f))
                        }
                    }
                    BrutalMechanicalButton(
                        onClick = {
                            when {
                                playback.abLoopStartMs == null -> onSetAbLoop(playback.positionMs, null)
                                playback.abLoopEndMs == null -> onSetAbLoop(playback.abLoopStartMs, playback.positionMs)
                                else -> onSetAbLoop(null, null)
                            }
                        },
                        containerColor = if (playback.abLoopStartMs != null) Color(0xFFCCFF00) else tokens.palette.surface,
                        modifier = Modifier.fillMaxWidth().coachAnchor("coach_tools_ab_loop"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp)
                    ) {
                        Text(
                            text = when {
                                playback.abLoopStartMs == null -> "SET A-B LOOP START"
                                playback.abLoopEndMs == null -> "SET A-B LOOP END"
                                else -> "CLEAR A-B LOOP"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = if (playback.abLoopStartMs != null) Color(0xFF111111) else tokens.palette.ink,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BrutalMechanicalButton(onClick = { onDismiss(); onOpenQuickJump() }, containerColor = Color(0xFFFFD84D), modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.TravelExplore, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                Text("Quick Jump", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black), color = Color(0xFF111111))
                            }
                        }
                        BrutalMechanicalButton(onClick = { onDismiss(); onOpenSettings() }, containerColor = Color(0xFFC7B8FF), modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Settings, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                Text("Settings", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black), color = Color(0xFF111111))
                            }
                        }
                    }
                }
            }
            BounzeCoachMarkOverlay(
                screenId = "player_tools_sheet",
                steps = listOf(
                    BounzeCoachStep(title = "Detect, Visualizer, TV Cast & Output", description = "Identify songs, launch 60fps Neo-Brutal Visualizers, cast to your Smart TV, or switch Bluetooth/Wired outputs in 1 tap!", arrowDirection = CoachArrowDirection.UP_CENTER, badge = "QUICK TOOLS", anchorId = "coach_tools_cast_vis", mascotMood = BounzyMood.CAST_BEAM),
                    BounzeCoachStep(title = "Precision A-B Section Looper", description = "Tap once to set Point A, tap again for Point B — perfect for practicing lyrics, guitar riffs, or dance breaks!", arrowDirection = CoachArrowDirection.DOWN_CENTER, badge = "A-B LOOP", anchorId = "coach_tools_ab_loop", mascotMood = BounzyMood.DRUMMER_BEAT)
                )
            )
        }
    }
}

@Composable
private fun PlayerSeekbarStudioDialog(
    track: TrackEntity?,
    playback: PlaybackUiState,
    activeSeekbar: SeekbarStyle,
    extractedWaveformJson: String,
    companionBuddyId: String,
    telemetry: AudioTelemetry,
    navBottomInset: Dp,
    onDismiss: () -> Unit,
    onOpenStages: () -> Unit,
    onScrubbingChanged: (Boolean) -> Unit,
    onSeekMs: (Long) -> Unit,
    onSelectSeekbarStyle: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = true) {
        OrngBackdrop(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                BrutalModalTopHeader(
                    title = "SEEKBAR STUDIO",
                    subtitle = "${SeekbarStyle.entries.size} LIVE VISUAL SEEKBAR STYLES",
                    headerBg = Color(0xFF7CD4FF),
                    onClose = onDismiss,
                    trailingAction = {
                        NeoBrutalOptionPill(label = "STAGES", selected = true, selectedColor = Color(0xFFCCFF00), onClick = onOpenStages)
                    }
                )
                LazyColumn(
                    modifier = Modifier.weight(1f).brutalElasticOverscroll(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = navBottomInset + 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        OrngCard(containerColor = tokens.palette.surface) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = "ACTIVE PREVIEW · ${activeSeekbar.label.uppercase(Locale.US)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.inkMuted)
                                    OrngPillBadge(text = "LIVE", bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF111111), useMono = true)
                                }
                                BounzeMultiStyleScrubber(
                                    seekbarStyle = activeSeekbar,
                                    peaksJson = extractedWaveformJson,
                                    positionMs = playback.positionMs,
                                    durationMs = playback.durationMs.coerceAtLeast(180_000L),
                                    abStartFrac = null,
                                    abEndFrac = null,
                                    buddyId = companionBuddyId,
                                    codecBadge = track?.codec ?: "HI-RES",
                                    telemetry = telemetry,
                                    isPlaying = playback.isPlaying,
                                    onScrubbingChanged = onScrubbingChanged,
                                    onSeekMs = onSeekMs
                                )
                            }
                        }
                    }
                    itemsIndexed(SeekbarStyle.entries) { _, st ->
                        val isSelected = activeSeekbar == st
                        val cardBg = if (isSelected) Color(0xFFCCFF00) else tokens.palette.surface
                        val titleInk = if (isSelected) Color(0xFF111111) else tokens.palette.ink
                        val subInk = if (isSelected) Color(0xFF282433) else tokens.palette.inkMuted
                        val barActive = if (isSelected) Color(0xFF111111) else tokens.palette.accent
                        val barTrack = if (isSelected) Color(0xFF111111).copy(alpha = 0.22f) else tokens.palette.ink.copy(alpha = 0.20f)
                        OrngCard(containerColor = cardBg, onClick = { onSelectSeekbarStyle(st.id) }, modifier = Modifier.testTag("modal_seekbar_${st.id}")) {
                            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        if (isSelected) Icon(Icons.Rounded.Check, contentDescription = "Active", tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                        Text(text = st.label, style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = titleInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text(text = st.subtitle, style = MaterialTheme.typography.labelSmall, color = subInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                SeekbarStyleMiniPreview(styleId = st.id, activeColor = barActive, trackColor = barTrack, inkColor = titleInk)
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class PlayerStageGridItem(
    val id: String,
    val label: String,
    val tag: String,
    val stageMode: String,
    val skinId: String?,
    val accent: Color
)

@Composable
private fun PlayerStageGridDialog(
    settings: OrngSettingsState,
    navBottomInset: Dp,
    onDismiss: () -> Unit,
    onOpenSeekbars: () -> Unit,
    onSelectSkin: (String) -> Unit,
    onSetVisualizerMode: (String) -> Unit,
    onSetStageMode: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val stageGroups = remember {
        listOf(
            "CORE & EDITORIAL" to listOf(
                PlayerStageGridItem("cover", "Brutal Cover", "SQUARE ART", "COVER", null, Color(0xFFCCFF00)),
                PlayerStageGridItem("swiss_poster", "Swiss Poster", "TYPE + DISC", "SWISS_POSTER", null, Color(0xFFCCFF00)),
                PlayerStageGridItem("bauhaus_grid", "Bauhaus Grid", "CONSTRUCTIVIST", "BAUHAUS_GRID", null, Color(0xFF2563EB)),
                PlayerStageGridItem("riso_print", "Riso Halftone", "2-INK ZINE", "RISO_PRINT", null, Color(0xFFFF48B0)),
                PlayerStageGridItem("zine_poster", "Zine Poster", "RISOGRAPH", "ZINE_POSTER", null, Color(0xFFFF9DE2)),
                PlayerStageGridItem("poster", "Editorial Poster", "ZINE PRINT", "SKIN", NowPlayingSkin.EDITORIAL.id, Color(0xFFFDA4AF)),
                PlayerStageGridItem("book", "Photobook", "SPREAD VIEW", "SKIN", NowPlayingSkin.BOOK_SPREAD.id, Color(0xFFFDE68A)),
                PlayerStageGridItem("coverflow", "Vinyl Coverflow", "3D STACK", "SKIN", NowPlayingSkin.COVERFLOW_VINYL.id, Color(0xFF93C5FD))
            ),
            "RETRO HARDWARE" to listOf(
                PlayerStageGridItem("ipod", "iPod Classic", "FULL IPOD", "SKIN", NowPlayingSkin.IPOD_CLASSIC.id, Color(0xFFA8F5D4)),
                PlayerStageGridItem("vinyl", "Vinyl Turntable", "SLEEVE + DISC", "SKIN", NowPlayingSkin.VINYL_TURNTABLE.id, Color(0xFFFF9DE2)),
                PlayerStageGridItem("cd", "CD Discman", "ART PRINT CD", "SKIN", NowPlayingSkin.CD_DISCMAN.id, Color(0xFFC7B8FF)),
                PlayerStageGridItem("cassette", "Cassette", "J-CARD + VU", "SKIN", NowPlayingSkin.CASSETTE_DECK.id, Color(0xFFFFB58A)),
                PlayerStageGridItem("minidisc", "Hi-Res MiniDisc", "OPTICAL MD", "SKIN", NowPlayingSkin.MINIDISC.id, Color(0xFF8BE5C9)),
                PlayerStageGridItem("clear_walkman", "Walkman", "MEGA BASS", "CLEAR_WALKMAN", null, Color(0xFF7CD4FF)),
                PlayerStageGridItem("handheld_dmg", "Handheld LCD", "8-BIT LCD", "HANDHELD_DMG", null, Color(0xFF9BBC0F)),
                PlayerStageGridItem("reel", "Reel-to-Reel", "DUAL TAPE + VU", "REEL_TO_REEL", null, Color(0xFF7CD4FF)),
                PlayerStageGridItem("boombox", "80s Boombox", "BASS WOOFERS", "BOOMBOX", null, Color(0xFFFF85C8)),
                PlayerStageGridItem("retro_radio", "Retro FM Radio", "ANALOG DIAL", "RETRO_RADIO", null, Color(0xFFFF9F68)),
                PlayerStageGridItem("vu_console", "VU Console", "STUDIO NEEDLES", "VU_CONSOLE", null, Color(0xFFFF9F68)),
                PlayerStageGridItem("drum", "MPC Drum Pad", "16 LIVE PADS", "DRUM_MACHINE", null, Color(0xFFC7B8FF)),
                PlayerStageGridItem("dual_dj", "Dual DJ Deck", "SYNC + FADER", "DUAL_DJ", null, Color(0xFFC7B8FF)),
                PlayerStageGridItem("crt", "CRT Monitor", "PHOSPHOR WAVE", "CRT_TV", null, Color(0xFF4BE3B0)),
                PlayerStageGridItem("neon_jukebox", "Neon Jukebox", "45 RPM ARCH", "NEON_JUKEBOX", null, Color(0xFFFF4D8D)),
                PlayerStageGridItem("y2k", "Y2K Desktop", "RETRO POPUP", "SKIN", NowPlayingSkin.STATIONERY.id, Color(0xFFD8B4FE))
            ),
            "LIVE AUDIO VISUALIZERS" to listOf(
                PlayerStageGridItem("vis", "Canvas Visualizer", "24 AUDIO FX", "VISUALIZER", null, Color(0xFFBEF264)),
                PlayerStageGridItem("retro_d3", "Retro D3", "LIVE D3.JS", "RETRO_D3", null, Color(0xFFFFD84D)),
                PlayerStageGridItem("dot_scope", "Dot-Matrix Scope", "TE LED RACK", "DOT_MATRIX_SCOPE", null, Color(0xFF00E5FF))
            ),
            "ART & COLLECTIBLES" to listOf(
                PlayerStageGridItem("cartoon", "Neo-Brutal Art", "30 BOARDS", "CARTOON", null, Color(0xFFFFE14D)),
                PlayerStageGridItem("holo_card", "Photocard", "3D FLIPPABLE", "HOLO_CARD", null, Color(0xFFFF9DE2)),
                PlayerStageGridItem("polaroid", "Polaroid", "3D FLIPPABLE", "POLAROID", null, Color(0xFFFFD84D))
            )
        )
    }
    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = true) {
        OrngBackdrop(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                BrutalModalTopHeader(
                    title = "CHOOSE STAGE STYLE",
                    subtitle = "28 NEO-BRUTALIST STAGES",
                    headerBg = Color(0xFFCCFF00),
                    onClose = onDismiss,
                    trailingAction = {
                        NeoBrutalOptionPill(label = "SEEKBARS", selected = true, selectedColor = Color(0xFF7CD4FF), onClick = onOpenSeekbars)
                    }
                )
            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                val stageGridCols = when {
                    maxWidth >= 900.dp -> 4
                    maxWidth >= 600.dp -> 3
                    else -> 2
                }
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 1200.dp)
                        .fillMaxSize()
                        .brutalElasticOverscroll(),
                    contentPadding = PaddingValues(
                        start = if (stageGridCols > 2) 22.dp else 16.dp,
                        end = if (stageGridCols > 2) 22.dp else 16.dp,
                        top = 14.dp,
                        bottom = navBottomInset + 28.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    stageGroups.forEach { (groupTitle, items) ->
                        item {
                            Text(text = groupTitle, style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, letterSpacing = 1.sp), color = tokens.palette.accent, modifier = Modifier.padding(top = 4.dp))
                        }
                        val rows = items.chunked(stageGridCols)
                        itemsIndexed(rows) { _, rowItems ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                rowItems.forEach { item ->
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
                                            onDismiss()
                                        },
                                        modifier = Modifier.weight(1f).testTag("np_stage_${item.id}")
                                    ) {
                                        val cardInk = if (isSelected) Color(0xFF111111) else tokens.palette.ink
                                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(if (isSelected) Color(0xFF111111) else item.accent).border(1.4.dp, Color(0xFF111111), CircleShape))
                                                Text(text = if (isSelected) "ACTIVE" else item.tag, style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp), color = if (isSelected) Color(0xFF111111) else tokens.palette.inkMuted)
                                            }
                                            Text(text = item.label, style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = cardInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                                repeat((stageGridCols - rowItems.size).coerceAtLeast(0)) {
                                    Spacer(Modifier.weight(1f))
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayerBookmarkStudioDialog(
    track: TrackEntity,
    positionMs: Long,
    bookmarks: List<BookmarkEntity>,
    navBottomInset: Dp,
    onDismiss: () -> Unit,
    onAddBookmark: (String, Long, String) -> Unit,
    onSeekMs: (Long) -> Unit
) {
    val tokens = LocalOrngTokens.current
    var note by remember { mutableStateOf("") }
    val quickTags = remember { listOf("Chorus", "Drop", "Bridge", "Solo", "Favorite Line", "Outro") }
    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = true) {
        OrngBackdrop(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize().imePadding()) {
                BrutalModalTopHeader(
                    title = "BOOKMARK STUDIO",
                    subtitle = "TIMESTAMP: ${formatDurationMs(positionMs)} · ${bookmarks.size} SAVED",
                    headerBg = Color(0xFF7CD4FF),
                    onClose = onDismiss
                )
                LazyColumn(
                    modifier = Modifier.weight(1f).brutalElasticOverscroll(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = navBottomInset + 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        OrngCard(containerColor = tokens.palette.surface) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                GenerativeAlbumCover(track = track, size = 50.dp, cornerRadius = 10.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(track.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(track.artist, style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OrngPillBadge(text = formatDurationMs(positionMs), bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF111111), useMono = true)
                            }
                        }
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("QUICK TAGS", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.inkMuted)
                            FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                quickTags.forEach { tag ->
                                    NeoBrutalOptionPill(label = tag, selected = note.equals(tag, ignoreCase = true), selectedColor = Color(0xFFFFD84D), onClick = { note = tag })
                                }
                            }
                        }
                    }
                    item {
                        Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(tokens.palette.surface).border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp)).padding(14.dp)) {
                            if (note.isEmpty()) Text("Write a custom note at ${formatDurationMs(positionMs)}...", style = MaterialTheme.typography.bodyMedium, color = tokens.palette.inkMuted)
                            BasicTextField(value = note, onValueChange = { note = it }, singleLine = true, textStyle = MaterialTheme.typography.bodyMedium.copy(color = tokens.palette.ink, fontWeight = FontWeight.Black), cursorBrush = SolidColor(tokens.palette.accent), modifier = Modifier.fillMaxWidth())
                        }
                    }
                    item {
                        BrutalMechanicalButton(onClick = { onAddBookmark(track.id, positionMs, note.ifBlank { "Bookmark" }) }, containerColor = Color(0xFFCCFF00), modifier = Modifier.fillMaxWidth().height(52.dp)) {
                            Text("SAVE BOOKMARK", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                        }
                    }
                    if (bookmarks.isNotEmpty()) {
                        item { Text("SAVED MOMENTS (${bookmarks.size})", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.inkMuted) }
                        itemsIndexed(bookmarks) { idx, bm ->
                            OrngCard(onClick = { onSeekMs(bm.positionMs) }) {
                                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                        OrngPillBadge(text = formatDurationMs(bm.positionMs), bgColor = Color(0xFFFFD84D), contentColor = Color(0xFF111111), useMono = true)
                                        Text(bm.note.ifBlank { "Moment #${idx + 1}" }, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    OrngPillBadge(text = "JUMP", bgColor = Color(0xFF111111), contentColor = Color(0xFFCCFF00), useMono = true)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerAddPlaylistDialog(
    track: TrackEntity,
    playlists: List<PlaylistEntity>,
    navBottomInset: Dp,
    onDismiss: () -> Unit,
    onAddTrackToPlaylist: (String, String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    BounzeFullBleedDialog(onDismissRequest = onDismiss, compactCardMaxWidth = 540.dp) {
        OrngBackdrop(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                BrutalModalTopHeader(title = "ADD TO PLAYLIST", subtitle = track.title.uppercase(Locale.US), headerBg = Color(0xFFCCFF00), onClose = onDismiss)
                LazyColumn(
                    modifier = Modifier.weight(1f).brutalElasticOverscroll(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = navBottomInset + 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (playlists.isEmpty()) {
                        item { Text("No playlists created yet. Create one in Library / Playlists!", style = MaterialTheme.typography.bodyMedium, color = tokens.palette.inkMuted) }
                    } else {
                        itemsIndexed(playlists) { _, pl ->
                            OrngCard(onClick = { onAddTrackToPlaylist(pl.id, track.id) }) {
                                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(pl.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink)
                                    OrngPillBadge(text = "ADD", bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF111111), useMono = true)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerDeleteConfirmDialog(
    track: TrackEntity,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    BounzeFullBleedDialog(onDismissRequest = onDismiss, compactCardMaxWidth = 480.dp) {
        OrngBackdrop(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                BrutalModalTopHeader(title = "REMOVE TRACK", subtitle = "CONFIRM LIBRARY REMOVAL", headerBg = Color(0xFFFF6B6B), onClose = onDismiss)
                Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    OrngCard(containerColor = tokens.palette.surface) {
                        Text("Remove \"${track.title}\" from your indexed music library?", modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium, color = tokens.palette.ink)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BrutalMechanicalButton(onClick = onDismiss, containerColor = tokens.palette.surface, modifier = Modifier.weight(1f).height(50.dp)) {
                            Text("CANCEL", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.ink)
                        }
                        BrutalMechanicalButton(onClick = onConfirmDelete, containerColor = Color(0xFFFF6B6B), modifier = Modifier.weight(1f).height(50.dp)) {
                            Text("REMOVE", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayerTrackInfoModePanel(
    track: TrackEntity?,
    playback: PlaybackUiState,
    settings: OrngSettingsState,
    onEnrichTrackCredits: (TrackEntity) -> Unit,
    onEditTags: (TrackEntity) -> Unit,
    onOpenTrimmer: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val infoPeaks = remember(track?.waveformPeaksJson) {
        parseRealAudioPeaks(track?.waveformPeaksJson.orEmpty(), 48)
    }
    val unpackedCredits = remember(
        track?.id,
        track?.albumArtist,
        track?.composer,
        track?.producer,
        track?.distributor,
        track?.isrc,
        track?.copyright,
        track?.linerNotes
    ) {
        track?.let { resolveDedicatedTrackCredits(it) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .brutalElasticOverscroll()
            .verticalScroll(rememberScrollState())
            .padding(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 4.dp, y = 4.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(tokens.palette.ink)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(tokens.palette.surface)
                    .border(2.4.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                ) {
                    GenerativeAlbumCover(track = track, size = 86.dp, cornerRadius = 12.dp)
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OrngPillBadge(
                            text = if (track?.isHiRes == true) "HI-RES MASTER" else (track?.codec?.uppercase() ?: "AUDIO"),
                            bgColor = Color(0xFFCCFF00),
                            contentColor = Color(0xFF111111),
                            useMono = true
                        )
                        if ((track?.playCount ?: 0) > 0) {
                            OrngPillBadge(
                                text = "${track?.playCount} PLAYS",
                                bgColor = Color(0xFFFFD84D),
                                contentColor = Color(0xFF111111),
                                useMono = true
                            )
                        }
                    }
                    Text(
                        text = track?.title ?: "No Track Loaded",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = tokens.palette.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track?.artist?.ifBlank { "Unknown Artist" } ?: "—",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.palette.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${track?.album?.ifBlank { "Single" } ?: "—"}${if ((track?.year ?: 0) > 0) " · ${track?.year}" else ""}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                        color = tokens.palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if ((track?.rating ?: 0) > 0) {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            repeat(5) { starIdx ->
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = if (starIdx < (track?.rating ?: 0)) Color(0xFFFFB703) else tokens.palette.inkMuted.copy(alpha = 0.25f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (track != null) {
            Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 4.dp, y = 4.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(tokens.palette.ink)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF14151E))
                        .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "AUDIO SIGNAL PATH",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            ),
                            color = Color(0xFFCCFF00),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        OrngPillBadge(
                            text = "${settings.audioOutputPlugin} · ${settings.bitDepth}-BIT",
                            bgColor = Color(0xFF7CD4FF),
                            contentColor = Color(0xFF111111),
                            useMono = true
                        )
                    }

                    val rawCodecUpper = track.codec.trim().uppercase(Locale.US)
                    val signalSourceLabel = when {
                        rawCodecUpper.contains("OFFICIAL AUDIO") -> "OFFICIAL AUDIO"
                        rawCodecUpper.contains("MUSIC VIDEO") -> "MUSIC VIDEO"
                        rawCodecUpper.contains("LIVE RADIO") || rawCodecUpper.contains("RADIO") -> "LIVE RADIO"
                        else -> "${rawCodecUpper.ifBlank { "PCM" }} ${track.bitDepth}B"
                    }
                    val signalNodes = listOf(
                        signalSourceLabel to 1.45f,
                        "64-BIT DSP" to 1f,
                        (if (settings.eqEnabled) "10-BAND EQ" else "DIRECT") to 1f,
                        "OUTPUT" to 0.85f
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        signalNodes.forEachIndexed { idx, (node, nodeWeight) ->
                            Box(
                                modifier = Modifier
                                    .weight(nodeWeight)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (idx == 0) Color(0xFFCCFF00) else Color(0xFF232635))
                                    .border(1.4.dp, if (idx == 0) Color(0xFF111111) else Color(0xFF3E4258), RoundedCornerShape(7.dp))
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = node,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 7.5.sp,
                                        letterSpacing = 0.sp
                                    ),
                                    color = if (idx == 0) Color(0xFF111111) else Color.White,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF0A0B10))
                            .padding(horizontal = 6.dp, vertical = 5.dp)
                    ) {
                        val playedFrac = (playback.positionMs.toFloat() / playback.durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
                        val gap = 2.dp.toPx()
                        val bw = ((size.width - gap * (infoPeaks.size - 1)) / infoPeaks.size).coerceAtLeast(2f)
                        infoPeaks.forEachIndexed { i, peak ->
                            val f = i.toFloat() / (infoPeaks.size - 1).coerceAtLeast(1)
                            val bh = (size.height * peak).coerceAtLeast(4f)
                            drawRoundRect(
                                color = if (f <= playedFrac) Color(0xFFCCFF00) else Color(0x55FFFFFF),
                                topLeft = Offset(i * (bw + gap), (size.height - bh) * 0.5f),
                                size = Size(bw, bh),
                                cornerRadius = CornerRadius(2f, 2f)
                            )
                        }
                    }
                }
            }

            val khz = String.format(Locale.US, "%.1f kHz", track.sampleRateHz / 1000f)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoMetricTile("FORMAT", "${track.codec.uppercase()} · ${track.bitDepth}-BIT", Color(0xFFCCFF00), Modifier.weight(1f))
                InfoMetricTile("SAMPLE RATE", "$khz · ${track.bitrateKbps} kbps", Color(0xFF7CD4FF), Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoMetricTile("TEMPO & LENGTH", "${track.bpm} BPM · ${formatDurationMs(track.durationMs)}", Color(0xFFFFD84D), Modifier.weight(1f))
                InfoMetricTile("GENRE", track.genre.ifBlank { "Music" }.uppercase(), Color(0xFFFF9DE2), Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoMetricTile("CHANNELS", if (track.channels >= 2) "STEREO (${track.channels} CH)" else "MONO (1 CH)", Color(0xFFC7B8FF), Modifier.weight(1f))
                InfoMetricTile("FOLDER", track.folderLabel.ifBlank { "Library" }.uppercase(), Color(0xFF8CFF9B), Modifier.weight(1f))
            }

            if (track.moodTags.isNotBlank()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    track.moodTags.split(",").map { it.trim() }.filter { it.isNotBlank() }.forEach { tag ->
                        OrngPillBadge(
                            text = "#${tag.uppercase(Locale.US)}",
                            bgColor = Color(0xFF111111),
                            contentColor = Color(0xFFCCFF00),
                            useMono = true
                        )
                    }
                }
            }

            val creditRows = listOf(
                "Album Artist" to (unpackedCredits?.albumArtist?.ifBlank { track.artist } ?: track.artist),
                "Producer" to (track.producer.ifBlank { unpackedCredits?.producer.orEmpty() }.ifBlank { "—" }),
                "Composer" to (track.composer.ifBlank { unpackedCredits?.composer.orEmpty() }.ifBlank { "—" }),
                "Lyricist" to track.lyricist.ifBlank { "—" },
                "Arranger" to track.arranger.ifBlank { "—" },
                "Engineer / Mixer" to track.engineer.ifBlank { "—" },
                "Label / Publisher" to (track.distributor.ifBlank { unpackedCredits?.distributor.orEmpty() }.ifBlank { "—" }),
                "ISRC" to (track.isrc.ifBlank { unpackedCredits?.isrc.orEmpty() }.ifBlank { "—" }),
                "Release Date" to (track.releaseDate.ifBlank { unpackedCredits?.releaseDate.orEmpty() }.ifBlank { track.year.takeIf { it > 1900 }?.toString() ?: "—" }),
                "Musical Key" to track.musicalKey.ifBlank { "—" },
                "Track / Disc" to "#${track.trackNumber} · Disc ${track.discNumber.ifBlank { "1" }}",
                "Copyright" to (track.copyright.ifBlank { unpackedCredits?.copyright.orEmpty() }.ifBlank { "—" }),
                "Personal Notes" to (unpackedCredits?.userNotes?.ifBlank { "—" } ?: "—")
            )
            Box(modifier = Modifier.fillMaxWidth().padding(end = 3.dp, bottom = 3.dp)) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 3.dp, y = 3.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(tokens.palette.ink)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(tokens.palette.surface)
                        .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "CREDITS & METADATA",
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
                                    .background(tokens.palette.ink.copy(alpha = 0.12f))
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
                                modifier = Modifier.width(120.dp)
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
                    onClick = onOpenTrimmer,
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

@Composable
private fun InfoMetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val shape = RoundedCornerShape(14.dp)
    Box(modifier = modifier.padding(end = 3.dp, bottom = 3.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 3.dp, y = 3.dp)
                .clip(shape)
                .background(tokens.palette.ink)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(tokens.palette.surface)
                .border(2.dp, tokens.palette.borderColor, shape)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(accent)
                    .border(1.4.dp, Color(0xFF111111), RoundedCornerShape(5.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 8.5.sp
                    ),
                    color = Color(0xFF111111),
                    maxLines = 1
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black
                ),
                color = tokens.palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TopRightVideoIconButton(
    isVideoActive: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val pulseTransition = rememberInfiniteTransition(label = "topRightVideoPulse")
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "videoDotAlpha"
    )
    val bgColor = if (isVideoActive) Color(0xFFCCFF00) else Color(0xFF7CD4FF)
    val shape = RoundedCornerShape(12.dp)

    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(shape)
            .background(bgColor)
            .border(2.2.dp, Color(0xFF111111), shape)
            .bouncyClick(onClick = onClick)
            .testTag("np_top_right_video_btn"),
        contentAlignment = Alignment.Center
    ) {
            Icon(
                imageVector = if (isVideoActive) Icons.Rounded.Headphones else Icons.Rounded.OndemandVideo,
                contentDescription = if (isVideoActive) "Audio Deck" else "Video",
                tint = Color(0xFF111111),
                modifier = Modifier.size(20.dp)
            )
        if (isPlaying || isVideoActive) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .size(6.dp)
                    .alpha(dotAlpha)
                    .clip(CircleShape)
                    .background(if (isVideoActive) Color(0xFF111111) else Color(0xFFFF3B5C))
            )
        }
    }
}

@Composable
private fun VideoReactionIconChip(
    icon: ImageVector,
    bgColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(bgColor)
            .border(2.dp, Color(0xFF111111), CircleShape)
            .bouncyClick(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun PlayerVideoBurstBadge(
    burst: PlayerVideoVectorBurst,
    modifier: Modifier = Modifier
) {
    var launched by remember(burst.id) { mutableStateOf(false) }
    LaunchedEffect(burst.id) { launched = true }

    val yShift by animateFloatAsState(
        targetValue = if (launched) -220f else 0f,
        animationSpec = tween(1_750, easing = FastOutSlowInEasing),
        label = "videoBurstY"
    )
    val xShift by animateFloatAsState(
        targetValue = if (launched) burst.swayPx else 0f,
        animationSpec = tween(1_750, easing = FastOutSlowInEasing),
        label = "videoBurstX"
    )
    val scale by animateFloatAsState(
        targetValue = if (launched) 1.08f else 0.4f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "videoBurstScale"
    )
    val rot by animateFloatAsState(
        targetValue = if (launched) burst.rotationDeg else 0f,
        animationSpec = tween(1_750, easing = FastOutSlowInEasing),
        label = "videoBurstRot"
    )
    val alpha by animateFloatAsState(
        targetValue = if (launched) 0f else 1f,
        animationSpec = tween(1_750, easing = LinearEasing),
        label = "videoBurstAlpha"
    )

    Box(
        modifier = modifier
            .padding(end = (16 + burst.horizontalBias * 88).dp, bottom = 36.dp)
            .offset { IntOffset(xShift.roundToInt(), yShift.roundToInt()) }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationZ = rot
            }
            .alpha(alpha)
            .size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(burst.badgeBg)
            .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = burst.icon,
            contentDescription = null,
            tint = Color(0xFF111111),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun PlayerVideoSpectrumRibbon(
    telemetry: AudioTelemetry,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "playerVideoSpec")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1_200, easing = LinearEasing), RepeatMode.Restart),
        label = "specPhase"
    )
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0E1018))
            .border(1.8.dp, Color(0xFF282C3D), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        val bars = 24
        val gap = 3.dp.toPx()
        val bw = ((size.width - gap * (bars - 1)) / bars).coerceAtLeast(2f)
        for (i in 0 until bars) {
            val norm = i.toFloat() / bars.toFloat()
            val band = when {
                norm < 0.33f -> telemetry.bass
                norm < 0.66f -> telemetry.mid
                else -> telemetry.treble
            }.coerceIn(0f, 1f)
            val wave = ((sin(phase + i * 0.52f) + 1f) * 0.5f)
            val energy = (0.24f + wave * 0.52f + band * 0.28f).coerceIn(0.14f, 0.96f)
            val bh = size.height * energy
            val x = i * (bw + gap)
            val col = when (i % 3) {
                0 -> Color(0xFFCCFF00)
                1 -> Color(0xFF7CD4FF)
                else -> Color(0xFFFF9DE2)
            }
            drawRoundRect(
                color = col,
                topLeft = Offset(x, size.height - bh),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
            val capY = (size.height - bh - 3.dp.toPx()).coerceAtLeast(0f)
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(x, capY),
                size = Size(bw, 2.dp.toPx()),
                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
            )
        }
    }
}

@Composable
private fun LyricsActionChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) activeColor else tokens.palette.surface2)
            .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
            .bouncyClick(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, contentDescription = label, tint = if (active) Color(0xFF111111) else tokens.palette.ink, modifier = Modifier.size(15.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.sp),
            color = if (active) Color(0xFF111111) else tokens.palette.ink
        )
    }
}

@Composable
private fun BounzeMultiStyleScrubber(
    seekbarStyle: SeekbarStyle,
    peaksJson: String,
    positionMs: Long,
    durationMs: Long,
    abStartFrac: Float?,
    abEndFrac: Float?,
    buddyId: String,
    codecBadge: String,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    onScrubbingChanged: (Boolean) -> Unit,
    onSeekMs: (Long) -> Unit
) {
    val safeDur = durationMs.coerceAtLeast(1L)
    val frac = (positionMs.toFloat() / safeDur).coerceIn(0f, 1f)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        BounzeSeekbarRouter(
            styleId = seekbarStyle.id,
            peaksJson = peaksJson,
            progress = frac,
            abStartFrac = abStartFrac,
            abEndFrac = abEndFrac,
            buddyId = buddyId,
            isPlaying = isPlaying,
            beatPulse = telemetry.beatPulse,
            codecBadge = codecBadge,
            onSeekFraction = { f -> onSeekMs((f * safeDur).toLong()) },
            onScrubbingChanged = onScrubbingChanged
        )
        ScrubberTimeLabels(positionMs, durationMs)
    }
}

@Composable
private fun ScrubberTimeLabels(positionMs: Long, durationMs: Long) {
    val tokens = LocalOrngTokens.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(formatDurationMs(positionMs), style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold), color = tokens.palette.ink)
        Text(formatDurationMs(durationMs), style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold), color = tokens.palette.inkMuted)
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
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = label, tint = tokens.palette.ink, modifier = Modifier.size(21.dp))
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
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

@Composable
private fun PlayerPersistentVideoSlot(
    track: TrackEntity?,
    mode: String,
    keepVideoAlive: Boolean,
    videoIsLivePlaying: Boolean,
    videoVectorBursts: List<PlayerVideoVectorBurst>,
    isBorderlessPip: Boolean = false,
    onOpenVideoMode: () -> Unit,
    onCloseVideo: () -> Unit,
    onDownloadVideoById: (String) -> Unit,
    onPositionUpdate: (Long, Boolean) -> Unit,
    onResolvedVideoId: (String?) -> Unit = {}
) {
    val tokens = LocalOrngTokens.current
    // Keep playing video visible as a live floating mini-stage when viewing synced lyrics!
    var showMiniVideoInLyrics by remember { mutableStateOf(true) }
    val trackId = track?.id
    val trackUri = track?.uriString
    val baseAudioVid = remember(trackId, trackUri) {
        val fromId = if (trackId != null && trackId.startsWith("yt_")) trackId.removePrefix("yt_") else null
        fromId ?: if (trackUri != null) {
            Regex("""(?:[?&]v=|youtu\.be/)([A-Za-z0-9_-]{11})""").find(trackUri)?.groupValues?.getOrNull(1)
        } else null
    }
    var resolvedOfficialVideoId by remember(trackId) { mutableStateOf<String?>(null) }
    var resolvingOfficialMv by remember(trackId) { mutableStateOf(false) }

    LaunchedEffect(trackId, keepVideoAlive) {
        val t = track ?: return@LaunchedEffect
        if (!keepVideoAlive) return@LaunchedEffect
        val isUnofficialLocked = !baseAudioVid.isNullOrBlank() &&
            com.example.orng.online.ExactVideoSelectionLock.isUnofficialLocked(baseAudioVid)
        val alreadyOfficialMv = !baseAudioVid.isNullOrBlank() &&
            t.codec.equals("NATIVE HD", ignoreCase = true) &&
            t.genre.equals("Music Video", ignoreCase = true)
        if (isUnofficialLocked || alreadyOfficialMv) {
            resolvedOfficialVideoId = baseAudioVid
            return@LaunchedEffect
        }
        if (!resolvedOfficialVideoId.isNullOrBlank()) return@LaunchedEffect
        resolvingOfficialMv = true
        // Smart Audio -> Official MV resolution: always pass isVideo = false so router EXCLUDES
        // the static Topic audio videoId and switches to the genuine Official Music Video
        val foundMvId = kotlinx.coroutines.withTimeoutOrNull(6500L) {
            val seed = com.example.orng.online.YtMusicItem(
                videoId = baseAudioVid.orEmpty(),
                title = t.title,
                artist = t.artist,
                album = t.album,
                durationSec = (t.durationMs / 1000L).coerceAtLeast(0L),
                thumbnailUrl = t.artUri.orEmpty(),
                isVideo = false
            )
            com.example.orng.online.YouTubeStreamVersionRouter
                .resolveBestOfficialVideoItem(seed)
                .videoId
                .takeIf { it.length == 11 }
        }
        resolvedOfficialVideoId = foundMvId ?: baseAudioVid
        resolvingOfficialMv = false
    }

    LaunchedEffect(resolvedOfficialVideoId) {
        onResolvedVideoId(resolvedOfficialVideoId)
    }

    if (!keepVideoAlive) return

    val resolvedVid = resolvedOfficialVideoId
    val isVideoScreen = mode == "VIDEO"
    val isMiniDocked = !isBorderlessPip && mode == "LYRICS" && showMiniVideoInLyrics
    val isHiddenBackgroundVideo = !isBorderlessPip && !isVideoScreen && !isMiniDocked

    if (!isBorderlessPip && mode == "LYRICS") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF111111))
                .border(2.dp, Color(0xFFCCFF00), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (videoIsLivePlaying) Color(0xFFCCFF00) else Color(0xFFFFD84D))
                )
                Text(
                    text = if (videoIsLivePlaying) "VIDEO PLAYING · FULL LYRICS" else "VIDEO PAUSED",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.sp
                    ),
                    color = Color(0xFFCCFF00)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xFF7CD4FF))
                        .border(1.5.dp, Color(0xFF111111), RoundedCornerShape(7.dp))
                        .bouncyClick { showMiniVideoInLyrics = !showMiniVideoInLyrics }
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (showMiniVideoInLyrics) "HIDE MINI" else "MINI VIDEO",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 8.5.sp
                        ),
                        color = Color(0xFF111111)
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xFFCCFF00))
                        .border(1.5.dp, Color(0xFF111111), RoundedCornerShape(7.dp))
                        .bouncyClick(onClick = onOpenVideoMode)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "VIDEO",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 8.5.sp
                        ),
                        color = Color(0xFF111111)
                    )
                }
            }
        }
    }

    Box(
        modifier = when {
            isBorderlessPip -> Modifier.fillMaxSize().background(Color.Black)
            isHiddenBackgroundVideo -> Modifier.size(1.dp).graphicsLayer { alpha = 0f }
            else -> Modifier
                .fillMaxWidth()
                .padding(
                    start = if (isMiniDocked) 16.dp else 0.dp,
                    end = if (isMiniDocked) 20.dp else 4.dp,
                    top = if (isMiniDocked) 2.dp else 8.dp,
                    bottom = if (isMiniDocked) 6.dp else 4.dp
                )
        }
    ) {
        if (!isHiddenBackgroundVideo && !isBorderlessPip) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 4.dp, y = 4.dp)
                    .clip(RoundedCornerShape(if (isMiniDocked) 14.dp else 18.dp))
                    .background(tokens.palette.ink)
            )
        }
        Box(modifier = if (isBorderlessPip) Modifier.fillMaxSize() else Modifier.fillMaxWidth()) {
            if (resolvingOfficialMv && resolvedVid.isNullOrBlank()) {
                Box(
                    modifier = (if (isBorderlessPip) Modifier.fillMaxSize() else if (isHiddenBackgroundVideo) Modifier.size(1.dp) else if (isMiniDocked) Modifier.fillMaxWidth().height(132.dp) else Modifier.fillMaxWidth().aspectRatio(16f / 10.2f))
                        .clip(RoundedCornerShape(if (isBorderlessPip) 0.dp else if (isMiniDocked) 14.dp else 18.dp))
                        .background(Color(0xFF0E1019))
                        .then(if (isBorderlessPip) Modifier else Modifier.border(2.4.dp, tokens.palette.borderColor, RoundedCornerShape(if (isMiniDocked) 14.dp else 18.dp))),
                    contentAlignment = Alignment.Center
                ) {
                    BounzeMascotLoader(label = "FINDING OFFICIAL MUSIC VIDEO...")
                }
            } else {
                val isExplicitMvTrack = (!baseAudioVid.isNullOrBlank() &&
                    com.example.orng.online.ExactVideoSelectionLock.isLocked(baseAudioVid)) ||
                    (track?.let {
                        it.album.contains("Video", ignoreCase = true) ||
                            it.genre.contains("Video", ignoreCase = true) ||
                            it.folderLabel.contains("Video", ignoreCase = true)
                    } == true)
                AdFreeYouTubeVideoStage(
                    videoId = resolvedVid,
                    directVideoUrl = if (resolvedVid.isNullOrBlank()) {
                        trackUri?.takeIf {
                            it.startsWith("http") &&
                                !it.contains("youtube.com/watch") &&
                                !it.contains("googlevideo.com")
                        }
                    } else null,
                    trackTitle = track?.title ?: "BOUNZE Video",
                    trackArtist = track?.artist ?: "BOUNZE",
                    onCloseVideo = {
                        showMiniVideoInLyrics = false
                        onCloseVideo()
                    },
                    onDownloadVideo = onDownloadVideoById,
                    onPositionUpdate = onPositionUpdate,
                    isInPipMode = isBorderlessPip,
                    preferExactVideoId = !resolvedVid.isNullOrBlank() && (isExplicitMvTrack || resolvedVid != baseAudioVid),
                    modifier = when {
                        isBorderlessPip -> Modifier.fillMaxSize()
                        isHiddenBackgroundVideo -> Modifier.size(1.dp)
                        isMiniDocked -> Modifier.fillMaxWidth().height(132.dp)
                        else -> Modifier.widthIn(max = 1160.dp).fillMaxWidth().aspectRatio(16f / 9f)
                    }
                )
            }
            if (isVideoScreen && !isBorderlessPip) {
                Box(modifier = Modifier.matchParentSize()) {
                    videoVectorBursts.forEach { burst ->
                        PlayerVideoBurstBadge(
                            burst = burst,
                            modifier = Modifier.align(Alignment.BottomEnd)
                        )
                    }
                }
            } else if (isMiniDocked) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xE6CCFF00))
                        .border(1.5.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                        .bouncyClick(onClick = onOpenVideoMode)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "EXPAND VIDEO",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.5.sp),
                        color = Color(0xFF111111)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlayerDeckModePanel(
    track: TrackEntity?,
    playback: PlaybackUiState,
    settings: OrngSettingsState,
    telemetry: AudioTelemetry,
    activeSkin: NowPlayingSkin,
    mode: String,
    activeLyricLine: String,
    pomodoroText: String,
    companionBuddyId: String,
    companionSnapshot: CompanionUiSnapshot,
    selectedCanvasVisIdx: Int,
    onSelectCanvasVisIdx: (Int) -> Unit,
    selectedArtBoardIdx: Int,
    onSelectArtBoardIdx: (Int) -> Unit,
    coverZoomMode: Int,
    onChangeCoverZoomMode: (Int) -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSelectTrack: (TrackEntity) -> Unit,
    onCollapse: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenLyricsMode: () -> Unit,
    onOpenStageGrid: () -> Unit,
    onOpenTrackMenu: () -> Unit,
    onOpenVisTuner: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    var artSwipeX by remember { mutableFloatStateOf(0f) }
    var swipeDownY by remember { mutableFloatStateOf(0f) }
    var pinchAccum by remember { mutableFloatStateOf(1f) }

    BoxWithConstraints(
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
        val boundedStageWidth = if (maxWidth > 540.dp) {
            minOf(maxWidth, maxHeight * 1.24f).coerceIn(380.dp, 700.dp)
        } else {
            maxWidth
        }
        Box(
            modifier = Modifier
                .width(boundedStageWidth)
                .fillMaxHeight(),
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
                        NeoBrutalWinkingMascot(size = 86.dp, isWinking = true, beatPulse = 0.25f)
                        Text(
                            "BOUNZE! STAGE READY",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                            color = Color(0xFF111111)
                        )
                        Text(
                            "Play local Hi-Res files or stream from Library.",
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
                    onSelectStyle = onSelectCanvasVisIdx,
                    telemetry = telemetry,
                    isPlaying = playback.isPlaying,
                    bpm = track.bpm.coerceIn(60, 200),
                    trackTitle = track.title,
                    onOpenTuner = onOpenVisTuner,
                    modifier = Modifier.fillMaxSize()
                )
            }

            settings.nowPlayingStageMode == "CARTOON" -> {
                NeoBrutalArtStudioStage(
                    selectedBoardIdx = selectedArtBoardIdx,
                    onSelectBoard = onSelectArtBoardIdx,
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

            settings.nowPlayingStageMode == "HOLO_CARD" -> {
                HolographicPhotocardStage(
                    track = track,
                    telemetry = telemetry,
                    isPlaying = playback.isPlaying,
                    modifier = Modifier.fillMaxSize()
                )
            }

            settings.nowPlayingStageMode == "POLAROID" -> {
                PolaroidInstantFilmStage(
                    track = track,
                    telemetry = telemetry,
                    isPlaying = playback.isPlaying,
                    modifier = Modifier.fillMaxSize()
                )
            }

            settings.nowPlayingStageMode == "HANDHELD_DMG" -> {
                HandheldDotMatrixStage(
                    track = track,
                    telemetry = telemetry,
                    isPlaying = playback.isPlaying,
                    bpm = track.bpm.coerceIn(60, 200),
                    modifier = Modifier.fillMaxSize()
                )
            }

            settings.nowPlayingStageMode == "VU_CONSOLE" -> {
                AnalogVuConsoleStage(
                    track = track,
                    telemetry = telemetry,
                    isPlaying = playback.isPlaying,
                    modifier = Modifier.fillMaxSize()
                )
            }

            settings.nowPlayingStageMode == "CLEAR_WALKMAN" -> {
                ClearShellWalkmanStage(
                    track = track,
                    telemetry = telemetry,
                    isPlaying = playback.isPlaying,
                    bpm = track.bpm.coerceIn(60, 200),
                    modifier = Modifier.fillMaxSize()
                )
            }

            settings.nowPlayingStageMode == "SWISS_POSTER" -> {
                SwissBrutalPosterStage(
                    track = track,
                    telemetry = telemetry,
                    isPlaying = playback.isPlaying,
                    modifier = Modifier.fillMaxSize()
                )
            }

            settings.nowPlayingStageMode == "BAUHAUS_GRID" -> {
                BauhausKineticGridStage(
                    track = track,
                    telemetry = telemetry,
                    isPlaying = playback.isPlaying,
                    modifier = Modifier.fillMaxSize()
                )
            }

            settings.nowPlayingStageMode == "RISO_PRINT" -> {
                RisographHalftoneDeckStage(
                    track = track,
                    telemetry = telemetry,
                    isPlaying = playback.isPlaying,
                    modifier = Modifier.fillMaxSize()
                )
            }

            settings.nowPlayingStageMode == "DUAL_DJ" -> {
                DualDjDeckStage(
                    track = track,
                    telemetry = telemetry,
                    isPlaying = playback.isPlaying,
                    bpm = track.bpm.coerceIn(60, 200),
                    modifier = Modifier.fillMaxSize()
                )
            }

            settings.nowPlayingStageMode == "NEON_JUKEBOX" -> {
                NeonJukeboxStage(
                    track = track,
                    telemetry = telemetry,
                    isPlaying = playback.isPlaying,
                    modifier = Modifier.fillMaxSize()
                )
            }

            settings.nowPlayingStageMode == "ZINE_POSTER" -> {
                ZinePosterStage(
                    track = track,
                    telemetry = telemetry,
                    isPlaying = playback.isPlaying,
                    beatPulseBorderEnabled = false,
                    onTapOpenLyrics = onOpenLyricsMode,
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
                                    onChangeCoverZoomMode((coverZoomMode + 1) % 3)
                                    pinchAccum = 1f
                                } else if (pinchAccum < 0.78f) {
                                    onChangeCoverZoomMode((coverZoomMode + 2) % 3)
                                    pinchAccum = 1f
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val squareSide = (minOf(maxWidth, maxHeight) - 10.dp).coerceAtLeast(180.dp)
                    val targetScale = when (coverZoomMode) {
                        1 -> 1.12f
                        2 -> 1.24f
                        else -> 1f
                    }
                    val coverScale by animateFloatAsState(
                        targetValue = targetScale,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "coverZoomAnim"
                    )
                    val zoomLabel = when (coverZoomMode) {
                        1 -> "ZOOM FILL"
                        2 -> "CINEMA"
                        else -> "SQUARE FIT"
                    }
                    val coverRadius = 18.dp
                    val shadowSize = 7.dp

                    Box(
                        modifier = Modifier
                            .size(squareSide)
                            .padding(end = shadowSize, bottom = shadowSize)
                    ) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = shadowSize, y = shadowSize)
                                .clip(RoundedCornerShape(coverRadius))
                                .background(tokens.palette.ink)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(coverRadius))
                                .background(tokens.palette.surface)
                                .border(3.dp, tokens.palette.borderColor, RoundedCornerShape(coverRadius))
                                .combinedClickable(
                                    onClick = {
                                        if (activeLyricLine.isNotBlank()) onOpenLyricsMode()
                                        else onOpenStageGrid()
                                    },
                                    onLongClick = onOpenTrackMenu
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
                                            .bouncyClick(onClick = onOpenStageGrid)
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
                                            .bouncyClick { onChangeCoverZoomMode((coverZoomMode + 1) % 3) }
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
                            }

                            if (activeLyricLine.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(10.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xF0111111))
                                        .border(2.2.dp, Color(0xFFCCFF00), RoundedCornerShape(10.dp))
                                        .bouncyClick(onClick = onOpenLyricsMode)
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

/**
 * Apple Music / Spotify Style Live 2-Pane Right Studio Panel for Tablet Now Playing:
 * Shows synchronized 3-Line Lyrics, Up Next Queue, and Hi-Res Audio & Studio Controls
 * right beside the giant Album Cover / Spinning Vinyl stage
 */
@Composable
private fun PlayerTabletSidePanel(
    track: TrackEntity?,
    playback: PlaybackUiState,
    settings: OrngSettingsState,
    triLineBundle: TriLineParsedBundle,
    healedTranslations: Map<Int, String>,
    activeLyricIdx: Int,
    showTranslation: Boolean,
    showPronunciation: Boolean,
    onSeekMs: (Long) -> Unit,
    onSelectTrack: (TrackEntity) -> Unit,
    onOpenFullLyrics: () -> Unit,
    onOpenManageQueue: () -> Unit,
    onToggleTranslation: () -> Unit,
    onKaraokeChange: (Float) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onFetchLyrics: (TrackEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    var sideTab by remember { mutableIntStateOf(0) } // 0=LYRICS, 1=QUEUE, 2=AUDIO & INFO
    val lyricsListState = rememberLazyListState()

    LaunchedEffect(activeLyricIdx, sideTab, track?.id) {
        if (sideTab == 0 && activeLyricIdx >= 0 && activeLyricIdx < triLineBundle.items.size) {
            runCatching {
                lyricsListState.animateScrollToItem(
                    index = (activeLyricIdx - 1).coerceAtLeast(0),
                    scrollOffset = 0
                )
            }
        }
    }

    val panelShape = RoundedCornerShape(22.dp)
    Box(modifier = modifier.padding(end = 5.dp, bottom = 5.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 5.dp, y = 5.dp)
                .clip(panelShape)
                .background(tokens.palette.ink)
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(panelShape)
                .background(tokens.palette.surface)
                .border(2.6.dp, tokens.palette.borderColor, panelShape)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Apple Music / Spotify Style Split-Pane Tab Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val tabs = listOf(
                    Triple(0, "LYRICS", Color(0xFFCCFF00)),
                    Triple(1, "UP NEXT (${playback.queue.size})", Color(0xFF7CD4FF)),
                    Triple(2, "STUDIO", Color(0xFFFFD84D))
                )
                tabs.forEach { (idx, label, popColor) ->
                    val sel = sideTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) popColor else tokens.palette.surface2)
                            .border(
                                width = if (sel) 2.2.dp else 1.6.dp,
                                color = if (sel) Color(0xFF111111) else tokens.palette.borderColor,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .bouncyClick { sideTab = idx }
                            .padding(vertical = 8.dp, horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.5.sp
                            ),
                            color = if (sel) Color(0xFF111111) else tokens.palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFFF9DE2))
                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                        .bouncyClick { onOpenFullLyrics() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = "Full Lyrics Stage",
                        tint = Color(0xFF111111),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            when (sideTab) {
                0 -> {
                    // LIVE 3-LINE SYNCED LYRICS PANE (Apple Music iPad split style!)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (showTranslation) Color(0xFF7CD4FF) else tokens.palette.surface2)
                                .border(1.8.dp, if (showTranslation) Color(0xFF111111) else tokens.palette.borderColor, RoundedCornerShape(8.dp))
                                .bouncyClick { onToggleTranslation() }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = if (showTranslation) "TRANSLATION ON" else "TRANSLATE",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                                color = if (showTranslation) Color(0xFF111111) else tokens.palette.ink
                            )
                        }
                        val karaokeOn = settings.karaokeStrength > 0.1f
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (karaokeOn) Color(0xFFFF9DE2) else tokens.palette.surface2)
                                .border(1.8.dp, if (karaokeOn) Color(0xFF111111) else tokens.palette.borderColor, RoundedCornerShape(8.dp))
                                .bouncyClick { onKaraokeChange(if (karaokeOn) 0f else 1f) }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = if (karaokeOn) "KARAOKE ON" else "KARAOKE",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                                color = if (karaokeOn) Color(0xFF111111) else tokens.palette.ink
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        if (triLineBundle.parsed.isSynced) {
                            OrngPillBadge(text = "SYNCED", bgColor = Color(0xFF111111), contentColor = Color(0xFFCCFF00), useMono = true)
                        }
                    }

                    if (triLineBundle.items.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(tokens.palette.surface2)
                                .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                BounzeMascotCanvas(
                                    mood = BounzyMood.HAPPY_BOUNCE,
                                    accentColor = Color(0xFFCCFF00),
                                    secondaryColor = Color(0xFFFF9DE2),
                                    stableBodyColor = true,
                                    modifier = Modifier.size(72.dp)
                                )
                                Text(
                                    text = "NO LYRICS LOADED YET",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                    color = tokens.palette.ink
                                )
                                if (track != null) {
                                    BrutalMechanicalButton(
                                        onClick = { onFetchLyrics(track) },
                                        containerColor = Color(0xFFCCFF00),
                                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = "FETCH SYNCED LYRICS",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                            color = Color(0xFF111111)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            state = lyricsListState,
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            itemsIndexed(triLineBundle.items, key = { i, item -> "tab_lyr_${i}_${item.timestampMs}" }) { idx, item ->
                                val isActive = idx == activeLyricIdx
                                val isPast = activeLyricIdx >= 0 && idx < activeLyricIdx
                                val line3 = item.line3Translation.ifBlank { healedTranslations[item.index].orEmpty() }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (isActive) Color(0xFF111111)
                                            else tokens.palette.surface2.copy(alpha = if (isPast) 0.55f else 0.90f)
                                        )
                                        .border(
                                            width = if (isActive) 2.4.dp else 1.4.dp,
                                            color = if (isActive) Color(0xFFCCFF00) else tokens.palette.borderColor.copy(alpha = 0.5f),
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .bouncyClick {
                                            if (triLineBundle.parsed.isSynced && item.timestampMs >= 0L) {
                                                onSeekMs(item.timestampMs)
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = if (isActive) 13.dp else 9.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = item.line1Original,
                                        style = (if (isActive) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge).copy(
                                            fontFamily = if (isActive) tokens.displayFont else tokens.bodyFont,
                                            fontSize = if (isActive) 21.sp else 16.sp,
                                            fontWeight = FontWeight.Black,
                                            lineHeight = if (isActive) 28.sp else 22.sp
                                        ),
                                        color = when {
                                            isActive -> Color(0xFFCCFF00)
                                            isPast -> tokens.palette.inkMuted
                                            else -> tokens.palette.ink
                                        }
                                    )
                                    if (showPronunciation && item.line2Secondary.isNotBlank()) {
                                        Text(
                                            text = item.line2Secondary,
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.SemiBold),
                                            color = if (isActive) Color(0xFF7CD4FF) else tokens.palette.inkMuted
                                        )
                                    }
                                    if (showTranslation && line3.isNotBlank()) {
                                        Text(
                                            text = line3,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (isActive) Color(0xFFFFFBF0) else tokens.palette.ink.copy(alpha = 0.80f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // Up next interactive queue pane
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PLAYING QUEUE (${playback.queue.size} TRACKS)",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = tokens.palette.inkMuted
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFFFD84D))
                                .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                .bouncyClick { onOpenManageQueue() }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "MANAGE",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.sp),
                                    color = Color(0xFF111111)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = Color(0xFF111111),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(playback.queue, key = { i, q -> "tab_q_${i}_${q.id}" }) { idx, qTrack ->
                            val isNow = qTrack.id == track?.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isNow) Color(0xFFCCFF00) else tokens.palette.surface2)
                                    .border(
                                        width = if (isNow) 2.2.dp else 1.6.dp,
                                        color = if (isNow) Color(0xFF111111) else tokens.palette.borderColor,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .bouncyClick { onSelectTrack(qTrack) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%02d", idx + 1),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = if (isNow) Color(0xFF111111) else tokens.palette.inkMuted
                                )
                                GenerativeAlbumCover(track = qTrack, size = 40.dp, cornerRadius = 8.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = qTrack.title,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                        color = if (isNow) Color(0xFF111111) else tokens.palette.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = qTrack.artist,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isNow) Color(0xFF282433) else tokens.palette.inkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isNow) {
                                    OrngPillBadge(text = "PLAYING", bgColor = Color(0xFF111111), contentColor = Color(0xFFCCFF00), useMono = true)
                                }
                            }
                        }
                    }
                }

                else -> {
                    // Studio & hi-res audio signal info pane
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF111111))
                                .border(2.2.dp, Color(0xFFCCFF00), RoundedCornerShape(14.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "HI-RES AUDIO SIGNAL PATH",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = Color(0xFFCCFF00)
                            )
                            Text(
                                text = "${track?.codec?.uppercase(Locale.US) ?: "PCM"} · ${track?.bitDepth ?: 24}-BIT · ${(track?.sampleRateHz ?: 48000) / 1000} kHz · ${track?.bitrateKbps ?: 320} kbps",
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = Color.White
                            )
                            Text(
                                text = "ALBUM: ${track?.album?.ifBlank { "Single" } ?: "—"}  ·  ${track?.bpm ?: 110} BPM",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                color = Color(0xFF7CD4FF)
                            )
                        }

                        Text(
                            text = "QUICK PLAYBACK SPEED",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = tokens.palette.inkMuted
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0.8f to "0.8×", 1.0f to "1.0×", 1.15f to "1.15×", 1.3f to "1.3×").forEach { (spd, lbl) ->
                                val active = kotlin.math.abs(settings.playbackSpeed - spd) < 0.04f
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) Color(0xFFCCFF00) else tokens.palette.surface2)
                                        .border(2.dp, if (active) Color(0xFF111111) else tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                        .bouncyClick { onSpeedChange(spd) }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = lbl,
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                        color = if (active) Color(0xFF111111) else tokens.palette.ink
                                    )
                                }
                            }
                        }

                        Text(
                            text = "STUDIO VOCAL REMOVER (KARAOKE)",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = tokens.palette.inkMuted
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0f to "OFF", 0.55f to "SOFT", 1.0f to "FULL KARAOKE").forEach { (kVal, lbl) ->
                                val active = kotlin.math.abs(settings.karaokeStrength - kVal) < 0.15f
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) Color(0xFFFF9DE2) else tokens.palette.surface2)
                                        .border(2.dp, if (active) Color(0xFF111111) else tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                        .bouncyClick { onKaraokeChange(kVal) }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = lbl,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                        color = if (active) Color(0xFF111111) else tokens.palette.ink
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
