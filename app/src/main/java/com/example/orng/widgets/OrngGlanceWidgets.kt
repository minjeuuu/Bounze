package com.example.orng.widgets

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity
import com.example.ui.theme.OrngThemes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin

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
    val REVISION = intPreferencesKey("w_revision")
}

object WidgetSyncManager {
    private const val PREF_NAME = "orng_widget_bridge"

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

    private fun prepareWidgetCoverFile(
        context: Context,
        title: String,
        artist: String,
        artUri: String?
    ): String = runCatching {
        val outFile = File(context.cacheDir, "widget_cover_active.png")
        val size = 320
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bmp)
        var decoded: Bitmap? = null

        if (!artUri.isNullOrBlank()) {
            val rawBytes: ByteArray? = when {
                artUri.startsWith("http://") || artUri.startsWith("https://") -> {
                    runCatching {
                        val conn = (URL(artUri).openConnection() as? HttpURLConnection)
                        conn?.connectTimeout = 4000
                        conn?.readTimeout = 4000
                        conn?.setRequestProperty("User-Agent", "BounzeAudioStudio/2.5")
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
            val scaled = Bitmap.createScaledBitmap(decoded, size, size, true)
            canvas.drawBitmap(scaled, 0f, 0f, null)
            if (scaled !== decoded) scaled.recycle()
            decoded.recycle()
        } else {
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
            canvas.drawColor(bgCol)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentCol }
            canvas.drawRoundRect(RectF(26f, 26f, size - 26f, size - 26f), 32f, 32f, paint)
            val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.parseColor("#111111")
                style = Paint.Style.STROKE
                strokeWidth = 11f
            }
            canvas.drawRoundRect(RectF(26f, 26f, size - 26f, size - 26f), 32f, 32f, inkPaint)
            canvas.drawCircle(size / 2f, size / 2f, 64f, inkPaint)
            canvas.drawCircle(
                size / 2f,
                size / 2f,
                18f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#111111") }
            )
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
            lyricCurrent = sp.getString("lyric1", "Synced lyric lines highlight live right on your home screen.") ?: "Synced lyric lines highlight live right on your home screen.",
            lyricNext = sp.getString("lyric2", "") ?: "",
            buddyName = "",
            coins = 0,
            timerText = sp.getString("timer", "25:00") ?: "25:00",
            timerRunning = sp.getBoolean("timer_running", false),
            shelfAlbums = (sp.getString("albums", "") ?: "")
                .split("||").filter { it.isNotBlank() },
            themeId = sp.getString("themeId", "acid_lime_brutal") ?: "acid_lime_brutal",
            artUri = sp.getString("artPath", null),
            progressFrac = sp.getFloat("progress", 0f)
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

private data class WidgetPalette(
    val bg: Color,
    val surface: Color,
    val ink: Color,
    val accent: Color,
    val accent2: Color,
    val cardHighlight: Color
)

private fun readWidgetColors(prefs: Preferences): WidgetPalette {
    val p = OrngThemes.AcidLimeBrutal
    return WidgetPalette(
        bg = prefs[WidgetKeys.THEME_BG]?.let { Color(it) } ?: p.bg,
        surface = prefs[WidgetKeys.THEME_SURFACE]?.let { Color(it) } ?: p.surface,
        ink = prefs[WidgetKeys.THEME_INK]?.let { Color(it) } ?: p.ink,
        accent = prefs[WidgetKeys.THEME_ACCENT]?.let { Color(it) } ?: p.accent,
        accent2 = prefs[WidgetKeys.THEME_ACCENT2]?.let { Color(it) } ?: p.accent2,
        cardHighlight = p.cardHighlight
    )
}

// =========================================================================
// STUDIO-MATCHED HIGH-DPI GRAPHICS RENDERERS
// =========================================================================

private enum class WidgetTransportGlyph { PLAY, PAUSE, PREV, NEXT }

private fun renderStudioBoxBitmap(
    fillColor: Color,
    borderColor: Color,
    cornerRadius: Float = 36f,
    strokeWidth: Float = 7f,
    shadowOffset: Float = 0f,
    headerColor: Color? = null,
    headerRatio: Float = 0.24f
): Bitmap {
    val w = 640
    val h = 360
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(out)

    if (shadowOffset > 0f) {
        c.drawRoundRect(
            RectF(shadowOffset, shadowOffset, w.toFloat(), h.toFloat()),
            cornerRadius, cornerRadius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = borderColor.toArgb() }
        )
    }

    val face = RectF(strokeWidth * 0.5f, strokeWidth * 0.5f, w - shadowOffset - strokeWidth * 0.5f, h - shadowOffset - strokeWidth * 0.5f)
    c.drawRoundRect(face, cornerRadius, cornerRadius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillColor.toArgb() })

    if (headerColor != null) {
        val hdrH = face.height() * headerRatio
        c.drawRoundRect(RectF(face.left, face.top, face.right, face.top + hdrH), cornerRadius, cornerRadius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = headerColor.toArgb() })
        c.drawRect(RectF(face.left, face.top + hdrH * 0.5f, face.right, face.top + hdrH), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = headerColor.toArgb() })
        c.drawLine(face.left, face.top + hdrH, face.right, face.top + hdrH, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor.toArgb()
            this.strokeWidth = strokeWidth
        })
    }

    c.drawRoundRect(
        face, cornerRadius, cornerRadius,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor.toArgb()
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
        }
    )
    return out
}

