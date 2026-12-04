package com.example.orng.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.data.TrackEntity
import com.example.ui.theme.AlbumArtPastelExtractor
import com.example.ui.theme.LocalOrngTokens
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.composed
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Custom Rubber-Band Elastic Overscroll Physics Modifier for LazyColumns & Card Lists.
 * Absorbs vertical overscroll beyond top/bottom bounds with damped tanh resistance,
 * subtle elastic scale stretch, micro-haptic edge tick, and bouncy spring recoil on release.
 */
fun Modifier.brutalElasticOverscroll(
    maxPullDp: Dp = 36.dp
): Modifier = composed {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val maxPullPx = with(LocalDensity.current) { maxPullDp.toPx() }
    val overscrollAnim = remember { Animatable(0f) }
    var rawPull by remember { mutableFloatStateOf(0f) }
    var edgeTicked by remember { mutableStateOf(false) }

    val connection = remember(maxPullPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                // If already pulled, let opposite drag pull it smoothly back to zero first
                if (rawPull != 0f && ((rawPull > 0f && available.y < 0f) || (rawPull < 0f && available.y > 0f))) {
                    val prevSign = if (rawPull > 0f) 1f else -1f
                    val nextRaw = rawPull + available.y
                    val consumedY = if (nextRaw * prevSign <= 0f) {
                        val c = -rawPull
                        rawPull = 0f
                        edgeTicked = false
                        c
                    } else {
                        rawPull = nextRaw
                        available.y
                    }
                    val damped = (tanh((rawPull / (maxPullPx * 2.4f)).toDouble()).toFloat() * maxPullPx)
                    scope.launch { overscrollAnim.snapTo(damped) }
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source != NestedScrollSource.UserInput || abs(available.y) < 0.5f) return Offset.Zero
                rawPull = (rawPull + available.y * 0.65f).coerceIn(-maxPullPx * 4f, maxPullPx * 4f)
                val damped = (tanh((rawPull / (maxPullPx * 2.4f)).toDouble()).toFloat() * maxPullPx)
                if (!edgeTicked && abs(damped) > maxPullPx * 0.45f) {
                    edgeTicked = true
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                scope.launch { overscrollAnim.snapTo(damped) }
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (rawPull != 0f || abs(overscrollAnim.value) > 0.5f) {
                    rawPull = 0f
                    edgeTicked = false
                    overscrollAnim.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = 0.52f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                rawPull = 0f
                edgeTicked = false
                if (abs(overscrollAnim.value) > 0.5f) {
                    overscrollAnim.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = 0.52f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                }
                return Velocity.Zero
            }
        }
    }

    this
        .nestedScroll(connection)
        .graphicsLayer {
            val offset = overscrollAnim.value
            translationY = offset
            val stretch = (abs(offset) / maxPullPx.coerceAtLeast(1f)) * 0.022f
            scaleY = 1f + stretch
            scaleX = 1f - stretch * 0.35f
        }
}

/**
 * Physical Hard-Shadow Press Mechanics:
 * Pressing down physically translates the keycap/card along +X/+Y until it flattens flush
 * into its hard offset ink shadow, paired with crisp micro-haptic click feedback.
 */
@Composable
fun BrutalMechanicalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    borderColor: Color? = null,
    shadowOffset: Dp = 4.dp,
    cornerRadius: Dp = 14.dp,
    borderWidth: Dp = 2.4.dp,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val effectiveShadow = if (tokens.isIosGlass) 0.dp else shadowOffset
    val pressShift by animateDpAsState(
        targetValue = if (isPressed && effectiveShadow > 0.dp) effectiveShadow else 0.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessHigh),
        label = "keycap_shift"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && tokens.isIosGlass) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessHigh),
        label = "keycap_glass_scale"
    )

    LaunchedEffect(isPressed) {
        if (isPressed) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val shape = RoundedCornerShape(if (tokens.isIosGlass) 999.dp else cornerRadius)
    val bg = containerColor ?: tokens.palette.cardHighlight
    val resolvedBorder = borderColor ?: if (tokens.isIosGlass) Color.White.copy(alpha = 0.35f) else tokens.palette.borderColor

    Box(
        modifier = modifier
            .padding(end = effectiveShadow, bottom = effectiveShadow)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            },
        propagateMinConstraints = true
    ) {
        if (effectiveShadow > 0.dp) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = effectiveShadow, y = effectiveShadow)
                    .clip(shape)
                    .background(tokens.palette.ink)
            )
        }
        Box(
            modifier = Modifier
                .offset(x = pressShift, y = pressShift)
                .clip(shape)
                .background(bg, shape)
                .border(
                    width = if (tokens.isIosGlass) 1.dp else borderWidth,
                    color = resolvedBorder,
                    shape = shape
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
                .padding(contentPadding),
            contentAlignment = contentAlignment,
            content = content
        )
    }
}

