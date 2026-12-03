package com.example.orng.online

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit

data class YtPersonalPlaylist(
    val id: String,
    val title: String,
    val description: String,
    val itemCount: Int,
    val thumbnailUrl: String,
    val privacyStatus: String = "private"
)

data class YtSubscribedArtist(
    val channelId: String,
    val title: String,
    val description: String,
    val thumbnailUrl: String
)

data class YtPersonalLibrarySnapshot(
    val connected: Boolean = false,
    val channelTitle: String = "",
    val channelAvatarUrl: String = "",
    val likedTracks: List<YtMusicItem> = emptyList(),
    val playlists: List<YtPersonalPlaylist> = emptyList(),
    val subscribedArtists: List<YtSubscribedArtist> = emptyList(),
    val errorMessage: String? = null,
    val syncedAtMs: Long = 0L
)

/**
 * Connects directly to Google YouTube Data API v3 using the Google OAuth `provider_token`
 * returned by Supabase (scope: `https://www.googleapis.com/auth/youtube.readonly`) so
 * BOUNZE!'s YouTube Music Hub displays your real Liked Music, Playlists, and Subscribed Artists.
 */
object YouTubePersonalLibraryClient {

    private const val PREF_NAME = "bounze_yt_oauth_prefs"
    private const val KEY_GOOGLE_PROVIDER_TOKEN = "google_provider_access_token"
    private const val KEY_GOOGLE_PROVIDER_REFRESH = "google_provider_refresh_token"
    private const val KEY_TOKEN_SAVED_AT_MS = "google_provider_saved_at_ms"

