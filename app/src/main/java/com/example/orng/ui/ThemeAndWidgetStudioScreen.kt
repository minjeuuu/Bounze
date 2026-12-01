package com.example.orng.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.PlaybackUiState
import com.example.orng.data.CustomThemeEntity
import com.example.orng.data.OrngSettingsState
import com.example.orng.data.WidgetLayoutEntity
import com.example.orng.widgets.CandyBentoWidgetReceiver
import com.example.orng.widgets.CassetteTapeWidgetReceiver
import com.example.orng.widgets.CompactVinylWidgetReceiver
import com.example.orng.widgets.CompanionTimerWidgetReceiver
import com.example.orng.widgets.IpodClassicWidgetReceiver
import com.example.orng.widgets.IpodMediumWidgetReceiver
import com.example.orng.widgets.LyricPosterWidgetReceiver
import com.example.orng.widgets.LyricsWidgetReceiver
import com.example.orng.widgets.MiniBookshelfWidgetReceiver
import com.example.orng.widgets.NowPlayingWidgetReceiver
import com.example.orng.widgets.SpectrumBarsWidgetReceiver
import com.example.orng.widgets.StudioDeckProWidgetReceiver
import com.example.orng.widgets.TechTelemetryWidgetReceiver
import com.example.orng.widgets.VinylRecordWidgetReceiver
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
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.sin

private data class HomeWidgetSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val gridSize: String,
    val badgeColor: Color
)

