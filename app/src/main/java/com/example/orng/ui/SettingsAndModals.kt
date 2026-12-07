package com.example.orng.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SpeakerGroup
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerticalAlignTop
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import coil.compose.AsyncImage
import com.example.orng.PlaybackUiState
import com.example.orng.auth.GoogleAccountSnapshot
import com.example.orng.data.AudioImporter
import com.example.orng.data.OrngSettingsState
import com.example.orng.data.SeekbarStyle
import com.example.orng.data.StructuredTrackCredits
import com.example.orng.data.TrackEntity
import com.example.orng.lyrics.LyricsProvider
import com.example.orng.lyrics.LyricsTranslator
import com.example.orng.online.ArtistBioInfo
import com.example.orng.online.BounzeOnlineService
import com.example.orng.online.OnlineMetadataMatch
import com.example.orng.online.TrackCreditsInfo
import com.example.ui.theme.AlbumArtPastelExtractor
import com.example.ui.theme.FontPairing
import com.example.ui.theme.LocalOrngTokens
import com.example.ui.theme.OrngThemes
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

private data class SettingsCategorySpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val countLabel: String,
    val icon: ImageVector,
    val badgeBg: Color,
    val keywords: String
)

private data class DirectSettingIndexEntry(
    val title: String,
    val subtitle: String,
    val categoryId: String,
    val categoryTitle: String,
    val badgeBg: Color,
    val tags: String
)

private data class AudiophileDspProfile(
    val id: String,
    val label: String,
    val summary: String,
    val badgeBg: Color,
    val apply: (OrngSettingsState) -> OrngSettingsState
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

private val audiophileDspProfiles = listOf(
    AudiophileDspProfile(
        id = "BIT_PERFECT",
        label = "BIT-PERFECT",
        summary = "AAudio · Native kHz · 32-bit Float · SoX VHQ · Gapless",
        badgeBg = Color(0xFFCCFF00),
        apply = { s ->
            s.copy(
                audioOutputPlugin = "AAUDIO",
                sampleRateHz = 0,
                bitDepth = 32,
                resamplerQuality = "SOX_VHQ",
                directVolumeControl = true,
                dvcHeadroomDb = -3.0f,
                replayGainMode = "ALBUM",
                gaplessPlayback = true,
                crossfadeSeconds = 0f,
                skipSilence = false,
                monoDownmix = false
            )
        }
    ),
    AudiophileDspProfile(
        id = "CLUB_DVC",
        label = "CLUB DVC",
        summary = "Hi-Res Direct · 96 kHz · DVC -4.5 dB · 3.5s Crossfade",
        badgeBg = Color(0xFFFF785A),
        apply = { s ->
            s.copy(
                audioOutputPlugin = "HI_RES_DIRECT",
                sampleRateHz = 96000,
                bitDepth = 24,
                resamplerQuality = "SOX_HQ",
                directVolumeControl = true,
                dvcHeadroomDb = -4.5f,
                limiterEnabled = true,
                toneEnabled = true,
                crossfadeSeconds = 3.5f,
                gaplessPlayback = true
            )
        }
    ),
    AudiophileDspProfile(
        id = "NIGHT_PODCAST",
        label = "NIGHT VOICE",
        summary = "Loudness Norm · Skip Silence · Track Gain · 2.0s Crossfade",
        badgeBg = Color(0xFF7CD4FF),
        apply = { s ->
            s.copy(
                loudnessNormalize = true,
                skipSilence = true,
                replayGainMode = "TRACK",
                crossfadeSeconds = 2.0f,
                duckOnNotifications = true,
                sleepFadeLast10s = true
            )
        }
    ),
    AudiophileDspProfile(
        id = "BATTERY_SAVER",
        label = "ECO MODE",
        summary = "AudioTrack · 44.1 kHz · 16-bit · SW Fast Resampler",
        badgeBg = Color(0xFFFFD84D),
        apply = { s ->
            s.copy(
                audioOutputPlugin = "AUDIOTRACK",
                sampleRateHz = 44100,
                bitDepth = 16,
                resamplerQuality = "SW_LINEAR",
                visFpsCap = 30
            )
        }
    )
)

private fun buildDirectSettingsSearchIndex(exactLangCount: Int): List<DirectSettingIndexEntry> = listOf(
    DirectSettingIndexEntry("App Icon (16 Styles)", "Acid Mascot, Obsidian, Vinyl, Cyber & more", "LOOK", "Look & Feel", Color(0xFFD2F56F), "icon launcher alias mascot obsidian vinyl"),
    DirectSettingIndexEntry("Auto Time-of-Day Theme", "Switch Daylight, Evening & Night themes", "LOOK", "Look & Feel", Color(0xFFD2F56F), "time daylight night evening theme schedule"),
    DirectSettingIndexEntry("Seekbar Style", "Wave, Squiggle, ECG Pulse, Pixel & Cassette", "LOOK", "Look & Feel", Color(0xFFD2F56F), "seekbar progress bar wave squiggle ecg pixel"),
    DirectSettingIndexEntry("Font Pairing & Scale", "Display/mono fonts and scale (85%–130%)", "LOOK", "Look & Feel", Color(0xFFD2F56F), "font typography size scale"),
    DirectSettingIndexEntry("Paper & Grid Backdrop", "Graph, Checker, Dot Matrix, Notebook", "LOOK", "Look & Feel", Color(0xFFD2F56F), "paper grid checker dot notebook background"),
    DirectSettingIndexEntry("Audio Output Engine", "AAudio, Hi-Res Direct, OpenSL, AudioTrack", "AUDIO", "Audio", Color(0xFFFF785A), "aaudio opensl audiotrack hi-res output"),
    DirectSettingIndexEntry("Target Sample Rate", "Native or upsampled 44.1 – 192 kHz", "AUDIO", "Audio", Color(0xFFFF785A), "sample rate 44.1 48 96 192 khz"),
    DirectSettingIndexEntry("Float DSP Bit Depth", "16-bit, 24-bit Hi-Res, or 32-bit Float", "AUDIO", "Audio", Color(0xFFFF785A), "bit depth 16 24 32 float"),
    DirectSettingIndexEntry("DVC & Headroom Gain", "Bypass system compressor for cleaner bass", "AUDIO", "Audio", Color(0xFFFF785A), "dvc direct volume headroom gain"),
    DirectSettingIndexEntry("ReplayGain & Preamp", "Track/Album loudness & peak protection", "AUDIO", "Audio", Color(0xFFFF785A), "replaygain preamp loudness"),
    DirectSettingIndexEntry("Crossfade & Gapless", "Zero-gap albums and smooth crossfades", "AUDIO", "Audio", Color(0xFFFF785A), "crossfade gapless transition"),
    DirectSettingIndexEntry("Skip Silence & Mono", "Trim silent gaps or sum to mono", "AUDIO", "Audio", Color(0xFFFF785A), "skip silence mono stereo"),
    DirectSettingIndexEntry("EQ Band Architecture", "10-Band, Parametric Q, 15-Band, 31-Band", "EQ", "Equalizer", Color(0xFFB39CFF), "eq equalizer parametric 10 15 31 band"),
    DirectSettingIndexEntry("Limiter & Auto-Assign", "Anti-clipping & per-output EQ curves", "EQ", "Equalizer", Color(0xFFB39CFF), "limiter clip bluetooth speaker eq"),
    DirectSettingIndexEntry("Bass & Treble Shelf Hz", "Hardware-style tone shelf cutoff controls", "EQ", "Equalizer", Color(0xFFB39CFF), "bass treble tone frequency hz"),
    DirectSettingIndexEntry("Visualizer & FPS Cap", "Spectrum layer and 30/60/120 FPS target", "VISUALIZATION", "Visuals", Color(0xFF7CD4FF), "visualizer spectrum 60 120 fps"),
    DirectSettingIndexEntry("Blur, Saturation & Dim", "Tune background cover atmosphere", "BACKGROUND", "Backdrop", Color(0xFFFFA3EB), "blur saturation dim background"),
    DirectSettingIndexEntry("Hi-Res Art & Dynamic Tint", "Adapt UI accents from playing cover", "ALBUM_ART", "Album Art", Color(0xFFFFD84D), "album art cover tint square radius"),
    DirectSettingIndexEntry("Auto-Scan & CUE Sheets", "Index local audio & synced .LRC on launch", "LIBRARY", "Scanner", Color(0xFF8CFF9B), "scan folder cue sheet short tracks"),
    DirectSettingIndexEntry("List View, Sort & Badges", "Grid density, sort order & codec pills", "LISTS", "Lists", Color(0xFFFFC98B), "list grid sort codec badges track numbers"),
    DirectSettingIndexEntry("Headset & BT Auto-Play", "Wired/BT resume & double-press actions", "HEADSET", "Headset", Color(0xFF7AE7DF), "bluetooth headset wired resume disconnect"),
    DirectSettingIndexEntry("Lock Screen & Shade", "Full-res art, blur & pinned controls", "LOCK_SCREEN", "Lock Screen", Color(0xFFC9B5FF), "lock screen notification pinned"),
    DirectSettingIndexEntry("Translation ($exactLangCount Langs)", "Set global target language for lyrics", "LYRICS", "Lyrics", Color(0xFFFF85B3), "translation language english spanish korean japanese tagalog"),
    DirectSettingIndexEntry("Lyrics Providers & Baybayin", "10 providers, phonetics & Baybayin", "LYRICS", "Lyrics", Color(0xFFFF85B3), "lyrics lrclib netease apple musixmatch baybayin pronunciation"),
    DirectSettingIndexEntry("Swipe, Double-Tap & Shake", "Cover gestures & volume key track skip", "GESTURES", "Gestures", Color(0xFFDAFF52), "gesture swipe double tap shake shuffle"),
    DirectSettingIndexEntry("Sleep Timer & Pomodoro", "Track-end wait, 10s fade & focus timer", "SLEEP", "Sleep", Color(0xFFA7C7FF), "sleep timer pomodoro fade"),
    DirectSettingIndexEntry("Backup, Cache & Reset", "JSON/ZIP export, cache clear & reset", "BACKUP", "Backup", Color(0xFFFFB3EB), "backup export import json zip cache reset")
)

object BounzeAppIconManager {
    private const val PREF_NAME = "bounze_app_icon_prefs"
    private const val KEY_ACTIVE_ICON = "active_icon_id"
    private const val KEY_AUTO_TIME_THEME = "auto_time_theme_enabled"

    private fun resolveAliasComponent(context: Context, aliasSuffix: String): ComponentName? {
        val pm = context.packageManager
        val pkg = context.packageName
        val candidates = listOf(
            ComponentName(pkg, "com.example.$aliasSuffix"),
            ComponentName(pkg, "$pkg.$aliasSuffix")
        ).distinct()

        for (comp in candidates) {
            val found = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getActivityInfo(
                        comp,
                        PackageManager.ComponentInfoFlags.of(PackageManager.MATCH_DISABLED_COMPONENTS.toLong())
                    )
                } else {
                    @Suppress("DEPRECATION")
                    pm.getActivityInfo(comp, PackageManager.MATCH_DISABLED_COMPONENTS)
                }
                true
            }.getOrDefault(false)
            if (found) return comp
        }
        return null
    }

    fun getSelectedIconId(context: Context): String {
        val pm = context.packageManager
        for (preset in bounzeAppIconPresets) {
            val comp = resolveAliasComponent(context, preset.aliasSuffix) ?: continue
            val state = runCatching { pm.getComponentEnabledSetting(comp) }
                .getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
            if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                return preset.id
            }
        }
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_ACTIVE_ICON, "acid_wink")
            .orEmpty()
            .ifBlank { "acid_wink" }
    }

    fun isAutoTimeThemeEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_AUTO_TIME_THEME, false)

    fun setAutoTimeThemeEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_TIME_THEME, enabled)
            .apply()
    }

    /**
     * Switches the active launcher icon alias cleanly:
     * Enables the new target alias FIRST, then disables all other 15 aliases so Android
     * never drops the launcher icon mid-transition.
     */
    fun applyAppIcon(context: Context, iconId: String): Boolean {
        val target = bounzeAppIconPresets.firstOrNull { it.id == iconId } ?: return false
        val targetComponent = resolveAliasComponent(context, target.aliasSuffix) ?: return false
        val pm = context.packageManager

        val switched = runCatching {
            pm.setComponentEnabledSetting(
                targetComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
            bounzeAppIconPresets.forEach { preset ->
                if (preset.id != target.id) {
                    val otherComp = resolveAliasComponent(context, preset.aliasSuffix) ?: return@forEach
                    val currentState = runCatching { pm.getComponentEnabledSetting(otherComp) }
                        .getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
                    if (currentState != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                        runCatching {
                            pm.setComponentEnabledSetting(
                                otherComp,
                                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                                PackageManager.DONT_KILL_APP
                            )
                        }
                    }
                }
            }
            true
        }.getOrDefault(false)

        if (switched) {
            AppIconSyncBridge.clearPreviewCache()
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ACTIVE_ICON, target.id)
                .apply()
        }
        return switched
    }
}

/**
 * Unpacks every structured credit cleanly from both dedicated TrackEntity columns AND any
 * legacy packed linerNotes (supporting `·`, `\n`, `|`, and `;` separators), leaving `userNotes`
 * strictly for personal user comments.
 */
private fun unpackAllTrackCredits(track: TrackEntity): StructuredTrackCredits {
    val base = AudioImporter.parseStructuredCredits(track)
    var albumArtist = track.albumArtist.trim().ifBlank { base.albumArtist }
    var composer = track.composer.trim().ifBlank { base.composer }
    var producer = track.producer.trim().ifBlank { base.producer }
    var distributor = track.distributor.trim().ifBlank { base.distributor }
    var isrc = track.isrc.trim().ifBlank { base.isrc }
    var copyright = track.copyright.trim().ifBlank { base.copyright }
    var releaseDate = base.releaseDate.ifBlank { if (track.year > 1900) track.year.toString() else "" }
    val cleanFreeNotes = mutableListOf<String>()

    val rawNotes = track.linerNotes.trim()
    if (rawNotes.isNotBlank()) {
        val segments = rawNotes
            .split(Regex("""\s*(?:·|\||;|\r?\n)+\s*"""))
            .map { it.trim() }
            .filter { it.isNotBlank() }

        for (seg in segments) {
            val colonIdx = seg.indexOf(':')
            if (colonIdx in 1..28) {
                val key = seg.substring(0, colonIdx).trim().lowercase(Locale.US)
                val value = seg.substring(colonIdx + 1).trim()
                if (value.isBlank()) continue
                when (key) {
                    "album artist", "albumartist", "album_artist" -> if (albumArtist.isBlank() || albumArtist == track.artist) albumArtist = value
                    "composer", "writer", "writers", "songwriter", "lyricist", "composed by" -> if (composer.isBlank()) composer = value
                    "producer", "producers", "produced by", "engineer" -> if (producer.isBlank()) producer = value
                    "label", "record label", "distributor", "publisher", "organization", "released by" -> if (distributor.isBlank()) distributor = value
                    "isrc", "isrc code" -> if (isrc.isBlank()) isrc = value.uppercase(Locale.US)
                    "copyright", "c", "p", "(c)", "(p)" -> if (copyright.isBlank()) copyright = value
                    "release date", "date", "released", "original date", "year" -> if (releaseDate.isBlank() || releaseDate.length == 4) releaseDate = value
                    "notes", "note", "comment", "comments", "description" -> cleanFreeNotes.add(value)
                    else -> cleanFreeNotes.add(seg)
                }
            } else {
                cleanFreeNotes.add(seg)
            }
        }
    }

    return StructuredTrackCredits(
        albumArtist = albumArtist.ifBlank { track.artist },
        composer = composer,
        producer = producer,
        distributor = distributor,
        isrc = isrc,
        copyright = copyright,
        releaseDate = releaseDate,
        userNotes = cleanFreeNotes.distinct().joinToString("\n")
    )
}

/**
 * Computes the guaranteed safe top inset (maximum of live Compose statusBars, displayCutout,
 * and Android system `status_bar_height` dimen) so full-bleed modal headers never crop under
 * camera punch-holes or status bars while extending their color 100% edge-to-edge.
 */
@Composable
fun rememberSafeEdgeTopPadding(): Dp {
    val context = LocalContext.current
    val density = LocalDensity.current
    val composeStatusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val composeCutoutTop = WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
    val systemFallbackDp = remember(context, density) {
        val resId = context.resources.getIdentifier("status_bar_height", "dimen", "android")
        val px = if (resId > 0) context.resources.getDimensionPixelSize(resId) else 0
        with(density) { px.toDp() }
    }
    return maxOf(composeStatusTop, composeCutoutTop, systemFallbackDp, 28.dp)
}

