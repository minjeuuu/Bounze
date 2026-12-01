package com.example.orng.lyrics

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.abs

enum class LyricsProvider(val id: String, val label: String, val badge: String) {
    AUTO("auto", "Auto Best", "AUTO"),
    APPLE_MUSIC("apple_music", "Apple Music", "APPLE"),
    MUSIXMATCH("musixmatch", "Musixmatch", "MXM"),
    SPOTIFY("spotify", "Spotify Synced", "SPOTIFY"),
    BETTER_LYRICS("better_lyrics", "Better Lyrics", "BETTER"),
    LRCLIB("lrclib", "LRCLIB", "LRCLIB"),
    NETEASE("netease", "NetEase", "163"),
    QQ_MUSIC("qq_music", "QQ Music", "QQ"),
    KUGOU("kugou", "KuGou", "KUGOU"),
    LYRIST("lyrist", "Lyrist (Genius)", "GENIUS"),
    LYRICS_OVH("lyrics_ovh", "lyrics.ovh", "OVH");

    companion object {
        fun byId(id: String): LyricsProvider = entries.firstOrNull { it.id == id } ?: AUTO
        val selectableProviders: List<LyricsProvider> = entries.filter { it != AUTO }
    }
}

data class OnlineLyricsResult(
    val provider: LyricsProvider,
    val lrcText: String,
    val translationText: String = "",
    val isSynced: Boolean,
    val isWordSynced: Boolean = false,
    val matchedTitle: String = "",
    val matchedArtist: String = ""
)

data class LyricsFetchStatus(
    val isLoading: Boolean = false,
    val activeProvider: LyricsProvider? = null,
    val lastProviderUsed: LyricsProvider? = null,
    val message: String = ""
)

object OnlineLyricsRepository {

