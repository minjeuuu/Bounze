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
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs

object WidgetKeys {
    val TRACK_TITLE = stringPreferencesKey("w_track_title")
    val TRACK_ARTIST = stringPreferencesKey("w_track_artist")
    val TRACK_ART_PATH = stringPreferencesKey("w_track_art_path")
    val IS_PLAYING = booleanPreferencesKey("w_is_playing")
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
        artPath: String = ""
    ) {
        val palette = OrngThemes.byId(themeId)
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putString("title", title)
            .putString("artist", artist)
            .putString("artPath", artPath)
            .putBoolean("playing", isPlaying)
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

    private fun prepareWidgetCoverFile(
        context: Context,
        title: String,
        artist: String,
        artUri: String?
    ): String = runCatching {
        val outFile = File(context.cacheDir, "widget_cover_active.png")
        val size = 300
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bmp)
        var decoded: Bitmap? = null
        if (!artUri.isNullOrBlank()) {
            val uri = Uri.parse(artUri)
            decoded = if (uri.scheme == "file" && uri.path != null) {
                BitmapFactory.decodeFile(uri.path)
            } else if (File(artUri).exists()) {
                BitmapFactory.decodeFile(artUri)
            } else {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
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
            val accentCol = seedColors[(hash / 7) % seedColors.size]
            canvas.drawColor(bgCol)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentCol }
            canvas.drawRoundRect(RectF(28f, 28f, size - 28f, size - 28f), 30f, 30f, paint)
            val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.parseColor("#111111")
                style = Paint.Style.STROKE
                strokeWidth = 10f
            }
            canvas.drawRoundRect(RectF(28f, 28f, size - 28f, size - 28f), 30f, 30f, inkPaint)
            canvas.drawCircle(size / 2f, size / 2f, 58f, inkPaint)
            canvas.drawCircle(
                size / 2f,
                size / 2f,
                16f,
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
        artUri: String? = null
    ) {
        val artPath = withContext(Dispatchers.IO) {
            if (artUri != null) {
                prepareWidgetCoverFile(context, title, artist, artUri)
            } else {
                val existing = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                    .getString("artPath", "") ?: ""
                if (existing.isNotBlank() && File(existing).exists()) existing
                else prepareWidgetCoverFile(context, title, artist, null)
            }
        }
        saveBridgeState(
            context, title, artist, isPlaying, techBadge,
            lyricCurrent, lyricNext, buddyName, coins,
            timerText, timerRunning, shelfAlbums, themeId, artPath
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
            artUri = sp.getString("artPath", null)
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

        if (cmd == "TOGGLE_PLAY") {
            updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                val mutable = prefs.toMutablePreferences()
                mutable[WidgetKeys.IS_PLAYING] = !(prefs[WidgetKeys.IS_PLAYING] ?: false)
                mutable
            }
            listOf(
                NowPlayingGlanceWidget(),
                IpodClassicGlanceWidget(),
                IpodMediumGlanceWidget(),
                VinylRecordGlanceWidget(),
                CompactVinylGlanceWidget(),
                Y2kWindowGlanceWidget(),
                TechTelemetryGlanceWidget(),
                CandyBentoGlanceWidget()
            ).forEach { w -> runCatching { w.updateAll(context) } }
        } else if (cmd == "TOGGLE_TIMER") {
            updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                val mutable = prefs.toMutablePreferences()
                mutable[WidgetKeys.TIMER_RUNNING] = !(prefs[WidgetKeys.TIMER_RUNNING] ?: false)
                mutable
            }
            runCatching { CompanionTimerGlanceWidget().updateAll(context) }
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

    // Hard Neo-Brutalist offset shadow
    c.drawRoundRect(
        RectF(14f, 14f, size.toFloat(), size.toFloat()),
        28f, 28f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = borderArgb }
    )

    // Rounded album cover
    val artRect = RectF(4f, 4f, (size - 14).toFloat(), (size - 14).toFloat())
    val shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    val matrix = Matrix().apply { setTranslate(4f, 4f) }
    shader.setLocalMatrix(matrix)
    c.drawRoundRect(artRect, 26f, 26f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader })

    // Thick black Neo-Brutalist outline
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

