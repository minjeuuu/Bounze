package com.example.orng.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import coil.compose.AsyncImage
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.companion.CompanionUiSnapshot
import com.example.orng.data.AudioImporter
import com.example.orng.data.ImportProgress
import com.example.orng.data.ListeningEventEntity
import com.example.orng.data.LyricsEntity
import com.example.orng.data.PlaylistEntity
import com.example.orng.data.PlaylistTrackCrossRef
import com.example.orng.data.ShelfDecorEntity
import com.example.orng.data.ShelfEntity
import com.example.orng.data.ShelfItemEntity
import com.example.orng.data.ShelfStyle
import com.example.orng.data.TrackEntity
import com.example.orng.data.TrackSanitizer
import com.example.orng.online.YouTubeMusicService
import com.example.orng.online.YtMusicItem
import com.example.ui.theme.AlbumArtPastelExtractor
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

enum class LibraryFilterTab(val label: String) {
    ALL_SONGS("All Songs"),
    FOLDERS("Folders"),
    FOLDERS_HIERARCHY("Folders Hierarchy"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    ALBUM_ARTISTS("Album Artists"),
    ALBUMS_BY_ARTIST("Albums by Artist"),
    GENRES("Genres"),
    YEARS("Years"),
    COMPOSERS("Composers"),
    PLAYLISTS("Playlists"),
    RECENT_PLAYED("Recently Played"),
    RECENT_ADDED("Recently Added"),
    TOP_RATED("Top Rated"),
    MOST_PLAYED("Most Played"),
    LOW_RATED("Low Rated"),
    BOOKMARKS("Bookmarks"),
    SHELVES("Shelves"),
    FAVORITES("Favorites")
}

/**
 * Independent Per-Screen Pinch-to-Zoom Contexts:
 * Pinching inside Tracks only changes that track screen's layout - never flattening Albums,
 * Artists, Folders, Genres/Years, Categories, or Collector Shelves.
 */
enum class LibraryZoomContext(
    val id: String,
    val label: String,
    val defaultMode: String,
    val supportedModes: List<String>
) {
    CATEGORIES("categories", "CATEGORIES", "LIST", listOf("LIST", "COMPACT", "GRID_2", "GRID_3", "GRID_4")),
    ALBUMS("albums", "ALBUMS", "GRID_2", listOf("LIST", "COMPACT", "GRID_2", "GRID_3", "GRID_4")),
    ARTISTS("artists", "ARTISTS", "GRID_2", listOf("LIST", "COMPACT", "GRID_2", "GRID_3", "GRID_4")),
    FOLDERS("folders", "FOLDERS", "LIST", listOf("LIST", "COMPACT", "GRID_2", "GRID_3", "GRID_4")),
    GENRES_YEARS("genres_years", "GENRES / YEARS", "GRID_2", listOf("LIST", "COMPACT", "GRID_2", "GRID_3", "GRID_4")),
    TRACKS_ALL("tracks_all", "ALL TRACKS", "LIST", listOf("LIST", "COMPACT", "GRID_2", "GRID_3")),
    TRACKS_ALBUM("tracks_album", "ALBUM TRACKS", "LIST", listOf("LIST", "COMPACT", "GRID_2", "GRID_3")),
    TRACKS_ARTIST("tracks_artist", "ARTIST TRACKS", "LIST", listOf("LIST", "COMPACT", "GRID_2", "GRID_3")),
    TRACKS_FOLDER("tracks_folder", "FOLDER TRACKS", "LIST", listOf("LIST", "COMPACT", "GRID_2", "GRID_3")),
    SHELVES("shelves", "SHELVES", "GRID_3", listOf("GRID_2", "GRID_3", "GRID_4"))
}

private data class PowerampCatMeta(
    val tab: LibraryFilterTab,
    val icon: ImageVector,
    val badgeColor: Color
)

private val powerampCategoryMeta = listOf(
    PowerampCatMeta(LibraryFilterTab.ALL_SONGS, Icons.Rounded.MusicNote, Color(0xFFFF6BA9)),
    PowerampCatMeta(LibraryFilterTab.FOLDERS, Icons.Rounded.Folder, Color(0xFF4BE3B0)),
    PowerampCatMeta(LibraryFilterTab.FOLDERS_HIERARCHY, Icons.Rounded.AccountTree, Color(0xFF4CC9F0)),
    PowerampCatMeta(LibraryFilterTab.ALBUMS, Icons.Rounded.Album, Color(0xFFFFD84D)),
    PowerampCatMeta(LibraryFilterTab.ARTISTS, Icons.Rounded.Person, Color(0xFFC29BFF)),
    PowerampCatMeta(LibraryFilterTab.ALBUM_ARTISTS, Icons.Rounded.Groups, Color(0xFFFFB5E8)),
    PowerampCatMeta(LibraryFilterTab.ALBUMS_BY_ARTIST, Icons.Rounded.LibraryMusic, Color(0xFF9BF6FF)),
    PowerampCatMeta(LibraryFilterTab.GENRES, Icons.Rounded.Category, Color(0xFFFF9F68)),
    PowerampCatMeta(LibraryFilterTab.YEARS, Icons.Rounded.CalendarToday, Color(0xFF8BE28B)),
    PowerampCatMeta(LibraryFilterTab.COMPOSERS, Icons.Rounded.EditNote, Color(0xFFFFE548)),
    PowerampCatMeta(LibraryFilterTab.PLAYLISTS, Icons.Rounded.QueueMusic, Color(0xFFFF7D7D)),
    PowerampCatMeta(LibraryFilterTab.RECENT_PLAYED, Icons.Rounded.History, Color(0xFF75B8FF)),
    PowerampCatMeta(LibraryFilterTab.RECENT_ADDED, Icons.Rounded.NewReleases, Color(0xFFBAE83A)),
    PowerampCatMeta(LibraryFilterTab.TOP_RATED, Icons.Rounded.Star, Color(0xFFFFD166)),
    PowerampCatMeta(LibraryFilterTab.MOST_PLAYED, Icons.Rounded.TrendingUp, Color(0xFF64DFDF)),
    PowerampCatMeta(LibraryFilterTab.LOW_RATED, Icons.Rounded.ThumbDown, Color(0xFFE0A3FF)),
    PowerampCatMeta(LibraryFilterTab.BOOKMARKS, Icons.Rounded.Bookmark, Color(0xFFA0E7E5)),
    PowerampCatMeta(LibraryFilterTab.SHELVES, Icons.Rounded.ViewCarousel, Color(0xFFF6A5C0)),
    PowerampCatMeta(LibraryFilterTab.FAVORITES, Icons.Rounded.Favorite, Color(0xFFFF4D8D))
)

private fun viewModeLabel(mode: String, isShelfContext: Boolean = false): String {
    if (isShelfContext) {
        return when (mode) {
            "GRID_2" -> "2 SLEEVES"
            "GRID_4" -> "4 SLEEVES"
            else -> "3 SLEEVES"
        }
    }
    return when (mode) {
        "COMPACT" -> "COMPACT"
        "GRID_2" -> "GRID 2"
        "GRID_3" -> "GRID 3"
        "GRID_4" -> "DENSE GRID"
        else -> "LIST"
    }
}

private fun resolveGridColumns(viewMode: String, isTablet: Boolean, isLargeTablet: Boolean): Int = when (viewMode) {
    "GRID_4" -> if (isLargeTablet) 6 else if (isTablet) 5 else 4
    "GRID_3" -> if (isLargeTablet) 5 else if (isTablet) 4 else 3
    "GRID_2" -> if (isLargeTablet) 4 else if (isTablet) 3 else 2
    else -> 1
}

private fun resolveShelfSleevesPerRow(shelfMode: String, isTablet: Boolean, isLargeTablet: Boolean): Int {
    val base = when (shelfMode) {
        "GRID_2" -> 2
        "GRID_4" -> 4
        else -> 3
    }
    return when {
        isLargeTablet -> base + 2
        isTablet -> base + 1
        else -> base
    }
}

private fun resolveZoomContext(
    rootShowcaseMode: String,
    activeCategory: LibraryFilterTab?,
    selectedGroupKey: String?,
    selectedArtistAlbumKey: String?
): LibraryZoomContext {
    if (activeCategory == null) {
        return if (rootShowcaseMode == "SHELVES") LibraryZoomContext.SHELVES else LibraryZoomContext.CATEGORIES
    }
    if (activeCategory == LibraryFilterTab.SHELVES) return LibraryZoomContext.SHELVES
    if (selectedArtistAlbumKey != null) return LibraryZoomContext.TRACKS_ALBUM
    return when (activeCategory) {
        LibraryFilterTab.ALBUMS ->
            if (selectedGroupKey == null) LibraryZoomContext.ALBUMS else LibraryZoomContext.TRACKS_ALBUM
        LibraryFilterTab.ARTISTS,
        LibraryFilterTab.ALBUM_ARTISTS,
        LibraryFilterTab.ALBUMS_BY_ARTIST,
        LibraryFilterTab.COMPOSERS ->
            if (selectedGroupKey == null) LibraryZoomContext.ARTISTS else LibraryZoomContext.TRACKS_ARTIST
        LibraryFilterTab.FOLDERS,
        LibraryFilterTab.FOLDERS_HIERARCHY ->
            if (selectedGroupKey == null) LibraryZoomContext.FOLDERS else LibraryZoomContext.TRACKS_FOLDER
        LibraryFilterTab.GENRES,
        LibraryFilterTab.YEARS ->
            if (selectedGroupKey == null) LibraryZoomContext.GENRES_YEARS else LibraryZoomContext.TRACKS_ALL
        else -> LibraryZoomContext.TRACKS_ALL
    }
}

private fun Modifier.contextualPinchZoom(
    activeContext: LibraryZoomContext,
    currentMode: String,
    onChangeMode: (LibraryZoomContext, String) -> Unit
): Modifier = composed {
    val latestContext by rememberUpdatedState(activeContext)
    val latestMode by rememberUpdatedState(currentMode)
    val latestOnChange by rememberUpdatedState(onChangeMode)
    val view = LocalView.current

    pointerInput(Unit) {
        awaitEachGesture {
            var zoomAccum = 1f
            var lastStepMs = 0L
            while (true) {
                val event = awaitPointerEvent()
                val pressedCount = event.changes.count { it.pressed }
                if (pressedCount == 0) break
                if (pressedCount >= 2) {
                    val zoom = event.calculateZoom()
                    if (abs(zoom - 1f) > 0.004f) {
                        zoomAccum *= zoom
                        val now = System.currentTimeMillis()
                        val ctx = latestContext
                        val steps = ctx.supportedModes
                        val curIdx = steps.indexOf(latestMode).coerceAtLeast(0)
                        if (now - lastStepMs > 180L) {
                            if (zoomAccum < 0.86f && curIdx < steps.lastIndex) {
                                latestOnChange(ctx, steps[curIdx + 1])
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                zoomAccum = 1f
                                lastStepMs = now
                            } else if (zoomAccum > 1.16f && curIdx > 0) {
                                latestOnChange(ctx, steps[curIdx - 1])
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                zoomAccum = 1f
                                lastStepMs = now
                            }
                        }
                        event.changes.forEach { it.consume() }
                    }
                }
            }
        }
    }
}

private fun sortAlbumTracks(tracks: List<TrackEntity>): List<TrackEntity> {
    val leadingDigitsRegex = Regex("^\\s*(?:\\d{1,2}[-.])?(\\d{1,3})[\\s._\\-)]")
    fun resolveTrackOrder(t: TrackEntity): Int {
        if (t.trackNumber > 0) return t.trackNumber
        val fromTitle = leadingDigitsRegex.find(t.title)?.groupValues?.getOrNull(1)?.toIntOrNull()
        if (fromTitle != null && fromTitle in 1..999) return fromTitle
        val decodedFile = runCatching { Uri.decode(t.uriString).substringAfterLast('/') }.getOrDefault("")
        val fromFile = leadingDigitsRegex.find(decodedFile)?.groupValues?.getOrNull(1)?.toIntOrNull()
        if (fromFile != null && fromFile in 1..999) return fromFile
        return Int.MAX_VALUE
    }

    return tracks.sortedWith(
        compareBy<TrackEntity>(
            { it.discNumber.substringBefore('/').filter { ch -> ch.isDigit() }.toIntOrNull() ?: 1 },
            { resolveTrackOrder(it) },
            { it.title.lowercase(Locale.US) }
        )
    )
}

private fun sortGroupMapAlphabetically(
    raw: Map<String, List<TrackEntity>>,
    descending: Boolean
): Map<String, List<TrackEntity>> {
    val sortedEntries = raw.entries.sortedWith(
        compareBy { it.key.trim().lowercase(Locale.US) }
    )
    val ordered = if (descending) sortedEntries.reversed() else sortedEntries
    return linkedMapOf<String, List<TrackEntity>>().apply {
        ordered.forEach { (k, v) -> put(k, v) }
    }
}

private fun formatTotalRuntime(tracks: List<TrackEntity>): String {
    val totalSec = (tracks.sumOf { it.durationMs } / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    return if (hrs > 0L) "${hrs}h ${mins}m" else "${mins}m"
}

/**
 * Zero-Crop Full-Bleed Modal Top Header:
 * Extends the solid `headerBg` color seamlessly behind the status bar and camera punch-hole
 * using `rememberSafeEdgeTopPadding()` so modals never show a sudden top crop.
 */
@Composable
private fun LibraryModalHeader(
    title: String,
    subtitle: String,
    headerBg: Color,
    onClose: () -> Unit,
    trailingAction: (@Composable () -> Unit)? = null
) {
    val tokens = LocalOrngTokens.current
    val safeTop = rememberSafeEdgeTopPadding()
    val isDarkBg = headerBg.luminance() < 0.35f
    val primaryInk = if (isDarkBg) Color.White else Color(0xFF111111)
    val secondaryInk = if (isDarkBg) Color(0xFFCCFF00) else Color(0xFF282433)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(headerBg)
    ) {
        Spacer(modifier = Modifier.fillMaxWidth().height(safeTop))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NeoBrutalCircleButton(
                onClick = onClose,
                bgColor = if (isDarkBg) Color(0xFFCCFF00) else Color(0xFF111111),
                size = 42.dp
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = if (isDarkBg) Color(0xFF111111) else Color(0xFFCCFF00),
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = primaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = secondaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            trailingAction?.invoke()
        }
        Box(modifier = Modifier.fillMaxWidth().height(2.6.dp).background(Color(0xFF111111)))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryAndShelvesScreen(
    tracks: List<TrackEntity>,
    lyrics: List<LyricsEntity>,
    playlists: List<PlaylistEntity>,
    playlistRefs: List<PlaylistTrackCrossRef>,
    shelves: List<ShelfEntity>,
    shelfItems: List<ShelfItemEntity>,
    shelfDecor: List<ShelfDecorEntity>,
    shelfStyleId: String,
    spineViewEnabled: Boolean,
    currentTrackId: String?,
    importProgress: ImportProgress?,
    autoScanStatus: String,
    hasAudioPermission: Boolean,
    visibleCategories: Set<String> = LibraryFilterTab.entries.map { it.label }.toSet(),
    orderedCategories: List<String> = emptyList(),
    libraryViewMode: String = "LIST",
    librarySortOrder: String = "TITLE",
    librarySortReversed: Boolean = false,
    showTrackCounters: Boolean = true,
    onToggleCategoryVisibility: (String) -> Unit = {},
    onMoveCategory: (String, Int) -> Unit = { _, _ -> },
    onChangeViewMode: (String) -> Unit = {},
    onChangeSortOrder: (String, Boolean) -> Unit = { _, _ -> },
    onToggleTrackCounters: (Boolean) -> Unit = {},
    onPlayTrack: (TrackEntity, List<TrackEntity>?) -> Unit,
    onPlayNext: (TrackEntity) -> Unit,
    onAddToQueue: (TrackEntity) -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit,
    onEditTags: (TrackEntity) -> Unit,
    onDeleteTrack: (TrackEntity) -> Unit = {},
    onPickFiles: () -> Unit,
    onPickFolder: () -> Unit,
    onScanDevice: () -> Unit,
    onAutoRescan: () -> Unit,
    onChangeShelfStyle: (String) -> Unit,
    onToggleSpineView: () -> Unit,
    onMoveShelfItem: (ShelfItemEntity, String) -> Unit,
    onAutoSortShelves: (String) -> Unit,
    onUnlockDecor: (ShelfDecorEntity) -> Unit,
    onCreatePlaylist: (String, List<String>, Boolean, String) -> Unit,
    onAddTracksToPlaylist: (String, List<String>) -> Unit = { _, _ -> },
    onOpenSearchTab: () -> Unit = {},
    companionBuddyId: String = "rubber_cloud",
    equippedAccessories: Set<String> = emptySet(),
    companionSnapshot: CompanionUiSnapshot = CompanionUiSnapshot(),
    onPetCompanion: () -> Unit = {},
    onSmartAutoDj: () -> Unit = {},
    onBatchTagMood: (String, String) -> Unit = { _, _ -> },
    onOpenYouTubeMusic: () -> Unit = {},
    onOpenAnalytics: () -> Unit = {},
    currentTrack: TrackEntity? = null,
    isPlaying: Boolean = false,
    listeningEvents: List<ListeningEventEntity> = emptyList(),
    onDiceRoll: () -> Unit = {},
    onOpenCreativeStudio: (String) -> Unit = {},
    onOpenCommandPalette: () -> Unit = {},
    onOpenNowPlaying: () -> Unit = {},
    isDarkTheme: Boolean = false,
    onToggleDarkMode: () -> Unit = {},
    onTriggerSlapStamp: (String, Color) -> Unit = { _, _ -> }
) {
    val tokens = LocalOrngTokens.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val cleanTracks = remember(tracks) { TrackSanitizer.filterCleanTracks(tracks) }
    val hiResCount = remember(cleanTracks) { cleanTracks.count { it.isHiRes } }
    val albumCount = remember(cleanTracks) { cleanTracks.map { it.album }.distinct().size }
    val artistCount = remember(cleanTracks) { cleanTracks.map { it.artist }.distinct().size }

    var activeCategory by remember { mutableStateOf<LibraryFilterTab?>(null) }
    var rootShowcaseMode by remember { mutableStateOf("CATEGORIES") }
    var activeIndexTab by remember { mutableStateOf("01") }
    var showRawSpecs by remember { mutableStateOf(true) }
    var selectedGroupKey by remember { mutableStateOf<String?>(null) }
    var selectedArtistAlbumKey by remember { mutableStateOf<String?>(null) }
    var inlineSearchOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var sortDescending by remember { mutableStateOf(false) }
    var selectMode by remember { mutableStateOf(false) }
    var selectedTrackIds by remember { mutableStateOf(setOf<String>()) }
    var pinchHudLabel by remember { mutableStateOf<String?>(null) }
    var pinchHudSteps by remember { mutableStateOf<List<String>>(emptyList()) }
    var pinchHudStepIndex by remember { mutableIntStateOf(0) }

    val contextZoomModes = remember {
        mutableStateMapOf(
            LibraryZoomContext.CATEGORIES to libraryViewMode.ifBlank { LibraryZoomContext.CATEGORIES.defaultMode },
            LibraryZoomContext.ALBUMS to LibraryZoomContext.ALBUMS.defaultMode,
            LibraryZoomContext.ARTISTS to LibraryZoomContext.ARTISTS.defaultMode,
            LibraryZoomContext.FOLDERS to LibraryZoomContext.FOLDERS.defaultMode,
            LibraryZoomContext.GENRES_YEARS to LibraryZoomContext.GENRES_YEARS.defaultMode,
            LibraryZoomContext.TRACKS_ALL to libraryViewMode.ifBlank { LibraryZoomContext.TRACKS_ALL.defaultMode },
            LibraryZoomContext.TRACKS_ALBUM to LibraryZoomContext.TRACKS_ALBUM.defaultMode,
            LibraryZoomContext.TRACKS_ARTIST to LibraryZoomContext.TRACKS_ARTIST.defaultMode,
            LibraryZoomContext.TRACKS_FOLDER to LibraryZoomContext.TRACKS_FOLDER.defaultMode,
            LibraryZoomContext.SHELVES to LibraryZoomContext.SHELVES.defaultMode
        )
    }

    val currentZoomContext = resolveZoomContext(rootShowcaseMode, activeCategory, selectedGroupKey, selectedArtistAlbumKey)
    val activeViewMode = contextZoomModes[currentZoomContext] ?: currentZoomContext.defaultMode

    var showListOptionsDialog by remember { mutableStateOf(false) }
    var optionsSheetTab by remember { mutableStateOf("LAYOUT") }
    var showStudioToolsSheet by remember { mutableStateOf(false) }
    var showSweeperDialog by remember { mutableStateOf(false) }
    var showSongDetectorDialog by remember { mutableStateOf(false) }
    var inspectedItem by remember { mutableStateOf<ShelfItemEntity?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var batchTagFolderTarget by remember { mutableStateOf<String?>(null) }
    var showBatchPlaylistPicker by remember { mutableStateOf(false) }
    var shelfSearchQuery by remember { mutableStateOf("") }

    LaunchedEffect(pinchHudLabel) {
        if (pinchHudLabel != null) {
            delay(1_050L)
            pinchHudLabel = null
        }
    }

    fun applyZoomMode(ctx: LibraryZoomContext, nextMode: String) {
        contextZoomModes[ctx] = nextMode
        if (ctx == LibraryZoomContext.TRACKS_ALL || ctx == LibraryZoomContext.CATEGORIES) {
            onChangeViewMode(nextMode)
        }
        pinchHudSteps = ctx.supportedModes
        pinchHudStepIndex = ctx.supportedModes.indexOf(nextMode).coerceAtLeast(0)
        pinchHudLabel = "${ctx.label}: ${viewModeLabel(nextMode, isShelfContext = ctx == LibraryZoomContext.SHELVES)}"
    }

    BackHandler(
        enabled = selectedArtistAlbumKey != null ||
            selectedGroupKey != null ||
            activeCategory != null ||
            selectMode ||
            rootShowcaseMode != "CATEGORIES"
    ) {
        when {
            selectMode -> {
                selectMode = false
                selectedTrackIds = emptySet()
            }
            selectedArtistAlbumKey != null -> selectedArtistAlbumKey = null
            selectedGroupKey != null -> selectedGroupKey = null
            activeCategory != null -> {
                activeCategory = null
                inlineSearchOpen = false
                query = ""
            }
            else -> {
                rootShowcaseMode = "CATEGORIES"
                activeIndexTab = "01"
            }
        }
    }

    val lyricsByTrack = remember(lyrics) { lyrics.associateBy { it.trackId } }
    val effectiveReverse = sortDescending xor librarySortReversed

    val filteredTracks = remember(cleanTracks, query, lyricsByTrack, effectiveReverse, librarySortOrder) {
        val base = if (query.isBlank()) cleanTracks else {
            val q = query.trim().lowercase(Locale.US)
            cleanTracks.filter { t ->
                t.title.lowercase(Locale.US).contains(q) ||
                    t.artist.lowercase(Locale.US).contains(q) ||
                    t.album.lowercase(Locale.US).contains(q) ||
                    t.albumArtist.lowercase(Locale.US).contains(q) ||
                    t.composer.lowercase(Locale.US).contains(q) ||
                    t.genre.lowercase(Locale.US).contains(q) ||
                    t.moodTags.lowercase(Locale.US).contains(q) ||
                    (lyricsByTrack[t.id]?.lrcText?.lowercase(Locale.US)?.contains(q) == true)
            }
        }
        val sorted = when (librarySortOrder) {
            "ARTIST" -> base.sortedBy { it.artist.trim().lowercase(Locale.US) }
            "ALBUM" -> base.sortedBy { it.album.trim().lowercase(Locale.US) }
            "YEAR" -> base.sortedByDescending { it.year }
            "DURATION" -> base.sortedByDescending { it.durationMs }
            "DATE_ADDED" -> base.sortedByDescending { it.dateAdded }
            "RATING" -> base.sortedByDescending { it.rating }
            "PLAY_COUNT" -> base.sortedByDescending { it.playCount }
            else -> base.sortedBy { it.title.trim().lowercase(Locale.US) }
        }
        if (effectiveReverse) sorted.reversed() else sorted
    }

    val orderedMeta = remember(orderedCategories) {
        if (orderedCategories.isEmpty()) powerampCategoryMeta
        else {
            val byLabel = powerampCategoryMeta.associateBy { it.tab.label }
            val explicit = orderedCategories.mapNotNull { byLabel[it] }
            val remainder = powerampCategoryMeta.filter { it !in explicit }
            explicit + remainder
        }
    }

    val visibleCats = remember(visibleCategories, orderedMeta) {
        orderedMeta.filter { visibleCategories.isEmpty() || visibleCategories.contains(it.tab.label) }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .contextualPinchZoom(
                activeContext = currentZoomContext,
                currentMode = activeViewMode,
                onChangeMode = ::applyZoomMode
            )
    ) {
        val isTablet = maxWidth >= 680.dp
        val isLargeTablet = maxWidth >= 900.dp
        val horizPad = if (isTablet) 22.dp else 14.dp

        AnimatedContent(
            targetState = activeCategory,
            transitionSpec = {
                val forward = targetState != null
                val enter = slideInHorizontally(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) { if (forward) it / 3 else -it / 3 } + fadeIn(tween(180))
                val exit = slideOutHorizontally(tween(160)) { if (forward) -it / 4 else it / 4 } + fadeOut(tween(130))
                enter togetherWith exit
            },
            label = "library_drilldown_transition"
        ) { currentCat ->
            if (currentCat == null) {
                val rootCatsViewMode = contextZoomModes[LibraryZoomContext.CATEGORIES] ?: LibraryZoomContext.CATEGORIES.defaultMode
                val shelvesViewMode = contextZoomModes[LibraryZoomContext.SHELVES] ?: LibraryZoomContext.SHELVES.defaultMode

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .brutalElasticOverscroll(),
                    contentPadding = PaddingValues(start = horizPad, end = horizPad, top = statusBarTop + 10.dp, bottom = 160.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().coachAnchor("coach_library_top"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                InteractiveBounzyBuddy(
                                    defaultMood = BounzyMood.HAPPY_BOUNCE,
                                    size = 42.dp
                                )
                                Text(
                                    text = "LIBRARY",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 1.sp
                                    ),
                                    color = tokens.palette.ink,
                                    maxLines = 1
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                NeoBrutalCircleButton(
                                    onClick = { showStudioToolsSheet = true },
                                    bgColor = Color(0xFFC7B8FF),
                                    size = 40.dp,
                                    modifier = Modifier
                                        .coachAnchor("coach_library_studio_btn")
                                        .testTag("lib_studio_sheet_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = "Quick Mix & Creative Studio",
                                        tint = Color(0xFF111111),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                NeoBrutalCircleButton(
                                    onClick = onToggleDarkMode,
                                    bgColor = if (isDarkTheme) Color(0xFFFFD84D) else Color(0xFF18181D),
                                    size = 40.dp,
                                    modifier = Modifier
                                        .coachAnchor("coach_library_dark_btn")
                                        .testTag("lib_dark_mode_btn")
                                ) {
                                    Icon(
                                        imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                        contentDescription = if (isDarkTheme) "Switch to Light Mode" else "Switch to Dark Mode",
                                        tint = if (isDarkTheme) Color(0xFF111111) else Color(0xFFCCFF00),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                NeoBrutalCircleButton(
                                    onClick = { showListOptionsDialog = true },
                                    bgColor = tokens.palette.surface,
                                    size = 40.dp,
                                    modifier = Modifier
                                        .coachAnchor("coach_library_options_btn")
                                        .testTag("lib_list_options_button")
                                ) {
                                    Icon(Icons.Rounded.Tune, contentDescription = "Library Options", tint = tokens.palette.ink, modifier = Modifier.size(19.dp))
                                }
                            }
                        }
                    }

                    if (cleanTracks.isEmpty()) {
                        item {
                            val emptyInk = AlbumArtPastelExtractor.ensureReadableInk(Color(0xFF141218), tokens.palette.cardHighlight)
                            OrngCard(
                                containerColor = tokens.palette.cardHighlight,
                                windowTitle = "LIBRARY · EMPTY",
                                onClick = if (hasAudioPermission) onAutoRescan else onScanDevice,
                                modifier = Modifier.testTag("empty_library_mascot")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    BounzeMascotCanvas(
                                        mood = BounzyMood.WINK_GUIDE,
                                        accentColor = Color(0xFFCCFF00),
                                        secondaryColor = Color(0xFFFF9DE2),
                                        modifier = Modifier.size(76.dp)
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "YOUR LIBRARY IS READY",
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontFamily = tokens.displayFont,
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = emptyInk
                                        )
                                        Text(
                                            text = "Import local files, sync a music folder, or scan your device.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = emptyInk.copy(alpha = 0.82f)
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = onPickFiles,
                                                modifier = Modifier
                                                    .testTag("import_files_button")
                                                    .coachAnchor("coach_library_import")
                                            ) {
                                                Text("Import")
                                            }
                                            BrutalMechanicalButton(
                                                onClick = if (hasAudioPermission) onAutoRescan else onScanDevice,
                                                modifier = Modifier.coachAnchor("coach_library_scan")
                                            ) {
                                                Text("Scan")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Clean 6-Tab Neo-Brutalist Filing Index: 1 crisp 6-column hardware strip on tablets, 2x3 on phones
                        item {
                            val allIndexTabs = listOf(
                                Triple("01", "ALL", Color(0xFFCCFF00)),
                                Triple("02", "ALBUMS", Color(0xFFFFD84D)),
                                Triple("03", "ARTISTS", Color(0xFFC7B8FF)),
                                Triple("04", "FOLDERS", Color(0xFF4BE3B0)),
                                Triple("05", "SONGS", Color(0xFF7CD4FF)),
                                Triple("06", "SHELVES", Color(0xFFFFB58A))
                            )
                            val tabRows = if (isTablet) listOf(allIndexTabs) else listOf(allIndexTabs.take(3), allIndexTabs.drop(3))
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                tabRows.forEach { rowTabs ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        rowTabs.forEach { (num, label, tabColor) ->
                                            val active = activeIndexTab == num
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                                                    .background(if (active) tabColor else tokens.palette.surface)
                                                    .border(
                                                        width = if (active) 2.4.dp else 1.6.dp,
                                                        color = if (active) Color(0xFF111111) else tokens.palette.borderColor,
                                                        shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 3.dp, bottomEnd = 3.dp)
                                                    )
                                                    .bouncyClick {
                                                        activeIndexTab = num
                                                        selectedGroupKey = null
                                                        selectedArtistAlbumKey = null
                                                        when (num) {
                                                            "01" -> { rootShowcaseMode = "CATEGORIES"; activeCategory = null }
                                                            "02" -> { rootShowcaseMode = "CATEGORIES"; activeCategory = LibraryFilterTab.ALBUMS }
                                                            "03" -> { rootShowcaseMode = "CATEGORIES"; activeCategory = LibraryFilterTab.ARTISTS }
                                                            "04" -> { rootShowcaseMode = "CATEGORIES"; activeCategory = LibraryFilterTab.FOLDERS }
                                                            "05" -> { rootShowcaseMode = "CATEGORIES"; activeCategory = LibraryFilterTab.ALL_SONGS }
                                                            "06" -> { rootShowcaseMode = "SHELVES"; activeCategory = null }
                                                        }
                                                    }
                                                    .padding(horizontal = 6.dp, vertical = 8.dp)
                                                    .testTag("filing_tab_$num"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "$num // $label",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = tokens.monoFont,
                                                        fontWeight = FontWeight.Black,
                                                        fontSize = if (isTablet) 10.5.sp else 9.5.sp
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
                        }

                        item {
                            val activeDaysCount = remember(listeningEvents) {
                                listeningEvents.map { it.dayKey }.distinct().size.coerceAtLeast(1)
                            }
                            val displayTrack = currentTrack ?: cleanTracks.firstOrNull()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OrngCard(
                                    containerColor = Color(0xFFCCFF00),
                                    onClick = {
                                        if (currentTrack != null) onOpenNowPlaying()
                                        else displayTrack?.let { onPlayTrack(it, cleanTracks) }
                                    },
                                    modifier = Modifier.weight(if (isTablet) 1.5f else 1.38f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = if (isPlaying) "NOW SPINNING" else "LAST PLAYED VINYL",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 9.sp
                                            ),
                                            color = Color(0xFF111111)
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            if (displayTrack != null) {
                                                GenerativeAlbumCover(track = displayTrack, size = 56.dp, cornerRadius = 10.dp)
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = displayTrack?.title ?: "Tap to Spin",
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontFamily = tokens.displayFont,
                                                        fontWeight = FontWeight.Black
                                                    ),
                                                    color = Color(0xFF111111),
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = displayTrack?.artist ?: "${cleanTracks.size} tracks",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                                    color = Color(0xFF282630),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(0.85f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OrngCard(
                                        containerColor = Color(0xFFFFD84D),
                                        onClick = onDiceRoll,
                                        modifier = Modifier.fillMaxWidth().testTag("bento_dice_tile")
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text("DICE DROP", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                                                Text("Random gem", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.sp), color = Color(0xFF2B2834))
                                            }
                                            Icon(Icons.Rounded.Casino, contentDescription = "Roll Dice", tint = Color(0xFF111111), modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    OrngCard(
                                        containerColor = Color(0xFFFF9DE2),
                                        onClick = onOpenAnalytics,
                                        modifier = Modifier.fillMaxWidth().testTag("bento_streak_tile")
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text("${activeDaysCount}D STREAK", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                                                Text("Listening stats", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.sp), color = Color(0xFF2B2834))
                                            }
                                            NeoBrutalMiniEqBars(
                                                isPlaying = isPlaying,
                                                barColor = Color(0xFF111111),
                                                modifier = Modifier.size(width = 16.dp, height = 14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            NeoBrutalTickerBar(
                                items = listOf(
                                    "${cleanTracks.size} TRACKS",
                                    "$hiResCount HI-RES",
                                    "$albumCount ALBUMS",
                                    "$artistCount ARTISTS",
                                    formatTotalRuntime(cleanTracks).uppercase(Locale.US),
                                    "${currentZoomContext.label}: ${viewModeLabel(activeViewMode, isShelfContext = currentZoomContext == LibraryZoomContext.SHELVES)}",
                                    "PINCH TO ZOOM"
                                )
                            )
                        }
                    }

                    if (importProgress != null) {
                        item {
                            OrngCard {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Syncing ${importProgress.current}/${importProgress.total}: ${importProgress.currentName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.palette.ink
                                    )
                                    LinearProgressIndicator(
                                        progress = {
                                            (importProgress.current.toFloat() / importProgress.total.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    when (rootShowcaseMode) {
                        "SHELVES" -> {
                            item {
                                ShelfControlsBar(
                                    shelfStyleId = shelfStyleId,
                                    spineViewEnabled = spineViewEnabled,
                                    unlockedDecorCount = shelfDecor.count { it.isUnlocked },
                                    totalDecorCount = shelfDecor.size,
                                    searchQuery = shelfSearchQuery,
                                    onSearchQueryChange = { shelfSearchQuery = it },
                                    onChangeStyle = onChangeShelfStyle,
                                    onToggleSpine = onToggleSpineView,
                                    onAutoSort = onAutoSortShelves
                                )
                            }
                            val effectiveShelves = shelves.distinctBy { it.id }.ifEmpty {
                                if (cleanTracks.isNotEmpty()) {
                                    listOf(
                                        ShelfEntity(
                                            id = "virtual_all_books",
                                            title = "My Vinyl & Book Shelf",
                                            category = "All Tracks",
                                            sortOrder = 0
                                        )
                                    )
                                } else emptyList()
                            }
                            effectiveShelves.forEachIndexed { shelfIdx, shelf ->
                                val itemsOnShelf = shelfItems
                                    .filter { it.shelfId == shelf.id }
                                    .filter {
                                        shelfSearchQuery.isBlank() ||
                                            it.title.contains(shelfSearchQuery, ignoreCase = true) ||
                                            it.artist.contains(shelfSearchQuery, ignoreCase = true)
                                    }
                                val decorOnShelf = shelfDecor.filter { it.shelfId == shelf.id }
                                RenderLazyShelfCabinet(
                                    keyPrefix = "root_sh_$shelfIdx",
                                    shelf = shelf,
                                    items = itemsOnShelf,
                                    allTracks = cleanTracks,
                                    searchQuery = shelfSearchQuery,
                                    decor = decorOnShelf,
                                    shelfStyleId = shelfStyleId,
                                    spineView = spineViewEnabled,
                                    sleevesPerRow = resolveShelfSleevesPerRow(shelvesViewMode, isTablet, isLargeTablet).coerceAtLeast(2),
                                    currentTrackId = currentTrackId,
                                    isPlaying = isPlaying,
                                    onInspectItem = { inspectedItem = it },
                                    onPlayShelf = { shelfTracks ->
                                        shelfTracks.firstOrNull()?.let { onPlayTrack(it, shelfTracks) }
                                    },
                                    onUnlockDecor = onUnlockDecor
                                )
                            }
                        }

                        "CD_COVERS" -> {
                            item {
                                CdCoverShowcaseGrid(
                                    tracks = cleanTracks,
                                    currentTrackId = currentTrackId,
                                    columns = if (isLargeTablet) 4 else if (isTablet) 3 else 2,
                                    onPlayAlbum = { albumTracks ->
                                        val ordered = sortAlbumTracks(albumTracks)
                                        ordered.firstOrNull()?.let { onPlayTrack(it, ordered) }
                                    }
                                )
                            }
                        }

                        "PHOTO_BOOK" -> {
                            item {
                                PhotoBookShowcaseSpread(
                                    tracks = cleanTracks,
                                    currentTrackId = currentTrackId,
                                    onPlayAlbum = { albumTracks ->
                                        val ordered = sortAlbumTracks(albumTracks)
                                        ordered.firstOrNull()?.let { onPlayTrack(it, ordered) }
                                    }
                                )
                            }
                        }

                        "VINYL_DECK" -> {
                            item {
                                VinylFlipDeck3D(
                                    tracks = cleanTracks,
                                    currentTrackId = currentTrackId,
                                    onPlayAlbum = { albumTracks ->
                                        val ordered = sortAlbumTracks(albumTracks)
                                        ordered.firstOrNull()?.let { onPlayTrack(it, ordered) }
                                    }
                                )
                            }
                        }

                        else -> {
                            val cols = when {
                                rootCatsViewMode == "LIST" || rootCatsViewMode == "COMPACT" -> if (isTablet) 2 else 1
                                else -> resolveGridColumns(rootCatsViewMode, isTablet, isLargeTablet)
                            }
                            if (cols == 1) {
                                items((visibleCats).distinctBy { it.tab.name }, key = { it.tab.name }) { meta ->
                                    val count = categoryCountFor(meta.tab, cleanTracks, playlists, shelfItems)
                                    PowerampCategoryRow(
                                        meta = meta,
                                        count = if (showTrackCounters) count else -1,
                                        compact = rootCatsViewMode == "COMPACT",
                                        onClick = {
                                            activeCategory = meta.tab
                                            selectedGroupKey = null
                                            selectedArtistAlbumKey = null
                                            selectMode = false
                                            selectedTrackIds = emptySet()
                                        }
                                    )
                                }
                            } else {
                                val rows = visibleCats.chunked(cols)
                                items(rows.size, key = { "cat_grid_${cols}_$it" }) { rowIdx ->
                                    val rowCats = rows[rowIdx]
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        rowCats.forEach { meta ->
                                            val count = categoryCountFor(meta.tab, cleanTracks, playlists, shelfItems)
                                            if (rootCatsViewMode == "LIST" || rootCatsViewMode == "COMPACT") {
                                                Box(modifier = Modifier.weight(1f)) {
                                                    PowerampCategoryRow(
                                                        meta = meta,
                                                        count = if (showTrackCounters) count else -1,
                                                        compact = rootCatsViewMode == "COMPACT",
                                                        onClick = {
                                                            activeCategory = meta.tab
                                                            selectedGroupKey = null
                                                            selectedArtistAlbumKey = null
                                                            selectMode = false
                                                            selectedTrackIds = emptySet()
                                                        }
                                                    )
                                                }
                                            } else {
                                                PowerampCategoryGridTile(
                                                    meta = meta,
                                                    count = if (showTrackCounters) count else -1,
                                                    dense = !isTablet && cols >= 3,
                                                    onClick = {
                                                        activeCategory = meta.tab
                                                        selectedGroupKey = null
                                                        selectedArtistAlbumKey = null
                                                        selectMode = false
                                                        selectedTrackIds = emptySet()
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                        repeat(cols - rowCats.size) { Spacer(Modifier.weight(1f)) }
                                    }
                                }
                            }
                        }
                    }

                    item { Spacer(Modifier.height(12.dp)) }
                }
            } else {
                val cat = currentCat
                val catMeta = powerampCategoryMeta.first { it.tab == cat }
                val isArtistFamily = cat == LibraryFilterTab.ARTISTS ||
                    cat == LibraryFilterTab.ALBUM_ARTISTS ||
                    cat == LibraryFilterTab.ALBUMS_BY_ARTIST ||
                    cat == LibraryFilterTab.COMPOSERS

                val albumsViewMode = contextZoomModes[LibraryZoomContext.ALBUMS] ?: LibraryZoomContext.ALBUMS.defaultMode
                val artistsViewMode = contextZoomModes[LibraryZoomContext.ARTISTS] ?: LibraryZoomContext.ARTISTS.defaultMode
                val foldersViewMode = contextZoomModes[LibraryZoomContext.FOLDERS] ?: LibraryZoomContext.FOLDERS.defaultMode
                val genresViewMode = contextZoomModes[LibraryZoomContext.GENRES_YEARS] ?: LibraryZoomContext.GENRES_YEARS.defaultMode
                val shelvesViewMode = contextZoomModes[LibraryZoomContext.SHELVES] ?: LibraryZoomContext.SHELVES.defaultMode

                val activeTracksViewMode = when (currentZoomContext) {
                    LibraryZoomContext.TRACKS_ALBUM -> contextZoomModes[LibraryZoomContext.TRACKS_ALBUM] ?: LibraryZoomContext.TRACKS_ALBUM.defaultMode
                    LibraryZoomContext.TRACKS_ARTIST -> contextZoomModes[LibraryZoomContext.TRACKS_ARTIST] ?: LibraryZoomContext.TRACKS_ARTIST.defaultMode
                    LibraryZoomContext.TRACKS_FOLDER -> contextZoomModes[LibraryZoomContext.TRACKS_FOLDER] ?: LibraryZoomContext.TRACKS_FOLDER.defaultMode
                    else -> contextZoomModes[LibraryZoomContext.TRACKS_ALL] ?: LibraryZoomContext.TRACKS_ALL.defaultMode
                }

                fun artistFamilyKeyFor(t: TrackEntity): String = when (cat) {
                    LibraryFilterTab.ALBUM_ARTISTS -> t.albumArtist.ifBlank { t.artist }.ifBlank { "Unknown Artist" }
                    LibraryFilterTab.COMPOSERS -> t.composer.ifBlank { t.artist }.ifBlank { "Unknown Composer" }
                    else -> t.artist.ifBlank { "Unknown Artist" }
                }

                val currentTrackListForActions: List<TrackEntity> = remember(
                    cat, selectedGroupKey, selectedArtistAlbumKey, filteredTracks, playlists, playlistRefs, lyricsByTrack
                ) {
                    when (cat) {
                        LibraryFilterTab.FAVORITES -> filteredTracks.filter { it.isFavorite }
                        LibraryFilterTab.RECENT_PLAYED -> filteredTracks.sortedByDescending { it.lastPlayedAt }
                        LibraryFilterTab.RECENT_ADDED -> filteredTracks.sortedByDescending { it.dateAdded }
                        LibraryFilterTab.TOP_RATED -> filteredTracks.filter { it.rating >= 4 || it.isFavorite }.sortedByDescending { it.rating }
                        LibraryFilterTab.MOST_PLAYED -> filteredTracks.sortedByDescending { it.playCount }
                        LibraryFilterTab.LOW_RATED -> filteredTracks.filter { it.rating in 1..2 }
                        LibraryFilterTab.BOOKMARKS -> filteredTracks.filter { it.moodTags.isNotBlank() || it.isFavorite }
                        LibraryFilterTab.FOLDERS, LibraryFilterTab.FOLDERS_HIERARCHY ->
                            if (selectedGroupKey != null) sortAlbumTracks(filteredTracks.filter { it.folderLabel == selectedGroupKey }) else filteredTracks
                        LibraryFilterTab.ALBUMS ->
                            if (selectedGroupKey != null) sortAlbumTracks(filteredTracks.filter { it.album == selectedGroupKey }) else filteredTracks
                        LibraryFilterTab.ARTISTS, LibraryFilterTab.ALBUM_ARTISTS, LibraryFilterTab.ALBUMS_BY_ARTIST, LibraryFilterTab.COMPOSERS ->
                            if (selectedGroupKey != null) {
                                val matching = filteredTracks.filter { artistFamilyKeyFor(it) == selectedGroupKey }
                                if (selectedArtistAlbumKey != null) {
                                    sortAlbumTracks(matching.filter { it.album == selectedArtistAlbumKey })
                                } else {
                                    sortAlbumTracks(matching)
                                }
                            } else filteredTracks
                        LibraryFilterTab.GENRES ->
                            if (selectedGroupKey != null) filteredTracks.filter { it.genre == selectedGroupKey } else filteredTracks
                        LibraryFilterTab.YEARS ->
                            if (selectedGroupKey != null) filteredTracks.filter { it.year.toString() == selectedGroupKey } else filteredTracks
                        else -> filteredTracks
                    }
                }

                val gridCols = resolveGridColumns(activeViewMode, isTablet, isLargeTablet)
                val fastScrollEntries = remember(
                    cat, selectedGroupKey, selectedArtistAlbumKey, currentTrackListForActions, filteredTracks, gridCols, effectiveReverse
                ) {
                    val map = mutableMapOf<Char, Int>()
                    val isTrackNumberedAlbum = (cat == LibraryFilterTab.ALBUMS && selectedGroupKey != null) || selectedArtistAlbumKey != null
                    if (isTrackNumberedAlbum || cat == LibraryFilterTab.SHELVES || cat == LibraryFilterTab.PLAYLISTS) {
                        return@remember emptyMap<Char, Int>()
                    }

                    val isGroupOverview = selectedGroupKey == null && (
                        cat == LibraryFilterTab.ALBUMS ||
                            isArtistFamily ||
                            cat == LibraryFilterTab.GENRES ||
                            cat == LibraryFilterTab.FOLDERS ||
                            cat == LibraryFilterTab.FOLDERS_HIERARCHY
                        )

                    if (isGroupOverview) {
                        val rawKeys = when {
                            cat == LibraryFilterTab.ALBUMS -> filteredTracks.map { it.album }.distinct()
                            isArtistFamily -> filteredTracks.map { artistFamilyKeyFor(it) }.distinct()
                            cat == LibraryFilterTab.GENRES -> filteredTracks.map { it.genre }.distinct()
                            else -> filteredTracks.map { it.folderLabel }.distinct()
                        }
                        val keys = rawKeys.sortedBy { it.trim().lowercase(Locale.US) }.let {
                            if (effectiveReverse) it.reversed() else it
                        }
                        if (keys.size >= 6) {
                            keys.forEachIndexed { idx, label ->
                                val ch = label.trim().firstOrNull()?.uppercaseChar() ?: '#'
                                val k = if (ch in 'A'..'Z') ch else '#'
                                val rowIdx = if (gridCols > 1) (idx / gridCols) + 1 else idx + 1
                                if (!map.containsKey(k)) map[k] = rowIdx
                            }
                        }
                    } else if (currentTrackListForActions.size >= 6) {
                        currentTrackListForActions.forEachIndexed { idx, track ->
                            val ch = track.title.trim().firstOrNull()?.uppercaseChar() ?: '#'
                            val k = if (ch in 'A'..'Z') ch else '#'
                            val rowIdx = if (gridCols > 1) (idx / gridCols) + 1 else idx + 1
                            if (!map.containsKey(k)) map[k] = rowIdx
                        }
                    }
                    map
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .brutalElasticOverscroll(),
                        contentPadding = PaddingValues(
                            start = horizPad,
                            end = if (fastScrollEntries.size > 1) horizPad + 16.dp else horizPad,
                            top = statusBarTop + 10.dp,
                            bottom = 160.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val backLabel = when {
                                        selectedArtistAlbumKey != null -> selectedGroupKey ?: cat.label
                                        selectedGroupKey != null -> cat.label
                                        else -> "Library"
                                    }
                                    NeoBrutalOptionPill(
                                        label = backLabel,
                                        selected = false,
                                        leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                                        onClick = {
                                            when {
                                                selectedArtistAlbumKey != null -> selectedArtistAlbumKey = null
                                                selectedGroupKey != null -> selectedGroupKey = null
                                                else -> {
                                                    activeCategory = null
                                                    inlineSearchOpen = false
                                                    query = ""
                                                }
                                            }
                                        },
                                        modifier = Modifier.testTag("lib_up_button")
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OrngPillBadge(
                                            text = viewModeLabel(activeViewMode, isShelfContext = currentZoomContext == LibraryZoomContext.SHELVES),
                                            useMono = true,
                                            bgColor = Color(0xFF7CD4FF),
                                            contentColor = Color(0xFF111111),
                                            modifier = Modifier.bouncyClick {
                                                val steps = currentZoomContext.supportedModes
                                                val idx = steps.indexOf(activeViewMode).coerceAtLeast(0)
                                                applyZoomMode(currentZoomContext, steps[(idx + 1) % steps.size])
                                            }
                                        )
                                        if (!(cat == LibraryFilterTab.ALBUMS && selectedGroupKey != null) && selectedArtistAlbumKey == null) {
                                            OrngPillBadge(
                                                text = if (effectiveReverse) "Z-A" else "A-Z",
                                                useMono = true,
                                                bgColor = Color(0xFFFFD84D),
                                                contentColor = Color(0xFF111111),
                                                modifier = Modifier.bouncyClick { sortDescending = !sortDescending }
                                            )
                                        } else {
                                            OrngPillBadge(
                                                text = "TRACK #",
                                                useMono = true,
                                                bgColor = Color(0xFFFFD84D),
                                                contentColor = Color(0xFF111111)
                                            )
                                        }
                                        OrngPillBadge(
                                            text = "Options",
                                            bgColor = tokens.palette.surface2,
                                            modifier = Modifier.bouncyClick { showListOptionsDialog = true }
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    when {
                                        cat in setOf(LibraryFilterTab.ARTISTS, LibraryFilterTab.ALBUM_ARTISTS, LibraryFilterTab.ALBUMS_BY_ARTIST) &&
                                            selectedGroupKey != null && selectedArtistAlbumKey == null -> {
                                            LibraryArtistPortraitAvatar(
                                                artistName = selectedGroupKey.orEmpty(),
                                                artistTracks = currentTrackListForActions,
                                                size = 58.dp
                                            )
                                        }
                                        (cat == LibraryFilterTab.ALBUMS || selectedArtistAlbumKey != null) && currentTrackListForActions.isNotEmpty() -> {
                                            AlbumMultiCoverArtwork(
                                                albumTracks = currentTrackListForActions,
                                                size = 58.dp,
                                                cornerRadius = 14.dp
                                            )
                                        }
                                        else -> {
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(CircleShape)
                                                    .background(catMeta.badgeColor)
                                                    .border(2.2.dp, Color(0xFF111111), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(catMeta.icon, contentDescription = null, tint = Color(0xFF1A1525), modifier = Modifier.size(24.dp))
                                            }
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = selectedArtistAlbumKey ?: selectedGroupKey ?: cat.label,
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontFamily = tokens.displayFont,
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = tokens.palette.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val runtimeStr = formatTotalRuntime(currentTrackListForActions)
                                        val subLine = if (selectedArtistAlbumKey != null) {
                                            "${selectedGroupKey ?: ""} · ${currentTrackListForActions.size} tracks · $runtimeStr"
                                        } else {
                                            "${currentTrackListForActions.size} songs · $runtimeStr"
                                        }
                                        Text(
                                            text = subLine,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                            color = tokens.palette.inkMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    PowerampActionPill(
                                        icon = Icons.Rounded.Shuffle,
                                        label = "Shuffle",
                                        bg = Color(0xFFFFD84D),
                                        fg = Color(0xFF111111),
                                        onClick = {
                                            currentTrackListForActions.shuffled().let { list ->
                                                list.firstOrNull()?.let { onPlayTrack(it, list) }
                                            }
                                        }
                                    )
                                    PowerampActionPill(
                                        icon = Icons.Rounded.PlayArrow,
                                        label = "Play",
                                        bg = Color(0xFFCCFF00),
                                        fg = Color(0xFF111111),
                                        onClick = {
                                            currentTrackListForActions.firstOrNull()?.let { onPlayTrack(it, currentTrackListForActions) }
                                        }
                                    )
                                    PowerampActionPill(
                                        icon = Icons.Rounded.Search,
                                        label = "Search",
                                        bg = if (inlineSearchOpen) Color(0xFF7CD4FF) else tokens.palette.surface,
                                        fg = if (inlineSearchOpen) Color(0xFF111111) else tokens.palette.ink,
                                        onClick = {
                                            if (cleanTracks.isEmpty()) onOpenSearchTab()
                                            else inlineSearchOpen = !inlineSearchOpen
                                        }
                                    )
                                    PowerampActionPill(
                                        icon = if (selectMode) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                        label = if (selectMode) "Done (${selectedTrackIds.size})" else "Select",
                                        bg = if (selectMode) Color(0xFFC7B8FF) else tokens.palette.surface,
                                        fg = if (selectMode) Color(0xFF111111) else tokens.palette.ink,
                                        onClick = {
                                            selectMode = !selectMode
                                            if (!selectMode) selectedTrackIds = emptySet()
                                        }
                                    )
                                }

                                if (inlineSearchOpen) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(tokens.palette.surface)
                                            .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                                            .padding(horizontal = 12.dp, vertical = 11.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Rounded.Search, contentDescription = null, tint = tokens.palette.inkMuted)
                                            Box(modifier = Modifier.weight(1f)) {
                                                if (query.isEmpty()) {
                                                    Text(
                                                        "Search",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = tokens.palette.inkMuted
                                                    )
                                                }
                                                BasicTextField(
                                                    value = query,
                                                    onValueChange = { query = it },
                                                    singleLine = true,
                                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                                        color = tokens.palette.ink,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    cursorBrush = SolidColor(tokens.palette.accent),
                                                    modifier = Modifier.fillMaxWidth().testTag("library_search_input")
                                                )
                                            }
                                            if (query.isNotEmpty()) {
                                                Icon(
                                                    Icons.Rounded.Clear,
                                                    contentDescription = "Clear",
                                                    tint = tokens.palette.ink,
                                                    modifier = Modifier.size(18.dp).clickable { query = "" }
                                                )
                                            }
                                        }
                                    }
                                }

                                if (selectMode) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color(0xFFCCFF00))
                                            .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "${selectedTrackIds.size} / ${currentTrackListForActions.size} SELECTED",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Black
                                                ),
                                                color = Color(0xFF111111)
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                OrngPillBadge(
                                                    text = if (selectedTrackIds.size == currentTrackListForActions.size && currentTrackListForActions.isNotEmpty()) "CLEAR" else "ALL",
                                                    bgColor = Color(0xFF111111),
                                                    contentColor = Color(0xFFCCFF00),
                                                    useMono = true,
                                                    modifier = Modifier.bouncyClick {
                                                        selectedTrackIds = if (selectedTrackIds.size == currentTrackListForActions.size) {
                                                            emptySet()
                                                        } else {
                                                            currentTrackListForActions.map { it.id }.toSet()
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                        if (selectedTrackIds.isNotEmpty()) {
                                            FlowRow(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                OrngPillBadge(
                                                    text = "PLAY",
                                                    bgColor = Color(0xFF111111),
                                                    contentColor = Color(0xFFCCFF00),
                                                    useMono = true,
                                                    modifier = Modifier.bouncyClick {
                                                        val chosen = cleanTracks.filter { selectedTrackIds.contains(it.id) }
                                                        chosen.firstOrNull()?.let { onPlayTrack(it, chosen) }
                                                        selectMode = false
                                                        selectedTrackIds = emptySet()
                                                    }
                                                )
                                                OrngPillBadge(
                                                    text = "QUEUE NEXT",
                                                    bgColor = Color(0xFF7CD4FF),
                                                    contentColor = Color(0xFF111111),
                                                    useMono = true,
                                                    modifier = Modifier.bouncyClick {
                                                        cleanTracks.filter { selectedTrackIds.contains(it.id) }
                                                            .asReversed()
                                                            .forEach { onPlayNext(it) }
                                                        selectMode = false
                                                        selectedTrackIds = emptySet()
                                                        onTriggerSlapStamp("QUEUED!", Color(0xFF7CD4FF))
                                                    }
                                                )
                                                OrngPillBadge(
                                                    text = "+ PLAYLIST",
                                                    bgColor = Color(0xFFFFD84D),
                                                    contentColor = Color(0xFF111111),
                                                    useMono = true,
                                                    modifier = Modifier.bouncyClick { showBatchPlaylistPicker = true }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        when {
                            cat == LibraryFilterTab.SHELVES -> {
                                item {
                                    ShelfControlsBar(
                                        shelfStyleId = shelfStyleId,
                                        spineViewEnabled = spineViewEnabled,
                                        unlockedDecorCount = shelfDecor.count { it.isUnlocked },
                                        totalDecorCount = shelfDecor.size,
                                        searchQuery = shelfSearchQuery,
                                        onSearchQueryChange = { shelfSearchQuery = it },
                                        onChangeStyle = onChangeShelfStyle,
                                        onToggleSpine = onToggleSpineView,
                                        onAutoSort = onAutoSortShelves
                                    )
                                }
                                val effectiveShelves = shelves.distinctBy { it.id }.ifEmpty {
                                    if (cleanTracks.isNotEmpty()) {
                                        listOf(
                                            ShelfEntity(
                                                id = "virtual_all_books_tab",
                                                title = "My Vinyl & Book Shelf",
                                                category = "All Tracks",
                                                sortOrder = 0
                                            )
                                        )
                                    } else emptyList()
                                }
                                effectiveShelves.forEachIndexed { shelfIdx, shelf ->
                                    val itemsOnShelf = shelfItems
                                        .filter { it.shelfId == shelf.id }
                                        .filter {
                                            shelfSearchQuery.isBlank() ||
                                                it.title.contains(shelfSearchQuery, ignoreCase = true) ||
                                                it.artist.contains(shelfSearchQuery, ignoreCase = true)
                                        }
                                    val decorOnShelf = shelfDecor.filter { it.shelfId == shelf.id }
                                    RenderLazyShelfCabinet(
                                        keyPrefix = "tab_sh_$shelfIdx",
                                        shelf = shelf,
                                        items = itemsOnShelf,
                                        allTracks = cleanTracks,
                                        searchQuery = shelfSearchQuery,
                                        decor = decorOnShelf,
                                        shelfStyleId = shelfStyleId,
                                        spineView = spineViewEnabled,
                                        sleevesPerRow = resolveShelfSleevesPerRow(shelvesViewMode, isTablet, isLargeTablet).coerceAtLeast(2),
                                        currentTrackId = currentTrackId,
                                        isPlaying = isPlaying,
                                        onInspectItem = { inspectedItem = it },
                                        onPlayShelf = { shelfTracks ->
                                            shelfTracks.firstOrNull()?.let { onPlayTrack(it, shelfTracks) }
                                        },
                                        onUnlockDecor = onUnlockDecor
                                    )
                                }
                            }

                            cat == LibraryFilterTab.PLAYLISTS -> {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Playlists & Smart Mixes", style = MaterialTheme.typography.titleMedium, color = tokens.palette.ink)
                                        Button(onClick = { showCreatePlaylistDialog = true }) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("New Mix")
                                        }
                                    }
                                }
                                val smartPresets = listOf(
                                    Triple("Most Played", cleanTracks.sortedByDescending { it.playCount }.take(15), Icons.Rounded.LocalFireDepartment),
                                    Triple("Hi-Res Master Only", cleanTracks.filter { it.isHiRes }, Icons.Rounded.HighQuality),
                                    Triple("Has Synced Lyrics", cleanTracks.filter { lyricsByTrack[it.id]?.lrcText?.contains("[") == true }, Icons.Rounded.Lyrics),
                                    Triple("Late Night Chill", cleanTracks.filter { it.bpm <= 96 || it.moodTags.contains("Chill", true) }, Icons.Rounded.NightsStay),
                                    Triple("Never Played", cleanTracks.filter { it.playCount == 0 }, Icons.Rounded.FiberNew)
                                )
                                items(smartPresets) { (name, list, presetIcon) ->
                                    OrngCard(onClick = { list.firstOrNull()?.let { onPlayTrack(it, list) } }) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(presetIcon, contentDescription = null, tint = tokens.palette.accent)
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(name, style = MaterialTheme.typography.titleMedium, color = tokens.palette.ink)
                                                Text("Smart Playlist · ${list.size} tracks", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                                            }
                                            OrngPillBadge(text = "Play", bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF111111), useMono = true)
                                        }
                                    }
                                }
                                items((playlists).distinctBy { it.id }, key = { it.id }) { pl ->
                                    val plTrackIds = playlistRefs.filter { it.playlistId == pl.id }.map { it.trackId }.toSet()
                                    val plTracks = cleanTracks.filter { plTrackIds.contains(it.id) }
                                    OrngCard(onClick = { plTracks.firstOrNull()?.let { onPlayTrack(it, plTracks) } }) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = tokens.palette.accent)
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(pl.name, style = MaterialTheme.typography.titleMedium, color = tokens.palette.ink)
                                                Text("${plTracks.size} tracks · ${formatTotalRuntime(plTracks)}", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                                            }
                                            OrngPillBadge(text = "Play", bgColor = Color(0xFF7CD4FF), contentColor = Color(0xFF111111), useMono = true)
                                        }
                                    }
                                }
                            }

                            cat == LibraryFilterTab.ALBUMS -> {
                                val grouped = sortGroupMapAlphabetically(
                                    filteredTracks.groupBy { it.album }.mapValues { (_, list) -> sortAlbumTracks(list) },
                                    descending = effectiveReverse
                                )
                                PastelGroupOrDrilldown(
                                    grouped = grouped,
                                    selectedKey = selectedGroupKey,
                                    groupViewMode = albumsViewMode,
                                    tracksViewMode = activeTracksViewMode,
                                    isTablet = isTablet,
                                    isLargeTablet = isLargeTablet,
                                    subtitleFor = { list -> "${list.first().artist} · ${list.size} tracks" },
                                    query = query,
                                    currentTrackId = currentTrackId,
                                    lyricsByTrack = lyricsByTrack,
                                    showTrackNumbers = true,
                                    showRawSpecs = showRawSpecs,
                                    selectMode = selectMode,
                                    selectedIds = selectedTrackIds,
                                    onToggleSelect = { id ->
                                        selectedTrackIds = if (selectedTrackIds.contains(id)) selectedTrackIds - id else selectedTrackIds + id
                                    },
                                    onSelectKey = { selectedGroupKey = it },
                                    onPlayTrack = onPlayTrack,
                                    onPlayNext = onPlayNext,
                                    onAddToQueue = onAddToQueue,
                                    onToggleFavorite = onToggleFavorite,
                                    onEditTags = onEditTags,
                                    onDeleteTrack = onDeleteTrack
                                )
                            }

                            isArtistFamily -> {
                                val groupedByArtist = sortGroupMapAlphabetically(
                                    filteredTracks.groupBy { artistFamilyKeyFor(it) }
                                        .mapValues { (_, list) -> sortAlbumTracks(list) },
                                    descending = effectiveReverse
                                )

                                if (selectedGroupKey != null && selectedArtistAlbumKey != null) {
                                    val albumTracks = sortAlbumTracks(
                                        groupedByArtist[selectedGroupKey].orEmpty().filter { it.album == selectedArtistAlbumKey }
                                    )
                                    RenderTracksByViewMode(
                                        tracks = albumTracks,
                                        viewMode = activeTracksViewMode,
                                        isTablet = isTablet,
                                        isLargeTablet = isLargeTablet,
                                        query = query,
                                        currentTrackId = currentTrackId,
                                        lyricsByTrack = lyricsByTrack,
                                        showTrackNumbers = true,
                                        showRawSpecs = showRawSpecs,
                                        selectMode = selectMode,
                                        selectedIds = selectedTrackIds,
                                        onToggleSelect = { id ->
                                            selectedTrackIds = if (selectedTrackIds.contains(id)) selectedTrackIds - id else selectedTrackIds + id
                                        },
                                        onPlayTrack = onPlayTrack,
                                        onPlayNext = onPlayNext,
                                        onAddToQueue = onAddToQueue,
                                        onToggleFavorite = onToggleFavorite,
                                        onEditTags = onEditTags,
                                        onDeleteTrack = onDeleteTrack,
                                        onTriggerSlapStamp = onTriggerSlapStamp
                                    )
                                } else if (selectedGroupKey != null) {
                                    val artistTracks = groupedByArtist[selectedGroupKey].orEmpty()
                                    val artistAlbums = sortGroupMapAlphabetically(
                                        artistTracks.groupBy { it.album.ifBlank { "Singles" } }
                                            .mapValues { (_, list) -> sortAlbumTracks(list) },
                                        descending = false
                                    )

                                    item {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(tokens.palette.surface)
                                                .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OrngPillBadge(
                                                text = "${artistAlbums.size} ALBUMS · ${artistTracks.size} SONGS",
                                                bgColor = Color(0xFFCCFF00),
                                                contentColor = Color(0xFF111111),
                                                useMono = true
                                            )
                                            Spacer(Modifier.weight(1f))
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color(0xFF111111))
                                                    .bouncyClick {
                                                        artistTracks.firstOrNull()?.let { onPlayTrack(it, artistTracks) }
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = "PLAY",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                                    color = Color(0xFFCCFF00)
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color(0xFFFF9DE2))
                                                    .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                                    .bouncyClick {
                                                        val shuf = artistTracks.shuffled()
                                                        shuf.firstOrNull()?.let { onPlayTrack(it, shuf) }
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = "SHUFFLE",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                                    color = Color(0xFF111111)
                                                )
                                            }
                                        }
                                    }

                                    if (artistAlbums.isNotEmpty()) {
                                        item {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "ALBUMS (${artistAlbums.size})",
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontFamily = tokens.monoFont,
                                                        fontWeight = FontWeight.Black,
                                                        letterSpacing = 0.8.sp
                                                    ),
                                                    color = tokens.palette.ink
                                                )
                                                OrngPillBadge(text = "TAP TO OPEN", bgColor = Color(0xFFFFD84D), contentColor = Color(0xFF111111), useMono = true)
                                            }
                                        }
                                        val albumEntries = artistAlbums.entries.toList()
                                        val albumCols = resolveGridColumns(
                                            viewMode = albumsViewMode,
                                            isTablet = isTablet,
                                            isLargeTablet = isLargeTablet
                                        )
                                        if (albumCols == 1) {
                                            items((albumEntries).distinctBy { "art_alb_${it.key}" }, key = { "art_alb_${it.key}" }) { (albName, albList) ->
                                                PastelGroupListRow(
                                                    title = albName,
                                                    subtitle = "${albList.firstOrNull()?.year?.takeIf { it > 0 } ?: "Album"} · ${albList.size} tracks",
                                                    countText = "${albList.size}",
                                                    albumTracks = albList,
                                                    compact = albumsViewMode == "COMPACT",
                                                    isFolderMode = false,
                                                    onOpen = { selectedArtistAlbumKey = albName },
                                                    onPlayAll = { albList.firstOrNull()?.let { onPlayTrack(it, albList) } }
                                                )
                                            }
                                        } else {
                                            val albumRows = albumEntries.chunked(albumCols)
                                            items(albumRows.size, key = { "art_alb_row_${albumCols}_$it" }) { rIdx ->
                                                val rowItems = albumRows[rIdx]
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    rowItems.forEachIndexed { cIdx, (albName, albList) ->
                                                        PastelBentoCard(
                                                            title = albName,
                                                            subtitle = "${albList.size} tracks",
                                                            countText = "${albList.size}",
                                                            albumTracks = albList,
                                                            pastelIndex = rIdx * albumCols + cIdx,
                                                            isFolderMode = false,
                                                            dense = albumCols >= 3,
                                                            onOpen = { selectedArtistAlbumKey = albName },
                                                            onPlayAll = { albList.firstOrNull()?.let { onPlayTrack(it, albList) } },
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                    }
                                                    repeat(albumCols - rowItems.size) { Spacer(Modifier.weight(1f)) }
                                                }
                                            }
                                        }
                                    }

                                    item {
                                        Text(
                                            text = "ALL TRACKS (${artistTracks.size})",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black,
                                                letterSpacing = 0.8.sp
                                            ),
                                            color = tokens.palette.ink,
                                            modifier = Modifier.padding(top = 6.dp)
                                        )
                                    }
                                    RenderTracksByViewMode(
                                        tracks = artistTracks,
                                        viewMode = activeTracksViewMode,
                                        isTablet = isTablet,
                                        isLargeTablet = isLargeTablet,
                                        query = query,
                                        currentTrackId = currentTrackId,
                                        lyricsByTrack = lyricsByTrack,
                                        showTrackNumbers = false,
                                        showRawSpecs = showRawSpecs,
                                        selectMode = selectMode,
                                        selectedIds = selectedTrackIds,
                                        onToggleSelect = { id ->
                                            selectedTrackIds = if (selectedTrackIds.contains(id)) selectedTrackIds - id else selectedTrackIds + id
                                        },
                                        onPlayTrack = onPlayTrack,
                                        onPlayNext = onPlayNext,
                                        onAddToQueue = onAddToQueue,
                                        onToggleFavorite = onToggleFavorite,
                                        onEditTags = onEditTags,
                                        onDeleteTrack = onDeleteTrack,
                                        onTriggerSlapStamp = onTriggerSlapStamp
                                    )
                                } else {
                                    PastelGroupOrDrilldown(
                                        grouped = groupedByArtist,
                                        selectedKey = null,
                                        groupViewMode = artistsViewMode,
                                        tracksViewMode = activeTracksViewMode,
                                        isTablet = isTablet,
                                        isLargeTablet = isLargeTablet,
                                        subtitleFor = { list -> "${list.map { it.album }.distinct().size} albums · ${list.size} tracks" },
                                        query = query,
                                        currentTrackId = currentTrackId,
                                        lyricsByTrack = lyricsByTrack,
                                        isArtistMode = true,
                                        showRawSpecs = showRawSpecs,
                                        selectMode = selectMode,
                                        selectedIds = selectedTrackIds,
                                        onToggleSelect = { id ->
                                            selectedTrackIds = if (selectedTrackIds.contains(id)) selectedTrackIds - id else selectedTrackIds + id
                                        },
                                        onSelectKey = {
                                            selectedGroupKey = it
                                            selectedArtistAlbumKey = null
                                        },
                                        onPlayTrack = onPlayTrack,
                                        onPlayNext = onPlayNext,
                                        onAddToQueue = onAddToQueue,
                                        onToggleFavorite = onToggleFavorite,
                                        onEditTags = onEditTags,
                                        onDeleteTrack = onDeleteTrack
                                    )
                                }
                            }

                            cat == LibraryFilterTab.GENRES -> {
                                val grouped = sortGroupMapAlphabetically(
                                    filteredTracks.groupBy { it.genre },
                                    descending = effectiveReverse
                                )
                                PastelGroupOrDrilldown(
                                    grouped = grouped,
                                    selectedKey = selectedGroupKey,
                                    groupViewMode = genresViewMode,
                                    tracksViewMode = activeTracksViewMode,
                                    isTablet = isTablet,
                                    isLargeTablet = isLargeTablet,
                                    subtitleFor = { list -> "${list.size} tracks · ${formatTotalRuntime(list)}" },
                                    query = query,
                                    currentTrackId = currentTrackId,
                                    lyricsByTrack = lyricsByTrack,
                                    showRawSpecs = showRawSpecs,
                                    selectMode = selectMode,
                                    selectedIds = selectedTrackIds,
                                    onToggleSelect = { id ->
                                        selectedTrackIds = if (selectedTrackIds.contains(id)) selectedTrackIds - id else selectedTrackIds + id
                                    },
                                    onSelectKey = { selectedGroupKey = it },
                                    onPlayTrack = onPlayTrack,
                                    onPlayNext = onPlayNext,
                                    onAddToQueue = onAddToQueue,
                                    onToggleFavorite = onToggleFavorite,
                                    onEditTags = onEditTags,
                                    onDeleteTrack = onDeleteTrack
                                )
                            }

                            cat == LibraryFilterTab.YEARS -> {
                                val grouped = filteredTracks.groupBy { it.year.toString() }.entries
                                    .sortedByDescending { it.key }
                                    .associate { it.key to it.value }
                                PastelGroupOrDrilldown(
                                    grouped = grouped,
                                    selectedKey = selectedGroupKey,
                                    groupViewMode = genresViewMode,
                                    tracksViewMode = activeTracksViewMode,
                                    isTablet = isTablet,
                                    isLargeTablet = isLargeTablet,
                                    subtitleFor = { list -> "${list.size} tracks · ${formatTotalRuntime(list)}" },
                                    query = query,
                                    currentTrackId = currentTrackId,
                                    lyricsByTrack = lyricsByTrack,
                                    showRawSpecs = showRawSpecs,
                                    selectMode = selectMode,
                                    selectedIds = selectedTrackIds,
                                    onToggleSelect = { id ->
                                        selectedTrackIds = if (selectedTrackIds.contains(id)) selectedTrackIds - id else selectedTrackIds + id
                                    },
                                    onSelectKey = { selectedGroupKey = it },
                                    onPlayTrack = onPlayTrack,
                                    onPlayNext = onPlayNext,
                                    onAddToQueue = onAddToQueue,
                                    onToggleFavorite = onToggleFavorite,
                                    onEditTags = onEditTags,
                                    onDeleteTrack = onDeleteTrack
                                )
                            }

                            cat == LibraryFilterTab.FOLDERS || cat == LibraryFilterTab.FOLDERS_HIERARCHY -> {
                                val grouped = sortGroupMapAlphabetically(
                                    filteredTracks.groupBy { it.folderLabel }.mapValues { (_, list) -> sortAlbumTracks(list) },
                                    descending = effectiveReverse
                                )
                                PastelGroupOrDrilldown(
                                    grouped = grouped,
                                    selectedKey = selectedGroupKey,
                                    groupViewMode = foldersViewMode,
                                    tracksViewMode = activeTracksViewMode,
                                    isTablet = isTablet,
                                    isLargeTablet = isLargeTablet,
                                    subtitleFor = { list -> "${list.size} files · ${list.count { it.isHiRes }} Hi-Res" },
                                    query = query,
                                    currentTrackId = currentTrackId,
                                    lyricsByTrack = lyricsByTrack,
                                    isFolderMode = true,
                                    showRawSpecs = showRawSpecs,
                                    selectMode = selectMode,
                                    selectedIds = selectedTrackIds,
                                    onToggleSelect = { id ->
                                        selectedTrackIds = if (selectedTrackIds.contains(id)) selectedTrackIds - id else selectedTrackIds + id
                                    },
                                    onSelectKey = { selectedGroupKey = it },
                                    onBatchTagMoodRequest = { folder -> batchTagFolderTarget = folder },
                                    onPlayTrack = onPlayTrack,
                                    onPlayNext = onPlayNext,
                                    onAddToQueue = onAddToQueue,
                                    onToggleFavorite = onToggleFavorite,
                                    onEditTags = onEditTags,
                                    onDeleteTrack = onDeleteTrack
                                )
                            }

                            else -> {
                                if (currentTrackListForActions.isEmpty()) {
                                    item {
                                        OrngCard(containerColor = tokens.palette.surface2, onClick = onPickFiles) {
                                            Column(
                                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    "Nothing in ${cat.label} Yet",
                                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                                    color = tokens.palette.ink
                                                )
                                                Text(
                                                    "Import audio files or play tracks to populate this category.",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = tokens.palette.inkMuted
                                                )
                                                OrngPillBadge(text = "TAP TO IMPORT FILES", bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF141218), useMono = true)
                                            }
                                        }
                                    }
                                } else {
                                    RenderTracksByViewMode(
                                        tracks = currentTrackListForActions,
                                        viewMode = activeTracksViewMode,
                                        isTablet = isTablet,
                                        isLargeTablet = isLargeTablet,
                                        query = query,
                                        currentTrackId = currentTrackId,
                                        lyricsByTrack = lyricsByTrack,
                                        showTrackNumbers = false,
                                        showRawSpecs = showRawSpecs,
                                        selectMode = selectMode,
                                        selectedIds = selectedTrackIds,
                                        onToggleSelect = { id ->
                                            selectedTrackIds = if (selectedTrackIds.contains(id)) selectedTrackIds - id else selectedTrackIds + id
                                        },
                                        onPlayTrack = onPlayTrack,
                                        onPlayNext = onPlayNext,
                                        onAddToQueue = onAddToQueue,
                                        onToggleFavorite = onToggleFavorite,
                                        onEditTags = onEditTags,
                                        onDeleteTrack = onDeleteTrack,
                                        onTriggerSlapStamp = onTriggerSlapStamp
                                    )
                                }
                            }
                        }
                    }

                    if (fastScrollEntries.size > 1) {
                        FastAlphabetScroller(
                            letters = ('A'..'Z').toList() + '#',
                            availableMap = fastScrollEntries,
                            onJump = { targetIdx ->
                                scope.launch { listState.scrollToItem(targetIdx) }
                            },
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(
                                    top = statusBarTop + 148.dp,
                                    bottom = 148.dp,
                                    end = 2.dp
                                )
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = pinchHudLabel != null,
            enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
            exit = scaleOut() + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = statusBarTop + 56.dp)
        ) {
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF111111))
                    .border(2.4.dp, Color(0xFFCCFF00), RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = pinchHudLabel.orEmpty(),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    ),
                    color = Color(0xFFCCFF00)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    pinchHudSteps.indices.forEach { idx ->
                        Box(
                            modifier = Modifier
                                .size(width = if (idx == pinchHudStepIndex) 16.dp else 6.dp, height = 6.dp)
                                .clip(CircleShape)
                                .background(if (idx == pinchHudStepIndex) Color(0xFFCCFF00) else Color(0xFF3E4254))
                        )
                    }
                }
            }
        }
    }

    if (showSongDetectorDialog) {
        LibrarySongDetectorModal(
            tracks = cleanTracks,
            lyricsByTrack = lyricsByTrack,
            onDismiss = { showSongDetectorDialog = false },
            onPlayLocalTrack = { track, queue ->
                showSongDetectorDialog = false
                onPlayTrack(track, queue)
            },
            onOpenAlbum = { albumName ->
                showSongDetectorDialog = false
                rootShowcaseMode = "CATEGORIES"
                activeIndexTab = "02"
                activeCategory = LibraryFilterTab.ALBUMS
                selectedGroupKey = albumName
                selectedArtistAlbumKey = null
            },
            onOpenArtist = { artistName ->
                showSongDetectorDialog = false
                rootShowcaseMode = "CATEGORIES"
                activeIndexTab = "03"
                activeCategory = LibraryFilterTab.ARTISTS
                selectedGroupKey = artistName
                selectedArtistAlbumKey = null
            },
            onOpenStreamTab = {
                showSongDetectorDialog = false
                onOpenYouTubeMusic()
            }
        )
    }

    if (showStudioToolsSheet) {
        @OptIn(ExperimentalMaterial3Api::class)
        val studioSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        @OptIn(ExperimentalMaterial3Api::class)
        ModalBottomSheet(
            onDismissRequest = { showStudioToolsSheet = false },
            sheetState = studioSheetState,
            sheetMaxWidth = 640.dp,
            containerColor = tokens.palette.bg,
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            dragHandle = null,
            contentWindowInsets = { WindowInsets(0) }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                    .border(
                        width = 2.6.dp,
                        color = tokens.palette.borderColor,
                        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
                    )
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFC7B8FF))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "QUICK MIX & CREATIVE STUDIO",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.6.sp
                            ),
                            color = Color(0xFF111111)
                        )
                        Text(
                            "Auto-DJ · Stream · Creative Export Lab",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                            color = Color(0xFF282534)
                        )
                    }
                    NeoBrutalCircleButton(
                        onClick = { showStudioToolsSheet = false },
                        bgColor = Color(0xFF111111),
                        size = 36.dp
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close studio", tint = Color(0xFFCCFF00), modifier = Modifier.size(18.dp))
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.2.dp)
                        .background(tokens.palette.borderColor)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OrngCard(containerColor = tokens.palette.surface) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "QUICK MIX",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = tokens.palette.ink
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                NeoBrutalOptionPill(
                                    label = "AUTO-DJ MIX",
                                    selected = true,
                                    selectedColor = Color(0xFFCCFF00),
                                    onClick = {
                                        showStudioToolsSheet = false
                                        onSmartAutoDj()
                                        onTriggerSlapStamp("AUTO-DJ MIX!", Color(0xFFCCFF00))
                                    }
                                )
                                NeoBrutalOptionPill(
                                    label = "STREAM",
                                    selected = true,
                                    selectedColor = Color(0xFFFF9DE2),
                                    onClick = {
                                        showStudioToolsSheet = false
                                        onOpenYouTubeMusic()
                                    }
                                )
                                NeoBrutalOptionPill(
                                    label = "SONG DETECTOR",
                                    selected = true,
                                    selectedColor = Color(0xFFC7B8FF),
                                    onClick = {
                                        showStudioToolsSheet = false
                                        showSongDetectorDialog = true
                                    }
                                )
                                NeoBrutalOptionPill(
                                    label = "ANALYTICS",
                                    selected = true,
                                    selectedColor = Color(0xFF7CD4FF),
                                    onClick = {
                                        showStudioToolsSheet = false
                                        onOpenAnalytics()
                                    }
                                )
                            }
                        }
                    }

                    OrngCard(containerColor = tokens.palette.surface) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "CREATIVE EXPORT LAB",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = tokens.palette.ink
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                NeoBrutalOptionPill(
                                    label = "RECEIPT",
                                    selected = true,
                                    selectedColor = Color(0xFFFFD84D),
                                    onClick = {
                                        showStudioToolsSheet = false
                                        onOpenCreativeStudio("RECEIPT")
                                    }
                                )
                                NeoBrutalOptionPill(
                                    label = "STICKERS",
                                    selected = true,
                                    selectedColor = Color(0xFFCCFF00),
                                    onClick = {
                                        showStudioToolsSheet = false
                                        onOpenCreativeStudio("STICKERS")
                                    }
                                )
                                NeoBrutalOptionPill(
                                    label = "RISO",
                                    selected = true,
                                    selectedColor = Color(0xFF7CD4FF),
                                    onClick = {
                                        showStudioToolsSheet = false
                                        onOpenCreativeStudio("RISO")
                                    }
                                )
                                NeoBrutalOptionPill(
                                    label = "MIXTAPE",
                                    selected = true,
                                    selectedColor = Color(0xFFFF9DE2),
                                    onClick = {
                                        showStudioToolsSheet = false
                                        onOpenCreativeStudio("MIXTAPE")
                                    }
                                )
                            }
                        }
                    }
                }
            }
            }
        }
    }

    // zero-CROP full-BLEED LIBRARY OPTIONS MODAL
    if (showListOptionsDialog) {
        BounzeFullBleedDialog(onDismissRequest = { showListOptionsDialog = false }, lightStatusBarIcons = true) {
            OrngBackdrop(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    LibraryModalHeader(
                        title = "LIBRARY OPTIONS",
                        subtitle = "LAYOUT · SORT · CATEGORIES",
                        headerBg = Color(0xFFCCFF00),
                        onClose = { showListOptionsDialog = false }
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(tokens.palette.surface)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "LAYOUT" to "LAYOUT & SORT",
                            "CATEGORIES" to "CATEGORIES",
                            "TOOLS" to "IMPORT & TOOLS"
                        ).forEach { (id, lbl) ->
                            val active = optionsSheetTab == id
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) Color(0xFF111111) else tokens.palette.surface2)
                                    .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                    .bouncyClick { optionsSheetTab = id }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = lbl,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 9.5.sp
                                    ),
                                    color = if (active) Color(0xFFCCFF00) else tokens.palette.ink,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(tokens.palette.borderColor))

                    AnimatedContent(
                        targetState = optionsSheetTab,
                        transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
                        label = "lib_options_tab_anim",
                        modifier = Modifier.weight(1f)
                    ) { activeTab ->
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().brutalElasticOverscroll(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = navBottomInset + 24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            when (activeTab) {
                                "TOOLS" -> {
                                    item {
                                        OrngCard(containerColor = tokens.palette.surface) {
                                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Text(
                                                    "IMPORT & LIBRARY SCANNER",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                                    color = tokens.palette.ink
                                                )
                                                BrutalMechanicalButton(
                                                    onClick = { showListOptionsDialog = false; onPickFiles() },
                                                    containerColor = Color(0xFFCCFF00),
                                                    modifier = Modifier.fillMaxWidth().testTag("menu_import_files"),
                                                    contentPadding = PaddingValues(vertical = 12.dp)
                                                ) {
                                                    Text("IMPORT AUDIO FILES", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                                                }
                                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    BrutalMechanicalButton(
                                                        onClick = { showListOptionsDialog = false; onPickFolder() },
                                                        containerColor = Color(0xFF7CD4FF),
                                                        modifier = Modifier.weight(1f).testTag("menu_sync_folder"),
                                                        contentPadding = PaddingValues(vertical = 11.dp)
                                                    ) {
                                                        Text("SYNC FOLDER", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                                                    }
                                                    BrutalMechanicalButton(
                                                        onClick = {
                                                            showListOptionsDialog = false
                                                            if (hasAudioPermission) onAutoRescan() else onScanDevice()
                                                        },
                                                        containerColor = Color(0xFFFFD84D),
                                                        modifier = Modifier.weight(1f).testTag("menu_scan_device"),
                                                        contentPadding = PaddingValues(vertical = 11.dp)
                                                    ) {
                                                        Text(if (hasAudioPermission) "AUTO-RESCAN" else "SCAN DEVICE", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                                                    }
                                                }
                                                if (cleanTracks.isNotEmpty()) {
                                                    BrutalMechanicalButton(
                                                        onClick = { showListOptionsDialog = false; showSweeperDialog = true },
                                                        containerColor = Color(0xFFFF9DE2),
                                                        modifier = Modifier.fillMaxWidth().testTag("menu_sweep_tags"),
                                                        contentPadding = PaddingValues(vertical = 11.dp)
                                                    ) {
                                                        Text("SWEEP DUPLICATES & MISSING ART", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                "CATEGORIES" -> {
                                    item {
                                        Text(
                                            "TAP TO SHOW/HIDE · ARROWS TO REORDER",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                            color = tokens.palette.inkMuted
                                        )
                                    }
                                    items((orderedMeta).distinctBy { "opt_${it.tab.name}" }, key = { "opt_${it.tab.name}" }) { meta ->
                                        val checked = visibleCategories.isEmpty() || visibleCategories.contains(meta.tab.label)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (checked) tokens.palette.surface else tokens.palette.surface2.copy(alpha = 0.6f))
                                                .border(if (checked) 2.2.dp else 1.4.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                                                .bouncyClick { onToggleCategoryVisibility(meta.tab.label) }
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(if (checked) Color(0xFFCCFF00) else Color.Transparent)
                                                    .border(2.dp, tokens.palette.ink, RoundedCornerShape(6.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (checked) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .background(meta.badgeColor)
                                                    .border(1.6.dp, Color(0xFF111111), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(meta.icon, contentDescription = null, tint = Color(0xFF1A1525), modifier = Modifier.size(16.dp))
                                            }
                                            Text(
                                                text = meta.tab.label,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black),
                                                color = tokens.palette.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (checked) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(30.dp)
                                                        .clip(RoundedCornerShape(7.dp))
                                                        .background(Color(0xFF7CD4FF))
                                                        .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(7.dp))
                                                        .bouncyClick { onMoveCategory(meta.tab.label, -1) },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = Color(0xFF111111), modifier = Modifier.size(15.dp))
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .size(30.dp)
                                                        .clip(RoundedCornerShape(7.dp))
                                                        .background(Color(0xFFFF9DE2))
                                                        .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(7.dp))
                                                        .bouncyClick { onMoveCategory(meta.tab.label, 1) },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = Color(0xFF111111), modifier = Modifier.size(15.dp))
                                                }
                                            }
                                        }
                                    }
                                }

                                else -> {
                                    item {
                                        OrngCard(containerColor = tokens.palette.surface) {
                                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Text(
                                                    "SHOWCASE STYLE",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                                    color = tokens.palette.ink
                                                )
                                                FlowRow(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    listOf(
                                                        "CATEGORIES" to "Categories",
                                                        "SHELVES" to "Shelves",
                                                        "CD_COVERS" to "CD Covers",
                                                        "PHOTO_BOOK" to "Photo Book",
                                                        "VINYL_DECK" to "3D Vinyl Deck"
                                                    ).forEach { (id, lbl) ->
                                                        NeoBrutalOptionPill(
                                                            label = lbl,
                                                            selected = rootShowcaseMode == id,
                                                            selectedColor = Color(0xFFCCFF00),
                                                            onClick = {
                                                                rootShowcaseMode = id
                                                                if (id == "SHELVES") activeIndexTab = "06"
                                                                else if (id == "CATEGORIES") activeIndexTab = "01"
                                                            },
                                                            modifier = Modifier.testTag("lib_mode_$id")
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    item {
                                        OrngCard(containerColor = tokens.palette.surface) {
                                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "VIEW MODES",
                                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                                        color = tokens.palette.ink,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    OrngPillBadge(
                                                        text = "RESET",
                                                        bgColor = Color(0xFFFF9DE2),
                                                        contentColor = Color(0xFF111111),
                                                        useMono = true,
                                                        modifier = Modifier.bouncyClick {
                                                            LibraryZoomContext.entries.forEach { ctx ->
                                                                contextZoomModes[ctx] = ctx.defaultMode
                                                            }
                                                        }
                                                    )
                                                }

                                                LibraryZoomContext.entries.forEach { ctx ->
                                                    val selectedForCtx = contextZoomModes[ctx] ?: ctx.defaultMode
                                                    val isCurrentCtx = ctx == currentZoomContext
                                                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            Text(
                                                                text = ctx.label,
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    fontFamily = tokens.monoFont,
                                                                    fontWeight = FontWeight.Black
                                                                ),
                                                                color = if (isCurrentCtx) tokens.palette.accent else tokens.palette.inkMuted
                                                            )
                                                            if (isCurrentCtx) {
                                                                OrngPillBadge(
                                                                    text = "ACTIVE",
                                                                    bgColor = Color(0xFFCCFF00),
                                                                    contentColor = Color(0xFF111111),
                                                                    useMono = true
                                                                )
                                                            }
                                                        }
                                                        FlowRow(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            ctx.supportedModes.forEach { modeId ->
                                                                NeoBrutalOptionPill(
                                                                    label = viewModeLabel(modeId, isShelfContext = ctx == LibraryZoomContext.SHELVES),
                                                                    selected = selectedForCtx == modeId,
                                                                    selectedColor = Color(0xFF7CD4FF),
                                                                    onClick = { applyZoomMode(ctx, modeId) }
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    item {
                                        OrngCard(containerColor = tokens.palette.surface) {
                                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Text(
                                                    "SORT ORDER & DISPLAY FLAGS",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                                    color = tokens.palette.ink
                                                )
                                                FlowRow(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    listOf(
                                                        "TITLE" to "Title",
                                                        "ARTIST" to "Artist",
                                                        "ALBUM" to "Album",
                                                        "YEAR" to "Year",
                                                        "DURATION" to "Duration",
                                                        "DATE_ADDED" to "Added",
                                                        "RATING" to "Rating",
                                                        "PLAY_COUNT" to "Plays"
                                                    ).forEach { (id, lbl) ->
                                                        NeoBrutalOptionPill(
                                                            label = lbl,
                                                            selected = librarySortOrder == id,
                                                            selectedColor = Color(0xFFFFD84D),
                                                            onClick = { onChangeSortOrder(id, librarySortReversed) }
                                                        )
                                                    }
                                                }
                                                Box(modifier = Modifier.fillMaxWidth().height(1.5.dp).background(tokens.palette.ink.copy(alpha = 0.14f)))
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text("Reverse Sort Order", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink)
                                                    NeoBrutalSwitch(
                                                        checked = librarySortReversed,
                                                        onCheckedChange = { rev -> onChangeSortOrder(librarySortOrder, rev) }
                                                    )
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text("Show Category Counters", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink)
                                                    NeoBrutalSwitch(
                                                        checked = showTrackCounters,
                                                        onCheckedChange = onToggleTrackCounters
                                                    )
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text("Show Technical Specs", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink)
                                                    NeoBrutalSwitch(
                                                        checked = showRawSpecs,
                                                        onCheckedChange = { showRawSpecs = it }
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
            }
        }
    }

    // zero-CROP full-BLEED LIBRARY SWEEPER MODAL
    if (showSweeperDialog) {
        val duplicateGroups = remember(cleanTracks) {
            cleanTracks.groupBy { "${it.title.trim().lowercase(Locale.US)}::${it.artist.trim().lowercase(Locale.US)}" }
                .values
                .filter { it.size > 1 }
        }
        val missingArt = remember(cleanTracks) { cleanTracks.filter { it.artUri.isNullOrBlank() } }
        val untagged = remember(cleanTracks) {
            cleanTracks.filter {
                it.genre.isBlank() || it.genre.equals("Unknown", ignoreCase = true) ||
                    it.artist.equals("Unknown Artist", ignoreCase = true)
            }
        }
        val missingLyricsCount = remember(cleanTracks, lyricsByTrack) {
            cleanTracks.count { lyricsByTrack[it.id]?.lrcText.isNullOrBlank() }
        }
        BounzeFullBleedDialog(onDismissRequest = { showSweeperDialog = false }, lightStatusBarIcons = true) {
            OrngBackdrop(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    LibraryModalHeader(
                        title = "LIBRARY SWEEPER",
                        subtitle = "${duplicateGroups.size} DUPES · ${missingArt.size} NO ART · ${untagged.size} UNTAGGED · $missingLyricsCount NO LRC",
                        headerBg = Color(0xFFFF9DE2),
                        onClose = { showSweeperDialog = false }
                    )
                    LazyColumn(
                        modifier = Modifier.weight(1f).brutalElasticOverscroll(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = navBottomInset + 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (missingArt.isEmpty() && untagged.isEmpty() && duplicateGroups.isEmpty()) {
                            item {
                                OrngCard(containerColor = Color(0xFFCCFF00)) {
                                    Text(
                                        text = "Your offline library is spotless | zero duplicates and every track has cover art & tags!",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF111111),
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            if (duplicateGroups.isNotEmpty()) {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("DUPLICATE TRACKS", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.ink)
                                        OrngPillBadge(
                                            text = "REMOVE EXTRAS",
                                            bgColor = Color(0xFFFF6B6B),
                                            contentColor = Color(0xFF111111),
                                            useMono = true,
                                            modifier = Modifier.bouncyClick {
                                                duplicateGroups.forEach { grp ->
                                                    grp.drop(1).forEach { extra -> onDeleteTrack(extra) }
                                                }
                                                onTriggerSlapStamp("DEDUPED!", Color(0xFFCCFF00))
                                            }
                                        )
                                    }
                                }
                                items(duplicateGroups.take(12)) { grp ->
                                    val lead = grp.first()
                                    OrngCard(onClick = { showSweeperDialog = false; onEditTags(lead) }) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(lead.title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("${lead.artist} · ${grp.size} copies", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                                            }
                                            OrngPillBadge(text = "INSPECT", useMono = true, bgColor = Color(0xFFFFD84D), contentColor = Color(0xFF111111))
                                        }
                                    }
                                }
                            }
                            val needsFix = (missingArt + untagged).distinctBy { it.id }
                            if (needsFix.isNotEmpty()) {
                                item {
                                    Text("MISSING ART OR GENRE (TAP TO FIX)", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.ink)
                                }
                                items((needsFix.take(24)).distinctBy { "fix_${it.id}" }, key = { "fix_${it.id}" }) { tr ->
                                    OrngCard(onClick = { showSweeperDialog = false; onEditTags(tr) }) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(tr.title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(
                                                    "${tr.artist} · ${if (tr.artUri.isNullOrBlank()) "Missing Art" else "Missing Genre"}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = tokens.palette.inkMuted
                                                )
                                            }
                                            OrngPillBadge(text = "FIX TAGS", useMono = true, bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF111111))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // zero-CROP full-BLEED ADD TO PLAYLIST PICKER
    if (showBatchPlaylistPicker) {
        BounzeFullBleedDialog(onDismissRequest = { showBatchPlaylistPicker = false }, lightStatusBarIcons = true) {
            OrngBackdrop(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    LibraryModalHeader(
                        title = "ADD TO PLAYLIST",
                        subtitle = "${selectedTrackIds.size} SELECTED TRACKS",
                        headerBg = Color(0xFFCCFF00),
                        onClose = { showBatchPlaylistPicker = false }
                    )
                    LazyColumn(
                        modifier = Modifier.weight(1f).brutalElasticOverscroll(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = navBottomInset + 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            BrutalMechanicalButton(
                                onClick = {
                                    showBatchPlaylistPicker = false
                                    showCreatePlaylistDialog = true
                                },
                                containerColor = Color(0xFFFFD84D),
                                modifier = Modifier.fillMaxWidth().height(50.dp)
                            ) {
                                Text("CREATE NEW PLAYLIST MIX", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                            }
                        }
                        if (playlists.isEmpty()) {
                            item {
                                Text("No playlists yet | create a new mix above!", style = MaterialTheme.typography.bodyMedium, color = tokens.palette.inkMuted)
                            }
                        } else {
                            items((playlists).distinctBy { "pick_pl_${it.id}" }, key = { "pick_pl_${it.id}" }) { pl ->
                                OrngCard(onClick = {
                                    onAddTracksToPlaylist(pl.id, selectedTrackIds.toList())
                                    showBatchPlaylistPicker = false
                                    selectMode = false
                                    selectedTrackIds = emptySet()
                                }) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(pl.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink)
                                        OrngPillBadge(text = "ADD", bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF111111), useMono = true)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    inspectedItem?.let { item ->
        val albumTracks = sortAlbumTracks(cleanTracks.filter { it.album == item.title })
        ShelfInspectionModal(
            item = item,
            albumTracks = albumTracks,
            shelves = shelves,
            onDismiss = { inspectedItem = null },
            onPlayAlbum = { startTrack ->
                val lead = startTrack ?: albumTracks.firstOrNull()
                if (lead != null) onPlayTrack(lead, albumTracks)
                inspectedItem = null
            },
            onMoveToShelf = { targetShelfId ->
                onMoveShelfItem(item, targetShelfId)
                inspectedItem = null
            }
        )
    }

    // zero-CROP full-BLEED NEW PLAYLIST MIX MODAL
    if (showCreatePlaylistDialog) {
        var newName by remember { mutableStateOf("") }
        var selectedIds by remember { mutableStateOf(selectedTrackIds) }
        BounzeFullBleedDialog(onDismissRequest = { showCreatePlaylistDialog = false }, lightStatusBarIcons = true) {
            OrngBackdrop(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize().imePadding()) {
                    LibraryModalHeader(
                        title = "NEW PLAYLIST MIX",
                        subtitle = "${selectedIds.size} TRACKS SELECTED",
                        headerBg = Color(0xFFFFD84D),
                        onClose = { showCreatePlaylistDialog = false }
                    )
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.palette.surface)
                                .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            if (newName.isEmpty()) {
                                Text("Enter playlist name...", style = MaterialTheme.typography.bodyMedium, color = tokens.palette.inkMuted)
                            }
                            BasicTextField(
                                value = newName,
                                onValueChange = { newName = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = tokens.palette.ink, fontWeight = FontWeight.Black),
                                cursorBrush = SolidColor(tokens.palette.accent),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        BrutalMechanicalButton(
                            onClick = {
                                val chosen = if (selectedIds.isEmpty()) cleanTracks.take(3).map { it.id } else selectedIds.toList()
                                onCreatePlaylist(newName.ifBlank { "My BOUNZE! Mix" }, chosen, false, "")
                                showCreatePlaylistDialog = false
                                selectMode = false
                                selectedTrackIds = emptySet()
                            },
                            containerColor = Color(0xFFCCFF00),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("SAVE PLAYLIST", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                        }
                    }
                    LazyColumn(
                        modifier = Modifier.weight(1f).brutalElasticOverscroll(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = navBottomInset + 24.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items((cleanTracks).distinctBy { "cpl_${it.id}" }, key = { "cpl_${it.id}" }) { t ->
                            val picked = selectedIds.contains(t.id)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (picked) Color(0xFFCCFF00) else tokens.palette.surface)
                                    .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                    .clickable { selectedIds = if (picked) selectedIds - t.id else selectedIds + t.id }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OrngPillBadge(text = if (picked) "IN" else "+", bgColor = if (picked) Color(0xFF111111) else tokens.palette.surface2, contentColor = if (picked) Color(0xFFCCFF00) else tokens.palette.ink, useMono = true)
                                Text(t.title, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (picked) Color(0xFF111111) else tokens.palette.ink, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    batchTagFolderTarget?.let { folder ->
        val moodOptions = listOf("Cozy", "Focus", "Dreamy", "Hype", "Midnight", "Retro", "Workout", "Chill")
        BounzeFullBleedDialog(onDismissRequest = { batchTagFolderTarget = null }, compactCardMaxWidth = 500.dp) {
            OrngBackdrop(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    LibraryModalHeader(
                        title = "BATCH TAG FOLDER",
                        subtitle = folder.uppercase(Locale.US),
                        headerBg = Color(0xFF7CD4FF),
                        onClose = { batchTagFolderTarget = null }
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .navigationBarsPadding()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Tap a mood badge to tag every track in this folder:", style = MaterialTheme.typography.bodyMedium, color = tokens.palette.ink)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            moodOptions.forEach { mood ->
                                NeoBrutalOptionPill(
                                    label = "+ $mood",
                                    selected = true,
                                    selectedColor = Color(0xFFCCFF00),
                                    onClick = {
                                        onBatchTagMood(folder, mood)
                                        batchTagFolderTarget = null
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-Bleed Neo-Brutalist Song Detector Modal:
 * Accessible from Quick Mix & Creative Studio; listens via Android `SpeechRecognizer`
 * or manual lyric input and matches against Offline Library + Online Stream Catalog.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LibrarySongDetectorModal(
    tracks: List<TrackEntity>,
    lyricsByTrack: Map<String, LyricsEntity>,
    onDismiss: () -> Unit,
    onPlayLocalTrack: (TrackEntity, List<TrackEntity>) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenStreamTab: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var isListening by remember { mutableStateOf(false) }
    var heardPhrase by remember { mutableStateOf("") }
    var statusLabel by remember { mutableStateOf("TAP LISTEN TO DETECT PLAYING SONG") }
    var onlineMatches by remember { mutableStateOf<List<YtMusicItem>>(emptyList()) }
    var searchingOnline by remember { mutableStateOf(false) }

    val speechRecognizer = remember(context) {
        runCatching {
            if (SpeechRecognizer.isRecognitionAvailable(context)) {
                SpeechRecognizer.createSpeechRecognizer(context)
            } else null
        }.getOrNull()
    }

    DisposableEffect(speechRecognizer) {
        onDispose {
            runCatching {
                speechRecognizer?.stopListening()
                speechRecognizer?.destroy()
            }
        }
    }

    fun startListening() {
        val sr = speechRecognizer ?: run {
            statusLabel = "Speech recognizer unavailable | type a lyric below"
            return
        }
        isListening = true
        statusLabel = "LISTENING TO VOCALS / MUSIC..."
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                statusLabel = "MIC ARMED | SING OR HOLD NEAR SPEAKER..."
            }
            override fun onBeginningOfSpeech() {
                statusLabel = "CAPTURING VOCALS..."
            }
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                statusLabel = "MATCHING SONG..."
            }
            override fun onError(error: Int) {
                isListening = false
                statusLabel = when (error) {
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Grant microphone permission to detect songs"
                    SpeechRecognizer.ERROR_NO_MATCH -> "No clear vocals heard | tap Listen to retry"
                    else -> "Listening interrupted | tap Listen or type lyrics below"
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!partial.isNullOrBlank()) {
                    heardPhrase = partial
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
            override fun onResults(results: Bundle?) {
                isListening = false
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim()
                if (!spoken.isNullOrBlank()) {
                    heardPhrase = spoken
                    statusLabel = "DETECTED: \"$spoken\""
                } else {
                    statusLabel = "Could not transcribe | try closer to speaker"
                }
            }
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        runCatching { sr.startListening(intent) }.onFailure {
            isListening = false
            statusLabel = "Grant microphone permission to detect songs"
        }
    }

    fun stopListening() {
        isListening = false
        runCatching { speechRecognizer?.stopListening() }
    }

    LaunchedEffect(heardPhrase) {
        val clean = heardPhrase.trim()
        if (clean.length < 3) {
            onlineMatches = emptyList()
            return@LaunchedEffect
        }
        delay(350L)
        searchingOnline = true
        onlineMatches = runCatching {
            YouTubeMusicService.searchMusic(clean, videosOnly = false).take(6)
        }.getOrDefault(emptyList())
        searchingOnline = false
    }

    val localMatches = remember(heardPhrase, tracks, lyricsByTrack) {
        val q = heardPhrase.trim().lowercase(Locale.US)
        if (q.length < 2) emptyList()
        else {
            val qTokens = q.split(Regex("\\s+")).filter { it.length >= 2 }
            tracks.mapNotNull { t ->
                val titleLow = t.title.lowercase(Locale.US)
                val artistLow = t.artist.lowercase(Locale.US)
                val lrcLow = lyricsByTrack[t.id]?.lrcText?.lowercase(Locale.US).orEmpty()
                var score = 0
                if (titleLow.contains(q)) score += 60
                if (artistLow.contains(q)) score += 45
                if (lrcLow.contains(q)) score += 70
                for (tok in qTokens) {
                    if (titleLow.contains(tok)) score += 18
                    if (artistLow.contains(tok)) score += 14
                    if (lrcLow.contains(tok)) score += 20
                }
                if (score >= 18) (t to score.coerceAtMost(99)) else null
            }
                .sortedByDescending { it.second }
                .take(8)
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "detectorPulse")
    val barA by pulseTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = if (isListening) 1f else 0.30f,
        animationSpec = infiniteRepeatable(tween(340, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "dA"
    )
    val barB by pulseTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = if (isListening) 0.20f else 0.35f,
        animationSpec = infiniteRepeatable(tween(460, easing = LinearEasing), RepeatMode.Reverse),
        label = "dB"
    )

    BounzeFullBleedDialog(onDismissRequest = { stopListening(); onDismiss() }, lightStatusBarIcons = true) {
        OrngBackdrop(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize().imePadding()) {
                LibraryModalHeader(
                    title = "SONG DETECTOR",
                    subtitle = "VOCAL & LYRIC RECOGNIZER",
                    headerBg = Color(0xFFC7B8FF),
                    onClose = { stopListening(); onDismiss() }
                )
                LazyColumn(
                    modifier = Modifier.weight(1f).brutalElasticOverscroll(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = navBottomInset + 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        OrngCard(containerColor = Color(0xFF14151E)) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.height(26.dp),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    listOf(barA, barB, barA, barB, barA).forEach { lvl ->
                                        Box(
                                            modifier = Modifier
                                                .width(6.dp)
                                                .fillMaxHeight(lvl)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(Color(0xFFCCFF00))
                                        )
                                    }
                                }
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = Color(0xFFCCFF00),
                                    textAlign = TextAlign.Center
                                )
                                BrutalMechanicalButton(
                                    onClick = { if (isListening) stopListening() else startListening() },
                                    containerColor = if (isListening) Color(0xFFFF6B6B) else Color(0xFFCCFF00),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(
                                            imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                            contentDescription = null,
                                            tint = Color(0xFF111111)
                                        )
                                        Text(
                                            text = if (isListening) "STOP LISTENING" else "LISTEN & IDENTIFY SONG",
                                            style = MaterialTheme.typography.labelLarge.copy(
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

                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.palette.surface)
                                .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 11.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = tokens.palette.accent)
                                Box(modifier = Modifier.weight(1f)) {
                                    if (heardPhrase.isEmpty()) {
                                        Text("Or type heard lyrics / title...", style = MaterialTheme.typography.bodyMedium, color = tokens.palette.inkMuted)
                                    }
                                    BasicTextField(
                                        value = heardPhrase,
                                        onValueChange = { heardPhrase = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = tokens.palette.ink, fontWeight = FontWeight.Bold),
                                        cursorBrush = SolidColor(tokens.palette.accent),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (heardPhrase.isNotEmpty()) {
                                    Icon(
                                        Icons.Rounded.Clear,
                                        contentDescription = "Clear",
                                        tint = tokens.palette.ink,
                                        modifier = Modifier.size(18.dp).clickable { heardPhrase = "" }
                                    )
                                }
                            }
                        }
                    }

                    if (localMatches.isNotEmpty()) {
                        item {
                            Text(
                                "OFFLINE LIBRARY MATCHES (${localMatches.size})",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = tokens.palette.ink
                            )
                        }
                        items((localMatches).distinctBy { "det_loc_${it.first.id}" }, key = { "det_loc_${it.first.id}" }) { (track, confidence) ->
                            OrngCard(
                                containerColor = tokens.palette.surface,
                                onClick = { onPlayLocalTrack(track, tracks) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    GenerativeAlbumCover(track = track, size = 46.dp, cornerRadius = 8.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(track.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${track.artist} · ${track.album}", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                                            OrngPillBadge(text = "$confidence% MATCH", bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF111111), useMono = true)
                                            OrngPillBadge(
                                                text = "ALBUM",
                                                bgColor = Color(0xFFFFD84D),
                                                contentColor = Color(0xFF111111),
                                                useMono = true,
                                                modifier = Modifier.clickable { onOpenAlbum(track.album) }
                                            )
                                            OrngPillBadge(
                                                text = "ARTIST",
                                                bgColor = Color(0xFFC7B8FF),
                                                contentColor = Color(0xFF111111),
                                                useMono = true,
                                                modifier = Modifier.clickable { onOpenArtist(track.artist) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (searchingOnline) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = tokens.palette.accent)
                                Spacer(Modifier.width(8.dp))
                                Text("Searching online stream catalog...", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                            }
                        }
                    } else if (onlineMatches.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "ONLINE STREAM MATCHES (${onlineMatches.size})",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = tokens.palette.ink
                                )
                                OrngPillBadge(
                                    text = "OPEN STREAM",
                                    bgColor = Color(0xFF7CD4FF),
                                    contentColor = Color(0xFF111111),
                                    useMono = true,
                                    modifier = Modifier.clickable { onOpenStreamTab() }
                                )
                            }
                        }
                        items((onlineMatches).distinctBy { "det_on_${it.videoId}" }, key = { "det_on_${it.videoId}" }) { item ->
                            OrngCard(containerColor = tokens.palette.surface2, onClick = onOpenStreamTab) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${item.artist} · ${item.album}", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    OrngPillBadge(text = "STREAM", bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF111111), useMono = true)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun categoryCountFor(
    tab: LibraryFilterTab,
    tracks: List<TrackEntity>,
    playlists: List<PlaylistEntity>,
    shelfItems: List<ShelfItemEntity>
): Int = when (tab) {
    LibraryFilterTab.ALL_SONGS -> tracks.size
    LibraryFilterTab.FOLDERS, LibraryFilterTab.FOLDERS_HIERARCHY -> tracks.map { it.folderLabel }.distinct().size
    LibraryFilterTab.ALBUMS -> tracks.map { it.album }.distinct().size
    LibraryFilterTab.ARTISTS, LibraryFilterTab.ALBUMS_BY_ARTIST -> tracks.map { it.artist }.distinct().size
    LibraryFilterTab.ALBUM_ARTISTS -> tracks.map { it.albumArtist.ifBlank { it.artist } }.distinct().size
    LibraryFilterTab.GENRES -> tracks.map { it.genre }.distinct().size
    LibraryFilterTab.YEARS -> tracks.map { it.year }.distinct().size
    LibraryFilterTab.COMPOSERS -> tracks.map { it.composer.ifBlank { it.artist } }.distinct().size
    LibraryFilterTab.PLAYLISTS -> playlists.size + 5
    LibraryFilterTab.RECENT_PLAYED -> tracks.count { it.playCount > 0 || it.lastPlayedAt > 0 }
    LibraryFilterTab.RECENT_ADDED -> tracks.size
    LibraryFilterTab.TOP_RATED -> tracks.count { it.rating >= 4 || it.isFavorite }
    LibraryFilterTab.MOST_PLAYED -> tracks.count { it.playCount > 0 }
    LibraryFilterTab.LOW_RATED -> tracks.count { it.rating in 1..2 }
    LibraryFilterTab.BOOKMARKS -> tracks.count { it.moodTags.isNotBlank() }
    LibraryFilterTab.SHELVES -> shelfItems.size
    LibraryFilterTab.FAVORITES -> tracks.count { it.isFavorite }
}

private fun LazyListScope.RenderTracksByViewMode(
    tracks: List<TrackEntity>,
    viewMode: String,
    isTablet: Boolean,
    isLargeTablet: Boolean,
    query: String,
    currentTrackId: String?,
    lyricsByTrack: Map<String, LyricsEntity>,
    showTrackNumbers: Boolean,
    showRawSpecs: Boolean,
    selectMode: Boolean,
    selectedIds: Set<String>,
    onToggleSelect: (String) -> Unit,
    onPlayTrack: (TrackEntity, List<TrackEntity>?) -> Unit,
    onPlayNext: (TrackEntity) -> Unit,
    onAddToQueue: (TrackEntity) -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit,
    onEditTags: (TrackEntity) -> Unit,
    onDeleteTrack: (TrackEntity) -> Unit,
    onTriggerSlapStamp: (String, Color) -> Unit = { _, _ -> }
) {
    val cols = resolveGridColumns(viewMode, isTablet, isLargeTablet)
    if (cols == 1) {
        itemsIndexed(tracks, key = { _, t -> t.id }) { idx, track ->
            val hasLrc = lyricsByTrack[track.id]?.lrcText?.isNotBlank() == true
            TrackRowCard(
                track = track,
                query = query,
                isCurrent = track.id == currentTrackId,
                hasSyncedLyrics = hasLrc,
                compact = viewMode == "COMPACT",
                selectMode = selectMode,
                isSelected = selectedIds.contains(track.id),
                showRawSpecs = showRawSpecs,
                trackNumberLabel = if (showTrackNumbers) (idx + 1).toString().padStart(2, '0') else null,
                onToggleSelect = { onToggleSelect(track.id) },
                onPlay = { onPlayTrack(track, tracks) },
                onPlayNext = {
                    onPlayNext(track)
                    onTriggerSlapStamp("PLAY NEXT!", Color(0xFF7CD4FF))
                },
                onAddToQueue = {
                    onAddToQueue(track)
                    onTriggerSlapStamp("QUEUED!", Color(0xFFCCFF00))
                },
                onToggleFavorite = {
                    onToggleFavorite(track)
                    onTriggerSlapStamp(if (track.isFavorite) "UNLIKED" else "LIKED!", Color(0xFFFF9DE2))
                },
                onEditTags = { onEditTags(track) },
                onDeleteTrack = { onDeleteTrack(track) }
            )
        }
    } else {
        val rows = tracks.chunked(cols)
        items(rows.size, key = { "trk_grid_row_${cols}_$it" }) { rIdx ->
            val rowItems = rows[rIdx]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { track ->
                    TrackGridTile(
                        track = track,
                        isCurrent = track.id == currentTrackId,
                        dense = cols >= 5 || (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 600 && cols >= 3),
                        selectMode = selectMode,
                        isSelected = selectedIds.contains(track.id),
                        onToggleSelect = { onToggleSelect(track.id) },
                        onPlay = { onPlayTrack(track, tracks) },
                        onEditTags = { onEditTags(track) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(cols - rowItems.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TrackGridTile(
    track: TrackEntity,
    isCurrent: Boolean,
    dense: Boolean,
    selectMode: Boolean,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
    onPlay: () -> Unit,
    onEditTags: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    OrngCard(
        containerColor = if (isCurrent) Color(0xFFCCFF00) else tokens.palette.surface,
        modifier = modifier.combinedClickable(
            onClick = { if (selectMode) onToggleSelect() else onPlay() },
            onLongClick = onEditTags
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(if (dense) 6.dp else 9.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
                GenerativeAlbumCover(
                    track = track,
                    size = if (dense) 90.dp else 130.dp,
                    cornerRadius = 8.dp,
                    modifier = Modifier.fillMaxSize()
                )
                if (selectMode && isSelected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFCCFF00))
                            .border(1.8.dp, Color(0xFF111111), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(14.dp))
                    }
                }
            }
            Text(
                text = track.title,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black,
                    fontSize = if (dense) 10.sp else 12.sp
                ),
                color = if (isCurrent) Color(0xFF111111) else tokens.palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artist,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = if (dense) 8.5.sp else 10.sp),
                color = if (isCurrent) Color(0xFF282433) else tokens.palette.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PowerampCategoryRow(
    meta: PowerampCatMeta,
    count: Int,
    compact: Boolean = false,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    OrngCard(
        onClick = onClick,
        modifier = Modifier.testTag("lib_cat_${meta.tab.name.lowercase(Locale.US)}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = if (compact) 6.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 32.dp else 42.dp)
                    .clip(CircleShape)
                    .background(meta.badgeColor)
                    .border(2.dp, Color(0xFF111111), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(meta.icon, contentDescription = null, tint = Color(0xFF1A1525), modifier = Modifier.size(if (compact) 16.dp else 21.dp))
            }
            Text(
                text = meta.tab.label,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (compact) 14.sp else 16.sp
                ),
                color = tokens.palette.ink,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (count >= 0) {
                OrngPillBadge(
                    text = count.toString(),
                    useMono = true,
                    bgColor = tokens.palette.surface2
                )
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = tokens.palette.inkMuted)
        }
    }
}

@Composable
private fun PowerampCategoryGridTile(
    meta: PowerampCatMeta,
    count: Int,
    dense: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    OrngCard(
        containerColor = meta.badgeColor,
        onClick = onClick,
        modifier = modifier.testTag("lib_cat_${meta.tab.name.lowercase(Locale.US)}")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(if (dense) 9.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(if (dense) 30.dp else 36.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFFFBF0))
                        .border(1.8.dp, Color(0xFF111111), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(meta.icon, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(if (dense) 16.dp else 19.dp))
                }
                if (count >= 0) {
                    OrngPillBadge(text = count.toString(), bgColor = Color(0xFF111111), contentColor = Color(0xFFCCFF00), useMono = true)
                }
            }
            Text(
                text = meta.tab.label,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black,
                    fontSize = if (dense) 11.sp else 13.5.sp
                ),
                color = Color(0xFF111111),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PowerampActionPill(
    icon: ImageVector,
    label: String,
    bg: Color,
    fg: Color? = null,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val ink = fg ?: AlbumArtPastelExtractor.ensureReadableInk(tokens.palette.ink, bg)
    Row(
        modifier = Modifier
            .height(40.dp)
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(50))
            .bouncyClick { onClick() }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, contentDescription = label, tint = ink, modifier = Modifier.size(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.ExtraBold),
            color = ink,
            maxLines = 1
        )
    }
}

@Composable
private fun FastAlphabetScroller(
    letters: List<Char>,
    availableMap: Map<Char, Int>,
    onJump: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    var activeLetter by remember { mutableStateOf<Char?>(null) }
    var isDragging by remember { mutableStateOf(false) }
    var railHeightPx by remember { mutableIntStateOf(1) }

    // Auto-dismiss magnifying bubble cleanly after tap so it never gets stuck on screen
    LaunchedEffect(activeLetter, isDragging) {
        if (activeLetter != null && !isDragging) {
            kotlinx.coroutines.delay(700L)
            activeLetter = null
        }
    }

    Box(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedVisibility(
                visible = activeLetter != null,
                enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)) + fadeIn(),
                exit = scaleOut() + fadeOut()
            ) {
                Box(modifier = Modifier.padding(end = 3.dp, bottom = 3.dp)) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .offset(x = 3.dp, y = 3.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF111111))
                    )
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFFCCFF00))
                            .border(2.5.dp, Color(0xFF111111), RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = activeLetter?.toString().orEmpty(),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = Color(0xFF111111)
                        )
                    }
                }
            }

            // Sleek Neo-Brutalist tactile A–Z pill capsule with crisp ink shadow
            Box(modifier = Modifier.padding(end = 2.dp, bottom = 2.dp)) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 2.dp, y = 2.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.palette.ink.copy(alpha = 0.85f))
                )
                Column(
                    modifier = Modifier
                        .width(24.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.palette.surface.copy(alpha = 0.96f))
                        .border(1.8.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
                        .onSizeChanged { railHeightPx = it.height.coerceAtLeast(1) }
                        .pointerInput(letters, availableMap) {
                            detectVerticalDragGestures(
                                onDragStart = { offset ->
                                    isDragging = true
                                    val frac = (offset.y / railHeightPx.toFloat()).coerceIn(0f, 0.999f)
                                    val idx = (frac * letters.size).toInt().coerceIn(0, letters.lastIndex)
                                    val ch = letters[idx]
                                    activeLetter = ch
                                    availableMap[ch]?.let { target ->
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        onJump(target)
                                    }
                                },
                                onDragEnd = {
                                    isDragging = false
                                    activeLetter = null
                                },
                                onDragCancel = {
                                    isDragging = false
                                    activeLetter = null
                                },
                                onVerticalDrag = { change, _ ->
                                    val frac = (change.position.y / railHeightPx.toFloat()).coerceIn(0f, 0.999f)
                                    val idx = (frac * letters.size).toInt().coerceIn(0, letters.lastIndex)
                                    val ch = letters[idx]
                                    if (activeLetter != ch) {
                                        activeLetter = ch
                                        availableMap[ch]?.let { target ->
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            onJump(target)
                                        }
                                    }
                                }
                            )
                        }
                        .padding(vertical = 6.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    letters.forEach { ch ->
                        val target = availableMap[ch]
                        val selected = activeLetter == ch
                        Box(
                            modifier = Modifier
                                .size(width = 18.dp, height = 13.5.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    when {
                                        selected -> Color(0xFFCCFF00)
                                        else -> Color.Transparent
                                    }
                                )
                                .then(
                                    if (selected) Modifier.border(1.2.dp, Color(0xFF111111), RoundedCornerShape(6.dp))
                                    else Modifier
                                )
                                .clickable(enabled = target != null) {
                                    activeLetter = ch
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    target?.let(onJump)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (target != null || selected) {
                                Text(
                                    text = ch.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontSize = if (selected) 9.5.sp else 8.2.sp,
                                        lineHeight = 9.5.sp,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = if (selected) Color(0xFF111111) else tokens.palette.ink
                                )
                            } else {
                                // Clean minimalist dot for empty letters so available letters pop crisply
                                Box(
                                    modifier = Modifier
                                        .size(2.5.dp)
                                        .clip(CircleShape)
                                        .background(tokens.palette.inkMuted.copy(alpha = 0.28f))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShelfControlsBar(
    shelfStyleId: String,
    spineViewEnabled: Boolean,
    unlockedDecorCount: Int = 0,
    totalDecorCount: Int = 0,
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
    onChangeStyle: (String) -> Unit,
    onToggleSpine: () -> Unit,
    onAutoSort: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    var showSortMenu by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ShelfStyle.entries.forEach { style ->
                NeoBrutalOptionPill(
                    label = style.label,
                    selected = shelfStyleId == style.id,
                    onClick = { onChangeStyle(style.id) }
                )
            }
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BrutalMechanicalButton(
                onClick = onToggleSpine,
                containerColor = if (spineViewEnabled) Color(0xFFCCFF00) else tokens.palette.surface,
                modifier = Modifier.testTag("toggle_spine_view")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = if (spineViewEnabled) Icons.Rounded.ViewModule else Icons.Rounded.ViewColumn,
                        contentDescription = null,
                        tint = if (spineViewEnabled) Color(0xFF111111) else tokens.palette.ink,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = if (spineViewEnabled) "COVER VIEW" else "SPINE VIEW",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = if (spineViewEnabled) Color(0xFF111111) else tokens.palette.ink
                    )
                }
            }
            Box {
                BrutalMechanicalButton(
                    onClick = { showSortMenu = true },
                    containerColor = Color(0xFF7CD4FF)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Sort, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(17.dp))
                        Text(
                            text = "AUTO-SORT",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = Color(0xFF111111)
                        )
                    }
                }
                DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                    listOf("artist" to "Artist", "year" to "Year", "color" to "Color Gradient", "title" to "Title").forEach { (key, label) ->
                        DropdownMenuItem(
                            text = { Text("Sort by $label") },
                            onClick = {
                                onAutoSort(key)
                                showSortMenu = false
                            }
                        )
                    }
                }
            }
            if (totalDecorCount > 0) {
                OrngPillBadge(
                    text = "DECOR $unlockedDecorCount/$totalDecorCount",
                    bgColor = Color(0xFFFFD84D),
                    contentColor = Color(0xFF111111),
                    useMono = true
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.palette.surface)
                .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(16.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text("Filter shelf editions...", style = MaterialTheme.typography.bodySmall, color = tokens.palette.inkMuted)
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall.copy(color = tokens.palette.ink, fontWeight = FontWeight.Bold),
                        cursorBrush = SolidColor(tokens.palette.accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Icon(
                        Icons.Rounded.Clear,
                        contentDescription = "Clear",
                        tint = tokens.palette.ink,
                        modifier = Modifier.size(16.dp).clickable { onSearchQueryChange("") }
                    )
                }
            }
        }
    }
}

@Composable
private fun ShelfLedgeWithBrackets(
    ledgeTop: Color,
    ledgeBottom: Color,
    isDark: Boolean,
    shelfStyleId: String = ShelfStyle.PASTEL_WOOD.id,
    unlockedDecorLabels: List<String> = emptyList()
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        // 3D perspective shelf deck top surface (with subtle depth shadow where books rest + mini decor bookends)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(9.dp)
        ) {
            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                val deckPath = androidx.compose.ui.graphics.Path().apply {
                    moveTo(6.dp.toPx(), 0f)
                    lineTo(size.width - 6.dp.toPx(), 0f)
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(
                    path = deckPath,
                    brush = Brush.verticalGradient(
                        listOf(
                            ledgeTop.copy(alpha = 0.72f),
                            ledgeTop
                        )
                    )
                )
                drawLine(
                    color = Color(0xFF111111),
                    start = androidx.compose.ui.geometry.Offset(6.dp.toPx(), 0f),
                    end = androidx.compose.ui.geometry.Offset(size.width - 6.dp.toPx(), 0f),
                    strokeWidth = 1.6.dp.toPx()
                )
            }
            if (unlockedDecorLabels.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    unlockedDecorLabels.take(3).forEachIndexed { i, _ ->
                        Box(
                            modifier = Modifier
                                .size(width = 12.dp, height = 7.dp)
                                .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                .background(
                                    when (i % 3) {
                                        0 -> Color(0xFFCCFF00)
                                        1 -> Color(0xFFFF9DE2)
                                        else -> Color(0xFF7CD4FF)
                                    }
                                )
                                .border(1.2.dp, Color(0xFF111111), RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                        )
                    }
                }
            }
        }
        // Front beveled fascia plank with procedural wood grain / frosted glass sheen / brutalist rivets
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(17.dp)
                .clip(RoundedCornerShape(bottomStart = 5.dp, bottomEnd = 5.dp, topStart = 2.dp, topEnd = 2.dp))
                .background(Brush.verticalGradient(listOf(ledgeTop, ledgeBottom)))
                .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(bottomStart = 5.dp, bottomEnd = 5.dp, topStart = 2.dp, topEnd = 2.dp))
        ) {
            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    color = Color.White.copy(alpha = 0.36f),
                    size = androidx.compose.ui.geometry.Size(size.width, 3.dp.toPx())
                )
                val isWood = shelfStyleId == ShelfStyle.PASTEL_WOOD.id ||
                    shelfStyleId == ShelfStyle.VINYL_CRATE.id ||
                    shelfStyleId == ShelfStyle.COZY_HUTCH.id
                if (isWood) {
                    for (g in 1..3) {
                        val gy = size.height * (0.28f + g * 0.21f)
                        drawLine(
                            color = Color(0xFF3E2614).copy(alpha = 0.16f),
                            start = androidx.compose.ui.geometry.Offset(8.dp.toPx(), gy),
                            end = androidx.compose.ui.geometry.Offset(size.width - 8.dp.toPx(), gy + (if (g % 2 == 0) 1.dp.toPx() else -1.dp.toPx())),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                } else if (shelfStyleId == ShelfStyle.BRUTAL_GRID.id) {
                    val bolts = listOf(0.08f, 0.34f, 0.66f, 0.92f)
                    bolts.forEach { frac ->
                        drawCircle(
                            color = Color(0xFF111111),
                            radius = 2.4.dp.toPx(),
                            center = androidx.compose.ui.geometry.Offset(size.width * frac, size.height * 0.56f)
                        )
                    }
                }
            }
        }
        // Under-shelf soft drop shadow + heavy support corbels
        Box(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(bottomStart = 5.dp, bottomEnd = 5.dp))
                    .background(Color.Black.copy(alpha = if (isDark) 0.52f else 0.22f))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                repeat(2) {
                    Box(
                        modifier = Modifier
                            .width(14.dp)
                            .height(8.dp)
                            .clip(RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
                            .background(Color(0xFF14151D))
                            .border(1.5.dp, Color(0xFF111111), RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
private fun LazyListScope.RenderLazyShelfCabinet(
    keyPrefix: String,
    shelf: ShelfEntity,
    items: List<ShelfItemEntity>,
    allTracks: List<TrackEntity>,
    searchQuery: String,
    decor: List<ShelfDecorEntity>,
    shelfStyleId: String,
    spineView: Boolean,
    sleevesPerRow: Int = 3,
    currentTrackId: String? = null,
    isPlaying: Boolean = false,
    onInspectItem: (ShelfItemEntity) -> Unit,
    onPlayShelf: (List<TrackEntity>) -> Unit = {},
    onUnlockDecor: (ShelfDecorEntity) -> Unit
) {
    val safePerRow = sleevesPerRow.coerceIn(2, 6)
    val tracksByAlbumArtist = allTracks.groupBy { "${it.album.lowercase(Locale.US)}__${it.artist.lowercase(Locale.US)}" }
    val tracksByAlbum = allTracks.groupBy { it.album }
    val matchedFromItems = items
        .flatMap { item ->
            val key = "${item.title.lowercase(Locale.US)}__${item.artist.lowercase(Locale.US)}"
            sortAlbumTracks(tracksByAlbumArtist[key].orEmpty().ifEmpty { tracksByAlbum[item.title].orEmpty() })
        }
        .distinctBy { it.id }
    val allShelfTracks = when {
        matchedFromItems.isNotEmpty() -> matchedFromItems
        shelf.category.equals("Favorites", ignoreCase = true) -> allTracks.filter { trk ->
            trk.isFavorite && (
                searchQuery.isBlank() ||
                    trk.title.contains(searchQuery, ignoreCase = true) ||
                    trk.artist.contains(searchQuery, ignoreCase = true) ||
                    trk.album.contains(searchQuery, ignoreCase = true)
                )
        }
        shelf.id.startsWith("virtual_all_books") -> allTracks.filter { trk ->
            searchQuery.isBlank() ||
                trk.title.contains(searchQuery, ignoreCase = true) ||
                trk.artist.contains(searchQuery, ignoreCase = true) ||
                trk.album.contains(searchQuery, ignoreCase = true)
        }
        else -> emptyList()
    }

    val perRowCount = if (spineView) (safePerRow * 2).coerceIn(5, 8) else safePerRow
    val bookRows = allShelfTracks.chunked(perRowCount)
    val unlockedDecorNames = decor.filter { it.isUnlocked }.map { it.label }

    // 1. Shelf Cabinet Header
    item(key = "${keyPrefix}_header") {
        val tokens = LocalOrngTokens.current
        val (_, _, _, headerBg) = resolveShelfPalette(shelfStyleId, tokens.palette.surface)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                .background(headerBg)
                .border(
                    2.2.dp,
                    tokens.palette.borderColor,
                    RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = shelf.title.uppercase(Locale.US),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${allShelfTracks.size} BOOKS · ${items.size.coerceAtLeast(allShelfTracks.map { it.album }.distinct().size)} EDITIONS · ${shelf.category.uppercase(Locale.US)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.sp),
                        color = Color(0xFFCCFF00),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (allShelfTracks.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFCCFF00))
                                .border(1.8.dp, Color(0xFF111111), CircleShape)
                                .bouncyClick { onPlayShelf(allShelfTracks) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Play Shelf",
                                tint = Color(0xFF111111),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    OrngPillBadge(
                        text = if (spineView) "SPINE" else "BOOK",
                        useMono = true,
                        bgColor = Color(0xFF7CD4FF),
                        contentColor = Color(0xFF111111)
                    )
                }
            }
        }
    }

    // 2. Empty shelf message OR Interactive 3D Physical Bookcase with Spring Pull-Out & Neighbor Lean Physics
    if (bookRows.isEmpty()) {
        item(key = "${keyPrefix}_empty") {
            val tokens = LocalOrngTokens.current
            val (ledgeTop, ledgeBottom, cabinetBg, _) = resolveShelfPalette(shelfStyleId, tokens.palette.surface)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (tokens.palette.isDark) tokens.palette.surface else cabinetBg)
                    .border(2.2.dp, tokens.palette.borderColor)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BounzeMascotCanvas(
                    mood = BounzyMood.READING_BOOK,
                    modifier = Modifier.size(72.dp),
                    accentColor = Color(0xFFFFD84D)
                )
                Text(
                    text = "No books on this shelf yet. Import or favorite tracks to shelve them here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.palette.inkMuted,
                    textAlign = TextAlign.Center
                )
                ShelfLedgeWithBrackets(
                    ledgeTop = ledgeTop,
                    ledgeBottom = ledgeBottom,
                    isDark = tokens.palette.isDark,
                    shelfStyleId = shelfStyleId,
                    unlockedDecorLabels = unlockedDecorNames
                )
            }
        }
    } else {
        itemsIndexed(
            items = bookRows,
            key = { rowIdx, _ -> "${keyPrefix}_row_$rowIdx" }
        ) { rowIdx, rowTracks ->
            val tokens = LocalOrngTokens.current
            val context = LocalContext.current
            val view = LocalView.current
            val (ledgeTop, ledgeBottom, cabinetBg, _) = resolveShelfPalette(shelfStyleId, tokens.palette.surface)
            // Per-row tactile spring physics state: 1st tap pulls book out & leans neighbors away, 2nd tap spins track!
            var pulledBookIdx by remember(keyPrefix, rowIdx) { mutableStateOf<Int?>(null) }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (tokens.palette.isDark) tokens.palette.surface else cabinetBg)
                    .border(1.8.dp, tokens.palette.borderColor)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                if (spineView) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        val fallbackColors = listOf(
                            Color(0xFFE07A5F), Color(0xFF3D405B), Color(0xFF81B29A),
                            Color(0xFFF2CC8F), Color(0xFF7CD4FF), Color(0xFFFF9DE2),
                            Color(0xFFCCFF00), Color(0xFFC7B8FF)
                        )
                        rowTracks.forEachIndexed { idx, trk ->
                            val isNowPlayingBook = trk.id == currentTrackId
                            val isPulled = pulledBookIdx == idx
                            val safeHash = trk.id.hashCode() and 0x7FFFFFFF
                            val spineBg = runCatching {
                                if (trk.artSeedColorHex.startsWith("#")) Color(android.graphics.Color.parseColor(trk.artSeedColorHex))
                                else fallbackColors[safeHash % fallbackColors.size]
                            }.getOrDefault(fallbackColors[safeHash % fallbackColors.size])
                            val spineInk = AlbumArtPastelExtractor.ensureReadableInk(Color(0xFF111111), spineBg)
                            val durFactor = ((trk.durationMs / 1000L).coerceIn(120L, 420L) - 120L) / 300f
                            val h = (146 + (durFactor * 26f).toInt() + (safeHash % 12)).dp

                            // Real neighbor-cascade lean physics when an adjacent book is pulled out
                            val targetLean = when {
                                isPulled -> 0f
                                pulledBookIdx != null -> {
                                    val dist = idx - (pulledBookIdx ?: idx)
                                    when {
                                        dist == -1 -> -5.2f
                                        dist == 1 -> 5.2f
                                        dist == -2 -> -2.2f
                                        dist == 2 -> 2.2f
                                        else -> 0f
                                    }
                                }
                                idx == rowTracks.lastIndex && rowTracks.size > 3 -> -3.8f
                                else -> ((safeHash % 3) - 1) * 0.7f
                            }
                            val targetLift = when {
                                isPulled -> -18f
                                isNowPlayingBook -> -8f
                                else -> 0f
                            }
                            val animLean by animateFloatAsState(
                                targetValue = targetLean,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                                label = "spine_lean_${trk.id}"
                            )
                            val animLift by animateFloatAsState(
                                targetValue = targetLift,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                                label = "spine_lift_${trk.id}"
                            )
                            val animScale by animateFloatAsState(
                                targetValue = if (isPulled) 1.07f else 1f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                                label = "spine_scale_${trk.id}"
                            )

                            val matchingShelfItem = items.firstOrNull { it.title.equals(trk.album, ignoreCase = true) }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(h)
                                    .graphicsLayer {
                                        cameraDistance = 12f * density
                                        rotationZ = animLean
                                        translationY = animLift
                                        scaleX = animScale
                                        scaleY = animScale
                                        rotationY = if (isPulled) -10f else 0f
                                    }
                                    .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                    .background(spineBg)
                                    .border(
                                        width = if (isPulled || isNowPlayingBook) 2.5.dp else 1.8.dp,
                                        color = if (isNowPlayingBook) Color(0xFFCCFF00) else Color(0xFF111111),
                                        shape = RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)
                                    )
                                    .combinedClickable(
                                        onClick = {
                                            runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                                            if (isPulled) {
                                                pulledBookIdx = null
                                                onPlayShelf(listOf(trk) + allShelfTracks.filter { it.id != trk.id })
                                            } else {
                                                pulledBookIdx = idx
                                            }
                                        },
                                        onLongClick = {
                                            val fallback = matchingShelfItem ?: ShelfItemEntity(
                                                id = "trk_${trk.id}",
                                                shelfId = shelf.id,
                                                albumKey = "${trk.artist.trim().lowercase(Locale.US)}::${trk.album.ifBlank { trk.title }.trim().lowercase(Locale.US)}",
                                                title = trk.album.ifBlank { trk.title },
                                                artist = trk.artist,
                                                seedHex = trk.artSeedColorHex,
                                                accentHex = trk.artAccentColorHex,
                                                year = trk.year,
                                                sortOrder = idx
                                            )
                                            onInspectItem(fallback)
                                        }
                                    )
                            ) {
                                // Ribbed top cream page block bevel
                                androidx.compose.foundation.Canvas(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .fillMaxWidth()
                                        .height(6.dp)
                                ) {
                                    drawRect(Color(0xFFF6EFE0))
                                    for (p in 1..2) {
                                        val py = size.height * (p / 3f)
                                        drawLine(
                                            Color(0xFFD6CBB5),
                                            androidx.compose.ui.geometry.Offset(2f, py),
                                            androidx.compose.ui.geometry.Offset(size.width - 2f, py),
                                            1f
                                        )
                                    }
                                }
                                // Individual track HD album cover medallion on spine
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .padding(top = 10.dp)
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFF14151D))
                                        .border(1.4.dp, Color(0xFF111111), RoundedCornerShape(4.dp))
                                ) {
                                    if (!trk.artUri.isNullOrBlank()) {
                                        AsyncImage(
                                            model = coil.request.ImageRequest.Builder(context)
                                                .data(trk.artUri)
                                                .size(120)
                                                .precision(coil.size.Precision.EXACT)
                                                .crossfade(false)
                                                .build(),
                                            contentDescription = trk.title,
                                            contentScale = ContentScale.Crop,
                                            filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        GenerativeAlbumCover(track = trk, size = 28.dp, cornerRadius = 4.dp)
                                    }
                                }
                                // Full vertical spine title using layout rotation (never clipped to 12 chars!)
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .padding(top = 34.dp, bottom = 18.dp)
                                        .fillMaxHeight(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isPulled) "SPIN ▶ ${trk.title}" else trk.title,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.displayFont,
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = spineInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .layout { measurable, constraints ->
                                                val placeable = measurable.measure(
                                                    constraints.copy(
                                                        minWidth = 0,
                                                        maxWidth = constraints.maxHeight.coerceAtLeast(1),
                                                        minHeight = 0,
                                                        maxHeight = constraints.maxWidth.coerceAtLeast(1)
                                                    )
                                                )
                                                layout(placeable.height, placeable.width) {
                                                    placeable.place(
                                                        x = -(placeable.width - placeable.height) / 2,
                                                        y = (placeable.width - placeable.height) / 2
                                                    )
                                                }
                                            }
                                            .graphicsLayer { rotationZ = -90f }
                                    )
                                }
                                // Embossed gold/ink footer foil band
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 10.dp)
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .background(if (isNowPlayingBook) Color(0xFFCCFF00) else spineInk.copy(alpha = 0.45f))
                                )
                            }
                        }
                        repeat((perRowCount - rowTracks.size).coerceAtLeast(0)) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        val ribbonColors = listOf(
                            Color(0xFFFF595E), Color(0xFFCCFF00), Color(0xFF7CD4FF),
                            Color(0xFFFFD84D), Color(0xFFFF9DE2)
                        )
                        rowTracks.forEachIndexed { idx, trk ->
                            val isNowPlayingBook = trk.id == currentTrackId
                            val isPulled = pulledBookIdx == idx
                            val matchingShelfItem = items.firstOrNull { it.title.equals(trk.album, ignoreCase = true) }
                            val safeHash = trk.id.hashCode() and 0x7FFFFFFF
                            val ribbonColor = if (isNowPlayingBook) Color(0xFFCCFF00) else ribbonColors[safeHash % ribbonColors.size]
                            val spineClothColor = runCatching {
                                if (trk.artSeedColorHex.startsWith("#")) Color(android.graphics.Color.parseColor(trk.artSeedColorHex))
                                else Color(0xFF23273A)
                            }.getOrDefault(Color(0xFF23273A))

                            val targetLean = when {
                                isPulled -> 0f
                                pulledBookIdx != null -> {
                                    val dist = idx - (pulledBookIdx ?: idx)
                                    when {
                                        dist == -1 -> -3.6f
                                        dist == 1 -> 3.6f
                                        else -> 0f
                                    }
                                }
                                else -> 0f
                            }
                            val animLift by animateFloatAsState(
                                targetValue = when {
                                    isPulled -> -14f
                                    isNowPlayingBook -> -6f
                                    else -> 0f
                                },
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                                label = "book_lift_${trk.id}"
                            )
                            val animRotY by animateFloatAsState(
                                targetValue = if (isPulled) -12f else -3f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                                label = "book_roty_${trk.id}"
                            )
                            val animLean by animateFloatAsState(
                                targetValue = targetLean,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                                label = "book_lean_${trk.id}"
                            )
                            val animScale by animateFloatAsState(
                                targetValue = if (isPulled) 1.05f else 1f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                                label = "book_scale_${trk.id}"
                            )

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .graphicsLayer {
                                        cameraDistance = 14f * density
                                        translationY = animLift
                                        rotationY = animRotY
                                        rotationZ = animLean
                                        scaleX = animScale
                                        scaleY = animScale
                                    }
                                    .combinedClickable(
                                        onClick = {
                                            runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                                            if (isPulled) {
                                                pulledBookIdx = null
                                                onPlayShelf(listOf(trk) + allShelfTracks.filter { it.id != trk.id })
                                            } else {
                                                pulledBookIdx = idx
                                            }
                                        },
                                        onLongClick = {
                                            val fallback = matchingShelfItem ?: ShelfItemEntity(
                                                id = "trk_${trk.id}",
                                                shelfId = shelf.id,
                                                albumKey = "${trk.artist.trim().lowercase(Locale.US)}::${trk.album.ifBlank { trk.title }.trim().lowercase(Locale.US)}",
                                                title = trk.album.ifBlank { trk.title },
                                                artist = trk.artist,
                                                seedHex = trk.artSeedColorHex,
                                                accentHex = trk.artAccentColorHex,
                                                year = trk.year,
                                                sortOrder = idx
                                            )
                                            onInspectItem(fallback)
                                        }
                                    ),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // Realistic 3D Hardcover Book (Ribbed Cream Page Edges + Cloth Spine + Individual Track Cover + Silk Bookmark)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(0.74f)
                                        .padding(end = 6.dp, bottom = 4.dp)
                                ) {
                                    // Fore-edge & top cream page stack with fine procedural paper lines
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .offset(x = 6.dp, y = 3.dp)
                                            .clip(RoundedCornerShape(topEnd = 6.dp, bottomEnd = 6.dp, topStart = 2.dp, bottomStart = 2.dp))
                                            .background(Color(0xFFF6EFE0))
                                            .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(topEnd = 6.dp, bottomEnd = 6.dp))
                                    ) {
                                        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                                            val lineX = size.width - 4.dp.toPx()
                                            for (k in 0..2) {
                                                val lx = lineX + k * 1.4.dp.toPx()
                                                drawLine(
                                                    color = Color(0xFFD5C8AE),
                                                    start = androidx.compose.ui.geometry.Offset(lx, 4.dp.toPx()),
                                                    end = androidx.compose.ui.geometry.Offset(lx, size.height - 4.dp.toPx()),
                                                    strokeWidth = 0.8.dp.toPx()
                                                )
                                            }
                                        }
                                    }
                                    // Silk bookmark ribbon hanging below book
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .offset(x = 9.dp, y = 7.dp)
                                            .width(10.dp)
                                            .height(if (isPulled || isNowPlayingBook) 17.dp else 13.dp)
                                            .clip(RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp))
                                            .background(ribbonColor)
                                            .border(1.3.dp, Color(0xFF111111), RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp))
                                    )
                                    // Hardcover front jacket with individual track high-res album art
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 8.dp, bottomEnd = 8.dp))
                                            .background(Color(0xFF181A24))
                                            .border(
                                                width = if (isPulled || isNowPlayingBook) 2.6.dp else 2.1.dp,
                                                color = if (isNowPlayingBook) Color(0xFFCCFF00) else Color(0xFF111111),
                                                shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 8.dp, bottomEnd = 8.dp)
                                            )
                                    ) {
                                        if (!trk.artUri.isNullOrBlank()) {
                                            AsyncImage(
                                                model = coil.request.ImageRequest.Builder(context)
                                                    .data(trk.artUri)
                                                    .size(360)
                                                    .precision(coil.size.Precision.EXACT)
                                                    .crossfade(false)
                                                    .build(),
                                                contentDescription = trk.title,
                                                contentScale = ContentScale.Crop,
                                                filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            GenerativeAlbumCover(
                                                track = trk,
                                                size = 120.dp,
                                                cornerRadius = 4.dp,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        // Embossed hardcover cloth spine binding strip tinted from track palette
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .width(12.dp)
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(
                                                            spineClothColor.copy(alpha = 0.88f),
                                                            Color.White.copy(alpha = 0.24f),
                                                            Color.Black.copy(alpha = 0.36f),
                                                            Color.Transparent
                                                        )
                                                    )
                                                )
                                        )
                                        // Tactile "SPIN" / "PLAYING" badge on pulled or active book
                                        if (isPulled || (isNowPlayingBook && isPlaying)) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(5.dp)
                                                    .clip(RoundedCornerShape(7.dp))
                                                    .background(Color(0xFFCCFF00))
                                                    .border(1.4.dp, Color(0xFF111111), RoundedCornerShape(7.dp))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = if (isPulled) "SPIN ▶" else "LIVE",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = tokens.monoFont,
                                                        fontWeight = FontWeight.Black,
                                                        fontSize = 8.sp
                                                    ),
                                                    color = Color(0xFF111111)
                                                )
                                            }
                                        }
                                        // Crisp dust-jacket footer title plate
                                        Column(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .fillMaxWidth()
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(Color.Transparent, Color(0xEC0D0F18))
                                                    )
                                                )
                                                .padding(start = 11.dp, end = 6.dp, top = 14.dp, bottom = 6.dp)
                                        ) {
                                            Text(
                                                text = trk.title,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = tokens.displayFont,
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 9.5.sp
                                                ),
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = trk.artist,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                                color = Color(0xFFCCFF00),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                // Subtle contact shadow directly beneath each resting book
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.84f)
                                        .height(3.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = if (isPulled) 0.14f else 0.30f))
                                )
                            }
                        }
                        repeat((perRowCount - rowTracks.size).coerceAtLeast(0)) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
                ShelfLedgeWithBrackets(
                    ledgeTop = ledgeTop,
                    ledgeBottom = ledgeBottom,
                    isDark = tokens.palette.isDark,
                    shelfStyleId = shelfStyleId,
                    unlockedDecorLabels = if (rowIdx == 0) unlockedDecorNames else emptyList()
                )
            }
        }
    }

    // 3. Shelf Cabinet Footer + Decor Chips
    item(key = "${keyPrefix}_footer") {
        val tokens = LocalOrngTokens.current
        val (_, _, cabinetBg, _) = resolveShelfPalette(shelfStyleId, tokens.palette.surface)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .clip(RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp))
                .background(if (tokens.palette.isDark) tokens.palette.surface else cabinetBg)
                .border(
                    2.2.dp,
                    tokens.palette.borderColor,
                    RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
                )
                .padding(horizontal = 14.dp, vertical = if (decor.isNotEmpty()) 10.dp else 6.dp)
        ) {
            if (decor.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    decor.forEach { d ->
                        OrngPillBadge(
                            text = if (d.isUnlocked) "ON · ${d.label}" else d.label,
                            modifier = Modifier.clickable { onUnlockDecor(d) },
                            bgColor = if (d.isUnlocked) tokens.palette.accent2 else tokens.palette.surface2
                        )
                    }
                }
            }
        }
    }
}

private fun resolveShelfPalette(shelfStyleId: String, surfaceFallback: Color): List<Color> = when (shelfStyleId) {
    ShelfStyle.BRUTAL_GRID.id -> listOf(Color(0xFFCCFF00), Color(0xFF9AC700), surfaceFallback, Color(0xFF14151D))
    ShelfStyle.PASTEL_WOOD.id -> listOf(Color(0xFFEBD4BD), Color(0xFFC29B74), Color(0xFFFFFAF2), Color(0xFF3E2C1E))
    ShelfStyle.FROSTED_GLASS.id -> listOf(Color(0xFFE0F2FE), Color(0xFF93C5FD), Color(0xFFF5FAFF), Color(0xFF1E3A5F))
    ShelfStyle.ACRYLIC_CD.id -> listOf(Color(0xFFEDE9FE), Color(0xFFC4B5FD), Color(0xFFFAF8FF), Color(0xFF2E1F4D))
    ShelfStyle.VINYL_CRATE.id -> listOf(Color(0xFFD8A87C), Color(0xFF8C5B32), Color(0xFFFBF4EC), Color(0xFF2D1E14))
    else -> listOf(Color(0xFFF1E0D0), Color(0xFFC8A98E), surfaceFallback, Color(0xFF14151D))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShelfInspectionModal(
    item: ShelfItemEntity,
    albumTracks: List<TrackEntity>,
    shelves: List<ShelfEntity>,
    onDismiss: () -> Unit,
    onPlayAlbum: (startTrack: TrackEntity?) -> Unit,
    onMoveToShelf: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var flippedBack by remember { mutableStateOf(false) }
    val lead = albumTracks.firstOrNull()
    val unpacked = remember(lead?.id, lead?.linerNotes, lead?.composer, lead?.producer, lead?.distributor, lead?.isrc) {
        lead?.let { AudioImporter.parseStructuredCredits(it) }
    }

    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = true) {
        OrngBackdrop(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                LibraryModalHeader(
                    title = item.title.uppercase(Locale.US),
                    subtitle = "${item.artist} · ${item.year} · ${albumTracks.size} TRACKS",
                    headerBg = Color(0xFFFFD84D),
                    onClose = onDismiss
                )
                LazyColumn(
                    modifier = Modifier.weight(1f).brutalElasticOverscroll(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = navBottomInset + 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BrutalMechanicalButton(
                                onClick = { onPlayAlbum(null) },
                                containerColor = Color(0xFFCCFF00),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("PLAY EDITION", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                            }
                            BrutalMechanicalButton(
                                onClick = { flippedBack = !flippedBack },
                                containerColor = Color(0xFF7CD4FF),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text(if (flippedBack) "VIEW CREDITS" else "TRACKLIST", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                            }
                        }
                    }
                    item {
                        OrngCard(containerColor = tokens.palette.surface) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (flippedBack) {
                                    albumTracks.forEachIndexed { idx, t ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(tokens.palette.surface2)
                                                .clickable { onPlayAlbum(t) }
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "${idx + 1}. ${t.title}",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                color = tokens.palette.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                formatDurationMs(t.durationMs),
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                                color = tokens.palette.inkMuted
                                            )
                                        }
                                    }
                                } else {
                                    if (!unpacked?.composer.isNullOrBlank()) {
                                        Text("Composer: ${unpacked?.composer}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink)
                                    }
                                    if (!unpacked?.producer.isNullOrBlank()) {
                                        Text("Producer: ${unpacked?.producer}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink)
                                    }
                                    if (!unpacked?.distributor.isNullOrBlank()) {
                                        Text("Label: ${unpacked?.distributor}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink)
                                    }
                                    if (!unpacked?.isrc.isNullOrBlank()) {
                                        Text("ISRC: ${unpacked?.isrc}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = tokens.palette.inkMuted)
                                    }
                                    Text(
                                        unpacked?.userNotes?.ifBlank {
                                            "Collectible physical edition stored in your offline shelf."
                                        } ?: "Collectible physical edition stored in your offline shelf.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = tokens.palette.ink
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Text("MOVE TO SHELF", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.ink)
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            shelves.forEach { s ->
                                NeoBrutalOptionPill(
                                    label = s.title,
                                    selected = s.id == item.shelfId,
                                    selectedColor = Color(0xFFCCFF00),
                                    onClick = { onMoveToShelf(s.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun LazyListScope.PastelGroupOrDrilldown(
    grouped: Map<String, List<TrackEntity>>,
    selectedKey: String?,
    groupViewMode: String,
    tracksViewMode: String,
    isTablet: Boolean,
    isLargeTablet: Boolean,
    subtitleFor: (List<TrackEntity>) -> String,
    query: String,
    currentTrackId: String?,
    lyricsByTrack: Map<String, LyricsEntity>,
    isFolderMode: Boolean = false,
    isArtistMode: Boolean = false,
    showTrackNumbers: Boolean = false,
    showRawSpecs: Boolean = true,
    selectMode: Boolean = false,
    selectedIds: Set<String> = emptySet(),
    onToggleSelect: (String) -> Unit = {},
    onSelectKey: (String) -> Unit,
    onBatchTagMoodRequest: ((String) -> Unit)? = null,
    onPlayTrack: (TrackEntity, List<TrackEntity>?) -> Unit,
    onPlayNext: (TrackEntity) -> Unit,
    onAddToQueue: (TrackEntity) -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit,
    onEditTags: (TrackEntity) -> Unit,
    onDeleteTrack: (TrackEntity) -> Unit = {}
) {
    val activeTracks = if (selectedKey != null) grouped[selectedKey] else null
    if (selectedKey != null && activeTracks != null) {
        if (isFolderMode && onBatchTagMoodRequest != null) {
            item {
                BrutalMechanicalButton(onClick = { onBatchTagMoodRequest(selectedKey) }) {
                    Icon(Icons.Rounded.Label, contentDescription = "Tag Mood", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Batch Tag Folder Mood")
                }
            }
        }
        RenderTracksByViewMode(
            tracks = activeTracks,
            viewMode = tracksViewMode,
            isTablet = isTablet,
            isLargeTablet = isLargeTablet,
            query = query,
            currentTrackId = currentTrackId,
            lyricsByTrack = lyricsByTrack,
            showTrackNumbers = showTrackNumbers,
            showRawSpecs = showRawSpecs,
            selectMode = selectMode,
            selectedIds = selectedIds,
            onToggleSelect = onToggleSelect,
            onPlayTrack = onPlayTrack,
            onPlayNext = onPlayNext,
            onAddToQueue = onAddToQueue,
            onToggleFavorite = onToggleFavorite,
            onEditTags = onEditTags,
            onDeleteTrack = onDeleteTrack
        )
    } else if (grouped.isEmpty()) {
        item {
            val tokens = LocalOrngTokens.current
            OrngCard(containerColor = tokens.palette.surface2) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "No Groups Yet",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                        color = tokens.palette.ink
                    )
                    Text(
                        "Import audio files or folders to browse albums, artists, and folders here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.palette.inkMuted
                    )
                }
            }
        }
    } else {
        val entries = grouped.entries.toList()
        val cols = resolveGridColumns(groupViewMode, isTablet, isLargeTablet)
        if (cols == 1) {
            items((entries).distinctBy { "grp_row_${it.key}" }, key = { "grp_row_${it.key}" }) { (title, list) ->
                PastelGroupListRow(
                    title = title,
                    subtitle = subtitleFor(list),
                    countText = "${list.size}",
                    albumTracks = list,
                    compact = groupViewMode == "COMPACT",
                    isFolderMode = isFolderMode,
                    isArtistMode = isArtistMode,
                    onOpen = { onSelectKey(title) },
                    onPlayAll = { onPlayTrack(list.first(), list) }
                )
            }
        } else {
            val rows = entries.chunked(cols)
            items(rows.size, key = { "grp_grid_${cols}_$it" }) { rowIdx ->
                val rowItems = rows[rowIdx]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEachIndexed { colIdx, (title, list) ->
                        val colorIdx = rowIdx * cols + colIdx
                        PastelBentoCard(
                            title = title,
                            subtitle = subtitleFor(list),
                            countText = "${list.size}",
                            albumTracks = list,
                            pastelIndex = colorIdx,
                            isFolderMode = isFolderMode,
                            isArtistMode = isArtistMode,
                            dense = cols >= 6 || (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 600 && cols >= 3),
                            onOpen = { onSelectKey(title) },
                            onPlayAll = { onPlayTrack(list.first(), list) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(cols - rowItems.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun PastelGroupListRow(
    title: String,
    subtitle: String,
    countText: String,
    albumTracks: List<TrackEntity>,
    compact: Boolean,
    isFolderMode: Boolean,
    isArtistMode: Boolean = false,
    onOpen: () -> Unit,
    onPlayAll: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    OrngCard(onClick = onOpen) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = if (compact) 7.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when {
                isArtistMode -> {
                    LibraryArtistPortraitAvatar(
                        artistName = title,
                        artistTracks = albumTracks,
                        size = if (compact) 40.dp else 52.dp
                    )
                }
                isFolderMode -> {
                    AlbumMultiCoverArtwork(
                        albumTracks = albumTracks,
                        size = if (compact) 38.dp else 50.dp,
                        cornerRadius = 10.dp
                    )
                }
                else -> {
                    AlbumMultiCoverArtwork(
                        albumTracks = albumTracks,
                        size = if (compact) 38.dp else 50.dp,
                        cornerRadius = 10.dp
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = tokens.palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OrngPillBadge(text = countText, bgColor = tokens.palette.surface2, useMono = true)
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFCCFF00))
                    .border(1.8.dp, Color(0xFF111111), CircleShape)
                    .bouncyClick { onPlayAll() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play $title", tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun PastelBentoCard(
    title: String,
    subtitle: String,
    countText: String,
    albumTracks: List<TrackEntity>,
    pastelIndex: Int,
    isFolderMode: Boolean,
    isArtistMode: Boolean = false,
    dense: Boolean = false,
    onOpen: () -> Unit,
    onPlayAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val pastelBg = tokens.folderPastels[pastelIndex % tokens.folderPastels.size]
    val cardInk = AlbumArtPastelExtractor.ensureReadableInk(Color(0xFF141218), pastelBg)
    val bestArtTrack = remember(title, albumTracks) {
        albumTracks.firstOrNull { !it.artUri.isNullOrBlank() } ?: albumTracks.firstOrNull()
    }

    var albumQuickMenu by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        @OptIn(ExperimentalFoundationApi::class)
        OrngCard(
            containerColor = pastelBg,
            modifier = Modifier.combinedClickable(
                onClick = onOpen,
                onLongClick = { albumQuickMenu = true }
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (dense) 6.dp else 9.dp),
                verticalArrangement = Arrangement.spacedBy(if (dense) 5.dp else 8.dp)
            ) {
                // Prominent Full-Bleed Square Album Artwork / Circular Artist Album-Art Showcase
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(if (isArtistMode) 999.dp else if (dense) 10.dp else 14.dp))
                        .background(tokens.palette.surface2)
                        .border(
                            width = if (dense) 1.6.dp else 2.2.dp,
                            color = tokens.palette.borderColor,
                            shape = RoundedCornerShape(if (isArtistMode) 999.dp else if (dense) 10.dp else 14.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (bestArtTrack != null && !bestArtTrack.artUri.isNullOrBlank()) {
                        AsyncImage(
                            model = bestArtTrack.artUri,
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (albumTracks.isNotEmpty()) {
                        AlbumMultiCoverArtwork(
                            albumTracks = albumTracks,
                            size = if (dense) 92.dp else 148.dp,
                            cornerRadius = if (isArtistMode) 999.dp else if (dense) 10.dp else 14.dp,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = if (isArtistMode) Icons.Rounded.Person else Icons.Rounded.Album,
                            contentDescription = null,
                            tint = tokens.palette.inkMuted,
                            modifier = Modifier.size(if (dense) 28.dp else 44.dp)
                        )
                    }

                    // Crisp floating track-count pill top-left (non-dense)
                    if (!dense && !isArtistMode) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(6.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xDD111111))
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = countText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.sp
                                ),
                                color = Color(0xFFCCFF00),
                                maxLines = 1
                            )
                        }
                    }

                    // Crisp floating Neo-Brutal Play button bottom-right for Albums/Folders only
                    // (never overlap Play buttons inside Artist portraits so artist faces stay 100% clean!)
                    if (!isArtistMode) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(if (dense) 5.dp else 8.dp)
                                .size(if (dense) 28.dp else 36.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFCCFF00))
                                .border(2.dp, Color(0xFF111111), CircleShape)
                                .bouncyClick { onPlayAll() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.PlayArrow,
                                contentDescription = "Play $title",
                                tint = Color(0xFF111111),
                                modifier = Modifier.size(if (dense) 16.dp else 20.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalAlignment = if (isArtistMode) Alignment.CenterHorizontally else Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black,
                            fontSize = if (dense) 11.5.sp else 14.sp
                        ),
                        color = cardInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = if (isArtistMode) TextAlign.Center else TextAlign.Start
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = if (dense) 9.sp else 11.sp),
                        color = cardInk.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = if (isArtistMode) TextAlign.Center else TextAlign.Start
                    )
                }
            }
        }
        DropdownMenu(expanded = albumQuickMenu, onDismissRequest = { albumQuickMenu = false }) {
            DropdownMenuItem(
                text = { Text("Play All ($title)") },
                leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null) },
                onClick = { albumQuickMenu = false; onPlayAll() }
            )
            DropdownMenuItem(
                text = { Text("Open Collection") },
                leadingIcon = { Icon(Icons.Rounded.FolderOpen, contentDescription = null) },
                onClick = { albumQuickMenu = false; onOpen() }
            )
        }
    }
}

@Composable
internal fun TrackRowCard(
    track: TrackEntity,
    query: String,
    isCurrent: Boolean,
    hasSyncedLyrics: Boolean,
    compact: Boolean = false,
    selectMode: Boolean = false,
    isSelected: Boolean = false,
    showRawSpecs: Boolean = true,
    trackNumberLabel: String? = null,
    onToggleSelect: () -> Unit = {},
    onPlay: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEditTags: () -> Unit,
    onDeleteTrack: () -> Unit = {}
) {
    val tokens = LocalOrngTokens.current
    var menuOpen by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val rowBg = if (isCurrent) Color(0xFFCCFF00) else tokens.palette.surface
    val rowInk = if (isCurrent) Color(0xFF111111) else tokens.palette.ink
    val rowMuted = if (isCurrent) Color(0xFF282433) else tokens.palette.inkMuted

    @OptIn(ExperimentalFoundationApi::class)
    OrngCard(
        containerColor = rowBg,
        modifier = Modifier.combinedClickable(
            onClick = { if (selectMode) onToggleSelect() else onPlay() },
            onLongClick = { menuOpen = true }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = if (compact) 6.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectMode) {
                Checkbox(checked = isSelected, onCheckedChange = { onToggleSelect() })
                Spacer(Modifier.width(4.dp))
            }
            if (trackNumberLabel != null) {
                Text(
                    text = trackNumberLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = rowMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(26.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            GenerativeAlbumCover(track = track, size = if (compact) 38.dp else 50.dp, cornerRadius = if (compact) 8.dp else 12.dp)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                HighlightedText(
                    text = track.title,
                    query = query,
                    highlightColor = if (isCurrent) Color(0xFFFF3B5C) else tokens.palette.accent,
                    baseColor = rowInk
                )
                Text(
                    text = "${track.artist} · ${track.album}",
                    style = MaterialTheme.typography.labelSmall,
                    color = rowMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!compact) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f, fill = false)) {
                            if (showRawSpecs) {
                                RawTechSpecBadgeRow(track = track, hasSyncedLyrics = hasSyncedLyrics)
                            } else {
                                OrngPillBadge(text = if (track.isHiRes) "Hi-Res · ${track.codec}" else track.codec, useMono = true)
                            }
                        }
                        Text(
                            text = formatDurationMs(track.durationMs),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Bold
                            ),
                            color = rowMuted,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
            if (!compact) {
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (track.isFavorite) {
                            if (isCurrent) Color(0xFFFF3B5C) else tokens.palette.accent
                        } else rowMuted
                    )
                }
            }
            IconButton(
                onClick = { menuOpen = true },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "Track options", tint = rowMuted)
            }
        }
    }

    if (menuOpen) {
        @OptIn(ExperimentalMaterial3Api::class)
        val trackSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        @OptIn(ExperimentalMaterial3Api::class)
        ModalBottomSheet(
            onDismissRequest = { menuOpen = false },
            sheetState = trackSheetState,
            sheetMaxWidth = 620.dp,
            containerColor = tokens.palette.bg,
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            dragHandle = null,
            contentWindowInsets = { WindowInsets(0) }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                    .border(2.6.dp, tokens.palette.borderColor, RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFCCFF00))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GenerativeAlbumCover(track = track, size = 46.dp, cornerRadius = 10.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = Color(0xFF111111),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${track.artist} · ${formatDurationMs(track.durationMs)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                            color = Color(0xFF282433),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    NeoBrutalCircleButton(
                        onClick = { menuOpen = false },
                        bgColor = Color(0xFF111111),
                        size = 36.dp
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color(0xFFCCFF00), modifier = Modifier.size(18.dp))
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.4.dp)
                        .background(Color(0xFF111111))
                )
                val openBounzeDrop = LocalOpenBounzeDrop.current
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    buildList {
                        if (track.isLocalFile && openBounzeDrop != null) {
                            add(Triple("BOUNZE! It (Throw / Share + Tags & LRC)", Icons.Rounded.SendToMobile, Color(0xFFCCFF00)) to {
                                menuOpen = false
                                openBounzeDrop(track)
                            })
                        }
                        add(Triple("Play Next in Queue", Icons.Rounded.PlaylistAdd, Color(0xFFFFD84D)) to { menuOpen = false; onPlayNext() })
                        add(Triple("Add to End of Queue", Icons.Rounded.QueueMusic, Color(0xFF7CD4FF)) to { menuOpen = false; onAddToQueue() })
                        add(
                            Triple(
                                if (track.isFavorite) "Remove from Favorites" else "Add to Favorites",
                                if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                Color(0xFFFF9DE2)
                            ) to { menuOpen = false; onToggleFavorite() }
                        )
                        add(Triple("Edit Tags, Credits & Cover Art", Icons.Rounded.Edit, Color(0xFFFFD84D)) to { menuOpen = false; onEditTags() })
                        add(Triple("Delete Track from Library", Icons.Rounded.Delete, Color(0xFFFF6B6B)) to {
                            menuOpen = false
                            confirmDelete = true
                        })
                    }.forEach { (spec, action) ->
                        val (label, icon, badgeBg) = spec
                        BrutalMechanicalButton(
                            onClick = action,
                            containerColor = tokens.palette.surface,
                            shadowOffset = 3.dp,
                            cornerRadius = 14.dp,
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.CenterStart,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(badgeBg)
                                        .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(icon, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                    color = tokens.palette.ink,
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
    }

    if (confirmDelete) {
        BounzeFullBleedDialog(onDismissRequest = { confirmDelete = false }, compactCardMaxWidth = 480.dp) {
            OrngBackdrop(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    LibraryModalHeader(
                        title = "DELETE TRACK",
                        subtitle = "REMOVE FROM LIBRARY",
                        headerBg = Color(0xFFFF6B6B),
                        onClose = { confirmDelete = false }
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .navigationBarsPadding()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        OrngCard(containerColor = tokens.palette.surface) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(track.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink)
                                Text("Remove \"${track.title}\" by ${track.artist} from your library?", style = MaterialTheme.typography.bodyMedium, color = tokens.palette.inkMuted)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BrutalMechanicalButton(
                                onClick = { confirmDelete = false },
                                containerColor = tokens.palette.surface,
                                modifier = Modifier.weight(1f).height(50.dp)
                            ) {
                                Text("CANCEL", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.ink)
                            }
                            BrutalMechanicalButton(
                                onClick = {
                                    confirmDelete = false
                                    onDeleteTrack()
                                },
                                containerColor = Color(0xFFFF6B6B),
                                modifier = Modifier.weight(1f).height(50.dp)
                            ) {
                                Text("DELETE", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HighlightedText(
    text: String,
    query: String,
    highlightColor: Color,
    baseColor: Color
) {
    val q = query.trim()
    if (q.isEmpty()) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = baseColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        return
    }
    val idx = text.indexOf(q, ignoreCase = true)
    if (idx < 0) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = baseColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        return
    }
    val annotated = buildAnnotatedString {
        append(text.substring(0, idx))
        withStyle(SpanStyle(color = highlightColor, fontWeight = FontWeight.Black)) {
            append(text.substring(idx, idx + q.length))
        }
        append(text.substring(idx + q.length))
    }
    Text(text = annotated, style = MaterialTheme.typography.titleMedium, color = baseColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun CdCoverShowcaseGrid(
    tracks: List<TrackEntity>,
    currentTrackId: String?,
    columns: Int = 2,
    onPlayAlbum: (List<TrackEntity>) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val albumGroups = remember(tracks) {
        tracks.groupBy { it.album.ifBlank { "Singles" } }
            .mapValues { (_, list) -> sortAlbumTracks(list) }
            .entries.sortedBy { it.key.lowercase(Locale.US) }
    }
    if (albumGroups.isEmpty()) {
        OrngCard {
            Text(
                "Import local audio files to display your CD Jewel Cases.",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.palette.inkMuted,
                modifier = Modifier.padding(16.dp)
            )
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        albumGroups.chunked(columns).forEach { rowEntries ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                rowEntries.forEach { (albumName, albumTracks) ->
                    val lead = albumTracks.first()
                    val isPlayingAlbum = albumTracks.any { it.id == currentTrackId }
                    val pastel = tokens.folderPastels[abs(albumName.hashCode()) % tokens.folderPastels.size]
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 4.dp, bottom = 4.dp)
                            .bouncyClick { onPlayAlbum(albumTracks) }
                    ) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = 4.dp, y = 4.dp)
                                .background(tokens.palette.ink, RoundedCornerShape(10.dp))
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(tokens.palette.surface)
                                .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(136.dp)
                                    .background(pastel)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .width(18.dp)
                                        .fillMaxHeight()
                                        .background(Color.White.copy(alpha = 0.65f))
                                        .border(1.5.dp, Color(0xFF111111)),
                                    verticalArrangement = Arrangement.SpaceEvenly,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    repeat(6) {
                                        Box(
                                            Modifier
                                                .width(10.dp)
                                                .height(2.dp)
                                                .background(Color(0xFF111111).copy(alpha = 0.45f))
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .padding(6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AlbumMultiCoverArtwork(
                                        albumTracks = albumTracks,
                                        size = 114.dp,
                                        cornerRadius = 6.dp,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(if (isPlayingAlbum) Color(0xFFCCFF00) else Color(0xFF141218))
                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (isPlayingAlbum) "SPIN" else lead.codec.take(4),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = if (isPlayingAlbum) Color(0xFF111111) else Color.White
                                        )
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.5.dp, tokens.palette.borderColor)
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = albumName,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = tokens.palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${lead.artist} · ${albumTracks.size} tracks",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                    color = tokens.palette.inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                repeat(columns - rowEntries.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun PhotoBookShowcaseSpread(
    tracks: List<TrackEntity>,
    currentTrackId: String?,
    onPlayAlbum: (List<TrackEntity>) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val albumGroups = remember(tracks) {
        tracks.groupBy { it.album.ifBlank { "Singles" } }
            .mapValues { (_, list) -> sortAlbumTracks(list) }
            .entries.sortedBy { it.key.lowercase(Locale.US) }
    }
    if (albumGroups.isEmpty()) {
        OrngCard {
            Text(
                "Import local audio files to browse your Photo Book album spreads.",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.palette.inkMuted,
                modifier = Modifier.padding(16.dp)
            )
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        albumGroups.forEachIndexed { pageIdx, (albumName, albumTracks) ->
            val lead = albumTracks.first()
            val isActive = albumTracks.any { it.id == currentTrackId }
            val pageTint = tokens.folderPastels[pageIdx % tokens.folderPastels.size]
            NeoBrutal3DCard(
                faceColor = tokens.palette.surface,
                extrudeColor = if (isActive) Color(0xFFCCFF00) else pageTint,
                modifier = Modifier.bouncyClick { onPlayAlbum(albumTracks) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.45f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(tokens.palette.surface2)
                            .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp))
                            .padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        AlbumMultiCoverArtwork(
                            albumTracks = albumTracks,
                            size = 116.dp,
                            cornerRadius = 4.dp,
                            modifier = Modifier.fillMaxWidth().height(112.dp)
                        )
                        Text(
                            text = "PG.${String.format(Locale.US, "%02d", pageIdx + 1)} · ${lead.year}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.sp
                            ),
                            color = tokens.palette.ink
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .height(142.dp)
                            .background(tokens.palette.borderColor.copy(alpha = 0.35f))
                    )
                    Column(
                        modifier = Modifier.weight(0.55f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        OrngPillBadge(
                            text = if (isActive) "NOW SPINNING" else "${albumTracks.size} TRACKS · ${lead.genre.take(10).uppercase(Locale.US)}",
                            useMono = true,
                            bgColor = pageTint,
                            contentColor = Color(0xFF141218)
                        )
                        Text(
                            text = albumName,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = tokens.palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = lead.artist,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                            color = tokens.palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        albumTracks.take(4).forEachIndexed { tIdx, tr ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                GenerativeAlbumCover(track = tr, size = 18.dp, cornerRadius = 3.dp)
                                Text(
                                    text = "${tIdx + 1}. ${tr.title}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (albumTracks.size > 4) {
                            Text(
                                text = "+ ${albumTracks.size - 4} more tracks...",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                color = tokens.palette.inkMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VinylFlipDeck3D(
    tracks: List<TrackEntity>,
    currentTrackId: String?,
    onPlayAlbum: (List<TrackEntity>) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val albumGroups = remember(tracks) {
        tracks.groupBy { it.album.ifBlank { "Singles" } }
            .mapValues { (_, list) -> sortAlbumTracks(list) }
            .entries.sortedBy { it.key.lowercase(Locale.US) }
    }
    if (albumGroups.isEmpty()) {
        OrngCard {
            Text(
                "Import local audio files to flip through your 3D Vinyl Deck.",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.palette.inkMuted,
                modifier = Modifier.padding(16.dp)
            )
        }
        return
    }
    var focusedIdx by remember(albumGroups.size) { mutableIntStateOf(0) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        albumGroups.forEachIndexed { idx, (albumName, albumTracks) ->
            val lead = albumTracks.first()
            val isFocused = idx == focusedIdx
            val distance = idx - focusedIdx
            val targetTiltX = when {
                isFocused -> 0f
                distance < 0 -> 34f
                else -> -34f
            }
            val animatedTiltX by animateFloatAsState(
                targetValue = targetTiltX,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                label = "vinyl_tilt_$idx"
            )
            val sleeveHeight by animateDpAsState(
                targetValue = if (isFocused) 186.dp else 72.dp,
                animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
                label = "vinyl_height_$idx"
            )
            val sleeveColor = tokens.folderPastels[idx % tokens.folderPastels.size]

            Box(
                modifier = Modifier
                    .fillMaxWidth(if (isFocused) 0.98f else 0.88f)
                    .height(sleeveHeight)
                    .graphicsLayer {
                        rotationX = animatedTiltX
                        cameraDistance = 14f * density
                    }
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isFocused) tokens.palette.surface else sleeveColor)
                    .border(
                        width = if (isFocused) 2.6.dp else 2.dp,
                        color = tokens.palette.borderColor,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .bouncyClick {
                        if (isFocused) onPlayAlbum(albumTracks)
                        else focusedIdx = idx
                    }
                    .padding(12.dp)
            ) {
                if (isFocused) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(144.dp), contentAlignment = Alignment.CenterStart) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .size(118.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF15131B))
                                    .border(2.dp, tokens.palette.borderColor, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(sleeveColor)
                                        .border(1.8.dp, Color.White, CircleShape)
                                )
                            }
                            AlbumMultiCoverArtwork(
                                albumTracks = albumTracks,
                                size = 118.dp,
                                cornerRadius = 8.dp
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OrngPillBadge(
                                text = "SLEEVE ${idx + 1}/${albumGroups.size}",
                                useMono = true,
                                bgColor = sleeveColor,
                                contentColor = Color(0xFF141218)
                            )
                            Text(
                                text = albumName,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = tokens.palette.ink,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${lead.artist} · ${albumTracks.size} tracks",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                color = tokens.palette.inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            NeoBrutalOptionPill(
                                label = "SPIN VINYL",
                                selected = true,
                                selectedColor = Color(0xFFCCFF00),
                                onClick = { onPlayAlbum(albumTracks) }
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = albumName,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color(0xFF141218),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${lead.artist} · ${albumTracks.size} tracks",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                color = Color(0xFF2E2A38),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OrngPillBadge(
                            text = "FLIP",
                            useMono = true,
                            bgColor = Color(0xFFFFFBF0),
                            contentColor = Color(0xFF141218)
                        )
                    }
                }
            }
        }
    }
}


enum class AlbumTrackSortOption(val label: String) {
    TRACK_NUMBER("Track #"),
    TITLE_AZ("Title A-Z"),
    DURATION("Duration"),
    MOST_PLAYED("Most Played"),
    DATE_ADDED("Date Added"),
    REVERSE("Reverse Order");

    fun next(): AlbumTrackSortOption = entries[(ordinal + 1) % entries.size]
}
