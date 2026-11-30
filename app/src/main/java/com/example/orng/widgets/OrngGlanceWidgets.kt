package com.example.orng.widgets

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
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
            .putInt("bg", toArgb(palette.bg))
            .putInt("surface", toArgb(palette.surface))
            .putInt("ink", toArgb(palette.ink))
            .putInt("accent", toArgb(palette.accent))
            .apply()
    }

    private fun prepareWidgetCoverFile(
        context: Context,
        title: String,
        artist: String,
        artUri: String?
    ): String = runCatching {
        val outFile = File(context.cacheDir, "widget_cover_active.png")
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bmp)
        var decoded: Bitmap? = null
        if (!artUri.isNullOrBlank()) {
            val uri = Uri.parse(artUri)
            decoded = if (uri.scheme == "file" && uri.path != null) {
                BitmapFactory.decodeFile(uri.path)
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
            canvas.drawRoundRect(RectF(28f, 28f, size - 28f, size - 28f), 28f, 28f, paint)
            val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.parseColor("#111111")
                style = Paint.Style.STROKE
                strokeWidth = 10f
            }
            canvas.drawRoundRect(RectF(28f, 28f, size - 28f, size - 28f), 28f, 28f, inkPaint)
            canvas.drawCircle(size / 2f, size / 2f, 54f, inkPaint)
        }
        FileOutputStream(outFile).use { fos ->
            bmp.compress(Bitmap.CompressFormat.PNG, 90, fos)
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
        val bgArgb = toArgb(palette.bg)
        val surfArgb = toArgb(palette.surface)
        val inkArgb = toArgb(palette.ink)
        val accArgb = toArgb(palette.accent)
        val acc2Argb = toArgb(palette.accent2)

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
            techBadge = sp.getString("badge", "FLAC · 24-bit · 48 kHz") ?: "FLAC · 24-bit · 48 kHz",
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

    private fun toArgb(color: Color): Int = android.graphics.Color.argb(
        255,
        (color.red * 255).toInt(),
        (color.green * 255).toInt(),
        (color.blue * 255).toInt()
    )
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

@Composable
private fun loadCoverBitmap(artPath: String?): Bitmap? {
    if (artPath.isNullOrBlank()) return null
    val f = File(artPath)
    if (!f.exists()) return null
    return runCatching { BitmapFactory.decodeFile(artPath) }.getOrNull()
}

@Composable
private fun BrutalShadowFrame(
    outerBg: Color,
    shadowColor: Color,
    faceBg: Color,
    outerCorner: Int = 22,
    innerCorner: Int = 18,
    paddingDp: Int = 6,
    onClick: Action? = null,
    content: @Composable () -> Unit
) {
    val rootMod = GlanceModifier
        .fillMaxSize()
        .background(outerBg)
        .cornerRadius(outerCorner.dp)
        .padding(paddingDp.dp)
        .then(if (onClick != null) GlanceModifier.clickable(onClick) else GlanceModifier)

    Box(modifier = rootMod) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(shadowColor)
                .cornerRadius(innerCorner.dp)
                .padding(end = 4.dp, bottom = 4.dp)
        ) {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(faceBg)
                    .cornerRadius((innerCorner - 2).dp)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                content()
            }
        }
    }
}

