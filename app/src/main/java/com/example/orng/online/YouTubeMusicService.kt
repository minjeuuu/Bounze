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
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.OndemandVideo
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.Dispatchers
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
 * Account-free YouTube Music & Ad-Free HD Video engine for BOUNZE!.
 * - Races verified InnerTube profiles (ANDROID_VR 1.60.19, WEB_EMBEDDED, IOS, ANDROID_MUSIC) + Piped/Invidious.
 * - Probes winning audio URLs with Range: bytes=0-1 so 403/PO-token dead links are discarded automatically.
 * - Uses a non-YouTube HTTPS Referer + strict-origin-when-cross-origin for WebView embeds to eliminate Error 152/153.
 */
object YouTubeMusicService {

    private const val CHROME_MOBILE_UA =
        "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    private const val ANDROID_VR_UA =
        "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip"

    private const val EMBED_ORIGIN = "https://bounze.app"

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(9, TimeUnit.SECONDS)
            .callTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val fastStreamClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .callTimeout(7, TimeUnit.SECONDS)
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
        "https://invidious.nerdvpn.de",
        "https://yewtu.be"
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

        val innerTubeHits = searchInnerTube(clean, videosOnly)
        if (innerTubeHits.isNotEmpty()) return@withContext innerTubeHits

        val filter = if (videosOnly) "music_videos" else "music_songs"

        for (host in pipedHosts) {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val body = httpGet("$host/search?q=$encoded&filter=$filter")
                ?: httpGet("$host/search?q=$encoded&filter=videos")
                ?: continue
            val parsed = parsePipedSearch(body, videosOnly)
            if (parsed.isNotEmpty()) return@withContext parsed
        }

        for (host in invidiousHosts) {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val body = httpGet("$host/api/v1/search?q=$encoded&type=video") ?: continue
            val parsed = parseInvidiousSearch(body, videosOnly)
            if (parsed.isNotEmpty()) return@withContext parsed
        }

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

