package com.example.orng.widgets

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas as AndroidCanvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.DpSize
import androidx.core.content.res.ResourcesCompat
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.glance.currentState
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.example.MainActivity
import com.example.R
import com.example.ui.theme.OrngThemes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object WidgetKeys {
    val TRACK_TITLE = stringPreferencesKey("w_track_title")
    val TRACK_ARTIST = stringPreferencesKey("w_track_artist")
    val TRACK_ART_PATH = stringPreferencesKey("w_track_art_path")
    val IS_PLAYING = booleanPreferencesKey("w_is_playing")
    val PROGRESS_FRAC = floatPreferencesKey("w_progress_frac")
    val TECH_BADGE = stringPreferencesKey("w_tech_badge")
    val LYRIC_CURRENT = stringPreferencesKey("w_lyric_current")
    val LYRIC_NEXT = stringPreferencesKey("w_lyric_next")
    val BUDDY_NAME = stringPreferencesKey("w_buddy_name")
    val COINS = intPreferencesKey("w_coins")
    val TIMER_TEXT = stringPreferencesKey("w_timer_text")
    val TIMER_RUNNING = booleanPreferencesKey("w_timer_running")
    val SHELF_ALBUMS = stringPreferencesKey("w_shelf_albums")
    val THEME_BG = intPreferencesKey("w_theme_bg")
    val THEME_SURFACE = intPreferencesKey("w_theme_surface")
    val THEME_INK = intPreferencesKey("w_theme_ink")
    val THEME_ACCENT = intPreferencesKey("w_theme_accent")
    val THEME_ACCENT2 = intPreferencesKey("w_theme_accent2")
    val THEME_ON_ACCENT = intPreferencesKey("w_theme_on_accent")
    val THEME_BORDER = intPreferencesKey("w_theme_border")
    val THEME_HIGHLIGHT = intPreferencesKey("w_theme_highlight")
    val OPACITY = floatPreferencesKey("w_opacity")
    val CORNER_DP = floatPreferencesKey("w_corner_dp")
    val SHOW_BADGE = booleanPreferencesKey("w_show_badge")
    val REVISION = intPreferencesKey("w_revision")
}

data class BounzeWidgetRenderState(
    val title: String = "Midnight Velvet",
    val artist: String = "BOUNZE Studio",
    val artPath: String? = null,
    val isPlaying: Boolean = false,
    val progressFrac: Float = 0.42f,
    val techBadge: String = "FLAC · 24-bit · 48 kHz",
    val lyricCurrent: String = "Synced lyric lines highlight live right on your home screen.",
    val lyricNext: String = "",
    val timerText: String = "25:00",
    val timerRunning: Boolean = false,
    val shelfAlbums: List<String> = listOf("Vinyl", "Lo-Fi", "Synth", "Tape"),
    val themeBg: Color = OrngThemes.AcidLimeBrutal.bg,
    val themeSurface: Color = OrngThemes.AcidLimeBrutal.surface,
    val themeInk: Color = OrngThemes.AcidLimeBrutal.ink,
    val themeAccent: Color = OrngThemes.AcidLimeBrutal.accent,
    val themeAccent2: Color = OrngThemes.AcidLimeBrutal.accent2,
    val themeOnAccent: Color = OrngThemes.AcidLimeBrutal.onAccent,
    val themeBorder: Color = OrngThemes.AcidLimeBrutal.borderColor,
    val themeCardHighlight: Color = OrngThemes.AcidLimeBrutal.cardHighlight,
    val opacity: Float = 1f,
    val cornerRadiusDp: Float = 20f,
    val showTechBadge: Boolean = true,
    val revision: Int = 0
)

object WidgetSyncManager {
    private const val PREF_NAME = "orng_widget_bridge"

    fun getSavedOpacity(context: Context): Float =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getFloat("opacity", 1f).coerceIn(0.60f, 1f)

    fun getSavedCornerDp(context: Context): Float =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getFloat("cornerDp", 20f).coerceIn(8f, 28f)

    fun getSavedShowBadge(context: Context): Boolean =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getBoolean("showBadge", true)

