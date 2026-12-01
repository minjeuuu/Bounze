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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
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
            IpodClassicGlanceWidget::class.java to IpodClassicGlanceWidget(),
            IpodMediumGlanceWidget::class.java to IpodMediumGlanceWidget(),
            VinylRecordGlanceWidget::class.java to VinylRecordGlanceWidget(),
            CompactVinylGlanceWidget::class.java to CompactVinylGlanceWidget(),
            Y2kWindowGlanceWidget::class.java to Y2kWindowGlanceWidget(),
            TechTelemetryGlanceWidget::class.java to TechTelemetryGlanceWidget(),
            CandyBentoGlanceWidget::class.java to CandyBentoGlanceWidget(),
            CompanionTimerGlanceWidget::class.java to CompanionTimerGlanceWidget(),
            MiniBookshelfGlanceWidget::class.java to MiniBookshelfGlanceWidget(),
            LyricsGlanceWidget::class.java to LyricsGlanceWidget()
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
            techBadge = sp.getString("badge", "FLAC · 24-BIT · 48 KHZ") ?: "FLAC · 24-BIT · 48 KHZ",
            lyricCurrent = sp.getString("lyric1", "Tap to open synced lyrics") ?: "Tap to open synced lyrics",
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
            IpodClassicGlanceWidget(),
            IpodMediumGlanceWidget(),
            VinylRecordGlanceWidget(),
            CompactVinylGlanceWidget(),
            Y2kWindowGlanceWidget(),
            TechTelemetryGlanceWidget(),
            CandyBentoGlanceWidget()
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
    val accent2: Color
)

private fun readWidgetColors(prefs: Preferences): WidgetPalette {
    val p = OrngThemes.AcidLimeBrutal
    return WidgetPalette(
        bg = prefs[WidgetKeys.THEME_BG]?.let { Color(it) } ?: p.bg,
        surface = prefs[WidgetKeys.THEME_SURFACE]?.let { Color(it) } ?: p.surface,
        ink = prefs[WidgetKeys.THEME_INK]?.let { Color(it) } ?: p.ink,
        accent = prefs[WidgetKeys.THEME_ACCENT]?.let { Color(it) } ?: p.accent,
        accent2 = prefs[WidgetKeys.THEME_ACCENT2]?.let { Color(it) } ?: p.accent2
    )
}

// =========================================================================
// HIGH-DPI PROCEDURAL NEO-BRUTALIST HARDWARE & GRAPHICS RENDERERS
// =========================================================================

private enum class WidgetTransportGlyph { PLAY, PAUSE, PREV, NEXT }

private fun renderFramedCoverBitmap(
    artPath: String?,
    borderArgb: Int = android.graphics.Color.parseColor("#111111")
): Bitmap? {
    if (artPath.isNullOrBlank()) return null
    val f = File(artPath)
    if (!f.exists()) return null
    val src = runCatching { BitmapFactory.decodeFile(artPath) }.getOrNull() ?: return null
    val size = 260
    val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(out)
    val scaled = Bitmap.createScaledBitmap(src, size - 18, size - 18, true)
    if (scaled !== src) src.recycle()

    c.drawRoundRect(
        RectF(14f, 14f, size.toFloat(), size.toFloat()),
        28f, 28f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = borderArgb }
    )

    val artRect = RectF(4f, 4f, (size - 14).toFloat(), (size - 14).toFloat())
    val shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    val matrix = Matrix().apply { setTranslate(4f, 4f) }
    shader.setLocalMatrix(matrix)
    c.drawRoundRect(artRect, 26f, 26f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader })

    c.drawRoundRect(
        artRect, 26f, 26f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderArgb
            style = Paint.Style.STROKE
            strokeWidth = 8f
        }
    )
    scaled.recycle()
    return out
}

/**
 * Renders a crisp Swiss / Neo-Brutalist live progress bar with architectural ticks & chunky playhead.
 */
private fun renderBrutalProgressBarBitmap(
    progressFrac: Float,
    fillColor: Color,
    trackColor: Color,
    borderColor: Color = Color(0xFF111111)
): Bitmap {
    val w = 480
    val h = 24
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(out)
    val clamped = progressFrac.coerceIn(0f, 1f)
    val rect = RectF(3f, 3f, w - 3f, h - 3f)

    c.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = trackColor.toArgb() })

    val fillW = (rect.width() * clamped).coerceAtLeast(10f)
    c.drawRoundRect(
        RectF(rect.left, rect.top, rect.left + fillW, rect.bottom),
        7f, 7f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillColor.toArgb() }
    )

    // Subtle Swiss quarter ticks
    val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = borderColor.copy(alpha = 0.28f).toArgb()
        strokeWidth = 2.5f
    }
    for (i in 1..3) {
        val tx = rect.left + rect.width() * (i / 4f)
        c.drawLine(tx, rect.top + 4f, tx, rect.bottom - 4f, tickPaint)
    }

    // Playhead cap
    val headX = (rect.left + fillW).coerceIn(rect.left + 6f, rect.right - 6f)
    c.drawRect(
        RectF(headX - 4f, rect.top, headX + 4f, rect.bottom),
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = borderColor.toArgb() }
    )

    // Outer ink frame
    c.drawRoundRect(
        rect, 8f, 8f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor.toArgb()
            style = Paint.Style.STROKE
            strokeWidth = 4.5f
        }
    )
    return out
}

/**
 * Renders a Braun / Swiss precision radial Focus Timer dial (replaces cartoon mascot).
 */
private fun renderFocusTimerDialBitmap(
    isRunning: Boolean,
    accentColor: Color
): Bitmap {
    val s = 148
    val out = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(out)
    val cx = s * 0.5f
    val cy = s * 0.5f
    val r = s * 0.41f
    val ink = android.graphics.Color.parseColor("#111111")

    // Offset shadow
    c.drawCircle(cx + 5f, cy + 5f, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink })
    // Dial face
    c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#14151D") })
    c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ink
        style = Paint.Style.STROKE
        strokeWidth = 6f
    })

    // 12 precision minute ticks
    val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(140, 255, 255, 255)
        strokeWidth = 3.5f
        strokeCap = Paint.Cap.ROUND
    }
    for (i in 0 until 12) {
        val a = (i * 30.0) * (PI / 180.0)
        val inner = if (i % 3 == 0) r * 0.68f else r * 0.78f
        c.drawLine(
            (cx + cos(a) * inner).toFloat(),
            (cy + sin(a) * inner).toFloat(),
            (cx + cos(a) * (r * 0.88f)).toFloat(),
            (cy + sin(a) * (r * 0.88f)).toFloat(),
            tickPaint
        )
    }

    // Active progress arc
    val arcRect = RectF(cx - r * 0.54f, cy - r * 0.54f, cx + r * 0.54f, cy + r * 0.54f)
    c.drawArc(
        arcRect,
        -90f,
        if (isRunning) 250f else 110f,
        false,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor.toArgb()
            style = Paint.Style.STROKE
            strokeWidth = 10f
            strokeCap = Paint.Cap.ROUND
        }
    )

    // Center indicator dot
    c.drawCircle(cx, cy, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isRunning) android.graphics.Color.parseColor("#CCFF00") else android.graphics.Color.parseColor("#FF6B57")
    })
    return out
}