private fun renderVinylDiscBitmap(artPath: String?, labelFallbackArgb: Int): Bitmap {
    val size = 280
    val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(out)
    val cx = size / 2f
    val cy = size / 2f
    val outerR = size * 0.45f

    // Offset hard shadow behind disc
    c.drawCircle(cx + 8f, cy + 8f, outerR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#111111") })

    // Vinyl base
    c.drawCircle(cx, cy, outerR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#141418") })

    // Concentric micro-grooves
    val groovePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#2D2D38")
        style = Paint.Style.STROKE
        strokeWidth = 2.2f
    }
    for (i in 1..10) {
        c.drawCircle(cx, cy, outerR * (0.46f + i * 0.048f), groovePaint)
    }

    // Specular light sheen arcs
    val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(52, 255, 255, 255)
        style = Paint.Style.STROKE
        strokeWidth = 16f
    }
    val sheenOval = RectF(cx - outerR * 0.76f, cy - outerR * 0.76f, cx + outerR * 0.76f, cy + outerR * 0.76f)
    c.drawArc(sheenOval, -48f, 36f, false, sheenPaint)
    c.drawArc(sheenOval, 132f, 36f, false, sheenPaint)

    // Center label (album art or fallback color)
    val labelR = outerR * 0.43f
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

    // Label ring & spindle hole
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

    // Outer rim stroke
    c.drawCircle(cx, cy, outerR, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#111111")
        style = Paint.Style.STROKE
        strokeWidth = 6.5f
    })
    return out
}

private fun renderIpodWheelBitmap(centerColorArgb: Int): Bitmap {
    val size = 240
    val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(out)
    val cx = size / 2f
    val cy = size / 2f
    val r = size * 0.45f

    // Hard offset shadow
    c.drawCircle(cx + 6f, cy + 6f, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#111111") })
    // White wheel body
    c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#FFFFFF") })
    c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#111111")
        style = Paint.Style.STROKE
        strokeWidth = 7f
    })
    // Concave center button
    val innerR = r * 0.38f
    c.drawCircle(cx, cy, innerR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = centerColorArgb })
    c.drawCircle(cx, cy, innerR, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#111111")
        style = Paint.Style.STROKE
        strokeWidth = 6f
    })
    return out
}

private fun renderBrutalButtonBitmap(
    faceColor: Color,
    borderColor: Color = Color(0xFF111111),
    cornerRadius: Float = 26f
): Bitmap {
    val w = 240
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

    // Hard offset shadow
    c.drawRoundRect(
        RectF(shadowOff, shadowOff, w.toFloat(), h.toFloat()),
        corner, corner,
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = borderColor.toArgb() }
    )

    // Main card face
    val faceRect = RectF(4f, 4f, w - shadowOff, h - shadowOff)
    c.drawRoundRect(
        faceRect, corner, corner,
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = faceColor.toArgb() }
    )

    // Optional top header strip (for Y2K / Window / Headered cards)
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

    // Subtle Neo-Brutalist dot-grid texture
    if (dotPattern) {
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(26, 17, 17, 17)
        }
        val startY = if (headerColor != null) (faceRect.top + faceRect.height() * headerHeightRatio + 22f) else 28f
        var y = startY
        while (y < faceRect.bottom - 20f) {
            var x = 28f
            while (x < faceRect.right - 20f) {
                c.drawCircle(x, y, 2.5f, dotPaint)
                x += 28f
            }
            y += 28f
        }
    }

    // Thick Neo-Brutalist outline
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
private fun SignalMeterStrip(
    isPlaying: Boolean,
    activeColor: Color,
    idleColor: Color
) {
    Row(
        modifier = GlanceModifier.fillMaxWidth().height(7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (idx in 0 until 12) {
            val lit = isPlaying && idx < 8
            Box(
                modifier = GlanceModifier
                    .defaultWeight()
                    .fillMaxHeight()
                    .background(if (lit) activeColor else idleColor)
                    .cornerRadius(3.dp)
            ) {}
            if (idx < 11) Spacer(GlanceModifier.width(3.dp))
        }
    }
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
            val badge = prefs[WidgetKeys.TECH_BADGE] ?: "FLAC · 24-BIT"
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
                            modifier = GlanceModifier.size(66.dp)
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
                Spacer(GlanceModifier.height(8.dp))
                SignalMeterStrip(isPlaying = isPlaying, activeColor = ink, idleColor = Color(0xFFE5DFCE))
                Spacer(GlanceModifier.height(8.dp))
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BrutalWidgetButton(
                        text = "◀◀",
                        faceColor = Color(0xFFFFD84D),
                        textColor = ink,
                        modifier = GlanceModifier.width(56.dp),
                        onClick = actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "PREV"))
                    )
                    Spacer(GlanceModifier.width(8.dp))
                    BrutalWidgetButton(
                        text = if (isPlaying) "II PAUSE" else "▶ PLAY",
                        faceColor = acidLime,
                        textColor = ink,
                        modifier = GlanceModifier.defaultWeight(),
                        onClick = actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY"))
                    )
                    Spacer(GlanceModifier.width(8.dp))
                    BrutalWidgetButton(
                        text = "▶▶",
                        faceColor = Color(0xFFFF9DE2),
                        textColor = ink,
                        modifier = GlanceModifier.width(56.dp),
                        onClick = actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "NEXT"))
                    )
                }
            }
        }
    }
}

