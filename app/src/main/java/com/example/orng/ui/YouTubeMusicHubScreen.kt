package com.example.orng.ui

import android.annotation.SuppressLint
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.ui.viewinterop.AndroidView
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
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.auth.GoogleAccountSnapshot
import com.example.orng.auth.GoogleAuthManager
import com.example.orng.auth.SavedYouTubeTrackDoc
import com.example.orng.online.CatalogAlbumCard
import com.example.orng.online.CatalogArtistChipCard
import com.example.orng.online.DownloadTaskProgress
import com.example.orng.online.OfflineDownloadItem
import com.example.orng.online.OfflineMediaDownloader
import com.example.orng.online.OfficialVideoFilter
import com.example.orng.online.StreamAlbumDetailScreen
import com.example.orng.online.StreamArtistDetailScreen
import com.example.orng.online.YouTubeCatalogService
import com.example.orng.online.YouTubeMusicService
import com.example.orng.online.YouTubePersonalLibraryClient
import com.example.orng.online.YtAlbumItem
import com.example.orng.online.YtArtistItem
import com.example.orng.online.YtMusicItem
import com.example.orng.online.YtPersonalLibrarySnapshot
import com.example.orng.online.YtPersonalPlaylist
import com.example.orng.online.YtSubscribedArtist
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.util.Locale

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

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
    val context = LocalContext.current
    val tokens = LocalOrngTokens.current
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val scope = rememberCoroutineScope()

    var section by remember { mutableStateOf("YT_HOME") }
    var myLibSubTab by remember { mutableStateOf("LIKED") }
    var selectedForYouMode by remember { mutableStateOf("FOR_YOU") }
    var selectedMood by remember { mutableStateOf("Energize") }
    var selectedChart by remember { mutableStateOf("Global Top 50") }
    var selectedCurated by remember { mutableStateOf("Midnight Drive") }
    var selectedAlbumCategory by remember { mutableStateOf("Top Albums") }
    var selectedArtistCategory by remember { mutableStateOf("Global Stars") }
    var selectedRadioGenre by remember { mutableStateOf("Pop Hits") }
    var searchQuery by remember { mutableStateOf("") }
    var searchVideosMode by remember { mutableStateOf(false) }
    var quickFilter by remember { mutableStateOf("") }
    var algorithmRemixSeed by remember { mutableIntStateOf(0) }
    var items by remember { mutableStateOf<List<YtMusicItem>>(emptyList()) }
    var catalogAlbums by remember { mutableStateOf<List<YtAlbumItem>>(emptyList()) }
    var catalogArtists by remember { mutableStateOf<List<YtArtistItem>>(emptyList()) }
    var activeHubAlbum by remember { mutableStateOf<YtAlbumItem?>(null) }
    var activeHubArtist by remember { mutableStateOf<YtArtistItem?>(null) }
    var albumReturnArtist by remember { mutableStateOf<YtArtistItem?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    var personalLib by remember { mutableStateOf(YtPersonalLibrarySnapshot()) }
    var isSyncingPersonalLib by remember { mutableStateOf(false) }
    var openedPlaylist by remember { mutableStateOf<YtPersonalPlaylist?>(null) }
    var openedPlaylistTracks by remember { mutableStateOf<List<YtMusicItem>>(emptyList()) }
    var isLoadingPlaylistTracks by remember { mutableStateOf(false) }
    var feedJob by remember { mutableStateOf<Job?>(null) }
    var playlistLoadJob by remember { mutableStateOf<Job?>(null) }
    var feedError by remember { mutableStateOf<String?>(null) }

    val downloadedAudioIds = remember(offlineDownloads) {
        offlineDownloads.filter { !it.isVideo }.map { it.videoId }.toSet()
    }
    val downloadedVideoIds = remember(offlineDownloads) {
        offlineDownloads.filter { it.isVideo }.map { it.videoId }.toSet()
    }

    var showInAppYouTubeAuth by remember { mutableStateOf(false) }

    // Direct in-app YouTube Music OAuth (no external browser redirect!)
    fun launchYouTubeScopeOAuth() {
        showInAppYouTubeAuth = true
    }

    fun syncPersonalLibrary(showFeedback: Boolean = false) {
        scope.launch {
            isSyncingPersonalLib = true
            try {
                val snap = YouTubePersonalLibraryClient.fetchFullPersonalLibrary(context)
                personalLib = snap
                if (showFeedback) {
                    if (snap.connected) {
                        onShowToast("Synced ${snap.likedTracks.size} liked songs & ${snap.playlists.size} playlists!")
                    } else {
                        onShowToast(snap.errorMessage ?: "Tap LINK YT to authorize YouTube Music library access")
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                if (showFeedback) {
                    onShowToast("Library sync error: ${t.localizedMessage ?: "try again"}")
                }
            } finally {
                isSyncingPersonalLib = false
            }
        }
    }

    LaunchedEffect(googleAccount.isSignedIn, googleAccount.uid, googleAccount.hasYouTubeAccess) {
        if (YouTubePersonalLibraryClient.hasGoogleYouTubeToken(context)) {
            syncPersonalLibrary(showFeedback = false)
        }
    }

    val seedArtists = remember(personalLib, cloudSaved, offlineDownloads, algorithmRemixSeed) {
        val base = (
            personalLib.subscribedArtists.map { it.title } +
                personalLib.likedTracks.map { it.artist } +
                cloudSaved.map { it.artist } +
                offlineDownloads.map { it.artist }
            )
            .map { it.trim() }
            .filter { it.length >= 2 && !it.equals("YouTube Music", ignoreCase = true) }
            .distinct()
        if (algorithmRemixSeed > 0 && base.size > 1) base.shuffled() else base
    }
    val seedTitles = remember(personalLib, cloudSaved, offlineDownloads, algorithmRemixSeed) {
        val base = (
            personalLib.likedTracks.map { it.title } +
                cloudSaved.map { it.title } +
                offlineDownloads.map { it.title }
            )
            .map { it.trim() }
            .filter { it.length >= 2 }
            .distinct()
        if (algorithmRemixSeed > 0 && base.size > 1) base.shuffled() else base
    }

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

    val albumPacks = remember {
        listOf(
            Quad("Top Albums", "2026", "top pop albums 2026", Color(0xFFCCFF00)),
            Quad("K-Pop", "SEOUL", "kpop full album", Color(0xFFFF9DE2)),
            Quad("Indie & Alt", "ALT", "indie alternative album", Color(0xFF7CD4FF)),
            Quad("Hip-Hop & R&B", "FLOW", "hip hop rnb album", Color(0xFFFFD84D)),
            Quad("Rock & Metal", "AMP", "rock alternative album", Color(0xFFFF6B57)),
            Quad("Electronic", "SYNTH", "electronic house synth album", Color(0xFF4BE3B0)),
            Quad("J-Pop & City", "TOKYO", "jpop city pop album", Color(0xFFC7B8FF)),
            Quad("Soundtracks", "OST", "movie anime soundtrack album", Color(0xFFFF9F68))
        )
    }

    val artistPacks = remember {
        listOf(
            Quad("Global Stars", "TOP", "top pop music artists", Color(0xFFCCFF00)),
            Quad("K-Pop Icons", "SEOUL", "kpop idol group artist", Color(0xFFFF9DE2)),
            Quad("Indie Bands", "ALT", "indie rock alternative artist", Color(0xFF7CD4FF)),
            Quad("R&B & Soul", "SOUL", "rnb soul singer artist", Color(0xFFFFD84D)),
            Quad("Hip-Hop", "RAP", "hip hop rap artist", Color(0xFFFF9F68)),
            Quad("Electronic", "DJ", "electronic dj producer artist", Color(0xFF4BE3B0)),
            Quad("J-Pop & Anime", "TOKYO", "jpop japanese music artist", Color(0xFFC7B8FF)),
            Quad("Acoustic", "LIVE", "acoustic singer songwriter", Color(0xFFFDA4AF))
        )
    }

    fun loadFeed() {
        feedJob?.cancel()
        if (section == "VAULT" || section == "MY_YT") {
            isLoading = false
            return
        }
        val activeSection = section
        val activeForYouMode = selectedForYouMode
        val activeMood = selectedMood
        val activeChart = selectedChart
        val activeCurated = selectedCurated
        val activeAlbumCat = selectedAlbumCategory
        val activeArtistCat = selectedArtistCategory
        val activeRadioGenre = selectedRadioGenre
        val activeSearch = searchQuery.trim()
        val activeVideosMode = searchVideosMode
        val artistsSnapshot = seedArtists.toList()
        val titlesSnapshot = seedTitles.toList()

        feedJob = scope.launch {
            isLoading = true
            feedError = null
            quickFilter = ""
            try {
                when (activeSection) {
                    "YT_HOME" -> {
                        val seedArtist = artistsSnapshot.firstOrNull()
                        val albumQuery = seedArtist?.let { "$it album" } ?: "top pop albums 2026"
                        val artistQuery = seedArtist ?: "top pop artists"
                        coroutineScope {
                            val tracksDef = async { YouTubeMusicService.fetchMoodMix(activeMood) }
                            val albumsDef = async { YouTubeCatalogService.searchAlbums(albumQuery, maxItems = 12) }
                            val artistsDef = async { YouTubeCatalogService.searchArtists(artistQuery) }
                            items = tracksDef.await().distinctBy { it.videoId }
                            catalogAlbums = albumsDef.await().distinctBy { "${it.browseId}_${it.title}" }
                            catalogArtists = artistsDef.await().distinctBy { "${it.browseId}_${it.name}" }
                        }
                    }
                    "ALBUMS" -> {
                        val q = albumPacks.firstOrNull { it.first == activeAlbumCat }?.third ?: "top pop albums 2026"
                        catalogAlbums = YouTubeCatalogService.searchAlbums(q, maxItems = 24).distinctBy { "${it.browseId}_${it.title}" }
                    }
                    "ARTISTS" -> {
                        val q = artistPacks.firstOrNull { it.first == activeArtistCat }?.third ?: "top pop music artists"
                        catalogArtists = YouTubeCatalogService.searchArtists(q).distinctBy { "${it.browseId}_${it.name}" }
                    }
                    "PLAYLISTS", "CURATED" -> {
                        val q = curatedMixes.firstOrNull { it.first == activeCurated }?.third
                            ?: "curated music mix official audio"
                        items = YouTubeMusicService.searchMusic(q, videosOnly = false).distinctBy { it.videoId }
                    }
                    "FOR_YOU" -> {
                        val loaded = when (activeForYouMode) {
                            "COMMUNITY" -> {
                                val seed = artistsSnapshot.firstOrNull() ?: "indie pop"
                                YouTubeMusicService.searchMusic("$seed community playlist mix official audio", videosOnly = false)
                            }
                            else -> YouTubeMusicService.fetchPersonalizedAlgorithmMix(
                                mixType = activeForYouMode,
                                seedArtists = artistsSnapshot,
                                seedTitles = titlesSnapshot
                            )
                        }
                        items = loaded.distinctBy { it.videoId }
                    }
                    "HOME" -> {
                        items = YouTubeMusicService.fetchMoodMix(activeMood).distinctBy { it.videoId }
                    }
                    "CHARTS" -> {
                        val q = chartPacks.firstOrNull { it.first == activeChart }?.third
                            ?: "top songs official audio"
                        items = YouTubeMusicService.searchMusic(q, videosOnly = false).distinctBy { it.videoId }
                    }
                    "TRENDING" -> {
                        val rawVids = YouTubeMusicService.fetchNewMusicVideos().distinctBy { it.videoId }
                        val officialOnly = OfficialVideoFilter.filterOfficialVideos(
                            items = rawVids,
                            expectedArtist = ""
                        ).take(36)
                        // Strictly NEVER fall back to unfiltered non-music videos
                        items = officialOnly.map { it.copy(isVideo = true) }
                    }
                    "RADIO" -> {
                        items = YouTubeMusicService.fetchGenreRadio(activeRadioGenre).distinctBy { it.videoId }
                    }
                    "SEARCH" -> {
                        val loaded = when {
                            activeSearch.isBlank() -> emptyList()
                            YouTubeMusicService.extractPlaylistId(activeSearch) != null -> {
                                val (title, plItems) = YouTubeMusicService.fetchYouTubePlaylistItems(activeSearch)
                                if (plItems.isNotEmpty()) onShowToast("Loaded playlist: $title (${plItems.size})")
                                plItems
                            }
                            else -> YouTubeMusicService.searchMusic(activeSearch, videosOnly = activeVideosMode)
                        }
                        items = loaded.distinctBy { it.videoId }
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                feedError = t.localizedMessage ?: "Couldn't load feed right now"
                onShowToast("Feed refresh hit a snag. Tap Retry")
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(
        section,
        selectedForYouMode,
        selectedMood,
        selectedChart,
        selectedCurated,
        selectedAlbumCategory,
        selectedArtistCategory,
        selectedRadioGenre,
        algorithmRemixSeed,
        googleAccount.isSignedIn
    ) {
        if (section != "SEARCH" && section != "VAULT" && section != "MY_YT") {
            loadFeed()
        } else if (section == "SEARCH" && searchQuery.isBlank()) {
            items = emptyList()
        }
    }

    // True Full-Screen Edge-to-Edge Album / Artist Detail Modals
    activeHubAlbum?.let { alb ->
        BounzeFullBleedDialog(
            onDismissRequest = {
                activeHubAlbum = null
                albumReturnArtist?.let { ret ->
                    activeHubArtist = ret
                    albumReturnArtist = null
                }
            }
        ) {
            androidx.activity.compose.BackHandler(enabled = true) {
                activeHubAlbum = null
                albumReturnArtist?.let { ret ->
                    activeHubArtist = ret
                    albumReturnArtist = null
                }
            }
            StreamAlbumDetailScreen(
                album = alb,
                onBack = {
                    activeHubAlbum = null
                    albumReturnArtist?.let { ret ->
                        activeHubArtist = ret
                        albumReturnArtist = null
                    }
                },
                onPlayTrack = { track, _ -> onPlayAudio(track) },
                onPlayVideo = { vid -> onWatchVideo(vid.copy(isVideo = true)) },
                onOpenArtist = { art ->
                    activeHubAlbum = null
                    albumReturnArtist = null
                    activeHubArtist = art
                },
                onLongPressTrack = { trk ->
                    onSaveToLibrary(trk)
                    onShowToast("Saved \"${trk.title}\" to Library")
                }
            )
        }
    }

    activeHubArtist?.let { art ->
        BounzeFullBleedDialog(
            onDismissRequest = { activeHubArtist = null },
            lightStatusBarIcons = false
        ) {
            androidx.activity.compose.BackHandler(enabled = true) {
                activeHubArtist = null
            }
            StreamArtistDetailScreen(
                artist = art,
                onBack = { activeHubArtist = null },
                onPlayTrack = { track, _ -> onPlayAudio(track) },
                onOpenAlbum = { alb ->
                    albumReturnArtist = art
                    activeHubArtist = null
                    activeHubAlbum = alb
                },
                onPlayVideo = { vid -> onWatchVideo(vid.copy(isVideo = true)) },
                onLongPressTrack = { trk ->
                    onSaveToLibrary(trk)
                    onShowToast("Saved \"${trk.title}\" to Library")
                },
                onOpenRelatedArtist = { rel -> activeHubArtist = rel }
            )
        }
    }

    if (showInAppYouTubeAuth) {
        InAppYouTubeOAuthDialog(
            onDismiss = { showInAppYouTubeAuth = false },
            onAuthCompleted = {
                showInAppYouTubeAuth = false
                syncPersonalLibrary(showFeedback = true)
            },
            onFallbackExternalBrowser = {
                showInAppYouTubeAuth = false
                GoogleAuthManager.launchYouTubeMusicLink(
                    context = context,
                    scope = scope,
                    onError = { msg -> onShowToast(msg) },
                    onBrowserLaunched = { onShowToast("Complete Google YouTube sign-in") }
                )
            },
            onShowToast = onShowToast
        )
    }

    val displayedItems = remember(items, quickFilter) {
        val f = quickFilter.trim().lowercase(Locale.US)
        if (f.isEmpty()) items
        else items.filter {
            it.title.lowercase(Locale.US).contains(f) || it.artist.lowercase(Locale.US).contains(f)
        }
    }

    val heroSpotlight = remember(displayedItems, section) {
        if (section == "VAULT" || section == "MY_YT" || section == "ALBUMS" || section == "ARTISTS" || displayedItems.isEmpty()) null else displayedItems.first()
    }

    val listItems = remember(displayedItems, heroSpotlight) {
        if (heroSpotlight != null) displayedItems.drop(1) else displayedItems
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val availWidthDp = maxWidth.value.toInt()
        val ytIsCompact = availWidthDp < 395
        val ytIsTablet = availWidthDp >= 640
        val ytUseTwoColTracks = availWidthDp >= 820
        val ytTabCols = when {
            availWidthDp >= 840 -> 5
            availWidthDp >= 600 -> 4
            else -> 3
        }
        val ytCatalogCols = when {
            availWidthDp >= 960 -> 4
            availWidthDp >= 640 -> 3
            else -> 2
        }
        val ytMoodCols = when {
            availWidthDp >= 960 -> 6
            availWidthDp >= 640 -> 4
            else -> 3
        }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 1440.dp)
            .fillMaxSize()
            .brutalElasticOverscroll()
            .testTag("youtube_music_hub"),
        contentPadding = PaddingValues(
            start = if (ytIsTablet) 22.dp else 14.dp,
            end = if (ytIsTablet) 22.dp else 14.dp,
            top = 10.dp,
            bottom = navBarBottom + if (ytIsTablet) 108.dp else 148.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. stream studio console header
        item {
            Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 4.dp, y = 4.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(tokens.palette.ink)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(tokens.palette.surface)
                        .border(2.6.dp, tokens.palette.ink, RoundedCornerShape(20.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Row 1: Status pills on left + Vault & Refresh controls on right
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        ) {
                            OrngPillBadge(
                                text = when {
                                    personalLib.connected -> "YT MUSIC SYNCED"
                                    googleAccount.isSignedIn -> "GOOGLE SIGNED IN"
                                    else -> "HD STREAM"
                                },
                                bgColor = Color(0xFFCCFF00),
                                contentColor = Color(0xFF111111),
                                useMono = true
                            )
                            if (offlineDownloads.isNotEmpty()) {
                                OrngPillBadge(
                                    text = "${offlineDownloads.size} SAVED",
                                    bgColor = Color(0xFFFF9DE2),
                                    contentColor = Color(0xFF111111),
                                    useMono = true
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.coachAnchor("coach_yt_vault_actions"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .coachAnchor("coach_yt_vault")
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(if (section == "VAULT") Color(0xFFFF9DE2) else tokens.palette.surface2)
                                    .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(11.dp))
                                    .bouncyClick { section = if (section == "VAULT") "MY_YT" else "VAULT" }
                                    .testTag("yt_tab_vault"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.OfflinePin,
                                    contentDescription = "Offline Vault",
                                    tint = if (section == "VAULT") Color(0xFF111111) else tokens.palette.ink,
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            NeoBrutalCircleButton(
                                onClick = {
                                    when (section) {
                                        "MY_YT" -> syncPersonalLibrary(showFeedback = true)
                                        "FOR_YOU" -> algorithmRemixSeed++
                                        else -> loadFeed()
                                    }
                                },
                                bgColor = Color(0xFFFFD84D),
                                size = 40.dp
                            ) {
                                Icon(
                                    Icons.Rounded.Refresh,
                                    contentDescription = "Refresh feed",
                                    tint = Color(0xFF111111),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }

                    // Row 2: Unobstructed full-width editorial title + Bounzy buddy cleanly perched on far right
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = when (section) {
                                    "YT_HOME" -> "YT MUSIC HOME"
                                    "ALBUMS" -> "FEATURED ALBUMS"
                                    "ARTISTS" -> "ARTIST SHOWCASE"
                                    "PLAYLISTS" -> "PLAYLISTS & MIXES"
                                    "MY_YT" -> "MY YT LIBRARY"
                                    "FOR_YOU" -> if (googleAccount.isSignedIn) "FOR ${googleAccount.displayName.uppercase(Locale.US)}" else "FOR YOU MIX"
                                    "CHARTS" -> "TOP CHARTS"
                                    "CURATED" -> "CURATED LAB"
                                    "TRENDING" -> "OFFICIAL VIDEOS"
                                    "RADIO" -> "RADIO MIXES"
                                    "SEARCH" -> "STREAM SEARCH"
                                    "VAULT" -> "OFFLINE VAULT"
                                    else -> "MOOD MIXES"
                                },
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.8.sp
                                ),
                                color = tokens.palette.ink,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "OFFICIAL AUDIO · MUSIC VIDEOS · DISCOGRAPHIES",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp
                                ),
                                color = tokens.palette.inkMuted,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BounzeMascotCanvas(
                            mood = when (section) {
                                "YT_HOME" -> BounzyMood.HAPPY_BOUNCE
                                "ALBUMS" -> BounzyMood.VINYL_CRATE
                                "ARTISTS" -> BounzyMood.STAR_GAZER
                                "PLAYLISTS" -> BounzyMood.CASSETTE_BOOGIE
                                "TRENDING" -> BounzyMood.ROCK_HYPE
                                "SEARCH" -> BounzyMood.SEARCH_DETECTIVE
                                "CHARTS" -> BounzyMood.CELEBRATE
                                else -> BounzyMood.DJ_SCRATCH
                            },
                            accentColor = Color(0xFFCCFF00),
                            secondaryColor = Color(0xFFFF4D9E),
                            forceLightRim = tokens.palette.isDark,
                            modifier = Modifier.size(44.dp)
                        )
                    }

                    val tabs = listOf(
                        Quad("YT_HOME", Icons.Rounded.Home, "HOME", Color(0xFFCCFF00)),
                        Quad("SEARCH", Icons.Rounded.Search, "SEARCH", Color(0xFFC7B8FF)),
                        Quad("CHARTS", Icons.Rounded.Leaderboard, "CHARTS", Color(0xFFFDA4AF)),
                        Quad("ARTISTS", Icons.Rounded.Groups, "ARTISTS", Color(0xFFFF9DE2)),
                        Quad("ALBUMS", Icons.Rounded.Album, "ALBUMS", Color(0xFFFFD84D)),
                        Quad("PLAYLISTS", Icons.Rounded.QueueMusic, "PLAYLISTS", Color(0xFF7CD4FF)),
                        Quad("TRENDING", Icons.Rounded.MusicVideo, "VIDEOS", Color(0xFFA8F5D4)),
                        Quad("FOR_YOU", Icons.Rounded.Recommend, "FOR YOU", Color(0xFFFF9F68)),
                        Quad("MY_YT", Icons.Rounded.LibraryMusic, "MY HUB", Color(0xFF8CFF9B))
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        tabs.forEach { tab ->
                            val active = section == tab.first
                            Box(modifier = Modifier.padding(end = 2.dp, bottom = 2.dp)) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .offset(x = 2.dp, y = 2.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF111111))
                                )
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) tab.fourth else tokens.palette.surface2)
                                        .border(
                                            width = if (active) 2.4.dp else 1.8.dp,
                                            color = Color(0xFF111111),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .bouncyClick { section = tab.first }
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                        .testTag("yt_tab_${tab.first.lowercase(Locale.US)}"),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        tab.second,
                                        contentDescription = tab.third,
                                        tint = if (active) Color(0xFF111111) else tokens.palette.ink,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.size(5.dp))
                                    Text(
                                        text = tab.third,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 9.2.sp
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

        // 2. section selector / real youtube music library / algorithm / search / vault controls
        item {
            AnimatedContent(
                targetState = section,
                transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
                label = "stream_section_selector"
            ) { curSec ->
                when (curSec) {
                    "MY_YT" -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF141620))
                                    .border(2.dp, if (personalLib.connected) Color(0xFFCCFF00) else Color(0xFFFFD84D), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (personalLib.channelAvatarUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = personalLib.channelAvatarUrl,
                                            contentDescription = "Channel Avatar",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .border(1.8.dp, Color(0xFFCCFF00), CircleShape)
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = when {
                                                personalLib.connected -> "LIVE YOUTUBE MUSIC LIBRARY"
                                                googleAccount.isSignedIn -> "GRANT YOUTUBE READ ACCESS"
                                                else -> "CONNECT YOUR YOUTUBE MUSIC"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 9.sp
                                            ),
                                            color = if (personalLib.connected) Color(0xFFCCFF00) else Color(0xFFFFD84D)
                                        )
                                        Text(
                                            text = when {
                                                personalLib.connected ->
                                                    "${personalLib.likedTracks.size} Liked · ${personalLib.playlists.size} Playlists · ${personalLib.subscribedArtists.size} Artists"
                                                googleAccount.isSignedIn ->
                                                    "Signed in as ${googleAccount.displayName}. Tap LINK YT once to sync your real playlists & likes."
                                                else ->
                                                    personalLib.errorMessage ?: "Sign in with Google YouTube access to load your real playlists & likes."
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(Modifier.width(8.dp))
                                OrngPillBadge(
                                    text = when {
                                        personalLib.connected -> "SYNC"
                                        googleAccount.isSignedIn -> "LINK YT"
                                        else -> "CONNECT"
                                    },
                                    bgColor = if (personalLib.connected) Color(0xFFCCFF00) else Color(0xFFFFD84D),
                                    contentColor = Color(0xFF111111),
                                    useMono = true,
                                    modifier = Modifier.bouncyClick {
                                        if (personalLib.connected) {
                                            syncPersonalLibrary(showFeedback = true)
                                        } else {
                                            launchYouTubeScopeOAuth()
                                        }
                                    }
                                )
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (ytIsCompact) 4.dp else 6.dp)) {
                                listOf(
                                    Quad("LIKED", Icons.Rounded.Favorite, "LIKED", Color(0xFFCCFF00)),
                                    Quad("PLAYLISTS", Icons.Rounded.QueueMusic, if (ytIsCompact) "LISTS" else "PLAYLISTS", Color(0xFF7CD4FF)),
                                    Quad("ARTISTS", Icons.Rounded.Person, "ARTISTS", Color(0xFFFF9DE2)),
                                    Quad("SAVED", Icons.Rounded.BookmarkAdd, "SAVED", Color(0xFFFFD84D))
                                ).forEach { (id, icon, lbl, col) ->
                                    val active = myLibSubTab == id
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (active) col else tokens.palette.surface)
                                            .border(if (active) 2.2.dp else 1.6.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                                            .bouncyClick {
                                                myLibSubTab = id
                                                if (id != "PLAYLISTS") openedPlaylist = null
                                            }
                                            .padding(horizontal = 3.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            icon,
                                            contentDescription = lbl,
                                            tint = if (active) Color(0xFF111111) else tokens.palette.ink,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(Modifier.width(3.dp))
                                        Text(
                                            text = lbl,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black,
                                                fontSize = if (ytIsCompact) 7.5.sp else 8.sp
                                            ),
                                            color = if (active) Color(0xFF111111) else tokens.palette.ink,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    "FOR_YOU" -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF141620))
                                    .border(2.dp, Color(0xFFCCFF00), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "ALGORITHM ENGINE · ${selectedForYouMode.replace('_', ' ')}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 9.sp
                                        ),
                                        color = Color(0xFFCCFF00)
                                    )
                                    Text(
                                        text = if (seedArtists.isNotEmpty()) {
                                            "Tuned to: ${seedArtists.take(3).joinToString(" · ")}"
                                        } else {
                                            "Tuned to trending Hi-Fi & global discovery"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                OrngPillBadge(
                                    text = "REMIX",
                                    bgColor = Color(0xFFCCFF00),
                                    contentColor = Color(0xFF111111),
                                    useMono = true,
                                    modifier = Modifier.bouncyClick { algorithmRemixSeed++ }
                                )
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (ytIsCompact) 4.dp else 6.dp)) {
                                listOf(
                                    Triple("FOR_YOU", "MY MIX", Color(0xFFCCFF00)),
                                    Triple("QUICK_PICKS", if (ytIsCompact) "PICKS" else "QUICK PICKS", Color(0xFF7CD4FF)),
                                    Triple("DEEP_CUTS", if (ytIsCompact) "DEEP" else "DEEP CUTS", Color(0xFFFF9DE2)),
                                    Triple("COMMUNITY", if (ytIsCompact) "CLUB" else "COMMUNITY", Color(0xFFFFD84D))
                                ).forEach { (id, lbl, col) ->
                                    val active = selectedForYouMode == id
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (active) col else tokens.palette.surface)
                                            .border(if (active) 2.2.dp else 1.6.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                                            .bouncyClick { selectedForYouMode = id }
                                            .padding(horizontal = 3.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = lbl,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black,
                                                fontSize = if (ytIsCompact) 7.5.sp else 8.5.sp
                                            ),
                                            color = if (active) Color(0xFF111111) else tokens.palette.ink,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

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
                            moodCards.chunked(ytMoodCols).forEach { row ->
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
                            chartPacks.chunked(ytCatalogCols).forEach { row ->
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
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 8.sp
                                                ),
                                                color = if (selected) Color(0xFF111111) else tokens.palette.inkMuted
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
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                                    text = "Search song, video, or paste playlist URL...",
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

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(false to "AUDIO TRACKS", true to "MUSIC VIDEOS").forEach { (isVid, label) ->
                                    val active = searchVideosMode == isVid
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (active) (if (isVid) Color(0xFF7CD4FF) else Color(0xFFCCFF00)) else tokens.palette.surface)
                                            .border(2.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                                            .bouncyClick {
                                                searchVideosMode = isVid
                                                if (searchQuery.isNotBlank()) loadFeed()
                                            }
                                            .padding(vertical = 8.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            if (isVid) Icons.Rounded.OndemandVideo else Icons.Rounded.Headphones,
                                            contentDescription = null,
                                            tint = if (active) Color(0xFF111111) else tokens.palette.ink,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 9.5.sp
                                            ),
                                            color = if (active) Color(0xFF111111) else tokens.palette.ink
                                        )
                                    }
                                }
                            }
                        }
                    }

                    "YT_HOME" -> {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            moodCards.take(8).forEach { (mood, _, col) ->
                                val active = selectedMood == mood
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) col else tokens.palette.surface)
                                        .border(if (active) 2.2.dp else 1.5.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                                        .bouncyClick { selectedMood = mood }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = mood.uppercase(Locale.US),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 9.5.sp
                                        ),
                                        color = if (active) Color(0xFF111111) else tokens.palette.ink
                                    )
                                }
                            }
                        }
                    }

                    "ALBUMS" -> {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            albumPacks.forEach { pack ->
                                val active = selectedAlbumCategory == pack.first
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) pack.fourth else tokens.palette.surface)
                                        .border(if (active) 2.2.dp else 1.5.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                                        .bouncyClick { selectedAlbumCategory = pack.first }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = pack.first.uppercase(Locale.US),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 9.5.sp
                                        ),
                                        color = if (active) Color(0xFF111111) else tokens.palette.ink
                                    )
                                }
                            }
                        }
                    }

                    "ARTISTS" -> {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            artistPacks.forEach { pack ->
                                val active = selectedArtistCategory == pack.first
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) pack.fourth else tokens.palette.surface)
                                        .border(if (active) 2.2.dp else 1.5.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                                        .bouncyClick { selectedArtistCategory = pack.first }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = pack.first.uppercase(Locale.US),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 9.5.sp
                                        ),
                                        color = if (active) Color(0xFF111111) else tokens.palette.ink
                                    )
                                }
                            }
                        }
                    }

                    "PLAYLISTS" -> {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            curatedMixes.forEach { mix ->
                                val active = selectedCurated == mix.first
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) mix.fourth else tokens.palette.surface)
                                        .border(if (active) 2.2.dp else 1.5.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                                        .bouncyClick { selectedCurated = mix.first }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = mix.first.uppercase(Locale.US),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 9.5.sp
                                        ),
                                        color = if (active) Color(0xFF111111) else tokens.palette.ink
                                    )
                                }
                            }
                        }
                    }

                    "VAULT" -> {
                        NeoBrutalTickerBar(
                            items = listOf(
                                "${offlineDownloads.size} OFFLINE FILES",
                                "ZERO BUFFER PLAYBACK",
                                "FULLSCREEN MP4",
                                "LOCAL AUDIO VAULT"
                            )
                        )
                    }

                    else -> {
                        NeoBrutalTickerBar(
                            items = listOf(
                                "BOUNZE STREAM ENGINE",
                                "OFFICIAL SQUARE ARTWORK",
                                "10-BAND DSP ACTIVE"
                            )
                        )
                    }
                }
            }
        }

        // 3. real youtube music library content (`my_yt`) or new home / albums / artists / playlists shelves
        if (section == "ALBUMS") {
            if (isLoading && catalogAlbums.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                        BounzeMascotLoader(label = "DIGGING ALBUM CRATES…", subLabel = selectedAlbumCategory)
                    }
                }
            } else if (catalogAlbums.isNotEmpty()) {
                items(catalogAlbums.chunked(ytCatalogCols)) { rowAlbums ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowAlbums.forEach { alb ->
                            CatalogAlbumCard(
                                album = alb,
                                onClick = { activeHubAlbum = alb },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat((ytCatalogCols - rowAlbums.size).coerceAtLeast(0)) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        } else if (section == "ARTISTS") {
            if (personalLib.subscribedArtists.isNotEmpty()) {
                item {
                    OrngPillBadge(text = "YOUR SUBSCRIBED ARTISTS (${personalLib.subscribedArtists.size})", bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF111111), useMono = true)
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        itemsIndexed(personalLib.subscribedArtists, key = { idx, it -> "sub_art_${idx}_${it.channelId}_${it.title}" }) { _, sub ->
                            val asArtist = YtArtistItem(browseId = sub.channelId, name = sub.title, thumbnailUrl = sub.thumbnailUrl)
                            CatalogArtistChipCard(
                                artist = asArtist,
                                onClick = { activeHubArtist = asArtist }
                            )
                        }
                    }
                }
            }
            if (isLoading && catalogArtists.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                        BounzeMascotLoader(label = "LOADING ARTISTS…", subLabel = selectedArtistCategory)
                    }
                }
            } else if (catalogArtists.isNotEmpty()) {
                items(catalogArtists.chunked(ytCatalogCols)) { rowArtists ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowArtists.forEach { art ->
                            CatalogArtistChipCard(
                                artist = art,
                                onClick = { activeHubArtist = art },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat((ytCatalogCols - rowArtists.size).coerceAtLeast(0)) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        } else if (section == "MY_YT") {
            if (isSyncingPersonalLib) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = tokens.palette.accent, strokeWidth = 3.dp)
                    }
                }
            } else {
                when (myLibSubTab) {
                    "LIKED" -> {
                        if (personalLib.likedTracks.isEmpty()) {
                            item {
                                OrngCard(containerColor = tokens.palette.surface) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = if (personalLib.connected) "NO LIKED MUSIC FOUND" else "SYNC YOUR REAL YOUTUBE MUSIC",
                                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                            color = tokens.palette.ink
                                        )
                                        Text(
                                            text = if (personalLib.connected) {
                                                "Like songs in YouTube Music and tap SYNC to see them here."
                                            } else {
                                                "Tap LINK YOUTUBE MUSIC below to grant read-only YouTube permission so your real Liked Songs, Playlists, and Subscribed Artists appear here."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.palette.inkMuted
                                        )
                                        BrutalMechanicalButton(
                                            onClick = { if (personalLib.connected) syncPersonalLibrary(true) else launchYouTubeScopeOAuth() },
                                            containerColor = Color(0xFFCCFF00),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
                                        ) {
                                            Text(
                                                text = if (personalLib.connected) "REFRESH LIKED MUSIC" else "LINK YOUTUBE MUSIC",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                                color = Color(0xFF111111)
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            itemsIndexed(personalLib.likedTracks, key = { idx, yt -> "yt_liked_${yt.videoId}_$idx" }) { idx, ytItem ->
                                YouTubeMusicTrackCard(
                                    item = ytItem,
                                    rankIndex = idx + 1,
                                    onPlayAudio = { onPlayAudio(ytItem) },
                                    onWatchVideo = { onWatchVideo(ytItem.copy(isVideo = true)) },
                                    onSave = {
                                        onSaveToLibrary(ytItem)
                                        onShowToast("Saved \"${ytItem.title}\" to Library")
                                    },
                                    activeAudioTask = activeDownloads["a_${ytItem.videoId}"] ?: activeDownloads[ytItem.videoId],
                                    activeVideoTask = activeDownloads["v_${ytItem.videoId}"],
                                    isAudioDownloaded = downloadedAudioIds.contains(ytItem.videoId),
                                    isVideoDownloaded = downloadedVideoIds.contains(ytItem.videoId),
                                    onDownloadAudio = { onDownloadMedia(ytItem, false) },
                                    onDownloadVideo = { onDownloadMedia(ytItem, true) }
                                )
                            }
                        }
                    }

                    "PLAYLISTS" -> {
                        val activePl = openedPlaylist
                        if (activePl != null) {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF7CD4FF))
                                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                        .bouncyClick { openedPlaylist = null }
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "${activePl.title.uppercase(Locale.US)} (${openedPlaylistTracks.size})",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                        color = Color(0xFF111111),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (isLoadingPlaylistTracks) {
                                item {
                                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(color = tokens.palette.accent, strokeWidth = 3.dp)
                                    }
                                }
                            } else {
                                itemsIndexed(openedPlaylistTracks, key = { idx, yt -> "yt_pl_${activePl.id}_${yt.videoId}_$idx" }) { idx, ytItem ->
                                    YouTubeMusicTrackCard(
                                        item = ytItem,
                                        rankIndex = idx + 1,
                                        onPlayAudio = { onPlayAudio(ytItem) },
                                        onWatchVideo = { onWatchVideo(ytItem.copy(isVideo = true)) },
                                        onSave = {
                                            onSaveToLibrary(ytItem)
                                            onShowToast("Saved \"${ytItem.title}\" to Library")
                                        },
                                        activeAudioTask = activeDownloads["a_${ytItem.videoId}"] ?: activeDownloads[ytItem.videoId],
                                        activeVideoTask = activeDownloads["v_${ytItem.videoId}"],
                                        isAudioDownloaded = downloadedAudioIds.contains(ytItem.videoId),
                                        isVideoDownloaded = downloadedVideoIds.contains(ytItem.videoId),
                                        onDownloadAudio = { onDownloadMedia(ytItem, false) },
                                        onDownloadVideo = { onDownloadMedia(ytItem, true) }
                                    )
                                }
                            }
                        } else if (personalLib.playlists.isEmpty()) {
                            item {
                                OrngCard(containerColor = tokens.palette.surface) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = if (personalLib.connected) "NO PLAYLISTS YET" else "LINK YOUTUBE TO VIEW PLAYLISTS",
                                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                            color = tokens.palette.ink
                                        )
                                        Text(
                                            text = "Your YouTube Music playlists appear here as soon as YouTube read access is linked.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.palette.inkMuted
                                        )
                                        if (!personalLib.connected) {
                                            BrutalMechanicalButton(
                                                onClick = { launchYouTubeScopeOAuth() },
                                                containerColor = Color(0xFF7CD4FF),
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
                                            ) {
                                                Text(
                                                    text = "LINK YOUTUBE MUSIC",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                                    color = Color(0xFF111111)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            itemsIndexed(personalLib.playlists, key = { idx, pl -> "pl_${pl.id}_$idx" }) { _, pl ->
                                PersonalPlaylistCard(
                                    playlist = pl,
                                    onOpen = {
                                        openedPlaylist = pl
                                        openedPlaylistTracks = emptyList()
                                        isLoadingPlaylistTracks = true
                                        playlistLoadJob?.cancel()
                                        playlistLoadJob = scope.launch {
                                            try {
                                                val token = YouTubePersonalLibraryClient.getSavedGoogleProviderToken(context)
                                                openedPlaylistTracks = YouTubePersonalLibraryClient
                                                    .fetchPlaylistTracks(token, pl.id)
                                                    .distinctBy { it.videoId }
                                            } catch (ce: CancellationException) {
                                                throw ce
                                            } catch (t: Throwable) {
                                                openedPlaylistTracks = emptyList()
                                                onShowToast("Could not load playlist: ${t.localizedMessage ?: "retry"}")
                                            } finally {
                                                isLoadingPlaylistTracks = false
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }

                    "ARTISTS" -> {
                        if (personalLib.subscribedArtists.isEmpty()) {
                            item {
                                OrngCard(containerColor = tokens.palette.surface) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "NO SUBSCRIBED ARTISTS LOADED",
                                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                            color = tokens.palette.ink
                                        )
                                        Text(
                                            text = "Link Google YouTube access to browse your subscribed artists and channels.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.palette.inkMuted
                                        )
                                    }
                                }
                            }
                        } else {
                            itemsIndexed(personalLib.subscribedArtists, key = { idx, a -> "sub_${a.channelId}_$idx" }) { _, artist ->
                                SubscribedArtistCard(
                                    artist = artist,
                                    onExploreArtist = {
                                        activeHubArtist = YtArtistItem(
                                            browseId = artist.channelId,
                                            name = artist.title,
                                            thumbnailUrl = artist.thumbnailUrl
                                        )
                                    }
                                )
                            }
                        }
                    }

                    "SAVED" -> {
                        if (cloudSaved.isEmpty()) {
                            item {
                                OrngCard(containerColor = tokens.palette.surface) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "NO BOOKMARKED TRACKS YET",
                                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                            color = tokens.palette.ink
                                        )
                                        Text(
                                            text = "Tap the Bookmark icon on any stream to save it to your BOUNZE! cloud vault.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.palette.inkMuted
                                        )
                                    }
                                }
                            }
                        } else {
                            itemsIndexed(cloudSaved, key = { idx, doc -> "cloud_${doc.videoId}_$idx" }) { idx, doc ->
                                val ytItem = doc.toYtItem()
                                YouTubeMusicTrackCard(
                                    item = ytItem,
                                    rankIndex = idx + 1,
                                    onPlayAudio = { onPlayAudio(ytItem) },
                                    onWatchVideo = { onWatchVideo(ytItem.copy(isVideo = true)) },
                                    onSave = { onRemoveCloudSaved(doc.videoId) },
                                    saveIconIsDelete = true,
                                    activeAudioTask = activeDownloads["a_${ytItem.videoId}"] ?: activeDownloads[ytItem.videoId],
                                    activeVideoTask = activeDownloads["v_${ytItem.videoId}"],
                                    isAudioDownloaded = downloadedAudioIds.contains(ytItem.videoId),
                                    isVideoDownloaded = downloadedVideoIds.contains(ytItem.videoId)
                                )
                            }
                        }
                    }
                }
            }
        } else if (section == "VAULT") {
            val activeList = activeDownloads.values.toList()
            if (activeList.isNotEmpty()) {
                item {
                    OrngCard(containerColor = Color(0xFF141620)) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OrngPillBadge(
                                    text = "ACTIVE DOWNLOADS (${activeList.size})",
                                    bgColor = Color(0xFFCCFF00),
                                    contentColor = Color(0xFF111111),
                                    useMono = true
                                )
                                OrngPillBadge(
                                    text = "CANCEL ALL",
                                    bgColor = Color(0xFFFF6B6B),
                                    contentColor = Color(0xFF111111),
                                    useMono = true,
                                    modifier = Modifier.bouncyClick { OfflineMediaDownloader.cancelAllDownloads() }
                                )
                            }
                            activeList.forEach { task ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF1E2230))
                                        .border(1.6.dp, Color(0xFFCCFF00), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = task.title,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = task.status,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.sp),
                                            color = Color(0xFFCCFF00),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(Color(0xFF2D3348))
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(task.progress.coerceIn(0.08f, 1f))
                                                    .height(6.dp)
                                                    .background(Color(0xFFCCFF00))
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFFFF6B6B))
                                            .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                            .bouncyClick { OfflineMediaDownloader.cancelDownload(task.videoId, task.isVideo) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Cancel", tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (offlineDownloads.isEmpty() && activeList.isEmpty()) {
                item {
                    OrngCard(containerColor = tokens.palette.surface) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            NeoBrutalWinkingMascot(size = 64.dp, isWinking = false, beatPulse = 0.2f)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "OFFLINE VAULT IS EMPTY",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = tokens.palette.ink
                                )
                                Text(
                                    "Tap Download on any stream card or inside the fullscreen player to save audio/video offline.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.palette.inkMuted
                                )
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(offlineDownloads, key = { idx, dl -> "dl_${dl.videoId}_${dl.isVideo}_$idx" }) { _, dl ->
                    OfflineVaultStreamCard(
                        item = dl,
                        onPlay = { onPlayOfflineDownload(dl) },
                        onExportToDevice = {
                            scope.launch {
                                val ok = OfflineMediaDownloader.exportToPublicMediaStore(context, dl)
                                onShowToast(
                                    if (ok) {
                                        "Exported to ${if (dl.isVideo) "Movies/BOUNZE" else "Music/BOUNZE"}!"
                                    } else {
                                        "Could not export ${dl.title}. Try again"
                                    }
                                )
                            }
                        },
                        onDelete = { onDeleteOfflineDownload(dl) }
                    )
                }
            }
        } else {
            if (!isLoading && heroSpotlight != null) {
                item(key = "hero_${heroSpotlight.videoId}") {
                    FeaturedStreamHeroCard(
                        item = heroSpotlight,
                        isDownloading = activeDownloads.containsKey(heroSpotlight.videoId) ||
                            activeDownloads.containsKey("a_${heroSpotlight.videoId}") ||
                            activeDownloads.containsKey("v_${heroSpotlight.videoId}"),
                        onPlayAudio = { onPlayAudio(heroSpotlight) },
                        onWatchVideo = { onWatchVideo(heroSpotlight.copy(isVideo = true)) },
                        onDownloadVideo = {
                            onDownloadMedia(heroSpotlight, true)
                            onShowToast("Saving HD video: ${heroSpotlight.title}")
                        },
                        onSave = {
                            onSaveToLibrary(heroSpotlight)
                            onShowToast("Saved \"${heroSpotlight.title}\" to Library")
                        }
                    )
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
                                onClick = { displayedItems.randomOrNull()?.let { onWatchVideo(it.copy(isVideo = true)) } },
                                containerColor = Color(0xFF7CD4FF),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.OndemandVideo, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(17.dp))
                                    Text(
                                        "RANDOM VIDEO",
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
                                            text = "Filter ${items.size} streams in this list...",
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

            if (section == "YT_HOME") {
                // Featured Albums Carousel on YT Music Home
                if (catalogAlbums.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "FEATURED ALBUMS",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                color = tokens.palette.ink
                            )
                            OrngPillBadge(
                                text = "SEE ALL →",
                                bgColor = Color(0xFFFFD84D),
                                contentColor = Color(0xFF111111),
                                useMono = true,
                                modifier = Modifier.bouncyClick { section = "ALBUMS" }
                            )
                        }
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            itemsIndexed(catalogAlbums.take(10), key = { idx, it -> "home_alb_${idx}_${it.browseId}_${it.title}" }) { _, alb ->
                                CatalogAlbumCard(album = alb, onClick = { activeHubAlbum = alb })
                            }
                        }
                    }
                }

                // Featured Artists Carousel on YT Music Home
                if (catalogArtists.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ARTISTS FOR YOU",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                color = tokens.palette.ink
                            )
                            OrngPillBadge(
                                text = "SEE ALL →",
                                bgColor = Color(0xFFFF9DE2),
                                contentColor = Color(0xFF111111),
                                useMono = true,
                                modifier = Modifier.bouncyClick { section = "ARTISTS" }
                            )
                        }
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            itemsIndexed(catalogArtists.take(10), key = { idx, it -> "home_art_${idx}_${it.browseId}_${it.name}" }) { _, art ->
                                CatalogArtistChipCard(artist = art, onClick = { activeHubArtist = art })
                            }
                        }
                    }
                }

                // Curated Playlists Quick Strip on YT Music Home
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PLAYLISTS & MIXES",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                            color = tokens.palette.ink
                        )
                        OrngPillBadge(
                            text = "ALL PLAYLISTS →",
                            bgColor = Color(0xFF7CD4FF),
                            contentColor = Color(0xFF111111),
                            useMono = true,
                            modifier = Modifier.bouncyClick { section = "PLAYLISTS" }
                        )
                    }
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        itemsIndexed(curatedMixes, key = { idx, it -> "home_pl_${idx}_${it.first}" }) { _, mix ->
                            Box(
                                modifier = Modifier
                                    .width(154.dp)
                                    .padding(end = 3.dp, bottom = 3.dp)
                            ) {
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
                                        .background(mix.fourth)
                                        .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
                                        .bouncyClick {
                                            selectedCurated = mix.first
                                            section = "PLAYLISTS"
                                        }
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OrngPillBadge(text = mix.second, bgColor = Color(0xFF111111), contentColor = Color(0xFFCCFF00), useMono = true)
                                    Text(
                                        text = mix.first,
                                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                        color = Color(0xFF111111),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "CURATED MIX",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold, fontSize = 8.5.sp),
                                        color = Color(0xFF222222)
                                    )
                                }
                            }
                        }
                    }
                }

                if (displayedItems.isNotEmpty()) {
                    item {
                        Text(
                            text = "QUICK PICKS · ${selectedMood.uppercase(Locale.US)}",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                            color = tokens.palette.ink
                        )
                    }
                }
            }

            if (section == "PLAYLISTS" && personalLib.playlists.isNotEmpty()) {
                item {
                    OrngPillBadge(text = "YOUR YOUTUBE PLAYLISTS (${personalLib.playlists.size})", bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF111111), useMono = true)
                }
                itemsIndexed(personalLib.playlists.take(6), key = { idx, it -> "pl_tab_${idx}_${it.id}" }) { _, pl ->
                    PersonalPlaylistCard(
                        playlist = pl,
                        onOpen = {
                            section = "MY_YT"
                            myLibSubTab = "PLAYLISTS"
                            openedPlaylist = pl
                            playlistLoadJob?.cancel()
                            playlistLoadJob = scope.launch {
                                isLoadingPlaylistTracks = true
                                try {
                                    val token = YouTubePersonalLibraryClient.getSavedGoogleProviderToken(context)
                                    openedPlaylistTracks = YouTubePersonalLibraryClient
                                        .fetchPlaylistTracks(token, pl.id)
                                        .distinctBy { it.videoId }
                                } catch (ce: CancellationException) {
                                    throw ce
                                } catch (t: Throwable) {
                                    openedPlaylistTracks = emptyList()
                                    onShowToast("Could not load playlist: ${t.localizedMessage ?: "retry"}")
                                } finally {
                                    isLoadingPlaylistTracks = false
                                }
                            }
                        }
                    )
                }
                item {
                    OrngPillBadge(text = "CURATED PLAYLIST · ${selectedCurated.uppercase(Locale.US)}", bgColor = Color(0xFF7CD4FF), contentColor = Color(0xFF111111), useMono = true)
                }
            }

            if (isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BounzeMascotLoader(
                            label = "TUNING STREAM FEED…",
                            subLabel = "Loading curated tracks"
                        )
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
                                    text = if (section == "SEARCH") "SEARCH CATALOG" else "NO STREAMS LOADED",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = tokens.palette.ink
                                )
                                Text(
                                    text = if (section == "SEARCH") {
                                        "Type any song, artist, or paste a YouTube / Playlist URL to play in HD."
                                    } else {
                                        "Check your connection or tap Retry to refresh this feed."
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
                val rankOffset = if (heroSpotlight != null && displayedItems.size > 1) 2 else 1
                if (ytUseTwoColTracks) {
                    itemsIndexed(listItems.chunked(2), key = { rowIdx, pair -> "row_${rowIdx}_${pair.first().videoId}" }) { rowIdx, pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEachIndexed { colIdx, ytItem ->
                                Box(modifier = Modifier.weight(1f)) {
                                    YouTubeMusicTrackCard(
                                        item = ytItem,
                                        rankIndex = rowIdx * 2 + colIdx + rankOffset,
                                        onPlayAudio = { onPlayAudio(ytItem) },
                                        onWatchVideo = { onWatchVideo(ytItem.copy(isVideo = true)) },
                                        onSave = {
                                            onSaveToLibrary(ytItem)
                                            onShowToast("Saved \"${ytItem.title}\" to Library")
                                        },
                                        activeAudioTask = activeDownloads["a_${ytItem.videoId}"] ?: activeDownloads[ytItem.videoId],
                                        activeVideoTask = activeDownloads["v_${ytItem.videoId}"],
                                        isAudioDownloaded = downloadedAudioIds.contains(ytItem.videoId),
                                        isVideoDownloaded = downloadedVideoIds.contains(ytItem.videoId),
                                        onDownloadAudio = { onDownloadMedia(ytItem, false) },
                                        onDownloadVideo = { onDownloadMedia(ytItem, true) }
                                    )
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                } else {
                    itemsIndexed(listItems, key = { idx, yt -> "${yt.videoId}_${idx}" }) { idx, ytItem ->
                        YouTubeMusicTrackCard(
                            item = ytItem,
                            rankIndex = idx + rankOffset,
                            onPlayAudio = { onPlayAudio(ytItem) },
                            onWatchVideo = { onWatchVideo(ytItem.copy(isVideo = true)) },
                            onSave = {
                                onSaveToLibrary(ytItem)
                                onShowToast("Saved \"${ytItem.title}\" to Library")
                            },
                            activeAudioTask = activeDownloads["a_${ytItem.videoId}"] ?: activeDownloads[ytItem.videoId],
                            activeVideoTask = activeDownloads["v_${ytItem.videoId}"],
                            isAudioDownloaded = downloadedAudioIds.contains(ytItem.videoId),
                            isVideoDownloaded = downloadedVideoIds.contains(ytItem.videoId),
                            onDownloadAudio = { onDownloadMedia(ytItem, false) },
                            onDownloadVideo = { onDownloadMedia(ytItem, true) }
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun PersonalPlaylistCard(
    playlist: YtPersonalPlaylist,
    onOpen: () -> Unit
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
                .bouncyClick { onOpen() }
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF7CD4FF))
                    .border(2.dp, tokens.palette.ink, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (playlist.thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = playlist.thumbnailUrl,
                        contentDescription = playlist.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(26.dp))
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = playlist.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = tokens.palette.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${playlist.itemCount} TRACKS · ${playlist.privacyStatus.uppercase(Locale.US)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                    color = tokens.palette.inkMuted,
                    maxLines = 1
                )
            }

            OrngPillBadge(
                text = "OPEN",
                bgColor = Color(0xFFCCFF00),
                contentColor = Color(0xFF111111),
                useMono = true
            )
        }
    }
}

@Composable
private fun SubscribedArtistCard(
    artist: YtSubscribedArtist,
    onExploreArtist: () -> Unit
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
                .bouncyClick { onExploreArtist() }
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFF9DE2))
                    .border(2.dp, tokens.palette.ink, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (artist.thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = artist.thumbnailUrl,
                        contentDescription = artist.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Rounded.Person, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(24.dp))
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = artist.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = tokens.palette.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "SUBSCRIBED ARTIST",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                    color = tokens.palette.inkMuted
                )
            }

            OrngPillBadge(
                text = "PLAY",
                bgColor = Color(0xFFFF9DE2),
                contentColor = Color(0xFF111111),
                useMono = true
            )
        }
    }
}

