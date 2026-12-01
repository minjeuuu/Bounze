package com.example.orng.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Widgets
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.PlaybackUiState
import com.example.orng.audio.AudioTelemetry
import com.example.orng.auth.GoogleAccountSnapshot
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
import com.example.orng.online.IcyNowPlayingInfo
import com.example.orng.online.OfflineDownloadItem
import com.example.orng.online.OnlineRadioStation
import com.example.orng.online.StreamHealthProbeResult
import com.example.orng.online.YtMusicItem
import com.example.ui.theme.BorderStyle
import com.example.ui.theme.DecorativeOverlay
import com.example.ui.theme.LocalOrngTokens
import com.example.ui.theme.OrngThemes
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

enum class ExploreDestination(val title: String) {
    YOUTUBE_MUSIC("Native Stream HD"),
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
    val testTag: String,
    val accent: Color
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
    account: GoogleAccountSnapshot = GoogleAccountSnapshot(),
    onOpenAccount: () -> Unit = {},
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
                            selectedColor = Color(0xFFCCFF00),
                            leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                            onClick = { activeDestination = null },
                            modifier = Modifier.testTag("explore_back_btn")
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (currentDest == ExploreDestination.YOUTUBE_MUSIC) {
                                NeoBrutalOptionPill(
                                    label = if (account.isSignedIn) "ACCOUNT" else "SIGN IN",
                                    selected = true,
                                    selectedColor = if (account.isSignedIn) Color(0xFFCCFF00) else Color(0xFF7CD4FF),
                                    leadingIcon = if (account.isSignedIn) Icons.Rounded.CloudDone else Icons.Rounded.AccountCircle,
                                    onClick = onOpenAccount,
                                    modifier = Modifier.testTag("yt_topbar_signin_btn")
                                )
                            }
                            OrngPillBadge(
                                text = currentDest.title.uppercase(),
                                bgColor = Color(0xFF111111),
                                contentColor = Color(0xFFCCFF00),
                                useMono = true
                            )
                        }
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
                        currentStreamUrl = playback.currentTrack?.uriString.orEmpty(),
                        isPlaying = playback.isPlaying,
                        telemetry = telemetry,
                        onTogglePlay = onTogglePlay,
                        onPlayRadioStream = onPlayRadioStream,
                        onShowToast = onShowToast
                    )

                    ExploreDestination.YOUTUBE_MUSIC -> Column(modifier = Modifier.fillMaxSize()) {
                        ExploreYouTubeAccountStrip(
                            account = account,
                            onOpenAccount = onOpenAccount
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            YouTubeMusicHubScreen(
                                offlineDownloads = offlineDownloads,
                                activeDownloads = activeDownloadTasks,
                                onPlayAudio = onPlayYouTubeAudio,
                                onWatchVideo = onWatchYouTubeVideo,
                                onDownloadMedia = onDownloadYouTubeMedia,
                                onPlayOfflineDownload = onPlayOfflineDownload,
                                onDeleteOfflineDownload = onDeleteOfflineDownload,
                                onShowToast = onShowToast
                            )
                        }
                    }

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
                StudioTile(ExploreDestination.YOUTUBE_MUSIC, "Native Stream HD", "Zero WebView · Fullscreen + PiP", "EXO HD", Icons.Rounded.OndemandVideo, "tile_ytmusic", Color(0xFF7CD4FF)),
                StudioTile(ExploreDestination.RADIO, "Live Web Radio", "30+ Global FM + Live ICY Airing", "LIVE FM", Icons.Rounded.Radio, "tile_radio", Color(0xFFFF9F68)),
                StudioTile(ExploreDestination.ANALYTICS, "Listening Stats", "Monthly trends & top rotation", "CHARTS", Icons.Rounded.AutoGraph, "tile_analytics", Color(0xFFFF9DE2)),
                StudioTile(ExploreDestination.THEMES, "Themes & Grid", paletteName, "${OrngThemes.allBuiltIn.size} FREE", Icons.Rounded.Palette, "tile_themes", Color(0xFFCCFF00)),
                StudioTile(ExploreDestination.WIDGETS, "Home Widgets", "Album Art, iPod, Vinyl & Bento", "11 DECKS", Icons.Rounded.Widgets, "tile_widgets", Color(0xFFC7B8FF)),
                StudioTile(ExploreDestination.ARCADE, "Music Arcade", "Block Blast, Tetris & Rhythm", "12 GAMES", Icons.Rounded.SportsEsports, "tile_arcade", Color(0xFFFFD84D)),
                StudioTile(ExploreDestination.SETTINGS, "System Settings", "Audio, Lists, BT & Backups", "14 ENGINES", Icons.Rounded.Settings, "tile_settings", Color(0xFF8CFF9B))
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .brutalElasticOverscroll(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = statusBarTop + 10.dp, bottom = 160.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. STUDIO HUB HEADER WITH STARBURST STICKER & STAMP
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NeoBrutalCartoonSticker(
                                kind = BrutalStickerKind.STARBURST,
                                size = 36.dp,
                                primaryColor = Color(0xFFCCFF00),
                                rotationDeg = -8f
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        "STUDIO HUB",
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontFamily = tokens.displayFont,
                                            fontWeight = FontWeight.Black,
                                            letterSpacing = 0.8.sp
                                        ),
                                        color = tokens.palette.ink
                                    )
                                    NeoBrutalCornerStamp(
                                        text = "HUB!",
                                        bgColor = Color(0xFFFF9DE2),
                                        rotationDeg = -5f
                                    )
                                }
                                Text(
                                    "${tracks.size} local · ${offlineDownloads.size} offline · ${OrngThemes.allBuiltIn.size} themes",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                    color = tokens.palette.inkMuted
                                )
                            }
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

                // 1B. EXPLORE ACCOUNT / SIGN-IN CARD
                item {
                    ExploreAccountSignInCard(
                        account = account,
                        onClick = onOpenAccount
                    )
                }

                // 2. NATIVE STREAM ENGINE QUICK LAUNCHER CARD (WITH BEAT-REACTIVE BOOMBOX)
                item {
                    NativeStreamHubConsoleCard(
                        offlineCount = offlineDownloads.size,
                        activeDownloadCount = activeDownloadTasks.size,
                        activeTrackTitle = playback.currentTrack?.title,
                        isPlaying = playback.isPlaying,
                        beatPulse = telemetry.beatPulse,
                        onOpenNativeStream = { activeDestination = ExploreDestination.YOUTUBE_MUSIC },
                        onOpenLiveRadio = { activeDestination = ExploreDestination.RADIO },
                        onOpenEqualizer = onOpenEqualizer
                    )
                }

                // 3. CREATIVE EXPORT LAB BANNER WITH RETRO TV STICKER
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = 4.dp, y = 4.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF111111))
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFFCCFF00))
                                .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                                .bouncyClick { onOpenCreativeStudio("RECEIPT") }
                                .padding(14.dp)
                                .testTag("menu_creative_studio_banner"),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NeoBrutalCartoonSticker(
                                kind = BrutalStickerKind.RETRO_TV,
                                size = 38.dp,
                                primaryColor = Color(0xFFFF9DE2),
                                secondaryColor = Color(0xFF7CD4FF),
                                rotationDeg = -6f
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CREATIVE EXPORT LAB (8 STUDIOS)",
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
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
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

                // 4. SYSTEM ENGINE TICKER
                item {
                    NeoBrutalTickerBar(
                        items = listOf(
                            "NATIVE EXOPLAYER",
                            "ENGINE: ${settings.audioOutputPlugin}",
                            "QUEUE: ${playback.queue.size} TRACKS",
                            "${settings.bitDepth}-BIT DSP",
                            "THEME: $paletteName"
                        )
                    )
                }

                // 5. QUICK CONTROL PILLS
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
                            NeoBrutalOptionPill(
                                label = if (account.isSignedIn) "Account & Sync" else "Sign In",
                                selected = !account.isSignedIn,
                                selectedColor = Color(0xFF7CD4FF),
                                onClick = onOpenAccount
                            )
                            NeoBrutalOptionPill(label = "Native Stream", selected = false, onClick = { activeDestination = ExploreDestination.YOUTUBE_MUSIC })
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

                // 5B. ANIMATED GEOMETRIC WAVE ROW + CHECKER ZINE DIVIDER
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ALL STUDIOS",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.sp
                                ),
                                color = tokens.palette.ink
                            )
                            NeoBrutalGeometricWaveRow()
                        }
                        NeoBrutalDividerStrip(
                            style = BrutalDividerStyle.CHECKER,
                            accentColor = Color(0xFFCCFF00),
                            height = 8.dp
                        )
                    }
                }

                // 6. 2-COLUMN STUDIO TILE GRID
                val rows = tiles.chunked(2)
                items(rows.size) { rowIdx ->
                    val pair = rows[rowIdx]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { tile ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 4.dp, bottom = 4.dp)
                                    .bouncyClick {
                                        if (tile.dest == ExploreDestination.SETTINGS) onOpenSettings()
                                        else activeDestination = tile.dest
                                    }
                                    .testTag(tile.testTag)
                            ) {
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
                                        .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(16.dp))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(tile.accent)
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color(0xFF111111)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(tile.icon, contentDescription = null, tint = tile.accent, modifier = Modifier.size(18.dp))
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color(0xFF111111))
                                                .padding(horizontal = 7.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = tile.badge,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 8.5.sp
                                                ),
                                                color = Color.White,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                    Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(tokens.palette.ink))
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(11.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = tile.title,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = tokens.displayFont,
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = tokens.palette.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = tile.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.palette.inkMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }

                // 7. CREATOR SIGNATURE BLOCK — MADE BY MATTHEW CORPUZ
                item {
                    Spacer(Modifier.height(4.dp))
                    BounzeCreatorSignatureCard()
                    Spacer(Modifier.height(8.dp))
                    MatthewCorpuzCreatorStamp()
                }
            }
        }
    }
}

