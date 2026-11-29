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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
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
    onShowToast: (String) -> Unit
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "In-Player Visuals",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = tokens.displayFont),
                        color = tokens.palette.ink
                    )
                    Text(
                        "${VisualizerRegistry.totalCombinations} live combinations · Full-bleed inside Player",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.palette.inkMuted
                    )
                }
                OrngPillBadge(text = "60 FPS FFT", bgColor = tokens.palette.cardHighlight)
            }
        }

        // Player Overlay Blend Mode (Off / Dim / Full-Bleed)
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf("OFF" to "Off", "DIM" to "Subtle", "FULL_BLEED" to "Full-Bleed").forEach { (id, label) ->
                    FilterChip(
                        selected = visualizerMode == id,
                        onClick = { onSetVisualizerMode(id) },
                        label = { Text(label) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Live Preview + Theater Trigger
        item {
            OrngCard {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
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
                            text = "Theater",
                            modifier = Modifier
                                .testTag("visualizer_theater_button")
                                .clickable { theaterMode = true }
                        )
                    }
                }
            }
        }

        // Quick Action Bar: Surprise Me, Save, Share Code, Auto-Cycle
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        onUpdateConfig {
                            it.copy(
                                geometryId = VisualizerRegistry.geometries.random().id,
                                motionId = VisualizerRegistry.motions.random().id,
                                paletteId = VisualizerRegistry.palettes.random().id,
                                reactivityId = VisualizerRegistry.reactivities.random().id
                            )
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("visualizer_surprise_button")
                ) {
                    Icon(Icons.Rounded.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Surprise Me")
                }
                OutlinedButton(onClick = { showSaveDialog = true }) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Save Favorite")
                }
                OutlinedButton(onClick = { showCodeDialog = true }) {
                    Icon(Icons.Rounded.QrCode, contentDescription = "Preset Code")
                }
            }
        }

        item {
            OrngCard {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Auto-Cycle every 8 seconds", style = MaterialTheme.typography.bodyMedium)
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

        // All 22 Geometries — 100% Free & Unlocked
        item {
            Text("Geometry (${VisualizerRegistry.geometries.size} Free)", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VisualizerRegistry.geometries.forEach { geom ->
                    FilterChip(
                        selected = config.geometryId == geom.id,
                        onClick = { onUpdateConfig { it.copy(geometryId = geom.id) } },
                        label = { Text(geom.name) }
                    )
                }
            }
        }

        // 15 Motions
        item {
            Text("Motion Modifier (${VisualizerRegistry.motions.size})", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VisualizerRegistry.motions.forEach { mot ->
                    FilterChip(
                        selected = config.motionId == mot.id,
                        onClick = { onUpdateConfig { it.copy(motionId = mot.id) } },
                        label = { Text(mot.name) }
                    )
                }
            }
        }

        // 14 Palettes
        item {
            Text("Palette (${VisualizerRegistry.palettes.size})", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VisualizerRegistry.palettes.forEach { pal ->
                    FilterChip(
                        selected = config.paletteId == pal.id,
                        onClick = { onUpdateConfig { it.copy(paletteId = pal.id) } },
                        label = { Text(pal.name) }
                    )
                }
            }
        }

        // 8 Reactivity Modes
        item {
            Text("Reactivity Mode (${VisualizerRegistry.reactivities.size})", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VisualizerRegistry.reactivities.forEach { react ->
                    FilterChip(
                        selected = config.reactivityId == react.id,
                        onClick = { onUpdateConfig { it.copy(reactivityId = react.id) } },
                        label = { Text(react.name) }
                    )
                }
            }
        }

        // Parameter Sliders
        item {
            OrngCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Fine Tuning", style = MaterialTheme.typography.titleMedium)
                    ParamSlider("Density", config.density) { v -> onUpdateConfig { it.copy(density = v) } }
                    ParamSlider("Glow Softness", config.glowSoftness) { v -> onUpdateConfig { it.copy(glowSoftness = v) } }
                    ParamSlider("Speed", config.speed) { v -> onUpdateConfig { it.copy(speed = v) } }
                    ParamSlider("Symmetry", config.symmetry) { v -> onUpdateConfig { it.copy(symmetry = v) } }
                    ParamSlider("Color Harmony", config.colorHarmony) { v -> onUpdateConfig { it.copy(colorHarmony = v) } }
                    ParamSlider("Trail Length", config.trailLength) { v -> onUpdateConfig { it.copy(trailLength = v) } }
                    ParamSlider("Reactivity Gain", config.reactivityGain) { v -> onUpdateConfig { it.copy(reactivityGain = v) } }
                }
            }
        }
    }

    if (theaterMode) {
        TheaterScreensaverDialog(
            config = config,
            telemetry = telemetry,
            track = track,
            isPlaying = isPlaying,
            reducedMotion = reducedMotion,
            activeLyricLine = activeLyricLine,
            onDismiss = { theaterMode = false }
        )
    }

    if (showSaveDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Visualizer Favorite") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Preset Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    onSaveFavorite(name.ifBlank { "Pastel Pulse" })
                    showSaveDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") } }
        )
    }

    if (showCodeDialog) {
        var inputCode by remember { mutableStateOf(config.toShareCode()) }
        AlertDialog(
            onDismissRequest = { showCodeDialog = false },
            title = { Text("Shareable Preset Code") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Copy or paste a preset share code:", style = MaterialTheme.typography.labelSmall)
                    OutlinedTextField(
                        value = inputCode,
                        onValueChange = { inputCode = it },
                        singleLine = false
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val parsed = VisualizerConfig.fromShareCode(inputCode)
                    if (parsed != null) {
                        onUpdateConfig { parsed }
                        onShowToast("Applied preset code!")
                        showCodeDialog = false
                    } else {
                        onShowToast("Invalid preset share code")
                    }
                }) { Text("Apply Code") }
            },
            dismissButton = { TextButton(onClick = { showCodeDialog = false }) { Text("Close") } }
        )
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

@Composable
private fun TheaterScreensaverDialog(
    config: VisualizerConfig,
    telemetry: AudioTelemetry,
    track: TrackEntity?,
    isPlaying: Boolean,
    reducedMotion: Boolean,
    activeLyricLine: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalOrngTokens.current
    var showOverlay by remember { mutableStateOf(true) }
    var driftPhase by remember { mutableFloatStateOf(0f) }

    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(100L)
            driftPhase += 0.03f
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (tokens.palette.isDark) tokens.palette.bg else Color(0xFF171422))
                .clickable { showOverlay = !showOverlay }
        ) {
            VisualizerCanvas(
                config = config,
                telemetry = telemetry,
                isPlaying = isPlaying,
                reducedMotion = reducedMotion,
                bpm = track?.bpm ?: 92,
                trackTitle = track?.title ?: "No track loaded"
            )
            // Burn-in drift floating track info + lyric
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(28.dp)
                    .offset {
                        IntOffset(
                            (sin(driftPhase) * 8f).roundToInt(),
                            (sin(driftPhase * 0.7f) * 6f).roundToInt()
                        )
                    },
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (activeLyricLine.isNotBlank()) {
                    Text(activeLyricLine, style = MaterialTheme.typography.titleLarge, color = Color(0xFFF6F2FF))
                }
                Text("${track?.title ?: "No track loaded"} · ${track?.artist ?: "Import music"}", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFD0B8F6))
            }

            if (showOverlay) {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.TopEnd).padding(24.dp)
                ) {
                    Icon(Icons.Rounded.Fullscreen, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Exit Theater")
                }
            }
        }
    }
}
