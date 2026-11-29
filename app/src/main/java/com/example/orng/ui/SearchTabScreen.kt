package com.example.orng.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

private enum class SearchScope(val label: String) {
    ALL("All"),
    YOUTUBE("YouTube Music"),
    VIDEOS("Videos"),
    SONGS("Local Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    FOLDERS("Folders"),
    PLAYLISTS("Playlists"),
    LYRICS("Lyrics")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchTabScreen(
    tracks: List<TrackEntity>,
    lyrics: List<LyricsEntity>,
    playlists: List<PlaylistEntity>,
    playlistRefs: List<PlaylistTrackCrossRef>,
    currentTrackId: String?,
    companionBuddyId: String,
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

    val recentSearches = remember(recentSearchesJson) {
        runCatching { Json.decodeFromString<List<String>>(recentSearchesJson) }.getOrDefault(emptyList())
    }

    fun recordRecent(term: String) {
        val clean = term.trim()
        if (clean.length < 2) return
        val updated = (listOf(clean) + recentSearches.filterNot { it.equals(clean, ignoreCase = true) }).take(10)
        onSaveRecentSearches(Json.encodeToString(updated))
    }

    fun runOnlineSearch(term: String, videosOnly: Boolean) {
        val clean = term.trim()
        if (clean.length < 2) {
            onlineResults = emptyList()
            return
        }
        scope.launch {
            onlineLoading = true
            onlineResults = YouTubeMusicService.searchMusic(clean, videosOnly = videosOnly)
            onlineLoading = false
        }
    }

    // Live debounced online search when typing
    LaunchedEffect(query, activeScope) {
        val clean = query.trim()
        if (clean.length >= 2 && (activeScope == SearchScope.ALL || activeScope == SearchScope.YOUTUBE || activeScope == SearchScope.VIDEOS)) {
            delay(450L)
            onlineLoading = true
            onlineResults = YouTubeMusicService.searchMusic(clean, videosOnly = activeScope == SearchScope.VIDEOS)
            onlineLoading = false
        } else if (clean.isEmpty()) {
            onlineResults = emptyList()
            onlineLoading = false
        }
    }

    val lyricsByTrack = remember(lyrics) { lyrics.associateBy { it.trackId } }
    val q = query.trim().lowercase()

    val matchingSongs = remember(tracks, q, lyricsByTrack) {
        if (q.isEmpty()) tracks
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
        tracks.groupBy { it.album }.entries
            .filter { (alb, _) -> q.isEmpty() || alb.lowercase().contains(q) }
            .take(12)
    }
    val matchingArtists = remember(tracks, q) {
        tracks.groupBy { it.artist }.entries
            .filter { (art, _) -> q.isEmpty() || art.lowercase().contains(q) }
            .take(12)
    }
    val matchingFolders = remember(tracks, q) {
        tracks.groupBy { it.folderLabel }.entries
            .filter { (fld, _) -> q.isEmpty() || fld.lowercase().contains(q) }
            .take(12)
    }
    val matchingPlaylists = remember(playlists, q) {
        playlists.filter { q.isEmpty() || it.name.lowercase().contains(q) }
    }
    val matchingLyricTracks = remember(tracks, lyricsByTrack, q) {
        tracks.mapNotNull { t ->
            val lrc = lyricsByTrack[t.id]?.lrcText ?: return@mapNotNull null
            if (lrc.isBlank()) return@mapNotNull null
            val snippet = lrc.lines()
                .map { it.replace(Regex("\\[[^\\]]*]"), "").replace(Regex("<[^>]*>"), "").trim() }
                .firstOrNull { line -> line.isNotBlank() && (q.isEmpty() || line.lowercase().contains(q)) }
            if (snippet != null || (q.isNotEmpty() && t.title.lowercase().contains(q))) t to (snippet ?: "Synced lyrics ready") else null
        }
    }

    val accountBadge = if (googleAccount.isSignedIn) {
        googleAccount.displayName.ifBlank { googleAccount.email }
    } else {
        "Guest · Tap to Sign in"
    }
    val downloadedAudioIds = remember(offlineDownloads) {
        offlineDownloads.filter { !it.isVideo }.map { it.videoId }.toSet()
    }
    val downloadedVideoIds = remember(offlineDownloads) {
        offlineDownloads.filter { it.isVideo }.map { it.videoId }.toSet()
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .brutalElasticOverscroll(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = statusBarTop + 10.dp, bottom = 160.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Neo-Brutalist SEARCH Header with Real Google Sign-In Square
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "YouTube Music · $accountBadge",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold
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
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (googleAccount.isSignedIn) Color(0xFFC7B8FF) else tokens.palette.cardHighlight)
                        .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                        .bouncyClick { onSignInGoogle() }
                        .testTag("search_google_signin_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (googleAccount.isSignedIn) {
                            googleAccount.displayName.firstOrNull()?.uppercase() ?: "G"
                        } else "G",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = Color(0xFF141218)
                    )
                }
            }
        }

        // Single-Framed Clean Search Bar (No Nested Double Border or Broken Shadow)
        item {
            OrngCard(containerColor = tokens.palette.surface) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = tokens.palette.ink,
                        modifier = Modifier.size(22.dp)
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                text = "Search songs, artists, albums, videos...",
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
                                fontWeight = FontWeight.Bold
                            ),
                            cursorBrush = SolidColor(tokens.palette.accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    recordRecent(query)
                                    runOnlineSearch(query, activeScope == SearchScope.VIDEOS)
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

        // Neo-Brutalist Scope Pills (Zero horizontal swipe, clean FlowRow)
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
                        onClick = { activeScope = sc },
                        modifier = Modifier.testTag("search_scope_${sc.name}")
                    )
                }
            }
        }

        // FROM YOUR SEARCHES (when search input is empty)
        if (q.isEmpty() && recentSearches.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "FROM YOUR SEARCHES",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        ),
                        color = tokens.palette.inkMuted
                    )
                    Text(
                        text = "Clear all",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.palette.accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .bouncyClick { onSaveRecentSearches("[]") }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            items(recentSearches, key = { "rec_$it" }) { term ->
                OrngCard(onClick = {
                    query = term
                    runOnlineSearch(term, activeScope == SearchScope.VIDEOS)
                }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(tokens.palette.cardHighlight)
                                .border(1.8.dp, tokens.palette.ink, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.History, contentDescription = null, tint = Color(0xFF141218), modifier = Modifier.size(18.dp))
                        }
                        Text(
                            text = term,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = tokens.palette.ink,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // ONLINE YOUTUBE MUSIC & AD-FREE VIDEO RESULTS
        if (q.length >= 2 && (activeScope == SearchScope.ALL || activeScope == SearchScope.YOUTUBE || activeScope == SearchScope.VIDEOS)) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = tokens.palette.accent, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (activeScope == SearchScope.VIDEOS) "YOUTUBE VIDEOS" else "YOUTUBE MUSIC ONLINE",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = tokens.palette.ink
                        )
                    }
                    OrngPillBadge(
                        text = if (onlineLoading) "SEARCHING" else "${onlineResults.size} ONLINE",
                        useMono = true,
                        bgColor = tokens.palette.cardHighlight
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
                                "Searching YouTube Music...",
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.palette.inkMuted
                            )
                        }
                    }
                }
            } else if (onlineResults.isNotEmpty()) {
                items(onlineResults.take(10), key = { "yt_${it.videoId}" }) { ytItem ->
                    YouTubeMusicTrackCard(
                        item = ytItem,
                        activeAudioTask = activeDownloads["a_${ytItem.videoId}"],
                        activeVideoTask = activeDownloads["v_${ytItem.videoId}"],
                        isAudioDownloaded = downloadedAudioIds.contains(ytItem.videoId),
                        isVideoDownloaded = downloadedVideoIds.contains(ytItem.videoId),
                        onPlayAudio = {
                            recordRecent(query)
                            onPlayYouTubeAudio(ytItem)
                        },
                        onWatchVideo = {
                            recordRecent(query)
                            onWatchYouTubeVideo(ytItem)
                        },
                        onSave = {
                            recordRecent(query)
                            onSaveYouTubeTrack(ytItem)
                        },
                        onDownloadAudio = {
                            recordRecent(query)
                            onDownloadYouTubeMedia(ytItem, false)
                        },
                        onDownloadVideo = {
                            recordRecent(query)
                            onDownloadYouTubeMedia(ytItem, true)
                        }
                    )
                }
            }
        }

        // LOCAL LIBRARY RESULTS
        if (tracks.isEmpty() && q.isEmpty()) {
            item {
                OrngCard(windowTitle = "LOCAL + ONLINE SEARCH", onClick = onPickFiles) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Search Online Anytime or Import Local Audio",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                            color = tokens.palette.ink
                        )
                        Text(
                            text = "Type any song, artist, or music video above to search YouTube Music, or import local tracks & folders.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.palette.inkMuted
                        )
                        Button(onClick = onPickFiles) {
                            Text("Import Local Audio Files")
                        }
                    }
                }
            }
        } else if (tracks.isNotEmpty() && activeScope != SearchScope.YOUTUBE && activeScope != SearchScope.VIDEOS) {
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(tokens.palette.accent)
                            .border(2.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                            .bouncyClick {
                                matchingSongs.firstOrNull()?.let { onPlayTrack(it, matchingSongs) }
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Play matches", tint = tokens.palette.onAccent, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Play (${matchingSongs.size})",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                            color = tokens.palette.onAccent
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(tokens.palette.cardHighlight)
                            .border(2.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                            .bouncyClick {
                                matchingSongs.shuffled().let { list ->
                                    list.firstOrNull()?.let { onPlayTrack(it, list) }
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle matches", tint = Color(0xFF141218), modifier = Modifier.size(16.dp))
                        Text(
                            text = "Shuffle",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                            color = Color(0xFF141218)
                        )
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
                                    Text(album, style = MaterialTheme.typography.titleMedium, color = tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${list.first().artist} · ${list.size} tracks", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                                }
                                OrngPillBadge(text = "Play")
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
                                    Text(artist, style = MaterialTheme.typography.titleMedium, color = tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${list.size} songs", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                                }
                                OrngPillBadge(text = "Play")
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
                                    Text(folder, style = MaterialTheme.typography.titleMedium, color = tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${list.size} files", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                                }
                                OrngPillBadge(text = "Play")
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
                                    Text(pl.name, style = MaterialTheme.typography.titleMedium, color = tokens.palette.ink)
                                    Text("${list.size} tracks", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                                }
                                OrngPillBadge(text = "Play")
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
                                    Text(track.title, style = MaterialTheme.typography.titleMedium, color = tokens.palette.ink, maxLines = 1)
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
}
