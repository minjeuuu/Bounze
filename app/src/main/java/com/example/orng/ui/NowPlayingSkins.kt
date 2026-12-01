package com.example.orng.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.audio.AudioTelemetry
import com.example.orng.data.NowPlayingSkin
import com.example.orng.data.TrackEntity
import com.example.ui.theme.AlbumArtPastelExtractor
import com.example.ui.theme.LocalOrngTokens
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun NowPlayingSkinDeck(
    skin: NowPlayingSkin,
    track: TrackEntity?,
    queue: List<TrackEntity>,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    playbackSpeed: Float,
    volume: Float,
    telemetry: AudioTelemetry,
    pomodoroText: String,
    reducedMotion: Boolean,
    activeLyricLine: String,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSelectTrack: (TrackEntity) -> Unit,
    onSwipeDownToLibrary: () -> Unit = {},
    companionBuddyId: String = "mochi_cat",
    moodState: com.example.orng.companion.CompanionMoodState? = null
) {
    var swipeAccumX by remember { mutableFloatStateOf(0f) }
    var swipeAccumY by remember { mutableFloatStateOf(0f) }
    val swipeModifier = if (skin == NowPlayingSkin.IPOD_CLASSIC) {
        Modifier.fillMaxSize()
    } else {
        Modifier
            .fillMaxSize()
            .pointerInput(skin) {
                detectHorizontalDragGestures(
                    onDragStart = { swipeAccumX = 0f },
                    onHorizontalDrag = { _, dragAmount -> swipeAccumX += dragAmount },
                    onDragEnd = {
                        if (swipeAccumX < -90f) onNext()
                        else if (swipeAccumX > 90f) onPrev()
                        swipeAccumX = 0f
                    }
                )
            }
            .pointerInput(skin) {
                detectVerticalDragGestures(
                    onDragStart = { swipeAccumY = 0f },
                    onVerticalDrag = { _, dragAmount -> swipeAccumY += dragAmount },
                    onDragEnd = {
                        if (swipeAccumY > 110f) onSwipeDownToLibrary()
                        swipeAccumY = 0f
                    }
                )
            }
    }
    Box(modifier = swipeModifier, contentAlignment = Alignment.Center) {
        when (skin) {
            NowPlayingSkin.SOFT_M3,
            NowPlayingSkin.POWERAMP_PRO,
            NowPlayingSkin.HYBRID_POWER_APPLE,
            NowPlayingSkin.APPLE_GLASS -> BrutalFramedCoverSkin(
                track = track,
                isPlaying = isPlaying,
                telemetry = telemetry,
                reducedMotion = reducedMotion,
                onTogglePlay = onTogglePlay
            )
            NowPlayingSkin.STATIONERY -> StationeryCardSkin(
                track = track,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                pomodoroText = pomodoroText,
                activeLyric = activeLyricLine,
                onTogglePlay = onTogglePlay,
                onNext = onNext,
                onPrev = onPrev,
                onSeekMs = onSeekMs
            )
            NowPlayingSkin.NEOBRUTAL_CREAM -> NeobrutalCreamSkin(
                track = track,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                onTogglePlay = onTogglePlay,
                onNext = onNext,
                onPrev = onPrev,
                onSeekMs = onSeekMs
            )
            NowPlayingSkin.COVERFLOW_VINYL -> CoverflowVinylSkin(
                track = track,
                queue = queue,
                isPlaying = isPlaying,
                onTogglePlay = onTogglePlay,
                onNext = onNext,
                onPrev = onPrev,
                onSelectTrack = onSelectTrack
            )
            NowPlayingSkin.IPOD_CLASSIC -> IpodClassicSkin(
                track = track,
                queue = queue,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                volume = volume,
                onTogglePlay = onTogglePlay,
                onNext = onNext,
                onPrev = onPrev,
                onSeekMs = onSeekMs,
                onVolumeChange = onVolumeChange,
                onSelectTrack = onSelectTrack
            )
            NowPlayingSkin.VINYL_TURNTABLE -> VinylTurntableSkin(
                track = track,
                isPlaying = isPlaying,
                playbackSpeed = playbackSpeed,
                positionMs = positionMs,
                durationMs = durationMs,
                telemetry = telemetry,
                reducedMotion = reducedMotion,
                onTogglePlay = onTogglePlay,
                onSpeedChange = onSpeedChange
            )
            NowPlayingSkin.CASSETTE_DECK -> CassetteDeckSkin(
                track = track,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                telemetry = telemetry,
                reducedMotion = reducedMotion,
                onTogglePlay = onTogglePlay,
                onSeekMs = onSeekMs,
                onRewind = { onSeekMs((positionMs - 10_000L).coerceAtLeast(0L)) },
                onFastForward = { onSeekMs((positionMs + 10_000L).coerceAtMost(durationMs)) }
            )
            NowPlayingSkin.CD_DISCMAN -> CdDiscmanSkin(
                track = track,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                telemetry = telemetry,
                reducedMotion = reducedMotion,
                onTogglePlay = onTogglePlay
            )
            NowPlayingSkin.MINIDISC -> MiniDiscSkin(
                track = track,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                telemetry = telemetry,
                onTogglePlay = onTogglePlay,
                onSeekMs = onSeekMs,
                onNext = onNext,
                onPrev = onPrev
            )
            NowPlayingSkin.BOOK_SPREAD -> BookSpreadSkin(
                track = track,
                queue = queue,
                activeLyricLine = activeLyricLine,
                onSelectTrack = onSelectTrack
            )
            NowPlayingSkin.EDITORIAL -> EditorialGallerySkin(
                track = track,
                isPlaying = isPlaying,
                telemetry = telemetry,
                activeLyric = activeLyricLine,
                onTogglePlay = onTogglePlay
            )
        }
    }
}

@Composable
private fun BrutalFramedCoverSkin(
    track: TrackEntity?,
    isPlaying: Boolean,
    telemetry: AudioTelemetry,
    reducedMotion: Boolean,
    onTogglePlay: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        OrngCard(
            containerColor = tokens.palette.surface,
            modifier = Modifier
                .fillMaxWidth()
                .bouncyClick { onTogglePlay() }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (isPlaying) Color(0xFFCCFF00) else Color(0xFFFF6B57))
                                .border(1.4.dp, Color(0xFF111111), CircleShape)
                        )
                        Text(
                            text = if (isPlaying) "LIVE · HI-RES" else "STANDBY",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp
                            ),
                            color = tokens.palette.ink,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    OrngPillBadge(
                        text = "${track?.codec ?: "HI-RES"} · ${track?.bpm ?: 120} BPM",
                        bgColor = Color(0xFFFFD84D),
                        contentColor = Color(0xFF111111),
                        useMono = true
                    )
                }

                BoxWithConstraints(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val artSize = minOf(maxWidth - 8.dp, 232.dp)
                    Box(
                        modifier = Modifier
                            .size(artSize)
                            .padding(end = 5.dp, bottom = 5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = 5.dp, y = 5.dp)
                                .background(tokens.palette.ink, RoundedCornerShape(14.dp))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(14.dp))
                                .border(2.6.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
                        ) {
                            GenerativeAlbumCover(
                                track = track,
                                size = artSize,
                                cornerRadius = 14.dp,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(16.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF141418))
                        .border(1.6.dp, tokens.palette.ink, RoundedCornerShape(6.dp))
                ) {
                    val bars = 18
                    val bw = size.width / bars
                    val colors = listOf(Color(0xFFCCFF00), Color(0xFFFFD84D), Color(0xFFFF9DE2), Color(0xFF7CD4FF))
                    for (i in 0 until bars) {
                        val level = if (isPlaying) {
                            val band = when (i % 3) {
                                0 -> telemetry.bassEnergy
                                1 -> telemetry.midEnergy
                                else -> telemetry.trebleEnergy
                            }
                            (0.2f + band * 0.8f).coerceIn(0.15f, 1f)
                        } else 0.14f
                        val h = size.height * level
                        drawRect(colors[i % colors.size], Offset(i * bw + 2f, size.height - h), Size(bw - 4f, h))
                    }
                }
            }
        }
    }
}