    fun saveStylePreferences(
        context: Context,
        opacity: Float,
        cornerRadiusDp: Float,
        showTechBadge: Boolean
    ) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putFloat("opacity", opacity.coerceIn(0.60f, 1f))
            .putFloat("cornerDp", cornerRadiusDp.coerceIn(8f, 28f))
            .putBoolean("showBadge", showTechBadge)
            .apply()
    }

    suspend fun updateStyleAndRefreshAll(
        context: Context,
        opacity: Float,
        cornerRadiusDp: Float,
        showTechBadge: Boolean
    ) {
        saveStylePreferences(context, opacity, cornerRadiusDp, showTechBadge)
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        pushAllUpdates(
            context = context,
            title = sp.getString("title", "Midnight Velvet") ?: "Midnight Velvet",
            artist = sp.getString("artist", "BOUNZE Studio") ?: "BOUNZE Studio",
            isPlaying = sp.getBoolean("playing", false),
            techBadge = sp.getString("badge", "FLAC · 24-bit · 48 kHz") ?: "FLAC · 24-bit · 48 kHz",
            lyricCurrent = sp.getString("lyric1", "Synced lyric lines highlight live right on your home screen.")
                ?: "Synced lyric lines highlight live right on your home screen.",
            lyricNext = sp.getString("lyric2", "") ?: "",
            buddyName = "",
            coins = 0,
            timerText = sp.getString("timer", "25:00") ?: "25:00",
            timerRunning = sp.getBoolean("timer_running", false),
            shelfAlbums = (sp.getString("albums", "") ?: "").split("||").filter { it.isNotBlank() },
            themeId = sp.getString("themeId", "acid_lime_brutal") ?: "acid_lime_brutal",
            artUri = sp.getString("artPath", null),
            progressFrac = sp.getFloat("progress", 0.35f)
        )
    }

    fun saveBridgeState(
        context: Context,
        title: String,
        artist: String,
        isPlaying: Boolean,
        techBadge: String,
        lyricCurrent: String,
        lyricNext: String,
        buddyName: String,
        coins: Int,
        timerText: String,
        timerRunning: Boolean,
        shelfAlbums: List<String>,
        themeId: String,
        artPath: String = "",
        progressFrac: Float = 0f
    ) {
        val palette = OrngThemes.byId(themeId)
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putString("title", title)
            .putString("artist", artist)
            .putString("artPath", artPath)
            .putBoolean("playing", isPlaying)
            .putFloat("progress", progressFrac.coerceIn(0f, 1f))
            .putString("badge", techBadge)
            .putString("lyric1", lyricCurrent)
            .putString("lyric2", lyricNext)
            .putString("timer", timerText)
            .putBoolean("timer_running", timerRunning)
            .putString("albums", shelfAlbums.take(4).joinToString("||"))
            .putString("themeId", themeId)
            .putInt("bg", palette.bg.toArgb())
            .putInt("surface", palette.surface.toArgb())
            .putInt("ink", palette.ink.toArgb())
            .putInt("accent", palette.accent.toArgb())
            .putInt("accent2", palette.accent2.toArgb())
            .putInt("onAccent", palette.onAccent.toArgb())
            .putInt("border", palette.borderColor.toArgb())
            .putInt("highlight", palette.cardHighlight.toArgb())
            .apply()
    }

    private fun decodeSampledBytes(bytes: ByteArray, reqSize: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        var inSampleSize = 1
        val maxDim = max(opts.outWidth, opts.outHeight)
        while (maxDim / (inSampleSize * 2) >= reqSize) {
            inSampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
    }

    /**
     * Center-crops any image (including 16:9 YouTube covers) into a crisp 1:1 square
     * so widget album covers never stretch or squish.
     */
    private fun centerCropSquare(src: Bitmap, size: Int): Bitmap {
        val w = src.width.coerceAtLeast(1)
        val h = src.height.coerceAtLeast(1)
        val side = min(w, h)
        val left = (w - side) / 2
        val top = (h - side) / 2
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(src, Rect(left, top, left + side, top + side), Rect(0, 0, size, size), paint)
        return out
    }

    private fun prepareWidgetCoverFile(
        context: Context,
        title: String,
        artist: String,
        artUri: String?
    ): String = runCatching {
        val outFile = File(context.cacheDir, "widget_cover_active.png")
        val size = 340
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bmp)
        var decoded: Bitmap? = null

        if (!artUri.isNullOrBlank()) {
            val rawBytes: ByteArray? = when {
                artUri.startsWith("http://") || artUri.startsWith("https://") -> {
                    runCatching {
                        val conn = (URL(artUri).openConnection() as? HttpURLConnection)
                        conn?.connectTimeout = 4500
                        conn?.readTimeout = 4500
                        conn?.setRequestProperty("User-Agent", "BounzeAudioStudio/2.8")
                        conn?.inputStream?.use { inp ->
                            val baos = ByteArrayOutputStream()
                            inp.copyTo(baos)
                            baos.toByteArray()
                        }
                    }.getOrNull()
                }
                else -> {
                    val uri = Uri.parse(artUri)
                    when {
                        uri.scheme == "file" && uri.path != null -> runCatching { File(uri.path!!).readBytes() }.getOrNull()
                        File(artUri).exists() -> runCatching { File(artUri).readBytes() }.getOrNull()
                        else -> runCatching {
                            context.contentResolver.openInputStream(uri)?.use { inp ->
                                val baos = ByteArrayOutputStream()
                                inp.copyTo(baos)
                                baos.toByteArray()
                            }
                        }.getOrNull()
                    }
                }
            }
            if (rawBytes != null && rawBytes.isNotEmpty()) {
                decoded = decodeSampledBytes(rawBytes, size)
            }
        }

        if (decoded != null) {
            val squared = centerCropSquare(decoded, size)
            canvas.drawBitmap(squared, 0f, 0f, null)
            if (squared !== decoded) squared.recycle()
            decoded.recycle()
        } else {
            BounzeWidgetArtRenderer.drawGenerativeSleeve(canvas, size, title, artist)
        }
        FileOutputStream(outFile).use { fos ->
            bmp.compress(Bitmap.CompressFormat.PNG, 94, fos)
        }
        bmp.recycle()
        outFile.absolutePath
    }.getOrDefault("")

    suspend fun pushAllUpdates(
        context: Context,
        title: String,
        artist: String,
        isPlaying: Boolean,
        techBadge: String,
        lyricCurrent: String,
        lyricNext: String,
        buddyName: String,
        coins: Int,
        timerText: String,
        timerRunning: Boolean,
        shelfAlbums: List<String>,
        themeId: String,
        artUri: String? = null,
        progressFrac: Float = 0f
    ) {
        val artPath = withContext(Dispatchers.IO) {
            val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            val prevTitle = sp.getString("title", "") ?: ""
            val existing = sp.getString("artPath", "") ?: ""
            when {
                !artUri.isNullOrBlank() -> prepareWidgetCoverFile(context, title, artist, artUri)
                existing.isNotBlank() && File(existing).exists() && prevTitle == title -> existing
                else -> prepareWidgetCoverFile(context, title, artist, null)
            }
        }
        saveBridgeState(
            context, title, artist, isPlaying, techBadge,
            lyricCurrent, lyricNext, buddyName, coins,
            timerText, timerRunning, shelfAlbums, themeId, artPath, progressFrac
        )
        val palette = OrngThemes.byId(themeId)
        val bgArgb = palette.bg.toArgb()
        val surfArgb = palette.surface.toArgb()
        val inkArgb = palette.ink.toArgb()
        val accArgb = palette.accent.toArgb()
        val acc2Argb = palette.accent2.toArgb()
        val onAccArgb = palette.onAccent.toArgb()
        val borderArgb = palette.borderColor.toArgb()
        val highlightArgb = palette.cardHighlight.toArgb()
        val savedOpacity = getSavedOpacity(context)
        val savedCorner = getSavedCornerDp(context)
        val savedShowBadge = getSavedShowBadge(context)

        val manager = GlanceAppWidgetManager(context)
        val widgets: List<Pair<Class<out GlanceAppWidget>, GlanceAppWidget>> = listOf(
            NowPlayingGlanceWidget::class.java to NowPlayingGlanceWidget(),
            StudioDeckProGlanceWidget::class.java to StudioDeckProGlanceWidget(),
            IpodClassicGlanceWidget::class.java to IpodClassicGlanceWidget(),
            IpodMediumGlanceWidget::class.java to IpodMediumGlanceWidget(),
            VinylRecordGlanceWidget::class.java to VinylRecordGlanceWidget(),
            CompactVinylGlanceWidget::class.java to CompactVinylGlanceWidget(),
            CassetteTapeGlanceWidget::class.java to CassetteTapeGlanceWidget(),
            SpectrumBarsGlanceWidget::class.java to SpectrumBarsGlanceWidget(),
            Y2kWindowGlanceWidget::class.java to Y2kWindowGlanceWidget(),
            TechTelemetryGlanceWidget::class.java to TechTelemetryGlanceWidget(),
            CandyBentoGlanceWidget::class.java to CandyBentoGlanceWidget(),
            LyricsGlanceWidget::class.java to LyricsGlanceWidget(),
            LyricPosterGlanceWidget::class.java to LyricPosterGlanceWidget(),
            CompanionTimerGlanceWidget::class.java to CompanionTimerGlanceWidget(),
            MiniBookshelfGlanceWidget::class.java to MiniBookshelfGlanceWidget()
        )
        for ((clazz, widget) in widgets) {
            runCatching {
                val ids = manager.getGlanceIds(clazz)
                for (id in ids) {
                    updateAppWidgetState(context, PreferencesGlanceStateDefinition, id) { prefs ->
                        val mutable = prefs.toMutablePreferences()
                        mutable[WidgetKeys.TRACK_TITLE] = title
                        mutable[WidgetKeys.TRACK_ARTIST] = artist
                        mutable[WidgetKeys.TRACK_ART_PATH] = artPath
                        mutable[WidgetKeys.IS_PLAYING] = isPlaying
                        mutable[WidgetKeys.PROGRESS_FRAC] = progressFrac.coerceIn(0f, 1f)
                        mutable[WidgetKeys.TECH_BADGE] = techBadge
                        mutable[WidgetKeys.LYRIC_CURRENT] = lyricCurrent
                        mutable[WidgetKeys.LYRIC_NEXT] = lyricNext
                        mutable[WidgetKeys.TIMER_TEXT] = timerText
                        mutable[WidgetKeys.TIMER_RUNNING] = timerRunning
                        mutable[WidgetKeys.SHELF_ALBUMS] = shelfAlbums.take(4).joinToString("||")
                        mutable[WidgetKeys.THEME_BG] = bgArgb
                        mutable[WidgetKeys.THEME_SURFACE] = surfArgb
                        mutable[WidgetKeys.THEME_INK] = inkArgb
                        mutable[WidgetKeys.THEME_ACCENT] = accArgb
                        mutable[WidgetKeys.THEME_ACCENT2] = acc2Argb
                        mutable[WidgetKeys.THEME_ON_ACCENT] = onAccArgb
                        mutable[WidgetKeys.THEME_BORDER] = borderArgb
                        mutable[WidgetKeys.THEME_HIGHLIGHT] = highlightArgb
                        mutable[WidgetKeys.OPACITY] = savedOpacity
                        mutable[WidgetKeys.CORNER_DP] = savedCorner
                        mutable[WidgetKeys.SHOW_BADGE] = savedShowBadge
                        mutable[WidgetKeys.REVISION] = (prefs[WidgetKeys.REVISION] ?: 0) + 1
                        mutable
                    }
                    widget.update(context, id)
                }
            }
        }
    }

    suspend fun syncFromService(context: Context, title: String, artist: String, isPlaying: Boolean) {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        pushAllUpdates(
            context = context,
            title = title,
            artist = artist,
            isPlaying = isPlaying,
            techBadge = sp.getString("badge", "FLAC · 24-bit · 48 kHz") ?: "FLAC · 24-bit · 48 kHz",
            lyricCurrent = sp.getString("lyric1", "Synced lyric lines highlight live right on your home screen.")
                ?: "Synced lyric lines highlight live right on your home screen.",
            lyricNext = sp.getString("lyric2", "") ?: "",
            buddyName = "",
            coins = 0,
            timerText = sp.getString("timer", "25:00") ?: "25:00",
            timerRunning = sp.getBoolean("timer_running", false),
            shelfAlbums = (sp.getString("albums", "") ?: "").split("||").filter { it.isNotBlank() },
            themeId = sp.getString("themeId", "acid_lime_brutal") ?: "acid_lime_brutal",
            artUri = sp.getString("artPath", null),
            progressFrac = sp.getFloat("progress", 0.35f)
        )
    }
}

object WidgetCommandBus {
    const val ACTION_ORNG_WIDGET_CMD = "com.example.orng.WIDGET_COMMAND"
    const val EXTRA_CMD = "cmd"
    const val EXTRA_ARG = "arg"
}

class WidgetControlActionCallback : ActionCallback {
    companion object {
        val KEY_CMD = ActionParameters.Key<String>("cmd")
        val KEY_ARG = ActionParameters.Key<String>("arg")
    }

    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val cmd = parameters[KEY_CMD] ?: "TOGGLE_PLAY"
        val arg = parameters[KEY_ARG] ?: ""
        val intent = Intent(WidgetCommandBus.ACTION_ORNG_WIDGET_CMD).apply {
            setPackage(context.packageName)
            putExtra(WidgetCommandBus.EXTRA_CMD, cmd)
            putExtra(WidgetCommandBus.EXTRA_ARG, arg)
        }
        context.sendBroadcast(intent)

        val playbackWidgets = listOf(
            NowPlayingGlanceWidget(),
            StudioDeckProGlanceWidget(),
            IpodClassicGlanceWidget(),
            IpodMediumGlanceWidget(),
            VinylRecordGlanceWidget(),
            CompactVinylGlanceWidget(),
            CassetteTapeGlanceWidget(),
            SpectrumBarsGlanceWidget(),
            Y2kWindowGlanceWidget(),
            TechTelemetryGlanceWidget(),
            CandyBentoGlanceWidget(),
            LyricsGlanceWidget(),
            LyricPosterGlanceWidget()
        )

        when (cmd) {
            "TOGGLE_PLAY" -> {
                updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                    val mutable = prefs.toMutablePreferences()
                    mutable[WidgetKeys.IS_PLAYING] = !(prefs[WidgetKeys.IS_PLAYING] ?: false)
                    mutable[WidgetKeys.REVISION] = (prefs[WidgetKeys.REVISION] ?: 0) + 1
                    mutable
                }
                playbackWidgets.forEach { w -> runCatching { w.updateAll(context) } }
            }
            "PREV", "NEXT" -> {
                updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                    val mutable = prefs.toMutablePreferences()
                    mutable[WidgetKeys.REVISION] = (prefs[WidgetKeys.REVISION] ?: 0) + 1
                    mutable
                }
                playbackWidgets.forEach { w -> runCatching { w.updateAll(context) } }
            }
            "TOGGLE_TIMER" -> {
                updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                    val mutable = prefs.toMutablePreferences()
                    mutable[WidgetKeys.TIMER_RUNNING] = !(prefs[WidgetKeys.TIMER_RUNNING] ?: false)
                    mutable[WidgetKeys.REVISION] = (prefs[WidgetKeys.REVISION] ?: 0) + 1
                    mutable
                }
                runCatching { CompanionTimerGlanceWidget().updateAll(context) }
            }
        }
    }
}

