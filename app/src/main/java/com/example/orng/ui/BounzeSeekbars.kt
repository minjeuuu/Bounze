package com.example.orng.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalOrngTokens
import kotlinx.serialization.json.Json
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

object BounzeSeekbarIds {
    const val WAVEFORM = "waveform"
    const val CARTOON_RUNNER = "cartoon_runner"
    const val APPLE_CAPSULE = "apple_capsule"
    const val LED_VU_METER = "led_vu_meter"
    const val CASSETTE_TAPE = "cassette_tape"
    const val SWISS_RULER = "swiss_ruler"
    const val LIQUID_SINE = "liquid_sine"
    const val VINYL_GROOVE = "vinyl_groove"
    const val DOT_MATRIX = "dot_matrix"
    const val BRUTAL_SLAB = "brutal_slab"
    const val PIXEL_ARCADE = "pixel_arcade"
    const val EQUALIZER_WAVE = "equalizer_wave"
}

/**
 * Decodes real audio envelope peaks from [peaksJson] and resamples them cleanly to [targetCount]
 * using linear interpolation so every seekbar mirrors the true audio structure of the track.
 */
internal fun parseRealAudioPeaks(peaksJson: String, targetCount: Int): List<Float> {
    val safeTarget = targetCount.coerceAtLeast(8)
    val raw = runCatching { Json.decodeFromString<List<Float>>(peaksJson) }
        .getOrDefault(emptyList())
        .filter { it.isFinite() }

    if (raw.isEmpty()) {
        return List(safeTarget) { idx ->
            (0.26f + 0.56f * abs(sin(idx * 0.42f))).coerceIn(0.14f, 0.95f)
        }
    }
    if (raw.size == safeTarget) {
        return raw.map { it.coerceIn(0.12f, 1f) }
    }
    return List(safeTarget) { i ->
        val pos = (i.toFloat() / (safeTarget - 1).coerceAtLeast(1)) * (raw.size - 1)
        val lo = floor(pos).toInt().coerceIn(0, raw.lastIndex)
        val hi = (lo + 1).coerceIn(0, raw.lastIndex)
        val t = pos - lo
        val interp = raw[lo] * (1f - t) + raw[hi] * t
        interp.coerceIn(0.12f, 1f)
    }
}

/**
 * Shared scrubbing gesture modifier with haptic ticks every 5% step.
 */