@Composable
private fun StationeryCardSkin(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    pomodoroText: String,
    activeLyric: String,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeekMs: (Long) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val headerLilac = Color(0xFFCBAEE9)
    val creamBody = Color(0xFFFAF9EC)
    val deepPlum = Color(0xFF2B133D)
    val bubblePink = Color(0xFFEC72B6)

    Box(modifier = Modifier.fillMaxWidth().padding(end = 6.dp, bottom = 6.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 6.dp, y = 6.dp)
                .background(deepPlum, RoundedCornerShape(14.dp))
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(creamBody)
                .border(2.6.dp, deepPlum, RoundedCornerShape(14.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerLilac)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                    repeat(3) {
                        Box(Modifier.width(3.dp).height(14.dp).background(deepPlum))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${track?.codec ?: "HI-RES"} · $pomodoroText",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp
                        ),
                        color = deepPlum,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(10.dp).height(2.4.dp).background(deepPlum))
                    Box(Modifier.size(11.dp).border(2.dp, deepPlum))
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = deepPlum,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            Box(Modifier.fillMaxWidth().height(2.6.dp).background(deepPlum))

            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(2.2.dp, deepPlum, RoundedCornerShape(10.dp))
                    ) {
                        GenerativeAlbumCover(track = track, size = 76.dp, cornerRadius = 10.dp)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = track?.title ?: "Y2K Desktop Deck",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = deepPlum,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track?.artist ?: "BOUNZE! Audio",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = deepPlum.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BrutalMechanicalButton(
                        onClick = onPrev,
                        containerColor = headerLilac,
                        borderColor = deepPlum,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(RetroMuseIcons.SkipPrevTwin, contentDescription = "Previous", tint = deepPlum, modifier = Modifier.size(22.dp))
                    }
                    BrutalMechanicalButton(
                        onClick = onTogglePlay,
                        containerColor = bubblePink,
                        borderColor = deepPlum,
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) RetroMuseIcons.PauseSolid else RetroMuseIcons.PlaySolid,
                            contentDescription = "Play Pause",
                            tint = Color(0xFF111111),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    BrutalMechanicalButton(
                        onClick = onNext,
                        containerColor = headerLilac,
                        borderColor = deepPlum,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(RetroMuseIcons.SkipNextTwin, contentDescription = "Next", tint = deepPlum, modifier = Modifier.size(22.dp))
                    }
                }

                BrutalElasticScrubber(
                    positionMs = positionMs,
                    durationMs = durationMs,
                    onScrubbingChanged = {},
                    onSeekMs = onSeekMs
                )

                if (activeLyric.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(headerLilac.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .border(2.dp, deepPlum, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = activeLyric,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                            color = deepPlum,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NeobrutalCreamSkin(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeekMs: (Long) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val cream = if (tokens.palette.isDark) tokens.palette.surface else Color(0xFFF8F4E3)
    val lilacFrame = Color(0xFFCBB6FF)
    val ink = if (tokens.palette.isDark) tokens.palette.ink else Color(0xFF141218)
    val hardOutline = Color(0xFF111111)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(lilacFrame)
            .border(2.6.dp, hardOutline, RoundedCornerShape(22.dp))
            .padding(12.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth().padding(end = 5.dp, bottom = 5.dp)) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 5.dp, y = 5.dp)
                    .background(hardOutline, RoundedCornerShape(18.dp))
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(cream)
                    .border(2.4.dp, hardOutline, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(2.2.dp, hardOutline, RoundedCornerShape(12.dp))
                    ) {
                        GenerativeAlbumCover(track = track, size = 76.dp, cornerRadius = 12.dp)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = track?.title ?: "Cream Pill Deck",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track?.artist ?: "BOUNZE! Audio",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = ink.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BrutalMechanicalButton(
                        onClick = onPrev,
                        containerColor = Color(0xFFFFD84D),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(RetroMuseIcons.SkipPrevTwin, contentDescription = "Previous", tint = Color(0xFF111111), modifier = Modifier.size(22.dp))
                    }
                    BrutalMechanicalButton(
                        onClick = onTogglePlay,
                        containerColor = Color(0xFFCCFF00),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) RetroMuseIcons.PauseSolid else RetroMuseIcons.PlaySolid,
                            contentDescription = "Play Pause",
                            tint = Color(0xFF111111),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    BrutalMechanicalButton(
                        onClick = onNext,
                        containerColor = Color(0xFFFF9DE2),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(RetroMuseIcons.SkipNextTwin, contentDescription = "Next", tint = Color(0xFF111111), modifier = Modifier.size(22.dp))
                    }
                }

                BrutalElasticScrubber(
                    positionMs = positionMs,
                    durationMs = durationMs,
                    onScrubbingChanged = {},
                    onSeekMs = onSeekMs
                )
            }
        }
    }
}