// =========================================================================
// 2. IPOD CLASSIC VERTICAL DECK (HARDWARE WHEEL BITMAP)
// =========================================================================

class IpodClassicGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "No track loaded"
            val artist = prefs[WidgetKeys.TRACK_ARTIST] ?: "BOUNZE!"
            val isPlaying = prefs[WidgetKeys.IS_PLAYING] ?: false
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
                                Text(if (isPlaying) "▶ PLAY" else "II STOP", style = TextStyle(color = ColorProvider(Color(0xFF1D6CE0)), fontSize = 8.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace))
                            }
                            Spacer(GlanceModifier.height(5.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (coverBmp != null) {
                                    Image(
                                        provider = ImageProvider(coverBmp),
                                        contentDescription = title,
                                        contentScale = ContentScale.Fit,
                                        modifier = GlanceModifier.size(40.dp)
                                    )
                                    Spacer(GlanceModifier.width(7.dp))
                                }
                                Column(modifier = GlanceModifier.defaultWeight()) {
                                    Text(title, maxLines = 1, style = TextStyle(color = ColorProvider(ink), fontSize = 12.sp, fontWeight = FontWeight.Bold))
                                    Text(artist, maxLines = 1, style = TextStyle(color = ColorProvider(ink.copy(alpha = 0.68f)), fontSize = 9.5.sp))
                                }
                            }
                        }
                    }
                    Spacer(GlanceModifier.height(10.dp))
                    Box(
                        modifier = GlanceModifier.size(118.dp),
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
                                    text = "◀◀",
                                    modifier = GlanceModifier
                                        .padding(4.dp)
                                        .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "PREV"))),
                                    style = TextStyle(color = ColorProvider(ink), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                )
                                Spacer(GlanceModifier.width(8.dp))
                                Box(
                                    modifier = GlanceModifier
                                        .size(34.dp)
                                        .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY"))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(if (isPlaying) "II" else "▶", style = TextStyle(color = ColorProvider(ink), fontSize = 11.sp, fontWeight = FontWeight.Bold))
                                }
                                Spacer(GlanceModifier.width(8.dp))
                                Text(
                                    text = "▶▶",
                                    modifier = GlanceModifier
                                        .padding(4.dp)
                                        .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "NEXT"))),
                                    style = TextStyle(color = ColorProvider(ink), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                )
                            }
                            Spacer(GlanceModifier.height(5.dp))
                            Text(
                                text = "▶II",
                                modifier = GlanceModifier.clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY"))),
                                style = TextStyle(color = ColorProvider(ink.copy(alpha = 0.72f)), fontSize = 9.sp, fontWeight = FontWeight.Bold)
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
                                modifier = GlanceModifier.size(52.dp)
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
                            Spacer(GlanceModifier.height(5.dp))
                            SignalMeterStrip(isPlaying = isPlaying, activeColor = Color(0xFF6B4FE0), idleColor = Color(0xFFE3DFF2))
                        }
                    }
                    Spacer(GlanceModifier.width(8.dp))
                    Box(
                        modifier = GlanceModifier.size(88.dp),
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
                                    text = "◀",
                                    modifier = GlanceModifier.padding(4.dp).clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "PREV"))),
                                    style = TextStyle(color = ColorProvider(ink), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                )
                                Box(
                                    modifier = GlanceModifier
                                        .size(28.dp)
                                        .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY"))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(if (isPlaying) "II" else "▶", style = TextStyle(color = ColorProvider(ink), fontSize = 10.sp, fontWeight = FontWeight.Bold))
                                }
                                Text(
                                    text = "▶",
                                    modifier = GlanceModifier.padding(4.dp).clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "NEXT"))),
                                    style = TextStyle(color = ColorProvider(ink), fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
// 4. VINYL TURNTABLE WIDE DECK
// =========================================================================

class VinylRecordGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "No track loaded"
            val artist = prefs[WidgetKeys.TRACK_ARTIST] ?: "Tap to spin vinyl"
            val isPlaying = prefs[WidgetKeys.IS_PLAYING] ?: false
            val vinylBmp = renderVinylDiscBitmap(prefs[WidgetKeys.TRACK_ART_PATH], android.graphics.Color.parseColor("#FF6B57"))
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
                        contentDescription = "Vinyl record",
                        contentScale = ContentScale.Fit,
                        modifier = GlanceModifier
                            .size(94.dp)
                            .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY")))
                    )
                    Spacer(GlanceModifier.width(12.dp))
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = if (isPlaying) "33⅓ RPM · SPINNING" else "TURNTABLE · PAUSED",
                            style = TextStyle(color = ColorProvider(coral), fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        )
                        Spacer(GlanceModifier.height(3.dp))
                        Text(title, maxLines = 1, style = TextStyle(color = ColorProvider(ink), fontSize = 15.sp, fontWeight = FontWeight.Bold))
                        Text(artist, maxLines = 1, style = TextStyle(color = ColorProvider(ink.copy(alpha = 0.68f)), fontSize = 11.sp))
                        Spacer(GlanceModifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BrutalWidgetButton(
                                text = "◀◀",
                                faceColor = Color(0xFFFFD84D),
                                textColor = ink,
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
                            BrutalWidgetButton(
                                text = "▶▶",
                                faceColor = Color(0xFFFF9DE2),
                                textColor = ink,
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
// 5. COMPACT VINYL SQUARE WIDGET
// =========================================================================

class CompactVinylGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "BOUNZE! Vinyl"
            val vinylBmp = renderVinylDiscBitmap(prefs[WidgetKeys.TRACK_ART_PATH], android.graphics.Color.parseColor("#C9B5FF"))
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
                        provider = ImageProvider(vinylBmp),
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        modifier = GlanceModifier
                            .size(78.dp)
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
                Spacer(GlanceModifier.height(10.dp))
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
                Spacer(GlanceModifier.height(7.dp))
                SignalMeterStrip(isPlaying = isPlaying, activeColor = bubblePink, idleColor = Color(0xFFE6DFF2))
                Spacer(GlanceModifier.height(8.dp))
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BrutalWidgetButton(
                        text = "◀◀",
                        faceColor = headerLilac,
                        textColor = deepPlum,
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
                    BrutalWidgetButton(
                        text = "▶▶",
                        faceColor = headerLilac,
                        textColor = deepPlum,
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
// 7. OBSIDIAN TECH TELEMETRY DECK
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
                    Box(
                        modifier = GlanceModifier
                            .background(signalLime)
                            .cornerRadius(4.dp)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text("BOUNZE! // 01", style = TextStyle(color = ColorProvider(obsidian), fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace))
                    }
                    Spacer(GlanceModifier.defaultWeight())
                    Text(badge, maxLines = 1, style = TextStyle(color = ColorProvider(signalLime), fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace))
                }
                Spacer(GlanceModifier.height(6.dp))
                Text(title.uppercase(), maxLines = 1, style = TextStyle(color = ColorProvider(paper), fontSize = 14.sp, fontWeight = FontWeight.Bold))
                Text(artist, maxLines = 1, style = TextStyle(color = ColorProvider(paper.copy(alpha = 0.65f)), fontSize = 11.sp))
                Spacer(GlanceModifier.height(7.dp))
                SignalMeterStrip(isPlaying = isPlaying, activeColor = signalLime, idleColor = Color(0xFF252834))
                Spacer(GlanceModifier.height(8.dp))
                Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    BrutalWidgetButton(
                        text = "PREV",
                        faceColor = Color(0xFF20222A),
                        textColor = paper,
                        borderColor = signalLime,
                        heightDp = 28.dp,
                        fontSizeSp = 9.5f,
                        modifier = GlanceModifier.width(58.dp),
                        onClick = actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "PREV"))
                    )
                    Spacer(GlanceModifier.width(6.dp))
                    BrutalWidgetButton(
                        text = if (isPlaying) "PAUSE" else "ENGAGE",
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
                        modifier = GlanceModifier.width(58.dp),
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
                                modifier = GlanceModifier.size(46.dp)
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
                            Text(
                                text = "◀",
                                modifier = GlanceModifier.padding(horizontal = 6.dp).clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "PREV"))),
                                style = TextStyle(color = ColorProvider(ink), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "▶",
                                modifier = GlanceModifier.padding(horizontal = 6.dp).clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "NEXT"))),
                                style = TextStyle(color = ColorProvider(ink), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 9. FOCUS / STUDY TIMER WIDGET
// =========================================================================

class CompanionTimerGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val colors = readWidgetColors(prefs)
            val timer = prefs[WidgetKeys.TIMER_TEXT] ?: "25:00"
            val timerRunning = prefs[WidgetKeys.TIMER_RUNNING] ?: false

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
                        text = if (timerRunning) "RUNNING" else "STANDBY",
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
                    Column {
                        Text(
                            text = "STUDY TIMER",
                            style = TextStyle(color = ColorProvider(colors.ink.copy(alpha = 0.65f)), fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                        )
                        Text(
                            text = timer,
                            style = TextStyle(color = ColorProvider(colors.ink), fontSize = 24.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        )
                    }
                    Spacer(GlanceModifier.defaultWeight())
                    BrutalWidgetButton(
                        text = if (timerRunning) "PAUSE" else "FOCUS",
                        faceColor = Color(0xFFCCFF00),
                        textColor = Color(0xFF111111),
                        heightDp = 34.dp,
                        modifier = GlanceModifier.width(74.dp),
                        onClick = actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_TIMER"))
                    )
                }
            }
        }
    }
}

