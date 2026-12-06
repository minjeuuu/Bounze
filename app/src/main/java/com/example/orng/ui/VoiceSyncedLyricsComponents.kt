package com.example.orng.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.audio.AudioAnalysisBus
import com.example.orng.lyrics.LiveVocalSyncSnapshot
import com.example.orng.lyrics.LiveVocalSyncTracker
import com.example.orng.lyrics.LyricLine
import com.example.orng.lyrics.ParsedLyrics
import com.example.orng.lyrics.TimedLyricLinePlan
import com.example.orng.lyrics.VocalSyncLyricsEngine
import com.example.orng.lyrics.VoiceSyncGranularity
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable
fun rememberLiveVocalSyncState(
    activeLineIndex: Int,
    activeLine: LyricLine?,
    nextLineStartMs: Long,
    positionMs: Long,
    isPlaying: Boolean,
    voiceSyncEnabled: Boolean,
    parsedLyrics: ParsedLyrics? = null,
    allowAutoGlobalOffset: Boolean = false
): Pair<TimedLyricLinePlan?, LiveVocalSyncSnapshot> {
    val trackResetKey = parsedLyrics?.lines?.firstOrNull()?.text.orEmpty() + "_" + (parsedLyrics?.lines?.size ?: 0)
    val tracker = remember(trackResetKey) { LiveVocalSyncTracker() }
    val latestPositionMs by rememberUpdatedState(positionMs)
    val latestIsPlaying by rememberUpdatedState(isPlaying)
    val latestParsed by rememberUpdatedState(parsedLyrics)

    val plan = remember(activeLineIndex, activeLine?.timestampMs, activeLine?.text, nextLineStartMs) {
        if (activeLine == null || activeLineIndex < 0) null
        else VocalSyncLyricsEngine.buildLinePlan(activeLineIndex, activeLine, nextLineStartMs)
    }
    val latestPlan by rememberUpdatedState(plan)

    var snapshot by remember(trackResetKey) { mutableStateOf(LiveVocalSyncSnapshot()) }

    LaunchedEffect(trackResetKey, voiceSyncEnabled) {
        while (isActive) {
            val currentPlan = latestPlan
            val currentParsed = latestParsed
            if (currentPlan == null && currentParsed == null) {
                snapshot = LiveVocalSyncSnapshot()
                delay(90L)
                continue
            }
            val playingNow = latestIsPlaying
            snapshot = tracker.step(
                plan = currentPlan,
                positionMs = latestPositionMs,
                telemetry = AudioAnalysisBus.telemetry.value,
                isPlaying = playingNow,
                voiceSyncEnabled = voiceSyncEnabled,
                parsedLyrics = currentParsed,
                allowAutoGlobalOffset = allowAutoGlobalOffset
            )
            delay(if (playingNow) 16L else 85L)
        }
    }

    return plan to snapshot
}

