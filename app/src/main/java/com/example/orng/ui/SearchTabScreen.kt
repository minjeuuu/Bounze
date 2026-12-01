package com.example.orng.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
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
import androidx.compose.ui.graphics.Brush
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
import com.example.orng.online.OfflineMediaDownloader
import com.example.orng.online.YouTubeMusicService
import com.example.orng.online.YtMusicItem
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale

private enum class SearchScope(val label: String, val chipColor: Color) {
    ALL("All", Color(0xFFCCFF00)),
    ONLINE("Online Audio", Color(0xFFFF9DE2)),
    VIDEOS("Native Video", Color(0xFF7CD4FF)),
    SONGS("Local Songs", Color(0xFFA8F5D4)),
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
    var onlinePlaylistTitle by remember { mutableStateOf<String?>(null) }
    var onlineLoading by remember { mutableStateOf(false) }
    var longPressedItem by remember { mutableStateOf<YtMusicItem?>(null) }

    val recentSearches = remember(recentSearchesJson) {
        runCatching { Json.decodeFromString<List<String>>(recentSearchesJson) }.getOrDefault(emptyList())
    }

    val downloadedAudioIds = remember(offlineDownloads) {
        offlineDownloads.filter { !it.isVideo }.map { it.videoId }.toSet()
    }
    val downloadedVideoIds = remember(offlineDownloads) {
        offlineDownloads.filter { it.isVideo }.map { it.videoId }.toSet()
    }

    val quickDiscoveryChips = remember {
        listOf(
            "Lo-Fi Chill" to Color(0xFF7CD4FF),
            "K-Pop Hits 2026" to Color(0xFFFF9DE2),
            "Synthwave Drive" to Color(0xFFC7B8FF),
            "Global Top 50" to Color(0xFFCCFF00),
            "Indie Acoustic" to Color(0xFFFFD84D),
            "City Pop" to Color(0xFFFF9F68),
            "Focus Instrumental" to Color(0xFF8CFF9B),
            "Live Sessions" to Color(0xFFFDA4AF)
        )
    }

    val detectedDirectVideoId = remember(query) {
        YouTubeMusicService.extractYouTubeVideoId(query)
    }
    val detectedPlaylistId = remember(query) {
        YouTubeMusicService.extractPlaylistId(query)
    }

    fun recordRecent(term: String) {
        val clean = term.trim()
        if (clean.length < 2) return
        val updated = (listOf(clean) + recentSearches.filterNot { it.equals(clean, ignoreCase = true) }).take(10)
        onSaveRecentSearches(Json.encodeToString(updated))
    }

    fun removeRecent(term: String) {
        val updated = recentSearches.filterNot { it.equals(term, ignoreCase = true) }
        onSaveRecentSearches(Json.encodeToString(updated))
    }

    fun findActiveDownloadTask(videoId: String): DownloadTaskProgress? {
        return activeDownloads[OfflineMediaDownloader.taskKeyFor(videoId, true)]
            ?: activeDownloads[OfflineMediaDownloader.taskKeyFor(videoId, false)]
            ?: activeDownloads[videoId]
    }

    suspend fun fetchOnlineQuery(clean: String, videosOnly: Boolean) {
        onlineLoading = true
        val plId = YouTubeMusicService.extractPlaylistId(clean)
        if (plId != null) {
            val (plTitle, plItems) = YouTubeMusicService.fetchYouTubePlaylistItems(clean)
            onlinePlaylistTitle = plTitle
            onlineResults = plItems
        } else {
            onlinePlaylistTitle = null
            onlineResults = YouTubeMusicService.searchMusic(clean, videosOnly = videosOnly)
        }
        onlineLoading = false
    }

    fun runOnlineSearch(term: String) {
        val clean = term.trim()
        if (clean.length < 2) {
            onlineResults = emptyList()
            onlinePlaylistTitle = null
            return
        }
        scope.launch {
            fetchOnlineQuery(clean, videosOnly = activeScope == SearchScope.VIDEOS)
        }
    }

    val showOnlineSection = activeScope == SearchScope.ALL ||
        activeScope == SearchScope.ONLINE ||
        activeScope == SearchScope.VIDEOS

