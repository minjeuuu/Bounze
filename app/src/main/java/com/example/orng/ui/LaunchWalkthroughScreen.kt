package com.example.orng.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.data.OrngSettingsState
import com.example.orng.data.SeekbarStyle
import com.example.orng.lyrics.LyricsTranslator
import com.example.ui.theme.LocalOrngTokens
import com.example.ui.theme.OrngThemes
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LaunchWalkthroughScreen(
    settings: OrngSettingsState,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit,
    onSelectTheme: (String) -> Unit,
    onFinishWalkthrough: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    var step by remember { mutableIntStateOf(0) } // 0..5
    var demoProgress by remember { mutableFloatStateOf(0.42f) }
    var demoPlaying by remember { mutableStateOf(true) }
    val totalSteps = 6

    LaunchedEffect(step, demoPlaying) {
        if (step == 2 && demoPlaying) {
            while (step == 2 && demoPlaying) {
                demoProgress = (demoProgress + 0.008f) % 1f
                delay(45L)
            }
        }
    }

    val stepAccents = remember {
        listOf(
            Color(0xFFCCFF00),
            Color(0xFFFF9DE2),
            Color(0xFF7CD4FF),
            Color(0xFFFFD84D),
            Color(0xFF8CFF9B),
            Color(0xFFC7B8FF)
        )
    }
    val stepTitles = remember {
        listOf(
            "WELCOME TO BOUNZE!",
            "THEME, TIME & PALETTE",
            "CHOOSE YOUR SEEKBAR",
            "DIAL THE AUDIO ENGINE",
            "LYRICS & KARAOKE",
            "READY TO SPIN"
        )
    }
    val activeAccent = stepAccents[step.coerceIn(0, stepAccents.lastIndex)]
    val progressFrac by animateFloatAsState(
        targetValue = (step + 1).toFloat() / totalSteps.toFloat(),
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "walkthrough_progress"
    )

    val demoPeaksJson = remember {
        "[0.25,0.42,0.68,0.84,0.52,0.91,0.74,0.36,0.61,0.88,0.95,0.72,0.48,0.64,0.86,0.55,0.38,0.79,0.92,0.66,0.44,0.71,0.85,0.59,0.31,0.62,0.89,0.77,0.46,0.83,0.96,0.69,0.51,0.75,0.82,0.41]"
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag("launch_walkthrough_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 680.dp
        val horizPad = if (isWide) 28.dp else 16.dp

        Column(
            modifier = Modifier
                .widthIn(max = 860.dp)
                .fillMaxSize()
        ) {
            // 1. solid neo-brutalist header with interactive step pills
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(activeAccent)
                    .statusBarsPadding()
                    .displayCutoutPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizPad, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SETUP · 0${step + 1} / 0$totalSteps",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            ),
                            color = Color(0xFF282433)
                        )
                        Text(
                            text = stepTitles[step],
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = Color(0xFF111111),
                            softWrap = true
                        )
                    }
                    BounzeMascotCanvas(
                        mood = when (step) {
                            0 -> BounzyMood.WAVE_GREETING
                            1 -> BounzyMood.PAINTING_STUDIO
                            2 -> BounzyMood.DJ_SCRATCH
                            3 -> BounzyMood.SINGING_KARAOKE
                            else -> BounzyMood.CELEBRATE
                        },
                        accentColor = Color(0xFFCCFF00),
                        secondaryColor = Color(0xFFFF9DE2),
                        modifier = Modifier.size(54.dp)
                    )
                }

                // Tappable Step Indicators
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizPad)
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    for (i in 0 until totalSteps) {
                        val isDone = i < step
                        val isCurrent = i == step
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(22.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    when {
                                        isCurrent -> Color(0xFF111111)
                                        isDone -> Color(0xFF111111).copy(alpha = 0.22f)
                                        else -> Color(0x33FFFFFF)
                                    }
                                )
                                .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(6.dp))
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    step = i
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "0${i + 1}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.sp
                                ),
                                color = if (isCurrent) activeAccent else Color(0xFF111111)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizPad)
                        .padding(bottom = 10.dp)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0x33111111))
                        .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(4.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFrac)
                            .fillMaxHeight()
                            .background(Color(0xFF111111))
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.6.dp)
                        .background(Color(0xFF111111))
                )
            }

            // 2. interactive step stage
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val forward = targetState >= initialState
                    val enter = slideInHorizontally(
                        spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
                    ) { if (forward) it / 2 else -it / 2 } + fadeIn(tween(180))
                    val exit = slideOutHorizontally(tween(150)) { if (forward) -it / 3 else it / 3 } + fadeOut(tween(130))
                    enter togetherWith exit
                },
                modifier = Modifier.weight(1f),
                label = "walkthrough_step_anim"
            ) { activeStep ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = horizPad, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    when (activeStep) {
                        0 -> WalkthroughWelcomeStep()
                        1 -> WalkthroughThemeAndBackdropStep(
                            settings = settings,
                            onSelectTheme = {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                onSelectTheme(it)
                            },
                            onUpdateSettings = onUpdateSettings
                        )
                        2 -> WalkthroughSeekbarStep(
                            settings = settings,
                            demoProgress = demoProgress,
                            demoPlaying = demoPlaying,
                            demoPeaksJson = demoPeaksJson,
                            onToggleDemoPlay = { demoPlaying = !demoPlaying },
                            onSeekDemo = { demoProgress = it },
                            onUpdateSettings = onUpdateSettings
                        )
                        3 -> WalkthroughAudioEngineStep(
                            settings = settings,
                            onUpdateSettings = onUpdateSettings
                        )
                        4 -> WalkthroughLyricsStep(
                            settings = settings,
                            onUpdateSettings = onUpdateSettings
                        )
                        else -> WalkthroughReadyStep(
                            settings = settings,
                            paletteName = tokens.palette.name
                        )
                    }
                }
            }

            // 3. solid bottom navigation bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.palette.surface)
                    .navigationBarsPadding()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.4.dp)
                        .background(tokens.palette.ink)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizPad, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (step > 0) {
                        BrutalMechanicalButton(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                step--
                            },
                            containerColor = tokens.palette.surface2,
                            modifier = Modifier.weight(0.75f).height(54.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.palette.ink, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "BACK",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = tokens.palette.ink
                                )
                            }
                        }
                    }

                    BrutalMechanicalButton(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            if (step < totalSteps - 1) {
                                step++
                            } else {
                                onFinishWalkthrough()
                            }
                        },
                        containerColor = if (step == totalSteps - 1) Color(0xFFCCFF00) else activeAccent,
                        modifier = Modifier
                            .weight(1.4f)
                            .height(54.dp)
                            .testTag(if (step == totalSteps - 1) "walkthrough_finish_btn" else "walkthrough_next_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (step == totalSteps - 1) "LAUNCH BOUNZE!" else "NEXT STEP",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.6.sp
                                ),
                                color = Color(0xFF111111)
                            )
                            Icon(
                                imageVector = if (step == totalSteps - 1) Icons.Rounded.PlayArrow else Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = Color(0xFF111111),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WalkthroughWelcomeStep() {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    var tapCount by remember { mutableIntStateOf(0) }
    val inf = rememberInfiniteTransition(label = "wt_welcome_hero")
    val spin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "wt_orbit"
    )
    val bob by inf.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "wt_bob"
    )
    val tapScale by animateFloatAsState(
        targetValue = if (tapCount % 2 == 1) 1.08f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "wt_tap_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(228.dp)
            .padding(end = 5.dp, bottom = 5.dp)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 5.dp, y = 5.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(tokens.palette.ink)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF14151E))
                .border(3.dp, tokens.palette.ink, RoundedCornerShape(22.dp))
                .clickable {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    tapCount++
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val orbitR = size.minDimension * 0.39f
                val cols = listOf(Color(0xFFCCFF00), Color(0xFFFF9DE2), Color(0xFF7CD4FF), Color(0xFFFFD84D), Color(0xFFC7B8FF), Color(0xFFFF6B57))
                for (i in 0 until 6) {
                    val a = (spin + i * 60f) * (PI / 180f).toFloat()
                    val ox = cx + cos(a) * orbitR
                    val oy = cy + sin(a) * orbitR
                    val r = 13.dp.toPx()
                    rotate(spin * (if (i % 2 == 0) 1.5f else -1.5f), Offset(ox, oy)) {
                        when (i % 3) {
                            0 -> {
                                val star = Path().apply {
                                    for (k in 0 until 8) {
                                        val sr = if (k % 2 == 0) r else r * 0.36f
                                        val sa = k * (PI.toFloat() / 4f)
                                        val px = ox + cos(sa) * sr
                                        val py = oy + sin(sa) * sr
                                        if (k == 0) moveTo(px, py) else lineTo(px, py)
                                    }
                                    close()
                                }
                                drawPath(star, cols[i])
                                drawPath(star, Color(0xFF111111), style = Stroke(2.dp.toPx()))
                            }
                            1 -> {
                                drawCircle(cols[i], r * 0.72f, Offset(ox, oy))
                                drawCircle(Color(0xFF111111), r * 0.72f, Offset(ox, oy), style = Stroke(2.dp.toPx()))
                            }
                            else -> {
                                drawRect(cols[i], Offset(ox - r * 0.65f, oy - r * 0.65f), Size(r * 1.3f, r * 1.3f))
                                drawRect(Color(0xFF111111), Offset(ox - r * 0.65f, oy - r * 0.65f), Size(r * 1.3f, r * 1.3f), style = Stroke(2.dp.toPx()))
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationY = bob
                        scaleX = tapScale
                        scaleY = tapScale
                    },
                contentAlignment = Alignment.Center
            ) {
                val wtMoods = remember {
                    listOf(
                        BounzyMood.WAVE_GREETING,
                        BounzyMood.EXCITED_JUMP,
                        BounzyMood.DANCING_GROOVE,
                        BounzyMood.SINGING_KARAOKE,
                        BounzyMood.DJ_SCRATCH,
                        BounzyMood.ROCK_HYPE,
                        BounzyMood.PAINTING_STUDIO,
                        BounzyMood.CELEBRATE
                    )
                }
                BounzeMascotCanvas(
                    mood = wtMoods[tapCount % wtMoods.size],
                    accentColor = Color(0xFFCCFF00),
                    secondaryColor = Color(0xFFFF9DE2),
                    forceLightRim = true,
                    modifier = Modifier.size(160.dp)
                )
            }

            NeoBrutalCornerStamp(
                text = "HI-RES 24-BIT",
                bgColor = Color(0xFFCCFF00),
                rotationDeg = -6f,
                modifier = Modifier.align(Alignment.TopStart).padding(12.dp)
            )
            NeoBrutalCornerStamp(
                text = "NEO-BRUTAL",
                bgColor = Color(0xFFFF9DE2),
                rotationDeg = 5f,
                modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp)
            )
        }
    }

    NeoBrutalTickerBar(
        items = listOf("32-BIT FLOAT DSP", "12 WAVEFORM SEEKBARS", "15 HOME WIDGETS", "10 LYRICS SOURCES", "12 ARCADE GAMES")
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        val pillars = listOf(
            Triple("Hi-Res Audio & Studio Karaoke", "10-band EQ, 24dB/oct phase-coherent vocal remover, reverb & speed control", BrutalStickerKind.BOOMBOX to Color(0xFFCCFF00)),
            Triple("Synced Bilingual Lyrics", "10 live lyric sources with side-by-side original script, pronunciation & translation", BrutalStickerKind.STARBURST to Color(0xFF7CD4FF)),
            Triple("28 Stages & 15 Home Widgets", "Vinyl, Cassette, iPod Click-Wheel, Photocard & exact home widgets", BrutalStickerKind.VINYL_MINI to Color(0xFFFF9DE2))
        )
        pillars.forEach { (title, desc, badge) ->
            OrngCard(containerColor = tokens.palette.surface) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NeoBrutalCartoonSticker(
                        kind = badge.first,
                        size = 38.dp,
                        primaryColor = badge.second,
                        secondaryColor = Color(0xFF111111)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = tokens.palette.ink
                        )
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.palette.inkMuted
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WalkthroughThemeAndBackdropStep(
    settings: OrngSettingsState,
    onSelectTheme: (String) -> Unit,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    var autoTimeEnabled by remember { mutableStateOf(BounzeAppIconManager.isAutoTimeThemeEnabled(context)) }
    val currentHour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val timeRecommendation = remember(currentHour) {
        when (currentHour) {
            in 6..16 -> Triple("DAYLIGHT (${currentHour}:00)", "acid_lime_brutal", "Acid Lime Studio")
            in 17..19 -> Triple("EVENING (${currentHour}:00)", "brodish_cream_poster", "Brodish Cream")
            else -> Triple("NIGHT (${currentHour}:00)", "poweramp_dark_pro", "Obsidian Hi-Fi")
        }
    }

    val featuredThemes = remember {
        listOf(
            "acid_lime_brutal",
            "brodish_cream_poster",
            "poweramp_dark_pro",
            "y2k_popup_window",
            "bubblegum_comic_zine",
            "lavender_lime_brutal",
            "sector_tech_brutal",
            "midnight_editorial_lime"
        ).mapNotNull { id -> OrngThemes.allBuiltIn.firstOrNull { it.id == id } }
    }

    // Smart Time-of-Day & Album-Art Palette Match Card
    OrngCard(containerColor = tokens.palette.surface) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = tokens.palette.accent)
                Text(
                    text = "SMART ADAPTIVE VISUALS",
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                    color = tokens.palette.ink
                )
            }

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
                    Icon(Icons.Rounded.Schedule, contentDescription = null, tint = tokens.palette.accent, modifier = Modifier.size(18.dp))
                    Column {
                        Text(
                            text = "Time-of-Day Detect · ${timeRecommendation.first}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = tokens.palette.ink
                        )
                        Text(
                            text = "Auto-matches ${timeRecommendation.third}",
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
                        if (on) onSelectTheme(timeRecommendation.second)
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = "Album-Art Palette Match",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.palette.ink
                    )
                    Text(
                        text = "Dynamically tint accents from the active track cover",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.palette.inkMuted
                    )
                }
                NeoBrutalSwitch(
                    checked = settings.albumArtTintEnabled,
                    onCheckedChange = { on -> onUpdateSettings { it.copy(albumArtTintEnabled = on) } }
                )
            }
        }
    }

    // Live Mini-Deck Preview
    OrngCard(containerColor = tokens.palette.surface) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.palette.accent)
                    .border(2.dp, tokens.palette.ink, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                NeoBrutalMiniEqBars(isPlaying = true, barColor = tokens.palette.onAccent, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = tokens.palette.name.uppercase(Locale.US),
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                    color = tokens.palette.ink,
                    softWrap = true
                )
                Text(
                    text = "LIVE PREVIEW · ${settings.paperBackdropStyle.replace('_', ' ')}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                    color = tokens.palette.inkMuted,
                    softWrap = true
                )
            }
            OrngPillBadge(text = if (tokens.palette.isDark) "DARK" else "LIGHT", bgColor = tokens.palette.cardHighlight, contentColor = Color(0xFF111111), useMono = true)
        }
    }

    OrngCard(containerColor = tokens.palette.surface) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = tokens.palette.accent)
                Text(
                    text = "SELECT THEME PALETTE",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                    color = tokens.palette.ink
                )
            }

            featuredThemes.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { pal ->
                        val active = settings.activeThemeId == pal.id
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .heightIn(min = 84.dp)
                                .padding(end = 3.dp, bottom = 3.dp)
                                .bouncyClick { onSelectTheme(pal.id) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .offset(x = 3.dp, y = 3.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF111111))
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(pal.surface)
                                    .border(if (active) 2.8.dp else 1.8.dp, if (active) Color(0xFFCCFF00) else pal.borderColor, RoundedCornerShape(12.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Box(Modifier.size(14.dp).clip(CircleShape).background(pal.bg).border(2.5.dp, pal.ink, CircleShape))
                                        Box(Modifier.size(14.dp).clip(CircleShape).background(pal.accent).border(2.5.dp, pal.ink, CircleShape))
                                        Box(Modifier.size(14.dp).clip(CircleShape).background(pal.cardHighlight).border(2.5.dp, pal.ink, CircleShape))
                                    }
                                    if (active) {
                                        Icon(Icons.Rounded.Check, contentDescription = "Active", tint = pal.accent, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Text(
                                    text = pal.name,
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                    color = pal.ink,
                                    softWrap = true
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    OrngCard(containerColor = tokens.palette.surface) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "PAPER & GRID BACKDROP",
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                color = tokens.palette.ink
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "SQUARES_CHECKER" to "Brutal Squares",
                    "GRAPH_GRID" to "Graph Grid",
                    "DOT_MATRIX" to "Dot Matrix",
                    "NOTEBOOK_RULED" to "Notebook",
                    "VINTAGE_NEWSPRINT" to "Newsprint",
                    "FLAT_BOLD" to "Flat Bold"
                ).forEach { (id, label) ->
                    NeoBrutalOptionPill(
                        label = label,
                        selected = settings.paperBackdropStyle == id,
                        selectedColor = Color(0xFFCCFF00),
                        onClick = {
                            onUpdateSettings {
                                it.copy(paperBackdropStyle = id, gridPaperEnabled = id != "FLAT_BOLD")
                            }
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WalkthroughSeekbarStep(
    settings: OrngSettingsState,
    demoProgress: Float,
    demoPlaying: Boolean,
    demoPeaksJson: String,
    onToggleDemoPlay: () -> Unit,
    onSeekDemo: (Float) -> Unit,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val activeStyle = remember(settings.seekbarStyleId) {
        SeekbarStyle.entries.firstOrNull { it.id == settings.seekbarStyleId } ?: SeekbarStyle.POWERAMP_WAVE
    }

    OrngCard(containerColor = tokens.palette.surface) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = tokens.palette.accent)
                    Column {
                        Text(
                            text = activeStyle.label.uppercase(Locale.US),
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                            color = tokens.palette.ink
                        )
                        Text(
                            text = activeStyle.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.palette.inkMuted,
                            softWrap = true
                        )
                    }
                }
                NeoBrutalCircleButton(
                    onClick = onToggleDemoPlay,
                    bgColor = Color(0xFFCCFF00),
                    size = 38.dp
                ) {
                    Icon(
                        imageVector = if (demoPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (demoPlaying) "Pause preview" else "Play preview",
                        tint = Color(0xFF111111),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.palette.bg)
                    .border(2.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                BounzeSeekbarRouter(
                    styleId = settings.seekbarStyleId,
                    peaksJson = demoPeaksJson,
                    progress = demoProgress,
                    abStartFrac = null,
                    abEndFrac = null,
                    buddyId = "mochi_cat",
                    isPlaying = demoPlaying,
                    beatPulse = 0.45f,
                    codecBadge = "FLAC · 24-BIT",
                    onSeekFraction = onSeekDemo
                )
            }

            Text(
                text = "ALL 12 REAL-WAVEFORM SEEKBARS",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                color = tokens.palette.inkMuted
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SeekbarStyle.entries.forEach { st ->
                    NeoBrutalOptionPill(
                        label = st.label,
                        selected = settings.seekbarStyleId == st.id,
                        selectedColor = Color(0xFF7CD4FF),
                        onClick = { onUpdateSettings { it.copy(seekbarStyleId = st.id) } }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WalkthroughAudioEngineStep(
    settings: OrngSettingsState,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit
) {
    val tokens = LocalOrngTokens.current

    OrngCard(containerColor = tokens.palette.surface) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Equalizer, contentDescription = null, tint = tokens.palette.accent)
                Text(
                    text = "SOUND SIGNATURE & ENGINE",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                    color = tokens.palette.ink
                )
            }

            Text("OUTPUT PIPELINE", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.inkMuted)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("AAUDIO" to "AAudio Hi-Res", "HI_RES_DIRECT" to "Direct Hi-Res", "OPENSL_ES" to "OpenSL ES").forEach { (id, lbl) ->
                    NeoBrutalOptionPill(
                        label = lbl,
                        selected = settings.audioOutputPlugin == id,
                        selectedColor = Color(0xFFFFD84D),
                        onClick = { onUpdateSettings { it.copy(audioOutputPlugin = id) } }
                    )
                }
            }

            Text("DSP PRECISION", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.inkMuted)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(16 to "16-BIT", 24 to "24-BIT HI-RES", 32 to "32-BIT FLOAT").forEach { (bits, lbl) ->
                    NeoBrutalOptionPill(
                        label = lbl,
                        selected = settings.bitDepth == bits,
                        selectedColor = Color(0xFFCCFF00),
                        onClick = { onUpdateSettings { it.copy(bitDepth = bits) } }
                    )
                }
            }

            NeoBrutalDividerStrip(style = BrutalDividerStyle.ZIGZAG)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Gapless Playback", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink)
                    Text("Seamless album & live set transitions", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                }
                NeoBrutalSwitch(checked = settings.gaplessPlayback, onCheckedChange = { on -> onUpdateSettings { it.copy(gaplessPlayback = on) } })
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Direct Volume Control (DVC)", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink)
                    Text("Extra bass & EQ headroom without clipping", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                }
                NeoBrutalSwitch(checked = settings.directVolumeControl, onCheckedChange = { on -> onUpdateSettings { it.copy(directVolumeControl = on) } })
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Skip Silence", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink)
                    Text("Automatically trim quiet intros & outros", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                }
                NeoBrutalSwitch(checked = settings.skipSilence, onCheckedChange = { on -> onUpdateSettings { it.copy(skipSilence = on) } })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WalkthroughLyricsStep(
    settings: OrngSettingsState,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val quickLangs = remember {
        listOf("en" to "English", "es" to "Spanish", "tl" to "Tagalog", "ko" to "Korean", "ja" to "Japanese", "fr" to "French", "pt" to "Portuguese")
    }

    OrngCard(containerColor = tokens.palette.surface) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Lyrics, contentDescription = null, tint = tokens.palette.accent)
                Text(
                    text = "LYRICS, TRANSLATION & KARAOKE",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                    color = tokens.palette.ink
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Auto-Fetch Synced Lyrics", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink)
                    Text("Search 10 online providers automatically", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                }
                NeoBrutalSwitch(checked = settings.autoFetchOnlineLyrics, onCheckedChange = { on -> onUpdateSettings { it.copy(autoFetchOnlineLyrics = on) } })
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Show Bilingual Translation", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink)
                    Text("Stack original script & translation on separate lines", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                }
                NeoBrutalSwitch(checked = settings.lyricsShowTranslation, onCheckedChange = { on -> onUpdateSettings { it.copy(lyricsShowTranslation = on) } })
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Show Pronunciation Guide", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink)
                    Text("Romanize Korean, Japanese, Kazakh, Armenian & more", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                }
                NeoBrutalSwitch(checked = settings.lyricsShowPronunciation, onCheckedChange = { on -> onUpdateSettings { it.copy(lyricsShowPronunciation = on) } })
            }

            Text(
                text = "TRANSLATION LANGUAGE (${LyricsTranslator.languageLabelForCode(settings.lyricsTranslationTargetLang).uppercase(Locale.US)})",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                color = tokens.palette.inkMuted
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                quickLangs.forEach { (code, lbl) ->
                    NeoBrutalOptionPill(
                        label = lbl,
                        selected = settings.lyricsTranslationTargetLang.equals(code, ignoreCase = true),
                        selectedColor = Color(0xFF8CFF9B),
                        onClick = { onUpdateSettings { it.copy(lyricsTranslationTargetLang = code) } }
                    )
                }
            }
        }
    }
}

@Composable
private fun WalkthroughReadyStep(
    settings: OrngSettingsState,
    paletteName: String
) {
    val tokens = LocalOrngTokens.current
    val seekbarLabel = SeekbarStyle.entries.firstOrNull { it.id == settings.seekbarStyleId }?.label ?: "Hi-Res Waveform"

    Box(modifier = Modifier.fillMaxWidth().padding(end = 5.dp, bottom = 5.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 5.dp, y = 5.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(tokens.palette.ink)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF14151E))
                .border(2.8.dp, tokens.palette.ink, RoundedCornerShape(20.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                NeoBrutalMiniEqBars(isPlaying = true, barColor = Color(0xFF7CD4FF), modifier = Modifier.size(width = 24.dp, height = 28.dp))
                NeoBrutalBouncingBoombox(isPlaying = true, beatPulse = 0.65f, size = 76.dp)
                NeoBrutalMiniEqBars(isPlaying = true, barColor = Color(0xFFFF9DE2), modifier = Modifier.size(width = 24.dp, height = 28.dp))
            }
            Text(
                text = "CALIBRATION COMPLETE",
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black, letterSpacing = 0.8.sp),
                color = Color(0xFFCCFF00),
                textAlign = TextAlign.Center
            )
            Text(
                text = "Your Neo-Brutalist audio studio is dialed in. Tap Launch below to start spinning.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.82f),
                textAlign = TextAlign.Center
            )
        }
    }

    OrngCard(containerColor = tokens.palette.surface) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "STUDIO CONFIGURATION",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                color = tokens.palette.inkMuted
            )
            listOf(
                "THEME" to paletteName,
                "PALETTE MATCH" to if (settings.albumArtTintEnabled) "ALBUM-ART AUTO" else "FIXED",
                "BACKDROP" to settings.paperBackdropStyle.replace('_', ' '),
                "SEEKBAR" to seekbarLabel,
                "AUDIO ENGINE" to "${settings.audioOutputPlugin} · ${settings.bitDepth}-BIT",
                "LYRICS" to "${if (settings.autoFetchOnlineLyrics) "AUTO" else "MANUAL"} · ${settings.lyricsTranslationTargetLang.uppercase(Locale.US)}"
            ).forEach { (k, v) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(k, style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold), color = tokens.palette.inkMuted)
                    OrngPillBadge(text = v.uppercase(Locale.US), bgColor = tokens.palette.surface2, useMono = true)
                }
            }
        }
    }
}