private fun renderRoundedCoverBitmap(
    artPath: String?,
    borderColor: Color = Color(0xFF141218)
): Bitmap? {
    if (artPath.isNullOrBlank()) return null
    val f = File(artPath)
    if (!f.exists()) return null
    val src = runCatching { BitmapFactory.decodeFile(artPath) }.getOrNull() ?: return null
    val size = 220
    val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(out)
    val scaled = Bitmap.createScaledBitmap(src, size - 10, size - 10, true)
    if (scaled !== src) src.recycle()

    val rect = RectF(5f, 5f, size - 5f, size - 5f)
    val shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    val m = Matrix().apply { setTranslate(5f, 5f) }
    shader.setLocalMatrix(m)
    c.drawRoundRect(rect, 28f, 28f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader })
    c.drawRoundRect(rect, 28f, 28f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = borderColor.toArgb()
        style = Paint.Style.STROKE
        strokeWidth = 6f
    })
    scaled.recycle()
    return out
}

private fun renderStudioVinylBitmap(
    discColor: Color,
    labelColor: Color,
    spindleColor: Color,
    rotationDeg: Float = 0f,
    showGroove: Boolean = true
): Bitmap {
    val size = 240
    val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(out)
    val cx = size / 2f
    val cy = size / 2f
    val r = size * 0.46f

    c.save()
    c.rotate(rotationDeg, cx, cy)
    c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = discColor.toArgb() })
    if (showGroove) {
        c.drawCircle(cx, cy, r * 0.72f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(38, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        })
    }
    c.drawCircle(cx, cy, r * 0.44f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = labelColor.toArgb() })
    c.drawCircle(cx, cy, r * 0.14f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = spindleColor.toArgb() })
    c.restore()
    return out
}

private fun renderStudioWheelBitmap(
    borderColor: Color,
    centerFill: Color
): Bitmap {
    val size = 220
    val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(out)
    val cx = size / 2f
    val cy = size / 2f
    val r = size * 0.46f

    c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE })
    c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = borderColor.toArgb()
        style = Paint.Style.STROKE
        strokeWidth = 6f
    })
    val innerR = r * 0.38f
    c.drawCircle(cx, cy, innerR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = centerFill.toArgb() })
    c.drawCircle(cx, cy, innerR, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = borderColor.toArgb()
        style = Paint.Style.STROKE
        strokeWidth = 5f
    })
    return out
}

private fun renderStudioProgressBarBitmap(
    progressFrac: Float,
    fillColor: Color,
    trackColor: Color,
    borderColor: Color? = null
): Bitmap {
    val w = 480
    val h = 24
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(out)
    val rect = RectF(3f, 3f, w - 3f, h - 3f)
    val clamped = progressFrac.coerceIn(0.08f, 1f)
    c.drawRoundRect(rect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = trackColor.toArgb() })
    c.drawRoundRect(RectF(rect.left, rect.top, rect.left + rect.width() * clamped, rect.bottom), 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillColor.toArgb() })
    if (borderColor != null) {
        c.drawRoundRect(rect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor.toArgb()
            style = Paint.Style.STROKE
            strokeWidth = 4f
        })
    }
    return out
}

private fun renderStudioSpectrumBitmap(isPlaying: Boolean, revision: Int): Bitmap {
    val w = 480
    val h = 80
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(out)
    val heights = listOf(0.4f, 0.8f, 1.0f, 0.65f, 0.9f, 0.5f, 0.75f, 0.95f, 0.6f, 0.85f, 0.45f, 0.7f)
    val gap = 10f
    val bw = (w - gap * (heights.size - 1)) / heights.size
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    heights.forEachIndexed { idx, baseH ->
        val animated = if (isPlaying) {
            (baseH * (0.65f + 0.35f * abs(sin(revision * 0.8 + idx * 0.7)).toFloat())).coerceIn(0.22f, 1f)
        } else {
            baseH * 0.35f
        }
        p.color = if (idx % 2 == 0) Color(0xFFCCFF00).toArgb() else Color(0xFFFF9DE2).toArgb()
        val barH = h * animated
        c.drawRoundRect(RectF(idx * (bw + gap), h - barH, idx * (bw + gap) + bw, h.toFloat()), 8f, 8f, p)
    }
    return out
}

private fun renderGlyphBitmap(glyph: WidgetTransportGlyph, color: Color): Bitmap {
    val s = 64
    val out = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(out)
    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color.toArgb(); style = Paint.Style.FILL }
    val cx = s / 2f
    val cy = s / 2f
    when (glyph) {
        WidgetTransportGlyph.PLAY -> {
            val path = Path().apply { moveTo(cx - 10f, cy - 16f); lineTo(cx + 16f, cy); lineTo(cx - 10f, cy + 16f); close() }
            c.drawPath(path, p)
        }
        WidgetTransportGlyph.PAUSE -> {
            c.drawRoundRect(RectF(cx - 13f, cy - 15f, cx - 4f, cy + 15f), 3f, 3f, p)
            c.drawRoundRect(RectF(cx + 4f, cy - 15f, cx + 13f, cy + 15f), 3f, 3f, p)
        }
        WidgetTransportGlyph.PREV -> {
            c.drawRoundRect(RectF(cx - 18f, cy - 14f, cx - 12f, cy + 14f), 2f, 2f, p)
            val path = Path().apply { moveTo(cx - 10f, cy); lineTo(cx + 15f, cy - 15f); lineTo(cx + 15f, cy + 15f); close() }
            c.drawPath(path, p)
        }
        WidgetTransportGlyph.NEXT -> {
            c.drawRoundRect(RectF(cx + 12f, cy - 14f, cx + 18f, cy + 14f), 2f, 2f, p)
            val path = Path().apply { moveTo(cx + 10f, cy); lineTo(cx - 15f, cy - 15f); lineTo(cx - 15f, cy + 15f); close() }
            c.drawPath(path, p)
        }
    }
    return out
}

