package com.example.orng.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Switch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.companion.CompanionUiSnapshot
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
import com.example.ui.theme.AlbumArtPastelExtractor
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.launch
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
    PowerampCatMeta(LibraryFilterTab.COMPOSERS, Icons.Rounded.Label, Color(0xFFFFE548)),
    PowerampCatMeta(LibraryFilterTab.PLAYLISTS, Icons.Rounded.QueueMusic, Color(0xFFFF7D7D)),
    PowerampCatMeta(LibraryFilterTab.RECENT_PLAYED, Icons.Rounded.History, Color(0xFF75B8FF)),
    PowerampCatMeta(LibraryFilterTab.RECENT_ADDED, Icons.Rounded.NewReleases, Color(0xFFBAE83A)),
    PowerampCatMeta(LibraryFilterTab.TOP_RATED, Icons.Rounded.Star, Color(0xFFFFD166)),
    PowerampCatMeta(LibraryFilterTab.MOST_PLAYED, Icons.Rounded.TrendingUp, Color(0xFF64DFDF)),
    PowerampCatMeta(LibraryFilterTab.LOW_RATED, Icons.Rounded.ThumbDown, Color(0xFFE0A3FF)),
    PowerampCatMeta(LibraryFilterTab.BOOKMARKS, Icons.Rounded.Bookmark, Color(0xFFA0E7E5)),
    PowerampCatMeta(LibraryFilterTab.SHELVES, Icons.Rounded.Bookmarks, Color(0xFFF6A5C0)),
    PowerampCatMeta(LibraryFilterTab.FAVORITES, Icons.Rounded.Favorite, Color(0xFFFF4D8D))
)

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

    var activeCategory by remember { mutableStateOf<LibraryFilterTab?>(null) }
    var rootShowcaseMode by remember { mutableStateOf("CATEGORIES") } // CATEGORIES, SHELVES, CD_COVERS, PHOTO_BOOK, VINYL_DECK
    var activeIndexTab by remember { mutableStateOf("01") } // 01..06 Filing-Cabinet Index Tabs
    var showRawSpecs by remember { mutableStateOf(true) }
    var editingBentoGrid by remember { mutableStateOf(false) }
    var bentoOrder by remember { mutableStateOf(listOf("HERO_DECK", "UTILITY_ROW", "CREATIVE_LAB")) }
    var selectedGroupKey by remember { mutableStateOf<String?>(null) }
    var inlineSearchOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var sortDescending by remember { mutableStateOf(false) }
    var selectMode by remember { mutableStateOf(false) }
    var selectedTrackIds by remember { mutableStateOf(setOf<String>()) }

    var showListOptionsDialog by remember { mutableStateOf(false) }
    var showSweeperDialog by remember { mutableStateOf(false) }
    var inspectedItem by remember { mutableStateOf<ShelfItemEntity?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var batchTagFolderTarget by remember { mutableStateOf<String?>(null) }
    var showBatchPlaylistPicker by remember { mutableStateOf(false) }

    BackHandler(enabled = selectedGroupKey != null || activeCategory != null || selectMode || rootShowcaseMode != "CATEGORIES") {
        when {
            selectMode -> {
                selectMode = false
                selectedTrackIds = emptySet()
            }
            selectedGroupKey != null -> selectedGroupKey = null
            activeCategory != null -> {
                activeCategory = null
                inlineSearchOpen = false
                query = ""
            }
            else -> rootShowcaseMode = "CATEGORIES"
        }
    }

    val lyricsByTrack = remember(lyrics) { lyrics.associateBy { it.trackId } }

    val filteredTracks = remember(tracks, query, lyricsByTrack, sortDescending, librarySortOrder, librarySortReversed) {
        val base = if (query.isBlank()) tracks else {
            val q = query.trim().lowercase()
            tracks.filter { t ->
                t.title.lowercase().contains(q) ||
                    t.artist.lowercase().contains(q) ||
                    t.album.lowercase().contains(q) ||
                    t.genre.lowercase().contains(q) ||
                    t.moodTags.lowercase().contains(q) ||
                    (lyricsByTrack[t.id]?.lrcText?.lowercase()?.contains(q) == true)
            }
        }
        val sorted = when (librarySortOrder) {
            "ARTIST" -> base.sortedBy { it.artist.lowercase() }
            "ALBUM" -> base.sortedBy { it.album.lowercase() }
            "YEAR" -> base.sortedByDescending { it.year }
            "DURATION" -> base.sortedByDescending { it.durationMs }
            "DATE_ADDED" -> base.sortedByDescending { it.dateAdded }
            "RATING" -> base.sortedByDescending { it.rating }
            "PLAY_COUNT" -> base.sortedByDescending { it.playCount }
            else -> base.sortedBy { it.title.lowercase() }
        }
        val reverse = sortDescending xor librarySortReversed
        if (reverse) sorted.reversed() else sorted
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

    Box(modifier = Modifier.fillMaxSize()) {
        if (activeCategory == null) {
            // POWERAMP ROOT LIBRARY SCREEN
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .brutalElasticOverscroll(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = statusBarTop + 10.dp, bottom = 160.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Library",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = tokens.palette.ink
                            )
                            Text(
                                text = "${tracks.size} tracks · $autoScanStatus",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                color = tokens.palette.inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OrngPillBadge(
                                text = "${tracks.count { it.isHiRes }} Hi-Res",
                                useMono = true,
                                bgColor = tokens.palette.cardHighlight
                            )
                            NeoBrutalCircleButton(
                                onClick = onToggleDarkMode,
                                bgColor = if (isDarkTheme) Color(0xFFFFD84D) else Color(0xFF18181D),
                                size = 40.dp,
                                modifier = Modifier.testTag("lib_dark_mode_btn")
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
                                modifier = Modifier.testTag("lib_list_options_button")
                            ) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "List Options: Library", tint = tokens.palette.ink, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }

                // Empty State Hero — Structure-First Neo-Brutalist Crate Card (0 fake starter audio)
                if (tracks.isEmpty()) {
                    item {
                        OrngCard(
                            containerColor = tokens.palette.cardHighlight,
                            windowTitle = "MUSIC CRATE · EMPTY",
                            onClick = if (hasAudioPermission) onAutoRescan else onScanDevice,
                            modifier = Modifier.testTag("empty_library_mascot")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "YOUR CRATE IS READY",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = Color(0xFF141218)
                                )
                                Text(
                                    text = "Import local files, sync a music folder, or scan your device to load your music library.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFF282433)
                                )
                                OrngPillBadge(
                                    text = if (hasAudioPermission) "TAP TO SCAN DEVICE" else "GRANT AUDIO ACCESS & SCAN",
                                    bgColor = tokens.palette.surface,
                                    contentColor = tokens.palette.ink,
                                    useMono = true
                                )
                            }
                        }
                    }
                } else {
                    // 1. Physical Filing-Cabinet Index-Tab Dividers (01 // ALL .. 06 // SHELVES)
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val indexTabs = listOf(
                                    Triple("01", "ALL", Color(0xFFCCFF00)),
                                    Triple("02", "ALBUMS", Color(0xFFFFD84D)),
                                    Triple("03", "FOLDERS", Color(0xFF4BE3B0)),
                                    Triple("04", "LOSSLESS", Color(0xFF7CD4FF)),
                                    Triple("05", "VIDEOS", Color(0xFFFF9DE2)),
                                    Triple("06", "SHELVES", Color(0xFFC7B8FF))
                                )
                                indexTabs.forEach { (num, label, tabColor) ->
                                    val active = activeIndexTab == num
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                                            .background(if (active) tabColor else tokens.palette.surface)
                                            .border(
                                                width = if (active) 2.4.dp else 1.8.dp,
                                                color = if (active) Color(0xFF111111) else tokens.palette.borderColor,
                                                shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 3.dp, bottomEnd = 3.dp)
                                            )
                                            .bouncyClick {
                                                activeIndexTab = num
                                                when (num) {
                                                    "01" -> { rootShowcaseMode = "CATEGORIES"; activeCategory = null }
                                                    "02" -> { rootShowcaseMode = "CATEGORIES"; activeCategory = LibraryFilterTab.ALBUMS }
                                                    "03" -> { rootShowcaseMode = "CATEGORIES"; activeCategory = LibraryFilterTab.FOLDERS }
                                                    "04" -> { rootShowcaseMode = "CATEGORIES"; activeCategory = LibraryFilterTab.ALL_SONGS }
                                                    "05" -> onOpenYouTubeMusic()
                                                    "06" -> { rootShowcaseMode = "SHELVES"; activeCategory = null }
                                                }
                                            }
                                            .padding(horizontal = 9.dp, vertical = 6.dp)
                                            .testTag("filing_tab_$num")
                                    ) {
                                        Text(
                                            text = "$num // $label",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 10.sp
                                            ),
                                            color = if (active) Color(0xFF111111) else tokens.palette.ink
                                        )
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.4.dp)
                                    .background(tokens.palette.borderColor)
                            )
                        }
                    }

                    // 2. Rearrangeable Modular Bento-Brutalist Home Dashboard
                    item {
                        val activeDaysCount = remember(listeningEvents) {
                            listeningEvents.map { it.dayKey }.distinct().size.coerceAtLeast(1)
                        }
                        val displayTrack = currentTrack ?: tracks.firstOrNull()
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "MODULAR BENTO DECK",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 1.sp
                                    ),
                                    color = tokens.palette.inkMuted
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    NeoBrutalOptionPill(
                                        label = if (showRawSpecs) "SPECS: ON" else "SPECS: OFF",
                                        selected = showRawSpecs,
                                        selectedColor = Color(0xFF7CD4FF),
                                        onClick = { showRawSpecs = !showRawSpecs }
                                    )
                                    NeoBrutalOptionPill(
                                        label = "JUMP",
                                        selected = false,
                                        leadingIcon = Icons.Rounded.Bolt,
                                        onClick = onOpenCommandPalette
                                    )
                                    NeoBrutalOptionPill(
                                        label = if (editingBentoGrid) "DONE" else "EDIT GRID",
                                        selected = editingBentoGrid,
                                        selectedColor = Color(0xFFFFD84D),
                                        onClick = { editingBentoGrid = !editingBentoGrid }
                                    )
                                }
                            }

                            bentoOrder.forEachIndexed { bIdx, blockId ->
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    when (blockId) {
                                        "HERO_DECK" -> {
                                            // 2x2 Last Played Vinyl Bento + Right-hand Stack (1x1 Dice + 1x1 Streak Stamp)
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                OrngCard(
                                                    containerColor = Color(0xFFCCFF00),
                                                    onClick = {
                                                        if (currentTrack != null) onOpenNowPlaying()
                                                        else displayTrack?.let { onPlayTrack(it, tracks) }
                                                    },
                                                    modifier = Modifier.weight(1.35f)
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(12.dp),
                                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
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
                                                            Icon(Icons.Rounded.Album, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                                        }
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
                                                                    text = displayTrack?.artist ?: "${tracks.size} tracks",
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
                                                    // 1x1 Dice Roll Bento Tile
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
                                                    // 1x1 Listening Streak Stamp Tile
                                                    OrngCard(
                                                        containerColor = Color(0xFFFF9DE2),
                                                        onClick = onOpenAnalytics,
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Column {
                                                                Text("${activeDaysCount}D STREAK", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                                                                Text("${tracks.size} in vault", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.sp), color = Color(0xFF2B2834))
                                                            }
                                                            Icon(Icons.Rounded.TrendingUp, contentDescription = "Stats", tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        "UTILITY_ROW" -> {
                                            // 2x1 Quick Queue / Auto-DJ / YT Music / Stats Bento Bar
                                            OrngCard(containerColor = tokens.palette.surface) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = "QUICK MIX STUDIO",
                                                            style = MaterialTheme.typography.labelLarge.copy(
                                                                fontFamily = tokens.displayFont,
                                                                fontWeight = FontWeight.Black
                                                            ),
                                                            color = tokens.palette.ink,
                                                            maxLines = 1
                                                        )
                                                        Text(
                                                            text = "${tracks.size} local tracks · tap to spin",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                                            color = tokens.palette.inkMuted,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    OrngPillBadge(
                                                        text = "Auto-DJ",
                                                        bgColor = tokens.palette.cardHighlight,
                                                        contentColor = Color(0xFF141218),
                                                        modifier = Modifier.bouncyClick {
                                                            onSmartAutoDj()
                                                            onTriggerSlapStamp("AUTO-DJ MIX!", Color(0xFFCCFF00))
                                                        }
                                                    )
                                                    OrngPillBadge(
                                                        text = "YT Music",
                                                        bgColor = tokens.palette.accent,
                                                        contentColor = tokens.palette.onAccent,
                                                        modifier = Modifier.bouncyClick { onOpenYouTubeMusic() }
                                                    )
                                                    OrngPillBadge(
                                                        text = "Stats",
                                                        bgColor = tokens.palette.accent2,
                                                        contentColor = Color(0xFF141218),
                                                        modifier = Modifier.bouncyClick { onOpenAnalytics() }
                                                    )
                                                }
                                            }
                                        }

                                        else -> {
                                            // Creative & Export Lab Bento Strip (Receipt, Sticker-Bomb, Riso, Mixtape A/B)
                                            OrngCard(containerColor = Color(0xFFC7B8FF)) {
                                                Column(
                                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = "CREATIVE & EXPORT STUDIO",
                                                            style = MaterialTheme.typography.labelLarge.copy(
                                                                fontFamily = tokens.displayFont,
                                                                fontWeight = FontWeight.Black
                                                            ),
                                                            color = Color(0xFF111111)
                                                        )
                                                        Text(
                                                            text = "PNG · PRINT · ZINE",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                                                            color = Color(0xFF282534)
                                                        )
                                                    }
                                                    FlowRow(
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        NeoBrutalOptionPill(label = "RECEIPT PNG", selected = true, selectedColor = Color(0xFFFFD84D), onClick = { onOpenCreativeStudio("RECEIPT") })
                                                        NeoBrutalOptionPill(label = "STICKER BOMB", selected = true, selectedColor = Color(0xFFCCFF00), onClick = { onOpenCreativeStudio("STICKERS") })
                                                        NeoBrutalOptionPill(label = "RISO FILTER", selected = true, selectedColor = Color(0xFF7CD4FF), onClick = { onOpenCreativeStudio("RISO") })
                                                        NeoBrutalOptionPill(label = "MIXTAPE A/B", selected = true, selectedColor = Color(0xFFFF9DE2), onClick = { onOpenCreativeStudio("MIXTAPE") })
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Reorder arrows when EDIT GRID is active
                                    if (editingBentoGrid) {
                                        Row(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (bIdx > 0) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(Color(0xFF111111))
                                                        .clickable {
                                                            val m = bentoOrder.toMutableList()
                                                            val tmp = m[bIdx - 1]; m[bIdx - 1] = m[bIdx]; m[bIdx] = tmp
                                                            bentoOrder = m
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move Up", tint = Color(0xFFCCFF00), modifier = Modifier.size(16.dp))
                                                }
                                            }
                                            if (bIdx < bentoOrder.lastIndex) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(Color(0xFF111111))
                                                        .clickable {
                                                            val m = bentoOrder.toMutableList()
                                                            val tmp = m[bIdx + 1]; m[bIdx + 1] = m[bIdx]; m[bIdx] = tmp
                                                            bentoOrder = m
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move Down", tint = Color(0xFFCCFF00), modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Compact empty-state CTA only when library has 0 tracks (all import/sync/scan/sweep/display modes live in ⋮ menu!)
                if (tracks.isEmpty()) {
                    item {
                        OrngCard(containerColor = tokens.palette.cardHighlight) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "ADD YOUR MUSIC",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = Color(0xFF141218)
                                )
                                Text(
                                    text = "Import local audio files, sync a folder, or open the ⋮ menu anytime to scan and switch display modes.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF23202A)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = onPickFiles, modifier = Modifier.testTag("import_files_button")) {
                                        Text("Import Files")
                                    }
                                    OutlinedButton(onClick = if (hasAudioPermission) onAutoRescan else onScanDevice) {
                                        Text(if (hasAudioPermission) "Scan" else "Scan Device")
                                    }
                                }
                            }
                        }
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
                                onChangeStyle = onChangeShelfStyle,
                                onToggleSpine = onToggleSpineView,
                                onAutoSort = onAutoSortShelves
                            )
                        }
                        items(shelves, key = { "root_shelf_${it.id}" }) { shelf ->
                            val itemsOnShelf = shelfItems.filter { it.shelfId == shelf.id }
                            val decorOnShelf = shelfDecor.filter { it.shelfId == shelf.id }
                            ShelfDisplayCard(
                                shelf = shelf,
                                items = itemsOnShelf,
                                decor = decorOnShelf,
                                shelfStyleId = shelfStyleId,
                                spineView = spineViewEnabled,
                                onInspectItem = { inspectedItem = it },
                                onUnlockDecor = onUnlockDecor
                            )
                        }
                    }

                    "CD_COVERS" -> {
                        item {
                            CdCoverShowcaseGrid(
                                tracks = tracks,
                                currentTrackId = currentTrackId,
                                onPlayAlbum = { albumTracks ->
                                    albumTracks.firstOrNull()?.let { onPlayTrack(it, albumTracks) }
                                }
                            )
                        }
                    }

                    "PHOTO_BOOK" -> {
                        item {
                            PhotoBookShowcaseSpread(
                                tracks = tracks,
                                currentTrackId = currentTrackId,
                                onPlayAlbum = { albumTracks ->
                                    albumTracks.firstOrNull()?.let { onPlayTrack(it, albumTracks) }
                                }
                            )
                        }
                    }

                    "VINYL_DECK" -> {
                        item {
                            VinylFlipDeck3D(
                                tracks = tracks,
                                currentTrackId = currentTrackId,
                                onPlayAlbum = { albumTracks ->
                                    albumTracks.firstOrNull()?.let { onPlayTrack(it, albumTracks) }
                                }
                            )
                        }
                    }

                    else -> {
                        // Root Categories List
                        items(visibleCats, key = { it.tab.name }) { meta ->
                            val count = when (meta.tab) {
                                LibraryFilterTab.ALL_SONGS -> tracks.size
                                LibraryFilterTab.FOLDERS, LibraryFilterTab.FOLDERS_HIERARCHY -> tracks.map { it.folderLabel }.distinct().size
                                LibraryFilterTab.ALBUMS -> tracks.map { it.album }.distinct().size
                                LibraryFilterTab.ARTISTS, LibraryFilterTab.ALBUM_ARTISTS, LibraryFilterTab.ALBUMS_BY_ARTIST -> tracks.map { it.artist }.distinct().size
                                LibraryFilterTab.GENRES -> tracks.map { it.genre }.distinct().size
                                LibraryFilterTab.YEARS -> tracks.map { it.year }.distinct().size
                                LibraryFilterTab.COMPOSERS -> tracks.map { it.artist }.distinct().size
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
                            PowerampCategoryRow(
                                meta = meta,
                                count = if (showTrackCounters) count else -1,
                                onClick = {
                                    activeCategory = meta.tab
                                    selectedGroupKey = null
                                    selectMode = false
                                    selectedTrackIds = emptySet()
                                }
                            )
                        }
                    }
                }

                item { Spacer(Modifier.height(12.dp)) }
            }
        } else {
            // POWERAMP CATEGORY DRILLDOWN SCREEN
            val cat = activeCategory!!
            val catMeta = powerampCategoryMeta.first { it.tab == cat }

            val currentTrackListForActions: List<TrackEntity> = remember(
                cat, selectedGroupKey, filteredTracks, playlists, playlistRefs, lyricsByTrack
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
                        if (selectedGroupKey != null) filteredTracks.filter { it.folderLabel == selectedGroupKey } else filteredTracks
                    LibraryFilterTab.ALBUMS ->
                        if (selectedGroupKey != null) filteredTracks.filter { it.album == selectedGroupKey } else filteredTracks
                    LibraryFilterTab.ARTISTS, LibraryFilterTab.ALBUM_ARTISTS, LibraryFilterTab.ALBUMS_BY_ARTIST, LibraryFilterTab.COMPOSERS ->
                        if (selectedGroupKey != null) filteredTracks.filter { it.artist == selectedGroupKey } else filteredTracks
                    LibraryFilterTab.GENRES ->
                        if (selectedGroupKey != null) filteredTracks.filter { it.genre == selectedGroupKey } else filteredTracks
                    LibraryFilterTab.YEARS ->
                        if (selectedGroupKey != null) filteredTracks.filter { it.year.toString() == selectedGroupKey } else filteredTracks
                    else -> filteredTracks
                }
            }

            // Compute fast-scroll A-Z index targets
            val fastScrollEntries = remember(cat, selectedGroupKey, currentTrackListForActions) {
                if (cat == LibraryFilterTab.SHELVES || cat == LibraryFilterTab.PLAYLISTS) emptyMap()
                else {
                    val map = mutableMapOf<Char, Int>()
                    currentTrackListForActions.forEachIndexed { idx, track ->
                        val ch = track.title.trim().firstOrNull()?.uppercaseChar() ?: '#'
                        val key = if (ch in 'A'..'Z') ch else '#'
                        if (!map.containsKey(key)) map[key] = idx + 2
                    }
                    map
                }
            }

            Row(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(start = 14.dp, end = if (fastScrollEntries.isNotEmpty()) 6.dp else 14.dp, top = statusBarTop + 10.dp, bottom = 160.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Poweramp Category Sub-Header
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OrngPillBadge(
                                    text = if (selectedGroupKey != null) "↑ ${cat.label}" else "↑ Library",
                                    bgColor = tokens.palette.surface,
                                    modifier = Modifier
                                        .bouncyClick {
                                            if (selectedGroupKey != null) selectedGroupKey = null
                                            else {
                                                activeCategory = null
                                                inlineSearchOpen = false
                                                query = ""
                                            }
                                        }
                                        .testTag("lib_up_button")
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OrngPillBadge(
                                        text = if (sortDescending) "Z-A" else "A-Z",
                                        useMono = true,
                                        bgColor = tokens.palette.cardHighlight,
                                        modifier = Modifier.bouncyClick { sortDescending = !sortDescending }
                                    )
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
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(catMeta.badgeColor)
                                        .border(2.2.dp, tokens.palette.ink, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(catMeta.icon, contentDescription = null, tint = Color(0xFF1A1525), modifier = Modifier.size(24.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = selectedGroupKey ?: cat.label,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = tokens.displayFont,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = tokens.palette.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${currentTrackListForActions.size} songs available",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                        color = tokens.palette.inkMuted
                                    )
                                }
                            }

                            // 4-Pill Action Bar: Shuffle | Play | Search | Select (FlowRow, zero horizontal swipe)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PowerampActionPill(
                                    icon = Icons.Rounded.Shuffle,
                                    label = "Shuffle",
                                    bg = tokens.palette.cardHighlight,
                                    onClick = {
                                        currentTrackListForActions.shuffled().let { list ->
                                            list.firstOrNull()?.let { onPlayTrack(it, list) }
                                        }
                                    }
                                )
                                PowerampActionPill(
                                    icon = Icons.Rounded.PlayArrow,
                                    label = "Play",
                                    bg = tokens.palette.accent,
                                    fg = tokens.palette.onAccent,
                                    onClick = {
                                        currentTrackListForActions.firstOrNull()?.let { onPlayTrack(it, currentTrackListForActions) }
                                    }
                                )
                                PowerampActionPill(
                                    icon = Icons.Rounded.Search,
                                    label = "Search",
                                    bg = if (inlineSearchOpen) tokens.palette.accent2 else tokens.palette.surface,
                                    onClick = {
                                        if (tracks.isEmpty()) onOpenSearchTab()
                                        else inlineSearchOpen = !inlineSearchOpen
                                    }
                                )
                                PowerampActionPill(
                                    icon = if (selectMode) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                    label = if (selectMode) "Done (${selectedTrackIds.size})" else "Select",
                                    bg = if (selectMode) tokens.palette.accent2 else tokens.palette.surface,
                                    onClick = {
                                        selectMode = !selectMode
                                        if (!selectMode) selectedTrackIds = emptySet()
                                    }
                                )
                            }

                            if (inlineSearchOpen) {
                                OutlinedTextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("library_search_input"),
                                    placeholder = { Text("Filter ${cat.label.lowercase()}...") },
                                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                    trailingIcon = {
                                        if (query.isNotEmpty()) {
                                            IconButton(onClick = { query = "" }) {
                                                Icon(Icons.Rounded.Clear, contentDescription = "Clear")
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp)
                                )
                            }

                            if (selectMode && selectedTrackIds.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(tokens.palette.cardHighlight)
                                        .border(2.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${selectedTrackIds.size} selected",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                        color = tokens.palette.ink,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OrngPillBadge(
                                        text = "Play",
                                        bgColor = tokens.palette.accent,
                                        contentColor = tokens.palette.onAccent,
                                        modifier = Modifier.bouncyClick {
                                            val chosen = tracks.filter { selectedTrackIds.contains(it.id) }
                                            chosen.firstOrNull()?.let { onPlayTrack(it, chosen) }
                                            selectMode = false
                                            selectedTrackIds = emptySet()
                                        }
                                    )
                                    OrngPillBadge(
                                        text = "+ Playlist",
                                        bgColor = tokens.palette.surface,
                                        modifier = Modifier.bouncyClick { showBatchPlaylistPicker = true }
                                    )
                                }
                            }
                        }
                    }

                    // Body based on selected category
                    when (cat) {
                        LibraryFilterTab.SHELVES -> {
                            item {
                                ShelfControlsBar(
                                    shelfStyleId = shelfStyleId,
                                    spineViewEnabled = spineViewEnabled,
                                    onChangeStyle = onChangeShelfStyle,
                                    onToggleSpine = onToggleSpineView,
                                    onAutoSort = onAutoSortShelves
                                )
                            }
                            items(shelves, key = { it.id }) { shelf ->
                                val itemsOnShelf = shelfItems.filter { it.shelfId == shelf.id }
                                val decorOnShelf = shelfDecor.filter { it.shelfId == shelf.id }
                                ShelfDisplayCard(
                                    shelf = shelf,
                                    items = itemsOnShelf,
                                    decor = decorOnShelf,
                                    shelfStyleId = shelfStyleId,
                                    spineView = spineViewEnabled,
                                    onInspectItem = { inspectedItem = it },
                                    onUnlockDecor = onUnlockDecor
                                )
                            }
                        }

                        LibraryFilterTab.PLAYLISTS -> {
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
                                "Most Played" to tracks.sortedByDescending { it.playCount }.take(15),
                                "Hi-Res Lossless Only" to tracks.filter { it.isHiRes },
                                "Has Synced Lyrics" to tracks.filter { lyricsByTrack[it.id]?.lrcText?.contains("[") == true },
                                "Late Night Chill" to tracks.filter { it.bpm <= 96 || it.moodTags.contains("Chill", true) },
                                "Never Played" to tracks.filter { it.playCount == 0 }
                            )
                            items(smartPresets) { (name, list) ->
                                OrngCard(onClick = { list.firstOrNull()?.let { onPlayTrack(it, list) } }) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = tokens.palette.accent)
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(name, style = MaterialTheme.typography.titleMedium, color = tokens.palette.ink)
                                            Text("Smart Playlist · ${list.size} tracks", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                                        }
                                        OrngPillBadge(text = "Play")
                                    }
                                }
                            }
                            items(playlists, key = { it.id }) { pl ->
                                val plTrackIds = playlistRefs.filter { it.playlistId == pl.id }.map { it.trackId }.toSet()
                                val plTracks = tracks.filter { plTrackIds.contains(it.id) }
                                OrngCard(onClick = { plTracks.firstOrNull()?.let { onPlayTrack(it, plTracks) } }) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = tokens.palette.accent)
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(pl.name, style = MaterialTheme.typography.titleMedium, color = tokens.palette.ink)
                                            Text("${plTracks.size} tracks", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                                        }
                                        OrngPillBadge(text = "Play")
                                    }
                                }
                            }
                        }

                        LibraryFilterTab.ALBUMS -> {
                            val grouped = filteredTracks.groupBy { it.album }
                            PastelGroupOrDrilldown(
                                grouped = grouped,
                                selectedKey = selectedGroupKey,
                                subtitleFor = { list -> "${list.first().artist} · ${list.size} tracks" },
                                query = query,
                                currentTrackId = currentTrackId,
                                lyricsByTrack = lyricsByTrack,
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
                                onEditTags = onEditTags
                            )
                        }

                        LibraryFilterTab.ARTISTS,
                        LibraryFilterTab.ALBUM_ARTISTS,
                        LibraryFilterTab.ALBUMS_BY_ARTIST,
                        LibraryFilterTab.COMPOSERS -> {
                            val grouped = filteredTracks.groupBy { it.artist }
                            PastelGroupOrDrilldown(
                                grouped = grouped,
                                selectedKey = selectedGroupKey,
                                subtitleFor = { list -> "${list.size} tracks · ${list.map { it.album }.distinct().size} albums" },
                                query = query,
                                currentTrackId = currentTrackId,
                                lyricsByTrack = lyricsByTrack,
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
                                onEditTags = onEditTags
                            )
                        }

                        LibraryFilterTab.GENRES -> {
                            val grouped = filteredTracks.groupBy { it.genre }
                            PastelGroupOrDrilldown(
                                grouped = grouped,
                                selectedKey = selectedGroupKey,
                                subtitleFor = { list -> "${list.size} tracks" },
                                query = query,
                                currentTrackId = currentTrackId,
                                lyricsByTrack = lyricsByTrack,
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
                                onEditTags = onEditTags
                            )
                        }

                        LibraryFilterTab.YEARS -> {
                            val grouped = filteredTracks.groupBy { it.year.toString() }.entries
                                .sortedByDescending { it.key }
                                .associate { it.key to it.value }
                            PastelGroupOrDrilldown(
                                grouped = grouped,
                                selectedKey = selectedGroupKey,
                                subtitleFor = { list -> "${list.size} tracks" },
                                query = query,
                                currentTrackId = currentTrackId,
                                lyricsByTrack = lyricsByTrack,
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
                                onEditTags = onEditTags
                            )
                        }

                        LibraryFilterTab.FOLDERS, LibraryFilterTab.FOLDERS_HIERARCHY -> {
                            val grouped = filteredTracks.groupBy { it.folderLabel }
                            PastelGroupOrDrilldown(
                                grouped = grouped,
                                selectedKey = selectedGroupKey,
                                subtitleFor = { list -> "${list.size} files · ${list.count { it.isHiRes }} Hi-Res" },
                                query = query,
                                currentTrackId = currentTrackId,
                                lyricsByTrack = lyricsByTrack,
                                isFolderMode = true,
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
                                onEditTags = onEditTags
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
                                            OrngPillBadge(text = "TAP TO IMPORT FILES", bgColor = tokens.palette.cardHighlight, contentColor = Color(0xFF141218), useMono = true)
                                        }
                                    }
                                }
                            } else {
                                items(currentTrackListForActions, key = { it.id }) { track ->
                                    val hasLrc = lyricsByTrack[track.id]?.lrcText?.isNotBlank() == true
                                    TrackRowCard(
                                        track = track,
                                        query = query,
                                        isCurrent = track.id == currentTrackId,
                                        hasSyncedLyrics = hasLrc,
                                        selectMode = selectMode,
                                        isSelected = selectedTrackIds.contains(track.id),
                                        showRawSpecs = showRawSpecs,
                                        onToggleSelect = {
                                            selectedTrackIds = if (selectedTrackIds.contains(track.id)) {
                                                selectedTrackIds - track.id
                                            } else {
                                                selectedTrackIds + track.id
                                            }
                                        },
                                        onPlay = { onPlayTrack(track, currentTrackListForActions) },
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
                                        onEditTags = { onEditTags(track) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Right-edge Poweramp A-Z Fast Scroller
                if (fastScrollEntries.size > 1) {
                    FastAlphabetScroller(
                        letters = ('A'..'Z').toList() + '#',
                        availableMap = fastScrollEntries,
                        onJump = { targetIdx ->
                            scope.launch { listState.animateScrollToItem(targetIdx) }
                        }
                    )
                }
            }
        }
    }

    // Docked, Full-Width Neo-Brutalist Library Options Bottom Sheet (never floating or cropped!)
    if (showListOptionsDialog) {
        @OptIn(ExperimentalMaterial3Api::class)
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        @OptIn(ExperimentalMaterial3Api::class)
        ModalBottomSheet(
            onDismissRequest = { showListOptionsDialog = false },
            sheetState = sheetState,
            containerColor = tokens.palette.bg,
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            dragHandle = null
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 2.6.dp,
                        color = tokens.palette.borderColor,
                        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
                    )
                    .navigationBarsPadding()
            ) {
                // Solid Brutalist Header Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.palette.cardHighlight)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "LIBRARY OPTIONS",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.6.sp
                            ),
                            color = Color(0xFF111111)
                        )
                        Text(
                            "Import · Showcase Style · Density · Sort · Categories",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                            color = Color(0xFF262230),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    NeoBrutalCircleButton(
                        onClick = { showListOptionsDialog = false },
                        bgColor = Color(0xFF111111),
                        size = 38.dp
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close options", tint = Color(0xFFCCFF00), modifier = Modifier.size(18.dp))
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.4.dp)
                        .background(tokens.palette.borderColor)
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Library Tools
                    item {
                        OrngCard {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "LIBRARY TOOLS",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = tokens.palette.ink
                                )
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    NeoBrutalOptionPill(
                                        label = "Import Files",
                                        selected = true,
                                        selectedColor = tokens.palette.accent,
                                        onClick = {
                                            showListOptionsDialog = false
                                            onPickFiles()
                                        },
                                        modifier = Modifier.testTag("menu_import_files")
                                    )
                                    NeoBrutalOptionPill(
                                        label = "Sync Folder",
                                        selected = false,
                                        onClick = {
                                            showListOptionsDialog = false
                                            onPickFolder()
                                        },
                                        modifier = Modifier.testTag("menu_sync_folder")
                                    )
                                    NeoBrutalOptionPill(
                                        label = if (hasAudioPermission) "Auto-Rescan" else "Scan Device",
                                        selected = false,
                                        onClick = {
                                            showListOptionsDialog = false
                                            if (hasAudioPermission) onAutoRescan() else onScanDevice()
                                        },
                                        modifier = Modifier.testTag("menu_scan_device")
                                    )
                                    if (tracks.isNotEmpty()) {
                                        NeoBrutalOptionPill(
                                            label = "Sweep Tags",
                                            selected = false,
                                            onClick = {
                                                showListOptionsDialog = false
                                                showSweeperDialog = true
                                            },
                                            modifier = Modifier.testTag("menu_sweep_tags")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 2. Display Showcase Mode
                    item {
                        OrngCard {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "DISPLAY SHOWCASE MODE",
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
                                            selectedColor = tokens.palette.cardHighlight,
                                            onClick = { rootShowcaseMode = id },
                                            modifier = Modifier.testTag("lib_mode_$id")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. Density & Sort Order
                    item {
                        OrngCard {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    "GRID & LIST DENSITY",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = tokens.palette.ink
                                )
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf("LIST" to "List", "GRID_2" to "Grid 2", "GRID_3" to "Grid 3", "COMPACT" to "Compact").forEach { (id, lbl) ->
                                        NeoBrutalOptionPill(
                                            label = lbl,
                                            selected = libraryViewMode == id,
                                            selectedColor = Color(0xFF7CD4FF),
                                            onClick = { onChangeViewMode(id) }
                                        )
                                    }
                                }
                                Text(
                                    "SORT ORDER",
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
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Reverse Sort Order", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink)
                                    Switch(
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
                                    Switch(
                                        checked = showTrackCounters,
                                        onCheckedChange = onToggleTrackCounters
                                    )
                                }
                            }
                        }
                    }

                    // 4. Categories Toggle & Reorder
                    item {
                        Text(
                            "CATEGORIES (TOGGLE & REORDER)",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = tokens.palette.ink
                        )
                    }
                    items(orderedMeta, key = { "opt_${it.tab.name}" }) { meta ->
                        val checked = visibleCategories.isEmpty() || visibleCategories.contains(meta.tab.label)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.palette.surface)
                                .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                                .clickable { onToggleCategoryVisibility(meta.tab.label) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { onToggleCategoryVisibility(meta.tab.label) }
                            )
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(meta.badgeColor)
                                    .border(1.5.dp, Color(0xFF111111), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(meta.icon, contentDescription = null, tint = Color(0xFF1A1525), modifier = Modifier.size(15.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = meta.tab.label,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = tokens.palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (checked) {
                                IconButton(
                                    onClick = { onMoveCategory(meta.tab.label, -1) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = tokens.palette.ink, modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { onMoveCategory(meta.tab.label, 1) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = tokens.palette.ink, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(8.dp)) }
                }
            }
        }
    }

    if (showSweeperDialog) {
        val duplicateGroups = remember(tracks) {
            tracks.groupBy { "${it.title.trim().lowercase()}::${it.artist.trim().lowercase()}" }
                .values
                .filter { it.size > 1 }
        }
        val missingArt = remember(tracks) { tracks.filter { it.artUri.isNullOrBlank() } }
        val untagged = remember(tracks) {
            tracks.filter {
                it.genre.isBlank() || it.genre.equals("Unknown", ignoreCase = true) ||
                    it.artist.equals("Unknown Artist", ignoreCase = true)
            }
        }
        AlertDialog(
            onDismissRequest = { showSweeperDialog = false },
            title = {
                Text(
                    "OFFLINE LIBRARY SWEEPER",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black
                    )
                )
            },
            text = {
                LazyColumn(
                    modifier = Modifier.height(380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OrngPillBadge(text = "${duplicateGroups.size} DUPES", useMono = true, bgColor = Color(0xFFFF85C8))
                            OrngPillBadge(text = "${missingArt.size} NO ART", useMono = true, bgColor = Color(0xFFFFE14D))
                            OrngPillBadge(text = "${untagged.size} UNTAGGED", useMono = true, bgColor = Color(0xFF9BF6FF))
                        }
                    }
                    if (missingArt.isEmpty() && untagged.isEmpty() && duplicateGroups.isEmpty()) {
                        item {
                            Text(
                                "Your offline library is spotless — zero duplicates and every track has cover art & tags!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.palette.ink
                            )
                        }
                    } else {
                        if (duplicateGroups.isNotEmpty()) {
                            item {
                                Text(
                                    "Duplicate Tracks Found",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                    color = tokens.palette.ink
                                )
                            }
                            items(duplicateGroups.take(6)) { grp ->
                                val lead = grp.first()
                                OrngCard(onClick = {
                                    showSweeperDialog = false
                                    onEditTags(lead)
                                }) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(lead.title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${lead.artist} · ${grp.size} copies", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                                        }
                                        OrngPillBadge(text = "INSPECT", useMono = true)
                                    }
                                }
                            }
                        }
                        val needsFix = (missingArt + untagged).distinctBy { it.id }
                        if (needsFix.isNotEmpty()) {
                            item {
                                Text(
                                    "Missing Cover Art or Genre (Tap to Enrich Online)",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                    color = tokens.palette.ink
                                )
                            }
                            items(needsFix.take(12), key = { "fix_${it.id}" }) { tr ->
                                OrngCard(onClick = {
                                    showSweeperDialog = false
                                    onEditTags(tr)
                                }) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(tr.title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                "${tr.artist} · ${if (tr.artUri.isNullOrBlank()) "Missing Art" else "Missing Genre"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tokens.palette.inkMuted
                                            )
                                        }
                                        OrngPillBadge(text = "FIX TAGS", useMono = true, bgColor = tokens.palette.cardHighlight)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showSweeperDialog = false }) { Text("Done") }
            }
        )
    }

    if (showBatchPlaylistPicker) {
        AlertDialog(
            onDismissRequest = { showBatchPlaylistPicker = false },
            title = { Text("Add ${selectedTrackIds.size} Tracks to Playlist") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (playlists.isEmpty()) {
                        Text("No playlists yet — create a new mix first!", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        playlists.forEach { pl ->
                            OrngCard(onClick = {
                                onAddTracksToPlaylist(pl.id, selectedTrackIds.toList())
                                showBatchPlaylistPicker = false
                                selectMode = false
                                selectedTrackIds = emptySet()
                            }) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(pl.name, style = MaterialTheme.typography.titleMedium)
                                    OrngPillBadge(text = "Add")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showBatchPlaylistPicker = false
                    showCreatePlaylistDialog = true
                }) { Text("New Playlist") }
            },
            dismissButton = {
                TextButton(onClick = { showBatchPlaylistPicker = false }) { Text("Cancel") }
            }
        )
    }

    inspectedItem?.let { item ->
        val albumTracks = tracks.filter { it.album == item.title }
        ShelfInspectionModal(
            item = item,
            albumTracks = albumTracks,
            shelves = shelves,
            onDismiss = { inspectedItem = null },
            onPlayAlbum = {
                albumTracks.firstOrNull()?.let { onPlayTrack(it, albumTracks) }
                inspectedItem = null
            },
            onMoveToShelf = { targetShelfId ->
                onMoveShelfItem(item, targetShelfId)
                inspectedItem = null
            }
        )
    }

    if (showCreatePlaylistDialog) {
        var newName by remember { mutableStateOf("") }
        var selectedIds by remember { mutableStateOf(selectedTrackIds) }
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            title = { Text("Create Playlist Mix") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Playlist Name") },
                        singleLine = true
                    )
                    Text("Tap tracks to include (${selectedIds.size} selected):", style = MaterialTheme.typography.labelSmall)
                    LazyColumn(modifier = Modifier.height(180.dp)) {
                        items(tracks, key = { it.id }) { t ->
                            val picked = selectedIds.contains(t.id)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedIds = if (picked) selectedIds - t.id else selectedIds + t.id
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OrngPillBadge(text = if (picked) "IN" else "+")
                                Spacer(Modifier.width(8.dp))
                                Text(t.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val chosen = if (selectedIds.isEmpty()) tracks.take(3).map { it.id } else selectedIds.toList()
                    onCreatePlaylist(newName.ifBlank { "My Candy Mix" }, chosen, false, "")
                    showCreatePlaylistDialog = false
                    selectMode = false
                    selectedTrackIds = emptySet()
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) { Text("Cancel") }
            }
        )
    }

    batchTagFolderTarget?.let { folder ->
        val moodOptions = listOf("Cozy", "Focus", "Dreamy", "Hype", "Midnight", "Retro")
        AlertDialog(
            onDismissRequest = { batchTagFolderTarget = null },
            title = { Text("Batch Tag Folder: $folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Apply a mood badge to every track in this folder:", style = MaterialTheme.typography.bodyMedium)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        moodOptions.forEach { mood ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    onBatchTagMood(folder, mood)
                                    batchTagFolderTarget = null
                                },
                                label = { Text(mood) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { batchTagFolderTarget = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun PowerampCategoryRow(
    meta: PowerampCatMeta,
    count: Int,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    OrngCard(
        onClick = onClick,
        modifier = Modifier.testTag("lib_cat_${meta.tab.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(meta.badgeColor)
                    .border(2.dp, tokens.palette.ink, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(meta.icon, contentDescription = null, tint = Color(0xFF1A1525), modifier = Modifier.size(21.dp))
            }
            Text(
                text = meta.tab.label,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = tokens.palette.ink,
                modifier = Modifier.weight(1f)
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
            .border(1.8.dp, tokens.palette.ink, RoundedCornerShape(50))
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
    onJump: (Int) -> Unit
) {
    val tokens = LocalOrngTokens.current
    Column(
        modifier = Modifier
            .padding(end = 4.dp, top = 8.dp, bottom = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.palette.surface.copy(alpha = 0.88f))
            .border(1.2.dp, tokens.palette.ink.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(horizontal = 3.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        letters.forEach { ch ->
            val target = availableMap[ch]
            Text(
                text = ch.toString(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontSize = 9.sp,
                    fontWeight = if (target != null) FontWeight.Black else FontWeight.Normal
                ),
                color = if (target != null) tokens.palette.accent else tokens.palette.inkMuted.copy(alpha = 0.35f),
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(enabled = target != null) { target?.let(onJump) }
                    .padding(horizontal = 3.dp, vertical = 1.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShelfControlsBar(
    shelfStyleId: String,
    spineViewEnabled: Boolean,
    onChangeStyle: (String) -> Unit,
    onToggleSpine: () -> Unit,
    onAutoSort: (String) -> Unit
) {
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
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onToggleSpine, modifier = Modifier.testTag("toggle_spine_view")) {
                Icon(
                    imageVector = if (spineViewEnabled) Icons.Rounded.ViewModule else Icons.Rounded.ViewColumn,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(if (spineViewEnabled) "Cover View" else "Spine View")
            }
            Box {
                OutlinedButton(onClick = { showSortMenu = true }) {
                    Icon(Icons.Rounded.Sort, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Auto-Sort")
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
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShelfDisplayCard(
    shelf: ShelfEntity,
    items: List<ShelfItemEntity>,
    decor: List<ShelfDecorEntity>,
    shelfStyleId: String,
    spineView: Boolean,
    onInspectItem: (ShelfItemEntity) -> Unit,
    onUnlockDecor: (ShelfDecorEntity) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val shelfLedgeColor = when (shelfStyleId) {
        ShelfStyle.BRUTAL_GRID.id -> tokens.palette.cardHighlight
        ShelfStyle.PASTEL_WOOD.id -> Color(0xFFE7D3BE)
        ShelfStyle.FROSTED_GLASS.id -> Color(0xFFDCEBF8).copy(alpha = 0.72f)
        ShelfStyle.ACRYLIC_CD.id -> Color(0xFFEAE6F7)
        ShelfStyle.VINYL_CRATE.id -> Color(0xFFDABFA5)
        else -> Color(0xFFF0DFD1)
    }

    OrngCard {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(shelf.title, style = MaterialTheme.typography.titleMedium, color = tokens.palette.ink)
                OrngPillBadge(text = "${items.size} items · ${shelf.category}")
            }

            if (items.isEmpty()) {
                Text(
                    "No albums on this shelf yet — import music to auto-shelve albums here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.palette.inkMuted
                )
            } else {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (spineView) 6.dp else 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items.forEach { item ->
                        val seed = AlbumArtPastelExtractor.hexToColor(item.seedHex, tokens.palette.accent2)
                        val accent = AlbumArtPastelExtractor.hexToColor(item.accentHex, tokens.palette.accent)
                        if (spineView) {
                            val h = (118 + (abs(item.title.hashCode()) % 28)).dp
                            val w = (28 + (abs(item.artist.hashCode()) % 12)).dp
                            Box(
                                modifier = Modifier
                                    .width(w)
                                    .height(h)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(seed)
                                    .border(1.5.dp, tokens.palette.ink, RoundedCornerShape(6.dp))
                                    .clickable { onInspectItem(item) }
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = item.title.take(10),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                    color = Color(0xFF231F2C),
                                    modifier = Modifier.graphicsLayer { rotationZ = -90f },
                                    maxLines = 1
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .width(96.dp)
                                    .clickable { onInspectItem(item) },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(88.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(seed)
                                        .border(1.8.dp, tokens.palette.ink, RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        drawCircle(accent.copy(alpha = 0.28f), radius = size.minDimension * 0.34f)
                                        drawCircle(Color.White.copy(alpha = 0.7f), radius = size.minDimension * 0.12f)
                                    }
                                    Icon(Icons.Rounded.Book, contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge, color = tokens.palette.ink)
                                Text(item.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(shelfLedgeColor)
                    .border(1.5.dp, tokens.palette.ink, RoundedCornerShape(6.dp))
            )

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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShelfInspectionModal(
    item: ShelfItemEntity,
    albumTracks: List<TrackEntity>,
    shelves: List<ShelfEntity>,
    onDismiss: () -> Unit,
    onPlayAlbum: () -> Unit,
    onMoveToShelf: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    var flippedBack by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(item.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${item.artist} · ${item.year}", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                OutlinedButton(onClick = { flippedBack = !flippedBack }) {
                    Text(if (flippedBack) "View Front Sleeve & Booklet" else "Flip Case to Tracklist")
                }
                if (flippedBack) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        albumTracks.forEachIndexed { idx, t ->
                            Text(
                                "${idx + 1}. ${t.title} (${formatDurationMs(t.durationMs)})",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                } else {
                    Text(
                        albumTracks.firstOrNull()?.linerNotes?.ifBlank {
                            "Collectible physical edition stored in your offline cozy shelf."
                        } ?: "Collectible physical edition.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Text("Move to Shelf:", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    shelves.forEach { s ->
                        FilterChip(
                            selected = s.id == item.shelfId,
                            onClick = { onMoveToShelf(s.id) },
                            label = { Text(s.title) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onPlayAlbum) { Text("Play Edition") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

private fun androidx.compose.foundation.lazy.LazyListScope.PastelGroupOrDrilldown(
    grouped: Map<String, List<TrackEntity>>,
    selectedKey: String?,
    subtitleFor: (List<TrackEntity>) -> String,
    query: String,
    currentTrackId: String?,
    lyricsByTrack: Map<String, LyricsEntity>,
    isFolderMode: Boolean = false,
    selectMode: Boolean = false,
    selectedIds: Set<String> = emptySet(),
    onToggleSelect: (String) -> Unit = {},
    onSelectKey: (String) -> Unit,
    onBatchTagMoodRequest: ((String) -> Unit)? = null,
    onPlayTrack: (TrackEntity, List<TrackEntity>?) -> Unit,
    onPlayNext: (TrackEntity) -> Unit,
    onAddToQueue: (TrackEntity) -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit,
    onEditTags: (TrackEntity) -> Unit
) {
    val activeTracks = if (selectedKey != null) grouped[selectedKey] else null
    if (selectedKey != null && activeTracks != null) {
        if (isFolderMode && onBatchTagMoodRequest != null) {
            item {
                OutlinedButton(onClick = { onBatchTagMoodRequest(selectedKey) }) {
                    Icon(Icons.Rounded.Label, contentDescription = "Tag Mood", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Batch Tag Folder Mood")
                }
            }
        }
        items(activeTracks, key = { it.id }) { track ->
            val hasLrc = lyricsByTrack[track.id]?.lrcText?.isNotBlank() == true
            TrackRowCard(
                track = track,
                query = query,
                isCurrent = track.id == currentTrackId,
                hasSyncedLyrics = hasLrc,
                selectMode = selectMode,
                isSelected = selectedIds.contains(track.id),
                onToggleSelect = { onToggleSelect(track.id) },
                onPlay = { onPlayTrack(track, activeTracks) },
                onPlayNext = { onPlayNext(track) },
                onAddToQueue = { onAddToQueue(track) },
                onToggleFavorite = { onToggleFavorite(track) },
                onEditTags = { onEditTags(track) }
            )
        }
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
        val rows = entries.chunked(2)
        items(rows.size) { rowIdx ->
            val pair = rows[rowIdx]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEachIndexed { colIdx, (title, list) ->
                    val colorIdx = rowIdx * 2 + colIdx
                    PastelBentoCard(
                        title = title,
                        subtitle = subtitleFor(list),
                        countText = "${list.size}",
                        albumTracks = list,
                        pastelIndex = colorIdx,
                        isFolderMode = isFolderMode,
                        onOpen = { onSelectKey(title) },
                        onPlayAll = { onPlayTrack(list.first(), list) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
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
    onOpen: () -> Unit,
    onPlayAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val pastelBg = tokens.folderPastels[pastelIndex % tokens.folderPastels.size]
    val cardInk = AlbumArtPastelExtractor.ensureReadableInk(tokens.palette.ink, pastelBg)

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
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isFolderMode) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.palette.surface)
                                .border(1.8.dp, tokens.palette.ink, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Folder, contentDescription = null, tint = tokens.palette.accent)
                        }
                    } else {
                        AlbumMultiCoverArtwork(albumTracks = albumTracks, size = 48.dp, cornerRadius = 10.dp)
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(tokens.palette.surface)
                            .border(1.8.dp, tokens.palette.ink, CircleShape)
                            .clickable { onPlayAll() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.PlayArrow,
                            contentDescription = "Play $title",
                            tint = tokens.palette.ink,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = cardInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = cardInk.copy(alpha = 0.82f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(4.dp))
                    OrngPillBadge(
                        text = countText,
                        bgColor = tokens.palette.surface,
                        contentColor = tokens.palette.ink,
                        useMono = true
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
    selectMode: Boolean = false,
    isSelected: Boolean = false,
    showRawSpecs: Boolean = true,
    onToggleSelect: () -> Unit = {},
    onPlay: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEditTags: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    var menuOpen by remember { mutableStateOf(false) }

    @OptIn(ExperimentalFoundationApi::class)
    OrngCard(
        containerColor = if (isCurrent) tokens.palette.cardHighlight else tokens.palette.surface,
        modifier = Modifier.combinedClickable(
            onClick = { if (selectMode) onToggleSelect() else onPlay() },
            onLongClick = { menuOpen = true }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectMode) {
                Checkbox(checked = isSelected, onCheckedChange = { onToggleSelect() })
                Spacer(Modifier.width(4.dp))
            }
            GenerativeAlbumCover(track = track, size = 50.dp, cornerRadius = 12.dp)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                HighlightedText(
                    text = track.title,
                    query = query,
                    highlightColor = tokens.palette.accent,
                    baseColor = tokens.palette.ink
                )
                Text(
                    text = "${track.artist} · ${track.album}",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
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
                        color = tokens.palette.inkMuted,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (track.isFavorite) tokens.palette.accent else tokens.palette.inkMuted
                )
            }
            IconButton(
                onClick = { menuOpen = true },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "Track options", tint = tokens.palette.inkMuted)
            }
        }
    }

    // Docked Neo-Brutalist Track Options Bottom Sheet (replaces tiny floating DropdownMenu!)
    if (menuOpen) {
        @OptIn(ExperimentalMaterial3Api::class)
        val trackSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        @OptIn(ExperimentalMaterial3Api::class)
        ModalBottomSheet(
            onDismissRequest = { menuOpen = false },
            sheetState = trackSheetState,
            containerColor = tokens.palette.bg,
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            dragHandle = null
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(2.6.dp, tokens.palette.borderColor, RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.palette.cardHighlight)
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
                        .background(tokens.palette.borderColor)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple("Play Next in Queue", Icons.Rounded.PlaylistAdd, Color(0xFFCCFF00)) to { menuOpen = false; onPlayNext() },
                        Triple("Add to End of Queue", Icons.Rounded.QueueMusic, Color(0xFF7CD4FF)) to { menuOpen = false; onAddToQueue() },
                        Triple(
                            if (track.isFavorite) "Remove from Favorites" else "Add to Favorites",
                            if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            Color(0xFFFF9DE2)
                        ) to { menuOpen = false; onToggleFavorite() },
                        Triple("Edit Tags, Credits & Cover Art", Icons.Rounded.FolderOpen, Color(0xFFFFD84D)) to { menuOpen = false; onEditTags() }
                    ).forEach { (spec, action) ->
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

/**
 * CD Cover Jewel Case Showcase — 2-column acrylic CD cases with tactile left spine hinge,
 * peeking metallic CD rim, and instant 1-tap playback.
 */
@Composable
private fun CdCoverShowcaseGrid(
    tracks: List<TrackEntity>,
    currentTrackId: String?,
    onPlayAlbum: (List<TrackEntity>) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val albumGroups = remember(tracks) {
        tracks.groupBy { it.album.ifBlank { "Singles" } }.entries.toList()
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
        albumGroups.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { (albumName, albumTracks) ->
                    val lead = albumTracks.first()
                    val isPlayingAlbum = albumTracks.any { it.id == currentTrackId }
                    val pastel = tokens.folderPastels[abs(albumName.hashCode()) % tokens.folderPastels.size]
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 4.dp, bottom = 4.dp)
                            .bouncyClick { onPlayAlbum(albumTracks) }
                    ) {
                        // Hard Neo-Brutalist offset shadow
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
                                .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                        ) {
                            // Clear Acrylic Jewel Case Frame with left hinge bar
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(136.dp)
                                    .background(pastel)
                            ) {
                                // Left transparent plastic spine ridges
                                Column(
                                    modifier = Modifier
                                        .width(18.dp)
                                        .fillMaxHeight()
                                        .background(Color.White.copy(alpha = 0.65f))
                                        .border(1.5.dp, tokens.palette.ink),
                                    verticalArrangement = Arrangement.SpaceEvenly,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    repeat(6) {
                                        Box(
                                            Modifier
                                                .width(10.dp)
                                                .height(2.dp)
                                                .background(tokens.palette.ink.copy(alpha = 0.45f))
                                        )
                                    }
                                }
                                // Album Artwork + Peeking Silver CD Edge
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
                                    // Crisp Codec Stamp
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(if (isPlayingAlbum) tokens.palette.accent else Color(0xFF141218))
                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (isPlayingAlbum) "SPIN" else lead.codec.take(4),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.5.dp, tokens.palette.ink)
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
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/**
 * Editorial Photo Book Spread — 2-page Neo-Brutalist zine & polaroid album booklet view.
 */
@Composable
private fun PhotoBookShowcaseSpread(
    tracks: List<TrackEntity>,
    currentTrackId: String?,
    onPlayAlbum: (List<TrackEntity>) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val albumGroups = remember(tracks) {
        tracks.groupBy { it.album.ifBlank { "Singles" } }.entries.toList()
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
                faceColor = Color(0xFFFFFBF2),
                extrudeColor = if (isActive) tokens.palette.accent else pageTint,
                modifier = Modifier.bouncyClick { onPlayAlbum(albumTracks) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    // Left Book Page: Taped Polaroid Frame
                    Column(
                        modifier = Modifier
                            .weight(0.45f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White)
                            .border(2.dp, Color(0xFF141218), RoundedCornerShape(8.dp))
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
                            text = "PG.${String.format("%02d", pageIdx + 1)} · ${lead.year}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.sp
                            ),
                            color = Color(0xFF141218)
                        )
                    }
                    // Center Book Binding Fold Line
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .height(142.dp)
                            .background(Color(0xFF141218).copy(alpha = 0.25f))
                    )
                    // Right Book Page: Tracklist & Editorial Notes
                    Column(
                        modifier = Modifier.weight(0.55f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        OrngPillBadge(
                            text = if (isActive) "NOW SPINNING" else "${albumTracks.size} TRACKS · ${lead.genre.take(10).uppercase()}",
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
                            color = Color(0xFF141218),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = lead.artist,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                            color = Color(0xFF4A4554),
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
                                    color = Color(0xFF141218),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (albumTracks.size > 4) {
                            Text(
                                text = "+ ${albumTracks.size - 4} more tracks...",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                color = Color(0xFF6B6575)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 3D Vinyl Flip Deck — vertical stacked perspective album sleeves directly inspired by the
 * stacked vinyl showcase photo. Tap any tilted sleeve to bring it into focus or tap again to spin!
 */
@Composable
private fun VinylFlipDeck3D(
    tracks: List<TrackEntity>,
    currentTrackId: String?,
    onPlayAlbum: (List<TrackEntity>) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val albumGroups = remember(tracks) {
        tracks.groupBy { it.album.ifBlank { "Singles" } }.entries.toList()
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
    var focusedIdx by remember(albumGroups.size) { mutableStateOf(0) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        albumGroups.forEachIndexed { idx, (albumName, albumTracks) ->
            val lead = albumTracks.first()
            val isFocused = idx == focusedIdx
            val distance = idx - focusedIdx
            val tiltX = when {
                isFocused -> 0f
                distance < 0 -> 36f
                else -> -36f
            }
            val sleeveColor = tokens.folderPastels[idx % tokens.folderPastels.size]
            val sleeveHeight = if (isFocused) 186.dp else 72.dp

            Box(
                modifier = Modifier
                    .fillMaxWidth(if (isFocused) 0.98f else 0.88f)
                    .height(sleeveHeight)
                    .graphicsLayer {
                        rotationX = tiltX
                        cameraDistance = 14f * density
                    }
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isFocused) tokens.palette.surface else sleeveColor)
                    .border(
                        width = if (isFocused) 2.6.dp else 2.dp,
                        color = tokens.palette.ink,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable {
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
                        // Vinyl Sleeve + Peeking Black 33 RPM Record
                        Box(modifier = Modifier.size(144.dp), contentAlignment = Alignment.CenterStart) {
                            // Peeking Vinyl Record
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .size(118.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF15131B))
                                    .border(2.dp, tokens.palette.ink, CircleShape),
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