@Composable
private fun Modifier.bounzeScrubGestures(
    onSeekFraction: (Float) -> Unit,
    onScrubbingChanged: (Boolean) -> Unit
): Modifier {
    val view = LocalView.current
    val latestSeek by rememberUpdatedState(onSeekFraction)
    val latestScrub by rememberUpdatedState(onScrubbingChanged)
    var lastHapticStep by remember { mutableIntStateOf(-1) }

    fun emit(fraction: Float, triggerHaptic: Boolean) {
        val clamped = fraction.coerceIn(0f, 1f)
        if (triggerHaptic) {
            val step = (clamped * 20f).roundToInt()
            if (step != lastHapticStep) {
                lastHapticStep = step
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
        }
        latestSeek(clamped)
    }

    return this
        .testTag("waveform_scrubber")
        .pointerInput(Unit) {
            detectTapGestures { offset ->
                latestScrub(true)
                emit(offset.x / size.width.coerceAtLeast(1), triggerHaptic = true)
                latestScrub(false)
            }
        }
        .pointerInput(Unit) {
            detectHorizontalDragGestures(
                onDragStart = {
                    lastHapticStep = -1
                    latestScrub(true)
                },
                onDragEnd = { latestScrub(false) },
                onDragCancel = { latestScrub(false) },
                onHorizontalDrag = { change, _ ->
                    change.consume()
                    emit(change.position.x / size.width.coerceAtLeast(1), triggerHaptic = true)
                }
            )
        }
}

/**
 * Unified router for all 12 Bounze seekbars.
 */
@Composable
fun BounzeSeekbarRouter(
    styleId: String,
    peaksJson: String,
    progress: Float,
    abStartFrac: Float?,
    abEndFrac: Float?,
    buddyId: String,
    isPlaying: Boolean,
    beatPulse: Float,
    codecBadge: String,
    onSeekFraction: (Float) -> Unit,
    onScrubbingChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    when (styleId) {
        BounzeSeekbarIds.CARTOON_RUNNER -> CartoonProgressSeekbar(
            progress = progress,
            buddyId = buddyId,
            isPlaying = isPlaying,
            beatPulse = beatPulse,
            abStartFrac = abStartFrac,
            abEndFrac = abEndFrac,
            onSeekFraction = onSeekFraction,
            onScrubbingChanged = onScrubbingChanged,
            modifier = modifier
        )

        BounzeSeekbarIds.APPLE_CAPSULE -> AppleMusicGlassSeekbar(
            progress = progress,
            codecBadge = codecBadge,
            onSeekFraction = onSeekFraction,
            onScrubbingChanged = onScrubbingChanged,
            modifier = modifier
        )

        BounzeSeekbarIds.LED_VU_METER -> LedVuMeterSeekbar(
            peaksJson = peaksJson,
            progress = progress,
            abStartFrac = abStartFrac,
            abEndFrac = abEndFrac,
            onSeekFraction = onSeekFraction,
            onScrubbingChanged = onScrubbingChanged,
            modifier = modifier
        )

        BounzeSeekbarIds.CASSETTE_TAPE -> CassetteTapeSeekbar(
            progress = progress,
            isPlaying = isPlaying,
            onSeekFraction = onSeekFraction,
            onScrubbingChanged = onScrubbingChanged,
            modifier = modifier
        )

        BounzeSeekbarIds.SWISS_RULER -> SwissVernierRulerSeekbar(
            progress = progress,
            abStartFrac = abStartFrac,
            abEndFrac = abEndFrac,
            onSeekFraction = onSeekFraction,
            onScrubbingChanged = onScrubbingChanged,
            modifier = modifier
        )

        BounzeSeekbarIds.LIQUID_SINE -> OscilloscopeSineSeekbar(
            peaksJson = peaksJson,
            progress = progress,
            isPlaying = isPlaying,
            beatPulse = beatPulse,
            onSeekFraction = onSeekFraction,
            onScrubbingChanged = onScrubbingChanged,
            modifier = modifier
        )

        BounzeSeekbarIds.VINYL_GROOVE -> VinylGrooveSeekbar(
            progress = progress,
            isPlaying = isPlaying,
            onSeekFraction = onSeekFraction,
            onScrubbingChanged = onScrubbingChanged,
            modifier = modifier
        )

        BounzeSeekbarIds.DOT_MATRIX -> BraunDotMatrixSeekbar(
            peaksJson = peaksJson,
            progress = progress,
            abStartFrac = abStartFrac,
            abEndFrac = abEndFrac,
            onSeekFraction = onSeekFraction,
            onScrubbingChanged = onScrubbingChanged,
            modifier = modifier
        )

        BounzeSeekbarIds.BRUTAL_SLAB -> BrutalHatchedSlabSeekbar(
            progress = progress,
            abStartFrac = abStartFrac,
            abEndFrac = abEndFrac,
            onSeekFraction = onSeekFraction,
            onScrubbingChanged = onScrubbingChanged,
            modifier = modifier
        )

        BounzeSeekbarIds.PIXEL_ARCADE -> PixelArcadeSeekbar(
            peaksJson = peaksJson,
            progress = progress,
            isPlaying = isPlaying,
            onSeekFraction = onSeekFraction,
            onScrubbingChanged = onScrubbingChanged,
            modifier = modifier
        )

        BounzeSeekbarIds.EQUALIZER_WAVE -> LiveBeatSpectrumSeekbar(
            peaksJson = peaksJson,
            progress = progress,
            isPlaying = isPlaying,
            beatPulse = beatPulse,
            abStartFrac = abStartFrac,
            abEndFrac = abEndFrac,
            onSeekFraction = onSeekFraction,
            onScrubbingChanged = onScrubbingChanged,
            modifier = modifier
        )

        else -> WaveformScrubber(
            peaksJson = peaksJson,
            progress = progress,
            abStartFrac = abStartFrac,
            abEndFrac = abEndFrac,
            onSeekFraction = onSeekFraction,
            onScrubbingChanged = onScrubbingChanged,
            modifier = modifier
        )
    }
}

// =========================================================================
// 4. LED SEGMENT VU METER SEEKBAR (REAL AUDIO ENVELOPE CONTOUR)
// =========================================================================

@Composable
fun LedVuMeterSeekbar(
    progress: Float,
    abStartFrac: Float?,
    abEndFrac: Float?,
    onSeekFraction: (Float) -> Unit,
    onScrubbingChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    peaksJson: String = "[]"
) {
    val tokens = LocalOrngTokens.current
    val clamped = progress.coerceIn(0f, 1f)
    val segments = 30
    val peaks = remember(peaksJson) { parseRealAudioPeaks(peaksJson, segments) }
    var scrubbing by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .padding(end = 3.dp, bottom = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 3.dp, y = 3.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tokens.palette.ink)
        )
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF111218))
                .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                .bounzeScrubGestures(
                    onSeekFraction = onSeekFraction,
                    onScrubbingChanged = {
                        scrubbing = it
                        onScrubbingChanged(it)
                    }
                )
                .padding(horizontal = 8.dp, vertical = 7.dp)
        ) {
            val gap = 2.6.dp.toPx()
            val segW = ((size.width - gap * (segments - 1)) / segments).coerceAtLeast(3f)
            val activeCount = (clamped * segments).roundToInt().coerceIn(0, segments)

            if (abStartFrac != null && abEndFrac != null && abEndFrac > abStartFrac) {
                drawRect(
                    color = Color(0x337CD4FF),
                    topLeft = Offset(abStartFrac * size.width, 0f),
                    size = Size((abEndFrac - abStartFrac) * size.width, size.height)
                )
            }

            for (i in 0 until segments) {
                val lit = i < activeCount
                val isHead = i == (activeCount - 1).coerceAtLeast(0) && activeCount > 0
                val amp = peaks[i].coerceIn(0.22f, 1f)
                val col = when {
                    !lit -> Color(0xFF232531)
                    amp >= 0.84f -> Color(0xFFFF4D8D)
                    amp >= 0.62f -> Color(0xFFFFD84D)
                    else -> Color(0xFFCCFF00)
                }
                val h = size.height * (if (isHead && scrubbing) 1f else (0.36f + amp * 0.62f)).coerceIn(0.28f, 1f)
                drawRoundRect(
                    color = col,
                    topLeft = Offset(i * (segW + gap), size.height - h),
                    size = Size(segW, h),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
            }
        }
    }
}