@Composable
private fun StudioBoxFrame(
    fillColor: Color,
    borderColor: Color,
    shadowOffset: Float = 0f,
    headerColor: Color? = null,
    headerRatio: Float = 0.24f,
    paddingDp: Dp = 10.dp,
    onClick: Action? = null,
    content: @Composable () -> Unit
) {
    val bmp = renderStudioBoxBitmap(
        fillColor = fillColor,
        borderColor = borderColor,
        shadowOffset = shadowOffset,
        headerColor = headerColor,
        headerRatio = headerRatio
    )
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .then(if (onClick != null) GlanceModifier.clickable(onClick) else GlanceModifier)
    ) {
        Image(
            provider = ImageProvider(bmp),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = GlanceModifier.fillMaxSize()
        )
        Column(
            modifier = GlanceModifier.fillMaxSize().padding(paddingDp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            content()
        }
    }
}

// =========================================================================
// 1. CREAM PILL DECK (Exact Match to Studio NOW_PLAYING)
// =========================================================================

class NowPlayingGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "Midnight Velvet"
            val artist = prefs[WidgetKeys.TRACK_ARTIST] ?: "Bounze Studio"
            val isPlaying = prefs[WidgetKeys.IS_PLAYING] ?: false
            val badge = prefs[WidgetKeys.TECH_BADGE] ?: "FLAC · 24-bit · 48 kHz"
            val coverBmp = renderRoundedCoverBitmap(prefs[WidgetKeys.TRACK_ART_PATH], Color(0xFF141218))

            val lilacBg = Color(0xFFCBB6FF)
            val creamCard = Color(0xFFF8F4E3)
            val ink = Color(0xFF141218)
            val subInk = Color(0xFF423D4E)
            val badgePurple = Color(0xFF6B4FE0)
            val acidLime = Color(0xFFCCFF00)

            StudioBoxFrame(
                fillColor = lilacBg,
                borderColor = ink,
                paddingDp = 10.dp,
                onClick = actionStartActivity<MainActivity>()
            ) {
                val innerBmp = renderStudioBoxBitmap(
                    fillColor = creamCard,
                    borderColor = ink,
                    cornerRadius = 32f,
                    strokeWidth = 7f,
                    shadowOffset = 12f
                )
                Box(modifier = GlanceModifier.fillMaxSize()) {
                    Image(
                        provider = ImageProvider(innerBmp),
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        modifier = GlanceModifier.fillMaxSize()
                    )
                    Column(
                        modifier = GlanceModifier
                            .fillMaxSize()
                            .padding(start = 12.dp, top = 10.dp, end = 16.dp, bottom = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            if (coverBmp != null) {
                                Image(
                                    provider = ImageProvider(coverBmp),
                                    contentDescription = title,
                                    contentScale = ContentScale.Fit,
                                    modifier = GlanceModifier.size(48.dp)
                                )
                                Spacer(GlanceModifier.width(10.dp))
                            }
                            Column(modifier = GlanceModifier.defaultWeight()) {
                                Text(title, maxLines = 1, style = TextStyle(color = ColorProvider(ink), fontSize = 14.sp, fontWeight = FontWeight.Bold))
                                Text(artist, maxLines = 1, style = TextStyle(color = ColorProvider(subInk), fontSize = 11.sp))
                                Text(badge, maxLines = 1, style = TextStyle(color = ColorProvider(badgePurple), fontSize = 9.sp, fontFamily = FontFamily.Monospace))
                            }
                        }
                        Spacer(GlanceModifier.height(8.dp))
                        Row(
                            modifier = GlanceModifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                provider = ImageProvider(renderGlyphBitmap(WidgetTransportGlyph.PREV, ink)),
                                contentDescription = "Previous",
                                modifier = GlanceModifier
                                    .size(26.dp)
                                    .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "PREV")))
                            )
                            Spacer(GlanceModifier.width(18.dp))
                            Box(
                                modifier = GlanceModifier
                                    .background(acidLime)
                                    .cornerRadius(99.dp)
                                    .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY")))
                                    .padding(horizontal = 16.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isPlaying) "PAUSE" else "PLAY",
                                    style = TextStyle(color = ColorProvider(ink), fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                )
                            }
                            Spacer(GlanceModifier.width(18.dp))
                            Image(
                                provider = ImageProvider(renderGlyphBitmap(WidgetTransportGlyph.NEXT, ink)),
                                contentDescription = "Next",
                                modifier = GlanceModifier
                                    .size(26.dp)
                                    .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "NEXT")))
                            )
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 2. STUDIO DECK PRO (Exact Match to Studio STUDIO_DECK_PRO)
// =========================================================================

class StudioDeckProGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "Midnight Velvet"
            val artist = prefs[WidgetKeys.TRACK_ARTIST] ?: "Bounze Studio"
            val isPlaying = prefs[WidgetKeys.IS_PLAYING] ?: false
            val badge = prefs[WidgetKeys.TECH_BADGE] ?: "FLAC · 24-bit · 48 kHz"
            val progressFrac = prefs[WidgetKeys.PROGRESS_FRAC] ?: 0.25f
            val coverBmp = renderRoundedCoverBitmap(prefs[WidgetKeys.TRACK_ART_PATH], Color(0xFFCCFF00))

            val obsidian = Color(0xFF14151C)
            val acidLime = Color(0xFFCCFF00)

            StudioBoxFrame(
                fillColor = obsidian,
                borderColor = acidLime,
                paddingDp = 12.dp,
                onClick = actionStartActivity<MainActivity>()
            ) {
                Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (coverBmp != null) {
                        Image(
                            provider = ImageProvider(coverBmp),
                            contentDescription = title,
                            contentScale = ContentScale.Fit,
                            modifier = GlanceModifier.size(50.dp)
                        )
                        Spacer(GlanceModifier.width(10.dp))
                    }
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(title, maxLines = 1, style = TextStyle(color = ColorProvider(Color.White), fontSize = 14.sp, fontWeight = FontWeight.Bold))
                        Text(artist, maxLines = 1, style = TextStyle(color = ColorProvider(Color(0xFFB4B8C8)), fontSize = 11.sp))
                        Text(badge, maxLines = 1, style = TextStyle(color = ColorProvider(acidLime), fontSize = 9.sp, fontFamily = FontFamily.Monospace))
                    }
                    Spacer(GlanceModifier.width(8.dp))
                    Box(
                        modifier = GlanceModifier
                            .size(38.dp)
                            .background(acidLime)
                            .cornerRadius(99.dp)
                            .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY"))),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(renderGlyphBitmap(if (isPlaying) WidgetTransportGlyph.PAUSE else WidgetTransportGlyph.PLAY, Color(0xFF111111))),
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            modifier = GlanceModifier.size(18.dp)
                        )
                    }
                }
                Spacer(GlanceModifier.height(10.dp))
                Image(
                    provider = ImageProvider(renderStudioProgressBarBitmap(progressFrac, acidLime, Color(0x29FFFFFF), null)),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = GlanceModifier.fillMaxWidth().height(6.dp)
                )
            }
        }
    }
}

// =========================================================================
// 3. CLICK-WHEEL TALL (Exact Match to Studio IPOD_CLASSIC)
// =========================================================================

class IpodClassicGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "Midnight Velvet"
            val artist = prefs[WidgetKeys.TRACK_ARTIST] ?: "Bounze Studio"
            val isPlaying = prefs[WidgetKeys.IS_PLAYING] ?: false

            val shell = Color(0xFFF3F4F8)
            val ink = Color(0xFF181A24)
            val lcdBg = Color(0xFFDCEBF7)
            val blueTag = Color(0xFF3300FF)
            val wheelBmp = renderStudioWheelBitmap(ink, Color(0xFFD8DDF0))

            StudioBoxFrame(
                fillColor = shell,
                borderColor = ink,
                paddingDp = 10.dp,
                onClick = actionStartActivity<MainActivity>()
            ) {
                Column(
                    modifier = GlanceModifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .background(ink)
                            .cornerRadius(10.dp)
                            .padding(2.dp)
                    ) {
                        Column(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .background(lcdBg)
                                .cornerRadius(8.dp)
                                .padding(8.dp)
                        ) {
                            Text("NOW PLAYING", style = TextStyle(color = ColorProvider(blueTag), fontSize = 8.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace))
                            Text(title, maxLines = 1, style = TextStyle(color = ColorProvider(ink), fontSize = 12.sp, fontWeight = FontWeight.Bold))
                            Text(artist, maxLines = 1, style = TextStyle(color = ColorProvider(Color(0xFF475166)), fontSize = 10.sp))
                        }
                    }
                    Spacer(GlanceModifier.height(10.dp))
                    Box(
                        modifier = GlanceModifier.size(104.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(wheelBmp),
                            contentDescription = "Click Wheel",
                            contentScale = ContentScale.Fit,
                            modifier = GlanceModifier.fillMaxSize()
                        )
                        Column(
                            modifier = GlanceModifier.fillMaxSize().padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("MENU", style = TextStyle(color = ColorProvider(ink), fontSize = 8.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace))
                            Spacer(GlanceModifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "PRV",
                                    modifier = GlanceModifier.padding(3.dp).clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "PREV"))),
                                    style = TextStyle(color = ColorProvider(ink), fontSize = 7.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                )
                                Box(
                                    modifier = GlanceModifier
                                        .size(34.dp)
                                        .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY"))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(if (isPlaying) "II" else "OK", style = TextStyle(color = ColorProvider(ink), fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace))
                                }
                                Text(
                                    text = "NXT",
                                    modifier = GlanceModifier.padding(3.dp).clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "NEXT"))),
                                    style = TextStyle(color = ColorProvider(ink), fontSize = 7.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                )
                            }
                            Spacer(GlanceModifier.height(4.dp))
                            Text(
                                text = if (isPlaying) "PAUSE" else "PLAY",
                                modifier = GlanceModifier.clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY"))),
                                style = TextStyle(color = ColorProvider(ink), fontSize = 7.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            )
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 4. CLICK-WHEEL WIDE (Exact Match to Studio IPOD_MEDIUM)
// =========================================================================

class IpodMediumGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "Midnight Velvet"
            val artist = prefs[WidgetKeys.TRACK_ARTIST] ?: "Bounze Studio"
            val isPlaying = prefs[WidgetKeys.IS_PLAYING] ?: false
            val coverBmp = renderRoundedCoverBitmap(prefs[WidgetKeys.TRACK_ART_PATH], Color(0xFF181526))

            val shell = Color(0xFFE7E2F7)
            val ink = Color(0xFF181526)
            val lcdBg = Color(0xFFFDFCF5)
            val wheelBmp = renderStudioWheelBitmap(ink, Color(0xFFCCFF00))

            StudioBoxFrame(
                fillColor = shell,
                borderColor = ink,
                paddingDp = 10.dp,
                onClick = actionStartActivity<MainActivity>()
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (coverBmp != null) {
                        Image(
                            provider = ImageProvider(coverBmp),
                            contentDescription = title,
                            contentScale = ContentScale.Fit,
                            modifier = GlanceModifier.size(56.dp)
                        )
                        Spacer(GlanceModifier.width(8.dp))
                    }
                    Column(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .background(ink)
                            .cornerRadius(12.dp)
                            .padding(1.8.dp)
                    ) {
                        Column(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .background(lcdBg)
                                .cornerRadius(10.dp)
                                .padding(9.dp)
                        ) {
                            Text("CLICK DECK", style = TextStyle(color = ColorProvider(Color(0xFF6B4FE0)), fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace))
                            Text(title, maxLines = 1, style = TextStyle(color = ColorProvider(ink), fontSize = 13.sp, fontWeight = FontWeight.Bold))
                            Text(artist, maxLines = 1, style = TextStyle(color = ColorProvider(Color(0xFF474259)), fontSize = 10.sp))
                        }
                    }
                    Spacer(GlanceModifier.width(8.dp))
                    Box(
                        modifier = GlanceModifier
                            .size(68.dp)
                            .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY"))),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(wheelBmp),
                            contentDescription = "Click Wheel",
                            contentScale = ContentScale.Fit,
                            modifier = GlanceModifier.fillMaxSize()
                        )
                        Image(
                            provider = ImageProvider(renderGlyphBitmap(if (isPlaying) WidgetTransportGlyph.PAUSE else WidgetTransportGlyph.PLAY, ink)),
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            modifier = GlanceModifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

// =========================================================================
// 5. TURNTABLE VINYL (Exact Match to Studio VINYL_RECORD)
// =========================================================================

class VinylRecordGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "Midnight Velvet"
            val artist = prefs[WidgetKeys.TRACK_ARTIST] ?: "Bounze Studio"
            val isPlaying = prefs[WidgetKeys.IS_PLAYING] ?: false
            val rev = prefs[WidgetKeys.REVISION] ?: 0
            val rotDeg = if (isPlaying) ((rev * 38f) % 360f) else 0f

            val deckCream = Color(0xFFFAF1E4)
            val ink = Color(0xFF1A1614)
            val coral = Color(0xFFFF6B57)
            val vinylBmp = renderStudioVinylBitmap(
                discColor = Color(0xFF1D1B1C),
                labelColor = coral,
                spindleColor = deckCream,
                rotationDeg = rotDeg,
                showGroove = true
            )

            StudioBoxFrame(
                fillColor = deckCream,
                borderColor = ink,
                paddingDp = 12.dp,
                onClick = actionStartActivity<MainActivity>()
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        provider = ImageProvider(vinylBmp),
                        contentDescription = "Vinyl Disc",
                        contentScale = ContentScale.Fit,
                        modifier = GlanceModifier
                            .size(72.dp)
                            .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY")))
                    )
                    Spacer(GlanceModifier.width(10.dp))
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text("33 RPM · VINYL DECK", style = TextStyle(color = ColorProvider(coral), fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace))
                        Spacer(GlanceModifier.height(2.dp))
                        Text(title, maxLines = 1, style = TextStyle(color = ColorProvider(ink), fontSize = 14.sp, fontWeight = FontWeight.Bold))
                        Text(artist, maxLines = 1, style = TextStyle(color = ColorProvider(Color(0xFF5A524C)), fontSize = 10.5.sp))
                    }
                    Spacer(GlanceModifier.width(8.dp))
                    Box(
                        modifier = GlanceModifier
                            .background(ink)
                            .cornerRadius(99.dp)
                            .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY")))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isPlaying) "STOP" else "SPIN",
                            style = TextStyle(color = ColorProvider(Color.White), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        )
                    }
                }
            }
        }
    }
}

// =========================================================================
// 6. SQUARE VINYL MINI (Exact Match to Studio COMPACT_VINYL)
// =========================================================================

class CompactVinylGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "Midnight Velvet"
            val isPlaying = prefs[WidgetKeys.IS_PLAYING] ?: false
            val rev = prefs[WidgetKeys.REVISION] ?: 0
            val rotDeg = if (isPlaying) ((rev * 38f) % 360f) else 0f

            val pinkSleeve = Color(0xFFFFD6EC)
            val ink = Color(0xFF1A1424)
            val vinylBmp = renderStudioVinylBitmap(
                discColor = Color(0xFF1B191E),
                labelColor = Color(0xFFC9B5FF),
                spindleColor = pinkSleeve,
                rotationDeg = rotDeg,
                showGroove = false
            )

            StudioBoxFrame(
                fillColor = pinkSleeve,
                borderColor = ink,
                paddingDp = 10.dp,
                onClick = actionStartActivity<MainActivity>()
            ) {
                Column(
                    modifier = GlanceModifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        provider = ImageProvider(vinylBmp),
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        modifier = GlanceModifier
                            .size(66.dp)
                            .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY")))
                    )
                    Spacer(GlanceModifier.height(6.dp))
                    Text(title, maxLines = 1, style = TextStyle(color = ColorProvider(ink), fontSize = 11.sp, fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

// =========================================================================
// 7. CASSETTE J-CARD (Exact Match to Studio CASSETTE_TAPE)
// =========================================================================

class CassetteTapeGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "Midnight Velvet"
            val isPlaying = prefs[WidgetKeys.IS_PLAYING] ?: false

            val peachShell = Color(0xFFFFB58A)
            val ink = Color(0xFF141218)
            val creamLabel = Color(0xFFFFFBF0)
            val acidLime = Color(0xFFCCFF00)

            StudioBoxFrame(
                fillColor = peachShell,
                borderColor = ink,
                paddingDp = 10.dp,
                onClick = actionStartActivity<MainActivity>()
            ) {
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .background(ink)
                        .cornerRadius(10.dp)
                        .padding(1.6.dp)
                ) {
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .background(creamLabel)
                            .cornerRadius(8.5.dp)
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(title, maxLines = 1, style = TextStyle(color = ColorProvider(ink), fontSize = 12.sp, fontWeight = FontWeight.Bold), modifier = GlanceModifier.defaultWeight())
                        Spacer(GlanceModifier.width(6.dp))
                        Box(
                            modifier = GlanceModifier
                                .background(acidLime)
                                .cornerRadius(99.dp)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("SIDE A", style = TextStyle(color = ColorProvider(ink), fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace))
                        }
                    }
                }
                Spacer(GlanceModifier.height(10.dp))
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY"))),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = GlanceModifier.size(28.dp).background(ink).cornerRadius(99.dp)) {}
                    Spacer(GlanceModifier.width(10.dp))
                    Box(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .height(18.dp)
                            .background(Color(0xFF282433))
                            .cornerRadius(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isPlaying) "PLAYING" else "PAUSED",
                            style = TextStyle(color = ColorProvider(acidLime), fontSize = 8.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        )
                    }
                    Spacer(GlanceModifier.width(10.dp))
                    Box(modifier = GlanceModifier.size(28.dp).background(ink).cornerRadius(99.dp)) {}
                }
            }
        }
    }
}

// =========================================================================
// 8. LIVE SPECTRUM DOCK (Exact Match to Studio SPECTRUM_BARS)
// =========================================================================

class SpectrumBarsGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "Midnight Velvet"
            val badge = prefs[WidgetKeys.TECH_BADGE] ?: "FLAC · 24-bit · 48 kHz"
            val isPlaying = prefs[WidgetKeys.IS_PLAYING] ?: false
            val rev = prefs[WidgetKeys.REVISION] ?: 0

            val darkBg = Color(0xFF11131A)
            val cyan = Color(0xFF7CD4FF)

            StudioBoxFrame(
                fillColor = darkBg,
                borderColor = cyan,
                paddingDp = 12.dp,
                onClick = actionStartActivity<MainActivity>()
            ) {
                Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(title, maxLines = 1, style = TextStyle(color = ColorProvider(Color.White), fontSize = 13.sp, fontWeight = FontWeight.Bold), modifier = GlanceModifier.defaultWeight())
                    Spacer(GlanceModifier.width(6.dp))
                    Box(
                        modifier = GlanceModifier
                            .background(cyan)
                            .cornerRadius(99.dp)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(badge.take(16), maxLines = 1, style = TextStyle(color = ColorProvider(Color(0xFF111111)), fontSize = 8.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace))
                    }
                }
                Spacer(GlanceModifier.height(10.dp))
                Image(
                    provider = ImageProvider(renderStudioSpectrumBitmap(isPlaying, rev)),
                    contentDescription = "Spectrum Bars",
                    contentScale = ContentScale.FillBounds,
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY")))
                )
            }
        }
    }
}

// =========================================================================
// 9. Y2K POP-UP WINDOW (Exact Match to Studio Y2K_WINDOW)
// =========================================================================