/**
 * True 100% Zero-Crop Edge-to-Edge Full-Screen Dialog wrapper for Android 8–16:
 * Explicitly configures `fitInsetsTypes = 0` and `setFitInsetsIgnoringVisibility(true)` on API 30+
 * so the Android WindowManager never insets or cuts off the top of the dialog below the status bar.
 */
@Composable
fun BounzeFullBleedDialog(
    onDismissRequest: () -> Unit,
    lightStatusBarIcons: Boolean? = null,
    compactCardMaxWidth: Dp? = null,
    content: @Composable () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val resolvedLightIcons = lightStatusBarIcons ?: !tokens.palette.isDark
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val view = LocalView.current
        val window = (view.parent as? DialogWindowProvider)?.window
        DisposableEffect(window, resolvedLightIcons) {
            window?.let { w ->
                WindowCompat.setDecorFitsSystemWindows(w, false)
                w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
                w.setGravity(Gravity.FILL)
                w.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
                w.decorView.setPadding(0, 0, 0, 0)
                w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                w.addFlags(
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS
                )
                w.setDimAmount(0f)
                @Suppress("DEPRECATION")
                w.statusBarColor = android.graphics.Color.TRANSPARENT
                @Suppress("DEPRECATION")
                w.navigationBarColor = android.graphics.Color.TRANSPARENT

                val attrs = w.attributes
                attrs.width = WindowManager.LayoutParams.MATCH_PARENT
                attrs.height = WindowManager.LayoutParams.MATCH_PARENT
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    attrs.fitInsetsTypes = 0
                    attrs.setFitInsetsIgnoringVisibility(true)
                    attrs.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    attrs.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
                w.attributes = attrs

                val ctrl = WindowCompat.getInsetsController(w, view)
                ctrl.isAppearanceLightStatusBars = resolvedLightIcons
                ctrl.isAppearanceLightNavigationBars = resolvedLightIcons
            }
            onDispose { }
        }
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useFloatingCard = compactCardMaxWidth != null && maxWidth >= 600.dp
            if (useFloatingCard) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x9A0A0A10))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismissRequest
                        )
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 24.dp, vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = compactCardMaxWidth!!)
                            .fillMaxWidth()
                            .heightIn(max = 680.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .border(2.6.dp, tokens.palette.borderColor, RoundedCornerShape(22.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            )
                    ) {
                        content()
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    content()
                }
            }
        }
    }
}

@Composable
fun BrutalModalTopHeader(
    title: String,
    subtitle: String,
    headerBg: Color,
    onClose: () -> Unit,
    trailingAction: (@Composable () -> Unit)? = null,
    mascotMood: BounzyMood? = null
) {
    val tokens = LocalOrngTokens.current
    val safeTop = rememberSafeEdgeTopPadding()
    val isDarkHeader = headerBg.luminance() < 0.35f
    val primaryInk = if (isDarkHeader) Color.White else Color(0xFF111111)
    val secondaryInk = if (isDarkHeader) Color(0xFFCCFF00) else Color(0xFF282433)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(headerBg)
    ) {
        Spacer(modifier = Modifier.fillMaxWidth().height(safeTop))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NeoBrutalCircleButton(
                onClick = onClose,
                bgColor = if (isDarkHeader) Color(0xFFCCFF00) else Color(0xFF111111),
                size = 42.dp
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = if (isDarkHeader) Color(0xFF111111) else Color(0xFFCCFF00),
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.4.sp
                    ),
                    color = primaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = secondaryInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailingAction != null) {
                trailingAction.invoke()
            } else if (mascotMood != null) {
                BounzeMascotCanvas(
                    mood = mascotMood,
                    accentColor = if (isDarkHeader) Color(0xFFCCFF00) else Color(0xFFFFD84D),
                    secondaryColor = Color(0xFFFF4D9E),
                    forceLightRim = isDarkHeader,
                    modifier = Modifier.size(38.dp)
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(Color(0xFF111111))
        )
    }
}

// Visual seekbar mini-preview & live interactive simulator