private fun readWidgetRenderState(prefs: Preferences): BounzeWidgetRenderState {
    val def = OrngThemes.AcidLimeBrutal
    val rawShelf = prefs[WidgetKeys.SHELF_ALBUMS].orEmpty()
    val shelfList = rawShelf.split("||").filter { it.isNotBlank() }.take(4)
        .ifEmpty { listOf("Vinyl", "Lo-Fi", "Synth", "Tape") }
    return BounzeWidgetRenderState(
        title = prefs[WidgetKeys.TRACK_TITLE]?.takeIf { it.isNotBlank() } ?: "Midnight Velvet",
        artist = prefs[WidgetKeys.TRACK_ARTIST]?.takeIf { it.isNotBlank() } ?: "BOUNZE Studio",
        artPath = prefs[WidgetKeys.TRACK_ART_PATH],
        isPlaying = prefs[WidgetKeys.IS_PLAYING] ?: false,
        progressFrac = (prefs[WidgetKeys.PROGRESS_FRAC] ?: 0.42f).coerceIn(0f, 1f),
        techBadge = prefs[WidgetKeys.TECH_BADGE]?.takeIf { it.isNotBlank() } ?: "FLAC · 24-bit · 48 kHz",
        lyricCurrent = prefs[WidgetKeys.LYRIC_CURRENT]?.takeIf { it.isNotBlank() }
            ?: "Synced lyric lines highlight live right on your home screen.",
        lyricNext = prefs[WidgetKeys.LYRIC_NEXT].orEmpty(),
        timerText = prefs[WidgetKeys.TIMER_TEXT]?.takeIf { it.isNotBlank() } ?: "25:00",
        timerRunning = prefs[WidgetKeys.TIMER_RUNNING] ?: false,
        shelfAlbums = shelfList,
        themeBg = prefs[WidgetKeys.THEME_BG]?.let { Color(it) } ?: def.bg,
        themeSurface = prefs[WidgetKeys.THEME_SURFACE]?.let { Color(it) } ?: def.surface,
        themeInk = prefs[WidgetKeys.THEME_INK]?.let { Color(it) } ?: def.ink,
        themeAccent = prefs[WidgetKeys.THEME_ACCENT]?.let { Color(it) } ?: def.accent,
        themeAccent2 = prefs[WidgetKeys.THEME_ACCENT2]?.let { Color(it) } ?: def.accent2,
        themeOnAccent = prefs[WidgetKeys.THEME_ON_ACCENT]?.let { Color(it) } ?: def.onAccent,
        themeBorder = prefs[WidgetKeys.THEME_BORDER]?.let { Color(it) } ?: def.borderColor,
        themeCardHighlight = prefs[WidgetKeys.THEME_HIGHLIGHT]?.let { Color(it) } ?: def.cardHighlight,
        opacity = (prefs[WidgetKeys.OPACITY] ?: 1f).coerceIn(0.60f, 1f),
        cornerRadiusDp = (prefs[WidgetKeys.CORNER_DP] ?: 20f).coerceIn(8f, 28f),
        showTechBadge = prefs[WidgetKeys.SHOW_BADGE] ?: true,
        revision = prefs[WidgetKeys.REVISION] ?: 0
    )
}

// =========================================================================
// UNIFIED 1-TO-1 HIGH-DPI WIDGET ART RENDERER
// Matches ThemeAndWidgetStudioScreen pixel-for-pixel across all 15 widgets
// =========================================================================

object BounzeWidgetArtRenderer {

    @Volatile
    private var cachedDisplayTf: Typeface? = null

    @Volatile
    private var cachedBodyTf: Typeface? = null

    @Volatile
    private var cachedMonoTf: Typeface? = null

    private fun displayTf(context: Context): Typeface {
        cachedDisplayTf?.let { return it }
        val loaded = runCatching { ResourcesCompat.getFont(context, R.font.archivo_black) }.getOrNull()
            ?: Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        cachedDisplayTf = loaded
        return loaded
    }

    private fun bodyTf(context: Context): Typeface {
        cachedBodyTf?.let { return it }
        val loaded = runCatching { ResourcesCompat.getFont(context, R.font.space_grotesk) }.getOrNull()
            ?: Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        cachedBodyTf = loaded
        return loaded
    }

