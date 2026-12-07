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
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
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
        displayName = "Samsung Standard Media",
        screenSpec = "1.6\" AMOLED · 256×402",
        artWidthPx = 256,
        artHeightPx = 256,
        maxArtBytes = 46_000,
        maxTitleChars = 34,
        maxArtistChars = 30,
        maxAlbumChars = 28,
        minBlePushIntervalMs = 750L,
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
    val forceActive: Boolean = true,
    val autoDetectWatch: Boolean = true,
    val manualProfile: WatchDeviceProfile = WatchDeviceProfile.SAMSUNG_GALAXY_FIT3,
    val displayMode: WatchDisplayMode = WatchDisplayMode.LIVE_LYRICS_SYNC,
    val renderLyricsOnArt: Boolean = true,
    val showVisualizerBars: Boolean = true,
    val stripTitleNoise: Boolean = true,
    val oledContrastBoost: Boolean = true,
    val oledControlScrim: Boolean = true,
    val rtosFontSafeTransliteration: Boolean = true,
    val sendLegacyAvrcpBroadcasts: Boolean = true,
    val showPlaybackStatusBadge: Boolean = true
)

data class WatchLiveLyricSnapshot(
    val trackId: String = "",
    val currentLine: String = "",
    val nextLine: String = "",
    val energy: Float = 0f,
    val progressFrac: Float = 0f,
    val updatedAtMs: Long = 0L
)

object SmartwatchLiveLyricBus {
    private val _snapshot = MutableStateFlow(WatchLiveLyricSnapshot())
    val snapshot: StateFlow<WatchLiveLyricSnapshot> = _snapshot.asStateFlow()

    fun publish(
        trackId: String,
        currentLine: String,
        nextLine: String,
        energy: Float = 0f,
        progressFrac: Float = 0f
    ) {
        val prev = _snapshot.value
        val curClean = currentLine.trim()
        val nextClean = nextLine.trim()
        if (prev.trackId == trackId && prev.currentLine == curClean && prev.nextLine == nextClean) return
        _snapshot.value = WatchLiveLyricSnapshot(
            trackId = trackId,
            currentLine = curClean,
            nextLine = nextClean,
            energy = energy.coerceIn(0f, 1f),
            progressFrac = progressFrac.coerceIn(0f, 1f),
            updatedAtMs = SystemClock.elapsedRealtime()
        )
    }

