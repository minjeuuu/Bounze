package com.example.orng.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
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
import com.example.orng.lyrics.LrcParser
import com.example.ui.theme.LocalOrngTokens
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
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
    val clipboard = LocalClipboardManager.current
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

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
    var micPermissionDenied by remember { mutableStateOf(false) }
    var copiedFeedback by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var historySnapshot by remember { mutableStateOf(BounzeSongDetector.recentDetections) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micPermissionDenied = false
            selectedSource = DetectorAudioSource.MICROPHONE
            scanAttemptNonce++
        } else {
            micPermissionDenied = true
            statusMessage = "Microphone permission denied — switch to App / Radio mode or grant permission."
            phase = DetectorPhase.ERROR
        }
    }

    LaunchedEffect(copiedFeedback) {
        if (copiedFeedback) {
            kotlinx.coroutines.delay(1600L)
            copiedFeedback = false
        }
    }

    LaunchedEffect(selectedSource, scanAttemptNonce) {
        if (selectedSource == DetectorAudioSource.MICROPHONE && !BounzeSongDetector.hasMicrophonePermission(context)) {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return@LaunchedEffect
        }

        detectedResult = null
        captureProgress = 0f
        copiedFeedback = false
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
                    DetectorPhase.MATCHING -> "Matching constellation & live stream tags..."
                    DetectorPhase.ENRICHING -> "Loading 3000px cover art & synced lyrics..."
                    DetectorPhase.MATCHED -> "Exact song identified!"
                    DetectorPhase.NO_MATCH -> "Could not hear a recognizable song — tap Listen Again."
                    DetectorPhase.ERROR -> "Audio capture interrupted — tap Listen Again."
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
            historySnapshot = BounzeSongDetector.recentDetections
            phase = DetectorPhase.MATCHED
        } else if (phase != DetectorPhase.ERROR) {
            phase = DetectorPhase.NO_MATCH
        }
    }

    BounzeFullBleedDialog(
        onDismissRequest = onDismiss,
        compactCardMaxWidth = 620.dp
    ) {
        BackHandler(enabled = true) { onDismiss() }

        OrngBackdrop(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                ) {
                    // Zero-Crop Full-Bleed Header extending seamlessly behind status bar & display cutout
                    Box(modifier = Modifier.fillMaxWidth().coachAnchor("coach_radar_header")) {
                        BrutalModalTopHeader(
                            title = "SONG DETECTOR",
                            subtitle = "ACOUSTIC FINGERPRINT + LIVE ICY RECOGNIZER",
                            headerBg = Color(0xFFCCFF00),
                            onClose = onDismiss,
                            trailingAction = if (historySnapshot.isNotEmpty()) {
                                {
                                    BrutalMechanicalButton(
                                        onClick = {
                                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                            showHistory = !showHistory
                                        },
                                        containerColor = if (showHistory) Color(0xFF7CD4FF) else Color(0xFF111111),
                                        shadowOffset = 2.dp,
                                        cornerRadius = 9.dp,
                                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 7.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.History,
                                                contentDescription = "Detection History",
                                                tint = if (showHistory) Color(0xFF111111) else Color(0xFFCCFF00),
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "${historySnapshot.size}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Black
                                                ),
                                                color = if (showHistory) Color(0xFF111111) else Color(0xFFCCFF00)
                                            )
                                        }
                                    }
                                }
                            } else null
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .brutalElasticOverscroll()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .padding(bottom = navBottomInset + 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Active Radio / Stream Source Context Pill + Bounzy Radio Tuner Companion
                        Row(
                            modifier = Modifier.fillMaxWidth().coachAnchor("coach_radar_mascot"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            InteractiveBounzyBuddy(
                                defaultMood = BounzyMood.RADIO_TUNER,
                                size = 54.dp
                            )
                        }
                        if (activeRadioStationName.isNotBlank() || !activeStreamUrl.isNullOrBlank()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF14151E))
                                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Radio, contentDescription = null, tint = Color(0xFFCCFF00), modifier = Modifier.size(16.dp))
                                Text(
                                    text = "LIVE SOURCE: ${activeRadioStationName.ifBlank { "STREAMING AUDIO" }.uppercase(Locale.US)}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 9.5.sp
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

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

                        // Shazam-Style Animated Sonar Radar Stage with Live Progress Gauge
                        val isListening = phase == DetectorPhase.CAPTURING_AUDIO ||
                            phase == DetectorPhase.FINGERPRINTING ||
                            phase == DetectorPhase.MATCHING ||
                            phase == DetectorPhase.ENRICHING

                        ShazamBrutalRadarCanvas(
                            isListening = isListening,
                            level = liveLevel,
                            progress = captureProgress,
                            phase = phase,
                            onTapRadar = {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                scanAttemptNonce++
                            }
                        )

                        // Live Phase Pill & Status Text
                        OrngPillBadge(
                            text = if (phase == DetectorPhase.CAPTURING_AUDIO) {
                                "${phase.label} (${(captureProgress * 100).roundToInt()}%)"
                            } else {
                                phase.label
                            },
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

                        if (micPermissionDenied && selectedSource == DetectorAudioSource.MICROPHONE) {
                            BrutalMechanicalButton(
                                onClick = {
                                    runCatching {
                                        val intent = Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.fromParts("package", context.packageName, null)
                                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        context.startActivity(intent)
                                    }
                                },
                                containerColor = Color(0xFF7CD4FF),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.Settings, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "OPEN APP PERMISSIONS",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                        color = Color(0xFF111111)
                                    )
                                }
                            }
                        }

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
                                                    .size(88.dp)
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

                                        // Acoustic Fingerprint Telemetry + Structured Metadata Badges
                                        val metaBadges = buildList {
                                            result.fingerprint?.let { fp ->
                                                if (fp.estimatedBpm > 0) add("${fp.estimatedBpm} BPM")
                                                if (fp.estimatedKey.isNotBlank()) add("KEY: ${fp.estimatedKey.uppercase(Locale.US)}")
                                            }
                                            if (result.matchedLocalTrackId != null) add("IN OFFLINE LIBRARY")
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
                                                    OrngPillBadge(
                                                        text = badge,
                                                        bgColor = if (badge == "IN OFFLINE LIBRARY") Color(0xFF8CFF9B) else tokens.palette.surface2,
                                                        useMono = true
                                                    )
                                                }
                                            }
                                        }

                                        // Live Synced Lyrics Snippet Preview inside Result Card
                                        val previewLines = remember(result.syncedLyrics?.lrcText) {
                                            result.syncedLyrics?.lrcText
                                                ?.let { LrcParser.parse(it).lines.take(3).map { l -> l.text } }
                                                .orEmpty()
                                        }
                                        if (previewLines.isNotEmpty()) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(Color(0xFF14151E))
                                                    .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                                    .padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Text(
                                                    text = "MATCHED LYRICS PREVIEW",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = tokens.monoFont,
                                                        fontWeight = FontWeight.Black,
                                                        fontSize = 8.5.sp
                                                    ),
                                                    color = Color(0xFF7CD4FF)
                                                )
                                                previewLines.forEach { line ->
                                                    Text(
                                                        text = line,
                                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                        color = Color.White,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }

                                        // Action Buttons: Play Song · Open Lyrics · Copy Info
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            BrutalMechanicalButton(
                                                onClick = { onPlayDetectedSong(result) },
                                                containerColor = Color(0xFFCCFF00),
                                                modifier = Modifier.weight(1.1f),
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

                                            BrutalMechanicalButton(
                                                onClick = {
                                                    val copyStr = buildString {
                                                        append("${result.title} — ${result.artist}")
                                                        if (result.album.isNotBlank()) append(" (${result.album})")
                                                        if (result.isrc.isNotBlank()) append(" · ISRC: ${result.isrc}")
                                                    }
                                                    clipboard.setText(AnnotatedString(copyStr))
                                                    copiedFeedback = true
                                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                },
                                                containerColor = Color(0xFFFFD84D),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (copiedFeedback) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                                    contentDescription = "Copy Song Info",
                                                    tint = Color(0xFF111111),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        BrutalMechanicalButton(
                                            onClick = { scanAttemptNonce++ },
                                            containerColor = tokens.palette.surface2,
                                            modifier = Modifier.fillMaxWidth(),
                                            contentPadding = PaddingValues(vertical = 10.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = tokens.palette.ink, modifier = Modifier.size(16.dp))
                                                Text(
                                                    text = "LISTEN FOR NEXT SONG",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                                    color = tokens.palette.ink
                                                )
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

                        // Session Detection History Drawer
                        AnimatedVisibility(
                            visible = showHistory && historySnapshot.isNotEmpty(),
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(tokens.palette.surface)
                                    .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(16.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "RECENT DETECTIONS (${historySnapshot.size})",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                        color = tokens.palette.ink
                                    )
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFFFF6B6B))
                                            .clickable {
                                                BounzeSongDetector.clearHistory()
                                                historySnapshot = emptyList()
                                                showHistory = false
                                            }
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear", tint = Color(0xFF111111), modifier = Modifier.size(14.dp))
                                        Text("CLEAR", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.5.sp), color = Color(0xFF111111))
                                    }
                                }

                                historySnapshot.forEach { item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(tokens.palette.surface2)
                                            .border(1.6.dp, tokens.palette.ink, RoundedCornerShape(11.dp))
                                            .clickable {
                                                detectedResult = item
                                                phase = DetectorPhase.MATCHED
                                                statusMessage = "Loaded from session history"
                                            }
                                            .padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color(0xFF14151E))
                                                .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(8.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (item.artworkUrl.isNotBlank()) {
                                                AsyncImage(
                                                    model = item.artworkUrl,
                                                    contentDescription = item.title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Icon(Icons.Rounded.Album, contentDescription = null, tint = Color(0xFFCCFF00), modifier = Modifier.size(20.dp))
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                                color = tokens.palette.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = item.artist,
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                                color = tokens.palette.inkMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(7.dp))
                                                .background(Color(0xFFCCFF00))
                                                .border(1.4.dp, Color(0xFF111111), RoundedCornerShape(7.dp))
                                                .clickable { onPlayDetectedSong(item) }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text("PLAY", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp), color = Color(0xFF111111))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                BounzeCoachMarkOverlay(
                    screenId = "song_detector",
                    steps = BounzeCoachMarkStore.songDetectorSteps
                )
            }
        }
    }
}

