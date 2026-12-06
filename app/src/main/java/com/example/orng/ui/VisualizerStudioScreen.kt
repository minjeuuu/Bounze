package com.example.orng.ui

import android.app.Activity
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.QrCode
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.orng.audio.AudioTelemetry
import com.example.orng.data.TrackEntity
import com.example.orng.data.VisualizerPresetEntity
import com.example.orng.visualizer.VisualizerCanvas
import com.example.orng.visualizer.VisualizerConfig
import com.example.orng.visualizer.VisualizerRegistry
import com.example.ui.theme.LocalOrngTokens
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.border
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VisualizerTunerSheetContent(
    config: VisualizerConfig,
    telemetry: AudioTelemetry,
    track: TrackEntity?,
    isPlaying: Boolean,
    reducedMotion: Boolean,
    activeLyricLine: String,
    favorites: List<VisualizerPresetEntity>,
    unlockedGeometryIds: Set<String>,
    visualizerMode: String,
    onSetVisualizerMode: (String) -> Unit,
    onUpdateConfig: ((VisualizerConfig) -> VisualizerConfig) -> Unit,
    onUnlockGeometry: (String, Int, String) -> Unit,
    onSaveFavorite: (String) -> Unit,
    onShowToast: (String) -> Unit,
    appWideEnabled: Boolean = false,
    appWideOpacity: Float = 0.30f,
    visFpsCap: Int = 60,
    visFadeControlsSec: Int = 5,
    visKeepScreenOn: Boolean = true,
    onSetAppWideEnabled: (Boolean) -> Unit = {},
    onSetAppWideOpacity: (Float) -> Unit = {},
    onTogglePlay: () -> Unit = {},
    onSkipPrev: () -> Unit = {},
    onSkipNext: () -> Unit = {}
) {
    val tokens = LocalOrngTokens.current
    var theaterMode by remember { mutableStateOf(false) }
    var autoCycle by remember { mutableStateOf(false) }
    var showCodeDialog by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }

    LaunchedEffect(autoCycle) {
        while (autoCycle) {
            delay(8000L)
            onUpdateConfig {
                it.copy(
                    geometryId = VisualizerRegistry.geometries.random().id,
                    motionId = VisualizerRegistry.motions.random().id,
                    paletteId = VisualizerRegistry.palettes.random().id
                )
            }
        }
    }

        Box(modifier = Modifier.fillMaxWidth()) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        InteractiveBounzyBuddy(
                            defaultMood = if (isPlaying) BounzyMood.SYNTH_KEYTAR else BounzyMood.DISCO_FEVER,
                            size = 48.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "NEO-BRUTAL VISUALS",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = tokens.palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${VisualizerRegistry.totalCombinations} live combos · 26 Brutal Engines",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.palette.inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    OrngPillBadge(text = "60 FPS", bgColor = Color(0xFFCCFF00))
                }
            }

        // Poweramp-Style App-Wide Visualizer Background Control
        item {
            OrngCard(modifier = Modifier.coachAnchor("coach_vis_appwide")) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "APPLY ACROSS ENTIRE APP",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = tokens.palette.ink
                            )
                            Text(
                                text = "Render this live visualizer behind Now Playing, Library & Studio",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.palette.inkMuted
                            )
                        }
                        Switch(
                            checked = appWideEnabled,
                            onCheckedChange = {
                                onSetAppWideEnabled(it)
                                onShowToast(if (it) "App-Wide Live Visualizer ON!" else "App-Wide Visualizer OFF")
                            }
                        )
                    }
                    if (appWideEnabled) {
                        ParamSlider(
                            label = "Backdrop Alpha",
                            value = appWideOpacity.coerceIn(0.10f, 0.85f),
                            onChange = { onSetAppWideOpacity(it.coerceIn(0.10f, 0.85f)) }
                        )
                    }
                    Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = 4.dp, y = 4.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.palette.ink)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .coachAnchor("coach_vis_launch")
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFCCFF00))
                                .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                .bouncyClick { theaterMode = true }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Fullscreen, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "LAUNCH FULL-SCREEN VISUALIZER",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color(0xFF111111),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Player Overlay Blend Mode (Off / Subtle / Full-Bleed)
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().coachAnchor("coach_vis_blend")
            ) {
                listOf("OFF" to "OFF", "DIM" to "SUBTLE", "FULL_BLEED" to "FULL-BLEED").forEach { (id, label) ->
                    BrutalVisChip(
                        label = label,
                        selected = visualizerMode == id,
                        onClick = { onSetVisualizerMode(id) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Live Preview + Theater Trigger
        item {
            OrngCard(modifier = Modifier.coachAnchor("coach_vis_preview")) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(tokens.cardRadius))
                ) {
                    VisualizerCanvas(
                        config = config,
                        telemetry = telemetry,
                        isPlaying = isPlaying,
                        reducedMotion = reducedMotion,
                        bpm = track?.bpm ?: 92,
                        trackTitle = track?.title ?: "No track loaded"
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OrngPillBadge(
                            text = "THEATER",
                            bgColor = Color(0xFFCCFF00),
                            modifier = Modifier
                                .testTag("visualizer_theater_button")
                                .clickable { theaterMode = true }
                        )
                    }
                }
            }
        }

        // Quick Action Bar: Surprise Me, Save, Share Code
        item {
            Row(
                modifier = Modifier.fillMaxWidth().coachAnchor("coach_vis_surprise"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f).padding(end = 3.dp, bottom = 3.dp)) {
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
                            .background(Color(0xFFFF9DE2))
                            .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                            .bouncyClick {
                                onUpdateConfig {
                                    it.copy(
                                        geometryId = VisualizerRegistry.geometries.random().id,
                                        motionId = VisualizerRegistry.motions.random().id,
                                        paletteId = VisualizerRegistry.palettes.random().id,
                                        reactivityId = VisualizerRegistry.reactivities.random().id
                                    )
                                }
                            }
                            .padding(vertical = 11.dp)
                            .testTag("visualizer_surprise_button"),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Casino, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "SURPRISE ME!",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = Color(0xFF111111),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.palette.surface2)
                        .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                        .bouncyClick { showSaveDialog = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Save Favorite", tint = tokens.palette.ink)
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.palette.surface2)
                        .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                        .bouncyClick { showCodeDialog = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.QrCode, contentDescription = "Preset Code", tint = tokens.palette.ink)
                }
            }
        }

        item {
            OrngCard(modifier = Modifier.coachAnchor("coach_vis_autocycle")) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "AUTO-CYCLE EVERY 8 SECONDS",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = tokens.palette.ink
                    )
                    Switch(checked = autoCycle, onCheckedChange = { autoCycle = it })
                }
            }
        }

        // Favorites wrapped FlowRow
        if (favorites.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Saved Favorites", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        favorites.forEach { fav ->
                            FilterChip(
                                selected = config.geometryId == fav.geometryId && config.motionId == fav.motionId,
                                onClick = {
                                    onUpdateConfig {
                                        VisualizerConfig(
                                            geometryId = fav.geometryId,
                                            motionId = fav.motionId,
                                            paletteId = fav.paletteId,
                                            reactivityId = fav.reactivityId,
                                            density = fav.density,
                                            glowSoftness = fav.glow,
                                            speed = fav.speed,
                                            symmetry = fav.symmetry,
                                            trailLength = fav.trail,
                                            reactivityGain = fav.gain
                                        )
                                    }
                                },
                                label = { Text("FAV · ${fav.name}") }
                            )
                        }
                    }
                }
            }
        }

        // All 26 Neo-Brutalist Geometries — 100% Free & Unlocked
        item {
            Text(
                "GEOMETRY ENGINE (${VisualizerRegistry.geometries.size} BRUTAL)",
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                color = tokens.palette.ink,
                modifier = Modifier.coachAnchor("coach_vis_geometry")
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VisualizerRegistry.geometries.forEach { geom ->
                    BrutalVisChip(
                        label = geom.name,
                        selected = config.geometryId == geom.id,
                        onClick = { onUpdateConfig { it.copy(geometryId = geom.id) } }
                    )
                }
            }
        }

        // 15 Motions
        item {
            Text(
                "MOTION MODIFIER (${VisualizerRegistry.motions.size})",
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                color = tokens.palette.ink,
                modifier = Modifier.coachAnchor("coach_vis_motion")
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VisualizerRegistry.motions.forEach { mot ->
                    BrutalVisChip(
                        label = mot.name,
                        selected = config.motionId == mot.id,
                        onClick = { onUpdateConfig { it.copy(motionId = mot.id) } }
                    )
                }
            }
        }

        // 20 Palettes with Live Color Swatch Dots
        item {
            Text(
                "COLOR PALETTE (${VisualizerRegistry.palettes.size})",
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                color = tokens.palette.ink,
                modifier = Modifier.coachAnchor("coach_vis_palette")
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VisualizerRegistry.palettes.forEach { pal ->
                    BrutalVisChip(
                        label = pal.name,
                        selected = config.paletteId == pal.id,
                        swatchColor = pal.colors.firstOrNull(),
                        onClick = { onUpdateConfig { it.copy(paletteId = pal.id) } }
                    )
                }
            }
        }

        // 8 Reactivity Modes
        item {
            Text(
                "AUDIO REACTIVITY (${VisualizerRegistry.reactivities.size})",
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                color = tokens.palette.ink,
                modifier = Modifier.coachAnchor("coach_vis_reactivity")
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VisualizerRegistry.reactivities.forEach { react ->
                    BrutalVisChip(
                        label = react.name,
                        selected = config.reactivityId == react.id,
                        onClick = { onUpdateConfig { it.copy(reactivityId = react.id) } }
                    )
                }
            }
        }

        // Parameter Sliders
        item {
            OrngCard(modifier = Modifier.coachAnchor("coach_vis_sliders")) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "FINE TUNING",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = tokens.palette.ink
                    )
                    ParamSlider("Density", config.density) { v -> onUpdateConfig { it.copy(density = v) } }
                    ParamSlider("Graphic Pop", config.glowSoftness) { v -> onUpdateConfig { it.copy(glowSoftness = v) } }
                    ParamSlider("Speed", config.speed) { v -> onUpdateConfig { it.copy(speed = v) } }
                    ParamSlider("Symmetry", config.symmetry) { v -> onUpdateConfig { it.copy(symmetry = v) } }
                    ParamSlider("Color Harmony", config.colorHarmony) { v -> onUpdateConfig { it.copy(colorHarmony = v) } }
                    ParamSlider("Trail Length", config.trailLength) { v -> onUpdateConfig { it.copy(trailLength = v) } }
                    ParamSlider("Reactivity Gain", config.reactivityGain) { v -> onUpdateConfig { it.copy(reactivityGain = v) } }
                }
            }
        }
        }
        BounzeCoachMarkOverlay(
            screenId = "visualizer_tuner",
            steps = listOf(
                BounzeCoachStep(
                    title = "App-Wide Live Visualizer",
                    description = "Toggle this on to run your Neo-Brutal visualizer behind Now Playing, Library & Studio!",
                    arrowDirection = CoachArrowDirection.UP_CENTER,
                    badge = "APP BG",
                    anchorId = "coach_vis_appwide",
                    mascotMood = BounzyMood.SYNTH_KEYTAR
                ),
                BounzeCoachStep(
                    title = "Full-Screen Poweramp Mode",
                    description = "Launch pure edge-to-edge 60fps Neo-Brutal visuals with swipe-to-change presets and burn-in safe lyrics!",
                    arrowDirection = CoachArrowDirection.UP_CENTER,
                    badge = "THEATER",
                    anchorId = "coach_vis_launch",
                    mascotMood = BounzyMood.FIRE_FLAME_HYPE
                ),
                BounzeCoachStep(
                    title = "Instant Random Remix",
                    description = "Hit SURPRISE ME to roll a new combo from 78,000+ geometries, motions, and brutal palettes!",
                    arrowDirection = CoachArrowDirection.UP_CENTER,
                    badge = "REMIX",
                    anchorId = "coach_vis_surprise",
                    mascotMood = BounzyMood.DISCO_FEVER
                ),
                BounzeCoachStep(
                    title = "26 Neo-Brutalist Engines",
                    description = "Pick Boombox Sub-Woofer, Brutal Block Stack, Comic Shockwaves, Cassette Deck, Zine Halftone & more!",
                    arrowDirection = CoachArrowDirection.UP_CENTER,
                    badge = "GEOMETRY",
                    anchorId = "coach_vis_geometry",
                    mascotMood = BounzyMood.DRUMMER_BEAT
                ),
                BounzeCoachStep(
                    title = "Fine-Tune Every Parameter",
                    description = "Dial Density, Graphic Pop, Speed, Symmetry & Reactivity Gain in real time!",
                    arrowDirection = CoachArrowDirection.UP_CENTER,
                    badge = "TUNING",
                    anchorId = "coach_vis_sliders",
                    mascotMood = BounzyMood.DJ_SCRATCH
                )
            )
        )
        }

    if (theaterMode) {
        PowerampFullScreenVisualizerDialog(
            config = config,
            telemetry = telemetry,
            track = track,
            isPlaying = isPlaying,
            reducedMotion = reducedMotion,
            activeLyricLine = activeLyricLine,
            fpsCap = visFpsCap,
            fadeControlsSec = visFadeControlsSec,
            keepScreenOn = visKeepScreenOn,
            appWideEnabled = appWideEnabled,
            onToggleAppWide = {
                onSetAppWideEnabled(!appWideEnabled)
                onShowToast(if (!appWideEnabled) "Applied Visualizer Across App!" else "App-Wide Visualizer OFF")
            },
            onShufflePreset = {
                onUpdateConfig {
                    it.copy(
                        geometryId = VisualizerRegistry.geometries.random().id,
                        motionId = VisualizerRegistry.motions.random().id,
                        paletteId = VisualizerRegistry.palettes.random().id,
                        reactivityId = VisualizerRegistry.reactivities.random().id
                    )
                }
            },
            onCycleGeometry = { delta ->
                val list = VisualizerRegistry.geometries
                val curIdx = list.indexOfFirst { it.id == config.geometryId }.coerceAtLeast(0)
                val nextIdx = (curIdx + delta + list.size) % list.size
                onUpdateConfig { it.copy(geometryId = list[nextIdx].id) }
            },
            onTogglePlay = onTogglePlay,
            onSkipPrev = onSkipPrev,
            onSkipNext = onSkipNext,
            onDismiss = { theaterMode = false }
        )
    }

    if (showSaveDialog) {
        var name by remember { mutableStateOf("") }
        BounzeFullBleedDialog(onDismissRequest = { showSaveDialog = false }, compactCardMaxWidth = 500.dp) {
            OrngBackdrop(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize().imePadding()) {
                    BrutalModalTopHeader(
                        title = "SAVE VISUALIZER FAVORITE",
                        subtitle = "CUSTOM VISUAL PRESET",
                        headerBg = Color(0xFFCCFF00),
                        onClose = { showSaveDialog = false }
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .navigationBarsPadding()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Preset Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BrutalMechanicalButton(
                                onClick = { showSaveDialog = false },
                                containerColor = tokens.palette.surface,
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("CANCEL", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.ink)
                            }
                            BrutalMechanicalButton(
                                onClick = {
                                    onSaveFavorite(name.ifBlank { "Pastel Pulse" })
                                    showSaveDialog = false
                                },
                                containerColor = Color(0xFFCCFF00),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("SAVE", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCodeDialog) {
        var inputCode by remember { mutableStateOf(config.toShareCode()) }
        BounzeFullBleedDialog(onDismissRequest = { showCodeDialog = false }, compactCardMaxWidth = 520.dp) {
            OrngBackdrop(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize().imePadding()) {
                    BrutalModalTopHeader(
                        title = "PRESET SHARE CODE",
                        subtitle = "COPY OR IMPORT VISUALIZER CONFIG",
                        headerBg = Color(0xFFC7B8FF),
                        onClose = { showCodeDialog = false }
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .navigationBarsPadding()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Copy or paste a preset share code:", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                        OutlinedTextField(
                            value = inputCode,
                            onValueChange = { inputCode = it },
                            singleLine = false,
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BrutalMechanicalButton(
                                onClick = { showCodeDialog = false },
                                containerColor = tokens.palette.surface,
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("CLOSE", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.ink)
                            }
                            BrutalMechanicalButton(
                                onClick = {
                                    val parsed = VisualizerConfig.fromShareCode(inputCode)
                                    if (parsed != null) {
                                        onUpdateConfig { parsed }
                                        onShowToast("Applied preset code!")
                                        showCodeDialog = false
                                    } else {
                                        onShowToast("Invalid preset share code")
                                    }
                                },
                                containerColor = Color(0xFFCCFF00),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("APPLY CODE", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrutalVisChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    swatchColor: Color? = null
) {
    val tokens = LocalOrngTokens.current
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier.padding(end = if (selected) 2.5.dp else 0.dp, bottom = if (selected) 2.5.dp else 0.dp)
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 2.5.dp, y = 2.5.dp)
                    .clip(shape)
                    .background(tokens.palette.ink)
            )
        }
        Row(
            modifier = Modifier
                .clip(shape)
                .background(if (selected) Color(0xFFCCFF00) else tokens.palette.surface2)
                .border(if (selected) 2.2.dp else 1.8.dp, tokens.palette.borderColor, shape)
                .bouncyClick(onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (swatchColor != null) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(swatchColor)
                        .border(1.4.dp, Color(0xFF111111), RoundedCornerShape(3.dp))
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = if (selected) FontWeight.Black else FontWeight.Bold,
                    fontSize = 10.5.sp
                ),
                color = if (selected) Color(0xFF111111) else tokens.palette.ink,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ParamSlider(label: String, value: Float, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(108.dp))
        Slider(value = value, onValueChange = onChange, modifier = Modifier.weight(1f))
        Text("${(value * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(38.dp))
    }
}

/**
 * Poweramp-Style True Edge-to-Edge Full-Screen Immersive Visualizer:
 * Auto-fading transport & preset HUD (driven by `fadeControlsSec`, tap anywhere to reveal)
 * Swipe left/right to cycle visualizer geometry presets live
 * One-tap "Apply Across App" button + Shuffle + Play/Pause/Prev/Next
 * Honors `keepScreenOn` & `fpsCap` settings
 */
@Composable
fun PowerampFullScreenVisualizerDialog(
    config: VisualizerConfig,
    telemetry: AudioTelemetry,
    track: TrackEntity?,
    isPlaying: Boolean,
    reducedMotion: Boolean,
    activeLyricLine: String,
    fpsCap: Int = 60,
    fadeControlsSec: Int = 5,
    keepScreenOn: Boolean = true,
    appWideEnabled: Boolean = false,
    onToggleAppWide: () -> Unit = {},
    onShufflePreset: () -> Unit = {},
    onCycleGeometry: (Int) -> Unit = {},
    onTogglePlay: () -> Unit = {},
    onSkipPrev: () -> Unit = {},
    onSkipNext: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalOrngTokens.current
    var showOverlay by remember { mutableStateOf(true) }
    var lastInteractMs by remember { mutableStateOf(System.currentTimeMillis()) }
    var driftPhase by remember { mutableFloatStateOf(0f) }
    var swipeAccum by remember { mutableFloatStateOf(0f) }

    val activeGeoName = remember(config.geometryId) {
        VisualizerRegistry.geometries.firstOrNull { it.id == config.geometryId }?.name ?: config.geometryId
    }

    DisposableEffect(keepScreenOn) {
        val window = (context as? Activity)?.window
        if (keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(showOverlay, lastInteractMs, fadeControlsSec) {
        if (showOverlay && fadeControlsSec > 0) {
            delay(fadeControlsSec.coerceIn(2, 20) * 1000L)
            showOverlay = false
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(100L)
            driftPhase += 0.03f
        }
    }

    BounzeFullBleedDialog(
        onDismissRequest = onDismiss,
        lightStatusBarIcons = false
    ) {
        val statusTop = rememberSafeEdgeTopPadding()
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A0B12))
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { swipeAccum = 0f },
                        onHorizontalDrag = { _, dragAmount -> swipeAccum += dragAmount },
                        onDragEnd = {
                            if (swipeAccum > 80f) {
                                onCycleGeometry(-1)
                                showOverlay = true
                                lastInteractMs = System.currentTimeMillis()
                            } else if (swipeAccum < -80f) {
                                onCycleGeometry(1)
                                showOverlay = true
                                lastInteractMs = System.currentTimeMillis()
                            }
                            swipeAccum = 0f
                        }
                    )
                }
                .clickable {
                    showOverlay = !showOverlay
                    lastInteractMs = System.currentTimeMillis()
                }
        ) {
            VisualizerCanvas(
                config = config,
                telemetry = telemetry,
                isPlaying = isPlaying,
                reducedMotion = reducedMotion,
                bpm = track?.bpm ?: 92,
                trackTitle = track?.title ?: "No track loaded",
                fpsCap = fpsCap,
                modifier = Modifier.fillMaxSize()
            )

            // Burn-in safe floating track title + active vocal lyric
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(
                        start = 24.dp,
                        end = 24.dp,
                        bottom = navBottom + if (showOverlay) 102.dp else 30.dp
                    )
                    .offset {
                        IntOffset(
                            (sin(driftPhase) * 6f).roundToInt(),
                            (sin(driftPhase * 0.7f) * 4f).roundToInt()
                        )
                    },
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (activeLyricLine.isNotBlank()) {
                    Text(
                        text = activeLyricLine,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = Color(0xFFCCFF00),
                        maxLines = 3
                    )
                }
                Text(
                    text = track?.title ?: "BOUNZE! Visualizer",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                    color = Color.White,
                    maxLines = 1
                )
                Text(
                    text = "${track?.artist ?: "Swipe left/right to change preset"} · $activeGeoName",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont),
                    color = Color(0xFFCBD5E1),
                    maxLines = 1
                )
            }

            // Auto-fading Poweramp-style Top & Bottom HUD (Neo-Brutalist, zero text wrapping)
            AnimatedVisibility(
                visible = showOverlay,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Top Bar: Crisp Preset Badge + Apply App-Wide + Uniform 40dp Close Button (Zero mascot crowding!)
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .padding(top = statusTop + 14.dp, start = 16.dp, end = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .coachAnchor("coach_vis_preset")
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFCCFF00))
                                .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "VIS · ${activeGeoName.uppercase()}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.sp
                                ),
                                color = Color(0xFF111111),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.weight(0.01f))
                        Box(
                            modifier = Modifier
                                .coachAnchor("coach_vis_bg")
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (appWideEnabled) Color(0xFF7CD4FF) else Color(0xFF232638))
                                .border(2.2.dp, if (appWideEnabled) Color(0xFF111111) else Color.White.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .bouncyClick {
                                    lastInteractMs = System.currentTimeMillis()
                                    onToggleAppWide()
                                }
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (appWideEnabled) "APP BG: ON" else "APP BG",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.sp
                                ),
                                color = if (appWideEnabled) Color(0xFF111111) else Color.White,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF1E2232))
                                .border(2.2.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                .bouncyClick(onClick = onDismiss),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Exit Full-Screen",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Floating bottom-right stage mascot reacting live to the playing track's genre, mood, and beat
                    val visMascotMood = remember(track?.id, isPlaying, activeLyricLine) {
                        BounzyMusicReactor.resolveMoodForTrack(
                            track = track,
                            isPlaying = isPlaying,
                            telemetry = telemetry,
                            activeLyricLine = activeLyricLine
                        )
                    }
                    BounzeMascotCanvas(
                        mood = visMascotMood,
                        accentColor = Color(0xFFCCFF00),
                        secondaryColor = Color(0xFFFF4D9E),
                        forceLightRim = true,
                        beatPulse = if (isPlaying) telemetry.beatPulse else 0f,
                        vocalLevel = if (isPlaying) telemetry.centerVocalEnergy.coerceAtLeast(telemetry.midEnergy * 0.6f) else 0f,
                        energy = if (isPlaying) telemetry.overallEnergy else 0.25f,
                        choreoSeed = BounzyMusicReactor.trackChoreoSeed(track),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(bottom = navBottom + 80.dp, end = 16.dp)
                            .size(50.dp)
                    )

                    // Bottom Transport & Preset Bar — compact 48dp square buttons + single-line PAUSE/PLAY pill
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(bottom = navBottom + 20.dp, start = 16.dp, end = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xDD171A26))
                                .border(2.2.dp, Color.White.copy(alpha = 0.38f), RoundedCornerShape(14.dp))
                                .bouncyClick {
                                    lastInteractMs = System.currentTimeMillis()
                                    onSkipPrev()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.SkipPrevious,
                                contentDescription = "Previous",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFFCCFF00))
                                .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
                                .bouncyClick {
                                    lastInteractMs = System.currentTimeMillis()
                                    onTogglePlay()
                                }
                                .padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = Color(0xFF111111),
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isPlaying) "PAUSE" else "PLAY",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.sp
                                ),
                                color = Color(0xFF111111),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xDD171A26))
                                .border(2.2.dp, Color.White.copy(alpha = 0.38f), RoundedCornerShape(14.dp))
                                .bouncyClick {
                                    lastInteractMs = System.currentTimeMillis()
                                    onSkipNext()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.SkipNext,
                                contentDescription = "Next",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .coachAnchor("coach_vis_shuffle")
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xDD171A26))
                                .border(2.2.dp, Color(0xFFCCFF00), RoundedCornerShape(14.dp))
                                .bouncyClick {
                                    lastInteractMs = System.currentTimeMillis()
                                    onShufflePreset()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = "Random Visualizer",
                                tint = Color(0xFFCCFF00),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            BounzeCoachMarkOverlay(
                screenId = "visualizer_fullscreen",
                steps = listOf(
                    BounzeCoachStep(
                        title = "Swipe Presets Live",
                        description = "Swipe left or right anywhere on the canvas to jump between 14+ real-time audio reactive presets.",
                        arrowDirection = CoachArrowDirection.UP_LEFT,
                        badge = "PRESETS",
                        anchorId = "coach_vis_preset",
                        mascotMood = BounzyMood.EXCITED_JUMP
                    ),
                    BounzeCoachStep(
                        title = "App-Wide Visualizer",
                        description = "Toggle APP BG to keep this live visualizer pulsing subtly behind every screen in BOUNZE!",
                        arrowDirection = CoachArrowDirection.UP_RIGHT,
                        badge = "APP BG",
                        anchorId = "coach_vis_bg",
                        mascotMood = BounzyMood.LISTENING_VIBE
                    ),
                    BounzeCoachStep(
                        title = "Instant Preset Remix",
                        description = "Tap the sparkle button to roll a fresh geometry & color combo right on the beat.",
                        arrowDirection = CoachArrowDirection.DOWN_RIGHT,
                        badge = "REMIX",
                        anchorId = "coach_vis_shuffle",
                        mascotMood = BounzyMood.CELEBRATE
                    )
                ),
                enabled = showOverlay
            )
        }
    }
}