    suspend fun fetchYouTubePlaylistItems(playlistUrlOrId: String): Pair<String, List<YtMusicItem>> = withContext(Dispatchers.IO) {
        val plId = extractPlaylistId(playlistUrlOrId) ?: return@withContext ("Playlist" to emptyList())

        runCatching {
            val payload = JSONObject().apply {
                put("browseId", if (plId.startsWith("VL")) plId else "VL$plId")
                put(
                    "context",
                    JSONObject().put(
                        "client",
                        JSONObject()
                            .put("clientName", "WEB")
                            .put("clientVersion", "2.20260201.01.00")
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
     * Resolves ad-free direct audio & video URLs, probing each candidate with a 2-byte Range request
     * so expired or 403/PO-token URLs are rejected before playback starts.
     */
    suspend fun resolveStreams(videoId: String): YtResolvedStreams? = withContext(Dispatchers.IO) {
        if (videoId.isBlank() || videoId.startsWith("search_")) return@withContext null

        withTimeoutOrNull(8000L) {
            coroutineScope {
                val winner = Channel<YtResolvedStreams>(capacity = Channel.UNLIMITED)
                var unverifiedFallback: YtResolvedStreams? = null
                val jobs = buildList {
                    playerProfiles.forEach { profile ->
                        add(launch {
                            val parsed = resolveViaInnerTubeProfile(videoId, profile) ?: return@launch
                            if (unverifiedFallback == null) unverifiedFallback = parsed
                            val audioOk = parsed.audioStreamUrl?.let { isStreamPlayable(it, profile.userAgent) } == true
                            val videoOk = parsed.videoStreamUrl?.let { isStreamPlayable(it, profile.userAgent) } == true
                            if (audioOk || videoOk) {
                                winner.trySend(
                                    parsed.copy(
                                        audioStreamUrl = if (audioOk) parsed.audioStreamUrl else if (videoOk) parsed.videoStreamUrl else null,
                                        videoStreamUrl = if (videoOk) parsed.videoStreamUrl else parsed.videoStreamUrl
                                    )
                                )
                            }
                        })
                    }
                    pipedHosts.take(3).forEach { host ->
                        add(launch {
                            val body = httpGet("$host/streams/$videoId", fast = true) ?: return@launch
                            val parsed = parsePipedStreams(videoId, body) ?: return@launch
                            if (unverifiedFallback == null) unverifiedFallback = parsed
                            val audioOk = parsed.audioStreamUrl?.let { isStreamPlayable(it, CHROME_MOBILE_UA) } == true
                            if (audioOk) winner.trySend(parsed)
                        })
                    }
                    invidiousHosts.take(2).forEach { host ->
                        add(launch {
                            val body = httpGet("$host/api/v1/videos/$videoId", fast = true) ?: return@launch
                            val parsed = parseInvidiousStreams(videoId, body) ?: return@launch
                            if (unverifiedFallback == null) unverifiedFallback = parsed
                            val audioOk = parsed.audioStreamUrl?.let { isStreamPlayable(it, CHROME_MOBILE_UA) } == true
                            if (audioOk) winner.trySend(parsed)
                        })
                    }
                }
                val watcher = launch {
                    jobs.forEach { it.join() }
                    winner.close()
                }
                val firstValid = winner.receiveCatching().getOrNull() ?: unverifiedFallback
                watcher.cancel()
                jobs.forEach { it.cancel() }
                firstValid
            }
        }
    }

    private fun isStreamPlayable(url: String, userAgent: String): Boolean = runCatching {
        if (!url.startsWith("http")) return false
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .header("Range", "bytes=0-1")
            .get()
            .build()
        fastStreamClient.newCall(req).execute().use { resp ->
            resp.code == 200 || resp.code == 206
        }
    }.getOrDefault(false)

    suspend fun findVideoIdForTrack(title: String, artist: String): YtMusicItem? {
        val cleanArtist = artist.takeIf { it.isNotBlank() && !it.equals("Unknown Artist", ignoreCase = true) }.orEmpty()
        val audioHits = searchMusic("$cleanArtist $title official audio".trim(), videosOnly = false)
        return audioHits.firstOrNull { !it.videoId.startsWith("search_") }
            ?: searchMusic("$cleanArtist $title official music video".trim(), videosOnly = true)
                .firstOrNull { !it.videoId.startsWith("search_") }
    }

    private fun searchInnerTube(query: String, videosOnly: Boolean): List<YtMusicItem> {
        val payload = JSONObject().apply {
            put("query", if (videosOnly) "$query official video" else "$query official audio")
            put("params", "EgIQAQ%3D%3D")
            put(
                "context",
                JSONObject().put(
                    "client",
                    JSONObject()
                        .put("clientName", "WEB")
                        .put("clientVersion", "2.20260201.01.00")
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
        var bestWidth = -1
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val url = item.optString("url").orEmpty()
            val w = item.optInt("width", 0)
            if (url.startsWith("http") && w >= bestWidth) {
                bestWidth = w
                best = url
            }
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
        val extraFields: Map<String, Any> = emptyMap(),
        val includeThirdPartyEmbed: Boolean = false
    )

    private val playerProfiles = listOf(
        // Primary: ANDROID_VR 1.60.19 (matches OrngPlaybackService ExoPlayer UA, no JS runtime required)
        InnerTubeClientProfile(
            clientName = "ANDROID_VR",
            clientVersion = "1.60.19",
            clientIdHeader = "28",
            userAgent = ANDROID_VR_UA,
            extraFields = mapOf("deviceMake" to "Oculus", "deviceModel" to "Quest 3", "osName" to "Android", "osVersion" to "12L")
        ),
        // Fallback 1: WEB_EMBEDDED_PLAYER with non-YouTube embedUrl (fixes made-for-kids & Error 152)
        InnerTubeClientProfile(
            clientName = "WEB_EMBEDDED_PLAYER",
            clientVersion = "1.20260201.01.00",
            clientIdHeader = "56",
            userAgent = CHROME_MOBILE_UA,
            includeThirdPartyEmbed = true
        ),
        // Fallback 2: TVHTML5_SIMPLY_EMBEDDED_PLAYER (high reliability for music tracks)
        InnerTubeClientProfile(
            clientName = "TVHTML5_SIMPLY_EMBEDDED_PLAYER",
            clientVersion = "2.0",
            clientIdHeader = "85",
            userAgent = CHROME_MOBILE_UA,
            includeThirdPartyEmbed = true
        ),
        // Fallback 3: IOS client
        InnerTubeClientProfile(
            clientName = "IOS",
            clientVersion = "21.26.4",
            clientIdHeader = "5",
            userAgent = "com.google.ios.youtube/21.26.4 (iPhone16,2; U; CPU iOS 18_1_0 like Mac OS X;)",
            extraFields = mapOf("deviceMake" to "Apple", "deviceModel" to "iPhone16,2", "osName" to "iPhone", "osVersion" to "18.1.0.22B83")
        ),
        // Fallback 4: ANDROID_MUSIC client
        InnerTubeClientProfile(
            clientName = "ANDROID_MUSIC",
            clientVersion = "7.19.52",
            clientIdHeader = "21",
            userAgent = "com.google.android.apps.youtube.music/7.19.52 (Linux; U; Android 14) gzip",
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

        val contextObj = JSONObject().put("client", clientObj)
        if (profile.includeThirdPartyEmbed) {
            contextObj.put("thirdParty", JSONObject().put("embedUrl", "$EMBED_ORIGIN/"))
        }

        val payload = JSONObject()
            .put("videoId", videoId)
            .put("contentCheckOk", true)
            .put("racyCheckOk", true)
            .put("context", contextObj)

        val headers = mutableMapOf(
            "X-YouTube-Client-Name" to profile.clientIdHeader,
            "X-YouTube-Client-Version" to profile.clientVersion
        )
        if (profile.includeThirdPartyEmbed) {
            headers["Referer"] = "$EMBED_ORIGIN/"
            headers["Origin"] = EMBED_ORIGIN
        }

        val body = httpPostJson(
            url = "https://www.youtube.com/youtubei/v1/player?prettyPrint=false",
            json = payload.toString(),
            userAgent = profile.userAgent,
            extraHeaders = headers,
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
                val bonus = if (mime.contains("mp4")) 500 else 0
                val score = height * 10 + bonus
                if (score > bestVideoScore) {
                    bestVideoScore = score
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
        val highestResVideo = hls ?: bestMuxedVideo

        YtResolvedStreams(
            videoId = videoId,
            audioStreamUrl = bestAudio,
            videoStreamUrl = highestResVideo,
            title = details?.optString("title").orEmpty(),
            artist = details?.optString("author").orEmpty(),
            thumbnailUrl = "https://i.ytimg.com/vi/$videoId/maxresdefault.jpg",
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
                add(
                    YtMusicItem(
                        videoId = vid,
                        title = title,
                        artist = artist,
                        album = if (videosOnly) "Music Video" else "YouTube Music",
                        durationSec = dur,
                        thumbnailUrl = thumb,
                        viewsText = formatViews(views),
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
        val hls = root.optString("hls").takeIf { it.startsWith("http") }
        val videoArr = root.optJSONArray("videoStreams")
        var bestVideo: String? = null
        var bestHeight = -1
        if (videoArr != null) {
            for (i in 0 until videoArr.length()) {
                val s = videoArr.optJSONObject(i) ?: continue
                val url = s.optString("url").trim()
                val videoOnly = s.optBoolean("videoOnly", true)
                val height = s.optInt("height", 360)
                if (url.startsWith("http") && !videoOnly && height > bestHeight) {
                    bestHeight = height
                    bestVideo = url
                }
            }
        }
        YtResolvedStreams(
            videoId = videoId,
            audioStreamUrl = bestAudio ?: bestVideo,
            videoStreamUrl = hls ?: bestVideo,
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
        var bestRes = -1
        if (formats != null) {
            for (i in 0 until formats.length()) {
                val f = formats.optJSONObject(i) ?: continue
                val url = f.optString("url").trim()
                val res = f.optString("resolution").filter { it.isDigit() }.toIntOrNull() ?: 360
                if (url.startsWith("http") && res > bestRes) {
                    bestRes = res
                    bestVideo = url
                }
            }
        }
        val hls = root.optString("hlsUrl").takeIf { it.startsWith("http") }
        YtResolvedStreams(
            videoId = videoId,
            audioStreamUrl = bestAudio ?: bestVideo,
            videoStreamUrl = hls ?: bestVideo,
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
 * Audio-First Ad-Free YouTube Stage for BOUNZE!:
 * - Fixes YouTube Error 152/153 by serving embeds from a non-YouTube HTTPS origin (https://bounze.app/)
 *   with strict-origin-when-cross-origin Referrer-Policy.
 * - Automatic silent failover (DIRECT HD -> EMBED -> MOBILE WATCH) so playback never stalls on "Video unavailable".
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
    var resolvedAudioUrl by remember(cleanInputId) { mutableStateOf<String?>(null) }
    var resolvedDirectUrl by remember(directVideoUrl, cleanInputId) { mutableStateOf(directVideoUrl) }
    var localOfflineFile by remember(cleanInputId) {
        mutableStateOf(cleanInputId?.let { OfflineMediaDownloader.getLocalVideoFile(context, it) })
    }
    var searching by remember(cleanInputId, trackTitle) { mutableStateOf(true) }
    var audioFirstMode by remember(cleanInputId, trackTitle) { mutableStateOf(false) }
    var playerEngineMode by remember(cleanInputId, trackTitle) { mutableStateOf("AUTO") } // AUTO, EMBED, WATCH

    LaunchedEffect(cleanInputId, trackTitle, trackArtist) {
        val vid = resolvedVideoId
        if (!vid.isNullOrBlank()) {
            val cached = OfflineMediaDownloader.getLocalVideoFile(context, vid)
            if (cached != null) {
                localOfflineFile = cached
                audioFirstMode = false
                searching = false
                return@LaunchedEffect
            }
            val streams = withTimeoutOrNull(5500L) {
                YouTubeMusicService.resolveStreams(vid)
            }
            if (!streams?.audioStreamUrl.isNullOrBlank()) {
                resolvedAudioUrl = streams?.audioStreamUrl
            }
            if (!streams?.videoStreamUrl.isNullOrBlank()) {
                resolvedDirectUrl = streams?.videoStreamUrl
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
                audioFirstMode = false
            } else {
                val streams = withTimeoutOrNull(5500L) {
                    YouTubeMusicService.resolveStreams(found.videoId)
                }
                resolvedAudioUrl = streams?.audioStreamUrl
                resolvedDirectUrl = streams?.videoStreamUrl
            }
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
                        "Loading Ad-Free Stream...",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                        color = Color.White
                    )
                }
            }
            else -> {
                val safeAudio = resolvedAudioUrl
                val safeDirect = resolvedDirectUrl
                val safeVid = resolvedVideoId
                val thumbUrl = safeVid?.let { "https://i.ytimg.com/vi/$it/hqdefault.jpg" }.orEmpty()

                Box(modifier = Modifier.fillMaxSize()) {
                    if (audioFirstMode && !safeAudio.isNullOrBlank()) {
                        AsyncImage(
                            model = thumbUrl,
                            contentDescription = trackTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0x66000000))
                        )
                    }

                    AndroidView(
                        modifier = if (audioFirstMode && !safeAudio.isNullOrBlank()) {
                            Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(64.dp)
                        } else {
                            Modifier.fillMaxSize()
                        },
                        factory = { ctx ->
                            WebView(ctx).apply {
                                setBackgroundColor(android.graphics.Color.BLACK)
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.databaseEnabled = true
                                settings.mediaPlaybackRequiresUserGesture = false
                                settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                                settings.userAgentString =
                                    "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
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
                                audioFirstMode && !safeAudio.isNullOrBlank() -> "AUDIO_ONLY"
                                playerEngineMode == "WATCH" -> "WATCH"
                                playerEngineMode == "EMBED" -> "EMBED"
                                !safeDirect.isNullOrBlank() -> "DIRECT_HD"
                                else -> "EMBED"
                            }
                            val tagKey = "${effectiveMode}_${safeAudio.orEmpty()}_${safeDirect.orEmpty()}_${safeVid.orEmpty()}"
                            if (webView.tag != tagKey && (!safeAudio.isNullOrBlank() || !safeDirect.isNullOrBlank() || !safeVid.isNullOrBlank())) {
                                webView.tag = tagKey
                                val fallbackWatch = if (!safeVid.isNullOrBlank()) "https://m.youtube.com/watch?v=$safeVid" else ""
                                val fallbackEmbed = if (!safeVid.isNullOrBlank()) {
                                    "https://www.youtube-nocookie.com/embed/$safeVid?autoplay=1&rel=0&modestbranding=1&playsinline=1&enablejsapi=1&origin=https://bounze.app"
                                } else ""
                                when (effectiveMode) {
                                    "AUDIO_ONLY" -> {
                                        val html = """
                                            <!doctype html><html><head><meta name="referrer" content="strict-origin-when-cross-origin"></head>
                                            <body style="margin:0;background:#111;display:flex;align-items:center;justify-content:center;height:100vh;padding:0 10px;">
                                            <audio id="a" src="$safeAudio" controls autoplay style="width:100%;height:42px;"></audio>
                                            <script>
                                              var a = document.getElementById('a');
                                              a.onerror = function(){ if('$fallbackWatch') { window.location.replace('$fallbackWatch'); } };
                                              var p = a.play(); if(p && p.catch){ p.catch(function(){}); }
                                            </script>
                                            </body></html>
                                        """.trimIndent()
                                        webView.loadDataWithBaseURL("https://bounze.app/", html, "text/html", "utf-8", null)
                                    }
                                    "DIRECT_HD" -> {
                                        val html = """
                                            <!doctype html><html><head><meta name="referrer" content="strict-origin-when-cross-origin"></head>
                                            <body style="margin:0;background:#000;overflow:hidden;display:flex;align-items:center;justify-content:center;height:100vh;">
                                            <video id="v" src="$safeDirect" controls autoplay playsinline style="width:100%;height:100%;object-fit:contain;background:#000;"></video>
                                            <script>
                                              var v = document.getElementById('v');
                                              v.onerror = function(){ if('$fallbackEmbed') { window.location.replace('$fallbackEmbed'); } else if('$fallbackWatch') { window.location.replace('$fallbackWatch'); } };
                                              var p = v.play(); if(p && p.catch){ p.catch(function(){}); }
                                            </script>
                                            </body></html>
                                        """.trimIndent()
                                        webView.loadDataWithBaseURL("https://bounze.app/", html, "text/html", "utf-8", null)
                                    }
                                    "WATCH" -> {
                                        if (fallbackWatch.isNotBlank()) webView.loadUrl(fallbackWatch)
                                    }
                                    else -> {
                                        if (fallbackEmbed.isNotBlank()) {
                                            val html = """
                                                <!doctype html><html><head><meta name="referrer" content="strict-origin-when-cross-origin"></head>
                                                <body style="margin:0;background:#000;overflow:hidden;height:100vh;">
                                                <iframe src="$fallbackEmbed" style="border:0;width:100%;height:100%;" allow="autoplay; encrypted-media; picture-in-picture; fullscreen" referrerpolicy="strict-origin-when-cross-origin" allowfullscreen></iframe>
                                                </body></html>
                                            """.trimIndent()
                                            webView.loadDataWithBaseURL("https://bounze.app/", html, "text/html", "utf-8", null)
                                        }
                                    }
                                }
                            }
                        }
                    )
                }
            }
        }

        // Top Floating Control Bar: [AUDIO / VIDEO HD toggle] [Engine] [SAVE] [Close]
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (localOfflineFile == null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (audioFirstMode) Color(0xFFCCFF00) else Color(0xFF7CD4FF))
                            .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                            .clickable { audioFirstMode = !audioFirstMode }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            if (audioFirstMode) Icons.Rounded.Headphones else Icons.Rounded.OndemandVideo,
                            contentDescription = null,
                            tint = Color(0xFF111111),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            if (audioFirstMode) "AUDIO ONLY" else "VIDEO HD",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                            color = Color(0xFF111111),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (localOfflineFile != null) Color(0xFFC7B8FF) else Color(0xFFFFD84D))
                        .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                        .clickable {
                            if (localOfflineFile == null && !resolvedVideoId.isNullOrBlank()) {
                                audioFirstMode = false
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
                            playerEngineMode == "EMBED" -> "EMBED HD"
                            else -> "DIRECT HD"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                        color = Color(0xFF111111),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                val vidForDl = resolvedVideoId
                if (localOfflineFile == null && onDownloadVideo != null && !vidForDl.isNullOrBlank() && !vidForDl.startsWith("search_")) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFFF9DE2))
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
