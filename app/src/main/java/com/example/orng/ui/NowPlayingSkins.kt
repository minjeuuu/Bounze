package com.example.orng.ui

import android.graphics.drawable.BitmapDrawable
import android.view.HapticFeedbackConstants
import androidx.compose.ui.platform.LocalContext
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
import com.example.orng.data.AudioImporter
import com.example.orng.data.NowPlayingSkin
import com.example.orng.data.TrackEntity
import com.example.ui.theme.AlbumArtPastelExtractor
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

private data class SkinAudioEnvelope(
    val bass: Float = 0f,
    val mid: Float = 0f,
    val treble: Float = 0f,
    val beat: Float = 0f,
    val leftVu: Float = 0f,
    val rightVu: Float = 0f,
    val rms: Float = 0f,
    val isClipping: Boolean = false,
    val history: List<Float> = List(24) { 0f }
)

@Composable
private fun rememberSkinAudioEnvelope(
    telemetry: AudioTelemetry,
    isPlaying: Boolean
): SkinAudioEnvelope {
    val latest by rememberUpdatedState(telemetry)
    var sBass by remember { mutableFloatStateOf(0f) }
    var sMid by remember { mutableFloatStateOf(0f) }
    var sTreble by remember { mutableFloatStateOf(0f) }
    var sBeat by remember { mutableFloatStateOf(0f) }
    var sLeft by remember { mutableFloatStateOf(0f) }
    var sRight by remember { mutableFloatStateOf(0f) }
    var sRms by remember { mutableFloatStateOf(0f) }
    val ring = remember { mutableStateListOf<Float>().apply { repeat(24) { add(0f) } } }

    LaunchedEffect(isPlaying) {
        var peakRef = 0.36f
        while (true) {
            if (isPlaying) {
                val t = latest
                val rawPeak = maxOf(t.bassEnergy, t.midEnergy, t.trebleEnergy, t.rms, t.leftVu, t.rightVu)
                peakRef = max(0.24f, max(rawPeak, peakRef * 0.992f))
                val gain = (1f / peakRef).coerceIn(1f, 3.0f)

                val tb = (t.bassEnergy * gain).coerceIn(0f, 1f)
                val tm = (t.midEnergy * gain).coerceIn(0f, 1f)
                val tt = (t.trebleEnergy * gain).coerceIn(0f, 1f)
                val tl = (t.leftVu * gain).coerceIn(0f, 1f)
                val tr = (t.rightVu * gain).coerceIn(0f, 1f)
                val tBeat = max(t.beatPulse, if (tb > 0.72f) tb else 0f).coerceIn(0f, 1f)
                val tRms = ((tb + tm + tt) / 3f).coerceIn(0f, 1f)

                sBass = if (tb > sBass) sBass + (tb - sBass) * 0.52f else sBass * 0.84f
                sMid = if (tm > sMid) sMid + (tm - sMid) * 0.48f else sMid * 0.85f
                sTreble = if (tt > sTreble) sTreble + (tt - sTreble) * 0.56f else sTreble * 0.82f
                sBeat = if (tBeat > sBeat) sBeat + (tBeat - sBeat) * 0.64f else sBeat * 0.80f
                sLeft = if (tl > sLeft) sLeft + (tl - sLeft) * 0.50f else sLeft * 0.84f
                sRight = if (tr > sRight) sRight + (tr - sRight) * 0.50f else sRight * 0.84f
                sRms = if (tRms > sRms) sRms + (tRms - sRms) * 0.48f else sRms * 0.86f

                ring.removeAt(0)
                ring.add((sRms * 0.65f + sBass * 0.35f).coerceIn(0f, 1f))
            } else {
                sBass *= 0.84f
                sMid *= 0.84f
                sTreble *= 0.84f
                sBeat *= 0.80f
                sLeft *= 0.84f
                sRight *= 0.84f
                sRms *= 0.84f
                if (ring.lastOrNull()?.let { it > 0.01f } == true) {
                    ring.removeAt(0)
                    ring.add(0f)
                }
            }
            delay(16L)
        }
    }

    return SkinAudioEnvelope(
        bass = sBass,
        mid = sMid,
        treble = sTreble,
        beat = sBeat,
        leftVu = sLeft,
        rightVu = sRight,
        rms = sRms,
        isClipping = isPlaying && latest.isClipping,
        history = ring.toList()
    )
}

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
    val envelope = rememberSkinAudioEnvelope(telemetry = telemetry, isPlaying = isPlaying)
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
                envelope = envelope,
                activeLyric = activeLyricLine,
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
                envelope = envelope,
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
                envelope = envelope,
                onTogglePlay = onTogglePlay,
                onNext = onNext,
                onPrev = onPrev,
                onSeekMs = onSeekMs
            )
            NowPlayingSkin.COVERFLOW_VINYL -> CoverflowVinylSkin(
                track = track,
                queue = queue,
                isPlaying = isPlaying,
                envelope = envelope,
                reducedMotion = reducedMotion,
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
                envelope = envelope,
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
                envelope = envelope,
                reducedMotion = reducedMotion,
                onTogglePlay = onTogglePlay,
                onSpeedChange = onSpeedChange
            )
            NowPlayingSkin.CASSETTE_DECK -> CassetteDeckSkin(
                track = track,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                envelope = envelope,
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
                envelope = envelope,
                reducedMotion = reducedMotion,
                onTogglePlay = onTogglePlay
            )
            NowPlayingSkin.MINIDISC -> MiniDiscSkin(
                track = track,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                envelope = envelope,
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
                envelope = envelope,
                activeLyric = activeLyricLine,
                onTogglePlay = onTogglePlay
            )
        }
    }
}

// =========================================================================
// 1. BRUTAL FRAMED COVER SKIN (LIVE SPECTRUM + STEREO SCOPE SWITCHER)
// =========================================================================

