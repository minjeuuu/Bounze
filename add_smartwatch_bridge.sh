#!/data/data/com.termux/files/usr/bin/bash
set -e

if [ ! -d ".git" ]; then
  echo "Error: Run this script inside your ~/Bounze repository folder."
  exit 1
fi

WEAR_DIR="app/src/main/java/com/example/orng/wearable"
WEAR_FILE="$WEAR_DIR/SmartwatchDisplayBridge.kt"
SVC_FILE="app/src/main/java/com/example/orng/audio/OrngPlaybackService.kt"

mkdir -p "$WEAR_DIR"

echo "1. Pulling latest main..."
git pull --rebase origin main || true

echo "2. Writing SmartwatchDisplayBridge.kt..."

cat > "$WEAR_FILE" <<'EOF'
package com.example.orng.wearable

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Shader
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaMetadata
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.ByteArrayOutputStream
import java.text.Normalizer
import java.util.LinkedHashMap
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.roundToInt

enum class WatchDeviceProfile(
    val id: String,
    val displayName: String,
    val screenSpec: String,
    val artWidthPx: Int,
    val artHeightPx: Int,
    val maxArtBytes: Int,
    val maxTitleChars: Int,
    val maxArtistChars: Int,
    val maxAlbumChars: Int,
    val minBlePushIntervalMs: Long,
    val supportsUnicodeExtendedScripts: Boolean,
    val applyOledControlScrim: Boolean
) {
    SAMSUNG_GALAXY_FIT3(
        id = "samsung_fit3",
        displayName = "Samsung Galaxy Fit3",
        screenSpec = "1.6\" AMOLED · 256×402",
        artWidthPx = 256,
        artHeightPx = 256,
        maxArtBytes = 46_000,
        maxTitleChars = 28,
        maxArtistChars = 24,
        maxAlbumChars = 24,
        minBlePushIntervalMs = 1_200L,
        supportsUnicodeExtendedScripts = false,
        applyOledControlScrim = true
    ),
    SAMSUNG_GALAXY_WATCH(
        id = "samsung_galaxy_watch",
        displayName = "Samsung Galaxy Watch",
        screenSpec = "Super AMOLED · 450×450",
        artWidthPx = 384,
        artHeightPx = 384,
        maxArtBytes = 140_000,
        maxTitleChars = 42,
        maxArtistChars = 36,
        maxAlbumChars = 36,
        minBlePushIntervalMs = 600L,
        supportsUnicodeExtendedScripts = true,
        applyOledControlScrim = true
    ),
    WEAR_OS_WATCH(
        id = "wear_os",
        displayName = "Wear OS Smartwatch",
        screenSpec = "AMOLED · 384×384",
        artWidthPx = 384,
        artHeightPx = 384,
        maxArtBytes = 140_000,
        maxTitleChars = 40,
        maxArtistChars = 34,
        maxAlbumChars = 34,
        minBlePushIntervalMs = 650L,
        supportsUnicodeExtendedScripts = true,
        applyOledControlScrim = true
    ),
    FITNESS_BAND_COMPACT(
        id = "fitness_band",
        displayName = "Smart Fitness Band",
        screenSpec = "Compact OLED · 192×192",
        artWidthPx = 192,
        artHeightPx = 192,
        maxArtBytes = 28_000,
        maxTitleChars = 22,
        maxArtistChars = 18,
        maxAlbumChars = 18,
        minBlePushIntervalMs = 1_500L,
        supportsUnicodeExtendedScripts = false,
        applyOledControlScrim = true
    ),
    BLE_AVRCP_GENERIC(
        id = "avrcp_generic",
        displayName = "Bluetooth Media Display",
        screenSpec = "AVRCP 1.6 · 320×320",
        artWidthPx = 320,
        artHeightPx = 320,
        maxArtBytes = 90_000,
        maxTitleChars = 34,
        maxArtistChars = 28,
        maxAlbumChars = 28,
        minBlePushIntervalMs = 900L,
        supportsUnicodeExtendedScripts = true,
        applyOledControlScrim = false
    );

    companion object {
        fun byId(id: String): WatchDeviceProfile =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: SAMSUNG_GALAXY_FIT3
    }
}

enum class WatchDisplayMode(val id: String, val label: String, val description: String) {
    ALBUM_ART_PRO(
        id = "album_art_pro",
        label = "HD COVER",
        description = "Center-cropped OLED artwork with legible watch transport scrim"
    ),
    LIVE_LYRICS_SYNC(
        id = "live_lyrics_sync",
        label = "LIVE LYRICS",
        description = "Mirrors the active synced lyric line directly onto your watch screen"
    ),
    MINIMAL_OLED(
        id = "minimal_oled",
        label = "AMOLED PURE",
        description = "High-contrast dark background with crisp title & artist for max battery"
    );

