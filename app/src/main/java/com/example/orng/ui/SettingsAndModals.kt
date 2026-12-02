package com.example.orng.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SpeakerGroup
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import coil.compose.AsyncImage
import com.example.orng.PlaybackUiState
import com.example.orng.auth.GoogleAccountSnapshot
import com.example.orng.data.OrngSettingsState
import com.example.orng.data.SeekbarStyle
import com.example.orng.data.TrackEntity
import com.example.orng.lyrics.LyricsProvider
import com.example.orng.lyrics.LyricsTranslator
import com.example.orng.online.BounzeOnlineService
import com.example.orng.online.OnlineMetadataMatch
import com.example.ui.theme.AlbumArtPastelExtractor
import com.example.ui.theme.FontPairing
import com.example.ui.theme.LocalOrngTokens
import com.example.ui.theme.OrngThemes
import kotlinx.coroutines.launch
import java.io.File
import java.util.Calendar
import java.util.Locale

private data class SettingsCategorySpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val countLabel: String,
    val icon: ImageVector,
    val badgeBg: Color,
    val keywords: String
)

private data class AppIconPreset(
    val id: String,
    val aliasSuffix: String,
    val label: String,
    val bg: Color,
    val border: Color,
    val fg: Color,
    val useMascot: Boolean = true,
    val isWinking: Boolean = true,
    val glyph: ImageVector? = null
)

private val bounzeAppIconPresets = listOf(
    AppIconPreset("acid_wink", "MainActivityDefault", "Acid Mascot", Color(0xFFCCFF00), Color(0xFF111111), Color(0xFF111111), true, true),
    AppIconPreset("pink_pop", "MainActivityPinkPop", "Bubblegum", Color(0xFFFF9DE2), Color(0xFF111111), Color(0xFF111111), true, true),
    AppIconPreset("cyan_wave", "MainActivityCyanWave", "Electric Cyan", Color(0xFF7CD4FF), Color(0xFF111111), Color(0xFF111111), true, true),
    AppIconPreset("midnight_pro", "MainActivityObsidian", "Obsidian", Color(0xFF151720), Color(0xFFCCFF00), Color(0xFFCCFF00), true, true),
    AppIconPreset("poster_gold", "MainActivityPosterGold", "Gold Poster", Color(0xFFFFD84D), Color(0xFF111111), Color(0xFF111111), true, false),
    AppIconPreset("matcha_cream", "MainActivityMatcha", "Matcha Cream", Color(0xFFB7F0B1), Color(0xFF111111), Color(0xFF111111), true, true),
    AppIconPreset("lavender_dream", "MainActivityLavender", "Lavender", Color(0xFFC7B8FF), Color(0xFF111111), Color(0xFF111111), true, true),
    AppIconPreset("sunset_coral", "MainActivityCoral", "Sunset Coral", Color(0xFFFF785A), Color(0xFF111111), Color(0xFF111111), true, false),
    AppIconPreset("vinyl_classic", "MainActivityVinyl", "Vinyl Disc", Color(0xFF111111), Color(0xFFFFD84D), Color(0xFFFFD84D), false, false, Icons.Rounded.Album),
    AppIconPreset("cyber_matrix", "MainActivityCyber", "Cyber Matrix", Color(0xFF0B1410), Color(0xFF00FF85), Color(0xFF00FF85), false, false, Icons.Rounded.GraphicEq),
    AppIconPreset("y2k_chrome", "MainActivityChrome", "Y2K Chrome", Color(0xFFE5ECF6), Color(0xFF111111), Color(0xFF111111), false, false, Icons.Rounded.AutoAwesome),
    AppIconPreset("cherry_soda", "MainActivityCherry", "Cherry Soda", Color(0xFFFF4D6D), Color(0xFF111111), Color(0xFFFFFFFF), false, false, Icons.Rounded.Favorite),
    AppIconPreset("studio_cans", "MainActivityStudio", "Studio Cans", Color(0xFF1F2433), Color(0xFF7CD4FF), Color(0xFF7CD4FF), false, false, Icons.Rounded.Headphones),
    AppIconPreset("fm_radio", "MainActivityRadio", "Retro FM", Color(0xFFFF9F68), Color(0xFF111111), Color(0xFF111111), false, false, Icons.Rounded.Radio),
    AppIconPreset("volt_bolt", "MainActivityVolt", "High Voltage", Color(0xFF111111), Color(0xFFCCFF00), Color(0xFFCCFF00), false, false, Icons.Rounded.Bolt),
    AppIconPreset("hires_note", "MainActivityNote", "Hi-Res Note", Color(0xFFFFFBF0), Color(0xFF111111), Color(0xFF111111), false, false, Icons.Rounded.MusicNote)
)

object BounzeAppIconManager {
    private const val PREF_NAME = "bounze_app_icon_prefs"
    private const val KEY_ACTIVE_ICON = "active_icon_id"
    private const val KEY_AUTO_TIME_THEME = "auto_time_theme_enabled"

    fun getSelectedIconId(context: Context): String =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_ACTIVE_ICON, "acid_wink")
            .orEmpty()
            .ifBlank { "acid_wink" }

    fun isAutoTimeThemeEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_AUTO_TIME_THEME, false)

    fun setAutoTimeThemeEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_TIME_THEME, enabled)
            .apply()
    }

    fun applyAppIcon(context: Context, iconId: String): Boolean {
        val target = bounzeAppIconPresets.firstOrNull { it.id == iconId } ?: return false
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ACTIVE_ICON, target.id)
            .apply()

        val pm = context.packageManager
        val pkg = context.packageName
        val targetComponent = ComponentName(pkg, "com.example.${target.aliasSuffix}")

        val targetExists = runCatching {
            pm.getActivityInfo(targetComponent, PackageManager.MATCH_DISABLED_COMPONENTS)
            true
        }.getOrDefault(false)

        if (!targetExists) return false

        return runCatching {
            pm.setComponentEnabledSetting(
                targetComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
            bounzeAppIconPresets.forEach { preset ->
                if (preset.id != target.id) {
                    val comp = ComponentName(pkg, "com.example.${preset.aliasSuffix}")
                    runCatching {
                        pm.getActivityInfo(comp, PackageManager.MATCH_DISABLED_COMPONENTS)
                        pm.setComponentEnabledSetting(
                            comp,
                            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                            PackageManager.DONT_KILL_APP
                        )
                    }
                }
            }
            true
        }.getOrDefault(false)
    }
}

/**
 * True 100% Edge-to-Edge Full-Screen Dialog wrapper:
 * Eliminates camera-notch top crop on Android 14/15/16 by setting LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS,
 * FLAG_LAYOUT_NO_LIMITS, FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS, and zeroing decorView padding.
 */
@Composable
fun BounzeFullBleedDialog(
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val view = LocalView.current
        val window = (view.parent as? DialogWindowProvider)?.window
        SideEffect {
            window?.let { w ->
                WindowCompat.setDecorFitsSystemWindows(w, false)
                w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
                w.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
                w.decorView.setPadding(0, 0, 0, 0)
                w.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
                w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
                w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                w.setDimAmount(0f)
                @Suppress("DEPRECATION")
                w.statusBarColor = android.graphics.Color.TRANSPARENT
                @Suppress("DEPRECATION")
                w.navigationBarColor = android.graphics.Color.TRANSPARENT
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val attrs = w.attributes
                    attrs.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                    w.attributes = attrs
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val attrs = w.attributes
                    attrs.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    w.attributes = attrs
                }
            }
        }
        content()
    }
}