@Composable
private fun BrutalFramedCoverSkin(
    track: TrackEntity?,
    isPlaying: Boolean,
    envelope: SkinAudioEnvelope,
    activeLyric: String,
    reducedMotion: Boolean,
    onTogglePlay: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    var scopeMode by remember { mutableStateOf(false) }
    val pulseScale = if (isPlaying && !reducedMotion) (1f + envelope.beat * 0.025f) else 1f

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
                                .background(
                                    when {
                                        envelope.isClipping -> Color(0xFFFF3B5C)
                                        isPlaying && envelope.beat > 0.45f -> Color(0xFFCCFF00)
                                        isPlaying -> Color(0xFF7CD4FF)
                                        else -> Color(0xFFFF6B57)
                                    }
                                )
                                .border(1.4.dp, tokens.palette.borderColor, CircleShape)
                        )
                        val isRadioTrack = track?.id?.startsWith("stream_") == true
                        Text(
                            text = when {
                                isRadioTrack && isPlaying -> "ON AIR · RADIO"
                                isPlaying -> "PLAYING · ${track?.bitDepth ?: 24}-BIT"
                                else -> "STANDBY"
                            },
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
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OrngPillBadge(
                            text = "${track?.codec ?: "HI-RES"} · ${track?.bpm ?: 120} BPM",
                            bgColor = Color(0xFFFFD84D),
                            contentColor = Color(0xFF111111),
                            useMono = true
                        )
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val artSize = minOf(maxWidth - 8.dp, 268.dp)
                    Box(
                        modifier = Modifier
                            .size(artSize)
                            .graphicsLayer { scaleX = pulseScale; scaleY = pulseScale }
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
                                .border(2.6.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                        ) {
                            GenerativeAlbumCover(
                                track = track,
                                size = artSize,
                                cornerRadius = 14.dp,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (activeLyric.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(8.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xE8111111))
                                        .border(1.6.dp, Color(0xFFCCFF00), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 9.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = activeLyric,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                        color = Color(0xFFCCFF00),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Interactive tap-to-toggle 24-Band Spectrum / Stereo Waveform Scope
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF101118))
                        .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp))
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            scopeMode = !scopeMode
                        }
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    if (scopeMode) {
                        val cy = size.height * 0.5f
                        val path = Path()
                        val pts = envelope.history.size
                        for (i in 0 until pts) {
                            val x = (i.toFloat() / (pts - 1).coerceAtLeast(1)) * size.width
                            val v = envelope.history[i]
                            val sign = if (i % 2 == 0) 1f else -1f
                            val y = cy + sign * v * (size.height * 0.44f)
                            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawLine(Color.White.copy(alpha = 0.16f), Offset(0f, cy), Offset(size.width, cy), 1.5f)
                        drawPath(path, Color(0xFFCCFF00), style = Stroke(3.5f, cap = StrokeCap.Round))
                    } else {
                        val bars = 24
                        val gap = 2.dp.toPx()
                        val bw = ((size.width - gap * (bars - 1)) / bars).coerceAtLeast(2f)
                        val colors = listOf(Color(0xFFCCFF00), Color(0xFFFFD84D), Color(0xFFFF9DE2), Color(0xFF7CD4FF))
                        for (i in 0 until bars) {
                            val hist = envelope.history.getOrElse(i) { envelope.rms }
                            val band = when {
                                i < 8 -> envelope.bass * 0.65f + hist * 0.35f
                                i < 16 -> envelope.mid * 0.65f + hist * 0.35f
                                else -> envelope.treble * 0.65f + hist * 0.35f
                            }
                            val level = if (isPlaying) (0.14f + band * 0.86f).coerceIn(0.14f, 1f) else 0.12f
                            val bh = size.height * level
                            drawRoundRect(
                                color = colors[i % colors.size],
                                topLeft = Offset(i * (bw + gap), size.height - bh),
                                size = Size(bw, bh),
                                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                            )
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 2. Y2K STATIONERY POP-UP WINDOW SKIN (INTERACTIVE THEME BAR + EQ)
// =========================================================================

@Composable
private fun StationeryCardSkin(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    pomodoroText: String,
    activeLyric: String,
    envelope: SkinAudioEnvelope,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeekMs: (Long) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    var paletteIdx by remember { mutableIntStateOf(0) }
    var showTelemetryDrawer by remember { mutableStateOf(false) }

    val y2kPalettes = remember {
        listOf(
            Triple(Color(0xFFCBAEE9), Color(0xFFEC72B6), Color(0xFF2B133D)),
            Triple(Color(0xFF9DF5C8), Color(0xFFCCFF00), Color(0xFF102A1E)),
            Triple(Color(0xFF9EE4FF), Color(0xFFFFD84D), Color(0xFF112238)),
            Triple(Color(0xFFFFB5D8), Color(0xFF7CD4FF), Color(0xFF331126))
        )
    }
    val (headerColor, playColor, deepInk) = y2kPalettes[paletteIdx % y2kPalettes.size]
    val creamBody = if (tokens.palette.isDark) Color(0xFF1B1C26) else Color(0xFFFAF9EC)
    val bodyInk = if (tokens.palette.isDark) Color(0xFFF6F7FB) else deepInk
    val bodyMuted = if (tokens.palette.isDark) Color(0xFFB4BBD0) else deepInk.copy(alpha = 0.78f)
    val frameOutline = if (tokens.palette.isDark) headerColor else deepInk

    Box(modifier = Modifier.fillMaxWidth().padding(end = 6.dp, bottom = 6.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 6.dp, y = 6.dp)
                .background(Color(0xFF111111), RoundedCornerShape(14.dp))
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(creamBody)
                .border(2.6.dp, frameOutline, RoundedCornerShape(14.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerColor)
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        paletteIdx = (paletteIdx + 1) % y2kPalettes.size
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                    repeat(3) {
                        Box(Modifier.width(3.dp).height(14.dp).background(deepInk))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${track?.codec ?: "HI-RES"} · $pomodoroText",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp
                        ),
                        color = deepInk,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { showTelemetryDrawer = !showTelemetryDrawer },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(Modifier.width(10.dp).height(2.4.dp).background(deepInk))
                    }
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .border(2.dp, deepInk)
                            .clickable { showTelemetryDrawer = !showTelemetryDrawer }
                    )
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cycle Theme",
                        tint = deepInk,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            Box(Modifier.fillMaxWidth().height(2.4.dp).background(frameOutline))

            AnimatedVisibility(visible = showTelemetryDrawer) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF11131A))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "BASS ${(envelope.bass * 100).toInt()}% · MID ${(envelope.mid * 100).toInt()}% · HIGH ${(envelope.treble * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                        color = Color(0xFFCCFF00)
                    )
                    Text(
                        text = "${track?.sampleRateHz ?: 48000}HZ",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                        color = headerColor
                    )
                }
            }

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
                            .border(2.2.dp, frameOutline, RoundedCornerShape(10.dp))
                    ) {
                        GenerativeAlbumCover(track = track, size = 76.dp, cornerRadius = 10.dp)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = track?.title ?: "Y2K Desktop Deck",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = bodyInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track?.artist ?: "BOUNZE! Audio",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = bodyMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        // Mini live pixel EQ inside Y2K window
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(16.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF111219))
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            val cols = 14
                            val gap = 2.dp.toPx()
                            val bw = ((size.width - gap * (cols - 1)) / cols).coerceAtLeast(2f)
                            for (i in 0 until cols) {
                                val hVal = envelope.history.getOrElse((i * 1.6f).toInt().coerceIn(0, 23)) { envelope.rms }
                                val bh = size.height * (if (isPlaying) (0.18f + hVal * 0.82f) else 0.14f)
                                drawRect(if (i % 2 == 0) headerColor else playColor, Offset(i * (bw + gap), size.height - bh), Size(bw, bh))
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
                        containerColor = headerColor,
                        borderColor = Color(0xFF111111),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(RetroMuseIcons.SkipPrevTwin, contentDescription = "Previous", tint = deepInk, modifier = Modifier.size(22.dp))
                    }
                    BrutalMechanicalButton(
                        onClick = onTogglePlay,
                        containerColor = playColor,
                        borderColor = Color(0xFF111111),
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
                        containerColor = headerColor,
                        borderColor = Color(0xFF111111),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(RetroMuseIcons.SkipNextTwin, contentDescription = "Next", tint = deepInk, modifier = Modifier.size(22.dp))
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
                            .background(headerColor.copy(alpha = if (tokens.palette.isDark) 0.24f else 0.45f), RoundedCornerShape(10.dp))
                            .border(2.dp, frameOutline, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = activeLyric,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                            color = bodyInk,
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

// =========================================================================
// 3. NEOBRUTAL CREAM PILL DECK (INTERACTIVE FRAME COLOR + STEREO LEDS)
// =========================================================================

@Composable
private fun NeobrutalCreamSkin(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    envelope: SkinAudioEnvelope,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeekMs: (Long) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    var frameIdx by remember { mutableIntStateOf(0) }
    val frameColors = listOf(Color(0xFFCBB6FF), Color(0xFFCCFF00), Color(0xFFFF9DE2), Color(0xFF7CD4FF), Color(0xFFFFD84D))
    val activeFrame = frameColors[frameIdx % frameColors.size]
    val innerFace = if (tokens.palette.isDark) Color(0xFF171923) else Color(0xFFF8F4E3)
    val ink = if (tokens.palette.isDark) Color(0xFFF8F9FC) else Color(0xFF141218)
    val mutedInk = if (tokens.palette.isDark) Color(0xFFB4BBD0) else Color(0xFF474354)
    val hardOutline = Color(0xFF111111)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(activeFrame)
            .border(2.6.dp, hardOutline, RoundedCornerShape(22.dp))
            .clickable {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                frameIdx = (frameIdx + 1) % frameColors.size
            }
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
                    .background(innerFace)
                    .border(2.4.dp, hardOutline, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Left Channel LED VU Column
                    VerticalMiniVuColumn(level = envelope.leftVu, accent = Color(0xFFCCFF00))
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
                            color = mutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        OrngPillBadge(
                            text = "${track?.codec ?: "HI-RES"} · ${track?.bpm ?: 120} BPM",
                            bgColor = activeFrame,
                            contentColor = Color(0xFF111111),
                            useMono = true
                        )
                    }
                    // Right Channel LED VU Column
                    VerticalMiniVuColumn(level = envelope.rightVu, accent = Color(0xFFFF9DE2))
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
private fun VerticalMiniVuColumn(level: Float, accent: Color) {
    Column(
        modifier = Modifier
            .width(10.dp)
            .height(68.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF111218))
            .padding(2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        val litCount = (level.coerceIn(0f, 1f) * 7f).toInt()
        for (seg in 6 downTo 0) {
            val isLit = seg < litCount
            val col = when {
                !isLit -> Color(0xFF282B38)
                seg >= 6 -> Color(0xFFFF4D6D)
                seg >= 4 -> Color(0xFFFFD84D)
                else -> accent
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(col)
            )
        }
    }
}

// =========================================================================
// 4. 3D COVERFLOW VINYL RACK (PEEKING SPINNING LP BEHIND CENTER SLEEVE)
// =========================================================================

/**
 * Persistent frame-clock rotary platter integrator with realistic turntable coast-down inertia:
 * When playback pauses, the vinyl/disc/reel smoothly coasts to a stop and STAYS at its exact
 * current rotation angle instead of snapping back to 0°! Resuming accelerates cleanly from
 * that exact angle.
 */
@Composable
internal fun rememberPersistentSpinAngle(
    isSpinning: Boolean,
    reducedMotion: Boolean,
    degreesPerSecond: Float
): Float {
    var angle by remember { mutableFloatStateOf(0f) }
    var currentVelocity by remember { mutableFloatStateOf(0f) }
    val latestSpinning by rememberUpdatedState(isSpinning && !reducedMotion)
    val latestTargetSpeed by rememberUpdatedState(degreesPerSecond)

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    val targetVel = if (latestSpinning) latestTargetSpeed else 0f
                    // Smooth motor spin-up & turntable coast-down inertia
                    val accelRate = if (targetVel > currentVelocity) 6.5f else 4.2f
                    currentVelocity += (targetVel - currentVelocity) * (accelRate * dt).coerceAtMost(1f)
                    if (kotlin.math.abs(currentVelocity) < 0.35f && !latestSpinning) {
                        currentVelocity = 0f
                    }
                    if (currentVelocity != 0f) {
                        angle = (angle + currentVelocity * dt) % 360f
                    }
                }
                lastNanos = now
            }
        }
    }
    return angle
}

