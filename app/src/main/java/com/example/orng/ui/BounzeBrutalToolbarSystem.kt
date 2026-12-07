@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.example.orng.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Authentic Neo-Brutalist Hardware Key Stamp Button for SCAN, SPINE VIEW, AUTO SORT,
 * BOOKSHELF, SHUFFLE, PLAY ALL, and studio toolbar controls across the entire app.
 *
 * - Uniform 40.dp tactile height (eliminates uneven jagged pill rows)
 * - Crisp 2.5.dp solid ink outline + 3.5.dp hard offset shadow
 * - Spring depress-into-shadow tactile click + haptic snap
 * - Automatic WCAG ink contrast for both light & dark Neo-Brutalist themes
 */
@Composable
fun BounzeBrutalKeyButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    isActive: Boolean = false,
    isSpinning: Boolean = false,
    activeFill: Color = Color(0xFFCCFF00),
    inactiveFill: Color = Color(0xFFFAF6EE),
    borderInk: Color = Color(0xFF0A0A0E),
    shadowOffset: Dp = 3.5.dp,
    cornerRadius: Dp = 10.dp,
    fontFamily: FontFamily = FontFamily.Monospace,
    badgeText: String? = null
) {
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val shift by animateDpAsState(
        targetValue = if (pressed) shadowOffset else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = 950f
        ),
        label = "brutalKeyDepress"
    )

    val fill by animateColorAsState(
        targetValue = if (isActive) activeFill else inactiveFill,
        animationSpec = tween(150),
        label = "brutalKeyFill"
    )

    val fgInk = remember(fill) {
        if (fill.luminance() > 0.42f) Color(0xFF0A0A0E) else Color(0xFFFAF7F0)
    }

    val spinDeg = if (isSpinning) {
        val inf = rememberInfiniteTransition(label = "keySpin")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "keySpinDeg"
        ).value
    } else 0f

    val shape = RoundedCornerShape(cornerRadius)

    Box(modifier = modifier.padding(end = shadowOffset, bottom = shadowOffset)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowOffset, y = shadowOffset)
                .clip(shape)
                .background(borderInk)
        )
        Row(
            modifier = Modifier
                .offset(x = shift, y = shift)
                .defaultMinSize(minHeight = 40.dp)
                .clip(shape)
                .background(fill)
                .border(2.5.dp, borderInk, shape)
                .clickable(interactionSource = interaction, indication = null) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
                .padding(horizontal = 13.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isActive) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (fgInk == Color(0xFF0A0A0E)) Color(0xFF0A0A0E) else Color(0xFFCCFF00))
                )
                Spacer(Modifier.width(5.dp))
            }
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = fgInk,
                    modifier = Modifier
                        .size(16.dp)
                        .rotate(spinDeg)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label.uppercase(),
                color = fgInk,
                fontFamily = fontFamily,
                fontWeight = FontWeight.Black,
                fontSize = 11.sp,
                letterSpacing = 0.65.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!badgeText.isNullOrBlank()) {
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(borderInk)
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = badgeText.uppercase(),
                        color = Color(0xFFCCFF00),
                        fontFamily = fontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.sp,
                        letterSpacing = 0.4.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun BounzeBrutalToolbarWrap(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        content()
    }
}
