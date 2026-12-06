package com.example.orng.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.data.TrackEntity
import com.example.orng.online.YouTubeMusicService
import com.example.ui.theme.LocalOrngTokens
import java.util.Locale

private data class PaletteQuickAction(
    val id: String,
    val label: String,
    val keywords: String,
    val accent: Color,
    val onRun: () -> Unit
)

/**
 * Floating Brutalist Command Bar / Quick-Action Palette:
 * Triggered via long-press on bottom dock or swipe-up gesture.
 * Detects YouTube links, video IDs, and direct HLS/DASH/audio stream URLs for 1-tap native launch.
 * Supports live filtering & keyboard Go execution across songs, themes, EQ presets, sleep timers,
 *   and Creative Lab tools.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BrutalistCommandPaletteOverlay(
    tracks: List<TrackEntity>,
    onPlayTrack: (TrackEntity) -> Unit,
    onSelectTheme: (String) -> Unit,
    onApplyEqPreset: (String) -> Unit,
    onStartSleepTimer: (Int) -> Unit,
    onOpenCreativeTool: (String) -> Unit,
    onLaunchYouTubeUrl: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    var commandText by remember { mutableStateOf("") }

    BackHandler(enabled = true) { onDismiss() }

    val trimmed = commandText.trim()
    val queryLower = trimmed.lowercase(Locale.US)

    val detectedYtId = remember(trimmed) {
        YouTubeMusicService.extractYouTubeVideoId(trimmed)
    }
    val looksLikeDirectStreamUrl = remember(queryLower) {
        (queryLower.startsWith("http://") || queryLower.startsWith("https://")) &&
            (queryLower.contains("youtube.com/") ||
                queryLower.contains("youtu.be/") ||
                queryLower.contains("music.youtube.com/") ||
                queryLower.contains(".m3u8") ||
                queryLower.contains(".mpd") ||
                queryLower.contains(".mp3") ||
                queryLower.contains(".aac"))
    }
    val hasStreamUrl = detectedYtId != null || looksLikeDirectStreamUrl

    val themeActions = remember {
        listOf(
            "paper_grid" to "Paper Grid",
            "industrial_concrete" to "Concrete",
            "electric_neon" to "Electric Neon",
            "midnight_brutal" to "Midnight Brutal",
            "apple_ios_light_frost" to "iOS Frost"
        )
    }

    val quickActions = remember(onApplyEqPreset, onStartSleepTimer, onOpenCreativeTool, onDismiss) {
        listOf(
            PaletteQuickAction("eq_bass", "EQ: Bass Boost", "/bass eq bass boost", Color(0xFF7CD4FF)) {
                onApplyEqPreset("Bass Boost"); onDismiss()
            },
            PaletteQuickAction("eq_flat", "EQ: Flat Studio", "/flat eq flat reset", Color(0xFF8CFF9B)) {
                onApplyEqPreset("Flat"); onDismiss()
            },
            PaletteQuickAction("sleep_15", "Sleep 15m", "/sleep 15 timer", Color(0xFFFFD84D)) {
                onStartSleepTimer(15); onDismiss()
            },
            PaletteQuickAction("sleep_30", "Sleep 30m", "/sleep 30 timer", Color(0xFFFFD84D)) {
                onStartSleepTimer(30); onDismiss()
            },
            PaletteQuickAction("sleep_off", "Sleep Off", "/sleep off cancel", Color(0xFFFF9F68)) {
                onStartSleepTimer(0); onDismiss()
            },
            PaletteQuickAction("tool_receipt", "Receipt PNG", "/receipt creative export", Color(0xFFFFD84D)) {
                onDismiss(); onOpenCreativeTool("RECEIPT")
            },
            PaletteQuickAction("tool_mixtape", "Mixtape A/B", "/mixtape playlist cassette", Color(0xFFFF9DE2)) {
                onDismiss(); onOpenCreativeTool("MIXTAPE")
            },
            PaletteQuickAction("tool_stickers", "Sticker Bomb", "/stickers creative", Color(0xFFC7B8FF)) {
                onDismiss(); onOpenCreativeTool("STICKERS")
            }
        )
    }

    val filteredThemes = remember(queryLower, themeActions) {
        if (queryLower.isBlank() || hasStreamUrl) themeActions
        else themeActions.filter { (id, label) ->
            id.contains(queryLower) || label.lowercase(Locale.US).contains(queryLower) || queryLower.startsWith("/theme")
        }
    }

    val filteredActions = remember(queryLower, quickActions) {
        if (queryLower.isBlank() || hasStreamUrl) quickActions
        else quickActions.filter { act ->
            act.label.lowercase(Locale.US).contains(queryLower) || act.keywords.contains(queryLower)
        }
    }

    val matchedTracks = remember(queryLower, tracks) {
        if (queryLower.isBlank()) tracks.take(4)
        else tracks.filter {
            it.title.lowercase(Locale.US).contains(queryLower) ||
                it.artist.lowercase(Locale.US).contains(queryLower) ||
                it.album.lowercase(Locale.US).contains(queryLower)
        }.take(6)
    }

    fun executePrimaryCommand() {
        when {
            hasStreamUrl -> {
                onLaunchYouTubeUrl(trimmed)
                onDismiss()
            }
            filteredActions.size == 1 -> filteredActions.first().onRun()
            filteredThemes.size == 1 && matchedTracks.isEmpty() -> {
                onSelectTheme(filteredThemes.first().first)
                onDismiss()
            }
            matchedTracks.isNotEmpty() -> {
                onPlayTrack(matchedTracks.first())
                onDismiss()
            }
        }
    }

    BackHandler(enabled = true) { onDismiss() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xC40A0A0E))
            .clickable(onClick = onDismiss)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(16.dp)
            .testTag("brutalist_command_palette"),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxWidth()
                .padding(top = 18.dp, end = 5.dp, bottom = 5.dp)
                .clickable(enabled = false) {}
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 5.dp, y = 5.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFFCCFF00))
                    .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(18.dp))
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(tokens.palette.surface)
                    .border(2.8.dp, Color(0xFF111111), RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Terminal, contentDescription = null, tint = tokens.palette.ink, modifier = Modifier.size(18.dp))
                        Text(
                            text = "BOUNZE COMMAND PALETTE",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp
                            ),
                            color = tokens.palette.ink
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFFF785A))
                            .border(2.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close Command Palette", tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                    }
                }

                // Stark Command Input Field (Songs, Slash Commands, or YouTube/Stream URLs)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.palette.surface2)
                        .border(2.4.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (hasStreamUrl) "URL>" else ">",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = if (hasStreamUrl) Color(0xFF7CD4FF) else tokens.palette.accent
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (commandText.isEmpty()) {
                            Text(
                                text = "Song, /bass, /sleep, or paste YouTube URL...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.palette.inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = commandText,
                            onValueChange = { commandText = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = tokens.palette.ink,
                                fontWeight = FontWeight.Bold
                            ),
                            cursorBrush = SolidColor(tokens.palette.accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(onGo = { executePrimaryCommand() }),
                            modifier = Modifier.fillMaxWidth().testTag("cmd_palette_input")
                        )
                    }
                    if (commandText.isNotEmpty()) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Clear command",
                            tint = tokens.palette.inkMuted,
                            modifier = Modifier.size(16.dp).clickable { commandText = "" }
                        )
                    }
                }

                // Instant Native Stream Launch when URL or YouTube ID detected
                if (hasStreamUrl) {
                    BrutalMechanicalButton(
                        onClick = {
                            onLaunchYouTubeUrl(trimmed)
                            onDismiss()
                        },
                        containerColor = Color(0xFFCCFF00),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                imageVector = if (detectedYtId != null) Icons.Rounded.OndemandVideo else Icons.Rounded.Link,
                                contentDescription = null,
                                tint = Color(0xFF111111),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (detectedYtId != null) "PLAY NATIVE STREAM ($detectedYtId)" else "OPEN NATIVE STREAM URL",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                color = Color(0xFF111111),
                                maxLines = 1,
                                softWrap = false
                            )
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // Quick Theme Swap Strip
                if (filteredThemes.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Rounded.Palette, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(14.dp))
                            Text("INSTANT THEMES", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.inkMuted)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            filteredThemes.forEach { (id, lbl) ->
                                NeoBrutalOptionPill(
                                    label = lbl,
                                    selected = false,
                                    onClick = { onSelectTheme(id); onDismiss() }
                                )
                            }
                        }
                    }
                }

                // Quick EQ + Sleep Timer + Creative Tools Row
                if (filteredActions.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Rounded.Equalizer, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(14.dp))
                            Text("EQ · SLEEP · CREATIVE LAB", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.inkMuted)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            filteredActions.forEach { act ->
                                NeoBrutalOptionPill(
                                    label = act.label,
                                    selected = act.id.startsWith("tool_"),
                                    selectedColor = act.accent,
                                    onClick = act.onRun
                                )
                            }
                        }
                    }
                }

                // Instant Song Jump Matches
                if (matchedTracks.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items((matchedTracks).distinctBy { it.id }, key = { it.id }) { t ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(tokens.palette.surface2)
                                    .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                    .clickable {
                                        onPlayTrack(t)
                                        onDismiss()
                                    }
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GenerativeAlbumCover(track = t, size = 38.dp, cornerRadius = 8.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(t.title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(t.artist, style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = tokens.palette.ink)
                            }
                        }
                    }
                }
            }
        }
    }
}