@Composable
private fun CoverflowVinylSkin(
    track: TrackEntity?,
    queue: List<TrackEntity>,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSelectTrack: (TrackEntity) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val safeQueue = remember(queue, track) { queue.ifEmpty { listOfNotNull(track) } }
    val currentIdx = remember(safeQueue, track?.id) {
        safeQueue.indexOfFirst { it.id == track?.id }.coerceAtLeast(0)
    }

    OrngCard(containerColor = tokens.palette.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OrngPillBadge(
                    text = "COVERFLOW RACK",
                    bgColor = Color(0xFFFFD84D),
                    contentColor = Color(0xFF111111),
                    useMono = true
                )
                OrngPillBadge(
                    text = "${currentIdx + 1} / ${safeQueue.size.coerceAtLeast(1)}",
                    bgColor = Color(0xFFCCFF00),
                    contentColor = Color(0xFF111111),
                    useMono = true
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(178.dp),
                contentAlignment = Alignment.Center
            ) {
                val offsets = listOf(-2, -1, 1, 2, 0)
                offsets.forEach { rel ->
                    val idx = currentIdx + rel
                    val item = safeQueue.getOrNull(idx)
                    if (item != null) {
                        val isCenter = rel == 0
                        val targetScale = if (isCenter) 1.0f else if (abs(rel) == 1) 0.78f else 0.62f
                        val scale by animateFloatAsState(
                            targetValue = targetScale,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy),
                            label = "sleeve_scale_$rel"
                        )
                        val rotY by animateFloatAsState(
                            targetValue = -rel * 28f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "sleeve_rot_$rel"
                        )
                        val tx by animateFloatAsState(
                            targetValue = rel * 72f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "sleeve_tx_$rel"
                        )
                        Box(
                            modifier = Modifier
                                .graphicsLayer {
                                    translationX = tx.dp.toPx()
                                    rotationY = rotY
                                    scaleX = scale
                                    scaleY = scale
                                    cameraDistance = 12f * density
                                }
                                .padding(end = if (isCenter) 5.dp else 0.dp, bottom = if (isCenter) 5.dp else 0.dp)
                                .bouncyClick {
                                    if (isCenter) onTogglePlay() else onSelectTrack(item)
                                }
                        ) {
                            if (isCenter) {
                                Box(
                                    modifier = Modifier
                                        .size(152.dp)
                                        .offset(x = 5.dp, y = 5.dp)
                                        .background(Color(0xFF111111), RoundedCornerShape(14.dp))
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(152.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(if (isCenter) 2.6.dp else 2.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
                            ) {
                                GenerativeAlbumCover(track = item, size = 152.dp, cornerRadius = 14.dp)
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrutalMechanicalButton(
                    onClick = onPrev,
                    containerColor = tokens.palette.surface2,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = tokens.palette.ink)
                }
                BrutalMechanicalButton(
                    onClick = onTogglePlay,
                    containerColor = Color(0xFFCCFF00),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp)
                ) {
                    Icon(
                        if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play Pause",
                        tint = Color(0xFF111111)
                    )
                }
                BrutalMechanicalButton(
                    onClick = onNext,
                    containerColor = tokens.palette.surface2,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = tokens.palette.ink)
                }
            }
        }
    }
}

/**
 * 6th/7th-Gen iPod Classic with tactile Click Wheel + direct LCD progress scrubbing.
 */
@Composable
private fun IpodClassicSkin(
    track: TrackEntity?,
    queue: List<TrackEntity>,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    volume: Float,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSelectTrack: (TrackEntity) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    var menuMode by remember { mutableStateOf("NOW_PLAYING") }
    var wheelIndex by remember { mutableIntStateOf(0) }
    var lastAngle by remember { mutableFloatStateOf(0f) }
    var tickAccum by remember { mutableFloatStateOf(0f) }

    val safeDur = durationMs.coerceAtLeast(1L)
    val progressFrac = (positionMs.toFloat() / safeDur).coerceIn(0f, 1f)
    val trackIdx = (queue.indexOfFirst { it.id == track?.id }.coerceAtLeast(0) + 1)
    val isDarkShell = tokens.palette.isDark
    val chassisTop = if (isDarkShell) Color(0xFF343844) else Color(0xFFF0F2F6)
    val chassisMid = if (isDarkShell) Color(0xFF23262F) else Color(0xFFE0E4EC)
    val chassisBottom = if (isDarkShell) Color(0xFF161820) else Color(0xFFCCD2DC)
    val wheelBg = if (isDarkShell) Color(0xFF14161C) else Color(0xFFFAFAFC)
    val wheelRing = if (isDarkShell) Color(0xFF3E424E) else Color(0xFFC2C7D1)
    val wheelInk = if (isDarkShell) Color(0xFFDCE0EA) else Color(0xFF707786)
    val centerBtnBg = if (isDarkShell) Color(0xFF2C303B) else Color(0xFFE2E6EE)
    val bezelInk = Color(0xFF111111)

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().padding(vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        val podHeight = (maxHeight - 6.dp).coerceIn(320.dp, 500.dp)
        val podWidth = minOf(maxWidth - 10.dp, (podHeight * 0.62f).coerceIn(228.dp, 316.dp))
        val screenHeight = (podHeight * 0.43f).coerceIn(132.dp, 206.dp)
        val wheelDiameter = minOf(podWidth * 0.74f, (podHeight - screenHeight - 36.dp).coerceAtLeast(132.dp))
        val centerDiameter = wheelDiameter * 0.34f
        val artSide = (screenHeight * 0.54f).coerceIn(60.dp, 98.dp)

        Box(
            modifier = Modifier
                .width(podWidth)
                .height(podHeight)
                .padding(end = 6.dp, bottom = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 6.dp, y = 6.dp)
                    .background(bezelInk, RoundedCornerShape(30.dp))
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(30.dp))
                    .background(Brush.verticalGradient(listOf(chassisTop, chassisMid, chassisBottom)))
                    .border(2.8.dp, bezelInk, RoundedCornerShape(30.dp))
                    .padding(horizontal = 15.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(screenHeight)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0E1014))
                        .border(2.6.dp, bezelInk, RoundedCornerShape(10.dp))
                        .padding(3.5.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(7.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE7EFF8)))),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFFF7F9FC), Color(0xFFDDE4EE), Color(0xFFC9D2DF))
                                    )
                                )
                                .padding(horizontal = 8.dp, vertical = 3.5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when (menuMode) {
                                    "COVER_FLOW" -> "Cover Flow"
                                    "QUEUE_LIST" -> "Up Next (${queue.size})"
                                    "VOLUME" -> "Volume"
                                    else -> "Now Playing"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.sp
                                ),
                                color = Color(0xFF1A1D24),
                                maxLines = 1
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                    contentDescription = null,
                                    tint = Color(0xFF1D6CE0),
                                    modifier = Modifier.size(12.dp)
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .width(18.dp)
                                            .height(9.dp)
                                            .border(1.2.dp, Color(0xFF3A4150), RoundedCornerShape(1.5.dp))
                                            .padding(1.2.dp)
                                    ) {
                                        Box(
                                            Modifier
                                                .fillMaxWidth(0.84f)
                                                .fillMaxHeight()
                                                .background(Brush.verticalGradient(listOf(Color(0xFF6FE87A), Color(0xFF28B446))))
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .width(2.dp)
                                            .height(4.dp)
                                            .background(Color(0xFF3A4150))
                                    )
                                }
                            }
                        }
                        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFA6B0C0)))

                        val safeList = queue.ifEmpty { listOfNotNull(track) }
                        val selIdx = wheelIndex.coerceIn(0, (safeList.size - 1).coerceAtLeast(0))

                        when (menuMode) {
                            "COVER_FLOW" -> {
                                val centerTrack = safeList.getOrNull(selIdx)
                                Column(
                                    modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        safeList.getOrNull(selIdx - 1)?.let { leftT ->
                                            Box(modifier = Modifier.graphicsLayer { rotationY = 38f; scaleX = 0.76f; scaleY = 0.76f }) {
                                                GenerativeAlbumCover(leftT, size = artSide * 0.8f, cornerRadius = 4.dp)
                                            }
                                        }
                                        centerTrack?.let {
                                            Box(
                                                modifier = Modifier
                                                    .padding(horizontal = 4.dp)
                                                    .border(1.5.dp, Color(0xFF1A1D24), RoundedCornerShape(4.dp))
                                            ) {
                                                GenerativeAlbumCover(it, size = artSide, cornerRadius = 4.dp)
                                            }
                                        }
                                        safeList.getOrNull(selIdx + 1)?.let { rightT ->
                                            Box(modifier = Modifier.graphicsLayer { rotationY = -38f; scaleX = 0.76f; scaleY = 0.76f }) {
                                                GenerativeAlbumCover(rightT, size = artSide * 0.8f, cornerRadius = 4.dp)
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = centerTrack?.title ?: "No Track",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 10.sp),
                                        color = Color(0xFF14171F),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            "QUEUE_LIST" -> {
                                val windowStart = (selIdx - 1).coerceAtLeast(0)
                                val visibleSlice = safeList.drop(windowStart).take(4)
                                Column(
                                    modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 3.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    visibleSlice.forEachIndexed { localIdx, item ->
                                        val globalIdx = windowStart + localIdx
                                        val highlighted = globalIdx == selIdx
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    if (highlighted) Brush.horizontalGradient(listOf(Color(0xFF287AF6), Color(0xFF145DD1)))
                                                    else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                                )
                                                .clickable {
                                                    onSelectTrack(item)
                                                    menuMode = "NOW_PLAYING"
                                                }
                                                .padding(horizontal = 8.dp, vertical = 3.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${globalIdx + 1}. ${item.title}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (highlighted) FontWeight.Black else FontWeight.SemiBold,
                                                    fontSize = 10.sp
                                                ),
                                                color = if (highlighted) Color.White else Color(0xFF1A1D24),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = formatDurationMs(item.durationMs),
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 8.5.sp),
                                                color = if (highlighted) Color.White.copy(alpha = 0.9f) else Color(0xFF5D667A)
                                            )
                                        }
                                    }
                                }
                            }

                            "VOLUME" -> {
                                Column(
                                    modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        "Volume ${(volume * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                        color = Color(0xFF14171F)
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(12.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xFFD5DCE8))
                                            .border(1.2.dp, Color(0xFF8C97AB), RoundedCornerShape(6.dp))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(volume.coerceIn(0f, 1f))
                                                .fillMaxHeight()
                                                .background(Brush.horizontalGradient(listOf(Color(0xFF1D74F5), Color(0xFF56C2FF))))
                                        )
                                    }
                                }
                            }

                            else -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Box(
                                            modifier = Modifier
                                                .size(artSide)
                                                .graphicsLayer { rotationY = 12f; cameraDistance = 12f * density }
                                                .clip(RoundedCornerShape(4.dp))
                                                .border(1.2.dp, Color(0xFF8D97A8), RoundedCornerShape(4.dp))
                                        ) {
                                            GenerativeAlbumCover(track, size = artSide, cornerRadius = 4.dp)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .width(artSide * 0.9f)
                                                .height(4.dp)
                                                .background(
                                                    Brush.verticalGradient(listOf(Color(0x33111111), Color.Transparent))
                                                )
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = track?.title ?: "No Track Loaded",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black, fontSize = 12.5.sp),
                                            color = Color(0xFF11141A),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = track?.artist ?: "BOUNZE! Pod",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                            color = Color(0xFF475063),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = track?.album ?: "$trackIdx of ${queue.size.coerceAtLeast(1)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = Color(0xFF6B758A),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        // Scrubbable Classic Blue Glossy iPod Bar
                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 9.dp, vertical = 4.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Brush.verticalGradient(listOf(Color(0xFFC8D0DE), Color(0xFFE3E8F0))))
                                    .border(1.dp, Color(0xFF9EA9BC), RoundedCornerShape(5.dp))
                                    .pointerInput(safeDur) {
                                        detectTapGestures { pos ->
                                            val f = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                            onSeekMs((f * safeDur).toLong())
                                        }
                                    }
                                    .pointerInput(safeDur) {
                                        detectHorizontalDragGestures { change, _ ->
                                            change.consume()
                                            val f = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                            onSeekMs((f * safeDur).toLong())
                                        }
                                    }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progressFrac)
                                        .fillMaxHeight()
                                        .background(Brush.verticalGradient(listOf(Color(0xFF66B9FF), Color(0xFF1A6FE8))))
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(formatDurationMs(positionMs), style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Bold), color = Color(0xFF2B3240))
                                Text("$trackIdx of ${queue.size.coerceAtLeast(1)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Bold), color = Color(0xFF5D667A))
                                Text("-${formatDurationMs((durationMs - positionMs).coerceAtLeast(0L))}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Bold), color = Color(0xFF2B3240))
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .size(wheelDiameter)
                        .clip(CircleShape)
                        .background(wheelBg)
                        .border(2.2.dp, wheelRing, CircleShape)
                        .padding(1.dp)
                        .border(1.6.dp, bezelInk, CircleShape)
                        .testTag("ipod_click_wheel")
                        .pointerInput(menuMode, volume, queue.size) {
                            detectDragGestures(
                                onDragStart = { off ->
                                    val cx = size.width / 2f
                                    val cy = size.height / 2f
                                    lastAngle = atan2(off.y - cy, off.x - cx)
                                    tickAccum = 0f
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val cx = size.width / 2f
                                    val cy = size.height / 2f
                                    val ang = atan2(change.position.y - cy, change.position.x - cx)
                                    var delta = ang - lastAngle
                                    if (delta > PI) delta -= (2f * PI).toFloat()
                                    if (delta < -PI) delta += (2f * PI).toFloat()
                                    lastAngle = ang
                                    tickAccum += delta

                                    if ((menuMode == "COVER_FLOW" || menuMode == "QUEUE_LIST") && queue.isNotEmpty()) {
                                        if (tickAccum > 0.26f) {
                                            wheelIndex = (wheelIndex + 1) % queue.size
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            tickAccum = 0f
                                        } else if (tickAccum < -0.26f) {
                                            wheelIndex = (wheelIndex - 1 + queue.size) % queue.size
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            tickAccum = 0f
                                        }
                                    } else {
                                        menuMode = "VOLUME"
                                        if (abs(tickAccum) > 0.16f) {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            tickAccum = 0f
                                        }
                                        onVolumeChange((volume + delta * 0.22f).coerceIn(0f, 1f))
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "MENU",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp,
                            letterSpacing = 1.sp
                        ),
                        color = wheelInk,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                menuMode = when (menuMode) {
                                    "NOW_PLAYING" -> "COVER_FLOW"
                                    "COVER_FLOW" -> "QUEUE_LIST"
                                    "QUEUE_LIST" -> "VOLUME"
                                    else -> "NOW_PLAYING"
                                }
                            }
                    )
                    IconButton(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onPrev()
                        },
                        modifier = Modifier.align(Alignment.CenterStart).padding(start = 4.dp)
                    ) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = wheelInk, modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onNext()
                        },
                        modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp)
                    ) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = wheelInk, modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onTogglePlay()
                        },
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp)
                    ) {
                        Icon(
                            if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play Pause",
                            tint = wheelInk,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(centerDiameter)
                            .clip(CircleShape)
                            .background(Brush.verticalGradient(listOf(chassisBottom, centerBtnBg, chassisTop)))
                            .border(2.dp, bezelInk, CircleShape)
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                if (menuMode == "COVER_FLOW" || menuMode == "QUEUE_LIST") {
                                    queue.getOrNull(wheelIndex)?.let { onSelectTrack(it) }
                                    menuMode = "NOW_PLAYING"
                                } else {
                                    menuMode = if (menuMode == "NOW_PLAYING") "COVER_FLOW" else "NOW_PLAYING"
                                }
                            }
                    )
                }
            }
        }
    }
}