/**
 * Chunky Notched Rotary Synth Knob with radial tick marks, glowing LED notch,
 * vertical drag control with haptic detents, and double-tap/reset button.
 */
@Composable
fun BrutalRotaryKnob(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onReset: () -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier,
    notches: Int = 11
) {
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current
    val normalized = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f))
        .coerceIn(0f, 1f)
    val sweepAngle = -135f + normalized * 270f
    val animAngle by animateFloatAsState(
        targetValue = sweepAngle,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "knob_angle"
    )
    var lastDetent by remember { mutableIntStateOf((normalized * notches).roundToInt()) }
    val latestNormalized by rememberUpdatedState(normalized)
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val latestOnReset by rememberUpdatedState(onReset)
    var dragNormalized by remember { mutableFloatStateOf(normalized) }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.palette.surface2)
            .border(if (tokens.isIosGlass) 1.dp else 2.2.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 9.5.sp,
                letterSpacing = 0.8.sp
            ),
            color = tokens.palette.inkMuted,
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .size(72.dp)
                .pointerInput(valueRange) {
                    var lastTapMs = 0L
                    val dragSpanPx = 124.dp.toPx()
                    val slopPx = 3.dp.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                        down.consume()
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.5f
                        val startPos = down.position
                        var prevPos = startPos
                        var prevAngleDeg = Math.toDegrees(
                            kotlin.math.atan2((startPos.y - cy).toDouble(), (startPos.x - cx).toDouble())
                        ).toFloat()
                        dragNormalized = latestNormalized
                        var moved = false

                        while (true) {
                            val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            change.consume()
                            if (!change.pressed) break
                            val pos = change.position
                            val distFromStart = kotlin.math.hypot((pos.x - startPos.x).toDouble(), (pos.y - startPos.y).toDouble()).toFloat()
                            if (!moved && distFromStart < slopPx) continue
                            moved = true

                            val dx = pos.x - prevPos.x
                            val dy = pos.y - prevPos.y
                            val curDist = kotlin.math.hypot((pos.x - cx).toDouble(), (pos.y - cy).toDouble()).toFloat()
                            val curAngleDeg = Math.toDegrees(
                                kotlin.math.atan2((pos.y - cy).toDouble(), (pos.x - cx).toDouble())
                            ).toFloat()

                            val delta = if (curDist > size.width * 0.14f) {
                                var dAngle = curAngleDeg - prevAngleDeg
                                if (dAngle > 180f) dAngle -= 360f
                                if (dAngle < -180f) dAngle += 360f
                                (dAngle / 270f).coerceIn(-0.22f, 0.22f)
                            } else {
                                ((-dy + dx * 0.45f) / dragSpanPx).coerceIn(-0.18f, 0.18f)
                            }

                            if (kotlin.math.abs(delta) > 0.0005f) {
                                dragNormalized = (dragNormalized + delta).coerceIn(0f, 1f)
                                val detent = (dragNormalized * notches).roundToInt()
                                if (detent != lastDetent) {
                                    lastDetent = detent
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                val mapped = valueRange.start + dragNormalized * (valueRange.endInclusive - valueRange.start)
                                latestOnValueChange(mapped)
                                prevPos = pos
                                prevAngleDeg = curAngleDeg
                            }
                        }

                        if (!moved) {
                            val now = System.currentTimeMillis()
                            if (now - lastTapMs < 340L) {
                                lastTapMs = 0L
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                latestOnReset()
                            } else {
                                lastTapMs = now
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width * 0.5f, size.height * 0.5f)
                val outerR = size.minDimension * 0.48f
                val knobR = size.minDimension * 0.34f

                // Radial calibration tick marks around the dial
                for (i in 0..notches) {
                    val frac = i.toFloat() / notches.toFloat()
                    val deg = -135f + frac * 270f - 90f
                    val rad = deg * (PI.toFloat() / 180f)
                    val isLit = frac <= normalized + 0.02f
                    val p0 = Offset(c.x + cos(rad) * (knobR + 4.dp.toPx()), c.y + sin(rad) * (knobR + 4.dp.toPx()))
                    val p1 = Offset(c.x + cos(rad) * outerR, c.y + sin(rad) * outerR)
                    drawLine(
                        color = if (isLit) accentColor else tokens.palette.ink.copy(alpha = 0.32f),
                        start = p0,
                        end = p1,
                        strokeWidth = if (i % 5 == 0) 2.6.dp.toPx() else 1.7.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Hard ink shadow behind knob cap
                drawCircle(
                    color = Color(0xFF111111),
                    radius = knobR,
                    center = c + Offset(2.5.dp.toPx(), 2.5.dp.toPx())
                )
                // Tactile knob body
                drawCircle(
                    color = Color(0xFF1E1E24),
                    radius = knobR,
                    center = c
                )
                drawCircle(
                    color = tokens.palette.borderColor,
                    radius = knobR,
                    center = c,
                    style = Stroke(width = 2.2.dp.toPx())
                )
                // Glowing indicator notch
                val pointerRad = (animAngle - 90f) * (PI.toFloat() / 180f)
                val notchStart = Offset(c.x + cos(pointerRad) * (knobR * 0.25f), c.y + sin(pointerRad) * (knobR * 0.25f))
                val notchEnd = Offset(c.x + cos(pointerRad) * (knobR * 0.85f), c.y + sin(pointerRad) * (knobR * 0.85f))
                drawLine(
                    color = accentColor,
                    start = notchStart,
                    end = notchEnd,
                    strokeWidth = 3.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.sp
                ),
                color = tokens.palette.ink,
                maxLines = 1
            )
            Text(
                text = "↺",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 11.sp),
                color = tokens.palette.inkMuted,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onReset()
                    }
                    .padding(horizontal = 3.dp)
            )
        }
    }
}

