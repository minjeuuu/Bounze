package com.example.orng.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.auth.GoogleAccountSnapshot
import com.example.orng.auth.SavedYouTubeTrackDoc
import com.example.orng.online.DownloadTaskProgress
import com.example.orng.online.OfflineDownloadItem
import com.example.orng.online.YouTubeMusicService
import com.example.orng.online.YtMusicItem
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.launch

/**
 * Full YouTube Music, Ad-Free Video, Google Sign-In Cloud Sync & Offline Downloads Vault hub,
 * styled with bold high-contrast Neo-Brutalist square frames and bouncy tactile interactions.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YouTubeMusicHubScreen(
    googleAccount: GoogleAccountSnapshot,
    cloudSaved: List<SavedYouTubeTrackDoc>,
    offlineDownloads: List<OfflineDownloadItem>,
    activeDownloads: Map<String, DownloadTaskProgress>,
    onSignInGoogle: () -> Unit,
    onSignOutGoogle: () -> Unit,
    onPlayAudio: (YtMusicItem) -> Unit,
    onWatchVideo: (YtMusicItem) -> Unit,
    onSaveToLibrary: (YtMusicItem) -> Unit,
    onDownloadMedia: (YtMusicItem, Boolean) -> Unit,
    onPlayOfflineDownload: (OfflineDownloadItem) -> Unit,
    onDeleteOfflineDownload: (OfflineDownloadItem) -> Unit,
    onRemoveCloudSaved: (String) -> Unit,
    onShowToast: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val scope = rememberCoroutineScope()

    var section by remember { mutableStateOf("HOME") } // HOME, NEW_VIDEOS, RADIO, SEARCH, SAVED, OFFLINE
    var selectedMood by remember { mutableStateOf("Energize") }
    var selectedRadioGenre by remember { mutableStateOf("Pop Hits") }
    var searchQuery by remember { mutableStateOf("") }
    var items by remember { mutableStateOf<List<YtMusicItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var showAccountDialog by remember { mutableStateOf(false) }

    val downloadedAudioIds = remember(offlineDownloads) {
        offlineDownloads.filter { !it.isVideo }.map { it.videoId }.toSet()
    }
    val downloadedVideoIds = remember(offlineDownloads) {
        offlineDownloads.filter { it.isVideo }.map { it.videoId }.toSet()
    }

    val radioGenres = listOf("Pop Hits", "Lo-Fi & Chill", "Folk & Acoustic", "K-Pop", "Eurovision", "Indie Rock", "Electronic", "Jazz")

    fun loadFeed() {
        scope.launch {
            isLoading = true
            items = when (section) {
                "HOME" -> YouTubeMusicService.fetchMoodMix(selectedMood)
                "NEW_VIDEOS" -> YouTubeMusicService.fetchNewMusicVideos()
                "RADIO" -> YouTubeMusicService.fetchGenreRadio(selectedRadioGenre)
                "SEARCH" -> if (searchQuery.isNotBlank()) YouTubeMusicService.searchMusic(searchQuery, false) else YouTubeMusicService.fetchMoodMix("Feel good")
                else -> items
            }
            isLoading = false
        }
    }

    LaunchedEffect(section, selectedMood, selectedRadioGenre) {
        if (section == "HOME" || section == "NEW_VIDEOS" || section == "RADIO") {
            loadFeed()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("youtube_music_hub"),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 156.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Neo-Brutalist Top Header: Real Google Sign-In Status + Avatar Square + 6 Section Tabs
        item {
            OrngCard(containerColor = tokens.palette.surface) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (googleAccount.isSignedIn) Color(0xFFC7B8FF) else Color(0xFFCCFF00))
                                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                    .bouncyClick { showAccountDialog = true }
                                    .padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    if (googleAccount.isSignedIn) Icons.Rounded.CloudDone else Icons.Rounded.Login,
                                    contentDescription = null,
                                    tint = Color(0xFF111111),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (googleAccount.isSignedIn) {
                                        "Google Sync · ${googleAccount.displayName.ifBlank { googleAccount.email }}"
                                    } else {
                                        "Sign in with Google · Guest"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                    color = Color(0xFF111111),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = when (section) {
                                    "NEW_VIDEOS" -> "MUSIC VIDEOS"
                                    "RADIO" -> "RADIO MIX"
                                    "SEARCH" -> "YT SEARCH"
                                    "SAVED" -> "GOOGLE CLOUD"
                                    "OFFLINE" -> "OFFLINE VAULT"
                                    else -> "BOUNZE STREAM"
                                },
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.sp
                                ),
                                color = tokens.palette.ink
                            )
                        }

                        // Google Account Avatar / Sign-In Square
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (googleAccount.isSignedIn) Color(0xFFFF9DE2) else tokens.palette.cardHighlight)
                                .border(2.4.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                                .bouncyClick { showAccountDialog = true }
                                .testTag("yt_account_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (googleAccount.isSignedIn && !googleAccount.photoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = googleAccount.photoUrl,
                                    contentDescription = "Google Account",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else if (googleAccount.isSignedIn) {
                                Text(
                                    text = googleAccount.displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "G",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = Color(0xFF111111)
                                )
                            } else {
                                Icon(
                                    Icons.Rounded.AccountCircle,
                                    contentDescription = "Sign in with Google",
                                    tint = Color(0xFF111111),
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }

                    // 6 Bouncy Icon-Only Neo-Brutalist Square Section Tabs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val tabs = listOf(
                            Triple("HOME", Icons.Rounded.Home, "Home Mix"),
                            Triple("NEW_VIDEOS", Icons.Rounded.OndemandVideo, "Music Videos"),
                            Triple("RADIO", Icons.Rounded.Radio, "Genre Radio"),
                            Triple("SEARCH", Icons.Rounded.Search, "Search YouTube"),
                            Triple("SAVED", Icons.Rounded.CloudDone, "Google Cloud Saved"),
                            Triple("OFFLINE", Icons.Rounded.DownloadDone, "Offline Downloads")
                        )
                        tabs.forEach { (key, icon, cd) ->
                            val active = section == key
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) Color(0xFFCCFF00) else tokens.palette.surface2)
                                    .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                                    .bouncyClick { section = key }
                                    .testTag("yt_tab_${key.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    icon,
                                    contentDescription = cd,
                                    tint = if (active) Color(0xFF111111) else tokens.palette.ink,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Active Offline Downloads Progress Banner (visible across all tabs when downloading!)
        if (activeDownloads.isNotEmpty()) {
            item {
                OrngCard(containerColor = Color(0xFFFFD84D)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "DOWNLOADING FOR OFFLINE (${activeDownloads.size})",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = Color(0xFF111111)
                        )
                        activeDownloads.values.forEach { task ->
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "${if (task.isVideo) "MP4" else "M4A"} · ${task.title}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                        color = Color(0xFF111111),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        task.status,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                        color = Color(0xFF111111)
                                    )
                                }
                                if (task.progress >= 0f) {
                                    LinearProgressIndicator(
                                        progress = { task.progress.coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                                        color = Color(0xFF111111),
                                        trackColor = Color(0x44111111)
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                                        color = Color(0xFF111111),
                                        trackColor = Color(0x44111111)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Contextual Bar or Special Sections (SAVED / OFFLINE)
        when (section) {
            "SAVED" -> {
                if (!googleAccount.isSignedIn) {
                    item {
                        OrngCard(containerColor = Color(0xFFFFD84D)) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    "SYNC WITH GOOGLE ACCOUNT",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = Color(0xFF111111)
                                )
                                Text(
                                    "Sign in with Google to sync your saved YouTube Music songs and music videos across devices.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF1A1A1A)
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF111111))
                                        .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                        .bouncyClick { onSignInGoogle() }
                                        .padding(horizontal = 18.dp, vertical = 11.dp)
                                        .testTag("yt_google_signin_cta")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.Login, contentDescription = null, tint = Color(0xFFCCFF00), modifier = Modifier.size(18.dp))
                                        Text(
                                            "SIGN IN WITH GOOGLE",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                            color = Color(0xFFCCFF00)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else if (cloudSaved.isEmpty()) {
                    item {
                        OrngCard {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    "No Cloud Saved Tracks Yet",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                    color = tokens.palette.ink
                                )
                                Text(
                                    "Tap + on any YouTube Music track or video to sync it to your Google Cloud vault.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.palette.inkMuted
                                )
                            }
                        }
                    }
                } else {
                    items(cloudSaved, key = { "cloud_${it.videoId}" }) { doc ->
                        val ytItem = doc.toYtItem()
                        YouTubeMusicTrackCard(
                            item = ytItem,
                            activeAudioTask = activeDownloads["a_${ytItem.videoId}"],
                            activeVideoTask = activeDownloads["v_${ytItem.videoId}"],
                            isAudioDownloaded = downloadedAudioIds.contains(ytItem.videoId),
                            isVideoDownloaded = downloadedVideoIds.contains(ytItem.videoId),
                            onPlayAudio = { onPlayAudio(ytItem) },
                            onWatchVideo = { onWatchVideo(ytItem) },
                            onSave = { onRemoveCloudSaved(doc.videoId) },
                            saveIconIsDelete = true,
                            onDownloadAudio = { onDownloadMedia(ytItem, false) },
                            onDownloadVideo = { onDownloadMedia(ytItem, true) }
                        )
                    }
                }
            }

            "OFFLINE" -> {
                if (offlineDownloads.isEmpty()) {
                    item {
                        OrngCard(containerColor = tokens.palette.surface) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, tint = tokens.palette.accent, modifier = Modifier.size(34.dp))
                                Text(
                                    "OFFLINE MEDIA VAULT EMPTY",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = tokens.palette.ink
                                )
                                Text(
                                    "Tap M4A or MP4 on any online song or video to download it straight to your phone for 100% offline playback.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.palette.inkMuted
                                )
                            }
                        }
                    }
                } else {
                    items(offlineDownloads, key = { it.id }) { dl ->
                        OfflineDownloadCard(
                            item = dl,
                            onPlay = { onPlayOfflineDownload(dl) },
                            onDelete = { onDeleteOfflineDownload(dl) }
                        )
                    }
                }
            }

            else -> {
                // Contextual Filter Bar (Mood Pills / Radio Genres / Search Field / Video Banner)
                item {
                    when (section) {
                        "HOME" -> {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(YouTubeMusicService.moodPresets) { (mood, _) ->
                                    val selected = selectedMood == mood
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (selected) Color(0xFF111111) else tokens.palette.surface)
                                            .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                                            .bouncyClick { selectedMood = mood }
                                            .padding(horizontal = 14.dp, vertical = 9.dp)
                                    ) {
                                        Text(
                                            text = mood,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                            color = if (selected) Color(0xFFCCFF00) else tokens.palette.ink
                                        )
                                    }
                                }
                            }
                        }
                        "RADIO" -> {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(radioGenres) { g ->
                                    val selected = selectedRadioGenre == g
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (selected) Color(0xFFFFD84D) else tokens.palette.surface)
                                            .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                                            .bouncyClick { selectedRadioGenre = g }
                                            .padding(horizontal = 14.dp, vertical = 9.dp)
                                    ) {
                                        Text(
                                            text = g,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                            color = if (selected) Color(0xFF111111) else tokens.palette.ink
                                        )
                                    }
                                }
                            }
                        }
                        "SEARCH" -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    modifier = Modifier.weight(1f).testTag("yt_search_field"),
                                    placeholder = { Text("Songs, videos, artists on YouTube...") },
                                    singleLine = true,
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { searchQuery = "" }) {
                                                Icon(Icons.Rounded.Clear, contentDescription = "Clear")
                                            }
                                        }
                                    }
                                )
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFCCFF00))
                                        .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                        .bouncyClick { loadFeed() }
                                        .testTag("yt_search_go"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Search, contentDescription = "Search", tint = Color(0xFF111111))
                                }
                            }
                        }
                        else -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFFFD84D))
                                    .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Shield, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                                Text(
                                    "Stream Hi-Fi EQ audio, watch music videos, or tap M4A / MP4 to save offline.",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                    color = Color(0xFF111111)
                                )
                            }
                        }
                    }
                }

                if (isLoading) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = tokens.palette.accent, strokeWidth = 3.dp)
                        }
                    }
                } else if (items.isEmpty()) {
                    item {
                        OrngCard {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (section == "SEARCH") "Search any song or music video" else "Connect to the internet to load YouTube Music",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.palette.ink
                                )
                                OutlinedButton(onClick = { loadFeed() }) {
                                    Text("Retry Feed")
                                }
                            }
                        }
                    }
                } else {
                    items(items, key = { "${it.videoId}_${it.title}" }) { ytItem ->
                        YouTubeMusicTrackCard(
                            item = ytItem,
                            activeAudioTask = activeDownloads["a_${ytItem.videoId}"],
                            activeVideoTask = activeDownloads["v_${ytItem.videoId}"],
                            isAudioDownloaded = downloadedAudioIds.contains(ytItem.videoId),
                            isVideoDownloaded = downloadedVideoIds.contains(ytItem.videoId),
                            onPlayAudio = { onPlayAudio(ytItem) },
                            onWatchVideo = { onWatchVideo(ytItem) },
                            onSave = { onSaveToLibrary(ytItem) },
                            onDownloadAudio = { onDownloadMedia(ytItem, false) },
                            onDownloadVideo = { onDownloadMedia(ytItem, true) }
                        )
                    }
                }
            }
        }
    }

    // Real Google Account Sign-In & Cloud Sync Modal (Zero Handle Text Input!)
    if (showAccountDialog) {
        AlertDialog(
            onDismissRequest = { showAccountDialog = false },
            containerColor = tokens.palette.surface,
            title = {
                Text(
                    if (googleAccount.isSignedIn) "GOOGLE ACCOUNT SYNCED" else "SIGN IN WITH GOOGLE",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = tokens.palette.ink
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (googleAccount.isSignedIn) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFCCFF00))
                                .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(Color(0xFFFF9DE2))
                                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(9.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!googleAccount.photoUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = googleAccount.photoUrl,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text(
                                        googleAccount.displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "G",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                        color = Color(0xFF111111)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    googleAccount.displayName.ifBlank { "Google Listener" },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                    color = Color(0xFF111111)
                                )
                                if (googleAccount.email.isNotBlank()) {
                                    Text(
                                        googleAccount.email,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF222222)
                                    )
                                }
                            }
                        }
                        Text(
                            "Cloud Saved tracks (${cloudSaved.size}) sync automatically to your Google account. Offline downloads (${offlineDownloads.size}) stay saved on your device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.palette.inkMuted
                        )
                    } else {
                        Text(
                            "Use Bounze in Guest Mode anytime, or sign in with your Google Account to sync saved YouTube Music songs and videos across devices.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.palette.inkMuted
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFCCFF00))
                                .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                .bouncyClick {
                                    showAccountDialog = false
                                    onSignInGoogle()
                                }
                                .padding(vertical = 13.dp)
                                .testTag("dialog_google_signin_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Login, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(20.dp))
                                Text(
                                    "CONTINUE WITH GOOGLE",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                    color = Color(0xFF111111)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (googleAccount.isSignedIn) {
                    TextButton(onClick = {
                        showAccountDialog = false
                        onSignOutGoogle()
                    }) {
                        Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Sign Out", fontWeight = FontWeight.Black)
                    }
                } else {
                    TextButton(onClick = {
                        showAccountDialog = false
                        onShowToast("Continuing in Guest Mode")
                    }) {
                        Text("Stay Guest", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showAccountDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun OfflineDownloadCard(
    item: OfflineDownloadItem,
    onPlay: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val sizeMb = String.format("%.1f MB", item.sizeBytes / (1024f * 1024f))
    Box(modifier = Modifier.fillMaxWidth().padding(end = 3.dp, bottom = 3.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 3.dp, y = 3.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.palette.ink)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.palette.surface)
                .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
                .bouncyClick { onPlay() }
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (item.isVideo) Color(0xFFFF9DE2) else Color(0xFFC7B8FF))
                    .border(2.dp, tokens.palette.ink, RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (!item.coverLocalPath.isNullOrBlank()) {
                    AsyncImage(
                        model = item.coverLocalPath,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        if (item.isVideo) Icons.Rounded.OndemandVideo else Icons.Rounded.DownloadDone,
                        contentDescription = null,
                        tint = Color(0xFF111111),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                    color = tokens.palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OrngPillBadge(
                        text = if (item.isVideo) "MP4 OFFLINE" else "M4A OFFLINE",
                        bgColor = if (item.isVideo) Color(0xFFFF9DE2) else Color(0xFFC7B8FF),
                        contentColor = Color(0xFF111111),
                        useMono = true
                    )
                    Text(
                        text = "${item.artist} · $sizeMb",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0xFFCCFF00))
                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                    .bouncyClick { onPlay() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (item.isVideo) Icons.Rounded.OndemandVideo else Icons.Rounded.PlayArrow,
                    contentDescription = "Play Offline",
                    tint = Color(0xFF111111),
                    modifier = Modifier.size(20.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(tokens.palette.surface2)
                    .border(2.dp, tokens.palette.ink, RoundedCornerShape(9.dp))
                    .bouncyClick { onDelete() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Offline File", tint = tokens.palette.danger, modifier = Modifier.size(19.dp))
            }
        }
    }
}

@Composable
fun YouTubeMusicTrackCard(
    item: YtMusicItem,
    onPlayAudio: () -> Unit,
    onWatchVideo: () -> Unit,
    onSave: () -> Unit,
    activeAudioTask: DownloadTaskProgress? = null,
    activeVideoTask: DownloadTaskProgress? = null,
    isAudioDownloaded: Boolean = false,
    isVideoDownloaded: Boolean = false,
    saveIconIsDelete: Boolean = false,
    onDownloadAudio: (() -> Unit)? = null,
    onDownloadVideo: (() -> Unit)? = null
) {
    val tokens = LocalOrngTokens.current
    Box(modifier = Modifier.fillMaxWidth().padding(end = 3.dp, bottom = 3.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 3.dp, y = 3.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.palette.ink)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.palette.surface)
                .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
                .bouncyClick { onPlayAudio() }
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(tokens.palette.surface2)
                        .border(2.dp, tokens.palette.ink, RoundedCornerShape(9.dp))
                ) {
                    if (item.thumbnailUrl.isNotBlank()) {
                        AsyncImage(
                            model = item.thumbnailUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                        color = tokens.palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(item.artist)
                            if (item.viewsText.isNotBlank()) append(" · ${item.viewsText}")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                // Play Audio (EQ + Karaoke)
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color(0xFFCCFF00))
                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                        .bouncyClick { onPlayAudio() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Play Audio", tint = Color(0xFF111111), modifier = Modifier.size(20.dp))
                }
                // Watch Ad-Free Video
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color(0xFFFF9DE2))
                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                        .bouncyClick { onWatchVideo() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.OndemandVideo, contentDescription = "Watch Video", tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                }
                // Save to Library & Google Cloud (or Remove)
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(tokens.palette.surface2)
                        .border(2.dp, tokens.palette.ink, RoundedCornerShape(9.dp))
                        .bouncyClick { onSave() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (saveIconIsDelete) Icons.Rounded.DeleteOutline else Icons.Rounded.Add,
                        contentDescription = if (saveIconIsDelete) "Remove Saved" else "Save to Library",
                        tint = if (saveIconIsDelete) tokens.palette.danger else tokens.palette.ink,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Offline Audio (M4A) & Offline Video (MP4) Download Bar
            if (onDownloadAudio != null || onDownloadVideo != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onDownloadAudio != null) {
                        val audioLabel = when {
                            activeAudioTask != null && activeAudioTask.progress >= 0f -> "M4A ${(activeAudioTask.progress * 100).toInt()}%"
                            activeAudioTask != null -> "M4A..."
                            isAudioDownloaded -> "M4A SAVED"
                            else -> "OFFLINE M4A"
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isAudioDownloaded) Color(0xFFC7B8FF) else tokens.palette.surface2)
                                .border(1.8.dp, tokens.palette.ink, RoundedCornerShape(8.dp))
                                .bouncyClick { onDownloadAudio() }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                if (isAudioDownloaded) Icons.Rounded.Check else Icons.Rounded.Download,
                                contentDescription = "Download Offline Audio",
                                tint = if (isAudioDownloaded) Color(0xFF111111) else tokens.palette.ink,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = audioLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.sp
                                ),
                                color = if (isAudioDownloaded) Color(0xFF111111) else tokens.palette.ink,
                                maxLines = 1
                            )
                        }
                    }
                    if (onDownloadVideo != null) {
                        val videoLabel = when {
                            activeVideoTask != null && activeVideoTask.progress >= 0f -> "MP4 ${(activeVideoTask.progress * 100).toInt()}%"
                            activeVideoTask != null -> "MP4..."
                            isVideoDownloaded -> "MP4 SAVED"
                            else -> "OFFLINE MP4"
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isVideoDownloaded) Color(0xFFFFD84D) else tokens.palette.surface2)
                                .border(1.8.dp, tokens.palette.ink, RoundedCornerShape(8.dp))
                                .bouncyClick { onDownloadVideo() }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                if (isVideoDownloaded) Icons.Rounded.Check else Icons.Rounded.Download,
                                contentDescription = "Download Offline Video",
                                tint = if (isVideoDownloaded) Color(0xFF111111) else tokens.palette.ink,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = videoLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.sp
                                ),
                                color = if (isVideoDownloaded) Color(0xFF111111) else tokens.palette.ink,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