    companion object {
        fun byId(id: String): WatchDisplayMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: ALBUM_ART_PRO
    }
}

data class WatchBridgeConfig(
    val enabled: Boolean = true,
    val autoDetectWatch: Boolean = true,
    val manualProfile: WatchDeviceProfile = WatchDeviceProfile.SAMSUNG_GALAXY_FIT3,
    val displayMode: WatchDisplayMode = WatchDisplayMode.ALBUM_ART_PRO,
    val stripTitleNoise: Boolean = true,
    val oledContrastBoost: Boolean = true,
    val oledControlScrim: Boolean = true,
    val rtosFontSafeTransliteration: Boolean = true,
    val sendLegacyAvrcpBroadcasts: Boolean = true,
    val showPlaybackStatusBadge: Boolean = true
)

data class WatchConnectionState(
    val isWatchConnected: Boolean = false,
    val connectedDeviceName: String = "",
    val activeProfile: WatchDeviceProfile = WatchDeviceProfile.SAMSUNG_GALAXY_FIT3,
    val samsungWearableInstalled: Boolean = false,
    val lastSyncedTitle: String = "",
    val lastSyncedArtist: String = "",
    val lastSyncedAlbum: String = "",
    val lastSyncedArtBytes: Int = 0,
    val lastSyncTimestampMs: Long = 0L,
    val syncCount: Long = 0L
)

data class WatchTrackPayload(
    val trackId: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val isPlaying: Boolean = false,
    val playbackSpeed: Float = 1.0f,
    val activeLyricLine: String = "",
    val nextLyricLine: String = "",
    val queueIndex: Int = 0,
    val queueSize: Int = 1,
    val isKaraokeActive: Boolean = false,
    val isLiveRadio: Boolean = false,
    val artworkBitmap: Bitmap? = null
)

data class FormattedWatchMetadata(
    val title: String,
    val artist: String,
    val album: String,
    val subtitle: String,
    val artworkJpegBytes: ByteArray?,
    val profile: WatchDeviceProfile
)

object WatchArtworkOptimizer {

    private const val MAX_CACHE_ENTRIES = 12
    private val cacheLock = Any()
    private val encodedArtCache = object : LinkedHashMap<String, ByteArray>(MAX_CACHE_ENTRIES + 1, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ByteArray>?): Boolean {
            return size > MAX_CACHE_ENTRIES
        }
    }

    fun clearCache() {
        synchronized(cacheLock) { encodedArtCache.clear() }
    }

    fun optimizeForWatch(
        source: Bitmap?,
        trackKey: String,
        profile: WatchDeviceProfile,
        config: WatchBridgeConfig
    ): ByteArray? {
        if (source == null || source.isRecycled) return null
        if (config.displayMode == WatchDisplayMode.MINIMAL_OLED) {
            return renderMinimalOledBadge(profile)
        }

        val cacheKey = buildString {
            append(trackKey)
            append('|').append(profile.id)
            append('|').append(config.oledContrastBoost)
            append('|').append(config.oledControlScrim)
            append('|').append(source.width).append('x').append(source.height)
        }

        synchronized(cacheLock) {
            encodedArtCache[cacheKey]?.let { return it }
        }

        val targetW = profile.artWidthPx.coerceIn(128, 512)
        val targetH = profile.artHeightPx.coerceIn(128, 512)
        val outBmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)

        try {
            val canvas = Canvas(outBmp)
            val srcW = source.width.coerceAtLeast(1)
            val srcH = source.height.coerceAtLeast(1)

            val targetAspect = targetW.toFloat() / targetH.toFloat()
            val srcAspect = srcW.toFloat() / srcH.toFloat()
            val srcRect = if (srcAspect > targetAspect) {
                val croppedW = (srcH * targetAspect).roundToInt().coerceIn(1, srcW)
                val left = (srcW - croppedW) / 2
                Rect(left, 0, left + croppedW, srcH)
            } else {
                val croppedH = (srcW / targetAspect).roundToInt().coerceIn(1, srcH)
                val top = (srcH - croppedH) / 2
                Rect(0, top, srcW, top + croppedH)
            }

            val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
            if (config.oledContrastBoost) {
                val satMatrix = ColorMatrix().apply { setSaturation(1.12f) }
                val contrast = 1.07f
                val translate = (-0.5f * contrast + 0.5f) * 255f
                val contrastMatrix = ColorMatrix(
                    floatArrayOf(
                        contrast, 0f, 0f, 0f, translate,
                        0f, contrast, 0f, 0f, translate,
                        0f, 0f, contrast, 0f, translate,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                satMatrix.postConcat(contrastMatrix)
                imgPaint.colorFilter = ColorMatrixColorFilter(satMatrix)
            }

            canvas.drawBitmap(source, srcRect, Rect(0, 0, targetW, targetH), imgPaint)

            if (config.oledControlScrim && profile.applyOledControlScrim) {
                val topScrim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, 0f, targetH * 0.34f,
                        intArrayOf(0x99000000.toInt(), 0x33000000, 0x00000000),
                        floatArrayOf(0f, 0.55f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, targetW.toFloat(), targetH * 0.34f, topScrim)

                val bottomScrim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, targetH * 0.52f, 0f, targetH.toFloat(),
                        intArrayOf(0x00000000, 0x55000000, 0xC8000000.toInt()),
                        floatArrayOf(0f, 0.45f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, targetH * 0.52f, targetW.toFloat(), targetH.toFloat(), bottomScrim)
            }

            val bytes = compressWithinBudget(outBmp, profile.maxArtBytes)
            if (bytes.isNotEmpty()) {
                synchronized(cacheLock) {
                    encodedArtCache[cacheKey] = bytes
                }
            }
            return bytes.takeIf { it.isNotEmpty() }
        } finally {
            outBmp.recycle()
        }
    }

    private fun renderMinimalOledBadge(profile: WatchDeviceProfile): ByteArray {
        val w = profile.artWidthPx.coerceIn(128, 384)
        val h = profile.artHeightPx.coerceIn(128, 384)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        return try {
            val c = Canvas(bmp)
            c.drawColor(0xFF05060A.toInt())
            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFCCFF00.toInt()
                style = Paint.Style.STROKE
                strokeWidth = (w * 0.03f).coerceAtLeast(3f)
            }
            val cx = w * 0.5f
            val cy = h * 0.5f
            c.drawCircle(cx, cy, w * 0.30f, ringPaint)
            c.drawCircle(cx, cy, w * 0.14f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x33CCFF00 })
            c.drawCircle(cx, cy, w * 0.06f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFCCFF00.toInt() })
            compressWithinBudget(bmp, profile.maxArtBytes)
        } finally {
            bmp.recycle()
        }
    }

    private fun compressWithinBudget(bitmap: Bitmap, maxBytes: Int): ByteArray {
        val qualities = intArrayOf(90, 82, 74, 64, 52, 42)
        val baos = ByteArrayOutputStream()
        var lastBytes = ByteArray(0)
        for (q in qualities) {
            baos.reset()
            bitmap.compress(Bitmap.CompressFormat.JPEG, q, baos)
            val current = baos.toByteArray()
            lastBytes = current
            if (current.size <= maxBytes) return current
        }
        return lastBytes
    }
}

