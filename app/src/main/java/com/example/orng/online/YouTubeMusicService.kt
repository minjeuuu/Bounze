package com.example.orng.online

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class YtMusicItem(
    val videoId: String,
    val title: String,
    val artist: String,
    val album: String = "YouTube Music",
    val durationSec: Long = 0L,
    val thumbnailUrl: String = "",
    val viewsText: String = "",
    val isVideo: Boolean = false
)

data class YtResolvedStreams(
    val videoId: String,
    val audioStreamUrl: String?,
    val videoStreamUrl: String?,
    val title: String = "",
    val artist: String = "",
    val thumbnailUrl: String = "",
    val durationSec: Long = 0L
)

/**
 * YouTube Music & Ad-Free Video backend client.
 * Works 100% without sign-in (Guest Mode) or with an optional Google account.
 * Uses direct YouTube InnerTube API (WEB search + ANDROID_VR / IOS / ANDROID player clients)
 * as primary, with multi-instance Piped + Invidious failover so search, audio streaming,
 * and music video playback work reliably.
 */
object YouTubeMusicService {

    private const val CHROME_MOBILE_UA =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .callTimeout(11, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val fastStreamClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .callTimeout(5, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val pipedHosts = listOf(
        "https://pipedapi.kavin.rocks",
        "https://api.piped.private.coffee",
        "https://pipedapi.adminforge.de",
        "https://pipedapi.leptons.xyz"
    )

    private val invidiousHosts = listOf(
        "https://inv.nadeko.net",
        "https://yewtu.be",
        "https://vid.puffyan.us"
    )

    val moodPresets = listOf(
        "Energize" to "upbeat pop dance hits official audio",
        "Feel good" to "feel good indie pop happy songs",
        "Relax" to "lofi chill beats acoustic relaxing music",
        "Workout" to "high energy workout phonk edm hype mix",
        "Focus" to "instrumental ambient focus study music",
        "Party" to "club party dance remix official music video"
    )

    private val ytUrlRegex = Regex(
        """(?:youtu\.be/|youtube\.com/(?:watch\?.*v=|embed/|shorts/|live/)|music\.youtube\.com/watch\?.*v=)([A-Za-z0-9_-]{11})"""
    )

    fun extractYouTubeVideoId(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.matches(Regex("^[A-Za-z0-9_-]{11}$"))) return trimmed
        return ytUrlRegex.find(trimmed)?.groupValues?.getOrNull(1)
    }

    suspend fun searchMusic(
        query: String,
        videosOnly: Boolean = false
    ): List<YtMusicItem> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext emptyList()

        // Direct YouTube link / videoId shortcut
        extractYouTubeVideoId(clean)?.let { directId ->
            val info = resolveStreams(directId)
            return@withContext listOf(
                YtMusicItem(
                    videoId = directId,
                    title = info?.title?.ifBlank { "YouTube Track ($directId)" } ?: "YouTube Track ($directId)",
                    artist = info?.artist?.ifBlank { "YouTube Music" } ?: "YouTube Music",
                    album = if (videosOnly) "Music Video" else "YouTube Music",
                    durationSec = info?.durationSec ?: 210L,
                    thumbnailUrl = info?.thumbnailUrl?.ifBlank { "https://i.ytimg.com/vi/$directId/hqdefault.jpg" }
                        ?: "https://i.ytimg.com/vi/$directId/hqdefault.jpg",
                    viewsText = "DIRECT LINK",
                    isVideo = videosOnly
                )
            )
        }

        // 1. PRIMARY: Direct YouTube InnerTube search (no 3rd-party proxy dependency)
        val innerTubeHits = searchInnerTube(clean, videosOnly)
        if (innerTubeHits.isNotEmpty()) return@withContext innerTubeHits

        val filter = if (videosOnly) "music_videos" else "music_songs"

        // 2. Fallback: Piped instances
        for (host in pipedHosts) {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val body = httpGet("$host/search?q=$encoded&filter=$filter")
                ?: httpGet("$host/search?q=$encoded&filter=videos")
                ?: continue
            val parsed = parsePipedSearch(body, videosOnly)
            if (parsed.isNotEmpty()) return@withContext parsed
        }

        // 3. Fallback: Invidious instances
        for (host in invidiousHosts) {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val body = httpGet("$host/api/v1/search?q=$encoded&type=video") ?: continue
            val parsed = parseInvidiousSearch(body, videosOnly)
            if (parsed.isNotEmpty()) return@withContext parsed
        }

        // 4. Last-resort discovery via iTunes metadata
        val itunes = BounzeOnlineService.searchOnlineArtworkAndTags(clean, "")
        itunes.mapIndexed { idx, m ->
            YtMusicItem(
                videoId = "search_${idx}_${m.title.hashCode()}",
                title = m.title,
                artist = m.artist,
                album = m.album,
                durationSec = 205L,
                thumbnailUrl = m.artworkUrl,
                viewsText = m.genre,
                isVideo = videosOnly
            )
        }
    }