@Composable
private fun BrutalModalTopHeader(
    title: String,
    subtitle: String,
    headerBg: Color,
    onClose: () -> Unit,
    trailingAction: (@Composable () -> Unit)? = null
) {
    val tokens = LocalOrngTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(headerBg)
            .statusBarsPadding()
            .displayCutoutPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NeoBrutalCircleButton(
                onClick = onClose,
                bgColor = Color(0xFF111111),
                size = 42.dp
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = Color(0xFFCCFF00),
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.5.sp
                    ),
                    color = Color(0xFF111111),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = Color(0xFF282433),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            trailingAction?.invoke()
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.6.dp)
                .background(Color(0xFF111111))
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsFullScreen(
    settings: OrngSettingsState,
    trackCount: Int,
    initialCategory: String? = null,
    account: GoogleAccountSnapshot = GoogleAccountSnapshot(),
    onOpenAccount: () -> Unit = {},
    onDismiss: () -> Unit,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit,
    onScanDevice: () -> Unit = {},
    onPickFolder: () -> Unit = {},
    onExportJson: () -> Unit,
    onExportZip: () -> Unit,
    onImportBackup: () -> Unit,
    onClearCache: () -> Unit = {},
    onReplayWalkthrough: () -> Unit = {},
    isDarkTheme: Boolean = false,
    onToggleDarkMode: (() -> Unit)? = null,
    onWipeProfile: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var activeCategory by remember(initialCategory) {
        mutableStateOf(initialCategory?.takeIf { it != "ALL" })
    }
    var searchQuery by remember { mutableStateOf("") }
    var confirmWipe by remember { mutableStateOf(false) }

    BackHandler(enabled = true) {
        if (activeCategory != null) activeCategory = null else onDismiss()
    }

    val cacheBytes = remember {
        fun dirSize(f: File): Long =
            if (!f.exists()) 0L else if (f.isFile) f.length() else (f.listFiles()?.sumOf { dirSize(it) } ?: 0L)
        dirSize(context.filesDir) + dirSize(context.cacheDir)
    }
    val storageMb = String.format(Locale.US, "%.2f MB", cacheBytes / (1024f * 1024f))

    val categories = remember {
        listOf(
            SettingsCategorySpec(
                "LOOK", "Look & Feel", "16 app icons, time theme, fonts", "16 icons",
                Icons.Rounded.Palette, Color(0xFFD2F56F),
                "look feel skin app icon time dark mode font seekbar hide nav scroll bar motion marquee walkthrough"
            ),
            SettingsCategorySpec(
                "AUDIO", "Audio Engine", "AAudio, DVC, 192kHz, ReplayGain", "18 opts",
                Icons.Rounded.SpeakerGroup, Color(0xFFFF785A),
                "audio output aaudio opensl sample rate bit depth resampler sox dvc headroom replaygain crossfade gapless silence loudness mono volume steps duck"
            ),
            SettingsCategorySpec(
                "EQ", "Equalizer & Tone", "Parametric, 10/15/31-band, limiter", "8 opts",
                Icons.Rounded.Equalizer, Color(0xFFB39CFF),
                "equalizer eq parametric graphic tone bass treble frequency ramp limiter auto assign"
            ),
            SettingsCategorySpec(
                "VISUALIZATION", "Visualization", "Spectrum layer, 120 FPS, fade", "5 opts",
                Icons.Rounded.Waves, Color(0xFF7CD4FF),
                "visualization spectrum visualizer fps fade screen"
            ),
            SettingsCategorySpec(
                "BACKGROUND", "Background", "Blur, saturation, dim, grid paper", "5 opts",
                Icons.Rounded.Wallpaper, Color(0xFFFFA3EB),
                "background blur saturation dim grid paper"
            ),
            SettingsCategorySpec(
                "ALBUM_ART", "Album Art", "Hi-res covers, Wi-Fi fetch, tint", "5 opts",
                Icons.Rounded.Album, Color(0xFFFFD84D),
                "album art cover hi-res wifi dynamic tint square corners animation"
            ),
            SettingsCategorySpec(
                "LIBRARY", "Library & Scanner", "Folders, CUE sheets, short filter", "6 opts",
                Icons.Rounded.FolderCopy, Color(0xFF8CFF9B),
                "library scanner folders rescan cue sheet short tracks filename auto scan"
            ),
            SettingsCategorySpec(
                "LISTS", "Lists & Queue", "Grid view, sort, click & swipe", "9 opts",
                Icons.AutoMirrored.Rounded.FormatListBulleted, Color(0xFFFFC98B),
                "lists headers grid compact sort reverse counter codec badge click action swipe queue"
            ),
            SettingsCategorySpec(
                "HEADSET", "Headset & BT", "Auto-resume, double-press, beep", "6 opts",
                Icons.Rounded.BluetoothAudio, Color(0xFF7AE7DF),
                "headset bluetooth wired disconnect resume double press beep media button"
            ),
            SettingsCategorySpec(
                "LOCK_SCREEN", "Lock Screen", "Lock art, blur, pinned media", "5 opts",
                Icons.Rounded.Lock, Color(0xFFC9B5FF),
                "lock screen notification pinned wake colored accent blur"
            ),
            SettingsCategorySpec(
                "LYRICS", "Lyrics Engine", "10 sources, translation, size", "8 opts",
                Icons.Rounded.Lyrics, Color(0xFFFF85B3),
                "lyrics lrclib kugou netease apple musixmatch spotify provider auto fetch font size translation pronunciation language screen"
            ),
            SettingsCategorySpec(
                "GESTURES", "Gestures", "Cover swipe, double-tap, shake", "4 opts",
                Icons.Rounded.TouchApp, Color(0xFFDAFF52),
                "gestures swipe double tap volume key long press shake shuffle"
            ),
            SettingsCategorySpec(
                "SLEEP", "Sleep & Focus", "Track-end wait, fade, pomodoro", "3 opts",
                Icons.Rounded.Bedtime, Color(0xFFA7C7FF),
                "sleep timer fade wait track end pomodoro focus"
            ),
            SettingsCategorySpec(
                "BACKUP", "Backup & Storage", "JSON/ZIP export, cache, reset", "6 opts",
                Icons.Rounded.Backup, Color(0xFFFFB3EB),
                "backup export import json zip storage cache reset wipe profile"
            )
        )
    }

    val filteredCategories = remember(searchQuery, categories) {
        if (searchQuery.isBlank()) categories
        else {
            val q = searchQuery.trim().lowercase(Locale.US)
            categories.filter {
                it.title.lowercase(Locale.US).contains(q) ||
                    it.subtitle.lowercase(Locale.US).contains(q) ||
                    it.keywords.contains(q)
            }
        }
    }

    OrngBackdrop(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_fullscreen")
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            val isTablet = maxWidth >= 680.dp
            val bentoCols = if (maxWidth >= 860.dp) 3 else 2
            val horizPad = if (isTablet) 24.dp else 16.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 980.dp)
            ) {
                val activeSpec = categories.firstOrNull { it.id == activeCategory }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.palette.surface)
                        .statusBarsPadding()
                        .displayCutoutPadding()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizPad - 2.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            NeoBrutalCircleButton(
                                onClick = {
                                    if (activeCategory != null) activeCategory = null else onDismiss()
                                },
                                bgColor = activeSpec?.badgeBg ?: Color(0xFFFF785A),
                                size = 44.dp,
                                modifier = Modifier.testTag("settings_back_btn")
                            ) {
                                Icon(
                                    imageVector = if (activeCategory != null) Icons.AutoMirrored.Rounded.ArrowBack else Icons.Rounded.Close,
                                    contentDescription = if (activeCategory != null) "Back to categories" else "Close Settings",
                                    tint = Color(0xFF111111),
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = (activeSpec?.title ?: "SETTINGS").uppercase(Locale.US),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.4.sp
                                    ),
                                    color = tokens.palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (activeSpec != null) {
                                    Text(
                                        text = activeSpec.subtitle,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = tokens.palette.inkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (onToggleDarkMode != null) {
                                NeoBrutalCircleButton(
                                    onClick = onToggleDarkMode,
                                    bgColor = if (isDarkTheme) Color(0xFFFFD84D) else Color(0xFF18181D),
                                    size = 42.dp,
                                    modifier = Modifier.testTag("settings_dark_mode_btn")
                                ) {
                                    Icon(
                                        imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                        contentDescription = if (isDarkTheme) "Switch to Light Mode" else "Switch to Dark Mode",
                                        tint = if (isDarkTheme) Color(0xFF111111) else Color(0xFFCCFF00),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            if (activeCategory != null) {
                                NeoBrutalOptionPill(
                                    label = "ALL",
                                    selected = false,
                                    onClick = { activeCategory = null }
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.4.dp)
                            .background(tokens.palette.borderColor)
                    )
                }

                AnimatedContent(
                    targetState = activeCategory,
                    transitionSpec = {
                        val forward = targetState != null
                        val enter = slideInHorizontally(
                            spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
                        ) { if (forward) it / 3 else -it / 3 } + fadeIn(tween(180))
                        val exit = slideOutHorizontally(tween(160)) { if (forward) -it / 4 else it / 4 } + fadeOut(tween(140))
                        enter togetherWith exit
                    },
                    modifier = Modifier.weight(1f),
                    label = "settings_nav_transition"
                ) { currentCat ->
                    if (currentCat == null) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .brutalElasticOverscroll(),
                            contentPadding = PaddingValues(
                                start = horizPad,
                                end = horizPad,
                                top = 12.dp,
                                bottom = navBottomInset + 32.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(end = 4.dp, bottom = 4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .offset(x = 4.dp, y = 4.dp)
                                            .background(tokens.palette.ink, RoundedCornerShape(14.dp))
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(tokens.palette.surface)
                                            .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = "Search settings",
                                            tint = tokens.palette.ink,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Box(modifier = Modifier.weight(1f)) {
                                            if (searchQuery.isEmpty()) {
                                                Text(
                                                    text = "Search settings",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = tokens.palette.inkMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            BasicTextField(
                                                value = searchQuery,
                                                onValueChange = { searchQuery = it },
                                                singleLine = true,
                                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                                    color = tokens.palette.ink,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                cursorBrush = SolidColor(tokens.palette.accent),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("settings_search_input")
                                            )
                                        }
                                        if (searchQuery.isNotEmpty()) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Clear search",
                                                tint = tokens.palette.ink,
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clickable { searchQuery = "" }
                                            )
                                        }
                                    }
                                }
                            }

                            item {
                                SettingsAccountSignInCard(
                                    account = account,
                                    onClick = onOpenAccount
                                )
                            }

                            item {
                                NeoBrutalTickerBar(
                                    items = listOf(
                                        "OUT: ${settings.audioOutputPlugin}",
                                        if (settings.sampleRateHz == 0) "AUTO KHZ" else "${settings.sampleRateHz / 1000} KHZ",
                                        "${settings.bitDepth}-BIT DSP",
                                        if (settings.directVolumeControl) "DVC ACTIVE" else "STANDARD VOL",
                                        "EQ: ${settings.eqMode.replace('_', ' ')}"
                                    )
                                )
                            }

                            val rows = filteredCategories.chunked(bentoCols)
                            items(rows) { rowCats ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowCats.forEach { cat ->
                                        SettingsCategoryBentoTile(
                                            spec = cat,
                                            onClick = { activeCategory = cat.id },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat(bentoCols - rowCats.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }

                            item {
                                Spacer(Modifier.height(4.dp))
                                BounzeCreatorSignatureCard()
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .brutalElasticOverscroll()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = horizPad, vertical = 12.dp)
                                .padding(bottom = navBottomInset + 28.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            when (currentCat) {
                                "LOOK" -> LookAndFeelSettingsPage(
                                    settings = settings,
                                    onUpdateSettings = onUpdateSettings,
                                    onReplayWalkthrough = onReplayWalkthrough
                                )
                                "AUDIO" -> AudioEngineSettingsPage(
                                    settings = settings,
                                    onUpdateSettings = onUpdateSettings
                                )
                                "EQ" -> EqualizerSettingsPage(
                                    settings = settings,
                                    onUpdateSettings = onUpdateSettings
                                )
                                "VISUALIZATION" -> VisualizationSettingsPage(
                                    settings = settings,
                                    onUpdateSettings = onUpdateSettings
                                )
                                "BACKGROUND" -> BackgroundSettingsPage(
                                    settings = settings,
                                    onUpdateSettings = onUpdateSettings
                                )
                                "ALBUM_ART" -> AlbumArtSettingsPage(
                                    settings = settings,
                                    onUpdateSettings = onUpdateSettings
                                )
                                "LIBRARY" -> LibraryScannerSettingsPage(
                                    settings = settings,
                                    onUpdateSettings = onUpdateSettings,
                                    onScanDevice = onScanDevice,
                                    onPickFolder = onPickFolder
                                )
                                "LISTS" -> ListsAndQueueSettingsPage(
                                    settings = settings,
                                    onUpdateSettings = onUpdateSettings
                                )
                                "HEADSET" -> HeadsetBluetoothSettingsPage(
                                    settings = settings,
                                    onUpdateSettings = onUpdateSettings
                                )
                                "LOCK_SCREEN" -> LockScreenSettingsPage(
                                    settings = settings,
                                    onUpdateSettings = onUpdateSettings
                                )
                                "LYRICS" -> LyricsSettingsPage(
                                    settings = settings,
                                    onUpdateSettings = onUpdateSettings
                                )
                                "GESTURES" -> GesturesSettingsPage(
                                    settings = settings,
                                    onUpdateSettings = onUpdateSettings
                                )
                                "SLEEP" -> SleepFocusSettingsPage(
                                    settings = settings,
                                    onUpdateSettings = onUpdateSettings
                                )
                                "BACKUP" -> BackupStorageSettingsPage(
                                    trackCount = trackCount,
                                    storageMb = storageMb,
                                    confirmWipe = confirmWipe,
                                    onToggleConfirmWipe = { confirmWipe = it },
                                    onExportJson = onExportJson,
                                    onExportZip = onExportZip,
                                    onImportBackup = onImportBackup,
                                    onClearCache = onClearCache,
                                    onResetAudio = {
                                        val d = OrngSettingsState()
                                        onUpdateSettings {
                                            it.copy(
                                                audioOutputPlugin = d.audioOutputPlugin,
                                                sampleRateHz = d.sampleRateHz,
                                                bitDepth = d.bitDepth,
                                                resamplerQuality = d.resamplerQuality,
                                                directVolumeControl = d.directVolumeControl,
                                                dvcHeadroomDb = d.dvcHeadroomDb,
                                                replayGainMode = d.replayGainMode,
                                                replayGainPreampDb = d.replayGainPreampDb,
                                                crossfadeSeconds = d.crossfadeSeconds,
                                                gaplessPlayback = d.gaplessPlayback
                                            )
                                        }
                                    },
                                    onWipeProfile = {
                                        confirmWipe = false
                                        onWipeProfile()
                                        onDismiss()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsAccountSignInCard(
    account: GoogleAccountSnapshot,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = 4.dp, bottom = 4.dp)
            .bouncyClick(onClick)
            .testTag("settings_account_signin_card")
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 4.dp, y = 4.dp)
                .clip(shape)
                .background(tokens.palette.ink)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(if (account.isSignedIn) Color(0xFFCCFF00) else Color(0xFF141620))
                .border(2.4.dp, tokens.palette.ink, shape)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (account.isSignedIn) Color(0xFF111111) else Color(0xFF7CD4FF))
                    .border(2.dp, Color(0xFF111111), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (!account.photoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = account.photoUrl,
                        contentDescription = account.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = if (account.isSignedIn) Icons.Rounded.CloudDone else Icons.Rounded.AccountCircle,
                        contentDescription = null,
                        tint = if (account.isSignedIn) Color(0xFFCCFF00) else Color(0xFF111111),
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (account.isSignedIn) account.displayName.ifBlank { "BOUNZE Listener" } else "ACCOUNT & SYNC",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = if (account.isSignedIn) Color(0xFF111111) else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (account.isSignedIn) {
                        account.email.ifBlank { "CLOUD SYNC ACTIVE" }
                    } else {
                        "Sign in with Google or Email"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                    color = if (account.isSignedIn) Color(0xFF282433) else Color(0xFFCBD5E1),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (account.isSignedIn) Color(0xFF111111) else Color(0xFFCCFF00))
                    .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                    .padding(horizontal = 11.dp, vertical = 7.dp)
            ) {
                Text(
                    text = if (account.isSignedIn) "MANAGE" else "SIGN IN",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp
                    ),
                    color = if (account.isSignedIn) Color(0xFFCCFF00) else Color(0xFF111111),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun SettingsCategoryBentoTile(
    spec: SettingsCategorySpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val shape = RoundedCornerShape(tokens.cardRadius)
    val shadowDp = tokens.shadowOffset.coerceAtLeast(3.5.dp)
    val borderDp = tokens.borderWidth
    Box(
        modifier = modifier
            .padding(end = shadowDp, bottom = shadowDp)
            .bouncyClick(onClick)
            .testTag("settings_cat_${spec.id.lowercase(Locale.US)}")
    ) {
        if (shadowDp > 0.dp) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = shadowDp, y = shadowDp)
                    .background(tokens.palette.ink, shape)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(tokens.palette.surface, shape)
                .border(borderDp, tokens.palette.borderColor, shape)
                .padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(spec.badgeBg)
                        .border(2.dp, tokens.palette.borderColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = spec.icon,
                        contentDescription = spec.title,
                        tint = Color(0xFF111111),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(spec.badgeBg)
                        .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(999.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = spec.countLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 9.5.sp
                        ),
                        color = Color(0xFF111111)
                    )
                }
            }
            Text(
                text = spec.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 14.5.sp
                ),
                color = tokens.palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = spec.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.palette.inkMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    accentStrip: Color,
    content: @Composable () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val shape = RoundedCornerShape(tokens.cardRadius)
    val shadowDp = tokens.shadowOffset.coerceAtLeast(3.5.dp)
    val borderDp = tokens.borderWidth
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = shadowDp, bottom = shadowDp)
    ) {
        if (shadowDp > 0.dp) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = shadowDp, y = shadowDp)
                    .background(tokens.palette.ink, shape)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(tokens.palette.surface, shape)
                .border(borderDp, tokens.palette.borderColor, shape)
        ) {
            val headerInk = AlbumArtPastelExtractor.ensureReadableInk(Color(0xFF111111), accentStrip)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(accentStrip)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title.uppercase(Locale.US),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.6.sp
                    ),
                    color = headerInk,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(tokens.palette.borderColor)
            )
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun NeoSettingToggle(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val tokens = LocalOrngTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                color = tokens.palette.ink
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.palette.inkMuted
            )
        }
        NeoBrutalSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NeoSettingChoiceBlock(
    title: String,
    subtitle: String? = null,
    options: List<Pair<String, String>>,
    selectedId: String,
    onSelect: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
            color = tokens.palette.ink
        )
        if (!subtitle.isNullOrBlank()) {
            Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { (id, label) ->
                NeoBrutalOptionPill(
                    label = label,
                    selected = selectedId == id,
                    onClick = { onSelect(id) }
                )
            }
        }
    }
}

@Composable
private fun NeoSettingSliderBlock(
    title: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val tokens = LocalOrngTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                color = tokens.palette.ink
            )
            OrngPillBadge(text = valueLabel, useMono = true, bgColor = tokens.palette.cardHighlight)
        }
        NeoBrutalSlider(value = value, onValueChange = onValueChange, valueRange = range)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LookAndFeelSettingsPage(
    settings: OrngSettingsState,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit,
    onReplayWalkthrough: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    var selectedIconId by remember { mutableStateOf(BounzeAppIconManager.getSelectedIconId(context)) }
    var iconStatusText by remember { mutableStateOf("") }
    var autoTimeEnabled by remember { mutableStateOf(BounzeAppIconManager.isAutoTimeThemeEnabled(context)) }
    val currentHour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val timeRecommendation = remember(currentHour) {
        when (currentHour) {
            in 6..16 -> Triple("DAYLIGHT", "acid_lime_brutal", "Acid Lime Studio")
            in 17..19 -> Triple("EVENING", "brodish_cream_poster", "Brodish Cream")
            else -> Triple("NIGHT", "poweramp_dark_pro", "Obsidian Hi-Fi")
        }
    }

    SettingsGroupCard("App Icon Studio (16 Styles) & Time-of-Day", Color(0xFF7CD4FF)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CHOOSE APP ICON (${bounzeAppIconPresets.size} EDITIONS)",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                color = tokens.palette.inkMuted
            )
            if (selectedIconId != "acid_wink") {
                NeoBrutalOptionPill(
                    label = "RESET DEFAULT",
                    selected = false,
                    onClick = {
                        selectedIconId = "acid_wink"
                        val ok = BounzeAppIconManager.applyAppIcon(context, "acid_wink")
                        iconStatusText = if (ok) "Restored Acid Mascot icon" else "Selected Acid Mascot"
                    }
                )
            }
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            bounzeAppIconPresets.forEach { preset ->
                val isSelected = selectedIconId == preset.id
                Column(
                    modifier = Modifier
                        .width(88.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) Color(0xFFCCFF00) else tokens.palette.surface2)
                        .border(if (isSelected) 2.4.dp else 1.6.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
                        .bouncyClick {
                            selectedIconId = preset.id
                            val applied = BounzeAppIconManager.applyAppIcon(context, preset.id)
                            iconStatusText = if (applied) {
                                "Applied ${preset.label} to home screen icon"
                            } else {
                                "Selected ${preset.label} (rebuild manifest aliases to activate)"
                            }
                        }
                        .padding(7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(preset.bg)
                            .border(2.2.dp, preset.border, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (preset.useMascot) {
                            NeoBrutalWinkingMascot(size = 40.dp, isWinking = preset.isWinking, beatPulse = 0.25f)
                        } else if (preset.glyph != null) {
                            Icon(
                                imageVector = preset.glyph,
                                contentDescription = preset.label,
                                tint = preset.fg,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Text(
                        text = preset.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 8.5.sp
                        ),
                        color = if (isSelected) Color(0xFF111111) else tokens.palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (iconStatusText.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF111111))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = iconStatusText.uppercase(Locale.US),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.sp
                    ),
                    color = Color(0xFFCCFF00)
                )
            }
        }

        Box(modifier = Modifier.fillMaxWidth().height(1.5.dp).background(tokens.palette.ink.copy(alpha = 0.14f)))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f).padding(end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = tokens.palette.accent, modifier = Modifier.size(20.dp))
                Column {
                    Text(
                        text = "Auto Match Time of Day (${timeRecommendation.first})",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.palette.ink
                    )
                    Text(
                        text = "Recommended now: ${timeRecommendation.third}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.palette.inkMuted
                    )
                }
            }
            NeoBrutalSwitch(
                checked = autoTimeEnabled,
                onCheckedChange = { on ->
                    autoTimeEnabled = on
                    BounzeAppIconManager.setAutoTimeThemeEnabled(context, on)
                    if (on) {
                        onUpdateSettings { it.copy(activeThemeId = timeRecommendation.second) }
                    }
                }
            )
        }
    }

    SettingsGroupCard("Navigation & Chrome", Color(0xFFD2F56F)) {
        NeoSettingToggle(
            title = "Auto-Hide Floating Nav Bar on Scroll",
            subtitle = "Slide floating bottom dock away while scrolling down, show on scroll up",
            checked = settings.hideNavOnScroll
        ) { on -> onUpdateSettings { it.copy(hideNavOnScroll = on) } }
        NeoSettingToggle(
            title = "Immersive Fullscreen Stage",
            subtitle = "Maximize canvas space during playback",
            checked = settings.immersiveFullscreen
        ) { on -> onUpdateSettings { it.copy(immersiveFullscreen = on) } }
        NeoSettingToggle(
            title = "Tactile UI Clicks",
            subtitle = "Crisp mechanical feedback on taps",
            checked = settings.tactileUiSounds
        ) { on -> onUpdateSettings { it.copy(tactileUiSounds = on) } }
        NeoSettingToggle(
            title = "Marquee Long Track Titles",
            subtitle = "Gently scroll long titles across the player bar",
            checked = settings.marqueeTitle
        ) { on -> onUpdateSettings { it.copy(marqueeTitle = on) } }
        NeoSettingToggle(
            title = "Reduced Motion",
            subtitle = "Soften bounce physics & transitions",
            checked = settings.reducedMotion
        ) { on -> onUpdateSettings { it.copy(reducedMotion = on) } }
    }

    SettingsGroupCard("Paper, Grid & Typography", Color(0xFFB39CFF)) {
        NeoSettingChoiceBlock(
            title = "Paper & Grid Backdrop Style",
            subtitle = "Switch between Graph Grid, Checker, Dot Matrix, Notebook, Newsprint & Wireframe",
            options = listOf(
                "GRAPH_GRID" to "Graph Grid",
                "SQUARES_CHECKER" to "Checker Grid",
                "DOT_MATRIX" to "Dot Matrix",
                "NOTEBOOK_RULED" to "Notebook Paper",
                "VINTAGE_NEWSPRINT" to "Newsprint Zine",
                "TECH_WIREFRAME" to "Tech Wireframe",
                "FLAT_BOLD" to "Flat Bold"
            ),
            selectedId = settings.paperBackdropStyle,
            onSelect = { id ->
                onUpdateSettings {
                    it.copy(paperBackdropStyle = id, gridPaperEnabled = id != "FLAT_BOLD")
                }
            }
        )
        NeoSettingToggle(
            title = "Auto-Match Theme Font",
            subtitle = "Pair Brodish, Brutalisme, Lexend Mega, or Archivo Black to active theme",
            checked = settings.autoThemeFont
        ) { on ->
            onUpdateSettings {
                it.copy(
                    autoThemeFont = on,
                    fontPairingId = if (on) FontPairing.AUTO_THEME.id else it.fontPairingId
                )
            }
        }
        NeoSettingChoiceBlock(
            title = "Neo-Brutal Font Pairing",
            options = FontPairing.neoBrutalCurated.map { it.id to it.label.substringBefore(" +") },
            selectedId = settings.fontPairingId,
            onSelect = { id ->
                onUpdateSettings {
                    it.copy(fontPairingId = id, autoThemeFont = id == FontPairing.AUTO_THEME.id)
                }
            }
        )
        NeoSettingSliderBlock(
            title = "UI Typography Scale",
            valueLabel = "${(settings.fontScale * 100).toInt()}%",
            value = settings.fontScale.coerceIn(0.85f, 1.30f),
            range = 0.85f..1.30f,
            onValueChange = { v -> onUpdateSettings { it.copy(fontScale = v) } }
        )
    }

    SettingsGroupCard("Player Seekbar & Transitions", Color(0xFFFFD84D)) {
        NeoSettingChoiceBlock(
            title = "Now Playing Seekbar Style",
            options = SeekbarStyle.entries.map { it.id to it.label },
            selectedId = settings.seekbarStyleId,
            onSelect = { id -> onUpdateSettings { it.copy(seekbarStyleId = id) } }
        )
        NeoSettingToggle(
            title = "Graphic Navigation Wipes",
            subtitle = "Play crisp Neo-Brutalist stamp wipe on tab & theme switches",
            checked = settings.cartoonTransitionsEnabled
        ) { on -> onUpdateSettings { it.copy(cartoonTransitionsEnabled = on) } }
        NeoSettingToggle(
            title = "Auto-Play Visual Stage",
            subtitle = "Animate geometric poster visualizers on stage",
            checked = settings.cartoonTheaterAutoPlay
        ) { on -> onUpdateSettings { it.copy(cartoonTheaterAutoPlay = on) } }
        NeoBrutalOptionPill(
            label = "REPLAY LAUNCH WALKTHROUGH WIZARD",
            selected = true,
            onClick = onReplayWalkthrough,
            modifier = Modifier.fillMaxWidth().testTag("replay_walkthrough_btn")
        )
    }
}

