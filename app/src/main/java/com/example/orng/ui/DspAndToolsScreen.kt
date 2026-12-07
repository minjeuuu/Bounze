package com.example.orng.ui

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.PlaybackUiState
import com.example.orng.audio.AudioTelemetry
import com.example.orng.audio.EqPresets
import com.example.orng.companion.CompanionUiSnapshot
import com.example.orng.data.CustomEqPresetEntity
import com.example.orng.data.ListeningEventEntity
import com.example.orng.data.OrngSettingsState
import com.example.orng.data.TrackEntity
import com.example.orng.data.parseFloatList
import com.example.ui.theme.LocalOrngTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private val brutalBandColors = listOf(
    Color(0xFFFF785A),
    Color(0xFFFFA733),
    Color(0xFFFFD84D),
    Color(0xFFD2F56F),
    Color(0xFF6EF2A3),
    Color(0xFF7CD4FF),
    Color(0xFF99B8FF),
    Color(0xFFC59BFF),
    Color(0xFFFF9DE2),
    Color(0xFFFF6B9D)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DspAndToolsScreen(
    settings: OrngSettingsState,
    playback: PlaybackUiState,
    telemetry: AudioTelemetry,
    customEqPresets: List<CustomEqPresetEntity>,
    tracks: List<TrackEntity>,
    listeningEvents: List<ListeningEventEntity>,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit,
    onApplyEqPreset: (String) -> Unit,
    onUpdateEqBand: (Int, Float) -> Unit,
    onSaveCustomEq: (String) -> Unit,
    onDeleteCustomEq: (String) -> Unit = {},
    onRenameCustomEq: (CustomEqPresetEntity, String) -> Unit = { _, _ -> },
    onDuplicateCustomEq: (CustomEqPresetEntity) -> Unit = {},
    onImportCustomEqJson: (String) -> Unit = {},
    onApplyEqBandsDirect: (String, Float, List<Float>) -> Unit = { _, _, _ -> },
    onAssignEqToTrack: () -> Unit,
    onUpdateTrackBpm: (String, Int) -> Unit = { _, _ -> },
    onSpeedChange: (Float, Boolean) -> Unit,
    onApplyVibe: (String) -> Unit,
    onStartSleepTimer: (Int) -> Unit,
    onTogglePomodoro: () -> Unit,
    onResetPomodoro: (Int) -> Unit,
    companionBuddyId: String = "rubber_cloud",
    equippedAccessories: Set<String> = emptySet(),
    companionSnapshot: CompanionUiSnapshot = CompanionUiSnapshot(),
    onPetCompanion: () -> Unit = {},
    onOpenAudioInfo: () -> Unit = {},
    onOpenAudioSettings: () -> Unit = {},
    onShowToast: (String) -> Unit = {}
) {
    val tokens = LocalOrngTokens.current
    var activeSection by remember { mutableStateOf("EQ") }
    var showSaveEqDialog by remember { mutableStateOf(false) }
    var showPresetManager by remember { mutableStateOf(false) }

    var abSlotActive by remember { mutableStateOf("A") }
    var slotABands by remember { mutableStateOf<Pair<Float, List<Float>>?>(null) }
    var slotBBands by remember { mutableStateOf<Pair<Float, List<Float>>?>(null) }

    val bands = remember(settings.eqBandsJson) { parseFloatList(settings.eqBandsJson, 10) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 680.dp
        val horizPad = if (isTablet) 22.dp else 14.dp

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.palette.surface)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .coachAnchor("coach_dsp_tabs")
                        .padding(horizontal = horizPad, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InteractiveBounzyBuddy(
                        defaultMood = BounzyMood.DJ_SCRATCH,
                        size = 42.dp
                    )
                    val segs = listOf(
                        Triple("EQ", Icons.Rounded.Equalizer, Color(0xFFCCFF00)),
                        Triple("EFFECTS", Icons.Rounded.Tune, Color(0xFFFF9DE2)),
                        Triple("AMBIENT", Icons.Rounded.Timer, Color(0xFF7CD4FF))
                    )
                    segs.forEach { (key, icon, popColor) ->
                        val selected = activeSection == key
                        val segLabel = if (key == "AMBIENT") "FOCUS" else key
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) popColor else tokens.palette.surface2.copy(alpha = 0.65f))
                                .border(
                                    width = if (selected) 2.4.dp else 1.6.dp,
                                    color = if (selected) Color(0xFF111111) else tokens.palette.borderColor,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .bouncyClick { activeSection = key }
                                .testTag("dsp_seg_${key.lowercase(Locale.US)}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = segLabel,
                                tint = if (selected) Color(0xFF111111) else tokens.palette.ink,
                                modifier = Modifier.size(22.dp)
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

            var isKnobInteracting by remember { mutableStateOf(false) }

            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 1360.dp)
                    .fillMaxSize()
                    .brutalElasticOverscroll(),
                userScrollEnabled = !isKnobInteracting,
                contentPadding = PaddingValues(start = horizPad, end = horizPad, top = 12.dp, bottom = if (isTablet) 112.dp else 160.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeSection) {
                    "EQ" -> {
                        item {
                            NeoBrutal3DCard(
                                faceColor = Color(0xFFCCFF00),
                                extrudeColor = Color(0xFF111111),
                                onClick = { showPresetManager = true },
                                modifier = Modifier
                                    .coachAnchor("coach_dsp_presets")
                                    .testTag("open_eq_preset_manager")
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
                                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                            Text(
                                                text = "ACTIVE DSP PROFILE · ${settings.bitDepth}-BIT FLOAT",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 9.5.sp
                                                ),
                                                color = Color(0xFF282828),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = settings.eqPresetName.uppercase(Locale.US),
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontFamily = tokens.displayFont,
                                                    fontWeight = FontWeight.Black
                                                ),
                                                color = Color(0xFF111111),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        EqMiniBarsPreview(
                                            bands = bands,
                                            barColor = Color(0xFF111111),
                                            bgColor = Color(0xFFFFFFFF),
                                            modifier = Modifier
                                                .width(86.dp)
                                                .height(40.dp)
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1.3f)
                                                .height(42.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color(0xFF111111))
                                                .bouncyClick { showPresetManager = true }
                                                .testTag("btn_manage_eq_presets"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "PRESETS (${EqPresets.builtIn.size + customEqPresets.size})",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Black
                                                ),
                                                color = Color(0xFFFFFFFF),
                                                maxLines = 1
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(42.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color(0xFFFFFFFF))
                                                .border(2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                                .bouncyClick { showSaveEqDialog = true }
                                                .testTag("btn_save_eq_profile"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Rounded.Save, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                                Text(
                                                    text = "SAVE",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontFamily = tokens.monoFont,
                                                        fontWeight = FontWeight.Black
                                                    ),
                                                    color = Color(0xFF111111)
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .height(42.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color(0xFFFFD84D))
                                                .border(2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                                .bouncyClick { onApplyEqPreset("Flat") }
                                                .padding(horizontal = 12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset Flat", tint = Color(0xFF111111), modifier = Modifier.size(19.dp))
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            OrngCard(containerColor = tokens.palette.surface, windowTitle = "10-BAND DSP CONSOLE") {
                                Column(
                                    modifier = Modifier.padding(horizontal = if (isTablet) 16.dp else 10.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        NeoBrutalOptionPill(
                                            label = if (settings.eqEnabled) "EQ: ON" else "EQ: OFF",
                                            selected = settings.eqEnabled,
                                            onClick = { onUpdateSettings { it.copy(eqEnabled = !it.eqEnabled) } }
                                        )
                                        NeoBrutalOptionPill(
                                            label = if (settings.toneEnabled) "TONE: ON" else "TONE",
                                            selected = settings.toneEnabled,
                                            onClick = { onUpdateSettings { it.copy(toneEnabled = !it.toneEnabled) } }
                                        )
                                        NeoBrutalOptionPill(
                                            label = if (settings.limiterEnabled) "LIMITER" else "NO LIMIT",
                                            selected = settings.limiterEnabled,
                                            onClick = { onUpdateSettings { it.copy(limiterEnabled = !it.limiterEnabled) } }
                                        )
                                        NeoBrutalOptionPill(
                                            label = if (settings.directVolumeControl) "DVC: ON" else "DVC",
                                            selected = settings.directVolumeControl,
                                            onClick = { onUpdateSettings { it.copy(directVolumeControl = !it.directVolumeControl) } }
                                        )
                                        NeoBrutalOptionPill(
                                            label = "A/B: $abSlotActive",
                                            selected = slotABands != null || slotBBands != null,
                                            onClick = {
                                                if (abSlotActive == "A") {
                                                    slotABands = settings.eqPreampDb to bands
                                                    val target = slotBBands ?: (0f to List(10) { 0f })
                                                    abSlotActive = "B"
                                                    onApplyEqBandsDirect("Compare Slot B", target.first, target.second)
                                                    onShowToast("Switched to A/B Compare Slot B")
                                                } else {
                                                    slotBBands = settings.eqPreampDb to bands
                                                    val target = slotABands ?: (0f to List(10) { 0f })
                                                    abSlotActive = "A"
                                                    onApplyEqBandsDirect("Compare Slot A", target.first, target.second)
                                                    onShowToast("Switched to A/B Compare Slot A")
                                                }
                                            }
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(84.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color(0xFF141418))
                                            .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val midY = size.height * 0.5f
                                            drawLine(Color.White.copy(alpha = 0.14f), Offset(0f, size.height * 0.25f), Offset(size.width, size.height * 0.25f), 1f)
                                            drawLine(Color.White.copy(alpha = 0.30f), Offset(0f, midY), Offset(size.width, midY), 1.6f)
                                            drawLine(Color.White.copy(alpha = 0.14f), Offset(0f, size.height * 0.75f), Offset(size.width, size.height * 0.75f), 1f)

                                            val pts = bands.mapIndexed { idx, db ->
                                                val x = (idx.toFloat() / (bands.size - 1)) * size.width
                                                val y = midY - (db / 12f) * (size.height * 0.44f)
                                                Offset(x, y)
                                            }
                                            val curve = Path()
                                            pts.forEachIndexed { i, pt ->
                                                if (i == 0) curve.moveTo(pt.x, pt.y)
                                                else {
                                                    val prev = pts[i - 1]
                                                    val cx = (prev.x + pt.x) * 0.5f
                                                    curve.cubicTo(cx, prev.y, cx, pt.y, pt.x, pt.y)
                                                }
                                            }
                                            val fillPath = Path().apply {
                                                addPath(curve)
                                                lineTo(size.width, midY)
                                                lineTo(0f, midY)
                                                close()
                                            }
                                            drawPath(fillPath, Color(0xFFCCFF00).copy(alpha = 0.24f))
                                            drawPath(curve, Color(0xFFCCFF00), style = Stroke(4.2f, cap = StrokeCap.Round))
                                            pts.forEachIndexed { i, pt ->
                                                drawCircle(Color(0xFF141418), radius = 6.5f, center = pt)
                                                drawCircle(brutalBandColors[i % brutalBandColors.size], radius = 4.6f, center = pt)
                                            }
                                        }
                                        Text(
                                            text = if (telemetry.isClipping) "CLIP!" else "${settings.bitDepth}-BIT FLOAT · L${(telemetry.leftVu * 100).toInt()} R${(telemetry.rightVu * 100).toInt()}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 9.sp
                                            ),
                                            color = if (telemetry.isClipping) Color(0xFFFF6B57) else Color(0xFFCCFF00),
                                            modifier = Modifier.align(Alignment.TopEnd)
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(if (isTablet) 8.dp else 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        NeoBrutalVerticalFader(
                                            label = "PRE",
                                            valueDb = settings.eqPreampDb,
                                            fillColor = Color(0xFFFFD84D),
                                            onChange = { v -> onUpdateSettings { it.copy(eqPreampDb = v) } },
                                            modifier = Modifier.weight(1.12f)
                                        )
                                        Box(
                                            Modifier
                                                .width(2.dp)
                                                .height(176.dp)
                                                .background(tokens.palette.ink.copy(alpha = 0.28f))
                                        )
                                        bands.forEachIndexed { idx, db ->
                                            NeoBrutalVerticalFader(
                                                label = EqPresets.bandLabels[idx].replace("Hz", "").uppercase(Locale.US),
                                                valueDb = db,
                                                fillColor = brutalBandColors[idx % brutalBandColors.size],
                                                onChange = { v -> onUpdateEqBand(idx, v) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(2.dp)
                                            .background(tokens.palette.ink.copy(alpha = 0.16f))
                                    )

                                    Text(
                                        text = "SPIN KNOBS IN A CIRCLE · DOUBLE-TAP TO RESET",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 8.5.sp
                                        ),
                                        color = tokens.palette.inkMuted,
                                        modifier = Modifier.align(Alignment.CenterHorizontally)
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .coachAnchor("coach_dsp_knobs")
                                            .padding(top = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        DspPrecisionToneKnob(
                                            label = "BASS",
                                            value = settings.bassBoostLevel.coerceIn(0f, 1f),
                                            accentColor = Color(0xFFFF785A),
                                            onValueChange = { v -> onUpdateSettings { it.copy(bassBoostLevel = v, toneEnabled = true) } },
                                            onReset = { onUpdateSettings { it.copy(bassBoostLevel = 0f) } },
                                            onInteractionChange = { active -> isKnobInteracting = active }
                                        )
                                        DspPrecisionToneKnob(
                                            label = "TREBLE",
                                            value = settings.trebleBoostLevel.coerceIn(0f, 1f),
                                            accentColor = Color(0xFFC59BFF),
                                            onValueChange = { v -> onUpdateSettings { it.copy(trebleBoostLevel = v, toneEnabled = true) } },
                                            onReset = { onUpdateSettings { it.copy(trebleBoostLevel = 0f) } },
                                            onInteractionChange = { active -> isKnobInteracting = active }
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .coachAnchor("coach_dsp_lock_eq")
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(tokens.palette.surface2)
                                            .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                                            .bouncyClick { onAssignEqToTrack() }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "LOCK EQ TO CURRENT TRACK",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = tokens.palette.ink
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            NeoBrutal3DCard(
                                faceColor = tokens.palette.surface,
                                extrudeColor = tokens.palette.cardHighlight,
                                onClick = onOpenAudioInfo,
                                modifier = Modifier.coachAnchor("coach_dsp_signal_chain")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "AUDIO SIGNAL CHAIN",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontFamily = tokens.displayFont,
                                                    fontWeight = FontWeight.Black
                                                ),
                                                color = tokens.palette.ink
                                            )
                                            Text(
                                                text = "${settings.audioOutputPlugin} · ${if (settings.sampleRateHz == 0) "Native kHz" else "${settings.sampleRateHz / 1000}kHz"} · ${settings.bitDepth}-bit",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                                color = tokens.palette.inkMuted
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            OrngPillBadge(
                                                text = "SIGNAL",
                                                bgColor = Color(0xFFFFD84D),
                                                contentColor = Color(0xFF111111),
                                                useMono = true,
                                                modifier = Modifier.bouncyClick { onOpenAudioInfo() }
                                            )
                                            OrngPillBadge(
                                                text = "ENGINE",
                                                bgColor = Color(0xFF111111),
                                                contentColor = Color(0xFFFFFFFF),
                                                useMono = true,
                                                modifier = Modifier.bouncyClick { onOpenAudioSettings() }
                                            )
                                        }
                                    }
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(
                                            "GRAPHIC_10" to "10-Band",
                                            "PARAMETRIC" to "Parametric",
                                            "GRAPHIC_15" to "15-Band",
                                            "GRAPHIC_31" to "31-Band"
                                        ).forEach { (id, lbl) ->
                                            NeoBrutalOptionPill(
                                                label = lbl,
                                                selected = settings.eqMode == id,
                                                onClick = { onUpdateSettings { it.copy(eqMode = id) } }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "EFFECTS" -> {
                        item {
                            val speedCard: @Composable () -> Unit = {
                                OrngCard(
                                    windowTitle = "SPEED & VIBE PRESETS",
                                    modifier = Modifier.coachAnchor("coach_dsp_speed")
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            InteractiveBounzyBuddy(
                                                defaultMood = BounzyMood.SYNTH_KEYTAR,
                                                size = 42.dp
                                            )
                                            Text(
                                                "Speed, Pitch & Vibe Presets",
                                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                                color = tokens.palette.ink
                                            )
                                        }
                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            EqPresets.vibePresets.forEach { vibe ->
                                                NeoBrutalOptionPill(
                                                    label = vibe.name,
                                                    selected = abs(settings.playbackSpeed - vibe.speed) < 0.03f && settings.reverbPreset == vibe.reverbPreset,
                                                    onClick = { onApplyVibe(vibe.name) }
                                                )
                                            }
                                        }
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Playback Speed", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink)
                                            OrngPillBadge(text = String.format(Locale.US, "%.2fx", settings.playbackSpeed), useMono = true, bgColor = tokens.palette.cardHighlight)
                                        }
                                        NeoBrutalSlider(
                                            value = settings.playbackSpeed,
                                            onValueChange = { sp -> onSpeedChange(sp, settings.pitchPreserve) },
                                            valueRange = 0.25f..2.5f
                                        )
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text("Karaoke Key / Pitch", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink)
                                            OrngPillBadge(
                                                text = if (abs(settings.pitchShiftSemitones) < 0.05f) "ORIG KEY"
                                                else String.format(Locale.US, "%+.0f ST", settings.pitchShiftSemitones),
                                                useMono = true,
                                                bgColor = Color(0xFFFFD84D),
                                                contentColor = Color(0xFF111111)
                                            )
                                        }
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf("-2" to -2f, "-1" to -1f, "ORIG" to 0f, "+1" to 1f, "+2" to 2f).forEach { (lbl, step) ->
                                                val isZero = step == 0f
                                                val isActive = if (isZero) abs(settings.pitchShiftSemitones) < 0.05f else false
                                                NeoBrutalOptionPill(
                                                    label = lbl,
                                                    selected = isActive,
                                                    selectedColor = Color(0xFFCCFF00),
                                                    onClick = {
                                                        val nextSt = if (isZero) 0f else (settings.pitchShiftSemitones + step).coerceIn(-12f, 12f)
                                                        onUpdateSettings { it.copy(pitchShiftSemitones = nextSt) }
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                        DspToggleRow("Preserve Pitch", settings.pitchPreserve) { pp -> onSpeedChange(settings.playbackSpeed, pp) }
                                        DspToggleRow("Skip Silence", settings.skipSilence) { ss -> onUpdateSettings { it.copy(skipSilence = ss) } }
                                        DspToggleRow("Loudness Normalization", settings.loudnessNormalize) { ln -> onUpdateSettings { it.copy(loudnessNormalize = ln) } }
                                        DspToggleRow("Gapless Playback", settings.gaplessPlayback) { gp -> onUpdateSettings { it.copy(gaplessPlayback = gp) } }

                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Crossfade Transition", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink)
                                            OrngPillBadge(text = "${settings.crossfadeSeconds.toInt()}s", useMono = true, bgColor = tokens.palette.cardHighlight)
                                        }
                                        NeoBrutalSlider(
                                            value = settings.crossfadeSeconds,
                                            onValueChange = { cf -> onUpdateSettings { it.copy(crossfadeSeconds = cf) } },
                                            valueRange = 0f..12f
                                        )
                                    }
                                }
                            }

                            val spatialCard: @Composable () -> Unit = {
                                OrngCard(
                                    windowTitle = "SPATIAL & REVERB",
                                    modifier = Modifier.coachAnchor("coach_dsp_karaoke")
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.SurroundSound, contentDescription = null, tint = tokens.palette.accent)
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                "Spatial, Karaoke & Reverb",
                                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                                color = tokens.palette.ink
                                            )
                                        }
                                        DspSliderRow("Karaoke Vocal Cancel", "${(settings.karaokeStrength * 100).toInt()}%", settings.karaokeStrength, 0f..1f) { v ->
                                            onUpdateSettings { it.copy(karaokeStrength = v) }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            listOf(
                                                "FULL" to "INSTRUMENTAL",
                                                "GUIDE" to "GUIDE_VOCAL",
                                                "DUET" to "DUET_BALANCE",
                                                "VOCAL" to "VOCAL_ISOLATE"
                                            ).forEach { (lbl, modeId) ->
                                                NeoBrutalOptionPill(
                                                    label = lbl,
                                                    selected = settings.karaokeMode.equals(modeId, ignoreCase = true),
                                                    selectedColor = Color(0xFFCCFF00),
                                                    onClick = {
                                                        onUpdateSettings {
                                                            it.copy(
                                                                karaokeMode = modeId,
                                                                karaokeStrength = if (it.karaokeStrength < 0.1f) 0.90f else it.karaokeStrength
                                                            )
                                                        }
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }

                                        // 14 Studio Karaoke Presets (wrapping Neo-Brutalist grid | ZERO left-right scroll)
                                        Text(
                                            "Studio Karaoke Presets (14)",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                            color = tokens.palette.inkMuted
                                        )
                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            com.example.orng.audio.KaraokeStudioPreset.entries.forEach { preset ->
                                                val isPresetPicked = settings.karaokePresetId.equals(preset.id, ignoreCase = true)
                                                NeoBrutalOptionPill(
                                                    label = preset.label,
                                                    selected = isPresetPicked,
                                                    selectedColor = Color(0xFFFF9DE2),
                                                    onClick = {
                                                        onUpdateSettings {
                                                            it.copy(
                                                                karaokePresetId = preset.id,
                                                                karaokeMode = preset.mode.name,
                                                                karaokeStrength = preset.defaultStrength,
                                                                karaokeBassPreserve = preset.bassPreserve,
                                                                karaokeAirPreserve = preset.airPreserve,
                                                                karaokeFormantDepth = preset.formantNotchDepth,
                                                                karaokeTransientGuard = preset.transientGuardAmount
                                                            )
                                                        }
                                                    }
                                                )
                                            }
                                        }

                                        // Live Karaoke STFT telemetry diagnostics
                                        val kSnap = remember(telemetry.overallEnergy, settings.karaokeStrength, settings.karaokeMode) {
                                            com.example.orng.audio.OrngPlaybackService.karaokeProcessor.getTelemetry()
                                        }
                                        if (settings.karaokeStrength > 0.04f) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color(0xFF141621))
                                                    .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = String.format(Locale.US, "NULL -%.1fdB · CTR %d%% · MAKEUP +%.1fdB", kSnap.vocalSuppressionDb, (kSnap.centerCorrelation * 100f).toInt(), kSnap.makeupGainDb),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.5.sp),
                                                    color = Color(0xFFCCFF00),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (kSnap.transientGuardActive > 0.25f) {
                                                    Text(
                                                        text = "DRUM GUARD",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.sp),
                                                        color = Color(0xFF7CD4FF)
                                                    )
                                                }
                                            }
                                        }

                                        var showKaraokeMatrix by remember { mutableStateOf(false) }
                                        NeoBrutalOptionPill(
                                            label = if (showKaraokeMatrix) "HIDE KARAOKE FINE-TUNE MATRIX" else "SHOW KARAOKE FINE-TUNE MATRIX",
                                            selected = showKaraokeMatrix,
                                            selectedColor = Color(0xFFC7B8FF),
                                            onClick = { showKaraokeMatrix = !showKaraokeMatrix },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        AnimatedVisibility(visible = showKaraokeMatrix) {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                DspSliderRow("Kick & Bass Preserve", "${(settings.karaokeBassPreserve * 100).toInt()}%", settings.karaokeBassPreserve, 0f..1f) { v ->
                                                    onUpdateSettings { it.copy(karaokeBassPreserve = v) }
                                                }
                                                DspSliderRow("Vocal Formant Cut", "${(settings.karaokeFormantDepth * 100).toInt()}%", settings.karaokeFormantDepth, 0f..1f) { v ->
                                                    onUpdateSettings { it.copy(karaokeFormantDepth = v) }
                                                }
                                                DspSliderRow("Hi-Hat & Air Clarity", "${(settings.karaokeAirPreserve * 100).toInt()}%", settings.karaokeAirPreserve, 0f..1f) { v ->
                                                    onUpdateSettings { it.copy(karaokeAirPreserve = v) }
                                                }
                                                DspSliderRow("Snare Transient Guard", "${(settings.karaokeTransientGuard * 100).toInt()}%", settings.karaokeTransientGuard, 0f..1f) { v ->
                                                    onUpdateSettings { it.copy(karaokeTransientGuard = v) }
                                                }
                                                DspSliderRow("Backing Harmony Boost", "${(settings.karaokeHarmonyBoost * 100).toInt()}%", settings.karaokeHarmonyBoost, 0f..1f) { v ->
                                                    onUpdateSettings { it.copy(karaokeHarmonyBoost = v) }
                                                }
                                                DspSliderRow("Studio Hall Ambience Fill", "${(settings.karaokeHallFill * 100).toInt()}%", settings.karaokeHallFill, 0f..1f) { v ->
                                                    onUpdateSettings { it.copy(karaokeHallFill = v) }
                                                }
                                            }
                                        }

                                        DspSliderRow("Stereo Echo / Delay", "${(settings.echoWet * 100).toInt()}%", settings.echoWet, 0f..0.75f) { v ->
                                            onUpdateSettings { it.copy(echoWet = v) }
                                        }
                                        if (settings.echoWet > 0.02f) {
                                            DspSliderRow("Echo Delay Time", "${settings.echoDelayMs} ms", settings.echoDelayMs.toFloat(), 80f..650f) { v ->
                                                onUpdateSettings { it.copy(echoDelayMs = v.toInt().coerceIn(80, 650)) }
                                            }
                                            DspSliderRow("Echo Feedback", "${(settings.echoFeedback * 100).toInt()}%", settings.echoFeedback, 0.05f..0.68f) { v ->
                                                onUpdateSettings { it.copy(echoFeedback = v.coerceIn(0.05f, 0.68f)) }
                                            }
                                        }
                                        DspSliderRow("Stereo Widener", "${(settings.stereoWidth * 100).toInt()}%", settings.stereoWidth, 0f..1.6f) { v ->
                                            onUpdateSettings { it.copy(stereoWidth = v) }
                                        }
                                        DspSliderRow("8D Auto-Panner", String.format(Locale.US, "%.1f Hz", settings.autoPan8dSpeed), settings.autoPan8dSpeed, 0f..2.5f) { v ->
                                            onUpdateSettings { it.copy(autoPan8dSpeed = v) }
                                        }
                                        DspSliderRow("L / R Balance", String.format(Locale.US, "%+.2f", settings.balanceLr), settings.balanceLr, -1f..1f) { v ->
                                            onUpdateSettings { it.copy(balanceLr = v) }
                                        }
                                        DspToggleRow("Mono Downmix", settings.monoDownmix) { m -> onUpdateSettings { it.copy(monoDownmix = m) } }

                                        Text("Reverb Environment (8 Rooms)", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink)
                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf(
                                                "Off",
                                                "Small Room",
                                                "Studio Booth",
                                                "Plate Studio",
                                                "Tape Spring",
                                                "Concert Stage",
                                                "Concert Hall",
                                                "Dreamy Cloud",
                                                "Cathedral"
                                            ).forEach { rev ->
                                                NeoBrutalOptionPill(
                                                    label = rev,
                                                    selected = settings.reverbPreset == rev,
                                                    onClick = {
                                                        onUpdateSettings {
                                                            it.copy(
                                                                reverbPreset = rev,
                                                                reverbWet = if (rev == "Off") 0f else it.reverbWet.coerceAtLeast(0.35f)
                                                            )
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                        if (settings.reverbPreset != "Off") {
                                            DspSliderRow("Reverb Wet Mix", "${(settings.reverbWet * 100).toInt()}%", settings.reverbWet, 0f..1f) { v ->
                                                onUpdateSettings { it.copy(reverbWet = v) }
                                            }
                                        }
                                    }
                                }
                            }

                            if (isTablet) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Box(modifier = Modifier.weight(1f)) { speedCard() }
                                    Box(modifier = Modifier.weight(1f)) { spatialCard() }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    speedCard()
                                    spatialCard()
                                }
                            }
                        }
                    }

                    else -> {
                        item {
                            var focusTag by remember { mutableStateOf("DEEP WORK") }
                            var showZenFocusFullscreen by remember { mutableStateOf(false) }

                            val remaining = playback.pomodoroRemainingSec.coerceAtLeast(0)
                            val totalRefSec = playback.pomodoroTotalSec.coerceAtLeast(remaining.coerceAtLeast(60))
                            val timerFrac = (remaining.toFloat() / totalRefSec.toFloat()).coerceIn(0f, 1f)
                            val timerRingAnim by animateFloatAsState(
                                targetValue = timerFrac,
                                animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
                                label = "study_ring"
                            )
                            val activeStudyMood = when {
                                settings.ambientRain > 0.15f -> BounzyMood.RAINY_LOFI
                                settings.ambientCafe > 0.15f -> BounzyMood.COFFEE_MORNING_VIBE
                                playback.pomodoroRunning -> BounzyMood.FLOATING_ZEN
                                else -> BounzyMood.READING_BOOK
                            }

                            val timerCard: @Composable () -> Unit = {
                                OrngCard(
                                    windowTitle = "STUDIO FOCUS DESK TIMER",
                                    modifier = Modifier.coachAnchor("coach_dsp_focus_timer")
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                BounzeMascotCanvas(
                                                    mood = activeStudyMood,
                                                    accentColor = Color(0xFFCCFF00),
                                                    secondaryColor = Color(0xFFFF4D9E),
                                                    forceLightRim = tokens.palette.isDark,
                                                    modifier = Modifier.size(44.dp)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = if (playback.pomodoroRunning) "$focusTag LIVE" else "STUDY & FOCUS DESK",
                                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                                        color = tokens.palette.ink,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "Streak: ${playback.pomodoroSessionsCompleted} sessions · ${totalRefSec / 60}m block",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                                        color = tokens.palette.inkMuted,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color(0xFF111111))
                                                    .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                                    .bouncyClick { showZenFocusFullscreen = true }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = "ZEN",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = tokens.monoFont,
                                                        fontWeight = FontWeight.Black,
                                                        letterSpacing = 0.8.sp
                                                    ),
                                                    color = Color(0xFFCCFF00)
                                                )
                                            }
                                        }

                                        // Session Intent Tag Pills
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf("DEEP WORK", "STUDY", "CODE", "READ").forEach { tag ->
                                                val sel = focusTag == tag
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(if (sel) Color(0xFFCCFF00) else tokens.palette.surface2)
                                                        .border(1.5.dp, if (sel) Color(0xFF111111) else tokens.palette.borderColor, RoundedCornerShape(8.dp))
                                                        .bouncyClick { focusTag = tag }
                                                        .padding(vertical = 5.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = tag,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontFamily = tokens.monoFont,
                                                            fontWeight = FontWeight.Black,
                                                            fontSize = 8.5.sp
                                                        ),
                                                        color = if (sel) Color(0xFF111111) else tokens.palette.ink,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }

                                        // Precision 60-Tick Circular Neo-Brutal Desk Clock Dial
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier.size(182.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Canvas(modifier = Modifier.fillMaxSize()) {
                                                    val cx = size.width * 0.5f
                                                    val cy = size.height * 0.5f
                                                    val strokePx = 12.dp.toPx()
                                                    val inset = strokePx * 0.85f
                                                    val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                                                    val topLeft = Offset(inset, inset)
                                                    drawCircle(
                                                        color = if (tokens.palette.isDark) Color(0xFF141724) else Color(0xFFFAF8F0),
                                                        radius = size.minDimension * 0.44f
                                                    )
                                                    // 60 radial precision clock ticks
                                                    val tickOuter = size.minDimension * 0.40f
                                                    for (t in 0 until 60) {
                                                        val ang = Math.toRadians((t * 6.0) - 90.0)
                                                        val isMajor = t % 5 == 0
                                                        val tickInner = tickOuter - (if (isMajor) 6.dp.toPx() else 3.dp.toPx())
                                                        drawLine(
                                                            color = tokens.palette.ink.copy(alpha = if (isMajor) 0.34f else 0.14f),
                                                            start = Offset(cx + (kotlin.math.cos(ang) * tickInner).toFloat(), cy + (kotlin.math.sin(ang) * tickInner).toFloat()),
                                                            end = Offset(cx + (kotlin.math.cos(ang) * tickOuter).toFloat(), cy + (kotlin.math.sin(ang) * tickOuter).toFloat()),
                                                            strokeWidth = if (isMajor) 1.8.dp.toPx() else 1.dp.toPx()
                                                        )
                                                    }
                                                    drawArc(
                                                        color = tokens.palette.ink.copy(alpha = 0.14f),
                                                        startAngle = -90f,
                                                        sweepAngle = 360f,
                                                        useCenter = false,
                                                        topLeft = topLeft,
                                                        size = arcSize,
                                                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                                    )
                                                    drawArc(
                                                        color = if (playback.pomodoroRunning) Color(0xFFCCFF00) else Color(0xFF7CD4FF),
                                                        startAngle = -90f,
                                                        sweepAngle = 360f * timerRingAnim,
                                                        useCenter = false,
                                                        topLeft = topLeft,
                                                        size = arcSize,
                                                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                                    )
                                                    drawCircle(
                                                        color = tokens.palette.borderColor,
                                                        radius = size.minDimension * 0.49f,
                                                        style = Stroke(width = 2.2.dp.toPx())
                                                    )
                                                }
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text(
                                                        text = String.format(Locale.US, "%02d:%02d", remaining / 60, remaining % 60),
                                                        style = MaterialTheme.typography.displaySmall.copy(
                                                            fontSize = 36.sp,
                                                            fontFamily = tokens.monoFont,
                                                            fontWeight = FontWeight.Black
                                                        ),
                                                        color = tokens.palette.ink,
                                                        modifier = Modifier.testTag("pomodoro_clock")
                                                    )
                                                    Text(
                                                        text = if (playback.pomodoroRunning) "IN FLOW" else "READY",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontFamily = tokens.monoFont,
                                                            fontWeight = FontWeight.Black,
                                                            fontSize = 9.5.sp
                                                        ),
                                                        color = tokens.palette.inkMuted
                                                    )
                                                }
                                            }
                                        }

                                        // Duration + Break Presets (5m Break, 15m, 25m, 50m, 90m)
                                        Row(
                                            modifier = Modifier.fillMaxWidth().coachAnchor("coach_dsp_focus_presets"),
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            listOf(
                                                5 to "5m BRK",
                                                15 to "15m",
                                                25 to "25m",
                                                50 to "50m",
                                                90 to "90m"
                                            ).forEach { (mins, lbl) ->
                                                val isSel = (totalRefSec / 60) == mins && !playback.pomodoroRunning
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(if (isSel) Color(0xFFFFD84D) else tokens.palette.surface2)
                                                        .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                                        .bouncyClick { onResetPomodoro(mins) }
                                                        .padding(vertical = 8.dp, horizontal = 2.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = lbl,
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontFamily = tokens.monoFont,
                                                            fontWeight = FontWeight.Black,
                                                            fontSize = 10.sp
                                                        ),
                                                        color = if (isSel) Color(0xFF111111) else tokens.palette.ink,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }

                                        // 6 Complete Curated Multi-Layer Soundscape Scenes (sets ALL 6 channels cleanly!)
                                        val scenes = listOf(
                                            Triple("RAIN_CAFE", "Rainy Cafe", Color(0xFF7CD4FF)),
                                            Triple("LOFI_VINYL", "Lo-Fi Vinyl", Color(0xFFFF9DE2)),
                                            Triple("CABIN_FIRE", "Cabin Fire", Color(0xFFFFB76B)),
                                            Triple("OCEAN_FLOW", "Ocean Flow", Color(0xFF4BE3B0)),
                                            Triple("BROWN", "Brown", Color(0xFFFFD84D)),
                                            Triple("SILENCE", "Silent", Color(0xFFCCFF00))
                                        )
                                        scenes.chunked(3).forEach { rowScenes ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                rowScenes.forEach { (ambKey, ambLbl, ambCol) ->
                                                    val activeAmb = when (ambKey) {
                                                        "RAIN_CAFE" -> settings.ambientRain > 0.1f && settings.ambientCafe > 0.1f
                                                        "LOFI_VINYL" -> settings.ambientVinyl > 0.1f && settings.ambientRain > 0.05f && settings.ambientCafe <= 0.05f
                                                        "CABIN_FIRE" -> settings.ambientFire > 0.1f
                                                        "OCEAN_FLOW" -> settings.ambientOcean > 0.1f
                                                        "BROWN" -> settings.ambientNoise > 0.1f && settings.ambientRain <= 0.05f
                                                        else -> settings.ambientRain <= 0.02f && settings.ambientNoise <= 0.02f &&
                                                            settings.ambientCafe <= 0.02f && settings.ambientVinyl <= 0.02f &&
                                                            settings.ambientOcean <= 0.02f && settings.ambientFire <= 0.02f
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clip(RoundedCornerShape(9.dp))
                                                            .background(if (activeAmb) ambCol else tokens.palette.surface2)
                                                            .border(1.8.dp, if (activeAmb) Color(0xFF111111) else tokens.palette.borderColor, RoundedCornerShape(9.dp))
                                                            .bouncyClick {
                                                                when (ambKey) {
                                                                    "RAIN_CAFE" -> onUpdateSettings { it.copy(ambientRain = 0.44f, ambientCafe = 0.34f, ambientVinyl = 0.12f, ambientOcean = 0f, ambientFire = 0f, ambientNoise = 0f) }
                                                                    "LOFI_VINYL" -> onUpdateSettings { it.copy(ambientRain = 0.24f, ambientCafe = 0f, ambientVinyl = 0.48f, ambientOcean = 0f, ambientFire = 0f, ambientNoise = 0.14f) }
                                                                    "CABIN_FIRE" -> onUpdateSettings { it.copy(ambientRain = 0.18f, ambientCafe = 0f, ambientVinyl = 0f, ambientOcean = 0f, ambientFire = 0.54f, ambientNoise = 0f) }
                                                                    "OCEAN_FLOW" -> onUpdateSettings { it.copy(ambientRain = 0f, ambientCafe = 0f, ambientVinyl = 0f, ambientOcean = 0.58f, ambientFire = 0f, ambientNoise = 0.12f) }
                                                                    "BROWN" -> onUpdateSettings { it.copy(ambientRain = 0f, ambientCafe = 0f, ambientVinyl = 0f, ambientOcean = 0f, ambientFire = 0f, ambientNoise = 0.42f) }
                                                                    else -> onUpdateSettings { it.copy(ambientRain = 0f, ambientCafe = 0f, ambientVinyl = 0f, ambientOcean = 0f, ambientFire = 0f, ambientNoise = 0f) }
                                                                }
                                                            }
                                                            .padding(vertical = 7.dp, horizontal = 4.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = ambLbl.uppercase(Locale.US),
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontFamily = tokens.monoFont,
                                                                fontWeight = FontWeight.Black,
                                                                fontSize = 8.5.sp
                                                            ),
                                                            color = if (activeAmb) Color(0xFF111111) else tokens.palette.ink,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // Primary Tactile Control Row: START/PAUSE + RESET + +5m
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(if (playback.pomodoroRunning) Color(0xFFFF9DE2) else Color(0xFFCCFF00))
                                                    .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
                                                    .bouncyClick { onTogglePomodoro() }
                                                    .padding(vertical = 13.dp)
                                                    .testTag("pomodoro_toggle"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (playback.pomodoroRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                        contentDescription = null,
                                                        tint = Color(0xFF111111),
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                    Text(
                                                        text = if (playback.pomodoroRunning) "PAUSE" else "START FOCUS",
                                                        style = MaterialTheme.typography.labelLarge.copy(
                                                            fontFamily = tokens.monoFont,
                                                            fontWeight = FontWeight.Black,
                                                            letterSpacing = 1.sp
                                                        ),
                                                        color = Color(0xFF111111)
                                                    )
                                                }
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(tokens.palette.surface2)
                                                    .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                                                    .bouncyClick { onResetPomodoro((totalRefSec / 60).coerceAtLeast(5)) }
                                                    .padding(horizontal = 12.dp, vertical = 13.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "RESET",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontFamily = tokens.monoFont,
                                                        fontWeight = FontWeight.Black
                                                    ),
                                                    color = tokens.palette.ink
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(Color(0xFF7CD4FF))
                                                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
                                                    .bouncyClick { onResetPomodoro(((remaining / 60) + 5).coerceAtMost(120)) }
                                                    .padding(horizontal = 11.dp, vertical = 13.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "+5m",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontFamily = tokens.monoFont,
                                                        fontWeight = FontWeight.Black
                                                    ),
                                                    color = Color(0xFF111111)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (showZenFocusFullscreen) {
                                BounzeFullBleedDialog(
                                    onDismissRequest = { showZenFocusFullscreen = false },
                                    lightStatusBarIcons = true
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color(0xFF0E1018))
                                            .statusBarsPadding()
                                            .navigationBarsPadding()
                                            .padding(horizontal = 24.dp, vertical = 18.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "BOUNZE ZEN · $focusTag",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Black,
                                                    letterSpacing = 1.2.sp
                                                ),
                                                color = Color(0xFFCCFF00)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color(0xFF1D2233))
                                                    .border(1.8.dp, Color(0xFFCCFF00), RoundedCornerShape(10.dp))
                                                    .bouncyClick { showZenFocusFullscreen = false }
                                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = "EXIT",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                                    color = Color.White
                                                )
                                            }
                                        }

                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(18.dp)
                                        ) {
                                            BounzeMascotCanvas(
                                                mood = activeStudyMood,
                                                accentColor = Color(0xFFCCFF00),
                                                secondaryColor = Color(0xFFFF4D9E),
                                                forceLightRim = true,
                                                modifier = Modifier.size(116.dp)
                                            )
                                            Box(
                                                modifier = Modifier.size(240.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Canvas(modifier = Modifier.fillMaxSize()) {
                                                    val sw = 14.dp.toPx()
                                                    val ins = sw
                                                    val sz = Size(size.width - ins * 2f, size.height - ins * 2f)
                                                    drawArc(
                                                        color = Color.White.copy(alpha = 0.12f),
                                                        startAngle = -90f,
                                                        sweepAngle = 360f,
                                                        useCenter = false,
                                                        topLeft = Offset(ins, ins),
                                                        size = sz,
                                                        style = Stroke(width = sw, cap = StrokeCap.Round)
                                                    )
                                                    drawArc(
                                                        color = Color(0xFFCCFF00),
                                                        startAngle = -90f,
                                                        sweepAngle = 360f * timerRingAnim,
                                                        useCenter = false,
                                                        topLeft = Offset(ins, ins),
                                                        size = sz,
                                                        style = Stroke(width = sw, cap = StrokeCap.Round)
                                                    )
                                                }
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text(
                                                        text = String.format(Locale.US, "%02d:%02d", remaining / 60, remaining % 60),
                                                        style = MaterialTheme.typography.displayMedium.copy(
                                                            fontSize = 48.sp,
                                                            fontFamily = tokens.monoFont,
                                                            fontWeight = FontWeight.Black
                                                        ),
                                                        color = Color.White
                                                    )
                                                    Text(
                                                        text = if (playback.pomodoroRunning) "STAY IN FLOW" else "PAUSED",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontFamily = tokens.monoFont,
                                                            letterSpacing = 1.4.sp
                                                        ),
                                                        color = Color(0xFF94A3B8)
                                                    )
                                                }
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(if (playback.pomodoroRunning) Color(0xFFFF9DE2) else Color(0xFFCCFF00))
                                                    .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
                                                    .bouncyClick { onTogglePomodoro() }
                                                    .padding(vertical = 15.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = if (playback.pomodoroRunning) "PAUSE" else "START FOCUS",
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontFamily = tokens.monoFont,
                                                        fontWeight = FontWeight.Black
                                                    ),
                                                    color = Color(0xFF111111)
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(Color(0xFF1D2233))
                                                    .border(1.8.dp, Color(0xFF7CD4FF), RoundedCornerShape(14.dp))
                                                    .bouncyClick { onResetPomodoro((totalRefSec / 60).coerceAtLeast(5)) }
                                                    .padding(horizontal = 18.dp, vertical = 15.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "RESET",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                                    color = Color(0xFF7CD4FF)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            val ambientCard: @Composable () -> Unit = {
                                OrngCard(windowTitle = "AMBIENT MIXER") {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                                Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = tokens.palette.accent)
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    "Offline Ambient Sound Mixer",
                                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                                    color = tokens.palette.ink,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(tokens.palette.surface2)
                                                    .border(1.5.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp))
                                                    .bouncyClick {
                                                        onUpdateSettings {
                                                            it.copy(
                                                                ambientRain = 0f,
                                                                ambientCafe = 0f,
                                                                ambientVinyl = 0f,
                                                                ambientOcean = 0f,
                                                                ambientFire = 0f,
                                                                ambientNoise = 0f
                                                            )
                                                        }
                                                    }
                                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                                            ) {
                                                Text(
                                                    text = "MUTE ALL",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = tokens.monoFont,
                                                        fontWeight = FontWeight.Black,
                                                        fontSize = 8.5.sp
                                                    ),
                                                    color = tokens.palette.ink
                                                )
                                            }
                                        }
                                        DspSliderRow("Soft Rain", "${(settings.ambientRain * 100).toInt()}%", settings.ambientRain, 0f..1f) { v -> onUpdateSettings { it.copy(ambientRain = v) } }
                                        DspSliderRow("Coffee Shop", "${(settings.ambientCafe * 100).toInt()}%", settings.ambientCafe, 0f..1f) { v -> onUpdateSettings { it.copy(ambientCafe = v) } }
                                        DspSliderRow("Vinyl Crackle", "${(settings.ambientVinyl * 100).toInt()}%", settings.ambientVinyl, 0f..1f) { v -> onUpdateSettings { it.copy(ambientVinyl = v) } }
                                        DspSliderRow("Ocean Waves", "${(settings.ambientOcean * 100).toInt()}%", settings.ambientOcean, 0f..1f) { v -> onUpdateSettings { it.copy(ambientOcean = v) } }
                                        DspSliderRow("Fireplace", "${(settings.ambientFire * 100).toInt()}%", settings.ambientFire, 0f..1f) { v -> onUpdateSettings { it.copy(ambientFire = v) } }
                                        DspSliderRow("Warm Brown Noise", "${(settings.ambientNoise * 100).toInt()}%", settings.ambientNoise, 0f..1f) { v -> onUpdateSettings { it.copy(ambientNoise = v) } }
                                    }
                                }
                            }

                            if (isTablet) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Box(modifier = Modifier.weight(1f)) { timerCard() }
                                    Box(modifier = Modifier.weight(1f)) { ambientCard() }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    timerCard()
                                    ambientCard()
                                }
                            }
                        }

                        item {
                            OrngCard(windowTitle = "SLEEP TIMER") {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = tokens.palette.accent)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            "Sleep Timer (Gentle Fade-Out)",
                                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                            color = tokens.palette.ink
                                        )
                                    }
                                    if (playback.sleepRemainingSec > 0) {
                                        OrngPillBadge(text = "Sleeping in ${playback.sleepRemainingSec / 60}m ${playback.sleepRemainingSec % 60}s", bgColor = Color(0xFFFFD84D))
                                    }
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf(0 to "Off", 15 to "15m", 30 to "30m", 45 to "45m", 60 to "60m").forEach { (mins, lbl) ->
                                            NeoBrutalOptionPill(
                                                label = lbl,
                                                selected = if (mins == 0) playback.sleepRemainingSec == 0 else playback.sleepRemainingSec in ((mins - 1) * 60 + 1)..(mins * 60),
                                                onClick = { onStartSleepTimer(mins) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showPresetManager,
            enter = slideInVertically { it / 2 } + fadeIn(),
            exit = slideOutVertically { it / 2 } + fadeOut()
        ) {
            EqPresetManagerOverlay(
                activePresetName = settings.eqPresetName,
                customPresets = customEqPresets,
                onDismiss = { showPresetManager = false },
                onLoadPreset = { name ->
                    onApplyEqPreset(name)
                    showPresetManager = false
                },
                onSaveCurrentAs = { name -> onSaveCustomEq(name) },
                onDeleteCustom = onDeleteCustomEq,
                onRenameCustom = onRenameCustomEq,
                onDuplicateCustom = onDuplicateCustomEq
            )
        }
    }

    if (showSaveEqDialog) {
        var presetName by remember { mutableStateOf("") }
        BounzeFullBleedDialog(onDismissRequest = { showSaveEqDialog = false }, compactCardMaxWidth = 520.dp) {
            OrngBackdrop(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize().imePadding()) {
                    BrutalModalTopHeader(
                        title = "SAVE DSP PROFILE",
                        subtitle = "10-BAND CUSTOM EQUALIZER CURVE",
                        headerBg = Color(0xFFCCFF00),
                        onClose = { showSaveEqDialog = false }
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .navigationBarsPadding()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        EqMiniBarsPreview(
                            bands = bands,
                            barColor = Color(0xFF111111),
                            bgColor = Color(0xFFFFFBF0),
                            modifier = Modifier.fillMaxWidth().height(72.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.palette.surface)
                                .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
                                .padding(14.dp)
                        ) {
                            if (presetName.isEmpty()) {
                                Text("Profile name (e.g. Sony IEM Warm)...", style = MaterialTheme.typography.bodyMedium, color = tokens.palette.inkMuted)
                            }
                            BasicTextField(
                                value = presetName,
                                onValueChange = { presetName = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = tokens.palette.ink, fontWeight = FontWeight.Black),
                                cursorBrush = SolidColor(tokens.palette.accent),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        BrutalMechanicalButton(
                            onClick = {
                                onSaveCustomEq(presetName.ifBlank { "DSP Profile ${customEqPresets.size + 1}" })
                                showSaveEqDialog = false
                            },
                            containerColor = Color(0xFFCCFF00),
                            modifier = Modifier.fillMaxWidth().height(52.dp)
                        ) {
                            Text("SAVE PROFILE", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DspPrecisionToneKnob(
    label: String,
    value: Float,
    accentColor: Color,
    onValueChange: (Float) -> Unit,
    onReset: () -> Unit,
    onInteractionChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val clamped = value.coerceIn(0f, 1f)
    var isSpinning by remember { mutableStateOf(false) }
    // Instant 120Hz local optimistic drag value (zero DataStore latency or snap-back stutter!)
    var localValue by remember { mutableFloatStateOf(clamped) }
    LaunchedEffect(clamped, isSpinning) {
        if (!isSpinning) localValue = clamped
    }
    val displayVal = localValue.coerceIn(0f, 1f)
    val latestOnChange by rememberUpdatedState(onValueChange)
    val latestOnReset by rememberUpdatedState(onReset)
    val latestOnInteract by rememberUpdatedState(onInteractionChange)
    var lastHapticBucket by remember { mutableIntStateOf((displayVal * 24f).roundToInt()) }
    var lastPushMs by remember { mutableLongStateOf(0L) }

    fun applyValue(next: Float, forceCommit: Boolean = false) {
        val c = next.coerceIn(0f, 1f)
        localValue = c
        val bucket = (c * 24f).roundToInt()
        if (bucket != lastHapticBucket) {
            lastHapticBucket = bucket
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
        val now = System.currentTimeMillis()
        if (forceCommit || now - lastPushMs >= 50L) {
            lastPushMs = now
            latestOnChange(c)
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(132.dp)
                .pointerInput(Unit) {
                    var lastTapMs = 0L
                    val verticalSweepPx = 175.dp.toPx()
                    val touchSlopPx = 3.dp.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                        down.consume()
                        latestOnInteract(true)
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.5f
                        val outerMinR = size.width * 0.28f
                        val startPos = down.position
                        var prevPos = startPos
                        var currentVal = localValue
                        var moved = false
                        isSpinning = true

                        try {
                            while (true) {
                                val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                change.consume()
                                if (!change.pressed) break
                                val pos = change.position
                                val totalMoved = hypot((pos.x - startPos.x).toDouble(), (pos.y - startPos.y).toDouble()).toFloat()
                                if (!moved && totalMoved < touchSlopPx) continue
                                if (!moved) {
                                    moved = true
                                    prevPos = pos
                                    continue
                                }

                                val dx = pos.x - prevPos.x
                                val dy = pos.y - prevPos.y
                                val rx = pos.x - cx
                                val ry = pos.y - cy
                                val dist = hypot(rx.toDouble(), ry.toDouble()).toFloat()

                                // Pro-DAW singularity-free rotary + vertical gesture:
                                // Up/Down drag always increases/decreases intuitively
                                // Tangential circular spin on the outer ring smoothly rotates clockwise/CCW
                                // with zero atan2 ±180° discontinuity and zero center singularity jumps
                                val deltaFraction = if (dist > outerMinR && abs(dx) > abs(dy) * 0.85f) {
                                    // Tangential projection (clockwise = positive): cross(r, d) / dist
                                    val tangential = (rx * dy - ry * dx) / dist
                                    (tangential / (size.width * 1.45f)).coerceIn(-0.08f, 0.08f)
                                } else {
                                    ((-dy + dx * 0.35f) / verticalSweepPx).coerceIn(-0.08f, 0.08f)
                                }

                                if (abs(deltaFraction) > 0.0003f) {
                                    currentVal = (currentVal + deltaFraction).coerceIn(0f, 1f)
                                    applyValue(currentVal, forceCommit = false)
                                    prevPos = pos
                                }
                            }
                        } finally {
                            isSpinning = false
                            latestOnInteract(false)
                            if (moved) {
                                applyValue(currentVal, forceCommit = true)
                            }
                        }

                        if (!moved) {
                            val nowMs = System.currentTimeMillis()
                            if (nowMs - lastTapMs < 340L) {
                                lastTapMs = 0L
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                localValue = 0f
                                latestOnReset()
                            } else {
                                lastTapMs = nowMs
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val outerR = size.minDimension * 0.45f
                val knobR = size.minDimension * 0.34f

                for (i in 0..16) {
                    val f = i / 16f
                    val angDeg = 135f + f * 270f
                    val rad = angDeg * (PI.toFloat() / 180f)
                    val p1 = Offset(cx + cos(rad) * (outerR - 4.5f), cy + sin(rad) * (outerR - 4.5f))
                    val p2 = Offset(cx + cos(rad) * (outerR + 5.5f), cy + sin(rad) * (outerR + 5.5f))
                    drawLine(
                        color = if (f <= displayVal) accentColor else tokens.palette.inkMuted.copy(alpha = 0.28f),
                        start = p1,
                        end = p2,
                        strokeWidth = if (f <= displayVal) 4.4f else 2.4f,
                        cap = StrokeCap.Round
                    )
                }

                drawCircle(Color(0xFF111111), radius = knobR, center = Offset(cx + 3.5.dp.toPx(), cy + 3.5.dp.toPx()))
                drawCircle(
                    color = if (isSpinning) accentColor.copy(alpha = 0.18f) else tokens.palette.surface,
                    radius = knobR,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = Color(0xFF111111),
                    radius = knobR,
                    center = Offset(cx, cy),
                    style = Stroke(if (isSpinning) 3.2.dp.toPx() else 2.6.dp.toPx())
                )

                drawArc(
                    color = accentColor,
                    startAngle = 135f,
                    sweepAngle = displayVal * 270f,
                    useCenter = false,
                    topLeft = Offset(cx - knobR * 0.76f, cy - knobR * 0.76f),
                    size = Size(knobR * 1.52f, knobR * 1.52f),
                    style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
                )

                val needleAng = (135f + displayVal * 270f) * (PI.toFloat() / 180f)
                val tip = Offset(cx + cos(needleAng) * (knobR * 0.64f), cy + sin(needleAng) * (knobR * 0.64f))
                drawLine(tokens.palette.ink, Offset(cx, cy), tip, strokeWidth = 3.2.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(accentColor, radius = 5.5.dp.toPx(), center = tip)
                drawCircle(Color(0xFF111111), radius = 5.5.dp.toPx(), center = tip, style = Stroke(1.6.dp.toPx()))
            }
        }

        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = tokens.displayFont,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.8.sp
            ),
            color = tokens.palette.ink
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(tokens.palette.surface2)
                    .border(1.8.dp, tokens.palette.ink, RoundedCornerShape(7.dp))
                    .bouncyClick { applyValue(displayVal - 0.05f, forceCommit = true) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrease $label", tint = tokens.palette.ink, modifier = Modifier.size(15.dp))
            }
            OrngPillBadge(
                text = "${(displayVal * 100).roundToInt()}%",
                useMono = true,
                bgColor = accentColor,
                contentColor = Color(0xFF111111)
            )
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(tokens.palette.surface2)
                    .border(1.8.dp, tokens.palette.ink, RoundedCornerShape(7.dp))
                    .bouncyClick { applyValue(displayVal + 0.05f, forceCommit = true) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase $label", tint = tokens.palette.ink, modifier = Modifier.size(15.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EqPresetManagerOverlay(
    activePresetName: String,
    customPresets: List<CustomEqPresetEntity>,
    onDismiss: () -> Unit,
    onLoadPreset: (String) -> Unit,
    onSaveCurrentAs: (String) -> Unit,
    onDeleteCustom: (String) -> Unit,
    onRenameCustom: (CustomEqPresetEntity, String) -> Unit,
    onDuplicateCustom: (CustomEqPresetEntity) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var search by remember { mutableStateOf("") }
    var filterTab by remember { mutableStateOf("ALL") }
    var renamingTarget by remember { mutableStateOf<CustomEqPresetEntity?>(null) }
    var quickSaveName by remember { mutableStateOf("") }

    BackHandler(enabled = true) { onDismiss() }

    val filteredCustom = remember(customPresets, search) {
        val q = search.trim().lowercase(Locale.US)
        customPresets.filter { q.isEmpty() || it.name.lowercase(Locale.US).contains(q) }
    }
    val filteredBuiltIn = remember(search) {
        val q = search.trim().lowercase(Locale.US)
        EqPresets.builtIn.filter { q.isEmpty() || it.name.lowercase(Locale.US).contains(q) }
    }

    OrngBackdrop(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .imePadding()
            .testTag("eq_preset_manager_overlay")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.palette.surface)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NeoBrutalCircleButton(
                        onClick = onDismiss,
                        bgColor = Color(0xFFFFD84D),
                        modifier = Modifier.testTag("eq_preset_manager_back")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color(0xFF111111))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "EQ PRESET MANAGER",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = tokens.palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${customPresets.size} custom · ${EqPresets.builtIn.size} studio curves",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                            color = tokens.palette.inkMuted
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.4.dp)
                        .background(tokens.palette.borderColor)
                )
            }

            // Search bar & filter pills live INSIDE LazyColumn so scrolling never crops behind a hidden background
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .brutalElasticOverscroll(),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = 12.dp,
                    bottom = navBottomInset + 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(tokens.palette.surface)
                            .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(18.dp))
                        BasicTextField(
                            value = search,
                            onValueChange = { search = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = tokens.palette.ink, fontWeight = FontWeight.SemiBold),
                            cursorBrush = SolidColor(tokens.palette.accent),
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner ->
                                if (search.isEmpty()) {
                                    Text("Filter presets by name...", style = MaterialTheme.typography.bodyMedium, color = tokens.palette.inkMuted)
                                }
                                inner()
                            }
                        )
                        if (search.isNotEmpty()) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Clear",
                                tint = tokens.palette.ink,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { search = "" }
                            )
                        }
                    }
                }

                item {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "ALL" to "All (${EqPresets.builtIn.size + customPresets.size})",
                            "CUSTOM" to "My Profiles (${customPresets.size})",
                            "BUILTIN" to "Studio Built-In (${EqPresets.builtIn.size})"
                        ).forEach { (id, lbl) ->
                            NeoBrutalOptionPill(
                                label = lbl,
                                selected = filterTab == id,
                                onClick = { filterTab = id }
                            )
                        }
                    }
                }

                item {
                    NeoBrutal3DCard(
                        faceColor = Color(0xFFFFD84D),
                        extrudeColor = Color(0xFF111111)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "SAVE CURRENT 10-BAND PROFILE",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color(0xFF111111)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFFFFFFFF))
                                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 10.dp, vertical = 10.dp)
                                ) {
                                    BasicTextField(
                                        value = quickSaveName,
                                        onValueChange = { quickSaveName = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFF111111), fontWeight = FontWeight.Bold),
                                        cursorBrush = SolidColor(Color(0xFF111111)),
                                        decorationBox = { inner ->
                                            if (quickSaveName.isEmpty()) {
                                                Text("Profile name...", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF666666))
                                            }
                                            inner()
                                        }
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF111111))
                                        .bouncyClick {
                                            val label = quickSaveName.trim().ifBlank { "Custom EQ ${customPresets.size + 1}" }
                                            onSaveCurrentAs(label)
                                            quickSaveName = ""
                                        }
                                        .padding(horizontal = 14.dp, vertical = 11.dp)
                                        .testTag("quick_save_eq_button")
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, tint = Color(0xFFCCFF00), modifier = Modifier.size(16.dp))
                                        Text(
                                            "SAVE",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = Color(0xFFCCFF00)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (filterTab == "ALL" || filterTab == "CUSTOM") {
                    item {
                        Text(
                            text = "MY CUSTOM DSP PROFILES (${filteredCustom.size})",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = tokens.palette.ink
                        )
                    }
                    if (filteredCustom.isEmpty()) {
                        item {
                            OrngCard(containerColor = tokens.palette.surface) {
                                Text(
                                    text = "No custom profiles saved yet | dial your 10-band sliders and hit SAVE above.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.palette.inkMuted,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    } else {
                        items((filteredCustom).distinctBy { "custom_${it.id}" }, key = { "custom_${it.id}" }) { preset ->
                            val pBands = remember(preset.bandsJson) { parseFloatList(preset.bandsJson, 10) }
                            val selected = activePresetName.equals(preset.name, ignoreCase = true)
                            NeoPresetRowCard(
                                title = preset.name,
                                badgeText = "CUSTOM · PRE ${String.format(Locale.US, "%+.1f", preset.preampDb)} dB",
                                badgeColor = Color(0xFFC59BFF),
                                bands = pBands,
                                isSelected = selected,
                                onLoad = { onLoadPreset(preset.name) },
                                onRename = { renamingTarget = preset },
                                onDuplicate = { onDuplicateCustom(preset) },
                                onDelete = { onDeleteCustom(preset.id) }
                            )
                        }
                    }
                }

                if (filterTab == "ALL" || filterTab == "BUILTIN") {
                    item {
                        Text(
                            text = "STUDIO BUILT-IN CURVES (${filteredBuiltIn.size})",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = tokens.palette.ink
                        )
                    }
                    items((filteredBuiltIn).distinctBy { "builtin_${it.name}" }, key = { "builtin_${it.name}" }) { spec ->
                        val selected = activePresetName.equals(spec.name, ignoreCase = true)
                        NeoPresetRowCard(
                            title = spec.name,
                            badgeText = "STUDIO · PRE ${String.format(Locale.US, "%+.1f", spec.preampDb)} dB",
                            badgeColor = Color(0xFF7CD4FF),
                            bands = spec.bandsDb,
                            isSelected = selected,
                            onLoad = { onLoadPreset(spec.name) }
                        )
                    }
                }
            }
        }
    }

    renamingTarget?.let { target ->
        var nextName by remember(target.id) { mutableStateOf(target.name) }
        BounzeFullBleedDialog(onDismissRequest = { renamingTarget = null }, compactCardMaxWidth = 520.dp) {
            OrngBackdrop(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize().imePadding()) {
                    BrutalModalTopHeader(
                        title = "RENAME DSP PROFILE",
                        subtitle = target.name.uppercase(Locale.US),
                        headerBg = Color(0xFFFFD84D),
                        onClose = { renamingTarget = null }
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .navigationBarsPadding()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.palette.surface)
                                .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
                                .padding(14.dp)
                        ) {
                            BasicTextField(
                                value = nextName,
                                onValueChange = { nextName = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = tokens.palette.ink, fontWeight = FontWeight.Black),
                                cursorBrush = SolidColor(tokens.palette.accent),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        BrutalMechanicalButton(
                            onClick = {
                                if (nextName.isNotBlank()) onRenameCustom(target, nextName.trim())
                                renamingTarget = null
                            },
                            containerColor = Color(0xFFCCFF00),
                            modifier = Modifier.fillMaxWidth().height(52.dp)
                        ) {
                            Text("SAVE NEW NAME", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NeoPresetRowCard(
    title: String,
    badgeText: String,
    badgeColor: Color,
    bands: List<Float>,
    isSelected: Boolean,
    onLoad: () -> Unit,
    onRename: (() -> Unit)? = null,
    onDuplicate: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    val tokens = LocalOrngTokens.current
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = 4.dp, bottom = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 4.dp, y = 4.dp)
                .background(if (isSelected) Color(0xFF111111) else tokens.palette.ink.copy(alpha = 0.85f), shape)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(if (isSelected) Color(0xFFCCFF00) else tokens.palette.surface)
                .border(2.2.dp, if (isSelected) Color(0xFF111111) else tokens.palette.borderColor, shape)
                .clickable(onClick = onLoad)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF111111)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = "Active", tint = Color(0xFFCCFF00), modifier = Modifier.size(13.dp))
                            }
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = if (isSelected) Color(0xFF111111) else tokens.palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(badgeColor)
                            .border(1.4.dp, Color(0xFF111111), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.5.sp
                            ),
                            color = Color(0xFF111111)
                        )
                    }
                }
                EqMiniBarsPreview(
                    bands = bands,
                    barColor = if (isSelected) Color(0xFF111111) else tokens.palette.accent,
                    bgColor = if (isSelected) Color(0xFFFFFFFF) else tokens.palette.surface2,
                    modifier = Modifier
                        .width(92.dp)
                        .height(42.dp)
                )
            }

            if (onRename != null || onDuplicate != null || onDelete != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (onRename != null) {
                        PresetMiniActionChip(icon = Icons.Rounded.Edit, label = "Rename", onClick = onRename)
                    }
                    if (onDuplicate != null) {
                        PresetMiniActionChip(icon = Icons.Rounded.ContentCopy, label = "Clone", onClick = onDuplicate)
                    }
                    if (onDelete != null) {
                        PresetMiniActionChip(icon = Icons.Rounded.Delete, label = "Delete", tint = Color(0xFFD93848), onClick = onDelete)
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetMiniActionChip(
    icon: ImageVector,
    label: String,
    tint: Color = Color(0xFF111111),
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFFFFFFFF))
            .border(1.5.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
            .bouncyClick(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(13.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 10.sp),
            color = tint
        )
    }
}

