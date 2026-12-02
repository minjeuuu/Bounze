package com.example.orng.ui

import android.Manifest
import android.view.HapticFeedbackConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.audio.AudioPcmTapBus
import com.example.orng.audio.BounzeSongDetector
import com.example.orng.audio.DetectedSongResult
import com.example.orng.audio.DetectorAudioSource
import com.example.orng.audio.DetectorPhase
import com.example.orng.data.TrackEntity
import com.example.ui.theme.LocalOrngTokens
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BounzeSongDetectorModal(
    isOpen: Boolean,
    activeStreamUrl: String? = null,
    activeRadioStationName: String = "",
    localTracks: List<TrackEntity> = emptyList(),
    onPlayDetectedSong: (DetectedSongResult) -> Unit,
    onOpenDetectedLyrics: (DetectedSongResult) -> Unit,
    onDismiss: () -> Unit
) {
    if (!isOpen) return

    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val view = LocalView.current

    val initialSource = remember(activeStreamUrl) {
        if (!activeStreamUrl.isNullOrBlank() || AudioPcmTapBus.hasRecentSignal()) {
            DetectorAudioSource.INTERNAL_STREAM
        } else {
            DetectorAudioSource.MICROPHONE
        }
    }

    var selectedSource by remember { mutableStateOf(initialSource) }
    var phase by remember { mutableStateOf(DetectorPhase.CAPTURING_AUDIO) }
    var captureProgress by remember { mutableFloatStateOf(0f) }
    var liveLevel by remember { mutableFloatStateOf(0.25f) }
    var detectedResult by remember { mutableStateOf<DetectedSongResult?>(null) }
    var statusMessage by remember { mutableStateOf("Listening to audio signature...") }
    var scanAttemptNonce by remember { mutableIntStateOf(0) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            selectedSource = DetectorAudioSource.MICROPHONE
            scanAttemptNonce++
        } else {
            statusMessage = "Microphone permission denied — switch to Playing Audio / Radio mode."
            phase = DetectorPhase.ERROR
        }
    }

    LaunchedEffect(selectedSource, scanAttemptNonce) {
        if (selectedSource == DetectorAudioSource.MICROPHONE && !BounzeSongDetector.hasMicrophonePermission(context)) {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return@LaunchedEffect
        }

        detectedResult = null
        captureProgress = 0f
        phase = DetectorPhase.CAPTURING_AUDIO
        statusMessage = if (selectedSource == DetectorAudioSource.INTERNAL_STREAM) {
            "Sampling internal playback stream..."
        } else {
            "Listening through device microphone..."
        }

        val found = BounzeSongDetector.identifySong(
            context = context,
            source = selectedSource,
            activeStreamUrl = activeStreamUrl,
            activeRadioStationName = activeRadioStationName,
            localTracks = localTracks,
            onPhaseChange = { nextPhase ->
                phase = nextPhase
                statusMessage = when (nextPhase) {
                    DetectorPhase.CAPTURING_AUDIO -> "Capturing 6-second acoustic sample..."
                    DetectorPhase.FINGERPRINTING -> "Mapping time-frequency spectral peaks..."
                    DetectorPhase.MATCHING -> "Matching fingerprint & live stream tags..."
                    DetectorPhase.ENRICHING -> "Loading 3000px cover art & synced lyrics..."
                    DetectorPhase.MATCHED -> "Exact song identified!"
                    DetectorPhase.NO_MATCH -> "Could not hear a recognizable song — tap Try Again."
                    DetectorPhase.ERROR -> "Audio capture interrupted — tap Try Again."
                    DetectorPhase.IDLE -> "Tap radar to identify song"
                }
            },
            onLevelUpdate = { prog, lvl ->
                captureProgress = prog
                liveLevel = lvl
            }
        )

        if (found != null) {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            detectedResult = found
            phase = DetectorPhase.MATCHED
        } else if (phase != DetectorPhase.ERROR) {
            phase = DetectorPhase.NO_MATCH
        }
    }

    BounzeFullBleedDialog(onDismissRequest = onDismiss) {
        OrngBackdrop(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Edge-to-edge Neo-Brutalist Header
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFCCFF00))
                        .statusBarsPadding()
                        .displayCutoutPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NeoBrutalCircleButton(
                            onClick = onDismiss,
                            bgColor = Color(0xFF111111),
                            size = 42.dp
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color(0xFFCCFF00), modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SONG DETECTOR",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color(0xFF111111)
                            )
                            Text(
                                text = "ACOUSTIC FINGERPRINT + LIVE ICY RECOGNIZER",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color(0xFF282433)
                            )
                        }
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(2.6.dp).background(Color(0xFF111111)))
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .navigationBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Audio Source Switcher Pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DetectorAudioSource.entries.forEach { src ->
                            val selected = selectedSource == src
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) Color(0xFF111111) else tokens.palette.surface)
                                    .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
                                    .clickable {
                                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                        selectedSource = src
                                        scanAttemptNonce++
                                    }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (src == DetectorAudioSource.INTERNAL_STREAM) Icons.Rounded.Headphones else Icons.Rounded.Mic,
                                    contentDescription = null,
                                    tint = if (selected) Color(0xFFCCFF00) else tokens.palette.ink,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (src == DetectorAudioSource.INTERNAL_STREAM) "APP / RADIO" else "MICROPHONE",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 10.sp
                                    ),
                                    color = if (selected) Color(0xFFCCFF00) else tokens.palette.ink,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Shazam-Style Animated Sonar Radar Stage
                    val isListening = phase == DetectorPhase.CAPTURING_AUDIO ||
                        phase == DetectorPhase.FINGERPRINTING ||
                        phase == DetectorPhase.MATCHING ||
                        phase == DetectorPhase.ENRICHING

                    ShazamBrutalRadarCanvas(
                        isListening = isListening,
                        level = liveLevel,
                        progress = captureProgress,
                        onTapRadar = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            scanAttemptNonce++
                        }
                    )

                    // Live Phase Pill & Status Text
                    OrngPillBadge(
                        text = phase.label,
                        bgColor = when (phase) {
                            DetectorPhase.MATCHED -> Color(0xFFCCFF00)
                            DetectorPhase.NO_MATCH, DetectorPhase.ERROR -> Color(0xFFFF6B57)
                            else -> Color(0xFF7CD4FF)
                        },
                        contentColor = Color(0xFF111111),
                        useMono = true
                    )

                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.palette.ink,
                        textAlign = TextAlign.Center
                    )

                    // Identified Song Result Card
                    AnimatedContent(
                        targetState = detectedResult,
                        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                        label = "detected_song_card"
                    ) { result ->
                        if (result != null) {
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
                                        .background(tokens.palette.surface)
                                        .border(2.6.dp, tokens.palette.ink, RoundedCornerShape(18.dp))
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(84.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color(0xFF14151E))
                                                .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(12.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (result.artworkUrl.isNotBlank()) {
                                                AsyncImage(
                                                    model = result.artworkUrl,
                                                    contentDescription = result.title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Icon(Icons.Rounded.Album, contentDescription = null, tint = Color(0xFFCCFF00), modifier = Modifier.size(38.dp))
                                            }
                                        }

                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            OrngPillBadge(
                                                text = "${result.confidencePercent}% MATCH · ${result.matchSource.uppercase(Locale.US)}",
                                                bgColor = Color(0xFFCCFF00),
                                                contentColor = Color(0xFF111111),
                                                useMono = true
                                            )
                                            Text(
                                                text = result.title,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontFamily = tokens.displayFont,
                                                    fontWeight = FontWeight.Black
                                                ),
                                                color = tokens.palette.ink,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = result.artist,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                color = tokens.palette.inkMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${result.album} · ${result.releaseYear}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                                color = tokens.palette.inkMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    // Structured Metadata Badges (ISRC, Label, Composer, Producer)
                                    val metaBadges = buildList {
                                        if (result.isrc.isNotBlank()) add("ISRC: ${result.isrc}")
                                        if (result.label.isNotBlank()) add("LABEL: ${result.label}")
                                        if (result.composer.isNotBlank()) add("COMPOSER: ${result.composer}")
                                        if (result.producer.isNotBlank()) add("PRODUCER: ${result.producer}")
                                    }
                                    if (metaBadges.isNotEmpty()) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            metaBadges.forEach { badge ->
                                                OrngPillBadge(text = badge, bgColor = tokens.palette.surface2, useMono = true)
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        BrutalMechanicalButton(
                                            onClick = { onPlayDetectedSong(result) },
                                            containerColor = Color(0xFFCCFF00),
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(vertical = 11.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                                                Text("PLAY SONG", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                                            }
                                        }

                                        if (result.syncedLyrics != null) {
                                            BrutalMechanicalButton(
                                                onClick = { onOpenDetectedLyrics(result) },
                                                containerColor = Color(0xFF7CD4FF),
                                                modifier = Modifier.weight(1f),
                                                contentPadding = PaddingValues(vertical = 11.dp)
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                    Icon(Icons.Rounded.Lyrics, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                                                    Text("LYRICS", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else if (!isListening) {
                            BrutalMechanicalButton(
                                onClick = { scanAttemptNonce++ },
                                containerColor = Color(0xFFFFD84D),
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(vertical = 12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                                    Text("LISTEN AGAIN", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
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
private fun ShazamBrutalRadarCanvas(
    isListening: Boolean,
    level: Float,
    progress: Float,
    onTapRadar: () -> Unit
) {
    val inf = rememberInfiniteTransition(label = "shazam_radar")
    val ringExpand by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "radar_ring"
    )
    val spin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "radar_spin"
    )
    val smoothLevel by animateFloatAsState(
        targetValue = if (isListening) level.coerceIn(0.1f, 1f) else 0.12f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "radar_level"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(210.dp)
                .clickable(onClick = onTapRadar),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val maxR = size.minDimension * 0.48f

                if (isListening) {
                    for (i in 0..2) {
                        val phase = (ringExpand + i * 0.33f) % 1f
                        val r = maxR * (0.42f + phase * 0.58f)
                        val alpha = (1f - phase).coerceIn(0f, 1f) * 0.55f
                        drawCircle(
                            color = Color(0xFFCCFF00).copy(alpha = alpha),
                            radius = r,
                            center = Offset(cx, cy),
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }
                }

                // Hard shadow + main Neo-Brutalist radar disc
                val coreR = maxR * (0.46f + smoothLevel * 0.10f)
                drawCircle(Color(0xFF111111), coreR, Offset(cx + 5.dp.toPx(), cy + 5.dp.toPx()))
                drawCircle(Color(0xFF14151E), coreR, Offset(cx, cy))
                drawCircle(Color(0xFFCCFF00), coreR, Offset(cx, cy), style = Stroke(width = 3.dp.toPx()))

                // Rotating scanner arc
                if (isListening) {
                    rotate(spin, Offset(cx, cy)) {
                        drawArc(
                            color = Color(0xFFFF9DE2),
                            startAngle = 0f,
                            sweepAngle = 75f,
                            useCenter = false,
                            topLeft = Offset(cx - coreR * 0.82f, cy - coreR * 0.82f),
                            size = Size(coreR * 1.64f, coreR * 1.64f),
                            style = Stroke(width = 4.dp.toPx())
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFCCFF00))
                    .border(2.6.dp, Color(0xFF111111), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = "Listen",
                    tint = Color(0xFF111111),
                    modifier = Modifier.size(36.dp)
                )
            }
        }

        // 24-Bar Live Audio Spectrum Ribbon
        Canvas(
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .height(26.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF14151E))
                .border(2.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            val bars = 24
            val gap = 2.5.dp.toPx()
            val bw = ((size.width - gap * (bars - 1)) / bars).coerceAtLeast(2f)
            for (i in 0 until bars) {
                val wave = if (isListening) {
                    (0.22f + 0.78f * abs(sin((spin * PI / 90.0) + i * 0.55)).toFloat() * smoothLevel).coerceIn(0.15f, 1f)
                } else {
                    0.18f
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
}