@Composable
private fun AudioEngineSettingsPage(
    settings: OrngSettingsState,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit
) {
    SettingsGroupCard("Output Plugin & Hi-Res Resampler", Color(0xFFFF785A)) {
        NeoSettingChoiceBlock(
            title = "Audio Output Engine",
            subtitle = "Low-latency direct hardware audio path",
            options = listOf(
                "AAUDIO" to "AAudio Hi-Res",
                "HI_RES_DIRECT" to "Hi-Res Direct",
                "OPENSL_ES" to "OpenSL ES",
                "AUDIOTRACK" to "AudioTrack"
            ),
            selectedId = settings.audioOutputPlugin,
            onSelect = { id -> onUpdateSettings { it.copy(audioOutputPlugin = id) } }
        )
        NeoSettingChoiceBlock(
            title = "Target Sample Rate",
            options = listOf(
                "0" to "Auto",
                "44100" to "44.1 kHz",
                "48000" to "48 kHz",
                "96000" to "96 kHz",
                "192000" to "192 kHz"
            ),
            selectedId = settings.sampleRateHz.toString(),
            onSelect = { id -> onUpdateSettings { it.copy(sampleRateHz = id.toIntOrNull() ?: 0) } }
        )
        NeoSettingChoiceBlock(
            title = "Float DSP Bit Depth",
            options = listOf("16" to "16-bit", "24" to "24-bit Hi-Res", "32" to "32-bit Float"),
            selectedId = settings.bitDepth.toString(),
            onSelect = { id -> onUpdateSettings { it.copy(bitDepth = id.toIntOrNull() ?: 24) } }
        )
        NeoSettingChoiceBlock(
            title = "Resampler Algorithm",
            options = listOf("SOX_VHQ" to "SoX Very High", "SOX_HQ" to "SoX High", "SW_LINEAR" to "SW Fast"),
            selectedId = settings.resamplerQuality,
            onSelect = { id -> onUpdateSettings { it.copy(resamplerQuality = id) } }
        )
    }

    SettingsGroupCard("Direct Volume Control & ReplayGain", Color(0xFFD2F56F)) {
        NeoSettingToggle(
            title = "Direct Volume Control (DVC)",
            subtitle = "Bypass system compressor for cleaner bass & EQ headroom",
            checked = settings.directVolumeControl
        ) { on -> onUpdateSettings { it.copy(directVolumeControl = on) } }
        NeoSettingSliderBlock(
            title = "DVC Headroom Gain",
            valueLabel = "${String.format(Locale.US, "%.1f", settings.dvcHeadroomDb)} dB",
            value = settings.dvcHeadroomDb.coerceIn(-12f, 0f),
            range = -12f..0f,
            onValueChange = { v -> onUpdateSettings { it.copy(dvcHeadroomDb = v) } }
        )
        NeoSettingChoiceBlock(
            title = "ReplayGain Mode",
            options = listOf("OFF" to "Off", "TRACK" to "Track Gain", "ALBUM" to "Album Gain", "PEAK" to "Track + Peak"),
            selectedId = settings.replayGainMode,
            onSelect = { id -> onUpdateSettings { it.copy(replayGainMode = id) } }
        )
        NeoSettingSliderBlock(
            title = "ReplayGain Preamp",
            valueLabel = "${String.format(Locale.US, "%+.1f", settings.replayGainPreampDb)} dB",
            value = settings.replayGainPreampDb.coerceIn(-12f, 12f),
            range = -12f..12f,
            onValueChange = { v -> onUpdateSettings { it.copy(replayGainPreampDb = v) } }
        )
        NeoSettingChoiceBlock(
            title = "Volume Rocker Precision Steps",
            options = listOf("15" to "15", "30" to "30", "50" to "50", "76" to "76", "100" to "100"),
            selectedId = settings.volumeSteps.toString(),
            onSelect = { id -> onUpdateSettings { it.copy(volumeSteps = id.toIntOrNull() ?: 50) } }
        )
    }

    SettingsGroupCard("Crossfade, Gapless & Dynamics", Color(0xFF7CD4FF)) {
        NeoSettingToggle(
            title = "Gapless Playback",
            subtitle = "Zero-gap album & live concert transitions",
            checked = settings.gaplessPlayback
        ) { on -> onUpdateSettings { it.copy(gaplessPlayback = on) } }
        NeoSettingSliderBlock(
            title = "Auto-Advance Crossfade",
            valueLabel = "${String.format(Locale.US, "%.1f", settings.crossfadeSeconds)} s",
            value = settings.crossfadeSeconds.coerceIn(0f, 12f),
            range = 0f..12f,
            onValueChange = { v -> onUpdateSettings { it.copy(crossfadeSeconds = v) } }
        )
        NeoSettingToggle(
            title = "Crossfade on Manual Track Skip",
            subtitle = "Smooth overlap even when tapping Next/Prev",
            checked = settings.crossfadeOnManualChange
        ) { on -> onUpdateSettings { it.copy(crossfadeOnManualChange = on) } }
        NeoSettingSliderBlock(
            title = "Play / Pause Fade Ramp",
            valueLabel = "${settings.fadePlayPauseMs} ms",
            value = settings.fadePlayPauseMs.toFloat().coerceIn(0f, 1500f),
            range = 0f..1500f,
            onValueChange = { v -> onUpdateSettings { it.copy(fadePlayPauseMs = v.toInt()) } }
        )
        NeoSettingToggle(
            title = "Skip Silence",
            subtitle = "Trim quiet intros & outros automatically",
            checked = settings.skipSilence
        ) { on -> onUpdateSettings { it.copy(skipSilence = on) } }
        NeoSettingToggle(
            title = "Loudness Normalization",
            subtitle = "Maintain consistent perceived loudness",
            checked = settings.loudnessNormalize
        ) { on -> onUpdateSettings { it.copy(loudnessNormalize = on) } }
        NeoSettingToggle(
            title = "Duck Volume on Notifications",
            subtitle = "Briefly lower music during alerts instead of pausing",
            checked = settings.duckOnNotifications
        ) { on -> onUpdateSettings { it.copy(duckOnNotifications = on) } }
        NeoSettingToggle(
            title = "Mono Downmix",
            subtitle = "Sum stereo L+R channels for single-ear listening",
            checked = settings.monoDownmix
        ) { on -> onUpdateSettings { it.copy(monoDownmix = on) } }
    }
}

