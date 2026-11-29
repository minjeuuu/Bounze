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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

/**
 * Account-Free YouTube Music, Charts, Curated Mixes & Ad-Free HD Video Hub.
 * Zero sign-in gates, zero horizontal scrolling, audio-first streaming.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YouTubeMusicHubScreen(
    googleAccount: GoogleAccountSnapshot = GoogleAccountSnapshot(),
    cloudSaved: List<SavedYouTubeTrackDoc> = emptyList(),
    offlineDownloads: List<OfflineDownloadItem> = emptyList(),
    activeDownloads: Map<String, DownloadTaskProgress> = emptyMap(),
    onSignInGoogle: () -> Unit = {},
    onSignOutGoogle: () -> Unit = {},
    onPlayAudio: (YtMusicItem) -> Unit,
    onWatchVideo: (YtMusicItem) -> Unit,
    onSaveToLibrary: (YtMusicItem) -> Unit = {},
    onDownloadMedia: (YtMusicItem, Boolean) -> Unit = { _, _ -> },
    onPlayOfflineDownload: (OfflineDownloadItem) -> Unit = {},
    onDeleteOfflineDownload: (OfflineDownloadItem) -> Unit = {},
    onRemoveCloudSaved: (String) -> Unit = {},
    onShowToast: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val scope = rememberCoroutineScope()

    var section by remember { mutableStateOf("HOME") }
    var selectedMood by remember { mutableStateOf("Energize") }
    var selectedChart by remember { mutableStateOf("Global Top 50") }
    var selectedCurated by remember { mutableStateOf("Midnight Drive") }
    var selectedRadioGenre by remember { mutableStateOf("Pop Hits") }
    var searchQuery by remember { mutableStateOf("") }
    var quickFilter by remember { mutableStateOf("") }
    var items by remember { mutableStateOf<List<YtMusicItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    val moodCards = remember {
        listOf(
            Triple("Energize", "HYPE", Color(0xFFCCFF00)),
            Triple("Feel good", "SUNNY", Color(0xFFFFD84D)),
            Triple("Relax", "LO-FI", Color(0xFF7CD4FF)),
            Triple("Workout", "PUMP", Color(0xFFFF6B57)),
            Triple("Focus", "STUDY", Color(0xFFC7B8FF)),
            Triple("Party", "CLUB", Color(0xFFFF9DE2)),
            Triple("Late Night", "CHILL", Color(0xFF4BE3B0)),
            Triple("Throwback", "RETRO", Color(0xFFFFB58A)),
            Triple("Acoustic", "UNPLUG", Color(0xFFE0E7FF)),
            Triple("Heartbreak", "MOOD", Color(0xFFFDA4AF)),
            Triple("Roadtrip", "CRUISE", Color(0xFFA8F5D4)),
            Triple("Hyper", "RUSH", Color(0xFFFFE548))
        )
    }

    val chartPacks = remember {
        listOf(
            Quad("Global Top 50", "WORLD", "global top 50 songs official audio 2026", Color(0xFFCCFF00)),
            Quad("K-Pop Hits", "SEOUL", "kpop top hits official audio mv 2026", Color(0xFFFF9DE2)),
            Quad("Eurovision", "STAGE", "eurovision song contest official audio", Color(0xFF7CD4FF)),
            Quad("J-Pop & Anime", "TOKYO", "jpop anime opening hits official audio", Color(0xFFFFD84D)),
            Quad("T-Pop & Asian", "BKK", "tpop asian pop hits official audio", Color(0xFFC7B8FF)),
            Quad("Indie & Alt", "ALT", "indie alternative songs official audio", Color(0xFF4BE3B0)),
            Quad("Pop Chart", "POP", "top pop songs hits official audio", Color(0xFFFF9F68)),
            Quad("Dance & EDM", "CLUB", "electronic dance edm hits official audio", Color(0xFFFDA4AF))
        )
    }

    val curatedMixes = remember {
        listOf(
            Quad("Midnight Drive", "00:00", "midnight synthwave chill drive music audio", Color(0xFFC7B8FF)),
            Quad("Rainy Window", "COZY", "rainy day acoustic piano lofi music audio", Color(0xFF7CD4FF)),
            Quad("Neon Arcade", "8-BIT", "retro arcade synth chiptune electronic music", Color(0xFFCCFF00)),
            Quad("Sunlit Café", "MORNING", "bossa nova cafe acoustic chill music audio", Color(0xFFFFD84D)),
            Quad("Vinyl Session", "33 RPM", "soul funk groove vinyl session music audio", Color(0xFFFF9F68)),
            Quad("Hyperpop Rush", "GLITCH", "hyperpop glitch pop energetic audio mix", Color(0xFFFF9DE2)),
            Quad("Dreamy Shoegaze", "HAZE", "dream pop shoegaze reverb songs audio", Color(0xFFE0E7FF)),
            Quad("Instrumental Focus", "FLOW", "instrumental ambient study focus beats audio", Color(0xFF4BE3B0)),
            Quad("Hype Workout", "MAX", "workout gym bass boost hype music audio", Color(0xFFFF6B57))
        )
    }

    val radioGenres = remember {
        listOf(
            "Pop Hits" to Color(0xFFCCFF00),
            "Lo-Fi & Chill" to Color(0xFF7CD4FF),
            "K-Pop" to Color(0xFFFF9DE2),
            "Eurovision" to Color(0xFFFFD84D),
            "Indie Rock" to Color(0xFFC7B8FF),
            "Electronic" to Color(0xFF4BE3B0),
            "Hip-Hop" to Color(0xFFFF9F68),
            "R&B Soul" to Color(0xFFFDA4AF),
            "Jazz" to Color(0xFFA8F5D4),
            "Synthwave" to Color(0xFFD8B4FE),
            "Acoustic" to Color(0xFFFDE68A),
            "Soundtracks" to Color(0xFF93C5FD),
            "City Pop" to Color(0xFFFFB58A),
            "Afrobeats" to Color(0xFF8BE28B),
            "Latin Pop" to Color(0xFFFF6B57)
        )
    }

    fun loadFeed() {
        scope.launch {
            isLoading = true
            quickFilter = ""
            items = when (section) {
                "HOME" -> YouTubeMusicService.fetchMoodMix(selectedMood)
                "CHARTS" -> {
                    val q = chartPacks.firstOrNull { it.first == selectedChart }?.third
                        ?: "top songs official audio"
                    YouTubeMusicService.searchMusic(q, videosOnly = false)
                }
                "CURATED" -> {
                    val q = curatedMixes.firstOrNull { it.first == selectedCurated }?.third
                        ?: "curated music mix official audio"
                    YouTubeMusicService.searchMusic(q, videosOnly = false)
                }
                "NEW_VIDEOS" -> YouTubeMusicService.fetchNewMusicVideos()
                "RADIO" -> YouTubeMusicService.fetchGenreRadio(selectedRadioGenre)
                "SEARCH" -> {
                    val q = searchQuery.trim()
                    when {
                        q.isBlank() -> emptyList()
                        YouTubeMusicService.extractPlaylistId(q) != null -> {
                            val (title, plItems) = YouTubeMusicService.fetchYouTubePlaylistItems(q)
                            if (plItems.isNotEmpty()) onShowToast("Loaded playlist: $title (${plItems.size})")
                            plItems
                        }
                        else -> YouTubeMusicService.searchMusic(q, videosOnly = false)
                    }
                }
                else -> items
            }
            isLoading = false
        }
    }

    LaunchedEffect(section, selectedMood, selectedChart, selectedCurated, selectedRadioGenre) {
        if (section != "SEARCH") {
            loadFeed()
        } else if (searchQuery.isBlank()) {
            items = emptyList()
        }
    }

    val displayedItems = remember(items, quickFilter) {
        val f = quickFilter.trim().lowercase()
        if (f.isEmpty()) items
        else items.filter {
            it.title.lowercase().contains(f) || it.artist.lowercase().contains(f)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .brutalElasticOverscroll()
            .testTag("youtube_music_hub"),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 156.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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
                            OrngPillBadge(
                                text = "AUDIO FIRST · NO ADS",
                                bgColor = Color(0xFFCCFF00),
                                contentColor = Color(0xFF111111),
                                useMono = true
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = when (section) {
                                    "CHARTS" -> "TOP CHARTS"
                                    "CURATED" -> "CURATED LAB"
                                    "NEW_VIDEOS" -> "MUSIC VIDEOS"
                                    "RADIO" -> "RADIO MIXES"
                                    "SEARCH" -> "YT SEARCH"
                                    else -> "YOUTUBE STREAM"
                                },
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.sp
                                ),
                                color = tokens.palette.ink
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(tokens.palette.cardHighlight)
                                .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                                .bouncyClick { loadFeed() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = "Refresh feed",
                                tint = Color(0xFF111111),
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }

                    val tabs = listOf(
                        Triple("HOME", Icons.Rounded.Home, "MOODS"),
                        Triple("CHARTS", Icons.Rounded.Leaderboard, "CHARTS"),
                        Triple("CURATED", Icons.Rounded.AutoAwesome, "MIXES"),
                        Triple("NEW_VIDEOS", Icons.Rounded.OndemandVideo, "VIDEOS"),
                        Triple("RADIO", Icons.Rounded.Radio, "RADIO"),
                        Triple("SEARCH", Icons.Rounded.Search, "SEARCH")
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        tabs.chunked(3).forEach { rowTabs ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowTabs.forEach { (key, icon, label) ->
                                    val active = section == key
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (active) Color(0xFFCCFF00) else tokens.palette.surface2)
                                            .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                                            .bouncyClick { section = key }
                                            .padding(horizontal = 8.dp, vertical = 9.dp)
                                            .testTag("yt_tab_${key.lowercase()}"),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            icon,
                                            contentDescription = label,
                                            tint = if (active) Color(0xFF111111) else tokens.palette.ink,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(Modifier.size(5.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 9.sp
                                            ),
                                            color = if (active) Color(0xFF111111) else tokens.palette.ink,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            when (section) {
                "HOME" -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "PICK YOUR MOOD MIX (${moodCards.size})",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            ),
                            color = tokens.palette.inkMuted
                        )
                        moodCards.chunked(3).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                row.forEach { (mood, tag, col) ->
                                    val selected = selectedMood == mood
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (selected) col else tokens.palette.surface)
                                            .border(
                                                width = if (selected) 2.6.dp else 1.8.dp,
                                                color = if (selected) Color(0xFF111111) else tokens.palette.borderColor,
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .bouncyClick { selectedMood = mood }
                                            .padding(horizontal = 8.dp, vertical = 9.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = tag,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 8.sp
                                            ),
                                            color = if (selected) Color(0xFF282433) else tokens.palette.inkMuted
                                        )
                                        Text(
                                            text = mood,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                            color = if (selected) Color(0xFF111111) else tokens.palette.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                "CHARTS" -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "GLOBAL & SCENE CHARTS (${chartPacks.size})",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            ),
                            color = tokens.palette.inkMuted
                        )
                        chartPacks.chunked(2).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                row.forEach { pack ->
                                    val title = pack.first
                                    val tag = pack.second
                                    val col = pack.fourth
                                    val selected = selectedChart == title
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (selected) col else tokens.palette.surface)
                                            .border(
                                                width = if (selected) 2.6.dp else 1.8.dp,
                                                color = if (selected) Color(0xFF111111) else tokens.palette.borderColor,
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .bouncyClick { selectedChart = title }
                                            .padding(horizontal = 10.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                            color = if (selected) Color(0xFF111111) else tokens.palette.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = tag,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.sp),
                                            color = if (selected) Color(0xFF111111) else tokens.palette.inkMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                "CURATED" -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "CURATED AESTHETIC MIXES (${curatedMixes.size})",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            ),
                            color = tokens.palette.inkMuted
                        )
                        curatedMixes.chunked(3).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                row.forEach { mix ->
                                    val title = mix.first
                                    val badge = mix.second
                                    val col = mix.fourth
                                    val selected = selectedCurated == title
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (selected) col else tokens.palette.surface)
                                            .border(
                                                width = if (selected) 2.6.dp else 1.8.dp,
                                                color = if (selected) Color(0xFF111111) else tokens.palette.borderColor,
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .bouncyClick { selectedCurated = title }
                                            .padding(horizontal = 8.dp, vertical = 9.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = badge,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.sp),
                                            color = if (selected) Color(0xFF282433) else tokens.palette.inkMuted
                                        )
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                            color = if (selected) Color(0xFF111111) else tokens.palette.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                "RADIO" -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "GENRE RADIO STATIONS (${radioGenres.size})",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            ),
                            color = tokens.palette.inkMuted
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            radioGenres.forEach { (genre, col) ->
                                val selected = selectedRadioGenre == genre
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) col else tokens.palette.surface)
                                        .border(
                                            width = if (selected) 2.4.dp else 1.8.dp,
                                            color = if (selected) Color(0xFF111111) else tokens.palette.borderColor,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .bouncyClick { selectedRadioGenre = genre }
                                        .padding(horizontal = 11.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = genre,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                        color = if (selected) Color(0xFF111111) else tokens.palette.ink
                                    )
                                }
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
                            placeholder = { Text("Search song, artist, or paste YT URL / playlist...") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { loadFeed() }),
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = ""; items = emptyList() }) {
                                        Icon(Icons.Rounded.Clear, contentDescription = "Clear")
                                    }
                                }
                            }
                        )
                        Box(
                            modifier = Modifier
                                .size(54.dp)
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
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                        Text(
                            "Ad-free audio-first streaming with 1-tap HD music video toggle.",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                            color = Color(0xFF111111)
                        )
                    }
                }
            }
        }

        if (!isLoading && items.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BrutalMechanicalButton(
                            onClick = { displayedItems.firstOrNull()?.let(onPlayAudio) },
                            containerColor = Color(0xFFCCFF00),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 9.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                                Text(
                                    "PLAY TOP (${displayedItems.size})",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = Color(0xFF111111)
                                )
                            }
                        }
                        BrutalMechanicalButton(
                            onClick = { displayedItems.randomOrNull()?.let(onPlayAudio) },
                            containerColor = Color(0xFFFF9DE2),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 9.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(17.dp))
                                Text(
                                    "RANDOM PICK",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = Color(0xFF111111)
                                )
                            }
                        }
                    }
                    if (section != "SEARCH") {
                        OutlinedTextField(
                            value = quickFilter,
                            onValueChange = { quickFilter = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Filter ${items.size} tracks in this list...") },
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            trailingIcon = {
                                if (quickFilter.isNotEmpty()) {
                                    IconButton(onClick = { quickFilter = "" }) {
                                        Icon(Icons.Rounded.Clear, contentDescription = "Clear filter", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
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
        } else if (displayedItems.isEmpty()) {
            item {
                OrngCard(containerColor = tokens.palette.surface) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp, horizontal = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Headphones, contentDescription = null, tint = tokens.palette.accent, modifier = Modifier.size(30.dp))
                        Text(
                            text = if (section == "SEARCH") "Search any song, artist, or YouTube URL" else "No matching tracks — tap Retry",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                            color = tokens.palette.ink
                        )
                        if (section != "SEARCH") {
                            OutlinedButton(onClick = { loadFeed() }) {
                                Text("Retry Feed")
                            }
                        }
                    }
                }
            }
        } else {
            itemsIndexed(displayedItems, key = { idx, yt -> "${yt.videoId}_${idx}" }) { idx, ytItem ->
                YouTubeMusicTrackCard(
                    item = ytItem.copy(
                        viewsText = listOfNotNull(
                            "#${idx + 1}",
                            ytItem.viewsText.takeIf { it.isNotBlank() }
                        ).joinToString(" · ")
                    ),
                    onPlayAudio = { onPlayAudio(ytItem) },
                    onWatchVideo = { onWatchVideo(ytItem) },
                    onSave = { onSaveToLibrary(ytItem) }
                )
            }
        }
    }
}

@Composable
fun YouTubeMusicTrackCard(
    item: YtMusicItem,
    onPlayAudio: () -> Unit,
    onWatchVideo: () -> Unit,
    onSave: () -> Unit = {},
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.palette.surface)
                .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
                .bouncyClick { onPlayAudio() }
                .padding(10.dp),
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
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0xFFCCFF00))
                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                    .bouncyClick { onPlayAudio() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play Audio", tint = Color(0xFF111111), modifier = Modifier.size(21.dp))
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0xFFFF9DE2))
                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                    .bouncyClick { onWatchVideo() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.OndemandVideo, contentDescription = "Watch Video", tint = Color(0xFF111111), modifier = Modifier.size(19.dp))
            }
        }
    }
}