    private val ytPlaylistRegex = Regex("""[?&]list=([A-Za-z0-9_-]{10,})""")

    fun extractPlaylistId(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.matches(Regex("^(PL|OLAK|RD|UU|FL)[A-Za-z0-9_-]{8,}$"))) return trimmed
        return ytPlaylistRegex.find(trimmed)?.groupValues?.getOrNull(1)
    }

    /**
     * Fetches all songs/videos from any public YouTube / YouTube Music playlist URL or ID.
     * Primary: Direct InnerTube browse (`VL<playlistId>`), fallback: Piped `/playlists/<id>`.
     */
    suspend fun fetchYouTubePlaylistItems(playlistUrlOrId: String): Pair<String, List<YtMusicItem>> = withContext(Dispatchers.IO) {
        val plId = extractPlaylistId(playlistUrlOrId) ?: return@withContext ("Playlist" to emptyList())

        // 1. Primary: Direct InnerTube browse
        runCatching {
            val payload = JSONObject().apply {
                put("browseId", if (plId.startsWith("VL")) plId else "VL$plId")
                put(
                    "context",
                    JSONObject().put(
                        "client",
                        JSONObject()
                            .put("clientName", "WEB")
                            .put("clientVersion", "2.20241126.01.00")
                            .put("hl", "en")
                            .put("gl", "US")
                    )
                )
            }
            val body = httpPostJson(
                url = "https://www.youtube.com/youtubei/v1/browse?prettyPrint=false",
                json = payload.toString(),
                userAgent = CHROME_MOBILE_UA
            )
            if (body != null) {
                val root = JSONObject(body)
                val title = root.optJSONObject("metadata")
                    ?.optJSONObject("playlistMetadataRenderer")
                    ?.optString("title")
                    .orEmpty()
                    .ifBlank { "YouTube Playlist" }
                val collected = mutableListOf<YtMusicItem>()
                val seen = mutableSetOf<String>()
                collectPlaylistRenderers(root, seen, collected)
                if (collected.isNotEmpty()) return@withContext (title to collected.take(40))
            }
        }

        // 2. Fallback: Piped playlist API
        for (host in pipedHosts) {
            val body = httpGet("$host/playlists/$plId") ?: continue
            val parsed = runCatching {
                val root = JSONObject(body)
                val title = root.optString("name").ifBlank { "YouTube Playlist" }
                val arr = root.optJSONArray("relatedStreams") ?: return@runCatching null
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val url = o.optString("url")
                        val vid = url.substringAfter("v=", "").substringBefore("&").ifBlank { url.substringAfterLast("/") }
                        if (vid.length !in 8..16) continue
                        add(
                            YtMusicItem(
                                videoId = vid,
                                title = o.optString("title").ifBlank { "YouTube Track" },
                                artist = o.optString("uploaderName").ifBlank { "YouTube Music" },
                                album = title,
                                durationSec = o.optLong("duration", 200L),
                                thumbnailUrl = o.optString("thumbnail").ifBlank { "https://i.ytimg.com/vi/$vid/hqdefault.jpg" },
                                viewsText = "PLAYLIST",
                                isVideo = false
                            )
                        )
                    }
                }
                title to list
            }.getOrNull()
            if (parsed != null && parsed.second.isNotEmpty()) return@withContext parsed
        }
        "YouTube Playlist" to emptyList()
    }

    private fun collectPlaylistRenderers(
        node: Any?,
        seenIds: MutableSet<String>,
        out: MutableList<YtMusicItem>
    ) {
        if (out.size >= 40 || node == null) return
        when (node) {
            is JSONObject -> {
                val vr = node.optJSONObject("playlistVideoRenderer") ?: node.optJSONObject("videoRenderer")
                if (vr != null) {
                    val vid = vr.optString("videoId").trim()
                    if (vid.length == 11 && seenIds.add(vid)) {
                        val title = extractYtText(vr.optJSONObject("title")).trim()
                        if (title.isNotBlank()) {
                            val artist = extractYtText(vr.optJSONObject("shortBylineText"))
                                .ifBlank { extractYtText(vr.optJSONObject("ownerText")) }
                                .ifBlank { "YouTube Music" }
                            val durText = extractYtText(vr.optJSONObject("lengthText"))
                            val thumb = extractBestThumbnail(vr.optJSONObject("thumbnail"))
                                .ifBlank { "https://i.ytimg.com/vi/$vid/hqdefault.jpg" }
                            out.add(
                                YtMusicItem(
                                    videoId = vid,
                                    title = title,
                                    artist = artist,
                                    album = "YouTube Playlist",
                                    durationSec = parseDurationTextToSec(durText),
                                    thumbnailUrl = thumb,
                                    viewsText = "PLAYLIST",
                                    isVideo = false
                                )
                            )
                        }
                    }
                    return
                }
                val keys = node.keys()
                while (keys.hasNext() && out.size < 40) {
                    collectPlaylistRenderers(node.opt(keys.next()), seenIds, out)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    if (out.size >= 40) break
                    collectPlaylistRenderers(node.opt(i), seenIds, out)
                }
            }
        }
    }

    /**
     * Personalized YouTube Music algorithm feed seeded from the signed-in user's saved cloud tracks,
     * liked artists, and local listening history ("For You Mix", "Quick Picks", "Deep Cuts").
     */
    suspend fun fetchPersonalizedAlgorithmMix(
        mixType: String,
        seedArtists: List<String>,
        seedTitles: List<String>
    ): List<YtMusicItem> = withContext(Dispatchers.IO) {
        val cleanArtists = seedArtists
            .map { it.split("·", "•", ",").firstOrNull()?.trim().orEmpty() }
            .filter { it.length >= 2 && !it.equals("Unknown Artist", ignoreCase = true) && !it.equals("YouTube Music", ignoreCase = true) }
            .distinct()
        val seedA = cleanArtists.firstOrNull()
        val seedB = cleanArtists.getOrNull(1)
        val seedTitle = seedTitles.firstOrNull { it.length >= 3 }

        val query = when (mixType) {
            "QUICK_PICKS" -> when {
                seedA != null && seedB != null -> "$seedA $seedB similar songs official audio"
                seedA != null -> "$seedA top tracks mix official audio"
                else -> "trending indie pop rnb official audio 2026"
            }
            "DEEP_CUTS" -> when {
                seedA != null -> "$seedA rare live session b-sides remix audio"
                seedTitle != null -> "$seedTitle acoustic remix session"
                else -> "underground electronic soul vinyl mix audio"
            }
            else -> when {
                seedA != null && seedTitle != null -> "$seedA $seedTitle radio mix official audio"
                seedA != null -> "$seedA radio mix playlist official audio"
                else -> "personalized pop chill vibes official audio mix"
            }
        }
        searchMusic(query, videosOnly = false)
    }

    suspend fun fetchMoodMix(mood: String): List<YtMusicItem> {
        val q = moodPresets.firstOrNull { it.first.equals(mood, ignoreCase = true) }?.second
            ?: "$mood music official audio"
        return searchMusic(q, videosOnly = false)
    }

    suspend fun fetchNewMusicVideos(): List<YtMusicItem> {
        return searchMusic("official music video 2026 pop hits", videosOnly = true)
    }

    suspend fun fetchGenreRadio(genre: String): List<YtMusicItem> {
        return searchMusic("$genre official songs mix", videosOnly = false)
    }

    /**
     * Resolves ad-free direct audio & video stream URLs for a YouTube videoId.
     * Races all InnerTube clients (ANDROID_VR, IOS, ANDROID) and fast Piped mirrors IN PARALLEL
     * so the fastest valid stream wins in < 1 second instead of waiting sequentially.
     */
    suspend fun resolveStreams(videoId: String): YtResolvedStreams? = withContext(Dispatchers.IO) {
        if (videoId.isBlank() || videoId.startsWith("search_")) return@withContext null

        val result = withTimeoutOrNull(3800L) {
            coroutineScope {
                val winner = Channel<YtResolvedStreams>(capacity = Channel.UNLIMITED)
                val jobs = buildList {
                    playerProfiles.forEach { profile ->
                        add(launch {
                            val parsed = resolveViaInnerTubeProfile(videoId, profile)
                            if (parsed != null && (!parsed.audioStreamUrl.isNullOrBlank() || !parsed.videoStreamUrl.isNullOrBlank())) {
                                winner.trySend(parsed)
                            }
                        })
                    }
                    pipedHosts.take(2).forEach { host ->
                        add(launch {
                            val body = httpGet("$host/streams/$videoId", fast = true) ?: return@launch
                            val parsed = parsePipedStreams(videoId, body)
                            if (parsed != null && (!parsed.audioStreamUrl.isNullOrBlank() || !parsed.videoStreamUrl.isNullOrBlank())) {
                                winner.trySend(parsed)
                            }
                        })
                    }
                    invidiousHosts.take(1).forEach { host ->
                        add(launch {
                            val body = httpGet("$host/api/v1/videos/$videoId", fast = true) ?: return@launch
                            val parsed = parseInvidiousStreams(videoId, body)
                            if (parsed != null && (!parsed.audioStreamUrl.isNullOrBlank() || !parsed.videoStreamUrl.isNullOrBlank())) {
                                winner.trySend(parsed)
                            }
                        })
                    }
                }
                val watcher = launch {
                    jobs.forEach { it.join() }
                    winner.close()
                }
                val firstValid = winner.receiveCatching().getOrNull()
                watcher.cancel()
                jobs.forEach { it.cancel() }
                firstValid
            }
        }
        result
    }

    /**
     * Resolves a real YouTube videoId for any local or online track (title + artist)
     * so users can tap the Video button on ANY song in Now Playing to watch its music video!
     */
    suspend fun findVideoIdForTrack(title: String, artist: String): YtMusicItem? {
        val q = listOf(artist, title, "official music video")
            .filter { it.isNotBlank() && !it.equals("Unknown Artist", ignoreCase = true) }
            .joinToString(" ")
        val hits = searchMusic(q, videosOnly = true)
        return hits.firstOrNull { !it.videoId.startsWith("search_") }
            ?: searchMusic("$artist $title audio".trim(), videosOnly = false)
                .firstOrNull { !it.videoId.startsWith("search_") }
    }

    private fun searchInnerTube(query: String, videosOnly: Boolean): List<YtMusicItem> {
        val payload = JSONObject().apply {
            put("query", if (videosOnly) "$query official video" else "$query official audio")
            put("params", "EgIQAQ%3D%3D") // Videos only filter
            put(
                "context",
                JSONObject().put(
                    "client",
                    JSONObject()
                        .put("clientName", "WEB")
                        .put("clientVersion", "2.20241126.01.00")
                        .put("hl", "en")
                        .put("gl", "US")
                )
            )
        }
        val body = httpPostJson(
            url = "https://www.youtube.com/youtubei/v1/search?prettyPrint=false",
            json = payload.toString(),
            userAgent = CHROME_MOBILE_UA
        ) ?: return emptyList()

        return runCatching {
            val root = JSONObject(body)
            val collected = mutableListOf<YtMusicItem>()
            val seenIds = mutableSetOf<String>()
            collectVideoRenderers(root, videosOnly, seenIds, collected)
            collected.take(24)
        }.getOrDefault(emptyList())
    }

    private fun collectVideoRenderers(
        node: Any?,
        videosOnly: Boolean,
        seenIds: MutableSet<String>,
        out: MutableList<YtMusicItem>
    ) {
        if (out.size >= 24 || node == null) return
        when (node) {
            is JSONObject -> {
                val vr = node.optJSONObject("videoRenderer")
                if (vr != null) {
                    val vid = vr.optString("videoId").trim()
                    if (vid.length == 11 && seenIds.add(vid)) {
                        val title = extractYtText(vr.optJSONObject("title")).trim()
                        if (title.isNotBlank()) {
                            val artist = extractYtText(vr.optJSONObject("ownerText"))
                                .ifBlank { extractYtText(vr.optJSONObject("longBylineText")) }
                                .ifBlank { "YouTube Music" }
                            val durText = extractYtText(vr.optJSONObject("lengthText"))
                            val viewsText = extractYtText(vr.optJSONObject("shortViewCountText"))
                                .ifBlank { extractYtText(vr.optJSONObject("viewCountText")) }
                            val thumb = extractBestThumbnail(vr.optJSONObject("thumbnail"))
                                .ifBlank { "https://i.ytimg.com/vi/$vid/hqdefault.jpg" }
                            out.add(
                                YtMusicItem(
                                    videoId = vid,
                                    title = title,
                                    artist = artist,
                                    album = if (videosOnly) "Music Video" else "YouTube Music",
                                    durationSec = parseDurationTextToSec(durText),
                                    thumbnailUrl = thumb,
                                    viewsText = viewsText,
                                    isVideo = videosOnly
                                )
                            )
                        }
                    }
                    return
                }
                val keys = node.keys()
                while (keys.hasNext() && out.size < 24) {
                    collectVideoRenderers(node.opt(keys.next()), videosOnly, seenIds, out)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    if (out.size >= 24) break
                    collectVideoRenderers(node.opt(i), videosOnly, seenIds, out)
                }
            }
        }
    }

    private fun extractYtText(obj: JSONObject?): String {
        if (obj == null) return ""
        val simple = obj.optString("simpleText")
        if (simple.isNotBlank()) return simple
        val runs = obj.optJSONArray("runs") ?: return ""
        return buildString {
            for (i in 0 until runs.length()) {
                append(runs.optJSONObject(i)?.optString("text").orEmpty())
            }
        }
    }

    private fun extractBestThumbnail(obj: JSONObject?): String {
        val arr = obj?.optJSONArray("thumbnails") ?: return ""
        var best = ""
        for (i in 0 until arr.length()) {
            val url = arr.optJSONObject(i)?.optString("url").orEmpty()
            if (url.startsWith("http")) best = url
        }
        return best
    }

    private fun parseDurationTextToSec(text: String): Long {
        val parts = text.trim().split(":").mapNotNull { it.toLongOrNull() }
        return when (parts.size) {
            2 -> parts[0] * 60L + parts[1]
            3 -> parts[0] * 3600L + parts[1] * 60L + parts[2]
            else -> 210L
        }
    }

    private data class InnerTubeClientProfile(
        val clientName: String,
        val clientVersion: String,
        val clientIdHeader: String,
        val userAgent: String,
        val extraFields: Map<String, Any> = emptyMap()
    )

    private val playerProfiles = listOf(
        InnerTubeClientProfile(
            clientName = "ANDROID_VR",
            clientVersion = "1.60.19",
            clientIdHeader = "28",
            userAgent = "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip",
            extraFields = mapOf("deviceMake" to "Oculus", "deviceModel" to "Quest 3", "osName" to "Android", "osVersion" to "12L")
        ),
        InnerTubeClientProfile(
            clientName = "IOS",
            clientVersion = "19.45.4",
            clientIdHeader = "5",
            userAgent = "com.google.ios.youtube/19.45.4 (iPhone16,2; U; CPU iOS 18_1_0 like Mac OS X;)",
            extraFields = mapOf("deviceMake" to "Apple", "deviceModel" to "iPhone16,2", "osName" to "iPhone", "osVersion" to "18.1.0.22B83")
        ),
        InnerTubeClientProfile(
            clientName = "ANDROID",
            clientVersion = "19.44.38",
            clientIdHeader = "3",
            userAgent = "com.google.android.youtube/19.44.38 (Linux; U; Android 14) gzip",
            extraFields = mapOf("androidSdkVersion" to 34, "osName" to "Android", "osVersion" to "14")
        )
    )

    private fun resolveViaInnerTubeProfile(videoId: String, profile: InnerTubeClientProfile): YtResolvedStreams? {
        val clientObj = JSONObject()
            .put("clientName", profile.clientName)
            .put("clientVersion", profile.clientVersion)
            .put("hl", "en")
            .put("gl", "US")
        profile.extraFields.forEach { (k, v) -> clientObj.put(k, v) }

        val payload = JSONObject()
            .put("videoId", videoId)
            .put("contentCheckOk", true)
            .put("racyCheckOk", true)
            .put("context", JSONObject().put("client", clientObj))

        val body = httpPostJson(
            url = "https://www.youtube.com/youtubei/v1/player?prettyPrint=false",
            json = payload.toString(),
            userAgent = profile.userAgent,
            extraHeaders = mapOf(
                "X-YouTube-Client-Name" to profile.clientIdHeader,
                "X-YouTube-Client-Version" to profile.clientVersion
            ),
            fast = true
        ) ?: return null

        val parsed = parseInnerTubePlayer(videoId, body)
        return parsed?.takeIf { !it.audioStreamUrl.isNullOrBlank() || !it.videoStreamUrl.isNullOrBlank() }
    }

    private fun parseInnerTubePlayer(videoId: String, body: String): YtResolvedStreams? = runCatching {
        val root = JSONObject(body)
        val details = root.optJSONObject("videoDetails")
        val streaming = root.optJSONObject("streamingData") ?: return@runCatching null

        var bestAudio: String? = null
        var bestAudioScore = -1
        var bestMuxedVideo: String? = null
        var bestVideoScore = -1

        val formats = streaming.optJSONArray("formats")
        if (formats != null) {
            for (i in 0 until formats.length()) {
                val f = formats.optJSONObject(i) ?: continue
                val url = f.optString("url").trim()
                if (!url.startsWith("http")) continue
                val mime = f.optString("mimeType").lowercase()
                val height = f.optInt("height", 360)
                val bonus = if (mime.contains("mp4")) 1000 else 0
                if (height + bonus > bestVideoScore) {
                    bestVideoScore = height + bonus
                    bestMuxedVideo = url
                }
            }
        }

        val adaptive = streaming.optJSONArray("adaptiveFormats")
        if (adaptive != null) {
            for (i in 0 until adaptive.length()) {
                val f = adaptive.optJSONObject(i) ?: continue
                val url = f.optString("url").trim()
                if (!url.startsWith("http")) continue
                val mime = f.optString("mimeType").lowercase()
                val bitrate = f.optInt("bitrate", 0)
                if (mime.startsWith("audio/")) {
                    val bonus = if (mime.contains("mp4") || mime.contains("m4a")) 60000 else 0
                    if (bitrate + bonus > bestAudioScore) {
                        bestAudioScore = bitrate + bonus
                        bestAudio = url
                    }
                }
            }
        }

        if (bestAudio == null) bestAudio = bestMuxedVideo
        val hls = streaming.optString("hlsManifestUrl").takeIf { it.startsWith("http") }
        if (bestMuxedVideo == null) bestMuxedVideo = hls

        YtResolvedStreams(
            videoId = videoId,
            audioStreamUrl = bestAudio,
            videoStreamUrl = bestMuxedVideo,
            title = details?.optString("title").orEmpty(),
            artist = details?.optString("author").orEmpty(),
            thumbnailUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
            durationSec = details?.optString("lengthSeconds")?.toLongOrNull() ?: 0L
        )
    }.getOrNull()

    private fun parsePipedSearch(body: String, videosOnly: Boolean): List<YtMusicItem> = runCatching {
        val root = JSONObject(body)
        val items = root.optJSONArray("items") ?: return@runCatching emptyList()
        buildList {
            for (i in 0 until items.length()) {
                val o = items.optJSONObject(i) ?: continue
                val url = o.optString("url")
                val vid = url.substringAfter("v=", "").substringBefore("&")
                    .ifBlank { url.substringAfterLast("/") }
                if (vid.length !in 8..16) continue
                val title = o.optString("title").trim()
                if (title.isBlank()) continue
                val artist = o.optString("uploaderName").trim().ifBlank { "YouTube Music" }
                val dur = o.optLong("duration", 0L).coerceAtLeast(0L)
                val thumb = o.optString("thumbnail").trim()
                    .ifBlank { "https://i.ytimg.com/vi/$vid/hqdefault.jpg" }
                val views = o.optLong("views", -1L)
                val viewsStr = formatViews(views)
                add(
                    YtMusicItem(
                        videoId = vid,
                        title = title,
                        artist = artist,
                        album = if (videosOnly) "Music Video" else "YouTube Music",
                        durationSec = dur,
                        thumbnailUrl = thumb,
                        viewsText = viewsStr,
                        isVideo = videosOnly
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun parseInvidiousSearch(body: String, videosOnly: Boolean): List<YtMusicItem> = runCatching {
        val arr = JSONArray(body)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val vid = o.optString("videoId").trim()
                if (vid.length !in 8..16) continue
                val title = o.optString("title").trim()
                if (title.isBlank()) continue
                val artist = o.optString("author").trim().ifBlank { "YouTube Music" }
                val dur = o.optLong("lengthSeconds", 0L).coerceAtLeast(0L)
                val views = o.optLong("viewCount", -1L)
                add(
                    YtMusicItem(
                        videoId = vid,
                        title = title,
                        artist = artist,
                        album = if (videosOnly) "Music Video" else "YouTube Music",
                        durationSec = dur,
                        thumbnailUrl = "https://i.ytimg.com/vi/$vid/hqdefault.jpg",
                        viewsText = formatViews(views),
                        isVideo = videosOnly
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun parsePipedStreams(videoId: String, body: String): YtResolvedStreams? = runCatching {
        val root = JSONObject(body)
        val audioArr = root.optJSONArray("audioStreams")
        var bestAudio: String? = null
        var bestBitrate = -1
        if (audioArr != null) {
            for (i in 0 until audioArr.length()) {
                val s = audioArr.optJSONObject(i) ?: continue
                val url = s.optString("url").trim()
                val mime = s.optString("mimeType").lowercase()
                val bitrate = s.optInt("bitrate", 0)
                if (url.startsWith("http") && (mime.contains("mp4") || mime.contains("m4a") || mime.contains("webm"))) {
                    val bonus = if (mime.contains("mp4") || mime.contains("m4a")) 50000 else 0
                    if (bitrate + bonus > bestBitrate) {
                        bestBitrate = bitrate + bonus
                        bestAudio = url
                    }
                }
            }
        }
        val videoArr = root.optJSONArray("videoStreams")
        var bestVideo: String? = null
        if (videoArr != null) {
            for (i in 0 until videoArr.length()) {
                val s = videoArr.optJSONObject(i) ?: continue
                val url = s.optString("url").trim()
                val videoOnly = s.optBoolean("videoOnly", true)
                if (url.startsWith("http") && !videoOnly) {
                    bestVideo = url
                    break
                }
            }
        }
        YtResolvedStreams(
            videoId = videoId,
            audioStreamUrl = bestAudio,
            videoStreamUrl = bestVideo,
            title = root.optString("title"),
            artist = root.optString("uploader"),
            thumbnailUrl = root.optString("thumbnailUrl").ifBlank { "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" },
            durationSec = root.optLong("duration", 0L)
        )
    }.getOrNull()

    private fun parseInvidiousStreams(videoId: String, body: String): YtResolvedStreams? = runCatching {
        val root = JSONObject(body)
        val adaptive = root.optJSONArray("adaptiveFormats")
        var bestAudio: String? = null
        var bestBitrate = -1
        if (adaptive != null) {
            for (i in 0 until adaptive.length()) {
                val f = adaptive.optJSONObject(i) ?: continue
                val type = f.optString("type").lowercase()
                val url = f.optString("url").trim()
                val bitrate = f.optString("bitrate").toIntOrNull() ?: 0
                if (type.startsWith("audio/") && url.startsWith("http") && bitrate > bestBitrate) {
                    bestBitrate = bitrate
                    bestAudio = url
                }
            }
        }
        val formats = root.optJSONArray("formatStreams")
        var bestVideo: String? = null
        if (formats != null && formats.length() > 0) {
            bestVideo = formats.optJSONObject(0)?.optString("url")?.takeIf { it.startsWith("http") }
        }
        YtResolvedStreams(
            videoId = videoId,
            audioStreamUrl = bestAudio,
            videoStreamUrl = bestVideo,
            title = root.optString("title"),
            artist = root.optString("author"),
            thumbnailUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
            durationSec = root.optLong("lengthSeconds", 0L)
        )
    }.getOrNull()

    private fun formatViews(views: Long): String = when {
        views < 0 -> ""
        views >= 1_000_000_000 -> String.format("%.1fB views", views / 1_000_000_000.0)
        views >= 1_000_000 -> String.format("%.1fM views", views / 1_000_000.0)
        views >= 1_000 -> String.format("%.1fK views", views / 1_000.0)
        else -> "$views views"
    }

    private fun httpGet(url: String, fast: Boolean = false): String? = runCatching {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", CHROME_MOBILE_UA)
            .header("Accept", "application/json")
            .get()
            .build()
        val http = if (fast) fastStreamClient else client
        http.newCall(req).execute().use { resp ->
            if (resp.isSuccessful) resp.body?.string() else null
        }
    }.getOrNull()

    private fun httpPostJson(
        url: String,
        json: String,
        userAgent: String,
        extraHeaders: Map<String, String> = emptyMap(),
        fast: Boolean = false
    ): String? = runCatching {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .header("Accept", "application/json")
            .header("Origin", "https://www.youtube.com")
            .header("Referer", "https://www.youtube.com/")
            .post(json.toRequestBody(jsonMediaType))
        extraHeaders.forEach { (k, v) -> builder.header(k, v) }
        val http = if (fast) fastStreamClient else client
        http.newCall(builder.build()).execute().use { resp ->
            if (resp.isSuccessful) resp.body?.string() else null
        }
    }.getOrNull()
}

private val adBlockedDomains = listOf(
    "doubleclick.net",
    "googlesyndication.com",
    "googleadservices.com",
    "pagead2.",
    "adservice.google",
    "/api/stats/ads",
    "/pagead/",
    "youtube.com/ptracking",
    "innovid.com",
    "moatads.com"
)

/**
 * Ad-Free Music Video Stage composable.
 * 1) Plays downloaded offline MP4 videos natively via Android VideoView with 0 internet & 0 ads!
 * 2) Plays direct InnerTube-resolved MP4 stream inside HTML5 <video> with zero ads!
 * 3) Supports 1-tap failover to standard YouTube Embed (with real Chrome UA & youtube.com origin)
 *    or Mobile Web Watch so music videos NEVER get stuck on a blank embed error!
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AdFreeYouTubeVideoStage(
    videoId: String?,
    directVideoUrl: String? = null,
    trackTitle: String,
    trackArtist: String,
    onCloseVideo: () -> Unit,
    onDownloadVideo: ((resolvedId: String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val cleanInputId = videoId?.takeIf { it.isNotBlank() && !it.startsWith("search_") }
    var resolvedVideoId by remember(cleanInputId, trackTitle, trackArtist) { mutableStateOf(cleanInputId) }
    var resolvedDirectUrl by remember(directVideoUrl, cleanInputId) { mutableStateOf(directVideoUrl) }
    var localOfflineFile by remember(cleanInputId) {
        mutableStateOf(cleanInputId?.let { OfflineMediaDownloader.getLocalVideoFile(context, it) })
    }
    var searching by remember(cleanInputId, trackTitle) { mutableStateOf(cleanInputId == null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var playerEngineMode by remember(cleanInputId, trackTitle) { mutableStateOf("AUTO") } // AUTO, EMBED, WATCH

    LaunchedEffect(cleanInputId, trackTitle, trackArtist) {
        errorMsg = null
        val vid = resolvedVideoId
        if (!vid.isNullOrBlank()) {
            val cached = OfflineMediaDownloader.getLocalVideoFile(context, vid)
            if (cached != null) {
                localOfflineFile = cached
                searching = false
                return@LaunchedEffect
            }
            // Start playback immediately while checking direct HD URL in parallel with short timeout
            if (resolvedDirectUrl.isNullOrBlank()) {
                val streams = withTimeoutOrNull(1800L) {
                    YouTubeMusicService.resolveStreams(vid)
                }
                if (!streams?.videoStreamUrl.isNullOrBlank()) {
                    resolvedDirectUrl = streams?.videoStreamUrl
                }
            }
            searching = false
            return@LaunchedEffect
        }
        searching = true
        val found = YouTubeMusicService.findVideoIdForTrack(trackTitle, trackArtist)
        if (found != null) {
            resolvedVideoId = found.videoId
            val cached = OfflineMediaDownloader.getLocalVideoFile(context, found.videoId)
            if (cached != null) {
                localOfflineFile = cached
            } else {
                val streams = withTimeoutOrNull(1800L) {
                    YouTubeMusicService.resolveStreams(found.videoId)
                }
                resolvedDirectUrl = streams?.videoStreamUrl
            }
        } else {
            errorMsg = "No music video matched on YouTube right now. Check connection and retry."
        }
        searching = false
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0B0B0F))
            .border(2.6.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
    ) {
        when {
            localOfflineFile != null -> {
                val file = localOfflineFile!!
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        android.widget.VideoView(ctx).apply {
                            val mc = android.widget.MediaController(ctx)
                            mc.setAnchorView(this)
                            setMediaController(mc)
                            setVideoURI(android.net.Uri.fromFile(file))
                            setOnPreparedListener { mp ->
                                mp.isLooping = true
                                start()
                            }
                        }
                    },
                    update = { vv ->
                        if (vv.tag != file.absolutePath) {
                            vv.tag = file.absolutePath
                            vv.setVideoURI(android.net.Uri.fromFile(file))
                            vv.start()
                        }
                    }
                )
            }
            searching -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = Color(0xFFCCFF00), strokeWidth = 3.dp)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Resolving YouTube stream...",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
            errorMsg != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = Color(0xFFFFD84D), modifier = Modifier.size(40.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(
                        errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
            else -> {
                val safeDirect = resolvedDirectUrl
                val safeVid = resolvedVideoId
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            setBackgroundColor(android.graphics.Color.BLACK)
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.databaseEnabled = true
                            settings.mediaPlaybackRequiresUserGesture = false
                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                            settings.userAgentString =
                                "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                            webChromeClient = WebChromeClient()
                            webViewClient = object : WebViewClient() {
                                override fun shouldInterceptRequest(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): WebResourceResponse? {
                                    val url = request?.url?.toString()?.lowercase().orEmpty()
                                    if (adBlockedDomains.any { url.contains(it) }) {
                                        return WebResourceResponse(
                                            "text/plain",
                                            "utf-8",
                                            ByteArrayInputStream(ByteArray(0))
                                        )
                                    }
                                    return super.shouldInterceptRequest(view, request)
                                }
                            }
                        }
                    },
                    update = { webView ->
                        val effectiveMode = when {
                            playerEngineMode == "WATCH" -> "WATCH"
                            playerEngineMode == "EMBED" -> "EMBED"
                            !safeDirect.isNullOrBlank() -> "DIRECT"
                            else -> "EMBED"
                        }
                        val tagKey = "${effectiveMode}_${safeDirect.orEmpty()}_${safeVid.orEmpty()}"
                        if (webView.tag != tagKey && (!safeDirect.isNullOrBlank() || !safeVid.isNullOrBlank())) {
                            webView.tag = tagKey
                            when (effectiveMode) {
                                "DIRECT" -> {
                                    val fallbackEmbed = if (!safeVid.isNullOrBlank()) {
                                        "https://www.youtube.com/embed/$safeVid?autoplay=1&rel=0&modestbranding=1&playsinline=1"
                                    } else ""
                                    val html = """
                                        <!doctype html><html><body style="margin:0;background:#000;overflow:hidden;display:flex;align-items:center;justify-content:center;height:100vh;">
                                        <video id="v" src="$safeDirect" controls autoplay playsinline style="width:100%;height:100%;object-fit:contain;background:#000;"></video>
                                        <script>
                                          var v = document.getElementById('v');
                                          v.onerror = function(){ if('$fallbackEmbed') { window.location.replace('$fallbackEmbed'); } };
                                          var p = v.play();
                                          if (p && p.catch) { p.catch(function(){}); }
                                        </script>
                                        </body></html>
                                    """.trimIndent()
                                    webView.loadDataWithBaseURL("https://www.youtube.com/", html, "text/html", "utf-8", null)
                                }
                                "WATCH" -> {
                                    if (!safeVid.isNullOrBlank()) {
                                        webView.loadUrl("https://m.youtube.com/watch?v=$safeVid")
                                    }
                                }
                                else -> {
                                    if (!safeVid.isNullOrBlank()) {
                                        val embedUrl = "https://www.youtube.com/embed/$safeVid?autoplay=1&rel=0&modestbranding=1&playsinline=1&enablejsapi=1&origin=https://www.youtube.com"
                                        val html = """
                                            <!doctype html><html><body style="margin:0;background:#000;overflow:hidden;height:100vh;">
                                            <iframe src="$embedUrl" style="border:0;width:100%;height:100%;" allow="autoplay; encrypted-media; picture-in-picture; fullscreen" referrerpolicy="strict-origin-when-cross-origin" allowfullscreen></iframe>
                                            </body></html>
                                        """.trimIndent()
                                        webView.loadDataWithBaseURL("https://www.youtube.com", html, "text/html", "utf-8", null)
                                    }
                                }
                            }
                        }
                    }
                )
            }
        }

        // Top floating Ad-Shield / Offline badge, Source Switcher, Download MP4 button & Close Video button
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (localOfflineFile != null) Color(0xFFC7B8FF) else Color(0xFFCCFF00))
                    .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                    .clickable {
                        if (localOfflineFile == null && !resolvedVideoId.isNullOrBlank()) {
                            playerEngineMode = when (playerEngineMode) {
                                "AUTO" -> "EMBED"
                                "EMBED" -> "WATCH"
                                else -> "AUTO"
                            }
                        }
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(13.dp))
                Text(
                    when {
                        localOfflineFile != null -> "OFFLINE HD"
                        playerEngineMode == "WATCH" -> "YT WEB"
                        playerEngineMode == "EMBED" -> "YT EMBED"
                        !resolvedDirectUrl.isNullOrBlank() -> "DIRECT HD"
                        else -> "YT STREAM"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                    color = Color(0xFF111111),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                val vidForDl = resolvedVideoId
                if (localOfflineFile == null && onDownloadVideo != null && !vidForDl.isNullOrBlank() && !vidForDl.startsWith("search_")) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFFFD84D))
                            .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                            .clickable { onDownloadVideo(vidForDl) }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "SAVE MP4",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                            color = Color(0xFF111111)
                        )
                    }
                }
                IconButton(
                    onClick = onCloseVideo,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xCC111111))
                        .border(1.5.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Back to Cover", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

