package com.example.orng.companion

import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.ui.OrngCard
import com.example.orng.ui.bouncyClick
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Authentic Neo-Brutalist graphic art stamps & poster styles inspired by print zines,
 * brutalist posters, pop-art decals, and wireframe tech badges — zero dancing stick figures.
 */
enum class WeirdCartoonCast(val id: String, val label: String, val tagline: String) {
    WORLY_BLOB("worly_blob", "Brutal Smiley", "Hand-inked pop-art smiley stamp, sparkle & thick ink"),
    DINER_BURGER("diner_burger", "Pop Starburst", "Jagged comic starburst badge & bold graphic blocks"),
    ALIEN_FRIES("alien_fries", "Tech Sector", "Wireframe HUD reticle, hazard stripes & signal lime"),
    STARBURST_SNEAKS("starburst_sneaks", "Poster Fest", "Bauhaus brutalist geometric blocks & halftone arcs"),
    CLOUD_DRIFTER("cloud_drifter", "Vinyl Zine", "Press-inked spinning vinyl stamp & editorial rings");

    companion object {
        fun byId(id: String): WeirdCartoonCast = entries.firstOrNull { it.id == id } ?: WORLY_BLOB
    }
}

enum class CartoonEpisode(
    val id: String,
    val title: String,
    val subtitle: String,
    val cast: WeirdCartoonCast,
    val bgHex: Long,
    val stageAccentHex: Long
) {
    WORLY_BOUNCE(
        "worly_bounce",
        "BOARD 01 · BRUTALISME STICKER SHEET",
        "Warm cream canvas, sunny ink smiley, peace stamp & bold borders",
        WeirdCartoonCast.WORLY_BLOB,
        0xFFFDF8F2,
        0xFFFFD84D
    ),
    DINER_DROP(
        "diner_drop",
        "BOARD 02 · ACID POP-ART STARBURST",
        "Acid lime print plate with jagged comic starburst & violet shadow",
        WeirdCartoonCast.DINER_BURGER,
        0xFFD2F56F,
        0xFFB39CFF
    ),
    STARBURST_SKATE(
        "starburst_skate",
        "BOARD 03 · BRUTALISM FEST POSTER",
        "Stacked high-contrast cobalt, coral & sunny festival grid blocks",
        WeirdCartoonCast.STARBURST_SNEAKS,
        0xFFFFE14D,
        0xFFFF6B57
    ),
    ALIEN_FRIES_ARCADE(
        "alien_fries_arcade",
        "BOARD 04 · SECTOR TECH WIREFRAME",
        "Obsidian technical schematic with signal-lime crosshairs & bars",
        WeirdCartoonCast.ALIEN_FRIES,
        0xFF141418,
        0xFFCCFF00
    ),
    CLOUD_TURNTABLE(
        "cloud_turntable",
        "BOARD 05 · KRAFT VINYL ZINE STAMP",
        "Editorial kraft paper press with spinning 33 RPM graphic disc",
        WeirdCartoonCast.CLOUD_DRIFTER,
        0xFFE7D3B3,
        0xFFFF7A9E
    )
}

/**
 * Trigger event passed to CartoonTransitionOverlay when navigating tabs or switching themes.
 */
data class CartoonTransitionEvent(
    val id: Long = 0L,
    val label: String = "",
    val cast: WeirdCartoonCast = WeirdCartoonCast.WORLY_BLOB
)

/**
 * Crisp, low-latency Neo-Brutalist graphic stamp transition wipe (340ms).
 */
@Composable
fun CartoonTransitionOverlay(
    event: CartoonTransitionEvent?,
    enabled: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    if (!enabled || reducedMotion || event == null || event.id == 0L) return
    val tokens = LocalOrngTokens.current
    val progress = remember { Animatable(0f) }
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(event.id) {
        visible = true
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing))
        visible = false
    }

    if (!visible) return

    val p = progress.value
    val alpha = when {
        p < 0.22f -> p / 0.22f
        p > 0.74f -> ((1f - p) / 0.26f).coerceIn(0f, 1f)
        else -> 1f
    }
    val offsetXFraction = when {
        p < 0.40f -> -1f + (p / 0.40f)
        p > 0.60f -> (p - 0.60f) / 0.40f
        else -> 0f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                this.alpha = alpha
                translationX = offsetXFraction * size.width * 0.85f
            }
            .background(tokens.palette.cardHighlight.copy(alpha = 0.96f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Canvas(modifier = Modifier.size(148.dp)) {
                drawNeoBrutalArtEmblem(
                    cast = event.cast,
                    phase = p * PI.toFloat(),
                    primaryColor = tokens.palette.accent,
                    secondaryColor = tokens.palette.accent2,
                    inkColor = Color(0xFF141218)
                )
            }
            if (event.label.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFFFFBF0))
                        .border(2.6.dp, Color(0xFF141218), RoundedCornerShape(10.dp))
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = event.label.uppercase(),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.2.sp
                        ),
                        color = Color(0xFF141218)
                    )
                }
            }
        }
    }
}