    private fun monoTf(context: Context): Typeface {
        cachedMonoTf?.let { return it }
        val loaded = runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono) }.getOrNull()
            ?: Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        cachedMonoTf = loaded
        return loaded
    }

    private fun computeSafePixelSize(
        widgetId: String,
        launcherSize: DpSize?
    ): Pair<Int, Int> {
        val defaultSize = when (widgetId) {
            "IPOD_CLASSIC" -> 380 to 620
            "COMPACT_VINYL" -> 420 to 420
            else -> 720 to 330
        }
        if (launcherSize == null || launcherSize.width.value < 40f || launcherSize.height.value < 40f) {
            return defaultSize
        }
        val aspect = (launcherSize.width.value / launcherSize.height.value).coerceIn(0.45f, 3.2f)
        // ~270K pixels (~1.08 MB uncompressed ARGB, well within modern RemoteViews binder limits while ultra-crisp)
        val targetPixels = 265_000f
        val h = sqrt(targetPixels / aspect).roundToInt().coerceIn(240, 680)
        val w = (h * aspect).roundToInt().coerceIn(240, 820)
        return w to h
    }

    private fun ensureReadableTextColor(candidate: Color, background: Color): Int {
        val bgLum = background.luminance()
        val candLum = candidate.luminance()
        val ratio = (max(bgLum, candLum) + 0.05f) / (min(bgLum, candLum) + 0.05f)
        if (ratio >= 4.2f) return candidate.toArgb()
        return if (bgLum < 0.38f) 0xFFF8F9FC.toInt() else 0xFF141218.toInt()
    }

    fun renderWidgetBitmap(
        context: Context,
        widgetId: String,
        state: BounzeWidgetRenderState,
        launcherSize: DpSize? = null
    ): Bitmap {
        val (w, h) = computeSafePixelSize(widgetId, launcherSize)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(bmp)

        val alphaInt = (state.opacity.coerceIn(0.6f, 1f) * 255f).roundToInt().coerceIn(145, 255)
        if (alphaInt < 254) {
            c.saveLayerAlpha(0f, 0f, w.toFloat(), h.toFloat(), alphaInt)
        }

        val scale = min(w, h) / 310f
        val cornerPx = (state.cornerRadiusDp * 2.15f * scale).coerceIn(14f, min(w, h) * 0.25f)

        when (widgetId) {
            "NOW_PLAYING" -> drawCreamPillDeck(context, c, w, h, cornerPx, scale, state)
            "STUDIO_DECK_PRO" -> drawStudioDeckPro(context, c, w, h, cornerPx, scale, state)
            "IPOD_CLASSIC" -> drawIpodClassic(context, c, w, h, cornerPx, scale, state)
            "IPOD_MEDIUM" -> drawIpodMedium(context, c, w, h, cornerPx, scale, state)
            "VINYL_RECORD" -> drawVinylRecordDeck(context, c, w, h, cornerPx, scale, state)
            "COMPACT_VINYL" -> drawCompactVinyl(context, c, w, h, cornerPx, scale, state)
            "CASSETTE_TAPE" -> drawCassetteTape(context, c, w, h, cornerPx, scale, state)
            "SPECTRUM_BARS" -> drawSpectrumBars(context, c, w, h, cornerPx, scale, state)
            "Y2K_WINDOW" -> drawY2kWindow(context, c, w, h, cornerPx, scale, state)
            "TECH_TELEMETRY" -> drawTechTelemetry(context, c, w, h, cornerPx, scale, state)
            "CANDY_BENTO" -> drawCandyBento(context, c, w, h, cornerPx, scale, state)
            "LIVE_LYRICS" -> drawLiveLyrics(context, c, w, h, cornerPx, scale, state)
            "LYRIC_POSTER" -> drawLyricPoster(context, c, w, h, cornerPx, scale, state)
            "COMPANION_TIMER" -> drawStudyTimer(context, c, w, h, cornerPx, scale, state)
            "MINI_BOOKSHELF" -> drawMiniBookshelf(context, c, w, h, cornerPx, scale, state)
            else -> drawCreamPillDeck(context, c, w, h, cornerPx, scale, state)
        }

        if (alphaInt < 254) {
            c.restore()
        }
        return bmp
    }

    // --- Shared Neo-Brutalist Drawing Primitives ---

    private fun drawBrutalCard(
        c: AndroidCanvas,
        rect: RectF,
        radius: Float,
        fill: Int,
        border: Int,
        strokeW: Float,
        shadowOff: Float = 0f,
        shadowColor: Int = border
    ) {
        if (shadowOff > 0f) {
            val sr = RectF(rect.left + shadowOff, rect.top + shadowOff, rect.right + shadowOff, rect.bottom + shadowOff)
            c.drawRoundRect(sr, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = shadowColor })
        }
        c.drawRoundRect(rect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fill })
        if (strokeW > 0f) {
            c.drawRoundRect(
                rect, radius, radius,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = border
                    style = Paint.Style.STROKE
                    strokeWidth = strokeW
                }
            )
        }
    }

    private fun drawPill(
        c: AndroidCanvas,
        cx: Float,
        cy: Float,
        text: String,
        tf: Typeface,
        textSize: Float,
        bgColor: Int,
        textColor: Int,
        borderColor: Int,
        strokeW: Float,
        padH: Float,
        padV: Float,
        shadowOff: Float = 0f
    ): RectF {
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            this.textSize = textSize
            color = textColor
        }
        val tw = tp.measureText(text)
        val fm = tp.fontMetrics
        val th = fm.descent - fm.ascent
        val w = tw + padH * 2f
        val h = th + padV * 2f
        val rect = RectF(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f)
        drawBrutalCard(c, rect, h / 2f, bgColor, borderColor, strokeW, shadowOff)
        val baseline = rect.centerY() - (fm.ascent + fm.descent) / 2f
        c.drawText(text, rect.centerX() - tw / 2f, baseline, tp)
        return rect
    }

    private fun drawPillLeftAligned(
        c: AndroidCanvas,
        left: Float,
        top: Float,
        text: String,
        tf: Typeface,
        textSize: Float,
        bgColor: Int,
        textColor: Int,
        borderColor: Int,
        strokeW: Float,
        padH: Float,
        padV: Float
    ): RectF {
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            this.textSize = textSize
            color = textColor
        }
        val tw = tp.measureText(text)
        val fm = tp.fontMetrics
        val th = fm.descent - fm.ascent
        val w = tw + padH * 2f
        val h = th + padV * 2f
        val rect = RectF(left, top, left + w, top + h)
        drawBrutalCard(c, rect, h / 2f, bgColor, borderColor, strokeW, 0f)
        val baseline = rect.centerY() - (fm.ascent + fm.descent) / 2f
        c.drawText(text, rect.left + padH, baseline, tp)
        return rect
    }

    private fun drawEllipsizedText(
        c: AndroidCanvas,
        text: String,
        x: Float,
        baselineY: Float,
        maxWidth: Float,
        tp: TextPaint,
        centered: Boolean = false
    ) {
        if (maxWidth <= 4f) return
        val ellipsized = TextUtils.ellipsize(text, tp, maxWidth, TextUtils.TruncateAt.END).toString()
        val drawX = if (centered) x - tp.measureText(ellipsized) / 2f else x
        c.drawText(ellipsized, drawX, baselineY, tp)
    }

    private fun drawWrappedTwoLines(
        c: AndroidCanvas,
        text: String,
        left: Float,
        topY: Float,
        maxWidth: Float,
        tp: TextPaint,
        lineGap: Float
    ) {
        val words = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return
        val fm = tp.fontMetrics
        val lineH = (fm.descent - fm.ascent) + lineGap
        var line1 = ""
        var idx = 0
        while (idx < words.size) {
            val cand = if (line1.isEmpty()) words[idx] else "$line1 ${words[idx]}"
            if (tp.measureText(cand) <= maxWidth || line1.isEmpty()) {
                line1 = cand
                idx++
            } else {
                break
            }
        }
        val base1 = topY - fm.ascent
        drawEllipsizedText(c, line1, left, base1, maxWidth, tp)
        if (idx < words.size) {
            val rem = words.subList(idx, words.size).joinToString(" ")
            drawEllipsizedText(c, rem, left, base1 + lineH, maxWidth, tp)
        }
    }

    private fun loadCoverBitmapOrNull(context: Context, artPath: String?): Bitmap? {
        if (artPath.isNullOrBlank()) return null
        return runCatching {
            val file = when {
                artPath.startsWith("file://") -> File(Uri.parse(artPath).path ?: "")
                else -> File(artPath)
            }
            if (file.exists() && file.canRead()) {
                BitmapFactory.decodeFile(file.absolutePath)
            } else if (artPath.startsWith("content://")) {
                context.contentResolver.openInputStream(Uri.parse(artPath))?.use {
                    BitmapFactory.decodeStream(it)
                }
            } else null
        }.getOrNull()
    }

    private fun drawRoundedArtwork(
        context: Context,
        c: AndroidCanvas,
        rect: RectF,
        radius: Float,
        state: BounzeWidgetRenderState,
        borderColor: Int,
        strokeW: Float
    ) {
        val targetSize = max(rect.width(), rect.height()).roundToInt().coerceIn(64, 340)
        val raw = loadCoverBitmapOrNull(context, state.artPath)
        val squareBmp = if (raw != null) {
            val w = raw.width.coerceAtLeast(1)
            val h = raw.height.coerceAtLeast(1)
            val minSide = min(w, h)
            val out = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888)
            AndroidCanvas(out).drawBitmap(
                raw,
                Rect((w - minSide) / 2, (h - minSide) / 2, (w + minSide) / 2, (h + minSide) / 2),
                Rect(0, 0, targetSize, targetSize),
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            )
            raw.recycle()
            out
        } else {
            Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888).also { gen ->
                drawGenerativeSleeve(AndroidCanvas(gen), targetSize, state.title, state.artist)
            }
        }
        val shader = BitmapShader(squareBmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        val m = Matrix().apply {
            setScale(rect.width() / targetSize.toFloat(), rect.height() / targetSize.toFloat())
            postTranslate(rect.left, rect.top)
        }
        shader.setLocalMatrix(m)
        c.drawRoundRect(rect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader })
        if (strokeW > 0f) {
            c.drawRoundRect(
                rect, radius, radius,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = borderColor
                    style = Paint.Style.STROKE
                    strokeWidth = strokeW
                }
            )
        }
        squareBmp.recycle()
    }

    fun drawGenerativeSleeve(canvas: AndroidCanvas, size: Int, title: String, artist: String) {
        val seedColors = intArrayOf(
            android.graphics.Color.parseColor("#CCFF00"),
            android.graphics.Color.parseColor("#FF9DE2"),
            android.graphics.Color.parseColor("#7CD4FF"),
            android.graphics.Color.parseColor("#FFD84D"),
            android.graphics.Color.parseColor("#C7B8FF")
        )
        val hash = abs((title + artist).hashCode())
        val bgCol = seedColors[hash % seedColors.size]
        val accentCol = seedColors[(hash / 7 + 1) % seedColors.size]
        val grad = LinearGradient(
            0f, 0f, size.toFloat(), size.toFloat(),
            bgCol, accentCol, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = grad })
        val pad = size * 0.12f
        val rect = RectF(pad, pad, size - pad, size - pad)
        val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#141218")
            style = Paint.Style.STROKE
            strokeWidth = (size * 0.036f).coerceAtLeast(4f)
        }
        canvas.drawRoundRect(rect, size * 0.12f, size * 0.12f, inkPaint)
        canvas.drawCircle(size / 2f, size / 2f, size * 0.24f, inkPaint)
        canvas.drawCircle(
            size / 2f, size / 2f, size * 0.07f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#141218") }
        )
    }

    private fun drawTransportIcon(c: AndroidCanvas, kind: String, cx: Float, cy: Float, r: Float, color: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; style = Paint.Style.FILL }
        when (kind) {
            "PLAY" -> {
                val path = Path().apply {
                    moveTo(cx - r * 0.42f, cy - r * 0.62f)
                    lineTo(cx + r * 0.68f, cy)
                    lineTo(cx - r * 0.42f, cy + r * 0.62f)
                    close()
                }
                c.drawPath(path, p)
            }
            "PAUSE" -> {
                c.drawRoundRect(RectF(cx - r * 0.56f, cy - r * 0.60f, cx - r * 0.15f, cy + r * 0.60f), 3f, 3f, p)
                c.drawRoundRect(RectF(cx + r * 0.15f, cy - r * 0.60f, cx + r * 0.56f, cy + r * 0.60f), 3f, 3f, p)
            }
            "PREV" -> {
                // RetroMuse SkipPrevTwin look (two crisp left triangles + bar)
                val p1 = Path().apply {
                    moveTo(cx - r * 0.72f, cy)
                    lineTo(cx - r * 0.02f, cy - r * 0.54f)
                    lineTo(cx - r * 0.02f, cy + r * 0.54f)
                    close()
                }
                val p2 = Path().apply {
                    moveTo(cx + r * 0.02f, cy)
                    lineTo(cx + r * 0.72f, cy - r * 0.54f)
                    lineTo(cx + r * 0.72f, cy + r * 0.54f)
                    close()
                }
                c.drawPath(p1, p)
                c.drawPath(p2, p)
            }
            "NEXT" -> {
                val p1 = Path().apply {
                    moveTo(cx - r * 0.72f, cy - r * 0.54f)
                    lineTo(cx - r * 0.02f, cy)
                    lineTo(cx - r * 0.72f, cy + r * 0.54f)
                    close()
                }
                val p2 = Path().apply {
                    moveTo(cx + r * 0.02f, cy - r * 0.54f)
                    lineTo(cx + r * 0.72f, cy)
                    lineTo(cx + r * 0.02f, cy + r * 0.54f)
                    close()
                }
                c.drawPath(p1, p)
                c.drawPath(p2, p)
            }
        }
    }

    // =====================================================================
    // ALL 15 STUDIO-IDENTICAL WIDGET RENDERERS
    // =====================================================================

    // 1. Cream Pill Deck (NOW_PLAYING) — exact match to ThemeAndWidgetStudioScreen
    private fun drawCreamPillDeck(
        context: Context, c: AndroidCanvas, w: Int, h: Int, corner: Float, s: Float, st: BounzeWidgetRenderState
    ) {
        val ink = 0xFF141218.toInt()
        val lilac = 0xFFCBB6FF.toInt()
        val cream = 0xFFF8F4E3.toInt()
        val acidLime = 0xFFCCFF00.toInt()
        val purpleBadge = 0xFF6B4FE0.toInt()
        val stroke = 5.5f * s

        drawBrutalCard(c, RectF(stroke, stroke, w - stroke, h - stroke), corner, lilac, ink, stroke)

        val pad = 22f * s
        val sh = 10f * s
        val inner = RectF(pad, pad, w - pad - sh, h - pad - sh)
        drawBrutalCard(c, inner, (corner * 0.76f).coerceAtLeast(16f), cream, ink, stroke, sh)

        val artSize = min(inner.height() * 0.48f, 118f * s)
        val artLeft = inner.left + 22f * s
        val artTop = inner.top + 20f * s
        drawRoundedArtwork(context, c, RectF(artLeft, artTop, artLeft + artSize, artTop + artSize), 18f * s, st, ink, 4.2f * s)

        val textX = artLeft + artSize + 20f * s
        val textMaxW = (inner.right - 22f * s - textX).coerceAtLeast(40f)

        val titleTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = displayTf(context); textSize = 30f * s; color = ink }
        val artistTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = bodyTf(context); textSize = 21f * s; color = 0xFF423D4E.toInt() }
        val badgeTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = monoTf(context); textSize = 17f * s; color = purpleBadge }

        drawEllipsizedText(c, st.title, textX, artTop + 34f * s, textMaxW, titleTp)
        drawEllipsizedText(c, st.artist, textX, artTop + 68f * s, textMaxW, artistTp)
        if (st.showTechBadge) {
            drawEllipsizedText(c, st.techBadge, textX, artTop + 98f * s, textMaxW, badgeTp)
        }

        val ctrlY = inner.bottom - 38f * s
        val cx = inner.centerX()
        drawTransportIcon(c, "PREV", cx - 134f * s, ctrlY, 21f * s, ink)
        drawPill(
            c, cx, ctrlY,
            if (st.isPlaying) "PAUSE" else "PLAY",
            monoTf(context), 20f * s,
            acidLime, ink, ink, 4.2f * s, 28f * s, 10f * s, shadowOff = 4f * s
        )
        drawTransportIcon(c, "NEXT", cx + 134f * s, ctrlY, 21f * s, ink)
    }

    // 2. Studio Deck Pro (STUDIO_DECK_PRO) — exact match
    private fun drawStudioDeckPro(
        context: Context, c: AndroidCanvas, w: Int, h: Int, corner: Float, s: Float, st: BounzeWidgetRenderState
    ) {
        val obsidian = 0xFF14151C.toInt()
        val acidLime = 0xFFCCFF00.toInt()
        val stroke = 5.5f * s

        drawBrutalCard(c, RectF(stroke, stroke, w - stroke, h - stroke), corner, obsidian, acidLime, stroke)

        val pad = 26f * s
        val artSize = min(h * 0.48f, 132f * s)
        val artRect = RectF(pad, pad, pad + artSize, pad + artSize)
        drawRoundedArtwork(context, c, artRect, 20f * s, st, acidLime, 4f * s)

        val btnR = 42f * s
        val btnCx = w - pad - btnR
        val btnCy = artRect.centerY()
        c.drawCircle(btnCx, btnCy, btnR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = acidLime })
        c.drawCircle(btnCx, btnCy, btnR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF111111.toInt(); style = Paint.Style.STROKE; strokeWidth = 4.2f * s })
        drawTransportIcon(c, if (st.isPlaying) "PAUSE" else "PLAY", btnCx, btnCy, 22f * s, 0xFF111111.toInt())

        val textX = artRect.right + 20f * s
        val textMaxW = (btnCx - btnR - 18f * s - textX).coerceAtLeast(40f)
        val titleTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = displayTf(context); textSize = 31f * s; color = android.graphics.Color.WHITE }
        val artistTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = bodyTf(context); textSize = 21f * s; color = 0xFFB4B8C8.toInt() }
        val badgeTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = monoTf(context); textSize = 17f * s; color = acidLime }

        drawEllipsizedText(c, st.title, textX, artRect.top + 38f * s, textMaxW, titleTp)
        drawEllipsizedText(c, st.artist, textX, artRect.top + 74f * s, textMaxW, artistTp)
        if (st.showTechBadge) {
            drawEllipsizedText(c, st.techBadge, textX, artRect.top + 108f * s, textMaxW, badgeTp)
        }

        val railH = 14f * s
        val railTop = h - pad - railH - 8f * s
        val railRect = RectF(pad, railTop, w - pad, railTop + railH)
        c.drawRoundRect(railRect, railH / 2f, railH / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x29FFFFFF })
        val frac = st.progressFrac.coerceIn(0.18f, 1f)
        val fillRect = RectF(railRect.left, railRect.top, railRect.left + railRect.width() * frac, railRect.bottom)
        c.drawRoundRect(fillRect, railH / 2f, railH / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = acidLime })
    }

    // 3. Click-Wheel Tall (IPOD_CLASSIC) — exact match
    private fun drawIpodClassic(
        context: Context, c: AndroidCanvas, w: Int, h: Int, corner: Float, s: Float, st: BounzeWidgetRenderState
    ) {
        val shell = 0xFFF3F4F8.toInt()
        val ink = 0xFF181A24.toInt()
        val lcdBg = 0xFFDCEBF7.toInt()
        val stroke = 5.5f * s

        drawBrutalCard(c, RectF(stroke, stroke, w - stroke, h - stroke), corner, shell, ink, stroke)

        val pad = 22f * s
        val lcdH = h * 0.34f
        val lcdRect = RectF(pad, pad, w - pad, pad + lcdH)
        drawBrutalCard(c, lcdRect, 18f * s, lcdBg, ink, 4.4f * s)

        val tagTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = monoTf(context); textSize = 16.5f * s; color = 0xFF3300FF.toInt() }
        val titleTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = displayTf(context); textSize = 25f * s; color = ink }
        val artistTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = bodyTf(context); textSize = 19f * s; color = 0xFF475166.toInt() }
        val innerMaxW = lcdRect.width() - 28f * s
        drawEllipsizedText(c, if (st.isPlaying) "▶ NOW PLAYING" else "❚❚ PAUSED", lcdRect.left + 14f * s, lcdRect.top + 32f * s, innerMaxW, tagTp)
        drawEllipsizedText(c, st.title, lcdRect.left + 14f * s, lcdRect.top + 70f * s, innerMaxW, titleTp)
        drawEllipsizedText(c, st.artist, lcdRect.left + 14f * s, lcdRect.top + 104f * s, innerMaxW, artistTp)

        val pRect = RectF(lcdRect.left + 14f * s, lcdRect.bottom - 24f * s, lcdRect.right - 14f * s, lcdRect.bottom - 12f * s)
        drawBrutalCard(c, pRect, 6f * s, android.graphics.Color.WHITE, ink, 2.2f * s)
        c.drawRoundRect(
            RectF(pRect.left + 2f, pRect.top + 2f, pRect.left + (pRect.width() - 4f) * st.progressFrac.coerceIn(0.12f, 1f), pRect.bottom - 2f),
            4f * s, 4f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF3300FF.toInt() }
        )

        val wheelAreaTop = lcdRect.bottom + 18f * s
        val wheelR = min((w - pad * 2f) * 0.44f, (h - wheelAreaTop - pad) * 0.46f)
        val cx = w / 2f
        val cy = wheelAreaTop + (h - wheelAreaTop - pad) / 2f

        c.drawCircle(cx + 4f * s, cy + 4f * s, wheelR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink })
        c.drawCircle(cx, cy, wheelR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE })
        c.drawCircle(cx, cy, wheelR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; style = Paint.Style.STROKE; strokeWidth = 4.6f * s })

        val centerR = wheelR * 0.36f
        c.drawCircle(cx, cy, centerR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFD8DDF0.toInt() })
        c.drawCircle(cx, cy, centerR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; style = Paint.Style.STROKE; strokeWidth = 3.8f * s })

        val wheelTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = monoTf(context); textSize = 17f * s; color = ink }
        drawEllipsizedText(c, "MENU", cx, cy - wheelR * 0.60f, wheelR, wheelTp, centered = true)
        drawEllipsizedText(c, if (st.isPlaying) "II" else "OK", cx, cy + 6f * s, centerR * 1.8f, wheelTp, centered = true)
        drawTransportIcon(c, "PREV", cx - wheelR * 0.66f, cy, 13f * s, ink)
        drawTransportIcon(c, "NEXT", cx + wheelR * 0.66f, cy, 13f * s, ink)
        drawTransportIcon(c, if (st.isPlaying) "PAUSE" else "PLAY", cx, cy + wheelR * 0.68f, 13f * s, ink)
    }

    // 4. Click-Wheel Wide (IPOD_MEDIUM) — exact match
    private fun drawIpodMedium(
        context: Context, c: AndroidCanvas, w: Int, h: Int, corner: Float, s: Float, st: BounzeWidgetRenderState
    ) {
        val shell = 0xFFE7E2F7.toInt()
        val ink = 0xFF181526.toInt()
        val lcdBg = 0xFFFDFCF5.toInt()
        val acidLime = 0xFFCCFF00.toInt()
        val stroke = 5.5f * s

        drawBrutalCard(c, RectF(stroke, stroke, w - stroke, h - stroke), corner, shell, ink, stroke)

        val pad = 22f * s
        val artSize = min(h - pad * 2f, 152f * s)
        val artRect = RectF(pad, (h - artSize) / 2f, pad + artSize, (h + artSize) / 2f)
        drawRoundedArtwork(context, c, artRect, 20f * s, st, ink, 4.2f * s)

        val wheelR = min((h - pad * 2f) * 0.44f, 84f * s)
        val wheelCx = w - pad - wheelR
        val wheelCy = h / 2f

        val lcdLeft = artRect.right + 16f * s
        val lcdRight = wheelCx - wheelR - 18f * s
        val lcdRect = RectF(lcdLeft, pad + 10f * s, max(lcdLeft + 80f, lcdRight), h - pad - 10f * s)
        drawBrutalCard(c, lcdRect, 22f * s, lcdBg, ink, 4.2f * s, 5f * s)

        val tagTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = monoTf(context); textSize = 18f * s; color = 0xFF6B4FE0.toInt() }
        val titleTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = displayTf(context); textSize = 27f * s; color = ink }
        val artistTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = bodyTf(context); textSize = 20f * s; color = 0xFF474259.toInt() }
        val maxW = (lcdRect.width() - 28f * s).coerceAtLeast(30f)

        drawEllipsizedText(c, "CLICK DECK", lcdRect.left + 16f * s, lcdRect.top + 42f * s, maxW, tagTp)
        drawEllipsizedText(c, st.title, lcdRect.left + 16f * s, lcdRect.centerY() + 10f * s, maxW, titleTp)
        drawEllipsizedText(c, st.artist, lcdRect.left + 16f * s, lcdRect.bottom - 26f * s, maxW, artistTp)

        c.drawCircle(wheelCx + 4f * s, wheelCy + 4f * s, wheelR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink })
        c.drawCircle(wheelCx, wheelCy, wheelR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE })
        c.drawCircle(wheelCx, wheelCy, wheelR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; style = Paint.Style.STROKE; strokeWidth = 4.5f * s })
        val innerR = wheelR * 0.42f
        c.drawCircle(wheelCx, wheelCy, innerR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = acidLime })
        c.drawCircle(wheelCx, wheelCy, innerR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; style = Paint.Style.STROKE; strokeWidth = 3.8f * s })
        drawTransportIcon(c, if (st.isPlaying) "PAUSE" else "PLAY", wheelCx, wheelCy, 16f * s, ink)
    }

    // 5. Turntable Vinyl (VINYL_RECORD) — exact match
    private fun drawVinylRecordDeck(
        context: Context, c: AndroidCanvas, w: Int, h: Int, corner: Float, s: Float, st: BounzeWidgetRenderState
    ) {
        val cream = 0xFFFAF1E4.toInt()
        val ink = 0xFF1A1614.toInt()
        val coral = 0xFFFF6B57.toInt()
        val stroke = 5.5f * s

        drawBrutalCard(c, RectF(stroke, stroke, w - stroke, h - stroke), corner, cream, ink, stroke)

        val pad = 24f * s
        val discR = min((h - pad * 2f) * 0.47f, 114f * s)
        val cx = pad + discR
        val cy = h / 2f
        val rot = if (st.isPlaying) ((st.revision * 34f) % 360f) else 0f

        c.save()
        c.rotate(rot, cx, cy)
        c.drawCircle(cx, cy, discR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1D1B1C.toInt() })
        val grooveP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x28FFFFFF; style = Paint.Style.STROKE; strokeWidth = 2.6f * s }
        c.drawCircle(cx, cy, discR * 0.80f, grooveP)
        c.drawCircle(cx, cy, discR * 0.62f, grooveP)
        c.drawCircle(cx, cy, discR * 0.42f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = coral })
        c.drawCircle(cx, cy, discR * 0.12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cream })
        c.restore()

        val armPivot = Offset(cx + discR * 0.88f, cy - discR * 0.78f)
        val armTip = Offset(cx + discR * (if (st.isPlaying) 0.56f else 0.76f), cy + discR * 0.24f)
        c.drawLine(armPivot.x, armPivot.y, armTip.x, armTip.y, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; strokeWidth = 5.4f * s; strokeCap = Paint.Cap.ROUND })
        c.drawCircle(armPivot.x, armPivot.y, 11f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink })

        val pillRect = drawPill(
            c, w - pad - 56f * s, h / 2f,
            if (st.isPlaying) "STOP" else "SPIN",
            monoTf(context), 20f * s,
            ink, android.graphics.Color.WHITE, ink, 3.5f * s, 22f * s, 10f * s
        )

        val textX = cx + discR + 28f * s
        val textMaxW = (pillRect.left - 16f * s - textX).coerceAtLeast(40f)
        val tagTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = monoTf(context); textSize = 18f * s; color = coral }
        val titleTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = displayTf(context); textSize = 30f * s; color = ink }
        val artistTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = bodyTf(context); textSize = 21f * s; color = 0xFF5A524C.toInt() }

        drawEllipsizedText(c, "33 RPM · VINYL DECK", textX, cy - 34f * s, textMaxW, tagTp)
        drawEllipsizedText(c, st.title, textX, cy + 8f * s, textMaxW, titleTp)
        drawEllipsizedText(c, st.artist, textX, cy + 42f * s, textMaxW, artistTp)
    }

    // 6. Square Vinyl Mini (COMPACT_VINYL) — exact match
    private fun drawCompactVinyl(
        context: Context, c: AndroidCanvas, w: Int, h: Int, corner: Float, s: Float, st: BounzeWidgetRenderState
    ) {
        val pink = 0xFFFFD6EC.toInt()
        val ink = 0xFF1A1424.toInt()
        val lavender = 0xFFC9B5FF.toInt()
        val stroke = 5.5f * s

        drawBrutalCard(c, RectF(stroke, stroke, w - stroke, h - stroke), corner, pink, ink, stroke)

        val cx = w / 2f
        val discR = min(w, h) * 0.30f
        val cy = h * 0.42f
        val rot = if (st.isPlaying) ((st.revision * 34f) % 360f) else 0f

        c.save()
        c.rotate(rot, cx, cy)
        c.drawCircle(cx, cy, discR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1B191E.toInt() })
        c.drawCircle(cx, cy, discR * 0.72f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x26FFFFFF; style = Paint.Style.STROKE; strokeWidth = 2.6f * s })
        c.drawCircle(cx, cy, discR * 0.46f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lavender })
        c.drawCircle(cx, cy, discR * 0.14f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pink })
        c.restore()

        val titleTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = displayTf(context); textSize = 27f * s; color = ink }
        drawEllipsizedText(c, st.title, cx, h - 34f * s, w - 40f * s, titleTp, centered = true)
    }

    // 7. Cassette J-Card (CASSETTE_TAPE) — exact match
    private fun drawCassetteTape(
        context: Context, c: AndroidCanvas, w: Int, h: Int, corner: Float, s: Float, st: BounzeWidgetRenderState
    ) {
        val peach = 0xFFFFB58A.toInt()
        val ink = 0xFF141218.toInt()
        val cream = 0xFFFFFBF0.toInt()
        val acidLime = 0xFFCCFF00.toInt()
        val stroke = 5.5f * s

        drawBrutalCard(c, RectF(stroke, stroke, w - stroke, h - stroke), corner, peach, ink, stroke)

        val pad = 24f * s
        val labelRect = RectF(pad, pad, w - pad, h * 0.48f)
        drawBrutalCard(c, labelRect, 18f * s, cream, ink, 4.2f * s)

        val sidePill = drawPill(
            c, labelRect.right - 66f * s, labelRect.centerY(),
            "SIDE A", monoTf(context), 18f * s, acidLime, ink, ink, 3.2f * s, 16f * s, 8f * s
        )
        val titleTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = displayTf(context); textSize = 27f * s; color = ink }
        drawEllipsizedText(
            c, st.title, labelRect.left + 18f * s, labelRect.centerY() + 10f * s,
            (sidePill.left - 14f * s - (labelRect.left + 18f * s)).coerceAtLeast(40f), titleTp
        )

        val spoolY = h * 0.74f
        val spoolR = 34f * s
        val leftSpoolX = w * 0.22f
        val rightSpoolX = w * 0.78f

        val winRect = RectF(leftSpoolX + spoolR + 18f * s, spoolY - 24f * s, rightSpoolX - spoolR - 18f * s, spoolY + 24f * s)
        drawBrutalCard(c, winRect, 10f * s, 0xFF282433.toInt(), ink, 3.6f * s)
        val statusTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = monoTf(context); textSize = 18f * s; color = acidLime }
        drawEllipsizedText(
            c, if (st.isPlaying) "PLAYING ▸" else "PAUSED ❚❚",
            winRect.centerX(), winRect.centerY() + 6f * s, winRect.width() - 16f * s, statusTp, centered = true
        )

        listOf(leftSpoolX, rightSpoolX).forEach { sx ->
            c.drawCircle(sx, spoolY, spoolR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink })
            c.drawCircle(sx, spoolY, spoolR * 0.42f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cream })
            val spokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; strokeWidth = 4f * s }
            for (k in 0..2) {
                val ang = (k * 120f + if (st.isPlaying) st.revision * 28f else 0f) * (PI / 180.0)
                c.drawLine(sx, spoolY, (sx + cos(ang) * spoolR * 0.42f).toFloat(), (spoolY + sin(ang) * spoolR * 0.42f).toFloat(), spokeP)
            }
        }
    }

    // 8. Live Spectrum Dock (SPECTRUM_BARS) — exact match
    private fun drawSpectrumBars(
        context: Context, c: AndroidCanvas, w: Int, h: Int, corner: Float, s: Float, st: BounzeWidgetRenderState
    ) {
        val darkBg = 0xFF11131A.toInt()
        val cyan = 0xFF7CD4FF.toInt()
        val acidLime = 0xFFCCFF00.toInt()
        val pink = 0xFFFF9DE2.toInt()
        val stroke = 5.5f * s

        drawBrutalCard(c, RectF(stroke, stroke, w - stroke, h - stroke), corner, darkBg, cyan, stroke)

        val pad = 26f * s
        val badgeRect = if (st.showTechBadge) {
            drawPill(
                c, w - pad - 92f * s, pad + 26f * s,
                st.techBadge.take(15), monoTf(context), 16f * s, cyan, 0xFF111111.toInt(), 0xFF111111.toInt(), 3f * s, 14f * s, 6f * s
            )
        } else null

        val titleMaxW = ((badgeRect?.left ?: (w - pad)) - 14f * s - pad).coerceAtLeast(60f)
        val titleTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = displayTf(context); textSize = 29f * s; color = android.graphics.Color.WHITE }
        drawEllipsizedText(c, st.title, pad, pad + 36f * s, titleMaxW, titleTp)

        val heights = floatArrayOf(0.40f, 0.80f, 1.0f, 0.65f, 0.90f, 0.50f, 0.75f, 0.95f, 0.60f, 0.85f, 0.45f, 0.70f)
        val barTopMax = pad + 72f * s
        val barBottom = h - pad
        val maxBarH = (barBottom - barTopMax).coerceAtLeast(36f)
        val gap = 10f * s
        val bw = ((w - pad * 2f) - gap * (heights.size - 1)) / heights.size
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        heights.forEachIndexed { i, base ->
            val level = if (st.isPlaying) {
                (base * (0.74f + 0.26f * abs(sin(st.revision * 0.7 + i * 0.85)).toFloat())).coerceIn(0.24f, 1f)
            } else {
                base * 0.42f
            }
            val bh = maxBarH * level
            val x = pad + i * (bw + gap)
            barPaint.color = if (i % 2 == 0) acidLime else pink
            c.drawRoundRect(RectF(x, barBottom - bh, x + bw, barBottom), 8f * s, 8f * s, barPaint)
        }
    }

    // 9. Y2K Pop-Up Window (Y2K_WINDOW) — exact match
    private fun drawY2kWindow(
        context: Context, c: AndroidCanvas, w: Int, h: Int, corner: Float, s: Float, st: BounzeWidgetRenderState
    ) {
        val deepPlum = 0xFF422258.toInt()
        val cream = 0xFFFAF9EC.toInt()
        val lilacHdr = 0xFFCBAEE9.toInt()
        val barPink = 0xFFEC72B6.toInt()
        val stroke = 5.5f * s

        val outer = RectF(stroke, stroke, w - stroke, h - stroke)
        drawBrutalCard(c, outer, corner, cream, deepPlum, stroke)

        val hdrH = h * 0.28f
        c.save()
        val clipPath = Path().apply { addRoundRect(outer, corner, corner, Path.Direction.CW) }
        c.clipPath(clipPath)
        c.drawRect(RectF(outer.left, outer.top, outer.right, outer.top + hdrH), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lilacHdr })
        c.drawLine(outer.left, outer.top + hdrH, outer.right, outer.top + hdrH, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = deepPlum; strokeWidth = stroke })
        c.restore()
        c.drawRoundRect(outer, corner, corner, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = deepPlum; style = Paint.Style.STROKE; strokeWidth = stroke })

        val hdrTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = monoTf(context); textSize = 20f * s; color = deepPlum }
        val hdrBaseline = outer.top + hdrH * 0.64f
        c.drawText("III  PLAYER.EXE", outer.left + 22f * s, hdrBaseline, hdrTp)
        val winBtns = "_  []  X"
        c.drawText(winBtns, outer.right - 22f * s - hdrTp.measureText(winBtns), hdrBaseline, hdrTp)

        val bodyTop = outer.top + hdrH + 26f * s
        val pad = 26f * s
        val titleTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = displayTf(context); textSize = 27f * s; color = deepPlum }
        drawEllipsizedText(c, "${st.title} — ${st.artist}", pad, bodyTop + 26f * s, w - pad * 2f, titleTp)

        val barH = 30f * s
        val barTop = h - pad - barH - 6f * s
        val barRect = RectF(pad, barTop, w - pad, barTop + barH)
        drawBrutalCard(c, barRect, 14f * s, android.graphics.Color.WHITE, deepPlum, 4.2f * s)
        val fillW = (barRect.width() - 6f) * st.progressFrac.coerceIn(0.35f, 1f)
        c.drawRoundRect(
            RectF(barRect.left + 3f, barRect.top + 3f, barRect.left + 3f + fillW, barRect.bottom - 3f),
            10f * s, 10f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = barPink }
        )
    }

    // 10. Sector Tech HUD (TECH_TELEMETRY) — exact match
    private fun drawTechTelemetry(
        context: Context, c: AndroidCanvas, w: Int, h: Int, corner: Float, s: Float, st: BounzeWidgetRenderState
    ) {
        val obsidian = 0xFF0E0F12.toInt()
        val signalLime = 0xFFD6FF33.toInt()
        val paper = 0xFFF3F4F6.toInt()
        val stroke = 5.5f * s

        drawBrutalCard(c, RectF(stroke, stroke, w - stroke, h - stroke), corner, obsidian, signalLime, stroke)

        val pad = 26f * s
        val secPill = drawPillLeftAligned(c, pad, pad, "SECTOR // 01", monoTf(context), 18f * s, signalLime, obsidian, obsidian, 0f, 16f * s, 7f * s)

        if (st.showTechBadge) {
            val badgeTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = monoTf(context); textSize = 17f * s; color = signalLime }
            val bMaxW = (w - pad - secPill.right - 14f * s).coerceAtLeast(40f)
            val ell = TextUtils.ellipsize(st.techBadge, badgeTp, bMaxW, TextUtils.TruncateAt.END).toString()
            c.drawText(ell, w - pad - badgeTp.measureText(ell), secPill.centerY() + 6f * s, badgeTp)
        }

        val titleTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = displayTf(context); textSize = 31f * s; color = paper }
        drawEllipsizedText(c, st.title.uppercase(Locale.US), pad, h * 0.56f, w - pad * 2f, titleTp)

        val btnH = 48f * s
        val btnRect = RectF(pad, h - pad - btnH, w - pad, h - pad)
        drawBrutalCard(c, btnRect, 14f * s, signalLime, obsidian, 0f)
        val btnTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = monoTf(context); textSize = 21f * s; color = obsidian }
        val btnLabel = if (st.isPlaying) "HOLD // PAUSE" else "ENGAGE // PLAY"
        drawEllipsizedText(c, btnLabel, btnRect.centerX(), btnRect.centerY() + 7f * s, btnRect.width() - 20f * s, btnTp, centered = true)
    }

    // 11. Acid Lime Bento (CANDY_BENTO) — exact match
    private fun drawCandyBento(
        context: Context, c: AndroidCanvas, w: Int, h: Int, corner: Float, s: Float, st: BounzeWidgetRenderState
    ) {
        val cream = 0xFFFFFBF2.toInt()
        val lavender = 0xFFC9B5FF.toInt()
        val acidLime = 0xFFCCFF00.toInt()
        val ink = 0xFF141218.toInt()
        val stroke = 5.5f * s

        drawBrutalCard(c, RectF(stroke, stroke, w - stroke, h - stroke), corner, cream, ink, stroke)

        val pad = 20f * s
        val gap = 16f * s
        val rightW = (w * 0.28f).coerceIn(130f * s, 200f * s)

        val leftTile = RectF(pad, pad, w - pad - rightW - gap, h - pad)
        drawBrutalCard(c, leftTile, 24f * s, lavender, ink, 4.6f * s)

        val rightTile = RectF(leftTile.right + gap, pad, w - pad, h - pad)
        drawBrutalCard(c, rightTile, 24f * s, acidLime, ink, 4.6f * s)

        val tagTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = monoTf(context); textSize = 18f * s; color = ink }
        val titleTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = displayTf(context); textSize = 31f * s; color = ink }
        val artistTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = bodyTf(context); textSize = 20f * s; color = 0xFF342E42.toInt() }
        val maxW = (leftTile.width() - 36f * s).coerceAtLeast(40f)

        drawEllipsizedText(c, "BENTO AUDIO", leftTile.left + 18f * s, leftTile.centerY() - 30f * s, maxW, tagTp)
        drawEllipsizedText(c, st.title, leftTile.left + 18f * s, leftTile.centerY() + 12f * s, maxW, titleTp)
        drawEllipsizedText(c, st.artist, leftTile.left + 18f * s, leftTile.centerY() + 44f * s, maxW, artistTp)

        val btnTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = monoTf(context); textSize = 24f * s; color = ink }
        drawEllipsizedText(c, if (st.isPlaying) "PAUSE" else "PLAY", rightTile.centerX(), rightTile.centerY() + 8f * s, rightTile.width() - 14f * s, btnTp, centered = true)
    }

    // 12. Live Synced Lyrics (LIVE_LYRICS) — exact match with Dark Mode contrast guard
    private fun drawLiveLyrics(
        context: Context, c: AndroidCanvas, w: Int, h: Int, corner: Float, s: Float, st: BounzeWidgetRenderState
    ) {
        val bg = st.themeBg.toArgb()
        val surface = st.themeSurface.toArgb()
        val border = st.themeBorder.toArgb()
        val accent = ensureReadableTextColor(st.themeAccent, st.themeBg)
        val surfInk = ensureReadableTextColor(st.themeInk, st.themeSurface)
        val stroke = 5.5f * s

        drawBrutalCard(c, RectF(stroke, stroke, w - stroke, h - stroke), corner, bg, border, stroke)

        val pad = 26f * s
        val hdrTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = monoTf(context); textSize = 19f * s; color = accent }
        drawEllipsizedText(c, "LYRICS · ${st.title.uppercase(Locale.US)}", pad, pad + 24f * s, w - pad * 2f, hdrTp)

        val cardRect = RectF(pad, pad + 44f * s, w - pad, h - pad)
        drawBrutalCard(c, cardRect, 22f * s, surface, border, 4f * s)

        val lrcTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = displayTf(context); textSize = 27f * s; color = surfInk }
        drawWrappedTwoLines(c, st.lyricCurrent, cardRect.left + 20f * s, cardRect.top + 24f * s, cardRect.width() - 40f * s, lrcTp, 8f * s)

        if (st.lyricNext.isNotBlank()) {
            val nextTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = bodyTf(context)
                textSize = 19f * s
                color = Color(surfInk).copy(alpha = 0.65f).toArgb()
            }
            drawEllipsizedText(c, st.lyricNext, cardRect.left + 20f * s, cardRect.bottom - 20f * s, cardRect.width() - 40f * s, nextTp)
        }
    }

    // 13. Zine Lyric Poster (LYRIC_POSTER) — exact match
    private fun drawLyricPoster(
        context: Context, c: AndroidCanvas, w: Int, h: Int, corner: Float, s: Float, st: BounzeWidgetRenderState
    ) {
        val pink = 0xFFFF9DE2.toInt()
        val ink = 0xFF141218.toInt()
        val acidLime = 0xFFCCFF00.toInt()
        val stroke = 5.5f * s

        drawBrutalCard(c, RectF(stroke, stroke, w - stroke, h - stroke), corner, pink, ink, stroke)

        val pad = 26f * s
        val pill = drawPillLeftAligned(c, pad, pad, "LYRIC ZINE", monoTf(context), 18f * s, acidLime, ink, ink, 3.6f * s, 16f * s, 7f * s)

        val quoteTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = displayTf(context); textSize = 29f * s; color = ink }
        drawWrappedTwoLines(c, "“${st.lyricCurrent}”", pad, pill.bottom + 18f * s, w - pad * 2f, quoteTp, 8f * s)

        val signTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = monoTf(context); textSize = 19f * s; color = 0xFF282433.toInt() }
        drawEllipsizedText(c, "— ${st.artist} · ${st.title}", pad, h - pad - 4f * s, w - pad * 2f, signTp)
    }

    // 14. Study Focus Timer (COMPANION_TIMER) — exact match with Dark Mode contrast guard
    private fun drawStudyTimer(
        context: Context, c: AndroidCanvas, w: Int, h: Int, corner: Float, s: Float, st: BounzeWidgetRenderState
    ) {
        val bg = st.themeBg.toArgb()
        val border = st.themeBorder.toArgb()
        val ink = ensureReadableTextColor(st.themeInk, st.themeBg)
        val btnBgColor = if (st.timerRunning) Color(0xFFFF9DE2) else st.themeAccent
        val btnTextInk = ensureReadableTextColor(st.themeOnAccent, btnBgColor)
        val stroke = 5.5f * s

        drawBrutalCard(c, RectF(stroke, stroke, w - stroke, h - stroke), corner, bg, border, stroke)

        val pad = 28f * s
        val tagTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = monoTf(context)
            textSize = 19f * s
            color = Color(ink).copy(alpha = 0.72f).toArgb()
        }
        val clockTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = displayTf(context); textSize = 64f * s; color = ink }

        drawEllipsizedText(c, "STUDY FOCUS TIMER", pad, h * 0.36f, w * 0.62f, tagTp)
        drawEllipsizedText(c, st.timerText, pad, h * 0.74f, w * 0.62f, clockTp)

        drawPill(
            c, w - pad - 80f * s, h / 2f,
            if (st.timerRunning) "PAUSE" else "FOCUS",
            monoTf(context), 22f * s, btnBgColor.toArgb(), btnTextInk, border, 4.4f * s, 26f * s, 14f * s, shadowOff = 5f * s
        )
    }

    // 15. Album Bookshelf (MINI_BOOKSHELF) — exact match with Dark Mode contrast guard
    private fun drawMiniBookshelf(
        context: Context, c: AndroidCanvas, w: Int, h: Int, corner: Float, s: Float, st: BounzeWidgetRenderState
    ) {
        val bg = st.themeBg.toArgb()
        val border = st.themeBorder.toArgb()
        val hdrInk = ensureReadableTextColor(st.themeInk, st.themeBg)
        val stroke = 5.5f * s

        drawBrutalCard(c, RectF(stroke, stroke, w - stroke, h - stroke), corner, bg, border, stroke)

        val pad = 26f * s
        val hdrTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = monoTf(context)
            textSize = 19f * s
            color = Color(hdrInk).copy(alpha = 0.76f).toArgb()
        }
        drawEllipsizedText(c, "ALBUM SHELF · QUICK PLAY", pad, pad + 24f * s, w - pad * 2f, hdrTp)

        val spines = st.shelfAlbums.take(4).ifEmpty { listOf("Vinyl", "Lo-Fi", "Synth", "Tape") }
        val gap = 14f * s
        val spineW = ((w - pad * 2f) - gap * (spines.size - 1)) / spines.size
        val top = pad + 48f * s
        val bottom = h - pad

        spines.forEachIndexed { idx, label ->
            val left = pad + idx * (spineW + gap)
            val rect = RectF(left, top, left + spineW, bottom - 4f * s)
            val tileColor = if (idx % 2 == 0) st.themeSurface else st.themeCardHighlight
            val tileInk = ensureReadableTextColor(st.themeInk, tileColor)
            drawBrutalCard(c, rect, 16f * s, tileColor.toArgb(), border, 4f * s, shadowOff = 4f * s)

            val numTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = monoTf(context)
                textSize = 15f * s
                color = Color(tileInk).copy(alpha = 0.68f).toArgb()
            }
            val spineTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = displayTf(context)
                textSize = 21f * s
                color = tileInk
            }
            drawEllipsizedText(c, "0${idx + 1}", rect.centerX(), rect.top + 32f * s, rect.width() - 12f * s, numTp, centered = true)
            drawEllipsizedText(c, label, rect.centerX(), rect.centerY() + 18f * s, rect.width() - 14f * s, spineTp, centered = true)
        }
    }
}

