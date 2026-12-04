package com.example.orng.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.PlaybackUiState
import com.example.orng.data.CustomThemeEntity
import com.example.orng.data.OrngSettingsState
import com.example.orng.data.WidgetLayoutEntity
import com.example.orng.widgets.BauhausGridWidgetReceiver
import com.example.orng.widgets.Boombox80sWidgetReceiver
import com.example.orng.widgets.BounzyMascotWidgetReceiver
import com.example.orng.widgets.CandyBentoWidgetReceiver
import com.example.orng.widgets.CassetteTapeWidgetReceiver
import com.example.orng.widgets.CdJewelCaseWidgetReceiver
import com.example.orng.widgets.CompactVinylWidgetReceiver
import com.example.orng.widgets.CompanionTimerWidgetReceiver
import com.example.orng.widgets.Coverflow3dWidgetReceiver
import com.example.orng.widgets.CrtMonitorWidgetReceiver
import com.example.orng.widgets.DualDjDeckWidgetReceiver
import com.example.orng.widgets.FrostedPillWidgetReceiver
import com.example.orng.widgets.HandheldDmgWidgetReceiver
import com.example.orng.widgets.IpodClassicWidgetReceiver
import com.example.orng.widgets.IpodMediumWidgetReceiver
import com.example.orng.widgets.KaraokeStageWidgetReceiver
import com.example.orng.widgets.LyricPosterWidgetReceiver
import com.example.orng.widgets.LyricsWidgetReceiver
import com.example.orng.widgets.MiniBookshelfWidgetReceiver
import com.example.orng.widgets.MiniDiscDeckWidgetReceiver
import com.example.orng.widgets.MpcDrumPadWidgetReceiver
import com.example.orng.widgets.NeonJukeboxWidgetReceiver
import com.example.orng.widgets.NowPlayingWidgetReceiver
import com.example.orng.widgets.PhotocardHoloWidgetReceiver
import com.example.orng.widgets.PolaroidCardWidgetReceiver
import com.example.orng.widgets.ReelToReelWidgetReceiver
import com.example.orng.widgets.RetroFmRadioWidgetReceiver
import com.example.orng.widgets.RisoPrintWidgetReceiver
import com.example.orng.widgets.SpectrumBarsWidgetReceiver
import com.example.orng.widgets.StudioDeckProWidgetReceiver
import com.example.orng.widgets.SwissPosterWidgetReceiver
import com.example.orng.widgets.TechTelemetryWidgetReceiver
import com.example.orng.widgets.VinylRecordWidgetReceiver
import com.example.orng.widgets.VuConsoleWidgetReceiver
import com.example.orng.widgets.WalkmanDeckWidgetReceiver
import com.example.orng.widgets.WidgetSyncManager
import com.example.orng.widgets.Y2kWindowWidgetReceiver
import com.example.ui.theme.AlbumArtPastelExtractor
import com.example.ui.theme.BorderStyle
import com.example.ui.theme.ChromeStyle
import com.example.ui.theme.DecorativeOverlay
import com.example.ui.theme.FontPairing
import com.example.ui.theme.LocalOrngTokens
import com.example.ui.theme.OrngFonts
import com.example.ui.theme.OrngThemePalette
import com.example.ui.theme.OrngThemes
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

private data class HomeWidgetSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val gridSize: String,
    val category: String,
    val badgeColor: Color
)

private val homeWidgetSpecs = listOf(
    HomeWidgetSpec("NOW_PLAYING", "Cream Pill Deck", "Lilac neo-brutal card + hard shadow", "4x2", "PLAYERS", Color(0xFFCBB6FF)),
    HomeWidgetSpec("STUDIO_DECK_PRO", "Studio Deck Pro", "Album cover + progress rail + transport", "4x2", "PLAYERS", Color(0xFFCCFF00)),
    HomeWidgetSpec("IPOD_CLASSIC", "iPod Classic", "Anodized aluminum 3x4 LCD + Click Wheel", "3x4", "RETRO", Color(0xFFDCEBF7)),
    HomeWidgetSpec("IPOD_MEDIUM", "iPod Classic Wide", "Horizontal aluminum LCD + Click Wheel", "4x2", "RETRO", Color(0xFFE7E2F7)),
    HomeWidgetSpec("VINYL_RECORD", "Turntable Vinyl", "Glossy 33 RPM disc + tonearm", "4x2", "RETRO", Color(0xFFFFB5A7)),
    HomeWidgetSpec("COMPACT_VINYL", "Square Vinyl Mini", "Compact pocket vinyl sleeve", "2x2", "RETRO", Color(0xFFFFD6EC)),
    HomeWidgetSpec("CASSETTE_TAPE", "Cassette J-Card", "Dual spool tape shell + track label", "4x2", "RETRO", Color(0xFFFFB58A)),
    HomeWidgetSpec("CD_JEWEL_CASE", "CD Jewel Discman", "Transparent jewel case + spinning disc", "4x2", "RETRO", Color(0xFFC7B8FF)),
    HomeWidgetSpec("WALKMAN_DECK", "Retro Walkman TPS", "Cobalt tape window + live reels", "4x2", "RETRO", Color(0xFF7CD4FF)),
    HomeWidgetSpec("MINIDISC_DECK", "Hi-Res MiniDisc", "Optical MD shutter + ATRAC badge", "4x2", "RETRO", Color(0xFF5EEAD4)),
    HomeWidgetSpec("HANDHELD_DMG", "Handheld 8-Bit LCD", "Dot-matrix olive LCD + red power LED", "4x2", "RETRO", Color(0xFF9BBC0F)),
    HomeWidgetSpec("REEL_TO_REEL", "Reel-to-Reel Tape", "Dual spinning studio aluminum reels", "4x2", "RETRO", Color(0xFF7CD4FF)),
    HomeWidgetSpec("BOOMBOX_80S", "80s Stereo Boombox", "Twin bass woofers + acid lime cones", "4x2", "RETRO", Color(0xFFFF85C8)),
    HomeWidgetSpec("RETRO_FM_RADIO", "Retro FM Radio", "Warm walnut cabinet + glowing needle", "4x2", "RETRO", Color(0xFFFF9F68)),
    HomeWidgetSpec("VU_CONSOLE", "Analog VU Console", "Twin backlit studio VU needle meters", "4x2", "RETRO", Color(0xFFFFD84D)),
    HomeWidgetSpec("MPC_DRUM_PAD", "MPC Drum Pad", "8 lit rubber beat pads + blue LCD", "4x2", "RETRO", Color(0xFFC7B8FF)),
    HomeWidgetSpec("DUAL_DJ_DECK", "Dual DJ Deck", "Twin turntables + center crossfader", "4x2", "RETRO", Color(0xFF00E5FF)),
    HomeWidgetSpec("CRT_MONITOR", "CRT Phosphor Scope", "Glowing green phosphor waveform CRT", "4x2", "RETRO", Color(0xFF4BE3B0)),
    HomeWidgetSpec("NEON_JUKEBOX", "Neon Jukebox", "45 RPM neon arch + circular art", "4x2", "RETRO", Color(0xFFFF4D8D)),
    HomeWidgetSpec("SWISS_POSTER", "Swiss Poster Deck", "Editorial Neo-Brutal press layout", "4x2", "PLAYERS", Color(0xFFCCFF00)),
    HomeWidgetSpec("BAUHAUS_GRID", "Bauhaus Kinetic Grid", "Asymmetric constructivist blocks", "4x2", "PLAYERS", Color(0xFF2563EB)),
    HomeWidgetSpec("RISO_PRINT", "Riso Halftone Zine", "2-ink off-register screenprint card", "4x2", "PLAYERS", Color(0xFFFF48B0)),
    HomeWidgetSpec("COVERFLOW_3D", "Vinyl Coverflow 3D", "Layered sleeves + peeking vinyl", "4x2", "PLAYERS", Color(0xFF93C5FD)),
    HomeWidgetSpec("POLAROID_CARD", "Polaroid Snapshot", "Classic instant print square frame", "2x2", "PLAYERS", Color(0xFFFCFBF7)),
    HomeWidgetSpec("PHOTOCARD_HOLO", "Holo Photocard", "Iridescent foil collectible sleeve", "2x2", "PLAYERS", Color(0xFFFF9DE2)),
    HomeWidgetSpec("BOUNZY_MASCOT", "Bounzy Mascot Deck", "Live Bounzy cartoon mascot + controls", "4x2", "PLAYERS", Color(0xFFCCFF00)),
    HomeWidgetSpec("FROSTED_PILL", "Frosted Glass Pill", "Translucent dark glass studio pill", "4x2", "PLAYERS", Color(0xFF7CD4FF)),
    HomeWidgetSpec("SPECTRUM_BARS", "Live Spectrum Dock", "12-bar EQ + codec readout + controls", "4x2", "PLAYERS", Color(0xFF7CD4FF)),
    HomeWidgetSpec("Y2K_WINDOW", "Y2K Pop-Up Window", "Lilac III/_[]X chrome + pink bar", "4x2", "PLAYERS", Color(0xFFCBAEE9)),
    HomeWidgetSpec("TECH_TELEMETRY", "Sector Tech HUD", "Obsidian telemetry + signal lime", "4x2", "PLAYERS", Color(0xFFD6FF33)),
    HomeWidgetSpec("CANDY_BENTO", "Acid Lime Bento", "Split lavender & acid lime tiles", "4x2", "PLAYERS", Color(0xFFCCFF00)),
    HomeWidgetSpec("LIVE_LYRICS", "Live Synced Lyrics", "Real-time highlighted lyric card", "4x2", "LYRICS", Color(0xFFFFE14D)),
    HomeWidgetSpec("KARAOKE_STAGE", "Karaoke Lyric Stage", "Dual spotlight karaoke lyric deck", "4x2", "LYRICS", Color(0xFFFF9DE2)),
    HomeWidgetSpec("LYRIC_POSTER", "Zine Lyric Poster", "Bold quote stamp + artist signoff", "4x2", "LYRICS", Color(0xFFFF9DE2)),
    HomeWidgetSpec("COMPANION_TIMER", "Study Focus Timer", "Precision study clock + instant toggle", "4x2", "UTILITY", Color(0xFF8BE28B)),
    HomeWidgetSpec("MINI_BOOKSHELF", "Album Bookshelf", "4 numbered spines for quick-play", "4x2", "UTILITY", Color(0xFFFFB86C))
)