/**
 * Live Neo-Brutalist Zine & Visual Art Canvas reacting smoothly to audio energy — zero cheesy dancing characters.
 */
@Composable
fun AutoPlayCartoonTheater(
    isPlayingAudio: Boolean,
    beatPulse: Float,
    autoPlayDefault: Boolean,
    trackTitle: String,
    compactMode: Boolean = false,
    fillStage: Boolean = false,
    onSelectCharacter: (WeirdCartoonCast) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val episodes = remember { CartoonEpisode.entries }
    var episodeIdx by remember { mutableIntStateOf(0) }
    var motionPlaying by remember(autoPlayDefault) { mutableStateOf(autoPlayDefault) }
    val currentEp = episodes[episodeIdx % episodes.size]

    LaunchedEffect(motionPlaying, episodeIdx) {
        if (!motionPlaying) return@LaunchedEffect
        delay(15_000L)
        episodeIdx = (episodeIdx + 1) % episodes.size
    }

    val phase = if (motionPlaying) {
        val inf = rememberInfiniteTransition(label = "neobrutal_visual_loop")
        val anim by inf.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (isPlayingAudio) 3600 else 6000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "visual_phase"
        )
        anim
    } else 0.5f

    val ink = Color(0xFF141218)
    val stageBg = Color(currentEp.bgHex)
    val stageAccent = Color(currentEp.stageAccentHex)
    val isDarkBoard = currentEp.cast == WeirdCartoonCast.ALIEN_FRIES
    val boardInk = if (isDarkBoard) Color(0xFFF6F6F6) else ink

    val innerContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .then(if (fillStage) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                .background(tokens.palette.surface)
        ) {
            // Neo-Brutalist Print Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(stageAccent)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    listOf(Color(0xFF141218), Color(0xFFFF6B57), Color(0xFFFFFBF0)).forEach { dot ->
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(dot)
                                .border(1.4.dp, ink, CircleShape)
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (motionPlaying) "LIVE · NEO-BRUTAL VISUALS" else "STILL · NEO-BRUTAL VISUALS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = ink
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFFFFBF0))
                        .border(1.6.dp, ink, RoundedCornerShape(8.dp))
                        .clickable { motionPlaying = !motionPlaying }
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                        .testTag("cartoon_theater_toggle")
                ) {
                    Text(
                        text = if (motionPlaying) "FREEZE" else "PLAY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp
                        ),
                        color = ink
                    )
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(ink))

            // Neo-Brutalist Graphic Poster Stage — fills remaining height cleanly when fillStage=true
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (fillStage) Modifier.weight(1f)
                        else Modifier.height(if (compactMode) 188.dp else 236.dp)
                    )
                    .background(stageBg)
                    .clickable { episodeIdx = (episodeIdx + 1) % episodes.size }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val strokePx = 2.4.dp.toPx()

                    // Clean graph grid background lines
                    val gridStep = 24.dp.toPx()
                    val gridCol = boardInk.copy(alpha = if (isDarkBoard) 0.14f else 0.09f)
                    var gx = 0f
                    while (gx <= w) {
                        drawLine(gridCol, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
                        gx += gridStep
                    }
                    var gy = 0f
                    while (gy <= h) {
                        drawLine(gridCol, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
                        gy += gridStep
                    }

                    // Bottom architectural editorial rule & spectrum blocks
                    val eqBars = 14
                    val barW = (w * 0.84f) / eqBars
                    val captionTopY = (h - 54.dp.toPx()).coerceAtLeast(h * 0.70f)
                    for (b in 0 until eqBars) {
                        val energy = (0.28f + 0.56f * abs(sin(phase * 1.1f + b * 0.48f)) + beatPulse * 0.22f).coerceIn(0.18f, 1f)
                        val bh = (captionTopY * 0.22f) * energy
                        val bx = w * 0.08f + b * barW
                        drawRect(
                            color = stageAccent.copy(alpha = if (isDarkBoard) 0.85f else 0.72f),
                            topLeft = Offset(bx + 2f, captionTopY - bh - 4.dp.toPx()),
                            size = Size(barW - 5f, bh)
                        )
                        drawRect(
                            color = boardInk,
                            topLeft = Offset(bx + 2f, captionTopY - bh - 4.dp.toPx()),
                            size = Size(barW - 5f, bh),
                            style = Stroke(1.4.dp.toPx())
                        )
                    }

                    // Corner editorial registration crosses & comic sparkles
                    val spinDeg = phase * 180f / PI.toFloat()
                    rotate(spinDeg * 0.4f, pivot = Offset(w * 0.14f, captionTopY * 0.24f)) {
                        drawFourPointSpark(Offset(w * 0.14f, captionTopY * 0.24f), 15.dp.toPx(), stageAccent, boardInk)
                    }
                    rotate(-spinDeg * 0.35f, pivot = Offset(w * 0.86f, captionTopY * 0.24f)) {
                        drawComicStar(Offset(w * 0.86f, captionTopY * 0.24f), 14.dp.toPx(), Color(0xFFFF6B57), boardInk)
                    }

                    // Centerpiece Neo-Brutalist graphic emblem perfectly centered in available stage area
                    drawNeoBrutalArtEmblem(
                        cast = currentEp.cast,
                        phase = phase,
                        primaryColor = stageAccent,
                        secondaryColor = if (isDarkBoard) Color(0xFF00E5FF) else Color(0xFFFF6B57),
                        inkColor = boardInk,
                        centerOverride = Offset(w * 0.50f, captionTopY * 0.46f),
                        scale = if (compactMode) 0.70f else 0.86f
                    )

                    // Bottom caption plate rule
                    drawRect(
                        color = if (isDarkBoard) Color(0xFF1F1F26) else Color(0xFFFFFBF0),
                        topLeft = Offset(0f, captionTopY),
                        size = Size(w, h - captionTopY)
                    )
                    drawLine(boardInk, Offset(0f, captionTopY), Offset(w, captionTopY), strokeWidth = strokePx)
                }

                // Bottom caption bar
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentEp.title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = boardInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (trackTitle.isNotBlank()) "Playing: $trackTitle" else currentEp.subtitle,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                            color = boardInk.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isDarkBoard) stageAccent else ink)
                            .clickable {
                                episodeIdx = (episodeIdx + 1) % episodes.size
                                onSelectCharacter(episodes[episodeIdx].cast)
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "NEXT ART",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp
                            ),
                            color = if (isDarkBoard) ink else Color.White
                        )
                    }
                }
            }

            if (!compactMode) {
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.palette.surface)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    episodes.forEachIndexed { idx, ep ->
                        val selected = idx == episodeIdx
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) tokens.palette.cardHighlight else tokens.palette.surface2)
                                .border(
                                    if (selected) 2.2.dp else 1.4.dp,
                                    tokens.palette.ink,
                                    RoundedCornerShape(10.dp)
                                )
                                .bouncyClick {
                                    episodeIdx = idx
                                    onSelectCharacter(ep.cast)
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = ep.cast.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.sp
                                ),
                                color = if (selected) Color(0xFF141218) else tokens.palette.ink
                            )
                        }
                    }
                }
            }
        }
    }

    if (fillStage) {
        Box(modifier = modifier.fillMaxSize().testTag("cartoon_theater_card")) {
            innerContent()
        }
    } else {
        OrngCard(
            containerColor = tokens.palette.surface,
            modifier = modifier.fillMaxWidth().testTag("cartoon_theater_card")
        ) {
            innerContent()
        }
    }
}