@Composable
private fun EqualizerSettingsPage(
    settings: OrngSettingsState,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit
) {
    SettingsGroupCard("Equalizer Topology & Limiter", Color(0xFFB39CFF)) {
        NeoSettingToggle(
            title = "Master Equalizer Enabled",
            subtitle = "64-bit internal floating-point band processing",
            checked = settings.eqEnabled
        ) { on -> onUpdateSettings { it.copy(eqEnabled = on) } }
        NeoSettingChoiceBlock(
            title = "EQ Band Architecture",
            options = listOf(
                "GRAPHIC_10" to "10-Band Graphic",
                "PARAMETRIC" to "Parametric Q",
                "GRAPHIC_15" to "15-Band Hi-Fi",
                "GRAPHIC_31" to "31-Band Studio"
            ),
            selectedId = settings.eqMode,
            onSelect = { id -> onUpdateSettings { it.copy(eqMode = id) } }
        )
        NeoSettingToggle(
            title = "Peak Limiter (Anti-Clip)",
            subtitle = "Prevent digital distortion when boosting bass or preamp",
            checked = settings.limiterEnabled
        ) { on -> onUpdateSettings { it.copy(limiterEnabled = on) } }
        NeoSettingToggle(
            title = "Smooth EQ Ramp",
            subtitle = "Glide smoothly when switching EQ presets",
            checked = settings.eqSmoothRamp
        ) { on -> onUpdateSettings { it.copy(eqSmoothRamp = on) } }
        NeoSettingToggle(
            title = "Auto-Assign Preset Per Output",
            subtitle = "Remember distinct EQ curves for Speaker, Wired, and Bluetooth",
            checked = settings.eqAutoAssignPerOutput
        ) { on -> onUpdateSettings { it.copy(eqAutoAssignPerOutput = on) } }
    }

    SettingsGroupCard("Tone Shelf Cutoff Frequencies", Color(0xFFFFD84D)) {
        NeoSettingToggle(
            title = "Bass & Treble Tone Dials",
            subtitle = "Hardware-style shelving filters alongside EQ",
            checked = settings.toneEnabled
        ) { on -> onUpdateSettings { it.copy(toneEnabled = on) } }
        NeoSettingSliderBlock(
            title = "Bass Shelf Frequency",
            valueLabel = "${settings.bassToneFreqHz} Hz",
            value = settings.bassToneFreqHz.toFloat().coerceIn(40f, 250f),
            range = 40f..250f,
            onValueChange = { v -> onUpdateSettings { it.copy(bassToneFreqHz = v.toInt()) } }
        )
        NeoSettingSliderBlock(
            title = "Treble Shelf Frequency",
            valueLabel = "${settings.trebleToneFreqHz / 1000f} kHz",
            value = settings.trebleToneFreqHz.toFloat().coerceIn(4000f, 16000f),
            range = 4000f..16000f,
            onValueChange = { v -> onUpdateSettings { it.copy(trebleToneFreqHz = (v.toInt() / 500) * 500) } }
        )
    }
}

@Composable
private fun VisualizationSettingsPage(
    settings: OrngSettingsState,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit
) {
    SettingsGroupCard("Spectrum & Reactivity", Color(0xFF7CD4FF)) {
        NeoSettingChoiceBlock(
            title = "Now Playing Visualizer Layer",
            options = listOf("OFF" to "Off", "DIM" to "Dim Backdrop", "FULL_BLEED" to "Full Bleed"),
            selectedId = settings.visualizerMode,
            onSelect = { id ->
                onUpdateSettings { it.copy(visualizerMode = id, visualizerOnPlayer = id != "OFF") }
            }
        )
        NeoSettingChoiceBlock(
            title = "Visualizer Frame Rate Target",
            options = listOf("30" to "30 FPS", "60" to "60 FPS", "120" to "120 FPS"),
            selectedId = settings.visFpsCap.toString(),
            onSelect = { id -> onUpdateSettings { it.copy(visFpsCap = id.toIntOrNull() ?: 60) } }
        )
        NeoSettingChoiceBlock(
            title = "Fade Player Controls After",
            options = listOf("0" to "Never", "2" to "2 sec", "5" to "5 sec", "10" to "10 sec"),
            selectedId = settings.visFadeControlsSec.toString(),
            onSelect = { id -> onUpdateSettings { it.copy(visFadeControlsSec = id.toIntOrNull() ?: 5) } }
        )
        NeoSettingToggle(
            title = "Keep Screen Awake in Visualizer",
            subtitle = "Prevent display sleep during full-screen visualizers",
            checked = settings.visKeepScreenOn
        ) { on -> onUpdateSettings { it.copy(visKeepScreenOn = on) } }
    }
}

@Composable
private fun BackgroundSettingsPage(
    settings: OrngSettingsState,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit
) {
    SettingsGroupCard("Backdrop Atmosphere & Textures", Color(0xFFFFA3EB)) {
        NeoSettingSliderBlock(
            title = "Artwork Blur Intensity",
            valueLabel = "${(settings.backgroundBlurIntensity * 100).toInt()}%",
            value = settings.backgroundBlurIntensity.coerceIn(0f, 1f),
            range = 0f..1f,
            onValueChange = { v -> onUpdateSettings { it.copy(backgroundBlurIntensity = v) } }
        )
        NeoSettingSliderBlock(
            title = "Background Saturation Boost",
            valueLabel = "${(settings.bgSaturationBoost * 100).toInt()}%",
            value = settings.bgSaturationBoost.coerceIn(0.5f, 1.8f),
            range = 0.5f..1.8f,
            onValueChange = { v -> onUpdateSettings { it.copy(bgSaturationBoost = v) } }
        )
        NeoSettingSliderBlock(
            title = "Backdrop Dim Overlay",
            valueLabel = "${(settings.bgDimOpacity * 100).toInt()}%",
            value = settings.bgDimOpacity.coerceIn(0f, 0.85f),
            range = 0f..0.85f,
            onValueChange = { v -> onUpdateSettings { it.copy(bgDimOpacity = v) } }
        )
        NeoSettingToggle(
            title = "Graph-Paper Blueprint Backdrop",
            subtitle = "Draw subtle engineering notebook grid lines across screens",
            checked = settings.gridPaperEnabled
        ) { on -> onUpdateSettings { it.copy(gridPaperEnabled = on) } }
        NeoSettingToggle(
            title = "Architectural Corner Marks",
            subtitle = "Show Swiss editorial registration ticks on screens",
            checked = settings.stickersEnabled
        ) { on -> onUpdateSettings { it.copy(stickersEnabled = on) } }
    }
}

@Composable
private fun AlbumArtSettingsPage(
    settings: OrngSettingsState,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit
) {
    SettingsGroupCard("Cover Art Pipeline & Dynamic Color", Color(0xFFFFD84D)) {
        NeoSettingToggle(
            title = "Prefer High-Res Embedded Covers",
            subtitle = "Keep full-resolution artwork when indexing tracks",
            checked = settings.hiResAlbumArtDownload
        ) { on -> onUpdateSettings { it.copy(hiResAlbumArtDownload = on) } }
        NeoSettingToggle(
            title = "Download Missing Art on Wi-Fi Only",
            subtitle = "Avoid mobile data usage when fetching covers",
            checked = settings.autoDownloadArtWifiOnly
        ) { on -> onUpdateSettings { it.copy(autoDownloadArtWifiOnly = on) } }
        NeoSettingToggle(
            title = "Album-Art Dynamic Palette Tint",
            subtitle = "Adapt app accents from the currently playing cover",
            checked = settings.albumArtTintEnabled
        ) { on -> onUpdateSettings { it.copy(albumArtTintEnabled = on) } }
        NeoSettingToggle(
            title = "Force 1:1 Square Artwork",
            subtitle = "Uniform vinyl-sleeve framing for non-square covers",
            checked = settings.forceSquareCoverArt
        ) { on -> onUpdateSettings { it.copy(forceSquareCoverArt = on) } }
        NeoSettingSliderBlock(
            title = "Cover Art Corner Radius",
            valueLabel = "${settings.albumArtCornerDp.toInt()} dp",
            value = settings.albumArtCornerDp.coerceIn(0f, 36f),
            range = 0f..36f,
            onValueChange = { v -> onUpdateSettings { it.copy(albumArtCornerDp = v) } }
        )
        NeoSettingChoiceBlock(
            title = "Track Change Art Transition",
            options = listOf("ZOOM" to "Zoom", "SLIDE" to "Slide", "FLIP" to "Vinyl Flip", "FADE" to "Fade"),
            selectedId = settings.coverChangeAnimation,
            onSelect = { id -> onUpdateSettings { it.copy(coverChangeAnimation = id) } }
        )
    }
}