// =========================================================================
// 10. MINI ALBUM BOOKSHELF WIDGET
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
                Text(
                    text = "BOUNZE! SHELF · TAP TO PLAY",
                    style = TextStyle(color = ColorProvider(colors.ink.copy(alpha = 0.75f)), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                )
                Spacer(GlanceModifier.height(8.dp))
                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    albums.forEachIndexed { idx, album ->
                        BrutalWidgetButton(
                            text = album.take(9),
                            faceColor = pastels[idx % pastels.size],
                            textColor = Color(0xFF111111),
                            heightDp = 42.dp,
                            fontSizeSp = 10f,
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
            }
        }
    }
}

// =========================================================================
// 11. LIVE SYNCED LYRICS WIDGET
// =========================================================================

class LyricsGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "No track loaded"
            val cur = prefs[WidgetKeys.LYRIC_CURRENT] ?: "Play a track to display live synced lyrics"
            val next = prefs[WidgetKeys.LYRIC_NEXT] ?: ""
            val ink = Color(0xFF111111)

            BrutalGraphicFrame(
                faceColor = Color(0xFFCCFF00),
                borderColor = ink,
                dotPattern = true,
                onClick = actionStartActivity<MainActivity>()
            ) {
                Text(
                    text = "LYRICS // ${title.uppercase()}",
                    maxLines = 1,
                    style = TextStyle(color = ColorProvider(ink), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                )
                Spacer(GlanceModifier.height(6.dp))
                Column(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .background(Color(0xFFFFFBF0))
                        .cornerRadius(12.dp)
                        .padding(10.dp)
                ) {
                    Text(
                        text = cur,
                        maxLines = 2,
                        style = TextStyle(color = ColorProvider(ink), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    )
                    if (next.isNotBlank()) {
                        Spacer(GlanceModifier.height(4.dp))
                        Text(
                            text = next,
                            maxLines = 1,
                            style = TextStyle(color = ColorProvider(ink.copy(alpha = 0.62f)), fontSize = 11.5.sp)
                        )
                    }
                }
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