/**
 * Heavy Industrial Flip-Up Toggle Switch with Glowing LED Indicator Dot.
 */
@Composable
fun BrutalFlipToggleSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    ledColor: Color = Color(0xFFCCFF00),
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current
    val leverOffset by animateDpAsState(
        targetValue = if (checked) (-7).dp else 7.dp,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "flip_switch"
    )
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (checked) Color(0xFF16161C) else tokens.palette.surface2)
            .border(if (tokens.isIosGlass) 1.dp else 2.2.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onCheckedChange(!checked)
            }
            .padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // LED dot
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(if (checked) ledColor else Color(0xFF454552))
                .border(1.4.dp, Color(0xFF111111), CircleShape)
        )
        // Recessed toggle well + heavy mechanical switch bat
        Box(
            modifier = Modifier
                .width(24.dp)
                .height(34.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0B0B0F))
                .border(1.6.dp, Color(0xFF555562), RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .offset(y = leverOffset)
                    .width(18.dp)
                    .height(14.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (checked) ledColor else Color(0xFFD8DAE6))
                    .border(1.4.dp, Color(0xFF111111), RoundedCornerShape(4.dp))
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 8.5.sp
            ),
            color = if (checked) Color.White else tokens.palette.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Spring-Loaded Studio Fader with Millimeter Calibration Tick Marks.
 */