object WatchMetadataFormatter {

    private val bracketClutterRegex = Regex(
        """(?i)\s*[\(\[\{]\s*(?:official\s*(?:music\s*)?(?:video|audio|lyric(?:s)?\s*video|visuali[sz]er|mv|m/v|performance|live)|lyric(?:s)?|audio\s*only|music\s*video|m/v|mv|hd|4k|hq|remastered(?:\s+\d{4})?|explicit|clean)\s*[\)\]\}]"""
    )
    private val trailingPipeRegex = Regex("""(?i)\s*[|｜/]{1,2}\s*(?:official|music\s*video|audio|lyrics|hd|4k).*$""")
    private val topicSuffixRegex = Regex("""(?i)\s*-\s*topic$""")

    fun format(
        payload: WatchTrackPayload,
        profile: WatchDeviceProfile,
        config: WatchBridgeConfig,
        artworkBytes: ByteArray?
    ): FormattedWatchMetadata {
        val rawTitle = if (config.stripTitleNoise) cleanWatchTitle(payload.title) else payload.title.trim()
        val rawArtist = if (config.stripTitleNoise) cleanWatchArtist(payload.artist) else payload.artist.trim()
        val rawAlbum = payload.album.trim().ifBlank { "BOUNZE!" }

        val safeTitle = sanitizeForWatchFont(rawTitle.ifBlank { "BOUNZE!" }, profile, config)
        val safeArtist = sanitizeForWatchFont(rawArtist.ifBlank { "Studio Audio" }, profile, config)
        val safeAlbum = sanitizeForWatchFont(rawAlbum, profile, config)
        val statusPrefix = buildStatusPrefix(payload, config)

        val finalTitle: String
        val finalArtist: String
        val finalAlbum: String

        when (config.displayMode) {
            WatchDisplayMode.LIVE_LYRICS_SYNC -> {
                val activeLyric = sanitizeForWatchFont(payload.activeLyricLine.trim(), profile, config)
                finalTitle = ellipsizeSmart(
                    if (statusPrefix.isNotBlank()) "$statusPrefix $safeTitle" else safeTitle,
                    profile.maxTitleChars
                )
                if (activeLyric.isNotBlank()) {
                    finalArtist = ellipsizeSmart("♪ $activeLyric", profile.maxArtistChars + 10)
                    finalAlbum = ellipsizeSmart(safeArtist, profile.maxAlbumChars)
                } else {
                    finalArtist = ellipsizeSmart(safeArtist, profile.maxArtistChars)
                    finalAlbum = ellipsizeSmart(safeAlbum, profile.maxAlbumChars)
                }
            }
            WatchDisplayMode.ALBUM_ART_PRO, WatchDisplayMode.MINIMAL_OLED -> {
                finalTitle = ellipsizeSmart(
                    if (statusPrefix.isNotBlank()) "$statusPrefix $safeTitle" else safeTitle,
                    profile.maxTitleChars
                )
                finalArtist = ellipsizeSmart(safeArtist, profile.maxArtistChars)
                finalAlbum = ellipsizeSmart(safeAlbum, profile.maxAlbumChars)
            }
        }

        val subtitle = buildString {
            append(finalArtist)
            if (finalAlbum.isNotBlank() && !finalAlbum.equals(finalTitle, ignoreCase = true)) {
                append(" · ").append(finalAlbum)
            }
        }

        return FormattedWatchMetadata(
            title = finalTitle,
            artist = finalArtist,
            album = finalAlbum,
            subtitle = subtitle,
            artworkJpegBytes = artworkBytes,
            profile = profile
        )
    }

