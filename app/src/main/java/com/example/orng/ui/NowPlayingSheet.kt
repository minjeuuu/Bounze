package com.example.orng.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.orng.PlaybackUiState
import com.example.orng.audio.AudioTelemetry
import com.example.orng.data.BookmarkEntity
import com.example.orng.data.NowPlayingSkin
import com.example.orng.data.OrngSettingsState
import com.example.orng.data.RepeatModeState
import com.example.orng.data.ShuffleModeState
import com.example.orng.data.TrackEntity
import com.example.ui.theme.LocalOrngTokens

@OptIn(ExperimentalLayoutApi::class)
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
    onPetCompanion: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val track = playback.currentTrack
    val activeSkin = remember(settings.activeSkinId) {
        NowPlayingSkin.entries.firstOrNull { it.id == settings.activeSkinId } ?: NowPlayingSkin.SOFT_M3
    }
    var showQueueDialog by remember { mutableStateOf(false) }
    var showTrimmerDialog by remember { mutableStateOf(false) }
    var showBookmarkDialog by remember { mutableStateOf(false) }

    val progress = (playback.positionMs.toFloat() / playback.durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
    val abStartFrac = playback.abLoopStartMs?.let { it.toFloat() / playback.durationMs.coerceAtLeast(1L) }
    val abEndFrac = playback.abLoopEndMs?.let { it.toFloat() / playback.durationMs.coerceAtLeast(1L) }
    val pomodoroText = String.format("%02d:%02d", playback.pomodoroRemainingSec / 60, playback.pomodoroRemainingSec % 60)

    OrngBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onCollapse,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("collapse_now_playing")
                ) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Close Now Playing", tint = tokens.palette.ink)
                }
                if (track != null) {
                    OrngPillBadge(text = if (track.isHiRes) "HI-RES · ${track.technicalBadge}" else track.technicalBadge)
                }
                IconButton(
                    onClick = { showQueueDialog = true },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("open_queue_button")
                ) {
                    Icon(Icons.Rounded.QueueMusic, contentDescription = "Open Queue", tint = tokens.palette.ink)
                }
            }

            // Skin Switcher (FlowRow, zero horizontal swipe)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                NowPlayingSkin.entries.forEach { skin ->
                    FilterChip(
                        selected = activeSkin == skin,
                        onClick = { onSelectSkin(skin.id) },
                        label = { Text(skin.shortName) },
                        modifier = Modifier.testTag("skin_chip_${skin.id}")
                    )
                }
            }

            // Active Hardware/Media Skin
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

            // Title, Artist & Favorite
            if (track != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = tokens.palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${track.artist} · ${track.album}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { onToggleFavorite(track) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(
                            imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (track.isFavorite) tokens.palette.accent else tokens.palette.inkMuted
                        )
                    }
                }
            }

            // Interactive Waveform Scrubber
            WaveformScrubber(
                peaksJson = track?.waveformPeaksJson ?: "[]",
                progress = progress,
                abStartFrac = abStartFrac,
                abEndFrac = abEndFrac,
                onSeekFraction = { frac -> onSeekMs((frac * playback.durationMs).toLong()) }
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatDurationMs(playback.positionMs), style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                Text(formatDurationMs(playback.durationMs), style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
            }

            // Transport Controls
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
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = tokens.palette.ink, modifier = Modifier.size(32.dp))
                }
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(tokens.palette.accent)
                        .testTag("np_play_pause_button")
                        .clickable(onClick = onTogglePlay),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playback.isPlaying) "Pause" else "Play",
                        tint = tokens.palette.onAccent,
                        modifier = Modifier.size(34.dp)
                    )
                }
                IconButton(onClick = onNext, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = tokens.palette.ink, modifier = Modifier.size(32.dp))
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

            // Volume + A-B Loop + Bookmarks + Trimmer Row
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onToggleMute) {
                    Icon(
                        imageVector = if (playback.isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                        contentDescription = "Mute",
                        tint = tokens.palette.ink
                    )
                }
                Slider(
                    value = if (playback.isMuted) 0f else playback.volume,
                    onValueChange = onVolumeChange,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        when {
                            playback.abLoopStartMs == null -> onSetAbLoop(playback.positionMs, null)
                            playback.abLoopEndMs == null -> onSetAbLoop(playback.abLoopStartMs, playback.positionMs)
                            else -> onSetAbLoop(null, null)
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        when {
                            playback.abLoopStartMs == null -> "Set A"
                            playback.abLoopEndMs == null -> "Set B"
                            else -> "Clear A-B"
                        }
                    )
                }
                OutlinedButton(onClick = { showBookmarkDialog = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Mark (${bookmarks.size})")
                }
                OutlinedButton(onClick = { showTrimmerDialog = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.ContentCut, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Trim WAV")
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
            confirmButton = {
                TextButton(onClick = { showQueueDialog = false }) { Text("Done") }
            }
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
                    }) { Text("Use 30s Ringtone Preset from Here") }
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
}