@Composable
fun BrutalMillimeterFader(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current
    val frac = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f))
        .coerceIn(0f, 1f)
    var lastTick by remember { mutableIntStateOf((frac * 20).roundToInt()) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.9.sp
                ),
                color = tokens.palette.inkMuted
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black
                ),
                color = tokens.palette.ink
            )
        }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF14141A))
                .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                .pointerInput(valueRange) {
                    detectTapGestures { pos ->
                        val f = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onValueChange(valueRange.start + f * (valueRange.endInclusive - valueRange.start))
                    }
                }
                .pointerInput(valueRange) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val f = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val tick = (f * 20).roundToInt()
                        if (tick != lastTick) {
                            lastTick = tick
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onValueChange(valueRange.start + f * (valueRange.endInclusive - valueRange.start))
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val pad = 12.dp.toPx()
                val usableW = (size.width - pad * 2f).coerceAtLeast(1f)
                val cy = size.height * 0.5f

                // Millimeter calibration ticks top & bottom
                for (i in 0..20) {
                    val tx = pad + usableW * (i / 20f)
                    val major = i % 5 == 0
                    val tickH = if (major) 7.dp.toPx() else 4.dp.toPx()
                    val tickColor = if (i / 20f <= frac) accentColor.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.28f)
                    drawLine(tickColor, Offset(tx, 2.dp.toPx()), Offset(tx, 2.dp.toPx() + tickH), strokeWidth = if (major) 1.6f else 1f)
                    drawLine(tickColor, Offset(tx, size.height - 2.dp.toPx() - tickH), Offset(tx, size.height - 2.dp.toPx()), strokeWidth = if (major) 1.6f else 1f)
                }

                // Recessed fader slot
                drawLine(Color(0xFF070709), Offset(pad, cy), Offset(size.width - pad, cy), strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)
                drawLine(accentColor, Offset(pad, cy), Offset(pad + usableW * frac, cy), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)

                // Chunky studio mixer fader cap
                val capX = pad + usableW * frac
                val capW = 18.dp.toPx()
                val capH = 22.dp.toPx()
                drawRoundRect(
                    color = Color(0xFFF5F5FA),
                    topLeft = Offset(capX - capW * 0.5f, cy - capH * 0.5f),
                    size = Size(capW, capH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
                drawRoundRect(
                    color = Color(0xFF111111),
                    topLeft = Offset(capX - capW * 0.5f, cy - capH * 0.5f),
                    size = Size(capW, capH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx())
                )
                drawLine(
                    color = Color(0xFF111111),
                    start = Offset(capX, cy - capH * 0.34f),
                    end = Offset(capX, cy + capH * 0.34f),
                    strokeWidth = 2.dp.toPx()
                )
            }
        }
    }
}

/**
 * Live Twin Analog Studio VU Needle Meter panel bouncing to actual L/R audio telemetry.
 */
@Composable
fun AnalogVuNeedleMeter(
    leftLevel: Float,
    rightLevel: Float,
    isClipping: Boolean,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val smoothL by animateFloatAsState(
        targetValue = if (isPlaying) leftLevel.coerceIn(0.05f, 1f) else 0.04f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMedium),
        label = "vu_l"
    )
    val smoothR by animateFloatAsState(
        targetValue = if (isPlaying) rightLevel.coerceIn(0.05f, 1f) else 0.04f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMedium),
        label = "vu_r"
    )
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf("CH-L · VU" to smoothL, "CH-R · VU" to smoothR).forEach { (chLabel, lvl) ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFFFF7E0))
                    .border(if (tokens.isIosGlass) 1.dp else 2.2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = chLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 9.sp
                        ),
                        color = Color(0xFF111111)
                    )
                    // Live Peak LED
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isClipping || lvl > 0.85f) Color(0xFFFF2E55) else Color(0xFF333333))
                    )
                }
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                ) {
                    val pivot = Offset(size.width * 0.5f, size.height * 1.08f)
                    val radius = size.height * 0.92f
                    // Scale ticks (-20 dB .. 0 .. +3 dB)
                    for (t in 0..10) {
                        val deg = -54f + t * 10.8f
                        val rad = deg * (PI.toFloat() / 180f)
                        val isRedZone = t >= 8
                        val p0 = Offset(pivot.x + sin(rad) * (radius * 0.78f), pivot.y - cos(rad) * (radius * 0.78f))
                        val p1 = Offset(pivot.x + sin(rad) * radius, pivot.y - cos(rad) * radius)
                        drawLine(
                            color = if (isRedZone) Color(0xFFE5253F) else Color(0xFF18181D),
                            start = p0,
                            end = p1,
                            strokeWidth = if (t % 2 == 0) 2.2f else 1.2f
                        )
                    }
                    // Sweeping VU Needle
                    val needleDeg = -52f + lvl * 104f
                    val needleRad = needleDeg * (PI.toFloat() / 180f)
                    val tip = Offset(pivot.x + sin(needleRad) * (radius * 0.96f), pivot.y - cos(needleRad) * (radius * 0.96f))
                    drawLine(Color(0xFFE5253F), pivot, tip, strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round)
                    drawCircle(Color(0xFF111111), radius = 4.dp.toPx(), center = Offset(pivot.x, size.height - 2.dp.toPx()))
                }
            }
        }
    }
}