    private fun buildStatusPrefix(payload: WatchTrackPayload, config: WatchBridgeConfig): String {
        if (!config.showPlaybackStatusBadge) return ""
        return when {
            payload.isLiveRadio -> "[LIVE]"
            payload.isKaraokeActive -> "[MIC]"
            payload.playbackSpeed >= 1.24f || payload.playbackSpeed <= 0.85f ->
                String.format(Locale.US, "[%.2gx]", payload.playbackSpeed)
            else -> ""
        }
    }

    fun cleanWatchTitle(raw: String): String = raw
        .replace(bracketClutterRegex, " ")
        .replace(trailingPipeRegex, "")
        .replace(Regex("""\s{2,}"""), " ")
        .trim()
        .ifBlank { raw.trim() }

    fun cleanWatchArtist(raw: String): String = raw
        .replace(topicSuffixRegex, "")
        .replace("VEVO", "", ignoreCase = true)
        .replace(Regex("""\s{2,}"""), " ")
        .trim()
        .ifBlank { raw.trim() }

    private fun sanitizeForWatchFont(
        text: String,
        profile: WatchDeviceProfile,
        config: WatchBridgeConfig
    ): String {
        if (text.isBlank()) return ""
        if (profile.supportsUnicodeExtendedScripts || !config.rtosFontSafeTransliteration) return text
        val sb = StringBuilder(text.length)
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            val charCount = Character.charCount(cp)
            when {
                cp in 0x0020..0x024F ||
                    cp in 0x0370..0x04FF ||
                    cp in 0x3040..0x30FF ||
                    cp in 0x4E00..0x9FFF ||
                    cp in 0xAC00..0xD7AF ||
                    cp == 0x00B7 || cp == 0x2013 || cp == 0x2014 || cp == 0x2018 ||
                    cp == 0x2019 || cp == 0x201C || cp == 0x201D || cp == 0x2026 ||
                    cp == 0x266A || cp == 0x266B -> sb.appendCodePoint(cp)
                cp in 0x1700..0x171F -> Unit
                else -> {
                    val str = String(Character.toChars(cp))
                    val decomposed = Normalizer.normalize(str, Normalizer.Form.NFKD)
                        .replace(Regex("""[^\x20-\x7E]"""), "")
                    if (decomposed.isNotBlank()) sb.append(decomposed)
                }
            }
            i += charCount
        }
        return sb.toString().replace(Regex("""\s{2,}"""), " ").trim()
    }

    private fun ellipsizeSmart(text: String, maxChars: Int): String {
        val clean = text.trim()
        if (clean.length <= maxChars || maxChars < 6) return clean
        val cut = clean.substring(0, maxChars - 1)
        val lastSpace = cut.lastIndexOf(' ')
        return if (lastSpace >= maxChars / 2) {
            cut.substring(0, lastSpace).trimEnd(',', '-', '·') + "…"
        } else {
            cut.trimEnd() + "…"
        }
    }
}

object SmartwatchDisplayBridge {

    private const val ACTION_AVRCP_META_CHANGED = "com.android.music.metachanged"
    private const val ACTION_AVRCP_PLAYSTATE_CHANGED = "com.android.music.playstatechanged"

    private val samsungWearablePackages = listOf(
        "com.samsung.android.app.watchmanager",
        "com.samsung.android.geargplugin",
        "com.samsung.android.waterplugin",
        "com.samsung.android.heartplugin",
        "com.samsung.android.modenaplugin"
    )

