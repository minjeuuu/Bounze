package com.example.orng.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import java.util.Locale

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

/**
 * Audio-First Neo-Brutalist Online Music, Charts & Curated Mixes Hub.
 * Zero sign-in gates, zero horizontal scrolling, streams directly into Now Playing with metadata & lyrics.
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
            Quad("K-Pop Hits", "SEOUL", "kpop top hits official audio 2026", Color(0xFFFF9DE2)),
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
                "TRENDING" -> YouTubeMusicService.searchMusic("new music releases official audio 2026", videosOnly = false)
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
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 156.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. NEO-BRUTALIST AUDIO-FIRST STREAM CONSOLE HEADER
        item {
            Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 4.dp, y = 4.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(tokens.palette.ink)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(tokens.palette.surface)
                        .border(2.6.dp, tokens.palette.ink, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OrngPillBadge(
                                    text = "AUDIO FIRST",
                                    bgColor = Color(0xFFCCFF00),
                                    contentColor = Color(0xFF111111),
                                    useMono = true
                                )
                                OrngPillBadge(
                                    text = "LYRICS + ART",
                                    bgColor = Color(0xFFFF9DE2),
                                    contentColor = Color(0xFF111111),
                                    useMono = true
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = when (section) {
                                    "CHARTS" -> "TOP CHARTS"
                                    "CURATED" -> "CURATED LAB"
                                    "TRENDING" -> "NEW DROPS"
                                    "RADIO" -> "RADIO MIXES"
                                    "SEARCH" -> "STREAM SEARCH"
                                    else -> "ONLINE STREAM"
                                },
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.sp
                                ),
                                color = tokens.palette.ink
                            )
                        }

                        NeoBrutalCircleButton(
                            onClick = { loadFeed() },
                            bgColor = Color(0xFFFFD84D),
                            size = 44.dp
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
                        Quad("HOME", Icons.Rounded.Home, "MOODS", Color(0xFFCCFF00)),
                        Quad("CHARTS", Icons.Rounded.Leaderboard, "CHARTS", Color(0xFFFF9DE2)),
                        Quad("CURATED", Icons.Rounded.AutoAwesome, "MIXES", Color(0xFFC7B8FF)),
                        Quad("TRENDING", Icons.Rounded.LocalFireDepartment, "DROPS", Color(0xFFFFD84D)),
                        Quad("RADIO", Icons.Rounded.Radio, "RADIO", Color(0xFF7CD4FF)),
                        Quad("SEARCH", Icons.Rounded.Search, "SEARCH", Color(0xFF8CFF9B))
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        tabs.chunked(3).forEach { rowTabs ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowTabs.forEach { tab ->
                                    val active = section == tab.first
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (active) tab.fourth else tokens.palette.surface2)
                                            .border(
                                                width = if (active) 2.4.dp else 1.6.dp,
                                                color = if (active) Color(0xFF111111) else tokens.palette.borderColor,
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .bouncyClick { section = tab.first }
                                            .padding(horizontal = 6.dp, vertical = 9.dp)
                                            .testTag("yt_tab_${tab.first.lowercase()}"),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            tab.second,
                                            contentDescription = tab.third,
                                            tint = if (active) Color(0xFF111111) else tokens.palette.ink,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.size(4.dp))
                                        Text(
                                            text = tab.third,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 9.sp
                                            ),
                                            color = if (active) Color(0xFF111111) else tokens.palette.ink,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. ANIMATED SECTION SELECTOR
        item {
            AnimatedContent(
                targetState = section,
                transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
                label = "stream_section_selector"
            ) { curSec ->
                when (curSec) {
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
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = if (selected) 2.dp else 0.dp, bottom = if (selected) 2.dp else 0.dp)
                                        ) {
                                            if (selected) {
                                                Box(
                                                    modifier = Modifier
                                                        .matchParentSize()
                                                        .offset(x = 2.dp, y = 2.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(Color(0xFF111111))
                                                )
                                            }
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(if (selected) col else tokens.palette.surface)
                                                    .border(
                                                        width = if (selected) 2.4.dp else 1.6.dp,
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
                                        val selected = selectedChart == pack.first
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (selected) pack.fourth else tokens.palette.surface)
                                                .border(
                                                    width = if (selected) 2.4.dp else 1.8.dp,
                                                    color = if (selected) Color(0xFF111111) else tokens.palette.borderColor,
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                                .bouncyClick { selectedChart = pack.first }
                                                .padding(horizontal = 10.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = pack.first,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                                color = if (selected) Color(0xFF111111) else tokens.palette.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = pack.second,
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
                                        val selected = selectedCurated == mix.first
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (selected) mix.fourth else tokens.palette.surface)
                                                .border(
                                                    width = if (selected) 2.4.dp else 1.8.dp,
                                                    color = if (selected) Color(0xFF111111) else tokens.palette.borderColor,
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                                .bouncyClick { selectedCurated = mix.first }
                                                .padding(horizontal = 8.dp, vertical = 9.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = mix.second,
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.sp),
                                                color = if (selected) Color(0xFF282433) else tokens.palette.inkMuted
                                            )
                                            Text(
                                                text = mix.first,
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
                            Box(modifier = Modifier.weight(1f).padding(end = 3.dp, bottom = 3.dp)) {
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
                                        .padding(horizontal = 12.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (searchQuery.isEmpty()) {
                                            Text(
                                                text = "Search song, artist, or playlist URL...",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = tokens.palette.inkMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        BasicTextField(
                                            value = searchQuery,
                                            onValueChange = { searchQuery = it },
                                            singleLine = true,
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                                color = tokens.palette.ink,
                                                fontWeight = FontWeight.Black
                                            ),
                                            cursorBrush = SolidColor(tokens.palette.accent),
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                            keyboardActions = KeyboardActions(onSearch = { loadFeed() }),
                                            modifier = Modifier.fillMaxWidth().testTag("yt_search_field")
                                        )
                                    }
                                    if (searchQuery.isNotEmpty()) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Clear",
                                            tint = tokens.palette.ink,
                                            modifier = Modifier.size(18.dp).clickable {
                                                searchQuery = ""
                                                items = emptyList()
                                            }
                                        )
                                    }
                                }
                            }
                            BrutalMechanicalButton(
                                onClick = { loadFeed() },
                                containerColor = Color(0xFFCCFF00),
                                shadowOffset = 3.dp,
                                cornerRadius = 12.dp,
                                modifier = Modifier.size(50.dp).testTag("yt_search_go"),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Icon(Icons.Rounded.Search, contentDescription = "Search", tint = Color(0xFF111111))
                            }
                        }
                    }

                    else -> {
                        NeoBrutalTickerBar(
                            items = listOf(
                                "AUDIO-FIRST STREAMING",
                                "CLEAN TRACK METADATA",
                                "AUTO SYNCED LYRICS",
                                "10-BAND DSP ACTIVE"
                            )
                        )
                    }
                }
            }
        }

        // 3. PLAY ALL / RANDOM / QUICK FILTER BAR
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
                            contentPadding = PaddingValues(vertical = 10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                                Text(
                                    "PLAY TOP (${displayedItems.size})",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = Color(0xFF111111),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        BrutalMechanicalButton(
                            onClick = { displayedItems.randomOrNull()?.let(onPlayAudio) },
                            containerColor = Color(0xFFFF9DE2),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(17.dp))
                                Text(
                                    "RANDOM PICK",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = Color(0xFF111111),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    if (section != "SEARCH") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.palette.surface)
                                .border(2.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(18.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (quickFilter.isEmpty()) {
                                    Text(
                                        text = "Filter ${items.size} tracks in this list...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.palette.inkMuted
                                    )
                                }
                                BasicTextField(
                                    value = quickFilter,
                                    onValueChange = { quickFilter = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(color = tokens.palette.ink, fontWeight = FontWeight.Bold),
                                    cursorBrush = SolidColor(tokens.palette.accent),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (quickFilter.isNotEmpty()) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Clear filter",
                                    tint = tokens.palette.ink,
                                    modifier = Modifier.size(16.dp).clickable { quickFilter = "" }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. RESULTS LIST / LOADING / MASCOT EMPTY STATE
        if (isLoading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = tokens.palette.accent, strokeWidth = 3.dp)
                }
            }
        } else if (displayedItems.isEmpty()) {
            item {
                OrngCard(containerColor = tokens.palette.surface) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        NeoBrutalWinkingMascot(size = 66.dp, isWinking = true, beatPulse = 0.25f)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (section == "SEARCH") "SEARCH AUDIO CATALOG" else "NO TRACKS LOADED",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = tokens.palette.ink
                            )
                            Text(
                                text = if (section == "SEARCH") {
                                    "Type any song, artist, or playlist URL to stream audio with synced lyrics."
                                } else {
                                    "Check connection or tap Retry to refresh this audio feed."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.palette.inkMuted
                            )
                            if (section != "SEARCH") {
                                BrutalMechanicalButton(
                                    onClick = { loadFeed() },
                                    containerColor = Color(0xFFCCFF00),
                                    shadowOffset = 2.dp,
                                    cornerRadius = 8.dp,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        "RETRY FEED",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                        color = Color(0xFF111111)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            itemsIndexed(displayedItems, key = { idx, yt -> "${yt.videoId}_${idx}" }) { idx, ytItem ->
                YouTubeMusicTrackCard(
                    item = ytItem,
                    rankIndex = idx + 1,
                    onPlayAudio = { onPlayAudio(ytItem) },
                    onWatchVideo = { onWatchVideo(ytItem) },
                    onSave = {
                        onSaveToLibrary(ytItem)
                        onShowToast("Saved \"${ytItem.title}\" to Library")
                    }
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
    rankIndex: Int? = null,
    activeAudioTask: DownloadTaskProgress? = null,
    activeVideoTask: DownloadTaskProgress? = null,
    isAudioDownloaded: Boolean = false,
    isVideoDownloaded: Boolean = false,
    saveIconIsDelete: Boolean = false,
    onDownloadAudio: (() -> Unit)? = null,
    onDownloadVideo: (() -> Unit)? = null
) {
    val tokens = LocalOrngTokens.current
    Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 4.dp, y = 4.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(tokens.palette.ink)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(tokens.palette.surface)
                .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
                .bouncyClick { onPlayAudio() }
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF14151C))
                    .border(2.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
            ) {
                if (item.thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = item.thumbnailUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (rankIndex != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .background(Color(0xFF111111))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = String.format(Locale.US, "%02d", rankIndex),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 8.5.sp
                            ),
                            color = Color(0xFFCCFF00)
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = tokens.palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append(item.artist)
                        if (item.durationSec > 0L) {
                            append(" · ${formatDurationMs(item.durationSec * 1000L)}")
                        }
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                    color = tokens.palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Primary Audio-First Play Button
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFCCFF00))
                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                    .bouncyClick { onPlayAudio() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play Audio", tint = Color(0xFF111111), modifier = Modifier.size(22.dp))
            }

            // Secondary Save / Delete Button
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (saveIconIsDelete) Color(0xFFFF6B6B) else Color(0xFFFFD84D))
                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                    .bouncyClick { onSave() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (saveIconIsDelete) Icons.Rounded.Delete else Icons.Rounded.BookmarkAdd,
                    contentDescription = if (saveIconIsDelete) "Remove" else "Save to Library",
                    tint = Color(0xFF111111),
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}