/**
 * Extracts a clean, collector-edition translucent vinyl pressing pigment directly from the
 * active track's real album artwork (works for local MediaStore AND online YouTube/Deezer art!).
 */
private object AlbumVinylColorCache {
    private val cache = java.util.concurrent.ConcurrentHashMap<String, Color>()
    // Shared toggle so both VinylTurntableSkin & CoverflowVinylSkin stay in sync: false = Clean 180g Black, true = Album Color Vinyl
    var useAlbumMatchedColor = mutableStateOf(false)

    suspend fun sampleVinylColor(context: android.content.Context, track: TrackEntity?): Color? {
        val uri = track?.artUri?.takeIf { it.isNotBlank() } ?: return null
        val key = "${track.id}|$uri"
        cache[key]?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val req = ImageRequest.Builder(context)
                    .data(uri)
                    .size(48)
                    .allowHardware(false)
                    .build()
                val res = context.imageLoader.execute(req)
                val bmp = ((res as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap ?: return@runCatching null
                val hsv = FloatArray(3)
                var bestColor = 0
                var bestScore = -1f
                var rSum = 0L; var gSum = 0L; var bSum = 0L; var cnt = 0L
                val step = (minOf(bmp.width, bmp.height) / 16).coerceAtLeast(1)
                var y = 0
                while (y < bmp.height) {
                    var x = 0
                    while (x < bmp.width) {
                        val px = bmp.getPixel(x, y)
                        if (android.graphics.Color.alpha(px) > 180) {
                            android.graphics.Color.colorToHSV(px, hsv)
                            val sat = hsv[1]
                            val v = hsv[2]
                            // Prefer rich vibrant artwork hues, ignoring pure black/white borders
                            if (v in 0.18f..0.94f) {
                                rSum += android.graphics.Color.red(px)
                                gSum += android.graphics.Color.green(px)
                                bSum += android.graphics.Color.blue(px)
                                cnt++
                                val score = sat * 2.2f + (1f - abs(v - 0.58f)) * 0.8f
                                if (sat >= 0.24f && score > bestScore) {
                                    bestScore = score
                                    bestColor = px
                                }
                            }
                        }
                        x += step
                    }
                    y += step
                }
                val chosen = if (bestScore > 0f) {
                    bestColor
                } else if (cnt > 0L) {
                    android.graphics.Color.rgb((rSum / cnt).toInt(), (gSum / cnt).toInt(), (bSum / cnt).toInt())
                } else return@runCatching null

                // Tone faithfully to the real album cover color (vibrant collector vinyl pigment!)
                android.graphics.Color.colorToHSV(chosen, hsv)
                hsv[1] = hsv[1].coerceIn(0.46f, 0.88f)
                hsv[2] = hsv[2].coerceIn(0.36f, 0.72f)
                val out = Color(android.graphics.Color.HSVToColor(hsv))
                if (cache.size > 64) cache.clear()
                cache[key] = out
                out
            }.getOrNull()
        }
    }
}