@Composable
private fun ShazamBrutalRadarCanvas(
    isListening: Boolean,
    level: Float,
    progress: Float,
    phase: DetectorPhase,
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
    val smoothProgress by animateFloatAsState(
        targetValue = when {
            phase == DetectorPhase.MATCHED -> 1f
            phase == DetectorPhase.CAPTURING_AUDIO -> progress.coerceIn(0f, 1f)
            isListening -> 1f
            else -> 0f
        },
        animationSpec = tween(180),
        label = "radar_progress_arc"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(218.dp)
                .clickable(onClick = onTapRadar),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val maxR = size.minDimension * 0.48f

                if (isListening) {
                    for (i in 0..2) {
                        val phaseOffset = (ringExpand + i * 0.33f) % 1f
                        val r = maxR * (0.42f + phaseOffset * 0.58f)
                        val alpha = (1f - phaseOffset).coerceIn(0f, 1f) * 0.55f
                        drawCircle(
                            color = Color(0xFFCCFF00).copy(alpha = alpha),
                            radius = r,
                            center = Offset(cx, cy),
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }
                }

                // Hard shadow + main Neo-Brutalist radar disc
                val coreR = maxR * (0.48f + smoothLevel * 0.09f)
                drawCircle(Color(0xFF111111), coreR, Offset(cx + 5.dp.toPx(), cy + 5.dp.toPx()))
                drawCircle(Color(0xFF14151E), coreR, Offset(cx, cy))
                drawCircle(Color(0xFF2F3447), coreR, Offset(cx, cy), style = Stroke(width = 3.dp.toPx()))

                // Capture Progress Arc around outer rim of radar disc
                if (smoothProgress > 0.01f) {
                    drawArc(
                        color = Color(0xFFCCFF00),
                        startAngle = -90f,
                        sweepAngle = 360f * smoothProgress,
                        useCenter = false,
                        topLeft = Offset(cx - coreR, cy - coreR),
                        size = Size(coreR * 2f, coreR * 2f),
                        style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Rotating scanner arc
                if (isListening) {
                    rotate(spin, Offset(cx, cy)) {
                        drawArc(
                            color = Color(0xFFFF9DE2),
                            startAngle = 0f,
                            sweepAngle = 78f,
                            useCenter = false,
                            topLeft = Offset(cx - coreR * 0.80f, cy - coreR * 0.80f),
                            size = Size(coreR * 1.60f, coreR * 1.60f),
                            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(74.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFCCFF00))
                    .border(2.6.dp, Color(0xFF111111), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Hearing,
                    contentDescription = "Listen",
                    tint = Color(0xFF111111),
                    modifier = Modifier.size(36.dp)
                )
            }
        }

        // 28-Bar Real Live Audio Spectrum Ribbon (driven by real 32-band FFT + mic reactivity)
        val liveTelemetry by com.example.orng.audio.AudioAnalysisBus.telemetry.collectAsState()
        val liveBins = liveTelemetry.fftBins
        Canvas(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .height(30.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(Color(0xFF14151E))
                .border(2.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            val bars = 28
            val gap = 2.4.dp.toPx()
            val bw = ((size.width - gap * (bars - 1)) / bars).coerceAtLeast(2f)
            val hasRealFft = liveBins.size >= bars && liveBins.any { it > 0.01f }
            for (i in 0 until bars) {
                val wave = if (isListening) {
                    if (hasRealFft) {
                        val binVal = liveBins[i].coerceIn(0f, 1f)
                        (0.14f + binVal * 0.86f * (0.45f + smoothLevel * 0.75f)).coerceIn(0.14f, 1f)
                    } else {
                        (0.20f + 0.80f * abs(sin((spin * PI / 90.0) + i * 0.52)).toFloat() * smoothLevel).coerceIn(0.15f, 1f)
                    }
                } else {
                    0.16f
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