// =========================================================================
// SHARED 1-TO-1 INTERACTIVE GLANCE SHELL
// =========================================================================

private enum class WidgetHitLayout {
    BOTTOM_THREE_TRANSPORT,
    RIGHT_PLAY_BUTTON,
    IPOD_WHEEL_TALL,
    FULL_TOGGLE_PLAY,
    TIMER_RIGHT_TOGGLE,
    FOUR_SHELF_SPINES,
    OPEN_APP_ONLY
}

@Composable
private fun StudioSyncedGlanceBody(
    widgetId: String,
    hitLayout: WidgetHitLayout
) {
    val context = LocalContext.current
    val size = LocalSize.current
    val prefs = currentState<Preferences>()
    val state = readWidgetRenderState(prefs)
    val bmp = BounzeWidgetArtRenderer.renderWidgetBitmap(context, widgetId, state, size)

    val prevAction = actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "PREV"))
    val playAction = actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY"))
    val nextAction = actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "NEXT"))
    val timerAction = actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_TIMER"))
    val openApp = actionStartActivity<MainActivity>()

    Box(modifier = GlanceModifier.fillMaxSize()) {
        Image(
            provider = ImageProvider(bmp),
            contentDescription = widgetId,
            contentScale = ContentScale.FillBounds,
            modifier = GlanceModifier.fillMaxSize()
        )

        when (hitLayout) {
            WidgetHitLayout.BOTTOM_THREE_TRANSPORT -> {
                Column(modifier = GlanceModifier.fillMaxSize()) {
                    Box(modifier = GlanceModifier.fillMaxWidth().defaultWeight().clickable(openApp)) {}
                    Row(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                        Box(modifier = GlanceModifier.fillMaxHeight().defaultWeight().clickable(prevAction)) {}
                        Box(modifier = GlanceModifier.fillMaxHeight().defaultWeight().clickable(playAction)) {}
                        Box(modifier = GlanceModifier.fillMaxHeight().defaultWeight().clickable(nextAction)) {}
                    }
                }
            }
            WidgetHitLayout.RIGHT_PLAY_BUTTON -> {
                Row(modifier = GlanceModifier.fillMaxSize()) {
                    Box(modifier = GlanceModifier.fillMaxHeight().defaultWeight().clickable(openApp)) {}
                    Box(modifier = GlanceModifier.fillMaxHeight().defaultWeight().clickable(openApp)) {}
                    Box(modifier = GlanceModifier.fillMaxHeight().defaultWeight().clickable(playAction)) {}
                }
            }
            WidgetHitLayout.IPOD_WHEEL_TALL -> {
                Column(modifier = GlanceModifier.fillMaxSize()) {
                    Box(modifier = GlanceModifier.fillMaxWidth().defaultWeight().clickable(openApp)) {}
                    Row(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                        Box(modifier = GlanceModifier.fillMaxHeight().defaultWeight().clickable(prevAction)) {}
                        Box(modifier = GlanceModifier.fillMaxHeight().defaultWeight().clickable(playAction)) {}
                        Box(modifier = GlanceModifier.fillMaxHeight().defaultWeight().clickable(nextAction)) {}
                    }
                }
            }
            WidgetHitLayout.FULL_TOGGLE_PLAY -> {
                Column(modifier = GlanceModifier.fillMaxSize()) {
                    Box(modifier = GlanceModifier.fillMaxWidth().defaultWeight().clickable(openApp)) {}
                    Box(modifier = GlanceModifier.fillMaxWidth().defaultWeight().clickable(playAction)) {}
                }
            }
            WidgetHitLayout.TIMER_RIGHT_TOGGLE -> {
                Row(modifier = GlanceModifier.fillMaxSize()) {
                    Box(modifier = GlanceModifier.fillMaxHeight().defaultWeight().clickable(openApp)) {}
                    Box(modifier = GlanceModifier.fillMaxHeight().defaultWeight().clickable(timerAction)) {}
                }
            }
            WidgetHitLayout.FOUR_SHELF_SPINES -> {
                val albums = state.shelfAlbums.take(4).ifEmpty { listOf("Vinyl", "Lo-Fi", "Synth", "Tape") }
                Column(modifier = GlanceModifier.fillMaxSize()) {
                    Box(modifier = GlanceModifier.fillMaxWidth().defaultWeight().clickable(openApp)) {}
                    Row(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                        albums.forEach { album ->
                            val albumAction = actionRunCallback<WidgetControlActionCallback>(
                                actionParametersOf(
                                    WidgetControlActionCallback.KEY_CMD to "PLAY_ALBUM",
                                    WidgetControlActionCallback.KEY_ARG to album
                                )
                            )
                            Box(modifier = GlanceModifier.fillMaxHeight().defaultWeight().clickable(albumAction)) {}
                        }
                    }
                }
            }
            WidgetHitLayout.OPEN_APP_ONLY -> {
                Box(modifier = GlanceModifier.fillMaxSize().clickable(openApp)) {}
            }
        }
    }
}