@Composable
fun SeekbarStyleMiniPreview(
    styleId: String,
    activeColor: Color,
    trackColor: Color,
    inkColor: Color,
    progressOverride: Float = 0.62f,
    modifier: Modifier = Modifier
) {
    val key = styleId.lowercase(Locale.US)
    val clampedProgress = progressOverride.coerceIn(0.04f, 0.96f)
    Canvas(
        modifier = modifier
            .width(116.dp)
            .height(24.dp)
    ) {
        val w = size.width
        val h = size.height
        val cy = h / 2f
        val splitX = w * clampedProgress

        when {
            key.contains("wave") || key.contains("sound") || key.contains("bars") || key.contains("eq") || key.contains("spec") -> {
                val count = 16
                val gap = 2.dp.toPx()
                val bw = ((w - gap * (count - 1)) / count).coerceAtLeast(2f)
                for (i in 0 until count) {
                    val x = i * (bw + gap)
                    val amp = 0.28f + 0.68f * abs(sin(i * 0.72f + clampedProgress * 3.1f))
                    val bh = (h * amp).coerceAtLeast(4f)
                    drawRoundRect(
                        color = if (x + bw * 0.5f <= splitX) activeColor else trackColor,
                        topLeft = Offset(x, cy - bh / 2f),
                        size = Size(bw, bh),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                }
            }

            key.contains("squig") || key.contains("sine") || key.contains("ribbon") || key.contains("wavy") -> {
                val activePath = Path()
                val steps = 36
                for (i in 0..steps) {
                    val t = i.toFloat() / steps
                    val x = t * splitX
                    val y = cy + sin((t * 4.5 + clampedProgress * 2.0) * PI).toFloat() * (h * 0.28f)
                    if (i == 0) activePath.moveTo(x, y) else activePath.lineTo(x, y)
                }
                drawLine(trackColor, Offset(splitX, cy), Offset(w, cy), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                drawPath(activePath, activeColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawCircle(inkColor, 5.5.dp.toPx(), Offset(splitX, cy))
                drawCircle(activeColor, 3.5.dp.toPx(), Offset(splitX, cy))
            }

            key.contains("ecg") || key.contains("pulse") || key.contains("heart") || key.contains("beat") -> {
                val path = Path().apply {
                    moveTo(0f, cy)
                    lineTo(w * 0.16f, cy)
                    lineTo(w * 0.22f, h * 0.18f)
                    lineTo(w * 0.28f, h * 0.84f)
                    lineTo(w * 0.34f, cy)
                    lineTo(w * 0.50f, cy)
                    lineTo(w * 0.56f, h * 0.14f)
                    lineTo(splitX, cy)
                }
                drawLine(trackColor, Offset(splitX, cy), Offset(w, cy), strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)
                drawPath(path, activeColor, style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawCircle(activeColor, 4.dp.toPx(), Offset(splitX, cy))
            }

            key.contains("pixel") || key.contains("block") || key.contains("step") || key.contains("chunk") || key.contains("segment") -> {
                val blocks = 10
                val gap = 2.5.dp.toPx()
                val bw = ((w - gap * (blocks - 1)) / blocks).coerceAtLeast(3f)
                val bh = 10.dp.toPx()
                val litCount = (clampedProgress * blocks).roundToInt()
                for (i in 0 until blocks) {
                    val x = i * (bw + gap)
                    val lit = i < litCount
                    drawRoundRect(
                        color = if (lit) activeColor else trackColor,
                        topLeft = Offset(x, cy - bh / 2f),
                        size = Size(bw, bh),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                    if (lit) {
                        drawRoundRect(
                            color = inkColor,
                            topLeft = Offset(x, cy - bh / 2f),
                            size = Size(bw, bh),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                            style = Stroke(1.2.dp.toPx())
                        )
                    }
                }
            }

            key.contains("dot") || key.contains("bead") || key.contains("pearl") -> {
                val dots = 11
                val step = w / (dots - 1).coerceAtLeast(1)
                for (i in 0 until dots) {
                    val cx = i * step
                    val lit = cx <= splitX
                    drawCircle(
                        color = if (lit) activeColor else trackColor,
                        radius = if (lit) 3.6.dp.toPx() else 2.6.dp.toPx(),
                        center = Offset(cx.coerceIn(4.dp.toPx(), w - 4.dp.toPx()), cy)
                    )
                }
            }

            key.contains("tape") || key.contains("cassette") || key.contains("vinyl") -> {
                val trackH = 10.dp.toPx()
                drawRoundRect(trackColor, Offset(0f, cy - trackH / 2f), Size(w, trackH), CornerRadius(3.dp.toPx(), 3.dp.toPx()))
                drawRoundRect(activeColor, Offset(0f, cy - trackH / 2f), Size(splitX, trackH), CornerRadius(3.dp.toPx(), 3.dp.toPx()))
                drawRoundRect(inkColor, Offset(0f, cy - trackH / 2f), Size(w, trackH), CornerRadius(3.dp.toPx(), 3.dp.toPx()), style = Stroke(1.6.dp.toPx()))
                drawCircle(inkColor, 4.dp.toPx(), Offset(8.dp.toPx(), cy))
                drawCircle(inkColor, 4.dp.toPx(), Offset(w - 8.dp.toPx(), cy))
            }

            else -> {
                val trackH = 7.dp.toPx()
                drawRoundRect(trackColor, Offset(0f, cy - trackH / 2f), Size(w, trackH), CornerRadius(4.dp.toPx(), 4.dp.toPx()))
                drawRoundRect(activeColor, Offset(0f, cy - trackH / 2f), Size(splitX, trackH), CornerRadius(4.dp.toPx(), 4.dp.toPx()))
                drawRoundRect(inkColor, Offset(0f, cy - trackH / 2f), Size(w, trackH), CornerRadius(4.dp.toPx(), 4.dp.toPx()), style = Stroke(1.4.dp.toPx()))
                val thumb = 13.dp.toPx()
                drawRoundRect(inkColor, Offset(splitX - thumb / 2f, cy - thumb / 2f), Size(thumb, thumb), CornerRadius(3.dp.toPx(), 3.dp.toPx()))
                drawRoundRect(activeColor, Offset(splitX - thumb / 2f + 2.dp.toPx(), cy - thumb / 2f + 2.dp.toPx()), Size(thumb - 4.dp.toPx(), thumb - 4.dp.toPx()), CornerRadius(2.dp.toPx(), 2.dp.toPx()))
            }
        }
    }
}

@Composable
fun SeekbarStyleVisualSelectorList(
    selectedStyleId: String,
    onSelectStyle: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val pulseTransition = rememberInfiniteTransition(label = "seekbarPreviewAnim")
    val animatedSweep by pulseTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Reverse),
        label = "seekSweep"
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF14151E))
                .border(2.dp, Color(0xFFCCFF00), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "LIVE PREVIEW",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.sp
                    ),
                    color = Color(0xFFCCFF00)
                )
                Text(
                    text = SeekbarStyle.entries.firstOrNull { it.id == selectedStyleId }?.label ?: selectedStyleId,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            SeekbarStyleMiniPreview(
                styleId = selectedStyleId,
                activeColor = Color(0xFFCCFF00),
                trackColor = Color.White.copy(alpha = 0.22f),
                inkColor = Color.White,
                progressOverride = animatedSweep,
                modifier = Modifier.width(136.dp).height(26.dp)
            )
        }

        SeekbarStyle.entries.forEach { style ->
            val selected = selectedStyleId == style.id
            val rowBg = if (selected) Color(0xFFCCFF00) else tokens.palette.surface2
            val rowInk = if (selected) Color(0xFF111111) else tokens.palette.ink
            val barActive = if (selected) Color(0xFF111111) else tokens.palette.accent
            val barTrack = if (selected) Color(0xFF111111).copy(alpha = 0.22f) else tokens.palette.ink.copy(alpha = 0.20f)
            val shape = RoundedCornerShape(12.dp)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(rowBg)
                    .border(if (selected) 2.4.dp else 1.6.dp, tokens.palette.borderColor, shape)
                    .bouncyClick { onSelectStyle(style.id) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Active",
                            tint = rowInk,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = style.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp
                        ),
                        color = rowInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(10.dp))

                SeekbarStyleMiniPreview(
                    styleId = style.id,
                    activeColor = barActive,
                    trackColor = barTrack,
                    inkColor = rowInk,
                    progressOverride = if (selected) animatedSweep else 0.62f
                )
            }
        }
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
    val view = LocalView.current
    val safeTop = rememberSafeEdgeTopPadding()
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var activeCategory by remember(initialCategory) {
        mutableStateOf(initialCategory?.takeIf { it != "ALL" })
    }
    var searchQuery by remember { mutableStateOf("") }
    var confirmWipe by remember { mutableStateOf(false) }
    var appliedDspToast by remember { mutableStateOf<String?>(null) }

    val exactLangCount = remember { LyricsTranslator.targetLanguages.size }

    // Keep LyricsTranslator synced with saved target language whenever Settings opens
    LaunchedEffect(settings.lyricsTranslationTargetLang) {
        if (settings.lyricsTranslationTargetLang.isNotBlank()) {
            LyricsTranslator.setActiveTargetLanguage(settings.lyricsTranslationTargetLang)
        }
    }

    LaunchedEffect(appliedDspToast) {
        if (appliedDspToast != null) {
            delay(1_800L)
            appliedDspToast = null
        }
    }

    BackHandler(enabled = true) {
        if (activeCategory != null) activeCategory = null else onDismiss()
    }

    var cacheVersion by remember { mutableIntStateOf(0) }
    val storageMb = remember(cacheVersion) {
        fun dirSize(f: File): Long =
            if (!f.exists()) 0L else if (f.isFile) f.length() else (f.listFiles()?.sumOf { dirSize(it) } ?: 0L)
        val total = dirSize(context.filesDir) + dirSize(context.cacheDir)
        String.format(Locale.US, "%.2f MB", total / (1024f * 1024f))
    }

    val categories = remember(exactLangCount) {
        listOf(
            SettingsCategorySpec(
                "LOOK", "Look & Feel", "App icons, fonts, seekbars", "16 icons",
                Icons.Rounded.Palette, Color(0xFFD2F56F),
                "look feel skin app icon time dark mode font seekbar hide nav scroll bar motion marquee walkthrough"
            ),
            SettingsCategorySpec(
                "AUDIO", "Audio Engine", "AAudio, DVC, 192kHz, Gain", "18 opts",
                Icons.Rounded.SpeakerGroup, Color(0xFFFF785A),
                "audio output aaudio opensl sample rate bit depth resampler sox dvc headroom replaygain crossfade gapless silence loudness mono volume steps duck"
            ),
            SettingsCategorySpec(
                "EQ", "Equalizer", "Parametric, 10–31 band, Tone", "8 opts",
                Icons.Rounded.Equalizer, Color(0xFFB39CFF),
                "equalizer eq parametric graphic tone bass treble frequency ramp limiter auto assign"
            ),
            SettingsCategorySpec(
                "VISUALIZATION", "Visuals", "Spectrum layer, 120 FPS", "5 opts",
                Icons.Rounded.Waves, Color(0xFF7CD4FF),
                "visualization spectrum visualizer fps fade screen"
            ),
            SettingsCategorySpec(
                "BACKGROUND", "Backdrop", "Blur, saturation, grid paper", "5 opts",
                Icons.Rounded.Wallpaper, Color(0xFFFFA3EB),
                "background blur saturation dim grid paper"
            ),
            SettingsCategorySpec(
                "ALBUM_ART", "Album Art", "Hi-res covers, Wi-Fi, tint", "6 opts",
                Icons.Rounded.Album, Color(0xFFFFD84D),
                "album art cover hi-res wifi dynamic tint square corners animation"
            ),
            SettingsCategorySpec(
                "LIBRARY", "Scanner", "Folders, CUE, short filter", "6 opts",
                Icons.Rounded.FolderCopy, Color(0xFF8CFF9B),
                "library scanner folders rescan cue sheet short tracks filename auto scan"
            ),
            SettingsCategorySpec(
                "LISTS", "Lists & Queue", "Grid view, sort, tap actions", "9 opts",
                Icons.AutoMirrored.Rounded.FormatListBulleted, Color(0xFFFFC98B),
                "lists headers grid compact sort reverse counter codec badge click action swipe queue"
            ),
            SettingsCategorySpec(
                "HEADSET", "Headset & BT", "Auto-resume, double-press", "6 opts",
                Icons.Rounded.BluetoothAudio, Color(0xFF7AE7DF),
                "headset bluetooth wired disconnect resume double press beep media button"
            ),
            SettingsCategorySpec(
                "LOCK_SCREEN", "Lock Screen", "Lock art, blur, shade", "5 opts",
                Icons.Rounded.Lock, Color(0xFFC9B5FF),
                "lock screen notification pinned wake colored accent blur"
            ),
            SettingsCategorySpec(
                "LYRICS", "Lyrics", "Synced lyrics & translation", "$exactLangCount+",
                Icons.Rounded.Lyrics, Color(0xFFFF85B3),
                "lyrics lrclib kugou netease apple musixmatch spotify provider auto fetch font size translation pronunciation language screen global"
            ),
            SettingsCategorySpec(
                "GESTURES", "Gestures", "Cover swipe, tap, shake", "4 opts",
                Icons.Rounded.TouchApp, Color(0xFFDAFF52),
                "gestures swipe double tap volume key long press shake shuffle"
            ),
            SettingsCategorySpec(
                "SLEEP", "Sleep & Focus", "Track-end wait, pomodoro", "3 opts",
                Icons.Rounded.Bedtime, Color(0xFFA7C7FF),
                "sleep timer fade wait track end pomodoro focus"
            ),
            SettingsCategorySpec(
                "BACKUP", "Backup", "JSON/ZIP, cache, reset", "6 opts",
                Icons.Rounded.Backup, Color(0xFFFFB3EB),
                "backup export import json zip storage cache reset wipe profile"
            )
        )
    }

    val directSettingsSearchIndex = remember(exactLangCount) {
        buildDirectSettingsSearchIndex(exactLangCount)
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

    val directSettingHits = remember(searchQuery, directSettingsSearchIndex) {
        val q = searchQuery.trim().lowercase(Locale.US)
        if (q.length < 2) emptyList()
        else {
            directSettingsSearchIndex.filter { entry ->
                entry.title.lowercase(Locale.US).contains(q) ||
                    entry.subtitle.lowercase(Locale.US).contains(q) ||
                    entry.tags.contains(q)
            }.take(8)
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
                    .widthIn(max = 1140.dp)
                    .fillMaxSize()
            ) {
                val activeSpec = categories.firstOrNull { it.id == activeCategory }
                val topHeaderBg = activeSpec?.badgeBg ?: tokens.palette.surface
                val headerIsLight = topHeaderBg.luminance() > 0.4f
                val headerInk = if (activeSpec != null) Color(0xFF111111) else tokens.palette.ink
                val headerSubInk = if (activeSpec != null) Color(0xFF282433) else tokens.palette.inkMuted

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(topHeaderBg)
                ) {
                    Spacer(modifier = Modifier.fillMaxWidth().height(safeTop))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizPad - 2.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .coachAnchor("coach_settings_header")
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            NeoBrutalCircleButton(
                                onClick = {
                                    if (activeCategory != null) activeCategory = null else onDismiss()
                                },
                                bgColor = if (activeSpec != null) Color(0xFF111111) else Color(0xFFFF785A),
                                size = 44.dp,
                                modifier = Modifier.testTag("settings_back_btn")
                            ) {
                                Icon(
                                    imageVector = if (activeCategory != null) Icons.AutoMirrored.Rounded.ArrowBack else Icons.Rounded.Close,
                                    contentDescription = if (activeCategory != null) "Back to categories" else "Close Settings",
                                    tint = if (activeSpec != null) Color(0xFFCCFF00) else Color(0xFF111111),
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            InteractiveBounzyBuddy(
                                defaultMood = BounzyMood.WINK_GUIDE,
                                size = 42.dp
                            )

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
                                    color = headerInk,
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
                                        color = headerSubInk,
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
                                        contentDescription = if (isDarkTheme) "Light Mode" else "Dark Mode",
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
                            .height(2.6.dp)
                            .background(if (headerIsLight) Color(0xFF111111) else tokens.palette.borderColor)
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
                                            contentDescription = "Search",
                                            tint = tokens.palette.ink,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Box(modifier = Modifier.weight(1f)) {
                                            if (searchQuery.isEmpty()) {
                                                Text(
                                                    text = "Search settings, audio, icons, langs...",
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

                            if (directSettingHits.isNotEmpty()) {
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "MATCHES (${directSettingHits.size})",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = tokens.palette.inkMuted
                                        )
                                        directSettingHits.forEach { hit ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(tokens.palette.surface)
                                                    .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                                                    .bouncyClick { activeCategory = hit.categoryId }
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = hit.title,
                                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black),
                                                        color = tokens.palette.ink,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = hit.subtitle,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = tokens.palette.inkMuted,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                OrngPillBadge(
                                                    text = hit.categoryTitle.uppercase(Locale.US),
                                                    bgColor = hit.badgeBg,
                                                    contentColor = Color(0xFF111111),
                                                    useMono = true
                                                )
                                            }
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
                                SettingsLiveQuickSwitchDeck(
                                    settings = settings,
                                    onUpdateSettings = onUpdateSettings,
                                    onFeedback = { msg -> appliedDspToast = msg }
                                )
                            }

                            item {
                                SettingsGroupCard("Quick DSP Profiles", Color(0xFFCCFF00)) {
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        audiophileDspProfiles.forEach { profile ->
                                            NeoBrutalOptionPill(
                                                label = profile.label,
                                                selected = true,
                                                selectedColor = profile.badgeBg,
                                                onClick = {
                                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                    onUpdateSettings(profile.apply)
                                                    appliedDspToast = "${profile.label}: ${profile.summary}"
                                                }
                                            )
                                        }
                                    }
                                    if (appliedDspToast != null) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color(0xFF111111))
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = appliedDspToast.orEmpty(),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 9.sp
                                                ),
                                                color = Color(0xFFCCFF00)
                                            )
                                        }
                                    }
                                }
                            }

                            item {
                                NeoBrutalTickerBar(
                                    items = listOf(
                                        "OUT: ${settings.audioOutputPlugin}",
                                        if (settings.sampleRateHz == 0) "AUTO KHZ" else "${settings.sampleRateHz / 1000} KHZ",
                                        "${settings.bitDepth}-BIT DSP",
                                        if (settings.directVolumeControl) "DVC ON" else "STD VOL",
                                        "LANG: ${settings.lyricsTranslationTargetLang.uppercase(Locale.US)}",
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
                                    exactLangCount = exactLangCount,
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
                                    onClearCache = {
                                        onClearCache()
                                        LyricsTranslator.clearCaches()
                                        cacheVersion++
                                    },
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
            BounzeCoachMarkOverlay(
                screenId = "settings",
                steps = BounzeCoachMarkStore.settingsSteps
            )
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
                .border(2.4.dp, tokens.palette.borderColor, shape)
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
private fun SettingsLiveQuickSwitchDeck(
    settings: OrngSettingsState,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit,
    onFeedback: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val view = LocalView.current

    data class LiveQuickSwitch(
        val id: String,
        val label: String,
        val sub: String,
        val active: Boolean,
        val activeColor: Color,
        val icon: ImageVector,
        val onTap: () -> Unit
    )

    val switches = listOf(
        LiveQuickSwitch(
            id = "eq",
            label = "MASTER EQ",
            sub = if (settings.eqEnabled) "ON" else "OFF",
            active = settings.eqEnabled,
            activeColor = Color(0xFFCCFF00),
            icon = Icons.Rounded.Tune,
            onTap = {
                val next = !settings.eqEnabled
                onUpdateSettings { it.copy(eqEnabled = next) }
                onFeedback(if (next) "MASTER 10-BAND EQ ENABLED" else "MASTER EQ BYPASSED")
            }
        ),
        LiveQuickSwitch(
            id = "karaoke",
            label = "KARAOKE",
            sub = if (settings.karaokeStrength > 0.1f) "${(settings.karaokeStrength * 100).toInt()}%" else "OFF",
            active = settings.karaokeStrength > 0.1f,
            activeColor = Color(0xFFFF9DE2),
            icon = Icons.Rounded.MicOff,
            onTap = {
                val next = if (settings.karaokeStrength > 0.1f) 0f else 1.0f
                onUpdateSettings { it.copy(karaokeStrength = next) }
                onFeedback(if (next > 0.1f) "STUDIO KARAOKE VOCAL REMOVER ON (100%)" else "KARAOKE OFF · FULL VOCALS")
            }
        ),
        LiveQuickSwitch(
            id = "app_vis",
            label = "APP VIS",
            sub = if (settings.appWideVisualizerBg) "ON" else "OFF",
            active = settings.appWideVisualizerBg,
            activeColor = Color(0xFF7CD4FF),
            icon = Icons.Rounded.BlurOn,
            onTap = {
                val next = !settings.appWideVisualizerBg
                onUpdateSettings { it.copy(appWideVisualizerBg = next) }
                onFeedback(if (next) "APP-WIDE NEO-BRUTAL VISUALIZER ON" else "APP-WIDE VISUALIZER OFF")
            }
        ),
        LiveQuickSwitch(
            id = "dvc",
            label = "HI-FI DVC",
            sub = if (settings.directVolumeControl) "DIRECT" else "STD",
            active = settings.directVolumeControl,
            activeColor = Color(0xFFFFD84D),
            icon = Icons.Rounded.SurroundSound,
            onTap = {
                val next = !settings.directVolumeControl
                onUpdateSettings { it.copy(directVolumeControl = next) }
                onFeedback(if (next) "DIRECT VOLUME CONTROL ACTIVE" else "STANDARD VOLUME ROUTING")
            }
        ),
        LiveQuickSwitch(
            id = "output",
            label = "OUTPUT",
            sub = "ROUTER",
            active = true,
            activeColor = Color(0xFFC7B8FF),
            icon = Icons.Rounded.Headphones,
            onTap = {
                com.example.orng.system.BounzeAudioOutputHelper.openSystemOutputSwitcher(context)
                onFeedback("OPENED SYSTEM AUDIO OUTPUT SWITCHER")
            }
        ),
        LiveQuickSwitch(
            id = "guides",
            label = "GUIDES",
            sub = "REPLAY",
            active = false,
            activeColor = Color(0xFF8CFF9B),
            icon = Icons.Rounded.AssistantDirection,
            onTap = {
                BounzeCoachMarkStore.resetAll(context)
                onFeedback("ALL SCREEN ARROW GUIDES RESET | READY TO REPLAY!")
            }
        )
    )

    SettingsGroupCard("Live Studio Switches", Color(0xFF7CD4FF)) {
        switches.chunked(3).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { sw ->
                    val shape = RoundedCornerShape(12.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = if (sw.active) 3.dp else 0.dp, bottom = if (sw.active) 3.dp else 0.dp)
                    ) {
                        if (sw.active) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .offset(x = 3.dp, y = 3.dp)
                                    .clip(shape)
                                    .background(tokens.palette.ink)
                            )
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp)
                                .clip(shape)
                                .background(if (sw.active) sw.activeColor else tokens.palette.surface2)
                                .border(if (sw.active) 2.2.dp else 1.8.dp, tokens.palette.borderColor, shape)
                                .bouncyClick {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    sw.onTap()
                                }
                                .padding(horizontal = 6.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Icon(
                                imageVector = sw.icon,
                                contentDescription = sw.label,
                                tint = if (sw.active) Color(0xFF111111) else tokens.palette.ink,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = sw.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 8.5.sp
                                ),
                                color = if (sw.active) Color(0xFF111111) else tokens.palette.ink,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = sw.sub,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 8.sp
                                ),
                                color = if (sw.active) Color(0xFF232533) else tokens.palette.inkMuted,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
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
    // exact UNIFORM FIXED HEIGHT (142.dp) so Equalizer & ALL 14 Bento tiles are 100% pixel-identical squares/cards
    Box(
        modifier = modifier
            .height(142.dp + shadowDp)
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
                .fillMaxSize()
                .clip(shape)
                .background(tokens.palette.surface, shape)
                .border(borderDp, tokens.palette.borderColor, shape)
                .padding(13.dp),
            verticalArrangement = Arrangement.SpaceBetween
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
                        .border(2.dp, Color(0xFF111111), CircleShape),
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
                        .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(999.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = spec.countLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 9.5.sp
                        ),
                        color = Color(0xFF111111),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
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
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.42f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(spec.badgeBg)
                    .border(1.dp, Color(0xFF111111), RoundedCornerShape(999.dp))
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
                        letterSpacing = 0.5.sp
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
    val view = LocalView.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onCheckedChange(!checked)
            }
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
        NeoBrutalSwitch(
            checked = checked,
            onCheckedChange = {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onCheckedChange(it)
            }
        )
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
    val view = LocalView.current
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
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onSelect(id)
                    }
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
                color = tokens.palette.ink,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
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
    val view = LocalView.current
    var selectedIconId by remember { mutableStateOf(BounzeAppIconManager.getSelectedIconId(context)) }
    var iconFilterMode by remember { mutableStateOf("ALL") }
    var iconStatusText by remember { mutableStateOf("") }
    var autoTimeEnabled by remember { mutableStateOf(BounzeAppIconManager.isAutoTimeThemeEnabled(context)) }
    val currentHour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val timeRecommendation = remember(currentHour) {
        when (currentHour) {
            in 6..16 -> Triple("DAYLIGHT", "acid_lime_brutal", "Acid Lime")
            in 17..19 -> Triple("EVENING", "brodish_cream_poster", "Brodish Cream")
            else -> Triple("NIGHT", "poweramp_dark_pro", "Obsidian Hi-Fi")
        }
    }
    val visibleIcons = remember(iconFilterMode) {
        when (iconFilterMode) {
            "MASCOT" -> bounzeAppIconPresets.filter { it.useMascot }
            "GLYPH" -> bounzeAppIconPresets.filterNot { it.useMascot }
            else -> bounzeAppIconPresets
        }
    }

    SettingsGroupCard("App Icons & Schedule", Color(0xFF7CD4FF)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "HOME ICONS (${bounzeAppIconPresets.size})",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                color = tokens.palette.inkMuted
            )
            if (selectedIconId != "acid_wink") {
                NeoBrutalOptionPill(
                    label = "RESET",
                    selected = false,
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        val ok = BounzeAppIconManager.applyAppIcon(context, "acid_wink")
                        selectedIconId = BounzeAppIconManager.getSelectedIconId(context)
                        iconStatusText = if (ok) {
                            "Restored Acid Mascot | launcher updates in 1–3s"
                        } else {
                            "Could not switch icon alias"
                        }
                    }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("ALL" to "ALL (16)", "MASCOT" to "MASCOT (8)", "GLYPH" to "GLYPH (8)").forEach { (id, lbl) ->
                NeoBrutalOptionPill(
                    label = lbl,
                    selected = iconFilterMode == id,
                    selectedColor = Color(0xFFCCFF00),
                    onClick = { iconFilterMode = id },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            visibleIcons.forEach { preset ->
                val isSelected = selectedIconId == preset.id
                val realAliasBmp = remember(preset.aliasSuffix) {
                    AppIconSyncBridge.loadRealAliasIconBitmap(
                        context = context,
                        aliasClassName = "com.example.${preset.aliasSuffix}",
                        sizePx = 224
                    )
                }

                Column(
                    modifier = Modifier
                        .width(88.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) Color(0xFFCCFF00) else tokens.palette.surface2)
                        .border(if (isSelected) 2.4.dp else 1.6.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                        .bouncyClick {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            val applied = BounzeAppIconManager.applyAppIcon(context, preset.id)
                            selectedIconId = BounzeAppIconManager.getSelectedIconId(context)
                            iconStatusText = if (applied) {
                                "Applied ${preset.label}! Check your Home Screen."
                            } else {
                                "Alias ${preset.aliasSuffix} unavailable in APK."
                            }
                        }
                        .padding(7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(preset.bg)
                            .border(2.2.dp, preset.border, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (realAliasBmp != null) {
                            Image(
                                bitmap = realAliasBmp,
                                contentDescription = preset.label,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (preset.useMascot) {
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
                    .padding(horizontal = 10.dp, vertical = 7.dp)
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
                        text = "Time-of-Day Theme (${timeRecommendation.first})",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.palette.ink
                    )
                    Text(
                        text = "Matches ${timeRecommendation.third} automatically",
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

    SettingsGroupCard("Home Screen Quick Shortcuts", Color(0xFF7CD4FF)) {
        Text(
            text = "Pin 1-tap Neo-Brutal quick buttons straight to your home screen, or long-press the BOUNZE! app icon.",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.palette.inkMuted
        )
        val quickShortcuts = listOf(
            Triple("pin_play", "Play / Resume", com.example.orng.shortcuts.BounzeAppShortcutsManager.ACTION_PLAY_RESUME to com.example.R.drawable.ic_shortcut_play),
            Triple("pin_search", "Quick Search", com.example.orng.shortcuts.BounzeAppShortcutsManager.ACTION_SEARCH to com.example.R.drawable.ic_shortcut_search),
            Triple("pin_karaoke", "Karaoke Stage", com.example.orng.shortcuts.BounzeAppShortcutsManager.ACTION_KARAOKE to com.example.R.drawable.ic_shortcut_karaoke),
            Triple("pin_shuffle", "Shuffle All", com.example.orng.shortcuts.BounzeAppShortcutsManager.ACTION_SHUFFLE to com.example.R.drawable.ic_shortcut_shuffle),
            Triple("pin_radio", "Live Radio", com.example.orng.shortcuts.BounzeAppShortcutsManager.ACTION_RADIO to com.example.R.drawable.ic_shortcut_radio)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            quickShortcuts.take(3).forEach { (id, label, pair) ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(tokens.palette.surface2)
                        .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                        .bouncyClick {
                            com.example.orng.shortcuts.BounzeAppShortcutsManager.requestPinQuickButton(
                                context = context,
                                shortcutId = id,
                                shortLabel = label,
                                action = pair.first,
                                iconResId = pair.second
                            )
                        }
                        .padding(vertical = 9.dp, horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "+ $label",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                        color = tokens.palette.ink,
                        maxLines = 1
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            quickShortcuts.drop(3).forEach { (id, label, pair) ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(tokens.palette.surface2)
                        .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                        .bouncyClick {
                            com.example.orng.shortcuts.BounzeAppShortcutsManager.requestPinQuickButton(
                                context = context,
                                shortcutId = id,
                                shortLabel = label,
                                action = pair.first,
                                iconResId = pair.second
                            )
                        }
                        .padding(vertical = 9.dp, horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "+ $label",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                        color = tokens.palette.ink,
                        maxLines = 1
                    )
                }
            }
        }
    }

    SettingsGroupCard("Navigation & Chrome", Color(0xFFD2F56F)) {
        NeoSettingToggle(
            title = "Auto-Hide Nav Bar",
            subtitle = "Hide bottom dock while scrolling down",
            checked = settings.hideNavOnScroll
        ) { on -> onUpdateSettings { it.copy(hideNavOnScroll = on) } }
        NeoSettingToggle(
            title = "Immersive Stage",
            subtitle = "Maximize canvas space during playback",
            checked = settings.immersiveFullscreen
        ) { on -> onUpdateSettings { it.copy(immersiveFullscreen = on) } }
        NeoSettingToggle(
            title = "Tactile UI Clicks",
            subtitle = "Crisp mechanical feedback on taps",
            checked = settings.tactileUiSounds
        ) { on -> onUpdateSettings { it.copy(tactileUiSounds = on) } }
        NeoSettingToggle(
            title = "Marquee Track Titles",
            subtitle = "Scroll long titles across the player bar",
            checked = settings.marqueeTitle
        ) { on -> onUpdateSettings { it.copy(marqueeTitle = on) } }
        NeoSettingToggle(
            title = "Reduced Motion",
            subtitle = "Soften bounce physics & transitions",
            checked = settings.reducedMotion
        ) { on -> onUpdateSettings { it.copy(reducedMotion = on) } }
    }

    SettingsGroupCard("Paper & Typography", Color(0xFFB39CFF)) {
        NeoSettingChoiceBlock(
            title = "Paper & Grid Backdrop",
            subtitle = "Choose surface texture across screens",
            options = listOf(
                "GRAPH_GRID" to "Graph Grid",
                "SQUARES_CHECKER" to "Checker",
                "DOT_MATRIX" to "Dot Matrix",
                "NOTEBOOK_RULED" to "Notebook",
                "VINTAGE_NEWSPRINT" to "Newsprint",
                "TECH_WIREFRAME" to "Wireframe",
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
            subtitle = "Pairs font with active theme",
            checked = settings.autoThemeFont
        ) { on ->
            onUpdateSettings {
                it.copy(
                    autoThemeFont = on,
                    fontPairingId = if (on) {
                        FontPairing.AUTO_THEME.id
                    } else if (it.fontPairingId == FontPairing.AUTO_THEME.id) {
                        com.example.ui.theme.OrngFonts.resolveAutoPairingForTheme(it.activeThemeId).id
                    } else {
                        it.fontPairingId
                    }
                )
            }
        }
        NeoSettingChoiceBlock(
            title = "Font Pairing",
            options = FontPairing.neoBrutalCurated.map { it.id to it.label.substringBefore(" +") },
            selectedId = settings.fontPairingId,
            onSelect = { id ->
                onUpdateSettings {
                    it.copy(fontPairingId = id, autoThemeFont = id == FontPairing.AUTO_THEME.id)
                }
            }
        )
        NeoSettingSliderBlock(
            title = "Typography Scale",
            valueLabel = "${(settings.fontScale * 100).toInt()}%",
            value = settings.fontScale.coerceIn(0.85f, 1.30f),
            range = 0.85f..1.30f,
            onValueChange = { v -> onUpdateSettings { it.copy(fontScale = v) } }
        )
    }

    SettingsGroupCard("Seekbar Style", Color(0xFFFFD84D)) {
        SeekbarStyleVisualSelectorList(
            selectedStyleId = settings.seekbarStyleId,
            onSelectStyle = { id -> onUpdateSettings { it.copy(seekbarStyleId = id) } }
        )
        NeoSettingToggle(
            title = "Graphic Nav Wipes",
            subtitle = "Crisp stamp wipe on tab switches",
            checked = settings.cartoonTransitionsEnabled
        ) { on -> onUpdateSettings { it.copy(cartoonTransitionsEnabled = on) } }
        NeoSettingToggle(
            title = "Auto-Play Visual Stage",
            subtitle = "Animate geometric poster visualizers",
            checked = settings.cartoonTheaterAutoPlay
        ) { on -> onUpdateSettings { it.copy(cartoonTheaterAutoPlay = on) } }
        val guideCtx = LocalContext.current
        NeoBrutalOptionPill(
            label = "REPLAY SCREEN ARROW GUIDES",
            selected = true,
            selectedColor = Color(0xFF7CD4FF),
            onClick = { BounzeCoachMarkStore.resetAll(guideCtx) },
            modifier = Modifier.fillMaxWidth().testTag("replay_coach_guides_btn")
        )
        NeoBrutalOptionPill(
            label = "REPLAY WALKTHROUGH",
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
    val context = LocalContext.current
    val tokens = LocalOrngTokens.current
    val hwInfo = remember {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
        val nativeRate = am?.getProperty(android.media.AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE) ?: "48000"
        val framesBuf = am?.getProperty(android.media.AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER) ?: "256"
        val outRoute = runCatching {
            val devs = am?.getDevices(android.media.AudioManager.GET_DEVICES_OUTPUTS).orEmpty()
            when {
                devs.any { it.type == android.media.AudioDeviceInfo.TYPE_USB_HEADSET || it.type == android.media.AudioDeviceInfo.TYPE_USB_DEVICE } -> "USB HI-RES DAC"
                devs.any { it.type == android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || it.type == android.media.AudioDeviceInfo.TYPE_BLE_HEADSET } -> "BLUETOOTH A2DP"
                devs.any { it.type == android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES || it.type == android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET } -> "WIRED HEADSET"
                else -> "DEVICE SPEAKER"
            }
        }.getOrDefault("SPEAKER")
        Triple("${(nativeRate.toIntOrNull() ?: 48000) / 1000f} kHz", "$framesBuf fr", outRoute)
    }
    val estLatencyMs = when (settings.audioOutputPlugin) {
        "AAUDIO" -> "~14 ms"
        "HI_RES_DIRECT" -> "~18 ms"
        "OPENSL_ES" -> "~34 ms"
        else -> "~52 ms"
    }
    val estDynamicRangeDb = when (settings.bitDepth) {
        32 -> "192+ dB"
        24 -> "144 dB"
        else -> "96 dB"
    }
    val nyquistLabel = if (settings.sampleRateHz == 0) hwInfo.first else "${(settings.sampleRateHz / 2000f)} kHz"

    SettingsGroupCard("Live Hardware & DSP Telemetry", Color(0xFFCCFF00)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            InfoMiniMetricCell("LATENCY", estLatencyMs, Modifier.weight(1f))
            InfoMiniMetricCell("DYN RANGE", estDynamicRangeDb, Modifier.weight(1f))
            InfoMiniMetricCell("HW CLOCK", hwInfo.first, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            InfoMiniMetricCell("ACTIVE ROUTE", hwInfo.third, Modifier.weight(1.4f))
            InfoMiniMetricCell("BUFFER", hwInfo.second, Modifier.weight(1f))
            InfoMiniMetricCell("NYQUIST", nyquistLabel, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BrutalMechanicalButton(
                onClick = { com.example.orng.system.BounzeAudioOutputHelper.openSystemOutputSwitcher(context) },
                containerColor = Color(0xFFCCFF00),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "SWITCH OUTPUT",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                    color = Color(0xFF111111),
                    maxLines = 1,
                    softWrap = false
                )
            }
            BrutalMechanicalButton(
                onClick = {
                    runCatching {
                        context.startActivity(
                            android.content.Intent(android.provider.Settings.ACTION_SOUND_SETTINGS)
                                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                },
                containerColor = Color(0xFF7CD4FF),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "SYSTEM SOUND",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                    color = Color(0xFF111111),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }

    SettingsGroupCard("Output & Resampler", Color(0xFFFF785A)) {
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

    SettingsGroupCard("DVC & ReplayGain", Color(0xFFD2F56F)) {
        NeoSettingToggle(
            title = "Direct Volume Control",
            subtitle = "Bypass system compressor for cleaner bass",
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
            options = listOf("OFF" to "Off", "TRACK" to "Track", "ALBUM" to "Album", "PEAK" to "Track + Peak"),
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
            title = "Volume Precision Steps",
            options = listOf("15" to "15", "30" to "30", "50" to "50", "76" to "76", "100" to "100"),
            selectedId = settings.volumeSteps.toString(),
            onSelect = { id -> onUpdateSettings { it.copy(volumeSteps = id.toIntOrNull() ?: 50) } }
        )
    }

    SettingsGroupCard("Crossfade & Dynamics", Color(0xFF7CD4FF)) {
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
            title = "Crossfade on Manual Skip",
            subtitle = "Smooth overlap when tapping Next/Prev",
            checked = settings.crossfadeOnManualChange
        ) { on -> onUpdateSettings { it.copy(crossfadeOnManualChange = on) } }
        NeoSettingSliderBlock(
            title = "Play / Pause Fade",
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
            subtitle = "Keep perceived volume consistent",
            checked = settings.loudnessNormalize
        ) { on -> onUpdateSettings { it.copy(loudnessNormalize = on) } }
        NeoSettingToggle(
            title = "Duck on Notifications",
            subtitle = "Lower music briefly during alerts",
            checked = settings.duckOnNotifications
        ) { on -> onUpdateSettings { it.copy(duckOnNotifications = on) } }
        NeoSettingToggle(
            title = "Mono Downmix",
            subtitle = "Sum L+R channels for single-ear use",
            checked = settings.monoDownmix
        ) { on -> onUpdateSettings { it.copy(monoDownmix = on) } }
    }
}

@Composable
private fun EqualizerSettingsPage(
    settings: OrngSettingsState,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit
) {
    SettingsGroupCard("EQ Mode & Limiter", Color(0xFFB39CFF)) {
        NeoSettingToggle(
            title = "Master Equalizer",
            subtitle = "64-bit internal float band processing",
            checked = settings.eqEnabled
        ) { on -> onUpdateSettings { it.copy(eqEnabled = on) } }
        NeoSettingChoiceBlock(
            title = "EQ Band Architecture",
            options = listOf(
                "GRAPHIC_10" to "10-Band",
                "PARAMETRIC" to "Parametric Q",
                "GRAPHIC_15" to "15-Band",
                "GRAPHIC_31" to "31-Band"
            ),
            selectedId = settings.eqMode,
            onSelect = { id -> onUpdateSettings { it.copy(eqMode = id) } }
        )
        NeoSettingToggle(
            title = "Peak Limiter (Anti-Clip)",
            subtitle = "Prevent distortion on bass boosts",
            checked = settings.limiterEnabled
        ) { on -> onUpdateSettings { it.copy(limiterEnabled = on) } }
        NeoSettingToggle(
            title = "Smooth EQ Ramp",
            subtitle = "Glide smoothly between EQ presets",
            checked = settings.eqSmoothRamp
        ) { on -> onUpdateSettings { it.copy(eqSmoothRamp = on) } }
        NeoSettingToggle(
            title = "Auto-Assign Per Output",
            subtitle = "Save separate EQ for Speaker, Wired & BT",
            checked = settings.eqAutoAssignPerOutput
        ) { on -> onUpdateSettings { it.copy(eqAutoAssignPerOutput = on) } }
    }

    SettingsGroupCard("Tone Shelf Hz", Color(0xFFFFD84D)) {
        NeoSettingToggle(
            title = "Bass & Treble Dials",
            subtitle = "Hardware-style shelving filters",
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
        NeoSettingSliderBlock(
            title = "Live Bass Boost",
            valueLabel = "${(settings.bassBoostLevel * 100).roundToInt()}%",
            value = settings.bassBoostLevel.coerceIn(0f, 1f),
            range = 0f..1f,
            onValueChange = { v -> onUpdateSettings { it.copy(bassBoostLevel = v, toneEnabled = true) } }
        )
        NeoSettingSliderBlock(
            title = "Live Treble Sparkle",
            valueLabel = "${(settings.trebleBoostLevel * 100).roundToInt()}%",
            value = settings.trebleBoostLevel.coerceIn(0f, 1f),
            range = 0f..1f,
            onValueChange = { v -> onUpdateSettings { it.copy(trebleBoostLevel = v, toneEnabled = true) } }
        )
    }

    SettingsGroupCard("Live Karaoke, Spatial 8D & Reverb", Color(0xFFFF9DE2)) {
        NeoSettingSliderBlock(
            title = "Studio Karaoke Vocal Remover",
            valueLabel = "${(settings.karaokeStrength * 100).roundToInt()}%",
            value = settings.karaokeStrength.coerceIn(0f, 1f),
            range = 0f..1f,
            onValueChange = { v -> onUpdateSettings { it.copy(karaokeStrength = v) } }
        )
        NeoSettingSliderBlock(
            title = "Stereo Width Expander",
            valueLabel = "${(settings.stereoWidth * 100).roundToInt()}%",
            value = settings.stereoWidth.coerceIn(0f, 1.4f),
            range = 0f..1.4f,
            onValueChange = { v -> onUpdateSettings { it.copy(stereoWidth = v) } }
        )
        NeoSettingSliderBlock(
            title = "8D Auto-Panner Speed",
            valueLabel = String.format(Locale.US, "%.1f Hz", settings.autoPan8dSpeed),
            value = settings.autoPan8dSpeed.coerceIn(0f, 2.5f),
            range = 0f..2.5f,
            onValueChange = { v -> onUpdateSettings { it.copy(autoPan8dSpeed = v) } }
        )
        NeoSettingChoiceBlock(
            title = "Live Reverb Hall",
            options = listOf(
                "Off" to "Off",
                "Small Room" to "Room",
                "Concert Hall" to "Concert",
                "Cathedral" to "Cathedral",
                "Dreamy Cloud" to "Cloud"
            ),
            selectedId = settings.reverbPreset,
            onSelect = { rev ->
                onUpdateSettings {
                    it.copy(
                        reverbPreset = rev,
                        reverbWet = if (rev == "Off") 0f else it.reverbWet.coerceAtLeast(0.35f)
                    )
                }
            }
        )
        NeoSettingSliderBlock(
            title = "Playback Tempo",
            valueLabel = String.format(Locale.US, "%.2fx", settings.playbackSpeed),
            value = settings.playbackSpeed.coerceIn(0.5f, 2.0f),
            range = 0.5f..2.0f,
            onValueChange = { sp -> onUpdateSettings { it.copy(playbackSpeed = sp) } }
        )
        NeoSettingToggle(
            title = "Preserve Vocal Pitch",
            subtitle = "Keep original key when changing speed",
            checked = settings.pitchPreserve
        ) { pp -> onUpdateSettings { it.copy(pitchPreserve = pp) } }
    }
}

@Composable
private fun VisualizationSettingsPage(
    settings: OrngSettingsState,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit
) {
    SettingsGroupCard("Spectrum & Reactivity", Color(0xFF7CD4FF)) {
        NeoSettingToggle(
            title = "Apply Visualizer Across Entire App",
            subtitle = "Poweramp-style live visualizer behind all screens",
            checked = settings.appWideVisualizerBg
        ) { on -> onUpdateSettings { it.copy(appWideVisualizerBg = on) } }
        if (settings.appWideVisualizerBg) {
            NeoSettingSliderBlock(
                title = "App-Wide Visualizer Opacity",
                valueLabel = "${(settings.appWideVisualizerOpacity * 100).roundToInt()}%",
                value = settings.appWideVisualizerOpacity.coerceIn(0.10f, 0.85f),
                range = 0.10f..0.85f,
                onValueChange = { v -> onUpdateSettings { it.copy(appWideVisualizerOpacity = v) } }
            )
        }
        NeoSettingChoiceBlock(
            title = "Visualizer Layer",
            options = listOf("OFF" to "Off", "DIM" to "Dim Backdrop", "FULL_BLEED" to "Full Bleed"),
            selectedId = settings.visualizerMode,
            onSelect = { id ->
                onUpdateSettings { it.copy(visualizerMode = id, visualizerOnPlayer = id != "OFF") }
            }
        )
        NeoSettingChoiceBlock(
            title = "Frame Rate Target",
            options = listOf("30" to "30 FPS", "60" to "60 FPS", "120" to "120 FPS"),
            selectedId = settings.visFpsCap.toString(),
            onSelect = { id -> onUpdateSettings { it.copy(visFpsCap = id.toIntOrNull() ?: 60) } }
        )
        NeoSettingChoiceBlock(
            title = "Fade Controls After",
            options = listOf("0" to "Never", "2" to "2 sec", "5" to "5 sec", "10" to "10 sec"),
            selectedId = settings.visFadeControlsSec.toString(),
            onSelect = { id -> onUpdateSettings { it.copy(visFadeControlsSec = id.toIntOrNull() ?: 5) } }
        )
        NeoSettingToggle(
            title = "Keep Screen Awake",
            subtitle = "Prevent sleep during visualizers",
            checked = settings.visKeepScreenOn
        ) { on -> onUpdateSettings { it.copy(visKeepScreenOn = on) } }
    }
}

@Composable
private fun BackgroundSettingsPage(
    settings: OrngSettingsState,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit
) {
    SettingsGroupCard("Backdrop & Grid", Color(0xFFFFA3EB)) {
        NeoSettingSliderBlock(
            title = "Artwork Blur",
            valueLabel = "${(settings.backgroundBlurIntensity * 100).toInt()}%",
            value = settings.backgroundBlurIntensity.coerceIn(0f, 1f),
            range = 0f..1f,
            onValueChange = { v -> onUpdateSettings { it.copy(backgroundBlurIntensity = v) } }
        )
        NeoSettingSliderBlock(
            title = "Saturation Boost",
            valueLabel = "${(settings.bgSaturationBoost * 100).toInt()}%",
            value = settings.bgSaturationBoost.coerceIn(0.5f, 1.8f),
            range = 0.5f..1.8f,
            onValueChange = { v -> onUpdateSettings { it.copy(bgSaturationBoost = v) } }
        )
        NeoSettingSliderBlock(
            title = "Backdrop Dim",
            valueLabel = "${(settings.bgDimOpacity * 100).toInt()}%",
            value = settings.bgDimOpacity.coerceIn(0f, 0.85f),
            range = 0f..0.85f,
            onValueChange = { v -> onUpdateSettings { it.copy(bgDimOpacity = v) } }
        )
        NeoSettingToggle(
            title = "Graph-Paper Grid",
            subtitle = "Draw blueprint grid lines on screens",
            checked = settings.gridPaperEnabled
        ) { on -> onUpdateSettings { it.copy(gridPaperEnabled = on) } }
        NeoSettingToggle(
            title = "Corner Registration Marks",
            subtitle = "Show editorial corner ticks on screens",
            checked = settings.stickersEnabled
        ) { on -> onUpdateSettings { it.copy(stickersEnabled = on) } }
    }
}

@Composable
private fun AlbumArtSettingsPage(
    settings: OrngSettingsState,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit
) {
    SettingsGroupCard("Cover Art & Tint", Color(0xFFFFD84D)) {
        NeoSettingToggle(
            title = "Hi-Res Embedded Covers",
            subtitle = "Keep full-resolution artwork on import",
            checked = settings.hiResAlbumArtDownload
        ) { on -> onUpdateSettings { it.copy(hiResAlbumArtDownload = on) } }
        NeoSettingToggle(
            title = "Wi-Fi Only Art Fetch",
            subtitle = "Avoid mobile data for missing covers",
            checked = settings.autoDownloadArtWifiOnly
        ) { on -> onUpdateSettings { it.copy(autoDownloadArtWifiOnly = on) } }
        NeoSettingToggle(
            title = "Dynamic Palette Tint",
            subtitle = "Adapt app accents from playing cover",
            checked = settings.albumArtTintEnabled
        ) { on -> onUpdateSettings { it.copy(albumArtTintEnabled = on) } }
        NeoSettingToggle(
            title = "Force 1:1 Square Art",
            subtitle = "Uniform framing for non-square covers",
            checked = settings.forceSquareCoverArt
        ) { on -> onUpdateSettings { it.copy(forceSquareCoverArt = on) } }
        NeoSettingSliderBlock(
            title = "Art Corner Radius",
            valueLabel = "${settings.albumArtCornerDp.toInt()} dp",
            value = settings.albumArtCornerDp.coerceIn(0f, 36f),
            range = 0f..36f,
            onValueChange = { v -> onUpdateSettings { it.copy(albumArtCornerDp = v) } }
        )
        NeoSettingChoiceBlock(
            title = "Track Change Animation",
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
    SettingsGroupCard("Folders & Scanner", Color(0xFF8CFF9B)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NeoBrutalOptionPill(
                label = "SYNC FOLDER",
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
            title = "Auto-Scan on Launch",
            subtitle = "Index new audio & .LRC files automatically",
            checked = settings.autoScanOnLaunch
        ) { on -> onUpdateSettings { it.copy(autoScanOnLaunch = on) } }
        NeoSettingChoiceBlock(
            title = "Ignore Short Clips",
            subtitle = "Skip ringtones & short voice notes",
            options = listOf("0" to "Off", "15" to "< 15s", "30" to "< 30s", "60" to "< 60s"),
            selectedId = settings.ignoreShortTracksSec.toString(),
            onSelect = { id -> onUpdateSettings { it.copy(ignoreShortTracksSec = id.toIntOrNull() ?: 15) } }
        )
        NeoSettingToggle(
            title = "Parse CUE Sheets",
            subtitle = "Split album rips into individual tracks",
            checked = settings.parseCueSheets
        ) { on -> onUpdateSettings { it.copy(parseCueSheets = on) } }
        NeoSettingToggle(
            title = "Fallback to Filename",
            subtitle = "Use filename when Title tag is missing",
            checked = settings.preferFilenameIfNoTitle
        ) { on -> onUpdateSettings { it.copy(preferFilenameIfNoTitle = on) } }
    }
}

@Composable
private fun ListsAndQueueSettingsPage(
    settings: OrngSettingsState,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit
) {
    SettingsGroupCard("Layout & Sorting", Color(0xFFFFC98B)) {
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
            title = "Default Sort Order",
            options = listOf(
                "TITLE" to "Title",
                "ARTIST" to "Artist",
                "ALBUM" to "Album",
                "YEAR" to "Year",
                "DURATION" to "Duration",
                "DATE_ADDED" to "Added",
                "RATING" to "Rating",
                "PLAY_COUNT" to "Plays"
            ),
            selectedId = settings.librarySortOrder,
            onSelect = { id -> onUpdateSettings { it.copy(librarySortOrder = id) } }
        )
        NeoSettingToggle(
            title = "Reverse Sort Order",
            subtitle = "Flip ascending to descending",
            checked = settings.librarySortReversed
        ) { on -> onUpdateSettings { it.copy(librarySortReversed = on) } }
        NeoSettingToggle(
            title = "Category Counters",
            subtitle = "Show live counts on library rows",
            checked = settings.showTrackCounters
        ) { on -> onUpdateSettings { it.copy(showTrackCounters = on) } }
        NeoSettingToggle(
            title = "Codec & Bitrate Badges",
            subtitle = "Show FLAC, WAV & 24-bit pills on rows",
            checked = settings.showCodecBadgesInLists
        ) { on -> onUpdateSettings { it.copy(showCodecBadgesInLists = on) } }
        NeoSettingToggle(
            title = "Album Track Numbers",
            subtitle = "Prefix album rows with track numbers",
            checked = settings.showTrackNumbersInAlbums
        ) { on -> onUpdateSettings { it.copy(showTrackNumbersInAlbums = on) } }
    }

    SettingsGroupCard("Queue & Tap Actions", Color(0xFFD2F56F)) {
        NeoSettingChoiceBlock(
            title = "List Item Tap Action",
            options = listOf(
                "PLAY_AND_GO" to "Play & Open",
                "PLAY_STAY" to "Play & Stay",
                "ENQUEUE" to "Enqueue"
            ),
            selectedId = settings.listClickAction,
            onSelect = { id -> onUpdateSettings { it.copy(listClickAction = id) } }
        )
        NeoSettingChoiceBlock(
            title = "Track Quick Action",
            options = listOf(
                "PLAY_NEXT" to "Play Next",
                "ENQUEUE" to "Enqueue",
                "FAVORITE" to "Favorite",
                "PLAYLIST" to "Playlist"
            ),
            selectedId = settings.swipeTrackAction,
            onSelect = { id -> onUpdateSettings { it.copy(swipeTrackAction = id) } }
        )
        NeoSettingToggle(
            title = "Return to Queue",
            subtitle = "Resume queue after playing an album",
            checked = settings.queueAutoAdvance
        ) { on -> onUpdateSettings { it.copy(queueAutoAdvance = on) } }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeadsetBluetoothSettingsPage(
    settings: OrngSettingsState,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit
) {
    SettingsGroupCard("Wired & Bluetooth", Color(0xFF7AE7DF)) {
        NeoSettingToggle(
            title = "Resume on Wired Plug-In",
            subtitle = "Auto-play when headphones connect",
            checked = settings.headsetResumeOnConnect
        ) { on -> onUpdateSettings { it.copy(headsetResumeOnConnect = on) } }
        NeoSettingToggle(
            title = "Pause on Disconnect",
            subtitle = "Pause immediately when unplugged",
            checked = settings.headsetPauseOnDisconnect
        ) { on -> onUpdateSettings { it.copy(headsetPauseOnDisconnect = on) } }
        NeoSettingToggle(
            title = "Resume on Bluetooth",
            subtitle = "Auto-play on paired earbuds or car",
            checked = settings.bluetoothAutoPlay
        ) { on -> onUpdateSettings { it.copy(bluetoothAutoPlay = on) } }
        NeoSettingChoiceBlock(
            title = "Double-Press Command",
            options = listOf("NEXT" to "Next Track", "SEEK_10" to "Seek +10s", "FAVORITE" to "Favorite"),
            selectedId = settings.headsetDoublePressAction,
            onSelect = { id -> onUpdateSettings { it.copy(headsetDoublePressAction = id) } }
        )
        NeoSettingToggle(
            title = "Media Button Beep",
            subtitle = "Chime confirming inline remote taps",
            checked = settings.headsetBeepOnCommand
        ) { on -> onUpdateSettings { it.copy(headsetBeepOnCommand = on) } }
        NeoSettingToggle(
            title = "High-Priority Session",
            subtitle = "Reliable BT & steering wheel response",
            checked = settings.headsetHighPriorityCapture
        ) { on -> onUpdateSettings { it.copy(headsetHighPriorityCapture = on) } }
    }

    val watchCtx = LocalContext.current
    val tokens = LocalOrngTokens.current
    SettingsGroupCard("Live Connected Audio Hardware", Color(0xFFCCFF00)) {
        val connectedNames = remember {
            val am = watchCtx.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
            runCatching {
                am?.getDevices(android.media.AudioManager.GET_DEVICES_OUTPUTS)
                    .orEmpty()
                    .mapNotNull { dev ->
                        val kind = when (dev.type) {
                            android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, android.media.AudioDeviceInfo.TYPE_BLE_HEADSET -> "BT"
                            android.media.AudioDeviceInfo.TYPE_USB_HEADSET, android.media.AudioDeviceInfo.TYPE_USB_DEVICE -> "USB"
                            android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES, android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET -> "3.5MM"
                            android.media.AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "SPEAKER"
                            else -> null
                        }
                        kind?.let { "$it · ${dev.productName}" }
                    }
                    .distinct()
                    .take(4)
            }.getOrDefault(emptyList())
        }
        if (connectedNames.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                connectedNames.forEach { label ->
                    OrngPillBadge(text = label, bgColor = Color(0xFF7CD4FF), contentColor = Color(0xFF111111), useMono = true)
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BrutalMechanicalButton(
                onClick = { com.example.orng.system.BounzeAudioOutputHelper.openSystemOutputSwitcher(watchCtx) },
                containerColor = Color(0xFFCCFF00),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "AUDIO ROUTER",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                    color = Color(0xFF111111),
                    maxLines = 1
                )
            }
            BrutalMechanicalButton(
                onClick = {
                    runCatching {
                        watchCtx.startActivity(
                            android.content.Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)
                                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                },
                containerColor = Color(0xFFFFD84D),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "BLUETOOTH PAIR",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                    color = Color(0xFF111111),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun LockScreenSettingsPage(
    settings: OrngSettingsState,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit
) {
    SettingsGroupCard("Lock Screen & Shade", Color(0xFFC9B5FF)) {
        NeoSettingToggle(
            title = "Lock Screen Cover Art",
            subtitle = "Publish full-res artwork to MediaSession",
            checked = settings.lockScreenShowArt
        ) { on -> onUpdateSettings { it.copy(lockScreenShowArt = on) } }
        NeoSettingToggle(
            title = "Blur Lock Screen Cover",
            subtitle = "Frosted depth behind lock controls",
            checked = settings.lockScreenBlurArt
        ) { on -> onUpdateSettings { it.copy(lockScreenBlurArt = on) } }
        NeoSettingToggle(
            title = "Wake on Track Change",
            subtitle = "Briefly show new track on lock screen",
            checked = settings.lockScreenWakeOnTrack
        ) { on -> onUpdateSettings { it.copy(lockScreenWakeOnTrack = on) } }
        NeoSettingToggle(
            title = "Pinned Notification",
            subtitle = "Keep quick resume controls in shade",
            checked = settings.notificationKeepPinned
        ) { on -> onUpdateSettings { it.copy(notificationKeepPinned = on) } }
        NeoSettingToggle(
            title = "Colored Shade Accent",
            subtitle = "Tint controls using album artwork colors",
            checked = settings.notificationColoredAccent
        ) { on -> onUpdateSettings { it.copy(notificationColoredAccent = on) } }
    }
}

@Composable
private fun LyricsSettingsPage(
    settings: OrngSettingsState,
    exactLangCount: Int,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit
) {
    SettingsGroupCard("Synced Lyrics", Color(0xFFFF85B3)) {
        NeoSettingToggle(
            title = "Auto-Fetch Lyrics",
            subtitle = "Search 10 providers when no local .LRC exists",
            checked = settings.autoFetchOnlineLyrics
        ) { on -> onUpdateSettings { it.copy(autoFetchOnlineLyrics = on) } }
        NeoSettingChoiceBlock(
            title = "Preferred Provider",
            options = LyricsProvider.userVisibleProviders.map { it.id to it.label },
            selectedId = settings.preferredLyricsProviderId,
            onSelect = { id -> onUpdateSettings { it.copy(preferredLyricsProviderId = id) } }
        )
        NeoSettingSliderBlock(
            title = "Lyrics Font Size",
            valueLabel = "${settings.lyricsFontSizeSp.toInt()} sp",
            value = settings.lyricsFontSizeSp.coerceIn(16f, 34f),
            range = 16f..34f,
            onValueChange = { v -> onUpdateSettings { it.copy(lyricsFontSizeSp = v) } }
        )
        NeoSettingToggle(
            title = "Bilingual Translation",
            subtitle = "Show original & translated lines together",
            checked = settings.lyricsShowTranslation
        ) { on -> onUpdateSettings { it.copy(lyricsShowTranslation = on) } }
        NeoSettingToggle(
            title = "Pronunciation",
            subtitle = "Show phonetic reading line for lyrics",
            checked = settings.lyricsShowPronunciation
        ) { on -> onUpdateSettings { it.copy(lyricsShowPronunciation = on) } }
        NeoSettingToggle(
            title = "Keep Screen Awake",
            subtitle = "Prevent sleep during karaoke lyrics",
            checked = settings.lyricsKeepScreenOn
        ) { on -> onUpdateSettings { it.copy(lyricsKeepScreenOn = on) } }
    }

    SettingsGroupCard("Translation ($exactLangCount Languages)", Color(0xFFCCFF00)) {
        GlobalTranslationLanguageSelectorBlock(
            selectedLangCode = settings.lyricsTranslationTargetLang,
            onSelectLangCode = { code ->
                LyricsTranslator.setActiveTargetLanguage(code)
                onUpdateSettings { it.copy(lyricsTranslationTargetLang = code) }
            }
        )
    }
}

@Composable
private fun GesturesSettingsPage(
    settings: OrngSettingsState,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit
) {
    SettingsGroupCard("Stage & Hardware Gestures", Color(0xFFDAFF52)) {
        NeoSettingToggle(
            title = "Swipe Cover to Skip",
            subtitle = "Flick left/right on artwork for Next/Prev",
            checked = settings.gestureSwipeCoverTrack
        ) { on -> onUpdateSettings { it.copy(gestureSwipeCoverTrack = on) } }
        NeoSettingChoiceBlock(
            title = "Double-Tap Cover Action",
            options = listOf(
                "LYRICS" to "Lyrics",
                "PLAY_PAUSE" to "Play / Pause",
                "FAVORITE" to "Favorite",
                "VISUALIZER" to "Visualizer",
                "AUDIO_INFO" to "Track Info"
            ),
            selectedId = settings.gestureDoubleTapCover,
            onSelect = { id -> onUpdateSettings { it.copy(gestureDoubleTapCover = id) } }
        )
        NeoSettingToggle(
            title = "Volume Key Track Skip",
            subtitle = "Hold Vol Up/Down to skip while screen off",
            checked = settings.gestureVolumeLongPressSkip
        ) { on -> onUpdateSettings { it.copy(gestureVolumeLongPressSkip = on) } }
        NeoSettingToggle(
            title = "Shake to Shuffle",
            subtitle = "Wrist flick jumps to a random track",
            checked = settings.gestureShakeToShuffle
        ) { on -> onUpdateSettings { it.copy(gestureShakeToShuffle = on) } }
    }
}

@Composable
private fun SleepFocusSettingsPage(
    settings: OrngSettingsState,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit
) {
    SettingsGroupCard("Sleep & Focus Timer", Color(0xFFA7C7FF)) {
        NeoSettingToggle(
            title = "Wait for Track End",
            subtitle = "Finish final song before stopping",
            checked = settings.sleepWaitTrackEnd
        ) { on -> onUpdateSettings { it.copy(sleepWaitTrackEnd = on) } }
        NeoSettingToggle(
            title = "10-Second Fade Out",
            subtitle = "Smoothly ramp volume down at timer end",
            checked = settings.sleepFadeLast10s
        ) { on -> onUpdateSettings { it.copy(sleepFadeLast10s = on) } }
        NeoSettingChoiceBlock(
            title = "Pomodoro Session",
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
    val context = LocalContext.current
    var actionFeedback by remember { mutableStateOf<String?>(null) }
    var diskTick by remember { mutableIntStateOf(0) }

    val diskBreakdown = remember(diskTick, storageMb) {
        fun dirBytes(f: File): Long = if (!f.exists()) 0L else if (f.isFile) f.length() else f.listFiles()?.sumOf { dirBytes(it) } ?: 0L
        fun fmtKb(b: Long): String = if (b >= 1024 * 1024) String.format(Locale.US, "%.1f MB", b / (1024.0 * 1024.0)) else "${b / 1024} KB"
        val exportsBytes = dirBytes(File(context.cacheDir, "exports"))
        val totalCacheBytes = dirBytes(context.cacheDir)
        val offlineBytes = dirBytes(File(context.filesDir, "offline_media"))
        Triple(fmtKb(exportsBytes), fmtKb(totalCacheBytes), fmtKb(offlineBytes))
    }

    LaunchedEffect(actionFeedback) {
        if (actionFeedback != null) {
            delay(2_400L)
            actionFeedback = null
        }
    }

    SettingsGroupCard("Backup, Cache & Storage Inspector", Color(0xFFFFB3EB)) {
        NeoBrutalTickerBar(
            items = listOf("INDEXED: $trackCount TRACKS", "STORAGE: $storageMb", "VAULT: ${diskBreakdown.third}", "EXPORTS: ${diskBreakdown.first}")
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            InfoMiniMetricCell("EXPORTS", diskBreakdown.first, Modifier.weight(1f))
            InfoMiniMetricCell("CACHE", diskBreakdown.second, Modifier.weight(1f))
            InfoMiniMetricCell("OFFLINE", diskBreakdown.third, Modifier.weight(1f))
        }
        if (actionFeedback != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF111111))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = actionFeedback.orEmpty(),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                    color = Color(0xFFCCFF00)
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BrutalMechanicalButton(
                onClick = onExportJson,
                containerColor = Color(0xFFCCFF00),
                modifier = Modifier.weight(1f).testTag("export_json_btn"),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 11.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(Icons.Rounded.Backup, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                    Text("EXPORT JSON", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                }
            }
            BrutalMechanicalButton(
                onClick = onExportZip,
                containerColor = Color(0xFF7CD4FF),
                modifier = Modifier.weight(1f).testTag("export_zip_btn"),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 11.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(Icons.Rounded.FolderZip, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                    Text("EXPORT ZIP", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                }
            }
        }
        BrutalMechanicalButton(
            onClick = onImportBackup,
            containerColor = Color(0xFFFFD84D),
            modifier = Modifier.fillMaxWidth().testTag("import_backup_btn"),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Restore, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(17.dp))
                Text("IMPORT BACKUP (.JSON / .ZIP)", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BrutalMechanicalButton(
                onClick = {
                    runCatching { File(context.cacheDir, "exports").deleteRecursively() }
                    onClearCache()
                    diskTick++
                    actionFeedback = "CLEARED EXPORTS, LYRICS & ARTWORK CACHES"
                },
                containerColor = tokens.palette.surface2,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 11.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(Icons.Rounded.CleaningServices, contentDescription = null, tint = tokens.palette.ink, modifier = Modifier.size(16.dp))
                    Text("CLEAR CACHE", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.ink)
                }
            }
            BrutalMechanicalButton(
                onClick = {
                    onResetAudio()
                    actionFeedback = "AUDIO ENGINE RESET TO STUDIO DEFAULTS"
                },
                containerColor = tokens.palette.surface2,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 11.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = tokens.palette.ink, modifier = Modifier.size(16.dp))
                    Text("RESET AUDIO", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.ink)
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BrutalMechanicalButton(
                onClick = {
                    BounzeCoachMarkStore.resetAll(context)
                    actionFeedback = "ALL ARROW GUIDES RESET!"
                },
                containerColor = Color(0xFFC7B8FF),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Text("REPLAY GUIDES", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
            }
            BrutalMechanicalButton(
                onClick = {
                    runCatching {
                        context.startActivity(
                            android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = android.net.Uri.fromParts("package", context.packageName, null)
                                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                        )
                    }
                },
                containerColor = Color(0xFF8CFF9B),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Text("ANDROID APP INFO", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
            }
        }
        if (!confirmWipe) {
            BrutalMechanicalButton(
                onClick = { onToggleConfirmWipe(true) },
                containerColor = Color(0xFFFF6B57),
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(17.dp))
                    Text("WIPE PROFILE & RESET", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                }
            }
        } else {
            BrutalMechanicalButton(
                onClick = onWipeProfile,
                containerColor = Color(0xFFD90429),
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
            ) {
                Text("CONFIRM WIPE & RESET", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color.White)
            }
        }
    }
    BounzeCreatorSignatureCard()
}

// Full-bleed modal 1: studio track info, credits, bio & signal path

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AudioSignalInfoDialog(
    track: TrackEntity?,
    settings: OrngSettingsState,
    onDismiss: () -> Unit,
    onOpenAudioSettings: () -> Unit,
    onEditTags: ((TrackEntity) -> Unit)? = null,
    onUpdateTrack: ((TrackEntity) -> Unit)? = null
) {
    val tokens = LocalOrngTokens.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val unpacked = remember(
        track?.id,
        track?.albumArtist,
        track?.composer,
        track?.producer,
        track?.distributor,
        track?.isrc,
        track?.copyright,
        track?.linerNotes
    ) {
        track?.let { unpackAllTrackCredits(it) }
    }

    var liveCredits by remember(track?.id) { mutableStateOf<TrackCreditsInfo?>(null) }
    var artistBio by remember(track?.id) { mutableStateOf<ArtistBioInfo?>(null) }
    var isFetchingOnline by remember(track?.id) { mutableStateOf(false) }
    var copiedBanner by remember { mutableStateOf<String?>(null) }
    var activeTab by remember { mutableStateOf("OVERVIEW") }

    LaunchedEffect(copiedBanner) {
        if (copiedBanner != null) {
            delay(1_800L)
            copiedBanner = null
        }
    }

    val resolvedAlbumArtist = unpacked?.albumArtist?.ifBlank { liveCredits?.albumArtist.orEmpty() }
        ?.ifBlank { track?.artist.orEmpty() }.orEmpty()
    val resolvedComposer = track?.composer.orEmpty().ifBlank { unpacked?.composer.orEmpty() }.ifBlank { liveCredits?.composer.orEmpty() }
    val resolvedProducer = track?.producer.orEmpty().ifBlank { unpacked?.producer.orEmpty() }.ifBlank { liveCredits?.producer.orEmpty() }
    val resolvedLyricist = track?.lyricist.orEmpty().ifBlank { liveCredits?.lyricist.orEmpty() }
    val resolvedArranger = track?.arranger.orEmpty().ifBlank { liveCredits?.arranger.orEmpty() }
    val resolvedEngineer = track?.engineer.orEmpty().ifBlank { liveCredits?.mixer.orEmpty() }
    val resolvedMusicalKey = track?.musicalKey.orEmpty().ifBlank { liveCredits?.musicalKey.orEmpty() }
    val resolvedDistributor = track?.distributor.orEmpty().ifBlank { unpacked?.distributor.orEmpty() }.ifBlank { liveCredits?.distributor.orEmpty() }
    val resolvedIsrc = track?.isrc.orEmpty().ifBlank { unpacked?.isrc.orEmpty() }.ifBlank { liveCredits?.isrc.orEmpty() }
    val resolvedCopyright = track?.copyright.orEmpty().ifBlank { unpacked?.copyright.orEmpty() }.ifBlank { liveCredits?.copyright.orEmpty() }
    val resolvedReleaseDate = track?.releaseDate.orEmpty()
        .ifBlank { unpacked?.releaseDate.orEmpty() }
        .ifBlank { liveCredits?.releaseDate.orEmpty() }
        .ifBlank { track?.year?.takeIf { it > 1900 }?.toString().orEmpty() }
    val cleanUserNotes = unpacked?.userNotes.orEmpty()

    fun fetchRichOnlineInfo() {
        val trk = track ?: return
        scope.launch {
            isFetchingOnline = true
            val ytVid = trk.id.removePrefix("yt_").takeIf { it.length == 11 }.orEmpty()
            val (creditsRes, bioRes) = coroutineScope {
                val cDef = async {
                    runCatching {
                        BounzeOnlineService.fetchExtendedTrackCredits(
                            title = trk.title,
                            artist = trk.artist,
                            knownVideoId = ytVid,
                            knownIsrc = trk.isrc
                        )
                    }.getOrNull()
                }
                val bDef = async {
                    runCatching { BounzeOnlineService.fetchArtistBio(trk.artist) }.getOrNull()
                }
                cDef.await() to bDef.await()
            }
            liveCredits = creditsRes
            artistBio = bioRes
            if (onUpdateTrack != null) {
                val nextAlbumArtist = unpacked?.albumArtist.orEmpty().ifBlank { creditsRes?.albumArtist.orEmpty() }
                val nextComposer = unpacked?.composer.orEmpty().ifBlank { creditsRes?.composer.orEmpty() }
                val nextProducer = unpacked?.producer.orEmpty().ifBlank { creditsRes?.producer.orEmpty() }
                val nextLyricist = trk.lyricist.ifBlank { creditsRes?.lyricist.orEmpty() }
                val nextArranger = trk.arranger.ifBlank { creditsRes?.arranger.orEmpty() }
                val nextEngineer = trk.engineer.ifBlank { creditsRes?.mixer.orEmpty() }
                val nextReleaseDate = trk.releaseDate.ifBlank { creditsRes?.releaseDate.orEmpty() }
                val nextMusicalKey = trk.musicalKey.ifBlank { creditsRes?.musicalKey.orEmpty() }
                val nextBpm = if (trk.bpm in 55..220 && trk.bpm != 92) trk.bpm else (creditsRes?.bpm?.takeIf { it in 55..220 } ?: trk.bpm)
                val nextGenre = if (trk.genre.isNotBlank() && !trk.genre.equals("Local Audio", true) && !trk.genre.equals("YouTube Music", true)) {
                    trk.genre
                } else {
                    creditsRes?.genre.orEmpty().ifBlank { trk.genre }
                }
                val nextDist = unpacked?.distributor.orEmpty().ifBlank { creditsRes?.distributor.orEmpty() }
                val nextIsrc = unpacked?.isrc.orEmpty().ifBlank { creditsRes?.isrc.orEmpty() }
                val nextCopy = unpacked?.copyright.orEmpty().ifBlank { creditsRes?.copyright.orEmpty() }
                val nextDisc = trk.discNumber.ifBlank { creditsRes?.discNumber.orEmpty() }.ifBlank { "1" }

                val changed = nextAlbumArtist != trk.albumArtist ||
                    nextComposer != trk.composer ||
                    nextProducer != trk.producer ||
                    nextLyricist != trk.lyricist ||
                    nextArranger != trk.arranger ||
                    nextEngineer != trk.engineer ||
                    nextReleaseDate != trk.releaseDate ||
                    nextMusicalKey != trk.musicalKey ||
                    nextBpm != trk.bpm ||
                    nextGenre != trk.genre ||
                    nextDist != trk.distributor ||
                    nextIsrc != trk.isrc ||
                    nextCopy != trk.copyright ||
                    cleanUserNotes != trk.linerNotes
                if (changed) {
                    onUpdateTrack(
                        trk.copy(
                            albumArtist = nextAlbumArtist,
                            composer = nextComposer,
                            producer = nextProducer,
                            lyricist = nextLyricist,
                            arranger = nextArranger,
                            engineer = nextEngineer,
                            releaseDate = nextReleaseDate,
                            musicalKey = nextMusicalKey,
                            bpm = nextBpm,
                            genre = nextGenre,
                            distributor = nextDist,
                            isrc = nextIsrc,
                            copyright = nextCopy,
                            discNumber = nextDisc,
                            linerNotes = cleanUserNotes
                        )
                    )
                }
            }
            isFetchingOnline = false
        }
    }

    LaunchedEffect(track?.id) {
        if (track != null && !track.title.equals("No track loaded", ignoreCase = true)) {
            fetchRichOnlineInfo()
        }
    }

    val sampleOut = if (settings.sampleRateHz == 0) {
        "${(track?.sampleRateHz ?: 48000) / 1000f} kHz (Native)"
    } else {
        "${settings.sampleRateHz / 1000f} kHz (Resampled)"
    }
    val realPeaks = remember(track?.waveformPeaksJson) {
        parseRealAudioPeaks(track?.waveformPeaksJson ?: "[]", 48)
    }

    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = true) {
        OrngBackdrop(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                BrutalModalTopHeader(
                    title = "TRACK INFO",
                    subtitle = track?.title?.uppercase(Locale.US) ?: "NO ACTIVE STREAM",
                    headerBg = Color(0xFF7CD4FF),
                    onClose = onDismiss,
                    mascotMood = BounzyMood.RADIO_TUNER,
                    trailingAction = if (track != null && onEditTags != null) {
                        {
                            BrutalMechanicalButton(
                                onClick = {
                                    onDismiss()
                                    onEditTags(track)
                                },
                                containerColor = Color(0xFFCCFF00),
                                shadowOffset = 2.dp,
                                cornerRadius = 9.dp,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit Tags", tint = Color(0xFF111111), modifier = Modifier.size(14.dp))
                                    Text("EDIT", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                                }
                            }
                        }
                    } else null
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.palette.surface)
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeoBrutalOptionPill(
                        label = "OVERVIEW",
                        selected = activeTab == "OVERVIEW",
                        selectedColor = Color(0xFFCCFF00),
                        onClick = { activeTab = "OVERVIEW" },
                        modifier = Modifier.weight(1f)
                    )
                    NeoBrutalOptionPill(
                        label = "CREDITS",
                        selected = activeTab == "CREDITS",
                        selectedColor = Color(0xFFFFD84D),
                        onClick = { activeTab = "CREDITS" },
                        modifier = Modifier.weight(1f)
                    )
                    NeoBrutalOptionPill(
                        label = "SIGNAL",
                        selected = activeTab == "SIGNAL",
                        selectedColor = Color(0xFFFF9DE2),
                        onClick = { activeTab = "SIGNAL" },
                        modifier = Modifier.weight(1f)
                    )
                }
                Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(tokens.palette.borderColor))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .brutalElasticOverscroll()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (copiedBanner != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF111111))
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = copiedBanner.orEmpty(),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = Color(0xFFCCFF00)
                            )
                        }
                    }

                    if (track != null && activeTab != "SIGNAL") {
                        val isLossless = track.codec.uppercase(Locale.US) in setOf("FLAC", "WAV", "ALAC", "AIFF", "DSF")
                        val isHiRes = track.bitDepth >= 24 || track.sampleRateHz >= 88_200
                        val qualityGrade = when {
                            isHiRes -> "STUDIO MASTER"
                            isLossless -> "CD LOSSLESS"
                            track.bitrateKbps >= 256 -> "HIGH BITRATE"
                            else -> "STANDARD"
                        }
                        val estSizeMb = ((track.bitrateKbps.coerceAtLeast(128) * (track.durationMs / 1000.0)) / 8192.0)

                        Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .offset(x = 4.dp, y = 4.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color(0xFF111111))
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color(0xFF14151E))
                                    .border(2.6.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    GenerativeAlbumCover(track = track, size = 86.dp, cornerRadius = 12.dp)
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            OrngPillBadge(text = qualityGrade, bgColor = Color(0xFFFFD84D), contentColor = Color(0xFF111111), useMono = true)
                                            OrngPillBadge(
                                                text = if (isLossless) "LOSSLESS ${track.codec}" else track.codec,
                                                bgColor = Color(0xFFCCFF00),
                                                contentColor = Color(0xFF111111),
                                                useMono = true
                                            )
                                        }
                                        Text(
                                            text = track.title,
                                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                            color = Color.White,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = track.artist,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = Color(0xFFCCFF00),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${track.album}${if (track.year > 1900) " · ${track.year}" else ""}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                            color = Color(0xFFCBD5E1),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(42.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(Color(0xFF0A0B10))
                                        .border(1.6.dp, Color(0xFF2D3145), RoundedCornerShape(9.dp))
                                        .padding(horizontal = 6.dp, vertical = 5.dp)
                                ) {
                                    val bars = realPeaks.size
                                    val gap = 2.dp.toPx()
                                    val bw = ((size.width - gap * (bars - 1)) / bars).coerceAtLeast(2f)
                                    val cy = size.height / 2f
                                    for (i in 0 until bars) {
                                        val amp = realPeaks[i].coerceIn(0.16f, 0.96f)
                                        val bh = size.height * amp
                                        drawRoundRect(
                                            color = if (i % 2 == 0) Color(0xFFCCFF00) else Color(0xFF7CD4FF),
                                            topLeft = Offset(i * (bw + gap), cy - bh / 2f),
                                            size = Size(bw, bh),
                                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                        )
                                    }
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    InfoMiniMetricCell("SAMPLE", "${String.format(Locale.US, "%.1f", track.sampleRateHz / 1000f)}k", Modifier.weight(1f))
                                    InfoMiniMetricCell("BITRATE", "${track.bitrateKbps}k", Modifier.weight(1f))
                                    InfoMiniMetricCell("TEMPO", "${track.bpm} BPM", Modifier.weight(1f))
                                    InfoMiniMetricCell("SIZE", "~${String.format(Locale.US, "%.1f", estSizeMb)}MB", Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    when (activeTab) {
                        "OVERVIEW" -> {
                            if (track != null) {
                                SettingsGroupCard("Metadata & Specs", Color(0xFFCCFF00)) {
                                    InfoKeyValueRow("Title", track.title) {
                                        clipboard.setText(AnnotatedString(track.title))
                                        copiedBanner = "COPIED TITLE: ${track.title}"
                                    }
                                    InfoKeyValueRow("Artist", track.artist) {
                                        clipboard.setText(AnnotatedString(track.artist))
                                        copiedBanner = "COPIED ARTIST: ${track.artist}"
                                    }
                                    InfoKeyValueRow("Album", track.album) {
                                        clipboard.setText(AnnotatedString(track.album))
                                        copiedBanner = "COPIED ALBUM: ${track.album}"
                                    }
                                    InfoKeyValueRow("Album Artist", resolvedAlbumArtist.ifBlank { track.artist })
                                    InfoKeyValueRow("Genre", track.genre)
                                    InfoKeyValueRow("Release Date", resolvedReleaseDate.ifBlank { track.year.toString() })
                                    InfoKeyValueRow("Track / Disc", "#${track.trackNumber} · Disc ${track.discNumber.ifBlank { "1" }}")
                                    InfoKeyValueRow("Duration", formatDurationMs(track.durationMs))
                                    InfoKeyValueRow("Audio Format", "${track.codec} · ${track.bitDepth}-bit · ${track.sampleRateHz} Hz · ${track.channels}ch")
                                    InfoKeyValueRow("Source Folder", track.folderLabel.ifBlank { "Local Library" })
                                    if (track.moodTags.isNotBlank()) InfoKeyValueRow("Mood Tags", track.moodTags)
                                    if (track.rating > 0) InfoKeyValueRow("Rating", "${"★".repeat(track.rating)}${"☆".repeat((5 - track.rating).coerceAtLeast(0))} (${track.rating}/5)")
                                }

                                SettingsGroupCard("Credits & IDs", Color(0xFFFFD84D)) {
                                    if (isFetchingOnline) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = tokens.palette.accent)
                                            Text("Refreshing credits...", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = tokens.palette.inkMuted)
                                        }
                                    }
                                    InfoKeyValueRow("Composer", resolvedComposer.ifBlank { " - " })
                                    InfoKeyValueRow("Producer", resolvedProducer.ifBlank { " - " })
                                    InfoKeyValueRow("Label", resolvedDistributor.ifBlank { " - " })
                                    InfoKeyValueRow(
                                        label = "ISRC",
                                        value = resolvedIsrc.ifBlank { " - " },
                                        onCopy = resolvedIsrc.takeIf { it.isNotBlank() }?.let { code ->
                                            {
                                                clipboard.setText(AnnotatedString(code))
                                                copiedBanner = "COPIED ISRC: $code"
                                            }
                                        }
                                    )
                                    InfoKeyValueRow("Copyright", resolvedCopyright.ifBlank { " - " })
                                    if (cleanUserNotes.isNotBlank()) {
                                        InfoKeyValueRow("Notes", cleanUserNotes)
                                    }
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    BrutalMechanicalButton(
                                        onClick = { fetchRichOnlineInfo() },
                                        containerColor = Color(0xFFFFD84D),
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(vertical = 11.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            if (isFetchingOnline) {
                                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Color(0xFF111111))
                                            } else {
                                                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                            }
                                            Text(
                                                text = if (isFetchingOnline) "SYNCING..." else "SYNC CREDITS",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                                color = Color(0xFF111111)
                                            )
                                        }
                                    }
                                    BrutalMechanicalButton(
                                        onClick = {
                                            val summary = buildString {
                                                appendLine("${track.title} | ${track.artist}")
                                                appendLine("Album: ${track.album} (${track.year})")
                                                appendLine("Format: ${track.codec} ${track.bitDepth}-bit / ${track.sampleRateHz} Hz / ${track.bitrateKbps} kbps")
                                                if (resolvedIsrc.isNotBlank()) appendLine("ISRC: $resolvedIsrc")
                                                if (resolvedComposer.isNotBlank()) appendLine("Composer: $resolvedComposer")
                                                if (resolvedProducer.isNotBlank()) appendLine("Producer: $resolvedProducer")
                                                if (resolvedDistributor.isNotBlank()) appendLine("Label: $resolvedDistributor")
                                            }
                                            clipboard.setText(AnnotatedString(summary.trim()))
                                            copiedBanner = "COPIED TRACK METADATA"
                                        },
                                        containerColor = Color(0xFF7CD4FF),
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(vertical = 11.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(15.dp))
                                            Text(
                                                text = "COPY INFO",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                                color = Color(0xFF111111)
                                            )
                                        }
                                    }
                                }
                            } else {
                                OrngCard(containerColor = tokens.palette.surface) {
                                    Text(
                                        "No active track loaded. Play any local or streamed track to inspect its metadata.",
                                        modifier = Modifier.padding(16.dp),
                                        color = tokens.palette.inkMuted
                                    )
                                }
                            }
                        }

                        "CREDITS" -> {
                            SettingsGroupCard("Studio Credits", Color(0xFFFFD84D)) {
                                if (isFetchingOnline) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = tokens.palette.accent)
                                        Text(
                                            "Querying YouTube, Apple, Deezer & MusicBrainz...",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                            color = tokens.palette.inkMuted
                                        )
                                    }
                                }
                                InfoKeyValueRow("Album Artist", resolvedAlbumArtist.ifBlank { " - " })
                                InfoKeyValueRow("Producer", resolvedProducer.ifBlank { "Not listed" })
                                InfoKeyValueRow("Composer", resolvedComposer.ifBlank { "Not listed" })
                                InfoKeyValueRow("Lyricist", resolvedLyricist.ifBlank { "Not listed" })
                                InfoKeyValueRow("Arranger", resolvedArranger.ifBlank { "Not listed" })
                                InfoKeyValueRow("Engineer / Mixer", resolvedEngineer.ifBlank { "Not listed" })
                                InfoKeyValueRow("Label", resolvedDistributor.ifBlank { "Independent" })
                                InfoKeyValueRow(
                                    label = "ISRC",
                                    value = resolvedIsrc.ifBlank { "Not assigned" },
                                    onCopy = resolvedIsrc.takeIf { it.isNotBlank() }?.let { code ->
                                        {
                                            clipboard.setText(AnnotatedString(code))
                                            copiedBanner = "COPIED ISRC: $code"
                                        }
                                    }
                                )
                                InfoKeyValueRow("Release Date", resolvedReleaseDate.ifBlank { " - " })
                                if (resolvedMusicalKey.isNotBlank()) {
                                    InfoKeyValueRow("Musical Key", resolvedMusicalKey)
                                }
                                InfoKeyValueRow("Copyright", resolvedCopyright.ifBlank { " - " })
                            }

                            SettingsGroupCard("Artist Bio", Color(0xFFC7B8FF)) {
                                val bio = artistBio
                                if (bio != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (!bio.thumbnailUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = bio.thumbnailUrl,
                                                contentDescription = bio.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(CircleShape)
                                                    .border(2.dp, Color(0xFF111111), CircleShape)
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFF111111)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Rounded.Person, contentDescription = null, tint = Color(0xFFCCFF00), modifier = Modifier.size(28.dp))
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = bio.name,
                                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                                color = tokens.palette.ink
                                            )
                                            if (bio.tagline.isNotBlank()) {
                                                Text(
                                                    text = bio.tagline,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                                    color = tokens.palette.inkMuted
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = bio.summary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = tokens.palette.ink
                                    )
                                } else if (isFetchingOnline) {
                                    Text("Loading artist biography...", style = MaterialTheme.typography.bodySmall, color = tokens.palette.inkMuted)
                                } else {
                                    Text(
                                        "No online biography found for ${track?.artist ?: "this artist"}.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.palette.inkMuted
                                    )
                                }
                            }
                        }

                        "SIGNAL" -> {
                            SignalStageBlock(
                                step = "01 · SOURCE",
                                detail = if (track != null) {
                                    "${track.codec} · ${track.bitDepth}-bit · ${track.sampleRateHz / 1000f} kHz · ${track.bitrateKbps} kbps · ${track.channels}ch"
                                } else "Standby | import or play a local file",
                                badgeBg = Color(0xFFCCFF00)
                            )
                            SignalStageBlock(
                                step = "02 · RESAMPLER",
                                detail = "${settings.resamplerQuality.replace('_', ' ')} · $sampleOut",
                                badgeBg = Color(0xFF7CD4FF)
                            )
                            SignalStageBlock(
                                step = "03 · ${settings.bitDepth}-BIT DSP",
                                detail = buildString {
                                    append(if (settings.eqEnabled) "EQ ${settings.eqMode.replace('_', ' ')} (${settings.eqPresetName})" else "EQ Bypass")
                                    append(" · Tone ")
                                    append(if (settings.toneEnabled) "ON" else "OFF")
                                    append(" · Limiter ")
                                    append(if (settings.limiterEnabled) "ON" else "OFF")
                                    if (settings.karaokeStrength > 0.02f) {
                                        append(" · Karaoke ${(settings.karaokeStrength * 100).toInt()}%")
                                    }
                                },
                                badgeBg = Color(0xFFC7B8FF)
                            )
                            SignalStageBlock(
                                step = "04 · GAIN & DVC",
                                detail = "RG: ${settings.replayGainMode} (${String.format(Locale.US, "%+.1f", settings.replayGainPreampDb)} dB) · DVC: ${if (settings.directVolumeControl) "ON (${String.format(Locale.US, "%.1f", settings.dvcHeadroomDb)} dB)" else "OFF"}",
                                badgeBg = Color(0xFFFFD84D)
                            )
                            SignalStageBlock(
                                step = "05 · OUTPUT",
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
                                        text = "AUDIO ENGINE SETTINGS",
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

                    Spacer(Modifier.height(navBottomInset + 20.dp))
                }
            }
        }
    }
}

@Composable
private fun InfoMiniMetricCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(Color(0xFF1F2230))
            .border(1.4.dp, Color(0xFF35394E), RoundedCornerShape(9.dp))
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold, fontSize = 8.sp),
            color = Color(0xFF94A3B8),
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.sp),
            color = Color(0xFFCCFF00),
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun InfoKeyValueRow(
    label: String,
    value: String,
    onCopy: (() -> Unit)? = null
) {
    val tokens = LocalOrngTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(tokens.palette.surface2)
            .border(1.5.dp, tokens.palette.borderColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .let { if (onCopy != null) it.clickable(onClick = onCopy) else it }
            .padding(horizontal = 11.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label.uppercase(Locale.US),
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.5.sp),
                color = tokens.palette.inkMuted
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = tokens.palette.ink
            )
        }
        if (onCopy != null) {
            Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = "Copy $label",
                tint = tokens.palette.ink,
                modifier = Modifier.size(16.dp)
            )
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
                .border(2.2.dp, tokens.palette.borderColor, shape)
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

// Full-bleed modal 2: queue manager (filter, dedupe, move to top, remaining)

@OptIn(ExperimentalLayoutApi::class)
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
    val safeTop = rememberSafeEdgeTopPadding()
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var showSaveDialog by remember { mutableStateOf(false) }
    var playlistName by remember { mutableStateOf("Queue Mix") }
    var queueFilterQuery by remember { mutableStateOf("") }

    val totalMs = remember(playback.queue) { playback.queue.sumOf { it.durationMs } }
    val remainingMs = remember(playback.queue, playback.queueIndex) {
        val startIdx = playback.queueIndex.coerceIn(0, playback.queue.size)
        playback.queue.drop(startIdx).sumOf { it.durationMs }
    }
    val indexedVisibleQueue = remember(playback.queue, queueFilterQuery) {
        val indexed = playback.queue.mapIndexed { idx, trk -> idx to trk }
        if (queueFilterQuery.isBlank()) indexed
        else {
            val q = queueFilterQuery.trim().lowercase(Locale.US)
            indexed.filter { (_, t) ->
                t.title.lowercase(Locale.US).contains(q) || t.artist.lowercase(Locale.US).contains(q)
            }
        }
    }

    BackHandler(enabled = true) { onDismiss() }

    OrngBackdrop(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .imePadding()
            .testTag("queue_manager_screen")
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 1080.dp).fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFFFD84D))
            ) {
                Spacer(modifier = Modifier.fillMaxWidth().height(safeTop))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .coachAnchor("coach_queue_header")
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NeoBrutalCircleButton(
                        onClick = onDismiss,
                        bgColor = Color(0xFF111111),
                        size = 44.dp
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close Queue",
                            tint = Color(0xFFCCFF00),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    InteractiveBounzyBuddy(
                        defaultMood = BounzyMood.CASSETTE_BOOGIE,
                        size = 42.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "PLAYBACK QUEUE",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = Color(0xFF111111)
                        )
                        Text(
                            text = "${playback.queue.size} tracks · ${formatDurationMs(remainingMs)} left (${formatDurationMs(totalMs)})",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold),
                            color = Color(0xFF282433),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .coachAnchor("coach_queue_actions")
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    NeoBrutalOptionPill(
                        label = "SHUFFLE",
                        selected = false,
                        onClick = onShuffleQueue
                    )
                    NeoBrutalOptionPill(
                        label = "DEDUPE",
                        selected = false,
                        onClick = {
                            val seen = mutableSetOf<String>()
                            val dupIndices = mutableListOf<Int>()
                            playback.queue.forEachIndexed { idx, t ->
                                if (!seen.add(t.id)) dupIndices.add(idx)
                            }
                            dupIndices.asReversed().forEach { onRemoveItem(it) }
                        }
                    )
                    NeoBrutalOptionPill(
                        label = "SAVE LIST",
                        selected = true,
                        selectedColor = Color(0xFFCCFF00),
                        onClick = { showSaveDialog = true }
                    )
                    NeoBrutalOptionPill(
                        label = "CLEAR",
                        selected = false,
                        onClick = onClearQueue
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.6.dp)
                        .background(Color(0xFF111111))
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
                                    color = AlbumArtPastelExtractor.ensureReadableInk(Color(0xFF111111), tokens.palette.cardHighlight)
                                )
                                Text(
                                    "Tap any track in Library or Search to build your queue.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AlbumArtPastelExtractor.ensureReadableInk(Color(0xFF282433), tokens.palette.cardHighlight)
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
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.palette.surface)
                                .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(16.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (queueFilterQuery.isEmpty()) {
                                    Text("Filter queue tracks...", style = MaterialTheme.typography.bodySmall, color = tokens.palette.inkMuted)
                                }
                                BasicTextField(
                                    value = queueFilterQuery,
                                    onValueChange = { queueFilterQuery = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(color = tokens.palette.ink, fontWeight = FontWeight.Bold),
                                    cursorBrush = SolidColor(tokens.palette.accent),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (queueFilterQuery.isNotEmpty()) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Clear",
                                    tint = tokens.palette.ink,
                                    modifier = Modifier.size(16.dp).clickable { queueFilterQuery = "" }
                                )
                            }
                        }
                    }

                    items((indexedVisibleQueue).distinctBy { (idx, t) -> "${t.id}_$idx" }, key = { (idx, t) -> "${t.id}_$idx" }) { (idx, trk) ->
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
                                    .border(if (isCurrent) 2.4.dp else 1.8.dp, tokens.palette.borderColor, shape)
                                    .clickable { onSelectTrack(trk) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                                if (idx > 1) {
                                    IconButton(onClick = { onMoveItem(idx, 0) }, modifier = Modifier.size(30.dp)) {
                                        Icon(Icons.Rounded.VerticalAlignTop, contentDescription = "Move to top", modifier = Modifier.size(15.dp), tint = if (isCurrent) Color(0xFF111111) else tokens.palette.ink)
                                    }
                                }
                                if (idx > 0) {
                                    IconButton(onClick = { onMoveItem(idx, idx - 1) }, modifier = Modifier.size(30.dp)) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(15.dp), tint = if (isCurrent) Color(0xFF111111) else tokens.palette.ink)
                                    }
                                }
                                if (idx < playback.queue.lastIndex) {
                                    IconButton(onClick = { onMoveItem(idx, idx + 1) }, modifier = Modifier.size(30.dp)) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(15.dp), tint = if (isCurrent) Color(0xFF111111) else tokens.palette.ink)
                                    }
                                }
                                IconButton(onClick = { onRemoveItem(idx) }, modifier = Modifier.size(30.dp)) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove from queue", modifier = Modifier.size(15.dp), tint = tokens.palette.danger)
                                }
                            }
                        }
                    }
                }
            }
        }
        BounzeCoachMarkOverlay(
            screenId = "queue_manager",
            steps = BounzeCoachMarkStore.queueSteps
        )
        }
    }

    if (showSaveDialog) {
        BounzeFullBleedDialog(onDismissRequest = { showSaveDialog = false }, compactCardMaxWidth = 520.dp) {
            OrngBackdrop(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize().imePadding()) {
                    BrutalModalTopHeader(
                        title = "SAVE QUEUE",
                        subtitle = "${playback.queue.size} TRACKS IN QUEUE",
                        headerBg = Color(0xFFCCFF00),
                        onClose = { showSaveDialog = false },
                        mascotMood = BounzyMood.VINYL_CRATE
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .navigationBarsPadding()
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

// Full-bleed modal 3: edit track tags (structured credits + smart cleaners)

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

    val unpacked = remember(track.id, track.linerNotes) {
        unpackAllTrackCredits(track)
    }

    var title by remember(track.id) { mutableStateOf(track.title) }
    var artist by remember(track.id) { mutableStateOf(track.artist) }
    var album by remember(track.id) { mutableStateOf(track.album) }
    var albumArtist by remember(track.id) {
        mutableStateOf(track.albumArtist.ifBlank { unpacked.albumArtist.takeIf { it != track.artist }.orEmpty() })
    }
    var composer by remember(track.id) { mutableStateOf(track.composer.ifBlank { unpacked.composer }) }
    var producer by remember(track.id) { mutableStateOf(track.producer.ifBlank { unpacked.producer }) }
    var distributor by remember(track.id) { mutableStateOf(track.distributor.ifBlank { unpacked.distributor }) }
    var isrc by remember(track.id) { mutableStateOf(track.isrc.ifBlank { unpacked.isrc }) }
    var discNoStr by remember(track.id) { mutableStateOf(track.discNumber.ifBlank { "1" }) }
    var copyright by remember(track.id) { mutableStateOf(track.copyright.ifBlank { unpacked.copyright }) }
    var genre by remember(track.id) { mutableStateOf(track.genre) }
    var yearStr by remember(track.id) { mutableStateOf(if (track.year > 0) track.year.toString() else "") }
    var trackNoStr by remember(track.id) { mutableStateOf(if (track.trackNumber > 0) track.trackNumber.toString() else "") }
    var bpmStr by remember(track.id) { mutableStateOf(track.bpm.toString()) }
    var moodTags by remember(track.id) { mutableStateOf(track.moodTags) }
    var notes by remember(track.id) { mutableStateOf(unpacked.userNotes) }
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
                isrc = isrc.trim().uppercase(Locale.US),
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
                    title = "EDIT TAGS",
                    subtitle = "${track.codec.uppercase(Locale.US)} · ${track.bitDepth}-BIT · ${track.bitrateKbps} KBPS",
                    headerBg = Color(0xFFFFD84D),
                    onClose = onDismiss,
                    mascotMood = BounzyMood.PAINTING_STUDIO,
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
                    SettingsGroupCard("Cover Art & Match", Color(0xFFCCFF00)) {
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
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    BrutalMechanicalButton(
                                        onClick = onPickCoverArt,
                                        containerColor = Color(0xFF7CD4FF),
                                        shadowOffset = 3.dp,
                                        cornerRadius = 10.dp,
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(vertical = 10.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Rounded.Image, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(15.dp))
                                            Text(
                                                text = "PHOTO",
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
                                    if (!artUri.isNullOrBlank()) {
                                        BrutalMechanicalButton(
                                            onClick = {
                                                artUri = null
                                                onlineStatus = "Cleared custom cover art"
                                            },
                                            containerColor = Color(0xFFFF6B6B),
                                            shadowOffset = 3.dp,
                                            cornerRadius = 10.dp,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                                        ) {
                                            Text(
                                                text = "CLEAR",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Black
                                                ),
                                                color = Color(0xFF111111)
                                            )
                                        }
                                    }
                                }

                                BrutalMechanicalButton(
                                    onClick = {
                                        scope.launch {
                                            onlineSearching = true
                                            onlineStatus = ""
                                            val (results, credits) = coroutineScope {
                                                val rDef = async { BounzeOnlineService.searchOnlineArtworkAndTags(title, artist) }
                                                val cDef = async { BounzeOnlineService.fetchExtendedTrackCredits(title, artist) }
                                                rDef.await() to cDef.await()
                                            }
                                            if (credits.albumArtist.isNotBlank()) albumArtist = credits.albumArtist
                                            if (credits.composer.isNotBlank()) composer = credits.composer
                                            if (credits.producer.isNotBlank()) producer = credits.producer
                                            if (credits.distributor.isNotBlank()) distributor = credits.distributor
                                            if (credits.isrc.isNotBlank()) isrc = credits.isrc
                                            if (credits.discNumber.isNotBlank()) discNoStr = credits.discNumber
                                            if (credits.copyright.isNotBlank()) copyright = credits.copyright
                                            if (credits.releaseDate.length >= 4 && yearStr.isBlank()) yearStr = credits.releaseDate.take(4)
                                            onlineMatches = results
                                            onlineStatus = if (results.isEmpty()) {
                                                "Filled studio credits from online databases"
                                            } else {
                                                "Found ${results.size} covers + filled studio credits"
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
                                            text = if (onlineSearching) "SEARCHING..." else "AUTO-FILL",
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
                                            .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                                            .bouncyClick {
                                                title = match.title
                                                artist = match.artist
                                                album = match.album
                                                genre = match.genre
                                                yearStr = match.year.toString()
                                                artUri = BounzeOnlineService.upgradeToMaxResArtwork(match.artworkUrl)
                                                onlineStatus = "Applied cover & metadata!"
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

                    SettingsGroupCard("Core Info & Cleaners", Color(0xFF7CD4FF)) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            NeoBrutalOptionPill(
                                label = "SWAP",
                                selected = false,
                                leadingIcon = Icons.Rounded.SwapHoriz,
                                onClick = {
                                    val oldTitle = title
                                    title = artist
                                    artist = oldTitle
                                }
                            )
                            NeoBrutalOptionPill(
                                label = "CLEAN TAGS",
                                selected = false,
                                leadingIcon = Icons.Rounded.AutoFixHigh,
                                onClick = {
                                    title = title
                                        .replace(Regex("""(?i)\s*[\[(]\s*(?:official\s*(?:music\s*)?(?:video|audio|lyric\s*video|visualizer|mv)|lyrics|audio|hd|4k|hq)\s*[\])]"""), "")
                                        .trim()
                                    artist = artist.replace(Regex("""(?i)\s*(?:-\s*topic|vevo)$"""), "").trim()
                                }
                            )
                            NeoBrutalOptionPill(
                                label = "TITLE CASE",
                                selected = false,
                                onClick = {
                                    title = title.lowercase(Locale.US).split(" ")
                                        .joinToString(" ") { w -> w.replaceFirstChar { it.uppercaseChar() } }
                                    artist = artist.lowercase(Locale.US).split(" ")
                                        .joinToString(" ") { w -> w.replaceFirstChar { it.uppercaseChar() } }
                                }
                            )
                        }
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

                    SettingsGroupCard("Credits & Label", Color(0xFFC7B8FF)) {
                        BrutalTagInputField(label = "COMPOSER", value = composer, onValueChange = { composer = it })
                        BrutalTagInputField(label = "PRODUCER", value = producer, onValueChange = { producer = it })
                        BrutalTagInputField(label = "LABEL / DISTRIBUTOR", value = distributor, onValueChange = { distributor = it })
                        BrutalTagInputField(label = "ISRC CODE", value = isrc, onValueChange = { isrc = it.uppercase(Locale.US) })
                        BrutalTagInputField(label = "COPYRIGHT", value = copyright, onValueChange = { copyright = it })
                    }

                    SettingsGroupCard("Rating, Mood & Notes", Color(0xFFFFD84D)) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "RATING ($rating/5)",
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
                                            .border(if (lit) 2.4.dp else 1.6.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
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
                            label = "MOOD TAGS",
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(tokens.palette.surface2)
                .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = if (singleLine) 11.dp else 10.dp),
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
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
            if (singleLine && value.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear $label",
                    tint = tokens.palette.inkMuted,
                    modifier = Modifier.size(16.dp).clickable { onValueChange("") }
                )
            }
        }
    }
}

// Full-bleed modal 4: quick jump palette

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
        -1 to "Now Playing & Lyrics",
        0 to "Library (Albums, Artists, Folders)",
        1 to "Equalizer & Study Timer",
        2 to "Search & Stream",
        3 to "Studio Hub & Themes"
    ).filter { query.isBlank() || it.second.contains(query, true) }

    BounzeFullBleedDialog(onDismissRequest = onDismiss) {
        OrngBackdrop(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize().imePadding()) {
                BrutalModalTopHeader(
                    title = "QUICK JUMP",
                    subtitle = "TRACKS · THEMES · TABS",
                    headerBg = Color(0xFFCCFF00),
                    onClose = onDismiss,
                    mascotMood = BounzyMood.SEARCH_DETECTIVE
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
                                    .border(2.4.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 14.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.Search, contentDescription = null, tint = tokens.palette.ink)
                                Box(modifier = Modifier.weight(1f)) {
                                    if (query.isEmpty()) {
                                        Text(
                                            text = "Search",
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
                        items((tabs).distinctBy { "tab_${it.first}" }, key = { "tab_${it.first}" }) { (idx, label) ->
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
                                        .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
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
                        items((matchingTracks).distinctBy { "trk_${it.id}" }, key = { "trk_${it.id}" }) { t ->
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
                                        .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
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
                        items((matchingThemes).distinctBy { "thm_${it.id}" }, key = { "thm_${it.id}" }) { thm ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(tokens.palette.surface)
                                    .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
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

// Full-bleed modal 5: lyrics source & manual search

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
                    subtitle = "10 LIVE SYNCED PROVIDERS",
                    headerBg = Color(0xFF7CD4FF),
                    onClose = onDismiss,
                    mascotMood = BounzyMood.SINGING_KARAOKE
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
                    SettingsGroupCard("Manual Query", Color(0xFFFFD84D)) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            NeoBrutalOptionPill(
                                label = "STRIP FEAT",
                                selected = false,
                                leadingIcon = Icons.Rounded.AutoFixHigh,
                                onClick = {
                                    customTitle = customTitle
                                        .replace(Regex("""(?i)\s*[\[(].*?[\])]"""), "")
                                        .replace(Regex("""(?i)\s+(?:feat\.?|ft\.?)\s+.*$"""), "")
                                        .trim()
                                    customArtist = customArtist
                                        .split(",", "&", "feat.", "ft.")
                                        .firstOrNull()
                                        ?.trim()
                                        .orEmpty()
                                }
                            )
                            NeoBrutalOptionPill(
                                label = "SWAP",
                                selected = false,
                                leadingIcon = Icons.Rounded.SwapHoriz,
                                onClick = {
                                    val t = customTitle
                                    customTitle = customArtist
                                    customArtist = t
                                }
                            )
                        }
                        BrutalTagInputField(label = "SONG TITLE", value = customTitle, onValueChange = { customTitle = it })
                        BrutalTagInputField(label = "ARTIST NAME", value = customArtist, onValueChange = { customArtist = it })
                    }

                    SettingsGroupCard("Lyrics Providers", Color(0xFFCCFF00)) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LyricsProvider.userVisibleProviders.forEach { prov ->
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
                            text = "SEARCH SYNCED LYRICS",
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

// Full-bleed modal 6: export WAV clip / ringtone trimmer (real waveform)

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

    val clipDurationSec = ((endMs - startMs).coerceAtLeast(0L)) / 1000.0
    val sr = track.sampleRateHz.coerceAtLeast(44_100)
    val bytesPerSample = (track.bitDepth.coerceIn(16, 32) / 8)
    val ch = track.channels.coerceIn(1, 2)
    val estWavMb = (clipDurationSec * sr * bytesPerSample * ch) / (1024.0 * 1024.0)

    BounzeFullBleedDialog(onDismissRequest = onDismiss) {
        OrngBackdrop(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                BrutalModalTopHeader(
                    title = "EXPORT WAV CLIP",
                    subtitle = "${track.title.uppercase(Locale.US)} · 24-BIT PCM",
                    headerBg = Color(0xFFFF9DE2),
                    onClose = onDismiss,
                    mascotMood = BounzyMood.CASSETTE_BOOGIE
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
                    SettingsGroupCard("Waveform Trimmer", Color(0xFFFFD84D)) {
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
                            OrngPillBadge(
                                text = "${formatDurationMs((endMs - startMs).coerceAtLeast(0L))} · ${String.format(Locale.US, "%.1f", estWavMb)}MB",
                                bgColor = Color(0xFFFFD84D),
                                contentColor = Color(0xFF111111),
                                useMono = true
                            )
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
                                label = "60s REMIX",
                                selected = false,
                                onClick = { endMs = minOf(safeDur, startMs + 60_000L) }
                            )
                            NeoBrutalOptionPill(
                                label = "FULL",
                                selected = startMs == 0L && endMs == safeDur,
                                onClick = { startMs = 0L; endMs = safeDur }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "START POINT",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = tokens.palette.inkMuted
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OrngPillBadge(
                                    text = "-0.5s",
                                    bgColor = tokens.palette.surface2,
                                    useMono = true,
                                    modifier = Modifier.clickable {
                                        startMs = (startMs - 500L).coerceAtLeast(0L)
                                    }
                                )
                                OrngPillBadge(
                                    text = "+0.5s",
                                    bgColor = tokens.palette.surface2,
                                    useMono = true,
                                    modifier = Modifier.clickable {
                                        startMs = (startMs + 500L).coerceAtMost((endMs - 1_000L).coerceAtLeast(0L))
                                    }
                                )
                            }
                        }
                        NeoBrutalSlider(
                            value = startMs.toFloat(),
                            onValueChange = { v ->
                                startMs = v.toLong().coerceIn(0L, (endMs - 1_000L).coerceAtLeast(0L))
                            },
                            valueRange = 0f..safeDur.toFloat(),
                            fillColor = Color(0xFFCCFF00)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "END POINT",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = tokens.palette.inkMuted
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OrngPillBadge(
                                    text = "-0.5s",
                                    bgColor = tokens.palette.surface2,
                                    useMono = true,
                                    modifier = Modifier.clickable {
                                        endMs = (endMs - 500L).coerceAtLeast((startMs + 1_000L).coerceAtMost(safeDur))
                                    }
                                )
                                OrngPillBadge(
                                    text = "+0.5s",
                                    bgColor = tokens.palette.surface2,
                                    useMono = true,
                                    modifier = Modifier.clickable {
                                        endMs = (endMs + 500L).coerceAtMost(safeDur)
                                    }
                                )
                            }
                        }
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
                                text = "EXPORT WAV CLIP",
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
fun isBounzeTabletLandscape(): Boolean {
    val cfg = androidx.compose.ui.platform.LocalConfiguration.current
    return cfg.screenWidthDp >= 600 && cfg.screenWidthDp > cfg.screenHeightDp
}