@Composable
private fun LibraryScannerSettingsPage(
    settings: OrngSettingsState,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit,
    onScanDevice: () -> Unit,
    onPickFolder: () -> Unit
) {
    SettingsGroupCard("Music Folders & Scanner", Color(0xFF8CFF9B)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NeoBrutalOptionPill(
                label = "SYNC MUSIC FOLDER",
                selected = true,
                onClick = onPickFolder,
                modifier = Modifier.weight(1f)
            )
            NeoBrutalOptionPill(
                label = "FULL RESCAN",
                selected = false,
                onClick = onScanDevice,
                modifier = Modifier.weight(1f)
            )
        }
        NeoSettingToggle(
            title = "Auto-Scan Audio & .LRC on Launch",
            subtitle = "Detect new local & synced folder tracks automatically",
            checked = settings.autoScanOnLaunch
        ) { on -> onUpdateSettings { it.copy(autoScanOnLaunch = on) } }
        NeoSettingChoiceBlock(
            title = "Ignore Short Audio Clips",
            subtitle = "Skip ringtones & voice notes shorter than threshold",
            options = listOf("0" to "Off", "15" to "< 15s", "30" to "< 30s", "60" to "< 60s"),
            selectedId = settings.ignoreShortTracksSec.toString(),
            onSelect = { id -> onUpdateSettings { it.copy(ignoreShortTracksSec = id.toIntOrNull() ?: 15) } }
        )
        NeoSettingToggle(
            title = "Parse Embedded CUE Sheets",
            subtitle = "Split continuous album rips into individual tracks",
            checked = settings.parseCueSheets
        ) { on -> onUpdateSettings { it.copy(parseCueSheets = on) } }
        NeoSettingToggle(
            title = "Prefer Filename if Title Tag Missing",
            subtitle = "Show clean filename instead of Unknown Track",
            checked = settings.preferFilenameIfNoTitle
        ) { on -> onUpdateSettings { it.copy(preferFilenameIfNoTitle = on) } }
    }
}

@Composable
private fun ListsAndQueueSettingsPage(
    settings: OrngSettingsState,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit
) {
    SettingsGroupCard("List Layout, Sorting & Counters", Color(0xFFFFC98B)) {
        NeoSettingChoiceBlock(
            title = "Default List View",
            options = listOf(
                "LIST" to "List",
                "COMPACT" to "Compact",
                "GRID_2" to "Grid 2",
                "GRID_3" to "Grid 3",
                "GRID_4" to "Dense Grid"
            ),
            selectedId = settings.libraryViewMode,
            onSelect = { id -> onUpdateSettings { it.copy(libraryViewMode = id) } }
        )
        NeoSettingChoiceBlock(
            title = "Default Track Sort Order",
            options = listOf(
                "TITLE" to "Title",
                "ARTIST" to "Artist",
                "ALBUM" to "Album",
                "YEAR" to "Year",
                "DURATION" to "Duration",
                "DATE_ADDED" to "Date Added",
                "RATING" to "Rating",
                "PLAY_COUNT" to "Plays"
            ),
            selectedId = settings.librarySortOrder,
            onSelect = { id -> onUpdateSettings { it.copy(librarySortOrder = id) } }
        )
        NeoSettingToggle(
            title = "Reverse Sort Direction",
            subtitle = "Flip ascending to descending order",
            checked = settings.librarySortReversed
        ) { on -> onUpdateSettings { it.copy(librarySortReversed = on) } }
        NeoSettingToggle(
            title = "Show Category Track Counters",
            subtitle = "Display live counts on Folders, Albums & Genres",
            checked = settings.showTrackCounters
        ) { on -> onUpdateSettings { it.copy(showTrackCounters = on) } }
        NeoSettingToggle(
            title = "Show Hi-Res Codec & Bitrate Badges",
            subtitle = "Tag FLAC, WAV, 24-bit & bitrate pills directly on rows",
            checked = settings.showCodecBadgesInLists
        ) { on -> onUpdateSettings { it.copy(showCodecBadgesInLists = on) } }
        NeoSettingToggle(
            title = "Show Track Numbers in Albums",
            subtitle = "Prefix album rows with disc & track numbers",
            checked = settings.showTrackNumbersInAlbums
        ) { on -> onUpdateSettings { it.copy(showTrackNumbersInAlbums = on) } }
    }

    SettingsGroupCard("Queue & Row Actions", Color(0xFFD2F56F)) {
        NeoSettingChoiceBlock(
            title = "List Item Tap Action",
            options = listOf(
                "PLAY_AND_GO" to "Play & Open Player",
                "PLAY_STAY" to "Play & Stay in List",
                "ENQUEUE" to "Add to Queue"
            ),
            selectedId = settings.listClickAction,
            onSelect = { id -> onUpdateSettings { it.copy(listClickAction = id) } }
        )
        NeoSettingChoiceBlock(
            title = "Track Quick Action",
            options = listOf(
                "PLAY_NEXT" to "Play Next",
                "ENQUEUE" to "Add to Queue",
                "FAVORITE" to "Favorite",
                "PLAYLIST" to "Add to Playlist"
            ),
            selectedId = settings.swipeTrackAction,
            onSelect = { id -> onUpdateSettings { it.copy(swipeTrackAction = id) } }
        )
        NeoSettingToggle(
            title = "Return to Queue Automatically",
            subtitle = "Continue remaining queue after playing an album or folder",
            checked = settings.queueAutoAdvance
        ) { on -> onUpdateSettings { it.copy(queueAutoAdvance = on) } }
    }
}

@Composable
private fun HeadsetBluetoothSettingsPage(
    settings: OrngSettingsState,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit
) {
    SettingsGroupCard("Wired & Bluetooth Routing", Color(0xFF7AE7DF)) {
        NeoSettingToggle(
            title = "Resume on Wired Headset Plug-In",
            subtitle = "Start playing automatically when headphones connect",
            checked = settings.headsetResumeOnConnect
        ) { on -> onUpdateSettings { it.copy(headsetResumeOnConnect = on) } }
        NeoSettingToggle(
            title = "Pause on Headset Disconnect",
            subtitle = "Instantly pause audio if cable or Bluetooth disconnects",
            checked = settings.headsetPauseOnDisconnect
        ) { on -> onUpdateSettings { it.copy(headsetPauseOnDisconnect = on) } }
        NeoSettingToggle(
            title = "Resume on Bluetooth Connect",
            subtitle = "Auto-resume on paired earbuds, car stereo, or speakers",
            checked = settings.bluetoothAutoPlay
        ) { on -> onUpdateSettings { it.copy(bluetoothAutoPlay = on) } }
        NeoSettingChoiceBlock(
            title = "Headset Double-Press Command",
            options = listOf("NEXT" to "Next Track", "SEEK_10" to "Seek +10s", "FAVORITE" to "Toggle Favorite"),
            selectedId = settings.headsetDoublePressAction,
            onSelect = { id -> onUpdateSettings { it.copy(headsetDoublePressAction = id) } }
        )
        NeoSettingToggle(
            title = "Beep on Media Button Command",
            subtitle = "Subtle audio chime confirming inline remote taps",
            checked = settings.headsetBeepOnCommand
        ) { on -> onUpdateSettings { it.copy(headsetBeepOnCommand = on) } }
        NeoSettingToggle(
            title = "High-Priority Media Session",
            subtitle = "Respond reliably to Bluetooth & steering wheel buttons",
            checked = settings.headsetHighPriorityCapture
        ) { on -> onUpdateSettings { it.copy(headsetHighPriorityCapture = on) } }
    }
}

@Composable
private fun LockScreenSettingsPage(
    settings: OrngSettingsState,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit
) {
    SettingsGroupCard("Lock Screen & Media Notification", Color(0xFFC9B5FF)) {
        NeoSettingToggle(
            title = "Show Album Art on Lock Screen",
            subtitle = "Publish full-res cover artwork to system MediaSession",
            checked = settings.lockScreenShowArt
        ) { on -> onUpdateSettings { it.copy(lockScreenShowArt = on) } }
        NeoSettingToggle(
            title = "Blur Lock Screen Cover",
            subtitle = "Apply frosted depth behind lock screen controls",
            checked = settings.lockScreenBlurArt
        ) { on -> onUpdateSettings { it.copy(lockScreenBlurArt = on) } }
        NeoSettingToggle(
            title = "Wake Screen on Track Change",
            subtitle = "Briefly surface the new track card on lock screen",
            checked = settings.lockScreenWakeOnTrack
        ) { on -> onUpdateSettings { it.copy(lockScreenWakeOnTrack = on) } }
        NeoSettingToggle(
            title = "Keep Media Notification Pinned",
            subtitle = "Retain quick resume controls in notification shade",
            checked = settings.notificationKeepPinned
        ) { on -> onUpdateSettings { it.copy(notificationKeepPinned = on) } }
        NeoSettingToggle(
            title = "Colored Notification Accent",
            subtitle = "Tint shade controls using album artwork colors",
            checked = settings.notificationColoredAccent
        ) { on -> onUpdateSettings { it.copy(notificationColoredAccent = on) } }
    }
}

@Composable
private fun LyricsSettingsPage(
    settings: OrngSettingsState,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit
) {
    val featuredLanguages = remember {
        LyricsTranslator.targetLanguages.take(16).map { it.code to it.label }
    }

    SettingsGroupCard("Online Synced Lyrics Providers", Color(0xFFFF85B3)) {
        NeoSettingToggle(
            title = "Auto-Fetch Missing Synced Lyrics",
            subtitle = "Search all 10 online providers automatically when no local .LRC is found",
            checked = settings.autoFetchOnlineLyrics
        ) { on -> onUpdateSettings { it.copy(autoFetchOnlineLyrics = on) } }
        NeoSettingChoiceBlock(
            title = "Preferred Lyrics Provider",
            options = LyricsProvider.entries.map { it.id to it.label },
            selectedId = settings.preferredLyricsProviderId,
            onSelect = { id -> onUpdateSettings { it.copy(preferredLyricsProviderId = id) } }
        )
        NeoSettingSliderBlock(
            title = "Lyrics Reader Font Size",
            valueLabel = "${settings.lyricsFontSizeSp.toInt()} sp",
            value = settings.lyricsFontSizeSp.coerceIn(16f, 34f),
            range = 16f..34f,
            onValueChange = { v -> onUpdateSettings { it.copy(lyricsFontSizeSp = v) } }
        )
        NeoSettingToggle(
            title = "Show Bilingual Translation Line",
            subtitle = "Display original script and translation simultaneously",
            checked = settings.lyricsShowTranslation
        ) { on -> onUpdateSettings { it.copy(lyricsShowTranslation = on) } }
        NeoSettingToggle(
            title = "Show Pronunciation / Romanization",
            subtitle = "Display phonetic reading guide for non-Latin lyrics",
            checked = settings.lyricsShowPronunciation
        ) { on -> onUpdateSettings { it.copy(lyricsShowPronunciation = on) } }
        NeoSettingChoiceBlock(
            title = "Default Translation Target Language",
            subtitle = "Active: ${LyricsTranslator.languageLabelForCode(settings.lyricsTranslationTargetLang)}",
            options = featuredLanguages,
            selectedId = settings.lyricsTranslationTargetLang,
            onSelect = { code -> onUpdateSettings { it.copy(lyricsTranslationTargetLang = code) } }
        )
        NeoSettingToggle(
            title = "Keep Screen Awake in Lyrics",
            subtitle = "Prevent timeout during sing-along karaoke playback",
            checked = settings.lyricsKeepScreenOn
        ) { on -> onUpdateSettings { it.copy(lyricsKeepScreenOn = on) } }
    }
}

@Composable
private fun GesturesSettingsPage(
    settings: OrngSettingsState,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit
) {
    SettingsGroupCard("Stage & Hardware Gestures", Color(0xFFDAFF52)) {
        NeoSettingToggle(
            title = "Swipe Cover Art to Change Track",
            subtitle = "Flick left/right on album art for Next & Previous track",
            checked = settings.gestureSwipeCoverTrack
        ) { on -> onUpdateSettings { it.copy(gestureSwipeCoverTrack = on) } }
        NeoSettingChoiceBlock(
            title = "Double-Tap Cover Art Action",
            options = listOf(
                "LYRICS" to "Open Lyrics",
                "PLAY_PAUSE" to "Play / Pause",
                "FAVORITE" to "Toggle Favorite",
                "VISUALIZER" to "Toggle Visualizer",
                "AUDIO_INFO" to "Audio Signal Info"
            ),
            selectedId = settings.gestureDoubleTapCover,
            onSelect = { id -> onUpdateSettings { it.copy(gestureDoubleTapCover = id) } }
        )
        NeoSettingToggle(
            title = "Volume Key Long-Press Track Skip",
            subtitle = "Hold Volume Up/Down to skip tracks while screen is off",
            checked = settings.gestureVolumeLongPressSkip
        ) { on -> onUpdateSettings { it.copy(gestureVolumeLongPressSkip = on) } }
        NeoSettingToggle(
            title = "Shake to Shuffle",
            subtitle = "Gentle wrist flick jumps to a fresh shuffled track",
            checked = settings.gestureShakeToShuffle
        ) { on -> onUpdateSettings { it.copy(gestureShakeToShuffle = on) } }
    }
}

