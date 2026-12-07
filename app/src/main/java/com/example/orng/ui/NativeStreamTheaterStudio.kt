package com.example.orng.ui

import android.app.Activity
import android.app.PictureInPictureParams
import android.os.Build
import android.util.Rational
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.NativeStreamSessionState
import com.example.orng.audio.AudioTelemetry
import com.example.orng.audio.StreamPlaybackModeController
import com.example.orng.online.AdFreeYouTubeVideoStage
import com.example.orng.online.BounzeOnlineService
import com.example.orng.online.OnlineRadioStation
import com.example.orng.online.YouTubeMusicService
import com.example.orng.online.YtMusicItem
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Android 8+ / Android 12+ Native Picture-in-Picture launcher for BOUNZE! streams.
 */
object NativePictureInPictureHelper {
    var isActivityInPipMode by mutableStateOf(false)
    var isPlayerTabVideoActive by mutableStateOf(false)
    var isTheaterVideoLive by mutableStateOf(false)

    fun syncAutoEnterPiP(
        activity: Activity?,
        enabled: Boolean,
        aspectWidth: Int = 16,
        aspectHeight: Int = 9
    ) {
        if (activity == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        runCatching {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(
                    Rational(
                        aspectWidth.coerceAtLeast(1),
                        aspectHeight.coerceAtLeast(1)
                    )
                )
                .setAutoEnterEnabled(enabled)
                .setSeamlessResizeEnabled(true)
                .build()
            activity.setPictureInPictureParams(params)
        }
    }

    fun enterNativePiP(
        activity: Activity?,
        aspectWidth: Int = 16,
        aspectHeight: Int = 9
    ): Boolean {
        if (activity == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        return runCatching {
            val builder = PictureInPictureParams.Builder()
                .setAspectRatio(
                    Rational(
                        aspectWidth.coerceAtLeast(1),
                        aspectHeight.coerceAtLeast(1)
                    )
                )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                builder.setAutoEnterEnabled(false)
                builder.setSeamlessResizeEnabled(true)
            }
            activity.enterPictureInPictureMode(builder.build())
        }.getOrDefault(false)
    }
}

private data class StreamReactionBurst(
    val id: String = UUID.randomUUID().toString(),
    val icon: ImageVector,
    val iconTint: Color,
    val badgeBg: Color,
    val horizontalBias: Float,
    val swayPx: Float,
    val targetRotationDeg: Float
)

/**
 * Complete Neo-Brutalist Native Stream Theater Overlay for BOUNZE!:
 * Tight top-pinned header and true fullscreen HUD with Screen-Lock toggle.
 * Embeds the pure native Media3 ExoPlayer (`AdFreeYouTubeVideoStage`) with 1-tap Reload/Force-HLS
 * Recovery bar for `.m3u8` / `error_code_io_bad_http_status` / `error_code_parsing_container_unsupported`.
 * Live 32-bar beat-reactive Neo-Brutalist spectrum with peak caps driven by `AudioTelemetry`.
 * Pure vector icon reaction bursts with combo counter, instant Previous/Next stream switching,
 *   Up-Next Queue rail, and 1-tap Offline HD Download.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NativeStreamTheaterOverlay(
    session: NativeStreamSessionState,
    telemetry: AudioTelemetry,
    isPlayingAudio: Boolean,
    onSelectStream: (YtMusicItem) -> Unit,
    onNextStream: () -> Unit,
    onPreviousStream: () -> Unit,
    onDownloadVideo: (String) -> Unit,
    onEnterPiP: () -> Unit,
    onClose: () -> Unit,
    isInPipMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val theaterHostActivity = androidx.compose.ui.platform.LocalContext.current as? Activity
    val scope = rememberCoroutineScope()
    val reactions = remember { mutableStateListOf<StreamReactionBurst>() }
    var reactionCombo by remember { mutableIntStateOf(0) }
    var isLocalFullscreen by remember(session.isFullscreenRequested) {
        mutableStateOf(session.isFullscreenRequested)
    }
    var showFullscreenHud by remember { mutableStateOf(true) }
    var isScreenLocked by remember { mutableStateOf(false) }
    var stageReloadNonce by remember { mutableIntStateOf(0) }
    var showFullLyricsOverlay by remember { mutableStateOf(false) }
    var theaterVideoPosMs by remember { mutableLongStateOf(0L) }
    var theaterVideoPlaying by remember { mutableStateOf(true) }
    val activeItem = session.activeItem
    val activeVid = session.activeVideoId ?: activeItem?.videoId
    // never pass an adaptive video-only YouTube DASH URL as directVideoUrl when videoId is known
    // Doing so bypasses MergingMediaSource(video + audio) and causes silent video playback.
    val rawDirectUrl = if (activeVid.isNullOrBlank()) session.resolvedStreams?.videoStreamUrl else null
    val isHlsStream = remember(rawDirectUrl) {
        rawDirectUrl != null && StreamPlaybackModeController.inferStreamMimeType(rawDirectUrl) != null
    }
    val displayTitle = activeItem?.title ?: session.resolvedStreams?.title ?: "Bounze Native Stream"
    val displayArtist = activeItem?.artist ?: session.resolvedStreams?.artist ?: "Bounze"
    val preferExactVid = !activeVid.isNullOrBlank() && (
        activeItem?.isVideo == true ||
            com.example.orng.online.ExactVideoSelectionLock.isLocked(activeVid)
        )
    val theaterPipReady = session.isTheaterOpen && session.isVideoMode && theaterVideoPlaying
    androidx.compose.runtime.DisposableEffect(theaterPipReady, theaterHostActivity) {
        NativePictureInPictureHelper.isTheaterVideoLive = theaterPipReady
        NativePictureInPictureHelper.syncAutoEnterPiP(
            theaterHostActivity,
            enabled = theaterPipReady
        )
        onDispose {
            NativePictureInPictureHelper.isTheaterVideoLive = false
            NativePictureInPictureHelper.syncAutoEnterPiP(
                theaterHostActivity,
                enabled = NativePictureInPictureHelper.isPlayerTabVideoActive
            )
        }
    }

    var theaterLyricsLrc by remember(activeVid, displayTitle, displayArtist) { mutableStateOf("") }
    var theaterLyricsLoading by remember(activeVid) { mutableStateOf(false) }
    var theaterLyricsSource by remember(activeVid) { mutableStateOf("") }

    val parsedTheaterLyrics = remember(theaterLyricsLrc) {
        if (theaterLyricsLrc.isBlank()) null else com.example.orng.lyrics.LrcParser.parse(theaterLyricsLrc)
    }
    val theaterVocalTracker = remember(activeVid, theaterLyricsLrc) { com.example.orng.lyrics.LiveVocalSyncTracker() }
    var theaterAutoOffsetMs by remember(activeVid) { mutableLongStateOf(0L) }
    var theaterMvAligned by remember(activeVid) { mutableStateOf(false) }

    LaunchedEffect(activeVid, parsedTheaterLyrics, theaterMvAligned) {
        val p = parsedTheaterLyrics ?: return@LaunchedEffect
        if (!p.isSynced || theaterMvAligned) {
            theaterAutoOffsetMs = 0L
            return@LaunchedEffect
        }
        while (kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]?.isActive == true) {
            val snap = theaterVocalTracker.step(
                plan = null,
                positionMs = (theaterVideoPosMs + p.embeddedOffsetMs).coerceAtLeast(0L),
                telemetry = com.example.orng.audio.AudioAnalysisBus.telemetry.value,
                isPlaying = theaterVideoPlaying,
                voiceSyncEnabled = true,
                parsedLyrics = p,
                rawPositionMs = (theaterVideoPosMs + p.embeddedOffsetMs).coerceAtLeast(0L),
                allowAutoGlobalOffset = true,
                appliedAutoOffsetMs = theaterAutoOffsetMs
            )
            val candidateOff = snap.recommendedGlobalOffsetMs.coerceIn(-90_000L, 20_000L)
            if (candidateOff != theaterAutoOffsetMs) {
                theaterAutoOffsetMs = candidateOff
            }
            delay(45L)
        }
    }

    val activeTheaterLyricIdx = remember(parsedTheaterLyrics, theaterVideoPosMs, theaterAutoOffsetMs) {
        val p = parsedTheaterLyrics ?: return@remember -1
        if (!p.isSynced || p.lines.isEmpty()) -1
        else com.example.orng.lyrics.LrcParser.activeLineIndex(p, theaterVideoPosMs, 0L, theaterAutoOffsetMs)
    }

    // Pre-fetch & MV-align lyrics automatically as soon as the video loads (including SponsorBlock & timed captions)
    LaunchedEffect(activeVid, displayTitle, displayArtist) {
        if (theaterLyricsLrc.isBlank() && !theaterLyricsLoading && displayTitle.isNotBlank()) {
            theaterLyricsLoading = true
            val res = runCatching {
                com.example.orng.lyrics.OnlineLyricsRepository.fetchLyrics(
                    title = displayTitle,
                    artist = displayArtist,
                    durationMs = (activeItem?.durationSec ?: 0L) * 1000L
                )
            }.getOrNull()
            if (res != null && res.lrcText.isNotBlank()) {
                var finalLrc = res.lrcText
                var badge = res.provider.badge
                val vid = activeVid
                if (!vid.isNullOrBlank() && vid.length == 11) {
                    val mvAligned = runCatching {
                        com.example.orng.lyrics.YouTubeVideoTimedLyricsAligner.alignForMusicVideo(
                            videoId = vid,
                            studioLrc = res.lrcText,
                            studioTrackDurationMs = (activeItem?.durationSec ?: 0L) * 1000L
                        )
                    }.getOrNull()
                    if (mvAligned != null && mvAligned.alignedLrc.isNotBlank()) {
                        finalLrc = mvAligned.alignedLrc
                        badge = mvAligned.strategyLabel
                        theaterMvAligned = true
                        theaterAutoOffsetMs = 0L
                    }
                }
                theaterLyricsLrc = finalLrc
                theaterLyricsSource = badge
            }
            theaterLyricsLoading = false
        }
    }

    LaunchedEffect(reactionCombo) {
        if (reactionCombo > 0) {
            delay(2_200L)
            reactionCombo = 0
        }
    }

    LaunchedEffect(isLocalFullscreen, showFullscreenHud, isScreenLocked) {
        if (isLocalFullscreen && showFullscreenHud && !isScreenLocked) {
            delay(3_500L)
            showFullscreenHud = false
        }
    }

    fun fireReaction(icon: ImageVector, iconTint: Color, badgeBg: Color) {
        reactionCombo++
        val burst = StreamReactionBurst(
            icon = icon,
            iconTint = iconTint,
            badgeBg = badgeBg,
            horizontalBias = Random.nextFloat().coerceIn(0.12f, 0.88f),
            swayPx = Random.nextFloat() * 56f - 28f,
            targetRotationDeg = Random.nextFloat() * 34f - 17f
        )
        reactions.add(burst)
        scope.launch {
            delay(1_900L)
            reactions.remove(burst)
        }
    }

    // true 100% BORDERLESS VIDEO-only PICTURE-IN-PICTURE MODE: Hide all app/theater chrome & padding
    val effectivePip = isInPipMode || NativePictureInPictureHelper.isActivityInPipMode
    if (effectivePip) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            key(activeVid, rawDirectUrl, stageReloadNonce) {
                AdFreeYouTubeVideoStage(
                    videoId = activeVid,
                    directVideoUrl = rawDirectUrl,
                    trackTitle = displayTitle,
                    trackArtist = displayArtist,
                    onCloseVideo = onClose,
                    onDownloadVideo = onDownloadVideo,
                    onPreviousTrack = onPreviousStream,
                    onNextTrack = onNextStream,
                    onTrackEnded = onNextStream,
                    onPositionUpdate = { vPos, vPlaying ->
                        theaterVideoPosMs = vPos
                        theaterVideoPlaying = vPlaying
                    },
                    isInPipMode = true,
                    preferExactVideoId = preferExactVid,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        return
    }

    // true FULLSCREEN MODE: Video fills entire screen with top-pinned compact title, screen lock & recovery controls
    if (isLocalFullscreen) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable { showFullscreenHud = !showFullscreenHud }
        ) {
            key(activeVid, rawDirectUrl, stageReloadNonce) {
                AdFreeYouTubeVideoStage(
                    videoId = activeVid,
                    directVideoUrl = rawDirectUrl,
                    trackTitle = displayTitle,
                    trackArtist = displayArtist,
                    onCloseVideo = { isLocalFullscreen = false },
                    onDownloadVideo = onDownloadVideo,
                    onPositionUpdate = { vPos, vPlaying ->
                        theaterVideoPosMs = vPos
                        theaterVideoPlaying = vPlaying
                    },
                    preferExactVideoId = preferExactVid,
                    modifier = Modifier.fillMaxSize()
                )
            }

            AnimatedVisibility(
                visible = showFullscreenHud,
                enter = fadeIn(tween(140)),
                exit = fadeOut(tween(180)),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xDD000000), Color(0x88000000), Color.Transparent)
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isScreenLocked) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp)
                        ) {
                            Text(
                                text = displayTitle,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isHlsStream) "$displayArtist · HLS M3U8" else displayArtist,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontSize = 10.sp
                                ),
                                color = Color(0xFFCCFF00),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (isScreenLocked) Color(0xFFFF6B6B) else Color(0xFF232635))
                                .border(1.8.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(9.dp))
                                .bouncyClick { isScreenLocked = !isScreenLocked },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isScreenLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = if (isScreenLocked) "Unlock Screen" else "Lock Screen",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        if (!isScreenLocked) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(Color(0xFF7CD4FF))
                                    .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                                    .bouncyClick { stageReloadNonce++ },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Refresh,
                                    contentDescription = "Reload Stream",
                                    tint = Color(0xFF111111),
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(Color(0xFFFFD84D))
                                    .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                                    .bouncyClick { onEnterPiP() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.PictureInPictureAlt,
                                    contentDescription = "Picture in Picture",
                                    tint = Color(0xFF111111),
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(Color(0xFFCCFF00))
                                    .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                                    .bouncyClick { isLocalFullscreen = false },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.FullscreenExit,
                                    contentDescription = "Exit Fullscreen",
                                    tint = Color(0xFF111111),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(Color(0xFF14151E))
                                    .border(1.8.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(9.dp))
                                    .bouncyClick { onClose() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Close Theater",
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = session.isResolvingStream,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                BounzeMascotLoader(
                    label = "LOADING OFFICIAL HD VIDEO…",
                    subLabel = "Tuning cinema audio + video",
                    compact = true
                )
            }
        }
        return
    }

    // Standard theater mode + persistent full-screen lyrics overlay (video never stops!)
    Box(modifier = modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.palette.bg)
            .brutalElasticOverscroll(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. top theater console header (clean 2-row studio bar)
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OrngPillBadge(
                            text = "NATIVE THEATER",
                            bgColor = Color(0xFFCCFF00),
                            contentColor = Color(0xFF111111),
                            useMono = true
                        )
                        OrngPillBadge(
                            text = when {
                                isHlsStream -> "HLS M3U8"
                                session.isVideoMode -> "HD VIDEO"
                                else -> "AUDIO"
                            },
                            bgColor = Color(0xFF7CD4FF),
                            contentColor = Color(0xFF111111),
                            useMono = true
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tokens.palette.surface)
                            .border(2.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                            .bouncyClick { onClose() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Close Theater",
                            tint = tokens.palette.ink,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1.25f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFFFD84D))
                            .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                            .bouncyClick { showFullLyricsOverlay = true }
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Lyrics,
                                contentDescription = "Full Lyrics",
                                tint = Color(0xFF111111),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "LYRICS",
                                maxLines = 1,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.5.sp
                                ),
                                color = Color(0xFF111111)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF7CD4FF))
                            .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                            .bouncyClick { stageReloadNonce++ }
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = "Reload Stream",
                                tint = Color(0xFF111111),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "RELOAD",
                                maxLines = 1,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.5.sp
                                ),
                                color = Color(0xFF111111)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(0.95f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFCCFF00))
                            .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                            .bouncyClick {
                                showFullscreenHud = true
                                isLocalFullscreen = true
                            }
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Fullscreen,
                                contentDescription = "Fullscreen",
                                tint = Color(0xFF111111),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "FULL",
                                maxLines = 1,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.5.sp
                                ),
                                color = Color(0xFF111111)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(0.9f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFD8C2FF))
                            .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                            .bouncyClick { onEnterPiP() }
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.PictureInPictureAlt,
                                contentDescription = "Picture in Picture",
                                tint = Color(0xFF111111),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "PiP",
                                maxLines = 1,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.5.sp
                                ),
                                color = Color(0xFF111111)
                            )
                        }
                    }
                }
            }
        }

        // 2. pure native EXOPLAYER stage + floating vector icon bursts
        item {
            Box(modifier = Modifier.fillMaxWidth()) {
                key(activeVid, rawDirectUrl, stageReloadNonce) {
                    AdFreeYouTubeVideoStage(
                        videoId = activeVid,
                        directVideoUrl = rawDirectUrl,
                        trackTitle = displayTitle,
                        trackArtist = displayArtist,
                        onCloseVideo = onClose,
                        onDownloadVideo = onDownloadVideo,
                        onPositionUpdate = { vPos, vPlaying ->
                            theaterVideoPosMs = vPos
                            theaterVideoPlaying = vPlaying
                        },
                        preferExactVideoId = preferExactVid,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 10f)
                    )
                }

                Box(modifier = Modifier.matchParentSize()) {
                    reactions.forEach { burst ->
                        AnimatedReactionParticle(
                            burst = burst,
                            modifier = Modifier.align(Alignment.BottomEnd)
                        )
                    }
                    AnimatedVisibility(
                        visible = reactionCombo >= 2,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 10.dp, end = 10.dp)
                    ) {
                        OrngPillBadge(
                            text = "HYPE ${reactionCombo}x",
                            bgColor = Color(0xFFFF9DE2),
                            contentColor = Color(0xFF111111),
                            useMono = true
                        )
                    }
                    AnimatedVisibility(
                        visible = session.isResolvingStream,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        BounzeMascotLoader(
                            label = "BOUNZING HD VIDEO…",
                            subLabel = "Resolving official stream",
                            compact = true
                        )
                    }
                }
            }
        }

        // 3. live spectrum + track action deck
        item {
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
                        .border(2.4.dp, tokens.palette.ink, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = displayTitle,
                                style = MaterialTheme.typography.titleMedium.copy(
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
                                        repeatDelayMillis = 1400,
                                        spacing = MarqueeSpacing(26.dp),
                                        velocity = 34.dp
                                    )
                            )
                            Text(
                                text = buildString {
                                    append(displayArtist)
                                    val variants = session.resolvedStreams?.videoVariants.orEmpty()
                                    if (variants.isNotEmpty()) {
                                        append(" · MAX ${variants.first().label}")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                color = tokens.palette.inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            TheaterReactionButton(
                                icon = Icons.Rounded.Favorite,
                                tint = Color(0xFF111111),
                                bgColor = Color(0xFFFF6B8B)
                            ) {
                                fireReaction(Icons.Rounded.Favorite, Color(0xFF111111), Color(0xFFFF6B8B))
                            }
                            TheaterReactionButton(
                                icon = Icons.Rounded.LocalFireDepartment,
                                tint = Color(0xFF111111),
                                bgColor = Color(0xFFFFB547)
                            ) {
                                fireReaction(Icons.Rounded.LocalFireDepartment, Color(0xFF111111), Color(0xFFFFB547))
                            }
                            TheaterReactionButton(
                                icon = Icons.Rounded.Bolt,
                                tint = Color(0xFF111111),
                                bgColor = Color(0xFFCCFF00)
                            ) {
                                fireReaction(Icons.Rounded.Bolt, Color(0xFF111111), Color(0xFFCCFF00))
                            }
                            TheaterReactionButton(
                                icon = Icons.Rounded.AutoAwesome,
                                tint = Color(0xFF111111),
                                bgColor = Color(0xFFC7B8FF)
                            ) {
                                fireReaction(Icons.Rounded.AutoAwesome, Color(0xFF111111), Color(0xFFC7B8FF))
                            }
                        }
                    }

                    LiveNeoBrutalSpectrumBar(
                        telemetry = telemetry,
                        active = isPlayingAudio || session.isTheaterOpen,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BrutalMechanicalButton(
                            onClick = onPreviousStream,
                            containerColor = tokens.palette.surface2,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = null, tint = tokens.palette.ink, modifier = Modifier.size(18.dp))
                                Text(
                                    "PREV",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                                    color = tokens.palette.ink
                                )
                            }
                        }

                        BrutalMechanicalButton(
                            onClick = onNextStream,
                            containerColor = Color(0xFFCCFF00),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "NEXT",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                                    color = Color(0xFF111111)
                                )
                                Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                            }
                        }

                        if (!activeVid.isNullOrBlank()) {
                            BrutalMechanicalButton(
                                onClick = { onDownloadVideo(activeVid) },
                                containerColor = Color(0xFF7CD4FF),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Rounded.Download, contentDescription = "Save Offline", tint = Color(0xFF111111), modifier = Modifier.size(17.dp))
                                    Text(
                                        "SAVE",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                                        color = Color(0xFF111111)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. up-next native stream queue rail
        if (session.streamQueue.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = tokens.palette.ink, modifier = Modifier.size(18.dp))
                        Text(
                            text = "UP NEXT QUEUE (${session.streamQueue.size})",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            ),
                            color = tokens.palette.ink
                        )
                    }
                    Text(
                        text = "INSTANT SWITCH",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 9.sp
                        ),
                        color = tokens.palette.inkMuted
                    )
                }
            }

            itemsIndexed(session.streamQueue, key = { idx, item -> "q_${item.videoId}_$idx" }) { idx, item ->
                val isActive = item.videoId == activeVid
                val isAudioItem = YouTubeMusicService.isLikelyAudioStream(item.title, item.artist, item.isVideo)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isActive) Color(0xFFCCFF00) else tokens.palette.surface)
                        .border(
                            width = if (isActive) 2.5.dp else 1.8.dp,
                            color = tokens.palette.ink,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .bouncyClick { onSelectStream(item) }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color(0xFF14151E))
                            .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                    ) {
                        if (item.thumbnailUrl.isNotBlank()) {
                            AsyncImage(
                                model = item.thumbnailUrl,
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .background(Color(0xFF111111))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = String.format(Locale.US, "%02d", idx + 1),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 8.sp
                                ),
                                color = Color(0xFFCCFF00)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = if (isActive) Color(0xFF111111) else tokens.palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${if (isAudioItem) "AUDIO" else "VIDEO"} · ${item.artist}${if (item.durationSec > 0L) " · ${formatDurationMs(item.durationSec * 1000L)}" else ""}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                            color = if (isActive) Color(0xFF282433) else tokens.palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (isActive) {
                        OrngPillBadge(
                            text = "ON AIR",
                            bgColor = Color(0xFF111111),
                            contentColor = Color(0xFFCCFF00),
                            useMono = true
                        )
                    } else {
                        Icon(
                            Icons.Rounded.PlayArrow,
                            contentDescription = "Play",
                            tint = tokens.palette.ink,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }

    AnimatedVisibility(
        visible = showFullLyricsOverlay,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(150)),
        modifier = Modifier.fillMaxSize()
    ) {
        androidx.activity.compose.BackHandler(enabled = true) { showFullLyricsOverlay = false }
        val theaterLyricsListState = rememberLazyListState()
        LaunchedEffect(activeTheaterLyricIdx) {
            val total = parsedTheaterLyrics?.lines?.size ?: 0
            if (activeTheaterLyricIdx in 0 until total) {
                runCatching {
                    theaterLyricsListState.animateScrollToItem((activeTheaterLyricIdx - 1).coerceAtLeast(0))
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.palette.bg)
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Neo-Brutal Video-Playing Status + Return to Video Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF111111))
                    .border(2.4.dp, Color(0xFFCCFF00), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (theaterVideoPlaying) Color(0xFFCCFF00) else Color(0xFFFFD84D))
                    )
                    Column {
                        Text(
                            text = if (theaterVideoPlaying) "VIDEO STILL PLAYING · FULL LYRICS" else "VIDEO PAUSED · FULL LYRICS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.sp
                            ),
                            color = Color(0xFFCCFF00),
                            maxLines = 1
                        )
                        Text(
                            text = "$displayTitle — $displayArtist",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color(0xFFCCFF00))
                        .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                        .bouncyClick { showFullLyricsOverlay = false }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "BACK TO VIDEO",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 9.5.sp
                        ),
                        color = Color(0xFF111111)
                    )
                }
            }

            if (theaterLyricsLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    BounzeMascotLoader(label = "SYNCING VIDEO LYRICS…", subLabel = "Video keeps playing non-stop")
                }
            } else if (parsedTheaterLyrics == null || parsedTheaterLyrics.lines.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BounzeMascotCanvas(mood = BounzyMood.SEARCH_DETECTIVE, modifier = Modifier.size(84.dp))
                        Text(
                            text = "No lyrics found for this video yet.",
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                            color = tokens.palette.ink
                        )
                        BrutalMechanicalButton(
                            onClick = {
                                scope.launch {
                                    theaterLyricsLoading = true
                                    val res = runCatching {
                                        com.example.orng.lyrics.OnlineLyricsRepository.fetchLyrics(
                                            title = displayTitle,
                                            artist = displayArtist,
                                            durationMs = (activeItem?.durationSec ?: 0L) * 1000L
                                        )
                                    }.getOrNull()
                                    if (res != null && res.lrcText.isNotBlank()) {
                                        var finalLrc = res.lrcText
                                        var badge = res.provider.badge
                                        val vid = activeVid
                                        if (!vid.isNullOrBlank() && vid.length == 11) {
                                            val mvAligned = runCatching {
                                                com.example.orng.lyrics.YouTubeVideoTimedLyricsAligner.alignForMusicVideo(
                                                    videoId = vid,
                                                    studioLrc = res.lrcText,
                                                    studioTrackDurationMs = (activeItem?.durationSec ?: 0L) * 1000L
                                                )
                                            }.getOrNull()
                                            if (mvAligned != null && mvAligned.alignedLrc.isNotBlank()) {
                                                finalLrc = mvAligned.alignedLrc
                                                badge = mvAligned.strategyLabel
                                                theaterMvAligned = true
                                                theaterAutoOffsetMs = 0L
                                            }
                                        }
                                        theaterLyricsLrc = finalLrc
                                        theaterLyricsSource = badge
                                    }
                                    theaterLyricsLoading = false
                                }
                            },
                            containerColor = Color(0xFFCCFF00)
                        ) {
                            Text("RETRY LYRICS FETCH", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OrngPillBadge(
                        text = if (parsedTheaterLyrics.isSynced) "LIVE VIDEO-SYNCED · ${theaterLyricsSource.ifBlank { "SYNC" }}" else "FULL LYRICS",
                        bgColor = Color(0xFFFFD84D),
                        contentColor = Color(0xFF111111),
                        useMono = true
                    )
                    Text(
                        text = formatDurationMs(theaterVideoPosMs),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = tokens.palette.inkMuted
                    )
                }
                LazyColumn(
                    state = theaterLyricsListState,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(parsedTheaterLyrics.lines) { idx, line ->
                        val isCurrent = idx == activeTheaterLyricIdx
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = if (isCurrent) 3.dp else 0.dp, bottom = if (isCurrent) 3.dp else 0.dp)
                        ) {
                            if (isCurrent) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .offset(x = 3.dp, y = 3.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFF111111))
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isCurrent) Color(0xFFCCFF00) else tokens.palette.surface)
                                    .border(
                                        width = if (isCurrent) 2.4.dp else 1.5.dp,
                                        color = if (isCurrent) Color(0xFF111111) else tokens.palette.borderColor.copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .padding(horizontal = 14.dp, vertical = if (isCurrent) 14.dp else 10.dp)
                            ) {
                                Text(
                                    text = line.text,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = if (isCurrent) FontWeight.Black else FontWeight.SemiBold,
                                        fontSize = if (isCurrent) 20.sp else 16.sp
                                    ),
                                    color = if (isCurrent) Color(0xFF111111) else tokens.palette.ink.copy(alpha = 0.72f)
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

/**
 * Interactive Native Live Radio Console with animated digital frequency dial,
 * live ICY Now-Airing metadata banner, real latency ping indicator, station search & random tune.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun NativeLiveRadioConsole(
    session: NativeStreamSessionState,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    onTuneStation: (OnlineRadioStation) -> Unit,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val theaterHostActivity = androidx.compose.ui.platform.LocalContext.current as? Activity
    val scope = rememberCoroutineScope()
    var selectedGenreTag by remember { mutableStateOf("all") }
    var stationFilter by remember { mutableStateOf("") }
    var stations by remember { mutableStateOf<List<OnlineRadioStation>>(emptyList()) }
    var loadingStations by remember { mutableStateOf(true) }

    fun loadStations(tag: String) {
        scope.launch {
            loadingStations = true
            stations = BounzeOnlineService.fetchLiveRadioStations(tag = tag)
            loadingStations = false
        }
    }

    LaunchedEffect(selectedGenreTag) {
        loadStations(selectedGenreTag)
    }

    val visibleStations = remember(stations, stationFilter) {
        val q = stationFilter.trim().lowercase(Locale.US)
        if (q.isEmpty()) stations
        else stations.filter {
            it.name.lowercase(Locale.US).contains(q) ||
                it.genre.lowercase(Locale.US).contains(q) ||
                it.country.lowercase(Locale.US).contains(q)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().brutalElasticOverscroll(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            val activeStation = session.activeRadioStation
            val icy = session.radioNowPlaying
            val health = session.streamHealth

            Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 4.dp, y = 4.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(tokens.palette.ink)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF12141E))
                        .border(2.6.dp, tokens.palette.ink, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OrngPillBadge(
                                text = if (activeStation != null && isPlaying) "ON AIR" else "LIVE RADIO",
                                bgColor = if (activeStation != null && isPlaying) Color(0xFFFF3B5C) else Color(0xFFCCFF00),
                                contentColor = if (activeStation != null && isPlaying) Color.White else Color(0xFF111111),
                                useMono = true
                            )
                            if (health != null && health.isReachable) {
                                OrngPillBadge(
                                    text = "${health.latencyMs}MS · ${health.icyBitrateKbps.takeIf { it > 0 } ?: activeStation?.bitrateKbps ?: 128}K",
                                    bgColor = Color(0xFF7CD4FF),
                                    contentColor = Color(0xFF111111),
                                    useMono = true
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFFF9DE2))
                                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                    .bouncyClick { visibleStations.randomOrNull()?.let(onTuneStation) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = "Random Station", tint = Color(0xFF111111), modifier = Modifier.size(19.dp))
                            }
                            if (activeStation != null) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFFCCFF00))
                                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                        .bouncyClick { onTogglePlayPause() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = "Play/Pause Radio",
                                        tint = Color(0xFF111111),
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = activeStation?.name ?: "SELECT A GLOBAL STATION",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = icy?.let { "NOW AIRING: ${it.artist} — ${it.title}" }
                            ?: activeStation?.let { "${it.genre.uppercase()} · ${it.country} · ${it.bitrateKbps} kbps" }
                            ?: "Global FM stations + live ICY track detection",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color(0xFFCCFF00),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .basicMarquee(iterations = Int.MAX_VALUE, spacing = MarqueeSpacing(28.dp))
                    )

                    AnimatedRadioFrequencyDial(
                        isPlaying = isPlaying && activeStation != null,
                        energy = telemetry.rms,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.palette.surface)
                    .border(2.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(18.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (stationFilter.isEmpty()) {
                        Text(
                            text = "Filter ${stations.size} stations by name, genre, or country...",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.palette.inkMuted
                        )
                    }
                    BasicTextField(
                        value = stationFilter,
                        onValueChange = { stationFilter = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall.copy(color = tokens.palette.ink, fontWeight = FontWeight.Bold),
                        cursorBrush = SolidColor(tokens.palette.accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (stationFilter.isNotEmpty()) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Clear",
                        tint = tokens.palette.ink,
                        modifier = Modifier.size(16.dp).clickable { stationFilter = "" }
                    )
                }
            }
        }

        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BounzeOnlineService.radioGenrePacks.forEach { pack ->
                    val selected = selectedGenreTag == pack.tag
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) Color(pack.accentHex) else tokens.palette.surface)
                            .border(
                                width = if (selected) 2.2.dp else 1.6.dp,
                                color = if (selected) Color(0xFF111111) else tokens.palette.borderColor,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .bouncyClick { selectedGenreTag = pack.tag }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = pack.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = if (selected) Color(0xFF111111) else tokens.palette.ink
                        )
                    }
                }
            }
        }

        if (loadingStations) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BounzeMascotLoader(
                        label = "TUNING LIVE STATIONS…",
                        subLabel = "Scanning global streams",
                        compact = true
                    )
                }
            }
        } else if (visibleStations.isEmpty()) {
            item {
                OrngCard(containerColor = tokens.palette.surface) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("No stations match your filter.", style = MaterialTheme.typography.bodySmall, color = tokens.palette.inkMuted)
                        BrutalMechanicalButton(
                            onClick = { stationFilter = ""; loadStations(selectedGenreTag) },
                            containerColor = Color(0xFFCCFF00),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Retry", tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        } else {
            items((visibleStations).distinctBy { it.id }, key = { it.id }) { station ->
                val isCurrent = session.activeRadioStation?.streamUrl == station.streamUrl
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isCurrent) Color(0xFFCCFF00) else tokens.palette.surface)
                        .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
                        .bouncyClick { onTuneStation(station) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isCurrent) Color(0xFF111111) else Color(0xFF7CD4FF))
                            .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Radio,
                            contentDescription = null,
                            tint = if (isCurrent) Color(0xFFCCFF00) else Color(0xFF111111),
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = station.name,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = if (isCurrent) Color(0xFF111111) else tokens.palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${station.genre.uppercase()} · ${station.country} · ${station.bitrateKbps} KBPS",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                            color = if (isCurrent) Color(0xFF282433) else tokens.palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Icon(
                        if (isCurrent && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Tune",
                        tint = if (isCurrent) Color(0xFF111111) else tokens.palette.ink,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun NativeFloatingMiniStreamBar(
    title: String,
    subtitle: String,
    coverUrl: String?,
    isPlaying: Boolean,
    isVideoMode: Boolean,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    Box(modifier = modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 4.dp, y = 4.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF111111))
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF141620))
                .border(2.4.dp, Color(0xFFCCFF00), RoundedCornerShape(16.dp))
                .bouncyClick { onExpand() }
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF1F2230))
                    .border(1.8.dp, Color(0xFFCCFF00), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (!coverUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = coverUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        if (isVideoMode) Icons.Rounded.OndemandVideo else Icons.Rounded.Headphones,
                        contentDescription = null,
                        tint = Color(0xFFCCFF00),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                    color = Color(0xFFCCFF00),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0xFFCCFF00))
                    .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                    .bouncyClick { onTogglePlayPause() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = "Play/Pause",
                    tint = Color(0xFF111111),
                    modifier = Modifier.size(20.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0xFF7CD4FF))
                    .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                    .bouncyClick { onNext() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.SkipNext,
                    contentDescription = "Next Stream",
                    tint = Color(0xFF111111),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun LiveNeoBrutalSpectrumBar(
    telemetry: AudioTelemetry,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "spectrumPhase")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1_250, easing = LinearEasing)),
        label = "phase"
    )

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0E1018))
            .border(1.8.dp, Color(0xFF282C3D), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
        val bars = 32
        val gap = 2.4.dp.toPx()
        val barWidth = ((size.width - gap * (bars - 1)) / bars).coerceAtLeast(2f)
        val bassBoost = telemetry.bass.coerceIn(0f, 1f)
        val midBoost = telemetry.mid.coerceIn(0f, 1f)
        val trebleBoost = telemetry.treble.coerceIn(0f, 1f)

        for (i in 0 until bars) {
            val norm = i.toFloat() / bars.toFloat()
            val bandEnergy = when {
                norm < 0.33f -> bassBoost
                norm < 0.66f -> midBoost
                else -> trebleBoost
            }
            val wave = if (active) {
                ((sin(phase + i * 0.48f) + 1f) * 0.5f) * (0.32f + bandEnergy * 0.68f)
            } else {
                0.14f
            }
            val barH = (size.height * wave.coerceIn(0.12f, 0.94f))
            val x = i * (barWidth + gap)
            val color = when {
                i % 3 == 0 -> Color(0xFFCCFF00)
                i % 3 == 1 -> Color(0xFF7CD4FF)
                else -> Color(0xFFFF9DE2)
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(x, size.height - barH),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
            if (active && wave > 0.35f) {
                val capY = (size.height - barH - 3.dp.toPx()).coerceAtLeast(0f)
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(x, capY),
                    size = Size(barWidth, 1.8.dp.toPx()),
                    cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                )
            }
        }
    }
}

@Composable
private fun AnimatedRadioFrequencyDial(
    isPlaying: Boolean,
    energy: Float,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "radioDial")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2_800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "dialDrift"
    )

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0A0B10))
            .border(1.8.dp, Color(0xFFCCFF00), RoundedCornerShape(10.dp))
    ) {
        val ticks = 40
        val step = size.width / ticks
        for (i in 1 until ticks) {
            val major = i % 5 == 0
            val tickH = if (major) size.height * 0.52f else size.height * 0.28f
            val x = i * step
            drawLine(
                color = if (major) Color(0xFFCBD5E1) else Color(0xFF475569),
                start = Offset(x, size.height),
                end = Offset(x, size.height - tickH),
                strokeWidth = if (major) 2.dp.toPx() else 1.2.dp.toPx(),
                cap = StrokeCap.Round
            )
            if (major) {
                drawLine(
                    color = Color(0x33CCFF00),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height * 0.16f),
                    strokeWidth = 1.4.dp.toPx()
                )
            }
        }

        val needleNorm = if (isPlaying) {
            (0.25f + drift * 0.5f + abs(energy) * 0.12f).coerceIn(0.08f, 0.92f)
        } else {
            0.5f
        }
        val needleX = size.width * needleNorm
        drawLine(
            color = Color(0x44FF3B5C),
            start = Offset(needleX, 0f),
            end = Offset(needleX, size.height),
            strokeWidth = 10.dp.toPx()
        )
        drawLine(
            color = Color(0xFFFF3B5C),
            start = Offset(needleX, 0f),
            end = Offset(needleX, size.height),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Color(0xFFCCFF00),
            radius = 5.dp.toPx(),
            center = Offset(needleX, size.height * 0.22f)
        )
    }
}

@Composable
private fun TheaterReactionButton(
    icon: ImageVector,
    tint: Color,
    bgColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(bgColor)
            .border(2.dp, Color(0xFF111111), CircleShape)
            .bouncyClick { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun AnimatedReactionParticle(
    burst: StreamReactionBurst,
    modifier: Modifier = Modifier
) {
    var started by remember(burst.id) { mutableStateOf(false) }
    LaunchedEffect(burst.id) { started = true }

    val yShift by animateFloatAsState(
        targetValue = if (started) -235f else 0f,
        animationSpec = tween(1_800, easing = FastOutSlowInEasing),
        label = "burstY"
    )
    val xShift by animateFloatAsState(
        targetValue = if (started) burst.swayPx else 0f,
        animationSpec = tween(1_800, easing = FastOutSlowInEasing),
        label = "burstX"
    )
    val scale by animateFloatAsState(
        targetValue = if (started) 1.08f else 0.45f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "burstScale"
    )
    val rotation by animateFloatAsState(
        targetValue = if (started) burst.targetRotationDeg else 0f,
        animationSpec = tween(1_800, easing = FastOutSlowInEasing),
        label = "burstRot"
    )
    val alpha by animateFloatAsState(
        targetValue = if (started) 0f else 1f,
        animationSpec = tween(1_800, easing = LinearEasing),
        label = "burstAlpha"
    )

    Box(
        modifier = modifier
            .padding(end = (18 + burst.horizontalBias * 88).dp, bottom = 36.dp)
            .offset { IntOffset(xShift.roundToInt(), yShift.roundToInt()) }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationZ = rotation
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
            tint = burst.iconTint,
            modifier = Modifier.size(18.dp)
        )
    }
}


object VideoSessionPositionKeeper {
    private val positions = java.util.concurrent.ConcurrentHashMap<String, Long>()
    fun save(videoId: String, posMs: Long) {
        if (videoId.isNotBlank() && posMs > 500L) positions[videoId] = posMs
    }
    fun restore(videoId: String): Long = positions[videoId] ?: 0L
}