    LaunchedEffect(query, activeScope) {
        val clean = query.trim()
        if (clean.length >= 2 && showOnlineSection) {
            delay(360L)
            fetchOnlineQuery(clean, videosOnly = activeScope == SearchScope.VIDEOS)
        } else if (clean.isEmpty()) {
            onlineResults = emptyList()
            onlinePlaylistTitle = null
            onlineLoading = false
        }
    }

    val lyricsByTrack = remember(lyrics) { lyrics.associateBy { it.trackId } }
    val q = query.trim().lowercase(Locale.US)

    val matchingSongs = remember(tracks, q, lyricsByTrack) {
        if (q.isEmpty()) emptyList()
        else tracks.filter { t ->
            t.title.lowercase(Locale.US).contains(q) ||
                t.artist.lowercase(Locale.US).contains(q) ||
                t.album.lowercase(Locale.US).contains(q) ||
                t.genre.lowercase(Locale.US).contains(q) ||
                t.moodTags.lowercase(Locale.US).contains(q) ||
                (lyricsByTrack[t.id]?.lrcText?.lowercase(Locale.US)?.contains(q) == true)
        }
    }

    val matchingAlbums = remember(tracks, q) {
        if (q.isEmpty()) emptyList()
        else tracks.groupBy { it.album }.entries
            .filter { (alb, _) -> alb.lowercase(Locale.US).contains(q) }
            .take(12)
    }
    val matchingArtists = remember(tracks, q) {
        if (q.isEmpty()) emptyList()
        else tracks.groupBy { it.artist }.entries
            .filter { (art, _) -> art.lowercase(Locale.US).contains(q) }
            .take(12)
    }
    val matchingFolders = remember(tracks, q) {
        if (q.isEmpty()) emptyList()
        else tracks.groupBy { it.folderLabel }.entries
            .filter { (fld, _) -> fld.lowercase(Locale.US).contains(q) }
            .take(12)
    }
    val matchingPlaylists = remember(playlists, q) {
        if (q.isEmpty()) emptyList()
        else playlists.filter { it.name.lowercase(Locale.US).contains(q) }
    }
    val matchingLyricTracks = remember(tracks, lyricsByTrack, q) {
        if (q.isEmpty()) emptyList()
        else tracks.mapNotNull { t ->
            val lrc = lyricsByTrack[t.id]?.lrcText ?: return@mapNotNull null
            if (lrc.isBlank()) return@mapNotNull null
            val snippet = lrc.lines()
                .map { it.replace(Regex("\\[[^\\]]*]"), "").replace(Regex("<[^>]*>"), "").trim() }
                .firstOrNull { line -> line.isNotBlank() && line.lowercase(Locale.US).contains(q) }
            if (snippet != null || t.title.lowercase(Locale.US).contains(q)) t to (snippet ?: "Synced lyrics ready") else null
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
        // 1. HEADER WITH DIE-CUT STARBURST, STAMP & 1-TAP SIGN-IN
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeoBrutalCartoonSticker(
                        kind = BrutalStickerKind.STARBURST,
                        size = 36.dp,
                        primaryColor = Color(0xFFFF9DE2),
                        rotationDeg = -10f
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "LOCAL CRATE · NATIVE HD STREAM",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = tokens.palette.inkMuted
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "SEARCH",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 2.sp
                                ),
                                color = tokens.palette.ink
                            )
                            NeoBrutalCornerStamp(
                                text = "LIVE!",
                                bgColor = Color(0xFFCCFF00),
                                rotationDeg = -5f
                            )
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NeoBrutalOptionPill(
                        label = if (googleAccount.isSignedIn) "ACCOUNT" else "SIGN IN",
                        selected = true,
                        selectedColor = if (googleAccount.isSignedIn) Color(0xFFCCFF00) else Color(0xFF7CD4FF),
                        leadingIcon = if (googleAccount.isSignedIn) Icons.Rounded.CloudDone else Icons.Rounded.AccountCircle,
                        onClick = onSignInGoogle,
                        modifier = Modifier.testTag("search_header_signin_btn")
                    )
                    if (offlineDownloads.isNotEmpty()) {
                        OrngPillBadge(
                            text = "${offlineDownloads.size} VAULT",
                            bgColor = Color(0xFFFFD84D),
                            contentColor = Color(0xFF111111),
                            useMono = true
                        )
                    }
                }
            }
        }

        // 2. CHUNKY HARD-SHADOW NEO-BRUTALIST SEARCH BAR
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
                            imageVector = if (detectedDirectVideoId != null || detectedPlaylistId != null) {
                                Icons.Rounded.Link
                            } else {
                                Icons.Rounded.Search
                            },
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
                                text = "Search song, video, lyrics, or paste URL...",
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

        // 2B. DIRECT YOUTUBE VIDEO / PLAYLIST LINK LAUNCHER BANNER
        if (detectedDirectVideoId != null || detectedPlaylistId != null) {
            item {
                val directItem = remember(detectedDirectVideoId) {
                    detectedDirectVideoId?.let { vid ->
                        YtMusicItem(
                            videoId = vid,
                            title = "Direct Stream ($vid)",
                            artist = "Native Stream",
                            thumbnailUrl = "https://i.ytimg.com/vi/$vid/hqdefault.jpg",
                            isVideo = true
                        )
                    }
                }
                Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(x = 4.dp, y = 4.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF111111))
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF141620))
                            .border(2.4.dp, Color(0xFF7CD4FF), RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (detectedPlaylistId != null) Icons.Rounded.PlaylistPlay else Icons.Rounded.Link,
                                contentDescription = null,
                                tint = Color(0xFFCCFF00),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (detectedPlaylistId != null) {
                                    "PLAYLIST URL DETECTED"
                                } else {
                                    "DIRECT STREAM LINK READY"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color(0xFFCCFF00),
                                modifier = Modifier.weight(1f)
                            )
                            NeoBrutalCartoonSticker(
                                kind = BrutalStickerKind.LIGHTNING,
                                size = 24.dp,
                                primaryColor = Color(0xFFFFD84D),
                                rotationDeg = 10f
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (directItem != null) {
                                BrutalMechanicalButton(
                                    onClick = {
                                        recordRecent(query)
                                        onPlayYouTubeAudio(directItem)
                                    },
                                    containerColor = Color(0xFFCCFF00),
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(vertical = 9.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Icon(Icons.Rounded.Headphones, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                        Text(
                                            "PLAY AUDIO",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                            color = Color(0xFF111111)
                                        )
                                    }
                                }
                                BrutalMechanicalButton(
                                    onClick = {
                                        recordRecent(query)
                                        onWatchYouTubeVideo(directItem)
                                    },
                                    containerColor = Color(0xFF7CD4FF),
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(vertical = 9.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Icon(Icons.Rounded.OndemandVideo, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                        Text(
                                            "WATCH HD",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                            color = Color(0xFF111111)
                                        )
                                    }
                                }
                            } else {
                                BrutalMechanicalButton(
                                    onClick = {
                                        recordRecent(query)
                                        runOnlineSearch(query)
                                    },
                                    containerColor = Color(0xFFCCFF00),
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(vertical = 10.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Rounded.PlaylistPlay, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                                        Text(
                                            "LOAD PLAYLIST TRACKS",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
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

        // 3. COLOR-CODED SCOPE PILLS + ZIGZAG ZINE DIVIDER
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                NeoBrutalDividerStrip(
                    style = BrutalDividerStyle.ZIGZAG,
                    accentColor = activeScope.chipColor,
                    height = 9.dp
                )
            }
        }

        // 3B. ONLINE / YOUTUBE SIGN-IN PROMPT STRIP (when signed out)
        if (!googleAccount.isSignedIn && (activeScope == SearchScope.ONLINE || activeScope == SearchScope.VIDEOS)) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(end = 3.dp, bottom = 3.dp)) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(x = 3.dp, y = 3.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF111111))
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF141620))
                            .border(2.2.dp, Color(0xFF7CD4FF), RoundedCornerShape(14.dp))
                            .bouncyClick(onSignInGoogle)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("search_online_signin_strip"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = null,
                                tint = Color(0xFF7CD4FF),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "SIGN IN TO SYNC ONLINE STREAMS & VAULT",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.5.sp
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color(0xFFCCFF00))
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "SIGN IN",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.sp
                                ),
                                color = Color(0xFF111111),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // 4. EMPTY / QUICK DISCOVERY / RECENT SEARCHES STATE
        if (q.isEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "INSTANT STREAM JUMPS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            ),
                            color = tokens.palette.inkMuted
                        )
                        NeoBrutalGeometricWaveRow()
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickDiscoveryChips.forEach { (term, col) ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(col)
                                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                    .bouncyClick {
                                        query = term
                                        recordRecent(term)
                                        runOnlineSearch(term)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = term.uppercase(Locale.US),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 9.5.sp
                                    ),
                                    color = Color(0xFF111111),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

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
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Remove recent search",
                                tint = tokens.palette.inkMuted,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { removeRecent(term) }
                            )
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
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(tokens.palette.surface)
                                .border(2.4.dp, tokens.palette.ink, RoundedCornerShape(16.dp))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                NeoBrutalComicSpeechBubble(
                                    text = "DROP A SONG, LYRIC OR URL!",
                                    bgColor = Color(0xFFFFD84D)
                                )
                                NeoBrutalCartoonSticker(
                                    kind = BrutalStickerKind.LIGHTNING,
                                    size = 30.dp,
                                    primaryColor = Color(0xFFCCFF00),
                                    rotationDeg = 12f
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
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
                                        text = "Find local Hi-Res tracks, synced lyrics, albums, or play native HD streams with fullscreen.",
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
        }

        // 5. NATIVE ONLINE AUDIO & VIDEO RESULTS
        if (q.length >= 2 && showOnlineSection) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            imageVector = if (activeScope == SearchScope.VIDEOS) Icons.Rounded.OndemandVideo else Icons.Rounded.Headphones,
                            contentDescription = null,
                            tint = tokens.palette.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = onlinePlaylistTitle?.uppercase(Locale.US)
                                ?: if (activeScope == SearchScope.VIDEOS) "NATIVE HD VIDEOS" else "ONLINE STREAMS",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = tokens.palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    OrngPillBadge(
                        text = when {
                            onlineLoading -> "SEARCHING"
                            activeScope == SearchScope.VIDEOS -> "FULLSCREEN HD"
                            else -> "AUDIO + VIDEO"
                        },
                        useMono = true,
                        bgColor = if (activeScope == SearchScope.VIDEOS) Color(0xFF7CD4FF) else Color(0xFFFF9DE2),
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
                                text = if (detectedPlaylistId != null) "Loading playlist tracks..." else "Searching native stream catalog...",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont),
                                color = tokens.palette.inkMuted
                            )
                        }
                    }
                }
            } else if (onlineResults.isNotEmpty()) {
                val topHit = onlineResults.first()
                item(key = "top_yt_${topHit.videoId}") {
                    SearchTopStreamSpotlightCard(
                        item = topHit,
                        isSavedOffline = downloadedAudioIds.contains(topHit.videoId) || downloadedVideoIds.contains(topHit.videoId),
                        activeTask = findActiveDownloadTask(topHit.videoId),
                        onPlayAudio = {
                            recordRecent(query)
                            onPlayYouTubeAudio(topHit)
                        },
                        onWatchVideo = {
                            recordRecent(query)
                            onWatchYouTubeVideo(topHit)
                        },
                        onLongPress = { longPressedItem = topHit }
                    )
                }

                val restOnline = onlineResults.drop(1).take(15)
                itemsIndexed(restOnline, key = { idx, item -> "yt_${item.videoId}_$idx" }) { _, item ->
                    val isAudioSaved = downloadedAudioIds.contains(item.videoId)
                    val isVideoSaved = downloadedVideoIds.contains(item.videoId)
                    val activeTask = findActiveDownloadTask(item.videoId)

                    Box(modifier = Modifier.fillMaxWidth().padding(end = 3.dp, bottom = 3.dp)) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = 3.dp, y = 3.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(tokens.palette.ink)
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(tokens.palette.surface)
                                .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
                                .combinedClickable(
                                    onClick = {
                                        recordRecent(query)
                                        if (activeScope == SearchScope.VIDEOS) onWatchYouTubeVideo(item)
                                        else onPlayYouTubeAudio(item)
                                    },
                                    onLongClick = { longPressedItem = item }
                                )
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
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
                                    if (isAudioSaved || isVideoSaved) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .background(Color(0xFFCCFF00))
                                                .padding(2.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.OfflinePin,
                                                contentDescription = "Saved offline",
                                                tint = Color(0xFF111111),
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }
                                    if (item.durationSec > 0L) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .background(Color(0xD9111111))
                                                .padding(horizontal = 4.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = formatDurationMs(item.durationSec * 1000L),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 8.sp
                                                ),
                                                color = Color.White
                                            )
                                        }
                                    }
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
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontSize = 9.sp
                                            ),
                                            color = tokens.palette.accent,
                                            maxLines = 1
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(Color(0xFFCCFF00))
                                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                                        .bouncyClick {
                                            recordRecent(query)
                                            onPlayYouTubeAudio(item)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Play Audio",
                                        tint = Color(0xFF111111),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(Color(0xFF7CD4FF))
                                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                                        .bouncyClick {
                                            recordRecent(query)
                                            onWatchYouTubeVideo(item)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.OndemandVideo,
                                        contentDescription = "Watch Native HD",
                                        tint = Color(0xFF111111),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            if (activeTask != null) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = activeTask.status.uppercase(Locale.US),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 8.5.sp
                                        ),
                                        color = tokens.palette.accent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(tokens.palette.surface2)
                                            .border(1.dp, tokens.palette.ink, RoundedCornerShape(3.dp))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth(
                                                    if (activeTask.progress >= 0f) activeTask.progress.coerceIn(0.05f, 1f) else 0.45f
                                                )
                                                .background(Color(0xFFCCFF00))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. LOCAL LIBRARY RESULTS
        if (q.isNotEmpty() && activeScope != SearchScope.ONLINE && activeScope != SearchScope.VIDEOS) {
            if (showOnlineSection && onlineResults.isNotEmpty() && matchingSongs.isNotEmpty()) {
                item {
                    NeoBrutalDividerStrip(
                        style = BrutalDividerStyle.CHECKER,
                        accentColor = Color(0xFFCCFF00),
                        height = 8.dp
                    )
                }
            }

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
                                    Text("\"$snippet\"", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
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

    // NEO-BRUTALIST LONG-PRESS ACTION SHEET (Native Audio + Native HD Video + Offline Downloads)
    longPressedItem?.let { item ->
        val audioSaved = downloadedAudioIds.contains(item.videoId)
        val videoSaved = downloadedVideoIds.contains(item.videoId)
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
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
                    NeoBrutalCartoonSticker(
                        kind = BrutalStickerKind.CASSETTE,
                        size = 36.dp,
                        primaryColor = Color(0xFFFF9DE2),
                        rotationDeg = 8f
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BrutalMechanicalButton(
                        onClick = {
                            longPressedItem = null
                            recordRecent(query)
                            onPlayYouTubeAudio(item)
                        },
                        containerColor = Color(0xFFCCFF00),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Headphones, null, tint = Color(0xFF111111), modifier = Modifier.size(17.dp))
                            Text(
                                "PLAY AUDIO",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = Color(0xFF111111)
                            )
                        }
                    }

                    BrutalMechanicalButton(
                        onClick = {
                            longPressedItem = null
                            recordRecent(query)
                            onWatchYouTubeVideo(item)
                        },
                        containerColor = Color(0xFF7CD4FF),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.OndemandVideo, null, tint = Color(0xFF111111), modifier = Modifier.size(17.dp))
                            Text(
                                "WATCH HD",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = Color(0xFF111111)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BrutalMechanicalButton(
                        onClick = {
                            longPressedItem = null
                            onDownloadYouTubeMedia(item, false)
                        },
                        containerColor = if (audioSaved) Color(0xFF8CFF9B) else tokens.palette.surface,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(
                                if (audioSaved) Icons.Rounded.OfflinePin else Icons.Rounded.Download,
                                contentDescription = null,
                                tint = if (audioSaved) Color(0xFF111111) else tokens.palette.ink,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                if (audioSaved) "M4A SAVED" else "SAVE M4A",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                                color = if (audioSaved) Color(0xFF111111) else tokens.palette.ink
                            )
                        }
                    }

                    BrutalMechanicalButton(
                        onClick = {
                            longPressedItem = null
                            onDownloadYouTubeMedia(item, true)
                        },
                        containerColor = if (videoSaved) Color(0xFF8CFF9B) else tokens.palette.surface,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(
                                if (videoSaved) Icons.Rounded.OfflinePin else Icons.Rounded.Download,
                                contentDescription = null,
                                tint = if (videoSaved) Color(0xFF111111) else tokens.palette.ink,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                if (videoSaved) "MP4 SAVED" else "SAVE HD MP4",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                                color = if (videoSaved) Color(0xFF111111) else tokens.palette.ink
                            )
                        }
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
                    contentPadding = PaddingValues(vertical = 11.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.BookmarkAdd, null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                        Text(
                            "SAVE TO LIBRARY CRATE",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = Color(0xFF111111)
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SearchTopStreamSpotlightCard(
    item: YtMusicItem,
    isSavedOffline: Boolean,
    activeTask: DownloadTaskProgress?,
    onPlayAudio: () -> Unit,
    onWatchVideo: () -> Unit,
    onLongPress: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Box(modifier = Modifier.fillMaxWidth().padding(end = 5.dp, bottom = 5.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 5.dp, y = 5.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(tokens.palette.ink)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF13151F))
                .border(2.6.dp, tokens.palette.ink, RoundedCornerShape(18.dp))
                .combinedClickable(
                    onClick = onPlayAudio,
                    onLongClick = onLongPress
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp)
            ) {
                if (item.thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = item.thumbnailUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color(0x550A0B10),
                                0.55f to Color(0x280A0B10),
                                1.0f to Color(0xF013151F)
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OrngPillBadge(
                        text = "TOP STREAM MATCH",
                        bgColor = Color(0xFFCCFF00),
                        contentColor = Color(0xFF111111),
                        useMono = true
                    )
                    if (isSavedOffline) {
                        OrngPillBadge(
                            text = "OFFLINE READY",
                            bgColor = Color(0xFF8CFF9B),
                            contentColor = Color(0xFF111111),
                            useMono = true
                        )
                    } else if (item.durationSec > 0L) {
                        OrngPillBadge(
                            text = formatDurationMs(item.durationSec * 1000L),
                            bgColor = Color(0xCC111111),
                            contentColor = Color.White,
                            useMono = true
                        )
                    }
                }

                NeoBrutalCartoonSticker(
                    kind = BrutalStickerKind.RETRO_TV,
                    size = 34.dp,
                    primaryColor = Color(0xFF7CD4FF),
                    secondaryColor = Color(0xFFCCFF00),
                    rotationDeg = 8f,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(item.artist)
                            if (item.viewsText.isNotBlank()) append(" · ${item.viewsText}")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color(0xFFCCFF00),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (activeTask != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFF252836))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(
                                if (activeTask.progress >= 0f) activeTask.progress.coerceIn(0.05f, 1f) else 0.45f
                            )
                            .background(Color(0xFFCCFF00))
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BrutalMechanicalButton(
                    onClick = onPlayAudio,
                    containerColor = Color(0xFFCCFF00),
                    shadowOffset = 2.dp,
                    cornerRadius = 10.dp,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 9.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.Headphones, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                        Text(
                            "PLAY AUDIO",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.5.sp
                            ),
                            color = Color(0xFF111111)
                        )
                    }
                }
                BrutalMechanicalButton(
                    onClick = onWatchVideo,
                    containerColor = Color(0xFF7CD4FF),
                    shadowOffset = 2.dp,
                    cornerRadius = 10.dp,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 9.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.OndemandVideo, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                        Text(
                            "WATCH HD",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.5.sp
                            ),
                            color = Color(0xFF111111)
                        )
                    }
                }
            }
        }
    }
}