@Composable
private fun VinylTurntableSkin(
    track: TrackEntity?,
    isPlaying: Boolean,
    playbackSpeed: Float,
    positionMs: Long,
    durationMs: Long,
    telemetry: AudioTelemetry,
    reducedMotion: Boolean,
    onTogglePlay: () -> Unit,
    onSpeedChange: (Float) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val inf = rememberInfiniteTransition(label = "vinyl_spin")
    val spin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween((3000 / playbackSpeed.coerceIn(0.5f, 2f)).toInt(), easing = LinearEasing)),
        label = "vinyl_deg"
    )
    val playFrac = (positionMs.toFloat() / durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
    val tonearmAngle by animateFloatAsState(
        targetValue = if (isPlaying) 20f + playFrac * 14f else 4f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "tonearm"
    )
    val seed = AlbumArtPastelExtractor.hexToColor(track?.artSeedColorHex ?: "#D0B8F6", tokens.palette.accent2)

    OrngCard(containerColor = tokens.palette.surface) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(
                                if (isPlaying && telemetry.beatPulse > 0.35f) Color(0xFFCCFF00)
                                else if (isPlaying) Color(0xFFFF6B57)
                                else Color(0xFF555555)
                            )
                            .border(1.4.dp, Color(0xFF111111), CircleShape)
                    )
                    Text(
                        text = "DIRECT DRIVE · SL-1200",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp
                        ),
                        color = tokens.palette.ink,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NeoBrutalOptionPill(
                        label = "33",
                        selected = playbackSpeed in 0.92f..1.08f,
                        selectedColor = Color(0xFFCCFF00),
                        onClick = { onSpeedChange(1.0f) }
                    )
                    NeoBrutalOptionPill(
                        label = "45",
                        selected = playbackSpeed > 1.25f,
                        selectedColor = Color(0xFFFFD84D),
                        onClick = { onSpeedChange(1.35f) }
                    )
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (tokens.palette.isDark) Color(0xFF181A22) else Color(0xFFEBE6D8))
                    .border(2.4.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
                    .padding(horizontal = 8.dp)
                    .bouncyClick { onTogglePlay() },
                contentAlignment = Alignment.Center
            ) {
                val discSize = minOf(maxWidth * 0.60f, maxHeight * 0.88f)
                val sleeveSize = discSize * 0.94f
                val activeSpin = if (isPlaying && !reducedMotion) spin else 0f

                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 6.dp)
                        .size(discSize),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val r = size.minDimension * 0.49f
                        val c = Offset(size.width * 0.5f, size.height * 0.5f)
                        rotate(activeSpin, pivot = c) {
                            drawCircle(Color(0xFF2B2D38), radius = r, center = c)
                            for (d in 0 until 24) {
                                val a = (d * 15f) * (PI / 180f).toFloat()
                                drawCircle(
                                    Color(0xFFCCFF00).copy(alpha = if (isPlaying) 0.85f else 0.35f),
                                    radius = 2.4f,
                                    center = Offset(c.x + cos(a) * (r * 0.97f), c.y + sin(a) * (r * 0.97f))
                                )
                            }
                            drawCircle(Color(0xFF141317), radius = r * 0.93f, center = c)
                            drawCircle(
                                brush = Brush.sweepGradient(
                                    listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.22f),
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.14f),
                                        Color.Transparent
                                    ),
                                    center = c
                                ),
                                radius = r * 0.92f,
                                center = c
                            )
                            for (g in 1..7) {
                                drawCircle(Color.White.copy(alpha = 0.12f), radius = r * (0.40f + g * 0.07f), center = c, style = Stroke(1.3f))
                            }
                            drawCircle(seed, radius = r * 0.38f, center = c)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(discSize * 0.38f)
                            .graphicsLayer { rotationZ = activeSpin }
                            .clip(CircleShape)
                            .border(2.dp, Color(0xFFFAF3EA), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        GenerativeAlbumCover(
                            track = track,
                            size = discSize * 0.38f,
                            cornerRadius = 100.dp,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFAF3EA))
                                .border(1.8.dp, Color(0xFF141317), CircleShape)
                        )
                    }
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val r = size.minDimension * 0.48f
                        val pivot = Offset(size.width * 0.94f, size.height * 0.14f)
                        drawCircle(Color(0xFF111111), radius = 16f, center = pivot)
                        drawCircle(Color(0xFFCCFF00), radius = 7f, center = pivot)
                        rotate(tonearmAngle, pivot = pivot) {
                            val counterTop = Offset(pivot.x + r * 0.04f, pivot.y - r * 0.14f)
                            val elbow = Offset(pivot.x - r * 0.10f, pivot.y + r * 0.56f)
                            val tip = Offset(pivot.x - r * 0.34f, pivot.y + r * 0.90f)
                            drawLine(Color(0xFFD6C28F), counterTop, pivot, strokeWidth = 10f, cap = StrokeCap.Round)
                            drawLine(Color(0xFFF3EFE3), pivot, elbow, strokeWidth = 6.5f, cap = StrokeCap.Round)
                            drawLine(Color(0xFFF3EFE3), elbow, tip, strokeWidth = 5f, cap = StrokeCap.Round)
                            drawRoundRect(
                                color = Color(0xFFFF6B57),
                                topLeft = Offset(tip.x - 10f, tip.y - 6f),
                                size = Size(20f, 13f),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 4.dp)
                        .size(sleeveSize)
                ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(x = 5.dp, y = 5.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF111111))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(10.dp))
                            .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                    ) {
                        GenerativeAlbumCover(
                            track = track,
                            size = sleeveSize,
                            cornerRadius = 10.dp,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            BrutalMillimeterFader(
                label = "PITCH / TEMPO FADER",
                valueText = String.format(Locale.US, "%.2fx", playbackSpeed),
                value = playbackSpeed.coerceIn(0.5f, 1.5f),
                valueRange = 0.5f..1.5f,
                onValueChange = onSpeedChange,
                accentColor = Color(0xFFCCFF00)
            )
        }
    }
}