class Y2kWindowGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "Midnight Velvet"
            val artist = prefs[WidgetKeys.TRACK_ARTIST] ?: "Bounze Studio"
            val progressFrac = prefs[WidgetKeys.PROGRESS_FRAC] ?: 0.35f

            val deepPlum = Color(0xFF422258)
            val creamBody = Color(0xFFFAF9EC)
            val headerLilac = Color(0xFFCBAEE9)
            val barPink = Color(0xFFEC72B6)

            StudioBoxFrame(
                fillColor = creamBody,
                borderColor = deepPlum,
                headerColor = headerLilac,
                headerRatio = 0.25f,
                paddingDp = 10.dp,
                onClick = actionStartActivity<MainActivity>()
            ) {
                Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("III  PLAYER.EXE", style = TextStyle(color = ColorProvider(deepPlum), fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace))
                    Spacer(GlanceModifier.defaultWeight())
                    Text("_  []  X", style = TextStyle(color = ColorProvider(deepPlum), fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace))
                }
                Spacer(GlanceModifier.height(10.dp))
                Text("$title — $artist", maxLines = 1, style = TextStyle(color = ColorProvider(deepPlum), fontSize = 12.5.sp, fontWeight = FontWeight.Bold))
                Spacer(GlanceModifier.height(8.dp))
                Image(
                    provider = ImageProvider(renderStudioProgressBarBitmap(progressFrac, barPink, Color.White, deepPlum)),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY")))
                )
            }
        }
    }
}

// =========================================================================
// 10. SECTOR TECH HUD (Exact Match to Studio TECH_TELEMETRY)
// =========================================================================

class TechTelemetryGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "MIDNIGHT VELVET"
            val badge = prefs[WidgetKeys.TECH_BADGE] ?: "FLAC · 24-bit · 48 kHz"
            val isPlaying = prefs[WidgetKeys.IS_PLAYING] ?: false

            val obsidian = Color(0xFF0E0F12)
            val signalLime = Color(0xFFD6FF33)
            val paper = Color(0xFFF3F4F6)

            StudioBoxFrame(
                fillColor = obsidian,
                borderColor = signalLime,
                paddingDp = 12.dp,
                onClick = actionStartActivity<MainActivity>()
            ) {
                Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = GlanceModifier
                            .background(signalLime)
                            .cornerRadius(99.dp)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("SECTOR // 01", style = TextStyle(color = ColorProvider(obsidian), fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace))
                    }
                    Spacer(GlanceModifier.defaultWeight())
                    Text(badge, maxLines = 1, style = TextStyle(color = ColorProvider(signalLime), fontSize = 8.5.sp, fontFamily = FontFamily.Monospace))
                }
                Spacer(GlanceModifier.height(6.dp))
                Text(title.uppercase(Locale.US), maxLines = 1, style = TextStyle(color = ColorProvider(paper), fontSize = 14.sp, fontWeight = FontWeight.Bold))
                Spacer(GlanceModifier.height(8.dp))
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .background(signalLime)
                        .cornerRadius(6.dp)
                        .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY")))
                        .padding(vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isPlaying) "HOLD // PAUSE" else "ENGAGE // PLAY",
                        style = TextStyle(color = ColorProvider(obsidian), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    )
                }
            }
        }
    }
}

// =========================================================================
// 11. ACID LIME BENTO (Exact Match to Studio CANDY_BENTO)
// =========================================================================

class CandyBentoGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "Midnight Velvet"
            val isPlaying = prefs[WidgetKeys.IS_PLAYING] ?: false

            val outerCream = Color(0xFFFFFBF2)
            val lavender = Color(0xFFC9B5FF)
            val acidLime = Color(0xFFCCFF00)
            val ink = Color(0xFF141218)

            StudioBoxFrame(
                fillColor = outerCream,
                borderColor = ink,
                paddingDp = 8.dp,
                onClick = actionStartActivity<MainActivity>()
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .fillMaxHeight()
                            .background(ink)
                            .cornerRadius(12.dp)
                            .padding(1.8.dp)
                    ) {
                        Column(
                            modifier = GlanceModifier
                                .fillMaxSize()
                                .background(lavender)
                                .cornerRadius(10.dp)
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("BENTO AUDIO", style = TextStyle(color = ColorProvider(ink), fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace))
                            Spacer(GlanceModifier.height(2.dp))
                            Text(title, maxLines = 1, style = TextStyle(color = ColorProvider(ink), fontSize = 13.5.sp, fontWeight = FontWeight.Bold))
                        }
                    }
                    Spacer(GlanceModifier.width(8.dp))
                    Box(
                        modifier = GlanceModifier
                            .width(84.dp)
                            .fillMaxHeight()
                            .background(ink)
                            .cornerRadius(12.dp)
                            .padding(1.8.dp)
                            .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY")))
                    ) {
                        Box(
                            modifier = GlanceModifier
                                .fillMaxSize()
                                .background(acidLime)
                                .cornerRadius(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isPlaying) "PAUSE" else "PLAY",
                                style = TextStyle(color = ColorProvider(ink), fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            )
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 12. LIVE SYNCED LYRICS (Exact Match to Studio LIVE_LYRICS)
// =========================================================================

class LyricsGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val colors = readWidgetColors(prefs)
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "Midnight Velvet"
            val cur = prefs[WidgetKeys.LYRIC_CURRENT] ?: "Synced lyric lines highlight live right on your home screen."
            val next = prefs[WidgetKeys.LYRIC_NEXT] ?: ""

            StudioBoxFrame(
                fillColor = colors.bg,
                borderColor = colors.ink,
                paddingDp = 12.dp,
                onClick = actionStartActivity<MainActivity>()
            ) {
                Text(
                    text = "LYRICS · $title",
                    maxLines = 1,
                    style = TextStyle(color = ColorProvider(colors.accent), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                )
                Spacer(GlanceModifier.height(6.dp))
                Column(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .background(colors.ink)
                        .cornerRadius(12.dp)
                        .padding(1.5.dp)
                ) {
                    Column(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .background(colors.surface)
                            .cornerRadius(10.5.dp)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = cur,
                            maxLines = 2,
                            style = TextStyle(color = ColorProvider(colors.ink), fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                        )
                        if (next.isNotBlank()) {
                            Spacer(GlanceModifier.height(3.dp))
                            Text(
                                text = next,
                                maxLines = 1,
                                style = TextStyle(color = ColorProvider(colors.ink.copy(alpha = 0.62f)), fontSize = 11.sp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 13. ZINE LYRIC POSTER (Exact Match to Studio LYRIC_POSTER)
// =========================================================================

class LyricPosterGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "Midnight Velvet"
            val artist = prefs[WidgetKeys.TRACK_ARTIST] ?: "Bounze Studio"
            val cur = prefs[WidgetKeys.LYRIC_CURRENT] ?: "Every beat hits different in hi-fi."

            val pinkBg = Color(0xFFFF9DE2)
            val ink = Color(0xFF141218)
            val acidLime = Color(0xFFCCFF00)

            StudioBoxFrame(
                fillColor = pinkBg,
                borderColor = ink,
                paddingDp = 12.dp,
                onClick = actionStartActivity<MainActivity>()
            ) {
                Box(
                    modifier = GlanceModifier
                        .background(acidLime)
                        .cornerRadius(99.dp)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("LYRIC ZINE", style = TextStyle(color = ColorProvider(ink), fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace))
                }
                Spacer(GlanceModifier.height(6.dp))
                Text(
                    text = "“$cur”",
                    maxLines = 2,
                    style = TextStyle(color = ColorProvider(ink), fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                )
                Spacer(GlanceModifier.height(4.dp))
                Text(
                    text = "— $artist · $title",
                    maxLines = 1,
                    style = TextStyle(color = ColorProvider(Color(0xFF282433)), fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                )
            }
        }
    }
}

// =========================================================================
// 14. STUDY FOCUS TIMER (Exact Match to Studio COMPANION_TIMER)
// =========================================================================

class CompanionTimerGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val colors = readWidgetColors(prefs)
            val timer = prefs[WidgetKeys.TIMER_TEXT] ?: "25:00"
            val timerRunning = prefs[WidgetKeys.TIMER_RUNNING] ?: false

            StudioBoxFrame(
                fillColor = colors.bg,
                borderColor = colors.ink,
                paddingDp = 12.dp,
                onClick = actionStartActivity<MainActivity>()
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = "STUDY FOCUS TIMER",
                            style = TextStyle(color = ColorProvider(colors.ink.copy(alpha = 0.65f)), fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        )
                        Text(
                            text = timer,
                            style = TextStyle(color = ColorProvider(colors.ink), fontSize = 26.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        )
                    }
                    Box(
                        modifier = GlanceModifier
                            .background(colors.accent)
                            .cornerRadius(99.dp)
                            .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_TIMER")))
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (timerRunning) "PAUSE" else "FOCUS",
                            style = TextStyle(color = ColorProvider(Color(0xFF111111)), fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        )
                    }
                }
            }
        }
    }
}

// =========================================================================
// 15. ALBUM BOOKSHELF (Exact Match to Studio MINI_BOOKSHELF)
// =========================================================================

class MiniBookshelfGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val colors = readWidgetColors(prefs)
            val raw = prefs[WidgetKeys.SHELF_ALBUMS] ?: ""
            val albums = raw.split("||").filter { it.isNotBlank() }.take(4)
                .ifEmpty { listOf("Vinyl", "Lo-Fi", "Synth", "Tape") }

            StudioBoxFrame(
                fillColor = colors.bg,
                borderColor = colors.ink,
                paddingDp = 12.dp
            ) {
                Text(
                    text = "ALBUM SHELF · QUICK PLAY",
                    style = TextStyle(color = ColorProvider(colors.ink.copy(alpha = 0.72f)), fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                )
                Spacer(GlanceModifier.height(8.dp))
                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    albums.forEachIndexed { idx, album ->
                        val spineBg = if (idx % 2 == 0) colors.surface else colors.cardHighlight
                        Box(
                            modifier = GlanceModifier
                                .defaultWeight()
                                .height(46.dp)
                                .background(colors.ink)
                                .cornerRadius(8.dp)
                                .padding(1.5.dp)
                                .clickable(
                                    actionRunCallback<WidgetControlActionCallback>(
                                        actionParametersOf(
                                            WidgetControlActionCallback.KEY_CMD to "PLAY_ALBUM",
                                            WidgetControlActionCallback.KEY_ARG to album
                                        )
                                    )
                                )
                        ) {
                            Box(
                                modifier = GlanceModifier
                                    .fillMaxSize()
                                    .background(spineBg)
                                    .cornerRadius(6.5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = album.take(8),
                                    maxLines = 1,
                                    style = TextStyle(color = ColorProvider(Color(0xFF141218)), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                        if (idx < albums.lastIndex) Spacer(GlanceModifier.width(6.dp))
                    }
                }
            }
        }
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
