package com.example.orng.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * High-Craft 1:1 Neo-Brutalist Theme Preview Square for LaunchWalkthroughScreen.
 *
 * Instead of flat color blobs, each square renders a razor-sharp miniature BOUNZE!
 * player mockup (window bar dots, mini cover art card, equalizer bars, mini play stamp,
 * 3-swatch palette dots, thick ink border, solid offset shadow, spring-pop selection lift,
 * corner ACTIVE check stamp, and high-contrast nameplate bar).
 */
@Composable
fun BounzeWalkthroughThemeSquare(
    themeName: String,
    bgColor: Color,
    surfaceColor: Color,
    accentColor: Color,
    secondaryColor: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    monoFont: FontFamily = FontFamily.Monospace
) {
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val hardInk = Color(0xFF0A0A0E)
    val shadowDp = if (isSelected) 5.dp else 3.dp
    val shift by animateDpAsState(
        targetValue = if (pressed) shadowDp else 0.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 900f),
        label = "themeSqDepress"
    )
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.03f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 540f),
        label = "themeSqScale"
    )

    val labelInk = remember(accentColor, bgColor, isSelected) {
        val barBg = if (isSelected) accentColor else surfaceColor
        if (barBg.luminance() > 0.42f) hardInk else Color(0xFFFAF7F0)
    }
    val playInk = remember(accentColor) {
        if (accentColor.luminance() > 0.42f) hardInk else Color.White
    }
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .padding(end = shadowDp, bottom = shadowDp)
    ) {
        // Hard Neo-Brutalist offset shadow
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowDp, y = shadowDp)
                .clip(shape)
                .background(if (isSelected) accentColor else hardInk)
                .border(if (isSelected) 2.dp else 0.dp, hardInk, shape)
        )

        // Main 1:1 Theme Preview Square Card
        Column(
            modifier = Modifier
                .fillMaxSize()
                .offset(x = shift, y = shift)
                .clip(shape)
                .background(bgColor)
                .border(if (isSelected) 3.dp else 2.2.dp, hardInk, shape)
                .clickable(interactionSource = interaction, indication = null) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
        ) {
            // Top Miniature Window Bar + 3-Swatch Palette Dots
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(surfaceColor)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(accentColor).border(1.dp, hardInk, CircleShape))
                    Box(Modifier.size(7.dp).clip(CircleShape).background(secondaryColor).border(1.dp, hardInk, CircleShape))
                    Box(Modifier.size(7.dp).clip(CircleShape).background(bgColor).border(1.dp, hardInk, CircleShape))
                }
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                            .border(1.6.dp, hardInk, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected",
                            tint = playInk,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }

            // Divider rule
            Box(Modifier.fillMaxWidth().height(1.8.dp).background(hardInk))

            // Miniature Live Player Card Preview inside the square
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(surfaceColor)
                        .border(1.8.dp, hardInk, RoundedCornerShape(8.dp))
                        .padding(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Mini album artwork square
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(secondaryColor)
                            .border(1.6.dp, hardInk, RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(accentColor)
                                .border(1.2.dp, hardInk, CircleShape)
                        )
                    }

                    // Mini waveform + title skeleton lines
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.85f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (surfaceColor.luminance() > 0.45f) hardInk else Color.White)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            listOf(6.dp, 11.dp, 8.dp, 13.dp, 7.dp).forEachIndexed { i, h ->
                                Box(
                                    modifier = Modifier
                                        .width(3.5.dp)
                                        .height(h)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(if (i % 2 == 0) accentColor else secondaryColor)
                                )
                            }
                        }
                    }

                    // Mini play button stamp
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(accentColor)
                            .border(1.5.dp, hardInk, RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = playInk,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            // Bottom Nameplate Footer
            Box(Modifier.fillMaxWidth().height(1.8.dp).background(hardInk))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isSelected) accentColor else surfaceColor)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = themeName.uppercase(),
                    color = labelInk,
                    fontFamily = monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.sp,
                    letterSpacing = 0.6.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