@Composable
private fun CassetteDeckSkin(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    telemetry: AudioTelemetry,
    reducedMotion: Boolean,
    onTogglePlay: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onRewind: () -> Unit,
    onFastForward: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val safeDur = durationMs.coerceAtLeast(1L)
    val frac = (positionMs.toFloat() / safeDur).coerceIn(0f, 1f)
    val tapeCounter = String.format(Locale.US, "%03d", ((positionMs / 1000L) % 1000L).toInt())
    val inf = rememberInfiniteTransition(label = "cassette_spin")
    val reelAngle by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing)),
        label = "reel_deg"
    )
    val seed = AlbumArtPastelExtractor.hexToColor(track?.artSeedColorHex ?: "#C7B8FF", tokens.palette.accent2)

    OrngCard(containerColor = tokens.palette.surface) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                seed.copy(alpha = 0.45f),
                                Color(0xFF23252F).copy(alpha = 0.90f),
                                seed.copy(alpha = 0.34f)
                            )
                        )
                    )
                    .border(2.6.dp, tokens.palette.ink, RoundedCornerShape(16.dp))
                    .padding(10.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color(0xFFFFFCF2))
                            .border(2.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GenerativeAlbumCover(track = track, size = 38.dp, cornerRadius = 6.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SIDE A · ${track?.title ?: "CASSETTE"}",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color(0xFF111111),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${track?.artist ?: "BOUNZE!"} · DOLBY NR · ${(frac * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold),
                                color = Color(0xFF474352),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(Color(0xFF111111))
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Text(
                                tapeCounter,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.sp
                                ),
                                color = Color(0xFFCCFF00),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // Interactive Tape Window: Tap to toggle play/pause, drag horizontally to scrub
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(82.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xCC111319))
                            .border(2.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(10.dp))
                            .pointerInput(Unit) {
                                detectTapGestures { onTogglePlay() }
                            }
                            .pointerInput(safeDur) {
                                detectHorizontalDragGestures { change, _ ->
                                    change.consume()
                                    val f = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    onSeekMs((f * safeDur).toLong())
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val leftC = Offset(size.width * 0.27f, size.height * 0.50f)
                            val rightC = Offset(size.width * 0.73f, size.height * 0.50f)
                            val supplyR = 16.dp.toPx() + (1f - frac) * 18.dp.toPx()
                            val takeUpR = 16.dp.toPx() + frac * 18.dp.toPx()

                            drawCircle(Color(0xFF3E291F), radius = supplyR, center = leftC)
                            drawCircle(Color(0xFF1E130F), radius = supplyR, center = leftC, style = Stroke(2.dp.toPx()))
                            drawCircle(Color(0xFF3E291F), radius = takeUpR, center = rightC)
                            drawCircle(Color(0xFF1E130F), radius = takeUpR, center = rightC, style = Stroke(2.dp.toPx()))

                            drawLine(
                                color = Color(0xFF6B4837),
                                start = Offset(leftC.x, leftC.y + supplyR * 0.72f),
                                end = Offset(rightC.x, rightC.y + takeUpR * 0.72f),
                                strokeWidth = 3.dp.toPx()
                            )

                            val winLeft = size.width * 0.40f
                            val winRight = size.width * 0.60f
                            drawRoundRect(
                                color = Color(0x33FFFFFF),
                                topLeft = Offset(winLeft, size.height * 0.25f),
                                size = Size(winRight - winLeft, size.height * 0.50f),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                                style = Stroke(1.2.dp.toPx())
                            )
                            val markerX = winLeft + (winRight - winLeft) * frac
                            drawLine(Color(0xFFCCFF00), Offset(markerX, size.height * 0.25f), Offset(markerX, size.height * 0.75f), strokeWidth = 2.dp.toPx())

                            listOf(leftC, rightC).forEachIndexed { i, c ->
                                drawCircle(Color(0xFFF4F1E8), radius = 12.dp.toPx(), center = c)
                                drawCircle(Color(0xFF111111), radius = 12.dp.toPx(), center = c, style = Stroke(1.8.dp.toPx()))
                                val deg = if (isPlaying && !reducedMotion) reelAngle * (1f + i * 0.14f) else 0f
                                rotate(deg, pivot = c) {
                                    for (s in 0 until 6) {
                                        val a = s * (2f * PI.toFloat() / 6f)
                                        drawLine(
                                            Color(0xFF111111),
                                            Offset(c.x + cos(a) * 5.dp.toPx(), c.y + sin(a) * 5.dp.toPx()),
                                            Offset(c.x + cos(a) * 11.dp.toPx(), c.y + sin(a) * 11.dp.toPx()),
                                            strokeWidth = 2.2.dp.toPx()
                                        )
                                    }
                                }
                                drawCircle(Color(0xFF181A22), radius = 5.dp.toPx(), center = c)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFB5BAC6)).border(1.dp, Color(0xFF111111), CircleShape))
                        Text(
                            "CASSETTE · ${formatDurationMs(positionMs)} / ${formatDurationMs(durationMs)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                            color = Color.White.copy(alpha = 0.90f),
                            maxLines = 1,
                            softWrap = false
                        )
                        Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFB5BAC6)).border(1.dp, Color(0xFF111111), CircleShape))
                    }
                }
            }

            AnalogVuNeedleMeter(
                leftLevel = if (isPlaying) telemetry.leftVu else 0f,
                rightLevel = if (isPlaying) telemetry.rightVu else 0f,
                isClipping = isPlaying && telemetry.isClipping,
                isPlaying = isPlaying
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BrutalMechanicalButton(
                    onClick = onRewind,
                    containerColor = tokens.palette.surface2,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.FastRewind, contentDescription = "Rewind", tint = tokens.palette.ink)
                }
                BrutalMechanicalButton(
                    onClick = onTogglePlay,
                    containerColor = Color(0xFFCCFF00),
                    modifier = Modifier.weight(1.4f),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Icon(
                        if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = Color(0xFF111111)
                    )
                }
                BrutalMechanicalButton(
                    onClick = onFastForward,
                    containerColor = tokens.palette.surface2,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.FastForward, contentDescription = "Fast Forward", tint = tokens.palette.ink)
                }
            }
        }
    }
}