    private const val CACHE_TTL_MS = 30 * 60 * 1000L
    private const val USER_AGENT = "BounzeAudioStudio/2.5 (Android; NativeLyrics)"

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val cache = ConcurrentHashMap<String, Pair<Long, OnlineLyricsResult>>()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(9, TimeUnit.SECONDS)
            .callTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .connectionPool(ConnectionPool(6, 5, TimeUnit.MINUTES))
            .build()
    }

    private val lyricsPlusHosts = listOf(
        "https://lyricsplus.binimum.org",
        "https://lyricsplus.atomix.one",
        "https://lyricsplus-seven.vercel.app",
        "https://lyricsplus.prjktla.workers.dev"
    )

    suspend fun fetchLyrics(
        title: String,
        artist: String,
        album: String = "",
        durationMs: Long = 0L,
        preferredProvider: LyricsProvider = LyricsProvider.AUTO,
        onTryingProvider: (LyricsProvider) -> Unit = {}
    ): OnlineLyricsResult? = withContext(Dispatchers.IO) {
        val cleanTitle = cleanQuery(title)
        val cleanArtist = cleanArtistQuery(artist)
        if (cleanTitle.isBlank()) return@withContext null

        val cacheKey = "${preferredProvider.id}|${cleanTitle.lowercase(Locale.US)}|${cleanArtist.lowercase(Locale.US)}"
        cache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) {
                return@withContext cached
            }
        }

        val chain = if (preferredProvider == LyricsProvider.AUTO) {
            listOf(
                LyricsProvider.APPLE_MUSIC,
                LyricsProvider.MUSIXMATCH,
                LyricsProvider.SPOTIFY,
                LyricsProvider.BETTER_LYRICS,
                LyricsProvider.LRCLIB,
                LyricsProvider.NETEASE,
                LyricsProvider.QQ_MUSIC,
                LyricsProvider.KUGOU,
                LyricsProvider.LYRIST,
                LyricsProvider.LYRICS_OVH
            )
        } else {
            listOf(preferredProvider)
        }

        var plainFallback: OnlineLyricsResult? = null
        for (provider in chain) {
            onTryingProvider(provider)
            val result = runCatching {
                when (provider) {
                    LyricsProvider.APPLE_MUSIC -> fetchViaLyricsPlus(cleanTitle, cleanArtist, album, durationMs, "apple,lyricsplus", LyricsProvider.APPLE_MUSIC)
                    LyricsProvider.MUSIXMATCH -> fetchViaLyricsPlus(cleanTitle, cleanArtist, album, durationMs, "musixmatch,musixmatch-word", LyricsProvider.MUSIXMATCH)
                    LyricsProvider.SPOTIFY -> fetchViaLyricsPlus(cleanTitle, cleanArtist, album, durationMs, "spotify", LyricsProvider.SPOTIFY)
                    LyricsProvider.BETTER_LYRICS -> fetchBetterLyrics(cleanTitle, cleanArtist)
                    LyricsProvider.LRCLIB -> fetchLrclib(cleanTitle, cleanArtist, album, durationMs)
                    LyricsProvider.NETEASE -> fetchNetEase(cleanTitle, cleanArtist)
                    LyricsProvider.QQ_MUSIC -> fetchQqMusic(cleanTitle, cleanArtist)
                    LyricsProvider.KUGOU -> fetchKuGou(cleanTitle, cleanArtist, durationMs)
                    LyricsProvider.LYRIST -> fetchLyristGenius(cleanTitle, cleanArtist)
                    LyricsProvider.LYRICS_OVH -> fetchLyricsOvh(cleanTitle, cleanArtist)
                    LyricsProvider.AUTO -> null
                }
            }.getOrNull()

            if (result != null && result.lrcText.isNotBlank()) {
                if (result.isSynced || preferredProvider != LyricsProvider.AUTO) {
                    cache[cacheKey] = System.currentTimeMillis() to result
                    return@withContext result
                }
                if (plainFallback == null) plainFallback = result
            }
        }
        if (plainFallback != null) {
            cache[cacheKey] = System.currentTimeMillis() to plainFallback
        }
        plainFallback
    }

    private fun fetchViaLyricsPlus(
        title: String,
        artist: String,
        album: String,
        durationMs: Long,
        sourceParam: String,
        provider: LyricsProvider
    ): OnlineLyricsResult? {
        val durSec = (durationMs / 1000L).coerceAtLeast(0L)
        for (host in lyricsPlusHosts) {
            val url = buildString {
                append(host)
                append("/v2/lyrics/get?title=").append(enc(title))
                if (artist.isNotBlank()) append("&artist=").append(enc(artist))
                if (album.isNotBlank()) append("&album=").append(enc(album))
                if (durSec > 0) append("&duration=").append(durSec)
                append("&source=").append(sourceParam)
            }
            val body = httpGet(url) ?: continue
            val parsed = parseLyricsPlusJson(body, provider, title, artist)
            if (parsed != null) return parsed
        }
        return null
    }

    private fun parseLyricsPlusJson(
        body: String,
        provider: LyricsProvider,
        title: String,
        artist: String
    ): OnlineLyricsResult? {
        val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull() ?: return null
        val lyricsArr = root["lyrics"] as? JsonArray ?: return null
        if (lyricsArr.isEmpty()) return null

        var wordSynced = false
        val lrcBuilder = StringBuilder()
        val transBuilder = StringBuilder()

        lyricsArr.forEach { el ->
            val obj = el as? JsonObject ?: return@forEach
            val timeMs = obj["time"]?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: 0L
            val text = obj["text"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val syllabus = obj["syllabus"] as? JsonArray
            val ts = LrcParser.formatTimestamp(timeMs)

            if (syllabus != null && syllabus.isNotEmpty()) {
                wordSynced = true
                lrcBuilder.append("[$ts]")
                syllabus.forEach { sEl ->
                    val sObj = sEl as? JsonObject ?: return@forEach
                    val wt = sObj["time"]?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: timeMs
                    val wText = sObj["text"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    if (wText.isNotEmpty()) {
                        lrcBuilder.append("<${LrcParser.formatTimestamp(wt)}>$wText")
                    }
                }
                lrcBuilder.append('\n')
            } else if (text.isNotBlank()) {
                lrcBuilder.append("[$ts]$text\n")
            }

            val trans = obj["translation"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (trans.isNotBlank()) {
                transBuilder.append("[$ts]$trans\n")
            }
        }

        val lrc = lrcBuilder.toString().trim()
        if (lrc.isBlank()) return null
        return OnlineLyricsResult(
            provider = provider,
            lrcText = lrc,
            translationText = transBuilder.toString().trim(),
            isSynced = true,
            isWordSynced = wordSynced,
            matchedTitle = title,
            matchedArtist = artist
        )
    }

    private fun fetchBetterLyrics(title: String, artist: String): OnlineLyricsResult? {
        val url = "https://api.betterlyrics.org/getLyrics?a=${enc(artist)}&s=${enc(title)}"
        val body = httpGet(url) ?: return null
        val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()

        val ttmlRaw = root?.get("ttml")?.jsonPrimitive?.contentOrNull
            ?: root?.get("lyrics")?.jsonPrimitive?.contentOrNull
            ?: if (body.trimStart().startsWith("<")) body else null

        if (!ttmlRaw.isNullOrBlank()) {
            val converted = if (ttmlRaw.contains("<p ") || ttmlRaw.contains("<tt")) {
                parseTtmlToLrc(ttmlRaw)
            } else {
                ttmlRaw
            }
            if (converted.isNotBlank()) {
                val parsed = LrcParser.parse(converted)
                if (parsed.lines.isNotEmpty()) {
                    return OnlineLyricsResult(
                        provider = LyricsProvider.BETTER_LYRICS,
                        lrcText = converted,
                        isSynced = parsed.isSynced,
                        isWordSynced = parsed.isEnhanced,
                        matchedTitle = title,
                        matchedArtist = artist
                    )
                }
            }
        }

        val alt = httpGet(
            "${lyricsPlusHosts.first()}/v2/lyrics/get?title=${enc(title)}&artist=${enc(artist)}&source=lyricsplus,musixmatch"
        )
        return alt?.let { parseLyricsPlusJson(it, LyricsProvider.BETTER_LYRICS, title, artist) }
    }

    private fun fetchLrclib(
        title: String,
        artist: String,
        album: String,
        durationMs: Long
    ): OnlineLyricsResult? {
        val durSec = (durationMs / 1000L).coerceAtLeast(0L)
        if (artist.isNotBlank()) {
            val directUrl = buildString {
                append("https://lrclib.net/api/get?track_name=").append(enc(title))
                append("&artist_name=").append(enc(artist))
                if (album.isNotBlank()) append("&album_name=").append(enc(album))
                if (durSec > 0) append("&duration=").append(durSec)
            }
            httpGet(directUrl)?.let { body ->
                parseLrclibItem(runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull())?.let {
                    return it
                }
            }
        }

        val searchQueries = buildList {
            if (artist.isNotBlank()) add("$artist $title")
            add(title)
        }.distinct()

        for (q in searchQueries) {
            val searchUrl = "https://lrclib.net/api/search?q=${enc(q)}"
            val body = httpGet(searchUrl) ?: continue
            val arr = runCatching { json.parseToJsonElement(body).jsonArray }.getOrNull() ?: continue
            val scored = arr.mapNotNull { el ->
                val obj = el as? JsonObject ?: return@mapNotNull null
                val item = parseLrclibItem(obj) ?: return@mapNotNull null
                val itemDurSec = obj["duration"]?.jsonPrimitive?.doubleOrNull?.toLong() ?: 0L
                val durDiff = if (durSec > 0L && itemDurSec > 0L) abs(durSec - itemDurSec) else 0L
                val syncBonus = if (item.isSynced) 1000L else 0L
                item to (syncBonus - durDiff)
            }
            val best = scored.maxByOrNull { it.second }?.first
            if (best != null) return best
        }
        return null
    }

    private fun parseLrclibItem(obj: JsonObject?): OnlineLyricsResult? {
        if (obj == null) return null
        val synced = obj["syncedLyrics"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val plain = obj["plainLyrics"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val text = synced.ifBlank { plain }
        if (text.isBlank()) return null
        return OnlineLyricsResult(
            provider = LyricsProvider.LRCLIB,
            lrcText = text,
            isSynced = synced.isNotBlank(),
            matchedTitle = obj["trackName"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            matchedArtist = obj["artistName"]?.jsonPrimitive?.contentOrNull.orEmpty()
        )
    }

    private fun fetchNetEase(title: String, artist: String): OnlineLyricsResult? {
        val query = if (artist.isNotBlank()) "$title $artist" else title
        val searchUrl = "https://music.163.com/api/search/get/web?s=${enc(query)}&type=1&limit=5&offset=0"
        val searchBody = httpGet(searchUrl, mapOf("Referer" to "https://music.163.com/")) ?: return null
        val root = runCatching { json.parseToJsonElement(searchBody).jsonObject }.getOrNull() ?: return null
        val songs = root["result"]?.jsonObject?.get("songs") as? JsonArray ?: return null
        val firstSong = songs.firstOrNull()?.jsonObject ?: return null
        val songId = firstSong["id"]?.jsonPrimitive?.contentOrNull ?: return null
        val matchedTitle = firstSong["name"]?.jsonPrimitive?.contentOrNull ?: title

        val lyricUrl = "https://music.163.com/api/song/lyric?id=$songId&lv=1&kv=1&tv=-1"
        val lyricBody = httpGet(lyricUrl, mapOf("Referer" to "https://music.163.com/")) ?: return null
        val lRoot = runCatching { json.parseToJsonElement(lyricBody).jsonObject }.getOrNull() ?: return null
        val lrc = lRoot["lrc"]?.jsonObject?.get("lyric")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val tlyric = lRoot["tlyric"]?.jsonObject?.get("lyric")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (lrc.isBlank()) return null

        val parsed = LrcParser.parse(lrc, tlyric)
        return OnlineLyricsResult(
            provider = LyricsProvider.NETEASE,
            lrcText = lrc,
            translationText = tlyric,
            isSynced = parsed.isSynced,
            matchedTitle = matchedTitle,
            matchedArtist = artist
        )
    }

    private fun fetchQqMusic(title: String, artist: String): OnlineLyricsResult? {
        val query = if (artist.isNotBlank()) "$title $artist" else title
        val searchUrl = "https://c.y.qq.com/soso/fcgi-bin/client_search_cp?p=1&n=3&w=${enc(query)}&format=json"
        val searchBody = httpGet(searchUrl, mapOf("Referer" to "https://y.qq.com/")) ?: return null
        val root = runCatching { json.parseToJsonElement(searchBody).jsonObject }.getOrNull() ?: return null
        val list = root["data"]?.jsonObject?.get("song")?.jsonObject?.get("list") as? JsonArray ?: return null
        val song = list.firstOrNull()?.jsonObject ?: return null
        val songMid = song["songmid"]?.jsonPrimitive?.contentOrNull ?: return null

        val lyricUrl = "https://c.y.qq.com/lyric/fcgi-bin/fcg_query_lyric_new.fcg?songmid=$songMid&format=json&nobase64=1"
        val lyricBody = httpGet(lyricUrl, mapOf("Referer" to "https://y.qq.com/")) ?: return null
        val lRoot = runCatching { json.parseToJsonElement(lyricBody).jsonObject }.getOrNull() ?: return null
        val lrc = unescapeXml(lRoot["lyric"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty())
        val trans = unescapeXml(lRoot["trans"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty())
        if (lrc.isBlank()) return null

        val parsed = LrcParser.parse(lrc, trans)
        return OnlineLyricsResult(
            provider = LyricsProvider.QQ_MUSIC,
            lrcText = lrc,
            translationText = trans,
            isSynced = parsed.isSynced,
            matchedTitle = song["songname"]?.jsonPrimitive?.contentOrNull ?: title,
            matchedArtist = artist
        )
    }

    private fun fetchKuGou(title: String, artist: String, durationMs: Long): OnlineLyricsResult? {
        val keyword = if (artist.isNotBlank()) "$artist-$title" else title
        val durParam = if (durationMs > 0L) "&duration=$durationMs" else ""
        val searchUrl = "https://krcs.kugou.com/search?ver=1&man=yes&client=mobi&keyword=${enc(keyword)}$durParam"
        val searchBody = httpGet(searchUrl) ?: return null
        val root = runCatching { json.parseToJsonElement(searchBody).jsonObject }.getOrNull() ?: return null
        val candidates = root["candidates"] as? JsonArray ?: return null
        val best = candidates.firstOrNull()?.jsonObject ?: return null
        val id = best["id"]?.jsonPrimitive?.contentOrNull ?: return null
        val accessKey = best["accesskey"]?.jsonPrimitive?.contentOrNull ?: return null

        val dlUrl = "https://krcs.kugou.com/download?ver=1&client=pc&id=$id&accesskey=$accessKey&fmt=lrc&charset=utf8"
        val dlBody = httpGet(dlUrl) ?: return null
        val dlObj = runCatching { json.parseToJsonElement(dlBody).jsonObject }.getOrNull() ?: return null
        val encodedContent = dlObj["content"]?.jsonPrimitive?.contentOrNull ?: return null
        val decoded = runCatching {
            String(Base64.decode(encodedContent, Base64.DEFAULT), Charsets.UTF_8)
        }.getOrNull()?.trim().orEmpty()
        if (decoded.isBlank()) return null

        val parsed = LrcParser.parse(decoded)
        return OnlineLyricsResult(
            provider = LyricsProvider.KUGOU,
            lrcText = decoded,
            isSynced = parsed.isSynced,
            matchedTitle = best["song"]?.jsonPrimitive?.contentOrNull ?: title,
            matchedArtist = best["singer"]?.jsonPrimitive?.contentOrNull ?: artist
        )
    }

    private fun fetchLyristGenius(title: String, artist: String): OnlineLyricsResult? {
        val url = if (artist.isNotBlank()) {
            "https://lyrist.vercel.app/api/${encPath(title)}/${encPath(artist)}"
        } else {
            "https://lyrist.vercel.app/api/${encPath(title)}"
        }
        val body = httpGet(url) ?: return null
        val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull() ?: return null
        val plain = root["lyrics"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (plain.isBlank()) return null
        return OnlineLyricsResult(
            provider = LyricsProvider.LYRIST,
            lrcText = plain,
            isSynced = false,
            matchedTitle = root["title"]?.jsonPrimitive?.contentOrNull ?: title,
            matchedArtist = root["artist"]?.jsonPrimitive?.contentOrNull ?: artist
        )
    }

    private fun fetchLyricsOvh(title: String, artist: String): OnlineLyricsResult? {
        val safeArtist = artist.ifBlank { "Unknown" }
        val url = "https://api.lyrics.ovh/v1/${encPath(safeArtist)}/${encPath(title)}"
        val body = httpGet(url) ?: return null
        val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull() ?: return null
        val plain = root["lyrics"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (plain.isBlank()) return null
        return OnlineLyricsResult(
            provider = LyricsProvider.LYRICS_OVH,
            lrcText = plain,
            isSynced = false,
            matchedTitle = title,
            matchedArtist = safeArtist
        )
    }

    private fun parseTtmlToLrc(ttml: String): String {
        val pRegex = Regex("<p[^>]*begin=\"([^\"]+)\"[^>]*>(.*?)</p>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val spanRegex = Regex("<span[^>]*begin=\"([^\"]+)\"[^>]*>(.*?)</span>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val tagStrip = Regex("<[^>]+>")
        val sb = StringBuilder()

        pRegex.findAll(ttml).forEach { match ->
            val lineMs = parseTtmlTimeMs(match.groupValues[1])
            val inner = match.groupValues[2]
            val spans = spanRegex.findAll(inner).toList()
            val ts = LrcParser.formatTimestamp(lineMs)
            if (spans.isNotEmpty()) {
                sb.append("[$ts]")
                spans.forEach { sp ->
                    val wMs = parseTtmlTimeMs(sp.groupValues[1])
                    val wTxt = unescapeXml(tagStrip.replace(sp.groupValues[2], ""))
                    if (wTxt.isNotEmpty()) {
                        sb.append("<${LrcParser.formatTimestamp(wMs)}>$wTxt")
                    }
                }
                sb.append('\n')
            } else {
                val plain = unescapeXml(tagStrip.replace(inner, "")).trim()
                if (plain.isNotBlank()) {
                    sb.append("[$ts]$plain\n")
                }
            }
        }
        return sb.toString().trim()
    }

    private fun parseTtmlTimeMs(raw: String): Long {
        val s = raw.trim().removeSuffix("s")
        if (!s.contains(":")) {
            return ((s.toDoubleOrNull() ?: 0.0) * 1000.0).toLong()
        }
        val parts = s.split(":")
        return when (parts.size) {
            2 -> {
                val min = parts[0].toLongOrNull() ?: 0L
                val sec = parts[1].toDoubleOrNull() ?: 0.0
                min * 60_000L + (sec * 1000.0).toLong()
            }
            3 -> {
                val hr = parts[0].toLongOrNull() ?: 0L
                val min = parts[1].toLongOrNull() ?: 0L
                val sec = parts[2].toDoubleOrNull() ?: 0.0
                hr * 3_600_000L + min * 60_000L + (sec * 1000.0).toLong()
            }
            else -> 0L
        }
    }

    private fun unescapeXml(s: String): String = s
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")

    private fun httpGet(url: String, extraHeaders: Map<String, String> = emptyMap()): String? {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json, text/plain, */*")
        extraHeaders.forEach { (k, v) -> builder.header(k, v) }
        client.newCall(builder.build()).execute().use { resp ->
            if (!resp.isSuccessful) return null
            return resp.body?.string()
        }
    }

    private fun cleanQuery(raw: String): String = raw
        .replace(Regex("\\([^)]*(official|audio|video|lyric|remaster|feat\\.|ft\\.|jesc|eurovision)[^)]*\\)", RegexOption.IGNORE_CASE), "")
        .replace(Regex("\\[[^]]*(official|audio|video|lyric|flac|hi-res|jesc)[^]]*]", RegexOption.IGNORE_CASE), "")
        .replace(Regex("\\.(mp3|flac|wav|m4a|ogg|opus|aac)$", RegexOption.IGNORE_CASE), "")
        .replace(Regex("\\s{2,}"), " ")
        .trim()

    private fun cleanArtistQuery(raw: String): String = raw
        .replace(Regex("\\s*-\\s*Topic$", RegexOption.IGNORE_CASE), "")
        .split(",", "·", "•", "&", "feat.", "ft.")
        .firstOrNull()
        ?.trim()
        .orEmpty()
        .takeIf { !it.equals("Unknown Artist", ignoreCase = true) && !it.equals("YouTube Music", ignoreCase = true) }
        .orEmpty()

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun encPath(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")
}
