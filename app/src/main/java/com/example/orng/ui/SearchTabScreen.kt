package com.example.orng.ui

import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.auth.GoogleAccountSnapshot
import com.example.orng.data.LyricsEntity
import com.example.orng.data.PlaylistEntity
import com.example.orng.data.PlaylistTrackCrossRef
import com.example.orng.data.TrackEntity
import com.example.orng.data.TrackSanitizer
import com.example.orng.online.CatalogAlbumCard
import com.example.orng.online.CatalogArtistChipCard
import com.example.orng.online.CatalogVideoCard
import com.example.orng.online.DownloadTaskProgress
import com.example.orng.online.OfflineDownloadItem
import com.example.orng.online.OfflineMediaDownloader
import com.example.orng.online.StreamAlbumDetailScreen
import com.example.orng.online.StreamArtistDetailScreen
import com.example.orng.online.YouTubeCatalogService
import com.example.orng.online.YouTubeMusicService
import com.example.orng.online.YtAlbumItem
import com.example.orng.online.YtArtistItem
import com.example.orng.online.YtMusicItem
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.Normalizer
import java.util.Locale

private enum class SearchScope(val label: String, val chipColor: Color) {
    ALL("All", Color(0xFFCCFF00)),
    ONLINE("Online Audio", Color(0xFFFF9DE2)),
    VIDEOS("Video", Color(0xFF7CD4FF)),
    SONGS("Local Songs", Color(0xFFA8F5D4)),
    ALBUMS("Albums", Color(0xFFFFD84D)),
    ARTISTS("Artists", Color(0xFFC7B8FF)),
    FOLDERS("Folders", Color(0xFF8CFF9B)),
    PLAYLISTS("Playlists", Color(0xFFFF9F68)),
    LYRICS("Lyrics", Color(0xFFFFB3EB))
}

private enum class LocalSearchSort(val id: String, val label: String) {
    RELEVANCE("relevance", "RELEVANCE"),
    TITLE("title", "TITLE A-Z"),
    MOST_PLAYED("plays", "MOST PLAYED"),
    DURATION("duration", "DURATION")
}

private enum class OfflineVaultFilter(val label: String) {
    ALL("ALL"),
    AUDIO("M4A"),
    VIDEO("MP4")
}

@OptIn(ExperimentalFoundationApi::class)
private fun Modifier.searchMarquee(): Modifier = this.basicMarquee(
    iterations = Int.MAX_VALUE,
    initialDelayMillis = 850,
    repeatDelayMillis = 1200,
    spacing = MarqueeSpacing(28.dp),
    velocity = 34.dp
)

private fun formatEtaLabel(etaSec: Int): String = when {
    etaSec <= 0 -> ""
    etaSec < 60 -> "${etaSec}s left"
    else -> "${etaSec / 60}m ${etaSec % 60}s left"
}

/**
 * High-Precision Search Relevance & Noise Filter Engine:
 * Filters out reaction videos, interviews, 1-hour loops, tutorials, shorts, and unofficial spam
 *   uploads from Online Tracks unless the user explicitly searched for them.
 * Strictly separates official audio tracks from music videos and live/compilation uploads.
 * Deduplicates & ranks Online Albums and Online Artists by exact/prefix/token match.
 */
private object SearchRelevanceRanker {

    private val nonSongNoiseTerms = listOf(
        "reaction", "reacts to", "review", "interview", "podcast", "unboxing",
        "1 hour", "10 hours", "looped", "slowed", "sped up", "nightcore", "8d audio",
        "karaoke", "instrumental", "tutorial", "guitar lesson", "piano cover",
        "drum cover", "vocal coach", "explained", "meaning", "behind the scenes",
        "making of", "teaser", "trailer", "#shorts", "shorts", "fancam",
        "lyric prank", "mashup", "full album", "megamix", "nonstop"
    )

    private val spamArtistChannelTerms = listOf(
        "lyrics", "lyric", "karaoke", "covers", "nightcore", "8d", "slowed",
        "playlist", "compilation", "top hits", "music box", "reaction", "fancam"
    )

    private val videoIndicatorTerms = listOf(
        "official music video", "official video", "music video", "m/v", " mv",
        "live performance", "concert", "dance practice", "performance video",
        "stage mix", "music bank", "inkigayo", "m countdown", "tiny desk", "vevo live"
    )

    fun normalize(raw: String): String {
        val nfd = Normalizer.normalize(raw.trim(), Normalizer.Form.NFD)
        return nfd
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9\\s\\u3040-\\u30ff\\u4e00-\\u9fff\\uac00-\\ud7af]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun tokensOf(norm: String): List<String> =
        norm.split(' ').filter { it.length >= 2 }

    private fun upgradeThumbUrl(url: String, videoId: String): String {
        val trimmed = url.trim()
        if (trimmed.isBlank()) {
            return if (videoId.length == 11) "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" else ""
        }
        return when {
            trimmed.contains("/default.jpg") -> trimmed.replace("/default.jpg", "/hqdefault.jpg")
            trimmed.contains("/mqdefault.jpg") -> trimmed.replace("/mqdefault.jpg", "/hqdefault.jpg")
            else -> trimmed
        }
    }

    fun rankOnlineMedia(
        rawItems: List<YtMusicItem>,
        rawQuery: String,
        videosOnly: Boolean
    ): Pair<List<YtMusicItem>, List<YtMusicItem>> {
        if (rawItems.isEmpty()) return emptyList<YtMusicItem>() to emptyList()
        val normQuery = normalize(rawQuery)
        val qTokens = tokensOf(normQuery)
        val queryLow = rawQuery.trim().lowercase(Locale.US)

        val seenVideoIds = mutableSetOf<String>()
        val seenTrackKeys = mutableSetOf<String>()

        val scored = rawItems.mapNotNull { rawItem ->
            if (rawItem.videoId.isBlank() || !seenVideoIds.add(rawItem.videoId)) return@mapNotNull null
            val upgradedItem = rawItem.copy(
                thumbnailUrl = upgradeThumbUrl(rawItem.thumbnailUrl, rawItem.videoId)
            )
            val normTitle = normalize(upgradedItem.title)
            val normArtist = normalize(upgradedItem.artist)
            val normAlbum = normalize(upgradedItem.album)
            val combined = "$normTitle $normArtist $normAlbum"
            val rawLower = "${upgradedItem.title} ${upgradedItem.artist} ${upgradedItem.album}".lowercase(Locale.US)

            // Gentle ranking preference for studio masters while KEEPING non-official covers, live stages, remixes,
            // slowed/reverb, lyric videos & fan uploads 100% visible and playable
            var noisePenalty = 0
            for (term in nonSongNoiseTerms) {
                if (rawLower.contains(term) && !queryLow.contains(term)) {
                    noisePenalty += 14
                }
            }

            // Only gently down-rank ultra-short (<15s) or >45min compilations
            val dur = upgradedItem.durationSec
            if (!videosOnly && dur > 0L) {
                if (dur < 15L) noisePenalty += 35
                if (dur > 2_700L) noisePenalty += 40
            }

            var score = 100 - noisePenalty
            if (normQuery.isNotBlank()) {
                when {
                    normTitle == normQuery -> score += 160
                    normTitle.startsWith(normQuery) -> score += 105
                    normTitle.contains(normQuery) -> score += 75
                }
                when {
                    normArtist == normQuery -> score += 120
                    normArtist.startsWith(normQuery) -> score += 80
                    normArtist.contains(normQuery) -> score += 55
                }
                if (qTokens.isNotEmpty()) {
                    val matchedTokens = qTokens.count { tok -> combined.contains(tok) }
                    score += matchedTokens * 28
                    if (matchedTokens == qTokens.size) score += 45
                    if (matchedTokens == 0) score -= 85
                }
            }

            // Song-like duration sweet spot (1m 15s .. 7m 30s)
            if (dur in 75L..450L) score += 28

            // Official studio master & verified accurate metadata priority
            val hasCleanAlbum = upgradedItem.album.isNotBlank() &&
                !upgradedItem.album.equals("YouTube Music", ignoreCase = true) &&
                !upgradedItem.album.equals("Official Video", ignoreCase = true) &&
                !upgradedItem.album.equals("Music Video", ignoreCase = true)
            val isOfficialStudioRelease = !upgradedItem.isVideo && (
                upgradedItem.album.equals("Official Audio", ignoreCase = true) ||
                    upgradedItem.artist.endsWith("- Topic", ignoreCase = true) ||
                    hasCleanAlbum
                )
            if (isOfficialStudioRelease) {
                score += 110
            }
            if (hasCleanAlbum) {
                score += 45
            }
            // Down-rank unofficial lyric/fan/cover channels when an official release exists
            val isUnofficialChannel = spamArtistChannelTerms.any { term -> normArtist.contains(term) }
            if (isUnofficialChannel && !queryLow.contains("lyric") && !queryLow.contains("cover") && !queryLow.contains("karaoke")) {
                score -= 75
            }
            // Clean metadata reward: title does not contain messy channel spam brackets like "[Lyrics]" or "(Official MV)"
            val hasMessyVideoBracket = rawLower.contains("lyrics") ||
                rawLower.contains("lyric video") ||
                rawLower.contains("color coded") ||
                rawLower.contains("audio only") ||
                rawLower.contains("hd audio")
            if (hasMessyVideoBracket && !queryLow.contains("lyric")) {
                score -= 48
            }

            val looksLikeVideo = videosOnly ||
                upgradedItem.isVideo ||
                videoIndicatorTerms.any { kw -> rawLower.contains(kw) }

            val normalizedKey = if (upgradedItem.videoId.length == 11) {
                "vid_${upgradedItem.videoId}|$looksLikeVideo"
            } else {
                "${normArtist.take(24)}|${normTitle.take(36)}|$looksLikeVideo"
            }
            if (!seenTrackKeys.add(normalizedKey)) return@mapNotNull null

            Triple(upgradedItem.copy(isVideo = looksLikeVideo), score, looksLikeVideo)
        }

        if (videosOnly) {
            val vids = scored
                .sortedByDescending { it.second }
                .map { it.first }
            return emptyList<YtMusicItem>() to vids
        }

        // Keep both official studio releases (ranked highest) and non-official covers/live/alternates accessible
        val tracks = scored
            .filter { !it.third }
            .sortedByDescending { it.second }
            .map { it.first }

        val videos = scored
            .filter { it.third }
            .sortedByDescending { it.second }
            .map { it.first }

        return tracks to videos
    }