@Composable
private fun SignalMeterStrip(
    isPlaying: Boolean,
    activeColor: Color,
    idleColor: Color
) {
    Row(
        modifier = GlanceModifier.fillMaxWidth().height(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val weights = listOf(1f, 2f, 3f, 2f, 4f, 2f, 3f, 1f)
        weights.forEachIndexed { idx, _ ->
            val lit = isPlaying && idx < 6
            Box(
                modifier = GlanceModifier
                    .defaultWeight()
                    .fillMaxHeight()
                    .background(if (lit) activeColor else idleColor)
                    .cornerRadius(3.dp)
            ) {}
            if (idx < weights.lastIndex) Spacer(GlanceModifier.width(3.dp))
        }
    }
}

class NowPlayingGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "No track loaded"
            val artist = prefs[WidgetKeys.TRACK_ARTIST] ?: "Import music in BOUNZE!"
            val isPlaying = prefs[WidgetKeys.IS_PLAYING] ?: false
            val badge = prefs[WidgetKeys.TECH_BADGE] ?: "HI-RES · OFFLINE"
            val coverBmp = loadCoverBitmap(prefs[WidgetKeys.TRACK_ART_PATH])

            val lilacFrame = Color(0xFFCBB6FF)
            val creamCard = Color(0xFFF8F4E3)
            val ink = Color(0xFF141218)
            val acidLime = Color(0xFFCCFF00)

            BrutalShadowFrame(
                outerBg = lilacFrame,
                shadowColor = ink,
                faceBg = creamCard,
                onClick = actionStartActivity<MainActivity>()
            ) {
                Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (coverBmp != null) {
                        Image(
                            provider = ImageProvider(coverBmp),
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = GlanceModifier.size(54.dp).cornerRadius(10.dp)
                        )
                        Spacer(GlanceModifier.width(10.dp))
                    }
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = GlanceModifier
                                    .background(acidLime)
                                    .cornerRadius(6.dp)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text("BOUNZE!", style = TextStyle(color = ColorProvider(ink), fontSize = 8.sp, fontWeight = FontWeight.Bold))
                            }
                            Spacer(GlanceModifier.width(6.dp))
                            Text(badge, maxLines = 1, style = TextStyle(color = ColorProvider(ink.copy(alpha = 0.68f)), fontSize = 8.5.sp))
                        }
                        Spacer(GlanceModifier.height(3.dp))
                        Text(title, maxLines = 1, style = TextStyle(color = ColorProvider(ink), fontSize = 14.sp, fontWeight = FontWeight.Bold))
                        Text(artist, maxLines = 1, style = TextStyle(color = ColorProvider(ink.copy(alpha = 0.72f)), fontSize = 11.sp))
                    }
                }
                Spacer(GlanceModifier.height(6.dp))
                SignalMeterStrip(isPlaying = isPlaying, activeColor = ink, idleColor = Color(0xFFDCD6C4))
                Spacer(GlanceModifier.height(8.dp))
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = GlanceModifier
                            .background(Color(0xFFEDE7D3))
                            .cornerRadius(10.dp)
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                            .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "PREV")))
                    ) {
                        Text("◀◀", style = TextStyle(color = ColorProvider(ink), fontSize = 12.sp, fontWeight = FontWeight.Bold))
                    }
                    Spacer(GlanceModifier.width(10.dp))
                    Box(
                        modifier = GlanceModifier
                            .background(ink)
                            .cornerRadius(14.dp)
                            .padding(horizontal = 18.dp, vertical = 5.dp)
                            .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY")))
                    ) {
                        Text(
                            text = if (isPlaying) "PAUSE" else "PLAY",
                            style = TextStyle(color = ColorProvider(acidLime), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                    Spacer(GlanceModifier.width(10.dp))
                    Box(
                        modifier = GlanceModifier
                            .background(Color(0xFFEDE7D3))
                            .cornerRadius(10.dp)
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                            .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "NEXT")))
                    ) {
                        Text("▶▶", style = TextStyle(color = ColorProvider(ink), fontSize = 12.sp, fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

class IpodClassicGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "No track loaded"
            val artist = prefs[WidgetKeys.TRACK_ARTIST] ?: "BOUNZE!"
            val isPlaying = prefs[WidgetKeys.IS_PLAYING] ?: false
            val coverBmp = loadCoverBitmap(prefs[WidgetKeys.TRACK_ART_PATH])

            val shell = Color(0xFFF3F4F8)
            val lcd = Color(0xFFDCEBF7)
            val ink = Color(0xFF181A24)
            val wheel = Color(0xFFFFFFFF)

            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ink)
                    .cornerRadius(24.dp)
                    .padding(3.dp)
                    .clickable(actionStartActivity<MainActivity>())
            ) {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(shell)
                        .cornerRadius(21.dp)
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .background(ink)
                            .cornerRadius(13.dp)
                            .padding(2.dp)
                    ) {
                        Column(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .background(lcd)
                                .cornerRadius(11.dp)
                                .padding(8.dp)
                        ) {
                            Row(modifier = GlanceModifier.fillMaxWidth()) {
                                Text("BOUNZE! POD", style = TextStyle(color = ColorProvider(ink), fontSize = 8.sp, fontWeight = FontWeight.Bold))
                                Spacer(GlanceModifier.defaultWeight())
                                Text(if (isPlaying) "PLAY" else "STOP", style = TextStyle(color = ColorProvider(Color(0xFF3300FF)), fontSize = 8.sp, fontWeight = FontWeight.Bold))
                            }
                            Spacer(GlanceModifier.height(5.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (coverBmp != null) {
                                    Image(
                                        provider = ImageProvider(coverBmp),
                                        contentDescription = title,
                                        contentScale = ContentScale.Crop,
                                        modifier = GlanceModifier.size(36.dp).cornerRadius(6.dp)
                                    )
                                    Spacer(GlanceModifier.width(6.dp))
                                }
                                Column(modifier = GlanceModifier.defaultWeight()) {
                                    Text(title, maxLines = 1, style = TextStyle(color = ColorProvider(ink), fontSize = 12.sp, fontWeight = FontWeight.Bold))
                                    Text(artist, maxLines = 1, style = TextStyle(color = ColorProvider(ink.copy(alpha = 0.65f)), fontSize = 9.5.sp))
                                }
                            }
                        }
                    }
                    Spacer(GlanceModifier.height(10.dp))
                    Column(
                        modifier = GlanceModifier
                            .size(116.dp)
                            .background(ink)
                            .cornerRadius(58.dp)
                            .padding(2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = GlanceModifier
                                .fillMaxSize()
                                .background(wheel)
                                .cornerRadius(56.dp)
                                .padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("MENU", style = TextStyle(color = ColorProvider(ink.copy(alpha = 0.72f)), fontSize = 8.sp, fontWeight = FontWeight.Bold))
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
                                Spacer(GlanceModifier.width(6.dp))
                                Box(
                                    modifier = GlanceModifier
                                        .size(36.dp)
                                        .background(Color(0xFFD8DDF0))
                                        .cornerRadius(18.dp)
                                        .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY"))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("OK", style = TextStyle(color = ColorProvider(ink), fontSize = 9.sp, fontWeight = FontWeight.Bold))
                                }
                                Spacer(GlanceModifier.width(6.dp))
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
                                text = if (isPlaying) "II" else "▶",
                                modifier = GlanceModifier.clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY"))),
                                style = TextStyle(color = ColorProvider(ink), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }
}

class IpodMediumGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "No track loaded"
            val artist = prefs[WidgetKeys.TRACK_ARTIST] ?: "BOUNZE!"
            val isPlaying = prefs[WidgetKeys.IS_PLAYING] ?: false
            val coverBmp = loadCoverBitmap(prefs[WidgetKeys.TRACK_ART_PATH])
            val shell = Color(0xFFE7E2F7)
            val lcd = Color(0xFFFDFCF5)
            val ink = Color(0xFF181526)

            Row(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ink)
                    .cornerRadius(22.dp)
                    .padding(3.dp)
                    .clickable(actionStartActivity<MainActivity>())
            ) {
                Row(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(shell)
                        .cornerRadius(19.dp)
                        .padding(10.dp),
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
                                contentScale = ContentScale.Crop,
                                modifier = GlanceModifier.size(48.dp).cornerRadius(8.dp)
                            )
                            Spacer(GlanceModifier.width(8.dp))
                        }
                        Column(
                            modifier = GlanceModifier.defaultWeight(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("CLICK DECK", style = TextStyle(color = ColorProvider(Color(0xFF6B4FE0)), fontSize = 8.sp, fontWeight = FontWeight.Bold))
                            Text(title, maxLines = 1, style = TextStyle(color = ColorProvider(ink), fontSize = 13.sp, fontWeight = FontWeight.Bold))
                            Text(artist, maxLines = 1, style = TextStyle(color = ColorProvider(ink.copy(alpha = 0.65f)), fontSize = 10.sp))
                            Spacer(GlanceModifier.height(4.dp))
                            SignalMeterStrip(isPlaying = isPlaying, activeColor = Color(0xFF6B4FE0), idleColor = Color(0xFFE3DFF2))
                        }
                    }
                    Spacer(GlanceModifier.width(8.dp))
                    Column(
                        modifier = GlanceModifier
                            .size(86.dp)
                            .background(Color.White)
                            .cornerRadius(43.dp)
                            .padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("MENU", style = TextStyle(color = ColorProvider(ink.copy(alpha = 0.6f)), fontSize = 7.sp, fontWeight = FontWeight.Bold))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "◀",
                                modifier = GlanceModifier.padding(4.dp).clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "PREV"))),
                                style = TextStyle(color = ColorProvider(ink), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            )
                            Box(
                                modifier = GlanceModifier
                                    .size(30.dp)
                                    .background(Color(0xFFCCFF00))
                                    .cornerRadius(15.dp)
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

class VinylRecordGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "No track loaded"
            val artist = prefs[WidgetKeys.TRACK_ARTIST] ?: "Tap to spin vinyl"
            val isPlaying = prefs[WidgetKeys.IS_PLAYING] ?: false
            val coverBmp = loadCoverBitmap(prefs[WidgetKeys.TRACK_ART_PATH])
            val deckWood = Color(0xFFFAF1E4)
            val ink = Color(0xFF1A1614)
            val coral = Color(0xFFFF6B57)

            BrutalShadowFrame(
                outerBg = Color(0xFFFFB5A7),
                shadowColor = ink,
                faceBg = deckWood,
                onClick = actionStartActivity<MainActivity>()
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = GlanceModifier
                            .size(82.dp)
                            .background(Color(0xFF1D1B1C))
                            .cornerRadius(41.dp)
                            .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY"))),
                        contentAlignment = Alignment.Center
                    ) {
                        if (coverBmp != null) {
                            Image(
                                provider = ImageProvider(coverBmp),
                                contentDescription = title,
                                contentScale = ContentScale.Crop,
                                modifier = GlanceModifier.size(44.dp).cornerRadius(22.dp)
                            )
                        } else {
                            Box(
                                modifier = GlanceModifier
                                    .size(34.dp)
                                    .background(coral)
                                    .cornerRadius(17.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = GlanceModifier
                                        .size(10.dp)
                                        .background(deckWood)
                                        .cornerRadius(5.dp)
                                ) {}
                            }
                        }
                    }
                    Spacer(GlanceModifier.width(12.dp))
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = if (isPlaying) "33 RPM · SPINNING" else "TURNTABLE · PAUSED",
                            style = TextStyle(color = ColorProvider(coral), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        )
                        Spacer(GlanceModifier.height(3.dp))
                        Text(title, maxLines = 1, style = TextStyle(color = ColorProvider(ink), fontSize = 15.sp, fontWeight = FontWeight.Bold))
                        Text(artist, maxLines = 1, style = TextStyle(color = ColorProvider(ink.copy(alpha = 0.68f)), fontSize = 11.sp))
                        Spacer(GlanceModifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "◀◀",
                                modifier = GlanceModifier.padding(end = 10.dp).clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "PREV"))),
                                style = TextStyle(color = ColorProvider(ink), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            )
                            Box(
                                modifier = GlanceModifier
                                    .background(ink)
                                    .cornerRadius(10.dp)
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                                    .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY")))
                            ) {
                                Text(if (isPlaying) "STOP" else "SPIN", style = TextStyle(color = ColorProvider(Color.White), fontSize = 10.sp, fontWeight = FontWeight.Bold))
                            }
                            Text(
                                text = "▶▶",
                                modifier = GlanceModifier.padding(start = 10.dp).clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "NEXT"))),
                                style = TextStyle(color = ColorProvider(ink), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }
}

class CompactVinylGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "Vinyl Mini"
            val isPlaying = prefs[WidgetKeys.IS_PLAYING] ?: false
            val pinkSleeve = Color(0xFFFFD6EC)
            val ink = Color(0xFF1A1424)

            BrutalShadowFrame(
                outerBg = pinkSleeve,
                shadowColor = ink,
                faceBg = pinkSleeve,
                paddingDp = 4,
                onClick = actionStartActivity<MainActivity>()
            ) {
                Column(
                    modifier = GlanceModifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = GlanceModifier
                            .size(64.dp)
                            .background(Color(0xFF1B191E))
                            .cornerRadius(32.dp)
                            .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY"))),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = GlanceModifier
                                .size(28.dp)
                                .background(Color(0xFFC9B5FF))
                                .cornerRadius(14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(if (isPlaying) "II" else "▶", style = TextStyle(color = ColorProvider(ink), fontSize = 10.sp, fontWeight = FontWeight.Bold))
                        }
                    }
                    Spacer(GlanceModifier.height(6.dp))
                    Text(title, maxLines = 1, style = TextStyle(color = ColorProvider(ink), fontSize = 11.sp, fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

class Y2kWindowGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "Y2K Pop-Up Deck"
            val artist = prefs[WidgetKeys.TRACK_ARTIST] ?: "BOUNZE!"
            val isPlaying = prefs[WidgetKeys.IS_PLAYING] ?: false
            val coverBmp = loadCoverBitmap(prefs[WidgetKeys.TRACK_ART_PATH])
            val headerLilac = Color(0xFFCBAEE9)
            val creamBody = Color(0xFFFAF9EC)
            val deepPlum = Color(0xFF422258)
            val bubblePink = Color(0xFFEC72B6)

            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(deepPlum)
                    .cornerRadius(18.dp)
                    .padding(start = 2.dp, top = 2.dp, end = 5.dp, bottom = 5.dp)
                    .clickable(actionStartActivity<MainActivity>())
            ) {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(creamBody)
                        .cornerRadius(16.dp)
                ) {
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .background(headerLilac)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("III  BOUNZE.EXE", style = TextStyle(color = ColorProvider(deepPlum), fontSize = 9.sp, fontWeight = FontWeight.Bold))
                        Spacer(GlanceModifier.defaultWeight())
                        Text("_  []  X", style = TextStyle(color = ColorProvider(deepPlum), fontSize = 9.sp, fontWeight = FontWeight.Bold))
                    }
                    Column(
                        modifier = GlanceModifier.fillMaxSize().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (coverBmp != null) {
                                Image(
                                    provider = ImageProvider(coverBmp),
                                    contentDescription = title,
                                    contentScale = ContentScale.Crop,
                                    modifier = GlanceModifier.size(40.dp).cornerRadius(6.dp)
                                )
                                Spacer(GlanceModifier.width(8.dp))
                            }
                            Column(modifier = GlanceModifier.defaultWeight()) {
                                Text(title, maxLines = 1, style = TextStyle(color = ColorProvider(deepPlum), fontSize = 13.sp, fontWeight = FontWeight.Bold))
                                Text(artist, maxLines = 1, style = TextStyle(color = ColorProvider(deepPlum.copy(alpha = 0.72f)), fontSize = 10.5.sp))
                            }
                        }
                        Spacer(GlanceModifier.height(6.dp))
                        SignalMeterStrip(isPlaying = isPlaying, activeColor = bubblePink, idleColor = Color(0xFFE6DFF2))
                        Spacer(GlanceModifier.height(8.dp))
                        Row(
                            modifier = GlanceModifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "◀◀",
                                modifier = GlanceModifier.padding(horizontal = 10.dp).clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "PREV"))),
                                style = TextStyle(color = ColorProvider(deepPlum), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            )
                            Box(
                                modifier = GlanceModifier
                                    .background(bubblePink)
                                    .cornerRadius(8.dp)
                                    .padding(horizontal = 14.dp, vertical = 4.dp)
                                    .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY")))
                            ) {
                                Text(if (isPlaying) "PAUSE" else "PLAY", style = TextStyle(color = ColorProvider(creamBody), fontSize = 11.sp, fontWeight = FontWeight.Bold))
                            }
                            Text(
                                text = "▶▶",
                                modifier = GlanceModifier.padding(horizontal = 10.dp).clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "NEXT"))),
                                style = TextStyle(color = ColorProvider(deepPlum), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }
}

class TechTelemetryGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "STANDBY"
            val artist = prefs[WidgetKeys.TRACK_ARTIST] ?: "OFFLINE SIGNAL"
            val badge = prefs[WidgetKeys.TECH_BADGE] ?: "24-BIT · 48 KHZ"
            val isPlaying = prefs[WidgetKeys.IS_PLAYING] ?: false
            val obsidian = Color(0xFF0E0F12)
            val signalLime = Color(0xFFD6FF33)
            val paper = Color(0xFFF3F4F6)

            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(obsidian)
                    .cornerRadius(16.dp)
                    .padding(12.dp)
                    .clickable(actionStartActivity<MainActivity>()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = GlanceModifier
                            .background(signalLime)
                            .cornerRadius(4.dp)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text("BOUNZE! // 01", style = TextStyle(color = ColorProvider(obsidian), fontSize = 9.sp, fontWeight = FontWeight.Bold))
                    }
                    Spacer(GlanceModifier.defaultWeight())
                    Text(badge, maxLines = 1, style = TextStyle(color = ColorProvider(signalLime), fontSize = 9.sp, fontWeight = FontWeight.Bold))
                }
                Spacer(GlanceModifier.height(6.dp))
                Text(title.uppercase(), maxLines = 1, style = TextStyle(color = ColorProvider(paper), fontSize = 14.sp, fontWeight = FontWeight.Bold))
                Text(artist, maxLines = 1, style = TextStyle(color = ColorProvider(paper.copy(alpha = 0.65f)), fontSize = 11.sp))
                Spacer(GlanceModifier.height(6.dp))
                SignalMeterStrip(isPlaying = isPlaying, activeColor = signalLime, idleColor = Color(0xFF252834))
                Spacer(GlanceModifier.height(8.dp))
                Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = GlanceModifier
                            .background(Color(0xFF20222A))
                            .cornerRadius(6.dp)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "PREV")))
                    ) {
                        Text("PREV", style = TextStyle(color = ColorProvider(paper), fontSize = 10.sp, fontWeight = FontWeight.Bold))
                    }
                    Spacer(GlanceModifier.width(6.dp))
                    Box(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .background(signalLime)
                            .cornerRadius(6.dp)
                            .padding(vertical = 5.dp)
                            .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY"))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(if (isPlaying) "HOLD // PAUSE" else "ENGAGE // PLAY", style = TextStyle(color = ColorProvider(obsidian), fontSize = 10.sp, fontWeight = FontWeight.Bold))
                    }
                    Spacer(GlanceModifier.width(6.dp))
                    Box(
                        modifier = GlanceModifier
                            .background(Color(0xFF20222A))
                            .cornerRadius(6.dp)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "NEXT")))
                    ) {
                        Text("NEXT", style = TextStyle(color = ColorProvider(paper), fontSize = 10.sp, fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

class CandyBentoGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "Acid Lime Deck"
            val artist = prefs[WidgetKeys.TRACK_ARTIST] ?: "BOUNZE!"
            val isPlaying = prefs[WidgetKeys.IS_PLAYING] ?: false
            val acidLime = Color(0xFFCCFF00)
            val lavender = Color(0xFFC9B5FF)
            val ink = Color(0xFF141218)

            BrutalShadowFrame(
                outerBg = Color(0xFFFFFBF2),
                shadowColor = ink,
                faceBg = Color(0xFFFFFBF2),
                paddingDp = 4,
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
                            .background(lavender)
                            .cornerRadius(12.dp)
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("BENTO AUDIO", style = TextStyle(color = ColorProvider(ink), fontSize = 8.sp, fontWeight = FontWeight.Bold))
                        Spacer(GlanceModifier.height(4.dp))
                        Text(title, maxLines = 2, style = TextStyle(color = ColorProvider(ink), fontSize = 13.sp, fontWeight = FontWeight.Bold))
                        Text(artist, maxLines = 1, style = TextStyle(color = ColorProvider(ink.copy(alpha = 0.72f)), fontSize = 10.sp))
                    }
                    Spacer(GlanceModifier.width(8.dp))
                    Column(
                        modifier = GlanceModifier
                            .width(84.dp)
                            .fillMaxHeight()
                            .background(acidLime)
                            .cornerRadius(12.dp)
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .background(ink)
                                .cornerRadius(10.dp)
                                .padding(vertical = 8.dp)
                                .clickable(actionRunCallback<WidgetControlActionCallback>(actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_PLAY"))),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(if (isPlaying) "PAUSE" else "PLAY", style = TextStyle(color = ColorProvider(acidLime), fontSize = 10.sp, fontWeight = FontWeight.Bold))
                        }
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

class CompanionTimerGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val colors = readWidgetColors(prefs)
            val timer = prefs[WidgetKeys.TIMER_TEXT] ?: "25:00"
            val timerRunning = prefs[WidgetKeys.TIMER_RUNNING] ?: false

            BrutalShadowFrame(
                outerBg = colors.accent2,
                shadowColor = colors.ink,
                faceBg = colors.bg,
                onClick = actionStartActivity<MainActivity>()
            ) {
                Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "FOCUS SESSION",
                        maxLines = 1,
                        style = TextStyle(color = ColorProvider(colors.ink), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    )
                    Spacer(GlanceModifier.defaultWeight())
                    Text(
                        text = if (timerRunning) "RUNNING" else "STANDBY",
                        style = TextStyle(color = ColorProvider(colors.accent), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    )
                }
                Spacer(GlanceModifier.height(8.dp))
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .background(colors.surface)
                        .cornerRadius(14.dp)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "STUDY TIMER",
                            style = TextStyle(color = ColorProvider(colors.ink.copy(alpha = 0.65f)), fontSize = 9.sp)
                        )
                        Text(
                            text = timer,
                            style = TextStyle(color = ColorProvider(colors.ink), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                    Spacer(GlanceModifier.defaultWeight())
                    Box(
                        modifier = GlanceModifier
                            .background(colors.accent)
                            .cornerRadius(12.dp)
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .clickable(
                                actionRunCallback<WidgetControlActionCallback>(
                                    actionParametersOf(WidgetControlActionCallback.KEY_CMD to "TOGGLE_TIMER")
                                )
                            )
                    ) {
                        Text(
                            text = if (timerRunning) "PAUSE" else "FOCUS",
                            style = TextStyle(color = ColorProvider(Color.White), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

class MiniBookshelfGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val colors = readWidgetColors(prefs)
            val raw = prefs[WidgetKeys.SHELF_ALBUMS] ?: ""
            val albums = raw.split("||").filter { it.isNotBlank() }.take(4)
                .ifEmpty { listOf("Import", "Local", "Audio", "Shelf") }

            BrutalShadowFrame(
                outerBg = colors.surface,
                shadowColor = colors.ink,
                faceBg = colors.bg
            ) {
                Text(
                    text = "ALBUM SHELF · TAP TO PLAY",
                    style = TextStyle(color = ColorProvider(colors.ink.copy(alpha = 0.72f)), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                )
                Spacer(GlanceModifier.height(8.dp))
                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    albums.forEachIndexed { idx, album ->
                        Box(
                            modifier = GlanceModifier
                                .defaultWeight()
                                .background(if (idx % 2 == 0) colors.surface else colors.accent2)
                                .cornerRadius(10.dp)
                                .padding(8.dp)
                                .clickable(
                                    actionRunCallback<WidgetControlActionCallback>(
                                        actionParametersOf(
                                            WidgetControlActionCallback.KEY_CMD to "PLAY_ALBUM",
                                            WidgetControlActionCallback.KEY_ARG to album
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = album.take(12),
                                maxLines = 2,
                                style = TextStyle(color = ColorProvider(colors.ink), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            )
                        }
                        if (idx < albums.lastIndex) Spacer(GlanceModifier.width(6.dp))
                    }
                }
            }
        }
    }
}

class LyricsGlanceWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val colors = readWidgetColors(prefs)
            val title = prefs[WidgetKeys.TRACK_TITLE] ?: "No track loaded"
            val cur = prefs[WidgetKeys.LYRIC_CURRENT] ?: "Play a track to display live synced lyrics"
            val next = prefs[WidgetKeys.LYRIC_NEXT] ?: ""

            BrutalShadowFrame(
                outerBg = colors.accent,
                shadowColor = colors.ink,
                faceBg = colors.bg,
                onClick = actionStartActivity<MainActivity>()
            ) {
                Text(
                    text = "LYRICS · $title",
                    maxLines = 1,
                    style = TextStyle(color = ColorProvider(colors.accent), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                )
                Spacer(GlanceModifier.height(6.dp))
                Column(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .background(colors.surface)
                        .cornerRadius(14.dp)
                        .padding(10.dp)
                ) {
                    Text(
                        text = cur,
                        maxLines = 2,
                        style = TextStyle(color = ColorProvider(colors.ink), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    )
                    if (next.isNotBlank()) {
                        Spacer(GlanceModifier.height(4.dp))
                        Text(
                            text = next,
                            maxLines = 1,
                            style = TextStyle(color = ColorProvider(colors.ink.copy(alpha = 0.65f)), fontSize = 12.sp)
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