    fun clear() {
        if (_snapshot.value.currentLine.isNotEmpty() || _snapshot.value.nextLine.isNotEmpty()) {
            _snapshot.value = WatchLiveLyricSnapshot(updatedAtMs = SystemClock.elapsedRealtime())
        }
    }
}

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
    val audioEnergy: Float = 0f,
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
        config: WatchBridgeConfig,
        activeLyric: String = "",
        nextLyric: String = "",
        audioEnergy: Float = 0f,
        progressFrac: Float = 0f
    ): ByteArray? {
        if (config.displayMode == WatchDisplayMode.MINIMAL_OLED) {
            return renderMinimalOledBadge(profile)
        }
        val showVisualLyricsOverlay = config.displayMode == WatchDisplayMode.LIVE_LYRICS_SYNC &&
            config.renderLyricsOnArt &&
            activeLyric.isNotBlank()
        if (!showVisualLyricsOverlay && (source == null || source.isRecycled)) return null

        val energyBucket = (audioEnergy.coerceIn(0f, 1f) * 6f).roundToInt()
        val cacheKey = buildString {
            append(trackKey)
            append('|').append(profile.id)
            append('|').append(config.oledContrastBoost)
            append('|').append(config.oledControlScrim)
            append('|').append(showVisualLyricsOverlay)
            if (showVisualLyricsOverlay) {
                append('|').append(activeLyric.hashCode())
                append('|').append(nextLyric.hashCode())
                append('|').append(energyBucket)
            }
            if (source != null) {
                append('|').append(source.width).append('x').append(source.height)
            }
        }

        synchronized(cacheLock) {
            encodedArtCache[cacheKey]?.let { return it }
        }

        val targetW = profile.artWidthPx.coerceIn(128, 512)
        val targetH = profile.artHeightPx.coerceIn(128, 512)
        val outBmp = Bitmap.createBitmap((targetW).coerceAtLeast(1), (targetH).coerceAtLeast(1), Bitmap.Config.ARGB_8888)

        try {
            val canvas = Canvas(outBmp)
            canvas.drawColor(0xFF0A0C12.toInt())

            if (source != null && !source.isRecycled) {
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
            }

            if (showVisualLyricsOverlay) {
                val darkWash = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, 0f, targetH.toFloat(),
                        intArrayOf(0xCC07090F.toInt(), 0xBA090C14.toInt(), 0xE605070B.toInt()),
                        floatArrayOf(0f, 0.5f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, targetW.toFloat(), targetH.toFloat(), darkWash)

                val padX = targetW * 0.08f
                val maxTextW = targetW - padX * 2f

                // Top accent pill bar
                val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFCCFF00.toInt() }
                canvas.drawRoundRect(
                    RectF(padX, targetH * 0.08f, padX + targetW * 0.24f, targetH * 0.11f),
                    6f, 6f, accentPaint
                )

                val mainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFFFFFFFF.toInt()
                    textSize = (targetW * 0.092f).coerceIn(18f, 34f)
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                val wrapped = wrapCanvasText(activeLyric, mainPaint, maxTextW, maxLines = 3)
                val lineHeight = mainPaint.textSize * 1.24f
                var y = targetH * 0.34f
                wrapped.forEach { ln ->
                    canvas.drawText(ln, padX, y, mainPaint)
                    y += lineHeight
                }

                if (nextLyric.isNotBlank()) {
                    val nextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = 0xB8CBD5E1.toInt()
                        textSize = (targetW * 0.062f).coerceIn(12f, 22f)
                        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                    }
                    val nextWrapped = wrapCanvasText(nextLyric, nextPaint, maxTextW, maxLines = 1)
                    nextWrapped.firstOrNull()?.let { ln ->
                        canvas.drawText(ln, padX, (y + targetH * 0.03f).coerceAtMost(targetH * 0.78f), nextPaint)
                    }
                }

                // Live visual EQ bars + progress bar along bottom edge
                if (config.showVisualizerBars) {
                    val bars = 10
                    val barGap = targetW * 0.02f
                    val barW = (maxTextW - barGap * (bars - 1)) / bars
                    val baseY = targetH * 0.90f
                    val maxBarH = targetH * 0.11f
                    val seed = activeLyric.hashCode()
                    val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
                    for (b in 0 until bars) {
                        val phase = ((seed ushr (b * 2)) and 0x07) / 7f
                        val level = (0.28f + audioEnergy.coerceIn(0.15f, 1f) * (0.45f + phase * 0.55f)).coerceIn(0.2f, 1f)
                        val bh = maxBarH * level
                        val bx = padX + b * (barW + barGap)
                        barPaint.color = if (b % 2 == 0) 0xFFCCFF00.toInt() else 0xFF7CD4FF.toInt()
                        canvas.drawRoundRect(RectF(bx, baseY - bh, bx + barW, baseY), 3f, 3f, barPaint)
                    }
                }

                val trackBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x44FFFFFF }
                val progY = targetH * 0.945f
                canvas.drawRoundRect(RectF(padX, progY, targetW - padX, progY + 4f), 2f, 2f, trackBg)
                if (progressFrac > 0f) {
                    canvas.drawRoundRect(
                        RectF(padX, progY, padX + maxTextW * progressFrac.coerceIn(0.02f, 1f), progY + 4f),
                        2f, 2f, accentPaint
                    )
                }
            } else if (config.oledControlScrim && profile.applyOledControlScrim) {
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

    private fun wrapCanvasText(text: String, paint: Paint, maxWidth: Float, maxLines: Int): List<String> {
        val words = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return emptyList()
        val lines = mutableListOf<String>()
        var current = ""
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = candidate
            } else {
                if (current.isNotEmpty()) {
                    lines.add(current)
                    if (lines.size >= maxLines) break
                }
                current = word
            }
        }
        if (current.isNotEmpty() && lines.size < maxLines) {
            lines.add(current)
        }
        if (lines.isNotEmpty()) {
            val lastIdx = lines.lastIndex
            var last = lines[lastIdx]
            while (last.length > 3 && paint.measureText(last) > maxWidth) {
                last = last.dropLast(2).trimEnd() + "…"
            }
            lines[lastIdx] = last
        }
        return lines
    }

    private fun renderMinimalOledBadge(profile: WatchDeviceProfile): ByteArray {
        val w = profile.artWidthPx.coerceIn(128, 384)
        val h = profile.artHeightPx.coerceIn(128, 384)
        val bmp = Bitmap.createBitmap((w).coerceAtLeast(1), (h).coerceAtLeast(1), Bitmap.Config.ARGB_8888)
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
                val nextLyric = sanitizeForWatchFont(payload.nextLyricLine.trim(), profile, config)
                val visualMeter = if (config.showVisualizerBars && payload.isPlaying) {
                    buildWatchVisualBars(payload.audioEnergy, activeLyric.hashCode())
                } else ""
                if (activeLyric.isNotBlank()) {
                    // Put live lyric directly in TITLE (Line 1 big text on Samsung Standard Media Media Controller)
                    finalTitle = ellipsizeSmart("♪ $activeLyric", profile.maxTitleChars + 14)
                    val secondLine = when {
                        nextLyric.isNotBlank() && visualMeter.isNotBlank() -> "$visualMeter $nextLyric"
                        nextLyric.isNotBlank() -> "› $nextLyric"
                        visualMeter.isNotBlank() -> "$visualMeter $safeTitle"
                        else -> "$safeTitle · $safeArtist"
                    }
                    finalArtist = ellipsizeSmart(secondLine, profile.maxArtistChars + 12)
                    finalAlbum = ellipsizeSmart("$safeTitle · $safeArtist", profile.maxAlbumChars + 8)
                } else {
                    finalTitle = ellipsizeSmart(
                        if (statusPrefix.isNotBlank()) "$statusPrefix $safeTitle" else safeTitle,
                        profile.maxTitleChars
                    )
                    finalArtist = ellipsizeSmart(
                        if (visualMeter.isNotBlank()) "$visualMeter $safeArtist" else safeArtist,
                        profile.maxArtistChars + 6
                    )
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

    private fun buildWatchVisualBars(energy: Float, seed: Int): String {
        val glyphs = charArrayOf('▁', '▂', '▃', '▄', '▅', '▆', '▇', '█')
        val e = energy.coerceIn(0.18f, 1f)
        return buildString(5) {
            for (i in 0 until 5) {
                val jitter = ((seed ushr (i * 3)) and 0x03) / 3f
                val level = ((e * 0.72f + jitter * 0.28f) * (glyphs.size - 1)).roundToInt()
                    .coerceIn(0, glyphs.lastIndex)
                append(glyphs[level])
            }
        }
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
                    cp == 0x266A || cp == 0x266B || cp in 0x2581..0x2588 || cp == 0x203A -> sb.appendCodePoint(cp)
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

    private const val PREF_NAME = "bounze_watch_bridge_prefs"
    private const val ACTION_AVRCP_META_CHANGED = "com.android.music.metachanged"
    private const val ACTION_AVRCP_PLAYSTATE_CHANGED = "com.android.music.playstatechanged"

    @Volatile
    private var appContextRef: Context? = null

    private val samsungWearablePackages = listOf(
        "com.samsung.android.app.watchmanager",
        "com.samsung.android.geargplugin",
        "com.samsung.android.waterplugin",
        "com.samsung.android.heartplugin",
        "com.samsung.android.modenaplugin",
        "com.samsung.wearable.fit3plugin"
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
        val appCtx = context.applicationContext
        appContextRef = appCtx
        loadConfigFromPrefs(appCtx)
        onWatchReconnectCallback = onWatchReconnected
        refreshConnectedWatch(appCtx)
        registerBluetoothMonitor(appCtx)
    }

    private fun loadConfigFromPrefs(context: Context) {
        runCatching {
            val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            if (!sp.contains("enabled")) return
            val restored = WatchBridgeConfig(
                enabled = sp.getBoolean("enabled", true),
                forceActive = sp.getBoolean("forceActive", true),
                autoDetectWatch = sp.getBoolean("autoDetectWatch", true),
                manualProfile = WatchDeviceProfile.byId(sp.getString("manualProfile", WatchDeviceProfile.SAMSUNG_GALAXY_FIT3.id).orEmpty()),
                displayMode = WatchDisplayMode.byId(sp.getString("displayMode", WatchDisplayMode.LIVE_LYRICS_SYNC.id).orEmpty()),
                renderLyricsOnArt = sp.getBoolean("renderLyricsOnArt", true),
                showVisualizerBars = sp.getBoolean("showVisualizerBars", true),
                stripTitleNoise = sp.getBoolean("stripTitleNoise", true),
                oledContrastBoost = sp.getBoolean("oledContrastBoost", true),
                oledControlScrim = sp.getBoolean("oledControlScrim", true),
                rtosFontSafeTransliteration = sp.getBoolean("rtosFontSafeTransliteration", true),
                sendLegacyAvrcpBroadcasts = sp.getBoolean("sendLegacyAvrcpBroadcasts", true),
                showPlaybackStatusBadge = sp.getBoolean("showPlaybackStatusBadge", true)
            )
            _config.value = restored
        }
    }

    private fun saveConfigToPrefs(cfg: WatchBridgeConfig) {
        val ctx = appContextRef ?: return
        runCatching {
            ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
                .putBoolean("enabled", cfg.enabled)
                .putBoolean("forceActive", cfg.forceActive)
                .putBoolean("autoDetectWatch", cfg.autoDetectWatch)
                .putString("manualProfile", cfg.manualProfile.id)
                .putString("displayMode", cfg.displayMode.id)
                .putBoolean("renderLyricsOnArt", cfg.renderLyricsOnArt)
                .putBoolean("showVisualizerBars", cfg.showVisualizerBars)
                .putBoolean("stripTitleNoise", cfg.stripTitleNoise)
                .putBoolean("oledContrastBoost", cfg.oledContrastBoost)
                .putBoolean("oledControlScrim", cfg.oledControlScrim)
                .putBoolean("rtosFontSafeTransliteration", cfg.rtosFontSafeTransliteration)
                .putBoolean("sendLegacyAvrcpBroadcasts", cfg.sendLegacyAvrcpBroadcasts)
                .putBoolean("showPlaybackStatusBadge", cfg.showPlaybackStatusBadge)
                .apply()
        }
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
        saveConfigToPrefs(next)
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

    fun shouldApplyLiveBridge(): Boolean {
        val cfg = _config.value
        if (!cfg.enabled) return false
        return cfg.forceActive || _state.value.isWatchConnected || !cfg.autoDetectWatch
    }

    fun applyToMediaMetadata(
        base: MediaMetadata,
        payload: WatchTrackPayload
    ): Pair<MediaMetadata, FormattedWatchMetadata> {
        val cfg = _config.value
        val profile = activeProfile()
        val progressFrac = if (payload.durationMs > 0L) {
            (payload.positionMs.toFloat() / payload.durationMs.toFloat()).coerceIn(0f, 1f)
        } else 0f
        val optimizedArt = if (cfg.enabled) {
            WatchArtworkOptimizer.optimizeForWatch(
                source = payload.artworkBitmap,
                trackKey = payload.trackId.ifBlank { "${payload.title}|${payload.artist}" },
                profile = profile,
                config = cfg,
                activeLyric = payload.activeLyricLine,
                nextLyric = payload.nextLyricLine,
                audioEnergy = payload.audioEnergy,
                progressFrac = progressFrac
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

        val progressFrac = if (payload.durationMs > 0L) {
            (payload.positionMs.toFloat() / payload.durationMs.toFloat()).coerceIn(0f, 1f)
        } else 0f
        val optimizedArt = WatchArtworkOptimizer.optimizeForWatch(
            source = payload.artworkBitmap,
            trackKey = trackKey,
            profile = profile,
            config = cfg,
            activeLyric = payload.activeLyricLine,
            nextLyric = payload.nextLyricLine,
            audioEnergy = payload.audioEnergy,
            progressFrac = progressFrac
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
                androidx.core.content.ContextCompat.registerReceiver(context, btConnectionReceiver, filter, androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED)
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
    val ctx = LocalContext.current
    val cfg by SmartwatchDisplayBridge.config.collectAsState()
    val state by SmartwatchDisplayBridge.state.collectAsState()
    val liveLyric by SmartwatchLiveLyricBus.snapshot.collectAsState()
    val profile = if (cfg.autoDetectWatch) state.activeProfile else cfg.manualProfile
    val btPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        SmartwatchDisplayBridge.refreshConnectedWatch(ctx)
        onRefreshWatch()
    }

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

            val scanBg = if (state.isWatchConnected) Color(0xFF7CD4FF) else tokens.palette.surface2
            val scanTint = if (state.isWatchConnected) Color(0xFF111111) else tokens.palette.ink
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(scanBg)
                    .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(9.dp))
                    .clickable {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                            ContextCompat.checkSelfPermission(ctx, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
                        ) {
                            btPermLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                        } else {
                            SmartwatchDisplayBridge.refreshConnectedWatch(ctx)
                            onRefreshWatch()
                        }
                    }
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (state.isWatchConnected) Icons.Rounded.BluetoothConnected else Icons.Rounded.BluetoothSearching,
                    contentDescription = "Refresh Watch",
                    tint = scanTint,
                    modifier = Modifier.size(14.dp)
                )
                Icon(Icons.Rounded.Refresh, contentDescription = "Scan", tint = scanTint, modifier = Modifier.size(13.dp))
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
                        val previewLine1 = if (cfg.displayMode == WatchDisplayMode.LIVE_LYRICS_SYNC && liveLyric.currentLine.isNotBlank()) {
                            "♪ ${liveLyric.currentLine}"
                        } else {
                            WatchMetadataFormatter.cleanWatchTitle(previewTitle)
                        }
                        val previewLine2 = if (cfg.displayMode == WatchDisplayMode.LIVE_LYRICS_SYNC) {
                            liveLyric.nextLine.ifBlank { "▂▄▆█▆ ${WatchMetadataFormatter.cleanWatchTitle(previewTitle)}" }
                        } else {
                            WatchMetadataFormatter.cleanWatchArtist(previewArtist)
                        }
                        Text(
                            text = previewLine1,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = previewLine2,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                            color = if (cfg.displayMode == WatchDisplayMode.LIVE_LYRICS_SYNC) Color(0xFFCCFF00) else Color(0xFFCBD5E1),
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
                            .border(if (selected) 2.dp else 1.5.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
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
                        .border(if (active) 2.dp else 1.4.dp, tokens.palette.borderColor, RoundedCornerShape(9.dp))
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
                label = "FORCE FIT3",
                active = cfg.forceActive,
                onClick = { SmartwatchDisplayBridge.updateConfig { it.copy(forceActive = !it.forceActive) } },
                modifier = Modifier.weight(1f)
            )
            WatchTogglePill(
                label = "LYRIC VISUAL",
                active = cfg.renderLyricsOnArt,
                onClick = { SmartwatchDisplayBridge.updateConfig { it.copy(renderLyricsOnArt = !it.renderLyricsOnArt) } },
                modifier = Modifier.weight(1f)
            )
            WatchTogglePill(
                label = "EQ BARS",
                active = cfg.showVisualizerBars,
                onClick = { SmartwatchDisplayBridge.updateConfig { it.copy(showVisualizerBars = !it.showVisualizerBars) } },
                modifier = Modifier.weight(1f)
            )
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
            .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(9.dp))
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