    fun rankOnlineAlbums(rawAlbums: List<YtAlbumItem>, rawQuery: String): List<YtAlbumItem> {
        if (rawAlbums.isEmpty()) return emptyList()
        val normQuery = normalize(rawQuery)
        val qTokens = tokensOf(normQuery)
        val seenIds = mutableSetOf<String>()
        val seenTitles = mutableSetOf<String>()

        return rawAlbums
            .filter { alb ->
                alb.title.isNotBlank() &&
                    seenIds.add(alb.browseId.ifBlank { alb.title }) &&
                    seenTitles.add(normalize(alb.title))
            }
            .sortedByDescending { alb ->
                val nt = normalize(alb.title)
                var score = 50
                if (normQuery.isNotBlank()) {
                    when {
                        nt == normQuery -> score += 150
                        nt.startsWith(normQuery) -> score += 95
                        nt.contains(normQuery) -> score += 65
                    }
                    if (qTokens.isNotEmpty()) {
                        val hits = qTokens.count { nt.contains(it) }
                        score += hits * 30
                        if (hits == qTokens.size) score += 40
                    }
                }
                score
            }
            .take(16)
    }

    fun rankOnlineArtists(rawArtists: List<YtArtistItem>, rawQuery: String): List<YtArtistItem> {
        if (rawArtists.isEmpty()) return emptyList()
        val normQuery = normalize(rawQuery)
        val qTokens = tokensOf(normQuery)
        val queryLow = rawQuery.trim().lowercase(Locale.US)
        val seenIds = mutableSetOf<String>()
        val seenNames = mutableSetOf<String>()

        return rawArtists
            .filter { art ->
                val cleanName = art.name.trim()
                val lowName = cleanName.lowercase(Locale.US)
                val isSpamChannel = spamArtistChannelTerms.any { term ->
                    lowName.contains(term) && !queryLow.contains(term)
                }
                cleanName.isNotBlank() &&
                    !isSpamChannel &&
                    seenIds.add(art.browseId.ifBlank { cleanName }) &&
                    seenNames.add(normalize(cleanName))
            }
            .sortedByDescending { art ->
                val nn = normalize(art.name)
                var score = 60
                if (normQuery.isNotBlank()) {
                    when {
                        nn == normQuery -> score += 180
                        nn.startsWith(normQuery) -> score += 110
                        nn.contains(normQuery) -> score += 75
                    }
                    if (qTokens.isNotEmpty()) {
                        val hits = qTokens.count { nn.contains(it) }
                        score += hits * 32
                        if (hits == qTokens.size) score += 45
                    }
                }
                score
            }
            .take(14)
    }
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
    onDownloadYouTubeMedia: (YtMusicItem, Boolean) -> Unit = { _, _ -> },
    onOpenSongDetector: () -> Unit = {}
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val view = LocalView.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val cleanTracks = remember(tracks) { TrackSanitizer.filterCleanTracks(tracks) }

    var query by remember { mutableStateOf("") }
    var activeScope by remember { mutableStateOf(SearchScope.ALL) }
    var localSort by remember { mutableStateOf(LocalSearchSort.RELEVANCE) }
    var hiResLocalOnly by remember { mutableStateOf(false) }
    var syncedLyricsLocalOnly by remember { mutableStateOf(false) }
    var offlineVaultFilter by remember { mutableStateOf(OfflineVaultFilter.ALL) }

    var onlineResults by remember { mutableStateOf<List<YtMusicItem>>(emptyList()) }
    var onlineAlbums by remember { mutableStateOf<List<YtAlbumItem>>(emptyList()) }
    var onlineArtists by remember { mutableStateOf<List<YtArtistItem>>(emptyList()) }
    var onlinePlaylistTitle by remember { mutableStateOf<String?>(null) }
    var onlineLoading by remember { mutableStateOf(false) }

