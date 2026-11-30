package com.example.orng.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.orng.PlaybackUiState
import com.example.orng.audio.AudioTelemetry
import com.example.orng.companion.CompanionUiSnapshot
import com.example.orng.data.ArcadeScoreEntity
import com.example.orng.data.CoinLedgerEntity
import com.example.orng.data.CompanionEntity
import com.example.orng.data.CustomThemeEntity
import com.example.orng.data.ListeningEventEntity
import com.example.orng.data.LyricsEntity
import com.example.orng.data.OrngSettingsState
import com.example.orng.data.TrackEntity
import com.example.orng.data.WidgetLayoutEntity
import com.example.orng.online.BounzeOnlineService
import com.example.orng.online.DownloadTaskProgress
import com.example.orng.online.OfflineDownloadItem
import com.example.orng.online.OnlineRadioStation
import com.example.orng.online.YtMusicItem
import com.example.ui.theme.AlbumArtPastelExtractor
import com.example.ui.theme.BorderStyle
import com.example.ui.theme.DecorativeOverlay
import com.example.ui.theme.LocalOrngTokens
import com.example.ui.theme.OrngThemes
import kotlinx.coroutines.launch

enum class ExploreDestination(val title: String) {
    YOUTUBE_MUSIC("YouTube Music"),
    ANALYTICS("Listening Analytics"),
    THEMES("Themes & Patterns"),
    WIDGETS("Home Screen Widgets"),
    RADIO("Live Web Radio"),
    ARCADE("Music Arcade"),
    SETTINGS("Settings & Backups")
}

