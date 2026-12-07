package com.example.orng.ui

import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.audio.AudioTelemetry
import com.example.orng.data.LyricsEntity
import com.example.orng.data.TrackEntity
import com.example.orng.lyrics.LiveVocalSyncSnapshot
import com.example.orng.lyrics.LiveVocalSyncTracker
import com.example.orng.lyrics.LrcParser
import com.example.orng.lyrics.LyricLine
import com.example.orng.lyrics.LyricsFetchStatus
import com.example.orng.lyrics.LyricsProvider
import com.example.orng.lyrics.LyricsTranslator
import com.example.orng.lyrics.ParsedLyrics
import com.example.orng.lyrics.TimedLyricLinePlan
import com.example.orng.lyrics.VocalFrameState
import com.example.orng.lyrics.VocalSyncLyricsEngine
import com.example.orng.lyrics.VoiceSyncGranularity
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.Locale

/**
 * Neo-Brutalist Synced Lyrics, Karaoke & Live Audio-to-Lyrics Studio:
 * Solid opaque status-bar-padded header (zero scroll-cropping behind top buttons).
 * low-latency active line sync wired directly to `LiveVocalSyncTracker.recommendedGlobalOffsetMs`
 *   and `LrcParser.activeLineIndex(...)` so delayed LRCs and soft ballad entries lock immediately.
 * High-contrast Acid Lime active karaoke cards with syllable/word sweep & tri-line badges
 *   (Original Script / Baybayin / Pronunciation + Translation).
 * Built-in live vocal detector (SpeechRecognizer) to transcribe & timestamp lyrics directly from audio.
 * Full-bleed edge-to-edge Manual Search modal (zero floating dialogs).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LyricsAndStudioScreen(
    track: TrackEntity?,
    lyricsEntity: LyricsEntity?,
    positionMs: Long,
    isPlaying: Boolean,
    preferredProviderId: String = LyricsProvider.AUTO.id,
    fetchStatus: LyricsFetchStatus = LyricsFetchStatus(),
    audioTelemetry: AudioTelemetry = AudioTelemetry(),
    onSelectProviderAndFetch: (TrackEntity, LyricsProvider, String?, String?) -> Unit = { _, _, _, _ -> },
    onTogglePlay: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onNudgeOffset: (String, Long) -> Unit,
    onSaveLyrics: (String, String, Long) -> Unit,
    onExportLrc: (String) -> Unit,
    onExportLyricCard: (List<String>) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var mode by remember { mutableStateOf("VIEW") } // VIEW, STUDIO, CARD
    var showTranslation by remember { mutableStateOf(true) }
    var voiceSyncEnabled by remember { mutableStateOf(true) }
    var syncGranularity by remember { mutableStateOf(VoiceSyncGranularity.SYLLABLE) }
    var showManualSearch by remember { mutableStateOf(false) }
    var selectedProvider by remember(preferredProviderId) {
        mutableStateOf(LyricsProvider.byId(preferredProviderId))
    }

    // Live Audio-to-Lyrics SpeechRecognizer State
    var isListeningAudio by remember { mutableStateOf(false) }
    var liveDetectedPreview by remember { mutableStateOf("") }
    val latestPositionMs by rememberUpdatedState(positionMs)
    val latestTrack by rememberUpdatedState(track)
    val latestLyricsText by rememberUpdatedState(lyricsEntity?.lrcText.orEmpty())
    val latestOffsetMs by rememberUpdatedState(lyricsEntity?.offsetMs ?: 0L)

    val speechRecognizer = remember(context) {
        runCatching {
            if (SpeechRecognizer.isRecognitionAvailable(context)) {
                SpeechRecognizer.createSpeechRecognizer(context)
            } else null
        }.getOrNull()
    }

    DisposableEffect(speechRecognizer) {
        onDispose {
            runCatching {
                speechRecognizer?.stopListening()
                speechRecognizer?.destroy()
            }
        }
    }

    fun formatSpeechError(errorCode: Int): String = when (errorCode) {
        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error | check mic access"
        SpeechRecognizer.ERROR_CLIENT -> "Speech client busy | tap Detect Audio again"
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Grant microphone permission to detect lyrics from audio"
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout | check connection or try offline speech"
        SpeechRecognizer.ERROR_NO_MATCH -> "No clear vocals matched | tap Detect Audio to retry"
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer busy | wait a second and retry"
        SpeechRecognizer.ERROR_SERVER -> "Speech server unavailable | retry shortly"
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out | tap Detect Audio when vocals start"
        else -> "No clear vocals detected | tap Detect Audio to retry"
    }

    fun startAudioLyricsCapture() {
        val sr = speechRecognizer ?: run {
            liveDetectedPreview = "Speech recognition unavailable on this device"
            return
        }
        val activeTrack = latestTrack ?: return
        isListeningAudio = true
        liveDetectedPreview = "Listening to vocals..."
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                liveDetectedPreview = "Mic armed | sing or play vocals..."
            }
            override fun onBeginningOfSpeech() {
                liveDetectedPreview = "Vocal speech detected..."
            }
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                liveDetectedPreview = "Processing lyric line..."
            }
            override fun onError(error: Int) {
                isListeningAudio = false
                liveDetectedPreview = formatSpeechError(error)
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!partial.isNullOrBlank()) {
                    liveDetectedPreview = partial
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
            override fun onResults(results: Bundle?) {
                isListeningAudio = false
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim()
                if (!spoken.isNullOrBlank()) {
                    val ts = LrcParser.formatTimestamp(latestPositionMs)
                    val appended = buildString {
                        if (latestLyricsText.isNotBlank()) {
                            append(latestLyricsText.trimEnd())
                            append('\n')
                        }
                        append("[$ts]$spoken")
                    }
                    onSaveLyrics(activeTrack.id, appended, latestOffsetMs)
                    liveDetectedPreview = "Stamped: [$ts] $spoken"
                } else {
                    liveDetectedPreview = "Could not transcribe | try closer to speaker"
                }
            }
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
        }
        runCatching { sr.startListening(intent) }.onFailure {
            isListeningAudio = false
            liveDetectedPreview = "Grant microphone permission to detect lyrics from audio"
        }
    }

    fun stopAudioLyricsCapture() {
        isListeningAudio = false
        runCatching { speechRecognizer?.stopListening() }
    }

    val parsed = remember(lyricsEntity?.lrcText, lyricsEntity?.translationText) {
        LrcParser.parse(lyricsEntity?.lrcText.orEmpty(), lyricsEntity?.translationText.orEmpty())
    }
    val offsetMs = lyricsEntity?.offsetMs ?: 0L

    val isTrustedLocalLrc = (lyricsEntity?.isTrustedLocal == true) ||
        ((track?.isLocalFile == true) && lyricsEntity != null && !lyricsEntity.source.equals("ONLINE", ignoreCase = true))

    var localScanFoundShift by remember(track?.id) { mutableStateOf(false) }

    val scanContext = androidx.compose.ui.platform.LocalContext.current
    val vocalTracker = remember(track?.id) { LiveVocalSyncTracker() }
    LaunchedEffect(track?.id, parsed, offsetMs, isTrustedLocalLrc) {
        vocalTracker.reset()
        localScanFoundShift = false
        if (parsed.isSynced && track != null) {
            if (offsetMs != 0L) {
                vocalTracker.applyPreScannedLocalOffset(0L, isSignificantLock = true)
            } else {
                val scan = com.example.orng.lyrics.LocalTrackVocalOffsetScanner.scanExactOffset(
                    context = scanContext,
                    trackId = track.id,
                    uriString = track.uriString,
                    parsedLyrics = parsed
                )
                val decisiveForLocal = scan != null && scan.isSignificantShift &&
                    kotlin.math.abs(scan.offsetMs) >= 450L &&
                    scan.peakScore >= 0.30f &&
                    (scan.peakScore - scan.zeroScore) >= 0.08f
                val acceptShift = scan != null && (if (isTrustedLocalLrc) decisiveForLocal else scan.isSignificantShift)
                if (acceptShift && scan != null) {
                    localScanFoundShift = true
                    vocalTracker.applyPreScannedLocalOffset(scan.offsetMs, isSignificantLock = true)
                } else {
                    vocalTracker.applyPreScannedLocalOffset(0L, isSignificantLock = true)
                }
            }
        }
    }

    var syncSnapshot by remember(track?.id) { mutableStateOf(LiveVocalSyncSnapshot()) }
    var activeIdx by remember(track?.id) { mutableIntStateOf(-1) }

    val linePlans = remember(parsed) {
        if (!parsed.isSynced || parsed.lines.isEmpty()) emptyList()
        else parsed.lines.mapIndexed { idx, line ->
            val nextStart = parsed.lines.getOrNull(idx + 1)?.timestampMs ?: (line.timestampMs + 4_500L)
            VocalSyncLyricsEngine.buildLinePlan(idx, line, nextStart)
        }
    }

    // Immediate reactive sync pass on seek/pause/lyrics change
    LaunchedEffect(parsed, linePlans, offsetMs, isPlaying, voiceSyncEnabled, track?.id, isTrustedLocalLrc, localScanFoundShift) {
        if (!isPlaying || !parsed.isSynced) {
            val allowAuto = voiceSyncEnabled && offsetMs == 0L && (!isTrustedLocalLrc || localScanFoundShift)
            val autoOff = if (allowAuto) syncSnapshot.recommendedGlobalOffsetMs else 0L
            val currentIdx = LrcParser.activeLineIndex(
                parsed = parsed,
                positionMs = latestPositionMs,
                userOffsetMs = offsetMs,
                autoOffsetMs = autoOff
            )
            val activePlan = linePlans.getOrNull(currentIdx)
            val syncedPos = (latestPositionMs + offsetMs + parsed.embeddedOffsetMs).coerceAtLeast(0L)
            val snap = vocalTracker.step(
                plan = activePlan,
                positionMs = syncedPos,
                telemetry = com.example.orng.audio.AudioAnalysisBus.telemetry.value,
                isPlaying = isPlaying,
                voiceSyncEnabled = voiceSyncEnabled,
                parsedLyrics = parsed,
                allowAutoGlobalOffset = allowAuto,
                appliedAutoOffsetMs = autoOff
            )
            syncSnapshot = snap
            activeIdx = LrcParser.activeLineIndex(
                parsed = parsed,
                positionMs = latestPositionMs,
                userOffsetMs = offsetMs,
                autoOffsetMs = if (allowAuto) snap.recommendedGlobalOffsetMs else 0L
            )
        }
    }

    // Smooth monotonic 60fps lyric tracker loop
    LaunchedEffect(track?.id, parsed, linePlans, isPlaying, voiceSyncEnabled, offsetMs, isTrustedLocalLrc) {
        var lastAnchorPosMs = latestPositionMs
        var lastAnchorWallMs = System.nanoTime() / 1_000_000L
        var prevSmoothPosMs = latestPositionMs.coerceAtLeast(0L)
        var lastConfirmedIdx = -1
        while (isActive) {
            if (isPlaying && parsed.isSynced && parsed.lines.isNotEmpty()) {
                val polledPos = latestPositionMs
                val nowWallMs = System.nanoTime() / 1_000_000L
                val explicitSeek = polledPos < lastAnchorPosMs - 220L || polledPos > lastAnchorPosMs + 1_400L
                if (polledPos != lastAnchorPosMs) {
                    lastAnchorPosMs = polledPos
                    lastAnchorWallMs = nowWallMs
                }
                val rawSmooth = polledPos + (nowWallMs - lastAnchorWallMs).coerceIn(0L, 65L)
                val nowPos = if (explicitSeek) {
                    lastConfirmedIdx = -1
                    rawSmooth.coerceAtLeast(0L)
                } else {
                    kotlin.math.max(prevSmoothPosMs, rawSmooth).coerceAtLeast(0L)
                }
                prevSmoothPosMs = nowPos
                val liveAudio = com.example.orng.audio.AudioAnalysisBus.telemetry.value
                val autoAllowed = voiceSyncEnabled && latestOffsetMs == 0L && !isTrustedLocalLrc
                val appliedAuto = if (autoAllowed) syncSnapshot.recommendedGlobalOffsetMs.coerceIn(-90_000L, 20_000L) else 0L
                val preIdx = LrcParser.activeLineIndex(
                    parsed = parsed,
                    positionMs = nowPos,
                    userOffsetMs = latestOffsetMs,
                    autoOffsetMs = appliedAuto
                )
                val rawAudioPos = (nowPos + parsed.embeddedOffsetMs).coerceAtLeast(0L)
                val syncedDisplayPos = (nowPos + latestOffsetMs + parsed.embeddedOffsetMs).coerceAtLeast(0L)
                val snap = vocalTracker.step(
                    plan = linePlans.getOrNull(preIdx),
                    positionMs = syncedDisplayPos,
                    telemetry = liveAudio,
                    isPlaying = true,
                    voiceSyncEnabled = voiceSyncEnabled,
                    parsedLyrics = parsed,
                    rawPositionMs = rawAudioPos,
                    allowAutoGlobalOffset = autoAllowed,
                    appliedAutoOffsetMs = appliedAuto
                )
                syncSnapshot = snap
                val nextAuto = if (autoAllowed) snap.recommendedGlobalOffsetMs.coerceIn(-90_000L, 20_000L) else 0L
                val nextIdx = LrcParser.activeLineIndex(
                    parsed = parsed,
                    positionMs = nowPos,
                    userOffsetMs = latestOffsetMs,
                    autoOffsetMs = nextAuto
                )
                val safeIdx = if (!explicitSeek && lastConfirmedIdx >= 0 && nextIdx in 0 until lastConfirmedIdx) {
                    lastConfirmedIdx
                } else {
                    nextIdx
                }
                if (safeIdx >= 0) lastConfirmedIdx = safeIdx
                activeIdx = safeIdx
            }
            delay(16L)
        }
    }

    OrngBackdrop(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1360.dp)
            ) {
                // SOLID OPAQUE TOP BAR (Zero Scroll Cropping!)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.palette.surface)
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            GenerativeAlbumCover(track = track, size = 44.dp, cornerRadius = 10.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track?.title ?: "No Track Selected",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = tokens.palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track?.artist ?: "Import audio to view synced lyrics",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                    color = tokens.palette.inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("VIEW" to "KARAOKE", "STUDIO" to "STUDIO", "CARD" to "POSTER").forEach { (k, lbl) ->
                                val sel = mode == k
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (sel) Color(0xFFCCFF00) else tokens.palette.surface2)
                                        .border(
                                            width = if (sel) 2.2.dp else 1.5.dp,
                                            color = if (sel) Color(0xFF111111) else tokens.palette.borderColor,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .bouncyClick { mode = k }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = lbl,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 9.5.sp
                                        ),
                                        color = if (sel) Color(0xFF111111) else tokens.palette.ink
                                    )
                                }
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.4.dp)
                            .background(tokens.palette.borderColor)
                    )
                }

                if (track == null) {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        OrngCard(containerColor = Color(0xFFFFD84D)) {
                            Text(
                                text = "Play any track to open the Neo-Brutalist Karaoke & Lyrics Studio.",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF111111),
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                    return@Column
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Multi-Provider Online Lyrics Switcher + Manual Query + Audio Detect
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LyricsProvider.userVisibleProviders.forEach { provider ->
                            val isActive = selectedProvider == provider
                            val isMatched = fetchStatus.lastProviderUsed == provider
                            NeoBrutalOptionPill(
                                label = provider.label,
                                selected = isActive || isMatched,
                                selectedColor = if (isActive) Color(0xFFCCFF00) else Color(0xFF7CD4FF),
                                onClick = {
                                    selectedProvider = provider
                                    onSelectProviderAndFetch(track, provider, null, null)
                                },
                                modifier = Modifier.testTag("lyrics_provider_${provider.id}")
                            )
                        }
                        NeoBrutalOptionPill(
                            label = "Query",
                            selected = false,
                            leadingIcon = Icons.Rounded.Search,
                            onClick = { showManualSearch = true },
                            modifier = Modifier.testTag("lyrics_manual_search_btn")
                        )
                        NeoBrutalOptionPill(
                            label = if (isListeningAudio) "Stop Detect" else "Detect Audio",
                            selected = isListeningAudio,
                            selectedColor = Color(0xFFFF4D9E),
                            leadingIcon = if (isListeningAudio) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            onClick = {
                                if (isListeningAudio) stopAudioLyricsCapture() else startAudioLyricsCapture()
                            },
                            modifier = Modifier.testTag("lyrics_audio_detect_btn")
                        )
                    }

                    // Live Fetch / Audio Vocal Detection Status Strip
                    val statusBanner = when {
                        isListeningAudio -> "AUDIO DETECT: $liveDetectedPreview"
                        liveDetectedPreview.isNotBlank() && !fetchStatus.isLoading -> liveDetectedPreview
                        fetchStatus.isLoading || fetchStatus.message.isNotBlank() -> fetchStatus.message
                        else -> ""
                    }
                    if (statusBanner.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF14151D))
                                .border(2.dp, Color(0xFFCCFF00), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (fetchStatus.isLoading || isListeningAudio) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = Color(0xFFCCFF00)
                                )
                            } else {
                                Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = Color(0xFFCCFF00), modifier = Modifier.size(16.dp))
                            }
                            Text(
                                text = statusBanner,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (!fetchStatus.isLoading && !isListeningAudio) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Refetch",
                                    tint = Color(0xFFCCFF00),
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { onSelectProviderAndFetch(track, selectedProvider, null, null) }
                                )
                            }
                        }
                    }

                    when (mode) {
                        "VIEW" -> {
                            NeoBrutalKaraokeLyricsViewer(
                                track = track,
                                parsed = parsed,
                                linePlans = linePlans,
                                activeIdx = activeIdx,
                                positionMs = positionMs,
                                offsetMs = offsetMs,
                                syncSnapshot = syncSnapshot,
                                voiceSyncEnabled = voiceSyncEnabled,
                                syncGranularity = syncGranularity,
                                showTranslation = showTranslation,
                                isLoading = fetchStatus.isLoading,
                                bottomPadding = navBottomInset + 28.dp,
                                onToggleTranslation = { showTranslation = !showTranslation },
                                onToggleVoiceSync = {
                                    voiceSyncEnabled = !voiceSyncEnabled
                                    vocalTracker.reset()
                                },
                                onCycleGranularity = { syncGranularity = syncGranularity.next() },
                                onApplyAutoOffset = {
                                    val autoDelta = syncSnapshot.recommendedGlobalOffsetMs
                                    if (autoDelta != 0L) {
                                        onNudgeOffset(track.id, autoDelta)
                                        vocalTracker.reset()
                                    }
                                },
                                onSeekMs = { target ->
                                    val appliedAuto = if (voiceSyncEnabled && offsetMs == 0L) syncSnapshot.recommendedGlobalOffsetMs else 0L
                                    val seekPos = (target - parsed.embeddedOffsetMs - offsetMs - appliedAuto).coerceAtLeast(0L)
                                    onSeekMs(seekPos)
                                },
                                onNudgeOffset = { delta ->
                                    onNudgeOffset(track.id, delta)
                                },
                                onAutoFetch = { onSelectProviderAndFetch(track, selectedProvider, null, null) },
                                onStartAudioDetect = { startAudioLyricsCapture() },
                                onOpenStudio = { mode = "STUDIO" }
                            )
                        }

                        "STUDIO" -> {
                            LrcStudioPane(
                                track = track,
                                initialRaw = lyricsEntity?.lrcText.orEmpty(),
                                positionMs = positionMs,
                                isPlaying = isPlaying,
                                onTogglePlay = onTogglePlay,
                                onSave = { raw -> onSaveLyrics(track.id, raw, offsetMs) },
                                onExportLrc = onExportLrc
                            )
                        }

                        else -> {
                            LyricCardGeneratorPane(
                                track = track,
                                lines = parsed.lines.map { it.text },
                                onExportPng = onExportLyricCard
                            )
                        }
                    }
                }
            }
        }
    }

    // full-BLEED EDGE-TO-EDGE MANUAL LYRICS SEARCH MODAL (Zero Floating Dialogs)
    if (showManualSearch && track != null) {
        LyricsSourceFullScreen(
            initialTitle = track.title,
            initialArtist = track.artist,
            preferredProviderId = selectedProvider.id,
            onSelectProvider = { prov, customT, customA ->
                selectedProvider = prov
                onSelectProviderAndFetch(track, prov, customT, customA)
            },
            onDismiss = { showManualSearch = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NeoBrutalKaraokeLyricsViewer(
    track: TrackEntity,
    parsed: ParsedLyrics,
    linePlans: List<TimedLyricLinePlan>,
    activeIdx: Int,
    positionMs: Long,
    offsetMs: Long,
    syncSnapshot: LiveVocalSyncSnapshot,
    voiceSyncEnabled: Boolean,
    syncGranularity: VoiceSyncGranularity,
    showTranslation: Boolean,
    isLoading: Boolean,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onToggleTranslation: () -> Unit,
    onToggleVoiceSync: () -> Unit,
    onCycleGranularity: () -> Unit,
    onApplyAutoOffset: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onNudgeOffset: (Long) -> Unit,
    onAutoFetch: () -> Unit,
    onStartAudioDetect: () -> Unit,
    onOpenStudio: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val listState = rememberLazyListState()
    var autoFollow by remember { mutableStateOf(true) }

    LaunchedEffect(activeIdx, autoFollow) {
        if (autoFollow && activeIdx >= 0 && activeIdx < parsed.lines.size) {
            runCatching {
                listState.animateScrollToItem((activeIdx - 1).coerceAtLeast(0))
            }
        }
    }

    val effectiveTotalOffsetMs = offsetMs + if (voiceSyncEnabled) syncSnapshot.recommendedGlobalOffsetMs else 0L
    val stateBadgeLabel = when {
        !voiceSyncEnabled -> "CLOCK SYNC"
        syncSnapshot.recommendedGlobalOffsetMs != 0L ->
            "AUTO-FIX ${if (syncSnapshot.recommendedGlobalOffsetMs > 0) "+" else ""}${syncSnapshot.recommendedGlobalOffsetMs}ms"
        syncSnapshot.frameState == VocalFrameState.MELISMA_HOLD -> "HOLDING NOTE"
        syncSnapshot.isVoiceActive -> "VOICE LOCKED"
        else -> "VOCAL SCAN"
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Sync Offset, Voice Lock & Translation Controls
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            NeoBrutalOptionPill(
                label = if (autoFollow) "FOLLOW: ON" else "FOLLOW: OFF",
                selected = autoFollow,
                selectedColor = Color(0xFFCCFF00),
                onClick = { autoFollow = !autoFollow }
            )
            NeoBrutalOptionPill(
                label = if (voiceSyncEnabled) "VOICE: ON" else "VOICE: OFF",
                selected = voiceSyncEnabled,
                selectedColor = Color(0xFF7CD4FF),
                onClick = onToggleVoiceSync
            )
            if (voiceSyncEnabled) {
                NeoBrutalOptionPill(
                    label = syncGranularity.label,
                    selected = false,
                    onClick = onCycleGranularity
                )
            }
            NeoBrutalOptionPill(label = "-500ms", selected = false, onClick = { onNudgeOffset(-500L) })
            NeoBrutalOptionPill(label = "-100ms", selected = false, onClick = { onNudgeOffset(-100L) })
            OrngPillBadge(
                text = "${if (effectiveTotalOffsetMs >= 0) "+" else ""}${effectiveTotalOffsetMs}ms",
                bgColor = Color(0xFF111111),
                contentColor = Color(0xFFCCFF00),
                useMono = true
            )
            NeoBrutalOptionPill(label = "+100ms", selected = false, onClick = { onNudgeOffset(100L) })
            NeoBrutalOptionPill(label = "+500ms", selected = false, onClick = { onNudgeOffset(500L) })
            if (voiceSyncEnabled && syncSnapshot.recommendedGlobalOffsetMs != 0L) {
                NeoBrutalOptionPill(
                    label = "LOCK OFFSET",
                    selected = true,
                    selectedColor = Color(0xFFFF9DE2),
                    onClick = onApplyAutoOffset
                )
            }
            NeoBrutalOptionPill(
                label = if (showTranslation) "TRANS: ON" else "TRANS: OFF",
                selected = showTranslation,
                selectedColor = Color(0xFFFFD84D),
                onClick = onToggleTranslation
            )
            OrngPillBadge(
                text = stateBadgeLabel,
                bgColor = if (syncSnapshot.isVoiceActive) Color(0xFFCCFF00) else Color(0xFF1E202C),
                contentColor = if (syncSnapshot.isVoiceActive) Color(0xFF111111) else Color(0xFFCBD5E1),
                useMono = true
            )
        }

        if (parsed.lines.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                OrngCard(containerColor = Color(0xFFFFD84D)) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth().padding(22.dp)
                    ) {
                        NeoBrutalWinkingMascot(size = 70.dp, isWinking = true, beatPulse = 0.3f)
                        Text(
                            text = if (isLoading) "SEARCHING SYNCED LYRICS..." else "NO LYRICS FOR \"${track.title.uppercase(Locale.US)}\"",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = Color(0xFF111111)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BrutalMechanicalButton(
                                onClick = onAutoFetch,
                                containerColor = Color(0xFFCCFF00),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text("AUTO-FIND", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                            }
                            BrutalMechanicalButton(
                                onClick = onStartAudioDetect,
                                containerColor = Color(0xFFFF9DE2),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text("LISTEN & DETECT", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                            }
                        }
                        NeoBrutalOptionPill(label = "OPEN LRC STUDIO", selected = false, onClick = onOpenStudio)
                    }
                }
            }
            return@Column
        }

        // Neo-Brutalist High-Contrast Karaoke Stream
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .brutalElasticOverscroll()
                .testTag("lyrics_list"),
            contentPadding = PaddingValues(top = 8.dp, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(parsed.lines, key = { idx, line -> "${idx}_${line.timestampMs}" }) { idx, line ->
                val isActive = idx == activeIdx
                val scale by animateFloatAsState(
                    targetValue = if (isActive) 1.015f else 0.99f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                    label = "karaoke_card_scale"
                )
                val shadowDp = if (isActive) 5.dp else 2.dp
                val cardBg = if (isActive) Color(0xFFCCFF00) else tokens.palette.surface
                val plan = linePlans.getOrNull(idx)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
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
                                width = if (isActive) 2.8.dp else 1.8.dp,
                                color = tokens.palette.ink,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .bouncyClick {
                                if (parsed.isSynced) onSeekMs(line.timestampMs)
                            }
                            .padding(horizontal = 14.dp, vertical = if (isActive) 14.dp else 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isActive && voiceSyncEnabled && plan != null && plan.syllables.isNotEmpty() && syncGranularity != VoiceSyncGranularity.LINE) {
                            val activeSylIdx = syncSnapshot.activeSyllableIndex
                            val activeWordIdx = syncSnapshot.activeWordIndex
                            val annotated = buildAnnotatedString {
                                plan.words.forEach { word ->
                                    if (syncGranularity == VoiceSyncGranularity.SYLLABLE) {
                                        word.syllables.forEach { syl ->
                                            val flatIdx = plan.syllables.indexOf(syl)
                                            val spoken = flatIdx <= activeSylIdx
                                            withStyle(
                                                SpanStyle(
                                                    color = if (spoken) Color(0xFF111111) else Color(0xFF111111).copy(alpha = 0.34f),
                                                    fontWeight = FontWeight.Black
                                                )
                                            ) {
                                                append(syl.text)
                                            }
                                        }
                                    } else {
                                        val spoken = word.wordIndex <= activeWordIdx
                                        withStyle(
                                            SpanStyle(
                                                color = if (spoken) Color(0xFF111111) else Color(0xFF111111).copy(alpha = 0.34f),
                                                fontWeight = FontWeight.Black
                                            )
                                        ) {
                                            append(word.text)
                                        }
                                    }
                                    if (word.trailingSpace.isNotEmpty()) append(word.trailingSpace)
                                }
                            }
                            Text(
                                text = annotated,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = tokens.displayFont,
                                    fontSize = 24.sp,
                                    lineHeight = 30.sp
                                )
                            )
                        } else if (isActive && line.words.isNotEmpty()) {
                            val adjPos = positionMs + parsed.embeddedOffsetMs + effectiveTotalOffsetMs
                            val annotated = buildAnnotatedString {
                                line.words.forEach { w ->
                                    val spoken = adjPos >= w.timestampMs
                                    withStyle(
                                        SpanStyle(
                                            color = if (spoken) Color(0xFF111111) else Color(0xFF111111).copy(alpha = 0.36f),
                                            fontWeight = FontWeight.Black
                                        )
                                    ) {
                                        append(w.text)
                                    }
                                }
                            }
                            Text(
                                text = annotated,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = tokens.displayFont,
                                    fontSize = 24.sp,
                                    lineHeight = 30.sp
                                )
                            )
                        } else {
                            Text(
                                text = line.text,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = tokens.displayFont,
                                    fontSize = if (isActive) 24.sp else 18.sp,
                                    lineHeight = if (isActive) 30.sp else 24.sp,
                                    fontWeight = if (isActive) FontWeight.Black else FontWeight.Bold
                                ),
                                color = if (isActive) Color(0xFF111111) else tokens.palette.ink
                            )
                        }

                        if (showTranslation && line.translation.isNotBlank()) {
                            val (secondaryScript, translatedLine) = remember(line.translation) {
                                LyricsTranslator.splitDualTranslation(line.translation)
                            }
                            if (secondaryScript.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isActive) Color(0xFF7CD4FF) else Color(0xFF7CD4FF).copy(alpha = 0.25f))
                                        .border(1.5.dp, tokens.palette.ink, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 9.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = secondaryScript,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Black),
                                        color = if (isActive) Color(0xFF111111) else tokens.palette.ink
                                    )
                                }
                            }
                            if (translatedLine.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isActive) Color(0xFFFFD84D) else tokens.palette.surface2)
                                        .border(1.6.dp, tokens.palette.ink, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 9.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = translatedLine,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isActive) Color(0xFF111111) else tokens.palette.ink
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

@Composable
private fun LrcStudioPane(
    track: TrackEntity,
    initialRaw: String,
    positionMs: Long,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onSave: (String) -> Unit,
    onExportLrc: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    var rawText by remember(track.id, initialRaw) { mutableStateOf(initialRaw) }
    val lines = remember(rawText) {
        rawText.lines().map { it.replace(Regex("^\\[[^]]+]"), "").trim() }.filter { it.isNotBlank() }
    }
    var stampIndex by remember { mutableIntStateOf(0) }
    val stamped = remember(track.id) { mutableStateListOf<LyricLine>() }

    Column(
        modifier = Modifier.fillMaxSize().imePadding(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            BrutalMechanicalButton(
                onClick = onTogglePlay,
                containerColor = Color(0xFFCCFF00),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 11.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(if (isPlaying) RetroMuseIcons.PauseSolid else RetroMuseIcons.PlaySolid, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                    Text(if (isPlaying) "PAUSE" else "PLAY", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                }
            }
            BrutalMechanicalButton(
                onClick = {
                    val text = lines.getOrNull(stampIndex) ?: return@BrutalMechanicalButton
                    stamped.add(LyricLine(timestampMs = positionMs, text = text))
                    stampIndex = (stampIndex + 1).coerceAtMost(lines.size)
                },
                containerColor = Color(0xFF7CD4FF),
                modifier = Modifier.weight(1.3f).testTag("stamp_line_btn"),
                contentPadding = PaddingValues(vertical = 11.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                    Text("STAMP ${LrcParser.formatTimestamp(positionMs)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                }
            }
        }

        if (stamped.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OrngPillBadge(
                    text = "STAMPED ${stamped.size}/${lines.size}",
                    bgColor = Color(0xFF111111),
                    contentColor = Color(0xFFCCFF00),
                    useMono = true
                )
                NeoBrutalOptionPill(
                    label = "UNDO",
                    selected = false,
                    onClick = {
                        if (stamped.isNotEmpty()) {
                            stamped.removeAt(stamped.lastIndex)
                            stampIndex = (stampIndex - 1).coerceAtLeast(0)
                        }
                    }
                )
                NeoBrutalOptionPill(
                    label = "RESET",
                    selected = false,
                    onClick = {
                        stamped.clear()
                        stampIndex = 0
                    }
                )
            }
        }

        if (lines.isNotEmpty() && stampIndex < lines.size) {
            OrngCard(containerColor = Color(0xFFFFD84D)) {
                Text(
                    text = "NEXT LINE: ${lines[stampIndex]}",
                    modifier = Modifier.padding(10.dp),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                    color = Color(0xFF111111)
                )
            }
        }

        OutlinedTextField(
            value = rawText,
            onValueChange = { rawText = it },
            label = { Text("Paste plain lyrics or LRC tags") },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    val out = if (stamped.isNotEmpty()) LrcParser.exportLrc(stamped) else rawText
                    rawText = out
                    onSave(out)
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save")
            }
            BrutalMechanicalButton(
                onClick = {
                    val out = if (stamped.isNotEmpty()) LrcParser.exportLrc(stamped) else rawText
                    onExportLrc(out)
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Export .lrc")
            }
        }
    }
}

@Composable
private fun LyricCardGeneratorPane(
    track: TrackEntity,
    lines: List<String>,
    onExportPng: (List<String>) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val selected = remember(track.id) { mutableStateListOf<Int>() }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Tap up to 4 lines to export a crisp lyric poster PNG.",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = tokens.palette.ink
        )
        LazyColumn(
            modifier = Modifier.weight(1f).brutalElasticOverscroll(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            itemsIndexed(lines) { idx, txt ->
                val picked = selected.contains(idx)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (picked) Color(0xFFCCFF00) else tokens.palette.surface)
                        .border(2.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
                        .bouncyClick {
                            if (picked) selected.remove(idx)
                            else if (selected.size < 4) selected.add(idx)
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = txt,
                        color = if (picked) Color(0xFF111111) else tokens.palette.ink,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    OrngPillBadge(
                        text = if (picked) "PICKED" else "ADD",
                        useMono = true,
                        bgColor = if (picked) Color(0xFF111111) else tokens.palette.surface2,
                        contentColor = if (picked) Color(0xFFCCFF00) else tokens.palette.ink
                    )
                }
            }
        }
        BrutalMechanicalButton(
            onClick = {
                val chosen = selected.sorted().mapNotNull { lines.getOrNull(it) }
                onExportPng(chosen.ifEmpty { lines.take(2) })
            },
            containerColor = Color(0xFFCCFF00),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Image, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                Text("EXPORT LYRIC POSTER PNG", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
            }
        }
    }
}