    var isVoiceListening by remember { mutableStateOf(false) }
    var longPressedItem by remember { mutableStateOf<YtMusicItem?>(null) }
    var activeOnlineAlbum by remember { mutableStateOf<YtAlbumItem?>(null) }
    var activeOnlineArtist by remember { mutableStateOf<YtArtistItem?>(null) }
    var albumReturnArtist by remember { mutableStateOf<YtArtistItem?>(null) }
    var resolvingNavigationLabel by remember { mutableStateOf<String?>(null) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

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

    LaunchedEffect(statusBanner) {
        if (statusBanner != null) {
            delay(2_100L)
            statusBanner = null
        }
    }

    BackHandler(enabled = activeOnlineAlbum != null || activeOnlineArtist != null || isVoiceListening) {
        when {
            isVoiceListening -> {
                isVoiceListening = false
                runCatching { speechRecognizer?.stopListening() }
            }
            activeOnlineAlbum != null -> {
                activeOnlineAlbum = null
                if (albumReturnArtist != null) {
                    activeOnlineArtist = albumReturnArtist
                    albumReturnArtist = null
                }
            }
            activeOnlineArtist != null -> {
                activeOnlineArtist = null
            }
        }
    }

    val recentSearches = remember(recentSearchesJson) {
        runCatching { Json.decodeFromString<List<String>>(recentSearchesJson) }.getOrDefault(emptyList())
    }

    val downloadedAudioIds = remember(offlineDownloads) {
        offlineDownloads.filter { !it.isVideo }.map { it.videoId }.toSet()
    }
    val downloadedVideoIds = remember(offlineDownloads) {
        offlineDownloads.filter { it.isVideo }.map { it.videoId }.toSet()
    }
    val filteredOfflineVault = remember(offlineDownloads, offlineVaultFilter) {
        when (offlineVaultFilter) {
            OfflineVaultFilter.ALL -> offlineDownloads
            OfflineVaultFilter.AUDIO -> offlineDownloads.filter { !it.isVideo }
            OfflineVaultFilter.VIDEO -> offlineDownloads.filter { it.isVideo }
        }
    }

    val topPlayedLocal = remember(cleanTracks) {
        cleanTracks
            .filter { it.playCount > 0 || it.isFavorite }
            .sortedByDescending { it.playCount * 10 + if (it.isFavorite) 25 else 0 }
            .take(10)
    }

    val topLocalGenres = remember(cleanTracks) {
        cleanTracks
            .map { it.genre.trim() }
            .filter { it.isNotBlank() && !it.equals("Unknown", ignoreCase = true) }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(6)
            .map { it.key }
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
        val updated = (listOf(clean) + recentSearches.filterNot { it.equals(clean, ignoreCase = true) }).take(12)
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

    fun openAlbumForTrack(track: YtMusicItem) {
        scope.launch {
            resolvingNavigationLabel = "OPENING ALBUM..."
            val album = runCatching { YouTubeCatalogService.resolveAlbumForTrack(track) }.getOrNull()
            resolvingNavigationLabel = null
            if (album != null) {
                albumReturnArtist = activeOnlineArtist
                activeOnlineArtist = null
                activeOnlineAlbum = album
            } else {
                statusBanner = "ALBUM DETAILS UNAVAILABLE FOR THIS TRACK"
            }
        }
    }

    fun openArtistForTrack(track: YtMusicItem) {
        scope.launch {
            resolvingNavigationLabel = "OPENING ARTIST..."
            val artist = runCatching { YouTubeCatalogService.resolveArtistForTrack(track) }.getOrNull()
            resolvingNavigationLabel = null
            if (artist != null) {
                albumReturnArtist = null
                activeOnlineAlbum = null
                activeOnlineArtist = artist
            } else {
                statusBanner = "ARTIST CHANNEL UNAVAILABLE FOR THIS TRACK"
            }
        }
    }

    suspend fun fetchOnlineQuery(clean: String, scopeMode: SearchScope) {
        onlineLoading = true
        val plId = YouTubeMusicService.extractPlaylistId(clean)
        if (plId != null) {
            val (plTitle, plItems) = YouTubeMusicService.fetchYouTubePlaylistItems(clean)
            onlinePlaylistTitle = plTitle
            onlineResults = plItems
            onlineAlbums = emptyList()
            onlineArtists = emptyList()
        } else {
            onlinePlaylistTitle = null
            val wantAlbums = scopeMode == SearchScope.ALL || scopeMode == SearchScope.ONLINE || scopeMode == SearchScope.ALBUMS
            val wantArtists = scopeMode == SearchScope.ALL || scopeMode == SearchScope.ONLINE || scopeMode == SearchScope.ARTISTS

            coroutineScope {
                val officialSongsDef = async<List<YtMusicItem>> {
                    if (scopeMode != SearchScope.VIDEOS) {
                        runCatching { YouTubeCatalogService.searchOfficialSongs(clean) }.getOrDefault(emptyList())
                    } else {
                        emptyList()
                    }
                }
                val mediaDef = async<List<YtMusicItem>> {
                    runCatching {
                        YouTubeMusicService.searchMusic(clean, videosOnly = scopeMode == SearchScope.VIDEOS)
                    }.getOrDefault(emptyList())
                }
                val albumsDef = async<List<YtAlbumItem>> {
                    if (wantAlbums) {
                        runCatching { YouTubeCatalogService.searchAlbums(clean) }.getOrDefault(emptyList())
                    } else {
                        emptyList()
                    }
                }
                val artistsDef = async<List<YtArtistItem>> {
                    if (wantArtists) {
                        runCatching { YouTubeCatalogService.searchArtists(clean) }.getOrDefault(emptyList())
                    } else {
                        emptyList()
                    }
                }

                // Put official YouTube Music studio releases (clean Song Title + exact Artist Name + Album metadata) FIRST
                val officialSongs = officialSongsDef.await().map { song ->
                    song.copy(
                        isVideo = false,
                        album = song.album.ifBlank { "Official Audio" }
                    )
                }
                val genericMedia = mediaDef.await()
                val merged = LinkedHashMap<String, YtMusicItem>()
                officialSongs.forEach { if (it.videoId.isNotBlank()) merged.putIfAbsent(it.videoId, it) }
                genericMedia.forEach { if (it.videoId.isNotBlank()) merged.putIfAbsent(it.videoId, it) }

                onlineResults = merged.values.toList()
                onlineAlbums = SearchRelevanceRanker.rankOnlineAlbums(albumsDef.await(), clean)
                onlineArtists = SearchRelevanceRanker.rankOnlineArtists(artistsDef.await(), clean)
            }
        }
        onlineLoading = false
    }

    fun runOnlineSearch(term: String) {
        val clean = term.trim()
        if (clean.length < 2) {
            onlineResults = emptyList()
            onlineAlbums = emptyList()
            onlineArtists = emptyList()
            onlinePlaylistTitle = null
            return
        }
        scope.launch {
            fetchOnlineQuery(clean, activeScope)
        }
    }

    fun toggleVoiceSearch() {
        val sr = speechRecognizer ?: run {
            statusBanner = "VOICE SEARCH UNAVAILABLE ON THIS DEVICE"
            return
        }
        if (isVoiceListening) {
            isVoiceListening = false
            runCatching { sr.stopListening() }
            return
        }
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        isVoiceListening = true
        statusBanner = "LISTENING — SAY A SONG, ARTIST OR LYRIC..."
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
            override fun onError(error: Int) {
                isVoiceListening = false
                statusBanner = if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                    "GRANT MICROPHONE PERMISSION FOR VOICE SEARCH"
                } else {
                    "NO SPEECH DETECTED — TAP MIC TO TRY AGAIN"
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim()
                if (!partial.isNullOrBlank()) query = partial
            }
            override fun onResults(results: Bundle?) {
                isVoiceListening = false
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim()
                if (!spoken.isNullOrBlank()) {
                    query = spoken
                    recordRecent(spoken)
                    runOnlineSearch(spoken)
                    statusBanner = "SEARCHING: \"${spoken.uppercase(Locale.US)}\""
                }
            }
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        runCatching { sr.startListening(intent) }.onFailure {
            isVoiceListening = false
            statusBanner = "GRANT MICROPHONE PERMISSION FOR VOICE SEARCH"
        }
    }

    val showOnlineSection = activeScope == SearchScope.ALL ||
        activeScope == SearchScope.ONLINE ||
        activeScope == SearchScope.VIDEOS ||
        activeScope == SearchScope.ALBUMS ||
        activeScope == SearchScope.ARTISTS

    LaunchedEffect(query, activeScope) {
        val clean = query.trim()
        if (clean.length >= 2 && showOnlineSection) {
            delay(340L)
            fetchOnlineQuery(clean, activeScope)
        } else if (clean.isEmpty()) {
            onlineResults = emptyList()
            onlineAlbums = emptyList()
            onlineArtists = emptyList()
            onlinePlaylistTitle = null
            onlineLoading = false
        }
    }

    // Precision relevance-ranked partitioning: Official Audio Tracks strictly before Music Videos
    val (onlineTracks, onlineVideos) = remember(onlineResults, query, activeScope) {
        SearchRelevanceRanker.rankOnlineMedia(
            rawItems = onlineResults,
            rawQuery = query,
            videosOnly = activeScope == SearchScope.VIDEOS
        )
    }

    val lyricsByTrack = remember(lyrics) { lyrics.associateBy { it.trackId } }
    val q = query.trim().lowercase(Locale.US)
    val qTokens = remember(q) { q.split(Regex("\\s+")).filter { it.length >= 2 } }

    val quickSuggestions = remember(q, cleanTracks, recentSearches) {
        if (q.length !in 1..24) emptyList()
        else {
            val pool = buildList {
                recentSearches.forEach { add(it) }
                cleanTracks.forEach { t ->
                    if (t.artist.isNotBlank() && !t.artist.equals("Unknown Artist", ignoreCase = true)) add(t.artist)
                    if (t.album.isNotBlank() && !t.album.equals("Single", ignoreCase = true)) add(t.album)
                    if (t.genre.isNotBlank() && !t.genre.equals("Unknown", ignoreCase = true)) add(t.genre)
                }
            }
            pool.distinctBy { it.lowercase(Locale.US) }
                .filter { cand ->
                    val low = cand.lowercase(Locale.US)
                    low.contains(q) && !low.equals(q)
                }
                .take(6)
        }
    }

    val matchingSongs = remember(cleanTracks, q, qTokens, lyricsByTrack, localSort, hiResLocalOnly, syncedLyricsLocalOnly) {
        if (q.isEmpty()) emptyList()
        else {
            val raw = cleanTracks.filter { t ->
                val hasLrc = lyricsByTrack[t.id]?.lrcText?.contains("[") == true
                if (hiResLocalOnly && !t.isHiRes) return@filter false
                if (syncedLyricsLocalOnly && !hasLrc) return@filter false

                val haystack = buildString {
                    append(t.title.lowercase(Locale.US)).append(' ')
                    append(t.artist.lowercase(Locale.US)).append(' ')
                    append(t.album.lowercase(Locale.US)).append(' ')
                    append(t.genre.lowercase(Locale.US)).append(' ')
                    append(t.moodTags.lowercase(Locale.US)).append(' ')
                    lyricsByTrack[t.id]?.lrcText?.lowercase(Locale.US)?.let { append(it) }
                }
                if (haystack.contains(q)) true
                else qTokens.size >= 2 && qTokens.all { tok -> haystack.contains(tok) }
            }
            when (localSort) {
                LocalSearchSort.RELEVANCE -> raw.sortedByDescending { t ->
                    var score = 0
                    val tLow = t.title.lowercase(Locale.US)
                    val aLow = t.artist.lowercase(Locale.US)
                    if (tLow == q) score += 120
                    else if (tLow.startsWith(q)) score += 70
                    else if (tLow.contains(q)) score += 45
                    if (aLow == q) score += 60
                    else if (aLow.contains(q)) score += 30
                    if (t.album.lowercase(Locale.US).contains(q)) score += 18
                    if (t.isHiRes) score += 10
                    if (t.isFavorite) score += 8
                    score
                }
                LocalSearchSort.TITLE -> raw.sortedBy { it.title.lowercase(Locale.US) }
                LocalSearchSort.MOST_PLAYED -> raw.sortedByDescending { it.playCount }
                LocalSearchSort.DURATION -> raw.sortedByDescending { it.durationMs }
            }
        }
    }

    val matchingAlbums = remember(cleanTracks, q) {
        if (q.isEmpty()) emptyList()
        else cleanTracks.groupBy { it.album }.entries
            .filter { (alb, list) ->
                alb.lowercase(Locale.US).contains(q) || list.any { it.artist.lowercase(Locale.US).contains(q) }
            }
            .take(12)
    }
    val matchingArtists = remember(cleanTracks, q) {
        if (q.isEmpty()) emptyList()
        else cleanTracks.groupBy { it.artist }.entries
            .filter { (art, _) -> art.lowercase(Locale.US).contains(q) }
            .take(12)
    }
    val matchingFolders = remember(cleanTracks, q) {
        if (q.isEmpty()) emptyList()
        else cleanTracks.groupBy { it.folderLabel }.entries
            .filter { (fld, _) -> fld.lowercase(Locale.US).contains(q) }
            .take(12)
    }
    val matchingPlaylists = remember(playlists, q) {
        if (q.isEmpty()) emptyList()
        else playlists.filter { it.name.lowercase(Locale.US).contains(q) }
    }
    val matchingLyricTracks = remember(cleanTracks, lyricsByTrack, q) {
        if (q.isEmpty()) emptyList()
        else cleanTracks.mapNotNull { t ->
            val lrc = lyricsByTrack[t.id]?.lrcText ?: return@mapNotNull null
            if (lrc.isBlank()) return@mapNotNull null
            val snippet = lrc.lines()
                .map { it.replace(Regex("\\[[^\\]]*]"), "").replace(Regex("<[^>]*>"), "").trim() }
                .firstOrNull { line -> line.isNotBlank() && line.lowercase(Locale.US).contains(q) }
            if (snippet != null || t.title.lowercase(Locale.US).contains(q)) t to (snippet ?: "Synced lyrics ready") else null
        }
    }

    val hasAnyResults = onlineTracks.isNotEmpty() ||
        onlineAlbums.isNotEmpty() ||
        onlineArtists.isNotEmpty() ||
        onlineVideos.isNotEmpty() ||
        matchingSongs.isNotEmpty() ||
        matchingAlbums.isNotEmpty() ||
        matchingArtists.isNotEmpty() ||
        matchingFolders.isNotEmpty() ||
        matchingPlaylists.isNotEmpty() ||
        matchingLyricTracks.isNotEmpty()

    BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val isTablet = maxWidth >= 680.dp
        val horizPad = if (isTablet) 24.dp else 14.dp
        val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 1160.dp)
                .fillMaxSize()
                .brutalElasticOverscroll(),
            // Generous bottom inset so Music Videos & bottom rows never get covered by Now Playing bar
            contentPadding = PaddingValues(
                start = horizPad,
                end = horizPad,
                top = statusBarTop + 10.dp,
                bottom = navBarBottom + if (isTablet) 112.dp else 210.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. redesigned editorial neo-brutal search hero header with animated bounzy detective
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
                            .background(if (tokens.palette.isDark) Color(0xFF141724) else tokens.palette.surface)
                            .border(2.4.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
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
                                    text = "UNIVERSAL AUDIO · VIDEO · CATALOG",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 9.5.sp,
                                        letterSpacing = 0.7.sp
                                    ),
                                    color = if (tokens.palette.isDark) Color(0xFFCCFF00) else tokens.palette.inkMuted,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = "SEARCH",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 1.4.sp
                                    ),
                                    color = tokens.palette.ink,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            BounzeMascotCanvas(
                                mood = if (onlineLoading || isVoiceListening) BounzyMood.RUNNING else BounzyMood.SEARCH_DETECTIVE,
                                accentColor = Color(0xFF7CD4FF),
                                secondaryColor = Color(0xFFFF9DE2),
                                forceLightRim = tokens.palette.isDark,
                                stableBodyColor = true,
                                modifier = Modifier.size(48.dp)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NeoBrutalOptionPill(
                                label = "DETECT SONG",
                                selected = true,
                                selectedColor = Color(0xFFCCFF00),
                                leadingIcon = Icons.Rounded.GraphicEq,
                                onClick = onOpenSongDetector,
                                modifier = Modifier.testTag("search_header_detect_btn")
                            )
                            NeoBrutalOptionPill(
                                label = if (googleAccount.isSignedIn) "GOOGLE SYNCED" else "SIGN IN",
                                selected = true,
                                selectedColor = if (googleAccount.isSignedIn) Color(0xFFFFD84D) else Color(0xFF7CD4FF),
                                leadingIcon = if (googleAccount.isSignedIn) Icons.Rounded.CloudDone else Icons.Rounded.AccountCircle,
                                onClick = onSignInGoogle,
                                modifier = Modifier.testTag("search_header_signin_btn")
                            )
                        }
                    }
                }
            }

            // 1B. status banner
            if (statusBanner != null) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF111111))
                            .border(1.8.dp, Color(0xFFCCFF00), RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = statusBanner.orEmpty(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = Color(0xFFCCFF00),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 1C. active downloads monitor strip
            if (activeDownloads.isNotEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF141620))
                            .border(2.2.dp, Color(0xFFCCFF00), RoundedCornerShape(14.dp))
                            .padding(11.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ACTIVE DOWNLOADS (${activeDownloads.size})",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color(0xFFCCFF00)
                            )
                            if (activeDownloads.size > 1) {
                                OrngPillBadge(
                                    text = "CANCEL ALL",
                                    bgColor = Color(0xFFFF6B6B),
                                    contentColor = Color(0xFF111111),
                                    useMono = true,
                                    modifier = Modifier.bouncyClick {
                                        OfflineMediaDownloader.cancelAllDownloads()
                                        statusBanner = "CANCELLED ALL ACTIVE DOWNLOADS"
                                    }
                                )
                            }
                        }
                        activeDownloads.values.forEach { task ->
                            val etaText = formatEtaLabel(task.etaSeconds)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = task.title,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                            color = Color.White,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = buildString {
                                                append(task.status)
                                                if (etaText.isNotBlank()) append(" · $etaText")
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontSize = 8.5.sp
                                            ),
                                            color = Color(0xFFCBD5E1),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(Color(0xFFFF6B6B))
                                            .clickable {
                                                OfflineMediaDownloader.cancelDownload(task.videoId, task.isVideo)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Cancel download",
                                            tint = Color(0xFF111111),
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color(0xFF282C3D))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(
                                                if (task.progress >= 0f) task.progress.coerceIn(0.05f, 1f) else 0.45f
                                            )
                                            .background(if (task.isVideo) Color(0xFF7CD4FF) else Color(0xFFCCFF00))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. search bar with voice search & clipboard paste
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
                            .coachAnchor("coach_search_bar")
                            .clip(RoundedCornerShape(16.dp))
                            .background(tokens.palette.surface)
                            .border(2.4.dp, tokens.palette.ink, RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                    text = "Tracks, albums, artists, lyrics, or URL...",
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

                        if (query.isEmpty()) {
                            IconButton(
                                onClick = {
                                    val pasted = clipboard.getText()?.text?.trim().orEmpty()
                                    if (pasted.isNotBlank()) {
                                        query = pasted
                                        recordRecent(pasted)
                                        runOnlineSearch(pasted)
                                        statusBanner = "PASTED FROM CLIPBOARD"
                                    } else {
                                        statusBanner = "CLIPBOARD IS EMPTY"
                                    }
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentPaste,
                                    contentDescription = "Paste query or URL",
                                    tint = tokens.palette.inkMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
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

                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (isVoiceListening) Color(0xFFFF6B6B) else tokens.palette.surface2)
                                .border(1.8.dp, tokens.palette.ink, RoundedCornerShape(9.dp))
                                .bouncyClick { toggleVoiceSearch() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isVoiceListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = if (isVoiceListening) "Stop voice search" else "Voice search",
                                tint = if (isVoiceListening) Color(0xFF111111) else tokens.palette.ink,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // 2A. live autocomplete suggestion chips
            if (quickSuggestions.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items((quickSuggestions).distinctBy { "sug_$it" }, key = { "sug_$it" }) { suggestion ->
                            OrngPillBadge(
                                text = suggestion,
                                bgColor = tokens.palette.surface2,
                                contentColor = tokens.palette.ink,
                                modifier = Modifier.bouncyClick {
                                    query = suggestion
                                    recordRecent(suggestion)
                                    runOnlineSearch(suggestion)
                                }
                            )
                        }
                    }
                }
            }

            // 2B. direct link launcher banner
            if (detectedDirectVideoId != null || detectedPlaylistId != null) {
                item {
                    val directItem = remember(detectedDirectVideoId) {
                        detectedDirectVideoId?.let { vid ->
                            YtMusicItem(
                                videoId = vid,
                                title = "Stream ($vid)",
                                artist = "Online",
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
                                    text = if (detectedPlaylistId != null) "PLAYLIST URL DETECTED" else "DIRECT LINK READY",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = Color(0xFFCCFF00)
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
                                                "AUDIO",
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
                                                "VIDEO",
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

            // 3. SCOPE PILLS
            item {
                FlowRow(
                    modifier = Modifier.fillMaxWidth().coachAnchor("coach_search_filters"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SearchScope.entries.forEach { sc ->
                        NeoBrutalOptionPill(
                            label = sc.label,
                            selected = activeScope == sc,
                            selectedColor = sc.chipColor,
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                activeScope = sc
                            },
                            modifier = Modifier.testTag("search_scope_${sc.name}")
                        )
                    }
                }
            }

            // 3A. live result count telemetry ticker + quick refiners when searching
            if (q.length >= 2 && !onlineLoading && hasAnyResults) {
                item {
                    NeoBrutalTickerBar(
                        items = buildList {
                            if (onlineTracks.isNotEmpty()) add("${onlineTracks.size} ONLINE TRACKS")
                            if (onlineAlbums.isNotEmpty()) add("${onlineAlbums.size} ALBUMS")
                            if (onlineArtists.isNotEmpty()) add("${onlineArtists.size} ARTISTS")
                            if (onlineVideos.isNotEmpty()) add("${onlineVideos.size} VIDEOS")
                            if (matchingSongs.isNotEmpty()) add("${matchingSongs.size} LOCAL SONGS")
                            if (matchingLyricTracks.isNotEmpty()) add("${matchingLyricTracks.size} LYRIC HITS")
                        }
                    )
                }
                item {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("official audio", "acoustic", "live", "remix").forEach { modifierTag ->
                            if (!q.contains(modifierTag)) {
                                OrngPillBadge(
                                    text = "+ ${modifierTag.uppercase(Locale.US)}",
                                    bgColor = tokens.palette.surface2,
                                    contentColor = tokens.palette.ink,
                                    useMono = true,
                                    modifier = Modifier.bouncyClick {
                                        val refined = "${query.trim()} $modifierTag"
                                        query = refined
                                        recordRecent(refined)
                                        runOnlineSearch(refined)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 3B. SIGN-IN PROMPT STRIP (when signed out)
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
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF7CD4FF),
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "SIGN IN TO SYNC ONLINE STREAMS",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 9.5.sp
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.fillMaxWidth().searchMarquee()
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

            // 4. discovery, top played local gems, offline vault & recent searches when query is empty
            if (q.isEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "INSTANT MOOD MIXES",
                            style = MaterialTheme.typography.labelLarge.copy(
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
                            YouTubeMusicService.moodPresets.take(8).forEachIndexed { idx, (moodLabel, moodQuery) ->
                                val pillTint = tokens.folderPastels[idx % tokens.folderPastels.size]
                                NeoBrutalOptionPill(
                                    label = moodLabel,
                                    selected = true,
                                    selectedColor = pillTint,
                                    onClick = {
                                        query = moodQuery
                                        recordRecent(moodLabel)
                                        runOnlineSearch(moodQuery)
                                    }
                                )
                            }
                        }
                    }
                }

                if (topLocalGenres.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "YOUR TOP GENRES",
                                style = MaterialTheme.typography.labelLarge.copy(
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
                                topLocalGenres.forEach { genre ->
                                    OrngPillBadge(
                                        text = genre.uppercase(Locale.US),
                                        bgColor = tokens.palette.surface,
                                        contentColor = tokens.palette.ink,
                                        useMono = true,
                                        modifier = Modifier.bouncyClick {
                                            query = genre
                                            activeScope = SearchScope.SONGS
                                            recordRecent(genre)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                if (topPlayedLocal.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "JUMP BACK IN (${topPlayedLocal.size})",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.sp
                                ),
                                color = tokens.palette.inkMuted
                            )
                            OrngPillBadge(
                                text = "SHUFFLE",
                                bgColor = Color(0xFFFFD84D),
                                contentColor = Color(0xFF111111),
                                useMono = true,
                                modifier = Modifier.bouncyClick {
                                    topPlayedLocal.shuffled().let { list ->
                                        list.firstOrNull()?.let { onPlayTrack(it, list) }
                                    }
                                }
                            )
                        }
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items((topPlayedLocal).distinctBy { "jbi_${it.id}" }, key = { "jbi_${it.id}" }) { trk ->
                                OrngCard(
                                    containerColor = if (trk.id == currentTrackId) Color(0xFFCCFF00) else tokens.palette.surface,
                                    onClick = { onPlayTrack(trk, topPlayedLocal) },
                                    modifier = Modifier.width(156.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        GenerativeAlbumCover(
                                            track = trk,
                                            size = 140.dp,
                                            cornerRadius = 8.dp,
                                            modifier = Modifier.fillMaxWidth().height(98.dp)
                                        )
                                        Text(
                                            text = trk.title,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                            color = if (trk.id == currentTrackId) Color(0xFF111111) else tokens.palette.ink,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = trk.artist,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (trk.id == currentTrackId) Color(0xFF282433) else tokens.palette.inkMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (offlineDownloads.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SAVED OFFLINE VAULT (${filteredOfflineVault.size})",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.sp
                                ),
                                color = tokens.palette.inkMuted
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                OfflineVaultFilter.entries.forEach { vf ->
                                    OrngPillBadge(
                                        text = vf.label,
                                        bgColor = if (offlineVaultFilter == vf) Color(0xFFCCFF00) else tokens.palette.surface2,
                                        contentColor = if (offlineVaultFilter == vf) Color(0xFF111111) else tokens.palette.ink,
                                        useMono = true,
                                        modifier = Modifier.bouncyClick { offlineVaultFilter = vf }
                                    )
                                }
                            }
                        }
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items((filteredOfflineVault.take(14)).distinctBy { "off_vault_${it.videoId}_${it.isVideo}" }, key = { "off_vault_${it.videoId}_${it.isVideo}" }) { saved ->
                                val savedThumbUrl = saved.coverLocalPath
                                    ?.takeIf { it.isNotBlank() }
                                    ?: "https://i.ytimg.com/vi/${saved.videoId}/hqdefault.jpg"
                                val ytStub = YtMusicItem(
                                    videoId = saved.videoId,
                                    title = saved.title,
                                    artist = saved.artist,
                                    album = saved.album,
                                    durationSec = saved.durationSec,
                                    thumbnailUrl = savedThumbUrl,
                                    isVideo = saved.isVideo
                                )
                                OrngCard(
                                    containerColor = tokens.palette.surface,
                                    modifier = Modifier
                                        .width(182.dp)
                                        .combinedClickable(
                                            onClick = {
                                                if (saved.isVideo) onWatchYouTubeVideo(ytStub)
                                                else onPlayYouTubeAudio(ytStub)
                                            },
                                            onLongClick = { longPressedItem = ytStub }
                                        )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(92.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .border(1.5.dp, tokens.palette.ink, RoundedCornerShape(8.dp))
                                        ) {
                                            AsyncImage(
                                                model = savedThumbUrl,
                                                contentDescription = saved.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .background(Color(0xD9111111))
                                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                                            ) {
                                                Text(
                                                    text = OfflineMediaDownloader.formatBytes(saved.sizeBytes),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = tokens.monoFont,
                                                        fontWeight = FontWeight.Black,
                                                        fontSize = 8.sp
                                                    ),
                                                    color = Color.White
                                                )
                                            }
                                            if (saved.hasSyncedLyrics) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .background(Color(0xFFFF9DE2))
                                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                                ) {
                                                    Text(
                                                        text = "LRC",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontFamily = tokens.monoFont,
                                                            fontWeight = FontWeight.Black,
                                                            fontSize = 8.sp
                                                        ),
                                                        color = Color(0xFF111111)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = saved.title,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                            color = tokens.palette.ink,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = saved.artist,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tokens.palette.inkMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f).padding(end = 6.dp)
                                            )
                                            OrngPillBadge(
                                                text = if (saved.isVideo) "MP4" else "M4A",
                                                bgColor = Color(0xFFCCFF00),
                                                contentColor = Color(0xFF111111),
                                                useMono = true
                                            )
                                        }
                                    }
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
                    items((recentSearches).distinctBy { "rec_$it" }, key = { "rec_$it" }) { term ->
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
                                    maxLines = 2,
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
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(tokens.palette.surface)
                                    .border(2.4.dp, tokens.palette.ink, RoundedCornerShape(16.dp))
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                BounzeMascotCanvas(
                                    mood = BounzyMood.SEARCH_DETECTIVE,
                                    accentColor = Color(0xFF7CD4FF),
                                    secondaryColor = Color(0xFFFF9DE2),
                                    forceLightRim = tokens.palette.isDark,
                                    stableBodyColor = true,
                                    modifier = Modifier.size(72.dp)
                                )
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
                                        text = "Search local tracks, online albums, artists, lyrics, or paste a stream URL.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.palette.inkMuted
                                    )
                                    if (cleanTracks.isEmpty()) {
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

            // 5. online tracks (strictly first), online albums & artists, and online videos (after tracks)
            if (q.length >= 2 && showOnlineSection) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        ) {
                            Icon(
                                imageVector = if (activeScope == SearchScope.VIDEOS) Icons.Rounded.OndemandVideo else Icons.Rounded.Headphones,
                                contentDescription = null,
                                tint = tokens.palette.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = onlinePlaylistTitle?.uppercase(Locale.US)
                                    ?: when (activeScope) {
                                        SearchScope.VIDEOS -> "MUSIC VIDEOS (${onlineVideos.size})"
                                        SearchScope.ALBUMS -> "ONLINE ALBUMS (${onlineAlbums.size})"
                                        SearchScope.ARTISTS -> "ONLINE ARTISTS (${onlineArtists.size})"
                                        else -> "ONLINE TRACKS (${onlineTracks.size})"
                                    },
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = tokens.palette.ink,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.fillMaxWidth().searchMarquee()
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!onlineLoading) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(tokens.palette.surface2)
                                        .border(1.4.dp, tokens.palette.ink, RoundedCornerShape(7.dp))
                                        .bouncyClick { runOnlineSearch(query) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Refresh online search",
                                        tint = tokens.palette.ink,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            OrngPillBadge(
                                text = when {
                                    onlineLoading -> "SEARCHING"
                                    activeScope == SearchScope.VIDEOS -> "VIDEO"
                                    else -> "TRACKS FIRST"
                                },
                                useMono = true,
                                bgColor = if (activeScope == SearchScope.VIDEOS) Color(0xFF7CD4FF) else Color(0xFFFF9DE2),
                                contentColor = Color(0xFF111111)
                            )
                        }
                    }
                }

                if (onlineLoading) {
                    item {
                        OrngCard {
                            BounzeMascotLoader(
                                label = if (detectedPlaylistId != null) "LOADING PLAYLIST…" else "SEARCHING CATALOG…",
                                mascotSize = 44.dp,
                                compact = true,
                                modifier = Modifier.fillMaxWidth().padding(10.dp)
                            )
                        }
                    }
                } else {
                    // 5A. online audio tracks (strictly before videos)
                    if (onlineTracks.isNotEmpty() && activeScope != SearchScope.ALBUMS && activeScope != SearchScope.ARTISTS) {
                        val topHit = onlineTracks.first()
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

                        val restTracks = onlineTracks.drop(1).take(14)
                        itemsIndexed(restTracks, key = { idx, item -> "yt_trk_${item.videoId}_$idx" }) { _, item ->
                            val isAudioSaved = downloadedAudioIds.contains(item.videoId)
                            val isVideoSaved = downloadedVideoIds.contains(item.videoId)
                            val activeTask = findActiveDownloadTask(item.videoId)

                            OnlineTrackResultRow(
                                item = item,
                                isAudioSaved = isAudioSaved,
                                isVideoSaved = isVideoSaved,
                                activeTask = activeTask,
                                onPlayAudio = {
                                    recordRecent(query)
                                    onPlayYouTubeAudio(item)
                                },
                                onWatchVideo = {
                                    recordRecent(query)
                                    onWatchYouTubeVideo(item)
                                },
                                onLongPress = { longPressedItem = item }
                            )
                        }
                    }

                    // 5B. online artists carousel (clean & ranked)
                    if (onlineArtists.isNotEmpty() && (activeScope == SearchScope.ALL || activeScope == SearchScope.ONLINE || activeScope == SearchScope.ARTISTS)) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ONLINE ARTISTS (${onlineArtists.size})",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = tokens.palette.ink
                                )
                                OrngPillBadge(text = "DISCOGRAPHY", bgColor = Color(0xFFC7B8FF), contentColor = Color(0xFF111111), useMono = true)
                            }
                        }
                        item {
                            if (activeScope == SearchScope.ARTISTS) {
                                // Responsive 2/3/4-column Artist Discovery Grid across phones, foldables & tablets
                                val searchScreenW = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
                                val artistCols = when {
                                    searchScreenW >= 900 -> 4
                                    searchScreenW >= 600 -> 3
                                    else -> 2
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    onlineArtists.chunked(artistCols).forEach { rowArtists ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            rowArtists.forEach { art ->
                                                CatalogArtistChipCard(
                                                    artist = art,
                                                    onClick = {
                                                        recordRecent(query)
                                                        activeOnlineArtist = art
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            repeat((artistCols - rowArtists.size).coerceAtLeast(0)) {
                                                Spacer(Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            } else {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    itemsIndexed(onlineArtists, key = { idx, it -> "on_art_${idx}_${it.browseId}_${it.name}" }) { _, art ->
                                        CatalogArtistChipCard(
                                            artist = art,
                                            onClick = {
                                                recordRecent(query)
                                                activeOnlineArtist = art
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 5C. online albums carousel (clean & ranked)
                    if (onlineAlbums.isNotEmpty() && (activeScope == SearchScope.ALL || activeScope == SearchScope.ONLINE || activeScope == SearchScope.ALBUMS)) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ONLINE ALBUMS (${onlineAlbums.size})",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = tokens.palette.ink
                                )
                                OrngPillBadge(text = "TAP TO OPEN", bgColor = Color(0xFFFFD84D), contentColor = Color(0xFF111111), useMono = true)
                            }
                        }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                itemsIndexed(onlineAlbums, key = { idx, it -> "on_alb_${idx}_${it.browseId}_${it.title}" }) { _, alb ->
                                    CatalogAlbumCard(
                                        album = alb,
                                        onClick = {
                                            recordRecent(query)
                                            albumReturnArtist = null
                                            activeOnlineAlbum = alb
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // 5D. music videos (strictly after tracks, full bottom clearance)
                    if (onlineVideos.isNotEmpty() && activeScope != SearchScope.ALBUMS && activeScope != SearchScope.ARTISTS) {
                        if (activeScope == SearchScope.VIDEOS) {
                            itemsIndexed(onlineVideos.take(16), key = { idx, item -> "yt_vid_row_${item.videoId}_$idx" }) { _, item ->
                                val videoItem = item.copy(isVideo = true)
                                OnlineTrackResultRow(
                                    item = videoItem,
                                    isAudioSaved = downloadedAudioIds.contains(videoItem.videoId),
                                    isVideoSaved = downloadedVideoIds.contains(videoItem.videoId),
                                    activeTask = findActiveDownloadTask(videoItem.videoId),
                                    onPlayAudio = {
                                        recordRecent(query)
                                        onPlayYouTubeAudio(videoItem)
                                    },
                                    onWatchVideo = {
                                        recordRecent(query)
                                        onWatchYouTubeVideo(videoItem)
                                    },
                                    onLongPress = { longPressedItem = videoItem }
                                )
                            }
                        } else {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "MUSIC VIDEOS (${onlineVideos.size})",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = tokens.displayFont,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = tokens.palette.ink
                                    )
                                    OrngPillBadge(text = "HD VIDEO", bgColor = Color(0xFF7CD4FF), contentColor = Color(0xFF111111), useMono = true)
                                }
                            }
                            item {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(bottom = 12.dp)
                                ) {
                                    itemsIndexed(onlineVideos.take(10), key = { idx, it -> "on_vid_card_${idx}_${it.videoId}" }) { _, video ->
                                        val videoItem = video.copy(isVideo = true)
                                        CatalogVideoCard(
                                            video = videoItem,
                                            onClick = {
                                                recordRecent(query)
                                                onWatchYouTubeVideo(videoItem)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. local library results
            if (q.isNotEmpty() && activeScope != SearchScope.ONLINE && activeScope != SearchScope.VIDEOS) {
                if (matchingSongs.isNotEmpty() || hiResLocalOnly || syncedLyricsLocalOnly) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (matchingSongs.isNotEmpty()) {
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
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                LocalSearchSort.entries.forEach { sOpt ->
                                    NeoBrutalOptionPill(
                                        label = sOpt.label,
                                        selected = localSort == sOpt,
                                        selectedColor = Color(0xFFA8F5D4),
                                        onClick = { localSort = sOpt }
                                    )
                                }
                                NeoBrutalOptionPill(
                                    label = "HI-RES",
                                    selected = hiResLocalOnly,
                                    selectedColor = Color(0xFFFFD84D),
                                    onClick = { hiResLocalOnly = !hiResLocalOnly }
                                )
                                NeoBrutalOptionPill(
                                    label = "SYNCED LRC",
                                    selected = syncedLyricsLocalOnly,
                                    selectedColor = Color(0xFFFF9DE2),
                                    onClick = { syncedLyricsLocalOnly = !syncedLyricsLocalOnly }
                                )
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
                        items((matchingSongs).distinctBy { "s_${it.id}" }, key = { "s_${it.id}" }) { track ->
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
                                "LOCAL ALBUMS (${matchingAlbums.size})",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                color = tokens.palette.ink
                            )
                        }
                        items((matchingAlbums).distinctBy { "alb_${it.key}" }, key = { "alb_${it.key}" }) { (album, list) ->
                            OrngCard(onClick = { list.firstOrNull()?.let { onPlayTrack(it, list) } }) {
                                Row(
                                    Modifier.fillMaxWidth().padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AlbumMultiCoverArtwork(albumTracks = list, size = 48.dp, cornerRadius = 8.dp)
                                    Column(Modifier.weight(1f)) {
                                        Text(album, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text("${list.first().artist} · ${list.size} tracks", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
                                "LOCAL ARTISTS (${matchingArtists.size})",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                color = tokens.palette.ink
                            )
                        }
                        items((matchingArtists).distinctBy { "art_${it.key}" }, key = { "art_${it.key}" }) { (artist, list) ->
                            OrngCard(onClick = { list.firstOrNull()?.let { onPlayTrack(it, list) } }) {
                                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Rounded.Person, contentDescription = null, tint = tokens.palette.accent)
                                    Column(Modifier.weight(1f)) {
                                        Text(artist, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
                        items((matchingFolders).distinctBy { "fld_${it.key}" }, key = { "fld_${it.key}" }) { (folder, list) ->
                            OrngCard(onClick = { list.firstOrNull()?.let { onPlayTrack(it, list) } }) {
                                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = tokens.palette.accent)
                                    Column(Modifier.weight(1f)) {
                                        Text(folder, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
                        items((matchingPlaylists).distinctBy { "pl_${it.id}" }, key = { "pl_${it.id}" }) { pl ->
                            val ids = playlistRefs.filter { it.playlistId == pl.id }.map { it.trackId }.toSet()
                            val list = cleanTracks.filter { ids.contains(it.id) }
                            OrngCard(onClick = { list.firstOrNull()?.let { onPlayTrack(it, list) } }) {
                                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = tokens.palette.accent)
                                    Column(Modifier.weight(1f)) {
                                        Text(pl.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
                        items((matchingLyricTracks).distinctBy { "lyr_${it.first.id}" }, key = { "lyr_${it.first.id}" }) { (track, snippet) ->
                            OrngCard(onClick = { onPlayTrack(track, matchingSongs) }) {
                                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Rounded.Lyrics, contentDescription = null, tint = tokens.palette.accent)
                                    Column(Modifier.weight(1f)) {
                                        Text(track.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        SearchHighlightedSnippet(
                                            snippet = "\"$snippet\"",
                                            query = query,
                                            highlightColor = tokens.palette.accent,
                                            baseColor = tokens.palette.inkMuted
                                        )
                                    }
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = tokens.palette.accent)
                                }
                            }
                        }
                    }
                }
            }

            // 7. no-results recovery card
            if (q.length >= 2 && !onlineLoading && !hasAnyResults) {
                item {
                    OrngCard(containerColor = tokens.palette.surface) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "NO MATCHES FOR \"${query.trim().uppercase(Locale.US)}\"",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = tokens.palette.ink
                            )
                            Text(
                                text = "Try switching scope to All, clearing filters, or retrying online search.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.palette.inkMuted
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                BrutalMechanicalButton(
                                    onClick = {
                                        activeScope = SearchScope.ALL
                                        hiResLocalOnly = false
                                        syncedLyricsLocalOnly = false
                                        runOnlineSearch(query)
                                    },
                                    containerColor = Color(0xFFCCFF00),
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(vertical = 9.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(15.dp))
                                        Text(
                                            "RETRY ALL",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                            color = Color(0xFF111111)
                                        )
                                    }
                                }
                                BrutalMechanicalButton(
                                    onClick = onPickFiles,
                                    containerColor = Color(0xFF7CD4FF),
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(vertical = 9.dp)
                                ) {
                                    Text(
                                        "IMPORT LOCAL",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                        color = Color(0xFF111111)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(28.dp)) }
        }

        // Full-screen online album detail modal
        activeOnlineAlbum?.let { album ->
            BounzeFullBleedDialog(
                onDismissRequest = {
                    activeOnlineAlbum = null
                    if (albumReturnArtist != null) {
                        activeOnlineArtist = albumReturnArtist
                        albumReturnArtist = null
                    }
                }
            ) {
                StreamAlbumDetailScreen(
                    album = album,
                    onBack = {
                        activeOnlineAlbum = null
                        if (albumReturnArtist != null) {
                            activeOnlineArtist = albumReturnArtist
                            albumReturnArtist = null
                        }
                    },
                    onPlayTrack = { track, _ ->
                        onPlayYouTubeAudio(track)
                    },
                    onPlayVideo = { video ->
                        onWatchYouTubeVideo(video.copy(isVideo = true))
                    },
                    onOpenArtist = { artist ->
                        albumReturnArtist = null
                        activeOnlineAlbum = null
                        activeOnlineArtist = artist
                    },
                    onLongPressTrack = { track ->
                        longPressedItem = track
                    }
                )
            }
        }

        // Full-screen online artist detail modal
        activeOnlineArtist?.let { artist ->
            BounzeFullBleedDialog(
                onDismissRequest = { activeOnlineArtist = null }
            ) {
                StreamArtistDetailScreen(
                    artist = artist,
                    onBack = {
                        activeOnlineArtist = null
                    },
                    onPlayTrack = { track, _ ->
                        onPlayYouTubeAudio(track)
                    },
                    onOpenAlbum = { album ->
                        albumReturnArtist = artist
                        activeOnlineArtist = null
                        activeOnlineAlbum = album
                    },
                    onPlayVideo = { video ->
                        onWatchYouTubeVideo(video.copy(isVideo = true))
                    },
                    onLongPressTrack = { track ->
                        longPressedItem = track
                    }
                )
            }
        }

        // Loading overlay while resolving album / artist from long-press
        AnimatedVisibility(
            visible = resolvingNavigationLabel != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xEE111111))
                    .border(2.dp, Color(0xFFCCFF00), RoundedCornerShape(14.dp))
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                BounzeMascotLoader(
                    label = resolvingNavigationLabel.orEmpty().ifBlank { "LOADING…" },
                    mascotSize = 40.dp,
                    compact = true
                )
            }
        }
    }

    // Long-press action sheet (audio, video, album, artist, save offline, similar, copy link)
    longPressedItem?.let { item ->
        val audioSaved = downloadedAudioIds.contains(item.videoId)
        val videoSaved = downloadedVideoIds.contains(item.videoId)
        val activeDl = findActiveDownloadTask(item.videoId)

        ModalBottomSheet(
            onDismissRequest = { longPressedItem = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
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
                    .padding(16.dp),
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
                            text = buildString {
                                append(item.artist.ifBlank { "Artist" })
                                val cleanAlbum = item.album.trim()
                                val isPlaceholder = cleanAlbum.isBlank() ||
                                    cleanAlbum.equals("Official Audio", ignoreCase = true) ||
                                    cleanAlbum.equals("Official Music Video", ignoreCase = true) ||
                                    cleanAlbum.equals("Music Video", ignoreCase = true) ||
                                    cleanAlbum.equals("Top Song", ignoreCase = true) ||
                                    cleanAlbum.equals("YouTube Music", ignoreCase = true) ||
                                    cleanAlbum.equals(item.title, ignoreCase = true) ||
                                    cleanAlbum.equals(item.artist, ignoreCase = true)
                                if (!isPlaceholder) {
                                    append(" · ")
                                    append(cleanAlbum)
                                }
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = tokens.palette.inkMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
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
                                "AUDIO",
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
                                "VIDEO",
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
                            openAlbumForTrack(item)
                        },
                        containerColor = Color(0xFFFFD84D),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 11.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Rounded.Album, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                            Text(
                                "GO TO ALBUM",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                                color = Color(0xFF111111)
                            )
                        }
                    }

                    BrutalMechanicalButton(
                        onClick = {
                            longPressedItem = null
                            openArtistForTrack(item)
                        },
                        containerColor = Color(0xFFFF9DE2),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 11.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                            Text(
                                "GO TO ARTIST",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                                color = Color(0xFF111111)
                            )
                        }
                    }
                }

                if (activeDl != null) {
                    BrutalMechanicalButton(
                        onClick = {
                            OfflineMediaDownloader.cancelDownload(activeDl.videoId, activeDl.isVideo)
                            longPressedItem = null
                            statusBanner = "CANCELLED DOWNLOAD"
                        },
                        containerColor = Color(0xFFFF6B6B),
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 11.dp)
                    ) {
                        Text(
                            "CANCEL ACTIVE DOWNLOAD (${(activeDl.progress.coerceIn(0f, 1f) * 100).toInt()}%)",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = Color(0xFF111111)
                        )
                    }
                } else {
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
                                    if (audioSaved) Icons.Rounded.CheckCircle else Icons.Rounded.AudioFile,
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
                                    if (videoSaved) Icons.Rounded.OfflinePin else Icons.Rounded.VideoFile,
                                    contentDescription = null,
                                    tint = if (videoSaved) Color(0xFF111111) else tokens.palette.ink,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    if (videoSaved) "MP4 SAVED" else "SAVE MP4",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                                    color = if (videoSaved) Color(0xFF111111) else tokens.palette.ink
                                )
                            }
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
                            recordRecent(query)
                            onSaveYouTubeTrack(item)
                        },
                        containerColor = Color(0xFFC7B8FF),
                        modifier = Modifier.weight(1.2f),
                        contentPadding = PaddingValues(vertical = 11.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Rounded.BookmarkAdd, null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                            Text(
                                "SAVE",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = Color(0xFF111111)
                            )
                        }
                    }

                    BrutalMechanicalButton(
                        onClick = {
                            val mixQuery = "${item.artist} ${item.title} radio mix"
                            longPressedItem = null
                            query = mixQuery
                            activeScope = SearchScope.ONLINE
                            recordRecent(mixQuery)
                            runOnlineSearch(mixQuery)
                        },
                        containerColor = tokens.palette.surface,
                        modifier = Modifier.weight(1.1f),
                        contentPadding = PaddingValues(vertical = 11.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.Radio, null, tint = tokens.palette.ink, modifier = Modifier.size(15.dp))
                            Text(
                                "SIMILAR",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = tokens.palette.ink
                            )
                        }
                    }

                    BrutalMechanicalButton(
                        onClick = {
                            val link = "https://music.youtube.com/watch?v=${item.videoId}"
                            clipboard.setText(AnnotatedString(link))
                            longPressedItem = null
                            statusBanner = "COPIED STREAM LINK TO CLIPBOARD"
                        },
                        containerColor = tokens.palette.surface,
                        modifier = Modifier.weight(0.9f),
                        contentPadding = PaddingValues(vertical = 11.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.ContentCopy, null, tint = tokens.palette.ink, modifier = Modifier.size(15.dp))
                            Text(
                                "LINK",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = tokens.palette.ink
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
            }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OnlineTrackResultRow(
    item: YtMusicItem,
    isAudioSaved: Boolean,
    isVideoSaved: Boolean,
    activeTask: DownloadTaskProgress?,
    onPlayAudio: () -> Unit,
    onWatchVideo: () -> Unit,
    onLongPress: () -> Unit
) {
    val tokens = LocalOrngTokens.current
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
                    onClick = if (item.isVideo) onWatchVideo else onPlayAudio,
                    onLongClick = onLongPress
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
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (item.album.isNotBlank() && !item.album.equals("Official Audio", ignoreCase = true)) {
                            "${item.artist} · ${item.album}"
                        } else {
                            item.artist
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = tokens.palette.inkMuted,
                        maxLines = 2,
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
                        .bouncyClick(onPlayAudio),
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
                        .bouncyClick(onWatchVideo),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OndemandVideo,
                        contentDescription = "Watch Video",
                        tint = Color(0xFF111111),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (activeTask != null) {
                val etaText = formatEtaLabel(activeTask.etaSeconds)
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = buildString {
                            append(activeTask.status.uppercase(Locale.US))
                            if (etaText.isNotBlank()) append(" · ${etaText.uppercase(Locale.US)}")
                        },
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

@Composable
private fun SearchHighlightedSnippet(
    snippet: String,
    query: String,
    highlightColor: Color,
    baseColor: Color
) {
    val q = query.trim()
    val idx = if (q.isEmpty()) -1 else snippet.indexOf(q, ignoreCase = true)
    if (idx < 0) {
        Text(
            text = snippet,
            style = MaterialTheme.typography.labelSmall,
            color = baseColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        return
    }
    val annotated = buildAnnotatedString {
        append(snippet.substring(0, idx))
        withStyle(SpanStyle(color = highlightColor, fontWeight = FontWeight.Black)) {
            append(snippet.substring(idx, idx + q.length))
        }
        append(snippet.substring(idx + q.length))
    }
    Text(
        text = annotated,
        style = MaterialTheme.typography.labelSmall,
        color = baseColor,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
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
                    .height(148.dp)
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
                                0.50f to Color(0x280A0B10),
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
                        text = "TOP TRACK",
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
                        softWrap = false,
                        modifier = Modifier.fillMaxWidth().searchMarquee()
                    )
                    Text(
                        text = buildString {
                            append(item.artist)
                            if (item.album.isNotBlank() && !item.album.equals("Official Audio", ignoreCase = true)) {
                                append(" · ${item.album}")
                            }
                            if (item.viewsText.isNotBlank()) append(" · ${item.viewsText}")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color(0xFFCCFF00),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.fillMaxWidth().searchMarquee()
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
                            "AUDIO",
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
                            "VIDEO",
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