@Composable
private fun FeaturedStreamHeroCard(
    item: YtMusicItem,
    isDownloading: Boolean,
    onPlayAudio: () -> Unit,
    onWatchVideo: () -> Unit,
    onDownloadVideo: () -> Unit,
    onSave: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val screenW = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
    val isCompact = screenW < 395
    val heroHeight = if (screenW >= 640) 208.dp else 168.dp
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
                .background(Color(0xFF12141E))
                .border(2.6.dp, tokens.palette.ink, RoundedCornerShape(18.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(heroHeight)
                    .clickable { onPlayAudio() }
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
                                0.5f to Color(0x330A0B10),
                                1.0f to Color(0xF012141E)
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
                        text = "#01 SPOTLIGHT",
                        bgColor = Color(0xFFCCFF00),
                        contentColor = Color(0xFF111111),
                        useMono = true
                    )
                    if (!isCompact) {
                        OrngPillBadge(
                            text = "HI-FI AUDIO",
                            bgColor = Color(0xFFFFD84D),
                            contentColor = Color(0xFF111111),
                            useMono = true
                        )
                    }
                    if (item.durationSec > 0L) {
                        OrngPillBadge(
                            text = formatDurationMs(item.durationSec * 1000L),
                            bgColor = Color(0xFF141620),
                            contentColor = Color.White,
                            useMono = true
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = Color.White,
                        maxLines = 2,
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isCompact) 9.dp else 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFCCFF00))
                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                        .bouncyClick { onPlayAudio() }
                        .padding(horizontal = 6.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Headphones, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (isCompact) "AUDIO" else "PLAY AUDIO",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = if (isCompact) 9.sp else 10.sp
                        ),
                        color = Color(0xFF111111),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF7CD4FF))
                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                        .bouncyClick { onWatchVideo() }
                        .padding(horizontal = 6.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.OndemandVideo, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (isCompact) "VIDEO" else "WATCH HD",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = if (isCompact) 9.sp else 10.sp
                        ),
                        color = Color(0xFF111111),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .size(if (isCompact) 36.dp else 38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isDownloading) Color(0xFFFF9DE2) else Color(0xFFFFD84D))
                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                        .bouncyClick { onDownloadVideo() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = "Download HD", tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                }

                Box(
                    modifier = Modifier
                        .size(if (isCompact) 36.dp else 38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFC7B8FF))
                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                        .bouncyClick { onSave() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Save", tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun OfflineVaultStreamCard(
    item: OfflineDownloadItem,
    onPlay: () -> Unit,
    onExportToDevice: () -> Unit = {},
    onDelete: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val isCompact = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 395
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
                .bouncyClick { onPlay() }
                .padding(if (isCompact) 8.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 7.dp else 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (isCompact) 48.dp else 54.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (item.isVideo) Color(0xFF7CD4FF) else Color(0xFFCCFF00))
                    .border(2.dp, tokens.palette.ink, RoundedCornerShape(10.dp)),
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
                        if (item.isVideo) Icons.Rounded.VideoLibrary else Icons.Rounded.Headphones,
                        contentDescription = null,
                        tint = Color(0xFF111111),
                        modifier = Modifier.size(24.dp)
                    )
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
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append(item.artist)
                        append(" · ")
                        append(item.qualityLabel)
                        append(" · ")
                        append(OfflineMediaDownloader.formatBytes(item.sizeBytes))
                        if (item.hasSyncedLyrics) append(" · LRC")
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.sp),
                    color = tokens.palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val btnSz = if (isCompact) 34.dp else 38.dp
            Box(
                modifier = Modifier
                    .size(btnSz)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (item.isVideo) Color(0xFF7CD4FF) else Color(0xFFCCFF00))
                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                    .bouncyClick { onPlay() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play Offline", tint = Color(0xFF111111), modifier = Modifier.size(20.dp))
            }

            Box(
                modifier = Modifier
                    .size(btnSz)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFFD84D))
                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                    .bouncyClick { onExportToDevice() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Save, contentDescription = "Save to Device Folder", tint = Color(0xFF111111), modifier = Modifier.size(17.dp))
            }

            Box(
                modifier = Modifier
                    .size(btnSz)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFF6B6B))
                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                    .bouncyClick { onDelete() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = Color(0xFF111111), modifier = Modifier.size(17.dp))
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
    val hasDownloadAction = !saveIconIsDelete && (onDownloadAudio != null || onDownloadVideo != null)
    val triggerDownload: () -> Unit = {
        if (item.isVideo && onDownloadVideo != null && !isVideoDownloaded) {
            onDownloadVideo()
        } else if (onDownloadAudio != null) {
            onDownloadAudio()
        } else {
            onDownloadVideo?.invoke()
        }
    }

    // Measure ACTUAL card width (fixes 51dp title squish in 2-column tablet grids!)
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
        val useTwoTierCompact = maxWidth < 405.dp
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 4.dp, y = 4.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(tokens.palette.ink)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(tokens.palette.surface)
                .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
                .bouncyClick { if (item.isVideo) onWatchVideo() else onPlayAudio() }
                .padding(if (useTwoTierCompact) 9.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(if (useTwoTierCompact) 54.dp else 58.dp)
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
                    if (isAudioDownloaded || isVideoDownloaded) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .background(Color(0xFFCCFF00))
                                .padding(2.dp)
                        ) {
                            Icon(
                                Icons.Rounded.OfflinePin,
                                contentDescription = "Downloaded",
                                tint = Color(0xFF111111),
                                modifier = Modifier.size(11.dp)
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
                        maxLines = 2,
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
                    val activeTask = activeVideoTask ?: activeAudioTask
                    if (activeTask != null) {
                        Text(
                            text = activeTask.status,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 8.5.sp
                            ),
                            color = tokens.palette.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFCCFF00))
                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                        .bouncyClick { onPlayAudio() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Play Audio", tint = Color(0xFF111111), modifier = Modifier.size(21.dp))
                }

                if (!useTwoTierCompact) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF7CD4FF))
                            .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                            .bouncyClick { onWatchVideo() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.OndemandVideo, contentDescription = "Watch HD", tint = Color(0xFF111111), modifier = Modifier.size(19.dp))
                    }

                    Box(
                        modifier = Modifier
                            .size(38.dp)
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
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    if (hasDownloadAction) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        activeAudioTask != null || activeVideoTask != null -> Color(0xFFFF9DE2)
                                        isAudioDownloaded || isVideoDownloaded -> Color(0xFF5CF28B)
                                        else -> Color(0xFFE9E2FF)
                                    }
                                )
                                .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                .bouncyClick(onClick = triggerDownload),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isAudioDownloaded || isVideoDownloaded) Icons.Rounded.Check else Icons.Rounded.Download,
                                contentDescription = if (isAudioDownloaded || isVideoDownloaded) "Downloaded" else "Download Offline",
                                tint = Color(0xFF111111),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Compact-screen second row so titles get 100% breathing room & buttons stay easy to tap
            if (useTwoTierCompact) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF7CD4FF))
                            .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                            .bouncyClick { onWatchVideo() }
                            .padding(vertical = 6.dp, horizontal = 6.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.OndemandVideo, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "VIDEO",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.5.sp),
                            color = Color(0xFF111111),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (saveIconIsDelete) Color(0xFFFF6B6B) else Color(0xFFFFD84D))
                            .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                            .bouncyClick { onSave() }
                            .padding(vertical = 6.dp, horizontal = 6.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (saveIconIsDelete) Icons.Rounded.Delete else Icons.Rounded.BookmarkAdd,
                            contentDescription = null,
                            tint = Color(0xFF111111),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (saveIconIsDelete) "REMOVE" else "SAVE",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.5.sp),
                            color = Color(0xFF111111),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    if (hasDownloadAction) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    when {
                                        activeAudioTask != null || activeVideoTask != null -> Color(0xFFFF9DE2)
                                        isAudioDownloaded || isVideoDownloaded -> Color(0xFF5CF28B)
                                        else -> Color(0xFFE9E2FF)
                                    }
                                )
                                .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                .bouncyClick(onClick = triggerDownload)
                                .padding(vertical = 6.dp, horizontal = 6.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isAudioDownloaded || isVideoDownloaded) Icons.Rounded.Check else Icons.Rounded.Download,
                                contentDescription = null,
                                tint = Color(0xFF111111),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                if (isAudioDownloaded || isVideoDownloaded) "SAVED" else "OFFLINE",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.5.sp),
                                color = Color(0xFF111111),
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

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun InAppYouTubeOAuthDialog(
    onDismiss: () -> Unit,
    onAuthCompleted: () -> Unit,
    onFallbackExternalBrowser: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalOrngTokens.current
    val scope = rememberCoroutineScope()
    val oauthUrl = remember(context) {
        YouTubePersonalLibraryClient.buildSupabaseYouTubeOAuthUrl(
            supabaseUrl = GoogleAuthManager.getVerifiedBaseUrl(context),
            redirectUri = "bounze://auth/callback"
        )
    }
    var pageLoading by remember { mutableStateOf(true) }
    var callbackHandled by remember { mutableStateOf(false) }

    BounzeFullBleedDialog(onDismissRequest = onDismiss) {
        androidx.activity.compose.BackHandler(enabled = true) { onDismiss() }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.palette.surface)
        ) {
            BrutalModalTopHeader(
                title = "LINK YOUTUBE MUSIC",
                subtitle = "IN-APP GOOGLE SIGN-IN · NO EXTERNAL BROWSER",
                headerBg = Color(0xFFCCFF00),
                onClose = onDismiss
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF141620))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (pageLoading) "LOADING GOOGLE AUTH..." else "SIGN IN TO SYNC LIKES & PLAYLISTS",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.sp
                    ),
                    color = Color(0xFFCCFF00),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                OrngPillBadge(
                    text = "USE BROWSER",
                    bgColor = Color(0xFF7CD4FF),
                    contentColor = Color(0xFF111111),
                    useMono = true,
                    modifier = Modifier.bouncyClick { onFallbackExternalBrowser() }
                )
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            val cm = CookieManager.getInstance()
                            cm.setAcceptCookie(true)
                            cm.setAcceptThirdPartyCookies(this, true)
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.javaScriptCanOpenWindowsAutomatically = true
                            settings.setSupportMultipleWindows(false)
                            settings.userAgentString = settings.userAgentString
                                .replace("; wv", "")
                                .replace(Regex("""Version/\d+\.\d+\s*"""), "")
                            webViewClient = object : WebViewClient() {
                                private fun interceptIfCallback(uri: Uri?): Boolean {
                                    if (uri == null) return false
                                    val scheme = uri.scheme?.lowercase(Locale.US).orEmpty()
                                    if (scheme == "bounze" || scheme == "com.anmnso.bounze") {
                                        if (!callbackHandled) {
                                            callbackHandled = true
                                            val frag = uri.fragment.orEmpty()
                                            val fragMap = frag.split("&").mapNotNull { part ->
                                                val idx = part.indexOf('=')
                                                if (idx > 0) part.substring(0, idx) to Uri.decode(part.substring(idx + 1)) else null
                                            }.toMap()
                                            val pTok = fragMap["provider_token"].orEmpty()
                                                .ifBlank { uri.getQueryParameter("provider_token").orEmpty() }
                                            val pRef = fragMap["provider_refresh_token"].orEmpty()
                                                .ifBlank { uri.getQueryParameter("provider_refresh_token").orEmpty() }
                                            if (pTok.isNotBlank()) {
                                                YouTubePersonalLibraryClient.saveGoogleProviderTokens(ctx, pTok, pRef)
                                            }
                                            GoogleAuthManager.handleOAuthCallbackUri(
                                                context = ctx,
                                                uri = uri,
                                                scope = scope,
                                                onAuthSuccess = { _ ->
                                                    onShowToast("YouTube Music connected in-app!")
                                                    onAuthCompleted()
                                                }
                                            )
                                        }
                                        return true
                                    }
                                    return false
                                }

                                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                    return interceptIfCallback(request?.url)
                                }

                                @Deprecated("Deprecated in Java")
                                override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                                    return interceptIfCallback(url?.let { Uri.parse(it) })
                                }

                                override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                                    pageLoading = true
                                    url?.let { interceptIfCallback(Uri.parse(it)) }
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    pageLoading = false
                                }
                            }
                            loadUrl(oauthUrl)
                        }
                    }
                )
                if (pageLoading) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xEE111111))
                            .border(2.dp, Color(0xFFCCFF00), RoundedCornerShape(14.dp))
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        BounzeMascotLoader(label = "CONNECTING GOOGLE", mascotSize = 36.dp, compact = true)
                    }
                }
            }
        }
    }
}