@Composable
private fun ExploreAccountSignInCard(
    account: GoogleAccountSnapshot,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = 4.dp, bottom = 4.dp)
            .bouncyClick(onClick)
            .testTag("explore_account_signin_card")
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 4.dp, y = 4.dp)
                .clip(shape)
                .background(tokens.palette.ink)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(if (account.isSignedIn) Color(0xFFCCFF00) else Color(0xFF141620))
                .border(2.4.dp, tokens.palette.ink, shape)
                .padding(13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (account.isSignedIn) Color(0xFF111111) else Color(0xFF7CD4FF))
                    .border(2.dp, Color(0xFF111111), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (!account.photoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = account.photoUrl,
                        contentDescription = account.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = if (account.isSignedIn) Icons.Rounded.CloudDone else Icons.Rounded.AccountCircle,
                        contentDescription = null,
                        tint = if (account.isSignedIn) Color(0xFFCCFF00) else Color(0xFF111111),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (account.isSignedIn) account.displayName.ifBlank { "Bounze Listener" } else "SIGN IN TO BOUNZE!",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = if (account.isSignedIn) Color(0xFF111111) else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (account.isSignedIn) {
                        account.email.ifBlank { "CLOUD SYNC ACTIVE" }
                    } else {
                        "Sync YouTube streams, playlists & vault"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                    color = if (account.isSignedIn) Color(0xFF282433) else Color(0xFFCBD5E1),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (account.isSignedIn) Color(0xFF111111) else Color(0xFFCCFF00))
                    .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                    .padding(horizontal = 11.dp, vertical = 7.dp)
            ) {
                Text(
                    text = if (account.isSignedIn) "ACCOUNT" else "SIGN IN",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp
                    ),
                    color = if (account.isSignedIn) Color(0xFFCCFF00) else Color(0xFF111111),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun ExploreYouTubeAccountStrip(
    account: GoogleAccountSnapshot,
    onOpenAccount: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (account.isSignedIn) Color(0xFF13151E) else Color(0xFF7CD4FF))
            .clickable(onClick = onOpenAccount)
            .padding(horizontal = 14.dp, vertical = 9.dp)
            .testTag("yt_hub_account_strip"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (account.isSignedIn) Icons.Rounded.CloudDone else Icons.Rounded.AccountCircle,
                contentDescription = null,
                tint = if (account.isSignedIn) Color(0xFFCCFF00) else Color(0xFF111111),
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = if (account.isSignedIn) {
                    "SIGNED IN AS ${account.displayName.uppercase()}"
                } else {
                    "SIGN IN TO SYNC YOUTUBE & STREAM HISTORY"
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 9.5.sp
                ),
                color = if (account.isSignedIn) Color.White else Color(0xFF111111),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(7.dp))
                .background(if (account.isSignedIn) Color(0xFFCCFF00) else Color(0xFF111111))
                .padding(horizontal = 9.dp, vertical = 4.dp)
        ) {
            Text(
                text = if (account.isSignedIn) "PROFILE" else "SIGN IN",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 9.sp
                ),
                color = if (account.isSignedIn) Color(0xFF111111) else Color(0xFFCCFF00),
                maxLines = 1,
                softWrap = false
            )
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(2.dp)
            .background(Color(0xFF111111))
    )
}

