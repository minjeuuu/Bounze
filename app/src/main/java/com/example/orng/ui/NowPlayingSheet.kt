package com.example.orng.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.PlaybackUiState
import com.example.orng.audio.AudioTelemetry
import com.example.orng.data.BookmarkEntity
import com.example.orng.data.NowPlayingSkin
import com.example.orng.data.OrngSettingsState
import com.example.orng.data.RepeatModeState
import com.example.orng.data.ShuffleModeState
import com.example.orng.data.TrackEntity
import com.example.orng.online.AdFreeYouTubeVideoStage
import com.example.ui.theme.LocalOrngTokens
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

private tailrec fun Context.findSheetHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findSheetHostActivity()
    else -> null
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun NowPlayingSheet(
    playback: PlaybackUiState,
    settings: OrngSettingsState,
    telemetry: AudioTelemetry,
    bookmarks: List<BookmarkEntity>,
    activeLyricLine: String,
    companionBuddyId: String,
    equippedAccessories: Set<String>,
    showCompanionOnStage: Boolean,
    onCollapse: () -> Unit,
    onSelectSkin: (String) -> Unit,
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
    onSetAbLoop: (Long?, Long?) -> Unit,
    onAddBookmark: (String, Long, String) -> Unit,
    onExportWavTrim: (Long, Long) -> Unit,
    onSelectTrack: (TrackEntity) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onSaveQueueAsPlaylist: (String) -> Unit,
    onPetCompanion: () -> Unit,
    onDownloadVideoById: ((String) -> Unit)? = null
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val hostActivity = remember(context) { context.findSheetHostActivity() }
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val track = playback.currentTrack
    val activeSkin = remember(settings.activeSkinId) {
        NowPlayingSkin.entries.firstOrNull { it.id == settings.activeSkinId } ?: NowPlayingSkin.SOFT_M3
    }

    var isVideoMode by remember(track?.id) { mutableStateOf(false) }
    var showQueueDialog by remember { mutableStateOf(false) }
    var showTrimmerDialog by remember { mutableStateOf(false) }
    var showBookmarkDialog by remember { mutableStateOf(false) }

    val hideExternalProgressBar = !isVideoMode && activeSkin in setOf(
        NowPlayingSkin.IPOD_CLASSIC,
        NowPlayingSkin.STATIONERY,
        NowPlayingSkin.NEOBRUTAL_CREAM,
        NowPlayingSkin.CASSETTE_DECK,
        NowPlayingSkin.MINIDISC
    )

    LaunchedEffect(isVideoMode) {
        if (isVideoMode && playback.isPlaying) {
            onTogglePlay()
        }
    }

    BackHandler(enabled = isVideoMode) {
        isVideoMode = false
    }

    val progress = (playback.positionMs.toFloat() / playback.durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
    val abStartFrac = playback.abLoopStartMs?.let { it.toFloat() / playback.durationMs.coerceAtLeast(1L) }
    val abEndFrac = playback.abLoopEndMs?.let { it.toFloat() / playback.durationMs.coerceAtLeast(1L) }
    val pomodoroText = String.format(Locale.US, "%02d:%02d", playback.pomodoroRemainingSec / 60, playback.pomodoroRemainingSec % 60)

    val pulseTransition = rememberInfiniteTransition(label = "sheetVideoPulse")
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(720, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "sheetDotAlpha"
    )

    val stageSlot: @Composable () -> Unit = {
        AnimatedContent(
            targetState = isVideoMode,
            transitionSpec = { fadeIn(tween(170)) togetherWith fadeOut(tween(130)) },
            label = "sheet_stage_switch"
        ) { videoActive ->
            if (videoActive) {
                val resolvedVid = remember(track?.id) {
                    track?.id?.takeIf { it.startsWith("yt_") }?.removePrefix("yt_")
                }
                Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(x = 4.dp, y = 4.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(tokens.palette.ink)
                    )
                    AdFreeYouTubeVideoStage(
                        videoId = resolvedVid,
                        directVideoUrl = track?.uriString?.takeIf {
                            it.startsWith("http") && !it.contains("youtube.com/watch")
                        },
                        trackTitle = track?.title ?: "BOUNZE Video",
                        trackArtist = track?.artist ?: "BOUNZE",
                        onCloseVideo = { isVideoMode = false },
                        onDownloadVideo = onDownloadVideoById,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 10f)
                    )
                }
            } else {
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
                    onSelectTrack = onSelectTrack
                )
            }
        }
    }

    val controlsSlot: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (track != null) {
                Box(modifier = Modifier.fillMaxWidth().padding(end = 3.dp, bottom = 3.dp)) {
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
                            .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(16.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = tokens.palette.ink,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .basicMarquee(
                                        iterations = Int.MAX_VALUE,
                                        initialDelayMillis = 1000,
                                        repeatDelayMillis = 1200,
                                        spacing = MarqueeSpacing(26.dp),
                                        velocity = 36.dp
                                    )
                            )
                            Text(
                                text = "${track.artist} · ${track.album}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = tokens.palette.inkMuted,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .basicMarquee(
                                        iterations = Int.MAX_VALUE,
                                        initialDelayMillis = 1400,
                                        repeatDelayMillis = 1500,
                                        spacing = MarqueeSpacing(26.dp),
                                        velocity = 30.dp
                                    )
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (track.isFavorite) Color(0xFFFF9DE2) else tokens.palette.surface2)
                                .border(2.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                                .bouncyClick { onToggleFavorite(track) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Favorite",
                                tint = if (track.isFavorite) Color(0xFF111111) else tokens.palette.ink,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            SheetLiveSignalStrip(
                telemetry = telemetry,
                isPlaying = playback.isPlaying || isVideoMode,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
            )

            if (!isVideoMode) {
                if (!hideExternalProgressBar) {
                    BounzeSeekbarRouter(
                        styleId = settings.seekbarStyleId,
                        peaksJson = track?.waveformPeaksJson ?: "[]",
                        progress = progress,
                        abStartFrac = abStartFrac,
                        abEndFrac = abEndFrac,
                        buddyId = companionBuddyId,
                        isPlaying = playback.isPlaying,
                        beatPulse = telemetry.beatPulse,
                        codecBadge = track?.codec ?: "HI-RES",
                        onSeekFraction = { frac -> onSeekMs((frac * playback.durationMs).toLong()) }
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            formatDurationMs(playback.positionMs),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold),
                            color = tokens.palette.ink
                        )
                        Text(
                            formatDurationMs(playback.durationMs),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold),
                            color = tokens.palette.inkMuted
                        )
                    }
                }

                if (activeSkin != NowPlayingSkin.IPOD_CLASSIC) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onCycleShuffle, modifier = Modifier.minimumInteractiveComponentSize()) {
                            val isShuf = settings.shuffleMode != ShuffleModeState.OFF.name
                            Icon(
                                Icons.Rounded.Shuffle,
                                contentDescription = "Shuffle",
                                tint = if (isShuf) tokens.palette.accent else tokens.palette.inkMuted
                            )
                        }
                        IconButton(onClick = { onSkipDelta(-10) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Rounded.Replay10, contentDescription = "Back 10 seconds", tint = tokens.palette.ink)
                        }
                        IconButton(onClick = onPrev, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = tokens.palette.ink, modifier = Modifier.size(30.dp))
                        }
                        BrutalMechanicalButton(
                            onClick = onTogglePlay,
                            containerColor = Color(0xFFCCFF00),
                            borderColor = Color(0xFF111111),
                            shadowOffset = 4.dp,
                            cornerRadius = 999.dp,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(66.dp).testTag("np_play_pause_button")
                        ) {
                            Icon(
                                imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playback.isPlaying) "Pause" else "Play",
                                tint = Color(0xFF111111),
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        IconButton(onClick = onNext, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = tokens.palette.ink, modifier = Modifier.size(30.dp))
                        }
                        IconButton(onClick = { onSkipDelta(10) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10 seconds", tint = tokens.palette.ink)
                        }
                        IconButton(onClick = onCycleRepeat, modifier = Modifier.minimumInteractiveComponentSize()) {
                            val rep = runCatching { RepeatModeState.valueOf(settings.repeatMode) }.getOrDefault(RepeatModeState.ALL)
                            Icon(
                                imageVector = if (rep == RepeatModeState.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                contentDescription = "Repeat mode",
                                tint = if (rep != RepeatModeState.OFF) tokens.palette.accent else tokens.palette.inkMuted
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (playback.isMuted) Color(0xFFFF6B6B) else tokens.palette.surface)
                                .border(2.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                                .bouncyClick { onToggleMute() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (playback.isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                contentDescription = "Mute",
                                tint = if (playback.isMuted) Color(0xFF111111) else tokens.palette.ink,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        NeoBrutalSlider(
                            value = if (playback.isMuted) 0f else playback.volume,
                            onValueChange = onVolumeChange,
                            valueRange = 0f..1f,
                            fillColor = Color(0xFFCCFF00),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BrutalMechanicalButton(
                    onClick = {
                        when {
                            playback.abLoopStartMs == null -> onSetAbLoop(playback.positionMs, null)
                            playback.abLoopEndMs == null -> onSetAbLoop(playback.abLoopStartMs, playback.positionMs)
                            else -> onSetAbLoop(null, null)
                        }
                    },
                    containerColor = if (playback.abLoopStartMs != null) Color(0xFFCCFF00) else tokens.palette.surface,
                    shadowOffset = 2.dp,
                    cornerRadius = 10.dp,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Text(
                        text = when {
                            playback.abLoopStartMs == null -> "SET A"
                            playback.abLoopEndMs == null -> "SET B"
                            else -> "CLEAR A-B"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = if (playback.abLoopStartMs != null) Color(0xFF111111) else tokens.palette.ink
                    )
                }
                BrutalMechanicalButton(
                    onClick = { showBookmarkDialog = true },
                    containerColor = Color(0xFF7CD4FF),
                    shadowOffset = 2.dp,
                    cornerRadius = 10.dp,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(15.dp))
                        Text(
                            text = "MARK (${bookmarks.size})",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = Color(0xFF111111)
                        )
                    }
                }
                BrutalMechanicalButton(
                    onClick = { showTrimmerDialog = true },
                    containerColor = Color(0xFFFFD84D),
                    shadowOffset = 2.dp,
                    cornerRadius = 10.dp,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(15.dp))
                        Text(
                            text = "TRIM WAV",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = Color(0xFF111111)
                        )
                    }
                }
            }

            if (bookmarks.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    bookmarks.forEach { bm ->
                        OrngPillBadge(
                            text = "${formatDurationMs(bm.positionMs)} · ${bm.note}",
                            modifier = Modifier.clickable { onSeekMs(bm.positionMs) }
                        )
                    }
                }
            }
        }
    }

    OrngBackdrop(
        modifier = Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {}
        )
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            val isTablet = maxWidth >= 680.dp
            val horizPad = if (isTablet) 24.dp else 16.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1020.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.palette.surface)
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizPad, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(tokens.palette.surface)
                                .border(2.dp, tokens.palette.ink, RoundedCornerShape(11.dp))
                                .bouncyClick {
                                    if (isVideoMode) isVideoMode = false else onCollapse()
                                }
                                .testTag("collapse_now_playing"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Close Now Playing", tint = tokens.palette.ink)
                        }

                        if (track != null) {
                            OrngPillBadge(
                                text = if (isVideoMode) "VIDEO" else if (track.isHiRes) "HI-RES · ${track.technicalBadge}" else track.technicalBadge,
                                bgColor = if (isVideoMode) Color(0xFF7CD4FF) else Color(0xFF111111),
                                contentColor = if (isVideoMode) Color(0xFF111111) else Color(0xFFCCFF00),
                                useMono = true
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (isVideoMode) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFFFFD84D))
                                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                        .bouncyClick { NativePictureInPictureHelper.enterNativePiP(hostActivity) }
                                        .testTag("sheet_video_pip_btn"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "Picture in Picture", tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(tokens.palette.surface)
                                        .border(2.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                                        .bouncyClick { showQueueDialog = true }
                                        .testTag("open_queue_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.QueueMusic, contentDescription = "Open Queue", tint = tokens.palette.ink, modifier = Modifier.size(19.dp))
                                }
                            }

                            Box(modifier = Modifier.padding(end = 2.dp, bottom = 2.dp)) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .offset(x = 2.dp, y = 2.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(tokens.palette.ink)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isVideoMode) Color(0xFFCCFF00) else Color(0xFF7CD4FF))
                                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                        .bouncyClick { if (track != null) isVideoMode = !isVideoMode }
                                        .testTag("sheet_top_right_video_btn"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isVideoMode) Icons.Rounded.Headphones else Icons.Rounded.OndemandVideo,
                                        contentDescription = if (isVideoMode) "Audio Deck" else "Video",
                                        tint = Color(0xFF111111),
                                        modifier = Modifier.size(19.dp)
                                    )
                                    if (playback.isPlaying || isVideoMode) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp)
                                                .size(6.dp)
                                                .alpha(dotAlpha)
                                                .clip(CircleShape)
                                                .background(if (isVideoMode) Color(0xFF111111) else Color(0xFFFF3B5C))
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(2.2.dp).background(tokens.palette.ink))
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .brutalElasticOverscroll()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = horizPad, vertical = 12.dp)
                        .padding(bottom = navBottomInset + 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!isVideoMode) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            NowPlayingSkin.entries.forEach { skin ->
                                NeoBrutalOptionPill(
                                    label = if (skin == NowPlayingSkin.CASSETTE_DECK) "Cassette" else skin.shortName,
                                    selected = activeSkin == skin,
                                    selectedColor = Color(0xFFCCFF00),
                                    onClick = { onSelectSkin(skin.id) },
                                    modifier = Modifier.testTag("skin_chip_${skin.id}")
                                )
                            }
                        }
                    }

                    if (isTablet) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(modifier = Modifier.weight(1f)) { stageSlot() }
                            Box(modifier = Modifier.weight(1f)) { controlsSlot() }
                        }
                    } else {
                        stageSlot()
                        controlsSlot()
                    }
                }
            }
        }
    }

    if (showQueueDialog) {
        var newPlName by remember { mutableStateOf("") }
        BounzeFullBleedDialog(onDismissRequest = { showQueueDialog = false }) {
            OrngBackdrop(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize().imePadding()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFFFD84D))
                            .statusBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NeoBrutalCircleButton(
                                onClick = { showQueueDialog = false },
                                bgColor = Color(0xFF111111),
                                size = 42.dp
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close Queue", tint = Color(0xFFCCFF00), modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("UP NEXT QUEUE", style = MaterialTheme.typography.titleLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                                Text("${playback.queue.size} TRACKS · REORDER OR SAVE MIX", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF282433))
                            }
                        }
                        Box(modifier = Modifier.fillMaxWidth().height(2.6.dp).background(Color(0xFF111111)))
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1f).brutalElasticOverscroll(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = navBottomInset + 24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(tokens.palette.surface)
                                        .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
                                        .padding(horizontal = 12.dp, vertical = 12.dp)
                                ) {
                                    if (newPlName.isEmpty()) {
                                        Text("Save queue as playlist...", style = MaterialTheme.typography.bodyMedium, color = tokens.palette.inkMuted)
                                    }
                                    BasicTextField(
                                        value = newPlName,
                                        onValueChange = { newPlName = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = tokens.palette.ink, fontWeight = FontWeight.Black),
                                        cursorBrush = SolidColor(tokens.palette.accent),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                BrutalMechanicalButton(
                                    onClick = {
                                        onSaveQueueAsPlaylist(newPlName.ifBlank { "Queue Mix" })
                                        newPlName = ""
                                    },
                                    containerColor = Color(0xFFCCFF00),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    Text("SAVE", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                                }
                            }
                        }

                        itemsIndexed(playback.queue, key = { idx, t -> "${t.id}_$idx" }) { idx, item ->
                            val isCur = idx == playback.queueIndex
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isCur) Color(0xFFCCFF00) else tokens.palette.surface)
                                    .border(2.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
                                    .clickable { onSelectTrack(item) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%02d", idx + 1),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = if (isCur) Color(0xFF111111) else tokens.palette.inkMuted
                                )
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black),
                                    color = if (isCur) Color(0xFF111111) else tokens.palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { if (idx > 0) onMoveQueueItem(idx, idx - 1) }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = if (isCur) Color(0xFF111111) else tokens.palette.ink, modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = { if (idx < playback.queue.lastIndex) onMoveQueueItem(idx, idx + 1) }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = if (isCur) Color(0xFF111111) else tokens.palette.ink, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBookmarkDialog && track != null) {
        var note by remember { mutableStateOf("") }
        val quickTags = remember { listOf("Chorus", "Drop", "Bridge", "Solo", "Favorite Line", "Outro") }
        BounzeFullBleedDialog(onDismissRequest = { showBookmarkDialog = false }) {
            OrngBackdrop(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize().imePadding()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF7CD4FF))
                            .statusBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NeoBrutalCircleButton(
                                onClick = { showBookmarkDialog = false },
                                bgColor = Color(0xFF111111),
                                size = 42.dp
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color(0xFFCCFF00), modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("BOOKMARK STUDIO", style = MaterialTheme.typography.titleLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                                Text("AT ${formatDurationMs(playback.positionMs)} · ${bookmarks.size} SAVED", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF282433))
                            }
                        }
                        Box(modifier = Modifier.fillMaxWidth().height(2.6.dp).background(Color(0xFF111111)))
                    }
                    LazyColumn(
                        modifier = Modifier.weight(1f).brutalElasticOverscroll(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = navBottomInset + 24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                quickTags.forEach { tag ->
                                    NeoBrutalOptionPill(
                                        label = tag,
                                        selected = note.equals(tag, ignoreCase = true),
                                        selectedColor = Color(0xFFFFD84D),
                                        onClick = { note = tag }
                                    )
                                }
                            }
                        }
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(tokens.palette.surface)
                                    .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
                                    .padding(14.dp)
                            ) {
                                if (note.isEmpty()) {
                                    Text("Note at ${formatDurationMs(playback.positionMs)}...", style = MaterialTheme.typography.bodyMedium, color = tokens.palette.inkMuted)
                                }
                                BasicTextField(
                                    value = note,
                                    onValueChange = { note = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = tokens.palette.ink, fontWeight = FontWeight.Black),
                                    cursorBrush = SolidColor(tokens.palette.accent),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        item {
                            BrutalMechanicalButton(
                                onClick = {
                                    onAddBookmark(track.id, playback.positionMs, note.ifBlank { "Bookmark" })
                                    showBookmarkDialog = false
                                },
                                containerColor = Color(0xFFCCFF00),
                                modifier = Modifier.fillMaxWidth().height(52.dp)
                            ) {
                                Text("SAVE BOOKMARK", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                            }
                        }
                    }
                }
            }
        }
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
}

@Composable
private fun SheetLiveSignalStrip(
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "sheetSignalPhase")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1_250, easing = LinearEasing)),
        label = "signalPhase"
    )
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(Color(0xFF0E1018))
            .border(1.8.dp, Color(0xFF282C3D), RoundedCornerShape(9.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        val bars = 24
        val gap = 3.dp.toPx()
        val bw = ((size.width - gap * (bars - 1)) / bars).coerceAtLeast(2f)
        for (i in 0 until bars) {
            val wave = if (isPlaying) {
                (0.24f + 0.48f * ((sin(phase + i * 0.52f) + 1f) * 0.5f) + telemetry.rms * 0.28f).coerceIn(0.14f, 1f)
            } else {
                0.14f
            }
            val bh = size.height * wave
            val col = when (i % 3) {
                0 -> Color(0xFFCCFF00)
                1 -> Color(0xFF7CD4FF)
                else -> Color(0xFFFF9DE2)
            }
            drawRoundRect(
                color = col,
                topLeft = Offset(i * (bw + gap), size.height - bh),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
        }
    }
}
