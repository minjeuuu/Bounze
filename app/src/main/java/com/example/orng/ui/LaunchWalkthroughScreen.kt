package com.example.orng.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.companion.WeirdCartoonCast
import com.example.orng.companion.WeirdCharacterBadge
import com.example.orng.data.NowPlayingSkin
import com.example.orng.data.OrngSettingsState
import com.example.orng.lyrics.LyricsProvider
import com.example.ui.theme.AlbumArtPastelExtractor
import com.example.ui.theme.ChromeStyle
import com.example.ui.theme.FontPairing
import com.example.ui.theme.LocalOrngTokens
import com.example.ui.theme.OrngThemes
import java.util.Calendar
import java.util.Locale

private data class WorldChoice(
    val themeId: String,
    val title: String,
    val subtitle: String,
    val tag: String,
    val chrome: ChromeStyle
)

private val walkthroughWorlds = listOf(
    WorldChoice("brain_orely_grid", "Brain Grid Acid", "Graph grid cream, vibrant coral & acid lime", "GRID", ChromeStyle.NEOBRUTAL_CANDY),
    WorldChoice("brodish_cream_poster", "Brodish Cream", "Editorial cream poster, sunny yellow & cobalt", "POSTER", ChromeStyle.NEOBRUTAL_CANDY),
    WorldChoice("acid_lime_brutal", "Acid Lime Studio", "Electric lime, crisp white cards & coral", "BRUTAL", ChromeStyle.NEOBRUTAL_CANDY),
    WorldChoice("split_pink_brutal", "Split Pink Brutal", "Bubblegum pink, mint punch & thick black ink", "ZINE", ChromeStyle.NEOBRUTAL_CANDY),
    WorldChoice("y2k_popup_window", "Y2K Pop-Up Pastel", "Desktop window bars, cream & pink", "Y2K OS", ChromeStyle.NEOBRUTAL_WINDOW),
    WorldChoice("sector_tech_brutal", "Sector Tech Mono", "Stark obsidian, paper white & signal lime", "TECH", ChromeStyle.NEOBRUTAL_CANDY),
    WorldChoice("poweramp_dark_pro", "Obsidian Hi-Fi", "Pitch dark audio deck & neon mint rails", "HI-FI", ChromeStyle.POWERAMP_PRO),
    WorldChoice("apple_ios_light_frost", "iOS Frost Light", "Pearl white frosted glass & crimson pop", "iOS", ChromeStyle.IOS_LIQUID_GLASS)
)

private val walkthroughAccentSwatches = listOf(
    "" to "Theme Auto",
    "#FF6B57" to "Hot Coral",
    "#FF3B5C" to "iOS Crimson",
    "#CCFF00" to "Acid Lime",
    "#5CF28B" to "Signal Mint",
    "#FF5BA8" to "Bubblegum",
    "#3300FF" to "Cobalt Ink",
    "#00F5D4" to "Arcade Cyan"
)

private val walkthroughDecks = listOf(
    Triple(NowPlayingSkin.NEOBRUTAL_CREAM, "Cream Brutal Card", "Chunky cream pill deck with crisp offset shadow & timecodes"),
    Triple(NowPlayingSkin.STATIONERY, "Y2K Pop-Up Window", "Retro desktop window header, pink progress & geometric triangles"),
    Triple(NowPlayingSkin.POWERAMP_PRO, "Studio Waveform", "Full-width waveform scrubber, centered play orb & hi-res pill"),
    Triple(NowPlayingSkin.APPLE_GLASS, "Apple Music iOS", "Full-bleed ambient art blur, high-contrast glass & volume bar"),
    Triple(NowPlayingSkin.HYBRID_POWER_APPLE, "Hybrid Wave + Glass", "Ambient art bleed paired with studio waveform transport"),
    Triple(NowPlayingSkin.COVERFLOW_VINYL, "MD Vinyl 3D Stack", "Angled 3D album coverflow rack with frosted dock"),
    Triple(NowPlayingSkin.VINYL_TURNTABLE, "MD Vinyl Turntable", "Spinning vinyl disc with moving stylus arm"),
    Triple(NowPlayingSkin.IPOD_CLASSIC, "iPod Classic Wheel", "Retro LCD display & tactile click-wheel deck")
)