private val homeWidgetSpecs = listOf(
    HomeWidgetSpec("NOW_PLAYING", "Cream Pill Deck", "Lilac neo-brutal card + hard shadow", "4x2", Color(0xFFCBB6FF)),
    HomeWidgetSpec("STUDIO_DECK_PRO", "Studio Deck Pro", "Album cover + progress rail + transport", "4x2", Color(0xFFCCFF00)),
    HomeWidgetSpec("IPOD_CLASSIC", "Click-Wheel Tall", "Backlit LCD + circular click wheel", "2x4", Color(0xFFDCEBF7)),
    HomeWidgetSpec("IPOD_MEDIUM", "Click-Wheel Wide", "Side-by-side LCD & tactile wheel", "4x2", Color(0xFFE7E2F7)),
    HomeWidgetSpec("VINYL_RECORD", "Turntable Vinyl", "Glossy 33 RPM disc + tonearm", "4x2", Color(0xFFFFB5A7)),
    HomeWidgetSpec("COMPACT_VINYL", "Square Vinyl Mini", "Compact pocket vinyl sleeve", "2x2", Color(0xFFFFD6EC)),
    HomeWidgetSpec("CASSETTE_TAPE", "Cassette J-Card", "Dual spool tape shell + track label", "4x2", Color(0xFFFFB58A)),
    HomeWidgetSpec("SPECTRUM_BARS", "Live Spectrum Dock", "EQ bars + codec readout + controls", "4x2", Color(0xFF7CD4FF)),
    HomeWidgetSpec("Y2K_WINDOW", "Y2K Pop-Up Window", "Lilac III/_[]X chrome + pink bar", "4x2", Color(0xFFCBAEE9)),
    HomeWidgetSpec("TECH_TELEMETRY", "Sector Tech HUD", "Obsidian telemetry + signal lime", "4x2", Color(0xFFD6FF33)),
    HomeWidgetSpec("CANDY_BENTO", "Acid Lime Bento", "Split lavender & acid lime tiles", "4x2", Color(0xFFCCFF00)),
    HomeWidgetSpec("LIVE_LYRICS", "Live Synced Lyrics", "Real-time highlighted lyric card", "4x2", Color(0xFFFFE14D)),
    HomeWidgetSpec("LYRIC_POSTER", "Zine Lyric Poster", "Bold quote stamp + artist signoff", "4x2", Color(0xFFFF9DE2)),
    HomeWidgetSpec("COMPANION_TIMER", "Study Focus Timer", "Precision radial dial + instant toggle", "4x2", Color(0xFF8BE28B)),
    HomeWidgetSpec("MINI_BOOKSHELF", "Album Bookshelf", "4 numbered spines for quick-play", "4x2", Color(0xFFFFB86C))
)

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
    var section by remember(initialSection) { mutableStateOf(initialSection) } // THEMES, FONTS, WIDGETS
    var themeCategory by remember { mutableStateOf("ALL") } // ALL, NEOBRUTAL, Y2K_TECH, IOS_HIFI, GAMES
    var showBuilderDialog by remember { mutableStateOf(false) }

    val hasImportedTt = remember(settings.fontPairingId) { OrngFonts.hasImportedTtFont(context) }

    val filteredThemes = remember(themeCategory) {
        when (themeCategory) {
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
            else -> OrngThemes.allBuiltIn
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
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
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "ALL" to "All (${OrngThemes.allBuiltIn.size})",
                            "NEOBRUTAL" to "Neo-Brutal",
                            "Y2K_TECH" to "Y2K & Tech",
                            "IOS_HIFI" to "iOS & Hi-Fi",
                            "GAMES" to "Retro Game"
                        ).forEach { (id, lbl) ->
                            NeoBrutalOptionPill(
                                label = lbl,
                                selected = themeCategory == id,
                                onClick = { themeCategory = id }
                            )
                        }
                    }
                }

                val moodRows = filteredThemes.chunked(2)
                items(moodRows.size, key = { "mrow_${themeCategory}_$it" }) { rIdx ->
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
                            Button(
                                onClick = { showBuilderDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("open_custom_theme_builder")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Build Custom Theme")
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
                                text = "Hand-picked Neo-Brutalist typefaces: Brodish Grotesk, Brutalisme Tech, Lexend Mega, Archivo Black, Unbounded, Bebas Neue & Space Mono.",
                                style = MaterialTheme.typography.bodyMedium,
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
                                    Text("Auto-Match Font to Theme", style = MaterialTheme.typography.labelLarge, color = tokens.palette.ink)
                                    Text("Pairs Brodish, Brutalisme, or Lexend Mega automatically", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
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
                                    val rowInk = if (selected) Color(0xFF141218) else tokens.palette.ink
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(
                                                text = pairing.label,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontFamily = sampleDisplay,
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 17.sp
                                                ),
                                                color = rowInk
                                            )
                                            Text(
                                                text = "BOUNZE · HI-RES AUDIO · ${pairing.subtitle}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = sampleBody),
                                                color = rowInk.copy(alpha = 0.78f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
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
                        }
                    )
                }
            }
        }
    }

    if (showBuilderDialog) {
        CustomThemeBuilderDialog(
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
    onPinWidget: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    var selectedWidgetId by remember { mutableStateOf("NOW_PLAYING") }
    var transparency by remember { mutableFloatStateOf(1f) }
    var cornerDp by remember { mutableFloatStateOf(20f) }
    var showBadge by remember { mutableStateOf(true) }
    var presetName by remember { mutableStateOf("My Desk Widget") }

    val selectedSpec = homeWidgetSpecs.firstOrNull { it.id == selectedWidgetId } ?: homeWidgetSpecs.first()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OrngCard(windowTitle = "HOME SCREEN WIDGET STUDIO · ${homeWidgetSpecs.size} WIDGETS") {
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
                        .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(modifier = Modifier.alpha(transparency)) {
                        WidgetLivePreviewCard(
                            widgetId = selectedWidgetId,
                            playback = playback,
                            activeLyricLine = activeLyricLine,
                            cornerDp = cornerDp,
                            showBadge = showBadge
                        )
                    }
                }

                Text("Opacity: ${(transparency * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                Slider(value = transparency, onValueChange = { transparency = it }, valueRange = 0.60f..1f)

                Text("Corner Radius: ${cornerDp.toInt()} dp", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                Slider(value = cornerDp, onValueChange = { cornerDp = it }, valueRange = 8f..28f)

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Show Hi-Res Format Badge", style = MaterialTheme.typography.bodyMedium, color = tokens.palette.ink)
                    Switch(checked = showBadge, onCheckedChange = { showBadge = it })
                }

                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it },
                    label = { Text("Widget Preset Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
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
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Preset")
                    }
                    Button(
                        onClick = { onPinWidget(selectedWidgetId) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pin_widget_button")
                    ) {
                        Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pin to Home")
                    }
                }
            }
        }

        Text(
            text = "All ${homeWidgetSpecs.size} Home Screen Widgets",
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
            color = tokens.palette.ink
        )

        homeWidgetSpecs.forEach { spec ->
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
                                    .bouncyClick { onPinWidget(spec.id) }
                            )
                        }
                    }

                    WidgetLivePreviewCard(
                        widgetId = spec.id,
                        playback = playback,
                        activeLyricLine = activeLyricLine,
                        cornerDp = 18f,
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
                            }) { Text("Load") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetLivePreviewCard(
    widgetId: String,
    playback: PlaybackUiState,
    activeLyricLine: String,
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
                            GenerativeAlbumCover(track = track, size = 46.dp, cornerRadius = 10.dp)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black), color = Color(0xFF141218), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(artist, style = MaterialTheme.typography.labelSmall, color = Color(0xFF423D4E), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (showBadge) Text(badge, style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.sp), color = Color(0xFF6B4FE0), maxLines = 1)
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
                    GenerativeAlbumCover(track = track, size = 50.dp, cornerRadius = 10.dp)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(artist, style = MaterialTheme.typography.labelSmall, color = Color(0xFFB4B8C8), maxLines = 1)
                        if (showBadge) Text(badge, style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.sp), color = Color(0xFFCCFF00), maxLines = 1)
                    }
                    Box(
                        modifier = Modifier.size(38.dp).clip(CircleShape).background(Color(0xFFCCFF00)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF111111))
                    }
                }
                Box(modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f))) {
                    Box(modifier = Modifier.fillMaxWidth(progress.coerceAtLeast(0.25f)).fillMaxHeight().background(Color(0xFFCCFF00)))
                }
            }
        }

        "IPOD_CLASSIC" -> {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(
                    modifier = Modifier
                        .width(156.dp)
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
                            .border(1.6.dp, Color(0xFF181A24), RoundedCornerShape(10.dp))
                            .padding(8.dp)
                    ) {
                        Text("NOW PLAYING", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Black), color = Color(0xFF3300FF))
                        Text(title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = Color(0xFF181A24), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(artist, style = MaterialTheme.typography.labelSmall, color = Color(0xFF475166), maxLines = 1)
                    }
                    Box(
                        modifier = Modifier
                            .size(94.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(1.8.dp, Color(0xFF181A24), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("MENU", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold), color = Color(0xFF181A24), modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp))
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFD8DDF0))
                                .border(1.4.dp, Color(0xFF181A24), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("OK", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Black), color = Color(0xFF181A24))
                        }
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
                        .border(1.6.dp, Color(0xFF181526), RoundedCornerShape(12.dp))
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
                        .border(1.8.dp, Color(0xFF181526), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFCCFF00))
                            .border(1.4.dp, Color(0xFF181526), CircleShape),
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
                    drawCircle(Color.White.copy(alpha = 0.14f), radius = size.minDimension * 0.36f, style = Stroke(1.5f))
                    drawCircle(Color(0xFFFF6B57), radius = size.minDimension * 0.21f)
                    drawCircle(Color(0xFFFAF1E4), radius = size.minDimension * 0.06f)
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("33 RPM · VINYL DECK", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFFFF6B57))
                    Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black), color = Color(0xFF1A1614), maxLines = 1)
                    Text(artist, style = MaterialTheme.typography.labelSmall, color = Color(0xFF5A524C), maxLines = 1)
                }
                OrngPillBadge(if (playback.isPlaying) "STOP" else "SPIN", bgColor = Color(0xFF1A1614), contentColor = Color.White, useMono = true)
            }
        }

        "COMPACT_VINYL" -> {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(
                    modifier = Modifier
                        .size(128.dp)
                        .clip(shape)
                        .background(Color(0xFFFFD6EC))
                        .border(2.2.dp, Color(0xFF1A1424), shape)
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Canvas(modifier = Modifier.size(64.dp)) {
                        drawCircle(Color(0xFF1B191E))
                        drawCircle(Color(0xFFC9B5FF), radius = size.minDimension * 0.23f)
                        drawCircle(Color(0xFFFFD6EC), radius = size.minDimension * 0.07f)
                    }
                    Text(title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black), color = Color(0xFF1A1424), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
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
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFFFFFBF0)).border(1.6.dp, Color(0xFF141218), RoundedCornerShape(10.dp)).padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black), color = Color(0xFF141218), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    OrngPillBadge("SIDE A", bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF141218), useMono = true)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(28.dp).clip(CircleShape).background(Color(0xFF141218)))
                    Box(Modifier.weight(1f).padding(horizontal = 10.dp).height(18.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF282433)))
                    Box(Modifier.size(28.dp).clip(CircleShape).background(Color(0xFF141218)))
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
                                .fillMaxHeight(if (playback.isPlaying) h else h * 0.35f)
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
                        .padding(vertical = 4.dp),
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
                                .height(46.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (idx % 2 == 0) tokens.palette.surface else tokens.palette.cardHighlight)
                                .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(spine, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color(0xFF141218), maxLines = 1)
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
private fun CustomThemeBuilderDialog(
    onDismiss: () -> Unit,
    onSave: (String, Boolean, String, String, String, String, String, Float, BorderStyle, DecorativeOverlay) -> Unit
) {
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

    val presets = remember {
        listOf(
            Triple("Acid Cream", "#FFF6E5" to "#FFFFFF", "#CCFF00" to "#C9B5FF"),
            Triple("Bubblegum Zine", "#FFF0F6" to "#FFFFFF", "#FF4D9E" to "#7CD4FF"),
            Triple("Cyber Mint", "#0D1318" to "#162028", "#4BE3B0" to "#CCFF00"),
            Triple("Velvet Plum", "#140F1F" to "#201832", "#FF9DE2" to "#FFD84D")
        )
    }

    val bgColor = AlbumArtPastelExtractor.hexToColor(bgHex, OrngThemes.AcidLimeBrutal.bg)
    val inkColor = AlbumArtPastelExtractor.hexToColor(inkHex, OrngThemes.AcidLimeBrutal.ink)
    val contrast = AlbumArtPastelExtractor.contrastRatio(inkColor, bgColor)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Custom Theme Builder") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Theme Name") }, singleLine = true)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.forEach { (pName, bgs, accs) ->
                        FilterChip(
                            selected = name == pName,
                            onClick = {
                                name = pName
                                bgHex = bgs.first
                                surfaceHex = bgs.second
                                accentHex = accs.first
                                accent2Hex = accs.second
                                val darkBase = pName == "Cyber Mint" || pName == "Velvet Plum"
                                isDark = darkBase
                                inkHex = if (darkBase) "#F6F7FB" else "#141218"
                            },
                            label = { Text(pName) }
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Dark Mode Base")
                    Switch(checked = isDark, onCheckedChange = {
                        isDark = it
                        if (it) {
                            bgHex = "#121116"; surfaceHex = "#1C1A24"; inkHex = "#F4F2FA"
                        } else {
                            bgHex = "#FFF6E5"; surfaceHex = "#FFFFFF"; inkHex = "#141218"
                        }
                    })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = bgHex, onValueChange = { bgHex = it }, label = { Text("BG") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = surfaceHex, onValueChange = { surfaceHex = it }, label = { Text("Surface") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = accentHex, onValueChange = { accentHex = it }, label = { Text("Accent") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = accent2Hex, onValueChange = { accent2Hex = it }, label = { Text("Accent 2") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = inkHex, onValueChange = { inkHex = it }, label = { Text("Text Ink") }, singleLine = true)
                Text(
                    text = "WCAG Contrast: ${String.format(Locale.US, "%.1f", contrast)}:1 (${if (contrast >= 4.5f) "AA Pass" else "Auto-readable guard active"})",
                    style = MaterialTheme.typography.labelSmall
                )
                Text("Corner Radius: ${radius.toInt()} dp", style = MaterialTheme.typography.labelSmall)
                Slider(value = radius, onValueChange = { radius = it }, valueRange = 6f..28f)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BorderStyle.entries.forEach { b ->
                        FilterChip(selected = borderStyle == b, onClick = { borderStyle = b }, label = { Text(b.name.replace('_', ' ')) })
                    }
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DecorativeOverlay.entries.forEach { ov ->
                        FilterChip(selected = overlay == ov, onClick = { overlay = ov }, label = { Text(ov.name.replace('_', ' ')) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, isDark, bgHex, surfaceHex, inkHex, accentHex, accent2Hex, radius, borderStyle, overlay) }) {
                Text("Save & Apply")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