    private val _config = MutableStateFlow(WatchBridgeConfig())
    val config: StateFlow<WatchBridgeConfig> = _config.asStateFlow()

    private val _state = MutableStateFlow(WatchConnectionState())
    val state: StateFlow<WatchConnectionState> = _state.asStateFlow()

    private val lastBlePushRealtimeMs = AtomicLong(0L)
    private var lastPushedTrackKey: String = ""
    private var lastPushedPlaying: Boolean = false
    private var lastPushedLyric: String = ""

    @Volatile
    private var bluetoothReceiverRegistered = false

    @Volatile
    private var onWatchReconnectCallback: (() -> Unit)? = null

    private val btConnectionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (context == null || intent == null) return
            when (intent.action) {
                BluetoothDevice.ACTION_ACL_CONNECTED,
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    refreshConnectedWatch(context)
                    if (intent.action == BluetoothDevice.ACTION_ACL_CONNECTED) {
                        lastBlePushRealtimeMs.set(0L)
                        onWatchReconnectCallback?.invoke()
                    }
                }
            }
        }
    }

    fun initialize(context: Context, onWatchReconnected: (() -> Unit)? = null) {
        onWatchReconnectCallback = onWatchReconnected
        refreshConnectedWatch(context)
        registerBluetoothMonitor(context.applicationContext)
    }

    fun release(context: Context) {
        if (bluetoothReceiverRegistered) {
            runCatching { context.applicationContext.unregisterReceiver(btConnectionReceiver) }
            bluetoothReceiverRegistered = false
        }
        onWatchReconnectCallback = null
        WatchArtworkOptimizer.clearCache()
    }

    fun updateConfig(transform: (WatchBridgeConfig) -> WatchBridgeConfig) {
        val next = transform(_config.value)
        _config.value = next
        if (!next.autoDetectWatch) {
            _state.value = _state.value.copy(activeProfile = next.manualProfile)
        }
        lastBlePushRealtimeMs.set(0L)
    }

    fun activeProfile(): WatchDeviceProfile {
        val cfg = _config.value
        return if (cfg.autoDetectWatch) _state.value.activeProfile else cfg.manualProfile
    }

    fun refreshConnectedWatch(context: Context): WatchConnectionState {
        val appCtx = context.applicationContext
        val hasWearableApp = samsungWearablePackages.any { pkg -> isPackageInstalled(appCtx, pkg) }
        val detectedNames = mutableListOf<String>()

        runCatching {
            val am = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            am?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)?.forEach { dev ->
                val isBt = dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && dev.type == AudioDeviceInfo.TYPE_BLE_HEADSET)
                if (isBt) {
                    val name = dev.productName?.toString()?.trim().orEmpty()
                    if (name.isNotBlank()) detectedNames.add(name)
                }
            }
        }

        if (hasBluetoothConnectPermission(appCtx)) {
            runCatching {
                val bm = appCtx.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
                bm?.getConnectedDevices(BluetoothProfile.GATT)?.forEach { dev ->
                    dev.name?.takeIf { it.isNotBlank() }?.let { detectedNames.add(it) }
                }
                val adapter: BluetoothAdapter? = bm?.adapter
                adapter?.bondedDevices?.forEach { dev ->
                    val n = dev.name.orEmpty()
                    if (n.isNotBlank() && isLikelyWatchDeviceName(n) && isDeviceConnectedReflective(dev)) {
                        detectedNames.add(n)
                    }
                }
            }
        }

        val watchName = detectedNames.firstOrNull { isLikelyWatchDeviceName(it) }.orEmpty()
        val inferredProfile = if (watchName.isNotBlank()) classifyProfileByName(watchName) else _config.value.manualProfile

        val updated = _state.value.copy(
            isWatchConnected = watchName.isNotBlank() || hasWearableApp,
            connectedDeviceName = watchName.ifBlank {
                if (hasWearableApp) _config.value.manualProfile.displayName else ""
            },
            activeProfile = if (_config.value.autoDetectWatch) inferredProfile else _config.value.manualProfile,
            samsungWearableInstalled = hasWearableApp
        )
        _state.value = updated
        return updated
    }

    fun applyToMediaMetadata(
        base: MediaMetadata,
        payload: WatchTrackPayload
    ): Pair<MediaMetadata, FormattedWatchMetadata> {
        val cfg = _config.value
        val profile = activeProfile()
        val optimizedArt = if (cfg.enabled) {
            WatchArtworkOptimizer.optimizeForWatch(
                source = payload.artworkBitmap,
                trackKey = payload.trackId.ifBlank { "${payload.title}|${payload.artist}" },
                profile = profile,
                config = cfg
            )
        } else null

        val formatted = WatchMetadataFormatter.format(payload, profile, cfg, optimizedArt)

        val builder = base.buildUpon()
            .setTitle(formatted.title)
            .setDisplayTitle(formatted.title)
            .setArtist(formatted.artist)
            .setAlbumTitle(formatted.album)
            .setSubtitle(formatted.subtitle)
            .setTrackNumber((payload.queueIndex + 1).coerceAtLeast(1))
            .setTotalTrackCount(payload.queueSize.coerceAtLeast(1))

        if (optimizedArt != null && optimizedArt.isNotEmpty()) {
            builder.setArtworkUri(null)
            builder.setArtworkData(optimizedArt, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
        }

        return builder.build() to formatted
    }

    fun pushPlaybackSync(
        context: Context,
        payload: WatchTrackPayload,
        forceImmediate: Boolean = false
    ): FormattedWatchMetadata? {
        val cfg = _config.value
        if (!cfg.enabled) return null

        val profile = activeProfile()
        val nowElapsed = SystemClock.elapsedRealtime()
        val trackKey = "${payload.trackId}|${payload.title}|${payload.artist}"
        val trackChanged = trackKey != lastPushedTrackKey
        val playStateChanged = payload.isPlaying != lastPushedPlaying
        val lyricChanged = cfg.displayMode == WatchDisplayMode.LIVE_LYRICS_SYNC &&
            payload.activeLyricLine != lastPushedLyric

        val elapsedSinceLast = nowElapsed - lastBlePushRealtimeMs.get()
        if (!forceImmediate && !trackChanged && !playStateChanged) {
            if (!lyricChanged) return null
            if (elapsedSinceLast < profile.minBlePushIntervalMs) return null
        }

        val optimizedArt = WatchArtworkOptimizer.optimizeForWatch(
            source = payload.artworkBitmap,
            trackKey = trackKey,
            profile = profile,
            config = cfg
        )
        val formatted = WatchMetadataFormatter.format(payload, profile, cfg, optimizedArt)

        if (cfg.sendLegacyAvrcpBroadcasts) {
            dispatchAvrcpBroadcast(context.applicationContext, ACTION_AVRCP_META_CHANGED, payload, formatted)
            dispatchAvrcpBroadcast(context.applicationContext, ACTION_AVRCP_PLAYSTATE_CHANGED, payload, formatted)
        }

        lastBlePushRealtimeMs.set(nowElapsed)
        lastPushedTrackKey = trackKey
        lastPushedPlaying = payload.isPlaying
        lastPushedLyric = payload.activeLyricLine

        val cur = _state.value
        _state.value = cur.copy(
            lastSyncedTitle = formatted.title,
            lastSyncedArtist = formatted.artist,
            lastSyncedAlbum = formatted.album,
            lastSyncedArtBytes = optimizedArt?.size ?: 0,
            lastSyncTimestampMs = System.currentTimeMillis(),
            syncCount = cur.syncCount + 1L
        )
        return formatted
    }

    private fun dispatchAvrcpBroadcast(
        context: Context,
        action: String,
        payload: WatchTrackPayload,
        formatted: FormattedWatchMetadata
    ) {
        runCatching {
            val intent = Intent(action).apply {
                putExtra("id", payload.trackId.hashCode().toLong())
                putExtra("track", formatted.title)
                putExtra("artist", formatted.artist)
                putExtra("album", formatted.album)
                putExtra("duration", payload.durationMs.coerceAtLeast(0L))
                putExtra("position", payload.positionMs.coerceAtLeast(0L))
                putExtra("playing", payload.isPlaying)
                putExtra("listPosition", payload.queueIndex)
                putExtra("listSize", payload.queueSize)
                putExtra("package", context.packageName)
            }
            context.sendBroadcast(intent)
        }
    }

    private fun registerBluetoothMonitor(context: Context) {
        if (bluetoothReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(btConnectionReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                context.registerReceiver(btConnectionReceiver, filter)
            }
            bluetoothReceiverRegistered = true
        }
    }

    private fun hasBluetoothConnectPermission(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else true

    private fun isPackageInstalled(context: Context, pkg: String): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(pkg, 0)
        }
        true
    }.getOrDefault(false)

    private fun isDeviceConnectedReflective(device: BluetoothDevice): Boolean = runCatching {
        val m = device.javaClass.getMethod("isConnected")
        (m.invoke(device) as? Boolean) == true
    }.getOrDefault(false)

    private fun isLikelyWatchDeviceName(name: String): Boolean {
        val low = name.lowercase(Locale.US)
        return low.contains("fit3") || low.contains("fit 3") || low.contains("fit2") ||
            low.contains("galaxy watch") || low.contains("gear s") || low.contains("pixel watch") ||
            low.contains("watch") || low.contains("band") || low.contains("garmin") ||
            low.contains("amazfit") || low.contains("xiaomi smart") || low.contains("huawei gt") ||
            low.contains("ticwatch")
    }

    private fun classifyProfileByName(name: String): WatchDeviceProfile {
        val low = name.lowercase(Locale.US)
        return when {
            low.contains("fit3") || low.contains("fit 3") || low.contains("fit2") -> WatchDeviceProfile.SAMSUNG_GALAXY_FIT3
            low.contains("galaxy watch") || low.contains("gear") -> WatchDeviceProfile.SAMSUNG_GALAXY_WATCH
            low.contains("pixel watch") || low.contains("ticwatch") || low.contains("wear") -> WatchDeviceProfile.WEAR_OS_WATCH
            low.contains("band") || low.contains("amazfit") || low.contains("garmin") || low.contains("fit") -> WatchDeviceProfile.FITNESS_BAND_COMPACT
            else -> WatchDeviceProfile.BLE_AVRCP_GENERIC
        }
    }
}