private fun renderVinylDiscBitmap(
    artPath: String?,
    labelFallbackArgb: Int,
    rotationDeg: Float = 0f,
    isPlaying: Boolean = false,
    showTonearm: Boolean = true
): Bitmap {
    val size = 300
    val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(out)
    val cx = size * 0.47f
    val cy = size * 0.51f
    val outerR = size * 0.43f

    c.drawCircle(cx + 8f, cy + 8f, outerR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#111111") })

    c.save()
    c.rotate(rotationDeg, cx, cy)

    c.drawCircle(cx, cy, outerR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#242630") })
    val strobePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isPlaying) android.graphics.Color.parseColor("#CCFF00") else android.graphics.Color.parseColor("#6E7385")
    }
    for (d in 0 until 24) {
        val a = (d * 15f) * (PI / 180.0)
        c.drawCircle(
            (cx + cos(a) * (outerR * 0.965f)).toFloat(),
            (cy + sin(a) * (outerR * 0.965f)).toFloat(),
            3f,
            strobePaint
        )
    }

    c.drawCircle(cx, cy, outerR * 0.92f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#121216") })

    val groovePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#2F303C")
        style = Paint.Style.STROKE
        strokeWidth = 2.2f
    }
    for (i in 1..9) {
        c.drawCircle(cx, cy, outerR * (0.44f + i * 0.048f), groovePaint)
    }

    val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(62, 255, 255, 255)
        style = Paint.Style.STROKE
        strokeWidth = 16f
    }
    val sheenOval = RectF(cx - outerR * 0.72f, cy - outerR * 0.72f, cx + outerR * 0.72f, cy + outerR * 0.72f)
    c.drawArc(sheenOval, -48f, 38f, false, sheenPaint)
    c.drawArc(sheenOval, 132f, 38f, false, sheenPaint)

    val labelR = outerR * 0.42f
    val src = if (!artPath.isNullOrBlank() && File(artPath).exists()) {
        runCatching { BitmapFactory.decodeFile(artPath) }.getOrNull()
    } else null
    if (src != null) {
        val lblSize = (labelR * 2f).toInt().coerceAtLeast(32)
        val scaled = Bitmap.createScaledBitmap(src, lblSize, lblSize, true)
        if (scaled !== src) src.recycle()
        val shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        val m = Matrix().apply { setTranslate(cx - labelR, cy - labelR) }
        shader.setLocalMatrix(m)
        c.drawCircle(cx, cy, labelR, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader })
        scaled.recycle()
    } else {
        c.drawCircle(cx, cy, labelR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = labelFallbackArgb })
    }

    c.drawCircle(cx, cy, labelR, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#111111")
        style = Paint.Style.STROKE
        strokeWidth = 5.5f
    })
    c.drawCircle(cx, cy, outerR * 0.11f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#FAF1E4") })
    c.drawCircle(cx, cy, outerR * 0.11f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#111111")
        style = Paint.Style.STROKE
        strokeWidth = 4.5f
    })

    c.drawCircle(cx, cy, outerR, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#111111")
        style = Paint.Style.STROKE
        strokeWidth = 6.5f
    })
    c.restore()

    if (showTonearm) {
        val pivotX = size * 0.89f
        val pivotY = size * 0.16f
        val armAngle = if (isPlaying) 24f else 4f
        c.drawCircle(pivotX, pivotY, 19f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#111111") })
        c.drawCircle(pivotX, pivotY, 9f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#CCFF00") })

        c.save()
        c.rotate(armAngle, pivotX, pivotY)

        val cwRect = RectF(pivotX - 9f, pivotY - 30f, pivotX + 9f, pivotY - 10f)
        c.drawRoundRect(cwRect, 4f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#2A2D3A") })
        c.drawRoundRect(cwRect, 4f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#111111")
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
        })

        val armPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#F5F2E8")
            style = Paint.Style.STROKE
            strokeWidth = 9f
            strokeCap = Paint.Cap.ROUND
        }
        val armOutline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#111111")
            style = Paint.Style.STROKE
            strokeWidth = 14f
            strokeCap = Paint.Cap.ROUND
        }
        val elbowX = pivotX - size * 0.05f
        val elbowY = pivotY + size * 0.44f
        val tipX = pivotX - size * 0.19f
        val tipY = pivotY + size * 0.64f
        c.drawLine(pivotX, pivotY, elbowX, elbowY, armOutline)
        c.drawLine(elbowX, elbowY, tipX, tipY, armOutline)
        c.drawLine(pivotX, pivotY, elbowX, elbowY, armPaint)
        c.drawLine(elbowX, elbowY, tipX, tipY, armPaint)

        val headRect = RectF(tipX - 13f, tipY - 8f, tipX + 13f, tipY + 11f)
        c.drawRoundRect(headRect, 5f, 5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#FF4D9E") })
        c.drawRoundRect(headRect, 5f, 5f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#111111")
            style = Paint.Style.STROKE
            strokeWidth = 4f
        })
        c.restore()
    }
    return out
}

private fun renderSleeveWithPeekingVinylBitmap(
    artPath: String?,
    rotationDeg: Float,
    isPlaying: Boolean
): Bitmap {
    val w = 320
    val h = 240
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(out)

    val disc = renderVinylDiscBitmap(
        artPath = artPath,
        labelFallbackArgb = android.graphics.Color.parseColor("#FF9DE2"),
        rotationDeg = rotationDeg,
        isPlaying = isPlaying,
        showTonearm = false
    )
    val discScaled = Bitmap.createScaledBitmap(disc, 200, 200, true)
    disc.recycle()
    c.drawBitmap(discScaled, 114f, 20f, null)
    discScaled.recycle()

    val cover = renderFramedCoverBitmap(artPath)
    if (cover != null) {
        val covScaled = Bitmap.createScaledBitmap(cover, 212, 212, true)
        cover.recycle()
        c.drawBitmap(covScaled, 8f, 14f, null)
        covScaled.recycle()
    } else {
        val rect = RectF(10f, 16f, 210f, 216f)
        c.drawRoundRect(RectF(18f, 24f, 218f, 224f), 22f, 22f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#111111") })
        c.drawRoundRect(rect, 22f, 22f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#CCFF00") })
        c.drawRoundRect(rect, 22f, 22f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#111111")
            style = Paint.Style.STROKE
            strokeWidth = 7f
        })
    }
    return out
}

private fun renderIpodWheelBitmap(centerColorArgb: Int): Bitmap {
    val size = 240
    val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(out)
    val cx = size / 2f
    val cy = size / 2f
    val r = size * 0.45f

    c.drawCircle(cx + 6f, cy + 6f, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#111111") })
    c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#FFFFFF") })
    c.drawCircle(cx, cy, r * 0.88f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(18, 17, 17, 17)
        style = Paint.Style.STROKE
        strokeWidth = 4f
    })
    c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#111111")
        style = Paint.Style.STROKE
        strokeWidth = 7f
    })
    val innerR = r * 0.37f
    c.drawCircle(cx, cy, innerR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = centerColorArgb })
    c.drawCircle(cx, cy, innerR, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#111111")
        style = Paint.Style.STROKE
        strokeWidth = 6f
    })
    return out
}