@Composable
private fun CdDiscmanSkin(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    telemetry: AudioTelemetry,
    reducedMotion: Boolean,
    onTogglePlay: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    var lidOpen by remember { mutableStateOf(false) }
    val inf = rememberInfiniteTransition(label = "cd_spin")
    val deg by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
        label = "cd_deg"
    )
    val activeDeg = if (isPlaying && !lidOpen && !reducedMotion) deg else 0f
    val playFrac = (positionMs.toFloat() / durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
    val lidRotationX by animateFloatAsState(
        targetValue = if (lidOpen) -112f else 0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessLow),
        label = "cd_lid_hinge"
    )
    val laserPulse by animateFloatAsState(
        targetValue = if (isPlaying && !lidOpen) 0.5f + telemetry.beatPulse * 0.5f else 0.12f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "cd_laser_pulse"
    )

    OrngCard(containerColor = tokens.palette.surface) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(
                                if (lidOpen) Color(0xFFFF6B57)
                                else Color(0xFF00E5FF).copy(alpha = laserPulse)
                            )
                            .border(1.4.dp, Color(0xFF111111), CircleShape)
                    )
                    OrngPillBadge(
                        text = if (lidOpen) "LID OPEN · PAUSED" else "CD-DA · ESP 45S",
                        bgColor = if (lidOpen) Color(0xFFFFD84D) else Color(0xFFC7B8FF),
                        contentColor = Color(0xFF111111),
                        useMono = true
                    )
                }
                BrutalMechanicalButton(
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        val opening = !lidOpen
                        lidOpen = opening
                        if (opening && isPlaying) {
                            onTogglePlay()
                        }
                    },
                    containerColor = if (lidOpen) Color(0xFFFFD84D) else Color(0xFFCCFF00),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (lidOpen) "CLOSE LID" else "OPEN LID",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp
                        ),
                        color = Color(0xFF111111),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(234.dp)
                    .padding(end = 5.dp, bottom = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 5.dp, y = 5.dp)
                        .background(Color(0xFF111111), CircleShape)
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(if (tokens.palette.isDark) Color(0xFF1A1D26) else Color(0xFFDCD7C9))
                        .border(3.dp, Color(0xFF111111), CircleShape)
                        .bouncyClick {
                            if (lidOpen) {
                                lidOpen = false
                                if (!isPlaying) onTogglePlay()
                            } else {
                                onTogglePlay()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val sledStart = Offset(size.width * 0.56f, size.height * 0.54f)
                        val sledEnd = Offset(size.width * 0.86f, size.height * 0.72f)
                        drawLine(Color(0xFF555A68), sledStart, sledEnd, strokeWidth = 6f, cap = StrokeCap.Round)
                        val lx = sledStart.x + (sledEnd.x - sledStart.x) * playFrac
                        val ly = sledStart.y + (sledEnd.y - sledStart.y) * playFrac
                        drawCircle(
                            color = if (isPlaying && !lidOpen) Color(0xFFFF2E55).copy(alpha = laserPulse) else Color(0xFF444444),
                            radius = 6f,
                            center = Offset(lx, ly)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(196.dp)
                            .graphicsLayer { rotationZ = activeDeg }
                            .clip(CircleShape)
                            .border(2.2.dp, Color(0xFF111111), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        GenerativeAlbumCover(
                            track = track,
                            size = 196.dp,
                            cornerRadius = 120.dp,
                            modifier = Modifier.fillMaxSize()
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                brush = Brush.sweepGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.26f),
                                        Color(0x4400E5FF),
                                        Color.Transparent,
                                        Color(0x44FF9DE2),
                                        Color.White.copy(alpha = 0.24f),
                                        Color.Transparent
                                    )
                                )
                            )
                            drawCircle(Color.White.copy(alpha = 0.45f), radius = size.minDimension * 0.24f, style = Stroke(2.2f))
                            drawCircle(Color(0xDDFFFFFF), radius = size.minDimension * 0.16f)
                            drawCircle(Color(0xFF111111), radius = size.minDimension * 0.16f, style = Stroke(2.2f))
                            drawCircle(if (tokens.palette.isDark) Color(0xFF1A1D26) else Color(0xFFDCD7C9), radius = size.minDimension * 0.085f)
                            drawCircle(Color(0xFF111111), radius = size.minDimension * 0.085f, style = Stroke(2.2f))
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(0.5f, 0f)
                            rotationX = lidRotationX
                            cameraDistance = 14f * density
                            alpha = if (lidRotationX < -92f) 0.18f else 1f
                        }
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.36f),
                                    Color(0x227CD4FF),
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.22f)
                                )
                            )
                        )
                        .border(4.dp, Color(0xFF111111), CircleShape)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.55f),
                            radius = size.minDimension * 0.43f,
                            style = Stroke(width = 10f)
                        )
                        drawCircle(
                            color = Color(0xFF111111),
                            radius = size.minDimension * 0.40f,
                            style = Stroke(width = 2.5f)
                        )
                        drawLine(
                            color = Color.White.copy(alpha = 0.45f),
                            start = Offset(size.width * 0.20f, size.height * 0.28f),
                            end = Offset(size.width * 0.46f, size.height * 0.16f),
                            strokeWidth = 10f,
                            cap = StrokeCap.Round
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 4.dp)
                            .width(42.dp)
                            .height(10.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFFFFD84D))
                            .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(4.dp))
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = (-4).dp)
                        .width(56.dp)
                        .height(12.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0xFF2B2D38))
                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(5.dp))
                )
            }
        }
    }
}