// =========================================================================
// ALL 15 GLANCE APP WIDGETS & RECEIVERS
// =========================================================================

class NowPlayingGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent {
        StudioSyncedGlanceBody("NOW_PLAYING", WidgetHitLayout.BOTTOM_THREE_TRANSPORT)
    }
}

class StudioDeckProGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent {
        StudioSyncedGlanceBody("STUDIO_DECK_PRO", WidgetHitLayout.RIGHT_PLAY_BUTTON)
    }
}

class IpodClassicGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent {
        StudioSyncedGlanceBody("IPOD_CLASSIC", WidgetHitLayout.IPOD_WHEEL_TALL)
    }
}

class IpodMediumGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent {
        StudioSyncedGlanceBody("IPOD_MEDIUM", WidgetHitLayout.RIGHT_PLAY_BUTTON)
    }
}

class VinylRecordGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent {
        StudioSyncedGlanceBody("VINYL_RECORD", WidgetHitLayout.RIGHT_PLAY_BUTTON)
    }
}

class CompactVinylGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent {
        StudioSyncedGlanceBody("COMPACT_VINYL", WidgetHitLayout.FULL_TOGGLE_PLAY)
    }
}

class CassetteTapeGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent {
        StudioSyncedGlanceBody("CASSETTE_TAPE", WidgetHitLayout.FULL_TOGGLE_PLAY)
    }
}

class SpectrumBarsGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent {
        StudioSyncedGlanceBody("SPECTRUM_BARS", WidgetHitLayout.FULL_TOGGLE_PLAY)
    }
}

class Y2kWindowGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent {
        StudioSyncedGlanceBody("Y2K_WINDOW", WidgetHitLayout.FULL_TOGGLE_PLAY)
    }
}

class TechTelemetryGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent {
        StudioSyncedGlanceBody("TECH_TELEMETRY", WidgetHitLayout.FULL_TOGGLE_PLAY)
    }
}

class CandyBentoGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent {
        StudioSyncedGlanceBody("CANDY_BENTO", WidgetHitLayout.RIGHT_PLAY_BUTTON)
    }
}

class LyricsGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent {
        StudioSyncedGlanceBody("LIVE_LYRICS", WidgetHitLayout.OPEN_APP_ONLY)
    }
}

class LyricPosterGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent {
        StudioSyncedGlanceBody("LYRIC_POSTER", WidgetHitLayout.OPEN_APP_ONLY)
    }
}

class CompanionTimerGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent {
        StudioSyncedGlanceBody("COMPANION_TIMER", WidgetHitLayout.TIMER_RIGHT_TOGGLE)
    }
}

class MiniBookshelfGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent {
        StudioSyncedGlanceBody("MINI_BOOKSHELF", WidgetHitLayout.FOUR_SHELF_SPINES)
    }
}

class NowPlayingWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NowPlayingGlanceWidget()
}

class StudioDeckProWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = StudioDeckProGlanceWidget()
}

class IpodClassicWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = IpodClassicGlanceWidget()
}

class IpodMediumWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = IpodMediumGlanceWidget()
}

class VinylRecordWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = VinylRecordGlanceWidget()
}

class CompactVinylWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CompactVinylGlanceWidget()
}

class CassetteTapeWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CassetteTapeGlanceWidget()
}

class SpectrumBarsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SpectrumBarsGlanceWidget()
}

class Y2kWindowWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = Y2kWindowGlanceWidget()
}

class TechTelemetryWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TechTelemetryGlanceWidget()
}

class CandyBentoWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CandyBentoGlanceWidget()
}

class LyricsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LyricsGlanceWidget()
}

class LyricPosterWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LyricPosterGlanceWidget()
}

class CompanionTimerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CompanionTimerGlanceWidget()
}

class MiniBookshelfWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MiniBookshelfGlanceWidget()
}