@Composable
fun LaunchWalkthroughScreen(
    settings: OrngSettingsState,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit,
    onSelectTheme: (String) -> Unit,
    onFinishWalkthrough: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    var step by remember { mutableIntStateOf(0) } // 0..3
    var timeMatchedEnabled by remember { mutableStateOf(false) }

    val currentHour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val timeSlotInfo = remember(currentHour) {
        when (currentHour) {
            in 6..16 -> Triple("DAYLIGHT STUDIO", "acid_lime_brutal", "Bright high-contrast Acid Lime for daytime")
            in 17..19 -> Triple("GOLDEN HOUR", "brodish_cream_poster", "Warm editorial cream poster for evening")
            else -> Triple("NIGHT SESSION", "poweramp_dark_pro", "Deep obsidian dark deck for late-night listening")
        }
    }

    val stepTitles = listOf(
        "01 / PICK YOUR WORLD",
        "02 / PAPER, INK & TYPE",
        "03 / NOW PLAYING DECK",
        "04 / LYRICS & VISUALS"
    )

    val mascotPulseAnim = rememberInfiniteTransition(label = "walkthrough_mascot_pulse")
    val mascotHop by mascotPulseAnim.animateFloat(
        initialValue = 0f,
        targetValue = -5f,
        animationSpec = infiniteRepeatable(tween(640, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "mascot_hop"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.palette.bg)
            .testTag("launch_walkthrough_root"),
        contentAlignment = Alignment.TopCenter
    ) {
        // Floating Neo-Brutalist geometric & cartoon ambient backdrop
        if (!tokens.isIosGlass) {
            NeoBrutalAmbientCanvas(
                enabled = true,
                reducedMotion = settings.reducedMotion,
                alpha = if (tokens.palette.isDark) 0.70f else 0.85f
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 760.dp)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Setup Header with Live Bouncing Mascot & Tilted Stamp
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .offset(y = mascotHop.dp)
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFCCFF00))
                            .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        NeoBrutalWinkingMascot(
                            size = 38.dp,
                            isWinking = step % 2 == 1,
                            beatPulse = 0.45f
                        )
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "BOUNZE! SETUP",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.8.sp
                                ),
                                color = tokens.palette.ink
                            )
                            NeoBrutalCornerStamp(
                                text = "STUDIO",
                                bgColor = Color(0xFFFF9DE2),
                                rotationDeg = -5f
                            )
                        }
                        Text(
                            text = stepTitles[step],
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Bold
                            ),
                            color = tokens.palette.inkMuted
                        )
                    }
                }
                OrngPillBadge(
                    text = "STEP ${step + 1} / 4",
                    useMono = true,
                    bgColor = tokens.palette.cardHighlight
                )
            }

            // Chunky Neo-Brutalist Progress Segments
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (i in 0..3) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(11.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (i <= step) tokens.palette.accent else tokens.palette.surface2)
                            .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(50))
                    )
                }
            }

            NeoBrutalDividerStrip(
                style = when (step) {
                    0 -> BrutalDividerStyle.ZIGZAG
                    1 -> BrutalDividerStyle.CHECKER
                    2 -> BrutalDividerStyle.HAZARD
                    else -> BrutalDividerStyle.ZIGZAG
                },
                accentColor = when (step) {
                    0 -> Color(0xFFCCFF00)
                    1 -> Color(0xFFFF9DE2)
                    2 -> Color(0xFFFFD84D)
                    else -> Color(0xFF7CD4FF)
                },
                height = 9.dp
            )

            // Step Content
            AnimatedContent(
                targetState = step,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.82f)) { dir * it / 3 } + fadeIn()) togetherWith
                        (slideOutHorizontally { -dir * it / 4 } + fadeOut())
                },
                label = "walkthrough_step"
            ) { currentStep ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (currentStep) {
                        0 -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Choose how Bounze feels.",
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontFamily = tokens.displayFont,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = tokens.palette.ink
                                    )
                                    Text(
                                        text = "Every button, sheet, EQ bar, and border updates live right now.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = tokens.palette.inkMuted
                                    )
                                }
                                NeoBrutalCartoonSticker(
                                    kind = BrutalStickerKind.STARBURST,
                                    size = 50.dp,
                                    primaryColor = Color(0xFFCCFF00),
                                    rotationDeg = 10f
                                )
                            }

                            OrngCard(containerColor = tokens.palette.surface) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .background(Color(0xFF7CD4FF))
                                                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(9.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                                            }
                                            Column {
                                                Text(
                                                    text = "Match Time of Day (${timeSlotInfo.first})",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                                    color = tokens.palette.ink
                                                )
                                                Text(
                                                    text = timeSlotInfo.third,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = tokens.palette.inkMuted
                                                )
                                            }
                                        }
                                        NeoBrutalSwitch(
                                            checked = timeMatchedEnabled,
                                            onCheckedChange = { on ->
                                                timeMatchedEnabled = on
                                                if (on) {
                                                    onSelectTheme(timeSlotInfo.second)
                                                    onUpdateSettings {
                                                        it.copy(
                                                            chromeStyleOverrideId = "auto",
                                                            customAccentHex = ""
                                                        )
                                                    }
                                                }
                                            }
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.4.dp)
                                            .background(tokens.palette.ink.copy(alpha = 0.14f))
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .background(Color(0xFFFF9DE2))
                                                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(9.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                                            }
                                            Column {
                                                Text(
                                                    text = "Album-Art Adaptive Palette",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                                    color = tokens.palette.ink
                                                )
                                                Text(
                                                    text = "Extract high-contrast colors from the playing cover art",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = tokens.palette.inkMuted
                                                )
                                            }
                                        }
                                        NeoBrutalSwitch(
                                            checked = settings.albumArtTintEnabled,
                                            onCheckedChange = { on ->
                                                onUpdateSettings { it.copy(albumArtTintEnabled = on) }
                                            }
                                        )
                                    }
                                }
                            }

                            walkthroughWorlds.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEach { world ->
                                        val pal = OrngThemes.byId(world.themeId)
                                        val selected = settings.activeThemeId == world.themeId
                                        OrngCard(
                                            containerColor = pal.bg,
                                            onClick = {
                                                timeMatchedEnabled = false
                                                onSelectTheme(world.themeId)
                                                onUpdateSettings {
                                                    it.copy(
                                                        chromeStyleOverrideId = "auto",
                                                        borderThicknessOverrideDp = -1f,
                                                        shadowOffsetOverrideDp = -1f,
                                                        customAccentHex = ""
                                                    )
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("walkthrough_world_${world.themeId}")
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Box(Modifier.size(16.dp).clip(CircleShape).background(pal.accent).border(1.4.dp, pal.ink, CircleShape))
                                                        Box(Modifier.size(16.dp).clip(CircleShape).background(pal.surface).border(1.4.dp, pal.ink, CircleShape))
                                                        Box(Modifier.size(16.dp).clip(CircleShape).background(pal.cardHighlight).border(1.4.dp, pal.ink, CircleShape))
                                                    }
                                                    OrngPillBadge(
                                                        text = if (selected) "ON" else world.tag,
                                                        useMono = true,
                                                        bgColor = if (selected) pal.accent else pal.surface,
                                                        contentColor = if (selected) pal.onAccent else pal.ink
                                                    )
                                                }
                                                Text(
                                                    text = world.title,
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontFamily = tokens.displayFont,
                                                        fontWeight = FontWeight.Black
                                                    ),
                                                    color = pal.ink,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = world.subtitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = pal.inkMuted,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }

                        1 -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Tune borders, accents & fonts.",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = tokens.palette.ink,
                                    modifier = Modifier.weight(1f)
                                )
                                NeoBrutalCartoonSticker(
                                    kind = BrutalStickerKind.LIGHTNING,
                                    size = 44.dp,
                                    primaryColor = Color(0xFFFFD84D),
                                    rotationDeg = 8f
                                )
                            }
                            OrngCard {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Accent Color Pop", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        walkthroughAccentSwatches.take(4).forEach { (hex, label) ->
                                            AccentSwatchChip(
                                                hex = hex,
                                                label = label,
                                                selected = settings.customAccentHex == hex,
                                                onClick = { onUpdateSettings { it.copy(customAccentHex = hex) } },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        walkthroughAccentSwatches.drop(4).forEach { (hex, label) ->
                                            AccentSwatchChip(
                                                hex = hex,
                                                label = label,
                                                selected = settings.customAccentHex == hex,
                                                onClick = { onUpdateSettings { it.copy(customAccentHex = hex) } },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }

                            OrngCard {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val borderVal = if (settings.borderThicknessOverrideDp < 0f) tokens.borderWidth.value else settings.borderThicknessOverrideDp
                                    val shadowVal = if (settings.shadowOffsetOverrideDp < 0f) tokens.shadowOffset.value else settings.shadowOffsetOverrideDp
                                    Text(
                                        "Ink Border Weight: ${String.format(Locale.US, "%.1f", borderVal)} dp",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                        color = tokens.palette.ink
                                    )
                                    NeoBrutalSlider(
                                        value = borderVal.coerceIn(0f, 3.8f),
                                        onValueChange = { v -> onUpdateSettings { it.copy(borderThicknessOverrideDp = v) } },
                                        valueRange = 0f..3.8f
                                    )
                                    Text(
                                        "Brutal Hard Shadow: ${String.format(Locale.US, "%.1f", shadowVal)} dp",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                        color = tokens.palette.ink
                                    )
                                    NeoBrutalSlider(
                                        value = shadowVal.coerceIn(0f, 7f),
                                        onValueChange = { v -> onUpdateSettings { it.copy(shadowOffsetOverrideDp = v) } },
                                        valueRange = 0f..7f
                                    )
                                }
                            }

                            OrngCard {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Paper & Grid Backdrop", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink)
                                    listOf(
                                        "GRAPH_GRID" to "Graph Grid",
                                        "SQUARES_CHECKER" to "Checker Grid",
                                        "DOT_MATRIX" to "Dot Matrix",
                                        "NOTEBOOK_RULED" to "Notebook Paper",
                                        "VINTAGE_NEWSPRINT" to "Newsprint Zine",
                                        "FLAT_BOLD" to "Flat Bold"
                                    ).chunked(2).forEach { pair ->
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            pair.forEach { (id, lbl) ->
                                                NeoBrutalOptionPill(
                                                    label = lbl,
                                                    selected = settings.paperBackdropStyle == id,
                                                    onClick = {
                                                        onUpdateSettings {
                                                            it.copy(paperBackdropStyle = id, gridPaperEnabled = id != "FLAT_BOLD")
                                                        }
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            OrngCard {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Neo-Brutal Typography", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink)
                                    FontPairing.neoBrutalCurated.forEach { fp ->
                                        val sel = settings.fontPairingId == fp.id
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (sel) tokens.palette.cardHighlight else tokens.palette.surface2)
                                                .border(if (sel) 2.2.dp else 1.2.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                                                .clickable {
                                                    onUpdateSettings {
                                                        it.copy(fontPairingId = fp.id, autoThemeFont = fp == FontPairing.AUTO_THEME)
                                                    }
                                                }
                                                .padding(horizontal = 12.dp, vertical = 9.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(Modifier.weight(1f)) {
                                                Text(fp.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink)
                                                Text(fp.subtitle, style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                                            }
                                            if (sel) OrngPillBadge(text = "ON", useMono = true, bgColor = tokens.palette.accent, contentColor = tokens.palette.onAccent)
                                        }
                                    }
                                }
                            }
                        }

                        2 -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Pick your Now Playing deck.",
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontFamily = tokens.displayFont,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = tokens.palette.ink
                                    )
                                    Text(
                                        text = "Switch between Cream Brutal, Y2K Pop-Up, Studio Waveform, Vinyl, CD, and iPod anytime.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = tokens.palette.inkMuted
                                    )
                                }
                                NeoBrutalCartoonSticker(
                                    kind = BrutalStickerKind.VINYL_MINI,
                                    size = 48.dp,
                                    primaryColor = Color(0xFFFF9DE2),
                                    rotationDeg = -10f
                                )
                            }
                            walkthroughDecks.forEach { (skin, title, desc) ->
                                val sel = settings.activeSkinId == skin.id
                                OrngCard(
                                    containerColor = if (sel) tokens.palette.cardHighlight else tokens.palette.surface,
                                    onClick = { onUpdateSettings { it.copy(activeSkinId = skin.id) } },
                                    modifier = Modifier.testTag("walkthrough_deck_${skin.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(13.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = title,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontFamily = tokens.displayFont,
                                                    fontWeight = FontWeight.Black
                                                ),
                                                color = if (sel) Color(0xFF111111) else tokens.palette.ink
                                            )
                                            Text(
                                                text = desc,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                                color = if (sel) Color(0xFF282433) else tokens.palette.inkMuted
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        OrngPillBadge(
                                            text = if (sel) "SELECTED" else skin.shortName.uppercase(Locale.US),
                                            useMono = true,
                                            bgColor = if (sel) tokens.palette.accent else tokens.palette.surface2,
                                            contentColor = if (sel) tokens.palette.onAccent else tokens.palette.ink
                                        )
                                    }
                                }
                            }
                        }

                        else -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Lyrics, Tactile Feel & Visuals.",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = tokens.palette.ink,
                                    modifier = Modifier.weight(1f)
                                )
                                NeoBrutalCartoonSticker(
                                    kind = BrutalStickerKind.BOOMBOX,
                                    size = 50.dp,
                                    primaryColor = Color(0xFF7CD4FF),
                                    secondaryColor = Color(0xFFCCFF00),
                                    rotationDeg = -6f
                                )
                            }
                            OrngCard {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Default Online Lyrics Source", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink)
                                    Text(
                                        "When a song lacks embedded or .lrc lyrics, Bounze fetches synced lyrics automatically.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.palette.inkMuted
                                    )
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("Auto-Fetch Missing Lyrics", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink)
                                        NeoBrutalSwitch(
                                            checked = settings.autoFetchOnlineLyrics,
                                            onCheckedChange = { on -> onUpdateSettings { it.copy(autoFetchOnlineLyrics = on) } }
                                        )
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("Tactile Click Sounds", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink)
                                        NeoBrutalSwitch(
                                            checked = settings.tactileUiSounds,
                                            onCheckedChange = { on -> onUpdateSettings { it.copy(tactileUiSounds = on) } }
                                        )
                                    }
                                    LyricsProvider.entries.chunked(2).forEach { row ->
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            row.forEach { prov ->
                                                val sel = settings.preferredLyricsProviderId == prov.id
                                                NeoBrutalOptionPill(
                                                    label = prov.label,
                                                    selected = sel,
                                                    onClick = { onUpdateSettings { it.copy(preferredLyricsProviderId = prov.id) } },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            if (row.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }

                            OrngCard {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Neo-Brutal Graphic Cast", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink)
                                        NeoBrutalCartoonSticker(
                                            kind = BrutalStickerKind.HAPPY_CLOUD,
                                            size = 32.dp,
                                            primaryColor = Color(0xFFFFD84D),
                                            rotationDeg = 6f
                                        )
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("Animate Tab & Theme Wipes", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink)
                                        NeoBrutalSwitch(
                                            checked = settings.cartoonTransitionsEnabled,
                                            onCheckedChange = { on -> onUpdateSettings { it.copy(cartoonTransitionsEnabled = on) } }
                                        )
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("Auto-Animate Visual Poster Boards", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink)
                                        NeoBrutalSwitch(
                                            checked = settings.cartoonTheaterAutoPlay,
                                            onCheckedChange = { on -> onUpdateSettings { it.copy(cartoonTheaterAutoPlay = on) } }
                                        )
                                    }
                                    WeirdCartoonCast.entries.forEach { cast ->
                                        val sel = settings.cartoonCharacterId == cast.id
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(if (sel) tokens.palette.cardHighlight else tokens.palette.surface2)
                                                .border(if (sel) 2.2.dp else 1.2.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                                                .clickable { onUpdateSettings { it.copy(cartoonCharacterId = cast.id) } }
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            WeirdCharacterBadge(
                                                cast = cast,
                                                bodyColor = tokens.palette.cardHighlight,
                                                accentColor = tokens.palette.accent
                                            )
                                            Column(Modifier.weight(1f)) {
                                                Text(cast.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink)
                                                Text(cast.tagline, style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                                            }
                                            if (sel) OrngPillBadge(text = "STAR", useMono = true, bgColor = tokens.palette.accent, contentColor = tokens.palette.onAccent)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }

            // Bottom Navigation Buttons (Clean, unobstructed — MiniPlayer & Dice are strictly hidden)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step > 0) {
                    Box(
                        modifier = Modifier
                            .weight(0.38f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(tokens.palette.surface)
                            .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
                            .bouncyClick { step -= 1 }
                            .testTag("walkthrough_back_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = null,
                                tint = tokens.palette.ink,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "BACK",
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                color = tokens.palette.ink,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
                val shadowDp = if (tokens.shadowOffset > 0.dp) 4.dp else 0.dp
                Box(
                    modifier = Modifier
                        .weight(if (step > 0) 0.62f else 1f)
                        .height(54.dp + shadowDp)
                        .padding(end = shadowDp, bottom = shadowDp)
                ) {
                    if (shadowDp > 0.dp) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = shadowDp, y = shadowDp)
                                .background(tokens.palette.ink, RoundedCornerShape(16.dp))
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(16.dp))
                            .background(tokens.palette.accent)
                            .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
                            .bouncyClick {
                                if (step < 3) step += 1 else onFinishWalkthrough()
                            }
                            .testTag("walkthrough_next_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (step < 3) "CONTINUE" else "ENTER BOUNZE!",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.8.sp
                                ),
                                color = tokens.palette.onAccent,
                                maxLines = 1,
                                softWrap = false
                            )
                            if (step < 3) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = tokens.palette.onAccent,
                                    modifier = Modifier.size(20.dp)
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
private fun AccentSwatchChip(
    hex: String,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val swatchCol = if (hex.isBlank()) tokens.palette.accent else AlbumArtPastelExtractor.hexToColor(hex, tokens.palette.accent)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) tokens.palette.cardHighlight else tokens.palette.surface2)
            .border(if (selected) 2.2.dp else 1.2.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(swatchCol)
                .border(1.5.dp, tokens.palette.ink, CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
            color = tokens.palette.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