@Composable
private fun SleepFocusSettingsPage(
    settings: OrngSettingsState,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit
) {
    SettingsGroupCard("Sleep Timer & Study Focus", Color(0xFFA7C7FF)) {
        NeoSettingToggle(
            title = "Wait for Current Track to Finish",
            subtitle = "Let the final song complete before stopping playback",
            checked = settings.sleepWaitTrackEnd
        ) { on -> onUpdateSettings { it.copy(sleepWaitTrackEnd = on) } }
        NeoSettingToggle(
            title = "Gentle 10-Second Fade Out",
            subtitle = "Smoothly ramp volume down before timer ends",
            checked = settings.sleepFadeLast10s
        ) { on -> onUpdateSettings { it.copy(sleepFadeLast10s = on) } }
        NeoSettingChoiceBlock(
            title = "Default Pomodoro Study Session",
            options = listOf("15" to "15 min", "25" to "25 min", "45" to "45 min", "60" to "60 min"),
            selectedId = settings.pomodoroMinutes.toString(),
            onSelect = { id -> onUpdateSettings { it.copy(pomodoroMinutes = id.toIntOrNull() ?: 25) } }
        )
    }
}

@Composable
private fun BackupStorageSettingsPage(
    trackCount: Int,
    storageMb: String,
    confirmWipe: Boolean,
    onToggleConfirmWipe: (Boolean) -> Unit,
    onExportJson: () -> Unit,
    onExportZip: () -> Unit,
    onImportBackup: () -> Unit,
    onClearCache: () -> Unit,
    onResetAudio: () -> Unit,
    onWipeProfile: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    SettingsGroupCard("Local Storage & Export / Import", Color(0xFFFFB3EB)) {
        NeoBrutalTickerBar(
            items = listOf("INDEXED: $trackCount TRACKS", "STORAGE: $storageMb", "LOCAL VAULT")
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onExportJson, modifier = Modifier.weight(1f).testTag("export_json_btn")) {
                Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Export JSON")
            }
            OutlinedButton(onClick = onExportZip, modifier = Modifier.weight(1f).testTag("export_zip_btn")) {
                Icon(Icons.Rounded.FolderZip, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Export ZIP")
            }
        }
        Button(onClick = onImportBackup, modifier = Modifier.fillMaxWidth().testTag("import_backup_btn")) {
            Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Import Backup (.json or .zip)")
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onClearCache, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Clear Cache")
            }
            OutlinedButton(onClick = onResetAudio, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Reset Audio")
            }
        }
        if (!confirmWipe) {
            OutlinedButton(
                onClick = { onToggleConfirmWipe(true) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = tokens.palette.danger)
                Spacer(Modifier.width(6.dp))
                Text("Wipe Profile & Reset", color = tokens.palette.danger)
            }
        } else {
            Button(
                onClick = onWipeProfile,
                colors = ButtonDefaults.buttonColors(containerColor = tokens.palette.danger),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Confirm Wipe & Reset to Defaults")
            }
        }
    }
    BounzeCreatorSignatureCard()
}

// =========================================================================
// FULL-BLEED MODAL 1: AUDIO SIGNAL PATH INSPECTOR
// =========================================================================

@Composable
fun AudioSignalInfoDialog(
    track: TrackEntity?,
    settings: OrngSettingsState,
    onDismiss: () -> Unit,
    onOpenAudioSettings: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val sampleOut = if (settings.sampleRateHz == 0) {
        "${(track?.sampleRateHz ?: 48000) / 1000f} kHz (Native)"
    } else {
        "${settings.sampleRateHz / 1000f} kHz (Resampled)"
    }

    BounzeFullBleedDialog(onDismissRequest = onDismiss) {
        OrngBackdrop(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                BrutalModalTopHeader(
                    title = "AUDIO SIGNAL PATH",
                    subtitle = track?.title?.uppercase(Locale.US) ?: "NO ACTIVE AUDIO STREAM",
                    headerBg = Color(0xFF7CD4FF),
                    onClose = onDismiss
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .brutalElasticOverscroll()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SignalStageBlock(
                        step = "01 · SOURCE FILE",
                        detail = if (track != null) {
                            "${track.codec} · ${track.bitDepth}-bit · ${track.sampleRateHz / 1000f} kHz · ${track.bitrateKbps} kbps"
                        } else "Standby — import or play a local file",
                        badgeBg = Color(0xFFCCFF00)
                    )
                    SignalStageBlock(
                        step = "02 · DECODER & RESAMPLER",
                        detail = "${settings.resamplerQuality.replace('_', ' ')} · $sampleOut",
                        badgeBg = Color(0xFF7CD4FF)
                    )
                    SignalStageBlock(
                        step = "03 · ${settings.bitDepth}-BIT FLOAT DSP",
                        detail = buildString {
                            append(if (settings.eqEnabled) "EQ ${settings.eqMode.replace('_', ' ')} (${settings.eqPresetName})" else "EQ Bypass")
                            append(" · Tone ")
                            append(if (settings.toneEnabled) "ON" else "OFF")
                            append(" · Limiter ")
                            append(if (settings.limiterEnabled) "ON" else "OFF")
                        },
                        badgeBg = Color(0xFFC7B8FF)
                    )
                    SignalStageBlock(
                        step = "04 · GAIN & DYNAMICS",
                        detail = "RG: ${settings.replayGainMode} (${String.format(Locale.US, "%+.1f", settings.replayGainPreampDb)} dB) · DVC: ${if (settings.directVolumeControl) "ON (${String.format(Locale.US, "%.1f", settings.dvcHeadroomDb)} dB)" else "OFF"}",
                        badgeBg = Color(0xFFFFD84D)
                    )
                    SignalStageBlock(
                        step = "05 · HARDWARE OUTPUT",
                        detail = "${settings.audioOutputPlugin} · ${settings.volumeSteps} Vol Steps · ${if (settings.gaplessPlayback) "Gapless" else "Standard"}",
                        badgeBg = Color(0xFFFF9DE2)
                    )

                    Spacer(Modifier.height(4.dp))
                    BrutalMechanicalButton(
                        onClick = {
                            onDismiss()
                            onOpenAudioSettings()
                        },
                        containerColor = Color(0xFFCCFF00),
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, tint = Color(0xFF111111))
                            Text(
                                text = "OPEN AUDIO ENGINE SETTINGS",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color(0xFF111111)
                            )
                        }
                    }
                    Spacer(Modifier.height(navBottomInset + 20.dp))
                }
            }
        }
    }
}

@Composable
private fun SignalStageBlock(
    step: String,
    detail: String,
    badgeBg: Color
) {
    val tokens = LocalOrngTokens.current
    val shape = RoundedCornerShape(14.dp)
    Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 4.dp, y = 4.dp)
                .clip(shape)
                .background(tokens.palette.ink)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(tokens.palette.surface)
                .border(2.2.dp, tokens.palette.ink, shape)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(badgeBg)
                    .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(7.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = step,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp
                    ),
                    color = Color(0xFF111111)
                )
            }
            Text(
                text = detail,
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold),
                color = tokens.palette.ink
            )
        }
    }
}

// =========================================================================
// FULL-BLEED MODAL 2: QUEUE MANAGER
// =========================================================================