@Composable
private fun MiniDiscSkin(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    telemetry: AudioTelemetry,
    onTogglePlay: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    var shutterOpen by remember { mutableStateOf(true) }
    val inf = rememberInfiniteTransition(label = "md_disc_spin")
    val discDeg by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing)),
        label = "md_deg"
    )
    val shutterSlide by animateFloatAsState(
        targetValue = if (shutterOpen) 0.56f else 0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "md_shutter_slide"
    )
    val activeDeg = if (isPlaying) discDeg else 0f
    val safeDur = durationMs.coerceAtLeast(1L)
    val progressFrac = (positionMs.toFloat() / safeDur).coerceIn(0f, 1f)

    OrngCard(containerColor = tokens.palette.surface) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0xFF00E5FF).copy(alpha = 0.24f),
                                Color(0xFF1A2229),
                                Color(0xFFC7B8FF).copy(alpha = 0.28f)
                            )
                        )
                    )
                    .border(2.6.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
                    .padding(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(152.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x990D1117))
                            .border(2.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(12.dp))
                            .bouncyClick { onTogglePlay() },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(134.dp)
                                .graphicsLayer { rotationZ = activeDeg }
                                .clip(CircleShape)
                                .border(2.dp, Color(0xFF8BE5C9), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            GenerativeAlbumCover(track = track, size = 134.dp, cornerRadius = 80.dp, modifier = Modifier.fillMaxSize())
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawCircle(
                                    brush = Brush.sweepGradient(
                                        listOf(
                                            Color(0x4400E5FF),
                                            Color.Transparent,
                                            Color(0x55FF9DE2),
                                            Color.Transparent,
                                            Color(0x44CCFF00)
                                        )
                                    )
                                )
                                drawCircle(Color(0xFFDDE5EC), radius = size.minDimension * 0.16f)
                                drawCircle(Color(0xFF111111), radius = size.minDimension * 0.16f, style = Stroke(2.dp.toPx()))
                                drawCircle(Color(0xFF1A2229), radius = size.minDimension * 0.07f)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .fillMaxHeight()
                                .width(44.dp)
                                .graphicsLayer { translationX = size.width * shutterSlide }
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFFD5DCE2), Color(0xFF9EA8B3), Color(0xFFE3E9EE))
                                    )
                                )
                                .border(1.8.dp, Color(0xFF111111))
                        ) {
                            Text(
                                text = "MD",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = Color(0xFF111111),
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(9.dp))
                                .background(Color(0xFF10191C))
                                .border(2.dp, Color(0xFF8BE5C9), RoundedCornerShape(9.dp))
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                "HI-MD · ${track?.codec ?: "ATRAC"}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                                color = Color(0xFF8BE5C9),
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                track?.title ?: "MINIDISC READY",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                color = Color(0xFFD6FFF1),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                formatDurationMs(positionMs),
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = Color(0xFFCCFF00),
                                maxLines = 1,
                                softWrap = false
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFF20343A))
                                    .pointerInput(safeDur) {
                                        detectTapGestures { pos ->
                                            val f = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                            onSeekMs((f * safeDur).toLong())
                                        }
                                    }
                            ) {
                                Box(Modifier.fillMaxWidth(progressFrac).fillMaxHeight().background(Color(0xFFCCFF00)))
                            }
                        }

                        BrutalMechanicalButton(
                            onClick = { shutterOpen = !shutterOpen },
                            containerColor = if (shutterOpen) Color(0xFFFFD84D) else Color(0xFFC7B8FF),
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (shutterOpen) "SHUTTER: OPEN" else "SHUTTER: LOCK",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                                color = Color(0xFF111111),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BrutalMechanicalButton(
                    onClick = onPrev,
                    containerColor = tokens.palette.surface2,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = tokens.palette.ink, modifier = Modifier.size(18.dp))
                        Text("PREV", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.ink, maxLines = 1, softWrap = false)
                    }
                }
                BrutalMechanicalButton(
                    onClick = onTogglePlay,
                    containerColor = Color(0xFFCCFF00),
                    modifier = Modifier.weight(1.3f),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Text(if (isPlaying) "PAUSE" else "PLAY", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, softWrap = false)
                }
                BrutalMechanicalButton(
                    onClick = onNext,
                    containerColor = tokens.palette.surface2,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("NEXT", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.ink, maxLines = 1, softWrap = false)
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = tokens.palette.ink, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun BookSpreadSkin(
    track: TrackEntity?,
    queue: List<TrackEntity>,
    activeLyricLine: String,
    onSelectTrack: (TrackEntity) -> Unit
) {
    val tokens = LocalOrngTokens.current
    var pageTurned by remember { mutableStateOf(false) }
    val rotY by animateFloatAsState(
        targetValue = if (pageTurned) 180f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "book_flip"
    )
    val showBackSpread = rotY > 90f
    val pageBg = if (tokens.palette.isDark) tokens.palette.surface2 else Color(0xFFF6EFE0)
    val backPageBg = if (tokens.palette.isDark) Color(0xFF201D2A) else Color(0xFFFFF4DC)
    val cardBg = if (tokens.palette.isDark) tokens.palette.surface else Color(0xFFFDF8EE)
    val ink = tokens.palette.ink

    OrngCard(containerColor = cardBg) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = Color(0xFFFF6B57), modifier = Modifier.size(18.dp))
                    Text(
                        text = if (showBackSpread) "PG. 03-04 · CREDITS" else "PG. 01-02 · COVER",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = ink,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                BrutalMechanicalButton(
                    onClick = { pageTurned = !pageTurned },
                    containerColor = if (pageTurned) Color(0xFF7CD4FF) else Color(0xFFFFD84D),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (pageTurned) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(13.dp))
                            Text("COVER", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.sp), color = Color(0xFF111111))
                        } else {
                            Text("CREDITS", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.sp), color = Color(0xFF111111))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(13.dp))
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(194.dp)
                    .graphicsLayer {
                        rotationY = if (showBackSpread) rotY - 180f else rotY
                        cameraDistance = 12f * density
                    }
                    .clickable { pageTurned = !pageTurned },
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!showBackSpread) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(pageBg, RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp, topEnd = 3.dp, bottomEnd = 3.dp))
                            .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp, topEnd = 3.dp, bottomEnd = 3.dp))
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .size(116.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp))
                        ) {
                            GenerativeAlbumCover(track, size = 116.dp, cornerRadius = 8.dp)
                        }
                        Text(
                            text = "${track?.album?.ifBlank { "SINGLE" } ?: "EDITION"} · ${track?.year ?: 2026}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                            color = tokens.palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .fillMaxHeight()
                            .background(Brush.horizontalGradient(listOf(Color(0x44111111), Color(0x11111111), Color(0x44111111))))
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(pageBg, RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = 10.dp, bottomEnd = 10.dp))
                            .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = 10.dp, bottomEnd = 10.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OrngPillBadge(text = "TRACKLIST", bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF111111), useMono = true)
                        queue.take(5).forEachIndexed { idx, item ->
                            Text(
                                text = "${idx + 1}. ${item.title}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (item.id == track?.id) FontWeight.Black else FontWeight.SemiBold
                                ),
                                color = if (item.id == track?.id) Color(0xFFFF4D9E) else ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable { onSelectTrack(item) }
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(backPageBg, RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp, topEnd = 3.dp, bottomEnd = 3.dp))
                            .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp, topEnd = 3.dp, bottomEnd = 3.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        OrngPillBadge(text = "CREDITS & SPEC", bgColor = Color(0xFF7CD4FF), contentColor = Color(0xFF111111), useMono = true)
                        Text(
                            text = "ARTIST: ${track?.artist ?: "—"}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                            color = ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "LABEL: ${track?.distributor?.ifBlank { "Independent" } ?: "—"}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.sp),
                            color = tokens.palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "PROD: ${track?.producer?.ifBlank { "Studio Master" } ?: "—"}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.sp),
                            color = tokens.palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "${track?.codec ?: "FLAC"} · ${track?.bitDepth ?: 24}-BIT · ${track?.bpm ?: 120} BPM",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                            color = tokens.palette.accent,
                            maxLines = 1
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .fillMaxHeight()
                            .background(Brush.horizontalGradient(listOf(Color(0x44111111), Color(0x11111111), Color(0x44111111))))
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(backPageBg, RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = 10.dp, bottomEnd = 10.dp))
                            .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = 10.dp, bottomEnd = 10.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OrngPillBadge(
                            text = if (activeLyricLine.isNotBlank()) "LIVE LYRIC" else "LINER NOTES",
                            bgColor = Color(0xFFFF9DE2),
                            contentColor = Color(0xFF111111),
                            useMono = true
                        )
                        Text(
                            text = activeLyricLine.ifBlank {
                                track?.linerNotes?.ifBlank {
                                    "\"${track.title}\" — ${track.genre.ifBlank { "Hi-Res" }} edition preserved in your BOUNZE! photobook."
                                } ?: "Tap any track to view its collector booklet."
                            },
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = ink,
                            maxLines = 6,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorialGallerySkin(
    track: TrackEntity?,
    isPlaying: Boolean,
    telemetry: AudioTelemetry,
    activeLyric: String,
    onTogglePlay: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val pulse by animateFloatAsState(
        targetValue = if (isPlaying) 1f + telemetry.beatPulse * 0.022f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "editorial_pulse"
    )
    OrngCard(containerColor = tokens.palette.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF111111), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "EXHIBITION NO. ${track?.trackNumber ?: 1}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                    color = Color(0xFFCCFF00),
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    "${track?.year ?: 2026} · ${track?.codec ?: "HI-RES"}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { scaleX = pulse; scaleY = pulse }
                    .bouncyClick { onTogglePlay() },
                contentAlignment = Alignment.Center
            ) {
                Box(modifier = Modifier.size(204.dp).padding(end = 5.dp, bottom = 5.dp)) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(x = 5.dp, y = 5.dp)
                            .background(Color(0xFF111111), RoundedCornerShape(6.dp))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(6.dp))
                            .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(6.dp))
                    ) {
                        GenerativeAlbumCover(track, size = 204.dp, cornerRadius = 6.dp)
                    }
                }
            }
            if (activeLyric.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFFFD84D))
                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Text(
                        activeLyric,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = Color(0xFF111111),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