@Composable
private fun rememberAlbumVinylPressingColor(track: TrackEntity?): Color {
    val context = LocalContext.current
    val fallback = remember(track?.artSeedColorHex) {
        val raw = AlbumArtPastelExtractor.hexToColor(track?.artSeedColorHex ?: "#D946EF", Color(0xFFD946EF))
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(
            android.graphics.Color.rgb((raw.red * 255).toInt(), (raw.green * 255).toInt(), (raw.blue * 255).toInt()),
            hsv
        )
        hsv[1] = hsv[1].coerceIn(0.55f, 0.84f)
        hsv[2] = hsv[2].coerceIn(0.42f, 0.64f)
        Color(android.graphics.Color.HSVToColor(hsv))
    }
    var extracted by remember(track?.id, track?.artUri) { mutableStateOf<Color?>(null) }
    LaunchedEffect(track?.id, track?.artUri) {
        extracted = AlbumVinylColorCache.sampleVinylColor(context, track)
    }
    return extracted ?: fallback
}

/**
 * Shared museum-grade Vinyl LP disc renderer supporting BOTH:
 * - Clean Glossy 180g Jet-Black Vinyl (`#090A0D`)
 * - Collector Album-Color-Matched Pressed Vinyl (pigment sampled straight from the album cover!)
 * Features realistic stationary 2-lobe diagonal studio lacquer sheen while concentric micro-grooves
 * and track-gap bands spin smoothly underneath.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStudioVinylDisc(
    center: Offset,
    radius: Float,
    spinDeg: Float,
    useAlbumColor: Boolean,
    albumVinylColor: Color,
    labelRingColor: Color
) {
    // Pure Jet-Black (#07080B) OR Pure Album-Cover Color — ZERO outer outline or gray side ring!
    val baseBody = if (useAlbumColor) albumVinylColor else Color(0xFF07080B)
    val outerShade = if (useAlbumColor) {
        Color(
            red = (albumVinylColor.red * 0.84f).coerceIn(0f, 1f),
            green = (albumVinylColor.green * 0.84f).coerceIn(0f, 1f),
            blue = (albumVinylColor.blue * 0.84f).coerceIn(0f, 1f),
            alpha = 1f
        )
    } else {
        Color(0xFF050608)
    }
    val innerSheen = if (useAlbumColor) {
        Color(
            red = (albumVinylColor.red * 1.12f).coerceIn(0f, 1f),
            green = (albumVinylColor.green * 1.12f).coerceIn(0f, 1f),
            blue = (albumVinylColor.blue * 1.12f).coerceIn(0f, 1f),
            alpha = 1f
        )
    } else {
        Color(0xFF101218)
    }
    val deadWaxColor = if (useAlbumColor) {
        Color(
            red = (albumVinylColor.red * 0.88f).coerceIn(0f, 1f),
            green = (albumVinylColor.green * 0.88f).coerceIn(0f, 1f),
            blue = (albumVinylColor.blue * 0.88f).coerceIn(0f, 1f),
            alpha = 1f
        )
    } else {
        Color(0xFF0C0D12)
    }

    // 1. Seamless pure vinyl body (clean edge-to-edge pure black or pure album color)
    drawCircle(
        brush = Brush.radialGradient(
            0.0f to deadWaxColor,
            0.44f to deadWaxColor,
            0.54f to innerSheen,
            0.88f to baseBody,
            1.0f to outerShade,
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )

    // 2. Subtle spinning micro-grooves + track-gap bands
    rotate(spinDeg, pivot = center) {
        val grooveFracs = floatArrayOf(
            0.93f, 0.90f, 0.87f, 0.84f, 0.81f, 0.78f, 0.75f, 0.72f,
            0.69f, 0.66f, 0.63f, 0.60f, 0.57f, 0.54f, 0.51f, 0.48f
        )
        grooveFracs.forEachIndexed { idx, frac ->
            val isTrackGap = idx == 4 || idx == 9 || idx == 13
            drawCircle(
                color = if (useAlbumColor) {
                    Color.Black.copy(alpha = if (isTrackGap) 0.18f else 0.085f)
                } else {
                    Color.White.copy(alpha = if (isTrackGap) 0.11f else 0.045f)
                },
                radius = radius * frac,
                center = center,
                style = Stroke(width = if (isTrackGap) 1.6f else 0.85f)
            )
        }
    }

    // 3. Smooth dead-wax run-out band around center label
    drawCircle(deadWaxColor, radius = radius * 0.435f, center = center)

    // 4. STATIONARY 2-LOBE DIAGONAL STUDIO LIGHT SHEEN (Authentic glossy lacquer light — NEVER spins!)
    drawCircle(
        brush = Brush.sweepGradient(
            0.00f to Color.Transparent,
            0.09f to Color.White.copy(alpha = if (useAlbumColor) 0.24f else 0.18f),
            0.16f to Color.White.copy(alpha = if (useAlbumColor) 0.07f else 0.05f),
            0.25f to Color.Transparent,
            0.50f to Color.Transparent,
            0.59f to Color.White.copy(alpha = if (useAlbumColor) 0.22f else 0.16f),
            0.66f to Color.White.copy(alpha = if (useAlbumColor) 0.06f else 0.04f),
            0.75f to Color.Transparent,
            1.00f to Color.Transparent,
            center = center
        ),
        radius = radius * 0.985f,
        center = center
    )

    // 5. Center label backing ring only (ZERO ugly outer rim or side outline!)
    drawCircle(labelRingColor, radius = radius * 0.385f, center = center)
}

@Composable
private fun CoverflowVinylSkin(
    track: TrackEntity?,
    queue: List<TrackEntity>,
    isPlaying: Boolean,
    envelope: SkinAudioEnvelope,
    reducedMotion: Boolean,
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
    val discSpin = rememberPersistentSpinAngle(
        isSpinning = isPlaying,
        reducedMotion = reducedMotion,
        degreesPerSecond = 112f
    )
    val vinylPeekOffset by animateFloatAsState(
        targetValue = if (isPlaying) 44f else 14f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "cf_vinyl_peek_off"
    )
    var useColorVinyl by AlbumVinylColorCache.useAlbumMatchedColor
    val albumVinylColor = rememberAlbumVinylPressingColor(track)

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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NeoBrutalOptionPill(
                        label = if (useColorVinyl) "COLOR LP" else "BLACK LP",
                        selected = useColorVinyl,
                        selectedColor = albumVinylColor,
                        onClick = { useColorVinyl = !useColorVinyl }
                    )
                    OrngPillBadge(
                        text = "${currentIdx + 1}/${safeQueue.size.coerceAtLeast(1)}",
                        bgColor = Color(0xFFCCFF00),
                        contentColor = Color(0xFF111111),
                        useMono = true
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
                contentAlignment = Alignment.Center
            ) {
                val offsets = listOf(-2, -1, 1, 2, 0)
                offsets.forEach { rel ->
                    val idx = currentIdx + rel
                    val item = safeQueue.getOrNull(idx)
                    if (item != null) {
                        val isCenter = rel == 0
                        val targetScale = if (isCenter) (1.0f + envelope.beat * 0.03f) else if (abs(rel) == 1) 0.78f else 0.62f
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
                            targetValue = rel * 74f,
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
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            // Peeking museum-grade 180g Black / Album-Color spinning LP behind the active center sleeve!
                            if (isCenter) {
                                Box(
                                    modifier = Modifier
                                        .size(144.dp)
                                        .offset(x = vinylPeekOffset.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val c = Offset(size.width * 0.5f, size.height * 0.5f)
                                        val r = size.minDimension * 0.485f
                                        drawStudioVinylDisc(
                                            center = c,
                                            radius = r,
                                            spinDeg = discSpin,
                                            useAlbumColor = useColorVinyl,
                                            albumVinylColor = albumVinylColor,
                                            labelRingColor = if (useColorVinyl) Color(0xFFFFFBF0) else albumVinylColor
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(50.dp)
                                            .graphicsLayer { rotationZ = discSpin }
                                            .clip(CircleShape)
                                            .border(1.8.dp, Color(0xFFFAF3EA), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        GenerativeAlbumCover(track = item, size = 50.dp, cornerRadius = 50.dp, modifier = Modifier.fillMaxSize())
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF111111))
                                                .border(1.5.dp, Color(0xFFEAE5DA), CircleShape)
                                        )
                                    }
                                }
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

// =========================================================================
// 5. IPOD CLASSIC CLICK-WHEEL (4 SHELL EDITIONS + 5 LCD MODES)
// =========================================================================

@Composable
private fun IpodClassicSkin(
    track: TrackEntity?,
    queue: List<TrackEntity>,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    volume: Float,
    envelope: SkinAudioEnvelope,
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
    var shellIdx by remember(tokens.palette.isDark) { mutableIntStateOf(if (tokens.palette.isDark) 1 else 0) }
    var lastAngle by remember { mutableFloatStateOf(0f) }
    var tickAccum by remember { mutableFloatStateOf(0f) }

    val safeDur = durationMs.coerceAtLeast(1L)
    val progressFrac = (positionMs.toFloat() / safeDur).coerceIn(0f, 1f)
    val trackIdx = (queue.indexOfFirst { it.id == track?.id }.coerceAtLeast(0) + 1)

    data class IpodShellTheme(
        val top: Color, val mid: Color, val bot: Color,
        val wheelBg: Color, val wheelRing: Color, val wheelInk: Color, val centerBg: Color
    )
    val shells = remember {
        listOf(
            IpodShellTheme(Color(0xFFF0F2F6), Color(0xFFE0E4EC), Color(0xFFCCD2DC), Color(0xFFFAFAFC), Color(0xFFC2C7D1), Color(0xFF606778), Color(0xFFE2E6EE)),
            IpodShellTheme(Color(0xFF343844), Color(0xFF23262F), Color(0xFF161820), Color(0xFF14161C), Color(0xFF424756), Color(0xFFDCE0EA), Color(0xFF2C303B)),
            IpodShellTheme(Color(0xFFD8FF38), Color(0xFFCCFF00), Color(0xFFB5E600), Color(0xFF14161C), Color(0xFF111111), Color(0xFFCCFF00), Color(0xFF23262F)),
            IpodShellTheme(Color(0xFFFFB8E6), Color(0xFFFF9DE2), Color(0xFFF07BC9), Color(0xFFFFF8FC), Color(0xFF111111), Color(0xFF3B1933), Color(0xFFFFD8F1))
        )
    }
    val shell = shells[shellIdx % shells.size]
    val bezelInk = Color(0xFF111111)

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().padding(vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        val podHeight = (maxHeight - 6.dp).coerceIn(240.dp, 500.dp)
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
                    .background(Brush.verticalGradient(listOf(shell.top, shell.mid, shell.bot)))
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
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    shellIdx = (shellIdx + 1) % shells.size
                                }
                                .padding(horizontal = 8.dp, vertical = 3.5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when (menuMode) {
                                    "COVER_FLOW" -> "Cover Flow"
                                    "QUEUE_LIST" -> "Up Next (${queue.size})"
                                    "SPECTRUM" -> "Live Spectrum"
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
                            "SPECTRUM" -> {
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    val bars = 16
                                    val gap = 3f
                                    val bw = ((size.width - gap * (bars - 1)) / bars).coerceAtLeast(2f)
                                    for (i in 0 until bars) {
                                        val v = envelope.history.getOrElse((i * 1.4f).toInt().coerceIn(0, 23)) { envelope.rms }
                                        val bh = (size.height * (0.14f + v * 0.86f)).coerceAtLeast(4f)
                                        val col = if (i % 2 == 0) Color(0xFF1D74F5) else Color(0xFF28B446)
                                        drawRoundRect(col, Offset(i * (bw + gap), size.height - bh), Size(bw, bh), CornerRadius(3f, 3f))
                                    }
                                }
                            }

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
                        .background(shell.wheelBg)
                        .border(2.2.dp, shell.wheelRing, CircleShape)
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
                        color = shell.wheelInk,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                menuMode = when (menuMode) {
                                    "NOW_PLAYING" -> "COVER_FLOW"
                                    "COVER_FLOW" -> "QUEUE_LIST"
                                    "QUEUE_LIST" -> "SPECTRUM"
                                    "SPECTRUM" -> "VOLUME"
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
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = shell.wheelInk, modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onNext()
                        },
                        modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp)
                    ) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = shell.wheelInk, modifier = Modifier.size(20.dp))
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
                            tint = shell.wheelInk,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(centerDiameter)
                            .clip(CircleShape)
                            .background(Brush.verticalGradient(listOf(shell.bot, shell.centerBg, shell.top)))
                            .border(2.dp, bezelInk, CircleShape)
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                if (menuMode == "COVER_FLOW" || menuMode == "QUEUE_LIST") {
                                    queue.getOrNull(wheelIndex)?.let { onSelectTrack(it) }
                                    menuMode = "NOW_PLAYING"
                                } else {
                                    menuMode = if (menuMode == "NOW_PLAYING") "SPECTRUM" else "NOW_PLAYING"
                                }
                            }
                    )
                }
            }
        }
    }
}

// =========================================================================
// 6. PURE AUDIOPHILE HI-FI VINYL TURNTABLE (BRUSHED PLATTER + REAL GROOVES)
// =========================================================================

@Composable
private fun VinylTurntableSkin(
    track: TrackEntity?,
    isPlaying: Boolean,
    playbackSpeed: Float,
    positionMs: Long,
    durationMs: Long,
    envelope: SkinAudioEnvelope,
    reducedMotion: Boolean,
    onTogglePlay: () -> Unit,
    onSpeedChange: (Float) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val activeSpin = rememberPersistentSpinAngle(
        isSpinning = isPlaying,
        reducedMotion = reducedMotion,
        degreesPerSecond = 112f * playbackSpeed.coerceIn(0.5f, 2f)
    )
    val playFrac = (positionMs.toFloat() / durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
    val tonearmAngle by animateFloatAsState(
        targetValue = if (isPlaying) 21f + playFrac * 15f else 3f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessLow),
        label = "audiophile_tonearm"
    )
    val sleevePop by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f + envelope.beat * 0.022f else 0.988f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 420f),
        label = "vinyl_sleeve_pop"
    )
    var useAlbumColorVinyl by AlbumVinylColorCache.useAlbumMatchedColor
    val albumVinylColor = rememberAlbumVinylPressingColor(track)

    OrngCard(containerColor = tokens.palette.surface) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Spacious Single-Row Vinyl Controls (Zero squishing or ellipsized "." buttons on any phone width!)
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
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (isPlaying) Color(0xFFCCFF00) else Color(0xFF6B655B))
                            .border(1.5.dp, tokens.palette.borderColor, CircleShape)
                    )
                    // 1-Tap Clean Vinyl Pressing Toggle (shows real color swatch!)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (useAlbumColorVinyl) albumVinylColor else Color(0xFF111111))
                            .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                            .bouncyClick { useAlbumColorVinyl = !useAlbumColorVinyl }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (useAlbumColorVinyl) Color(0xFFFFFBF0) else albumVinylColor)
                                .border(1.2.dp, Color(0xFF111111), CircleShape)
                        )
                        Text(
                            text = if (useAlbumColorVinyl) "COLOR LP" else "BLACK LP",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp
                            ),
                            color = if (useAlbumColorVinyl) {
                                AlbumArtPastelExtractor.ensureReadableInk(Color(0xFF111111), albumVinylColor)
                            } else {
                                Color(0xFFCCFF00)
                            },
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf(
                        Triple("33⅓", playbackSpeed in 0.92f..1.08f, 1.0f),
                        Triple("45", playbackSpeed in 1.25f..1.48f, 1.35f),
                        Triple("78", playbackSpeed > 1.55f, 1.65f)
                    ).forEachIndexed { idx, (lbl, sel, spd) ->
                        val activeBg = when (idx) {
                            0 -> Color(0xFFCCFF00)
                            1 -> Color(0xFFFFD84D)
                            else -> Color(0xFFFF9DE2)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) activeBg else tokens.palette.surface2)
                                .border(2.dp, if (sel) Color(0xFF111111) else tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                .bouncyClick { onSpeedChange(spd) }
                                .padding(horizontal = 9.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.sp
                                ),
                                color = if (sel) Color(0xFF111111) else tokens.palette.ink,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(276.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (tokens.palette.isDark) Color(0xFF15171F) else Color(0xFFF3EFE4))
                    .border(2.6.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
                    .padding(horizontal = 8.dp)
                    .bouncyClick { onTogglePlay() },
                contentAlignment = Alignment.Center
            ) {
                // Clean minimalist audiophile brushed plinth corner isolation mounts (no muddy fake wood!)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val pad = 12.dp.toPx()
                    val screwR = 3.2.dp.toPx()
                    val corners = listOf(
                        Offset(pad, pad),
                        Offset(size.width - pad, pad),
                        Offset(pad, size.height - pad),
                        Offset(size.width - pad, size.height - pad)
                    )
                    corners.forEach { pt ->
                        drawCircle(Color(0xFF111111), radius = screwR, center = pt)
                        drawCircle(Color(0xFFD6CFC2), radius = screwR * 0.45f, center = pt)
                    }
                }

                // Keep sleeve + vinyl locked inside a centered fixed-proportion assembly so on
                // tablets & wide screens the vinyl NEVER drifts away from the album cover!
                val discSize = minOf(maxWidth * 0.59f, maxHeight * 0.90f)
                val sleeveSize = discSize * 0.92f
                val assemblyWidth = minOf(maxWidth, discSize * 1.56f)

                Box(
                    modifier = Modifier
                        .width(assemblyWidth)
                        .height(discSize),
                    contentAlignment = Alignment.Center
                ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(discSize),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val r = size.minDimension * 0.495f
                        val c = Offset(size.width * 0.5f, size.height * 0.5f)
                        // Clean soft ambient shadow directly under the pure vinyl record (ZERO outer gray/beige platter ring!)
                        drawCircle(Color(0x38000000), radius = r * 0.985f, center = Offset(c.x + 3.dp.toPx(), c.y + 4.dp.toPx()))

                        // Pure Jet-Black OR Album-Cover-Color Collector Vinyl (edge-to-edge, zero side outline!)
                        drawStudioVinylDisc(
                            center = c,
                            radius = r * 0.985f,
                            spinDeg = activeSpin,
                            useAlbumColor = useAlbumColorVinyl,
                            albumVinylColor = albumVinylColor,
                            labelRingColor = if (useAlbumColorVinyl) Color(0xFFFFFBF0) else albumVinylColor
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(discSize * 0.37f)
                            .graphicsLayer { rotationZ = activeSpin }
                            .clip(CircleShape)
                            .border(2.2.dp, Color(0xFFFAF3EA), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        GenerativeAlbumCover(
                            track = track,
                            size = discSize * 0.37f,
                            cornerRadius = 100.dp,
                            modifier = Modifier.fillMaxSize()
                        )
                        // Brushed steel turntable center spindle
                        Box(
                            modifier = Modifier
                                .size(13.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEAE5DA))
                                .border(2.dp, Color(0xFF141317), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF141317))
                            )
                        }
                    }
                    // Precision Audiophile S-Shaped Tonearm + Counterweight + Headshell Finger Lift
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val r = size.minDimension * 0.48f
                        val pivot = Offset(size.width * 0.93f, size.height * 0.14f)
                        // Gimbal base ring
                        drawCircle(Color(0xFF111111), radius = 16.5f, center = pivot)
                        drawCircle(Color(0xFFDAD5C9), radius = 12.5f, center = pivot)
                        drawCircle(Color(0xFF111111), radius = 6f, center = pivot)
                        rotate(tonearmAngle, pivot = pivot) {
                            val counterTop = Offset(pivot.x + r * 0.04f, pivot.y - r * 0.17f)
                            val elbow = Offset(pivot.x - r * 0.08f, pivot.y + r * 0.54f)
                            val tip = Offset(pivot.x - r * 0.33f, pivot.y + r * 0.89f)
                            // Counterweight cylinder
                            drawLine(Color(0xFF232226), counterTop, pivot, strokeWidth = 11.5f, cap = StrokeCap.Round)
                            drawLine(Color(0xFFD6C28F), Offset(pivot.x + r * 0.02f, pivot.y - r * 0.09f), pivot, strokeWidth = 11.5f, cap = StrokeCap.Butt)
                            // Brushed silver tonearm tube
                            drawLine(Color(0xFF111111), pivot, elbow, strokeWidth = 8.2f, cap = StrokeCap.Round)
                            drawLine(Color(0xFFF3EFE3), pivot, elbow, strokeWidth = 5.4f, cap = StrokeCap.Round)
                            drawLine(Color(0xFF111111), elbow, tip, strokeWidth = 6.8f, cap = StrokeCap.Round)
                            drawLine(Color(0xFFF3EFE3), elbow, tip, strokeWidth = 4.2f, cap = StrokeCap.Round)
                            // Headshell + finger lift + warm cartridge
                            drawLine(
                                Color(0xFFDAD5C9),
                                Offset(tip.x + 4f, tip.y - 2f),
                                Offset(tip.x + 15f, tip.y - 8f),
                                strokeWidth = 2.6f,
                                cap = StrokeCap.Round
                            )
                            drawRoundRect(
                                color = Color(0xFF111111),
                                topLeft = Offset(tip.x - 11f, tip.y - 7f),
                                size = Size(22f, 15f),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                            drawRoundRect(
                                color = if (isPlaying) Color(0xFFFFB703) else Color(0xFFFF6B57),
                                topLeft = Offset(tip.x - 8.5f, tip.y - 4.5f),
                                size = Size(17f, 10f),
                                cornerRadius = CornerRadius(3f, 3f)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 4.dp)
                        .size(sleeveSize)
                        .graphicsLayer {
                            scaleX = sleevePop
                            scaleY = sleevePop
                        }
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
            }

            BrutalMillimeterFader(
                label = "ANALOG TEMPO CONTROL",
                valueText = String.format(Locale.US, "%.2fx", playbackSpeed),
                value = playbackSpeed.coerceIn(0.5f, 1.8f),
                valueRange = 0.5f..1.8f,
                onValueChange = onSpeedChange,
                accentColor = Color(0xFFCCFF00)
            )
        }
    }
}

// =========================================================================
// 7. TRANSLUCENT CASSETTE DECK (4 SHELL COLORS + LIVE SPOOL MASS + VU)
// =========================================================================

@Composable
private fun CassetteDeckSkin(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    envelope: SkinAudioEnvelope,
    reducedMotion: Boolean,
    onTogglePlay: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onRewind: () -> Unit,
    onFastForward: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    var shellIdx by remember { mutableIntStateOf(0) }
    val safeDur = durationMs.coerceAtLeast(1L)
    val frac = (positionMs.toFloat() / safeDur).coerceIn(0f, 1f)
    val tapeCounter = String.format(Locale.US, "%03d", ((positionMs / 1000L) % 1000L).toInt())
    val reelAngle = rememberPersistentSpinAngle(
        isSpinning = isPlaying,
        reducedMotion = reducedMotion,
        degreesPerSecond = 210f
    )
    val seed = AlbumArtPastelExtractor.hexToColor(track?.artSeedColorHex ?: "#C7B8FF", tokens.palette.accent2)
    val shellGradients = remember(seed) {
        listOf(
            listOf(seed.copy(alpha = 0.48f), Color(0xFF23252F).copy(alpha = 0.92f), seed.copy(alpha = 0.34f)),
            listOf(Color(0xFFCCFF00).copy(alpha = 0.52f), Color(0xFF1A2218).copy(alpha = 0.92f), Color(0xFF7CD4FF).copy(alpha = 0.40f)),
            listOf(Color(0xFFFF9248).copy(alpha = 0.56f), Color(0xFF2B1C14).copy(alpha = 0.92f), Color(0xFFFFD84D).copy(alpha = 0.42f)),
            listOf(Color(0xFFFF9DE2).copy(alpha = 0.52f), Color(0xFF261A2B).copy(alpha = 0.92f), Color(0xFFC7B8FF).copy(alpha = 0.45f))
        )
    }

    OrngCard(containerColor = tokens.palette.surface) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(shellGradients[shellIdx % shellGradients.size]))
                    .border(2.6.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
                    .padding(10.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color(0xFFFFFCF2))
                            .border(2.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                shellIdx = (shellIdx + 1) % shellGradients.size
                            }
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
                                text = "${track?.artist ?: "BOUNZE!"} · TYPE II CHROME · ${(frac * 100).toInt()}%",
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

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(82.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xCC111319))
                            .border(2.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(10.dp))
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
                            drawLine(Color(0xFFCCFF00), Offset(markerX, size.height * 0.25f), Offset(markerX, size.height * 0.75f), strokeWidth = 2.5.dp.toPx())

                            listOf(leftC, rightC).forEachIndexed { i, c ->
                                drawCircle(Color(0xFFF4F1E8), radius = 12.dp.toPx(), center = c)
                                drawCircle(Color(0xFF111111), radius = 12.dp.toPx(), center = c, style = Stroke(1.8.dp.toPx()))
                                val deg = (reelAngle * (1f + i * 0.14f)) % 360f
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
                            color = Color.White.copy(alpha = 0.92f),
                            maxLines = 1,
                            softWrap = false
                        )
                        Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFB5BAC6)).border(1.dp, Color(0xFF111111), CircleShape))
                    }
                }
            }

            AnalogVuNeedleMeter(
                leftLevel = if (isPlaying) envelope.leftVu else 0f,
                rightLevel = if (isPlaying) envelope.rightVu else 0f,
                isClipping = envelope.isClipping,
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

// =========================================================================
// 8. PORTABLE CD DISCMAN (3D HINGED LID + LIVE LASER TRACKING)
// =========================================================================

@Composable
private fun CdDiscmanSkin(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    envelope: SkinAudioEnvelope,
    reducedMotion: Boolean,
    onTogglePlay: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    var lidOpen by remember { mutableStateOf(false) }
    var espEnabled by remember { mutableStateOf(true) }
    val activeDeg = rememberPersistentSpinAngle(
        isSpinning = isPlaying && !lidOpen,
        reducedMotion = reducedMotion,
        degreesPerSecond = 150f
    )
    val playFrac = (positionMs.toFloat() / durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
    val lidRotationX by animateFloatAsState(
        targetValue = if (lidOpen) -112f else 0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessLow),
        label = "cd_lid_hinge"
    )
    val laserPulse by animateFloatAsState(
        targetValue = if (isPlaying && !lidOpen) 0.55f + envelope.beat * 0.45f else 0.14f,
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
                            .border(1.4.dp, tokens.palette.borderColor, CircleShape)
                    )
                    OrngPillBadge(
                        text = if (lidOpen) "LID OPEN" else if (espEnabled) "CD-DA · ESP 45S" else "CD-DA DIRECT",
                        bgColor = if (lidOpen) Color(0xFFFFD84D) else Color(0xFFC7B8FF),
                        contentColor = Color(0xFF111111),
                        useMono = true,
                        modifier = Modifier.clickable { espEnabled = !espEnabled }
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
                    .size(258.dp)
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
                            radius = 6f + envelope.treble * 3f,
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
                                        Color.White.copy(alpha = 0.28f),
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

// =========================================================================
// 9. HI-MD MINIDISC SKIN (SLIDING SHUTTER + LIVE OLED SPECTRUM)
// =========================================================================

@Composable
private fun MiniDiscSkin(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    envelope: SkinAudioEnvelope,
    onTogglePlay: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    var shutterOpen by remember { mutableStateOf(true) }
    val activeDeg = rememberPersistentSpinAngle(
        isSpinning = isPlaying,
        reducedMotion = false,
        degreesPerSecond = 165f
    )
    val shutterSlide by animateFloatAsState(
        targetValue = if (shutterOpen) 0.56f else 0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "md_shutter_slide"
    )
    val safeDur = durationMs.coerceAtLeast(1L)
    val progressFrac = (positionMs.toFloat() / safeDur).coerceIn(0f, 1f)

    OrngCard(containerColor = tokens.palette.surface) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(194.dp)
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
                    .border(2.6.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "HI-MD · ${track?.codec ?: "ATRAC"}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.5.sp),
                                    color = Color(0xFF8BE5C9),
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Canvas(modifier = Modifier.width(34.dp).height(10.dp)) {
                                    val cols = 6
                                    val cw = size.width / cols
                                    for (i in 0 until cols) {
                                        val v = envelope.history.getOrElse(i * 3) { envelope.rms }
                                        val bh = size.height * (if (isPlaying) (0.2f + v * 0.8f) else 0.15f)
                                        drawRect(Color(0xFFCCFF00), Offset(i * cw + 1f, size.height - bh), Size(cw - 2f, bh))
                                    }
                                }
                            }
                            Text(
                                track?.title ?: "MINIDISC READY",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                color = Color(0xFFD6FFF1),
                                maxLines = 1,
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
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                shutterOpen = !shutterOpen
                            },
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

// =========================================================================
// 10. COLLECTOR PHOTOBOOK SPREAD (UNPACKS DEDICATED CREDITS CLEANLY)
// =========================================================================

@Composable
private fun BookSpreadSkin(
    track: TrackEntity?,
    queue: List<TrackEntity>,
    activeLyricLine: String,
    onSelectTrack: (TrackEntity) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val credits = remember(track?.id, track?.linerNotes, track?.composer, track?.producer, track?.distributor) {
        track?.let { AudioImporter.parseStructuredCredits(it) }
    }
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
                            text = "ARTIST: ${credits?.albumArtist?.ifBlank { track?.artist } ?: "—"}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                            color = ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "COMP: ${credits?.composer?.ifBlank { "—" } ?: "—"}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.sp),
                            color = tokens.palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "PROD: ${credits?.producer?.ifBlank { "Studio Master" } ?: "—"}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.sp),
                            color = tokens.palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "LABEL: ${credits?.distributor?.ifBlank { "Independent" } ?: "—"}",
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
                                credits?.userNotes?.ifBlank {
                                    "\"${track?.title ?: "Edition"}\" — ${track?.genre?.ifBlank { "Hi-Res" } ?: "Hi-Res"} collector pressing."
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

// =========================================================================
// 11. EDITORIAL MUSEUM GALLERY SKIN (INTERACTIVE FRAME + LIVE SPECTRUM)
// =========================================================================

@Composable
private fun EditorialGallerySkin(
    track: TrackEntity?,
    isPlaying: Boolean,
    envelope: SkinAudioEnvelope,
    activeLyric: String,
    onTogglePlay: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    var frameMode by remember { mutableIntStateOf(0) }
    val pulse by animateFloatAsState(
        targetValue = if (isPlaying) 1f + envelope.beat * 0.03f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "editorial_pulse"
    )
    val frameBg = when (frameMode % 3) {
        1 -> Color(0xFF14151E)
        2 -> Color(0xFFFFF6DE)
        else -> tokens.palette.surface
    }
    val bannerAccent = when (frameMode % 3) {
        1 -> Color(0xFFFF9DE2)
        2 -> Color(0xFF7CD4FF)
        else -> Color(0xFFCCFF00)
    }

    OrngCard(containerColor = frameBg) {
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
                    .clickable { frameMode = (frameMode + 1) % 3 }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "EXHIBITION NO. ${track?.trackNumber ?: 1}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                    color = bannerAccent,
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
                Box(modifier = Modifier.size(198.dp).padding(end = 5.dp, bottom = 5.dp)) {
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
                        GenerativeAlbumCover(track, size = 198.dp, cornerRadius = 6.dp)
                    }
                }
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF111111))
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                val cols = 20
                val cw = size.width / cols
                for (i in 0 until cols) {
                    val v = envelope.history.getOrElse(i) { envelope.rms }
                    val w = (cw - 2f).coerceAtLeast(2f)
                    val h = size.height * (if (isPlaying) (0.25f + v * 0.75f) else 0.18f)
                    drawRect(bannerAccent, Offset(i * cw + 1f, size.height - h), Size(w, h))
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
