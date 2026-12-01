package com.example.orng.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalOrngTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class BrutalStickerKind {
    STARBURST,
    CASSETTE,
    LIGHTNING,
    HAPPY_CLOUD,
    VINYL_MINI,
    BOOMBOX,
    COMIC_SPARK,
    TAPE_STRIP,
    SMILEY_BOMB,
    RETRO_TV,
    SYNTH_KEYS,
    DANCING_NOTE
}

enum class BrutalDividerStyle {
    ZIGZAG,
    CHECKER,
    HAZARD
}

/**
 * Clean Swiss / Editorial Neo-Brutalist architectural registration marks.
 * Subtle corner crop ticks only — zero floating clipart or AI-looking cartoons.
 */
@Composable
fun NeoBrutalAmbientCanvas(
    enabled: Boolean = true,
    reducedMotion: Boolean = false,
    alpha: Float = 0.85f,
    beatPulse: Float = 0f,
    modifier: Modifier = Modifier
) {
    if (!enabled) return
    val tokens = LocalOrngTokens.current
    val tickColor = tokens.palette.ink.copy(alpha = if (tokens.palette.isDark) 0.14f else 0.12f)

    Canvas(modifier = modifier.fillMaxSize()) {
        val margin = 14.dp.toPx()
        val arm = 8.dp.toPx()
        val sw = 1.2.dp.toPx()

        // Top-left & Top-right subtle Swiss print registration ticks
        drawLine(tickColor, Offset(margin, margin), Offset(margin + arm, margin), sw)
        drawLine(tickColor, Offset(margin, margin), Offset(margin, margin + arm), sw)

        drawLine(tickColor, Offset(size.width - margin, margin), Offset(size.width - margin - arm, margin), sw)
        drawLine(tickColor, Offset(size.width - margin, margin), Offset(size.width - margin, margin + arm), sw)

        // Bottom-left & Bottom-right subtle Swiss print registration ticks
        drawLine(tickColor, Offset(margin, size.height - margin), Offset(margin + arm, size.height - margin), sw)
        drawLine(tickColor, Offset(margin, size.height - margin), Offset(margin, size.height - margin - arm), sw)

        drawLine(tickColor, Offset(size.width - margin, size.height - margin), Offset(size.width - margin - arm, size.height - margin), sw)
        drawLine(tickColor, Offset(size.width - margin, size.height - margin), Offset(size.width - margin, size.height - margin - arm), sw)
    }
}

/**
 * Minimal Swiss geometric accent mark (replaces AI-clipart stickers across screens).
 */
@Composable
fun NeoBrutalCartoonSticker(
    kind: BrutalStickerKind,
    size: Dp = 24.dp,
    primaryColor: Color = Color(0xFFCCFF00),
    secondaryColor: Color = Color(0xFFFF9DE2),
    rotationDeg: Float = 0f,
    modifier: Modifier = Modifier
) {
    // Intentionally minimal geometric Swiss dot/square mark for clean editorial polish
    val tokens = LocalOrngTokens.current
    Box(
        modifier = modifier
            .size((size * 0.42f).coerceIn(8.dp, 14.dp))
            .clip(RoundedCornerShape(3.dp))
            .background(primaryColor)
            .border(1.5.dp, tokens.palette.ink, RoundedCornerShape(3.dp))
    )
}

/**
 * Clean minimal signal meter indicator (replaces cartoon boombox).
 */
@Composable
fun NeoBrutalBouncingBoombox(
    isPlaying: Boolean,
    beatPulse: Float = 0.4f,
    size: Dp = 36.dp,
    bodyColor: Color = Color(0xFF7CD4FF),
    speakerColor: Color = Color(0xFFCCFF00),
    modifier: Modifier = Modifier
) {
    NeoBrutalMiniEqBars(
        isPlaying = isPlaying,
        barColor = speakerColor,
        modifier = modifier.size(width = 22.dp, height = 18.dp)
    )
}

/**
 * Clean editorial note banner (replaces comic speech bubble).
 */
@Composable
fun NeoBrutalComicSpeechBubble(
    text: String,
    bgColor: Color = Color(0xFFFFFBF0),
    textColor: Color = Color(0xFF111111),
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .border(1.8.dp, Color(0xFF111111), shape)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black
            ),
            color = textColor
        )
    }
}

/**
 * Clean 3-square Swiss palette bar (replaces bobbing cartoon wave row).
 */
@Composable
fun NeoBrutalGeometricWaveRow(
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(tokens.palette.accent, tokens.palette.cardHighlight, tokens.palette.ink).forEach { col ->
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(col)
                    .border(1.dp, tokens.palette.ink)
            )
        }
    }
}

/**
 * Crisp radial burst animation for celebratory actions.
 */
@Composable
fun NeoBrutalConfettiBurst(
    triggerKey: Int,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(1f) }
    LaunchedEffect(triggerKey) {
        if (triggerKey > 0) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
        }
    }
    if (triggerKey <= 0 || progress.value >= 0.99f) return

    val t = progress.value
    val palette = listOf(Color(0xFFCCFF00), Color(0xFFFF9DE2), Color(0xFF7CD4FF), Color(0xFFFFD84D))

    Canvas(modifier = modifier.fillMaxSize()) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.45f
        val alpha = (1f - t).coerceIn(0f, 1f)
        for (i in 0 until 10) {
            val angle = (i * (360f / 10f)) * (PI.toFloat() / 180f)
            val dist = (24.dp.toPx() + (i % 3) * 20.dp.toPx()) * t
            val px = cx + cos(angle) * dist
            val py = cy + sin(angle) * dist
            val col = palette[i % palette.size].copy(alpha = alpha)
            drawRect(col, Offset(px - 3.dp.toPx(), py - 3.dp.toPx()), Size(6.dp.toPx(), 6.dp.toPx()))
        }
    }
}

/**
 * Clean, authentic Neo-Brutalist 2dp editorial ink rule (zero yellow-black hazard stripes).
 */
@Composable
fun NeoBrutalDividerStrip(
    style: BrutalDividerStyle = BrutalDividerStyle.ZIGZAG,
    accentColor: Color = Color(0xFFCCFF00),
    height: Dp = 2.dp,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val ink = tokens.palette.borderColor

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(2.dp)
    ) {
        drawLine(
            color = ink.copy(alpha = 0.25f),
            start = Offset(0f, size.height * 0.5f),
            end = Offset(size.width, size.height * 0.5f),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Butt
        )
    }
}

/**
 * Clean, sharp Neo-Brutalist typographic badge (flat, un-tilted).
 */
@Composable
fun NeoBrutalCornerStamp(
    text: String,
    bgColor: Color = Color(0xFFFFD84D),
    textColor: Color = Color(0xFF111111),
    rotationDeg: Float = 0f,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .border(1.6.dp, Color(0xFF111111), shape)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 9.sp,
                letterSpacing = 0.6.sp
            ),
            color = textColor,
            maxLines = 1
        )
    }
}