/**
 * Kinetic High-Contrast Brutalist Marquee Ticker Strip for long titles & raw audio specs.
 */
@Composable
fun BrutalMarqueeTicker(
    text: String,
    bassPulse: Float = 0f,
    bgColor: Color = Color(0xFF111111),
    textColor: Color = Color(0xFFCCFF00),
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val pulseScale by animateFloatAsState(
        targetValue = 1f + (bassPulse * 0.03f).coerceIn(0f, 0.04f),
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessHigh),
        label = "ticker_bass"
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(if (tokens.isIosGlass) 999.dp else 9.dp))
            .background(bgColor)
            .border(if (tokens.isIosGlass) 1.dp else 2.dp, tokens.palette.borderColor, RoundedCornerShape(if (tokens.isIosGlass) 999.dp else 9.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 10.5.sp,
                letterSpacing = (0.7f + bassPulse * 0.8f).sp
            ),
            color = textColor,
            maxLines = 1,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { scaleY = pulseScale }
                .basicMarquee(iterations = Int.MAX_VALUE, velocity = 42.dp)
        )
    }
}

/**
 * Magnetic Snap & Elastic Scrubber Bar:
 * Chunky bold-bordered progress track that elastically stretches its playhead thumb on drag,
 * floats a bold timestamp flag above the finger, and snaps magnetically to chapter/chorus markers.
 */