/**
 * Concise, crisp font descriptions so nothing is ever cut off or truncated on small screens.
 */
private fun shortFontDescription(pairing: FontPairing): String = when (pairing.id) {
    "auto_theme" -> "Matches active theme"
    "brodish_grotesk" -> "Bold neo-grotesk"
    "brutalisme_tech" -> "Sharp tech display"
    "lexend_mega" -> "Wide brutalist sans"
    "archivo_black" -> "Heavy poster block"
    "unbounded" -> "Modern wide geometric"
    "bebas_neue" -> "Tall condensed display"
    "space_mono" -> "Crisp studio mono"
    else -> pairing.subtitle.take(24)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeAndWidgetStudioScreen(
    settings: OrngSettingsState,
    customThemes: List<CustomThemeEntity>,
    widgetLayouts: List<WidgetLayoutEntity>,
    playback: PlaybackUiState,
    activeLyricLine: String,
    companionBuddyId: String,
    coins: Int,
    onSelectTheme: (String) -> Unit,
    onSaveCustomTheme: (
        name: String,
        isDark: Boolean,
        bgHex: String,
        surfaceHex: String,
        inkHex: String,
        accentHex: String,
        accent2Hex: String,
        cornerRadiusDp: Float,
        borderStyle: BorderStyle,
        overlay: DecorativeOverlay
    ) -> Unit,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit,
    onImportTtBluescreensFont: () -> Unit,
    onSaveWidgetLayout: (WidgetLayoutEntity) -> Unit,
    onShowToast: (String) -> Unit,
    initialSection: String = "THEMES"
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    var section by remember(initialSection) { mutableStateOf(initialSection) }
    var themeCategory by remember { mutableStateOf("ALL") }
    var themeSearch by remember { mutableStateOf("") }
    var showBuilderDialog by remember { mutableStateOf(false) }

    val hasImportedTt = remember(settings.fontPairingId) { OrngFonts.hasImportedTtFont(context) }

    val filteredThemes = remember(themeCategory, themeSearch) {
        val base = when (themeCategory) {
            "NEOBRUTAL" -> OrngThemes.allBuiltIn.filter {
                it.id in setOf(
                    "brain_orely_grid", "brodish_cream_poster", "split_pink_brutal",
                    "acid_lime_brutal", "brutalism_fest", "apricot_analytics_brutal",
                    "moon_drop_cream_brutal", "newsprint_zine_brutal", "structure_cobalt_brutal",
                    "dark_elements_brutal", "bubblegum_comic_zine", "student_grid_desk",
                    "lavender_lime_brutal", "lilac_cream_neobrutal", "diner_alien_fries",
                    "handdrawn_brutal_windows", "worly_mascot_violet", "midnight_editorial_lime"
                )
            }
            "Y2K_TECH" -> OrngThemes.allBuiltIn.filter {
                it.id in setOf(
                    "y2k_popup_window", "sector_tech_brutal", "handdrawn_brutal_windows",
                    "plushie_bow_coverflow", "vinyl_espresso_desk", "midnight_editorial_lime",
                    "dark_elements_brutal", "structure_cobalt_brutal"
                )
            }
            "IOS_HIFI" -> OrngThemes.allBuiltIn.filter {
                it.id in setOf(
                    "poweramp_dark_pro", "apple_liquid_glass", "apple_ios_light_frost",
                    "lavender_milk", "matcha_latte", "peach_sorbet", "sky_soda"
                )
            }
            "GAMES" -> OrngThemes.allBuiltIn.filter {
                it.id.startsWith("game_") || it.id == "diner_alien_fries"
            }
            "DARK" -> OrngThemes.allBuiltIn.filter { it.isDark }
            "LIGHT" -> OrngThemes.allBuiltIn.filter { !it.isDark }
            else -> OrngThemes.allBuiltIn
        }
        val q = themeSearch.trim().lowercase(Locale.US)
        if (q.isEmpty()) base
        else base.filter {
            it.name.lowercase(Locale.US).contains(q) || it.subtitle.lowercase(Locale.US).contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().brutalElasticOverscroll(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 164.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "BOUNZE STUDIO",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = tokens.palette.ink
                    )
                    Text(
                        text = "Active: ${tokens.palette.name}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                        color = tokens.palette.inkMuted
                    )
                }
                OrngPillBadge(
                    text = "${OrngThemes.allBuiltIn.size} Themes",
                    bgColor = tokens.palette.cardHighlight,
                    contentColor = Color(0xFF141218),
                    useMono = true
                )
            }
        }

        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NeoBrutalOptionPill(
                    label = "Themes",
                    selected = section == "THEMES",
                    onClick = { section = "THEMES" },
                    modifier = Modifier.testTag("studio_tab_themes")
                )
                NeoBrutalOptionPill(
                    label = "Neo-Brutal Fonts",
                    selected = section == "FONTS",
                    onClick = { section = "FONTS" },
                    modifier = Modifier.testTag("studio_tab_fonts")
                )
                NeoBrutalOptionPill(
                    label = "Widgets (${homeWidgetSpecs.size})",
                    selected = section == "WIDGETS",
                    onClick = { section = "WIDGETS" },
                    modifier = Modifier.testTag("studio_tab_widgets")
                )
            }
        }

        when (section) {
            "THEMES" -> {
                item {
                    LiveThemePreviewStage(
                        palette = tokens.palette,
                        trackTitle = playback.currentTrack?.title ?: "No track loaded",
                        trackArtist = playback.currentTrack?.artist ?: "Import audio to preview",
                        isAudioPlaying = playback.isPlaying
                    )
                }

                item {
                    NeoBrutal3DCard(
                        faceColor = tokens.palette.surface,
                        extrudeColor = tokens.palette.cardHighlight
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "PAPER & GRID BACKDROPS",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = tokens.palette.ink
                                )
                                OrngPillBadge(
                                    text = settings.paperBackdropStyle.replace('_', ' '),
                                    useMono = true,
                                    bgColor = tokens.palette.cardHighlight
                                )
                            }
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    "GRAPH_GRID" to "Graph Squares",
                                    "SQUARES_CHECKER" to "Brutal Squares",
                                    "BRUTAL_TILES" to "Pattern Tiles",
                                    "DOT_MATRIX" to "Dot Matrix",
                                    "NOTEBOOK_RULED" to "Notebook Paper",
                                    "VINTAGE_NEWSPRINT" to "Newsprint Zine",
                                    "TECH_WIREFRAME" to "Tech Wireframe",
                                    "CROSSHATCH_BLUEPRINT" to "Crosshatch",
                                    "ISOMETRIC_GRID" to "Isometric",
                                    "CRT_SCANLINES" to "CRT Scanlines",
                                    "SWISS_COLUMNS" to "Swiss Grid",
                                    "FLAT_BOLD" to "Flat Bold"
                                ).forEach { (id, lbl) ->
                                    NeoBrutalOptionPill(
                                        label = lbl,
                                        selected = settings.paperBackdropStyle == id,
                                        onClick = {
                                            onUpdateSettings {
                                                it.copy(
                                                    paperBackdropStyle = id,
                                                    gridPaperEnabled = id != "FLAT_BOLD"
                                                )
                                            }
                                        },
                                        modifier = Modifier.testTag("backdrop_$id")
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.palette.surface)
                            .border(2.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = tokens.palette.ink, modifier = Modifier.size(18.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (themeSearch.isEmpty()) {
                                Text("Search themes...", style = MaterialTheme.typography.bodySmall, color = tokens.palette.inkMuted)
                            }
                            BasicTextField(
                                value = themeSearch,
                                onValueChange = { themeSearch = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = tokens.palette.ink, fontWeight = FontWeight.Bold),
                                cursorBrush = SolidColor(tokens.palette.accent),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (themeSearch.isNotEmpty()) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = tokens.palette.ink, modifier = Modifier.size(16.dp).clickable { themeSearch = "" })
                        }
                    }
                }

                item {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val cats = listOf(
                            "ALL" to "All (${OrngThemes.allBuiltIn.size})",
                            "NEOBRUTAL" to "Neo-Brutal",
                            "Y2K_TECH" to "Y2K & Tech",
                            "IOS_HIFI" to "iOS & Hi-Fi",
                            "GAMES" to "Retro Game",
                            "DARK" to "Dark",
                            "LIGHT" to "Light"
                        )
                        items(cats, key = { it.first }) { (id, lbl) ->
                            NeoBrutalOptionPill(
                                label = lbl,
                                selected = themeCategory == id,
                                onClick = { themeCategory = id }
                            )
                        }
                    }
                }

                val moodRows = filteredThemes.chunked(2)
                items(moodRows.size, key = { "mrow_${themeCategory}_${themeSearch}_$it" }) { rIdx ->
                    val pair = moodRows[rIdx]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { theme ->
                            ThemeMoodboardTile(
                                palette = theme,
                                isSelected = settings.activeThemeId == theme.id,
                                onClick = { onSelectTheme(theme.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }

                if (customThemes.isNotEmpty()) {
                    item {
                        Text(
                            "YOUR CUSTOM PALETTES",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                            color = tokens.palette.ink
                        )
                    }
                    val customRows = customThemes.chunked(2)
                    items(customRows.size, key = { "crow_$it" }) { rIdx ->
                        val pair = customRows[rIdx]
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            pair.forEach { custom ->
                                val preview = OrngThemePalette(
                                    id = custom.id,
                                    name = custom.name,
                                    subtitle = "Custom palette",
                                    isDark = custom.isDark,
                                    bg = AlbumArtPastelExtractor.hexToColor(custom.bgHex, OrngThemes.AcidLimeBrutal.bg),
                                    surface = AlbumArtPastelExtractor.hexToColor(custom.surfaceHex, OrngThemes.AcidLimeBrutal.surface),
                                    surface2 = AlbumArtPastelExtractor.hexToColor(custom.surface2Hex, OrngThemes.AcidLimeBrutal.surface2),
                                    ink = AlbumArtPastelExtractor.hexToColor(custom.inkHex, OrngThemes.AcidLimeBrutal.ink),
                                    inkMuted = AlbumArtPastelExtractor.hexToColor(custom.inkHex, OrngThemes.AcidLimeBrutal.ink).copy(alpha = 0.65f),
                                    accent = AlbumArtPastelExtractor.hexToColor(custom.accentHex, OrngThemes.AcidLimeBrutal.accent),
                                    accent2 = AlbumArtPastelExtractor.hexToColor(custom.accent2Hex, OrngThemes.AcidLimeBrutal.accent2),
                                    onAccent = Color.White,
                                    cornerRadiusDp = custom.cornerRadiusDp
                                )
                                ThemeMoodboardTile(
                                    palette = preview,
                                    isSelected = settings.activeThemeId == custom.id,
                                    onClick = { onSelectTheme(custom.id) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }

                item {
                    OrngCard(windowTitle = "THEME ENGINE CONTROLS") {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                "Global Chrome, Borders & Accents",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                color = tokens.palette.ink
                            )
                            Text("Surface Chrome Style", style = MaterialTheme.typography.labelLarge, color = tokens.palette.ink)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    "auto" to "Theme Default",
                                    ChromeStyle.NEOBRUTAL_CANDY.id to "Candy Brutal",
                                    ChromeStyle.NEOBRUTAL_WINDOW.id to "Y2K Pop-Up OS",
                                    ChromeStyle.IOS_LIQUID_GLASS.id to "iOS Liquid Glass",
                                    ChromeStyle.POWERAMP_PRO.id to "Obsidian Hi-Fi"
                                ).forEach { (id, label) ->
                                    NeoBrutalOptionPill(
                                        label = label,
                                        selected = settings.chromeStyleOverrideId == id,
                                        onClick = { onUpdateSettings { it.copy(chromeStyleOverrideId = id) } }
                                    )
                                }
                            }

                            val borderVal = if (settings.borderThicknessOverrideDp < 0f) tokens.borderWidth.value else settings.borderThicknessOverrideDp
                            Text(
                                "Ink Border Thickness: ${String.format(Locale.US, "%.1f", borderVal)} dp",
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.palette.ink
                            )
                            NeoBrutalSlider(
                                value = borderVal.coerceIn(0f, 4f),
                                onValueChange = { v -> onUpdateSettings { it.copy(borderThicknessOverrideDp = v) } },
                                valueRange = 0f..4f
                            )

                            val shadowVal = if (settings.shadowOffsetOverrideDp < 0f) tokens.palette.shadowOffsetDp else settings.shadowOffsetOverrideDp
                            Text(
                                "Hard Brutal Shadow Depth: ${String.format(Locale.US, "%.1f", shadowVal)} dp",
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.palette.ink
                            )
                            NeoBrutalSlider(
                                value = shadowVal.coerceIn(0f, 6f),
                                onValueChange = { v -> onUpdateSettings { it.copy(shadowOffsetOverrideDp = v) } },
                                valueRange = 0f..6f
                            )

                            Text("Accent Color Override", style = MaterialTheme.typography.labelMedium, color = tokens.palette.ink)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    "" to "Auto",
                                    "#CCFF00" to "Acid Lime",
                                    "#C9B5FF" to "Lavender",
                                    "#FF6B57" to "Hot Coral",
                                    "#3300FF" to "Cobalt",
                                    "#FF3B5C" to "iOS Red",
                                    "#FF9DE2" to "Bubblegum",
                                    "#FFE14D" to "Sunny"
                                ).forEach { (hex, lbl) ->
                                    val selected = settings.customAccentHex.equals(hex, ignoreCase = true)
                                    val dotColor = if (hex.isBlank()) tokens.palette.accent else AlbumArtPastelExtractor.hexToColor(hex, tokens.palette.accent)
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(if (selected) tokens.palette.cardHighlight else tokens.palette.surface2)
                                            .border(if (selected) 2.2.dp else 1.4.dp, tokens.palette.ink, RoundedCornerShape(50))
                                            .bouncyClick { onUpdateSettings { it.copy(customAccentHex = hex) } }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(Modifier.size(12.dp).clip(CircleShape).background(dotColor).border(1.dp, tokens.palette.ink, CircleShape))
                                        Text(lbl, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink)
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    OrngCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                "DYNAMIC TINT & CUSTOM PALETTE",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                color = tokens.palette.ink
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Album-Art Pastel Extractor", style = MaterialTheme.typography.bodyMedium, color = tokens.palette.ink)
                                    Text("Dynamically tint accents from the active track", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                                }
                                NeoBrutalSwitch(
                                    checked = settings.albumArtTintEnabled,
                                    onCheckedChange = { on -> onUpdateSettings { it.copy(albumArtTintEnabled = on) } },
                                    modifier = Modifier.testTag("toggle_art_tint")
                                )
                            }
                            BrutalMechanicalButton(
                                onClick = { showBuilderDialog = true },
                                containerColor = Color(0xFFCCFF00),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("open_custom_theme_builder")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = Color(0xFF111111))
                                    Text(
                                        text = "OPEN CUSTOM THEME STUDIO",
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

            "FONTS" -> {
                item {
                    OrngCard(windowTitle = "NEO-BRUTAL TYPEFOUNDRY") {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                "Curated Neo-Brutalist Fonts",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                color = tokens.palette.ink
                            )
                            Text(
                                text = "Bold display & studio mono typefaces.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.palette.inkMuted
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(tokens.palette.surface2)
                                    .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Auto-Match Font", style = MaterialTheme.typography.labelLarge, color = tokens.palette.ink)
                                    Text("Pairs font with active theme", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                                }
                                NeoBrutalSwitch(
                                    checked = settings.autoThemeFont,
                                    onCheckedChange = { on ->
                                        onUpdateSettings {
                                            it.copy(
                                                autoThemeFont = on,
                                                fontPairingId = if (on) FontPairing.AUTO_THEME.id else OrngFonts.resolveAutoPairingForTheme(it.activeThemeId).id
                                            )
                                        }
                                    }
                                )
                            }
                            FontPairing.neoBrutalCurated.forEach { pairing ->
                                val selected = if (pairing == FontPairing.AUTO_THEME) {
                                    settings.autoThemeFont || settings.fontPairingId == pairing.id
                                } else {
                                    !settings.autoThemeFont && settings.fontPairingId == pairing.id
                                }
                                val previewPairing = if (pairing == FontPairing.AUTO_THEME) {
                                    OrngFonts.resolveAutoPairingForTheme(settings.activeThemeId)
                                } else pairing
                                val sampleDisplay = remember(previewPairing, hasImportedTt) {
                                    OrngFonts.loadDisplayFont(context, previewPairing)
                                }
                                val sampleBody = remember(previewPairing) { OrngFonts.bodyFontFor(previewPairing) }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (selected) tokens.palette.cardHighlight else tokens.palette.surface2)
                                        .border(
                                            width = if (selected) 2.4.dp else 1.4.dp,
                                            color = tokens.palette.ink,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .bouncyClick {
                                            onUpdateSettings {
                                                it.copy(
                                                    fontPairingId = pairing.id,
                                                    autoThemeFont = (pairing == FontPairing.AUTO_THEME)
                                                )
                                            }
                                        }
                                        .padding(12.dp)
                                ) {
                                    val rowInk = if (selected) {
                                        com.example.ui.theme.AlbumArtPastelExtractor.ensureReadableInk(
                                            Color(0xFF141218),
                                            tokens.palette.cardHighlight
                                        )
                                    } else {
                                        tokens.palette.ink
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = pairing.label,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontFamily = sampleDisplay,
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 17.sp
                                                ),
                                                color = rowInk,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = shortFontDescription(pairing),
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = sampleBody),
                                                color = rowInk.copy(alpha = 0.80f),
                                                maxLines = 1
                                            )
                                        }
                                        if (selected) {
                                            Icon(Icons.Rounded.Check, contentDescription = "Selected font", tint = rowInk)
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(4.dp))
                            Text("Custom Local Font (.ttf / .otf)", style = MaterialTheme.typography.titleMedium, color = tokens.palette.ink)
                            OutlinedButton(
                                onClick = onImportTtBluescreensFont,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("import_tt_bluescreens_button")
                            ) {
                                Icon(Icons.Rounded.FontDownload, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(if (hasImportedTt) "Replace Imported Font File" else "Import Local .ttf / .otf Font")
                            }

                            Text("UI Text Scale", style = MaterialTheme.typography.titleMedium, color = tokens.palette.ink)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(0.9f to "90%", 1.0f to "100%", 1.1f to "110%", 1.25f to "125%").forEach { (scale, label) ->
                                    NeoBrutalOptionPill(
                                        label = label,
                                        selected = abs(settings.fontScale - scale) < 0.03f,
                                        onClick = { onUpdateSettings { it.copy(fontScale = scale) } }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            "WIDGETS" -> {
                item {
                    WidgetStudioSection(
                        settings = settings,
                        playback = playback,
                        activeLyricLine = activeLyricLine,
                        savedLayouts = widgetLayouts,
                        onSaveLayout = onSaveWidgetLayout,
                        onPinWidget = { widgetType ->
                            pinAndroidGlanceWidget(context, widgetType, onShowToast)
                        },
                        onShowToast = onShowToast
                    )
                }
            }
        }
    }

    if (showBuilderDialog) {
        CustomThemeBuilderFullScreen(
            onDismiss = { showBuilderDialog = false },
            onSave = { name, isDark, bg, surf, ink, acc, acc2, radius, border, overlay ->
                onSaveCustomTheme(name, isDark, bg, surf, ink, acc, acc2, radius, border, overlay)
                showBuilderDialog = false
            }
        )
    }
}

@Composable
private fun LiveThemePreviewStage(
    palette: OrngThemePalette,
    trackTitle: String,
    trackArtist: String,
    isAudioPlaying: Boolean
) {
    val tokens = LocalOrngTokens.current
    var previewPlaying by remember(isAudioPlaying) { mutableStateOf(isAudioPlaying) }
    val inf = rememberInfiniteTransition(label = "preview_stage")
    val spinDeg by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4800, easing = LinearEasing), RepeatMode.Restart),
        label = "preview_spin"
    )
    val stageInk = AlbumArtPastelExtractor.ensureReadableInk(palette.ink, palette.surface)

    OrngCard(containerColor = palette.surface) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                    Text(
                        text = "LIVE STAGE · ${palette.name}",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = stageInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OrngPillBadge(text = if (palette.isDark) "Dark" else "Light", bgColor = palette.accent2)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(palette.bg, palette.surface2)))
                    .border(2.dp, palette.borderColor, RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .graphicsLayer { rotationZ = if (previewPlaying) spinDeg else 0f }
                        .clip(CircleShape)
                        .background(palette.ink)
                        .border(2.dp, palette.accent2, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(palette.accent)
                            .border(2.dp, palette.surface, CircleShape)
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = trackTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                        color = AlbumArtPastelExtractor.ensureReadableInk(palette.ink, palette.bg),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = trackArtist,
                        style = MaterialTheme.typography.labelSmall,
                        color = AlbumArtPastelExtractor.ensureReadableInk(palette.ink, palette.bg).copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(palette.ink.copy(alpha = 0.16f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.58f)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(palette.accent)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(palette.accent)
                        .border(2.dp, palette.borderColor, CircleShape)
                        .bouncyClick { previewPlaying = !previewPlaying },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (previewPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (previewPlaying) "Pause preview" else "Play preview",
                        tint = palette.onAccent
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeMoodboardTile(
    palette: OrngThemePalette,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val shape = RoundedCornerShape(palette.cornerRadiusDp.dp)
    val shadowDp = if (palette.shadowOffsetDp > 0f || isSelected) 4.dp else 2.dp
    val tileInk = AlbumArtPastelExtractor.ensureReadableInk(palette.ink, palette.surface)

    Box(
        modifier = modifier
            .padding(end = shadowDp, bottom = shadowDp)
            .bouncyClick { onClick() }
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowDp, y = shadowDp)
                .background(palette.ink.copy(alpha = 0.92f), shape)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(palette.surface)
                .border(
                    width = if (isSelected) 2.5.dp else 1.8.dp,
                    color = if (isSelected) palette.accent else palette.borderColor,
                    shape = shape
                )
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.bg)
                    .border(1.4.dp, palette.ink.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                    .padding(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(16.dp).clip(CircleShape).background(palette.accent).border(1.2.dp, palette.ink, CircleShape))
                        Box(Modifier.size(16.dp).clip(CircleShape).background(palette.accent2).border(1.2.dp, palette.ink, CircleShape))
                        Box(Modifier.size(16.dp).clip(CircleShape).background(palette.cardHighlight).border(1.2.dp, palette.ink, CircleShape))
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.surface)
                            .border(1.2.dp, palette.borderColor, RoundedCornerShape(50))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (palette.isDark) "DARK" else "LIGHT",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = palette.ink
                        )
                    }
                }
            }

            Text(
                text = palette.name,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                color = tileInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = palette.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = tileInk.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            OrngPillBadge(
                text = if (isSelected) "ACTIVE" else "APPLY",
                bgColor = if (isSelected) palette.accent else palette.cardHighlight,
                contentColor = if (isSelected) palette.onAccent else Color(0xFF141218),
                useMono = true
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WidgetStudioSection(
    settings: OrngSettingsState,
    playback: PlaybackUiState,
    activeLyricLine: String,
    savedLayouts: List<WidgetLayoutEntity>,
    onSaveLayout: (WidgetLayoutEntity) -> Unit,
    onPinWidget: (String) -> Unit,
    onShowToast: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedWidgetId by remember { mutableStateOf("NOW_PLAYING") }
    var widgetFilter by remember { mutableStateOf("ALL") }
    var transparency by remember { mutableFloatStateOf(WidgetSyncManager.getSavedOpacity(context)) }
    var cornerDp by remember { mutableFloatStateOf(WidgetSyncManager.getSavedCornerDp(context)) }
    var showBadge by remember { mutableStateOf(WidgetSyncManager.getSavedShowBadge(context)) }
    var presetName by remember { mutableStateOf("My Desk Widget") }

    val selectedSpec = homeWidgetSpecs.firstOrNull { it.id == selectedWidgetId } ?: homeWidgetSpecs.first()
    val filteredSpecs = remember(widgetFilter) {
        if (widgetFilter == "ALL") homeWidgetSpecs else homeWidgetSpecs.filter { it.category == widgetFilter }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OrngCard(windowTitle = "HOME SCREEN WIDGET STUDIO · ${homeWidgetSpecs.size} DECKS") {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedSpec.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                            color = tokens.palette.ink
                        )
                        Text(
                            text = "${selectedSpec.gridSize} · ${selectedSpec.subtitle}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.palette.inkMuted
                        )
                    }
                    OrngPillBadge(
                        text = selectedSpec.gridSize,
                        bgColor = selectedSpec.badgeColor,
                        contentColor = Color(0xFF141218),
                        useMono = true
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(tokens.palette.surface2)
                        .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    WidgetLivePreviewCard(
                        widgetId = selectedWidgetId,
                        playback = playback,
                        activeLyricLine = activeLyricLine,
                        opacity = transparency,
                        cornerDp = cornerDp,
                        showBadge = showBadge
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Widget Opacity", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.inkMuted)
                    OrngPillBadge(text = "${(transparency * 100).toInt()}%", bgColor = Color(0xFF7CD4FF), contentColor = Color(0xFF111111), useMono = true)
                }
                NeoBrutalSlider(value = transparency, onValueChange = { transparency = it }, valueRange = 0.60f..1f)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Corner Radius", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.inkMuted)
                    OrngPillBadge(text = "${cornerDp.toInt()} DP", bgColor = Color(0xFFFFD84D), contentColor = Color(0xFF111111), useMono = true)
                }
                NeoBrutalSlider(value = cornerDp, onValueChange = { cornerDp = it }, valueRange = 8f..28f)

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Show Hi-Res Format Badge", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink)
                    NeoBrutalSwitch(checked = showBadge, onCheckedChange = { showBadge = it })
                }

                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it },
                    label = { Text("Widget Preset Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    BrutalMechanicalButton(
                        onClick = {
                            scope.launch {
                                WidgetSyncManager.updateStyleAndRefreshAll(context, transparency, cornerDp, showBadge)
                            }
                            onSaveLayout(
                                WidgetLayoutEntity(
                                    id = "w_${UUID.randomUUID().toString().take(8)}",
                                    name = presetName.ifBlank { selectedSpec.title },
                                    widgetType = selectedWidgetId,
                                    sizePreset = selectedSpec.gridSize,
                                    themeId = settings.activeThemeId,
                                    opacity = transparency,
                                    cornerRadiusDp = cornerDp,
                                    showTechBadge = showBadge,
                                    showLyricsLine = true
                                )
                            )
                            onShowToast("Synced style to all pinned Home Widgets")
                        },
                        containerColor = Color(0xFF7CD4FF),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 11.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Rounded.Save, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                            Text("SAVE & SYNC", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                        }
                    }
                    BrutalMechanicalButton(
                        onClick = {
                            scope.launch {
                                WidgetSyncManager.updateStyleAndRefreshAll(context, transparency, cornerDp, showBadge)
                            }
                            onPinWidget(selectedWidgetId)
                        },
                        containerColor = Color(0xFFCCFF00),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pin_widget_button"),
                        contentPadding = PaddingValues(vertical = 11.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Rounded.PushPin, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                            Text("PIN TO HOME", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ALL ${homeWidgetSpecs.size} HOME SCREEN WIDGETS",
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                color = tokens.palette.ink
            )
            NeoBrutalOptionPill(
                label = "SYNC ALL",
                selected = false,
                leadingIcon = Icons.Rounded.Refresh,
                onClick = {
                    scope.launch {
                        WidgetSyncManager.updateStyleAndRefreshAll(context, transparency, cornerDp, showBadge)
                        onShowToast("Refreshed all home screen widgets!")
                    }
                }
            )
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(listOf("ALL", "PLAYERS", "RETRO", "LYRICS", "UTILITY"), key = { it }) { cat ->
                NeoBrutalOptionPill(
                    label = cat,
                    selected = widgetFilter == cat,
                    selectedColor = Color(0xFFCCFF00),
                    onClick = { widgetFilter = cat }
                )
            }
        }

        filteredSpecs.forEach { spec ->
            val isSelected = selectedWidgetId == spec.id
            OrngCard(
                containerColor = if (isSelected) tokens.palette.cardHighlight.copy(alpha = 0.35f) else tokens.palette.surface,
                onClick = { selectedWidgetId = spec.id }
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = spec.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                color = tokens.palette.ink
                            )
                            Text(
                                text = "${spec.gridSize} · ${spec.subtitle}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.palette.inkMuted
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OrngPillBadge(
                                text = spec.gridSize,
                                bgColor = spec.badgeColor,
                                contentColor = Color(0xFF141218),
                                useMono = true
                            )
                            OrngPillBadge(
                                text = "PIN",
                                bgColor = tokens.palette.ink,
                                contentColor = tokens.palette.surface,
                                useMono = true,
                                modifier = Modifier
                                    .testTag("pin_widget_${spec.id.lowercase(Locale.US)}")
                                    .bouncyClick {
                                        scope.launch {
                                            WidgetSyncManager.updateStyleAndRefreshAll(context, transparency, cornerDp, showBadge)
                                        }
                                        onPinWidget(spec.id)
                                    }
                            )
                        }
                    }

                    WidgetLivePreviewCard(
                        widgetId = spec.id,
                        playback = playback,
                        activeLyricLine = activeLyricLine,
                        opacity = transparency,
                        cornerDp = cornerDp,
                        showBadge = showBadge
                    )
                }
            }
        }

        if (savedLayouts.isNotEmpty()) {
            OrngCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Saved Widget Layouts", style = MaterialTheme.typography.titleMedium, color = tokens.palette.ink)
                    savedLayouts.forEach { layout ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${layout.name} · ${layout.sizePreset}", style = MaterialTheme.typography.bodyMedium, color = tokens.palette.ink)
                            TextButton(onClick = {
                                selectedWidgetId = layout.widgetType
                                transparency = layout.opacity
                                cornerDp = layout.cornerRadiusDp
                                showBadge = layout.showTechBadge
                                scope.launch {
                                    WidgetSyncManager.updateStyleAndRefreshAll(context, transparency, cornerDp, showBadge)
                                }
                            }) { Text("Load") }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Razor-sharp, high-craft native Jetpack Compose vector previews for all 15 Home Screen Widgets
 * with live album artwork, opacity, corner radius, Hi-Res badge, and Neo-Brutalist shadows.
 */
@Composable
private fun WidgetLivePreviewCard(
    widgetId: String,
    playback: PlaybackUiState,
    activeLyricLine: String,
    opacity: Float,
    cornerDp: Float,
    showBadge: Boolean
) {
    val tokens = LocalOrngTokens.current
    val track = playback.currentTrack
    val title = track?.title ?: "Midnight Velvet"
    val artist = track?.artist ?: "BOUNZE Studio"
    val badge = track?.technicalBadge ?: "FLAC · 24-bit · 48 kHz"
    val progress = (playback.positionMs.toFloat() / playback.durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
    val shape = RoundedCornerShape(cornerDp.dp)

    Box(modifier = Modifier.fillMaxWidth().alpha(opacity), contentAlignment = Alignment.Center) {
        when (widgetId) {
            "NOW_PLAYING" -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(Color(0xFFCBB6FF))
                        .border(2.2.dp, Color(0xFF141218), shape)
                        .padding(10.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
                        Box(Modifier.matchParentSize().offset(4.dp, 4.dp).background(Color(0xFF141218), RoundedCornerShape(16.dp)))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFFF8F4E3))
                                .border(2.2.dp, Color(0xFF141218), RoundedCornerShape(16.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                GenerativeAlbumCover(track = track, size = 48.dp, cornerRadius = 11.dp)
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(title, style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF141218), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(artist, style = MaterialTheme.typography.labelSmall, color = Color(0xFF423D4E), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (showBadge) Text(badge, style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Bold), color = Color(0xFF6B4FE0), maxLines = 1)
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                                Icon(RetroMuseIcons.SkipPrevTwin, contentDescription = null, tint = Color(0xFF141218), modifier = Modifier.size(20.dp))
                                OrngPillBadge(if (playback.isPlaying) "PAUSE" else "PLAY", bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF141218), useMono = true)
                                Icon(RetroMuseIcons.SkipNextTwin, contentDescription = null, tint = Color(0xFF141218), modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }

            "STUDIO_DECK_PRO" -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(Color(0xFF14151C))
                        .border(2.2.dp, Color(0xFFCCFF00), shape)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        GenerativeAlbumCover(track = track, size = 52.dp, cornerRadius = 10.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(artist, style = MaterialTheme.typography.labelSmall, color = Color(0xFFB4B8C8), maxLines = 1)
                            if (showBadge) Text(badge, style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.sp), color = Color(0xFFCCFF00), maxLines = 1)
                        }
                        Box(
                            modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0xFFCCFF00)).border(2.dp, Color(0xFF111111), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF111111))
                        }
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f))) {
                        Box(modifier = Modifier.fillMaxWidth(progress.coerceAtLeast(0.28f)).fillMaxHeight().background(Color(0xFFCCFF00)))
                    }
                }
            }

            "IPOD_CLASSIC" -> {
                Column(
                    modifier = Modifier
                        .width(164.dp)
                        .clip(shape)
                        .background(Color(0xFFF3F4F8))
                        .border(2.2.dp, Color(0xFF181A24), shape)
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFDCEBF7))
                            .border(1.8.dp, Color(0xFF181A24), RoundedCornerShape(10.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(if (playback.isPlaying) "▶ NOW PLAYING" else "❚❚ PAUSED", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 8.sp, fontWeight = FontWeight.Black), color = Color(0xFF3300FF))
                        Text(title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black), color = Color(0xFF181A24), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(artist, style = MaterialTheme.typography.labelSmall, color = Color(0xFF475166), maxLines = 1)
                    }
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(2.dp, Color(0xFF181A24), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("MENU", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 8.sp, fontWeight = FontWeight.Black), color = Color(0xFF181A24), modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp))
                        Icon(RetroMuseIcons.SkipPrevTwin, contentDescription = null, tint = Color(0xFF181A24), modifier = Modifier.align(Alignment.CenterStart).padding(start = 8.dp).size(13.dp))
                        Icon(RetroMuseIcons.SkipNextTwin, contentDescription = null, tint = Color(0xFF181A24), modifier = Modifier.align(Alignment.CenterEnd).padding(end = 8.dp).size(13.dp))
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFD8DDF0))
                                .border(1.6.dp, Color(0xFF181A24), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(if (playback.isPlaying) "II" else "OK", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black), color = Color(0xFF181A24))
                        }
                    }
                }
            }

            "IPOD_MEDIUM" -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(Color(0xFFE7E2F7))
                        .border(2.2.dp, Color(0xFF181526), shape)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GenerativeAlbumCover(track = track, size = 56.dp, cornerRadius = 10.dp)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFFDFCF5))
                            .border(1.8.dp, Color(0xFF181526), RoundedCornerShape(12.dp))
                            .padding(10.dp)
                    ) {
                        Text("CLICK DECK", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF6B4FE0))
                        Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black), color = Color(0xFF181526), maxLines = 1)
                        Text(artist, style = MaterialTheme.typography.labelSmall, color = Color(0xFF474259), maxLines = 1)
                    }
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(2.dp, Color(0xFF181526), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFCCFF00))
                                .border(1.6.dp, Color(0xFF181526), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(if (playback.isPlaying) RetroMuseIcons.PauseSolid else RetroMuseIcons.PlaySolid, contentDescription = null, tint = Color(0xFF181526), modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }

            "VINYL_RECORD" -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(Color(0xFFFAF1E4))
                        .border(2.2.dp, Color(0xFF1A1614), shape)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Canvas(modifier = Modifier.size(72.dp)) {
                        drawCircle(Color(0xFF1D1B1C))
                        drawCircle(Color.White.copy(alpha = 0.16f), radius = size.minDimension * 0.40f, style = Stroke(1.5f))
                        drawCircle(Color.White.copy(alpha = 0.12f), radius = size.minDimension * 0.31f, style = Stroke(1.5f))
                        drawCircle(Color(0xFFFF6B57), radius = size.minDimension * 0.21f)
                        drawCircle(Color(0xFFFAF1E4), radius = size.minDimension * 0.06f)
                        drawLine(
                            color = Color(0xFF1A1614),
                            start = Offset(size.width * 0.88f, size.height * 0.12f),
                            end = Offset(size.width * 0.72f, size.height * 0.62f),
                            strokeWidth = 2.6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("33 RPM · VINYL DECK", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFFFF6B57))
                        Text(title, style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF1A1614), maxLines = 1)
                        Text(artist, style = MaterialTheme.typography.labelSmall, color = Color(0xFF5A524C), maxLines = 1)
                    }
                    OrngPillBadge(if (playback.isPlaying) "STOP" else "SPIN", bgColor = Color(0xFF1A1614), contentColor = Color.White, useMono = true)
                }
            }

            "COMPACT_VINYL" -> {
                Column(
                    modifier = Modifier
                        .size(134.dp)
                        .clip(shape)
                        .background(Color(0xFFFFD6EC))
                        .border(2.2.dp, Color(0xFF1A1424), shape)
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Canvas(modifier = Modifier.size(68.dp)) {
                        drawCircle(Color(0xFF1B191E))
                        drawCircle(Color.White.copy(alpha = 0.15f), radius = size.minDimension * 0.36f, style = Stroke(1.5f))
                        drawCircle(Color(0xFFC9B5FF), radius = size.minDimension * 0.23f)
                        drawCircle(Color(0xFFFFD6EC), radius = size.minDimension * 0.07f)
                    }
                    Text(title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black), color = Color(0xFF1A1424), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            "CASSETTE_TAPE" -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(Color(0xFFFFB58A))
                        .border(2.2.dp, Color(0xFF141218), shape)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFFFFFBF0)).border(1.8.dp, Color(0xFF141218), RoundedCornerShape(10.dp)).padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black), color = Color(0xFF141218), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        OrngPillBadge("SIDE A", bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF141218), useMono = true)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(28.dp).clip(CircleShape).background(Color(0xFF141218)), contentAlignment = Alignment.Center) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFFFFFBF0)))
                        }
                        Box(
                            modifier = Modifier.weight(1f).padding(horizontal = 10.dp).height(20.dp).clip(RoundedCornerShape(5.dp)).background(Color(0xFF282433)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(if (playback.isPlaying) "PLAYING ▸" else "PAUSED ❚❚", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 8.sp, fontWeight = FontWeight.Black), color = Color(0xFFCCFF00))
                        }
                        Box(Modifier.size(28.dp).clip(CircleShape).background(Color(0xFF141218)), contentAlignment = Alignment.Center) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFFFFFBF0)))
                        }
                    }
                }
            }

            "SPECTRUM_BARS" -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(Color(0xFF11131A))
                        .border(2.2.dp, Color(0xFF7CD4FF), shape)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black), color = Color.White, maxLines = 1, modifier = Modifier.weight(1f))
                        if (showBadge) OrngPillBadge(badge, bgColor = Color(0xFF7CD4FF), contentColor = Color(0xFF111111), useMono = true)
                    }
                    Row(modifier = Modifier.fillMaxWidth().height(34.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
                        val heights = listOf(0.4f, 0.8f, 1.0f, 0.65f, 0.9f, 0.5f, 0.75f, 0.95f, 0.6f, 0.85f, 0.45f, 0.7f)
                        heights.forEachIndexed { i, h ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(if (playback.isPlaying) h else h * 0.42f)
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                    .background(if (i % 2 == 0) Color(0xFFCCFF00) else Color(0xFFFF9DE2))
                            )
                        }
                    }
                }
            }

            "Y2K_WINDOW" -> {
                val deepPlum = Color(0xFF422258)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(Color(0xFFFAF9EC))
                        .border(2.2.dp, deepPlum, shape)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().background(Color(0xFFCBAEE9)).padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("III  PLAYER.EXE", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = deepPlum)
                        Text("_  []  X", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = deepPlum)
                    }
                    Box(Modifier.fillMaxWidth().height(2.dp).background(deepPlum))
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("$title — $artist", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = deepPlum, maxLines = 1)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.White)
                                .border(1.8.dp, deepPlum, RoundedCornerShape(6.dp))
                        ) {
                            Box(Modifier.fillMaxWidth(progress.coerceAtLeast(0.35f)).fillMaxHeight().background(Color(0xFFEC72B6)))
                        }
                    }
                }
            }

            "TECH_TELEMETRY" -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(Color(0xFF0E0F12))
                        .border(2.dp, Color(0xFFD6FF33), shape)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        OrngPillBadge("SECTOR // 01", bgColor = Color(0xFFD6FF33), contentColor = Color(0xFF0E0F12), useMono = true)
                        if (showBadge) Text(badge, style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = Color(0xFFD6FF33))
                    }
                    Text(title.uppercase(Locale.US), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black), color = Color(0xFFF3F4F6), maxLines = 1)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFD6FF33))
                            .padding(vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(if (playback.isPlaying) "HOLD // PAUSE" else "ENGAGE // PLAY", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF0E0F12))
                    }
                }
            }

            "CANDY_BENTO" -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(Color(0xFFFFFBF2))
                        .border(2.2.dp, Color(0xFF141218), shape)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFC9B5FF))
                            .border(1.8.dp, Color(0xFF141218), RoundedCornerShape(12.dp))
                            .padding(10.dp)
                    ) {
                        Text("BENTO AUDIO", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF141218))
                        Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black), color = Color(0xFF141218), maxLines = 1)
                    }
                    Column(
                        modifier = Modifier
                            .width(82.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFCCFF00))
                            .border(1.8.dp, Color(0xFF141218), RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(if (playback.isPlaying) "PAUSE" else "PLAY", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF141218))
                    }
                }
            }

            "LIVE_LYRICS" -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(tokens.palette.bg)
                        .border(2.dp, tokens.palette.borderColor, shape)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("LYRICS · $title", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold), color = tokens.palette.accent, maxLines = 1)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.palette.surface)
                            .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                            .padding(10.dp)
                    ) {
                        Text(activeLyricLine.ifBlank { "Synced lyric lines highlight live right on your home screen." }, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink, maxLines = 2)
                    }
                }
            }

            "LYRIC_POSTER" -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(Color(0xFFFF9DE2))
                        .border(2.2.dp, Color(0xFF141218), shape)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OrngPillBadge("LYRIC ZINE", bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF141218), useMono = true)
                    Text(
                        text = "“${activeLyricLine.ifBlank { "Every beat hits different in hi-fi." }}”",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                        color = Color(0xFF141218),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text("— $artist · $title", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = Color(0xFF282433), maxLines = 1)
                }
            }

            "COMPANION_TIMER" -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(tokens.palette.bg)
                        .border(2.dp, tokens.palette.borderColor, shape)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("STUDY FOCUS TIMER", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold), color = tokens.palette.inkMuted)
                        Text(
                            String.format(Locale.US, "%02d:%02d", playback.pomodoroRemainingSec / 60, playback.pomodoroRemainingSec % 60),
                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                            color = tokens.palette.ink
                        )
                    }
                    OrngPillBadge(text = if (playback.pomodoroRunning) "PAUSE" else "FOCUS", bgColor = tokens.palette.accent, contentColor = tokens.palette.onAccent, useMono = true)
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(tokens.palette.bg)
                        .border(2.dp, tokens.palette.borderColor, shape)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("ALBUM SHELF · QUICK PLAY", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold), color = tokens.palette.inkMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("Vinyl", "Lo-Fi", "Synth", "Tape").forEachIndexed { idx, spine ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (idx % 2 == 0) tokens.palette.surface else tokens.palette.cardHighlight)
                                    .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(spine, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun pinAndroidGlanceWidget(
    context: Context,
    widgetType: String,
    onToast: (String) -> Unit
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
        onToast("Long-press your Android homescreen and pick BOUNZE widgets from the drawer")
        return
    }
    val manager = AppWidgetManager.getInstance(context)
    if (!manager.isRequestPinAppWidgetSupported) {
        onToast("Launcher pinning unavailable — add widget from your Android widget drawer")
        return
    }
    val receiverClass = when (widgetType) {
        "STUDIO_DECK_PRO" -> StudioDeckProWidgetReceiver::class.java
        "IPOD_CLASSIC" -> IpodClassicWidgetReceiver::class.java
        "IPOD_MEDIUM" -> IpodMediumWidgetReceiver::class.java
        "VINYL_RECORD" -> VinylRecordWidgetReceiver::class.java
        "COMPACT_VINYL" -> CompactVinylWidgetReceiver::class.java
        "CASSETTE_TAPE" -> CassetteTapeWidgetReceiver::class.java
        "SPECTRUM_BARS" -> SpectrumBarsWidgetReceiver::class.java
        "Y2K_WINDOW" -> Y2kWindowWidgetReceiver::class.java
        "TECH_TELEMETRY" -> TechTelemetryWidgetReceiver::class.java
        "CANDY_BENTO" -> CandyBentoWidgetReceiver::class.java
        "LIVE_LYRICS" -> LyricsWidgetReceiver::class.java
        "LYRIC_POSTER" -> LyricPosterWidgetReceiver::class.java
        "COMPANION_TIMER" -> CompanionTimerWidgetReceiver::class.java
        "MINI_BOOKSHELF" -> MiniBookshelfWidgetReceiver::class.java
        "CD_JEWEL_CASE" -> CdJewelCaseWidgetReceiver::class.java
        "WALKMAN_DECK" -> WalkmanDeckWidgetReceiver::class.java
        "FROSTED_PILL" -> FrostedPillWidgetReceiver::class.java
        "KARAOKE_STAGE" -> KaraokeStageWidgetReceiver::class.java
        "SWISS_POSTER" -> SwissPosterWidgetReceiver::class.java
        "BAUHAUS_GRID" -> BauhausGridWidgetReceiver::class.java
        "RISO_PRINT" -> RisoPrintWidgetReceiver::class.java
        "MINIDISC_DECK" -> MiniDiscDeckWidgetReceiver::class.java
        "HANDHELD_DMG" -> HandheldDmgWidgetReceiver::class.java
        "REEL_TO_REEL" -> ReelToReelWidgetReceiver::class.java
        "BOOMBOX_80S" -> Boombox80sWidgetReceiver::class.java
        "RETRO_FM_RADIO" -> RetroFmRadioWidgetReceiver::class.java
        "VU_CONSOLE" -> VuConsoleWidgetReceiver::class.java
        "MPC_DRUM_PAD" -> MpcDrumPadWidgetReceiver::class.java
        "DUAL_DJ_DECK" -> DualDjDeckWidgetReceiver::class.java
        "CRT_MONITOR" -> CrtMonitorWidgetReceiver::class.java
        "NEON_JUKEBOX" -> NeonJukeboxWidgetReceiver::class.java
        "POLAROID_CARD" -> PolaroidCardWidgetReceiver::class.java
        "PHOTOCARD_HOLO" -> PhotocardHoloWidgetReceiver::class.java
        "COVERFLOW_3D" -> Coverflow3dWidgetReceiver::class.java
        "BOUNZY_MASCOT" -> BounzyMascotWidgetReceiver::class.java
        else -> NowPlayingWidgetReceiver::class.java
    }
    val ok = runCatching {
        manager.requestPinAppWidget(ComponentName(context, receiverClass), null, null)
    }.getOrDefault(false)
    if (ok) {
        onToast("Requested Android launcher to pin widget")
    } else {
        onToast("Add widget directly from your launcher widget picker")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomThemeBuilderFullScreen(
    onDismiss: () -> Unit,
    onSave: (String, Boolean, String, String, String, String, String, Float, BorderStyle, DecorativeOverlay) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var name by remember { mutableStateOf("Acid Studio Mix") }
    var isDark by remember { mutableStateOf(false) }
    var bgHex by remember { mutableStateOf("#FFF6E5") }
    var surfaceHex by remember { mutableStateOf("#FFFFFF") }
    var inkHex by remember { mutableStateOf("#141218") }
    var accentHex by remember { mutableStateOf("#CCFF00") }
    var accent2Hex by remember { mutableStateOf("#C9B5FF") }
    var radius by remember { mutableFloatStateOf(16f) }
    var borderStyle by remember { mutableStateOf(BorderStyle.CRISP_INK) }
    var overlay by remember { mutableStateOf(DecorativeOverlay.NONE) }

    data class BuilderPreset(
        val label: String,
        val dark: Boolean,
        val bg: String,
        val surface: String,
        val ink: String,
        val acc: String,
        val acc2: String
    )

    val presets = remember {
        listOf(
            BuilderPreset("Acid Cream", false, "#FFF6E5", "#FFFFFF", "#141218", "#CCFF00", "#C9B5FF"),
            BuilderPreset("Bubblegum Zine", false, "#FFF0F6", "#FFFFFF", "#141218", "#FF4D9E", "#7CD4FF"),
            BuilderPreset("Matcha Paper", false, "#EFF7EC", "#FFFFFF", "#141A15", "#7AE582", "#FFD84D"),
            BuilderPreset("Swiss Cobalt", false, "#F4F6FC", "#FFFFFF", "#101426", "#3300FF", "#FF6B57"),
            BuilderPreset("Cyber Mint", true, "#0D1318", "#162028", "#F6F7FB", "#4BE3B0", "#CCFF00"),
            BuilderPreset("Velvet Plum", true, "#140F1F", "#201832", "#F4F2FA", "#FF9DE2", "#FFD84D"),
            BuilderPreset("Obsidian Lime", true, "#0E0F12", "#171921", "#F5F6FA", "#CCFF00", "#7CD4FF"),
            BuilderPreset("Sunset Arcade", true, "#1A1118", "#271924", "#FFF8F0", "#FF785A", "#FFD84D")
        )
    }

    val quickSwatches = remember {
        listOf("#CCFF00", "#FF9DE2", "#7CD4FF", "#FFD84D", "#C7B8FF", "#FF6B57", "#4BE3B0", "#3300FF", "#FFF6E5", "#14151C")
    }

    val bgColor = AlbumArtPastelExtractor.hexToColor(bgHex, OrngThemes.AcidLimeBrutal.bg)
    val surfaceColor = AlbumArtPastelExtractor.hexToColor(surfaceHex, OrngThemes.AcidLimeBrutal.surface)
    val inkColor = AlbumArtPastelExtractor.hexToColor(inkHex, OrngThemes.AcidLimeBrutal.ink)
    val accentColor = AlbumArtPastelExtractor.hexToColor(accentHex, OrngThemes.AcidLimeBrutal.accent)
    val accent2Color = AlbumArtPastelExtractor.hexToColor(accent2Hex, OrngThemes.AcidLimeBrutal.accent2)
    val contrast = AlbumArtPastelExtractor.contrastRatio(inkColor, bgColor)
    val previewShape = RoundedCornerShape(radius.dp)

    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = true) {
        OrngBackdrop(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize().imePadding()) {
                BrutalModalTopHeader(
                    title = "CUSTOM THEME STUDIO",
                    subtitle = "WCAG CONTRAST ${String.format(Locale.US, "%.1f", contrast)}:1 · ${if (contrast >= 4.5f) "AA PASS" else "AUTO-GUARD"}",
                    headerBg = Color(0xFFCCFF00),
                    onClose = onDismiss,
                    trailingAction = {
                        BrutalMechanicalButton(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                val p = presets.random()
                                name = "${p.label} Mix"
                                isDark = p.dark
                                bgHex = p.bg
                                surfaceHex = p.surface
                                inkHex = p.ink
                                accentHex = quickSwatches.random()
                                accent2Hex = quickSwatches.random()
                            },
                            containerColor = Color(0xFF111111),
                            shadowOffset = 2.dp,
                            cornerRadius = 9.dp,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = "Randomize", tint = Color(0xFFCCFF00), modifier = Modifier.size(14.dp))
                                Text("MIX", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFFCCFF00))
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
                    Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = 4.dp, y = 4.dp)
                                .clip(previewShape)
                                .background(inkColor)
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(previewShape)
                                .background(bgColor)
                                .border(2.6.dp, inkColor, previewShape)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = name.ifBlank { "UNTITLED THEME" }.uppercase(Locale.US),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = inkColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(accent2Color)
                                        .border(1.6.dp, inkColor, RoundedCornerShape(99.dp))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = if (isDark) "DARK" else "LIGHT",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 9.sp
                                        ),
                                        color = AlbumArtPastelExtractor.ensureReadableInk(inkColor, accent2Color)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(previewShape)
                                    .background(surfaceColor)
                                    .border(2.dp, inkColor, previewShape)
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(accentColor)
                                        .border(2.dp, inkColor, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = AlbumArtPastelExtractor.ensureReadableInk(inkColor, accentColor)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Midnight Velvet",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                        color = inkColor
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(CircleShape)
                                            .background(inkColor.copy(alpha = 0.16f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.64f)
                                                .fillMaxHeight()
                                                .background(accentColor)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OrngCard(containerColor = tokens.palette.surface) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "QUICK STARTER PALETTES",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = tokens.palette.inkMuted
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                presets.forEach { p ->
                                    NeoBrutalOptionPill(
                                        label = p.label,
                                        selected = name == p.label,
                                        selectedColor = AlbumArtPastelExtractor.hexToColor(p.acc, Color(0xFFCCFF00)),
                                        onClick = {
                                            name = p.label
                                            isDark = p.dark
                                            bgHex = p.bg
                                            surfaceHex = p.surface
                                            inkHex = p.ink
                                            accentHex = p.acc
                                            accent2Hex = p.acc2
                                        }
                                    )
                                }
                            }
                        }
                    }

                    OrngCard(containerColor = tokens.palette.surface) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            ThemeHexField(label = "THEME NAME", value = name, onValueChange = { name = it })
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Dark Mode Base", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink)
                                    Text("Auto-adjusts backdrop & ink polarity", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                                }
                                NeoBrutalSwitch(
                                    checked = isDark,
                                    onCheckedChange = {
                                        isDark = it
                                        if (it) {
                                            bgHex = "#121116"; surfaceHex = "#1C1A24"; inkHex = "#F4F2FA"
                                        } else {
                                            bgHex = "#FFF6E5"; surfaceHex = "#FFFFFF"; inkHex = "#141218"
                                        }
                                    }
                                )
                            }
                        }
                    }

                    OrngCard(containerColor = tokens.palette.surface) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "PALETTE COLORS (HEX)",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = tokens.palette.inkMuted
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ThemeHexField("BACKGROUND", bgHex, { bgHex = it }, Modifier.weight(1f))
                                ThemeHexField("SURFACE", surfaceHex, { surfaceHex = it }, Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ThemeHexField("ACCENT 1", accentHex, { accentHex = it }, Modifier.weight(1f))
                                ThemeHexField("ACCENT 2", accent2Hex, { accent2Hex = it }, Modifier.weight(1f))
                            }
                            ThemeHexField("TEXT INK", inkHex, { inkHex = it })

                            Text(
                                text = "TAP SWATCH FOR ACCENT 1",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = tokens.palette.inkMuted
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                quickSwatches.forEach { hex ->
                                    val c = AlbumArtPastelExtractor.hexToColor(hex, Color(0xFFCCFF00))
                                    val active = accentHex.equals(hex, ignoreCase = true)
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(c)
                                            .border(if (active) 3.dp else 1.8.dp, tokens.palette.ink, CircleShape)
                                            .bouncyClick { accentHex = hex },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (active) {
                                            Icon(
                                                Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = AlbumArtPastelExtractor.ensureReadableInk(Color(0xFF111111), c),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    OrngCard(containerColor = tokens.palette.surface) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("CORNER RADIUS", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.inkMuted)
                                OrngPillBadge(text = "${radius.toInt()} DP", bgColor = Color(0xFFFFD84D), contentColor = Color(0xFF111111), useMono = true)
                            }
                            NeoBrutalSlider(value = radius, onValueChange = { radius = it }, valueRange = 6f..28f)

                            Text("BORDER STYLE", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.inkMuted)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                BorderStyle.entries.forEach { b ->
                                    NeoBrutalOptionPill(
                                        label = b.name.replace('_', ' '),
                                        selected = borderStyle == b,
                                        selectedColor = Color(0xFF7CD4FF),
                                        onClick = { borderStyle = b }
                                    )
                                }
                            }

                            Text("DECORATIVE OVERLAY", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.inkMuted)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                DecorativeOverlay.entries.forEach { ov ->
                                    NeoBrutalOptionPill(
                                        label = ov.name.replace('_', ' '),
                                        selected = overlay == ov,
                                        selectedColor = Color(0xFFFF9DE2),
                                        onClick = { overlay = ov }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(navBottomInset + 12.dp))
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.palette.surface)
                        .navigationBarsPadding()
                ) {
                    Box(modifier = Modifier.fillMaxWidth().height(2.4.dp).background(tokens.palette.ink))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BrutalMechanicalButton(
                            onClick = onDismiss,
                            containerColor = tokens.palette.surface2,
                            modifier = Modifier.weight(0.75f).height(52.dp)
                        ) {
                            Text(
                                text = "CANCEL",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = tokens.palette.ink
                            )
                        }
                        BrutalMechanicalButton(
                            onClick = {
                                onSave(
                                    name.trim().ifBlank { "Custom Studio" },
                                    isDark,
                                    bgHex.trim(),
                                    surfaceHex.trim(),
                                    inkHex.trim(),
                                    accentHex.trim(),
                                    accent2Hex.trim(),
                                    radius,
                                    borderStyle,
                                    overlay
                                )
                            },
                            containerColor = Color(0xFFCCFF00),
                            modifier = Modifier.weight(1.4f).height(52.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Save, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                                Text(
                                    text = "SAVE & APPLY THEME",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                    color = Color(0xFF111111)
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
private fun ThemeHexField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 9.sp
            ),
            color = tokens.palette.inkMuted
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(tokens.palette.surface2)
                .border(2.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = tokens.palette.ink,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold
                ),
                cursorBrush = SolidColor(tokens.palette.accent),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