@Composable
fun SmartwatchDisplaySettingsCard(
    previewTitle: String = "Midnight Velvet",
    previewArtist: String = "BOUNZE Studio",
    isPlaying: Boolean = true,
    onRefreshWatch: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val cfg by SmartwatchDisplayBridge.config.collectAsState()
    val state by SmartwatchDisplayBridge.state.collectAsState()
    val profile = if (cfg.autoDetectWatch) state.activeProfile else cfg.manualProfile

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(tokens.palette.surface)
            .border(2.4.dp, tokens.palette.ink, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFCCFF00))
                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Watch, contentDescription = "Smartwatch", tint = Color(0xFF111111), modifier = Modifier.size(20.dp))
                }
                Column {
                    Text(
                        text = "SMARTWATCH DISPLAY",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = tokens.palette.ink
                    )
                    Text(
                        text = "${profile.displayName} · ${profile.screenSpec}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.5.sp),
                        color = tokens.palette.inkMuted
                    )
                }
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (state.isWatchConnected) Color(0xFF7CD4FF) else tokens.palette.surface2)
                    .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                    .clickable(onClick = onRefreshWatch)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (state.isWatchConnected) Icons.Rounded.BluetoothConnected else Icons.Rounded.BluetoothSearching,
                    contentDescription = "Refresh Watch",
                    tint = Color(0xFF111111),
                    modifier = Modifier.size(14.dp)
                )
                Icon(Icons.Rounded.Refresh, contentDescription = "Scan", tint = Color(0xFF111111), modifier = Modifier.size(13.dp))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .height(146.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF1E222D))
                    .border(2.5.dp, Color(0xFF94A3B8), RoundedCornerShape(22.dp))
                    .padding(5.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(17.dp))
                        .background(
                            if (cfg.displayMode == WatchDisplayMode.MINIMAL_OLED) {
                                Brush.verticalGradient(listOf(Color(0xFF05060A), Color(0xFF05060A)))
                            } else {
                                Brush.verticalGradient(listOf(Color(0xFF2B1D4A), Color(0xFF0D0F18)))
                            }
                        )
                        .padding(horizontal = 7.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "BOUNZE",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 7.sp, fontWeight = FontWeight.Black),
                        color = Color(0xFFCCFF00)
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = WatchMetadataFormatter.cleanWatchTitle(previewTitle),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 10.sp),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (cfg.displayMode == WatchDisplayMode.LIVE_LYRICS_SYNC) "♪ Live lyric sync" else WatchMetadataFormatter.cleanWatchArtist(previewArtist),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                            color = Color(0xFFCBD5E1),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Box(
                            modifier = Modifier.size(24.dp).clip(CircleShape).background(Color(0xFFCCFF00)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = Color(0xFF111111),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "DISPLAY MODE",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                    color = tokens.palette.inkMuted
                )
                WatchDisplayMode.entries.forEach { mode ->
                    val selected = cfg.displayMode == mode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) Color(0xFFCCFF00) else tokens.palette.surface2)
                            .border(if (selected) 2.dp else 1.5.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                            .clickable { SmartwatchDisplayBridge.updateConfig { it.copy(displayMode = mode) } }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.sp),
                            color = if (selected) Color(0xFF111111) else tokens.palette.ink
                        )
                        if (selected) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                WatchDeviceProfile.SAMSUNG_GALAXY_FIT3 to "FIT3",
                WatchDeviceProfile.SAMSUNG_GALAXY_WATCH to "WATCH",
                WatchDeviceProfile.WEAR_OS_WATCH to "WEAR OS",
                WatchDeviceProfile.FITNESS_BAND_COMPACT to "BAND"
            ).forEach { (prof, shortLabel) ->
                val active = profile == prof
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (active) Color(0xFFFF9DE2) else tokens.palette.surface2)
                        .border(if (active) 2.dp else 1.4.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                        .clickable { SmartwatchDisplayBridge.updateConfig { it.copy(autoDetectWatch = false, manualProfile = prof) } }
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = shortLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                        color = if (active) Color(0xFF111111) else tokens.palette.ink
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            WatchTogglePill(
                label = "OLED SCRIM",
                active = cfg.oledControlScrim,
                onClick = { SmartwatchDisplayBridge.updateConfig { it.copy(oledControlScrim = !it.oledControlScrim) } },
                modifier = Modifier.weight(1f)
            )
            WatchTogglePill(
                label = "CLEAN TITLE",
                active = cfg.stripTitleNoise,
                onClick = { SmartwatchDisplayBridge.updateConfig { it.copy(stripTitleNoise = !it.stripTitleNoise) } },
                modifier = Modifier.weight(1f)
            )
            WatchTogglePill(
                label = "RTOS FONT",
                active = cfg.rtosFontSafeTransliteration,
                onClick = { SmartwatchDisplayBridge.updateConfig { it.copy(rtosFontSafeTransliteration = !it.rtosFontSafeTransliteration) } },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun WatchTogglePill(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (active) Color(0xFFFFD84D) else tokens.palette.surface2)
            .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.5.sp),
            color = if (active) Color(0xFF111111) else tokens.palette.inkMuted,
            maxLines = 1
        )
    }
}
EOF