private data class StudioTile(
    val dest: ExploreDestination,
    val title: String,
    val subtitle: String,
    val badge: String,
    val icon: ImageVector,
    val testTag: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExploreStudioHub(
    settings: OrngSettingsState,
    paletteName: String,
    playback: PlaybackUiState,
    telemetry: AudioTelemetry,
    tracks: List<TrackEntity>,
    lyrics: List<LyricsEntity>,
    listeningEvents: List<ListeningEventEntity>,
    customThemes: List<CustomThemeEntity>,
    widgetLayouts: List<WidgetLayoutEntity>,
    companion: CompanionEntity,
    equippedAccessories: Set<String>,
    coinLedger: List<CoinLedgerEntity>,
    arcadeScores: List<ArcadeScoreEntity>,
    activeLyricLine: String,
    onSelectTheme: (String) -> Unit,
    onSaveCustomTheme: (String, Boolean, String, String, String, String, String, Float, BorderStyle, DecorativeOverlay) -> Unit,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit,
    onImportTtBluescreensFont: () -> Unit,
    onSaveWidgetLayout: (WidgetLayoutEntity) -> Unit,
    onSelectBuddy: (String) -> Unit,
    onSetPlacement: (String) -> Unit,
    onToggleChatter: () -> Unit,
    onPetCompanion: () -> Unit,
    onBuyOrEquipWardrobe: (String, Int, String) -> Unit,
    onTogglePlay: () -> Unit,
    onSeekStart: () -> Unit,
    onPlaySnippetTrack: (TrackEntity) -> Unit,
    onPauseAudio: () -> Unit,
    onRecordArcadeScore: (String, String?, Int, Float, String, Int) -> Unit,
    onOpenEqualizer: () -> Unit = {},
    onOpenQuickJump: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSettingsCategory: (String) -> Unit = { onOpenSettings() },
    onOpenQueue: () -> Unit = {},
    onOpenAudioInfo: () -> Unit = {},
    onReplayWalkthrough: () -> Unit = {},
    onPlayRadioStream: (title: String, streamUrl: String, genre: String) -> Unit = { _, _, _ -> },
    onPlayYouTubeAudio: (YtMusicItem) -> Unit = {},
    onWatchYouTubeVideo: (YtMusicItem) -> Unit = {},
    offlineDownloads: List<OfflineDownloadItem> = emptyList(),
    activeDownloadTasks: Map<String, DownloadTaskProgress> = emptyMap(),
    onDownloadYouTubeMedia: (YtMusicItem, Boolean) -> Unit = { _, _ -> },
    onPlayOfflineDownload: (OfflineDownloadItem) -> Unit = {},
    onDeleteOfflineDownload: (OfflineDownloadItem) -> Unit = {},
    onShowToast: (String) -> Unit,
    companionSnapshot: CompanionUiSnapshot = CompanionUiSnapshot(),
    dailyQuestClaimedToday: Boolean = false,
    onClaimDailyQuest: () -> Unit = {},
    isDarkTheme: Boolean = false,
    onToggleDarkMode: () -> Unit = {},
    onOpenCreativeStudio: (String) -> Unit = {}
) {
    val tokens = LocalOrngTokens.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    var activeDestination by remember { mutableStateOf<ExploreDestination?>(null) }

    BackHandler(enabled = activeDestination != null) {
        activeDestination = null
    }

    AnimatedContent(
        targetState = activeDestination,
        transitionSpec = {
            val forward = targetState != null
            val enter = slideInHorizontally(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) { if (forward) it / 3 else -it / 3 } + fadeIn(tween(180))
            val exit = slideOutHorizontally(tween(160)) { if (forward) -it / 4 else it / 4 } + fadeOut(tween(140))
            enter togetherWith exit
        },
        label = "bounze_menu_transition"
    ) { currentDest ->
        if (currentDest != null) {
            Column(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.palette.surface)
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NeoBrutalOptionPill(
                            label = "MENU",
                            selected = true,
                            selectedColor = tokens.palette.cardHighlight,
                            leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                            onClick = { activeDestination = null },
                            modifier = Modifier.testTag("explore_back_btn")
                        )
                        OrngPillBadge(text = currentDest.title.uppercase(), bgColor = tokens.palette.accent, contentColor = tokens.palette.onAccent)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.4.dp)
                            .background(tokens.palette.borderColor)
                    )
                }

                when (currentDest) {
                    ExploreDestination.THEMES, ExploreDestination.WIDGETS -> ThemeAndWidgetStudioScreen(
                        settings = settings,
                        customThemes = customThemes,
                        widgetLayouts = widgetLayouts,
                        playback = playback,
                        activeLyricLine = activeLyricLine,
                        companionBuddyId = companion.selectedBuddy,
                        coins = 0,
                        onSelectTheme = onSelectTheme,
                        onSaveCustomTheme = onSaveCustomTheme,
                        onUpdateSettings = onUpdateSettings,
                        onImportTtBluescreensFont = onImportTtBluescreensFont,
                        onSaveWidgetLayout = onSaveWidgetLayout,
                        onShowToast = onShowToast,
                        initialSection = if (currentDest == ExploreDestination.WIDGETS) "WIDGETS" else "THEMES"
                    )

                    ExploreDestination.RADIO -> LiveWebRadioScreen(
                        currentStreamTitle = playback.currentTrack?.title.orEmpty(),
                        onPlayRadioStream = onPlayRadioStream,
                        onShowToast = onShowToast
                    )

                    ExploreDestination.YOUTUBE_MUSIC -> YouTubeMusicHubScreen(
                        offlineDownloads = offlineDownloads,
                        activeDownloads = activeDownloadTasks,
                        onPlayAudio = onPlayYouTubeAudio,
                        onWatchVideo = onWatchYouTubeVideo,
                        onDownloadMedia = onDownloadYouTubeMedia,
                        onPlayOfflineDownload = onPlayOfflineDownload,
                        onDeleteOfflineDownload = onDeleteOfflineDownload,
                        onShowToast = onShowToast
                    )

                    ExploreDestination.ANALYTICS -> ListeningAnalyticsDashboard(
                        tracks = tracks,
                        listeningEvents = listeningEvents
                    )

                    ExploreDestination.ARCADE -> CompanionAndArcadeScreen(
                        companion = companion,
                        coinLedger = coinLedger,
                        arcadeScores = arcadeScores,
                        tracks = tracks,
                        lyrics = lyrics,
                        currentTrack = playback.currentTrack,
                        positionMs = playback.positionMs,
                        isPlaying = playback.isPlaying,
                        telemetry = telemetry,
                        latencyMs = settings.rhythmLatencyMs,
                        reducedMotion = settings.reducedMotion,
                        onSelectBuddy = onSelectBuddy,
                        onSetPlacement = onSetPlacement,
                        onToggleChatter = onToggleChatter,
                        onPetCompanion = onPetCompanion,
                        onBuyOrEquipWardrobe = onBuyOrEquipWardrobe,
                        onLatencyChange = { ms -> onUpdateSettings { it.copy(rhythmLatencyMs = ms) } },
                        onTogglePlay = onTogglePlay,
                        onSeekStart = onSeekStart,
                        onPlaySnippetTrack = onPlaySnippetTrack,
                        onPauseAudio = onPauseAudio,
                        onRecordArcadeScore = onRecordArcadeScore,
                        companionSnapshot = companionSnapshot,
                        dailyQuestClaimedToday = dailyQuestClaimedToday,
                        onClaimDailyQuest = onClaimDailyQuest,
                        initialSection = "ARCADE"
                    )

                    ExploreDestination.SETTINGS -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 156.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            OrngCard(onClick = onOpenSettings, windowTitle = "SYSTEM") {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Settings, Backups & Auto-Scan", style = MaterialTheme.typography.titleMedium, color = tokens.palette.ink)
                                        Text("Export JSON/ZIP backups & customize audio engine", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                                    }
                                    Icon(Icons.Rounded.Settings, contentDescription = "Open Settings", tint = tokens.palette.accent)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val tiles = listOf(
                StudioTile(ExploreDestination.YOUTUBE_MUSIC, "YouTube Music", "Ad-free audio & HD videos · Hold to save", "NO ADS", Icons.Rounded.OndemandVideo, "tile_ytmusic"),
                StudioTile(ExploreDestination.ANALYTICS, "Listening Analytics", "D3.js yearly & monthly trend charts", "D3.JS", Icons.Rounded.AutoGraph, "tile_analytics"),
                StudioTile(ExploreDestination.THEMES, "Themes & Squares", paletteName, "${OrngThemes.allBuiltIn.size} FREE", Icons.Rounded.Palette, "tile_themes"),
                StudioTile(ExploreDestination.WIDGETS, "Home Widgets", "Album Art, iPod, Vinyl & Bento", "11 WIDGETS", Icons.Rounded.Widgets, "tile_widgets"),
                StudioTile(ExploreDestination.RADIO, "Live Web Radio", "Global streams + 10-band DSP", "ONLINE", Icons.Rounded.Radio, "tile_radio"),
                StudioTile(ExploreDestination.ARCADE, "Music Arcade", "Block Blast, Tetris & Rhythm", "8 GAMES", Icons.Rounded.SportsEsports, "tile_arcade"),
                StudioTile(ExploreDestination.SETTINGS, "System Settings", "Audio, Lists, BT & Backups", "14 ENGINES", Icons.Rounded.Settings, "tile_settings")
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .brutalElasticOverscroll(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = statusBarTop + 10.dp, bottom = 160.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "BOUNZE! MENU",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = tokens.palette.ink
                            )
                            Text(
                                "${tracks.size} local · ${offlineDownloads.size} offline · ${OrngThemes.allBuiltIn.size} themes",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                color = tokens.palette.inkMuted
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            NeoBrutalCircleButton(
                                onClick = onToggleDarkMode,
                                bgColor = if (isDarkTheme) Color(0xFFFFD84D) else Color(0xFF18181D),
                                size = 42.dp,
                                modifier = Modifier.testTag("menu_dark_mode_btn")
                            ) {
                                Icon(
                                    imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = if (isDarkTheme) "Switch to Light Mode" else "Switch to Dark Mode",
                                    tint = if (isDarkTheme) Color(0xFF111111) else Color(0xFFCCFF00),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            NeoBrutalCircleButton(
                                onClick = onOpenQuickJump,
                                bgColor = tokens.palette.cardHighlight,
                                size = 42.dp
                            ) {
                                Icon(Icons.Rounded.Search, contentDescription = "Quick Jump", tint = Color(0xFF111111), modifier = Modifier.size(20.dp))
                            }
                            NeoBrutalCircleButton(
                                onClick = onOpenSettings,
                                bgColor = tokens.palette.accent,
                                size = 42.dp
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = tokens.palette.onAccent, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }

                item {
                    OrngCard(
                        containerColor = Color(0xFFCCFF00),
                        onClick = { onOpenCreativeStudio("RECEIPT") },
                        modifier = Modifier.testTag("menu_creative_studio_banner")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CREATIVE & EXPORT LAB (8 STUDIOS)",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = Color(0xFF111111)
                                )
                                Text(
                                    text = "Receipts · Vinyl OBI · Posters · Polaroids · Riso · Mixtape A/B",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                    color = Color(0xFF23202A)
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF111111))
                                    .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "OPEN",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = Color(0xFFCCFF00),
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = Color(0xFFCCFF00),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                item {
                    NeoBrutalTickerBar(
                        items = listOf(
                            "BOUNZE! HI-RES",
                            "ENGINE: ${settings.audioOutputPlugin}",
                            "QUEUE: ${playback.queue.size} TRACKS",
                            "${settings.bitDepth}-BIT DSP",
                            "THEME: $paletteName"
                        )
                    )
                }

                item {
                    NeoBrutal3DCard(
                        faceColor = tokens.palette.surface,
                        extrudeColor = tokens.palette.accent2
                    ) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NeoBrutalOptionPill(label = "All 14 Settings", selected = true, onClick = onOpenSettings)
                            NeoBrutalOptionPill(label = "Live Web Radio", selected = false, onClick = { activeDestination = ExploreDestination.RADIO })
                            NeoBrutalOptionPill(label = "Audio Info", selected = false, onClick = onOpenAudioInfo)
                            NeoBrutalOptionPill(label = "Queue (${playback.queue.size})", selected = false, onClick = onOpenQueue)
                            NeoBrutalOptionPill(label = "Audio Engine", selected = false, onClick = { onOpenSettingsCategory("AUDIO") })
                            NeoBrutalOptionPill(label = "List Options", selected = false, onClick = { onOpenSettingsCategory("LISTS") })
                            NeoBrutalOptionPill(label = "Gestures", selected = false, onClick = { onOpenSettingsCategory("GESTURES") })
                            NeoBrutalOptionPill(label = "Headset / BT", selected = false, onClick = { onOpenSettingsCategory("HEADSET") })
                            NeoBrutalOptionPill(label = "Lyrics Sources", selected = false, onClick = { onOpenSettingsCategory("LYRICS") })
                            NeoBrutalOptionPill(label = "Replay Setup", selected = false, onClick = onReplayWalkthrough)
                        }
                    }
                }

                val rows = tiles.chunked(2)
                items(rows.size) { rowIdx ->
                    val pair = rows[rowIdx]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEachIndexed { colIdx, tile ->
                            val pastel = tokens.folderPastels[(rowIdx * 2 + colIdx) % tokens.folderPastels.size]
                            val tileInk = AlbumArtPastelExtractor.ensureReadableInk(tokens.palette.ink, pastel)
                            OrngCard(
                                containerColor = pastel,
                                windowTitle = if (tokens.isRetroWindow) tile.badge else null,
                                onClick = {
                                    if (tile.dest == ExploreDestination.SETTINGS) onOpenSettings()
                                    else activeDestination = tile.dest
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag(tile.testTag)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(tile.icon, contentDescription = null, tint = tileInk, modifier = Modifier.size(26.dp))
                                        OrngPillBadge(
                                            text = tile.badge,
                                            bgColor = tokens.palette.surface,
                                            contentColor = tokens.palette.ink,
                                            useMono = true
                                        )
                                    }
                                    Text(
                                        text = tile.title,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = tokens.displayFont,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = tileInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = tile.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tileInk.copy(alpha = 0.84f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }

                // Restored Signature Credits Footer
                item {
                    Spacer(Modifier.height(4.dp))
                    BounzeCreatorSignatureCard()
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiveWebRadioScreen(
    currentStreamTitle: String,
    onPlayRadioStream: (title: String, streamUrl: String, genre: String) -> Unit,
    onShowToast: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val scope = rememberCoroutineScope()
    val genres = remember {
        listOf("lofi", "synthwave", "jazz", "electronic", "classical", "ambient", "hiphop", "rock")
    }
    var selectedGenre by remember { mutableStateOf("lofi") }
    var searchQuery by remember { mutableStateOf("") }
    var customStreamUrl by remember { mutableStateOf("") }
    var stations by remember { mutableStateOf<List<OnlineRadioStation>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    fun loadStations(tag: String, query: String = "") {
        scope.launch {
            isLoading = true
            val res = BounzeOnlineService.fetchLiveRadioStations(tag = tag, query = query)
            stations = res
            isLoading = false
        }
    }

    LaunchedEffect(selectedGenre) {
        loadStations(selectedGenre, searchQuery)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .brutalElasticOverscroll(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 156.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            NeoBrutal3DCard(
                faceColor = tokens.palette.surface,
                extrudeColor = tokens.palette.cardHighlight
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "GLOBAL LIVE WEB RADIO",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = tokens.palette.ink
                            )
                            Text(
                                text = "Streams straight through BOUNZE!'s 10-band EQ & DSP engine",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                color = tokens.palette.inkMuted
                            )
                        }
                        OrngPillBadge(text = "LIVE", useMono = true, bgColor = Color(0xFFFF6B57), contentColor = Color.White)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search global radio stations...", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("radio_search_input")
                        )
                        BrutalMechanicalButton(
                            onClick = { loadStations(selectedGenre, searchQuery) },
                            containerColor = tokens.palette.accent,
                            shadowOffset = 3.dp,
                            cornerRadius = 12.dp,
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("radio_find_btn"),
                            contentPadding = PaddingValues(horizontal = 14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Find stations",
                                    tint = tokens.palette.onAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "FIND",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                    color = tokens.palette.onAccent,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        genres.forEach { g ->
                            NeoBrutalOptionPill(
                                label = g.uppercase(),
                                selected = selectedGenre == g && searchQuery.isBlank(),
                                onClick = {
                                    searchQuery = ""
                                    selectedGenre = g
                                }
                            )
                        }
                    }
                }
            }
        }

        item {
            OrngCard(windowTitle = "CUSTOM STREAM URL") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = customStreamUrl,
                        onValueChange = { customStreamUrl = it },
                        placeholder = { Text("https://... (.mp3 / .aac / .m3u8)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    NeoBrutalOptionPill(
                        label = "TUNE",
                        selected = true,
                        onClick = {
                            val url = customStreamUrl.trim()
                            if (url.startsWith("http://") || url.startsWith("https://")) {
                                onPlayRadioStream("Custom Web Stream", url, "Live Stream")
                            } else {
                                onShowToast("Enter a valid http:// or https:// audio stream URL")
                            }
                        }
                    )
                }
            }
        }

        if (isLoading) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = tokens.palette.accent)
                }
            }
        } else if (stations.isEmpty()) {
            item {
                OrngCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "No stations returned right now",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                            color = tokens.palette.ink
                        )
                        Text(
                            "Check internet connectivity or paste any direct .mp3 / .aac stream URL above.",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.palette.inkMuted
                        )
                    }
                }
            }
        } else {
            items(stations, key = { it.id }) { station ->
                val isActive = currentStreamTitle == station.name
                OrngCard(
                    containerColor = if (isActive) tokens.palette.cardHighlight else tokens.palette.surface,
                    onClick = {
                        onPlayRadioStream(station.name, station.streamUrl, station.genre.ifBlank { selectedGenre })
                    }
                ) {
                    val rowInk = if (isActive) Color(0xFF141218) else tokens.palette.ink
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isActive) tokens.palette.accent else tokens.palette.surface2)
                                .border(2.dp, tokens.palette.ink, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Tune ${station.name}",
                                tint = if (isActive) tokens.palette.onAccent else tokens.palette.ink
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = station.name,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = rowInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${station.country} · ${station.genre.uppercase()} · ${station.bitrateKbps} kbps",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                color = rowInk.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OrngPillBadge(
                            text = if (isActive) "ON AIR" else "TUNE",
                            useMono = true,
                            bgColor = if (isActive) Color(0xFFFF6B57) else tokens.palette.accent,
                            contentColor = Color.White
                        )
                    }
                }
            }
        }
    }
}