private fun renderLiveEqBitmap(
    isPlaying: Boolean,
    revision: Int,
    activeColor: Color,
    peakColor: Color,
    idleColor: Color
): Bitmap {
    val w = 448
    val h = 44
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(out)
    val bars = 16
    val gap = 7f
    val bw = (w - gap * (bars - 1)) / bars
    val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val peakPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = peakColor.toArgb() }
    val segCount = 5
    val segGap = 2.5f
    val segH = (h - segGap * (segCount - 1)) / segCount

    for (i in 0 until bars) {
        val x = i * (bw + gap)
        val level = if (isPlaying) {
            val wave = abs(sin(revision * 0.92 + i * 0.58)).toFloat()
            val harmonic = abs(cos(revision * 0.41 + i * 0.31)).toFloat()
            (0.22f + wave * 0.56f + harmonic * 0.20f).coerceIn(0.20f, 0.98f)
        } else {
            0.16f
        }
        val activeSegs = if (isPlaying) (level * segCount).toInt().coerceIn(1, segCount) else 1
        for (s in 0 until segCount) {
            val top = h - (s + 1) * segH - s * segGap
            barPaint.color = if (s < activeSegs && isPlaying) {
                if (s == segCount - 1) peakColor.toArgb() else activeColor.toArgb()
            } else {
                idleColor.toArgb()
            }
            c.drawRoundRect(RectF(x, top, x + bw, top + segH), 3.5f, 3.5f, barPaint)
        }
        if (isPlaying && activeSegs < segCount) {
            val capY = (h - (activeSegs + 1) * segH - activeSegs * segGap + 1.5f).coerceAtLeast(1f)
            c.drawRoundRect(RectF(x, capY, x + bw, capY + 4f), 2f, 2f, peakPaint)
        }
    }
    return out
}

private fun renderBrutalButtonBitmap(
    faceColor: Color,
    borderColor: Color = Color(0xFF111111),
    glyph: WidgetTransportGlyph? = null,
    glyphColor: Color = Color(0xFF111111),
    cornerRadius: Float = 26f
): Bitmap {
    val w = if (glyph != null) 140 else 240
    val h = 92
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(out)
    val shadow = 8f
    c.drawRoundRect(
        RectF(shadow, shadow, w.toFloat(), h.toFloat()),
        cornerRadius, cornerRadius,
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = borderColor.toArgb() }
    )
    val face = RectF(3f, 3f, w - shadow, h - shadow)
    c.drawRoundRect(face, cornerRadius, cornerRadius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = faceColor.toArgb() })
    c.drawRoundRect(
        face, cornerRadius, cornerRadius,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor.toArgb()
            style = Paint.Style.STROKE
            strokeWidth = 6.5f
        }
    )

    if (glyph != null) {
        val cx = face.centerX()
        val cy = face.centerY()
        val gPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = glyphColor.toArgb()
            style = Paint.Style.FILL
        }
        when (glyph) {
            WidgetTransportGlyph.PLAY -> {
                val p = Path().apply {
                    moveTo(cx - 12f, cy - 18f)
                    lineTo(cx + 18f, cy)
                    lineTo(cx - 12f, cy + 18f)
                    close()
                }
                c.drawPath(p, gPaint)
            }
            WidgetTransportGlyph.PAUSE -> {
                c.drawRoundRect(RectF(cx - 15f, cy - 17f, cx - 4f, cy + 17f), 3f, 3f, gPaint)
                c.drawRoundRect(RectF(cx + 4f, cy - 17f, cx + 15f, cy + 17f), 3f, 3f, gPaint)
            }
            WidgetTransportGlyph.PREV -> {
                c.drawRoundRect(RectF(cx - 20f, cy - 15f, cx - 13f, cy + 15f), 2f, 2f, gPaint)
                val p = Path().apply {
                    moveTo(cx - 11f, cy)
                    lineTo(cx + 16f, cy - 16f)
                    lineTo(cx + 16f, cy + 16f)
                    close()
                }
                c.drawPath(p, gPaint)
            }
            WidgetTransportGlyph.NEXT -> {
                c.drawRoundRect(RectF(cx + 13f, cy - 15f, cx + 20f, cy + 15f), 2f, 2f, gPaint)
                val p = Path().apply {
                    moveTo(cx + 11f, cy)
                    lineTo(cx - 16f, cy - 16f)
                    lineTo(cx - 16f, cy + 16f)
                    close()
                }
                c.drawPath(p, gPaint)
            }
        }
    }
    return out
}

private fun renderBrutalCardBackdrop(
    faceColor: Color,
    borderColor: Color = Color(0xFF111111),
    dotPattern: Boolean = true,
    headerColor: Color? = null,
    headerHeightRatio: Float = 0.24f
): Bitmap {
    val w = 640
    val h = 380
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(out)
    val shadowOff = 15f
    val corner = 42f

    c.drawRoundRect(
        RectF(shadowOff, shadowOff, w.toFloat(), h.toFloat()),
        corner, corner,
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = borderColor.toArgb() }
    )

    val faceRect = RectF(4f, 4f, w - shadowOff, h - shadowOff)
    c.drawRoundRect(
        faceRect, corner, corner,
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = faceColor.toArgb() }
    )

    if (headerColor != null) {
        val headerH = faceRect.height() * headerHeightRatio
        val hdrRect = RectF(faceRect.left, faceRect.top, faceRect.right, faceRect.top + headerH)
        c.drawRoundRect(hdrRect, corner, corner, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = headerColor.toArgb() })
        c.drawRect(
            RectF(faceRect.left, faceRect.top + headerH * 0.5f, faceRect.right, faceRect.top + headerH),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = headerColor.toArgb() }
        )
        c.drawLine(
            faceRect.left, faceRect.top + headerH, faceRect.right, faceRect.top + headerH,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = borderColor.toArgb()
                strokeWidth = 7.5f
            }
        )
    }

    if (dotPattern) {
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(22, 17, 17, 17)
        }
        val startY = if (headerColor != null) (faceRect.top + faceRect.height() * headerHeightRatio + 22f) else 28f
        var y = startY
        while (y < faceRect.bottom - 20f) {
            var x = 28f
            while (x < faceRect.right - 20f) {
                c.drawCircle(x, y, 2.2f, dotPaint)
                x += 28f
            }
            y += 28f
        }
    }

    c.drawRoundRect(
        faceRect, corner, corner,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor.toArgb()
            style = Paint.Style.STROKE
            strokeWidth = 8.5f
        }
    )
    return out
}

@Composable
private fun BrutalGraphicFrame(
    faceColor: Color,
    borderColor: Color = Color(0xFF111111),
    dotPattern: Boolean = true,
    headerColor: Color? = null,
    headerHeightRatio: Float = 0.24f,
    onClick: Action? = null,
    content: @Composable () -> Unit
) {
    val backdrop = renderBrutalCardBackdrop(
        faceColor = faceColor,
        borderColor = borderColor,
        dotPattern = dotPattern,
        headerColor = headerColor,
        headerHeightRatio = headerHeightRatio
    )
    val rootMod = GlanceModifier
        .fillMaxSize()
        .then(if (onClick != null) GlanceModifier.clickable(onClick) else GlanceModifier)

    Box(modifier = rootMod) {
        Image(
            provider = ImageProvider(backdrop),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = GlanceModifier.fillMaxSize()
        )
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(start = 14.dp, top = 12.dp, end = 18.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            content()
        }
    }
}

@Composable
private fun BrutalWidgetButton(
    text: String,
    faceColor: Color,
    textColor: Color,
    borderColor: Color = Color(0xFF111111),
    fontSizeSp: Float = 10.5f,
    heightDp: Dp = 32.dp,
    modifier: GlanceModifier = GlanceModifier,
    onClick: Action
) {
    val bmp = renderBrutalButtonBitmap(faceColor = faceColor, borderColor = borderColor)
    Box(
        modifier = modifier
            .height(heightDp)
            .clickable(onClick),
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(bmp),
            contentDescription = text,
            contentScale = ContentScale.FillBounds,
            modifier = GlanceModifier.fillMaxSize()
        )
        Text(
            text = text,
            maxLines = 1,
            modifier = GlanceModifier.padding(end = 3.dp, bottom = 2.dp),
            style = TextStyle(
                color = ColorProvider(textColor),
                fontSize = fontSizeSp.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        )
    }
}

