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
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ReceiptLong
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.data.TrackEntity
import com.example.ui.theme.LocalOrngTokens

/**
 * Floating Brutalist Command Bar / Quick-Action Palette:
 * Triggered via long-press on Search tab or swipe-up on the bottom bar.
 * Lets power users jump to any song, swap themes, switch EQ presets, start a sleep timer,
 * launch Creative Studio, or paste a YouTube URL in two taps.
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

    val looksLikeYtUrl = remember(commandText) {
        val c = commandText.trim().lowercase()
        c.contains("youtube.com/") || c.contains("youtu.be/") || c.contains("music.youtube.com/")
    }

    val matchedTracks = remember(commandText, tracks) {
        val q = commandText.trim().lowercase()
        if (q.isBlank()) tracks.take(4)
        else tracks.filter {
            it.title.lowercase().contains(q) ||
                it.artist.lowercase().contains(q) ||
                it.album.lowercase().contains(q)
        }.take(6)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB80A0A0E))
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

                // Stark Command Input Field (Songs or YouTube URLs)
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
                        text = ">",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = tokens.palette.accent
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (commandText.isEmpty()) {
                            Text(
                                text = "Jump to song, or paste YouTube URL...",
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
                            modifier = Modifier.fillMaxWidth().testTag("cmd_palette_input")
                        )
                    }
                }

                // Instant YouTube URL Action when URL detected
                if (looksLikeYtUrl) {
                    BrutalMechanicalButton(
                        onClick = {
                            onLaunchYouTubeUrl(commandText.trim())
                            onDismiss()
                        },
                        containerColor = Color(0xFFCCFF00),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Link, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                            Text(
                                text = "STREAM YOUTUBE URL NOW",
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
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(14.dp))
                        Text("INSTANT THEMES", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.inkMuted)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "paper_grid" to "Paper Grid",
                            "industrial_concrete" to "Concrete",
                            "electric_neon" to "Electric Neon",
                            "apple_ios_light_frost" to "iOS Frost"
                        ).forEach { (id, lbl) ->
                            NeoBrutalOptionPill(
                                label = lbl,
                                selected = false,
                                onClick = { onSelectTheme(id); onDismiss() }
                            )
                        }
                    }
                }

                // Quick EQ + Sleep Timer + Creative Tools Row
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.Equalizer, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(14.dp))
                        Text("EQ · SLEEP · CREATIVE LAB", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.inkMuted)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        NeoBrutalOptionPill(label = "EQ: Bass Boost", selected = false, onClick = { onApplyEqPreset("Bass Boost"); onDismiss() })
                        NeoBrutalOptionPill(label = "EQ: Flat", selected = false, onClick = { onApplyEqPreset("Flat"); onDismiss() })
                        NeoBrutalOptionPill(label = "Sleep 15m", selected = false, onClick = { onStartSleepTimer(15); onDismiss() })
                        NeoBrutalOptionPill(label = "Sleep 30m", selected = false, onClick = { onStartSleepTimer(30); onDismiss() })
                        NeoBrutalOptionPill(label = "Receipt PNG", selected = true, selectedColor = Color(0xFFFFD84D), onClick = { onDismiss(); onOpenCreativeTool("RECEIPT") })
                        NeoBrutalOptionPill(label = "Mixtape A/B", selected = true, selectedColor = Color(0xFFFF9DE2), onClick = { onDismiss(); onOpenCreativeTool("MIXTAPE") })
                        NeoBrutalOptionPill(label = "Sticker Bomb", selected = true, selectedColor = Color(0xFFC7B8FF), onClick = { onDismiss(); onOpenCreativeTool("STICKERS") })
                    }
                }

                // Instant Song Jump Matches
                if (matchedTracks.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(matchedTracks, key = { it.id }) { t ->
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