/**
 * Compact Neo-Brutalist graphic stamp badge used in Walkthrough & Visual Studio.
 */
@Composable
fun WeirdCharacterBadge(
    cast: WeirdCartoonCast,
    bodyColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(56.dp)) {
        drawNeoBrutalArtEmblem(
            cast = cast,
            phase = 0.4f,
            primaryColor = bodyColor,
            secondaryColor = accentColor,
            inkColor = Color(0xFF141218),
            scale = 0.72f
        )
    }
}

private fun DrawScope.drawFourPointSpark(center: Offset, r: Float, fill: Color, ink: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - r)
        quadraticTo(center.x, center.y, center.x + r, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + r)
        quadraticTo(center.x, center.y, center.x - r, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - r)
        close()
    }
    drawPath(path, fill)
    drawPath(path, ink, style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round))
}

private fun DrawScope.drawComicStar(center: Offset, r: Float, fill: Color, ink: Color) {
    val path = Path()
    for (i in 0 until 12) {
        val rad = if (i % 2 == 0) r else r * 0.48f
        val a = i * (PI.toFloat() / 6f)
        val x = center.x + cos(a) * rad
        val y = center.y + sin(a) * rad
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, fill)
    drawPath(path, ink, style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round))
}

internal fun DrawScope.drawNeoBrutalArtEmblem(
    cast: WeirdCartoonCast,
    phase: Float,
    primaryColor: Color,
    secondaryColor: Color,
    inkColor: Color,
    centerOverride: Offset? = null,
    scale: Float = 1f
) {
    val cx = centerOverride?.x ?: (size.width * 0.5f)
    val cy = centerOverride?.y ?: (size.height * 0.5f)
    val u = (size.minDimension * 0.38f) * scale
    val strokeW = (2.8f * scale).coerceAtLeast(1.8f).dp.toPx()
    val hardShadow = (4f * scale).dp.toPx()

    when (cast) {
        WeirdCartoonCast.WORLY_BLOB -> {
            // Iconic Brutalisme yellow pop-art smiley stamp with hard black offset shadow
            drawCircle(inkColor, u, Offset(cx + hardShadow, cy + hardShadow))
            drawCircle(Color(0xFFFFD84D), u, Offset(cx, cy))
            drawCircle(inkColor, u, Offset(cx, cy), style = Stroke(strokeW))
            // Tall oval eyes
            drawOval(inkColor, Offset(cx - u * 0.34f, cy - u * 0.42f), Size(u * 0.18f, u * 0.38f))
            drawOval(inkColor, Offset(cx + u * 0.16f, cy - u * 0.42f), Size(u * 0.18f, u * 0.38f))
            // Classic brutalist wide grin
            drawArc(
                color = inkColor,
                startAngle = 16f,
                sweepAngle = 148f,
                useCenter = false,
                topLeft = Offset(cx - u * 0.56f, cy - u * 0.10f),
                size = Size(u * 1.12f, u * 0.72f),
                style = Stroke(strokeW * 1.05f, cap = StrokeCap.Round)
            )
        }

        WeirdCartoonCast.DINER_BURGER -> {
            // Jagged 14-point Neo-Brutal comic starburst sticker with rotated inner ring
            val starShadow = Path()
            val star = Path()
            for (i in 0 until 28) {
                val r = if (i % 2 == 0) u * 1.12f else u * 0.72f
                val a = i * (PI.toFloat() / 14f) + phase * 0.25f
                val px = cx + cos(a) * r
                val py = cy + sin(a) * r
                if (i == 0) {
                    star.moveTo(px, py)
                    starShadow.moveTo(px + hardShadow, py + hardShadow)
                } else {
                    star.lineTo(px, py)
                    starShadow.lineTo(px + hardShadow, py + hardShadow)
                }
            }
            star.close()
            starShadow.close()
            drawPath(starShadow, inkColor)
            drawPath(star, primaryColor)
            drawPath(star, inkColor, style = Stroke(strokeW, join = StrokeJoin.Miter))
            drawCircle(Color(0xFFFFFBF0), u * 0.46f, Offset(cx, cy))
            drawCircle(inkColor, u * 0.46f, Offset(cx, cy), style = Stroke(strokeW * 0.9f))
            drawCircle(secondaryColor, u * 0.20f, Offset(cx, cy))
        }

        WeirdCartoonCast.ALIEN_FRIES -> {
            // Sector Tech wireframe reticle + brutalist square frame + crosshairs
            drawRoundRect(
                color = primaryColor,
                topLeft = Offset(cx - u, cy - u),
                size = Size(u * 2f, u * 2f),
                cornerRadius = CornerRadius(u * 0.24f, u * 0.24f),
                style = Stroke(strokeW)
            )
            drawCircle(inkColor, u * 0.68f, Offset(cx, cy), style = Stroke(strokeW * 0.8f))
            drawLine(primaryColor, Offset(cx - u * 1.18f, cy), Offset(cx + u * 1.18f, cy), strokeWidth = strokeW * 0.75f)
            drawLine(primaryColor, Offset(cx, cy - u * 1.18f), Offset(cx, cy + u * 1.18f), strokeWidth = strokeW * 0.75f)
            rotate(phase * 45f, pivot = Offset(cx, cy)) {
                drawRect(
                    color = secondaryColor,
                    topLeft = Offset(cx - u * 0.34f, cy - u * 0.34f),
                    size = Size(u * 0.68f, u * 0.68f)
                )
                drawRect(
                    color = inkColor,
                    topLeft = Offset(cx - u * 0.34f, cy - u * 0.34f),
                    size = Size(u * 0.68f, u * 0.68f),
                    style = Stroke(strokeW * 0.8f)
                )
            }
        }

        WeirdCartoonCast.STARBURST_SNEAKS -> {
            // Brutalism Fest overlapping Bauhaus / Neo-Brutal poster blocks
            drawRect(inkColor, Offset(cx - u * 0.95f + hardShadow, cy - u * 0.75f + hardShadow), Size(u * 1.15f, u * 1.15f))
            drawRect(Color(0xFFB39CFF), Offset(cx - u * 0.95f, cy - u * 0.75f), Size(u * 1.15f, u * 1.15f))
            drawRect(inkColor, Offset(cx - u * 0.95f, cy - u * 0.75f), Size(u * 1.15f, u * 1.15f), style = Stroke(strokeW))

            drawCircle(inkColor, u * 0.62f, Offset(cx + u * 0.42f + hardShadow, cy + u * 0.22f + hardShadow))
            drawCircle(secondaryColor, u * 0.62f, Offset(cx + u * 0.42f, cy + u * 0.22f))
            drawCircle(inkColor, u * 0.62f, Offset(cx + u * 0.42f, cy + u * 0.22f), style = Stroke(strokeW))

            drawRect(Color(0xFFD2F56F), Offset(cx - u * 0.35f, cy + u * 0.30f), Size(u * 0.90f, u * 0.46f))
            drawRect(inkColor, Offset(cx - u * 0.35f, cy + u * 0.30f), Size(u * 0.90f, u * 0.46f), style = Stroke(strokeW * 0.9f))
        }

        WeirdCartoonCast.CLOUD_DRIFTER -> {
            // Editorial Kraft Vinyl Record Stamp rotating smoothly
            drawCircle(inkColor, u * 1.02f, Offset(cx + hardShadow, cy + hardShadow))
            drawCircle(Color(0xFF1A1822), u * 1.02f, Offset(cx, cy))
            drawCircle(inkColor, u * 1.02f, Offset(cx, cy), style = Stroke(strokeW))
            // Groove arcs
            rotate(phase * 180f / PI.toFloat(), pivot = Offset(cx, cy)) {
                drawArc(
                    color = Color.White.copy(alpha = 0.36f),
                    startAngle = 20f,
                    sweepAngle = 70f,
                    useCenter = false,
                    topLeft = Offset(cx - u * 0.76f, cy - u * 0.76f),
                    size = Size(u * 1.52f, u * 1.52f),
                    style = Stroke(strokeW * 0.7f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = Color.White.copy(alpha = 0.36f),
                    startAngle = 200f,
                    sweepAngle = 70f,
                    useCenter = false,
                    topLeft = Offset(cx - u * 0.76f, cy - u * 0.76f),
                    size = Size(u * 1.52f, u * 1.52f),
                    style = Stroke(strokeW * 0.7f, cap = StrokeCap.Round)
                )
            }
            // Bright center label
            drawCircle(primaryColor, u * 0.42f, Offset(cx, cy))
            drawCircle(inkColor, u * 0.42f, Offset(cx, cy), style = Stroke(strokeW * 0.85f))
            drawCircle(Color(0xFFFFFBF0), u * 0.12f, Offset(cx, cy))
        }
    }
}