@Composable
fun BrutalElasticScrubber(
    positionMs: Long,
    durationMs: Long,
    snapPointsMs: List<Long> = emptyList(),
    isBlurredGlassStage: Boolean = false,
    onScrubbingChanged: (Boolean) -> Unit,
    onSeekMs: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current
    val safeDur = durationMs.coerceAtLeast(1L)
    var isDragging by remember { mutableStateOf(false) }
    var dragFrac by remember { mutableFloatStateOf((positionMs.toFloat() / safeDur).coerceIn(0f, 1f)) }
    var lastSnappedMarker by remember { mutableIntStateOf(-1) }

    val displayFrac = if (isDragging) dragFrac else (positionMs.toFloat() / safeDur).coerceIn(0f, 1f)
    val thumbStretchX by animateFloatAsState(
        targetValue = if (isDragging) 1.38f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
        label = "scrubber_stretch_x"
    )
    val thumbStretchY by animateFloatAsState(
        targetValue = if (isDragging) 1.24f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
        label = "scrubber_stretch_y"
    )

    // Built-in chorus/quarter snap anchors combined with user bookmarks
    val effectiveSnapFracs = remember(snapPointsMs, safeDur) {
        val bmFracs = snapPointsMs.map { (it.toFloat() / safeDur).coerceIn(0.02f, 0.98f) }
        if (bmFracs.isNotEmpty()) bmFracs else listOf(0.25f, 0.50f, 0.75f)
    }

    fun applyMagneticSnap(rawFrac: Float): Float {
        val threshold = 0.024f
        effectiveSnapFracs.forEachIndexed { idx, anchor ->
            if (abs(rawFrac - anchor) < threshold) {
                if (lastSnappedMarker != idx) {
                    lastSnappedMarker = idx
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                return anchor
            }
        }
        lastSnappedMarker = -1
        return rawFrac
    }

    Column(modifier = modifier.fillMaxWidth()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .testTag("np_seek_slider")
                .pointerInput(safeDur, effectiveSnapFracs) {
                    detectTapGestures { offset ->
                        val f = applyMagneticSnap((offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSeekMs((f * safeDur).toLong())
                    }
                }
                .pointerInput(safeDur, effectiveSnapFracs) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            onScrubbingChanged(true)
                            dragFrac = applyMagneticSnap((offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val raw = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            dragFrac = applyMagneticSnap(raw)
                        },
                        onDragEnd = {
                            onSeekMs((dragFrac * safeDur).toLong())
                            isDragging = false
                            onScrubbingChanged(false)
                        },
                        onDragCancel = {
                            isDragging = false
                            onScrubbingChanged(false)
                        }
                    )
                },
            contentAlignment = Alignment.BottomStart
        ) {
            val trackMaxWidth = this.maxWidth
            // Floating Timestamp Flag above finger while dragging
            if (isDragging) {
                val previewMs = (dragFrac * safeDur).toLong()
                val flagWidth = 68.dp
                val rawX = trackMaxWidth * dragFrac - flagWidth / 2
                val clampedX = rawX.coerceIn(0.dp, (trackMaxWidth - flagWidth).coerceAtLeast(0.dp))
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = clampedX, y = 0.dp)
                        .width(flagWidth)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xFF111111))
                        .border(1.8.dp, Color(0xFFCCFF00), RoundedCornerShape(7.dp))
                        .padding(vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = formatDurationMs(previewMs),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp
                        ),
                        color = Color(0xFFCCFF00)
                    )
                }
            }

            // Chunky Brutalist Track + Snap Notches + Elastic Playhead Thumb
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
                    .align(Alignment.BottomCenter),
                contentAlignment = Alignment.CenterStart
            ) {
                val trackShape = RoundedCornerShape(if (isBlurredGlassStage) 999.dp else 7.dp)
                val trackBorder = if (isBlurredGlassStage) Color.White.copy(alpha = 0.35f) else tokens.palette.ink
                val activeFill = if (isBlurredGlassStage) Color(0xFFCCFF00) else tokens.palette.accent
                val trackBg = if (isBlurredGlassStage) Color.White.copy(alpha = 0.18f) else tokens.palette.surface2

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(trackShape)
                        .background(trackBg)
                        .border(if (isBlurredGlassStage) 1.dp else 2.2.dp, trackBorder, trackShape)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(displayFrac.coerceAtLeast(0.01f))
                            .fillMaxHeight()
                            .background(activeFill)
                    )
                    // Snap marker notches
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        effectiveSnapFracs.forEach { sf ->
                            val x = size.width * sf
                            drawLine(
                                color = if (sf <= displayFrac) Color(0xFF111111).copy(alpha = 0.55f) else trackBorder.copy(alpha = 0.45f),
                                start = Offset(x, 0f),
                                end = Offset(x, size.height),
                                strokeWidth = 2.dp.toPx()
                            )
                        }
                    }
                }

                // Elastic Playhead Thumb (snaps with coral-gold highlight when locked on a marker)
                val isSnapped = isDragging && lastSnappedMarker >= 0
                val thumbSize = 20.dp
                val thumbX = (trackMaxWidth - thumbSize).coerceAtLeast(0.dp) * displayFrac
                Box(
                    modifier = Modifier
                        .offset(x = thumbX)
                        .size(thumbSize)
                        .graphicsLayer {
                            scaleX = thumbStretchX * if (isSnapped) 1.15f else 1f
                            scaleY = thumbStretchY * if (isSnapped) 1.15f else 1f
                        }
                        .clip(RoundedCornerShape(if (isBlurredGlassStage) 999.dp else 6.dp))
                        .background(if (isSnapped) Color(0xFFFF785A) else Color(0xFFCCFF00))
                        .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(if (isBlurredGlassStage) 999.dp else 6.dp))
                )
            }
        }

        Spacer(Modifier.height(3.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val stampColor = if (isBlurredGlassStage) Color.White.copy(alpha = 0.85f) else tokens.palette.inkMuted
            Text(
                text = formatDurationMs(if (isDragging) (dragFrac * safeDur).toLong() else positionMs),
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                color = stampColor,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = formatDurationMs(durationMs),
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                color = stampColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Rubber-Band Sticker & Card Slap Stamp Physics:
 * Triggers a playful, snappy tilted Neo-Brutalist stamp ("LIKED!", "QUEUED →", "HI-RES VERIFIED")
 * slamming onto the corner with spring recoil & auto-dismissal.
 */
data class SlapStampEvent(
    val id: Long = System.currentTimeMillis(),
    val text: String,
    val bgColor: Color = Color(0xFFCCFF00),
    val tiltDegrees: Float = -8f
)

@Composable
fun BrutalSlapStampOverlay(
    event: SlapStampEvent?,
    onFinished: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current
    var visibleEvent by remember { mutableStateOf<SlapStampEvent?>(null) }
    val scaleAnim = remember { Animatable(2.1f) }

    LaunchedEffect(event?.id) {
        if (event != null) {
            visibleEvent = event
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            scaleAnim.snapTo(2.15f)
            scaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.42f,
                    stiffness = Spring.StiffnessMedium
                )
            )
            delay(1350L)
            visibleEvent = null
            onFinished()
        }
    }

    val current = visibleEvent
    AnimatedVisibility(
        visible = current != null,
        enter = scaleIn(spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium)),
        exit = fadeOut(tween(240, easing = FastOutSlowInEasing)),
        modifier = modifier
    ) {
        if (current != null) {
            val ink = AlbumArtPastelExtractor.ensureReadableInk(Color(0xFF111111), current.bgColor)
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = scaleAnim.value
                        scaleY = scaleAnim.value
                        rotationZ = current.tiltDegrees
                    }
                    .padding(end = 4.dp, bottom = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 4.dp, y = 4.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF111111))
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(current.bgColor)
                        .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = current.text.uppercase(),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        ),
                        color = ink
                    )
                }
            }
        }
    }
}