@Composable
private fun BrutalWidgetIconButton(
    glyph: WidgetTransportGlyph,
    contentDescription: String,
    faceColor: Color,
    iconColor: Color,
    borderColor: Color = Color(0xFF111111),
    heightDp: Dp = 32.dp,
    modifier: GlanceModifier = GlanceModifier,
    onClick: Action
) {
    val bmp = renderBrutalButtonBitmap(
        faceColor = faceColor,
        borderColor = borderColor,
        glyph = glyph,
        glyphColor = iconColor
    )
    Box(
        modifier = modifier
            .height(heightDp)
            .clickable(onClick),
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(bmp),
            contentDescription = contentDescription,
            contentScale = ContentScale.FillBounds,
            modifier = GlanceModifier.fillMaxSize()
        )
    }
}

@Composable
private fun WidgetProgressRail(
    progressFrac: Float,
    fillColor: Color,
    trackColor: Color = Color(0xFFE5DFCE),
    borderColor: Color = Color(0xFF111111),
    heightDp: Dp = 10.dp
) {
    val bmp = renderBrutalProgressBarBitmap(
        progressFrac = progressFrac,
        fillColor = fillColor,
        trackColor = trackColor,
        borderColor = borderColor
    )
    Image(
        provider = ImageProvider(bmp),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = GlanceModifier.fillMaxWidth().height(heightDp)
    )
}

@Composable
private fun LiveSpectrumStrip(
    isPlaying: Boolean,
    revision: Int,
    activeColor: Color,
    peakColor: Color = Color(0xFFFF4D9E),
    idleColor: Color = Color(0xFFE5DFCE)
) {
    val eqBmp = renderLiveEqBitmap(
        isPlaying = isPlaying,
        revision = revision,
        activeColor = activeColor,
        peakColor = peakColor,
        idleColor = idleColor
    )
    Image(
        provider = ImageProvider(eqBmp),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = GlanceModifier.fillMaxWidth().height(16.dp)
    )
}

// =========================================================================
// 1. NOW PLAYING NEO-BRUTALIST DECK
// =========================================================================

class NowPlayingGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "No track loaded"
            val artist = prefs[WidgetKeys.TRACK_ARTIST] ?: "Tap to open BOUNZE!"
            val isPlaying = prefs[WidgetKeys.IS_PLAYING] ?: false
            val progressFrac = prefs[WidgetKeys.PROGRESS_FRAC] ?: 0f
            val badge = prefs[WidgetKeys.TECH_BADGE] ?: "FLAC · 24-BIT"
            val rev = prefs[WidgetKeys.REVISION] ?: 0
            val coverBmp = renderFramedCoverBitmap(prefs[WidgetKeys.TRACK_ART_PATH])

            val creamCard = Color(0xFFFFFBF0)
            val ink = Color(0xFF111111)
            val acidLime = Color(0xFFCCFF00)

            BrutalGraphicFrame(
                faceColor = creamCard,
                borderColor = ink,
                dotPattern = true,
                onClick = actionStartActivity<MainActivity>()
            ) {
                Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (coverBmp != null) {
                        Image(
                            provider = ImageProvider(coverBmp),
                            contentDescription = title,
                            contentScale = ContentScale.Fit,
                            modifier = GlanceModifier.size(64.dp)
                        )
                        Spacer(GlanceModifier.width(10.dp))
                    }
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = GlanceModifier
                                    .background(acidLime)
                                    .cornerRadius(6.dp)
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text("BOUNZE!", style = TextStyle(color = ColorProvider(ink), fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace))
                            }
                            Spacer(GlanceModifier.width(6.dp))
                            Text(badge, maxLines = 1, style = TextStyle(color = ColorProvider(ink.copy(alpha = 0.65f)), fontSize = 8.5.sp, fontFamily = FontFamily.Monospace))
                        }
                        Spacer(GlanceModifier.height(4.dp))
                        Text(title, maxLines = 1, style = TextStyle(color = ColorProvider(ink), fontSize = 15.sp, fontWeight = FontWeight.Bold))
                        Text(artist, maxLines = 1, style = TextStyle(color = ColorProvider(ink.copy(alpha = 0.72f)), fontSize = 11.sp))
                    }
                }
                Spacer(GlanceModifier.height(6.dp))
                WidgetProgressRail(progressFrac = progressFrac, fillColor = acidLime, trackColor = Color(0xFFEAE4D4), borderColor = ink, heightDp = 9.dp)
                Spacer(GlanceModifier.height(5.dp))
                LiveSpectrumStrip(isPlaying = isPlaying, revision = rev, activeColor = ink, peakColor = Color(0xFFFF4D9E), idleColor = Color(0xFFE5DFCE))
                Spacer(GlanceModifier.height(7.dp))
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BrutalWidgetIconButton(
                        glyph = WidgetTransportGlyph.PREV,
                        contentDescription = "Previous",
                        faceColor = Color(0xFFFFD84D),
                        iconColor = ink,
                        modifier = GlanceModifier.width(54.dp),
                        onClick = actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "PREV"))
                    )
                    Spacer(GlanceModifier.width(8.dp))
                    BrutalWidgetButton(
                        text = if (isPlaying) "PAUSE" else "PLAY",
                        faceColor = acidLime,
                        textColor = ink,
                        modifier = GlanceModifier.defaultWeight(),
                        onClick = actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY"))
                    )
                    Spacer(GlanceModifier.width(8.dp))
                    BrutalWidgetIconButton(
                        glyph = WidgetTransportGlyph.NEXT,
                        contentDescription = "Next",
                        faceColor = Color(0xFFFF9DE2),
                        iconColor = ink,
                        modifier = GlanceModifier.width(54.dp),
                        onClick = actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "NEXT"))
                    )
                }
            }
        }
    }
}

// =========================================================================
// 2. IPOD CLASSIC VERTICAL DECK (HARDWARE CLICK WHEEL + LCD + PROGRESS)
// =========================================================================

class IpodClassicGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "No track loaded"
            val artist = prefs[WidgetKeys.TRACK_ARTIST] ?: "BOUNZE!"
            val isPlaying = prefs[WidgetKeys.IS_PLAYING] ?: false
            val progressFrac = prefs[WidgetKeys.PROGRESS_FRAC] ?: 0f
            val coverBmp = renderFramedCoverBitmap(prefs[WidgetKeys.TRACK_ART_PATH])
            val wheelBmp = renderIpodWheelBitmap(android.graphics.Color.parseColor("#CCFF00"))

            val shell = Color(0xFFECEEF3)
            val lcd = Color(0xFFDCEBF7)
            val ink = Color(0xFF14151C)

            BrutalGraphicFrame(
                faceColor = shell,
                borderColor = ink,
                dotPattern = false,
                onClick = actionStartActivity<MainActivity>()
            ) {
                Column(
                    modifier = GlanceModifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .background(ink)
                            .cornerRadius(12.dp)
                            .padding(2.5.dp)
                    ) {
                        Column(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .background(lcd)
                                .cornerRadius(10.dp)
                                .padding(8.dp)
                        ) {
                            Row(modifier = GlanceModifier.fillMaxWidth()) {
                                Text("BOUNZE! POD", style = TextStyle(color = ColorProvider(ink), fontSize = 8.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace))
                                Spacer(GlanceModifier.defaultWeight())
                                Text(if (isPlaying) "PLAYING" else "PAUSED", style = TextStyle(color = ColorProvider(Color(0xFF1D6CE0)), fontSize = 8.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace))
                            }
                            Spacer(GlanceModifier.height(5.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (coverBmp != null) {
                                    Image(
                                        provider = ImageProvider(coverBmp),
                                        contentDescription = title,
                                        contentScale = ContentScale.Fit,
                                        modifier = GlanceModifier.size(42.dp)
                                    )
                                    Spacer(GlanceModifier.width(7.dp))
                                }
                                Column(modifier = GlanceModifier.defaultWeight()) {
                                    Text(title, maxLines = 1, style = TextStyle(color = ColorProvider(ink), fontSize = 12.sp, fontWeight = FontWeight.Bold))
                                    Text(artist, maxLines = 1, style = TextStyle(color = ColorProvider(ink.copy(alpha = 0.68f)), fontSize = 9.5.sp))
                                }
                            }
                            Spacer(GlanceModifier.height(5.dp))
                            WidgetProgressRail(progressFrac = progressFrac, fillColor = Color(0xFF1D6CE0), trackColor = Color(0xFFBBD3EB), borderColor = ink, heightDp = 7.dp)
                        }
                    }
                    Spacer(GlanceModifier.height(10.dp))
                    Box(
                        modifier = GlanceModifier.size(120.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(wheelBmp),
                            contentDescription = "Click Wheel",
                            contentScale = ContentScale.Fit,
                            modifier = GlanceModifier.fillMaxSize()
                        )
                        Column(
                            modifier = GlanceModifier.fillMaxSize().padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("MENU", style = TextStyle(color = ColorProvider(ink.copy(alpha = 0.72f)), fontSize = 8.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace))
                            Spacer(GlanceModifier.height(5.dp))
                            Row(
                                modifier = GlanceModifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "PREV",
                                    modifier = GlanceModifier
                                        .padding(3.dp)
                                        .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "PREV"))),
                                    style = TextStyle(color = ColorProvider(ink), fontSize = 7.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                )
                                Spacer(GlanceModifier.width(5.dp))
                                Box(
                                    modifier = GlanceModifier
                                        .size(36.dp)
                                        .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY"))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(if (isPlaying) "II" else "OK", style = TextStyle(color = ColorProvider(ink), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace))
                                }
                                Spacer(GlanceModifier.width(5.dp))
                                Text(
                                    text = "NEXT",
                                    modifier = GlanceModifier
                                        .padding(3.dp)
                                        .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "NEXT"))),
                                    style = TextStyle(color = ColorProvider(ink), fontSize = 7.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                )
                            }
                            Spacer(GlanceModifier.height(5.dp))
                            Text(
                                text = if (isPlaying) "PAUSE" else "PLAY",
                                modifier = GlanceModifier.clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY"))),
                                style = TextStyle(color = ColorProvider(ink.copy(alpha = 0.72f)), fontSize = 7.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            )
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 3. IPOD MEDIUM HORIZONTAL DECK
// =========================================================================

class IpodMediumGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "No track loaded"
            val artist = prefs[WidgetKeys.TRACK_ARTIST] ?: "BOUNZE!"
            val isPlaying = prefs[WidgetKeys.IS_PLAYING] ?: false
            val progressFrac = prefs[WidgetKeys.PROGRESS_FRAC] ?: 0f
            val rev = prefs[WidgetKeys.REVISION] ?: 0
            val coverBmp = renderFramedCoverBitmap(prefs[WidgetKeys.TRACK_ART_PATH])
            val wheelBmp = renderIpodWheelBitmap(android.graphics.Color.parseColor("#CCFF00"))
            val shell = Color(0xFFE7E2F7)
            val lcd = Color(0xFFFFFDF5)
            val ink = Color(0xFF14151C)

            BrutalGraphicFrame(
                faceColor = shell,
                borderColor = ink,
                dotPattern = false,
                onClick = actionStartActivity<MainActivity>()
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .fillMaxHeight()
                            .background(lcd)
                            .cornerRadius(12.dp)
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (coverBmp != null) {
                            Image(
                                provider = ImageProvider(coverBmp),
                                contentDescription = title,
                                contentScale = ContentScale.Fit,
                                modifier = GlanceModifier.size(54.dp)
                            )
                            Spacer(GlanceModifier.width(8.dp))
                        }
                        Column(
                            modifier = GlanceModifier.defaultWeight(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("BOUNZE! CLICK", style = TextStyle(color = ColorProvider(Color(0xFF6B4FE0)), fontSize = 8.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace))
                            Text(title, maxLines = 1, style = TextStyle(color = ColorProvider(ink), fontSize = 13.sp, fontWeight = FontWeight.Bold))
                            Text(artist, maxLines = 1, style = TextStyle(color = ColorProvider(ink.copy(alpha = 0.65f)), fontSize = 10.sp))
                            Spacer(GlanceModifier.height(4.dp))
                            WidgetProgressRail(progressFrac = progressFrac, fillColor = Color(0xFF6B4FE0), trackColor = Color(0xFFE3DFF2), borderColor = ink, heightDp = 7.dp)
                            Spacer(GlanceModifier.height(4.dp))
                            LiveSpectrumStrip(isPlaying = isPlaying, revision = rev, activeColor = Color(0xFF6B4FE0), peakColor = Color(0xFFFF4D9E), idleColor = Color(0xFFE3DFF2))
                        }
                    }
                    Spacer(GlanceModifier.width(8.dp))
                    Box(
                        modifier = GlanceModifier.size(90.dp),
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
                            Text("MENU", style = TextStyle(color = ColorProvider(ink.copy(alpha = 0.65f)), fontSize = 7.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "PRV",
                                    modifier = GlanceModifier.padding(2.dp).clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "PREV"))),
                                    style = TextStyle(color = ColorProvider(ink), fontSize = 7.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                )
                                Box(
                                    modifier = GlanceModifier
                                        .size(28.dp)
                                        .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY"))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(if (isPlaying) "II" else "OK", style = TextStyle(color = ColorProvider(ink), fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace))
                                }
                                Text(
                                    text = "NXT",
                                    modifier = GlanceModifier.padding(2.dp).clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "NEXT"))),
                                    style = TextStyle(color = ColorProvider(ink), fontSize = 7.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 4. VINYL TURNTABLE WIDE DECK (SPINNING VINYL + MOVING TONEARM)
// =========================================================================

class VinylRecordGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "No track loaded"
            val artist = prefs[WidgetKeys.TRACK_ARTIST] ?: "Tap to spin vinyl"
            val isPlaying = prefs[WidgetKeys.IS_PLAYING] ?: false
            val progressFrac = prefs[WidgetKeys.PROGRESS_FRAC] ?: 0f
            val rev = prefs[WidgetKeys.REVISION] ?: 0
            val rotDeg = if (isPlaying) ((rev * 38f) % 360f) else 0f
            val vinylBmp = renderVinylDiscBitmap(
                artPath = prefs[WidgetKeys.TRACK_ART_PATH],
                labelFallbackArgb = android.graphics.Color.parseColor("#FF6B57"),
                rotationDeg = rotDeg,
                isPlaying = isPlaying,
                showTonearm = true
            )
            val deckCream = Color(0xFFFAF1E4)
            val ink = Color(0xFF141218)
            val coral = Color(0xFFFF6B57)

            BrutalGraphicFrame(
                faceColor = deckCream,
                borderColor = ink,
                dotPattern = true,
                onClick = actionStartActivity<MainActivity>()
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        provider = ImageProvider(vinylBmp),
                        contentDescription = "Spinning vinyl record",
                        contentScale = ContentScale.Fit,
                        modifier = GlanceModifier
                            .size(102.dp)
                            .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY")))
                    )
                    Spacer(GlanceModifier.width(10.dp))
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = if (isPlaying) "33 1/3 RPM · SPINNING" else "TURNTABLE · PAUSED",
                            style = TextStyle(color = ColorProvider(coral), fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        )
                        Spacer(GlanceModifier.height(3.dp))
                        Text(title, maxLines = 1, style = TextStyle(color = ColorProvider(ink), fontSize = 15.sp, fontWeight = FontWeight.Bold))
                        Text(artist, maxLines = 1, style = TextStyle(color = ColorProvider(ink.copy(alpha = 0.68f)), fontSize = 11.sp))
                        Spacer(GlanceModifier.height(5.dp))
                        WidgetProgressRail(progressFrac = progressFrac, fillColor = coral, trackColor = Color(0xFFE7DAC7), borderColor = ink, heightDp = 7.dp)
                        Spacer(GlanceModifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BrutalWidgetIconButton(
                                glyph = WidgetTransportGlyph.PREV,
                                contentDescription = "Previous",
                                faceColor = Color(0xFFFFD84D),
                                iconColor = ink,
                                heightDp = 28.dp,
                                modifier = GlanceModifier.width(44.dp),
                                onClick = actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "PREV"))
                            )
                            Spacer(GlanceModifier.width(6.dp))
                            BrutalWidgetButton(
                                text = if (isPlaying) "STOP" else "SPIN",
                                faceColor = Color(0xFFCCFF00),
                                textColor = ink,
                                heightDp = 28.dp,
                                modifier = GlanceModifier.defaultWeight(),
                                onClick = actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY"))
                            )
                            Spacer(GlanceModifier.width(6.dp))
                            BrutalWidgetIconButton(
                                glyph = WidgetTransportGlyph.NEXT,
                                contentDescription = "Next",
                                faceColor = Color(0xFFFF9DE2),
                                iconColor = ink,
                                heightDp = 28.dp,
                                modifier = GlanceModifier.width(44.dp),
                                onClick = actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "NEXT"))
                            )
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 5. COMPACT VINYL SQUARE WIDGET (ALBUM SLEEVE + SPINNING PEEKING DISC)
// =========================================================================

class CompactVinylGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "BOUNZE! Vinyl"
            val isPlaying = prefs[WidgetKeys.IS_PLAYING] ?: false
            val rev = prefs[WidgetKeys.REVISION] ?: 0
            val rotDeg = if (isPlaying) ((rev * 38f) % 360f) else 0f
            val sleeveVinylBmp = renderSleeveWithPeekingVinylBitmap(
                artPath = prefs[WidgetKeys.TRACK_ART_PATH],
                rotationDeg = rotDeg,
                isPlaying = isPlaying
            )
            val pinkSleeve = Color(0xFFFFD6EC)
            val ink = Color(0xFF141218)

            BrutalGraphicFrame(
                faceColor = pinkSleeve,
                borderColor = ink,
                dotPattern = true,
                onClick = actionStartActivity<MainActivity>()
            ) {
                Column(
                    modifier = GlanceModifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        provider = ImageProvider(sleeveVinylBmp),
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .height(82.dp)
                            .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY")))
                    )
                    Spacer(GlanceModifier.height(4.dp))
                    Text(title, maxLines = 1, style = TextStyle(color = ColorProvider(ink), fontSize = 11.sp, fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

// =========================================================================
// 6. Y2K RETRO WINDOW POP-UP WIDGET
// =========================================================================

class Y2kWindowGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "Y2K Pop-Up Deck"
            val artist = prefs[WidgetKeys.TRACK_ARTIST] ?: "BOUNZE!"
            val isPlaying = prefs[WidgetKeys.IS_PLAYING] ?: false
            val progressFrac = prefs[WidgetKeys.PROGRESS_FRAC] ?: 0f
            val rev = prefs[WidgetKeys.REVISION] ?: 0
            val coverBmp = renderFramedCoverBitmap(prefs[WidgetKeys.TRACK_ART_PATH], android.graphics.Color.parseColor("#422258"))
            val headerLilac = Color(0xFFCBAEE9)
            val creamBody = Color(0xFFFAF9EC)
            val deepPlum = Color(0xFF422258)
            val bubblePink = Color(0xFFEC72B6)

            BrutalGraphicFrame(
                faceColor = creamBody,
                borderColor = deepPlum,
                dotPattern = false,
                headerColor = headerLilac,
                headerHeightRatio = 0.22f,
                onClick = actionStartActivity<MainActivity>()
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("III  BOUNZE.EXE", style = TextStyle(color = ColorProvider(deepPlum), fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace))
                    Spacer(GlanceModifier.defaultWeight())
                    Text("_  []  X", style = TextStyle(color = ColorProvider(deepPlum), fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace))
                }
                Spacer(GlanceModifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (coverBmp != null) {
                        Image(
                            provider = ImageProvider(coverBmp),
                            contentDescription = title,
                            contentScale = ContentScale.Fit,
                            modifier = GlanceModifier.size(46.dp)
                        )
                        Spacer(GlanceModifier.width(8.dp))
                    }
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(title, maxLines = 1, style = TextStyle(color = ColorProvider(deepPlum), fontSize = 13.5.sp, fontWeight = FontWeight.Bold))
                        Text(artist, maxLines = 1, style = TextStyle(color = ColorProvider(deepPlum.copy(alpha = 0.72f)), fontSize = 10.5.sp))
                    }
                }
                Spacer(GlanceModifier.height(5.dp))
                WidgetProgressRail(progressFrac = progressFrac, fillColor = bubblePink, trackColor = Color(0xFFE6DFF2), borderColor = deepPlum, heightDp = 8.dp)
                Spacer(GlanceModifier.height(5.dp))
                LiveSpectrumStrip(isPlaying = isPlaying, revision = rev, activeColor = bubblePink, peakColor = deepPlum, idleColor = Color(0xFFE6DFF2))
                Spacer(GlanceModifier.height(7.dp))
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BrutalWidgetIconButton(
                        glyph = WidgetTransportGlyph.PREV,
                        contentDescription = "Previous",
                        faceColor = headerLilac,
                        iconColor = deepPlum,
                        borderColor = deepPlum,
                        heightDp = 28.dp,
                        modifier = GlanceModifier.width(48.dp),
                        onClick = actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "PREV"))
                    )
                    Spacer(GlanceModifier.width(8.dp))
                    BrutalWidgetButton(
                        text = if (isPlaying) "PAUSE" else "PLAY",
                        faceColor = bubblePink,
                        textColor = creamBody,
                        borderColor = deepPlum,
                        heightDp = 28.dp,
                        modifier = GlanceModifier.defaultWeight(),
                        onClick = actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY"))
                    )
                    Spacer(GlanceModifier.width(8.dp))
                    BrutalWidgetIconButton(
                        glyph = WidgetTransportGlyph.NEXT,
                        contentDescription = "Next",
                        faceColor = headerLilac,
                        iconColor = deepPlum,
                        borderColor = deepPlum,
                        heightDp = 28.dp,
                        modifier = GlanceModifier.width(48.dp),
                        onClick = actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "NEXT"))
                    )
                }
            }
        }
    }
}