@Composable
fun VocalSyncStatusStrip(
    voiceSyncEnabled: Boolean,
    granularity: VoiceSyncGranularity,
    snapshot: LiveVocalSyncSnapshot,
    onToggleVoiceSync: () -> Unit,
    onCycleGranularity: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val activeGlow by animateColorAsState(
        targetValue = if (voiceSyncEnabled && snapshot.isVoiceActive) Color(0xFFCCFF00) else Color(0xFF282B3A),
        animationSpec = tween(140),
        label = "vocal_lock_glow"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF14151E))
            .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(if (voiceSyncEnabled) Color(0xFFCCFF00) else Color(0xFF252836))
                .border(1.5.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                .bouncyClick {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onToggleVoiceSync()
                }
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (voiceSyncEnabled) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                contentDescription = "Voice Sync",
                tint = if (voiceSyncEnabled) Color(0xFF111111) else Color(0xFF94A3B8),
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (voiceSyncEnabled) "VOICE SYNC" else "SYNC OFF",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 9.sp
                ),
                color = if (voiceSyncEnabled) Color(0xFF111111) else Color(0xFF94A3B8)
            )
        }

        Canvas(
            modifier = Modifier
                .width(34.dp)
                .height(18.dp)
        ) {
            val energy = if (voiceSyncEnabled) snapshot.vocalEnergy else 0f
            val weights = floatArrayOf(0.45f, 0.85f, 1.0f, 0.78f, 0.52f)
            val gap = 2.dp.toPx()
            val bw = ((size.width - gap * 4) / 5f).coerceAtLeast(2f)
            for (i in 0..4) {
                val hFrac = (0.18f + energy * weights[i] * 1.45f).coerceIn(0.18f, 1f)
                val bh = size.height * hFrac
                drawRoundRect(
                    color = if (snapshot.isVoiceActive && voiceSyncEnabled) activeGlow else Color(0xFF475569),
                    topLeft = Offset(i * (bw + gap), (size.height - bh) / 2f),
                    size = Size(bw, bh),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
            }
        }

        Text(
            text = if (voiceSyncEnabled) {
                val sign = if (snapshot.autoDriftMs >= 0L) "+" else ""
                "LOCK ${sign}${snapshot.autoDriftMs}ms"
            } else {
                "MANUAL CLOCK"
            },
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp
            ),
            color = if (snapshot.isVoiceActive && voiceSyncEnabled) Color(0xFFCCFF00) else Color(0xFFCBD5E1),
            modifier = Modifier.weight(1f)
        )

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF7CD4FF))
                .border(1.5.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                .bouncyClick {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onCycleGranularity()
                }
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = "Granularity",
                tint = Color(0xFF111111),
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = granularity.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 9.sp
                ),
                color = Color(0xFF111111)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceSyncedSyllableLine(
    plan: TimedLyricLinePlan?,
    fallbackText: String,
    snapshot: LiveVocalSyncSnapshot,
    granularity: VoiceSyncGranularity,
    isActiveLine: Boolean,
    isPassedLine: Boolean,
    fontSize: TextUnit,
    activeColor: Color,
    sungColor: Color,
    upcomingColor: Color,
    activePillBg: Color = Color(0xFFCCFF00),
    activePillInk: Color = Color(0xFF111111),
    textAlign: TextAlign = TextAlign.Start,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current

    if (!isActiveLine || plan == null || plan.words.isEmpty() || granularity == VoiceSyncGranularity.LINE) {
        Text(
            text = fallbackText,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = tokens.displayFont,
                fontWeight = if (isActiveLine) FontWeight.Black else FontWeight.Bold,
                fontSize = fontSize,
                lineHeight = fontSize * 1.24f
            ),
            color = when {
                isActiveLine -> activeColor
                isPassedLine -> sungColor
                else -> upcomingColor
            },
            textAlign = textAlign,
            modifier = modifier.fillMaxWidth()
        )
        return
    }

    val progress = snapshot.voiceAdjustedProgress
    val horizontalArrangement = when (textAlign) {
        TextAlign.Center -> Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
        TextAlign.End -> Arrangement.spacedBy(4.dp, Alignment.End)
        else -> Arrangement.spacedBy(4.dp, Alignment.Start)
    }

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = horizontalArrangement,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        var flatSylCounter = 0
        plan.words.forEach { word ->
            val wordStartFlat = flatSylCounter
            val wordEndFlat = wordStartFlat + word.syllables.size - 1
            flatSylCounter += word.syllables.size

            val wordIsActive = word.wordIndex == snapshot.activeWordIndex ||
                (snapshot.activeSyllableIndex in wordStartFlat..wordEndFlat)
            val wordIsSung = !wordIsActive && (
                (snapshot.activeWordIndex > word.wordIndex) ||
                    progress >= word.endFrac
                )
            val wordScale by animateFloatAsState(
                targetValue = if (wordIsActive) 1.05f + (snapshot.vocalEnergy * 0.04f) else 1.0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "karaoke_word_scale_${word.wordIndex}"
            )

            if (granularity == VoiceSyncGranularity.WORD) {
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = wordScale
                            scaleY = wordScale
                        }
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (wordIsActive) activePillBg else Color.Transparent)
                        .padding(horizontal = 3.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = word.text,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black,
                            fontSize = fontSize,
                            lineHeight = fontSize * 1.22f
                        ),
                        color = when {
                            wordIsActive -> activePillInk
                            wordIsSung -> activeColor
                            else -> upcomingColor
                        }
                    )
                }
            } else {
                // Smooth continuous per-syllable sweep using snapshot.activeSyllableIndex + activeSyllableFill
                // Unified with activeWordIndex so Viterbi lock and visual sweep never desync
                val styledWord = buildAnnotatedString {
                    word.syllables.forEachIndexed { localIdx, syl ->
                        val flatIdx = wordStartFlat + localIdx
                        val sylSung = flatIdx < snapshot.activeSyllableIndex || progress >= syl.endFrac
                        val sylCurrent = flatIdx == snapshot.activeSyllableIndex ||
                            (progress >= syl.startFrac && progress < syl.endFrac)
                        val fillFrac = when {
                            sylSung -> 1f
                            sylCurrent -> snapshot.activeSyllableFill.coerceIn(0.25f, 1f)
                            else -> 0f
                        }
                        val sylColor = when {
                            wordIsActive -> androidx.compose.ui.graphics.lerp(
                                activePillInk.copy(alpha = 0.36f),
                                activePillInk,
                                fillFrac
                            )
                            wordIsSung || sylSung -> activeColor
                            else -> upcomingColor
                        }
                        val sylWeight = if (wordIsActive && fillFrac >= 0.4f || wordIsSung || sylSung) FontWeight.Black else FontWeight.Bold
                        withStyle(SpanStyle(color = sylColor, fontWeight = sylWeight)) {
                            append(syl.text)
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = wordScale
                            scaleY = wordScale
                        }
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (wordIsActive) activePillBg else Color.Transparent)
                        .padding(horizontal = 3.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = styledWord,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = tokens.displayFont,
                            fontSize = fontSize,
                            lineHeight = fontSize * 1.24f
                        )
                    )
                }
            }
        }
    }
}
