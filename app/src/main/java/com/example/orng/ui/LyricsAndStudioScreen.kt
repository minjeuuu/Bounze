package com.example.orng.ui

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.data.LyricsEntity
import com.example.orng.data.TrackEntity
import com.example.orng.lyrics.LrcParser
import com.example.orng.lyrics.LyricLine
import com.example.orng.lyrics.LyricsFetchStatus
import com.example.orng.lyrics.LyricsProvider
import com.example.ui.theme.AlbumArtPastelExtractor
import com.example.ui.theme.LocalOrngTokens

/**
 * Apple Music + Poweramp style full-screen synced lyrics studio with vibrant blurred artwork,
 * oversized glowing active lyric lines, word-by-word karaoke sweep, and real multi-provider
 * online auto-fetch & provider switcher (Apple Music, Better Lyrics, LRCLIB, NetEase, KuGou, lyrics.ovh).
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
    onSelectProviderAndFetch: (TrackEntity, LyricsProvider, String?, String?) -> Unit = { _, _, _, _ -> },
    onTogglePlay: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onNudgeOffset: (String, Long) -> Unit,
    onSaveLyrics: (String, String, Long) -> Unit,
    onExportLrc: (String) -> Unit,
    onExportLyricCard: (List<String>) -> Unit
) {
    val tokens = LocalOrngTokens.current
    var mode by remember { mutableStateOf("VIEW") } // VIEW, STUDIO, CARD
    var showTranslation by remember { mutableStateOf(true) }
    var showManualSearch by remember { mutableStateOf(false) }
    var selectedProvider by remember(preferredProviderId) {
        mutableStateOf(LyricsProvider.byId(preferredProviderId))
    }

    val parsed = remember(lyricsEntity?.lrcText, lyricsEntity?.translationText) {
        LrcParser.parse(lyricsEntity?.lrcText.orEmpty(), lyricsEntity?.translationText.orEmpty())
    }
    val offsetMs = lyricsEntity?.offsetMs ?: 0L
    val activeIdx = remember(parsed, positionMs, offsetMs) {
        LrcParser.activeLineIndex(parsed, positionMs, offsetMs)
    }

    val artSeed = AlbumArtPastelExtractor.hexToColor(track?.artSeedColorHex ?: "#5B3CE6", tokens.palette.accent)
    val artAccent = AlbumArtPastelExtractor.hexToColor(track?.artAccentColorHex ?: "#2C1028", tokens.palette.bg)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        artAccent.copy(alpha = 0.94f),
                        artSeed.copy(alpha = 0.72f),
                        Color(0xFF0E0B16)
                    )
                )
            )
    ) {
        // Blurred full-bleed album artwork backdrop (Apple Music + Poweramp lyrics vibe)
        if (!track?.artUri.isNullOrBlank()) {
            AsyncImage(
                model = track?.artUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(36.dp)
                    .alpha(0.45f)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xAA0C0A14),
                                Color(0x88141022),
                                Color(0xDD0B0912)
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Compact Apple Music / Poweramp top track header + mode pills
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                            text = track?.title ?: "No track selected",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track?.artist ?: "Import audio to view synced lyrics",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.76f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("VIEW" to "Lyrics", "STUDIO" to "Studio", "CARD" to "Card").forEach { (k, lbl) ->
                        val sel = mode == k
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (sel) Color.White else Color.White.copy(alpha = 0.14f))
                                .clickable { mode = k }
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (sel) Color(0xFF121018) else Color.White
                            )
                        }
                    }
                }
            }

            if (track == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Play any imported track to load Apple Music-style synced lyrics.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }
                return@Column
            }

            // Multi-Provider Online Lyrics Switcher Grid (FlowRow, zero horizontal swipe)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LyricsProvider.entries.forEach { provider ->
                    val isActive = selectedProvider == provider
                    val isMatched = fetchStatus.lastProviderUsed == provider
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                when {
                                    isActive -> tokens.palette.cardHighlight
                                    isMatched -> tokens.palette.accent.copy(alpha = 0.85f)
                                    else -> Color.White.copy(alpha = 0.14f)
                                }
                            )
                            .border(
                                1.2.dp,
                                if (isActive) Color(0xFF141218) else Color.White.copy(alpha = 0.22f),
                                RoundedCornerShape(50)
                            )
                            .clickable {
                                selectedProvider = provider
                                onSelectProviderAndFetch(track, provider, null, null)
                            }
                            .padding(horizontal = 11.dp, vertical = 6.dp)
                            .testTag("lyrics_provider_${provider.id}")
                    ) {
                        Text(
                            text = provider.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp
                            ),
                            color = if (isActive) Color(0xFF141218) else Color.White
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.16f))
                        .clickable { showManualSearch = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("lyrics_manual_search_btn")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Search, contentDescription = "Search lyrics", tint = Color.White, modifier = Modifier.size(13.dp))
                        Text("Query", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }
            }

            // Live fetch / source status strip
            if (fetchStatus.isLoading || fetchStatus.message.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (fetchStatus.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    }
                    Text(
                        text = fetchStatus.message,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                        color = Color.White.copy(alpha = 0.90f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (!fetchStatus.isLoading) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refetch",
                            tint = Color.White,
                            modifier = Modifier
                                .size(16.dp)
                                .clickable { onSelectProviderAndFetch(track, selectedProvider, null, null) }
                        )
                    }
                }
            }

            when (mode) {
                "VIEW" -> {
                    AppleMusicLyricsViewer(
                        track = track,
                        parsed = parsed,
                        activeIdx = activeIdx,
                        positionMs = positionMs,
                        offsetMs = offsetMs,
                        showTranslation = showTranslation,
                        isLoading = fetchStatus.isLoading,
                        onToggleTranslation = { showTranslation = !showTranslation },
                        onSeekMs = onSeekMs,
                        onNudgeOffset = { delta -> onNudgeOffset(track.id, delta) },
                        onAutoFetch = { onSelectProviderAndFetch(track, selectedProvider, null, null) },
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

    if (showManualSearch && track != null) {
        var customTitle by remember(track.id) { mutableStateOf(track.title) }
        var customArtist by remember(track.id) { mutableStateOf(track.artist) }
        AlertDialog(
            onDismissRequest = { showManualSearch = false },
            title = { Text("Search Online Lyrics (${selectedProvider.label})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = customTitle,
                        onValueChange = { customTitle = it },
                        label = { Text("Song Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = customArtist,
                        onValueChange = { customArtist = it },
                        label = { Text("Artist Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    showManualSearch = false
                    onSelectProviderAndFetch(track, selectedProvider, customTitle.trim(), customArtist.trim())
                }) {
                    Text("Fetch Lyrics")
                }
            },
            dismissButton = {
                TextButton(onClick = { showManualSearch = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppleMusicLyricsViewer(
    track: TrackEntity,
    parsed: com.example.orng.lyrics.ParsedLyrics,
    activeIdx: Int,
    positionMs: Long,
    offsetMs: Long,
    showTranslation: Boolean,
    isLoading: Boolean,
    onToggleTranslation: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onNudgeOffset: (Long) -> Unit,
    onAutoFetch: () -> Unit,
    onOpenStudio: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val listState = rememberLazyListState()
    var autoFollow by remember { mutableStateOf(true) }

    LaunchedEffect(activeIdx, autoFollow) {
        if (autoFollow && activeIdx >= 0 && activeIdx < parsed.lines.size) {
            listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0))
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Sync offset & translation control pills (FlowRow, zero horizontal swipe)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            GlassActionPill(text = if (autoFollow) "Follow: ON" else "Follow: OFF", onClick = { autoFollow = !autoFollow })
            GlassActionPill(text = "-250ms", onClick = { onNudgeOffset(-250L) })
            GlassActionPill(text = "${if (offsetMs >= 0) "+" else ""}${offsetMs}ms", onClick = {})
            GlassActionPill(text = "+250ms", onClick = { onNudgeOffset(250L) })
            GlassActionPill(
                text = if (showTranslation) "Trans: ON" else "Trans: OFF",
                onClick = onToggleTranslation
            )
        }

        if (parsed.lines.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(
                        imageVector = RetroMuseIcons.LyricsQuote,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = if (isLoading) "Searching synced lyrics online..." else "No embedded or cached lyrics for \"${track.title}\"",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont),
                        color = Color.White
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = onAutoFetch) {
                            Text("Auto-Find Online")
                        }
                        OutlinedButton(onClick = onOpenStudio) {
                            Text("LRC Studio", color = Color.White)
                        }
                    }
                }
            }
            return@Column
        }

        // Apple Music large expressive synced lyric stream
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("lyrics_list"),
            contentPadding = PaddingValues(top = 24.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            itemsIndexed(parsed.lines, key = { idx, line -> "${idx}_${line.timestampMs}" }) { idx, line ->
                val isActive = idx == activeIdx
                val isPast = activeIdx >= 0 && idx < activeIdx
                val scale by animateFloatAsState(
                    targetValue = if (isActive) 1.04f else 0.96f,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                    label = "lyric_scale"
                )
                val targetAlpha = when {
                    isActive -> 1f
                    isPast -> 0.42f
                    else -> 0.56f
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            alpha = targetAlpha
                        }
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            if (parsed.isSynced) onSeekMs(line.timestampMs)
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    if (isActive && line.words.isNotEmpty()) {
                        val adjPos = positionMs + parsed.embeddedOffsetMs + offsetMs
                        val annotated = buildAnnotatedString {
                            line.words.forEach { w ->
                                val spoken = adjPos >= w.timestampMs
                                withStyle(
                                    SpanStyle(
                                        color = if (spoken) Color.White else Color.White.copy(alpha = 0.45f),
                                        fontWeight = FontWeight.Black
                                    )
                                ) {
                                    append(w.text)
                                }
                            }
                        }
                        Text(
                            text = annotated,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = tokens.displayFont,
                                fontSize = 27.sp,
                                lineHeight = 33.sp
                            )
                        )
                    } else {
                        Text(
                            text = line.text,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = tokens.displayFont,
                                fontSize = if (isActive) 27.sp else 21.sp,
                                lineHeight = if (isActive) 33.sp else 27.sp,
                                fontWeight = if (isActive) FontWeight.Black else FontWeight.Bold
                            ),
                            color = Color.White
                        )
                    }
                    if (showTranslation && line.translation.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = line.translation,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = Color.White.copy(alpha = if (isActive) 0.88f else 0.52f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassActionPill(
    text: String,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.14f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold),
            color = Color.White
        )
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
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onTogglePlay,
                modifier = Modifier.weight(1f)
            ) {
                Icon(if (isPlaying) RetroMuseIcons.PauseSolid else RetroMuseIcons.PlaySolid, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isPlaying) "Pause" else "Play")
            }
            Button(
                onClick = {
                    val text = lines.getOrNull(stampIndex) ?: return@Button
                    stamped.add(LyricLine(timestampMs = positionMs, text = text))
                    stampIndex = (stampIndex + 1).coerceAtMost(lines.size)
                },
                enabled = stampIndex < lines.size,
                modifier = Modifier.weight(1.3f).testTag("stamp_line_btn")
            ) {
                Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Stamp ${LrcParser.formatTimestamp(positionMs)}")
            }
        }

        if (lines.isNotEmpty() && stampIndex < lines.size) {
            OrngCard(containerColor = tokens.palette.cardHighlight) {
                Text(
                    text = "Next line: ${lines[stampIndex]}",
                    modifier = Modifier.padding(10.dp),
                    style = MaterialTheme.typography.titleSmall,
                    color = Color(0xFF141218)
                )
            }
        }

        OutlinedTextField(
            value = rawText,
            onValueChange = { rawText = it },
            label = { Text("Paste plain lyrics or LRC tags", color = Color.White.copy(alpha = 0.8f)) },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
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
            OutlinedButton(
                onClick = {
                    val out = if (stamped.isNotEmpty()) LrcParser.exportLrc(stamped) else rawText
                    onExportLrc(out)
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.FileDownload, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Export .lrc", color = Color.White)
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
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.85f)
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            itemsIndexed(lines) { idx, txt ->
                val picked = selected.contains(idx)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (picked) tokens.palette.cardHighlight else Color.White.copy(alpha = 0.12f))
                        .clickable {
                            if (picked) selected.remove(idx)
                            else if (selected.size < 4) selected.add(idx)
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = txt,
                        color = if (picked) Color(0xFF141218) else Color.White,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    OrngPillBadge(
                        text = if (picked) "PICKED" else "ADD",
                        useMono = true,
                        bgColor = if (picked) Color(0xFF141218) else Color.White.copy(alpha = 0.18f),
                        contentColor = Color.White
                    )
                }
            }
        }
        Button(
            onClick = {
                val chosen = selected.sorted().mapNotNull { lines.getOrNull(it) }
                onExportPng(chosen.ifEmpty { lines.take(2) })
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Export Lyric Poster PNG")
        }
    }
}
