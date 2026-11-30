package com.example.orng.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.auth.GoogleAccountSnapshot
import com.example.orng.data.LyricsEntity
import com.example.orng.data.PlaylistEntity
import com.example.orng.data.PlaylistTrackCrossRef
import com.example.orng.data.TrackEntity
import com.example.orng.online.DownloadTaskProgress
import com.example.orng.online.OfflineDownloadItem
import com.example.orng.online.YouTubeMusicService
import com.example.orng.online.YtMusicItem
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private enum class SearchScope(val label: String, val chipColor: Color) {
    ALL("All", Color(0xFFCCFF00)),
    ONLINE("Online Audio", Color(0xFFFF9DE2)),
    SONGS("Local Songs", Color(0xFF7CD4FF)),
    ALBUMS("Albums", Color(0xFFFFD84D)),
    ARTISTS("Artists", Color(0xFFC7B8FF)),
    FOLDERS("Folders", Color(0xFF8CFF9B)),
    PLAYLISTS("Playlists", Color(0xFFFF9F68)),
    LYRICS("Lyrics", Color(0xFFFFB3EB))
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun SearchTabScreen(
    tracks: List<TrackEntity>,
    lyrics: List<LyricsEntity>,
    playlists: List<PlaylistEntity>,
    playlistRefs: List<PlaylistTrackCrossRef>,
    currentTrackId: String?,
    companionBuddyId: String = "rubber_cloud",
    googleAccount: GoogleAccountSnapshot = GoogleAccountSnapshot(),
    offlineDownloads: List<OfflineDownloadItem> = emptyList(),
    activeDownloads: Map<String, DownloadTaskProgress> = emptyMap(),
    recentSearchesJson: String = "[]",
    onSaveRecentSearches: (String) -> Unit = {},
    onPlayTrack: (TrackEntity, List<TrackEntity>?) -> Unit,
    onPlayNext: (TrackEntity) -> Unit,
    onAddToQueue: (TrackEntity) -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit,
    onEditTags: (TrackEntity) -> Unit,
    onPickFiles: () -> Unit,
    onSignInGoogle: () -> Unit = {},
    onPlayYouTubeAudio: (YtMusicItem) -> Unit = {},
    onWatchYouTubeVideo: (YtMusicItem) -> Unit = {},
    onSaveYouTubeTrack: (YtMusicItem) -> Unit = {},
    onDownloadYouTubeMedia: (YtMusicItem, Boolean) -> Unit = { _, _ -> }
) {
    val tokens = LocalOrngTokens.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var activeScope by remember { mutableStateOf(SearchScope.ALL) }
    var onlineResults by remember { mutableStateOf<List<YtMusicItem>>(emptyList()) }
    var onlineLoading by remember { mutableStateOf(false) }
    var longPressedItem by remember { mutableStateOf<YtMusicItem?>(null) }

    val recentSearches = remember(recentSearchesJson) {
        runCatching { Json.decodeFromString<List<String>>(recentSearchesJson) }.getOrDefault(emptyList())
    }

    fun recordRecent(term: String) {
        val clean = term.trim()
        if (clean.length < 2) return
        val updated = (listOf(clean) + recentSearches.filterNot { it.equals(clean, ignoreCase = true) }).take(10)
        onSaveRecentSearches(Json.encodeToString(updated))
    }

    fun runOnlineSearch(term: String) {
        val clean = term.trim()
        if (clean.length < 2) {
            onlineResults = emptyList()
            return
        }
        scope.launch {
            onlineLoading = true
            onlineResults = YouTubeMusicService.searchMusic(clean, videosOnly = false)
            onlineLoading = false
        }
    }

    LaunchedEffect(query, activeScope) {
        val clean = query.trim()
        if (clean.length >= 2 && (activeScope == SearchScope.ALL || activeScope == SearchScope.ONLINE)) {
            delay(380L)
            onlineLoading = true
            onlineResults = YouTubeMusicService.searchMusic(clean, videosOnly = false)
            onlineLoading = false
        } else if (clean.isEmpty()) {
            onlineResults = emptyList()
            onlineLoading = false
        }
    }

    val lyricsByTrack = remember(lyrics) { lyrics.associateBy { it.trackId } }
    val q = query.trim().lowercase()

    val matchingSongs = remember(tracks, q, lyricsByTrack) {
        if (q.isEmpty()) emptyList()
        else tracks.filter { t ->
            t.title.lowercase().contains(q) ||
                t.artist.lowercase().contains(q) ||
                t.album.lowercase().contains(q) ||
                t.genre.lowercase().contains(q) ||
                t.moodTags.lowercase().contains(q) ||
                (lyricsByTrack[t.id]?.lrcText?.lowercase()?.contains(q) == true)
        }
    }

    val matchingAlbums = remember(tracks, q) {
        if (q.isEmpty()) emptyList()
        else tracks.groupBy { it.album }.entries
            .filter { (alb, _) -> alb.lowercase().contains(q) }
            .take(12)
    }
    val matchingArtists = remember(tracks, q) {
        if (q.isEmpty()) emptyList()
        else tracks.groupBy { it.artist }.entries
            .filter { (art, _) -> art.lowercase().contains(q) }
            .take(12)
    }
    val matchingFolders = remember(tracks, q) {
        if (q.isEmpty()) emptyList()
        else tracks.groupBy { it.folderLabel }.entries
            .filter { (fld, _) -> fld.lowercase().contains(q) }
            .take(12)
    }
    val matchingPlaylists = remember(playlists, q) {
        if (q.isEmpty()) emptyList()
        else playlists.filter { it.name.lowercase().contains(q) }
    }
    val matchingLyricTracks = remember(tracks, lyricsByTrack, q) {
        if (q.isEmpty()) emptyList()
        else tracks.mapNotNull { t ->
            val lrc = lyricsByTrack[t.id]?.lrcText ?: return@mapNotNull null
            if (lrc.isBlank()) return@mapNotNull null
            val snippet = lrc.lines()
                .map { it.replace(Regex("\\[[^\\]]*]"), "").replace(Regex("<[^>]*>"), "").trim() }
                .firstOrNull { line -> line.isNotBlank() && line.lowercase().contains(q) }
            if (snippet != null || t.title.lowercase().contains(q)) t to (snippet ?: "Synced lyrics ready") else null
        }
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .brutalElasticOverscroll(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = statusBarTop + 10.dp, bottom = 160.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "LOCAL CRATE & AUDIO-FIRST STREAM",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = tokens.palette.inkMuted
                )
                Text(
                    text = "SEARCH",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.sp
                    ),
                    color = tokens.palette.ink
                )
            }
        }

        // CHUNKY HARD-SHADOW NEO-BRUTALIST SEARCH BAR
        item {
            Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 4.dp, y = 4.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(tokens.palette.ink)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(tokens.palette.surface)
                        .border(2.4.dp, tokens.palette.ink, RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color(0xFFCCFF00))
                            .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(9.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = Color(0xFF111111),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                text = "Search songs, artists, albums, lyrics...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.palette.inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = tokens.palette.ink,
                                fontWeight = FontWeight.Black
                            ),
                            cursorBrush = SolidColor(tokens.palette.accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    recordRecent(query)
                                    runOnlineSearch(query)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("library_search_input")
                        )
                    }
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { query = "" },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Clear,
                                contentDescription = "Clear search",
                                tint = tokens.palette.ink,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // COLOR-CODED SCOPE PILLS
        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SearchScope.entries.forEach { sc ->
                    NeoBrutalOptionPill(
                        label = sc.label,
                        selected = activeScope == sc,
                        selectedColor = sc.chipColor,
                        onClick = { activeScope = sc },
                        modifier = Modifier.testTag("search_scope_${sc.name}")
                    )
                }
            }
        }

        // EMPTY / RECENT STATE
        if (q.isEmpty()) {
            if (recentSearches.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "RECENT SEARCHES",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            ),
                            color = tokens.palette.inkMuted
                        )
                        Text(
                            text = "CLEAR ALL",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = tokens.palette.accent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .bouncyClick { onSaveRecentSearches("[]") }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                items(recentSearches, key = { "rec_$it" }) { term ->
                    Box(modifier = Modifier.fillMaxWidth().padding(end = 3.dp, bottom = 3.dp)) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = 3.dp, y = 3.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(tokens.palette.ink)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(tokens.palette.surface)
                                .border(2.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
                                .bouncyClick {
                                    query = term
                                    runOnlineSearch(term)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFFFD84D))
                                    .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.History, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = term,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                color = tokens.palette.ink,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            } else {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = 4.dp, y = 4.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(tokens.palette.ink)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(tokens.palette.surface)
                                .border(2.4.dp, tokens.palette.ink, RoundedCornerShape(16.dp))
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            NeoBrutalWinkingMascot(size = 74.dp, isWinking = true, beatPulse = 0.25f)
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "READY TO SEARCH",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = tokens.palette.ink
                                )
                                Text(
                                    text = "Find local Hi-Res tracks, synced lyrics, albums, or stream audio online.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.palette.inkMuted
                                )
                                if (tracks.isEmpty()) {
                                    BrutalMechanicalButton(
                                        onClick = onPickFiles,
                                        containerColor = Color(0xFFCCFF00),
                                        shadowOffset = 3.dp,
                                        cornerRadius = 10.dp,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = "IMPORT LOCAL AUDIO",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = Color(0xFF111111)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // AUDIO-FIRST ONLINE RESULTS (Tapping plays audio directly; long-press saves to crate)
        if (q.length >= 2 && (activeScope == SearchScope.ALL || activeScope == SearchScope.ONLINE)) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Headphones, contentDescription = null, tint = tokens.palette.accent, modifier = Modifier.size(18.dp))
                        Text(
                            text = "ONLINE AUDIO",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = tokens.palette.ink
                        )
                    }
                    OrngPillBadge(
                        text = if (onlineLoading) "SEARCHING" else "AUDIO FIRST",
                        useMono = true,
                        bgColor = Color(0xFFFF9DE2),
                        contentColor = Color(0xFF111111)
                    )
                }
            }
            if (onlineLoading) {
                item {
                    OrngCard {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp, color = tokens.palette.accent)
                            Text(
                                "Searching audio catalog...",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont),
                                color = tokens.palette.inkMuted
                            )
                        }
                    }
                }
            } else if (onlineResults.isNotEmpty()) {
                items(onlineResults.take(12), key = { "yt_${it.videoId}" }) { item ->
                    Box(modifier = Modifier.fillMaxWidth().padding(end = 3.dp, bottom = 3.dp)) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = 3.dp, y = 3.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(tokens.palette.ink)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(tokens.palette.surface)
                                .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
                                .combinedClickable(
                                    onClick = {
                                        recordRecent(query)
                                        onPlayYouTubeAudio(item)
                                    },
                                    onLongClick = { longPressedItem = item }
                                )
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF14151C))
                                    .border(2.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                            ) {
                                AsyncImage(
                                    model = item.thumbnailUrl,
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                    color = tokens.palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.artist,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.palette.inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (item.viewsText.isNotBlank()) {
                                    Text(
                                        text = item.viewsText,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.5.sp),
                                        color = tokens.palette.accent,
                                        maxLines = 1
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFCCFF00))
                                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Play Audio",
                                    tint = Color(0xFF111111),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // LOCAL LIBRARY RESULTS
        if (q.isNotEmpty() && activeScope != SearchScope.ONLINE) {
            if (matchingSongs.isNotEmpty()) {
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BrutalMechanicalButton(
                            onClick = { matchingSongs.firstOrNull()?.let { onPlayTrack(it, matchingSongs) } },
                            containerColor = Color(0xFFCCFF00),
                            shadowOffset = 3.dp,
                            cornerRadius = 10.dp,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play matches", tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                Text(
                                    text = "PLAY (${matchingSongs.size})",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = Color(0xFF111111)
                                )
                            }
                        }
                        BrutalMechanicalButton(
                            onClick = {
                                matchingSongs.shuffled().let { list ->
                                    list.firstOrNull()?.let { onPlayTrack(it, list) }
                                }
                            },
                            containerColor = Color(0xFFFFD84D),
                            shadowOffset = 3.dp,
                            cornerRadius = 10.dp,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle matches", tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                Text(
                                    text = "SHUFFLE",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = Color(0xFF111111)
                                )
                            }
                        }
                    }
                }
            }

            if (activeScope == SearchScope.ALL || activeScope == SearchScope.SONGS) {
                if (matchingSongs.isNotEmpty()) {
                    item {
                        Text(
                            "LOCAL SONGS (${matchingSongs.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                            color = tokens.palette.ink
                        )
                    }
                    items(matchingSongs, key = { "s_${it.id}" }) { track ->
                        TrackRowCard(
                            track = track,
                            query = query,
                            isCurrent = track.id == currentTrackId,
                            hasSyncedLyrics = lyricsByTrack[track.id]?.lrcText?.isNotBlank() == true,
                            onPlay = {
                                recordRecent(query)
                                onPlayTrack(track, matchingSongs)
                            },
                            onPlayNext = { onPlayNext(track) },
                            onAddToQueue = { onAddToQueue(track) },
                            onToggleFavorite = { onToggleFavorite(track) },
                            onEditTags = { onEditTags(track) }
                        )
                    }
                }
            }

            if (activeScope == SearchScope.ALL || activeScope == SearchScope.ALBUMS) {
                if (matchingAlbums.isNotEmpty()) {
                    item {
                        Text(
                            "ALBUMS (${matchingAlbums.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                            color = tokens.palette.ink
                        )
                    }
                    items(matchingAlbums, key = { "alb_${it.key}" }) { (album, list) ->
                        OrngCard(onClick = { list.firstOrNull()?.let { onPlayTrack(it, list) } }) {
                            Row(
                                Modifier.fillMaxWidth().padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AlbumMultiCoverArtwork(albumTracks = list, size = 48.dp, cornerRadius = 8.dp)
                                Column(Modifier.weight(1f)) {
                                    Text(album, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${list.first().artist} · ${list.size} tracks", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                                }
                                OrngPillBadge(text = "PLAY", bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF111111), useMono = true)
                            }
                        }
                    }
                }
            }

            if (activeScope == SearchScope.ALL || activeScope == SearchScope.ARTISTS) {
                if (matchingArtists.isNotEmpty()) {
                    item {
                        Text(
                            "ARTISTS (${matchingArtists.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                            color = tokens.palette.ink
                        )
                    }
                    items(matchingArtists, key = { "art_${it.key}" }) { (artist, list) ->
                        OrngCard(onClick = { list.firstOrNull()?.let { onPlayTrack(it, list) } }) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Rounded.Person, contentDescription = null, tint = tokens.palette.accent)
                                Column(Modifier.weight(1f)) {
                                    Text(artist, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${list.map { it.album }.distinct().size} albums · ${list.size} songs", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                                }
                                OrngPillBadge(text = "PLAY", bgColor = Color(0xFFC7B8FF), contentColor = Color(0xFF111111), useMono = true)
                            }
                        }
                    }
                }
            }

            if (activeScope == SearchScope.ALL || activeScope == SearchScope.FOLDERS) {
                if (matchingFolders.isNotEmpty()) {
                    item {
                        Text(
                            "FOLDERS (${matchingFolders.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                            color = tokens.palette.ink
                        )
                    }
                    items(matchingFolders, key = { "fld_${it.key}" }) { (folder, list) ->
                        OrngCard(onClick = { list.firstOrNull()?.let { onPlayTrack(it, list) } }) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Rounded.Folder, contentDescription = null, tint = tokens.palette.accent)
                                Column(Modifier.weight(1f)) {
                                    Text(folder, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${list.size} files", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                                }
                                OrngPillBadge(text = "PLAY", bgColor = Color(0xFF8CFF9B), contentColor = Color(0xFF111111), useMono = true)
                            }
                        }
                    }
                }
            }

            if (activeScope == SearchScope.ALL || activeScope == SearchScope.PLAYLISTS) {
                if (matchingPlaylists.isNotEmpty()) {
                    item {
                        Text(
                            "PLAYLISTS (${matchingPlaylists.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                            color = tokens.palette.ink
                        )
                    }
                    items(matchingPlaylists, key = { "pl_${it.id}" }) { pl ->
                        val ids = playlistRefs.filter { it.playlistId == pl.id }.map { it.trackId }.toSet()
                        val list = tracks.filter { ids.contains(it.id) }
                        OrngCard(onClick = { list.firstOrNull()?.let { onPlayTrack(it, list) } }) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = tokens.palette.accent)
                                Column(Modifier.weight(1f)) {
                                    Text(pl.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink)
                                    Text("${list.size} tracks", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                                }
                                OrngPillBadge(text = "PLAY", bgColor = Color(0xFFFF9F68), contentColor = Color(0xFF111111), useMono = true)
                            }
                        }
                    }
                }
            }

            if (activeScope == SearchScope.ALL || activeScope == SearchScope.LYRICS) {
                if (matchingLyricTracks.isNotEmpty()) {
                    item {
                        Text(
                            "LYRICS HITS (${matchingLyricTracks.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                            color = tokens.palette.ink
                        )
                    }
                    items(matchingLyricTracks, key = { "lyr_${it.first.id}" }) { (track, snippet) ->
                        OrngCard(onClick = { onPlayTrack(track, matchingSongs) }) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Rounded.Lyrics, contentDescription = null, tint = tokens.palette.accent)
                                Column(Modifier.weight(1f)) {
                                    Text(track.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink, maxLines = 1)
                                    Text("“$snippet”", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = tokens.palette.accent)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    // NEO-BRUTALIST LONG-PRESS ACTION SHEET (Audio-First)
    longPressedItem?.let { item ->
        ModalBottomSheet(
            onDismissRequest = { longPressedItem = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = tokens.palette.bg,
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            dragHandle = null
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(2.6.dp, tokens.palette.ink, RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                    .padding(16.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AsyncImage(
                        model = item.thumbnailUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(2.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                            color = tokens.palette.ink,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.artist,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = tokens.palette.inkMuted,
                            maxLines = 1
                        )
                    }
                }

                BrutalMechanicalButton(
                    onClick = {
                        longPressedItem = null
                        recordRecent(query)
                        onPlayYouTubeAudio(item)
                    },
                    containerColor = Color(0xFFCCFF00),
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Headphones, null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                        Text("PLAY AUDIO", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                    }
                }

                BrutalMechanicalButton(
                    onClick = {
                        longPressedItem = null
                        recordRecent(query)
                        onSaveYouTubeTrack(item)
                    },
                    containerColor = Color(0xFFFFD84D),
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.BookmarkAdd, null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                        Text("SAVE TO LIBRARY CRATE", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                    }
                }

                Spacer(Modifier.height(6.dp))
            }
        }
    }
}