@Composable
fun QueueManagerFullScreen(
    playback: PlaybackUiState,
    onDismiss: () -> Unit,
    onSelectTrack: (TrackEntity) -> Unit,
    onMoveItem: (Int, Int) -> Unit,
    onRemoveItem: (Int) -> Unit,
    onShuffleQueue: () -> Unit,
    onClearQueue: () -> Unit,
    onSaveAsPlaylist: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var showSaveDialog by remember { mutableStateOf(false) }
    var playlistName by remember { mutableStateOf("Queue Mix") }
    val totalMs = remember(playback.queue) { playback.queue.sumOf { it.durationMs } }

    BackHandler(enabled = true) { onDismiss() }

    OrngBackdrop(
        modifier = Modifier
            .fillMaxSize()
            .testTag("queue_manager_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.palette.surface)
                    .statusBarsPadding()
                    .displayCutoutPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NeoBrutalCircleButton(
                        onClick = onDismiss,
                        bgColor = Color(0xFFFFD84D),
                        size = 44.dp
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close Queue",
                            tint = Color(0xFF111111),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "PLAYBACK QUEUE",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = tokens.palette.ink
                        )
                        Text(
                            text = "${playback.queue.size} tracks · ${formatDurationMs(totalMs)} total",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                            color = tokens.palette.inkMuted
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeoBrutalOptionPill(
                        label = "SHUFFLE",
                        selected = false,
                        onClick = onShuffleQueue,
                        modifier = Modifier.weight(1f)
                    )
                    NeoBrutalOptionPill(
                        label = "SAVE LIST",
                        selected = true,
                        selectedColor = Color(0xFFCCFF00),
                        onClick = { showSaveDialog = true },
                        modifier = Modifier.weight(1f)
                    )
                    NeoBrutalOptionPill(
                        label = "CLEAR",
                        selected = false,
                        onClick = onClearQueue,
                        modifier = Modifier.weight(1f)
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.4.dp)
                        .background(tokens.palette.borderColor)
                )
            }

            if (playback.queue.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    OrngCard(containerColor = tokens.palette.cardHighlight) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            NeoBrutalWinkingMascot(size = 64.dp, isWinking = true, beatPulse = 0.25f)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "QUEUE IS EMPTY",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = Color(0xFF111111)
                                )
                                Text(
                                    "Tap any track in Library or Search to build your listening queue.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFF282433)
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .brutalElasticOverscroll(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = navBottomInset + 28.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(playback.queue, key = { idx, t -> "${t.id}_$idx" }) { idx, trk ->
                        val isCurrent = idx == playback.queueIndex
                        val shape = RoundedCornerShape(14.dp)
                        Box(modifier = Modifier.fillMaxWidth().padding(end = 3.dp, bottom = 3.dp)) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .offset(x = 3.dp, y = 3.dp)
                                    .clip(shape)
                                    .background(tokens.palette.ink)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(shape)
                                    .background(if (isCurrent) Color(0xFFCCFF00) else tokens.palette.surface)
                                    .border(if (isCurrent) 2.4.dp else 1.8.dp, tokens.palette.ink, shape)
                                    .clickable { onSelectTrack(trk) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%02d", idx + 1),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = if (isCurrent) Color(0xFF111111) else tokens.palette.inkMuted
                                )
                                GenerativeAlbumCover(track = trk, size = 40.dp, cornerRadius = 9.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = trk.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black),
                                        color = if (isCurrent) Color(0xFF111111) else tokens.palette.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${trk.artist} · ${trk.codec} · ${formatDurationMs(trk.durationMs)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                        color = if (isCurrent) Color(0xFF282433) else tokens.palette.inkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (idx > 0) {
                                    IconButton(onClick = { onMoveItem(idx, idx - 1) }, modifier = Modifier.size(34.dp)) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(16.dp), tint = if (isCurrent) Color(0xFF111111) else tokens.palette.ink)
                                    }
                                }
                                if (idx < playback.queue.lastIndex) {
                                    IconButton(onClick = { onMoveItem(idx, idx + 1) }, modifier = Modifier.size(34.dp)) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(16.dp), tint = if (isCurrent) Color(0xFF111111) else tokens.palette.ink)
                                    }
                                }
                                IconButton(onClick = { onRemoveItem(idx) }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove from queue", modifier = Modifier.size(16.dp), tint = tokens.palette.danger)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        BounzeFullBleedDialog(onDismissRequest = { showSaveDialog = false }) {
            OrngBackdrop(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize().imePadding()) {
                    BrutalModalTopHeader(
                        title = "SAVE QUEUE",
                        subtitle = "CREATE A NEW PLAYLIST FROM ${playback.queue.size} TRACKS",
                        headerBg = Color(0xFFCCFF00),
                        onClose = { showSaveDialog = false }
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SettingsGroupCard("Playlist Details", Color(0xFFFFD84D)) {
                            BrutalTagInputField(
                                label = "PLAYLIST NAME",
                                value = playlistName,
                                onValueChange = { playlistName = it }
                            )
                        }
                        BrutalMechanicalButton(
                            onClick = {
                                if (playlistName.isNotBlank()) onSaveAsPlaylist(playlistName.trim())
                                showSaveDialog = false
                            },
                            containerColor = Color(0xFFCCFF00),
                            modifier = Modifier.fillMaxWidth().height(52.dp)
                        ) {
                            Text(
                                text = "SAVE PLAYLIST",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color(0xFF111111)
                            )
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// FULL-BLEED MODAL 3: EDIT TRACK TAGS
// =========================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrackTagEditorDialog(
    track: TrackEntity,
    onDismiss: () -> Unit,
    onPickCoverArt: () -> Unit,
    onSave: (TrackEntity) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val scope = rememberCoroutineScope()
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var title by remember(track.id) { mutableStateOf(track.title) }
    var artist by remember(track.id) { mutableStateOf(track.artist) }
    var album by remember(track.id) { mutableStateOf(track.album) }
    var albumArtist by remember(track.id) { mutableStateOf(track.albumArtist) }
    var composer by remember(track.id) { mutableStateOf(track.composer) }
    var producer by remember(track.id) { mutableStateOf(track.producer) }
    var distributor by remember(track.id) { mutableStateOf(track.distributor) }
    var isrc by remember(track.id) { mutableStateOf(track.isrc) }
    var discNoStr by remember(track.id) { mutableStateOf(track.discNumber) }
    var copyright by remember(track.id) { mutableStateOf(track.copyright) }
    var genre by remember(track.id) { mutableStateOf(track.genre) }
    var yearStr by remember(track.id) { mutableStateOf(if (track.year > 0) track.year.toString() else "") }
    var trackNoStr by remember(track.id) { mutableStateOf(if (track.trackNumber > 0) track.trackNumber.toString() else "") }
    var bpmStr by remember(track.id) { mutableStateOf(track.bpm.toString()) }
    var moodTags by remember(track.id) { mutableStateOf(track.moodTags) }
    var notes by remember(track.id) { mutableStateOf(track.linerNotes) }
    var rating by remember(track.id) { mutableIntStateOf(track.rating) }
    var artUri by remember(track.id, track.artUri) { mutableStateOf(track.artUri) }
    var onlineMatches by remember(track.id) { mutableStateOf<List<OnlineMetadataMatch>>(emptyList()) }
    var onlineSearching by remember(track.id) { mutableStateOf(false) }
    var onlineStatus by remember(track.id) { mutableStateOf("") }

    fun commitSave() {
        onSave(
            track.copy(
                title = title.trim().ifBlank { track.title },
                artist = artist.trim().ifBlank { track.artist },
                album = album.trim().ifBlank { track.album },
                albumArtist = albumArtist.trim(),
                composer = composer.trim(),
                producer = producer.trim(),
                distributor = distributor.trim(),
                isrc = isrc.trim(),
                discNumber = discNoStr.trim().ifBlank { "1" },
                copyright = copyright.trim(),
                genre = genre.trim().ifBlank { track.genre },
                year = yearStr.toIntOrNull() ?: track.year,
                trackNumber = trackNoStr.toIntOrNull() ?: track.trackNumber,
                bpm = (bpmStr.toIntOrNull() ?: track.bpm).coerceIn(40, 220),
                rating = rating,
                moodTags = moodTags.trim(),
                linerNotes = notes.trim(),
                artUri = artUri
            )
        )
    }

    BounzeFullBleedDialog(onDismissRequest = onDismiss) {
        OrngBackdrop(
            modifier = Modifier
                .fillMaxSize()
                .testTag("track_tag_editor_fullscreen")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
            ) {
                BrutalModalTopHeader(
                    title = "EDIT TRACK TAGS",
                    subtitle = "${track.codec.uppercase(Locale.US)} · ${track.bitDepth}-BIT · ${track.bitrateKbps} KBPS",
                    headerBg = Color(0xFFFFD84D),
                    onClose = onDismiss,
                    trailingAction = {
                        BrutalMechanicalButton(
                            onClick = ::commitSave,
                            containerColor = Color(0xFFCCFF00),
                            shadowOffset = 3.dp,
                            cornerRadius = 10.dp,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                Text(
                                    text = "SAVE",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = Color(0xFF111111),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .brutalElasticOverscroll()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SettingsGroupCard("Cover Art & Online Match", Color(0xFFCCFF00)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(tokens.palette.surface2)
                                    .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
                            ) {
                                if (!artUri.isNullOrBlank()) {
                                    AsyncImage(
                                        model = artUri,
                                        contentDescription = title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    GenerativeAlbumCover(track = track, size = 96.dp, cornerRadius = 14.dp)
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BrutalMechanicalButton(
                                    onClick = onPickCoverArt,
                                    containerColor = Color(0xFF7CD4FF),
                                    shadowOffset = 3.dp,
                                    cornerRadius = 10.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(vertical = 10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Rounded.Image, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                        Text(
                                            text = "LOCAL PHOTO",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = Color(0xFF111111),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                BrutalMechanicalButton(
                                    onClick = {
                                        scope.launch {
                                            onlineSearching = true
                                            onlineStatus = ""
                                            val results = BounzeOnlineService.searchOnlineArtworkAndTags(title, artist)
                                            val credits = BounzeOnlineService.fetchExtendedTrackCredits(title, artist)
                                            if (credits.albumArtist.isNotBlank() && albumArtist.isBlank()) albumArtist = credits.albumArtist
                                            if (credits.composer.isNotBlank()) composer = credits.composer
                                            if (credits.producer.isNotBlank()) producer = credits.producer
                                            if (credits.distributor.isNotBlank()) distributor = credits.distributor
                                            if (credits.isrc.isNotBlank()) isrc = credits.isrc
                                            if (credits.discNumber.isNotBlank()) discNoStr = credits.discNumber
                                            if (credits.copyright.isNotBlank()) copyright = credits.copyright
                                            if (credits.releaseDate.length >= 4 && yearStr.isBlank()) yearStr = credits.releaseDate.take(4)
                                            onlineMatches = results
                                            onlineStatus = if (results.isEmpty()) {
                                                "Credits synced from Apple/Deezer/MusicBrainz"
                                            } else {
                                                "Found ${results.size} Hi-Res covers + studio credits — tap to apply"
                                            }
                                            onlineSearching = false
                                        }
                                    },
                                    containerColor = Color(0xFFFF9DE2),
                                    shadowOffset = 3.dp,
                                    cornerRadius = 10.dp,
                                    modifier = Modifier.fillMaxWidth().testTag("fetch_online_art_btn"),
                                    contentPadding = PaddingValues(vertical = 10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (onlineSearching) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(14.dp),
                                                strokeWidth = 2.dp,
                                                color = Color(0xFF111111)
                                            )
                                        } else {
                                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                        }
                                        Text(
                                            text = if (onlineSearching) "SEARCHING..." else "FETCH ONLINE",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = Color(0xFF111111),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        if (onlineStatus.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF111111))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = onlineStatus.uppercase(Locale.US),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 9.5.sp
                                    ),
                                    color = Color(0xFFCCFF00)
                                )
                            }
                        }

                        if (onlineMatches.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                onlineMatches.take(6).forEach { match ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(tokens.palette.surface2)
                                            .border(2.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
                                            .bouncyClick {
                                                title = match.title
                                                artist = match.artist
                                                album = match.album
                                                genre = match.genre
                                                yearStr = match.year.toString()
                                                artUri = match.artworkUrl
                                                onlineStatus = "Applied online cover & metadata!"
                                                onlineMatches = emptyList()
                                            }
                                            .padding(8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AsyncImage(
                                            model = match.artworkUrl,
                                            contentDescription = match.album,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = match.title,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                                color = tokens.palette.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${match.artist} · ${match.album} (${match.year})",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                                color = tokens.palette.inkMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        OrngPillBadge(text = "USE", bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF111111), useMono = true)
                                    }
                                }
                            }
                        }
                    }

                    SettingsGroupCard("Core Track Info", Color(0xFF7CD4FF)) {
                        BrutalTagInputField(label = "TRACK TITLE", value = title, onValueChange = { title = it })
                        BrutalTagInputField(label = "ARTIST", value = artist, onValueChange = { artist = it })
                        BrutalTagInputField(label = "ALBUM", value = album, onValueChange = { album = it })
                        BrutalTagInputField(label = "ALBUM ARTIST", value = albumArtist, onValueChange = { albumArtist = it })
                    }

                    SettingsGroupCard("Genre, Year & Tempo", Color(0xFFFF9DE2)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            BrutalTagInputField(
                                label = "GENRE",
                                value = genre,
                                onValueChange = { genre = it },
                                modifier = Modifier.weight(1.3f)
                            )
                            BrutalTagInputField(
                                label = "YEAR",
                                value = yearStr,
                                onValueChange = { yearStr = it.filter(Char::isDigit).take(4) },
                                modifier = Modifier.weight(0.7f)
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            BrutalTagInputField(
                                label = "TRACK #",
                                value = trackNoStr,
                                onValueChange = { trackNoStr = it.filter(Char::isDigit).take(3) },
                                modifier = Modifier.weight(1f)
                            )
                            BrutalTagInputField(
                                label = "DISC #",
                                value = discNoStr,
                                onValueChange = { discNoStr = it.take(4) },
                                modifier = Modifier.weight(1f)
                            )
                            BrutalTagInputField(
                                label = "BPM",
                                value = bpmStr,
                                onValueChange = { bpmStr = it.filter(Char::isDigit).take(3) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    SettingsGroupCard("Studio Credits & Label", Color(0xFFC7B8FF)) {
                        BrutalTagInputField(label = "COMPOSER / SONGWRITER", value = composer, onValueChange = { composer = it })
                        BrutalTagInputField(label = "PRODUCER", value = producer, onValueChange = { producer = it })
                        BrutalTagInputField(label = "RECORD LABEL / DISTRIBUTOR", value = distributor, onValueChange = { distributor = it })
                        BrutalTagInputField(label = "ISRC CODE", value = isrc, onValueChange = { isrc = it.uppercase(Locale.US) })
                        BrutalTagInputField(label = "COPYRIGHT", value = copyright, onValueChange = { copyright = it })
                    }

                    SettingsGroupCard("Rating, Mood & Liner Notes", Color(0xFFFFD84D)) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "TRACK RATING ($rating/5)",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = tokens.palette.inkMuted
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                for (star in 1..5) {
                                    val lit = rating >= star
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (lit) Color(0xFFFFD84D) else tokens.palette.surface2)
                                            .border(if (lit) 2.4.dp else 1.6.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                                            .bouncyClick { rating = if (rating == star) 0 else star },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = "$star stars",
                                            tint = if (lit) Color(0xFF111111) else tokens.palette.inkMuted,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }

                        BrutalTagInputField(
                            label = "MOOD TAGS (COMMA-SEPARATED)",
                            value = moodTags,
                            onValueChange = { moodTags = it }
                        )

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("Chill", "Hype", "Late Night", "Focus", "Dreamy", "Retro").forEach { tag ->
                                val alreadyHas = moodTags.contains(tag, ignoreCase = true)
                                NeoBrutalOptionPill(
                                    label = if (alreadyHas) "ON · $tag" else "+ $tag",
                                    selected = alreadyHas,
                                    selectedColor = Color(0xFFCCFF00),
                                    leadingIcon = if (alreadyHas) Icons.Rounded.Check else null,
                                    onClick = {
                                        val parts = moodTags.split(",").map { it.trim() }.filter { it.isNotBlank() }.toMutableList()
                                        if (alreadyHas) {
                                            parts.removeAll { it.equals(tag, ignoreCase = true) }
                                        } else {
                                            parts.add(tag)
                                        }
                                        moodTags = parts.joinToString(", ")
                                    }
                                )
                            }
                        }

                        BrutalTagInputField(
                            label = "LINER NOTES",
                            value = notes,
                            onValueChange = { notes = it },
                            singleLine = false,
                            minLines = 3
                        )
                    }

                    Spacer(Modifier.height(navBottomInset + 20.dp))
                }
            }
        }
    }
}

@Composable
private fun BrutalTagInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1
) {
    val tokens = LocalOrngTokens.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 9.5.sp,
                letterSpacing = 0.6.sp
            ),
            color = tokens.palette.inkMuted
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(tokens.palette.surface2)
                .border(2.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = if (singleLine) 11.dp else 10.dp)
        ) {
            if (value.isEmpty()) {
                Text(
                    text = "Enter ${label.lowercase(Locale.US)}...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.palette.inkMuted.copy(alpha = 0.6f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                minLines = minLines,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = tokens.palette.ink,
                    fontWeight = FontWeight.Bold
                ),
                cursorBrush = SolidColor(tokens.palette.accent),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// =========================================================================
// FULL-BLEED MODAL 4: QUICK JUMP PALETTE
// =========================================================================

@Composable
fun QuickJumpPaletteDialog(
    tracks: List<TrackEntity>,
    onDismiss: () -> Unit,
    onPlayTrack: (TrackEntity) -> Unit,
    onNavigateTab: (Int) -> Unit,
    onSelectTheme: (String) -> Unit,
    onOpenNowPlaying: () -> Unit = {}
) {
    val tokens = LocalOrngTokens.current
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var query by remember { mutableStateOf("") }

    val matchingTracks = remember(tracks, query) {
        if (query.isBlank()) tracks.take(8)
        else tracks.filter {
            it.title.contains(query, true) || it.artist.contains(query, true) || it.album.contains(query, true)
        }.take(14)
    }
    val matchingThemes = remember(query) {
        OrngThemes.allBuiltIn.filter { query.isBlank() || it.name.contains(query, true) }.take(8)
    }
    val tabs = listOf(
        -1 to "Now Playing Deck & Synced Lyrics",
        0 to "Library (Folders, Albums, Artists, Playlists)",
        1 to "Equalizer (10-Band, Tone, Study Timer)",
        2 to "Search (Songs, Albums, Artists, Lyrics)",
        3 to "Studio Hub (Themes, Widgets, Arcade, Settings)"
    ).filter { query.isBlank() || it.second.contains(query, true) }

    BounzeFullBleedDialog(onDismissRequest = onDismiss) {
        OrngBackdrop(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize().imePadding()) {
                BrutalModalTopHeader(
                    title = "QUICK JUMP",
                    subtitle = "INSTANT TRACK, THEME & STUDIO NAVIGATION",
                    headerBg = Color(0xFFCCFF00),
                    onClose = onDismiss
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .brutalElasticOverscroll(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = navBottomInset + 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .offset(x = 4.dp, y = 4.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF111111))
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(tokens.palette.surface)
                                    .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 14.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.Search, contentDescription = null, tint = tokens.palette.ink)
                                Box(modifier = Modifier.weight(1f)) {
                                    if (query.isEmpty()) {
                                        Text(
                                            text = "Jump to track, theme, or studio...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = tokens.palette.inkMuted
                                        )
                                    }
                                    BasicTextField(
                                        value = query,
                                        onValueChange = { query = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            color = tokens.palette.ink,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        cursorBrush = SolidColor(tokens.palette.accent),
                                        modifier = Modifier.fillMaxWidth().testTag("quick_jump_input")
                                    )
                                }
                                if (query.isNotEmpty()) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear",
                                        tint = tokens.palette.ink,
                                        modifier = Modifier.size(18.dp).clickable { query = "" }
                                    )
                                }
                            }
                        }
                    }

                    if (tabs.isNotEmpty()) {
                        item {
                            Text(
                                text = "DESTINATIONS",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = tokens.palette.inkMuted,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        items(tabs, key = { "tab_${it.first}" }) { (idx, label) ->
                            Box(modifier = Modifier.fillMaxWidth().padding(end = 3.dp, bottom = 3.dp)) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .offset(x = 3.dp, y = 3.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(tokens.palette.ink)
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(tokens.palette.surface2)
                                        .border(2.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
                                        .bouncyClick {
                                            if (idx < 0) onOpenNowPlaying() else onNavigateTab(idx)
                                            onDismiss()
                                        }
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black),
                                        color = tokens.palette.ink,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OrngPillBadge(
                                        text = if (idx < 0) "DECK" else "TAB",
                                        bgColor = Color(0xFFFFD84D),
                                        contentColor = Color(0xFF111111),
                                        useMono = true
                                    )
                                }
                            }
                        }
                    }

                    if (matchingTracks.isNotEmpty()) {
                        item {
                            Text(
                                text = "TRACKS",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = tokens.palette.inkMuted,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                        items(matchingTracks, key = { "trk_${it.id}" }) { t ->
                            Box(modifier = Modifier.fillMaxWidth().padding(end = 3.dp, bottom = 3.dp)) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .offset(x = 3.dp, y = 3.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(tokens.palette.ink)
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(tokens.palette.surface)
                                        .border(2.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
                                        .bouncyClick {
                                            onPlayTrack(t)
                                            onDismiss()
                                        }
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    GenerativeAlbumCover(track = t, size = 40.dp, cornerRadius = 8.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = t.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black),
                                            color = tokens.palette.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = t.artist,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.palette.inkMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    OrngPillBadge(text = "PLAY", bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF111111), useMono = true)
                                }
                            }
                        }
                    }

                    if (matchingThemes.isNotEmpty()) {
                        item {
                            Text(
                                text = "THEMES",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = tokens.palette.inkMuted,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                        items(matchingThemes, key = { "thm_${it.id}" }) { thm ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(tokens.palette.surface)
                                    .border(2.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
                                    .bouncyClick {
                                        onSelectTheme(thm.id)
                                        onDismiss()
                                    }
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Theme: ${thm.name}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.palette.ink
                                )
                                OrngPillBadge(text = "APPLY", bgColor = Color(0xFFFF9DE2), contentColor = Color(0xFF111111), useMono = true)
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// FULL-BLEED MODAL 5: LYRICS SOURCE & MANUAL SEARCH
// =========================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LyricsSourceFullScreen(
    initialTitle: String,
    initialArtist: String,
    preferredProviderId: String,
    onSelectProvider: (LyricsProvider, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var customTitle by remember(initialTitle) { mutableStateOf(initialTitle) }
    var customArtist by remember(initialArtist) { mutableStateOf(initialArtist) }

    BounzeFullBleedDialog(onDismissRequest = onDismiss) {
        OrngBackdrop(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize().imePadding()) {
                BrutalModalTopHeader(
                    title = "LYRICS SOURCE",
                    subtitle = "MANUAL SEARCH & 10 LIVE SYNCED PROVIDERS",
                    headerBg = Color(0xFF7CD4FF),
                    onClose = onDismiss
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .brutalElasticOverscroll()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SettingsGroupCard("Manual Query Override", Color(0xFFFFD84D)) {
                        BrutalTagInputField(label = "SONG TITLE", value = customTitle, onValueChange = { customTitle = it })
                        BrutalTagInputField(label = "ARTIST NAME", value = customArtist, onValueChange = { customArtist = it })
                    }

                    SettingsGroupCard("Select Lyrics Provider", Color(0xFFCCFF00)) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LyricsProvider.entries.forEach { prov ->
                                NeoBrutalOptionPill(
                                    label = prov.label,
                                    selected = preferredProviderId == prov.id,
                                    selectedColor = Color(0xFFCCFF00),
                                    onClick = {
                                        onSelectProvider(prov, customTitle.trim(), customArtist.trim())
                                        onDismiss()
                                    }
                                )
                            }
                        }
                    }

                    BrutalMechanicalButton(
                        onClick = {
                            val prov = LyricsProvider.byId(preferredProviderId)
                            onSelectProvider(prov, customTitle.trim(), customArtist.trim())
                            onDismiss()
                        },
                        containerColor = Color(0xFFCCFF00),
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        Text(
                            text = "SEARCH SYNCED LYRICS NOW",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = Color(0xFF111111)
                        )
                    }
                    Spacer(Modifier.height(navBottomInset + 20.dp))
                }
            }
        }
    }
}

// =========================================================================
// FULL-BLEED MODAL 6: EXPORT WAV CLIP / RINGTONE TRIMMER (REAL WAVEFORM)
// =========================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExportWavClipFullScreen(
    track: TrackEntity,
    durationMs: Long,
    initialStartMs: Long,
    initialEndMs: Long,
    onExportWav: (Long, Long) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val safeDur = durationMs.coerceAtLeast(5_000L)
    var startMs by remember(track.id) { mutableLongStateOf(initialStartMs.coerceIn(0L, safeDur - 1_000L)) }
    var endMs by remember(track.id) { mutableLongStateOf(initialEndMs.coerceIn(startMs + 1_000L, safeDur)) }
    val realPeaks = remember(track.waveformPeaksJson) { parseRealAudioPeaks(track.waveformPeaksJson, 44) }

    BounzeFullBleedDialog(onDismissRequest = onDismiss) {
        OrngBackdrop(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                BrutalModalTopHeader(
                    title = "EXPORT WAV CLIP",
                    subtitle = "${track.title.uppercase(Locale.US)} · 24-BIT PCM TRIMMER",
                    headerBg = Color(0xFFFF9DE2),
                    onClose = onDismiss
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .brutalElasticOverscroll()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SettingsGroupCard("Real Waveform Trim Preview", Color(0xFFFFD84D)) {
                        val inFrac = (startMs.toFloat() / safeDur).coerceIn(0f, 1f)
                        val outFrac = (endMs.toFloat() / safeDur).coerceIn(inFrac, 1f)
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(72.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF14151D))
                                .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                .padding(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            val bars = realPeaks.size
                            val gap = 2.4.dp.toPx()
                            val bw = ((size.width - gap * (bars - 1)) / bars).coerceAtLeast(2f)
                            val cy = size.height / 2f
                            for (i in 0 until bars) {
                                val f = i.toFloat() / (bars - 1).coerceAtLeast(1)
                                val inRange = f in inFrac..outFrac
                                val amp = realPeaks[i].coerceIn(0.16f, 0.96f)
                                val bh = size.height * amp
                                drawRoundRect(
                                    color = if (inRange) Color(0xFFCCFF00) else Color(0xFF393D52),
                                    topLeft = Offset(i * (bw + gap), cy - bh / 2f),
                                    size = Size(bw, bh),
                                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                )
                            }
                            drawLine(Color(0xFF7CD4FF), Offset(inFrac * size.width, 0f), Offset(inFrac * size.width, size.height), strokeWidth = 4f)
                            drawLine(Color(0xFFFF4D9E), Offset(outFrac * size.width, 0f), Offset(outFrac * size.width, size.height), strokeWidth = 4f)
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            OrngPillBadge(text = "IN ${formatDurationMs(startMs)}", bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF111111), useMono = true)
                            OrngPillBadge(text = "LEN ${formatDurationMs((endMs - startMs).coerceAtLeast(0L))}", bgColor = Color(0xFFFFD84D), contentColor = Color(0xFF111111), useMono = true)
                            OrngPillBadge(text = "OUT ${formatDurationMs(endMs)}", bgColor = Color(0xFF7CD4FF), contentColor = Color(0xFF111111), useMono = true)
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            NeoBrutalOptionPill(
                                label = "15s CLIP",
                                selected = false,
                                onClick = { endMs = minOf(safeDur, startMs + 15_000L) }
                            )
                            NeoBrutalOptionPill(
                                label = "30s RINGTONE",
                                selected = false,
                                onClick = { endMs = minOf(safeDur, startMs + 30_000L) }
                            )
                            NeoBrutalOptionPill(
                                label = "FULL TRACK",
                                selected = startMs == 0L && endMs == safeDur,
                                onClick = { startMs = 0L; endMs = safeDur }
                            )
                        }

                        Text(
                            text = "START POINT",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = tokens.palette.inkMuted
                        )
                        NeoBrutalSlider(
                            value = startMs.toFloat(),
                            onValueChange = { v ->
                                startMs = v.toLong().coerceIn(0L, (endMs - 1_000L).coerceAtLeast(0L))
                            },
                            valueRange = 0f..safeDur.toFloat(),
                            fillColor = Color(0xFFCCFF00)
                        )
                        Text(
                            text = "END POINT",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = tokens.palette.inkMuted
                        )
                        NeoBrutalSlider(
                            value = endMs.toFloat(),
                            onValueChange = { v ->
                                endMs = v.toLong().coerceIn((startMs + 1_000L).coerceAtMost(safeDur), safeDur)
                            },
                            valueRange = 0f..safeDur.toFloat(),
                            fillColor = Color(0xFF7CD4FF)
                        )
                    }

                    BrutalMechanicalButton(
                        onClick = {
                            onExportWav(startMs, endMs)
                            onDismiss()
                        },
                        containerColor = Color(0xFFCCFF00),
                        modifier = Modifier.fillMaxWidth().height(54.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = Color(0xFF111111))
                            Text(
                                text = "EXPORT 24-BIT WAV CLIP",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color(0xFF111111)
                            )
                        }
                    }
                    Spacer(Modifier.height(navBottomInset + 20.dp))
                }
            }
        }
    }
}