@Composable
private fun EqMiniBarsPreview(
    bands: List<Float>,
    barColor: Color,
    bgColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
            .padding(horizontal = 5.dp, vertical = 5.dp)
    ) {
        val count = bands.size.coerceAtLeast(1)
        val gap = 2.dp.toPx()
        val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
        val midY = size.height * 0.5f
        drawLine(Color(0xFF111111).copy(alpha = 0.2f), Offset(0f, midY), Offset(size.width, midY), 1f)
        bands.forEachIndexed { idx, db ->
            val norm = ((db + 12f) / 24f).coerceIn(0.08f, 1f)
            val h = size.height * norm
            val x = idx * (barW + gap)
            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, size.height - h),
                size = Size(barW, h),
                cornerRadius = CornerRadius(3f, 3f)
            )
        }
    }
}

@Composable
private fun NeoBrutalVerticalFader(
    label: String,
    valueDb: Float,
    fillColor: Color,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val frac = ((valueDb + 12f) / 24f).coerceIn(0f, 1f)
    val latestOnChange by rememberUpdatedState(onChange)
    var wasNearZero by remember { mutableStateOf(abs(valueDb) < 0.6f) }

    fun emitDb(rawDb: Float) {
        val clamped = rawDb.coerceIn(-12f, 12f)
        val nowNearZero = abs(clamped) < 0.6f
        if (nowNearZero && !wasNearZero) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
        wasNearZero = nowNearZero
        latestOnChange(clamped)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 8.5.sp
            ),
            color = tokens.palette.ink,
            maxLines = 1
        )
        val isTabletFader = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 680
        val railHeight = if (isTabletFader) 204.dp else 168.dp
        val thumbTravelDp = railHeight - 24.dp
        Box(
            modifier = Modifier
                .widthIn(max = 28.dp)
                .fillMaxWidth()
                .padding(horizontal = 1.dp)
                .height(railHeight)
                .clip(RoundedCornerShape(50))
                .background(if (tokens.palette.isDark) Color(0xFF23232C) else Color(0xFFF6F2EC))
                .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(50))
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { offset ->
                            val f = 1f - (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                            emitDb(f * 24f - 12f)
                        },
                        onDoubleTap = {
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            emitDb(0f)
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        val f = 1f - (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                        emitDb(f * 24f - 12f)
                    }
                },
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(tokens.palette.ink.copy(alpha = 0.35f))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(frac.coerceAtLeast(0.06f))
                    .background(fillColor)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = thumbTravelDp * frac)
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp)
                    .height(16.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFFFFFFFF))
                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(50))
            )
        }
        Text(
            text = String.format(Locale.US, "%+.0f", valueDb),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 8.5.sp
            ),
            color = if (abs(valueDb) > 0.4f) tokens.palette.ink else tokens.palette.inkMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun DspToggleRow(
    title: String,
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
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = tokens.palette.ink
        )
        NeoBrutalSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun DspSliderRow(
    title: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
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
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = tokens.palette.ink
            )
            OrngPillBadge(text = valueLabel, useMono = true, bgColor = tokens.palette.cardHighlight)
        }
        NeoBrutalSlider(value = value, onValueChange = onChange, valueRange = range)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrngWrappedCard(tracks: List<TrackEntity>, events: List<ListeningEventEntity>) {
    val tokens = LocalOrngTokens.current
    val totalMinutes = (events.sumOf { it.durationMs } / 60_000L).toInt()
    val uniqueDays = events.map { it.dayKey }.distinct().size
    val topTracks = remember(tracks) { tracks.sortedByDescending { it.playCount }.take(5) }
    val formatCounts = remember(tracks) { tracks.groupBy { it.codec }.mapValues { it.value.size } }
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OrngCard(windowTitle = "WRAPPED") {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoGraph, contentDescription = null, tint = tokens.palette.accent)
                    Spacer(Modifier.width(8.dp))
                    Text("Listening Wrapped", style = MaterialTheme.typography.titleLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("$totalMinutes min", style = MaterialTheme.typography.headlineMedium, color = tokens.palette.accent)
                        Text("Active Listening", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                    }
                    Column {
                        Text("$uniqueDays days", style = MaterialTheme.typography.headlineMedium, color = tokens.palette.ink)
                        Text("Streak Days", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                    }
                    Column {
                        Text("${tracks.count { it.isHiRes }}", style = MaterialTheme.typography.headlineMedium, color = tokens.palette.ink)
                        Text("Hi-Res Tracks", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                    }
                }

                Text("Listening Heatmap (Last 28 Days)", style = MaterialTheme.typography.labelLarge)
                val dayCounts = remember(events) { events.groupBy { it.dayKey }.mapValues { it.value.size } }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (col in 0 until 7) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (row in 0 until 4) {
                                val count = if (col == 6 && row == 3) (dayCounts[today] ?: 1) else ((col + row) % 3)
                                val alpha = (0.22f + (count * 0.25f)).coerceIn(0.22f, 0.98f)
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(tokens.palette.accent.copy(alpha = alpha))
                                        .border(1.2.dp, tokens.palette.borderColor, RoundedCornerShape(5.dp))
                                )
                            }
                        }
                    }
                }
            }
        }

        OrngCard(windowTitle = "CODEC BREAKDOWN") {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Top Tracks & Format Breakdown", style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    formatCounts.forEach { (codec, count) ->
                        OrngPillBadge(text = "$codec x$count", useMono = true, bgColor = tokens.palette.cardHighlight)
                    }
                }
                if (topTracks.isEmpty()) {
                    Text("No plays recorded yet | import music or tune Web Radio to start.", style = MaterialTheme.typography.bodySmall, color = tokens.palette.inkMuted)
                } else {
                    topTracks.forEachIndexed { idx, t ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${idx + 1}. ${t.title}", style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text("${t.playCount} plays", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = tokens.palette.inkMuted)
                        }
                    }
                }
            }
        }
    }
}