// =========================================================================
// 7. OBSIDIAN TECH TELEMETRY DECK (ALBUM ART + LIVE PROGRESS + SPECTRUM)
// =========================================================================

class TechTelemetryGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "STANDBY"
            val artist = prefs[WidgetKeys.TRACK_ARTIST] ?: "OFFLINE SIGNAL"
            val badge = prefs[WidgetKeys.TECH_BADGE] ?: "24-BIT · 48 KHZ"
            val isPlaying = prefs[WidgetKeys.IS_PLAYING] ?: false
            val progressFrac = prefs[WidgetKeys.PROGRESS_FRAC] ?: 0f
            val rev = prefs[WidgetKeys.REVISION] ?: 0
            val coverBmp = renderFramedCoverBitmap(prefs[WidgetKeys.TRACK_ART_PATH], android.graphics.Color.parseColor("#CCFF00"))
            val obsidian = Color(0xFF101116)
            val signalLime = Color(0xFFCCFF00)
            val paper = Color(0xFFF3F4F6)

            BrutalGraphicFrame(
                faceColor = obsidian,
                borderColor = signalLime,
                dotPattern = false,
                onClick = actionStartActivity<MainActivity>()
            ) {
                Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (coverBmp != null) {
                        Image(
                            provider = ImageProvider(coverBmp),
                            contentDescription = title,
                            contentScale = ContentScale.Fit,
                            modifier = GlanceModifier.size(52.dp)
                        )
                        Spacer(GlanceModifier.width(10.dp))
                    }
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = GlanceModifier
                                    .background(signalLime)
                                    .cornerRadius(4.dp)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text("HUD // 01", style = TextStyle(color = ColorProvider(obsidian), fontSize = 8.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace))
                            }
                            Spacer(GlanceModifier.defaultWeight())
                            Text(badge, maxLines = 1, style = TextStyle(color = ColorProvider(signalLime), fontSize = 8.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace))
                        }
                        Spacer(GlanceModifier.height(4.dp))
                        Text(title.uppercase(Locale.US), maxLines = 1, style = TextStyle(color = ColorProvider(paper), fontSize = 13.5.sp, fontWeight = FontWeight.Bold))
                        Text(artist, maxLines = 1, style = TextStyle(color = ColorProvider(paper.copy(alpha = 0.65f)), fontSize = 10.5.sp))
                    }
                }
                Spacer(GlanceModifier.height(5.dp))
                WidgetProgressRail(progressFrac = progressFrac, fillColor = signalLime, trackColor = Color(0xFF252834), borderColor = signalLime, heightDp = 8.dp)
                Spacer(GlanceModifier.height(5.dp))
                LiveSpectrumStrip(isPlaying = isPlaying, revision = rev, activeColor = signalLime, peakColor = Color(0xFF7CD4FF), idleColor = Color(0xFF252834))
                Spacer(GlanceModifier.height(7.dp))
                Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    BrutalWidgetButton(
                        text = "PREV",
                        faceColor = Color(0xFF20222A),
                        textColor = paper,
                        borderColor = signalLime,
                        heightDp = 28.dp,
                        fontSizeSp = 9.5f,
                        modifier = GlanceModifier.width(56.dp),
                        onClick = actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "PREV"))
                    )
                    Spacer(GlanceModifier.width(6.dp))
                    BrutalWidgetButton(
                        text = if (isPlaying) "PAUSE" else "PLAY",
                        faceColor = signalLime,
                        textColor = obsidian,
                        borderColor = paper,
                        heightDp = 28.dp,
                        fontSizeSp = 9.5f,
                        modifier = GlanceModifier.defaultWeight(),
                        onClick = actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY"))
                    )
                    Spacer(GlanceModifier.width(6.dp))
                    BrutalWidgetButton(
                        text = "NEXT",
                        faceColor = Color(0xFF20222A),
                        textColor = paper,
                        borderColor = signalLime,
                        heightDp = 28.dp,
                        fontSizeSp = 9.5f,
                        modifier = GlanceModifier.width(56.dp),
                        onClick = actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "NEXT"))
                    )
                }
            }
        }
    }
}

// =========================================================================
// 8. CANDY BENTO SPLIT DECK
// =========================================================================

class CandyBentoGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "Acid Lime Deck"
            val artist = prefs[WidgetKeys.TRACK_ARTIST] ?: "BOUNZE!"
            val isPlaying = prefs[WidgetKeys.IS_PLAYING] ?: false
            val progressFrac = prefs[WidgetKeys.PROGRESS_FRAC] ?: 0f
            val rev = prefs[WidgetKeys.REVISION] ?: 0
            val coverBmp = renderFramedCoverBitmap(prefs[WidgetKeys.TRACK_ART_PATH])
            val acidLime = Color(0xFFCCFF00)
            val lavender = Color(0xFFC9B5FF)
            val ink = Color(0xFF141218)

            BrutalGraphicFrame(
                faceColor = Color(0xFFFFFBF2),
                borderColor = ink,
                dotPattern = false,
                onClick = actionStartActivity<MainActivity>()
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .fillMaxHeight()
                            .background(lavender)
                            .cornerRadius(12.dp)
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (coverBmp != null) {
                            Image(
                                provider = ImageProvider(coverBmp),
                                contentDescription = title,
                                contentScale = ContentScale.Fit,
                                modifier = GlanceModifier.size(48.dp)
                            )
                            Spacer(GlanceModifier.width(8.dp))
                        }
                        Column(
                            modifier = GlanceModifier.defaultWeight(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("BENTO AUDIO", style = TextStyle(color = ColorProvider(ink), fontSize = 8.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace))
                            Spacer(GlanceModifier.height(3.dp))
                            Text(title, maxLines = 1, style = TextStyle(color = ColorProvider(ink), fontSize = 13.sp, fontWeight = FontWeight.Bold))
                            Text(artist, maxLines = 1, style = TextStyle(color = ColorProvider(ink.copy(alpha = 0.72f)), fontSize = 10.sp))
                            Spacer(GlanceModifier.height(4.dp))
                            WidgetProgressRail(progressFrac = progressFrac, fillColor = ink, trackColor = Color(0xFFE3D8FF), borderColor = ink, heightDp = 7.dp)
                            Spacer(GlanceModifier.height(3.dp))
                            LiveSpectrumStrip(isPlaying = isPlaying, revision = rev, activeColor = ink, peakColor = Color(0xFFFF4D9E), idleColor = Color(0xFFE3D8FF))
                        }
                    }
                    Spacer(GlanceModifier.width(8.dp))
                    Column(
                        modifier = GlanceModifier
                            .width(86.dp)
                            .fillMaxHeight()
                            .background(acidLime)
                            .cornerRadius(12.dp)
                            .padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BrutalWidgetButton(
                            text = if (isPlaying) "PAUSE" else "PLAY",
                            faceColor = ink,
                            textColor = acidLime,
                            heightDp = 30.dp,
                            fontSizeSp = 9.5f,
                            modifier = GlanceModifier.fillMaxWidth(),
                            onClick = actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY"))
                        )
                        Spacer(GlanceModifier.height(6.dp))
                        Row(modifier = GlanceModifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            BrutalWidgetIconButton(
                                glyph = WidgetTransportGlyph.PREV,
                                contentDescription = "Previous",
                                faceColor = Color(0xFFFFFBF0),
                                iconColor = ink,
                                heightDp = 26.dp,
                                modifier = GlanceModifier.defaultWeight(),
                                onClick = actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "PREV"))
                            )
                            Spacer(GlanceModifier.width(4.dp))
                            BrutalWidgetIconButton(
                                glyph = WidgetTransportGlyph.NEXT,
                                contentDescription = "Next",
                                faceColor = Color(0xFFFFFBF0),
                                iconColor = ink,
                                heightDp = 26.dp,
                                modifier = GlanceModifier.defaultWeight(),
                                onClick = actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "NEXT"))
                            )
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 9. FOCUS / STUDY TIMER WIDGET (BRAUN PRECISION RADIAL DIAL)
// =========================================================================

class CompanionTimerGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val colors = readWidgetColors(prefs)
            val timer = prefs[WidgetKeys.TIMER_TEXT] ?: "25:00"
            val timerRunning = prefs[WidgetKeys.TIMER_RUNNING] ?: false
            val dialBmp = renderFocusTimerDialBitmap(isRunning = timerRunning, accentColor = Color(0xFFCCFF00))

            BrutalGraphicFrame(
                faceColor = colors.bg,
                borderColor = colors.ink,
                dotPattern = true,
                onClick = actionStartActivity<MainActivity>()
            ) {
                Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "BOUNZE! FOCUS",
                        maxLines = 1,
                        style = TextStyle(color = ColorProvider(colors.ink), fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    )
                    Spacer(GlanceModifier.defaultWeight())
                    Text(
                        text = if (timerRunning) "ACTIVE" else "READY",
                        style = TextStyle(color = ColorProvider(colors.accent), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    )
                }
                Spacer(GlanceModifier.height(8.dp))
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .background(colors.surface)
                        .cornerRadius(12.dp)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        provider = ImageProvider(dialBmp),
                        contentDescription = "Focus Timer Dial",
                        contentScale = ContentScale.Fit,
                        modifier = GlanceModifier.size(48.dp)
                    )
                    Spacer(GlanceModifier.width(10.dp))
                    Column {
                        Text(
                            text = "STUDY TIMER",
                            style = TextStyle(color = ColorProvider(colors.ink.copy(alpha = 0.65f)), fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                        )
                        Text(
                            text = timer,
                            style = TextStyle(color = ColorProvider(colors.ink), fontSize = 23.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        )
                    }
                    Spacer(GlanceModifier.defaultWeight())
                    BrutalWidgetButton(
                        text = if (timerRunning) "PAUSE" else "FOCUS",
                        faceColor = Color(0xFFCCFF00),
                        textColor = Color(0xFF111111),
                        heightDp = 34.dp,
                        modifier = GlanceModifier.width(72.dp),
                        onClick = actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_TIMER"))
                    )
                }
            }
        }
    }
}

// =========================================================================
// 10. MINI ALBUM BOOKSHELF WIDGET (NUMBERED VINYL SPINES + SHELF LEDGE)
// =========================================================================

class MiniBookshelfGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val colors = readWidgetColors(prefs)
            val raw = prefs[WidgetKeys.SHELF_ALBUMS] ?: ""
            val albums = raw.split("||").filter { it.isNotBlank() }.take(4)
                .ifEmpty { listOf("Import", "Local", "Audio", "Shelf") }
            val pastels = listOf(Color(0xFFCCFF00), Color(0xFFFF9DE2), Color(0xFF7CD4FF), Color(0xFFFFD84D))

            BrutalGraphicFrame(
                faceColor = colors.bg,
                borderColor = colors.ink,
                dotPattern = true
            ) {
                Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "BOUNZE! SHELF",
                        style = TextStyle(color = ColorProvider(colors.ink), fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    )
                    Spacer(GlanceModifier.defaultWeight())
                    Text(
                        text = "${albums.size} EDITIONS",
                        style = TextStyle(color = ColorProvider(colors.ink.copy(alpha = 0.65f)), fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    )
                }
                Spacer(GlanceModifier.height(8.dp))
                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    albums.forEachIndexed { idx, album ->
                        BrutalWidgetButton(
                            text = "${String.format(Locale.US, "%02d", idx + 1)} ${album.take(7)}",
                            faceColor = pastels[idx % pastels.size],
                            textColor = Color(0xFF111111),
                            heightDp = 48.dp,
                            fontSizeSp = 9.5f,
                            modifier = GlanceModifier.defaultWeight(),
                            onClick = actionRunCallback<WidgetControlActionCallback>(
                                actionParametersOf(
                                    WidgetControlActionCallback.KEY_CMD to "PLAY_ALBUM",
                                    WidgetControlActionCallback.KEY_ARG to album
                                )
                            )
                        )
                        if (idx < albums.lastIndex) Spacer(GlanceModifier.width(6.dp))
                    }
                }
                Spacer(GlanceModifier.height(5.dp))
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .background(Color(0xFF111111))
                        .cornerRadius(4.dp)
                ) {}
            }
        }
    }
}

// =========================================================================
// 11. LIVE SYNCED LYRICS WIDGET (ALBUM ART + HAIRLINE DIVIDER + PROGRESS)
// =========================================================================

class LyricsGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "No track loaded"
            val cur = prefs[WidgetKeys.LYRIC_CURRENT] ?: "Play a track to display live synced lyrics"
            val next = prefs[WidgetKeys.LYRIC_NEXT] ?: ""
            val progressFrac = prefs[WidgetKeys.PROGRESS_FRAC] ?: 0f
            val coverBmp = renderFramedCoverBitmap(prefs[WidgetKeys.TRACK_ART_PATH])
            val ink = Color(0xFF111111)

            BrutalGraphicFrame(
                faceColor = Color(0xFFCCFF00),
                borderColor = ink,
                dotPattern = true,
                onClick = actionStartActivity<MainActivity>()
            ) {
                Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "LYRICS // ${title.uppercase(Locale.US)}",
                        maxLines = 1,
                        style = TextStyle(color = ColorProvider(ink), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace),
                        modifier = GlanceModifier.defaultWeight()
                    )
                }
                Spacer(GlanceModifier.height(6.dp))
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .background(Color(0xFFFFFBF0))
                        .cornerRadius(12.dp)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (coverBmp != null) {
                        Image(
                            provider = ImageProvider(coverBmp),
                            contentDescription = title,
                            contentScale = ContentScale.Fit,
                            modifier = GlanceModifier.size(46.dp)
                        )
                        Spacer(GlanceModifier.width(10.dp))
                    }
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = cur,
                            maxLines = 2,
                            style = TextStyle(color = ColorProvider(ink), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        )
                        if (next.isNotBlank()) {
                            Spacer(GlanceModifier.height(4.dp))
                            Box(
                                modifier = GlanceModifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(ink.copy(alpha = 0.16f))
                            ) {}
                            Spacer(GlanceModifier.height(4.dp))
                            Text(
                                text = next,
                                maxLines = 1,
                                style = TextStyle(color = ColorProvider(ink.copy(alpha = 0.62f)), fontSize = 11.sp)
                            )
                        }
                    }
                }
                Spacer(GlanceModifier.height(6.dp))
                WidgetProgressRail(progressFrac = progressFrac, fillColor = ink, trackColor = Color(0xFFA8D400), borderColor = ink, heightDp = 7.dp)
            }
        }
    }
}

class NowPlayingWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NowPlayingGlanceWidget()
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

class Y2kWindowWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = Y2kWindowGlanceWidget()
}

class TechTelemetryWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TechTelemetryGlanceWidget()
}

class CandyBentoWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CandyBentoGlanceWidget()
}

class CompanionTimerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CompanionTimerGlanceWidget()
}

class MiniBookshelfWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MiniBookshelfGlanceWidget()
}

class LyricsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LyricsGlanceWidget()
}