echo "3. Wiring SmartwatchDisplayBridge into OrngPlaybackService.kt..."

python3 - <<'PYEOF'
path = "app/src/main/java/com/example/orng/audio/OrngPlaybackService.kt"
try:
    with open(path, "r", encoding="utf-8") as f:
        src = f.read()
except FileNotFoundError:
    print("OrngPlaybackService.kt not found, skipping auto-wire.")
    raise SystemExit(0)

if "import com.example.orng.wearable.SmartwatchDisplayBridge" not in src:
    src = src.replace(
        "import com.example.orng.widgets.WidgetSyncManager\n",
        "import com.example.orng.wearable.SmartwatchDisplayBridge\n"
        "import com.example.orng.wearable.WatchTrackPayload\n"
        "import com.example.orng.widgets.WidgetSyncManager\n",
        1
    )

if "SmartwatchDisplayBridge.initialize(" not in src and "initWifiLock()" in src:
    src = src.replace(
        "        initWifiLock()\n",
        "        initWifiLock()\n"
        "        SmartwatchDisplayBridge.initialize(applicationContext) {\n"
        "            pushArtworkToSessionAndNotification()\n"
        "        }\n",
        1
    )

if "SmartwatchDisplayBridge.pushPlaybackSync(" not in src and "WidgetSyncManager.syncFromService(" in src:
    src = src.replace(
        "        serviceScope.launch {\n"
        "            runCatching {\n"
        "                WidgetSyncManager.syncFromService(",
        "        runCatching {\n"
        "            SmartwatchDisplayBridge.pushPlaybackSync(\n"
        "                context = applicationContext,\n"
        "                payload = WatchTrackPayload(\n"
        "                    trackId = player.currentMediaItem?.mediaId.orEmpty(),\n"
        "                    title = resolvedTitle,\n"
        "                    artist = resolvedArtist,\n"
        "                    album = player.mediaMetadata.albumTitle?.toString().orEmpty(),\n"
        "                    durationMs = player.duration.coerceAtLeast(0L),\n"
        "                    positionMs = player.currentPosition.coerceAtLeast(0L),\n"
        "                    isPlaying = isPlaying,\n"
        "                    playbackSpeed = player.playbackParameters.speed,\n"
        "                    isKaraokeActive = karaokeProcessor.getConfig().strength > 0.1f,\n"
        "                    isLiveRadio = player.currentMediaItem?.mediaId?.startsWith(\"stream_\") == true\n"
        "                )\n"
        "            )\n"
        "        }\n"
        "        serviceScope.launch {\n"
        "            runCatching {\n"
        "                WidgetSyncManager.syncFromService(",
        1
    )

if "SmartwatchDisplayBridge.release(" not in src and "super.onDestroy()" in src:
    src = src.replace(
        "        super.onDestroy()",
        "        SmartwatchDisplayBridge.release(applicationContext)\n"
        "        super.onDestroy()",
        1
    )

with open(path, "w", encoding="utf-8") as f:
    f.write(src)
print("Wired SmartwatchDisplayBridge into OrngPlaybackService.kt successfully.")
PYEOF

echo "4. Staging, committing, and pushing to main..."
git add "$WEAR_FILE" "$SVC_FILE"
git commit -m "feat(wearable): add SmartwatchDisplayBridge for Samsung Galaxy Fit3 & Wear OS displays"
git push origin main

echo "Done! Rebuild the APK."