// =========================================================================
// 5. CASSETTE TAPE WINDOW SEEKBAR (DUAL SPINNING REELS + TAPE TRANSFER)
// =========================================================================

@Composable
fun CassetteTapeSeekbar(
    progress: Float,
    isPlaying: Boolean,
    onSeekFraction: (Float) -> Unit,
    onScrubbingChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val clamped = progress.coerceIn(0f, 1f)
    val inf = rememberInfiniteTransition(label = "cassette_seek_spin")
    val spinDeg by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing)),
        label = "reel_angle"
    )
    val activeAngle = if (isPlaying) spinDeg else clamped * 720f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .padding(end = 3.dp, bottom = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 3.dp, y = 3.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.palette.ink)
        )
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.palette.surface)
                .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
                .bounzeScrubGestures(onSeekFraction, onScrubbingChanged)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            val cy = size.height * 0.5f
            val leftCx = 20.dp.toPx()
            val rightCx = size.width - 20.dp.toPx()
            val hubR = 7.dp.toPx()
            val maxSpoolR = (size.height * 0.46f).coerceAtLeast(hubR + 2f)

            val leftTapeR = hubR + (maxSpoolR - hubR) * (1f - clamped)
            val rightTapeR = hubR + (maxSpoolR - hubR) * clamped

            val bridgeLeft = leftCx + maxSpoolR + 6.dp.toPx()
            val bridgeRight = rightCx - maxSpoolR - 6.dp.toPx()
            val bridgeW = (bridgeRight - bridgeLeft).coerceAtLeast(24f)

            drawRoundRect(
                color = Color(0xFF14151D),
                topLeft = Offset(bridgeLeft, cy - 8.dp.toPx()),
                size = Size(bridgeW, 16.dp.toPx()),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            drawRoundRect(
                color = tokens.palette.accent,
                topLeft = Offset(bridgeLeft + 2.dp.toPx(), cy - 5.dp.toPx()),
                size = Size(((bridgeW - 4.dp.toPx()) * clamped).coerceAtLeast(2f), 10.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )

            listOf(leftCx to leftTapeR, rightCx to rightTapeR).forEach { (cx, tapeR) ->
                drawCircle(Color(0xFF1A1B24), radius = tapeR, center = Offset(cx, cy))
                drawCircle(tokens.palette.ink, radius = tapeR, center = Offset(cx, cy), style = Stroke(1.6.dp.toPx()))
                drawCircle(Color(0xFFFFFBF0), radius = hubR, center = Offset(cx, cy))
                drawCircle(tokens.palette.ink, radius = hubR, center = Offset(cx, cy), style = Stroke(1.6.dp.toPx()))

                for (spoke in 0 until 3) {
                    val ang = (activeAngle + spoke * 120f) * (PI.toFloat() / 180f)
                    drawLine(
                        color = tokens.palette.ink,
                        start = Offset(cx + cos(ang) * 2.dp.toPx(), cy + sin(ang) * 2.dp.toPx()),
                        end = Offset(cx + cos(ang) * (hubR - 1.dp.toPx()), cy + sin(ang) * (hubR - 1.dp.toPx())),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

// =========================================================================
// 6. SWISS VERNIER RULER SEEKBAR
// =========================================================================

@Composable
fun SwissVernierRulerSeekbar(
    progress: Float,
    abStartFrac: Float?,
    abEndFrac: Float?,
    onSeekFraction: (Float) -> Unit,
    onScrubbingChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val clamped = progress.coerceIn(0f, 1f)
    var scrubbing by remember { mutableStateOf(false) }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(tokens.palette.surface)
            .border(2.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
            .bounzeScrubGestures(
                onSeekFraction = onSeekFraction,
                onScrubbingChanged = {
                    scrubbing = it
                    onScrubbingChanged(it)
                }
            )
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        val ticks = 40
        val px = clamped * size.width

        if (abStartFrac != null && abEndFrac != null && abEndFrac > abStartFrac) {
            drawRect(
                color = tokens.palette.cardHighlight.copy(alpha = 0.45f),
                topLeft = Offset(abStartFrac * size.width, 0f),
                size = Size((abEndFrac - abStartFrac) * size.width, size.height)
            )
        }

        drawRect(
            color = tokens.palette.accent.copy(alpha = 0.20f),
            topLeft = Offset(0f, 0f),
            size = Size(px, size.height)
        )

        for (i in 0..ticks) {
            val x = (i.toFloat() / ticks) * size.width
            val isMajor = i % 10 == 0
            val isMid = i % 5 == 0
            val tickH = when {
                isMajor -> size.height * 0.72f
                isMid -> size.height * 0.48f
                else -> size.height * 0.26f
            }
            val passed = x <= px
            drawLine(
                color = if (passed) tokens.palette.ink else tokens.palette.inkMuted.copy(alpha = 0.45f),
                start = Offset(x, size.height - tickH),
                end = Offset(x, size.height),
                strokeWidth = if (isMajor) 2.2.dp.toPx() else 1.2.dp.toPx()
            )
        }

        drawLine(
            color = Color(0xFFFF3B5C),
            start = Offset(px, 0f),
            end = Offset(px, size.height),
            strokeWidth = if (scrubbing) 4.dp.toPx() else 2.8.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Color(0xFFFF3B5C),
            radius = if (scrubbing) 6.dp.toPx() else 4.5.dp.toPx(),
            center = Offset(px, 5.dp.toPx())
        )
    }
}

// =========================================================================
// 7. OSCILLOSCOPE SINE WAVE SEEKBAR (MODULATED BY REAL AUDIO PEAKS)
// =========================================================================

@Composable
fun OscilloscopeSineSeekbar(
    progress: Float,
    isPlaying: Boolean,
    beatPulse: Float,
    onSeekFraction: (Float) -> Unit,
    onScrubbingChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    peaksJson: String = "[]"
) {
    val tokens = LocalOrngTokens.current
    val clamped = progress.coerceIn(0f, 1f)
    val peaks = remember(peaksJson) { parseRealAudioPeaks(peaksJson, 64) }
    val inf = rememberInfiniteTransition(label = "sine_seekbar")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)),
        label = "sine_phase"
    )
    var scrubbing by remember { mutableStateOf(false) }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .bounzeScrubGestures(
                onSeekFraction = onSeekFraction,
                onScrubbingChanged = {
                    scrubbing = it
                    onScrubbingChanged(it)
                }
            )
            .padding(horizontal = 6.dp)
    ) {
        val cy = size.height * 0.5f
        val px = clamped * size.width
        val maxAmp = size.height * 0.44f

        // Unplayed structural waveform contour
        val unplayedPath = Path()
        val totalSamples = 84
        for (i in 0..totalSamples) {
            val frac = i.toFloat() / totalSamples
            val x = frac * size.width
            if (x < px) continue
            val peakIdx = (frac * (peaks.size - 1)).roundToInt().coerceIn(0, peaks.lastIndex)
            val env = peaks[peakIdx]
            val y = cy + sin(x * 0.06f) * (maxAmp * 0.52f * env)
            if (unplayedPath.isEmpty) unplayedPath.moveTo(x, y) else unplayedPath.lineTo(x, y)
        }
        drawPath(
            path = unplayedPath,
            color = tokens.palette.inkMuted.copy(alpha = 0.34f),
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Played audio-reactive sine wave scaled by real track peaks
        val playedPath = Path()
        val steps = (px / 3f).toInt().coerceAtLeast(1)
        val liveBoost = if (isPlaying) (0.85f + beatPulse.coerceIn(0f, 1f) * 0.25f) else 0.78f
        for (i in 0..steps) {
            val x = (i.toFloat() / steps) * px
            val frac = (x / size.width.coerceAtLeast(1f)).coerceIn(0f, 1f)
            val peakIdx = (frac * (peaks.size - 1)).roundToInt().coerceIn(0, peaks.lastIndex)
            val env = peaks[peakIdx]
            val y = cy + sin(x * 0.06f - (if (isPlaying) phase else 0f)) * (maxAmp * env * liveBoost)
            if (i == 0) playedPath.moveTo(x, y) else playedPath.lineTo(x, y)
        }
        drawPath(
            path = playedPath,
            color = tokens.palette.accent,
            style = Stroke(width = 3.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        drawCircle(tokens.palette.ink, radius = if (scrubbing) 9.dp.toPx() else 7.dp.toPx(), center = Offset(px, cy))
        drawCircle(tokens.palette.cardHighlight, radius = if (scrubbing) 5.5.dp.toPx() else 4.dp.toPx(), center = Offset(px, cy))
    }
}

// =========================================================================
// 8. VINYL MICRO-GROOVE SEEKBAR
// =========================================================================

@Composable
fun VinylGrooveSeekbar(
    progress: Float,
    isPlaying: Boolean,
    onSeekFraction: (Float) -> Unit,
    onScrubbingChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val clamped = progress.coerceIn(0f, 1f)
    var scrubbing by remember { mutableStateOf(false) }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .bounzeScrubGestures(
                onSeekFraction = onSeekFraction,
                onScrubbingChanged = {
                    scrubbing = it
                    onScrubbingChanged(it)
                }
            )
            .padding(horizontal = 8.dp)
    ) {
        val cy = size.height * 0.5f
        val px = clamped * size.width
        val grooveH = 18.dp.toPx()

        drawRoundRect(
            color = Color(0xFF15161D),
            topLeft = Offset(0f, cy - grooveH * 0.5f),
            size = Size(size.width, grooveH),
            cornerRadius = CornerRadius(grooveH * 0.5f, grooveH * 0.5f)
        )
        for (offsetY in listOf(-4.dp.toPx(), 0f, 4.dp.toPx())) {
            drawLine(
                color = Color.White.copy(alpha = 0.14f),
                start = Offset(8.dp.toPx(), cy + offsetY),
                end = Offset(size.width - 8.dp.toPx(), cy + offsetY),
                strokeWidth = 1.dp.toPx()
            )
        }
        drawRoundRect(
            color = tokens.palette.accent,
            topLeft = Offset(0f, cy - 3.dp.toPx()),
            size = Size(px.coerceAtLeast(4f), 6.dp.toPx()),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
        val headW = if (scrubbing) 18.dp.toPx() else 14.dp.toPx()
        val headH = if (scrubbing) 28.dp.toPx() else 24.dp.toPx()
        drawRoundRect(
            color = Color(0xFF111111),
            topLeft = Offset(px - headW * 0.5f + 2.dp.toPx(), cy - headH * 0.5f + 2.dp.toPx()),
            size = Size(headW, headH),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        drawRoundRect(
            color = if (isPlaying) Color(0xFFCCFF00) else Color(0xFFFFD84D),
            topLeft = Offset(px - headW * 0.5f, cy - headH * 0.5f),
            size = Size(headW, headH),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        drawRoundRect(
            color = Color(0xFF111111),
            topLeft = Offset(px - headW * 0.5f, cy - headH * 0.5f),
            size = Size(headW, headH),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            style = Stroke(2.dp.toPx())
        )
    }
}

// =========================================================================
// 9. BRAUN / TEENAGE ENGINEERING DOT MATRIX SEEKBAR (AUDIO PEAK DENSITY)
// =========================================================================

@Composable
fun BraunDotMatrixSeekbar(
    progress: Float,
    abStartFrac: Float?,
    abEndFrac: Float?,
    onSeekFraction: (Float) -> Unit,
    onScrubbingChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    peaksJson: String = "[]"
) {
    val tokens = LocalOrngTokens.current
    val clamped = progress.coerceIn(0f, 1f)
    val cols = 26
    val peaks = remember(peaksJson) { parseRealAudioPeaks(peaksJson, cols) }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(tokens.palette.surface)
            .border(2.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
            .bounzeScrubGestures(onSeekFraction, onScrubbingChanged)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        val rows = 4
        val stepX = size.width / cols
        val stepY = size.height / rows
        val dotR = (minOf(stepX, stepY) * 0.30f).coerceAtLeast(2.0f)
        val activeCols = (clamped * cols).roundToInt().coerceIn(0, cols)

        for (c in 0 until cols) {
            val frac = c.toFloat() / cols
            val inAb = abStartFrac != null && abEndFrac != null && frac in abStartFrac..abEndFrac
            val lit = c < activeCols
            val isHead = c == (activeCols - 1).coerceAtLeast(0) && activeCols > 0
            val peakRows = (peaks[c] * rows).roundToInt().coerceIn(1, rows)

            for (r in 0 until rows) {
                val rowFromBottom = (rows - 1) - r
                val withinPeak = rowFromBottom < peakRows
                val cx = c * stepX + stepX * 0.5f
                val cy = r * stepY + stepY * 0.5f
                val col = when {
                    isHead && withinPeak -> Color(0xFFFF4D8D)
                    lit && withinPeak -> tokens.palette.accent
                    withinPeak && inAb -> tokens.palette.cardHighlight
                    withinPeak -> tokens.palette.inkMuted.copy(alpha = 0.42f)
                    else -> tokens.palette.inkMuted.copy(alpha = 0.12f)
                }
                drawCircle(color = col, radius = if (isHead && withinPeak) dotR * 1.2f else dotR, center = Offset(cx, cy))
            }
        }
    }
}

// =========================================================================
// 10. HARD-SHADOW HATCHED NEO-BRUTAL SLAB SEEKBAR
// =========================================================================

@Composable
fun BrutalHatchedSlabSeekbar(
    progress: Float,
    abStartFrac: Float?,
    abEndFrac: Float?,
    onSeekFraction: (Float) -> Unit,
    onScrubbingChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val clamped = progress.coerceIn(0f, 1f)
    var scrubbing by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(end = 4.dp, bottom = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 4.dp, y = 4.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(tokens.palette.ink)
        )
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(8.dp))
                .background(tokens.palette.surface)
                .border(2.4.dp, tokens.palette.ink, RoundedCornerShape(8.dp))
                .bounzeScrubGestures(
                    onSeekFraction = onSeekFraction,
                    onScrubbingChanged = {
                        scrubbing = it
                        onScrubbingChanged(it)
                    }
                )
        ) {
            val fillW = clamped * size.width

            if (abStartFrac != null && abEndFrac != null && abEndFrac > abStartFrac) {
                drawRect(
                    color = Color(0x447CD4FF),
                    topLeft = Offset(abStartFrac * size.width, 0f),
                    size = Size((abEndFrac - abStartFrac) * size.width, size.height)
                )
            }

            drawRect(color = tokens.palette.accent, topLeft = Offset.Zero, size = Size(fillW, size.height))
            clipRect(left = 0f, top = 0f, right = fillW, bottom = size.height) {
                val spacing = 10.dp.toPx()
                var x = -size.height
                while (x < fillW + size.height) {
                    drawLine(
                        color = tokens.palette.ink.copy(alpha = 0.20f),
                        start = Offset(x, size.height),
                        end = Offset(x + size.height, 0f),
                        strokeWidth = 1.6.dp.toPx()
                    )
                    x += spacing
                }
            }

            val thumbW = if (scrubbing) 10.dp.toPx() else 7.dp.toPx()
            val maxTx = (size.width - thumbW).coerceAtLeast(0f)
            val tx = (fillW - thumbW * 0.5f).coerceIn(0f, maxTx)
            drawRect(color = tokens.palette.ink, topLeft = Offset(tx, 0f), size = Size(thumbW, size.height))
        }
    }
}

// =========================================================================
// 11. 8-BIT PIXEL ARCADE SEEKBAR (REAL PEAK HEIGHTS)
// =========================================================================

@Composable
fun PixelArcadeSeekbar(
    progress: Float,
    isPlaying: Boolean,
    onSeekFraction: (Float) -> Unit,
    onScrubbingChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    peaksJson: String = "[]"
) {
    val tokens = LocalOrngTokens.current
    val clamped = progress.coerceIn(0f, 1f)
    val blocks = 24
    val peaks = remember(peaksJson) { parseRealAudioPeaks(peaksJson, blocks) }
    val inf = rememberInfiniteTransition(label = "pixel_blink")
    val blink by inf.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "cursor_blink"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .background(Color(0xFF0E1016))
            .border(2.4.dp, tokens.palette.ink)
            .bounzeScrubGestures(onSeekFraction, onScrubbingChanged)
            .padding(6.dp)
    ) {
        val gap = 2.5.dp.toPx()
        val bw = ((size.width - gap * (blocks - 1)) / blocks).coerceAtLeast(3.5f)
        val litCount = (clamped * blocks).roundToInt().coerceIn(0, blocks)

        val maxH = size.height.coerceAtLeast(1f)
        val minH = minOf(6f, maxH)
        for (i in 0 until blocks) {
            val isLit = i < litCount
            val isCursor = i == litCount.coerceAtMost(blocks - 1)
            val bh = (maxH * (0.30f + peaks[i] * 0.70f)).coerceIn(minH, maxH)
            val col = when {
                isCursor && isPlaying -> Color(0xFFFFD84D).copy(alpha = blink)
                isLit -> Color(0xFFCCFF00)
                else -> Color(0xFF282D3E)
            }
            drawRect(
                color = col,
                topLeft = Offset(i * (bw + gap), size.height - bh),
                size = Size(bw, bh)
            )
        }
    }
}

// =========================================================================
// 12. EQUALIZER WAVE SEEKBAR (TRUE REAL-AUDIO STRUCTURE + LIVE BEAT PULSE)
// =========================================================================

@Composable
fun LiveBeatSpectrumSeekbar(
    progress: Float,
    isPlaying: Boolean,
    beatPulse: Float,
    onSeekFraction: (Float) -> Unit,
    onScrubbingChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    peaksJson: String = "[]",
    abStartFrac: Float? = null,
    abEndFrac: Float? = null
) {
    val tokens = LocalOrngTokens.current
    val clamped = progress.coerceIn(0f, 1f)
    val bars = 44
    val peaks = remember(peaksJson) { parseRealAudioPeaks(peaksJson, bars) }
    val inf = rememberInfiniteTransition(label = "spectrum_seek")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
        label = "spec_phase"
    )
    var scrubbing by remember { mutableStateOf(false) }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .bounzeScrubGestures(
                onSeekFraction = onSeekFraction,
                onScrubbingChanged = {
                    scrubbing = it
                    onScrubbingChanged(it)
                }
            )
            .padding(horizontal = 4.dp)
    ) {
        val gap = 2.4.dp.toPx()
        val bw = ((size.width - gap * (bars - 1)) / bars).coerceAtLeast(2.2f)
        val cy = size.height * 0.5f

        if (abStartFrac != null && abEndFrac != null && abEndFrac > abStartFrac) {
            drawRoundRect(
                color = tokens.palette.accent2.copy(alpha = 0.25f),
                topLeft = Offset(abStartFrac * size.width, 2f),
                size = Size((abEndFrac - abStartFrac) * size.width, size.height - 4f),
                cornerRadius = CornerRadius(8f, 8f)
            )
        }

        for (i in 0 until bars) {
            val frac = i.toFloat() / (bars - 1).coerceAtLeast(1)
            val played = frac <= clamped
            val distFromHead = abs(frac - clamped)
            val nearHead = distFromHead < 0.045f

            // Anchor directly to the track's real audio structure peak
            val structuralPeak = peaks[i].coerceIn(0.14f, 1f)
            val liveRipple = if (isPlaying && nearHead) {
                1f + (beatPulse.coerceIn(0f, 1f) * 0.26f) + (0.08f * sin(phase + i * 0.9f))
            } else if (isPlaying && played) {
                0.94f + 0.08f * sin(phase + i * 0.5f)
            } else {
                1f
            }

            val bh = (size.height * structuralPeak * 0.92f * liveRipple).coerceIn(size.height * 0.14f, size.height * 0.96f)
            val col = when {
                nearHead -> tokens.palette.cardHighlight
                played -> tokens.palette.accent
                else -> tokens.palette.inkMuted.copy(alpha = 0.28f)
            }
            val x = i * (bw + gap)
            drawRoundRect(
                color = col,
                topLeft = Offset(x, cy - bh * 0.5f),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(bw * 0.45f, bw * 0.45f)
            )
            // Crisp peak cap on played bars
            if (played && structuralPeak > 0.65f) {
                val capY = (cy - bh * 0.5f - 2.5.dp.toPx()).coerceAtLeast(0f)
                drawRoundRect(
                    color = tokens.palette.ink,
                    topLeft = Offset(x, capY),
                    size = Size(bw, 2.dp.toPx()),
                    cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                )
            }
        }

        val px = clamped * size.width
        drawLine(
            color = tokens.palette.ink,
            start = Offset(px, 2f),
            end = Offset(px, size.height - 2f),
            strokeWidth = if (scrubbing) 4.dp.toPx() else 2.6.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}