    const val YOUTUBE_READONLY_SCOPE = "https://www.googleapis.com/auth/youtube.readonly"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .callTimeout(20, TimeUnit.SECONDS)
            .connectionPool(ConnectionPool(6, 5, TimeUnit.MINUTES))
            .build()
    }

    fun saveGoogleProviderTokens(
        context: Context,
        providerToken: String,
        providerRefreshToken: String = ""
    ) {
        if (providerToken.isBlank()) return
        context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_GOOGLE_PROVIDER_TOKEN, providerToken.trim())
            .apply {
                if (providerRefreshToken.isNotBlank()) {
                    putString(KEY_GOOGLE_PROVIDER_REFRESH, providerRefreshToken.trim())
                }
            }
            .putLong(KEY_TOKEN_SAVED_AT_MS, System.currentTimeMillis())
            .apply()
    }

    fun getSavedGoogleProviderToken(context: Context): String {
        return context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_GOOGLE_PROVIDER_TOKEN, "")
            .orEmpty()
            .trim()
    }

    fun hasGoogleYouTubeToken(context: Context): Boolean =
        getSavedGoogleProviderToken(context).isNotBlank()

    fun clearGoogleProviderTokens(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }

    /**
     * Builds the Supabase Google OAuth URL requesting `youtube.readonly` so Supabase returns
     * `provider_token` in the callback fragment/session.
     */
    fun buildSupabaseYouTubeOAuthUrl(
        supabaseUrl: String,
        redirectUri: String = "com.anmnso.bounze://login-callback"
    ): String {
        val base = supabaseUrl.trimEnd('/')
        val encodedRedirect = URLEncoder.encode(redirectUri, "UTF-8")
        val encodedScopes = URLEncoder.encode("email profile $YOUTUBE_READONLY_SCOPE", "UTF-8")
        val extraParams = URLEncoder.encode("access_type=offline&prompt=consent", "UTF-8")
        return "$base/auth/v1/authorize?provider=google&redirect_to=$encodedRedirect&scopes=$encodedScopes&query_params=$extraParams"
    }

    /**
     * Fetches the complete personal YouTube Music library in parallel:
     * Channel profile + Liked Music (`LM` / `LL`) + Personal Playlists + Subscribed Artists.
     */
    suspend fun fetchFullPersonalLibrary(context: Context): YtPersonalLibrarySnapshot = withContext(Dispatchers.IO) {
        val token = getSavedGoogleProviderToken(context)
        if (token.isBlank()) {
            return@withContext YtPersonalLibrarySnapshot(
                connected = false,
                errorMessage = "Sign in with Google YouTube access to sync your real YouTube Music library."
            )
        }

        coroutineScope {
            val channelDef = async { fetchMyChannelProfile(token) }
            val likedDef = async { fetchLikedMusicTracks(token, maxResults = 50) }
            val playlistsDef = async { fetchMyPlaylists(token, maxResults = 50) }
            val subsDef = async { fetchSubscribedArtists(token, maxResults = 40) }

            val (channelRes, channelErr) = channelDef.await()
            val liked = likedDef.await()
            val playlists = playlistsDef.await()
            val subs = subsDef.await()

            if (channelErr != null && liked.isEmpty() && playlists.isEmpty()) {
                YtPersonalLibrarySnapshot(
                    connected = false,
                    errorMessage = channelErr
                )
            } else {
                YtPersonalLibrarySnapshot(
                    connected = true,
                    channelTitle = channelRes.first,
                    channelAvatarUrl = channelRes.second,
                    likedTracks = liked,
                    playlists = playlists,
                    subscribedArtists = subs,
                    errorMessage = null,
                    syncedAtMs = System.currentTimeMillis()
                )
            }
        }
    }

    suspend fun fetchMyChannelProfile(googleAccessToken: String): Pair<Pair<String, String>, String?> =
        withContext(Dispatchers.IO) {
            val url = "https://www.googleapis.com/youtube/v3/channels?part=snippet&mine=true"
            val (json, err) = executeAuthorizedGet(url, googleAccessToken)
            if (json == null) return@withContext ("" to "") to err
            val first = json.optJSONArray("items")?.optJSONObject(0)
            val snippet = first?.optJSONObject("snippet")
            val title = snippet?.optString("title").orEmpty()
            val avatar = bestThumbnailUrl(snippet?.optJSONObject("thumbnails"))
            (title to avatar) to null
        }

    suspend fun fetchMyPlaylists(
        googleAccessToken: String,
        maxResults: Int = 50
    ): List<YtPersonalPlaylist> = withContext(Dispatchers.IO) {
        if (googleAccessToken.isBlank()) return@withContext emptyList()
        val safeMax = maxResults.coerceIn(5, 50)
        val url = "https://www.googleapis.com/youtube/v3/playlists?part=snippet,contentDetails,status&mine=true&maxResults=$safeMax"
        val (root, _) = executeAuthorizedGet(url, googleAccessToken)
        val items = root?.optJSONArray("items") ?: return@withContext emptyList()

        buildList {
            for (i in 0 until items.length()) {
                val obj = items.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                if (id.isBlank()) continue
                val snippet = obj.optJSONObject("snippet") ?: continue
                val title = snippet.optString("title", "Untitled Playlist").trim()
                val desc = snippet.optString("description").trim()
                val thumb = bestThumbnailUrl(snippet.optJSONObject("thumbnails"))
                val count = obj.optJSONObject("contentDetails")?.optInt("itemCount") ?: 0
                val privacy = obj.optJSONObject("status")?.optString("privacyStatus") ?: "private"
                add(
                    YtPersonalPlaylist(
                        id = id,
                        title = title,
                        description = desc,
                        itemCount = count,
                        thumbnailUrl = thumb,
                        privacyStatus = privacy
                    )
                )
            }
        }
    }

    /**
     * Fetches YouTube Music Liked Songs (`LM`), automatically falling back to YouTube Liked Videos (`LL`)
     * or `videos?myRating=like` if `LM` is empty on the account.
     */
    suspend fun fetchLikedMusicTracks(
        googleAccessToken: String,
        maxResults: Int = 50
    ): List<YtMusicItem> = withContext(Dispatchers.IO) {
        if (googleAccessToken.isBlank()) return@withContext emptyList()
        val ytMusicLiked = fetchPlaylistTracks(googleAccessToken, "LM", maxResults)
        if (ytMusicLiked.isNotEmpty()) return@withContext ytMusicLiked

        val ytGeneralLiked = fetchPlaylistTracks(googleAccessToken, "LL", maxResults)
        if (ytGeneralLiked.isNotEmpty()) return@withContext ytGeneralLiked

        val url = "https://www.googleapis.com/youtube/v3/videos?part=snippet,contentDetails&myRating=like&maxResults=${maxResults.coerceIn(5, 50)}"
        val (root, _) = executeAuthorizedGet(url, googleAccessToken)
        val items = root?.optJSONArray("items") ?: return@withContext emptyList()
        buildList {
            for (i in 0 until items.length()) {
                val obj = items.optJSONObject(i) ?: continue
                val vid = obj.optString("id").trim()
                val snippet = obj.optJSONObject("snippet") ?: continue
                val title = snippet.optString("title").trim()
                if (vid.isBlank() || title.isBlank()) continue
                val artist = cleanArtistTitle(snippet.optString("channelTitle"))
                val thumb = bestThumbnailUrl(snippet.optJSONObject("thumbnails"))
                    .ifBlank { "https://i.ytimg.com/vi/$vid/hqdefault.jpg" }
                val durText = parseIso8601Duration(obj.optJSONObject("contentDetails")?.optString("duration").orEmpty())
                add(
                    YtMusicItem(
                        videoId = vid,
                        title = title,
                        artist = artist,
                        album = "Liked Music",
                        thumbnailUrl = thumb,
                        durationText = durText,
                        isOfficialAudio = true
                    )
                )
            }
        }
    }

    suspend fun fetchPlaylistTracks(
        googleAccessToken: String,
        playlistId: String,
        maxResults: Int = 50
    ): List<YtMusicItem> = withContext(Dispatchers.IO) {
        if (googleAccessToken.isBlank() || playlistId.isBlank()) return@withContext emptyList()
        val encodedId = URLEncoder.encode(playlistId, "UTF-8")
        val safeMax = maxResults.coerceIn(5, 50)
        val url = "https://www.googleapis.com/youtube/v3/playlistItems?part=snippet,contentDetails&playlistId=$encodedId&maxResults=$safeMax"
        val (root, _) = executeAuthorizedGet(url, googleAccessToken)
        val items = root?.optJSONArray("items") ?: return@withContext emptyList()

        buildList {
            for (i in 0 until items.length()) {
                val obj = items.optJSONObject(i) ?: continue
                val snippet = obj.optJSONObject("snippet") ?: continue
                val videoId = obj.optJSONObject("contentDetails")?.optString("videoId").orEmpty()
                    .ifBlank { snippet.optJSONObject("resourceId")?.optString("videoId").orEmpty() }
                    .trim()
                val title = snippet.optString("title").trim()
                if (videoId.isBlank() ||
                    title.isBlank() ||
                    title.equals("Deleted video", ignoreCase = true) ||
                    title.equals("Private video", ignoreCase = true)
                ) {
                    continue
                }
                val rawArtist = snippet.optString("videoOwnerChannelTitle")
                    .ifBlank { snippet.optString("channelTitle") }
                val artist = cleanArtistTitle(rawArtist)
                val thumb = bestThumbnailUrl(snippet.optJSONObject("thumbnails"))
                    .ifBlank { "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" }
                add(
                    YtMusicItem(
                        videoId = videoId,
                        title = title,
                        artist = artist,
                        album = if (playlistId == "LM" || playlistId == "LL") "Liked Music" else "YouTube Music",
                        thumbnailUrl = thumb,
                        durationText = "",
                        isOfficialAudio = rawArtist.endsWith(" - Topic", ignoreCase = true)
                    )
                )
            }
        }
    }

    suspend fun fetchSubscribedArtists(
        googleAccessToken: String,
        maxResults: Int = 40
    ): List<YtSubscribedArtist> = withContext(Dispatchers.IO) {
        if (googleAccessToken.isBlank()) return@withContext emptyList()
        val safeMax = maxResults.coerceIn(5, 50)
        val url = "https://www.googleapis.com/youtube/v3/subscriptions?part=snippet&mine=true&order=relevance&maxResults=$safeMax"
        val (root, _) = executeAuthorizedGet(url, googleAccessToken)
        val items = root?.optJSONArray("items") ?: return@withContext emptyList()

        buildList {
            for (i in 0 until items.length()) {
                val obj = items.optJSONObject(i) ?: continue
                val snippet = obj.optJSONObject("snippet") ?: continue
                val channelId = snippet.optJSONObject("resourceId")?.optString("channelId").orEmpty().trim()
                val title = cleanArtistTitle(snippet.optString("title"))
                if (channelId.isBlank() || title.isBlank()) continue
                add(
                    YtSubscribedArtist(
                        channelId = channelId,
                        title = title,
                        description = snippet.optString("description").trim(),
                        thumbnailUrl = bestThumbnailUrl(snippet.optJSONObject("thumbnails"))
                    )
                )
            }
        }
    }

    private fun executeAuthorizedGet(url: String, token: String): Pair<JSONObject?, String?> {
        val req = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .get()
            .build()
        return runCatching {
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                when {
                    resp.isSuccessful && body.isNotBlank() -> JSONObject(body) to null
                    resp.code == 401 -> null to "Google YouTube token expired. Tap Reconnect Google to refresh."
                    resp.code == 403 -> null to "YouTube Data API v3 or youtube.readonly scope is not enabled in Google Cloud Console."
                    else -> null to "YouTube API error (${resp.code})"
                }
            }
        }.getOrElse { ex ->
            null to (ex.localizedMessage ?: "Network error connecting to YouTube")
        }
    }

    private fun bestThumbnailUrl(thumbs: JSONObject?): String {
        if (thumbs == null) return ""
        return thumbs.optJSONObject("maxres")?.optString("url")?.takeIf { it.isNotBlank() }
            ?: thumbs.optJSONObject("standard")?.optString("url")?.takeIf { it.isNotBlank() }
            ?: thumbs.optJSONObject("high")?.optString("url")?.takeIf { it.isNotBlank() }
            ?: thumbs.optJSONObject("medium")?.optString("url")?.takeIf { it.isNotBlank() }
            ?: thumbs.optJSONObject("default")?.optString("url").orEmpty()
    }

    private fun cleanArtistTitle(raw: String): String = raw
        .trim()
        .removeSuffix(" - Topic")
        .removeSuffix("VEVO")
        .trim()
        .ifBlank { "YouTube Music" }

    private fun parseIso8601Duration(iso: String): String {
        if (iso.isBlank()) return ""
        val regex = Regex("""PT(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?""")
        val m = regex.matchEntire(iso) ?: return ""
        val h = m.groupValues[1].toIntOrNull() ?: 0
        val min = m.groupValues[2].toIntOrNull() ?: 0
        val sec = m.groupValues[3].toIntOrNull() ?: 0
        return if (h > 0) {
            String.format(Locale.US, "%d:%02d:%02d", h, min, sec)
        } else {
            String.format(Locale.US, "%d:%02d", min, sec)
        }
    }
}