@Composable
private fun NativeStreamHubConsoleCard(
    offlineCount: Int,
    activeDownloadCount: Int,
    activeTrackTitle: String?,
    isPlaying: Boolean,
    beatPulse: Float = 0f,
    onOpenNativeStream: () -> Unit,
    onOpenLiveRadio: () -> Unit,
    onOpenEqualizer: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val pulse = rememberInfiniteTransition(label = "hubStreamPulse")
    val dotAlpha by pulse.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(780, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "hubDotAlpha"
    )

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
                .background(Color(0xFF13151E))
                .border(2.6.dp, tokens.palette.ink, RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .alpha(if (isPlaying) dotAlpha else 0.7f)
                                .clip(CircleShape)
                                .background(if (isPlaying) Color(0xFFCCFF00) else Color(0xFF7CD4FF))
                        )
                        Text(
                            text = "BOUNZE NATIVE STREAM ENGINE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp
                            ),
                            color = Color(0xFFCCFF00)
                        )
                    }

                    Text(
                        text = if (!activeTrackTitle.isNullOrBlank()) {
                            "ACTIVE: $activeTrackTitle"
                        } else {
                            "Zero WebView · Hardware ExoPlayer HD & Live Radio"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (offlineCount > 0 || activeDownloadCount > 0) {
                        OrngPillBadge(
                            text = if (activeDownloadCount > 0) "DL $activeDownloadCount" else "$offlineCount VAULT",
                            bgColor = Color(0xFFFF9DE2),
                            contentColor = Color(0xFF111111),
                            useMono = true
                        )
                    }
                    NeoBrutalBouncingBoombox(
                        isPlaying = isPlaying,
                        beatPulse = beatPulse,
                        size = 52.dp,
                        bodyColor = Color(0xFF7CD4FF),
                        speakerColor = Color(0xFFCCFF00)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BrutalMechanicalButton(
                    onClick = onOpenNativeStream,
                    containerColor = Color(0xFF7CD4FF),
                    shadowOffset = 3.dp,
                    cornerRadius = 11.dp,
                    modifier = Modifier.weight(1.2f),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.OndemandVideo, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                        Text(
                            "STREAM HD",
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

                BrutalMechanicalButton(
                    onClick = onOpenLiveRadio,
                    containerColor = Color(0xFFFF9F68),
                    shadowOffset = 3.dp,
                    cornerRadius = 11.dp,
                    modifier = Modifier.weight(1.1f),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.Radio, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                        Text(
                            "LIVE FM",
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

                BrutalMechanicalButton(
                    onClick = onOpenEqualizer,
                    containerColor = Color(0xFFCCFF00),
                    shadowOffset = 3.dp,
                    cornerRadius = 11.dp,
                    modifier = Modifier.weight(0.85f),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                        Text(
                            "DSP",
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
}

@Composable
private fun MatthewCorpuzCreatorStamp() {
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
                .background(Color(0xFF111111))
                .border(2.4.dp, Color(0xFFCCFF00), RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color(0xFFCCFF00)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = "Creator Signature",
                        tint = Color(0xFF111111),
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "MADE BY MATTHEW CORPUZ",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        ),
                        color = Color(0xFFCCFF00),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "BOUNZE! NATIVE AUDIO & STREAM STUDIO",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp
                        ),
                        color = Color(0xFFCBD5E1),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            OrngPillBadge(
                text = "ORIGINAL",
                bgColor = Color(0xFFFFD84D),
                contentColor = Color(0xFF111111),
                useMono = true
            )
        }
    }
}

// =========================================================================
// REDESIGNED NEO-BRUTALIST ANALOG FM / LIVE WEB RADIO TUNER
// WITH LIVE ICY NOW-AIRING METADATA + REAL-TIME LATENCY PROBER
// =========================================================================

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun LiveWebRadioScreen(
    currentStreamTitle: String,
    currentStreamUrl: String,
    isPlaying: Boolean,
    telemetry: AudioTelemetry,
    onTogglePlay: () -> Unit,
    onPlayRadioStream: (title: String, streamUrl: String, genre: String) -> Unit,
    onShowToast: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val scope = rememberCoroutineScope()
    val genrePacks = remember { BounzeOnlineService.radioGenrePacks }

    var selectedGenre by remember { mutableStateOf("lofi") }
    var searchQuery by remember { mutableStateOf("") }
    var customStreamUrl by remember { mutableStateOf("") }
    var stations by remember { mutableStateOf<List<OnlineRadioStation>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    var liveIcyInfo by remember(currentStreamUrl) { mutableStateOf<IcyNowPlayingInfo?>(null) }
    var streamHealth by remember(currentStreamUrl) { mutableStateOf<StreamHealthProbeResult?>(null) }

    val inf = rememberInfiniteTransition(label = "radio_tuner_anim")
    val eqPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "radio_eq_phase"
    )
    val dialDrift by inf.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.78f,
        animationSpec = infiniteRepeatable(tween(4200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "radio_dial_drift"
    )
    val wavePhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing)),
        label = "radio_wave_phase"
    )

    fun loadStations(tag: String, query: String = "") {
        scope.launch {
            isLoading = true
            stations = BounzeOnlineService.fetchLiveRadioStations(tag = tag, query = query)
            isLoading = false
        }
    }

    LaunchedEffect(selectedGenre) {
        loadStations(selectedGenre, searchQuery)
    }

    LaunchedEffect(currentStreamUrl, isPlaying) {
        val isHttpStream = currentStreamUrl.startsWith("http://") || currentStreamUrl.startsWith("https://")
        if (!isHttpStream) {
            liveIcyInfo = null
            streamHealth = null
            return@LaunchedEffect
        }
        streamHealth = BounzeOnlineService.probeStreamHealth(currentStreamUrl)
        while (isActive) {
            val icy = BounzeOnlineService.fetchIcyNowPlaying(currentStreamUrl)
            if (icy != null) liveIcyInfo = icy
            delay(15_000L)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .brutalElasticOverscroll(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 156.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            val isStreamActive = currentStreamUrl.startsWith("http://") || currentStreamUrl.startsWith("https://")
            Box(modifier = Modifier.fillMaxWidth().padding(end = 5.dp, bottom = 5.dp)) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 5.dp, y = 5.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF111111))
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF14151C))
                        .border(2.8.dp, Color(0xFF111111), RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            NeoBrutalCartoonSticker(
                                kind = BrutalStickerKind.BOOMBOX,
                                size = 28.dp,
                                primaryColor = Color(0xFFFF9F68),
                                secondaryColor = Color(0xFFCCFF00),
                                rotationDeg = -4f
                            )
                            Text(
                                text = "FM TUNER // NATIVE OKHTTP",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.8.sp
                                ),
                                color = Color(0xFFCCFF00)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            streamHealth?.takeIf { it.isReachable }?.let { health ->
                                OrngPillBadge(
                                    text = "${health.latencyMs}MS${if (health.icyBitrateKbps > 0) " · ${health.icyBitrateKbps}K" else ""}",
                                    bgColor = Color(0xFF7CD4FF),
                                    contentColor = Color(0xFF111111),
                                    useMono = true
                                )
                            }
                            OrngPillBadge(
                                text = if (isPlaying && isStreamActive) "ON AIR" else "STANDBY",
                                bgColor = if (isPlaying && isStreamActive) Color(0xFFFF4D6D) else Color(0xFF282B36),
                                contentColor = Color.White,
                                useMono = true
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (isStreamActive && currentStreamTitle.isNotBlank()) currentStreamTitle else "PICK A LIVE GLOBAL STATION",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = liveIcyInfo?.let { "NOW AIRING: ${it.artist} — ${it.title}" }
                                    ?: if (isStreamActive) "CONNECTED · 10-BAND DSP AUDIO ACTIVE"
                                    else "30+ curated stations + Radio Browser live index",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color(0xFFCCFF00),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .basicMarquee(
                                        iterations = Int.MAX_VALUE,
                                        initialDelayMillis = 900,
                                        repeatDelayMillis = 1200,
                                        spacing = MarqueeSpacing(28.dp),
                                        velocity = 34.dp
                                    )
                            )
                        }

                        if (isStreamActive) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFCCFF00))
                                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                    .bouncyClick { onTogglePlay() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "Play or Pause Live Radio",
                                    tint = Color(0xFF111111),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0A0B0F))
                            .border(2.dp, Color(0xFFCCFF00), RoundedCornerShape(10.dp))
                    ) {
                        val ticks = 32
                        for (i in 1 until ticks) {
                            val x = (i.toFloat() / ticks) * size.width
                            val major = i % 4 == 0
                            val h = if (major) size.height * 0.46f else size.height * 0.22f
                            drawLine(
                                color = if (major) Color(0xFFFFFBF0) else Color(0x55FFFBF0),
                                start = Offset(x, size.height - h - 5f),
                                end = Offset(x, size.height - 5f),
                                strokeWidth = if (major) 2.6f else 1.5f,
                                cap = StrokeCap.Round
                            )
                        }

                        if (isPlaying && isStreamActive) {
                            val bars = 24
                            val step = size.width / bars
                            for (b in 0 until bars) {
                                val energy = ((sin(wavePhase + b * 0.55f) + 1f) * 0.5f) * (0.25f + telemetry.rms * 0.65f)
                                val bh = (size.height * 0.42f * energy).coerceAtLeast(3f)
                                drawRoundRect(
                                    color = Color(0x44CCFF00),
                                    topLeft = Offset(b * step + 2f, 4f),
                                    size = Size((step - 4f).coerceAtLeast(2f), bh),
                                    cornerRadius = CornerRadius(2f, 2f)
                                )
                            }
                        }

                        val needleFrac = if (isPlaying && isStreamActive) {
                            (0.5f + (telemetry.rightVu - telemetry.leftVu) * 0.35f).coerceIn(0.12f, 0.88f)
                        } else {
                            dialDrift
                        }
                        val nx = needleFrac * size.width
                        drawLine(Color(0x55FF4D6D), Offset(nx, 4f), Offset(nx, size.height - 4f), strokeWidth = 12f)
                        drawLine(Color(0xFFFF4D6D), Offset(nx, 4f), Offset(nx, size.height - 4f), strokeWidth = 4f, cap = StrokeCap.Round)
                        drawCircle(Color(0xFFCCFF00), radius = 5.dp.toPx(), center = Offset(nx, 10.dp.toPx()))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFFFFBF0))
                                .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search global stations...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF666670),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = Color(0xFF111111),
                                        fontWeight = FontWeight.Black
                                    ),
                                    cursorBrush = SolidColor(Color(0xFF111111)),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(onSearch = { loadStations(selectedGenre, searchQuery) }),
                                    modifier = Modifier.fillMaxWidth().testTag("radio_search_input")
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Clear",
                                    tint = Color(0xFF111111),
                                    modifier = Modifier.size(16.dp).clickable { searchQuery = "" }
                                )
                            }
                        }

                        BrutalMechanicalButton(
                            onClick = { loadStations(selectedGenre, searchQuery) },
                            containerColor = Color(0xFFCCFF00),
                            shadowOffset = 3.dp,
                            cornerRadius = 12.dp,
                            modifier = Modifier.height(46.dp).testTag("radio_find_btn"),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Text(
                                text = "FIND",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color(0xFF111111),
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        BrutalMechanicalButton(
                            onClick = {
                                val pick = stations.randomOrNull()
                                if (pick != null) {
                                    onPlayRadioStream(pick.name, pick.streamUrl, pick.genre.ifBlank { selectedGenre })
                                } else {
                                    loadStations(selectedGenre, "")
                                }
                            },
                            containerColor = Color(0xFFFF9DE2),
                            shadowOffset = 3.dp,
                            cornerRadius = 12.dp,
                            modifier = Modifier.size(46.dp).testTag("radio_random_btn"),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = "Random Station", tint = Color(0xFF111111), modifier = Modifier.size(20.dp))
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        genrePacks.forEach { pack ->
                            val active = selectedGenre == pack.tag && searchQuery.isBlank()
                            val packCol = Color(pack.accentHex)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (active) packCol else Color(0xFF232531))
                                    .border(
                                        width = if (active) 2.2.dp else 1.4.dp,
                                        color = if (active) Color(0xFF111111) else Color(0xFF3E4255),
                                        shape = RoundedCornerShape(9.dp)
                                    )
                                    .bouncyClick {
                                        searchQuery = ""
                                        selectedGenre = pack.tag
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = pack.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 9.sp
                                    ),
                                    color = if (active) Color(0xFF111111) else Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            NeoBrutalDividerStrip(
                style = BrutalDividerStyle.HAZARD,
                accentColor = Color(0xFFFFD84D),
                height = 9.dp
            )
        }

        item {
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
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tokens.palette.surface2)
                            .border(1.8.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        if (customStreamUrl.isEmpty()) {
                            Text(
                                text = "Paste .mp3 / .aac / .m3u8 / .mpd stream URL...",
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.palette.inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = customStreamUrl,
                            onValueChange = { customStreamUrl = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.copy(
                                color = tokens.palette.ink,
                                fontWeight = FontWeight.Bold
                            ),
                            cursorBrush = SolidColor(tokens.palette.accent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    BrutalMechanicalButton(
                        onClick = {
                            val url = customStreamUrl.trim()
                            if (url.startsWith("http://") || url.startsWith("https://")) {
                                onPlayRadioStream("Custom Native Stream", url, "Live Stream")
                            } else {
                                onShowToast("Enter a valid http:// or https:// audio stream URL")
                            }
                        },
                        containerColor = Color(0xFFFFD84D),
                        shadowOffset = 2.dp,
                        cornerRadius = 10.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "TUNE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = Color(0xFF111111),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        if (isLoading) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = tokens.palette.accent, strokeWidth = 3.dp)
                }
            }
        } else if (stations.isEmpty()) {
            item {
                OrngCard(containerColor = tokens.palette.surface) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        NeoBrutalWinkingMascot(size = 58.dp, isWinking = true, beatPulse = 0.2f)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "NO STATIONS FOUND",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = tokens.palette.ink
                            )
                            Text(
                                text = "Try another genre preset or paste a direct stream URL above.",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.palette.inkMuted
                            )
                            BrutalMechanicalButton(
                                onClick = { loadStations(selectedGenre, searchQuery) },
                                containerColor = Color(0xFFCCFF00),
                                shadowOffset = 2.dp,
                                cornerRadius = 8.dp,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(14.dp))
                                    Text(
                                        "RETRY",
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
            items(stations, key = { it.id }) { station ->
                val isActive = currentStreamUrl == station.streamUrl || currentStreamTitle == station.name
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
                            .background(if (isActive) Color(0xFFCCFF00) else tokens.palette.surface)
                            .border(if (isActive) 2.6.dp else 2.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
                            .bouncyClick {
                                onPlayRadioStream(station.name, station.streamUrl, station.genre.ifBlank { selectedGenre })
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isActive) Color(0xFF111111) else tokens.palette.surface2)
                                .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isActive && isPlaying) {
                                Canvas(modifier = Modifier.size(22.dp)) {
                                    val barW = size.width / 5f
                                    for (b in 0 until 4) {
                                        val hFrac = (0.3f + 0.7f * abs(sin(eqPhase * PI + b * 0.9))).toFloat()
                                        val h = size.height * hFrac
                                        drawRoundRect(
                                            color = Color(0xFFCCFF00),
                                            topLeft = Offset(b * (barW * 1.25f), size.height - h),
                                            size = Size(barW, h),
                                            cornerRadius = CornerRadius(2f, 2f)
                                        )
                                    }
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Tune ${station.name}",
                                    tint = if (isActive) Color(0xFFCCFF00) else tokens.palette.ink
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = station.name,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = if (isActive) Color(0xFF111111) else tokens.palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${station.country} · ${station.genre.uppercase()} · ${station.bitrateKbps} KBPS",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                color = if (isActive) Color(0xFF282433) else tokens.palette.inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isActive) Color(0xFFFF4D6D) else Color(0xFF111111))
                                .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = if (isActive) "ON AIR" else "TUNE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.5.sp
                                ),
                                color = if (isActive) Color.White else Color(0xFFCCFF00),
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