/**
 * Raw Technical Equipment Micro-Stamps for Track Rows & Album Cards (FLAC, 24/96, SYNCED LRC, YT).
 */
@Composable
fun RawTechSpecBadgeRow(
    track: TrackEntity,
    hasSyncedLyrics: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val stamps = remember(track.id, track.codec, track.bitDepth, track.sampleRateHz, hasSyncedLyrics) {
        buildList {
            if (track.id.startsWith("yt_")) {
                add("YT" to Color(0xFFFF6B81))
            }
            val codecTag = track.codec.uppercase().take(6).ifBlank { "AUDIO" }
            add(
                codecTag to when {
                    codecTag.contains("FLAC") || codecTag.contains("WAV") || codecTag.contains("ALAC") -> Color(0xFFCCFF00)
                    else -> Color(0xFFFFD84D)
                }
            )
            if (track.bitDepth >= 24 || track.sampleRateHz >= 48000) {
                val khz = if (track.sampleRateHz % 1000 == 0) "${track.sampleRateHz / 1000}" else String.format(Locale.US, "%.1f", track.sampleRateHz / 1000f)
                add("${track.bitDepth}/$khz" to Color(0xFFC7B8FF))
            }
            if (hasSyncedLyrics) {
                add("SYNCED LRC" to Color(0xFF8CFF9B))
            }
        }
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        stamps.forEach { (label, bg) ->
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(bg)
                    .border(1.2.dp, Color(0xFF111111), RoundedCornerShape(4.dp))
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 8.sp,
                        letterSpacing = 0.4.sp
                    ),
                    color = Color(0xFF111111),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}
